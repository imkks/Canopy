# Canopy v4 unslop, second cycle — Lane B (onboarding / Today / SOS / check-in)

Standard: unslop skill by Damir Sokolovsky (@heydamir), CC BY 4.0 —
https://github.com/heydamir/unslop. Krish on v3: clean but template.
This pass pushes the direction until swapping the product name breaks
the copy. Files: `ui/screens/OnboardingToday.kt`,
`ui/screens/SosCheckIn.kt` only. Public signatures unchanged
(`OnboardingScreen`, `TodayScreen`, `SosScreen`, `CheckInScreen`);
shared components/theme used as-is; no Gradle run (coordinator builds).

## Direction

- Product. Offline companion helping one person stay quit, no account, no server.
- Character. Unhurried, exact about hours, plain-spoken.
- World. Tree on a windowsill, paper journal, light moving through the day.
- Moments. Life Tree under the day arc; the signed contract / streak ledger.
- Signature. Day arc / day line, only where it belongs: quiz stem,
  contract timetable, Today arc, check-in time ritual. SOS keeps its
  single-breath ring.
- Moat sentence. Urges happen at hours; Today answers how long until
  my hard hour, and what I promised myself for it.

## Signs found in v3 (this lane's files, one line each)

1. Private TextStyle scale duplicating the theme (12/13/15/16/18/20/28/36/64sp) — OnboardingToday, all screens.
2. SemiBold section style 16sp as the only hierarchy lever — OnboardingToday SectionStyle.
3. 64sp streak numeral dwarfing the clause it should support — Today hero.
4. Inline `.copy(fontSize=15/13sp)` overrides on ledger values — Today ledger, rewired row.
5. Serif/weight `.copy()` overrides bypassing theme choice — SOS stage 4 letter, check-in saved hook.
6. SemiBold selected states (action row, breath pattern, mood word) — SosCheckIn ×3.
7. Radius 10dp hard-coded ×7 instead of the control token — OnboardingToday.
8. Radius drift 8/10/12/16dp for the same control class — SosCheckIn chips, outline action, breath/wave clips.
9. dp one-offs: 52dp targets, 14dp padding/ticks, 13dp thumb, 6dp gap, 1.5dp border, 7dp arc halo — SosCheckIn, Today arc.
10. Icons at 20dp against the 18dp system size — SosCheckIn ×5.
11. Welcome stat ledger (18 / 1 / 0) — template metrics, no product noun — Onboarding welcome.
12. Tree + headline + ledger as three competing heroes — Onboarding welcome.
13. A–D exam chips on quiz options, plus a duplicate trailing check — Onboarding quiz.
14. Quiz stem nodes equally spaced, reads as a loading bar, sections invisible — Onboarding quiz.
15. "Answer for a typical week" repeated under all 18 questions — Onboarding quiz.
16. Motivational-poster placeholders ("Be present for my family") — Onboarding reasons.
17. Helper "Shown back in SOS" repeated identically ×3 — Onboarding reasons.
18. Contract clause titles generic ("Friction first", "Sleep and mood") with no hour in them — Onboarding contract.
19. "A normal day" timetable as label/value ledger, hours not in one column, danger row unmarked — Onboarding contract.
20. Support score as a paragraph competing with the signature — Onboarding contract.
21. Dead 160dp bottom band under onboarding scroll — Onboarding all phases.
22. Today hero clause buried under the arc; countdown to the hard hour nowhere stated exactly — Today.
23. Arc centre label repeating range + countdown, two answers to the same question — Today arc.
24. First reason as plain body text, "Your words, from day 1" — verbatim promise not felt — Today.
25. Ledger numbers with no reference (wins, freeze, points as bare counts) — Today ledger.
26. Three adaptive-plan rows at equal weight — Today plan.
27. Four exercise rows at equal weight, body text on every row, done rows as loud as open ones — Today exercises.
28. Empty-exercise state generic ("Nothing queued today") — Today exercises.
29. Affirmation as a full section competing with check-in and tomorrow — Today.
30. Tomorrow as a paragraph of three facts, no aligned values — Today.
31. Freeze as a full section head for a footnote feature — Today.
32. SOS stage 1 carrying five decisions (intensity, trigger, note, ambient, offline line) — SOS 1.
33. SOS headline with no clock and no danger-window context — SOS 1.
34. Accent eyebrows on four stages while the primary button stayed ink — accent spent on labels — SOS 1/2/3/5.
35. Invented placeholder letter presented in headline type — fake content in the most personal slot — SOS 4.
36. Eight SOS actions at equal weight and height, suggested one only eyebrowed — SOS 5.
37. Stage 6 delta stated without reference ("You started at 7") and three equal quiet exits — SOS 6.
38. Outcome centred headline/body, tree at 208dp, intensity line duplicating the body copy — SOS outcome.
39. Paired bar chart (start/end) as decoration next to numbers that already say it — SOS outcome trend.
40. "Follow the ring" headline duplicating the ring's own phase label — SOS breathing.
41. Wave canvas with no time marks; peak position unstated — SOS wave.
42. Check-in headline "Today, in ten seconds" — fits any habit app — Check-in.
43. Mood/emotions/tempted as three equal chip groups; tempted not anchored to the danger window — Check-in.
44. Yesterday's mood not referenced against today's scale — Check-in.
45. Short strings with trailing periods ("Placeholder soft tone in this build.", "Offline. Nothing leaves this phone.") — SOS 1, ambient row.
46. Repeated offline reassurance (stage 1 line, check-in footer, saved footer) — SOS, check-in.
47. Equal 16dp Stage rhythm regardless of grouping — SosCheckIn Stage.
48. Motion durations hard-coded 400ms instead of CanopyMotion tokens — OnboardingToday ×3.

