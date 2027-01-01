package com.somatrem.app.scanner

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class DetectedPip(
    val cx: Float,
    val cy: Float,
    val radius: Float,
    val area: Int
)

data class PipEngineResult(
    val pips: List<DetectedPip>,
    val confidence: Float
)

/**
 * Motor determinístico e independente de câmera/dispositivo para contagem de pips de dominó.
 * Sem dependências de Android (Bitmap/Color) para ser testável diretamente na JVM.
 *
 * Pipeline:
 * 1. Luminância + saturação a partir de pixels ARGB
 * 2. Suavização 3×3 contra ruído de sensor e sharpening agressivo
 * 3. Normalização de contraste por percentil (P2–P98) contra exposição/HDR variáveis
 * 4. Imagens integrais (soma e soma dos quadrados) para limiarização adaptativa de Sauvola O(1)
 * 5. Detecção dupla: pips escuros (Sauvola) + pips coloridos (saturação em fundo claro)
 * 6. Validação geométrica (razão de aspecto, preenchimento) + anel brilhante ao redor (8 direções)
 * 7. Filtragem por área mediana para eliminar ruído/sombras e isolar apenas os pontos reais
 */
object PipCountingEngine {

    fun countPips(argbPixels: IntArray, width: Int, height: Int): PipEngineResult {
        if (width < 24 || height < 24 || argbPixels.size < width * height) {
            return PipEngineResult(emptyList(), 0f)
        }
        val total = width * height

        // 1. Extrai luminância e saturação brutas
        val rawLum = FloatArray(total)
        val sat = IntArray(total)
        for (i in 0 until total) {
            val p = argbPixels[i]
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            rawLum[i] = 0.299f * r + 0.587f * g + 0.114f * b
            val mx = max(r, max(g, b))
            val mn = min(r, min(g, b))
            sat[i] = if (mx == 0) 0 else ((mx - mn) * 255) / mx
        }

        // 2. Suavização 3×3 contra ruído ISO e sharpening variável entre câmeras
        val blurred = boxBlur3x3(rawLum, width, height)

        // 3. Normalização de contraste por percentil (P2–P98)
        val lum = normalizeByPercentiles(blurred)

        // 4. Imagens integrais de luminância e luminância² para Sauvola O(1)
        val stride = width + 1
        val integral = DoubleArray(stride * (height + 1))
        val integralSq = DoubleArray(stride * (height + 1))
        for (y in 1..height) {
            var rowSum = 0.0
            var rowSqSum = 0.0
            val srcRow = (y - 1) * width
            val dstRow = y * stride
            val prevRow = (y - 1) * stride
            for (x in 1..width) {
                val v = lum[srcRow + (x - 1)].toDouble()
                rowSum += v
                rowSqSum += v * v
                integral[dstRow + x] = integral[prevRow + x] + rowSum
                integralSq[dstRow + x] = integralSq[prevRow + x] + rowSqSum
            }
        }

        // Janela local proporcional ao tamanho da imagem (independente da resolução)
        val minDim = min(width, height)
        val winRadius = (minDim / 30).coerceIn(10, 28)
        val marginX = (width * 0.02f).toInt().coerceAtLeast(2)
        val marginY = (height * 0.02f).toInt().coerceAtLeast(2)

        // 5. Máscara de candidatos a pip (Sauvola para pretos/escuros + saturação para coloridos)
        val candidateMask = BooleanArray(total)
        val sauvolaK = 0.22
        val sauvolaR = 128.0

        for (y in marginY until height - marginY) {
            val y0 = (y - winRadius).coerceAtLeast(0)
            val y1 = (y + winRadius).coerceAtMost(height - 1)
            val rowOff = y * width
            for (x in marginX until width - marginX) {
                val x0 = (x - winRadius).coerceAtLeast(0)
                val x1 = (x + winRadius).coerceAtMost(width - 1)
                val count = ((x1 - x0 + 1) * (y1 - y0 + 1)).toDouble()

                val sum = integral[(y1 + 1) * stride + (x1 + 1)] -
                    integral[y0 * stride + (x1 + 1)] -
                    integral[(y1 + 1) * stride + x0] +
                    integral[y0 * stride + x0]
                val sqSum = integralSq[(y1 + 1) * stride + (x1 + 1)] -
                    integralSq[y0 * stride + (x1 + 1)] -
                    integralSq[(y1 + 1) * stride + x0] +
                    integralSq[y0 * stride + x0]

                val mean = sum / count
                // Ignora áreas de fundo/mesa escura fora das pedras claras de dominó
                if (mean < 120.0) continue

                val variance = (sqSum / count - mean * mean).coerceAtLeast(0.0)
                val stdDev = sqrt(variance)
                val threshold = mean * (1.0 + sauvolaK * (stdDev / sauvolaR - 1.0))

                val idx = rowOff + x
                val curLum = lum[idx].toDouble()
                val curSat = sat[idx]

                val isDarkPip = curLum < threshold && curLum < (mean - 18.0)
                val isColoredPip = mean >= 135.0 && curSat >= 58 && curLum < (mean - 8.0)

                if (isDarkPip || isColoredPip) {
                    candidateMask[idx] = true
                }
            }
        }

        // 6. Componentes conexos (BFS iterativo) com validação geométrica e de anel brilhante
        val visited = BooleanArray(total)
        val queue = IntArray(total)
        val minArea = max(14, (total * 0.000045f).toInt())
        val maxArea = max(minArea + 24, (total * 0.0042f).toInt())

        val candidates = ArrayList<DetectedPip>()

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
                var lumSum = 0.0
                var touchesBorder = false

                while (head < tail) {
                    val cur = queue[head++]
                    val cy = cur / width
                    val cx = cur % width
                    area++
                    sumX += cx
                    sumY += cy
                    lumSum += lum[cur]
                    if (cx < minX) minX = cx
                    if (cx > maxX) maxX = cx
                    if (cy < minY) minY = cy
                    if (cy > maxY) maxY = cy
                    if (cx <= 1 || cy <= 1 || cx >= width - 2 || cy >= height - 2) {
                        touchesBorder = true
                    }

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

                if (touchesBorder || area < minArea || area > maxArea) continue

                val bw = (maxX - minX + 1).coerceAtLeast(1)
                val bh = (maxY - minY + 1).coerceAtLeast(1)
                val aspect = max(bw, bh).toFloat() / min(bw, bh).toFloat()
                val fillRatio = area.toFloat() / (bw * bh).toFloat()

                // Círculo ideal: aspect=1.0, fillRatio≈0.785. Rejeita divisórias longas e ruído fino.
                if (aspect > 1.75f || fillRatio !in 0.44f..0.97f) continue

                val cx = sumX.toFloat() / area
                val cy = sumY.toFloat() / area
                val radius = (bw + bh) / 4f
                val blobMeanLum = (lumSum / area).toFloat()

                // Verifica anel brilhante ao redor do pip (8 direções) para rejeitar sombras e bordas
                if (!hasBrightSurroundingRing(lum, sat, width, height, cx, cy, radius, blobMeanLum)) {
                    continue
                }

                candidates.add(DetectedPip(cx = cx, cy = cy, radius = radius, area = area))
            }
        }

