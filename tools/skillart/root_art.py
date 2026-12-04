"""
Kořenářství v Hlubině (docs/adr/0147) – rýče a Kořenářův set 16 × 16 a kořeny 12 × 12 kreslené po pixelech
(rampy s posunem odstínu, světlo zleva shora, obrys doplní Icon.finish), záhony kořenů na mapu 24 × 20 ve třech
stadiích (vykopáno → roste → zralé) z objemových dílů iconkit + ručních detailů.
Klíč barev = PAL (sada, kořeny), '.' = průhledné, 'K' = obrys uvnitř.
Náhled: python tools/skillart/root_art.py → tools/skillart/root_preview.png
"""
import os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from iconkit import Icon, R, OUT, sheet  # noqa: E402

# ═════════ RÝČE 16 × 16: 1–6 = rampa kovu stupně, R–V dřevo násady, x = vyražené S-8 / rez ═════════
WOOD = {'R': (0x3A, 0x1C, 0x26), 'S': (0x6A, 0x36, 0x2A), 'T': (0x9C, 0x5E, 0x38), 'U': (0xCC, 0x8E, 0x52), 'V': (0xEC, 0xC0, 0x80)}

SPADE = [
    "................",
    "...........VUUT.",
    "...........U..S.",
    "............US..",
    "...........TS...",
    "..........TS....",
    ".........TS.....",
    ".......6432.....",
    "......535.......",
    ".....55424......",
    "....5544324.....",
    "...5544321......",
    "...544321.......",
    "...34321........",
    "...3321.........",
    "................"]

# starý rýč Řádu: ulomená násada (třísky), rez a vyražené S-8 na listu, vrub v ostří
OLD_SPADE = [
    "................",
    "................",
    "................",
    "............V...",
    "...........UVT..",
    "..........TS....",
    ".........TS.....",
    ".......6432.....",
    "......535.......",
    ".....55424......",
    "....554x324.....",
    "...5544x21......",
    "...544321.......",
    "...3432.........",
    "...332..........",
    "................"]


def spade(rows, metal, extra=()):
    rm = R[metal]
    m = {str(i + 1): rm[min(i, len(rm) - 1)] for i in range(6)}
    m['x'] = rm[0]
    ic = Icon()
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch != '.': ic.px(x, y, OUT if ch == 'K' else (WOOD.get(ch) or m[ch]))
    for (x, y, c) in extra: ic.px(x, y, c)
    return ic.finish(seams=False)


def spade_old(): return spade(OLD_SPADE, "rust")
def spade_copper(): return spade(SPADE, "copper")
def spade_silver():                                    # nýty na objímce
    return spade(SPADE, "silver", [(9, 7, R["silver"][5]), (10, 6, R["silver"][2])])
def spade_gold():                                      # vyryté kořeny na listu a světélko hlízy
    g = R["gold"]
    return spade(SPADE, "gold", [(5, 10, g[2]), (6, 11, g[2]), (6, 12, g[2]), (4, 12, (0x74, 0xE0, 0xE4))])


