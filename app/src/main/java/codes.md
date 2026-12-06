HabitRepository.kt

    package com.example.habittracker.domain.repository 
    import com.example.habittracker.domain.model.Habit
    import kotlinx.coroutines.flow.Flow
    
    interface HabitRepository {
    
        fun getAllHabits(): Flow<List<Habit>>
    
        suspend fun insertHabit(habit: Habit): Long
    
        suspend fun deleteHabit(habit: Habit)
    
        suspend fun updateHabit(habit: Habit)
    }

HabitViewModel.kt

    package com.example.habittracker.presentation.viewmodel
    
    import androidx.lifecycle.ViewModel
    import androidx.lifecycle.viewModelScope
    import com.example.habittracker.data.scheduler.ReminderScheduler
    import com.example.habittracker.domain.model.Habit
    import com.example.habittracker.domain.usecase.AddHabitUseCase
    import com.example.habittracker.domain.usecase.CompleteHabitUseCase
    import com.example.habittracker.domain.usecase.DeleteHabitUseCase
    import com.example.habittracker.domain.usecase.GetAllHabitsUseCase
    import com.example.habittracker.domain.usecase.UpdateHabitUseCase
    import com.example.habittracker.presentation.state.HabitUiEvent
    import com.example.habittracker.presentation.state.HabitUiState
    import dagger.hilt.android.lifecycle.HiltViewModel
    import javax.inject.Inject
    import kotlinx.coroutines.CancellationException
    import kotlinx.coroutines.flow.MutableSharedFlow
    import kotlinx.coroutines.flow.MutableStateFlow
    import kotlinx.coroutines.flow.asSharedFlow
    import kotlinx.coroutines.flow.asStateFlow
    import kotlinx.coroutines.flow.catch
    import kotlinx.coroutines.flow.update
    import kotlinx.coroutines.launch
    import java.text.SimpleDateFormat
    import java.util.Date
    import java.util.Locale
    
    @HiltViewModel
    class HabitViewModel @Inject constructor(
    private val getAllHabitsUseCase: GetAllHabitsUseCase,
    private val addHabitUseCase: AddHabitUseCase,
    private val updateHabitUseCase: UpdateHabitUseCase,
    private val deleteHabitUseCase: DeleteHabitUseCase,
    private val completeHabitUseCase: CompleteHabitUseCase,
    private val reminderScheduler: ReminderScheduler
    ) : ViewModel() {
    
        private val _uiState = MutableStateFlow(HabitUiState())
        val uiState = _uiState.asStateFlow()
    
        private val _events = MutableSharedFlow<HabitUiEvent>()
        val events = _events.asSharedFlow()
    
        init {
            observeHabits()
        }
    
        private fun observeHabits() {
            viewModelScope.launch {
                getAllHabitsUseCase()
                    .catch { exception ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = exception.message
                                    ?: "Деректерді жүктеу қатесі"
                            )
                        }
                    }
                    .collect { habits ->
                        _uiState.update {
                            it.copy(
                                habits = habits,
                                isLoading = false,
                                error = null
                            )
                        }
                    }
            }
        }
    
        fun addHabit(
            title: String,
            description: String,
            targetDays: List<String>,
            reminderEnabled: Boolean,
            reminderTime: String
        ) {
            if (title.isBlank()) {
                sendMessage("Әдет атауын енгізіңіз")
                return
            }
    
            executeOperation("Әдет сәтті қосылды") {
                val habit = Habit(
                    title = title.trim(),
                    description = description.trim(),
                    targetDays = targetDays,
                    createdAt = System.currentTimeMillis(),
                    reminderEnabled = reminderEnabled,
                    reminderTime = reminderTime
                )
    
                val habitId = addHabitUseCase(habit)
    
                if (reminderEnabled) {
                    reminderScheduler.schedule(
                        habitId = habitId,
                        habitTitle = habit.title,
                        targetDays = habit.targetDays,
                        reminderTime = habit.reminderTime
                    )
                }
            }
        }
    
        fun updateHabit(habit: Habit) {
            executeOperation("Әдет жаңартылды") {
                updateHabitUseCase(habit)
    
                if (habit.reminderEnabled) {
                    reminderScheduler.schedule(
                        habitId = habit.id,
                        habitTitle = habit.title,
                        targetDays = habit.targetDays,
                        reminderTime = habit.reminderTime
                    )
                } else {
                    reminderScheduler.cancel(habit.id)
                }
            }
        }
    
        fun deleteHabit(habit: Habit) {
            executeOperation("Әдет өшірілді") {
                deleteHabitUseCase(habit)
                reminderScheduler.cancel(habit.id)
            }
        }
    
        fun completeHabit(habitId: Long) {
            val today = SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
            ).format(Date())
    
            executeOperation("Әдет орындалды") {
                completeHabitUseCase(habitId, today)
            }
        }
    
        private fun executeOperation(
            successMessage: String,
            action: suspend () -> Unit
        ) {
            viewModelScope.launch {
                try {
                    action()
    
                    _events.emit(
                        HabitUiEvent.ShowMessage(successMessage)
                    )
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    _events.emit(
                        HabitUiEvent.ShowMessage(
                            "Операция орындалмады"
                        )
                    )
                }
            }
        }
    
        private fun sendMessage(message: String) {
            viewModelScope.launch {
                _events.emit(HabitUiEvent.ShowMessage(message))
            }
        }
    }
