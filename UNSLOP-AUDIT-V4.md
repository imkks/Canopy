# Canopy v4 unslop audit (second cycle, synthesis)

Standard: unslop skill by Damir Sokolovsky (@heydamir), CC BY 4.0 —
https://github.com/heydamir/unslop — read and followed literally:
signs audit, direction five lines, nine passes in order, checklist.
Krish on v3 (2026-12-26 12:22 IST): "Good but lof ai slop run ai
unslop skill". Verdict accepted: v3 was clean but template. Heavy
slop, full process, direction wait skipped (Krish: just run it).
Editorial stays default (Krish chose it); Midnight/Dawn switchable
persisted. No INTERNET, paywall off/unreachable, seed content stays,
no AI/community, no generated images — moment built in code.

Lane audits, one line per sign with file/screen:
UNSLOP-V4-lane-a.md (theme/components/tree, 45 signs),
lane-b (onboarding/Today/SOS/check-in, 48), lane-c
(Learn/Tools/journal/blocker/Progress/Profile, 50), lane-d
(shell/nav/PIN/widget/notifications, 32). Total 175 signs v3 left.

## Direction (five lines)
- Product. Offline companion that helps one person stay quit, on
  their own phone, no account and no server.
- Character. Unhurried, exact about hours, plain-spoken.
- World. A tree on a windowsill, a paper journal beside it, light
  moving across both through the day.
- Moments. The Life Tree under its day arc; the contract/streak
  ledger. Richness lives there, chrome stays quiet.
- Signature. The day arc / day line — sun position, danger window,
  growth rings — only where it belongs: Today, contract timetable,
  quiz stem, Tools by hour, blocker schedule, widget miniature.

## What was still slop in v3 (worst, by lane)
- Shell never got the memo: "Welcome back" greeting, ExtraBold,
  "Unlock", amber pill nav indicator, filled 24dp icons, hardcoded
  Editorial tokens so Midnight/Dawn never reached nav/PIN; widget
  emoji + uppercase bold wordmark on old forest-teal; launcher and
  colors.xml on the old palette (lane D).
- Weight shouting by other means: 99 SemiBold uses app-wide, then
  Medium on nearly every type role; private type scales in screens
  bypassing themes; 80+ inline fontSize in secondary screens.
- Radius anarchy: 4/6/8/10/12/16/50dp, Dawn running a second system,
  pill bars, filled pacer/play discs, selected chip as ink pill.
- Color in chrome: leaf-green tertiary in all six schemes, amber/
  clay container washes, glass tokens still exported, four amber
  shades, hairlines over the 6–10% band, Faint text under 4.5:1.
- Tree was clip-art: mirror-pair lollipop canopy, equal-angle leaf
  fans, glossy fruit with specular dot in the accent colour, sun
  halo, plain-disc moon, hardcoded light colours.
- Template copy/layout: welcome stat ledger (18/1/0), Today never
  stated the countdown, invented placeholder letter in SOS, bar-chart
  decoration, equal-weight lists everywhere, 26 Card/Chip refs and
  chip hubs in Learn/Tools, "If this stays empty, restart the app"
  empty states, generic notification copy.
- Chart slop: eight data visuals competing, pill-top bars, stat
  figures borrowing the streak's size, no references on numbers.

## Nine passes, in order (whole app)
1. Spacing — 4dp grid enforced (52/54/50→48 controls, 14→12, 13→12,
   6→8, 7→8, 2dp gaps→4, dead band 160→128); grouping rhythm varied
   so sections read; section label 24 above / 8 below.
2. Color — one tinted neutral ramp per theme; tertiary green and
   container washes removed; washes/glass/extra ambers deprecated;
   hairlines text colour at 8% (10% hero); three text roles, Faint
   raised to 5.2:1; one accent only where it means something
   (danger segment, SOS decision, now-dot, weakest ring).
3. Icons — outlined set, 18dp, muted role, one column; filled icons
   (133 refs secondary) converted; decorative icons dropped (Eco
   leaf, chevrons, trophies, widget emoji); "Done" is a word.
