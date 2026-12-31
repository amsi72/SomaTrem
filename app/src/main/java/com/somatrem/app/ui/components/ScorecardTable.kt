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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.somatrem.app.data.model.LocalAppStrings
import com.somatrem.app.data.model.PlayerUiModel
import com.somatrem.app.data.model.TrainColors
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
    val s = LocalAppStrings.current
    val horizontalScroll = rememberScrollState()
    val verticalScroll = rememberScrollState()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(sc.paperBackground)
    ) {
        val labelColWidth = if (maxWidth < 380.dp) 80.dp else 94.dp
        val addColWidth = if (canAddPlayer) 42.dp else 0.dp
        val minPlayerColWidth = 84.dp
        val availableForPlayers = (maxWidth - labelColWidth - addColWidth).coerceAtLeast(0.dp)
        val playerCount = players.size.coerceAtLeast(1)
        val proportionalWidth = availableForPlayers / playerCount
        val playerColWidth = if (proportionalWidth > minPlayerColWidth) proportionalWidth else minPlayerColWidth

        // Em modo retrato (altura >= 460dp), todas as linhas cabem juntas na mesma tela sem rolagem vertical.
        val fitsVertically = maxHeight >= 460.dp
        val totalUnits = 2.05f + (13f * 1.0f) + 0.95f + 1.15f // 17.15f
        val unitHeight = if (fitsVertically) {
            (maxHeight / totalUnits)
        } else {
            34.dp
        }

        val headerHeight = (unitHeight * 2.05f).coerceAtLeast(70.dp)
        val roundRowHeight = unitHeight.coerceAtLeast(27.dp)
        val subTotalHeight = (unitHeight * 0.95f).coerceAtLeast(29.dp)
        val gameTotalHeight = (unitHeight * 1.15f).coerceAtLeast(34.dp)

        val tableContent: @Composable () -> Unit = {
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
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column(verticalArrangement = Arrangement.Center) {
                            Text(
                                text = s.playersHeader,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (headerHeight < 76.dp) 11.sp else 12.sp,
                                    lineHeight = 13.sp
                                ),
                                color = sc.primaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${players.size} ${s.playersShortCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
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

                    // Subtotal
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(subTotalHeight)
                            .background(sc.subTotalBackground)
                            .drawCellBorder(
                                sc.gridBorder,
                                top = sc.totalBorder,
                                topWidth = 1.2f,
                                bottom = sc.totalBorder,
                                bottomWidth = 1.2f
                            )
                            .padding(horizontal = 5.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = s.subTotal,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (subTotalHeight < 34.dp) 11.sp else 12.sp
                            ),
                            color = sc.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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

                    // Total Geral
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(gameTotalHeight)
                            .background(sc.gameTotalBackground)
                            .drawCellBorder(
                                sc.gridBorder,
                                top = sc.totalBorder,
                                topWidth = 2.0f,
                                bottom = sc.totalBorder,
                                bottomWidth = 2.0f
                            )
                            .padding(horizontal = 5.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = s.gameTotal,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (gameTotalHeight < 42.dp) 11.sp else 12.sp,
                                lineHeight = 13.sp
                            ),
                            color = sc.primaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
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
        }

        if (fitsVertically) {
            Column(modifier = Modifier.fillMaxSize()) {
                tableContent()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(verticalScroll)
            ) {
                tableContent()
                Spacer(modifier = Modifier.height(8.dp))
            }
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
    val s = LocalAppStrings.current
    val bg = if (isActive) sc.activeRoundBackground else sc.headerBackground
    val tileHeight = (height - 9.dp).coerceIn(17.dp, 24.dp)
    val tileWidth = (tileHeight * 2.0f).coerceAtMost(width - 28.dp)

    Row(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(bg)
            .drawCellBorder(sc.gridBorder)
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp)
            .semantics {
                contentDescription = "${s.roundPrefix} $round"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = round.toString(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                fontSize = if (height < 33.dp) 12.sp else 13.sp
            ),
            color = if (isActive) sc.leaderAccent else sc.primaryText,
            modifier = Modifier.width(20.dp),
            textAlign = TextAlign.Center
        )
        DominoTileIcon(
            pipCount = round,
            width = tileWidth,
            height = tileHeight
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
    val s = LocalAppStrings.current
    val trainColor = Color(player.trainColorArgb)
    val isLightTrain = TrainColors.isLightColor(player.trainColorArgb)
    val nameBadgeBg = if (isLightTrain) {
        trainColor.copy(alpha = 0.85f)
    } else {
        trainColor.copy(alpha = 0.22f)
    }
    val nameBadgeBorder = if (isLightTrain) {
        sc.gridBorder.copy(alpha = 0.9f)
    } else {
        trainColor.copy(alpha = 0.55f)
    }
    val nameTextColor = if (isLightTrain) {
        Color(0xFF172129)
    } else {
        sc.primaryText
    }
    val trainH = (headerHeight * 0.42f).coerceIn(24.dp, 36.dp)
    val trainW = (trainH * 1.56f).coerceAtMost(width - 10.dp)

    Column(modifier = Modifier.width(width)) {
        // Cabeçalho com faixa da cor do trem + trem maior + nome em negrito com fundo/badge
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
                .background(sc.headerBackground)
                .drawCellBorder(sc.gridBorder, bottom = sc.totalBorder, bottomWidth = 1.5f)
                .clickable(onClick = onHeaderClick)
                .semantics { contentDescription = "${s.editPlayer}: ${player.name}" },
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
                    .padding(horizontal = 3.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                TrainIconBadge(
                    colorArgb = player.trainColorArgb,
                    width = trainW,
                    height = trainH
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(nameBadgeBg)
                        .border(0.75.dp, nameBadgeBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 3.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (headerHeight < 78.dp) 10.5.sp else 11.5.sp,
                            lineHeight = 12.5.sp
                        ),
                        color = nameTextColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Pontuações superiores (12..7)
        GameConstants.UPPER_ROUNDS.forEach { round ->
            ScoreCell(
                score = player.scores[round],
                isActive = round == activeRound,
                width = width,
                height = roundRowHeight,
                contentDesc = "${player.name}, ${s.roundPrefix} $round, ${player.scores[round] ?: ""}",
                onClick = { onScoreClick(round) }
            )
        }

        // Subtotal
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(subTotalHeight)
                .background(sc.subTotalBackground)
                .drawCellBorder(
                    sc.gridBorder,
                    top = sc.totalBorder,
                    topWidth = 1.2f,
                    bottom = sc.totalBorder,
                    bottomWidth = 1.2f
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = player.subTotal.toString(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (subTotalHeight < 33.dp) 13.sp else 14.sp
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
                contentDesc = "${player.name}, ${s.roundPrefix} $round, ${player.scores[round] ?: ""}",
                onClick = { onScoreClick(round) }
            )
        }

        // Total Geral
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(gameTotalHeight)
                .background(if (player.isLeader) sc.leaderCellBackground else sc.gameTotalBackground)
                .drawCellBorder(
                    sc.gridBorder,
                    top = sc.totalBorder,
                    topWidth = 2.0f,
                    bottom = sc.totalBorder,
                    bottomWidth = 2.0f
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = player.gameTotal.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (gameTotalHeight < 40.dp) 14.sp else 16.sp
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
                        .background(sc.leaderAccent.copy(alpha = 0.14f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (height < 33.dp) 12.sp else 14.sp
                        ),
                        color = sc.leaderAccent
                    )
                }
            } else {
                Text(
                    text = score.toString(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (height < 33.dp) 13.sp else 15.sp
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
    val s = LocalAppStrings.current
    Column(modifier = Modifier.width(width)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
                .background(sc.headerBackground.copy(alpha = 0.7f))
                .drawCellBorder(sc.gridBorder, bottom = sc.totalBorder, bottomWidth = 1.5f)
                .clickable(onClick = onClick)
                .semantics { contentDescription = s.addPlayer },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = s.addPlayer,
                tint = sc.leaderAccent,
                modifier = Modifier.size(22.dp)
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