# ═════════ KOŘENÁŘŮV SET 16 × 16 ═════════
PAL = {
    # plsť kápě (břidlicově modrozelená)
    'a': (0x14, 0x1A, 0x22), 'b': (0x24, 0x30, 0x3A), 'c': (0x38, 0x4A, 0x54), 'd': (0x52, 0x6C, 0x76), 'e': (0x7A, 0x98, 0x9E),
    'u': (0x0A, 0x08, 0x10),
    # drát a světélkující hlíza
    'w': (0x5E, 0x5E, 0x6A), 'x': (0xA8, 0xA8, 0xB4),
    'k': (0x12, 0x38, 0x48), 'l': (0x1E, 0x6E, 0x80), 'm': (0x36, 0xA8, 0xB8), 'n': (0x74, 0xE0, 0xE4), 'o': (0xC8, 0xFF, 0xFA),
    # voskovaná hnědá kůže
    'f': (0x2A, 0x16, 0x12), 'g': (0x4A, 0x2A, 0x1C), 'h': (0x70, 0x44, 0x2A), 'i': (0x98, 0x66, 0x3E), 'j': (0xC4, 0x92, 0x5C), 'J': (0xEC, 0xC4, 0x88),
    # šedá košile
    'p': (0x30, 0x2E, 0x38), 'q': (0x50, 0x4E, 0x5A), 'r': (0x78, 0x76, 0x82), 's': (0xA4, 0xA2, 0xAC),
    # vláskové kořínky a lýko
    'Y': (0x6E, 0x5A, 0x44), 'y': (0x98, 0x80, 0x60), 'z': (0xC4, 0xAC, 0x84), 'Z': (0xEA, 0xDA, 0xB2),
    # kůra Spící (chrániče kolen)
    'A': (0x22, 0x1C, 0x24), 'B': (0x3E, 0x36, 0x40), 'C': (0x5E, 0x54, 0x5E), 'D': (0x86, 0x7C, 0x84),
    # kovaná špička
    'E': (0x3A, 0x3C, 0x4A), 'F': (0x6E, 0x72, 0x84), 'G': (0xB0, 0xB6, 0xC6),
    # tmavé pracovní kalhoty
    'L': (0x1C, 0x1A, 0x1E), 'M': (0x30, 0x2C, 0x2A), 'N': (0x48, 0x42, 0x3C), 'O': (0x66, 0x5E, 0x52), 'P': (0x88, 0x7E, 0x6C),
    # mosaz
    'Q': (0x8A, 0x5A, 0x1A), 'S': (0xD8, 0xA2, 0x3A), 'T': (0xFF, 0xE2, 0x8A),
}

# Kořenářská kápě: plstěná kápě s pláštíkem, nad čelem drátěná klícka se světélkující hlízou, tmavý otvor na obličej
ROOT_HOOD = [
    "................",
    ".......bccb.....",
    "......cdeedcb...",
    ".....cdxwwxccb..",
    "....cdxnoonxbb..",
    "....cdxmnnmxbba.",
    "...cddexllxebba.",
    "...cdcbuuuubbba.",
    "..ccdbuuuuuubba.",
    "..cddbuuuuuubaa.",
    "..cddcbuuuubbaa.",
    "..cdddcbbbbbbaa.",
    ".ccdddcQSQbbbaa.",
    ".cddddccbbbbbaa.",
    ".abbbbbbbbbaaaa.",
    "................"]

# Voskovaná zástěra: přes šedou košili hnědá zástěra s náprsenkou, kožené šňůry, v náprsní kapse vláskové kořínky
ROOT_APRON = [
    "................",
    "......rssr......",
    "....qrgsrgrq....",
    "..qrrsgiZihgqp..",
    ".qrrsgiZzZhgqpp.",
    ".qrrsgYzZyhgqpp.",
    ".qrrsgggghhgqpp.",
    ".qrrsghiighgqpp.",
    ".qrrgijjjiihgpp.",
    ".pqqgijjiihhgpp.",
    ".prrgijiiihhgsp.",
    "..ssgiijiihhgs..",
    "....giiiihhhg...",
    "....ghhhhhhgg...",
    "....ffffffff....",
    "................"]

# Kalhoty s kůrovými chrániči: tmavé plátno, opasek s mosaznou přezkou, na kolenou pláty kůry Spící
ROOT_PANTS = [
    "................",
    "...ghiiSTiihg...",
    "...gfffQSfffg...",
    "...MNOONNNNML...",
    "...MNOONNMNML...",
    "...MNONMLNNML...",
    "...MNONM.MNML...",
    "...ACDCB.BCDA...",
    "...BDDCA.ADDB...",
    "...ABCBA.ABCA...",
    "...MNONM.MNML...",
    "...MNONM.MNML...",
    "...MOONM.MONL...",
    "...LMMML.LMML...",
    "................",
    "................"]

