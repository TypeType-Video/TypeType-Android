package dev.typetype.android.data.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TypeTypeDatabaseHiddenHistoryMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        databaseClass = TypeTypeDatabase::class.java,
    )

    @After
    fun deleteDatabase() {
        ApplicationProvider.getApplicationContext<android.content.Context>().deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun migratesVersion25WithEveryVideoStillInContinueWatching() {
        helper.createDatabase(DATABASE_NAME, 25).apply {
            execSQL("PRAGMA foreign_keys = OFF")
            execSQL(
                "INSERT INTO history(serverId, accountId, id, url, title, thumbnailUrl, channelName, " +
                    "durationSeconds, progressSeconds, watchedAtMillis) " +
                    "VALUES('server', 'account', 'a', 'https://video.example/a', 'A', '', 'Channel', 100, 10, 1)",
            )
            execSQL("PRAGMA foreign_keys = ON")
            close()
        }

        val migrated = helper.runMigrationsAndValidate(DATABASE_NAME, 26, true, TypeTypeDatabaseMigrations.MIGRATION_25_26)

        migrated.query("SELECT title, hiddenFromContinue FROM history").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("A", cursor.getString(0))
            assertEquals(0, cursor.getInt(1))
        }
        migrated.close()
    }

    private companion object {
        const val DATABASE_NAME = "hidden-history-migration-test.db"
    }
}
