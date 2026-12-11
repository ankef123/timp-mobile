package com.example.battleship.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.battleship.data.dao.GameResultDao
import com.example.battleship.data.dao.GameSettingsDao
import com.example.battleship.data.dao.SavedGameDao
import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.entity.GameSettingsEntity
import com.example.battleship.data.entity.SavedGameEntity

@Database(
    entities = [GameResultEntity::class, SavedGameEntity::class, GameSettingsEntity::class],
    version = 2,
    exportSchema = true
)
abstract class BattleshipDatabase : RoomDatabase() {
    abstract fun resultDao(): GameResultDao
    abstract fun savedGameDao(): SavedGameDao
    abstract fun settingsDao(): GameSettingsDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_games RENAME TO saved_games_v1")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS saved_games (" +
                        "slot INTEGER NOT NULL, gameId TEXT NOT NULL, phase TEXT NOT NULL, " +
                        "difficulty TEXT NOT NULL, snapshotJson TEXT NOT NULL, updatedAt INTEGER NOT NULL, " +
                        "formatVersion INTEGER NOT NULL, revision INTEGER NOT NULL, PRIMARY KEY(slot))"
                )
                db.execSQL(
                    "INSERT INTO saved_games (slot, gameId, phase, difficulty, snapshotJson, updatedAt, formatVersion, revision) " +
                        "SELECT 1, gameId, phase, difficulty, snapshotJson, updatedAt, 1, 0 " +
                        "FROM saved_games_v1 ORDER BY updatedAt DESC LIMIT 1"
                )
                db.execSQL("DROP TABLE saved_games_v1")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_saved_games_gameId ON saved_games(gameId)")
            }
        }

        @Volatile private var instance: BattleshipDatabase? = null
        fun get(context: Context): BattleshipDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, BattleshipDatabase::class.java, "battleship.db")
                    .addMigrations(MIGRATION_1_2)
                    .build().also { instance = it }
            }
    }
}