Habit.kt
    package com.example.habittracker.domain.model
    
    data class Habit(
        val id: Long = 0,
        val title: String,
        val description: String,
        val targetDays: List<String>,
        val createdAt: Long,
        val isCompleted: Boolean = false,
        val reminderEnabled: Boolean = false,
        val reminderTime: String = "09:00"
    )

UseCaseTest.kt

    package com.example.habittracker.domain.usecase
    
    import com.example.habittracker.domain.model.Habit
    import com.example.habittracker.domain.model.HabitLog
    import com.example.habittracker.domain.repository.HabitRepository
    import com.example.habittracker.domain.repository.HabitLogRepository
    import kotlinx.coroutines.flow.Flow
    import kotlinx.coroutines.flow.MutableStateFlow
    import kotlinx.coroutines.flow.first
    import kotlinx.coroutines.flow.flowOf
    import kotlinx.coroutines.runBlocking
    import org.junit.Assert.assertEquals
    import org.junit.Assert.assertTrue
    import org.junit.Test
    
    class UseCaseTest {
    
        // 1. GetAllHabitsUseCase
        @Test
        fun getAllHabits_returnsAllHabits() = runBlocking {
            val habit1 = sampleHabit(id = 1L)
            val habit2 = sampleHabit(id = 2L, title = "Reading")
    
            val repository = FakeHabitRepository(
                initialHabits = listOf(habit1, habit2)
            )
    
            val useCase = GetAllHabitsUseCase(repository)
    
            val result = useCase().first()
    
            assertEquals(2, result.size)
            assertEquals(listOf(habit1, habit2), result)
        }
    
        // 2. AddHabitUseCase
        @Test
        fun addHabit_insertsHabitIntoRepository() = runBlocking {
            val repository = FakeHabitRepository()
            val useCase = AddHabitUseCase(repository)
            val habit = sampleHabit(id = 1L)
    
            useCase(habit)
    
            assertEquals(listOf(habit), repository.habits.value)
        }
    
        // 3. UpdateHabitUseCase
        @Test
        fun updateHabit_updatesExistingHabit() = runBlocking {
            val originalHabit = sampleHabit(id = 1L)
            val updatedHabit = originalHabit.copy(
                title = "Updated habit",
                description = "Updated description"
            )
    
            val repository = FakeHabitRepository(
                initialHabits = listOf(originalHabit)
            )
    
            val useCase = UpdateHabitUseCase(repository)
    
            useCase(updatedHabit)
    
            assertEquals(updatedHabit, repository.habits.value.first())
        }
    
        // 4. DeleteHabitUseCase
        @Test
        fun deleteHabit_removesHabitFromRepository() = runBlocking {
            val habit = sampleHabit(id = 1L)
    
            val repository = FakeHabitRepository(
                initialHabits = listOf(habit)
            )
    
            val useCase = DeleteHabitUseCase(repository)
    
            useCase(habit)
    
            assertTrue(repository.habits.value.isEmpty())
        }
    
        // 5. CompleteHabitUseCase
        @Test
        fun completeHabit_insertsNewLogWhenLogDoesNotExist() = runBlocking {
            val repository = FakeHabitLogRepository()
            val useCase = CompleteHabitUseCase(repository)
    
            useCase(
                habitId = 1L,
                date = "2026-11-04"
            )
    
            assertEquals(1, repository.logs.size)
    
            val insertedLog = repository.logs.first()
    
            assertEquals(1L, insertedLog.habitId)
            assertEquals("2026-11-04", insertedLog.date)
            assertEquals(1, insertedLog.completedCount)
            assertTrue(insertedLog.isCompleted)
        }
    
        @Test
        fun completeHabit_updatesExistingIncompleteLog() = runBlocking {
            val existingLog = HabitLog(
                id = 10L,
                habitId = 1L,
                date = "2026-11-04",
                completedCount = 0,
                isCompleted = false
            )
    
            val repository = FakeHabitLogRepository(
                initialLogs = listOf(existingLog)
            )
    
            val useCase = CompleteHabitUseCase(repository)
    
            useCase(
                habitId = 1L,
                date = "2026-11-04"
            )
    
            assertEquals(1, repository.logs.size)
    
            val updatedLog = repository.logs.first()
    
            assertEquals(10L, updatedLog.id)
            assertEquals(1L, updatedLog.habitId)
            assertEquals("2026-11-04", updatedLog.date)
            assertEquals(1, updatedLog.completedCount)
            assertTrue(updatedLog.isCompleted)
        }
    
        @Test
        fun completeHabit_doesNothingWhenLogAlreadyCompleted() = runBlocking {
            val existingLog = HabitLog(
                id = 10L,
                habitId = 1L,
                date = "2026-11-04",
                completedCount = 1,
                isCompleted = true
            )
    
            val repository = FakeHabitLogRepository(
                initialLogs = listOf(existingLog)
            )
    
            val useCase = CompleteHabitUseCase(repository)
    
            useCase(
                habitId = 1L,
                date = "2026-11-04"
            )
    
            assertEquals(1, repository.logs.size)
            assertEquals(existingLog, repository.logs.first())
        }
    
        // 6. GetHabitHistoryUseCase
        @Test
        fun getHabitHistory_returnsLogsForSelectedHabit() = runBlocking {
            val log1 = sampleLog(id = 1L, habitId = 1L)
            val log2 = sampleLog(id = 2L, habitId = 1L)
            val log3 = sampleLog(id = 3L, habitId = 2L)
    
            val repository = FakeHabitLogRepository(
                initialLogs = listOf(log1, log2, log3)
            )
    
            val useCase = GetHabitHistoryUseCase(repository)
    
            val result = useCase(habitId = 1L).first()
    
            assertEquals(2, result.size)
            assertEquals(listOf(log1, log2), result)
        }
    
        // Test data
        private fun sampleHabit(
            id: Long = 1L,
            title: String = "Exercise"
        ) = Habit(
            id = id,
            title = title,
            description = "Daily exercise",
            targetDays = listOf("Monday", "Tuesday"),
            createdAt = 1730000000000L,
            isCompleted = false
        )
    
        private fun sampleLog(
            id: Long = 1L,
            habitId: Long = 1L
        ) = HabitLog(
            id = id,
            habitId = habitId,
            date = "2026-11-04",
            completedCount = 1,
            isCompleted = true
        )
    }
    
    // Fake HabitRepository
    private class FakeHabitRepository(
    initialHabits: List<Habit> = emptyList()
    ) : HabitRepository {
    
        val habits = MutableStateFlow(initialHabits)
    
        override fun getAllHabits(): Flow<List<Habit>> {
            return habits
        }
    
        override suspend fun insertHabit(habit: Habit) {
            habits.value = habits.value + habit
        }
    
        override suspend fun updateHabit(habit: Habit) {
            habits.value = habits.value.map {
                if (it.id == habit.id) habit else it
            }
        }
    
        override suspend fun deleteHabit(habit: Habit) {
            habits.value = habits.value.filterNot {
                it.id == habit.id
            }
        }
    }
    
    // Fake HabitLogRepository
    private class FakeHabitLogRepository(
    initialLogs: List<HabitLog> = emptyList()
    ) : HabitLogRepository {
    
        val logs = initialLogs.toMutableList()
    
        override fun getLogsForHabit(
            habitId: Long
        ): Flow<List<HabitLog>> {
            return flowOf(
                logs.filter { it.habitId == habitId }
            )
        }
    
        override fun getLogForDate(
            habitId: Long,
            date: String
        ): Flow<HabitLog?> {
            return flowOf(
                logs.firstOrNull {
                    it.habitId == habitId && it.date == date
                }
            )
        }
    
        override suspend fun insertLog(log: HabitLog): Long {
            logs.add(log)
            return log.id
        }
    
        override suspend fun updateLog(log: HabitLog) {
            val index = logs.indexOfFirst {
                it.id == log.id
            }
    
            if (index != -1) {
                logs[index] = log
            }
        }
    
        override suspend fun deleteLog(log: HabitLog) {
            logs.removeAll {
                it.id == log.id
            }
        }
    }

