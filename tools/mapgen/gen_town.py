"""
Použití:  python tools/mapgen/gen_town.py   (vyžaduje Pillow + numpy)
Výstup:   app/src/main/res/drawable/town.png   (172 × 384 art px, zvětšeno 4× nearest → 688 × 1536)
          tools/mapgen/town_walk.png           (bílá = průchozí; čte ho tools/walkmask/gen_walkmask.py)
          tools/mapgen/town_debug.png          (s uzly)

Město (Akt I, start hry) – docs/adr/0189. Dřív tu byl vložený obrázek, který kopíroval město ze známé hry;
teď ho kreslí stejný generátor jako zbytek světa: domy ze stavebnice Ozvěny (city/city_parts.py),
dlážděné uličky (ashplain/tiles.py), studna na návsi, zahrádka u Gudwina, vchod do Krypty vzpomínek,
dole rybník s mólem a loďkou (tower/water_parts.py), kolem les.

ROZLOŽENÍ: uzly BiomeRegistry.TOWN_GRAPH jsou zlomky obrazovky; obrázek má poměr stran telefonu
(jako Louka a Hory), takže zlomek obrazovky = zlomek obrázku. Dveře domů leží přesně na uzlech
domov / pokedex / obchod, schody do Krypty na uzlu krypta. Gudwina a keřík se starterem kreslí aplikace.
"""
import math, os, sys
import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
for d in ("ashplain", "tower", "city", "orchard", "lake"):
    sys.path.insert(0, os.path.join(HERE, d))
import tiles  # noqa: E402
from pix import Spr, c, outline, blobs, paste, shadow  # noqa: E402
import water_parts as Wp  # noqa: E402
import city_parts as P  # noqa: E402
from pixart import K, STN, WD, stones, box_outline  # noqa: E402

Wp.WATER = [c(0x1E4E72), c(0x2A6890), c(0x3880AA), c(0x4A98C0), c(0x64B0D2), c(0xA8DCEE)]
ROOT = os.path.join(HERE, "..", "..")
OUT_PNG = os.path.join(ROOT, "app", "src", "main", "res", "drawable", "town.png")
AW, AH, S = 172, 384, 4
T = 16
rng = np.random.default_rng(5)

# ── Uzly (zlomky) – kopie BiomeRegistry.TOWN_GRAPH ───────────────────────
N = {
    "les": (0.455, 0.150), "spawn": (0.480, 0.275), "krizovatka_hlavni": (0.480, 0.340),
    "prah_pokedex": (0.690, 0.340), "pokedex": (0.690, 0.300), "rozbocka_zapad": (0.370, 0.340),
    "prah_domova": (0.200, 0.340), "domov": (0.200, 0.300), "roh_obchod": (0.370, 0.505),
    "gudwin": (0.120, 0.520), "starter_bush": (0.130, 0.600), "prah_obchodu": (0.700, 0.505),
    "cesta_krypta": (0.385, 0.592), "krypta": (0.615, 0.592), "obchod": (0.700, 0.480),
}
def A(n):
    x, y = N[n]; return (x * AW, y * AH)
V = {k: A(k) for k in N}

LUSH = [c(0x34522C), c(0x426634), c(0x52783E), c(0x648C4C), c(0x92B478)]
LEAF = [c(0x16301E), c(0x24482A), c(0x386636), c(0x528446), c(0x76A45E)]
LEAF_TOP = c(0x9CC27A)
BARK = [c(0x2E2018), c(0x4A3424), c(0x6A4C34), c(0x8A6A4A)]
OUT = c(0x10180E)
WOOD = [c(0x3A2614), c(0x5E4024), c(0x845C36), c(0xA87C4E), c(0xC89C6A)]
STONE = [c(0x3A3632), c(0x5E5850), c(0x847C72), c(0xA8A094), c(0xCAC2B4)]
DIRT = dict(base=c(0xC2A27A), shade=c(0xB0906A), edge=c(0x8A6E4E), dark=c(0x6E563C), hi=c(0xD6BA92), peb=c(0x9A8264))
FLOWERS = [c(0xE8546A), c(0xF4D060), c(0xF0F0F0), c(0xB070E0), c(0xF08A3C)]

