package com.somatrem.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.somatrem.app.ui.theme.LocalScorecardColors

/**
 * Desenho vetorial (Compose Canvas) de uma pedra dupla de dominó (12-12 até 0-0).
 */
@Composable
fun DominoTileIcon(
    pipCount: Int,
    modifier: Modifier = Modifier,
    width: Dp = 46.dp,
    height: Dp = 24.dp
) {
    val colors = LocalScorecardColors.current
    val faceColor = colors.dominoFace
    val borderColor = colors.dominoBorder
    val pipColor = pipColorForCount(pipCount) ?: colors.dominoPip

    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .semantics { contentDescription = "Pedra dupla $pipCount-$pipCount" }
    ) {
        val w = size.width
        val h = size.height
        val stroke = (h * 0.06f).coerceAtLeast(1f)
        val corner = CornerRadius(h * 0.16f, h * 0.16f)

        drawRoundRect(
            color = faceColor,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = corner
        )
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(w - stroke, h - stroke),
            cornerRadius = corner,
            style = Stroke(width = stroke)
        )

        // Linha divisória central
        drawLine(
            color = borderColor,
            start = Offset(w / 2f, h * 0.14f),
            end = Offset(w / 2f, h * 0.86f),
            strokeWidth = stroke
        )

        val halfW = w / 2f
        val padX = halfW * 0.18f
        val padY = h * 0.19f
        val innerW = halfW - 2f * padX
        val innerH = h - 2f * padY
        val refSide = minOf(halfW, h)

        val pipRadius = when {
            pipCount >= 10 -> (refSide * 0.082f).coerceAtLeast(1.1f)
            pipCount >= 7 -> (refSide * 0.095f).coerceAtLeast(1.2f)
            else -> (refSide * 0.112f).coerceAtLeast(1.4f)
        }

        val leftPositions = pipPositions(pipCount)
        for ((nx, ny) in leftPositions) {
            val lx = padX + nx * innerW
            val ly = padY + ny * innerH
            drawCircle(color = pipColor, radius = pipRadius, center = Offset(lx, ly))

            val rx = halfW + padX + nx * innerW
            drawCircle(color = pipColor, radius = pipRadius, center = Offset(rx, ly))
        }
    }
}

/**
 * Desenho vetorial dos pontos (pips) de uma única face (metade) de dominó (0 a 12)
 * para exibição dentro dos blocos coloridos de seleção visual.
 */
@Composable
fun DominoHalfPipsIcon(
    pipCount: Int,
    pipColor: Color,
    modifier: Modifier = Modifier,
    width: Dp = 42.dp,
    height: Dp = 36.dp
) {
    Canvas(modifier = modifier.size(width = width, height = height)) {
        val w = size.width
        val h = size.height
        val corner = CornerRadius(h * 0.16f, h * 0.16f)
        val borderStroke = (minOf(w, h) * 0.045f).coerceAtLeast(1f)

        drawRoundRect(
            color = pipColor.copy(alpha = 0.28f),
            topLeft = Offset(borderStroke / 2f, borderStroke / 2f),
            size = Size(w - borderStroke, h - borderStroke),
            cornerRadius = corner,
            style = Stroke(width = borderStroke)
        )

        val padX = w * 0.18f
        val padY = h * 0.19f
        val innerW = w - 2f * padX
        val innerH = h - 2f * padY
        val refSide = minOf(w, h)

        val pipRadius = when {
            pipCount >= 10 -> (refSide * 0.078f).coerceAtLeast(1.2f)
            pipCount >= 7 -> (refSide * 0.092f).coerceAtLeast(1.3f)
            else -> (refSide * 0.108f).coerceAtLeast(1.5f)
        }

        for ((nx, ny) in pipPositions(pipCount)) {
            val cx = padX + nx * innerW
            val cy = padY + ny * innerH
            drawCircle(color = pipColor, radius = pipRadius, center = Offset(cx, cy))
        }
    }
}

