"""
Použití:  python tools/mapgen/gen_quarry.py
Výstup:   app/src/main/res/drawable-nodpi/root_quarry.png, app/src/main/assets/walk/root_quarry.txt,
          tools/mapgen/root_quarry_debug.png

Zóna 3 (Akt III – Hlubina): RAŽBA ŘÁDU (176 × 352, pohled 3/4 shora, docs/adr/0149) – Těžba v Hlubině.
Za zamčenými dveřmi Pozorovatelny B začal Řád razit štolu do skály: betonový práh u dveří, koleje, důlní vozík,
ocelové výztuže, sodíkové lampy na kabelu od agregátu. Ražbu zastavili, když na jejím konci prorazil skálou kořen
(pohlcení 3/8) – u jeho paty roste Mízový krystal, který tepe jednou za hodinu (to je ťukání, které je slyšet přes
dveře). Tři žíly: Tichá ruda (vlevo u vozíku), Lumenit (vpravo ve výklenku), Mízový krystal (na konci u kořene).
Žíly kreslí aplikace (Gather3Art.vein) na GatherLayout.PLACES; tady jen blokují chůzi. Setkání DUCH a ZEMĚ.
NODES / EDGES / VEINS jsou ZDROJ PRAVDY i pro cave/RootQuarry.kt.
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "hlubina")); sys.path.insert(0, os.path.join(HERE, "tower"))
import hideout_parts as P  # noqa: E402
from common import Spr, c, _pick, _h, _vn, ROCK, STEEL, CONC, SCREE, RUST, selout, cylinder  # noqa: E402
from scene import Scene  # noqa: E402
from roots import root, bez  # noqa: E402
import order as O, terrain as T, signs as SG  # noqa: E402

AW, AH, WALL_H = 176, 352, 96
SILL = 300                                                                 # betonový práh u dveří (od y)
NODES = {
    "rz_vychod": (88, 342), "rz_prah": (88, 314), "rz_tabule": (46, 318),
    "rz_vozik": (88, 262), "zila_ticha": (54, 270),
    "rz_vyztuz": (88, 198), "zila_lumenit": (122, 186), "rz_sut": (54, 196),
    "rz_konec": (88, 140), "zila_miza": (96, 126), "rz_vrtak": (50, 132),
}
EDGES = [("rz_vychod", "rz_prah"), ("rz_prah", "rz_tabule"), ("rz_prah", "rz_vozik"), ("rz_vozik", "zila_ticha"),
         ("rz_vozik", "rz_vyztuz"), ("rz_vyztuz", "zila_lumenit"), ("rz_vyztuz", "rz_sut"), ("rz_vyztuz", "rz_konec"),
         ("rz_konec", "zila_miza"), ("rz_konec", "rz_vrtak")]
# pata žíly (střed spodní hrany obrázku 24 × 20) – stejné jako RootQuarry.VEINS a GatherLayout.PLACES
VEINS = {"zila_ticha": (32, 266), "zila_lumenit": (146, 182), "zila_miza": (100, 112)}

sc = Scene(AW, AH, WALL_H, NODES, EDGES)
img, block = sc.img, sc.block
rng = np.random.default_rng(149)


def corridor(y):
    """Levý a pravý kraj štoly v řádku y (výklenky pro žíly)."""
    l = 30 + 3 * math.sin(y / 23) + 2 * math.sin(y / 7.3)
    r = 146 + 3 * math.sin(y / 19 + 1) + 2 * math.sin(y / 6.1)
    if 238 <= y <= 280: l -= 18 * math.sin(math.pi * (y - 238) / 42)     # výklenek s Tichou rudou
    if 156 <= y <= 196: r += 18 * math.sin(math.pi * (y - 156) / 40)     # výklenek s Lumenitem
    if y >= SILL: l, r = 26, 150                                           # rovné betonové stěny u dveří
    return l, r


# ── podlaha: beton u dveří, dál drcená skála; boční skála s osvětlenou hranou ─────────────────────────
P.concrete_floor(img, 0, SILL, AW, AH)
for y in range(WALL_H, SILL):
    for x in range(AW):
        n = _vn(x, y, 5, 6) * 0.6 + _vn(x * 2, y * 2, 6, 3) * 0.4
        v = 0.36 + (n - 0.5) * 0.45 + (0.1 if _h(x, y, 3) % 11 == 0 else 0)
        img[y, x] = _pick(SCREE, max(0.0, min(1.0, v)), x, y)
for y in range(WALL_H, SILL + 4):                                          # zubatý okraj betonu (sem dolili práh)
    for x in range(AW):
        if SILL - 3 + int(3 * _vn(x, 0, 8, 4)) <= y < SILL + 1:
            img[y, x] = CONC[1] if (x + y) % 3 else CONC[3]
for y in range(WALL_H, AH):
    l, r = corridor(y)
    for x in range(AW):
        d = l - x if x < l else (x - r if x > r else -1)
        if d < 0:
            continue
        block[y, x] = True
        if y >= SILL:                                                      # beton bunkru
            img[y, x] = CONC[0] if d < 1 else _pick(CONC, 0.5 - min(d, 20) * 0.02, x, y)
            continue
        rim = d < 2.2
        v = 0.8 - min(d, 24) * 0.022 + (_vn(x, y * 1.6, 9, 5) - 0.5) * 0.3 + 0.08 * math.sin(y / 3.2 + _vn(x, y, 4, 12) * 4)
        if rim:
            v = 0.95 if x < AW / 2 else 0.62                              # světlo zleva shora: levá hrana svítí víc
        if abs(_vn(x * 1.2, y * 0.6, 10, 8) - 0.5) < 0.03:
            v -= 0.3                                                       # pukliny
        img[y, x] = _pick(ROCK, max(0.0, min(1.0, v)), x, y)

# ── koleje od prahu ke konci štoly, pražce ───────────────────────────────────────────────────────────
for y in range(150, AH - 6):
    if y % 6 in (0, 1):
        for x in range(76, 101):
            img[y, x] = _pick([c(0x2A1E14), c(0x3E2C1C), c(0x56402A)], 0.5 + (0.2 if y % 6 == 0 else -0.1), x, y)
    for (rx, hi) in ((79, True), (97, False)):
        img[y, rx] = STEEL[4] if hi else STEEL[3]; img[y, rx + 1] = STEEL[1]

# ── ocelové výztuže (páry sloupků u stěn) a kabel ke svítilnám ──────────────────────────────────────
for y0 in (290, 230, 172):
    l, r = corridor(y0)
    for x in (int(l) + 1, int(r) - 2):
        post = Spr(4, 30)
        for yy in range(30):
            post.px(0, yy, STEEL[3]); post.px(1, yy, STEEL[2]); post.px(2, yy, STEEL[1])
        post.rect(0, 0, 3, 2, RUST[2])
        sc.place(selout(post, 0.5, 0.85), x + 1, y0, foot=(4, 3))
for y in range(WALL_H + 10, SILL):                                         # kabel po levé stěně
    l, _ = corridor(y)
    img[y, int(l) + 3 + int(math.sin(y / 9))] = c(0x121216)

# ── předměty ──────────────────────────────────────────────────────────────────────────────────────────
def mine_cart():
    """Důlní vozík na kolejích (32 × 26), nad okraj plný tmavé Tiché rudy s fialovým leskem."""
    s = Spr(32, 26)
    ORE = [c(0x100E16), c(0x1E1A28), c(0x2E2840), c(0x463C62), c(0x7A68A8)]
    for y in range(8, 21):
        for x in range(1, 31):
            v = 0.6 - (y - 8) * 0.025 - (0.16 if x > 24 else 0) + (0.14 if x < 6 else 0)
            s.px(x, y, _pick(STEEL, v, x, y))
    s.hline(1, 30, 8, STEEL[4]); s.hline(1, 30, 20, STEEL[0])
    for x in (5, 15, 26):
        s.vline(x, 9, 19, STEEL[1])
    for y in range(1, 10):                                                 # hromada rudy přes okraj
        for x in range(3, 29):
            if (x - 16) ** 2 / 170 + (y - 9) ** 2 / 64 <= 1:
                v = 0.25 + 0.5 * (1 - y / 10) - (x - 16) * 0.015 + (_vn(x * 3, y * 3, 77, 2) - 0.5) * 0.5
                s.px(x, y, _pick(ORE, v, x, y))
    for (x, y) in ((10, 4), (18, 3), (22, 6), (13, 7)):
        s.px(x, y, c(0xB8A8E8))                                            # fialové jiskry
    for wx in (8, 24):
        cylinder(s, wx - 4, wx + 4, 20, 25, [c(0x101014), c(0x24242C), c(0x40404C), c(0x5C5C68)], amb=0.3)
    return selout(s, 0.5, 0.85)


sc.place(mine_cart(), 88, 252, foot=(30, 8))
board = O.notice_board()
sc.place(board, 44, 312, foot=(24, 4))
sc.place(O.fuel_drums(3), 130, 322, foot=(26, 8))
sc.place(O.army_crate(4), 136, 290, pad=0)
sc.place(O.army_crate(7), 120, 300, pad=0)
sc.place(O.winch(), 50, 122, foot=(28, 8))
sc.place(O.scaffold(40, 34), 136, 136, foot=(40, 6))
sc.place(O.helmet(), 62, 206, collide=False)
for (x, y) in ((40, 286), (42, 218), (40, 160)):                          # stožáry se sodíkovými svítilnami
    sc.place(O.flood_mast(40), x, y, foot=(6, 3))
for (x, y) in ((70, 232), (106, 214), (60, 176), (114, 266), (102, 158)):  # kusy rudy a suť
    st = Spr(6, 4)
    for yy in range(4):
        for xx in range(6):
            if (xx - 2.5) ** 2 / 9 + (yy - 2) ** 2 / 4 <= 1:
                st.px(xx, yy, _pick(SCREE, 0.7 - yy * 0.15 - xx * 0.04, xx, yy))
    sc.place(selout(st, 0.5, 0.8), x, y, collide=False)
# žíly: aplikace je kreslí na pata VEINS; tady jen blok (24 × 20 nad patou, spodek 4 px volný)
for (vx, vy) in VEINS.values():
    block[vy - 18:vy - 3, vx - 11:vx + 11] = True
pl = SG.plate("RAŽBA 2", c(0x141414), c(0xE2BA34), seed=31, pad=3, wear=0.04)
sc.place(O.mount_plate(pl, posts=12), 136, SILL + 2, foot=(4, 2))
stop = SG.plate("RAŽBU ZASTAVIT", c(0xE8E2CC), c(0x7A1E14), seed=32, pad=2, wear=0.05)
sc.place(O.mount_plate(stop, posts=10), 64, 166, foot=(4, 2))


def bunker_door():
    """Ocelové dveře zpět do bunkru Pozorovatelny B, dokořán; na křídle pečeť vah, kterou prorazil kořen."""
    s = Spr(30, 34)
    s.rect(0, 0, 29, 33, STEEL[1]); s.rect(2, 2, 27, 33, c(0x0C0C10))
    for y in range(4, 34):                                                 # pootevřené křídlo vlevo
        for x in range(2, 8):
            s.px(x, y, _pick(STEEL, 0.65 - x * 0.04 + (0.1 if y % 9 == 0 else 0), x, y))
    s.rect(3, 12, 6, 15, c(0x9C7A1E)); s.px(4, 13, c(0xF4D060))          # pečeť vah
    s.hline(0, 29, 0, STEEL[4]); s.vline(29, 0, 33, STEEL[0])
    return selout(s, 0.5, 0.85)


sc.place(bunker_door(), 88, AH - 1, collide=False)
pl3 = SG.plate("ZPĚT", c(0xE8E2CC), c(0x1E2A44), seed=33, pad=2)
sc.place(O.mount_plate(pl3, posts=6), 122, AH - 8, foot=(4, 2))

floor = np.zeros((AH, AW), bool)
for y in range(WALL_H, AH):
    l, r = corridor(y)
    floor[y, int(l):int(r)] = True
sc.shadows(floor)

# ── čelba (konec štoly): skála se stopami vrtáků, uprostřed průraz kořene ───────────────────────────
img[:WALL_H] = T.cavern_wall(AW, WALL_H).a
block[:WALL_H + 6, :] = True
for x0 in range(34, 146, 9):                                               # rýhy po vrtácích
    for y in range(30 + _h(x0, 1, 3) % 20, WALL_H - 4):
        if (y + x0) % 2 == 0:
            img[y, x0] = ROCK[1]
SG.painted(img, 40, 60, "STOP", c(0xD8AC30), scale=1, seed=8, drips=True)
sc.zbuf[:WALL_H] = -1e9
sc.depth[:WALL_H] = 0
# ── kořen (pohlcení 3/8): prorazil čelbou na konci a leze po pravé stěně dolů ────────────────────────
root(sc, bez((150, -10), (130, 40), (104, 100)), 18, 13, solid=False, lift=0.8, d=0.35)
root(sc, bez((104, 100), (124, 112), (150, 104), 30), 9, 5, solid=False, d=0.45)
root(sc, bez((150, 104), (166, 150), (160, 214), 40), 7, 4, solid=False, d=0.45)
for (p0, p1, p2, w) in (((120, 60), (100, 70), (84, 92), 4), ((142, 40), (160, 70), (176, 76), 4),
                        ((160, 214), (170, 250), (176, 262), 3)):
    root(sc, bez(p0, p1, p2, 30), w, 1.2, solid=False, d=0.5)

sc.draw_sprites()

# drobné svítící houby na hranách skály (jako jinde v Hlubině)
fungi = []
for _ in range(8000):
    x, y = int(rng.integers(3, AW - 3)), int(rng.integers(WALL_H, SILL - 4))
    if block[y, x] and not block[y, x + 2] and len(fungi) < 26 and _h(x, y, 5) % 7 == 0:
        fungi.append((x, y))
        img[y, x, :3] = (150, 210, 255); img[y, x - 1, :3] = (80, 140, 220); img[y + 1, x, :3] = (40, 70, 120)

sc.light(
    warm=[(40, 262, 34, 22, 0.9), (42, 196, 34, 22, 0.9), (40, 138, 30, 20, 0.8), (88, 318, 48, 28, 0.8),
          (96, 230, 30, 20, 0.5), (110, 150, 26, 16, 0.5), (88, 340, 30, 14, 0.6)],
    ember=[(100, 106, 22, 16, 0.9)],                                       # rudá záře Mízového krystalu
    cold=[(146, 176, 22, 18, 0.9), (32, 262, 14, 10, 0.4)] + [(x, y, 6, 5, 0.6) for (x, y) in fungi],
    dark_k=0.34)
sc.export("root_quarry", "gen_quarry.py")
