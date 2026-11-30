"""
Použití:  python tools/mapgen/gen_alch_tower.py
Výstup:   app/src/main/res/drawable-nodpi/alch_tower.png, app/src/main/assets/walk/alch_tower.txt, tools/mapgen/alch_tower_debug.png

Přízemí Charmirřiny věže v Bludné bažině – meziprostor před minihrou Alchymie (docs/adr/0129), obdoba Staré kovárny.
176 × 352, pohled 3/4 shora, předměty v měřítku postavy. Věž je kulatá: zadní zeď je válec (pata i koruna zdi se
ke krajům stáčí dolů, kvádry se zužují a tmavnou), boky jsou tlusté kamenné zdi, vpředu řez se dveřmi do bažiny.
Vlevo nahoře kotel na kruhovém krbu pod měděným kloboukem (odtud Alchymie), vpravo pod gotickým oknem s měsícem
tři podstavce na relikvie, mezi nimi stojí Charmirra (kreslí ji aplikace – placeMakromonNpc). Uprostřed na kamenné
podlaze z kruhových prstenců křídový alchymistický kruh se spirálou a pěti svícemi. Vlevo destilace, sušák bylin a
spíž surovin (jablka ze sadu, ryby z jezera, kosti z hrobky), vpravo knihovna s pultem a točité schody nahoru.
Věž se naklání: lahvička se skutálela ke straně, obraz visí nakřivo. Světlo: tyrkysový kotel a růžový oheň, svíce,
studený měsíc z okna, nazelenalé šero ode dveří.
NODES / EDGES jsou ZDROJ PRAVDY i pro cave/AlchTower.kt (MAP).
"""
import math, os, sys
import numpy as np
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__))
for d in ("", "alchtower", "tower", "ashplain"):
    sys.path.insert(0, os.path.join(HERE, d))
import walkmask  # noqa: E402
import alchtower_parts as P  # noqa: E402
import light as L  # noqa: E402
from pix import Spr  # noqa: E402

ROOT = os.path.join(HERE, "..", "..")
AW, AH = 176, 352
CXR = 88                         # osa věže
FACE = 78                        # výška zdi (px obrazu)
SIDE = 10                        # tloušťka boční zdi
FRONT_Y = AH - 9
CIRCLE = (88, 238, 31, 25)       # křídový kruh: střed a poloosy

NODES = {
    "cv_vstup": (88, 342), "cv_kruh": (88, 238), "cv_charmirra": (90, 182), "cv_kotel": (56, 158),
    "cv_podstavce": (136, 140), "cv_destilace": (40, 236), "cv_knihy": (138, 238), "cv_spiz": (60, 300), "cv_schody": (124, 318),
}
EDGES = [("cv_vstup", "cv_kruh"), ("cv_kruh", "cv_charmirra"), ("cv_charmirra", "cv_kotel"), ("cv_charmirra", "cv_podstavce"),
         ("cv_kruh", "cv_destilace"), ("cv_kruh", "cv_knihy"), ("cv_kruh", "cv_spiz"), ("cv_kruh", "cv_schody"),
         ("cv_kotel", "cv_destilace"), ("cv_knihy", "cv_podstavce"), ("cv_vstup", "cv_spiz"), ("cv_vstup", "cv_schody")]
# Charmirra: pata spritu (aplikace ji kreslí přes mapu, tady se jen blokuje místo pod ní)
CHARMIRRA_X, CHARMIRRA_Y = 90, 166
# Podstavce na relikvie z transmutace (střed horní plochy) – aplikace na ně staví relikvie (AlchTower.PEDESTALS)
PEDESTALS = [(120, 106), (136, 106), (152, 106)]
CAULDRON = (44, 140)             # střed a pata krbu
CANDLES = []                     # plameny svící (pro záři i pro aplikaci)


def base_y(x):
    """Pata válcové zadní zdi (kde zeď potkává podlahu)."""
    t = min(1.0, abs(x + .5 - CXR) / 90)
    return 88 + 26 * (1 - math.sqrt(1 - t * t))


img = np.zeros((AH, AW, 4), np.uint8); img[:, :, 3] = 255
block = np.zeros((AH, AW), bool)
floor_px = np.zeros((AH, AW), bool)
for x in range(SIDE, AW - SIDE):
    floor_px[int(base_y(x)):FRONT_Y, x] = True

