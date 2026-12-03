"""
Použití:  python tools/mapgen/gen_lake.py   (vyžaduje Pillow + numpy)
Výstup:   app/src/main/res/drawable-nodpi/misty_lake.png, app/src/main/assets/walk/misty_lake.txt,
          tools/mapgen/misty_lake_debug.png, tools/mapgen/lake/parts.png

Mlžné jezero (Akt II, docs/adr/0122) – vedlejší lokace pod Ozvěnou. Z promenády u výtahu vedou kamenné schody
dolů ze skály; pod nimi je travnatý břeh se starou rybářovou chatrčí, sušákem sítí a vrbami a pod ním velké
jezero, které se směrem dolů ztrácí v mlze. Do vody vede dlouhé dřevěné molo (3. rybářské místo, ADR 0120),
vlevo je napůl potopená loďka (později naleziště Archeologie), lekníny, vpravo rákosí, uprostřed ostrůvek s mohylou.
Živá mlha (ráno a večer hustší), kroužky a skákající ryby: app/.../cave/LakeFxView.kt.

NODES / EDGES jsou ZDROJ PRAVDY i pro MistyLake.kt (MAP).
"""
import math, os, sys
import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import walkmask  # noqa: E402
for d in ("ashplain", "orchard", "tower", "city", "lake"):
    sys.path.insert(0, os.path.join(HERE, d))
import pix, tiles, objects  # noqa: E402
import water_parts as Wp  # noqa: E402
import lake_parts as LP  # noqa: E402
from pix import c  # noqa: E402
from pixart import STN, stones  # noqa: E402

ROOT = os.path.join(HERE, "..", "..")
AW, AH = 160, 320
T = 16
CELL = 2
CLIFF = 40                      # skála pod Ozvěnou (nahoře)
STAIR = (72, 89)                # schody ze skály (x od–do)

NODES = {
    "vstup_ze_schodu": (80, 40), "j1": (82, 80), "rybar": (76, 116), "j2": (104, 136),
    "lekniny": (20, 146), "vrak": (50, 148), "rakos": (138, 140),
    # Rybaření (ADR 0120): konec mola, splávek ve vodě vpravo dole (GatherLayout.PLACES)
    "ryby_molo": (104, 244),
    # Merrinova loďka u mola převáží do Bludné bažiny (docs/adr/0125)
    "lodka": (105, 206),
    # Chytání hmyzu v regionu 2 (docs/adr/0146): vážky nad vodou u rákosí
    "hmyz_vazky": (124, 148),
}
EDGES = [
    ("vstup_ze_schodu", "j1"), ("j1", "rybar"), ("j1", "j2"), ("rybar", "j2"), ("rybar", "vrak"), ("vrak", "lekniny"),
    ("j2", "rakos"), ("j2", "lodka"), ("j2", "hmyz_vazky"), ("lodka", "ryby_molo"),
]
PIER = (98, 111)                 # molo (x od–do)
PIER_END = (236, 254)            # příčná plošina na konci mola (y od–do)
PIER_T = (88, 121)


def shore(x):
    """Spodní okraj břehu (od něj dolů je voda)."""
    return 150 + 5 * math.sin(x / 17) + 3 * math.sin(x / 7 + 1)


