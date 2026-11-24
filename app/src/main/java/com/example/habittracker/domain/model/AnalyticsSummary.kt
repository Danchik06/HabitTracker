package com.example.habittracker.domain.model

data class DailyAnalytics(
    val dayLabel: String,
    val completed: Int,
    val planned: Int
)

data class AnalyticsSummary(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val completionRate: Int = 0,
    val completedThisWeek: Int = 0,
    val plannedThisWeek: Int = 0,
    val weeklyStats: List<DailyAnalytics> = emptyList()
)