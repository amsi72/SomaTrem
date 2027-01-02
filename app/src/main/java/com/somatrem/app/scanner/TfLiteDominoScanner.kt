package com.somatrem.app.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Motor híbrido definitivo 100% offline combinando:
 * 1. Detector neural FPN anchor-free embutido (`assets/models/domino_detector.tflite`, 224×224 → 28×28×5)
 * 2. Propostas geométricas OpenCV 4.10.0 com retificação de perspectiva (`OpenCvDominoHelper`)
 * 3. Classificador espacial embutido (`assets/models/domino_half_classifier.tflite`, 96×96 → 17 classes:
 *    0..15 pontos + classe 16 de rejeição de fundo/objetos externos) com TTA em 4 rotações.
 */
class TfLiteDominoScanner(
    private val context: Context,
    private val prioritizeOpenCv: Boolean = false,
    private val maxAnalysisDimension: Int = 1600
) : DominoTileScanner {

    companion object {
        private const val ASSET_DETECTOR_PATH = "models/domino_detector.tflite"
        private const val ASSET_CLASSIFIER_PATH = "models/domino_half_classifier.tflite"
        private const val LOCAL_MODEL_NAME = "domino_detector.tflite"

        private const val DET_SIZE = 224
        private const val DET_GRID = 28
        private const val CLS_SIZE = 96
        private const val NUM_CLASSES = 17
        private const val BG_CLASS = 16
    }

    private data class VerifiedHalf(
        val combinedScore: Float,
        val pips: Int,
        val pipProb: Float,
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float
    ) {
        val cx: Float get() = (x1 + x2) * 0.5f
        val cy: Float get() = (y1 + y2) * 0.5f
        val width: Float get() = (x2 - x1).coerceAtLeast(1f)
        val height: Float get() = (y2 - y1).coerceAtLeast(1f)
        val side: Float get() = (width + height) * 0.5f
        val area: Float get() = width * height
    }

    fun modelFile(): File {
        val dir = File(context.filesDir, "models").apply { mkdirs() }
        return File(dir, LOCAL_MODEL_NAME)
    }

    fun hasBundledAssetModel(): Boolean {
        return hasAsset(ASSET_DETECTOR_PATH) && hasAsset(ASSET_CLASSIFIER_PATH)
    }

    private fun hasAsset(path: String): Boolean {
        return try {
            context.assets.open(path).use { it.available() > 0 }
        } catch (_: Exception) {
            false
        }
    }

    fun hasImportedModel(): Boolean {
        val f = modelFile()
        return f.exists() && f.length() > 1024L
    }

    fun hasAnyModel(): Boolean = hasBundledAssetModel() || hasImportedModel()

    suspend fun importModelFromUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val dest = modelFile()
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            } ?: return@withContext false
            dest.exists() && dest.length() > 1024L
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun scan(bitmap: Bitmap): DominoScanResult = withContext(Dispatchers.Default) {
        val modeTag = if (prioritizeOpenCv) ScanEngineMode.TILE_SEGMENTED else ScanEngineMode.TFLITE_LOCAL
        val detBuffer = loadDetectorBuffer()
        val clsBuffer = loadAssetBuffer(ASSET_CLASSIFIER_PATH)

        if (detBuffer == null || clsBuffer == null) {
            val fallback = LocalPipDominoScanner(maxAnalysisDimension = maxAnalysisDimension).scan(bitmap)
            return@withContext fallback.copy(engineUsed = modeTag)
        }

        val workBmp = scaleBitmap(bitmap, maxAnalysisDimension)
        val W = workBmp.width
        val H = workBmp.height

        try {
            val options = Interpreter.Options().apply { numThreads = 4 }
            val neuralProposals = runMultiScaleDetector(detBuffer, workBmp, options)
            val openCvProposals = OpenCvDominoHelper.proposeHalvesFromDividers(workBmp)

            // Pré-NMS separado por origem para que uma caixa neural não-retificada nunca descarte
            // precocemente um recorte OpenCV com retificação de perspectiva 96×96 antes do classificador!
            val dedupNeural = ArrayList<HalfTileProposal>()
            for (cand in neuralProposals.sortedByDescending { it.score }) {
                val overlaps = dedupNeural.any { kept ->
                    boxOverlapMetric(cand.x1, cand.y1, cand.x2, cand.y2, kept.x1, kept.y1, kept.x2, kept.y2) >= 0.52f
                }
                if (!overlaps) dedupNeural.add(cand)
            }

            val dedupOpenCv = ArrayList<HalfTileProposal>()
            for (cand in openCvProposals.sortedByDescending { it.score }) {
                val overlaps = dedupOpenCv.any { kept ->
                    boxOverlapMetric(cand.x1, cand.y1, cand.x2, cand.y2, kept.x1, kept.y1, kept.x2, kept.y2) >= 0.52f
                }
                if (!overlaps) {
                    dedupOpenCv.add(cand)
                } else {
                    cand.rectifiedCrop96?.recycle()
                }
            }

            val dedup = ArrayList<HalfTileProposal>(dedupNeural.size + dedupOpenCv.size)
            if (prioritizeOpenCv) {
                dedup.addAll(dedupOpenCv)
                dedup.addAll(dedupNeural)
            } else {
                dedup.addAll(dedupNeural)
                dedup.addAll(dedupOpenCv)
            }

            val verified = ArrayList<VerifiedHalf>()
            Interpreter(clsBuffer, options).use { clsInterpreter ->
                val clsInput = ByteBuffer.allocateDirect(4 * CLS_SIZE * CLS_SIZE * 3)
                    .order(ByteOrder.nativeOrder())
                val clsOut = Array(1) { FloatArray(NUM_CLASSES) }
                val pixels96 = IntArray(CLS_SIZE * CLS_SIZE)

                for (cand in dedup) {
                    try {
                        val bw = cand.x2 - cand.x1
                        val bh = cand.y2 - cand.y1
                        if (bw < 14f || bh < 14f) continue
                        if (min(bw, bh) / max(bw, bh) < 0.48f) continue

                        val crop96: Bitmap = if (!cand.fromNeuralDetector && cand.rectifiedCrop96 != null) {
                            cand.rectifiedCrop96
                        } else {
                            val ix1 = cand.x1.roundToInt().coerceIn(0, W - 2)
                            val iy1 = cand.y1.roundToInt().coerceIn(0, H - 2)
                            val ix2 = cand.x2.roundToInt().coerceIn(ix1 + 1, W)
                            val iy2 = cand.y2.roundToInt().coerceIn(iy1 + 1, H)
                            val sub = Bitmap.createBitmap(workBmp, ix1, iy1, ix2 - ix1, iy2 - iy1)
                            val scaled96 = Bitmap.createScaledBitmap(sub, CLS_SIZE, CLS_SIZE, true)
                            if (scaled96 !== sub) sub.recycle()
                            scaled96
                        }

                        crop96.getPixels(pixels96, 0, CLS_SIZE, 0, 0, CLS_SIZE, CLS_SIZE)
                        if (crop96 !== cand.rectifiedCrop96) {
                            crop96.recycle()
                        }

                        var probs = classifyWith4RotationTta(clsInterpreter, clsInput, clsOut, pixels96)
                        var fgProb = 1f - probs[BG_CLASS]
                        var bestPips = 0
                        var bestPipProb = probs[0]
                        for (c in 1..15) {
                            if (probs[c] > bestPipProb) {
                                bestPipProb = probs[c]
                                bestPips = c
                            }
                        }

                        // Refinamento de escala (0.88x) para propostas neurais com borda de mesa ou face vizinha
                        if (cand.fromNeuralDetector && (fgProb < 0.78f || bestPipProb < 0.58f) && bw >= 22f && bh >= 22f) {
                            val insetX = bw * 0.06f
                            val insetY = bh * 0.06f
                            val tx1 = (cand.x1 + insetX).roundToInt().coerceIn(0, W - 2)
                            val ty1 = (cand.y1 + insetY).roundToInt().coerceIn(0, H - 2)
                            val tx2 = (cand.x2 - insetX).roundToInt().coerceIn(tx1 + 1, W)
                            val ty2 = (cand.y2 - insetY).roundToInt().coerceIn(ty1 + 1, H)
                            val tSub = Bitmap.createBitmap(workBmp, tx1, ty1, tx2 - tx1, ty2 - ty1)
                            val tScaled = Bitmap.createScaledBitmap(tSub, CLS_SIZE, CLS_SIZE, true)
                            if (tScaled !== tSub) tSub.recycle()
                            tScaled.getPixels(pixels96, 0, CLS_SIZE, 0, 0, CLS_SIZE, CLS_SIZE)
                            tScaled.recycle()

                            val tightProbs = classifyWith4RotationTta(clsInterpreter, clsInput, clsOut, pixels96)
                            val tightFg = 1f - tightProbs[BG_CLASS]
                            var tightBestPips = 0
                            var tightBestProb = tightProbs[0]
                            for (c in 1..15) {
                                if (tightProbs[c] > tightBestProb) {
                                    tightBestProb = tightProbs[c]
                                    tightBestPips = c
                                }
                            }
                            if (tightFg * tightBestProb > fgProb * bestPipProb) {
                                probs = tightProbs
                                fgProb = tightFg
                                bestPips = tightBestPips
                                bestPipProb = tightBestProb
                            }
                        }

                        val minFg = if (cand.fromNeuralDetector) 0.62f else 0.72f
                        val minPipP = if (cand.fromNeuralDetector) 0.35f else 0.44f
                        if (fgProb < minFg || bestPipProb < minPipP) continue

                        val combined = if (cand.fromNeuralDetector) {
                            0.35f * cand.score + 0.65f * (fgProb * bestPipProb)
                        } else {
                            val bonus = if (prioritizeOpenCv) 0.04f else 0f
                            (0.35f * fgProb + 0.65f * bestPipProb + bonus).coerceAtMost(1f)
                        }
                        verified.add(
                            VerifiedHalf(
                                combinedScore = combined,
                                pips = bestPips,
                                pipProb = bestPipProb,
                                x1 = cand.x1,
                                y1 = cand.y1,
                                x2 = cand.x2,
                                y2 = cand.y2
                            )
                        )
                    } finally {
                        cand.rectifiedCrop96?.recycle()
                    }
                }
            }

            // Consistência de escala entre as faces encontradas na mesma foto
            val sizeFiltered = if (verified.size >= 3) {
                val sortedAreas = verified.map { it.area }.sorted()
                val medianArea = sortedAreas[sortedAreas.size / 2]
                verified.filter { it.area in (medianArea * 0.32f)..(medianArea * 2.75f) }
            } else {
                verified
            }

            // NMS final por confiança combinada
            val sortedVerified = sizeFiltered.sortedByDescending { it.combinedScore }
            val finalHalves = ArrayList<VerifiedHalf>()
            for (v in sortedVerified) {
                val clash = finalHalves.any { f ->
                    boxOverlapMetric(v.x1, v.y1, v.x2, v.y2, f.x1, f.y1, f.x2, f.y2) >= 0.38f
                }
                if (!clash) {
                    finalHalves.add(v)
                }
            }

            // Ordena visualmente de cima para baixo, esquerda para direita
            finalHalves.sortWith(compareBy<VerifiedHalf> { (it.cy / max(24f, H * 0.08f)).toInt() }.thenBy { it.cx })

            val totalPoints = finalHalves.sumOf { it.pips }.coerceIn(0, 999)
            val normHalfBoxes = finalHalves.map { h ->
                NormalizedHalfBox(
                    left = (h.x1 / W).coerceIn(0f, 1f),
                    top = (h.y1 / H).coerceIn(0f, 1f),
                    right = (h.x2 / W).coerceIn(0f, 1f),
                    bottom = (h.y2 / H).coerceIn(0f, 1f),
                    pips = h.pips,
                    confidence = h.pipProb
                )
            }

            val normPips = extractExactNormalizedPips(workBmp, finalHalves)
            val pairedSummaries = pairHalvesIntoDominoes(finalHalves)
            val annotated = renderAnnotatedBitmap(workBmp, normHalfBoxes, normPips)

            val avgConfidence = if (finalHalves.isEmpty()) {
                0.70f
            } else {
                (finalHalves.sumOf { it.pipProb.toDouble() }.toFloat() / finalHalves.size).coerceIn(0.45f, 0.99f)
            }

            val engineLabel = if (prioritizeOpenCv) "OpenCV + IA TFLite" else "IA TFLite + OpenCV"
            val summaryText = if (pairedSummaries.isNotEmpty()) {
                " (${pairedSummaries.joinToString(", ") { "[${it.left}|${it.right}]" }})"
            } else {
                ""
            }
            val message = if (finalHalves.isEmpty()) {
                "Nenhuma pedra detectada na moldura (0 pts). Toque na foto se quiser marcar pontos manualmente."
            } else {
                "$engineLabel: ${finalHalves.size} face(s)$summaryText → $totalPoints ponto(s). Toque num círculo verde para remover ou na foto para adicionar."
            }

            DominoScanResult(
                detectedTileValues = finalHalves.map { it.pips },
                totalPoints = totalPoints,
                confidence = avgConfidence,
                message = message,
                isLowConfidence = finalHalves.isNotEmpty() && avgConfidence < 0.58f,
                annotatedBitmap = annotated,
                tileBreakdown = pairedSummaries,
                normalizedPips = normPips,
                halfBoxes = normHalfBoxes,
                needsModelFile = false,
                engineUsed = modeTag
            )
        } catch (_: Throwable) {
            val fallback = LocalPipDominoScanner(maxAnalysisDimension = maxAnalysisDimension).scan(workBmp)
            fallback.copy(engineUsed = modeTag)
        } finally {
            if (workBmp !== bitmap) workBmp.recycle()
        }
    }

    private fun runMultiScaleDetector(
        detBuffer: ByteBuffer,
        workBmp: Bitmap,
        options: Interpreter.Options
    ): List<HalfTileProposal> {
        val W = workBmp.width
        val H = workBmp.height
        val all = ArrayList<HalfTileProposal>()
        detBuffer.rewind()
        Interpreter(detBuffer, options).use { interpreter ->
            // 1. Quadro completo
            all.addAll(runDetectorOnWindow(interpreter, workBmp, 0, 0, W, H, isSubWindow = false))

            // 2. Quadrantes 2×2 sobrepostos (64% × 64%) para separar metades vizinhas na grade 28×28
            if (W >= 420 && H >= 420) {
                val winW = (W * 0.64f).roundToInt().coerceIn(224, W)
                val winH = (H * 0.64f).roundToInt().coerceIn(224, H)
                val xOffsets = intArrayOf(0, W - winW)
                val yOffsets = intArrayOf(0, H - winH)
                for (oy in yOffsets) {
                    for (ox in xOffsets) {
                        val sub = Bitmap.createBitmap(workBmp, ox, oy, winW, winH)
                        try {
                            all.addAll(
                                runDetectorOnWindow(
                                    interpreter = interpreter,
                                    windowBmp = sub,
                                    offsetX = ox,
                                    offsetY = oy,
                                    fullW = W,
                                    fullH = H,
                                    isSubWindow = true
                                )
                            )
                        } finally {
                            if (sub !== workBmp) sub.recycle()
                        }
                    }
                }
            }
        }
        return all
    }

    private fun runDetectorOnWindow(
        interpreter: Interpreter,
        windowBmp: Bitmap,
        offsetX: Int,
        offsetY: Int,
        fullW: Int,
        fullH: Int,
        isSubWindow: Boolean
    ): List<HalfTileProposal> {
        val W = windowBmp.width
        val H = windowBmp.height
        val scale = min(DET_SIZE.toFloat() / W.toFloat(), DET_SIZE.toFloat() / H.toFloat())
        val nw = (W * scale).roundToInt().coerceIn(1, DET_SIZE)
        val nh = (H * scale).roundToInt().coerceIn(1, DET_SIZE)
        val padX = (DET_SIZE - nw) / 2
        val padY = (DET_SIZE - nh) / 2

        val resized = Bitmap.createScaledBitmap(windowBmp, nw, nh, true)
        val resPx = IntArray(nw * nh)
        resized.getPixels(resPx, 0, nw, 0, 0, nw, nh)
        if (resized !== windowBmp) resized.recycle()

        // Cor mediana de preenchimento do letterbox (igual ao pipeline de treino)
        val padColor = estimateMedianColor(resPx)
        val letterboxPx = IntArray(DET_SIZE * DET_SIZE) { padColor }
        for (y in 0 until nh) {
            System.arraycopy(resPx, y * nw, letterboxPx, (padY + y) * DET_SIZE + padX, nw)
        }

        val inputBuf = ByteBuffer.allocateDirect(4 * DET_SIZE * DET_SIZE * 3)
            .order(ByteOrder.nativeOrder())
        for (p in letterboxPx) {
            inputBuf.putFloat(((p ushr 16) and 0xFF) / 255f)
            inputBuf.putFloat(((p ushr 8) and 0xFF) / 255f)
            inputBuf.putFloat((p and 0xFF) / 255f)
        }
        inputBuf.rewind()

        val out = Array(1) { Array(DET_GRID) { Array(DET_GRID) { FloatArray(5) } } }
        interpreter.run(inputBuf, out)

        val gridOut = out[0]
        val stride = DET_SIZE.toFloat() / DET_GRID.toFloat()
        val proposals = ArrayList<HalfTileProposal>()
        val hmThresh = if (isSubWindow) 0.22f else 0.19f
        val cutMargin = 8f

        for (gy in 0 until DET_GRID) {
            for (gx in 0 until DET_GRID) {
                val score = gridOut[gy][gx][0]
                if (score < hmThresh) continue

                var isLocalMax = true
                for (ny in max(0, gy - 1)..min(DET_GRID - 1, gy + 1)) {
                    for (nx in max(0, gx - 1)..min(DET_GRID - 1, gx + 1)) {
                        if (gridOut[ny][nx][0] > score + 1e-6f) {
                            isLocalMax = false
                            break
                        }
                    }
                    if (!isLocalMax) break
                }
                if (!isLocalMax) continue

                val dx = gridOut[gy][gx][1]
                val dy = gridOut[gy][gx][2]
                val bw = gridOut[gy][gx][3]
                val bh = gridOut[gy][gx][4]

                val cxDet = (gx + dx) * stride
                val cyDet = (gy + dy) * stride
                val cxWin = (cxDet - padX) / scale
                val cyWin = (cyDet - padY) / scale
                val sideOrig = max(bw * DET_SIZE / scale, bh * DET_SIZE / scale) * 1.05f

                val wx1 = (cxWin - sideOrig * 0.5f).coerceIn(0f, W.toFloat())
                val wy1 = (cyWin - sideOrig * 0.5f).coerceIn(0f, H.toFloat())
                val wx2 = (cxWin + sideOrig * 0.5f).coerceIn(0f, W.toFloat())
                val wy2 = (cyWin + sideOrig * 0.5f).coerceIn(0f, H.toFloat())

                // Descarta metades cortadas pela borda interna do quadrante
                if (isSubWindow) {
                    if (offsetX > 0 && wx1 < cutMargin) continue
                    if (offsetX + W < fullW && wx2 > W - cutMargin) continue
                    if (offsetY > 0 && wy1 < cutMargin) continue
                    if (offsetY + H < fullH && wy2 > H - cutMargin) continue
                }

                val x1 = (offsetX + wx1).coerceIn(0f, fullW.toFloat())
                val y1 = (offsetY + wy1).coerceIn(0f, fullH.toFloat())
                val x2 = (offsetX + wx2).coerceIn(0f, fullW.toFloat())
                val y2 = (offsetY + wy2).coerceIn(0f, fullH.toFloat())
                if ((x2 - x1) >= 14f && (y2 - y1) >= 14f) {
                    proposals.add(
                        HalfTileProposal(
                            score = score,
                            x1 = x1,
                            y1 = y1,
                            x2 = x2,
                            y2 = y2,
                            fromNeuralDetector = true
                        )
                    )
                }
            }
        }
        return proposals
    }

    private fun classifyWith4RotationTta(
        clsInterpreter: Interpreter,
        inputBuf: ByteBuffer,
        outBuf: Array<FloatArray>,
        pixels96: IntArray
    ): FloatArray {
        val sum = FloatArray(NUM_CLASSES)
        val n = CLS_SIZE
        for (rot in 0..3) {
            inputBuf.rewind()
            for (y in 0 until n) {
                for (x in 0 until n) {
                    val srcIdx = when (rot) {
                        0 -> y * n + x
                        1 -> x * n + (n - 1 - y)
                        2 -> (n - 1 - y) * n + (n - 1 - x)
                        else -> (n - 1 - x) * n + y
                    }
                    val p = pixels96[srcIdx]
                    inputBuf.putFloat(((p ushr 16) and 0xFF) / 255f)
                    inputBuf.putFloat(((p ushr 8) and 0xFF) / 255f)
                    inputBuf.putFloat((p and 0xFF) / 255f)
                }
            }
            inputBuf.rewind()
            clsInterpreter.run(inputBuf, outBuf)
            val probs = outBuf[0]
            for (c in 0 until NUM_CLASSES) {
                sum[c] += probs[c]
            }
        }
        for (c in 0 until NUM_CLASSES) {
            sum[c] *= 0.25f
        }
        return sum
    }

    /**
     * Localiza os centros visuais dos pips dentro de cada face confirmada, garantindo que
     * a quantidade de marcadores verdes seja SEMPRE idêntica à contagem neural `h.pips`.
     */
    private fun extractExactNormalizedPips(
        workBmp: Bitmap,
        halves: List<VerifiedHalf>
    ): List<NormalizedPip> {
        val W = workBmp.width
        val H = workBmp.height
        val minDim = min(W, H).toFloat().coerceAtLeast(1f)
        val all = ArrayList<NormalizedPip>()

        for (h in halves) {
            val targetCount = h.pips
            if (targetCount <= 0) continue

            val ix1 = h.x1.roundToInt().coerceIn(0, W - 2)
            val iy1 = h.y1.roundToInt().coerceIn(0, H - 2)
            val ix2 = h.x2.roundToInt().coerceIn(ix1 + 1, W)
            val iy2 = h.y2.roundToInt().coerceIn(iy1 + 1, H)
            val cw = ix2 - ix1
            val ch = iy2 - iy1

            val defaultR = (min(cw, ch) * (if (targetCount >= 10) 0.068f else 0.082f) / minDim)
                .coerceIn(0.008f, 0.038f)

            val detectedLocal = if (cw >= 24 && ch >= 24) {
                val subPx = IntArray(cw * ch)
                workBmp.getPixels(subPx, 0, cw, ix1, iy1, cw, ch)
                PipCountingEngine.countPips(subPx, cw, ch).pips
            } else {
                emptyList()
            }

            if (detectedLocal.size == targetCount) {
                for (p in detectedLocal) {
                    all.add(
                        NormalizedPip(
                            nx = ((ix1 + p.cx) / W).coerceIn(0.005f, 0.995f),
                            ny = ((iy1 + p.cy) / H).coerceIn(0.005f, 0.995f),
                            nr = (p.radius / minDim).coerceIn(0.008f, 0.042f)
                        )
                    )
                }
            } else {
                val canonical = canonicalPipLayout(targetCount, cw >= ch)
                val padX = cw * 0.14f
                val padY = ch * 0.14f
                val innerW = (cw - 2f * padX).coerceAtLeast(1f)
                val innerH = (ch - 2f * padY).coerceAtLeast(1f)

                for ((lx, ly) in canonical) {
                    val gx = ix1 + padX + lx * innerW
                    val gy = iy1 + padY + ly * innerH
                    all.add(
                        NormalizedPip(
                            nx = (gx / W).coerceIn(0.005f, 0.995f),
                            ny = (gy / H).coerceIn(0.005f, 0.995f),
                            nr = defaultR
                        )
                    )
                }
            }
        }
        return all
    }

    private fun pairHalvesIntoDominoes(halves: List<VerifiedHalf>): List<DetectedTileSummary> {
        if (halves.size < 2) return emptyList()
        val used = BooleanArray(halves.size)
        val pairs = ArrayList<DetectedTileSummary>()

        data class PairCandidate(val i: Int, val j: Int, val distRatio: Float)
        val cands = ArrayList<PairCandidate>()
        for (i in halves.indices) {
            for (j in i + 1 until halves.size) {
                val a = halves[i]
                val b = halves[j]
                val sizeRatio = max(a.side, b.side) / min(a.side, b.side).coerceAtLeast(1f)
                if (sizeRatio > 1.55f) continue
                val avgSide = (a.side + b.side) * 0.5f
                val dist = hypot(a.cx - b.cx, a.cy - b.cy)
                val ratio = dist / avgSide.coerceAtLeast(1f)
                if (ratio in 0.62f..1.42f) {
                    cands.add(PairCandidate(i, j, kotlin.math.abs(ratio - 1.0f)))
                }
            }
        }
        cands.sortBy { it.distRatio }
        for (c in cands) {
            if (!used[c.i] && !used[c.j]) {
                used[c.i] = true
                used[c.j] = true
                pairs.add(DetectedTileSummary(halves[c.i].pips, halves[c.j].pips))
            }
        }
        return pairs
    }

    private fun renderAnnotatedBitmap(
        source: Bitmap,
        halfBoxes: List<NormalizedHalfBox>,
        pips: List<NormalizedPip>
    ): Bitmap {
        val annotated = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(annotated)
        val w = annotated.width.toFloat()
        val h = annotated.height.toFloat()
        val minDim = min(w, h)

        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00E5FF")
            style = Paint.Style.STROKE
            strokeWidth = max(2.5f, minDim * 0.0045f)
        }
        val boxBadgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(210, 0, 45, 62)
            style = Paint.Style.FILL
        }
        val boxBadgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00E5FF")
            isFakeBoldText = true
            textSize = max(14f, minDim * 0.024f)
        }
        val pipStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00E676")
            style = Paint.Style.STROKE
            strokeWidth = max(2.2f, minDim * 0.0038f)
        }

        for (b in halfBoxes) {
            val rect = RectF(b.left * w, b.top * h, b.right * w, b.bottom * h)
            canvas.drawRoundRect(rect, 8f, 8f, boxPaint)
            val tag = "${b.pips}"
            val tw = boxBadgeText.measureText(tag)
            val th = boxBadgeText.textSize
            val bx = rect.left + 3f
            val by = (rect.top + th + 4f).coerceAtMost(h - 4f)
            canvas.drawRoundRect(bx - 2f, by - th, bx + tw + 8f, by + 4f, 6f, 6f, boxBadgeBg)
            canvas.drawText(tag, bx + 3f, by, boxBadgeText)
        }

        for (p in pips) {
            val r = max(5f, p.nr * minDim * 1.12f)
            canvas.drawCircle(p.nx * w, p.ny * h, r, pipStroke)
        }
        return annotated
    }

    private fun canonicalPipLayout(n: Int, horizontal: Boolean): List<Pair<Float, Float>> {
        val base = when (n) {
            0 -> emptyList()
            1 -> listOf(0.5f to 0.5f)
            2 -> listOf(0.22f to 0.22f, 0.78f to 0.78f)
            3 -> listOf(0.22f to 0.22f, 0.5f to 0.5f, 0.78f to 0.78f)
            4 -> listOf(0.22f to 0.22f, 0.78f to 0.22f, 0.22f to 0.78f, 0.78f to 0.78f)
            5 -> listOf(0.22f to 0.22f, 0.78f to 0.22f, 0.5f to 0.5f, 0.22f to 0.78f, 0.78f to 0.78f)
            6 -> listOf(
                0.22f to 0.18f, 0.78f to 0.18f,
                0.22f to 0.50f, 0.78f to 0.50f,
                0.22f to 0.82f, 0.78f to 0.82f
            )
            7 -> listOf(
                0.20f to 0.18f, 0.80f to 0.18f,
                0.20f to 0.50f, 0.50f to 0.50f, 0.80f to 0.50f,
                0.20f to 0.82f, 0.80f to 0.82f
            )
            8 -> listOf(
                0.18f to 0.18f, 0.50f to 0.18f, 0.82f to 0.18f,
                0.18f to 0.50f, 0.82f to 0.50f,
                0.18f to 0.82f, 0.50f to 0.82f, 0.82f to 0.82f
            )
            9 -> listOf(
                0.18f to 0.18f, 0.50f to 0.18f, 0.82f to 0.18f,
                0.18f to 0.50f, 0.50f to 0.50f, 0.82f to 0.50f,
                0.18f to 0.82f, 0.50f to 0.82f, 0.82f to 0.82f
            )
            10 -> listOf(
                0.14f to 0.18f, 0.38f to 0.18f, 0.62f to 0.18f, 0.86f to 0.18f,
                0.14f to 0.50f, 0.86f to 0.50f,
                0.14f to 0.82f, 0.38f to 0.82f, 0.62f to 0.82f, 0.86f to 0.82f
            )
            11 -> listOf(
                0.14f to 0.18f, 0.38f to 0.18f, 0.62f to 0.18f, 0.86f to 0.18f,
                0.14f to 0.50f, 0.50f to 0.50f, 0.86f to 0.50f,
                0.14f to 0.82f, 0.38f to 0.82f, 0.62f to 0.82f, 0.86f to 0.82f
            )
            12 -> listOf(
                0.14f to 0.18f, 0.38f to 0.18f, 0.62f to 0.18f, 0.86f to 0.18f,
                0.14f to 0.50f, 0.38f to 0.50f, 0.62f to 0.50f, 0.86f to 0.50f,
                0.14f to 0.82f, 0.38f to 0.82f, 0.62f to 0.82f, 0.86f to 0.82f
            )
            13 -> listOf(
                0.14f to 0.16f, 0.38f to 0.16f, 0.62f to 0.16f, 0.86f to 0.16f,
                0.14f to 0.43f, 0.38f to 0.43f, 0.62f to 0.43f, 0.86f to 0.43f,
                0.14f to 0.70f, 0.38f to 0.70f, 0.62f to 0.70f, 0.86f to 0.70f,
                0.50f to 0.88f
            )
            14 -> listOf(
                0.14f to 0.16f, 0.38f to 0.16f, 0.62f to 0.16f, 0.86f to 0.16f,
                0.14f to 0.42f, 0.38f to 0.42f, 0.62f to 0.42f, 0.86f to 0.42f,
                0.14f to 0.68f, 0.38f to 0.68f, 0.62f to 0.68f, 0.86f to 0.68f,
                0.26f to 0.88f, 0.74f to 0.88f
            )
            else -> listOf(
                0.14f to 0.15f, 0.38f to 0.15f, 0.62f to 0.15f, 0.86f to 0.15f,
                0.14f to 0.40f, 0.38f to 0.40f, 0.62f to 0.40f, 0.86f to 0.40f,
                0.14f to 0.65f, 0.38f to 0.65f, 0.62f to 0.65f, 0.86f to 0.65f,
                0.18f to 0.88f, 0.50f to 0.88f, 0.82f to 0.88f
            ).take(n)
        }
        return if (horizontal) base else base.map { (x, y) -> y to x }
    }

    private fun boxOverlapMetric(
        ax1: Float,
        ay1: Float,
        ax2: Float,
        ay2: Float,
        bx1: Float,
        by1: Float,
        bx2: Float,
        by2: Float
    ): Float {
        val ix1 = max(ax1, bx1)
        val iy1 = max(ay1, by1)
        val ix2 = min(ax2, bx2)
        val iy2 = min(ay2, by2)
        val inter = max(0f, ix2 - ix1) * max(0f, iy2 - iy1)
        if (inter <= 0f) return 0f
        val areaA = max(1f, (ax2 - ax1) * (ay2 - ay1))
        val areaB = max(1f, (bx2 - bx1) * (by2 - by1))
        val iou = inter / (areaA + areaB - inter + 1e-5f)
        val iom = inter / min(areaA, areaB)
        return max(iou, iom * 0.78f)
    }

    private fun estimateMedianColor(pixels: IntArray): Int {
        if (pixels.isEmpty()) return Color.GRAY
        val step = (pixels.size / 512).coerceAtLeast(1)
        val rs = ArrayList<Int>(520)
        val gs = ArrayList<Int>(520)
        val bs = ArrayList<Int>(520)
        var i = 0
        while (i < pixels.size) {
            val p = pixels[i]
            rs.add((p ushr 16) and 0xFF)
            gs.add((p ushr 8) and 0xFF)
            bs.add(p and 0xFF)
            i += step
        }
        rs.sort()
        gs.sort()
        bs.sort()
        val mid = rs.size / 2
        return (0xFF shl 24) or (rs[mid] shl 16) or (gs[mid] shl 8) or bs[mid]
    }

    private fun loadDetectorBuffer(): ByteBuffer? {
        // 1. Se o usuário importou um modelo customizado válido, tenta-o primeiro, senão usa o modelo embutido
        if (hasImportedModel()) {
            val file = modelFile()
            try {
                FileInputStream(file).use { fis ->
                    val mapped = fis.channel.map(FileChannel.MapMode.READ_ONLY, 0L, file.length())
                    if (isValidDetectorShape(mapped)) return mapped
                }
            } catch (_: Exception) {
            }
        }
        return loadAssetBuffer(ASSET_DETECTOR_PATH)
    }

    private fun isValidDetectorShape(buffer: ByteBuffer): Boolean {
        return try {
            buffer.rewind()
            Interpreter(buffer).use { interp ->
                val inShape = interp.getInputTensor(0).shape()
                val outShape = interp.getOutputTensor(0).shape()
                inShape.contentEquals(intArrayOf(1, DET_SIZE, DET_SIZE, 3)) &&
                    outShape.contentEquals(intArrayOf(1, DET_GRID, DET_GRID, 5))
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun loadAssetBuffer(assetPath: String): ByteBuffer? {
        try {
            context.assets.openFd(assetPath).use { afd ->
                FileInputStream(afd.fileDescriptor).use { fis ->
                    return fis.channel.map(
                        FileChannel.MapMode.READ_ONLY,
                        afd.startOffset,
                        afd.declaredLength
                    )
                }
            }
        } catch (_: Exception) {
        }
        return try {
            context.assets.open(assetPath).use { input ->
                val bytes = input.readBytes()
                ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).apply {
                    put(bytes)
                    rewind()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleBitmap(source: Bitmap, maxDim: Int): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxDim) return source
        val scale = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).roundToInt().coerceAtLeast(1),
            (source.height * scale).roundToInt().coerceAtLeast(1),
            true
        )
    }
}
