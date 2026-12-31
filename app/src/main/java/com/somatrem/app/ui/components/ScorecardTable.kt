package com.somatrem.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.somatrem.app.data.model.GameConstants
import com.somatrem.app.data.model.PlayerUiModel
import com.somatrem.app.ui.theme.LocalScorecardColors

@Composable
fun ScorecardTable(
    players: List<PlayerUiModel>,
    activeRound: Int,
    canAddPlayer: Boolean,
    onPlayerHeaderClick: (PlayerUiModel) -> Unit,
    onScoreCellClick: (PlayerUiModel, Int) -> Unit,
    onRoundLabelClick: (Int) -> Unit,
    onAddPlayerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sc = LocalScorecardColors.current
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(sc.paperBackground)
    ) {
        val labelColWidth = if (maxWidth < 380.dp) 82.dp else 94.dp
        val addColWidth = if (canAddPlayer) 48.dp else 0.dp
        val minPlayerColWidth = 86.dp
        val availableForPlayers = (maxWidth - labelColWidth - addColWidth).coerceAtLeast(0.dp)
        val playerCount = players.size.coerceAtLeast(1)
        val proportionalWidth = availableForPlayers / playerCount
        val playerColWidth = if (proportionalWidth > minPlayerColWidth) proportionalWidth else minPlayerColWidth

        val headerHeight = 92.dp
        val roundRowHeight = 48.dp
        val subTotalHeight = 44.dp
        val gameTotalHeight = 52.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(verticalScroll)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                // Primeira coluna fixa à esquerda (rótulos + pedras duplas)
                Column(
                    modifier = Modifier
                        .width(labelColWidth)
                        .border(width = 0.5.dp, color = sc.gridBorder)
                ) {
                    // Cabeçalho esquerdo
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(headerHeight)
                            .background(sc.headerBackground)
                            .drawCellBorder(sc.gridBorder, bottom = sc.totalBorder, bottomWidth = 1.5f)
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column {
                            Text(
                                text = "Player",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = sc.primaryText
                            )
                            Text(
                                text = "Names:",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = sc.primaryText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${players.size} jog.",
                                style = MaterialTheme.typography.labelSmall,
                                color = sc.secondaryText
                            )
                        }
                    }

                    // Rodadas 12..7
                    GameConstants.UPPER_ROUNDS.forEach { round ->
                        RoundLabelCell(
                            round = round,
                            isActive = round == activeRound,
                            width = labelColWidth,
                            height = roundRowHeight,
                            onClick = { onRoundLabelClick(round) }
                        )
                    }

                    // Sub Total
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(subTotalHeight)
                            .background(sc.subTotalBackground)
                            .drawCellBorder(sc.gridBorder, top = sc.totalBorder, topWidth = 1.2f, bottom = sc.totalBorder, bottomWidth = 1.2f)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "Sub Total",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = sc.primaryText
                        )
                    }

                    // Rodadas 6..0
                    GameConstants.LOWER_ROUNDS.forEach { round ->
                        RoundLabelCell(
                            round = round,
                            isActive = round == activeRound,
                            width = labelColWidth,
                            height = roundRowHeight,
                            onClick = { onRoundLabelClick(round) }
                        )
                    }

                    // Game Total
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(gameTotalHeight)
                            .background(sc.gameTotalBackground)
                            .drawCellBorder(sc.gridBorder, top = sc.totalBorder, topWidth = 2.0f, bottom = sc.totalBorder, bottomWidth = 2.0f)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "Game Total",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            ),
                            color = sc.primaryText
                        )
                    }
                }

                // Colunas roláveis horizontalmente (jogadores)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScroll)
                ) {
                    players.forEach { player ->
                        PlayerColumn(
                            player = player,
                            activeRound = activeRound,
                            width = playerColWidth,
                            headerHeight = headerHeight,
                            roundRowHeight = roundRowHeight,
                            subTotalHeight = subTotalHeight,
                            gameTotalHeight = gameTotalHeight,
                            onHeaderClick = { onPlayerHeaderClick(player) },
                            onScoreClick = { round -> onScoreCellClick(player, round) }
                        )
                    }

                    if (canAddPlayer) {
                        AddPlayerColumn(
                            width = addColWidth,
                            headerHeight = headerHeight,
                            totalBodyHeight = (roundRowHeight * GameConstants.ALL_ROUNDS.size) + subTotalHeight + gameTotalHeight,
                            onClick = onAddPlayerClick
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RoundLabelCell(
    round: Int,
    isActive: Boolean,
    width: Dp,
    height: Dp,
    onClick: () -> Unit
) {
    val sc = LocalScorecardColors.current
    val bg = if (isActive) sc.activeRoundBackground else sc.headerBackground

    Row(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(bg)
            .drawCellBorder(sc.gridBorder)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
            .semantics {
                contentDescription = "Rodada Duplo $round" + if (isActive) ", rodada atual" else ""
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = round.toString(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                fontSize = 14.sp
            ),
            color = if (isActive) sc.leaderAccent else sc.primaryText,
            modifier = Modifier.width(22.dp),
            textAlign = TextAlign.Center
        )
        DominoTileIcon(
            pipCount = round,
            width = if (width < 88.dp) 44.dp else 52.dp,
            height = 24.dp
        )
    }
}

@Composable
private fun PlayerColumn(
    player: PlayerUiModel,
    activeRound: Int,
    width: Dp,
    headerHeight: Dp,
    roundRowHeight: Dp,
    subTotalHeight: Dp,
    gameTotalHeight: Dp,
    onHeaderClick: () -> Unit,
    onScoreClick: (Int) -> Unit
) {
    val sc = LocalScorecardColors.current
    val trainColor = Color(player.trainColorArgb)

    Column(modifier = Modifier.width(width)) {
        // Cabeçalho com faixa da cor do trem + ícone + nome completo sem corte severo
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
                .background(if (player.isLeader) sc.leaderCellBackground else sc.headerBackground)
                .drawCellBorder(sc.gridBorder, bottom = sc.totalBorder, bottomWidth = 1.5f)
                .clickable(onClick = onHeaderClick)
                .semantics { contentDescription = "Editar jogador ${player.name}" },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(trainColor)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    TrainIconBadge(
                        colorArgb = player.trainColorArgb,
                        width = 30.dp,
                        height = 19.dp
                    )
                    if (player.isLeader) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Líder",
                            tint = sc.leaderAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        lineHeight = 14.sp
                    ),
                    color = sc.primaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Pontuações superiores (12..7)
        GameConstants.UPPER_ROUNDS.forEach { round ->
            ScoreCell(
                score = player.scores[round],
                isActive = round == activeRound,
                width = width,
                height = roundRowHeight,
                contentDesc = "${player.name}, Duplo $round, ${player.scores[round] ?: "vazio"}",
                onClick = { onScoreClick(round) }
            )
        }

        // Sub Total
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(subTotalHeight)
                .background(sc.subTotalBackground)
                .drawCellBorder(sc.gridBorder, top = sc.totalBorder, topWidth = 1.2f, bottom = sc.totalBorder, bottomWidth = 1.2f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = player.subTotal.toString(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = sc.primaryText
            )
        }

        // Pontuações inferiores (6..0)
        GameConstants.LOWER_ROUNDS.forEach { round ->
            ScoreCell(
                score = player.scores[round],
                isActive = round == activeRound,
                width = width,
                height = roundRowHeight,
                contentDesc = "${player.name}, Duplo $round, ${player.scores[round] ?: "vazio"}",
                onClick = { onScoreClick(round) }
            )
        }

        // Game Total
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(gameTotalHeight)
                .background(if (player.isLeader) sc.leaderCellBackground else sc.gameTotalBackground)
                .drawCellBorder(sc.gridBorder, top = sc.totalBorder, topWidth = 2.0f, bottom = sc.totalBorder, bottomWidth = 2.0f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = player.gameTotal.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                ),
                color = if (player.isLeader) sc.leaderAccent else sc.primaryText
            )
        }
    }
}