4. Copy — no greeting, no exclamation, no hype ("Unlock" → "Open
   Canopy"); product nouns everywhere: "4 h 12 min to 19:00",
   "It is 21:40. How strong is it", "Tonight, day N", clauses titled
   by hour, Tools by Right now/Tonight/Before tomorrow; numbers
   carry references from real rows ("1 fewer than last week");
   nothing invented; designed empty states with real actions.
5. Type — SemiBold/Bold/ExtraBold gone (400/500, 600 nowhere in UI);
   private scales deleted, all roles via MaterialTheme.typography so
   all three themes reach every line; inline fontSize removed;
   sentence case; tabular figures; one hero figure per screen.
6. Layout — one decision per screen; Today hero is the countdown
   above the arc with contract clause verbatim below; Learn editorial
   library (continue before tonight), Tools by hour, Progress checkup
   decision first then rings, Profile contract ledger, PIN gate is a
   left-aligned journal page headed "Day N"; containers last,
   hairline ledger rows replace cards/chips.
7. Details — one radius system all themes: control 8 / card 12 /
   panel 16, nested = max(4, outer − padding), full-round only for
   true tracks/rings; selectors are text + accent rule; quiet mono
   counts; one main chart per screen (growth rings on Progress, SOS
   intensity secondary), one accent per chart, square-set bars.
8. Visuals — tree rebuilt in Canvas: leaning tapered trunk, root
   flare, forking limbs, unmirrored irregular layered canopy lit
   from the sun's side, persimmon fruit only at clean-day milestones
   (7/30/60/90/180/365/545/730), crescent moon, bracketed danger
   segment, 3-hour ticks, soil mound, growth rings with partial
   outer ring for the week in progress. New DayLine component (arc
   straightened) for contract/ledger/blocker/widget surfaces.
9. Motion — one easing cubic-bezier(0.22,1,0.36,1), CanopyMotion
   tokens throughout, nothing loops/pulses/bounces; breath ring,
   arc and growth keep explanatory motion only.

Hero polish pass 2 (lane B): Today lower half re-audited —
affirmation demoted to tonight margin note, tomorrow rebuilt as
ledger rows, freeze to meta footnote; welcome/contract trees shrunk
so timetable/statement lead; SOS action rows compacted.

## Checklist
- [x] Direction written, every pass follows it
- [x] 4dp spacing, equal things equal sizes (18dp icons, 1–2dp
      hairlines/nudges excepted)
- [x] Icons, labels, numbers in aligned columns; tabular figures
- [x] One ramp, three text roles, one accent, contrast ≥4.5
- [x] No hue gradients, gradient text, glows, blobs (grep verified)
- [x] No emoji in interface (grep verified, incl. widget)
- [x] One icon set, 18dp, muted role
- [x] Type 400/500, sentence case, no tracked uppercase, no italic
- [x] No exclamation, no greeting headline, no unverified claims,
      no trailing periods on short strings (grep verified)
- [x] Nested radii from one token system
- [x] One primary action per screen, thumb zone
- [x] Hero has a real moment (tree + day arc), no filler
- [x] No dead empty band composed into hero screens
- [x] No looping/bouncy motion, one easing
- [x] Template check: countdown-to-danger-window, hour-titled
      contract clauses, breath ring and day line only fit this
      product; swapping the name breaks the copy
- [ ] Device render — Krish S23 feel check still owed; preview
      boards are PIL design renders, not screenshots
- [ ] RTL/CJK — n/a this cycle (English seed content)

## Remaining honest gaps
- Content still seed/dummy by direction; export integration last.
- Blocker DNS forwarding unverified on S23; notification copy cannot
  name the hard hour until scheduling passes it (not invented).
- Widget arc uses fixed Editorial colours (widgets cannot read the
  in-app theme); hard-hours segment now wired from contract answers.
- Deprecated legacy tokens remain exported for compatibility; screens
  migrated, warnings are the remaining list.
- Tree/DayLine legibility (canopy density, crescent on non-hero
  grounds, danger brackets) needs the device pass.
