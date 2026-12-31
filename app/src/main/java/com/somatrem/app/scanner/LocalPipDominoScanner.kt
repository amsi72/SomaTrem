package com.somatrem.app.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/**
 * Implementação local 100% offline de [DominoTileScanner] usando binarização adaptativa
 * por imagem integral (local mean) + filtragem modal por área circular.
 *
 * Suporta tanto pips pretos quanto pips coloridos (conjuntos duplo-12 de Mexican Train)
 * em toda a área da foto (ângulo aberto), devolvendo uma imagem anotada com marcadores
 * verdes sobre cada ponto detectado para conferência rápida.
 */
class LocalPipDominoScanner(
    private val maxAnalysisDimension: Int = 960
) : DominoTileScanner {

    private data class PipBlob(
        val cx: Float,
        val cy: Float,
        val radius: Float,
        val area: Int
    )

    override suspend fun scan(bitmap: Bitmap): DominoScanResult = withContext(Dispatchers.Default) {
        try {
            val scaled = scaleBitmap(bitmap, maxAnalysisDimension)
            val width = scaled.width
            val height = scaled.height
            val totalPixels = width * height

            val pixels = IntArray(totalPixels)
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)

            // Luminância e saturação auxiliam a detectar tanto pips pretos quanto coloridos em pedras claras
            val lum = IntArray(totalPixels)
            val sat = IntArray(totalPixels)
            for (i in 0 until totalPixels) {
                val p = pixels[i]
                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                lum[i] = (0.299f * r + 0.587f * g + 0.114f * b).toInt()
                val mx = max(r, max(g, b))
                val mn = min(r, min(g, b))
                sat[i] = if (mx == 0) 0 else ((mx - mn) * 255) / mx
            }

            // Imagem integral de luminância para média local ultra-rápida O(1)
            val stride = width + 1
            val integral = LongArray(stride * (height + 1))
            for (y in 1..height) {
                var rowSum = 0L
                val srcRow = (y - 1) * width
                val dstRow = y * stride
                val prevRow = (y - 1) * stride
                for (x in 1..width) {
                    rowSum += lum[srcRow + (x - 1)]
                    integral[dstRow + x] = integral[prevRow + x] + rowSum
                }
            }

            // Janela adaptativa proporcional ao tamanho da imagem (~1/30 da menor dimensão)
            val radiusWin = (min(width, height) / 34).coerceIn(10, 24)

            val candidateMask = BooleanArray(totalPixels)
            val marginX = (width * 0.015f).toInt().coerceAtLeast(1)
            val marginY = (height * 0.015f).toInt().coerceAtLeast(1)

            for (y in marginY until height - marginY) {
                val y0 = (y - radiusWin).coerceAtLeast(0)
                val y1 = (y + radiusWin).coerceAtMost(height - 1)
                val rowOff = y * width
                for (x in marginX until width - marginX) {
                    val x0 = (x - radiusWin).coerceAtLeast(0)
                    val x1 = (x + radiusWin).coerceAtMost(width - 1)
                    val count = (x1 - x0 + 1) * (y1 - y0 + 1)
                    val sum = integral[(y1 + 1) * stride + (x1 + 1)] -
                        integral[y0 * stride + (x1 + 1)] -
                        integral[(y1 + 1) * stride + x0] +
                        integral[y0 * stride + x0]
                    val localMean = (sum / count).toInt()
                    val idx = rowOff + x
                    val curLum = lum[idx]
                    val curSat = sat[idx]

                    // Pips escuros/coloridos dentro de superfície mais clara (pedra de dominó)
                    val isDarkerThanLocal = localMean >= 85 && curLum < (localMean - 22)
                    val isColoredPipOnTile = localMean >= 115 && curSat > 70 && curLum < (localMean - 10)
                    if (isDarkerThanLocal || isColoredPipOnTile) {
                        candidateMask[idx] = true
                    }
                }
            }

            // Componentes conexos (BFS iterativo)
            val visited = BooleanArray(totalPixels)
            val queue = IntArray(totalPixels)
            val minArea = max(14, (totalPixels * 0.00004f).toInt())
            val maxArea = max(minArea + 20, (totalPixels * 0.0038f).toInt())

            val rawBlobs = ArrayList<PipBlob>()

            for (y in marginY until height - marginY) {
                val rowOff = y * width
                for (x in marginX until width - marginX) {
                    val idx = rowOff + x
                    if (!candidateMask[idx] || visited[idx]) continue

                    var head = 0
                    var tail = 0
                    queue[tail++] = idx
                    visited[idx] = true

                    var area = 0
                    var minX = x
                    var maxX = x
                    var minY = y
                    var maxY = y
                    var sumX = 0L
                    var sumY = 0L

                    while (head < tail) {
                        val cur = queue[head++]
                        val cy = cur / width
                        val cx = cur % width
                        area++
                        sumX += cx
                        sumY += cy
                        if (cx < minX) minX = cx
                        if (cx > maxX) maxX = cx
                        if (cy < minY) minY = cy
                        if (cy > maxY) maxY = cy

                        if (cx > 0) {
                            val n = cur - 1
                            if (candidateMask[n] && !visited[n]) {
                                visited[n] = true
                                queue[tail++] = n
                            }
                        }
                        if (cx < width - 1) {
                            val n = cur + 1
                            if (candidateMask[n] && !visited[n]) {
                                visited[n] = true
                                queue[tail++] = n
                            }
                        }
                        if (cy > 0) {
                            val n = cur - width
                            if (candidateMask[n] && !visited[n]) {
                                visited[n] = true
                                queue[tail++] = n
                            }
                        }
                        if (cy < height - 1) {
                            val n = cur + width
                            if (candidateMask[n] && !visited[n]) {
                                visited[n] = true
                                queue[tail++] = n
                            }
                        }
                    }

                    if (area < minArea || area > maxArea) continue

                    val bw = (maxX - minX + 1).coerceAtLeast(1)
                    val bh = (maxY - minY + 1).coerceAtLeast(1)
                    val aspect = max(bw, bh).toFloat() / min(bw, bh).toFloat()
                    val fillRatio = area.toFloat() / (bw * bh).toFloat()

                    // Rejeita linhas divisórias (muito alongadas) e ruído irregular
                    if (aspect <= 1.85f && fillRatio in 0.40f..0.98f) {
                        rawBlobs.add(
                            PipBlob(
                                cx = sumX.toFloat() / area,
                                cy = sumY.toFloat() / area,
                                radius = (bw + bh) / 4f,
                                area = area
                            )
                        )
                    }
                }
            }

            // Filtro modal/mediano por área para eliminar sujeira e reflexos de tamanhos díspares
            val filteredBlobs = if (rawBlobs.size >= 4) {
                val sortedAreas = rawBlobs.map { it.area }.sorted()
                val medianArea = sortedAreas[sortedAreas.size / 2].toFloat()
                rawBlobs.filter { blob ->
                    blob.area >= medianArea * 0.30f && blob.area <= medianArea * 2.60f
                }
            } else {
                rawBlobs
            }

            val totalPips = filteredBlobs.size.coerceIn(0, 999)

            // Gera imagem anotada com círculos verdes nos pontos detectados
            val annotated = scaled.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(annotated)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E676")
                style = Paint.Style.STROKE
                strokeWidth = max(3f, min(width, height) * 0.0045f)
            }
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E676")
                style = Paint.Style.FILL
            }
            for (blob in filteredBlobs) {
                val r = max(6f, blob.radius * 1.15f)
                canvas.drawCircle(blob.cx, blob.cy, r, strokePaint)
                canvas.drawCircle(blob.cx, blob.cy, max(2f, r * 0.22f), dotPaint)
            }

            if (scaled !== bitmap) scaled.recycle()

            val confidence = when {
                totalPips == 0 -> 0.25f
                rawBlobs.isEmpty() -> 0.25f
                else -> {
                    val consistency = filteredBlobs.size.toFloat() / rawBlobs.size.toFloat()
                    (0.42f + consistency * 0.48f).coerceIn(0.35f, 0.90f)
                }
            }

            val message = if (confidence >= 0.55f) {
                "Pontos detectados: $totalPips (marcados em verde). Confira e ajuste se necessário."
            } else {
                "Baixa confiança ($totalPips ponto${if (totalPips == 1) "" else "s"} marcado${if (totalPips == 1) "" else "s"}). Ajuste manualmente ou tire nova foto."
            }

            DominoScanResult(
                detectedTileValues = if (totalPips > 0) listOf(totalPips) else emptyList(),
                totalPoints = totalPips,
                confidence = confidence,
                message = message,
                isLowConfidence = confidence < 0.55f,
                annotatedBitmap = annotated
            )
        } catch (_: Exception) {
            DominoScanResult(
                detectedTileValues = emptyList(),
                totalPoints = 0,
                confidence = 0.0f,
                message = "Não foi possível analisar a foto. Informe o valor manualmente.",
                isLowConfidence = true,
                annotatedBitmap = null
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
