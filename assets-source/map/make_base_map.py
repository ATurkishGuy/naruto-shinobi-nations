"""Makes the shipped Shinobi World base map from base_map.png (one pixel per block, vanilla map colours, drawn
from the bundled template by BaseMapRenderTool: start a GameTest server with a file render_base_map.request in
its folder, then copy base_map_out/base_map.png here).

Writes, next to the mod's GUI textures:
- shinobi_world_map.png: the 1024x768 overview, one pixel per 4x4 blocks (the block at +2,+2 of each 4x4, the
  same pixel the client patches in for chunks a player has seen), shown when the map is zoomed out;
- shinobi_base_map/<pageX>_<pageZ>.png: 256x256 pages at one pixel per block, shown when zoomed in. Page
  coordinates are world blocks / 256, like the client's map pages.
Run: python make_base_map.py
"""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
GUI = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "assets",
                                    "naruto_shinobi_nations", "textures", "gui"))
MIN_X, MIN_Z = -1536, -3072
PAGE = 256

im = Image.open(os.path.join(HERE, "base_map.png")).convert("RGBA")
w, h = im.size
assert (w, h) == (4096, 3072), im.size

overview = Image.new("RGBA", (w // 4, h // 4))
src, dst = im.load(), overview.load()
for y in range(h // 4):
    for x in range(w // 4):
        dst[x, y] = src[x * 4 + 2, y * 4 + 2]
overview.save(os.path.join(GUI, "shinobi_world_map.png"), optimize=True)

pages = os.path.join(GUI, "shinobi_base_map")
os.makedirs(pages, exist_ok=True)
count = 0
for py in range(h // PAGE):
    for px in range(w // PAGE):
        page_x, page_z = (MIN_X + px * PAGE) // PAGE, (MIN_Z + py * PAGE) // PAGE
        im.crop((px * PAGE, py * PAGE, (px + 1) * PAGE, (py + 1) * PAGE)).save(
            os.path.join(pages, "%d_%d.png" % (page_x, page_z)), optimize=True)
        count += 1
print("overview", overview.size, "pages", count)
