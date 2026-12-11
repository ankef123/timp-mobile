package com.example.battleship.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.battleship.data.dao.GameResultDao
import com.example.battleship.data.dao.GameSettingsDao
import com.example.battleship.data.dao.SavedGameDao
import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.entity.GameSettingsEntity
import com.example.battleship.data.entity.SavedGameEntity

@Database(
    entities = [GameResultEntity::class, SavedGameEntity::class, GameSettingsEntity::class],
    version = 1,
    exportSchema = true
)
abstract class BattleshipDatabase : RoomDatabase() {
    abstract fun resultDao(): GameResultDao
    abstract fun savedGameDao(): SavedGameDao
    abstract fun settingsDao(): GameSettingsDao

    companion object {
        @Volatile private var instance: BattleshipDatabase? = null
        fun get(context: Context): BattleshipDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, BattleshipDatabase::class.java, "battleship.db")
                    .build().also { instance = it }
            }
    }
}
