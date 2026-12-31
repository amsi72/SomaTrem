package com.somatrem.app.data.repository

import com.somatrem.app.data.local.GameEntity
import com.somatrem.app.data.local.PlayerEntity
import com.somatrem.app.data.local.ScoreEntity
import com.somatrem.app.data.local.SomaTremDao
import com.somatrem.app.data.model.GameConstants
import com.somatrem.app.data.model.GameHistoryItem
import com.somatrem.app.data.model.ScoreCalculator
import com.somatrem.app.data.model.TrainColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(private val dao: SomaTremDao) {

    val currentGame: Flow<GameEntity?> = dao.observeCurrentGame()

    fun observePlayers(gameId: Long): Flow<List<PlayerEntity>> =
        dao.observePlayersForGame(gameId)

    fun observeScores(gameId: Long): Flow<List<ScoreEntity>> =
        dao.observeScoresForGame(gameId)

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
        val existing = dao.getCurrentGame()
        if (existing != null) return existing
        return createNewGame(keepPlayers = false)
    }

    suspend fun createNewGame(keepPlayers: Boolean): GameEntity {
        val previousPlayers = if (keepPlayers) {
            dao.getCurrentGame()?.let { dao.getPlayersForGame(it.id) }.orEmpty()
        } else {
            emptyList()
        }

        val now = System.currentTimeMillis()
        dao.clearCurrentGameFlag()
        val gameId = dao.insertGame(
            GameEntity(
                createdAt = now,
                updatedAt = now,
                isFinished = false,
                isCurrent = true,
                activeRound = 12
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
            activeRound = 12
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
        val trimmed = newName.trim().ifEmpty { "Jogador ${player.position + 1}" }
        dao.updatePlayer(player.copy(name = trimmed, trainColorArgb = newColorArgb))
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
        val players = dao.getPlayersForGame(gameId)
        val allScores = dao.getScoresForGame(gameId)
        val zeroRoundCount = allScores.count { it.roundValue == 0 }
        val isFinished = players.isNotEmpty() && zeroRoundCount >= players.size
        val game = dao.getGameById(gameId)
        dao.updateGameMeta(
            gameId = gameId,
            timestamp = System.currentTimeMillis(),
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
