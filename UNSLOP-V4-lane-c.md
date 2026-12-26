# Canopy v4 unslop, Lane C (Learn / Tools / journal / blocker / Progress / Profile)

Standard: unslop by Damir Sokolovsky (@heydamir), CC BY 4.0 —
https://github.com/heydamir/unslop — SKILL.md plus references/signs.md,
tokens.md, visuals.md, refs.md read first, then the v3 audit. Krish's
verdict on v3 was "good but lot of ai slop": clean, but the template
underneath was still visible. This cycle removes the template, not
just the tells. Files touched, and only these:
`ui/screens/LearnTools.kt`, `ui/screens/ProgressPaywallProfile.kt`,
plus this report. Public screen signatures unchanged (15/15), no
Gradle run, paywall still unreachable with no gates/badges/prices, no
INTERNET, no AI/community, all features and seed content kept.

## Direction (five lines)

- Product. Offline companion helping one person stay quit, no account
  and no server.
- Character. Unhurried, exact about hours, plain-spoken.
- World. Tree on a windowsill, paper journal beside it, light moving
  through the day.
- Moments. Life Tree under the day arc (Today/Progress) and the
  contract/streak ledger; in this lane the growth rings and the
  letter resurfacing.
- Signature. The day arc straightened into a day line (00:00–24:00
  hairline, elapsed in secondary, danger/schedule segment in the one
  accent, now-dot, tonight tick), only where the hour is the decision:
  Learn continue-before-tonight, Tools danger window, blocker
  schedule. Progress keeps growth rings; Profile is the contract
  ledger. Nowhere else.

## Signs found in v3 (this lane's files, one line each)

