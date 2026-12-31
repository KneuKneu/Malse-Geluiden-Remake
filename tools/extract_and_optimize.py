#!/usr/bin/env python3
"""
Extract the original Malse Geluiden SQLite database & MP3 files,
compress & normalize them to AAC (.m4a, 64kbps mono, trimmed silence, loudnorm),
and generate catalog.json for bundled assets + remote sound-pack syncing.
"""
import argparse
import concurrent.futures
import hashlib
import json
import os
import shutil
import sqlite3
import subprocess
import sys
from pathlib import Path


def find_ffmpeg() -> str:
    exe = shutil.which("ffmpeg")
    if exe:
        return exe
    # Check common WinGet / Windows install locations
    local_app = os.environ.get("LOCALAPPDATA", "")
    candidates = [
        Path(local_app) / "Microsoft" / "WinGet" / "Links" / "ffmpeg.exe",
        Path("C:/ffmpeg/bin/ffmpeg.exe"),
    ]
    winget_pkgs = Path(local_app) / "Microsoft" / "WinGet" / "Packages"
    if winget_pkgs.exists():
        for p in winget_pkgs.rglob("ffmpeg.exe"):
            candidates.insert(0, p)
    for c in candidates:
        if c.exists():
            return str(c)
    raise FileNotFoundError("ffmpeg not found on PATH or in WinGet packages.")


def compress_audio(ffmpeg_exe: str, src: Path, dst: Path, bitrate: str = "64k") -> tuple[str, int, int, str]:
    dst.parent.mkdir(parents=True, exist_ok=True)
    # Trim only leading silence for instant tap playback, normalize loudness (-16 LUFS),
    # and pad 0.5s of trailing silence so WhatsApp/messaging players never cut off the end.
    af = "silenceremove=start_periods=1:start_silence=0.05:start_threshold=-50dB,loudnorm=I=-16:TP=-1.5:LRA=11,apad=pad_dur=0.5"
    cmd = [
        ffmpeg_exe,
        "-y",
        "-v", "error",
        "-i", str(src),
        "-af", af,
        "-ac", "1",
        "-ar", "44100",
        "-c:a", "aac",
        "-b:a", bitrate,
        "-movflags", "+faststart",
        str(dst),
    ]
    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0 or not dst.exists() or dst.stat().st_size < 512:
        # Fallback without silenceremove in case clip is super short or very quiet
        cmd_fallback = [
            ffmpeg_exe,
            "-y",
            "-v", "error",
            "-i", str(src),
            "-af", "loudnorm=I=-16:TP=-1.5:LRA=11,apad=pad_dur=0.5",
            "-ac", "1",
            "-ar", "44100",
            "-c:a", "aac",
            "-b:a", bitrate,
            "-movflags", "+faststart",
            str(dst),
        ]
        res2 = subprocess.run(cmd_fallback, capture_output=True, text=True)
        if res2.returncode != 0:
            raise RuntimeError(f"ffmpeg failed for {src}: {res2.stderr}")

    sha = hashlib.sha256(dst.read_bytes()).hexdigest()[:16]
    return (str(dst), src.stat().st_size, dst.stat().st_size, sha)


