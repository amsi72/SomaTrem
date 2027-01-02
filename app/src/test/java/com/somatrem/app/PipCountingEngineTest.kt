package com.somatrem.app

import com.somatrem.app.scanner.PipCountingEngine
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class PipCountingEngineTest {

    private fun renderSyntheticTileScene(
        leftPips: Int,
        rightPips: Int,
        pipColorRgb: Int = 0xFF1F2429.toInt(),
        bgRgb: Int = 0xFF3A2E25.toInt(),
        tileRgb: Int = 0xFFF2EFE8.toInt(),
        brightnessShift: Int = 0,
        noiseAmplitude: Int = 0
    ): Triple<IntArray, Int, Int> {
        val width = 480
        val height = 320
        val rng = Random(42)
        val pixels = IntArray(width * height)

        fun adjust(color: Int): Int {
            val noise = if (noiseAmplitude > 0) rng.nextInt(-noiseAmplitude, noiseAmplitude + 1) else 0
            val r = (((color ushr 16) and 0xFF) + brightnessShift + noise).coerceIn(0, 255)
            val g = (((color ushr 8) and 0xFF) + brightnessShift + noise).coerceIn(0, 255)
            val b = ((color and 0xFF) + brightnessShift + noise).coerceIn(0, 255)
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }

        // Fundo de mesa
        for (i in pixels.indices) {
            pixels[i] = adjust(bgRgb)
        }

        // Desenha pedra de dominó branca no centro
        val tx0 = 70
        val tx1 = 410
        val ty0 = 80
        val ty1 = 240
        for (y in ty0..ty1) {
            for (x in tx0..tx1) {
                pixels[y * width + x] = adjust(tileRgb)
            }
        }

        // Linha divisória central (não deve ser contada como pip!)
        val midX = (tx0 + tx1) / 2
        for (y in (ty0 + 14)..(ty1 - 14)) {
            for (x in (midX - 2)..(midX + 2)) {
                pixels[y * width + x] = adjust(0xFF222222.toInt())
            }
        }

        fun drawPip(cx: Int, cy: Int, r: Int, color: Int) {
            val r2 = r * r
            for (y in (cy - r)..(cy + r)) {
                for (x in (cx - r)..(cx + r)) {
                    val dx = x - cx
                    val dy = y - cy
                    if (dx * dx + dy * dy <= r2 && x in 0 until width && y in 0 until height) {
                        pixels[y * width + x] = adjust(color)
                    }
                }
            }
        }

        val leftCenters = pipCoords(leftPips, tx0 + 28, ty0 + 28, midX - 28, ty1 - 28)
        val rightCenters = pipCoords(rightPips, midX + 28, ty0 + 28, tx1 - 28, ty1 - 28)
        val pipRadius = 9
        leftCenters.forEach { (cx, cy) -> drawPip(cx, cy, pipRadius, pipColorRgb) }
        rightCenters.forEach { (cx, cy) -> drawPip(cx, cy, pipRadius, pipColorRgb) }

        return Triple(pixels, width, height)
    }

    private fun pipCoords(count: Int, x0: Int, y0: Int, x1: Int, y1: Int): List<Pair<Int, Int>> {
        val w = x1 - x0
        val h = y1 - y0
        val norm = when (count) {
            0 -> emptyList()
            1 -> listOf(0.5f to 0.5f)
            2 -> listOf(0.2f to 0.2f, 0.8f to 0.8f)
            3 -> listOf(0.2f to 0.2f, 0.5f to 0.5f, 0.8f to 0.8f)
            6 -> listOf(
                0.2f to 0.15f, 0.8f to 0.15f,
                0.2f to 0.50f, 0.8f to 0.50f,
                0.2f to 0.85f, 0.8f to 0.85f
            )
            8 -> listOf(
                0.15f to 0.15f, 0.50f to 0.15f, 0.85f to 0.15f,
                0.15f to 0.50f, 0.85f to 0.50f,
                0.15f to 0.85f, 0.50f to 0.85f, 0.85f to 0.85f
            )
            12 -> listOf(
                0.08f to 0.15f, 0.36f to 0.15f, 0.64f to 0.15f, 0.92f to 0.15f,
                0.08f to 0.50f, 0.36f to 0.50f, 0.64f to 0.50f, 0.92f to 0.50f,
                0.08f to 0.85f, 0.36f to 0.85f, 0.64f to 0.85f, 0.92f to 0.85f
            )
            else -> emptyList()
        }
        return norm.map { (nx, ny) -> (x0 + nx * w).toInt() to (y0 + ny * h).toInt() }
    }

    @Test
    fun blankTile_countsZero() {
        val (px, w, h) = renderSyntheticTileScene(0, 0)
        assertEquals(0, PipCountingEngine.countPips(px, w, h).pips.size)
    }

    @Test
    fun doubleSix_countsTwelveIgnoringDivider() {
        val (px, w, h) = renderSyntheticTileScene(6, 6)
        assertEquals(12, PipCountingEngine.countPips(px, w, h).pips.size)
    }

    @Test
    fun doubleTwelve_countsTwentyFour() {
        val (px, w, h) = renderSyntheticTileScene(12, 12, pipColorRgb = 0xFF757C85.toInt())
        assertEquals(24, PipCountingEngine.countPips(px, w, h).pips.size)
    }

    @Test
    fun coloredPips_yellowAndTeal_countAccurately() {
        val (yPx, yW, yH) = renderSyntheticTileScene(6, 6, pipColorRgb = 0xFFEAB308.toInt())
        assertEquals(12, PipCountingEngine.countPips(yPx, yW, yH).pips.size)

        val (tPx, tW, tH) = renderSyntheticTileScene(8, 8, pipColorRgb = 0xFF20B083.toInt())
        assertEquals(16, PipCountingEngine.countPips(tPx, tW, tH).pips.size)
    }

    @Test
    fun varyingCameraExposureAndNoise_remainConsistent() {
        val (darkPx, dW, dH) = renderSyntheticTileScene(6, 6, brightnessShift = -50, noiseAmplitude = 10)
        assertEquals(12, PipCountingEngine.countPips(darkPx, dW, dH).pips.size)

        val (brightPx, bW, bH) = renderSyntheticTileScene(6, 6, brightnessShift = 25, noiseAmplitude = 10)
        assertEquals(12, PipCountingEngine.countPips(brightPx, bW, bH).pips.size)
    }

    @Test
    fun orangeAndPurpleOnLightTable_countsNineteen() {
        val width = 480
        val height = 320
        val pixels = IntArray(width * height) { 0xFFB0ACA8.toInt() }
        val tx0 = 70; val tx1 = 410; val ty0 = 80; val ty1 = 240
        for (y in ty0..ty1) {
            for (x in tx0..tx1) {
                pixels[y * width + x] = 0xFFEFECE8.toInt()
            }
        }
        val midX = (tx0 + tx1) / 2
        for (y in (ty0 + 14)..(ty1 - 14)) {
            for (x in (midX - 2)..(midX + 2)) {
                pixels[y * width + x] = 0xFF222222.toInt()
            }
        }
        fun drawPip(cx: Int, cy: Int, r: Int, color: Int) {
            val r2 = r * r
            for (y in (cy - r)..(cy + r)) {
                for (x in (cx - r)..(cx + r)) {
                    val dx = x - cx; val dy = y - cy
                    if (dx * dx + dy * dy <= r2) pixels[y * width + x] = color
                }
            }
        }
        // 10 orange pips (smaller)
        val leftCoords = listOf(
            0.14f to 0.14f, 0.38f to 0.14f, 0.62f to 0.14f, 0.86f to 0.14f,
            0.14f to 0.50f, 0.86f to 0.50f,
            0.14f to 0.86f, 0.38f to 0.86f, 0.62f to 0.86f, 0.86f to 0.86f
        )
        leftCoords.forEach { (nx, ny) ->
            drawPip((tx0 + 24 + nx * (midX - tx0 - 48)).toInt(), (ty0 + 26 + ny * (ty1 - ty0 - 52)).toInt(), 7, 0xFFDC7819.toInt())
        }
        // 9 purple pips (larger, with small glare highlight)
        val rightCoords = listOf(
            0.16f to 0.16f, 0.50f to 0.16f, 0.84f to 0.16f,
            0.16f to 0.50f, 0.50f to 0.50f, 0.84f to 0.50f,
            0.16f to 0.84f, 0.50f to 0.84f, 0.84f to 0.84f
        )
        rightCoords.forEach { (nx, ny) ->
            val cx = (midX + 26 + nx * (tx1 - midX - 52)).toInt()
            val cy = (ty0 + 26 + ny * (ty1 - ty0 - 52)).toInt()
            drawPip(cx, cy, 11, 0xFF5A3296.toInt())
            drawPip(cx - 3, cy - 3, 2, 0xFFEFECE8.toInt())
        }
        assertEquals(19, PipCountingEngine.countPips(pixels, width, height).pips.size)
    }

    @Test
    fun touchingPips_areSplitAndCountedAccurately() {
        val width = 320
        val height = 240
        val pixels = IntArray(width * height) { 0xFFF2EFE8.toInt() }
        fun drawPip(cx: Int, cy: Int, r: Int, color: Int) {
            val r2 = r * r
            for (y in (cy - r)..(cy + r)) {
                for (x in (cx - r)..(cx + r)) {
                    val dx = x - cx; val dy = y - cy
                    if (dx * dx + dy * dy <= r2) pixels[y * width + x] = color
                }
            }
        }
        // Two touching orange pips (distance = 21 with r = 12)
        drawPip(100, 120, 12, 0xFFDC7819.toInt())
        drawPip(121, 120, 12, 0xFFDC7819.toInt())
        // Plus two separate pips for reference
        drawPip(200, 90, 12, 0xFFDC7819.toInt())
        drawPip(200, 150, 12, 0xFFDC7819.toInt())
        assertEquals(4, PipCountingEngine.countPips(pixels, width, height).pips.size)
    }

    @Test
    fun multiTileSmallAndEllipticalPips_countAccurately() {
        val width = 720
        val height = 540
        val pixels = IntArray(width * height) { 0xFF4A3D33.toInt() }

        fun drawTileBox(x0: Int, y0: Int, x1: Int, y1: Int) {
            for (y in y0..y1) {
                for (x in x0..x1) {
                    pixels[y * width + x] = 0xFFF3F0EA.toInt()
                }
            }
            val midY = (y0 + y1) / 2
            for (y in (midY - 2)..(midY + 2)) {
                for (x in (x0 + 8)..(x1 - 8)) {
                    pixels[y * width + x] = 0xFF202020.toInt()
                }
            }
        }

        fun drawEllipsePip(cx: Int, cy: Int, rx: Int, ry: Int, color: Int) {
            for (y in (cy - ry)..(cy + ry)) {
                for (x in (cx - rx)..(cx + rx)) {
                    val nx = (x - cx).toFloat() / rx.toFloat()
                    val ny = (y - cy).toFloat() / ry.toFloat()
                    if (nx * nx + ny * ny <= 1f && x in 0 until width && y in 0 until height) {
                        pixels[y * width + x] = color
                    }
                }
            }
        }

        // Tile 1: 4 orange + 3 purple = 7 (small elliptical pips, rx=5, ry=3 -> aspect ~1.6)
        drawTileBox(80, 120, 210, 380)
        listOf(115 to 165, 175 to 165, 115 to 215, 175 to 215).forEach { (x, y) ->
            drawEllipsePip(x, y, 5, 4, 0xFFE8641B.toInt())
        }
        listOf(115 to 285, 145 to 315, 175 to 345).forEach { (x, y) ->
            drawEllipsePip(x, y, 6, 4, 0xFF6B3FA0.toInt())
        }

        // Tile 2: 6 yellow + 2 green = 8
        drawTileBox(300, 120, 430, 380)
        listOf(335 to 155, 395 to 155, 335 to 190, 395 to 190, 335 to 225, 395 to 225).forEach { (x, y) ->
            drawEllipsePip(x, y, 5, 4, 0xFFEAB308.toInt())
        }
        listOf(335 to 290, 395 to 345).forEach { (x, y) ->
            drawEllipsePip(x, y, 5, 4, 0xFF1D633A.toInt())
        }

        assertEquals(15, PipCountingEngine.countPips(pixels, width, height).pips.size)
    }

    @Test
    fun silverDoubleTwelveFromRealPhoto_countsTwentyFour() {
        val (px, w, h) = renderSyntheticTileScene(
            leftPips = 12,
            rightPips = 12,
            pipColorRgb = 0xFF969FB0.toInt(),
            tileRgb = 0xFFD5D5D7.toInt()
        )
        assertEquals(24, PipCountingEngine.countPips(px, w, h).pips.size)
    }
}
