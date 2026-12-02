package com.example.habittracker.domain.usecase

import com.example.habittracker.domain.model.Habit
import com.example.habittracker.domain.model.HabitLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class CalculateAnalyticsUseCaseTest {

    private val useCase = CalculateAnalyticsUseCase()

    @Test
    fun `calculates weekly completion rate`() {
        val habit = createHabit(
            targetDays = listOf("Дүйсенбі", "Сейсенбі", "Сәрсенбі")
        )

        val logs = listOf(
            createLog(habit.id, "2026-11-16"),
            createLog(habit.id, "2026-11-17")
        )

        val result = useCase(
            habits = listOf(habit),
            logs = logs,
            today = "2026-11-18"
        )

        assertEquals(2, result.completedThisWeek)
        assertEquals(3, result.plannedThisWeek)
        assertEquals(66, result.completionRate)
    }

    @Test
    fun `current streak resets when a scheduled day is missed`() {
        val habit = createHabit(
            targetDays = listOf("Дүйсенбі", "Сейсенбі", "Сәрсенбі")
        )

        val logs = listOf(
            createLog(habit.id, "2026-11-16"),
            createLog(habit.id, "2026-11-17")
        )

        val result = useCase(
            habits = listOf(habit),
            logs = logs,
            today = "2026-11-18"
        )

        assertEquals(0, result.currentStreak)
        assertEquals(2, result.bestStreak)
    }

    @Test
    fun `streak ignores days that are not scheduled`() {
        val habit = createHabit(
            targetDays = listOf("Дүйсенбі", "Сәрсенбі", "Жұма")
        )

        val logs = listOf(
            createLog(habit.id, "2026-11-16"),
            createLog(habit.id, "2026-11-18"),
            createLog(habit.id, "2026-11-20")
        )

        val result = useCase(
            habits = listOf(habit),
            logs = logs,
            today = "2026-11-20"
        )

        assertEquals(3, result.currentStreak)
        assertEquals(3, result.bestStreak)
    }

    @Test
    fun `returns zero statistics when there are no habits`() {
        val result = useCase(
            habits = emptyList(),
            logs = emptyList(),
            today = "2026-11-18"
        )

        assertEquals(0, result.currentStreak)
        assertEquals(0, result.bestStreak)
        assertEquals(0, result.completionRate)
        assertEquals(0, result.completedThisWeek)
        assertEquals(0, result.plannedThisWeek)
        assertEquals(7, result.weeklyStats.size)
    }

    @Test
    fun `calculates monthly completion rate`() {
        val habit = createHabit(
            targetDays = listOf("Дүйсенбі", "Сейсенбі", "Сәрсенбі")
        )

        val logs = listOf(
            createLog(habit.id, "2026-11-16"),
            createLog(habit.id, "2026-11-17")
        )

        val result = useCase(
            habits = listOf(habit),
            logs = logs,
            today = "2026-11-18"
        )

        assertEquals(2, result.completedThisMonth)
        assertEquals(3, result.plannedThisMonth)
        assertEquals(66, result.monthlyCompletionRate)
        assertEquals(30, result.monthlyStats.size)
    }

    @Test
    fun `monthly statistics exclude future days`() {
        val habit = createHabit(
            targetDays = listOf(
                "Дүйсенбі",
                "Сейсенбі",
                "Сәрсенбі",
                "Бейсенбі",
                "Жұма"
            )
        )

        val result = useCase(
            habits = listOf(habit),
            logs = emptyList(),
            today = "2026-11-18"
        )

        assertEquals(3, result.plannedThisMonth)
        assertEquals(0, result.completedThisMonth)
        assertEquals(0, result.monthlyCompletionRate)

        val futureDays = result.monthlyStats.drop(18)

        assertEquals(true, futureDays.all { it.planned == 0 })
    }

    @Test
    fun `calendar starts with monday and contains complete weeks`() {
        val habit = createHabit(
            targetDays = listOf("Дүйсенбі")
        )

        val result = useCase(
            habits = listOf(habit),
            logs = emptyList(),
            today = "2026-11-18"
        )

        // 2026 жылғы қараша айы жексенбіде басталады.
        // Сондықтан алғашқы 6 ұяшық бос болуы керек.
        assertEquals("Қараша 2026", result.monthLabel)
        assertEquals(42, result.calendarDays.size)

        for (index in 0 until 6) {
            assertEquals(null, result.calendarDays[index])
        }

        assertEquals(1, result.calendarDays[6]?.dayNumber)
        assertEquals(30, result.calendarDays[35]?.dayNumber)
    }

    @Test
    fun `calendar contains daily completion data`() {
        val habit = createHabit(
            targetDays = listOf(
                "Дүйсенбі",
                "Сейсенбі",
                "Сәрсенбі"
            )
        )

        val logs = listOf(
            createLog(habit.id, "2026-11-16"),
            createLog(habit.id, "2026-11-17")
        )

        val result = useCase(
            habits = listOf(habit),
            logs = logs,
            today = "2026-11-18"
        )

        // Қараша 2026: алғашқы 6 ұяшық бос.
        // 16 қараша күнінің индексі: 6 + 15 = 21.
        val completedDay = result.calendarDays[21]

        assertNotNull(completedDay)
        assertEquals(16, completedDay?.dayNumber)
        assertEquals(1, completedDay?.completed)
        assertEquals(1, completedDay?.planned)

        val missedDay = result.calendarDays[23]

        assertEquals(18, missedDay?.dayNumber)
        assertEquals(0, missedDay?.completed)
        assertEquals(1, missedDay?.planned)
    }

    @Test
    fun `calculates statistics separately for each habit`() {
        val firstHabit = createHabit(
            targetDays = listOf(
                "Дүйсенбі",
                "Сәрсенбі",
                "Жұма"
            )
        )

        val secondHabit = createHabit(
            targetDays = listOf(
                "Сейсенбі",
                "Бейсенбі"
            )
        ).copy(
            id = 2L,
            title = "Second habit",
            createdAt = timestamp("2026-11-17")
        )

        val logs = listOf(
            createLog(firstHabit.id, "2026-11-16"),
            createLog(firstHabit.id, "2026-11-18"),
            createLog(secondHabit.id, "2026-11-17"),
            createLog(secondHabit.id, "2026-11-19")
        )

        val result = useCase(
            habits = listOf(firstHabit, secondHabit),
            logs = logs,
            today = "2026-11-20"
        )

        assertEquals(2, result.habitStats.size)

        val firstStats = result.habitStats[0]
        assertEquals(firstHabit.id, firstStats.habitId)
        assertEquals(2, firstStats.completedCount)
        assertEquals(3, firstStats.plannedCount)
        assertEquals(66, firstStats.completionRate)
        assertEquals(0, firstStats.currentStreak)
        assertEquals(2, firstStats.bestStreak)

        val secondStats = result.habitStats[1]
        assertEquals(secondHabit.id, secondStats.habitId)
        assertEquals(2, secondStats.completedCount)
        assertEquals(2, secondStats.plannedCount)
        assertEquals(100, secondStats.completionRate)
        assertEquals(2, secondStats.currentStreak)
        assertEquals(2, secondStats.bestStreak)
    }

    @Test
    fun `habit statistics exclude unscheduled days`() {
        val habit = createHabit(
            targetDays = listOf(
                "Дүйсенбі",
                "Сәрсенбі",
                "Жұма"
            )
        )

        val logs = listOf(
            createLog(habit.id, "2026-11-16"),
            createLog(habit.id, "2026-11-17"),
            createLog(habit.id, "2026-11-18")
        )

        val result = useCase(
            habits = listOf(habit),
            logs = logs,
            today = "2026-11-18"
        )

        val stats = result.habitStats.single()

        assertEquals(2, stats.plannedCount)
        assertEquals(2, stats.completedCount)
        assertEquals(100, stats.completionRate)
    }

    @Test
    fun `returns empty habit statistics when there are no habits`() {
        val result = useCase(
            habits = emptyList(),
            logs = emptyList(),
            today = "2026-11-18"
        )

        assertEquals(true, result.habitStats.isEmpty())
    }

    private fun createHabit(
        targetDays: List<String>
    ) = Habit(
        id = 1L,
        title = "Test habit",
        description = "",
        targetDays = targetDays,
        createdAt = timestamp("2026-11-16")
    )

    private fun createLog(
        habitId: Long,
        date: String
    ) = HabitLog(
        habitId = habitId,
        date = date,
        completedCount = 1,
        isCompleted = true
    )

    private fun timestamp(date: String): Long {
        return SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.US
        ).parse(date)!!.time
    }
}