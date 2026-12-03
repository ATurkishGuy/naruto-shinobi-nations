"""The Sage Realm's biome music (PLAN_SENJUTSU.md 9), synthesised with the story's instruments (make_story_music.py):
no recordings, no samples.

  toad   Myoboku Mountain: a koto turning in the warm yo scale, a flute over mountain mist, a soft taiko, a frog's plunk
  snake  Ryuchi Cave: a low drone, water dripping, glass notes in the in-sen scale, a slow heartbeat far off
  slug   Shikkotsu Forest: slow strings, temple bells, long flute breaths, a stream

    python assets-source/music/make_sage_music.py        (from the project root)
Writes src/main/resources/assets/naruto_shinobi_nations/sounds/music/sage_*.ogg (sounds.json: music.sage_*).
"""
import os
import subprocess
import sys

import numpy as np
from scipy.io import wavfile

sys.path.insert(0, os.path.dirname(__file__))
import make_story_music as M  # noqa: E402
from make_story_music import SR, t, add, lowpass, bandpass, reverb, loop, norm, pluck, flute, glass, bell, taiko, heartbeat, drip, pad, saw  # noqa: E402

OUT = "src/main/resources/assets/naruto_shinobi_nations/sounds/music"


def toad():
    L = 72
    beat = 60 / 84
    tt = t(L)
    out = 0.1 * pad(["G2", "D3", "B3"], tt, 900, 5)
    figure = [0, 2, 4, 5, 4, 2, 3, 1]
    i, at = 0, 0.0
    while at < L - 2.5:   # koto: a light, hopping figure
        add(out, at, 0.4 * pluck(M.yo(figure[i % 8] + (5 if (i // 16) % 2 else 0), 3), 1.8, 0.6))
        if i % 8 == 0:
            add(out, at, 0.35 * taiko(False))
        if i % 16 == 6:
            add(out, at + beat / 4, 0.22 * pluck(M.yo(0, 2), 0.6, 0.2))   # a frog's plunk, low and short
        at += beat / 2
        i += 1
    tune = [(4, 1), (5, 1), (7, 2), (5, 1), (4, 1), (2, 2), (4, 2), (1, 1), (2, 1), (0, 4)]
    at = 8 * beat
    while at < L - 10:
        for note, beats in tune:
            add(out, at, 0.28 * flute(M.yo(note, 4), beats * beat * 1.05))
            at += beats * beat
        at += 8 * beat
    return norm(loop(reverb(out, 2.6, 0.38, 6000)), 0.55)


def snake():
    L = 72
    tt = t(L)
    out = 0.3 * lowpass(saw(M.hz("D1"), tt, 6) + 0.6 * saw(M.hz("Ab1"), tt, 5), 220) * (0.6 + 0.4 * np.sin(2 * np.pi * tt / 19))
    out += 0.05 * bandpass(np.random.default_rng(7).standard_normal(len(tt)), 300, 900) * (0.5 + 0.5 * np.sin(2 * np.pi * tt / 13))   # cave air
    rng = np.random.default_rng(11)
    at = 1.0
    while at < L - 1:   # water dripping somewhere
        add(out, at, 0.3 * drip())
        at += rng.uniform(1.2, 4.0)
    at = 6.0
    notes = [0, 3, 1, 4, 2, 0, 5, 3]
    k = 0
    while at < L - 6:   # glass notes, far apart: eyes opening in the dark
        add(out, at, 0.25 * glass(M.scale(notes[k % len(notes)], 4), 3.5))
        at += rng.uniform(4.0, 7.0)
        k += 1
    at = 3.0
    while at < L - 2:   # a heartbeat far off, now and then
        add(out, at, 0.35 * heartbeat())
        at += 8.0
    return norm(loop(reverb(out, 3.5, 0.5, 3500)), 0.55)


def slug():
    L = 76
    tt = t(L)
    out = 0.12 * pad(["C3", "G3", "E4"], tt, 1100, 5) + 0.08 * pad(["A2", "E3", "C4"], tt, 900, 4) * (0.5 + 0.5 * np.sin(2 * np.pi * tt / 23))
    out += 0.04 * bandpass(np.random.default_rng(5).standard_normal(len(tt)), 2000, 6000) * (0.7 + 0.3 * np.sin(2 * np.pi * tt / 3.7))   # a stream
    for k, at in enumerate(np.arange(2.0, L - 4, 9.5)):   # temple bells
        add(out, at, 0.22 * bell(M.hz(["C4", "G3", "E4", "A3"][k % 4]), 3.5))
    tune = [("E5", 4), ("D5", 2), ("C5", 6), ("G4", 4), ("A4", 8)]
    at = 10.0
    while at < L - 14:   # the flute: long, slow breaths
        for note, secs in tune:
            add(out, at, 0.22 * flute(M.hz(note), secs * 0.9))
            at += secs
        at += 10.0
    return norm(loop(reverb(out, 3.0, 0.45, 5000)), 0.5)


def write(name, x):
    os.makedirs(OUT, exist_ok=True)
    wav = os.path.join(OUT, name + ".wav")
    wavfile.write(wav, SR, (np.clip(x, -1, 1) * 32767).astype(np.int16))
    ogg = os.path.join(OUT, name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-ac", "1", "-c:a", "libvorbis", "-q:a", "3", ogg], check=True)
    os.remove(wav)
    print(f"{name}.ogg {len(x) / SR:.1f}s {os.path.getsize(ogg) // 1024} KB")


if __name__ == "__main__":
    for name, make in (("sage_toad", toad), ("sage_snake", snake), ("sage_slug", slug)):
        write(name, make())