# ── podlaha: kamenné desky v soustředných prstencích kolem kruhu ─────────────
FC = (88, 236)
for y in range(AH):
    for x in range(AW):
        if not floor_px[y, x]: continue
        dx, dy = x + .5 - FC[0], (y + .5 - FC[1]) / 0.8
        r = math.hypot(dx, dy)
        ring = int(r // 15)
        rin = r - ring * 15
        n = max(6, int(2 * math.pi * (ring + .5) * 15 / 22))
        ang = (math.atan2(dy, dx) + math.pi) / (2 * math.pi) * n + ring * 0.5
        seg = int(ang) % n
        fa = ang - int(ang)
        joint = rin < 1.0 or fa < 1.2 / max(1.0, 2 * math.pi * r / n)
        tone = (P._h(ring, seg, 3) % 100) / 100
        v = 0.42 + tone * 0.16 + (0.08 if rin < 3 else 0) - (0.06 if rin > 12 else 0)
        col = P._pick(P.FLOOR, max(0, min(1, v)), x, y)
        if joint:
            col = P.FLOOR[0]
            if y > 290 or x < SIDE + 8 or x > AW - SIDE - 9:            # mech ve spárách (vlhko z bažiny)
                if P._h(x, y, 8) % 3 == 0: col = P.HERB[1 + P._h(x, y, 9) % 2]
        elif P._h(x, y, 11) % 61 == 0:
            col = P.FLOOR[5]
        img[y, x] = col
# vlhké šero u dveří
for y in range(FRONT_Y - 40, FRONT_Y):
    for x in range(60, 118):
        k = (1 - (FRONT_Y - y) / 40) * max(0.0, 1 - abs(x - 88) / 30)
        if k > 0 and floor_px[y, x] and P._h(x, y, 21) % 100 < k * 70:
            img[y, x, :3] = (img[y, x, :3] * 0.8 + np.array([40, 70, 56]) * 0.2).astype(np.uint8)

# ── křídový kruh se spirálou (tyrkysová křída, mírně svítí) ─────────────────
ccx, ccy, crx, cry = CIRCLE
chalk = np.zeros((AH, AW))
for y in range(ccy - cry - 2, ccy + cry + 3):
    for x in range(ccx - crx - 2, ccx + crx + 3):
        e = math.sqrt(P.ell(x, y, ccx, ccy, crx, cry))
        if abs(e - 1) < 0.035 or abs(e - 0.86) < 0.03: chalk[y, x] = 1
        if abs(e - 0.93) < 0.02 and (P._h(x, y, 2) % 4 == 0): chalk[y, x] = 0.6       # runy mezi kruhy
for i in range(3):                                   # trojúhelník
    a0 = -math.pi / 2 + i * 2 * math.pi / 3; a1 = a0 + 2 * math.pi / 3
    for t in np.linspace(0, 1, 70):
        a = (math.cos(a0) * (1 - t) + math.cos(a1) * t, math.sin(a0) * (1 - t) + math.sin(a1) * t)
        chalk[int(ccy + a[1] * cry * 0.86), int(ccx + a[0] * crx * 0.86)] = 0.8
for k in range(260):                                 # spirála uprostřed (Charmirřin znak)
    a = k * 0.07; r = 0.42 * a
    chalk[int(ccy + math.sin(a) * r * 0.8), int(ccx + math.cos(a) * r)] = 1
for y in range(AH):
    for x in range(AW):
        if chalk[y, x] > 0:
            img[y, x, :3] = np.clip(img[y, x, :3] * (1 - 0.65 * chalk[y, x]) + np.array([120, 236, 214]) * 0.65 * chalk[y, x], 0, 255)

# ── předměty ────────────────────────────────────────────────────────────────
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


caul = place(P.cauldron_hearth(46, 42), CAULDRON[0], CAULDRON[1], foot=(44, 16))
for (px_, py_) in PEDESTALS:
    place(P.pedestal(), px_, py_ + 18, foot=(10, 5))
place(P.still_table(42, 40), 30, 222, foot=(40, 10))
place(P.herb_rack(32, 34), 26, 266, foot=(30, 5))
place(P.basket_apples(18, 14), 18, 296, foot=(16, 6))
place(P.fish_barrel(16, 22), 38, 300, foot=(14, 6))
place(P.bone_crate(18, 16), 20, 318, foot=(16, 7))
place(P.sack(14, 14), 40, 322, foot=(12, 5))
place(P.bookshelf(22, 58), 156, 200, foot=(20, 8))
place(P.lectern(18, 30), 140, 222, foot=(12, 5))
stairs = place(P.spiral_stairs(36, 96), 150, 334, foot=(32, 94))
place(P.broom(10, 34), 112, FRONT_Y - 2, foot=(6, 3))
place(P.mushrooms(12, 8), 68, FRONT_Y - 1, collide=False)
place(P.rolled_flask(12, 7), 118, 280, collide=False)
place(P.doormat(26, 8), 88, FRONT_Y + 1, collide=False, z=0)
CANDLES.append((stairs["x"] + 19, stairs["y"] + 72))                  # svíce na schodech
block[CHARMIRRA_Y - 7:CHARMIRRA_Y, CHARMIRRA_X - 11:CHARMIRRA_X + 11] = True
# pět svící kolem kruhu (vrcholy pentagramu)
for i in range(5):
    a = -math.pi / 2 + i * 2 * math.pi / 5
    x = ccx + math.cos(a) * (crx + 5); y = ccy + math.sin(a) * (cry + 4)
    o = place(P.floor_candle(5 + (i * 2) % 4), int(round(x)), int(round(y)) + 5, foot=(4, 3))
    CANDLES.append((o["x"] + 3, o["y"]))

# ── stíny ───────────────────────────────────────────────────────────────────
sh = np.zeros((AH, AW))
for x in range(AW):                                   # stín u paty válcové zdi
    b = int(base_y(x))
    for d in range(14):
        if b + d < AH: sh[b + d, x] = max(sh[b + d, x], (1 - d / 14) * 0.9)
L.side_wall_shadow(sh, SIDE, AW - SIDE, depth=9, k=0.6, y0=80)
for o in placed:
    if o["z"] == 0: continue
    s = o["spr"]
    L.hard_shadow(sh, s.a[:, :, 3], o["x"], o["y"], 0.45, 0.25, 0.65)
    L.contact_shadow(sh, o["x"] + s.w / 2, o["y"] + s.h - 1, s.w / 2 + 1, 2.4, 1.0)
sh *= floor_px
L.darken(img, sh, 0.55, (10, 4, 14), dither=False, steps=4)

# ── válcová zadní zeď ───────────────────────────────────────────────────────
R = 90.0
wall_px = np.zeros((AH, AW), bool)
for x in range(AW):
    b = base_y(x); t = b - FACE
    th = math.asin(max(-1, min(1, (x + .5 - CXR) / R)))
    s_arc = th * R
    facing = math.cos(th)
    for y in range(max(0, int(t)), int(b)):
        v = y - t
        row = int(v // 13)
        vin = v - row * 13
        off = (P._h(row, 1, 4) % 20)
        bl = 16 + P._h(row, 2, 5) % 8
        idx = int((s_arc + off + 200) // bl)
        bin_ = (s_arc + off + 200) - idx * bl
        # šířka spáry v px obrazu: ke krajům se kvádry zužují (projekce válce)
        joint = vin < 1 or bin_ < 1.0 / max(0.25, facing)
        tone = (P._h(idx, row, 6) % 100) / 100
        hue = P._h(idx, row, 7) % 7
        val = 0.22 + 0.34 * facing + tone * 0.12 + (0.1 if vin < 2.2 else 0) - (0.1 if vin > 11 else 0)
        col = P._pick(P.STONE, max(0, min(1, val)), x, y).copy()
        if hue == 1: col[:3] = (col[:3] * np.array([0.92, 1.05, 0.95])).astype(np.uint8)
        if hue == 2: col[:3] = (col[:3] * np.array([1.06, 0.98, 0.9])).astype(np.uint8)
        if joint: col = P.c(0x120E18)
        # vlhkost a mech u paty
        if b - y < 8 and P._h(x, y, 12) % 5 < (8 - (b - y)) // 2: col = P.HERB[1 + P._h(x, y, 13) % 2]
        img[y, x] = col; wall_px[y, x] = True
    # koruna zdi: tenký světlejší pás
    ty = int(t)
    if 0 <= ty - 1 < AH:
        img[ty - 1, x] = P.STONE[5] if facing > 0.6 else P.STONE[4]
        if ty - 2 >= 0: img[ty - 2, x] = P.STONE[3]
    # nad zdí strop: tma s trámy
    for y in range(0, max(0, ty - 2)):
        img[y, x] = P.c(0x0C0810)
block[:, :] |= wall_px
for x in range(AW):
    block[:int(base_y(x)) + 3, x] = True

# věnec (dubová pozednice) po koruně zdi – z něj visí byliny
for x in range(AW):
    ty = int(base_y(x) - FACE)
    for k, col in ((-4, P.WOOD[4]), (-3, P.WOOD[3]), (-2, P.WOOD[2])):
        if 0 <= ty + k < AH: img[ty + k, x] = col
rrh = np.random.default_rng(3)
for i, (hx, L_, kind) in enumerate(((22, 13, 0), (32, 9, 2), (70, 14, 0), (80, 9, 3), (104, 12, 2), (150, 13, 0), (160, 10, 3), (114, 9, 0))):
    top = int(base_y(hx) - FACE) - 2
    for k in range(3): img[top + k, hx] = P.CLOTH[3]
    if kind == 3:                                                        # cop česneku
        for k in range(4):
            for yy in range(3):
                for xx in range(-1, 2):
                    img[top + 3 + k * 3 + yy, hx + xx + (k % 2)] = P.BONE[4] if (xx < 0 and yy == 0) else P.BONE[3] if xx < 1 else P.BONE[2]
        continue
    pal = P.FLOWER if kind == 2 else P.HERB
    img[top + 3, hx] = P.CLOTH[2]; img[top + 3, hx + 1] = P.CLOTH[1]       # vázání
    for k in range(L_):                                                  # svazek: rozevírá se dolů, listy do stran
        w = 1 + k // 3
        for dx in range(-w, w + 1):
            if abs(dx) == w and rrh.uniform() < 0.45: continue
            tone = 3 if dx < 0 else 2 if dx == 0 else 1
            if k == L_ - 1 or (abs(dx) == w and k % 2): tone = 0 if kind != 2 else 1
            img[top + 4 + k, hx + dx] = pal[min(len(pal) - 1, tone + (1 if kind == 2 and k % 3 == 0 else 0))]
        if kind == 2 and k > 3 and k % 3 == 0:
            img[top + 4 + k, hx + w] = P.FLOWER[3]


def wall_put(spr, x, y):
    for yy in range(spr.h):
        for xx in range(spr.w):
            if spr.a[yy, xx, 3] and 0 <= y + yy < AH and 0 <= x + xx < AW:
                img[y + yy, x + xx] = spr.a[yy, xx]


# gotické okno s měsícem nad podstavci
def window(W=22, H=44):
    s = Spr(W, H)
    cx = W / 2
    for y in range(H):
        for x in range(W):
            arch = y < cx and ((x + .5 - cx) ** 2 + (y + .5 - cx) ** 2 > cx ** 2)
            if arch: continue
            inner = 2 <= x < W - 2 and y >= 2 and not (y < cx and (x + .5 - cx) ** 2 + (y + .5 - cx) ** 2 > (cx - 2) ** 2) and y < H - 3
            if inner:
                k = y / H
                sky = P.c(0x0E1430) if k < 0.3 else P.c(0x162048) if k < 0.55 else P.c(0x22305E)
                if y > H * 0.62: sky = P.c(0x3A4C6E) if (x + y) % 3 else P.c(0x2E3E5E)                  # mlha nad bažinou
                if y > H * 0.7 and (x * 7 + y) % 11 < 4: sky = P.c(0x141E22)                            # vrby
                s.px(x, y, sky)
                if x == int(cx) or y == int(H * 0.45): s.px(x, y, P.c(0x2A2034))                      # příčle
            else:
                s.px(x, y, P.STONE[6] if x < cx else P.STONE[4])
    for (x, y) in ((6, 10), (7, 10), (6, 11), (7, 11), (5, 11), (6, 12)):                              # měsíc
        s.px(x, y, P.c(0xF4F0D8))
    s.px(14, 7, P.c(0xD8E0FF)); s.px(16, 13, P.c(0xB8C4F0)); s.px(4, 18, P.c(0xB8C4F0))
    s.px(16, 30, P.c(0x7EF0D8)); s.px(15, 31, P.c(0x7EF0D8))                                            # bludička venku
    for x in range(-1, W + 1):                                                                         # parapet
        s.px(x, H - 3, P.STONE[7]); s.px(x, H - 2, P.STONE[5]); s.px(x, H - 1, P.STONE[3])
    return P.selout(s, 0.55, 0.9)


win = window(22, 44)
wall_put(win, 121, 12)
hd = P.hood(44, 40)
wall_put(hd, CAULDRON[0] - 22, int(base_y(CAULDRON[0])) - 40 + 6)
# roura klobouku až ke koruně zdi
for y in range(int(base_y(CAULDRON[0]) - FACE) - 1, int(base_y(CAULDRON[0])) - 34 + 6):
    for x in range(CAULDRON[0] - 3, CAULDRON[0] + 4):
        nx = (x + .5 - CAULDRON[0]) / 3.5
        img[y, x] = P._pick(P.COPPER[1:7], max(0, min(1, 0.5 - nx * 0.42)), x, y)
    if y % 9 == 0:
        for x in range(CAULDRON[0] - 3, CAULDRON[0] + 4): img[y, x] = P.COPPER[2]


def shelf(W=36, items=()):
    s = Spr(W, 14)
    for x in range(W):
        s.px(x, 10, P.WOOD[5]); s.px(x, 11, P.WOOD[3]); s.px(x, 12, P.WOOD[1])
    for x in (3, W - 4):
        s.px(x, 13, P.BRASS[3])
    x = 2
    for (kind, w, h) in items:
        g = P.GLASS.get(kind)
        for xx in range(w):
            for yy in range(10 - h, 10):
                if g:
                    s.px(x + xx, yy, g[3] if xx == 0 else g[2] if xx < w - 1 else g[1])
                    if yy == 10 - h: s.px(x + xx, yy, P.WOOD[4] if w > 2 else P.c(0xC8DCE8))
                else:
                    pal = P.BOOKS[w % len(P.BOOKS)]
                    s.px(x + xx, yy, pal[2] if xx == 0 else pal[1])
        if g and h > 4: s.px(x, 10 - h + 2, P.c(0xFFFFFF))
        x += w + 1
    return P.selout(s, 0.55, 0.9)


# police na zdi mezi kloboukem a oknem (lahvičky sklouzly doprava – věž se naklání)
wall_put(shelf(40, [("teal", 3, 6), ("amber", 2, 4), ("book", 2, 7), ("pink", 3, 5), ("green", 2, 6), ("violet", 3, 7), ("blue", 2, 5), ("pink", 2, 4)]), 68, 28)
wall_put(shelf(40, [("book", 3, 8), ("book", 2, 7), ("amber", 3, 6), ("teal", 2, 4), ("green", 3, 5), ("violet", 2, 6), ("amber", 2, 3)]), 68, 52)


def frame(W=14, H=12):
    """Obraz Charmirřiny spirály – visí nakřivo."""
    s = Spr(W, H + 2)
    for x in range(W):
        sl = x // 5
        for y in range(H):
            yy = y + sl
            edge = x in (0, W - 1) or y in (0, H - 1)
            s.px(x, yy, P.BRASS[3] if edge and y == 0 else P.BRASS[2] if edge else P.c(0x2A2038))
    for k in range(22):
        a = k * 0.5; r = 0.22 * k
        x = W / 2 + math.cos(a) * r * 1.2; y = H / 2 + math.sin(a) * r
        s.px(x, y + int(x) // 5, P.PINK[4] if k > 6 else P.PINK[5])
    return P.selout(s, 0.55, 0.9)


wall_put(frame(), 96, 6 + int(base_y(100) - FACE))
# svícny na zdi
for (sx, sy) in ((64, 66), (112, 64), (162, 56)):
    yy = sy + int(base_y(sx) - FACE) - 8
    for k in range(3): img[yy + 6 + k, sx] = P.BRASS[3]
    img[yy + 8, sx - 1] = P.BRASS[2]; img[yy + 8, sx + 1] = P.BRASS[2]
    for k in range(4): img[yy + 2 + k, sx] = P.WAX[3]
    img[yy + 1, sx] = P.FLAME[2]; img[yy, sx] = P.FLAME[3]
    CANDLES.append((sx, yy))

# boční zdi (tlusté, kamenné, shora)
for y in range(70, AH):
    for x in range(SIDE):
        for (X, inner) in ((x, x), (AW - 1 - x, x)):
            if y < base_y(X): continue
            k = P._h(X // 4, y // 5, 15) % 100 / 100
            col = P.STONE[4] if inner == SIDE - 1 else P.STONE[3] if inner == SIDE - 2 else P._pick(P.STONE[1:5], 0.3 + 0.3 * k, X, y)
            if (y // 5 + (X // 4)) % 3 == 0 and inner < SIDE - 2 and y % 5 == 0: col = P.STONE[0]
            if X > AW // 2: col = (col * 0.78).astype(np.uint8); col[3] = 255
            img[y, X] = col
            block[y, X] = True

for o in sorted(placed, key=lambda o: o["z"]):
    s = o["spr"]
    for yy in range(s.h):
        for xx in range(s.w):
            if s.a[yy, xx, 3] and 0 <= o["y"] + yy < AH and 0 <= o["x"] + xx < AW:
                img[o["y"] + yy, o["x"] + xx] = s.a[yy, xx]

# přední zeď (řez) se dveřmi do bažiny
for y in range(FRONT_Y, AH):
    for x in range(AW):
        if 76 <= x <= 100:
            img[y, x] = P.c(0x2A3A34) if y > FRONT_Y + 1 else P.WOOD[2]          # práh a šero bažiny
        else:
            k = P._h(x // 6 + (y - FRONT_Y) // 3, y // 3, 16) % 100 / 100
            img[y, x] = P.STONE[5] if y == FRONT_Y else P._pick(P.STONE[2:5], 0.3 + 0.4 * k, x, y)
block[FRONT_Y - 1:, :] = True
block[FRONT_Y - 1:, 80:97] = False

# ── světlo ──────────────────────────────────────────────────────────────────
def pool(mask, cx, cy, rx, ry, k=1.0):
    for y in range(int(cy - ry) - 1, int(cy + ry) + 2):
        for x in range(int(cx - rx) - 1, int(cx + rx) + 2):
            if 0 <= x < AW and 0 <= y < AH:
                d = math.sqrt(P.ell(x, y, cx, cy, rx, ry)) + (0.04 if (x + y) % 2 else -0.04)
                v = 1.0 if d < 0.3 else 0.7 if d < 0.55 else 0.42 if d < 0.8 else 0.16 if d < 1 else 0
                mask[y, x] = max(mask[y, x], round(v * k, 2))


teal = np.zeros((AH, AW)); pink = np.zeros((AH, AW)); warm = np.zeros((AH, AW)); moon = np.zeros((AH, AW))
pool(teal, CAULDRON[0], CAULDRON[1] - 20, 50, 44, 1.0)
pool(teal, ccx, ccy, crx + 8, cry + 8, 0.35)
pool(pink, CAULDRON[0], CAULDRON[1] - 6, 26, 14, 1.0)
for (x, y) in CANDLES:
    pool(warm, x, y + 6, 14, 11, 0.9)
L.light_shaft(moon, (123, 54), (141, 54), 0.02, 96)
moon *= floor_px | wall_px
day = np.zeros((AH, AW))
for y in range(FRONT_Y - 46, AH):
    for x in range(64, 113):
        t = (AH - y) / 46
        day[y, x] = max(0.0, 1 - t) * (1 - abs(x - 88) / 25) * 0.9

lit = np.maximum.reduce([teal, pink * 0.8, warm, moon * 0.7, day * 0.6])
dark = np.clip(1.0 - lit, 0, 1); dark[:30] = np.maximum(dark[:30], 0.6)
L.darken(img, dark, 0.5, (8, 4, 16), dither=True, steps=10)
L.lighten(img, teal, 0.22, (90, 230, 200), steps=10)
L.lighten(img, pink, 0.22, (255, 110, 200), steps=8)
L.lighten(img, warm, 0.2, (255, 180, 100), steps=8)
L.lighten(img, moon, 0.12, (170, 190, 255), steps=6)
L.lighten(img, day, 0.12, (110, 170, 140), steps=6)
vg = np.zeros((AH, AW)); L.vignette(vg, AW / 2, AH * 0.52, AW * 0.66, AH * 0.6, k=0.45)
L.darken(img, vg, 0.7, (6, 2, 10), dither=True, steps=10)

Image.fromarray(img[:, :, :3]).save(os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi", "alch_tower.png"))
CELL = 2
walk = ~block
rows = ["".join("." if walk[gy * CELL:(gy + 1) * CELL, gx * CELL:(gx + 1) * CELL].mean() >= 0.5 else "#" for gx in range(AW // CELL)) for gy in range(AH // CELL)]
for n, (x, y) in NODES.items():
    r = list(rows[y // CELL]); r[x // CELL] = "."; rows[y // CELL] = "".join(r)
with open(os.path.join(ROOT, "app", "src", "main", "assets", "walk", "alch_tower.txt"), "w") as f:
    f.write(f"# mapa chůze alch_tower: obrázek {AW}x{AH}, buňka {CELL} px (tools/mapgen/gen_alch_tower.py)\n{AW} {AH} {CELL}\n")
    f.write("\n".join(rows) + "\n")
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
Image.alpha_composite(dbg, ov).save(os.path.join(HERE, "alch_tower_debug.png"))
print("ok cauldron", (caul["x"], caul["y"]), "candles", CANDLES, "stairs", (stairs["x"], stairs["y"]))
