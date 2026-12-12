"""
Vchod do Krypty vzpomínek (docs/adr/0175) dokreslený do mapy Města (poketown.webp, 384 × 624).
Kamenný rám se schody dolů do tmy, po stranách dva nízké sloupky s fialovými krystaly. Střed vchodu = BiomeRegistry TOWN „krypta“.
Bezpečné spustit znovu: nejdřív vrátí původní obdélník ze zálohy poketown_orig.png.

    python3 tools/mapgen/town/crypt_entrance.py
"""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
TOWN = os.path.join(HERE, "..", "..", "..", "app", "src", "main", "res", "drawable", "poketown.webp")
ORIG = os.path.join(HERE, "poketown_orig.png")
CX, TOP = 236, 354                      # střed a horní hrana vchodu v pásu trávy pod plotem (= TOWN „krypta“)

if not os.path.exists(ORIG):
    Image.open(TOWN).convert("RGB").save(ORIG)
im = Image.open(ORIG).convert("RGB")
px = im.load()

OUT = (34, 30, 40); S1 = (88, 86, 98); S2 = (128, 126, 140); S3 = (168, 166, 178); S4 = (204, 202, 212)
DARK = (14, 10, 20); STEP = [(70, 64, 84), (52, 46, 64), (36, 32, 48)]
VIO = [(90, 60, 150), (150, 110, 220), (220, 200, 255)]
W, H = 30, 26
x0 = CX - W // 2

# stín do trávy
for y in range(TOP + 2, TOP + H + 2):
    for x in range(x0 + 2, x0 + W + 2):
        r, g, b = px[x, y]; px[x, y] = (int(r * 0.7), int(g * 0.72), int(b * 0.7))
# kamenný rám (zvýšená obruba)
for y in range(TOP, TOP + H):
    for x in range(x0, x0 + W):
        e = x in (x0, x0 + W - 1) or y in (TOP, TOP + H - 1)
        if e:
            px[x, y] = OUT
        elif y < TOP + 4 or x < x0 + 4 or x > x0 + W - 5 or y > TOP + H - 4:
            sh = S3 if (y < TOP + 3 or x < x0 + 3) else S1 if (x > x0 + W - 4 or y > TOP + H - 4) else S2
            if (x + y) % 7 == 0:
                sh = S1
            px[x, y] = sh
# díra se schody dolů do tmy
ix0, ix1, iy0, iy1 = x0 + 4, x0 + W - 5, TOP + 4, TOP + H - 4
for y in range(iy0, iy1 + 1):
    t = (y - iy0) / (iy1 - iy0)
    for x in range(ix0, ix1 + 1):
        k = int(t * 4)
        px[x, y] = DARK if k >= 3 else STEP[k] if (y - iy0) % 5 else S1
for x in range(ix0, ix1 + 1):
    px[x, iy0] = OUT
# sloupky s krystaly po stranách (pás trávy je nízký – nad vchodem je plot)
for sx in (x0 - 6, x0 + W + 1):
    for y in range(TOP + 4, TOP + 17):
        for x in range(sx, sx + 5):
            e = x in (sx, sx + 4) or y in (TOP + 4, TOP + 16)
            px[x, y] = OUT if e else (S4 if x == sx + 1 else S2 if x < sx + 3 else S1)
    for (dx, dy, cc) in ((2, 1, 1), (1, 2, 0), (2, 2, 2), (3, 2, 0), (2, 3, 1), (2, 0, 0)):
        px[sx + dx, TOP + dy] = VIO[cc]
im.save(TOWN, "WEBP", lossless=True, quality=100)
print("ok", (CX, TOP + H // 2), "frac", round(CX / im.width, 3), round((TOP + H // 2) / im.height, 3))
