"""The Union's council requests (after the White Road's ending): one a day, from one of the five Kage, by letter.

Three kinds per village (StoryUnion.REQ_KINDS): give (things the village needs), fight (rogues at its gate), guard (a night
watch in the village). Each answered request pays StoryUnion.REQ_RYO ryo (the ureq_done action) and the next comes the
next day. Scenes: ureq_<village>_<kind>_start, ureq_<village>_fight_go, ureq_<village>_<kind>_done. Akari is still there:
the hate stays, but now and then it cracks (the user, 25 Nov).
"""

VILLAGES = {
    # village: (Kage TR, Kage EN, item for "give", its TR/EN name)
    "leaf": ("Tsunade", "Tsunade", "minecraft:bread*16", ("16 ekmek", "16 loaves of bread")),
    "sand": ("Gaara", "Gaara", "minecraft:water_bucket*3", ("3 kova su", "3 buckets of water")),
    "mist": ("Mei", "Mei", "minecraft:cooked_cod*12", ("12 pişmiş morina", "12 cooked cod")),
    "cloud": ("Raikage", "the Raikage", "minecraft:iron_ingot*8", ("8 demir külçe", "8 iron ingots")),
    "stone": ("Ōnoki", "Ōnoki", "minecraft:oak_log*32", ("32 meşe kütüğü", "32 oak logs")),
}

GIVE = {
    "leaf": ("Yetimhanenin ambarı yine boş. Çocuklar sabah ekmeksiz kalkmasın.", "The orphanage's store is empty again. Let the children not wake without bread."),
    "sand": ("Doğudaki kuyu çöktü. Yenisi kazılana kadar mahalleye su lazım.", "The eastern well has collapsed. Until a new one is dug, the quarter needs water."),
    "mist": ("Fırtına ağları yırttı. Liman ailelerinin bu hafta yiyeceği yok.", "The storm tore the nets. The harbour families have no food this week."),
    "cloud": ("Kulenin paratonerleri eridi. Demir olmadan bir sonraki fırtınayı karşılayamayız.", "The tower's lightning rods have melted. Without iron we cannot meet the next storm."),
    "stone": ("Maden galerisinin dikmeleri çürümüş. Biri ezilmeden kereste lazım.", "The mine gallery's props have rotted. We need timber before someone is crushed."),
}
FIGHT = {
    "leaf": ("Batı kapısında köyü tanımayan haydutlar dolaşıyor. Birlik'in onlara bir şey söylemesi gerek.", "Bandits who don't know the village are prowling the west gate. The Union must tell them something."),
    "sand": ("Kervan yolunda dört kaçak ninja. Tüccarlar yola çıkamıyor.", "Four rogue ninja on the caravan road. The merchants can't set out."),
    "mist": ("Eski savaştan kalma bir çete, limanda haraç topluyor.", "A gang left over from the old war is collecting tribute at the harbour."),
    "cloud": ("Dağ geçidinde yolcuları soyuyorlar. Bunu Birlik'in Kage'si bitirsin istedim.", "They rob travellers at the mountain pass. I wanted the Union's Kage to end it."),
    "stone": ("Ocağın yanında kaçaklar kamp kurmuş. Taş'ın gençleri onlara yetmez.", "Rogues have camped by the quarry. The Stone's young ones are no match for them."),
}
GUARD = {
    "leaf": ("Bu gece akademinin yanında nöbet tutacak biri lazım. Çocuklar karanlıktan korkuyor.", "Someone must keep watch by the academy tonight. The children are afraid of the dark."),
    "sand": ("Gece rüzgârı kumla birlikte hırsızları da getiriyor. Pazar meydanını bekle.", "The night wind brings thieves along with the sand. Watch the market square."),
    "mist": ("Sis gece çöküyor. Limanda bir gece geçir, yeter.", "The mist falls at night. Spend one night at the harbour, that's all."),
    "cloud": ("Fırtına gecesi. Köyde biri ayakta olsun, herkes bilsin.", "A storm night. Let someone be up in the village, and let everyone know it."),
    "stone": ("Dağdan taş düşüyor geceleri. Bir gece köyün tepesinde bekle.", "Stones fall from the mountain at night. Keep watch above the village for one night."),
}
DONE = {
    "give": ("Getirdiklerin dağıtılıyor. Mektubun arkasına kısa bir not düşülmüş: \"Teşekkürler.\"", "What you brought is shared out. A short note is added on the back of the letter: \"Thank you.\""),
    "fight": ("Haydutlar dağıldı. Kapıdaki nöbetçi sana ilk kez selam veriyor.", "The bandits are scattered. The guard at the gate salutes you for the first time."),
    "guard": ("Sabah oluyor. Gece sakin geçti; kimse neden sakin geçtiğini bilmiyor.", "Morning comes. The night passed quietly; no one knows why it was quiet."),
}
# Akari: the hate stays, but now and then it cracks.
AKARI = {
    "leaf_give": ("Bugün bir çocuğu güldürdün. Ben de gülerdim, biliyor musun. Sen eve gelince. ...Neyse. Senden nefret ediyorum.",
                  "You made a child laugh today. I used to laugh too, you know. When you came home. ...Never mind. I hate you."),
    "mist_guard": ("Bu limanda bir gece bekledin. Ben bir yıl bekledim. ...Ama bu gece, bir an, yanımda biri varmış gibi geldi.",
                   "You waited one night at this harbour. I waited a year. ...But tonight, for a moment, it felt like someone was beside me."),
    "stone_fight": ("Onları korudun. Keşke... Hayır. Bunu söylemeyeceğim.", "You protected them. If only... No. I won't say it."),
    "sand_guard": ("Annem geceleri kapının önünde otururdu. Senin oturduğun gibi. Bunu bilmeni istemedim.",
                   "Mother used to sit by the door at night. The way you're sitting now. I didn't want you to know that."),
    "cloud_give": ("Kule ayakta. Fırtına gelecek. Bu sefer biri haber verecek. Bana kimse vermemişti.",
                   "The tower stands. The storm will come. This time someone will warn them. No one warned me."),
}


