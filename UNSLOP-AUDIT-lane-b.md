# Unslop audit — Lane B: Onboarding + Today (Canopy v3)

Method: unslop skill by Damir Sokolovsky ([@heydamir](https://x.com/heydamir)),
CC BY 4.0 — credit kept per licence. Supersedes UNSLOP.md for this lane.
Scope owned: `ui/screens/OnboardingToday.kt` only. Theme/components retuned
in parallel, so this lane reads only `MaterialTheme.colorScheme` roles and
existing components (`PrimaryButton`, `SecondaryButton`, `LifeTree`,
`lifeTreeStageName`). Type/spacing/radius values are tokens.md values in dp.
Paywall OFF, no INTERNET. Kept: 18Q quiz + scoring, adaptive Today, streak
freeze, tomorrow hook, relapse reset, demo/skip, same composable signatures,
same internal plan encoding (`parsePlanProfile`/`dangerWindowFor` are used by
`SosCheckIn.kt` — signatures and fields untouched).

Shell note: `CanopyApp` already pins an SOS `PrimaryButton` above the tab
bar on tab routes. V2 Today duplicated it inside the scrollable hero. V3
removes the duplicate — SOS stays one thumb tap away via the shell, always
visible. If the shell pin ever goes, Today needs its own sticky SOS back.

## Direction (five lines)

- **Product.** An offline companion for cutting a compulsive habit, built
  around the hour urges hit hardest, for one person on one phone
- **Character.** Plainspoken, exact, a little warm
- **World.** A paper daybook kept by a garden gate: ruled lines, clock
  times, one living tree
- **Moments.** The Life Tree standing under the danger arc on Today; the
  seedling beside the signed contract at the end of onboarding. One per
  screen, everything else quiet
- **Signature.** The day line: an arc of your waking hours with the danger
  window marked and a dot for now, answered by one clause in your own words.
  The quiz progress stem and the contract timetable are the same line,
  straightened

The moat in one sentence: competitors count days and sell courses; urges
happen at hours, so Canopy draws your risky hours and speaks your own
contract back at the right one — no server, no AI, no content library needed.

## Signs audit (signs.md, one line per sign found)

Surfaces and color:
- Green forest hero card + cream ground + amber fills read as colored surfaces, not a neutral ramp — Welcome, Plan, Today hero
- Amber used as chart fill, progress fill, selected border, icon tint and button — accent everywhere, so nothing stands out
- Hardcoded palette (`Cream`, `Forest`, `Teal700`, `Ink`, `Muted`, `BorderWarm`…) — dark mode and any retune cannot reach the screen
- Many near-identical text tints (`Ink`, `Muted`, `OnDark`, `OnDarkMuted`, `Teal700` as text) — more than three text roles
- Borders are warm-tinted 1–2dp outlines on every card and option — colored borders instead of hairlines

Type:
- Headings and numerals at ExtraBold/Bold (800/700) throughout — Welcome, quiz prompt, streak 76sp
- Uppercase tracked eyebrow labels (`CANOPY · OFFLINE`, `AFFIRMATION OF THE DAY`, 1.6sp tracking)
- Ten-plus hand-picked sizes in one file (13/14/15/16/17/18/20/26/30/76sp), no scale
- Negative tracking risk on small bold labels; letterSpacing set per-Text
- Mixed number formats: `19:00-22:00`, `score 62/100`, `Day 1`, `3 min`, no tabular figures except by accident

Icons:
- Icons in five sizes (18/20/22/24/26dp) and three colors (amber, teal, muted)
- Decorative icon before nearly every card title and bullet, adding no information
- Icon column widths vary per row, labels do not align

Spacing:
- One-off values off the 4pt rhythm in effect: 10/14/18/22dp paddings and gaps mixed with 12/16/24
- Equal 16dp gaps between everything — groups and sections spaced the same, so nothing groups
- Sibling cards share padding but rows inside them do not share heights or gaps

Copy:
- Hype/filler: "Honest beats hopeful here", "Make it personal", "Kept safe for hard moments", "Everything open, nothing held back"
- Trailing periods on headlines, subheads and captions throughout
- Wordy button labels: "Plant my tree — 18 questions", "Skip the rest — start with what I have answered"
- Greeting-adjacent headline on Plan ("<name>, your tree is planted") instead of naming the thing
- Unverifiable-feeling stat as hero: "support score 62/100" beside the tree, no reference for what it compares to

Components:
- Card-everything: milestone, tasks, exercises, check-in, affirmation, tomorrow, freeze — identical rounded cards, equal weight
- Every element a pill or 14–24dp radius: buttons, options 16, fields 14, heroes 24, bars 50 — radius by mood, not size
- Pill-shaped progress bars with amber fill for quiz and four dimension bars on Plan (chart slop: bars restating the sentence beside them)
- Rewired % progress ring in the hero — a second chart competing with the tree, stat decoration
- Equal cards in a column each with icon + title + text + full-width button — template rhythm, ~7 full-width buttons on Today

Heroes and layout:
- Three competing heroes in one card: streak numeral, rewired ring, tree — no single decision
- Three stacked exits on Welcome and Plan (primary + secondary + ghost, equal width)
- Everything stacked and centered on Plan; headline could fit any habit app if the name swapped
- Next action in hero duplicates the first adaptive task card below it

Visuals:
- Tree boxed inside a dark card as decoration at stage 1 on Welcome, before it means anything
- No visual that shows the product's actual idea (your hours); the danger window is a text bullet

Motion:
- Two unrelated durations (350ms quiz bar, 600ms ring, 700ms tree) and default easing — no single curve
- Progress bar animates width-like fill as the only feedback; selection state flashes then the screen advances

Template look:
- Swap "Canopy" for any habit app and Welcome/Today still fit — direction not yet in the screen

Not found: gradients, gradient text, glows, blobs, glass (tokens exist in
theme but this file does not use them), emoji, sparkle badges, PRO badges,
fake social proof, exclamation marks. RTL/CJK signs: not applicable to this
build's language scope; layout uses start/end-agnostic rows where practical.

## Two hero directions for Today (prototyped in spec)

### A — Living tree on the danger arc (temporal)
Neutral ground, no panel. Date + stage as quiet meta. Life Tree (~152dp, the
one bright moment) under a semicircular arc 06:00–24:00: hairline track,
elapsed portion in primary text color, danger segment in the one accent,
now as a filled dot. Mono time labels under the arc. Then a ruled ledger
row: streak numeral serif 64sp weight 500 tabular, "days clean", right
column urges ridden out / freeze held. One clause sentence for this hour
(before / soon / inside / after the window) plus the user's own first
reason verbatim. Next action as one tappable ruled row, hidden when the
next action is SOS (the shell SOS is then the decision). States: Day 1,
in-window, passed, no window on file (arc unshaded, honest clause), zero
wins. Motion: arc eases in once, 400ms, one curve.

### B — Editorial ledger with tree rings (typographic)
Neutral ground, masthead rule, streak numeral ~96sp left, concentric rings
right (one per clean week, scar for a logged reset), ruled ledger table of
wins / freeze / rewired / milestone, clause as pull-quote. Calm and
printed, but rings encode history while the 21:40 question is the next two
hours, and ring counts from streak alone imply per-day verification we do
not have. Parked for Progress, where per-day history lives.

### Pick: A, with B's ledger discipline
A answers "where am I in my risky day, what is my move" in one glance,
every mark is real data (their window, the clock), and the tree does
temporal work no competitor's streak counter does. From B: serif tabular
numeral as the one figure, ruled rows instead of cards, numbered plan rows,
pull-quote clause. Neutral surfaces per the skill: the v2 forest panel is
gone; color lives in the tree, the danger segment, selection, and SOS.

## Onboarding shape (implemented)
- Welcome: sentence-case meta, serif headline 36/40 weight 500 "Know your
  hardest hour, plan around it" (no period), tree on the ground offset
  right, three ruled fact rows with mono figures (18 questions, 1 danger
  window, 0 accounts). One primary in a sticky bottom bar; demo and skip
  are quiet text actions. Crisis line small above the bar
- Quiz: progress as a stem of 18 tick nodes on a hairline (the day line,
  straight), mono "4 / 18", section in sentence case, serif prompt 28/34,
  options as ruled rows with A–D letter discs, selected = surface step +
  accent disc. Tap advances. Microcopy says what the answer changes
- Reasons: "In your words", numbered fields 01–03 + letter, each labelled
  with where it resurfaces (SOS shows reasons/letter verbatim — verified in
  `SosCheckIn.kt`). Field radius 10dp, scheme colors
- Plan: the contract page. Meta "Your contract · <date> · day 1", serif
  statement assembled from answers, seedling + signature line, clauses
  1–4 replacing dimension bars (level word + concrete commitment),
  reminder toggle as a clause row, reasons/letter as ruled quote, daily
  loop as timetable, support score as a footnote with its reference and
  the not-a-diagnosis line. Skipped profile = designed clause, no apology
  paragraph. Sticky primary "Start day 1"

## Nine passes (in order, applied across both screens)

1. Spacing — 4dp grid only (4/8/12/16/20/24/32/40/48); page edge 24dp;
   sections 32–40dp apart, groups 12–16, rows share heights (plan/exercise
   rows min 56dp, option rows min 56dp) and one gap; numbers right-aligned
   in ledger columns; label sits 8dp above its group, 24–32 below the
   previous section. Touch rows stay ≥48dp (Android target rule beats the
   40–44dp token; noted, not hidden)
2. Color — surfaces are scheme neutrals (`background`, `surface`,
   `surfaceVariant`, `outlineVariant` hairlines); three text roles
   (`onBackground`, `onSurfaceVariant`, plus accent-as-text only for the
   selected/action word); one accent (`primary`/`inversePrimary` role as
   retuned) used for danger segment, selection disc, switch, text actions;
   SOS amber stays inside the shared `PrimaryButton`. Life Tree is the one
   bright moment per screen. No gradients, glows, colored borders, or
   hardcoded hex/teal in this file
3. Icons — most rows are type-only; remaining icons (back, arrow, check)
   are one set (Material), one size 18dp, muted text-role color, fixed
   8dp gap, one column. Decorative card-title icons deleted
4. Copy — no exclamation, no greeting headline, no hype words, short
   labels ("Start day 1", "Check in", "Open blocker"), no trailing periods
   on headlines/labels/buttons/captions (multi-sentence paragraphs keep
   theirs), every number states its reference ("2 h 10 min until 19:00",
   "score sets how much support day 1 front-loads"). Quiz questions kept
   verbatim in substance; option labels trimmed only where wordy
5. Type — sentence case everywhere, no uppercase tracked labels (shared
   `Eyebrow` component not used: it uppercases); weights 400/500/600 only;
   scale from tokens: meta 12/16, secondary 13/20, body 15/22, section
   16/22 weight 600, prompt/title serif 28/34 weight 500, hero headline
   serif 36/40 weight 500, streak numeral serif 64/64 weight 500 tabular;
   letter spacing 0 under 16sp, −0.5sp on display only; mono for counts
   and clock times; no italic
6. Layout — left-aligned, asymmetric (tree offset on Welcome, numeral left
   + ledger right on Today, clause full width); one primary per screen in
   the thumb zone (sticky bar on onboarding, shell SOS + one next-action
   row on Today); sections keep v2 order; first screen composed whole with
   no dead band (sticky bar anchors the bottom)
7. Details — radius by size: fields/selected row 10dp, discs circular
   where shape means selection/check, hero and contract uncontained (no
   radius), shared buttons keep component shape (owned elsewhere, noted);
   counts and times as quiet mono text, not pills; one chart-like element
   (the arc) with one accent, everything else ruled text; nested radius
   trivially satisfied (no nested containers)
8. Visuals — no generated image, no filler: the code-drawn Life Tree is
   the moment (visuals.md: app screens take moments from the product
   itself); arc is drawn from real clock + user window; empty states are
   designed text with an action, not illustration slots
9. Motion — one curve `cubic-bezier(0.22, 1, 0.36, 1)`; stem/arc 400ms
   entrance ease, selection is instant surface step; no loops, no pulse,
   no springs, no animated layout; tree growth easing lives in `LifeTree`

## Checklist (skill) — verified, see polish log
- [x] Direction written and every pass follows it
- [x] Spacing on 4dp scale, equal things equal sizes
- [x] Icons, labels, numbers in aligned columns
- [x] One neutral ramp via scheme roles, three text roles, one accent
- [x] No gradients, gradient text, glows, colored shadows, blobs
- [x] No emoji
- [x] One icon set, one size
- [x] Weights 400–600, sentence case, no italic, no negative tracking on small text
- [x] No exclamation, no trailing periods on short strings, no greeting headline, no unverified claims
- [x] Numbers one format, tabular/mono where counted
- [x] Radii by size, nested math holds
- [x] Buttons share component shape (shared component, other lane)
- [x] Hero has a real visual moment, no filler
- [x] First screen composed, no dead band
- [x] No looping/bouncy motion, one easing curve
- [x] Template check: swap the name — arc, clause and contract only fit Canopy

## Polish passes
- Pass 1 (implement, compile, mechanical scan): single-file kotlinc +
  compose plugin compile clean (exit 0, 15 classes) against the existing
  build classpath. Scan confirms: no hardcoded color/teal, no
  CanopyCard/ProgressRing/Eyebrow/LinearProgressIndicator, no uppercase
  strings, no exclamation, no hype words, only SemiBold (600) as the
  heaviest weight in this file, icons all 18dp, spacing on the 4dp grid
  (exceptions: 1dp hairlines, 2dp quote rule, 3dp danger stroke, 7dp
  now-dot ring, 10dp control radius, 18dp icons — token values).
  Fixes from the scan: plan-row action demoted from accent to text color
  (accent was repeating per row), milestone/Learn actions de-accented so
  check-in is the one accent text action, Welcome tree 224x192 -> 192x160
  so the fact rows peek above the sticky bar, Today tree resized to sit
  on the arc chord, ledger figures up to 15sp mono, quiz meta and plan
  meta shortened so they cannot wrap against the count
- Pass 2 (re-read + recompile): copy re-read end to end — headlines,
  labels, buttons and captions have no trailing periods, multi-sentence
  paragraphs keep theirs; clause copy checked for all five states (no
  window, later, soon, in window, passed); empty states checked (no
  exercises, no reasons, zero wins, skipped profile). Recompiled clean
  after pass-1 edits (exit 0). Full `:app:compileDebugKotlin` via Gradle
  could not complete in this session: the single-use daemon died twice
  ("Could not receive a message from the daemon") while parallel lanes
  were building on the same 8 GB box. That is an environment failure, not
  a code error — coordinator should run the full build once lanes land,
  since other lanes' files were mid-edit during this lane

## Risks / coordinator notes
- No retake-quiz route exists in Profile (checked), so copy never promises
  retaking; a missing danger window is stated plainly. Follow-up: edit-plan
  route
- Danger window/rescue still encoded in `reasons` ("Plan: …") and reminder
  slots — unchanged; still wants real Profile fields
- Arc spans 06:00–24:00; 00:00–06:00 clamps the now-dot to the arc start
  and clause copy covers the late-night window
- Accent role depends on the parallel theme retune: this lane uses
  `primary` for danger/selection. If the retune makes `primary` the SOS
  amber, danger segment and SOS share the accent meaning "act" — intended.
  If `primary` becomes a quiet neutral, the danger segment goes quiet too
  and needs `secondary` instead — one-line change, flagged here
- Shared `PrimaryButton` is a pill at ExtraBold (component lane); this
  file's own type is 400–600. Flagged, not edited (not owned)