@Composable
private fun ScoreCell(
    score: Int?,
    isActive: Boolean,
    width: Dp,
    height: Dp,
    contentDesc: String,
    onClick: () -> Unit
) {
    val sc = LocalScorecardColors.current
    val bg = if (isActive) sc.activeRoundBackground else sc.cellBackground

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(bg)
            .drawCellBorder(sc.gridBorder)
            .clickable(onClick = onClick)
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        if (score != null) {
            if (score == 0) {
                Box(
                    modifier = Modifier
                        .background(sc.leaderAccent.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        ),
                        color = sc.leaderAccent
                    )
                }
            } else {
                Text(
                    text = score.toString(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    ),
                    color = sc.primaryText
                )
            }
        }
    }
}

@Composable
private fun AddPlayerColumn(
    width: Dp,
    headerHeight: Dp,
    totalBodyHeight: Dp,
    onClick: () -> Unit
) {
    val sc = LocalScorecardColors.current
    Column(modifier = Modifier.width(width)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
                .background(sc.headerBackground.copy(alpha = 0.7f))
                .drawCellBorder(sc.gridBorder, bottom = sc.totalBorder, bottomWidth = 1.5f)
                .clickable(onClick = onClick)
                .semantics { contentDescription = "Adicionar jogador" },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Adicionar jogador",
                tint = sc.leaderAccent,
                modifier = Modifier.size(26.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalBodyHeight)
                .background(sc.paperBackground.copy(alpha = 0.6f))
                .drawCellBorder(sc.gridBorder)
        )
    }
}

private fun Modifier.drawCellBorder(
    color: Color,
    top: Color = color,
    bottom: Color = color,
    topWidth: Float = 1f,
    bottomWidth: Float = 1f
): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height
    drawLine(color = top, start = Offset(0f, 0f), end = Offset(w, 0f), strokeWidth = topWidth)
    drawLine(color = bottom, start = Offset(0f, h), end = Offset(w, h), strokeWidth = bottomWidth)
    drawLine(color = color, start = Offset(w, 0f), end = Offset(w, h), strokeWidth = 1f)
}
