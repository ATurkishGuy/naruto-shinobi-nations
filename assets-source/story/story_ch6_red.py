"""Chapter 6A "Kızıl Yol": the Great War and the villages (HIKAYE_BOLUM5_6_PLAN.md 4). Run by StoryWar (Java).

war_declare (from the panel) -> war_start: the Red Plain, three rounds (war_round2, war_round3), war_won -> the targets
page: raid_<village> -> raid_start; the last defender down -> raid_<village>_fall -> raid_ruin; all five -> war_end
(an ending: Akari's last words, "Hikaye bitti."). Akari (akari_ghost) speaks openly and with hatred (the user, 25 Nov).
Nobody ever learns that the man at the head of this army began the first war too.
"""

VILLAGES = {
    "leaf": ("Yaprak", "the Leaf"), "sand": ("Kum", "the Sand"), "mist": ("Sis", "the Mist"),
    "cloud": ("Bulut", "the Cloud"), "stone": ("Taş", "the Stone"),
}

RAID = {
    "leaf": dict(
        start=[("narrator", "Yaprak'ın kapıları. Bir zamanlar her sabah bu kapıdan geçerdin. Kapıdaki nöbetçi seni tanımıyor.",
                "The gates of the Leaf. Once you walked through them every morning. The guard at the gate doesn't know you."),
               ("akari_ghost", "Burası benim köyümdü, baba. Okulum. Pazarın köşesindeki tatlıcı. Onu da mı yakacaksın?",
                "This was my village, Dad. My school. The sweet shop on the corner of the market. Will you burn that too?")],
        fall=[("narrator", "Akademinin çatısı çöküyor. Pazarın köşesinde tatlıcının tabelası alevler içinde yere düşüyor.",
               "The Academy's roof caves in. On the corner of the market the sweet shop's sign falls burning to the ground."),
              ("akari_ghost", "Bak. Bak iyice. Benim çocukluğum yanıyor. Bunu da sen yaptın.",
               "Look. Look closely. My childhood is burning. You did this too.")]),
    "sand": dict(
        start=[("narrator", "Kum'un duvarları. Rüzgâr kumu yüzüne vuruyor. Bir yerlerde bir kukla ustasının atölyesi var.",
                "The walls of the Sand. The wind throws sand in your face. Somewhere here is a puppet maker's workshop."),
               ("akari_ghost", "Annemi buradan birileri kaçırdı. O yüzden mi? Ama burada o adamlar yok artık, baba. Sadece çocuklar var.",
                "People from here took Mother. Is that why? But those men aren't here anymore, Dad. There are only children.")],
        fall=[("narrator", "Kum yeniden kumu örtüyor. Duvarlar susuyor.", "The sand covers sand again. The walls fall silent."),
              ("akari_ghost", "İntikamın bu mu? Kum yine kum oldu. Annem yine ölü.",
               "Is this your revenge? The sand is sand again. Mother is still dead.")]),
    "mist": dict(
        start=[("narrator", "Sis'in limanı. Sis o kadar yoğun ki ateşin ışığı bile boğuluyor.", "The harbour of the Mist. The mist is so thick even firelight drowns in it."),
               ("akari_ghost", "Beni buraya getirdiler. O hücre şu tepenin arkasında. Hatırlıyor musun? Hayır. Sen hiç gelmedin ki.",
                "This is where they brought me. That cell is behind that hill. Do you remember? No. You never came.")],
        fall=[("narrator", "Hapishanenin kapıları eriyor. İçeride kimse yok. Uzun zamandır yok.",
               "The prison's doors melt. There is no one inside. There hasn't been for a long time."),
              ("akari_ghost", "Geç kaldın, baba. Her zamanki gibi. Aylarca geç.",
               "You're late, Dad. As always. Months too late."),
              ("akari_ghost", "O hücrede her gece senin ninnini mırıldandım. Unutmamak için. ...Şimdi unutmak istiyorum, duydun mu?",
               "In that cell I hummed your lullaby every night. So I wouldn't forget. ...Now I want to forget, do you hear me?")]),
    "cloud": dict(
        start=[("narrator", "Bulut'un kayalıkları. Yıldırımın sesi ateşin sesine karışıyor.", "The cliffs of the Cloud. Thunder mixes with the sound of fire."),
               ("akari_ghost", "Burada bir adam yıllardır bir duvara yüz çiziyordu. Senin yüzünü. Ona da son bir kez bak.",
                "Here a man spent years drawing a face on a wall. Your face. Look at him one last time.")],
        fall=[("narrator", "Kayalıklardan taşlar yuvarlanıyor. Bulut'un kulesi yıkılıyor.", "Stones roll down the cliffs. The Cloud's tower falls."),
              ("akari_ghost", "Söyle bakalım, kahraman. Bu da mı övgü kazandırdı? Bu da mı bir rütbe?",
               "Tell me, hero. Did this earn you praise too? Another rank?")]),
    "stone": dict(
        start=[("narrator", "Taş'ın köprüsü. Bir zamanlar yıktığın köprünün yeniden yapılmış hali. Genta her sabah buraya geliyormuş.",
                "The Stone's bridge. The rebuilt one, where you once brought the old down. Genta, they say, comes here every morning."),
               ("akari_ghost", "Aynı köprü, baba. İkinci kez. Bu sefer yeniden yapacak kimse kalmayacak.",
                "The same bridge, Dad. A second time. This time no one will be left to rebuild it.")],
        fall=[("narrator", "Köprü ikiye ayrılıyor ve nehre düşüyor. Su bir an duruyor, sonra akmaya devam ediyor.",
               "The bridge splits in two and falls into the river. The water stops for a moment, then flows on."),
              ("akari_ghost", "İşte. Ne kaldı? Söyle. Ne kaldı?", "There. What is left? Tell me. What is left?")]),
}


