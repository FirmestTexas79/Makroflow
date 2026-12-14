"""
Použití:  python tools/mapgen/gen_meadow.py   (vyžaduje Pillow + numpy)
Výstup:   app/src/main/res/drawable/meadow.png   (172 × 384 art px, zvětšeno 4× nearest → 688 × 1536)
          tools/mapgen/meadow_walk.png           (bílá = kam se dá šlápnout; čte ho tools/walkmask/gen_walkmask.py)
          tools/mapgen/meadow_debug.png          (s uzly a obdélníky dílny)

Louka (Akt I, první lokace za Městem) – docs/adr/0189. Dřív tu byl vložený obrázek (z generátoru obrázků
i s jeho vodoznakem); teď se kreslí stejně jako zbytek světa: dlaždice trávy 16 × 16 (ashplain/tiles.py),
hliněné cesty, rybník (tower/water_parts.py), sprity stromů a keřů s obrysem a stínováním zleva shora,
vpravo skalní plošina v barvách hor (gen_mountains.py), na kterou vedou dřevěné schody.

ROZLOŽENÍ SE NEMĚNÍ: uzly jsou BiomeRegistry.MEADOW_GRAPH (zlomky obrazovky = zlomky obrázku),
stůl a záhony MeadowLayout.kt (px obrázku 688 × 1536), dub ke kácení kreslí aplikace (docs/adr/0035).
"""
import math, os, sys
import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "ashplain")); sys.path.insert(0, os.path.join(HERE, "tower"))
import tiles  # noqa: E402
from pix import Spr, c, outline, blobs, paste, shadow  # noqa: E402
import water_parts as Wp  # noqa: E402
# světlá voda louky (paleta Věže je na zatopené patro moc tmavá)
Wp.WATER = [c(0x163C5A), c(0x205478), c(0x2C6C96), c(0x3C86B0), c(0x58A2C8), c(0x9CD2E6)]

ROOT = os.path.join(HERE, "..", "..")
OUT_PNG = os.path.join(ROOT, "app", "src", "main", "res", "drawable", "meadow.png")
AW, AH, S = 172, 384, 4
T = 16
rng = np.random.default_rng(11)

# ── Uzly (zlomky) – kopie BiomeRegistry.MEADOW_GRAPH ─────────────────────────
N = {
    "vstup_z_town": (0.340, 0.640), "rozcesti": (0.500, 0.425), "vyrobna": (0.185, 0.552),
    "zahrada": (0.635, 0.544), "strom_dub": (0.185, 0.495), "cesta_sever": (0.500, 0.280),
    "les_sever": (0.470, 0.090), "meadow_npc": (0.630, 0.410), "krovi1": (0.380, 0.425),
    "krovi2": (0.630, 0.270), "voda": (0.255, 0.320), "hory": (0.765, 0.432),
}
def A(n):
    x, y = N[n]; return (x * AW, y * AH)

# MeadowLayout.kt (px obrázku → art px)
def q(r): return tuple(v / S for v in r)
TABLE = q((91, 776, 163, 830))
GARDEN = q((345, 745, 520, 925))
PLOTS = [q(r) for r in ((360, 769, 426, 824), (448, 769, 514, 824), (360, 846, 426, 901), (448, 846, 514, 901))]
PATH_H, PATH_V = q((345, 824, 520, 846)), q((426, 745, 448, 925))
OAK = q((97, 695, 157, 745))

# ── Paleta ────────────────────────────────────────────────────────────────
LUSH = [c(0x34522C), c(0x426634), c(0x52783E), c(0x648C4C), c(0x92B478)]
LIGHT = [c(0x426634), c(0x5A8444), c(0x6C9A52), c(0x82AE62), c(0xA8C886)]       # světlá tráva u stolu
TG = [c(0x1E3A1E), c(0x2E5428), c(0x3E6C32), c(0x56883E), c(0x7AA65A)]          # vysoká tráva
DIRT = dict(base=c(0xC2A27A), shade=c(0xB0906A), edge=c(0x8A6E4E), dark=c(0x6E563C), hi=c(0xD6BA92), peb=c(0x9A8264))
SOIL = [c(0x22160E), c(0x34221A), c(0x4A3222), c(0x66462C), c(0x82603C)]
WOOD_BED = [c(0x4A3018), c(0x7A5228), c(0xA4743E), c(0xC89654), c(0xE2B870)]   # světlejší, teplejší rám (odliší se od hlíny)
LEAF = [c(0x16301E), c(0x24482A), c(0x386636), c(0x528446), c(0x76A45E)]
LEAF_TOP = c(0x9CC27A)
BARK = [c(0x2E2018), c(0x4A3424), c(0x6A4C34), c(0x8A6A4A)]
OUT = c(0x10180E)
CL_TOP = [c(0x9A6A46), c(0xB4825A), c(0xC8986C), c(0xD8AC80), c(0xEBC7A2)]        # skalní plošina (barvy hor)
CL_FACE = [c(0x462A1E), c(0x663C28), c(0x7C4C32), c(0x925C3C), c(0xA66C48)]
WOOD = [c(0x3A2614), c(0x5E4024), c(0x845C36), c(0xA87C4E), c(0xC89C6A)]
FLOWERS = [c(0xE8546A), c(0xF4D060), c(0xF0F0F0), c(0xB070E0), c(0xF08A3C)]
STONE = [c(0x3A3632), c(0x5E5850), c(0x847C72), c(0xA8A094), c(0xCAC2B4)]

