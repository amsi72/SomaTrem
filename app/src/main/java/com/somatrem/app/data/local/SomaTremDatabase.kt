package com.somatrem.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        GameEntity::class,
        PlayerEntity::class,
        ScoreEntity::class,
        SavedPlayerEntity::class,
        ChampionEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SomaTremDatabase : RoomDatabase() {
    abstract fun dao(): SomaTremDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_players` (
                        `name` TEXT NOT NULL,
                        `last_color_argb` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`name`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `champions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `game_id` INTEGER NOT NULL,
                        `player_name` TEXT NOT NULL,
                        `train_color_argb` INTEGER NOT NULL,
                        `score` INTEGER NOT NULL,
                        `won_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_champions_game_id` ON `champions` (`game_id`)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `games` ADD COLUMN `start_mode` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `games` ADD COLUMN `double_blank_points` INTEGER NOT NULL DEFAULT 50")
                db.execSQL("ALTER TABLE `games` ADD COLUMN `rules_confirmed` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `games` ADD COLUMN `first_turn_mode` INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: SomaTremDatabase? = null

        fun getInstance(context: Context): SomaTremDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SomaTremDatabase::class.java,
                    "somatrem.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
