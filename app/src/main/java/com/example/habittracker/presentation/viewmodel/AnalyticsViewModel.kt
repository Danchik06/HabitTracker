package com.example.habittracker.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.habittracker.domain.model.HabitLog
import com.example.habittracker.domain.usecase.CalculateAnalyticsUseCase
import com.example.habittracker.domain.usecase.GetAllHabitsUseCase
import com.example.habittracker.domain.usecase.GetHabitHistoryUseCase
import com.example.habittracker.presentation.state.AnalyticsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val getAllHabitsUseCase: GetAllHabitsUseCase,
    private val getHabitHistoryUseCase: GetHabitHistoryUseCase,
    private val calculateAnalyticsUseCase: CalculateAnalyticsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AnalyticsUiState()
    )

    val uiState = _uiState.asStateFlow()

    init {
        observeAnalytics()
    }

    private fun observeAnalytics() {
        viewModelScope.launch {
            getAllHabitsUseCase()
                .flatMapLatest { habits ->
                    if (habits.isEmpty()) {
                        flowOf(
                            habits to emptyList<HabitLog>()
                        )
                    } else {
                        val historyFlows = habits.map { habit ->
                            getHabitHistoryUseCase(habit.id)
                        }

                        combine(historyFlows) { histories ->
                            habits to histories.flatMap { it }
                        }
                    }
                }
                .map { (habits, logs) ->
                    val today = SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                    ).format(Date())

                    calculateAnalyticsUseCase(
                        habits = habits,
                        logs = logs,
                        today = today
                    )
                }
                .catch { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = exception.message
                                ?: "Статистиканы жүктеу қатесі"
                        )
                    }
                }
                .collect { summary ->
                    _uiState.update {
                        it.copy(
                            summary = summary,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }
}