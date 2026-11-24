package com.example.habittracker.data.mapper

import com.example.habittracker.data.local.HabitEntity
import com.example.habittracker.domain.model.Habit

fun HabitEntity.toDomain(): Habit {
    return Habit(
        id = id,
        title = title,
        description = description,
        targetDays = targetDays,
        createdAt = createdAt,
        isCompleted = isCompleted,
        reminderEnabled = reminderEnabled,
        reminderTime = reminderTime
    )
}

fun Habit.toEntity(): HabitEntity {
    return HabitEntity(
        id = id,
        title = title,
        description = description,
        targetDays = targetDays,
        createdAt = createdAt,
        isCompleted = isCompleted,
        reminderEnabled = reminderEnabled,
        reminderTime = reminderTime
    )
}