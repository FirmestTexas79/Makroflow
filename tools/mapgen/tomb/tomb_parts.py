"""
Díly Písečné hrobky (Akt II, docs/adr/0123): obří žebra a lebka Prastarého v písku, povalená stéla s modrými glyfy,
sloupy a schody chrámu, hromada kostí, zapečetěné dveře, tábor archeoložky (stan, stůl s nálezy, bedny, tabule
s mapou), suché stromy s fialovými pupeny, trsy suché trávy a kaktusy. Světlo shora zleva, rampy tmavá → světlá,
každý prvek s obrysem.
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
for d in ("ashplain", "orchard", "canyon"):
    sys.path.insert(0, os.path.join(HERE, "..", d))
from pix import Spr, c, outline, blobs  # noqa: E402
from pixart import K, STN, WD, stones, box_outline  # noqa: E402

OUT = c(0x24140E)
BONE = [c(0x5A4C48), c(0x8A7C72), c(0xB4A89A), c(0xD6CCBC), c(0xEEE6D6), c(0xFFFAEE)]
SANDSTONE = [c(0x5A3A1E), c(0x86582C), c(0xB0803E), c(0xCCA058), c(0xE2BE7A), c(0xF2DAA2)]
LAPIS = [c(0x14205A), c(0x2448A0), c(0x3E78D8), c(0x8CC0FF)]
CANVAS = [c(0x6E5A44), c(0x9A8262), c(0xC4AC84), c(0xE0CCA4), c(0xF4E6C6)]
CLOTH_R = [c(0x5A1E1E), c(0x8E2E28), c(0xBE4A36), c(0xE07A56)]
DRYW = [c(0x4A3C32), c(0x6E5C4C), c(0x92806A), c(0xB4A288)]
CACT = [c(0x23402A), c(0x335C34), c(0x4E7C3E), c(0x6E9C4E), c(0x9CC06A)]
GRASS = [c(0x7A5A2E), c(0xA2804A), c(0xC8A868), c(0xE2C888)]
BUD = [c(0x5A2A6A), c(0x8A4AA8), c(0xB880D8)]


def _shade_curve(s, pts, width, ramp, light=(-0.6, -0.8)):
    """Zakřivený válec (žebro, kel) podél lomené čáry: světlá strana zleva nahoře, tmavá vpravo dole."""
    lx, ly = light
    for i in range(len(pts) - 1):
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]
        w = width(i / (len(pts) - 1))
        dx, dy = x1 - x0, y1 - y0
        ln = math.hypot(dx, dy) or 1
        nx, ny = -dy / ln, dx / ln
        steps = int(ln * 2) + 1
        for k in range(steps):
            t = k / steps
            cx, cy = x0 + dx * t, y0 + dy * t
            for u in np.linspace(-w / 2, w / 2, int(w * 2) + 2):
                x, y = cx + nx * u, cy + ny * u
                side = (u / (w / 2 + 1e-6))
                lam = -(nx * side * lx + ny * side * ly)
                kk = 3 + int(round(lam * 2))
                if abs(side) > 0.8: kk -= 1
                s.px(round(x), round(y), ramp[max(0, min(len(ramp) - 1, kk))])


def red_rock(big=False, seed=0):
    """Rudý kámen z terasy (balvan / oblázky)."""
    s = Spr(22 if big else 14, 15 if big else 10)
    ramp = [c(0x52261A), c(0x6E3622), c(0x8A4A2E), c(0xA65E3A), c(0xC0764A)]
    if big: blobs(s, [(7, 9, 6), (14, 10, 5.5), (11, 6, 5)], ramp[:4], top_tint=ramp[4])
    else: blobs(s, [(5, 6, 4), (9, 6, 3.6)], ramp[:4], top_tint=ramp[4])
    return outline(s, OUT)


def giant_rib(flip=False, h=56):
    """Obří žebro / kel trčící z písku – zahnutý oblouk, u paty zasypaný (sprite 34 × h)."""
    W = 34
    s = Spr(W, h)
    pts = []
    for i in range(14):
        t = i / 13
        x = 6 + 14 * math.sin(t * math.pi * 0.55) + 4 * t
        y = h - 4 - (h - 8) * t + 6 * t * t
        pts.append((W - x if flip else x, y))
    _shade_curve(s, pts, lambda t: 9.0 - 6.6 * t, BONE)
    tip = pts[-1]
    s.px(round(tip[0]), round(tip[1]), BONE[5])
    outline(s, OUT)
    for x in range(W):                                                     # písek u paty
        for y in range(h - 4, h):
            if s.a[y, x, 3] and abs(x - pts[0][0]) < 6:
                s.px(x, y, SANDSTONE[3] if y == h - 4 else SANDSTONE[2])
    return s


def colossus_skull():
    """Lebka Prastarého 76 × 46 napůl v písku: obrovská očnice, nozdry, řada zubů, rohy."""
    s = Spr(76, 46)
    blobs(s, [(26, 24, 18), (44, 22, 16), (60, 28, 12), (16, 30, 12)], BONE[1:5])
    for (cx, cy) in ((24, 20),):                                            # očnice
        s.ellipse(cx, cy, 7, 6, BONE[0]); s.ellipse(cx + 1, cy + 1, 4, 3, c(0x2A1E1C))
    s.ellipse(64, 24, 3, 2, BONE[0]); s.ellipse(58, 24, 2, 2, BONE[0])     # nozdry
    for x in range(36, 70, 4):                                              # zuby
        s.rect(x, 34, x + 2, 39, BONE[4]); s.px(x, 34, BONE[5]); s.px(x + 2, 39, BONE[2])
    s.line(10, 14, 2, 2, BONE[3], w=3); s.line(11, 13, 4, 3, BONE[4])       # roh
    s.line(36, 8, 44, 0, BONE[3], w=3)
    for (x, y) in ((30, 12), (40, 14), (50, 18), (20, 32)):                 # praskliny
        s.px(x, y, BONE[0]); s.px(x + 1, y + 1, BONE[0])
    outline(s, OUT)
    for x in range(76):                                                     # zavátý spodek
        for y in range(38, 46):
            if s.a[y, x, 3] and y > 38 + 3 * math.sin(x / 7):
                s.px(x, y, SANDSTONE[3] if (x + y) % 5 else SANDSTONE[4])
    return s


def spine_piece():
    """Obratel Prastarého 18 × 16 trčící z písku."""
    s = Spr(18, 16)
    blobs(s, [(9, 10, 5.5)], BONE[1:5])
    s.rect(8, 1, 10, 6, BONE[3]); s.vline(8, 1, 6, BONE[4]); s.vline(10, 1, 6, BONE[2])
    s.line(3, 9, 0, 7, BONE[3], w=2); s.line(15, 9, 17, 7, BONE[2], w=2)
    outline(s, OUT)
    return s


def stele_fallen():
    """Povalená stéla 56 × 22: pískovcový hranol na boku s modrými glyfy, ulomený roh."""
    s = Spr(56, 22)
    for y in range(4, 18):
        for x in range(2, 54):
            if x > 48 and y < 4 + (x - 48) * 1.5: continue                 # ulomený roh
            k = 4 if y < 7 else 3 if y < 13 else 2
            if x in (2, 3): k = 2
            s.px(x, y, SANDSTONE[k])
    for x in range(2, 54): s.px(x, 18, SANDSTONE[1]); s.px(x, 19, SANDSTONE[0])
    s.hline(2, 48, 4, SANDSTONE[5])
    for gx in range(8, 46, 7):                                              # glyfy
        g = [(0, 0), (1, 0), (2, 0), (1, 1), (1, 2), (0, 3), (2, 3)] if gx % 2 else [(0, 0), (0, 1), (0, 2), (1, 2), (2, 2), (2, 1)]
        for (dx, dy) in g: s.px(gx + dx, 8 + dy, LAPIS[2]); s.px(gx + dx, 9 + dy, LAPIS[1]) if (dx, dy + 1) not in g else None
    for x in range(10, 40, 9): s.px(x, 15, LAPIS[3])
    outline(s, OUT)
    return s


def temple_pillar(broken=False, h=52):
    """Sloup chrámu 16 × h: hlavice, dřík s modrými tečkami, patka; ulomený má šikmý lom a kus vedle."""
    W = 16
    s = Spr(W, h)
    top = 14 if broken else 4
    for y in range(top, h - 5):
        for x in range(3, 13):
            k = 4 if x < 5 else 3 if x < 9 else 2 if x < 11 else 1
            s.px(x, y, SANDSTONE[k])
    if not broken:
        s.rect(1, 1, 14, 5, SANDSTONE[3]); s.hline(1, 14, 1, SANDSTONE[5]); s.hline(1, 14, 5, SANDSTONE[1])
    else:
        for x in range(3, 13):
            for y in range(top - 6, top):
                if y > top - 6 + (x - 3) * 0.6: s.px(x, y, SANDSTONE[3 if x < 8 else 2])
    s.rect(1, h - 6, 14, h - 1, SANDSTONE[2]); s.hline(1, 14, h - 6, SANDSTONE[4]); s.hline(1, 14, h - 1, SANDSTONE[0])
    for y in range(top + 6, h - 8, 6):                                      # modré tečky (glyfy)
        s.px(7, y, LAPIS[2]); s.px(7, y + 1, LAPIS[1]); s.px(8, y, LAPIS[3])
    s.hline(3, 12, top + 3, LAPIS[1])
    outline(s, OUT)
    return s


def temple_steps():
    """Schody chrámu 64 × 30: pět širokých stupňů se světlou hranou, modrý lem na boku."""
    s = Spr(64, 30)
    for i in range(5):
        y0 = 2 + i * 5; x0 = 2 + i * 2; x1 = 61 - i * 2
        for y in range(y0, y0 + 5):
            for x in range(x0 - 2 * 0, x1 + 1):
                s.px(x, y, SANDSTONE[4] if y == y0 else SANDSTONE[3] if y < y0 + 3 else SANDSTONE[1])
    for i in range(0, 60, 9): s.px(4 + i, 4, LAPIS[2])
    outline(s, OUT)
    return s


def bone_pile():
    """Hromada kostí 40 × 22: kosti napříč, dvě malé lebky s růžky, žebro trčí nahoru."""
    s = Spr(40, 22)
    for (x0, y0, x1, y1) in ((4, 18, 22, 12), (14, 19, 34, 15), (8, 14, 26, 18), (20, 17, 36, 10)):
        s.line(x0, y0, x1, y1, BONE[3], w=2); s.line(x0, y0 - 1, x1, y1 - 1, BONE[4])
        for (x, y) in ((x0, y0), (x1, y1)): s.ellipse(x, y, 2, 2, BONE[4]); s.px(x + 1, y + 1, BONE[2])
    for (cx, cy) in ((12, 9), (28, 8)):
        s.ellipse(cx, cy, 5, 4.5, BONE[3]); s.ellipse(cx - 1, cy - 1, 3.5, 3, BONE[4])
        s.px(cx - 2, cy, BONE[0]); s.px(cx + 2, cy, BONE[0]); s.hline(cx - 2, cx + 2, cy + 3, BONE[1])
        s.line(cx - 3, cy - 4, cx - 5, cy - 8, BONE[3]); s.line(cx + 3, cy - 4, cx + 5, cy - 8, BONE[2])
    s.line(34, 18, 37, 4, BONE[3], w=2); s.px(37, 3, BONE[5])
    outline(s, OUT)
    return s


def tent():
    """Stan archeoložky 52 × 40: plátěná šikmá střecha s pruhem, otevřený vchod, kolíky a lana."""
    s = Spr(52, 40)
    for y in range(4, 36):
        hw = 2 + (y - 4) * 0.72
        for x in range(int(26 - hw), int(26 + hw) + 1):
            k = 4 if x < 26 - hw * 0.4 else 3 if x < 26 else 2 if x < 26 + hw * 0.6 else 1
            s.px(x, y, CANVAS[k])
    for y in range(10, 36, 1):                                              # vchod
        hw = (y - 10) * 0.34
        for x in range(int(26 - hw), int(26 + hw) + 1):
            s.px(x, y, c(0x3A2A22) if x > 26 - hw + 1 else CANVAS[0])
    for y in range(14, 36, 4):                                              # pruh
        s.px(int(26 - 2 - (y - 4) * 0.72) + 2, y, CLOTH_R[2]); s.px(int(26 + (y - 4) * 0.72) - 2, y, CLOTH_R[1])
    s.vline(26, 0, 4, WD[2]); s.px(26, 0, CLOTH_R[3]); s.px(27, 0, CLOTH_R[2]); s.px(28, 1, CLOTH_R[2])   # tyč s praporkem
    for (x0, y0, x1, y1) in ((6, 30, 0, 39), (46, 30, 51, 39)):
        s.line(x0, y0, x1, y1, CANVAS[1])
        s.rect(x1 - 1 if x1 > 0 else x1, 37, (x1 if x1 > 0 else x1 + 1), 39, WD[1])
    s.hline(4, 48, 36, CANVAS[0])
    outline(s, OUT)
    return s


def finds_table():
    """Stůl s nálezy 40 × 22: prkenná deska na kozách, na ní kost, střep, štětec, lupa a lampa."""
    s = Spr(40, 22)
    s.rect(2, 8, 37, 12, WD[3]); s.hline(2, 37, 8, WD[4]); s.hline(2, 37, 12, WD[1])
    for x in range(8, 36, 8): s.vline(x, 9, 12, WD[2])
    for x0 in (4, 32):
        s.rect(x0, 13, x0 + 2, 21, WD[2]); s.vline(x0, 13, 21, WD[3]); s.vline(x0 + 2, 13, 21, WD[1])
    s.line(6, 6, 14, 4, BONE[4], w=2); s.ellipse(6, 6, 1.6, 1.6, BONE[5]); s.ellipse(14, 4, 1.6, 1.6, BONE[4])   # kost
    s.rect(17, 5, 21, 7, c(0xB0522E)); s.hline(17, 21, 5, c(0xD8804A)); s.px(19, 6, LAPIS[2])                   # střep
    s.line(24, 7, 29, 4, WD[2]); s.rect(29, 3, 31, 4, c(0xE2BC7C))                                              # štětec
    s.ellipse(34, 4, 2.4, 2.4, c(0x9AD0F0)); s.px(33, 3, c(0xFFFFFF)); s.line(35, 6, 37, 7, WD[1])               # lupa
    outline(s, OUT)
    return s


def crate(seed=0):
    s = Spr(16, 14)
    s.rect(1, 1, 14, 12, WD[3]); s.hline(1, 14, 1, WD[4]); s.hline(1, 14, 12, WD[1])
    s.vline(1, 1, 12, WD[4]); s.vline(14, 1, 12, WD[1])
    s.line(2, 2, 13, 11, WD[2]); s.hline(1, 14, 6, WD[1])
    if seed % 2: s.rect(4, -1, 10, 1, c(0xB0522E))                          # na bedně střep
    outline(s, OUT)
    return s


def map_board():
    """Tabule s mapou nalezišť 26 × 30: dřevěný stojan, pergamen s tečkami a čárou."""
    s = Spr(26, 30)
    for x in (4, 20): s.rect(x, 18, x + 1, 29, WD[1]); s.vline(x, 18, 29, WD[2])
    s.rect(2, 2, 23, 18, WD[2]); s.rect(3, 3, 22, 17, c(0xE8D8B0))
    for y in range(3, 18):
        for x in range(3, 23):
            if (x * 7 + y * 3) % 11 == 0: s.px(x, y, c(0xD4C090))
    for (x, y) in ((6, 6), (12, 9), (17, 6), (9, 13), (19, 14)):
        s.px(x, y, c(0xC0302A)); s.px(x + 1, y, c(0xC0302A))
    for k in range(10): s.px(6 + k, 6 + k // 3, c(0x5A4030))
    outline(s, OUT)
    return s


def sealed_door():
    """Zapečetěné dveře 34 × 38 vytesané do skály: kamenný rám, dvě desky a kulatá bronzová pečeť 019 uprostřed."""
    s = Spr(34, 38)
    for y in range(1, 37):
        for x in range(1, 33):
            band = (y + (x // 6) % 2) % 6
            s.px(x, y, c(0x7A4A32) if band else c(0x5A3626))
    for y in range(1, 37): s.px(1, y, c(0x9A6040))
    s.rect(6, 6, 27, 37, c(0x2E2420))
    for x in range(7, 27):
        for y in range(7, 37):
            s.px(x, y, SANDSTONE[2] if x < 16 else SANDSTONE[1])
    s.vline(16, 7, 36, SANDSTONE[0]); s.hline(7, 26, 7, SANDSTONE[4])
    s.ellipse(16.5, 20, 5.5, 5.5, c(0x9A622C)); s.ellipse(16, 19.5, 4, 4, c(0xC8924A))
    for (x, y) in ((14, 18), (16, 18), (18, 18), (14, 20), (16, 20), (18, 20)): s.px(x, y, c(0x66391E))
    outline(s, OUT)
    return s


def dead_tree_purple(seed=0):
    """Suchý strom 30 × 40 se zkroucenými šedými větvemi a fialovými pupeny na koncích (jako v předloze)."""
    r = np.random.default_rng(seed)
    s = Spr(30, 40)
    for y in range(16, 39):
        w = 2 if y < 26 else 3
        for x in range(15 - w, 15 + w):
            s.px(x, y, DRYW[3] if x == 15 - w else DRYW[2] if x < 15 else DRYW[1])
    tips = []
    def branch(x, y, a, ln, d):
        x1, y1 = x + math.cos(a) * ln, y + math.sin(a) * ln
        s.line(x, y, x1, y1, DRYW[2], w=2 if d > 1 else 1); s.line(x, y - 1, x1, y1 - 1, DRYW[3])
        if d: [branch(x1, y1, a + da + r.uniform(-0.2, 0.2), ln * 0.66, d - 1) for da in (-0.5, 0.45)]
        else: tips.append((x1, y1))
    branch(15, 18, -math.pi / 2 - 0.5, 8, 2); branch(15, 18, -math.pi / 2 + 0.55, 8, 2); branch(15, 24, -math.pi / 2 + 1.1, 6, 1)
    outline(s, OUT)
    for (x, y) in tips:
        s.px(round(x), round(y), BUD[1]); s.px(round(x) + 1, round(y), BUD[2]); s.px(round(x), round(y) - 1, BUD[0])
    return s


def cactus(seed=0, h=34):
    """Sloupovitý kaktus 18 × h s jednou nebo dvěma rameny, svislé žebrování."""
    s = Spr(18, h)
    def col(x0, x1, y0, y1):
        for y in range(y0, y1):
            for x in range(x0, x1):
                t = (x - x0) / max(1, x1 - x0 - 1)
                k = 4 if t < 0.2 else 3 if t < 0.5 else 2 if t < 0.8 else 1
                if (x - x0) % 2 == 1 and 0.2 < t < 0.85: k -= 1
                s.px(x, y, CACT[max(0, k)])
        for x in range(x0 + 1, x1 - 1): s.px(x, y0 - 1, CACT[3])
    col(6, 12, 3, h - 1)
    if seed % 2 == 0:
        col(1, 5, 10, 18); s.rect(3, 17, 6, 19, CACT[2])
    col(13, 17, 14 + seed % 3, 22 + seed % 3); s.rect(11, 21 + seed % 3, 14, 23 + seed % 3, CACT[1])
    outline(s, OUT)
    return s


def grass_tuft(seed=0):
    s = Spr(12, 9)
    for i, (x, h) in enumerate(((2, 5), (4, 8), (6, 6), (8, 7), (10, 4))):
        for y in range(8 - h, 9):
            s.px(x + (1 if y < 4 and i % 2 else 0), y, GRASS[2] if y < 5 else GRASS[1])
        s.px(x, 8 - h, GRASS[3])
    return s


def dig_pegs():
    """Kolíky s provázkem kolem sondy (pro náhled; ve hře kreslí DigSiteView)."""
    s = Spr(26, 20)
    for (x, y) in ((2, 2), (23, 2), (2, 17), (23, 17)):
        s.vline(x, y - 2, y + 1, WD[2]); s.px(x, y - 2, CLOTH_R[2])
    s.hline(2, 23, 1, CANVAS[3]); s.hline(2, 23, 16, CANVAS[3]); s.vline(2, 1, 16, CANVAS[3]); s.vline(23, 1, 16, CANVAS[3])
    return s


def parts():
    return [giant_rib(), giant_rib(True, 40), colossus_skull(), spine_piece(), stele_fallen(), temple_pillar(), temple_pillar(True, 40),
            temple_steps(), bone_pile(), tent(), finds_table(), crate(), map_board(), sealed_door(), dead_tree_purple(1), cactus(0),
            cactus(1, 26), grass_tuft(), dig_pegs()]
