# Canopy — Top 1% UI/UX & USP Roadmap

> **Goal:** Elevate Canopy from a clean, disciplined offline recovery app into a category-defining **top 1% UX** product.
> **Core USP:** **Situational empathy + tactile craft** — an offline-first sanctuary that *feels* the hour of the day, adapts its nervous system to yours, and protects your dignity during your hardest 10 minutes.
> **Last updated:** 2026-12-26

---

## 1. The 5 Signature USP Additions

### A. Invert SOS: "Breathe First, Log Later" (0.2-Second Crisis UX)
- **Current friction:** `SosCheckIn.kt` opens SOS with a form (intensity slider, 7 trigger chips, location note, ambient toggle) *before* breathing begins. During an 8/10 urge, reading and form-filling create drop-off friction.
- **Target UX:**
  - Opening SOS (from app, home widget, or Quick Settings tile) immediately dims into a dark, full-bleed **tactile breath ring + real bundled gong/nature audio + eyes-closed haptic cadence** (rising pulse on inhale, soft tick on hold, quiet release on exhale).
  - **Thumb Anchor:** *"Rest your thumb on the ring"* — holding the screen vibrates gently in sync with the exhale, giving restless hands a physical anchor.
  - Only *after* 45–60 seconds of down-regulation: surface **Voice Note / Clause 1**, then 1-tap physical reset, and log trigger + before/after intensity as a lightweight closing step.

