"""The Red Road's recruits (HIKAYE_BOLUM5_6_PLAN.md 4, chapter 5A): one road per shinobi of no village.

The words are in story_recruits_text.py (R: drafted with Codex, edited by hand); the tasks are fixed here and run by
StoryRecruits (Java). For each id the scenes are:
  rec_<id>_start  the rumour; the seal leads to where they were last seen ("rec" place)
  rec_<id>_meet   the real character stands before the player (goal meet: StoryRecruits.arrive); asks the task
  rec_<id>_done   the task is done
  rec_<id>_ask    the question: two answers win them over, one does not (shuffled per player in StoryManager.send)
  rec_<id>_yes / rec_<id>_no
After the reveal in chapter 5 the Whisper is Akari and speaks as herself ("akari_ghost"): every "whisper" line of a
recruit's road is shown under her name.
"""

from story_recruits_text import R
from story_recruits_text2 import R2   # 26 Nov: the rest of the Akatsuki, the Seven Swordsmen, their companions (Codex gpt-6.2-sol)
from story_recruits_org import R_ORG   # 26 Nov: the organisations asked as a whole (Codex gpt-6.2-sol)

R = {**R, **R2, **R_ORG}

# kind, args: wait|ticks, duel, fight|VARIANT|count, give|items, escort|place, night
TASKS = {
    "itachi": ("wait", "1200"), "kisame": ("duel",), "deidara": ("fight", "STONE_GENIN", "4"),
    "sasori": ("give", "minecraft:diamond*2,minecraft:string*12"), "hidan": ("fight", "ROGUE_NINJA", "3"),
    "kakuzu": ("give", "minecraft:gold_ingot*24"), "pain": ("escort", "field"), "konan": ("escort", "field_grave"),
    "obito": ("night",), "zetsu": ("give", "minecraft:writable_book*1"), "orochimaru": ("give", "minecraft:glass_bottle*14"),
    "kabuto": ("fight", "ROGUE_NINJA", "3"), "madara": ("duel",), "zabuza": ("fight", "MIST_GENIN", "4"),
    "haku": ("give", "minecraft:bread*8"), "suigetsu": ("give", "minecraft:diamond_sword*1"), "karin": ("wait", "600"),
    "jugo": ("duel",),
    "yahiko": ("escort", "field_grave"), "mangetsu": ("duel",), "fuguki": ("give", "minecraft:cod*16"),
    "raiga": ("fight", "ROGUE_NINJA", "4"), "ranmaru": ("give", "minecraft:golden_apple*2"), "ameyuri": ("duel",),
    "kushimaru": ("night",), "jinin": ("fight", "STONE_GENIN", "4"), "jinpachi": ("give", "minecraft:bone*24"),
    "chojuro": ("wait", "600"), "kinkaku": ("duel",), "ginkaku": ("fight", "CLOUD_GENIN", "4"), "dosu": ("night",),
    "zaku": ("fight", "ROGUE_NINJA", "3"), "kin": ("give", "minecraft:bell*1"), "yoroi": ("wait", "600"),
    "misumi": ("give", "minecraft:string*16"), "kimimaro": ("duel",), "guren": ("escort", "field"),
    "gozu": ("fight", "ROGUE_NINJA", "3"), "rinji": ("give", "minecraft:iron_ingot*12"), "yukimaru": ("give", "minecraft:sweet_berries*16"),
    "org_akatsuki": ("give", "minecraft:gold_ingot*32"), "org_swordsmen": ("duel",),
    "org_sound": ("give", "minecraft:glass_bottle*16,minecraft:spider_eye*8"),
}
NAMES = {
    "itachi": "Itachi Uchiha", "kisame": "Kisame Hoshigaki", "deidara": "Deidara", "sasori": "Sasori", "hidan": "Hidan",
    "kakuzu": "Kakuzu", "pain": "Pain", "konan": "Konan", "obito": "Obito", "zetsu": "Zetsu", "orochimaru": "Orochimaru",
    "kabuto": "Kabuto Yakushi", "madara": "Madara Uchiha", "zabuza": "Zabuza Momochi", "haku": "Haku",
    "suigetsu": "Suigetsu Hozuki", "karin": "Karin", "jugo": "Jūgo",
    "yahiko": "Yahiko", "mangetsu": "Mangetsu Hōzuki", "fuguki": "Fuguki Suikazan", "raiga": "Raiga Kurosuki",
    "ranmaru": "Ranmaru", "ameyuri": "Ameyuri Ringo", "kushimaru": "Kushimaru Kuriarare", "jinin": "Jinin Akebino",
    "jinpachi": "Jinpachi Munashi", "chojuro": "Chōjūrō", "kinkaku": "Kinkaku", "ginkaku": "Ginkaku",
    "dosu": "Dosu Kinuta", "zaku": "Zaku Abumi", "kin": "Kin Tsuchi", "yoroi": "Yoroi Akadō", "misumi": "Misumi Tsurugi",
    "kimimaro": "Kimimaro", "guren": "Guren", "gozu": "Gōzu", "rinji": "Rinji", "yukimaru": "Yukimaru",
    "org_akatsuki": "Pain", "org_swordsmen": "Zabuza Momochi", "org_sound": "Orochimaru",
}