# Ovinuté boty: pevná bota s kovanou špičkou, holeň ovinutá lýkem z kořenů, ohrnutý kožený lem
ROOT_BOOTS = [
    "................",
    "....hiijjih.....",
    "....ghhhhhg.....",
    "....zZyhhhg.....",
    "....hzZyhhg.....",
    "....hhzZyYg.....",
    "....zhhzZyg.....",
    "....Zyhhzyg.....",
    "....hhhhhhgFG...",
    "..hiijhhhhgEFG..",
    "..hiihhhhhgEFF..",
    "..ghhhhhhgEEFF..",
    ".fffffffffffff..",
    ".AfAAfAAfAAfAA..",
    "................",
    "................"]


def grid(rows, pal=PAL):
    ic = Icon(len(rows[0]), len(rows))
    for y, r in enumerate(rows):
        assert len(r) == len(rows[0]), (r, len(r))
        for x, ch in enumerate(r):
            if ch != ".": ic.px(x, y, OUT if ch == "K" else pal[ch])
    return ic.finish(seams=False)


# ═════════ KOŘENY 12 × 12 ═════════
RP = {
    # světlé vláskové kořínky a provázek
    'g': (0x5E, 0x4C, 0x3C), 'h': (0x8C, 0x74, 0x58), 'i': (0xBA, 0xA0, 0x7C), 'j': (0xE2, 0xD0, 0xA8), 'J': (0xFA, 0xF0, 0xD6),
    'r': (0x6A, 0x22, 0x1E), 's': (0xA4, 0x40, 0x2A), 't': (0xD4, 0x72, 0x44),
    # slupka hlízy
    'q': (0x2A, 0x18, 0x26), 'Q': (0x4A, 0x2E, 0x40), 'R': (0x6E, 0x4C, 0x5C), 'S': (0x96, 0x72, 0x7E), 'T': (0xBE, 0x9E, 0xA2),
    # záře
    'k': (0x12, 0x38, 0x48), 'l': (0x1E, 0x6E, 0x80), 'm': (0x36, 0xA8, 0xB8), 'n': (0x74, 0xE0, 0xE4), 'o': (0xC8, 0xFF, 0xFA),
    # kůra Spící
    'u': (0x14, 0x12, 0x1A), 'v': (0x26, 0x22, 0x2E), 'w': (0x3C, 0x36, 0x48), 'x': (0x58, 0x50, 0x66), 'y': (0x7C, 0x72, 0x8A), 'z': (0xA6, 0x9C, 0xB2),
    'Z': (0xCE, 0xC4, 0xD6),
    # srdeční výhonek
    '1': (0x3E, 0x0C, 0x1A), '2': (0x76, 0x16, 0x28), '3': (0xB0, 0x2A, 0x36), '4': (0xDC, 0x4E, 0x48), '5': (0xF6, 0x8A, 0x6E), '6': (0xFF, 0xD0, 0xB8),
    # tmavé lístky
    '7': (0x16, 0x2E, 0x22), '8': (0x26, 0x50, 0x30), '9': (0x44, 0x80, 0x3C), '0': (0x82, 0xBA, 0x5C),
}

# Vláskový kořen: svazek bledých kořínků převázaný provázkem, konce se kroutí
RES_HAIR = [
    "............",
    "....jJJi....",
    "....iJjh....",
    "....tsss....",
    "....srrr....",
    "...hjJjih...",
    "..hjJjiihg..",
    "..ijJiiihg..",
    ".hjJi.ihhg..",
    ".ijh..jihg..",
    ".Jn....ihg..",
    "............"]

# Světélkující hlíza: hrbolatá fialovohnědá hlíza, prasklinou prosvítá modrá dužina, dole kořínky
RES_TUBER = [
    "............",
    "......89....",
    "......8.....",
    "...QRSSRQ...",
    "..QRSTTSRQq.",
    ".QRSTonSRQq.",
    ".QRSnmlRQQq.",
    ".QRRSlRRQQq.",
    "..QRRRRQQq..",
    "...qQQQQq...",
    "...h..h.h...",
    "..h...h..h.."]

