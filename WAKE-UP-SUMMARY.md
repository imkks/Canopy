# ☀️ Wake-up summary — Canopy native Kotlin app

Krish, you chose **native Kotlin** (over Flutter) with UI/UX as the USP,
then went to sleep. The swarm built it: a complete, offline,
Jetpack Compose Canopy app — Brainbuddy substance × QuitBuddy skeleton,
Canopy design system from Stitch, **no account, no AI, no community,
no server, not even an INTERNET permission**. Nothing was sent to
anyone.

- **APK:** `app-debug.apk` (also `app/build/outputs/apk/debug/app-debug.apk`) — 17,107,259 bytes (~16.3 MiB), SHA-256 `0c426ea15a5ac8e7038d00851f15097b0096f30e637ce23e391b0ee198681533`, BUILD SUCCESSFUL assembleDebug
- **Unit tests:** 35/35 LogicTest pass (run via JUnitCore on compiled classes; Gradle test executor hit an infra NPE in this sandbox — rerun `./gradlew testDebugUnitTest` on a normal machine)

## Install on your S23 (2 minutes)

**Easiest:** copy `app-debug.apk` to the phone (USB / WhatsApp-to-self /
Drive), tap it, allow "install unknown apps" for your file manager if
asked, Install → Open.

**Or via cable** from this machine:

```bash
cd ~/workspace/apk-decompile/quitbuddy-offline/kotlin-app
export JAVA_HOME=~/workspace/tools/android_decompile/jdk17
./gradlew installDebug
```

It's a debug build (placeholder name **Canopy**, package
`com.krish.canopy`) — fine for your phone, not a Play release yet.

## Try these first

1. **Onboarding** — 8-question quiz → your pattern + tree planted →
   **Continue free** (paywall never blocks the core).
2. **Today** — Life Tree hero, streak, affirmation, today's exercises
   (complete one, watch mind points), big amber **SOS** pinned below
   the tabs.
3. **SOS — Ride the urge** — intensity/trigger → breathing pacer →
   your reasons/letter → one small action → outcome. Also try the
   supportive slip reset: tree and wins are kept, no shame.
4. **Evening check-in** — mood, emotions, tempted why/when.
5. **Learn / Tools** — lessons, CBT worksheets, 3 courses (guided
   text+timer for now), breathing, journal/letters, affirmations,
   fitness, blocker (honest status, no fake enforcement).
6. **Progress** — tree stage, rewired % across 5 dimensions, calendar,
   milestones, insights (SOS win rate, intensity drop, top trigger).
7. **Widget** — long-press home screen → Widgets → Canopy. Shows
   Day N + tree stage; the SOS button jumps straight into the flow.
8. **Quick Settings tile** — swipe down twice → edit (pencil) → add
   **"SOS — Ride the urge"**. One tap from anywhere, even locked.
9. **Reminders** — Profile → morning/evening check-in times; allow
   notifications when asked. Local only, survives reboot.
10. **Profile** — PIN lock (SOS stays reachable even when locked),
    export/import/delete your data, demo premium toggle to see the
    free-vs-premium split. Everything important is free; premium is
    depth only, and no prices are invented anywhere.

Seed content is 100% original (20 exercises, 32 affirmations,
12 lessons, 6 worksheets, 3 courses, ebook chapters) in
`app/src/main/assets/content.json` — your Brainbuddy/QuitBuddy exports
plug into that one file's schema (see README).

## Decisions made for you (change any)

- Hero variants = Stitch recommendations: Today **Editorial
  Sanctuary**, SOS **Grounded Horizon**, Paywall **Centered Canopy** —
  still your taste call to eyeball in Stitch.
- Free core generous (SOS/streak/tree/check-in/blocker basics/journal/
  starter Learn/breathing/export); premium = depth only.
- Quiz 8 questions (Stitch shows 18; your export can extend it).
- Courses = guided text+timer, honestly labelled, until audio lands.
- Blocker = list/lock/honest status; VPN enforcement is V1 (Play
  policy review needed), accessibility layer needs Brainbuddy source.
- Reminders via WorkManager: inexact by minutes, no exact-alarm
  permission, no server. PIN is a hashed privacy screen, not
  encryption — said honestly in the README.
- App name **Canopy** and package `com.krish.canopy` are placeholders;
  README has the rename steps. Package identity decides payer
  migration, so pick before Play upload.

## Exact next steps

1. **You:** install on the S23, run the try-first list, eyeball the
   Stitch hero picks, confirm name/package/taste calls.
2. **You:** send the server exports (`../SERVER-DATA-REQUEST.md`
   §§1–25) — biggest unlocks: course audio, full Learn, blocker lists,
   payer census.
3. **Me/team:** content-pack swap → Play Billing + migration →
   blocker V1 → languages → store listing with the 5-screenshot story
   from `../STITCH-DESIGN.md`.

Sleep well earned, Krish. 🌿
