package com.example.habittracker.data.scheduler

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class ReminderTimeCalculatorTest {

    private fun createDate(
        hour: Int,
        minute: Int
    ): Calendar {
        return Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.NOVEMBER, 24, hour, minute, 0)
        }
    }

    private fun getDayName(calendar: Calendar): String {
        return when (calendar.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Дүйсенбі"
            Calendar.TUESDAY -> "Сейсенбі"
            Calendar.WEDNESDAY -> "Сәрсенбі"
            Calendar.THURSDAY -> "Бейсенбі"
            Calendar.FRIDAY -> "Жұма"
            Calendar.SATURDAY -> "Сенбі"
            Calendar.SUNDAY -> "Жексенбі"
            else -> error("Белгісіз апта күні")
        }
    }

    @Test
    fun calculatesDelayForToday() {
        val now = createDate(8, 0)
        val today = getDayName(now)

        val result = ReminderTimeCalculator.calculateDelayMillis(
            targetDays = listOf(today),
            reminderTime = "09:00",
            nowMillis = now.timeInMillis
        )

        assertEquals(60 * 60 * 1000L, result)
    }

    @Test
    fun schedulesNextWeekWhenTimeHasPassed() {
        val now = createDate(10, 0)
        val today = getDayName(now)

        val expected = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 7)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val result = ReminderTimeCalculator.calculateDelayMillis(
            targetDays = listOf(today),
            reminderTime = "09:00",
            nowMillis = now.timeInMillis
        )

        assertEquals(
            expected.timeInMillis - now.timeInMillis,
            result
        )
    }

    @Test
    fun returnsNullForInvalidTime() {
        val now = createDate(8, 0)

        val result = ReminderTimeCalculator.calculateDelayMillis(
            targetDays = listOf("Сейсенбі"),
            reminderTime = "25:90",
            nowMillis = now.timeInMillis
        )

        assertNull(result)
    }

    @Test
    fun returnsNullWhenNoDaysSelected() {
        val now = createDate(8, 0)

        val result = ReminderTimeCalculator.calculateDelayMillis(
            targetDays = emptyList(),
            reminderTime = "09:00",
            nowMillis = now.timeInMillis
        )

        assertNull(result)
    }
}
