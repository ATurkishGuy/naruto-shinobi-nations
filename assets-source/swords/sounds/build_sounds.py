"""Seven Swords sounds: CC0 files (cc0/, see CREDITS.md) plus a few synthesized ones, written as mono .ogg
into the mod's resources, and the matching sounds.json entries. Run from the project root:
    python assets-source/swords/sounds/build_sounds.py
Needs numpy and ffmpeg on PATH."""
import json
import os
import subprocess
import wave

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, "cc0")
TMP = os.path.join(HERE, "synth")
OUT = os.path.join("src", "main", "resources", "assets", "naruto_shinobi_nations", "sounds", "sword")
SOUNDS_JSON = os.path.join("src", "main", "resources", "assets", "naruto_shinobi_nations", "sounds.json")
RATE = 44100
rng = np.random.default_rng(7)


def ffmpeg(src, dst, filters=""):
    args = ["ffmpeg", "-y", "-v", "error", "-i", src, "-ac", "1", "-ar", str(RATE)]
    if filters:
        args += ["-af", filters]
    subprocess.run(args + ["-c:a", "libvorbis", "-q:a", "5", dst], check=True)


def write_wav(path, x):
    x = x / max(1e-9, np.max(np.abs(x))) * 0.9
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes((x * 32767).astype(np.int16).tobytes())


def env(n, attack, release):
    t = np.linspace(0, 1, n)
    return np.minimum(1, t / max(attack, 1e-4)) * np.clip((1 - t) / max(release, 1e-4), 0, 1)


def lowpass(x, cutoff):
    """One-pole low-pass; cutoff may be an array (a sweep)."""
    a = np.exp(-2 * np.pi * np.broadcast_to(cutoff, x.shape) / RATE)
    y = np.empty_like(x)
    prev = 0.0
    for i in range(len(x)):
        prev = (1 - a[i]) * x[i] + a[i] * prev
        y[i] = prev
    return y


def crackle(seconds, seed):
    """Lightning on a blade: dense random sparks over a buzzing hum."""
    r = np.random.default_rng(seed)
    n = int(seconds * RATE)
    t = np.arange(n) / RATE
    x = np.zeros(n)
    for _ in range(int(seconds * 90)):
        at = r.integers(0, n - 400)
        k = r.integers(40, 400)
        x[at:at + k] += r.normal(0, 1, k) * np.exp(-np.linspace(0, 6, k)) * r.uniform(0.3, 1)
    hum = np.sign(np.sin(2 * np.pi * 120 * t)) * 0.12 * (1 + 0.5 * np.sin(2 * np.pi * 7 * t))
    return np.tanh((x + hum) * 3) * env(n, 0.02, 0.35)


def mist(seconds):
    """Hidden Mist rolling out: slow, breathy low noise that swells and fades."""
    n = int(seconds * RATE)
    x = rng.normal(0, 1, n)
    x = lowpass(x, np.linspace(300, 1400, n) * (1 + 0.3 * np.sin(np.linspace(0, 9, n))))
    return x * np.sin(np.linspace(0, np.pi, n)) ** 1.5


def chakra_release(seconds):
    """Hiramekarei letting its stored chakra go: a rising tone with a rushing tail."""
    n = int(seconds * RATE)
    t = np.arange(n) / RATE
    f = 90 + 340 * (t / seconds) ** 0.6
    tone = np.sin(2 * np.pi * np.cumsum(f) / RATE) + 0.4 * np.sin(4 * np.pi * np.cumsum(f) / RATE)
    rush = lowpass(rng.normal(0, 1, n), np.linspace(400, 5000, n)) * 1.6
    return (tone * 0.8 + rush * np.linspace(0.2, 1, n)) * env(n, 0.15, 0.3)


def thread_zip(seconds):
    """Nuibari's thread pulled tight: a fast whistling zip."""
    n = int(seconds * RATE)
    t = np.arange(n) / RATE
    f = 2400 - 1700 * (t / seconds)
    whistle = np.sin(2 * np.pi * np.cumsum(f) / RATE) * 0.5
    hiss = rng.normal(0, 1, n) - lowpass(rng.normal(0, 1, n), 2000)
    return (whistle + hiss * 0.5) * env(n, 0.05, 0.4)


