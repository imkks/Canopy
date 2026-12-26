# Canopy Resources Integration & Cloudflare R2 Plan

> **Living tracker** for migrating curated resources from the legacy QuitBuddy 1.4.0 server export (`canopy resources/export/server-export/`, 130.4 MB across 176 files) into **Canopy** (offline-first Android Kotlin app) — split between **small high-value assets bundled directly in the APK** and **heavy media staged for Cloudflare R2 optional offline packs**.
>
> **Last updated:** 2026-12-26 · **Content pack version:** `v2` (`seed-original+server-export-1.4.0`)

---

## 1. Executive Summary & Growth Value-Add

| Bucket | Scope | Size | Status | Why |
|---|---|---:|---|---|
| **Bundled in APK (Integrated now)** | 17 Learn articles, 39 starter blocked sites, 5 fitness programs (17 exercise guides), 5 breathing techniques + 4 real gong MP3s, 10 ambient catalog entries, 30-day dopamine detox chapter + worksheet, 14 curated check-in emotions | **+1.65 MB** (~90 KB JSON + 1.56 MB gong MP3s) | **Integrated & Ready to Push** | Massive Day-1 product depth & zero-friction onboarding while keeping APK lean (~8–10 MB) and **100% offline with zero `INTERNET` permission**. |
| **Cloudflare R2 Optional Offline Packs (Code wired, ready to upload)** | 4 downloadable packs: Nature Soundscapes (10 MP3 + 10 JPG), Voice-Guided Breathing (4 MP3 + 5 PNG), Workout Video Demos (15 MP4 + 29 JPG), 30-Day Detox Printable PDF (1 PDF) | **117.86 MB** (74 verified files) | **Code + Manifest + Staging Script Ready** | Zero egress fees on Cloudflare R2; users keep the tiny base APK and optionally download only the packs they want once for permanent offline use. |
| **Rejected / Excluded** | 50 "Reels Education" cards + 7 MB JPEGs, duplicate `.pdf.zip`, Lottie animation JSONs, AI therapist tab config, exchange rates, raw API dumps, RN Hermes bundle, extraction scripts | **~138 MB** (+125 MB duplicate `data/`) | **Excluded & Gitignored** | Protects Canopy's supportive non-shaming brand, avoids Google Play policy rejection, and prevents pushing 258 MB of raw dumps to Git. |

---

## 2. Resource-by-Resource Audit & Decision Matrix

