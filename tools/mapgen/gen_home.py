"""
Použití:  python tools/mapgen/gen_home.py
Výstup:   app/src/main/res/drawable-nodpi/home_room.png, home_trophy_bronze/silver/gold.png (překryvy),
          app/src/main/assets/walk/home.txt, tools/mapgen/home_debug.png, tools/mapgen/home_preview.png

DOMOV ve Městě – pokoj s trofejemi za osobní rekordy z tréninkového deníku (docs/adr/0195). 176 × 352 jako
hostinec, kovárna a místnosti Věže (stejné měřítko postavy), pohled 3/4 shora, světlo zleva shora.
Zadní zeď: trám, šalvějová tapeta, dřevěný obklad; uprostřed nástěnná police na šest trofejí (dvě desky po třech),
vlevo okno se záclonami, vpravo obrázek hor. Vpravo u zdi postel s prošívanou dekou a noční stolek s lampičkou,
vlevo truhla (otevírá Kapsu). Uprostřed kulatý koberec – na něm stojí parťák (kreslí aplikace). Vlevo stojan
s jednoručkami, vpravo psací stůl s tréninkovým deníkem a židlí, u dveří rohožka a dvě květiny.
Trofeje jsou PŘEKRYVY: aplikace je staví na sloty police podle rekordů (SLOTS = pata trofeje).
NODES / EDGES / SLOTS / PARTNER jsou ZDROJ PRAVDY i pro cave/Home.kt.
"""
import os, sys
import numpy as np
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE); sys.path.insert(0, os.path.join(HERE, "home")); sys.path.insert(0, os.path.join(HERE, "tavern"))
sys.path.insert(0, os.path.join(HERE, "smithy")); sys.path.insert(0, os.path.join(HERE, "tower")); sys.path.insert(0, os.path.join(HERE, "ashplain"))
import walkmask  # noqa: E402
import home_parts as H  # noqa: E402
import smithy_parts as P  # noqa: E402
import light as L  # noqa: E402

ROOT = os.path.join(HERE, "..", "..")
DRAW = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi")
AW, AH = 176, 352
WALL_H = 80
SIDE = 8
FRONT_Y = AH - 9
SHELF_X, SHELF_Y, SHELF_ROWS = 49, 12, (26, 54)
# sloty trofejí (střed x, pata y) – horní řada zleva doprava, pak dolní
SLOTS = [(x, SHELF_Y + r) for r in SHELF_ROWS for x in (66, 88, 110)]
PARTNER = (104, 200)                         # pata parťáka (Makromon na liště) na koberci
NODES = {
    "dm_vstup": (88, 342), "dm_stred": (88, 270), "dm_koberec": (76, 196), "dm_police": (88, 100),
    "dm_okno": (26, 98), "dm_truhla": (34, 152), "dm_postel": (116, 160), "dm_cinky": (46, 236),
    "dm_stul": (124, 270), "dm_partak": (98, 224), "dm_lavice": (66, 296),
}
EDGES = [("dm_vstup", "dm_stred"), ("dm_stred", "dm_koberec"), ("dm_koberec", "dm_police"), ("dm_police", "dm_okno"),
         ("dm_okno", "dm_truhla"), ("dm_koberec", "dm_truhla"), ("dm_koberec", "dm_postel"), ("dm_police", "dm_postel"),
         ("dm_stred", "dm_cinky"), ("dm_koberec", "dm_cinky"), ("dm_stred", "dm_stul"), ("dm_koberec", "dm_partak"),
         ("dm_stred", "dm_partak"), ("dm_stred", "dm_lavice")]

img = np.zeros((AH, AW, 4), np.uint8); img[:, :, 3] = 255
block = np.zeros((AH, AW), bool)
floor_px = np.zeros((AH, AW), bool); floor_px[WALL_H:FRONT_Y, SIDE:AW - SIDE] = True

