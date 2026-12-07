# Habit Tracker

Android платформасына арналған **әдеттерді бақылау қосымшасы**. Пайдаланушы күнделікті әдеттерін қосады, апта күндерін таңдайды, орындалғанын белгілейді, еске салғыш алады және прогресін статистика арқылы көреді.

Жоба университет емтиханына арналған. Негізгі талаптар: тұрақты жұмыс, түсінікті архитектура, қорғауға дайын болу.

| | |
|---|---|
| **Package** | `com.example.habittracker` |
| **Репозиторий** | `Danchik06/HabitTracker` (`master`) |
| **Тіл** | Kotlin |
| **Интерфейс тілі** | Қазақ тілі |

---

## 1. Мүмкіндіктер

- **Әдеттер:** қосу, өңдеу, өшіру (растау диалогымен), форма валидациясы.
- **Орындалу тарихы:** әр күн үшін `HabitLog` жазбасы, «Орындалды» батырмасы.
- **Статистика (Analytics Dashboard):**
  - Current Streak және Best Streak;
  - апталық және айлық Completion Rate;
  - апталық және айлық график;
  - айлық күнтізбе (heatmap);
  - әр әдет бойынша жеке статистика.
- **Еске салғыштар:** таңдалған күндері, таңдалған уақытта (WorkManager + хабарландыру).
- **Таныстыру беті (Onboarding):** XML (`View`) арқылы жасалған бет. Бірінші іске қосуда көрсетіледі, кейін басты беттегі мәзірден қайта ашылады.
- **Мәзір (⋮):** Таныстыру беті, Еске салғыш баптаулары, Қолданбаны бөлісу, Қолданба туралы.

---

## 2. Технологиялар

| Санат | Технология | Нұсқа (`libs.versions.toml` бойынша) |
|---|---|---|
| Тіл | Kotlin | 2.4.10 |
| Build | Android Gradle Plugin / Gradle | 9.4.1 / 9.6.0 |
| UI (негізгі) | Jetpack Compose + Material 3 | BOM 2026.09.00 |
| UI (онбординг) | XML Views + Material Components | material 1.10.0, appcompat 1.6.1 |
| Архитектура | MVVM + Clean Architecture | — |
| Дерекқор | Room (SQLite), KSP | 2.8.5 |
| DI | Hilt | 2.60.1 |
| Асинхрондылық | Coroutines, Flow / StateFlow / SharedFlow | — |
| Фондық жұмыс | WorkManager | 2.12.0 |
| Навигация | Navigation Compose | 2.10.2 |
| Lifecycle | ViewModel, runtime-compose | 2.11.0 |
| Тесттер | JUnit 4, kotlinx-coroutines-test, MockK, AndroidX Test, Compose UI Test | — |

SDK: `minSdk = 24`, `targetSdk = 37`, `compileSdk = 37`.

---

## 3. Архитектура

Жоба үш қабаттан тұрады. Тәуелділік бағыты: **Presentation → Domain ← Data**.

```mermaid
flowchart LR
    UI["Presentation: Compose UI / ViewModel"] --> UC["Domain: Use Cases"]
    UC --> RI["Domain: Repository интерфейстері"]
    RIMPL["Data: Repository реализациясы"] -. іске асырады .-> RI
    RIMPL --> DAO["Data: DAO"]
    DAO --> DB[("Room / SQLite")]
```

| Қабат | Құрамы | Ережесі |
|---|---|---|
| **Data** | Room (`AppDatabase`, DAO, Entity), `Converters`, Mapper, Repository реализациялары, Scheduler, Worker, Notification | Android және Room-ға тәуелді бола алады |
| **Domain** | Модельдер, Repository интерфейстері, Use Cases, аналитика есебі | Android Framework пен Room-ға тәуелді емес |
| **Presentation** | Compose экрандары, ViewModel, UI State, UI Event, Navigation | ViewModel Room-ға тікелей жүгінбейді |

Негізгі қағидалар:
- Entity, Domain Model және UI State бір-бірінен бөлек.
- ViewModel UI-ге күйді `StateFlow` арқылы береді, бір реттік оқиғаларды (Snackbar хабарлары) `SharedFlow` арқылы жібереді.
- Бір реттік операциялардың қателері ViewModel-де ұсталып, пайдаланушыға хабарлама ретінде көрсетіледі. `CancellationException` қайта лақтырылады.

