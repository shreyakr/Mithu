#!/usr/bin/env python3
"""
Generate Hindi TTS audio files for Mithu Seekho using gTTS.

Writes MP3 files directly into app/src/main/res/raw/ with the exact
filenames that AudioResources.kt expects. Re-running overwrites
existing files (idempotent).

Usage:
    pip3 install gTTS
    python3 scripts/generate_tts.py
"""

import os
import sys
from gtts import gTTS

# Resolve output directory relative to this script's location
SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
RAW_DIR = os.path.join(SCRIPT_DIR, "..", "app", "src", "main", "res", "raw")

# (filename_without_extension, Hindi text to speak)
AUDIO_MANIFEST = [
    # Color words
    ("audio_laal", "लाल"),
    ("audio_neela", "नीला"),
    ("audio_peela", "पीला"),
    ("audio_hara", "हरा"),
    ("audio_narangi", "नारंगी"),
    ("audio_baingani", "बैंगनी"),
    ("audio_gulabi", "गुलाबी"),
    ("audio_safed", "सफ़ेद"),

    # Question prompts ("Where is [color]?")
    ("audio_laal_kahan_hai", "लाल कहाँ है?"),
    ("audio_neela_kahan_hai", "नीला कहाँ है?"),
    ("audio_peela_kahan_hai", "पीला कहाँ है?"),
    ("audio_hara_kahan_hai", "हरा कहाँ है?"),
    ("audio_narangi_kahan_hai", "नारंगी कहाँ है?"),
    ("audio_baingani_kahan_hai", "बैंगनी कहाँ है?"),
    ("audio_gulabi_kahan_hai", "गुलाबी कहाँ है?"),
    ("audio_safed_kahan_hai", "सफ़ेद कहाँ है?"),

    # Common phrases
    ("audio_bolo", "बोलो"),
    ("audio_shabash", "शाबाश!"),
    ("audio_yeh_hai", "यह है"),
    ("audio_namaste", "नमस्ते दोस्त! मिठू आया!"),
    ("audio_bye_bye", "बाय बाय!"),
]


def main():
    os.makedirs(RAW_DIR, exist_ok=True)
    total = len(AUDIO_MANIFEST)

    for i, (filename, text) in enumerate(AUDIO_MANIFEST, 1):
        out_path = os.path.join(RAW_DIR, f"{filename}.mp3")
        print(f"[{i}/{total}] Generating {filename}.mp3 — \"{text}\"")
        try:
            tts = gTTS(text=text, lang="hi", slow=False)
            tts.save(out_path)
            size = os.path.getsize(out_path)
            if size < 500:
                print(f"  WARNING: file is suspiciously small ({size} bytes)")
        except Exception as e:
            print(f"  ERROR: {e}", file=sys.stderr)
            sys.exit(1)

    print(f"\nDone. {total} audio files written to {RAW_DIR}")
    print("audio_placeholder.mp3 was NOT overwritten (intentionally silent).")


if __name__ == "__main__":
    main()
