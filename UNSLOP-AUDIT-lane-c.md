# Unslop audit — Lane C: SOS + Check-in (`ui/screens/SosCheckIn.kt`, v2 → v3)

Method: unslop skill by Damir Sokolovsky ([@heydamir](https://x.com/heydamir),
https://heydamir.design/unslop), CC BY 4.0 — credit kept here and in the
source header. Tokens translated px → dp 1:1. Wait step skipped per
coordinator instruction ("just do it"). Heavy slop → full nine passes.
Features, order and wiring stay; presentation changes.

## Direction (five lines)

- **Product.** Offline quit companion: SOS rides out an urge in about three
  minutes, check-in logs the day in ten seconds, nothing leaves the phone.
- **Character.** Calm, exact, a little warm.
- **World.** A forest at night and a paper journal by day — dark ground for
  the 11 pm urge, cream page for the evening log.
- **Moments.** The breathing ring in SOS; the Life Tree on the outcome
  screen. One bright element per screen, quiet chrome around it.
- **Signature.** The ring — breath pacer, intensity-scale thumb and radio
  mark are the same ring at three sizes.

## Audit — signs found in v2, one line each (signs.md order)

Surfaces and color:
- Every element highlighted, nothing stands out — amber on slider, chips, icons, stats, chart, buttons at once.
- Glass-adjacent dark cards stacked on dark ground (`DarkCard` on `Forest`) — plain surface + hairline instead.
- Many near-identical tints for text (`Ink`, `Muted`, `OnDark`, `OnDarkMuted`, `Teal700` as text) — three text roles.
- Hardcoded palette (~200 raw token refs) breaks dark mode and the theme retune — colorScheme roles only.
- Colored borders at full strength on selected cards — hairline + one accent.

Type:
- Headings at weight 800 (`ExtraBold` 32–36sp everywhere) — size and color for hierarchy, weights ≤600.
- Uppercase tracked eyebrow labels (`SOS · RIDE THE URGE`, 1.6sp tracking) — sentence case.
- Too many sizes/weights hardcoded per call site (12–36sp ad hoc) — theme type scale only.
- Numbers in mixed formats (`7/10`, `Step 4 of 6`, `Stage 3 of 6`, stat cells) — one format, tabular.

Icons:
- Icons in many sizes and colors (16–28dp; amber, teal, muted) — one size (20dp), text-role color.
- Decorative icons before every label (heart per reason, bolt, lock, bell, trend) — drop what adds nothing.
- Sentiment faces boxed as mood picker — word scale instead.

Spacing:
- Arbitrary values off the 4dp rhythm (10, 14, 18, 22dp paddings/gaps) — 4dp grid.
- Groups closer to neighbours than own items (one mega-card in check-in) — space shows grouping, hairlines between groups.
- Primary action buried below scrolling content — pinned in the thumb zone.

Copy:
- Hype/vague headlines ("Name it to tame it", "Change the scene, change the state") — plain, specific words.
- Trailing periods on headlines and labels — none on short strings.
- Filler reassurance ("that counts more than you think", "shoulders down, jaw loose") — cut.
- Fake data as the user's own (`reasonsOrDefault()` invents three reasons) — honest empty state with an action.
- Wordy placeholders and labels ("Anything else going on? (optional)") — short labels.

Components:
- Every element a pill or rounded card (radii 14/16/20/50 ad hoc) — radius by size, containers last.
- Equal cards side by side / stacked (8 identical action cards, 3 stat cells) — one suggested action, rest subordinate; stats as a sentence.
- Chart bars in two saturated hues with legend chips — one accent series, one neutral, quiet labels.
- Glowing-pill step dots — quiet "2 / 6" text + hairline segments.

Visuals:
- Three concentric rings where only the disc moves — one ring that is the pacer.
- Wave visualisation boxed in a card with progress bar + timer + prompt competing — one line, one prompt, one time.

Motion:
- `animateFloatAsState` restarted per breath phase (radius jumps on pause/pattern change) — continuous radius from elapsed time, sine ease.
- No entrance/looping decoration found — keep it that way; pacer and wave are finite, functional motion.

Template look:
- Swap the name and it fits any habit app — direction (ring, tree, night ground, user's own words) must carry identity.

Not found: gradients, gradient text, emoji icons, sparkle badges, greeting
headline, exclamation marks, unverified claims. RTL/CJK references not
applicable to this en-only lane.

## Nine passes (in order) — per-pass report appended after build

1. Spacing · 2. Color · 3. Icons · 4. Copy · 5. Type · 6. Layout ·
7. Details · 8. Visuals · 9. Motion. Then checklist.

## Per-pass report (what changed, in pass order)

1. **Spacing.** Everything on the 4dp grid (24dp page edge, 16dp between
   groups, 8dp inside groups, 48/52/56dp targets). One stage scaffold for
   all SOS stages + check-in, so rhythm is identical everywhere. Primary
   action pinned in the bottom thumb zone instead of after scroll content.
2. **Color.** Neutral grounds from `colorScheme` roles only: night stages
   on `inverseSurface`, day stages + check-in on `background`. One accent
   (`inversePrimary` at night, `secondary` by day) marks selection, the
   ring and the one number that matters. Three text roles (fg / muted /
   accent). Hairlines at 18% on night ground, `outlineVariant` by day.
   No raw color tokens, no gradients, no glow. Richness lives in the two
   moments: breath ring and Life Tree.
3. **Icons.** Five icons total (back, close, check, volume on/off), all
   20dp, text-role color, 8dp gap to label. Decorative per-row icons and
   sentiment faces removed; mood is a word scale.
4. **Copy.** No exclamation marks, no hype, no trailing periods on
   headlines/labels/buttons. "How strong is it", "Follow the ring", "Do
   one thing", "Today, in ten seconds". Fake default reasons deleted —
   honest empty state with a Journal action; placeholder letter labelled.
   Tomorrow hook is concrete, built from when/why/danger-window answers.
5. **Type.** Theme scale only, no hardcoded sp. Serif display for stage
   headlines and numerals (tabular via theme), sentence-case labels,
   weights ≤600 in this file, hierarchy by size and color. Letter and
   tomorrow hook set in serif as the editorial moment.
6. **Layout.** One decision per stage; content on the ground with
   hairlines, zero cards in the file. Suggested action first for the
   known trigger, rest subordinate. Check-in detail (when/why/where,
   urge scale) only appears when tempted.
7. **Details.** Radius by size: 8dp rows, 10dp chips/controls, 12dp
   outline button, 16dp tap surfaces; shared PrimaryButton keeps its
   pill. Step count is quiet text ("2 / 6") over hairline segments.
   Trend chart: accent start bars, neutral end bars, quiet labels, one
   summary sentence. Stats are a sentence, not stat cells.
8. **Visuals.** No generated image needed — app screen; moments come
   from the product: the breath ring (one ring + faint shore hairline)
   and the existing Life Tree. Wave is one accent line with a ring
   marker. Ring motif repeats as scale thumb and radio mark.
9. **Motion.** No looping/bouncy/entrance motion. Breath ring radius is
   continuous from elapsed time with sine ease; wave is a finite 90s
   exercise; both pause on tap. Haptic choreography: long pulse on
   inhale and completion, tick on hold/exhale and per intensity integer.

Second polish pass (after first build): re-grepped for raw colors,
hardcoded sp, ExtraBold, uppercase labels, off-grid spacing, icon sizes
and headline periods; fixed 6dp segment gap → 8dp, centered the
breathing eyebrow with its headline, confirmed 28 accessibility labels,
slider semantics (`setProgress`) on the custom intensity scale, ≥48dp
targets throughout.

## Checklist

- [x] Direction written, every pass follows it
- [x] Spacing on 4dp scale, equal things equal sizes
- [x] Icons, labels, numbers in aligned columns
- [x] One neutral ramp (theme roles), three text roles, one accent
- [x] No hue gradients, gradient text, glows, colored shadows, blobs
- [x] No emoji in the interface
- [x] One icon set, one size (20dp)
- [x] Type from theme, weights ≤600 here, no uppercase tracked labels, no italic
- [x] No exclamation marks, no trailing periods on short strings, no greeting headline, no unverified claims
- [x] Numbers in one format (x of 10, x / 6), tabular via theme
- [x] Radius by size, nested radii consistent
- [x] Selection states read apart (accent fill + check / ring mark)
- [x] Buttons share control radius (shared PrimaryButton unchanged)
- [x] Moment per screen: breath ring / Life Tree; no filler visual
- [x] First screen composed as a whole, primary in thumb zone
- [x] No looping or bouncy motion; finite functional motion only
- [x] Template check: ring signature, night ground, user's own reasons/letter, trigger-specific suggestion — would not fit another product unchanged
- [ ] Compile green — see coordinator note in lane report (parallel-lane daemon contention)
