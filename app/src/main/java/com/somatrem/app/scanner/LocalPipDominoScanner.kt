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
 * Implementação local 100% offline de [DominoTileScanner] delegando a detecção
 * ao motor independente de câmera [PipCountingEngine] e gerando a imagem anotada
 * com círculos verdes numerados para conferência imediata.
 */
class LocalPipDominoScanner(
    private val maxAnalysisDimension: Int = 960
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

            // Gera imagem anotada com círculos verdes numerados (1, 2, 3...)
            val annotated = scaled.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(annotated)
            val strokeW = max(2.5f, min(width, height) * 0.0042f)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E676")
                style = Paint.Style.STROKE
                strokeWidth = strokeW
            }
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(175, 0, 0, 0)
                style = Paint.Style.FILL
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E676")
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                textSize = max(14f, min(width, height) * 0.020f)
            }

            pips.forEachIndexed { index, pip ->
                val r = max(7f, pip.radius * 1.2f)
                canvas.drawCircle(pip.cx, pip.cy, r, strokePaint)
                val label = (index + 1).toString()
                val labelY = pip.cy - r - 4f
                val tw = textPaint.measureText(label)
                if (labelY - textPaint.textSize > 0f) {
                    canvas.drawRoundRect(
                        pip.cx - tw * 0.65f,
                        labelY - textPaint.textSize * 0.9f,
                        pip.cx + tw * 0.65f,
                        labelY + 3f,
                        4f,
                        4f,
                        bgPaint
                    )
                    canvas.drawText(label, pip.cx, labelY, textPaint)
                }
            }

            if (scaled !== bitmap) scaled.recycle()

            val confidence = engineResult.confidence
            val message = if (confidence >= 0.55f) {
                "Pontos detectados: $totalPips (numerados em verde). Confira e ajuste se necessário."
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
