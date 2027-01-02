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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.somatrem.app.data.model.LocalAppStrings
import com.somatrem.app.data.model.PlayerUiModel
import com.somatrem.app.data.model.SavedPlayerItem
import com.somatrem.app.data.model.ScoreCalculator
import com.somatrem.app.data.model.TrainColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerEditBottomSheet(
    player: PlayerUiModel,
    canRemovePlayer: Boolean,
    savedPlayers: List<SavedPlayerItem> = emptyList(),
    onSave: (name: String, colorArgb: Long) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by rememberSaveable(player.id) { mutableStateOf(player.name) }
    var selectedColorArgb by rememberSaveable(player.id) { mutableLongStateOf(player.trainColorArgb) }
    var showCustomPicker by rememberSaveable(player.id) { mutableStateOf(false) }
    var showSavedDropdown by remember { mutableStateOf(false) }

    var r by remember(selectedColorArgb) { mutableFloatStateOf(((selectedColorArgb shr 16) and 0xFF).toFloat()) }
    var g by remember(selectedColorArgb) { mutableFloatStateOf(((selectedColorArgb shr 8) and 0xFF).toFloat()) }
    var b by remember(selectedColorArgb) { mutableFloatStateOf((selectedColorArgb and 0xFF).toFloat()) }

    val filteredSavedPlayers = remember(savedPlayers, name) {
        val query = name.trim()
        if (query.isEmpty() || ScoreCalculator.isDefaultPlayerName(query)) {
            savedPlayers
        } else {
            val matches = savedPlayers.filter { it.name.contains(query, ignoreCase = true) }
            if (matches.size == 1 && matches.first().name.equals(query, ignoreCase = true)) {
                savedPlayers
            } else {
                matches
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
                modifier = Modifier.fillMaxWidth()
            ) {
                TrainIconBadge(colorArgb = selectedColorArgb, width = 40.dp, height = 26.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = s.editPlayer,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { raw ->
                        if (raw.length <= 24) {
                            name = ScoreCalculator.capitalizeFirst(raw)
                            if (savedPlayers.isNotEmpty()) {
                                showSavedDropdown = true
                            }
                        }
                    },
                    label = { Text(s.playerNameLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    trailingIcon = if (savedPlayers.isNotEmpty()) {
                        {
                            IconButton(onClick = { showSavedDropdown = !showSavedDropdown }) {
                                Icon(
                                    imageVector = if (showSavedDropdown) {
                                        Icons.Rounded.ArrowDropUp
                                    } else {
                                        Icons.Rounded.ArrowDropDown
                                    },
                                    contentDescription = s.savedPlayersLabel
                                )
                            }
                        }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                if (ScoreCalculator.isDefaultPlayerName(name)) {
                                    name = ""
                                }
                                if (savedPlayers.isNotEmpty()) {
                                    showSavedDropdown = true
                                }
                            }
                        }
                )

                DropdownMenu(
                    expanded = showSavedDropdown && filteredSavedPlayers.isNotEmpty(),
                    onDismissRequest = { showSavedDropdown = false },
                    properties = PopupProperties(focusable = false),
                    modifier = Modifier.heightIn(max = 220.dp)
                ) {
                    filteredSavedPlayers.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.name, fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                TrainIconBadge(
                                    colorArgb = item.lastColorArgb,
                                    width = 26.dp,
                                    height = 17.dp
                                )
                            },
                            onClick = {
                                name = item.name
                                showSavedDropdown = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cor do trem",
                    style = MaterialTheme.typography.labelLarge
                )
                TextButton(onClick = { showCustomPicker = !showCustomPicker }) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showCustomPicker) "Ocultar cor livre" else "Cor livre")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TrainColors.palette.forEach { option ->
                    val isSelected = selectedColorArgb == option.argb
                    val isLight = TrainColors.isLightColor(option.argb)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(option.argb))
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable { selectedColorArgb = option.argb },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = option.name,
                                tint = if (isLight) Color(0xFF172129) else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            if (showCustomPicker) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Vermelho: ${r.toInt()}", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = r,
                        onValueChange = {
                            r = it
                            selectedColorArgb = rgbToArgb(r.toInt(), g.toInt(), b.toInt())
                        },
                        valueRange = 0f..255f
                    )
                    Text("Verde: ${g.toInt()}", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = g,
                        onValueChange = {
                            g = it
                            selectedColorArgb = rgbToArgb(r.toInt(), g.toInt(), b.toInt())
                        },
                        valueRange = 0f..255f
                    )
                    Text("Azul: ${b.toInt()}", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = b,
                        onValueChange = {
                            b = it
                            selectedColorArgb = rgbToArgb(r.toInt(), g.toInt(), b.toInt())
                        },
                        valueRange = 0f..255f
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = { onSave(name, selectedColorArgb) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Salvar", fontWeight = FontWeight.Bold)
                }
            }

            if (canRemovePlayer) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onRemove,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Remover jogador", color = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun rgbToArgb(r: Int, g: Int, b: Int): Long {
    val rr = r.coerceIn(0, 255).toLong()
    val gg = g.coerceIn(0, 255).toLong()
    val bb = b.coerceIn(0, 255).toLong()
    return (0xFFL shl 24) or (rr shl 16) or (gg shl 8) or bb
}