| Source (`canopy resources/export/server-export/`) | Raw Size | Value Add | Decision | Exact Integration / Notes |
|---|---:|---|---|---|
| `learn/learn-courses.json` (6 free topics) + `learn/upsell-learn-courses.json` (11 upsell topics) | 71 KB | **Very High** — More than doubles Learn library (12 → 29 lessons); covers CSBD, dopamine loop, CBT self-sabotage, digital dopamine, relapse wave, procrastination, healthy intimacy. | **Integrated in APK** | Cleaned HTML → readable plain text, stripped duplicate `<h1>`, rebranded 2 `"QuitBuddy"` mentions → `"Canopy"`, added as `lesson-qb-01`..`lesson-qb-17` under `"Core recovery"` and `"Breaking the cycle"`. All 12 original seed IDs preserved. |
| `blocked-sites/merged-sites.json` (39 adult domains) | 1.6 KB | **Very High** — Eliminates empty-blocker friction on Day 1. | **Integrated in APK** | Added as `starterBlockedSites` in `assets/content.json`. Added one-tap `"Add 39 starter sites"` card on `BlockerScreen` (`AppViewModel.addStarterBlockedSites`, deduplicated atomic write). |
| `breathing/definitions.json` (5 techniques) + `breathing/media/gong-sounds/` (4 MP3s) | 8 KB JSON + 1.56 MB MP3s | **Very High** — Replaces dummy synth breathing tones with real, cycle-synced gong cues across 7 techniques. | **Integrated in APK** | Added `breathingTechniques` (7 techniques: Calm 4-4-6, Box 4-4-4-4, Sleep 4-7-8, Belly 4-6, Alternate Nostril, Pursed-Lip 4-8, Morning Refresh) with phase subtitles. Bundled 4 gong MP3s in `assets/audio/gongs/`. Updated `CanopyAudioPlayer` to play looping APK assets via `openFd()`. |
| `breathing/media/Instruction-voices/ENG/` (4 MP3s) + `breathing/media/image/` (5 PNGs) | 1.64 MB | **Medium-High** — Spoken English cues for eyes-closed practice. | **Cloudflare R2 (`breathing-voices`)** | Wired in `BreathingScreen`: when downloaded, shows a `Gong / Voice` toggle automatically. Normalized Turkish-encoded filename `english_diaph-canland%C4%B1r%C4%B1c%C4%B1.mp3` → `breathing/voices/english_diaphragmatic.mp3`. |
| `fitness/programs.json` (5 programs, 17 exercises) | 17 KB | **High** — Replaces 4 placeholder `seedWorkouts` with 5 structured bodyweight routines & clear form cues. | **Integrated in APK** | Added as `fitnessPrograms` in `assets/content.json` (typos fixed). Wired into `FitnessScreen` with timer, reps, and full form cues. |
| `fitness/media/` (15 MP4 videos + 29 JPG thumbnails) | 84.99 MB | **High** — Visual form guidance for workouts. | **Cloudflare R2 (`fitness-videos`)** | Too large for APK. Listed in `assets/media_catalog.json` with exact SHA-256 hashes; `FitnessScreen` detects cached videos automatically. |
| `background-music/` (10 MP3s + 10 JPGs) | 28.03 MB | **Very High** — Real nature loops (Rain, Forest, Fire, Ocean, River, Brown Noise, Lake, Wind, Space Waves, Morning Birdsong) replacing dummy synth. | **Split: Metadata in APK / Audio on Cloudflare R2 (`ambient-sounds`)** | Fixed upstream bug where id `311` (`birdsound.mp3`) was mislabelled `"Space Waves"` → renamed to `"Morning Birdsong"`. `BreathingScreen` plays cached R2 MP3s offline with graceful synth fallback until downloaded. |
| `ebook-detox/dopamine-detox.pdf` (45 pages) | 3.20 MB | **High (pages 1–5)** / Low (pages 6–45 blank logs) | **Split: Extracted text in APK / Printable PDF on Cloudflare R2 (`detox-pdf`)** | Distilled the actionable rules, timetable principle & Sunday review into **Chapter 4** (`ebook-01-ch4`) and **Worksheet `ws-07`** (*30-day dopamine reset plan*) (~6 KB!). Full printable 45-page PDF placed in `detox-pdf` R2 pack. Duplicate `.pdf.zip` (2.7 MB) **skipped**. |
| `mood/emoji-data.json` (59 items) | 12 KB | **Medium** — Richer emotional vocabulary for evening check-in. | **Curated subset integrated in APK** | Expanded `EmotionOptions` in `SosCheckIn.kt` (8 → 14 clean, non-emoji labels). Fixed upstream `"Finullce"` typo; excluded emojis (per Canopy UNSLOP rules) and clinical/self-harm items (`Self-harming`, `Panic attacks`). |
| `reels/reels-education.json` (50 cards) + `reels/media/images/` (50 JPEGs) | 7.21 MB | **Negative / Harmful as-is** | **REJECTED (Do NOT ship)** | **Critical safety & Play-policy block:** Copy contains shaming, fear-mongering, and policy-violating lines (*"more likely to view children in sexual ways"*, *"contemplate suicide"*, *"Becoming a monster?"*, *"rape videos"*). Directly violates Canopy's non-shaming recovery philosophy and risks Google Play rejection. If a swipeable insight deck is desired later, author fresh, evidence-based, compassionate cards. |
| `breathing/media/animation-json/` (5 Lottie JSONs) | 573 KB | Low | **Skipped** | Canopy already has a clean native Compose breathing ring (`BreathingScreen`) with zero Lottie dependency. |
| `app-config/` (`ai-tab.json`, `get-app-management.json`), `translations/`, `raw/`, `work/`, `scripts/`, `data/` | ~133 MB+ | None (cloud/RN legacy) | **Excluded & Gitignored** | Not needed for offline Kotlin Canopy. `canopy resources/` and `cloudflare-r2-upload/` are in `.gitignore` so secrets/device IDs/258 MB of media never get pushed to Git. |

---

## 3. Code & Asset Changes Made in This Repo

