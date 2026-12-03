"""The story's music and sounds (HIKAYE_UNUTULAN_SHINOBI.md, part 6), synthesised here from nothing: no outside
recordings, no samples. numpy writes each piece, ffmpeg makes it Ogg Vorbis.

Run: python assets-source/music/make_story_music.py <project root>
Writes story-addon/src/main/resources/assets/naruto_shinobi_nations_story/sounds/story/*.ogg.

  cave     the Silent Cave: a low drone, wind, water dripping, a far heartbeat
  explore  the roads: flute and koto in the in-sen scale (D Eb G A C), uneasy and calm
  tension  the fight and the timed choices: taiko and trembling strings
  memory   a memory: the main theme on a broken, muffled music box
  whisper  the Whisper's motif: four rubbing glass notes swelling out of a backwards echo
  heartbeat, bell, tick: the dialogue's little sounds
  home     Yankı's morning: koto and flute in a warm major pentatonic, a music box (the home before it was lost)
  grief    loss: slow low strings and one flute
  war      the Crimson Years and the valley fight: big taiko, a choir's "ah", low brass stabs
  stealth  the watcher's nights and the camp: off-beat pizzicato, a soft pulse
  hero     the hero's days: bright flute over koto and taiko
  echo     Yankı's air: a drone and the home tune heard as if through water
  crack    the truth: breaking glass, a falling bass, the Whisper's motif out of tune
Run with names after the root to make only those pieces.
Loops are crossfaded end into start so they repeat without a seam.
"""
import os
import subprocess
import sys

import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, fftconvolve, lfilter

SR = 44100
rng = np.random.default_rng(1729)


def t(seconds):
    return np.arange(int(seconds * SR)) / SR


def lowpass(x, hz, order=2):
    b, a = butter(order, hz / (SR / 2), "low")
    return lfilter(b, a, x)


def highpass(x, hz, order=2):
    b, a = butter(order, hz / (SR / 2), "high")
    return lfilter(b, a, x)


def bandpass(x, lo, hi, order=2):
    b, a = butter(order, [lo / (SR / 2), hi / (SR / 2)], "band")
    return lfilter(b, a, x)


def reverb(x, seconds=2.5, mix=0.35, damp=3000):
    """A plain reverb: convolution with decaying, darkened noise."""
    n = int(seconds * SR)
    ir = rng.standard_normal(n) * np.exp(-np.linspace(0, 7, n))
    ir = lowpass(ir, damp)
    ir /= np.sqrt(np.sum(ir ** 2))
    wet = fftconvolve(x, ir)[: len(x)]
    return x * (1 - mix) + wet * mix


def add(buf, at, sound):
    i = int(at * SR)
    if i >= len(buf):
        return
    end = min(len(buf), i + len(sound))
    buf[i:end] += sound[: end - i]


def hz(note):
    """A note name like D4, Eb5 to Hz."""
    names = {"C": 0, "Db": 1, "D": 2, "Eb": 3, "E": 4, "F": 5, "Gb": 6, "G": 7, "Ab": 8, "A": 9, "Bb": 10, "B": 11, "C#": 1, "F#": 6, "G#": 8}
    name, octave = note[:-1], int(note[-1])
    return 440.0 * 2 ** ((names[name] + 12 * (octave + 1) - 69) / 12)


def loop(x, fade=2.0):
    """Folds the tail onto the head so the piece loops without a click."""
    n = int(fade * SR)
    head, tail = x[:n].copy(), x[-n:]
    ramp = np.linspace(0, 1, n)
    out = x[: len(x) - n].copy()
    out[:n] = head * ramp + tail * (1 - ramp)
    return out


def norm(x, peak=0.7):
    return x / (np.max(np.abs(x)) + 1e-9) * peak


# ------------------------------------------------------------------ voices

def thump(f0=55, length=0.35):
    tt = t(length)
    f = f0 * (1 + 1.5 * np.exp(-tt * 30))
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-tt * 9)


