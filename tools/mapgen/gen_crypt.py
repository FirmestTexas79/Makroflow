"""
Použití:  python tools/mapgen/gen_crypt.py
Výstup:   app/src/main/res/drawable-nodpi/memory_crypt.png, app/src/main/assets/walk/memory_crypt.txt,
          tools/mapgen/memory_crypt_debug.png

KRYPTA VZPOMÍNEK pod Městem – místo raidu party (docs/adr/0175). 176 × 352, pohled 3/4 shora jako ostatní místnosti.
Ze schodů od Města se jde lodí mezi sloupy a dvěma sarkofágy (jména vymazaná) k Oltáři vzpomínek: kamenný stůl
s mísou, ve které se točí bledé světlo, po stranách dva kamenné žárníky. V zadní stěně tři klenuté výklenky,
v každém jedna vzpomínka na podstavci: vlevo plamen (Ignileo, srdce vulkánu), uprostřed lucerna (Vessan, stará
hospoda), vpravo ledový krystal (Aquavulp, vrchol hor). Nad mísou se vznáší průsvitná vzpomínka bosse tohoto týdne – kreslí ji aplikace přes mapu.
NODES / EDGES jsou ZDROJ PRAVDY i pro cave/MemoryCrypt.kt.
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "hlubina")); sys.path.insert(0, os.path.join(HERE, "tower"))
from common import Spr, c, _pick, _h, _vn, selout  # noqa: E402
from scene import Scene  # noqa: E402
import lumen as LU  # noqa: E402

AW, AH, WALL_H = 176, 352, 100
ALCOVES = [36, 88, 140]                    # středy výklenků (= MemoryCrypt.ALCOVES)
ALTAR = (88, 186)                          # pata oltáře
NODES = {
    "kr_vstup": (88, 340), "kr_lod": (88, 292), "kr_lod2": (88, 226), "kr_oltar": (88, 202),
    "kr_bok_l": (40, 206), "kr_bok_p": (136, 206),
    "kr_v1": (36, 118), "kr_v2": (88, 116), "kr_v3": (140, 118),
    "kr_rakev_l": (44, 312), "kr_rakev_p": (132, 312),
}
EDGES = [("kr_vstup", "kr_lod"), ("kr_lod", "kr_lod2"), ("kr_lod2", "kr_oltar"), ("kr_lod2", "kr_bok_l"), ("kr_lod2", "kr_bok_p"),
         ("kr_bok_l", "kr_v1"), ("kr_bok_p", "kr_v3"), ("kr_v1", "kr_v2"), ("kr_v2", "kr_v3"),
         ("kr_lod", "kr_rakev_l"), ("kr_lod", "kr_rakev_p")]
sc = Scene(AW, AH, WALL_H, NODES, EDGES)
img, block = sc.img, sc.block
rng = np.random.default_rng(175)
TS = LU.TSTONE
GOLD = [c(0x3A2A10), c(0x6A4E1E), c(0xA07A30), c(0xD0A848), c(0xF0D27A)]
VIOLET = c(0xC8B4FF)

# ── podlaha: velké tmavé dlaždice, uprostřed zlatá vykládaná linka k oltáři ─────────
for y in range(WALL_H, AH):
    for x in range(AW):
        tx, ty = (x - 8) % 24, (y - WALL_H) % 18
        v = 0.26 + (_vn(x * 1.2, y * 1.2, 31, 4) - 0.5) * 0.12 + (_h((x - 8) // 24, (y - WALL_H) // 18, 3) % 5) * 0.02
        if tx == 0 or ty == 0:
            v = 0.08
        elif ty == 1 or tx == 1:
            v += 0.08
        if abs(_vn(x * 0.8, y * 0.8, 33, 9) - 0.5) < 0.015:
            v = 0.06                                                        # praskliny
        img[y, x] = _pick(TS, max(0.0, min(1.0, v)), x, y)
    if y > ALTAR[1] - 4:                                                    # běhoun ke oltáři: tmavě fialový se zlatým lemem
        for x in range(76, 101):
            edge = x in (76, 100)
            lem = x in (77, 99)
            if edge:
                img[y, x] = GOLD[1]
            elif lem:
                img[y, x] = GOLD[3] if (y // 2) % 2 else GOLD[2]
            else:
                k = 0.85 + 0.15 * _vn(x * 2, y * 2, 35, 3)
                col = np.array([58, 30, 74]) if (x + y) % 9 else np.array([84, 50, 104])
                if (y - WALL_H) % 18 == 9 and abs(x - 88) < 4 - abs((y - WALL_H) % 18 - 9):
                    col = np.array([190, 150, 70])
                img[y, x, :3] = (col * k).astype(np.uint8)
for y in range(WALL_H, AH):                                                 # boční zdi lodi
    for x in list(range(0, 8)) + list(range(168, AW)):
        k = (8 - x) / 8 if x < 8 else (x - 167) / 8
        img[y, x] = _pick(TS, 0.3 - k * 0.2 + (_vn(x, y * 0.4, 34, 5) - 0.5) * 0.2, x, y)
        block[y, x] = True
LU.carved_stairs(img, 70, 330, 106, AH, steps=3, width=36)                # schody nahoru do Města

# ── předměty ───────────────────────────────────────────────────────────────────


def altar():
    """Oltář vzpomínek: masivní kamenný stůl s vytesaným okem, nahoře mísa bledého světla."""
    s = Spr(56, 40)
    for y in range(14, 40):                                                 # tělo
        for x in range(4, 52):
            v = 0.42 - (x - 28) / 48 * 0.34 - (y - 14) * 0.006
            if x in (4, 5) or y == 39:
                v -= 0.15
            if (x - 4) % 12 == 0 and y > 18:
                v -= 0.1                                                    # pilastry
            s.px(x, y, _pick(TS, v, x, y))
    for y in range(8, 16):                                                  # deska
        for x in range(0, 56):
            s.px(x, y, _pick(LU.MARBLE, 0.82 - (x - 28) / 56 * 0.4 - (y - 8) * 0.05, x, y))
    for x in range(1, 55):
        s.px(x, 15, LU.MARBLE[1])
    # vytesané oko na čele
    for a in range(0, 360, 12):
        x = 28 + math.cos(math.radians(a)) * 9; y = 27 + math.sin(math.radians(a)) * 4
        s.px(x, y, GOLD[3] if a < 180 else GOLD[2])
    for (x, y) in ((27, 26), (28, 26), (29, 26), (27, 27), (28, 27), (29, 27), (28, 28)):
        s.px(x, y, VIOLET)
    # mísa se světlem
    for y in range(0, 12):
        for x in range(12, 44):
            d = ((x - 28) / 16) ** 2 + ((y - 7) / 5) ** 2
            if d < 1:
                inner = ((x - 28) / 13) ** 2 + ((y - 6.5) / 3.4) ** 2 < 1
                if inner:
                    sw = math.sin(math.atan2(y - 6.5, (x - 28) / 3.8) * 3 + math.hypot((x - 28) / 3.8, y - 6.5))
                    s.px(x, y, c(0xEDE4FF) if sw > 0.6 else c(0xA894E8) if sw > -0.2 else c(0x6A58B0))
                else:
                    s.px(x, y, _pick(LU.MARBLE, 0.7 - (x - 28) / 32 * 0.4, x, y))
    return selout(s, 0.5, 0.8)


def brazier():
    """Kamenný žárník na noze s plamenem."""
    s = Spr(14, 30)
    for y in range(14, 30):
        w = 2 if y < 26 else 5
        for x in range(7 - w, 7 + w):
            s.px(x, y, _pick(TS, 0.5 - (x - 7) / 10 * 0.4, x, y))
    for y in range(10, 15):                                                 # mísa
        for x in range(1, 13):
            if abs(x - 6.5) < 6 - (y - 10) * 0.6:
                s.px(x, y, _pick(TS, 0.62 - (x - 6.5) / 12 * 0.5 - (y - 10) * 0.05, x, y))
    for y in range(0, 11):                                                  # plamen
        for x in range(2, 12):
            d = abs(x - 7 + math.sin(y * 0.9) * 0.8) / max(0.6, (11 - y) * 0.45)
            if d < 1:
                s.px(x, y, c(0xFFF4C0) if d < 0.35 and y > 4 else c(0xFFB040) if d < 0.7 else c(0xD8501C))
    return selout(s, 0.5, 0.85)


def sarcophagus(seed):
    """Kamenná rakev (pohled 3/4 shora): víko s vytesanou postavou, jméno na čele vysekané."""
    s = Spr(24, 44)
    for y in range(8, 44):                                                  # tělo
        for x in range(1, 23):
            v = 0.38 - (x - 12) / 24 * 0.3 - (y - 8) * 0.003
            if y > 34:
                v -= 0.08
            s.px(x, y, _pick(TS, v, x, y))
    for y in range(0, 34):                                                  # víko
        for x in range(0, 24):
            v = 0.66 - (x - 12) / 24 * 0.34 + (0.08 if y < 2 else 0)
            s.px(x, y, _pick(TS, v, x, y))
    for y in range(5, 30):                                                  # vytesaná postava se zkříženýma rukama
        hw = 3.2 if y < 9 else 4.6 if y < 24 else 3.6 - (y - 24) * 0.25
        for x in range(int(12 - hw), int(12 + hw) + 1):
            s.px(x, y, _pick(TS, 0.8 - (x - 12) / 12 * 0.35 - (0.1 if y in (9, 10) else 0), x, y))
    for x in range(8, 17):
        s.px(x, 15, TS[2]); s.px(x, 16 + (1 if x % 2 else 0), TS[2])        # ruce
    for x in range(5, 19):                                                  # vysekané jméno na čele
        if x % 2 == seed % 2:
            s.px(x, 39, TS[0]); s.px(x, 40, TS[1])
    return selout(s, 0.5, 0.8)


COLS = [(22, 164), (154, 164), (22, 246), (154, 246), (22, 330), (154, 330)]
for i, (x, y) in enumerate(COLS):
    sc.place(LU.column(60, broken=(16 if i == 4 else 0), seed=i + 20), x, y, foot=(16, 8))
sc.place(altar(), *ALTAR, foot=(56, 22))
sc.place(brazier(), 54, 196, foot=(8, 5))
sc.place(brazier(), 122, 196, foot=(8, 5))
sc.place(sarcophagus(1), 44, 300, foot=(24, 30))
sc.place(sarcophagus(2), 132, 300, foot=(24, 30))
for (x, y) in ((60, 314), (116, 314), (30, 286), (146, 286)):              # svíčky u rakví
    s = Spr(5, 8)
    for yy in range(3, 8):
        s.px(2, yy, c(0xE8DCC0)); s.px(3, yy, c(0xB8AC90))
    s.px(2, 1, c(0xFFE08A)); s.px(2, 2, c(0xFFB040)); s.px(3, 2, c(0xFFF4C0))
    sc.place(s, x, y, collide=False, shadow=False)

floor = np.zeros((AH, AW), bool); floor[WALL_H:, 8:168] = True
sc.shadows(floor)

# ── zadní stěna: kvádry, vlys, tři klenuté výklenky se vzpomínkami ─────────────
for y in range(WALL_H):
    for x in range(AW):
        v = 0.36 + (_vn(x * 0.8, y * 1.6, 41, 6) - 0.5) * 0.14 - (1 - y / WALL_H) * 0.16
        if y % 14 == 0 or (x + (9 if (y // 14) % 2 else 0)) % 22 == 0:
            v = 0.16
        if y > WALL_H - 6:
            v -= 0.1
        img[y, x] = _pick(TS, max(0.0, min(1.0, v)), x, y)
for x in range(2, AW - 2, 4):                                              # zlatý vlys
    img[8, x] = GOLD[3]; img[9, x + 1] = GOLD[1]


def alcove(cx, kind):
    top, bot, hw = 26, WALL_H - 2, 14
    for y in range(top - hw, bot):
        for x in range(cx - hw - 3, cx + hw + 4):
            dy = y - top
            r = math.hypot(x - cx, min(0, dy))
            if dy < 0 and r > hw + 3:
                continue
            if r > hw or abs(x - cx) > hw:                                   # rám z oblouku
                img[y, x] = _pick(LU.MARBLE, 0.55 - (x - cx) / 40 * 0.4 - (0.12 if r > hw + 2 or abs(x - cx) > hw + 2 else 0), x, y)
                continue
            img[y, x] = _pick(TS, 0.06 + (y - top + hw) / (bot - top + hw) * 0.14, x, y)   # hloubka výklenku
    for y in range(bot - 10, bot):                                          # podstavec
        for x in range(cx - 7, cx + 8):
            img[y, x] = _pick(TS, 0.55 - (x - cx) / 16 * 0.35 - (y - bot + 10) * 0.02, x, y)
    for x in range(cx - 8, cx + 9):
        img[bot - 11, x] = LU.MARBLE[5]
    oy = bot - 22
    if kind == 0:                                                           # plamen
        for y in range(oy - 2, oy + 11):
            for x in range(cx - 6, cx + 7):
                d = abs(x - cx + math.sin(y * 0.8) * 0.8) / max(0.5, (oy + 11 - y) * 0.5)
                if d < 1:
                    img[y, x] = c(0xFFF4C0) if d < 0.3 and y > oy + 4 else c(0xFFA030) if d < 0.65 else c(0xC83A14)
    elif kind == 1:                                                         # lucerna
        for y in range(oy, oy + 12):
            for x in range(cx - 4, cx + 5):
                edge = x in (cx - 4, cx + 4) or y in (oy, oy + 11)
                img[y, x] = GOLD[1] if edge else (c(0xFFE6A0) if abs(x - cx) < 2 else c(0xF0B050))
        img[oy - 1, cx] = GOLD[2]; img[oy - 2, cx] = GOLD[2]; img[oy - 3, cx - 1] = GOLD[2]; img[oy - 3, cx + 1] = GOLD[2]
    else:                                                                   # ledový krystal
        for y in range(oy - 3, oy + 12):
            hwid = (y - oy + 3) * 0.45 if y < oy + 4 else (oy + 12 - y) * 0.55
            for x in range(int(cx - hwid), int(cx + hwid) + 1):
                img[y, x] = c(0xE8FAFF) if x <= cx - 1 else c(0x8ED0F4) if x <= cx + 1 else c(0x4A8EC8)
    for x in range(cx - 3, cx + 4):                                         # znak nad obloukem
        img[top - hw - 1, x] = GOLD[3] if x % 2 == 0 else GOLD[2]


for i, x in enumerate(ALCOVES):
    alcove(x, i)
block[:WALL_H + 6, :] = True
sc.zbuf[:WALL_H] = -1e9
sc.draw_sprites()

ax, ay = ALTAR
sc.light(
    warm=[(54, 182, 26, 18, 0.9), (122, 182, 26, 18, 0.9), (ALCOVES[0], 82, 20, 26, 0.8), (ALCOVES[1], 82, 20, 26, 0.75),
          (60, 308, 14, 10, 0.6), (116, 308, 14, 10, 0.6), (30, 280, 12, 9, 0.5), (146, 280, 12, 9, 0.5), (88, 336, 26, 14, 0.4)],
    cold=[(ALCOVES[2], 82, 20, 26, 0.85), (ax, ay - 34, 34, 22, 1.0), (ax, ay - 10, 46, 30, 0.5)],
    dark_k=0.5, warm_k=0.3, cold_k=0.22)
sc.export("memory_crypt", "gen_crypt.py")
print("ok crypt")
