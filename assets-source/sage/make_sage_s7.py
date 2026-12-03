"""Senjutsu leftovers (24 Nov 2026, Hesap B (17)): the Curse Mark's skin overlays (level 1: black flame marks spreading
from the neck; level 2: the skin itself darkened, the marks across it), the Curse Seal scroll's icon, and the language
lines of Jiraiya's spar, the Great Toad Sage, Orochimaru's laboratory and the Curse Mark.

    python assets-source/sage/make_sage_s7.py        (from the project root)
"""
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "alchemy"))
from make_pill_assets import set_lang, write  # noqa: E402

RES = "src/main/resources/assets/naruto_shinobi_nations"
NS = "naruto_shinobi_nations"
T = "text.naruto_shinobi_nations."
MARK = (18, 14, 20, 235)

# Skin regions (64 x 64): head front 8-15 x 8-15, head left side (the player's left) 16-23 x 8-15, body front 20-27 x 20-31,
# right arm front 44-47 x 20-31, left arm front 36-39 x 52-63.
TOMOE = [(11, 14), (12, 14), (12, 15)]
FLAMES = [  # black flame tongues climbing from the neck over the left cheek and down the chest and left arm
    (13, 15), (14, 15), (14, 14), (14, 13), (15, 13), (15, 12), (13, 13), (15, 11), (14, 11),
    (16, 15), (17, 15), (17, 14), (18, 14), (18, 13), (19, 12), (17, 12), (20, 15), (21, 14),
    (24, 20), (25, 20), (25, 21), (26, 21), (26, 22), (25, 23), (27, 23), (26, 24), (27, 25), (24, 22),
    (36, 52), (37, 52), (37, 53), (38, 54), (37, 55), (38, 56), (39, 57),
]


def curse(level):
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    if level == 2:   # the skin goes a dull grey-brown everywhere the body shows
        d = ImageDraw.Draw(im)
        for box in ((8, 8, 15, 15), (0, 8, 7, 15), (16, 8, 23, 15), (24, 8, 31, 15), (20, 20, 27, 31), (44, 20, 47, 31), (36, 52, 39, 63),
                    (40, 20, 43, 31), (48, 20, 51, 31), (32, 52, 35, 63), (40, 52, 43, 63)):
            d.rectangle(box, fill=(96, 78, 70, 150))
        for (x, y) in ((9, 12), (10, 12), (13, 12), (14, 12)):
            im.putpixel((x, y), (230, 200, 60, 255))   # yellow eyes
    for (x, y) in FLAMES + ([] if level == 1 else [(9, 9), (10, 9), (11, 10), (12, 9), (13, 9), (8, 13), (9, 14), (20, 21), (21, 22), (22, 24), (44, 21), (45, 22), (46, 24)]):
        im.putpixel((x, y), MARK)
    return im


def seal_icon():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((2, 3, 13, 12), fill=(222, 206, 170, 255), outline=(120, 96, 64, 255))   # the scroll
    d.rectangle((1, 2, 2, 13), fill=(90, 40, 110, 255))
    d.rectangle((13, 2, 14, 13), fill=(90, 40, 110, 255))
    for (x, y) in ((7, 5), (8, 5), (6, 6), (9, 6), (6, 7), (7, 8), (8, 8), (9, 9), (8, 10), (5, 9), (10, 7)):   # three black tomoe in a ring
        im.putpixel((x, y), (20, 16, 22, 255))
    return im


