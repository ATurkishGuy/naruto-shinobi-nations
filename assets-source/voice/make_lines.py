"""Every spoken story line read out in Japanese, line by line (user, 3 Dec 2026: "the voice is shorter than the text;
voice the Japanese of what is written, through the whole story"). Made with the same locally running VOICEVOX engine
and the same cast as make_voices.py; characters that script has no voice for get one from a pool, the same each run.

Run (VOICEVOX engine on 127.0.0.1:50021):  python assets-source/voice/make_lines.py
Reads  story-addon/.../data/naruto_shinobi_nations_story/story/scenes.json (who says which line) and lang/ja_jp.json.
Writes story-addon/.../sounds/line/<line>.ogg, the "line.<line>" entries of sounds.json (client/StoryScreen plays the
page's own line first and falls back to the short mood voices), assets-source/voice/lines_manifest.json (what text each
file was made from: a rerun only makes the changed or new ones) and adds the new voices to credits.txt.
The narrator and the player ("you") stay unvoiced.
"""
import hashlib
import json
import os
import re
import subprocess
import sys

sys.path.insert(0, os.path.dirname(__file__))
import make_voices as mv  # noqa: E402  the engine calls, the cast, the styles

DATA = os.path.join(mv.ROOT, "story-addon", "src", "main", "resources", "data", "naruto_shinobi_nations_story", "story", "scenes.json")
LANG = os.path.join(mv.ASSETS, "lang", "ja_jp.json")
OUT = os.path.join(mv.ASSETS, "sounds", "line")
MANIFEST = os.path.join(os.path.dirname(__file__), "lines_manifest.json")
PREFIX = "text.naruto_shinobi_nations."
ENCODE = "24k-q0"   # part of each file's stamp: changing the encoding remakes them all

FEMALE = {"akari", "ameyuri", "guren", "kin", "kurotsuchi", "mio", "nanami", "sayo"}   # beyond the cast in make_voices.CAST
OLD = {"oldkage"}
MALE_POOL = ["玄野武宏", "白上虎太郎", "青山龍星", "剣崎雌雄", "雀松朱司", "麒ヶ島宗麟", "栗田まろん", "†聖騎士 紅桜†"]
FEMALE_POOL = ["冥鳴ひまり", "春歌ナナ", "小夜/SAYO", "もち子さん", "櫻歌ミコ", "東北イタコ", "琴詠ニア", "東北ずん子"]   # none of the heroines' voices
OLD_POOL = ["ちび式じい", "麒ヶ島宗麟"]
SAME_AS = {"akari": "whisper"}   # Akari is the Whisper, heard plainly once the mask is off (whisper-is-akari)


def line_id(key):
    """story.ch0_hana.2|arg -> ch0_hana_2; client/StoryScreen.lineSound does the same."""
    key = key.split("|")[0]
    if key.startswith("story."):
        key = key[len("story."):]
    return re.sub(r"[^a-z0-9_]", "_", key.lower().replace(".", "_"))


def tone(scene_id, music):
    """StoryVoice.tone(sceneId, music), kept in step."""
    s = scene_id or ""
    if "jealous_forgive" in s or "repair_done" in s:
        return "happy"
    if "jealous_leave" in s or "jealous_end" in s or s.endswith("_breakup"):
        return "sad"
    if "jealous" in s or s.endswith("_rival") or "open_refuse" in s:
        return "angry"
    if "_cold" in s or "reject" in s or "confront" in s or "betray" in s:
        return "angry"
    if "grief" in s or "_dark_stay" in s or "death" in s or "farewell" in s or music == "grief":
        return "sad"
    if "_talk1" in s or "date" in s or "propos" in s:
        return "shy"
    if "_done" in s or "married" in s or "_talk2" in s or "gift" in s or music == "home":
        return "happy"
    if music in ("war", "tension"):
        return "battle"
    return "normal"


def speakable(text):
    text = re.sub(r"§.", "", text)
    text = re.sub(r"%(\d+\$)?[sd]", "", text).replace("%%", "%")
    text = text.strip()
    return text if re.search(r"[぀-ヿ一-鿿]", text) else None