rng = np.random.default_rng(122)
img = np.zeros((AH, AW, 4), np.uint8); img[:, :, 3] = 255
block = np.zeros((AH, AW), bool)
# vlhká, mlhou zašedlá tráva
MG = [c(0x34503E), c(0x426448), c(0x527656), c(0x668A66), c(0x92AE8C)]
for r in range(AH // T):
    for q in range(AW // T):
        img[r * T:(r + 1) * T, q * T:(q + 1) * T] = tiles.ground(int(rng.choice([0, 0, 1, 2])), MG).a

# ── voda ──
wmask = np.zeros((AH, AW), bool)
for x in range(AW):
    wmask[int(shore(x)):, x] = True
pier = np.zeros((AH, AW), bool)
pier[140:PIER_END[1], PIER[0]:PIER[1]] = True
pier[PIER_END[0]:PIER_END[1], PIER_T[0]:PIER_T[1]] = True
img[wmask] = Wp.WATER[2]
Wp.water(img, wmask, 0)                     # hladina se stínuje i pod molem (jinak kolem mola světlý obdélník)
wmask &= ~pier
# hloubka: dál od břehu tmavší (mlha to pak zesvětlí)
for y in range(AH):
    for x in range(AW):
        if wmask[y, x]:
            d = y - shore(x)
            if d > 40 and (x * 5 + y * 3) % 7 and img[y, x, 2] > 60:
                img[y, x, :3] = (img[y, x, :3] * 0.9).astype(np.uint8)
block |= wmask
# mokrý pás břehu s oblázky a pískem
SAND = [c(0x6E6650), c(0x8C8466), c(0xA89E7C), c(0xC4BA96)]
for x in range(AW):
    s0 = int(shore(x))
    for y in range(s0 - 4, s0):
        if pier[y, x]:
            continue
        k = 3 - (s0 - y)
        col = SAND[max(0, min(3, 3 - (y - s0 + 4)))] if k >= 0 else SAND[2]
        if (x * 7 + y * 3) % 9 == 0:
            col = STN[2]
        if (x * 3 + y * 11) % 13 == 0:
            col = STN[3]
        img[y, x] = col
    img[s0, x] = Wp.WATER[5] if not pier[s0, x] else img[s0, x]               # pěna u břehu

# ── skála pod Ozvěnou se schody ──
cliff = pix.Spr(AW, CLIFF + 6)
stones(cliff, 0, AW - 1, 0, CLIFF + 2, h=5, w=(6, 14), seed=40, tone=-1)
for y in range(CLIFF + 3, CLIFF + 6):                                         # pata skály – suť
    for x in range(AW):
        if (x * 5 + y * 7) % 4:
            cliff.px(x, y, STN[1] if y < CLIFF + 5 else STN[0])
pix.paste(img, cliff, 0, 0)
IVY = [c(0x1E3A26), c(0x2E5432), c(0x467A42), c(0x6A9A58)]
for x0 in (6, 22, 41, 58, 98, 117, 133, 150):                                # břečťan ze skály
    ln = 10 + (x0 * 7) % 17
    for y in range(4, 4 + ln):
        wob = int(1.5 * math.sin(y / 3 + x0))
        for dx in (-1, 0, 1):
            if (y + dx * 3 + x0) % 3 and 0 <= x0 + wob + dx < AW and not (STAIR[0] - 2 <= x0 + wob + dx <= STAIR[1] + 1):
                cliff_y = y
                img[cliff_y, x0 + wob + dx] = IVY[min(3, (3 if dx < 0 else 2) - (y - 4) * 2 // ln)]
for y in range(0, 14):                                                        # mlha shora (z propasti nad námi)
    k = (1 - y / 14) ** 1.5 * 0.75
    img[y, :, :3] = (img[y, :, :3] * (1 - k) + np.array([150, 144, 170]) * k).astype(np.uint8)
block[:CLIFF + 4, :] = True
# schody vysekané do skály
for y in range(0, CLIFF + 6):
    step = y // 4
    for x in range(STAIR[0], STAIR[1]):
        e = y % 4
        col = STN[4] if e == 0 else STN[3] if e == 1 else STN[2]
        if x in (STAIR[0], STAIR[1] - 1):
            col = STN[1]
        if (x + step) % 9 == 0 and e > 1:
            col = STN[1]
        img[y, x] = col
    img[y, STAIR[0] - 1] = STN[0]; img[y, STAIR[1]] = STN[0]
    if y < 14:
        k = (1 - y / 14) ** 1.5 * 0.75
        img[y, STAIR[0]:STAIR[1], :3] = (img[y, STAIR[0]:STAIR[1], :3] * (1 - k) + np.array([150, 144, 170]) * k).astype(np.uint8)
block[0:CLIFF + 6, STAIR[0] + 2:STAIR[1] - 2] = False

# ── pěšina od schodů k molu a k chatrči ──
PATH = [[(80, 42), (82, 64), (84, 84), (94, 112), (104, 138)], [(84, 84), (70, 104), (58, 116)], [(70, 104), (52, 140), (30, 144)]]
pm = np.zeros((AH, AW), bool)
yy, xx = np.mgrid[0:AH, 0:AW]
for pts in PATH:
    for i in range(len(pts) - 1):
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]
        for k in range(24):
            t = k / 24
            px_, py_ = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            pm |= (xx - px_) ** 2 + ((yy - py_) * 1.15) ** 2 <= 4.6 ** 2
pm &= ~wmask
pm[:CLIFF + 2] = False
for y in range(AH):
    for x in range(AW):
        if not pm[y, x]:
            continue
        edge = not (pm[max(0, y - 1), x] and pm[min(AH - 1, y + 1), x] and pm[y, max(0, x - 1)] and pm[y, min(AW - 1, x + 1)])
        col = tiles.P["edge"] if edge else tiles.P["base"] if (x * 3 + y * 5) % 7 else tiles.P["shade"]
        if not edge and (x * 11 + y * 7) % 23 == 0:
            col = tiles.P["peb"]
        img[y, x] = col

# ── molo: prkna napříč, hrany, kůly ──
for y in range(140, PIER_END[1]):
    for x in range(AW):
        if not pier[y, x]:
            continue
        cross = PIER_END[0] <= y and (x < PIER[0] or x >= PIER[1])
        plank = (x // 4) if cross else (y // 4)
        col = Wp.WOOD[3] if plank % 2 else Wp.WOOD[2]
        if (x % 4 == 0) if cross else (y % 4 == 0):
            col = Wp.WOOD[1]
        if Wp._h(x, y) % 97 == 0:
            col = Wp.WOOD[4]
        if x == PIER[0] and not cross or (cross and y == PIER_END[0]):
            col = Wp.WOOD[4]
        img[y, x] = col
for y in range(140, PIER_END[1]):
    for x in range(AW):
        if pier[y, x] and y + 1 < AH and wmask[y + 1, x]:
            img[y + 1, x] = Wp.WOOD[1]
            if y + 2 < AH and wmask[y + 2, x]:
                img[y + 2, x] = Wp.WOOD[0]
        if pier[y, x] and x + 1 < AW and wmask[y, x + 1]:
            img[y, x + 1] = Wp.WOOD[0]
for (x, y) in ((PIER[0] - 1, 170), (PIER[1], 170), (PIER[0] - 1, 206), (PIER[1], 206), (PIER_T[0] - 1, PIER_END[1] - 2),
               (PIER_T[1], PIER_END[1] - 2), (PIER[0] - 1, PIER_END[1] + 1), (PIER[1] - 2, PIER_END[1] + 1)):
    for k in range(5):
        if 0 <= y + k < AH:
            img[y + k, x] = Wp.WOOD[2]; img[y + k, x + 1] = Wp.WOOD[0]
    img[y + 5, x - 1] = Wp.WATER[5]; img[y + 5, x + 2] = Wp.WATER[5]
block[pier] = False

# ── potopená loďka (spodek pod vodou) ──
boat = LP.sunken_boat()
bx0, by0 = 30, 212
for yy_ in range(boat.h):
    for xx_ in range(boat.w):
        if boat.a[yy_, xx_, 3] == 0:
            continue
        X, Y = bx0 + xx_, by0 + yy_
        col = boat.a[yy_, xx_, :3].astype(float)
        waterline = 9 + (xx_ - 20) * 0.22                                       # šikmá hladina přes trup
        if yy_ > waterline:
            col = col * 0.42 + np.array(Wp.WATER[2][:3], float) * 0.58
        elif yy_ > waterline - 1:
            col = np.array(Wp.WATER[5][:3], float)
        img[Y, X, :3] = col.astype(np.uint8)

# ── objekty ──
placed = []


def place(spr, cx, by, foot="auto", shade=True, z=None):
    placed.append((spr, cx, by, shade, by if z is None else z))
    if foot == "auto":
        walkmask.silhouette(block, spr.a[:, :, 3], int(cx - spr.w // 2), int(by - spr.h), 2)
    elif foot:
        fw, fh = foot
        block[by - fh:by, int(cx - fw / 2):int(cx + fw / 2)] = True


place(LP.fisher_hut(), 34, 106)
place(LP.net_rack(), 16, 132, foot=(28, 4))
place(LP.cairn_marker(), 64, 54, foot=(4, 3))
place(LP.willow(1), 136, 104)
place(LP.willow(2, 40, 50), 148, 62)
place(LP.willow(3, 40, 50), 12, 58)
for i, (x, y, r) in enumerate(((16, 176, 6), (34, 170, 5), (52, 184, 7), (24, 196, 5), (66, 168, 5), (12, 222, 6),
                               (74, 206, 4), (40, 258, 6), (130, 236, 5), (60, 286, 6))):
    place(Wp.lily_pad(i, r), x, y, foot=None, shade=False, z=0)
for i, (x, y) in enumerate(((128, 166), (140, 170), (152, 164), (146, 182), (134, 182), (156, 192), (8, 164), (90, 160))):
    place(Wp.reeds(i), x, y, foot=None)
place(Wp.rowboat(), 128, 210, foot=None, shade=False, z=1)                    # rybářova loďka u mola
place(LP.islet(), 126, 302, foot=None, shade=False, z=1)
for (x, y, big) in ((112, 56, True), (40, 66, False), (150, 124, False), (60, 130, False)):
    place(objects.rock(big), x, y, (8 if big else 6, 3))
for (x, y) in ((24, 70), (120, 132), (96, 62)):
    place(objects.bush(x * 3 + y), x, y, (8, 3))

for (spr, cx, by, shade, z) in sorted(placed, key=lambda p: p[4]):
    if shade:
        pix.shadow(img, cx, by - 1, spr.w * 0.36, 3)
    pix.paste(img, spr, int(cx - spr.w // 2), int(by - spr.h))

# provaz od loďky k molu
for k in range(9):
    img[206 + k // 3, PIER[1] + 1 + k] = c(0xC4A060)

# ── mlha nad vodou (dole hustne, ztrácí se v ní druhý břeh) ──
for y in range(AH):
    for x in range(AW):
        base = max(0.0, (y - 200) / (AH - 200)) ** 1.3 * 0.82
        wav = 0.10 * (math.sin(x / 13 + y / 6) + 0.6 * math.sin(x / 7 - y / 11))
        band = 0.18 * math.exp(-((y - 168) / 6) ** 2) * (0.6 + 0.4 * math.sin(x / 9))
        k = max(0.0, min(0.88, base + band + (wav if base > 0.1 else 0)))
        if k > 0:
            img[y, x, :3] = (img[y, x, :3] * (1 - k) + np.array([196, 204, 210]) * k).astype(np.uint8)
# (jemné rozptýlení mlhy, aby nevznikly pruhy)
for y in range(200, AH):
    for x in range(AW):
        if (x + y) % 2 == 0 and y > 230:
            img[y, x, :3] = np.minimum(255, img[y, x, :3].astype(int) + 4).astype(np.uint8)

# ── výstupy ──
os.makedirs(os.path.join(HERE, "lake"), exist_ok=True)
pix.sheet(LP.parts(), scale=4).save(os.path.join(HERE, "lake", "parts.png"))
Image.fromarray(img[:, :, :3]).save(os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi", "misty_lake.png"))
walk = ~block
gw, gh = AW // CELL, AH // CELL
rows = ["".join("." if walk[gy * CELL:(gy + 1) * CELL, gx * CELL:(gx + 1) * CELL].mean() >= 0.5 else "#" for gx in range(gw)) for gy in range(gh)]
for n, (x, y) in NODES.items():
    r = list(rows[y // CELL]); r[x // CELL] = "."; rows[y // CELL] = "".join(r)
with open(os.path.join(ROOT, "app", "src", "main", "assets", "walk", "misty_lake.txt"), "w") as f:
    f.write(f"# mapa chůze misty_lake: obrázek {AW}x{AH}, buňka {CELL} px (tools/mapgen/gen_lake.py)\n")
    f.write(f"{AW} {AH} {CELL}\n")
    f.write("\n".join(rows) + "\n")
dbg = Image.fromarray(img[:, :, :3]).resize((AW * 3, AH * 3), Image.NEAREST).convert("RGBA")
ov = Image.new("RGBA", dbg.size, (0, 0, 0, 0)); d = ImageDraw.Draw(ov)
for gy, row in enumerate(rows):
    for gx, ch in enumerate(row):
        if ch == "#":
            d.rectangle([gx * 6, gy * 6, gx * 6 + 5, gy * 6 + 5], fill=(255, 0, 0, 45))
for (a, b) in EDGES:
    d.line([NODES[a][0] * 3, NODES[a][1] * 3, NODES[b][0] * 3, NODES[b][1] * 3], fill=(255, 255, 0, 200), width=2)
for n, (x, y) in NODES.items():
    d.ellipse([x * 3 - 5, y * 3 - 5, x * 3 + 5, y * 3 + 5], fill=(0, 120, 255, 230))
Image.alpha_composite(dbg, ov).save(os.path.join(HERE, "misty_lake_debug.png"))
print("ok")
