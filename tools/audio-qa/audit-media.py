#!/usr/bin/env python3
"""Read-only technical audit of the supplied audio exports.

Does not modify, re-encode or normalise any author file. Writes only
tools/audio-qa/results/media-audit.json and prints a summary.

Checks
  * every WAV effect: PCM 16-bit / 48 kHz / mono, duration vs AUDIO-BRIEF,
    sample peak (PCM sample peak == true peak), RMS, DC offset, clipped
    samples, leading/trailing silence;
  * every OGG music track: ffprobe stream format, full ffmpeg decode errors,
    decoded peak / RMS, duration vs brief, and EBU R128 integrated loudness
    plus true peak from ffmpeg ebur128;
  * WAV masters in music/.../wav-masters: format and duration only (not
    runtime assets);
  * brief families vs provided variants and extra files.

This is a signal-level audit. It is NOT a listening test and says nothing
about whether the mix sounds good.
"""
from __future__ import annotations

import json
import math
import re
import subprocess
import sys
import wave
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parents[2]
BRIEF = ROOT / "art/AUDIO-BRIEF.md"
SFX_DIR = ROOT / "music/salvation-breakers-sfx"
MUSIC_DIR = ROOT / "music/salvation-breakers-music"
MASTER_DIR = MUSIC_DIR / "wav-masters"
OUT = ROOT / "tools/audio-qa/results/media-audit.json"

PEAK_TARGET_DBFS = -3.0   # brief: leave about -3 dBFS headroom
SILENCE_DBFS = -60.0      # head/tail silence detector
CLIP_LEVEL = 32767        # PCM16 positive full scale


def db(amplitude: float) -> float:
    return 20.0 * math.log10(amplitude) if amplitude > 0 else float("-inf")


def section_ranges(text: str) -> dict[str, dict]:
    """Return {'weapon-pistol-fire-01': {'title':..., 'duration_range':(lo,hi)}}."""
    sections = re.split(r"(?m)^#{2,3} ", text)
    result: dict[str, dict] = {}
    for section in sections:
        title_match = re.match(r"(.+)", section)
        file_match = re.search(r"\*\*Название файла:\*\* `([^`]+)`", section)
        if not title_match or not file_match:
            continue
        title = title_match.group(1).strip()
        stem = Path(file_match.group(1)).stem
        duration_match = re.search(
            r"\*\*Длительность:\*\* (около )?([\d,]+)(?:–([\d,]+))? с", section
        )
        duration = None
        approximate = False
        if duration_match:
            approximate = bool(duration_match.group(1))
            lo = float(duration_match.group(2).replace(",", "."))
            hi = float(duration_match.group(3).replace(",", ".")) if duration_match.group(3) else lo
            duration = (lo, hi if duration_match.group(3) else lo)
        result[stem] = {
            "title": title,
            "duration_range": duration,
            "approximate": approximate,
        }
    return result


def read_wav(path: Path) -> dict:
    with wave.open(str(path), "rb") as w:
        channels = w.getnchannels()
        width = w.getsampwidth()
        rate = w.getframerate()
        frames = w.getnframes()
        raw = w.readframes(frames)
    samples = np.frombuffer(raw, dtype="<i2").astype(np.int32)
    if channels > 1:
        samples = samples.reshape(-1, channels)
    peak_sample = int(np.abs(samples).max()) if samples.size else 0
    amplitude = peak_sample / 32768.0
    rms = math.sqrt(float(np.mean((samples / 32768.0) ** 2))) if samples.size else 0.0
    clipped = int(np.count_nonzero(np.abs(samples) >= CLIP_LEVEL))
    mono = samples.reshape(-1)
    threshold = 32768.0 * 10 ** (SILENCE_DBFS / 20.0)
    loud = np.flatnonzero(np.abs(mono) >= threshold)
    if loud.size:
        lead = int(loud[0])
        trail = int(mono.size - 1 - loud[-1])
    else:
        lead = trail = int(mono.size)
    return {
        "channels": channels,
        "sample_width_bytes": width,
        "sample_rate": rate,
        "bits_per_sample": width * 8,
        "frames": frames,
        "duration_s": round(frames / rate, 6) if rate else None,
        "peak_sample": peak_sample,
        "peak_dbfs": round(db(amplitude), 3),
        "rms_dbfs": round(db(rms), 3),
        "dc_offset": round(float(np.mean(samples)) / 32768.0, 6) if samples.size else 0.0,
        "clipped_samples": clipped,
        "leading_silence_s": round(lead / rate, 6) if rate else None,
        "trailing_silence_s": round(trail / rate, 6) if rate else None,
    }


