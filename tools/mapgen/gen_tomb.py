"""
Použití:  python tools/mapgen/gen_tomb.py   (vyžaduje Pillow + numpy)
Výstup:   app/src/main/res/drawable-nodpi/sand_tomb.png, app/src/main/assets/walk/sand_tomb.txt,
          tools/mapgen/sand_tomb_debug.png, tools/mapgen/tomb/parts.png

Písečná hrobka (Akt II, docs/adr/0123) – vedlejší lokace za štěrbinou ve skále Ozvěnového kaňonu. Velká mapa
320 × 640 s kamerou (hráč vidí 160 art px na šířku). Oranžový písek s čeřinami a tmavými šupinatými skvrnami,
rudé skalní terasy (výšková mřížka jako kaňon), z písku trčí obří žebra Prastarého, dole jeho lebka; tábor
archeoložky Sarii, povalená stéla s modrými glyfy, schody a sloupy chrámu, kostnice, rokle mezi terasami,
zapečetěné dveře ve skále. Naleziště (kolíky, sonda) kreslí hra podle toho, co hráč odkryl (DigSiteView).

NODES / EDGES jsou ZDROJ PRAVDY i pro SandTomb.kt (MAP).
"""
import math, os, sys
import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import walkmask  # noqa: E402
for d in ("ashplain", "canyon", "orchard", "tomb"):
    sys.path.insert(0, os.path.join(HERE, d))
import pix, objects  # noqa: E402
import canyon_parts as K  # noqa: E402
import tomb_parts as TP  # noqa: E402
from pix import c  # noqa: E402

ROOT = os.path.join(HERE, "..", "..")
T = 16
CELL = 2
ROWS_H = [
    "22222222200222222222",
    "22222222200222222222",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000012",
    "20000000000000000112",
    "20000000000000000012",
    "20000000000000000002",
    "21100000000000000002",
    "21110000000000000002",
    "21100000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "21111111000011111112",
    "21111110000001111112",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000002222222",
    "20000000000002222222",
    "20000000000002222222",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "20000000000000000002",
    "22000000000000000022",
    "22222222222222222222",
    "22222222222222222222",
]
H = np.array([[int(ch) for ch in r] for r in ROWS_H])
ROWS, COLS = H.shape
AW, AH = COLS * T, ROWS * T

NODES = {
    "vstup_ze_sterbiny": (160, 40), "t1": (160, 96), "saria": (138, 138), "expozice": (104, 128),
    "t2": (176, 232), "t3": (120, 350), "t4": (170, 520), "t5": (220, 372),
    "dig_1": (150, 200), "dig_2": (262, 156), "dig_3": (64, 306), "dig_4": (236, 318),
    "dig_5": (72, 372), "dig_6": (160, 452), "dig_7": (250, 582), "dig_8": (156, 596),
    "lebka": (104, 604),
    "hmyz_skarabeove": (258, 344),             # Chytání hmyzu v regionu 2 (docs/adr/0146)
    "portal": (100, 552),                      # vír písku do Pralesa Prastarého (docs/adr/0153) – kreslí ho hra
}
EDGES = [
    ("vstup_ze_sterbiny", "t1"), ("t1", "saria"), ("t1", "expozice"), ("t1", "dig_1"), ("t1", "dig_2"),
    ("dig_1", "t2"), ("t2", "dig_3"), ("t2", "dig_4"), ("t2", "t3"), ("t3", "dig_5"), ("t3", "dig_6"),
    ("t3", "t5"), ("dig_6", "t4"), ("t4", "dig_7"), ("t4", "dig_8"), ("dig_8", "lebka"), ("dig_4", "t5"), ("t5", "hmyz_skarabeove"),
    ("dig_8", "portal"),
]
# kde se kope: střed sondy (kolíky) – sonda je kousek nad místem, kde hráč stojí
PIT_DY = 16

rng = np.random.default_rng(123)
img = np.zeros((AH, AW, 4), np.uint8); img[:, :, 3] = 255
block = np.zeros((AH, AW), bool)

# ── písek: čeřiny, jemná zrnitost ──
SAND = [c(0x9C5A30), c(0xB4703C), c(0xCA844A), c(0xD89658), c(0xE6AC72), c(0xF0C490)]
yy, xx = np.mgrid[0:AH, 0:AW]
rip = np.sin(xx * 0.32 + yy * 0.95 + 2.2 * np.sin(xx / 23.0) + 1.4 * np.sin(yy / 31.0))
noise = rng.random((AH, AW))
base = np.full((AH, AW), 3)
base[rip > 0.86] = 4
base[(rip < -0.9)] = 2
base[(noise < 0.035)] = 2
base[(noise > 0.975)] = 4
for y in range(AH):
    for x in range(AW):
        img[y, x] = SAND[base[y, x]]

