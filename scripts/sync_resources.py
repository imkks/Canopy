#!/usr/bin/env python3
"""
Syncs curated resources from `canopy resources/export/server-export/` into:
  1. `app/src/main/assets/content.json`       (small text/JSON resources bundled in APK)
  2. `app/src/main/assets/audio/gongs/*.mp3`  (4 cycle-synced breathing gong cues, 1.5 MB)
  3. `app/src/main/assets/media_catalog.json` (Cloudflare R2 pack manifest w/ SHA-256)
  4. Optional `--stage-r2`: builds `cloudflare-r2-upload/` ready to upload to R2.

Run from the repo root:
    python3 scripts/sync_resources.py
    python3 scripts/sync_resources.py --stage-r2
"""

from __future__ import annotations

import argparse
import csv
import hashlib
import html
import json
import re
import shutil
from html.parser import HTMLParser
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
EXPORT_DIR = ROOT / "canopy resources" / "export" / "server-export"
ASSETS_DIR = ROOT / "app" / "src" / "main" / "assets"
CONTENT_JSON = ASSETS_DIR / "content.json"
MEDIA_CATALOG_JSON = ASSETS_DIR / "media_catalog.json"
GONGS_DIR = ASSETS_DIR / "audio" / "gongs"
R2_STAGE_DIR = ROOT / "cloudflare-r2-upload"


class ArticleHtmlToPlainText(HTMLParser):
    """Converts QuitBuddy HTML lesson bodies into crisp Canopy plain text."""

    def __init__(self) -> None:
        super().__init__()
        self.blocks: list[str] = []
        self._buf: list[str] = []
        self._in_list_item = False
        self._ol_index: int | None = None
        self._in_blockquote = False
        self._skip_h1 = False

    def _flush(self, prefix: str = "") -> None:
        text = "".join(self._buf)
        text = re.sub(r"\s+", " ", text).strip()
        self._buf.clear()
        if text:
            self.blocks.append(f"{prefix}{text}")

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        tag = tag.lower()
        if tag == "h1":
            self._flush()
            self._skip_h1 = True
        elif tag in ("h2", "h3", "h4"):
            self._flush()
        elif tag == "p":
            if not self._in_blockquote:
                self._flush()
        elif tag == "blockquote":
            self._flush()
            self._in_blockquote = True
        elif tag == "ol":
            self._flush()
            self._ol_index = 0
        elif tag == "ul":
            self._flush()
            self._ol_index = None
        elif tag == "li":
            self._flush()
            self._in_list_item = True
            if self._ol_index is not None:
                self._ol_index += 1
        elif tag == "br":
            self._buf.append("\n")

    def handle_endtag(self, tag: str) -> None:
        tag = tag.lower()
        if tag == "h1":
            # Keep h1 subtitle only if it adds context beyond the topic title
            self._flush()
            self._skip_h1 = False
        elif tag in ("h2", "h3", "h4"):
            self._flush()
        elif tag == "p":
            if not self._in_blockquote:
                self._flush()
        elif tag == "blockquote":
            self._flush(prefix="\"")
            if self.blocks and self.blocks[-1].startswith("\"") and not self.blocks[-1].endswith("\""):
                self.blocks[-1] = self.blocks[-1] + "\""
            self._in_blockquote = False
        elif tag == "li":
            if self._ol_index is not None:
                self._flush(prefix=f"{self._ol_index}. ")
            else:
                self._flush(prefix="- ")
            self._in_list_item = False
        elif tag in ("ol", "ul"):
            self._ol_index = None

    def handle_data(self, data: str) -> None:
        self._buf.append(html.unescape(data))

    def to_text(self) -> str:
        self._flush()
        # Group consecutive list items with single newline; paragraphs with double newline
        out: list[str] = []
        for block in self.blocks:
            is_item = block.startswith("- ") or bool(re.match(r"^\d+\.\s", block))
            if out and is_item and (out[-1].startswith("- ") or bool(re.match(r"^\d+\.\s", out[-1]))):
                out[-1] = out[-1] + "\n" + block
            else:
                out.append(block)
        text = "\n\n".join(out)
        # Rebrand QuitBuddy references to Canopy cleanly
        text = text.replace("The QuitBuddy app", "Canopy")
        text = text.replace("QuitBuddy", "Canopy")
        return text.strip()


