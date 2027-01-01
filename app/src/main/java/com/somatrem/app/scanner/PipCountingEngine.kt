package com.somatrem.app.scanner

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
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
 * Motor determinístico e independente de câmera para contagem de pips de dominó.
 *
 * Arquitetura v2 (independente de câmera, exposição, balanço de branco e cor dos pips):
 * 1. Estimativa local do branco/marfim da pedra em grade grossa (P82–P100 com viés neutro),
 *    interpolada bilinearmente — imune a aglomerações densas (9..12 pips) e sombras de mesa.
 * 2. Distância perceptual por pixel (RGB ponderado + queda de luminância nítida + canais
 *    oponentes R-G e Y-B), sem borramento de croma para impedir que a subamostragem JPEG 4:2:0
 *    funda pips laranja/vermelhos vizinhos.
 * 3. Detecção de componentes conexos com:
 *    - Validação de círculo único + anel claro ao redor (pips de 0 a 12 em qualquer cor, incluindo amarelo).
 *    - Divisor automático por Transformada de Distância (Chamfer DT) + pico de queda de luminância
 *      para separar 2 ou 3 pips encostados ou ligeiramente fundidos.
 * 4. Filtro mediano em duas camadas: aceita pips coloridos menores junto a pips escuros maiores
 *    na mesma pedra (0.25x..3.20x) enquanto bloqueia falsos picos de sombra de borda/chanfro.
 */
object PipCountingEngine {

    private data class CandidateEntry(
        val pip: DetectedPip,
        val fromSplit: Boolean
    )

