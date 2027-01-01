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
import com.somatrem.app.data.model.GameConstants
import com.somatrem.app.data.model.GameHistoryItem
import com.somatrem.app.data.model.PlayerUiModel
import com.somatrem.app.data.model.ScoreCalculator
import com.somatrem.app.data.repository.GameRepository
import com.somatrem.app.data.repository.ThemePreferences
import com.somatrem.app.scanner.DominoScanResult
import com.somatrem.app.scanner.DominoTileScanner
import com.somatrem.app.scanner.GeminiVisionDominoScanner
import com.somatrem.app.scanner.ScanEngineMode
import com.somatrem.app.scanner.TfLiteDominoScanner
import com.somatrem.app.updater.ReleaseInfo
import com.somatrem.app.updater.UpdateChecker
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

data class MainUiState(
    val isLoading: Boolean = true,
    val gameId: Long = 0L,
    val activeRound: Int = 12,
    val isFinished: Boolean = false,
    val players: List<PlayerUiModel> = emptyList(),
    val themeMode: AppThemeMode = AppThemeMode.CLASSIC_LIGHT,
    val language: AppLanguage = AppLanguage.PT,
    val autoUpdateEnabled: Boolean = true,
    val scanEngineMode: ScanEngineMode = ScanEngineMode.TILE_SEGMENTED,
    val geminiApiKey: String = "",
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

    private val _doubleZeroWorth50 = MutableStateFlow(false)
    val doubleZeroWorth50: StateFlow<Boolean> = _doubleZeroWorth50.asStateFlow()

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
        combine(themePreferences.scanEngineMode, themePreferences.geminiApiKey) { mode, key -> mode to key }
    ) { (game, playerEntities, scoreEntities), themeMode, language, autoUpdateEnabled, scanPrefs ->
        val (scanMode, apiKey) = scanPrefs
        if (!themeMode.isLight) lastDarkTheme = themeMode
        if (game == null) {
            MainUiState(
                isLoading = true,
                themeMode = themeMode,
                language = language,
                autoUpdateEnabled = autoUpdateEnabled,
                scanEngineMode = scanMode,
                geminiApiKey = apiKey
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
                players = playerUiModels,
                themeMode = themeMode,
                language = language,
                autoUpdateEnabled = autoUpdateEnabled,
                scanEngineMode = scanMode,
                geminiApiKey = apiKey,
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

    fun setGeminiApiKey(key: String) {
        viewModelScope.launch {
            themePreferences.setGeminiApiKey(key)
            val existing = _lastCapturedBitmap.value
            if (existing != null && uiState.value.scanEngineMode == ScanEngineMode.GEMINI_AI) {
                runScanner(existing, ScanEngineMode.GEMINI_AI, keyOverride = key.trim())
            }
        }
    }

    fun setDoubleZeroWorth50(worth50: Boolean) {
        _doubleZeroWorth50.value = worth50
    }

    fun hasTfLiteModel(): Boolean = tfLiteScanner.hasImportedModel()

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

    fun startNewGame(keepPlayers: Boolean) {
        viewModelScope.launch {
            _podiumDismissedForGameId.value = null
            repository.createNewGame(keepPlayers = keepPlayers)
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
    }

    fun retryCameraCapture() {
        _lastScanResult.value = null
        _lastCapturedBitmap.value = null
        _isScanning.value = false
    }

    fun processCapturedPhoto(bitmap: Bitmap) {
        _lastCapturedBitmap.value = bitmap
        runScanner(bitmap, uiState.value.scanEngineMode)
    }

    private fun runScanner(
        bitmap: Bitmap,
        mode: ScanEngineMode,
        keyOverride: String? = null
    ) {
        _isScanning.value = true
        viewModelScope.launch {
            val activeScanner: DominoTileScanner = when (mode) {
                ScanEngineMode.GEMINI_AI -> GeminiVisionDominoScanner(
                    apiKeyProvider = { keyOverride ?: uiState.value.geminiApiKey },
                    doubleZeroWorth50 = _doubleZeroWorth50.value
                )
                ScanEngineMode.TILE_SEGMENTED -> tileSegmentedScanner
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
    private val tfLiteScanner: TfLiteDominoScanner
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(repository, themePreferences, tileSegmentedScanner, tfLiteScanner) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