def html_to_plain(raw_html: str, topic_title: str = "") -> str:
    parser = ArticleHtmlToPlainText()
    parser.feed(raw_html)
    text = parser.to_text()
    blocks = text.split("\n\n")
    if blocks and topic_title and blocks[0].strip().lower() == topic_title.strip().lower():
        blocks = blocks[1:]
    return "\n\n".join(blocks).strip()


def estimate_minutes(text: str) -> int:
    words = len(text.split())
    return max(3, min(10, round(words / 160)))


def clean_fitness_desc(text: str) -> str:
    """Fix minor grammar typos from the upstream exercise catalogue."""
    replacements = [
        ("take a deep breathe.", "take a deep breath."),
        ("at your.", "at your waist."),
        ("Come to standing,and", "Come to standing, and"),
        ("roll your hips towards inside.", "roll your hips inward."),
        ("press to your lower back", "press into your lower back"),
        ("put soles of your feet to the floor.", "place the soles of your feet on the floor."),
    ]
    out = re.sub(r"\s+", " ", text).strip()
    for old, new in replacements:
        out = out.replace(old, new)
    return out


def load_manifest_lookup() -> dict[str, tuple[int, str]]:
    lookup: dict[str, tuple[int, str]] = {}
    with (EXPORT_DIR / "MANIFEST.csv").open(newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            lookup[row["path"]] = (int(row["bytes"]), row["sha256"])
    return lookup


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def build_learn_lessons() -> list[dict]:
    lessons: list[dict] = []
    sources = [
        ("learn/learn-courses.json", "Core recovery", False),
        ("learn/upsell-learn-courses.json", "Breaking the cycle", False),
    ]
    seq = 1
    for rel_path, category, is_premium in sources:
        courses = json.loads((EXPORT_DIR / rel_path).read_text(encoding="utf-8"))
        for course in courses:
            for topic in sorted(course.get("topics", []), key=lambda t: t.get("order", 0)):
                title = topic["topic_title"].strip()
                body = html_to_plain(topic["html_content"], title)
                first_para = body.split("\n\n")[0] if body else title
                lessons.append(
                    {
                        "id": f"lesson-qb-{seq:02d}",
                        "title": title,
                        "category": category,
                        "minutes": estimate_minutes(body),
                        "premium": is_premium,
                        "provenance": "quitbuddy-export-1.4.0",
                        "body": body,
                        "summary": first_para[:160],
                    }
                )
                seq += 1
    return lessons


def build_detox_chapter() -> dict:
    return {
        "id": "ebook-01-ch4",
        "title": "Chapter 4: The 30-day dopamine reset",
        "category": "ebook",
        "minutes": 7,
        "premium": False,
        "provenance": "quitbuddy-export-1.4.0-adapted",
        "bookTitle": "The Quiet Comeback",
        "bookSubtitle": "A short, kind field guide to changing a habit that has had too much of your time",
        "body": (
            "A 30-day dopamine reset is not an all-or-nothing stunt. Short 24-hour detoxes feel dramatic, "
            "but lasting change requires rules flexible enough to live with while your baseline resets.\n\n"
            "Six practical rules for the month\n"
            "- Replace instant gratification with delayed gratification: exercise, walking, reading, journaling, "
            "studying, building a project, or learning a skill.\n"
            "- Step down gradually instead of going extreme on Day 1. Cap low-friction screen entertainment to "
            "under two hours in the evening at first, then trim it week by week so you do not burn out and rebound.\n"
            "- Remove the highest-spike triggers completely: pornography, compulsive feeds, and mindless late-night scrolling.\n"
            "- Pair music or podcasts with active, delayed-gratification habits like walking, training, or chores.\n"
            "- Keep your phone charging outside the bedroom so your first and last hour belong to you.\n"
            "- Protect sleep and movement; a tired nervous system reaches for the fastest hit available.\n\n"
            "Anchor your reset with a clear Why and a simple daily timetable\n"
            "Before you start, write down what you are tired of in your current routine and what a good day looks "
            "like thirty days from now. Then sketch a rough timetable for your ideal day: morning ritual, focused "
            "work blocks, a midday reset, movement, and an intentional evening wind-down. You will not follow the "
            "timetable perfectly, and you do not have to — its job is to give you a ready next step whenever "
            "boredom shows up.\n\n"
            "The Sunday 15-minute review\n"
            "Once a week, pause and answer four questions in your journal:\n"
            "1. Where did instant gratification creep in this week, and what single boundary will reduce it next week?\n"
            "2. What progress did I make toward my real goals?\n"
            "3. Which delayed-gratification activities energized me — and did I get outside or try something new?\n"
            "4. What is the single most important lesson I want my future self to remember from this week?\n\n"
            "Good routines build steady people. Focus on today's block, review on Sunday, and let thirty ordinary "
            "days quietly reset what feels rewarding."
        ),
    }


def build_detox_worksheet() -> dict:
    return {
        "id": "ws-07",
        "title": "30-day dopamine reset plan",
        "category": "Lifestyle",
        "minutes": 10,
        "premium": False,
        "provenance": "quitbuddy-export-1.4.0-adapted",
        "intro": (
            "Distilled from the 30-Day Dopamine Detox guide. Define your why, pick your replacement habits, "
            "and sketch an ideal day before urges negotiate with you."
        ),
        "prompts": [
            "What is it about your current daily routine that you are no longer okay with?",
            "What is your main purpose for running a 30-day reset right now?",
            "What would your life look like at Day 30 for you to consider this reset a success?",
            "List 3 delayed-gratification habits you will lean on (e.g., reading, lifting, walking, journaling, learning).",
            "Sketch your rough daily timetable (morning anchor, focus block, movement, evening wind-down).",
        ],
    }


def build_starter_blocked_sites() -> list[str]:
    data = json.loads((EXPORT_DIR / "blocked-sites" / "merged-sites.json").read_text(encoding="utf-8"))
    sites = data.get("merged_sites") or data.get("default_sites") or []
    seen: set[str] = set()
    ordered: list[str] = []
    for s in sites:
        clean = s.strip().lower()
        if clean and clean not in seen:
            seen.add(clean)
            ordered.append(clean)
    return ordered


def build_fitness_programs() -> tuple[list[dict], list[tuple[str, str]]]:
    """Returns (fitnessPrograms JSON list, list of (export_rel_path, r2_key) media pairs)."""
    raw = json.loads((EXPORT_DIR / "fitness" / "programs.json").read_text(encoding="utf-8"))
    programs: list[dict] = []
    r2_files: dict[str, str] = {}

    for p in raw:
        exercises_out: list[dict] = []
        for ex in p.get("exercises", []):
            vid_name = ex["loop_video_url"].rsplit("/", 1)[-1]
            img_name = ex["image"].rsplit("/", 1)[-1]
            prev_name = ex["preview_image"].rsplit("/", 1)[-1]

            vid_r2 = f"fitness/videos/{vid_name}"
            img_r2 = f"fitness/images/{img_name}"
            prev_r2 = f"fitness/images/{prev_name}"

            r2_files[f"fitness/media/{vid_name}"] = vid_r2
            r2_files[f"fitness/media/small-images/{img_name}"] = img_r2
            r2_files[f"fitness/media/small-images/{prev_name}"] = prev_r2

            exercises_out.append(
                {
                    "id": f"fit-ex-{ex['id']:02d}",
                    "name": ex["name"].strip(),
                    "description": clean_fitness_desc(ex["description"]),
                    "reps": ex.get("repeat") or 12,
                    "videoKey": vid_r2,
                    "imageKey": img_r2,
                    "previewImageKey": prev_r2,
                }
            )
        dur_sec = int(p.get("duration") or 180)
        programs.append(
            {
                "id": f"fit-prog-{p['id']:02d}",
                "title": p["name"].strip(),
                "minutes": max(2, round(dur_sec / 60)),
                "durationSec": dur_sec,
                "provenance": "quitbuddy-export-1.4.0",
                "exercises": exercises_out,
            }
        )
    return programs, sorted(r2_files.items())


def build_breathing_techniques() -> tuple[list[dict], list[tuple[str, str]], list[tuple[str, str]]]:
    """
    Returns:
      - breathingTechniques JSON list (Calm 4-4-6 + Box 4-4-4-4 + 5 from definitions.json -> 7 total,
        merging 4-7-8 cleanly so there are 6 distinct patterns with zero duplication)
      - gong asset copies: (export_rel_path, apk_asset_rel_path)
      - r2 voice/image files: (export_rel_path, r2_key)
    """
    raw = json.loads((EXPORT_DIR / "breathing" / "definitions.json").read_text(encoding="utf-8"))
    by_id = {item["id"]: item for item in raw}

    def phases_from_def(d: dict) -> list[dict]:
        cfg = d["animation_config"]
        titles = cfg["title"]
        subtitles = cfg["subtitle"]
        bps = cfg["animation_player_parameters"]["animation_breakpoints"]
        out = []
        prev = 0
        for i, bp in enumerate(bps):
            sec = max(1, int(bp) - prev)
            prev = int(bp)
            title = titles[i].strip() if i < len(titles) else "Breathe"
            sub = subtitles[i].strip() if i < len(subtitles) else ""
            sub = sub.replace("lenghily", "steadily").replace("belly raise", "belly rise")
            out.append({"label": title, "subtitle": sub, "seconds": sec})
        return out

    gong_copies = [
        ("breathing/media/gong-sounds/gong-478.mp3", "audio/gongs/gong-478.mp3"),
        ("breathing/media/gong-sounds/gong-diaphragm-refreshing.mp3", "audio/gongs/gong-diaphragm-refreshing.mp3"),
        ("breathing/media/gong-sounds/gong-notrill.mp3", "audio/gongs/gong-notrill.mp3"),
        ("breathing/media/gong-sounds/gong-pursedlips.mp3", "audio/gongs/gong-pursedlips.mp3"),
    ]

    r2_voice_and_imgs = [
        ("breathing/media/Instruction-voices/ENG/english_4-7-8.mp3", "breathing/voices/english_4-7-8.mp3"),
        (
            "breathing/media/Instruction-voices/ENG/english_diaph-canland%C4%B1r%C4%B1c%C4%B1.mp3",
            "breathing/voices/english_diaphragmatic.mp3",
        ),
        ("breathing/media/Instruction-voices/ENG/english_notrill.mp3", "breathing/voices/english_nostril.mp3"),
        ("breathing/media/Instruction-voices/ENG/english_pursedlips.mp3", "breathing/voices/english_pursedlips.mp3"),
        ("breathing/media/image/4-7-8.png", "breathing/images/4-7-8.png"),
        ("breathing/media/image/diaphragmatic.png", "breathing/images/diaphragmatic.png"),
        ("breathing/media/image/nostrill.png", "breathing/images/nostrill.png"),
        ("breathing/media/image/pursedlips.png", "breathing/images/pursedlips.png"),
        ("breathing/media/image/refreshing.png", "breathing/images/refreshing.png"),
    ]

    techniques = [
        {
            "id": "breath-calm-446",
            "name": "Calm 4-4-6",
            "description": "In for 4, hold for 4, out for 6. An everyday pattern for settling urges.",
            "recommendedSets": 5,
            "gongAsset": None,
            "voiceKey": None,
            "imageKey": None,
            "provenance": "seed-original",
            "phases": [
                {"label": "Breathe in", "subtitle": "Inhale steadily through your nose", "seconds": 4},
                {"label": "Hold", "subtitle": "Keep your shoulders soft", "seconds": 4},
                {"label": "Breathe out slowly", "subtitle": "Longer exhale to settle", "seconds": 6},
            ],
        },
        {
            "id": "breath-box-4444",
            "name": "Box 4-4-4-4",
            "description": "Equal sides, a steady pattern to refocus before a hard moment.",
            "recommendedSets": 5,
            "gongAsset": None,
            "voiceKey": None,
            "imageKey": None,
            "provenance": "seed-original",
            "phases": [
                {"label": "Breathe in", "subtitle": "Steady nasal inhale", "seconds": 4},
                {"label": "Hold", "subtitle": "Pause gently at the top", "seconds": 4},
                {"label": "Breathe out", "subtitle": "Even, unhurried exhale", "seconds": 4},
                {"label": "Hold, empty", "subtitle": "Rest before the next breath", "seconds": 4},
            ],
        },
        {
            "id": "breath-sleep-478",
            "name": "Sleep 4-7-8",
            "description": by_id[1]["description"],
            "recommendedSets": 5,
            "gongAsset": "audio/gongs/gong-478.mp3",
            "voiceKey": "breathing/voices/english_4-7-8.mp3",
            "imageKey": "breathing/images/4-7-8.png",
            "provenance": "quitbuddy-export-1.4.0",
            "phases": phases_from_def(by_id[1]),
        },
        {
            "id": "breath-belly-46",
            "name": "Belly 4-6",
            "description": by_id[2]["description"],
            "recommendedSets": 5,
            "gongAsset": "audio/gongs/gong-diaphragm-refreshing.mp3",
            "voiceKey": "breathing/voices/english_diaphragmatic.mp3",
            "imageKey": "breathing/images/diaphragmatic.png",
            "provenance": "quitbuddy-export-1.4.0",
            "phases": phases_from_def(by_id[2]),
        },
        {
            "id": "breath-nostril-calming",
            "name": "Alternate Nostril",
            "description": by_id[3]["description"],
            "recommendedSets": 5,
            "gongAsset": "audio/gongs/gong-notrill.mp3",
            "voiceKey": "breathing/voices/english_nostril.mp3",
            "imageKey": "breathing/images/nostrill.png",
            "provenance": "quitbuddy-export-1.4.0",
            "phases": phases_from_def(by_id[3]),
        },
        {
            "id": "breath-pursed-48",
            "name": "Pursed-Lip 4-8",
            "description": by_id[4]["description"],
            "recommendedSets": 3,
            "gongAsset": "audio/gongs/gong-pursedlips.mp3",
            "voiceKey": "breathing/voices/english_pursedlips.mp3",
            "imageKey": "breathing/images/pursedlips.png",
            "provenance": "quitbuddy-export-1.4.0",
            "phases": phases_from_def(by_id[4]),
        },
        {
            "id": "breath-refresh-46",
            "name": "Morning Refresh",
            "description": by_id[5]["description"],
            "recommendedSets": 3,
            "gongAsset": "audio/gongs/gong-diaphragm-refreshing.mp3",
            "voiceKey": "breathing/voices/english_pursedlips.mp3",
            "imageKey": "breathing/images/refreshing.png",
            "provenance": "quitbuddy-export-1.4.0",
            "phases": phases_from_def(by_id[5]),
        },
    ]
    return techniques, gong_copies, r2_voice_and_imgs


def build_ambient_tracks() -> tuple[list[dict], list[tuple[str, str]]]:
    raw = json.loads((EXPORT_DIR / "background-music" / "background-music.json").read_text(encoding="utf-8"))
    tracks: list[dict] = []
    r2_files: list[tuple[str, str]] = []

    for item in sorted(raw, key=lambda x: x.get("order", 0)):
        mp3_name = item["source_url"].rsplit("/", 1)[-1]
        img_name = item["image"].rsplit("/", 1)[-1]
        name = item["name"].strip()
        # Upstream data bug: id 311 is birdsound.mp3 mislabelled "Space Waves"
        if item["id"] == 311 or mp3_name == "birdsound.mp3":
            name = "Morning Birdsong"
        audio_key = f"ambient/audio/{mp3_name}"
        image_key = f"ambient/images/{img_name}"
        r2_files.append((f"background-music/media/{mp3_name}", audio_key))
        r2_files.append((f"background-music/media/natureimages/{img_name}", image_key))

        fallback = "rain" if mp3_name in ("rainsound.mp3", "noiseblocker.mp3", "river.mp3", "oceanwaves.mp3") else "ambient"
        tracks.append(
            {
                "id": f"amb-{item['id']}",
                "title": name,
                "audioKey": audio_key,
                "imageKey": image_key,
                "fallbackTone": fallback,
                "provenance": "quitbuddy-export-1.4.0",
            }
        )
    return tracks, r2_files


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--stage-r2", action="store_true", help="Copy curated R2 media into cloudflare-r2-upload/")
    args = parser.parse_args()

    manifest = load_manifest_lookup()
    content = json.loads(CONTENT_JSON.read_text(encoding="utf-8"))

    # Keep all original seed items intact (idempotent re-runs strip prior quitbuddy-export items first)
    seed_lessons = [l for l in content["lessons"] if not l["id"].startswith("lesson-qb-")]
    seed_worksheets = [w for w in content["worksheets"] if w["id"] != "ws-07"]
    seed_ebook = [c for c in content["ebookChapters"] if c["id"] != "ebook-01-ch4"]

    qb_lessons = build_learn_lessons()
    starter_sites = build_starter_blocked_sites()
    fitness_programs, fitness_r2 = build_fitness_programs()
    breathing_techniques, gong_copies, breathing_r2 = build_breathing_techniques()
    ambient_tracks, ambient_r2 = build_ambient_tracks()

    content["meta"] = {
        "version": 2,
        "locale": "en",
        "provenance": "seed-original+server-export-1.4.0",
        "notes": (
            "Original Canopy seed content plus curated offline text/JSON resources integrated from "
            "the 1.4.0 server export (17 learn articles, 39 starter blocked sites, 5 fitness "
            "programs, 5 breathing techniques, 10 ambient catalog entries, and 30-day dopamine reset "
            "chapter & worksheet). Heavy media lives in Cloudflare R2 packs via media_catalog.json."
        ),
    }
    content["lessons"] = seed_lessons + qb_lessons
    content["worksheets"] = seed_worksheets + [build_detox_worksheet()]
    content["ebookChapters"] = seed_ebook + [build_detox_chapter()]
    content["starterBlockedSites"] = starter_sites
    content["fitnessPrograms"] = fitness_programs
    content["breathingTechniques"] = breathing_techniques
    content["ambientTracks"] = ambient_tracks

    serialized = json.dumps(content, indent=2, ensure_ascii=False) + "\n"
    assert "QuitBuddy" not in serialized, "Unexpected QuitBuddy reference leaked into content.json!"
    CONTENT_JSON.write_text(serialized, encoding="utf-8")

    # Copy the 4 small breathing gong MP3s (1.5 MB total) into APK assets
    GONGS_DIR.mkdir(parents=True, exist_ok=True)
    gong_total = 0
    for src_rel, dst_rel in gong_copies:
        src = EXPORT_DIR / src_rel
        dst = ASSETS_DIR / dst_rel
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(src, dst)
        gong_total += dst.stat().st_size

    # Build Cloudflare R2 media catalog (with exact bytes + SHA-256)
    detox_r2 = [("ebook-detox/dopamine-detox.pdf", "docs/dopamine-detox.pdf")]

    def pack_assets(pairs: list[tuple[str, str]]) -> list[dict]:
        seen_keys: set[str] = set()
        items: list[dict] = []
        for src_rel, r2_key in pairs:
            if r2_key in seen_keys:
                continue
            seen_keys.add(r2_key)
            size, digest = manifest[src_rel]
            items.append({"key": r2_key, "bytes": size, "sha256": digest})
        return items

    packs = [
        {
            "id": "ambient-sounds",
            "title": "Nature Soundscapes",
            "description": "10 real looping ambient audio tracks (rain, forest, fire, ocean, river, brown noise, birdsong) and cover art.",
            "assets": pack_assets(ambient_r2),
        },
        {
            "id": "breathing-voices",
            "title": "Voice-Guided Breathing",
            "description": "4 spoken English breathing voice guides and 5 technique illustrations (gongs already ship offline inside Canopy).",
            "assets": pack_assets(breathing_r2),
        },
        {
            "id": "fitness-videos",
            "title": "Workout Video Demos",
            "description": "15 looping bodyweight exercise demonstration videos and 29 thumbnails for all 5 movement programs.",
            "assets": pack_assets(fitness_r2),
        },
        {
            "id": "detox-pdf",
            "title": "30-Day Detox Printable PDF",
            "description": "Printable 45-page 30-Day Dopamine Detox checklist and daily log workbook.",
            "assets": pack_assets(detox_r2),
        },
    ]
    for p in packs:
        p["totalBytes"] = sum(a["bytes"] for a in p["assets"])
        p["fileCount"] = len(p["assets"])

    media_catalog = {
        "schemaVersion": 1,
        "generatedFrom": "quitbuddy-export-1.4.0",
        "packs": packs,
    }
    MEDIA_CATALOG_JSON.write_text(json.dumps(media_catalog, indent=2) + "\n", encoding="utf-8")

    print(f"Updated {CONTENT_JSON.relative_to(ROOT)} ({CONTENT_JSON.stat().st_size:,} bytes)")
    print(f"  Lessons: {len(content['lessons'])} ({len(seed_lessons)} seed + {len(qb_lessons)} imported)")
    print(f"  Worksheets: {len(content['worksheets'])} | Ebook chapters: {len(content['ebookChapters'])}")
    print(f"  Starter blocked sites: {len(starter_sites)}")
    print(f"  Fitness programs: {len(fitness_programs)} | Breathing techniques: {len(breathing_techniques)} | Ambient catalog: {len(ambient_tracks)}")
    print(f"Copied {len(gong_copies)} gong MP3s to assets/audio/gongs/ ({gong_total:,} bytes)")
    print(f"Wrote {MEDIA_CATALOG_JSON.relative_to(ROOT)} ({MEDIA_CATALOG_JSON.stat().st_size:,} bytes)")
    for p in packs:
        print(f"  R2 pack [{p['id']}]: {p['fileCount']} files, {p['totalBytes'] / 1_000_000:.2f} MB")

    if args.stage_r2:
        if R2_STAGE_DIR.exists():
            shutil.rmtree(R2_STAGE_DIR)
        R2_STAGE_DIR.mkdir(parents=True)
        all_pairs = ambient_r2 + breathing_r2 + fitness_r2 + detox_r2
        copied = 0
        seen: set[str] = set()
        for src_rel, r2_key in all_pairs:
            if r2_key in seen:
                continue
            seen.add(r2_key)
            src = EXPORT_DIR / src_rel
            dst = R2_STAGE_DIR / r2_key
            dst.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src, dst)
            assert sha256_file(dst) == manifest[src_rel][1], f"SHA-256 mismatch for {r2_key}"
            copied += 1
        (R2_STAGE_DIR / "manifest.json").write_text(
            json.dumps(media_catalog, indent=2) + "\n", encoding="utf-8"
        )
        print(f"Staged {copied} verified files + manifest.json in {R2_STAGE_DIR.relative_to(ROOT)}/")


if __name__ == "__main__":
    main()
