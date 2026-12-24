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
import collections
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

FEMALE = {"akari", "ameyuri", "guren", "karui", "kin", "kurotsuchi", "mio", "nanami", "sayo", "wit_sand"}   # beyond the cast in make_voices.CAST
# The main road's people, each a voice no one else in the story has (user, 9 Dec 2026: "every character his own voice")
EXCLUSIVE = {"kenji": ("離途", "シリアス"), "shiro": ("黒沢冴白", "ノーマル"), "pupil": ("ずんだもん", "ノーマル"),
             "wit_leaf": ("雀松朱司", "ノーマル"), "wit_mist": ("青山龍星", "しっとり"), "wit_cloud": ("栗田まろん", "ノーマル"),
             "wit_stone": ("†聖騎士 紅桜†", "ノーマル"), "wit_sand": ("冥鳴ひまり", "ノーマル")}
MALE_VOICES = ["白上虎太郎", "玄野武宏", "青山龍星", "剣崎雌雄", "麒ヶ島宗麟", "離途", "黒沢冴白", "雀松朱司", "栗田まろん", "†聖騎士 紅桜†", "ちび式じい"]
FEMALE_VOICES = ["東北イタコ", "東北きりたん", "あいえるたん", "ナースロボ＿タイプＴ", "あんこもん", "暁記ミタマ", "春歌ナナ", "小夜/SAYO", "もち子さん",
                 "櫻歌ミコ", "琴詠ニア", "東北ずん子", "中国うさぎ", "後鬼"]
NOT_A_BASE = {"ささやき", "ヒソヒソ", "囁き", "内緒話", "びえーん", "泣き", "なみだめ", "ヘロヘロ", "へろへろ", "ぬいぐるみver.", "鬼ver.", "ロリ", "ツクモちゃん"}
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
    """(engine name, styles, first style, pitch, speed, intonation, whispered style, calm style) for a cast member, else None."""
    cast_id = SAME_AS.get(who, who)
    if cast_id in mv.CAST:
        names, _, pitch, speed, inton = mv.CAST[cast_id]
        name, styles, first = mv.styles_of(speakers, names)
        whisper = mv.WHISPERED.get(cast_id) if who == cast_id else None
        calm = mv.CALM.get(cast_id)
        if name:
            return name, styles, first, pitch, speed, inton, whisper, calm
    return None


def fixed(speakers, name, style, pitch=0.0, speed=1.0, inton=1.0):
    """One voice in one style only: emotions change pace and pitch, never the style, so two people never meet in one style."""
    _, styles, _ = mv.styles_of(speakers, [name])
    return (name, {style: styles[style]}, styles[style], pitch, speed, inton, None, None) if styles and style in styles else None


def cast_plan(counts, speakers):
    """Every speaker of the story -> a voice. The cast and EXCLUSIVE keep theirs; the rest get (voice, style) pairs no one
    else has, the least-used voices first; only when the pairs run out does a pair come back, a pitch apart."""
    plan, used, taken = {}, set(), set()   # taken: (voice, style) pairs that belong to one person only
    for who in counts:
        v = voice_for(who, speakers)
        if v:
            plan[who] = v
            used.add(v[0])
            taken.add((v[0], next(k for k, i in v[1].items() if i == v[2])))
    for who, (name, style) in EXCLUSIVE.items():
        v = fixed(speakers, name, style)
        if who in counts and v:
            plan[who] = v
            used.add(name)
            taken.add((name, style))
    for female, voices in ((False, MALE_VOICES), (True, FEMALE_VOICES)):
        pairs = []
        for name in sorted(voices, key=lambda n: n in used):   # voices nobody on the main road has come first
            _, styles, _ = mv.styles_of(speakers, [name])
            pairs += [(name, s) for s in (styles or {}) if s not in NOT_A_BASE and (name, s) not in taken]
        rest = sorted((w for w in counts if w not in plan and (w in FEMALE) == female), key=lambda w: (-counts[w], w))
        for i, who in enumerate(rest):
            name, style = pairs[i % len(pairs)]
            lap = i // len(pairs)
            plan[who] = fixed(speakers, name, style, (0.0, 0.05, -0.05, 0.09, -0.09)[lap % 5], 1.0 + 0.04 * (lap % 3))
    return plan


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
    voices, made = cast_plan(collections.Counter(who for who, _, _ in jobs.values()), speakers), 0
    if "--plan" in sys.argv:   # show who speaks with which voice, make nothing
        for who, v in sorted(voices.items(), key=lambda x: (x[1][0], x[0])):
            print("%-40s %s %s %+.2f" % (who, v[0], next(k for k, i in v[1].items() if i == v[2]), v[3]))
        return
    for n, (lid, (who, text, emotion)) in enumerate(sorted(jobs.items()), 1):
        v = voices.get(who)
        if v is None:
            print("no voice for", who)
            continue
        name, styles, first, pitch, speed, inton, whispered, calm = v
        wanted = [whispered] if whispered else [calm] if calm and emotion == "normal" else []
        stamp = hashlib.md5(("%s|%s|%s|%s|%s" % (ENCODE, name, text, emotion, pitch) + ("|%s" % wanted if wanted else "")
                             + ("" if SAME_AS.get(who, who) in mv.CAST else "|s%d|%.2f" % (first, speed))).encode("utf-8")).hexdigest()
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
