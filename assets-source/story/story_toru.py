"""The nameless grave (17 Dec 2026, StorySide.TORU): the last line of his own letter, "Take flowers to Tōru's grave".

Opens by itself once the letter is read (chapter 4's end) and stays open on either road. Three wildflowers to the Leaf's
nameless grave: the flowers stay there in pots, he may write Tōru's name on a board before the stone (the grave note:
"I carved your name in the stone, the rain wiped it away") and set a small stone for Akari, who has no grave.
Before chapter 5's reveal the Whisper only slips ("Uncle Tōru"); after it (flag voice_refused) Akari speaks openly
and hates him (whisper-is-akari). Hana, if she still walks with him, read the letter in chapter 4.
"""


def add(scene, L, C, OBJECTIVES, EXTRA):
    N, W, Y, H, AK = "narrator", "whisper", "you", "hana", "akari_ghost"
    M = "grief"
    REVEALED = "flag:voice_refused"

    scene("side_toru_intro", [
        L(N, "Mektubun son satırı aklından çıkmıyor: \"Tōru'nun mezarına çiçek götür.\"",
          "The letter's last line won't leave you: \"Take flowers to Tōru's grave.\""),
        L(N, "Yaprak'ın eski mezarlığı. Taşında adı olmayan mezar. Yıllarca her bahar oraya kır çiçeği bırakan sendin. Bu bahar kimse bırakmadı; sen o mağarada uyuyordun.",
          "The Leaf's old graveyard. The grave with no name on its stone. For years, every spring, the one who left wildflowers there was you. This spring no one did; you were asleep in that cave."),
        L(Y, "Bir baharı kaçırdım, Tōru. Geliyorum.", "I missed a spring, Tōru. I'm coming.", key="you_1"),
    ], music=M, after=[f"branch:{REVEALED}|side_toru_intro_a|side_toru_intro_w"])
    scene("side_toru_intro_w", [
        L(W, "Tōru amca papatyaları severdi. Hep yakasına bir tane takardı, hep de",
          "Uncle Tōru loved daisies. He always wore one on his collar, and he always"),
        L(W, "Ne? Bir şey demedim. Git, topla çiçeklerini. Senin iyiliğin için.", "What? I said nothing. Go, pick your flowers. For your own good.", cut=True),
    ], music=M)
    scene("side_toru_intro_a", [
        L(AK, "Tōru amcaya çiçek götürüyorsun. Ona bir mezar bıraktın, hiç değilse.", "You're taking flowers to Uncle Tōru. You left him a grave, at least."),
        L(AK, "Bana ne bıraktın, baba? Hiçbir şey. Bir taş bile.", "What did you leave me, Dad? Nothing. Not even a stone."),
    ], music=M)

    scene("side_toru_grave", [
        L(N, "Adsız mezar. Taşın dibinde yosun, yosunun arasında iki bahar öncesinden kalma tek bir kuru sap.",
          "The nameless grave. Moss at the foot of the stone, and in the moss a single dry stem left from two springs ago."),
        L(N, "Çiçekleri taşın iki yanına bırakıyorsun. Ellerin ne yapacağını biliyor; bunu yıllarca yapmışlar.",
          "You set the flowers on either side of the stone. Your hands know what to do; they did this for years."),
        L(Y, "Geç kaldım, Tōru. Bir bahar boyunca kimse gelmedi. Özür dilerim.", "I'm late, Tōru. For a whole spring no one came. I'm sorry.", key="you_1"),
        L(Y, "O belgeleri Sayo'yu kurtarmak için getirmiştin. Ben onları bir silaha çevirdim. Bunu da senden saklayamam.",
          "You brought those papers to save Sayo. I turned them into a weapon. I can't hide that from you either.", key="you_2"),
        L(N, "Rüzgâr fenerleri sallıyor. Taş cevap vermiyor.", "The wind sways the lanterns. The stone doesn't answer."),
        L(N, "Köy taşına adını yazdırmadı. Bugün de yazdırmazdı. Ama şu an bu mezarın başında senden başka kimse yok.",
          "The village allowed no name on his stone. It wouldn't today either. But right now there's no one at this grave but you."),
    ], music=M, do=["sound:bell"], choices=[
        C("carve", "Adını yaz: Tōru Minase.", "Write his name: Tōru Minase.", next="side_toru_carved", do=["side:toru_carve"], remember=True),
        C("leave", "Taşa dokunma. Çiçekler yeter.", "Leave the stone be. The flowers are enough.", next="side_toru_after", remember=True),
    ])
    scene("side_toru_carved", [
        L(N, "Bir zamanlar adını taşa kazımıştın; yağmur sildi. Bu sefer kunainin ucuyla bir tahtaya kazıyorsun ve taşın önüne dikiyorsun: Tōru Minase.",
          "Once you carved his name in the stone; the rain wiped it away. This time you cut it into a board with the tip of a kunai and set it before the stone: Tōru Minase."),
        L(N, "Yağmur bir gün bunu da silecek. Silerse yeniden yazarsın.", "One day the rain will wipe this away too. If it does, you'll write it again."),
    ], music=M, next="side_toru_after")
    scene("side_toru_after", [
        L(N, "Ayağa kalkarken gözün mezarın yanındaki boş toprağa takılıyor.", "As you stand, your eye catches the bare earth beside the grave."),
        L(Y, "Sayo nehrin kıyısında yatıyor. Akari'nin... hiçbir yerde mezarı yok.", "Sayo lies on the riverbank. Akari has... no grave anywhere.", key="you_1"),
    ], music=M, choices=[
        C("stone", "Tōru'nun yanına küçük bir taş dik. Akari için.", "Set a small stone beside Tōru's. For Akari.", remember=True,
          do=["side:toru_akari", f"branch:{REVEALED}|side_toru_akari_a|side_toru_akari_w"]),
        C("not", "Henüz değil.", "Not yet.", next="side_toru_end"),
    ])
    STONE = L(N, "Mezarlığın köşesinden yosunlu bir taş getirip Tōru'nun yanına dikiyorsun. Önüne bir tahta, üstüne bir ad: Akari. Elin titriyor.",
              "You bring a mossy stone from the corner of the graveyard and set it beside Tōru's. A board before it, a name on it: Akari. Your hand shakes.")
    scene("side_toru_akari_w", [
        STONE,
        L(W, "Ne dokunaklı. Taşlar kimseyi geri getirmez; senin iyiliğin için söylüyorum.", "How touching. Stones bring no one back; I'm telling you for your own good."),
        L(W, "...Ama adını doğru yazmışsın.", "...But you spelled her name right."),
    ], music=M, next="side_toru_end")
    scene("side_toru_akari_a", [
        STONE,
        L(AK, "Bir taş mı? Cesedimi bile alamadın, şimdi bana taş mı dikiyorsun?", "A stone? You couldn't even bring back my body, and now you set up a stone for me?"),
        L(AK, "Adımı bir tahtaya yazınca ödeşmiş mi olacağız, baba? Hepsi senin yüzünden. Bunu da unutma.",
          "Do you think writing my name on a board makes us even, Dad? It's all your fault. Don't forget that either."),
    ], music=M, next="side_toru_end")

    LAST = L(N, "Gelecek bahar da geleceksin. Kimse kim olduğunu bilmeyecek.", "You'll come next spring too. No one will know who you are.")
    scene("side_toru_end", [
        L(N, "Mezarlıktan çıkarken bir kez dönüp bakıyorsun. Gri taşların arasında küçük, renkli bir leke: bu baharın çiçekleri.",
          "Leaving the graveyard, you look back once. Among the grey stones, a small patch of colour: this spring's flowers."),
    ], music=M, after=["side:toru_done", "branch:hana_here|side_toru_hana|side_toru_quiet"])
    scene("side_toru_hana", [
        L(H, "Mektupta yazıyordu, değil mi? Tōru.", "It was in the letter, wasn't it? Tōru."),
        L(H, "Gelecek bahar ben de gelirim. Sen unutursan diye.", "Next spring I'll come too. In case you forget."),
        LAST,
    ], music=M)
    scene("side_toru_quiet", [LAST], music=M)

    EXTRA.update({
        "side.toru.title": ("Adsız Mezar", "The Nameless Grave"),
        "side.toru.where": ("Yaprak Köyü, eski mezarlık", "The Leaf, the old graveyard"),
        "side.toru.story": ("Mektubun son satırı: \"Tōru'nun mezarına çiçek götür.\"", "The letter's last line: \"Take flowers to Tōru's grave.\""),
        "side.toru.next": ("Yaprak'ın eski mezarlığına git.", "Go to the Leaf's old graveyard."),
        "side.toru.j1.title": ("Bu Baharın Çiçekleri", "This Spring's Flowers"),
        "side.toru.j1.story": ("Yıllarca her bahar Tōru'nun adsız mezarına kır çiçeği bırakan sendin. Bu bahar kimse bırakmadı. Mektubun son satırı bunu istiyor.",
                               "For years, every spring, you were the one who left wildflowers on Tōru's nameless grave. This spring no one did. The letter's last line asks it of you."),
        "side.toru.j1.goal": ("3 kır çiçeği topla (çayırda, ormanda) ve Yaprak mezarlığındaki adsız mezarın başına götür.",
                              "Pick 3 wildflowers (in a meadow, a forest) and take them to the nameless grave in the Leaf's graveyard."),
        "side.toru.need": ("Elin boş: %1$s/%2$s kır çiçeği. Çayırlarda bulabilirsin; mezarlıkta da birkaç gelincik var.",
                           "Your hands are empty: %1$s/%2$s wildflowers. Meadows have them; there are a few poppies in the graveyard too."),
        "side.toru.finished": ("Adsız Mezar tamamlandı.", "The Nameless Grave complete."),
    })
