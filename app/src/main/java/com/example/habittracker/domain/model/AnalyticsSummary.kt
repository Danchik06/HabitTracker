package com.example.habittracker.domain.model

data class DailyAnalytics(
    val dayLabel: String,
    val completed: Int,
    val planned: Int
)

data class CalendarDayAnalytics(
    val dayNumber: Int,
    val completed: Int,
    val planned: Int
)

data class AnalyticsSummary(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val completionRate: Int = 0,
    val completedThisWeek: Int = 0,
    val plannedThisWeek: Int = 0,
    val weeklyStats: List<DailyAnalytics> = emptyList(),
    val completedThisMonth: Int = 0,
    val plannedThisMonth: Int = 0,
    val monthlyCompletionRate: Int = 0,
    val monthlyStats: List<DailyAnalytics> = emptyList(),
    val monthLabel: String = "",
    val calendarDays: List<CalendarDayAnalytics?> = emptyList(),
    val habitStats: List<HabitAnalytics> = emptyList()
)