package com.somatrem.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.somatrem.app.ui.components.AboutDialog
import com.somatrem.app.ui.components.HistoryBottomSheet
import com.somatrem.app.ui.components.NewGameDialog
import com.somatrem.app.ui.components.PlayerEditBottomSheet
import com.somatrem.app.ui.components.PodiumBottomSheet
import com.somatrem.app.ui.components.QuickManualBottomSheet
import com.somatrem.app.ui.components.ScoreInputBottomSheet
import com.somatrem.app.ui.components.ScorecardTable
import com.somatrem.app.ui.components.ThemePickerDialog
import com.somatrem.app.ui.screens.CameraScannerScreen
import com.somatrem.app.ui.theme.SomaTremTheme
import com.somatrem.app.viewmodel.MainViewModel
import com.somatrem.app.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val container = (application as SomaTremApp).container
        MainViewModelFactory(
            repository = container.gameRepository,
            themePreferences = container.themePreferences,
            scanner = container.dominoTileScanner
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            SomaTremTheme(themeMode = uiState.themeMode) {
                SomaTremRoot(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SomaTremRoot(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val cameraTarget by viewModel.cameraTarget.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val lastScanResult by viewModel.lastScanResult.collectAsStateWithLifecycle()
    val lastCapturedBitmap by viewModel.lastCapturedBitmap.collectAsStateWithLifecycle()
    val podiumDismissedForGameId by viewModel.podiumDismissedForGameId.collectAsStateWithLifecycle()

    var editingPlayerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingScorePlayerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingScoreRound by rememberSaveable { mutableStateOf<Int?>(null) }

    var showManual by rememberSaveable { mutableStateOf(false) }
    var showNewGameDialog by rememberSaveable { mutableStateOf(false) }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    var showOverflowMenu by rememberSaveable { mutableStateOf(false) }

    val activeCameraTarget = cameraTarget
    if (activeCameraTarget != null) {
        CameraScannerScreen(
            target = activeCameraTarget,
            isScanning = isScanning,
            scanResult = lastScanResult,
            capturedBitmap = lastCapturedBitmap,
            onPhotoCaptured = viewModel::processCapturedPhoto,
            onRetry = viewModel::retryCameraCapture,
            onConfirmScore = viewModel::confirmScannedScore,
            onClose = viewModel::closeCameraScanner
        )
        return
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    // Botão de Manual sempre visível em celulares e tablets
                    IconButton(onClick = { showManual = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = stringResource(R.string.manual_action)
                        )
                    }
                    IconButton(onClick = { showNewGameDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.new_game_action)
                        )
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Mais opções"
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.history_action)) },
                                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showHistorySheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.theme_action)) },
                                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showThemeDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.about_action)) },
                                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showAboutDialog = true
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                ScorecardTable(
                    players = uiState.players,
                    activeRound = uiState.activeRound,
                    canAddPlayer = uiState.canAddPlayer,
                    onPlayerHeaderClick = { player -> editingPlayerId = player.id },
                    onScoreCellClick = { player, round ->
                        editingScorePlayerId = player.id
                        editingScoreRound = round
                    },
                    onRoundLabelClick = viewModel::setActiveRound,
                    onAddPlayerClick = viewModel::addPlayer
                )
            }
        }
    }

    val editingPlayer = uiState.players.firstOrNull { it.id == editingPlayerId }
    if (editingPlayer != null) {
        PlayerEditBottomSheet(
            player = editingPlayer,
            canRemovePlayer = uiState.canRemovePlayer,
            onSave = { name, colorArgb ->
                viewModel.updatePlayer(editingPlayer.id, name, colorArgb)
                editingPlayerId = null
            },
            onRemove = {
                viewModel.removePlayer(editingPlayer.id)
                editingPlayerId = null
            },
            onDismiss = { editingPlayerId = null }
        )
    }

    val scorePlayer = uiState.players.firstOrNull { it.id == editingScorePlayerId }
    val scoreRound = editingScoreRound
    if (scorePlayer != null && scoreRound != null) {
        ScoreInputBottomSheet(
            player = scorePlayer,
            roundValue = scoreRound,
            onSaveScore = { newScore ->
                viewModel.updateScore(scorePlayer.id, scoreRound, newScore)
                editingScorePlayerId = null
                editingScoreRound = null
            },
            onOpenCamera = {
                val targetPlayer = scorePlayer
                val targetRound = scoreRound
                editingScorePlayerId = null
                editingScoreRound = null
                viewModel.openCameraScanner(targetPlayer, targetRound)
            },
            onDismiss = {
                editingScorePlayerId = null
                editingScoreRound = null
            }
        )
    }

    if (showManual) {
        QuickManualBottomSheet(onDismiss = { showManual = false })
    }

    if (showNewGameDialog) {
        NewGameDialog(
            onStartKeepPlayers = {
                showNewGameDialog = false
                viewModel.startNewGame(keepPlayers = true)
            },
            onStartResetAll = {
                showNewGameDialog = false
                viewModel.startNewGame(keepPlayers = false)
            },
            onDismiss = { showNewGameDialog = false }
        )
    }

    if (showHistorySheet) {
        HistoryBottomSheet(
            history = history,
            onSelectGame = { gameId ->
                showHistorySheet = false
                viewModel.loadGameFromHistory(gameId)
            },
            onDeleteGame = viewModel::deleteGameFromHistory,
            onDismiss = { showHistorySheet = false }
        )
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            currentTheme = uiState.themeMode,
            onSelect = { mode ->
                viewModel.setThemeMode(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }

    if (uiState.isFinished &&
        uiState.players.isNotEmpty() &&
        podiumDismissedForGameId != uiState.gameId
    ) {
        PodiumBottomSheet(
            players = uiState.players,
            onNewGameKeepPlayers = {
                viewModel.startNewGame(keepPlayers = true)
            },
            onDismiss = viewModel::dismissPodium
        )
    }
}