def export_from_original(unpacked_apk: Path, out_assets: Path, bitrate: str = "64k", workers: int = 6):
    ffmpeg_exe = find_ffmpeg()
    print(f"Using ffmpeg: {ffmpeg_exe}")

    db_path = unpacked_apk / "assets" / "databases" / "malse_geluiden.db"
    conn = sqlite3.connect(db_path)
    cur = conn.cursor()

    sources = cur.execute("SELECT _id, title, url, folder FROM sources ORDER BY _id").fetchall()
    videos = cur.execute("SELECT _id, source_id, title, url, folder FROM videos ORDER BY _id").fetchall()
    sounds = cur.execute("SELECT _id, video_id, title, file FROM sounds ORDER BY _id").fetchall()

    source_map = {s[0]: {"id": s[3], "legacyId": s[0], "title": s[1].strip(), "url": s[2].strip(), "folder": s[3].strip()} for s in sources}
    video_map = {}
    for vid_id, src_id, title, url, folder in videos:
        src_folder = source_map[src_id]["folder"]
        video_map[vid_id] = {
            "id": f"{src_folder}/{folder.strip()}",
            "sourceId": source_map[src_id]["id"],
            "title": title.strip(),
            "url": url.strip(),
            "folder": folder.strip(),
        }

    tasks = []
    sound_entries = []
    sounds_out_root = out_assets / "sounds"

    for snd_id, vid_id, title, filename in sounds:
        vid = video_map[vid_id]
        src_folder = vid["sourceId"]
        vid_folder = vid["folder"]
        src_mp3 = unpacked_apk / "assets" / src_folder / vid_folder / filename.strip()
        stem = Path(filename.strip()).stem
        rel_m4a = f"{src_folder}/{vid_folder}/{stem}.m4a"
        dst_m4a = sounds_out_root / rel_m4a

        entry = {
            "id": f"{src_folder}/{vid_folder}/{stem}",
            "videoId": vid["id"],
            "sourceId": src_folder,
            "title": title.strip(),
            "file": rel_m4a,
            "sha256": "",
            "sizeBytes": 0,
        }
        sound_entries.append((entry, src_mp3, dst_m4a))

    print(f"Compressing {len(sound_entries)} sounds to AAC {bitrate} mono using {workers} workers...")
    total_src = 0
    total_dst = 0

    with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as ex:
        future_map = {
            ex.submit(compress_audio, ffmpeg_exe, src_mp3, dst_m4a, bitrate): entry
            for entry, src_mp3, dst_m4a in sound_entries
        }
        done = 0
        for fut in concurrent.futures.as_completed(future_map):
            entry = future_map[fut]
            _, s_sz, d_sz, sha = fut.result()
            entry["sha256"] = sha
            entry["sizeBytes"] = d_sz
            total_src += s_sz
            total_dst += d_sz
            done += 1
            if done % 100 == 0 or done == len(sound_entries):
                print(f"  [{done}/{len(sound_entries)}] {total_src/1024/1024:.2f} MB -> {total_dst/1024/1024:.2f} MB")

    catalog = {
        "schemaVersion": 1,
        "catalogVersion": 1,
        "generatedAt": "2026-12-31T08:50:00Z",
        "sources": [
            {"id": s["id"], "title": s["title"], "url": s["url"], "folder": s["folder"]}
            for s in source_map.values()
        ],
        "videos": [
            {"id": v["id"], "sourceId": v["sourceId"], "title": v["title"], "url": v["url"], "folder": v["folder"]}
            for v in video_map.values()
        ],
        "sounds": [entry for entry, _, _ in sound_entries],
    }

    catalog_path = out_assets / "catalog.json"
    catalog_path.parent.mkdir(parents=True, exist_ok=True)
    with open(catalog_path, "w", encoding="utf-8") as f:
        json.dump(catalog, f, ensure_ascii=False, indent=2)

    savings = (1 - total_dst / total_src) * 100 if total_src else 0
    print(f"\nDone! {len(sound_entries)} sounds compressed.")
    print(f"Original MP3 size: {total_src/1024/1024:.2f} MB")
    print(f"Compressed M4A size: {total_dst/1024/1024:.2f} MB ({savings:.1f}% reduction)")
    print(f"Catalog written to: {catalog_path}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Extract and optimize Malse Geluiden audio assets.")
    parser.add_argument("--unpacked-apk", required=True, type=Path, help="Path to unpacked original APK folder")
    parser.add_argument("--out-assets", required=True, type=Path, help="Output Android assets directory")
    parser.add_argument("--bitrate", default="64k", help="AAC bitrate (default: 64k)")
    parser.add_argument("--workers", type=int, default=6, help="Parallel ffmpeg workers")
    args = parser.parse_args()
    export_from_original(args.unpacked_apk, args.out_assets, args.bitrate, args.workers)
