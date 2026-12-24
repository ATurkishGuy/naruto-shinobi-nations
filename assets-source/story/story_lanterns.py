"""The interlude "Kırk İki Fener" (HIKAYE_ARA_BOLUM.md), stage "ch3b": between chapters 3 and 4, without a number of its
own, so saved chapter numbers stay true. Also the small scenes in chapters 0-6 that lead to it or remember it.

The player still knows nothing here: every line must be true both for one who doesn't know and, read again after
chapter 4, for one who does. Nobody recognises him; the Whisper only slips.
"if:<condition>><action>" runs an action only when the condition holds (StoryQuest).
"""


def add(scene, L, C, OBJECTIVES, EXTRA):
    N, W, Y, H, AK, KE, P = "narrator", "whisper", "you", "hana", "akari_ghost", "kenji", "pupil"
    I, U, T, R = "iwao", "yui", "tatsuo", "renzo"

    # ================================================================== chapter 0: whoever waited outside
    scene("ch0_camp", [
        L(N, "Mağaranın ağzından birkaç adım ötede, kayanın dibinde sönmüş bir ocak. Külü kalın; bir gecenin külü değil.",
          "A few steps from the cave's mouth, at the foot of the rock, a dead campfire. The ash is thick; not the ash of one night."),
        L(N, "Kayaya bıçakla çizikler atılmış. Yan yana, dümdüz. Hana saymaya başlıyor, sonra bırakıyor.", "Marks have been cut into the rock with a knife. Side by side, perfectly straight. Hana starts to count them, then gives up."),
        L(H, "O adam burada yaşamış. Bunca zaman. Mağaraya bakarak.", "That man lived here. All this time. Looking at the cave."),
        L(W, "Deli işte. Boş ver onu.", "A madman. Forget him."),
    ], music="cave", do=["build:cave_camp", "sound:breath"], choices=[
        C("sit", "Onun oturduğu taşa otur, baktığı yere bak.", "Sit on the stone he sat on. Look where he looked.", next="ch0_camp_sit", do=["flag:saw_marks"], remember=True),
        C("ash", "Külü dağıt, üstünü toprakla ört.", "Scatter the ash and cover it with earth.", next="ch0_camp_ash", do=["flag:saw_marks"], remember=True),
        C("go", "\"Gidelim buradan.\"", "\"Let's get away from here.\"", next="ch0_end", remember=True),
    ])
    scene("ch0_camp_sit", [
        L(N, "Oturuyorsun. Buradan yalnızca mağaranın ağzı görünüyor. Başka hiçbir şey. Ne yol, ne gökyüzü.", "You sit. From here you can see only the mouth of the cave. Nothing else. No road, no sky."),
        L(Y, "Kaçayım diye beklememiş. Çıkayım diye beklemiş.", "He wasn't waiting in case I ran. He was waiting for me to come out.", key="you_1"),
        L(W, "İkisi aynı şey.", "It's the same thing."),
    ], music="cave", next="ch0_end")
    scene("ch0_camp_ash", [
        L(N, "Külün altından yarım kalmış bir ekmek çıkıyor. İkiye bölünmüş. Öbür yarısı mağaraya bakan taşın üstünde, kuşlar didiklemiş.",
          "Under the ash lies half a loaf. It was broken in two. The other half is on the stone facing the cave, pecked by birds."),
        L(H, "...Kime ayırmış onu?", "...Who was he saving that for?"),
        L(W, "Kuşlara.", "The birds."),
    ], music="cave", next="ch0_end")

    # ================================================================== chapter 1: on the road
    scene("ch1_kunai", [
        L(N, "Yolda fark ediyorsun: avucunda bir kunai var. Yanağını sıyıran kunai. Ne zaman aldığını hatırlamıyorsun.",
          "On the road you notice it: there is a kunai in your palm. The one that grazed your cheek. You don't remember picking it up."),
        L(N, "Sapına eski bir bez sarılmış. Bez defalarca yıkanmış, kenarları özenle dikilmiş. Birinin yıllarca baktığı bir şey bu.",
          "An old cloth is wound around the grip. It has been washed many times, its edges carefully stitched. Someone looked after this for years."),
        L(H, "O adamın mı? İnsan böyle bir şeyi fırlatmaz, %name%. Çok çaresiz değilse.", "Is it that man's? You don't throw a thing like this, %name%. Not unless you're desperate."),
        L(W, "At onu.", "Throw it away."),
    ], music="explore", choices=[
        C("keep", "Bir gün sahibine veririm.", "I'll give it back to its owner one day.", next="ch1_kunai_keep", do=["flag:raijin_blade"], remember=True, cond="noflag:raijin_killed"),
        C("grave", "Artık sahibi yok. Yolun kenarına, dik saplayayım.", "It has no owner now. I'll stand it in the ground by the road.", next="ch1_kunai_grave", do=["light:1"], remember=True, cond="flag:raijin_killed"),
        C("throw", "Çalıların arasına fırlat.", "Toss it into the bushes.", next="ch1_kunai_throw", remember=True),
    ])
    scene("ch1_kunai_keep", [
        L(N, "Kunaiyi beze sarıp kuşağına sokuyorsun. Ağırlığı tanıdık geliyor. Belki bütün kunailer aynıdır.",
          "You wrap the kunai in its cloth and tuck it into your belt. Its weight feels familiar. Maybe all kunai are the same."),
    ], music="explore", after=["sound:bell", "if:seen:ch1_crossroads>goal:wait|700|ch1_cart"])
    scene("ch1_kunai_grave", [
        L(N, "Hana bir şey söylemeden yanına iki taş diziyor. Rüzgâr bezin ucunu oynatıyor.", "Without a word Hana sets two stones beside it. The wind stirs the end of the cloth."),
        L(W, "Ona mezar yaptın. Herkese yapmazsın.", "You made him a grave. You don't do that for everyone."),
    ], music="grief", after=["sound:bell", "if:seen:ch1_crossroads>goal:wait|700|ch1_cart"])
    scene("ch1_kunai_throw", [
        L(N, "Kunai yaprakların arasında kayboluyor. Birkaç adım sonra dönüp bakıyorsun. Neden baktığını bilmiyorsun.",
          "The kunai vanishes among the leaves. A few steps on, you look back. You don't know why."),
    ], music="explore", after=["if:seen:ch1_crossroads>goal:wait|700|ch1_cart"])

    scene("ch1_cart", [
        L(N, "Yolun ortasında yan yatmış bir araba. Tekerleği kırılmış. Saçı erken ağarmış bir adam yanına çömelmiş, tekerleğe değil yola bakıyor.",
          "A cart lies on its side in the middle of the road, one wheel broken. A man gone grey too early squats beside it, looking not at the wheel but at the road."),
        L(T, "Geçin, geçin. Acelem yok. Yedi aydır yoldayım; bir gün eksik, bir gün fazla.", "Go on past. I'm in no hurry. Seven months I've been on the road; a day more, a day less."),
        L(T, "Tatsuo derler. Sis'tenim. Kardeşim savaştan dönmedi. Köy köy sorup duruyorum: gemiciydi, cebinde hep deniz kabuğu taşırdı. Gören var mı?",
          "They call me Tatsuo. I'm from the Mist. My brother never came home from the war. I ask in village after village: he was a sailor, he always had seashells in his pocket. Has anyone seen him?"),
        L(H, "Ben çok yaralı gördüm. Kabuk taşıyan birini hatırlamıyorum. Üzgünüm.", "I've seen many wounded. I don't remember one with shells. I'm sorry."),
        L(W, "Yedi ay. İnsanlar ne tuhaf. Gelmeyecek birini beklerler.", "Seven months. How strange people are. They wait for someone who isn't coming."),
    ], music="explore", do=["npc:tatsuo|SAZANAMI_HOZUKI|here|who.tatsuo|still|"], choices=[
        C("fix", "Kolları sıva, tekerleği birlikte onarın.", "Roll up your sleeves and mend the wheel with him.", next="ch1_cart_fix", do=["light:1", "flag:cart_fixed"], remember=True),
        C("ask", "\"Bulursan ne yapacaksın?\"", "\"What will you do when you find him?\"", next="ch1_cart_ask", remember=True),
        C("pass", "Yoluna devam et.", "Walk on.", next="ch1_cart_pass", remember=True),
    ])
    scene("ch1_cart_fix", [
        L(N, "Tekerlek yerine oturana kadar güneş bir karış kayıyor. Ellerin nereye çivi çakılacağını biliyor. Bir evi, bir bahçe kapısını onarmış eller.",
          "By the time the wheel sits right the sun has moved a hand's breadth. Your hands know where the nail goes. Hands that have mended a house, a garden gate."),
        L(T, "Sağ ol. Bizim köyde borç denize yazılır derler: silinir ama tuzu kalır. Unutmam.", "Thank you. In my village they say a debt is written on the sea: it washes away but the salt stays. I won't forget."),
    ], music="home", after=["gone:tatsuo", "sound:wood"])
    scene("ch1_cart_ask", [
        L(T, "Eve götürürüm. Ölüsünü de olsa. ...Annem kapıyı hâlâ kilitlemiyor.", "Take him home. Even if it's only his body. ...My mother still won't lock the door."),
        L(N, "Hana kolunu tutup seni usulca çekiyor. Adam çoktan yeniden yola bakmaya başlamış.", "Hana takes your arm and gently draws you on. The man has already gone back to watching the road."),
    ], music="grief", after=["gone:tatsuo"])
    scene("ch1_cart_pass", [
        L(N, "Arkandan bir şey söylemiyor. Yolun kıvrımında dönüp baktığında hâlâ aynı yerde oturuyor.", "He says nothing after you. When you look back from the bend, he is still sitting in the same place."),
    ], music="explore", after=["gone:tatsuo"])

    # ================================================================== chapter 3: the gravedigger's second shovel
    scene("ch3_spade", [
        L(N, "Kenji yığının kenarındaki çukuru kazmayı sürdürüyor. Toprağın üstünde ikinci bir kürek duruyor; sapı temiz, kimse kullanmamış.",
          "Kenji goes on digging the pit at the mound's edge. A second shovel lies on the earth; its handle is clean, no one has used it."),
        L(KE, "Yağmur bazen bir şey çıkarıyor. Bir el, bir çizme. Kırk iki dedim ama ova saymayı bilmez.", "Sometimes the rain brings something up. A hand, a boot. I said forty-two, but the plain can't count."),
        L(KE, "O küreği barıştan sonra aldım. Biri gelir de yardım eder diye. ...Sen otur, dinlen.", "I bought that shovel after the peace. In case someone came to help. ...You sit. Rest."),
    ], music="grief", choices=[
        C("dig", "Küreği al.", "Take up the shovel.", next="ch3_spade_dig", do=["light:1", "flag:dug_grave"], remember=True),
        C("why", "\"Neden sen? Neden hâlâ buradasın?\"", "\"Why you? Why are you still here?\"", next="ch3_spade_why", remember=True),
        C("sit", "Otur ve ovaya bak.", "Sit down and look at the plain.", next="ch3_spade_sit", remember=True),
    ])
    night = ["goal:night|ch3_shiro|field|30", "objective:ch3_night"]
    scene("ch3_spade_dig", [
        L(N, "Yan yana kazıyorsunuz. Toprak yumuşak. Kenji konuşmuyor, sen de konuşmuyorsun. Avucun su topluyor; bırakmıyorsun.",
          "You dig side by side. The earth is soft. Kenji doesn't talk and neither do you. Your palm blisters; you don't let go."),
        L(KE, "Sen bu işi yapmışsın. Çoğu insan hızlı kazar, bir an önce bitsin diye. Sen kenarlarını düzeltiyorsun.",
          "You've done this before. Most people dig fast, to have it over with. You straighten the edges."),
        L(W, "Bir kere de bizim için... Neyse. Geç oldu.", "If only once, for us... Never mind. It's late.", key="you_slip"),
    ], music="grief", after=["sound:wood"] + night)
    scene("ch3_spade_why", [
        L(KE, "Beş yıl boyunca siper kazdım. Hangi köy para verdiyse ona. Sonra bir gün baktım, siperle mezar aynı kürekle kazılıyor.",
          "For five years I dug trenches. For whichever village paid. Then one day I saw it: a trench and a grave are dug with the same shovel."),
        L(KE, "İkisinin arasındaki fark, sonunda başında kimin durduğu. Ben duruyorum.", "The only difference is who stands by it at the end. I stand by it."),
    ], music="grief", after=night)
    scene("ch3_spade_sit", [
        L(N, "Bulut çekilince ova bir an gerçekten kızarıyor. Kürek sesi. Rüzgâr. Uzakta bir karga.", "When the cloud moves off, the plain turns truly red for a moment. The sound of the shovel. Wind. A crow, far off."),
        L(N, "Burada daha önce oturmuş gibisin. Aynı taşın üstünde değil belki. Ama aynı sessizlikte.", "It's as if you've sat here before. Not on this very stone, perhaps. But in this very silence."),
    ], music="grief", after=night)

    # ================================================================== the interlude: forty-two lanterns
    go = ["stage:ch3b", "gone:emi", "gone:nanami", "goal:reach|vigil|11|ch3b_kenji", "objective:ch3b_go"]
    scene("ch3b_begin", [
        L(N, "ARA BÖLÜM: KIRK İKİ FENER.", "INTERLUDE: FORTY-TWO LANTERNS."),
        L(N, "Kampın çıkışında dizlerin boşalıyor. Hana seni yolun kenarındaki taşa oturtup kolunu sarıyor. Sargı ancak üçüncü katta beyaz kalıyor.",
          "At the edge of the camp your knees give way. Hana sits you down on the stone by the road and binds your arm. Only at the third layer does the bandage stay white."),
        L(H, "Bu kolla dağ yolu yürünmez. Bir gece, %name%. Bir gece otur, sabah nereye istersen gideriz.", "You can't walk a mountain road with that arm. One night, %name%. Sit still for one night, and in the morning we'll go wherever you like."),
        L(N, "Aşağıdan biri koşarak geliyor. Alnında genin bandı, nefesi kesilmiş: Kenta.", "Someone comes running up from below. A genin's headband, out of breath: Kenta."),
        L(P, "Sizi buldum! Kenji Amca yolladı. Yas yılı doldu ya, bu gece fener gecesi. Beş köyden birden geliyorlar, hepsi aynı ovaya! Amca tek başına!",
          "Found you! Uncle Kenji sent me. The year of mourning is up, so tonight they light the lanterns. They're coming from all five villages, all to the same plain! And he's on his own!"),
        L(H, "Beş köy, aynı gece... Savaştan beri yan yana durmadılar.", "Five villages, the same night... They haven't stood side by side since the war."),
        L(W, "Git. Mağara bekler. Beklemeyi iyi bilir.", "Go. The cave can wait. It's good at waiting."),
    ], music="grief", do=["side:kenta|here", "sound:bell"], choices=[
        C("go", "\"Kenji'yi yalnız bırakmayalım.\"", "\"Let's not leave Kenji on his own.\"", do=["gone:kenta"] + go, remember=True),
        C("why", "\"Zor ayakta duruyorum. Neden ben?\"", "\"I can barely stand. Why me?\"", next="ch3b_why", remember=True),
    ])
    scene("ch3b_why", [
        L(P, "Çünkü o gün üç kişiye karşı durdunuz ve sonra bana bir şey sormadan iplerimi çözdünüz. Kenji Amca da onu söyledi: \"Sormadan çözen o adamı getir.\"",
          "Because that day you stood up to three of them and then untied me without asking a thing. That's what Uncle Kenji said too: \"Bring the one who unties first and asks later.\""),
        L(H, "Ağır yürürüz. Ben de zaten oradakilere bakmak isterim.", "We'll walk slowly. I'd like to look after the people there anyway."),
    ], music="grief", after=["gone:kenta"] + go)

    scene("ch3b_kenji", [
        L(N, "Kızıl Ova'da, yığının arkasındaki düzlükte kazıklar. Sıra sıra. Hepsinin tepesi boş. Kenji sonuncusunu küreğin tersiyle toprağa vuruyor.",
          "On the Red Plain, on the flat ground behind the mound, there are posts. Row after row. The top of every one is bare. Kenji drives in the last with the back of his shovel."),
        L(KE, "Geldin demek. Kırk iki kişi, kırk iki kazık. Gömerken hepsine bir numara verdim. Üstlerinden çıkan ufak tefeği de numarasıyla bir kutuya koydum.",
          "So you came. Forty-two people, forty-two posts. I gave each a number when I buried them. And I put the small things I found on them in a box, numbered the same."),
        L(KE, "Bir düğme, bir kaşık, yarım bir tarak. Dedim ki biri kaşığı tanır. Kaşığı tanıyan ölüsünü de tanır.", "A button, a spoon, half a comb. I thought: someone will know the spoon. And whoever knows the spoon will know their dead."),
        L(KE, "Kutu dün gece gitti.", "The box went last night."),
        L(P, "Renzo diye biri var. Yağmacılardan mal alıyor. Çadırı ovanın doğusunda, izini ben sürdüm! ...İçeri giremedim ama. Dört adamı var.",
          "There's a man called Renzo. He buys from the looters. His tent is east of the plain, I tracked him myself! ...I couldn't go in, though. He has four men."),
        L(KE, "Hava kararınca gelecekler. O kutu olmazsa yine boş toprağa bakıp dönecekler.", "They'll be here by dark. Without that box they'll look at bare earth again and go home."),
        L(W, "Kaşık, düğme, tarak. Ne çok şey taşıyor insanlar ceplerinde. Değil mi?", "Spoons, buttons, combs. What a lot people carry in their pockets. Don't they?"),
    ], music="grief", do=["npc:kenji|GENZAN_IWAGANE|vigil_kenji|who.kenji|still|", "side:kenta|vigil_kenta"], choices=[
        C("sneak", "\"Kimse görmeden alıp gelirim.\"", "\"I'll fetch it before anyone sees me.\"", remember=True,
          do=["guards:peddler|ROGUE_NINJA|vigil_camp|4", "goal:sneak|vigil_camp|3|peddler|ch3b_box|ch3b_caught", "objective:ch3b_sneak"]),
        C("talk", "\"Önce o adamla konuşacağım.\"", "\"I'll talk to the man first.\"", remember=True,
          do=["npc:renzo|HOZAN_FUMA|vigil_camp|who.renzo|still|", "goal:reach|vigil_camp|5|ch3b_renzo", "objective:ch3b_renzo"]),
    ])
    back = ["goal:reach|vigil|11|ch3b_sort", "objective:ch3b_back"]
    scene("ch3b_caught", [
        L("looter", "Çadırda biri var! Yakalayın!", "There's someone at the tent! Get them!"),
        L(N, "Çadırın içinden ince bir ses geliyor: \"Baba?\"", "From inside the tent comes a small voice: \"Dad?\""),
    ], music="tension", do=["sound:wood"], after=["hostile:peddler", "goal:clear|peddler|ch3b_box", "objective:fight"])
    scene("ch3b_box", [
        L(N, "Kutu çadırın dibinde, kapağı aralık. Yanındaki battaniyenin altında üç çocuk var. En küçüğü uyuyor. Öbür ikisi uyuyormuş gibi yapıyor.",
          "The box is at the back of the tent, its lid ajar. Under the blanket beside it are three children. The smallest is asleep. The other two are pretending to be."),
        L(N, "Yüzükler ayrı bir beze sarılmış. Altın. Bezin yanında yarım somun ekmek; dörde bölünmüş, en küçük parça ayrılmış.",
          "The rings are wrapped in a cloth of their own. Gold. Beside it half a loaf of bread, cut in four, the smallest piece set apart."),
        L(W, "Al işte. Senin değil, onların da değil.", "Take them. They aren't yours. They aren't theirs either."),
    ], music="grief", choices=[
        C("take", "Yüzükleri de al. Bekleyenleri var.", "Take the rings too. Someone is waiting for them.", do=["gone:peddler", "gone:renzo", "flag:rings_taken"] + back, remember=True),
        C("leave", "Yalnız kutuyu al. Yüzükleri bırak.", "Take only the box. Leave the rings.", do=["gone:peddler", "gone:renzo", "flag:rings_left"] + back, remember=True),
    ])
    scene("ch3b_renzo", [
        L(N, "Çadırın önünde bir adam bıçağını biliyor. Bir bacağı dizinden aşağı tahta. Alnındaki bandın yerinde soluk bir iz var.",
          "A man sits before the tent, whetting a knife. One leg is wood below the knee. On his brow, a pale mark where a headband used to be."),
        L(R, "Satmak mı, almak mı?", "Selling or buying?"),
        L(Y, "Bir kutu arıyorum. İçinde numaralı ufak tefek eşyalar var.", "I'm looking for a box. Small things in it, all numbered."),
        L(R, "O kutuda altın da var. Yüzükler. Gerisini bedava veririm. Öyle bakma bana. Kum beni bu bacakla kapıya koydu. Üç çocuğa madalya yedirilmiyor.",
          "There's gold in that box too. Rings. The rest you can have for nothing. Don't look at me like that. The Sand showed me the door with this leg. You can't feed three children on a medal."),
        L(R, "Ölüler aç kalmıyor. Benimkiler kalıyor.", "The dead don't go hungry. Mine do."),
    ], music="tension", choices=[
        C("dig", "\"Kenji'nin ikinci bir küreği var. Tutacak eli yok. Gel, iş var.\"", "\"Kenji has a second shovel and no one to hold it. Come. There's work.\"", next="ch3b_renzo_dig", cond="flag:dug_grave",
          do=["light:1", "flag:renzo_digs"], remember=True),
        C("split", "\"Yüzükler sende kalsın. Kutuyu ver.\"", "\"Keep the rings. Give me the box.\"", next="ch3b_renzo_split", do=["flag:rings_left"], remember=True),
        C("all", "\"Hepsini vereceksin. O yüzüklerin sahibi var.\"", "\"You'll give me all of it. Those rings belong to someone.\"", next="ch3b_renzo_all", remember=True),
    ])
    scene("ch3b_renzo_dig", [
        L(R, "Mezarcılık mı? Bu bacakla mı?", "Gravedigging? With this leg?"),
        L(Y, "Bu sabah ben kazdım. Ayakta duruyorsan oluyor.", "I dug there myself. If you can stand, you can do it."),
        L(N, "Renzo uzun süre bıçağına bakıyor. Sonra kutuyu, üstüne de yüzükleri uzatıyor. Çadıra dönüp sesleniyor: \"Kalkın. Taşınıyoruz.\"",
          "Renzo looks at his knife for a long time. Then he holds out the box, and the rings on top of it. He turns and calls into the tent: \"Up. We're moving.\""),
    ], music="home", after=["gone:renzo", "sound:bell"] + back)
    scene("ch3b_renzo_split", [
        L(R, "...Azarlamayacak mısın?", "...You're not going to scold me?"),
        L(N, "Kutuyu veriyor. Kapağı kapatırken eli bir an duruyor; sanki içindekilere bir şey söyleyecekmiş gibi.", "He hands over the box. As he closes the lid his hand stops for a moment, as if he meant to say something to what's inside."),
    ], music="grief", after=["gone:renzo"] + back)
    scene("ch3b_renzo_all", [
        L(R, "Var tabii. Hepsinin sahibi var. Gelip alan yok ama. Çocuklar, içeri girin!", "Of course they do. They all belong to someone. It's just that no one comes. Children, get inside!"),
    ], music="tension", do=["flag:rings_taken"], after=["wave:looter|ROGUE_NINJA|3|3||who.looter", "goal:clear|looter|ch3b_renzo_down", "objective:fight"])
    scene("ch3b_renzo_down", [
        L(N, "Renzo bıçağını kaldırmadı bile. Kutuyu ve yüzükleri taşın üstüne koyup çadırın önüne oturuyor.", "Renzo never even raised his knife. He sets the box and the rings on a stone and sits down before the tent."),
        L(R, "Al. Bu gece ne yiyeceğimizi de sen söyle bari.", "Take it. And while you're at it, tell me what we eat tonight."),
        L(N, "Cevabın yok.", "You have no answer."),
    ], music="grief", after=["gone:renzo"] + back)

    scene("ch3b_sort", [
        L(N, "Kenji kutuyu iki eliyle alıyor. Kapağı açıp numaraları tek tek sayıyor. Dudakları kıpırdıyor.", "Kenji takes the box in both hands. He opens the lid and counts the numbers one by one. His lips move."),
        L(KE, "Otuz dokuz, kırk, kırk bir... Tamam. Yalnız on yedinin yeri boş. O hep boştu. Kâğıdına öyle yazdım: \"Cebi boş.\"",
          "Thirty-nine, forty, forty-one... All here. Only seventeen's place is empty. It always was. That's what I wrote on its slip: \"Pocket empty.\""),
        L(P, "Kenji Amca... İçinde bir düdük var mı? Kırmızı ipli?", "Uncle Kenji... is there a whistle in there? On a red string?"),
        L(N, "Kenji cevap vermiyor. Sekiz numaralı keseyi çıkarıp Kenta'nın avucuna koyuyor. Kırmızı ipin ucunda teneke bir düdük.",
          "Kenji doesn't answer. He takes out pouch number eight and lays it in Kenta's palm. On the end of a red string, a tin whistle."),
        L(N, "Kenta düdüğe bakıyor. Üflemiyor. Cebine koyuyor, sonra çıkarıp boynuna asıyor.", "Kenta looks at the whistle. He doesn't blow it. He puts it in his pocket, then takes it out again and hangs it round his neck."),
        L(P, "Abim. Sekiz numara abim. Adı Haruto.", "My brother. Number eight is my brother. His name is Haruto."),
        L(KE, "Haruto. Yazdım, evlat. ...Hava kararıyor. Geliyorlar.", "Haruto. I've written it down, lad. ...It's getting dark. They're coming."),
    ], music="grief", after=["sound:bell", "goal:night|ch3b_arrive|vigil|28", "objective:ch3b_night"])

    WIT = {"leaf": ("LEAF_GENIN", "w1"), "sand": ("MATSURI", "w2"), "mist": ("FUGUKI_SUIKAZAN", "w3"), "cloud": ("KARUI", "w4"), "stone": ("ROSHI", "w5")}
    scene("ch3b_arrive", [
        L(N, "Ovanın beş ucundan beş sıra ışık geliyor. Kimse konuşmuyor. Sıralar kazıklara kırk adım kala duruyor.", "From five ends of the plain come five lines of light. No one speaks. Forty paces from the posts the lines stop."),
        L(N, "Beş köy birbirine bakıyor. Hiçbiri ilk adımı atmıyor.", "Five villages look at one another. None takes the first step."),
        L(KE, "Ellerim titriyor. Kutuyu sen tut, evlat. Üç kişi öne çıktı bile. Dinle onları. Ne taşıdığını söylerler; sen de verirsin.",
          "My hands are shaking. You hold the box, lad. Three have stepped forward already. Listen to them. They'll tell you what he carried, and you'll give it to them."),
        L(N, "(Kalabalığın içinde tanıdık yüzler olabilir. Yolda yardım ettiklerin de geldi; istersen onlarla konuş.)", "(There may be faces you know in the crowd. Those you helped on the road have come too; talk to them if you like.)"),
    ], music="memory", do=["sound:bell", "npc:iwao|EBIZO|vigil_1|who.iwao|still|", "npc:yui|HOTARU|vigil_2|who.yui|still|", "npc:tatsuo|SAZANAMI_HOZUKI|vigil_3|who.tatsuo|still|"]
        + [f"if:flag:wit_done_{v}>npc:wit_{v}|{var}|vigil_{at}|who.{'mio' if v == 'cloud' else 'wit_' + v}|still|ch3b_w_{v}" for v, (var, at) in WIT.items()],
        after=["goal:reach|vigil_1|4|ch3b_m1", "objective:ch3b_give"])

    # who came because the player once helped (chapter 2's witnesses); a word each, only if asked
    scene("ch3b_w_leaf", [
        L("wit_leaf", "O gece mezarı bekleyen sendin. Bu gece de buradasın. Çiçek getirdim; adsız mezara gelen çiçeklerden. Bu baharkini ben diktim.",
          "You were the one who watched the grave that night. And tonight you're here too. I've brought flowers, the kind that used to come to the nameless grave. This spring I planted them myself."),
        L("wit_leaf", "Kim getiriyordu, bilmiyorum. Ama biri unutmuşsa ben unutmayayım dedim.", "I don't know who used to bring them. But if someone has forgotten, I thought, then let me not forget."),
    ], music="grief", after=["talk:wit_leaf|"])
    scene("ch3b_w_sand", [
        L(N, "Yuzuki'nin yanında tahta bir çocuk duruyor. Kuklanın elinde küçük bir fener var.", "Beside Yuzuki stands a wooden child. The puppet holds a little lantern."),
        L("wit_sand", "Babamın bir mezarı yok; atölyenin külleri rüzgârla gitti. Dedim ki burada adı olmayan birinin feneri, onun da feneri olsun.",
          "My father has no grave; the workshop's ashes went with the wind. I thought: let the lantern of someone here without a name be his lantern too."),
    ], music="grief", after=["talk:wit_sand|"])
    scene("ch3b_w_mist", [
        L("wit_mist", "Olta getirmedim bu sefer. Ryūsei'ninkini yakmaya geldim. Burada yatmıyor, biliyorum. Ama deniz fener tutmaz.",
          "I didn't bring the rod this time. I came to light one for Ryūsei. He doesn't lie here, I know. But the sea won't hold a lantern."),
        L(N, "Bakışı eline kayıyor. Sanki elinin yeniden kalkmasını, iki parmağın alna gitmesini bekliyor. Elin yanında duruyor.", "His eyes drift to your hand. As if he's waiting for it to rise again, two fingers to the brow. Your hand stays at your side."),
    ], music="grief", after=["talk:wit_mist|"])
    scene("ch3b_w_cloud", [
        L("mio", "Babamı bırakmadılar. Ben de onun yerine geldim. ...\"Onun yerine\" dedim. Altı yıldır ilk kez böyle bir şey söylüyorum.",
          "They wouldn't let my father out. So I came in his place. ...\"In his place.\" It's the first time in six years I've said a thing like that."),
        L("mio", "Kimseye söyleme.", "Don't tell anyone."),
    ], music="grief", after=["talk:wit_cloud|"])
    scene("ch3b_w_stone", [
        L("wit_stone", "Şu kazıklara bak. On üçü eğri. Kenji'ye söylemedim. ...Sabah ikimiz düzeltiriz, ha? Sen taşları tanıyordun, tahtayı da tanırsın.",
          "Look at those posts. Thirteen of them are crooked. I haven't told Kenji. ...We'll straighten them in the morning, you and I, eh? You knew stone; you'll know wood."),
    ], music="grief", after=["talk:wit_stone|"])

    ITEMS = {"spoon": ("Küçük tahta kaşık. Sapında yarım kalmış bir güneş.", "A small wooden spoon. On its handle, a half-carved sun."),
             "comb": ("Yarım bir tarak. Kırık yeri aşınmış.", "Half a comb. The broken edge is worn smooth."),
             "shells": ("İçi deniz kabuğu dolu bir tütün kesesi.", "A tobacco pouch full of seashells.")}

    def ask(sid, who, lines, right, no, music="grief", after_ok=None):
        scene(sid, lines, music=music, choices=[C(k, *ITEMS[k], next=sid + ("_yes" if k == right else "_no"), remember=k == right) for k in ITEMS])
        scene(sid + "_no", [L(who, *no), L(N, "Yavaşça kutuya geri koyuyorsun. Bir başkası bunu bekliyor.", "You put it gently back in the box. Someone else is waiting for this one.")], music=music, next=sid)

    ask("ch3b_m1", I, [
        L(I, "Iwao. Taş'tan. Marangozum. Oğlum da öyleydi. Bizim sokakta doğan her çocuğa bir tane yapardı; ilk mamasını onunla yesin diye.",
          "Iwao. From the Stone. I'm a carpenter. So was my son. He made one for every child born on our street, for its first mouthful of food."),
        L(I, "Son mektubunda yazmıştı: \"Baba, siperin arkasındaki köyde bir bebek doğmuş. Ona da başladım.\"", "He wrote in his last letter: \"Father, a baby was born in the village behind the trench. I've started one for it too.\""),
    ], "spoon", ("Hayır. Bu onun işi değil. Onun eli olsa tanırım.", "No. That isn't his work. I'd know his hand."))
    scene("ch3b_m1_yes", [
        L(I, "Güneşin yarısını yapmış. Işınları eksik.", "He finished half the sun. The rays are missing."),
        L(N, "Yaşlı adam başparmağını yarım güneşin üstünde gezdiriyor. Bir daha. Bir daha.", "The old man runs his thumb over the half sun. Again. And again."),
        L(I, "Kaç numara? ...Beş. Adı Shōta. Yazın. Beş numaranın adı Shōta.", "What number? ...Five. His name is Shōta. Write it down. Number five's name is Shōta."),
    ], music="grief", after=["sound:bell", "goal:reach|vigil_2|4|ch3b_m2", "objective:ch3b_give"])
    ask("ch3b_m2", U, [
        L(N, "Kısacık saçlı bir kız. Bulut'un bandını boynuna bağlamış. Kollarını kavuşturmuş, kimseye bakmıyor.", "A girl with cropped hair, the Cloud's band tied round her neck. Her arms are folded; she looks at no one."),
        L(U, "Yui. İkizimdi. Son sabah kavga ettik. Saçma bir şey yüzünden. Elimdekini ikiye kırdım, \"al, yarısı senin olsun\" dedim. Güldü. Cebine koydu, gitti.",
          "Yui. She was my twin. We fought on the last morning. Over something stupid. I snapped what I was holding in two and said \"here, half of it's yours\". She laughed, put it in her pocket and went."),
        L(U, "O günden beri saçımı uzatmadım.", "I haven't let my hair grow since."),
    ], "comb", ("O değil.", "Not that."))
    scene("ch3b_m2_yes", [
        L(N, "Yui cebinden bir şey çıkarıyor. Öbür yarısı. İki kırık kenar birbirine sessizce oturuyor.", "Yui takes something out of her own pocket. The other half. The two broken edges slide together without a sound."),
        L(Y, "Kaç yaşındaydı?", "How old was she?", key="you_1"),
        L(U, "On altı. Ben on yedi oldum. O olmadı.", "Sixteen. I've turned seventeen. She hasn't."),
        L(N, "Fısıltı'nın bir şey söylemesini bekliyorsun. Söylemiyor. İlk kez bu kadar uzun susuyor.", "You wait for the Whisper to say something. It doesn't. It has never been silent this long."),
        L(U, "Yirmi üç numara. Adı Rei. ...Sağ olun.", "Number twenty-three. Her name is Rei. ...Thank you."),
        L(W, "...Kızın saçı uzasın artık.", "...That girl should let her hair grow."),
    ], music="memory", after=["sound:bell", "goal:reach|vigil_3|4|ch3b_m3", "objective:ch3b_give"])
    ask("ch3b_m3", T, [
        L(N, "Saçı erken ağarmış bir adam. Çamurlu bir araba bırakmış kalabalığın arkasında.", "A man gone grey too early. He has left a muddy cart behind the crowd."),
        L(T, "Yedi ay köy köy sordum. Meğer sormam gereken yer burasıymış. Kardeşim Nagi. Gemiciydi. \"Nereye düşersem düşeyim, deniz yanımda olsun\" derdi.",
          "Seven months I asked in village after village. And this is where I should have been asking. My brother, Nagi. He was a sailor. \"Wherever I fall,\" he used to say, \"let the sea be with me.\""),
    ], "shells", ("Yok, o denizden anlardı. Bu bir kara insanının.", "No, he was a man of the sea. That belongs to someone from the land."))
    emi = ["branch:flag:ch3_truth|ch3b_emi_truth|ch3b_emi_hope"]
    scene("ch3b_m3_yes", [
        L(N, "Tatsuo keseyi açmıyor. Kulağına götürüp sallıyor. Kabuklar birbirine değiyor; küçücük bir kıyı sesi.", "Tatsuo doesn't open the pouch. He holds it to his ear and shakes it. The shells touch; the sound of a very small shore."),
        L(T, "Otuz bir. Nagi. Annem artık kapıyı kilitleyebilir.", "Thirty-one. Nagi. My mother can lock the door now."),
    ], music="grief", after=["sound:bell", "branch:flag:cart_fixed|ch3b_m3_debt|ch3b_m3_go"])
    scene("ch3b_m3_debt", [
        L(T, "Tekerleği sen yaptın. O tekerlek olmasa bu gece burada olamazdım. Denize yazdım demiştim. Tuzu duruyor.", "You mended the wheel. Without it I wouldn't be here tonight. I told you, I wrote it on the sea. The salt is still there."),
    ], music="home", next="ch3b_m3_go")
    scene("ch3b_m3_go", [
        L(N, "Kutu elinde hafifliyor. Kalabalığın arasından bir kadın ve küçük bir kız öne çıkıyor. İkisini de tanıyorsun.", "The box is lighter in your hands. A woman and a little girl step out of the crowd. You know them both."),
    ], music="grief", do=["npc:emi|MEIHA_SUZUKAZE|vigil_emi|who.emi|still|", "npc:nanami|MOEGI_KAZAMATSURI|vigil_nanami|who.nanami|still|"],
        after=["goal:reach|vigil_emi|5|ch3b_emi", "objective:ch3b_emi"])
    scene("ch3b_emi", [
        L("emi", "Kampta duyduk. Herkes geliyordu.", "We heard at the camp. Everyone was coming."),
    ], music="grief", after=emi)
    scene("ch3b_emi_truth", [
        L("emi", "Bana gerçeği söyledin. \"Adsızların arasındadır\" dedin. Kırk ikisinden biri o. Hangisi olduğunu bilmesem de olur sandım.", "You told me the truth. \"He's among the nameless,\" you said. One of the forty-two. I thought I could do without knowing which."),
        L("emi", "Olmuyormuş.", "I can't."),
        L("nanami", "Hepsine selam verdim. Kırk iki kere. Biri babamdır diye.", "I said hello to all of them. Forty-two times. Because one of them is Dad."),
    ], music="grief", next="ch3b_shiro")
    scene("ch3b_emi_hope", [
        L("nanami", "Buradaki bütün adamlara baktım. Çok kalabalık. Babam belki kaybolmuştur, ben onu bulurum diye geldim.", "I looked at all the men here. There are so many. I thought maybe Dad got lost, and I'd come and find him."),
        L("emi", "Gelmek istedi. Hayır diyemedim. ...Sen \"aramaya devam edeceğim\" demiştin. Ben de umut ettim. Ama buraya ağlamayan birini arar gibi değil, bir kazık arar gibi geldim. Kendime kızıyorum.",
          "She wanted to come. I couldn't say no. ...You said you'd keep looking. So I hoped. But I didn't come here the way you come looking for a man. I came the way you come looking for a post. I'm angry with myself for it."),
    ], music="grief", next="ch3b_shiro")
    scene("ch3b_shiro", [
        L(N, "Kazıkların arasından biri yürüyor. Kılıcı yok. Sakalı kesilmiş, gözleri bu sefer dolu: Shiro.", "Someone walks out from among the posts. He has no sword. His beard is cut and this time there is someone behind his eyes: Shiro."),
        L("shiro", "Kenji'nin kâğıtlarını okudum. On yedi numara. Ovanın ortası, kayanın arkası. Ben o kayayı biliyorum. Sırtımı ona dayamıştım.",
          "I read Kenji's slips. Number seventeen. Middle of the plain, behind the rock. I know that rock. I had my back against it."),
        L("shiro", "Daiki o. On yedi numara Daiki.", "That's Daiki. Seventeen is Daiki."),
        L(N, "Emi'nin sesi çıkmıyor. Nanami parmaklarıyla sayıyor, kazıkları tek tek geçiyor ve on yedincinin önünde duruyor.", "Emi makes no sound. Nanami counts on her fingers, walks past the posts one by one and stops before the seventeenth."),
        L("emi", "Mektubu? Yanında mıydı?", "His letter? Was it on him?"),
        L(KE, "Cebi açıktı, kızım. Boştu. Temizlik ekibinden biri almış olmalı. Ertesi sabah o adam da yoktu.", "His pocket was open, my dear. It was empty. Someone on the clean-up team must have taken it. The next morning that man was gone too."),
        L("emi", "Kim aldıysa umarım okumuştur. Umarım her gece okuyordur.", "Whoever took it, I hope he read it. I hope he reads it every night."),
        L(N, "Kolundaki mühür yanıyor. Sargının altından yeni bir sıcaklık yayılıyor.", "The seal on your arm burns. A new warmth spreads under the bandage."),
    ], music="grief", do=["npc:shiro|DAIGO_ARASHIBA|vigil_shiro|who.shiro|still|", "sound:heartbeat"], choices=[
        C("find", "\"O adamı bulacağım, Emi. Söz.\"", "\"I'll find that man, Emi. I promise.\"", next="ch3b_shiro_find", do=["flag:emi_promise"], remember=True),
        C("shame", "\"Belki geri getirecek yüzü yoktu.\"", "\"Maybe he couldn't face bringing it back.\"", next="ch3b_shiro_shame", do=["flag:emi_pocket"], remember=True),
        C("quiet", "(Bir şey söyleme.)", "(Say nothing.)", next="ch3b_quarrel", do=["flag:emi_pocket"], remember=True),
    ])
    scene("ch3b_shiro_find", [
        L("emi", "Bulursan ona kızma. Sadece mektubu iste.", "If you find him, don't be angry with him. Just ask for the letter."),
        L(W, "Söz verdin. Sen söz verince hep böyle mi bakarsın insanların yüzüne?", "You made a promise. Do you always look people in the face like that when you promise?"),
    ], music="grief", next="ch3b_quarrel")
    scene("ch3b_shiro_shame", [
        L("emi", "Yüzü yoksa kapının önüne bırakır. Taşın üstüne. Ben görmemiş gibi yaparım.", "Then let him leave it at the door. On the stone. I'll pretend I didn't see."),
        L(W, "Ne iyi kadın. ...Senin yerinde olsam ona fazla bakmazdım.", "Such a good woman. ...If I were you I wouldn't look at her too long."),
    ], music="grief", next="ch3b_quarrel")

    scene("ch3b_quarrel", [
        L(N, "Bir haykırış. Kalabalığın ortasında yaşlı bir Bulut ninjası, Kum'dan gelen bir gencin belindeki kılıcı gösteriyor.", "A shout. In the middle of the crowd an old shinobi of the Cloud points at the sword on a young man from the Sand."),
        L("hothead", "O kabza! O kabzayı tanıyorum! Oğlumun sırtından onu çıkardım ben!", "That hilt! I know that hilt! I pulled it out of my son's back!"),
        L(N, "Bir kılıç kınından çıkıyor. Sonra ikinci. Sonra sayamıyorsun. Beş yıllık savaş, kırk iki kazığın arasında yeniden nefes alıyor.",
          "A blade leaves its sheath. Then a second. Then you lose count. Among forty-two posts, five years of war draw breath again."),
        L(H, "%name%! Bir şey yap!", "%name%! Do something!"),
    ], music="tension", timer=16, default="stand", do=["mood:red", "sound:wood"], choices=[
        C("hum", "(Ezgiyi mırıldan. Üç nota aşağı, bir nota yukarı.)", "(Hum the tune. Three notes down, one note up.)", next="ch3b_hum", cond="flag:lullaby", do=["light:1", "flag:vigil_hum"], remember=True),
        C("stand", "Boş ellerinle araya gir.", "Step between them with empty hands.", next="ch3b_stand", do=["light:1"], remember=True),
        C("draw", "Silahını çek: \"Yeter!\"", "Draw your weapon: \"Enough!\"", next="ch3b_draw", do=["shadow:1", "flag:vigil_blood"], remember=True),
    ])
    scene("ch3b_hum", [
        L(N, "Bir şey söylemek için ağzını açıyorsun. Söz yerine ezgi çıkıyor. Kısık. Üç nota iniyor, bir nota çıkıyor.", "You open your mouth to speak. Instead of words the tune comes out. Low. Three notes down, one note up."),
        L(N, "Yakındakiler susuyor. Sonra arkalarındakiler. Bir daha mırıldandığında son notayı sen söylemiyorsun: Nanami söylüyor.", "Those nearest fall quiet. Then those behind them. The second time, it isn't you who sings the last note. It's Nanami."),
        L(W, "Dur. Onu herkese söyleme. O bizim", "Stop. Don't sing that to everyone. It's ours"),
        L(W, "...Neyse. Söyle. Baksana, durdular.", "...Never mind. Sing it. Look. They've stopped.", cut=True),
        L(N, "Yaşlı ninjanın kılıcı elinden kayıyor. \"Annesi de böyle bir şey söylerdi,\" diyor kimseye.", "The old shinobi's sword slips from his hand. \"His mother used to sing something like that,\" he says to no one."),
    ], music="memory", do=["mood:", "sound:breath"], next="ch3b_light")
    scene("ch3b_stand", [
        L(N, "Bir kılıcın ucu göğsüne değiyor ve orada kalıyor.", "The point of a sword touches your chest and stays there."),
        L(Y, "Onun oğlunu Kum öldürdü. Şunun kocasını Bulut. Onun kardeşini Yaprak. Sıra kimde, söyleyin. Kırk üçüncü kazığı hangimiz için çakalım?",
          "The Sand killed his son. The Cloud killed her husband. The Leaf killed his brother. Whose turn is it? Tell me. Which of us shall we drive the forty-third post for?"),
        L(N, "Kimse cevap vermiyor. Göğsündeki uç titriyor, sonra iniyor.", "No one answers. The point at your chest trembles, then drops."),
        L("hothead", "...Yirmi dört yaşındaydı.", "...He was twenty-four."),
        L("sandboy", "Bu kılıç babamındı. O da dönmedi. Bana yalnız bunu yolladılar.", "This was my father's sword. He never came home either. This was all they sent me."),
        L(W, "Güzel konuştun. Bütün o köyleri ezbere biliyorsun. Merak ettin mi, nereden?", "You speak well. You know all those villages by heart. Have you wondered how?"),
    ], music="memory", do=["mood:", "sound:breath"], next="ch3b_light")
    scene("ch3b_draw", [
        L("hothead", "Demek sen de! Gel o zaman!", "You too, then! Come on!"),
    ], music="tension", do=["mood:"], after=["wave:hothead|CLOUD_CHUNIN|1|3|floor:ch3b_draw_down|who.hothead", "objective:fight"])
    scene("ch3b_draw_down", [
        L(N, "Yaşlı ninja dizlerinin üstünde. Kılıçlar kınlarına dönüyor. Kimse bağırmıyor artık.", "The old shinobi is on his knees. The swords go back into their sheaths. No one is shouting any more."),
        L(N, "Ama kimse sana da bakmıyor. Çocuklarını arkalarına çekmişler.", "But no one looks at you either. They have pulled their children behind them."),
        L("hothead", "Bir yıldır duymadığım ses buydu. Çeliğin sesi. ...Unuttum sanıyordum.", "That's the sound I hadn't heard for a year. Steel. ...I thought I'd forgotten it."),
        L(W, "Sustular. Sen susturmayı hep bilirsin.", "They're quiet. You always did know how to make them quiet."),
    ], music="grief", after=["gone:hothead", "play:ch3b_light"])

    scene("ch3b_light", [
        L(KE, "Hadi. Biri başlasın.", "Come on. Someone has to start."),
        L(N, "Herkesin elinde bir fener var ve kimse kıpırdamıyor. Kenji sana üç fener uzatıyor: beş, yirmi üç, on yedi.", "Everyone holds a lantern and no one moves. Kenji hands you three: five, twenty-three, seventeen."),
    ], music="memory", after=["goal:touchall|vigil_l|3|ch3b_lit", "objective:ch3b_light"])
    scene("ch3b_lit", [
        L(N, "Üç fener. Sonra Kenta'nın yaktığı sekizinci. Sonra bir Taş'lı, bir Sis'linin fenerini kendi ateşinden yakıyor. Sonra sayamıyorsun.",
          "Three lanterns. Then the eighth, lit by Kenta. Then someone from the Stone lights a Mist man's lantern from his own flame. Then you lose count."),
        L(N, "Kırk iki ışık.", "Forty-two lights."),
        L(KE, "Beş!", "Five!"),
        L(I, "Shōta.", "Shōta."),
        L(KE, "Altı!", "Six!"),
        L(N, "Altı numarayı tanıyan yok. Bir an kimse ses çıkarmıyor. Sonra beş köyün insanları, ayrı ayrı ağızlardan, hep birlikte: \"Burada.\"",
          "No one knows number six. For a moment there is no sound. Then the people of five villages, each in their own voice, all together: \"Here.\""),
        L(KE, "On yedi!", "Seventeen!"),
        L("nanami", "Babam! O benim babam! Daiki!", "Dad! That's my dad! Daiki!"),
        L(N, "Kırk ikiye kadar. Tek tek. Hiçbiri cevapsız kalmıyor.", "All the way to forty-two. One by one. Not one goes unanswered."),
    ], mode="memory", music="memory", do=["lanterns:42", "sound:bell", "flag:lanterns_lit"], next="ch3b_43")
    scene("ch3b_43", [
        L(KE, "Fener saymayı da bilmiyorum demek. Bir tane fazla getirmişim.", "So I can't count lanterns either. I've brought one too many."),
        L(N, "Ötekilerden uzakta, boş bir kazık daha var. Feneri senin eline bırakıyor.", "Apart from the others stands one more bare post. He leaves the lantern in your hand."),
        L(KE, "Kimin için istersen. Adını bilmene gerek yok.", "For whoever you like. You don't need to know the name."),
    ], music="memory", choices=[
        C("thief", "On yedinin cebini boşaltan için.", "For the one who emptied seventeen's pocket.", next="ch3b_43_thief", do=["light:1", "flag:lan_thief", "lanterns:43"], remember=True),
        C("own", "Bir yerde beni bekleyen biri varsa, onun için.", "For whoever is waiting for me somewhere, if anyone is.", next="ch3b_43_own", do=["flag:lan_own", "lanterns:43"], remember=True),
        C("raijin", "Mağaranın önünde öldürdüğüm adam için.", "For the man I killed outside the cave.", next="ch3b_43_raijin", do=["light:1", "lanterns:43"], cond="flag:raijin_killed", remember=True),
        C("none", "Feneri söndür. Karanlık kalsın.", "Put the lantern out. Let it stay dark.", next="ch3b_43_none", do=["shadow:1"], remember=True),
    ])
    far = ["branch:noflag:raijin_killed|ch3b_raijin|ch3b_watch"]
    scene("ch3b_43_thief", [
        L(W, "Ona mı?", "For him?"),
        L(W, "Neden ona? O kötü biri. Bir ölünün cebini... Neden ona fener yakıyorsun?", "Why him? He's a bad person. A dead man's pocket... Why would you light him a lantern?"),
        L(Y, "Bilmiyorum. Belki o da eve dönememiştir.", "I don't know. Maybe he never got home either.", key="you_1"),
        L(N, "Fısıltı uzun süre konuşmuyor. Konuştuğunda sesi küçücük.", "The Whisper doesn't speak for a long time. When it does, its voice is tiny."),
        L(W, "...Dönemedi.", "...He didn't."),
    ], music="grief", do=["sound:whisper"], after=far)
    scene("ch3b_43_own", [
        L(N, "Fener yanıyor. Alevi ötekilerden biraz geç doğruluyor.", "The lantern catches. Its flame straightens a little later than the others."),
        L(W, "Kimse beklemiyor seni.", "No one's waiting for you."),
        L(W, "...Artık.", "...Not any more."),
    ], music="grief", do=["sound:whisper"], after=far)
    scene("ch3b_43_raijin", [
        L(H, "Adını hiç öğrenemedik.", "We never learned his name."),
        L(N, "Hana elini alevin önüne siper ediyor. İkiniz de o sabahı düşünüyorsunuz.", "Hana cups her hand before the flame. You are both thinking of that morning."),
        L(W, "O seni öldürecekti. Ama sen bilirsin.", "He'd have killed you. But suit yourself."),
    ], music="grief", after=far)
    scene("ch3b_43_none", [
        L(N, "Fitili iki parmağınla kapatıyorsun. Kenji bir şey demiyor. Boş kazığın dibine küçük bir taş koyuyor.", "You pinch out the wick. Kenji says nothing. He sets a small stone at the foot of the empty post."),
        L(W, "Daha iyi. Bazı kapılar kapalı kalsın.", "Better so. Some doors should stay closed."),
    ], music="grief", after=far)

    scene("ch3b_raijin", [
        L(N, "Işığın bittiği yerde biri duruyor. Kalabalığa karışmıyor. Gözleri fenerlerde, sonra sende.", "Someone stands where the light ends. He doesn't join the crowd. His eyes are on the lanterns, then on you."),
        L(N, "Mağaranın önündeki ninja. Silahı yok. Bir şey söylemiyor.", "The shinobi from the cave. He carries no weapon. He says nothing."),
        L(W, "Ona bakma. Lütfen. Yani... gerek yok.", "Don't look at him. Please. I mean... there's no need."),
    ], music="tension", do=["npc:raijin_vigil|ROGUE_NINJA|vigil_far|who.raijin|still|", "look:raijin_vigil", "sound:heartbeat"], choices=[
        C("blade", "Kunaisini beze sarılı hâliyle yere bırak ve geri çekil.", "Lay his kunai on the ground, still in its cloth, and step back.", next="ch3b_raijin_blade", cond="flag:raijin_blade", do=["light:1", "flag:raijin_repaid"], remember=True),
        C("marks", "\"Kayadaki çizikler. Kaç gün bekledin beni?\"", "\"The marks on the rock. How many days did you wait for me?\"", next="ch3b_raijin_marks", cond="flag:saw_marks", remember=True),
        C("nod", "Başını eğ.", "Bow your head.", next="ch3b_raijin_nod", remember=True),
        C("call", "\"Benden ne istiyorsun?\"", "\"What do you want from me?\"", next="ch3b_raijin_call", remember=True),
    ])
    watch = ["gone:raijin_vigil", "play:ch3b_watch"]
    scene("ch3b_raijin_blade", [
        L(N, "Yaklaşıyor. Diz çöküp bezi açıyor. Dikişlere bakıyor, senin elinle yeniden sarılmış düğüme bakıyor.", "He comes closer. He kneels and opens the cloth. He looks at the stitches, and at the knot you tied again with your own hand."),
        L(N, "Başını kaldırdığında gözlerinde nefret yok. Yalnız yorgunluk var. Ağzını açıyor. Kapatıyor.", "When he raises his head there is no hatred in his eyes. Only tiredness. He opens his mouth. He closes it."),
        L(N, "Bir şey biliyor. Söylemiyor. Sonra karanlığa yürüyor.", "He knows something. He doesn't say it. Then he walks into the dark."),
    ], music="memory", after=watch)
    scene("ch3b_raijin_marks", [
        L(N, "Bir an yüzü değişiyor. Kimsenin görmediğini sandığı bir şeyi görmüşsün.", "For a moment his face changes. You have seen something he thought no one had."),
        L(N, "Parmağını kaldırıp havaya bir çizik atıyor. Sonra bir tane daha. Sonra eli fenerlere doğru düşüyor, sanki sayının geri kalanı oradaymış gibi.",
          "He raises a finger and draws a stroke in the air. Then another. Then his hand falls toward the lanterns, as if the rest of the number were there."),
        L(W, "Sayı saymayı bırak. İkiniz de.", "Stop counting. Both of you."),
    ], music="memory", after=watch)
    scene("ch3b_raijin_nod", [
        L(N, "O da eğiyor. Çok az. Sana mı fenerlere mi, belli değil. Başını kaldırdığında orada kimse yok.", "He bows too. Barely. To you or to the lanterns, you can't tell. When you look up there is no one there."),
    ], music="memory", after=watch)
    scene("ch3b_raijin_call", [
        L(N, "Cevap vermiyor. Eliyle fenerleri gösteriyor. Hepsini, tek tek. Sonra seni.", "He doesn't answer. He points to the lanterns. All of them, one by one. Then to you."),
        L(N, "Anlamıyorsun. O gidene kadar da anlamıyorsun.", "You don't understand. Not even after he has gone."),
    ], music="tension", after=watch)

    scene("ch3b_watch", [
        L(N, "Kimse gitmiyor. Beş köyün insanları fenerlerin arasına oturuyor. Birinden ekmek çıkıyor, birinden battaniye.", "No one leaves. The people of five villages sit down among the lanterns. Someone has bread, someone a blanket."),
        L(H, "Biraz uyu. Ben başındayım.", "Sleep a little. I'm right here."),
    ], music="home", after=["goal:day|ch3b_dawn|vigil|28", "objective:ch3b_dawn"])
    scene("ch3b_dawn", [
        L(N, "Şafak. Fenerler gün ışığında soluyor ama sönmüyor. Iwao uyumamış. Dizinde talaş var.", "Dawn. The lanterns pale in the daylight but don't go out. Iwao hasn't slept. There are wood shavings on his knee."),
        L(I, "Bitirdim. Işınları biraz eğri oldu; elim eskisi gibi değil.", "I've finished it. The rays came out a little crooked; my hand isn't what it was."),
        L(N, "Kaşığı Nanami'nin avucuna bırakıyor.", "He puts the spoon in Nanami's palm."),
        L(I, "Bu bir çocuğundu. Bir çocuğun olsun.", "It was meant for a child. Let a child have it."),
        L("nanami", "Güneş var üstünde!", "It's got a sun on it!"),
    ], music="home", do=["sound:bell"], after=["if:flag:renzo_digs>play:ch3b_dawn_dig", "if:flag:rings_left>play:ch3b_dawn_left", "if:flag:rings_taken>play:ch3b_dawn_taken"])
    scene("ch3b_dawn_dig", [
        L(N, "Yığının başında iki kürek sesi. Kenji ve Renzo. Renzo her vuruşta tahta bacağına yaslanıyor; üç çocuk toprağı elleriyle düzeltiyor.",
          "Two shovels at the mound. Kenji and Renzo. At every stroke Renzo leans on his wooden leg; three children smooth the earth with their hands."),
        L(KE, "İkinci kürek kirlendi sonunda.", "The second shovel's dirty at last."),
    ], music="home", next="ch3b_end")
    scene("ch3b_dawn_left", [
        L(N, "Kalabalık dağılırken tahta bir bacağın sesi. Renzo, avucunda bir bez. Bezi kimseye bakmadan Kenji'nin önüne koyuyor.",
          "As the crowd thins, the sound of a wooden leg. Renzo, a cloth in his hand. Looking at no one, he sets it down in front of Kenji."),
        L(R, "Birini sattım, çocuklar bu gece yedi. Gerisi burada. ...Işıkları gördüm. Uzaktan.", "I sold one, and the children ate tonight. The rest are here. ...I saw the lights. From far off."),
    ], music="home", next="ch3b_end")
    scene("ch3b_dawn_taken", [
        L(N, "Yüzüklerden ikisi sahibini buldu. Birini takan kadın elini göğsüne bastırıp öylece duruyor.", "Two of the rings have found their owners. The woman wearing one presses her hand to her chest and simply stands there."),
        L(N, "Ovanın kenarında üç çocuk dağıtılan ekmeğe bakıyor. Hana bir şey sormadan onlara yürüyor.", "At the edge of the plain three children are watching the bread being shared out. Hana walks over to them without asking anything."),
    ], music="grief", next="ch3b_end")
    scene("ch3b_end", [
        L("emi", "On yedi. Her bahar geleceğim. Nereye geleceğimi biliyorum artık.", "Seventeen. I'll come every spring. I know where to come now."),
        L(N, "Vedalar bittiğinde koluna bakıyorsun. Sargı baştan aşağı kırmızı.", "When the goodbyes are over you look at your arm. The bandage is red from end to end."),
        L(W, "Gördün işte. İyi geldi sana. Şimdi mağaraya. Artık bekletme.", "You see? It did you good. Now, the cave. Don't keep it waiting any longer."),
        L(H, "Bakmam gereken birkaç yaralı var. Sen yavaş yürü. Arkandan yetişirim.", "I have a few more wounded to see to. You walk slowly. I'll catch up with you."),
        L(N, "Arkanda, gün ışığında, kırk iki fener hâlâ yanıyor.", "Behind you, in the daylight, forty-two lanterns are still burning."),
        L(N, "ARA BÖLÜMÜN SONU.", "END OF THE INTERLUDE."),
    ], music="grief", after=["gone:" + w for w in ("iwao", "yui", "tatsuo", "shiro", "kenji", "kenta", "wit_leaf", "wit_sand", "wit_mist", "wit_cloud", "wit_stone")], next="ch4_begin")

    # ================================================================== chapter 4: what the lanterns were
    scene("y1_gate", [
        L(N, "Yolun başında arkandan koşan ayak sesleri. Akari, nefes nefese, elinde beze sarılı iki pirinç topu.", "At the head of the road, running feet behind you. Akari, out of breath, two rice balls wrapped in cloth in her hand."),
        L("akari", "Unuttun! Yine unuttun! Annem \"baban kafasını da bir gün evde bırakacak\" dedi.", "You forgot! You forgot again! Mum says one day you'll leave your head at home."),
        L("akari", "Bana ne getireceksin? Üç gün uzun. Bir şey getirmen lazım.", "What will you bring me? Three days is long. You have to bring me something."),
    ], music="home", do=["npc:akari|HARUKA_UZUMORI|here|who.akari|still|"], choices=[
        C("ribbon", "\"Kırmızı bir kurdele.\"", "\"A red ribbon.\"", next="y1_gate_go", do=["flag:gift_ribbon"], remember=True),
        C("story", "\"Bir hikâye. Yolda ne görürsem.\"", "\"A story. Whatever I see on the road.\"", next="y1_gate_go", do=["flag:gift_story"], remember=True),
        C("self", "\"Kendimi. Üç günde.\"", "\"Myself. In three days.\"", next="y1_gate_go", do=["flag:gift_self"], remember=True),
    ])
    scene("y1_gate_go", [
        L("akari", "Tamam. Sayıyorum. Bir!", "Fine. I'm counting. One!"),
        L(N, "Parmağını havaya kaldırıyor. Yolun kıvrımına kadar öyle duruyor.", "She holds one finger up in the air. She stands like that until the road bends."),
        L(W, "İki. Üç.", "Two. Three."),
        L(W, "Dört.", "Four."),
    ], music="home", after=["gone:akari", "play:y2_return"])
    scene("y2_gift_ribbon", [
        L(N, "Cebinden bir şey düşüyor. İkinci gün bir pazarda aldığın kırmızı kurdele. Islanmış. Kıyıda, kunainin yanında duruyor.", "Something falls from your pocket. The red ribbon you bought at a market on the second day. It's wet. It lies on the shore beside the kunai."),
    ], mode="memory", music="grief", next="y3_office")
    scene("y2_gift_story", [
        L(N, "Yol boyunca bir hikâye biriktirmiştin: köprüde uyuyan bir balıkçıl, şarkı söyleyen bir değirmenci. Anlatacak kimse yok.", "All along the road you had been saving up a story: a heron asleep on a bridge, a miller who sang. There is no one to tell it to."),
    ], mode="memory", music="grief", next="y3_office")
    scene("y2_gift_self", [
        L(N, "Kendini getirecektin. İşte geldin. Dördüncü gün.", "You were to bring yourself. Well, here you are. On the fourth day."),
    ], mode="memory", music="grief", next="y3_office")

    scene("ch4_lantern", [
        L(N, "On yedi numara. Cebi boş. O fenerin fitilini sen yaktın.", "Number seventeen. Pocket empty. You lit that lantern's wick yourself."),
        L(N, "Kırk iki numara okunurken sen de ağzını açıp \"Burada\" demiştin.", "When the forty-two were called, you too opened your mouth and said \"Here\"."),
        L(W, "Kırk iki fener yandı o gece. Kırk ikisini de sen söndürmüştün.", "Forty-two lanterns burned that night. You were the one who had put out all forty-two."),
    ], mode="memory", music="grief", do=["sound:heartbeat"],
        after=["if:noflag:lan_thief&noflag:lan_own>play:ch4_crack", "if:flag:lan_thief>play:ch4_lan_thief", "if:flag:lan_own>play:ch4_lan_own"])
    scene("ch4_lan_thief", [
        L(N, "Bir de kırk üçüncü. \"On yedinin cebini boşaltan için.\" Kendi fenerini yakmışsın.", "And then the forty-third. \"For the one who emptied seventeen's pocket.\" You lit your own lantern."),
        L(W, "Az kalsın söylüyordum sana. O gece. Söylemedim. Neden söylemedim, bilmiyorum.", "I almost told you. That night. I didn't. I don't know why I didn't."),
    ], mode="memory", music="grief", next="ch4_crack")
    scene("ch4_lan_own", [
        L(N, "Bir de kırk üçüncü. \"Bir yerde beni bekleyen biri varsa.\" Vardı. İkisi de bekledi. Biri bir adada, biri bir hücrede.",
          "And then the forty-third. \"For whoever is waiting for me somewhere.\" There was someone. They both waited. One on an island, one in a cell."),
        L(N, "Fısıltı bu sefer hiçbir şey söylemiyor.", "This time the Whisper says nothing at all."),
    ], mode="memory", music="grief", next="ch4_crack")

    scene("ch4_emi_found", [
        L("emi", "Temizlik ekibinde.", "On the clean-up team."),
        L(N, "Elindeki kâğıda bakıyor. Sonra ellerine. Uzun uzun.", "She looks at the paper in her hand. Then at your hands. For a long time."),
        L("emi", "\"O adamı bulacağım\" demiştin bana. Fenerlerin yanında. Söz vermiştin.", "\"I'll find that man,\" you told me. By the lanterns. You promised."),
        L(Y, "Buldum.", "I found him."),
        L(N, "Nanami bir şey anlamıyor. Emi anlıyor. Elini kaldırıyor; tokat atacak sanıyorsun. Kapının pervazına tutunuyor.", "Nanami doesn't understand. Emi does. She raises her hand; you think she'll strike you. She takes hold of the doorpost."),
        L("emi", "Bunca zaman sendeydi. ...Ama yakmadın.", "All this time you had it. ...But you didn't burn it."),
    ], music="grief", do=["sound:heartbeat"], next="ch4_emi_end")
    scene("ch4_emi_pocket", [
        L("emi", "Temizlik ekibinde. ...On yedinin cebini boşaltan sendin.", "On the clean-up team. ...It was you who emptied seventeen's pocket."),
        L(N, "İnkâr etmiyorsun.", "You don't deny it."),
        L("emi", "\"Umarım her gece okuyordur\" demiştim. Okudun mu?", "\"I hope he reads it every night,\" I said. Did you?"),
        L(Y, "Bir kere. Sonra unutmak için her şeyi yaptım.", "Once. Then I did everything I could to forget it."),
        L("emi", "...Ben de. Olmuyor.", "...So did I. It can't be done."),
    ], music="grief", do=["sound:heartbeat"], next="ch4_emi_end")

    # ================================================================== chapter 5: the lights from the ridge
    scene("ch5_road", [
        L(N, "Sırttan aşağı inerken ovayı görüyorsun. Kırk iki küçük ışık. Hiç sönmemiş. Kenji her akşam yağlarını tazeliyor olmalı.", "Coming down from the ridge you see the plain. Forty-two small lights. They never went out. Kenji must be filling them every evening."),
        L(AK, "O gece ben de oradaydım, baba. Yui'nin ikizini hatırlıyor musun? On altı yaşında. Tarağının yarısını bulup verdin.", "I was there that night too, Dad. Do you remember Yui's twin? Sixteen years old. You found her half of the comb and gave it back."),
        L(AK, "Benim neyimi buldun? Kim verdi sana benim numaramı?", "What of mine did you ever find? Who gave you my number?"),
        L(Y, "...", "..."),
        L(AK, "Kırk iki kişiye \"Burada\" dediniz. Bana kimse demedi.", "You all said \"Here\" for forty-two people. No one said it for me."),
    ], music="grief", do=["sound:heartbeat"], choices=[
        C("here", "\"Burada.\"", "\"Here.\"", next="ch5_road_here", do=["light:1"], remember=True),
        C("name", "\"Akari.\"", "\"Akari.\"", next="ch5_road_name", do=["light:1"], remember=True),
        C("walk", "(Yürümeye devam et.)", "(Keep walking.)", next="ch5_road_walk", remember=True),
    ])
    grave = ["goal:reach|field_grave|8|ch5_grave", "objective:ch5_grave"]
    gift = grave + ["if:flag:gift_ribbon>play:ch5_gift_ribbon", "if:flag:gift_story>play:ch5_gift_story", "if:flag:gift_self>play:ch5_gift_self"]
    scene("ch5_road_here", [
        L(AK, "Sus.", "Be quiet."),
        L(AK, "...Çok geç, baba. Çok geç söyledin.", "...It's too late, Dad. You said it too late."),
    ], music="grief", after=gift)
    scene("ch5_road_name", [
        L(AK, "Adımı söyleme. O ses adımı en son \"üç gün\" derken söyledi.", "Don't say my name. The last time that voice said my name it was saying \"three days\"."),
    ], music="grief", after=gift)
    scene("ch5_road_walk", [
        L(AK, "Tabii. Yürü. Sen hep yürürsün.", "Of course. Walk. You always do."),
    ], music="grief", after=gift)
    scene("ch5_gift_ribbon", [
        L(AK, "Kurdeleyi almış mıydın? Kırmızı olanı.", "Did you get the ribbon? The red one."),
        L(Y, "Almıştım.", "I did."),
        L(AK, "Saçımı kesmişlerdi zaten.", "They'd cut my hair off anyway."),
    ], music="grief")
    scene("ch5_gift_story", [
        L(AK, "Bir hikâye getirecektin. Hücrede uydurdum ben de. Senin ağzından. Hepsinin sonunda kapı açılıyordu.", "You were going to bring me a story. In the cell I made them up myself. In your voice. At the end of every one the door opened."),
        L(N, "Köprüde uyuyan balıkçılı anlatacak oluyorsun. Sesin çıkmıyor.", "You try to tell her about the heron asleep on the bridge. Your voice won't come."),
    ], music="grief")
    scene("ch5_gift_self", [
        L(AK, "\"Kendimi getireceğim\" demiştin. Bak, getirdin sonunda. Yıllar geç kaldın, ama getirdin.", "\"I'll bring myself,\" you said. Well, you've brought yourself at last. Years late, but you've brought yourself."),
    ], music="grief")

    # ================================================================== chapter 6: the lanterns on either road
    scene("war_lanterns", [
        L(N, "Ordun ovaya giriyor. Yığının arkasında kırk iki fener hâlâ yanıyor. Atlar kazıkların arasından geçmek istemiyor.", "Your army comes onto the plain. Behind the mound forty-two lanterns are still burning. The horses won't walk between the posts."),
        L(N, "Fenerlerin önünde yaşlı bir adam duruyor. Elinde kürek. Kenji sana bakıyor; kılıcına, arkandakilere, sonra yine sana.", "An old man stands before the lanterns, a shovel in his hands. Kenji looks at you; at your sword, at those behind you, then at you again."),
        L(KE, "Kaç kazık daha keseyim, evlat?", "How many more posts should I cut, lad?"),
        L(AK, "Cevap ver ona. Yaşlı adam bekliyor. Sayıyı yalnız sen biliyorsun.", "Answer him. The old man's waiting. You're the only one who knows the number."),
        L(N, "Yanından geçiyorsun.", "You walk past him."),
    ], music="grief", do=["npc:kenji|GENZAN_IWAGANE|vigil_kenji|who.kenji|still|", "sound:bell"], after=["gone:kenji"], next="war_field")
    scene("summit_lanterns", [
        L(N, "Vadinin yolundan bir sıra ışık geliyor. Güpegündüz fener taşıyan insanlar. Önde Iwao, yanında saçı omzuna değen bir kız.", "A line of lights comes up the valley road. People carrying lanterns in broad daylight. Iwao at the front, and beside him a girl whose hair touches her shoulders."),
        L(U, "Uzattım. Biri öyle istemiş gibi geldi.", "I let it grow. It felt as if someone wanted me to."),
        L(I, "O gece beş köy bir ovada uyudu ve kimse ölmedi. Kage'lere bunu anlatmaya geldik. Olabiliyormuş.", "That night five villages slept on one plain and no one died. We came to tell the Kage that. It can be done."),
        L(T, "Köy köy sordum: kim gelir? Hepsi geldi.", "I asked in village after village: who'll come? They all came."),
        L(AK, "...Saçını uzatmış.", "...She let it grow."),
    ], music="home", do=["npc:iwao|EBIZO|here|who.iwao|still|", "sound:bell"], after=["gone:iwao"], next="summit_attack")

    OBJECTIVES.update({
        "ch3_spade": ("Mezarcı Kenji'nin yanında biraz bekle (%s blok, %s).", "Wait a while beside Kenji the gravedigger (%s blocks, %s)."),
        "ch3b_go": ("Kızıl Ova'daki mezarcı Kenji'nin yanına git (%s blok, %s).", "Go to Kenji the gravedigger on the Red Plain (%s blocks, %s)."),
        "ch3b_sneak": ("Çömelerek Renzo'nun çadırına gir; adamlarına görünme (%s blok, %s).", "Crouch and slip into Renzo's tent; don't be seen by his men (%s blocks, %s)."),
        "ch3b_renzo": ("Ovanın doğusundaki tüccar Renzo'yla konuş (%s blok, %s).", "Talk to Renzo the trader, east of the plain (%s blocks, %s)."),
        "ch3b_back": ("Kutuyu Kenji'ye götür (%s blok, %s).", "Take the box to Kenji (%s blocks, %s)."),
        "ch3b_night": ("Kazıkların yanında gecenin gelmesini bekle (%s blok, %s).", "Wait by the posts for night to fall (%s blocks, %s)."),
        "ch3b_give": ("Bekleyenleri dinle ve herkese kendi emanetini ver (%s blok, %s).", "Listen to those who are waiting and give each what is theirs (%s blocks, %s)."),
        "ch3b_emi": ("Emi ve Nanami'nin yanına git (%s blok, %s).", "Go to Emi and Nanami (%s blocks, %s)."),
        "ch3b_light": ("Üç feneri yak: kazıklara sağ tıkla (%s blok, %s).", "Light the three lanterns: right-click the posts (%s blocks, %s)."),
        "ch3b_dawn": ("Sabaha kadar fenerlerin yanında kal (%s blok, %s).", "Stay with the lanterns until morning (%s blocks, %s)."),
    })
    EXTRA.update({
        "who.iwao": ("Marangoz Iwao", "Iwao the Carpenter"), "who.yui": ("Yui", "Yui"), "who.tatsuo": ("Tatsuo", "Tatsuo"), "who.renzo": ("Renzo", "Renzo"),
        "who.hothead": ("Yaşlı Bulut Ninjası", "Old Cloud Shinobi"), "who.sandboy": ("Kum'lu Genç", "Young Man of the Sand"),
        "panel.interlude": ("Ara Bölüm: %s", "Interlude: %s"),
        "panel.ch.3b": ("Kırk İki Fener", "Forty-Two Lanterns"),
        "panel.voice.3b": ("Kırk iki kişi. Neden hepsini tanıyormuşum gibi geliyor?", "Forty-two people. Why does it feel as if I knew them all?"),
        "journal.now.3b": ("Beş köyün aileleri bu gece Kızıl Ova'da, adı bilinmeyen kırk iki ölü için fener yakacak. Mezarcı Kenji tek başına. Mağara bir gece bekleyebilir.",
                           "Tonight the families of five villages will light lanterns on the Red Plain for the forty-two nameless dead. Kenji the gravedigger is on his own. The cave can wait one night."),
        "journal.ch.3b": ("Kırk iki fener yaktık. Adı olmayanlar için herkes \"Burada\" dedi. On yedi numara Daiki'ydi; cebi boştu.",
                          "We lit forty-two lanterns. For those without a name, everyone said \"Here\". Number seventeen was Daiki. His pocket was empty."),
    })
