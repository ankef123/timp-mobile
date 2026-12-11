package com.example.battleship.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.battleship.data.database.BattleshipDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        BattleshipDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrationPreservesHistoryAndMarksRecordsAtTheirCompletionOrder() {
        val databaseName = "battleship-migration-test"
        val oldDatabase = helper.createDatabase(databaseName, 2)
        oldDatabase.execSQL(
            "INSERT INTO game_results VALUES ('first', 100, 'NORMAL', 1, 200, 10, 10, 0, 10, 1000)"
        )
        oldDatabase.execSQL(
            "INSERT INTO game_results VALUES ('second', 200, 'NORMAL', 1, 300, 10, 10, 0, 10, 1000)"
        )
        oldDatabase.close()

        val migrated = helper.runMigrationsAndValidate(
            databaseName,
            3,
            true,
            BattleshipDatabase.MIGRATION_2_3
        )
        migrated.query("SELECT gameId, score, isNewRecord FROM game_results ORDER BY finishedAt").use { cursor ->
            assertEquals(2, cursor.count)
            cursor.moveToFirst()
            assertEquals("first", cursor.getString(0))
            assertEquals(1, cursor.getInt(2))
            cursor.moveToNext()
            assertEquals("second", cursor.getString(0))
            assertEquals(1, cursor.getInt(2))
        }
        migrated.close()
    }
}