private fun pipPositions(count: Int): List<Pair<Float, Float>> {
    return when (count) {
        0 -> emptyList()
        1 -> listOf(0.5f to 0.5f)
        2 -> listOf(0.2f to 0.2f, 0.8f to 0.8f)
        3 -> listOf(0.2f to 0.2f, 0.5f to 0.5f, 0.8f to 0.8f)
        4 -> listOf(0.2f to 0.2f, 0.8f to 0.2f, 0.2f to 0.8f, 0.8f to 0.8f)
        5 -> listOf(0.2f to 0.2f, 0.8f to 0.2f, 0.5f to 0.5f, 0.2f to 0.8f, 0.8f to 0.8f)
        6 -> listOf(
            0.2f to 0.16f, 0.8f to 0.16f,
            0.2f to 0.50f, 0.8f to 0.50f,
            0.2f to 0.84f, 0.8f to 0.84f
        )
        7 -> listOf(
            0.16f to 0.16f, 0.84f to 0.16f,
            0.16f to 0.50f, 0.50f to 0.50f, 0.84f to 0.50f,
            0.16f to 0.84f, 0.84f to 0.84f
        )
        8 -> listOf(
            0.16f to 0.16f, 0.50f to 0.16f, 0.84f to 0.16f,
            0.16f to 0.50f, 0.84f to 0.50f,
            0.16f to 0.84f, 0.50f to 0.84f, 0.84f to 0.84f
        )
        9 -> listOf(
            0.16f to 0.16f, 0.50f to 0.16f, 0.84f to 0.16f,
            0.16f to 0.50f, 0.50f to 0.50f, 0.84f to 0.50f,
            0.16f to 0.84f, 0.50f to 0.84f, 0.84f to 0.84f
        )
        10 -> listOf(
            0.08f to 0.16f, 0.36f to 0.16f, 0.64f to 0.16f, 0.92f to 0.16f,
            0.08f to 0.50f, 0.92f to 0.50f,
            0.08f to 0.84f, 0.36f to 0.84f, 0.64f to 0.84f, 0.92f to 0.84f
        )
        11 -> listOf(
            0.08f to 0.16f, 0.36f to 0.16f, 0.64f to 0.16f, 0.92f to 0.16f,
            0.08f to 0.50f, 0.50f to 0.50f, 0.92f to 0.50f,
            0.08f to 0.84f, 0.36f to 0.84f, 0.64f to 0.84f, 0.92f to 0.84f
        )
        12 -> listOf(
            0.08f to 0.16f, 0.36f to 0.16f, 0.64f to 0.16f, 0.92f to 0.16f,
            0.08f to 0.50f, 0.36f to 0.50f, 0.64f to 0.50f, 0.92f to 0.50f,
            0.08f to 0.84f, 0.36f to 0.84f, 0.64f to 0.84f, 0.92f to 0.84f
        )
        else -> emptyList()
    }
}

/**
 * Cores reais dos pontos (pips) extraídas diretamente do conjunto físico Duplo-12 de referência (12 ao 0).
 */
fun pipColorForCount(count: Int): Color? = when (count) {
    12 -> Color(0xFF969FB0) // Cinza claro / Prata
    11 -> Color(0xFF121726) // Preto
    10 -> Color(0xFFFA8E05) // Laranja
    9 -> Color(0xFF836BF3)  // Roxo / Lilás
    8 -> Color(0xFF52D1C2)  // Verde-água / Menta
    7 -> Color(0xFFF660B5)  // Rosa / Pink
    6 -> Color(0xFFFCB800)  // Amarelo
    5 -> Color(0xFF256CF5)  // Azul royal
    4 -> Color(0xFF646777)  // Cinza médio
    3 -> Color(0xFFC41E35)  // Vermelho
    2 -> Color(0xFF4AAD34)  // Verde vivo
    1 -> Color(0xFF4679C6)  // Azul médio / Aço
    else -> null
}

fun dominoBlockDisplayColor(count: Int): Color {
    return pipColorForCount(count) ?: Color(0xFFF7F5F0)
}

fun isLightDominoBlock(count: Int): Boolean {
    return count == 0 || count == 6 || count == 8 || count == 12
}