def add(scene, L, C, OBJECTIVES, EXTRA):
    N, Y, AK = "narrator", "you", "akari_ghost"

    scene("war_declare", [
        L(N, "Teşkilatın mağaranın önünde toplanmış. Kimse konuşmuyor. Hepsi sana bakıyor.", "Your organisation has gathered before the cave. No one speaks. They are all looking at you."),
        L(AK, "Hadi, baba. Söyle. Bir kere daha söyle. Bu sefer kendi ağzınla.", "Go on, Dad. Say it. Say it once more. In your own voice this time."),
    ], music="war", choices=[
        C("yes", "\"Beş köye savaş ilan ediyorum.\"", "\"I declare war on the five villages.\"", next="war_declare2"),
        C("wait", "\"Henüz değil.\"", "\"Not yet.\""),
    ])
    scene("war_declare2", [
        L(N, "Bundan sonra geri dönüş yok. Beş köy sana karşı birleşecek; yıktığın hiçbir şey yeniden yapılmayacak.",
          "There is no way back from here. The five villages will unite against you; nothing you destroy will be built again."),
        L(N, "Bil ki: bu yol bu dünyayı kalıcı olarak değiştirir. Yıkılan köylerin tüccarları, görevleri ve işçileri bir daha gelmez. Öldürdüğün tekil ninjalar, hikaye bittikten sonra bile geri dönmez.",
          "Know this: this road changes this world for good. A ruined village's merchants, missions and workers never return. The unique shinobi you kill never come back, even after the story ends."),
    ], music="war", choices=[
        C("yes", "\"Biliyorum. Savaş.\"", "\"I know. War.\"", do=["war_start", "shadow:3", "branch:flag:lanterns_lit|war_lanterns|war_field"], remember=True),
        C("wait", "\"Dur. Henüz değil.\"", "\"Wait. Not yet.\""),
    ])
    scene("war_field", [
        L(N, "Kızıl Ova. Yine. Her şeyin başladığı, her şeyin bittiği yer.", "The Red Plain. Again. Where it all began, where it all ended."),
        L(N, "Ufukta beş sancak yükseliyor. Beş köy, aralarındaki her şeyi bir yana bırakıp ilk kez aynı taraftalar. Senin karşında.",
          "Five banners rise on the horizon. Five villages, setting everything between them aside, on the same side for the first time. Against you."),
        L(Y, "Kim olduğumu bilmiyorlar. İlk savaşı benim başlattığımı da. Bilmeden ölecekler.", "They don't know who I am. Nor that I started the first war. They'll die without knowing."),
        L(AK, "Ben biliyorum. Ben hep bileceğim.", "I know. I will always know."),
    ], music="war", after=["bgm:war", "war_round:1"])
    scene("war_round2", [
        L(N, "İlk dalga toprağa karıştı. Borular yeniden çalıyor. Bu gelenler daha yaşlı, daha yavaş, daha tehlikeli.",
          "The first wave is in the earth. The horns sound again. These ones are older, slower, more dangerous."),
        L(AK, "Bunların da çocukları var, baba. Kapıda bekleyen. Tıpkı benim gibi.", "They have children too, Dad. Waiting at the door. Just like me."),
    ], music="war", after=["war_round:2"])
    scene("war_round3", [
        L(N, "Ova sessizleşiyor. Sonra beş Kage aynı anda öne çıkıyor. Yanlarında köylerinin en iyileri.",
          "The plain goes quiet. Then the five Kage step forward at once. Beside them, their villages' best."),
        L(N, "Seninle gelmeyi reddedenler de orada. Bu sefer karşı safta.", "Those who refused to come with you are there too. On the other side now."),
        L(AK, "Kage'ler. Bir zamanlar beni aramayan, \"bilmiyoruz\" diyenler. Hadi. İşte intikamın. Bak bakalım içindeki delik kapanacak mı?",
          "The Kage. The ones who never searched for me, who said \"we don't know\". Go on. There's your revenge. Let's see if the hole in you closes."),
    ], music="war", after=["war_round:3"])
    scene("war_won", [
        L(N, "Ovada ayakta kalan son kişi sensin. Ve arkandaki teşkilat.", "You are the last one standing on the plain. You, and the organisation behind you."),
        L(N, "Beş köyün ordusu artık yok. Köylerde yalnız son savunucular kaldı.", "The five villages' armies are gone. Only their last defenders remain in the villages."),
        L(AK, "Kapandı mı? Söyle. Kapandı mı delik?", "Did it close? Tell me. Did the hole close?"),
        L(Y, "...", "..."),
        L(AK, "Kapanmadı. Hiç kapanmayacak. Ben buradayım.", "It didn't. It never will. I'm here."),
        L(AK, "...Benimki de kapanmadı, baba. Ben hâlâ on altı yaşındayım. Hâlâ kapıya bakıyorum.", "...Mine didn't close either, Dad. I'm still sixteen. I'm still watching the door."),
    ], music="grief", after=["war_won", "bgm:war"])

    for key, words in RAID.items():
        scene(f"raid_{key}", [L(w, tr, en) for w, tr, en in words["start"]], music="war", after=[f"raid_start:{key}", "sound:bell"])
        scene(f"raid_{key}_fall", [L(w, tr, en) for w, tr, en in words["fall"]], music="grief", after=[f"raid_ruin:{key}"])

    scene("war_end", [
        L(N, "Beşinci köy de sustu.", "The fifth village has fallen silent too."),
        L(N, "Haritada artık yalnız kül var. Teşkilatın bir zafer şarkısı söylüyor. Sen duymuyorsun.",
          "Only ash is left on the map. Your organisation sings a victory song. You don't hear it."),
        L(N, "Bir zamanlar bir kapıda, kanayan bir çizik için karısını çağıran bir adam vardı. Üç gün diye söz vermişti.",
          "Once there was a man at a gate who called his wife over for a bleeding scratch. He had promised three days."),
        L(N, "Şimdi dünyada onu bekleyen tek bir ses kaldı.", "Now there is only one voice in the world still waiting for him."),
        L(N, "\"Bir çizik için, baba. Bir rütbe için. Bir gün fazladan.\"", "\"For a scratch, Dad. For a rank. For one more day.\""),
        L(N, "\"Hepsi senin yüzünden.\"", "\"All of it because of you.\""),
        L(N, "Hikaye bitti.", "The story is over."),
    ], mode="ending", music="", do=["mood:", "bgm:none"], after=["ending:red"])

    OBJECTIVES.update({
        "war_round1": ("Kızıl Ova: beş köyün ilk dalgasını durdur.", "The Red Plain: stop the five villages' first wave."),
        "war_round2": ("Kızıl Ova: ikinci dalga.", "The Red Plain: the second wave."),
        "war_round3": ("Kızıl Ova: Kage'ler ve köylerin en iyileri.", "The Red Plain: the Kage and the villages' best."),
        "war_campaign": ("Hikaye panelinde (U) hedef köyü seç.", "Choose the target village in the story panel (U)."),
        "war_raid": ("Köyü düşür: son savunucu da düşene kadar.", "Bring the village down: until the last defender falls."),
        "end_red": ("Hikaye bitti.", "The story is over."),
    })
    EXTRA.update({
        "panel.war.declare": ("Savaş ilan et", "Declare war"),
        "panel.war.declare_hint": ("Beş köy birleşip Kızıl Ova'da sana saldırır. Geri dönüşü yok.", "The five villages unite and meet you on the Red Plain. There is no going back."),
        "panel.war.battle": ("Büyük Savaş, Kızıl Ova: tur %s / 3.", "The Great War, the Red Plain: round %s of 3."),
        "panel.war.campaign": ("Kızıl Ova senin. Şimdi köyler.", "The Red Plain is yours. Now the villages."),
        "panel.war.done": ("Beş köy de yıkıldı.", "All five villages are destroyed."),
        "panel.war.sure": ("emin misin? kalıcı. (tekrar tıkla)", "are you sure? for good. (click again)"),
        "panel.war.state.standing": ("ayakta", "standing"),
        "panel.war.state.attacked": ("yanıyor", "burning"),
        "panel.war.state.ruined": ("yıkıldı", "destroyed"),
        "panel.war.hint": ("Bir köye tıkla. Yıkım bu dünyada kalıcıdır; yedeğin olsun.",
                           "Click a village. The destruction is permanent in this world; keep a backup."),
        "war.retry": ("Düştün. Savaş seni bekliyor: bu tur baştan.", "You fell. The war waits for you: this round again."),
        "panel.voice.6": ("Bu yolun sonunu ben seçtim.", "I chose where this road ends."),
        "panel.voice.end_red": ("Hepsi benim yüzümden.", "All of it because of me."),
    })
    for key, (tr, en) in VILLAGES.items():
        EXTRA["panel.war.village." + key] = (tr, en)