# Kořen Spící: tmavý, těžký kus kořene, vlevo řez s letokruhy, po boku slabě svítí žilka
RES_SLEEPER = [
    "............",
    "............",
    "....yzyyxw..",
    "..xyzyyxxwv.",
    ".xzZzxwwwwv.",
    ".yZxZywmnwv.",
    ".xzZzxwwlmv.",
    "..xzxvwwwvv.",
    "...vvvvvvu..",
    "............",
    "............",
    "............"]

# Srdeční výhonek: rudý výhonek s rozvinujícím se vrškem, dva tmavé lístky, u paty pulzující záře
RES_SHOOT = [
    "............",
    "......454...",
    ".....43.53..",
    ".....3..42..",
    "......432...",
    "......43....",
    "..90..43....",
    ".9098.432...",
    "..988.432...",
    "....8.3421..",
    "....53662...",
    "...2333321.."]

RESOURCES = {"HAIR": RES_HAIR, "TUBER": RES_TUBER, "SLEEPER": RES_SLEEPER, "SHOOT": RES_SHOOT}
RESOURCE_ICONS = {k: (lambda rows=v: grid(rows, RP)) for k, v in RESOURCES.items()}


# ═════════ ZÁHONY KOŘENŮ NA MAPU 24 × 20 (stadium 0 vykopáno, 1 roste, 2 zralé) ═════════
PW, PH = 24, 20
C = lambda k: RP[k]
R["concrete"] = [(0x22, 0x22, 0x2A), (0x36, 0x36, 0x40), (0x4E, 0x4E, 0x58), (0x68, 0x68, 0x72), (0x86, 0x86, 0x8E)]
R["soil3"] = [(0x1A, 0x12, 0x14), (0x30, 0x20, 0x1C), (0x4A, 0x32, 0x26), (0x66, 0x48, 0x34), (0x86, 0x64, 0x48)]
R["rootpale"] = [RP['g'], RP['h'], RP['i'], RP['j'], RP['J']]
R["tuber"] = [RP['q'], RP['Q'], RP['R'], RP['S'], RP['T']]
R["bark3"] = [RP['u'], RP['v'], RP['w'], RP['x'], RP['y'], RP['z']]
R["heart"] = [RP['1'], RP['2'], RP['3'], RP['4'], RP['5'], RP['6']]
R["grate"] = [(0x10, 0x12, 0x1A), (0x22, 0x26, 0x32), (0x36, 0x3C, 0x4A), (0x52, 0x5A, 0x6A), (0x7A, 0x84, 0x96)]


def _curl(ic, x, y0, h, lean):
    """Kořínek z praskliny: u paty dva pixely, nahoru se vlní a tenčí na jeden, špička se stočí do háčku na stranu
    [lean]. Stínování po pixelech: levá hrana světlá, pravá tmavá, pata u praskliny nejtmavší, špička nejsvětlejší."""
    import math
    cells = {}
    steps = int(h * 6) + 1
    for k in range(steps + 1):
        t = k / steps
        cx = x + lean * (0.8 * math.sin(t * math.pi * 1.5) + 0.5 * t)
        cy = y0 - h * t
        cells[(int(cx), int(cy))] = t
        if t < 0.35: cells.setdefault((int(cx) + 1, int(cy)), t)
    tx, ty = int(cx), int(cy)
    for (dx, dy) in ((lean, -1), (2 * lean, -1), (2 * lean, 0)):           # háček
        cells[(tx + dx, ty + dy)] = 1.0
    for (px, py), t in cells.items():
        if not (0 <= px < ic.w and 0 <= py < ic.h): continue
        left, right = (px - 1, py) in cells, (px + 1, py) in cells
        k = 'J' if t >= 0.95 else ('j' if not left else ('h' if not right else 'i'))
        if t < 0.12: k = 'g' if left else 'h'
        ic.px(px, py, RP[k])