def heartbeat():
    out = np.zeros(int(0.9 * SR))
    add(out, 0.0, thump(52, 0.3))
    add(out, 0.22, 0.7 * thump(48, 0.3))
    return lowpass(out, 400)


def drip():
    f = rng.uniform(1100, 2300)
    tt = t(0.25)
    f_t = f * (1 + 0.6 * np.exp(-tt * 40))   # a falling "plink"
    return np.sin(2 * np.pi * np.cumsum(f_t) / SR) * np.exp(-tt * 28) * 0.5


def pluck(f, length=2.0, bright=0.5):
    """Karplus-Strong: a koto-like string."""
    n = int(SR / f)
    excite = np.zeros(int(length * SR))
    excite[:n] = rng.uniform(-1, 1, n)
    a = np.zeros(n + 2)
    a[0] = 1.0
    a[n] -= 0.996 * bright
    a[n + 1] -= 0.996 * (1 - bright)
    return lfilter([1.0], a, excite)   # y[i] = x[i] + 0.996 * (bright y[i-n] + (1-bright) y[i-n-1])


def flute(f, length):
    tt = t(length)
    vib = 1 + 0.006 * np.sin(2 * np.pi * 5.2 * tt) * np.minimum(1, tt / 0.6)
    phase = 2 * np.pi * np.cumsum(f * vib) / SR
    tone = np.sin(phase) + 0.18 * np.sin(2 * phase) + 0.06 * np.sin(3 * phase)
    breath = bandpass(rng.standard_normal(len(tt)), f * 0.8, min(f * 3, 15000)) * 0.12
    env = np.minimum(1, tt / 0.25) * np.minimum(1, (length - tt) / 0.4)
    return (tone + breath) * np.clip(env, 0, 1)


def glass(f, length):
    """Inharmonic, glassy: the Whisper's notes."""
    tt = t(length)
    parts = [(1, 1.0), (2.32, 0.5), (4.25, 0.3), (6.63, 0.15)]
    s = sum(a * np.sin(2 * np.pi * f * k * tt) * np.exp(-tt * (1.5 + k)) for k, a in parts)
    return s * np.minimum(1, tt / 0.01)


def bell(f=196, length=2.6):
    tt = t(length)
    parts = [(0.5, 0.6), (1, 1.0), (2.76, 0.5), (5.4, 0.25), (8.93, 0.12)]
    return sum(a * np.sin(2 * np.pi * f * k * tt + k) * np.exp(-tt * (0.8 + k * 0.6)) for k, a in parts)


def saw(f, tt, harmonics=8):
    return sum(np.sin(2 * np.pi * f * k * tt) / k for k in range(1, harmonics + 1))


def taiko(big=True):
    tt = t(0.6)
    f = (58 if big else 90) * (1 + 1.2 * np.exp(-tt * 25))
    body = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-tt * (6 if big else 10))
    skin = highpass(rng.standard_normal(len(tt)), 900) * np.exp(-tt * 60) * 0.25
    return body + skin


# ------------------------------------------------------------------ pieces

def cave():
    L = 52
    tt = t(L)
    lfo = 0.6 + 0.4 * np.sin(2 * np.pi * tt / 13)
    drone = (saw(55, tt, 6) + 0.6 * saw(82.41 * 1.002, tt, 5) + 0.4 * saw(110 * 0.998, tt, 4)) * lfo
    drone = lowpass(drone, 380) * 0.5
    wind = lowpass(np.cumsum(rng.standard_normal(len(tt))) * 0.002, 600)
    wind = highpass(wind, 40) * (0.5 + 0.5 * np.sin(2 * np.pi * tt / 9.0 + 1)) * 2.5
    out = drone + wind
    at = 0.7
    while at < L - 1:
        add(out, at, drip() * rng.uniform(0.3, 0.8))
        at += rng.exponential(2.1) + 0.4
    beat = 0.0
    while beat < L - 1:
        add(out, beat, heartbeat() * 0.35)
        beat += 1.55
    return norm(loop(reverb(out, 3.5, 0.45, 2500)), 0.6)


INSEN = ["D", "Eb", "G", "A", "C"]


