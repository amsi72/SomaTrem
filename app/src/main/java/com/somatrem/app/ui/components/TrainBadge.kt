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
 * Ícone vetorial de trem colorido com alto contraste para identificar cada jogador.
 */
@Composable
fun TrainIconBadge(
    colorArgb: Long,
    modifier: Modifier = Modifier,
    width: Dp = 44.dp,
    height: Dp = 28.dp
) {
    val fill = Color(colorArgb)
    val isLight = TrainColors.isLightColor(colorArgb)
    val strokeColor = if (isLight) Color(0xFF1F272E) else Color(0xFFFFFFFF).copy(alpha = 0.90f)
    val wheelColor = if (isLight) Color(0xFF263038) else Color(0xFF111519)
    val windowColor = if (isLight) Color(0xFF1F272E).copy(alpha = 0.16f) else Color(0xFFFFFFFF).copy(alpha = 0.88f)
    val detailColor = if (isLight) Color(0xFF1F272E).copy(alpha = 0.72f) else Color(0xFFFFFFFF).copy(alpha = 0.82f)

    Canvas(modifier = modifier.size(width = width, height = height)) {
        val w = size.width
        val h = size.height
        val s = (h * 0.062f).coerceAtLeast(1.4f)

        // Fumaça
        drawCircle(
            color = detailColor.copy(alpha = 0.45f),
            radius = h * 0.085f,
            center = Offset(w * 0.69f, h * 0.12f)
        )
        drawCircle(
            color = detailColor.copy(alpha = 0.28f),
            radius = h * 0.062f,
            center = Offset(w * 0.56f, h * 0.08f)
        )

        // Chaminé com aba superior
        drawRoundRect(
            color = fill,
            topLeft = Offset(w * 0.65f, h * 0.22f),
            size = Size(w * 0.12f, h * 0.24f),
            cornerRadius = CornerRadius(h * 0.03f, h * 0.03f)
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(w * 0.65f, h * 0.22f),
            size = Size(w * 0.12f, h * 0.24f),
            cornerRadius = CornerRadius(h * 0.03f, h * 0.03f),
            style = Stroke(width = s)
        )
        drawRoundRect(
            color = fill,
            topLeft = Offset(w * 0.62f, h * 0.19f),
            size = Size(w * 0.18f, h * 0.07f),
            cornerRadius = CornerRadius(h * 0.03f, h * 0.03f)
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(w * 0.62f, h * 0.19f),
            size = Size(w * 0.18f, h * 0.07f),
            cornerRadius = CornerRadius(h * 0.03f, h * 0.03f),
            style = Stroke(width = s * 0.85f)
        )

        // Cabine traseira
        val cabCorner = CornerRadius(h * 0.09f, h * 0.09f)
        drawRoundRect(
            color = fill,
            topLeft = Offset(w * 0.08f, h * 0.20f),
            size = Size(w * 0.36f, h * 0.56f),
            cornerRadius = cabCorner
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(w * 0.08f, h * 0.20f),
            size = Size(w * 0.36f, h * 0.56f),
            cornerRadius = cabCorner,
            style = Stroke(width = s)
        )

        // Telhado da cabine
        drawRoundRect(
            color = fill,
            topLeft = Offset(w * 0.05f, h * 0.17f),
            size = Size(w * 0.42f, h * 0.075f),
            cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(w * 0.05f, h * 0.17f),
            size = Size(w * 0.42f, h * 0.075f),
            cornerRadius = CornerRadius(h * 0.04f, h * 0.04f),
            style = Stroke(width = s * 0.85f)
        )

        // Janela da cabine
        drawRoundRect(
            color = windowColor,
            topLeft = Offset(w * 0.16f, h * 0.31f),
            size = Size(w * 0.20f, h * 0.21f),
            cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(w * 0.16f, h * 0.31f),
            size = Size(w * 0.20f, h * 0.21f),
            cornerRadius = CornerRadius(h * 0.04f, h * 0.04f),
            style = Stroke(width = s * 0.65f)
        )

        // Caldeira / corpo dianteiro
        drawRoundRect(
            color = fill,
            topLeft = Offset(w * 0.42f, h * 0.40f),
            size = Size(w * 0.43f, h * 0.36f),
            cornerRadius = CornerRadius(h * 0.09f, h * 0.09f)
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(w * 0.42f, h * 0.40f),
            size = Size(w * 0.43f, h * 0.36f),
            cornerRadius = CornerRadius(h * 0.09f, h * 0.09f),
            style = Stroke(width = s)
        )

        // Limpa-trilho frontal
        val cowcatcher = Path().apply {
            moveTo(w * 0.84f, h * 0.56f)
            lineTo(w * 0.96f, h * 0.76f)
            lineTo(w * 0.84f, h * 0.76f)
            close()
        }
        drawPath(path = cowcatcher, color = fill)
        drawPath(path = cowcatcher, color = strokeColor, style = Stroke(width = s))

        // Rodas
        val wheelY = h * 0.80f
        val rBig = h * 0.16f
        val rSmall = h * 0.13f
        val wheelPositions = listOf(
            w * 0.22f to rBig,
            w * 0.49f to rBig,
            w * 0.74f to rSmall
        )
        wheelPositions.forEach { (wx, radius) ->
            drawCircle(color = wheelColor, radius = radius, center = Offset(wx, wheelY))
            drawCircle(
                color = strokeColor,
                radius = radius,
                center = Offset(wx, wheelY),
                style = Stroke(width = s)
            )
            drawCircle(color = detailColor, radius = radius * 0.34f, center = Offset(wx, wheelY))
        }

        // Biela ligando as rodas
        drawLine(
            color = detailColor,
            start = Offset(w * 0.22f, wheelY),
            end = Offset(w * 0.49f, wheelY),
            strokeWidth = s * 0.85f
        )
    }
}
