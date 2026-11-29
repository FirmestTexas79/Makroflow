"""
Použití:  python tools/mapgen/gen_excavation.py
Výstup:   app/src/main/res/drawable-nodpi/excavation_bg.png (128 × 232)

Pozadí aktivní vykopávky Archeologie (docs/adr/0123): pohled shora do sondy v Písečné hrobce. Kolem písek s čeřinami,
sonda 7 × 9 políček po 14 px (ExcavationView.PIT_*), stěny jámy s vrstvami (horní stěna je vidět ve 3/4 pohledu),
kolíky v rozích a uprostřed hran, kolem nářadí: vědro s pískem, síto, náhradní lopatka, zápisník s náčrtem, lucerna,
miska na drobné nálezy a čutora. Hlína ve vrstvách, provázek mřížky a nález kreslí hra (ExcavationView).
"""
import math, os, sys
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
for d in ("ashplain", "orchard", "tomb"):
    sys.path.insert(0, os.path.join(HERE, d))
import pix  # noqa: E402
from pix import Spr, c, outline, blobs  # noqa: E402
import tomb_parts as TP  # noqa: E402

ROOT = os.path.join(HERE, "..", "..")
W, H = 128, 232
PIT_X, PIT_Y, CELL, COLS, ROWS = 15, 58, 14, 7, 9
PX1, PY1 = PIT_X + COLS * CELL, PIT_Y + ROWS * CELL
OUT = c(0x24140E)
SAND = [c(0x9C5A30), c(0xB4703C), c(0xCA844A), c(0xD89658), c(0xE6AC72), c(0xF0C490)]
CLAY = [c(0x3E2216), c(0x52301E), c(0x683E26), c(0x7E4E30)]

rng = np.random.default_rng(7)
img = np.zeros((H, W, 4), np.uint8); img[:, :, 3] = 255
yy, xx = np.mgrid[0:H, 0:W]
rip = np.sin(xx * 0.34 + yy * 0.92 + 2.0 * np.sin(xx / 19.0))
noise = rng.random((H, W))
for y in range(H):
    for x in range(W):
        k = 3
        if rip[y, x] > 0.86: k = 4
        elif rip[y, x] < -0.9 or noise[y, x] < 0.04: k = 2
        if noise[y, x] > 0.98: k = 5
        img[y, x] = SAND[k]

# dno sondy (tvrdý jíl) – vidět, kde se odkope všechno
for y in range(PIT_Y, PY1):
    for x in range(PIT_X, PX1):
        n = (x * 7 + y * 11) % 17
        img[y, x] = CLAY[1] if n > 3 else CLAY[0] if n > 1 else CLAY[2]
# stěny jámy: horní stěna (ve 3/4 je vidět čelo s vrstvami), boční a spodní hrana
for y in range(PIT_Y - 7, PIT_Y):
    for x in range(PIT_X - 1, PX1 + 1):
        band = (y - (PIT_Y - 7))
        col = [SAND[4], SAND[2], c(0xA86A3E), SAND[1], c(0x8A5030), CLAY[3], CLAY[2]][band]
        if (x * 3 + band * 5) % 11 == 0: col = SAND[0]
        img[y, x] = col
for y in range(PIT_Y - 7, PY1 + 1):
    img[y, PIT_X - 1] = SAND[1]; img[y, PIT_X - 2] = SAND[4]
    img[y, PX1] = SAND[0]; img[y, PX1 + 1] = SAND[2]
for x in range(PIT_X - 2, PX1 + 2):
    img[PY1, x] = SAND[5]; img[PY1 + 1, x] = SAND[4]
# stín v jámě pod horní stěnou
for y in range(PIT_Y, PIT_Y + 5):
    for x in range(PIT_X, PX1):
        img[y, x, :3] = (img[y, x, :3] * (0.55 + 0.09 * (y - PIT_Y))).astype(np.uint8)

placed = []


def put(spr, x, y):
    placed.append((spr, x, y))


# kolíky s rudou špičkou v rozích a uprostřed hran
def peg():
    s = Spr(8, 14)
    s.rect(2, 4, 4, 13, c(0x86603C)); s.vline(2, 4, 13, c(0xB08458)); s.vline(4, 4, 13, c(0x5E4430))
    s.rect(2, 1, 6, 3, c(0xD8483E)); s.hline(2, 6, 1, c(0xF07A5A)); s.hline(2, 6, 3, c(0x8A2420))      # praporek
    return outline(s, OUT)


