package com.somatrem.app.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.somatrem.app.data.local.GameEntity
import com.somatrem.app.data.local.PlayerEntity
import com.somatrem.app.data.local.ScoreEntity
import com.somatrem.app.data.model.AppLanguage
import com.somatrem.app.data.model.AppThemeMode
import com.somatrem.app.data.model.ChampionItem
import com.somatrem.app.data.model.GameConstants
import com.somatrem.app.data.model.GameHistoryItem
import com.somatrem.app.data.model.PlayerUiModel
import com.somatrem.app.data.model.SavedPlayerItem
import com.somatrem.app.data.model.ScoreCalculator
import com.somatrem.app.data.repository.GameRepository
import com.somatrem.app.data.repository.ThemePreferences
import com.somatrem.app.scanner.DominoScanResult
import com.somatrem.app.scanner.DominoTileScanner
import com.somatrem.app.scanner.ScanEngineMode
import com.somatrem.app.scanner.TfLiteDominoScanner
import com.somatrem.app.updater.ReleaseInfo
import com.somatrem.app.updater.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class MainUiState(
    val isLoading: Boolean = true,
    val gameId: Long = 0L,
    val activeRound: Int = 12,
    val isFinished: Boolean = false,
    val startMode: Int = 0,
    val firstTurnMode: Int = 0,
    val doubleBlankPoints: Int = 50,
    val rulesConfirmed: Boolean = true,
    val hasAnyScore: Boolean = false,
    val players: List<PlayerUiModel> = emptyList(),
    val themeMode: AppThemeMode = AppThemeMode.CLASSIC_LIGHT,
    val language: AppLanguage = AppLanguage.PT,
    val autoUpdateEnabled: Boolean = true,
    val scanEngineMode: ScanEngineMode = ScanEngineMode.TFLITE_LOCAL,
    val canAddPlayer: Boolean = false,
    val canRemovePlayer: Boolean = false
)

data class CameraTarget(
    val playerId: Long,
    val playerName: String,
    val playerColorArgb: Long,
    val roundValue: Int
)

