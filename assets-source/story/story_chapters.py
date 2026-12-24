"""Chapters 2 (the witnesses), 3 (the unsent letter) and 4 (the Crack, with Yankı: the past lived again) of the story
"Unutulan Shinobi" (HIKAYE_TAM_METIN.md). Called from story.py; the actions are StoryQuest's ("|" between arguments).

Goals: reach|place|radius|scene, night|scene|place|radius, nextnight|scene, clear|tag|scene, collect|id*n,id*n|scene,
escort|who|place|radius|scene, sneak|place|radius|guard tag|scene|caught scene, touch|place|scene,
touchall|prefix|count|scene, wait|ticks|scene.
"""


def add(scene, L, C, OBJECTIVES, EXTRA):
    N, W, Y, H = "narrator", "whisper", "you", "hana"

    # ================================================================== chapter 2: the witnesses at the lights
    # The light pushes the player back until its witness trusts them; the witness's errand opens the memory.

    # ---------------------------------------------------------------- Leaf: the nameless grave
    scene("wit_leaf", [
        L(N, "Mavi ışık eski mezarlığın en dibinde, taşında isim olmayan bir mezarın başında titriyor. Yaklaşınca bir şey seni yumuşakça geri itiyor.",
          "The blue light flickers at the far end of the old graveyard, over a grave with no name on its stone. As you come near, something gently pushes you back."),
        L("wit_leaf", "Merhaba. O ışığı sen de gördün, değil mi?", "Hello. You saw the light too, didn't you?", key="greeting"),
        L("wit_leaf", "Ben Sōsuke. Otuz yıldır buranın bekçisiyim. Yıllarca her bahar bu adsız mezara taze kır çiçekleri bırakıldı. Kimin getirdiğini hiç göremedim.",
          "I'm Sōsuke. I've kept this graveyard for thirty years. For years, someone left fresh wildflowers on this nameless grave every spring. I never saw who.", key="flowers"),
        L("wit_leaf", "Bu bahar çiçek gelmedi. Onun yerine şu ışık çıktı.", "This spring no flowers came. Then that light appeared.", key="light"),
        L("you", "Ben de o ışık yüzünden buradayım. Kolumdaki mühür onu görünce ısınıyor.", "I'm here because of that light too. The seal on my arm warms when it's near.", key="you_1"),
        L("wit_leaf", "Bu akşam kızımın doğum gününü kutlayacağız. Konoha'ya, eve gitmek istiyorum. Ama geceleri burada mezar soyguncuları dolaşıyor.",
          "It's my daughter's birthday tonight. I'd like to go home to Konoha and celebrate with her. But grave robbers come around at night.", key="birthday"),
        L("wit_leaf", "Bu gece mezarı sen bekler misin? Sabah dönüp bu mezar hakkında öğrendiklerimi anlatırım.",
          "Could you guard the grave tonight? I'll come back in the morning and tell you what I found out about it.", key="request"),
    ], choices=[
        C("guard", "Sen kızının yanına git. Bu gece mezarı ben beklerim.", "Go to your daughter. I'll watch the grave tonight.",
          do=["flag:wit_met_leaf", "flag:wit_away_leaf", "gone:wit_leaf", "goal:night|wit_leaf_night|leaf_grave|24", "objective:wit_night"]),
    ], music="explore")
    scene("wit_leaf_night", [
        L(N, "Gece çöküyor. Mezarlığın kapısı gıcırdıyor. Kürekli, maskeli üç gölge taşların arasından süzülüyor.",
          "Night falls. The graveyard gate creaks. Three masked shadows with shovels slip between the stones."),
        L("robber", "Işığın altında ne varsa bizim! Şunu da gömün!", "Whatever's under the light is ours! Bury anyone in the way!", key="threat"),
    ], music="tension", after=["wave:robber|ROGUE_NINJA|3|2||who.robber", "goal:clear|robber|wit_leaf_wait", "objective:fight"])
    scene("wit_leaf_wait", [
        L(N, "Soyguncular öldü. Sōsuke sabah dönecek.", "The robbers are dead. Sōsuke will be back in the morning."),
    ], do=["objective:wit_morning", "goal:day|wit_leaf_done|leaf_grave|24"])
    scene("wit_leaf_done", [
        L("wit_leaf", "Mezarı gece boyunca beklediğin için sağ ol. Kızım doğum gününü birlikte kutladığımıza çok sevindi.",
          "Thank you for guarding the grave all night. My daughter was happy we got to celebrate her birthday together.", key="thanks"),
        L("you", "Gece sakin geçmedi ama mezar yerinde. Kızının doğum günü kutlu olsun.", "The night wasn't quiet, but the grave is untouched. Happy birthday to your daughter.", key="you_1"),
        L("wit_leaf", "Dün akşam kutlamadan önce arşivdeki yaşlı bir dostuma uğradım, kayıtlara baktı. O mezar savaştan önce gömülen bir ANBU'nun. Köy onu belge çalan bir hain saydı; taşına isim yazdırmadı.",
          "Last evening, before the party, I stopped by an old friend in the archive and he checked the records. That grave belongs to an ANBU buried before the war. The village counted him a traitor who stole documents; it allowed no name on his stone."),
        L("wit_leaf", "Kimdi, ne çaldı, kimse söylemiyor. Ama bir hain için yıllarca çiçek getiren biri vardı. Tuhaf, değil mi?",
          "Who he was, what he stole, nobody will say. But someone brought flowers to a traitor for years. Strange, isn't it?"),
        L("you", "Bir hain için yıllarca çiçek... Belki de hain değildi.", "Years of flowers for a traitor... Maybe he wasn't one.", key="you_2"),
        L(N, "Mavi ışık sakinleşiyor. Artık seni itmiyor; çağırıyor.", "The blue light grows calm. It no longer pushes you back; it calls you."),
        L(W, "İyi olanlar hep erken ölür. Ve hep birinin kollarında.", "The good ones always die early. And always in someone's arms."),
    ], do=["leaf_keeper_home"], after=["flag:wit_done_leaf", "talk:wit_leaf|", "objective:fragment"])

    # ---------------------------------------------------------------- Sand: the burnt workshop
    scene("wit_sand", [
        L(N, "Mavi ışık yanmış bir kukla atölyesinin kömürleşmiş kirişleri arasında yanıyor. Küllerin içinde genç bir kadın diz çökmüş, kazıyor.",
          "The blue light burns among the charred beams of a burnt puppet workshop. In the ashes a young woman kneels, digging."),
        L("wit_sand", "Dokunma! O ışık kimseyi yaklaştırmıyor. Ben Yuzuki. Burası babamın atölyesiydi.", "Don't touch it! That light lets no one near. I'm Yuzuki. This was my father's workshop."),
        L("wit_sand", "On iki yaşındaydım. Büyük Savaş'ın ilk yılı, bir gece her şey yandı. Ben masanın altındaydım. Biri beni dışarı taşıdı. Ya da taşımadı ve ben kendim çıktım. Hatırlamıyorum.",
          "I was twelve. In the first year of the Great War, one night it all burned. I was under the table. Someone carried me out. Or didn't, and I crawled out myself. I don't remember."),
        L("wit_sand", "Babamın son kuklası burada bir yerde gömülü. Dört parça: kafa, iki kol, gövde. Savaş bittiğinden beri arıyorum.",
          "My father's last puppet is buried somewhere here. Four pieces: the head, two arms, the body. I've looked since the war ended."),
        L("wit_sand", "Tek başıma bütün bu külü kazamam. Bana yardım eder misin?", "I can't dig through all these ashes alone. Will you help me?"),
    ], choices=[
        C("help", "Parçaları birlikte bulalım.", "Let's find the pieces together.", do=["flag:wit_met_sand", "goal:touchall|sand_dig|4|wit_sand_storm", "objective:wit_dig"]),
    ], music="explore")
    scene("wit_sand_storm", [
        L(N, "Son parçayı kumdan çıkardığın anda rüzgâr dönüyor. Bir kum fırtınası atölyeyi yutuyor ve fırtınanın içinden silahlı gölgeler çıkıyor.",
          "The moment you pull the last piece from the sand, the wind turns. A sandstorm swallows the workshop, and armed shadows step out of it."),
        L("bandit", "Kukla ustasının hurdası bizim! Bırak onları!", "The puppet maker's scrap is ours! Drop it!"),
    ], music="tension", after=["wave:bandit|ROGUE_NINJA|3|2||who.bandit", "goal:clear|bandit|wit_sand_done", "objective:fight"])
    scene("wit_sand_done", [
        L(N, "Yuzuki parçaları tezgahında birleştiriyor. Kukla yavaşça ayağa kalkıyor; ahşap bir çocuk, yarım bir gülümseme.",
          "Yuzuki joins the pieces on her bench. The puppet rises slowly; a wooden child, half a smile."),
        L("wit_sand", "Babam... Teşekkür ederim. Hayatımda ilk kez onun elini tutuyor gibiyim.", "Father... Thank you. For the first time in my life it's as if I'm holding his hand."),
        L(N, "Kuklanın göğüs kapağı aralanıyor. İçinde, tahtaya saplanmış, kömürleşmiş bir mühür kâğıdı parçası: Bulut işi bir yıldırım mührü. Yuzuki görmüyor. Sen görüyorsun.",
          "The puppet's chest panel falls open. Inside, stuck in the wood, a charred scrap of a tag: a Cloud lightning seal. Yuzuki doesn't see it. You do."),
        L(W, "Bulut işi. Atölyeyi Bulut yaktı. Herkes öyle dedi, değil mi?", "Cloud work. The Cloud burned the workshop. That's what everyone said, isn't it?"),
    ], after=["flag:wit_done_sand", "talk:wit_sand|", "objective:fragment"])

    # ---------------------------------------------------------------- Mist: the old pier
    scene("wit_mist", [
        L(N, "Mavi ışık çürük iskelenin ucunda, sisin içinde titriyor. İskelede yaşlı bir adam olta tutuyor; elleri nasırlı, duruşu bir askerin.",
          "The blue light flickers at the end of the rotten pier, in the mist. An old man holds a fishing rod there; his hands are calloused, his stance a soldier's."),
        L("wit_mist", "Balık tutmuyorum, yabancı. Bekliyorum. Adım Isaribi. Oğlum Ryūsei savaşın ilk yılı bir gece bu iskeleden bir parşömenle çıktı. Dönmedi.",
          "I'm not fishing, stranger. I'm waiting. My name is Isaribi. My son Ryūsei left this pier one night in the first year of the war, a scroll in his hand. He never came back."),
        L("wit_mist", "Işık birkaç gece önce yandı. Şimdi de sen geldin.", "The light lit a few nights ago. And now you've come."),
        L(N, "Konuşurken elin kendiliğinden kalkıyor; iki parmak alna, sonra kalbe. Ne yaptığını bilmiyorsun.",
          "As you talk your hand rises on its own; two fingers to the brow, then to the heart. You don't know what you're doing."),
        L(N, "Olta suya düşüyor.", "The rod falls into the water.", key="you_rod"),
        L("wit_mist", "...O işareti kimden öğrendin?", "...Who taught you that sign?"),
    ], choices=[
        C("dunno", "Bilmiyorum. Elim kendiliğinden yaptı.", "I don't know. My hand did it by itself.", next="wit_mist2", do=["flag:wit_met_mist"]),
        C("lie", "Bir dosttan.", "From a friend.", next="wit_mist2", do=["flag:wit_met_mist", "shadow:1"]),
    ], music="explore")
    scene("wit_mist2", [
        L("wit_mist", "Ryūsei de öyle selam verirdi. Kimden öğrendiğini hiç söylemedi. \"Bir dosttan, baba,\" derdi.", "Ryūsei saluted like that too. He never said who taught him. \"From a friend, father,\" he'd say."),
        L("wit_mist", "İskelenin doğusundaki küçük adaya bir sandık gömmüş. Yerini bana son gece söyledi. Hiç açmaya cesaret edemedim. Benimle gel. Sisin içi tehlikeli; korsanlar dolaşıyor.",
          "He buried a chest on the little island east of the pier. He told me where on his last night. I never dared open it. Come with me. The mist is dangerous; pirates roam it."),
    ], after=["follow:wit_mist", "goal:escort|wit_mist|mist_island|6|wit_mist_ambush", "objective:wit_escort"])
    scene("wit_mist_ambush", [
        L(N, "Adaya vardığınız anda sisin içinden kayık gölgeleri beliriyor. Kancalar, bıçaklar, kahkahalar.", "The moment you reach the island, shapes of boats loom out of the mist. Hooks, knives, laughter."),
        L("wit_mist", "Arkamı kolla, genç! Ben de seninkini kollarım!", "Watch my back, youngster! I'll watch yours!"),
    ], music="tension", after=["wave:pirate|ROGUE_NINJA|4|2||who.pirate", "goal:clear|pirate|wit_mist_done", "objective:fight"])
    scene("wit_mist_done", [
        L(N, "Isaribi kumu kazıyor ve paslı bir sandık çıkarıyor. İçinde Ryūsei'nin annesine yazdığı birkaç mektup ve parşömenin Ryūsei'nin kendi eliyle tuttuğu, yarısı yanmış bir kopyası.",
          "Isaribi digs the sand and pulls out a rusty chest. Inside, a few letters Ryūsei wrote to his mother and a half-burnt copy of the scroll in Ryūsei's own hand."),
        L("wit_mist", "Parşömende bir isim yazılıymış. Yanan yer tam orası. Ryūsei o adı Kage'ye götürecekti. \"Savaşı başlatan bu,\" demişti.",
          "A name was written on the scroll. The burnt part is right there. Ryūsei meant to take that name to the Kage. \"This is who started the war,\" he had said."),
        L("wit_mist", "Git, ışığına bak. Ama bir şey bulursan... bana söyleme.", "Go, look at your light. But if you find something... don't tell me."),
        L(W, "Bir isim yanınca sahibi kurtulur mu sence? Ben kurtulmaz derim.", "When a name burns, is its owner saved? I'd say not."),
    ], after=["flag:wit_done_mist", "gone:wit_mist", "objective:fragment"])

    # ---------------------------------------------------------------- Cloud: the prisoner
    scene("wit_cloud", [
        L(N, "Mavi ışık rüzgâr kayasının dibinde, eski hapishanenin duvarına bakan yerde. Duvarın dibinde zincirli yaşlı bir adam oturuyor; gardiyanlar onu her gün ışığa bakmaya çıkarıyormuş.",
          "The blue light burns at the foot of the wind rock, where it faces the old prison wall. An old man sits chained at the wall's foot; the guards bring him out every day to look at the light."),
        L("wit_cloud", "Savaşın ilk yılından beri kimseyle konuşmadım. Seninle konuşacağım, ama bir şartla.", "I haven't spoken to anyone since the first year of the war. I'll speak to you, on one condition."),
        L("wit_cloud", "Adım Gōra. Kızım Mio köyde. Bana bir mektup yazsın. Tek satır bile olur. Getir, sonra konuşurum.",
          "My name is Gōra. My daughter Mio is in the village. Have her write me a letter. Even one line. Bring it, and then I'll talk."),
    ], choices=[
        C("ok", "Mio'yu bulacağım.", "I'll find Mio.", do=["flag:wit_met_cloud", "npc:mio|KARUI|cloud_mio|who.mio|still|", "goal:reach|cloud_mio|8|wit_cloud_mio", "objective:wit_mio"]),
    ], music="explore")
    scene("wit_cloud_mio", [
        L("mio", "Gōra mı? Benim babam yok. Babam Kum'a casusluk yapmış bir hain. Bunu bütün köy bilir.",
          "Gōra? I have no father. My father is a traitor who spied for the Sand. The whole village knows it."),
        L("mio", "Mektup mu? Bir haine yazacak tek satırım yok.", "A letter? I don't have a single line to write to a traitor."),
        L(W, "İki yol var: kızın kalbini kazan, ya da kayıtları çal. İkincisi daha eğlenceli.", "Two ways: win the girl's heart, or steal the records. The second is more fun."),
    ], choices=[
        C("team", "Ekibine yardım edeyim; sonra beni dinlersin.", "Let me help your team; then you'll hear me out.",
          do=["goal:reach|cloud_pass|8|wit_cloud_pass", "objective:wit_pass"]),
        C("records", "Davanın kayıtlarına bakacağım.", "I'll look at the records of his case.",
          do=["guards:guard|CLOUD_CHUNIN|cloud_records|5", "goal:sneak|cloud_records|3|guard|wit_cloud_records|wit_cloud_caught", "objective:wit_sneak"]),
    ])
    scene("wit_cloud_pass", [
        L(N, "Dağ geçidinde Mio'nun ekibi haydutlarla çarpışıyor. Biri yere düşmüş. Mio tek başına iki kişiyle dövüşüyor.",
          "In the mountain pass Mio's team clashes with bandits. One is down. Mio fights two alone."),
        L("mio", "Ne duruyorsun?! Yardım edeceksen et!", "What are you standing there for?! If you're helping, help!"),
    ], music="tension", do=["npc:mio|KARUI|cloud_pass|who.mio|still|"], after=["wave:raider|ROGUE_NINJA|4|2||who.raider", "goal:clear|raider|wit_cloud_letter", "objective:fight"])
    scene("wit_cloud_records", [
        L(N, "Kulübenin içinde, kürsüde tozlu bir dosya: Gōra'nın davası. Kanıtlar kusursuz. Fazla kusursuz.",
          "Inside the hut, on the lectern, a dusty file: Gōra's case. The evidence is flawless. Too flawless."),
        L(N, "İhbarcı bir katip. Dosyaya sonradan düşülmüş bir not: \"Bu adda bir katip bulunamadı.\"", "The informer is a clerk. A note added to the file later: \"No clerk by this name could be found.\""),
        L(W, "Kim bu kadar düzgün yalan söyler? Gerçeği kullanan biri. Kâğıt gerçek, mühür gerçek; yalnız hikaye yalan.",
          "Who lies this neatly? Someone who uses the truth. Real paper, real seal; only the story is a lie."),
    ], after=["gone:guard", "goal:reach|cloud_mio|6|wit_cloud_letter", "objective:wit_mio_back"])
    scene("wit_cloud_caught", [
        L("guard", "Hey! Kim var orada?! Dur!", "Hey! Who's there?! Stop!"),
        L(N, "Nöbetçiler seni gördü. Kaçacak yer yok.", "The sentries have seen you. There's nowhere to run."),
    ], music="tension", after=["shadow:1", "hostile:guard", "goal:clear|guard|wit_cloud_records", "objective:fight"])
    scene("wit_cloud_letter", [
        L("mio", "...Tamam. Dinledim. Belki o hain değildi. Belki de öyleydi. Bilmiyorum.", "...All right. I've listened. Maybe he wasn't a traitor. Maybe he was. I don't know."),
        L(N, "Mio bir kâğıda tek bir satır yazıyor ve katlayıp sana uzatıyor. Gözleri kızarmış.", "Mio writes a single line on a paper, folds it and hands it to you. Her eyes are red."),
        L("mio", "Okuma. Sadece götür.", "Don't read it. Just take it."),
    ], after=["gone:mio", "goal:reach|cloud_wit|5|wit_cloud_done", "objective:wit_back"])
    scene("wit_cloud_done", [
        L(N, "Gōra mektubu titreyen elleriyle açıyor. Okuyor. Uzun süre bir şey söylemiyor.", "Gōra opens the letter with trembling hands. Reads. Says nothing for a long while."),
        L("wit_cloud", "\"Baba.\" Tek kelime. Altı yıl, tek kelime.", "\"Father.\" One word. Six years, one word."),
        L("wit_cloud", "Beni ihbar edeni bir kez gördüm. Sorgu odasının kapısında duran sessiz bir katip. Yüzü sıradandı. Hatırlanamayacak kadar sıradan.",
          "I saw the one who informed on me once. A quiet clerk standing at the interrogation room door. His face was ordinary. Too ordinary to remember."),
        L(W, "O katibin kim olduğunu gerçekten bilmek istiyor musun? ...Bence istiyorsun.", "Do you really want to know who that clerk was? ...I think you do."),
    ], after=["flag:wit_done_cloud", "talk:wit_cloud|", "objective:fragment"])

    # ---------------------------------------------------------------- Stone: the broken bridge
    scene("wit_stone", [
        L(N, "Mavi ışık yıkık köprünün başında yanıyor. Yaşlı bir usta, Genta, köprünün eksik kemerine bakıyor; elinde bir çekiç.",
          "The blue light burns at the head of the broken bridge. An old builder, Genta, looks at the bridge's missing arch; a hammer in his hand."),
        L("wit_stone", "Savaşta yıkıldı. Barıştan beri yeniden kuruyorum. Her seferinde bir şey ters gidiyor. Köylüler lanetli diyor. Ben sabotaj diyorum.",
          "It fell in the war. Since the peace I've been building it again. Every time, something goes wrong. The villagers say it's cursed. I say sabotage."),
        L("wit_stone", "Bu köprüyü yıkan adam taşları tanırdı. Hangisi düşerse hepsi düşer, bilirdi. Sen taşları tanır mısın?",
          "The man who brought this bridge down knew stones. Which one falls and brings them all down, he knew. Do you know stones?"),
        L("wit_stone", "Bana yirmi dört taş tuğla ve sekiz kütük getir. Kemeri birlikte kapatalım.", "Bring me twenty-four stone bricks and eight logs. We'll close the arch together."),
    ], choices=[
        C("build", "Getireceğim.", "I'll bring them.", do=["flag:wit_met_stone", "goal:collect|minecraft:stone_bricks*24,minecraft:oak_log*8|wit_stone_build", "objective:wit_build"]),
    ], music="explore")
    scene("wit_stone_build", [
        L(N, "Genta'yla birlikte taşları diziyorsun. Ellerin hangi taşın nereye gideceğini Genta'dan önce biliyor. Genta bunu fark ediyor ve susuyor.",
          "With Genta you lay the stones. Your hands know where each stone goes before Genta does. Genta notices, and says nothing."),
        L("wit_stone", "Kemer kapandı. Ama her seferinde olduğu gibi gece biri gelecek. Bu sefer burada ol.", "The arch is closed. But as every time, someone will come in the night. This time, be here."),
    ], after=["goal:night|wit_stone_night|stone_wit|24", "objective:wit_night"])
    scene("wit_stone_night", [
        L(N, "Gece yarısı köprünün ayaklarına gölgeler yaklaşıyor. Ellerinde patlayıcı mühürler.", "At midnight shadows creep up to the bridge's piers. Explosive tags in their hands."),
    ], music="tension", after=["wave:saboteur|ROGUE_NINJA|3|2||who.saboteur", "goal:clear|saboteur|wit_stone_done", "objective:fight"])
    scene("wit_stone_done", [
        L(N, "Sabotajcılardan biri yerde inliyor: \"O köprüden ordular geçti... Bizim köyümüz yandı... Bir daha geçmesinler...\"",
          "One saboteur groans on the ground: \"Armies crossed that bridge... Our village burned... Never again...\""),
        L("wit_stone", "Savaş herkesi birbirine düşman etti. Hâlâ ediyor. ...Neyse. Köprü ayakta. Savaştan beri ilk kez sabah olacak ve köprü hâlâ ayakta olacak.",
          "The war made everyone enemies. It still does. ...Never mind. The bridge stands. For the first time since the war morning will come and the bridge will still be standing."),
        L(W, "Yıkılan bir köprü yeniden yapılabiliyormuş. Ne güzel. Her şey için geçerli değil ama.", "A fallen bridge can be built again. How nice. Not true of everything, though."),
    ], after=["flag:wit_done_stone", "talk:wit_stone|", "objective:fragment"])


    # ---------------------------------------------------------------- the third memory: the seal bleeds
    # Chapter 3 (HIKAYE_YENI_TASARIM.md, "Gönderilemeyen Mektup"): the Whisper, kindly, leads the player to a widow and
    # her daughter. The man they wait for is the dead whose letter the player took on the battlefield; the player does not
    # know it yet. The Whisper does (it wants the player to hurt, and calls it help).
    BEGIN3 = [
        L(W, "Kanıyorsun. Biraz dinlenmen lazım.", "You're bleeding. You need some rest."),
        L(W, "Kuzeyde, eski maden kampında savaştan kalanlar sığınıyor. Dullar, yetimler. Hana'nın ellerine orada ihtiyaç var.",
          "Up north, in the old mine camp, the war's leftovers take shelter. Widows, orphans. Hana's hands are needed there."),
        L(W, "Hem... birine iyilik yapmak sana iyi gelir. Bunu senin için istiyorum. Gerçekten.",
          "And... doing someone a kindness will do you good. I want this for you. Truly."),
        L(N, "BÖLÜM 3: GÖNDERİLEMEYEN MEKTUP.", "CHAPTER 3: THE UNSENT LETTER."),
    ]
    scene("ch2_crack", [
        L(N, "Üçüncü anı avucunda eridiği anda kolundaki bandın altından ince, sıcak bir kan sızıyor. Mühür çatlamıyor. Kanıyor.",
          "The moment the third memory melts into your palm, a thin, warm trickle of blood seeps from under the band on your arm. The seal does not crack. It bleeds."),
        L(N, "BÖLÜM 2 SONU.", "END OF CHAPTER 2."),
    ] + BEGIN3, mode="memory", music="grief", after=["stage:ch3", "goal:reach|camp|26|ch3_camp", "objective:ch3_camp"])
    scene("ch3_begin", [
        L(N, "Kolundaki bandın altından ince bir kan sızıyor. Mühür kanıyor.", "A thin trickle of blood seeps from under the band on your arm. The seal is bleeding."),
    ] + BEGIN3, music="grief", after=["stage:ch3", "goal:reach|camp|26|ch3_camp", "objective:ch3_camp"])

    # ================================================================== chapter 3: the unsent letter
    scene("ch3_camp", [
        L(N, "Eski maden kampı. Gri çadırlar, sönük ateşler, paslı raylar. Savaştan önce burada maden işçileri yaşarmış. Şimdi gidecek yeri kalmayanlar yaşıyor.",
          "The old mine camp. Grey tents, dead fires, rusted rails. Before the war miners lived here. Now those with nowhere left to go live here."),
        L(N, "Çoğu kadın ve çocuk. Erkek az. Olanların da bir kolu, bir bacağı ya da bir gözü eksik.",
          "Most are women and children. Few men. Those there are have an arm, a leg or an eye missing."),
        L(H, "Tanrım... Ben yaralılara bakayım. Sen etrafa bak, %name%. Biri sana ihtiyaç duyuyor olabilir.",
          "Gods... I'll see to the wounded. You look around, %name%. Someone may need you."),
        L(W, "Şu çadırın önündeki kadına bak. Kızıyla birlikte yolu gözlüyor. Git, konuş onunla.",
          "Look at the woman in front of that tent. She and her daughter are watching the road. Go, talk to her."),
    ], music="grief", do=["npc:emi|MEIHA_SUZUKAZE|camp_tent|who.emi|still|", "npc:nanami|MOEGI_KAZAMATSURI|camp_child|who.nanami|still|"],
        after=["talk:emi|ch3_emi", "goal:reach|camp_tent|4|ch3_emi", "objective:ch3_emi"])
    scene("ch3_emi", [
        L("emi", "Bir haber mi getirdin? ...Hayır. Kimse haber getirmiyor zaten.", "Have you brought news? ...No. No one ever brings news."),
        L("emi", "Ben Emi. Bu da kızım Nanami. Kocam Daiki savaşın son günü Kızıl Ova'daydı. Dönmedi.",
          "I'm Emi. This is my daughter Nanami. My husband Daiki was on the Red Plain on the last day of the war. He didn't come back."),
        L("emi", "Ne cesedi geldi ne kesin bir haber. Bana gösterilen listelerde adı yoktu. Bana her ay mektup yazardı. Son mektubu hiç gelmedi.",
          "Neither his body came back nor any sure word. His name wasn't on the lists they showed me. He wrote to me every month. His last letter never came."),
        L("nanami", "Babam söz verdi. Savaş bitince beni omzuna alıp pazara götürecek. Savaş bitti. Babam geç kalıyor.",
          "Dad promised. When the war ends he'll put me on his shoulders and take me to the market. The war's over. Dad's late."),
        L(W, "Duydun mu? Onlara yardım etmelisin. İyi biri olduğunu görmek istiyorum.",
          "Did you hear? You must help them. I want to see that you're a good person."),
    ], music="grief", choices=[
        C("find", "Kocanı bulacağım, Emi.", "I'll find your husband, Emi.", next="ch3_shoulders", do=["light:1", "talk:emi|", "goal:reach|home|40|ch3_records", "objective:ch3_records"], remember=True),
        C("try", "Söz veremem. Ama arayacağım.", "I can't promise. But I'll look.", next="ch3_shoulders", do=["talk:emi|", "goal:reach|home|40|ch3_records", "objective:ch3_records"], remember=True),
    ])
    LEDGER = {   # whose hand opens the ledger: each Kage in their own words
        "leaf": ("Beş köy, bir defter. Barıştan sonra yapabildiğimiz tek dürüst iş bu oldu. Her sayfası bir köy kadar ağır.",
                 "Five villages, one ledger. It's the only honest thing we managed after the peace. Every page weighs as much as a village."),
        "sand": ("Bu defteri ilk açtığımda sabaha kadar okudum. Kum'un sayfaları çok. Ötekilerin de.",
                 "The first time I opened this ledger I read until morning. The Sand has many pages. So do the others."),
        "mist": ("Eskiden Sis ölülerini saymazdı. Şimdi sayıyoruz. Her köyün kaybı aynı defterde.",
                 "The Mist never used to count its dead. Now we do. Every village's losses are in the same ledger."),
        "cloud": ("Bu deftere bakmayı sevmem. Ama bakarım! Beş köyün kaybı burada, hepsi sırayla.",
                  "I don't like looking at this ledger. But I look! The losses of five villages are in here, all in order."),
        "stone": ("Üç savaş gördüm, hiçbirinin defteri bu kadar kalın değildi.", "I've seen three wars. None had a ledger this thick."),
    }
    scene("ch3_records", [
        L(N, "Kage seni kapıda bekletmiyor. Söylediklerini sonuna kadar dinliyor ve arşivden kalın, kara kaplı bir defter getirtiyor.",
          "The Kage does not keep you waiting. They hear you out to the end and have a thick, black-bound ledger brought from the archive."),
    ], music="grief", after=["vplay:kage_|_records"])
    for v in ("leaf", "sand", "mist", "cloud", "stone"):
        scene("kage_%s_records" % v, [
            L("kage_" + v, *LEDGER[v], key="1b"),
            L("kage_" + v, "Daiki... Burada. \"Kızıl Ova, son gün. Kayıp. Ceset bulunamadı.\"", "Daiki... Here. \"Red Plain, last day. Missing. Body not found.\""),
            L("kage_" + v, "Kızıl Ova'yı barıştan sonra Yaprak'ın temizlik ekipleri temizledi. Tanınmayan ölüler ovanın kenarındaki toplu mezara gömüldü. Bir mezarcı hâlâ orada.",
              "After the peace the Leaf's clean-up teams cleared the Red Plain. The unknown dead were buried in the mass grave at its edge. A gravedigger is still there."),
            L(W, "Kızıl Ova. Ne güzel bir isim. Hadi gidelim.", "The Red Plain. What a lovely name. Let's go."),
        ], music="grief", after=["goal:reach|field|18|ch3_field", "objective:ch3_field"])
    scene("ch3_field", [
        L(N, "Kızıl Ova. Otlar yeniden bitmiş ama toprak hâlâ kırmızımsı. Paslı kılıçlar, kırık zırhlar, yarı gömülü bir sancak.",
          "The Red Plain. The grass has grown back but the soil is still reddish. Rusted swords, broken armour, a half-buried banner."),
        L(N, "Ovanın kenarındaki büyük toprak yığınında birileri kazıyor. Ölülerin dişlerindeki altını, parmaklarındaki yüzükleri arıyorlar.",
          "Someone is digging in the great mound of earth at the plain's edge. They're after the gold in the dead's teeth, the rings on their fingers."),
        L("looter", "Ölüler kimseye bir şey vermez! Biz alalım bari! Sen de görmedin say, yürü git!", "The dead give nothing to anyone! We may as well take it! You saw nothing. Now walk on!"),
    ], music="tension", after=["wave:looter|ROGUE_NINJA|3|2||who.looter", "goal:clear|looter|ch3_kenta", "objective:fight"])
    scene("ch3_kenta", [   # the boy who asks to be taught later, at home (StorySide): he has a reason to
        L(N, "Yağmacıların kazdığı çukurun yanında elleri bağlı bir çocuk oturuyor. Alnında genin bandı var. İplerini çözüyorsun.",
          "By the pit the looters dug sits a boy with his hands tied. He wears a genin's headband. You undo the ropes."),
        L("pupil", "Teşekkür ederim... Ben Kenta. Abim Kızıl Ova'dan dönmedi; bu yığında yatıyor olmalı. Mezarını kazmasınlar diye tek başıma geldim. Üçüne birden gücüm yetmedi.",
          "Thank you... I'm Kenta. My brother never came back from the Red Plain; he must be in this mound. I came alone so they wouldn't dig up his grave. I was no match for three."),
        L("pupil", "Köye dönmem lazım, annem merak eder. Bunu hiç unutmayacağım.", "I have to get back to the village, my mother will worry. I'll never forget this."),
    ], music="grief", do=["side:kenta", "flag:kenta_saved"], after=["gone:kenta", "play:ch3_kenji"])
    scene("ch3_kenji", [
        L(N, "Yağmacıların sesi kesildi. Toprak yığınının arkasından küreğine dayanmış yaşlı bir adam çıkıyor.",
          "The looters have fallen silent. From behind the mound an old man comes out, leaning on his shovel."),
        L("kenji", "Sağ ol. Adım Kenji. Barıştan beri bu ovanın mezarcısıyım. Kırk iki kişi yatıyor bu yığında. Kırk ikisinin de adı yok.",
          "Thank you. My name is Kenji. I've been this plain's gravedigger since the peace. Forty-two people lie in this mound. Not one of the forty-two has a name."),
        L("kenji", "Daiki mi? Bilmem. Kimliği olanı köyüne yolladık. Olmayanı buraya gömdük.", "Daiki? I wouldn't know. Those with papers we sent home. Those without we buried here."),
        L("kenji", "Ama bir tanesini unutmadım. Ovanın ortasında, bir kayanın arkasında yatıyordu. Göğüs cebi açıktı ve bomboştu. Sanki biri içindekini almış.",
          "But one I haven't forgotten. He lay in the middle of the plain, behind a rock. His breast pocket was open and empty. As if someone had taken what was in it."),
        L("kenji", "Temizlik ekibinden biri o gün o cesedin başında çok durdu. Ertesi sabah ekipten kayboldu. Adını hiç öğrenmedim.",
          "Someone from the clean-up team stood over that body a long time that day. Next morning he was gone from the team. I never learned his name."),
        L(W, "Ne korkunç biri. Bir ölünün cebini boşaltmak... Sen asla yapmazdın, değil mi?",
          "What a terrible person. To empty a dead man's pocket... You'd never do that, would you?"),
        L("kenji", "Daiki'nin birliğinden sağ kalan biri var: Shiro. Geceleri bu ovada dolaşır, arkadaşlarını arar. Aklı pek yerinde değil. Dikkat et.",
          "There's one survivor of Daiki's unit: Shiro. He walks this plain at night, looking for his friends. His mind isn't quite right. Be careful."),
    ], music="grief", do=["npc:kenji|GENZAN_IWAGANE|field_grave|who.kenji|still|"], after=["goal:wait|240|ch3_spade|field_grave|30", "objective:ch3_spade"])
    scene("ch3_shiro", [
        L(N, "Gece. Ovanın üstünde ay, toprağı daha da kızıl gösteriyor. Sisin içinden biri yürüyor; kılıcı çekili, gözleri boş.",
          "Night. The moon over the plain makes the soil look redder still. Someone walks out of the mist; sword drawn, eyes empty."),
        L("shiro", "Hâlâ buradasınız! Savaş bitti dediler! Yalan! Hepsi yalan!", "You're still here! They said the war was over! A lie! All of it a lie!"),
        L(H, "%name%, dikkat! Seni düşman sanıyor! Öldürme onu, sadece durdur!", "%name%, careful! He thinks you're the enemy! Don't kill him, just stop him!"),
    ], music="tension", after=["gone:kenji", "wave:shiro|DAIGO_ARASHIBA|1|3|floor:ch3_shiro_down|who.shiro", "objective:fight"])
    scene("ch3_shiro_down", [
        L(N, "Shiro'nun kılıcı yere düşüyor. Dizlerinin üstüne çöküyor ve ağlamaya başlıyor.", "Shiro's sword drops. He sinks to his knees and begins to cry."),
        L("shiro", "Daiki... Son gün yanımdaydı. Bir kayanın arkasında, kanlı eliyle günlerdir yazıp bitiremediği mektubu bitiriyordu. Karısına. Kızına.",
          "Daiki... He was beside me on the last day. Behind a rock, with his bloody hand, finishing the letter he'd been writing for days. To his wife. To his daughter."),
        L("shiro", "\"Bunu ben götüreceğim,\" dedi. \"Kendi elimle.\" Sonra ok yağmuru başladı. Mektup cebindeydi. Eminim. Cebindeydi.",
          "\"I'll deliver this,\" he said. \"With my own hand.\" Then the arrows came. The letter was in his pocket. I'm sure. In his pocket."),
        L(W, "Belki mektup hâlâ bir yerdedir. Onlar için aramaya değer, değil mi?", "Maybe the letter is still out there somewhere. It's worth looking for, for their sake, isn't it?"),
        L(N, "Kolundaki mühür bir an yanıyor. Neden yandığını bilmiyorsun.", "For a moment the seal on your arm burns. You don't know why."),
    ], music="grief", after=["gone:shiro", "goal:reach|camp_tent|5|ch3_return", "objective:ch3_back"])
    scene("ch3_return", [
        L(N, "Sabah sığınağa dönüyorsun. Emi seni uzaktan görüyor ve ayağa kalkıyor. Nanami annesinin eteğine yapışıyor.",
          "In the morning you return to the shelter. Emi sees you from afar and stands. Nanami clings to her mother's skirt."),
        L("emi", "Söyle. Ne bulduysan söyle. Bilmemekten iyidir.", "Tell me. Whatever you found, tell me. It's better than not knowing."),
    ], music="grief", choices=[
        C("truth", "\"Daiki son gün Kızıl Ova'daydı. Sağ olsaydı dönerdi. Adı bilinmeyen ölülerle birlikte gömülmüş olmalı.\"", "\"Daiki was on the Red Plain on the last day. If he were alive he'd have come back. He must be buried with the nameless dead.\"",
          next="ch3_truth", do=["flag:ch3_truth"], remember=True),
        C("hope", "\"Henüz bulamadım. Aramaya devam edeceğim.\"", "\"I haven't found him yet. I'll keep looking.\"", next="ch3_hope", do=["flag:ch3_hope"], remember=True),
    ])
    scene("ch3_truth", [
        L(N, "Emi bir süre hiçbir şey söylemiyor. Sonra kızını kucağına alıp sıkıca sarılıyor.", "For a while Emi says nothing. Then she takes her daughter up and holds her tight."),
        L("emi", "Biliyordum. Bir yıldır biliyordum. Sadece biri söylesin istedim. Teşekkür ederim.", "I knew. I've known for a year. I only wanted someone to say it. Thank you."),
        L("nanami", "Babam mektup yazacaktı. Mektubu nerede?", "Dad was going to write. Where's his letter?"),
    ], music="grief", next="ch3_end")
    scene("ch3_hope", [
        L("emi", "Demek hâlâ bir umut var. Bekleriz. Bir yıl bekledik, biraz daha bekleriz.", "So there's still hope. We'll wait. We waited a year, we'll wait a little longer."),
        L("nanami", "Babam gelince mektubunu da getirir mi?", "When Dad comes, will he bring his letter too?"),
    ], music="grief", next="ch3_end")
    scene("ch3_end", [
        L(H, "Elinden geleni yaptın, %name%. Bazen elden gelen bu kadar.", "You did what you could, %name%. Sometimes that's all one can do."),
        L(N, "Kolundaki mühür kanamaya başlıyor. Bu sefer durmuyor. Kan bandın altından bileğine, oradan parmaklarına iniyor.",
          "The seal on your arm starts to bleed. This time it doesn't stop. The blood runs from under the band to your wrist, and from there to your fingers."),
        L(W, "Bugün iyi bir şey yaptın. Yorgunsun. Mağaraya dön; orada seni bekleyen bir şey var. Sana iyi gelecek.",
          "You did a good thing today. You're tired. Go back to the cave; something is waiting for you there. It'll do you good."),
        L(N, "BÖLÜM 3 SONU.", "END OF CHAPTER 3."),
    ], music="grief", next="ch3b_begin")

    # ================================================================== chapter 4: the Crack
    scene("ch4_begin", [
        L(N, "BÖLÜM 4: ÇATLAK.", "CHAPTER 4: THE CRACK."),
        L(N, "Mühür seni bir yere çekiyor. Her şeyin başladığı yere: Sessiz Mağara'ya.", "The seal pulls you somewhere. To where it all began: the Silent Cave."),
    ], music="", do=["gone:emi", "gone:nanami"], after=["stage:ch4", "bgm:none", "goal:reach|cave_room|5|ch4_room", "objective:ch4_cave"])
    scene("ch4_room", [
        L(N, "Uyandığın taşın arkasında daha önce olmayan bir yarık açılmış. Yarığın ötesinde küçük bir oda.", "Behind the stone you woke on, a crack has opened that wasn't there before. Beyond it, a small room."),
        L(N, "Masada kurumuş bir kır çiçeği demeti, çocuk elinden çıkma, ikiye kırılıp sonra özenle bağlanmış tahta bir kunai ve mühürlü bir mektup.",
          "On the table, a bunch of dried wildflowers, a wooden kunai made by a child's hand, snapped in two and then carefully bound, and a sealed letter."),
        L(N, "Mektup açılmıyor; mührü kolundakiyle aynı. Karşı duvarda kırık bir ayna. Elini uzatıyorsun.", "The letter won't open; its seal is the same as the one on your arm. On the far wall, a broken mirror. You reach out."),
    ], music="", after=["goal:touch|cave_mirror|ch4_mirror", "objective:ch4_mirror"])
    scene("ch4_mirror", [
        L(N, "Aynadaki yüz bir an senin yüzün olmaktan çıkıyor. Maskesiz, yorgun bir yüz. Senin eski yüzün.", "For a moment the face in the mirror stops being yours. Unmasked, tired. Your old face."),
        L(N, "Sonra ayna içe doğru kırılıyor ve seni yutuyor.", "Then the mirror breaks inward and swallows you."),
    ], mode="memory", music="crack", after=["yanki:on", "mood:sepia", "bgm:home", "tp:y_akari", "play:y1_morning"])

    # ---------------------------------------------------------------- Yankı: before the war
    scene("y1_morning", [
        L(N, "Kuş sesleri. Güneş. Bir nehrin şırıltısı. Her şey biraz soluk, sararmış eski bir fotoğraf gibi.",
          "Birdsong. Sunlight. The murmur of a river. Everything a little faded, like an old yellowed photograph."),
        L(N, "Burası Yankı. Mührün içinde saklanan anılardan kurulmuş bir dünya. Geçmiş değişmez. Sadece yaşanır.",
          "This is the Echo. A world built from the memories the seal keeps. The past does not change. It is only lived."),
        L(N, "Biri kapının önünde bir ezgi mırıldanıyor. Üç nota iniyor, bir nota çıkıyor.", "Someone is humming outside the door. Three notes down, one note up.", key="you_tune"),
        L("akari", "Baba! Uyandın sonunda! Bugün beni yenemezsen bulaşıkları sen yıkıyorsun!", "Dad! You're finally up! If you can't beat me today, you're doing the dishes!"),
        L(N, "Kızın Akari. On altı yaşında, elinde tahta bir kunai, gözlerinde senin inadın.", "Your daughter Akari. Sixteen, a wooden kunai in her hand, your stubbornness in her eyes."),
        L(W, "Bunu hatırlıyorum. Bunu... hep hatırlıyorum.", "I remember this. I... always remember this."),
    ], music="home", after=["npc:sayo|MIORI_KAMIZURU|y_sayo|who.sayo|still|", "wave:akari|HARUKA_UZUMORI|1|3|spar|who.akari|y1_spar_end", "objective:y_spar"])
    scene("y1_spar_end", [
        L("akari", "Ah! Tamam, tamam, kazandın! ...Ay, elimi kestim.", "Ow! Fine, fine, you win! ...Ouch, I cut my hand."),
        L(N, "Karın Sayo kapıdan çıkıp geliyor. Kızının eline dokunuyor; yara gözünün önünde kapanıyor, iz bile kalmıyor.",
          "Your wife Sayo comes out of the door. She touches her daughter's hand; the wound closes before your eyes, not even a scar left."),
        L("sayo", "Sen de kesildin. ...Hep kendini en son düşünüyorsun, ████.", "You're cut too. ...You always think of yourself last, ████."),
        L(N, "Adın söylendiği anda yazı bozuluyor. Mühür adını hâlâ saklıyor.", "The moment your name is spoken, the letters break. The seal still keeps your name."),
        L(N, "Tam o sırada bahçe kapısında bir haberci beliriyor. Yaprak'ın mührünü taşıyan bir rulo: acil bir sınır görevi, üç gün.",
          "Just then a messenger appears at the garden gate. A scroll with the Leaf's seal: an urgent border mission, three days."),
        L(Y, "Sayo, şunu da kapatıver. Yola çıkıyorum, kanayan elle gitmeyeyim.", "Sayo, close this one too. I'm heading out; I won't go with a bleeding hand."),
        L(N, "Sayo bir an duraksıyor; gözü kapıdaki yabancıda. Sonra elini senin eline koyuyor. Yara habercinin gözü önünde kapanıyor.",
          "Sayo hesitates a moment, her eyes on the stranger at the gate. Then she lays her hand on yours. The wound closes before the messenger's eyes."),
        L(N, "Haberci hiçbir şey söylemiyor. Yalnızca bakıyor. Uzun uzun.", "The messenger says nothing. He only looks. For a long time."),
        L(W, "Bir çizik. Sadece bir çizikti.", "A scratch. It was only a scratch."),
        L("akari", "Üç gün, değil mi? Döndüğünde kunaimi bileyle! Söz mü?", "Three days, right? Sharpen my kunai when you're back! Promise?"),
        L(Y, "Üç gün. Söz.", "Three days. I promise."),
    ], music="home", after=["goal:reach|y_road|5|y1_gate", "objective:y_road"])
    scene("y2_return", [
        L(N, "Görev üçüncü gün bitti. Ama kaçan düşmanların izini buldun. Komutan \"bırak, eve dön\" dedi. Sen bırakmadın.",
          "The mission ended on the third day. But you found the trail of the ones who fled. The captain said \"let it go, go home\". You didn't."),
        L(N, "Onları yakalayan sen olmak istedin. Bir gün daha kaldın. Bir övgü için. Bir rütbe için.",
          "You wanted to be the one who caught them. You stayed one more day. For praise. For a rank."),
        L(N, "Dördüncü gün. Gece.", "The fourth day. Night."),
        L(W, "Üç gün demiştin.", "You said three days."),
        L(N, "Eve yürüyorsun. Uzaktan bakıyorsun: pencerelerde ışık yok.", "You walk home. From far off you see it: no light in the windows."),
        L(N, "Kapı kırık. İçeride kimse yok. Ceset de yok. Etrafa bak.", "The door is broken. No one inside. No bodies either. Look around."),
    ], music="", do=["gone:akari", "gone:sayo", "y_broken", "mood:sepia night", "bgm:none", "tp:y_akari"],
        after=["goal:touchall|y_clue|3|y2_tracks", "objective:y_clues"])
    scene("y2_tracks", [
        L(N, "Duvara saplanmış, alnı kazınmış bir Sis alın bandı. Yerde parlayan ince bir kukla ipi; Kum işi. Ve Akari'nin tahta kunaisi, ikiye kırılmış.",
          "A Mist headband stuck in the wall, its plate scratched. A thin puppet's thread gleaming on the floor; Sand work. And Akari's wooden kunai, snapped in two."),
        L(N, "İzler kıyıya iniyor. Koş.", "The tracks lead down to the shore. Run."),
    ], music="tension", after=["bgm:tension", "goal:reach|y_shore|7|y2_shore", "objective:y_shore"])
    scene("y2_shore", [
        L(N, "Kıyıda, sisin içinde bir kayık uzaklaşıyor. Kayıkta maskeli biri, omzunda çırpınan Akari.", "At the shore, in the mist, a boat is pulling away. A masked figure in it, Akari struggling on his shoulder."),
        L("akari", "BABA!", "DAD!"),
    ], mode="memory", music="tension", timer=8, default="jump", choices=[
        C("jump", "Suya atla!", "Jump in the water!", next="y2_lost"),
        C("kunai", "Kunai fırlat!", "Throw a kunai!", next="y2_lost"),
        C("shout", "Adını bağır!", "Shout her name!", next="y2_lost"),
    ])
    scene("y2_lost", [
        L(N, "Yetmiyor. Kayık sise giriyor ve kayboluyor. Sayo'yu hiç göremedin.", "It's not enough. The boat enters the mist and is gone. You never even saw Sayo."),
        L(W, "Bunu yüzlerce kez yaşadım. Sen bir kere bile yetişemedin.", "I've lived this hundreds of times. Not once did you make it."),
        L(N, "Yerden kırık tahta kunaiyi alıyorsun.", "You pick the broken wooden kunai up off the ground."),
    ], mode="memory", music="grief", after=["bgm:grief", "if:flag:gift_ribbon>play:y2_gift_ribbon", "if:flag:gift_story>play:y2_gift_story",
        "if:flag:gift_self>play:y2_gift_self", "if:noflag:gift_ribbon&noflag:gift_story&noflag:gift_self>play:y3_office"])
    scene("y3_office", [
        L(N, "Hokage seni dinliyor. Ama gözlerini kaçırıyor.", "The Hokage listens to you. But he won't meet your eyes."),
        L("oldkage", "Sis ve Kum'la şu an savaşamayız. Bekle. Araştırıyoruz.", "We cannot go to war with the Mist and the Sand right now. Wait. We're looking into it."),
        L(N, "Masasında, bir dosyanın altında, küçük bir şey dikkatini çekiyor.", "On his desk, under a file, something small catches your eye."),
    ], music="grief", do=["tp:y_office", "mood:sepia", "npc:oldkage|HIRUZEN|y_kage|who.oldkage|still|"], after=["goal:touch|y_vial|y3_vial", "objective:y_vial"])
    scene("y3_vial", [
        L(N, "Mühürlü küçük bir cam şişe. Etiketinde tek satır: \"Numune 14. Teslim alındı.\"", "A small sealed glass vial. One line on its label: \"Sample 14. Received.\""),
        L(N, "Ne olduğunu anlamıyorsun. Henüz.", "You don't understand what it is. Yet."),
        L(N, "Bir yıl.", "A year."),
        L(N, "Her köyün kapısını çalıyorsun. Bulut. Taş. Hatta Sis ve Kum. Hepsi aynı şeyi söylüyor: \"Biz bir şey bilmiyoruz.\"",
          "You knock on every village's gate. The Cloud. The Stone. Even the Mist and the Sand. They all say the same thing: \"We know nothing.\""),
    ], music="grief", after=["gone:oldkage", "play:y4_camp"])
    scene("y4_camp", [
        L(N, "Yağmurlu bir gece. Ormanda tek başına kurduğun kampta ateş çoktan söndü.", "A rainy night. In the camp you made alone in the forest, the fire died long ago."),
        L(N, "Biri ateşin yanına oturuyor. Islak, yorgun, elinde bir çanta dolusu belge. Tōru. En eski arkadaşın. Yaprak ANBU'su.",
          "Someone sits down by the fire. Wet, tired, a bag full of papers in his hand. Tōru. Your oldest friend. A Leaf ANBU."),
        L("toru", "Seni bulmak kolay olmadı. Dinle beni. Söyleyeceklerim ağır.", "You weren't easy to find. Listen to me. What I have to say is heavy."),
    ], music="grief", do=["tp:y_camp", "mood:sepia rain", "npc:toru|RENJIRO_KAGEMORI|y_toru|who.toru|still|"], next="y4_toru")
    scene("y4_toru", [
        L("toru", "Sayo'yu Sis ve Kum birlikte kaçırdı. Sınırdaki Tuz Adası'nda ortak bir laboratuvar kurmuşlar.", "The Mist and the Sand took Sayo together. They've built a joint laboratory on Salt Island, on the border."),
        L("toru", "Yenilenme gücünün sırrını onun kanında, onun DNA'sında arıyorlar. Ona... deneyler yapıyorlar.", "They're looking for the secret of her healing in her blood, in her DNA. They're... experimenting on her."),
        L("toru", "O sınır görevi bir tuzaktı. Sınırdaki sızma ihbarını Sis uydurup Yaprak'a ulaştırdı, seni evden uzaklaştırmak için. Kapına gelen haberci de onların adamıydı. Bir söylentiyi doğrulamaya gelmişti; Sayo'nun iyileştirdiğini o gün kendi gözüyle gördü.",
          "That border mission was a trap. The Mist made up the report of a border incursion and fed it to the Leaf, to get you away from home. The messenger at your gate was their man too. He had come to confirm a rumour; that day he saw Sayo heal with his own eyes."),
        L("toru", "Üçüncü geceyi beklemişler. Dönseydin vazgeçeceklerdi; bir ninja evdeyken o kapıyı kırmazlardı. Sen dönmedin.",
          "They waited out the third night. If you'd come back, they'd have given up; they wouldn't break that door with a shinobi at home. You didn't come back."),
        L("toru", "Öbür üç köy de biliyor. Yaprak, Bulut, Taş. Ses çıkarmamaları için bir bedel ödendi: Sayo'nun kanından ve DNA'sından örnekler.",
          "The other three villages know. The Leaf, the Cloud, the Stone. A price was paid for their silence: samples of Sayo's blood and DNA."),
        L(N, "Tōru çantadan üç cam şişe çıkarıyor. Her birinde bir köyün mührü. Birinde \"Numune 14\" yazıyor.", "Tōru takes three glass vials from the bag. Each bears a village's seal. One reads \"Sample 14\"."),
        L("toru", "Ve Akari...", "And Akari..."),
        L(N, "Tōru uzun süre susuyor. Sonra yere bakarak konuşuyor.", "Tōru is silent a long while. Then he speaks, looking at the ground."),
        L("toru", "Akari'yi Sis'ten biri götürmüş. Onlar için bir değeri yoktu. Hapishanede ona tecavüz etmişler; hamile kalmış. Birkaç ay sonra hapishanede öldürülmüş. Çocuğuyla birlikte.",
          "Someone from the Mist took Akari. She was worth nothing to them. In the prison they raped her; she fell pregnant. A few months later she was killed in the prison. With her child."),
        L("toru", "Çok üzgünüm.", "I'm so sorry."),
    ], mode="memory", music="grief", choices=[
        C("where", "Sayo nerede? Yolu göster.", "Where is Sayo? Show me the way.", next="y4_toru_end", do=["light:1"], remember=True),
        C("silent", "(Hiçbir şey söyleme.)", "(Say nothing.)", next="y4_silence", remember=True),
        C("grab", "Tōru'nun yakasına yapış: \"Neden şimdi söylüyorsun?!\"", "Grab Tōru by the collar: \"Why are you only telling me now?!\"", next="y4_grab", do=["shadow:1"], remember=True),
    ])
    scene("y4_silence", [
        L(W, "İşte o sessizlik. Her şey o sessizlikte başladı.", "There it is, that silence. Everything began in that silence."),
    ], music="grief", next="y4_toru_end")
    scene("y4_grab", [
        L("toru", "Çünkü dün öğrendim. Ve sana söylemezsem kimse söylemeyecekti.", "Because I found out yesterday. And if I didn't tell you, no one would."),
    ], music="grief", next="y4_toru_end")
    scene("y4_toru_end", [
        L("toru", "Seninle geleceğim. Adaya giden yolu haritaya işaretledim. Sınıra vadiden gideceğiz.", "I'm coming with you. I've marked the way to the island on the map. We'll go to the border through the valley."),
    ], music="grief", after=["follow:toru", "bgm:echo", "goal:reach|y_valley|9|y5_ambush", "objective:y_valley"])
    scene("y5_ambush", [
        L(N, "İki gece sonra, vadide. Kayaların üstünde maskeli gölgeler. Alınlarında hiçbir köyün işareti yok.", "Two nights later, in the valley. Masked shadows on the rocks. No village's mark on their brows."),
        L("toru", "Belgelerin peşindeler! Sırt sırta!", "They're after the papers! Back to back!"),
        L(N, "O günlerde çok güçlüydün. Ellerinde hisset.", "In those days you were very strong. Feel it in your hands."),
    ], music="war", after=["bgm:war", "wave:hunter|ANBU|3|4||who.hunter", "goal:clear|hunter|y5_wave2", "objective:fight"])
    scene("y5_wave2", [
        L(N, "Daha fazlası geliyor.", "More are coming."),
    ], music="war", after=["wave:hunter|ANBU|4|4||who.hunter", "goal:clear|hunter|y5_wave3", "objective:fight"])
    scene("y5_wave3", [
        L("toru", "Son dalga! Dayan!", "Last wave! Hold on!"),
    ], music="war", after=["wave:hunter|ANBU|5|4||who.hunter", "goal:clear|hunter|y5_toru", "objective:fight"])
    scene("y5_toru", [
        L(N, "Sonuncusu arkandan geliyor. Tōru araya giriyor. Kılıç onu buluyor.", "The last one comes from behind you. Tōru steps in between. The blade finds him."),
        L(N, "Tōru yere düşüyor. Tek kelime söyleyemiyor.", "Tōru falls. He cannot say a single word."),
        L(N, "Yağmur başlıyor. Başını dizine alıyorsun. Artık nefes almıyor.", "The rain begins. You take his head in your lap. He is no longer breathing."),
        L(N, "...", "..."),
    ], mode="memory", music="", after=["gone:toru", "bgm:none", "mood:sepia rain", "play:y5_island"])
    # Salt Island: they knew Tōru's papers were stolen; they are wiping the island clean. Sayo is dead: no doubt left.
    scene("y5_island", [
        L(N, "Tōru'nun haritasıyla tek başına devam ediyorsun. Ertesi gece Tuz Adası.", "You go on alone with Tōru's map. The next night, Salt Island."),
        L(N, "Laboratuvardan duman yükseliyor. Muhafızlar dosyaları ateşe atıyor. Belgelerin çalındığını öğrenmişler; izleri siliyorlar.",
          "Smoke rises from the laboratory. Guards are throwing files on the fire. They've learned the papers were stolen; they're wiping the traces."),
    ], mode="memory", music="war", do=["tp:y_lab", "mood:sepia night", "bgm:war"],
        after=["wave:labguard|MIST_CHUNIN|3|4||who.labguard", "goal:clear|labguard|y5_island2", "objective:fight"])
    scene("y5_island2", [
        L(N, "Kum'un muhafızları da geliyor.", "The Sand's guards come too."),
    ], mode="memory", music="war", after=["wave:labguard|SAND_CHUNIN|3|4||who.labguard", "goal:clear|labguard|y5_lab", "objective:fight"])
    scene("y5_lab", [
        L(N, "Ada sessizleşiyor. Laboratuvarın en dibinde, demir parmaklıklı son bir hücre.", "The island falls silent. At the far end of the laboratory, one last cell behind iron bars."),
    ], mode="memory", music="", after=["bgm:none", "goal:touch|y_cell|y5_sayo", "objective:y_cell"])
    scene("y5_sayo", [
        L(N, "Hücrede, ince bir şiltenin üstünde Sayo yatıyor. Kolları iğne izleriyle dolu.", "In the cell, on a thin mattress, lies Sayo. Her arms are full of needle marks."),
        L(N, "Yanına diz çöküyorsun. Elini tutuyorsun. Soğuk.", "You kneel beside her. You take her hand. It's cold."),
        L(N, "Duvardaki tahtada, kimsenin silmeye vakit bulamadığı son kayıt: \"Denek 14. Yenilenme durdu. Ölüm: dün gece.\"",
          "On the board on the wall, the last entry no one had time to wipe: \"Subject 14. Regeneration stopped. Death: last night.\""),
        L(N, "Dün gece. Sen vadide Tōru'nun başını dizine aldığın gece.", "Last night. The night you held Tōru's head in your lap in the valley."),
        L(N, "Parmağını kesiyorsun ve onun avucuna bırakıyorsun. Hep bir dokunuşla kapatırdı. Bekliyorsun. Hiçbir şey olmuyor. Bu sefer hiçbir yara kapanmıyor.",
          "You cut your finger and lay it in her palm. She always closed it with a touch. You wait. Nothing happens. This time no wound closes."),
    ], mode="memory", music="grief", after=["bgm:grief", "play:y5_grave"])
    scene("y5_grave", [
        L(N, "Tōru'yu köyün mezarlığına gömüyorsun. Köy onu belge çalan bir hain sayıyor; taşına isim yazılmasına izin vermiyor.",
          "You bury Tōru in the village graveyard. The village counts him a traitor who stole documents; it allows no name on his stone."),
        L(N, "Sayo'yu evin yanına, nehrin kıyısına, kendi ellerinle gömüyorsun. Akari'nin mezarı yok. Cesedini bile vermediler.",
          "You bury Sayo by the house, on the riverbank, with your own hands. Akari has no grave. They didn't even give you her body."),
        L(N, "Adsız mezar budur. O günden sonra her bahar o mezara kır çiçeği bırakan sendin.", "This is the nameless grave. From that day on, every spring, the one who left wildflowers on it was you."),
    ], music="grief", do=["tp:y_grave", "mood:sepia"], choices=[
        C("flowers", "(Sessizce çiçek bırak.)", "(Leave flowers in silence.)", next="y6_begin", do=["light:1"], remember=True),
        C("revenge", "\"Susan herkes ödeyecek. Beşi de.\"", "\"Everyone who kept silent will pay. All five.\"", next="y6_begin", do=["shadow:1"], remember=True),
    ])
    # The Crimson Years: the player alone, an ordinary Leaf shinobi by day; no helpers.
    scene("y6_begin", [
        L(N, "Belgeler çantada duruyor. Beş köyün gizli anlaşmaları, şifre defterleri, haberci yolları, Kage'lerin mühür örnekleri.",
          "The papers lie in the bag. The five villages' secret pacts, cipher books, messenger routes, the Kages' seal samples."),
        L(N, "Tōru bunları Sayo'yu kurtarmak için getirmişti. Sen onları bir silaha çevireceksin.", "Tōru brought them to save Sayo. You will turn them into a weapon."),
        L(Y, "Yalanla beş köyü savaşa sokamam. Ama gerçekle sokabilirim.", "I can't drive five villages to war with a lie. But I can with the truth."),
        L(N, "KIZIL YILLAR. Beş köyün beşinin de elleri kirli. Her köyün masasına, yalnızca rakiplerinin dosyasını gönder.",
          "THE CRIMSON YEARS. All five villages have dirty hands. To each village's table, send only its rivals' files."),
    ], mode="memory", music="war", do=["tp:y_maproom", "mood:sepia red", "bgm:war"], after=["goal:touchall|y_hawk|5|y6_hawks", "objective:y_hawks"])
    scene("y6_hawks", [
        L(N, "Taş'a Bulut'un dosyaları. Bulut'a Kum'unkiler. Kum'a Yaprak'ınkiler. Yaprak'a Sis'inkiler. Sis'e Taş'ınkiler.",
          "To the Stone, the Cloud's files. To the Cloud, the Sand's. To the Sand, the Leaf's. To the Leaf, the Mist's. To the Mist, the Stone's."),
        L(N, "Her köy ötekilerin ölmeyen askerler yetiştirdiğine inanıyor. Korku bir yarışa dönüyor. İlk sınır çatışmaları başlıyor: Büyük Savaş'ın ilk yılı. Hepsinin sebebi gerçek; yalnız sırası senin.",
          "Each village believes the others are breeding soldiers who don't die. Fear becomes a race. The first border clashes begin: the first year of the Great War. Every cause is true; only the order is yours."),
        L(N, "Kimseyi yanına almıyorsun. Kimseye güvenmiyorsun. Gündüz Yaprak'ın sıradan bir shinobisisin. Gece başka bir yüzle bir haberci, bir katip, bir nöbetçi.",
          "You take no one with you. You trust no one. By day you are an ordinary Leaf shinobi. By night, with another face, a messenger, a clerk, a sentry."),
    ], mode="memory", music="war", do=["tp:y_tower"], after=["goal:touch|y_roll|y6_letters", "objective:y_roll"])
    scene("y6_letters", [
        L(N, "Bir haberci kuşunun ayağındaki ruloyu kendi yazdığınla değiştiriyorsun. Mührü Tōru'nun getirdiği örnekten kendin basıyorsun.",
          "You swap the scroll on a messenger hawk's leg for one you wrote. You press the seal yourself, from the sample Tōru brought."),
        L(N, "Barış teklifleri yerine ulaşmıyor. \"Görüşelim\" yazan bir mektup \"son uyarı\" diye varıyor. Köyler birbirleriyle konuşamaz hale geliyor ve bunu bilmiyorlar.",
          "Peace offers never arrive. A letter that says \"let us meet\" arrives as \"final warning\". The villages can no longer speak to each other, and they don't know it."),
    ], mode="memory", music="war", do=["tp:y_bridge"], after=["goal:touch|y_pier|y6_sparks", "objective:y_pier"])
    scene("y6_sparks", [
        L(N, "Taş'ın köprüsü yıkılıyor; enkazda Sis kunaileri. Kum'un kukla atölyesi yanıyor; küllerde Bulut işi yıldırım mühürleri.",
          "The Stone's bridge falls; Mist kunai in the wreckage. The Sand's puppet workshop burns; Cloud lightning tags in the ashes."),
        L(N, "Bulut'ta barış isteyen bir subayı, Gōra'yı, Kum casusu diye ihbar ediyorsun. Kâğıt gerçek, mühür gerçek; yalnız hikaye yalan. Sorgu odasının kapısında duran sessiz katip sensin.",
          "In the Cloud you inform on an officer who wants peace, Gōra, as a Sand spy. Real paper, real seal; only the story is a lie. The quiet clerk at the interrogation room door is you."),
        L(N, "Sis'te genç bir ninja, Ryūsei, adını bir parşömene yazıp Kage'ye götürmek istiyor. O gece iskeleden dönmüyor. Parşömen yanıyor.",
          "In the Mist a young shinobi, Ryūsei, writes your name on a scroll and wants to take it to the Kage. That night he doesn't come back from the pier. The scroll burns."),
        L(N, "Beş Kage gizli bir barış zirvesinde buluşmaya karar veriyor. Tarafsız bir dağ tapınağında. Zirvenin yeri bir katibin masasından geçiyor. O katip yine sensin.",
          "The five Kage agree to meet at a secret peace summit. In a neutral mountain temple. The summit's place passes across a clerk's desk. That clerk is you again."),
    ], mode="memory", music="war", do=["tp:y_hill"], after=["collapse", "goal:wait|260|y6_summit"])
    scene("y6_summit", [
        L(N, "Tapınak çöküyor. Bulut'un ve Taş'ın Kage'leri ölüyor. Hayatta kalan üç Kage'nin her biri enkazda ötekilerden birini suçlayan bir kanıt buluyor. Hepsini sen bırakmıştın.",
          "The temple falls. The Kage of the Cloud and of the Stone die. Each of the three surviving Kage finds in the wreckage proof that blames one of the others. You left every piece of it."),
        L(N, "Ertesi sabah beş köy birbirine açıkça savaş ilan ediyor. Sınır çatışmaları BÜYÜK SAVAŞ'a dönüyor. Artık geri dönüş yok.", "The next morning the five villages openly declare war on each other. The border clashes become THE GREAT WAR. There is no way back now."),
        L(N, "Birinci yılın sonu. Sınır köyleri yanıyor.", "The end of the first year. The border villages burn."),
        L(N, "İkinci yıl. Ordular birbirinin topraklarına giriyor. Tarlalar ekilmiyor.", "The second year. The armies march into each other's lands. The fields go unsown."),
        L(N, "Üçüncü yıl. Kıtlık. Salgın.", "The third year. Famine. Plague."),
        L(N, "Dördüncü yıl. Çocuklar savaşa yazılıyor.", "The fourth year. Children are enlisted."),
        L(N, "Beşinci yıl. Köylerin halkının ve shinobilerinin onda dokuzundan fazlası öldü.", "The fifth year. More than nine in ten of the villages' people and shinobi are dead."),
        L(N, "Savaşacak kimse kalmayınca beş köy barış imzalıyor. Kimse zincirin ucunda tek bir adam olduğunu görmedi.",
          "When no one is left to fight, the five villages sign a peace. No one saw there was a single man at the end of the chain."),
    ], mode="memory", music="war", next="y7_order")
    scene("y7_order", [
        L(N, "Barıştan bir hafta sonra Yaprak sana sıradan bir görev veriyor: Kızıl Ova'yı temizlemek. Ölüleri toplamak, tanınanları köylerine yollamak.",
          "A week after the peace the Leaf gives you an ordinary mission: clear the Red Plain. Gather the dead, send home those who can be named."),
        L(N, "Ovada yürüyorsun. Her yerde cesetler. Bazılarının cebinde kimliği, bazılarının cebinde bir şey var.",
          "You walk the plain. Bodies everywhere. Some have papers in their pockets, some have something else."),
    ], mode="memory", music="grief", do=["tp:y_field", "mood:sepia", "bgm:grief"], after=["goal:touchall|y_body|3|y7_letter", "objective:y_bodies"])
    scene("y7_letter", [
        L(N, "Ovanın ortasında, bir kayanın arkasında yatan bir askerin göğüs cebinde katlanmış bir kâğıt. Kanla lekelenmiş. İçinde kurutulmuş bir çiçek.",
          "In the middle of the plain, in the breast pocket of a soldier lying behind a rock, a folded paper. Stained with blood. A dried flower inside."),
        L(N, "\"Emi'm, Nanami'm. Bu mektubu yazarken ellerim titriyor ama korkudan değil, özlemden.\"",
          "\"My Emi, my Nanami. My hands shake as I write this, not from fear but from missing you.\""),
        L(N, "\"Diyorlar ki savaş bitmek üzere. Bir hafta, belki iki. Nanami'ye söyle: söz verdiğim gibi onu omzuma alıp pazara götüreceğim.\"",
          "\"They say the war is nearly over. A week, maybe two. Tell Nanami: as I promised, I'll put her on my shoulders and take her to the market.\""),
        L(N, "\"Ovada bahar çiçekleri açtı. Birini kurutup koydum. Eve döneceğim. Söz. Daiki.\"", "\"Spring flowers have bloomed on the plain. I dried one and put it in. I'll come home. I promise. Daiki.\""),
    ], mode="memory", music="grief", next="y7_talk")
    scene("y7_talk", [
        L(N, "Ellerin titremeye başlıyor. Kâğıdı bırakamıyorsun.", "Your hands start to shake. You can't let go of the paper."),
        L(Y, "Hepsi benim suçum. Karıma ve kızıma bunları yaptılar diye ben de başka aileleri birbirinden kopardım.",
          "It's all my fault. Because they did this to my wife and my daughter, I tore other families apart."),
        L(Y, "Bu adam eve dönecekti. Ben dönmesini istemedim. Hiçbirinin dönmesini istemedim.", "This man was going home. I didn't want him to. I didn't want any of them to."),
    ], mode="memory", music="grief", choices=[
        C("guilt", "\"Ben neye dönüştüm?\"", "\"What have I become?\"", next="y7_leave", do=["light:1"], remember=True),
        C("blame", "\"Onlar başlattı. Ben sadece bitirdim.\"", "\"They started it. I only finished it.\"", next="y7_leave", do=["shadow:1"], remember=True),
    ])
    scene("y7_leave", [
        L(N, "Rüzgâr. Uzakta bir karga. Yerde yatanlardan birinin parmakları kıpırdıyor gibi. Belki de rüzgârdır.",
          "Wind. A crow far off. The fingers of one of those lying on the ground seem to twitch. Perhaps it's the wind."),
        L(N, "Mektubu ekibe verseydin Daiki'nin adı listeye yazılırdı. Vermiyorsun. Cebine koyuyorsun. Ceset, adı bilinmeyen ölülerin arasına gidiyor.",
          "Had you handed the letter to the team, Daiki's name would have gone on the list. You don't. You pocket it. The body goes among the nameless dead."),
        L(N, "Sahibine götürecek yüzün yok. Ertesi sabah ekipten ayrılıyor, dağlara, eski bir mağaraya yürüyorsun. Mektubu masaya, kendi yazacağın mektubun yanına koyuyorsun.",
          "You haven't the face to take it to its owners. Next morning you leave the team and walk to the mountains, to an old cave. You put the letter on the table, beside the one you are about to write."),
        L(N, "Yüzünü değiştiriyorsun. Sonra kolunu açıyor ve mührü çiziyorsun.", "You change your face. Then you bare your arm and draw the seal."),
    ], mode="memory", music="crack", next="ch4_return")

    # ---------------------------------------------------------------- back: the letters, the crack, Hana
    scene("ch4_return", [
        L(N, "Mağarada, aynanın önünde, dizlerinin üstünde uyanıyorsun. Ellerin kanıyor; aynayı yumruklamışsın. Mektubun mührü açılmış.",
          "You wake in the cave, on your knees before the mirror. Your hands are bleeding; you've punched the mirror. The letter's seal has opened."),
        L(N, "\"Eğer bunu okuyorsan, ne yaptığımı gördün.\"", "\"If you are reading this, you've seen what I did.\""),
        L(N, "\"Kapıyı onlara ben açtım: bir haberciye gösterilen bir çizikle, tutulmayan bir sözle, fazladan kalınan bir günle.\"",
          "\"I opened the door to them myself: with a scratch shown to a messenger, a broken promise, one day too many.\""),
        L(N, "\"Onlar karımı ve kızımı aldı. Ben de karşılığında beş köyün bütün ailelerini aldım. Bunun adına adalet dedim. Değildi.\"",
          "\"They took my wife and my daughter. In return I took every family of five villages. I called it justice. It wasn't.\""),
        L(N, "\"Bir ölünün cebinde, karısına yazdığı mektubu okudum. Benim yazamadığım mektubu.\"", "\"In a dead man's pocket I read the letter he wrote to his wife. The letter I never could write.\""),
        L(N, "\"Yüzümü değiştirdim ki kimse bana bakıp o yılları görmesin. Hafızamı mühürledim ki ben de görmeyeyim.\"",
          "\"I changed my face so no one would look at me and see those years. I sealed my memory so I wouldn't see them either.\""),
        L(N, "\"Sayo nehrin kıyısında yatıyor. Tōru'nun mezarına çiçek götür.\"", "\"Sayo lies on the riverbank. Take flowers to Tōru's grave.\""),
        L(N, "Mektubun altında, masada, ikinci bir kâğıt. Sararmış, kan lekeli. İçinde kurutulmuş bir çiçek. \"Emi'm, Nanami'm...\"",
          "Under the letter, on the table, a second paper. Yellowed, bloodstained. A dried flower inside. \"My Emi, my Nanami...\""),
        L(N, "Emi. Nanami. Sığınaktaki kadın ve kızı. Aradığın koca. Cebinden mektubunu aldığın ölü.",
          "Emi. Nanami. The woman and her daughter at the shelter. The husband you searched for. The dead man whose letter you took from his pocket."),
        L(W, "Hatırladın mı? Onlara seni ben götürdüm. Bilmen gerekiyordu. Senin iyiliğin için.",
          "Do you remember? I'm the one who took you to them. You needed to know. For your own good."),
    ], mode="memory", music="grief", after=["yanki:off", "bgm:none", "branch:flag:lanterns_lit|ch4_lantern|ch4_crack"])
    scene("ch4_crack", [
        L(W, "Hatırladın sonunda. Şimdi kendine bakmak biraz zor geliyor, değil mi?", "You remember at last. It's a little hard to look at yourself now, isn't it?"),
        L(N, "Mühür çatlıyor. Cam gibi. Derinden bir uğultu dünyaya yayılıyor.", "The seal cracks. Like glass. A deep hum spreads out into the world."),
        L(N, "Mühürden sızan chakra, saklanan haydutları uyandırıyor. Yollar artık güvenli değil.", "The chakra seeping from the seal wakes the hidden rogues. The roads are no longer safe."),
    ], mode="memory", music="crack", do=["sound:glass"], after=["spawns_on", "bgm:", "npc:hana|SHINOBI_WORKER|cave_room|who.hana|still|", "play:ch4_hana"])
    scene("ch4_hana", [
        L(N, "Mağaranın ağzında Hana duruyor. Seni merak edip peşinden gelmiş. Elindeki mektuplara bakıyor. Sonra sana.", "Hana stands at the cave's mouth. She followed you, worried. She looks at the letters in your hand. Then at you."),
        L(H, "%name%... Bayılmıştın. Elinden düşen mektubu okudum. Ama senden duymak istiyorum: ne gördün?", "%name%... You'd fainted. I read the letter that fell from your hand. But I want to hear it from you: what did you see?"),
    ], music="grief", choices=[
        C("all", "Her şeyi anlat. Hiçbir şeyi saklama.", "Tell her everything. Hide nothing.", do=["light:1", "branch:hana_ok|ch4_hana_stay|ch4_hana_leave"], remember=True),
        C("half", "Yarısını anlat: \"Savaştım. Kötü şeyler yaptım.\"", "Tell her half: \"I fought. I did terrible things.\"", next="ch4_hana_unsure", remember=True),
        C("lie", "\"Bu mektuplar bana ait değil. Biri beni kandırıyor.\"", "\"These letters aren't mine. Someone is deceiving me.\"", next="ch4_hana_lie", do=["shadow:1"], remember=True),
        C("silence", "\"Bunu kimseye söylemeyeceksin.\"", "\"You'll tell no one about this.\"", next="ch4_hana_enemy", do=["shadow:2"], cond="dark", remember=True),
    ])
    scene("ch4_hana_stay", [
        L(N, "Anlatıyorsun. Sayo'yu, Akari'yi, Tōru'yu. Mektupları, köprüyü, tapınağı. Beş yılı. Hana bir kez bile sözünü kesmiyor.",
          "You tell her. Sayo, Akari, Tōru. The letters, the bridge, the temple. The five years. Hana does not interrupt once."),
        L(H, "Sana köyümün yandığını söylemiştim. Annem, kardeşlerim de oradaydı...", "I told you my village burned. My mother, my siblings were there..."),
        L(N, "Hana ağlıyor. Ama gitmiyor.", "Hana is crying. But she doesn't leave."),
        L(H, "Bana yalan söyleyebilirdin. Söylemedin. Bunu yapan adam ile bunu itiraf eden adam aynı kişi değil. Hangisiyle yaşayacağını sen seçeceksin. Ben buradayım.",
          "You could have lied to me. You didn't. The man who did this and the man who confesses it are not the same. You'll choose which one you live with. I'm here."),
    ], music="grief", do=["flag:hana_stays"], after=["branch:flag:deserter_stays&flag:hana_met_jinpei|ch4_hana_echo|ch4_daiki"])
    scene("ch4_hana_leave", [
        L(N, "Anlatıyorsun. Hana dinliyor. Yüzü her cümlede biraz daha soluyor.", "You tell her. Hana listens. Her face grows paler with every sentence."),
        L(H, "Sana köyümün yandığını söylemiştim. Annem, kardeşlerim de oradaydı... Hepsi senin bir mektubun yüzünden mi?", "I told you my village burned. My mother, my siblings were there... All because of one of your letters?"),
        L(H, "Sana zarar vermeyeceğim. Ama yanında da kalamam. Hoşça kal, %name%.", "I won't harm you. But I can't stay with you either. Goodbye, %name%."),
    ], music="grief", next="ch4_daiki", do=["flag:hana_left", "gone:hana"])
    scene("ch4_hana_unsure", [
        L(H, "Savaştın. Kötü şeyler yaptın. Hepimiz yaptık. ...Bana her şeyi anlatmıyorsun, değil mi?", "You fought. You did terrible things. We all did. ...You're not telling me everything, are you?"),
        L(H, "Kalıyorum. Şimdilik. Ama bir gün öğrenirsem...", "I'm staying. For now. But if I ever find out..."),
    ], music="grief", next="ch4_daiki", do=["flag:hana_unsure"])
    scene("ch4_hana_lie", [
        L(H, "Okudum dedim, %name%. \"Beş köyün bütün ailelerini aldım\" yazıyordu. Senin el yazınla.", "I told you I read it, %name%. \"I took every family of five villages,\" it said. In your hand."),
        L(H, "Bana yalan söyleme. Hiç değilse bunu yapma.", "Don't lie to me. At least don't do that."),
    ], music="grief", next="ch4_daiki", do=["flag:hana_left", "gone:hana"])
    scene("ch4_hana_enemy", [
        L(N, "Hana bir adım geri atıyor. Gözlerinde ilk kez korku var.", "Hana takes a step back. For the first time there is fear in her eyes."),
        L(H, "Demek o mektubu yazan adam hâlâ içinde. Beş köyün ailelerini alan adam.", "So the man who wrote that letter is still in there. The man who took the families of five villages."),
        L(H, "Susmayacağım. Bir gün herkes bilecek.", "I won't keep quiet. One day everyone will know."),
    ], music="tension", next="ch4_daiki", do=["flag:hana_enemy", "gone:hana"])
    scene("ch4_daiki", [
        L(N, "Daiki'nin mektubu hâlâ elinde. Kurutulmuş çiçek parmaklarının arasında ufalanıyor.", "Daiki's letter is still in your hand. The dried flower crumbles between your fingers."),
        L(W, "Ne yapacaksın? Götürecek misin? Kocasını öldüren adamın elinden mi alacak bu mektubu?",
          "What will you do? Will you take it? Will she take this letter from the hand of the man who killed her husband?"),
    ], music="grief", choices=[
        C("deliver", "Mektubu Emi'ye götür.", "Take the letter to Emi.", remember=True,
          do=["light:1", "flag:letter_given", "npc:emi|MEIHA_SUZUKAZE|camp_tent|who.emi|still|", "npc:nanami|MOEGI_KAZAMATSURI|camp_child|who.nanami|still|",
              "goal:reach|camp_tent|5|ch4_emi", "objective:ch4_emi"]),
        C("keep", "Mektubu yeniden masaya, kendi mektubunun yanına bırak.", "Lay the letter back on the table, beside your own.", next="ch4_keep", do=["shadow:1", "flag:letter_kept"], remember=True),
    ])
    scene("ch4_emi", [
        L(N, "Emi mektubu görüyor. Kan lekesini görüyor. Elleri titreyerek açıyor.", "Emi sees the letter. She sees the bloodstain. Her hands shake as she opens it."),
        L(N, "Okuyor. Nanami'ye okuyor. \"...onu omzuma alıp pazara götüreceğim.\"", "She reads it. She reads it to Nanami. \"...I'll put her on my shoulders and take her to the market.\""),
        L("emi", "Nereden buldun bunu?", "Where did you find this?"),
    ], music="grief", choices=[
        C("field", "\"Kızıl Ova'da. Temizlik ekibindeydim.\"", "\"On the Red Plain. I was on the clean-up team.\"", remember=True,
          do=["if:flag:emi_promise>play:ch4_emi_found", "if:flag:emi_pocket>play:ch4_emi_pocket", "if:noflag:emi_promise&noflag:emi_pocket>play:ch4_emi_end"]),
        C("sorry", "\"Özür dilerim. Çok geç getirdim.\"", "\"I'm sorry. I brought it far too late.\"", next="ch4_emi_end", remember=True),
    ])
    scene("ch4_emi_end", [
        L("emi", "Bir yıl sonra... Sonunda geldi.", "A year later... It came at last."),
        L("emi", "Kim olduğunu bilmiyorum. Ama getirdin. Teşekkür ederim. İyi bir insansın.", "I don't know who you are. But you brought it. Thank you. You're a good person."),
        L("nanami", "Babam söz vermişti. Bak, sözünü tuttu. Mektubu geldi.", "Dad promised. See, he kept his word. His letter came."),
        L(W, "İyi bir insan. Duydun mu? İyi bir insanmışsın.", "A good person. Did you hear? You're a good person."),
    ], music="grief", after=["gone:emi", "gone:nanami", "play:ch4_end"])
    scene("ch4_keep", [
        L(N, "Mektubu yeniden masaya, kendi mektubunun yanına bırakıyorsun. İkisi yan yana: biri gönderilemeyen, biri hiç gönderilmeyecek olan.",
          "You lay the letter back on the table, beside your own. The two side by side: one that could not be sent, one that never will be."),
        L(W, "Akıllıca. Bazı acılar sahibine gitmemeli. ...Ya da korkaklık. Hangisi olduğunu sen bilirsin.",
          "Wise. Some pain shouldn't reach its owner. ...Or cowardice. You know which it is."),
    ], music="grief", next="ch4_end")
    scene("ch4_end", [
        L(W, "Artık hepsini biliyorsun ve hâlâ ayaktasın. ...Merak ediyorum, daha ne kadar?", "You know all of it now, and you're still standing. ...I wonder for how much longer.", key="1b"),
        L(N, "BÖLÜM 4 SONU.", "END OF CHAPTER 4."),
    ], music="crack", after=["stage:ch4_done", "objective:ch5_night", "goal:nextnight|ch5_night"])

    # ================================================================== the journal and names
    OBJECTIVES.update({
        "wit_night": ("Gece mezarlıkta nöbet tut (%s blok, %s).", "Keep watch at the graveyard by night (%s blocks, %s)."),
        "wit_night_wait": ("Bu gece mezarlığı koru. Hava kararana kadar mezarlıkta bekle (%s blok, %s).",
                           "Guard the graveyard tonight. Wait there until nightfall (%s blocks, %s)."),
        "wit_morning": ("Sabah olana kadar mezarlıkta bekle (%s blok, %s).", "Wait for morning at the graveyard (%s blocks, %s)."),
        "wit_dig": ("Kumda dört kukla parçasını bul (%s blok, %s).", "Find the four puppet pieces in the sand (%s blocks, %s)."),
        "wit_escort": ("Isaribi'yi adaya götür (%s blok, %s).", "Take Isaribi to the island (%s blocks, %s)."),
        "wit_mio": ("Bulut Köyü'nde Mio'yu bul (%s blok, %s).", "Find Mio in the Cloud (%s blocks, %s)."),
        "wit_mio_back": ("Kayıtlarda gördüklerini Mio'ya anlat (%s blok, %s).", "Tell Mio what you saw in the records (%s blocks, %s)."),
        "wit_pass": ("Dağ geçidindeki ekibe yardım et (%s blok, %s).", "Help the team in the mountain pass (%s blocks, %s)."),
        "wit_sneak": ("Çömelerek kayıt kulübesine gir; nöbetçilere görünme (%s blok, %s).", "Crouch and slip into the records hut; don't be seen by the sentries (%s blocks, %s)."),
        "wit_back": ("Mektubu Gōra'ya götür (%s blok, %s).", "Take the letter to Gōra (%s blocks, %s)."),
        "wit_build": ("Genta'ya 24 taş tuğla ve 8 meşe kütüğü getir.", "Bring Genta 24 stone bricks and 8 oak logs."),
        "fight": ("Dövüş!", "Fight!"),
        "ch3_camp": ("Kuzeydeki eski maden kampına, savaştan kalanların sığınağına git (%s blok, %s).", "Go to the old mine camp in the north, the shelter of the war's survivors (%s blocks, %s)."),
        "ch3_emi": ("Yolu gözleyen kadınla konuş (%s blok, %s).", "Talk to the woman watching the road (%s blocks, %s)."),
        "ch3_records": ("Köyüne dön, Kage kayıp defterine baksın (%s blok, %s).", "Return to your village; the Kage will look in the ledger of the dead and missing (%s blocks, %s)."),
        "ch3_field": ("Kızıl Ova'ya git (%s blok, %s).", "Go to the Red Plain (%s blocks, %s)."),
        "ch3_night": ("Geceyi Kızıl Ova'da bekle (%s blok, %s).", "Wait for night on the Red Plain (%s blocks, %s)."),
        "ch3_back": ("Emi'ye dön (%s blok, %s).", "Return to Emi (%s blocks, %s)."),
        "ch4_cave": ("Sessiz Mağara'ya dön (%s blok, %s).", "Return to the Silent Cave (%s blocks, %s)."),
        "ch4_mirror": ("Kırık aynaya dokun (%s blok, %s).", "Touch the broken mirror (%s blocks, %s)."),
        "ch4_emi": ("Mektubu Emi'ye götür (%s blok, %s).", "Take the letter to Emi (%s blocks, %s)."),
        "y_spar": ("Akari'yle idman yap.", "Spar with Akari."),
        "y_road": ("Haberciyle köy yoluna çık (%s blok, %s).", "Take the village road with the messenger (%s blocks, %s)."),
        "y_clues": ("Evin içinde ne olduğunu anla: üç iz (%s blok, %s).", "Find out what happened in the house: three clues (%s blocks, %s)."),
        "y_shore": ("Kıyıya koş! (%s blok, %s)", "Run to the shore! (%s blocks, %s)"),
        "y_vial": ("Masadaki şeye bak (%s blok, %s).", "Look at the thing on the desk (%s blocks, %s)."),
        "y_valley": ("Tōru'yla vadiden sınıra git (%s blok, %s).", "Go to the border through the valley with Tōru (%s blocks, %s)."),
        "y_cell": ("Son hücreye bak (%s blok, %s).", "Look into the last cell (%s blocks, %s)."),
        "y_hawks": ("Beş dosyayı beş kürsüye dağıt (%s blok, %s).", "Lay the five files on the five lecterns (%s blocks, %s)."),
        "y_roll": ("Haberci kulesinde ruloyu değiştir (%s blok, %s).", "Swap the scroll in the messenger tower (%s blocks, %s)."),
        "y_pier": ("Köprünün ayağına mühür koy (%s blok, %s).", "Set a tag on the bridge's pier (%s blocks, %s)."),
        "y_bodies": ("Ölülerin ceplerine bak (%s blok, %s).", "Search the pockets of the dead (%s blocks, %s)."),
        "ch4_done": ("Dinlen. Gece seni bulacak.", "Rest. The night will find you."),
    })
    EXTRA.update({
        "who.wit_leaf": ("Bekçi Sōsuke", "Sōsuke the Keeper"), "who.wit_sand": ("Yuzuki", "Yuzuki"), "who.wit_mist": ("Isaribi", "Isaribi"),
        "who.wit_cloud": ("Gōra", "Gōra"), "who.wit_stone": ("Usta Genta", "Genta the Builder"), "who.mio": ("Mio", "Mio"),
        "who.robber": ("Mezar Soyguncusu", "Grave Robber"), "who.bandit": ("Kum Haydudu", "Sand Bandit"), "who.pirate": ("Sis Korsanı", "Mist Pirate"),
        "who.raider": ("Dağ Haydudu", "Mountain Raider"), "who.guard": ("Nöbetçi", "Sentry"), "who.saboteur": ("Sabotajcı", "Saboteur"),
        "who.emi": ("Emi", "Emi"), "who.nanami": ("Nanami", "Nanami"), "who.kenji": ("Mezarcı Kenji", "Kenji the Gravedigger"),
        "who.shiro": ("Shiro", "Shiro"), "who.looter": ("Yağmacı", "Looter"), "who.labguard": ("Ada Muhafızı", "Island Guard"),
        "who.akari": ("Akari", "Akari"), "who.sayo": ("Sayo", "Sayo"), "who.toru": ("Tōru Minase", "Tōru Minase"),
        "who.oldkage": ("Hokage (savaştan önce)", "Hokage (before the war)"), "who.hunter": ("Maskeli Avcı", "Masked Hunter"),
        "map.goal": ("Hikayenin seni beklediği yer", "Where the story waits for you"),
        "found": ("Bulundu: %s/%s", "Found: %s/%s"),
        "spawns_on": ("Mühür çatladı: düşman ninjalar artık bu dünyada doğuyor.", "The seal has cracked: hostile shinobi now spawn in this world."),
        "y.fog": ("Sis seni geri çeviriyor. Bu anının dışı yok.", "The mist turns you back. There is nothing beyond this memory."),
        "y.cell": ("Denek 14: öldü", "Subject 14: dead"),
    })
