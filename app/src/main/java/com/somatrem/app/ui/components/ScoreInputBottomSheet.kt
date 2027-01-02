package com.somatrem.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.somatrem.app.BuildConfig
import com.somatrem.app.data.model.GameConstants
import com.somatrem.app.data.model.LocalAppStrings
import com.somatrem.app.data.model.PlayerUiModel
import com.somatrem.app.data.model.ScoreCalculator

private data class QuickScoreChip(val label: String, val points: Int)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScoreInputBottomSheet(
    player: PlayerUiModel,
    roundValue: Int,
    doubleBlankPoints: Int = 50,
    onSaveScore: (Int?) -> Unit,
    onOpenCamera: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialScore = player.scores[roundValue]?.toString().orEmpty()
    var inputText by rememberSaveable(player.id, roundValue) { mutableStateOf(initialScore) }
    var showTileSelector by rememberSaveable { mutableStateOf(false) }

    val quickAdds = remember(doubleBlankPoints) {
        buildList {
            if (doubleBlankPoints > 0) {
                add(QuickScoreChip("+0/0 (+$doubleBlankPoints)", doubleBlankPoints))
            }
            for (n in 1..12) {
                add(QuickScoreChip("+$n", n))
                add(QuickScoreChip("+$n/$n", n * 2))
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    TrainIconBadge(colorArgb = player.trainColorArgb, width = 38.dp, height = 24.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${s.roundPrefix} $roundValue",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                DominoTileIcon(pipCount = roundValue, width = 56.dp, height = 28.dp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (BuildConfig.HAS_CAMERA_SCANNER) {
                // Botão destacado de câmera (somente na versão completa)
                FilledTonalButton(
                    onClick = onOpenCamera,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = s.takePhoto,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            // Botão de seleção visual por blocos coloridos das pedras
            OutlinedButton(
                onClick = { showTileSelector = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ViewModule,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = s.selectTilesBtn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = inputText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(3)
                    inputText = filtered
                },
                label = { Text(s.scorePointsLabel) },
                placeholder = { Text(s.scoreHint) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Atalhos rápidos (+1, +1/1, +2, +2/2 ... +12, +12/12)
            Text(
                text = s.quickShortcuts,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AssistChip(
                    onClick = { inputText = "0" },
                    label = { Text(s.brokeZero, fontWeight = FontWeight.Bold) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                quickAdds.forEach { chip ->
                    AssistChip(
                        onClick = {
                            val current = ScoreCalculator.parseScoreSafely(inputText) ?: 0
                            inputText = (current + chip.points).coerceAtMost(GameConstants.MAX_SCORE).toString()
                        },
                        label = { Text(chip.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(s.cancel)
                }
                Button(
                    onClick = {
                        onSaveScore(ScoreCalculator.parseScoreSafely(inputText))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(s.confirm, fontWeight = FontWeight.Bold)
                }
            }

            if (player.scores.containsKey(roundValue)) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = { onSaveScore(null) },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Backspace,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.clearCell)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showTileSelector) {
        TileColorSelectorDialog(
            initialTotal = ScoreCalculator.parseScoreSafely(inputText) ?: 0,
            doubleBlankPoints = doubleBlankPoints,
            onApplyTotal = { sum ->
                inputText = sum.coerceIn(GameConstants.MIN_SCORE, GameConstants.MAX_SCORE).toString()
                showTileSelector = false
            },
            onDismiss = { showTileSelector = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TileColorSelectorDialog(
    initialTotal: Int,
    doubleBlankPoints: Int,
    onApplyTotal: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val selectedBlocks = remember {
        mutableStateListOf<Int>().apply {
            if (initialTotal > 0) add(initialTotal)
        }
    }
    val runningTotal = selectedBlocks.sum().coerceAtMost(GameConstants.MAX_SCORE)
    val countsByPip = selectedBlocks.groupingBy { it }.eachCount()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(s.selectTilesTitle, fontWeight = FontWeight.Bold)
                Text(
                    text = s.selectTilesSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${s.selectedSumLabel}: $runningTotal ${s.ptsSuffix}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (selectedBlocks.isNotEmpty()) {
                            Text(
                                text = selectedBlocks.joinToString(" + "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    (12 downTo 0).toList().chunked(3).forEach { rowValues ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowValues.forEach { value ->
                                val bgColor = dominoBlockDisplayColor(value)
                                val isLight = isLightDominoBlock(value)
                                val fgColor = if (isLight) Color(0xFF121726) else Color.White
                                val count = countsByPip[value] ?: 0

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(60.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bgColor)
                                        .border(
                                            width = if (count > 0) 2.5.dp else 1.dp,
                                            color = if (count > 0) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Black.copy(alpha = 0.25f)
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            if (runningTotal + value <= GameConstants.MAX_SCORE) {
                                                selectedBlocks.add(value)
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.width(26.dp)
                                    ) {
                                        Text(
                                            text = value.toString(),
                                            color = fgColor,
                                            fontSize = 16.sp,
                                            lineHeight = 17.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        if (count > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(Color.Black.copy(alpha = 0.72f))
                                                    .padding(horizontal = 4.dp, vertical = 0.5.dp)
                                            ) {
                                                Text(
                                                    text = "×$count",
                                                    color = Color.White,
                                                    fontSize = 9.5.sp,
                                                    lineHeight = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    DominoHalfPipsIcon(
                                        pipCount = value,
                                        pipColor = fgColor,
                                        width = 42.dp,
                                        height = 38.dp
                                    )
                                }
                            }
                            repeat(3 - rowValues.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                if (doubleBlankPoints > 0) {
                    FilledTonalButton(
                        onClick = {
                            if (runningTotal + doubleBlankPoints <= GameConstants.MAX_SCORE) {
                                selectedBlocks.add(doubleBlankPoints)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("0-0 (+$doubleBlankPoints)", fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (selectedBlocks.isNotEmpty()) {
                                selectedBlocks.removeAt(selectedBlocks.lastIndex)
                            }
                        },
                        enabled = selectedBlocks.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.undoLastBtn)
                    }
                    OutlinedButton(
                        onClick = { selectedBlocks.clear() },
                        enabled = selectedBlocks.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.clearSelectionBtn)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApplyTotal(runningTotal) }) {
                Text(s.applyTotalBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        }
    )
}
