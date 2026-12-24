"""The White Road (HIKAYE_BOLUM5_6_PLAN.md 5): fifteen village tasks, twelve decision cards, the summit, the Union.

The words are in story_union_text.py (TASKS, CARDS, SUMMIT: drafted with Codex, edited by hand); the task kinds and the
places are fixed here and run by StoryUnion and StoryQuest (Java). For each task id:
  ut_<id>_start  the rumour; the task's speaker waits at a spot in the village (vil_<village>_<n>)
  ut_<id>_meet   the task asked                     ut_<id>_done  the task done
  ut_<id>_ask    the choice: trust up or down, in this village and maybe another (utask_done adds +10 here)
  ut_<id>_o<k>   what follows the choice
Cards: uc_<id>. Summit: summit_begin -> summit_attack -> summit_raijin / summit_hold -> (fight) -> summit_end -> the
Union (union_form) -> white_hana (if she left saying she'd return) -> white_end (an ending, no spectator).
Every "whisper" line is shown as Akari (open hatred after chapter 5's reveal).
"""

import os
import re

from story_union_text import TASKS, CARDS, SUMMIT

KINDS = {
    "leaf_orphans": ("give", "minecraft:bread*16"), "leaf_registry": ("escort", "field_grave"),
    "leaf_mines": ("fight", "ROGUE_NINJA", "4"), "sand_well": ("wait", "600"),
    "sand_workshop": ("give", "minecraft:string*16,minecraft:oak_planks*16"), "sand_caravan": ("fight", "ROGUE_NINJA", "4"),
    "mist_prisoners": ("wait", "400"), "mist_amnesty": ("night",), "mist_harbor": ("give", "minecraft:water_bucket*3"),
    "cloud_jinchuriki": ("wait", "600"), "cloud_exchange": ("escort", "vil_cloud_3"), "cloud_tower": ("give", "minecraft:copper_ingot*16"),
    "stone_mine": ("give", "minecraft:oak_log*32"), "stone_water": ("night",), "stone_successor": ("wait", "400"),
}
CARD_ORDER = ["border", "orphans", "hospital", "prisoners", "bijuu", "trade", "army", "academy", "name", "capital", "banner", "council"]


def _textures():
    """Variant key -> its skin file's stem, read from the main mod's NarutoNpcVariant."""
    here = os.path.dirname(os.path.abspath(__file__))
    src = os.path.join(here, "..", "..", "src", "main", "java", "org", "narutoshinobinations", "mod", "NarutoNpcVariant.java")
    out = {}
    for m in re.finditer(r'^\s+([A-Z_]+)\("([a-z_]+)", "([a-z_0-9]+)\.png"', open(src, encoding="utf-8").read(), re.M):
        out[m.group(2)] = (m.group(1), m.group(3))
    return out


