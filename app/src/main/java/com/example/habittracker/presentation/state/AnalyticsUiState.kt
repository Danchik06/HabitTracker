package com.example.habittracker.presentation.state

import com.example.habittracker.domain.model.AnalyticsSummary

data class AnalyticsUiState(
    val summary: AnalyticsSummary = AnalyticsSummary(),
    val isLoading: Boolean = true,
    val error: String? = null
)