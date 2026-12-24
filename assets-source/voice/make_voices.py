"""Every voiced character's Japanese lines, made with a locally running VOICEVOX engine (user, 3 Dec 2026: "the words
don't matter, the feeling does; at least 20 different lines per character so it never grates").

Run (with VOICEVOX open, engine on 127.0.0.1:50021):  python assets-source/voice/make_voices.py [speaker ...]   (names: only those)
Writes story-addon/src/main/resources/assets/naruto_shinobi_nations_story/sounds/voice/<speaker>/<emotion>_<n>.ogg,
the matching "voice.<speaker>.<emotion>" entries of that add-on's sounds.json (StoryVoice plays them), and
assets-source/voice/credits.txt (the VOICEVOX characters used: their terms ask for "VOICEVOX:<name>" in the credits).

Each character gets a VOICEVOX voice of their own (picked by name, so engine ids may change), its emotion styles where the
voice has them, and its own pitch, speed and intonation. Seven emotions, 4-5 lines each: 29 lines a character.
"""
import json
import os
import random
import subprocess
import sys
import urllib.parse
import urllib.request

ENGINE = "http://127.0.0.1:50021"
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS = os.path.join(ROOT, "story-addon", "src", "main", "resources", "assets", "naruto_shinobi_nations_story")
OUT = os.path.join(ASSETS, "sounds", "voice")