def fuse(seconds):
    """An explosive tag catching: crackling hiss rising to the blast."""
    n = int(seconds * RATE)
    hiss = rng.normal(0, 1, n) - lowpass(rng.normal(0, 1, n), 1500)
    pops = np.zeros(n)
    for _ in range(int(seconds * 40)):
        at = rng.integers(0, n - 200)
        pops[at:at + 120] += rng.normal(0, 1, 120) * np.exp(-np.linspace(0, 5, 120))
    return (hiss * np.linspace(0.3, 1, n) * 0.6 + pops) * env(n, 0.05, 0.1)


# event -> list of (output name, source in cc0/ or synth key, ffmpeg filters)
HEAVY = "asetrate=44100*0.72,aresample=44100,volume=1.0"   # slower and deeper: a big blade moving
EVENTS = {
    "swing_light": [("swing_light%d" % i, "swish-%d.wav" % s, "volume=1.3") for i, s in enumerate([1, 2, 5, 10, 11, 12], 1)],
    "swing_heavy": [("swing_heavy%d" % i, s, HEAVY) for i, s in enumerate(["swish-3.wav", "swish-7.wav", "swish-8.wav", "swish-9.wav", "swing.wav", "swing2.wav"], 1)],
    "hit": [("hit1", "knifeSlice.ogg", "volume=1.8"), ("hit2", "knifeSlice2.ogg", "volume=1.6"), ("hit3", "chop.ogg", "volume=1.6")],
    "draw": [("draw%d" % i, s, "") for i, s in enumerate(["sword-unsheathe.wav", "sword-unsheathe2.wav", "sword-unsheathe3.wav", "sword-unsheathe4.wav", "sword-unsheathe5.wav"], 1)],
    "samehada_bite": [("samehada_bite%d" % i, s, "asetrate=44100*0.8,aresample=44100,volume=2.2") for i, s in enumerate(["bite-small.wav", "bite-small2.wav", "bite-small3.wav"], 1)],
    "samehada_growl": [("samehada_growl%d" % i, s, "volume=1.4") for i, s in enumerate(["mnstr2.wav", "mnstr5.wav", "mnstr9.wav"], 1)],
    "clang": [("clang1", "metal-ringing.wav", "asetrate=44100*0.7,aresample=44100,volume=1.5"), ("clang2", "metalPot2.ogg", "asetrate=44100*0.8,aresample=44100,volume=1.3")],
    "kiba_crackle": [("kiba_crackle%d" % i, ("crackle", i), "") for i in (1, 2, 3)],
    "mist": [("mist", ("mist",), "")],
    "chakra_release": [("chakra_release", ("chakra",), "")],
    "thread": [("thread", ("thread",), "")],
    "fuse": [("fuse", ("fuse",), "")],
}
SYNTH = {
    "crackle": lambda i: crackle(0.7 + 0.15 * i, i),
    "mist": lambda: mist(2.2),
    "chakra": lambda: chakra_release(1.1),
    "thread": lambda: thread_zip(0.45),
    "fuse": lambda: fuse(0.6),
}


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(TMP, exist_ok=True)
    entries = {}
    for event, files in EVENTS.items():
        names = []
        for name, source, filters in files:
            if isinstance(source, tuple):
                src = os.path.join(TMP, name + ".wav")
                write_wav(src, SYNTH[source[0]](*source[1:]))
            else:
                src = os.path.join(SRC, source)
            ffmpeg(src, os.path.join(OUT, name + ".ogg"), filters)
            names.append("naruto_shinobi_nations:sword/" + name)
        entries["sword." + event] = {"subtitle": "subtitles.naruto_shinobi_nations.sword." + event, "sounds": names}
    with open(SOUNDS_JSON, encoding="utf-8") as f:
        sounds = json.load(f)
    sounds = {k: v for k, v in sounds.items() if not k.startswith("sword.")}
    sounds.update(entries)
    with open(SOUNDS_JSON, "w", encoding="utf-8") as f:
        json.dump(sounds, f, indent=2)
        f.write("\n")
    print("sounds:", len(entries), "events,", sum(len(v["sounds"]) for v in entries.values()), "files")


if __name__ == "__main__":
    main()