1. LearnTools, all screens — filled icon set (104 refs) against the outlined system in components.
2. LearnTools, all screens — local duplicate chrome (Header/SectionTitle/FlatCard/HeroCard/AmberButton/GhostButton/Chip/EmptyState) bypassing shared components and theme shapes.
3. LearnTools, all screens — hardcoded RoundedCornerShape(10.dp) 27×, so Dawn's radii never applied.
4. LearnTools, all screens — FontWeight.SemiBold 64×, hierarchy by weight instead of size/color.
5. LearnTools, all screens — 80 inline fontSize + inline lineHeight, drifting off the type scale.
6. LearnTools, all screens — off-grid dp: 52/54/50dp control heights, 2dp gaps, 170dp field, 6dp ring stroke.
7. LearnTools, player/breathing/affirmations/blocker/journal — chip-hub remnants, 12 Chip calls in horizontal-scroll rows (speed, sleep, pattern, category, kind, presets, filter).
8. LearnTools, all screens — FlatCard 23× + HeroCard 5× wrapping nearly every group, including single rows (guarded items, journal entries, chapters).
9. LearnTools, journal/affirmations/breathing/fitness/blocker — equal-weight button pairs and triples (New entry/New letter, Prev/Favourite/Next, Start/Reset, lock 1h/6h/24h).
10. LearnTools, course/fitness — pill progress bars, RoundedCornerShape(50.dp) at 8dp thick.
11. LearnTools, player/breathing — filled CircleShape discs (56dp play button, 204/160dp pacer blobs) as decoration.
12. LearnTools, Learn — continue block stacked headline + growth ring + button, ring percent duplicating the meta count.
13. LearnTools, Learn — generic header copy ("nothing locked, nothing to download") and search competing directly under continue.
14. LearnTools, Learn — index plus four equal browse sections (lessons/courses/worksheets/ebook) at one weight.
15. LearnTools, Tools — equal IconRows with a decorative icon and chevron on every row, sections named by feature not moment in effect.
16. LearnTools, Tools — no danger-window or tonight specificity despite check-in/SOS/reminder data being in state.
17. LearnTools, Tools — reasons listed with no contract framing, empty state a paragraph plus full-width button.
18. LearnTools, player — dummy-tone warning with info icon and SemiBold, error-red stop icon, 52dp transport buttons.
19. LearnTools, lesson/worksheet — category as header with the title repeated in a card, 24sp SemiBold titles, numbered SemiBold prompts.
20. LearnTools, course — hero card repeating title/subtitle, dummy-tone copy repeated in every session row.
21. LearnTools, ebook — generic hero card, chapter cards, "Chapter n" meta above every title.
22. LearnTools, breathing — centered everything, filled pacer, two more equal player cards below.
23. LearnTools, affirmations — category chips, card-wrapped quote, heart icon on every favourite row.
24. LearnTools, fitness — 44sp SemiBold timer, numbered circle badges per move, check-circle done note.
25. LearnTools, blocker — honest-limits rows with check/close icons color-coded per row, guard items as cards, kind/preset chips.
26. LearnTools, blocker — schedule shown as text only, no day-line segment; dialogs with decorative icon headers; "Checking this device..." ellipsis copy.
27. LearnTools, journal — letter hero card, prompt card, search + filter chips + export button stacked before any entry.
28. LearnTools, journal — entry cards with three text buttons each and a kind icon per entry.
29. LearnTools, Learn/ebook/affirmations — generic empty states, "If this stays empty, restart the app" 3×.
30. LearnTools, all screens — trailing periods on short strings, hype-adjacent labels ("Fitness resets", "Guided course, all sessions open").
31. LearnTools, breathing — pacer tween on default easing, not the one canopy curve.
32. LearnTools, all screens — primary color as chrome everywhere (buttons, ring, bars, play disc, pacer disc, checked step), accent nowhere distinct.
33. ProgressPaywallProfile, all screens — duplicate local chrome (PColumn/PHeader/PCard/PSection/buttons/EmptyNote/MetricRow), radius 10 hardcoded 10×, 52dp buttons.
34. ProgressPaywallProfile, all screens — SemiBold 31×, 2dp gaps, 5dp ring gap, 6dp bars, radius drift 50/6/4.
35. ProgressPaywallProfile, all screens — filled icons 29×, trophy/schedule/bolt/check icons per list row.
36. ProgressPaywallProfile, Progress — chart slop: growth rings + count bars in 4 groups + heatmap + mood line + SOS line + milestone bars, eight data visuals at equal section weight.
37. ProgressPaywallProfile, Progress — a progress bar under every count row, filler where a number with reference would do.
38. ProgressPaywallProfile, Progress — line chart with 3px lines, a dot on every point, circle legend swatches, non-tabular axis labels.
39. ProgressPaywallProfile, Progress — heatmap with 6dp-radius cells, 2dp primary today border, single-letter weekday labels, legend swatches.
40. ProgressPaywallProfile, Progress — milestone trophy icon and progress bar on every unearned milestone.
41. ProgressPaywallProfile, Progress — weekly checkup buried its one decision under a summary paragraph, then duplicated the numbers in metrics and bars.
42. ProgressPaywallProfile, Progress — 11 equal local-metric rows, several without references, two equal share buttons.
43. ProgressPaywallProfile, Progress — growth-ring percent repeated in the side list, "Honest note:" label, round ring caps.
44. ProgressPaywallProfile, Progress — generic header, day numeral + tree + stage + meta competing as three heroes, milestone trophy row.
45. ProgressPaywallProfile, Progress — empty notes with icon and no action (SOS intensity, patterns), dead ends.
46. ProgressPaywallProfile, Paywall — check-icon feature list, generic copy ("All lessons, courses, exercises and worksheets"), title duplicated in header and card, primary Back button.
47. ProgressPaywallProfile, Profile — identity card with a second tree moment, lock-open icon row, "Your canopy" generic name, mind points in the header.
48. ProgressPaywallProfile, Profile — equal -7d/-1d/+1d/+7d outlined buttons, full-width secondary start-date button, a primary save per section at equal weight.
49. ProgressPaywallProfile, Profile — reminder steppers with hour/min labels, equal Set/Remove PIN buttons, chevron or delete icon on every data row.
50. ProgressPaywallProfile, Profile — privacy and crisis as equal generic sections, "Reaching out is a strong move" hype line, trailing periods throughout.

Not found in v3, still absent: gradients, glow, glass, emoji icons,
badges, exclamation marks, invented data or claims.

## Nine passes, in order

1. Spacing. 4dp grid enforced: control heights 52/54/50 → 48, icon
   buttons 52 → 48, 2dp gaps → 4, 170dp field → 168, ring gap 5 → 4.
   Screen columns now space 8 within groups; section titles carry
   24 above the hairline and sit 8 above their items, so grouping
   reads before containers do. Bottom dead band 40 → 32.
2. Color. Chrome stays on scheme roles; the one accent now comes from
   `MaterialTheme.canopy.accent` and appears only where it means
   something: day-line danger/schedule segment and now-dot, weakest
   growth ring, leading count figure, SOS "after" series, selected
   selector rule, theme-in-use rule, pacer ring, hairline progress.
   Error color is back to meaning error (delete text, PIN mismatch),
   not stop/delete icons. No hex added; Editorial/Midnight/Dawn all
   flow through scheme + palette.
