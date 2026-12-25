# Canopy — Native Kotlin App · Lane Contract (Lane A, authoritative)

Project: `kotlin-app/` · package `com.krish.canopy` · app name **Canopy** ·
minSdk 26, compile/target 34 · **offline, NO `INTERNET` permission** (never add it).
Stack pinned: Gradle wrapper 8.7, AGP 8.5.2, Kotlin 2.0.20, KSP 2.0.20-1.0.25,
Compose BOM 2024.09.00, material3, material-icons-extended, activity-compose 1.9.2,
lifecycle 2.8.4, Room 2.6.1, WorkManager 2.9.0, coroutines 1.8.1, junit 4.13.2.
(Lane A also pinned `androidx.core:core-ktx:1.13.1` + activity-ktx 1.9.2 +
lifecycle-viewmodel-ktx/runtime-ktx 2.8.4 explicitly — same train, needed by
notifications/ViewModel; do not add other deps without coordinator OK.)

## Packages / ownership

- `com.krish.canopy` — MainActivity (Lane A)
- `com.krish.canopy.data` — AppState etc + CanopyRepository (Lane B)
- `com.krish.canopy.domain` — Logic (Lane B)
- `com.krish.canopy.ui` — Routes, AppViewModel, CanopyApp shell (Lane A)
- `com.krish.canopy.ui.theme` — Canopy theme (Lane A)
- `com.krish.canopy.ui.components` — shared components (Lane A)
- `com.krish.canopy.ui.screens` — screens (Lanes C + D)
- `com.krish.canopy.widget` — CanopyWidgetProvider (Lane E)
- `com.krish.canopy.tile` — SosTileService (Lane E)
- `com.krish.canopy.notify` — ReminderScheduler, ReminderReceiver, BootReceiver (Lane E)

Do not edit another lane's files. Lane A owns: all Gradle files,
`AndroidManifest.xml`, `MainActivity.kt`, `ui/theme/*`, `ui/components/*`,
`ui/Routes.kt`, `ui/AppViewModel.kt`, `ui/CanopyApp.kt`, `res/values/*`,
launcher icon drawables/mipmaps, `res/drawable/ic_tile_sos.xml`, this file.
Lane E owns `res/layout/widget_canopy.xml` + `res/xml/canopy_widget_info.xml`
(manifest already references `@xml/canopy_widget_info`).

## Data contract (Lane B: `data/AppState.kt` etc)

```kotlin
data class AppState(
    profile: Profile,
    checkIns: List<CheckIn>,
    sosSessions: List<SosSession>,
    journal: List<JournalEntry>,
    completedExercises: Set<String>,        // key "yyyy-MM-dd:id"
    completedLessons: Set<String>,
    worksheetAnswers: Map<String, String>,
    completedSessions: Set<String>,
    downloadedCourses: Set<String>,
    favouriteAffirmations: Set<String>,
    blockerItems: List<BlockerItem>,
    premiumUnlocked: Boolean,
    pinHash: String?,
    reminders: Reminders,
    content: ContentPack,
    onboarded: Boolean,
)
data class Profile(name: String, startDateEpochDay: Long, reasons: List<String>,
    letter: String, quizScore: Int, pattern: String, mindPoints: Int)
data class CheckIn(dateEpochDay: Long, mood: Int, emotions: List<String>,
    tempted: Boolean, whenLabel: String, whyLabel: String, note: String)
data class SosSession(id: String, timestampMillis: Long, trigger: String,
    intensityBefore: Int, intensityAfter: Int, outcome: String, durationSec: Int)
    // outcome: "rode_out" | "struggling" | "slipped"
data class JournalEntry(id: String, timestampMillis: Long, title: String,
    body: String, kind: String)            // kind: "journal" | "letter"
data class BlockerItem(id: String, label: String, kind: String,
    allowed: Boolean, enabled: Boolean)    // kind: "keyword" | "app" | "site"
data class Reminders(morningEnabled: Boolean, morningHour: Int, morningMinute: Int,
    eveningEnabled: Boolean, eveningHour: Int, eveningMinute: Int)
data class ContentPack(exercises: List<Exercise>, affirmations: List<Affirmation>,
    lessons: List<Lesson>, worksheets: List<Worksheet>, courses: List<Course>,
    ebookChapters: List<Lesson>)
data class Exercise(id: String, title: String, category: String, minutes: Int,
    premium: Boolean, body: String, provenance: String)
data class Affirmation(id: String, text: String, category: String,
    premium: Boolean, provenance: String)
data class Lesson(id: String, title: String, category: String, minutes: Int,
    premium: Boolean, body: String, provenance: String)
data class Worksheet(id: String, title: String, category: String, minutes: Int,
    premium: Boolean, prompts: List<String>, provenance: String)
data class Course(id: String, title: String, subtitle: String, premium: Boolean,
    provenance: String, sessions: List<CourseSession>)
data class CourseSession(id: String, title: String, minutes: Int, body: String)
```