def add(scene, L, C, OBJECTIVES, EXTRA):
    for v, (kage_tr, kage_en, item, (item_tr, item_en)) in VILLAGES.items():
        letter = L("narrator", f"Meclisten bir mektup. Mühür {kage_tr}'nin.", f"A letter from the council. The seal is {kage_en}'s.")
        for kind, words in (("give", GIVE), ("fight", FIGHT), ("guard", GUARD)):
            rid = f"{v}_{kind}"
            tr, en = words[v]
            start = [letter, L("narrator", f"\"{tr}\"", f"\"{en}\"")]
            if kind == "give":
                after = [f"goal:collect|{item}|ureq_{rid}_done", "objective:ureq_give"]
                title = (f"{kage_tr}: {item_tr} getir.", f"{kage_en}: bring {item_en}.")
            elif kind == "fight":
                after = [f"goal:reach|vil_{v}_2|10|ureq_{v}_fight_go", "objective:ureq_fight"]
                title = (f"{kage_tr}: köyün yakınındaki haydutları dağıt.", f"{kage_en}: scatter the bandits near the village.")
            else:
                after = [f"goal:night|ureq_{rid}_done|vil_{v}_3|16", "objective:ureq_guard"]
                title = (f"{kage_tr}: köyde bir gece nöbet tut.", f"{kage_en}: keep one night's watch in the village.")
            EXTRA[f"ureq.{rid}.title"] = title
            scene(f"ureq_{rid}_start", start, music="home", after=after)
            done = [L("narrator", *DONE[kind])]
            if rid in AKARI:
                done.append(L("akari_ghost", *AKARI[rid]))
            scene(f"ureq_{rid}_done", done, music="home", after=["ureq_done"])
        scene(f"ureq_{v}_fight_go", [
            L("narrator", "Ağaçların arasında hareket var. Dört kişi. Seni görünce silahlarına uzanıyorlar.",
              "Movement among the trees. Four of them. They reach for their weapons when they see you."),
        ], music="tension", after=["wave:ureq_foe|ROGUE_NINJA|4|5", f"goal:clear|ureq_foe|ureq_{v}_fight_done", "objective:ureq_fight_now"])

    OBJECTIVES.update({
        "ureq_give": ("Meclisin istediklerini topla (Hikaye paneli, Meclis).", "Gather what the council asked for (story panel, Council)."),
        "ureq_fight": ("Mektuptaki yere git (%s blok, %s).", "Go where the letter says (%s blocks, %s)."),
        "ureq_fight_now": ("Haydutları dağıt.", "Scatter the bandits."),
        "ureq_guard": ("Gece olunca köydeki nöbet yerinde bekle (%s blok, %s).", "When night falls, wait at the watch post in the village (%s blocks, %s)."),
    })
    EXTRA.update({
        "panel.union.req_title": ("Meclisin bugünkü isteği:", "The council's request today:"),
        "panel.union.req_none": ("Bugün meclisten istek yok. Yarın yine bak.", "No request from the council today. Look again tomorrow."),
        "panel.union.req_take": ("İsteği üstlen", "Take the request"),
        "panel.union.req_drop": ("Şimdilik bırak", "Set it down for now"),
        "panel.union.req_count": ("Karşılanan istek: %s", "Requests answered: %s"),
    })