def main():
    curse(1).save(f"{RES}/textures/entity/sage/curse1.png")
    curse(2).save(f"{RES}/textures/entity/sage/curse2.png")
    seal_icon().save(f"{RES}/textures/item/curse_seal.png")
    write(f"{RES}/models/item/curse_seal.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/curse_seal"}})
    lines = {
        "item.naruto_shinobi_nations.curse_seal": ("Lanet Mührü Parşömeni", "Curse Seal Scroll"),
        # Jiraiya's spar
        T + "sage.jiraiya.spar.ask": ("Dur bakalım. Kontratı her önüne gelene vermem. Önce ne yapabildiğini göster: bir dakika benimle dövüş. Altı temiz vuruş, gerisini konuşuruz. Merak etme, öldürmem.",
                                      "Hold on. I don't hand the contract to just anyone. Show me what you can do first: fight me for a minute. Six clean hits and we'll talk. Don't worry, I won't kill you."),
        T + "mentor.choice.spar_start": ("Hazırım, başla!", "I'm ready, go!"),
        T + "message.sage.spar.start": ("Jiraiya ile dövüş: bir dakikada %s vuruş!", "Spar with Jiraiya: %s hits in a minute!"),
        T + "message.sage.spar.lost": ("Jiraiya durdu: \"Bugünlük bu kadar. Dinlen, sonra yine gel.\"", "Jiraiya stops: \"That's enough for today. Rest, then come again.\""),
        T + "sage.jiraiya.spar.won": ("Hah! Fena değil, %s. Yumruğunda inat var; kurbağalar inatçıları sever.",
                                      "Ha! Not bad, %s. There's stubbornness in that fist; the toads like the stubborn ones."),
        # the Great Toad Sage
        T + "sage.ogama.asleep": ("Dev kurbağa derin derin horluyor. Uyanmıyor.", "The giant toad snores deeply. He does not wake."),
        T + "sage.ogama.wake": ("Hmm... Fukasaku, bu kim? ... Ah, %s. Yaklaş çocuk. Rüyamda seni gördüm.",
                                "Hmm... Fukasaku, who is this? ... Ah, %s. Come closer, child. I saw you in a dream."),
        T + "sage.ogama.prophecy.0": ("Bir gün iki yol önüne çıkacak: biri dünyayı kurtarır, biri yakar. Hangisi olduğunu ancak yürürken bileceksin.",
                                      "One day two roads will lie before you: one saves the world, one burns it. You will only know which as you walk."),
        T + "sage.ogama.prophecy.1": ("Sisin içinde bir ses seni çağıracak. Cevap verme... ya da ver. Rüya burada bulanıklaşıyor.",
                                      "A voice in the mist will call you. Do not answer... or do. The dream blurs here."),
        T + "sage.ogama.prophecy.2": ("Gözleri olmayan bir yılan, gözü olan herkesten iyi görecek. Onu düşman sanma.",
                                      "A snake without eyes will see better than all who have them. Do not take it for an enemy."),
        T + "sage.ogama.prophecy.3": ("Ay iki kez kırmızı doğduğunda, eski bir dost kapını çalacak. Yüzü değişmiş olacak.",
                                      "When the moon rises red twice, an old friend will knock at your door. Their face will have changed."),
        T + "sage.ogama.prophecy.4": ("Bin parçaya bölünen bir şey, tek parçadan daha güçlüdür. Bunu unutma.",
                                      "What is split into a thousand pieces is stronger than what is whole. Do not forget it."),
        T + "sage.ogama.prophecy.5": ("Taşa dönen bir bilge gördüm. Senin gibi sabırsızdı. Sabırlı ol.",
                                      "I saw a sage turn to stone. They were impatient, like you. Be patient."),
        T + "sage.ogama.prophecy.6": ("Kuyruklu bir canavar ağlıyor. Onu duyan tek kişi sen olacaksın.",
                                      "A tailed beast is weeping. You will be the only one who hears it."),
        T + "sage.ogama.prophecy.7": ("Yağmur durduğunda kılıcını bırak. O gün dövüşmek yerine dinlemen gerekecek.",
                                      "When the rain stops, put down your sword. That day you will need to listen, not fight."),
        T + "sage.ogama.blessing": ("Yolunu bitirdin. Büyük Kurbağa Bilgesi olarak seni kutsuyorum. Al, Myōboku'nun yağından. Fukasaku'ya söyleme, kıskanır.",
                                    "You finished your path. As the Great Toad Sage, I bless you. Here, some of Myoboku's oil. Don't tell Fukasaku, he gets jealous."),
        # Orochimaru's laboratory
        T + "message.sage.lab.hint": ("Kabuto fısıldıyor: \"Orochimaru-sama'nın eski laboratuvarı tapınağın elli adım doğusunda, kemik kemerin altında. Ben söylemedim.\"",
                                      "Kabuto whispers: \"Orochimaru-sama's old laboratory is fifty paces east of the shrine, under the bone arch. You didn't hear it from me.\""),
        T + "message.sage.lab.found": ("Orochimaru'nun terk edilmiş laboratuvarı. Kürsüde bir defter açık duruyor.", "Orochimaru's abandoned laboratory. A notebook lies open on the lectern."),
        T + "sage.lab.note.1": ("DENEY GÜNLÜĞÜ\n\nRyūchi'nin doğal enerjisi bedeni dönüştürüyor. Denekler çoğunlukla taşa dönüyor. Sabırsız bedenler bu yükü taşıyamıyor.",
                                "EXPERIMENT LOG\n\nRyuchi's natural energy transforms the body. Most subjects turn to stone. Impatient bodies cannot carry the load."),
        T + "sage.lab.note.2": ("JŪGO\n\nKuzeyli bir klanın çocuğu. Bedeni doğal enerjiyi kendi kendine emiyor. Kanından bir enzim ayırdım: bilge olmadan bilge gücü.",
                                "JUGO\n\nA child of a northern clan. His body draws in natural energy on its own. I separated an enzyme from his blood: a sage's power without being a sage."),
        T + "sage.lab.note.3": ("CENNETİN LANET MÜHRÜ\n\nEnzim bir ısırıkla verilir. On kişiden biri yaşar. Yaşayanlar iki seviye kazanır: önce siyah alevler, sonra bedenin kendisi değişir. Bedeli ağırdır.",
                                "THE CURSE MARK OF HEAVEN\n\nThe enzyme is given with a bite. One in ten lives. Those who live gain two levels: first black flames, then the body itself changes. The price is heavy."),
        T + "sage.lab.note.4": ("Bunu okuyorsan, çocuk, merakın seni buraya kadar getirdi. Güzel. Merak, gücün başlangıcıdır. Bana gel.\n\n- O.",
                                "If you are reading this, child, your curiosity brought you this far. Good. Curiosity is the beginning of power. Come to me.\n\n- O."),
        # the Curse Mark
        T + "sage.oro.curse.1": ("Laboratuvarımı buldun demek, %s. Notlarımı da okudun. Kukukuku... Meraklı çocukları severim.",
                                 "So you found my laboratory, %s. And read my notes. Kukukuku... I like curious children."),
        T + "sage.oro.curse.2": ("Sana Cennetin Lanet Mührü'nü verebilirim. Bilge olmadan bilge gücü. Ama on kişiden dokuzu ölür... Sen o biri misin?",
                                 "I can give you the Curse Mark of Heaven. A sage's power without being a sage. But nine in ten die... Are you the one?"),
        T + "mentor.choice.curse_accept": ("Boynumu uzatıyorum.", "I offer my neck."),
        T + "mentor.choice.curse_refuse": ("Hayır. Bedeli fazla.", "No. The price is too high."),
        T + "sage.oro.curse.refused": ("Yazık. Ama korkunun da bir zekâsı var. Kapı kapandı, çocuk.", "A pity. But fear has its own wisdom. The door is closed, child."),
        T + "sage.oro.curse.bitten": ("Kukuku... Yaşıyorsun. Ateşin geçince parşömeni aç; mühür seni dinleyecek.",
                                      "Kukuku... You live. When the fever passes, open the scroll; the mark will listen to you."),
        T + "message.curse.given": ("Boynunda üç siyah tomoe belirdi: Cennetin Lanet Mührü.", "Three black tomoe appear on your neck: the Curse Mark of Heaven."),
        T + "message.curse.level1": ("Lanet Mührü uyandı: siyah alevler tenine yayılıyor. (Shift + kullan: 2. seviye)",
                                     "The Curse Mark wakes: black flames spread over your skin. (Shift + use: level 2)"),
        T + "message.curse.level2": ("LANET MÜHRÜ 2. SEVİYE: beden değişiyor! (en fazla bir dakika)", "CURSE MARK LEVEL 2: the body changes! (a minute at most)"),
        T + "message.curse.closed": ("Lanet Mührü çekildi. Beden yorgun.", "The Curse Mark recedes. The body is worn out."),
        T + "message.curse.sage_open": ("Doğal enerji zaten akıyor: Bilge Modu açıkken mühür uyanmaz.", "Natural energy already flows: the mark won't wake with Sage Mode open."),
        T + "message.curse.body_not_ready": ("Beden 2. seviyeye hazır değil: önce Bilge Modunu tanımalı.", "The body isn't ready for level 2: it must know Sage Mode first."),
        T + "message.curse.not_yours": ("Bu mühür sende değil.", "You don't bear this mark."),
    }
    set_lang(f"{RES}/lang/tr_tr.json", {k: v[0] for k, v in lines.items()})
    set_lang(f"{RES}/lang/en_us.json", {k: v[1] for k, v in lines.items()})
    print("s7 assets written")


if __name__ == "__main__":
    main()