---

## 4. Жоба құрылымы

```text
app/src/main/java/com/example/habittracker/
├── HabitTrackerApp.kt              # @HiltAndroidApp
├── MainActivity.kt                 # Compose кіру нүктесі (@AndroidEntryPoint)
├── OnboardingActivity.kt           # XML таныстыру беті (launcher)
├── data/
│   ├── local/                      # AppDatabase, HabitDao, HabitLogDao, HabitEntity, HabitLogEntity, Converters
│   ├── mapper/                     # HabitMapper, HabitLogMapper
│   ├── repository/                 # HabitRepositoryImpl, HabitLogRepositoryImpl
│   ├── scheduler/                  # ReminderScheduler, ReminderTimeCalculator
│   ├── worker/                     # HabitReminderWorker
│   └── notification/               # ReminderNotificationManager
├── di/                             # DatabaseModule, RepositoryModule, UseCaseModule
├── domain/
│   ├── model/                      # Habit, HabitLog, AnalyticsSummary (+DailyAnalytics, CalendarDayAnalytics), HabitAnalytics
│   ├── repository/                 # HabitRepository, HabitLogRepository
│   └── usecase/                    # GetAllHabits, AddHabit, UpdateHabit, DeleteHabit, CompleteHabit,
│                                   # GetHabitHistory, CalculateAnalytics
└── presentation/
    ├── navigation/                 # HabitNavHost
    ├── state/                      # HabitUiState, HabitUiEvent, AnalyticsUiState
    ├── viewmodel/                  # HabitViewModel, AnalyticsViewModel
    └── ui/
        ├── home/                   # HomeScreen
        ├── habit/                  # AddEditHabitScreen
        ├── analytics/              # AnalyticsScreen
        ├── components/             # HabitCard
        └── theme/                  # HabitTrackerTheme

app/src/main/res/
├── layout/activity_onboarding.xml  # Онбординг макеті
├── drawable/                       # ic_onb_logo, bg_onb_circle, ic_launcher_*
├── raw/intro_video.mp4             # Онбординг бейнесі
└── values/                         # strings.xml, colors.xml, themes.xml

app/src/main/keepRules/             # Жоба құжаттары (PROJECT_INSTRUCTIONS, PROJECT_CONTEXT, PROGRESS)
```

---

## 5. Деректер қоры

Room дерекқоры: `habit_database`, **нұсқа 3**, `exportSchema = false`.

### Кесте `habits`

| Баған | Түрі | Ескерту |
|---|---|---|
| `id` | INTEGER PK, autoincrement | |
| `title` | TEXT | |
| `description` | TEXT | |
| `target_days` | TEXT | Күндер үтір арқылы: `Дүйсенбі,Жұма` |
| `created_at` | INTEGER | Unix миллисекунд |
| `is_completed` | INTEGER | Тарих үшін қолданылмайды |
| `reminder_enabled` | INTEGER | әдепкі `0` |
| `reminder_time` | TEXT | әдепкі `'09:00'` |

### Кесте `habit_logs`

| Баған | Түрі | Ескерту |
|---|---|---|
| `id` | INTEGER PK, autoincrement | |
| `habit_id` | INTEGER FK → `habits.id` | `ON DELETE CASCADE` |
| `date` | TEXT | Формат `yyyy-MM-dd` |
| `completed_count` | INTEGER | |
| `is_completed` | INTEGER | |

`(habit_id, date)` жұбы бірегей (`UNIQUE INDEX`). Бір әдеттің бір күнге тек бір жазбасы болады.

### Миграциялар

| Миграция | Өзгеріс |
|---|---|
| `MIGRATION_1_2` | `habit_logs` кестесі мен бірегей индекс қосылды |
| `MIGRATION_2_3` | `habits`-ке `reminder_enabled`, `reminder_time` бағандары қосылды |

Миграциялар `DatabaseMigrationTest` арқылы тексеріледі (1→3 және 2→3, деректердің сақталуы).

