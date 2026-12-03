"""
Použití:  python tools/mapgen/gen_canyon.py   (vyžaduje Pillow + numpy)
Výstup:   app/src/main/res/drawable-nodpi/echo_canyon.png, app/src/main/assets/walk/echo_canyon.txt,
          tools/mapgen/echo_canyon_debug.png, tools/mapgen/canyon/parts.png

Ozvěnový kaňon (Akt II, docs/adr/0090) – odbočka vpravo z Popelavé pláně. Stejné skládání jako pláň a sad:
  1. podklad z dlaždic: dno kaňonu, plošiny podle VÝŠKOVÉ MŘÍŽKY H a skalní čela se slojemi pod nimi,
  2. objekty: visutý most přes průrvu, hnízdo, jeskyňka, obří kosti, kameny a suché keře,
  3. složení, na konci Ozvěnová stěna – skalní čelo s vyrytými dlaněmi a čárkami jmen.
Hráč přijde zleva (z pláně jde doprava) a sestupuje dolů do kotliny pod stěnou.

NODES / EDGES jsou ZDROJ PRAVDY i pro EchoCanyon.kt (MAP).
"""
import os, sys
import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import walkmask  # noqa: E402
sys.path.insert(0, os.path.join(HERE, "ashplain"))
sys.path.insert(0, os.path.join(HERE, "canyon"))
import pix, objects, canyon_parts as K  # noqa: E402
from pix import c  # noqa: E402

T = K.T
ROWS_H = [
    "1111111122", "1111111122", "0000000022", "0000000122", "2221000122", "2221000012",
    "2210000012", "2100000112", "2100001122", "2100001222", "2100000122", "2000000012",
    "2000000012", "2100000012", "2100000012", "2100222012", "2000222002", "2000222002",
    "2000000002", "2000000002", "2000000002", "2100000012", "2210000122", "2222220222",
]
H = np.array([[int(ch) for ch in row] for row in ROWS_H])
ROWS, COLS = H.shape
AW, AH = COLS * T, ROWS * T
CELL = 2

NODES = {
    "vstup_z_plane": (6, 58), "k1": (80, 58), "hnizdo": (72, 88), "k2": (88, 120),
    "jeskynka": (104, 186), "rimsa": (40, 168), "most": (80, 196), "k3": (80, 228), "koryto": (40, 250),
    # Rybaření (ADR 0120): stojí se na břehu mělčiny, splávek je ve vodě (GatherLayout.PLACES);
    # další dvě místa jsou v Ozvěně (rybník) a u Mlžného jezera (molo)
    "ryby_melcina": (46, 214),
    "k4": (40, 264), "k5": (120, 264), "strom_dracinec": (136, 314), "ozvenova_stena": (80, 328), "kosti": (44, 344),
    # štěrbina ve skále dole – vede do Písečné hrobky (Archeologie, ADR 0123)
    "ke_hrobce": (104, 378),
}
EDGES = [
    ("vstup_z_plane", "k1"), ("k1", "hnizdo"), ("k1", "k2"), ("k2", "jeskynka"), ("k2", "rimsa"), ("k2", "most"),
    ("most", "k3"), ("k3", "koryto"), ("k3", "k4"), ("k3", "k5"), ("k4", "ozvenova_stena"), ("k5", "ozvenova_stena"), ("k5", "strom_dracinec"),
    ("ozvenova_stena", "kosti"), ("ozvenova_stena", "ke_hrobce"),
    ("most", "ryby_melcina"), ("k3", "ryby_melcina"),
]
# řeka v korytě (ADR 0120): střed a pološířka koryta, brod pod mostem, tři rybářská místa (body ve vodě)
def river_c(x): return 230 + 6 * np.sin(x / 14)
def river_hw(x): return 7.5 - abs(x - 80) / 30
FORD = (73, 87)
FISH_SPOTS = {"melcina": (34, 233)}

rng = np.random.default_rng(90)
img = np.zeros((AH, AW, 4), np.uint8)
block = np.zeros((AH, AW), bool)
# ── 1) dno a plošiny ──
for r in range(ROWS):
    for q in range(COLS):
        img[r * T:(r + 1) * T, q * T:(q + 1) * T] = K.floor_tile(int(rng.choice([0, 0, 1, 2]))).a