LINES = {
    "normal": ["ねえ、聞いてる？", "うん、わかった。", "そうなんだ…", "こんにちは。", "どうしたの？"],
    "happy": ["やったぁ！", "ありがとう！すごく嬉しい！", "ふふっ、最高だね！", "わぁ、素敵！"],
    "shy": ["え、えっと…", "そ、そんなこと言わないでよ…", "もう…恥ずかしい…", "…ばか。"],
    "angry": ["ふざけないで！", "許さないから！", "いい加減にして！", "もう知らない！"],
    "sad": ["どうして…", "ごめんね…", "そんな…嘘でしょ…", "…ひとりにしないで。"],
    "battle": ["行くよ！", "覚悟しなさい！", "はああっ！", "負けない！"],
    "hurt": ["きゃっ！", "うっ…！", "痛っ…！", "くっ…まだよ…！"],
}
MALE = {
    "normal": ["おい、聞いてるか？", "ああ、わかった。", "そうか…", "よう。", "どうした？"],
    "happy": ["よっしゃあ！", "ありがとな！", "はは、最高だ！", "いいじゃねえか！"],
    "shy": ["べ、別に…", "な、何言ってんだよ…", "…照れるだろ。", "う、うるせえ…"],
    "angry": ["ふざけるな！", "許さんぞ！", "いい加減にしろ！", "黙れ！"],
    "sad": ["なぜだ…", "すまない…", "そんな…嘘だろ…", "…俺のせいだ。"],
    "battle": ["行くぞ！", "覚悟しろ！", "うおおっ！", "負けるか！"],
    "hurt": ["ぐっ！", "うっ…！", "がはっ…！", "くそっ…まだだ…！"],
}
# styles to try per emotion, best first; any voice falls back to its first style
STYLES = {
    "normal": ["ノーマル", "ふつう", "おちつき", "人間ver."],
    "happy": ["あまあま", "たのしい", "喜び", "わーい", "うきうき", "明るい", "甘々", "楽々", "元気"],
    "shy": ["人見知り", "おどおど", "よわよわ", "ささやき", "ヒソヒソ", "内緒話", "あまあま", "びくびく"],
    "angry": ["ツンツン", "怒り", "人間（怒り）ver.", "ツンギレ", "おこ", "不機嫌", "呆れ", "つよつよ"],
    "sad": ["かなしい", "悲しみ", "かなしみ", "哀しみ", "なみだめ", "泣き", "絶望と敗北", "しっとり", "ヘロヘロ"],
    "battle": ["熱血", "つよつよ", "ツンツン", "怒り", "ツンギレ", "おこ", "元気"],
    "hurt": ["びえーん", "泣き", "なみだめ", "恐怖", "こわがり", "ヘロヘロ", "へろへろ", "悲しみ", "かなしい"],
}
# speaker: (VOICEVOX names to try in order, male, pitch, speed, intonation)
CAST = {
    # the eleven heroines (user, 3 Dec 2026: "each her own voice, near her anime one"): a VOICEVOX voice of her own each,
    # none shared, picked for the nearest timbre and manner (no imitation of the real actresses: these are VOICEVOX's own voices)
    "sakura": (["四国めたん"], False, 0.02, 1.08, 1.25),   # bright, quick, a sharp temper (ツンツン when angry)
    "hinata": (["猫使ビィ"], False, 0.04, 0.93, 0.95),     # soft, hesitant, shy (人見知り)
    "ino": (["春日部つむぎ"], False, 0.02, 1.1, 1.3),      # sure of herself, chatty, a show-off's lilt
    "konan": (["夜語トバリ"], False, -0.04, 0.9, 0.8),     # low, calm, spare
    "temari": (["波音リツ"], False, -0.03, 1.03, 1.1),     # husky, blunt, the big sister
    "mei": (["九州そら"], False, -0.01, 0.95, 1.15),       # grown-up, honeyed, dangerous (セクシー at rest)
    "tsunade": (["No.7"], False, -0.04, 1.0, 1.15),        # mature, commanding
    "tenten": (["WhiteCUL"], False, 0.03, 1.12, 1.3),      # cheerful tomboy
    "shizune": (["雨晴はう"], False, 0.0, 1.02, 1.05),     # gentle nurse, easily flustered
    "karin": (["中部つるぎ", "後鬼"], False, 0.01, 1.08, 1.3),   # loud, brash, tsundere
    "samui": (["ぞん子"], False, -0.03, 0.95, 0.75),       # cool and flat (低血圧 at rest)
    "hana": (["猫使アル", "春歌ナナ"], False, 0.05, 1.04, 1.2),
    "emi": (["満別花丸", "中国うさぎ"], False, 0.06, 1.06, 1.2),
    "akari_ghost": (["ユーレイちゃん", "櫻歌ミコ"], False, 0.1, 0.98, 1.0),
    "whisper": (["ユーレイちゃん"], False, -0.06, 0.9, 0.8),   # the Whisper is Akari: her own voice, always whispered
    "toru": (["玄野武宏"], True, 0.0, 1.05, 1.2),
    "raijin": (["白上虎太郎", "玄野武宏"], True, -0.02, 1.1, 1.3),
    "kage_leaf": (["No.7"], False, -0.04, 1.0, 1.15),   # the Hokage is Tsunade (client/StoryScreen portrait tsunade.png): her voice
    "kage_sand": (["剣崎雌雄", "玄野武宏"], True, -0.03, 0.95, 1.0),
    "kage_mist": (["九州そら"], False, -0.01, 0.95, 1.15),   # the Mizukage is Mei (portrait mei.png): her voice
    "kage_cloud": (["麒ヶ島宗麟", "青山龍星"], True, -0.05, 0.94, 1.1),
    "kage_stone": (["ちび式じい", "青山龍星"], True, -0.02, 0.95, 1.0),   # the Tsuchikage: a small old man
}
WHISPERED = {"whisper": "ささやき", "akari_ghost": None}   # the Whisper always whispers
CALM = {"mei": "セクシー", "kage_mist": "セクシー", "samui": "低血圧", "hinata": "おちつき"}   # the style a voice speaks in when nothing stirs her


def call(path, body=None, **query):
    url = ENGINE + path + ("?" + urllib.parse.urlencode(query) if query else "")
    req = urllib.request.Request(url, data=None if body is None else json.dumps(body).encode("utf-8"), method="POST" if body is not None or query else "GET",
                                 headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=120) as r:
        data = r.read()
    return data


