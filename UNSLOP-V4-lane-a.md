# Canopy v4 unslop, lane A (theme / tokens / components / tree)

Standard: unslop by Damir Sokolovsky (@heydamir), CC BY 4.0 —
https://github.com/heydamir/unslop. Second cycle: Krish on v3,
"Good but lof ai slop run ai unslop skill". Clean-but-template is
the failure mode audited here. Direction as briefed: offline
companion helping one person stay quit; unhurried, exact about
hours, plain-spoken; tree on a windowsill, paper journal, light
moving through the day; Life Tree under the day arc and the
contract/streak ledger as moments; day arc / day line as the one
signature, only where it belongs. Editorial stays the default;
Midnight and Dawn remain switchable and persisted. No AI, no
community, no INTERNET, paywall off, seed content untouched.

Files owned and edited: ui/theme/{Color,Shape,Type,Theme,
CanopyThemeChoice}.kt, ui/components/{Components,DataDisplay,
LifeTree}.kt. No Gradle run (coordinator builds).

## New signs found in v3 (45, one line each)

1. Dawn ran a second radius system, 10/16 against 8/12 — Shape.kt
2. Panel radius collapsed into card, extraLarge = 12 — Shape.kt
3. HeroShape was a byte-identical alias of CardShape — Shape.kt
4. No nested-radius or track token, so screens improvised 4/6/10/50dp — Shape.kt
5. PillShape name kept template vocabulary alive at call sites — Shape.kt
6. Nearly every type role set at Medium; weight did SemiBold's shouting — Type.kt
7. Meta labels at Medium, so counts and times competed with body — Type.kt
8. titleLarge 17sp sat off the named scale — Type.kt
9. CanopyEyebrow / CanopyDisplayNumeral duplicated roles, a drift source — Type.kt
10. Faint text 4.31:1 on Editorial paper, under the 4.5 floor — Color.kt
11. Ink2 was a fourth text role beside Ink/Muted/Faint — Color.kt
12. Teal* token names survived the ramp they no longer describe — Color.kt
13. Four amber shades (Amber/Light/Strong/Deep) invited accent drift — Color.kt
14. AmberSoft/AmberPale tinted washes behind selected things — Color.kt
15. SuccessSoft green wash and DangerSoftBg clay wash in chrome — Color.kt
16. Glass tokens still exported, glass being a named slop sign — Color.kt
17. BorderStrong and scheme outlines heavier than hairline weight — Color.kt, Theme.kt
18. tertiary was leaf green in all six schemes, green in the chrome — Theme.kt
19. accentContainer was an amber/brass/terracotta wash per theme — Theme.kt
20. errorContainer one hardcoded clay for every scheme — Theme.kt
21. Dark scrim was pure black, outside every ramp — Theme.kt
22. Hairline on hero at 16% opacity, over the 6-10% band — Components.kt
23. Selected chip was an ink pill competing with the primary action — Components.kt
24. ProgressRing 112dp min, 6dp stroke, butt caps, accent on dark but ink on light — Components.kt
25. EmptyState defaulted to a stock Eco leaf glyph plus a primary button — Components.kt
26. HonestNote carried rule plus Info icon, two marks for one note — Components.kt
27. SectionTitle used headlineSmall, every section a headline — Components.kt
28. ScreenHeader back icon in primary tint, cramped 12dp vertical padding — Components.kt
29. Buttons used Material default content padding, untokenised — Components.kt
30. SecondaryButton was a filled card pretending to be a control — Components.kt
31. CanopyBadge set in labelMedium, meta at control weight — Components.kt
32. StatBlock borrowed the streak's displayLarge 40sp, heroes everywhere — DataDisplay.kt
33. ChartBars pill tops at 4dp, full-strength amber bar, 80dp one-off — DataDisplay.kt
34. ListRow 56dp one-off height, icon gap 12dp against the 8dp token — DataDisplay.kt
35. Eyebrow rule 24dp of decoration before a 12sp label — DataDisplay.kt
36. Canopy clusters were mirror pairs, a symmetric lollipop canopy — LifeTree.kt
37. Leaves fanned at equal angles from one stamped centre per cluster — LifeTree.kt
38. Fruit were glossy circles with a white specular dot — LifeTree.kt
39. Fruit arrived by stage and in the accent colour, competing with the sun — LifeTree.kt, CanopyThemeChoice.kt
40. Sun wore a halo ring; moon was a plain disc — LifeTree.kt
41. WarmLight/CoolLight hardcoded, ignoring Midnight and Dawn skies — LifeTree.kt
42. Midnight leaves were teal-green, a wash inside the moment — CanopyThemeChoice.kt
43. Trunk symmetric, limbs straight two-segment lines of equal weight — LifeTree.kt
44. Grass ticks in a row, fallen leaves symmetric, shadow a dark blob — LifeTree.kt
45. Growth rings perfect full ellipses at uniform alpha; danger arc round-capped with no bracket; ground a straight ruler with no soil or roots — LifeTree.kt

