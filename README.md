# Canopy — native Kotlin (offline Brainbuddy × QuitBuddy power pack)

## v2 features build (2026-12-25) — paywall OFF, content last

Krish direction: features + design first, server content/export last.
**Paywall is completely disabled**: every lesson/course/exercise/insight
is open, no demo unlock, paywall route unreachable (info screen only),
state force-unlocked even for v1 installs. Dummy/placeholder content is
labelled in-app. Still **no INTERNET permission** (verified in APK).

What changed in v2:
- **Design de-slop**: flat cream/ink, one forest hero per screen max, no
  gradients/glass/emoji (grep-verified), serif display numerals, 16dp
  cards, Material icons only, dark mode added (theme + components;
  screen palettes still mostly light), structured LifeTree redraw.
- **Onboarding 18Q** (3 sections, back/edit, skip/demo) -> plan result
  reflecting answers: pattern, 4 dimension bars, trigger profile,
  danger window, reasons + victory letter, tree planted. Danger window
  maps onto reminder slots where possible (afternoon has no slot yet).
- **Adaptive Today**: next-action line (danger-window aware), plan cards
  from quiz pattern + yesterday check-in, tomorrow hook, earned streak
  freeze (1 per 3 SOS wins / 250 mind points, max 3), supportive
  relapse reset (freeze or Day 1, history kept either way).
- **SOS**: ambient placeholder tone toggle, post-SOS reflection saved to
  journal, intensity trend chart; widget/QS tile/notification SOS action.
- **Audio engine** (`audio/`): singleton player, play/pause/seek/speed/
  sleep timer, MediaPlayer backend ready for real files + on-device
  synth dummy tones (labelled), mediaPlayback foreground service.
- **Blocker enforcement** (`blocker/`): local DNS-only VpnService,
  NXDOMAIN for blocked domains/keywords, allow-list wins, schedule
  windows, PIN/timer lock, honest does/doesn't copy, Private DNS
  guidance, preflight warning. NOT device-verified: allowed-domain
  forwarding uses DnsResolver.rawQuery without INTERNET permission —
  may fail on some devices (then SERVFAIL fast-fail + warning dialog).
  Play declarations required: VpnService (core, local-only) and
  mediaPlayback FGS. No accessibility service.
- **Journal depth**: 14 placeholder prompts, search, filters, victory
  letter resurfacing, share export.
- **Progress**: weekly checkup (why/when, one-tap plan adaptation),
  rewired % with metaphor disclaimer, 35-day heatmap, mood + SOS
  intensity charts, milestones + celebration, local metrics + share.
- **Reminders**: concrete rotating copy, SOS notification action.
- Version 2.0-features (versionCode 2). Tests: 43/43
  (35 LogicTest + 8 DnsPacketTest) via Gradle testDebugUnitTest.

Dummy/placeholder list: seed content.json (unchanged), synth audio
tones, SOS ambient tone, journal prompts, quiz copy. Real content
arrives with the server export (last step, by design).

---

Canopy is the fresh, offline-first Android version of the Brainbuddy ×
QuitBuddy idea: Brainbuddy's substance (Life Tree, exercises, courses,
journal/letters, blocker) inside QuitBuddy's clean 5-tab skeleton
(Today / Learn / Tools / Progress / Profile), with **no account, no AI,
no community/team/coach, and no server**. Design source of truth:
`../STITCH-DESIGN.md` (Google Stitch project
`projects/3196527026471354128`, design system "Canopy": forest-teal
`#0B2E2A`, amber `#E8A33D`, cream `#FAF6EE`, Life Tree motif).
Lane contract: `CONTRACT.md` in this folder.

Value-first split, as designed: SOS, streak + Life Tree, check-in,
blocker basics, journal/letters, starter Learn + worksheets, breathing,
export/delete and app lock are **free forever**; premium is depth
(courses, full Learn/ebook, advanced insights). No prices are invented
in-app — the paywall shows shapes only until Play Billing lands.

Package: `com.krish.canopy` · minSdk 26 · compile/targetSdk 35 ·
**no `INTERNET` permission** (deliberate — the app cannot phone home).

## Build

Requirements: JDK 17 and the Android SDK (platform 34, build-tools 34).

