package com.somatrem.app.viewmodel

import android.graphics.Bitmap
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
    private val scanner: DominoTileScanner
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
        themePreferences.language
    ) { (game, playerEntities, scoreEntities), themeMode, language ->
        if (game == null) {
            MainUiState(isLoading = true, themeMode = themeMode, language = language)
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
                    name = entity.name,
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
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            themePreferences.setThemeMode(mode)
        }
    }

    fun toggleDarkMode() {
        val next = if (uiState.value.themeMode == AppThemeMode.CLASSIC_LIGHT) {
            AppThemeMode.DARK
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
        _isScanning.value = true
        viewModelScope.launch {
            val result = scanner.scan(bitmap)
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
    private val scanner: DominoTileScanner
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(repository, themePreferences, scanner) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
