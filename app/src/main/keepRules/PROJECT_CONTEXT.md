# HABIT TRACKER — PROJECT CONTEXT

**Жоба:** Habit Tracker Android Application  
**Package:** `com.example.habittracker`  
**Платформа:** Android  
**Branch:** `master`  
**GitHub:** `Danchik06/HabitTracker`  
**Негізгі құжаттар:** `app/src/main/keepRules/`  
**Соңғы жаңарту:** 2026-11-16

---

# 1. ЖОБАНЫҢ МАҚСАТЫ

Habit Tracker — пайдаланушыға күнделікті пайдалы әдеттерді қалыптастыруға, олардың орындалуын бақылауға және жеке прогресін статистика арқылы көруге мүмкіндік беретін Android қосымшасы.

Жоба университет емтиханына арналған. Негізгі талап — тұрақты жұмыс істейтін, түсінікті архитектурасы бар және қорғауға дайын қосымша.

# 2. ТЕХНОЛОГИЯЛЫҚ СТЕК

| Санат | Технология |
|---|---|
| Platform | Android |
| Language | Kotlin |
| Minimum SDK | 24 |
| UI | Jetpack Compose |
| Design | Material 3 |
| Architecture | MVVM + Clean Architecture |
| Database | Room / SQLite |
| Dependency Injection | Hilt |
| Async | Kotlin Coroutines |
| Reactive | Flow / StateFlow |
| Background Tasks | WorkManager |
| Navigation | Navigation Compose |
| Testing | JUnit, kotlinx-coroutines-test |

# 3. АРХИТЕКТУРА

Жоба үш қабаттан тұрады:

1. Data Layer
2. Domain Layer
3. Presentation Layer

## 3.1. Data Layer

Негізгі компоненттер:
- `HabitEntity`
- `HabitDao`
- `HabitLogEntity`
- `HabitLogDao`
- `AppDatabase`
- `Converters`
- `HabitMapper`
- `HabitLogMapper`
- `HabitRepositoryImpl`
- `HabitLogRepositoryImpl`

Database:
- Room Database
- Version 2
- `habit_logs` кестесі
- `MIGRATION_1_2`
- Habit пен HabitLog арасында One-to-Many байланыс
- Habit жойылғанда оның HabitLog жазбалары да CASCADE арқылы жойылады

## 3.2. Domain Layer

Модельдер:
- `Habit`
- `HabitLog`

Repository интерфейстері:
- `HabitRepository`
- `HabitLogRepository`

Use Cases:
- `GetAllHabitsUseCase`
- `AddHabitUseCase`
- `UpdateHabitUseCase`
- `DeleteHabitUseCase`
- `CompleteHabitUseCase`
- `GetHabitHistoryUseCase`

Domain қабаты Android Framework және Room-ға тәуелді емес.

## 3.3. Presentation Layer

Негізгі компоненттер:
- `HabitViewModel`
- `HabitUiState`
- `HabitUiEvent`
- `MainActivity`
- `HabitNavHost`
- `HomeScreen`
- `HabitCard`
- `AddEditHabitScreen`
- `HabitTrackerTheme`

ViewModel UI-ге StateFlow арқылы күй береді. UI оқиғалары SharedFlow арқылы беріледі.

# 4. ДЕРЕКТЕР МОДЕЛІ

## Habit

```kotlin
data class Habit(
    val id: Long = 0,
    val title: String,
    val description: String,
    val targetDays: List<String>,
    val createdAt: Long,
    val isCompleted: Boolean = false
)
```

`targetDays` толық қазақша апта күндері түрінде сақталады:

- Дүйсенбі
- Сейсенбі
- Сәрсенбі
- Бейсенбі
- Жұма
- Сенбі
- Жексенбі

## HabitLog

```kotlin
data class HabitLog(
    val id: Long = 0,
    val habitId: Long,
    val date: String,
    val completedCount: Int = 0,
    val isCompleted: Boolean = false
)
```

Күн форматы: `yyyy-MM-dd`.

**Маңызды:** күнделікті орындалу тарихы `HabitLog` арқылы сақталады. `Habit.isCompleted` бүкіл тарихтың орнына қолданылмайды.

# 5. АЯҚТАЛҒАН КЕЗЕҢДЕР

## Phase 1 — Project Planning

Аяқталды.

## Phase 2 — Data Layer

Аяқталды және тест нәтижелері пайдаланушы тарапынан расталған.