# tmavé šupinaté skvrny (sesuvy rudého písku) – shluky koleček s nasvíceným okrajem
RED = [c(0x6E3424), c(0x84402C), c(0x9A4E34), c(0xAE6040)]
patches = [(70, 200, 5), (250, 230, 6), (40, 440, 6), (220, 400, 4), (120, 520, 5), (280, 600, 4), (210, 120, 3), (60, 570, 4)]
scale_mask = np.zeros((AH, AW), int) - 1
for pi, (px_, py_, n) in enumerate(patches):
    for k in range(n * 3):
        cx = px_ + rng.normal(0, 7 + n * 3); cy = py_ + rng.normal(0, 4 + n * 2)
        r = rng.uniform(5, 8)
        m = ((xx - cx) ** 2 + ((yy - cy) * 1.25) ** 2) <= r * r
        scale_mask[m] = pi * 100 + k
for y in range(1, AH - 1):
    for x in range(1, AW - 1):
        sid = scale_mask[y, x]
        if sid < 0: continue
        col = RED[2]
        if scale_mask[y - 1, x] != sid: col = RED[3]
        elif scale_mask[y + 1, x] != sid: col = RED[0]
        elif scale_mask[y, x + 1] != sid: col = RED[1]
        img[y, x] = col

# ── skalní terasy: plochý rudý vršek se světlou hranou, pod ním čelo ze svislých sloupců (jako v předloze) ──
TOPC = [c(0x7A3E26), c(0x8E4A2E), c(0xA05838), c(0xB46A44), c(0xC88052)]
FACEC = [c(0x3A1A12), c(0x52261A), c(0x6E3622), c(0x8A4A2E), c(0xA65E3A), c(0xC0764A)]
FH = 22