All fields in the order above; Lane A `AppViewModel` uses named `copy(...)`
so defaults (if Lane B adds any) must not change field names/types.

## Repository contract (Lane B: `data/CanopyRepository.kt`)

```kotlin
class CanopyRepository /* constructor is Lane B's choice */ {
    val state: StateFlow<AppState>
    suspend fun update(transform: (AppState) -> AppState)
    suspend fun seedDemo()
    suspend fun deleteAll()
    fun exportJson(state: AppState): String
    suspend fun importJson(json: String): Boolean
    companion object { fun create(context: Context): CanopyRepository }
}
```

`state.value` must be a valid (possibly default/empty-content) `AppState`
immediately on creation — the shell renders before any async load finishes.
`seedDemo()` must set `onboarded = true`. `deleteAll()` resets to a fresh
non-onboarded state (content pack re-seeded).

## Logic contract (Lane B: `domain/Logic.kt`, pure, no Android imports)

```kotlin
object Logic {
    fun streakDays(startEpochDay: Long, todayEpochDay: Long): Int
    fun treeStage(streakDays: Int, sosWins: Int): Int          // 0..5
    fun treeGrowth(streakDays: Int, sosWins: Int): Float       // 0f..1f
    fun quizScore(answers: List<Int>): Int
    fun quizPattern(answers: List<Int>): String
    fun rewiredDims(state: AppState, todayEpochDay: Long): List<Pair<String, Int>> // 5 dims, 0..100
    fun rewiredOverall(state: AppState, todayEpochDay: Long): Int                  // 0..100
    fun sosWinRate(sessions: List<SosSession>): Int            // 0..100
    fun avgIntensityDrop(sessions: List<SosSession>): Pair<Double, Double> // (before, after)
    fun topTrigger(sessions: List<SosSession>): String?
    fun milestones(streakDays: Int): List<Pair<Int, Boolean>>  // (day, earned)
    fun hashPin(pin: String): String
    fun verifyPin(pin: String, hash: String): Boolean
    fun affirmationOfDay(content: ContentPack, todayEpochDay: Long): Affirmation?
    fun exercisesForToday(content: ContentPack, todayEpochDay: Long): List<Exercise>
}
```

## ViewModel contract (Lane A: `ui/AppViewModel.kt`)

`AppViewModel : AndroidViewModel`, `val state: StateFlow<AppState>` from repo.
All mutators are fire-and-forget `viewModelScope` wrappers (screens never suspend):

