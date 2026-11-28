"""
Díly Mlžného jezera (Akt II, docs/adr/0122): rybářova chatrč na kůlech, sušák sítí, smuteční vrba,
potopená loďka, ostrůvek s mohylou, kamenné schody ze skály pod Ozvěnou.
Stejný styl jako sad a město: světlo shora zleva, rampy tmavá → světlá, každý prvek má vlastní obrys.
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "ashplain")); sys.path.insert(0, os.path.join(HERE, "..", "orchard"))
sys.path.insert(0, os.path.join(HERE, "..", "tower"))
from pix import Spr, c, outline, blobs  # noqa: E402
from pixart import K, STN, WD, GLASS, MOSS, stones, shingles, box_outline  # noqa: E402

# vybledlé, vodou a mlhou ošlehané dřevo (šedohnědé)
OLD = [c(0x2A2220), c(0x433834), c(0x5E524A), c(0x7C6E62), c(0x9C8E80), c(0xBCB0A0)]
# střecha z prken s mechem
ROOFW = [c(0x2C2624), c(0x463C36), c(0x62564C), c(0x7E7062), c(0x9E8E7C)]
WILLOW = [c(0x18342A), c(0x24483A), c(0x34604A), c(0x4A7C58), c(0x689A6C), c(0x94BC8C)]
NET = c(0xD8D2BE)
NET_D = c(0x8E8878)
FLOAT_R = c(0xD8483E)
FLOAT_W = c(0xF0ECE0)
LAMP = [c(0xFFF2B0), c(0xFFD27A), c(0xE89A3A)]


def _h(x, y, s=0):
    return ((x * 73856093) ^ (y * 19349663) ^ (s * 83492791)) & 0xFFFF


def planks_v(s, x0, x1, y0, y1, pal=OLD, seed=0, w=4):
    """Svislá prkna: světlá levá hrana, tmavá spára vpravo, sem tam suk a zašedlé místo."""
    for x in range(x0, x1 + 1):
        k = (x - x0) % w
        for y in range(y0, y1 + 1):
            col = pal[1] if k == w - 1 else pal[4] if k == 0 else pal[3]
            if k not in (0, w - 1) and _h(x, y, seed) % 23 == 0:
                col = pal[2]
            if _h(x // w, y, seed) % 61 == 0 and k == 1:
                col = pal[1]                                                      # suk
            s.px(x, y, col)
    for x in range(x0, x1 + 1, w):                                               # spodní hrany prken nerovné
        if _h(x, 0, seed) % 3 == 0:
            s.px(x + 1, y1, pal[2])


def fisher_hut():
    """
    Rybářova chatrč 52 × 50: na nízkých kůlech, prkenné stěny, sedlová střecha z prken s mechem a plechovým
    komínkem, okno se světlem, dveře na provaz, lucerna, síť s plováky na stěně, vesla opřená o zeď a lávka ke dveřím.
    """
    s = Spr(52, 50)
    # střecha z prken (řady jako šindele, širší dolů)
    rows = []
    for i, y in enumerate(range(5, 22, 3)):
        rows.append((y, 12 - i * 2, 39 + i * 2))
    shingles(s, rows, seed=3, pal=ROOFW)
    for (y, x0, x1) in rows:
        for dy in range(3):
            s.px(x0 - 1, y + dy, K); s.px(x1 + 1, y + dy, K)
        for x in range(x0, x1 + 1):                                               # mech na pár šindelích
            if _h(x, y, 7) % 9 == 0:
                s.px(x, y, MOSS[2]); s.px(x, y + 1, MOSS[1])
    s.hline(12, 39, 4, ROOFW[4]); s.hline(12, 39, 3, K)                           # hřebenáč
    s.hline(1, 50, 23, ROOFW[0]); s.hline(1, 50, 24, K)                           # okap
    # komínek z plechu, kouřovod nakřivo
    for y in range(0, 8):
        for x in range(33, 37):
            s.px(x, y, STN[3] if x == 33 else STN[2] if x < 36 else STN[1])
    s.hline(32, 37, 0, STN[4]); box_outline(s, 32, 0, 37, 8)
    # stěny z prken
    planks_v(s, 4, 47, 25, 41, seed=1)
    for y in range(25, 28):                                                       # stín pod okapem
        for x in range(4, 48):
            a = s.a[y, x]
            s.a[y, x, :3] = (a[:3] * (0.62 if y < 27 else 0.8)).astype(np.uint8)
    s.vline(4, 25, 41, OLD[2]); s.vline(47, 25, 41, OLD[0])
    # okno se světlem uvnitř
    s.rect(9, 29, 19, 36, OLD[1]); s.rect(10, 30, 18, 35, c(0x6E5A3A))
    s.rect(10, 30, 13, 32, LAMP[1]); s.rect(15, 30, 18, 32, LAMP[2]); s.rect(10, 33, 18, 35, c(0x8A6A3A))
    s.px(11, 30, LAMP[0]); s.vline(14, 30, 35, OLD[1]); s.hline(10, 18, 33, OLD[1])
    box_outline(s, 9, 29, 19, 36)
    s.hline(8, 20, 37, OLD[4]); s.hline(8, 20, 38, OLD[1])                         # parapet
    # dveře na provaz
    for y in range(28, 42):
        for x in range(24, 33):
            s.px(x, y, OLD[2] if (x - 24) % 3 else OLD[1])
    s.hline(24, 32, 31, OLD[1]); s.hline(24, 32, 38, OLD[1])
    s.line(25, 31, 31, 38, OLD[1])                                                # vzpěra Z
    box_outline(s, 23, 27, 33, 42)
    s.px(31, 34, c(0xC4A060)); s.px(31, 35, c(0x8A6A3A)); s.px(30, 36, c(0xC4A060))   # provazové madlo
    # lucerna u dveří
    s.rect(36, 29, 38, 33, c(0x2A2426)); s.px(37, 30, LAMP[0]); s.px(37, 31, LAMP[1]); s.px(37, 32, LAMP[2]); s.px(37, 28, K)
    # síť s plováky přes pravou stěnu
    for y in range(27, 40):
        for x in range(39, 47):
            if (x + y) % 3 == 0 or (x - y) % 3 == 0:
                s.px(x, y, NET if y < 34 else NET_D)
    for (x, y, col) in ((40, 28, FLOAT_R), (43, 28, FLOAT_W), (46, 29, FLOAT_R), (41, 39, FLOAT_W), (45, 38, FLOAT_R)):
        s.px(x, y, col); s.px(x, y + 1, c(0x7A2420) if col is FLOAT_R else c(0xA8A49A))
    # podlaha / lávka ke dveřím a kůly
    s.rect(2, 42, 49, 44, OLD[3]); s.hline(2, 49, 42, OLD[5]); s.hline(2, 49, 44, OLD[1])
    for x in range(2, 50, 5):
        s.vline(x, 42, 44, OLD[1])
    box_outline(s, 1, 41, 50, 45)
    for x in (4, 15, 36, 47):                                                     # kůly
        s.vline(x, 46, 49, OLD[2]); s.vline(x + 1, 46, 49, OLD[0])
    s.rect(22, 45, 34, 47, OLD[3]); s.hline(22, 34, 45, OLD[5]); box_outline(s, 21, 45, 35, 48)   # schůdek
    # dvě vesla opřená vlevo
    for i, x in enumerate((1, 4)):
        s.line(x, 22 + i, x + 3, 41, OLD[4]); s.line(x + 1, 22 + i, x + 4, 41, OLD[2])
        s.rect(x, 22 + i, x + 1, 26 + i, OLD[4])
    return s


def net_rack():
    """Sušák sítí 30 × 24: dva kůly s břevnem, přes ně přehozená síť s plováky, pod ní košík."""
    s = Spr(30, 24)
    for x in (3, 26):
        s.vline(x, 3, 23, OLD[3]); s.vline(x + 1, 3, 23, OLD[1]); s.px(x, 2, K); s.px(x + 1, 2, K)
    s.hline(2, 28, 4, OLD[4]); s.hline(2, 28, 5, OLD[1])
    for x in range(5, 26):
        sag = int(3 * math.sin((x - 5) / 20 * math.pi))
        for y in range(6, 16 + sag):
            if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                s.px(x, y, NET if y < 11 else NET_D)
        s.px(x, 16 + sag, NET_D)
    for (x, col) in ((7, FLOAT_R), (12, FLOAT_W), (17, FLOAT_R), (22, FLOAT_W)):
        y = 16 + int(3 * math.sin((x - 5) / 20 * math.pi))
        s.px(x, y, col); s.px(x + 1, y, col); s.px(x, y + 1, c(0x7A2420) if col is FLOAT_R else c(0xA8A49A))
    s.rect(10, 19, 19, 23, c(0xA67852)); s.hline(10, 19, 19, c(0xC89A6E))
    for x in range(10, 20, 2):
        s.vline(x, 20, 23, c(0x82583A))
    box_outline(s, 9, 18, 20, 23)
    return s


def willow(seed=0, W=46, H=56):
    """
    Smuteční vrba W × H: krátký silný kmen, kupolovitá koruna z koulí (stínovaná) a z ní dolů visí
    dlouhé převislé proutí – pruhy světlé nahoře, tmavší dole, konce rozstřapené.
    """
    s = Spr(W, H)
    r = np.random.default_rng(seed)
    cx = W // 2
    bl = [(cx - 12, 22, 10), (cx + 12, 22, 10), (cx, 16, 13), (cx - 6, 11, 9), (cx + 7, 12, 8)]
    blobs(s, bl, [WILLOW[1], WILLOW[2], WILLOW[3], WILLOW[4]], seam=True, top_tint=WILLOW[5])
    crown = s.a[:, :, 3] > 0
    # převislé proutí: pruhy od spodku koruny dolů, sousední pruhy střídají tón (vláknitý vzhled);
    # uprostřed je závoj kratší, takže pod ním je vidět kmen
    for i in range(1, W - 1):
        ys = np.nonzero(crown[:, i])[0]
        if len(ys) == 0:
            continue
        top = max(int(ys.max()) - 5, 8)
        ln = int(16 + 14 * math.sin((i / (W - 1)) * math.pi) + r.integers(-5, 6))
        if abs(i - cx) <= 7:
            ln = min(ln, H - 12 - top + int(r.integers(-2, 2)))
        odd = i % 2
        for y in range(top, min(H - 3, top + ln)):
            t = (y - top) / max(ln, 1)
            k = 5 if t < 0.12 else 4 if t < 0.45 else 3 if t < 0.8 else 2
            if i > cx + 9:
                k -= 1                                                            # stinná strana
            if i < cx - 8 and t < 0.5:
                k += 1
            if odd:
                k -= 1
            s.px(i, y, WILLOW[max(1, min(5, k))])
        end = min(H - 3, top + ln)
        if i % 3 == 0:
            s.px(i + (1 if i < cx else -1), end, WILLOW[2])                        # rozstřapené konce
    # kmen pod závojem
    for y in range(H - 14, H - 1):
        for x in range(cx - 3, cx + 3):
            if s.a[y, x, 3] == 0 or y > H - 12:
                s.px(x, y, WD[3] if x == cx - 3 else WD[2] if x < cx + 1 else WD[1])
    s.px(cx - 4, H - 2, WD[2]); s.px(cx + 3, H - 2, WD[1]); s.hline(cx - 5, cx + 4, H - 1, WD[0])
    return outline(s, c(0x0C1A14))


def sunken_boat():
    """Potopená loďka 40 × 22: nakloněný trup s žebry, zlomený stěžeň a ulomené prkno; spodní půlka je pod vodou."""
    W, H = 40, 22
    s = Spr(W, H)
    for y in range(H):
        for x in range(W):
            # nakloněná elipsa (příď nahoře vpravo)
            u = (x + .5 - W / 2); v = (y + .5 - H / 2) + u * 0.18
            dx, dy = u / (W / 2), v / (H / 2.6)
            if dx * dx + dy * dy > 1:
                continue
            inner = dx * dx * 1.3 + dy * dy * 1.8 < 1
            col = OLD[2] if inner else OLD[4] if dy < 0 else OLD[1]
            if inner and int(x) % 5 == 0:
                col = OLD[1]                                                      # žebra
            if inner and 16 <= x <= 22 and _h(x, y, 4) % 3:
                col = c(0x16303A)                                                 # díra ve dně – voda
            s.px(x, y, col)
    s.line(24, 9, 30, 0, OLD[3], w=2); s.px(30, 0, OLD[5])                        # zlomený stěžeň
    s.line(4, 6, 12, 3, OLD[4]); s.line(5, 7, 13, 4, OLD[1])                      # ulomené prkno
    return outline(s, K)


def islet():
    """Ostrůvek 34 × 20: travnatý pahorek s kamenitým břehem, malá mohyla z plochých kamenů a suchý pahýl."""
    s = Spr(34, 22)
    for y in range(22):
        for x in range(34):
            dx, dy = (x + .5 - 17) / 16.5, (y + .5 - 14) / 7.5
            d = dx * dx + dy * dy
            if d > 1:
                continue
            if d > 0.62 or y > 17:
                col = STN[2] if (x * 3 + y) % 5 else STN[3]
                if y > 16:
                    col = STN[1]
            else:
                col = MOSS[2] if y < 11 else MOSS[1]
                if (x * 7 + y * 3) % 11 == 0:
                    col = c(0x92B478)
            s.px(x, y, col)
    # mohyla
    for i, (x0, x1, y) in enumerate(((10, 18, 12), (11, 17, 10), (12, 16, 8), (13, 15, 6))):
        s.hline(x0, x1, y, STN[3 if i % 2 else 2]); s.hline(x0, x1, y + 1, STN[1])
        s.px(x0, y, STN[4])
    s.px(14, 5, STN[4])
    # pahýl
    s.vline(24, 4, 12, WD[1]); s.vline(23, 6, 12, WD[2]); s.line(24, 6, 27, 3, WD[1]); s.line(23, 8, 20, 5, WD[2])
    return outline(s, K)


def cairn_marker():
    """Kůl s cedulkou u schodů: „Mlžné jezero“ (bez textu, jen šipka dolů a ryba)."""
    s = Spr(14, 20)
    s.vline(6, 6, 19, WD[2]); s.vline(7, 6, 19, WD[1])
    s.rect(1, 1, 12, 8, WD[3]); s.hline(1, 12, 1, WD[4]); s.hline(1, 12, 8, WD[1])
    for (x, y) in ((4, 4), (5, 3), (5, 5), (6, 4), (7, 4), (8, 3), (8, 5), (9, 4)):
        s.px(x, y, c(0x2E5E86))
    s.px(5, 4, c(0x2E5E86)); s.px(9, 3, c(0x2E5E86)); s.px(9, 5, c(0x2E5E86))
    return outline(s, K)


def parts():
    return [fisher_hut(), net_rack(), willow(1), willow(2, 40, 50), sunken_boat(), islet(), cairn_marker()]