for (x, y) in ((PIT_X - 6, PIT_Y - 18), (PX1 - 2, PIT_Y - 18), (PIT_X - 6, PY1 - 8), (PX1 - 2, PY1 - 8),
               ((PIT_X + PX1) // 2 - 4, PIT_Y - 18), ((PIT_X + PX1) // 2 - 4, PY1 - 8)):
    put(peg(), x, y)


def bucket():
    s = Spr(18, 18)
    for y in range(4, 17):
        hw = 6 + (16 - y) * 0.18
        for x in range(int(9 - hw), int(9 + hw) + 1):
            t = (x - (9 - hw)) / (2 * hw)
            s.px(x, y, c(0x8E8478) if t < 0.3 else c(0x6E665C) if t < 0.75 else c(0x4E4842))
    s.ellipse(9, 5, 7, 2.6, c(0x3A342E)); s.ellipse(9, 5, 6, 2, SAND[3]); s.px(7, 4, SAND[5]); s.px(10, 5, SAND[4])
    for k in range(13): s.px(3 + k, 2 - int(2 * math.sin(k / 12 * math.pi)), c(0x5E5850))
    return outline(s, OUT)


def sieve():
    s = Spr(22, 22)
    s.ellipse(11, 11, 10, 10, c(0x86603C)); s.ellipse(11, 11, 8, 8, c(0xB09070))
    for y in range(3, 20):
        for x in range(3, 20):
            if (x + y) % 3 == 0 and (x - 11) ** 2 + (y - 11) ** 2 < 62: s.px(x, y, c(0x5E4A3A))
    s.ellipse(8, 9, 1.5, 1.2, TP.BONE[4]); s.ellipse(14, 13, 1.2, 1.0, c(0xB0522E))
    return outline(s, OUT)


def notebook():
    s = Spr(26, 20)
    s.rect(1, 1, 24, 18, c(0x6E3A22)); s.rect(2, 2, 12, 17, c(0xEDE0C0)); s.rect(13, 2, 23, 17, c(0xF4EAD0))
    s.vline(12, 1, 18, c(0x4A2616))
    for y in range(5, 16, 3): s.hline(3, 10, y, c(0x9A8A70))
    s.ellipse(18, 8, 3.5, 2.5, c(0x8A7A60)); s.ellipse(18, 8, 2.5, 1.6, c(0xF4EAD0))           # náčrt kosti
    s.line(15, 13, 21, 15, c(0x8A7A60))
    s.line(20, 16, 25, 11, c(0xE8C048)); s.px(25, 11, c(0x2A2A2A))                            # tužka
    return outline(s, OUT)


def lantern():
    s = Spr(12, 16)
    s.rect(2, 4, 9, 14, c(0x3A2A22)); s.rect(3, 5, 8, 13, c(0xFFE09A)); s.rect(4, 7, 7, 11, c(0xFFF4CC))
    s.hline(1, 10, 3, c(0x5E4430)); s.hline(1, 10, 15, c(0x5E4430))
    for k in range(7): s.px(3 + k, 1 + abs(k - 3) // 2, c(0x5E4430))
    return outline(s, OUT)


def tray():
    s = Spr(24, 12)
    s.rect(1, 2, 22, 10, c(0x86603C)); s.rect(2, 3, 21, 9, c(0xB08458))
    s.ellipse(6, 6, 2, 1.5, TP.BONE[4]); s.rect(11, 5, 13, 7, c(0xB0522E)); s.ellipse(18, 6, 1.6, 1.6, c(0xC8924A))
    return outline(s, OUT)


def flask():
    s = Spr(10, 16)
    s.ellipse(5, 10, 4, 5, c(0x7A8A52)); s.ellipse(4, 9, 2, 3, c(0x9AAA6A)); s.rect(4, 1, 6, 5, c(0x5E4430))
    return outline(s, OUT)


put(bucket(), 1, 192); put(sieve(), 104, 12); put(notebook(), 100, 198); put(lantern(), 6, 24)
put(tray(), 40, 206); put(flask(), 76, 202)
for (spr, x, y) in placed:
    pix.shadow(img, x + spr.w / 2 + 2, y + spr.h - 1, spr.w * 0.42, 2.4, col=(90, 40, 20), k=0.4)
    pix.paste(img, spr, x, y)
# hromady vykopané hlíny vedle jámy
for (cx, cy, r) in ((8, 120, 7), (120, 150, 8), (118, 80, 5)):
    for y in range(int(cy - r), int(cy + r)):
        for x in range(int(cx - r * 1.4), int(cx + r * 1.4)):
            if 0 <= x < W and ((x - cx) / (r * 1.4)) ** 2 + ((y - cy) / r) ** 2 <= 1 and not (PIT_X - 2 <= x <= PX1 + 1 and PIT_Y - 7 <= y <= PY1 + 1):
                d = ((x - cx + r * 0.5) / (r * 1.4)) ** 2 + ((y - cy + r * 0.4) / r) ** 2
                img[y, x] = CLAY[3] if d < 0.3 else c(0x8A5030) if d < 0.7 else CLAY[2]

Image.fromarray(img[:, :, :3]).save(os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi", "excavation_bg.png"))
print("ok", W, H)