def patch_hair(st):
    """Stanice 8: zvednutá betonová kra, z prasklin lezou bledé kořínky."""
    ic = Icon(PW, PH)
    ic.part(ic.ellipse(12.0, 16.6, 11.2, 2.8), "concrete", "flat")
    ic.part(ic.poly([(4.0, 14.6), (12.0, 11.6), (19.6, 13.4), (18.6, 16.4), (5.0, 17.0)]), "concrete", "flat", bias=0.08)   # zvednutá kra
    for (x0, y0, x1, y1) in ((7, 15, 10, 13), (10, 13, 13, 15), (13, 15, 16, 13)):                                       # praskliny
        ic.part(ic.line(x0, y0, x1, y1, 1.0), "concrete", "flat", bias=-0.5)
    if st == 0:
        ic.part(ic.ellipse(12.0, 15.2, 4.6, 1.6), "soil3", "dome", bias=-0.1)
        for x in (9, 12, 15): ic.px(x, 14, C('h')); ic.px(x, 13, C('i'))
    else:
        roots = ((6.5, 15.4, 5, -1), (9.5, 13.6, 8, 1), (12.5, 13.2, 10, -1), (15.5, 14.0, 7, 1), (18.0, 15.0, 5, 1))
        for (x, y, h, lean) in roots:
            _curl(ic, x, y, h if st == 2 else max(2.0, h / 3), lean)
        if st == 2:
            ic.px(12, 3, C('n')); ic.px(19, 9, C('m'))
    return ic.finish()


def patch_tuber(st):
    """Pozorovatelna B: kopeček hlíny na betonu terasy, z něj vykukují svítící hlízy."""
    ic = Icon(PW, PH)
    ic.part(ic.ellipse(12.0, 16.8, 11.0, 2.6), "concrete", "flat")
    ic.part(ic.ellipse(12.0, 15.4, 9.6, 3.4) & ic.rect(0, 11, PW - 1, 18), "soil3", "dome")
    if st == 0:
        ic.part(ic.ellipse(12.0, 15.0, 4.0, 1.4), "soil3", "dome", bias=-0.25)
        return ic.finish()
    tubers = ((7.4, 13.0, 3.0, 2.4), (12.6, 11.6, 3.6, 3.0), (17.4, 13.4, 2.8, 2.2)) if st == 2 else ((9.0, 14.0, 1.8, 1.2), (14.6, 13.6, 2.0, 1.4))
    for (x, y, rx, ry) in tubers:
        ic.part(ic.ellipse(x, y, rx, ry), "tuber", "dome")
        ic.px(int(x) - 1, int(y) - 1, C('n')); ic.px(int(x), int(y) - 1, C('o') if st == 2 else C('m'))
        if st == 2: ic.px(int(x), int(y), C('l')); ic.px(int(x) - 1, int(y), C('m'))
    if st == 2:
        ic.part(ic.line(12.6, 8.8, 12.0, 5.6, 1.0), "rootpale", "tube", axis=(12.6, 8.8, 12.0, 5.6))                    # suchý výhon
        for (x, y) in ((11, 5), (13, 6)): ic.px(x, y, C('8'))
    return ic.finish()


def patch_sleeper(st):
    """Kořenový most: z boku kořene vyrůstají tmavé oblouky postranních kořenů se svítící žilkou."""
    ic = Icon(PW, PH)
    ic.part(ic.ellipse(12.0, 16.4, 11.4, 3.0), "bark3", "flat", bias=0.05)
    for (x0, x1, y) in ((3, 9, 16), (13, 20, 17), (7, 15, 18)): ic.part(ic.line(x0, y, x1, y, 1.0), "bark3", "flat", bias=-0.4)
    if st == 0:
        for (x, y) in ((8.0, 15.0), (15.4, 15.4)):
            ic.part(ic.ellipse(x, y, 1.8, 1.1), "bark3", "dome", bias=0.2)
            ic.px(int(x), int(y), C('Z'))
        return ic.finish()
    arcs = ((4.6, 12.6, 15.6, 8.0 if st == 2 else 3.4), (11.0, 19.6, 16.0, 10.0 if st == 2 else 4.2))
    yy_xx = __import__("numpy").mgrid[0:PH, 0:PW].astype(float) + 0.5
    yy, xx = yy_xx
    for (xa, xb, base, h) in arcs:
        cx, rx = (xa + xb) / 2, (xb - xa) / 2
        outer = ((xx - cx) / (rx + 1.1)) ** 2 + ((yy - base) / (h + 1.1)) ** 2 <= 1.0
        inner = ((xx - cx) / max(rx - 1.1, 0.5)) ** 2 + ((yy - base) / max(h - 1.1, 0.5)) ** 2 <= 1.0
        ic.part(outer & ~inner & (yy < base + 0.6), "bark3", "dome")
        if st == 2:
            ic.px(int(cx), int(base - h), C('n')); ic.px(int(cx) + 1, int(base - h) + 1, C('m'))
    return ic.finish()


