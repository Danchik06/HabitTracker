package com.example.habittracker.data.scheduler

import java.util.Calendar

internal object ReminderTimeCalculator {

    private val weekDayNames = mapOf(
        Calendar.MONDAY to "Дүйсенбі",
        Calendar.TUESDAY to "Сейсенбі",
        Calendar.WEDNESDAY to "Сәрсенбі",
        Calendar.THURSDAY to "Бейсенбі",
        Calendar.FRIDAY to "Жұма",
        Calendar.SATURDAY to "Сенбі",
        Calendar.SUNDAY to "Жексенбі"
    )

    fun calculateDelayMillis(
        targetDays: List<String>,
        reminderTime: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (targetDays.isEmpty()) return null

        if (!reminderTime.matches(
                Regex("^(?:[01]\\d|2[0-3]):[0-5]\\d$")
            )
        ) {
            return null
        }

        val hour = reminderTime.substringBefore(":").toInt()
        val minute = reminderTime.substringAfter(":").toInt()

        val now = Calendar.getInstance().apply {
            timeInMillis = nowMillis
        }

        for (dayOffset in 0..7) {
            val candidate = (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val dayName = weekDayNames[
                candidate.get(Calendar.DAY_OF_WEEK)
            ]

            if (
                dayName in targetDays &&
                candidate.timeInMillis > nowMillis
            ) {
                return candidate.timeInMillis - nowMillis
            }
        }

        return null
    }
}
