package com.somatrem.app.scanner

import android.graphics.Bitmap
import android.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/**
 * Implementação local 100% offline de [DominoTileScanner] baseada em análise de contraste
 * e contagem de componentes conexos circulares (pips/pontos escuros sobre pedras claras).
 *
 * Funciona melhor com pedras claras fotografadas sobre superfície escura ou contrastante,
 * sob boa iluminação uniforme e sem reflexos fortes.
 */
class LocalPipDominoScanner(
    private val maxAnalysisDimension: Int = 640
) : DominoTileScanner {

    override suspend fun scan(bitmap: Bitmap): DominoScanResult = withContext(Dispatchers.Default) {
        try {
            val scaled = scaleBitmap(bitmap, maxAnalysisDimension)
            val width = scaled.width
            val height = scaled.height

            // Recorta a área central correspondente à moldura guia (~80% x 60%)
            val cropLeft = (width * 0.10f).toInt().coerceIn(0, width - 1)
            val cropTop = (height * 0.16f).toInt().coerceIn(0, height - 1)
            val cropWidth = (width * 0.80f).toInt().coerceIn(1, width - cropLeft)
            val cropHeight = (height * 0.68f).toInt().coerceIn(1, height - cropTop)

            val pixels = IntArray(cropWidth * cropHeight)
            scaled.getPixels(pixels, 0, cropWidth, cropLeft, cropTop, cropWidth, cropHeight)

            val lum = IntArray(pixels.size)
            var sum = 0L
            for (i in pixels.indices) {
                val p = pixels[i]
                val y = (0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)).toInt()
                lum[i] = y
                sum += y
            }
            val meanLum = (sum / pixels.size.coerceAtLeast(1)).toInt()

            // Limiar adaptativo para isolar pips escuros dentro de pedras claras
            val pipThreshold = (meanLum * 0.42f).toInt().coerceIn(28, 95)

            // Máscara binária: true para pixel escuro (candidato a pip)
            val darkMask = BooleanArray(pixels.size)
            var darkCount = 0
            for (i in lum.indices) {
                if (lum[i] < pipThreshold) {
                    darkMask[i] = true
                    darkCount++
                }
            }

            val darkRatio = darkCount.toFloat() / pixels.size.coerceAtLeast(1)
            if (darkRatio > 0.72f || darkRatio < 0.002f) {
                if (scaled !== bitmap) scaled.recycle()
                return@withContext DominoScanResult(
                    detectedTileValues = emptyList(),
                    totalPoints = 0,
                    confidence = 0.25f,
                    message = "Contraste insuficiente. Use boa luz e fundo contrastante ou ajuste manualmente.",
                    isLowConfidence = true
                )
            }

            // BFS iterativo para encontrar componentes conexos de pixels escuros
            val visited = BooleanArray(pixels.size)
            val queue = IntArray(pixels.size)
            val areaTotal = cropWidth * cropHeight
            val minPipArea = max(12, (areaTotal * 0.00018f).toInt())
            val maxPipArea = max(minPipArea + 10, (areaTotal * 0.0095f).toInt())

            var validPips = 0
            var candidateBlobs = 0

            for (y in 1 until cropHeight - 1) {
                val rowOffset = y * cropWidth
                for (x in 1 until cropWidth - 1) {
                    val idx = rowOffset + x
                    if (!darkMask[idx] || visited[idx]) continue

                    var head = 0
                    var tail = 0
                    queue[tail++] = idx
                    visited[idx] = true

                    var blobArea = 0
                    var minX = x
                    var maxX = x
                    var minY = y
                    var maxY = y
                    var touchesBorder = false

                    while (head < tail) {
                        val cur = queue[head++]
                        val cy = cur / cropWidth
                        val cx = cur % cropWidth
                        blobArea++
                        if (cx < minX) minX = cx
                        if (cx > maxX) maxX = cx
                        if (cy < minY) minY = cy
                        if (cy > maxY) maxY = cy
                        if (cx == 0 || cy == 0 || cx == cropWidth - 1 || cy == cropHeight - 1) {
                            touchesBorder = true
                        }

                        if (cx > 0) {
                            val n = cur - 1
                            if (darkMask[n] && !visited[n]) {
                                visited[n] = true
                                queue[tail++] = n
                            }
                        }
                        if (cx < cropWidth - 1) {
                            val n = cur + 1
                            if (darkMask[n] && !visited[n]) {
                                visited[n] = true
                                queue[tail++] = n
                            }
                        }
                        if (cy > 0) {
                            val n = cur - cropWidth
                            if (darkMask[n] && !visited[n]) {
                                visited[n] = true
                                queue[tail++] = n
                            }
                        }
                        if (cy < cropHeight - 1) {
                            val n = cur + cropWidth
                            if (darkMask[n] && !visited[n]) {
                                visited[n] = true
                                queue[tail++] = n
                            }
                        }
                    }

                    if (touchesBorder || blobArea < minPipArea || blobArea > maxPipArea) continue
                    candidateBlobs++

                    val bw = (maxX - minX + 1).coerceAtLeast(1)
                    val bh = (maxY - minY + 1).coerceAtLeast(1)
                    val aspect = max(bw, bh).toFloat() / min(bw, bh).toFloat()
                    val fillRatio = blobArea.toFloat() / (bw * bh).toFloat()

                    // Círculo perfeito tem aspect=1.0 e fillRatio ≈ π/4 (0.785)
                    if (aspect <= 1.75f && fillRatio >= 0.42f && fillRatio <= 0.96f) {
                        validPips++
                    }
                }
            }

            if (scaled !== bitmap) scaled.recycle()

            val total = validPips.coerceIn(0, 999)
            val confidence = when {
                validPips == 0 -> 0.30f
                candidateBlobs == 0 -> 0.30f
                else -> {
                    val ratio = validPips.toFloat() / candidateBlobs.toFloat()
                    (0.45f + ratio * 0.40f).coerceIn(0.35f, 0.85f)
                }
            }

            val message = if (confidence >= 0.55f) {
                "Contagem estimada localmente ($validPips ponto${if (validPips == 1) "" else "s"}). Revise antes de confirmar."
            } else {
                "Baixa confiança na leitura automática. Confira as pedras e ajuste o total se necessário."
            }

            DominoScanResult(
                detectedTileValues = if (total > 0) listOf(total) else emptyList(),
                totalPoints = total,
                confidence = confidence,
                message = message,
                isLowConfidence = confidence < 0.55f
            )
        } catch (e: Exception) {
            DominoScanResult(
                detectedTileValues = emptyList(),
                totalPoints = 0,
                confidence = 0.0f,
                message = "Não foi possível analisar a foto. Informe o valor manualmente.",
                isLowConfidence = true
            )
        }
    }

    private fun scaleBitmap(source: Bitmap, maxDim: Int): Bitmap {
        val w = source.width
        val h = source.height
        val largest = max(w, h)
        if (largest <= maxDim) return source
        val scale = maxDim.toFloat() / largest.toFloat()
        val newW = (w * scale).toInt().coerceAtLeast(1)
        val newH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, newW, newH, true)
    }
}