def patch_shoot(st):
    """Kmen: mříží ocelové lávky se prodral rudý výhonek, u paty mu tepe záře."""
    ic = Icon(PW, PH)
    m = ic.ellipse(12.0, 16.4, 11.4, 3.0)
    ic.part(m, "grate", "flat")
    for y in range(13, 20):
        for x in range(PW):
            if m[y, x] and (x % 3 == 0 or y % 2 == 0): ic.shade_px(x, y, -2)
    if st == 0:
        ic.part(ic.ellipse(12.0, 15.6, 1.6, 1.0), "heart", "dome", bias=-0.1)
        ic.px(12, 15, C('5'))
        return ic.finish()
    if st == 1:
        ic.part(ic.line(12.0, 16.0, 12.4, 10.6, 1.6), "heart", "tube", axis=(12.0, 16.0, 12.4, 10.6))
        ic.part(ic.ellipse(13.0, 10.4, 1.4, 1.2), "heart", "dome")
        ic.px(11, 15, C('6'))
        return ic.finish()
    ic.part(ic.ellipse(12.0, 15.4, 3.2, 1.4), "heart", "dome", bias=0.1)                                         # záře u paty
    ic.part(ic.line(12.0, 15.6, 11.4, 6.0, 1.8), "heart", "tube", axis=(12.0, 15.6, 11.4, 6.0))
    ic.part(ic.line(11.4, 6.4, 13.2, 3.2, 1.4), "heart", "tube", axis=(11.4, 6.4, 13.2, 3.2))
    ic.part(ic.ellipse(14.6, 3.6, 1.8, 1.6), "heart", "dome")                                                     # rozvinující se vršek
    ic.px(14, 4, C('2'))
    for (x, y, rx) in ((8.0, 10.6, 2.6), (15.6, 9.0, 2.4)):
        ic.part(ic.ellipse(x, y, rx, 1.3), [C('7'), C('8'), C('9'), C('0')], "dome")
    ic.px(12, 15, C('6')); ic.px(11, 14, C('5'))
    return ic.finish()


PATCHES = {f"PATCH_{n}_{st}": (lambda f=f, st=st: f(st)) for n, f in
           (("HAIR", patch_hair), ("TUBER", patch_tuber), ("SLEEPER", patch_sleeper), ("SHOOT", patch_shoot)) for st in range(3)}


# ═════════ NÁSTROJE SVĚTA 3 (docs/adr/0148): Kořen Spící, bledý kořen a Srdeční výhonek ═════════
# Tvary jsou stejné jako u nižších stupňů (rodiny nástrojů drží tvar), materiál je nový: tmavě fialová „kamenná“
# kůra Spící se svítícími žilkami, násada z bledého kořene, rudý pruh / tlukot Srdečního výhonku.
import numpy as _np  # noqa: E402
import gather2_art as G2  # noqa: E402
import region2_gear as RG  # noqa: E402
import dig_art as DA  # noqa: E402
import herb_art as HA  # noqa: E402

