"""
Kuchařské stoly hostince (docs/adr/0145) místo cihlových kamen: masivní pracovní deska, vlevo prkénko s mrkví,
nožem a miskou bylinek, vpravo litinová plotna se spirálou. Hrnec s naběračkou a nůž jsou PŘEKRYVY:
- tavern_pot_idle      – hrnec v klidu (plotna studená, naběračka opřená o okraj),
- tavern_stove_sheet   – 18 snímků vaření: spirála žhne, naběračka míchá, nabere, zvedne, podrží, vyleje, zajede
                         zpátky a míchá; nad hladinou stoupají drobné bublinky,
- tavern_knife_sheet   – 6 snímků: nůž krájí mrkev na prkénku, plátky odpadávají.
Souřadnice jsou vztažené k levému hornímu rohu stolu (KW × KH); překryvy mají vlastní výřez *_BOX.
Světlo zleva shora, rampy z kovárny a hostince.
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "ashplain")); sys.path.insert(0, os.path.join(HERE, "..", "smithy"))
sys.path.insert(0, os.path.join(HERE, "..", "tower"))
from pix import Spr, c  # noqa: E402
from smithy_parts import WOOD, DWOOD, IRON, EMBER, BRASS, _h  # noqa: E402

KW, KH = 30, 30
TOP = 14                                   # řádky 0–13 = horní plocha desky
COP = [c(0x3A1410), c(0x6A2A1A), c(0x9A4A26), c(0xC87038), c(0xEC9C58), c(0xFFCE90), c(0xFFF0D0)]
SOUP = [c(0x1E2A10), c(0x34481A), c(0x527026), c(0x7C9A3A), c(0xB4CC6A)]     # zeleninová polévka (kontrast k mědi)
BOARD = [c(0x5A3A1C), c(0x8A6030), c(0xB88A48), c(0xD8AE68), c(0xF0D090)]
CARROT = [c(0x6A2408), c(0xB04A10), c(0xE8781E), c(0xFFA848)]
LEAF = [c(0x1E3A14), c(0x3A6A20), c(0x62A030), c(0x9AD050)]
CERAMIC = [c(0x5A5A6E), c(0x9A9EB0), c(0xD6DAE4), c(0xF4F6FA)]
BLUE = [c(0x1A2C6A), c(0x2E50A8)]
OUT = c(0x1A101E)

# hrnec a plotna
BURNER = (21.5, 8.0, 6.0, 3.4)             # střed a poloosy spirály na plotně
POT_CX, RIM_Y, BOT_Y = 21.5, -3.0, 5.0     # osa hrnce, střed ústí, střed dna
STOVE_BOX = (12, -21, 18, 35)              # x0, y0, w, h překryvu hrnce
KNIFE_BOX = (0, -8, 15, 22)                # x0, y0, w, h překryvu prkénka
STOVE_FRAMES = 18
KNIFE_FRAMES = 6


class Canvas:
    """RGBA plátno v souřadnicích stolu (ox, oy = levý horní roh výřezu)."""
    def __init__(self, ox, oy, w, h):
        self.ox, self.oy, self.w, self.h = ox, oy, w, h
        self.a = np.zeros((h, w, 4), np.uint8)

    def px(self, x, y, col):
        X, Y = int(math.floor(x)) - self.ox, int(math.floor(y)) - self.oy
        if 0 <= X < self.w and 0 <= Y < self.h:
            self.a[Y, X] = col

    def over(self, other):
        """Položí jinou vrstvu přes tuhle (obě v souřadnicích stolu)."""
        for Y, X in zip(*np.nonzero(other.a[:, :, 3] > 0)):
            self.px(X + other.ox, Y + other.oy, other.a[Y, X])


def ramp_at(r, v):
    return r[int(np.clip(round(v * (len(r) - 1)), 0, len(r) - 1))]


def outlined(cv):
    """Tmavý obrys kolem neprůhledných pixelů vrstvy (pohyblivé věci – hrnec, naběračka, nůž)."""
    op = cv.a[:, :, 3] > 0
    p = np.pad(op, 1)
    ring = (p[:-2, 1:-1] | p[2:, 1:-1] | p[1:-1, :-2] | p[1:-1, 2:]) & ~op
    cv.a[ring] = OUT
    return cv


# ── deska stolu (pozadí) ───────────────────────────────────────────────────
def counter(s):
    """Pracovní deska z prken (shora), přední hrana, dvířka skříňky s mosaznými knoflíky, sokl."""
    for y in range(TOP):
        for x in range(KW):
            plank = y // 5
            v = 0.78 - 0.30 * x / KW + (0.06 if plank % 2 else 0)
            col = ramp_at(WOOD, v)
            if y % 5 == 4: col = WOOD[2]                                         # spára mezi prkny
            if _h(x // 4, plank, 7) % 9 == 0 and y % 5 == 2: col = WOOD[3]        # suk
            if y == 0: col = WOOD[5]
            s.px(x, y, col)
    for x in range(KW):                                                         # tloušťka desky
        s.px(x, TOP, WOOD[3] if x < KW // 2 else WOOD[2]); s.px(x, TOP + 1, WOOD[1])
    for y in range(TOP + 2, KH - 3):                                            # čelo skříňky
        for x in range(KW):
            door = 0 if x < KW // 2 else 1
            edge = x in (0, KW // 2 - 1, KW // 2, KW - 1) or y in (TOP + 2, KH - 4)
            v = 0.62 - 0.32 * x / KW
            col = DWOOD[1] if edge else ramp_at(DWOOD, v + (0.12 if (x + door) % 4 == 1 else 0))
            s.px(x, y, col)
    for (x, y) in ((KW // 2 - 3, 20), (KW // 2 + 2, 20)):                     # knoflíky
        s.px(x, y, BRASS[4]); s.px(x + 1, y, BRASS[3]); s.px(x, y + 1, BRASS[2]); s.px(x + 1, y + 1, BRASS[1])
    for x in range(KW):                                                         # sokl a nožky
        for y in range(KH - 3, KH):
            if x in (1, 2, KW - 3, KW - 2) or y == KH - 3:
                s.px(x, y, DWOOD[2] if y == KH - 3 else DWOOD[1])


def hotplate(cv, glow=None):
    """Litinová plotna se spirálou; glow = snímek žhnutí (None = studená)."""
    for y in range(1, 13):
        for x in range(15, 29):
            v = 0.55 - 0.25 * (x - 15) / 14
            col = ramp_at(IRON, v)
            if y == 1 or x == 15: col = IRON[4]
            if y == 12 or x == 28: col = IRON[1]
            cv.px(x, y, col)
    cx, cy, rx, ry = BURNER
    for y in range(1, 13):
        for x in range(16, 28):
            d = math.hypot((x + .5 - cx) / rx, (y + .5 - cy) / ry)
            if d > 1.0: continue
            ring = int(d * 4.5)                                                  # soustředné závity spirály
            ang = math.atan2(y + .5 - cy, x + .5 - cx)
            on = (ring + (1 if ang > 0 else 0)) % 2 == 0
            if glow is None:
                col = IRON[3] if on else IRON[1]
                if on and ang < -1.5: col = IRON[4]
            else:
                k = (ring + glow + (1 if ang > 0 else 0)) % 3
                col = (EMBER[3], EMBER[4], EMBER[2])[k] if on else EMBER[1]
            cv.px(x, y, col)


def board(cv, knife=None):
    """Prkénko s mrkví, plátky a miskou bylinek; knife = snímek krájení 0–5 (None = nůž leží na prkénku)."""
    for y in range(3, 12):                                                      # prkénko
        for x in range(1, 13):
            v = 0.85 - 0.35 * (x - 1) / 12 - 0.04 * (y - 3)
            col = ramp_at(BOARD, v)
            if y == 3 or x == 1: col = BOARD[4]
            if y == 11 or x == 12: col = BOARD[1]
            if (x * 3 + y) % 11 == 0 and 3 < y < 11 and 1 < x < 12: col = BOARD[2]   # rýhy od nože
            cv.px(x, y, col)
    for x in range(1, 13): cv.px(x, 12, BOARD[0])                               # hrana prkénka
    # miska s bylinkami vzadu vlevo (na desce)
    for y in range(0, 4):
        for x in range(1, 8):
            d = ((x + .5 - 4.5) / 3.5) ** 2 + ((y + .5 - 2.0) / 2.0) ** 2
            if d <= 1: cv.px(x, y, CERAMIC[2] if x < 4 else CERAMIC[1])
    for x in range(2, 7): cv.px(x, 3, BLUE[1] if x % 2 else BLUE[0])            # modrý proužek
    for (x, y, k) in ((3, 1, 2), (4, 1, 3), (5, 1, 2), (4, 0, 1), (6, 1, 1), (2, 1, 1)): cv.px(x, y, LEAF[k])
    # mrkev (podélně) – zelená nať vlevo, kořen doprava; kus vpravo od nože odkrojený
    cut = 8 if knife is None else 8 - (1 if knife >= 3 else 0)
    for x in range(3, cut + 1):
        t = (x - 3) / 6
        cv.px(x, 6, CARROT[3] if x < 6 else CARROT[2]); cv.px(x, 7, CARROT[2]); cv.px(x, 8, CARROT[1] if t < 0.8 else CARROT[0])
    cv.px(2, 6, LEAF[3]); cv.px(1, 5, LEAF[2]); cv.px(2, 5, LEAF[1]); cv.px(1, 7, LEAF[2])
    slices = [(10, 9), (11, 7), (10, 6)] if knife is None else [(10, 9), (11, 7), (10, 6)] + ([(9, 9)] if knife >= 3 else [])
    for (x, y) in slices:
        cv.px(x, y, CARROT[3]); cv.px(x, y + 1, CARROT[1])


def knife_layer(frame=None):
    """Nůž: leží šikmo na prkénku (None), nebo krájí – zvednutý, nad mrkví, řez, zpátky."""
    cv = Canvas(*KNIFE_BOX[:2], *KNIFE_BOX[2:])
    if frame is None:
        for i, (x, y) in enumerate(((4, 10), (5, 10), (6, 10), (7, 9), (8, 9), (9, 9))):   # čepel
            cv.px(x, y, IRON[6] if i < 2 else IRON[5])
        for (x, y) in ((10, 8), (11, 8)): cv.px(x, y, DWOOD[3])                   # rukojeť
        return cv
    lift = (6, 3, 0, 0, 2, 5)[frame]                                            # o kolik je špička nad prkénkem
    bx = 9
    tip = 7 - lift
    for k in range(5):                                                          # čepel z boku: světlé ostří, tmavší hřbet
        y = tip - k
        cv.px(bx, y, IRON[6] if k < 3 else IRON[5]); cv.px(bx + 1, y, IRON[4] if k else IRON[3])
        cv.px(bx + 2, y, IRON[2])
    cv.px(bx, tip + 0.0, IRON[5])
    cv.px(bx, tip - 5, BRASS[4]); cv.px(bx + 1, tip - 5, BRASS[2])            # nákovek
    for k in range(1, 4):                                                       # dřevěná rukojeť
        cv.px(bx, tip - 5 - k, DWOOD[4]); cv.px(bx + 1, tip - 5 - k, DWOOD[2])
    cv.px(bx + 1, tip - 9, DWOOD[1])
    if frame in (2, 3):                                                         # třísky šťávy při řezu
        cv.px(bx - 1, 5, CARROT[3]); cv.px(bx + 2, 5, CARROT[2])
    return cv


def knife_frame(frame):
    cv = Canvas(*KNIFE_BOX[:2], *KNIFE_BOX[2:])
    board(cv, frame)
    cv.over(knife_layer(frame))
    return cv.a


# ── hrnec, naběračka, bublinky ─────────────────────────────────────────────
def pot_layer(liquid_wave=0):
    """Měděný hrnec ve 3/4 pohledu: baňaté břicho zúžené ke dnu, široké ústí s polévkou, ucha, odlesk zleva."""
    cv = Canvas(*STOVE_BOX[:2], *STOVE_BOX[2:])
    for y in range(int(RIM_Y), int(BOT_Y) + 2):
        t = (y - RIM_Y) / (BOT_Y - RIM_Y)
        hw = 5.8 + 0.4 * math.sin(t * math.pi) - 1.4 * t ** 3
        for x in range(14, 30):
            if abs(x + .5 - POT_CX) <= hw:
                u = (x + .5 - (POT_CX - hw)) / (2 * hw)
                cv.px(x, y, ramp_at(COP, 0.95 - 0.82 * u - 0.12 * t))
    for y in range(int(RIM_Y) - 3, int(RIM_Y) + 3):                              # lem a hladina
        for x in range(14, 30):
            d = ((x + .5 - POT_CX) / 5.9) ** 2 + ((y + .5 - RIM_Y) / 2.4) ** 2
            if d > 1: continue
            inner = ((x + .5 - POT_CX) / 4.6) ** 2 + ((y + .5 - RIM_Y - 0.2) / 1.7) ** 2
            if inner > 1:
                cv.px(x, y, COP[5] if (y < RIM_Y and x < POT_CX) else COP[4] if y < RIM_Y else COP[2])
            else:
                lit = (x < POT_CX - 1 and y <= RIM_Y)
                cv.px(x, y, SOUP[3] if lit else SOUP[2] if (x + 2 * y + liquid_wave) % 6 else SOUP[3])
                if y > RIM_Y + 0.8: cv.px(x, y, SOUP[1])                          # stín pod přední hranou
    for (x, y) in ((17, -1), (17, 0), (17, 1), (18, 2)): cv.px(x, y, COP[6])    # odlesk
    for side in (-1, 1):                                                        # ucha
        x = POT_CX + side * 6.6
        cv.px(x, RIM_Y + 1, IRON[4]); cv.px(x, RIM_Y + 2, IRON[2]); cv.px(x - side, RIM_Y + 2, IRON[3])
    return outlined(cv)


def ladle_layer(pose):
    """Naběračka: pose = (bx, by, submerged, tilt, pour). bx, by = střed misky; tenká rukojeť šikmo vpravo nahoru
    s háčkem. Bez tmavého obrysu (byla by tlustá) – světlá horní hrana, tmavší spodní."""
    bx, by, sub, tilt, pour = pose
    cv = Canvas(*STOVE_BOX[:2], *STOVE_BOX[2:])
    hx, hy = bx + 4.0, by - 10.0
    n = 14
    for i in range(n + 1):
        t = i / n
        x, y = bx + 1 + (hx - bx - 1) * t, by - 1 + (hy - by + 1) * t
        if sub and y > RIM_Y - 0.5: continue                                    # pod hladinou není vidět
        cv.px(x, y, IRON[6] if t < 0.4 else IRON[5])
        cv.px(x + 1, y + 0.5, IRON[2])
    cv.px(hx - 1, hy - 1, IRON[5]); cv.px(hx - 2, hy, IRON[4]); cv.px(hx, hy - 1, IRON[2])   # háček
    if not sub:                                                                 # miska (polokoule) s polévkou
        for dy in range(0, 3):
            for dx in range(-2, 3):
                if dy == 2 and abs(dx) == 2: continue
                cv.px(bx + dx, by + dy, OUT if dy == 2 or (abs(dx) == 2 and dy == 1) else IRON[5] if dx < 0 else IRON[4])
        for dx in range(-2, 3):                                                 # okraj misky; při vylévání se levý kraj skloní
            drop = 1 if tilt and dx < 0 else 0
            cv.px(bx + dx, by - 1 + drop, IRON[6] if dx < 0 else IRON[5])
        if not pour and not tilt:
            for dx in (-1, 0, 1): cv.px(bx + dx, by, SOUP[3] if dx < 0 else SOUP[2])
        elif not pour:
            cv.px(bx, by, SOUP[2]); cv.px(bx + 1, by, SOUP[2])
    return cv


def surface_fx(cv, f, pose):
    """Kapky, proud při vylévání, kruhy na hladině a drobné bublinky nad hrncem."""
    bx, by, sub, tilt, pour = pose
    if sub:                                                                     # kroužek kolem rukojeti v polévce
        for dx in (0, 2): cv.px(bx + dx, RIM_Y - 0.5, SOUP[4])
    if pour:                                                                    # proud z misky do hrnce
        for y in range(int(by) + 1, int(RIM_Y)):
            cv.px(bx - 2, y, SOUP[3] if (y + f) % 2 else SOUP[2])
        cv.px(bx - 3, RIM_Y, SOUP[4]); cv.px(bx - 1, RIM_Y, SOUP[4])
    elif not sub and by < RIM_Y - 2:                                            # odkapává
        dy = (f * 2) % max(2, int(RIM_Y - by))
        cv.px(bx, by + 2 + dy, SOUP[3])
    for (x0, start) in ((19, 0), (24, 6), (21, 12)):                            # bublinky stoupají a mizí
        age = (f - start) % STOVE_FRAMES
        if age < 6:
            y = RIM_Y - 1 - age * 1.4
            x = x0 + (1 if age % 2 else 0)
            col = c(0xFFF4DC) if age < 3 else c(0xE8D8C0) if age < 5 else c(0xC8B8A8)
            cv.px(x, y, col)
            if age == 0: cv.px(x - 1, RIM_Y, SOUP[4]); cv.px(x + 1, RIM_Y, SOUP[4])


def poses():
    """18 snímků: míchání (6) → nabrat a zvednout (3) → podržet (2) → vylít (4) → zpět do polévky (3)."""
    out = []
    for i in range(6):                                                          # míchání pod hladinou
        t = i / 6 * 2 * math.pi
        out.append((POT_CX - 0.5 + 3.0 * math.cos(t), RIM_Y + 0.6 + 0.8 * math.sin(t), True, 0, False))
    for y in (RIM_Y - 1, RIM_Y - 3, RIM_Y - 5):                                 # nabere a zvedá
        out.append((POT_CX - 1, y, False, 0, False))
    for _ in range(2):                                                          # podrží
        out.append((POT_CX - 1, RIM_Y - 6, False, 0, False))
    for tilt in (1, 2, 2, 1):                                                   # vylévá
        out.append((POT_CX - 1, RIM_Y - 6, False, tilt, tilt == 2))
    for y in (RIM_Y - 4, RIM_Y - 2, RIM_Y):                                     # zajede zpátky
        out.append((POT_CX - 1, y, y >= RIM_Y, 0, False))
    assert len(out) == STOVE_FRAMES
    return out


def stove_frame(f):
    cv = Canvas(*STOVE_BOX[:2], *STOVE_BOX[2:])
    hotplate(cv, glow=f % 3)
    pose = poses()[f]
    cv.over(pot_layer(f % 5))
    surface_fx(cv, f, pose)
    cv.over(ladle_layer(pose))
    return cv.a


def pot_idle():
    """Hrnec v klidu: studená plotna, klidná hladina, naběračka opřená o okraj."""
    cv = Canvas(*STOVE_BOX[:2], *STOVE_BOX[2:])
    hotplate(cv, glow=None)
    cv.over(pot_layer(0))
    cv.over(ladle_layer((POT_CX + 2, RIM_Y + 0.5, True, 0, False)))
    return cv.a


def kitchen():
    """Kuchařský stůl pro mapu: deska, skříňka, plotna (studená, bez hrnce), prkénko s nožem a miskou."""
    s = Spr(KW, KH)
    counter(s)
    base = Canvas(0, -8, KW, KH + 8)
    base.a[8:] = s.a
    hotplate(base)
    board(base, None)
    base.over(knife_layer(None))
    s.a[:] = base.a[8:]
    return s
