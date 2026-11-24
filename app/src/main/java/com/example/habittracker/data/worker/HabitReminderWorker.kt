package com.example.habittracker.data.worker

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.habittracker.data.notification.ReminderNotificationManager
import com.example.habittracker.data.scheduler.ReminderScheduler

class HabitReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    override fun doWork(): Result {
        val habitId = inputData.getLong(KEY_HABIT_ID, -1L)
        val habitTitle = inputData.getString(KEY_HABIT_TITLE)
        val targetDays = inputData
            .getStringArray(KEY_TARGET_DAYS)
            ?.toList()
            .orEmpty()
        val reminderTime = inputData.getString(KEY_REMINDER_TIME)

        if (
            habitId <= 0 ||
            habitTitle.isNullOrBlank() ||
            targetDays.isEmpty() ||
            reminderTime.isNullOrBlank()
        ) {
            return Result.failure()
        }

        return try {
            ReminderNotificationManager.showReminder(
                context = applicationContext,
                habitId = habitId,
                habitTitle = habitTitle
            )

            ReminderScheduler(applicationContext)
                .scheduleNextFromWorker(
                    habitId = habitId,
                    habitTitle = habitTitle,
                    targetDays = targetDays,
                    reminderTime = reminderTime
                )

            Result.success()
        } catch (exception: Exception) {
            Result.failure()
        }
    }

    companion object {
        const val KEY_HABIT_ID = "habit_id"
        const val KEY_HABIT_TITLE = "habit_title"
        const val KEY_TARGET_DAYS = "target_days"
        const val KEY_REMINDER_TIME = "reminder_time"
    }
}