img = np.zeros((AH, AW, 4), np.uint8)
yy, xx = np.mgrid[0:AH, 0:AW]
for r in range((AH + T - 1) // T):
    for q in range((AW + T - 1) // T):
        g = tiles.ground(int(rng.choice([0, 0, 0, 1, 2])), LUSH).a
        h, w = img[r * T:(r + 1) * T, q * T:(q + 1) * T].shape[:2]
        img[r * T:r * T + h, q * T:q * T + w] = g[:h, :w]
blocked = np.zeros((AH, AW), bool)


def cr(t, p0, p1, p2, p3):
    t2, t3 = t * t, t * t * t
    return tuple(0.5 * ((2 * p1[i]) + (-p0[i] + p2[i]) * t + (2 * p0[i] - 5 * p1[i] + 4 * p2[i] - p3[i]) * t2 +
                        (-p0[i] + 3 * p1[i] - 3 * p2[i] + p3[i]) * t3) for i in range(2))


def stroke(pts, rad, wob=0.0, seed=0):
    m = np.zeros((AH, AW), bool)
    P_ = [pts[0]] + pts + [pts[-1]]
    ph = np.random.default_rng(seed).uniform(0, 6.28)
    k = 0
    for i in range(1, len(P_) - 2):
        for s_ in range(20):
            px, py = cr(s_ / 20, P_[i - 1], P_[i], P_[i + 1], P_[i + 2])
            rr = rad * (1 + wob * math.sin(k * 0.45 + ph)); k += 1
            m |= (xx - px) ** 2 + (yy - py) ** 2 <= rr * rr
    return m


def blob_mask(cx, cy, rx, ry, seed):
    inside = tiles.grass_patch(cx, cy, rx, ry, seed)
    m = np.zeros((AH, AW), bool)
    for y in range(max(0, int(cy - ry * 1.4)), min(AH, int(cy + ry * 1.4) + 1)):
        for x in range(max(0, int(cx - rx * 1.4)), min(AW, int(cx + rx * 1.4) + 1)):
            m[y, x] = inside(x, y)
    return m


def rect(x0, y0, x1, y1):
    return (xx >= x0) & (xx < x1) & (yy >= y0) & (yy < y1)


# ── Uličky: kočičí hlavy, nahoře hliněná cesta lesem ──────────────────────
streets = (rect(76, 54, 90, 138)                 # hlavní (od lesa přes náves ke křižovatce)
           | rect(24, 124, 134, 138)             # příčná ulice před domy
           | rect(29, 112, 40, 124) | rect(113, 112, 125, 124)    # k domovním dveřím
           | rect(58, 124, 71, 244)              # západní ulice dolů k mólu
           | rect(58, 187, 132, 200)             # před obchodem
           | rect(114, 181, 126, 187))           # ke dveřím obchodu
# zaoblené rohy křižovatek (měkčí než pravé úhly)
for (cx, cy) in ((90, 124), (76, 124), (71, 138), (58, 138), (71, 187), (71, 200)):
    streets |= (xx - cx) ** 2 + (yy - cy) ** 2 <= 9
dirt = stroke([(83, -6), (80, 24), V["les"], (83, 58)], 6.5, 0.08, 1)
crypt_path = rect(70, 221, 96, 233)


def paint_dirt(m):
    p = np.pad(m, 1)
    e = m & (~p[:-2, 1:-1] | ~p[2:, 1:-1] | ~p[1:-1, :-2] | ~p[1:-1, 2:])
    for y, x in zip(*np.nonzero(m)):
        img[y, x] = DIRT["edge"] if e[y, x] else (DIRT["hi"] if (x * 7 + y * 13) % 19 == 0 else DIRT["base"])


paint_dirt(dirt & ~streets)
tiles.draw_cobbles(img, lambda x, y: bool(streets[y, x]), (0, 0, AW, AH))
# obrubníky: tmavý lem a světlý kámen na straně ke světlu
p = np.pad(streets, 1)
for y, x in zip(*np.nonzero(streets & (~p[:-2, 1:-1] | ~p[2:, 1:-1] | ~p[1:-1, :-2] | ~p[1:-1, 2:]))):
    img[y, x] = STONE[1] if not (p[y, x + 1] and p[y + 1, x + 1]) else STONE[3]
GRAVEL = [c(0x8E8470), c(0xA89C84), c(0xC0B49A)]
for y, x in zip(*np.nonzero(crypt_path & ~streets)):
    img[y, x] = GRAVEL[(x * 73 + y * 151) % 3]

# ── Rybník dole s mólem ────────────────────────────────────────────────
lake = np.zeros((AH, AW), bool)
for x in range(AW):
    top = 250 + 3 * math.sin(x * 0.11) + 2 * math.sin(x * 0.29 + 1)
    bot = 326 + 6 * math.sin(x * 0.07 + 2) + 3 * math.sin(x * 0.23)
    lake[int(top):int(bot), x] = True
lake &= ~(blob_mask(132, 300, 10, 7, 4))                          # ostrůvek s vrbou
bank = np.zeros_like(lake)
for dy, dx in ((1, 0), (2, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (1, -1)):
    bank |= np.roll(np.roll(lake, dy, 0), dx, 1)
bank &= ~lake
for y, x in zip(*np.nonzero(bank)):
    img[y, x] = STONE[3] if (x * 3 + y * 5) % 4 else STONE[2]
Wp.water(img, lake, 0)
for y, x in zip(*np.nonzero(lake)):
    if not lake[y - 1, x]:
        img[y, x] = Wp.WATER[5]
blocked |= lake | bank
# lekníny a rákos
for i, (lx, ly) in enumerate(((28, 284), (42, 296), (100, 280), (104, 312), (84, 300), (20, 306))):
    paste(img, Wp.lily_pad(i, 4 + i % 2), lx, ly)
# molo od západní ulice do vody
MX0, MX1, MY0, MY1 = 58, 71, 238, 288
for y in range(MY0, MY1):
    for x in range(MX0, MX1):
        col = WOOD[3] if (y // 3) % 2 else WOOD[2]
        if y % 3 == 0:
            col = WOOD[1]
        if x == MX0:
            col = WOOD[4]
        if x == MX1 - 1:
            col = WOOD[0]
        img[y, x] = col
for y in range(MY0 + 6, MY1, 10):                                 # kůly
    for x in (MX0 - 1, MX1):
        img[y:y + 3, x] = WOOD[0]
        img[y + 3, x] = Wp.WATER[1]
for x in range(MX0, MX1 + 1):                                     # stín móla na hladině
    if lake[MY1, x]:
        img[MY1, x] = Wp.WATER[1]
blocked[MY0:MY1, MX0:MX1] = False
blocked[MY0 + 10:, :] |= True                                      # po molu jen kousek – dál vede jen voda

# ── Sprity ─────────────────────────────────────────────────────────────
def tree(seed=0, big=False):
    rr = np.random.default_rng(seed)
    W, H = (36, 46) if big else (30, 38)
    s = Spr(W, H)
    j = lambda v: v + int(rr.integers(-1, 2))
    cx = W // 2
    for y in range(H - 13, H - 1):
        for x in range(cx - 3, cx + 3):
            s.px(x, y, BARK[0 if x == cx - 3 else 3 if x == cx - 2 else 2 if x < cx + 1 else 1])
    for (x, y) in ((cx - 4, H - 2), (cx + 3, H - 2), (cx - 5, H - 1), (cx + 4, H - 1)):
        s.px(x, y, BARK[1])
    f = W / 32
    bl = [(j(cx - 8 * f), j(H - 18 * f), 7.5 * f), (j(cx + 8 * f), j(H - 18 * f), 7.5 * f), (cx, j(H - 17 * f), 8 * f),
          (j(cx - 6 * f), j(H - 26 * f), 7 * f), (j(cx + 6 * f), j(H - 26 * f), 7 * f), (cx, j(H - 31 * f), 7.5 * f),
          (cx, H - 23 * f, 6 * f)]
    blobs(s, bl, LEAF[1:], top_tint=LEAF_TOP)
    return outline(s, OUT)


def well():
    """Studna na návsi: kamenná obruba, dřevěná stříška na dvou sloupcích, rumpál a vědro."""
    s = Spr(20, 26)
    stones(s, 2, 17, 15, 24, h=3, w=(3, 5), seed=3)
    box_outline(s, 1, 14, 18, 25)
    s.rect(4, 15, 15, 16, c(0x1A2A3A)); s.hline(4, 15, 15, c(0x0E1620))       # tmavá voda uvnitř
    for x in (3, 16):
        s.rect(x, 5, x + 1, 15, WD[2]); s.vline(x, 5, 15, WD[3])
    s.hline(3, 17, 9, WD[1]); s.px(10, 10, WD[1]); s.rect(9, 11, 11, 13, c(0x7A7A82)); s.hline(9, 11, 11, c(0xA0A0A8))
    for i, y in enumerate(range(1, 6)):                                       # stříška
        s.hline(1 + (4 - i), 18 - (4 - i), y, P.ROOF_RED[2 + (i % 2)])
    s.hline(5, 14, 0, P.ROOF_RED[4]); s.hline(0, 19, 6, P.ROOF_RED[0])
    return outline(s, K)


def mailbox():
    s = Spr(8, 14)
    s.rect(3, 6, 4, 13, WD[1]); s.vline(3, 6, 13, WD[3])
    s.rect(0, 1, 7, 6, c(0x2E5A86)); s.hline(0, 7, 1, c(0x4C82B2)); s.px(7, 3, c(0xC83A32)); s.px(7, 2, c(0xC83A32))
    s.hline(2, 5, 4, c(0x1E3A5A))
    return outline(s, K)


def shop():
    """Krámek: hrázděný dům s břidlicovou střechou, zelenobílá markýza nad výlohou s lahvičkami
    a ovocem, vývěsní štít s měšcem na konzole u dveří."""
    s = P.house(60, 24, rows=5, roof_pal=P.ROOF_SLATE, wall="timber", shut=None, windows=1, chimney=True, seed=6)
    H = s.h
    y1 = H - 5
    wx0, wx1, wy0, wy1 = 6, 27, y1 - 13, y1 - 3                              # výloha
    s.rect(wx0, wy0, wx1, wy1, WD[3]); s.rect(wx0 + 1, wy0 + 1, wx1 - 1, wy1 - 1, c(0x2A4A62))
    s.rect(wx0 + 1, wy0 + 1, wx1 - 1, wy0 + 3, c(0x4C7A9A))
    goods = [c(0xC83A32), c(0x4CA65A), c(0xE8B84A), c(0x7A5ACC), c(0xC83A32), c(0x4CA65A)]
    for i, gx in enumerate(range(wx0 + 3, wx1 - 1, 3)):                     # lahvičky na polici
        s.rect(gx, wy1 - 5, gx + 1, wy1 - 2, goods[i % len(goods)]); s.px(gx, wy1 - 6, c(0xE8E0D0))
    s.hline(wx0 + 1, wx1 - 1, wy1 - 1, WD[2])
    box_outline(s, wx0, wy0, wx1, wy1)
    AWN = [c(0x2E6A3A), c(0xF0EAD2)]
    for y in range(wy0 - 5, wy0):                                          # markýza
        for x in range(wx0 - 2, wx1 + 3):
            s.px(x, y, AWN[(x // 3) % 2] if y < wy0 - 1 else (AWN[0] if (x // 3) % 2 == 0 else c(0xC8C0A4)))
    for x in range(wx0 - 2, wx1 + 3, 3):
        s.px(x, wy0, AWN[0])
    s.hline(wx0 - 2, wx1 + 2, wy0 - 6, K)
    # vývěsní štít s měšcem
    s.hline(46, 54, y1 - 20, WD[1]); s.px(54, y1 - 21, K)
    s.rect(47, y1 - 18, 53, y1 - 12, WD[3]); box_outline(s, 47, y1 - 18, 53, y1 - 12)
    s.rect(49, y1 - 16, 51, y1 - 14, c(0xD8A84A)); s.px(50, y1 - 17, c(0x8A6428)); s.px(49, y1 - 16, c(0xF4D27A))
    return P.shade_building(s)


objs = []


def put(spr, fx, fy, block_h=None, shade=True):
    objs.append((fy, int(round(fx - spr.w / 2)), int(round(fy - spr.h + 1)), spr, block_h, shade))


def put_top(spr, x0, y0, block_h=None):
    objs.append((y0 + spr.h - 1, x0, y0, spr, block_h, True))


# domy – práh dveří přesně na uzlu (dveře jsou uprostřed spritu, u krámku posunuté)
home = P.shade_building(P.house(40, 24, rows=6, roof_pal=P.ROOF_RED, wall="timber", shut="green", seed=2))
put_top(home, int(round(V["domov"][0])) - 20, int(round(V["domov"][1])) - (home.h - 4))
archiv = P.shade_building(P.house(44, 30, rows=7, roof_pal=P.ROOF_TEAL, wall="stone", shut="blue", seed=5, storeys=2))
put_top(archiv, int(round(V["pokedex"][0])) - 22, int(round(V["pokedex"][1])) - (archiv.h - 4))
krám = shop()
put_top(krám, int(round(V["obchod"][0])) - 36, int(round(V["obchod"][1])) - (krám.h - 4))

# náves: studna, lampy, nástěnka; u domů schránka, truhlíky
put(well(), 66, 116)
put(P.city_lamp(), 73, 122, block_h=2)
put(P.city_lamp(), 93, 122, block_h=2)
put(P.city_lamp(), 74, 56, block_h=2)
put(P.city_lamp(), 55, 206, block_h=2)
put(P.city_lamp(), 130, 206, block_h=2)
put(mailbox(), 46, 120, block_h=2)
put(P.notice_board(), 46, 150, block_h=2)
put(P.barrel(), 148, 186); put(P.barrel(), 152, 190); put(P.crate("apples"), 146, 194)
put(P.bench(), 42, 182, block_h=3)
put(P.planter_tree(3), 134, 228)
put(P.hedge(26), 100, 214)

# Krypta vzpomínek – kamenný rám se schody do tmy, sloupky s fialovými krystaly
def crypt():
    W_, H_ = 28, 22
    s = Spr(W_ + 8, H_ + 4)
    O = 4
    S1, S2, S3, S4 = c(0x58566A), c(0x807E8C), c(0xA8A6B2), c(0xCCCAD4)
    DARK = c(0x0E0A14); STEP = [c(0x46405A), c(0x342E46), c(0x241F32)]
    VIO = [c(0x5A3C96), c(0x966EDC), c(0xDCC8FF)]
    for y in range(H_):
        for x in range(W_):
            X = x + O
            if x < 4 or x > W_ - 5 or y < 4 or y > H_ - 4:
                col = S3 if (y < 3 or x < 3) else S1 if (x > W_ - 4 or y > H_ - 4) else S2
                if (x + y) % 7 == 0:
                    col = S1
            else:
                k = (y - 4) // 3
                col = STEP[min(2, k)] if k < 3 else DARK
                if (y - 4) % 3 == 0 and k < 3:
                    col = S2
            s.px(X, y + 2, col)
    box_outline(s, O, 2, O + W_ - 1, H_ + 1)
    for px_ in (0, W_ + O + 1):                                     # sloupky s krystaly
        s.rect(px_, 6, px_ + 2, H_ + 2, S2); s.vline(px_, 6, H_ + 2, S3)
        box_outline(s, px_, 6, px_ + 2, H_ + 2)
        s.px(px_ + 1, 3, VIO[2]); s.rect(px_, 4, px_ + 2, 5, VIO[1]); s.px(px_ + 2, 5, VIO[0])
        s.px(px_ + 1, 2, VIO[1])
    return s


cs = crypt()
cx, cy = V["krypta"]
CRX, CRY = int(round(cx - cs.w / 2)), int(round(cy - 11))
shadow(img, cx + 2, CRY + cs.h - 2, cs.w * 0.5, 3, k=0.3)
paste(img, cs, CRX, CRY)
blocked[CRY:CRY + cs.h, CRX:CRX + cs.w] = True

# plaňkový plot nad rybníkem (mezera u móla a u Krypty)
def picket(x, y):
    img[y - 5, x] = WOOD[4]
    for k in range(-4, 1):
        img[y + k, x] = WOOD[3] if k < 0 else WOOD[1]
    img[y - 5, x + 1] = OUT; img[y - 4:y + 1, x + 1] = WOOD[1]
    blocked[y - 5:y + 1, x:x + 2] = True
FY = 244
for x in range(10, 162, 3):
    if MX0 - 2 <= x <= MX1:
        continue
    picket(x, FY)
    img[FY - 3, x:x + 3] = np.where((img[FY - 3, x:x + 3, 0:1] == WOOD[4][0]), img[FY - 3, x:x + 3], WOOD[2])

# les po okrajích
def forest_foot(x, y):
    if y <= 50 and not (70 <= x <= 96):
        return True
    if (x <= 6 or x >= 160) and y <= 250:
        return y < 150 or x >= 160
    if y >= 262 and (x <= 8 or x >= 162):
        return True
    if y >= 352:
        return True
    return False


k = 0
for gy, fy in enumerate(range(6, AH + 40, 13)):
    for fx in range(-6 + (gy % 2) * 10, AW + 16, 20):
        jx, jy = fx + int(rng.integers(-3, 4)), fy + int(rng.integers(-2, 3))
        if forest_foot(jx, jy):
            put(tree(k, big=(k % 5 == 0)), jx, jy)
            k += 1
put(tree(90, big=True), 14, 186)                        # strom v Gudwinově zahrádce
put(tree(91), 133, 304)                                 # ostrůvek
for i, (rx_, ry_) in enumerate(((34, 272), (96, 268), (146, 276), (18, 322), (110, 330))):
    paste(img, Wp.reeds(i), rx_, ry_ - 16)
# loďka u konce móla
boat = Wp.rowboat()
paste(img, boat, MX1 + 1, MY1 - 16)
# břeh pod rybníkem: kameny a keře mezi stromy
for (bx_, by_) in ((30, 340), (70, 344), (120, 342), (150, 336)):
    put(P.round_tree(bx_), bx_, by_ + 8)

for (fy, x0, y0, spr, block_h, shade) in sorted(objs, key=lambda o: o[0]):
    if shade:
        shadow(img, x0 + spr.w * 0.58, fy + 1, spr.w * 0.42, 3.2, k=0.32)
    paste(img, spr, x0, y0)
    op = spr.a[:, :, 3] > 0
    for yy_, xx_ in zip(*np.nonzero(op)):
        Y, X = y0 + yy_, x0 + xx_
        if 0 <= Y < AH and 0 <= X < AW and (block_h is None or Y >= fy - block_h):
            blocked[Y, X] = True

# kytičky v trávě
r2 = np.random.default_rng(8)
for (fx_, fy_, rx_, ry_, n) in ((26, 214, 14, 8, 22), (140, 150, 10, 20, 18), (110, 240, 30, 2, 14), (44, 140, 8, 5, 10)):
    for _ in range(n):
        x = int(fx_ + r2.uniform(-rx_, rx_)); y = int(fy_ + r2.uniform(-ry_, ry_))
        if 0 < x < AW - 1 and 0 < y < AH - 1 and not blocked[y, x] and not streets[y, x] and not crypt_path[y, x]:
            col = FLOWERS[int(r2.integers(0, len(FLOWERS)))]
            img[y, x] = col; img[y + 1, x] = LUSH[0]

# ── Výstup ──────────────────────────────────────────────────────────────
rgb = Image.fromarray(img[:, :, :3].copy(), "RGB")
rgb.resize((AW * S, AH * S), Image.NEAREST).save(OUT_PNG)
walk = Image.fromarray(np.where(blocked, 0, 255).astype(np.uint8), "L").convert("RGB")
walk.resize((AW * S, AH * S), Image.NEAREST).save(os.path.join(HERE, "town_walk.png"))
dbg = rgb.resize((AW * S, AH * S), Image.NEAREST)
d = ImageDraw.Draw(dbg, "RGBA")
for name, (x, y) in N.items():
    X, Y = x * AW * S, y * AH * S
    d.ellipse([X - 8, Y - 8, X + 8, Y + 8], fill=(255, 230, 0, 230), outline=(0, 0, 0, 255))
    d.text((X + 10, Y - 6), name, fill=(0, 0, 0, 255))
dbg.save(os.path.join(HERE, "town_debug.png"))
print("town.png", (AW * S, AH * S))
