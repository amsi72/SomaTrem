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
 * Implementação local 100% offline de alto contraste ([PipCountingEngine]) em alta definição (1600px)
 * com coordenadas normalizadas para edição interativa por toque direto na foto.
 */
class LocalPipDominoScanner(
    private val maxAnalysisDimension: Int = 1600
) : DominoTileScanner {

    override suspend fun scan(bitmap: Bitmap): DominoScanResult = withContext(Dispatchers.Default) {
        try {
            val scaled = scaleBitmap(bitmap, maxAnalysisDimension)
            val width = scaled.width
            val height = scaled.height

            val pixels = IntArray(width * height)
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)

            val engineResult = PipCountingEngine.countPips(pixels, width, height)
            val pips = engineResult.pips
            val totalPips = pips.size.coerceIn(0, 999)
            val minDim = min(width, height).toFloat().coerceAtLeast(1f)

            val normPips = pips.map { pip ->
                NormalizedPip(
                    nx = (pip.cx / width).coerceIn(0.005f, 0.995f),
                    ny = (pip.cy / height).coerceIn(0.005f, 0.995f),
                    nr = (pip.radius / minDim).coerceIn(0.008f, 0.045f)
                )
            }

            val annotated = scaled.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(annotated)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E676")
                style = Paint.Style.STROKE
                strokeWidth = max(2.5f, minDim * 0.0040f)
            }

            for (pip in pips) {
                val r = max(6f, pip.radius * 1.15f)
                canvas.drawCircle(pip.cx, pip.cy, r, strokePaint)
            }

            if (scaled !== bitmap) scaled.recycle()

            val confidence = engineResult.confidence
            val message = "Alto Contraste: $totalPips ponto(s) marcado(s). Toque num círculo verde para remover ou na foto para adicionar."

            DominoScanResult(
                detectedTileValues = if (totalPips > 0) listOf(totalPips) else emptyList(),
                totalPoints = totalPips,
                confidence = confidence,
                message = message,
                isLowConfidence = confidence < 0.55f,
                annotatedBitmap = annotated,
                normalizedPips = normPips,
                engineUsed = ScanEngineMode.GLOBAL_CONTRAST
            )
        } catch (_: Exception) {
            DominoScanResult(
                detectedTileValues = emptyList(),
                totalPoints = 0,
                confidence = 0.0f,
                message = "Não foi possível analisar a foto. Informe o valor manualmente.",
                isLowConfidence = true,
                annotatedBitmap = null,
                engineUsed = ScanEngineMode.GLOBAL_CONTRAST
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