class MainViewModel(
    private val repository: GameRepository,
    private val themePreferences: ThemePreferences,
    private val tileSegmentedScanner: DominoTileScanner,
    private val globalContrastScanner: DominoTileScanner,
    private val tfLiteScanner: TfLiteDominoScanner
) : ViewModel() {

    private val _podiumDismissedForGameId = MutableStateFlow<Long?>(null)
    val podiumDismissedForGameId: StateFlow<Long?> = _podiumDismissedForGameId.asStateFlow()

    private val _cameraTarget = MutableStateFlow<CameraTarget?>(null)
    val cameraTarget: StateFlow<CameraTarget?> = _cameraTarget.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _lastScanResult = MutableStateFlow<DominoScanResult?>(null)
    val lastScanResult: StateFlow<DominoScanResult?> = _lastScanResult.asStateFlow()

    private val _lastCapturedBitmap = MutableStateFlow<Bitmap?>(null)
    val lastCapturedBitmap: StateFlow<Bitmap?> = _lastCapturedBitmap.asStateFlow()

    private val _captureReadings = MutableStateFlow<List<Int>>(emptyList())
    val captureReadings: StateFlow<List<Int>> = _captureReadings.asStateFlow()

    private val _availableRelease = MutableStateFlow<ReleaseInfo?>(null)
    val availableRelease: StateFlow<ReleaseInfo?> = _availableRelease.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _isDownloadingUpdate = MutableStateFlow(false)
    val isDownloadingUpdate: StateFlow<Boolean> = _isDownloadingUpdate.asStateFlow()

    private val _updateProgress = MutableStateFlow(0f)
    val updateProgress: StateFlow<Float> = _updateProgress.asStateFlow()

    private var didAutoCheckOnLaunch = false
    private var lastDarkTheme: AppThemeMode = AppThemeMode.GRAPHITE
    private val playersRaw = mutableMapOf<Long, PlayerEntity>()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val activeGameFlow = repository.currentGame.flatMapLatest { game ->
        if (game == null) {
            flowOf(Triple<GameEntity?, List<PlayerEntity>, List<ScoreEntity>>(null, emptyList(), emptyList()))
        } else {
            combine(
                repository.observePlayers(game.id),
                repository.observeScores(game.id)
            ) { players, scores ->
                Triple(game, players, scores)
            }
        }
    }

    val uiState: StateFlow<MainUiState> = combine(
        activeGameFlow,
        themePreferences.themeMode,
        themePreferences.language,
        themePreferences.autoUpdateEnabled,
        themePreferences.scanEngineMode
    ) { (game, playerEntities, scoreEntities), themeMode, language, autoUpdateEnabled, scanMode ->
        if (!themeMode.isLight) lastDarkTheme = themeMode
        if (game == null) {
            MainUiState(
                isLoading = true,
                themeMode = themeMode,
                language = language,
                autoUpdateEnabled = autoUpdateEnabled,
                scanEngineMode = scanMode
            )
        } else {
            playersRaw.clear()
            playerEntities.forEach { playersRaw[it.id] = it }

            val scoresByPlayer: Map<Long, Map<Int, Int>> = scoreEntities
                .groupBy { it.playerId }
                .mapValues { (_, list) -> list.associate { it.roundValue to it.score } }

            val leaders = ScoreCalculator.leaderPlayerIds(
                playerIds = playerEntities.map { it.id },
                scoresByPlayer = scoresByPlayer
            )

            val playerUiModels = playerEntities.map { entity ->
                val map = scoresByPlayer[entity.id].orEmpty()
                PlayerUiModel(
                    id = entity.id,
                    name = ScoreCalculator.localizedPlayerName(entity.name, language),
                    trainColorArgb = entity.trainColorArgb,
                    position = entity.position,
                    scores = map,
                    subTotal = ScoreCalculator.subTotal(map),
                    gameTotal = ScoreCalculator.gameTotal(map),
                    isLeader = entity.id in leaders
                )
            }

            MainUiState(
                isLoading = false,
                gameId = game.id,
                activeRound = game.activeRound,
                isFinished = game.isFinished,
                startMode = game.startMode,
                firstTurnMode = game.firstTurnMode,
                doubleBlankPoints = game.doubleBlankPoints,
                rulesConfirmed = game.rulesConfirmed,
                hasAnyScore = scoreEntities.isNotEmpty(),
                players = playerUiModels,
                themeMode = themeMode,
                language = language,
                autoUpdateEnabled = autoUpdateEnabled,
                scanEngineMode = scanMode,
                canAddPlayer = playerEntities.size < GameConstants.MAX_PLAYERS,
                canRemovePlayer = playerEntities.size > GameConstants.MIN_PLAYERS
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    val history: StateFlow<List<GameHistoryItem>> = repository.gameHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val savedPlayers: StateFlow<List<SavedPlayerItem>> = repository.savedPlayers
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val champions: StateFlow<List<ChampionItem>> = repository.champions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.ensureCurrentGame()
        }
        viewModelScope.launch {
            val enabled = themePreferences.autoUpdateEnabled.first()
            if (enabled && !didAutoCheckOnLaunch) {
                didAutoCheckOnLaunch = true
                val release = UpdateChecker.checkLatestRelease()
                if (release != null) {
                    _availableRelease.value = release
                }
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        if (!mode.isLight) lastDarkTheme = mode
        viewModelScope.launch {
            themePreferences.setThemeMode(mode)
        }
    }

    fun toggleDarkMode() {
        val next = if (uiState.value.themeMode.isLight) {
            lastDarkTheme
        } else {
            AppThemeMode.CLASSIC_LIGHT
        }
        setThemeMode(next)
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            themePreferences.setLanguage(language)
        }
    }

    fun setAutoUpdateEnabled(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setAutoUpdateEnabled(enabled)
        }
    }

    fun setScanEngineMode(mode: ScanEngineMode) {
        viewModelScope.launch {
            themePreferences.setScanEngineMode(mode)
            val existing = _lastCapturedBitmap.value
            if (existing != null) {
                runScanner(existing, mode)
            }
        }
    }

    fun hasTfLiteModel(): Boolean = tfLiteScanner.hasAnyModel()

    fun importTfLiteModel(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = tfLiteScanner.importModelFromUri(uri)
            onResult(ok)
            if (ok) {
                val existing = _lastCapturedBitmap.value
                if (existing != null && uiState.value.scanEngineMode == ScanEngineMode.TFLITE_LOCAL) {
                    runScanner(existing, ScanEngineMode.TFLITE_LOCAL)
                }
            }
        }
    }

    fun exportBackupToUri(context: Context, uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val state = uiState.value
                    val settingsJson = JSONObject().apply {
                        put("themeMode", state.themeMode.storageKey)
                        put("language", state.language.code)
                        put("autoUpdateEnabled", state.autoUpdateEnabled)
                        put("scanEngineMode", state.scanEngineMode.storageKey)
                    }
                    val payload = repository.exportBackupJson(settingsJson)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: return@withContext false
                    true
                } catch (_: Exception) {
                    false
                }
            }
            onResult(ok)
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    } ?: return@withContext false
                    val settings = repository.importBackupJson(raw)
                    if (settings.has("themeMode")) {
                        themePreferences.setThemeMode(AppThemeMode.fromStorageKey(settings.optString("themeMode")))
                    }
                    if (settings.has("language")) {
                        themePreferences.setLanguage(AppLanguage.fromCode(settings.optString("language")))
                    }
                    if (settings.has("autoUpdateEnabled")) {
                        themePreferences.setAutoUpdateEnabled(settings.optBoolean("autoUpdateEnabled", true))
                    }
                    if (settings.has("scanEngineMode")) {
                        themePreferences.setScanEngineMode(ScanEngineMode.fromStorageKey(settings.optString("scanEngineMode")))
                    }
                    true
                } catch (_: Exception) {
                    false
                }
            }
            onResult(ok)
        }
    }

    fun checkForUpdates(onUpToDate: () -> Unit) {
        if (_isCheckingUpdate.value) return
        _isCheckingUpdate.value = true
        viewModelScope.launch {
            val release = UpdateChecker.checkLatestRelease()
            _isCheckingUpdate.value = false
            if (release != null) {
                _availableRelease.value = release
            } else {
                onUpToDate()
            }
        }
    }

    fun dismissUpdateDialog() {
        if (!_isDownloadingUpdate.value) {
            _availableRelease.value = null
            _updateProgress.value = 0f
        }
    }

    fun downloadAndInstallUpdate(context: Context, onFailed: () -> Unit) {
        val release = _availableRelease.value ?: return
        if (_isDownloadingUpdate.value) return
        _isDownloadingUpdate.value = true
        _updateProgress.value = 0f
        viewModelScope.launch {
            val apk = UpdateChecker.downloadApk(context, release) { progress ->
                _updateProgress.value = progress
            }
            _isDownloadingUpdate.value = false
            if (apk != null) {
                _availableRelease.value = null
                _updateProgress.value = 0f
                UpdateChecker.installApk(context, apk)
            } else {
                _updateProgress.value = 0f
                onFailed()
            }
        }
    }

    fun setActiveRound(roundValue: Int) {
        val gameId = uiState.value.gameId
        if (gameId <= 0L) return
        viewModelScope.launch {
            repository.setActiveRound(gameId, roundValue)
        }
    }

    fun updateScore(playerId: Long, roundValue: Int, score: Int?) {
        val gameId = uiState.value.gameId
        if (gameId <= 0L) return
        viewModelScope.launch {
            repository.setScore(gameId, playerId, roundValue, score)
        }
    }

    fun updatePlayer(playerId: Long, newName: String, newColorArgb: Long) {
        val entity = playersRaw[playerId] ?: return
        viewModelScope.launch {
            repository.updatePlayer(entity, newName, newColorArgb)
        }
    }

    fun addPlayer() {
        val gameId = uiState.value.gameId
        if (gameId <= 0L) return
        viewModelScope.launch {
            repository.addPlayer(gameId)
        }
    }

    fun removePlayer(playerId: Long) {
        val gameId = uiState.value.gameId
        if (gameId <= 0L) return
        viewModelScope.launch {
            repository.removePlayer(gameId, playerId)
        }
    }

    fun startNewGame(
        keepPlayers: Boolean,
        startMode: Int = uiState.value.startMode,
        firstTurnMode: Int = uiState.value.firstTurnMode,
        doubleBlankPoints: Int = uiState.value.doubleBlankPoints
    ) {
        viewModelScope.launch {
            _podiumDismissedForGameId.value = null
            repository.createNewGame(
                keepPlayers = keepPlayers,
                startMode = startMode,
                firstTurnMode = firstTurnMode,
                doubleBlankPoints = doubleBlankPoints,
                rulesConfirmed = true
            )
        }
    }

    fun updateGameRules(startMode: Int, firstTurnMode: Int, doubleBlankPoints: Int) {
        val gameId = uiState.value.gameId
        if (gameId <= 0L) return
        viewModelScope.launch {
            repository.updateGameRules(gameId, startMode, firstTurnMode, doubleBlankPoints)
        }
    }

    fun loadGameFromHistory(gameId: Long) {
        viewModelScope.launch {
            _podiumDismissedForGameId.value = null
            repository.loadGame(gameId)
        }
    }

    fun deleteGameFromHistory(gameId: Long) {
        viewModelScope.launch {
            repository.deleteGame(gameId)
        }
    }

    fun dismissPodium() {
        _podiumDismissedForGameId.value = uiState.value.gameId
    }

    fun openCameraScanner(player: PlayerUiModel, roundValue: Int) {
        _lastScanResult.value = null
        _lastCapturedBitmap.value = null
        _captureReadings.value = emptyList()
        _cameraTarget.value = CameraTarget(
            playerId = player.id,
            playerName = player.name,
            playerColorArgb = player.trainColorArgb,
            roundValue = roundValue
        )
    }

    fun closeCameraScanner() {
        _cameraTarget.value = null
        _isScanning.value = false
        _lastScanResult.value = null
        _lastCapturedBitmap.value = null
        _captureReadings.value = emptyList()
    }

    fun retryCameraCapture() {
        _lastScanResult.value = null
        _lastCapturedBitmap.value = null
        _isScanning.value = false
    }

    fun recordCaptureAndTakeNext(readingScore: Int) {
        _captureReadings.value = _captureReadings.value + readingScore.coerceIn(0, GameConstants.MAX_SCORE)
        _lastScanResult.value = null
        _lastCapturedBitmap.value = null
        _isScanning.value = false
    }

    fun processCapturedPhoto(bitmap: Bitmap) {
        _lastCapturedBitmap.value = bitmap
        runScanner(bitmap, uiState.value.scanEngineMode)
    }

    private fun runScanner(bitmap: Bitmap, mode: ScanEngineMode) {
        _isScanning.value = true
        viewModelScope.launch {
            val activeScanner: DominoTileScanner = when (mode) {
                ScanEngineMode.TILE_SEGMENTED -> tileSegmentedScanner
                ScanEngineMode.GLOBAL_CONTRAST -> globalContrastScanner
                ScanEngineMode.TFLITE_LOCAL -> tfLiteScanner
            }
            val result = activeScanner.scan(bitmap)
            _lastScanResult.value = result
            _isScanning.value = false
        }
    }

    fun confirmScannedScore(finalScore: Int) {
        val target = _cameraTarget.value ?: return
        updateScore(target.playerId, target.roundValue, finalScore)
        closeCameraScanner()
    }
}

class MainViewModelFactory(
    private val repository: GameRepository,
    private val themePreferences: ThemePreferences,
    private val tileSegmentedScanner: DominoTileScanner,
    private val globalContrastScanner: DominoTileScanner,
    private val tfLiteScanner: TfLiteDominoScanner
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(
                repository,
                themePreferences,
                tileSegmentedScanner,
                globalContrastScanner,
                tfLiteScanner
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