img = np.zeros((AH, AW, 4), np.uint8)
yy, xx = np.mgrid[0:AH, 0:AW]
for r in range((AH + T - 1) // T):
    for qq in range((AW + T - 1) // T):
        g = tiles.ground(int(rng.choice([0, 0, 0, 1, 2])), LUSH).a
        h, w = img[r * T:(r + 1) * T, qq * T:(qq + 1) * T].shape[:2]
        img[r * T:r * T + h, qq * T:qq * T + w] = g[:h, :w]

blocked = np.zeros((AH, AW), bool)          # → mapa chůze (voda, skála, stromy, keře, záhony…)


# ── Pomocné: křivky a měkké masky ─────────────────────────────────────────
def cr(t, p0, p1, p2, p3):
    t2, t3 = t * t, t * t * t
    return tuple(0.5 * ((2 * p1[i]) + (-p0[i] + p2[i]) * t + (2 * p0[i] - 5 * p1[i] + 4 * p2[i] - p3[i]) * t2 +
                        (-p0[i] + 3 * p1[i] - 3 * p2[i] + p3[i]) * t3) for i in range(2))


def stroke(pts, rad, wob=0.0, seed=0):
    m = np.zeros((AH, AW), bool)
    P = [pts[0]] + pts + [pts[-1]]
    r2 = np.random.default_rng(seed)
    ph = r2.uniform(0, 6.28)
    k = 0
    for i in range(1, len(P) - 2):
        for s in range(20):
            px, py = cr(s / 20, P[i - 1], P[i], P[i + 1], P[i + 2])
            rr = rad * (1 + wob * math.sin(k * 0.45 + ph)); k += 1
            m |= (xx - px) ** 2 + (yy - py) ** 2 <= rr * rr
    return m


def blob_mask(cx, cy, rx, ry, seed, wob=0.12):
    inside = tiles.grass_patch(cx, cy, rx, ry, seed)
    m = np.zeros((AH, AW), bool)
    for y in range(max(0, int(cy - ry * 1.4)), min(AH, int(cy + ry * 1.4) + 1)):
        for x in range(max(0, int(cx - rx * 1.4)), min(AW, int(cx + rx * 1.4) + 1)):
            m[y, x] = inside(x, y)
    return m


# ── Světlá tráva u pracovního stolu a kolem zahrady (dlaždice LIGHT) ─────────
light = blob_mask((TABLE[0] + TABLE[2]) / 2, (TABLE[1] + TABLE[3]) / 2 + 1, 17, 11, 3)
for y, x in zip(*np.nonzero(light)):
    v = (x * 3 + y * 5) % 23 == 0
    img[y, x] = LIGHT[1] if v else LIGHT[3] if (x * 7 + y * 2) % 29 == 0 else LIGHT[2]
edge = light & ~(np.roll(light, 1, 0) & np.roll(light, -1, 0) & np.roll(light, 1, 1) & np.roll(light, -1, 1))
img[edge] = LIGHT[1]

# ── Vysoká tráva u severní cesty ─────────────────────────────────────────
tg = tiles.grass_patch(105, 30, 9, 13, 21)
tiles.draw_tall_grass(img, tg, (90, 12, 122, 50), seed=4, TG=TG)

# ── Cesty (hlína) ───────────────────────────────────────────────────────
V = {k: A(k) for k in N}
path = np.zeros((AH, AW), bool)
path |= stroke([(84, -6), V["les_sever"], (86, 70), V["cesta_sever"], (88, 136), V["rozcesti"]], 7.0, 0.10, 1)
path |= stroke([V["rozcesti"], (104, 162), V["meadow_npc"], (124, 166), V["hory"], (152, 163), (180, 160)], 6.5, 0.08, 2)
path |= stroke([V["rozcesti"], (78, 186), (66, 212), (60, 232), V["vstup_z_town"]], 7.0, 0.10, 3)
path |= stroke([V["vstup_z_town"], (59, 262), (58, 300), (60, 340), (59, 390)], 6.5, 0.06, 4)
path |= stroke([(80, 150), (66, 140), (52, 130), V["voda"]], 6.0, 0.10, 5)                   # k rybníku
path |= stroke([(62, 222), (46, 216), V["vyrobna"]], 4.5, 0.05, 6)                           # ke stolu
path |= stroke([(92, 170), (100, 182), V["zahrada"]], 4.5, 0.05, 7)                           # k zahradě


def paint_path(m, P, seed):
    p = np.pad(m, 2)
    e1 = m & (~p[1:-3, 2:-2] | ~p[3:-1, 2:-2] | ~p[2:-2, 1:-3] | ~p[2:-2, 3:-1])
    e2 = m & ~e1 & (~p[:-4, 2:-2] | ~p[4:, 2:-2] | ~p[2:-2, :-4] | ~p[2:-2, 4:])
    r2 = np.random.default_rng(seed)
    for y, x in zip(*np.nonzero(m)):
        if e1[y, x]:
            img[y, x] = P["edge"]
        elif e2[y, x]:
            img[y, x] = P["shade"] if (x + y) % 2 == 0 else P["base"]
        else:
            img[y, x] = P["base"]
    ys, xs = np.nonzero(m & ~e1 & ~e2)
    for i in r2.choice(len(ys), size=len(ys) // 30, replace=False):
        y, x = ys[i], xs[i]
        if r2.random() < 0.6:
            img[y, x] = P["hi"]
            if x + 1 < AW and m[y, x + 1]:
                img[y, x + 1] = P["hi"]
        else:
            img[y, x] = P["peb"]
            if y + 1 < AH and m[y + 1, x]:
                img[y + 1, x] = P["dark"]
    # trsy trávy přes okraj cesty (měkký přechod)
    for y, x in zip(*np.nonzero(e1)):
        if (x * 7 + y * 13) % 11 == 0 and y > 1:
            img[y, x] = LUSH[2]; img[y - 1, x] = LUSH[3]


paint_path(path, DIRT, 9)

# ── Rybník (vlevo nahoře) ─────────────────────────────────────────────────
pond = blob_mask(37, 96, 23, 30, 31, 0.10) | blob_mask(27, 126, 13, 14, 32, 0.12)
pond[:, :13] &= False
bank = np.zeros_like(pond)
for d in (1, 2):
    sh = np.zeros_like(pond)
    for dy, dx in ((d, 0), (-d, 0), (0, d), (0, -d), (d, d), (-d, -d), (d, -d), (-d, d)):
        sh |= np.roll(np.roll(pond, dy, 0), dx, 1)
    bank |= sh
bank &= ~pond
for y, x in zip(*np.nonzero(bank)):
    upper = y < 96 and not pond[min(AH - 1, y + 2), x]
    img[y, x] = STONE[3] if (x * 3 + y * 5) % 4 else STONE[2]
    if upper:
        img[y, x] = c(0x8C8466) if (x + y) % 3 else STONE[2]
Wp.water(img, pond, 0)
for y, x in zip(*np.nonzero(pond)):
    if not pond[y - 1, x]:
        img[y, x] = Wp.WATER[5]
    elif not pond[y - 2, x]:
        img[y, x] = Wp.WATER[4]
blocked |= pond | bank

# lávka u bodu „voda“ – od břehu do vody (hráč stojí na její patě)
vx, vy = V["voda"]
DECK = (int(vx) - 4, int(vx) + 4, int(vy) - 15, int(vy) - 2)
for y in range(DECK[2], DECK[3]):
    for x in range(DECK[0], DECK[1]):
        col = WOOD[3] if (y // 3) % 2 else WOOD[2]
        if y % 3 == 0:
            col = WOOD[1]
        if x == DECK[0]:
            col = WOOD[4] if y % 3 else WOOD[2]
        if x == DECK[1] - 1:
            col = WOOD[1]
        img[y, x] = col
for (x, y) in ((DECK[0], DECK[2]), (DECK[1] - 1, DECK[2]), (DECK[0], DECK[2] + 7), (DECK[1] - 1, DECK[2] + 7)):
    img[y - 1, x] = WOOD[0]; img[y, x] = WOOD[1]
for x in range(DECK[0], DECK[1]):                       # stín lávky na hladině
    if pond[DECK[2] - 1, x]:
        img[DECK[2] - 1, x] = Wp.WATER[1]
blocked[DECK[2]:DECK[3] - 3, DECK[0]:DECK[1]] = False   # po lávce se dá dojít až nad vodu

# ── Skalní plošina vpravo (cesta do hor) ─────────────────────────────────
def cliff_edge(y):
    return 133 + 3.5 * math.sin(y * 0.09) + 2.5 * math.sin(y * 0.23 + 1.3)


CL_Y0, CL_Y1 = 84, 236
cliff = np.zeros((AH, AW), bool)
for y in range(CL_Y0, CL_Y1):
    t = min((y - CL_Y0) / 14, (CL_Y1 - y) / 10, 1.0)
    ex = cliff_edge(y) + (1 - math.sqrt(max(0.0, t))) * 26
    cliff[y, int(ex):] = True
# průrva do hor: skála se u bodu „hory“ rozestoupí, cesta stoupá po kamenných stupních k pravému okraji
HX, HY = A("hory")
for x in range(118, AW):
    n0 = HY - 9 - (x - 130) * 0.10 + 1.2 * math.sin(x * 0.5)
    n1 = HY + 10 + (x - 130) * 0.06 + 1.0 * math.sin(x * 0.7 + 1)
    for y in range(int(n0), int(n1) + 1):
        cliff[y, x] = False
FACE_H = 10                                            # jižní čela (vidět ve 3/4 pohledu)
below = np.zeros((AH, AW), int)                        # kolik skály je pod pixelem (včetně něj)
for y in range(AH - 1, -1, -1):
    below[y] = np.where(cliff[y], (below[y + 1] if y + 1 < AH else 0) + 1, 0)
top = cliff & (below > FACE_H)
face = cliff & ~top
for y, x in zip(*np.nonzero(top)):
    n = (x * 5 + y * 3) % 17
    k = 2 if ((x // 3 + y // 2) % 5) else 1
    if n == 0:
        k = 0
    if (x * 11 + y * 7) % 31 == 0:
        k = 3
    img[y, x] = CL_TOP[k]
# terasy (stupně skály): světlý lem, čelo s rýhami, tmavá pata – plošina stoupá doprava
TER = 7
for i, ty in enumerate((104, 132, 160, 190)):
    for x in range(AW):
        y = ty + int(2.5 * math.sin(x * 0.21 + i)) - int((x - 135) * 0.12)
        if not (top[y, x] and top[min(AH - 1, y + TER + 1), x]):
            continue
        for kk in range(TER):
            col = CL_FACE[4] if kk < 2 else CL_FACE[3] if kk < 4 else CL_FACE[2]
            if (x * 5 + i) % 7 == 0 and kk > 1:
                col = CL_FACE[1]
            if kk == TER - 1:
                col = CL_FACE[0]
            img[y + kk, x] = col
        img[y - 1, x] = CL_TOP[4]
        img[y + TER, x] = CL_TOP[0]
# balvany a trsy trávy na plošině
for (bx_, by_) in ((150, 98), (160, 146), (146, 176), (164, 205), (141, 120)):
    for yy_ in range(-3, 3):
        for xx_ in range(-4, 5):
            if (xx_ / 4.2) ** 2 + (yy_ / 3.0) ** 2 <= 1 and top[by_ + yy_, bx_ + xx_]:
                lit = (-xx_ - yy_ * 1.4)
                img[by_ + yy_, bx_ + xx_] = STONE[4] if lit > 3 else STONE[3] if lit > 0 else STONE[2] if lit > -3 else STONE[1]
    if top[by_ + 3, bx_]:
        for xx_ in range(-3, 4):
            if top[by_ + 3, bx_ + xx_]:
                img[by_ + 3, bx_ + xx_] = CL_FACE[1]
for y, x in zip(*np.nonzero(face)):
    k = FACE_H - below[y, x]
    col = CL_FACE[4] if k < 2 else CL_FACE[3] if k < 6 else CL_FACE[2]
    if (x * 5) % 7 == 0 and k > 1:
        col = CL_FACE[1]
    if k >= FACE_H - 1:
        col = CL_FACE[0]
    img[y, x] = col
# západní hrana: světlý lem (světlo zleva) a stín na trávě
for y in range(CL_Y0, CL_Y1):
    xs = np.nonzero(cliff[y])[0]
    if len(xs) == 0:
        continue
    x0 = xs[0]
    img[y, x0] = CL_FACE[0]
    if x0 + 1 < AW and top[y, x0 + 1]:
        img[y, x0 + 1] = CL_TOP[4]
        if x0 + 2 < AW:
            img[y, x0 + 2] = CL_TOP[3]
    elif x0 + 1 < AW:
        img[y, x0 + 1] = CL_FACE[1]
for y in range(1, AH - 3):                              # stín pod čely (i v průrvě)
    for x in np.nonzero(cliff[y - 1] & ~cliff[y])[0]:
        for d in range(3):
            img[y + d, x, :3] = (img[y + d, x, :3] * (0.62 + 0.1 * d)).astype(np.uint8)
blocked |= cliff

# stezka v průrvě stoupá: nízké hliněné stupně (stín a světlá hrana v barvě cesty), kamínky po krajích
gorge = path & ~cliff & (xx >= 136)
for xs in range(141, AW, 9):
    for y in range(AH):
        if gorge[y, xs]:
            img[y, xs - 1] = DIRT["edge"]
            img[y, xs] = DIRT["hi"]
ge = gorge & ~(np.roll(gorge, 1, 0) & np.roll(gorge, -1, 0))
for y, x in zip(*np.nonzero(ge)):
    if (x * 3 + y) % 4 == 0:
        img[y, x] = STONE[3]
        if gorge[min(AH - 1, y + 1), x]:
            img[min(AH - 1, y + 1), x] = STONE[1]
# balvany u vstupu do průrvy
for (bx_, by_, r_) in ((126, int(HY) - 12, 4.5), (128, int(HY) + 13, 3.8)):
    for yy_ in range(-4, 5):
        for xx_ in range(-5, 6):
            if (xx_ / r_) ** 2 + (yy_ / (r_ * 0.8)) ** 2 <= 1:
                lit = (-xx_ - yy_ * 1.4)
                img[by_ + yy_, bx_ + xx_] = STONE[4] if lit > 3 else STONE[3] if lit > 0 else STONE[2] if lit > -3 else STONE[1]
                blocked[by_ + yy_, bx_ + xx_] = True
    for xx_ in range(-4, 6):
        img[by_ + int(r_ * 0.8) + 1, bx_ + xx_, :3] = (img[by_ + int(r_ * 0.8) + 1, bx_ + xx_, :3] * 0.7).astype(np.uint8)

# ── Potok pod louky s mostkem u vstupu z Města ─────────────────────────────
brook = stroke([(-6, 246), (24, 249), (58, 246), (92, 250), (122, 245), (150, 241)], 4.2, 0.18, 12)
brook &= ~cliff
bb = np.zeros_like(brook)
for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
    bb |= np.roll(np.roll(brook, dy, 0), dx, 1)
bb &= ~brook
for y, x in zip(*np.nonzero(bb)):
    img[y, x] = STONE[3] if (x * 3 + y) % 3 else STONE[2]
    if not path[y, x]:
        blocked[y, x] = True
Wp.water(img, brook, 0)
for y, x in zip(*np.nonzero(brook)):
    if not brook[y - 1, x]:
        img[y, x] = Wp.WATER[5]
blocked |= brook
bx, by = V["vstup_z_town"]
BX0, BX1, BY0, BY1 = int(bx) - 8, int(bx) + 8, int(by) - 9, int(by) + 9
for y in range(BY0, BY1):
    for x in range(BX0, BX1):
        col = WOOD[3] if (y // 3) % 2 else WOOD[2]
        if y % 3 == 0:
            col = WOOD[1]
        if x in (BX0, BX0 + 1):
            col = WOOD[4] if x == BX0 + 1 else WOOD[2]
        if x in (BX1 - 1, BX1 - 2):
            col = WOOD[0] if x == BX1 - 1 else WOOD[1]
        img[y, x] = col
for x in (BX0, BX1 - 1):
    for y in (BY0, BY1 - 1):
        img[y - 1, x] = WOOD[0]
blocked[BY0:BY1, BX0 + 2:BX1 - 2] = False

# ── Zahrada: vyvýšené záhony, kamenná cestička, plaňkový plot (docs/adr/0189) ─────
# Aplikace (GardenView) přes ně kreslí jen rostliny, časovače a zamčené záhony.
gx0, gy0, gx1, gy1 = [int(round(v)) for v in GARDEN]
# cestička ve tvaru plus: drobný štěrk a ploché šlapáky
GRAVEL = [c(0x8E8470), c(0xA89C84), c(0xC0B49A), c(0xD4CAB0)]
for (x0, y0, x1, y1) in (PATH_H, PATH_V):
    for y in range(int(y0), int(round(y1))):
        for x in range(int(x0), int(round(x1))):
            h = (x * 73 + y * 151) % 7
            img[y, x] = GRAVEL[1] if h < 3 else GRAVEL[2] if h < 6 else GRAVEL[0]
def flat_stone(cx, cy, w=4, h=3):
    for y in range(cy, cy + h):
        for x in range(cx, cx + w):
            corner = (x in (cx, cx + w - 1)) and (y in (cy, cy + h - 1))
            if corner:
                continue
            col = STONE[3]
            if y == cy or x == cx:
                col = STONE[4]
            if y == cy + h - 1 or x == cx + w - 1:
                col = STONE[2]
            img[y, x] = col
    for x in range(cx + 1, cx + w):
        img[cy + h, x, :3] = (img[cy + h, x, :3] * 0.72).astype(np.uint8)
vx0 = int(PATH_V[0]) + 1
for y in range(gy0 + 1, gy1 - 3, 6):
    flat_stone(vx0 + (y // 6) % 2, y)
hy0 = int(PATH_H[1]) + 1
for x in range(gx0 + 1, gx1 - 4, 6):
    if abs(x - vx0) > 3:
        flat_stone(x, hy0 + (x // 6) % 2)


def raised_bed(x0, y0, x1, y1):
    """Vyvýšený záhon ve 3/4: rám z prken (horní a levá hrana na světle), přední prkno vidět,
    hlína v brázdách (hřbet světlý vlevo nahoře), rohové sloupky, stín vpravo dole."""
    x0, y0, x1, y1 = int(round(x0)), int(round(y0)), int(round(x1)), int(round(y1))
    W_, H_ = x1 - x0, y1 - y0
    s = Spr(W_, H_)
    FRONT = 3
    for y in range(H_):
        for x in range(W_):
            if y >= H_ - FRONT:                                   # přední prkno
                k = y - (H_ - FRONT)
                col = WOOD_BED[3] if k == 0 else WOOD_BED[2] if k == 1 else WOOD_BED[1]
                if x % 6 == 5 and k > 0:
                    col = WOOD_BED[1]
            elif y == 0 or x == 0:
                col = WOOD_BED[4]                                     # horní a levá hrana rámu
            elif x == W_ - 1:
                col = WOOD_BED[1]
            elif y == 1 or x == 1:
                col = WOOD_BED[2]                                     # vnitřní hrana (stín v rámu)
            else:                                                 # kyprá hlína: hřbety a brázdy, hrudky
                r_ = (y - 2) % 4
                k = 3 if r_ == 0 else 2 if r_ == 1 else 1 if r_ == 2 else 0
                h = (x * 73 + y * 37) % 11
                if h == 0:
                    k = min(4, k + 1)
                elif h == 5:
                    k = max(0, k - 1)
                if r_ == 0 and x > W_ * 0.6:
                    k -= 1                                        # světlo zleva: hřbety vpravo tmavší
                if y == 2:
                    k = 0                                         # stín horní hrany rámu
                col = SOIL[max(0, min(4, k))]
            s.px(x, y, col)
    for (px_, cap) in ((0, WOOD_BED[4]), (W_ - 1, WOOD_BED[2])):          # rohové sloupky
        for y in range(H_ - FRONT - 1, H_):
            s.px(px_, y, WOOD_BED[1] if px_ else WOOD_BED[2])
        s.px(px_, H_ - FRONT - 1, cap)
    outline(s, OUT)
    for x in range(x0 + 2, x1 + 1):                               # stín vpravo dole
        for y in (y1, y1 + 1):
            if 0 <= x < AW and 0 <= y < AH:
                img[y, x, :3] = (img[y, x, :3] * (0.66 if y == y1 else 0.8)).astype(np.uint8)
    for y in range(y0 + 2, y1):
        if x1 < AW:
            img[y, x1, :3] = (img[y, x1, :3] * 0.75).astype(np.uint8)
    paste(img, s, x0, y0)


for r in PLOTS:
    raised_bed(*r)

# plaňkový plot kolem zahrady (vpravo je skála), vrátka nahoře u cestičky
def picket(x, y):
    img[y - 4, x] = WOOD[4]
    for k in range(-3, 1):
        img[y + k, x] = WOOD[3] if k < 0 else WOOD[1]
    img[y - 4, x + 1] = OUT; img[y - 3:y + 1, x + 1] = WOOD[1]
    blocked[y - 4:y + 1, x:x + 2] = True
FY_T, FY_B, FX_L = gy0 - 2, gy1 + 2, gx0 - 3
for x in range(FX_L, gx1 - 1, 3):                                 # horní (s vrátky) a dolní řada
    if not (int(PATH_V[0]) - 2 <= x <= int(PATH_V[2]) + 1):
        picket(x, FY_T)
    picket(x, FY_B)
for y in range(FY_T + 3, FY_B, 3):                                # levá řada
    if not (int(PATH_H[1]) - 1 <= y <= int(PATH_H[3]) + 2):
        picket(FX_L, y)
for (ya, yb, xa, xb) in ((FY_T - 2, FY_T - 2, FX_L, gx1 - 1), (FY_B - 2, FY_B - 2, FX_L, gx1 - 1)):
    for x in range(xa, xb):
        if img[ya, x, 0] != WOOD[4][0] and not (ya == FY_T - 2 and int(PATH_V[0]) - 2 <= x <= int(PATH_V[2]) + 1):
            img[ya, x] = WOOD[2]

# ── Kytičky ───────────────────────────────────────────────────────────────
def flowers(cx, cy, rx, ry, n, seed, keep_off=None):
    r2 = np.random.default_rng(seed)
    for _ in range(n):
        x = int(cx + r2.uniform(-rx, rx)); y = int(cy + r2.uniform(-ry, ry))
        if not (0 < x < AW - 1 and 0 < y < AH - 1) or path[y, x] or blocked[y, x] or pond[y, x]:
            continue
        if keep_off is not None and keep_off(x, y):
            continue
        col = FLOWERS[int(r2.integers(0, len(FLOWERS)))]
        img[y, x] = col; img[y + 1, x] = LUSH[0]
        if r2.random() < 0.5:
            img[y, x - 1] = col


def in_rect(r, pad=2):
    return lambda x, y: r[0] - pad <= x <= r[2] + pad and r[1] - pad <= y <= r[3] + pad


flowers(30, 166, 12, 6, 26, 1, in_rect(OAK, 3))
flowers(116, 236, 16, 5, 20, 2, in_rect(GARDEN, 1))
flowers(68, 108, 8, 10, 14, 3)
flowers(122, 132, 8, 12, 16, 4)
flowers(18, 222, 6, 10, 12, 5, in_rect(TABLE, 3))

# ── Sprity: stromy, keře, kameny, cedule ─────────────────────────────────
def tree(seed=0, big=False):
    rr = np.random.default_rng(seed)
    W, H = (36, 46) if big else (30, 38)
    s = Spr(W, H)
    j = lambda v: v + int(rr.integers(-1, 2))
    cx = W // 2
    for y in range(H - 13, H - 1):
        for x in range(cx - 3, cx + 3):
            k = 0 if x == cx - 3 else 3 if x == cx - 2 else 2 if x < cx + 1 else 1
            s.px(x, y, BARK[k])
    for (x, y) in ((cx - 4, H - 2), (cx + 3, H - 2), (cx - 5, H - 1), (cx + 4, H - 1)):
        s.px(x, y, BARK[1])
    f = W / 32
    bl = [(j(cx - 8 * f), j(H - 18 * f), 7.5 * f), (j(cx + 8 * f), j(H - 18 * f), 7.5 * f), (cx, j(H - 17 * f), 8 * f),
          (j(cx - 6 * f), j(H - 26 * f), 7 * f), (j(cx + 6 * f), j(H - 26 * f), 7 * f), (cx, j(H - 31 * f), 7.5 * f),
          (cx, H - 23 * f, 6 * f)]
    blobs(s, bl, LEAF[1:], top_tint=LEAF_TOP)
    return outline(s, OUT)


def bush(seed=0, berries=False):
    rr = np.random.default_rng(seed)
    s = Spr(18, 15)
    blobs(s, [(5, 9, 4.8), (12, 9, 4.8), (8.5, 5.5, 5.2)], LEAF[1:], top_tint=LEAF_TOP)
    outline(s, OUT)
    if berries:
        for _ in range(5):
            x, y = int(rr.integers(3, 15)), int(rr.integers(3, 11))
            if s.a[y, x, 3]:
                s.px(x, y, c(0xD8384A)); s.px(x - 1, y - 1, c(0xF08090))
    return s


def rock(big=False):
    s = Spr(16 if big else 11, 11 if big else 8)
    if big:
        blobs(s, [(6, 7, 5), (11, 7.5, 4.5), (8, 5, 4.2)], STONE[:4])
    else:
        blobs(s, [(4, 5, 3.4), (7.5, 5, 3)], STONE[:4])
    return outline(s, OUT)


def sign(arrow=False):
    s = Spr(16, 18)
    s.rect(7, 9, 8, 17, WOOD[1]); s.vline(7, 9, 17, WOOD[3])
    if arrow:
        for y in range(2, 10):
            w = 12 if 4 <= y <= 7 else 9
            s.hline(1, min(14, w + 1 + (3 - abs(y - 5.5)) if y in range(3, 9) else w), y, WOOD[3])
        s.hline(1, 11, 2, WOOD[4]); s.hline(1, 11, 9, WOOD[1])
        s.px(4, 5, WOOD[1]); s.hline(4, 9, 6, WOOD[1])
    else:
        s.rect(1, 1, 14, 9, WOOD[3])
        s.hline(1, 14, 1, WOOD[4]); s.hline(1, 14, 9, WOOD[1])
        for y in (4, 6):
            s.hline(3, 12, y, WOOD[1])
    return outline(s, OUT)


objs = []                         # (pata_y, x, y, sprite, blok_vyska)


def put(spr, fx, fy, block_h=None, shade=True):
    """[fx, fy] = střed paty. block_h = kolik px nad patou blokuje chůzi (None = celý sprite)."""
    objs.append((fy, int(round(fx - spr.w / 2)), int(round(fy - spr.h + 1)), spr, block_h, shade))


# les po okrajích: rozestavěná mřížka pat stromů v pásech
def forest_foot(x, y):
    if y < 0:
        return False
    if y <= 58 and not (72 <= x <= 100):
        return True
    if x >= 100 and y <= 86 and not (x < 116 and y > 74):
        return True
    if x <= 9 and y <= 262:
        return True
    if y >= 284 and not (47 <= x <= 71):
        return True
    return False


k = 0
for gy, fy in enumerate(range(10, AH + 40, 13)):
    for fx in range(-6 + (gy % 2) * 10, AW + 16, 20):
        jx, jy = fx + int(rng.integers(-3, 4)), fy + int(rng.integers(-2, 3))
        if forest_foot(jx, jy):
            put(tree(k, big=(k % 5 == 0 and jy > 300)), jx, jy)
            k += 1

# keře (křoví = setkání s Makromony; uzly krovi1, krovi2) a ozdobné
put(bush(1, berries=True), V["krovi1"][0], V["krovi1"][1] + 4)
put(bush(2), V["krovi2"][0], V["krovi2"][1] + 4)
put(bush(3, berries=True), 40, 232)
put(bush(4), 79, 234)
put(bush(5), 70, 92)
put(rock(True), 20, 152); put(rock(), 120, 100); put(rock(), 98, 246); put(rock(True), 150, 248)
put(sign(), 96, 46, block_h=3)
put(sign(arrow=True), 96, 68, block_h=3)
put(sign(), 22, 222, block_h=3)

for (fy, x0, y0, spr, block_h, shade) in sorted(objs, key=lambda o: o[0]):
    if shade:
        shadow(img, x0 + spr.w * 0.58, fy + 1, spr.w * 0.38, 3.2, k=0.32)
    paste(img, spr, x0, y0)
    op = spr.a[:, :, 3] > 0
    for yy_, xx_ in zip(*np.nonzero(op)):
        Y, X = y0 + yy_, x0 + xx_
        if 0 <= Y < AH and 0 <= X < AW:
            if block_h is None or Y >= fy - block_h:
                blocked[Y, X] = True

blocked[BY1 + 4:, :] = True                              # cesta lesem dolů vede do Města – přechod je bod vstup_z_town
# záhony a stůl blokuje už gen_walkmask (MEADOW_FIX); dub kreslí aplikace

# ── Výstup ────────────────────────────────────────────────────────────────
rgb = Image.fromarray(img[:, :, :3].copy(), "RGB")
rgb.resize((AW * S, AH * S), Image.NEAREST).save(OUT_PNG)
walk = Image.fromarray(np.where(blocked, 0, 255).astype(np.uint8), "L").convert("RGB")
walk.resize((AW * S, AH * S), Image.NEAREST).save(os.path.join(HERE, "meadow_walk.png"))

dbg = rgb.resize((AW * S, AH * S), Image.NEAREST)
d = ImageDraw.Draw(dbg, "RGBA")
for name, (x, y) in N.items():
    X, Y = x * AW * S, y * AH * S
    d.ellipse([X - 8, Y - 8, X + 8, Y + 8], fill=(255, 230, 0, 230), outline=(0, 0, 0, 255))
    d.text((X + 10, Y - 6), name, fill=(0, 0, 0, 255))
for r, col in ((TABLE, (0, 0, 255)), (GARDEN, (255, 0, 255)), (OAK, (0, 140, 0))):
    d.rectangle([r[0] * S, r[1] * S, r[2] * S, r[3] * S], outline=col + (255,), width=3)
dbg.save(os.path.join(HERE, "meadow_debug.png"))
print("meadow.png", rgb.size, "→", (AW * S, AH * S))
