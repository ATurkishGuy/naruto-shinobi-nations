"""The Herb Way (PLAN_SIMYA_FAZ4.md): pill, salve and poison textures, the nature sigils, their item models, the
alchemy advancements and the language lines.

    python assets-source/alchemy/make_pill_assets.py        (from the project root)

16 x 16 pixel art drawn here cell by cell so it can be redrawn and tuned. Writes only these files; language lines are
added (or replaced) by key, the rest of the language files is left as it is. Previews: assets-source/alchemy/previews/.
"""
import json
import math
import os
import re

from PIL import Image

RES = "src/main/resources/assets/naruto_shinobi_nations"
DATA = "src/main/resources/data/naruto_shinobi_nations"
NS = "naruto_shinobi_nations"
OUT = (40, 28, 30, 255)


def canvas():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def px(img, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        img.putpixel((x, y), c)


def rgb(h, a=255):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255, a)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3],)


def disc(img, cx, cy, r, base, outline=OUT, light=None):
    """A shaded ball: lit from the top left, dark bottom right, outlined."""
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if d <= r:
                lx, ly = (x + 0.5 - cx) / r, (y + 0.5 - cy) / r
                f = 1.15 - 0.45 * (lx + ly) / 2 - 0.25 * (d / r) ** 2
                px(img, x, y, shade(base, f))
            elif d <= r + 1.0:
                px(img, x, y, outline)
    hl = light or shade(base, 1.6)
    px(img, int(cx - r * 0.45), int(cy - r * 0.45), hl)
    px(img, int(cx - r * 0.45) + 1, int(cy - r * 0.45), shade(hl, 0.9))
    px(img, int(cx - r * 0.45), int(cy - r * 0.45) + 1, shade(hl, 0.9))


def pill(base, bands=None):
    img = canvas()
    disc(img, 7.5, 8.5, 4.6, base)
    if bands:   # the Three-Colour Pill: three bands, top to bottom
        for y in range(16):
            for x in range(16):
                c = img.getpixel((x, y))
                if c[3] == 0 or c[:3] == OUT[:3]:
                    continue
                band = bands[0] if y < 7 else bands[1] if y < 10 else bands[2]
                lum = sum(c[:3]) / (3 * 255)
                img.putpixel((x, y), shade(band, 0.55 + lum * 0.8))
    # a small second pill behind, a little darker: a handful
    small = canvas()
    disc(small, 12.0, 4.0, 2.4, shade(base if not bands else bands[2], 0.85))
    small.alpha_composite(img)
    return small


def vial(liquid, cork=(140, 95, 55, 255), glass=(210, 232, 240, 140), shape="vial"):
    img = canvas()
    if shape == "vial":   # a narrow vial, liquid two thirds up
        for y in range(4, 15):
            for x in range(6, 10):
                inside = y >= 7
                px(img, x, y, shade(liquid, 1.25 if x == 6 else 0.8 if x == 9 else 1.0) if inside else glass)
        for y in range(4, 15):
            px(img, 5, y, OUT)
            px(img, 10, y, OUT)
        for x in range(5, 11):
            px(img, x, 15, OUT)
        for x in range(6, 10):
            px(img, x, 2, cork)
            px(img, x, 3, shade(cork, 0.8))
        px(img, 5, 2, OUT); px(img, 10, 2, OUT); px(img, 5, 3, OUT); px(img, 10, 3, OUT)
        for x in range(6, 10):
            px(img, x, 1, OUT)
        px(img, 7, 8, shade(liquid, 1.7))
    elif shape == "flask":   # a round-bellied flask
        disc(img, 8, 10.5, 4.3, liquid)
        for y in range(2, 7):
            px(img, 7, y, glass); px(img, 8, y, glass)
            px(img, 6, y, OUT); px(img, 9, y, OUT)
        for x in range(6, 10):
            px(img, x, 1, cork)
        px(img, 5, 1, OUT); px(img, 10, 1, OUT)
    elif shape == "dropper":   # a dropper bottle: square body, black bulb
        for y in range(7, 15):
            for x in range(4, 12):
                px(img, x, y, shade(liquid, 1.2 if x < 6 else 0.85 if x > 9 else 1.0))
        for y in range(7, 15):
            px(img, 3, y, OUT); px(img, 12, y, OUT)
        for x in range(3, 13):
            px(img, x, 15, OUT); px(img, x, 6, OUT)
        for y in range(3, 6):
            for x in range(6, 10):
                px(img, x, y, (35, 30, 34, 255))
        for x in range(7, 9):
            px(img, x, 2, (55, 48, 52, 255))
        px(img, 5, 9, shade(liquid, 1.8))
    return img