```bash
cd kotlin-app
export JAVA_HOME=~/workspace/tools/android_decompile/jdk17   # Temurin 17 on this machine
# local.properties must point at your SDK, e.g.:
#   sdk.dir=/home/hatch/workspace/tools/android-sdk
./gradlew assembleDebug          # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # pure-logic unit tests (JUnit 4)
./gradlew installDebug           # install on a connected device/emulator
```

On another machine: install any JDK 17 (Temurin/Zulu/Oracle), set
`JAVA_HOME` to it, install Android SDK platform 34 + build-tools 34.0.0,
and put `sdk.dir=<your SDK path>` in `local.properties` (machine-local,
never ship it as source of truth). Stack is pinned in
`gradle/libs.versions.toml`: Gradle 8.7, AGP 8.5.2, Kotlin 2.0.20,
Compose BOM 2024.09.00, Room 2.6.1, WorkManager 2.9.0, coroutines 1.8.1.

### Android Studio

Open the `kotlin-app/` folder (not the repo root), let it sync with
JDK 17 (Settings → Build Tools → Gradle → Gradle JDK), pick a device
(API 26+; a physical phone is best for widget/tile/reminder checks),
and Run. Android Studio regenerates `local.properties` for you.

## Architecture

Single-module app, unidirectional state, everything on-device:

```
app/src/main/java/com/krish/canopy/
  MainActivity.kt          entry; handles "route"="sos" deep link (widget/tile)
  data/                    Models.kt (AppState + content models), Room entities,
                           CanopyRepository (StateFlow<AppState>), ContentLoader
  domain/Logic.kt          pure Kotlin, no Android imports — streak, tree,
                           quiz, rewired %, SOS insights, milestones, PIN hash,
                           deterministic daily picks. Unit-tested on the JVM.
  ui/                      Compose shell (manual route stack, 5 tabs + pinned
                           SOS), theme, shared components (LifeTree canvas…)
  ui/screens/              Onboarding/Today/SOS/Check-in, Learn/Tools,
                           Progress/Paywall/Profile
  widget/                  CanopyWidgetProvider (RemoteViews home widget)
  tile/                    SosTileService (Quick Settings tile)
  notify/                  ReminderScheduler + ReminderWorker (WorkManager),
                           ReminderReceiver, BootReceiver
app/src/main/assets/content.json   bundled seed content pack (see below)
app/src/test/              LogicTest (35 tests) + TestFixtures
```

State lives in Room via `CanopyRepository`; the UI collects one
`StateFlow<AppState>`. Content is loaded from assets into
`AppState.content` and is never persisted or exported. Dates are epoch
days (`LocalDate.toEpochDay()`), timestamps epoch millis. SOS outcome
strings are `"rode" | "struggling" | "slipped"` in code
(`Models.kt`/`Logic.kt` — note `CONTRACT.md` says `"rode_out"`; keep
screens/ViewModel aligned to the code until the coordinator picks one).

### Widget, tile, reminders

- **Widget** (`widget/CanopyWidgetProvider`, layout
  `res/layout/widget_canopy.xml`, info `res/xml/canopy_widget_info.xml`):
  shows "Day N" + tree stage, whole widget opens the app, amber SOS
  button opens `MainActivity` with extra `"route"="sos"`. The app
  publishes display values via
  `CanopyWidgetProvider.publish(context, streakDays, stageLabel)`
  (SharedPreferences `canopy_widget`, keys `streak`/`stage`); before
  first publish it falls back to "Day 1 / Seedling".
- **QS tile** (`tile/SosTileService`, label "SOS — Ride the urge"):
  tap → SOS route; unlocks first on a locked device
  (`unlockAndRun`); API 34+ uses the `PendingIntent` overload of
  `startActivityAndCollapse`, older APIs the deprecated Intent overload.
  Users add it via Quick Settings edit mode.