```kotlin
fun completeOnboarding(name: String, reasons: List<String>, letter: String, answers: List<Int>)
fun skipOnboardingDemo()                       // = seedDemo()
fun seedDemo()
fun toggleExercise(id: String)                 // key = today "yyyy-MM-dd:id"; ±10 mind points
fun saveCheckIn(checkIn: CheckIn)              // replaces same-date entry; +10 pts if new date
fun recordSos(session: SosSession)             // upsert by id; +25 pts if rode_out (new only)
fun slipReset()                                // startDate = today; points/wins kept (no shame)
fun toggleLesson(id: String)                   // ±15 mind points
fun saveWorksheet(id: String, answers: String) // worksheetAnswers[id] = answers
fun toggleCourseDownload(id: String)
fun completeSession(id: String)                // adds to completedSessions; +15 pts if new
fun toggleFavouriteAffirmation(id: String)
fun upsertJournal(entry: JournalEntry)
fun deleteJournal(id: String)
fun addBlocker(label: String, kind: String, allowed: Boolean) // UUID id, enabled=true
fun removeBlocker(id: String)
fun toggleBlocker(id: String)                  // flips enabled
fun setPremiumDemo(unlocked: Boolean)
fun setPin(pin: String?)                       // null clears; else Logic.hashPin
fun verifyPin(pin: String): Boolean            // synchronous, vs current state.pinHash
fun updateProfile(name: String, reasons: List<String>, letter: String, startEpochDay: Long)
fun setReminders(reminders: Reminders)         // persists + ReminderScheduler.schedule(ctx, reminders)
fun deleteAll()
fun exportJson(): String                       // synchronous, current state
fun importJson(json: String, onResult: (Boolean) -> Unit)
```

Mind-point deltas above are Lane A's choice; screens just call the mutators.

## Routes contract (Lane A: `ui/Routes.kt`)

```kotlin
sealed interface Route {
    data object Onboarding; data object Today; data object Learn
    data object Tools; data object Progress; data object Profile
    data object Sos; data object CheckIn; data object Paywall
    data object Blocker; data object Journal; data object Breathing
    data object Affirmations; data object Fitness; data object Ebook
    data class LessonDetail(val id: String)
    data class WorksheetDetail(val id: String)
    data class CourseDetail(val id: String)
    data class SessionPlayer(val courseId: String, val sessionId: String)
}
enum class Tab { Today, Learn, Tools, Progress, Profile }
```

Shell behaviour (Lane A `CanopyApp`): manual route stack; navigating to a tab
route resets the stack to that tab; other routes push; system back pops.
Bottom tabs + pinned amber SOS button show **only on the 5 tab routes**.
Onboarding gate: `!state.onboarded` → OnboardingScreen (no tabs/SOS bar).
PIN gate: `state.pinHash != null` → PIN pad before anything else, **except**
Route.Sos (SOS is never locked; backing out of a deep-linked SOS returns to
the PIN gate). Setting a PIN locks immediately, so the user confirms it works. Deep links: `MainActivity` intent extra `"route"` (initial launch +
`onNewIntent`): `"sos"` opens Route.Sos, `"checkin"` opens Route.CheckIn,
each pushed on top of the stack.

## Screen contract

