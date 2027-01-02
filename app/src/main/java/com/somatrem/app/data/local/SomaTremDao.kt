package com.somatrem.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SomaTremDao {
    @Insert
    suspend fun insertGame(game: GameEntity): Long

    @Update
    suspend fun updateGame(game: GameEntity)

    @Query("SELECT * FROM games WHERE is_current = 1 ORDER BY updated_at DESC LIMIT 1")
    fun observeCurrentGame(): Flow<GameEntity?>

    @Query("SELECT * FROM games WHERE is_current = 1 ORDER BY updated_at DESC LIMIT 1")
    suspend fun getCurrentGame(): GameEntity?

    @Query("SELECT * FROM games WHERE id = :gameId LIMIT 1")
    suspend fun getGameById(gameId: Long): GameEntity?

    @Query("SELECT * FROM games ORDER BY updated_at DESC")
    fun observeAllGames(): Flow<List<GameEntity>>

    @Query("UPDATE games SET is_current = 0 WHERE is_current = 1")
    suspend fun clearCurrentGameFlag()

    @Query("UPDATE games SET is_current = CASE WHEN id = :gameId THEN 1 ELSE 0 END")
    suspend fun setCurrentGame(gameId: Long)

    @Query("UPDATE games SET updated_at = :timestamp, active_round = :activeRound, is_finished = :isFinished WHERE id = :gameId")
    suspend fun updateGameMeta(gameId: Long, timestamp: Long, activeRound: Int, isFinished: Boolean)

    @Query("UPDATE games SET updated_at = :timestamp, start_mode = :startMode, first_turn_mode = :firstTurnMode, double_blank_points = :doubleBlankPoints, rules_confirmed = 1 WHERE id = :gameId")
    suspend fun updateGameRules(gameId: Long, timestamp: Long, startMode: Int, firstTurnMode: Int, doubleBlankPoints: Int)

    @Query("DELETE FROM games WHERE id = :gameId")
    suspend fun deleteGame(gameId: Long)

    @Insert
    suspend fun insertPlayer(player: PlayerEntity): Long

    @Insert
    suspend fun insertPlayers(players: List<PlayerEntity>): List<Long>

    @Update
    suspend fun updatePlayer(player: PlayerEntity)

    @Update
    suspend fun updatePlayers(players: List<PlayerEntity>)

    @Query("DELETE FROM players WHERE id = :playerId")
    suspend fun deletePlayer(playerId: Long)

    @Query("SELECT * FROM players WHERE game_id = :gameId ORDER BY position ASC, id ASC")
    fun observePlayersForGame(gameId: Long): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players WHERE game_id = :gameId ORDER BY position ASC, id ASC")
    suspend fun getPlayersForGame(gameId: Long): List<PlayerEntity>

    @Query("SELECT * FROM players")
    suspend fun getAllPlayers(): List<PlayerEntity>

    @Query("SELECT * FROM games ORDER BY updated_at DESC")
    suspend fun getAllGamesList(): List<GameEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScore(score: ScoreEntity)

    @Query("DELETE FROM scores WHERE game_id = :gameId AND player_id = :playerId AND round_value = :roundValue")
    suspend fun deleteScore(gameId: Long, playerId: Long, roundValue: Int)

    @Query("SELECT * FROM scores WHERE game_id = :gameId")
    fun observeScoresForGame(gameId: Long): Flow<List<ScoreEntity>>

    @Query("SELECT * FROM scores WHERE game_id = :gameId")
    suspend fun getScoresForGame(gameId: Long): List<ScoreEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedPlayer(savedPlayer: SavedPlayerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedPlayers(savedPlayers: List<SavedPlayerEntity>)

    @Query("SELECT * FROM saved_players ORDER BY name COLLATE NOCASE ASC")
    fun observeSavedPlayers(): Flow<List<SavedPlayerEntity>>

    @Query("SELECT * FROM saved_players ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllSavedPlayers(): List<SavedPlayerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChampion(champion: ChampionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChampions(champions: List<ChampionEntity>)

    @Query("DELETE FROM champions WHERE game_id = :gameId")
    suspend fun deleteChampionByGameId(gameId: Long)

    @Query("SELECT * FROM champions ORDER BY won_at DESC, id DESC")
    fun observeChampions(): Flow<List<ChampionEntity>>

    @Query("SELECT * FROM champions ORDER BY won_at DESC, id DESC")
    suspend fun getAllChampions(): List<ChampionEntity>
}
