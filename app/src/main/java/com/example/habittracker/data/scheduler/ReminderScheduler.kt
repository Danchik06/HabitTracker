package com.example.habittracker.data.scheduler

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.habittracker.data.worker.HabitReminderWorker
import java.util.concurrent.TimeUnit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class ReminderScheduler @Inject constructor(
    @ApplicationContext context: Context
) {

    private val appContext = context.applicationContext

    private val workManager = WorkManager.getInstance(
        appContext
    )

    fun schedule(
        habitId: Long,
        habitTitle: String,
        targetDays: List<String>,
        reminderTime: String
    ) {
        enqueue(
            habitId = habitId,
            habitTitle = habitTitle,
            targetDays = targetDays,
            reminderTime = reminderTime,
            policy = ExistingWorkPolicy.REPLACE
        )
    }

    fun cancel(habitId: Long) {
        workManager.cancelUniqueWork(workName(habitId))
    }

    internal fun scheduleNextFromWorker(
        habitId: Long,
        habitTitle: String,
        targetDays: List<String>,
        reminderTime: String
    ) {
        enqueue(
            habitId = habitId,
            habitTitle = habitTitle,
            targetDays = targetDays,
            reminderTime = reminderTime,
            policy = ExistingWorkPolicy.APPEND_OR_REPLACE
        )
    }

    private fun enqueue(
        habitId: Long,
        habitTitle: String,
        targetDays: List<String>,
        reminderTime: String,
        policy: ExistingWorkPolicy
    ) {
        val delay = ReminderTimeCalculator.calculateDelayMillis(
            targetDays = targetDays,
            reminderTime = reminderTime
        )

        if (delay == null) {
            cancel(habitId)
            return
        }

        val inputData = Data.Builder()
            .putLong(HabitReminderWorker.KEY_HABIT_ID, habitId)
            .putString(HabitReminderWorker.KEY_HABIT_TITLE, habitTitle)
            .putStringArray(
                HabitReminderWorker.KEY_TARGET_DAYS,
                targetDays.toTypedArray()
            )
            .putString(
                HabitReminderWorker.KEY_REMINDER_TIME,
                reminderTime
            )
            .build()

        val request = OneTimeWorkRequestBuilder<HabitReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .addTag(workName(habitId))
            .build()

        workManager.enqueueUniqueWork(
            workName(habitId),
            policy,
            request
        )
    }

    private fun workName(habitId: Long): String {
        return "habit_reminder_$habitId"
    }
}
