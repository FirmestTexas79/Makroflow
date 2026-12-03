"""
Použití:  python tools/mapgen/gen_tavern.py
Výstup:   app/src/main/res/drawable-nodpi/tavern.png (+ překryvy tavern_pot_idle, tavern_stove_sheet, tavern_knife_sheet,
          tavern_cover),
          app/src/main/assets/walk/tavern.txt, tools/mapgen/tavern_debug.png

Hostinec U Plného kotle v Ozvěně – Vaření (docs/adr/0145). 176 × 352 jako kovárna a místnosti Věže (stejné měřítko
postavy), pohled 3/4 shora. Zadní zeď: dřevěný obklad dole, omítka nahoře, trám; nad čtyřmi kamny měděné digestoře
s trubkami ke stropu, mezi nimi svícny, uprostřed regál s kořením a svazky bylin. Osm stanic = osm kuchařských stolů
(tavern/kitchen_parts.py: deska, skříňka, prkénko s mrkví a nožem, miska bylinek, litinová plotna) ve dvou řadách
po čtyřech (zadní u zdi, přední volně stojící), mezi nimi ulička a uprostřed volný průchod.
Dole vlevo výčep s hostinským (Makromon – kreslí ho aplikace), sudy a pytle mouky, vpravo dlouhý podélný stůl
u zdi s lavicí (na něj aplikace ve fázi 3 staví objevená jídla na podtácích), od dveří vínový běhoun.
Hrnec s naběračkou (v klidu / 18 snímků vaření), krájející nůž (6 snímků) a plachta přes zamčenou stanici jsou
PŘEKRYVY – kreslí je aplikace podle stavu stanice.
NODES / EDGES / STATIONS jsou ZDROJ PRAVDY i pro cave/Tavern.kt.
"""
import os, sys
import numpy as np
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE); sys.path.insert(0, os.path.join(HERE, "tavern")); sys.path.insert(0, os.path.join(HERE, "smithy"))
sys.path.insert(0, os.path.join(HERE, "tower")); sys.path.insert(0, os.path.join(HERE, "ashplain"))
import walkmask  # noqa: E402
import tavern_parts as T  # noqa: E402
import kitchen_parts as K  # noqa: E402
import smithy_parts as P  # noqa: E402
import light as L  # noqa: E402

ROOT = os.path.join(HERE, "..", "..")
DRAW = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi")
AW, AH = 176, 352
WALL_H = 80
SIDE = 8
FRONT_Y = AH - 9
COLS = (22, 56, 120, 154)
BACK_Y, FRONT_ROW_Y = 112, 190
# stanice 1–8: (střed x, pata y) – 1–4 u zadní zdi, 5–8 volně stojící
STATIONS = [(x, BACK_Y) for x in COLS] + [(x, FRONT_ROW_Y) for x in COLS]
INNKEEPER = (76, 246)                       # pata hostinského (Makromon) u konce výčepu
NODES = {"ho_vstup": (88, 342), "ho_stred": (88, 212), "ho_ulicka": (88, 136),
         "ho_hostinsky": (60, 266), "ho_stul": (118, 278)}
for i, (x, y) in enumerate(STATIONS):
    NODES[f"ho_st{i + 1}"] = (x, y + 12)
EDGES = [("ho_vstup", "ho_stred"), ("ho_stred", "ho_ulicka"), ("ho_stred", "ho_hostinsky"), ("ho_stred", "ho_stul")] + \
        [("ho_ulicka", f"ho_st{i + 1}") for i in range(4)] + [("ho_stred", f"ho_st{i + 5}") for i in range(4)]

img = np.zeros((AH, AW, 4), np.uint8); img[:, :, 3] = 255
block = np.zeros((AH, AW), bool)
floor_px = np.zeros((AH, AW), bool); floor_px[WALL_H:FRONT_Y, SIDE:AW - SIDE] = True

# ── podlaha z prken ────────────────────────────────────────────────────────
for y in range(WALL_H, FRONT_Y):
    row = (y - WALL_H) // 5
    for x in range(SIDE, AW - SIDE):
        off = P._h(row, 1, 7) % 31
        seg = (x + off) // 34
        seam_v = (x + off) % 34 == 0
        seam_h = (y - WALL_H) % 5 == 4
        tone = 2 + (P._h(seg, row, 3) % 2)
        col = P.WOOD[1] if seam_h else P.WOOD[1] if seam_v else P.WOOD[tone] if P._h(x, y, 5) % 13 else P.WOOD[tone - 1]
        if (y - WALL_H) % 5 == 0 and not seam_v: col = P.WOOD[min(5, tone + 1)] if x % 3 else col     # horní hrana prkna
        if (x + off) % 34 in (2, 31) and (y - WALL_H) % 5 == 2: col = P.IRON[3]                      # hřebíky
        img[y, x] = col
