"""Romance scenes (StoryRomance.java): eleven women, the same set of scenes each, their own words in romance/<id>.py.

Scenes per heroine X (who "rec_X" shows her name and face):
  rom_X_meet (+ _meet_r_warm/_play/_cold), the talk hubs rom_X_talk0 (met), _talk1 (girlfriend), _talk2 (wife), _cold,
  rom_X_chat_a/b/c, rom_X_flirt_a/b, rom_X_confess, rom_X_propose -> rom_X_wedding, rom_X_q1/2/3_ask and _done,
  rom_X_dark_stay, rom_X_dark_reject -> rom_X_dark_kill or rom_X_dark_leave.
Chat lines (gifts, follow, hurt) go to EXTRA as story.rom.X.<key>.
"""
import os

IDS = ["sakura", "hinata", "ino", "konan", "temari", "mei", "tsunade", "tenten", "shizune", "karin", "samui"]
NAMES = {"sakura": "Sakura Haruno", "hinata": "Hinata Hyuga", "ino": "Ino Yamanaka", "konan": "Konan", "temari": "Temari",
         "mei": "Mei Terumi", "tsunade": "Tsunade", "tenten": "Tenten", "shizune": "Shizune", "karin": "Karin", "samui": "Samui"}

HUB = {   # choice id: (tr, en)
    "chat": ("Biraz sohbet edelim.", "Let's talk a while."),
    "flirt": ("Ona iltifat et.", "Pay her a compliment."),
    "quest": ("Yardım edebileceğim bir şey var mı?", "Is there anything I can help with?"),
    "follow": ("Benimle yola çıkar mısın?", "Will you travel with me?"),
    "stay": ("Burada beklesen iyi olur.", "Better wait here for now."),
    "confess": ("Kalbindekini söyle.", "Tell her how you feel."),
    "propose": ("Ona evlenme teklif et.", "Ask her to marry you."),
    "bye": ("Sonra görüşürüz.", "See you later."),
    # faithfulness (user, 3 Dec 2026; story-addon/ROMANCE_PLAN.md): the choice says plainly what it is
    "flirt_cheat": ("Ona iltifat et (ama bir sevgilin var).", "Flirt with her (but you are seeing someone)."),
    "breakup": ("Ayrılalım.", "Let's break up."),
    "open": ("Başkalarıyla da görüşebilir miyiz?", "Could we see other people too?"),
    # after the cave (chapter 5, the voice refused; user, 3 Dec 2026): stay, part, or, alone and far from every eye, kill her
    "after_stay": ("Seninle kalmak istiyorum.", "I want to stay with you."),
    "after_part": ("Ayrılmalıyız.", "We should part."),
    "after_kill": ("(Etrafta kimse yok) Onu öldür.", "(No one is around) Kill her."),
    "after_later": ("Sonra konuşalım.", "Let's talk later."),
}

EXTRA_LINES = ["gossip", "greet_cold", "gift_love", "gift_like", "gift_neutral", "gift_dislike", "gift_bouquet", "gift_wait", "follow", "stay", "hurt"]


def load(hid):
    g = {}
    exec(open(os.path.join(os.path.dirname(__file__), "romance", hid + ".py"), encoding="utf-8").read(), g)
    return g


def load_more():
    g = {}
    exec(open(os.path.join(os.path.dirname(__file__), "romance", "more.py"), encoding="utf-8").read(), g)
    return g["ADD"]


def text(hid):
    g = load(hid)
    return {**g["TEXT"], **g.get("NEW", {})}   # NEW: the faithfulness lines (jealous, forgive, rival...)