def ffprobe(path: Path) -> dict:
    cmd = [
        "ffprobe", "-v", "error", "-show_entries",
        "stream=codec_name,sample_rate,channels,channel_layout,bits_per_sample,"
        "duration,bit_rate:format=duration,format_name",
        "-of", "json", str(path),
    ]
    return json.loads(subprocess.check_output(cmd, text=True))["streams"][0]


def decode_audio(path: Path) -> tuple[dict, list[str]]:
    """Decode with ffmpeg to f32le; return metrics and decoder stderr lines."""
    proc = subprocess.run(
        ["ffmpeg", "-v", "error", "-i", str(path), "-f", "f32le",
         "-acodec", "pcm_f32le", "-"],
        stdout=subprocess.PIPE, stderr=subprocess.PIPE,
    )
    errors = [line for line in proc.stderr.decode("utf-8", "replace").splitlines() if line.strip()]
    info = ffprobe(path)
    channels = int(info.get("channels", 1))
    data = np.frombuffer(proc.stdout, dtype="<f4")
    if channels > 1:
        data = data.reshape(-1, channels)
    peak = float(np.abs(data).max()) if data.size else 0.0
    rms = math.sqrt(float(np.mean(data.astype(np.float64) ** 2))) if data.size else 0.0
    if data.ndim == 1:
        mono = data[None, :]
    else:
        mono = data.T
    boundary_step = float(np.abs(mono[:, -1] - mono[:, 0]).max()) if data.size else 0.0
    steps = np.abs(np.diff(mono, axis=1)).max(axis=0) if mono.shape[1] > 1 else np.array([0.0])
    return {
        "codec": info.get("codec_name"),
        "sample_rate": int(info.get("sample_rate", 0)),
        "channels": channels,
        "channel_layout": info.get("channel_layout"),
        "bit_rate": int(info["bit_rate"]) if info.get("bit_rate") else None,
        "duration_s": round(float(info["duration"]), 6) if info.get("duration") else None,
        "decoded_frames": int(data.shape[0]),
        "decoded_peak_dbfs": round(db(peak), 3),
        "decoded_rms_dbfs": round(db(rms), 3),
        "boundary_step": round(boundary_step, 6),
        "median_sample_step": round(float(np.median(steps)), 6),
        "boundary_step_ratio": round(boundary_step / float(np.median(steps)), 2)
        if float(np.median(steps)) > 0 else None,
        "first_sample": [round(float(v), 6) for v in mono[:, 0]],
        "last_sample": [round(float(v), 6) for v in mono[:, -1]],
        "decode_errors": errors,
        "decode_exit": proc.returncode,
    }


def ebur128(path: Path) -> dict:
    proc = subprocess.run(
        ["ffmpeg", "-nostats", "-v", "info", "-i", str(path), "-filter_complex",
         "ebur128=peak=true", "-f", "null", "-"],
        stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True,
    )
    # Summary is the last block; per-frame lines repeat the same labels.
    integrated = re.findall(r"I:\s+(-?[\d.]+) LUFS", proc.stderr)
    lra = re.findall(r"LRA:\s+(-?[\d.]+) LU", proc.stderr)
    true_peak = re.findall(r"Peak:\s+(-?[\d.]+) dBFS", proc.stderr)
    return {
        "integrated_lufs": float(integrated[-1]) if integrated else None,
        "lra_lu": float(lra[-1]) if lra else None,
        "true_peak_dbtp": float(true_peak[-1]) if true_peak else None,
    }


