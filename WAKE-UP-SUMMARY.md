# Wake-up summary — Canopy v4 unslop (second cycle)

Krish, you said v3 was "good but lof ai slop". Correct: v3 was clean
but template. v4 is a second full unslop cycle under Damir
Sokolovsky's skill (@heydamir, CC BY 4.0,
https://github.com/heydamir/unslop): fresh signs audit (175 signs v3
left, one line each in UNSLOP-V4-lane-a/b/c/d.md), direction five
lines, nine passes in order, checklist in UNSLOP-AUDIT-V4.md.
Editorial stays default (your pick); Midnight/Dawn switchable.
**Not pushed to GitHub — you approve the feel first.**

## The moat in 3 seconds
Today now opens with the exact countdown — "4 h 12 min to 19:00" —
above the tree and day arc, your contract clause verbatim below it.
Urges happen at hours; Canopy is exact about yours. SOS opens "It is
21:40. How strong is it" inside/outside your hard hours. Onboarding
ends in an hour-titled contract, Tools is organised by the hour you
are in, the widget draws your day arc in miniature with the hard
hours segment wired from your own answers.

## What was still slop in v3
The shell never got the memo ("Welcome back", ExtraBold, "Unlock",
amber pill nav, widget emoji on old forest-teal, themes never
reaching nav/PIN); 99 SemiBold then Medium-everywhere weight
shouting; radius anarchy 4-50dp with Dawn on a second system; green
and amber washes in the chrome; a mirror-pair lollipop tree with
glossy accent fruit; equal-weight lists, chip hubs, chart slop,
"restart the app" empty states, generic notification copy.

## What changed
Weights 400/500 only, SemiBold gone; one radius system (8/12/16,
nested math); outlined 18dp icons, muted, one column; neutral ramps,
one accent only where it means something; tree rebuilt in Canvas
(leaning trunk, unmirrored layered canopy lit from the sun's side,
persimmon fruit only at clean-day milestones, crescent moon,
bracketed danger segment, growth rings); new DayLine for contract/
ledger/blocker/widget; copy in product nouns with references from
your real rows, nothing invented; designed empty states; PIN gate
is a journal page headed "Day N"; two polish passes on hero flows.

## Build
- APK app-debug.apk 17,024,459 bytes, SHA-256
  dd4c4166010ba7cdcab7842309012473e6c395c3a008fbd2a777e71c3938b9e4,
  versionCode 4 / 4.0-unslop, assembleDebug successful.
- Tests 43/43 via Gradle testDebugUnitTest (35 Logic + 8 DnsPacket).
- No INTERNET permission (aapt2 verified). Paywall unreachable
  (grep: no navigation to it), everything open. All features kept.
- Preview boards previews/board-v4-today/sos/onboarding/tools.png
  are PIL design renders, not device screenshots.

## S23 test order
1. Install over v3 (data kept). Today: countdown headline, arc,
   clause, next action before hard hours, Urge now in thumb zone.
2. SOS at a hard hour: "It is HH:MM" opening, breath ring, letter.
3. Onboarding fresh (or clear data): timetable welcome, contract.
4. Tools by hour; Learn continue-before-tonight; Progress rings.
5. Profile -> Appearance: Editorial/Midnight/Dawn reach nav + PIN.
6. PIN lock: "Day N" journal page, SOS still reachable.
7. Widget: streak figure, day arc miniature, hard-hours segment.
8. Blocker: blocked vs allowed sites (DNS forwarding still the
   biggest unverified unknown).

## Honest gaps
Content seed/dummy by your direction, export last. Boards are
renders; device feel is your call. Notification copy cannot name
the hard hour until scheduling passes it. Widget colours are fixed
Editorial (widgets cannot read the in-app theme).

---

# Wake-up summary — Canopy v3 unslop (morning pick)

Krish, v2 was still slop. v3 is a UX rebuild under the real unslop
skill by Damir Sokolovsky (@heydamir), CC BY 4.0:
https://github.com/heydamir/unslop — audit against signs.md, direction
five lines, nine passes in order, checklist. Full audit:
UNSLOP-AUDIT.md + lane audits. No GitHub push — you approve the feel
first.

