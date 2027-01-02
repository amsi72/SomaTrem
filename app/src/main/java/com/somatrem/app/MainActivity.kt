package com.somatrem.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.somatrem.app.data.model.AppThemeMode
import com.somatrem.app.data.model.LocalAppStrings
import com.somatrem.app.data.model.stringsFor
import com.somatrem.app.ui.components.BackupRestoreDialog
import com.somatrem.app.ui.components.ConfirmReplaceScoreDialog
import com.somatrem.app.ui.components.GameRulesDialog
import com.somatrem.app.ui.components.HistoryBottomSheet
import com.somatrem.app.ui.components.LanguagePickerDialog
import com.somatrem.app.ui.components.NewGameDialog
import com.somatrem.app.ui.components.PlayerEditBottomSheet
import com.somatrem.app.ui.components.PodiumBottomSheet
import com.somatrem.app.ui.components.QuickManualBottomSheet
import com.somatrem.app.ui.components.RankingBottomSheet
import com.somatrem.app.ui.components.ScoreInputBottomSheet
import com.somatrem.app.ui.components.ScorecardTable
import com.somatrem.app.ui.components.ThemePickerDialog
import com.somatrem.app.ui.screens.AboutScreen
import com.somatrem.app.ui.screens.CameraScannerScreen
import com.somatrem.app.ui.screens.SupportScreen
import com.somatrem.app.ui.theme.SomaTremTheme
import com.somatrem.app.viewmodel.MainViewModel
import com.somatrem.app.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val container = (application as SomaTremApp).container
        MainViewModelFactory(
            repository = container.gameRepository,
            themePreferences = container.themePreferences,
            tileSegmentedScanner = container.tileSegmentedScanner,
            globalContrastScanner = container.globalContrastScanner,
            tfLiteScanner = container.tfLiteDominoScanner
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalAppStrings provides stringsFor(uiState.language)) {
                SomaTremTheme(themeMode = uiState.themeMode) {
                    SomaTremRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SomaTremRoot(viewModel: MainViewModel) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val savedPlayers by viewModel.savedPlayers.collectAsStateWithLifecycle()
    val champions by viewModel.champions.collectAsStateWithLifecycle()
    val cameraTarget by viewModel.cameraTarget.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val lastScanResult by viewModel.lastScanResult.collectAsStateWithLifecycle()
    val lastCapturedBitmap by viewModel.lastCapturedBitmap.collectAsStateWithLifecycle()
    val captureReadings by viewModel.captureReadings.collectAsStateWithLifecycle()
    val podiumDismissedForGameId by viewModel.podiumDismissedForGameId.collectAsStateWithLifecycle()
    val availableRelease by viewModel.availableRelease.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val isDownloadingUpdate by viewModel.isDownloadingUpdate.collectAsStateWithLifecycle()
    val updateProgress by viewModel.updateProgress.collectAsStateWithLifecycle()

    var editingPlayerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingScorePlayerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingScoreRound by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingReplacePlayerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingReplaceRound by rememberSaveable { mutableStateOf<Int?>(null) }

    var showManual by rememberSaveable { mutableStateOf(false) }
    var showRulesDialog by rememberSaveable { mutableStateOf(false) }
    var showNewGameDialog by rememberSaveable { mutableStateOf(false) }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }
    var showRankingSheet by rememberSaveable { mutableStateOf(false) }
    var showBackupDialog by rememberSaveable { mutableStateOf(false) }
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showAboutScreen by rememberSaveable { mutableStateOf(false) }
    var showSupportScreen by rememberSaveable { mutableStateOf(false) }
    var showOverflowMenu by rememberSaveable { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(context, uri) { ok ->
                Toast.makeText(
                    context,
                    if (ok) s.backupExportSuccess else s.backupErrorToast,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(context, uri) { ok ->
                Toast.makeText(
                    context,
                    if (ok) s.backupImportSuccess else s.backupErrorToast,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val activeCameraTarget = cameraTarget
    if (activeCameraTarget != null) {
        CameraScannerScreen(
            target = activeCameraTarget,
            selectedMode = uiState.scanEngineMode,
            hasTfLiteModel = viewModel.hasTfLiteModel(),
            isScanning = isScanning,
            scanResult = lastScanResult,
            capturedBitmap = lastCapturedBitmap,
            previousReadings = captureReadings,
            doubleBlankPoints = uiState.doubleBlankPoints,
            onSelectMode = viewModel::setScanEngineMode,
            onImportTfLiteModel = { uri ->
                viewModel.importTfLiteModel(uri) { ok ->
                    Toast.makeText(
                        context,
                        if (ok) "Modelo .tflite importado!" else "Falha ao importar modelo.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onPhotoCaptured = viewModel::processCapturedPhoto,
            onRetry = viewModel::retryCameraCapture,
            onTakeNextCapture = viewModel::recordCaptureAndTakeNext,
            onConfirmScore = viewModel::confirmScannedScore,
            onClose = viewModel::closeCameraScanner
        )
        return
    }

    if (showSupportScreen) {
        SupportScreen(onClose = { showSupportScreen = false })
        return
    }

    if (showManual) {
        QuickManualBottomSheet(
            language = uiState.language,
            onDismiss = { showManual = false }
        )
        return
    }

    if (showAboutScreen) {
        AboutScreen(
            currentLanguage = uiState.language,
            autoUpdateEnabled = uiState.autoUpdateEnabled,
            isCheckingUpdate = isCheckingUpdate,
            onToggleAutoUpdate = viewModel::setAutoUpdateEnabled,
            onCheckUpdate = {
                viewModel.checkForUpdates {
                    Toast.makeText(context, s.upToDateToast, Toast.LENGTH_SHORT).show()
                }
            },
            onOpenSupport = { showSupportScreen = true },
            onOpenLanguagePicker = { showLanguageDialog = true },
            onClose = { showAboutScreen = false }
        )
        if (showLanguageDialog) {
            LanguagePickerDialog(
                currentLanguage = uiState.language,
                onSelect = { lang ->
                    viewModel.setLanguage(lang)
                    showLanguageDialog = false
                },
                onDismiss = { showLanguageDialog = false }
            )
        }
        val aboutRelease = availableRelease
        if (aboutRelease != null) {
            UpdateAvailableDialog(
                versionName = aboutRelease.versionName,
                notes = aboutRelease.notes,
                isDownloading = isDownloadingUpdate,
                progress = updateProgress,
                onUpdateNow = {
                    viewModel.downloadAndInstallUpdate(context) {
                        Toast.makeText(context, s.downloadFailedToast, Toast.LENGTH_SHORT).show()
                    }
                },
                onDismiss = viewModel::dismissUpdateDialog
            )
        }
        return
    }

    val isDarkActive = uiState.themeMode != AppThemeMode.CLASSIC_LIGHT

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
                            text = s.appSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleDarkMode) {
                        Icon(
                            imageVector = if (isDarkActive) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (isDarkActive) s.lightModeToggle else s.darkModeToggle
                        )
                    }
                    IconButton(onClick = { showRulesDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.FactCheck,
                            contentDescription = s.gameRulesAction
                        )
                    }
                    IconButton(onClick = { showManual = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = s.manual
                        )
                    }
                    IconButton(onClick = { showNewGameDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = s.newGame
                        )
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = s.moreOptions
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(s.history) },
                                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showHistorySheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(s.ranking) },
                                leadingIcon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showRankingSheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(s.backupRestore) },
                                leadingIcon = { Icon(Icons.Rounded.SaveAlt, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showBackupDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(s.theme) },
                                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showThemeDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(s.language) },
                                leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showLanguageDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(s.support) },
                                leadingIcon = { Icon(Icons.Rounded.FavoriteBorder, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showSupportScreen = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(s.about) },
                                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showAboutScreen = true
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
                        if (player.scores.containsKey(round)) {
                            pendingReplacePlayerId = player.id
                            pendingReplaceRound = round
                        } else {
                            editingScorePlayerId = player.id
                            editingScoreRound = round
                        }
                    },
                    onRoundLabelClick = viewModel::setActiveRound,
                    onAddPlayerClick = viewModel::addPlayer
                )
            }
        }
    }

    val needsInitialRulesPrompt = !uiState.isLoading &&
        uiState.gameId > 0L &&
        !uiState.rulesConfirmed &&
        !uiState.hasAnyScore &&
        !showNewGameDialog

    if (showRulesDialog || needsInitialRulesPrompt) {
        GameRulesDialog(
            currentStartMode = uiState.startMode,
            currentFirstTurnMode = uiState.firstTurnMode,
            currentDoubleBlankPoints = uiState.doubleBlankPoints,
            isInitialPrompt = needsInitialRulesPrompt && !showRulesDialog,
            onSave = { startMode, firstTurnMode, doubleBlankPts ->
                viewModel.updateGameRules(startMode, firstTurnMode, doubleBlankPts)
                showRulesDialog = false
            },
            onDismiss = { showRulesDialog = false }
        )
    }

    val pendingPlayer = uiState.players.firstOrNull { it.id == pendingReplacePlayerId }
    val pendingRound = pendingReplaceRound
    val existingScoreVal = if (pendingPlayer != null && pendingRound != null) {
        pendingPlayer.scores[pendingRound]
    } else {
        null
    }
    if (pendingPlayer != null && pendingRound != null && existingScoreVal != null) {
        ConfirmReplaceScoreDialog(
            playerName = pendingPlayer.name,
            roundValue = pendingRound,
            existingScore = existingScoreVal,
            onConfirm = {
                editingScorePlayerId = pendingPlayer.id
                editingScoreRound = pendingRound
                pendingReplacePlayerId = null
                pendingReplaceRound = null
            },
            onDismiss = {
                pendingReplacePlayerId = null
                pendingReplaceRound = null
            }
        )
    }

    val editingPlayer = uiState.players.firstOrNull { it.id == editingPlayerId }
    if (editingPlayer != null) {
        PlayerEditBottomSheet(
            player = editingPlayer,
            canRemovePlayer = uiState.canRemovePlayer,
            savedPlayers = savedPlayers,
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
            doubleBlankPoints = uiState.doubleBlankPoints,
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

    if (showNewGameDialog) {
        NewGameDialog(
            initialStartMode = uiState.startMode,
            initialFirstTurnMode = uiState.firstTurnMode,
            initialDoubleBlankPoints = uiState.doubleBlankPoints,
            onStartKeepPlayers = { startMode, firstTurnMode, doubleBlankPts ->
                showNewGameDialog = false
                viewModel.startNewGame(
                    keepPlayers = true,
                    startMode = startMode,
                    firstTurnMode = firstTurnMode,
                    doubleBlankPoints = doubleBlankPts
                )
            },
            onStartResetAll = { startMode, firstTurnMode, doubleBlankPts ->
                showNewGameDialog = false
                viewModel.startNewGame(
                    keepPlayers = false,
                    startMode = startMode,
                    firstTurnMode = firstTurnMode,
                    doubleBlankPoints = doubleBlankPts
                )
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

    if (showRankingSheet) {
        RankingBottomSheet(
            champions = champions,
            onDismiss = { showRankingSheet = false }
        )
    }

    if (showBackupDialog) {
        BackupRestoreDialog(
            onExportClick = {
                showBackupDialog = false
                exportBackupLauncher.launch("somatrem_backup.json")
            },
            onImportClick = {
                showBackupDialog = false
                importBackupLauncher.launch(arrayOf("application/json", "*/*"))
            },
            onDismiss = { showBackupDialog = false }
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

    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguage = uiState.language,
            onSelect = { lang ->
                viewModel.setLanguage(lang)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    val release = availableRelease
    if (release != null) {
        UpdateAvailableDialog(
            versionName = release.versionName,
            notes = release.notes,
            isDownloading = isDownloadingUpdate,
            progress = updateProgress,
            onUpdateNow = {
                viewModel.downloadAndInstallUpdate(context) {
                    Toast.makeText(context, s.downloadFailedToast, Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = viewModel::dismissUpdateDialog
        )
    }

    if (uiState.isFinished &&
        uiState.players.isNotEmpty() &&
        podiumDismissedForGameId != uiState.gameId
    ) {
        PodiumBottomSheet(
            players = uiState.players,
            onNewGameKeepPlayers = {
                viewModel.dismissPodium()
                showNewGameDialog = true
            },
            onDismiss = viewModel::dismissPodium
        )
    }
}

@Composable
private fun UpdateAvailableDialog(
    versionName: String,
    notes: String,
    isDownloading: Boolean,
    progress: Float,
    onUpdateNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${s.updateAvailableTitle}: v$versionName", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                if (notes.isNotBlank()) {
                    Text(
                        text = notes.take(450),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (isDownloading) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "${s.downloadingUpdate} ${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateNow,
                enabled = !isDownloading
            ) {
                Text(s.updateNowBtn)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDownloading
            ) {
                Text(s.updateLaterBtn)
            }
        }
    )
}
