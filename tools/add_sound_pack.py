#!/usr/bin/env python3
"""
Add new sounds to Malse Geluiden (either into app bundled assets or a remote sound pack directory).
Automatically compresses & normalizes audio to AAC (.m4a, 64kbps mono) and updates catalog.json.

Example:
  python tools/add_sound_pack.py ^
    --catalog app/src/main/assets/catalog.json ^
    --sounds-root app/src/main/assets/sounds ^
    --source-id kud --source-title "Kud" --source-url "https://www.youtube.com/user/Swantonboy" ^
    --video-folder mijn_nieuwe_video --video-title "Mijn Nieuwe Video" --video-url "https://youtu.be/..." ^
    --input-dir ./new_clips
"""
import argparse
import hashlib
import json
import re
from datetime import datetime, timezone
from pathlib import Path

from extract_and_optimize import compress_audio, find_ffmpeg


def slugify(text: str) -> str:
    slug = text.lower().strip()
    slug = re.sub(r"[^a-z0-9]+", "_", slug)
    return slug.strip("_") or "sound"


def main():
    parser = argparse.ArgumentParser(description="Optimize & add new audio clips to catalog.json")
    parser.add_argument("--catalog", required=True, type=Path, help="Path to catalog.json")
    parser.add_argument("--sounds-root", required=True, type=Path, help="Root folder for compressed .m4a files")
    parser.add_argument("--source-id", required=True, help="Source slug (e.g., kud, lekker_spelen, eigen)")
    parser.add_argument("--source-title", required=True, help="Source display title")
    parser.add_argument("--source-url", default="", help="Optional source URL")
    parser.add_argument("--video-folder", required=True, help="Video/pack folder slug")
    parser.add_argument("--video-title", required=True, help="Video/pack display title")
    parser.add_argument("--video-url", default="", help="Optional YouTube video URL")
    parser.add_argument("--input-dir", required=True, type=Path, help="Directory with audio files (.mp3/.wav/.m4a/.ogg)")
    parser.add_argument("--bitrate", default="64k", help="AAC bitrate (default: 64k)")
    args = parser.parse_args()

    ffmpeg_exe = find_ffmpeg()

    if args.catalog.exists():
        catalog = json.loads(args.catalog.read_text(encoding="utf-8"))
    else:
        catalog = {"schemaVersion": 1, "catalogVersion": 0, "generatedAt": "", "sources": [], "videos": [], "sounds": []}

    # Upsert source
    if not any(s["id"] == args.source_id for s in catalog["sources"]):
        catalog["sources"].append({
            "id": args.source_id,
            "title": args.source_title,
            "url": args.source_url,
            "folder": args.source_id,
        })

    # Upsert video
    video_id = f"{args.source_id}/{args.video_folder}"
    if not any(v["id"] == video_id for v in catalog["videos"]):
        catalog["videos"].append({
            "id": video_id,
            "sourceId": args.source_id,
            "title": args.video_title,
            "url": args.video_url,
            "folder": args.video_folder,
        })

    existing_ids = {s["id"]: s for s in catalog["sounds"]}
    audio_exts = {".mp3", ".wav", ".ogg", ".opus", ".m4a", ".flac", ".aac"}
    files = sorted(p for p in args.input_dir.iterdir() if p.is_file() and p.suffix.lower() in audio_exts)

    if not files:
        print(f"No audio files found in {args.input_dir}")
        return

    added = 0
    for src_file in files:
        title = src_file.stem.replace("_", " ").strip()
        stem = slugify(src_file.stem)
        rel_m4a = f"{args.source_id}/{args.video_folder}/{stem}.m4a"
        dst_m4a = args.sounds_root / rel_m4a
        _, src_sz, dst_sz, sha = compress_audio(ffmpeg_exe, src_file, dst_m4a, args.bitrate)

        sound_id = f"{args.source_id}/{args.video_folder}/{stem}"
        entry = {
            "id": sound_id,
            "videoId": video_id,
            "sourceId": args.source_id,
            "title": title,
            "file": rel_m4a,
            "sha256": sha,
            "sizeBytes": dst_sz,
        }
        if sound_id in existing_ids:
            existing_ids[sound_id].update(entry)
        else:
            catalog["sounds"].append(entry)
            existing_ids[sound_id] = entry
        added += 1
        print(f"  + {title} ({src_sz/1024:.1f} KB -> {dst_sz/1024:.1f} KB)")

    catalog["catalogVersion"] = int(catalog.get("catalogVersion", 0)) + 1
    catalog["generatedAt"] = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    args.catalog.parent.mkdir(parents=True, exist_ok=True)
    args.catalog.write_text(json.dumps(catalog, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"\nUpdated {args.catalog} (catalogVersion={catalog['catalogVersion']}, processed {added} clips).")


if __name__ == "__main__":
    main()
