# Canopy v3 unslop audit (synthesis)

Standard: unslop skill by Damir Sokolovsky (@heydamir), CC BY 4.0 —
https://github.com/heydamir/unslop — read and followed; it superseded
the local UNSLOP.md. Heavy slop, full process, direction wait skipped
(Krish: night mode, just do it). Lane audits with one line per sign in
references/signs.md: UNSLOP-AUDIT-lane-a.md (theme/components),
lane-b (onboarding/Today), lane-c (SOS/check-in), lane-d
(Learn/Tools/Progress/Profile).

## Direction (five lines)
- Product. Offline companion that helps one person stay quit, on
  their own phone, no account and no server.
- Character. Steady, plain-spoken, a little warm.
- World. A tree on a windowsill, a paper journal beside it, light
  moving across both through the day.
- Moments. The Life Tree under its day arc, and the streak figure
  set large. Color and craft live there, nowhere else.
- Signature. The day arc / day line: sun position, danger window and
  growth rings on one hairline dial; straightened into the quiz stem
  and contract timetable.

## Worst v2 tells found (all lanes)
Green hero card + amber everywhere competing with itself; hardcoded
palette unreachable by themes; ExtraBold + uppercase tracked eyebrows;
icons in 5 sizes / 3 colors; equal gaps, card-everything, pill radius
drift 14–24dp; filler copy, trailing periods, wordy buttons; hub/chip
dumping grounds (Tools tile grid, Learn chip filter); three competing
heroes in one card; dimension-bar/ring chart slop; fake default
reasons; template test failed (swap the name, screen still fits).
Not found: gradients, glow, glass, emoji icons, badges, exclamation.

## Nine passes, in order (whole app)
1. Spacing — 4dp grid, 24dp page edge, 20dp card padding, sections
   32–40, rows ≥48dp touch, section label 24 above / 8 below.
2. Color — one tinted neutral ramp per theme (warm Editorial/Dawn,
   ink Midnight, token values), surfaces neutral never green/brown
   wash, three text roles, one accent rarely (amber/brass/terracotta),
   Life Tree is the one bright element, hairlines at low opacity.
3. Icons — one outlined set, 18dp, muted text-role color, one column;
   type-only rows where icons added nothing.
4. Copy — plain, no exclamation, no hype, no greeting headlines,
   short labels, no trailing periods on short strings, numbers with
   references, concrete ("Urges peak 21:00–23:00 for you").
5. Type — token scale (meta 12/16, body 15/22, serif title 28/34,
   headline 36/40, streak numeral 64 tabular), weights 400–600,
   sentence case, no tracked uppercase, no italic emphasis.
6. Layout — one decision per screen, left-aligned asymmetric,
   containers last, hairline ledger rows, primary in thumb zone,
   Learn = editorial library, Tools = by moment, Profile = ledger.
7. Details — two radii per theme, nested radius math, quiet mono
   counts, one-accent charts, stat = number + label + reference.
8. Visuals — no generated filler; code-drawn Life Tree with day arc,
   danger segment, growth rings, fallen leaves for slips; breath
   ring in SOS; designed empty states with actions.
9. Motion — one easing cubic-bezier(0.22,1,0.36,1), 160–500ms,
   nothing loops or bounces; growth/breathing/progress only.

## Themes (Profile → Appearance, persisted)
- Editorial (default): warm paper ramp, amber accent, serif figures.
  Default because it is the direction's world at reading distance and
  the safest first impression in daylight.
- Midnight: ink ramp, near-black ground, brass accent, mono meta,
  dark-first. For the 23:00 urge moment.
- Dawn: warm paper, terracotta accent, serif headlines.
Each obeys the color pass: neutral surfaces, accent + tree carry the
world. Preview boards in previews/ (Today/SOS/Onboarding per theme,
plus hero directions A/B).

## Hero directions for Today
A. Living tree on danger arc (06:00–24:00 hairline, elapsed in text
   color, danger in the one accent, now-dot, mono times, user's own
   clause verbatim, serif streak ledger). Picked.
B. Editorial ledger + tree rings. Calm and printed, but rings encode
   history while 21:40 asks about the next two hours. Parked for
   Progress, where rings now carry rewired dimensions.

## Checklist
Direction written and followed; 4dp spacing; aligned columns; one
ramp/three text roles/one accent; no gradients/glow/emoji; one icon
set/size; type 400–600 sentence case; no exclamation/hype/greeting;
tabular numbers; nested radii; quiet counts; one-accent charts; hero
has a real moment; no looping motion; template check — the day arc,
contract clauses and breath ring only fit this product. Remaining
unchecked: device render (Krish morning pick), RTL/CJK n/a.
