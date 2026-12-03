"""Senjutsu S6 assets (PLAN_SENJUTSU.md 4e, 9e): the sage marks drawn over a skin (64 x 64 overlays), the Natural Energy
Pill's texture and model, and the language lines of S6 (paths, clones, shoulder sages, Six Paths, the Sage's Guide).

    python assets-source/sage/make_sage_s6.py        (from the project root)
"""
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "alchemy"))
from make_pill_assets import set_lang, write  # noqa: E402

RES = "src/main/resources/assets/naruto_shinobi_nations"
NS = "naruto_shinobi_nations"
T = "text.naruto_shinobi_nations."

# The head's front face in a skin is x 8-15, y 8-15; the eyes sit on row 12 at x 9-10 and 13-14.
EYES = [(9, 12), (10, 12), (13, 12), (14, 12)]


def overlay(paint):
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    paint(im)
    return im


def px(im, x, y, c):
    im.putpixel((x, y), c)


def ring(im, color, rows=(11, 13), sides=True):
    """Pigment around both eyes: the row above and below each eye, and the outer corners."""
    for (x, y) in EYES:
        for r in rows:
            px(im, x, r, color)
    if sides:
        for (x, y) in ((8, 12), (15, 12), (8, 11), (15, 11)):
            px(im, x, y, color)


def toad_imperfect(im):
    red = (190, 40, 40, 230)
    for x in (9, 10, 13, 14):   # red lines under the eyes, running down the cheeks
        px(im, x, 13, red)
    for (x, y) in ((9, 14), (14, 14)):
        px(im, x, y, red)
    wart = (120, 150, 80, 200)
    for (x, y) in ((11, 13), (12, 13), (11, 14), (12, 14)):   # a broad toad nose
        px(im, x, y, wart)
    px(im, 10, 15, wart)
    px(im, 13, 9, wart)


def toad_perfect(im):
    ring(im, (235, 120, 30, 235))   # Naruto's orange pigment


def snake(im):
    ring(im, (120, 60, 160, 230))   # Kabuto's violet shadow
    for (x, y) in ((8, 13), (15, 13), (8, 14), (15, 14)):
        px(im, x, y, (150, 110, 180, 180))   # a few scales down the jaw


def slug(im):
    blue = (140, 210, 235, 230)
    for x in range(9, 15):   # a pale line across the brow
        px(im, x, 10, blue)
    for (x, y) in ((9, 13), (9, 14), (14, 13), (14, 14)):   # and down the cheeks
        px(im, x, y, blue)


def six_paths(im):
    ring(im, (235, 120, 30, 235))
    for x in range(9, 15):
        px(im, x, 9, (240, 200, 70, 240))   # a golden band on the brow


def pill_texture():
    base = Image.open(f"{RES}/textures/item/soldier_pill.png").convert("RGBA")
    out = Image.new("RGBA", base.size)
    for y in range(base.height):
        for x in range(base.width):
            r, g, b, a = base.getpixel((x, y))
            lum = (r + g + b) / 3 / 255
            out.putpixel((x, y), (int(110 * lum + 40), int(200 * lum + 30), int(70 * lum + 20), a))   # moss green and gold
    return out


