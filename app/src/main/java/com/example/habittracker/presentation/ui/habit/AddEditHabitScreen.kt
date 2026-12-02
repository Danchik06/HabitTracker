package com.example.habittracker.presentation.ui.habit

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.habittracker.domain.model.Habit
import java.util.Locale

private val weekDays = listOf(
    "Дүйсенбі" to "Дс",
    "Сейсенбі" to "Сс",
    "Сәрсенбі" to "Ср",
    "Бейсенбі" to "Бс",
    "Жұма" to "Жм",
    "Сенбі" to "Сб",
    "Жексенбі" to "Жс"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditHabitScreen(
    initialHabit: Habit? = null,
    onBack: () -> Unit,
    onSave: (
        title: String,
        description: String,
        targetDays: List<String>,
        reminderEnabled: Boolean,
        reminderTime: String
    ) -> Unit
) {
    val context = LocalContext.current

    var title by rememberSaveable(initialHabit?.id) {
        mutableStateOf(initialHabit?.title.orEmpty())
    }

    var description by rememberSaveable(initialHabit?.id) {
        mutableStateOf(initialHabit?.description.orEmpty())
    }

    var selectedDays by rememberSaveable(initialHabit?.id) {
        mutableStateOf(initialHabit?.targetDays ?: emptyList())
    }

    var reminderEnabled by rememberSaveable(initialHabit?.id) {
        mutableStateOf(initialHabit?.reminderEnabled ?: false)
    }

    var reminderTime by rememberSaveable(initialHabit?.id) {
        mutableStateOf(initialHabit?.reminderTime ?: "09:00")
    }

    var titleError by rememberSaveable {
        mutableStateOf(false)
    }

    var daysError by rememberSaveable {
        mutableStateOf(false)
    }

    var permissionDenied by rememberSaveable {
        mutableStateOf(false)
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            reminderEnabled = granted
            permissionDenied = !granted
        }

    val isEditing = initialHabit != null

    fun toggleReminder(enabled: Boolean) {
        if (!enabled) {
            reminderEnabled = false
            permissionDenied = false
            return
        }

        if (Build.VERSION.SDK_INT >= 33) {
            val permissionGranted =
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

            if (!permissionGranted) {
                permissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
                return
            }
        }

        reminderEnabled = true
        permissionDenied = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isEditing) "Әдетті өңдеу"
                        else "Жаңа әдет"
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Артқа")
                    }
                }
            )
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    titleError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Әдет атауы") },
                placeholder = {
                    Text("Мысалы: Кітап оқу")
                },
                singleLine = true,
                isError = titleError,
                supportingText = {
                    if (titleError) {
                        Text("Әдет атауын енгізіңіз")
                    } else {
                        Text("${title.length}/60")
                    }
                }
            )

            OutlinedTextField(
                value = description,
                onValueChange = {
                    if (it.length <= 250) {
                        description = it
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Сипаттама") },
                placeholder = {
                    Text("Қосымша ақпарат (міндетті емес)")
                },
                minLines = 3,
                supportingText = {
                    Text("${description.length}/250")
                }
            )

            Text("Қай күндері қайталанады?")

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                weekDays.chunked(4).forEach { rowDays ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowDays.forEach { (fullName, shortName) ->
                            FilterChip(
                                selected = fullName in selectedDays,
                                onClick = {
                                    selectedDays =
                                        if (fullName in selectedDays) {
                                            selectedDays - fullName
                                        } else {
                                            selectedDays + fullName
                                        }

                                    daysError = false
                                },
                                label = { Text(shortName) }
                            )
                        }
                    }
                }
            }

            if (daysError) {
                Text("Кемінде бір күнді таңдаңыз")
            }

            Text("Еске салғыш")

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Хабарландыруды қосу")
                    Text(
                        "Белгіленген күндері еске салады"
                    )
                }

                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = ::toggleReminder
                )
            }

            if (permissionDenied) {
                Text(
                    "Хабарландыру рұқсаты берілмеді. " +
                            "Оны телефон баптауларынан қосуға болады."
                )
            }

            if (reminderEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Еске салу уақыты")

                    TextButton(
                        onClick = {
                            val hour = reminderTime
                                .substringBefore(":")
                                .toInt()

                            val minute = reminderTime
                                .substringAfter(":")
                                .toInt()

                            TimePickerDialog(
                                context,
                                { _, selectedHour, selectedMinute ->
                                    reminderTime = String.format(
                                        Locale.US,
                                        "%02d:%02d",
                                        selectedHour,
                                        selectedMinute
                                    )
                                },
                                hour,
                                minute,
                                true
                            ).show()
                        }
                    ) {
                        Text(reminderTime)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    titleError = title.isBlank()
                    daysError = selectedDays.isEmpty()

                    if (!titleError && !daysError) {
                        onSave(
                            title.trim(),
                            description.trim(),
                            weekDays
                                .map { it.first }
                                .filter { it in selectedDays },
                            reminderEnabled,
                            reminderTime
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (isEditing) "Сақтау"
                    else "Әдетті қосу"
                )
            }
        }
    }
}