**Маңызды:** `targetDays` толық қазақша апта күндері ретінде сақталады (`Дүйсенбі`, `Сейсенбі`, `Сәрсенбі`, `Бейсенбі`, `Жұма`, `Сенбі`, `Жексенбі`). Аналитика мен еске салғыш осы мәтінмен салыстырады.

---

## 6. Use Cases

| Use Case | Міндеті |
|---|---|
| `GetAllHabitsUseCase` | Барлық әдеттер ағыны (`Flow`) |
| `AddHabitUseCase` | Әдет қосу, жаңа `id` қайтарады |
| `UpdateHabitUseCase` | Әдетті жаңарту |
| `DeleteHabitUseCase` | Әдетті өшіру (логтар CASCADE арқылы өшеді) |
| `CompleteHabitUseCase` | Күні бойынша лог жасау немесе аяқталмаған логты аяқталған ету. Қайта басқанда ештеңе өзгертпейді |
| `GetHabitHistoryUseCase` | Бір әдеттің барлық логтары |
| `CalculateAnalyticsUseCase` | Статистика есебі (таза Kotlin, Android-қа тәуелсіз) |

---

## 7. Статистика есептеу ережелері

1. **Current Streak** әр әдет бойынша жеке есептеледі, экранда әдеттер арасындағы ең жоғары мән көрсетіледі.
2. **Best Streak** әр әдеттің бүкіл тарихынан есептеледі.
3. Жоспарда жоқ күндер streak-ті үзбейді. Жоспарланған күн өткізілсе, серия үзіледі.
4. Әдет тек жасалған күнінен бастап есептеледі (`createdAt` бұрынғы күндер жоспарға кірмейді).
5. **Completion Rate** = орындалған / жоспарланған (бүтін санға дейін төмен қарай дөңгелектенеді). Тек өткен және бүгінгі күндер кіреді, болашақ күндер кірмейді.
6. Апта дүйсенбіден басталады. Күнтізбе де дүйсенбіден басталып, толық апталармен (7-ге еселі ұяшық) толтырылады.
7. Есептеу `HabitLog` тарихына негізделеді. `Habit.isCompleted` тарих орнына қолданылмайды.

---

## 8. Еске салғыштар

Схема:

```text
Әдет қосылды/жаңартылды ──> ReminderScheduler.schedule()
                              └─ ReminderTimeCalculator: келесі уақытқа дейінгі кідіріс
                              └─ WorkManager: OneTimeWork (unique: habit_reminder_<id>)

Уақыты келді ──> HabitReminderWorker.doWork()
                   ├─ ReminderNotificationManager.showReminder()
                   └─ ReminderScheduler.scheduleNextFromWorker()  # келесі күнге қайта жоспарлау
```

- Әр әдеттің жеке бірегей жұмысы бар. Жаңарту кезінде ескісі ауыстырылады (`REPLACE`), әдет өшірілгенде немесе еске салғыш сөндірілгенде жұмыс тоқтатылады.
- Хабарландыру арнасы: `habit_reminders`.
- Android 13+ (API 33) үшін `POST_NOTIFICATIONS` рұқсаты сұралады. Рұқсат болмаса, хабарландыру көрсетілмейді.
- WorkManager нақты уақытты кепілдемейді, хабарландыру бірнеше минутқа кешігуі мүмкін.

---

## 9. UI және навигация

Compose навигациясы (`HabitNavHost`):

| Route | Экран |
|---|---|
| `home` | `HomeScreen`: әдеттер тізімі, мәзір |
| `habit/add` | `AddEditHabitScreen` (жаңа) |
| `habit/edit/{habitId}` | `AddEditHabitScreen` (өңдеу) |
| `analytics` | `AnalyticsScreen` |

Басты беттегі ⋮ мәзірі:

| Тармақ | Әрекет |
|---|---|
| Таныстыру беті | `OnboardingActivity` ашылады (қайту батырмасымен) |
| Еске салғыш баптаулары | Жүйенің қолданба хабарландыру баптаулары |
| Қолданбаны бөлісу | Жүйенің бөлісу терезесі |
| Қолданба туралы | Нұсқа көрсетілетін диалог |

Негізгі түстер (`HabitTrackerTheme`): primary `#386A5A`, background `#F7F8F5`.