HabitViewModelTest.kt

    package com.example.habittracker.presentation
    
    import com.example.habittracker.domain.model.Habit
    import com.example.habittracker.domain.model.HabitLog
    import com.example.habittracker.domain.repository.HabitLogRepository
    import com.example.habittracker.domain.repository.HabitRepository
    import com.example.habittracker.domain.usecase.AddHabitUseCase
    import com.example.habittracker.domain.usecase.CompleteHabitUseCase
    import com.example.habittracker.domain.usecase.DeleteHabitUseCase
    import com.example.habittracker.domain.usecase.GetAllHabitsUseCase
    import com.example.habittracker.domain.usecase.UpdateHabitUseCase
    import com.example.habittracker.presentation.state.HabitUiEvent
    import com.example.habittracker.presentation.viewmodel.HabitViewModel
    import kotlinx.coroutines.ExperimentalCoroutinesApi
    import kotlinx.coroutines.async
    import kotlinx.coroutines.CoroutineStart
    import kotlinx.coroutines.flow.Flow
    import kotlinx.coroutines.flow.MutableStateFlow
    import kotlinx.coroutines.flow.first
    import kotlinx.coroutines.flow.flow
    import kotlinx.coroutines.flow.flowOf
    import kotlinx.coroutines.test.advanceUntilIdle
    import kotlinx.coroutines.test.runTest
    import org.junit.Assert.assertEquals
    import org.junit.Assert.assertFalse
    import org.junit.Assert.assertNotNull
    import org.junit.Assert.assertTrue
    import org.junit.Rule
    import org.junit.Test
    
    @OptIn(ExperimentalCoroutinesApi::class)
    class HabitViewModelTest {
    
        @get:Rule
        val mainDispatcherRule = MainDispatcherRule()
    
        private val habitRepository = FakeHabitRepository()
        private val habitLogRepository = FakeHabitLogRepository()
    
        private fun createViewModel(): HabitViewModel {
            return HabitViewModel(
                getAllHabitsUseCase = GetAllHabitsUseCase(habitRepository),
                addHabitUseCase = AddHabitUseCase(habitRepository),
                updateHabitUseCase = UpdateHabitUseCase(habitRepository),
                deleteHabitUseCase = DeleteHabitUseCase(habitRepository),
                completeHabitUseCase = CompleteHabitUseCase(habitLogRepository)
            )
        }
    
        private fun HabitViewModel.nextEvent() =
            kotlinx.coroutines.CoroutineScope(
                kotlinx.coroutines.Dispatchers.Main
            ).async(start = CoroutineStart.UNDISPATCHED) {
                events.first()
            }
    
        @Test
        fun `initial state should be loading`() = runTest {
            val viewModel = createViewModel()
    
            assertTrue(viewModel.uiState.value.isLoading)
    
            advanceUntilIdle()
    
            assertFalse(viewModel.uiState.value.isLoading)
        }
    
        @Test
        fun `habits flow should update ui state`() = runTest {
            val habit = Habit(
                id = 1,
                title = "Reading",
                description = "Read a book",
                targetDays = listOf("MONDAY"),
                createdAt = 1000L
            )
    
            val viewModel = createViewModel()
    
            advanceUntilIdle()
    
            habitRepository.habits.value = listOf(habit)
    
            advanceUntilIdle()
    
            assertEquals(
                listOf(habit),
                viewModel.uiState.value.habits
            )
            assertFalse(viewModel.uiState.value.isLoading)
        }
    
        @Test
        fun `flow error should update ui state`() = runTest {
            habitRepository.habitsFlow = flow {
                throw IllegalStateException("Database error")
            }
    
            val viewModel = createViewModel()
    
            advanceUntilIdle()
    
            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(
                "Database error",
                viewModel.uiState.value.error
            )
        }
    
        @Test
        fun `blank title should emit validation message`() = runTest {
            val viewModel = createViewModel()
    
            val event = viewModel.nextEvent()
    
            viewModel.addHabit(
                title = "   ",
                description = "Description",
                targetDays = listOf("MONDAY")
            )
    
            advanceUntilIdle()
    
            assertEquals(
                HabitUiEvent.ShowMessage("Әдет атауын енгізіңіз"),
                event.await()
            )
    
            assertTrue(habitRepository.insertedHabits.isEmpty())
        }
    
        @Test
        fun `add habit should trim input and emit success message`() = runTest {
            val viewModel = createViewModel()
    
            val event = viewModel.nextEvent()
    
            viewModel.addHabit(
                title = "  Reading  ",
                description = "  Read books  ",
                targetDays = listOf("MONDAY", "FRIDAY")
            )
    
            advanceUntilIdle()
    
            assertEquals(
                HabitUiEvent.ShowMessage("Әдет сәтті қосылды"),
                event.await()
            )
    
            val savedHabit = habitRepository.insertedHabits.single()
    
            assertEquals("Reading", savedHabit.title)
            assertEquals("Read books", savedHabit.description)
            assertEquals(
                listOf("MONDAY", "FRIDAY"),
                savedHabit.targetDays
            )
            assertTrue(savedHabit.createdAt > 0L)
        }
    
        @Test
        fun `update habit should call repository and emit success`() = runTest {
            val viewModel = createViewModel()
    
            val habit = Habit(
                id = 1,
                title = "Updated habit",
                description = "Updated description",
                targetDays = listOf("TUESDAY"),
                createdAt = 1000L
            )
    
            val event = viewModel.nextEvent()
    
            viewModel.updateHabit(habit)
    
            advanceUntilIdle()
    
            assertEquals(habit, habitRepository.updatedHabits.single())
            assertEquals(
                HabitUiEvent.ShowMessage("Әдет жаңартылды"),
                event.await()
            )
        }
    
        @Test
        fun `delete habit should call repository and emit success`() = runTest {
            val viewModel = createViewModel()
    
            val habit = Habit(
                id = 1,
                title = "Old habit",
                description = "",
                targetDays = listOf("MONDAY"),
                createdAt = 1000L
            )
    
            val event = viewModel.nextEvent()
    
            viewModel.deleteHabit(habit)
    
            advanceUntilIdle()
    
            assertEquals(habit, habitRepository.deletedHabits.single())
            assertEquals(
                HabitUiEvent.ShowMessage("Әдет өшірілді"),
                event.await()
            )
        }
    
        @Test
        fun `complete habit should create today's log`() = runTest {
            val viewModel = createViewModel()
    
            val event = viewModel.nextEvent()
    
            viewModel.completeHabit(10L)
    
            advanceUntilIdle()
    
            val savedLog = habitLogRepository.insertedLog
    
            assertNotNull(savedLog)
            assertEquals(10L, savedLog!!.habitId)
            assertTrue(savedLog.isCompleted)
            assertEquals(1, savedLog.completedCount)
            assertTrue(
                Regex("""\d{4}-\d{2}-\d{2}""").matches(savedLog.date)
            )
    
            assertEquals(
                HabitUiEvent.ShowMessage("Әдет орындалды"),
                event.await()
            )
        }
    
        @Test
        fun `operation failure should emit error message`() = runTest {
            habitRepository.shouldFailOnInsert = true
    
            val viewModel = createViewModel()
    
            val event = viewModel.nextEvent()
    
            viewModel.addHabit(
                title = "Reading",
                description = "",
                targetDays = listOf("MONDAY")
            )
    
            advanceUntilIdle()
    
            assertEquals(
                HabitUiEvent.ShowMessage("Операция орындалмады"),
                event.await()
            )
        }
    
        private class FakeHabitRepository : HabitRepository {
    
            val habits = MutableStateFlow<List<Habit>>(emptyList())
    
            var habitsFlow: Flow<List<Habit>> = habits
    
            val insertedHabits = mutableListOf<Habit>()
            val updatedHabits = mutableListOf<Habit>()
            val deletedHabits = mutableListOf<Habit>()
    
            var shouldFailOnInsert = false
    
            override fun getAllHabits(): Flow<List<Habit>> {
                return habitsFlow
            }
    
            override suspend fun insertHabit(habit: Habit) {
                if (shouldFailOnInsert) {
                    throw IllegalStateException("Insert failed")
                }
    
                insertedHabits.add(habit)
            }
    
            override suspend fun updateHabit(habit: Habit) {
                updatedHabits.add(habit)
            }
    
            override suspend fun deleteHabit(habit: Habit) {
                deletedHabits.add(habit)
            }
        }
    
        private class FakeHabitLogRepository : HabitLogRepository {
    
            var insertedLog: HabitLog? = null
    
            override fun getLogsForHabit(
                habitId: Long
            ): Flow<List<HabitLog>> {
                return flowOf(emptyList())
            }
    
            override fun getLogForDate(
                habitId: Long,
                date: String
            ): Flow<HabitLog?> {
                return flowOf(null)
            }
    
            override suspend fun insertLog(log: HabitLog): Long {
                insertedLog = log
                return 1L
            }
    
            override suspend fun updateLog(log: HabitLog) = Unit
    
            override suspend fun deleteLog(log: HabitLog) = Unit
        }
    }