def voice_for(who, speakers):
    """(engine name, styles, first style, pitch, speed, intonation, whispered style) for any speaker."""
    cast_id = SAME_AS.get(who, who)
    if cast_id in mv.CAST:
        names, _, pitch, speed, inton = mv.CAST[cast_id]
        name, styles, first = mv.styles_of(speakers, names)
        whisper = mv.WHISPERED.get(cast_id) if who == cast_id else None
        calm = mv.CALM.get(cast_id)
        if name:
            return name, styles, first, pitch, speed, inton, whisper, calm
    pool = OLD_POOL if who in OLD else FEMALE_POOL if who in FEMALE else MALE_POOL
    h = int(hashlib.md5(who.encode("utf-8")).hexdigest(), 16)
    for k in range(len(pool)):
        name, styles, first = mv.styles_of(speakers, [pool[(h + k) % len(pool)]])
        if name:
            # a pitch and pace of their own, so two pool speakers on one voice still differ
            return name, styles, first, ((h >> 8) % 9 - 4) * 0.012, 0.95 + ((h >> 16) % 11) * 0.01, 1.0 + ((h >> 24) % 5) * 0.06, None, None
    return None


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    try:
        speakers = json.loads(mv.call("/speakers"))
    except Exception as e:  # noqa: BLE001
        sys.exit("VOICEVOX engine not reachable on %s (%s): open VOICEVOX first" % (mv.ENGINE, e))
    with open(DATA, encoding="utf-8") as f:
        scenes = json.load(f)
    with open(LANG, encoding="utf-8") as f:
        ja = json.load(f)
    manifest = json.load(open(MANIFEST, encoding="utf-8")) if os.path.exists(MANIFEST) else {}
    jobs = {}
    for scene_id, scene in scenes.items():
        for line in scene["lines"]:
            who = line["who"][4:] if line["who"].startswith("rec_") else line["who"]
            if who in ("narrator", "you"):
                continue
            text = speakable(ja.get(PREFIX + line["key"].split("|")[0], ""))
            lid = line_id(line["key"])
            if text and lid not in jobs:
                jobs[lid] = (who, text, tone(scene_id, scene.get("music", "")))
    os.makedirs(OUT, exist_ok=True)
    sounds_path = os.path.join(mv.ASSETS, "sounds.json")
    with open(sounds_path, encoding="utf-8") as f:
        sounds = {k: v for k, v in json.load(f).items() if not k.startswith("line.")}
    credits_path = os.path.join(os.path.dirname(__file__), "credits.txt")
    credits = {c for c in open(credits_path, encoding="utf-8").read().splitlines() if c} if os.path.exists(credits_path) else set()
    voices, made = {}, 0
    for n, (lid, (who, text, emotion)) in enumerate(sorted(jobs.items()), 1):
        if who not in voices:
            voices[who] = voice_for(who, speakers)
        v = voices[who]
        if v is None:
            print("no voice for", who)
            continue
        name, styles, first, pitch, speed, inton, whispered, calm = v
        wanted = [whispered] if whispered else [calm] if calm and emotion == "normal" else []
        stamp = hashlib.md5(("%s|%s|%s|%s|%s" % (ENCODE, name, text, emotion, pitch) + ("|%s" % wanted if wanted else "")).encode("utf-8")).hexdigest()
        ogg = os.path.join(OUT, lid + ".ogg")
        if manifest.get(lid) != stamp or not os.path.exists(ogg):
            style = next((styles[s] for s in wanted + mv.STYLES[emotion] if s in styles), first)
            query = json.loads(mv.call("/audio_query", body=None, text=text, speaker=style))
            query["pitchScale"] = pitch + (0.02 if emotion in ("happy", "battle") else -0.015 if emotion == "sad" else 0)
            query["speedScale"] = speed * (1.05 if emotion in ("battle", "angry") else 0.93 if emotion == "sad" else 1)
            query["intonationScale"] = inton * (1.15 if emotion in ("happy", "angry", "battle") else 0.85 if emotion == "sad" else 1)
            query["prePhonemeLength"] = 0.05
            query["postPhonemeLength"] = 0.15
            wav = os.path.join(OUT, lid + ".wav")
            with open(wav, "wb") as f:
                f.write(mv.call("/synthesis", body=query, speaker=style))
            # mono, even loudness, a lower Vorbis quality than the short voices: there are hundreds of these
            subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-ac", "1", "-ar", "24000",
                            "-af", "loudnorm=I=-18:TP=-2", "-c:a", "libvorbis", "-q:a", "0", ogg], check=True)
            os.remove(wav)
            manifest[lid] = stamp
            made += 1
            if made % 25 == 0:
                print("%d/%d made (%s)" % (n, len(jobs), lid), flush=True)
                json.dump(manifest, open(MANIFEST, "w", encoding="utf-8"), indent=0)
        credits.add("VOICEVOX:" + name)
        sounds["line." + lid] = {"category": "voice", "sounds": [{"name": "naruto_shinobi_nations_story:line/" + lid, "stream": True}]}
    for old in os.listdir(OUT):   # a line that left the story takes its file with it
        if old.endswith(".ogg") and old[:-4] not in jobs:
            os.remove(os.path.join(OUT, old))
            manifest.pop(old[:-4], None)
    json.dump(manifest, open(MANIFEST, "w", encoding="utf-8"), indent=0)
    with open(sounds_path, "w", encoding="utf-8") as f:
        json.dump(sounds, f, ensure_ascii=False, indent=2)
    with open(credits_path, "w", encoding="utf-8") as f:
        f.write("\n".join(sorted(credits)) + "\n")
    total = sum(os.path.getsize(os.path.join(OUT, x)) for x in os.listdir(OUT))
    print("lines %d, made now %d, %.1f MB" % (len(jobs), made, total / 1e6))


if __name__ == "__main__":
    main()