T.rug(img, 72, 200, 105, FRONT_Y - 2)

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


STOVE = K.kitchen()
for (x, y) in STATIONS:
    place(STOVE, x, y, pad=1)
place(T.counter(), 36, 252, pad=1)
place(T.long_table(), 153, 334, pad=1)
place(T.bench(), 132, 330, pad=1)
for (x, y) in ((16, 300), (31, 304)):
    place(P.barrel(13, 17), x, y, foot=(12, 6))
place(P.crate(14, 14), 18, 334, foot=(14, 6))
for i, (x, y) in enumerate(((40, 324), (53, 328), (46, 338))):
    place(T.flour_sack(i), x, y, foot=(10, 5))
block[INNKEEPER[1] - 6:INNKEEPER[1], INNKEEPER[0] - 8:INNKEEPER[0] + 8] = True

# ── světlo a stíny ─────────────────────────────────────────────────────────
def ring_pool(mask, cx, cy, rx, ry, k=1.0):
    for y in range(int(cy - ry) - 1, int(cy + ry) + 2):
        for x in range(int(cx - rx) - 1, int(cx + rx) + 2):
            if 0 <= x < AW and 0 <= y < AH:
                d = (((x + .5 - cx) / rx) ** 2 + ((y + .5 - cy) / ry) ** 2) ** 0.5 + (0.04 if (x + y) % 2 else -0.04)
                v = 1.0 if d < 0.35 else 0.7 if d < 0.6 else 0.4 if d < 0.85 else 0.15 if d < 1 else 0
                mask[y, x] = max(mask[y, x], round(v * k, 2))


warm = np.zeros((AH, AW))
ring_pool(warm, 88, 170, 86, 74, 0.75)                    # lustr nad uličkou
ring_pool(warm, 70, 270, 70, 52, 0.6)                     # lampa nad výčepem
ring_pool(warm, 150, 270, 40, 70, 0.55)                   # svíce na stole
for sx in (39, 137):
    ring_pool(warm, sx, 52, 18, 26, 0.9)                  # svícny na zdi
day = np.zeros((AH, AW))
for y in range(FRONT_Y - 40, AH):                         # světlo ze dveří
    for x in range(70, 107):
        t = (AH - y) / 40
        day[y, x] = max(day[y, x], max(0.0, 1 - t) * (1 - abs(x - 88) / 20) * 0.9)
day *= floor_px | (np.arange(AH)[:, None] >= FRONT_Y)

sh = np.zeros((AH, AW))
L.wall_base_shadow(sh, WALL_H, depth=12, k=0.9)
L.side_wall_shadow(sh, SIDE, AW - SIDE, depth=8, k=0.6, y0=WALL_H)
for o in placed:
    s = o["spr"]
    L.hard_shadow(sh, s.a[:, :, 3], o["x"], o["y"], 0.45, 0.25, 0.7)
    L.contact_shadow(sh, o["x"] + s.w / 2, o["y"] + s.h - 1, s.w / 2 + 1, 2.4, 1.0)
sh *= floor_px
L.darken(img, sh, 0.55, (14, 6, 6), dither=False, steps=4)