def jar(salve, lid=(150, 105, 60, 255)):
    img = canvas()
    for y in range(7, 15):
        for x in range(3, 13):
            px(img, x, y, (226, 214, 190, 255) if y > 8 else shade(salve, 1.1))
    for y in range(7, 15):
        px(img, 2, y, OUT); px(img, 13, y, OUT)
    for x in range(2, 14):
        px(img, x, 15, OUT)
    for x in range(3, 13):   # a band of the salve seen through the jar's mouth
        px(img, x, 9, shade(salve, 0.9))
        px(img, x, 10, shade(salve, 0.75))
    for x in range(2, 14):   # the wooden lid, a little open
        px(img, x, 5, lid); px(img, x, 6, shade(lid, 0.75))
        px(img, x, 4, OUT)
    px(img, 1, 5, OUT); px(img, 14, 5, OUT); px(img, 1, 6, OUT); px(img, 14, 6, OUT)
    for x in range(6, 10):
        px(img, x, 3, shade(lid, 0.9))
    px(img, 5, 12, (245, 238, 220, 255))
    return img


def packet(powder):
    """A folded paper packet with a heap of powder spilling from its open corner."""
    img = canvas()
    paper, fold = (236, 226, 200, 255), (196, 182, 150, 255)
    for y in range(4, 14):
        for x in range(2, 12):
            if x + (13 - y) < 18:
                px(img, x, y, paper if (x + y) % 7 else fold)
    for y in range(4, 14):
        px(img, 1, y, OUT)
    for x in range(1, 12):
        px(img, x, 14, OUT)
        px(img, x, 3, OUT)
    for i in range(10):
        px(img, 12 - i // 2, 4 + i, fold)
    for (x, y) in [(10, 10), (11, 10), (12, 11), (11, 11), (10, 11), (13, 12), (12, 12), (11, 12), (10, 12), (14, 13), (13, 13), (12, 13), (11, 13)]:
        px(img, x, y, shade(powder, 1.0 + ((x * 3 + y) % 3) * 0.15))
    px(img, 13, 9, shade(powder, 1.3))
    px(img, 14, 11, shade(powder, 1.2))
    return img


def sigil(color, glyph):
    """A round seal in the nature's colour with a light glyph."""
    img = canvas()
    base = rgb(color)
    disc(img, 8, 8, 6.6, shade(base, 0.75), outline=(30, 22, 18, 255), light=shade(base, 1.2))
    g = shade(base, 1.9) if sum(base[:3]) < 600 else (60, 45, 35, 255)
    for (x, y) in glyph:
        px(img, x, y, g)
    return img


GLYPHS = {
    "fire": [(8, 4), (7, 5), (8, 5), (7, 6), (8, 6), (9, 6), (6, 7), (7, 7), (9, 7), (6, 8), (9, 8), (10, 8), (6, 9), (7, 9), (10, 9), (7, 10), (8, 10), (9, 10), (8, 11)],
    "wind": [(5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (10, 5), (5, 8), (6, 8), (7, 8), (8, 8), (9, 8), (10, 8), (11, 7), (6, 10), (7, 10), (8, 10), (9, 10), (10, 11)],
    "lightning": [(9, 3), (8, 4), (8, 5), (7, 6), (7, 7), (8, 7), (9, 7), (9, 8), (8, 9), (8, 10), (7, 11), (7, 12)],
    "earth": [(5, 5), (6, 5), (7, 5), (8, 5), (9, 5), (10, 5), (5, 6), (10, 6), (5, 7), (10, 7), (5, 8), (10, 8), (5, 9), (10, 9), (5, 10), (6, 10), (7, 10), (8, 10), (9, 10), (10, 10), (7, 7), (8, 8)],
    "water": [(8, 4), (8, 5), (7, 6), (8, 6), (7, 7), (9, 7), (6, 8), (9, 8), (6, 9), (10, 9), (6, 10), (10, 10), (7, 11), (8, 11), (9, 11)],
    "yin": [(9, 4), (8, 5), (7, 6), (7, 7), (6, 8), (7, 9), (7, 10), (8, 11), (9, 12), (10, 5), (10, 11)],
    "yang": [(8, 5), (7, 6), (8, 6), (9, 6), (6, 7), (7, 7), (8, 7), (9, 7), (10, 7), (6, 8), (7, 8), (8, 8), (9, 8), (10, 8), (7, 9), (8, 9), (9, 9), (8, 10), (8, 3), (8, 12), (4, 8), (12, 8)],
    "blood": [(8, 4), (8, 5), (7, 6), (8, 6), (9, 6), (7, 7), (8, 7), (9, 7), (6, 8), (7, 8), (8, 8), (9, 8), (10, 8), (6, 9), (7, 9), (8, 9), (9, 9), (10, 9), (7, 10), (8, 10), (9, 10)],
}
NATURE_COLOR = {"fire": 0xE0452A, "wind": 0x5FBF6A, "lightning": 0xF2D43C, "earth": 0x9A6B3A, "water": 0x3C7FD8,
                "yin": 0x7A4FB0, "yang": 0xF4EEDB, "blood": 0xA0182A}

PILLS = {
    "soldier_pill": lambda: pill(rgb(0xB8893E)),
    "blood_pill": lambda: pill(rgb(0x9A1A26)),
    "chakra_pill": lambda: pill(rgb(0x3E8FDB)),
    "cold_blood": lambda: vial(rgb(0x8FD3F0)),
    "healing_salve": lambda: jar(rgb(0x5FAF63)),
    "antidote": lambda: vial(rgb(0xE6DDA8), cork=(70, 120, 60, 255), shape="flask"),
    "weapon_poison": lambda: vial(rgb(0x5E2484), cork=(40, 40, 40, 255), shape="flask"),
    "night_eye": lambda: vial(rgb(0xE8D25A), shape="dropper"),
    "wind_step": lambda: packet(rgb(0x7FD68A)),
    "three_color_pill": lambda: pill(rgb(0xD84A3A), bands=[rgb(0x4CAF50), rgb(0xF2C94C), rgb(0xD8402E)]),
}

LANG = {
    # item names
    "item.{ns}.soldier_pill": ("Asker Hapı", "Soldier Pill"),
    "item.{ns}.blood_pill": ("Kan Hapı", "Blood Pill"),
    "item.{ns}.chakra_pill": ("Çakra Hapı", "Chakra Pill"),
    "item.{ns}.cold_blood": ("Soğuk Kan", "Cold Blood"),
    "item.{ns}.healing_salve": ("Şifa Merhemi", "Healing Salve"),
    "item.{ns}.antidote": ("Panzehir", "Antidote"),
    "item.{ns}.weapon_poison": ("Silah Zehri", "Blade Poison"),
    "item.{ns}.night_eye": ("Gece Gözü Damlası", "Night Eye Drops"),
    "item.{ns}.wind_step": ("Rüzgar Adımı Tozu", "Wind Step Powder"),
    "item.{ns}.three_color_pill": ("Üç Renkli Hap", "Three-Colour Pill"),
    "item.{ns}.nature_sigil_fire": ("Ateş Mührü", "Fire Sigil"),
    "item.{ns}.nature_sigil_wind": ("Rüzgar Mührü", "Wind Sigil"),
    "item.{ns}.nature_sigil_lightning": ("Şimşek Mührü", "Lightning Sigil"),
    "item.{ns}.nature_sigil_earth": ("Toprak Mührü", "Earth Sigil"),
    "item.{ns}.nature_sigil_water": ("Su Mührü", "Water Sigil"),
    "item.{ns}.nature_sigil_yin": ("Yin Mührü", "Yin Sigil"),
    "item.{ns}.nature_sigil_yang": ("Yang Mührü", "Yang Sigil"),
    "item.{ns}.nature_sigil_blood": ("Kan Mührü", "Blood Sigil"),
    # natures
    "text.{ns}.alchemy.nature.fire": ("Ateş", "Fire"),
    "text.{ns}.alchemy.nature.wind": ("Rüzgar", "Wind"),
    "text.{ns}.alchemy.nature.lightning": ("Şimşek", "Lightning"),
    "text.{ns}.alchemy.nature.earth": ("Toprak", "Earth"),
    "text.{ns}.alchemy.nature.water": ("Su", "Water"),
    "text.{ns}.alchemy.nature.yin": ("Yin", "Yin"),
    "text.{ns}.alchemy.nature.yang": ("Yang", "Yang"),
    "text.{ns}.alchemy.nature.blood": ("Kan", "Blood"),
    # tiers
    "text.{ns}.alchemy.tier.crude": ("Kaba", "Crude"),
    "text.{ns}.alchemy.tier.clean": ("Temiz", "Clean"),
    "text.{ns}.alchemy.tier.fine": ("Usta İşi", "Fine"),
    "text.{ns}.alchemy.tier.flawless": ("Kusursuz", "Flawless"),
    # recipes (the notebook) and riddles
    "text.{ns}.alchemy.recipe.pill_soldier_pill": ("Asker Hapı", "Soldier Pill"),
    "text.{ns}.alchemy.recipe.pill_blood_pill": ("Kan Hapı", "Blood Pill"),
    "text.{ns}.alchemy.recipe.pill_chakra_pill": ("Çakra Hapı", "Chakra Pill"),
    "text.{ns}.alchemy.recipe.pill_cold_blood": ("Soğuk Kan", "Cold Blood"),
    "text.{ns}.alchemy.recipe.pill_healing_salve": ("Şifa Merhemi", "Healing Salve"),
    "text.{ns}.alchemy.recipe.pill_antidote": ("Panzehir (Kalfa)", "Antidote (Journeyman)"),
    "text.{ns}.alchemy.recipe.pill_weapon_poison": ("Silah Zehri (Kalfa)", "Blade Poison (Journeyman)"),
    "text.{ns}.alchemy.recipe.pill_night_eye": ("Gece Gözü Damlası (Kalfa)", "Night Eye Drops (Journeyman)"),
    "text.{ns}.alchemy.recipe.pill_wind_step": ("Rüzgar Adımı Tozu (Kalfa)", "Wind Step Powder (Journeyman)"),
    "text.{ns}.alchemy.recipe.pill_three_color_pill": ("Üç Renkli Hap (Usta)", "Three-Colour Pill (Master)"),
    "text.{ns}.alchemy.riddle.pill_soldier_pill": (
        "Bir askerin karnını doyuran şey: tarladan gelen, toprağın gücünü ve güneşin sıcaklığını taşıyan. Ekmekle başla. (Yang 3, Toprak 2)",
        "What fills a soldier: from the field, the earth's strength and the sun's warmth. Start with bread. (Yang 3, Earth 2)"),
    "text.{ns}.alchemy.riddle.pill_blood_pill": (
        "Kaybedilen kanı yine kan geri getirir; yanına bolca güneş koy. (Kan 1, Yang 3)",
        "Lost blood is brought back by blood; give it plenty of sun. (Blood 1, Yang 3)"),
    "text.{ns}.alchemy.riddle.pill_chakra_pill": (
        "Zihnin karanlığı ve şimşeğin kıvılcımı. Su katma, kıvılcım söner. (Yin 2, Şimşek 2, Su yok)",
        "The mind's dark and the lightning's spark. No water, or the spark dies. (Yin 2, Lightning 2, no Water)"),
    "text.{ns}.alchemy.riddle.pill_cold_blood": (
        "Buz gibi su ve biraz gölge; ateş bu kazana yaklaşmasın. (Su 3, Yin 1, Ateş yok)",
        "Ice-cold water and a little shade; keep fire away from this pot. (Water 3, Yin 1, no Fire)"),
    "text.{ns}.alchemy.riddle.pill_healing_salve": (
        "Arının tatlısı yarayı kapatır: su ve güneş, eşit. (Su 2, Yang 2)",
        "The bee's sweetness closes wounds: water and sun, alike. (Water 2, Yang 2)"),
    "text.{ns}.alchemy.riddle.pill_antidote": (
        "Zehri yenmek için iki yüzü de gerek: gölge ve ışık, suyun içinde. Ateş yok. (Su 2, Yin 1, Yang 1)",
        "To beat poison you need both faces: shade and light, in water. No fire. (Water 2, Yin 1, Yang 1)"),
    "text.{ns}.alchemy.riddle.pill_weapon_poison": (
        "Örümceğin gözü kararınca rüzgâr onu bıçağa taşır. (Yin 3, Rüzgar 1)",
        "When the spider's eye turns, the wind carries it to the blade. (Yin 3, Wind 1)"),
    "text.{ns}.alchemy.riddle.pill_night_eye": (
        "Karanlıkta parlayan mürekkep ve bir damla gölge: gece gündüz olur. (Şimşek 2, Su 1, Yin 1)",
        "Ink that glows in the dark and a drop of shade: night turns to day. (Lightning 2, Water 1, Yin 1)"),
    "text.{ns}.alchemy.riddle.pill_wind_step": (
        "Tavşanın ayağı ve kuşun tüyü: ayakların yere değmesin. (Rüzgar 3, Yang 1)",
        "A rabbit's foot and a bird's feather: let your feet not touch the ground. (Wind 3, Yang 1)"),
    "text.{ns}.alchemy.riddle.pill_three_color_pill": (
        "Altın elma, magma ve ekmek: üç renk, üç kat güç. Bedeli sonra ödenir. (Yang 4, Ateş 2, Toprak 1)",
        "Golden apple, magma and bread: three colours, three times the strength. The price comes after. (Yang 4, Fire 2, Earth 1)"),
    # what each does
    "text.{ns}.alchemy.pill_effect.soldier_pill": ("Karnı doyurur, bir süre acıktırmaz, çakranın bir kısmını doldurur.", "Fills you, keeps hunger off for a while, refills some chakra."),
    "text.{ns}.alchemy.pill_effect.blood_pill": ("Anında 4 kalp ve kısa yenilenme.", "4 hearts at once and a short regeneration."),
    "text.{ns}.alchemy.pill_effect.chakra_pill": ("Çakranın üçte birini anında doldurur.", "Refills a third of your chakra at once."),
    "text.{ns}.alchemy.pill_effect.cold_blood": ("Ateşi söndürür; 3 dakika ateşe dayanıklılık.", "Puts out fire; 3 minutes of fire resistance."),
    "text.{ns}.alchemy.pill_effect.healing_salve": ("Kendine ya da bir dosta sağ tıkla sür: zehri ve yanığı siler, iyileştirir.", "Right-click on yourself or a friend: clears poison and burns, heals."),
    "text.{ns}.alchemy.pill_effect.antidote": ("Zehri, bulantıyı ve klan ret belirtilerini keser; bir dakika zehir işlemez.", "Ends poison, nausea and clan rejection; poison cannot take you for a minute."),
    "text.{ns}.alchemy.pill_effect.weapon_poison": ("Silahı öbür eline al ve kullan: sonraki 6 vuruş zehirler.", "Hold the weapon in your other hand and use it: the next 6 blows poison."),
    "text.{ns}.alchemy.pill_effect.night_eye": ("3 dakika gece görüşü; yakındaki canlılar parlar.", "3 minutes of night vision; living things nearby glow."),
    "text.{ns}.alchemy.pill_effect.wind_step": ("2 dakika hız ve yüksek zıplama.", "2 minutes of speed and high jumps."),
    "text.{ns}.alchemy.pill_effect.three_color_pill": ("30 saniye büyük güç ve direnç, ardından 1 dakika ağır halsizlik.", "30 seconds of great strength and resistance, then a minute of heavy weakness."),
    # tooltips
    "text.{ns}.tooltip.alchemy.pill_load": ("Hap yükü: %s", "Pill load: %s"),
    "text.{ns}.tooltip.alchemy.maker": ("Yapan: Usta %s", "Made by %s"),
    "text.{ns}.tooltip.alchemy.natures": ("Özler: ", "Essences: "),
    "text.{ns}.tooltip.alchemy.natures_unknown": ("Özler: ??? (Simya Masası'nda tek başına incele)", "Essences: ??? (analyse it alone at an Alchemy Table)"),
    "text.{ns}.tooltip.alchemy.poisoned": ("Zehirli (%s vuruş)", "Poisoned (%s blows)"),
    # messages
    "text.{ns}.message.alchemy.analysed": ("İncelendi: %s → %s", "Analysed: %s → %s"),
    "text.{ns}.message.alchemy.near_pill": ("Sıvı bir şeye benzemeye başladı... Bir şey eksik.", "The brew is starting to look like something... Something is missing."),
    "text.{ns}.message.alchemy.pill_needs_title": ("Bu karışım tutacak ama elin henüz yetmiyor: %s olmalısın.", "This brew would take, but your hand is not sure enough yet: you must be a %s."),
    "text.{ns}.message.alchemy.first_in_world": ("✦ %s dünyada ilk kez bir tarif buldu: %s! ✦", "✦ %s is the first in the world to find a recipe: %s! ✦"),
    "text.{ns}.message.alchemy.village_discovery": ("%s yeni bir tarif keşfetti: %s", "%s found a new recipe: %s"),
    "text.{ns}.message.alchemy.load": ("Hap yükü %s %s", "Pill load %s %s"),
    "text.{ns}.message.alchemy.overdose": ("Bedenin daha fazla hap kaldıramıyor! Zehirlendin.", "Your body cannot take another pill! You are poisoned."),
    "text.{ns}.message.alchemy.three_color_crash": ("Üç Renkli Hap'ın bedeli: bedenin tükendi.", "The Three-Colour Pill's price: your body is spent."),
    "text.{ns}.message.alchemy.poison_needs_weapon": ("Zehri sürmek için silahı öbür eline al.", "Hold a weapon in your other hand to coat it."),
    "text.{ns}.message.alchemy.poison_coated": ("%s zehirlendi.", "%s is poisoned."),
    "text.{ns}.message.alchemy.salved": ("Merhemi %s üzerine sürdün.", "You salved %s."),
    "text.{ns}.message.alchemy.salved_by": ("%s sana merhem sürdü.", "%s salved your wounds."),
    # the table screen
    "text.{ns}.screen.alchemy.wheel": ("Beş Doğa Çarkı", "Five Natures Wheel"),
    "text.{ns}.screen.alchemy.wheel_empty": ("Kazanda bilinen bir öz yok.", "No known essence in the pot."),
    "text.{ns}.screen.alchemy.wheel_unknown": ("%s şeyin özü bilinmiyor.", "%s things' essences unknown."),
    "text.{ns}.screen.alchemy.wheel_clash": ("Doğalar çatışıyor: karışım bulanıklaşır.", "The natures clash: the brew clouds."),
    "text.{ns}.screen.alchemy.wheel_balance": ("Yin ve Yang dengede: karışım berraklaşır.", "Yin and Yang balance: the brew clears."),
    "text.{ns}.screen.alchemy.wheel_help": ("Ateş > Rüzgar > Şimşek > Toprak > Su > Ateş", "Fire > Wind > Lightning > Earth > Water > Fire"),
    "text.{ns}.screen.alchemy.brew_near": ("Sıvı bir şeye benzemeye başladı...", "The brew is starting to look like something..."),
    "text.{ns}.screen.alchemy.brew_clear": ("Sıvı berraklaştı: %s", "The brew is clear: %s"),
    "text.{ns}.screen.alchemy.brew_clear_unknown": ("Sıvı berraklaştı... Bu yeni bir şey!", "The brew is clear... This is something new!"),
    "text.{ns}.screen.alchemy.new_recipe": ("Deftere yeni bir tarif yazıldı", "A new recipe in your notebook"),
    "text.{ns}.screen.alchemy.first_in_world": ("Dünyada ilk bulan sensin!", "You are the first in the world!"),
    "text.{ns}.screen.alchemy.discovered_stamp": ("KEŞFEDİLDİ", "DISCOVERED"),
    # the stirring game (Chakra Flow)
    "text.{ns}.screen.alchemy.mix_tooltip_flow": (
        "Tıkla: Çakra Akışı başlar. Dönen ışık parlayan işarete gelince 3 kez tıkla; tam isabet hapı saflaştırır (en çok +20). Shift+tıkla: hemen karıştır (−10 saflık). Bedel: %s çakra (Kalfa ve Usta: 20).",
        "Click: Chakra Flow begins. Click 3 times as the light reaches the glowing mark; perfect strokes purify the pill (up to +20). Shift+click: mix at once (−10 purity). Cost: %s chakra (Journeyman and Master: 20)."),
    "text.{ns}.screen.alchemy.flow_strike": ("Vur! %s/%s", "Strike! %s/%s"),
    "text.{ns}.screen.alchemy.flow_perfect": ("Mükemmel!", "Perfect!"),
    "text.{ns}.screen.alchemy.flow_good": ("İyi", "Good"),
    "text.{ns}.screen.alchemy.flow_miss": ("Kaçtı", "Missed"),
    # the notebook
    "text.{ns}.screen.alchemy.tab.ingredients": ("Malzemeler", "Ingredients"),
    "text.{ns}.screen.alchemy.ingredients_found": ("Bulunan: %s / %s", "Found: %s / %s"),
    "text.{ns}.screen.alchemy.ingredients_how": (
        "Bir şeyin özünü öğrenmek için onu bir karışımda kullan ya da Simya Masası'na tek başına koyup Karıştır'a bas (5 çakra, eşya harcanmaz).",
        "To learn a thing's essences, use it in a mix, or put it alone in an Alchemy Table and press Mix (5 chakra, nothing used up)."),
    "text.{ns}.screen.alchemy.natures_cycle": (
        "Doğalar birbirini yener: Ateş > Rüzgar > Şimşek > Toprak > Su > Ateş. Yenen ile yenilen aynı kazanda olursa karışım bulanır. Yin ile Yang eşitse berraklaşır. Haplar belli eşyaları değil, özlerin toplamını ister.",
        "The natures beat each other: Fire > Wind > Lightning > Earth > Water > Fire. A nature and the one it beats in one pot cloud the brew. Yin equal to Yang clears it. Pills want sums of essences, not certain items."),
}

ADVANCEMENTS = [
    # path, parent, icon item, frame, tr title, tr description, en title, en description
    ("root", None, f"{NS}:alchemy_table", "task", "Simya", "Bir Simya Masası aç.", "Alchemy", "Open an Alchemy Table."),
    ("analysis", "root", "minecraft:spyglass", "task", "Göz Kararı", "Bir şeyi kazanda tek başına inceleyip özünü öğren.", "By Eye", "Analyse one thing alone in the cauldron."),
    ("first_pill", "analysis", f"{NS}:soldier_pill", "task", "İlk Hap", "Bir hap, merhem ya da zehir yap.", "First Pill", "Make a pill, a salve or a poison."),
    ("balance", "first_pill", f"{NS}:nature_sigil_yang", "goal", "Denge", "Yin ile Yang'ı eşitleyip berrak bir hap yap.", "Balance", "Make a clear pill with Yin equal to Yang."),
    ("perfect", "balance", f"{NS}:three_color_pill", "challenge", "Kusursuz", "Adını taşıyan Kusursuz bir hap yap.", "Flawless", "Make a Flawless pill that bears your name."),
    ("server_first", "first_pill", "minecraft:writable_book", "challenge", "Dünyada İlk", "Bir tarifi bu dünyada herkesten önce bul.", "First in the World", "Find a recipe before anyone else in this world."),
    ("overdose", "first_pill", "minecraft:fermented_spider_eye", "task", "Fazla Hap", "Bedenin kaldıramayacağı kadar hap yut.", "One Pill Too Many", "Take more pills than your body can bear."),
]


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def set_lang(path, entries):
    """Adds or replaces these keys, keeping every other line and the file's order."""
    with open(path, encoding="utf-8") as f:
        text = f.read()
    for key, value in entries.items():
        line = f'  {json.dumps(key, ensure_ascii=False)}: {json.dumps(value, ensure_ascii=False)}'
        pattern = re.compile(r'^  ' + re.escape(json.dumps(key, ensure_ascii=False)) + r': .*?(,?)$', re.M)
        if pattern.search(text):
            text = pattern.sub(lambda m: line + m.group(1), text, count=1)
        else:
            text = re.sub(r'\n}\s*$', lambda m: ',\n' + line + '\n}\n', text, count=1)   # a lambda: "\n" inside a value stays escaped
    json.loads(text)   # still valid
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)


def main():
    previews = "assets-source/alchemy/previews"
    os.makedirs(previews, exist_ok=True)
    sheet = Image.new("RGBA", (16 * 10 + 9 * 2, 16 * 2 + 2), (0, 0, 0, 0))
    for i, (key, draw) in enumerate(PILLS.items()):
        img = draw()
        img.save(f"{RES}/textures/item/{key}.png")
        write(f"{RES}/models/item/{key}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{key}"}})
        sheet.alpha_composite(img, (i * 18, 0))
    for i, (key, color) in enumerate(NATURE_COLOR.items()):
        img = sigil(color, GLYPHS[key])
        img.save(f"{RES}/textures/item/nature_sigil_{key}.png")
        write(f"{RES}/models/item/nature_sigil_{key}.json",
              {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/nature_sigil_{key}"}})
        sheet.alpha_composite(img, (i * 18, 18))
    sheet.resize((sheet.width * 8, sheet.height * 8), Image.NEAREST).save(f"{previews}/herb_way_items.png")

    tr, en = {}, {}
    for key, (t, e) in LANG.items():
        tr[key.format(ns=NS)] = t
        en[key.format(ns=NS)] = e
    for path, parent, icon, frame, tt, td, et, ed in ADVANCEMENTS:
        adv = {
            "display": {
                "icon": {"item": icon},
                "title": {"translate": f"advancements.{NS}.alchemy.{path}.title"},
                "description": {"translate": f"advancements.{NS}.alchemy.{path}.description"},
                "frame": frame,
                "show_toast": True,
                "announce_to_chat": path in ("perfect", "server_first"),
                "hidden": path == "overdose",
            },
            "criteria": {"code": {"trigger": "minecraft:impossible"}},
        }
        if parent:
            adv["parent"] = f"{NS}:alchemy/{parent}"
        else:
            adv["display"]["background"] = "minecraft:textures/block/dark_oak_planks.png"
        write(f"{DATA}/advancements/alchemy/{path}.json", adv)
        tr[f"advancements.{NS}.alchemy.{path}.title"] = tt
        tr[f"advancements.{NS}.alchemy.{path}.description"] = td
        en[f"advancements.{NS}.alchemy.{path}.title"] = et
        en[f"advancements.{NS}.alchemy.{path}.description"] = ed
    set_lang(f"{RES}/lang/tr_tr.json", tr)
    set_lang(f"{RES}/lang/en_us.json", en)
    print("pills", len(PILLS), "sigils", len(NATURE_COLOR), "advancements", len(ADVANCEMENTS), "lang", len(tr))


if __name__ == "__main__":
    main()
