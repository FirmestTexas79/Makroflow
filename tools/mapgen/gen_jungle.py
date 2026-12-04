"""
Použití:  python tools/mapgen/gen_jungle.py   (Pillow + numpy)
Výstup:   app/src/main/res/drawable-nodpi/ancient_jungle.png, app/src/main/assets/walk/ancient_jungle.txt,
          tools/mapgen/ancient_jungle_debug.png

PRALES PRASTARÉHO (docs/adr/0153) – Písečná hrobka před 2000 lety. Stejné místo, jiný čas: kde je dnes poušť, roste
prales. Nahoře, kde se dnes chodí štěrbinou ve skále, padá vodopád (voda tu štěrbinu jednou vyhloubí). Vlevo nahoře
chýše s ohništěm a obětinami (kde dnes stojí tábor Sarie – lidé tu jsou, ale nikdy je neuvidíš). Vpravo obří kapok,
pod ním stupňovitý chrám se schody a dvěma sloupy (dnes z něj zbyly schody a dva sloupy v písku), vlevo stojící stéla
(dnes povalená). Napříč teče řeka s kamenným mostem (dnes Prašná rokle). Dole vpravo skála s otevřenými dveřmi
(dnes Zapečetěná komora) a kruh menhirů s pískem – portál zpátky. Vlevo dole spí Prastarý (kreslí ho hra, sprite
prastary_sheet.png z gen_prastary.py) – přesně tam, kde dnes leží jeho lebka.

Mapa 320 × 640 s kamerou jako hrobka (hráč vidí 160 px na šířku). NODES / EDGES jsou zdroj pravdy i pro
cave/AncientJungle.kt.
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
for d in ("hlubina", "ashplain", "tower", "tomb", "orchard", "canyon"):
    sys.path.insert(0, os.path.join(HERE, d))
from scene import Scene  # noqa: E402
from pix import Spr, c, outline  # noqa: E402
from figures import _pick, selout, BAYER, blobs  # noqa: E402
import forest_parts as FP  # noqa: E402
import water_parts as WP  # noqa: E402
import tomb_parts as TP  # noqa: E402

W, H = 320, 640
NODES = {
    "pr_portal": (246, 610), "pr_c1": (232, 556), "prastary": (120, 618), "dig_11": (226, 496), "pr_dvere": (284, 532),
    "pr_most": (164, 414), "dig_9": (104, 462), "pr_c2": (152, 352), "pr_stela": (78, 330), "dig_10": (212, 360),
    "pr_chram": (250, 344), "pr_strom": (226, 226), "pr_c3": (170, 176), "pr_ohen": (128, 150), "pr_chyse": (84, 136),
    "pr_vodopad": (160, 100),
}
EDGES = [("pr_portal", "pr_c1"), ("pr_c1", "prastary"), ("pr_c1", "dig_11"), ("pr_c1", "pr_dvere"), ("pr_c1", "pr_most"),
         ("pr_most", "dig_9"), ("pr_most", "pr_c2"), ("pr_c2", "pr_stela"), ("pr_c2", "dig_10"), ("dig_10", "pr_chram"),
         ("pr_c2", "pr_c3"), ("pr_c3", "pr_strom"), ("pr_c3", "pr_ohen"), ("pr_ohen", "pr_chyse"), ("pr_c3", "pr_vodopad")]
# Prastarý (sprite 216 × 146, levý horní roh) a portál – musí sedět s AncientJungle.kt
CREATURE_X0, CREATURE_Y0 = -10, 470
PORTAL = (246, 594)

GROUND = [c(0x131C0E), c(0x1A2612), c(0x223218), c(0x2C401C), c(0x384E22), c(0x46602A)]
MOSS = [c(0x26401A), c(0x345622), c(0x46702A), c(0x5C8A34)]
LITTER = [c(0x5A3A1A), c(0x7A5226), c(0x4A5A22), c(0x8A6A2A), c(0x3A2A14)]
STONE = [c(0x1C1E18), c(0x2A2E24), c(0x3C4232), c(0x505842), c(0x687254), c(0x848E6C)]
LEAF = [c(0x08160C), c(0x0E2414), c(0x16341C), c(0x204828), c(0x2E6034), c(0x427A3E), c(0x5E9650)]
VINE = [c(0x10261A), c(0x1C3E22), c(0x2E5A2C), c(0x4A7A3A)]
ROCK = [c(0x121412), c(0x1C201C), c(0x282E28), c(0x363E34), c(0x465042), c(0x5A6654)]
SANDSTONE = TP.SANDSTONE
LAPIS = TP.LAPIS
STRAW = [c(0x3E2E14), c(0x5E4620), c(0x806230), c(0xA6824A), c(0xC8A462)]
WOOD = [c(0x24160C), c(0x3C2616), c(0x5A3C22), c(0x7A5634)]
SANDP = [c(0x7A5A30), c(0xA27A44), c(0xC89C5C), c(0xE2BE7A)]
OUT = c(0x0C120A)
FLOWER = [c(0xE04A5A), c(0xF2C24A), c(0xF4F0E0), c(0xC86AD8), c(0xFF8A3A)]


def _h(x, y, s=0):
    return ((x * 73856093) ^ (y * 19349663) ^ (s * 83492791)) & 0xFFFF


def seg_dist(px, py, a, b):
    ax, ay = a; bx, by = b
    dx, dy = bx - ax, by - ay
    t = np.clip(((px - ax) * dx + (py - ay) * dy) / max(dx * dx + dy * dy, 1e-6), 0, 1)
    return np.hypot(px - (ax + t * dx), py - (ay + t * dy))


def poly_dist(px, py, pts):
    d = np.full(px.shape, 1e9)
    for a, b in zip(pts, pts[1:]):
        d = np.minimum(d, seg_dist(px, py, a, b))
    return d


# ════════════════════════════ díly ════════════════════════════
def jungle_tree(seed=0, w=64, h=96, lianas=True):
    """Pralesní strom: tmavší a hustší koruna než v lese (velké listy s leskem), kmen s kořenovými náběhy,
    z koruny visí liány s lístky."""
    old = FP.LEAF, FP.LEAF_DARK
    FP.LEAF, FP.LEAF_DARK = LEAF[1:], LEAF[:5]
    s = FP.big_tree(seed=seed, w=w, h=h)
    FP.LEAF, FP.LEAF_DARK = old
    if lianas:
        rng = np.random.default_rng(seed + 7)
        for k in range(int(rng.integers(3, 6))):
            x = int(rng.integers(6, w - 6)); y0 = int(rng.integers(26, 40)); L = int(rng.integers(14, 34))
            for y in range(y0, min(h - 8, y0 + L)):
                xx = x + int(round(math.sin(y * 0.3 + k) * 0.8))
                s.px(xx, y, VINE[1 + (y % 3 == 0)])
                if _h(xx, y, seed) % 5 == 0: s.px(xx + (1 if y % 2 else -1), y, VINE[3])
    return s


def kapok(seed=5):
    """Obří kapok (posvátný strom): široký kmen s deskovitými kořenovými náběhy, které se táhnou po zemi,
    vysoká rozložitá koruna, liány a epifyty (bromélie v rozsoších)."""
    w, h = 112, 136
    s = Spr(w, h)
    cx, base = w // 2, h - 8
    for y in range(40, base + 1):                                         # kmen
        hw = 8 + max(0, y - 90) // 5
        for x in range(cx - hw, cx + hw + 1):
            nx = (x - cx) / (hw + .5)
            k = 4 if nx < -0.55 else 3 if nx < -0.05 else 2 if nx < 0.5 else 1
            if (x * 5 + y // 5) % 9 == 0: k = max(0, k - 1)
            s.px(x, y, FP.BARK[k])
    roots = ((-1.0, -0.1, 44), (-0.7, 0.35, 34), (-0.25, 0.7, 26), (0.2, 0.75, 26), (0.65, 0.4, 34), (1.0, -0.05, 46))
    for (dx, dy, L) in roots:                                             # deskovité náběhy: tenká prkna po zemi
        for t in np.linspace(0, 1, 90):
            gx = cx + dx * (7 + L * t) + math.sin(t * 6 + dx * 3) * 1.5
            gy = base + dy * L * t * 0.35
            hgt = 18 * (1 - t) ** 1.8 + 1
            for y in range(int(gy - hgt), int(gy) + 1):
                k = 4 if y <= int(gy - hgt) + 1 else (3 if dx < 0 else 2) if y < gy - hgt * 0.4 else 1
                s.px(int(gx), y, FP.BARK[k])
            s.px(int(gx) + (1 if dx > 0 else -1), int(gy), FP.BARK[0])
    rng = np.random.default_rng(seed)
    clumps = []
    for i in range(26):
        a = rng.uniform(0, 2 * math.pi); r = rng.uniform(0, 1) ** 0.55
        clumps.append((cx + math.cos(a) * r * 50, 34 + math.sin(a) * r * 22, rng.uniform(9, 14)))
    clumps.sort(key=lambda q: q[1])
    blobs(s, [(cx + dx, 52, 7) for dx in (-40, -26, -12, 4, 18, 32, 44)], LEAF[:5], amb=0.12)
    blobs(s, clumps, LEAF[1:], amb=0.2)
    for _ in range(160):
        x, y = int(rng.integers(4, w - 4)), int(rng.integers(6, 60))
        if s.opaque(x, y) and s.a[y, x, 1] > 90 and rng.random() < 0.55: s.px(x, y, LEAF[6])
    for k in range(7):                                                    # liány
        x = int(rng.integers(14, w - 14)); y0 = int(rng.integers(44, 56)); L = int(rng.integers(30, 70))
        for y in range(y0, min(base - 4, y0 + L)):
            s.px(x + int(round(math.sin(y * 0.25 + k) * 1.2)), y, VINE[1 + (y % 4 == 0)])
    for (bx, by) in ((cx - 8, 62), (cx + 7, 70)):                         # bromélie v rozsoše
        for dx in range(-3, 4):
            s.px(bx + dx, by - abs(dx) // 2, VINE[3] if dx % 2 else VINE[2])
        s.px(bx, by - 2, FLOWER[0]); s.px(bx, by - 3, FLOWER[4])
    return selout(s, 0.55, 0.85)


def temple():
    """Stupňovitý chrám 112 × 100: pět teras z pískovce s modrými glyfy na hranách, uprostřed schodiště,
    nahoře svatyňka s tmavým vchodem a malovaným vlysem; na terasách mech a kapradí, z rohu visí liána."""
    w, hh = 112, 100
    s = Spr(w, hh)
    levels = 5
    for i in range(levels):
        y1 = hh - 2 - i * 14; y0 = y1 - 13
        x0 = 4 + i * 9; x1 = w - 5 - i * 9
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                face = y > y0 + 3
                k = (4 if y == y0 else 3) if not face else (3 if x < x0 + 3 else 2 if (x - x0) % 16 else 1)
                if face and (y - y0) % 5 == 0: k = max(0, k - 1)          # spáry kvádrů
                if face and (x + (y // 5) * 7) % 16 == 0: k = max(0, k - 1)
                s.px(x, y, SANDSTONE[k + 1] if k < 4 else SANDSTONE[5])
        for x in range(x0 + 3, x1 - 2, 6):                                # glyfy na hraně terasy
            s.px(x, y0 + 6, LAPIS[2]); s.px(x + 1, y0 + 6, LAPIS[3]); s.px(x, y0 + 7, LAPIS[1])
        for x in range(x0, x1 + 1):                                       # mech na terasách
            if _h(x, y0, i) % 3 == 0: s.px(x, y0, MOSS[2 + (_h(x, i) % 2)])
            if _h(x, y0, i + 9) % 7 == 0: s.px(x, y0 + 1, MOSS[1])
    sx0, sx1 = w // 2 - 11, w // 2 + 11                                   # schodiště
    for y in range(28, hh - 1):
        for x in range(sx0, sx1 + 1):
            step = (y - 28) % 4
            k = 5 if step == 0 else 4 if step == 1 else 3
            if x in (sx0, sx1): k = 2
            s.px(x, y, SANDSTONE[k])
    for x in (sx0 - 1, sx1 + 1):
        for y in range(28, hh - 1): s.px(x, y, SANDSTONE[1])
    tx0, tx1, ty0, ty1 = w // 2 - 16, w // 2 + 16, 2, 28                   # svatyňka
    for y in range(ty0, ty1 + 1):
        for x in range(tx0, tx1 + 1):
            k = 4 if y < ty0 + 4 else 3 if x < tx0 + 4 else 2
            s.px(x, y, SANDSTONE[k])
    for x in range(tx0, tx1 + 1):                                         # malovaný vlys
        s.px(x, ty0 + 6, LAPIS[1] if x % 4 else c(0xB83A2A)); s.px(x, ty0 + 7, LAPIS[2] if x % 4 else c(0xE06A3A))
    for y in range(ty0 + 12, ty1 + 1):                                    # vchod
        for x in range(w // 2 - 6, w // 2 + 7):
            if y > ty0 + 12 + abs(x - w // 2) * 0.0:
                s.px(x, y, c(0x0C0808) if y > ty0 + 14 else c(0x241612))
    for y in range(6, 60):                                                # liána z rohu
        s.px(tx1 + 3 + int(math.sin(y * 0.3) * 1.2), y, VINE[1 + (y % 3 == 0)])
    outline(s, OUT)
    return s


def stele():
    """Stojící stéla 22 × 50: pískovec, nahoře zaoblená, modré glyfy a vyrytá postava s korunou, mech na vrchu."""
    s = Spr(22, 50)
    for y in range(2, 46):
        for x in range(3, 19):
            if y < 6 and ((x - 11) / 8) ** 2 + ((y - 6) / 4) ** 2 > 1: continue
            k = 4 if x < 6 else 3 if x < 13 else 2
            s.px(x, y, SANDSTONE[k])
    for y in range(10, 40, 4):
        for x in range(6, 16, 3):
            if _h(x, y, 3) % 3: s.px(x, y, LAPIS[2]); s.px(x, y + 1, LAPIS[1])
    for (x, y) in ((10, 14), (11, 13), (12, 14), (11, 15), (11, 16), (10, 17), (12, 17)):   # postava s korunou
        s.px(x, y, SANDSTONE[0])
    s.rect(1, 44, 20, 48, SANDSTONE[1]); s.hline(1, 20, 44, SANDSTONE[3])
    for x in range(4, 18):
        if _h(x, 2) % 2: s.px(x, 3 + (x % 3 == 0), MOSS[2])
    outline(s, OUT)
    return s


def pillar(h=46):
    p = TP.temple_pillar(False, h)
    for y in range(h):                                                    # liána a mech
        for x in range(p.w):
            if p.a[y, x, 3] and _h(x, y, 4) % 11 == 0 and y < 20: p.px(x, y, MOSS[2])
    for y in range(3, 30): p.px(4 + int(math.sin(y * 0.4) * 1.0), y, VINE[2])
    return p


def hut():
    """Chýše 44 × 40: kulatá stěna z tyček, kuželová doškovitá střecha, tmavý vchod se závěsem z korálků."""
    s = Spr(44, 40)
    cx = 22
    for y in range(20, 38):                                               # stěna
        for x in range(5, 39):
            nx = (x - cx) / 17
            k = 3 if nx < -0.4 else 2 if nx < 0.3 else 1
            if x % 3 == 0: k = max(0, k - 1)
            s.px(x, y, WOOD[k])
    for y in range(24, 38):                                               # vchod
        for x in range(cx - 4, cx + 5):
            s.px(x, y, c(0x0A0604) if y > 26 else WOOD[0])
    for x in range(cx - 4, cx + 5, 2):
        for y in range(24, 31, 2): s.px(x, y, FLOWER[x % 3])
    for y in range(2, 24):                                                # střecha
        half = 3 + (y - 2) * 0.95
        for x in range(int(cx - half), int(cx + half) + 1):
            nx = (x - cx) / max(half, 1)
            k = 4 if nx < -0.5 else 3 if nx < 0 else 2 if nx < 0.5 else 1
            if (x + y * 2) % 5 == 0: k = max(0, k - 1)
            s.px(x, y, STRAW[k])
    for x in range(int(cx - 24), int(cx + 25)):
        s.px(x, 23, STRAW[1]); s.px(x, 24, STRAW[0] if x % 2 else STRAW[1])
    outline(s, OUT)
    return s


def fire_pit():
    s = Spr(20, 12)
    for k in range(10):
        a = k / 10 * 2 * math.pi
        x, y = 10 + math.cos(a) * 7, 6 + math.sin(a) * 3.4
        s.ellipse(x, y, 2, 1.5, ROCK[3 if math.sin(a) < 0 else 2])
    s.ellipse(10, 6, 4.5, 2, c(0x2A140A))
    for (x, y, col) in ((9, 5, c(0xFF8A2A)), (10, 6, c(0xFFC84A)), (11, 5, c(0xE05A1A)), (8, 6, c(0xB03A10)), (12, 7, c(0xFF8A2A))):
        s.px(x, y, col)
    outline(s, OUT)
    return s


def offering_mat():
    """Rohož s obětinami: miska s ovocem, květy, kadidlo – lidé tu byli před chvílí."""
    s = Spr(30, 14)
    for y in range(4, 13):
        for x in range(2, 28):
            s.px(x, y, STRAW[3 if (x + y) % 4 < 2 else 2])
    s.ellipse(9, 6, 5, 2.5, WOOD[2]); s.ellipse(9, 5, 4, 1.5, WOOD[3])
    for (x, y, col) in ((7, 4, FLOWER[4]), (9, 3, FLOWER[0]), (11, 4, c(0x8A4AA8)), (8, 3, c(0x6AA040))):
        s.px(x, y, col); s.px(x + 1, y, col)
    for (x, y) in ((18, 6), (21, 8), (24, 5), (16, 10)):
        s.px(x, y, FLOWER[_h(x, y) % 5]); s.px(x + 1, y, FLOWER[2])
    s.rect(24, 9, 25, 11, ROCK[4]); s.px(24, 8, c(0xFFC84A))
    outline(s, OUT)
    return s


def palm(seed=0, h=70):
    """Palma: tenký prohnutý kmen s prstenci, koruna z 8 dlouhých obloukovitých listů s lístky, trs plodů."""
    w = 64
    s = Spr(w, h)
    rng = np.random.default_rng(seed)
    bend = rng.uniform(-8, 8)
    pts = [(w / 2 + bend * (1 - (y / h)) ** 2 * 0 + bend * math.sin((h - y) / h * 1.2) * 0.6, y) for y in range(18, h - 2)]
    for (x, y) in pts:
        for dx in range(-2, 3):
            k = 4 if dx < -1 else 3 if dx < 1 else 2
            if int(y) % 4 == 0: k = max(0, k - 2)
            s.px(int(x + dx), int(y), FP.BARK[k])
    tx, ty = pts[0]
    for k in range(9):
        a = -math.pi + k / 8 * math.pi + rng.uniform(-0.15, 0.15)
        L = rng.uniform(20, 28)
        for i in range(int(L)):
            t = i / L
            x = tx + math.cos(a) * i
            y = ty - 6 + math.sin(a) * i * 0.55 + (t ** 2) * 14
            s.px(int(x), int(y), LEAF[4 if math.cos(a) < 0 else 3])
            for side in (-1, 1):                                          # lístky
                ln = 4 * (1 - t) + 1
                for j in range(1, int(ln)):
                    s.px(int(x + side * 0.3 * j), int(y + j * 0.9), LEAF[5 if side < 0 else 2])
    for (dx, dy) in ((-2, 2), (1, 3), (3, 1), (-1, 4)):
        s.px(int(tx + dx), int(ty + dy), c(0x8A5A1A)); s.px(int(tx + dx + 1), int(ty + dy), c(0xB8862A))
    return selout(s, 0.5, 0.85)


def menhir(seed=0, h=18):
    s = Spr(10, h)
    for y in range(1, h - 1):
        hw = 3.6 - abs(y - h * 0.55) * 0.08
        for x in range(int(5 - hw), int(5 + hw) + 1):
            k = 4 if x < 4 else 3 if x < 6 else 2
            s.px(x, y, ROCK[k])
    s.px(5, h // 2, LAPIS[2]); s.px(5, h // 2 + 1, LAPIS[1]); s.px(4, h // 2 - 2, LAPIS[3])
    for x in range(2, 9):
        if _h(x, seed) % 2: s.px(x, 1 + (x % 2), MOSS[2])
    outline(s, OUT)
    return s


def rock_door():
    """Skála 76 × 58 s otevřenými dveřmi: pískovcový rám s glyfy, uvnitř tma (dnes Zapečetěná komora)."""
    s = Spr(76, 58)
    blobs(s, [(18, 34, 16), (32, 22, 18), (48, 18, 18), (62, 32, 14), (36, 42, 20), (54, 44, 14)], ROCK[1:], amb=0.22)
    for y in range(s.h):
        for x in range(s.w):
            if s.opaque(x, y):
                if _h(x, y, 21) % 9 == 0: s.px(x, y, ROCK[1])                       # pukliny
                elif y < 26 and _h(x // 2, y // 2, 22) % 3 == 0 and s.a[y, x, 1] > 50: s.px(x, y, MOSS[1 + (_h(x, y) % 2)])
    for y in range(18, 56):
        for x in range(28, 49):
            s.px(x, y, SANDSTONE[3 if x < 31 else 2] if (x < 31 or x > 45 or y < 21) else c(0x070505))
    for y in range(22, 54, 4):
        s.px(29, y, LAPIS[2]); s.px(47, y, LAPIS[2])
    for x in range(28, 49): s.px(x, 18, SANDSTONE[5]); s.px(x, 19, SANDSTONE[4])
    for y in range(4, 40):
        s.px(10 + int(math.sin(y * 0.3) * 1.2), y, VINE[2]); s.px(64 + int(math.cos(y * 0.25) * 1.2), y + 6, VINE[1])
    outline(s, OUT)
    return s


def bush(seed=0, w=26, h=18, flowers=True):
    s = Spr(w, h)
    rng = np.random.default_rng(seed)
    cl = [(w / 2 + rng.uniform(-w * 0.3, w * 0.3), h * 0.55 + rng.uniform(-h * 0.2, h * 0.2), rng.uniform(4, 7)) for _ in range(7)]
    blobs(s, cl, LEAF[2:], amb=0.2)
    if flowers:
        for _ in range(6):
            x, y = int(rng.integers(2, w - 2)), int(rng.integers(2, h - 3))
            if s.opaque(x, y): s.px(x, y, FLOWER[int(rng.integers(0, 5))])
    return selout(s, 0.5, 0.85)


def big_leaf_plant(seed=0):
    """Rostlina s obřími listy (jako kolokázie): pár velkých srdčitých listů na stopkách."""
    s = Spr(30, 24)
    rng = np.random.default_rng(seed)
    for k in range(4):
        a = -0.9 + k * 0.6 + rng.uniform(-0.1, 0.1)
        bx, by = 15 + math.sin(a) * 9, 14 - math.cos(a) * 7
        s.line(15, 22, bx, by + 2, VINE[2])
        for y in range(-5, 6):
            for x in range(-6, 7):
                if (x / 6.2) ** 2 + (y / 5) ** 2 <= 1:
                    k_ = 5 if (x < -1 and y < 0) else 4 if x < 2 else 3
                    if x == 0: k_ = 2
                    s.px(bx + x, by + y, LEAF[k_])
    return selout(s, 0.5, 0.85)


# ════════════════════════════ mapa ════════════════════════════
sc = Scene(W, H, 0, NODES, EDGES)
img, block = sc.img, sc.block
ys, xs = np.mgrid[0:H, 0:W]

# půda pralesa: hlína, mech, spadané listí, kořínky
for y in range(H):
    for x in range(W):
        h = _h(x, y)
        m = math.sin(x * 0.07 + y * 0.045) + math.sin(x * 0.035 - y * 0.09 + 2) + math.sin((x + y) * 0.06 + 1)
        k = 2 if h % 5 < 3 else 1 if h % 5 == 3 else 3
        col = GROUND[k]
        if m > 1.6: col = MOSS[1 + (h % 3 == 0)]
        elif m > 1.1: col = MOSS[0] if h % 2 else GROUND[3]
        elif m < -1.6: col = GROUND[1]
        img[y, x, :3] = col[:3]
for y in range(1, H - 1, 2):
    for x in range(1, W - 2, 2):
        h = _h(x, y, 3)
        if h % 11 == 0:
            col = LITTER[h % 5]; img[y, x, :3] = col[:3]; img[y, x + 1, :3] = col[:3]

# kamenná cesta (dlážděná), odbočky ušlapané hlíny
ROAD = [(246, 604), (232, 556), (206, 490), (182, 452), (164, 414), (152, 352), (160, 262), (170, 176), (160, 104)]
TRAILS = [[(232, 556), (284, 532)], [(232, 556), (226, 496)], [(232, 556), (170, 614), (120, 618)], [(164, 430), (104, 462)],
          [(152, 352), (78, 330)], [(152, 352), (212, 360), (250, 344)], [(170, 176), (226, 226)], [(170, 176), (128, 150), (84, 136)]]
dr = poly_dist(xs + 0.5, ys + 0.5, ROAD)
for y, x in zip(*np.nonzero(dr < 10)):
    d = dr[y, x]
    gx, gy = (x + (y // 6) % 2 * 4) // 8, y // 6                          # dlaždice v řadách
    edge = (x + (y // 6) % 2 * 4) % 8 == 0 or y % 6 == 0
    if d > 8.5 and _h(x, y, 5) % 3: continue                              # rozbitý okraj
    k = 3 + (_h(gx, gy, 1) % 3 == 0) - (d > 7)
    col = STONE[k] if not edge else (MOSS[1] if _h(x, y, 2) % 3 == 0 else STONE[1])
    img[y, x, :3] = col[:3]
for tr in TRAILS:
    dt = poly_dist(xs + 0.5, ys + 0.5, tr)
    for y, x in zip(*np.nonzero((dt < 5) & (dr >= 9))):
        if dt[y, x] > 4 and _h(x, y, 6) % 2: continue
        img[y, x, :3] = (GROUND[4] if _h(x, y, 7) % 4 else GROUND[3])[:3]

# skalní stěna nahoře s vodopádem a tůní
CLIFF = 52
for y in range(0, CLIFF + 6):
    for x in range(W):
        edge = CLIFF + int(3 * math.sin(x * 0.12) + 2 * math.sin(x * 0.31))
        if y > edge: continue
        k = 4 if (x // 9 + y // 7) % 3 == 0 else 3 if y < edge - 3 else 2
        if (x * 7 + y * 3) % 23 == 0: k = 1
        if y >= edge - 1: k = 1
        img[y, x, :3] = ROCK[k][:3]
        block[y, x] = True
rng = np.random.default_rng(3)
for k in range(46):                                                       # liány a mech přes skálu
    x = int(rng.integers(0, W)); y0 = int(rng.integers(0, 20)); L = int(rng.integers(12, 46))
    for y in range(y0, min(CLIFF + 2, y0 + L)):
        xx = x + int(round(math.sin(y * 0.25 + k) * 1.2))
        if 0 <= xx < W: img[y, xx, :3] = VINE[1 + (y % 3 == 0) + (y % 7 == 0)][:3]
pool = (((xs - 160) / 36.0) ** 2 + ((ys - 74) / 15.0) ** 2) <= 1
fall = (xs >= 147) & (xs <= 173) & (ys < 70)
WP.water(img, pool, 40)
for y in range(0, 72):                                                    # vodopád: svislé pruhy, pěna dole
    for x in range(147, 174):
        k = 5 if (x + y // 2 + (y * 3) // 7) % 6 < 2 else 4 if (x * 3 + y) % 5 else 3
        col = WP.WATER[k]
        if y > 62: col = c(0xDCEFF0) if (x + y) % 3 else WP.WATER[5]
        img[y, x, :3] = col[:3]
for a in np.linspace(0, 2 * math.pi, 60):                                 # pěna na hladině
    x, y = int(160 + math.cos(a) * 14), int(70 + math.sin(a) * 4)
    if 0 <= y < H: img[y, x, :3] = (0xDC, 0xEF, 0xF0)
block |= pool | fall

# řeka napříč (dnes Prašná rokle) s kamenným mostem
top = 392 + 6 * np.sin(xs * 0.05) + 3 * np.sin(xs * 0.13 + 1)
bot = 436 + 5 * np.sin(xs * 0.06 + 2) + 3 * np.sin(xs * 0.17)
river = (ys >= top) & (ys <= bot)
WP.water(img, river, 380)
bank = (~river) & ((np.abs(ys - top) < 3) | (np.abs(ys - bot) < 3))
for y, x in zip(*np.nonzero(bank)):
    img[y, x, :3] = (MOSS[2] if _h(x, y) % 3 else GROUND[4])[:3]
block |= river
BR0, BR1 = 150, 180                                                       # most: kamenné desky, nízké zídky, stín na vodě
for y in range(384, 446):
    for x in range(BR1 + 1, BR1 + 6):
        if river[y, x]: img[y, x, :3] = (np.array(img[y, x, :3]) * 0.55).astype(np.uint8)
    for x in range(BR0, BR1 + 1):
        if x <= BR0 + 2 or x >= BR1 - 2:                                  # zídky
            k = 5 if x == BR0 else 4 if x <= BR0 + 2 else 1 if x == BR1 else 2
            if (y - 384) % 9 == 0: k = 1
            col = SANDSTONE[k]
        else:
            row = (y - 384) // 6
            joint = (y - 384) % 6 == 0 or (x + row * 5) % 13 == 0
            col = SANDSTONE[1] if joint else SANDSTONE[4 if (x < BR0 + 8) else 3]
            if not joint and _h(x, y, 31) % 17 == 0: col = MOSS[2]
        img[y, x, :3] = col[:3]; block[y, x] = x <= BR0 + 2 or x >= BR1 - 2
for x in range(BR0, BR1 + 1):
    img[446, x, :3] = SANDSTONE[0][:3]; img[447, x, :3] = OUT[:3]
    for y in range(448, 452):
        if river[y, x]: img[y, x, :3] = (np.array(img[y, x, :3]) * 0.6).astype(np.uint8)

# kruh menhirů s pískem (portál zpátky) – písek z budoucí pouště prosakuje do pralesa
px_, py_ = PORTAL
sand = (((xs - px_) / 20.0) ** 2 + ((ys - py_) / 11.0) ** 2) <= 1
for y, x in zip(*np.nonzero(sand)):
    d = math.hypot((x - px_) / 20.0, (y - py_) / 11.0)
    k = 3 if d < 0.5 else 2 if d < 0.85 else 1
    if (x + y) % 5 == 0: k = max(0, k - 1)
    img[y, x, :3] = SANDP[k][:3]

# ── sprity ──
P = sc.place
for (x, y, s_, w_, h_) in ((14, 150, 11, 56, 100), (296, 154, 12, 60, 104), (18, 262, 13, 62, 96), (304, 300, 14, 56, 96),
                           (10, 380, 15, 58, 92), (310, 470, 16, 60, 100), (300, 640, 17, 64, 100), (40, 470, 18, 54, 88),
                           (16, 640, 19, 52, 84), (296, 380, 20, 52, 88)):
    P(jungle_tree(s_, w_, h_), x, y, foot=(16, 8))
P(kapok(), 236, 214, foot=(30, 12))
tp = temple(); P(tp, 248, 336, foot=(108, 70))
P(pillar(), 200, 356, foot=(12, 5)); P(pillar(), 298, 356, foot=(12, 5))
P(stele(), 60, 324, foot=(18, 6))
P(hut(), 70, 128, foot=(38, 14))
P(fire_pit(), 126, 142, collide=False, shadow=False)
P(offering_mat(), 104, 158, collide=False, shadow=False)
P(rock_door(), 292, 520, foot=(60, 30))
for k, a in enumerate(np.linspace(0, 2 * math.pi, 7)[:-1]):
    P(menhir(k, 16 + (k % 2) * 4), int(px_ + math.cos(a) * 26), int(py_ + math.sin(a) * 14 + 4), foot=(6, 3))
for (x, y, sd) in ((40, 210, 1), (120, 300, 2), (200, 290, 3), (98, 250, 4), (20, 440, 5), (250, 470, 6), (300, 600, 7),
                   (120, 470, 8), (60, 360, 9), (230, 150, 10), (40, 100, 11), (280, 110, 12)):
    P(bush(sd), x, y, foot=(14, 5))
for (x, y, sd) in ((140, 230, 1), (196, 470, 2), (86, 196, 3), (282, 430, 4), (24, 610, 5), (190, 630, 6)):
    P(big_leaf_plant(sd), x, y, foot=(12, 4))
for (x, y, sd) in ((112, 200, 1), (60, 420, 2), (286, 470, 3), (200, 630, 4), (290, 630, 5), (96, 380, 6), (210, 120, 7)):
    P(FP.fern(sd, 34, 22), x, y, collide=False)
for (x, y) in ((128, 400), (200, 398), (90, 430), (238, 432)):            # lekníny a rákos u mostu
    P(WP.lily_pad(int(x), 5), x, y, collide=False, shadow=False)
for (x, y) in ((136, 392), (192, 392), (60, 396), (260, 400)):
    P(WP.reeds(int(y)), x, y, collide=False, shadow=False)

# palmy
for (x, y, sd) in ((44, 300, 1), (282, 250, 2), (118, 116, 3), (232, 440, 4), (268, 140, 6)):
    P(palm(sd, 64 + sd * 2), x, y, foot=(6, 4))
# hustý podrost: kapradí, keře, velké listy – všude, kde není cesta, voda, uzel ani stavba
free = (dr > 15) & ~river & ~pool & ~block
for tr in TRAILS:
    free &= poly_dist(xs + 0.5, ys + 0.5, tr) > 9
for (nx, ny) in NODES.values():
    free &= np.hypot(xs - nx, ys - ny) > 16
free &= ~sand
for (ex, ey, erx, ery) in ((96, 146, 52, 30), (160, 84, 56, 30), (250, 352, 66, 26), (70, 334, 28, 16), (164, 452, 40, 14),
                           (164, 378, 40, 12), (284, 540, 30, 14), (246, 600, 44, 26)):
    free &= (((xs - ex) / erx) ** 2 + ((ys - ey) / ery) ** 2) > 1      # mýtiny u míst
lay0 = (((xs - (CREATURE_X0 + 112)) / 118.0) ** 2 + ((ys - (CREATURE_Y0 + 96)) / 44.0) ** 2) <= 1
free &= ~lay0
rng2 = np.random.default_rng(77)
cnt = 0
for gy in range(70, H - 4, 13):
    for gx in range(4, W - 4, 15):
        x = gx + int(rng2.integers(-5, 6)); y = gy + int(rng2.integers(-4, 5))
        if not (0 <= x < W and 0 <= y < H) or not free[y, x]: continue
        r = rng2.random()
        if r < 0.3: P(FP.fern(int(rng2.integers(0, 999)), 30, 20), x, y, collide=False)
        elif r < 0.48: P(bush(int(rng2.integers(0, 999)), 22, 16, flowers=rng2.random() < 0.5), x, y, foot=(10, 4))
        elif r < 0.6: P(big_leaf_plant(int(rng2.integers(0, 999))), x, y, foot=(8, 3))
        else: continue
        cnt += 1
for y in range(60, H):                                                    # drobné kvítí v trávě
    for x in range(W):
        if free[y, x] and _h(x, y, 40) % 97 == 0:
            img[y, x, :3] = FLOWER[_h(x, y, 41) % 5][:3]
            if y + 1 < H: img[y + 1, x, :3] = VINE[2][:3]
for (x, y, sd) in ((0, 120, 30), (0, 330, 31), (0, 520, 32), (W, 230, 33), (W, 420, 34), (W, 560, 35)):   # převis korun z okrajů
    P(jungle_tree(sd, 48, 60, lianas=True), x, y - 20, collide=False, shadow=False)

# Prastarý: ležení (zválené kapradí a mech) a blokace chůze tam, kde leží; sprite kreslí hra
cx0, cy0 = CREATURE_X0, CREATURE_Y0
lay = (((xs - (cx0 + 112)) / 114.0) ** 2 + ((ys - (cy0 + 100)) / 32.0) ** 2) <= 1
for y, x in zip(*np.nonzero(lay)):
    img[y, x, :3] = (MOSS[0] if _h(x, y, 9) % 3 else GROUND[1])[:3]
body = (((xs - (cx0 + 128)) / 78.0) ** 2 + ((ys - (cy0 + 76)) / 32.0) ** 2) <= 1
head = (((xs - (cx0 + 50)) / 42.0) ** 2 + ((ys - (cy0 + 102)) / 14.0) ** 2) <= 1
block |= body | head
# celá silueta spritu (všechny snímky, +2 px), ať hráč nevleze na hřbet ani na ocas
from PIL import Image as _Im
_sh = np.asarray(_Im.open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../app/src/main/res/drawable-nodpi/prastary_sheet.png")).convert("RGBA"))[:, :, 3] > 0
_sw = _sh.shape[1] // 24
_sil = np.zeros_like(_sh[:, :_sw])
for _f in range(24): _sil |= _sh[:, _f * _sw:(_f + 1) * _sw]
for _ in range(2): _sil = _sil | np.roll(_sil, 1, 0) | np.roll(_sil, -1, 0) | np.roll(_sil, 1, 1) | np.roll(_sil, -1, 1)
for _y, _x in zip(*np.nonzero(_sil)):
    if 0 <= cy0 + _y < H and 0 <= cx0 + _x < W: block[cy0 + _y, cx0 + _x] = True

sc.shadows(np.ones((H, W)), k=0.5)
sc.draw_sprites()
# světlo: skvrny slunce skrz koruny (teplé), oheň, vodopád; prales je jinak v šeru
warm = [(160, 74, 50, 26, 0.85), (246, 600, 34, 20, 0.6), (100, 560, 70, 40, 0.6), (250, 300, 44, 40, 0.5), (164, 414, 30, 30, 0.5)]
rng3 = np.random.default_rng(12)
for _ in range(46):                                                       # skvrny slunce skrz koruny
    warm.append((int(rng3.integers(10, W - 10)), int(rng3.integers(70, H - 10)), int(rng3.integers(5, 12)), int(rng3.integers(3, 7)), float(rng3.uniform(0.5, 0.9))))
sc.light(warm=warm, ember=[(126, 142, 16, 10, 0.9)], cold=[(160, 40, 24, 50, 0.4)], dark_k=0.32, warm_k=0.26, cold_k=0.18)
bad = sc.export("ancient_jungle", "gen_jungle.py")
sys.exit(1 if bad else 0)