def main() -> int:
    text = BRIEF.read_text(encoding="utf-8")
    sections = section_ranges(text)

    wav_files = sorted(SFX_DIR.glob("*.wav"))
    ogg_files = sorted(MUSIC_DIR.glob("*.ogg"))
    master_files = sorted(MASTER_DIR.glob("*.wav"))

    report: dict = {
        "root": str(ROOT),
        "note": "Signal-level audit only; not a listening test.",
        "thresholds": {
            "peak_target_dbfs": PEAK_TARGET_DBFS,
            "silence_dbfs": SILENCE_DBFS,
        },
        "counts": {
            "sfx_wav": len(wav_files),
            "music_ogg": len(ogg_files),
            "wav_masters": len(master_files),
        },
        "effects": {},
        "music": {},
        "masters": {},
        "brief": {"families": len(sections), "missing": [], "extra": []},
    }

    format_errors = []
    peak_over_target = []
    clipping = []
    duration_out_of_range = []

    for path in wav_files:
        metrics = read_wav(path)
        stem = path.stem
        expected = sections.get(stem, {}).get("duration_range")
        approximate = sections.get(stem, {}).get("approximate", False)
        tolerance = 1.0 if approximate else 0.0
        duration_ok = None
        if expected and metrics["duration_s"] is not None:
            duration_ok = expected[0] - tolerance <= metrics["duration_s"] <= expected[1] + tolerance
        if (metrics["channels"], metrics["bits_per_sample"], metrics["sample_rate"]) != (1, 16, 48000):
            format_errors.append(path.name)
        if metrics["peak_dbfs"] > PEAK_TARGET_DBFS:
            peak_over_target.append((path.name, metrics["peak_dbfs"]))
        if metrics["clipped_samples"]:
            clipping.append((path.name, metrics["clipped_samples"]))
        if duration_ok is False:
            duration_out_of_range.append(
                (path.name, metrics["duration_s"], expected)
            )
        report["effects"][stem] = {
            **metrics,
            "brief_title": sections.get(stem, {}).get("title"),
            "brief_duration_s": expected,
            "duration_in_brief_range": duration_ok,
        }

    for path in ogg_files:
        metrics = decode_audio(path)
        metrics["ebur128"] = ebur128(path)
        stem = path.stem
        expected = sections.get(stem, {}).get("duration_range")
        approximate = sections.get(stem, {}).get("approximate", False)
        tolerance = 1.0 if approximate else 0.0
        duration_ok = None
        if expected and metrics["duration_s"] is not None:
            duration_ok = expected[0] - tolerance <= metrics["duration_s"] <= expected[1] + tolerance
        if duration_ok is False:
            duration_out_of_range.append((path.name, metrics["duration_s"], expected))
        if metrics["decode_errors"] or metrics["decode_exit"] != 0:
            format_errors.append(path.name + " (decode)")
        report["music"][stem] = {
            **metrics,
            "brief_title": sections.get(stem, {}).get("title"),
            "brief_duration_s": expected,
            "duration_in_brief_range": duration_ok,
        }

    for path in master_files:
        metrics = read_wav(path)
        report["masters"][path.stem] = metrics

    effect_metrics = list(report["effects"].values())
    report["summary"] = {
        "effect_peak_dbfs_min": min((m["peak_dbfs"] for m in effect_metrics), default=None),
        "effect_peak_dbfs_max": max((m["peak_dbfs"] for m in effect_metrics), default=None),
        "effect_rms_dbfs_min": min((m["rms_dbfs"] for m in effect_metrics), default=None),
        "effect_rms_dbfs_max": max((m["rms_dbfs"] for m in effect_metrics), default=None),
        "effect_max_leading_silence_s": max((m["leading_silence_s"] for m in effect_metrics), default=None),
        "effect_max_trailing_silence_s": max((m["trailing_silence_s"] for m in effect_metrics), default=None),
        "effect_max_abs_dc_offset": max((abs(m["dc_offset"]) for m in effect_metrics), default=None),
    }

    provided_stems = {p.stem for p in wav_files} | {p.stem for p in ogg_files}
    # A family stem like weapon-pistol-fire-01 matches variants -01..-NN.
    def family_of(stem: str) -> str:
        return re.sub(r"-\d\d$", "-01", stem)

    provided_families = {family_of(s) for s in provided_stems}
    brief_families = set(sections)
    report["brief"]["missing"] = sorted(brief_families - provided_families)
    report["brief"]["extra"] = sorted(provided_families - brief_families)
    report["problems"] = {
        "format_errors": format_errors,
        "peak_above_target": peak_over_target,
        "clipped_samples": clipping,
        "duration_out_of_brief_range": duration_out_of_range,
    }

    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    print(f"effects WAV: {len(wav_files)}; music OGG: {len(ogg_files)}; masters: {len(master_files)}")
    print(f"brief families matched: {len(brief_families & provided_families)}/{len(brief_families)}")
    print(f"format errors: {len(format_errors)} {format_errors[:5]}")
    print(f"peak above {PEAK_TARGET_DBFS:g} dBFS: {len(peak_over_target)}")
    for name, peak in peak_over_target[:10]:
        print(f"  {name}: {peak} dBFS")
    print(f"clipped-sample files: {len(clipping)} {clipping[:5]}")
    print(f"duration outside brief range: {len(duration_out_of_range)}")
    for item in duration_out_of_range[:10]:
        print(f"  {item}")
    print(f"missing families: {report['brief']['missing']}")
    print(f"extra families: {report['brief']['extra']}")
    for stem, m in report["music"].items():
        print(f"  {stem}: {m['duration_s']} s, peak {m['decoded_peak_dbfs']} dBFS, "
              f"I {m['ebur128']['integrated_lufs']} LUFS, TP {m['ebur128']['true_peak_dbtp']} dBTP, "
              f"errors {len(m['decode_errors'])}")
    print(f"-> {OUT.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
