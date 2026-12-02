package com.example.habittracker.domain.model

data class HabitAnalytics(
    val habitId: Long,
    val habitTitle: String,
    val completedCount: Int,
    val plannedCount: Int,
    val completionRate: Int,
    val currentStreak: Int,
    val bestStreak: Int
)