3. Icons. Filled → outlined everywhere (the components' set), one
   size via CanopyIcon.size (18dp), muted text-role color, one
   column. Dropped where they added nothing: chevrons on ledger
   rows, Tools row icons, honest-limits check/close, milestone
   trophies, history bolts, journal kind icons, empty-state icons,
   done checkmarks (the word "Done" instead). Kept only transport,
   search/close, steppers, delete, expand, back — icons that explain.
4. Copy. Plain and specific, no exclamation, no greeting, no hype,
   trailing periods removed from short strings. Headers carry real
   counts ("12 lessons, 3 courses, 4 worksheets, on this phone").
   Learn continue is "Read before tonight's 21:00 check-in" when the
   evening reminder is on; Tools header states the logged danger
   window ("4 of 6 logged urges landed in the evening", only at ≥2
   logged urges, never invented); blocker limits rewritten as does /
   cannot-do ledgers with every DNS limit kept honest (encrypted-DNS
   and Private-DNS bypass, app entries unenforced, one VPN at a time,
   no INTERNET permission, system-resolver forwarding). Empty states
   are designed and specific with an action where one exists ("The
   shelves are empty… this build is missing its content pack", no
   more "restart the app").
5. Type. SemiBold 95 → 0; weights are 400/500 only, hierarchy by
   size and color. All 80 inline fontSize/lineHeight replaced with
   theme styles (labelMedium/bodySmall/bodyMedium/bodyLarge/
   titleLarge/headlineSmall/headlineMedium/displaySmall/
   displayLarge). Numbers tabular (tnum) in meta, counts, timers,
   axis labels, day-line labels. Sentence case throughout.
6. Layout. One decision per screen, containers last. Learn is an
   editorial library: continue-before-tonight with day line, search
   subordinate, subjects index, numbered lesson ledger. Detail
   screens put the title in the header and the body on the page, no
   repeated title in a card. Tools is by moment — Right now /
   Tonight / Before tomorrow / Your contract — with SOS the one
   primary. Journal is paper: letter moment, today's prompt as a
   section, New entry primary, letter as a ledger row, dated entries.
   Blocker status is a moment band with the schedule on the day
   line; guard/allow lists are hairline ledgers. Progress puts the
   weekly-checkup decision first, evidence under it. Profile is a
   quiet ledger: identity figures, appearance, contract, reminders,
   lock, data. Equal button rows broken up (primary + secondary +
   quiet), lock hours and start-date offsets became ledger/quiet
   rows.
7. Details. Radius from theme shapes only (small = 8 Editorial/
   Midnight, 10 Dawn; no hardcoded 10/50/6/4 left). Pill bars gone:
   hairline progress with square caps, count rows are number + label
   + reference with the accent on the leading figure only, milestone
   bar only on the next milestone. Selectors are text with a short
   accent rule, not filled chips. Stats carry references (mood vs
   previous 14 days, counts "of total", metrics with where they came
   from). Legend swatches are line segments; heatmap weekdays are
   Mon–Sun, today outlined in accent.
8. Visuals. No generated filler. The day line is the signature,
   drawn in code from real clock/reminder/schedule/log data, only on
   Learn continue, Tools, and blocker status. Growth rings are
   Progress's one main chart (square caps, weakest in accent); mood
   became a ledger stat, SOS intensity is the single secondary line
   chart (neutral before, accent after, dot on last point only).
   Breathing pacer is an accent ring, not filled discs; affirmation
   is type between hairlines; letter set at headline size.
9. Motion. Nothing loops or bounces; the pacer tween now uses
   CanopyMotion.easing (cubic-bezier(0.22,1,0.36,1)) at phase
   duration, 400ms settle. No other animation added; progress and
   rings are static or tween once via existing components.

Template check: swap the name and these screens still say tonight's
check-in hour, the logged danger window, the contract reasons, the
blocker schedule segment, growth rings and the letter — they only
fit Canopy.

## Risks / not verified

- No Gradle run (per lane rules): compile is unverified. Brace/paren
  balance checked, public signatures diffed by eye, icon imports
  cross-checked against usages. Outlined variants assumed present in
  material-icons-extended (already a dependency); the least common
  are Spa, Psychology-free set actually kept: Spa, Block, Shield,
  Headphones, FavoriteBorder, ExpandLess/More, BarChart,
  CalendarMonth — all standard extended outlined glyphs.
- Shared PrimaryButton/SecondaryButton/QuietButton now back the
  local wrappers, so button height/radius/label follow components;
  PrimaryButton does not fill width by itself, wrappers pass
  fillMaxWidth — full-width primaries inside weighted Boxes rely on
  that, worth a device look.
- Chip selector uses IntrinsicSize.Max so the accent rule matches the
  label inside horizontal scroll rows; verify no layout jump on
  device, especially journal compose dialog.
- Day line renders at composition time from the device clock; it
  does not tick live. Danger window needs ≥2 logged urges with a
  when-label or SOS hour, otherwise Tools shows no segment and the
  generic moment line — by design, no invented window.
- EmptyState/EmptyNote icon parameters are now unused (kept for call
  sites); expect unused-parameter warnings, not errors.
- Heatmap cells at shapes.small (8/10dp) on ~44dp cells will read
  rounder than v3; check on device in Dawn.
- Slider and Switch keep Material default colors from the scheme;
  if Krish wants them accent-quiet, that is a components-lane call.
