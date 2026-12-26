# Canopy v4 unslop, lane D — shell, nav, widget, copy surfaces

Standard: unslop skill by Damir Sokolovsky (@heydamir), CC BY 4.0 —
https://github.com/heydamir/unslop — SKILL.md plus references/signs.md,
tokens.md, visuals.md, refs.md read and followed. Second cycle: v3 was
clean but template in the shell. Scope held to lane D files only;
navigation behaviour and screen call signatures preserved; Gradle not run.

Direction (given): offline companion helping one person stay quit, no
account/server; unhurried, exact about hours, plain-spoken; tree on a
windowsill, paper journal, light moving through the day; Life Tree under
the day arc and the contract/streak ledger as moments; the day arc / day
line as signature, only where it belongs.

## Audit — every sign found in v3 lane D files (32)

1. Greeting headline "Welcome back" — CanopyApp.kt, PIN gate
2. Selected nav label at FontWeight.ExtraBold (800) — CanopyApp.kt, bottom bar
3. Unselected nav labels at FontWeight.Bold (700) — CanopyApp.kt, bottom bar
4. PIN headline at FontWeight.ExtraBold — CanopyApp.kt, PIN gate
5. Keypad digits at FontWeight.Bold — CanopyApp.kt, PIN gate
6. SOS text link at FontWeight.Bold — CanopyApp.kt, PIN gate
7. Hype word "Unlock" as the PIN button — CanopyApp.kt, PIN gate
8. Trailing periods on short PIN strings ("…open Canopy.", "…try again.") — CanopyApp.kt
9. AmberSoft pill indicator behind the selected tab — CanopyApp.kt, bottom bar
10. Filled nav icons at default 24dp, heavier than the 18dp outlined set elsewhere — CanopyApp.kt
11. Shell hardcoded to fixed Editorial tokens (SurfaceWarm/Forest/Amber/OnDark), so Midnight and Dawn never reached nav or PIN — CanopyApp.kt
12. Two competing hues for selection: AmberDeep icon against Forest label — CanopyApp.kt, bottom bar
13. SOS as a full-width ink slab with a decorative Eco leaf icon and Title Case "Ride the urge" — CanopyApp.kt, bottom bar
14. PIN gate as the template dark slab, everything stacked and centred — CanopyApp.kt
15. PIN dots amber, and amber again for the error state (accent doing semantic work) — CanopyApp.kt
16. Filled-circle keypad, the default PIN-pad template — CanopyApp.kt
17. Off-grid spacing 6/10/14/18dp through the PIN gate and bottom bar — CanopyApp.kt
18. "Urge hitting? SOS is never locked" — effortful copy for a plain fact — CanopyApp.kt
19. Emoji leaf as widget label decoration — widget_canopy.xml
20. Uppercase bold "CANOPY" tracked label — widget_canopy.xml
21. Forest-teal #0B2E2A widget ground, the pre-v3 green wash — widget_canopy.xml
22. Bold streak figure and bold SOS button — widget_canopy.xml
23. Generic card: filler "your tree is growing", no arc, no time, no hard hours — widget_canopy.xml, CanopyWidgetProvider.kt
24. Off-grid 10dp margin above the widget SOS button — widget_canopy.xml
25. Title Case "SOS — Ride the urge" and filler widget label "Canopy — your tree" — strings.xml
26. colors.xml still on the old forest/amber/cream values, launcher background forest-teal — colors.xml
27. Window/status/nav bars on the old cream token, not Editorial paper — themes.xml (this is also the whole splash: plain ground, no art — fine once the token is right)
28. Tile label Title Case, subtitle marketing claim "free, offline" — SosTileService.kt
29. Channel description "Gentle … nudges from Canopy." filler with trailing period — ReminderScheduler.kt
30. Template notification copy: "Water, walk, then phone", "keeps the pattern honest", "future-you", "Takes 30 seconds" — ReminderWorker.kt
31. Generic system icons (ic_dialog_info / ic_dialog_alert) on notifications — ReminderWorker.kt — NOT fixed: lane scope is copy only in notify/
32. Notifications name no specific hour — ReminderWorker.kt — NOT fixed with invented data: the worker only receives morning/evening kind; no hard-hour value reaches it

Not found in lane D files: gradients, glow, glass, badges, exclamation
marks, looping motion, uppercase labels outside the widget.

## Nine passes, in order

1. Spacing — 4dp grid throughout shell and widget (24dp page edge, 12dp
   around the SOS decision, 16dp PIN-dot and key gaps, 8dp key rows);
   PIN page left-aligned with calm space instead of a centred stack;
   widget arc is the flexible element (weight) so the SOS button is
   never clipped at small widget sizes; PIN column scrolls at large
   font scales.
