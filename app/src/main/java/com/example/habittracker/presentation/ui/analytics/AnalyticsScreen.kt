package com.example.habittracker.presentation.ui.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habittracker.domain.model.HabitAnalytics
import com.example.habittracker.domain.model.CalendarDayAnalytics
import com.example.habittracker.domain.model.DailyAnalytics
import com.example.habittracker.presentation.state.AnalyticsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    uiState: AnalyticsUiState,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Статистика") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Артқа")
                    }
                }
            )
        }
    ) { innerPadding ->

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.error != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = uiState.error,
                        color = MaterialTheme.colorScheme.error
                    )

                    Button(onClick = onBack) {
                        Text("Артқа қайту")
                    }
                }
            }

            else -> {
                val summary = uiState.summary

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Сенің прогресің",
                        style = MaterialTheme.typography.headlineSmall
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            title = "Current Streak",
                            value = "${summary.currentStreak}",
                            description = "Қазіргі серия",
                            modifier = Modifier.weight(1f)
                        )

                        MetricCard(
                            title = "Best Streak",
                            value = "${summary.bestStreak}",
                            description = "Ең үздік серия",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Completion Rate",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                text = "${summary.completionRate}%",
                                style = MaterialTheme.typography.headlineLarge
                            )

                            LinearProgressIndicator(
                                progress = summary.completionRate / 100f,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "${summary.completedThisWeek} / " +
                                        "${summary.plannedThisWeek} жоспарланған орындалу",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Апталық статистика",
                                style = MaterialTheme.typography.titleMedium
                            )

                            WeeklyChart(stats = summary.weeklyStats)
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Айлық статистика",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                text = "${summary.monthlyCompletionRate}%",
                                style = MaterialTheme.typography.headlineLarge
                            )

                            LinearProgressIndicator(
                                progress = summary.monthlyCompletionRate / 100f,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "${summary.completedThisMonth} / " +
                                        "${summary.plannedThisMonth} орындалған тапсырма",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            MonthlyChart(stats = summary.monthlyStats)
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Әдеттер күнтізбесі",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                text = summary.monthLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )

                            MonthlyCalendar(
                                days = summary.calendarDays
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(14.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant
                                        )
                                )

                                Text(
                                    text = "Жоспар жоқ",
                                    style = MaterialTheme.typography.labelSmall
                                )

                                Box(
                                    modifier = Modifier
                                        .width(14.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            MaterialTheme.colorScheme.primaryContainer
                                        )
                                )

                                Text(
                                    text = "Орындалған",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    HabitStatisticsSection(
                        stats = summary.habitStats
                    )

                    Text(
                        text = "Streak көрсеткіштері әр әдеттің жеке тарихы бойынша есептеледі. " +
                                "Экранда әдеттер арасындағы ең жоғары мән көрсетіледі.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall
            )

            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeeklyChart(
    stats: List<DailyAnalytics>
) {
    if (stats.isEmpty()) {
        Text("Статистика әзірге жоқ")
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        stats.forEach { day ->
            val barHeight = if (day.planned == 0) {
                4
            } else {
                maxOf(4, (88f * day.completed / day.planned).toInt())
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = "${day.completed}/${day.planned}",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(barHeight.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (day.planned == 0) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(text = day.dayLabel, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun MonthlyChart(
    stats: List<DailyAnalytics>
) {
    if (stats.isEmpty()) {
        Text("Айлық статистика әзірге жоқ")
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        stats.forEach { day ->
            val barHeight = if (day.planned == 0) {
                4
            } else {
                maxOf(4, (88f * day.completed / day.planned).toInt())
            }

            Column(
                modifier = Modifier.width(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .width(14.dp)
                        .height(barHeight.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (day.planned == 0) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(text = day.dayLabel, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun MonthlyCalendar(
    days: List<CalendarDayAnalytics?>
) {
    val weekDays = listOf("Дс", "Сс", "Ср", "Бс", "Жм", "Сб", "Жс")

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        weekDays.forEach { day ->
            Text(
                text = day,
                modifier = Modifier.weight(1f),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        days.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        )
                    } else {
                        CalendarDayCell(
                            day = day,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: CalendarDayAnalytics,
    modifier: Modifier = Modifier
) {
    val hasPlan = day.planned > 0

    val completion = if (hasPlan) {
        day.completed.toFloat() / day.planned
    } else {
        0f
    }

    val backgroundColor = if (hasPlan) {
        MaterialTheme.colorScheme.primaryContainer.copy(
            alpha = 0.2f + completion.coerceIn(0f, 1f) * 0.8f
        )
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    val contentColor = if (hasPlan) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = day.dayNumber.toString(),
                fontSize = 12.sp,
                color = contentColor
            )

            Text(
                text = "${day.completed}/${day.planned}",
                fontSize = 8.sp,
                color = contentColor
            )
        }
    }
}

@Composable
private fun HabitStatisticsSection(
    stats: List<HabitAnalytics>
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Әдеттер бойынша статистика",
            style = MaterialTheme.typography.titleLarge
        )

        if (stats.isEmpty()) {
            Text(
                text = "Әзірге әдеттер жоқ",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        stats.forEach { habit ->
            HabitStatisticsCard(habit = habit)
        }
    }
}

@Composable
private fun HabitStatisticsCard(
    habit: HabitAnalytics
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = habit.habitTitle,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "${habit.completionRate}%",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )

            LinearProgressIndicator(
                progress = habit.completionRate / 100f,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "${habit.completedCount} / ${habit.plannedCount} " +
                        "жоспарланған күн орындалды",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Current Streak",
                    value = "${habit.currentStreak}",
                    description = "Қазіргі серия",
                    modifier = Modifier.weight(1f)
                )

                MetricCard(
                    title = "Best Streak",
                    value = "${habit.bestStreak}",
                    description = "Үздік серия",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}