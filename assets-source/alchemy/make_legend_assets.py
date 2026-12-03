"""The Herb Way's last phases (PLAN_SIMYA_FAZ4.md 4e-4h): thrown pills, the Alchemy Board, Lost Recipes and their
five legends, the Life Tree, the Alchemist's Robe (item and armour layer), the Strange Essence and Mutagen, the six
Black Mutation skin overlays, smoke and dust blocks, advancements and language lines.

    python assets-source/alchemy/make_legend_assets.py        (from the project root)

Preview: assets-source/alchemy/previews/legends.png and mutations.png.
"""
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from make_pill_assets import pill, vial, packet, disc, set_lang, write, rgb, shade, OUT  # noqa: E402

RES = "src/main/resources/assets/naruto_shinobi_nations"
DATA = "src/main/resources/data/naruto_shinobi_nations"
NS = "naruto_shinobi_nations"


def canvas(w=16, h=16):
    return Image.new("RGBA", (w, h), (0, 0, 0, 0))


def px(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((int(x), int(y)), c)


# ---------------------------------------------------------------- items

def smoke_bomb():
    img = canvas()
    disc(img, 8, 9.5, 4.6, (120, 124, 130, 255))
    for (x, y) in ((9, 4), (10, 3), (11, 2), (11, 1)):   # the fuse
        px(img, x, y, (170, 130, 80, 255))
    px(img, 12, 1, (255, 200, 80, 255))
    for x in range(4, 13):   # a paper band
        px(img, x, 9, (220, 210, 180, 255))
    return img


def fragment():
    img = canvas()
    rnd = random.Random(3)
    for y in range(2, 15):
        for x in range(2, 14):
            if (x + y) % 5 == 0 and (x in (2, 13) or y in (2, 14)):
                continue   # torn edges
            img.putpixel((x, y), (232, 214, 170, 255) if rnd.random() > 0.1 else (210, 190, 140, 255))
    for y in (5, 7, 9):
        for x in range(4, 11):
            if rnd.random() > 0.25:
                px(img, x, y, (90, 60, 40, 255))
    disc(img, 11, 11.5, 2.0, (170, 30, 40, 255))
    return img


def seal():
    img = canvas()
    disc(img, 8, 8, 6.2, (236, 226, 200, 255), outline=(60, 45, 35, 255))
    for a in range(0, 360, 30):
        r = math.radians(a)
        px(img, 8 + math.cos(r) * 4.5, 8 + math.sin(r) * 4.5, (40, 110, 170, 255))
    for (x, y) in ((8, 5), (8, 6), (7, 7), (8, 7), (9, 7), (8, 8), (8, 9), (7, 10), (9, 10)):
        px(img, x, y, (40, 110, 170, 255))
    return img


def seed():
    img = canvas()
    disc(img, 8, 9, 3.6, (90, 170, 70, 255))
    for (x, y) in ((8, 4), (7, 3), (9, 3), (6, 2), (10, 2)):   # a sprout
        px(img, x, y, (150, 230, 120, 255))
    px(img, 7, 8, (220, 255, 200, 255))
    return img


def robe_icon():
    img = canvas()
    body, trim = (92, 40, 120, 255), (220, 180, 80, 255)
    for y in range(3, 15):
        half = 3 + (y - 3) // 3
        for x in range(8 - half, 8 + half):
            px(img, x, y, shade(body, 1.15 if x < 8 else 0.9))
    for y in range(3, 7):   # sleeves
        px(img, 3, y + 1, body); px(img, 12, y + 1, body)
    for y in range(3, 15):
        px(img, 7, y, trim)
    for x in range(5, 11):
        px(img, x, 10, (120, 80, 50, 255))   # the belt
    for x in (6, 9):
        px(img, x, 11, (90, 200, 120, 255)); px(img, x, 12, (90, 200, 120, 255))   # little bottles on it
    for x in range(5, 11):
        px(img, x, 3, OUT)
    return img


def mutagen():
    img = vial(rgb(0x6AD05A), cork=(60, 30, 80, 255), shape="flask")
    for (x, y) in ((6, 11), (9, 12), (8, 9)):
        px(img, x, y, (150, 60, 190, 255))
    return img


def strange():
    img = canvas()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if d < 5.5:
                swirl = math.sin(math.atan2(y - 8, x - 8) * 3 + d * 1.3) * 0.5 + 0.5
                img.putpixel((x, y), (int(60 + 90 * swirl), int(140 - 60 * swirl), int(80 + 120 * swirl), 255))
            elif d < 6.5:
                img.putpixel((x, y), (30, 20, 40, 255))
    return img


ITEMS = {
    "smoke_bomb": smoke_bomb,
    "suppressor_dust": lambda: packet(rgb(0xB8A060)),
    "lost_recipe_fragment": fragment,
    "rebirth_pill": lambda: pill(rgb(0xE8B830)),
    "forgetting_water": lambda: vial(rgb(0xBFE6FF), cork=(200, 200, 210, 255)),
    "six_paths_essence": lambda: vial(rgb(0x3A2A5A), cork=(230, 230, 230, 255), shape="flask"),
    "stability_seal": seal,
    "life_tree_seed": seed,
    "alchemist_robe": robe_icon,
    "strange_essence": strange,
    "mutagen": mutagen,
}


# ---------------------------------------------------------------- blocks

def cloud(base, alpha):
    img = Image.new("RGBA", (16, 16))
    rnd = random.Random(sum(base))
    for y in range(16):
        for x in range(16):
            n = math.sin(x * 0.9 + y * 0.4) * 0.5 + math.cos(y * 0.8 - x * 0.3) * 0.5
            k = 0.85 + 0.15 * n + rnd.random() * 0.05
            img.putpixel((x, y), tuple(min(255, int(c * k)) for c in base) + (alpha,))
    return img


def board():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), (96 + (x * 13 + y * 3) % 10, 66, 42, 255) if y % 5 else (70, 48, 30, 255))
    for (x0, y0, w, h, c) in ((2, 2, 5, 6, (240, 230, 205, 255)), (9, 1, 5, 5, (235, 222, 190, 255)), (8, 8, 6, 6, (240, 230, 205, 255))):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                img.putpixel((x, y), c)
        for y in range(y0 + 1, y0 + h - 1, 2):
            for x in range(x0 + 1, x0 + w - 1):
                img.putpixel((x, y), (120, 100, 80, 255))
        img.putpixel((x0 + w // 2, y0), (190, 30, 40, 255))   # a red pin
    return img


def life_tree():
    img = canvas()
    for y in range(8, 16):
        px(img, 8, y, (110, 80, 50, 255))
        px(img, 7, y, (90, 64, 40, 255))
    for (cx, cy, r) in ((8, 5, 4.2), (5, 7, 2.6), (11, 7, 2.6)):
        for y in range(16):
            for x in range(16):
                if math.hypot(x + 0.5 - cx, y + 0.5 - cy) < r:
                    px(img, x, y, (140, 230, 120, 255) if (x + y) % 3 else (200, 255, 170, 255))
    for (x, y) in ((6, 3), (10, 4), (8, 6), (4, 7), (12, 8)):
        px(img, x, y, (255, 250, 190, 255))   # little lights
    return img


# ---------------------------------------------------------------- the robe's armour layer (64 x 32)

def robe_layer():
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    body, dark, trim = (92, 40, 120, 255), (64, 26, 86, 255), (220, 180, 80, 255)
    for y in range(16, 32):                      # body (16..40) and arms (40..56)
        for x in range(16, 56):
            img.putpixel((x, y), body if (x + y) % 7 else dark)
    for y in range(20, 32):                      # a gold seam down the front
        img.putpixel((23, y), trim)
        img.putpixel((24, y), trim)
    for x in range(20, 28):                      # a belt with little bottles
        img.putpixel((x, 27), (120, 80, 50, 255))
    for x in (21, 26):
        img.putpixel((x, 28), (90, 200, 120, 255))
        img.putpixel((x, 29), (90, 200, 120, 255))
    for x in range(40, 56):                      # gold cuffs
        img.putpixel((x, 31), trim)
    return img


# ---------------------------------------------------------------- the mutation overlays (64 x 64, the skin's own layout)

R_ARM = [(40, 20, 56, 32), (44, 16, 52, 20)]
L_ARM = [(32, 52, 48, 64), (36, 48, 44, 52)]
BODY = [(16, 20, 40, 32)]
HEAD_FRONT = (8, 8, 16, 16)


def region_pixels(regions):
    for (x0, y0, x1, y1) in regions:
        for y in range(y0, y1):
            for x in range(x0, x1):
                yield x, y


def mutation(key):
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    rnd = random.Random(hash(key) & 0xFFFF)
    if key == "stone_skin":   # grey stone patches with dark cracks on both arms and the neck
        for (x, y) in region_pixels(R_ARM + L_ARM + [(16, 20, 40, 23)]):
            if rnd.random() < 0.62:
                g = 120 + rnd.randrange(40)
                img.putpixel((x, y), (g, g, g + 4, 255) if rnd.random() > 0.15 else (60, 60, 64, 255))
    elif key == "crimson_veins":   # branching red veins up the arms and over the chest
        for (x0, y0, x1, y1) in R_ARM[:1] + L_ARM[:1] + BODY:
            for _ in range(3 if x1 - x0 < 20 else 4):
                x, y = rnd.randrange(x0, x1), y1 - 1
                while y > y0:
                    img.putpixel((x, y), (200, 20, 40, 255))
                    y -= 1
                    x = min(x1 - 1, max(x0, x + rnd.choice((-1, 0, 0, 1))))
    elif key == "unstable_chakra":   # blue cracks in the palms (arm ends) and one across the chest
        for (x0, y0, x1, y1) in [(48, 16, 52, 20), (40, 28, 56, 32), (40, 48, 44, 52), (32, 60, 48, 64)]:
            for (x, y) in region_pixels([(x0, y0, x1, y1)]):
                if rnd.random() < 0.5:
                    img.putpixel((x, y), (80, 170, 255, 255))
        x = 21
        for y in range(21, 31):
            img.putpixel((x, y), (120, 200, 255, 255))
            x += rnd.choice((0, 1))
    elif key == "snake_eye":   # yellow eyes with black slits, a few scales by them
        for (x, y, c) in ((9, 12, (240, 210, 40, 255)), (10, 12, (20, 20, 20, 255)), (13, 12, (20, 20, 20, 255)), (14, 12, (240, 210, 40, 255))):
            img.putpixel((x, y), c)
        for (x, y) in ((8, 11), (8, 13), (15, 11), (15, 13), (9, 13), (14, 13)):
            img.putpixel((x, y), (90, 140, 70, 200))
    elif key == "bone_spikes":   # ivory spurs at the elbows and a ridge down the spine
        for (x0, y) in ((40, 25), (32, 57), (52, 25), (44, 57)):
            for i in range(4):
                img.putpixel((x0 + i, y), (236, 228, 205, 255))
                img.putpixel((x0 + i, y + 1), (210, 200, 170, 255))
        for y in range(20, 32, 2):
            img.putpixel((35, y), (236, 228, 205, 255))
            img.putpixel((36, y), (236, 228, 205, 255))
    elif key == "silent_blood":   # a pale grey cast over the skin itself (not the hat, jacket and sleeve layers)
        for (x, y) in region_pixels([(0, 0, 32, 16), (0, 16, 56, 32), (16, 48, 48, 64)]):
            img.putpixel((x, y), (200, 205, 210, 110))
    return img


LANG = {
    # the thrown ones
    "item.{ns}.smoke_bomb": ("Duman Bombası", "Smoke Bomb"),
    "item.{ns}.suppressor_dust": ("Çakra Bastırıcı Toz", "Chakra Suppressing Dust"),
    "text.{ns}.alchemy.recipe.pill_smoke_bomb": ("Duman Bombası (Kalfa)", "Smoke Bomb (Journeyman)"),
    "text.{ns}.alchemy.recipe.pill_suppressor_dust": ("Çakra Bastırıcı Toz (Usta)", "Chakra Suppressing Dust (Master)"),
    "text.{ns}.alchemy.riddle.pill_smoke_bomb": ("Rüzgârı toprağa hapset, güneş katma: patlayınca herkesi saklar. (Rüzgar 2, Toprak 1, Yang yok)",
                                                 "Trap wind in earth, keep the sun out: it hides everyone when it bursts. (Wind 2, Earth 1, no Yang)"),
    "text.{ns}.alchemy.riddle.pill_suppressor_dust": ("Ağır toprak ve koyu gölge: çakrayı boğar. (Toprak 2, Yin 2)",
                                                      "Heavy earth and deep shade: it smothers chakra. (Earth 2, Yin 2)"),
    "text.{ns}.alchemy.pill_effect.smoke_bomb": ("Fırlat: düştüğü yerde bir duman kubbesi yükselir; içindekiler görünmez, düşmanlar hedefini kaybeder.",
                                                 "Throw it: a dome of smoke rises where it lands; those inside are unseen and enemies lose them."),
    "text.{ns}.alchemy.pill_effect.suppressor_dust": ("Fırlat: değdiği kimse 8 saniye çakra kullanamaz.", "Throw it: whoever it touches cannot use chakra for 8 seconds."),
    "block.{ns}.smoke": ("Duman", "Smoke"),
    "block.{ns}.chakra_dust": ("Çakra Bastırıcı Toz Bulutu", "Chakra Suppressing Dust"),
    "text.{ns}.message.alchemy.chakra_suppressed": ("Çakran bastırıldı!", "Your chakra is suppressed!"),
    # the board
    "block.{ns}.alchemy_board": ("Simya Panosu", "Alchemy Board"),
    "text.{ns}.message.alchemy.board_title": ("— Simya Panosu: bugünün siparişleri —", "— Alchemy Board: today's orders —"),
    "text.{ns}.message.alchemy.order": ("%s %s (en az %s) → %s ryo, %s simya puanı", "%s %s (at least %s) → %s ryo, %s mastery"),
    "text.{ns}.message.alchemy.board_war": ("Köyün savaşta: ödüller iki kat!", "Your village is at war: rewards are doubled!"),
    "text.{ns}.message.alchemy.board_help": ("Shift + sağ tık: çantanın karşılayabildiği ilk siparişi teslim et.", "Shift + right click: deliver the first order your bag can fill."),
    "text.{ns}.message.alchemy.order_done": ("Sipariş teslim edildi: %s ryo, %s simya puanı.", "Order delivered: %s ryo, %s mastery."),
    "text.{ns}.message.alchemy.order_none": ("Karşılayabildiğin bir sipariş yok.", "No order you can fill."),
    "text.{ns}.message.alchemy.urgent_start": ("ACİL: Kage zehirlendi! %s dakika içinde herhangi bir Simya Panosu'na bir Panzehir getir!",
                                               "URGENT: the Kage is poisoned! Bring an Antidote to any Alchemy Board within %s minutes!"),
    "text.{ns}.message.alchemy.urgent_reminder": ("Acil sipariş sürüyor: bir Panzehir getir (Shift + sağ tık).", "The urgent order is on: bring an Antidote (Shift + right click)."),
    "text.{ns}.message.alchemy.urgent_won": ("%s Kage'yi kurtardı! Büyük ödül ve bir Kayıp Tarif parçası onun.", "%s saved the Kage! A great reward and a Lost Recipe fragment are theirs."),
    "text.{ns}.message.alchemy.urgent_lost": ("Kimse zamanında Panzehir getiremedi. Kage atlattı, ama bunu unutmayacak.", "Nobody brought an Antidote in time. The Kage pulled through, but will not forget."),
    # the Lost Recipes
    "item.{ns}.lost_recipe_fragment": ("Kayıp Tarif Parçası: %s (%s/%s)", "Lost Recipe Fragment: %s (%s/%s)"),
    "text.{ns}.tooltip.alchemy.fragment": ("Oku (sağ tık). Aynı tarifin üç parçasını okuyan onu yapabilir.", "Read it (right click). Who reads all three of a recipe can brew it."),
    "text.{ns}.message.alchemy.fragment_known": ("Bu parçayı zaten okudun.", "You have read this fragment already."),
    "text.{ns}.message.alchemy.fragment_read": ("%s: %s/%s parça okundu.", "%s: %s/%s fragments read."),
    "text.{ns}.message.alchemy.lost_recipe_whole": ("Kayıp Tarif tamamlandı: %s! Artık masada yapabilirsin.", "Lost Recipe complete: %s! You can brew it at the table now."),
    "text.{ns}.message.alchemy.legend_unknown": ("Bu karışımın sırrını bilmiyorsun: Kayıp Tarif'in üç parçasını bul.", "You do not know this brew's secret: find the three fragments of the Lost Recipe."),
    "item.{ns}.rebirth_pill": ("Yeniden Doğuş Hapı", "Rebirth Pill"),
    "item.{ns}.forgetting_water": ("Unutma Suyu", "Water of Forgetting"),
    "item.{ns}.six_paths_essence": ("Altı Yol Özü", "Six Paths Essence"),
    "item.{ns}.life_tree_seed": ("Can Ağacı Tohumu", "Life Tree Seed"),
    "block.{ns}.life_tree": ("Can Ağacı", "Life Tree"),
    "item.{ns}.stability_seal": ("Kararlılık Mührü", "Stability Seal"),
    "text.{ns}.alchemy.recipe.legend_rebirth": ("Yeniden Doğuş Hapı (Kayıp Tarif)", "Rebirth Pill (Lost Recipe)"),
    "text.{ns}.alchemy.recipe.legend_forgetting": ("Unutma Suyu (Kayıp Tarif)", "Water of Forgetting (Lost Recipe)"),
    "text.{ns}.alchemy.recipe.legend_six_paths": ("Altı Yol Özü (Kayıp Tarif)", "Six Paths Essence (Lost Recipe)"),
    "text.{ns}.alchemy.recipe.legend_life_tree": ("Can Ağacı Tohumu (Kayıp Tarif)", "Life Tree Seed (Lost Recipe)"),
    "text.{ns}.alchemy.recipe.legend_stability": ("Kararlılık Mührü (Kayıp Tarif)", "Stability Seal (Lost Recipe)"),
    "text.{ns}.alchemy.riddle.legend_rebirth": ("Altın elma, hayalet gözyaşı, bir tüp kan, Çakra Kristali ve katalizör.", "Golden apple, ghast tear, a blood tube, a Chakra Crystal and the catalyst."),
    "text.{ns}.alchemy.riddle.legend_forgetting": ("Ay Çiçeği, Gölge Mantarı, mürekkep, su ve Ayrıştırma Tuzu.", "Moonflower, Shadow Mushroom, ink, water and Separating Salt."),
    "text.{ns}.alchemy.riddle.legend_six_paths": ("Çakra Kristali, ender gözü, alaz tozu, prizmarin kristali ve katalizör.", "Chakra Crystal, eye of ender, blaze powder, prismarine crystals and the catalyst."),
    "text.{ns}.alchemy.riddle.legend_life_tree": ("Meşe fidanı, altın elma, yosun, bal ve Rüzgar Otu.", "Oak sapling, golden apple, moss, honey and Wind Grass."),
    "text.{ns}.alchemy.riddle.legend_stability": ("Ayrıştırma Tuzu, obsidyen, ametist, Tuz Kristali ve katalizör.", "Separating Salt, obsidian, amethyst, Salt Crystal and the catalyst."),
    "text.{ns}.alchemy.legend_effect.rebirth": ("Ye: bir sonraki ölümünde 1 kalple ayağa kalkarsın (sonra 1 saat bekleme).", "Eat it: your next death, you get up with one heart (then an hour's wait)."),
    "text.{ns}.alchemy.legend_effect.forgetting": ("İç: yetenek ağacında harcadığın puanlar geri döner.", "Drink it: the points spent on your skill tree come back."),
    "text.{ns}.alchemy.legend_effect.six_paths": ("İç: 60 saniye klan jutsuları yarı çakraya.", "Drink it: clan jutsu at half chakra for 60 seconds."),
    "text.{ns}.alchemy.legend_effect.life_tree": ("Dik: yaklaşık bir gün boyunca 5 blok içindeki oyuncuları iyileştiren bir ağaç.", "Plant it: a tree that mends players within 5 blocks for about a day."),
    "text.{ns}.alchemy.legend_effect.stability": ("Kullan: bütün mutasyonların olduğu aşamada kalır, büyümez.", "Use it: every mutation stays at its stage and grows no more."),
    "text.{ns}.message.alchemy.rebirth_ready": ("Yeniden Doğuş Hapı damarlarında. Ölüm bir kez geri çevrilecek.", "The Rebirth Pill is in your veins. Death will be turned back once."),
    "text.{ns}.message.alchemy.reborn": ("Ölümün eşiğinden döndün!", "You came back from the edge of death!"),
    "text.{ns}.message.alchemy.forgot": ("Unuttun... %s yetenek puanı geri döndü.", "You forgot... %s skill points are back."),
    "text.{ns}.message.alchemy.six_paths": ("Altı Yol'un çakrası seninle: jutsular yarı bedel.", "The Six Paths' chakra is with you: jutsu at half the cost."),
    "text.{ns}.message.alchemy.stability_nothing": ("Sabitlenecek bir mutasyonun yok.", "You have no mutation to fix."),
    "text.{ns}.message.alchemy.legend_title": ("✦ %s artık bir Efsane Simyacı! ✦", "✦ %s is now a Legendary Alchemist! ✦"),
    "text.{ns}.screen.alchemy.title.4": ("Efsane Simyacı", "Legendary Alchemist"),
    "item.{ns}.alchemist_robe": ("Simyacı Cübbesi", "Alchemist's Robe"),
    "text.{ns}.tooltip.alchemy.robe": ("Yalnız Efsane Simyacılar giyer.", "Worn only by Legendary Alchemists."),
    # mutations
    "item.{ns}.strange_essence": ("Garip Öz", "Strange Essence"),
    "item.{ns}.mutagen": ("Mutajen", "Mutagen"),
    "text.{ns}.alchemy.recipe.mutagen": ("Mutajen", "Mutagen"),
    "text.{ns}.alchemy.riddle.mutagen": ("Başarısız bir karışımdan arta kalan Garip Öz, bir tüp kan, katalizör ve şırınga.",
                                         "The Strange Essence a failed mix leaves, a blood tube, the catalyst and a syringe."),
    "text.{ns}.alchemy.ing.strange_essence": ("Garip Öz", "Strange Essence"),
    "text.{ns}.tooltip.alchemy.mutagen": ("Kendine kullan: bir mutasyon başlar ya da biri büyür. Geri dönüşü zor.", "Use on yourself: a mutation begins or one grows. Hard to undo."),
    "text.{ns}.message.alchemy.mutagen_nothing": ("Bedenin daha fazla değişemiyor.", "Your body cannot change any further."),
    "text.{ns}.message.alchemy.strange_essence": ("Karışım tuhaf bir şeye dönüştü: Garip Öz!", "The brew turned into something odd: a Strange Essence!"),
    "text.{ns}.message.alchemy.mutated": ("Bedenin değişiyor: %s (aşama %s)", "Your body is changing: %s (stage %s)"),
    "text.{ns}.message.alchemy.stabilized": ("Mutasyonların sabitlendi; artık büyümeyecekler.", "Your mutations are fixed; they will grow no more."),
    "text.{ns}.message.alchemy.mutation_cleansed": ("Kan temizlendi: %s gitti.", "Blood cleansed: %s is gone."),
    "text.{ns}.message.alchemy.chakra_fizzled": ("Kararsız çakra: jutsu dağıldı!", "Unstable chakra: the jutsu fizzled!"),
    "text.{ns}.alchemy.mutation.stone_skin": ("Taş Deri", "Stone Skin"),
    "text.{ns}.alchemy.mutation.stone_skin.good": ("Güç: +2 zırh her aşamada.", "Strength: +2 armour each stage."),
    "text.{ns}.alchemy.mutation.stone_skin.bad": ("Zayıflık: yavaşlarsın.", "Weakness: you are slower."),
    "text.{ns}.alchemy.mutation.crimson_veins": ("Kızıl Damar", "Crimson Veins"),
    "text.{ns}.alchemy.mutation.crimson_veins.good": ("Güç: yakın dövüşte daha sert vurur, kan emersin.", "Strength: harder melee blows that drink blood."),
    "text.{ns}.alchemy.mutation.crimson_veins.bad": ("Zayıflık: çok çabuk acıkırsın.", "Weakness: you hunger fast."),
    "text.{ns}.alchemy.mutation.unstable_chakra": ("Kararsız Çakra", "Unstable Chakra"),
    "text.{ns}.alchemy.mutation.unstable_chakra.good": ("Güç: jutsu ve uzaktan vuruşlar daha güçlü.", "Strength: jutsu and ranged hits are stronger."),
    "text.{ns}.alchemy.mutation.unstable_chakra.bad": ("Zayıflık: bazen çakra dağılır, jutsu boşa gider.", "Weakness: now and then the chakra slips and the jutsu fizzles."),
    "text.{ns}.alchemy.mutation.snake_eye": ("Yılan Gözü", "Snake Eye"),
    "text.{ns}.alchemy.mutation.snake_eye.good": ("Güç: karanlıkta görürsün.", "Strength: you see in the dark."),
    "text.{ns}.alchemy.mutation.snake_eye.bad": ("Zayıflık: güneş gözlerini kör eder.", "Weakness: the sun blinds you now and then."),
    "text.{ns}.alchemy.mutation.bone_spikes": ("Kemik Diken", "Bone Spikes"),
    "text.{ns}.alchemy.mutation.bone_spikes.good": ("Güç: sana vuran yaralanır.", "Strength: whoever hits you is hurt."),
    "text.{ns}.alchemy.mutation.bone_spikes.bad": ("Zayıflık: dikenler zırhını yırtar.", "Weakness: the spikes tear your armour."),
    "text.{ns}.alchemy.mutation.silent_blood": ("Sessiz Kan", "Silent Blood"),
    "text.{ns}.alchemy.mutation.silent_blood.good": ("Güç: düşmanlar seni ancak yakından fark eder.", "Strength: enemies notice you only up close."),
    "text.{ns}.alchemy.mutation.silent_blood.bad": ("Zayıflık: yaraların yarı hızda iyileşir.", "Weakness: your wounds heal at half speed."),
    "text.{ns}.screen.alchemy.tab.body": ("Bedenim", "My Body"),
    "text.{ns}.screen.alchemy.body_none": ("Bedenin temiz: hiçbir mutasyonun yok. Aşırı yüklenmiş bir nakil, Bilinmeyen Şişe ya da Mutajen bunu değiştirebilir.",
                                           "Your body is clean: no mutations. An overloaded transfer, a Mystery Bottle or a Mutagen could change that."),
    "text.{ns}.screen.alchemy.body_stage": ("Aşama: %s / %s", "Stage: %s / %s"),
    "text.{ns}.screen.alchemy.body_locked": ("Kararlılık Mührü ile sabitlendi: büyümez.", "Fixed by a Stability Seal: it grows no more."),
    "text.{ns}.screen.alchemy.body_grows": ("Riskli şeyler yapmaya devam edersen büyür.", "It grows if you keep taking risks."),
    "text.{ns}.screen.alchemy.body_how": ("Yalnız Kan Temizleme bir mutasyonu siler.", "Only Blood Cleansing takes a mutation away."),
    # the kekkei genkai serums
    "text.{ns}.alchemy.recipe.sharingan_serum": ("Sharingan Serumu (Usta)", "Sharingan Serum (Master)"),
    "text.{ns}.alchemy.recipe.mokuton_serum": ("Mokuton Serumu (Usta)", "Wood Release Serum (Master)"),
    "text.{ns}.alchemy.recipe.rinnegan_serum": ("Rinnegan Serumu (Usta)", "Rinnegan Serum (Master)"),
    "text.{ns}.alchemy.riddle.sharingan_serum": ("Bir Uchiha özü, bir Uchiha efsanesinin kanı, katalizör, ender gözü ve şırınga.",
                                                 "An Uchiha essence, the blood of an Uchiha legend, the catalyst, an eye of ender and a syringe."),
    "text.{ns}.alchemy.riddle.mokuton_serum": ("Bir Senju özü, bir Senju efsanesinin kanı, katalizör, meşe fidanı ve şırınga.",
                                               "A Senju essence, the blood of a Senju legend, the catalyst, an oak sapling and a syringe."),
    "text.{ns}.alchemy.riddle.rinnegan_serum": ("Bir Uchiha özü, bir Uchiha ve bir Senju efsanesinin kanı, katalizör ve şırınga: iki soyun birleştiği göz.",
                                                "An Uchiha essence, the blood of an Uchiha and a Senju legend, the catalyst and a syringe: the eye where two lines meet."),
    "text.{ns}.alchemy.ing.legend_blood": ("Efsane Kanı (%s)", "Legend's Blood (%s)"),
    "text.{ns}.alchemy.ing.essence_of": ("%s Özü", "%s Essence"),
}

ADVANCEMENTS = [
    ("order", "first_pill", f"{NS}:alchemy_board", "task", "Sipariş", "Simya Panosu'ndan bir sipariş teslim et.", "Order Up", "Deliver an order at an Alchemy Board."),
    ("urgent", "order", f"{NS}:antidote", "challenge", "Kage'nin Kurtarıcısı", "Acil siparişi herkesten önce getir.", "The Kage's Saviour", "Win an urgent order."),
    ("lost_recipe", "first_pill", f"{NS}:lost_recipe_fragment", "goal", "Kayıp Tarif", "Bir Kayıp Tarif'in üç parçasını oku.", "Lost Recipe", "Read all three fragments of a Lost Recipe."),
    ("all_lost", "lost_recipe", f"{NS}:rebirth_pill", "challenge", "Beş Kayıp Tarif", "Beş Kayıp Tarif'in hepsini öğren.", "All Five", "Learn all five Lost Recipes."),
    ("legend", "all_lost", f"{NS}:alchemist_robe", "challenge", "Efsane Simyacı", "Efsane Simyacı ol.", "Legendary Alchemist", "Become a Legendary Alchemist."),
    ("mutation", "first_pill", f"{NS}:mutagen", "task", "Değişim", "Bedenin bir mutasyona uğrasın.", "Changed", "Get a mutation."),
    ("stable_mutation", "mutation", f"{NS}:stability_seal", "goal", "Sabit Mutasyon", "Bir mutasyonu Kararlılık Mührü ile sabitle.", "Fixed for Good", "Fix a mutation with a Stability Seal."),
]


def main():
    tex_i, tex_b = f"{RES}/textures/item", f"{RES}/textures/block"
    sheet = Image.new("RGBA", (18 * len(ITEMS), 16), (0, 0, 0, 0))
    for i, (key, draw) in enumerate(ITEMS.items()):
        img = draw()
        img.save(f"{tex_i}/{key}.png")
        sheet.alpha_composite(img, (i * 18, 0))
        if key != "life_tree_seed":
            write(f"{RES}/models/item/{key}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{key}"}})
    write(f"{RES}/models/item/life_tree_seed.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/life_tree_seed"}})
    sheet.resize((sheet.width * 6, sheet.height * 6), Image.NEAREST).save("assets-source/alchemy/previews/legends.png")

    # smoke and dust: translucent cubes
    cloud((150, 154, 160), 205).save(f"{tex_b}/smoke.png")
    cloud((190, 168, 110), 160).save(f"{tex_b}/chakra_dust.png")
    for key in ("smoke", "chakra_dust"):
        write(f"{RES}/models/block/{key}.json", {"parent": "minecraft:block/cube_all", "render_type": "minecraft:translucent",
                                                 "textures": {"all": f"{NS}:block/{key}"}})
        write(f"{RES}/blockstates/{key}.json", {"variants": {"": {"model": f"{NS}:block/{key}"}}})
    # the board: two posts and a notice board
    board().save(f"{tex_b}/alchemy_board.png")
    write(f"{RES}/models/block/alchemy_board.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
        "textures": {"particle": f"{NS}:block/alchemy_board", "board": f"{NS}:block/alchemy_board", "post": "minecraft:block/stripped_dark_oak_log"},
        "elements": [
            {"from": [1, 0, 7], "to": [3, 16, 9], "faces": {f: {"texture": "#post"} for f in ("north", "south", "east", "west", "up", "down")}},
            {"from": [13, 0, 7], "to": [15, 16, 9], "faces": {f: {"texture": "#post"} for f in ("north", "south", "east", "west", "up", "down")}},
            {"from": [0, 4, 6.5], "to": [16, 15, 8.5], "faces": {"north": {"texture": "#board", "uv": [0, 1, 16, 12]},
                                                                  "south": {"texture": "#post"}, "east": {"texture": "#post"},
                                                                  "west": {"texture": "#post"}, "up": {"texture": "#post"}, "down": {"texture": "#post"}}}]})
    write(f"{RES}/blockstates/alchemy_board.json", {"variants": {f"facing={f}": ({"model": f"{NS}:block/alchemy_board", "y": y} if y else {"model": f"{NS}:block/alchemy_board"})
                                                                 for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    write(f"{RES}/models/item/alchemy_board.json", {"parent": f"{NS}:block/alchemy_board"})
    write(f"{DATA}/loot_tables/blocks/alchemy_board.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": f"{NS}:alchemy_board"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    write(f"{DATA}/recipes/alchemy_board.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["PPP", "PBP", "S S"],
        "key": {"P": {"tag": "minecraft:planks"}, "B": {"item": "minecraft:writable_book"}, "S": {"item": "minecraft:stick"}},
        "result": {"item": f"{NS}:alchemy_board"}})
    # the Life Tree
    life_tree().save(f"{tex_b}/life_tree.png")
    write(f"{RES}/models/block/life_tree.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout",
                                                 "textures": {"cross": f"{NS}:block/life_tree"}})
    write(f"{RES}/blockstates/life_tree.json", {"multipart": [{"apply": {"model": f"{NS}:block/life_tree"}}]})
    # the robe's armour layer
    os.makedirs(f"{RES}/textures/models/armor", exist_ok=True)
    robe_layer().save(f"{RES}/textures/models/armor/alchemist_layer_1.png")
    # the mutation overlays
    os.makedirs(f"{RES}/textures/entity/mutation", exist_ok=True)
    keys = ["stone_skin", "crimson_veins", "unstable_chakra", "snake_eye", "bone_spikes", "silent_blood"]
    prev = Image.new("RGBA", (66 * len(keys), 64), (0, 0, 0, 0))
    for i, key in enumerate(keys):
        img = mutation(key)
        img.save(f"{RES}/textures/entity/mutation/{key}.png")
        prev.alpha_composite(img, (i * 66, 0))
    prev.resize((prev.width * 3, prev.height * 3), Image.NEAREST).save("assets-source/alchemy/previews/mutations.png")

    tr, en = {}, {}
    for key, (t, e) in LANG.items():
        tr[key.format(ns=NS)] = t
        en[key.format(ns=NS)] = e
    for path, parent, icon, frame, tt, td, et, ed in ADVANCEMENTS:
        write(f"{DATA}/advancements/alchemy/{path}.json", {
            "parent": f"{NS}:alchemy/{parent}",
            "display": {"icon": {"item": icon}, "title": {"translate": f"advancements.{NS}.alchemy.{path}.title"},
                        "description": {"translate": f"advancements.{NS}.alchemy.{path}.description"}, "frame": frame,
                        "show_toast": True, "announce_to_chat": frame == "challenge", "hidden": False},
            "criteria": {"code": {"trigger": "minecraft:impossible"}}})
        tr[f"advancements.{NS}.alchemy.{path}.title"], tr[f"advancements.{NS}.alchemy.{path}.description"] = tt, td
        en[f"advancements.{NS}.alchemy.{path}.title"], en[f"advancements.{NS}.alchemy.{path}.description"] = et, ed
    set_lang(f"{RES}/lang/tr_tr.json", tr)
    set_lang(f"{RES}/lang/en_us.json", en)
    print("items", len(ITEMS), "lang", len(tr))


if __name__ == "__main__":
    main()
