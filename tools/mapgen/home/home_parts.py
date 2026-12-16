"""
Díly Domova ve Městě (trofeje za rekordy, docs/adr/0195). Pohled 3/4 shora, světlo zleva shora, objemy po tónech
s ditherem, obrys selout. Útulný pokoj: postel s prošívanou dekou, truhla (Kapsa), noční stolek s lampičkou,
stojan s jednoručkami, psací stůl s deníkem a židlí, květiny v květináči, nástěnná police na trofeje, okno se
záclonami a obrázek. Trofeje (bronz, stříbro, zlato) jsou překryvy – na polici je staví aplikace podle rekordů.
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "ashplain")); sys.path.insert(0, os.path.join(HERE, "..", "smithy"))
sys.path.insert(0, os.path.join(HERE, "..", "tower"))
from pix import Spr, c  # noqa: E402
from figures import selout, _pick, sphere  # noqa: E402
from smithy_parts import WOOD, DWOOD, IRON, BRASS, _h  # noqa: E402

QUILT = [c(0x1E2A1E), c(0x2E4430), c(0x44623E), c(0x5E804E), c(0x7EA064)]      # olivová deka
QUILT2 = [c(0x5A2A1E), c(0x86402A), c(0xB05E3A), c(0xD08A56)]                  # rezavé záplaty
LINEN = [c(0x8C8270), c(0xB4AA94), c(0xD8CFB8), c(0xF2EAD6)]
SAGE = [c(0x3E4A3A), c(0x56644E), c(0x6E7C62), c(0x86947A), c(0x9EAC90)]          # tapeta
SKY = [c(0x5A86B8), c(0x7AA6D4), c(0xA8CCEC)]
CURTAIN = [c(0x4A1A1E), c(0x702A2C), c(0x963E36), c(0xB85A46)]
LEAF = [c(0x14280E), c(0x22421A), c(0x346228), c(0x4C8636), c(0x72AC4C)]
CLAY = [c(0x4A2214), c(0x7A3C22), c(0xA85A34), c(0xCC7E4E)]
RUGR = [c(0x2A1E30), c(0x3E2C46), c(0x584062), c(0x765A7E)]                       # kulatý koberec: švestkový
RUGG = [c(0x7A5A28), c(0xB08A3E), c(0xD8B860)]
LAMP = [c(0xC88A3A), c(0xF0C070), c(0xFFE8B0)]

# trofeje (pohár na podstavci): rampy kovů
METALS = {
    "bronze": [c(0x3A1E0E), c(0x6A3A1C), c(0x9C5E2E), c(0xC88448), c(0xE8AE74), c(0xFFD8A8)],
    "silver": [c(0x2A2E38), c(0x4E5462), c(0x7A8292), c(0xA8B0BE), c(0xD4DAE4), c(0xFFFFFF)],
    "gold": [c(0x4A3008), c(0x7E5812), c(0xB8861E), c(0xE0B032), c(0xF8D868), c(0xFFF6C0)],
}
TROPHY_W, TROPHY_H = 12, 17


def ramp(r, v):
    return r[int(np.clip(round(v * (len(r) - 1)), 0, len(r) - 1))]


def _plinth(s, R):
    """Dřevěný podstavec 10 × 4 se štítkem z kovu trofeje (společný pro všechny tvary)."""
    for y in range(13, 17):
        for x in range(1, 11):
            col = DWOOD[4] if y == 13 else DWOOD[3] if x < 6 else DWOOD[2]
            if y == 16: col = DWOOD[1]
            s.px(x, y, col)
    s.hline(4, 7, 14, R[3]); s.px(4, 14, R[4]); s.hline(4, 7, 15, R[2])


def _stem(s, R, y0=9):
    s.hline(4, 7, 12, R[2]); s.px(4, 12, R[3])
    s.vline(5, y0, 11, R[3]); s.vline(6, y0, 11, R[1])


def _shade(R, x, y, cx, hw, base=0.78, k=0.42):
    dx = x + .5 - cx
    return _pick(R, max(0.0, min(1.0, base - dx / max(hw, 0.5) * k)), x, y)


def _cup(s, R):
    """Pohár s uchy (hrudník)."""
    for y in range(1, 9):
        hw = 4.6 if y < 4 else 4.6 - (y - 3) * 0.75
        for x in range(12):
            dx = x + .5 - 6
            if abs(dx) <= hw:
                v = 0.78 - dx / hw * 0.42 - (y - 1) * 0.03
                if y == 1: v = 0.95 if dx < 0 else 0.6
                s.px(x, y, _pick(R, max(0.0, min(1.0, v)), x, y))
    s.hline(2, 9, 2, R[1]); s.px(2, 2, R[2])
    s.px(3, 3, R[5]); s.px(3, 4, R[5]); s.px(4, 3, R[4])
    for (x, y) in ((0, 3), (0, 4), (0, 5), (1, 6)): s.px(x, y, R[3])
    for (x, y) in ((11, 3), (11, 4), (11, 5), (10, 6)): s.px(x, y, R[1])
    _stem(s, R)


def _wings(s, R):
    """Rozepjatá křídla nad koulí (záda – široký zádový)."""
    rows = {1: (0, 2, 9, 11), 2: (0, 3, 8, 11), 3: (0, 4, 7, 11), 4: (1, 5, 6, 10), 5: (2, 5, 6, 9), 6: (3, 5, 6, 8)}
    for y, (a0, a1, b0, b1) in rows.items():
        for x in range(a0, a1 + 1):
            s.px(x, y, R[4] if (x + y) % 3 else R[5])                                 # levé křídlo ve světle
        for x in range(b0, b1 + 1):
            s.px(x, y, R[2] if (x + y) % 3 else R[3])                                 # pravé ve stínu
    for y in (2, 4):                                                                  # pera
        s.px(1, y, R[3]); s.px(10, y, R[1])
    sphere(s, 6, 8, 2.2, 2.0, R, amb=0.3)
    s.px(5, 7, R[5])
    _stem(s, R, 10)


def _pillar(s, R):
    """Antický sloup s hlavicí a hvězdou nahoře (nohy – nosné pilíře)."""
    s.hline(2, 9, 2, R[4]); s.hline(2, 9, 3, R[2]); s.px(2, 2, R[5])                  # hlavice
    for y in range(4, 11):
        for x in range(3, 9):
            col = _shade(R, x, y, 6, 3)
            if x in (4, 6): col = R[1] if x == 6 else R[3]                            # kanelury
            s.px(x, y, col)
    s.hline(2, 9, 11, R[3]); s.hline(2, 9, 12, R[1]); s.px(2, 11, R[4])              # patka
    s.px(6, 0, R[5]); s.px(5, 1, R[4]); s.px(6, 1, R[5]); s.px(7, 1, R[3])           # hvězdička


def _orb(s, R):
    """Koule na trojnožce (ramena – „balvany“)."""
    for y in range(0, 10):                                                            # koule bez ditheru: hladký kov
        for x in range(12):
            dx, dy = (x + .5 - 6) / 4.5, (y + .5 - 5) / 4.5
            d2 = dx * dx + dy * dy
            if d2 > 1: continue
            v = 0.25 + 0.75 * max(0.0, -dx * 0.55 - dy * 0.55 + math.sqrt(1 - d2) * 0.62)
            s.px(x, y, R[int(np.clip(round(v * 5), 1, 5))])
    s.px(4, 2, R[5]); s.px(3, 3, R[5])
    s.hline(3, 8, 10, R[3]); s.px(3, 11, R[3]); s.px(8, 11, R[1]); s.vline(5, 10, 12, R[3]); s.vline(6, 10, 12, R[1])
    s.hline(4, 7, 12, R[2])


def _dumbbell(s, R):
    """Jednoručka na stojánku (ruce)."""
    for hx in (1, 8):                                                                 # kotouče
        for y in range(2, 9):
            for x in range(hx, hx + 3):
                col = R[4] if x == hx else R[3] if x == hx + 1 else R[1]
                if y in (2, 8): col = R[2] if y == 8 else R[4]
                s.px(x, y, col)
    s.hline(4, 7, 4, R[5]); s.hline(4, 7, 5, R[3]); s.hline(4, 7, 6, R[2])           # rukojeť
    s.px(1, 2, R[5])
    s.vline(5, 9, 11, R[3]); s.vline(6, 9, 11, R[1]); s.hline(4, 7, 12, R[2])


def _star(s, R):
    """Pěticípá hvězda (střed těla)."""
    pts = []
    for i in range(10):
        a = -math.pi / 2 + i * math.pi / 5
        r = 5.6 if i % 2 == 0 else 2.4
        pts.append((6 + r * math.cos(a), 5.6 + r * math.sin(a)))

    def inside(px_, py_):
        c_ = False
        for i in range(10):
            (x1, y1), (x2, y2) = pts[i], pts[(i + 1) % 10]
            if (y1 > py_) != (y2 > py_) and px_ < (x2 - x1) * (py_ - y1) / (y2 - y1) + x1:
                c_ = not c_
        return c_
    for y in range(0, 11):
        for x in range(12):
            if inside(x + .5, y + .5):
                s.px(x, y, _shade(R, x, y, 6, 5, base=0.8 - (y - 5) * 0.02))
    s.px(5, 3, R[5]); s.px(5, 4, R[5])
    _stem(s, R, 10)


def _shield(s, R):
    """Štít s pruhem (ostatní cviky)."""
    for y in range(1, 11):
        hw = 4.5 if y < 6 else 4.5 - (y - 5) * 0.85
        for x in range(12):
            if abs(x + .5 - 6) <= hw:
                s.px(x, y, _shade(R, x, y, 6, hw))
    for y in range(2, 10):
        if abs(6.0 - 6) <= 4: s.px(6, y, R[1]); s.px(5, y, R[4])
    s.hline(2, 9, 1, R[5])
    _stem(s, R, 11)


SHAPES = {"cup": _cup, "wings": _wings, "pillar": _pillar, "orb": _orb, "dumbbell": _dumbbell, "star": _star, "shield": _shield}


def trophy(metal, shape="cup"):
    """Trofej: tvar podle partie (cup hrudník, wings záda, pillar nohy, orb ramena, dumbbell ruce, star střed těla,
    shield ostatní), kov podle počtu rekordů. Světlo zleva shora, dřevěný podstavec se štítkem."""
    R = METALS[metal]
    s = Spr(TROPHY_W, TROPHY_H)
    _plinth(s, R)
    SHAPES[shape](s, R)
    if metal == "gold" and shape == "cup":
        s.px(6, 5, R[5]); s.px(5, 5, R[4]); s.px(7, 5, R[4]); s.px(6, 4, R[4]); s.px(6, 6, R[4])
    return selout(s, 0.55, 0.85)


def bed(W=38, H=62):
    """Postel u zadní zdi: čelo z tmavého dřeva se sloupky, polštář, prošívaná deka se záplatami, pelest."""
    s = Spr(W, H)
    for y in range(0, 12):                                                             # čelo
        for x in range(W):
            post = x < 4 or x >= W - 4
            if post:
                col = WOOD[4] if x in (0, W - 4) else WOOD[3] if x < 4 else WOOD[2]
                if y < 2: col = WOOD[5] if x < 4 else WOOD[3]
            else:
                col = DWOOD[3] if (x // 5) % 2 else DWOOD[4]
                if y < 2: col = WOOD[4]
                if y == 11: col = DWOOD[1]
            s.px(x, y, col)
    for y in range(12, H - 6):                                                         # matrace / deka
        for x in range(2, W - 2):
            s.px(x, y, LINEN[1] if x < W // 2 else LINEN[0])
    for y in range(13, 24):                                                            # polštář
        for x in range(6, W - 6):
            dx = (x + .5 - W / 2) / (W / 2 - 6); dy = (y + .5 - 18.5) / 5.5
            if dx * dx * 0.6 + dy * dy <= 1:
                edge = dx * dx * 0.6 + dy * dy > 0.72
                s.px(x, y, LINEN[0] if edge and dy > 0 else _pick(LINEN, 0.98 - (dx + 1) * 0.25 - max(0, dy) * 0.25, x, y))
    for y in range(24, H - 6):                                                         # deka s prošitím a záplatami
        for x in range(2, W - 2):
            u = (x - 2) / (W - 5)
            v = 0.85 - u * 0.5 - (0.12 if y == 24 else 0)
            cell = ((x - 2) // 8, (y - 24) // 8)
            col = _pick(QUILT, max(0.0, v), x, y)
            if (cell[0] + cell[1]) % 3 == 1:
                col = _pick(QUILT2, max(0.0, v - 0.1), x, y)
            if (x - 2) % 8 == 0 or (y - 24) % 8 == 0:
                col = QUILT[1] if (x + y) % 2 else QUILT[2]                            # prošití
            if y in (24, 25):
                col = LINEN[3] if y == 24 else LINEN[2]                                # přehnutý okraj prostěradla
            s.px(x, y, col)
    for y in range(24, H - 6):                                                         # boky deky do stínu
        s.px(2, y, QUILT[3]); s.px(W - 3, y, QUILT[0])
    for y in range(H - 6, H):                                                          # pelest
        for x in range(W):
            col = WOOD[4] if y == H - 6 else WOOD[3] if x < W // 2 else WOOD[2]
            if x < 3 or x >= W - 3: col = WOOD[3] if x < 3 else WOOD[1]
            if y == H - 1: col = DWOOD[1]
            s.px(x, y, col)
    return selout(s, 0.5, 0.85)


def chest(W=28, H=24):
    """Truhla: klenuté víko (horní plocha), čelo z prken, železné pásy, mosazný zámek."""
    s = Spr(W, H)
    for y in range(H):
        for x in range(W):
            if y < 10:                                                                 # klenuté víko
                if y == 0 and (x < 2 or x >= W - 2): continue
                v = 1.0 - abs(y - 3) * 0.07 - x / W * 0.4
                col = _pick(WOOD, max(0.0, min(1.0, v)), x, y)
                if y == 9: col = DWOOD[1]
            else:
                col = WOOD[3] if (y - 10) // 4 % 2 == 0 else WOOD[2]
                if (y - 10) % 4 == 3: col = WOOD[1]
                if x > W * 0.65: col = DWOOD[4] if col is WOOD[3] else DWOOD[3]
                if y == H - 1: col = DWOOD[1]
            s.px(x, y, col)
    for bx in (4, W - 6):                                                              # železné pásy
        for y in range(H):
            for x in (bx, bx + 1):
                s.px(x, y, IRON[4] if x == bx and y < 10 else IRON[3] if x == bx else IRON[2])
        s.px(bx, 12, IRON[6]); s.px(bx, 19, IRON[5])                                   # nýty
    s.rect(W // 2 - 3, 8, W // 2 + 2, 14, BRASS[3])                                     # zámek
    s.hline(W // 2 - 3, W // 2 + 2, 8, BRASS[4]); s.vline(W // 2 + 2, 9, 14, BRASS[1])
    s.px(W // 2 - 1, 11, DWOOD[0]); s.px(W // 2 - 1, 12, DWOOD[0])
    return selout(s, 0.5, 0.85)


def nightstand(W=14, H=24):
    """Noční stolek s lampičkou (stínidlo svítí)."""
    s = Spr(W, H)
    for y in range(12, H):
        for x in range(W):
            col = WOOD[4] if y < 15 else WOOD[3] if x < W // 2 else WOOD[2]
            if y == 14: col = WOOD[1]
            if y == 19: col = DWOOD[2]
            if y == H - 1: col = DWOOD[1]
            s.px(x, y, col)
    s.px(W // 2, 17, BRASS[4])                                                         # úchytka šuplíku
    s.vline(W // 2, 6, 12, BRASS[2]); s.hline(W // 2 - 2, W // 2 + 2, 12, BRASS[3])
    for y in range(0, 7):                                                              # stínidlo
        hw = 2 + y * 0.6
        for x in range(W):
            if abs(x + .5 - W / 2) <= hw:
                s.px(x, y, LAMP[2] if x + .5 < W / 2 else LAMP[1] if y < 5 else LAMP[0])
    return selout(s, 0.55, 0.9)


def dumbbell_rack(W=30, H=30):
    """Stojan s jednoručkami: ocelový rám se dvěma patry, na každém dvě jednoručky (kulaté litinové hlavy, chromová rukojeť)."""
    s = Spr(W, H)
    HEAD = [c(0x0C0C10), c(0x1C1C24), c(0x30303C), c(0x4A4A58), c(0x6E6E80)]
    for x in (1, 2, W - 3, W - 2):                                                     # nohy rámu
        for y in range(2, H):
            s.px(x, y, IRON[4] if x in (1, W - 3) else IRON[2])
    for y0 in (13, H - 3):                                                             # police
        for x in range(1, W - 1):
            s.px(x, y0, IRON[5]); s.px(x, y0 + 1, IRON[3]); s.px(x, y0 + 2, IRON[1])

    def dumbbell(x0, by, r):
        cy = by - r
        for hx in (x0 + r, x0 + 3 * r + 3):                                            # dvě hlavy
            sphere(s, hx, cy, r, r + 0.4, HEAD, amb=0.3)
        for x in range(int(x0 + 2 * r), int(x0 + 2 * r) + 3):                                 # rukojeť
            s.px(x, cy - 1, IRON[6]); s.px(x, cy, IRON[4])
    dumbbell(4, 13, 2.6); dumbbell(16, 13, 2.6)
    dumbbell(3, H - 3, 3.2); dumbbell(15, H - 3, 3.2)
    return selout(s, 0.5, 0.85)


def weight_bench(W=40, H=40):
    """Rovná lavice s osou na stojanech: koženkový sedák (pohled shora), ocelový rám, osa s kotouči přes stojany."""
    s = Spr(W, H)
    LEATH = [c(0x1A0A0C), c(0x3A1418), c(0x5E2026), c(0x8A3236), c(0xB04A48)]
    cx = W // 2
    for y in range(10, H - 3):                                                         # sedák
        for x in range(cx - 5, cx + 5):
            v = 0.9 - (x - (cx - 5)) / 10 * 0.6 - (0.15 if y in (10, H - 4) else 0)
            s.px(x, y, _pick(LEATH, max(0.0, v), x, y))
    for y in range(H - 3, H):                                                          # nohy
        for x in (cx - 4, cx - 3, cx + 2, cx + 3):
            s.px(x, y, IRON[3] if x < cx else IRON[1])
    for x in (cx - 8, cx + 7):                                                         # stojany
        for y in range(4, 14):
            s.px(x, y, IRON[5] if x < cx else IRON[3]); s.px(x + 1, y, IRON[2])
    for x in range(0, W):                                                              # osa
        s.px(x, 5, IRON[6] if x < cx else IRON[5]); s.px(x, 6, IRON[3])
    for (x0, k) in ((1, 0), (W - 7, 1)):                                               # kotouče (bokem)
        for x in range(x0, x0 + 6):
            for y in range(0, 12):
                if (x - x0) in (2, 3) and y in (5, 6): continue
                col = IRON[2] if (x - x0) % 3 == 0 else IRON[1]
                if y == 0 or (x - x0) == 0: col = IRON[3]
                if k and (x - x0) == 5: col = IRON[0]
                s.px(x, y, col)
    return selout(s, 0.5, 0.85)


def wardrobe(W=28, H=46):
    """Šatní skříň: dvoukřídlá, rámované dveře, mosazné úchytky, římsa nahoře."""
    s = Spr(W, H)
    for y in range(H):
        for x in range(W):
            if y < 4:
                col = WOOD[5] if y == 0 else WOOD[4] if y < 3 else WOOD[1]
            else:
                door = x < W // 2
                col = WOOD[3] if door else WOOD[2]
                fx = x if door else x - W // 2
                fw = W // 2
                if fx in (0, fw - 1) or y in (4, H - 3) or (y - 6) % 18 in (0,) and 2 < fx < fw - 3:
                    col = WOOD[4] if door and (fx == 0 or y == 4) else WOOD[1]
                if y >= H - 2: col = DWOOD[1]
            s.px(x, y, col)
    s.px(W // 2 - 3, H // 2, BRASS[4]); s.px(W // 2 + 2, H // 2, BRASS[3])
    return selout(s, 0.5, 0.85)


def desk(W=32, H=24):
    """Psací stůl: deska, otevřený tréninkový deník s tužkou, hrnek, šuplíky."""
    s = Spr(W, H)
    for y in range(H):
        for x in range(W):
            if y < 12:
                col = WOOD[4] if (x // 8) % 2 == 0 else WOOD[3]
                if y == 0: col = WOOD[5]
                if y == 11: col = WOOD[1]
            elif x < 12 or x >= W - 3:
                col = WOOD[3] if x < 12 else WOOD[1]
                if x < 12 and y in (16, 20): col = DWOOD[2]
                if y == H - 1: col = DWOOD[1]
            elif y < 14:
                col = WOOD[2]
            else:
                continue
            s.px(x, y, col)
    s.px(6, 14, BRASS[4]); s.px(6, 18, BRASS[4]); s.px(6, 22, BRASS[3])
    s.rect(9, 2, 23, 9, LINEN[3]); s.vline(16, 2, 9, LINEN[0])                         # deník
    for y in (4, 6, 8):
        s.hline(10, 14, y, LINEN[1]); s.hline(18, 22, y, LINEN[1])
    s.px(19, 4, c(0xB83A30)); s.px(20, 4, c(0xB83A30))                                 # červená značka – rekord
    s.line(22, 1, 26, 6, c(0xE0B032))                                                  # tužka
    s.rect(26, 2, 29, 6, c(0xD8DCE4)); s.hline(26, 29, 2, c(0xFFFFFF)); s.px(30, 4, c(0xA8ACB6))   # hrnek
    s.rect(27, 3, 28, 3, c(0x5A3A24))
    return selout(s, 0.5, 0.85)


def chair(W=12, H=16):
    """Židle čelem ke stolu (vidíme opěradlo)."""
    s = Spr(W, H)
    for y in range(H):
        for x in range(W):
            if y < 7:
                if x in (0, 1, W - 2, W - 1) or y in (0, 1, 4):
                    s.px(x, y, WOOD[4] if y < 2 or x < 2 else WOOD[2])
            elif y < 10:
                s.px(x, y, WOOD[3] if x < W // 2 else WOOD[2])
            elif x in (1, W - 2):
                s.px(x, y, DWOOD[3])
    return selout(s, 0.5, 0.85)


def plant(W=14, H=24, seed=0):
    """Pokojová rostlina v terakotovém květináči: listy jako koule s ditherem."""
    s = Spr(W, H)
    for y in range(H - 8, H):                                                          # květináč
        hw = 4.5 - (y - (H - 8)) * 0.25
        for x in range(W):
            dx = x + .5 - W / 2
            if abs(dx) <= hw:
                col = _pick(CLAY, 0.85 - (dx + hw) / (2 * hw) * 0.6, x, y)
                if y == H - 8: col = CLAY[3]
                s.px(x, y, col)
    rng = np.random.default_rng(40 + seed)
    for i in range(7):
        cx = W / 2 + rng.uniform(-3.5, 3.5); cy = H - 10 - rng.uniform(0, 11)
        sphere(s, cx, cy, rng.uniform(2.4, 3.4), rng.uniform(2.2, 3.0), LEAF, amb=0.25)
    return selout(s, 0.5, 0.85)


def shelf_unit(W=78, H=60, rows=(26, 54)):
    """Nástěnná police na trofeje: rám ze světlého dubu, tmavá zadní stěna, dvě desky (horní hrana = pata trofejí)."""
    s = Spr(W, H)
    for y in range(H):
        for x in range(W):
            side = x < 4 or x >= W - 4
            top = y < 4
            if side or top:
                col = WOOD[5] if (y == 0 or x == 0) else WOOD[4] if (x < 4 or y < 4) and x < W - 4 else WOOD[2]
                if x == W - 1: col = WOOD[1]
            else:
                col = DWOOD[2] if (x // 6) % 2 else DWOOD[3]                            # zadní stěna
                if y < 7: col = DWOOD[1]                                                 # stín pod horní deskou
            s.px(x, y, col)
    for ry in rows:                                                                    # desky: horní hrana ry, tloušťka 3
        for x in range(2, W - 2):
            s.px(x, ry, WOOD[5] if x < W - 6 else WOOD[3])
            s.px(x, ry + 1, WOOD[4]); s.px(x, ry + 2, WOOD[1])
        for x in range(4, W - 4):
            if ry + 3 < H: s.px(x, ry + 3, DWOOD[0])                                     # stín pod deskou
    for bx in (10, W // 2, W - 11):                                                    # konzole
        s.px(bx, H - 1, BRASS[2]); s.px(bx, H - 2, BRASS[3])
    return selout(s, 0.55, 0.85)


def window(W=28, H=34):
    """Okno se čtyřmi tabulkami, dřevěným rámem a záclonami po stranách; za ním den a kopce."""
    s = Spr(W, H)
    for y in range(H):
        for x in range(4, W - 4):
            if y < 2 or y >= H - 4 or x in (4, 5, W - 6, W - 5) or x in (W // 2 - 1, W // 2) or y in (H // 2 - 2, H // 2 - 1):
                col = WOOD[4] if (y < 2 or x in (4, 5)) else WOOD[2]
                if y >= H - 4: col = WOOD[5] if y == H - 4 else WOOD[3]                  # parapet
            else:
                t = y / H
                col = SKY[2] if t < 0.25 else SKY[1] if t < 0.5 else SKY[0]
                hill = H * 0.62 + math.sin(x * 0.45) * 2.2
                if y > hill: col = c(0x4C8636) if y < hill + 2 else c(0x346228)
                if (x + y) % 9 == 0 and t < 0.4: col = SKY[2]
            s.px(x, y, col)
    for y in range(0, H - 3):                                                          # záclony
        for x in list(range(0, 6)) + list(range(W - 6, W)):
            k = x if x < 6 else W - 1 - x
            wave = (y + (3 if x < 6 else 0)) % 6 < 3
            col = CURTAIN[3] if k > 3 and wave else CURTAIN[2] if k > 1 else CURTAIN[1]
            if x >= W - 6: col = CURTAIN[2] if k > 3 and wave else CURTAIN[1] if k > 1 else CURTAIN[0]
            s.px(x, y, col)
    s.hline(0, W - 1, 0, BRASS[3])                                                     # garnýž
    return selout(s, 0.55, 0.85)


def picture(W=22, H=18):
    """Obrázek v rámu: hory při západu slunce."""
    s = Spr(W, H)
    for y in range(H):
        for x in range(W):
            if x < 2 or y < 2 or x >= W - 2 or y >= H - 2:
                col = BRASS[3] if (x < 2 or y < 2) and x < W - 2 and y < H - 2 else BRASS[1]
            else:
                t = (y - 2) / (H - 4)
                col = c(0xF0B070) if t < 0.3 else c(0xD8785A) if t < 0.55 else c(0x6A4A6E)
                ridge = 9 - abs(x - 9) * 0.7 + (2 if x > 12 else 0) * 0.5
                if y > ridge + 2: col = c(0x3A2E48) if x < 9 else c(0x2A2236)
                if 12 <= x <= 14 and 4 <= y <= 6 and (x - 13) ** 2 + (y - 5) ** 2 <= 2: col = c(0xFFF0C0)
            s.px(x, y, col)
    return selout(s, 0.6, 0.9)


def round_rug(img, cx, cy, rx, ry):
    """Kulatý pletený koberec: soustředné prstence, zlatý lem."""
    for y in range(int(cy - ry) - 1, int(cy + ry) + 2):
        for x in range(int(cx - rx) - 1, int(cx + rx) + 2):
            d = math.hypot((x + .5 - cx) / rx, (y + .5 - cy) / ry)
            if d > 1: continue
            ring = int(d * 7)
            if d > 0.93: col = RUGR[0]
            elif d > 0.86: col = RUGG[1] if (x + y) % 2 else RUGG[0]
            elif ring % 2: col = RUGR[2] if (x // 2 + y) % 3 else RUGR[1]
            else: col = RUGR[3] if (x + y // 2) % 3 else RUGR[2]
            if d < 0.16: col = RUGG[2] if (x + y) % 2 else RUGG[1]
            img[y, x] = col


def doormat(img, x0, y0, x1, y1):
    for y in range(y0, y1):
        for x in range(x0, x1):
            e = min(x - x0, x1 - 1 - x, y - y0, y1 - 1 - y)
            img[y, x] = c(0x3A2A18) if e == 0 else c(0x8A6A3A) if (x + y) % 3 else c(0x6E5430)
