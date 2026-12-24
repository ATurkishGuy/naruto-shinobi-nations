"""Chapter 5 "Kırılma" (HIKAYE_BOLUM5_6_PLAN.md 3): the common opening of both roads.

The night after chapter 4 the player goes back to the cave, breaks down among the things in the hidden room, and the
Whisper (secretly Akari: hinted, never said) tells them to kill themselves. Listening ends the story (black screen, a few
lines, "Hikaye bitti.", spectator mode); nothing is shown or described of how. Refusing leads at dawn to the mass grave on
the Red Plain and the choice of road: "red" (war on the five villages) or "white" (one village of the five).
Nobody in the world learns what the player did. In the voice scene the Whisper says who she is, in a rage: Akari, the
daughter (the user's decision, 25 Nov); from then on she never hides it and blames her father in every line. Immersion (plan 8b): silence and heartbeat, the seal's red, a shaking
view, things broken by the player's own hand, pauses.
"""


def add(scene, L, C, OBJECTIVES, EXTRA):
    N, W, Y, H = "narrator", "whisper", "you", "hana"
    AK = "akari_ghost"   # the Whisper, once she has said who she is (the user, 25 Nov): open hatred from here on

    # ---------------------------------------------------------------- the night after: back to the cave
    scene("ch5_night", [
        L(N, "Gece çöktü. Uyku gelmiyor. Gözlerini kapattığında Kızıl Ova'yı görüyorsun: kayanın arkasındaki ceset, cebindeki mektup.",
          "Night has fallen. Sleep won't come. When you close your eyes you see the Red Plain: the body behind the rock, the letter in its pocket."),
        L(N, "Mühür kolunda zonkluyor. Kalbinle aynı anda.", "The seal throbs on your arm. In time with your heart."),
        L(W, "Uyuyamıyorsun, değil mi? Mağaraya dön. Orada seni bekleyen bir şey var. Senin iyiliğin için söylüyorum.",
          "You can't sleep, can you? Go back to the cave. Something is waiting for you there. I'm only saying it for your own good."),
    ], music="", do=["bgm:none", "sound:heartbeat"], after=["stage:ch5", "goal:reach|cave_room|5|ch5_begin", "objective:ch5_cave"])

    # ---------------------------------------------------------------- the hidden room: everything comes back at once
    scene("ch5_begin", [
        L(N, "Oda aynı: kurumuş çiçekler, tahta kunai, masada kendi mektubun, kırık ayna. Ama artık neye baktığını biliyorsun.",
          "The room is the same: dried flowers, a wooden kunai, your own letter on the table, a cracked mirror. But now you know what you are looking at."),
        L(N, "\"Kocam söz verdi. Dönecek.\" Emi'nin sesi. Kulaklarında çınlıyor.", "\"My husband promised. He'll come back.\" Emi's voice. It rings in your ears."),
        L(N, "\"Babam beni omzuna alıp pazara götürecek.\"", "\"Dad's going to put me on his shoulders and take me to the market.\""),
        L(N, "Kenji'nin kazdığı mezarlar. Sıra sıra. Bitmeyen sıralar.", "The graves Kenji dug. Row after row. Rows that never end."),
        L(N, "Gōra'nın hücresi. Ryūsei'nin yanan parşömeni. Yıkılan köprü. Hepsi senin elinden.",
          "Gōra's cell. Ryūsei's burning scroll. The broken bridge. All of it by your hand."),
        L(Y, "Dur... Durun. Yeter.", "Stop... Stop it. Enough."),
        L(W, "Neden dursunlar? Sen durmadın ki.", "Why should they stop? You didn't."),
    ], music="", do=["sound:heartbeat", "mood:red+shake"], after=["goal:touch|cave_break1|ch5_smash1", "objective:ch5_smash1"])
    scene("ch5_smash1", [
        L(N, "Masayı bütün gücünle devirdin. Akari'nin tahta kunaisi taşın üstünde sekerek köşeye kayıyor.",
          "You throw the table over with all your strength. Akari's wooden kunai skitters across the stone into the corner."),
        L(W, "Bunu sen yaptın.", "You did this."),
    ], music="", do=["smash:1", "sound:wood"], after=["goal:touch|cave_break2|ch5_smash2", "objective:ch5_smash2"])
    scene("ch5_smash2", [
        L(N, "Aynaya vuruyorsun. Bir daha. Bir daha. Parçalar avucuna batıyor.", "You hit the mirror. Again. Again. The shards cut into your palm."),
        L(N, "Her parçada başka bir yüz: Daiki. Tōru. Sayo.", "A different face in every shard: Daiki. Tōru. Sayo."),
        L(W, "Hepsi senin yüzünden.", "All of them because of you."),
    ], music="", do=["smash:2", "sound:glass"], after=["goal:touch|cave_break3|ch5_smash3", "objective:ch5_smash3"])
    scene("ch5_smash3", [
        L(N, "Kurumuş çiçekleri avuçluyorsun. Toz olup parmaklarının arasından dökülüyorlar.",
          "You grab the dried flowers. They turn to dust and run between your fingers."),
        L(N, "Sayo'nun en sevdiği çiçeklerdi. Bunu nereden hatırlıyorsun?", "They were Sayo's favourite flowers. How do you remember that?"),
        L(W, "Annemi de sen bıraktın.", "You left Mother too.", cut=False),
    ], music="", do=["smash:3", "sound:breath"], next="ch5_voice")

    # ---------------------------------------------------------------- the voice: the choice
    scene("ch5_voice", [
        L(N, "Dizlerinin üstüne çöküyorsun. Nefesin kesik kesik. Mağarada kalbinden başka ses yok.",
          "You drop to your knees. Your breathing is ragged. There is no sound in the cave but your heart."),
        L(W, "Bunlar senin suçun.", "This is your fault."),
        L(W, "Ölenlerin hepsi. Bekleyenlerin hepsi. Kapıya bakan bütün o kadınlar, bütün o çocuklar.",
          "Every one of the dead. Every one of those still waiting. All those women watching the door, all those children."),
        L(N, "Ses değişiyor. Artık bir fısıltı değil. Genç bir kızın sesi. Tanıdığın bir ses.",
          "The voice changes. It is no whisper now. A girl's voice. A voice you know."),
        L(AK, "Hâlâ anlamadın mı, baba?", "You still don't understand, Dad?"),
        L(AK, "Ben Akari'yim. Senin kızın. O hücrede seni bekledim. Her gün kapıya baktım. Gelmedin.",
          "I'm Akari. Your daughter. I waited for you in that cell. Every day I watched the door. You never came."),
        L(AK, "Bir çizik için annemi o adamın önüne çağırdın. Kapıdaki haberciyi gördün, baba. Görmezden geldin.",
          "For a scratch you called Mother out in front of that man. You saw the messenger at the gate, Dad. You looked right past him."),
        L(AK, "Üç gün dedin. Söz verdin. Dördüncü günü seçtin. Bir rütbe için! O gece geldiler.",
          "You said three days. You promised. You chose the fourth day. For a rank! That night they came."),
        L(AK, "Annem o adada öldü. Ben o hücrede öldüm. Sen ise beş köyü yaktın. Bizim için değil, kendin için!",
          "Mother died on that island. I died in that cell. And you burned five villages. Not for us. For yourself!"),
        L(AK, "Raijin'den seni ben korudum, hatırlıyor musun? Ölmeni istemedim. Önce hatırlamanı istedim. Her şeyi.",
          "I protected you from Raijin, remember? I didn't want you dead. I wanted you to remember first. Everything."),
        L(AK, "Hepsi senin yüzünden oldu. Senden nefret ediyorum. Hadi, öldür kendini. Bari bir kere doğru bir şey yap.",
          "All of it happened because of you. I hate you. Go on, kill yourself. Do one right thing for once."),
    ], music="", do=["sound:heartbeat", "mood:red+black+shake", "flag:akari_revealed"], choices=[
        C("listen", "Sesi dinle.", "Listen to the voice.", next="ch5_sure"),
        C("no", "Hayır.", "No.", next="ch5_no", do=["light:1"], remember=True),
    ])
    scene("ch5_sure", [
        L(N, "Her şey çok sessiz. Gözlerini kapatıyorsun.", "Everything is very quiet. You close your eyes."),
        L(AK, "Evet. Sonunda bir kere beni dinle, baba.", "Yes. For once, listen to me, Dad."),
    ], music="", do=["sound:heartbeat"], choices=[
        C("yes", "Evet.", "Yes.", remember=True, do=["ending:silence", "branch:flag:raijin_killed|end_silence_alone|end_silence"]),
        C("live", "Hayır. Yaşayacağım.", "No. I will live.", next="ch5_no", do=["light:1"], remember=True),
    ])
    scene("end_silence", [
        L(N, "Mağaranın kapısı bir daha açılmadı.", "The cave's door never opened again."),
        L(N, "Raijin dışarıda iki ay daha bekledi. Sonra gitti. Duyduklarını hiç kimseye anlatmadı.",
          "Raijin waited outside for two more months. Then he left. He never told anyone what he had heard."),
        L(N, "Beş köy yaralarını sardı. Bunu onlara kimin yaptığını hiçbir zaman öğrenmediler.",
          "The five villages bound their wounds. They never learned who had done this to them."),
        L(N, "Kolundaki mühür de sustu.", "The seal on your arm fell silent too."),
        L(N, "Hikaye bitti.", "The story is over."),
    ], mode="ending", music="", do=["mood:", "bgm:none"])
    scene("end_silence_alone", [   # Raijin died in chapter 0: no one waited at the door
        L(N, "Mağaranın kapısı bir daha açılmadı.", "The cave's door never opened again."),
        L(N, "Kapının önünde bekleyen kimse yoktu. Kimse merak etmedi.", "No one waited at the door. No one wondered."),
        L(N, "Beş köy yaralarını sardı. Bunu onlara kimin yaptığını hiçbir zaman öğrenmediler.",
          "The five villages bound their wounds. They never learned who had done this to them."),
        L(N, "Kolundaki mühür de sustu.", "The seal on your arm fell silent too."),
        L(N, "Hikaye bitti.", "The story is over."),
    ], mode="ending", music="", do=["mood:", "bgm:none"])

    # ---------------------------------------------------------------- no: the voice is silent for the first time
    scene("ch5_no", [
        L(Y, "Hayır.", "No."),
        L(N, "Ses ilk kez susuyor. Mağarada yalnız kendi nefesini duyuyorsun.", "For the first time the voice falls silent. In the cave you hear only your own breath."),
        L(Y, "Ölmek kolay olurdu. Ama onlar için hiçbir şey değişmezdi. Yolu gözleyenler yine yolu gözlerdi.",
          "Dying would be easy. But nothing would change for them. Those who watch the road would still be watching it."),
        L(AK, "Yaşa o zaman. Her gün. Ben de her gün burada olacağım, kulağının dibinde. Unutmana izin vermeyeceğim.",
          "Live, then. Every day. And every day I'll be here, right by your ear. I won't let you forget."),
        L(N, "Ellerin titremeyi bırakıyor. Hatırladıkça eski gücün de geri geliyor: mühürler, yara sarmayı bilen eller, yumruklar.",
          "Your hands stop shaking. As you remember, your old strength returns too: the seals, hands that know how to close a wound, the fists."),
        L(N, "Devrik masanın yanında uzun süre oturuyorsun. Sonra ayağa kalkıyorsun. Ayakların seni bir yere götürüyor.",
          "You sit by the overturned table for a long time. Then you stand. Your feet are taking you somewhere."),
    ], music="grief", do=["mood:", "sound:breath", "flag:voice_refused", "memory_gift"], after=["bgm:grief", "goal:reach|field_grave|8|ch5_grave", "objective:ch5_grave",
                          "if:flag:lanterns_lit>goal:reach|field_grave|40|ch5_road"])

    # ---------------------------------------------------------------- the mass grave: the road
    scene("ch5_grave", [
        L(N, "Kızıl Ova. Toplu mezar. Kenji'nin dizdiği taşlar. Rüzgârdan başka ses yok.",
          "The Red Plain. The mass grave. The stones Kenji set in rows. No sound but the wind."),
        L(Y, "Burada başladı. Bitecekse de burada bitmeli.", "It began here. If it ends, it should end here."),
        L(N, "Kimse bilmiyor. Beş köyde kimse, bu mezarların başında duran yabancının kim olduğunu bilmiyor. Bilmeyecek de.",
          "No one knows. No one in the five villages knows who the stranger standing over these graves is. And no one will."),
        L(N, "Ama sen biliyorsun. Ve bu bilgiyle bir şey yapacaksın.", "But you know. And you will do something with what you know."),
    ], music="grief", choices=[
        C("red", "\"Bitsin. Hepsi.\"", "\"Let it end. All of it.\"", next="ch5_red", do=["shadow:2"], remember=True),
        C("white", "\"Bir daha olmayacak.\"", "\"It will never happen again.\"", next="ch5_white", do=["light:2"], remember=True),
    ])

    # ---------------------------------------------------------------- the red road
    scene("ch5_red", [
        L(N, "Avucunu mezarın toprağına bastırıyorsun. Beş köy. Beş isim.", "You press your palm into the grave's earth. Five villages. Five names."),
        L(Y, "Ben durdum. Ama içimdeki savaş hiç durmadı.", "I stopped. But the war inside me never did."),
        L(Y, "Barış dedikleri şey, benim yaktığım ateşin külleri. Üstünde yaşıyorlar ve hiçbir şey öğrenmediler.",
          "What they call peace is the ash of the fire I lit. They live on it and they learned nothing."),
        L(Y, "Hepsi bitsin. Bu sefer yarım bırakmayacağım.", "Let it all end. This time I won't leave it half done."),
        L(AK, "İşte babam. Bir gün fazladan kalan adam. Yine bir zafer için bizi gözden çıkarıyorsun. Hiç değişmedin.",
          "There's my father. The man who stayed one day too many. Once again you trade us for a victory. You haven't changed at all."),
    ], music="war", do=["path:red", "mood:red"], after=["branch:hana_here|ch5_red_hana|ch5_red_end"])
    scene("ch5_red_hana", [
        L(H, "Ne dedin sen?", "What did you say?"),
        L(H, "Hayır. Seni dinledim, yanında yürüdüm, mektubu bile okudum. Ama buna ortak olmam.",
          "No. I listened to you, walked beside you, I even read the letter. But I won't be part of this."),
        L(H, "Bu yolda yanında olmayacağım.", "I won't be at your side on this road."),
    ], music="war", after=["gone:hana", "flag:hana_left", "play:ch5_red_end"])
    scene("ch5_red_end", [
        L(N, "Bir teşkilat kuracaksın. Köylere bağlı olmayan, kimseye boyun eğmeyen ninjalar: Akatsuki, Orochimaru, Madara ve diğerleri.",
          "You will build an organisation. Shinobi bound to no village, who bow to no one: Akatsuki, Orochimaru, Madara and the rest."),
        L(N, "Her biri ayrı bir yol. Her birine tek bir şans.", "Each one a road of its own. One chance with each."),
    ], music="war", after=["stage:ch5_red", "objective:ch5_red", "bgm:war", "mood:", "nogoal"])

    # ---------------------------------------------------------------- the white road
    scene("ch5_white", [
        L(N, "Eğilip yamulmuş bir mezar taşını düzeltiyorsun. Elin titriyor ama taş yerine oturuyor.",
          "You bend and straighten a crooked gravestone. Your hand shakes, but the stone settles into place."),
        L(Y, "Kimse bilmeyecek. Af da dilemeyeceğim; bunun affı yok.", "No one will know. I won't ask forgiveness either; there is none for this."),
        L(Y, "Ama bir daha hiçbir çocuk kapıda babasını beklemeyecek. Beş köy aynı ateşin başında oturacak.",
          "But no child will ever wait at the door for their father again. Five villages will sit by the same fire."),
        L(AK, "Barış mı? Sen mi? Annemi bir nehir kıyısına gömdün. Benim bir mezarım bile yok. Senden nefret ediyorum, baba. Göreceğiz.",
          "Peace? You? You buried Mother by a river. I don't even have a grave. I hate you, Dad. We'll see."),
    ], music="home", do=["path:white"], after=["branch:hana_here|ch5_white_hana|ch5_white_end"])
    scene("ch5_white_hana", [
        L(H, "Bunu sen mi söylüyorsun? Sen mi?", "You're the one saying this? You?"),
    ], music="home", after=["branch:hana_ok|ch5_white_stay|ch5_white_go"])
    scene("ch5_white_stay", [
        L(H, "Bu sefer... yanındayım.", "This time... I'm with you."),
        L(H, "Ama bil ki seni izliyor olacağım. Her adımında.", "But know that I'll be watching you. Every step."),
    ], music="home", next="ch5_white_end")
    scene("ch5_white_go", [
        L(H, "Sana inanmak istiyorum. Henüz inanamıyorum.", "I want to believe you. I can't yet."),
        L(H, "Önce kendini affet. Ondan sonra köyleri birleştirmeyi düşün. Ben... bir süre uzakta olacağım.",
          "Forgive yourself first. Then think about uniting villages. I'll be... away for a while."),
    ], music="home", after=["gone:hana", "flag:hana_left", "flag:hana_will_return", "play:ch5_white_end"])
    scene("ch5_white_end", [
        L(N, "Beş köyün güvenini tek tek kazanacaksın. Adını bilmedikleri bir yabancı olarak.",
          "You will win the trust of the five villages one by one. As a stranger whose name they don't know."),
        L(N, "Her köyün kendi yarası var. Her birine tek tek gideceksin.", "Every village has its own wound. You will go to each, one by one."),
    ], music="home", after=["stage:ch5_white", "objective:ch5_white", "bgm:home", "mood:", "nogoal"])

    OBJECTIVES.update({
        "ch5_night": ("Gece olmasını bekle.", "Wait for night."),
        "ch5_cave": ("Mağaradaki gizli odaya dön (%s blok, %s).", "Go back to the hidden room in the cave (%s blocks, %s)."),
        "ch5_smash1": ("Masa. Üstündeki her şey. (Masaya sağ tıkla.)", "The table. Everything on it. (Right-click the table.)"),
        "ch5_smash2": ("Ayna. (Aynaya sağ tıkla.)", "The mirror. (Right-click the mirror.)"),
        "ch5_smash3": ("Çiçekler. (Saksıya sağ tıkla.)", "The flowers. (Right-click the pot.)"),
        "ch5_grave": ("Ayakların seni Kızıl Ova'daki toplu mezara götürüyor (%s blok, %s).", "Your feet take you to the mass grave on the Red Plain (%s blocks, %s)."),
        "ch5_red": ("Teşkilatını kur: görev günlüğünden (I) ya da hikaye panelinden (U) birinin izini sür.", "Build your organisation: go after someone from the quest journal (I) or the story panel (U)."),
        "ch5_white": ("Beş köyün güvenini kazan: görev günlüğünden (I) ya da hikaye panelinden (U) bir görev seç.", "Win the five villages' trust: pick a task from the quest journal (I) or the story panel (U)."),
        "end_silence": ("Hikaye bitti.", "The story is over."),
    })
    EXTRA.update({
        "panel.voice.5_red": ("Hepsi bitsin.", "Let it all end."),
        "panel.voice.5_white": ("Bir daha olmayacak.", "It will never happen again."),
        "panel.voice.end_silence": ("...", "..."),
        "panel.voice.5_quiet": ("Akari. O sesti. Hep oydu.", "Akari. It was her voice. It always was."),
        "who.akari_ghost": ("Akari", "Akari"),
    })
