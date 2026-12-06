package com.example.habittracker.presentation.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.habittracker.domain.model.Habit
import com.example.habittracker.presentation.state.HabitUiState
import com.example.habittracker.presentation.ui.components.HabitCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HabitUiState,
    snackbarHostState: androidx.compose.material3.SnackbarHostState,
    onCompleteHabit: (Long) -> Unit,
    onDeleteHabit: (Habit) -> Unit,
    onAddHabit: () -> Unit,
    onEditHabit: (Habit) -> Unit,
    onOpenAnalytics: () -> Unit,
    // Әдепкі мән бар: бұрынғы тесттер бұзылмайды
    onOpenOnboarding: () -> Unit = {}
) {
    var habitToDelete by remember {
        mutableStateOf<Habit?>(null)
    }

    var menuExpanded by remember {
        mutableStateOf(false)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Менің әдеттерім")
                },
                actions = {
                    TextButton(onClick = onOpenAnalytics) {
                        Text("Статистика")
                    }

                    Box {
                        TextButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.semantics {
                                contentDescription = "Мәзір"
                            }
                        ) {
                            Text(
                                text = "⋮",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Таныстыру беті") },
                                onClick = {
                                    menuExpanded = false
                                    onOpenOnboarding()
                                }
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddHabit
            ) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.error != null -> {
                    Text(
                        text = uiState.error,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                uiState.habits.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Әзірге әдеттер қосылмаған")
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(
                            top = 12.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.habits,
                            key = { it.id }
                        ) { habit ->
                            HabitCard(
                                habit = habit,
                                onComplete = {
                                    onCompleteHabit(habit.id)
                                },
                                onEdit = {
                                    onEditHabit(habit)
                                },
                                onDelete = {
                                    habitToDelete = habit
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    habitToDelete?.let { habit ->
        AlertDialog(
            onDismissRequest = {
                habitToDelete = null
            },
            title = {
                Text("Әдетті өшіру")
            },
            text = {
                Text("«${habit.title}» әдетін өшіргіңіз келе ме?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteHabit(habit)
                        habitToDelete = null
                    }
                ) {
                    Text("Өшіру")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        habitToDelete = null
                    }
                ) {
                    Text("Бас тарту")
                }
            }
        )
    }
}