2. Color — shell now reads MaterialTheme.colorScheme and
   MaterialTheme.canopy, so Editorial/Midnight/Dawn all reach nav and
   PIN; neutral surface under one hairline; one accent only, spent on
   the SOS decision and the now-dot; error is the semantic colour, not
   the accent; colors.xml retuned to the Editorial ramp (paper, ink,
   three text roles, amber accent, danger) with legacy names kept as
   aliases; launcher background ink; widget on paper, no green wash.
3. Icons — nav icons outlined, 18dp, muted text-role colour, one set;
   decorative Eco leaf dropped from SOS; backspace 18dp muted; widget
   emoji removed. Tile leaf icon unchanged (system-tinted, flat).
4. Copy — no greeting headline (PIN headline is the streak ledger,
   "Day N"); "Unlock" becomes "Open Canopy", naming what it opens;
   "SOS — ride the urge" sentence case everywhere (shell, widget,
   strings, tile); "SOS — no PIN needed" on the PIN gate and tile
   subtitle; widget stage line is the stage alone; notification copy
   plain and specific, channel description states the actual schedule;
   no exclamation marks, no trailing periods on short strings.
5. Type — weights 400/500 only in lane D (no Bold, no ExtraBold);
   hierarchy from size and colour; sentence case; tabular figures on
   PIN dots (fixed slots), day-line times, widget time/streak/hard
   hours; widget streak in serif at 32sp, matching Editorial figures.
6. Layout — quiet chrome: hairline-topped neutral bar, selection by
   colour and weight with the pill indicator removed; PIN as a journal
   page (tree, streak headline, day line, dots, text keys, one primary
   action, one quiet SOS link); widget composed as figure, stage, arc,
   hard hours, SOS.
7. Details — nested radii left to theme shapes via PrimaryButton;
   counts and times as quiet tabular text; day line labelled 06:00 /
   now / 24:00 in muted meta; widget hard-hours line hidden entirely
   until the app publishes a window.
8. Visuals — the signature where it belongs and nowhere else: a day
   line (06:00–24:00 hairline, elapsed in ink, accent now-dot) on the
   PIN gate, with the tree's own arc switched off so it appears once;
   the widget draws the day arc in miniature as a bitmap (hairline
   track, elapsed ink, hard-hours segment in the semantic colour,
   accent now-dot). No generated filler, no gradient, no emoji.
9. Motion — nothing to remove: no looping, pulsing or bouncy motion in
   lane D files, and none added. The day line and arc are static.

## Verification

- Paywall unreachable: `grep -rn 'Route.Paywall' app/src/main/java`
  returns exactly one hit, the exhaustive `when` branch in
  CanopyApp.kt (`Route.Paywall -> PaywallScreen(vm, back)`). No
  `nav(Route.Paywall)` exists anywhere in the app. Route kept in
  Routes.kt (unchanged) so the branch still compiles.
- Editorial default: AppViewModel.kt initialises theme choice with
  `CanopyThemeChoice.fromStorageKey(themePrefs.getString("theme_key", null))`,
  and `fromStorageKey` falls back to EDITORIAL for missing/unknown keys
  (CanopyThemeChoice.kt:56-57); `CanopyTheme` also defaults its choice
  parameter to EDITORIAL (Theme.kt). Persisted Midnight/Dawn restore
  from the same prefs. Lane D did not touch this; the shell now
  actually follows the choice instead of fixed tokens.
- XML files parse (widget layout, strings, colors, themes).
- Gradle not run, per lane instructions.

## Risks and integration asks

- Widget hard hours need one call from outside lane D: AppViewModel
  currently publishes streak/stage only. The new
  `CanopyWidgetProvider.publish(context, streak, stage, dangerStartHour, dangerEndHour)`
  overload (end exclusive, e.g. 19, 22) stores the window; until it is
  called the widget shows arc + elapsed + now-dot with no hard-hours
  segment or line — nothing invented. The existing 3-arg publish is
  unchanged and does not clear a published window.
- Notification hard-hour copy has the same gap: ReminderWorker receives
  only the reminder kind. Passing the user's hard hour through work
  input data (scheduling, outside lane D copy scope) would let the
  morning copy name the hour exactly.
- Notification system icons (sign 31) remain; swapping to the app's
  tile leaf drawable is a one-line change outside the copy-only scope.
- Outlined nav icons (WbSunny/MenuBook/Handyman/ShowChart/Person)
  assume material-icons-extended, already used by components
  (Icons.Outlined.Eco); compile will confirm.
- Widget bitmap arc is fixed Editorial colours (widgets cannot read
  the in-app theme); on a dark launcher the paper widget is a light
  card by design, matching the Editorial default.