# řeka (dřív suché koryto): proud, mělčina vlevo, peřeje uprostřed, hluboká tůň vpravo, brod z plochých kamenů pod mostem
WATER = [c(0x10324A), c(0x16466A), c(0x1E5E86), c(0x2E7AA4), c(0x58A8C8), c(0xB8E4F0)]
SHALLOW = [c(0x3A6A70), c(0x4E8A88), c(0x72A8A0), c(0xA8D0C0)]
for y in range(206, 252):
    for x in range(12, 148):
        d = y - river_c(x); hw = river_hw(x)
        tun = ((x - 116) / 15) ** 2 + ((y - 235) / 9) ** 2
        inside = abs(d) <= hw or tun <= 1
        if inside:
            edge = hw - abs(d) if tun > 1 else 3
            if x < 38 + (x * 3 + y * 7) % 9:                                # mělčina: vidět písčité dno (rozmělněný přechod)
                col = SHALLOW[1] if (x * 3 + y * 5) % 11 else SHALLOW[2]
                if edge < 1.2: col = SHALLOW[0]
            elif tun <= 1:                                                   # tůň: hluboká, tmavá do středu
                col = WATER[0] if tun < 0.35 else WATER[1] if tun < 0.7 else WATER[2]
            else:
                col = WATER[2] if edge > 1.5 else WATER[1]
            # proud: šikmé světlé čárky po směru toku
            if (x - 2 * y) % 17 == 0 and edge > 1: col = WATER[4] if x >= 44 else SHALLOW[3]
            if 50 <= x <= 68 and edge > 0.6 and ((x + y) % 4 == 0 or (x * 7 + y) % 9 == 0):   # peřeje: pěna
                col = WATER[5] if (x + y) % 3 else WATER[4]
            img[y, x] = col
            block[y, x] = True
        elif abs(d) <= hw + 1.6 and tun > 1:                                   # mokrý břeh a oblázky
            img[y, x] = K.FLOOR[0] if (x + y) % 3 else K.FLOOR[4]
for (x, y) in ((54, 222), (61, 228), (65, 223), (52, 229)):                    # kameny v peřejích
    for (dx, dy) in ((0, 0), (1, 0), (0, 1), (1, 1), (-1, 1), (2, 1)):
        img[y + dy, x + dx] = K.FACE[3] if dy == 0 else K.FACE[1]
    img[y - 1, x] = WATER[5]; img[y - 1, x + 1] = WATER[5]
# brod: ploché kameny přes řeku, průchozí
for (x, y) in ((76, 220), (82, 224), (77, 229), (83, 233), (78, 237)):
    for dy in range(-2, 3):
        for dx in range(-3, 4):
            if (dx / 3.4) ** 2 + (dy / 2.4) ** 2 <= 1:
                img[y + dy, x + dx] = K.FLOOR[4] if dy < 0 else K.FLOOR[2] if dy == 0 else K.FACE[1]
block[214:246, FORD[0]:FORD[1]] = False
K.draw_cliffs(img, H, block)
# Ozvěnová stěna: čelo plošiny uprostřed dole (řádky 18–19)
K.echo_marks(img, 66, 290, 44)
# průrva přes dno (řádky 11–12)
for y in range(188, 206):
    for x in range(AW):
        if block[y, x]:
            continue
        edge = abs(y - 197) - (2 * np.sin(x / 5) + 6)
        if edge < 0:
            img[y, x] = c(0x0E0806) if edge < -2 else K.FACE[1]
            block[y, x] = True
        elif edge < 1.5:
            img[y, x] = K.FACE[3]

# ── 2) objekty ──
placed = []


def place(spr, cx, by, foot=None, shade=True):
    placed.append((spr, cx, by, foot, shade))


place(K.rope_bridge(40, 30), 80, 212, None, False)
place(K.nest(), 54, 82, None, False)
place(K.cave_mouth(), 104, 174, None, False)
place(K.bones(), 46, 368, (40, 6), False)
for (x, y, big) in ((34, 160, True), (48, 164, False), (126, 128, False), (24, 300, True), (132, 312, False), (118, 352, True)):
    place(objects.rock(big), x, y, (10 if big else 8, 4))
