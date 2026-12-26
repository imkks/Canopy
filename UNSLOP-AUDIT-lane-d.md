# Unslop audit — Lane D (Learn / Tools / Progress / Profile)

Method: the unslop skill by Damir Sokolovsky
([@heydamir](https://x.com/heydamir)), CC BY 4.0 — credit kept per licence.
This supersedes `../UNSLOP.md` where they differ (notably: sentence case,
no tracked uppercase labels; weights 400–600; one accent on neutral
surfaces; icons one size, muted). Tokens converted px → dp 1:1.
Owned files: `ui/screens/LearnTools.kt`,
`ui/screens/ProgressPaywallProfile.kt`. Paywall stays off and
unreachable; no INTERNET permission is added. Theme is retuned in
parallel, so these screens read only `MaterialTheme.colorScheme` roles
and theme typography — the ramp and accent are the theme's to set.

## Direction (five lines)

- **Product.** An offline companion that helps one person ride out an
  urge and keep a clean streak, on their phone, at the hard moment.
- **Character.** Calm, exact, a little warm.
- **World.** A field notebook under a tree: paper, ink, rings in wood,
  evening light. Neutrals tinted warm, accent taken from that world.
- **Moments.** The Life Tree with its growth rings on Progress; the
  user's own letter and the breathing pacer elsewhere. Learn's moment is
  the next thing to read or hear, set large like a book opening.
- **Signature.** Tree rings: concentric arcs that carry real completion
  (course progress, the five rewired dimensions), over hairline ledger
  rows with right-aligned tabular meta, like a notebook margin.

## Audit — signs found, one line each

Surfaces and color:

- Hard-coded hex palette in LearnTools (forest/amber/cream/leaf/ink plus
  inline `0xFFC9DCD4`, `0xFF8A5A12`, white) — ignores the scheme, so
  dark mode and the theme retune cannot reach it → scheme roles only.
- Dark forest hero card on Learn, Tools, Course, Ebook, Blocker, Journal
  — a colored surface doing the hierarchy's job → neutral surface,
  richness moves into the tree, rings, letter and pacer.
- Amber used as button fill, icon tint, eyebrow text, progress, badge
  and heart on the same screens — accent everywhere, so nothing leads →
  one accent (`primary`) for the primary action, selection and the one
  number that matters; everything else neutral roles.
- Card-everything: lessons, entries, metrics, settings all in identical
  16dp white boxes with borders → hairlines and space; rows sit on the
  background.
- Tinted icon bubbles (44dp soft-leaf circles) behind every row icon →
  no bubbles; icon in a fixed 24dp box, muted.
- Soft amber dummy-audio pill and soft-leaf fills as decoration →
  plain muted text; dummy audio stays labelled, in words.

Type:

- Headings at ExtraBold/Bold (800/700) throughout, 57 uses in
  LearnTools → 400–600, hierarchy from size and color.
- Tracked uppercase eyebrows: "GUIDED COURSES", "GUIDED COURSE · ALL
  SESSIONS OPEN", "THE QUIET COMEBACK", "DAY 12 · PAST YOUR 7-DAY MARK",
  affirmation category `.uppercase()` → sentence case, normal tracking.
- Ad-hoc sizes 12–30sp with no scale → tokens: 28 page title, 20–24
  section/quote, 16 body/row, 14 secondary, 13–14 meta, 12 counts.
- Numbers not tabular (timers, counts, metrics jitter) → `tnum` on
  figures and right-aligned meta.
- Serif display exists in the theme but screens set sans ExtraBold
  instead → display serif only for the day numeral and large titles.

Icons:

- Material icons at 15/17/18/19/20/21/22/24/26/28/30/32/34/36dp, tinted
  leaf, amber, muted, danger by mood → one set, 18dp, muted/secondary
  role, 8dp gap, fixed box so labels align. Sole exception: the audio
  play control glyph (24dp inside its 56dp button) and transport (20dp),
  a control hierarchy, not row decoration.
- Icons before every section label and inside every tile → dropped
  where the label already says it; kept where they aid scanning a list.

Spacing:

- 14/16dp column gaps with 16dp card padding inside — groups sit as far
  from their own items as from neighbours → 4dp grid: 24 page edge,
  32 between sections (24 above a section label, 8 below), 0–4 between
  ledger rows, 12 inside groups.
- Rows of different heights for the same thing (tiles, cards, rows) →
  one ledger row, min 56dp, same padding everywhere.
- Radius drift 8/10/12/14/16/20/50dp mixed → controls and fields 10dp,
  the one raised surface 12dp, progress bars full-round by shape, no
  pills for chips/buttons.

Copy:

- Hype/filler: "Understand the urge, change the loop", "For hard
  moments and ordinary days", "Move the state, change the urge",
  "unlock" language on the paywall-info screen → plain statements of
  what the thing does, with the user's own numbers.
- Wordy search label "Search lessons, worksheets, courses" → "Search".
- Trailing periods on subtitles and captions throughout → none on short
  strings; paragraphs keep theirs.
- Catalogue counts as decoration ("12 lessons · 6 worksheets · 3 guided
  courses") with the user's progress as the smallest line → user's
  progress first, counts as quiet meta.
- No exclamation marks and no greeting headlines found — already clean,
  kept that way.
- Empty states as centered icon + apology inside a card, some with no
  action ("Pick a reset", favourites, allow-list) → one line of fact
  plus the next action.

Components:

- Chip dumping grounds: Learn type filter, affirmation categories,
  journal filter, blocker kind, breathing pattern, speed/sleep pills →
  quiet text selectors with a surface step for the active item, and
  Learn categories become an index with counts.
- Tools is a hub: SOS hero plus a 2×3 grid of identical feature tiles →
  grouped by moment (urge now / tonight / protect tomorrow), SOS first.
- Learn has no continue: mid-course users re-find their place in an
  equal list, and the hero tap silently opens the last course →
  continue reading/listening first, derived from completion state.
- Progress is nine equal cards; the weekly checkup's one actionable
  change is buried under five metric rows and two bar groups → day
  numeral and tree, growth rings, then the checkup decision promoted.
- Rewired as five identical progress bars → concentric growth rings,
  one accent on the weakest dimension, ledger beside it; the honest
  metaphor disclaimer stays.
- Charts: SOS before/after both saturated, count bars all accent,
  heatmap legend four rows → one accent per chart (after-line, top
  trigger, today), neutral steps elsewhere, muted grid and labels.
- Stat rows with icons and equal weight (11 metric rows) → numbers
  only: label, tabular figure, what it compares to.
- Profile is a card stack with five equal full-width data buttons,
  delete included → quiet settings ledger, action rows, delete in
  semantic error color at the end.
- "Everything is unlocked" gets a whole card in Profile and a two-card
  paywall screen → one quiet line; paywall route stays unreachable.

Visuals and motion:

- No gradients, glows, blobs, emoji or stock imagery found — clean.
  The risk is the opposite: cleaned-up generic. Moments above carry it.
- Breathing pacer scales on a tween — functional, kept; it is the one
  motion with meaning. No looping, floating or entrance animation
  anywhere else — kept that way.

## Tokens applied (dp)

Spacing 4/8/12/16/20/24/32/40/48; page edge 24; section label 24 above,
8 below; ledger row min 56, gap 0 with hairline; primary action 52 tall,
radius 10; field radius 10; raised surface radius 12; icons 18, gap 8,
box 24; type 28/24/20/16/14/12, weights 400/500/600; hairline =
`outlineVariant`; accent = `primary`, used for primary action,
selection and one figure per screen; semantic `error` only for
destructive/invalid.

## Nine passes — report

Applied in order across both files. Features, content and wiring are
unchanged: same screen signatures, same ViewModel calls, same routes.
Learn and Tools were restructured inside their sections per the lane
brief (editorial library, moment groups); section order elsewhere kept.

1. **Spacing.** 4dp grid throughout: 24dp page edge, section label 24dp
   above its hairline and 8dp below its title, ledger rows min 56dp with
   12dp vertical padding and 0 gap, groups 12dp, primary actions 52dp.
   Ad-hoc 5/6/10/14/22dp values removed. Icons, labels and right-aligned
   meta each sit in one column.
2. **Color.** All hex deleted from LearnTools (11 palette values plus
   inline colors); both files read `MaterialTheme.colorScheme` roles
   only, so the parallel theme retune and dark mode reach every screen.
   Surfaces neutral, hairlines `outlineVariant`, one accent (`primary`)
   for the primary action, selection, the growth-ring arc, the weakest
   dimension, the leading bar in each chart and today in the heatmap.
   Dark hero cards removed; `error` only for destructive/invalid.
   Saved-state confirmations keep the accent as feedback.
3. **Icons.** One set (Material, already in the project), 18dp, muted
   `onSurfaceVariant`, 8dp gap, fixed 24dp box in rows. Icon bubbles and
   section-label icons dropped. Sole exception: audio play glyph 24dp
   inside its 56dp control. No emoji anywhere.
4. **Copy.** No exclamation marks (none found, none added), no greeting
   headlines, no hype: "unlock" language gone, "Understand the urge,
   change the loop" and "Move the state, change the urge" deleted.
   Short labels ("Search"), no trailing periods on subtitles, captions
   and buttons, counts say what they compare to ("3 of 12 done",
   "2 of 7 check-ins"). Dummy audio and placeholder workouts/prompts
   stay labelled in plain words.
5. **Type.** Weights 400/500/600 only (57 Bold/ExtraBold uses in
   LearnTools and 24 in Progress/Profile reduced). Sentence case
   everywhere; tracked uppercase eyebrows deleted. Scale 28/24/20/16/
   14/12sp with theme typography roles; display serif only for the day
   numeral; tabular figures (`tnum`) on timers, counts, metrics and
   right-aligned meta.
6. **Layout.** Learn: continue reading/listening first (next unfinished
   course session or lesson from real completion state, now-playing
   above it), search subordinate, subject index with counts, numbered
   browse rows. Tools: urge now (SOS primary, breathing, move,
   affirmations), tonight (check-in with real mood line, journal),
   protect tomorrow (blocker with live status, reasons in the user's
   words). Progress: day numeral and tree, growth rings, weekly
   checkup decision promoted above its evidence, then history heatmap,
   charts, patterns, milestones, metrics, history. Profile: identity
   line, open-build note in one line, appearance anchor, then ledger
   sections. One primary action per screen.
7. **Details.** Radius by size: controls and fields 10dp, selectors 8dp,
   heatmap cells 6dp, progress bars round by shape, no pill chips or
   buttons. Counts are quiet tabular text. Charts one accent each:
   mood line accent; SOS before-line neutral, after-line accent; count
   bars neutral with the leader accented; heatmap neutral steps with
   accent only on today and semantic error on reset days. Metrics are
   numbers only, label plus figure plus comparison. Active selector is
   a surface step, not a glow.
8. **Visuals.** No generated images; app screens do not need them. The
   moments are the product's own: Life Tree and growth rings on
   Progress, the letter set large in Journal, the breathing pacer, the
   continue title in Learn. Signature tree-ring arc reused for course
   and lesson completion in Learn. Empty states are one line of fact
   plus the next action, no stock icon art.
9. **Motion.** Nothing added. The breathing pacer keeps its phase tween
   because it explains the breath; no looping, floating, pulsing or
   entrance animation anywhere in these files.

## Checklist

- [x] Direction written above, every pass follows it
- [x] Spacing on the 4dp scale, equal things equal sizes
- [x] Icons, labels and numbers each in one aligned column
- [x] Neutral surfaces from the scheme, three text roles, one accent
- [x] No hue gradients, gradient text, glows, colored shadows or blobs
- [x] No emoji in the interface
- [x] One icon set at 18dp (play-control glyph excepted, noted above)
- [x] Weights 400-600, sentence case, no tracked uppercase, no italic
- [x] No exclamation marks, no trailing periods on short strings, no
      greeting headline, no unverified claims
- [x] Numbers in one format with tabular figures
- [x] Radius by size, nested radii consistent
- [x] Selection and active states read apart (surface step, SemiBold)
- [x] Buttons share the 10dp control radius
- [x] Moments are real product content (tree, rings, letter, pacer)
- [x] First screen of each tab composed around one decision
- [x] No looping or bouncy motion
- [x] Template check: swap the name and the screens still say urge,
      streak, tree rings, blocker and letter in the user's own words
- [x] Compile verified: `:app:compileDebugKotlin` BUILD SUCCESSFUL
      (Gradle 8.9, AGP 8.7.3 as upgraded by a parallel lane)
- [ ] Rendered preview checked on device (coordinator/Krish pick)

Paywall: route still compiles, nothing navigates to it, no gates added.
No INTERNET permission added. Theme picker: `ThemePickerPlaceholder()`
in Profile under an "Appearance" section, clearly marked for the
coordinator; no persistence implemented in this lane.