        // 7. Filtragem modal por área mediana (todos os pips de dominó têm tamanho parecido)
        val filtered = if (candidates.size >= 4) {
            val sortedAreas = candidates.map { it.area }.sorted()
            val medianArea = sortedAreas[sortedAreas.size / 2].toFloat()
            candidates.filter { pip ->
                pip.area >= medianArea * 0.34f && pip.area <= medianArea * 2.35f
            }
        } else {
            candidates
        }

        val ordered = filtered.sortedWith(compareBy<DetectedPip> { (it.cy / 40f).toInt() }.thenBy { it.cx })

        val confidence = when {
            ordered.isEmpty() -> 0.25f
            candidates.isEmpty() -> 0.25f
            else -> {
                val consistency = ordered.size.toFloat() / candidates.size.toFloat()
                (0.50f + consistency * 0.42f).coerceIn(0.35f, 0.92f)
            }
        }

        return PipEngineResult(pips = ordered, confidence = confidence)
    }

    private fun boxBlur3x3(src: FloatArray, width: Int, height: Int): FloatArray {
        val dst = FloatArray(src.size)
        for (y in 0 until height) {
            val y0 = (y - 1).coerceAtLeast(0)
            val y1 = (y + 1).coerceAtMost(height - 1)
            for (x in 0 until width) {
                val x0 = (x - 1).coerceAtLeast(0)
                val x1 = (x + 1).coerceAtMost(width - 1)
                var sum = 0f
                var cnt = 0
                for (ny in y0..y1) {
                    val row = ny * width
                    for (nx in x0..x1) {
                        sum += src[row + nx]
                        cnt++
                    }
                }
                dst[y * width + x] = sum / cnt
            }
        }
        return dst
    }

    private fun normalizeByPercentiles(src: FloatArray): FloatArray {
        val hist = IntArray(256)
        for (v in src) {
            val bin = v.toInt().coerceIn(0, 255)
            hist[bin]++
        }
        val n = src.size
        val lowTarget = (n * 0.02f).toInt()
        val highTarget = (n * 0.98f).toInt()

        var acc = 0
        var pLow = 0
        for (i in 0..255) {
            acc += hist[i]
            if (acc >= lowTarget) {
                pLow = i
                break
            }
        }

        acc = 0
        var pHigh = 255
        for (i in 0..255) {
            acc += hist[i]
            if (acc >= highTarget) {
                pHigh = i
                break
            }
        }

        val span = (pHigh - pLow).coerceAtLeast(1).toFloat()
        if (span >= 230f) return src

        val dst = FloatArray(src.size)
        for (i in src.indices) {
            dst[i] = (((src[i] - pLow) / span) * 255f).coerceIn(0f, 255f)
        }
        return dst
    }

    private fun hasBrightSurroundingRing(
        lum: FloatArray,
        sat: IntArray,
        width: Int,
        height: Int,
        cx: Float,
        cy: Float,
        radius: Float,
        blobMeanLum: Float
    ): Boolean {
        val ringDist = max(radius * 1.48f, radius + 3.5f)
        val dx = arrayOf(1f, 0.707f, 0f, -0.707f, -1f, -0.707f, 0f, 0.707f)
        val dy = arrayOf(0f, 0.707f, 1f, 0.707f, 0f, -0.707f, -1f, -0.707f)

        var brightCount = 0
        var sampledCount = 0
        for (i in 0 until 8) {
            val sx = (cx + dx[i] * ringDist).toInt()
            val sy = (cy + dy[i] * ringDist).toInt()
            if (sx < 0 || sy < 0 || sx >= width || sy >= height) continue
            sampledCount++
            val idx = sy * width + sx
            val nLum = lum[idx]
            val nSat = sat[idx]
            // Vizinhança deve ser clara (face da pedra) e mais luminosa que o ponto
            if (nLum >= 120f && (nLum > blobMeanLum + 14f || (nSat < 55 && nLum > blobMeanLum + 6f))) {
                brightCount++
            }
        }
        if (sampledCount < 6) return false
        return brightCount >= 6
    }
}