Lane C — `ui/screens/OnboardingTodaySos.kt`:
```kotlin
@Composable fun OnboardingScreen(vm: AppViewModel, nav: (Route) -> Unit)
@Composable fun TodayScreen(vm: AppViewModel, nav: (Route) -> Unit)
@Composable fun SosScreen(vm: AppViewModel, nav: (Route) -> Unit, back: () -> Unit)
@Composable fun CheckInScreen(vm: AppViewModel, nav: (Route) -> Unit, back: () -> Unit)
```
Lane D — `ui/screens/LearnTools.kt`:
```kotlin
@Composable fun LearnScreen(vm: AppViewModel, nav: (Route) -> Unit)
@Composable fun LessonDetailScreen(vm: AppViewModel, id: String, nav: (Route) -> Unit, back: () -> Unit)
@Composable fun WorksheetScreen(vm: AppViewModel, id: String, back: () -> Unit)
@Composable fun CourseDetailScreen(vm: AppViewModel, id: String, nav: (Route) -> Unit, back: () -> Unit)
@Composable fun SessionPlayerScreen(vm: AppViewModel, courseId: String, sessionId: String, back: () -> Unit)
@Composable fun EbookScreen(vm: AppViewModel, back: () -> Unit)
@Composable fun ToolsScreen(vm: AppViewModel, nav: (Route) -> Unit)
@Composable fun BreathingScreen(vm: AppViewModel, back: () -> Unit)
@Composable fun AffirmationsScreen(vm: AppViewModel, back: () -> Unit)
@Composable fun FitnessScreen(vm: AppViewModel, back: () -> Unit)
@Composable fun BlockerScreen(vm: AppViewModel, back: () -> Unit)
@Composable fun JournalScreen(vm: AppViewModel, back: () -> Unit)
```
Lane D — `ui/screens/ProgressPaywallProfile.kt`:
```kotlin
@Composable fun ProgressScreen(vm: AppViewModel, nav: (Route) -> Unit)
@Composable fun PaywallScreen(vm: AppViewModel, back: () -> Unit)
@Composable fun ProfileScreen(vm: AppViewModel, nav: (Route) -> Unit, back: () -> Unit)
```
Screens collect state themselves: `val state by vm.state.collectAsState()`.
Tab screens get no `back` (shell owns tabs/SOS/back). After onboarding
completes, call `nav(Route.Today)`. Premium gates: if content is premium and
`!state.premiumUnlocked`, route to `Route.Paywall` (where `nav` is available).

## Lane E contract (manifest entries already added by Lane A)

```kotlin
// widget/CanopyWidgetProvider.kt — AppWidgetProvider, RemoteViews:
//   streak + tree stage; SOS tap opens MainActivity with extra "route"="sos".
//   Layout res/layout/widget_canopy.xml, info res/xml/canopy_widget_info.xml (Lane E owns both).
class CanopyWidgetProvider : AppWidgetProvider()
// tile/SosTileService.kt — TileService; tap opens MainActivity route=sos.
//   Manifest: exported, permission BIND_QUICK_SETTINGS_TILE, QS_TILE intent,
//   label "SOS — Ride the urge", icon @drawable/ic_tile_sos (Lane A vector).
class SosTileService : TileService()
// notify/ReminderScheduler.kt
object ReminderScheduler { fun schedule(context: Context, reminders: Reminders) }
class ReminderReceiver : BroadcastReceiver()   // exported=false in manifest
class BootReceiver : BroadcastReceiver()       // BOOT_COMPLETED; re-schedule from stored reminders
```
Reminders use WorkManager (no exact alarms). Permissions in manifest:
`POST_NOTIFICATIONS`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED`. Nothing else.
Widget/tile SOS intents: `Intent(context, MainActivity::class.java)
.putExtra("route", "sos")` with `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TOP`.

## Theme + shared components (Lane A, for Lanes C/D)

Canopy tokens (`ui/theme/Color.kt`): `Forest #0B2E2A`, `ForestDeep #061D1A`,
`Teal800 #12423B`, `Teal700 #17544A`, `Teal600 #1E6B5C`, `Teal300 #7FB8A6`,
`Teal100 #DCEBE2`, `Teal50 #EDF4EE`, `Amber #E8A33D`, `AmberStrong #D98E26`,
`AmberDeep #B26F14`, `AmberSoft #FBEED3`, `AmberPale #FDF6E3`,
`Cream #FAF6EE`, `CreamDeep #F3EBDB`, `SurfaceWarm #FFFDF8`, `Ink #14231F`,
`Ink2 #2C3E38`, `Muted #4F615A`, `Faint #71837B`, `OnDark #FAF6EE`,
`OnDarkMuted #C4D6CB`, `BorderWarm #E4DCC9`, `Leaf #3E9B5F`,
`Success #1E7A4C`, `SuccessSoft #E2F2E7`, `DangerSoft #9C3D2E`.
`CanopyTheme` is light-locked v1 (cream surfaces, forest heroes inside
screens); Material3 colorScheme maps primary=Forest, secondary=AmberDeep,
tertiary=Leaf, background=Cream, surface=SurfaceWarm. Shapes: cards 24dp.
Amber buttons carry **forest text, never white**. No shame/red-alert styling.