def scale(i, base=4):
    return hz(INSEN[i % 5] + str(base + i // 5))


def explore():
    L = 66
    tt = t(L)
    out = 0.25 * lowpass(saw(hz("D2"), tt, 5) + 0.7 * saw(hz("A2"), tt, 4), 300) * (0.7 + 0.3 * np.sin(2 * np.pi * tt / 16))
    beat = 60 / 68
    pattern = [0, 2, 4, 3, 1, 2, 0, -1]
    i = 0
    at = 0.0
    while at < L - 2.5:   # koto: a slow, wandering figure
        step = pattern[i % len(pattern)]
        if step >= 0:
            add(out, at, 0.45 * pluck(scale(step + (5 if i % 16 >= 8 else 0), 3), 2.2, 0.55))
        if i % 4 == 0:
            add(out, at, 0.25 * pluck(scale(0, 2), 2.5, 0.5))
        at += beat
        i += 1
    phrases = [[(4, 2), (3, 1), (2, 3)], [(2, 1.5), (3, 1.5), (5, 2), (4, 2)], [(1, 2), (0, 4)], [(5, 1), (4, 1), (2, 2), (3, 3)]]
    at = 4.0
    k = 0
    while at < L - 8:   # the flute: long breaths, rests between
        for note, beats in phrases[k % len(phrases)]:
            add(out, at, 0.32 * flute(scale(note, 4), beats * beat * 1.05))
            at += beats * beat
        at += 3.5 * beat
        k += 1
    return norm(loop(reverb(out, 2.8, 0.4, 5000)), 0.6)


def tension():
    bpm = 100
    beat = 60 / bpm
    L = beat * 64
    tt = t(L)
    chord = saw(hz("D3"), tt) + saw(hz("F3"), tt) + saw(hz("Ab3"), tt) * 0.8 + 0.5 * saw(hz("Eb4"), tt)
    trem = 0.55 + 0.45 * np.sign(np.sin(2 * np.pi * 12 * tt))
    swell = 0.5 + 0.5 * np.sin(2 * np.pi * tt / (beat * 16) - np.pi / 2)
    out = lowpass(chord * trem, 1800) * 0.18 * (0.6 + 0.4 * swell)
    pat = [1, 0, 0, 2, 1, 0, 2, 0, 1, 0, 0, 2, 1, 2, 1, 2]
    for i in range(64 * 2):   # eighths
        p = pat[i % 16]
        if p == 1:
            add(out, i * beat / 2, 0.9 * taiko(True))
        elif p == 2:
            add(out, i * beat / 2, 0.45 * taiko(False))
        tick = highpass(rng.standard_normal(int(0.03 * SR)), 5000) * np.exp(-t(0.03) * 120) * 0.12
        add(out, i * beat / 2, tick)
    rise = bandpass(rng.standard_normal(int(beat * 8 * SR)), 300, 6000) * np.linspace(0, 0.35, int(beat * 8 * SR)) ** 2
    add(out, L - beat * 8, rise)
    return norm(loop(reverb(out, 1.6, 0.25, 6000), 0.5), 0.75)


THEME = [(2, 1), (3, 1), (4, 2), (3, 1), (2, 1), (1, 2), (0, 2), (1, 1), (2, 1), (4, 2), (5, 2), (4, 4)]


def memory():
    L = 44
    out = np.zeros(int(L * SR))
    beat = 0.62
    at = 1.0
    rep = 0
    while at < L - 6:
        for note, beats in THEME:
            f = scale(note + 5, 4) * (1 + 0.012 * np.sin(at * 1.7 + rep))   # the box is worn: it wavers
            loud = 0.9 if rep % 2 == 0 else 0.7
            add(out, at, bell(f, 1.8) * 0.5 * loud)
            add(out, at, glass(f * 2, 1.0) * 0.3 * loud)
            at += beats * beat * (1 + 0.04 * np.sin(at))   # and drags
        at += 2 * beat
        rep += 1
    crackle = np.zeros(len(out))
    idx = rng.integers(0, len(out), 900)
    crackle[idx] = rng.uniform(-0.4, 0.4, len(idx))
    out = lowpass(out, 2600) + lowpass(crackle, 3000) * 0.5 + lowpass(rng.standard_normal(len(out)), 800) * 0.01
    return norm(loop(reverb(out, 3.0, 0.5, 2500)), 0.55)


def whisper():
    L = 3.6
    out = np.zeros(int(L * SR))
    notes = ["E5", "F5", "B4", "C5"]
    for i, n in enumerate(notes):
        add(out, 0.7 + i * 0.42, glass(hz(n), 1.6) * 0.6)
    swell = reverb(out.copy(), 2.0, 1.0, 4000)[::-1] * np.linspace(0, 1, len(out)) ** 3   # a backwards echo leading in
    breath = bandpass(rng.standard_normal(len(out)), 1500, 6000)
    syll = np.clip(np.sin(2 * np.pi * 3.1 * t(L)) * np.sin(2 * np.pi * 0.7 * t(L)), 0, 1)
    out = out + 0.5 * swell + breath * syll * 0.06
    return norm(reverb(out, 2.2, 0.4, 5000), 0.7)


def tick():
    s = bandpass(rng.standard_normal(int(0.05 * SR)), 1800, 5000) * np.exp(-t(0.05) * 90)
    return norm(s, 0.4)


# ------------------------------------------------------------------ chapters 2-4 (HIKAYE_TAM_METIN.md)

YO = ["D", "E", "G", "A", "B"]   # a warm, major pentatonic: home before it was lost


def yo(i, base=4):
    return hz(YO[i % 5] + str(base + i // 5))


def pad(notes, tt, cutoff=900, harmonics=6):
    """Slow strings: detuned saws, darkened, breathing."""
    s = sum(saw(hz(n) * d, tt, harmonics) for n in notes for d in (0.997, 1.003))
    return lowpass(s, cutoff) * (0.55 + 0.45 * np.sin(2 * np.pi * tt / 11 - np.pi / 2))


def choir(notes, tt):
    """An "ah" of many voices: saws through two vowel formants, a slow vibrato."""
    s = 0
    for n in notes:
        f = hz(n)
        for d in (0.995, 1.0, 1.005):
            vib = 1 + 0.004 * np.sin(2 * np.pi * (4.6 + d) * tt)
            s = s + np.sin(2 * np.pi * np.cumsum(f * d * vib) / SR) + 0.5 * np.sin(4 * np.pi * np.cumsum(f * d * vib) / SR)
    return bandpass(s, 600, 1300) + 0.6 * bandpass(s, 2200, 3000)


def home():
    L = 48
    beat = 60 / 72
    tt = t(L)
    out = 0.12 * pad(["D3", "A3", "F#4"], tt, 1200, 5)
    figure = [0, 2, 4, 2, 5, 4, 2, 1]
    i, at = 0, 0.0
    while at < L - 2.5:   # koto: a gentle, turning arpeggio
        add(out, at, 0.42 * pluck(yo(figure[i % 8] + (5 if (i // 16) % 2 else 0), 3), 2.0, 0.6))
        at += beat / 2
        i += 1
    tune = [(4, 2), (5, 1), (7, 3), (6, 1), (5, 1), (4, 2), (2, 2), (4, 4), (5, 2), (4, 1), (2, 1), (1, 2), (0, 4)]
    at = 2 * beat
    while at < L - 10:
        for note, beats in tune:   # the flute: the home tune
            add(out, at, 0.3 * flute(yo(note, 4), beats * beat * 1.05))
            at += beats * beat
        at += 4 * beat
    for k in range(0, int(L / (beat * 8))):   # a music box every other bar: the theme, still whole
        add(out, k * beat * 8 + beat * 3, 0.18 * bell(yo(7 + k % 3, 4), 1.6))
    return norm(loop(reverb(out, 2.4, 0.35, 6000)), 0.6)


def grief():
    L = 56
    tt = t(L)
    chords = [["D3", "F3", "A3"], ["Bb2", "D3", "F3"], ["G2", "Bb2", "D3"], ["A2", "C#3", "E3"]]
    out = np.zeros(len(tt))
    seg = L / len(chords)
    for k, ch in enumerate(chords):
        a, b = int(k * seg * SR), int(min(L, (k + 1) * seg + 2) * SR)
        part = 0.16 * pad(ch, t((b - a) / SR), 700, 6) * np.minimum(1, t((b - a) / SR) / 3) * np.minimum(1, (((b - a) / SR) - t((b - a) / SR)) / 2.5)
        out[a:a + len(part)] += part[:len(out) - a]
    line = [("A4", 3), ("F4", 2), ("E4", 1), ("D4", 4), ("C#4", 2), ("D4", 2), ("E4", 2), ("F4", 4), ("E4", 2), ("D4", 6)]
    at = 4.0
    for note, beats in line:   # one flute, alone
        add(out, at, 0.26 * flute(hz(note), beats * 0.9))
        at += beats * 0.95
    for k in range(5):
        add(out, 3 + k * 11.0, 0.12 * bell(hz("D3"), 3.0))
    return norm(loop(reverb(out, 4.0, 0.55, 2400), 3.0), 0.55)


def war():
    bpm = 120
    beat = 60 / bpm
    L = beat * 80
    tt = t(L)
    out = 0.09 * choir(["D3", "A3", "D4"], tt) * (0.6 + 0.4 * np.sin(2 * np.pi * tt / (beat * 16)))
    out += 0.14 * lowpass(saw(hz("D2"), tt, 8) + saw(hz("A1"), tt, 8), 260)
    pat = [1, 0, 2, 0, 1, 1, 2, 0, 1, 0, 2, 2, 1, 0, 2, 1]
    for i in range(int(L / (beat / 2))):
        p = pat[i % 16]
        if p:
            add(out, i * beat / 2, (0.95 if p == 1 else 0.5) * taiko(p == 1))
    stab = [0, 3, 6, 10, 12]
    for bar in range(int(L / (beat * 4))):   # low brass-like stabs on the bar's off-beats
        for s_ in stab[: 2 + bar % 3]:
            n = int(0.35 * SR)
            add(out, bar * beat * 4 + s_ * beat / 4, 0.12 * lowpass(saw(hz("D3"), t(0.35), 10), 900) * np.exp(-t(0.35) * 6)[:n])
    return norm(loop(reverb(out, 2.0, 0.3, 5000), 0.6), 0.78)


def stealth():
    bpm = 88
    beat = 60 / bpm
    L = beat * 64
    tt = t(L)
    out = 0.1 * lowpass(saw(hz("D2"), tt, 4), 200) * (0.5 + 0.5 * np.sin(2 * np.pi * tt / (beat * 8)))
    notes = ["D3", "F3", "A3", "Eb3", "D3", "C3", "D3", "Ab3"]
    for i in range(int(L / beat)):   # pizzicato on the off-beats: tiptoe
        if i % 2 == 1 or i % 8 == 6:
            add(out, i * beat + beat / 2, 0.32 * pluck(hz(notes[i % 8]), 0.6, 0.35))
        if i % 4 == 0:
            add(out, i * beat, 0.25 * thump(48, 0.3))
        tick_ = highpass(rng.standard_normal(int(0.02 * SR)), 6000) * np.exp(-t(0.02) * 160) * 0.05
        add(out, i * beat + beat * 0.75, tick_)
    for k in range(4):
        add(out, k * beat * 16 + beat * 9, 0.15 * glass(hz("E5"), 1.4))
    return norm(loop(reverb(out, 1.8, 0.3, 4000)), 0.55)


def hero():
    bpm = 96
    beat = 60 / bpm
    L = beat * 72
    tt = t(L)
    out = 0.1 * pad(["D3", "A3", "D4", "F#4"], tt, 1500, 5)
    for i in range(int(L / (beat / 2))):
        add(out, i * beat / 2, 0.3 * pluck(yo([0, 4, 2, 4, 5, 4, 2, 4][i % 8], 3), 1.4, 0.65))
        if i % 8 == 0:
            add(out, i * beat / 2, 0.4 * taiko(True))
        elif i % 8 == 6:
            add(out, i * beat / 2, 0.25 * taiko(False))
    tune = [(5, 1), (7, 1), (9, 2), (7, 1), (9, 1), (10, 3), (9, 1), (7, 2), (5, 2), (7, 4), (4, 2), (5, 2), (7, 6)]
    at = beat * 4
    while at < L - 12:
        for note, beats in tune:
            add(out, at, 0.3 * flute(yo(note, 3), beats * beat))
            at += beats * beat
        at += beat * 4
    return norm(loop(reverb(out, 2.2, 0.3, 7000)), 0.62)


def echo():
    L = 50
    tt = t(L)
    out = 0.16 * lowpass(saw(hz("D2"), tt, 4) + 0.7 * saw(hz("A2") * 1.002, tt, 3), 320) * (0.6 + 0.4 * np.sin(2 * np.pi * tt / 17))
    at = 2.0
    k = 0
    while at < L - 6:   # pieces of the home tune, slowed, as if heard through water
        note = [7, 6, 5, 4, 2][k % 5]
        add(out, at, 0.22 * lowpass(bell(yo(note, 3), 3.0), 1600))
        at += rng.uniform(3.5, 6.0)
        k += 1
    swell = reverb(np.concatenate([np.zeros(SR), glass(hz("B4"), 2.0)]), 2.5, 1.0, 3000)[::-1]
    for s_ in (8.0, 31.0):
        add(out, s_, 0.25 * swell)
    return norm(loop(reverb(out, 3.5, 0.5, 2200), 2.5), 0.5)


def crack():
    L = 30
    tt = t(L)
    out = 0.2 * lowpass(saw(hz("D1") * (1 - 0.06 * np.minimum(1, tt / 4)), tt, 10), 180)   # the bass falls
    out += 0.08 * bandpass(saw(hz("Eb4"), tt, 6) + saw(hz("D4") * 1.004, tt, 6), 500, 2500) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.25 * tt))
    for at in (0.3, 11.0, 21.5):   # glass, breaking
        n = int(1.2 * SR)
        shards = highpass(rng.standard_normal(n), 3500) * np.exp(-t(1.2) * 5) * 0.4
        for f in rng.uniform(2500, 7000, 6):
            shards += 0.12 * np.sin(2 * np.pi * f * t(1.2)) * np.exp(-t(1.2) * rng.uniform(3, 8))
        add(out, at, shards)
        add(out, at + 0.05, 0.8 * thump(36, 1.2))
    for i, n in enumerate(["E5", "F5", "B4", "C5"]):   # the Whisper's motif, out of tune
        add(out, 4 + i * 1.1, 0.25 * glass(hz(n) * 0.97, 2.4))
    return norm(loop(reverb(out, 3.0, 0.45, 3000), 2.0), 0.7)


# ------------------------------------------------------------------ out

def write(root, name, x):
    out_dir = os.path.join(root, "story-addon/src/main/resources/assets/naruto_shinobi_nations_story/sounds/story")
    os.makedirs(out_dir, exist_ok=True)
    wav = os.path.join(out_dir, name + ".wav")
    wavfile.write(wav, SR, (np.clip(x, -1, 1) * 32767).astype(np.int16))
    ogg = os.path.join(out_dir, name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "4", ogg], check=True)
    os.remove(wav)
    print(f"{name}.ogg {len(x) / SR:.1f}s {os.path.getsize(ogg) // 1024} KB")


def main(root, only=None):
    pieces = {"cave": cave, "explore": explore, "tension": tension, "memory": memory, "whisper": whisper,
              "heartbeat": lambda: norm(heartbeat(), 0.8), "bell": lambda: norm(reverb(bell(), 2.0, 0.35), 0.7), "tick": tick,
              "home": home, "grief": grief, "war": war, "stealth": stealth, "hero": hero, "echo": echo, "crack": crack}
    for name, make in pieces.items():
        if not only or name in only:
            write(root, name, make())


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2:])