### Bundled Assets Added / Updated
- [content.json](file:///Users/krish/Developer/Canopy/app/src/main/assets/content.json) — upgraded to `v2` (157 KB):
  - `lessons`: 12 → **29** (+17 QuitBuddy recovery articles, HTML cleaned, Canopy-branded)
  - `worksheets`: 6 → **7** (+`ws-07`: *30-day dopamine reset plan*)
  - `ebookChapters`: 3 → **4** (+`ebook-01-ch4`: *Chapter 4: The 30-day dopamine reset*)
  - `starterBlockedSites`: **39** adult domains
  - `fitnessPrograms`: **5** bodyweight programs (**17** exercises)
  - `breathingTechniques`: **7** guided breathing techniques
  - `ambientTracks`: **10** ambient soundscape catalog entries
- `app/src/main/assets/audio/gongs/` — **4** cycle-synced gong MP3s (1.56 MB total):
  - `gong-478.mp3` (19s, 469 KB)
  - `gong-diaphragm-refreshing.mp3` (10s, 253 KB)
  - `gong-notrill.mp3` (22s, 541 KB)
  - `gong-pursedlips.mp3` (12s, 301 KB)
- [media_catalog.json](file:///Users/krish/Developer/Canopy/app/src/main/assets/media_catalog.json) — 14.8 KB catalog of all 4 Cloudflare R2 packs (74 files, exact byte sizes & SHA-256 digests).

### Kotlin Code Updated / Added
- [Models.kt](file:///Users/krish/Developer/Canopy/app/src/main/java/com/krish/canopy/data/Models.kt) — added `FitnessExercise`, `FitnessProgram`, `BreathingPhase`, `BreathingTechnique`, `AmbientTrack` and extended `ContentPack` (backwards-compatible defaults).
- [ContentLoader.kt](file:///Users/krish/Developer/Canopy/app/src/main/java/com/krish/canopy/data/ContentLoader.kt) — tolerant parser for all new `content.json` sections.
- [MediaPacks.kt](file:///Users/krish/Developer/Canopy/app/src/main/java/com/krish/canopy/data/MediaPacks.kt) — **NEW**: `CloudflarePackConfig`, `MediaPackStore` (local `filesDir/media_packs/` resolution, pack status, delete), and zero-dependency `MediaPackDownloader` (HTTPS + SHA-256 check + atomic `.tmp` rename).
- [CanopyAudioPlayer.kt](file:///Users/krish/Developer/Canopy/app/src/main/java/com/krish/canopy/audio/CanopyAudioPlayer.kt) — added bundled APK `assetPath` playback (`openFd`) and `looping` support alongside downloaded R2 `filePath` and synth fallback.
- [AppViewModel.kt](file:///Users/krish/Developer/Canopy/app/src/main/java/com/krish/canopy/ui/AppViewModel.kt) — added `addStarterBlockedSites(domains)` for one-tap deduplicated guard setup.
- [LearnTools.kt](file:///Users/krish/Developer/Canopy/app/src/main/java/com/krish/canopy/ui/screens/LearnTools.kt) — wired:
  - `BlockerScreen`: one-tap `"Add 39 starter sites"` card
  - `BreathingScreen`: 7 techniques, phase subtitles, bundled looping gong cues, automatic R2 voice toggle, 10 ambient soundscapes (R2 cached MP3 or synth fallback)
  - `FitnessScreen`: 5 real programs & 17 form-guided exercises with R2 video cache awareness
  - `ToolsScreen`: updated accurate subtitles for Breathing & Move
- [SosCheckIn.kt](file:///Users/krish/Developer/Canopy/app/src/main/java/com/krish/canopy/ui/screens/SosCheckIn.kt) — expanded `EmotionOptions` from 8 to 14 balanced, non-emoji labels.
- [ProgressPaywallProfile.kt](file:///Users/krish/Developer/Canopy/app/src/main/java/com/krish/canopy/ui/screens/ProgressPaywallProfile.kt) — added `"Offline media packs"` section showing all 4 Cloudflare R2 packs, local storage status, and Download/Remove actions once `CloudflarePackConfig.BASE_URL` is set.
- [build.gradle.kts](file:///Users/krish/Developer/Canopy/app/build.gradle.kts) — added `androidResources { noCompress += "mp3" }` so `assets.openFd()` works reliably on all Android builds.
- [sync_resources.py](file:///Users/krish/Developer/Canopy/scripts/sync_resources.py) — reproducible script to regenerate `content.json`, `media_catalog.json`, bundled gongs, and stage `cloudflare-r2-upload/`.
- [.gitignore](file:///Users/krish/Developer/Canopy/.gitignore) — ignores `canopy resources/`, `cloudflare-r2-upload/`, and `.DS_Store`.

---

## 4. Cloudflare R2 Rollout Plan (Exact Steps to Go Live)

### Step 1 — Stage the curated Cloudflare R2 directory locally
Run from the repo root:
```bash
python3 scripts/sync_resources.py --stage-r2
```
This creates `cloudflare-r2-upload/` (gitignored) containing **74 SHA-256-verified files (117.86 MB)** + `manifest.json` with this exact bucket key layout:
```text
cloudflare-r2-upload/
├── manifest.json
├── ambient/
│   ├── audio/          (10 MP3 files, 27.1 MB)
│   └── images/         (10 JPG files, 0.9 MB)
├── breathing/
│   ├── voices/         (4 English MP3 files, 1.55 MB)
│   └── images/         (5 PNG files, 0.09 MB)
├── fitness/
│   ├── videos/         (15 MP4 files, 84.07 MB)
│   └── images/         (29 JPG files, 0.92 MB)
└── docs/
    └── dopamine-detox.pdf  (1 PDF file, 3.20 MB)
```

### Step 2 — Create R2 bucket & upload to Cloudflare
1. In Cloudflare Dashboard → **R2 Object Storage** → Create bucket (e.g., `canopy-assets`).
2. Attach a custom domain (e.g., `https://assets.yourcanopydomain.com`) — avoids `r2.dev` rate limits and gives Cloudflare edge caching (`Cache-Control: public, max-age=31536000, immutable`).
3. Upload with `rclone` (fastest for 74 files):
   ```bash
   rclone copy cloudflare-r2-upload/ r2:canopy-assets/ --transfers=8 --progress
   ```
   *(Or use `wrangler r2 object put` in a loop.)*
4. Spot-check one file:
   ```bash
   curl -I https://assets.yourcanopydomain.com/manifest.json
   ```

### Step 3 — Activate Cloudflare R2 downloads in Canopy (2-line change)
1. In [MediaPacks.kt](file:///Users/krish/Developer/Canopy/app/src/main/java/com/krish/canopy/data/MediaPacks.kt), set:
   ```kotlin
   const val BASE_URL: String = "https://assets.yourcanopydomain.com"
   ```
2. In [AndroidManifest.xml](file:///Users/krish/Developer/Canopy/app/src/main/AndroidManifest.xml), decide on the permission tradeoff:
   - **Recommended for Cloudflare R2:** Add `<uses-permission android:name="android.permission.INTERNET" />` and document clearly in Profile & Play Data Safety: *"No accounts, no analytics, no tracking — network access is used strictly when you tap Download on an optional offline media pack from our static CDN."*
   - **Alternative (zero `INTERNET` permission forever):** Package the 4 packs as Google Play On-Demand Asset Packs (Play Asset Delivery) instead of Cloudflare R2 — note this ties distribution to Google Play only and doesn't work for sideloaded/F-Droid/iOS builds.
3. Optional v2.1 UI polish once R2 is live:
   - Add an inline `VideoView` / ExoPlayer modal inside `FitnessScreen` when an exercise's cached MP4 exists.
   - Add a `"View printable PDF"` button in `EbookScreen` opening the cached `docs/dopamine-detox.pdf` via `FileProvider` or `PdfRenderer`.

---

## 5. Pre-Push Checklist

- [x] Small, high-value resources integrated into `assets/content.json` and `assets/audio/gongs/` (+1.65 MB total)
- [x] Zero `"QuitBuddy"` brand strings leaked into `content.json`
- [x] Harmful/shaming `reels-education.json` explicitly excluded
- [x] `canopy resources/` and `cloudflare-r2-upload/` added to `.gitignore` (verify with `git status` before pushing!)
- [x] Cloudflare R2 `media_catalog.json` + `MediaPackStore` + `MediaPackDownloader` + Profile UI wired
- [x] Unit tests & debug APK build verified (`48/48` tests passing via `./gradlew testDebugUnitTest assembleDebug`)
- [ ] Upload `cloudflare-r2-upload/` to Cloudflare R2 & flip `CloudflarePackConfig.BASE_URL` when ready