def draw_tomb_cliffs(img, H, block):
    R_, C_ = H.shape
    lvl = np.zeros((AH, AW), int)
    for r in range(R_):
        for q in range(C_):
            lvl[r * T:(r + 1) * T, q * T:(q + 1) * T] = H[r, q]
    top = lvl > 0
    # vršky plošin
    for y in range(AH):
        for x in range(AW):
            if not top[y, x]: continue
            n = (x * 7 + y * 13) % 29
            col = TOPC[2] if n > 4 else TOPC[1] if n > 1 else TOPC[3]
            if ((x // 5 + y // 4) % 7) == 0 and n % 3 == 0: col = TOPC[3]
            img[y, x] = col
            block[y, x] = True
    # okraje plošin (světlá hrana nahoře, tmavší boky)
    for y in range(1, AH - 1):
        for x in range(1, AW - 1):
            if not top[y, x]: continue
            if lvl[y - 1, x] < lvl[y, x]: img[y, x] = TOPC[4]; img[y + 1, x] = TOPC[3] if top[y + 1, x] else img[y + 1, x]
            if lvl[y, x - 1] < lvl[y, x]: img[y, x] = TOPC[3]
            if lvl[y, x + 1] < lvl[y, x]: img[y, x] = TOPC[0]
    # čela pod plošinami: svislé sloupce různé šířky, vlevo nasvícené, vpravo ve stínu, rozeklaný spodek
    crng = np.random.default_rng(77)
    for r in range(R_):
        for q in range(C_):
            L = H[r, q]
            below = H[r + 1, q] if r + 1 < R_ else L
            if L == 0 or below >= L: continue
            fh = (L - below) * FH
            y0 = (r + 1) * T
            x = q * T
            while x < (q + 1) * T:
                w = int(crng.integers(4, 9)); w = min(w, (q + 1) * T - x)
                cut = int(crng.integers(0, 5))
                for xx in range(x, x + w):
                    t = (xx - x) / max(1, w - 1)
                    for yy in range(fh - (cut if 0 < t < 1 else cut + 1)):
                        y = y0 + yy
                        if y >= AH: break
                        k = 4 if t < 0.25 else 3 if t < 0.55 else 2 if t < 0.85 else 1
                        if yy < 2: k = 5 if yy == 0 else 4
                        if (xx * 5 + yy * 3) % 31 == 0: k = max(1, k - 2)            # pukliny
                        if xx == x and yy > 1: k = 1
                        img[y, xx] = FACEC[k]
                        block[y, xx] = True
                x += w
            # stín pod čelem
            for yy in range(fh, fh + 4):
                y = y0 + yy
                if y >= AH: break
                for xx in range(q * T, (q + 1) * T):
                    if not block[y, xx]:
                        img[y, xx, :3] = (img[y, xx, :3] * (0.62 + 0.09 * (yy - fh))).astype(np.uint8)


draw_tomb_cliffs(img, H, block)
# štěrbina nahoře: tmavá spára ve skále, kudy hráč přišel
for y in range(0, 34):
    for x in range(144, 176):
        d = abs(x - 160) - (6 + y * 0.25)
        if d < 0:
            img[y, x, :3] = (np.array([46, 26, 20]) * (1 - y / 60)).astype(np.uint8) if d < -3 else K.FACE[1][:3]
        elif d < 2:
            img[y, x] = K.FACE[3]
for y in range(26, 44):                                                   # světlo za štěrbinou na písku
    for x in range(146, 175):
        k = max(0.0, 1 - abs(x - 160) / 14) * max(0.0, 1 - (y - 26) / 18) * 0.35
        img[y, x, :3] = np.minimum(255, img[y, x, :3] + np.array([60, 50, 30]) * k).astype(np.uint8)
block[:34, 148:172] = False

# ── objekty ──
placed = []


def place(spr, cx, by, foot="auto", shade=True, z=None):
    placed.append((spr, cx, by, shade, by if z is None else z))
    if foot == "auto":
        walkmask.silhouette(block, spr.a[:, :, 3], int(cx - spr.w // 2), int(by - spr.h), 2)
    elif foot:
        fw, fh = foot
        block[by - fh:by, int(cx - fw / 2):int(cx + fw / 2)] = True


# tábor archeoložky Sarii
place(TP.tent(), 58, 110)
place(TP.finds_table(), 104, 122, foot=(38, 8))
place(TP.map_board(), 140, 104, foot=(20, 4))
place(TP.crate(0), 24, 124); place(TP.crate(1), 30, 136); place(TP.crate(2), 92, 92)
place(objects.campfire(), 84, 150, foot=(16, 6))
# obří žebra Prastarého kolem prvního naleziště a obratle stočené k jihu
for (x, by, flip, h) in ((110, 198, False, 54), (126, 176, False, 60), (198, 198, True, 54), (182, 174, True, 60), (98, 232, False, 44), (210, 232, True, 44)):
    place(TP.giant_rib(flip, h), x, by, foot=(12, 6))
# povalená stéla, schody a sloupy chrámu, kostnice
place(TP.stele_fallen(), 62, 290)
place(TP.temple_steps(), 238, 300)
place(TP.temple_pillar(), 196, 300); place(TP.temple_pillar(True, 40), 286, 300)
place(TP.temple_pillar(True, 34), 270, 214)
place(TP.bone_pile(), 70, 356)
# zapečetěné dveře ve skalní stěně vpravo (čelo pod terasou řádků 30–32)
door = TP.sealed_door()
pix.paste(img, door, 250 - door.w // 2, 570 - door.h)
# lebka Prastarého dole a srdce hrobky
place(TP.colossus_skull(), 86, 604)
# suché stromy, kaktusy, tráva, kameny
for i, (x, y) in enumerate(((40, 196), (290, 184), (36, 478), (290, 344), (226, 612), (120, 270))):
    place(TP.dead_tree_purple(i), x, y, foot=(6, 4))
for i, (x, y) in enumerate(((240, 92), (34, 250), (292, 452), (112, 500))):
    place(TP.cactus(i, 34 if i % 2 == 0 else 26), x, y, foot=(8, 4))
for i in range(26):
    x, y = int(rng.integers(24, AW - 24)), int(rng.integers(60, AH - 50))
    if block[max(0, y - 10):y + 2, max(0, x - 8):x + 8].any(): continue
    if any(abs(x - nx) < 18 and abs(y - ny) < 30 for (nx, ny) in NODES.values()): continue
    place(TP.grass_tuft(i), x, y, foot=None, shade=False, z=0)
for (x, y, big) in ((276, 110, True), (130, 256, False), (36, 520, True), (270, 560, False), (210, 352, False)):
    place(TP.red_rock(big, x), x, y, (8 if big else 6, 3))
# drobné kosti v písku
for i in range(14):
    x, y = int(rng.integers(30, AW - 30)), int(rng.integers(80, AH - 60))
    if block[y - 3:y + 3, x - 4:x + 4].any(): continue
    a = rng.uniform(0, math.pi)
    for k in range(-3, 4):
        img[int(y + math.sin(a) * k), int(x + math.cos(a) * k)] = TP.BONE[4] if k < 0 else TP.BONE[3]
    img[y + 1, x - 3] = TP.BONE[2]; img[y + 1, x + 3] = TP.BONE[2]

for (spr, cx, by, shade, z) in sorted(placed, key=lambda p: p[4]):
    if shade:
        pix.shadow(img, cx + 2, by - 1, spr.w * 0.38, 3, col=(90, 40, 20), k=0.35)
    pix.paste(img, spr, int(cx - spr.w // 2), int(by - spr.h))

# vyšlapaná pěšina od štěrbiny k táboru a k Žebrům
PATH = [[(160, 44), (160, 80), (150, 110), (138, 138)], [(150, 110), (104, 134)], [(160, 80), (162, 140), (150, 196)]]
pm = np.zeros((AH, AW), bool)
for pts in PATH:
    for i in range(len(pts) - 1):
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]
        for k in range(30):
            t = k / 30; px_, py_ = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            pm |= (xx - px_) ** 2 + ((yy - py_) * 1.2) ** 2 <= 3.6 ** 2
pm &= ~block
for y, x in zip(*np.nonzero(pm)):
    if (x * 7 + y * 3) % 5:
        img[y, x, :3] = (img[y, x, :3] * 0.9).astype(np.uint8)

# horký opar v dálce – nahoře lehce zesvětlené (slunce za skálou)
for y in range(AH):
    k = 0.06 * max(0, 1 - y / 200)
    img[y, :, :3] = np.minimum(255, img[y, :, :3] * (1 - k) + np.array([255, 230, 190]) * k).astype(np.uint8)

block[:, :2] = True; block[:, -2:] = True
for n, (x, y) in NODES.items():
    block[y - 3:y + 3, x - 3:x + 3] = False

# ── výstupy ──
os.makedirs(os.path.join(HERE, "tomb"), exist_ok=True)
pix.sheet(TP.parts(), scale=4).save(os.path.join(HERE, "tomb", "parts.png"))
Image.fromarray(img[:, :, :3]).save(os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi", "sand_tomb.png"))
walk = ~block
gw, gh = AW // CELL, AH // CELL
rows = ["".join("." if walk[gy * CELL:(gy + 1) * CELL, gx * CELL:(gx + 1) * CELL].mean() >= 0.5 else "#" for gx in range(gw)) for gy in range(gh)]
for n, (x, y) in NODES.items():
    r = list(rows[y // CELL]); r[x // CELL] = "."; rows[y // CELL] = "".join(r)
with open(os.path.join(ROOT, "app", "src", "main", "assets", "walk", "sand_tomb.txt"), "w") as f:
    f.write(f"# mapa chůze sand_tomb: obrázek {AW}x{AH}, buňka {CELL} px (tools/mapgen/gen_tomb.py)\n")
    f.write(f"{AW} {AH} {CELL}\n")
    f.write("\n".join(rows) + "\n")
dbg = Image.fromarray(img[:, :, :3]).resize((AW * 2, AH * 2), Image.NEAREST).convert("RGBA")
ov = Image.new("RGBA", dbg.size, (0, 0, 0, 0)); d = ImageDraw.Draw(ov)
for gy, row in enumerate(rows):
    for gx, ch in enumerate(row):
        if ch == "#":
            d.rectangle([gx * 4, gy * 4, gx * 4 + 3, gy * 4 + 3], fill=(255, 0, 0, 45))
for (a, b) in EDGES:
    d.line([NODES[a][0] * 2, NODES[a][1] * 2, NODES[b][0] * 2, NODES[b][1] * 2], fill=(255, 255, 0, 200), width=2)
for n, (x, y) in NODES.items():
    d.ellipse([x * 2 - 5, y * 2 - 5, x * 2 + 5, y * 2 + 5], fill=(0, 120, 255, 230))
    if n.startswith("dig_"):
        d.rectangle([x * 2 - 24, (y - PIT_DY) * 2 - 18, x * 2 + 24, (y - PIT_DY) * 2 + 18], outline=(255, 255, 255, 200))
Image.alpha_composite(dbg, ov).save(os.path.join(HERE, "sand_tomb_debug.png"))
print("ok", AW, AH)
