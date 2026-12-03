"""Village side stories and the pupil (StorySide.java; story-addon/SIDE_STORIES_PLAN.md).

Scenes per chain X: side_X_intro (accept -> side:start, then q1_ask; later), side_X_later, side_X_q<k>_ask, side_X_q<k>_done
(after: side:next, which asks the next step or pays the chain's end), side_X_wait<k>, side_X_thanks.
Words in side_text.py (SIDE); journal keys story.side.X.title/where/story/next and .j<k>.title/story/goal.
"""
import os

CHAINS = {"leaf": ("rec_iruka", 3), "sand": ("rec_kankuro", 3), "mist": ("rec_chojuro", 3), "cloud": ("rec_darui", 3),
          "stone": ("rec_kurotsuchi", 3), "pupil": ("pupil", 4)}


def load():
    g = {}
    exec(open(os.path.join(os.path.dirname(__file__), "side_text.py"), encoding="utf-8").read(), g)
    return g["SIDE"]


def add(scene, L, C, OBJECTIVES, EXTRA):
    T = load()
    for cid, (who, n) in CHAINS.items():
        t = T[cid]
        p = f"side_{cid}_"

        def say(rows):
            return [L(who, tr, en) for tr, en in (rows if isinstance(rows, list) else [rows])]

        scene(p + "intro", say(t["intro"]), choices=[
            C("yes", *t["intro_c_yes"], next=p + "q1_ask", do=[f"side:start|{cid}"]),
            C("later", *t["intro_c_later"], next=p + "later")])
        scene(p + "later", say(t["later"]))
        for k in range(1, n + 1):
            scene(p + f"q{k}_ask", say(t[f"q{k}_ask"]))
            scene(p + f"q{k}_done", say(t[f"q{k}_done"]), after=[f"side:next|{cid}"])
            scene(p + f"wait{k}", say(t[f"wait{k}"]))
            for part in ("title", "story", "goal"):
                EXTRA[f"side.{cid}.j{k}.{part}"] = t[f"j{k}_{part}"]
        scene(p + "thanks", say(t["thanks"]))
        for part in ("title", "where", "story", "next"):
            EXTRA[f"side.{cid}.{part}"] = t[part]

    EXTRA["who.pupil"] = ("Kenta", "Kenta")
    for rid, name in (("iruka", "Iruka Umino"), ("kankuro", "Kankurō"), ("chojuro", "Chōjūrō"), ("darui", "Darui"), ("kurotsuchi", "Kurotsuchi")):
        EXTRA.setdefault("who.rec_" + rid, (name, name))
    EXTRA["journal.group.side"] = ("Köy İşleri", "Village Errands")
    EXTRA["journal.where_goal"] = ("Hedef: %1$s blok, %2$s", "Goal: %1$s blocks, %2$s")
    EXTRA["side.finished"] = ("%1$s tamamlandı: 150 ryo kazandın.", "%1$s complete: you earned 150 ryo.")
    EXTRA["side.pupil.fallen"] = ("Kenta düştü. Çırağın artık yok.", "Kenta has fallen. You have no pupil any more.")