- **Reminders** (`notify/ReminderScheduler.schedule(context, reminders)`):
  WorkManager one-time work delayed to the next morning/evening
  occurrence; `ReminderWorker` posts on channel `canopy_reminders`
  (tap → `"route"="checkin"`) and re-queues tomorrow, so the chain is
  self-perpetuating. Settings mirror to SharedPreferences so
  `BootReceiver` can restore after reboot. No exact alarms (inexact by
  minutes under Doze — fine for a nudge, avoids exact-alarm policy).
  Notification permission is checked before posting; revoking it
  silences posts but keeps the chain alive for re-grant.

Manifest permissions are exactly `POST_NOTIFICATIONS`, `VIBRATE`,
`RECEIVE_BOOT_COMPLETED`. Nothing else. Never add `INTERNET`.

## Feature map vs Stitch

| Stitch screen | In this build |
|---|---|
| 1 Onboarding quiz | 8-question quiz (Stitch shows 18; extend via content), scoring → pattern |
| 2 Plan result | Score/pattern, tree planted, Continue free |
| 3 Today (Editorial Sanctuary pick) | Life Tree hero, streak, affirmation, check-in card, today's exercises, pinned SOS |
| 4–6 SOS (Grounded Horizon pick) | Intensity/trigger → breathing pacer → reasons/letter → action → outcome; supportive slip reset |
| 7 Evening check-in | Mood, emotions, tempted why/when, note |
| 8 Learn library | Search/filter, lessons + reader, worksheets, offline badges |
| 9 Audio course detail | 3 courses (Anxiety/Self-Esteem/Self-Control) as guided text+timer sessions until audio exports land; download-and-keep state |
| 10 Tools hub | Breathing, journal/letters, affirmations, fitness, blocker |
| 11 Blocker | Keyword/app/site lists, allow-list, lock, honest status — **no fake enforcement** (VPN/accessibility enforcement is V1, see Deferred) |
| 12 Journal & letters | CRUD, letter resurfaces in SOS |
| 13 Progress | Life Tree, rewired % (5 dims), calendar, milestones, insights (win rate, intensity drop, top trigger) |
| 14 Paywall (Centered Canopy pick) | Free-vs-premium split, no invented prices, Continue free prominent, demo unlock labelled |
| 15 Profile & settings | Reminders, PIN lock, export/import/delete, language, privacy |
| Gaps list in STITCH-DESIGN.md | Widget + QS tile + reminders now built; relapse flow = supportive reset in SOS; celebration/language-picker/migration screens still open |

## Changing package / app name

1. **applicationId**: `app/build.gradle.kts` → `applicationId` (and
   `namespace` if you also move code). A new applicationId = a new app
   on Play; existing installs won't upgrade into it.
2. **Code package**: rename `com.krish.canopy` directories under
   `app/src/main/java/` and `app/src/test/java/`, update every
   `package`/`import` line (Android Studio: right-click package →
   Refactor → Rename), and the manifest's relative class names keep
   working only if the manifest `package`/namespace matches.
3. **App name**: `res/values/strings.xml` → `app_name` (plus
   `widget_label`, `tile_sos_label`). Launcher icon:
   `res/mipmap-anydpi-v26/ic_launcher*.xml` +
   `res/drawable/ic_launcher_foreground.xml`.
4. Rebuild clean (`./gradlew clean assembleDebug`) and re-add the
   widget/QS tile on test devices — both are bound to the old package.

## Content pack plug-in (`assets/content.json`)

Seed content is 100% original copy. Krish's Brainbuddy/QuitBuddy server
exports replace it by swapping this one file — same schema, stable ids
where possible. Top-level shape (see `data/ContentLoader.kt` /
`data/Models.kt` for the exact parser contract):

```jsonc
{
  "meta": { "version": "1.0.0-seed", "locale": "en", /* … */ },
  "exercises":    [{ "id": "ex-01", "title": "…", "category": "mindfulness",
                     "minutes": 2, "premium": false,
                     "provenance": "seed-original", "body": "…" }],
  "affirmations": [{ "id": "aff-01", "text": "…", "category": "urges",
                     "premium": false, "provenance": "seed-original" }],
  "lessons":      [{ "id": "lesson-01", "title": "…", "category": "…",
                     "minutes": 5, "premium": false,
                     "provenance": "seed-original", "body": "…" }],
  "worksheets":   [{ "id": "ws-01", "title": "…", "category": "…",
                     "minutes": 8, "premium": false, "intro": "…",
                     "prompts": ["…"], "provenance": "seed-original" }],
  "courses":      [{ "id": "course-anxiety", "title": "…", "subtitle": "…",
                     "premium": true, "provenance": "seed-original",
                     "sessions": [{ "id": "…", "title": "…",
                                    "minutes": 8, "body": "…" }] }],
  "ebookChapters":[{ "id": "ebook-01-ch1", "title": "…", "category": "ebook",
                     "minutes": 6, "premium": true,
                     "provenance": "seed-original", "body": "…" }]
}
```