def add(scene, L, C, OBJECTIVES, EXTRA):
    assert set(TASKS) == set(KINDS), sorted(set(TASKS) ^ set(KINDS))
    assert set(CARDS) == set(CARD_ORDER), sorted(set(CARDS) ^ set(CARD_ORDER))
    tex = _textures()
    count = {}

    def who_of(w, speaker):
        return "akari_ghost" if w == "whisper" else speaker if w == "npc" else w

    def lines(rows, speaker=""):
        return [L(who_of(w, speaker), tr, en) for w, tr, en in rows]

    def trust(d):
        return [f"trust:{v}|{n}" for v, n in d.items() if n]

    for tid, t in TASKS.items():
        village = tid.split("_")[0]
        count[village] = count.get(village, 0) + 1
        spot = f"vil_{village}_{count[village]}"
        enum, stem = tex[t["npc"][0]]
        speaker = f"ut@{stem}@{tid}"
        EXTRA["who." + speaker] = (t["npc"][1], t["npc"][1])
        EXTRA[f"ut.{tid}.title"] = t["title"]
        p = f"ut_{tid}_"
        kind = KINDS[tid]
        if kind[0] == "give":
            act = [f"goal:collect|{kind[1]}|{p}done"]
        elif kind[0] == "escort":
            act = [f"follow:ut_{tid}", f"goal:escort|ut_{tid}|{kind[1]}|10|{p}done"]
        elif kind[0] == "fight":
            act = [f"wave:{p}foe|{kind[1]}|{kind[2]}|5", f"goal:clear|{p}foe|{p}done"]
        elif kind[0] == "wait":
            act = [f"goal:wait|{kind[1]}|{p}done|{spot}|16"]   # only at the place: not waited out at home
        else:
            act = [f"goal:night|{p}done|{spot}|16"]
        scene(p + "start", lines(t["start"], speaker), music="home",
              after=[f"npc:ut_{tid}|{enum}|{spot}|who.{speaker}|still|", f"goal:reach|{spot}|6|{p}meet", "objective:ut_find"])
        scene(p + "meet", lines(t["meet"], speaker), music="home", after=act + [f"objective:{p}task"])
        scene(p + "done", lines(t["done"], speaker), music="home", next=p + "ask")
        choices = []
        for k, o in enumerate(t["options"]):
            follow = p + f"o{k + 1}" if o.get("after") else ""
            if follow:
                scene(follow, lines(o["after"], speaker), music="home")
            choices.append(C(f"o{k + 1}", o["tr"], o["en"], next=follow, remember=True,
                             do=trust(o["trust"]) + [f"utask_done:{tid}", f"gone:ut_{tid}"]))
        scene(p + "ask", lines(t["ask"], speaker), music="home", choices=choices)
        OBJECTIVES[p + "task"] = t["task"]

    for cid in CARD_ORDER:
        c = CARDS[cid]
        EXTRA[f"uc.{cid}.title"] = c["title"]
        choices = []
        for k, o in enumerate(c["options"]):
            do = trust(o["trust"]) + [f"ucard:{cid}|o{k + 1}"]
            if o.get("name"):
                do.append("uname:" + o["name"])
            choices.append(C(f"o{k + 1}", o["tr"], o["en"], remember=True, do=do))
        scene(f"uc_{cid}", lines(c["lines"]), music="home", choices=choices)

    for v, (tr, en) in {"leaf": ("Yaprak", "the Leaf"), "sand": ("Kum", "the Sand"), "mist": ("Sis", "the Mist"),
                        "cloud": ("Bulut", "the Cloud"), "stone": ("Taş", "the Stone")}.items():
        scene(f"uh_{v}_start", [
            L("narrator", f"{tr} köyünde hâlâ sana kuşkuyla bakanlar var. Kapı kapı dolaşıp yardım ediyorsun: ekmek, odun, bir çift el.",
              f"In {en} some still look at you with doubt. You go door to door to help: bread, firewood, a pair of hands."),
            L("akari_ghost", "Kapı kapı dolaşıyorsun. Bizim kapımızı bir kere çalmadın, baba.", "Door to door. You never once knocked on ours, Dad."),
        ], music="home", after=[f"goal:collect|minecraft:bread*8|uh_{v}_done", "objective:union_help"])
        scene(f"uh_{v}_done", [
            L("narrator", "Ekmekler dağıtılıyor. Birkaç kapı daha sana açık.", "The bread is shared out. A few more doors are open to you."),
        ], music="home", after=[f"uhelp_done:{v}"])

    s = SUMMIT
    scene("summit_begin", lines(s["begin"]), music="hero", do=["flag:summit_started", "tp:summit", "kages_come"], after=["branch:flag:lanterns_lit|summit_lanterns|summit_attack"])
    scene("summit_attack", lines(s["attack"]), music="tension", after=["branch:noflag:raijin_killed|summit_raijin|summit_hold"])
    fight = [f"wave:summit_foe|{v}_JONIN|2|6" for v in ("LEAF", "SAND", "MIST", "CLOUD", "STONE")] \
        + ["goal:clear|summit_foe|summit_end", "objective:summit_fight"]   # hardliners of all five villages
    scene("summit_raijin", lines(s["raijin"][:1]), music="tension",
          after=["npc:raijin_ally|ROGUE_NINJA|here|who.raijin|still|", "ally:raijin_ally"] + fight)
    scene("summit_hold", [L("narrator", "Beş Kage aynı anda yanında saf tutuyor. İlk kez aynı tarafta.",
                            "The five Kage take their places beside you at once. On the same side for the first time.")],
          music="tension", after=fight)
    scene("summit_end", (lines(s["raijin"][1:]) if len(s["raijin"]) > 1 else []) + lines(s["end"]), music="hero",
          after=["union_form", "kages_home", "gone:raijin_ally", "branch:flag:hana_will_return|white_hana|white_end"])
    scene("white_hana", [
        L("narrator", "Kalabalığın arkasında tanıdık bir yüz. Hana.", "At the back of the crowd, a familiar face. Hana."),
        L("hana", "Kendini affettin mi bilmiyorum. Ama bunu yaptın. Bunu sen yaptın.", "I don't know if you've forgiven yourself. But you did this. You did."),
        L("hana", "Bu sefer kalıyorum.", "This time I'm staying."),
    ], music="home", do=["npc:hana|SHINOBI_WORKER|here|who.hana|follow|", "flag:hana_back"], next="white_end")
    scene("white_end", lines(s["ending"]), mode="ending", music="", do=["mood:", "bgm:none"], after=["ending:white"])

    OBJECTIVES.update({
        "ut_find": ("Köydeki kişiyi bul (%s blok, %s).", "Find the one waiting in the village (%s blocks, %s)."),
        "summit_ready": ("Beş köy de sana güveniyor. Hikaye panelinden (U) zirveyi topla.", "All five villages trust you. Call the summit from the story panel (U)."),
        "summit_fight": ("Zirveyi koru.", "Defend the summit."),
        "union_help": ("8 ekmek topla ve dağıt.", "Gather 8 loaves of bread to share out."),
        "union_formed": ("Birlik kuruldu. Hikaye panelinde (U) Meclis sayfası.", "The Union stands. The Council page in the story panel (U)."),
        "end_white": ("Hikaye bitti. Birlik yaşıyor.", "The story is over. The Union lives on."),
    })
    EXTRA.update({
        "union.trust_up": ("%s sana biraz daha güveniyor (%s).", "%s trusts you a little more (%s)."),
        "union.trust_down": ("%s sana daha az güveniyor (%s).", "%s trusts you less (%s)."),
        "panel.union.cards": ("Kararlar", "Decisions"),
        "panel.union.tasks": ("Görevler", "Tasks"),
        "panel.union.summit": ("Zirveyi topla", "Call the summit"),
        "panel.union.trust_title": ("Güven (zirve için her köy %s):", "Trust (the summit needs %s in every village):"),
        "panel.union.hint": ("Bir göreve tıkla. Her görev köyüne +10 güven getirir; seçimlerin başka köyleri de etkiler. Her görev yeni bir karar kartı açar.",
                             "Click a task. Each one brings its village +10 trust; your choices touch other villages too. Every task opens a new decision card."),
        "panel.union.ready": ("Beş köy de hazır. Zirveyi topla.", "All five villages are ready. Call the summit."),
        "panel.union.cards_title": ("Diplomatik kararlar:", "Diplomatic decisions:"),
        "panel.union.cards_hint": ("Açık bir karta tıkla. Zirve için on iki kartın tamamı karara bağlanmış olmalı.", "Click an open card. All twelve must be decided before the summit."),
        "panel.union.formed": ("%s: Kage sensin.", "%s: you are its Kage."),
        "panel.union.council": ("Beş köyün Kage'leri meclisini oluşturuyor. Köyler arasında tek adımda geç:", "The five villages' Kage are your council. Cross between the villages in one step:"),
        "panel.union.travel_hint": ("Birliğin geçidi: bu köyün merkezine git.", "The Union's gate: go to this village's centre."),
        "union.needs": ("Önce: %s", "First: %s"),
        "panel.union.help": ("yardım et", "help"),
        "panel.voice.end_white": ("Bir daha olmayacak. Olmamalı.", "Never again. It mustn't."),
    })
