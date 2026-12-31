package com.somatrem.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.somatrem.app.data.model.TrainColors

/**
 * Ícone vetorial de trem colorido para identificar cada jogador na cartela.
 */
@Composable
fun TrainIconBadge(
    colorArgb: Long,
    modifier: Modifier = Modifier,
    width: Dp = 30.dp,
    height: Dp = 20.dp
) {
    val fill = Color(colorArgb)
    val isLight = TrainColors.isLightColor(colorArgb)
    val strokeColor = if (isLight) Color(0xFF2B353D) else Color(0xFFEAEFF2).copy(alpha = 0.85f)
    val wheelColor = if (isLight) Color(0xFF2B353D) else Color(0xFF14181C)
    val windowColor = Color(0xFFFFFFFF).copy(alpha = if (isLight) 0.9f else 0.85f)

    Canvas(modifier = modifier.size(width = width, height = height)) {
        val w = size.width
        val h = size.height
        val s = (h * 0.055f).coerceAtLeast(1f)

        // Fumaça sutil
        drawCircle(
            color = strokeColor.copy(alpha = 0.45f),
            radius = h * 0.08f,
            center = Offset(w * 0.68f, h * 0.14f)
        )
        drawCircle(
            color = strokeColor.copy(alpha = 0.30f),
            radius = h * 0.06f,
            center = Offset(w * 0.56f, h * 0.10f)
        )

        // Chaminé
        drawRect(
            color = fill,
            topLeft = Offset(w * 0.66f, h * 0.24f),
            size = Size(w * 0.11f, h * 0.22f)
        )
        drawRect(
            color = strokeColor,
            topLeft = Offset(w * 0.66f, h * 0.24f),
            size = Size(w * 0.11f, h * 0.22f),
            style = Stroke(width = s)
        )

        // Cabine traseira
        val cabCorner = CornerRadius(h * 0.08f, h * 0.08f)
        drawRoundRect(
            color = fill,
            topLeft = Offset(w * 0.10f, h * 0.22f),
            size = Size(w * 0.34f, h * 0.54f),
            cornerRadius = cabCorner
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(w * 0.10f, h * 0.22f),
            size = Size(w * 0.34f, h * 0.54f),
            cornerRadius = cabCorner,
            style = Stroke(width = s)
        )

        // Janela da cabine
        drawRoundRect(
            color = windowColor,
            topLeft = Offset(w * 0.17f, h * 0.32f),
            size = Size(w * 0.20f, h * 0.20f),
            cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
        )

        // Caldeira / corpo dianteiro
        drawRoundRect(
            color = fill,
            topLeft = Offset(w * 0.42f, h * 0.42f),
            size = Size(w * 0.42f, h * 0.34f),
            cornerRadius = CornerRadius(h * 0.08f, h * 0.08f)
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(w * 0.42f, h * 0.42f),
            size = Size(w * 0.42f, h * 0.34f),
            cornerRadius = CornerRadius(h * 0.08f, h * 0.08f),
            style = Stroke(width = s)
        )

        // Limpa-trilho frontal
        val cowcatcher = Path().apply {
            moveTo(w * 0.84f, h * 0.58f)
            lineTo(w * 0.94f, h * 0.76f)
            lineTo(w * 0.84f, h * 0.76f)
            close()
        }
        drawPath(path = cowcatcher, color = fill)
        drawPath(path = cowcatcher, color = strokeColor, style = Stroke(width = s))

        // Rodas
        val wheelY = h * 0.80f
        val rBig = h * 0.15f
        val rSmall = h * 0.12f
        val wheelPositions = listOf(
            w * 0.23f to rBig,
            w * 0.48f to rBig,
            w * 0.73f to rSmall
        )
        wheelPositions.forEach { (wx, radius) ->
            drawCircle(color = wheelColor, radius = radius, center = Offset(wx, wheelY))
            drawCircle(
                color = strokeColor,
                radius = radius,
                center = Offset(wx, wheelY),
                style = Stroke(width = s)
            )
            drawCircle(color = windowColor, radius = radius * 0.32f, center = Offset(wx, wheelY))
        }
    }
}
