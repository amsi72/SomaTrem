package com.somatrem.app.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/**
 * Scanner offline aprimorado com segmentação prévia de pedras claras (estilo OpenCV).
 *
 * 1. Isola os retângulos claros/marfim de cada pedra de dominó sobre a mesa.
 * 2. Executa o motor [PipCountingEngine] somente dentro de cada pedra recortada,
 *    evitando que texturas da mesa, dedos ou sombras sejam contados como pontos.
 * 3. Desenha bordas ciano em volta de cada pedra encontrada e círculos verdes numerados nos pips.
 */
class TileSegmentedDominoScanner(
    private val maxAnalysisDimension: Int = 960
) : DominoTileScanner {

    override suspend fun scan(bitmap: Bitmap): DominoScanResult = withContext(Dispatchers.Default) {
        try {
            val scaled = scaleBitmap(bitmap, maxAnalysisDimension)
            val width = scaled.width
            val height = scaled.height
            val pixels = IntArray(width * height)
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)

            val tileBoxes = segmentBrightTileBoxes(pixels, width, height)

            val annotated = scaled.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(annotated)
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                style = Paint.Style.STROKE
                strokeWidth = max(3f, min(width, height) * 0.0045f)
            }
            val pipStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E676")
                style = Paint.Style.STROKE
                strokeWidth = max(2.5f, min(width, height) * 0.0038f)
            }
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(175, 0, 0, 0)
                style = Paint.Style.FILL
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E676")
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                textSize = max(13f, min(width, height) * 0.019f)
            }

            val allPips = mutableListOf<DetectedPip>()
            val tileValues = mutableListOf<Int>()

            if (tileBoxes.isNotEmpty()) {
                for (box in tileBoxes) {
                    canvas.drawRect(box, boxPaint)
                    val cw = box.width()
                    val ch = box.height()
                    if (cw < 24 || ch < 24) continue
                    val cropPixels = IntArray(cw * ch)
                    scaled.getPixels(cropPixels, 0, cw, box.left, box.top, cw, ch)
                    val res = PipCountingEngine.countPips(cropPixels, cw, ch)
                    tileValues.add(res.pips.size)
                    res.pips.forEach { pip ->
                        allPips.add(
                            pip.copy(
                                cx = pip.cx + box.left,
                                cy = pip.cy + box.top
                            )
                        )
                    }
                }
            } else {
                // Fallback direto para imagem completa quando pedras estão muito próximas da borda ou encostadas
                val res = PipCountingEngine.countPips(pixels, width, height)
                allPips.addAll(res.pips)
            }

            allPips.forEachIndexed { idx, pip ->
                val r = max(6f, pip.radius * 1.2f)
                canvas.drawCircle(pip.cx, pip.cy, r, pipStrokePaint)
                val label = (idx + 1).toString()
                val labelY = pip.cy - r - 3f
                val tw = textPaint.measureText(label)
                if (labelY - textPaint.textSize > 0f) {
                    canvas.drawRoundRect(
                        pip.cx - tw * 0.65f,
                        labelY - textPaint.textSize * 0.9f,
                        pip.cx + tw * 0.65f,
                        labelY + 2f,
                        4f,
                        4f,
                        bgPaint
                    )
                    canvas.drawText(label, pip.cx, labelY, textPaint)
                }
            }

            if (scaled !== bitmap) scaled.recycle()

            val total = allPips.size.coerceIn(0, 999)
            val confidence = when {
                tileBoxes.isNotEmpty() && total > 0 -> 0.78f
                total > 0 -> 0.56f
                else -> 0.25f
            }

            val message = if (tileBoxes.isNotEmpty()) {
                "Offline: ${tileBoxes.size} região(ões) de pedra em ciano e $total ponto(s) numerado(s) em verde."
            } else {
                "Offline: $total ponto(s) detectado(s). Para melhor resultado, separe as pedras sobre fundo escuro."
            }

            DominoScanResult(
                detectedTileValues = tileValues,
                totalPoints = total,
                confidence = confidence,
                message = message,
                isLowConfidence = confidence < 0.55f,
                annotatedBitmap = annotated,
                engineUsed = ScanEngineMode.TILE_SEGMENTED
            )
        } catch (_: Exception) {
            DominoScanResult(
                detectedTileValues = emptyList(),
                totalPoints = 0,
                confidence = 0f,
                message = "Não foi possível segmentar as pedras. Tente Alto Contraste ou ajuste manualmente.",
                isLowConfidence = true,
                engineUsed = ScanEngineMode.TILE_SEGMENTED
            )
        }
    }

    private fun segmentBrightTileBoxes(pixels: IntArray, width: Int, height: Int): List<Rect> {
        val total = width * height
        val lum = IntArray(total)
        val sat = IntArray(total)
        var lumSum = 0L
        for (i in 0 until total) {
            val p = pixels[i]
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            val y = (0.299f * r + 0.587f * g + 0.114f * b).toInt()
            lum[i] = y
            lumSum += y
            val mx = max(r, max(g, b))
            val mn = min(r, min(g, b))
            sat[i] = if (mx == 0) 0 else ((mx - mn) * 255) / mx
        }
        val meanLum = (lumSum / total.coerceAtLeast(1)).toInt()
        // Em mesas claras/bege, o contraste global com a pedra é baixo — delega direto ao motor v2 na foto inteira
        if (meanLum >= 145) return emptyList()
        val brightThreshold = (meanLum + 18).coerceIn(135, 205)

        val mask = BooleanArray(total)
        for (i in 0 until total) {
            if (lum[i] >= brightThreshold && sat[i] <= 65) {
                mask[i] = true
            }
        }

        val visited = BooleanArray(total)
        val queue = IntArray(total)
        val minTileArea = (total * 0.012f).toInt().coerceAtLeast(1200)
        val maxTileArea = (total * 0.85f).toInt()
        val boxes = mutableListOf<Rect>()

        for (y in 2 until height - 2) {
            val rowOff = y * width
            for (x in 2 until width - 2) {
                val idx = rowOff + x
                if (!mask[idx] || visited[idx]) continue

                var head = 0
                var tail = 0
                queue[tail++] = idx
                visited[idx] = true

                var area = 0
                var minX = x
                var maxX = x
                var minY = y
                var maxY = y

                while (head < tail) {
                    val cur = queue[head++]
                    val cy = cur / width
                    val cx = cur % width
                    area++
                    if (cx < minX) minX = cx
                    if (cx > maxX) maxX = cx
                    if (cy < minY) minY = cy
                    if (cy > maxY) maxY = cy

                    if (cx > 0) {
                        val n = cur - 1
                        if (mask[n] && !visited[n]) {
                            visited[n] = true
                            queue[tail++] = n
                        }
                    }
                    if (cx < width - 1) {
                        val n = cur + 1
                        if (mask[n] && !visited[n]) {
                            visited[n] = true
                            queue[tail++] = n
                        }
                    }
                    if (cy > 0) {
                        val n = cur - width
                        if (mask[n] && !visited[n]) {
                            visited[n] = true
                            queue[tail++] = n
                        }
                    }
                    if (cy < height - 1) {
                        val n = cur + width
                        if (mask[n] && !visited[n]) {
                            visited[n] = true
                            queue[tail++] = n
                        }
                    }
                }

                if (area < minTileArea || area > maxTileArea) continue
                val pad = 14
                boxes.add(
                    Rect(
                        (minX - pad).coerceAtLeast(0),
                        (minY - pad).coerceAtLeast(0),
                        (maxX + pad).coerceAtMost(width - 1),
                        (maxY + pad).coerceAtMost(height - 1)
                    )
                )
            }
        }
        return boxes
    }

    private fun scaleBitmap(source: Bitmap, maxDim: Int): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxDim) return source
        val scale = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }
}