def styles_of(speakers, names):
    for name in names:
        for sp in speakers:
            if sp["name"] == name:
                return sp["name"], {st["name"]: st["id"] for st in sp["styles"]}, sp["styles"][0]["id"]
    return None, None, None


def main():
    sys.stdout.reconfigure(encoding="utf-8")   # the voices' Japanese names on a Turkish Windows console
    try:
        speakers = json.loads(call("/speakers"))
    except Exception as e:  # noqa: BLE001
        sys.exit("VOICEVOX engine not reachable on %s (%s): open VOICEVOX first" % (ENGINE, e))
    sounds_path = os.path.join(ASSETS, "sounds.json")
    with open(sounds_path, encoding="utf-8") as f:
        sounds = json.load(f)
    only = set(sys.argv[1:])   # e.g. "kage_leaf kage_mist": remake just these
    sounds = {k: v for k, v in sounds.items() if not k.startswith("voice.") or (only and k.split(".")[1] not in only)}
    credits_path = os.path.join(os.path.dirname(__file__), "credits.txt")
    credits = {c[len("VOICEVOX:"):] for c in open(credits_path, encoding="utf-8").read().splitlines() if c} if only and os.path.exists(credits_path) else set()
    rnd = random.Random(7)
    for speaker, (names, male, pitch, speed, inton) in CAST.items():
        if only and speaker not in only:
            continue
        name, styles, first = styles_of(speakers, names)
        if name is None:
            print("skip", speaker, "- none of", names, "in this engine")
            continue
        credits.add(name)
        os.makedirs(os.path.join(OUT, speaker), exist_ok=True)
        lines = MALE if male else LINES
        total = 0
        for emotion, texts in lines.items():
            wanted = [WHISPERED[speaker]] if WHISPERED.get(speaker) else [CALM[speaker]] if emotion == "normal" and speaker in CALM else []
            style = next((styles[s] for s in wanted + STYLES[emotion] if s in styles), first)
            entries = []
            for n, text in enumerate(texts, 1):
                query = json.loads(call("/audio_query", body=None, text=text, speaker=style))
                query["pitchScale"] = pitch + rnd.uniform(-0.015, 0.015) + (0.03 if emotion in ("happy", "battle") else -0.02 if emotion == "sad" else 0)
                query["speedScale"] = speed * rnd.uniform(0.96, 1.04) * (1.08 if emotion in ("battle", "hurt", "angry") else 0.9 if emotion == "sad" else 1)
                query["intonationScale"] = inton * (1.25 if emotion in ("happy", "angry", "battle") else 0.8 if emotion == "sad" else 1)
                query["volumeScale"] = 1.0
                query["prePhonemeLength"] = 0.05
                query["postPhonemeLength"] = 0.12
                wav = call("/synthesis", body=query, speaker=style)
                base = os.path.join(OUT, speaker, "%s_%d" % (emotion, n))
                with open(base + ".wav", "wb") as f:
                    f.write(wav)
                # mono, loudness evened out (one voice must not be twice as loud as the next), Ogg Vorbis for Minecraft
                subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", base + ".wav", "-ac", "1", "-ar", "44100",
                                "-af", "loudnorm=I=-18:TP=-2", "-c:a", "libvorbis", "-q:a", "5", base + ".ogg"], check=True)
                os.remove(base + ".wav")
                entries.append({"name": "naruto_shinobi_nations_story:voice/%s/%s_%d" % (speaker, emotion, n), "attenuation_distance": 24})
                total += 1
            sounds["voice.%s.%s" % (speaker, emotion)] = {"category": "voice", "sounds": entries}
        assert total >= 20, speaker
        print("%-12s %-10s %d lines" % (speaker, name, total))
    with open(sounds_path, "w", encoding="utf-8") as f:
        json.dump(sounds, f, ensure_ascii=False, indent=2)
    with open(credits_path, "w", encoding="utf-8") as f:
        f.write("\n".join("VOICEVOX:" + c for c in sorted(credits)) + "\n")
    print("credits:", ", ".join(sorted(credits)))


if __name__ == "__main__":
    main()