Not found in lane A files: gradients, glow (bar the sun halo),
emoji icons, uppercase tracked labels, exclamation, SemiBold
itself (its job was done by Medium everywhere), icon size drift
(already one 18dp), inline fontSize (already tokenised).

## Nine passes, in order

1. Spacing — rowMinHeight 56 and chartHeight 80 became CanopySpace
   tokens; ListRow icon gap 12 to the 8dp CanopyIcon.gap and its
   divider inset follows; ScreenHeader vertical padding 12 to 16
   with a 4dp title-to-subtitle gap; chip vertical padding 12 to 8
   inside the 48dp target; button content padding tokenised at
   20 by 12; no off-grid dp remains in lane A files (1-2dp hairline,
   rule and nudge excepted, 18dp icon size excepted).
2. Color — tertiary is a muted neutral in all six schemes; accent
   and error containers are neutral ramp steps, semantic colour
   survives only as ink; outlines lightened toward hairline weight;
   scrim from the ramp; legacy tokens Editorial-correct and
   documented, washes neutralised, Teal*/extra ambers/glass/Ink2
   deprecated, Faint darkened to 5.2:1 on paper (Ink 15.6, Muted
   6.7, AmberDeep 4.8, OnDarkMuted 6.9 on hero); hairlines are
   literally text colour at 8% on paper, 10% on hero; Midnight
   leaves de-tealed; fruit is persimmon/copper, distinct from the
   amber/brass sun; palette gained lightWarm/lightCool/sun/moon so
   each theme lights its own tree. Tree green is the moment and
   stays; no green or teal wash remains in any surface.
3. Icons — still one outlined set at 18dp in the muted role; the
   stock Eco glyph left EmptyState (icon only when a caller passes
   one that explains the empty thing); HonestNote lost its Info
   icon; back chevron muted; primary-button icon tinted to its
   ground explicitly.
4. Copy — no interface strings changed except accessibility text:
   DayLine and LifeTree descriptions state the hour and danger
   window plainly; theme character line now "Unhurried, exact
   about hours, plain-spoken"; token comments say what a value is
   for, in plain words, no hype.
5. Type — display, headlines, row titles and meta dropped from
   Medium to 400; hierarchy from size and colour; 500 survives on
   labelLarge (pressable) and titleLarge only; titleLarge 17 to
   18sp; meta tracking 0.12sp; CanopyTextSize names the sizes
   (12/13/15/20/24/32/40) so screens stop inventing inline
   fontSize or reaching for SemiBold. Tabular figures unchanged.
6. Layout — CanopyCard hero variant takes panel radius 16 against
   card 12; StatBlock figure displayLarge to displayMedium so one
   hero figure per screen; SectionTitle down to titleLarge;
   EmptyState action secondary; new DayLine component straightens
   the signature for contract/timetable/ledger surfaces — whole
   day hairline, lived part in text colour, bracketed danger
   segment, 6/12/18 ruler ticks, ground-ringed now-dot — while
   the arc stays with the tree, where it belongs.