---

## 10. Таныстыру беті (Onboarding, XML)

Бет Compose-тан бөлек, классикалық `View` жүйесімен жасалған (`OnboardingActivity` + `activity_onboarding.xml`). `AppCompatActivity` және қолданбаның `Theme.HabitTracker` (Material 3 DayNight) тақырыбы қолданылады.

### Ағын

```text
Бірінші іске қосу ──> OnboardingActivity ──[Бастау]──> MainActivity (Compose)
Келесі іске қосулар ───────────────────────────────> MainActivity
Басты бет ⋮ мәзірі ──> OnboardingActivity (fromHome) ──[Сақтау және қайту / Артқа]──> Басты бет
```

Бірінші іске қосу `SharedPreferences` (`onboarding`) ішіндегі `done` флагы арқылы анықталады.

### Қолданылған элементтер

| Элемент | Қолданылуы |
|---|---|
| `TextView` | Тақырып, сипаттама, секция атаулары |
| `EditText` | Пайдаланушы аты (бос болса қате көрсетіледі) |
| `RadioGroup` + `RadioButton` | Басты мақсатты таңдау (Денсаулық / Оқу / Спорт) |
| `CheckBox` | Еске салғыш (нақты `POST_NOTIFICATIONS` рұқсатымен), шарттармен келісу |
| `ToggleButton` | Таңғы режим |
| `ImageView` | Қолданба логотипі мен белгішесі |
| `VideoView` + `MediaController` | Таныстыру бейнесі (`res/raw/intro_video.mp4`, болмаса тест сілтемесі) |
| `Button` | Ойнату/кідірту, Сақтау, Бастау, Артқа қайту |
| `Toast` | Таңдаулар мен әрекеттерге жылдам кері байланыс |
| `Snackbar` | Сақтау, келісім, рұқсат қатесі, «Болдырмау» әрекеті |

### Сақталатын деректер (`SharedPreferences` `onboarding`)

| Кілт | Мағынасы |
|---|---|
| `done` | Онбординг аяқталды ма |
| `name` | Пайдаланушы аты |
| `goal` | Таңдалған мақсат |
| `notifications` | Еске салғыш белгісі (рұқсат нақты берілген болса ғана қалпына келеді) |
| `terms` | Шарттармен келісім |
| `morning` | Таңғы режим |

Мәндер бет жабылғанда (`onPause`) автоматты түрде сақталады және келесі ашылғанда қалпына келеді.

### Видеоны ауыстыру

`app/src/main/res/raw/intro_video.mp4` файлын ауыстыр (атауы кіші әріппен, `_` рұқсат). Файл болмаса, `OnboardingActivity` тест сілтемесін ойнатады (`INTERNET` рұқсаты керек).

### Иконкаларды ауыстыру

- **Қолданба иконкасы:** `res` → New → Image Asset → Launcher Icons. Foreground — өз суретің, Background — `#386A5A`.
- **Хабарландыру иконкасы:** New → Image Asset → Notification Icons, содан кейін `ReminderNotificationManager`-де `setSmallIcon(...)` мәнін жаңа ресурсқа ауыстыр.
- **Онбординг логотипі:** `res/drawable/ic_onb_logo.xml` файлын ауыстыр немесе `activity_onboarding.xml`-дегі `ivLogo`-ның `android:src` мәнін өзгерт.

---

## 11. Тестілеу

### Unit тесттер (`app/src/test`)

| Класс | Не тексереді |
|---|---|
| `ConvertersTest` | Тізім ↔ мәтін түрлендіру |
| `UseCaseTest` | Use Case-тер (fake репозиторийлермен) |
| `CalculateAnalyticsUseCaseTest` | Апталық/айлық статистика, streak, күнтізбе, әдет бойынша статистика |
| `HabitViewModelTest` | Күй, валидация, қосу/жаңарту/өшіру/орындау, қателер |
| `AnalyticsViewModelTest` | Жүктеу қателері (әдеттер және тарих) |
| `ReminderTimeCalculatorTest` | Еске салу кідірісін есептеу |
| `ExampleUnitTest` | Үлгі тест |

### Instrumented тесттер (`app/src/androidTest`)