def add(scene, L, C, OBJECTIVES, EXTRA):
    assert set(R) == set(TASKS), sorted(set(R) ^ set(TASKS))

    def lines(rows):
        out = []
        for who, tr, en in rows:
            out.append(L("akari_ghost" if who == "whisper" else who, tr, en))
        return out

    for rid, t in R.items():
        task = TASKS[rid]
        p = f"rec_{rid}_"
        kind = task[0]
        if kind == "wait":
            act = [f"goal:wait|{task[1]}|{p}done|rec|24"]   # beside them, not anywhere
        elif kind == "duel":
            act = [f"rec_duel:{rid}|{p}done"]
        elif kind == "fight":
            act = [f"wave:{p}foe|{task[1]}|{task[2]}|5", f"goal:clear|{p}foe|{p}done"]
        elif kind == "give":
            act = [f"goal:collect|{task[1]}|{p}done"]
        elif kind == "escort":
            act = [f"rec_follow:{rid}", f"goal:escort|rec_{rid}|{task[1]}|10|{p}done"]
        else:
            act = [f"goal:night|{p}done|rec|24"]
        scene(p + "start", lines(t["start"]), music="war", after=[f"goal:meet|{rid}", "objective:rec_find"])
        scene(p + "meet", lines(t["meet"]), music="tension", after=act + [f"objective:{p}task"])
        scene(p + "done", lines(t["done"]), music="tension", next=p + "ask")
        right = [C(f"r{i + 1}", tr, en, next=p + "yes", do=[f"rec_join:{rid}"], remember=True) for i, (tr, en) in enumerate(t["right"])]
        wrong = C("w", t["wrong"][0], t["wrong"][1], next=p + "no", do=[f"rec_refuse:{rid}"], remember=True)
        scene(p + "ask", lines(t["ask"]), music="tension", choices=right + [wrong])
        scene(p + "yes", lines(t["yes"]), music="war", after=["rec_after"])
        scene(p + "no", lines(t["no"]), music="grief", after=["rec_after"])
        OBJECTIVES[p + "task"] = t["task"]
        EXTRA["who.rec_" + rid] = (NAMES[rid], NAMES[rid])

    OBJECTIVES["rec_find"] = ("Söylentinin izini sür (%s blok, %s).", "Follow the rumour (%s blocks, %s).")
    EXTRA.update({
        "rec.org_named": ("Teşkilatının adı artık: %s", "Your organisation's name is now: %s"),
        "rec.busy": ("Önce izini sürdüğün kişiyle işini bitir.", "Finish with the one you are already after."),
        "rec.madara_locked": ("Madara, teşkilatında en az %s kişi olmadan seninle konuşmaz.", "Madara won't speak to you until at least %s stand with you."),
        "rec.died": ("%s öldü. Bu yol burada kapandı.", "%s is dead. This road is closed."),
        "rec.moved": ("Burada değil. İzler başka yere gidiyor.", "Not here. The trail leads elsewhere."),
        "rec.abandoned": ("Bu izi şimdilik bıraktın. İstediğinde yeniden başlayabilirsin.", "You let this trail go for now. You can take it up again whenever you like."),
        "panel.org.unnamed": ("Teşkilatının henüz bir adı yok.", "Your organisation has no name yet."),
        "panel.org.name_hint": ("Teşkilatın adı", "Organisation's name"),
        "panel.org.found": ("Kur", "Found"),
        "panel.org.count": ("Katılan: %s   Reddeden: %s", "Joined: %s   Refused: %s"),
        "panel.org.state.none": ("bilinmiyor", "unknown"),
        "panel.org.state.found": ("aranıyor", "sought"),
        "panel.org.state.active": ("izinde", "on the trail"),
        "panel.org.state.joined": ("katıldı", "joined"),
        "panel.org.state.refused": ("reddetti", "refused"),
        "panel.org.state.dead": ("öldü", "dead"),
        "panel.org.state.locked": ("6 kişi gerek", "needs 6"),
        "panel.org.hint": ("Bir isme tıkla: izini sür. Reddeden biri ryo ile yine de çekilebilir.", "Click a name to go after them. One who refused can still be bought with ryo."),
        "panel.org.group.akatsuki": ("Akatsuki", "Akatsuki"),
        "panel.org.group.swordsmen": ("Kılıç Ustaları", "Swordsmen"),
        "panel.org.group.sound": ("Ses", "Sound"),
        "panel.org.group.others": ("Diğer", "Others"),
        "panel.org.buy": ("%s ryo ile çek", "buy: %s ryo"),
        "panel.org.buy_confirm": ("emin misin? %s ryo", "sure? %s ryo"),
        "panel.org.buy_org": ("Tümünü çek (%s): %s ryo", "Buy them all (%s): %s ryo"),
        "panel.org.buy_org_confirm": ("Onayla: %s için %s ryo öde", "Confirm: pay %2$s ryo for %1$s"),
        "rec.no_ryo": ("Yeterli ryo yok: %s gerek, sende %s var.", "Not enough ryo: %s needed, you have %s."),
        "rec.bought": ("%s, %s ryo karşılığında teşkilatına katıldı. Mağarada bekliyor.", "%s joined your organisation for %s ryo. Waiting at the cave."),
        "rec.org_first": ("Önce teşkilatın kendisiyle konuş. Teşkilat reddederse üyeleri tek tek ikna edebilirsin.", "Speak to the organisation as a whole first. If it refuses, you can win its members over one by one."),
        "rec.org_joined": ("%s bütünüyle teşkilatına katıldı. Üyeleri mağarada.", "%s joined your organisation as a whole. Its members are at the cave."),
        "rec.org_refused": ("%s teşkilat olarak reddetti. Üyeleri artık tek tek ikna edebilirsin; hepsini 512 ryo'ya da çekebilirsin.", "%s refused as an organisation. You can now win its members over one by one, or buy them all for 512 ryo."),
        "panel.org.whole": ("%s (teşkilatı ikna et)", "%s (win them all)"),
        "panel.org.state.orglocked": ("önce teşkilat", "the organisation first"),
        "rec.bought_org": ("%s satın alındı: %s kişi teşkilatına katıldı (%s ryo).", "%s bought: %s joined your organisation (%s ryo)."),
    })