7. Details — one radius system for all themes: CanopyRadius
   control 8, card 12, panel 16, nested(outer, padding) =
   max(4, outer - padding), trackShape full-round only for true
   tracks/rings; Material roles mapped extraSmall/small 8, medium
   12, large/extraLarge 16; HeroShape now 16, CardShape 12,
   PillShape deprecated resolving to control, TrackShape added;
   CanopyStroke hairline 1 / rule 2 / track 4; selected chip is a
   surface step with a firmer hairline; chart bars square-set with
   2dp tops, neutral at 24%, highlight in accent ink; ring thinned
   to track weight, round caps, accent ink on both grounds.
8. Visuals — the tree rebuilt in Canvas as the one bright element:
   leaning tapered trunk with root flare, root toes and bark lines
   following the lean; limbs taper, bow and fork twigs; canopy
   clusters irregular and unmirrored, each an under-canopy mass
   plus 8 back / 5 front asymmetric leaves at jittered angles,
   lengths and base points, lit from the sun's side and the top,
   shaded opposite, hour light from the theme palette; persimmon
   fruit with calyx and stem, only at clean-day milestones
   (7/30/60/90/180/365/545/730, stage fallback when cleanDays is
   null); crescent moon, sun disc ringed in hero ground, no halo;
   danger segment bracketed with radial end ticks, hour ticks
   every three hours; soil mound, hand-drawn ground line, growth
   rings as ground-plane arcs fading outward with the outer ring
   partial for the week in progress; fallen leaves at individual
   angles and shades; shadow a ground wash away from the sun.
   Quiet chrome everywhere else; no image generation.
9. Motion — one easing cubic-bezier(0.22,1,0.36,1) kept for ring
   and growth; staggerMs token added; nothing loops, pulses or
   bounces, including inside the danger window; DayLine static.

## API preservation

Every public composable/function/token signature screens compile
against is unchanged: CanopyTheme, CanopyThemeChoice, CanopyPalette
(four fields added with defaults), LocalCanopyPalette,
MaterialTheme.canopy, all Color.kt names, CanopySpace/CanopyIcon/
CanopyMotion members, CanopyShapes, CardShape, HeroShape,
PillShape, CanopyTypography, CanopyDisplayNumeral, CanopyEyebrow,
HairlineDivider, CanopyCard, PrimaryButton, SecondaryButton,
QuietButton, SectionTitle, ChipRow (both), ProgressRing,
EmptyState, ScreenHeader, CanopyBadge, HonestNote, Eyebrow,
StatBlock, ListRow, ChartBars, LifeTree, lifeTreeStageName.
Additions only: CanopyRadius, CanopyStroke, TrackShape,
CanopyTextSize, CanopySpace.s2/rowMinHeight/chartHeight,
CanopyMotion.staggerMs, DayLine. Editorial remains the default
choice and the LocalCanopyPalette fallback.

## Risks for the coordinator

- HeroShape value changed 12 to 16 and CanopyCard dark variant
  follows; screens hardcoding 12dp around a hero will mismatch by
  design — that is the radius fix landing.
- Deprecated legacy tokens will warn wherever screens still read
  Teal*/AmberSoft/Glass/Ink2; values are safe, warnings are the
  migration list. AmberSoft/SuccessSoft/DangerSoftBg are now
  neutral, so any screen leaning on their tint loses it on purpose.
- Type at 400 and StatBlock at 32sp will read quieter; if a screen
  compensated with SemiBold inline, it now stands out twice.
- EmptyState without an icon is shorter; screens passing no icon
  lose the leaf glyph and its 12dp spacer.
- Fruit now needs cleanDays milestones; a stage-5 tree with
  cleanDays under 7 shows no fruit. Callers should pass cleanDays.
- Tree and DayLine were not rendered (no Gradle in this lane);
  geometry is deterministic Canvas maths, but the canopy density,
  crescent cutout against non-hero grounds (showDayArc thumbnails
  on paper) and danger bracket legibility need the preview pass.
  The moon/sun ground ring assumes the hero surface behind the arc.
