package com.example.habittracker.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {

    private lateinit var context: Context
    private var database: AppDatabase? = null

    private val databaseName = "migration_test_database"

    @Before
    fun setup() {
        context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        context.deleteDatabase(databaseName)
    }

    @After
    fun teardown() {
        database?.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun migrationFrom1To3_preservesDataAndAddsReminderFields() =
        runBlocking {
            createVersion1Database()

            database = openDatabase(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3
            )

            val habits = database!!
                .habitDao()
                .getAllHabits()
                .first()

            assertEquals(1, habits.size)

            val habit = habits.single()

            assertEquals(1L, habit.id)
            assertEquals("Reading", habit.title)
            assertEquals("Read 20 pages", habit.description)
            assertEquals(
                listOf("MONDAY", "TUESDAY"),
                habit.targetDays
            )

            // Жаңа reminder өрістері әдепкі мәндерді алуы керек.
            assertFalse(habit.reminderEnabled)
            assertEquals("09:00", habit.reminderTime)

            assertEquals(
                3,
                database!!.openHelper.readableDatabase.version
            )

            // 1 -> 2 миграциясы habit_logs кестесін жасауы керек.
            val cursor = database!!.openHelper.readableDatabase.query(
                """
                SELECT name
                FROM sqlite_master
                WHERE type = 'table'
                AND name = 'habit_logs'
                """.trimIndent()
            )

            val tableExists = cursor.moveToFirst()
            cursor.close()

            assertTrue(
                "habit_logs кестесі жасалмаған",
                tableExists
            )

            // Миграциядан кейін жаңа log жазуға болатынын тексереміз.
            val insertedId = database!!
                .habitLogDao()
                .insertLog(
                    HabitLogEntity(
                        habitId = habit.id,
                        date = "2026-12-01",
                        completedCount = 1,
                        isCompleted = true
                    )
                )

            assertTrue(insertedId > 0L)

            val logs = database!!
                .habitLogDao()
                .getLogsForHabit(habit.id)
                .first()

            assertEquals(1, logs.size)
            assertEquals("2026-12-01", logs.single().date)
            assertTrue(logs.single().isCompleted)
        }

    @Test
    fun migrationFrom2To3_preservesHabitsAndLogs() =
        runBlocking {
            createVersion2Database()

            database = openDatabase(
                AppDatabase.MIGRATION_2_3
            )

            val habits = database!!
                .habitDao()
                .getAllHabits()
                .first()

            assertEquals(1, habits.size)

            val habit = habits.single()

            assertEquals(1L, habit.id)
            assertEquals("Reading", habit.title)
            assertFalse(habit.reminderEnabled)
            assertEquals("09:00", habit.reminderTime)

            val logs = database!!
                .habitLogDao()
                .getLogsForHabit(habit.id)
                .first()

            assertEquals(1, logs.size)
            assertEquals("2026-11-04", logs.single().date)
            assertEquals(1, logs.single().completedCount)
            assertTrue(logs.single().isCompleted)

            assertEquals(
                3,
                database!!.openHelper.readableDatabase.version
            )
        }

    private fun openDatabase(
        vararg migrations: Migration
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            databaseName
        )
            .addMigrations(*migrations)
            .build()
    }

    /**
     * Жобаның 1-нұсқасындағы бастапқы habits кестесін жасайды.
     */
    private fun createVersion1Database() {
        val oldDatabase = context.openOrCreateDatabase(
            databaseName,
            Context.MODE_PRIVATE,
            null
        )

        oldDatabase.execSQL(
            """
            CREATE TABLE IF NOT EXISTS habits (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                target_days TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                is_completed INTEGER NOT NULL
            )
            """.trimIndent()
        )

        oldDatabase.execSQL(
            """
            INSERT INTO habits (
                id,
                title,
                description,
                target_days,
                created_at,
                is_completed
            )
            VALUES (
                1,
                'Reading',
                'Read 20 pages',
                'MONDAY,TUESDAY',
                1730000000000,
                0
            )
            """.trimIndent()
        )

        oldDatabase.version = 1
        oldDatabase.close()
    }

    /**
     * 1 -> 2 миграциясынан өткен базаның құрылымын жасайды.
     */
    private fun createVersion2Database() {
        createVersion1Database()

        val oldDatabase = context.openOrCreateDatabase(
            databaseName,
            Context.MODE_PRIVATE,
            null
        )

        oldDatabase.execSQL(
            """
            CREATE TABLE IF NOT EXISTS habit_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                habit_id INTEGER NOT NULL,
                date TEXT NOT NULL,
                completed_count INTEGER NOT NULL,
                is_completed INTEGER NOT NULL,
                FOREIGN KEY(habit_id)
                    REFERENCES habits(id)
                    ON UPDATE NO ACTION
                    ON DELETE CASCADE
            )
            """.trimIndent()
        )

        oldDatabase.execSQL(
            """
            CREATE UNIQUE INDEX IF NOT EXISTS
            index_habit_logs_habit_id_date
            ON habit_logs (habit_id, date)
            """.trimIndent()
        )

        oldDatabase.execSQL(
            """
            INSERT INTO habit_logs (
                id,
                habit_id,
                date,
                completed_count,
                is_completed
            )
            VALUES (
                1,
                1,
                '2026-11-04',
                1,
                1
            )
            """.trimIndent()
        )

        oldDatabase.version = 2
        oldDatabase.close()
    }
}