R["sleeperwood"] = [(0x18, 0x10, 0x24), (0x34, 0x22, 0x4C), (0x52, 0x38, 0x74), (0x74, 0x58, 0x9E), (0xA0, 0x86, 0xCC), (0xD8, 0xC8, 0xF4)]
R["rootwood"] = [(0x4A, 0x3A, 0x2C), (0x7C, 0x66, 0x4C), (0xAE, 0x96, 0x74), (0xD8, 0xC4, 0x9C), (0xF4, 0xE8, 0xC8)]
GLOW = [RP['k'], RP['l'], RP['m'], RP['n'], RP['o']]
HEART = [RP['2'], RP['3'], RP['4'], RP['5']]
for d in (RG.METAL, DA.METAL, HA.METAL): d["deep"] = "sleeperwood"
for d in (RG.WOOD, RG.ROD_WOOD, DA.HANDLE, HA.HANDLE): d["deep"] = "rootwood"


def _recolor(out, src, dst):
    """Přebarví pixely jedné rampy na jinou (podle pořadí odstínu)."""
    for i, c in enumerate(src):
        m = (out[..., 3] == 255) & _np.all(out[..., :3] == c, axis=-1)
        out[m, :3] = dst[min(i * len(dst) // len(src), len(dst) - 1)]
    return out


def _dots(out, pts):
    for (x, y, c) in pts:
        if out[y, x, 3] == 255 and tuple(out[y, x, :3]) != (0x14, 0x0C, 0x1C): out[y, x, :3] = c
    return out


def _with_tc(fn, **over):
    old = dict(G2.TC); G2.TC.update(over)
    try: return fn()
    finally: G2.TC.clear(); G2.TC.update(old)


_SLEEP_TC = dict(c=R["sleeperwood"][1], d=R["sleeperwood"][2], e=R["sleeperwood"][3], f=R["sleeperwood"][5], b=R["sleeperwood"][0],
                 g=GLOW[0], h=GLOW[1], i=GLOW[2], j=GLOW[3], k=GLOW[4],
                 o=R["rootwood"][3], m=R["rootwood"][1], n=R["rootwood"][3], l=R["rootwood"][1], t=R["rootwood"][3], r=R["rootwood"][1],
                 s=RP['3'], p=RP['2'], q=RP['4'], u=RP['j'], v=RP['h'])


def deep_pickaxe():
    out = _with_tc(G2.obsidian_pickaxe, **_SLEEP_TC)
    return _dots(out, ((6, 2, GLOW[3]), (11, 2, GLOW[2]), (4, 12, RP['4']), (5, 11, RP['3'])))


def deep_axe():
    out = _with_tc(G2.obsidian_axe, **_SLEEP_TC)
    return _dots(out, ((12, 4, GLOW[3]), (13, 6, GLOW[2]), (11, 7, GLOW[2])))


def deep_net():
    out = _with_tc(G2.cobalt_net, **_SLEEP_TC)
    return _dots(out, ((10, 5, GLOW[4]), (9, 6, GLOW[2])))


def deep_picker():
    out = RG.picker("deep")
    _recolor(out, R["red"], GLOW)                                          # v koši místo jablka svítí hlíza
    return _dots(out, ((10, 2, GLOW[3]), (11, 3, GLOW[2]), (12, 2, GLOW[4]), (11, 8, GLOW[3]), (11, 9, GLOW[1])))


def deep_rod():
    out = RG.rod("deep")
    _recolor(out, R["red"], GLOW[1:])                                     # splávek ze světélkující hlízy
    return _dots(out, ((15, 11, GLOW[4]), (7, 13, RP['4'])))


def deep_trowel():
    out = DA.trowel("deep")
    return _dots(out, ((10, 5, GLOW[3]), (12, 3, GLOW[2]), (11, 4, GLOW[2]), (6, 10, RP['4'])))


def deep_brush():
    out = DA.brush("deep")
    _recolor(out, R["yellow"], R["rootwood"])                              # štětiny z vláskových kořínků
    return _dots(out, ((8, 7, GLOW[3]), (13, 2, GLOW[4]), (11, 5, GLOW[2])))


def deep_sickle():
    out = HA.sickle("deep")
    return _dots(out, ((8, 2, RP['4']), (11, 2, RP['3']), (13, 4, RP['4']), (3, 10, GLOW[3])))


def deep_spade():
    wood = {'R': R["rootwood"][0], 'S': R["rootwood"][1], 'T': R["rootwood"][3], 'U': R["rootwood"][3], 'V': R["rootwood"][4]}
    rm = R["sleeperwood"]; m = {str(i + 1): rm[min(i, 5)] for i in range(6)}
    ic = Icon()
    for y, r in enumerate(SPADE):
        for x, ch in enumerate(r):
            if ch != '.': ic.px(x, y, wood.get(ch) or m[ch])
    for (x, y, c) in ((11, 4, RP['4']), (12, 4, RP['2']), (10, 5, RP['5']), (11, 5, RP['3']),           # výhonek proráží násadu
                      (5, 10, GLOW[3]), (6, 11, GLOW[2]), (5, 12, GLOW[2]), (7, 9, GLOW[4])):         # žilky v listu
        ic.px(x, y, c)
    return ic.finish(seams=False)


DEEP_TOOLS = {"DEEP_PICKAXE": deep_pickaxe, "DEEP_AXE": deep_axe, "DEEP_NET": deep_net, "DEEP_PICKER": deep_picker,
              "DEEP_ROD": deep_rod, "DEEP_TROWEL": deep_trowel, "DEEP_BRUSH": deep_brush, "DEEP_SICKLE": deep_sickle,
              "DEEP_SPADE": deep_spade}


def skill_icon():
    """Ikona Kořenářství (strom dovedností, deník, mapa zóny): měděný rýč a před ním světélkující hlíza s kořínky –
    rýč sám na mapě vypadal jako klíč nebo mrkev."""
    rm = R["copper"]
    m = {str(i + 1): rm[min(i, len(rm) - 1)] for i in range(6)}
    ic = Icon()
    for y, r in enumerate(SPADE):
        for x, ch in enumerate(r):
            if ch != '.': ic.px(x, y, WOOD.get(ch) or m[ch])
    tuber = ["...89..",
             ".KQRQK.",
             "KQRSRQK",
             "QRSonRq",
             "QRnmlRq",
             "KqRlRqK",
             ".h.h.h."]
    for y, r in enumerate(tuber):
        for x, ch in enumerate(r):
            if ch != '.': ic.px(8 + x, 8 + y, OUT if ch == 'K' else RP[ch])
    return ic.finish(seams=False)


TOOLS = {"SPADE_OLD": spade_old, "SPADE_COPPER": spade_copper, "SPADE_SILVER": spade_silver, "SPADE_GOLD": spade_gold}
SETS = {"RSET_HOOD": ROOT_HOOD, "RSET_APRON": ROOT_APRON, "RSET_PANTS": ROOT_PANTS, "RSET_BOOTS": ROOT_BOOTS}
SET_ICONS = {k: (lambda rows=v: grid(rows)) for k, v in SETS.items()}

if __name__ == "__main__":
    sheet([skill_icon()] + [f() for f in TOOLS.values()] + [f() for f in SET_ICONS.values()] + [f() for f in RESOURCE_ICONS.values()],
          "/tmp/_rrow0.png", scale=10)
    sheet([f() for f in PATCHES.values()], "/tmp/_rrow1.png", scale=10)
    sheet([f() for f in DEEP_TOOLS.values()], os.path.join(HERE, "deep_tools_preview.png"), scale=10)
    from PIL import Image
    a, b = Image.open("/tmp/_rrow0.png"), Image.open("/tmp/_rrow1.png")
    out = Image.new("RGBA", (max(a.width, b.width), a.height + b.height), (0x2A, 0x1A, 0x34, 255))
    out.paste(a, (0, 0)); out.paste(b, (0, a.height)); out.save(os.path.join(HERE, "root_preview.png"))
    print("ok")
