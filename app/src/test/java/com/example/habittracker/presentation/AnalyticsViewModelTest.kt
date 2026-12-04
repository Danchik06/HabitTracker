package com.example.habittracker.presentation

import com.example.habittracker.domain.model.Habit
import com.example.habittracker.domain.model.HabitLog
import com.example.habittracker.domain.repository.HabitLogRepository
import com.example.habittracker.domain.repository.HabitRepository
import com.example.habittracker.domain.usecase.CalculateAnalyticsUseCase
import com.example.habittracker.domain.usecase.GetAllHabitsUseCase
import com.example.habittracker.domain.usecase.GetHabitHistoryUseCase
import com.example.habittracker.presentation.viewmodel.AnalyticsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `habits loading failure should update error state`() = runTest {
        val habitRepository = FakeHabitRepository(
            flow {
                throw IllegalStateException("Habits database error")
            }
        )

        val viewModel = createViewModel(
            habitRepository = habitRepository,
            habitLogRepository = FakeHabitLogRepository()
        )

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(
            "Habits database error",
            viewModel.uiState.value.error
        )
    }

    @Test
    fun `habit history failure should update error state`() = runTest {
        val habit = Habit(
            id = 1L,
            title = "Кітап оқу",
            description = "",
            targetDays = listOf("Дүйсенбі"),
            createdAt = 1L
        )

        val habitRepository = FakeHabitRepository(
            flowOf(listOf(habit))
        )

        val habitLogRepository = FakeHabitLogRepository(
            flow {
                throw IllegalStateException("History database error")
            }
        )

        val viewModel = createViewModel(
            habitRepository = habitRepository,
            habitLogRepository = habitLogRepository
        )

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(
            "History database error",
            viewModel.uiState.value.error
        )
    }

    private fun createViewModel(
        habitRepository: HabitRepository,
        habitLogRepository: HabitLogRepository
    ) = AnalyticsViewModel(
        getAllHabitsUseCase = GetAllHabitsUseCase(habitRepository),
        getHabitHistoryUseCase = GetHabitHistoryUseCase(habitLogRepository),
        calculateAnalyticsUseCase = CalculateAnalyticsUseCase()
    )

    private class FakeHabitRepository(
        private val habitsFlow: Flow<List<Habit>>
    ) : HabitRepository {

        override fun getAllHabits(): Flow<List<Habit>> = habitsFlow

        override suspend fun insertHabit(habit: Habit): Long = 1L

        override suspend fun updateHabit(habit: Habit) = Unit

        override suspend fun deleteHabit(habit: Habit) = Unit
    }

    private class FakeHabitLogRepository(
        private val logsFlow: Flow<List<HabitLog>> = flowOf(emptyList())
    ) : HabitLogRepository {

        override fun getLogsForHabit(
            habitId: Long
        ): Flow<List<HabitLog>> = logsFlow

        override fun getLogForDate(
            habitId: Long,
            date: String
        ): Flow<HabitLog?> = flowOf(null)

        override suspend fun insertLog(log: HabitLog): Long = 1L

        override suspend fun updateLog(log: HabitLog) = Unit

        override suspend fun deleteLog(log: HabitLog) = Unit
    }
}