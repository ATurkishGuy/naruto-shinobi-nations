"""previews/turk_yeni_modeller.jpg: the old models beside the new ones."""
import os
from PIL import Image, ImageDraw, ImageFont
P = os.path.join(os.path.dirname(os.path.abspath(__file__)), "previews"); o = lambda n: Image.open(os.path.join(P, n)).convert("RGB"); F = lambda s: ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", s)
old = o("milletler_simdiki_modeller.jpg"); t, w, a, b = (o("_%s.png" % n) for n in ("tulpar", "bozkurt", "demir_dag", "demir_dag_erimis")); bg = (120, 150, 190)
im = Image.new("RGB", (2120, 2420), (28, 32, 40)); d = ImageDraw.Draw(im); y = 10
def row(title, was, pics, h):
    global y
    d.text((20, y), title, font=F(34), fill="white"); y += 52; x = 10
    if was: im.paste(old.crop(was).resize((290, 290)), (x, y)); d.text((x + 8, y + 296), "şimdiki", font=F(24), fill=(170, 180, 195))
    x = 310
    for p in pics: im.paste(p.resize((900, h)), (x, y)); x += 905
    y += h + 14
row("Tulpar: binilen kanatlı at, üstünde ok atılır", (300, 22, 600, 322), [t.crop((0, 0, 900, 760)), t.crop((0, 760, 900, 1520))], 760)
row("Bozkurt: Oğuz Kağan'ın gök yeleli kurdu", (0, 22, 300, 322), [w.crop((0, 0, 900, 760)), w.crop((900, 0, 1800, 760))], 760)
row("Ergenekon: demir dağ, sonra erimiş hâli", None, [a.crop((900, 0, 1800, 760)), b.crop((900, 0, 1800, 760))], 660)
im.crop((0, 0, 2120, y)).save(os.path.join(P, "turk_yeni_modeller.jpg"), quality=90)
