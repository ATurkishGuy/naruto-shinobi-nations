"""Tales and the quiet scenes between the chapters (22 Dec 2026, StoryTale.java).

Four side quests with a choice that costs something. Each is about what the player's own letters left behind, and echoes
the main story: "soup" (chapter 2, light on top), "deserter" (chapter 3, Hana's burned village; she remembers the answer in
chapter 4), "mothers" (after chapter 4, truth or mercy) and "clerk" (after the breakdown, Gōra's stolen years). They run in
their own slot beside the main goal: every action of a scene "tale_<id>_..." belongs to that tale.
The interludes: Hana's key (first light), the lullaby (second light), Nanami on his shoulders (chapter 3).
Canon kept: nobody but Hana ever learns the truth; the Whisper only slips before chapter 5 and is open Akari after it.
"""


def add(scene, L, C, OBJECTIVES, EXTRA):
    N, W, Y, H, AK = "narrator", "whisper", "you", "hana", "akari_ghost"

    # ------------------------------------------------------------------ interludes
    scene("ch2_fire", [
        L(N, "Dünya geri geldiğinde Hana küçük bir ateş yakmış, yanına oturmuş. Elinde paslı bir anahtar çeviriyor; başında mavi bir boya lekesi var.",
          "When the world comes back Hana has lit a small fire and is sitting by it. She turns a rusty key in her fingers; there is a fleck of blue paint on its head."),
        L(H, "Bir an gözlerin açıktı ama burada değildin. Seslendim, duymadın.", "For a moment your eyes were open but you weren't here. I called you. You didn't hear."),
        L(Y, "O anahtar neyin anahtarı?", "What does that key open?", key="you_1"),
        L(H, "Hiçbir şeyin. Evimin kapısı maviydi; annem her bahar boyardı. Ev yandı, kapı da yandı. Anahtar o gün cebimdeydi.",
          "Nothing. Our door was blue; my mother painted it every spring. The house burned, and the door with it. The key was in my pocket that day."),
        L(H, "Aptalca, biliyorum. Atamıyorum.", "It's silly, I know. I can't throw it away."),
    ], music="home", choices=[
        C("keep", "Atma. Bir gün ona göre bir kapı buluruz.", "Don't. One day we'll find a door to fit it.", next="ch2_fire_keep", do=["flag:hana_key"], remember=True),
        C("bury", "Belki de gömmelisin. Ağır geliyor sana.", "Maybe you should bury it. It weighs on you.", next="ch2_fire_bury", remember=True),
        C("quiet", "(Bir şey söyleme. Yanına otur.)", "(Say nothing. Sit down beside her.)", next="ch2_fire_quiet", remember=True),
    ])
    scene("ch2_fire_keep", [
        L(H, "Kapıya göre anahtar yaparlar, %name%. Anahtara göre kapı yapıldığını hiç duymadım.", "People make keys to fit doors, %name%. I've never heard of a door made to fit a key."),
        L(N, "Ama gülümsüyor ve anahtarı boynundaki ipe geri asıyor.", "But she smiles, and hangs the key back on the cord round her neck."),
    ], music="home", next="ch2_fire_end")
    scene("ch2_fire_bury", [
        L(H, "Belki. Ama önce yangını kimin çıkardığını bilmek istiyorum. Bilince gömerim.", "Maybe. But first I want to know who lit that fire. When I know, I'll bury it."),
        L(N, "Anahtarı avucunda sıkıyor. Bıraktığında avucunda izi kalmış.", "She closes her fist on the key. When she lets go, its shape stays in her palm."),
    ], music="home", next="ch2_fire_end")
    scene("ch2_fire_quiet", [
        L(N, "Yan yana oturuyorsunuz. Ateş çıtırdıyor. Uzun süre ikiniz de konuşmuyorsunuz.", "You sit side by side. The fire crackles. For a long while neither of you speaks."),
        L(H, "Teşekkür ederim. Herkes bir şey söylemeye çalışıyor.", "Thank you. Everyone always tries to say something."),
    ], music="home", next="ch2_fire_end")
    scene("ch2_fire_end", [
        L(W, "Neden yandığını sorsana. Merak etmiyor musun? ...Neyse. Yolumuz uzun.", "Why don't you ask how it burned? Aren't you curious? ...Never mind. We have a long way to go."),
    ], music="home")

    scene("ch2_lullaby", [
        L(N, "O gece uyku gelmiyor. Hana ateşin öbür yanında uyuyor. Mühür kolunda hafifçe zonkluyor.",
          "That night sleep won't come. Hana is asleep on the far side of the fire. The seal throbs faintly on your arm."),
        L(W, "Uyuyamıyor musun? Dur, sana bir şey mırıldanayım. Ben uyuyamayınca... Yani, insanlar uyuyamayınca iyi gelir.",
          "Can't sleep? Wait, I'll hum you something. When I can't... I mean, it helps when people can't sleep."),
        L(N, "Sözsüz, kısacık bir ezgi. Üç nota iniyor, bir nota çıkıyor. Son notayı fısıltı söylemiyor; bekliyor.",
          "A tiny tune without words. Three notes down, one note up. The Whisper doesn't sing the last note; it waits."),
    ], music="memory", choices=[
        C("hum", "(Son notayı sen mırıldan.)", "(Hum the last note yourself.)", next="ch2_lullaby_hum", do=["flag:lullaby"], remember=True),
        C("ask", "Bunu nereden biliyorsun?", "Where do you know this from?", next="ch2_lullaby_ask", remember=True),
    ])
    scene("ch2_lullaby_hum", [
        L(N, "Nota dudaklarından kendiliğinden çıkıyor. Doğru nota. Bunu nereden bildiğini bilmiyorsun.",
          "The note leaves your lips by itself. The right note. You don't know how you know it."),
        L(W, "...Unutmamışsın.", "...You didn't forget."),
        L(W, "Hiç. Uyu artık. Senin iyiliğin için.", "Nothing. Sleep now. It's for your own good."),
    ], music="memory")
    scene("ch2_lullaby_ask", [
        L(W, "Herkes bilir onu.", "Everyone knows it."),
        L(H, "Ne mırıldanıyorsun öyle? ...Çok gezdim, hiç duymadım bu ezgiyi.", "What's that you're humming? ...I've travelled a lot, and I've never heard that tune."),
        L(N, "Mırıldandığının farkında değildin.", "You hadn't noticed you were humming."),
    ], music="memory")

    scene("ch3_shoulders", [
        L(N, "Gidecekken küçük bir el kolunu yakalıyor.", "As you turn to go, a small hand catches your sleeve."),
        L("nanami", "Sen uzunsun. Babam da uzun. Omzuna çıksam yolun sonu görünür mü?", "You're tall. Dad's tall too. If I climbed on your shoulders, could I see the end of the road?"),
    ], music="grief", choices=[
        C("up", "Onu omzuna al.", "Lift her onto your shoulders.", next="ch3_shoulders_up", do=["light:1", "flag:nanami_ride"], remember=True),
        C("no", "\"Onu baban göstersin. Sözünü ona sakla.\"", "\"Let your dad show you. Save that promise for him.\"", next="ch3_shoulders_no", remember=True),
    ])
    scene("ch3_shoulders_up", [
        L(N, "Bir elin bileğini, öbürü dizini tutuyor. Düşünmeden. Ellerin bunu yüzlerce kez yapmış gibi.",
          "One hand takes her wrist, the other her knee. Without thinking. As if your hands had done this hundreds of times."),
        L("nanami", "Görüyorum! Yolu görüyorum! Kimse gelmiyor... ama yolu görüyorum!", "I can see! I can see the road! No one's coming... but I can see the road!"),
        L(W, "İndir onu.", "Put her down."),
        L(N, "Fısıltı ilk kez fısıldamıyor.", "For the first time, the Whisper isn't whispering."),
        L(W, "...Geç oluyor, demek istedim. Kage'yi bekletme. Senin iyiliğin için.", "...It's getting late, I mean. Don't keep the Kage waiting. For your own good."),
    ], music="grief")
    scene("ch3_shoulders_no", [
        L("nanami", "Tamam. Beklerim. Beklemeyi biliyorum.", "All right. I'll wait. I know how to wait."),
        L(N, "Yolun kenarındaki taşa geri oturuyor. Taşın üstü, oturula oturula parlamış.", "She sits back down on the stone by the road. Its top is worn smooth from all the sitting."),
    ], music="grief")

    # Hana remembers the soldier from the mine when she has to answer the player's own confession (ch4_hana_stay)
    scene("ch4_hana_echo", [
        L(H, "Madendeki asker için ne demiştin? \"Ekmeğini çalmasın, hak etsin.\"", "What did you say about the soldier in the mine? \"Let him earn his bread, not steal it.\""),
        L(H, "O gün benim yerime sen karar verdin sanmıştım. Meğer kendin için karar veriyormuşsun. Hak edeceksin, %name%. Her gün.",
          "I thought you were deciding for me that day. It turns out you were deciding for yourself. You'll earn it, %name%. Every day."),
    ], music="grief", next="ch4_daiki")

    # ------------------------------------------------------------------ 1. the soup war
    G, B = "cook_leaf", "cook_cloud"
    scene("tale_soup_intro", [
        L(N, "Kavşağın yanında karşı karşıya iki tezgâh duruyor. İkisinin de tabelasında aynı yazı var: \"Tek Gerçek Siper Çorbası\".",
          "Two stalls stand face to face beside the crossroads. Both signs say the same thing: \"The One True Trench Soup\"."),
        L(G, "Hoş geldin yolcu! Dur, öbür tarafa bakma. O adam çorba değil, bulaşık suyu satıyor.", "Welcome, traveller! No, don't look over there. That man doesn't sell soup, he sells dishwater."),
        L(B, "Duydum, Gonta!", "I heard that, Gonta!"),
        L(G, "Duy diye söyledim, Banji!", "I said it so you would, Banji!"),
        L(G, "Bu çorbanın tarifi benim. Savaşta kazanımı çaldı, tarifi de içinde gitti.", "The recipe is mine. He stole my pot in the war, and the recipe went with it."),
        L(B, "Kazan senin olabilir. İçinde kaynayan benimdi!", "The pot may be yours. What was boiling in it was mine!"),
        L(N, "İkisi birden sana dönüyor. Anlaşılan hakem sensin.", "They both turn to you. It seems you are the judge."),
    ], music="explore", do=[f"npc:{B}|URAKAKU|stall_cloud|who.{B}|still|"], choices=[
        C("spy", "Gonta'ya fısılda: \"Bu gece kazanına bakarım.\"", "Whisper to Gonta: \"I'll look in his pot tonight.\"", remember=True,
          do=["tale:start", "tale:log|spy", "goal:night|tale_soup_night|stalls|16", "objective:tale_soup_night"]),
        C("honest", "\"Tatmadan karar vermem. Neyin eksik, Banji?\"", "\"I won't judge without tasting. What are you missing, Banji?\"", remember=True,
          do=["tale:start", "tale:log|honest", "goal:collect|minecraft:potato*3,minecraft:brown_mushroom*2|tale_soup_gift", "objective:tale_soup_gather"]),
        C("no", "\"Benim işim değil.\"", "\"Not my business.\""),
    ])
    scene("tale_soup_night", [
        L(N, "Tezgâhların fenerleri kısılmış. Banji taburesinde oturuyor; uyuyor mu, belli değil. Kazan arkada, kapağı kapalı.",
          "The stalls' lanterns are turned low. Banji sits on his stool; asleep or not, you can't tell. The pot is at the back, its lid on."),
    ], music="stealth", after=[f"goal:sneak|stall_pot|2.5|{B}|tale_soup_pot|tale_soup_caught", "objective:tale_soup_sneak"])
    scene("tale_soup_caught", [
        L(B, "Kapak gıcırdar, evlat. Yağlamam onu. Bunca yıl neden yağlamadığımı sanıyorsun?", "The lid creaks, son. I never oil it. Why do you think that is?"),
        L(B, "Gel, otur. Gonta gönderdi seni. Sorsaydı anlatırdım ama altı yıldır soru sormuyor, bağırıyor.",
          "Come, sit. Gonta sent you. I'd have told him if he'd asked, but for six years he hasn't asked anything. He shouts."),
    ], music="home", next="tale_soup_story")
    scene("tale_soup_pot", [
        L(N, "Kapağı kaldırıyorsun. Patates, mantar, tuz. Hepsi bu. Kapağın içine bıçakla üç isim kazınmış: Gonta. Banji. Sōta.",
          "You lift the lid. Potatoes, mushrooms, salt. That's all. Three names are cut into the inside of the lid with a knife: Gonta. Banji. Sōta."),
        L(B, "Üçüncü ismi soracaksın.", "You're going to ask about the third name."),
        L(N, "Banji uyumuyormuş.", "Banji wasn't asleep."),
    ], music="home", next="tale_soup_story")
    scene("tale_soup_gift", [
        L(B, "Patates sağlam. Mantar da temiz. Gonta olsa sapını koparmadan getirirdi.", "Good firm potatoes. Clean mushrooms. Gonta would've left the stems on."),
        L(N, "Malzemeyi doğrarken kazanın kapağını sana uzatıyor. İçine üç isim kazınmış: Gonta. Banji. Sōta.",
          "While he chops he hands you the pot's lid. Three names are cut into it: Gonta. Banji. Sōta."),
    ], music="home", next="tale_soup_story")
    scene("tale_soup_story", [
        L(B, "Karşılıklı iki siperdik. Yaprak o yanda, biz bu yanda. Bir kış gecesi iki tarafın da ateşi söndü. Bir çocuk, Sōta, sıhhiyeciydi, ortaya bir kazan koydu.",
          "We were two trenches, face to face. The Leaf on that side, us on this. One winter night both sides ran out of fire. A boy, Sōta, a medic, put a pot down in the middle."),
        L(B, "Gonta'nın kazanı, benim çorbam. Bir gece kimse kimseyi öldürmedi.", "Gonta's pot, my soup. For one night nobody killed anybody."),
        L(B, "Şafakta boru çaldı. Herkes siperine koştu. Sōta kazan için geri döndü. Dönemedi.", "At dawn the horn blew. Everyone ran for their trench. Sōta went back for the pot. He never made it."),
        L(B, "Gonta, onu geri ben yolladım sanıyor. Ben altı yıldır onun yolladığını sanıyordum. Bu akşam sana anlatırken düşündüm de... Belki ikimiz de yollamadık.",
          "Gonta thinks I sent him back. For six years I thought he did. Telling you this tonight, I wonder... Maybe neither of us did."),
    ], music="grief", after=["tale:log|story", "goal:reach|stall_leaf|3|tale_soup_judge", "objective:tale_soup_judge"])
    scene("tale_soup_judge", [
        L(G, "Eee? Tarif benim, değil mi? Söyle de duysun!", "Well? The recipe's mine, isn't it? Say it so he can hear!"),
    ], music="grief", choices=[
        C("truth", "\"Sōta'yı Banji yollamadı. Banji de seni suçluyordu. Çocuk kendi kararıyla dönmüş.\"", "\"Banji didn't send Sōta back. He blamed you too. The boy went back on his own.\"",
          next="tale_soup_truth", do=["light:1"], remember=True),
        C("pot", "\"Bir kazan daha koyun ortaya. Üç kaşıkla.\"", "\"Put one pot in the middle again. With three spoons.\"", next="tale_soup_one", do=["light:1"], remember=True),
        C("lie", "\"Tarif senin. Banji de kabul etti.\"", "\"The recipe is yours. Banji admitted it.\"", next="tale_soup_lie", do=["shadow:1"], remember=True),
    ])
    scene("tale_soup_truth", [
        L(N, "Gonta'nın kepçesi havada kalıyor. Uzun süre.", "Gonta's ladle stops in the air. For a long time."),
        L(G, "Altı yıl... Altı yıl boyunca her sabah o adama bağırmak için kalktım yataktan.", "Six years... For six years I got out of bed every morning so I could shout at that man."),
        L(B, "Ben de sana bağırmak için.", "And I so I could shout at you."),
        L(N, "Yolun ortasındaki sıraya oturuyorlar. Aralarında bir kişilik boşluk bırakıyorlar.", "They sit down on the bench in the middle of the road. Between them they leave room for one."),
    ], music="grief", after=["tale:log|truth", "item:minecraft:mushroom_stew|2", "tale:done"])
    scene("tale_soup_one", [
        L(G, "Üç kaşık mı? Üçüncüsü kim?", "Three spoons? Who's the third for?"),
        L(B, "Kim olduğunu biliyorsun.", "You know who."),
        L(N, "Kazan bir saat kaynıyor. O bir saat boyunca tuz yüzünden dört kez kavga ediyorlar. Çorba bu yolda içtiğin en güzel şey.",
          "The pot boils for an hour. In that hour they fight four times over the salt. The soup is the best thing you've had on this road."),
        L(G, "Yarın yine gel. Tuzu ona bırakmam.", "Come back tomorrow. I won't let him near the salt."),
    ], music="home", after=["tale:log|one", "item:minecraft:mushroom_stew|2", "tale:done"])
    scene("tale_soup_lie", [
        L(G, "HA! Duydun mu, Banji?", "HA! Did you hear that, Banji?"),
        L(N, "Banji sana bakıyor. Bir şey söylemiyor. Tabelasını indiriyor, kazanı yolun ortasına bırakıyor ve doğuya doğru yürüyor.",
          "Banji looks at you. He says nothing. He takes down his sign, leaves the pot in the middle of the road and walks off to the east."),
        L(G, "Kazandım... Banji? Nereye? Öğlene müşteri gelecek. ...Banji?", "I won... Banji? Where are you going? There'll be customers at noon. ...Banji?"),
    ], music="grief", after=[f"gone:{B}", "tale:log|lie", "tale:done"])

    # ------------------------------------------------------------------ 2. the soldier in the mine
    D, NA = "deserter", "nanami"
    HOME = f"npc:{NA}|MOEGI_KAZAMATSURI|camp_child|who.nanami|still|"
    scene("tale_deserter_intro", [
        L(NA, "Şşt. Hayaletlerden korkar mısın?", "Psst. Are you afraid of ghosts?"),
        L(NA, "Geceleri eski madende biri ağlıyor. Ekmeğimizi de o yiyor. Annem fare diyor.", "Someone cries in the old mine at night. He eats our bread too. Mum says it's rats."),
        L(N, "Cebinden tahtadan yontulmuş küçücük bir kuş çıkarıyor.", "She takes a tiny bird, carved from wood, out of her pocket."),
        L(NA, "Ama fareler ekmeğin yerine bunu bırakmaz ki.", "But rats don't leave these where the bread was."),
    ], music="stealth", choices=[
        C("go", "\"Hayaletine bir bakayım.\"", "\"I'll have a look at your ghost.\"", remember=True,
          do=["tale:start", "goal:touchall|mine_clue|3|tale_deserter_clues", "objective:tale_deserter_clues"]),
        C("no", "\"Şimdi olmaz.\"", "\"Not now.\""),
    ])
    scene("tale_deserter_clues", [
        L(N, "Boş ekmek fıçısı. Yola düşürülmüş bir fener; dibinde Yaprak ordusunun damgası. Rayların bittiği yerde derin bir ayak izi, yanında sürüklenmiş bir ikincisi.",
          "An empty bread barrel. A lantern dropped on the path, the Leaf army's stamp on its base. Where the rails end, one deep footprint and a second one, dragged beside it."),
        L(Y, "Hayaletler topallamaz.", "Ghosts don't limp.", key="you_1"),
        L(N, "İzler batıdaki eski galeriye gidiyor. Oradaki, gündüz ortaya çıkmayacak.", "The tracks lead to the old gallery in the west. Whoever is there won't show himself by day."),
    ], music="stealth", after=["tale:log|clues", f"npc:{D}|TETSUMA_SARUTOBI|mine_den|who.{D}|still|", "goal:night|tale_deserter_den|mine_den|9", "objective:tale_deserter_den"])
    scene("tale_deserter_den", [
        L(D, "Feneri indir, gözüm alışık değil. ...Seni o küçük kız mı yolladı? Kuşları beğendi mi?", "Lower the light, my eyes aren't used to it. ...Did the little girl send you? Did she like the birds?"),
        L(D, "Adım Jinpei. Yaprak'ın üçüncü bölüğü. Listelere öldü diye yazmışlar. Doğru yazmışlar.", "My name is Jinpei. The Leaf's third company. They wrote me down as dead. They wrote it right."),
        L(D, "Savaşın üçüncü kışında bize bir mektup okudular. Dağın eteğindeki köy, Kum'un casuslarını saklıyormuş. İsimler, tarihler, mühür... Hepsi tamamdı. Yakın, dediler.",
          "In the third winter of the war they read us a letter. The village at the foot of the mountain was hiding the Sand's spies. Names, dates, a seal... It was all there. Burn it, they said."),
        L(D, "Casus yoktu. Şifacılar vardı. Kurogane'ler.", "There were no spies. There were healers. The Kuroganes."),
    ], music="grief", after=["branch:hana_by|tale_deserter_hana|tale_deserter_alone"])
    scene("tale_deserter_hana", [
        L(N, "Arkanda bir şey yere düşüyor. Hana'nın ilaç çantası.", "Something falls to the ground behind you. Hana's medicine bag."),
        L(H, "Kurogane benim adım.", "Kurogane is my name."),
        L(H, "İkinci ev. Mavi kapılı olan. Annem içerideydi.", "The second house. The one with the blue door. My mother was inside."),
        L(D, "...Mavi kapı. Bağırıyorlardı. Elimdeki meşaleyi attım, silahımı attım, kaçtım. Kapıyı açabilirdim. Açmadım. Her gece o kapının önündeyim.",
          "...The blue door. They were shouting. I threw down my torch, I threw down my sword, and I ran. I could have opened that door. I didn't. Every night I'm standing in front of it."),
        L(N, "Hana'nın eli boynundaki ipte. Konuşmuyor. Sana bakıyor.", "Hana's hand is on the cord round her neck. She doesn't speak. She looks at you."),
    ], music="grief", do=["flag:hana_met_jinpei"], after=["branch:noflag:akari_revealed|tale_deserter_w|tale_deserter_choice"])
    scene("tale_deserter_alone", [
        L(N, "Kurogane. Hana'nın soyadı. Mektubu, mührü, tarihleri hatırlamaya çalışıyorsun. Hatırlamaktan korkuyorsun.",
          "Kurogane. Hana's family name. You try to remember the letter, the seal, the dates. You are afraid you will."),
        L(D, "Mavi kapılı bir ev vardı. İçeriden bağırıyorlardı. Meşaleyi attım ve kaçtım. Kapıyı açabilirdim. Açmadım.",
          "There was a house with a blue door. They were shouting inside. I threw down the torch and ran. I could have opened that door. I didn't."),
    ], music="grief", after=["branch:noflag:akari_revealed|tale_deserter_w|tale_deserter_choice"])
    scene("tale_deserter_w", [
        L(W, "Ne düzgün bir mektupmuş. İsimler, tarihler, mühür... İnsanlar mührü görünce soru sormayı bırakıyor. Değil mi?",
          "What a tidy letter. Names, dates, a seal... Show people a seal and they stop asking questions. Don't they?"),
    ], music="grief", next="tale_deserter_choice")
    scene("tale_deserter_choice", [
        L(D, "Ne yapacaksan yap. Kaçacak bacağım kalmadı.", "Do what you came to do. I've no leg left to run on."),
    ], music="grief", choices=[
        C("stay", "\"Kampta el lazım. Ekmeğini çalmasın, hak etsin.\"", "\"The camp needs hands. Let him earn his bread, not steal it.\"", next="tale_deserter_stay",
          do=["light:1", "flag:deserter_stays"], remember=True),
        C("judge", "\"Bunu Hokage'nin önünde anlatacaksın.\"", "\"You'll tell this before the Hokage.\"", next="tale_deserter_judge", do=["flag:deserter_judged"], remember=True),
        C("leave", "\"Git. Bu kampa bir daha yaklaşma.\"", "\"Go. Never come near this camp again.\"", next="tale_deserter_leave", do=["shadow:1", "flag:deserter_gone"], remember=True),
    ])
    scene("tale_deserter_stay", [
        L(D, "Beni aralarına mı alacaklar? Ne yaptığımı bile bile?", "They'd take me in? Knowing what I did?"),
        L(N, "\"Söyleyeceksin,\" diyorsun. \"Her birine. Sonra çatıları onaracaksın.\"", "\"You'll tell them,\" you say. \"Every one of them. Then you'll mend the roofs.\""),
    ], music="grief", after=["tale:log|stay", f"npc:{D}|TETSUMA_SARUTOBI|camp_work|who.{D}|still|", HOME, "goal:reach|camp_child|6|tale_deserter_end_stay", "objective:tale_deserter_back"])
    scene("tale_deserter_judge", [
        L(D, "Yıllardır kendi kendime anlatıyorum. Bir kez de birine anlatayım.", "For years I've been telling it to myself. Let me tell it to someone, once."),
        L(N, "Bastonunu alıyor. Çıkarken dönüp galeriye bakmıyor.", "He picks up his stick. On the way out he doesn't look back at the gallery."),
    ], music="grief", after=["tale:log|judge", f"gone:{D}", HOME, "goal:reach|camp_child|6|tale_deserter_end_judge", "objective:tale_deserter_back"])
    scene("tale_deserter_leave", [
        L(D, "Nereye? ...Haklısın. Sormaya hakkım yok.", "Where? ...You're right. I've no right to ask."),
        L(N, "Topallayarak karanlığa karışıyor. Samanın üstünde yarım kalmış bir kuş duruyor.", "He limps off into the dark. On the straw lies a bird, half carved."),
    ], music="grief", after=["tale:log|leave", f"gone:{D}", HOME, "goal:reach|camp_child|6|tale_deserter_end_leave", "objective:tale_deserter_back"])
    scene("tale_deserter_end_stay", [
        L(NA, "Hayalet çatımızı yapıyor! Adı da Jinpei'ymiş!", "The ghost is mending our roof! And his name's Jinpei!"),
        L(N, "Kampın bir köşesinden çekiç sesi geliyor. Kimse onunla konuşmuyor. Ama akşam çadırının önüne bir ekmek bırakıyorlar.",
          "From a corner of the camp comes the sound of a hammer. No one speaks to him. But in the evening they leave a loaf in front of his tent."),
    ], music="home", after=["tale:done", "branch:hana_by|tale_deserter_last|tale_deserter_none"])
    scene("tale_deserter_end_judge", [
        L(NA, "Hayalet gitti mi? ...Kuş yapmayı öğretecekti belki.", "Is the ghost gone? ...Maybe he'd have taught me to make birds."),
        L(N, "Haftalar sonra kampa bir haber gelir: Yaprak, yakılan Kurogane köyünün adını deftere yazmış. İlk kez.",
          "Weeks later word will reach the camp: the Leaf has written the name of the burned Kurogane village in its ledger. For the first time."),
    ], music="home", after=["tale:done", "branch:hana_by|tale_deserter_last|tale_deserter_none"])
    scene("tale_deserter_end_leave", [
        L(NA, "Bu sabah ekmek yerindeydi. Kuş yoktu.", "The bread was still there this morning. There wasn't any bird."),
        L(N, "Bunu üzgün mü söylüyor, sevinçli mi, anlayamıyorsun.", "You can't tell whether she's sad or glad about it."),
    ], music="grief", after=["tale:done", "branch:hana_by|tale_deserter_last|tale_deserter_none"])
    scene("tale_deserter_last", [
        L(H, "Kimin yaktığını öğrenince rahatlarım sanıyordum. Meşaleyi tutanı buldum. Ama mektubu yazanı bulamadım.",
          "I thought I'd feel better once I knew who burned it. I found the one who held the torch. But not the one who wrote the letter."),
        L(N, "Kolundaki mühür yanıyor.", "The seal on your arm burns."),
    ], music="grief")
    scene("tale_deserter_none", [
        L(N, "Hana burada olsaydı ne derdi? Bunu ona hiç soramayacaksın.", "What would Hana have said, had she been here? You'll never be able to ask her."),
    ], music="grief")

    # ------------------------------------------------------------------ 3. two mothers, one grave
    K, T, KE = "kiyo", "tomoe", "kenji"
    scene("tale_mothers_intro", [
        L(N, "Kızıl Ova'daki toplu mezarın başında iki kadın duruyor. Birinin omzunda Taş'ın gri şalı var, öbürünün kolunda Yaprak'ın yas bandı. Birbirlerine bakmıyorlar.",
          "Two women stand at the mass grave on the Red Plain. One wears the grey shawl of the Stone, the other the Leaf's mourning band. They don't look at each other."),
        L(K, "Buradaki çocuk benim oğlum. Ryō. On yedi yaşında. Sağ elinde bir yanık izi vardı.", "The boy in here is my son. Ryō. Seventeen years old. He had a burn scar on his right hand."),
        L(T, "Haru'nun da sağ elinde yanık vardı. O da on yedisindeydi. O çocuk benim.", "Haru had a burn on his right hand too. He was seventeen too. That boy is mine."),
        L(KE, "Kırk iki kişinin içinde eli yanık bir tek çocuk vardı. Bir tek. İkisine de söyledim. Keşke susaydım.", "Among the forty-two there was one boy with a burned hand. Only one. I told them both. I wish I'd kept quiet."),
        L(N, "Kırk iki kişi. Hepsini buraya kimin getirdiğini artık biliyorsun.", "Forty-two people. You know now who brought them all here."),
        L(KE, "Yağmacılar taşıyamadıklarını ovaya saklardı. Çocuğun eşyası hâlâ oralarda olabilir. Benim gözlerim seçmiyor artık.",
          "The looters used to hide on the plain what they couldn't carry. The boy's things may still be out there. My eyes can't make them out any more."),
    ], music="grief", do=[f"npc:{T}|NATSUHI|field_grave2|who.{T}|still|", f"npc:{KE}|GENZAN_IWAGANE|field_grave3|who.{KE}|still|"], choices=[
        C("help", "\"Ben ararım.\"", "\"I'll look.\"", do=["tale:start", "goal:touchall|field_rel|3|tale_mothers_found", "objective:tale_mothers_search"], remember=True),
        C("no", "(Yüzlerine bakamıyorsun. Uzaklaş.)", "(You can't look them in the face. Walk away.)"),
    ])
    scene("tale_mothers_found", [
        L(N, "Sandıkta iki farklı ordunun düğmeleri, aynı ipe dizilmiş. Testide bir çift eldiven; sağ teki yanık. Fıçının dibinde, beze sarılı tahta bir at.",
          "In the chest, buttons from two different armies, strung on one thread. In the jar a pair of gloves, the right one burned. At the bottom of the barrel, wrapped in cloth, a wooden horse."),
        L(N, "Atın karnına bıçakla kazınmış: \"Haru'ya. Elini yaktığım için özür dilerim. Ben de yaktım, ödeştik. Ryō.\"",
          "Cut into the horse's belly with a knife: \"To Haru. Sorry I burned your hand. I burned mine too, so we're even. Ryō.\""),
        L(Y, "Karşı siperlerdeydiler. Arkadaş olmuşlar.", "They were in opposite trenches. They became friends.", key="you_1"),
        L(N, "Atı taşıyan Haru'ydu. Öyleyse eli yanık çocuk Haru. Ryō da orada, ama eldivenini çıkarmadan gömmüşler onu; kırk bir kişiden biri.",
          "Haru was the one who carried the horse. So the boy with the burned hand is Haru. Ryō is there too, but they buried him with his gloves on; one of the forty-one."),
    ], music="grief", after=["tale:log|found", "goal:reach|field_grave|6|tale_mothers_choice", "objective:tale_mothers_back"])
    scene("tale_mothers_choice", [
        L(K, "Buldun mu? Söyle. O benim oğlum mu?", "Did you find anything? Tell me. Is he my son?"),
        L(N, "Tahta at cebinde. İki kadın da ellerine bakıyor.", "The wooden horse is in your pocket. Both women are watching your hands."),
    ], music="grief", choices=[
        C("truth", "Atı çıkar, yazıyı oku.", "Take out the horse. Read them the words.", next="tale_mothers_truth", do=["flag:mothers_truth"], remember=True),
        C("mercy", "\"Bilinemiyor. İkinizin de oğlu olabilir.\"", "\"There's no way to know. He could be either's son.\"", next="tale_mothers_mercy", do=["flag:mothers_mercy"], remember=True),
        C("confess", "\"Onları buraya getiren mektupları ben yazdım.\"", "\"I wrote the letters that brought them here.\"", next="tale_mothers_cant", cond="noflag:mothers_cant"),
    ])
    scene("tale_mothers_cant", [
        L(N, "Ağzını açıyorsun. Söylesen ikisi de bir an için oğullarını unutup sana bakacak. Bir isim, bir yüz, nefret edecek biri.",
          "You open your mouth. If you say it, both will forget their sons for a moment and look at you. A name, a face, someone to hate."),
        L(N, "Bu onların yasını hafifletmez. Seninkini hafifletir. Susuyorsun.", "It would not lighten their grief. It would lighten yours. You stay silent."),
    ], music="grief", do=["flag:mothers_cant"], next="tale_mothers_choice")
    scene("tale_mothers_truth", [
        L(N, "Yazıyı sesli okuyorsun. Tomoe elini ağzına kapatıyor. Kiyo'nun yüzünde hiçbir şey kıpırdamıyor.",
          "You read the words aloud. Tomoe covers her mouth. Nothing moves in Kiyo's face."),
        L(K, "Demek benimki ötekilerden biri. Hangisi olduğunu hiç bilemeyeceğim.", "So mine is one of the others. I'll never know which."),
        L(T, "...Oğlumun elini yakan çocuk. Oğluma at yontan çocuk.", "...The boy who burned my son's hand. The boy who carved him a horse."),
        L(T, "Taşa iki isim yazılsın. Haru yalnız yatmasın.", "Put two names on the stone. Haru shouldn't lie alone."),
    ], music="grief", after=["tale:log|truth", "goal:reach|field_boy|5|tale_mothers_end_truth", "objective:tale_mothers_grave"])
    scene("tale_mothers_mercy", [
        L(K, "Bilinemiyor...", "No way to know..."),
        L(T, "Öyleyse ikimizin.", "Then he's ours. Both of ours."),
        L(KE, "Cebindekini gördüm, evlat. Bir şey demeyeceğim. Ama ağırdır; bilesin.", "I saw what's in your pocket, son. I won't say a word. But it's heavy. You should know that."),
    ], music="grief", after=["tale:log|mercy", "goal:reach|field_boy|5|tale_mothers_end_mercy", "objective:tale_mothers_grave"])
    scene("tale_mothers_end_truth", [
        L(N, "Yığının yanında ayrı bir taş: Haru. Ryō. Kiyo, tahta atı Tomoe'nin avucuna bırakıyor, sonra vazgeçip geri alıyor, sonra yine veriyor.",
          "A stone of its own beside the mound: Haru. Ryō. Kiyo lays the wooden horse in Tomoe's palm, then takes it back, then gives it again."),
        L(K, "Baharda ben getiririm onu. Güzün sen. Olur mu?", "I'll bring it in spring. You in autumn. Will that do?"),
        L(T, "Olur.", "It will."),
        L(N, "İki kişinin daha adı var artık. Ötekiler hâlâ bekliyor.", "Two more of them have names now. The others are still waiting."),
    ], music="grief", after=["gone:kiyo", "gone:tomoe", "tale:done"])
    scene("tale_mothers_end_mercy", [
        L(N, "Yığının yanında ayrı bir taş. Üstünde isim yok. İki kadın yan yana diz çöküyor; ikisi de kendi oğluna.",
          "A stone of its own beside the mound. No name on it. The two women kneel side by side, each before her own son."),
        L(N, "Gittiklerinde atı bir kez daha çıkarıp okuyorsun. \"Ödeştik.\" Bunu senden başka kimse bilmeyecek. Bir sır daha.",
          "When they've gone you take out the horse and read it once more. \"We're even.\" No one but you will ever know. One more secret."),
    ], music="grief", after=["gone:kiyo", "gone:tomoe", "tale:done"])

    # ------------------------------------------------------------------ 4. the clerk's face
    GO, M = "wit_cloud", "mio"
    scene("tale_clerk_intro", [
        L(N, "Rüzgâr kayasının dibindeki duvar kömürle çizilmiş yüzlerle dolu. Yüzlercesi, hepsi aynı adam. Hepsinin gözleri boş.",
          "The wall at the foot of the wind rock is covered in faces drawn in charcoal. Hundreds, all the same man. The eyes are blank in every one."),
        L(GO, "Mektubu getiren çocuk. ...Kızım bir kez geldi. Duvarın öbür yanında durdu. Hain bir babayla konuşmak zor.", "The one who brought the letter. ...My daughter came once. She stood on the other side of the wall. It's hard to talk to a traitor for a father."),
        L(GO, "Doğruyu bir tek o katip biliyor. Yüzünü çizebilsem bulurlardı onu. Gözlerini bir türlü çıkaramıyorum.", "Only that clerk knows the truth. If I could draw his face they'd find him. I can never get the eyes."),
        L(N, "Kaşlar doğru. Çene doğru. Kâğıtların başında durduğun o sabahı hatırlıyorsun: bu senin eski yüzün.", "The brows are right. The jaw is right. You remember that morning, standing over the papers: this is your old face."),
        L(AK, "Söylesene, baba. \"O katip benim\" de. ...Diyemezsin. Sen ancak mektup yazarsın.", "Go on, Dad. Say \"I'm that clerk.\" ...You can't. All you can do is write letters."),
    ], music="tension", choices=[
        C("fix", "\"Dosyana bir daha bakacağım.\"", "\"I'm going to look at your file again.\"", remember=True,
          do=["tale:start", "guards:guard|CLOUD_CHUNIN|cloud_records|5", "goal:sneak|cloud_records|3|guard|tale_clerk_file|tale_clerk_caught", "objective:tale_clerk_sneak"]),
        C("no", "(Bir şey söylemeden git.)", "(Leave without a word.)"),
    ])
    scene("tale_clerk_caught", [
        L("guard", "Dur orada! Kayıtlara izinsiz girilmez!", "Stop right there! No one enters the records without leave!"),
    ], music="tension", after=["hostile:guard", "goal:clear|guard|tale_clerk_file", "objective:fight"])
    scene("tale_clerk_file", [
        L(N, "Dosya hâlâ kürsüde. Kendi el yazın. Her satırını hatırlıyorsun; en iyi işlerinden biriydi.", "The file is still on the lectern. Your own handwriting. You remember every line; it was some of your best work."),
        L(AK, "Ne güzel yazmışsın. Bir adamın altı yılı, tek sayfada.", "How beautifully you wrote it. Six years of a man's life on a single page."),
        L(N, "Mürekkep var. Lamba da var.", "There is ink. There is also a lamp."),
    ], music="tension", do=["gone:guard"], choices=[
        C("write", "Altına yaz: \"Kanıtları ben uydurdum. Gōra suçsuzdur. — Katip\"", "Write below it: \"I forged the evidence. Gōra is innocent. — The clerk\"", next="tale_clerk_wrote",
          do=["light:1", "flag:clerk_wrote"], remember=True),
        C("burn", "Dosyayı yak. Dosya yoksa suç da yok.", "Burn the file. No file, no crime.", next="tale_clerk_burned", remember=True),
    ])
    scene("tale_clerk_wrote", [
        L(N, "Hayatında ilk kez, yazdığın bir şey baştan sona doğru.", "For the first time in your life, something you've written is true from beginning to end."),
        L(AK, "Adını yazmadın.", "You didn't sign your name."),
    ], music="grief", after=["tale:log|wrote", "goal:reach|cloud_wit|5|tale_clerk_free", "objective:tale_clerk_back"])
    scene("tale_clerk_burned", [
        L(N, "Kâğıt kıvrılıyor, kararıyor. Uydurduğun her şey gidiyor. Onu temize çıkaracak tek kanıt da.", "The paper curls and blackens. Everything you made up is gone. So is the only thing that could have cleared him."),
        L(AK, "İşte benim babam. Yak, gitsin.", "That's my dad. Burn it and it's gone."),
    ], music="grief", after=["tale:log|burned", "goal:reach|cloud_wit|5|tale_clerk_free", "objective:tale_clerk_back"])
    scene("tale_clerk_free", [
        L(N, "Bir gardiyan Gōra'nın zincirini çözüyor. \"Raikage'nin emri,\" diyor, gözlerini kaçırarak.", "A guard is unlocking Gōra's chain. \"Raikage's orders,\" he says, looking away."),
    ], music="grief", after=["branch:flag:clerk_wrote|tale_clerk_free_true|tale_clerk_free_ash"])
    scene("tale_clerk_free_true", [
        L(GO, "Bir itiraf çıkmış. İmzası yok. \"Katip\" yazıyormuş, o kadar.", "A confession turned up. No signature. \"The clerk,\" it says. That's all."),
        L(N, "Parmaklarındaki mürekkebe bakıyor. Sonra yüzüne. Uzun uzun.", "He looks at the ink on your fingers. Then at your face. For a long time."),
        L(GO, "Yok... Yüzün başka. O değilsin.", "No... Your face is different. You're not him."),
    ], music="grief", choices=[
        C("dead", "\"O katip öldü.\"", "\"That clerk is dead.\"", next="tale_clerk_dead", remember=True),
        C("quiet", "(Ellerini arkana sakla. Sus.)", "(Hide your hands behind your back. Say nothing.)", next="tale_clerk_quiet", remember=True),
    ])
    WALK = [f"npc:{M}|KARUI|cloud_mio|who.{M}|still|", f"follow:{GO}", f"goal:escort|{GO}|cloud_mio|7|tale_clerk_mio", "objective:tale_clerk_escort"]
    scene("tale_clerk_dead", [
        L(GO, "Öyle mi. Öldüyse rahat uyusun. Yaşıyorsa...", "Is he. If he's dead, let him rest. If he's alive..."),
        L(GO, "Yaşıyorsa da bir gün uyuyabilsin. Altı yıl düşündüm, başka bir şey dileyemedim. Hadi, beni kızıma götür.",
          "If he's alive, may he sleep one day too. I had six years to think, and I couldn't wish for anything else. Come, take me to my daughter."),
    ], music="grief", after=WALK)
    scene("tale_clerk_quiet", [
        L(GO, "Kâğıt işi insanın elini kirletir. Bilirim.", "Paperwork dirties the hands. I know."),
        L(N, "Bildiğini mi söylüyor, yoksa yalnızca konuşuyor mu, anlayamıyorsun. Sormuyorsun.", "Whether he is telling you he knows, or only talking, you cannot tell. You don't ask."),
        L(GO, "Yolu unuttum. Beni kızıma götürür müsün?", "I've forgotten the way. Will you take me to my daughter?"),
    ], music="grief", after=WALK)
    scene("tale_clerk_free_ash", [
        L(GO, "Dosyam yanmış. Dosya yok, mahkûm da yok, diyorlar. Suçsuz da değilim, suçlu da. Hiçbir şeyim.", "My file burned. No file, no prisoner, they say. I'm not innocent, not guilty. I'm nothing."),
        L(GO, "Olsun. Beni kızıma götür. Kapıyı açarsa ne diyeceğimi yolda düşünürüm.", "So be it. Take me to my daughter. If she opens the door, I'll think of what to say on the way."),
    ], music="grief", after=WALK)
    scene("tale_clerk_mio", [
        L(N, "Mio onu uzaktan görüyor. Elindeki kova yere düşüyor.", "Mio sees him from afar. The bucket drops from her hand."),
    ], music="home", after=["branch:flag:clerk_wrote|tale_clerk_mio_true|tale_clerk_mio_ash"])
    scene("tale_clerk_mio_true", [
        L(M, "Meydanda okudular. Suçsuz dediler. Herkesin önünde.", "They read it out in the square. Innocent, they said. In front of everyone."),
        L(M, "Ben sana altı yıl... Bir kez bile...", "For six years I never... not even once..."),
        L(GO, "Bir mektup yazdın. Tek kelime. Bana yetti.", "You wrote me a letter. One word. It was enough."),
        L(N, "Sarılıyorlar. Gōra'nın cebinden bir kömür parçası düşüyor. Eğilip almıyor.", "They hold each other. A piece of charcoal falls from Gōra's pocket. He doesn't bend to pick it up."),
    ], music="home", after=["tale:log|true"], next="tale_clerk_end")
    scene("tale_clerk_mio_ash", [
        L(M, "Dosya yanmış diyorlar. Suçsuz musun yani?", "They say the file burned. So are you innocent?"),
        L(GO, "Öyleyim. Ama kanıtlayamam.", "I am. But I can't prove it."),
        L(N, "Mio uzun süre kapıda duruyor. Komşular pencereden bakıyor. Sonra kenara çekiliyor.", "Mio stands in the doorway for a long time. The neighbours watch from their windows. Then she steps aside."),
        L(M, "...İçeri gel. Yemek soğuyor.", "...Come in. The food's getting cold."),
    ], music="home", after=["tale:log|ash"], next="tale_clerk_end")
    scene("tale_clerk_end", [
        L(N, "Kapı kapanıyor. İçeriden önce sessizlik, sonra iki kişinin aynı anda konuşan sesi geliyor.", "The door closes. From inside comes silence at first, and then two voices speaking at once."),
        L(AK, "Birinin kızı babasına kavuştu. Ne güzel.", "Someone's daughter got her father back. How lovely."),
        L(AK, "Ben hâlâ buradayım, baba.", "I'm still here, Dad."),
    ], music="grief", after=[f"gone:{GO}", f"gone:{M}", "tale:done"])

    OBJECTIVES.update({
        "tale_soup_night": ("Hava kararınca tezgâhların yanında ol (%s blok, %s).", "Be by the stalls after dark (%s blocks, %s)."),
        "tale_soup_sneak": ("Çömelerek Banji'nin kazanına yaklaş; seni görmesin (%s blok, %s).", "Crouch and creep up to Banji's pot; don't let him see you (%s blocks, %s)."),
        "tale_soup_gather": ("Banji'nin çorbası için patates ve mantar topla.", "Gather potatoes and mushrooms for Banji's soup."),
        "tale_soup_judge": ("Gonta'ya kararını söyle (%s blok, %s).", "Give Gonta your verdict (%s blocks, %s)."),
        "tale_deserter_clues": ("Kampın çevresinde hayaletin izlerini ara, bulduklarına sağ tıkla (%s blok, %s).", "Search round the camp for the ghost's tracks and right-click what you find (%s blocks, %s)."),
        "tale_deserter_den": ("Gece eski galeriye gir (%s blok, %s).", "Enter the old gallery at night (%s blocks, %s)."),
        "tale_deserter_back": ("Nanami'nin yanına dön (%s blok, %s).", "Go back to Nanami (%s blocks, %s)."),
        "tale_mothers_search": ("Yağmacıların ovaya sakladığı eşyaları bul, sağ tıkla (%s blok, %s).", "Find what the looters hid on the plain and right-click it (%s blocks, %s)."),
        "tale_mothers_back": ("Annelerin yanına dön (%s blok, %s).", "Go back to the mothers (%s blocks, %s)."),
        "tale_mothers_grave": ("Yeni taşın başına git (%s blok, %s).", "Go to the new stone (%s blocks, %s)."),
        "tale_clerk_sneak": ("Çömelerek kayıt kulübesine gir; nöbetçilere görünme (%s blok, %s).", "Crouch into the records hut; don't let the sentries see you (%s blocks, %s)."),
        "tale_clerk_back": ("Gōra'nın yanına dön (%s blok, %s).", "Go back to Gōra (%s blocks, %s)."),
        "tale_clerk_escort": ("Gōra'yı kızı Mio'ya götür (%s blok, %s).", "Take Gōra to his daughter Mio (%s blocks, %s)."),
    })
    EXTRA.update({
        "who.cook_leaf": ("Usta Gonta", "Master Gonta"), "who.cook_cloud": ("Usta Banji", "Master Banji"), "who.deserter": ("Jinpei", "Jinpei"),
        "who.kiyo": ("Kiyo", "Kiyo"), "who.tomoe": ("Tomoe", "Tomoe"),
        "tale.rumour": ("Yeni söylenti: %1$s. Görev günlüğüne yazıldı.", "New rumour: %1$s. Written in your quest journal."),
        "tale.started": ("Yeni görev: %1$s", "New quest: %1$s"),
        "tale.finished": ("Görev tamamlandı: %1$s (+%2$s ryo)", "Quest completed: %1$s (+%2$s ryo)"),
        "tale.failed": ("Görev başarısız: %1$s", "Quest failed: %1$s"),
        "tale.soup.title": ("Çorba Savaşı", "The Soup War"),
        "tale.soup.where": ("Beş Yol Kavşağı", "Crossroads of the Five Roads"),
        "tale.soup.go": ("Kavşaktaki çorbacılara uğra.", "Drop by the soup sellers at the crossroads."),
        "tale.soup.rumour": ("Beş Yol Kavşağı'nda iki yaşlı aşçı, aynı çorba yüzünden altı yıldır birbirine bağırıyormuş. Yolcular çorbayı beğeniyor, kavgayı daha çok beğeniyor.",
                             "At the Crossroads of the Five Roads two old cooks have been shouting at each other over the same soup for six years. Travellers like the soup, and the quarrel even better."),
        "tale.soup.log.spy": ("Gonta'ya söz verdim: gece Banji'nin kazanında ne kaynadığına bakacağım.", "I promised Gonta I'd find out what boils in Banji's pot at night."),
        "tale.soup.log.honest": ("Tatmadan karar vermem. Banji'nin eksik malzemesini bulacağım.", "I won't judge without tasting. I'll find what Banji is missing."),
        "tale.soup.log.story": ("Mesele çorba değilmiş. Bir kış gecesi iki düşman siper aynı kazandan yemiş. Kazanı ortaya koyan çocuk, Sōta, şafakta ölmüş. İki aşçı da altı yıldır birbirini suçluyor.",
                                "It was never about the soup. One winter night two enemy trenches ate from one pot. Sōta, the boy who put it there, died at dawn. For six years each cook has blamed the other."),
        "tale.soup.log.truth": ("Onlara gerçeği söyledim. Artık aynı sırada oturuyorlar ve aralarında bir kişilik yer bırakıyorlar.", "I told them the truth. Now they share one bench and leave room on it for a third."),
        "tale.soup.log.one": ("Aynı kazanı yeniden kaynattılar, üç kaşıkla. Tuz yüzünden hâlâ kavga ediyorlar. Bu iyi bir şey.", "They boiled the same pot again, with three spoons. They still fight over the salt. That's a good thing."),
        "tale.soup.log.lie": ("Gonta'ya duymak istediğini söyledim. Banji gitti. Gonta kazandı ve karşısında bağıracak kimse kalmadı.", "I told Gonta what he wanted to hear. Banji left. Gonta won, and has no one left to shout at."),
        "tale.deserter.title": ("Madendeki Hayalet", "The Ghost in the Mine"),
        "tale.deserter.where": ("Eski maden kampı", "The old mine camp"),
        "tale.deserter.go": ("Kampta Nanami'yle konuş.", "Talk to Nanami in the camp."),
        "tale.deserter.rumour": ("Maden kampındaki çocuklar geceleri dağın ağladığını söylüyor. Kaybolan her ekmeğin yerinde tahtadan bir kuş buluyorlarmış.",
                                 "The children in the mine camp say the mountain cries at night. Wherever a loaf goes missing, they find a wooden bird."),
        "tale.deserter.log.clues": ("Hayaletin bir bacağı topal, feneri de Yaprak ordusundan. Batıdaki eski galeride saklanıyor.", "The ghost limps, and his lantern is Leaf army issue. He hides in the old gallery to the west."),
        "tale.deserter.log.stay": ("Jinpei, Hana'nın köyünü yakan bölüktenmiş; kapıyı açmadan kaçmış. Kampta kalıp ekmeğini hak edecek.", "Jinpei was in the company that burned Hana's village; he ran without opening the door. He'll stay in the camp and earn his bread."),
        "tale.deserter.log.judge": ("Jinpei, Hana'nın köyünü yakan bölüktenmiş. Bunu Hokage'nin önünde anlatmaya gitti.", "Jinpei was in the company that burned Hana's village. He has gone to tell it before the Hokage."),
        "tale.deserter.log.leave": ("Jinpei, Hana'nın köyünü yakan bölüktenmiş. Onu karanlığa yolladım.", "Jinpei was in the company that burned Hana's village. I sent him off into the dark."),
        "tale.mothers.title": ("İki Anne, Bir Mezar", "Two Mothers, One Grave"),
        "tale.mothers.where": ("Kızıl Ova", "The Red Plain"),
        "tale.mothers.go": ("Kızıl Ova'daki toplu mezara git.", "Go to the mass grave on the Red Plain."),
        "tale.mothers.rumour": ("Mezarcı Kenji yolculara soruyormuş: Kızıl Ova'da iki kadın aynı mezarın başında bekliyor ve ikisi de içindekinin kendi oğlu olduğunu söylüyor.",
                                "Kenji the gravedigger has been asking travellers for help: two women are waiting at one grave on the Red Plain, and each says the boy in it is hers."),
        "tale.mothers.log.found": ("Eli yanık çocuk Haru'ymuş. Ryō adsız kırk bir kişiden biri. İki düşman askeri, iki arkadaş.", "The boy with the burned hand is Haru. Ryō is one of the nameless forty-one. Two enemy soldiers, two friends."),
        "tale.mothers.log.truth": ("Yazıyı okudum. Taşta şimdi iki isim var, tahta at da mevsim mevsim el değiştiriyor.", "I read them the words. There are two names on the stone now, and the wooden horse changes hands with the seasons."),
        "tale.mothers.log.mercy": ("Bilinemiyor dedim. İkisi de artık bir mezara ağlayabiliyor. Tahta at bende kaldı.", "I said there was no way to know. Both have a grave to weep at now. The wooden horse stayed with me."),
        "tale.clerk.title": ("Katibin Yüzü", "The Clerk's Face"),
        "tale.clerk.where": ("Bulut Köyü", "The Cloud Village"),
        "tale.clerk.go": ("Rüzgâr kayasının dibindeki Gōra'yı gör.", "See Gōra at the foot of the wind rock."),
        "tale.clerk.rumour": ("Bulut'un yaşlı mahkûmu hücre duvarına hâlâ aynı yüzü çiziyormuş: onu ihbar eden katibin yüzünü. O katibin kim olduğunu artık biliyorum.",
                              "The Cloud's old prisoner is still drawing the same face on his wall: the clerk who informed on him. I know now who that clerk was."),
        "tale.clerk.log.wrote": ("Dosyanın altına gerçeği yazdım. İmza yerine yalnızca \"Katip\" dedim.", "I wrote the truth at the bottom of the file. Instead of a name I put only \"The clerk\"."),
        "tale.clerk.log.burned": ("Dosyayı yaktım. Yalanım gitti, onu temize çıkaracak kanıt da.", "I burned the file. My lie is gone, and with it the proof that would have cleared him."),
        "tale.clerk.log.true": ("Gōra'nın suçsuz olduğunu meydanda okudular. Mio kapıyı açtı.", "They read out Gōra's innocence in the square. Mio opened the door."),
        "tale.clerk.log.ash": ("Gōra özgür ama adı temizlenmedi. Mio yine de kapıyı açtı.", "Gōra is free, but his name is not cleared. Mio opened the door all the same."),
    })
    EXTRA.update({   # the journal and the marker (client/StoryJournalScreen, client/StoryWay)
        "journal.title": ("GÖREVLER", "QUESTS"),
        "journal.empty": ("Henüz görev yok. Mühürlü Kol Bandı'na sağ tıklayarak hikayeyi başlat.", "No quests yet. Right-click the Sealed Armband to begin the story."),
        "journal.group.main": ("Ana Hikaye", "Main Story"), "journal.group.tale": ("Yan Görevler", "Side Quests"), "journal.group.path": ("Seçtiğin Yol", "Your Chosen Road"),
        "journal.group.side": ("Köy İşleri", "Village Errands"), "journal.group.heart": ("Gönül İşleri", "Matters of the Heart"),
        "journal.group.done": ("Tamamlananlar", "Completed"), "journal.group.failed": ("Kapananlar", "Closed"),
        "journal.follow": ("Takip et", "Track"), "journal.unfollow": ("Takibi bırak", "Stop tracking"), "journal.following": ("Takip ediliyor", "Tracked"),
        "journal.begin": ("Başla", "Begin"), "journal.pending": ("Sahneye dön", "Back to scene"),
        "journal.wait.night": ("Geceyi bekle", "Wait for night"), "journal.wait.day": ("Sabahı bekle", "Wait for morning"), "journal.wait.dawn": ("Şafağı bekle", "Wait for dawn"),
        "journal.finished": ("Tamamlandı", "Completed"), "journal.failed": ("Kapandı", "Closed"),
        "journal.path.white": ("Beş köyün güvenini kazanmak için yapabileceğin işlerden biri. Aynı anda tek bir göreve çıkabilirsin.", "One of the tasks that can win the five villages' trust. You can only be on one at a time."),
        "journal.path.red": ("Teşkilatına çekebileceğin biri. Aynı anda tek bir kişinin izini sürebilirsin.", "Someone you could draw into your organisation. You can only follow one trail at a time."),
        "journal.path.begin": ("Hazırsan başla; işaret seni oraya götürür.", "Begin when you are ready; the marker will lead you there."),
        "count.foes": ("Kalan düşman: %s", "Foes left: %s"),
        "count.hour.night": ("Geceyi bekliyor", "Waits for night"), "count.hour.day": ("Sabahı bekliyor", "Waits for morning"),
        "count.hour.dawn": ("Şafağı bekliyor", "Waits for dawn"), "count.hour.rain": ("Yağmuru bekliyor", "Waits for rain"),
        "wait.no": ("Şu an bekleyemezsin.", "You can't wait right now."), "wait.danger": ("Yakında düşman var; şimdi bekleyemezsin.", "There are foes near; you can't wait now."),
        "wait.done.night": ("Oturup havanın kararmasını bekliyorsun...", "You sit down and wait for dark..."),
        "wait.done.day": ("Oturup sabahı bekliyorsun...", "You sit down and wait for morning..."),
        "wait.done.dawn": ("Oturup şafağı bekliyorsun...", "You sit down and wait for dawn..."),
        "journal.now.0": ("Karanlık bir mağarada uyandım. Adım bile aklımda yok. Kolumda kimsenin tanımadığı bir mühür, içimde bir fısıltı var.", "I woke in a dark cave. I can't even remember my name. There's a seal on my arm that no one knows, and a whisper inside me."),
        "journal.now.1": ("Hana'yla yola çıktık. Beş köyden birinde bu mührü tanıyan biri olmalı.", "Hana and I have set out. Someone in one of the five villages must know this seal."),
        "journal.now.2": ("Köylerin çevresinde mavi ışıklar yanıyor ve her birinde benden bir parça var. Kage'ler ışıkların yerini biliyor.", "Blue lights burn near the villages, and in each there is a piece of me. The Kage know where they are."),
        "journal.now.3": ("Eski maden kampında Emi adında bir kadın kocasını bekliyor. Daiki savaşın son günü Kızıl Ova'daydı. Ona ne olduğunu bulacağım.", "In the old mine camp a woman named Emi waits for her husband. Daiki was on the Red Plain on the war's last day. I'll find out what became of him."),
        "journal.now.4": ("Mühür beni uyandığım mağaraya çağırıyor. Orada, hatırlamamayı seçtiğim ne varsa bekliyor.", "The seal is calling me back to the cave where I woke. Everything I chose not to remember is waiting there."),
        "journal.now.5": ("Artık kim olduğumu biliyorum. Savaşı ben başlattım. Geriye tek bir soru kaldı: Şimdi ne olacak?", "I know who I am now. I started the war. Only one question is left: what now?"),
        "journal.now.6": ("Yolumu seçtim.", "I have chosen my road."),
        "journal.now.6.red": ("Beş köy ailemi aldı. Ben de köyleri alacağım.", "The five villages took my family. I will take the villages."),
        "journal.now.6.white": ("Beş köyü birbirine düşürdüm. Şimdi onları aynı masaya oturtacağım.", "I set the five villages against each other. Now I'll sit them down at one table."),
        "journal.ch.0": ("Bir mağarada uyandım ve Hana'yı tanıdım. Çıkışta tek kelime etmeyen bir ninja bize saldırdı. Bana, beni tanıyormuş gibi baktı.", "I woke in a cave and met Hana. Outside, a shinobi who never spoke a word attacked us. He looked at me as if he knew me."),
        "journal.ch.1": ("Beş Yol Kavşağı'ndan ilk köye yürüdük. Kage mührü tanımadı ama köyün dışındaki mavi ışıktan söz etti. O gece yanan bir köy gördüm rüyamda.", "From the Crossroads of the Five Roads we walked to the first village. The Kage didn't know the seal, but spoke of a blue light outside the walls. That night I dreamed of a village burning."),
        "journal.ch.2": ("Üç ışığa dokundum, üç anı geri geldi. Hepsinde bir şeyi yakıp yıkmak üzereydim. Cebime bırakılan notlar benim el yazımla yazılmış.", "I touched three lights and three memories came back. In each I was about to destroy something. The notes left in my pocket are in my own hand."),
        "journal.ch.3": ("Emi'nin kocası Daiki savaşın son günü ölmüş. Yazdığı son mektubu cebinden biri almış.", "Emi's husband Daiki died on the last day of the war. Someone took his last letter from his pocket."),
        "journal.ch.4": ("O biri bendim. Karım Sayo, kızım Akari, dostum Tōru... Onların acısıyla beş köyü birbirine düşürdüm, sonra her şeyi unutmak için kendimi mühürledim.", "That someone was me. My wife Sayo, my daughter Akari, my friend Tōru... In my grief I set the five villages against each other, and then sealed myself away to forget it all."),
        "journal.ch.5": ("Fısıltının kim olduğunu öğrendim. Ona rağmen yaşamayı seçtim.", "I learned who the Whisper was. I chose to live in spite of it."),
        "journal.ch.6": ("Bu yolun sonunu ben seçtim.", "I chose where this road ends."),
        "journal.ch.6.red": ("Beş köy yıkıldı.", "The five villages fell."),
        "journal.ch.6.white": ("Beş köy tek masaya oturdu. Birlik kuruldu.", "The five villages sat down at one table. The Union was born."),
    })