| Класс | Не тексереді |
|---|---|
| `HabitDaoTest`, `HabitLogDaoTest` | DAO операциялары, CASCADE |
| `HabitRepositoryImplTest`, `HabitLogRepositoryImplTest` | Репозиторийлер |
| `DatabaseMigrationTest` | Миграциялар 1→3 және 2→3 |
| `HabitScreensTest` | Compose экрандары: Home, Add/Edit, Analytics, қате күйлері, мәзір |
| `ConvertersTest`, `ExampleInstrumentedTest` | Конвертер және CRUD |

Онбординг (XML) беті үшін автоматты тест әзірге жоқ, ол қолмен тексеріледі.

---

## 12. Құрастыру және іске қосу

Талаптар: Android Studio (соңғы тұрақты нұсқа), JDK 17+ (жоба Gradle daemon үшін toolchain 25 пайдаланады), Android SDK 37.

```bash
# Unit тесттер
./gradlew testDebugUnitTest

# Debug APK
./gradlew assembleDebug

# Құрылғыға орнату
./gradlew installDebug

# Instrumented тесттер (құрылғы немесе эмулятор керек)
./gradlew connectedDebugAndroidTest
```

Windows-та `./gradlew` орнына `gradlew.bat` қолданылады.

### Қолмен тексеру сценарийі

1. Таза орнатудан кейін онбординг ашылады. Атын енгізіп, шартпен келісіп «Бастау» басу керек.
2. Басты бетте әдет қосу, өңдеу, орындау, өшіру.
3. Статистика экранында көрсеткіштердің өзгеруін тексеру.
4. Әдетке еске салғыш қосып, хабарландырудың келуін тексеру.
5. ⋮ → Таныстыру беті: мәндер сақталғанын және «Артқа қайту» жұмыс істейтінін тексеру.
6. Онбордингті қайта көрсету үшін: Settings → Apps → Habit Tracker → Storage → Clear data.

---

## 13. Release дайындығы және белгілі тәуекелдер

| Тақырып | Жағдайы |
|---|---|
| `versionCode = 1`, `versionName = "1.0"` | Release алдында қайта қарау керек |
| R8 / `optimization { enable = true }` | `release` build конфигурациясында қосулы, `assembleRelease` арқылы тексеру керек |
| `app/src/main/keepRules/` ішіндегі `.md` файлдар | AGP бұл папкадағы **барлық файлды** R8 ережесі ретінде қосады. `.md` құжаттар release build-ті бұзуы мүмкін. Тексеру: `./gradlew assembleRelease`. Қате шықса, құжаттарды басқа папкаға (мысалы `docs/`) көшіру керек |
| Қолданба иконкасы | Әдепкі Android иконкасы, Image Asset арқылы ауыстыру керек |
| Хабарландыру иконкасы | Қазір `ic_launcher` қолданылады, бір түсті арнайы белгіше ұсынылады |
| Мәтіндер | Compose экрандарында қазақша мәтіндер кодта тікелей жазылған (`strings.xml`-ге шығарылмаған) |
| Онбординг деректері | Атын және мақсатты сақтайды, бірақ басты бет оларды әзірге пайдаланбайды |
| Өнімділік | `AnalyticsViewModel` әр әдетке жеке `Flow` құрады. Әдеттер көп болғанда әсері өлшенуі керек (Phase 9.4) |
| Еске салғыш дәлдігі | WorkManager негізінде, нақты минутқа кепілдік жоқ |

---

## 14. Жұмыс процесі және ережелер

- **Жоба құжаттары:** `app/src/main/keepRules/` (`PROJECT_INSTRUCTIONS.md`, `PROJECT_CONTEXT.md`, `PROGRESS.md`).
- Әр логикалық өзгеріс алдымен Build/Test арқылы тексеріліп, содан кейін commit жасалады.
- Тек расталған нәтиже «аяқталды» деп белгіленеді.
- Commit формат: `feat(scope): ...`, `fix(scope): ...`, `test(scope): ...`, `docs: ...`.

Мысалдар:

```text
feat(onboarding): add XML onboarding screen with media and notifications
fix(onboarding): persist checkbox state and add return button
feat(ui): add reminder settings, share and about actions to home menu
docs: update project documentation
```