`ui/components` API (all `@Composable`, package `com.krish.canopy.ui.components`):
```kotlin
fun LifeTree(stage: Int, modifier: Modifier = Modifier, growth: Float = 1f)
    // Canvas tree, stage 0=sprout … 5=full bloom w/ amber fruit. Deterministic.
fun lifeTreeStageName(stage: Int): String   // "Seedling"…"Full bloom"
fun CanopyCard(modifier: Modifier = Modifier, dark: Boolean = false,
               onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit)
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
                  enabled: Boolean = true, icon: ImageVector? = null)  // amber pill, forest text
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
                    enabled: Boolean = true)                            // ghost pill
fun SectionTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null,
                 actionLabel: String? = null, onAction: (() -> Unit)? = null)
fun ChipRow(options: List<String>, selected: String?, onSelect: (String) -> Unit,
            modifier: Modifier = Modifier)                              // single-select, wraps
fun ChipRow(options: List<String>, selected: Set<String>, onSelect: (String) -> Unit,
            modifier: Modifier = Modifier)                              // multi-select toggle
fun ProgressRing(progress: Float, modifier: Modifier = Modifier,  // 0f..1f
                 label: String? = null, sublabel: String? = null, onDark: Boolean = false)
fun EmptyState(title: String, message: String, modifier: Modifier = Modifier,
               icon: ImageVector? = null, actionLabel: String? = null,
               onAction: (() -> Unit)? = null)
fun ScreenHeader(title: String, modifier: Modifier = Modifier, subtitle: String? = null,
                 onBack: (() -> Unit)? = null, onDark: Boolean = false)
fun CanopyBadge(text: String, modifier: Modifier = Modifier, premium: Boolean = false)
```

## Build

`JAVA_HOME=~/workspace/tools/android_decompile/jdk17` (Temurin 17; no java on PATH).
SDK at `~/workspace/tools/android-sdk` (cmdline-tools 12.0, platform-tools,
platforms;android-34, build-tools;34.0.0, licenses accepted; see
`local.properties` — regenerate if the SDK moves, machine-local).
`./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`.
Wrapper: `gradle/wrapper/gradle-wrapper.properties` pins Gradle 8.7;
`gradle-wrapper.jar` is the stock bootstrap extracted from the Gradle 8.9
distribution (daemon socket comm was flaky under swarm memory pressure, so
`gradle wrapper` generation was done manually; `gradlew`/`gradlew.bat` are
equivalent launchers invoking `org.gradle.wrapper.GradleWrapperMain`).
Gradle 8.7 binary also at `~/workspace/tools/gradle-8.7/bin/gradle`.

This VM's egress proxy breaks Java TLS (curl works, sdkmanager/Gradle hang).
Working recipe: local MITM proxy `~/workspace/tools/mitm/mitm-proxy.py`
(127.0.0.1:13129, truststore `~/workspace/tools/mitm/truststore.jks`,
password `changeit`) + `GRADLE_USER_HOME=~/workspace/tools/gradle-user-home`
(its `gradle.properties` sets proxy 127.0.0.1:13129 + that truststore +
long HTTP timeouts) + `JAVA_TOOL_OPTIONS` with the same truststore and
`-Djava.net.preferIPv4Stack=true` (daemon comm fails without it), proxy env
vars unset. sdkmanager instead needs `--proxy=http
--proxy_host=fd8b:4f84:7d32:99::1 --proxy_port=3128` (IPv6 literal) +
truststore `~/workspace/tools/java-truststore.jks` (JDK cacerts + egress CA).
Dependency downloads through the MITM are slow/flaky — retries accumulate
cache in `gradle-user-home/caches` (~167 MB after Lane A attempts).