Not found: gradients, glow, glass, emoji, badges, exclamation, greeting
headlines, hype words. v3 was clean; the signs above are template signs.

## Nine passes, in order

1. **Spacing.** 52→48dp targets, 14→12 padding/ticks, 13→12 thumb,
   6→8 gap, 1.5→1 border, 7→8 arc halo; Stage bottom gap 4→8;
   onboarding dead band 160→128dp; section rhythm varied (32 plan/
   exercises, 24 tonight/tomorrow/freeze) so grouping reads.
2. **Color.** Accent moved off eyebrows onto the one decision: SOS
   stage primaries now `accent = true` (the component contract);
   eyebrows quiet. Danger timetable row and clause rule are the only
   accent marks on contract/Today. No new colors; scheme roles only.
3. **Icons.** All icons 18dp, muted role; A–D chips replaced by the
   ring mark (breath-ring motif) with the check inside it; duplicate
   trailing check removed.
4. **Copy.** Template check pushed hard: welcome is a timetable with
   "??:?? — your danger window, named in question 9"; reasons became
   clauses with hour placeholders ("At 22:00 I want to be asleep, not
   scrolling"); contract clauses titled by hour ("Before 19:00–22:00:
   friction first"); SOS 1 opens "It is 21:40. How strong is it" with
   inside/outside-window context; check-in is "Tonight, day N" and
   tempted asks about the window by its hours. Trailing periods off
   short strings; repeated offline lines cut to one per flow.
5. **Type.** Private style scale deleted; role aliases resolve through
   `MaterialTheme.typography` so Editorial/Midnight/Dawn reach every
   line. SemiBold gone (400/500 only); inline fontSize overrides gone;
   streak figure is displayLarge, hierarchy from size/colour. Numbers
   tabular via theme `tnum`, values in one right column.
6. **Layout.** One decision per screen: Today hero is now the exact
   countdown headline ("4 h 12 min to 19:00" / "Inside 19:00–22:00,
   1 h 3 min left") above the arc, contract promise + clause 1
   verbatim below it; plan row 1 leads, rows 2–3 quiet; only the next
   open exercise carries body text; SOS 5 suggested action is the
   hero row, rest compact; outcome left-aligned ledger, not centred
   template. Primaries stay in the thumb zone.
7. **Details.** Radius only via `MaterialTheme.shapes.small` (8
   control; Dawn softens through the token); breath/wave panel clips
   removed; ledger rows gained reference notes computed from real
   rows ("2 this week, 1 fewer than last week", check-ins vs prior
   7 days, SOS drop vs usual, sessions vs last week) — nothing
   invented; empty states designed with a real action (no-letter →
   Write it in Journal; no exercises → Open Learn, hour-specific).
8. **Visuals.** No new decoration. Day line felt where it belongs:
   quiz stem gains section breaks (pattern / your day / your support),
   contract and welcome are timetables with hours in one column,
   Today arc centre label names the danger segment only, wave gains
   0:00 / peak ≈ 0:45 / 1:30 marks. Bar chart deleted; the ledger is
   the visual. Placeholder letter deleted — the slot stays honest.
9. **Motion.** Durations from `CanopyMotion` (enterMs, easing token);
   stem progress animates to node positions; nothing loops or bounces
   added; breath ring and arc keep their explanatory motion.

## Polish pass 2 (re-audit of weakest hero: Today's lower half)

After pass 1, Today still stacked affirmation / tomorrow / freeze as
three equal sections under the ledger. Fixed again: affirmation
demoted to a margin note ("For tonight, after the 21:00 check-in",
hairline, no section head); tomorrow rebuilt as ledger rows with
values in one column (first exercise minutes, danger range, days to
milestone); freeze demoted to a meta footnote with mind points folded
in. Same pass: welcome tree shrunk so the timetable leads; contract
signature tree 112→80dp so the statement is the hero; quiz helper
line only at section starts and section-specific; SOS 5 non-suggested
rows 56→48dp; SOS 1 trigger label anchored to the clock.

## Risks / notes for coordinator

- No Gradle run per brief; brace/paren balance and signature checks
  done, imports pruned, but compile is unverified. Watch: composable
  type-alias getters (`private val MetaStyle @Composable get()`),
  local `@Composable fun LedgerLine` in TrendBlock, smart-cast of
  `danger` in hero/clause `when` (same pattern as v3 clause).
- `PrimaryButton(accent = true)` uses Lane A's existing parameter;
  if Lane A changed its meaning this cycle, SOS primaries are the
  only call sites affected.
- Week references use rolling 7-day windows from real timestamps/
  epoch-days; first-week users see "none the week before" phrasing,
  never a fabricated baseline.
- `clockNow` in SOS refreshes per stage (`remember(step)`); stage 6
  delta wording avoids claiming the start time.
- All features, seed content, scoring, persistence encodings, demo/
  skip paths and paywall-off behaviour untouched. No AI/community.