## Creative rationale — the moat
Competitors count days and sell courses. Urges happen at hours.
Canopy draws your risky hours and speaks your own contract back at
the right one. Signature: the day arc / day line — sun position,
danger window and growth rings on one hairline dial over the Life
Tree, straightened into the quiz stem and contract timetable. SOS is
a single-breath ring flow with haptic choreography. Check-in is a
10-second ritual ending on tomorrow's hook. You feel it in 3 seconds
because Today answers one question: how long until my hard hour, and
what did I promise myself for it. Killed: green hero card, amber
everywhere, card-everything, chip hubs, tracked-uppercase eyebrows,
ExtraBold, filler copy, fake default reasons, dimension-bar charts,
three competing heroes, tile grids.

## Pick by feel (2 minutes, no install needed)
previews/board-editorial.png, board-midnight.png, board-dawn.png —
Today / SOS / Onboarding in each theme.
previews/board-hero-directions.png — Hero A living tree + danger arc
(picked, implemented) vs Hero B editorial ledger + rings (parked for
Progress, where rings carry rewired dimensions).
Then install and switch live: Profile -> Appearance.
- Editorial (default): warm paper, amber, serif figures. Daylight
  reading, safest first impression.
- Midnight: ink-dark, brass, mono meta, dark-first. The 23:00 urge.
- Dawn: paper at first light, terracotta, serif headlines.
All three: neutral surfaces, one accent rarely, Life Tree is the one
bright element. Choice persists.

## Build
- APK app-debug.apk 17,023,611 bytes, SHA-256
  66cedfcd6f4e4c9e4c83b8af38b5c9fcc5636caef9fa015ba3f1eb93ae38764e,
  versionCode 3 / 3.0-unslop, assembleDebug successful.
- Tests 43/43 (JUnitCore on exact test classpath; Gradle test
  executor socket broken in sandbox, infra not failures).
- No INTERNET permission (aapt2 verified). Paywall still unreachable,
  everything open. All v2 features kept.

## Honest gaps
- Preview boards are PIL renders of the design, not device
  screenshots. Device feel is your morning call.
- Blocker DNS forwarding still unverified on S23.
- Content still seed/dummy by direction; export integration last.
- Some screens may still hardcode legacy tokens (now warm-neutral,
  not teal); theme switching is strongest via scheme roles.

---

# Wake-up summary — Canopy v2 features build

Krish: features first, design de-slopped, **paywall completely OFF**,
content/export last. Swarm of 4 lanes + coordinator integration.

- **APK:** `app-debug.apk` — 16,925,303 bytes, SHA-256
  `7d2e61f2ece75bd29f8362328d96974176f98a7fed5cb8d38f1ea7143195d3f3`,
  versionCode 2 / 2.0-features, assembleDebug BUILD SUCCESSFUL
- **Tests:** 43/43 pass via Gradle (35 LogicTest + 8 new DnsPacketTest)
- **Permissions (aapt2):** POST_NOTIFICATIONS, VIBRATE,
  RECEIVE_BOOT_COMPLETED, FOREGROUND_SERVICE(+MEDIA_PLAYBACK),
  WAKE_LOCK/ACCESS_NETWORK_STATE (WorkManager). **No INTERNET.**
- **Paywall verification:** zero navigation to paywall, zero premium
  gates/badges in screens, state force-unlocked, info screen only.

## Test on S23 (priority order)

1. Install over v1 (same package/signing debug) — data kept, everything
   unlocked, no paywall anywhere. Or fresh: 18Q onboarding -> plan.
2. Today: streak numeral, next action, SOS 1 tap, tomorrow hook,
   streak freeze card, relapse reset options.
3. SOS full flow + ambient tone toggle + reflection -> check Journal.
4. Learn: open a course session -> audio player (dummy tone labelled),
   seek/speed/sleep timer, background play + notification pause/stop.
5. **Blocker (biggest unknown):** Tools -> Blocker, add a site domain,
   start VPN, accept system dialog, browse blocked vs allowed sites.
   If allowed sites fail, forwarding without INTERNET does not work on
   this device — report back, fallback is Private DNS guidance.
6. Progress: weekly checkup, heatmap, charts, metrics share.
7. Dark mode: theme/components follow system; screens mostly light.
8. Widget + QS tile SOS, reminder notification SOS action.

## Known gaps (honest)

- Content still seed/dummy (by your direction — export last).
- Blocker DNS forwarding unverified on device; app entries not
  enforced; DoH/Private DNS bypass; one-VPN-at-a-time.
- Danger window/reminder afternoon slot missing (model has 2 slots);
  freeze balance + checkup adaptation are stateless derivations.
- Screens hardcode light palettes; full dark migration pending.
- Not device/screenshot verified; CI will re-verify build+tests.

---

## v1 summary (superseded)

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