# ── zadní zeď: trám, omítka, dřevěný obklad ────────────────────────────────
for y in range(WALL_H):
    for x in range(AW):
        if y < 10:
            col = P.WOOD[4] if y == 1 else P.WOOD[3] if y < 4 else P.WOOD[2] if y < 8 else P.WOOD[1]
            if (x + P._h(x // 7, y, 2) % 3) % 23 == 0: col = P.WOOD[1]
        elif y < 56:
            n = P._h(x // 2, y // 2, 4) % 11
            col = T.PLASTER[3] if n > 2 else T.PLASTER[2] if n > 0 else T.PLASTER[4]
            if y < 13: col = T.PLASTER[1]                                              # stín pod trámem
            if y > 52: col = T.PLASTER[2]
        else:
            col = P.WOOD[3] if (x // 6) % 2 else P.WOOD[2]                             # obklad – svislá prkna
            if x % 6 == 0: col = P.WOOD[1]
            if y in (56, 57): col = P.WOOD[4] if y == 56 else P.WOOD[1]              # lišta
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


HOOD = T.hood()
for x in COLS:
    hx, hy = x - HOOD.w // 2, BACK_Y - K.KH - HOOD.h + 2
    for y in range(10, hy + 1):                                                       # trubka až k trámu
        for xx in range(x - 3, x + 3):
            v = 0.9 - (xx - (x - 3)) / 6 * 0.7
            img[y, xx] = T.ramp_at(T.COP, v) if (y % 7) else T.COP[2]
        img[y, x - 4] = (28, 14, 10, 255); img[y, x + 3] = (28, 14, 10, 255)
    wall_put(HOOD, hx, hy)
for sx in (39, 137):
    wall_put(T.sconce(), sx - 3, 36)
wall_put(T.spice_shelf(), 71, 26)
for i, bx in enumerate((74, 84, 94)):
    wall_put(T.herb_bundle(i), bx, 11)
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

dark = np.clip(1.0 - np.maximum(warm, day * 0.8), 0, 1); dark[:WALL_H] *= 0.55
L.darken(img, dark, 0.40, (14, 6, 8), dither=True, steps=10)
L.lighten(img, warm, 0.20, (255, 170, 90), steps=10)
L.lighten(img, day, 0.16, (255, 240, 210), steps=8)
vg = np.zeros((AH, AW)); L.vignette(vg, AW / 2, AH * 0.5, AW * 0.66, AH * 0.6, k=0.4)
L.darken(img, vg, 0.7, (10, 4, 6), dither=True, steps=10)

Image.fromarray(img[:, :, :3]).save(os.path.join(DRAW, "tavern.png"))
# překryvy stanice: hrnec v klidu, pás snímků vaření a krájení (aplikace je rozřeže), plachta
for old in [f"tavern_fire_{f}.png" for f in range(4)] + [f"tavern_pot_{f}.png" for f in range(2)]:
    if os.path.exists(os.path.join(DRAW, old)): os.remove(os.path.join(DRAW, old))
Image.fromarray(K.pot_idle(), "RGBA").save(os.path.join(DRAW, "tavern_pot_idle.png"))
sheet = np.concatenate([K.stove_frame(f) for f in range(K.STOVE_FRAMES)], axis=1)
Image.fromarray(sheet, "RGBA").save(os.path.join(DRAW, "tavern_stove_sheet.png"))
sheet = np.concatenate([K.knife_frame(f) for f in range(K.KNIFE_FRAMES)], axis=1)
Image.fromarray(sheet, "RGBA").save(os.path.join(DRAW, "tavern_knife_sheet.png"))
Image.fromarray(T.cover().a, "RGBA").save(os.path.join(DRAW, "tavern_cover.png"))

CELL = 2
walk = ~block
rows = ["".join("." if walk[gy * CELL:(gy + 1) * CELL, gx * CELL:(gx + 1) * CELL].mean() >= 0.5 else "#" for gx in range(AW // CELL)) for gy in range(AH // CELL)]
for n, (x, y) in NODES.items():
    r = list(rows[y // CELL]); r[x // CELL] = "."; rows[y // CELL] = "".join(r)
with open(os.path.join(ROOT, "app", "src", "main", "assets", "walk", "tavern.txt"), "w") as f:
    f.write(f"# mapa chůze tavern: obrázek {AW}x{AH}, buňka {CELL} px (tools/mapgen/gen_tavern.py)\n{AW} {AH} {CELL}\n")
    f.write("\n".join(rows) + "\n")
# náhled se stanicemi tak, jak je aplikace skládá (1 vaří, 2 v klidu, 3–8 zakryté)
prev = Image.fromarray(img[:, :, :3]).convert("RGBA")
for i, (x, y) in enumerate(STATIONS):
    sx, sy = x - K.KW // 2, y - K.KH
    if i == 0:
        prev.alpha_composite(Image.fromarray(K.stove_frame(8), "RGBA"), (sx + K.STOVE_BOX[0], sy + K.STOVE_BOX[1]))
        prev.alpha_composite(Image.fromarray(K.knife_frame(2), "RGBA"), (sx + K.KNIFE_BOX[0], sy + K.KNIFE_BOX[1]))
    elif i == 1:
        prev.alpha_composite(Image.fromarray(K.pot_idle(), "RGBA"), (sx + K.STOVE_BOX[0], sy + K.STOVE_BOX[1]))
    else:
        prev.alpha_composite(Image.fromarray(T.cover().a, "RGBA"), (x - T.COVER_W // 2, y + 1 - T.COVER_H))
prev.resize((AW * 3, AH * 3), Image.NEAREST).save(os.path.join(HERE, "tavern_preview.png"))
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
Image.alpha_composite(dbg, ov).save(os.path.join(HERE, "tavern_debug.png"))
print("ok", NODES)
