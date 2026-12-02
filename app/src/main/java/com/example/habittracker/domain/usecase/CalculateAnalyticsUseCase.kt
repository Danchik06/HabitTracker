package com.example.habittracker.domain.usecase

import com.example.habittracker.domain.model.AnalyticsSummary
import com.example.habittracker.domain.model.CalendarDayAnalytics
import com.example.habittracker.domain.model.DailyAnalytics
import com.example.habittracker.domain.model.Habit
import com.example.habittracker.domain.model.HabitLog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CalculateAnalyticsUseCase {

    private val dateFormat = SimpleDateFormat(
        "yyyy-MM-dd",
        Locale.US
    ).apply {
        isLenient = false
    }

    private val weekDayNames = mapOf(
        Calendar.MONDAY to ("Дүйсенбі" to "Дс"),
        Calendar.TUESDAY to ("Сейсенбі" to "Сс"),
        Calendar.WEDNESDAY to ("Сәрсенбі" to "Ср"),
        Calendar.THURSDAY to ("Бейсенбі" to "Бс"),
        Calendar.FRIDAY to ("Жұма" to "Жм"),
        Calendar.SATURDAY to ("Сенбі" to "Сб"),
        Calendar.SUNDAY to ("Жексенбі" to "Жс")
    )

    private val monthNames = listOf(
        "Қаңтар", "Ақпан", "Наурыз", "Сәуір",
        "Мамыр", "Маусым", "Шілде", "Тамыз",
        "Қыркүйек", "Қазан", "Қараша", "Желтоқсан"
    )

    operator fun invoke(
        habits: List<Habit>,
        logs: List<HabitLog>,
        today: String
    ): AnalyticsSummary {
        val todayCalendar = parseDate(today)
            ?: return AnalyticsSummary()

        val weeklyStats = if (habits.isEmpty()) {
            createEmptyWeek(todayCalendar)
        } else {
            calculateWeeklyStats(
                habits,
                completedLogs(logs),
                todayCalendar
            )
        }

        val monthlyStats = if (habits.isEmpty()) {
            createEmptyMonth(todayCalendar)
        } else {
            calculateMonthlyStats(
                habits,
                completedLogs(logs),
                todayCalendar
            )
        }

        val completedThisMonth = monthlyStats.sumOf { it.completed }
        val plannedThisMonth = monthlyStats.sumOf { it.planned }

        val monthlyCompletionRate = percentage(
            completedThisMonth,
            plannedThisMonth
        )

        val completedThisWeek = weeklyStats.sumOf { it.completed }
        val plannedThisWeek = weeklyStats.sumOf { it.planned }

        val completionRate = percentage(
            completedThisWeek,
            plannedThisWeek
        )

        val calendarDays = createCalendarDays(
            monthlyStats,
            todayCalendar
        )

        if (habits.isEmpty()) {
            return AnalyticsSummary(
                completedThisWeek = 0,
                plannedThisWeek = 0,
                weeklyStats = weeklyStats,
                completedThisMonth = 0,
                plannedThisMonth = 0,
                monthlyCompletionRate = 0,
                monthlyStats = monthlyStats,
                monthLabel = monthLabel(todayCalendar),
                calendarDays = calendarDays
            )
        }

        val completedLogs = completedLogs(logs)

        val habitStatistics = habits.map { habit ->
            calculateHabitStatistics(
                habit = habit,
                completedDates = completedLogs[habit.id].orEmpty(),
                today = todayCalendar
            )
        }

        val streaks = habits.map { habit ->
            calculateStreaks(
                habit = habit,
                completedDates = completedLogs[habit.id].orEmpty(),
                today = todayCalendar
            )
        }

        return AnalyticsSummary(
            currentStreak = streaks.maxOfOrNull { it.first } ?: 0,
            bestStreak = streaks.maxOfOrNull { it.second } ?: 0,
            completionRate = completionRate,
            completedThisWeek = completedThisWeek,
            plannedThisWeek = plannedThisWeek,
            weeklyStats = weeklyStats,
            completedThisMonth = completedThisMonth,
            plannedThisMonth = plannedThisMonth,
            monthlyCompletionRate = monthlyCompletionRate,
            monthlyStats = monthlyStats,
            monthLabel = monthLabel(todayCalendar),
            calendarDays = calendarDays,
            habitStats = habitStatistics
        )
    }

    private fun completedLogs(
        logs: List<HabitLog>
    ): Map<Long, Set<String>> {
        return logs
            .filter { it.isCompleted }
            .groupBy { it.habitId }
            .mapValues { (_, habitLogs) ->
                habitLogs.map { it.date }.toSet()
            }
    }

    private fun percentage(
        completed: Int,
        planned: Int
    ): Int {
        return if (planned == 0) {
            0
        } else {
            completed * 100 / planned
        }
    }

    private fun monthLabel(today: Calendar): String {
        val month = today.get(Calendar.MONTH)
        val year = today.get(Calendar.YEAR)

        return "${monthNames[month]} $year"
    }

    private fun createCalendarDays(
        monthlyStats: List<DailyAnalytics>,
        today: Calendar
    ): List<CalendarDayAnalytics?> {
        val firstDay = today.clone() as Calendar
        firstDay.set(Calendar.DAY_OF_MONTH, 1)

        // Дүйсенбі — аптаның бірінші күні.
        val leadingDays = (
                firstDay.get(Calendar.DAY_OF_WEEK) -
                        Calendar.MONDAY + 7
                ) % 7

        val days = monthlyStats.mapIndexed { index, stat ->
            CalendarDayAnalytics(
                dayNumber = index + 1,
                completed = stat.completed,
                planned = stat.planned
            )
        }

        val result = MutableList<CalendarDayAnalytics?>(
            leadingDays
        ) { null }

        result.addAll(days)

        while (result.size % 7 != 0) {
            result.add(null)
        }

        return result
    }

    private fun calculateHabitStatistics(
        habit: Habit,
        completedDates: Set<String>,
        today: Calendar
    ): com.example.habittracker.domain.model.HabitAnalytics {
        val createdAt = Calendar.getInstance().apply {
            timeInMillis = habit.createdAt
            normalize()
        }

        if (createdAt.after(today)) {
            return com.example.habittracker.domain.model.HabitAnalytics(
                habitId = habit.id,
                habitTitle = habit.title,
                completedCount = 0,
                plannedCount = 0,
                completionRate = 0,
                currentStreak = 0,
                bestStreak = 0
            )
        }

        var plannedCount = 0
        var completedCount = 0

        val cursor = createdAt.clone() as Calendar

        while (!cursor.after(today)) {
            if (isScheduled(habit, cursor, createdAt)) {
                plannedCount++

                if (dateKey(cursor) in completedDates) {
                    completedCount++
                }
            }

            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }

        val (currentStreak, bestStreak) = calculateStreaks(
            habit = habit,
            completedDates = completedDates,
            today = today
        )

        return com.example.habittracker.domain.model.HabitAnalytics(
            habitId = habit.id,
            habitTitle = habit.title,
            completedCount = completedCount,
            plannedCount = plannedCount,
            completionRate = percentage(
                completedCount,
                plannedCount
            ),
            currentStreak = currentStreak,
            bestStreak = bestStreak
        )
    }

    private fun calculateStreaks(
        habit: Habit,
        completedDates: Set<String>,
        today: Calendar
    ): Pair<Int, Int> {
        val createdAt = Calendar.getInstance().apply {
            timeInMillis = habit.createdAt
            normalize()
        }

        if (createdAt.after(today)) {
            return 0 to 0
        }

        var bestStreak = 0
        var currentRun = 0

        val historyDay = createdAt.clone() as Calendar

        while (!historyDay.after(today)) {
            if (isScheduled(habit, historyDay, createdAt)) {
                if (dateKey(historyDay) in completedDates) {
                    currentRun++
                    bestStreak = maxOf(bestStreak, currentRun)
                } else {
                    currentRun = 0
                }
            }

            historyDay.add(Calendar.DAY_OF_MONTH, 1)
        }

        var currentStreak = 0
        val cursor = today.clone() as Calendar

        while (!cursor.before(createdAt)) {
            if (isScheduled(habit, cursor, createdAt)) {
                if (dateKey(cursor) in completedDates) {
                    currentStreak++
                } else {
                    break
                }
            }

            cursor.add(Calendar.DAY_OF_MONTH, -1)
        }

        return currentStreak to bestStreak
    }

    private fun calculateMonthlyStats(
        habits: List<Habit>,
        completedLogs: Map<Long, Set<String>>,
        today: Calendar
    ): List<DailyAnalytics> {
        val firstDay = today.clone() as Calendar
        firstDay.set(Calendar.DAY_OF_MONTH, 1)

        val daysInMonth = today.getActualMaximum(Calendar.DAY_OF_MONTH)

        return (1..daysInMonth).map { dayOfMonth ->
            val day = firstDay.clone() as Calendar
            day.set(Calendar.DAY_OF_MONTH, dayOfMonth)

            var planned = 0
            var completed = 0

            if (!day.after(today)) {
                habits.forEach { habit ->
                    val createdAt = Calendar.getInstance().apply {
                        timeInMillis = habit.createdAt
                        normalize()
                    }

                    if (isScheduled(habit, day, createdAt)) {
                        planned++

                        if (dateKey(day) in completedLogs[habit.id].orEmpty()) {
                            completed++
                        }
                    }
                }
            }

            DailyAnalytics(
                dayLabel = dayOfMonth.toString(),
                completed = completed,
                planned = planned
            )
        }
    }

    private fun createEmptyMonth(
        today: Calendar
    ): List<DailyAnalytics> {
        val daysInMonth = today.getActualMaximum(Calendar.DAY_OF_MONTH)

        return (1..daysInMonth).map { day ->
            DailyAnalytics(
                dayLabel = day.toString(),
                completed = 0,
                planned = 0
            )
        }
    }

    private fun calculateWeeklyStats(
        habits: List<Habit>,
        completedLogs: Map<Long, Set<String>>,
        today: Calendar
    ): List<DailyAnalytics> {
        val monday = today.clone() as Calendar

        while (monday.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            monday.add(Calendar.DAY_OF_MONTH, -1)
        }

        return (0..6).map { offset ->
            val day = monday.clone() as Calendar
            day.add(Calendar.DAY_OF_MONTH, offset)

            var planned = 0
            var completed = 0

            if (!day.after(today)) {
                habits.forEach { habit ->
                    val createdAt = Calendar.getInstance().apply {
                        timeInMillis = habit.createdAt
                        normalize()
                    }

                    if (isScheduled(habit, day, createdAt)) {
                        planned++

                        if (dateKey(day) in completedLogs[habit.id].orEmpty()) {
                            completed++
                        }
                    }
                }
            }

            DailyAnalytics(
                dayLabel = weekDayNames[
                    day.get(Calendar.DAY_OF_WEEK)
                ]?.second ?: "",
                completed = completed,
                planned = planned
            )
        }
    }

    private fun createEmptyWeek(
        today: Calendar
    ): List<DailyAnalytics> {
        val monday = today.clone() as Calendar

        while (monday.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            monday.add(Calendar.DAY_OF_MONTH, -1)
        }

        return (0..6).map { offset ->
            val day = monday.clone() as Calendar
            day.add(Calendar.DAY_OF_MONTH, offset)

            DailyAnalytics(
                dayLabel = weekDayNames[
                    day.get(Calendar.DAY_OF_WEEK)
                ]?.second ?: "",
                completed = 0,
                planned = 0
            )
        }
    }

    private fun isScheduled(
        habit: Habit,
        day: Calendar,
        createdAt: Calendar
    ): Boolean {
        if (day.before(createdAt)) return false

        val dayName = weekDayNames[
            day.get(Calendar.DAY_OF_WEEK)
        ]?.first ?: return false

        return dayName in habit.targetDays
    }

    private fun parseDate(value: String): Calendar? {
        return try {
            val date = dateFormat.parse(value) ?: return null

            Calendar.getInstance().apply {
                time = date
                normalize()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun dateKey(calendar: Calendar): String {
        return dateFormat.format(calendar.time)
    }

    private fun Calendar.normalize() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}