## Phase 3 — Domain Layer

Аяқталды. Use Case Unit Tests орындалған.

## Phase 4 — Dependency Injection

Аяқталды. Hilt конфигурациясы жасалған және Build сәтті өткен.

## Phase 5 — Presentation Layer

Аяқталды. `HabitViewModel` және UI State дайын. Пайдаланушы 9 ViewModel Unit Test сәтті өткенін растаған.

# 6. ҚАЗІРГІ UI ЖАҒДАЙЫ

GitHub-та бар және пайдаланушы жұмыс істейтінін растаған негізгі UI:

- Home Screen
- Habit Card
- Add Habit Screen
- Edit Habit Screen
- Delete Confirmation Dialog
- Form Validation
- Navigation Compose
- MainActivity интеграциясы

Соңғы тексерілген UI commit:

`ac6355598fb61599939801f3f26d8f6eec258400`

# 7. ҚАЗІРГІ ЖҰМЫС — ANALYTICS DASHBOARD

Phase 6 ішіндегі келесі топтама:

- `AnalyticsSummary`
- `CalculateAnalyticsUseCase`
- `AnalyticsUiState`
- `AnalyticsViewModel`
- `AnalyticsScreen`
- Home Screen-нен Analytics Screen-ге навигация
- Current Streak
- Best Streak
- Completion Rate
- Weekly Statistics
- Analytics Unit Tests

Есептеу қағидалары:

1. Current Streak әр әдет бойынша жеке есептеледі.
2. Best Streak әр әдеттің бүкіл тарихынан есептеледі.
3. Жоспарда жоқ күндер streak-ті үзбейді.
4. Completion Rate осы аптадағы өткен жоспарлы күндер бойынша есептеледі.
5. Болашақ күндер Completion Rate-ке кірмейді.
6. Dashboard-та әр көрсеткіш бойынша әдеттер арасындағы ең жоғары streak көрсетіледі.
7. Статистика `HabitLog` тарихына негізделеді.

Бұл топтаманың Build және Test нәтижесі расталғанша Phase 6 аяқталды деп есептелмейді.

# 8. ROADMAP

## Phase 6 — UI Development
Analytics Dashboard және негізгі UI функционалдарын аяқтау.

## Phase 7 — Notifications
- WorkManager
- ReminderWorker
- Notification Channel
- Notification Permission
- Reminder Scheduling
- Notification Actions
- Reminder Cancellation

## Phase 8 — Extended Analytics
- Monthly Statistics
- Monthly Completion Rate
- Calendar
- Heatmap
- Habit бойынша жеке статистика
- Extended Analytics Tests

## Phase 9 — Testing & Release
- Unit Tests
- Integration Tests
- UI Tests
- Database Tests
- Migration Tests
- Error Handling
- Performance
- App Icon
- Release APK
- AAB
- Final Documentation

# 9. ЖҰМЫС ЕРЕЖЕЛЕРІ

- Негізгі нұсқаулық: `app/src/main/keepRules/PROJECT_INSTRUCTIONS.md`.
- Прогресс: `app/src/main/keepRules/PROGRESS.md`.
- Жоба контексті: `app/src/main/keepRules/PROJECT_CONTEXT.md`.
- Кодты GitHub репозиторийінен тексеру.
- Пайдаланушыдан кодты чатқа жіберуді сұрамау.
- `ALL_CODE_FILES.md` болмауы жұмысқа кедергі емес; нақты код GitHub-тан оқылады.
- Қолданыстағы файлдар тексерілмей тұрып соқыр түрде ауыстырылмайды.
- Пайдаланушы код жазуға міндетті емес; AI толық код пен нақты файл жолдарын ұсынады.
- Пайдаланушы жаңартылған жоба құжаттарын өзі ауыстырады.
- Әр логикалық өзгерістен кейін Build/Test жүргізіледі.
- Тек расталған нәтижелер аяқталды деп белгіленеді.
- Әр аяқталған логикалық қадамға жеке Git commit жасалады.

# 10. КЕЛЕСІ ӘРЕКЕТ

1. Analytics топтамасының файлдарын жобаға енгізу.
2. `testDebugUnitTest` орындау.
3. `assembleDebug` орындау.
4. Analytics UI мен есептеу нәтижелерін қолмен тексеру.
5. Нәтижені растау.
6. `PROGRESS.md` жаңарту.
7. Commit жасау.
8. Notifications кезеңіне көшу.