for (x, y) in ((100, 56), (142, 256), (30, 330), (128, 290)):
    place(objects.bush(x + y), x, y, (10, 4))
for (x, y) in ((24, 26), (120, 24), (138, 362)):
    place(objects.dead_tree(x, mushrooms=False), x, y, None)

for (spr, cx, by, foot, shade) in sorted(placed, key=lambda p: p[2]):
    if shade:
        pix.shadow(img, cx, by - 1, spr.w * 0.38, 3)
    pix.paste(img, spr, int(cx - spr.w // 2), int(by - spr.h))
    if foot:                                            # silueta, ne jen pata (walkmask.py, ADR 0094)
        walkmask.silhouette(block, spr.a[:, :, 3], int(cx - spr.w // 2), int(by - spr.h))
block[186:210, 66:94] = False                       # most je průchozí
# štěrbina do Písečné hrobky: úzká tmavá spára dolů skalou (ADR 0123)
for y in range(366, AH):
    for x in range(96, 112):
        d = abs(x - 104) - (6 - (y - 366) * 0.22)
        if d < -1.5:
            img[y, x, :3] = (np.array([60, 34, 24]) * max(0.25, 1 - (y - 366) / 22)).astype(np.uint8)
        elif d < 0.5:
            img[y, x] = K.FACE[3] if x < 104 else K.FACE[1]
        else:
            img[y, x] = K.TOP[1]; block[y, x] = True
for x in range(96, 112):
    if img[365, x][0] != 0: img[365, x] = K.TOP[4]

# ── 3) mapa chůze ──
walk = ~block
os.makedirs(os.path.join(HERE, "..", "..", "app", "src", "main", "res", "drawable-nodpi"), exist_ok=True)
Image.fromarray(img[:, :, :3]).save(os.path.join(HERE, "..", "..", "app", "src", "main", "res", "drawable-nodpi", "echo_canyon.png"))
gw, gh = AW // CELL, AH // CELL
rows = ["".join("." if walk[gy * CELL:(gy + 1) * CELL, gx * CELL:(gx + 1) * CELL].mean() >= 0.5 else "#" for gx in range(gw)) for gy in range(gh)]
for n, (x, y) in NODES.items():
    r = list(rows[y // CELL]); r[x // CELL] = "."; rows[y // CELL] = "".join(r)
with open(os.path.join(HERE, "..", "..", "app", "src", "main", "assets", "walk", "echo_canyon.txt"), "w") as f:
    f.write(f"# mapa chůze echo_canyon: obrázek {AW}x{AH}, buňka {CELL} px (tools/mapgen/gen_canyon.py)\n")
    f.write(f"{AW} {AH} {CELL}\n")
    f.write("\n".join(rows) + "\n")
dbg = Image.fromarray(img[:, :, :3]).resize((AW * 4, AH * 4), Image.NEAREST).convert("RGBA")
ov = Image.new("RGBA", dbg.size, (0, 0, 0, 0)); d = ImageDraw.Draw(ov)
for gy, row in enumerate(rows):
    for gx, ch in enumerate(row):
        if ch == "#":
            d.rectangle([gx * CELL * 4, gy * CELL * 4, (gx + 1) * CELL * 4 - 1, (gy + 1) * CELL * 4 - 1], fill=(255, 0, 0, 40))
for (a, b) in EDGES:
    (x0, y0), (x1, y1) = NODES[a], NODES[b]
    d.line([x0 * 4, y0 * 4, x1 * 4, y1 * 4], fill=(255, 255, 0, 200), width=2)
for n, (x, y) in NODES.items():
    d.ellipse([x * 4 - 6, y * 4 - 6, x * 4 + 6, y * 4 + 6], fill=(0, 120, 255, 220))
Image.alpha_composite(dbg, ov).save(os.path.join(HERE, "echo_canyon_debug.png"))
pix.sheet([K.floor_tile(0), K.floor_tile(1), K.top_tile(0), K.rope_bridge(40, 30), K.nest(), K.cave_mouth(), K.bones()], scale=4, cols=7).save(os.path.join(HERE, "canyon", "parts.png"))
print("ok", AW, AH)
