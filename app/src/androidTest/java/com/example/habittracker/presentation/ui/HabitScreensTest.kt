package com.example.habittracker.presentation.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.onNodeWithContentDescription
import com.example.habittracker.domain.model.AnalyticsSummary
import com.example.habittracker.domain.model.Habit
import com.example.habittracker.domain.model.HabitAnalytics
import com.example.habittracker.presentation.state.AnalyticsUiState
import com.example.habittracker.presentation.state.HabitUiState
import com.example.habittracker.presentation.ui.analytics.AnalyticsScreen
import com.example.habittracker.presentation.ui.habit.AddEditHabitScreen
import com.example.habittracker.presentation.ui.home.HomeScreen
import com.example.habittracker.presentation.ui.theme.HabitTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HabitScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testHabit = Habit(
        id = 1L,
        title = "Кітап оқу",
        description = "Күніне 10 бет оқу",
        targetDays = listOf("Дүйсенбі", "Жұма"),
        createdAt = 1L
    )

    @Test
    fun homeScreen_showsEmptyStateAndHandlesNavigationActions() {
        var addClicked = false
        var analyticsClicked = false

        composeRule.setContent {
            HabitTrackerTheme {
                HomeScreen(
                    uiState = HabitUiState(
                        habits = emptyList(),
                        isLoading = false
                    ),
                    snackbarHostState = SnackbarHostState(),
                    onCompleteHabit = {},
                    onDeleteHabit = {},
                    onAddHabit = { addClicked = true },
                    onEditHabit = {},
                    onOpenAnalytics = { analyticsClicked = true }
                )
            }
        }

        composeRule
            .onNodeWithText("Әзірге әдеттер қосылмаған")
            .assertIsDisplayed()

        composeRule.onNodeWithText("+").performClick()
        composeRule.onNodeWithText("Статистика").performClick()

        assertEquals(true, addClicked)
        assertEquals(true, analyticsClicked)
    }

    @Test
    fun homeScreen_handlesEditCompleteAndDeleteActions() {
        var editedHabit: Habit? = null
        var completedHabitId: Long? = null
        var deletedHabit: Habit? = null

        composeRule.setContent {
            HabitTrackerTheme {
                HomeScreen(
                    uiState = HabitUiState(
                        habits = listOf(testHabit),
                        isLoading = false
                    ),
                    snackbarHostState = SnackbarHostState(),
                    onCompleteHabit = { completedHabitId = it },
                    onDeleteHabit = { deletedHabit = it },
                    onAddHabit = {},
                    onEditHabit = { editedHabit = it },
                    onOpenAnalytics = {}
                )
            }
        }

        composeRule.onNodeWithText("Кітап оқу").assertIsDisplayed()

        composeRule.onNodeWithText("Өңдеу").performClick()
        assertEquals(testHabit, editedHabit)

        composeRule.onNodeWithText("Орындалды").performClick()
        assertEquals(1L, completedHabitId)

        composeRule.onNodeWithText("Өшіру").performClick()

        composeRule
            .onNodeWithText("«Кітап оқу» әдетін өшіргіңіз келе ме?")
            .assertIsDisplayed()

        composeRule
            .onAllNodesWithText("Өшіру")
            .get(1)
            .performClick()

        assertEquals(testHabit, deletedHabit)
    }

    @Test
    fun addHabitScreen_validatesAndSavesHabit() {
        var savedTitle: String? = null
        var savedDescription: String? = null
        var savedDays: List<String> = emptyList()

        composeRule.setContent {
            HabitTrackerTheme {
                AddEditHabitScreen(
                    onBack = {},
                    onSave = { title, description, days, _, _ ->
                        savedTitle = title
                        savedDescription = description
                        savedDays = days
                    }
                )
            }
        }

        // Бос форма сақталмауы керек.
        composeRule
            .onNodeWithText("Әдетті қосу")
            .performClick()

        composeRule
            .onNodeWithText("Әдет атауын енгізіңіз")
            .assertIsDisplayed()

        composeRule
            .onNodeWithText("Кемінде бір күнді таңдаңыз")
            .assertIsDisplayed()

        // Әдет атауын енгізу.
        composeRule
            .onAllNodes(hasSetTextAction())
            .get(0)
            .performTextInput("Кітап оқу")

        // Дүйсенбіні таңдау.
        composeRule.onNodeWithText("Дс").performClick()

        composeRule
            .onNodeWithText("Әдетті қосу")
            .performClick()

        assertEquals("Кітап оқу", savedTitle)
        assertEquals("", savedDescription)
        assertEquals(listOf("Дүйсенбі"), savedDays)
    }

    @Test
    fun editHabitScreen_displaysExistingDataAndSavesChanges() {
        var updatedTitle: String? = null
        var updatedDays: List<String> = emptyList()

        composeRule.setContent {
            HabitTrackerTheme {
                AddEditHabitScreen(
                    initialHabit = testHabit,
                    onBack = {},
                    onSave = { title, _, days, _, _ ->
                        updatedTitle = title
                        updatedDays = days
                    }
                )
            }
        }

        composeRule
            .onNodeWithText("Әдетті өңдеу")
            .assertIsDisplayed()

        val titleField = composeRule
            .onAllNodes(hasSetTextAction())
            .get(0)

        titleField.performTextClearance()
        titleField.performTextInput("Жаңа әдет атауы")

        // Сейсенбіні қосу.
        composeRule.onNodeWithText("Сс").performClick()

        composeRule.onNodeWithText("Сақтау").performClick()

        assertEquals("Жаңа әдет атауы", updatedTitle)
        assertEquals(
            listOf("Дүйсенбі", "Сейсенбі", "Жұма"),
            updatedDays
        )
    }

    @Test
    fun analyticsScreen_displaysStatisticsAndHandlesBackAction() {
        var backClicked = false

        val summary = AnalyticsSummary(
            currentStreak = 3,
            bestStreak = 8,
            completionRate = 75,
            completedThisWeek = 3,
            plannedThisWeek = 4,
            monthlyCompletionRate = 60,
            monthLabel = "Желтоқсан 2026",
            habitStats = listOf(
                HabitAnalytics(
                    habitId = 1L,
                    habitTitle = "Кітап оқу",
                    completedCount = 12,
                    plannedCount = 15,
                    completionRate = 80,
                    currentStreak = 3,
                    bestStreak = 8
                )
            )
        )

        composeRule.setContent {
            HabitTrackerTheme {
                AnalyticsScreen(
                    uiState = AnalyticsUiState(
                        summary = summary,
                        isLoading = false
                    ),
                    onBack = { backClicked = true }
                )
            }
        }

        composeRule
            .onNodeWithText("Статистика")
            .assertIsDisplayed()

        composeRule
            .onNodeWithText("Сенің прогресің")
            .assertIsDisplayed()

        composeRule
            .onNodeWithText("75%")
            .assertIsDisplayed()

        composeRule
            .onNodeWithText("Апталық статистика")
            .assertExists()

        composeRule
            .onNodeWithText("Айлық статистика")
            .assertExists()

        composeRule
            .onNodeWithText("Әдеттер күнтізбесі")
            .assertExists()

        composeRule
            .onNodeWithText("Артқа")
            .performClick()

        assertEquals(true, backClicked)
    }

    @Test
    fun homeScreen_displaysErrorState() {
        composeRule.setContent {
            HabitTrackerTheme {
                HomeScreen(
                    uiState = HabitUiState(
                        habits = emptyList(),
                        isLoading = false,
                        error = "Деректерді жүктеу қатесі"
                    ),
                    snackbarHostState = SnackbarHostState(),
                    onCompleteHabit = {},
                    onDeleteHabit = {},
                    onAddHabit = {},
                    onEditHabit = {},
                    onOpenAnalytics = {}
                )
            }
        }

        composeRule
            .onNodeWithText("Деректерді жүктеу қатесі")
            .assertIsDisplayed()
    }

    @Test
    fun analyticsScreen_displaysErrorAndBackAction() {
        var backClicked = false

        composeRule.setContent {
            HabitTrackerTheme {
                AnalyticsScreen(
                    uiState = AnalyticsUiState(
                        isLoading = false,
                        error = "Статистиканы жүктеу қатесі"
                    ),
                    onBack = { backClicked = true }
                )
            }
        }

        composeRule
            .onNodeWithText("Статистиканы жүктеу қатесі")
            .assertIsDisplayed()

        composeRule
            .onNodeWithText("Артқа қайту")
            .performClick()

        assertEquals(true, backClicked)
    }

    @Test
    fun homeScreen_menuOpensOnboarding() {
        var onboardingClicked = false

        composeRule.setContent {
            HabitTrackerTheme {
                HomeScreen(
                    uiState = HabitUiState(isLoading = false),
                    snackbarHostState = SnackbarHostState(),
                    onCompleteHabit = {},
                    onDeleteHabit = {},
                    onAddHabit = {},
                    onEditHabit = {},
                    onOpenAnalytics = {},
                    onOpenOnboarding = { onboardingClicked = true }
                )
            }
        }

        composeRule.onNodeWithContentDescription("Мәзір").performClick()
        composeRule.onNodeWithText("Таныстыру беті").performClick()

        assertEquals(true, onboardingClicked)
    }

    @Test
    fun homeScreen_menuShowsAllActionsAndAboutDialog() {
        composeRule.setContent {
            HabitTrackerTheme {
                HomeScreen(
                    uiState = HabitUiState(isLoading = false),
                    snackbarHostState = SnackbarHostState(),
                    onCompleteHabit = {},
                    onDeleteHabit = {},
                    onAddHabit = {},
                    onEditHabit = {},
                    onOpenAnalytics = {}
                )
            }
        }

        composeRule.onNodeWithContentDescription("Мәзір").performClick()

        composeRule.onNodeWithText("Таныстыру беті").assertIsDisplayed()
        composeRule.onNodeWithText("Еске салғыш баптаулары").assertIsDisplayed()
        composeRule.onNodeWithText("Қолданбаны бөлісу").assertIsDisplayed()

        composeRule.onNodeWithText("Қолданба туралы").performClick()

        composeRule.onNodeWithText("Жабу").assertIsDisplayed()
    }
}