### B. Proactive "Danger Window Mode" (The Killer USP)
- **Current state:** Canopy knows the user's danger window and displays it on the Day Arc, but the interface behaves identically all day. Afternoon windows also lack a reminder slot.
- **Target UX (3 automatic states around the user's hard hours):**
  1. **30 min before ("Prepare"):** `TodayScreen` elevates one clear primary action — **"Arm evening shield"** (turns on DNS VPN blocker for the window, queues chosen rescue, nudges phone-placement routine).
  2. **Inside the window ("Night Watch"):** UI softens into a quieter dusk posture, hides low-urgency sections (Tomorrow, Learn, Mind Points), and puts **Clause 1 + 1-tap SOS + Chosen Rescue** above the fold.
  3. **After the window ("Window Cleared" seal):** First open after surviving the danger window offers a quiet **press-and-hold "Cleared 22:00–00:00"** seal that visibly adds growth to the Life Tree.
- **Data fix:** Add a dedicated `dangerWindowReminder` slot in `Reminders` so **Afternoon** danger windows work identically to Morning/Evening/Late Night.

### C. Offline "Voice Note to Future Self"
- **Why:** Hearing your own calm voice from a strong day at 1 AM is a far stronger emotional circuit-breaker than reading text.
- **Target UX:**
  - During onboarding or right after a mood 4–5 check-in, prompt an optional 20-second local voice recording (`MediaRecorder` stored in private `filesDir` — 100% offline, zero cloud).
  - Surface a single quiet waveform play row inside SOS: *"Your voice · recorded on Day 4."*

### D. Dignified Privacy UX (Category Trust Moat)
- **Biometric unlock:** Add `BiometricPrompt` (fingerprint/face) alongside the PIN pad in `CanopyApp.kt` (SOS always remains unlocked and reachable).
- **App Switcher Privacy Blur:** Optional `FLAG_SECURE` toggle in Profile so Android Recents never exposes journal entries or SOS screens.
- **Discreet Mode:**
  - Neutral lock-screen notification copy toggle (*"Canopy · Evening note"* instead of *"SOS — ride the urge"*).
  - Optional alternate launcher icon & app alias (e.g., *Grove* or *Field Notes*) via `activity-alias`.
- **Compassionate Blocker Pause ("90-second cool-off"):** In addition to PIN/timer lock, allow a mode where pausing the local DNS VPN blocker requires **completing 60 seconds of breathing + reading Clause 1** — high friction against impulse without feeling punitive.

### E. Living, Interactive Life Tree (Illustration → Heirloom)
- **Tap-to-Inspect Tree View:** Tapping the Life Tree opens a serene full-screen inspection canvas:
  - Tap a **persimmon fruit** → view the milestone & date that earned it (*"Day 30 · Oct 14"*).
  - Tap a **fallen leaf** → view the honest reflection from that reset (*"History, not shame"*).
  - Scrub a subtle **time-of-day dial** → watch dawn/noon/dusk light shift across the foliage.
- **Live Growth Response:** Completing an exercise or check-in visibly animates leaf/ring growth.
- **Quiet Stage-Up Unveiling:** Crossing a tree stage (Seedling → Sprout → Sapling → Full Bloom) triggers a calm 2-second morph animation paired with the user's Day-1 letter (no confetti, pure editorial weight).
- **Anonymous Editorial Poster Export:** Export a minimalist card (Life Tree + growth rings + *"Day 30"*, no identifying recovery labels) to save or share.

---

## 2. Sensory & Micro-Interaction Craft (The Invisible 1%)

1. **Press-and-Hold Commitment Rituals (Somatic Anchoring):**
   - 900ms press-and-hold with a filling hairline ring + subtle escalating haptic feedback for 3 key moments: signing the onboarding contract, morning window pledge, and sealing *"I rode it out"* in SOS.
2. **Choreographed Screen Transitions (`CanopyApp.kt`):**
   - Replace instant route cuts with `AnimatedContent`: `220ms` fade-through between tabs, subtle horizontal slide for detail views, and a calm `380ms` dark-veil dissolve when entering SOS.
3. **Signature Haptic Vocabulary:**
   - Exercise check-off → crisp light tick.
   - Check-in saved → warm double-pulse.
   - Eyes-closed SOS breathing → distinct inhale / hold / exhale haptic cadence so the phone can rest face-down in the dark.
4. **Bundled Editorial Serif Font (Offline, ~60 KB):**
   - Upgrade `Type.kt` from stock Android `FontFamily.Serif` to a bundled open-source editorial serif (e.g., **Newsreader** or **Instrument Serif**) for display numerals, headlines, and quotes, paired with **Inter** or system sans.
5. **Tighter `TodayScreen` Hierarchy:**
   - Trim vertical sprawl (~10 stacked sections today) so above-the-fold holds strictly: **Life Tree + Time to Danger Window + Clause 1 + Single Next Action**. Collapse secondary blocks (*Tomorrow*, *Rewired*, *Freeze & Slips*) into a quiet expandable drawer or link to `Progress`.
6. **Global Persistent Audio Mini-Player:**
   - Lift `NowPlayingCard` from `LearnTools.kt` into `CanopyApp.kt` as a thin hairline bar above the bottom navigation whenever soundscapes or course audio are active.

---

## 3. Concrete Codebase Seams to Fix (High-ROI Polish)

| Area | File(s) | Current Seam | Fix |
|---|---|---|---|
| **Today Hero Double Arc & Unwired Tree** | `ui/screens/OnboardingToday.kt` (`TodayScreen`), `ui/components/LifeTree.kt` | `TodayScreen` renders `DangerArc` behind `LifeTree` while `LifeTree` defaults to `showDayArc = true`, and doesn't pass `dangerWindow`, `cleanDays`, or `slipDays` into `LifeTree`. | Unify into one single living arc and pass real `dangerWindow`, `cleanDays`, and `slipDays` into `LifeTree` so weekly rings, milestone fruit, and fallen leaves appear live on `Today`. |
| **SOS Placeholder Audio** | `ui/screens/SosCheckIn.kt` (`AmbientTonePlayer`) | SOS still plays a generated 196Hz/294Hz sine wave (*"Placeholder soft tone"*) despite real bundled gongs and R2 soundscapes already existing. | Wire SOS directly to `CanopyAudioPlayer` to play bundled `assets/audio/gongs/` and cached R2 ambient loops (Rain, Brown Noise, Ocean). |
| **Notification Icons & Lock-Screen Copy** | `notify/ReminderWorker.kt` | Uses stock `android.R.drawable.ic_dialog_info` / `ic_dialog_alert` and always displays *"SOS — ride the urge"* on the lock screen. | Replace with a custom Canopy monochrome vector icon, add a Discreet copy toggle, and support a 1-tap quick check-in action. |
| **Home Widget Dark Mode & Live Clock** | `widget/CanopyWidgetProvider.kt` | Hardcodes light Editorial hex colors (`0xFF1F1B16`) and doesn't refresh the sun dot across hours unless the app is opened. | Add dark/night palette support and a lightweight periodic WorkManager redraw so the sun dot moves across the day arc on the home screen. |
| **Blocker Positive Reinforcement** | `blocker/CanopyVpnService.kt`, `ProgressPaywallProfile.kt` | DNS VPN blocks domains silently without acknowledging urges deflected. | Track a privacy-safe aggregate daily/weekly count (zero domain logging) and display *"4 quiet saves this week"* on Blocker/Progress. |

---

## 4. Phased Implementation Plan

### Wave 1 — Instant "Feels Top 1%" Polish (1–2 days)
- [ ] Unify `TodayScreen` hero arc and wire real `cleanDays`, `slipDays`, and `dangerWindow` into `LifeTree`.
- [ ] Invert `SosScreen` to **Breathe First, Log Later** and replace `AmbientTonePlayer` with `CanopyAudioPlayer` (bundled gongs + cached nature loops) + eyes-closed haptics.
- [ ] Bundle an editorial serif font (`Newsreader` / `Instrument Serif`) into `res/font/` and wire into `Type.kt`.
- [ ] Add `AnimatedContent` screen transitions (including dark-veil dissolve into SOS) and lift global audio mini-player into `CanopyApp.kt`.
- [ ] Replace stock notification icons in `ReminderWorker.kt`, add **Discreet notification copy**, `FLAG_SECURE` app-switcher blur, and **Biometric unlock**.

### Wave 2 — The Uncopyable USP (3–5 days)
- [ ] Build **Danger Window Mode** (Prepare / Night Watch / Window Cleared press-and-hold seal) + dedicated afternoon/danger-window reminder slot.
- [ ] Add **Press-and-Hold commitment rituals** (onboarding contract sign, morning pledge, SOS *"I rode it out"* seal).
- [ ] Add **Compassionate Blocker 90s cool-off** pause flow + privacy-safe *"quiet saves"* counter.
- [ ] Tighten `TodayScreen` vertical hierarchy so above-the-fold is pure editorial calm.
- [ ] Upgrade `CanopyWidgetProvider` for dark-theme support and periodic day-arc clock updates.

### Wave 3 — Emotional Depth & Word-of-Mouth
- [ ] Build **Offline Voice Note to Future Self** (`MediaRecorder` local storage + SOS playback row).
- [ ] Build **Interactive Tree Inspection** screen (tap persimmon fruits & fallen leaves, time-of-day light scrub).
- [ ] Add **Quiet Stage-Up Unveiling** modal/moment and **Anonymous Editorial Poster Export**.
- [ ] Add optional **Discreet App Icon & Alias** switcher (`activity-alias`).
