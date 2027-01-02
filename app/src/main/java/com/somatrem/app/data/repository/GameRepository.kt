package com.somatrem.app.data.repository

import com.somatrem.app.data.local.ChampionEntity
import com.somatrem.app.data.local.GameEntity
import com.somatrem.app.data.local.PlayerEntity
import com.somatrem.app.data.local.SavedPlayerEntity
import com.somatrem.app.data.local.ScoreEntity
import com.somatrem.app.data.local.SomaTremDao
import com.somatrem.app.data.model.ChampionItem
import com.somatrem.app.data.model.GameConstants
import com.somatrem.app.data.model.GameHistoryItem
import com.somatrem.app.data.model.SavedPlayerItem
import com.somatrem.app.data.model.ScoreCalculator
import com.somatrem.app.data.model.TrainColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class GameRepository(private val dao: SomaTremDao) {

    val currentGame: Flow<GameEntity?> = dao.observeCurrentGame()

    fun observePlayers(gameId: Long): Flow<List<PlayerEntity>> =
        dao.observePlayersForGame(gameId)

    fun observeScores(gameId: Long): Flow<List<ScoreEntity>> =
        dao.observeScoresForGame(gameId)

    val savedPlayers: Flow<List<SavedPlayerItem>> = dao.observeSavedPlayers().map { list ->
        list.map { SavedPlayerItem(name = it.name, lastColorArgb = it.lastColorArgb) }
    }

    val champions: Flow<List<ChampionItem>> = dao.observeChampions().map { list ->
        list.map {
            ChampionItem(
                id = it.id,
                gameId = it.gameId,
                playerName = it.playerName,
                trainColorArgb = it.trainColorArgb,
                score = it.score,
                wonAt = it.wonAt
            )
        }
    }

    val gameHistory: Flow<List<GameHistoryItem>> = dao.observeAllGames().map { games ->
        games.map { game ->
            val players = dao.getPlayersForGame(game.id)
            val scores = dao.getScoresForGame(game.id)
            val scoresByPlayer = scores.groupBy { it.playerId }
                .mapValues { (_, list) -> list.associate { it.roundValue to it.score } }
            val hasAnyScore = scores.isNotEmpty()
            val winner = if (hasAnyScore && players.isNotEmpty()) {
                players.minByOrNull { player ->
                    ScoreCalculator.gameTotal(scoresByPlayer[player.id].orEmpty())
                }
            } else {
                players.firstOrNull()
            }
            val winnerScore = if (winner != null && hasAnyScore) {
                ScoreCalculator.gameTotal(scoresByPlayer[winner.id].orEmpty())
            } else {
                0
            }
            GameHistoryItem(
                gameId = game.id,
                createdAt = game.createdAt,
                updatedAt = game.updatedAt,
                isFinished = game.isFinished,
                isCurrent = game.isCurrent,
                playerCount = players.size,
                winnerName = winner?.name ?: "—",
                winnerColorArgb = winner?.trainColorArgb ?: TrainColors.palette.first().argb,
                winnerScore = winnerScore,
                hasAnyScore = hasAnyScore
            )
        }
    }

    suspend fun ensureCurrentGame(): GameEntity {
        backfillSavedDataIfNeeded()
        val existing = dao.getCurrentGame()
        if (existing != null) return existing
        return createNewGame(keepPlayers = false)
    }

    private suspend fun backfillSavedDataIfNeeded() {
        val now = System.currentTimeMillis()
        if (dao.getAllSavedPlayers().isEmpty()) {
            val customPlayers = dao.getAllPlayers()
                .filter { it.name.isNotBlank() && !ScoreCalculator.isDefaultPlayerName(it.name) }
                .distinctBy { it.name.trim().lowercase() }
                .map {
                    SavedPlayerEntity(
                        name = ScoreCalculator.capitalizeFirst(it.name.trim()),
                        lastColorArgb = it.trainColorArgb,
                        updatedAt = now
                    )
                }
            if (customPlayers.isNotEmpty()) {
                dao.upsertSavedPlayers(customPlayers)
            }
        }
        if (dao.getAllChampions().isEmpty()) {
            val finishedGames = dao.getAllGamesList().filter { it.isFinished }
            val historicalChampions = finishedGames.mapNotNull { game ->
                val players = dao.getPlayersForGame(game.id)
                if (players.isEmpty()) return@mapNotNull null
                val scores = dao.getScoresForGame(game.id)
                val scoresByPlayer = scores.groupBy { it.playerId }
                    .mapValues { (_, list) -> list.associate { it.roundValue to it.score } }
                val winner = players.minWithOrNull(
                    compareBy<PlayerEntity> { ScoreCalculator.gameTotal(scoresByPlayer[it.id].orEmpty()) }
                        .thenBy { it.position }
                ) ?: return@mapNotNull null
                ChampionEntity(
                    gameId = game.id,
                    playerName = winner.name,
                    trainColorArgb = winner.trainColorArgb,
                    score = ScoreCalculator.gameTotal(scoresByPlayer[winner.id].orEmpty()),
                    wonAt = game.updatedAt
                )
            }
            if (historicalChampions.isNotEmpty()) {
                dao.upsertChampions(historicalChampions)
            }
        }
    }

    suspend fun createNewGame(
        keepPlayers: Boolean,
        startMode: Int = 0,
        firstTurnMode: Int = 0,
        doubleBlankPoints: Int = 50,
        rulesConfirmed: Boolean = false
    ): GameEntity {
        val previousPlayers = if (keepPlayers) {
            dao.getCurrentGame()?.let { dao.getPlayersForGame(it.id) }.orEmpty()
        } else {
            emptyList()
        }

        val normalizedStartMode = if (startMode == 1) 1 else 0
        val normalizedFirstTurnMode = if (firstTurnMode == 1) 1 else 0
        val normalizedBlankPts = if (doubleBlankPoints == 0) 0 else 50
        val now = System.currentTimeMillis()
        dao.clearCurrentGameFlag()
        val gameId = dao.insertGame(
            GameEntity(
                createdAt = now,
                updatedAt = now,
                isFinished = false,
                isCurrent = true,
                activeRound = 12,
                startMode = normalizedStartMode,
                firstTurnMode = normalizedFirstTurnMode,
                doubleBlankPoints = normalizedBlankPts,
                rulesConfirmed = rulesConfirmed
            )
        )

        val newPlayers = if (previousPlayers.size >= GameConstants.MIN_PLAYERS) {
            previousPlayers.mapIndexed { index, old ->
                PlayerEntity(
                    gameId = gameId,
                    name = old.name,
                    trainColorArgb = old.trainColorArgb,
                    position = index
                )
            }
        } else {
            (0 until GameConstants.DEFAULT_PLAYERS).map { index ->
                PlayerEntity(
                    gameId = gameId,
                    name = "Jogador ${index + 1}",
                    trainColorArgb = TrainColors.defaultForPosition(index),
                    position = index
                )
            }
        }
        dao.insertPlayers(newPlayers)

        return GameEntity(
            id = gameId,
            createdAt = now,
            updatedAt = now,
            isFinished = false,
            isCurrent = true,
            activeRound = 12,
            startMode = normalizedStartMode,
            firstTurnMode = normalizedFirstTurnMode,
            doubleBlankPoints = normalizedBlankPts,
            rulesConfirmed = rulesConfirmed
        )
    }

    suspend fun addPlayer(gameId: Long) {
        val players = dao.getPlayersForGame(gameId)
        if (players.size >= GameConstants.MAX_PLAYERS) return
        val nextPos = (players.maxOfOrNull { it.position } ?: -1) + 1
        dao.insertPlayer(
            PlayerEntity(
                gameId = gameId,
                name = "Jogador ${players.size + 1}",
                trainColorArgb = TrainColors.defaultForPosition(players.size),
                position = nextPos
            )
        )
        touchGame(gameId)
    }

    suspend fun removePlayer(gameId: Long, playerId: Long) {
        val players = dao.getPlayersForGame(gameId)
        if (players.size <= GameConstants.MIN_PLAYERS) return
        dao.deletePlayer(playerId)
        touchGame(gameId)
    }

    suspend fun updatePlayer(player: PlayerEntity, newName: String, newColorArgb: Long) {
        val normalized = ScoreCalculator.capitalizeFirst(newName.trim())
        val finalName = normalized.ifEmpty { "Jogador ${player.position + 1}" }
        dao.updatePlayer(player.copy(name = finalName, trainColorArgb = newColorArgb))
        if (!ScoreCalculator.isDefaultPlayerName(finalName)) {
            dao.upsertSavedPlayer(
                SavedPlayerEntity(
                    name = finalName,
                    lastColorArgb = newColorArgb,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        touchGame(player.gameId)
    }

    suspend fun setScore(gameId: Long, playerId: Long, roundValue: Int, score: Int?) {
        if (score == null) {
            dao.deleteScore(gameId, playerId, roundValue)
        } else {
            val coerced = score.coerceIn(GameConstants.MIN_SCORE, GameConstants.MAX_SCORE)
            dao.upsertScore(
                ScoreEntity(
                    gameId = gameId,
                    playerId = playerId,
                    roundValue = roundValue,
                    score = coerced
                )
            )
        }
        val now = System.currentTimeMillis()
        val players = dao.getPlayersForGame(gameId)
        val allScores = dao.getScoresForGame(gameId)
        val scoresByPlayer = allScores.groupBy { it.playerId }
            .mapValues { (_, list) -> list.associate { it.roundValue to it.score } }

        val roundScoresCount = allScores.count { it.roundValue == roundValue }
        val isRoundComplete = players.isNotEmpty() && roundScoresCount >= players.size
        val zeroRoundCount = allScores.count { it.roundValue == 0 }
        val isFinished = players.isNotEmpty() && zeroRoundCount >= players.size

        // Ao concluir os lançamentos da rodada (ou da partida), ordena automaticamente do menor ao maior total
        val orderedPlayers = if (isRoundComplete || isFinished) {
            val sorted = players.sortedWith(
                compareBy<PlayerEntity> { ScoreCalculator.gameTotal(scoresByPlayer[it.id].orEmpty()) }
                    .thenBy { it.position }
                    .thenBy { it.id }
            )
            val updatedPositions = sorted.mapIndexed { idx, p ->
                if (p.position == idx) p else p.copy(position = idx)
            }
            if (updatedPositions != players) {
                dao.updatePlayers(updatedPositions)
            }
            updatedPositions
        } else {
            players
        }

        if (isFinished && orderedPlayers.isNotEmpty()) {
            val champion = orderedPlayers.first()
            val championScore = ScoreCalculator.gameTotal(scoresByPlayer[champion.id].orEmpty())
            dao.upsertChampion(
                ChampionEntity(
                    gameId = gameId,
                    playerName = champion.name,
                    trainColorArgb = champion.trainColorArgb,
                    score = championScore,
                    wonAt = now
                )
            )
        } else {
            dao.deleteChampionByGameId(gameId)
        }

        val game = dao.getGameById(gameId)
        dao.updateGameMeta(
            gameId = gameId,
            timestamp = now,
            activeRound = game?.activeRound ?: roundValue,
            isFinished = isFinished
        )
    }

    suspend fun setActiveRound(gameId: Long, roundValue: Int) {
        val game = dao.getGameById(gameId) ?: return
        dao.updateGameMeta(
            gameId = gameId,
            timestamp = System.currentTimeMillis(),
            activeRound = roundValue,
            isFinished = game.isFinished
        )
    }

    suspend fun updateGameRules(gameId: Long, startMode: Int, firstTurnMode: Int, doubleBlankPoints: Int) {
        val normalizedStartMode = if (startMode == 1) 1 else 0
        val normalizedFirstTurnMode = if (firstTurnMode == 1) 1 else 0
        val normalizedBlankPts = if (doubleBlankPoints == 0) 0 else 50
        dao.updateGameRules(
            gameId = gameId,
            timestamp = System.currentTimeMillis(),
            startMode = normalizedStartMode,
            firstTurnMode = normalizedFirstTurnMode,
            doubleBlankPoints = normalizedBlankPts
        )
    }

    suspend fun loadGame(gameId: Long) {
        dao.setCurrentGame(gameId)
    }

    suspend fun deleteGame(gameId: Long) {
        val current = dao.getCurrentGame()
        dao.deleteGame(gameId)
        if (current?.id == gameId) {
            createNewGame(keepPlayers = false)
        }
    }

    suspend fun exportBackupJson(settingsJson: JSONObject): String {
        val root = JSONObject()
        root.put("format", "somatrem_backup_v1")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("settings", settingsJson)

        val playersArr = JSONArray()
        dao.getAllSavedPlayers().forEach { sp ->
            playersArr.put(
                JSONObject().apply {
                    put("name", sp.name)
                    put("lastColorArgb", sp.lastColorArgb)
                    put("updatedAt", sp.updatedAt)
                }
            )
        }
        root.put("savedPlayers", playersArr)

        val championsArr = JSONArray()
        dao.getAllChampions().forEach { ch ->
            championsArr.put(
                JSONObject().apply {
                    put("gameId", ch.gameId)
                    put("playerName", ch.playerName)
                    put("trainColorArgb", ch.trainColorArgb)
                    put("score", ch.score)
                    put("wonAt", ch.wonAt)
                }
            )
        }
        root.put("champions", championsArr)
        return root.toString(2)
    }

    suspend fun importBackupJson(rawJson: String): JSONObject {
        val root = JSONObject(rawJson)
        val playersArr = root.optJSONArray("savedPlayers")
        if (playersArr != null) {
            val list = ArrayList<SavedPlayerEntity>(playersArr.length())
            for (i in 0 until playersArr.length()) {
                val obj = playersArr.optJSONObject(i) ?: continue
                val name = ScoreCalculator.capitalizeFirst(obj.optString("name").trim())
                if (name.isNotEmpty() && !ScoreCalculator.isDefaultPlayerName(name)) {
                    list.add(
                        SavedPlayerEntity(
                            name = name,
                            lastColorArgb = obj.optLong("lastColorArgb", TrainColors.defaultForPosition(0)),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            if (list.isNotEmpty()) {
                dao.upsertSavedPlayers(list)
            }
        }

        val championsArr = root.optJSONArray("champions")
        if (championsArr != null) {
            val existingWonAt = dao.getAllChampions().map { "${it.playerName}|${it.score}|${it.wonAt}" }.toSet()
            val list = ArrayList<ChampionEntity>()
            for (i in 0 until championsArr.length()) {
                val obj = championsArr.optJSONObject(i) ?: continue
                val playerName = obj.optString("playerName").trim()
                if (playerName.isEmpty()) continue
                val score = obj.optInt("score", 0)
                val wonAt = obj.optLong("wonAt", System.currentTimeMillis())
                val signature = "$playerName|$score|$wonAt"
                if (signature in existingWonAt) continue
                // Usa gameId negativo sintético baseado em wonAt caso colida com IDs locais distintos
                val rawGameId = obj.optLong("gameId", 0L)
                val safeGameId = if (rawGameId > 0L) -(wonAt xor rawGameId) else -wonAt - i
                list.add(
                    ChampionEntity(
                        gameId = safeGameId,
                        playerName = playerName,
                        trainColorArgb = obj.optLong("trainColorArgb", TrainColors.defaultForPosition(0)),
                        score = score,
                        wonAt = wonAt
                    )
                )
            }
            if (list.isNotEmpty()) {
                dao.upsertChampions(list)
            }
        }

        return root.optJSONObject("settings") ?: JSONObject()
    }

    private suspend fun touchGame(gameId: Long) {
        val game = dao.getGameById(gameId) ?: return
        dao.updateGameMeta(
            gameId = gameId,
            timestamp = System.currentTimeMillis(),
            activeRound = game.activeRound,
            isFinished = game.isFinished
        )
    }
}
