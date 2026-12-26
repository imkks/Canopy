# Canopy v3 unslop audit — Lane A (design system, themes, components, Life Tree)

Design standard: unslop by Damir Sokolovsky ([@heydamir](https://x.com/heydamir)),
CC BY 4.0, https://heydamir.design/unslop. This audit and the Lane A code adapt
that skill; credit kept per license. It supersedes `../UNSLOP.md` where they differ.

Scope owned: `ui/theme/*` (Color, Type, Shape, Theme, new CanopyThemeChoice),
`ui/components/*` (Components, DataDisplay, LifeTree). Screens, AppViewModel,
data and manifest untouched. Paywall stays off, no INTERNET, v2 features stay.

## Direction (five lines, night mode, wait skipped)

- **Product.** An offline companion that helps one person stay quit, on their own phone, with no account and no server.
- **Character.** Steady, plain-spoken, a little warm.
- **World.** A tree kept on a windowsill, a paper journal beside it, light moving across both through the day.
- **Moments.** The Life Tree under its day arc, and the streak figure set large. Color and craft live there, nowhere else.
- **Signature.** The day arc over the tree: sun position, danger window and growth rings drawn on one hairline dial.

## Audit against signs.md, one line per sign

Verdicts are for Lane A files before this pass. "Coordinator" means the sign
lives in screens or app shell, outside Lane A ownership.

### Surfaces and color
- Hue gradients on backgrounds, cards, buttons: not in Lane A; teal ramp made surfaces read green instead, fixed by neutral ramps.
- Gradient text: not present; type tokens stay solid.
- Colored glows and glowing pills: not present; ProgressRing amber arc on tinted track was the nearest, now one accent on hairline.
- Radial washes and blurred blobs: not present.
- Neon or high-contrast colored borders: not present; borders now hairlines from the ramp.
- Many near-identical text tints: found, five green-grey text colors (Ink, Ink2, Muted, Faint, OnDarkMuted variants); now three roles per ramp.
- Every element highlighted: found, amber primary button plus amber ring plus amber fruit competed; accent now rare, tree moment leads.
- Glass cards: found as legacy GlassOnDark tokens; deprecated, surfaces plain with hairlines.

### Type
- Headings at weight 800 or 900: found, ExtraBold headlines and buttons; now 400 and 500 only.
- Uppercase tracked labels: found, Eyebrow and badge uppercased with 1.4sp tracking; now sentence case, zero tracking.
- Too many sizes and weights: found, 14 styles with bold everywhere; now token scale, two weights.
- Mixed number formats: partly, tabular only on display; now tabular on every style.
- Negative letter spacing on small text: not present; display-only tight tracking kept.
- Italic for emphasis: not present.

### Icons
- Emoji as icons: not in Lane A; coordinator to grep screens.
- Emoji in pills and counts: not present.
- Icons in many sizes and colors: found, 16/20/22/24/28dp and amber tints; now outlined set, 18dp, muted.
- Icons nudged off the column: found, ListRow 24dp icon with 14dp gap vs 20dp elsewhere; now one 18dp column, fixed gaps.
- Sparkle for AI: not present, and no AI in product.

### Spacing
- Arbitrary values: found, 6/10/14/18dp padding and radii, 22dp chevron, 9dp ring stroke; now 4dp grid tokens.
- Rows with different heights or gaps: ListRow was consistent; chip height and card padding now match the grid.
- Groups closer to neighbours than own items: SectionTitle had no spacing contract; now documented 24 above, 8 below.
- Uneven padding in sibling cards: CanopyCard 20 by 18; now one 20dp card padding.
- Big gap above a section, cramped below: coordinator, screen stacks; SectionTitle contract above is the fix to apply.

### Copy
- Greeting headlines: not in Lane A components; ScreenHeader doc now states title names the context. Coordinator checks screens.
- Exclamation marks: none in Lane A strings; rule documented in Components header.
- Changes without a reference: StatBlock had sublabel only; now change parameter expects a reference, like "Longest streak 21 days".
- Wordy placeholders: none in Lane A.
- Hype words: none in Lane A; badge and eyebrow docs rewritten plain.
- Trailing periods on labels and buttons: theme descriptions and labels carry none; multi-sentence notes keep theirs.
- Fake looking data: ChartBars and StatBlock render caller data only; empty chart renders nothing.

### Components
- Glowing pills for counts and status: found, CanopyBadge pill; now quiet meta text, no container.
- PRO, New, Beta badges: premium badge already rendered nothing (paywall off); kept that way.
- Every element a full pill: found, buttons, chips, badge all PillShape; now control radius 8 or 10, PillShape deprecated to 8dp.
- Charts with rainbow, glowing or pill bars and uppercase labels: found in part, amber highlight and rounded bars; now neutral steps, one accent bar, hairline baseline, sentence-case meta labels.
- Every chart in accent shades: found, primary at 28 percent alpha; now neutral ramp step.
- Sparklines and mini bars in stat cards: not present; StatBlock is label, figure, change.
- Equal cards side by side with same layout: coordinator, screen grids; CanopyCard framed=false supports breaking the grid.
- Logo as gradient tile with sparkle: not in Lane A.
- Logo mark as glossy orb: not in Lane A; tree is the flat mark.

### Landing pages and heroes (app equivalent: onboarding and Today hero)
- Pill badge above headline: not in Lane A; badge component no longer makes pills.
- Headline that fits any product: coordinator, onboarding copy.
- Gradient or shimmer headline: not present.
- Floating blobs and glowing lines behind hero: not present; day arc is a hairline dial with real data.
- Everything stacked and centered: found in EmptyState, centered with boxed icon; now left aligned on background.
- Three or more buttons stacked: Primary, Secondary and new QuietButton cap the hierarchy at one primary, one secondary, one quiet.
- Unverified social proof: not present; no invented numbers anywhere in Lane A.
- Parallax and floating on scroll: not present.

### Visuals
- Glossy blobs, orbs, nebulas as hero visual: not present; Life Tree is the concrete metaphor.
- Stock robots and glowing brains: not present.
- Text baked into an image: not present; tree is code-drawn, labels are real text.
- Visual with hard edge and different black: tree sits on palette hero or background with no rectangle of its own.
- A visual on every section: coordinator; showDayArc=false keeps small tree uses quiet.

### Motion
- Pulse or ping on things not live: not present, and danger window deliberately static.
- Transition-all and hover scale: not applicable on Android; press states are Material surface steps.
- Bouncy springs and overshoot: found in part, default tween easing; now one curve, cubic-bezier(0.22, 1, 0.36, 1).
- Everything flying in on load: not in Lane A; no entrance animations added.
- Parallax and floating loops: not present; tree stills after growth tween.

### Right to left
- RTL signs: not applicable yet, UI is English only; components use start-aligned rows and auto-mirrored back and chevron icons, so mirroring will mostly hold. Sentence-case labels also remove the tracking problem before it starts.

### Template look
- Pure grey page with old brand color on one button: avoided; warm and ink ramps tinted toward the world, accent from the world.
- Headline that fits another product: coordinator copy; direction nouns are tree, journal, day arc, danger window.
- Hero visual an empty box: Life Tree carries stage, hour, danger window, rings and slips, so it cannot be swapped into another product.
- Same layout, type and palette as every product: three themes differ in ramp tint, accent, type voice, radii and tree colors, all from the direction.

## Nine passes, in order

1. **Spacing.** `CanopySpace` 4dp scale (4 to 64) in Shape.kt. Card padding one value, 20dp. Page gutter 20dp. Section label contract 24 above, 8 below. All component padding, gaps and heights moved onto the grid; 18dp card padding and 14dp icon gaps gone.
2. **Color.** One tinted neutral ramp per theme from tokens.md: warm for Editorial and Dawn, ink for Midnight. Surfaces neutral, never a green or brown wash. Three text roles. One accent rarely: amber, brass, terracotta. Primary is ink on light Editorial, off-white on dark themes, terracotta on Dawn light. Every Material container role set so no default tint leaks; surfaceTint pinned. Legacy teal tokens retuned to warm neutral steps so unmigrated screens stop reading teal.
3. **Icons.** Material outlined, one size 18dp (`CanopyIcon`), muted text-role color, fixed gaps, one aligned column in ListRow. Boxed empty-state icon tile removed. Check icon in chips removed; selection is a surface step plus semantics.
4. **Copy.** Component docs and strings plain, sentence case, no exclamation marks, no greeting, no hype words, no trailing periods on labels. StatBlock change carries its reference. Theme labels and descriptions follow the same rules.
5. **Type.** Token scale in sp: display 40, title 28, figure 28, body 15, secondary 13, meta 12. Weights 400 and 500. Sentence case, zero tracking under 16sp, tabular figures everywhere. Editorial serif figures, Midnight sans display with mono meta, Dawn serif headlines. Eyebrow no longer uppercases.
6. **Layout.** Containers last: CanopyCard gains framed=false, HairlineDivider is the default separator, HonestNote is marginalia beside a rule, EmptyState left aligned under a hairline, ScreenHeader plain back button with hairline. One primary, one secondary, one quiet action.
7. **Details.** Two radii per theme: control 8 and card 12 (Editorial, Midnight), control 10 and card 16 (Dawn). Badge is quiet meta text. ChartBars neutral steps, one accent bar, baseline hairline. ProgressRing square caps, hairline track. Counts and meta in the meta role, mono on Midnight.
8. **Visuals.** Life Tree is the one bright element and now a living interface: day arc with sun or moon at the real hour, danger-window segment on the same arc, growth rings counting clean weeks, fallen leaves for slips, leaf light warm at dawn and dusk and cool at night, shadow falling away from the sun. Leaf and fruit colors come from the theme palette, so the moment carries each theme's world.
9. **Motion.** One easing curve and token durations in `CanopyMotion`: 160 press, 200 menu, 400 enter, 500 tree growth. Clusters unfurl as maturity crosses thresholds instead of popping by stage. No loops, no pulse, no bounce.

## Theme API for the coordinator

```kotlin
// Persist choice.storageKey in settings state. Restore with fromStorageKey.
CanopyTheme(
    choice = CanopyThemeChoice.fromStorageKey(state.themeKey),
    dark = state.darkOverride, // Boolean?, null = theme default
) { CanopyApp(...) }
```

- `enum CanopyThemeChoice { EDITORIAL, MIDNIGHT, DAWN }` in `ui/theme/CanopyThemeChoice.kt`, with `storageKey`, sentence-case `label`, plain `description`, `prefersDark` (Midnight true), and `fromStorageKey(String?)` falling back to EDITORIAL.
- `CanopyTheme(choice = EDITORIAL, dark: Boolean? = null, content)`. Null dark means Midnight dark-first, Editorial and Dawn follow system. Existing no-arg `CanopyTheme { }` compiles unchanged.
- Chrome colors: `MaterialTheme.colorScheme`. Moment colors: `MaterialTheme.canopy` or `LocalCanopyPalette.current` — hero, onHero, onHeroMuted, accent, onAccent, danger, leafDeep, leaf, leafLight, fruit, trunk, groundLine.
- Tokens: `CanopySpace`, `CanopyIcon`, `CanopyMotion` in Shape.kt. Radii and type follow the choice through MaterialTheme.shapes and typography.
- Life Tree: `LifeTree(stage, modifier, growth, hourOfDay = null, dangerWindow = null, cleanDays = null, slipDays = 0, showDayArc = true)`. Existing calls compile and already get time-of-day light. Pass dangerWindow like `20..22`, cleanDays for rings, slipDays for fallen leaves.
- SOS button: `PrimaryButton(text, onClick, accent = true)`, the one place the accent leads.
- New or changed components: HairlineDivider, QuietButton, CanopyCard framed flag, SectionTitle eyebrow, StatBlock change, ScreenHeader divider flag. All previous signatures still compile.

## Coordinator integration notes

- Screens hardcoding Cream, Forest, Ink, Amber and Teal tokens will not switch themes. They now render warm-neutral instead of teal, which is safe, but full theme switching needs migration to colorScheme and MaterialTheme.canopy. Biggest surfaces: OnboardingToday, SosCheckIn, CanopyApp hero and bottom bar.
- Duplicate private components in screens bypass this system: PPrimaryButton and PSecondaryButton in ProgressPaywallProfile, private Eyebrow in OnboardingToday and SosCheckIn (uppercase tracked, a sign), private SectionTitle and EmptyState in LearnTools. Replace with Lane A components.
- Pass real data into the tree on Today and Progress: dangerWindow from quiz profile, cleanDays from streak history, slipDays from relapse count. Without them the arc still shows time, rings fall back to stage count.
- Settings needs a theme row using CanopyThemeChoice label and description, plus dark override. Storage key is ready.
- PillShape and Glass tokens are deprecated. Remaining uses compile with warnings and render as control radius and flat tints.

## Final checklist

- [x] Direction written, every pass follows it
- [x] Spacing on the 4dp scale, equal things equal sizes
- [x] Icons, labels and numbers in aligned columns
- [x] One tinted neutral ramp per theme, three text roles, one accent with contrast
- [x] No hue gradients, gradient text, glows, colored shadows or blobs
- [x] No emoji in Lane A interface code
- [x] One icon set, one size, muted
- [x] Type for the character, weights 400 to 500, no uppercase tracked labels, no italic, no negative tracking on small text
- [ ] RTL: not applicable, English only; auto-mirrored directional icons used
- [ ] CJK: not applicable
- [x] No exclamation marks, trailing periods, greeting headlines or unverified claims in Lane A
- [x] Numbers tabular, one format
- [x] Nested radii: control and card radii per theme, inner never below 4
- [x] Row states read apart: selection is a surface step with semantics
- [x] Buttons share the control radius
- [x] Hero has a real visual with a moment: Life Tree day arc
- [ ] First screen composed as a whole: coordinator, Today layout
- [x] No looping or bouncy motion, one easing curve
- [x] Template check: day arc, rings and danger window only fit this product
- [ ] Story video: not requested
- [ ] Compile and preview boards: coordinator builds; Lane A checked mentally against existing call sites