Current bundled counts (`v2` in `assets/content.json` + `assets/audio/gongs/`):
20 exercises, 32 affirmations, 29 lessons (12 original + 17 curated recovery
articles), 7 worksheets, 3 courses, 4 ebook chapters, 39 starter blocked
sites, 5 bodyweight fitness programs (17 exercises), 7 breathing techniques
(with 4 real bundled gong MP3s), and 10 ambient soundscape catalog entries.
Heavy optional media packs (117.87 MB across 74 files: nature soundscapes,
spoken breathing guides, workout video demos, and printable 30-day detox PDF)
are hosted on Cloudflare R2 (`https://canopy-media.evertraillabs.in`) and
downloaded on-demand with SHA-256 verification via `Profile -> Offline media
packs` (see `RESOURCES-INTEGRATION.md`). Daily exercise/affirmation picks
stay deterministic by date with stable IDs. Worksheet answers are keyed
`"<worksheetId>:<promptIndex>"`.

## Play policy notes

- **Health/self-help**: supportive, non-shaming copy; no medical
  claims, no diagnosis. Quiz result is guidance wording ("pattern"),
  never a label. Keep crisis-resources entry in Profile. If Play
  classifies it under Health, the Health apps declaration applies —
  declare no health-data collection (true: local-only, no INTERNET).
- **Data safety**: no data collected or shared; everything stays
  on-device with export/delete in-app. Declare accordingly; the
  no-INTERNET manifest is the proof.
- **Blocker**: v1 is list/lock/honest-status only. A future VPN
  (`VpnService`) or accessibility-based filter triggers Play's VPN /
  AccessibilityService policies (prominent disclosure, declaration
  forms, core-functionality justification) — budget review time and
  never overclaim protection in listing copy.
- **Notifications**: `POST_NOTIFICATIONS` requested in context
  (reminder settings), reminders are user-scheduled local nudges, no
  marketing pushes. No exact alarms, no foreground service.
- **Billing**: paywall currently demo-unlock only. Real subscriptions
  must use Play Billing with prices fetched from Play (never hardcode),
  clear trial/cancel terms, and restore-purchases. Existing
  Brainbuddy/QuitBuddy payer migration needs the payer census first —
  package identity is the hard problem, not the code.
- **PIN**: stored as a SHA-256 hash, never raw. A short PIN is
  brute-forceable offline; it is a privacy screen, not encryption.
  Say so honestly if asked; biometrics/Keystore is the upgrade path.

## Deferred / not in this build

- Play Billing + payer migration (needs census + package decision).
- Blocker enforcement: VPN DNS filtering (V1), optional accessibility
  layer (needs Brainbuddy source port); Private DNS guidance only now.
- Course audio/video packs, full Learn catalogue, ebook/PDF library
  (awaiting server exports — see `../SERVER-DATA-REQUEST.md`).
- Languages beyond English (seed pack is `en`; schema is locale-ready).
- Celebration/stage-up moments, language picker, empty-state polish,
  screenshot verification on a real device.
- Exact-time reminders (WorkManager inexact by design), Wear/TV,
  backup to cloud (export/import JSON is the current story).

## Tests

`./gradlew testDebugUnitTest` — `LogicTest` covers streak, tree
stage/growth bounds and monotonicity, quiz score/pattern, rewired
dims/overall on fresh vs rich state, SOS win rate / intensity drop /
top trigger, milestones, PIN hash/verify, and deterministic daily
affirmation/exercise picks, using fixed-epoch-day fixtures
(`TestFixtures.kt`). UI/widget/tile/reminder behaviour is manual-QA on
device for now.
