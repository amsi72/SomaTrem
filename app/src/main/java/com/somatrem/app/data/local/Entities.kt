package com.somatrem.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "is_finished")
    val isFinished: Boolean = false,
    @ColumnInfo(name = "is_current")
    val isCurrent: Boolean = true,
    @ColumnInfo(name = "active_round")
    val activeRound: Int = 12,
    @ColumnInfo(name = "start_mode", defaultValue = "0")
    val startMode: Int = 0,
    @ColumnInfo(name = "first_turn_mode", defaultValue = "0")
    val firstTurnMode: Int = 0,
    @ColumnInfo(name = "double_blank_points", defaultValue = "50")
    val doubleBlankPoints: Int = 50,
    @ColumnInfo(name = "rules_confirmed", defaultValue = "0")
    val rulesConfirmed: Boolean = false
)

@Entity(
    tableName = "players",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("game_id")]
)
data class PlayerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "game_id")
    val gameId: Long,
    val name: String,
    @ColumnInfo(name = "train_color_argb")
    val trainColorArgb: Long,
    val position: Int
)

@Entity(
    tableName = "scores",
    primaryKeys = ["game_id", "player_id", "round_value"],
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("game_id"),
        Index("player_id")
    ]
)
data class ScoreEntity(
    @ColumnInfo(name = "game_id")
    val gameId: Long,
    @ColumnInfo(name = "player_id")
    val playerId: Long,
    @ColumnInfo(name = "round_value")
    val roundValue: Int,
    val score: Int
)

@Entity(tableName = "saved_players")
data class SavedPlayerEntity(
    @PrimaryKey
    val name: String,
    @ColumnInfo(name = "last_color_argb")
    val lastColorArgb: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)

@Entity(
    tableName = "champions",
    indices = [Index(value = ["game_id"], unique = true)]
)
data class ChampionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "game_id")
    val gameId: Long,
    @ColumnInfo(name = "player_name")
    val playerName: String,
    @ColumnInfo(name = "train_color_argb")
    val trainColorArgb: Long,
    val score: Int,
    @ColumnInfo(name = "won_at")
    val wonAt: Long
)