# ── podlaha z medových prken ───────────────────────────────────────────────
for y in range(WALL_H, FRONT_Y):
    row = (y - WALL_H) // 6
    for x in range(SIDE, AW - SIDE):
        off = P._h(row, 2, 9) % 37
        seam_v = (x + off) % 40 == 0
        seam_h = (y - WALL_H) % 6 == 5
        tone = 3 + (P._h((x + off) // 40, row, 4) % 2)
        col = P.WOOD[2] if seam_h or seam_v else P.WOOD[tone] if P._h(x, y, 6) % 11 else P.WOOD[tone - 1]
        if (y - WALL_H) % 6 == 0 and not seam_v and x % 3: col = P.WOOD[min(5, tone + 1)]
        img[y, x] = col
H.round_rug(img, 88, 196, 38, 24)
H.doormat(img, 74, 322, 103, FRONT_Y)

placed = []


def place(spr, cx, by, collide=True, pad=2, foot=None, z=None):
    o = dict(spr=spr, x=int(cx - spr.w // 2), y=int(by - spr.h), z=by if z is None else z)
    placed.append(o)
    if collide:
        if foot:
            fw, fh = foot
            block[by - fh:by, int(cx - fw / 2):int(cx + fw / 2)] = True
        else:
            walkmask.silhouette(block, spr.a[:, :, 3], o["x"], o["y"], pad)
    return o


place(H.bed(), 146, 146, pad=1)
place(H.nightstand(), 119, 106, pad=1)
place(H.chest(), 28, 138, pad=1)
place(H.dumbbell_rack(), 24, 226, pad=1)
place(H.desk(), 148, 244, pad=1)
place(H.chair(), 148, 262, pad=1)
place(H.weight_bench(), 40, 304, pad=1)
place(H.wardrobe(), 152, 312, pad=1)
place(H.plant(seed=0), 20, 334, foot=(12, 6))
place(H.plant(seed=1), 156, 334, foot=(12, 6))
block[PARTNER[1] - 6:PARTNER[1], PARTNER[0] - 8:PARTNER[0] + 8] = True

# ── světlo a stíny ─────────────────────────────────────────────────────────
def ring_pool(mask, cx, cy, rx, ry, k=1.0):
    for y in range(int(cy - ry) - 1, int(cy + ry) + 2):
        for x in range(int(cx - rx) - 1, int(cx + rx) + 2):
            if 0 <= x < AW and 0 <= y < AH:
                d = (((x + .5 - cx) / rx) ** 2 + ((y + .5 - cy) / ry) ** 2) ** 0.5 + (0.04 if (x + y) % 2 else -0.04)
                v = 1.0 if d < 0.35 else 0.7 if d < 0.6 else 0.4 if d < 0.85 else 0.15 if d < 1 else 0
                mask[y, x] = max(mask[y, x], round(v * k, 2))


warm = np.zeros((AH, AW))
ring_pool(warm, 88, 190, 84, 80, 0.7)                     # lampa ze stropu nad kobercem
ring_pool(warm, 119, 92, 30, 26, 0.85)                    # lampička na nočním stolku
ring_pool(warm, 88, 44, 46, 34, 0.6)                      # nasvícená police
ring_pool(warm, 148, 240, 30, 24, 0.5)                    # stůl
day = np.zeros((AH, AW))
for y in range(WALL_H, WALL_H + 70):                      # světlo z okna šikmo na podlahu
    for x in range(SIDE, 70):
        t = (y - WALL_H) / 70
        cx = 24 + (y - WALL_H) * 0.45
        day[y, x] = max(day[y, x], max(0.0, 1 - t) * max(0.0, 1 - abs(x - cx) / 18) * 0.9)
for y in range(FRONT_Y - 30, AH):                         # světlo ze dveří
    for x in range(72, 105):
        t = (AH - y) / 30
        day[y, x] = max(day[y, x], max(0.0, 1 - t) * (1 - abs(x - 88) / 18) * 0.8)
day *= floor_px | (np.arange(AH)[:, None] >= FRONT_Y)

sh = np.zeros((AH, AW))
L.wall_base_shadow(sh, WALL_H, depth=12, k=0.9)
L.side_wall_shadow(sh, SIDE, AW - SIDE, depth=8, k=0.6, y0=WALL_H)
for o in placed:
    s = o["spr"]
    L.hard_shadow(sh, s.a[:, :, 3], o["x"], o["y"], 0.45, 0.25, 0.7)
    L.contact_shadow(sh, o["x"] + s.w / 2, o["y"] + s.h - 1, s.w / 2 + 1, 2.4, 1.0)
L.contact_shadow(sh, PARTNER[0], PARTNER[1], 8, 2.4, 0.6)
sh *= floor_px
L.darken(img, sh, 0.55, (14, 6, 6), dither=False, steps=4)

# ── zadní zeď: trám, šalvějová tapeta, obklad ─────────────────────────────
for y in range(WALL_H):
    for x in range(AW):
        if y < 10:
            col = P.WOOD[4] if y == 1 else P.WOOD[3] if y < 4 else P.WOOD[2] if y < 8 else P.WOOD[1]
            if (x + P._h(x // 7, y, 2) % 3) % 23 == 0: col = P.WOOD[1]
        elif y < 60:
            stripe = (x // 4) % 3
            col = H.SAGE[3] if stripe == 0 else H.SAGE[2]
            if stripe == 1 and (y + x // 4) % 8 == 0: col = H.SAGE[4]                    # drobný vzor
            if y < 13: col = H.SAGE[1]                                                   # stín pod trámem
        else:
            col = P.WOOD[3] if (x // 8) % 2 else P.WOOD[2]                                # obklad
            if x % 8 == 0: col = P.WOOD[1]
            if y in (60, 61): col = P.WOOD[5] if y == 60 else P.WOOD[1]                  # lišta
            if y == WALL_H - 1: col = P.DWOOD[1]
        img[y, x] = col
for x0 in (0, AW - 8):                                                                # sloupy v rozích
    for y in range(WALL_H):
        for x in range(x0, x0 + 8):
            k = x - x0
            img[y, x] = P.WOOD[1] if k in (0, 7) else P.WOOD[4] if k == 1 else P.WOOD[3] if k < 5 else P.WOOD[2]
block[:WALL_H + 3, :] = True


def wall_put(spr, x, y):
    for yy in range(spr.h):
        for xx in range(spr.w):
            if spr.a[yy, xx, 3] and 0 <= y + yy < AH and 0 <= x + xx < AW:
                img[y + yy, x + xx] = spr.a[yy, xx]


SHELF = H.shelf_unit(rows=SHELF_ROWS)
wall_put(SHELF, SHELF_X, SHELF_Y)
wall_put(H.window(), 10, 14)
wall_put(H.picture(), 140, 22)
for y in range(WALL_H - 4, AH):                                                       # boční stěny
    for x in range(SIDE):
        for (X, inner) in ((x, x), (AW - 1 - x, x)):
            col = (P.DWOOD[1] if inner in (0, SIDE - 1) else P.WOOD[2] if inner == 1 else P.DWOOD[3] if (y // 14) % 2 else P.DWOOD[2]).copy()
            if X > AW // 2:
                col[:3] = (col[:3] * 0.72).astype(np.uint8)
            img[y, X] = col
            block[y, X] = True

for o in sorted(placed, key=lambda o: o["z"]):
    s = o["spr"]
    for yy in range(s.h):
        for xx in range(s.w):
            if s.a[yy, xx, 3] and 0 <= o["y"] + yy < AH and 0 <= o["x"] + xx < AW:
                img[o["y"] + yy, o["x"] + xx] = s.a[yy, xx]

# přední stěna (řez) se dveřmi
for y in range(FRONT_Y, AH):
    for x in range(AW):
        if 76 <= x <= 100:
            img[y, x] = P.c(0xC8B48A) if y > FRONT_Y + 1 else P.WOOD[2]
        else:
            img[y, x] = P.WOOD[3] if y == FRONT_Y else P.WOOD[1] if (x // 9) % 2 else P.DWOOD[2]
block[FRONT_Y - 1:, :] = True
block[FRONT_Y - 1:, 80:97] = False

dark = np.clip(1.0 - np.maximum(warm, day * 0.8), 0, 1); dark[:WALL_H] *= 0.5
L.darken(img, dark, 0.36, (14, 8, 10), dither=True, steps=10)
L.lighten(img, warm, 0.20, (255, 180, 100), steps=10)
L.lighten(img, day, 0.18, (235, 245, 255), steps=8)
vg = np.zeros((AH, AW)); L.vignette(vg, AW / 2, AH * 0.5, AW * 0.66, AH * 0.6, k=0.4)
L.darken(img, vg, 0.7, (10, 4, 6), dither=True, steps=10)

Image.fromarray(img[:, :, :3]).save(os.path.join(DRAW, "home_room.png"))
for metal in ("bronze", "silver", "gold"):
    for shape in H.SHAPES:
        name = f"home_trophy_{metal}.png" if shape == "cup" else f"home_trophy_{shape}_{metal}.png"
        Image.fromarray(H.trophy(metal, shape).a, "RGBA").save(os.path.join(DRAW, name))
# arch všech tvarů pro kontrolu
sheet = Image.new("RGBA", (len(H.SHAPES) * 16, 3 * 20), (60, 40, 24, 255))
for j, metal in enumerate(("bronze", "silver", "gold")):
    for i, shape in enumerate(H.SHAPES):
        sheet.alpha_composite(Image.fromarray(H.trophy(metal, shape).a, "RGBA"), (i * 16 + 2, j * 20 + 2))
sheet.resize((sheet.width * 6, sheet.height * 6), Image.NEAREST).save(os.path.join(HERE, "home_trophies_sheet.png"))

CELL = 2
walk = ~block
rows = ["".join("." if walk[gy * CELL:(gy + 1) * CELL, gx * CELL:(gx + 1) * CELL].mean() >= 0.5 else "#" for gx in range(AW // CELL)) for gy in range(AH // CELL)]
for n, (x, y) in NODES.items():
    r = list(rows[y // CELL]); r[x // CELL] = "."; rows[y // CELL] = "".join(r)
with open(os.path.join(ROOT, "app", "src", "main", "assets", "walk", "home.txt"), "w") as f:
    f.write(f"# mapa chůze home: obrázek {AW}x{AH}, buňka {CELL} px (tools/mapgen/gen_home.py)\n{AW} {AH} {CELL}\n")
    f.write("\n".join(rows) + "\n")

# náhled: police plná trofejí tak, jak ji aplikace skládá
prev = Image.fromarray(img[:, :, :3]).convert("RGBA")
for i, (x, y) in enumerate(SLOTS):
    metal = ("gold", "silver", "bronze", "bronze", "silver", "bronze")[i]
    shape = ("cup", "wings", "pillar", "orb", "dumbbell", "star")[i]
    prev.alpha_composite(Image.fromarray(H.trophy(metal, shape).a, "RGBA"), (x - H.TROPHY_W // 2, y - H.TROPHY_H + 1))
prev.resize((AW * 3, AH * 3), Image.NEAREST).save(os.path.join(HERE, "home_preview.png"))

# kontrola dosažitelnosti uzlů a ladicí obrázek
from collections import deque  # noqa: E402
st = (NODES["dm_vstup"][1] // CELL, NODES["dm_vstup"][0] // CELL)
seen = {st}; q = deque([st])
while q:
    gy, gx = q.popleft()
    for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        ny, nx = gy + dy, gx + dx
        if 0 <= ny < len(rows) and 0 <= nx < len(rows[0]) and rows[ny][nx] == "." and (ny, nx) not in seen:
            seen.add((ny, nx)); q.append((ny, nx))
bad = [n for n, (x, y) in NODES.items() if (y // CELL, x // CELL) not in seen]
dbg = Image.fromarray(img[:, :, :3]).resize((AW * 3, AH * 3), Image.NEAREST).convert("RGBA")
ov = Image.new("RGBA", dbg.size, (0, 0, 0, 0)); dr = ImageDraw.Draw(ov)
for gy, row in enumerate(rows):
    for gx, ch in enumerate(row):
        if ch == "#":
            dr.rectangle([gx * 6, gy * 6, gx * 6 + 5, gy * 6 + 5], fill=(255, 0, 0, 45))
for (a, b) in EDGES:
    dr.line([NODES[a][0] * 3, NODES[a][1] * 3, NODES[b][0] * 3, NODES[b][1] * 3], fill=(255, 255, 0, 200), width=2)
for n, (x, y) in NODES.items():
    dr.ellipse([x * 3 - 5, y * 3 - 5, x * 3 + 5, y * 3 + 5], fill=(0, 120, 255, 230))
Image.alpha_composite(dbg, ov).save(os.path.join(HERE, "home_debug.png"))
print("ok", "NEDOSAŽITELNÉ: " + ", ".join(bad) if bad else "všechny uzly dosažitelné", SLOTS)
