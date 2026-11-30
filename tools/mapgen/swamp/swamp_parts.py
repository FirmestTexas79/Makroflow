"""
Díly Bludné bažiny (Akt II, docs/adr/0125): alchymistická věž Charmirry, mrtvé stromy s vousy lišejníku,
orobinec, svítící houby, kořeny, runový kámen, ukazatel. Stejný styl jako jezero: světlo shora zleva,
rampy tmavá → světlá, každý díl má vlastní obrys.
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
for d in ("ashplain", "orchard", "lake", "tower"):
    sys.path.insert(0, os.path.join(HERE, "..", d))
from pix import Spr, c, outline, blobs  # noqa: E402

K = c(0x140C18)
# vlhký, zelenošedý kámen věže (válec – světlo zleva)
TSTONE = [c(0x1E1E2A), c(0x2C2E3C), c(0x3E4252), c(0x525868), c(0x6A7282), c(0x8A92A0), c(0xAAB2BC)]
MORT = c(0x161620)
SLATE = [c(0x1A1628), c(0x2A2240), c(0x3C3058), c(0x524274), c(0x6E5A92), c(0x8C78AE)]
WOOD = [c(0x24160E), c(0x3A2416), c(0x56361F), c(0x74502E), c(0x966C42), c(0xB48C5C)]
BRASS = [c(0x4A2C14), c(0x8A5E22), c(0xC8962E), c(0xF0C860), c(0xFFF0B0)]
IVY = [c(0x10241A), c(0x1A3826), c(0x285234), c(0x3C7044), c(0x5A9058)]
MOSSC = [c(0x22381E), c(0x34522A), c(0x4C7036), c(0x6C9046)]
LICHEN = [c(0x4E5A44), c(0x6E7A5C), c(0x909C78), c(0xB4BE98)]
GLOW_W = [c(0x3A1A5A), c(0x6E38A8), c(0xB070E8), c(0xE6C8FF), c(0xFFF6FF)]     # fialové světlo v oknech
GLOW_T = [c(0x0E3A3A), c(0x1A6E66), c(0x3EB4A0), c(0xA0F0DC), c(0xF0FFF8)]     # tyrkysové světlo
DEAD = [c(0x1C1418), c(0x2E2228), c(0x46363A), c(0x5E4C4E), c(0x7A6664)]
SHROOM = [c(0x1A4A4A), c(0x2A8A80), c(0x5CD8C4), c(0xC0FFF0)]
CATTAIL = [c(0x2A1A10), c(0x4A2E18), c(0x6E4626), c(0x8E6234)]
REED = [c(0x1E3220), c(0x2E4A2C), c(0x46683C), c(0x66884C), c(0x8EAA66)]


def _h(x, y, s=0):
    return ((x * 73856093) ^ (y * 19349663) ^ (s * 83492791)) & 0xFFFF


def ramp_v(r, v, x, y):
    """Barva z rampy podle v 0..1 s uspořádaným ditherem (2 × 2)."""
    v = max(0.0, min(1.0, v)) * (len(r) - 1)
    i = int(v); f = v - i
    if i >= len(r) - 1:
        return r[-1]
    th = (0.25, 0.75, 1.0, 0.5)[(x % 2) + 2 * (y % 2)]
    return r[i + 1] if f > th * 0.9 else r[i]


def alchemy_tower():
    """
    Věž Charmirry 64 × 140: kulatá kamenná věž lehce nakloněná doprava (kvádry po obvodu válce, ke krajům užší),
    kuželová břidlicová střecha s vikýřem a korouhvičkou se srpkem, komín, tři okna se světlem (dvě fialová,
    jedno tyrkysové), balkonek s lahvičkami, dřevěná přístavba se sušícími se bylinami, kulaté dveře s mosazným
    kruhem, lucerna, kořeny, břečťan a mech u paty.
    """
    W, H = 64, 140
    s = Spr(W, H)
    base_y = H - 6
    top_y = 42                                         # začátek střechy
    cx0 = 30                                           # osa věže u paty
    lean = 0.035                                       # náklon doprava (px na řádek nahoru)
    R = 19

    def axis(y): return cx0 + (base_y - y) * lean

    # ── tělo věže: kvádry po obvodu válce ──
    rows = []
    y = base_y
    while y > top_y + 4:
        h = 5 if (y // 5) % 3 else 6
        rows.append((y - h, y)); y -= h
    for ri, (y0, y1) in enumerate(rows):
        off = 0.11 * (ri % 2)
        for yy in range(y0, y1 + 1):
            ax = axis(yy)
            r = R + (1 if yy > base_y - 8 else 0) + (1 if yy > base_y - 3 else 0)     # rozšířená pata
            for x in range(int(ax - r), int(ax + r) + 1):
                u = (x + 0.5 - ax) / r
                if abs(u) > 1: continue
                th = math.asin(u)
                k = (th / 0.52 + off * 10 + 0.37 * (ri % 3)) % 1.0                   # kvádr podle úhlu
                light = 0.5 - 0.42 * u - 0.12 * u * u
                v = 0.18 + 0.6 * light + 0.06 * ((_h(int(th * 9 + off * 50), ri) % 7) / 7 - 0.5)
                if yy == y0 or k < 0.05 * (1 + abs(u) * 1.5):
                    col = MORT
                else:
                    if yy == y0 + 1: v += 0.08
                    if yy == y1: v -= 0.1
                    col = ramp_v(TSTONE, v, x, yy)
                s.px(x, yy, col)
    # vlhké pruhy a mech na stinné straně
    for x in range(W):
        for yy in range(top_y + 6, base_y + 1):
            ax = axis(yy)
            u = (x + 0.5 - ax) / R
            if 0.45 < u < 1 and s.opaque(x, yy) and _h(x, yy // 3) % 5 == 0:
                s.px(x, yy, MOSSC[1 if _h(x, yy) % 2 else 0])
    # ── přístavba vlevo: prkenná kůlna se střechou z prken a sušícími se bylinami ──
    sx0, sx1, sy0 = 2, 14, base_y - 30
    for yy in range(sy0, base_y + 1):
        for x in range(sx0, sx1 + 1):
            k = (x - sx0) % 3
            s.px(x, yy, WOOD[1] if k == 2 else WOOD[3] if k == 0 else WOOD[2])
    for i in range(7):                                                               # šikmá stříška
        s.hline(sx0 - 2 + i // 3, sx1 + 2, sy0 - 1 - i // 2 * 0, WOOD[4]) if i == 0 else None
    for x in range(sx0 - 2, sx1 + 4):
        yy = sy0 - 1 - int((x - sx0 + 2) * 0.35)
        s.px(x, yy, WOOD[4]); s.px(x, yy + 1, WOOD[2]); s.px(x, yy + 2, K)
    for (hx, col) in ((5, MOSSC[3]), (9, c(0xB45A8A)), (12, MOSSC[2])):                # svazky bylin pod stříškou
        for k in range(4): s.px(hx, sy0 + 2 + k, col if k else c(0xB49A70))
        s.px(hx - 1, sy0 + 5, col); s.px(hx + 1, sy0 + 5, col)
    s.rect(sx0 + 3, base_y - 12, sx0 + 8, base_y - 1, WOOD[0])                       # dvířka kůlny
    s.px(sx0 + 7, base_y - 6, BRASS[3])
    # ── okna se světlem ──
    def window(yy0, h, col, arch=True):
        ax = axis(yy0 + h / 2)
        x0 = int(ax - 3); x1 = int(ax + 3)
        for yy in range(yy0 - 2, yy0 + h + 2):
            for x in range(x0 - 2, x1 + 3):
                inner = x0 <= x <= x1 and yy0 <= yy < yy0 + h
                if arch and yy < yy0 + 3:
                    d = ((x + 0.5 - (ax + 0.5)) / 3.6) ** 2 + ((yy - (yy0 + 3)) / 3.0) ** 2
                    inner = inner and d <= 1
                    frame = d <= 1.9 and not inner and yy >= yy0 - 2
                else:
                    frame = not inner and (x0 - 2 <= x <= x1 + 2) and (yy0 - 2 <= yy < yy0 + h + 2)
                if inner:
                    t = (yy - yy0) / h
                    s.px(x, yy, col[3] if (x == x0 + 1 and t < 0.6) else col[2] if t < 0.75 else col[1])
                elif frame:
                    s.px(x, yy, TSTONE[5] if x < ax else TSTONE[3])
        for yy in range(yy0, yy0 + h): s.px(int(ax), yy, col[0])                     # příčle
        s.hline(x0, x1, yy0 + h // 2, col[0])
        s.hline(x0 - 3, x1 + 3, yy0 + h + 2, TSTONE[5])                              # parapet
        s.hline(x0 - 3, x1 + 3, yy0 + h + 3, TSTONE[2])
    window(64, 10, GLOW_W)
    window(92, 9, GLOW_T)
    # lahvičky na parapetu tyrkysového okna
    ax = axis(103)
    for (dx, col) in ((-4, c(0xD84A6A)), (-2, c(0x5ABCF0)), (3, c(0x8AE070))):
        s.px(int(ax + dx), 103, col); s.px(int(ax + dx), 102, col); s.px(int(ax + dx), 101, c(0xB49A70))
    # ── balkonek s dřevěným zábradlím (pod horním oknem) ──
    by = 78; bax = axis(by)
    for x in range(int(bax - 12), int(bax + 13)):
        s.px(x, by, WOOD[4]); s.px(x, by + 1, WOOD[2]); s.px(x, by + 2, K)
        if (x - int(bax)) % 4 == 0:
            for k in range(1, 5): s.px(x, by - k, WOOD[3])
    s.hline(int(bax - 12), int(bax + 12), by - 5, WOOD[4])
    for (dx, dy) in ((-14, 3), (13, 3)):                                              # konzoly
        for k in range(4): s.px(int(bax + dx + (k if dx < 0 else -k) * 0.5), by + dy + k, WOOD[1])
    # ── kulaté dveře s mosazným kruhem a schůdky ──
    dax = axis(base_y - 6)
    for yy in range(base_y - 17, base_y + 1):
        for x in range(int(dax - 7), int(dax + 8)):
            d = ((x + 0.5 - dax) / 6.5) ** 2 + ((yy - (base_y - 10)) / 8.0) ** 2
            if yy >= base_y - 10 and abs(x + 0.5 - dax) <= 6.5 or d <= 1:
                k = int(x - dax + 7) % 3
                s.px(x, yy, WOOD[1] if k == 0 else WOOD[3] if k == 1 else WOOD[2])
            elif d <= 1.45 or (yy >= base_y - 10 and abs(x + 0.5 - dax) <= 8):
                s.px(x, yy, TSTONE[5] if x < dax else TSTONE[3])                       # kamenné ostění
    for k in range(3):
        s.hline(int(dax - 6), int(dax + 6), base_y - 15 + k * 5, BRASS[1])            # kování
    for (dx, dy) in ((3, -7), (4, -7), (4, -6), (3, -5), (2, -6)):
        s.px(int(dax + dx), base_y + dy, BRASS[3] if dx == 4 else BRASS[2])           # mosazný kruh
    for (i, w) in enumerate((10, 12)):                                               # schůdky
        s.hline(int(dax - w), int(dax + w), base_y + 1 + i * 2, TSTONE[5])
        s.hline(int(dax - w), int(dax + w), base_y + 2 + i * 2, TSTONE[2])
    # lucerna na háku vpravo od dveří
    lx = int(dax + 11); ly = base_y - 18
    s.hline(lx - 2, lx, ly - 2, K); s.px(lx, ly - 1, K)
    for yy in range(ly, ly + 5):
        for x in range(lx - 1, lx + 2): s.px(x, yy, GLOW_W[3] if yy in (ly + 1, ly + 2) else BRASS[1])
    s.px(lx, ly + 1, GLOW_W[4])
    # ── kořeny a břečťan u paty, plíživé po stěně ──
    for (x0, ln, d) in ((int(axis(base_y) - R), 7, -1), (int(axis(base_y) + R), 6, 1), (int(axis(base_y) - 8), 4, -1)):
        for k in range(ln):
            s.px(x0 + d * k, base_y - (1 if k < 2 else 0) + k // 3, WOOD[2] if k % 2 else WOOD[1])
    for (x0, y0, ln) in ((int(axis(110) - 15), 110, 26), (int(axis(70) + 12), 70, 30), (int(axis(124) + 6), 124, 12)):
        for k in range(ln):
            x = x0 + int(2.2 * math.sin(k * 0.5)); yy = y0 + k
            if s.opaque(x, yy):
                s.px(x, yy, IVY[2 + (k % 3 == 0)])
                if k % 3 == 1: s.px(x - 1, yy, IVY[3]); s.px(x + 1, yy + 1, IVY[1])
    # ── kuželová střecha z břidlic ──
    rtop = 2
    for yy in range(rtop, top_y + 7):
        t = (yy - rtop) / (top_y + 6 - rtop)
        ax = axis(top_y) + (1 - t) * 2.5
        r = 3 + t * (R + 4) + (2 if yy > top_y + 2 else 0)
        row = int((yy - rtop) // 3)
        for x in range(int(ax - r), int(ax + r) + 1):
            u = (x + 0.5 - ax) / r
            if abs(u) > 1: continue
            k = ((math.asin(u) / 0.32) + 0.5 * (row % 2)) % 1.0
            v = 0.62 - 0.45 * u - 0.15 * u * u
            col = ramp_v(SLATE, v, x, yy)
            if (yy - rtop) % 3 == 2 or k < 0.1: col = SLATE[0] if v < 0.5 else SLATE[1]
            if yy > top_y + 3: col = ramp_v(SLATE, v - 0.15, x, yy)                 # podhled okraje
            s.px(x, yy, col)
    # vikýř s kulatým okénkem (tyrkysové světlo)
    vax = axis(top_y) - 2; vy = 26
    for yy in range(vy, vy + 9):
        for x in range(int(vax - 5), int(vax + 6)):
            if yy < vy + 3 and abs(x + 0.5 - vax) > (yy - vy) * 2 + 1: continue
            s.px(x, yy, SLATE[4] if x < vax else SLATE[2])
    s.ellipse(vax + 0.5, vy + 5, 2.2, 2.2, GLOW_T[2]); s.px(int(vax), vy + 4, GLOW_T[4])
    # komín z cihel vpravo
    chx = int(axis(top_y) + 9)
    for yy in range(14, 30):
        for x in range(chx, chx + 5):
            s.px(x, yy, c(0x6A3A34) if (x + (yy // 2) % 2) % 3 else c(0x4A2A28) if yy % 2 else c(0x8A4C40))
    s.hline(chx - 1, chx + 5, 13, TSTONE[5]); s.hline(chx - 1, chx + 5, 14, TSTONE[3])
    # korouhvička se srpkem měsíce
    tx = int(axis(top_y) + 2.5)
    for yy in range(-4 + rtop + 4, rtop + 1): s.px(tx, yy, BRASS[2])
    s.vline(tx, 0, rtop, BRASS[2])
    for (dx, dy) in ((-2, 0), (-3, 1), (-3, 2), (-2, 3), (-1, 0), (-1, 3)):
        s.px(tx + dx, dy, BRASS[3] if dx == -3 else BRASS[2])
    s.hline(tx, tx + 3, 2, BRASS[1])
    # mech na okraji střechy
    for x in range(W):
        yy = top_y + 6
        if s.opaque(x, yy) and _h(x, 5) % 3 == 0:
            s.px(x, yy + 1, MOSSC[2]); s.px(x, yy + 2, MOSSC[1] if _h(x, 9) % 2 else MOSSC[0])
    return outline(s, K)


def dead_tree(seed=0, W=36, H=58):
    """Mrtvý bažinný strom: zkroucený kmen, holé větve a z nich visící vousy lišejníku."""
    s = Spr(W, H)
    r = np.random.default_rng(seed)
    cx = W // 2 + int(r.integers(-2, 3))
    # kmen (válec, mírně zkroucený)
    for yy in range(18, H - 1):
        ax = cx + 1.6 * math.sin(yy / 9 + seed)
        w = 3.2 + (H - yy) / 26 + (2 if yy > H - 5 else 0)
        for x in range(int(ax - w), int(ax + w) + 1):
            u = (x + 0.5 - ax) / w
            if abs(u) > 1: continue
            v = 0.55 - 0.45 * u
            s.px(x, yy, ramp_v(DEAD, v, x, yy))
            if _h(x, yy, seed) % 11 == 0: s.px(x, yy, DEAD[0])
    # větve
    def branch(x, yy, d, ln, up, thick, depth):
        for k in range(ln):
            x += d * 0.9; yy -= up * (1 - k / ln) + 0.25 * math.sin(k * 0.8 + seed)
            th = thick if k < ln * 0.5 else max(1, thick - 1)
            for t in range(th):
                s.px(int(x), int(yy) + t, DEAD[3] if t == 0 else DEAD[1])
            if depth > 0 and k in (ln // 2, ln - 2):                                   # odbočka
                branch(x, yy, d if k == ln - 2 else -d * 0.4 + d, max(3, ln // 2), up + 0.6, 1, depth - 1)
            if k % 3 == 1 and k > 1 and _h(int(x), int(yy), seed) % 3:                  # vousy lišejníku
                lv = int(5 + _h(int(x), int(yy), seed) % 9)
                for j in range(lv):
                    s.px(int(x), int(yy) + th + j, LICHEN[3 if j < 2 else 2 if j < lv - 3 else 1])
                    if j > 2 and j % 3 == 0: s.px(int(x) + 1, int(yy) + th + j, LICHEN[1])
    for (x0, y0, d, ln, up, th) in ((cx - 2, 26, -1, 13, 0.6, 2), (cx + 2, 22, 1, 12, 0.8, 2), (cx, 18, -1, 8, 1.3, 1), (cx + 1, 16, 1, 7, 1.5, 1)):
        branch(float(x0), float(y0), d, ln, up, th, 1)
    # kořeny
    for d in (-1, 1):
        for k in range(5):
            s.px(cx + d * (4 + k), H - 2 + (k // 3), DEAD[2] if k % 2 else DEAD[1])
    return outline(s, K)


def cattails(seed=0):
    """Orobinec 12 × 24: stébla a hnědé palice."""
    s = Spr(12, 24)
    r = np.random.default_rng(seed)
    for i in range(4):
        x0 = 2 + i * 2 + int(r.integers(0, 2)); h = int(r.integers(14, 22)); lean = r.uniform(-0.15, 0.15)
        for yy in range(23 - h, 24):
            x = int(x0 + (23 - yy) * lean)
            s.px(x, yy, REED[2 if i % 2 else 3])
        if i % 2 == 0:
            tx = int(x0 + h * lean)
            for yy in range(23 - h + 1, 23 - h + 6):
                s.px(tx, yy, CATTAIL[2]); s.px(tx + 1, yy, CATTAIL[1])
            s.px(tx, 23 - h + 1, CATTAIL[3])
    for i in range(3):                                                                # listy
        x0 = 1 + i * 4
        for k in range(10):
            s.px(x0 + k // 4 * (1 if i % 2 else -1), 23 - k, REED[1 + (k < 5)])
    return outline(s, K)


def glow_mushrooms(seed=0):
    """Shluk svítících hub 14 × 10 (tyrkysové klobouky)."""
    s = Spr(14, 10)
    for (x, y, r) in ((10, 5, 2.2), (4, 4, 3.0), (7, 7, 1.8)):                     # vzadu první
        for yy in range(int(y) + 1, 10):                                             # nožička
            s.px(int(x), yy, c(0xC8DCD4)); s.px(int(x) + 1, yy, c(0x8AA49C))
        for yy in range(int(y - r * 0.8), int(y) + 1):                               # klobouk: půlkopule
            for xx in range(int(x - r), int(x + r) + 2):
                u = (xx + 0.5 - (x + 0.5)) / r; vv = (yy + 0.5 - y) / (r * 0.8)
                if u * u + vv * vv <= 1 and yy <= y:
                    s.px(xx, yy, SHROOM[3] if u < -0.3 and vv < -0.2 else SHROOM[2] if u < 0.3 else SHROOM[1])
        s.hline(int(x - r), int(x + r) + 1, int(y) + 1, SHROOM[0])
    return outline(s, K)


def rune_stone():
    """Runový kámen 16 × 22: šedý menhir s vyrytou spirálou, která slabě svítí, mech na vrcholu."""
    s = Spr(16, 22)
    for yy in range(1, 21):
        w = 5.5 + 1.2 * math.sin(yy / 6) + (1 if yy > 17 else 0)
        for x in range(int(8 - w), int(8 + w) + 1):
            u = (x + 0.5 - 8) / w
            if abs(u) > 1: continue
            if yy < 4 and abs(u) > (yy / 4) ** 0.5: continue
            s.px(x, yy, ramp_v(TSTONE, 0.6 - 0.4 * u, x, yy))
    for k in range(28):
        a = k * 0.45; rr = 0.5 + k * 0.14
        s.px(int(8 + rr * math.cos(a)), int(11 + rr * math.sin(a)), GLOW_T[3] if k % 3 else GLOW_T[2])
    for x in range(4, 12): s.px(x, 2 + (x % 3 == 0), MOSSC[2])
    return outline(s, K)


def signpost():
    """Ukazatel 14 × 22: kůl a šipka „VĚŽ“ (bez písmen – jen tři čárky)."""
    s = Spr(14, 22)
    s.rect(6, 6, 7, 21, WOOD[2]); s.vline(6, 6, 21, WOOD[3])
    for yy in range(5, 10):
        for x in range(1, 12 - abs(yy - 7)):
            s.px(x, yy, WOOD[4] if yy == 5 else WOOD[3] if yy < 8 else WOOD[2])
    for x in (3, 5, 7): s.px(x, 7, WOOD[0])
    return outline(s, K)


def parts():
    return [alchemy_tower(), dead_tree(1), dead_tree(2, 30, 48), cattails(1), glow_mushrooms(), rune_stone(), signpost()]