def add(scene, L, C, OBJECTIVES, EXTRA):
    for hid in IDS:
        T = text(hid)
        who = "rec_" + hid
        p = f"rom_{hid}_"

        def her(rows):
            return [L(who, tr, en) for tr, en in (rows if isinstance(rows, list) else [rows])]

        def cond(*parts):
            return "&".join("rom:" + (x if x == "nospouse" else hid + ":" + x) for x in parts)

        scene(p + "meet", her(T["meet"]), choices=[
            C(k, *T["meet_c_" + k], next=p + "meet_r_" + k, do=[f"rom:meet|{hid}|{k}"]) for k in ("warm", "play", "cold")])
        for k in ("warm", "play", "cold"):
            scene(p + "meet_r_" + k, her(T["meet_r_" + k]))

        def hub(greeting, married=False, partner=False):
            cs = [C("chat", *HUB["chat"], do=[f"rom:chat|{hid}"]),
                  C("flirt", *HUB["flirt"], do=[f"rom:flirt|{hid}"], cond=cond("love>=15", "free")),
                  C("flirt_cheat", *HUB["flirt_cheat"], do=[f"rom:flirt|{hid}"], cond=cond("love>=15", "taken"))]
            if not married:
                cs.append(C("quest", *HUB["quest"], do=[f"rom:quest|{hid}"], cond=cond("quest")))
            cs += [C("follow", *HUB["follow"], do=[f"rom:follow|{hid}"], cond=cond("love>=40", "nofollow")),
                   C("stay", *HUB["stay"], do=[f"rom:stay|{hid}"], cond=cond("follow"))]
            if not married:
                cs += [C("confess", *HUB["confess"], next=p + "confess", do=[f"rom:stage|{hid}|3"], cond=cond("love>=30", "stage<3", "free")),
                       C("propose", *HUB["propose"], next=p + "propose", do=[f"rom:stage|{hid}|5"], cond=cond("love>=90", "stage=3", "calm", "nospouse"))]
            if partner:
                cs += [C("open", *HUB["open"], next=p + "open_refuse"),
                       C("breakup", *HUB["breakup"], next=p + "breakup", do=[f"rom:breakup|{hid}"])]
            cs.append(C("bye", *HUB["bye"]))
            return cs

        scene(p + "talk0", her(T["greet_met"]), choices=hub(T["greet_met"]))
        scene(p + "talk1", her(T["greet_dating"]), choices=hub(T["greet_dating"], partner=True))
        scene(p + "talk2", her(T["greet_married"]), choices=hub(T["greet_married"], married=True, partner=True))
        # she found out / he apologised / he kept his word / it ends / the other one learns / no open relationship
        scene(p + "jealous", her(T["jealous"]), choices=[
            C("sorry", *T["jealous_c_sorry"], do=[f"rom:sorry|{hid}"]),
            C("end", *T["jealous_c_end"], next=p + "jealous_end", do=[f"rom:end|{hid}"])])
        scene(p + "jealous_forgive", her(T["forgive"]))
        scene(p + "jealous_leave", her(T["leave"]))
        scene(p + "jealous_end", her(T["breakup"]))
        scene(p + "repair_done", her(T["repair_done"]))
        scene(p + "breakup", [L("you", *T["breakup_you"])] + her(T["breakup"]))
        scene(p + "rival", her(T["rival"]))
        scene(p + "open_refuse", [L("you", *T["open_you"])] + her(T["open_refuse"]))
        scene(p + "cold", her(T["greet_cold"]), choices=[C("chat", *HUB["chat"], do=[f"rom:chat|{hid}"]), C("bye", *HUB["bye"])])
        for k in ("a", "b", "c"):
            scene(p + "chat_" + k, her(T["chat_" + k]))
        for k in ("a", "b"):
            scene(p + "flirt_" + k, her(T["flirt_" + k]))
        scene(p + "confess", [L("you", *T["confess_you"])] + her(T["confess"]))
        scene(p + "propose", [L("you", *T["propose_you"])] + her(T["propose"]), next=p + "wedding")
        w = T["wedding"]
        scene(p + "wedding", [L("narrator", *w[0]), L("narrator", *w[1]), L(who, *w[2])], music="")
        for n in (1, 2, 3):
            scene(p + f"q{n}_ask", her(T[f"q{n}_ask"]))
            scene(p + f"q{n}_done", her(T[f"q{n}_done"]))
        scene(p + "after", [L("narrator", "Mağaradan döndüğünden beri onunla ilk kez yüz yüzesin. Yüzüne uzun uzun bakıyor.",
                                "For the first time since the cave you stand face to face with her. She looks at you for a long while.")]
              + her(T["after"]), choices=[
            C("stay", *HUB["after_stay"], next=p + "after_stay", do=[f"rom:afterstay|{hid}"]),
            C("part", *HUB["after_part"], next=p + "breakup", do=[f"rom:breakup|{hid}"]),
            C("kill", *HUB["after_kill"], next=p + "dark_kill", do=[f"rom:kill|{hid}"], cond=f"{hid}:alone"),
            C("later", *HUB["after_later"])])
        scene(p + "after_stay", her(T["after_stay"]))
        scene(p + "dark_stay", her(T["dark_stay"]), after=[f"rom:darkstay|{hid}"])
        scene(p + "dark_reject", her(T["dark_reject"]), choices=[
            C("kill", *T["dark_c_kill"], next=p + "dark_kill", do=[f"rom:kill|{hid}"]),
            C("leave", *T["dark_c_leave"], next=p + "dark_leave", do=[f"rom:leave|{hid}"])])
        k1, k2 = T["dark_kill"]
        scene(p + "dark_kill", [L("narrator", *k1), L("narrator", *k2), L(who, *T["dark_kill_last"])])
        l1, l2 = T["dark_leave"]
        scene(p + "dark_leave", [L(who, *l1), L("narrator", *l2)])

        EXTRA[f"who.{who}"] = (NAMES[hid], NAMES[hid])
        EXTRA[f"rom.{hid}.name"] = (NAMES[hid], NAMES[hid])
        for k in EXTRA_LINES:
            EXTRA[f"rom.{hid}.{k}"] = tuple(x.replace("%name%", "%1$s") for x in T[k])
        for k, v in load(hid)["JOURNAL"].items():   # her three quests in the journal: j1_title -> rom.<id>.j1.title (client/StoryJournalScreen)
            EXTRA[f"rom.{hid}.{k.replace('_', '.')}"] = tuple(x.replace("%name%", "%1$s") for x in v)

    # what was left of ROMANCE_PLAN §6 (SIDE_STORIES_PLAN.md): anniversaries, dates, peace gifts, the gossip, the rivals, friends after
    more = load_more()
    first = {h: NAMES[h].split()[0] for h in IDS}
    for hid in IDS:
        M, who, p = more[hid], "rec_" + hid, f"rom_{hid}_"

        def her(rows):
            return [L(who, tr, en) for tr, en in rows]

        for k in ("anniv", "home", "date_missed", "makeup", "blab", "friends"):
            scene(p + k, her(M[k]))
        for d in (1, 2):
            scene(p + f"date{d}_ask", her(M[f"date{d}_ask"]))
            scene(p + f"date{d}_done", her(M[f"date{d}_done"]))
            EXTRA[f"rom.{hid}.date{d}.goal"] = M[f"date{d}_goal"]
        EXTRA[f"rom.{hid}.makeup_hint"] = M["makeup_hint"]
        for other in IDS:   # she, his girl, catches him with `other`: one line each (StoryRomance.cheat -> PairNext)
            if other != hid:
                face, back = M["face"], more[other]["back"]
                scene(f"rom_pair_{hid}_{other}", [L(who, *(x.replace("{r}", first[other]) for x in face)),
                                                  L("rec_" + other, *(x.replace("{r}", first[hid]) for x in back))])
    EXTRA["rom.heard_from"] = ("%1$s: Bunu bana %2$s anlattı.", "%1$s: %2$s told me.")

    EXTRA["rom.points"] = ("%1$s: %2$s (puan %3$s)", "%1$s: %2$s (points %3$s)")
    for s, tr, en in ((1, "Tanışıyor", "Acquainted"), (3, "Sevgili", "Girlfriend"), (5, "Evli", "Married"),
                      (-1, "Ayrıldı", "Parted"), (-2, "Öldü", "Dead")):
        EXTRA[f"rom.stage.{s}"] = (tr, en)
    EXTRA["rom.stage.friend"] = ("Yol arkadaşı olabilir", "Would travel with you")
    EXTRA["panel.side.rom_title"] = ("Gönül işleri", "Matters of the heart")
    EXTRA["panel.side.rom_help"] = (
        "Tanıştığın biriyle konuşmak için sağ tıkla (eğilmeden). Elindekini hediye etmek için onu tutarak sağ tıkla; günde bir hediye. "
        "+30 puanda sevgili olmayı, +90 puanda evlenmeyi teklif edebilirsin. +40'ta seninle yola çıkar.",
        "Right-click someone you have met to talk (not crouching). Hold something and right-click to give it; one gift a day. "
        "At +30 you may ask her to be your girlfriend, at +90 to marry you. From +40 she will travel with you.")
    EXTRA["rom.bouquet"] = ("Çiçek Buketi", "Flower Bouquet")
    EXTRA["journal.bond.crisis"] = ("%1$s seninle küs: başka biriyle flört ettiğini öğrendi. Konuş ve özür dile.",
                                    "%1$s is hurt: she learned you flirted with someone else. Talk to her and apologise.")
    EXTRA["journal.bond.repair"] = ("%1$s seni affetti ama sözünü tutmanı bekliyor: ertesi gün onunla konuş.",
                                    "%1$s forgave you but waits to see you keep your word: talk to her the next day.")
    EXTRA["journal.bond.taken"] = ("%1$s bir sevgilin olduğunu biliyor; seninle flört etmez.",
                                   "%1$s knows you are seeing someone; she will not flirt with you.")
    EXTRA["journal.where_her"] = ("%1$s: %2$s blok, %3$s", "%1$s: %2$s blocks, %3$s")
    EXTRA["way.main"] = ("Hikaye hedefi", "Story goal")
    EXTRA["way.dist"] = ("%1$s blok", "%1$s blocks")
    EXTRA["way.here"] = ("Buradasın", "You are here")
    EXTRA["map.heart"] = ("Takip ettiğin kişi", "The one you are following")
    EXTRA["panel.side.rom_rules"] = (
        "Aynı anda tek sevgilin olabilir. Sevgilin varken başkasıyla flört edersen, gören ya da duyan olursa haber yayılır: "
        "yalnızca birbirini tanıyanlar arasında (ör. Konoha'dakiler), Konan ve Karin ise ancak kendi gözleriyle görürse öğrenir.",
        "You can have one partner at a time. Flirt with someone else while you have one and, if anyone sees or hears, word spreads: "
        "only among people who know each other (the Leaf's, for one); Konan and Karin learn only what they see themselves.")
