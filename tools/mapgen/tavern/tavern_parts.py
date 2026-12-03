"""
Díly hostince U Plného kotle v Ozvěně (Vaření, docs/adr/0145): cihlová kamna s litinovou plotnou, měděné digestoře,
regál s kořením, výčep, dlouhý stůl, lavice, pytle mouky; překryvy pro aplikaci – oheň v topeništi (4 snímky),
měděný hrnec (2 snímky bublání) a plachta přes zamčenou stanici.
Světlo zleva shora (jako ve Věži a v kovárně), každý díl má vlastní rampu a obrys podle barvy (selout).
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "ashplain")); sys.path.insert(0, os.path.join(HERE, "..", "smithy"))
sys.path.insert(0, os.path.join(HERE, "..", "tower"))
from pix import Spr, c  # noqa: E402
from figures import selout  # noqa: E402
from smithy_parts import WOOD, DWOOD, IRON, BRICK, STONE, EMBER, COALR, COPPER, BRASS, CLOTH, _h  # noqa: E402

PLASTER = [c(0x6A5A4A), c(0x8C7A64), c(0xAE9A7E), c(0xCCB898), c(0xE2D0AE)]
CANVAS = [c(0x3A3226), c(0x5E5240), c(0x847660), c(0xAA9C80), c(0xCEC2A4), c(0xE8DEC4)]
ROPE = [c(0x4A3420), c(0x7A5A34), c(0xA88450)]
COP = [c(0x3A1410), c(0x6A2A1A), c(0x9A4A26), c(0xC87038), c(0xEC9C58), c(0xFFCE90), c(0xFFF0D0)]
SOUP = [c(0x4A2A10), c(0x7A4A1C), c(0xA8702E), c(0xD8A050)]
RUG = [c(0x3A1018), c(0x6A1C24), c(0x962A2C), c(0xB84A36)]
RUG_GOLD = [c(0x6A4A18), c(0xA87A2A), c(0xD8B050)]
FLOUR = [c(0x7A6E5E), c(0xA89A84), c(0xD0C4AC), c(0xEEE6D2), c(0xFFFFF4)]
SPICE_JARS = [c(0xE8E8F0), c(0xA8743A), c(0xF0B030), c(0x9A4420), c(0x302824), c(0x5AA040), c(0x7C8A60), c(0xD83A20)]  # sůl … šafrán


def ramp_at(r, v):
    return r[int(np.clip(round(v * (len(r) - 1)), 0, len(r) - 1))]


# ── kamna (stanice) ────────────────────────────────────────────────────────
STOVE_W, STOVE_H = 28, 30
PLATE_H = 8                              # plotna shora (pohled 3/4)
HOLE = (14, 4)                           # střed kruhu na plotně – sem aplikace postaví hrnec
FIRE_BOX = (9, 14, 18, 23)               # otvor topeniště (x0, y0, x1, y1) – sem aplikace kreslí oheň


def stove():
    """Cihlová kamna: litinová plotna s kruhem na hrnec, cihlové tělo osvětlené zleva, klenuté topeniště s roštem."""
    s = Spr(STOVE_W, STOVE_H)
    W, H = STOVE_W, STOVE_H
    # cihlové tělo (čelo) – lícované cihly 6 × 3, vazba na střídačku, světlo zleva
    for y in range(PLATE_H, H - 3):
        row = (y - PLATE_H) // 3
        for x in range(W):
            seam = (y - PLATE_H) % 3 == 2 or (x + (row % 2) * 3) % 6 == 5
            lit = 1 - x / W
            if seam:
                col = BRICK[1]
            else:
                tone = 2 + (1 if lit > 0.55 else 0) + (1 if lit > 0.88 else 0) - (1 if x > W - 4 else 0)
                if _h(x // 6, row, 3) % 5 == 0: tone = max(1, tone - 1)
                col = BRICK[min(5, tone)]
            s.px(x, y, col)
    # sokl z kamene
    for y in range(H - 3, H):
        for x in range(W):
            s.px(x, y, STONE[3] if y == H - 3 else STONE[2] if x < W // 2 else STONE[1])
    # plotna: litina, horní hrana světlá, přední hrana (tloušťka) tmavá
    for y in range(PLATE_H):
        for x in range(W):
            v = 0.75 - 0.35 * x / W - 0.06 * y
            col = ramp_at(IRON, v)
            if y == 0: col = IRON[5]
            if y >= PLATE_H - 2: col = IRON[2] if y == PLATE_H - 2 else IRON[1]
            s.px(x, y, col)
    # kruh na hrnec: tmavý prstenec, uvnitř žhavé uhlíky (vidět skrz)
    hx, hy = HOLE
    for y in range(PLATE_H - 1):
        for x in range(W):
            d = ((x + .5 - hx) / 7.0) ** 2 + ((y + .5 - hy) / 2.8) ** 2
            if d <= 1.0:
                s.px(x, y, IRON[1] if d > 0.62 else IRON[0])
                if d > 0.62 and y < hy and x < hx: s.px(x, y, IRON[4])
    # klenuté topeniště s roštem a popelem
    x0, y0, x1, y1 = FIRE_BOX
    for y in range(y0 - 2, y1 + 1):
        for x in range(x0 - 1, x1 + 2):
            arch = y >= y0 or ((x + .5 - (x0 + x1 + 1) / 2) / ((x1 - x0 + 3) / 2)) ** 2 + ((y + .5 - y0) / 2.5) ** 2 <= 1
            if not arch: continue
            inner = x0 <= x <= x1 and (y >= y0 or ((x + .5 - (x0 + x1 + 1) / 2) / ((x1 - x0 + 1) / 2)) ** 2 + ((y + .5 - y0) / 1.6) ** 2 <= 1)
            s.px(x, y, COALR[0] if inner else BRICK[0])
    for x in range(x0, x1 + 1, 2): s.px(x, y1 - 2, IRON[3])                   # rošt
    for x in range(x0, x1 + 1): s.px(x, y1 - 1, COALR[2] if x % 3 else COALR[3])   # popel
    s.hline(x0 - 1, x1 + 1, y1 + 1, STONE[4])                                 # kamenný práh
    return selout(s, 0.5, 0.85)


def hood():
    """Měděná digestoř nad kamny u zadní zdi: lichoběžník, nýty, trubka ke stropu, okraj se sazemi."""
    W, H = 26, 34
    s = Spr(W, H)
    for y in range(H):
        if y < 14:                                                             # trubka
            for x in range(10, 16):
                v = 0.9 - (x - 10) / 6 * 0.7
                s.px(x, y, ramp_at(COP, v) if (y % 7) else COP[2])
            continue
        t = (y - 14) / (H - 15)
        hw = 4 + t * 9
        for x in range(W):
            if abs(x + .5 - W / 2) <= hw:
                u = (x + .5 - (W / 2 - hw)) / (2 * hw)
                v = 0.95 - 0.8 * u
                col = ramp_at(COP, v)
                if y >= H - 3: col = COP[1] if y == H - 1 else COP[3]      # spodní lem
                s.px(x, y, col)
    for (x, y) in ((8, 26), (13, 26), (18, 26), (6, 31), (13, 31), (20, 31)): s.px(x, y, COP[5])   # nýty
    for y in range(H - 2, H):
        for x in range(W):
            if s.a[y, x, 3] and _h(x, y, 3) % 3 == 0: s.px(x, y, COP[0])      # saze
    return selout(s, 0.5, 0.85)


# ── překryvy pro aplikaci ──────────────────────────────────────────────────
FIRE_W, FIRE_H = 10, 9


def fire(frame):
    """Plameny v topeništi (4 snímky): žhavé uhlíky na roštu, nad nimi jazyky, které se střídavě natahují."""
    s = Spr(FIRE_W, FIRE_H)
    for x in range(FIRE_W):                                                  # uhlíky
        s.px(x, FIRE_H - 1, EMBER[2] if (x + frame) % 3 else EMBER[4])
        s.px(x, FIRE_H - 2, EMBER[3] if (x + frame) % 2 else EMBER[5])
    tongues = [(1, 4), (3, 6), (5, 7), (7, 5), (9, 3)]
    for i, (x, h) in enumerate(tongues):
        h = max(2, h + (1 if (i + frame) % 4 == 0 else -1 if (i + frame) % 4 == 2 else 0))
        for k in range(h):
            y = FIRE_H - 3 - k
            if y < 0: break
            t = k / max(1, h - 1)
            s.px(x, y, EMBER[6] if t < 0.25 else EMBER[5] if t < 0.5 else EMBER[4] if t < 0.8 else EMBER[3])
            if t < 0.6 and 0 <= x - 1: s.px(x - 1 if (i + frame) % 2 else x + 1, y, EMBER[4] if t < 0.3 else EMBER[3])
    return s


POT_W, POT_H = 20, 16


def pot(frame):
    """Měděný hrnec na plotně (2 snímky): obloukové ucho, uvnitř bublající polévka, světlo zleva, odlesk."""
    s = Spr(POT_W, POT_H)
    cx = POT_W / 2
    for y in range(4, POT_H):
        for x in range(POT_W):
            # břicho hrnce: elipsa zúžená ke dnu
            ry = (y - 4) / (POT_H - 4)
            hw = 8.6 - 2.2 * ry ** 2
            if abs(x + .5 - cx) <= hw:
                u = (x + .5 - (cx - hw)) / (2 * hw)
                v = 0.95 - 0.85 * u - 0.12 * ry
                s.px(x, y, ramp_at(COP, v))
    for y in range(3, 7):                                                      # ústí – polévka
        for x in range(POT_W):
            d = ((x + .5 - cx) / 8.6) ** 2 + ((y + .5 - 4.6) / 1.9) ** 2
            if d <= 1:
                s.px(x, y, COP[4] if d > 0.6 and y < 5 else COP[1] if d > 0.6 else SOUP[2] if (x + y + frame) % 5 else SOUP[3])
    for (bx, by) in (((6, 4), (12, 5)) if frame == 0 else ((9, 4), (14, 4))):   # bubliny
        s.px(bx, by, SOUP[3]); s.px(bx + 1, by, c(0xF4D8A0))
    s.px(4, 9, COP[6]); s.px(4, 10, COP[5]); s.px(5, 8, COP[5])                 # odlesk
    for x in (0, POT_W - 1):                                                     # ucha
        s.px(x, 7, IRON[3]); s.px(x, 8, IRON[2])
    return selout(s, 0.5, 0.85)


COVER_W, COVER_H = 32, 32


def cover():
    """Plachta přes zamčenou stanici: hrubé plátno spadlé přes kamna a digestoř, záhyby, provaz s uzlem."""
    s = Spr(COVER_W, COVER_H)
    W, H = COVER_W, COVER_H
    for y in range(2, H):
        t = (y - 2) / (H - 3)
        hw = 9 + 6.8 * min(1.0, t * 1.7)
        for x in range(W):
            if abs(x + .5 - W / 2) <= hw:
                u = (x + .5 - (W / 2 - hw)) / (2 * hw)
                fold = 0.16 * math.sin((x + 0.3 * y) * 0.9) * min(1, t * 2)       # svislé záhyby
                v = 0.85 - 0.6 * u + fold - (0.18 if y > H - 3 else 0)
                s.px(x, y, ramp_at(CANVAS, v))
    for x in range(W):                                                           # roztřepený lem
        if s.a[H - 1, x, 3] and _h(x, 5, 1) % 3 == 0: s.a[H - 1, x, 3] = 0
    for x in range(4, W - 4):                                                    # provaz kolem
        y = 18 + int(round(1.2 * math.sin(x * 0.4)))
        if s.a[y, x, 3]: s.px(x, y, ROPE[2] if x % 2 else ROPE[1])
    for (x, y, col) in ((15, 17, ROPE[2]), (16, 17, ROPE[1]), (15, 19, ROPE[1]), (16, 20, ROPE[0]), (17, 21, ROPE[1])): s.px(x, y, col)   # uzel
    return selout(s, 0.48, 0.82)


# ── nábytek ────────────────────────────────────────────────────────────────
def spice_shelf(W=34, H=30):
    """Regál s kořením nad uličkou: dvě police, na nich sklenice a hliněné dózy v barvách koření, svazek bylin."""
    s = Spr(W, H)
    for y in (12, 26):
        for x in range(W):
            for k in range(3):
                s.px(x, y + k, WOOD[4] if k == 0 else WOOD[3] if k == 1 else WOOD[1])
    for x in (0, W - 1):                                                         # konzoly
        for y in range(12, 29): s.px(x, y, DWOOD[3])
    for i in range(4):
        for shelf, yb in enumerate((12, 26)):
            col = SPICE_JARS[i + shelf * 4]
            x0 = 2 + i * 8
            jar_h = 6 + (i + shelf) % 2 * 2
            for y in range(yb - jar_h, yb):
                for x in range(x0, x0 + 6):
                    glass = y > yb - jar_h + 1
                    base = np.array(col[:3], float)
                    k = 1.15 if x == x0 + 1 else 0.7 if x == x0 + 5 else 0.95
                    if glass:
                        s.px(x, y, (*np.clip(base * k, 0, 255).astype(np.uint8), 255))
                    else:
                        s.px(x, y, CLOTH[2] if (x + y) % 2 else CLOTH[3])          # víčko z plátna
            s.px(x0 + 1, yb - jar_h + 3, c(0xFFFFFF))
    return selout(s, 0.5, 0.85)


def herb_bundle(seed=0):
    """Svazek sušených bylin hlavou dolů: provázek, svázané stonky, pod nimi rozcuchané lístky a kvítky (levandule / měsíček)."""
    s = Spr(9, 14)
    GREENS = [c(0x2E4226), c(0x4A6A34), c(0x6E8E46), c(0x98B064)]
    BLOOM = [c(0x8A5AB0), c(0xB48AD8)] if seed % 2 == 0 else [c(0xD08A20), c(0xF4C040)]
    s.px(4, 0, ROPE[1]); s.px(4, 1, ROPE[2])
    for y in range(2, 5): s.px(3, y, c(0x6A5A34)); s.px(5, y, c(0x6A5A34)); s.px(4, y, c(0x8A7A4A))   # stonky
    s.hline(3, 5, 3, ROPE[2])                                                                         # uzel
    r = np.random.default_rng(seed + 5)
    for y in range(5, 14):
        hw = 1.6 + (y - 5) * 0.38
        for x in range(9):
            if abs(x + .5 - 4.5) <= hw and r.random() > 0.18:
                s.px(x, y, GREENS[min(3, (1 if x < 4 else 0) + 1 + int(r.random() > 0.6))])
    for (x, y) in ((1, 13), (3, 12), (6, 13), (7, 11), (2, 10), (5, 11)):
        s.px(x, y, BLOOM[int(r.random() > 0.5)])
    return selout(s, 0.5, 0.85)


def sconce():
    """Nástěnný svícen: mosazná miska, svíčka, plamínek."""
    s = Spr(6, 10)
    s.rect(2, 2, 3, 6, c(0xF0E8D0)); s.px(3, 3, c(0xC8BEA0)); s.px(3, 6, c(0xC8BEA0))
    s.px(2, 0, EMBER[5]); s.px(2, 1, EMBER[6]); s.px(3, 1, EMBER[4])
    for x in range(0, 6): s.px(x, 7, BRASS[4] if x < 3 else BRASS[2])
    s.rect(1, 8, 4, 8, BRASS[2]); s.px(2, 9, BRASS[1]); s.px(3, 9, BRASS[1])
    return selout(s, 0.55, 0.9)


def counter(W=52, H=22):
    """Výčep: deska z leštěného dubu, čelo ze svislých prken s rámem, na desce korbel, prkénko s chlebem a pípa."""
    s = Spr(W, H)
    for y in range(H):
        for x in range(W):
            if y < 7:
                col = WOOD[5] if y == 0 else WOOD[4] if y < 3 else WOOD[3]
                if y == 6: col = WOOD[1]
                if (x + _h(x // 9, y, 2) % 4) % 17 == 0 and 0 < y < 6: col = WOOD[3]
            else:
                col = WOOD[2] if (x // 5) % 2 else WOOD[3]
                if x % 5 == 0: col = WOOD[1]
                if y in (8, H - 2) or x in (0, W - 1): col = DWOOD[3]
                if y == H - 1: col = DWOOD[1]
            s.px(x, y, col)
    # pípa s mosaznou hlavou
    for y in range(-0, 5): pass
    s.rect(40, 0, 41, 4, BRASS[3]); s.px(40, 0, BRASS[5]); s.px(42, 1, BRASS[2]); s.px(43, 2, BRASS[2])
    # korbel
    s.rect(30, 1, 33, 5, c(0xC8C0B0)); s.hline(30, 33, 1, c(0xFFFFF4)); s.px(34, 2, c(0x9A9284)); s.px(34, 4, c(0x9A9284))
    s.rect(31, 2, 32, 4, c(0xE0A030))
    # prkénko s bochníkem
    s.rect(6, 2, 17, 5, WOOD[4]); s.hline(6, 17, 5, WOOD[2])
    for y in range(1, 5):
        for x in range(8, 16):
            if ((x + .5 - 12) / 4) ** 2 + ((y + .5 - 3.5) / 2.4) ** 2 <= 1:
                s.px(x, y, c(0xE8B060) if y < 3 and x < 12 else c(0xC8823A) if y < 4 else c(0x8A5420))
    s.px(11, 2, c(0xF8D8A0)); s.px(12, 3, c(0x8A5420))
    return selout(s, 0.5, 0.85)


def long_table(W=30, H=112):
    """Dlouhý podélný stůl u pravé zdi (pohled shora): prkna po délce, okraj, tloušťka desky dole a nohy."""
    s = Spr(W, H)
    for y in range(H - 6):
        for x in range(W):
            board = x // 7
            col = WOOD[4] if board % 2 == 0 else WOOD[3]
            if x % 7 == 6: col = WOOD[2]
            if (y + board * 13) % 37 == 0: col = WOOD[2]                       # spáry na stycích prken
            if x == 0 or y == 0: col = WOOD[5]
            if x == W - 1: col = WOOD[1]
            s.px(x, y, col)
    for y in range(3, H - 9):                                                   # lněný běhoun uprostřed
        for x in range(W // 2 - 4, W // 2 + 4):
            e = x in (W // 2 - 4, W // 2 + 3)
            s.px(x, y, CANVAS[3] if e else CANVAS[5] if (x + y // 3) % 5 else CANVAS[4])
    for x in range(W // 2 - 4, W // 2 + 4):
        if x % 2 == 0: s.px(x, H - 9, CANVAS[3])                                 # třásně
    for y in range(H - 6, H - 3):                                               # tloušťka desky
        for x in range(W): s.px(x, y, WOOD[2] if y == H - 6 else WOOD[1])
    for x in (2, 3, W - 4, W - 3):                                              # nohy
        for y in range(H - 3, H): s.px(x, y, DWOOD[3] if x in (2, W - 4) else DWOOD[2])
    return selout(s, 0.5, 0.85)


def bench(W=8, H=104):
    """Lavice podél stolu."""
    s = Spr(W, H)
    for y in range(H - 3):
        for x in range(W):
            col = WOOD[3] if x < W - 2 else WOOD[2]
            if x == 0 or y == 0: col = WOOD[4]
            s.px(x, y, col)
    for y in range(H - 3, H):
        for x in range(W): s.px(x, y, WOOD[1] if y == H - 3 else DWOOD[2] if x in (1, W - 2) else (0, 0, 0, 0))
    return selout(s, 0.5, 0.85)


def flour_sack(seed=0):
    """Pytel mouky: plátno, zavázané hrdlo, poprášený bok a vyšitý klas."""
    s = Spr(12, 14)
    for y in range(3, 14):
        hw = 4.2 + (1.2 if y > 6 else 0) - (0.6 if y == 13 else 0)
        for x in range(12):
            if abs(x + .5 - 6) <= hw:
                u = (x + .5 - (6 - hw)) / (2 * hw)
                s.px(x, y, ramp_at(FLOUR, 0.95 - 0.8 * u))
    s.rect(4, 0, 7, 2, FLOUR[2]); s.hline(4, 7, 3, ROPE[1]); s.px(5, 0, FLOUR[4])
    for y in (7, 8, 9, 10): s.px(6, y, c(0xC8A050))
    s.px(5, 8, c(0xC8A050)); s.px(7, 8, c(0xC8A050)); s.px(5, 10, c(0xC8A050)); s.px(7, 10, c(0xC8A050))
    return selout(s, 0.55, 0.88)


def rug(img, x0, y0, x1, y1):
    """Běhoun od dveří: vínový s tmavým okrajem, zlatým lemem a kosočtverci, třásně na konci."""
    for y in range(y0, y1):
        for x in range(x0, x1):
            e = min(x - x0, x1 - 1 - x, y - y0, y1 - 1 - y)
            if e == 0: col = RUG[0]
            elif e == 1: col = RUG_GOLD[1]
            elif e == 2: col = RUG[1]
            else:
                cx = (x0 + x1) / 2
                dd = abs(x + .5 - cx) + abs((y - y0) % 20 - 10)
                col = RUG_GOLD[2] if int(dd) == 7 else RUG[3] if dd < 7 and (x + y) % 2 else RUG[2]
            img[y, x] = col
    for x in range(x0 + 1, x1 - 1, 2):
        img[y1, x] = RUG_GOLD[1]