def main():
    os.makedirs(f"{RES}/textures/entity/sage", exist_ok=True)
    for name, paint in (("toad_imperfect", toad_imperfect), ("toad_perfect", toad_perfect), ("snake", snake), ("slug", slug), ("six_paths", six_paths)):
        overlay(paint).save(f"{RES}/textures/entity/sage/{name}.png")
    pill_texture().save(f"{RES}/textures/item/nature_pill.png")
    write(f"{RES}/models/item/nature_pill.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/nature_pill"}})
    lines = {
        "item.naruto_shinobi_nations.nature_pill": ("Doğal Enerji Hapı", "Natural Energy Pill"),
        T + "alchemy.pill_effect.nature_pill": ("Bilgenin doğal enerji barının üçte birini doldurur.", "Fills a third of a sage's natural energy bar."),
        T + "alchemy.recipe.pill_nature_pill": ("Doğal Enerji Hapı (Kalfa)", "Natural Energy Pill (Journeyman)"),
        T + "alchemy.riddle.pill_nature_pill": ("Üç diyarın armağanı bir arada: dağın yağı, mağaranın derisi, ormanın incisi. (Toprak 2, Yin 1, Su 1, Kan 1)",
                                                "The three lands' gifts together: the mountain's oil, the cave's skin, the forest's pearl. (Earth 2, Yin 1, Water 1, Blood 1)"),
        T + "message.sage.switch.none": ("Geçebileceğin başka bir yol yok (önce bir yolu bitir, sonra başka bir ustaya git).",
                                         "No other path to switch to (finish one, then go to another master)."),
        T + "message.sage.switch.toad": ("Yol: Kurbağa", "Path: Toad"),
        T + "message.sage.switch.snake": ("Yol: Yılan", "Path: Snake"),
        T + "message.sage.switch.slug": ("Yol: Sümüklüböcek", "Path: Slug"),
        T + "message.sage.clone_energy": ("Klonun dağıldı: topladığı doğal enerji sana geçti (%%%s).", "Your clone dispersed: what it gathered is yours (%s%%)."),
        T + "message.sage.shoulders.up": ("Fukasaku ve Shima omuzlarına çıktı: sen dövüşürken onlar toplar.", "Fukasaku and Shima climb onto your shoulders: they gather while you fight."),
        T + "message.sage.shoulders.down": ("Fukasaku ve Shima omuzlarından indi.", "Fukasaku and Shima climb down."),
        T + "message.sage.shoulders.knocked": ("Darbe Fukasaku ile Shima'yı omuzlarından düşürdü!", "The blow knocked Fukasaku and Shima off your shoulders!"),
        T + "message.sage.six_paths": ("Doğa ile On Kuyruk bedeninde buluştu: ALTI YOL BİLGE MODU!", "Nature and the Ten-Tails meet in your body: SIX PATHS SAGE MODE!"),
        T + "sage.guide.1": ("BİLGE REHBERİ\n\nSenjutsu, doğanın enerjisini kendi çakranla dengeleyip kullanma sanatıdır. Üç diyar öğretir: Myōboku (kurbağalar), Ryūchi (yılanlar), Shikkotsu (sümüklüböcekler).",
                             "SAGE'S GUIDE\n\nSenjutsu is the art of balancing nature's energy with your own chakra. Three lands teach it: Myoboku (toads), Ryuchi (snakes), Shikkotsu (slugs)."),
        T + "sage.guide.2": ("BİLGE TUŞU (Y)\n\nKıpırdamadan basılı tut: doğal enerji toplarsın. Kısa bas: Bilge Modu açılır ya da kapanır (barın en az yarısı). Shift + bas: öğrendiğin yollar arasında geçiş.",
                             "THE SAGE KEY (Y)\n\nHold it and keep still: you gather natural energy. Tap it: Sage Mode opens or closes (at least half a bar). Shift + tap: switch between the paths you learned."),
        T + "sage.guide.3": ("DİKKAT\n\nBar doluyken bırakmazsan doğa seni taşa çevirir. Kımıldarsan ya da vurulursan toplama bozulur. Bar biterse beden yorulur.",
                             "CAREFUL\n\nKeep holding a full bar and nature turns you to stone. Moving or being hit breaks the gathering. An empty bar leaves the body worn out."),
        T + "sage.guide.4": ("GÜÇ\n\nBilge Modunda vuruşun ve jutsun güçlenir, aldığın hasar azalır, düşmezsin, canlıları duvar arkasından sezersin. Senjutsu, Altı Yol'un savunmalarını deler.",
                             "POWER\n\nIn Sage Mode your blows and jutsu grow, damage taken shrinks, falls don't hurt, you sense the living through walls. Senjutsu pierces the Six Paths' defences."),
        T + "sage.guide.5": ("YOLLAR\n\nKurbağa: çeviklik, küçük beden, çift zıplama.\nYılan: sezgi, Toprak Koparma, deri değiştirme.\nSümüklüböcek: iyileştirme, Katsuyu'nun Bin Parçası.",
                             "PATHS\n\nToad: agility, a smaller body, a double jump.\nSnake: the sense, Earth Ripping, shedding skin.\nSlug: healing, Katsuyu's Thousand Pieces."),
        T + "sage.guide.6": ("İLERİSİ\n\nTam Bilge olunca gölge klonların senin için toplar. Bir yolu bitirince başka bir ustaya gidebilirsin. On Kuyruk bedenindeyse: Altı Yol Bilge Modu.",
                             "BEYOND\n\nAs a perfect sage your shadow clones gather for you. Finish one path and another master may take you. With the Ten-Tails inside: Six Paths Sage Mode."),
    }
    set_lang(f"{RES}/lang/tr_tr.json", {k: v[0] for k, v in lines.items()})
    set_lang(f"{RES}/lang/en_us.json", {k: v[1] for k, v in lines.items()})
    print("s6 assets written")


if __name__ == "__main__":
    main()
