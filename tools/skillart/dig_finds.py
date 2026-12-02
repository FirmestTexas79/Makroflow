"""
Nálezy z Písečné hrobky (docs/adr/0123) – 40 ikon 24 × 24 v objemovém stylu (iconkit): zkameněliny jako kamenné
plotny s vyrytým otiskem, kosti, mince a pečeti, destičky a svitky, pohřební výbava a sedm částí Prastarého.
Náhled: python tools/skillart/dig_finds.py → tools/skillart/dig_finds_preview.png
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from iconkit import Icon, R, sheet  # noqa: E402
import dig_art  # noqa: E402,F401  (rampy hrobky)

N = 24
WHITE = (0xFF, 0xFF, 0xFF)


def I():
    return Icon(N, N)


def edges(m):
    """Vnitřní horní/levá hrana masky a vnější spodní/pravá hrana."""
    up = np.zeros_like(m); up[1:] = m[:-1]
    lf = np.zeros_like(m); lf[:, 1:] = m[:, :-1]
    dn = np.zeros_like(m); dn[:-1] = m[1:]
    rt = np.zeros_like(m); rt[:, :-1] = m[:, 1:]
    inner_tl = m & (~up | ~lf)
    outer_br = ~m & (up | lf)
    inner_br = m & (~dn | ~rt)
    return inner_tl, outer_br, inner_br


def engrave(ic, m, depth=2):
    """Vyrytý otisk: uvnitř tmavší, horní/levá hrana ve stínu, spodní/pravý okraj kolem nasvícený."""
    m = m & ic.a
    tl, br, _ = edges(m)
    for y, x in zip(*np.nonzero(m)): ic.shade_px(x, y, -depth)
    for y, x in zip(*np.nonzero(tl)): ic.shade_px(x, y, -1)
    for y, x in zip(*np.nonzero(br & ic.a)): ic.shade_px(x, y, 1)


def emboss(ic, m, h=1):
    """Reliéf: světlejší, horní/levá hrana nasvícená, spodní/pravá ve stínu."""
    m = m & ic.a
    tl, _, ibr = edges(m)
    for y, x in zip(*np.nonzero(m)): ic.shade_px(x, y, h)
    for y, x in zip(*np.nonzero(tl)): ic.shade_px(x, y, 1)
    for y, x in zip(*np.nonzero(ibr)): ic.shade_px(x, y, -2)


def slab(ic, ramp="fossil", seed=0, cx=12.0, cy=12.6, rx=10.4, ry=9.4):
    """Nepravidelná kamenná plotna (podklad otisků) s hranou a pár skvrnami."""
    rng = np.random.default_rng(seed)
    pts = []
    for k in range(11):
        a = k / 11 * 2 * math.pi
        r = 1 + rng.uniform(-0.09, 0.06)
        pts.append((cx + math.cos(a) * rx * r, cy + math.sin(a) * ry * r))
    top = ic.poly(pts)
    side = ic.poly([(x, y + 1.6) for x, y in pts]) & ~top
    ic.part(side, ramp, "flat", bias=-0.45)                                     # tloušťka plotny
    ic.part(top, ramp, "dome", ambient=0.42)
    for _ in range(7):
        x, y = int(rng.integers(4, 20)), int(rng.integers(5, 20))
        if ic.a[y, x]: ic.shade_px(x, y, int(rng.choice([-1, 1])))
    return top


def tube(ic, x0, y0, x1, y1, w, ramp, **kw):
    return ic.part(ic.line(x0, y0, x1, y1, w), ramp, "tube", axis=(x0, y0, x1, y1), **kw)


# ═════════ ZKAMENĚLINY ═════════
def light_print(ic, m, up=2, ramp="fossil"):
    """Zkamenělina světlejší než okolní kámen (otisk vyplněný minerálem), se stínem vpravo dole."""
    m = m & ic.a
    tl, br, ibr = edges(m)
    rm = R[ramp]
    for y, x in zip(*np.nonzero(m)): ic.px(x, y, rm[3])
    for y, x in zip(*np.nonzero(tl)): ic.px(x, y, rm[4])
    for y, x in zip(*np.nonzero(ibr & ~tl)): ic.px(x, y, rm[2])
    for y, x in zip(*np.nonzero(br & ic.a)): ic.shade_px(x, y, -2)


def leaf_print():
    ic = I(); slab(ic, "slate", seed=1)
    leaf = ic.poly([(5.0, 18.0), (8.0, 10.0), (13.0, 5.6), (18.6, 5.0), (17.6, 10.6), (12.4, 16.0)])
    for y, x in zip(*np.nonzero(leaf & ic.a)): ic.px(x, y, R["olive"][3] if (x + y) % 3 else R["olive"][2])
    _, br, _ = edges(leaf)
    for y, x in zip(*np.nonzero(br & ic.a)): ic.shade_px(x, y, -2)
    for y, x in zip(*np.nonzero(ic.line(5.4, 18.4, 17.0, 6.6, 1.0) & leaf)): ic.px(x, y, R["olive"][1])     # střední žilka
    for t in (0.3, 0.5, 0.7):
        x, y = 5.4 + (17.0 - 5.4) * t, 18.4 + (6.6 - 18.4) * t
        for yy, xx in zip(*np.nonzero((ic.line(x, y, x - 2.4, y - 3.2, 0.8) | ic.line(x, y, x + 3.2, y + 1.6, 0.8)) & leaf)): ic.px(xx, yy, R["olive"][1])
    ic.px(13, 7, R["olive"][4]); ic.px(14, 6, R["olive"][4])
    return ic.finish()


def shell():
    ic = I()
    fan = ic.poly([(12.0, 20.4), (2.6, 9.4), (4.4, 5.0), (9.0, 2.6), (15.0, 2.6), (19.6, 5.0), (21.4, 9.4)])
    ic.part(fan, "fossil", "dome", ambient=0.4)
    for k in range(-4, 5):                                                       # žebra mušle
        a = math.radians(-90 + k * 17)
        ic.part(ic.line(12.0, 19.0, 12.0 + math.cos(a) * 10.4, 19.0 + math.sin(a) * 15.6, 1.1) & fan, "fossil", "tube",
                axis=(12.0, 19.0, 12.0 + math.cos(a) * 10.4, 19.0 + math.sin(a) * 15.6), bias=0.08)
    ic.part(ic.poly([(9.0, 18.6), (15.0, 18.6), (14.0, 22.0), (10.0, 22.0)]), "fossil", "dome", bias=-0.05)   # zámek
    return ic.finish()


def ammonite():
    ic = I()
    ic.part(ic.ellipse(12.0, 12.0, 10.2, 10.0), "terracotta", "dome", ambient=0.34)
    # spirála jako vyrytá rýha
    pts = []
    for k in range(180):
        t = k / 180 * 3.2 * math.pi
        r = 9.6 * math.exp(-0.22 * t)
        pts.append((12.0 + math.cos(t) * r, 12.0 + math.sin(t) * r))
    m = np.zeros((N, N), bool)
    for x, y in pts:
        if 0 <= int(y) < N and 0 <= int(x) < N: m[int(y), int(x)] = True
    engrave(ic, m, 2)
    for k in range(0, 160, 9):                                                   # žebra mezi závity
        t = k / 180 * 3.2 * math.pi; r = 9.6 * math.exp(-0.22 * t)
        x, y = 12.0 + math.cos(t) * (r - 1.6), 12.0 + math.sin(t) * (r - 1.6)
        ic.shade_px(int(x), int(y), 1)
    ic.px(12, 12, R["terracotta"][1])
    return ic.finish()


def claw_print():
    ic = I(); slab(ic, "clay", seed=3)
    pad = ic.ellipse(12.0, 15.6, 3.4, 2.8)
    toes = ic.line(11.0, 13.4, 6.4, 6.6, 2.0) | ic.line(12.4, 12.8, 13.2, 4.8, 2.0) | ic.line(13.6, 13.6, 18.2, 7.2, 2.0)
    engrave(ic, pad | toes, 2)
    for (x, y) in ((6, 5), (13, 3), (19, 6)): engrave(ic, ic.ellipse(x + 0.5, y + 0.5, 0.8, 0.8), 3)
    return ic.finish()


def trilobite():
    ic = I()
    body = ic.ellipse(12.0, 12.6, 7.4, 10.0)
    ic.part(body, "slate", "dome", ambient=0.38)
    ic.part(ic.ellipse(12.0, 6.0, 7.4, 4.2) & body, "slate", "dome", bias=0.08)          # hlavový štít
    ic.part(ic.ellipse(12.0, 13.0, 2.4, 8.4) & body, "slate", "vtube", bias=0.1)        # středový lalok
    for y in range(9, 22, 2):
        for x in range(5, 20):
            if ic.a[y, x] and abs(x - 12) > 2: ic.shade_px(x, y, -1)                    # články
    for (x, y) in ((9, 5), (15, 5)): ic.px(x, y, R["slate"][0]); ic.px(x, y - 1, R["slate"][4])   # oči
    return ic.finish()


def fish_print():
    ic = I(); slab(ic, "slate", seed=5)
    body = ic.poly([(3.6, 12.6), (8.0, 8.4), (14.4, 8.0), (18.0, 11.0), (21.0, 8.0), (21.0, 17.0), (18.0, 14.0), (14.4, 17.0), (8.0, 16.6)])
    engrave(ic, body, 1)
    engrave(ic, ic.line(5.0, 12.6, 18.4, 12.4, 0.9), 1)                              # páteř
    for x in range(7, 18, 2): engrave(ic, ic.line(x, 9.4, x + 0.6, 15.6, 0.7), 1)    # žebra
    ic.px(6, 11, R["slate"][4])
    return ic.finish()


def raptor_egg():
    ic = I()
    ic.part(ic.ellipse(12.0, 12.8, 7.6, 10.0), "clay", "dome", ambient=0.32)
    rng = np.random.default_rng(28)
    for _ in range(14):
        x, y = int(rng.integers(6, 18)), int(rng.integers(4, 22))
        if ic.a[y, x]: ic.shade_px(x, y, -1)
    crack = [(7, 10), (8, 11), (9, 11), (10, 12), (11, 12), (12, 13), (13, 13), (14, 14), (15, 15)]
    for (x, y) in crack: ic.shade_px(x, y, -3)
    for (x, y) in crack: ic.shade_px(x, y + 1, 1)
    return ic.finish()


def sea_lily():
    ic = I(); slab(ic, "slate", seed=7)
    stem = ic.line(14.0, 21.0, 11.4, 13.0, 1.6)
    arms = np.zeros((N, N), bool)
    for a in range(-70, 71, 28):                                                 # pérovitá ramena
        r = math.radians(-90 + a)
        x1, y1 = 11.4 + math.cos(r) * 7.0, 12.4 + math.sin(r) * 7.4
        arms |= ic.line(11.4, 12.4, x1, y1, 1.2)
        for k in range(1, 4):
            px_, py_ = 11.4 + (x1 - 11.4) * k / 4, 12.4 + (y1 - 12.4) * k / 4
            arms |= ic.ellipse(px_ + 1.0, py_ + 0.4, 0.7, 0.7)
    light_print(ic, stem | arms, 3)
    for k in range(6): ic.px(int(14 - 3 * k / 6), int(20 - 7 * k / 6), R["fossil"][1])   # kolečka stonku
    return ic.finish()


def dragon_fossil():
    ic = I(); slab(ic, "slate", seed=9, cy=12.0)
    root = (5.0, 18.6)
    tips = [(19.6, 4.0), (21.0, 9.4), (20.6, 15.0), (16.0, 19.0)]
    mem = ic.poly([root] + tips)
    for y, x in zip(*np.nonzero(mem & ic.a)): ic.shade_px(x, y, -2)              # blána
    bones = np.zeros((N, N), bool)
    for tx, ty in tips: bones |= ic.line(root[0], root[1], tx, ty, 1.3)         # prstní kosti (světlé, vystouplé)
    light_print(ic, bones, 3, "bone")
    for i in range(len(tips) - 1):
        (ax, ay), (bx, by) = tips[i], tips[i + 1]
        for k in range(4): ic.shade_px(int(ax + (bx - ax) * k / 4 - 1.4), int(ay + (by - ay) * k / 4 + 0.6), -2)
    engrave(ic, ic.ellipse(5.0, 18.6, 1.8, 1.8), 2)
    return ic.finish()


# ═════════ KOSTI ═════════
def makro_tooth():
    ic = I()
    fang = ic.poly([(6.0, 4.0), (12.6, 2.0), (14.6, 7.0), (14.0, 13.0), (11.0, 19.0), (6.0, 22.0), (8.4, 16.0), (9.0, 10.0)])
    ic.part(fang, "bone", "dome")
    ic.part(ic.poly([(6.0, 3.6), (12.8, 1.6), (13.4, 5.4), (7.0, 7.0)]), "clay", "dome", bias=-0.1)     # kořen
    for (x, y) in ((8, 20), (9, 18)): ic.px(x, y, R["bone"][5])
    return ic.finish()


def small_skull():
    ic = I()
    ic.part(ic.line(5.0, 7.0, 3.0, 2.0, 2.2) | ic.line(19.0, 7.0, 21.0, 2.0, 2.2), "bone", "dome", bias=-0.05)   # růžky
    ic.part(ic.ellipse(12.0, 10.4, 7.6, 6.6), "bone", "dome")
    ic.part(ic.poly([(7.4, 13.0), (16.6, 13.0), (15.6, 19.0), (8.4, 19.0)]), "bone", "dome", bias=-0.04)     # čenich
    for (cx, cy) in ((9.2, 11.0), (14.8, 11.0)):
        m = ic.ellipse(cx, cy, 1.9, 2.1)
        for y, x in zip(*np.nonzero(m)): ic.px(x, y, R["bone"][0])
    for x in range(9, 16, 2): ic.px(x, 18, R["bone"][1])                                                    # zuby
    for (x, y, c) in ((5, 20, "lapis"), (8, 21, "amber"), (12, 22, "lapis"), (16, 21, "amber"), (19, 20, "lapis")):
        ic.part(ic.ellipse(x + 0.5, y + 0.5, 1.2, 1.2), c, "dome")                                         # korálky
    return ic.finish()


def oracle_bone():
    ic = I()
    ic.part(ic.poly([(4.0, 3.0), (11.0, 2.0), (20.0, 8.0), (21.0, 16.0), (16.0, 21.6), (8.0, 21.0), (3.0, 12.0)]), "bone", "dome", ambient=0.4)
    ic.part(ic.ellipse(6.0, 4.4, 3.0, 2.4), "bone", "dome", bias=0.08)                    # kloub
    burnt = [(10, 8), (11, 9), (12, 9), (13, 10), (12, 11), (14, 11), (15, 12), (11, 13), (10, 14), (9, 15), (16, 14), (17, 16),
             (13, 15), (14, 16), (14, 17), (8, 11), (7, 12)]
    for (x, y) in burnt: ic.px(x, y, R["bone"][0])
    for (x, y) in burnt[:5]: ic.px(x + 1, y - 1, R["bone"][1])
    return ic.finish()


# ═════════ MINCE A PEČETI ═════════
def coin(metal, emblem, seed=0, worn=0):
    ic = I()
    ic.part(ic.ellipse(12.0, 13.0, 10.0, 9.6), metal, "flat", bias=-0.35)          # hrana mince
    face = ic.ellipse(12.0, 12.0, 10.0, 9.6)
    ic.part(face, metal, "dome", ambient=0.4)
    inner = ic.ellipse(12.0, 12.0, 7.6, 7.2)
    rim = face & ~inner
    for y, x in zip(*np.nonzero(rim)): ic.shade_px(x, y, 1 if (x + y) % 2 == 0 else 0)
    engrave(ic, emblem(ic) & inner, 2)
    rng = np.random.default_rng(seed)
    for _ in range(worn):
        x, y = int(rng.integers(5, 19)), int(rng.integers(5, 19))
        if ic.a[y, x]: ic.px(x, y, R["verdigris"][int(rng.integers(1, 4))])
    return ic


def arh_copper():
    def em(ic):   # profil tváře – vyškrábaný
        return ic.ellipse(11.0, 11.0, 3.6, 4.4) | ic.poly([(13.4, 10.6), (15.4, 12.4), (13.4, 13.0)]) | ic.rect(9, 14, 13, 16)
    ic = coin("copper", em, seed=2, worn=12)
    for (x, y) in ((9, 9), (10, 10), (11, 11), (12, 12), (10, 12), (12, 9)): ic.px(x, y, R["copper"][1])   # škrábance
    return ic.finish()


def arh_silver():
    def em(ic):   # váhy
        return (ic.rect(11, 6, 12, 17) | ic.rect(6, 8, 17, 8) | ic.line(6.5, 9, 5, 13, 0.9) | ic.line(6.5, 9, 8.5, 13, 0.9) |
                ic.line(17.5, 9, 16, 13, 0.9) | ic.line(17.5, 9, 19, 13, 0.9) | ic.rect(5, 13, 8, 13) | ic.rect(16, 13, 19, 13) | ic.rect(9, 17, 14, 17))
    return coin("silver", em, seed=7, worn=3).finish()


def arh_gold():
    def em(ic):   # nápis „Pamatuj“ – řádky znaků kolem oka
        m = ic.ellipse(12.0, 12.0, 2.6, 1.8)
        for x in range(6, 19, 2): m |= ic.rect(x, 7, x, 8) | ic.rect(x, 16, x, 17)
        return m
    ic = coin("gold", em, seed=13)
    ic.px(12, 12, R["gold"][0]); ic.px(11, 11, R["gold"][5])
    return ic.finish()


DIGITS = {"0": ["111", "101", "101", "101", "111"], "1": ["010", "110", "010", "010", "111"], "9": ["111", "101", "111", "001", "111"]}


def kustod_seal():
    def em(ic):
        m = np.zeros((N, N), bool)
        for i, d in enumerate("019"):
            for y, row in enumerate(DIGITS[d]):
                for x, ch in enumerate(row):
                    if ch == "1": m[10 + y, 7 + i * 4 + x] = True
        return m
    return coin("bronze", em, seed=19, worn=5).finish()


def arh_seal():
    """Pečetidlo: soustružená rukojeť nahoře, kulatá základna s okem a vahami dole."""
    ic = I()
    ic.part(ic.ellipse(12.0, 17.6, 8.6, 4.6), "bronze", "flat", bias=-0.3)
    ic.part(ic.ellipse(12.0, 16.4, 8.6, 4.4), "bronze", "dome", ambient=0.4)
    ic.part(ic.poly([(9.6, 14.4), (14.4, 14.4), (13.4, 8.0), (10.6, 8.0)]), "bronze", "vtube")
    ic.part(ic.ellipse(12.0, 6.0, 3.8, 3.6), "bronze", "dome")
    ic.part(ic.ellipse(12.0, 9.0, 2.6, 1.0), "bronze", "htube", bias=0.1)
    eye = ic.ellipse(12.0, 16.4, 4.0, 1.8) & ~ic.ellipse(12.0, 16.4, 1.2, 1.2)
    emboss(ic, eye, 1)
    ic.px(12, 16, R["bronze"][0]); ic.px(13, 5, R["bronze"][5])
    return ic.finish()


# ═════════ DESTIČKY A SVITKY ═════════
def tablet(ramp, x0, y0, x1, y1, bias=0.0):
    ic = I()
    ic.part(ic.rect(x0 + 1, y1 - 1, x1 + 1, y1 + 1) | ic.rect(x1, y0 + 1, x1 + 1, y1), ramp, "flat", bias=-0.4)
    body = ic.rect(x0, y0, x1, y1)
    ic.part(body, ramp, "dome", ambient=0.45, bias=bias)
    return ic, body


def cuneiform(ic, x0, y0, x1, y1, step=3, seed=0, gap=None):
    rng = np.random.default_rng(seed)
    for y in range(y0, y1, step):
        x = x0
        while x < x1:
            if gap and gap(x, y): x += 2; continue
            k = int(rng.integers(0, 3))
            m = ic.rect(x, y, x + (1 if k else 0), y) | ic.rect(x, y, x, y + (1 if k == 2 else 0))
            engrave(ic, m, 1)
            x += 2 + int(rng.integers(0, 2))


def name_tablet():
    ic, _ = tablet("clay", 4, 3, 19, 20)
    for y, x in zip(*np.nonzero(ic.a)):
        if (x in (4, 19) and y in (3, 20)): ic.a[y, x] = False; ic.pid[y, x] = -1          # zaoblené rohy
    cuneiform(ic, 7, 6, 17, 18, 4, seed=4)
    engrave(ic, ic.rect(7, 18, 16, 18), 1)
    return ic.finish()


def glyph_shard():
    ic = I()
    shp = ic.poly([(3.0, 6.0), (10.0, 2.0), (20.6, 4.0), (21.0, 14.0), (16.0, 21.0), (10.0, 18.0), (5.0, 20.0)])
    ic.part(ic.poly([(x + 1, y + 1.4) for x, y in [(3.0, 6.0), (10.0, 2.0), (20.6, 4.0), (21.0, 14.0), (16.0, 21.0), (10.0, 18.0), (5.0, 20.0)]]) & ~shp,
            "sand", "flat", bias=-0.45)
    ic.part(shp, "sand", "dome", ambient=0.44)
    g = (ic.ellipse(12.0, 8.6, 5.0, 2.6) & ~ic.ellipse(12.0, 8.6, 3.6, 1.4)) | ic.ellipse(12.0, 8.6, 1.2, 1.2) | ic.rect(11, 11, 12, 16) | ic.rect(8, 16, 15, 17)
    ic.part(g, "lapis", "flat", bias=0.05)
    for y, x in zip(*np.nonzero(edges(g)[0])): ic.shade_px(x, y, 1)
    return ic.finish()


def name_scroll():
    ic = I()
    ic.part(ic.poly([(6.0, 5.0), (19.0, 5.0), (19.0, 19.0), (6.0, 19.0)]), "linen", "flat", ambient=0.55)
    tube(ic, 4.0, 4.0, 20.6, 4.0, 3.0, "linen", bias=0.05)
    tube(ic, 4.0, 20.0, 20.6, 20.0, 3.0, "linen", bias=-0.05)
    for (x, y) in ((3, 4), (21, 4), (3, 20), (21, 20)): ic.part(ic.ellipse(x + 0.5, y + 0.5, 1.4, 1.6), "wood", "dome")
    for y in range(8, 18, 2):
        for x in range(8, 18):
            if (x * 7 + y * 3) % 5: ic.px(x, y, R["sack"][1])
        ic.px(8, y, R["red_cloth"][2]); ic.px(17, y, R["red_cloth"][2])
        for x in range(9, 17): ic.px(x, y, R["red_cloth"][2]) if (x + y) % 6 == 0 else None
        for x in range(8, 18, 3): ic.px(x, y, R["red_cloth"][1])      # přeškrtnutí
    return ic.finish()


def king_list():
    ic, _ = tablet("fossil", 3, 2, 20, 21)
    for y in range(5, 15, 3):
        engrave(ic, ic.rect(6, y, 17, y), 1)
        cuneiform(ic, 6, y - 1, 17, y, 3, seed=y)
    hand = ic.ellipse(12.0, 18.4, 2.6, 2.0)
    for k in range(4): hand |= ic.rect(9 + k * 2, 14, 9 + k * 2, 16)
    engrave(ic, hand, 2)
    return ic.finish()


def world_tablet():
    ic = I()
    for (x, y) in ((3, 2), (20, 2), (2, 21), (21, 21), (12, 0), (0, 11), (23, 11)):        # jiskry záře
        ic.part(ic.ellipse(x + 0.5, y + 0.5, 0.9, 0.9), "yellow", "flat", ambient=0.95)
    ic.part(ic.rect(5, 3, 18, 20), "gold", "flat", bias=-0.2)
    ic.part(ic.rect(6, 4, 17, 19), "sand", "dome", ambient=0.5, bias=0.1)
    g = ic.ellipse(11.5, 11.0, 2.6, 2.6)
    for a in range(0, 360, 45):
        r = math.radians(a); g |= ic.line(11.5 + math.cos(r) * 3.6, 11.0 + math.sin(r) * 3.6, 11.5 + math.cos(r) * 5.4, 11.0 + math.sin(r) * 5.4, 1.0)
    ic.part(g, "gold", "dome")
    for x in range(7, 17, 2): ic.px(x, 18, R["sand"][1])
    return ic.finish(seams=False)


# ═════════ POHŘEBNÍ VÝBAVA ═════════
def death_mask():
    ic = I()
    ic.part(ic.poly([(3.0, 5.0), (6.0, 2.0), (18.0, 2.0), (21.0, 5.0), (21.0, 18.0), (17.0, 22.0), (7.0, 22.0), (3.0, 18.0)]), "lapis", "dome")  # čepec
    for y in range(4, 22, 3):
        for x in range(3, 22):
            if ic.a[y, x] and (x < 7 or x > 16): ic.px(x, y, R["gold"][3])                                      # pruhy čepce
    face = ic.ellipse(12.0, 11.6, 5.6, 7.4)
    ic.part(face, "gold", "dome")
    for cx in (9.6, 14.4):
        eye = ic.ellipse(cx, 10.0, 1.6, 0.9)
        for y, x in zip(*np.nonzero(eye)): ic.px(x, y, R["obsidian"][1])
        ic.px(int(cx) - 1, 9, R["lapis"][3])
    engrave(ic, ic.rect(12, 11, 12, 14), 1)                                                                   # nos
    for y, x in zip(*np.nonzero(ic.rect(10, 17, 14, 17) & face)): ic.shade_px(x, y, -2)                      # zavřená ústa
    return ic.finish()


def amber_fly():
    ic = I()
    ic.part(ic.ellipse(12.0, 13.4, 8.6, 8.4) | ic.poly([(12.0, 2.0), (17.0, 8.0), (7.0, 8.0)]), "amber", "dome", ambient=0.45)
    fly = [(11, 13), (12, 13), (13, 13), (12, 12), (12, 14), (14, 13)]
    for (x, y) in fly: ic.px(x, y, R["amber"][0])
    for (x, y) in ((10, 11), (9, 10), (14, 11), (15, 10)): ic.px(x, y, R["amber"][4])                         # křidélka
    for (x, y) in ((10, 15), (14, 15), (11, 16)): ic.px(x, y, R["amber"][1])
    ic.px(7, 9, R["amber"][5]); ic.px(7, 10, R["amber"][5]); ic.px(8, 8, R["amber"][5])
    return ic.finish()


def bone_flute():
    ic = I()
    tube(ic, 3.0, 20.0, 20.0, 4.0, 4.0, "bone")
    ic.part(ic.ellipse(3.0, 20.0, 2.6, 2.6) | ic.ellipse(20.6, 3.4, 2.4, 2.4), "bone", "dome", bias=0.05)
    for k in range(5):
        t = 0.25 + k * 0.12
        x, y = 3.0 + 17.0 * t, 20.0 - 16.0 * t
        ic.px(int(x), int(y), R["bone"][0]); ic.px(int(x) + 1, int(y), R["bone"][1])
    for (x, y) in ((6, 15), (14, 8)): ic.px(x, y, R["red_cloth"][2]); ic.px(x + 1, y - 1, R["red_cloth"][3])   # provázek
    return ic.finish()


def painted_shard():
    ic = I()
    shp = ic.poly([(2.0, 8.0), (10.0, 3.0), (20.0, 4.0), (22.0, 11.0), (17.0, 20.0), (9.0, 21.0), (4.0, 16.0)])
    ic.part(ic.poly([(x + 1, y + 1.4) for x, y in [(2.0, 8.0), (10.0, 3.0), (20.0, 4.0), (22.0, 11.0), (17.0, 20.0), (9.0, 21.0), (4.0, 16.0)]]) & ~shp,
            "terracotta", "flat", bias=-0.45)
    ic.part(shp, "terracotta", "dome", ambient=0.4)
    for x in range(3, 22):                                                       # modré vlny
        for base in (8, 13):
            y = int(base + 1.6 * math.sin(x / 2.0))
            if ic.a[y, x]: ic.px(x, y, R["lapis"][2]); ic.px(x, y - 1, R["lapis"][3]) if ic.a[y - 1, x] else None
    for x in range(4, 21):
        if ic.a[17, x] and x % 3 == 0: ic.px(x, 17, R["obsidian"][2])
    return ic.finish()


def blue_glyph():
    ic = I()
    g = (ic.rect(9, 2, 14, 21) | ic.rect(4, 6, 19, 10) | ic.ellipse(11.5, 15.0, 6.0, 3.4)) & ~ic.ellipse(11.5, 15.0, 2.6, 1.2)
    ic.part(g, "lapis", "dome", ambient=0.4)
    for (x, y) in ((10, 3), (5, 7), (11, 4)): ic.px(x, y, R["lapis"][5])
    for (x, y) in ((7, 13), (16, 16), (12, 19)): ic.px(x, y, R["gold"][4])        # zlaté žilky lapisu
    return ic.finish()


def bone_amulet():
    ic = I()
    for k in range(21):                                                          # šňůrka až k oušku
        a = math.radians(190 + k * 7.6)
        ic.px(int(12 + math.cos(a) * 8.0), int(11.4 + math.sin(a) * 9.0), R["leather"][2 + (k % 2)])
    ic.part(ic.ellipse(12.0, 4.0, 1.8, 1.6) & ~ic.ellipse(12.0, 4.0, 0.7, 0.7), "bone", "dome")        # ouško
    ic.part(ic.ellipse(12.0, 13.6, 7.0, 6.4), "bone", "dome")
    lid = ic.ellipse(12.0, 13.6, 4.6, 2.2)
    engrave(ic, lid, 2)
    for x in range(8, 17): ic.px(x, 14, R["bone"][0])                           # zavřené oko
    for x in (9, 11, 13, 15): ic.px(x, 15, R["bone"][1])                        # řasy
    return ic.finish()


def sandglass():
    ic = I()
    ic.part(ic.rect(4, 2, 19, 4), "wood", "htube"); ic.part(ic.rect(4, 19, 19, 21), "wood", "htube")
    glass = ic.poly([(6.0, 5.0), (17.0, 5.0), (12.6, 11.6), (17.0, 18.6), (6.0, 18.6), (10.4, 11.6)])
    ic.part(glass, "white", "dome", ambient=0.5)
    for y, x in zip(*np.nonzero(glass)):
        if (x + y) % 3: ic.px(x, y, (0xB8, 0xC8, 0xD8) if x > 11 else (0xD8, 0xE4, 0xF0))
    ic.part(ic.rect(5, 5, 5, 18), "wood", "vtube"); ic.part(ic.rect(18, 5, 18, 18), "wood", "vtube")
    ic.px(8, 7, WHITE); ic.px(8, 16, WHITE)
    return ic.finish()


def crown_shard():
    ic = I()
    ic.part(ic.poly([(4.0, 13.0), (6.4, 4.0), (8.6, 13.0)]) | ic.poly([(9.0, 13.0), (12.0, 1.6), (15.0, 13.0)]) |
            ic.poly([(15.4, 13.0), (17.0, 8.0), (18.2, 9.4), (19.4, 7.4), (20.0, 13.0)]), "gold", "dome")       # hroty, poslední ulomený
    ic.part(ic.poly([(3.0, 13.0), (21.0, 13.0), (21.4, 19.0), (2.6, 19.0)]), "gold", "htube")
    for x in range(3, 22): ic.shade_px(x, 13, 1)
    for (x, y, r) in ((12, 7, 1.6), (7, 16, 1.6), (12, 16, 1.9), (17, 16, 1.6)):
        ic.part(ic.ellipse(x + 0.5, y + 0.5, r, r), "amber", "dome")
    for (x, y) in ((6, 5), (12, 2)): ic.px(x, y, R["gold"][5])
    return ic.finish()


def ash_urn():
    ic = I()
    ic.part(ic.poly([(8.0, 4.0), (16.0, 4.0), (15.0, 7.0), (19.0, 11.0), (18.6, 17.0), (15.0, 21.0), (9.0, 21.0), (5.4, 17.0), (5.0, 11.0), (9.0, 7.0)]),
            "terracotta", "dome")
    ic.part(ic.ellipse(12.0, 4.0, 4.6, 1.8), "terracotta", "dome", bias=0.08)
    ic.part(ic.ellipse(12.0, 2.6, 1.4, 1.2), "terracotta", "dome")
    ic.part(ic.ellipse(15.0, 5.4, 1.8, 1.6), "ruby", "dome")                    # vosková pečeť
    for x in range(6, 19):
        if ic.a[13, x]: ic.px(x, 13, R["obsidian"][2] if x % 2 else R["terracotta"][4])
    return ic.finish()


def gold_bead():
    ic = I()
    for k in range(20):                                                          # nit
        ic.px(2 + k, int(15 - 6 * math.sin(k / 19 * math.pi)), R["string"][1])
    for (cx, cy, r, mat) in ((5.0, 13.0, 2.8, "gold"), (12.0, 10.0, 5.2, "gold"), (19.0, 13.0, 2.8, "gold")):
        ic.part(ic.ellipse(cx, cy, r, r * 0.95), mat, "dome")
    for x in range(8, 17): ic.shade_px(x, 10, -1)                               # rýhování korálku
    for x in range(8, 17, 2): ic.shade_px(x, 12, -1)
    ic.px(10, 7, R["gold"][5]); ic.px(9, 8, R["gold"][5])
    return ic.finish()


def obsidian_blade():
    ic = I()
    tube(ic, 2.6, 21.4, 7.6, 16.4, 3.0, "leather")
    for k in range(3): ic.px(4 + k * 1, 19 - k * 1, R["string"][3])             # omotání
    blade = ic.poly([(6.6, 16.0), (8.0, 13.0), (17.0, 3.0), (21.4, 1.6), (20.0, 6.0), (11.0, 15.0), (8.0, 17.4)])
    ic.part(blade, "obsidian", "dome", ambient=0.35)
    for k in range(8): ic.px(10 + k, 12 - k, R["obsidian"][4])                  # lesk hrany
    ic.px(19, 3, R["obsidian"][5])
    return ic.finish()


# ═════════ PRASTARÝ ═════════
def colossus_skull():
    ic = I()
    ic.part(ic.poly([(2.0, 9.0), (6.0, 3.0), (14.0, 2.0), (21.0, 6.0), (22.4, 12.0), (19.0, 15.0), (12.0, 15.6), (8.0, 20.0), (3.0, 19.0)]),
            "bone", "dome")
    ic.part(ic.poly([(12.0, 14.0), (22.0, 13.0), (21.0, 18.0), (12.0, 19.0)]), "bone", "dome", bias=-0.06)   # čelist
    for y, x in zip(*np.nonzero(ic.ellipse(9.0, 8.6, 3.4, 3.0))): ic.px(x, y, R["bone"][0])               # očnice
    ic.px(8, 8, R["ruby"][3])                                                    # žhavý bod v oku
    for y, x in zip(*np.nonzero(ic.ellipse(17.8, 9.6, 1.4, 1.0))): ic.px(x, y, R["bone"][1])              # nozdra
    for x in range(13, 22, 2): ic.px(x, 15, R["bone"][5]); ic.px(x, 16, R["bone"][2])                     # zuby
    for (x, y) in ((6, 4), (5, 5), (12, 4), (13, 3)): ic.shade_px(x, y, 1)
    return ic.finish()


def colossus_jaw():
    ic = I()
    jaw = ic.poly([(2.0, 6.0), (6.0, 6.0), (8.0, 14.0), (22.0, 13.0), (22.0, 19.0), (6.0, 21.0), (2.0, 16.0)])
    ic.part(jaw, "bone", "dome")
    for x in range(9, 22, 3):
        ic.part(ic.poly([(x, 13.0), (x + 2.2, 13.0), (x + 1.1, 7.0 + (x % 2))]), "bone", "dome", bias=0.1)   # zuby jako sloupy
    ic.part(ic.ellipse(3.6, 6.0, 2.2, 2.4), "bone", "dome", bias=0.05)                                     # kloub
    ic.a[8, 12] = False; ic.pid[8, 12] = -1                                                                # chybějící zub
    return ic.finish()


def colossus_spine():
    ic = I()
    pts = [(3.6 + 3.3 * k, 16.0 - 7.0 * math.sin((k / 5) * math.pi * 0.85)) for k in range(6)]
    for k in range(5, -1, -1):                                                   # zprava, ať se překrývají
        x, y = pts[k]
        ic.part(ic.poly([(x - 1.2, y), (x + 0.6, y), (x - 0.6, y - 4.6), (x - 2.0, y - 4.2)]), "bone", "dome", bias=-0.05)  # trn
        ic.part(ic.ellipse(x, y + 2.0, 2.2, 3.0), "bone", "dome")                                                     # tělo obratle
    for k in range(5):
        x, y = pts[k]; ic.shade_px(int(x + 1.6), int(y + 1), -2)                                                     # meziobratlová spára
    return ic.finish()


def colossus_ribs():
    ic = I()
    for k, (x0, y0) in enumerate(((3.0, 3.0), (8.0, 2.0), (13.0, 2.4))):
        pts = []
        for i in range(13):
            t = i / 12
            pts.append((x0 + 9.0 * t + 1.0 * math.sin(t * math.pi), y0 + 18.0 * math.sin(t * math.pi / 2) - 2.0 * t))
        m = np.zeros((N, N), bool)
        for i in range(len(pts) - 1): m |= ic.line(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], 2.6 - 0.12 * i)
        ic.part(m, "bone", "tube", axis=(x0, y0, x0 + 9, y0 + 16), bias=0.04 - 0.06 * k)
        ic.part(ic.ellipse(x0 + 0.2, y0 + 0.4, 1.6, 1.4), "bone", "dome", bias=0.05)              # hlavička žebra
    return ic.finish()


def colossus_pelvis():
    ic = I()
    ic.part(ic.ellipse(6.6, 8.6, 5.4, 6.0) | ic.ellipse(17.4, 8.6, 5.4, 6.0), "bone", "dome")               # kyčelní lopaty
    ic.part(ic.ellipse(8.6, 17.0, 3.8, 4.2) | ic.ellipse(15.4, 17.0, 3.8, 4.2), "bone", "dome", bias=-0.04)  # sedací kosti
    ic.part(ic.poly([(10.0, 3.0), (14.0, 3.0), (13.4, 15.0), (10.6, 15.0)]), "fossil", "vtube", bias=0.05)  # křížová kost
    for (cx, cy) in ((8.6, 17.4), (15.4, 17.4)):
        for y, x in zip(*np.nonzero(ic.ellipse(cx, cy, 1.6, 2.0))): ic.px(x, y, R["bone"][0])               # otvory
    for (cx, cy) in ((6.0, 9.4), (18.0, 9.4)):
        for y, x in zip(*np.nonzero(ic.ellipse(cx, cy, 1.2, 1.2))): ic.px(x, y, R["bone"][1])               # jamky
    for y in range(4, 15, 3): ic.shade_px(12, y, -2)
    return ic.finish()


def colossus_claw():
    ic = I()
    ic.part(ic.ellipse(9.0, 15.0, 6.6, 5.6), "bone", "dome")
    tube(ic, 3.0, 20.0, 6.0, 16.0, 3.6, "bone", bias=-0.05)
    for (x0, y0, x1, y1) in ((9.0, 11.0, 13.0, 3.0), (12.0, 13.0, 19.6, 6.0), (13.0, 16.0, 21.6, 14.0)):
        tube(ic, x0, y0, (x0 + x1) / 2, (y0 + y1) / 2, 2.6, "bone")
        ic.part(ic.line((x0 + x1) / 2, (y0 + y1) / 2, x1, y1, 1.8), "obsidian", "tube", axis=((x0 + x1) / 2, (y0 + y1) / 2, x1, y1))
    return ic.finish()


def heart_stone():
    ic = I()
    for (x, y) in ((2, 4), (21, 3), (1, 15), (22, 16), (12, 23)):                         # rudé jiskry
        ic.part(ic.ellipse(x + 0.5, y + 0.5, 0.9, 0.9), "ruby", "flat", ambient=0.8)
    heart = ic.ellipse(8.6, 9.4, 4.6, 4.4) | ic.ellipse(15.4, 9.4, 4.6, 4.4) | ic.poly([(4.2, 11.0), (19.8, 11.0), (12.0, 20.6)])
    ic.part(heart, "ruby", "dome")
    for (x, y) in ((10, 12), (11, 13), (13, 11), (14, 14), (12, 16)): ic.shade_px(x, y, -2)      # žilky
    for (x, y) in ((7, 7), (8, 6), (7, 8)): ic.px(x, y, R["ruby"][5])
    return ic.finish(seams=False)


def mystery():
    """Nevykopaný nález (docs/adr/0142): hrouda ztvrdlého písku se zlatým otazníkem – vzácnost se ukáže až po vykopání."""
    ic = I()
    rng = np.random.default_rng(7)
    pts = []
    for k in range(13):
        a = k / 13 * 2 * math.pi
        r = 1 + rng.uniform(-0.10, 0.05)
        pts.append((12.0 + math.cos(a) * 10.2 * r, 13.2 + math.sin(a) * 8.8 * r))
    top = ic.poly(pts)
    side = ic.poly([(x, y + 1.8) for x, y in pts]) & ~top
    ic.part(side, "clay", "flat", bias=-0.45)
    ic.part(top, "clay", "dome", ambient=0.40)
    for (x, y) in ((5, 10), (6, 11), (18, 16), (19, 15), (8, 18), (16, 8)): ic.shade_px(x, y, -1)     # zrnitost
    for (x, y) in ((4, 15), (5, 16), (20, 11)): ic.shade_px(x, y, -2)                                 # prasklinky
    # zlatý otazník: tučný glyf s tmavým lemem, vystouplý z hroudy
    G = ["..XXXXX..",
         ".XXXXXXX.",
         "XXX...XXX",
         "XXX...XXX",
         ".....XXX.",
         "....XXX..",
         "...XXX...",
         "...XXX...",
         ".........",
         "...XXX...",
         "...XXX..."]
    q = np.zeros((N, N), bool)
    for gy, row in enumerate(G):
        for gx, ch in enumerate(row):
            if ch == "X": q[3 + gy, 8 + gx] = True
    ring = np.zeros_like(q)
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            ring |= np.roll(np.roll(q, dy, 0), dx, 1)
    sh = np.roll(np.roll(q, 1, 0), 1, 1)
    for y, x in zip(*np.nonzero(sh & ~q & top)): ic.shade_px(x, y, -2)                              # vržený stín
    ic.part(q, "gold", "dome", ambient=0.55)
    for y, x in zip(*np.nonzero(ring & ~q)): ic.px(x, y, R["bronze"][0])                               # lem
    for (x, y) in ((10, 3), (11, 3), (9, 4)): ic.px(x, y, R["gold"][5])
    for (x, y, c) in ((3, 4, 4), (20, 3, 5), (21, 5, 3), (2, 6, 3)): ic.px(x, y, R["gold"][c])          # jiskřičky
    return ic.finish()


FINDS = {
    "LEAF_PRINT": leaf_print, "ARH_COPPER": arh_copper, "AMMONITE": ammonite, "NAME_TABLET": name_tablet, "DEATH_MASK": death_mask,
    "SHELL": shell, "ARH_SILVER": arh_silver, "AMBER_FLY": amber_fly, "BONE_FLUTE": bone_flute, "COLOSSUS_SKULL": colossus_skull,
    "GLYPH_SHARD": glyph_shard, "CLAW_PRINT": claw_print, "ARH_GOLD": arh_gold, "NAME_SCROLL": name_scroll, "COLOSSUS_JAW": colossus_jaw,
    "PAINTED_SHARD": painted_shard, "BLUE_GLYPH": blue_glyph, "TRILOBITE": trilobite, "KUSTOD_SEAL": kustod_seal, "COLOSSUS_SPINE": colossus_spine,
    "BONE_AMULET": bone_amulet, "MAKRO_TOOTH": makro_tooth, "FISH_PRINT": fish_print, "SMALL_SKULL": small_skull, "COLOSSUS_RIBS": colossus_ribs,
    "SANDGLASS": sandglass, "ARH_SEAL": arh_seal, "RAPTOR_EGG": raptor_egg, "CROWN_SHARD": crown_shard, "COLOSSUS_PELVIS": colossus_pelvis,
    "ASH_URN": ash_urn, "ORACLE_BONE": oracle_bone, "SEA_LILY": sea_lily, "KING_LIST": king_list, "COLOSSUS_CLAW": colossus_claw,
    "GOLD_BEAD": gold_bead, "OBSIDIAN_BLADE": obsidian_blade, "DRAGON_FOSSIL": dragon_fossil, "WORLD_TABLET": world_tablet, "HEART_STONE": heart_stone,
}

if __name__ == "__main__":
    from PIL import Image
    icons = [f() for f in FINDS.values()]
    rows = [icons[i:i + 5] for i in range(0, 40, 5)]
    for i, r in enumerate(rows): sheet(r, f"/tmp/_row{i}.png", scale=6, bg=(0x3A, 0x30, 0x2C))
    ims = [Image.open(f"/tmp/_row{i}.png") for i in range(len(rows))]
    out = Image.new("RGBA", (max(i.width for i in ims), sum(i.height for i in ims)))
    y = 0
    for im in ims: out.paste(im, (0, y)); y += im.height
    out.save(os.path.join(HERE, "dig_finds_preview.png"))
    print("ok")