    fun countPips(argbPixels: IntArray, width: Int, height: Int): PipEngineResult {
        if (width < 24 || height < 24 || argbPixels.size < width * height) {
            return PipEngineResult(emptyList(), 0f)
        }
        val total = width * height

        // 1. Extrai canais RGB, luminância nítida e saturação
        val rArr = FloatArray(total)
        val gArr = FloatArray(total)
        val bArr = FloatArray(total)
        val lumRaw = FloatArray(total)
        val sat = IntArray(total)

        for (i in 0 until total) {
            val p = argbPixels[i]
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            rArr[i] = r.toFloat()
            gArr[i] = g.toFloat()
            bArr[i] = b.toFloat()
            lumRaw[i] = 0.299f * r + 0.587f * g + 0.114f * b
            val mx = max(r, max(g, b))
            val mn = min(r, min(g, b))
            sat[i] = if (mx == 0) 0 else ((mx - mn) * 255) / mx
        }

        // 2. Fundo claro local em grade grossa (P82–P100 neutro-brilhante)
        val cell = (min(width, height) / 10).coerceAtLeast(24)
        val gw = ((width + cell - 1) / cell).coerceAtLeast(1)
        val gh = ((height + cell - 1) / cell).coerceAtLeast(1)
        val bgR = FloatArray(gw * gh)
        val bgG = FloatArray(gw * gh)
        val bgB = FloatArray(gw * gh)
        val sampleStep = (cell / 12).coerceAtLeast(1)

        val scores = ArrayList<Long>((cell / sampleStep + 2) * (cell / sampleStep + 2))
        for (gy in 0 until gh) {
            val y0 = gy * cell
            val y1 = min(height, y0 + cell)
            for (gx in 0 until gw) {
                val x0 = gx * cell
                val x1 = min(width, x0 + cell)
                scores.clear()
                var y = y0
                while (y < y1) {
                    val row = y * width
                    var x = x0
                    while (x < x1) {
                        val idx = row + x
                        // Favorece pixels claros e neutros (superfície da pedra, não pips coloridos)
                        val scoreInt = ((lumRaw[idx] - sat[idx] * 0.22f) * 10f).toInt().coerceIn(-5000, 5000) + 5000
                        scores.add((scoreInt.toLong() shl 32) or (idx.toLong() and 0xFFFFFFFFL))
                        x += sampleStep
                    }
                    y += sampleStep
                }
                if (scores.isEmpty()) continue
                scores.sort()
                val startIdx = (scores.size * 0.82f).toInt().coerceIn(0, scores.size - 1)
                var sr = 0f
                var sg = 0f
                var sb = 0f
                var cnt = 0
                for (k in startIdx until scores.size) {
                    val pxIdx = (scores[k] and 0xFFFFFFFFL).toInt()
                    sr += rArr[pxIdx]
                    sg += gArr[pxIdx]
                    sb += bArr[pxIdx]
                    cnt++
                }
                val gIdx = gy * gw + gx
                val inv = if (cnt > 0) 1f / cnt else 0f
                bgR[gIdx] = sr * inv
                bgG[gIdx] = sg * inv
                bgB[gIdx] = sb * inv
            }
        }

        // 3. Mapa de distância perceptual contra o fundo claro interpolado bilinearmente
        val lumDrop = FloatArray(total)
        val candidateMask = BooleanArray(total)
        val marginX = (width * 0.015f).toInt().coerceAtLeast(2)
        val marginY = (height * 0.015f).toInt().coerceAtLeast(2)

        for (y in 0 until height) {
            val fy = y.toFloat() / cell - 0.5f
            val gy0 = floor(fy).toInt().coerceIn(0, gh - 1)
            val gy1 = (gy0 + 1).coerceAtMost(gh - 1)
            val wy = (fy - gy0).coerceIn(0f, 1f)
            val invWy = 1f - wy
            val row = y * width
            val inY = y in marginY until (height - marginY)

            for (x in 0 until width) {
                val fx = x.toFloat() / cell - 0.5f
                val gx0 = floor(fx).toInt().coerceIn(0, gw - 1)
                val gx1 = (gx0 + 1).coerceAtMost(gw - 1)
                val wx = (fx - gx0).coerceIn(0f, 1f)
                val invWx = 1f - wx

                val i00 = gy0 * gw + gx0
                val i10 = gy0 * gw + gx1
                val i01 = gy1 * gw + gx0
                val i11 = gy1 * gw + gx1

                val w00 = invWx * invWy
                val w10 = wx * invWy
                val w01 = invWx * wy
                val w11 = wx * wy

                val br = w00 * bgR[i00] + w10 * bgR[i10] + w01 * bgR[i01] + w11 * bgR[i11]
                val bg = w00 * bgG[i00] + w10 * bgG[i10] + w01 * bgG[i01] + w11 * bgG[i11]
                val bb = w00 * bgB[i00] + w10 * bgB[i10] + w01 * bgB[i01] + w11 * bgB[i11]
                val bl = 0.299f * br + 0.587f * bg + 0.114f * bb

                val idx = row + x
                if (bl < 105f) continue

                val dl = bl - lumRaw[idx]
                lumDrop[idx] = dl
                if (!inY || x < marginX || x >= width - marginX || dl < -15f) continue

                val r = rArr[idx]
                val g = gArr[idx]
                val b = bArr[idx]
                val dr = br - r
                val dg = bg - g
                val db = bb - b

                val cdist = sqrt(0.30f * dr * dr + 0.50f * dg * dg + 0.20f * db * db)
                val rgDiff = abs((r - g) - (br - bg))
                val ybDiff = abs(0.5f * (r + g) - b - (0.5f * (br + bg) - bb))
                val chromaD = sqrt(rgDiff * rgDiff + ybDiff * ybDiff)
                val dist = 0.72f * cdist + 0.45f * max(0f, dl) + 0.28f * chromaD

                if ((dist >= 56f && dl >= 26f) || (dist >= 78f && dl >= 10f)) {
                    candidateMask[idx] = true
                }
            }
        }

        // 4. Componentes conexos (BFS) + divisor automático por Chamfer DT para pips encostados
        val visited = BooleanArray(total)
        val queue = IntArray(total)
        val minArea = max(10, (total * 0.000028f).toInt())
        val maxArea = max(minArea + 24, (total * 0.015f).toInt())

        val entries = ArrayList<CandidateEntry>()
        var rejectedBlobs = 0

        for (y in marginY until height - marginY) {
            val rowOff = y * width
            for (x in marginX until width - marginX) {
                val startIdx = rowOff + x
                if (!candidateMask[startIdx] || visited[startIdx]) continue

                var head = 0
                var tail = 0
                queue[tail++] = startIdx
                visited[startIdx] = true

                var minX = x
                var maxX = x
                var minY = y
                var maxY = y
                var sumX = 0L
                var sumY = 0L
                var touchesBorder = false

                while (head < tail) {
                    val cur = queue[head++]
                    val cy = cur / width
                    val cx = cur % width
                    sumX += cx
                    sumY += cy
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

                val area = tail
                if (touchesBorder || area < minArea || area > maxArea) {
                    rejectedBlobs++
                    continue
                }

                val bw = (maxX - minX + 1).coerceAtLeast(1)
                val bh = (maxY - minY + 1).coerceAtLeast(1)
                val aspect = max(bw, bh).toFloat() / min(bw, bh).toFloat()
                val fillRatio = area.toFloat() / (bw * bh).toFloat()

                // Rejeita barras divisórias muito longas
                if (aspect > 3.55f) {
                    rejectedBlobs++
                    continue
                }

                if (aspect <= 1.85f && fillRatio in 0.42f..0.98f) {
                    val cx = sumX.toFloat() / area
                    val cy = sumY.toFloat() / area
                    val radius = (bw + bh) / 4f
                    if (hasBrightSurroundingRing(candidateMask, lumRaw, width, height, cx, cy, radius, 1.32f, 2.5f)) {
                        entries.add(CandidateEntry(DetectedPip(cx, cy, radius, area), fromSplit = false))
                    } else {
                        rejectedBlobs++
                    }
                } else if (fillRatio >= 0.48f) {
                    val splitPips = splitTouchingPips(
                        queue = queue,
                        count = area,
                        minX = minX,
                        minY = minY,
                        bw = bw,
                        bh = bh,
                        imgWidth = width,
                        imgHeight = height,
                        candidateMask = candidateMask,
                        lumRaw = lumRaw,
                        lumDrop = lumDrop
                    )
                    if (splitPips.isNotEmpty()) {
                        for (pip in splitPips) {
                            entries.add(CandidateEntry(pip, fromSplit = true))
                        }
                    } else {
                        rejectedBlobs++
                    }
                } else {
                    rejectedBlobs++
                }
            }
        }

        // 5. Filtro mediano em duas camadas:
        //    - Círculos únicos aceitam [0.25x..3.20x] da mediana (laranja pequeno + roxo grande na mesma pedra).
        //    - Picos oriundos de divisão exigem >= 0.45x da área e >= 0.62x do raio medianos para descartar chanfros.
        val refEntries = entries.filter { !it.fromSplit }.ifEmpty { entries }
        val filtered = if (refEntries.size >= 4) {
            val sortedAreas = refEntries.map { it.pip.area }.sorted()
            val medianArea = sortedAreas[sortedAreas.size / 2].toFloat()
            val sortedRadii = refEntries.map { it.pip.radius }.sorted()
            val medianRadius = sortedRadii[sortedRadii.size / 2]

            entries.filter { entry ->
                val a = entry.pip.area
                if (entry.fromSplit) {
                    a >= medianArea * 0.45f &&
                        a <= medianArea * 3.20f &&
                        entry.pip.radius >= medianRadius * 0.62f
                } else {
                    a >= medianArea * 0.25f && a <= medianArea * 3.20f
                }
            }.map { it.pip }
        } else {
            entries.map { it.pip }
        }

        val ordered = filtered.sortedWith(compareBy<DetectedPip> { (it.cy / 40f).toInt() }.thenBy { it.cx })

        val confidence = when {
            ordered.isEmpty() -> if (rejectedBlobs <= 2) 0.72f else 0.30f
            entries.isEmpty() -> 0.25f
            else -> {
                val consistency = ordered.size.toFloat() / entries.size.toFloat()
                (0.55f + consistency * 0.38f).coerceIn(0.35f, 0.93f)
            }
        }

        return PipEngineResult(pips = ordered, confidence = confidence)
    }

    private fun splitTouchingPips(
        queue: IntArray,
        count: Int,
        minX: Int,
        minY: Int,
        bw: Int,
        bh: Int,
        imgWidth: Int,
        imgHeight: Int,
        candidateMask: BooleanArray,
        lumRaw: FloatArray,
        lumDrop: FloatArray
    ): List<DetectedPip> {
        val lw = bw + 2
        val lh = bh + 2
        val localSize = lw * lh
        val grid = BooleanArray(localSize)
        val dt = FloatArray(localSize)

        for (i in 0 until count) {
            val cur = queue[i]
            val py = cur / imgWidth
            val px = cur % imgWidth
            val li = (py - minY + 1) * lw + (px - minX + 1)
            grid[li] = true
            dt[li] = 1_000_000f
        }

        // Transformada de distância Chamfer (ida e volta)
        for (y in 1 until lh - 1) {
            val row = y * lw
            for (x in 1 until lw - 1) {
                val i = row + x
                if (!grid[i]) continue
                var d = dt[i]
                d = min(d, dt[i - 1] + 1f)
                d = min(d, dt[i - lw] + 1f)
                d = min(d, dt[i - lw - 1] + 1.414f)
                d = min(d, dt[i - lw + 1] + 1.414f)
                dt[i] = d
            }
        }
        var maxDt = 0f
        for (y in lh - 2 downTo 1) {
            val row = y * lw
            for (x in lw - 2 downTo 1) {
                val i = row + x
                if (!grid[i]) continue
                var d = dt[i]
                d = min(d, dt[i + 1] + 1f)
                d = min(d, dt[i + lw] + 1f)
                d = min(d, dt[i + lw + 1] + 1.414f)
                d = min(d, dt[i + lw - 1] + 1.414f)
                dt[i] = d
                if (d > maxDt) maxDt = d
            }
        }

        if (maxDt < 3.5f) return emptyList()

        // Combina distância geométrica com profundidade de luminância para separar círculos encostados
        val scoreMap = FloatArray(localSize)
        for (y in 1 until lh - 1) {
            val row = y * lw
            val gy = minY + y - 1
            val imgRow = gy * imgWidth
            for (x in 1 until lw - 1) {
                val i = row + x
                if (!grid[i]) continue
                val gx = minX + x - 1
                scoreMap[i] = dt[i] * (0.5f + max(0f, lumDrop[imgRow + gx]) / 100f)
            }
        }

        data class Peak(val score: Float, val lx: Int, val ly: Int, val rad: Float)

        val candidates = ArrayList<Peak>()
        val minPeakDt = maxDt * 0.50f
        for (y in 1 until lh - 1) {
            val row = y * lw
            for (x in 1 until lw - 1) {
                val i = row + x
                if (dt[i] < minPeakDt) continue
                val valScore = scoreMap[i]
                var isMax = true
                for (dy in -2..2) {
                    val ny = y + dy
                    if (ny !in 0 until lh) continue
                    val nRow = ny * lw
                    for (dx in -2..2) {
                        if (dx == 0 && dy == 0) continue
                        val nx = x + dx
                        if (nx !in 0 until lw) continue
                        if (scoreMap[nRow + nx] > valScore) {
                            isMax = false
                            break
                        }
                    }
                    if (!isMax) break
                }
                if (isMax) {
                    candidates.add(Peak(valScore, x, y, dt[i]))
                }
            }
        }
        candidates.sortByDescending { it.score }

        val supR = max(4, (maxDt * 1.15f).toInt())
        val supR2 = supR * supR
        val selected = ArrayList<Peak>()
        for (cand in candidates) {
            var farEnough = true
            for (sel in selected) {
                val dx = cand.lx - sel.lx
                val dy = cand.ly - sel.ly
                if (dx * dx + dy * dy < supR2) {
                    farEnough = false
                    break
                }
            }
            if (farEnough) selected.add(cand)
        }

        if (selected.size < 2) return emptyList()

        val result = ArrayList<DetectedPip>(selected.size)
        for (peak in selected) {
            val gx = (minX + peak.lx - 1).toFloat()
            val gy = (minY + peak.ly - 1).toFloat()
            if (hasBrightSurroundingRing(candidateMask, lumRaw, imgWidth, imgHeight, gx, gy, peak.rad, 1.38f, 3.0f)) {
                val estArea = (PI * peak.rad * peak.rad).toInt().coerceAtLeast(1)
                result.add(DetectedPip(cx = gx, cy = gy, radius = peak.rad, area = estArea))
            }
        }
        return if (result.size >= 2) result else emptyList()
    }

    private fun hasBrightSurroundingRing(
        candidateMask: BooleanArray,
        lumRaw: FloatArray,
        width: Int,
        height: Int,
        cx: Float,
        cy: Float,
        radius: Float,
        distScale: Float,
        minPad: Float
    ): Boolean {
        val ringDist = max(radius * distScale, radius + minPad)
        val dx = floatArrayOf(1f, 0.707f, 0f, -0.707f, -1f, -0.707f, 0f, 0.707f)
        val dy = floatArrayOf(0f, 0.707f, 1f, 0.707f, 0f, -0.707f, -1f, -0.707f)

        var brightCount = 0
        var sampledCount = 0
        for (i in 0 until 8) {
            val sx = (cx + dx[i] * ringDist).toInt()
            val sy = (cy + dy[i] * ringDist).toInt()
            if (sx < 0 || sy < 0 || sx >= width || sy >= height) continue
            sampledCount++
            val idx = sy * width + sx
            if (!candidateMask[idx] && lumRaw[idx] >= 95f) {
                brightCount++
            }
        }
        if (sampledCount < 5) return false
        return brightCount >= 4
    }
}
