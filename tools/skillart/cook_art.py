"""
Vaření (docs/adr/0145) – objemový pixel art (iconkit): koření 12 × 12 a ikona dovednosti 16 × 16 (měděný hrnec s naběračkou).
Náhled: python tools/skillart/cook_art.py → tools/skillart/cook_preview.png
"""
import os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from iconkit import Icon, R, sheet  # noqa: E402
import dig_art  # noqa: E402,F401  (rampy clay, terracotta, …)
import herb_art  # noqa: E402,F401  (rampy leaf, moss, …)

R["salt"] = [(0x5A, 0x5E, 0x7E), (0x98, 0xA2, 0xBC), (0xCC, 0xD6, 0xE6), (0xEE, 0xF4, 0xFA), (0xFF, 0xFF, 0xFF)]
R["cumin"] = [(0x3A, 0x26, 0x16), (0x6A, 0x4A, 0x26), (0x9A, 0x74, 0x3E), (0xC6, 0xA2, 0x5E), (0xEA, 0xD0, 0x8C)]
R["honey"] = [(0x5A, 0x22, 0x08), (0xA4, 0x50, 0x0C), (0xE0, 0x8C, 0x14), (0xFF, 0xC0, 0x30), (0xFF, 0xE6, 0x84), (0xFF, 0xFA, 0xD8)]
R["comb"] = [(0x6A, 0x3E, 0x10), (0xB0, 0x78, 0x20), (0xE6, 0xB4, 0x44), (0xFF, 0xDC, 0x7A), (0xFF, 0xF2, 0xC0)]
R["cinnamon"] = [(0x34, 0x12, 0x0E), (0x62, 0x26, 0x14), (0x94, 0x44, 0x20), (0xC0, 0x6A, 0x34), (0xE4, 0x9A, 0x5C)]
R["pepper"] = [(0x16, 0x10, 0x12), (0x32, 0x26, 0x24), (0x52, 0x40, 0x36), (0x7A, 0x64, 0x52), (0xB0, 0x98, 0x80)]
R["dill"] = [(0x14, 0x3A, 0x22), (0x24, 0x62, 0x2C), (0x44, 0x92, 0x36), (0x7C, 0xC2, 0x4A), (0xC0, 0xEC, 0x7E)]
R["thyme"] = [(0x22, 0x2E, 0x2A), (0x3E, 0x52, 0x3C), (0x62, 0x7A, 0x50), (0x90, 0xA6, 0x6E), (0xC4, 0xD4, 0x98)]
R["saffron"] = [(0x4A, 0x06, 0x0C), (0x8C, 0x10, 0x14), (0xD0, 0x2A, 0x1A), (0xFF, 0x62, 0x26), (0xFF, 0xA8, 0x50)]
R["stem_tan"] = [(0x4A, 0x3A, 0x22), (0x7A, 0x66, 0x3A), (0xAA, 0x92, 0x56), (0xD2, 0xBC, 0x7E)]


# ═════════ KOŘENÍ 12 × 12 ═════════
def salt():
    """Sůl: hromádka bílých krystalků, navrchu ostré kostičky s jiskrou."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 9.0, 5.2, 2.6), "salt", "dome", bias=-0.06)
    ic.part(ic.ellipse(6.0, 7.2, 3.6, 2.8), "salt", "dome")
    for (x0, y0) in ((3, 4), (6, 3), (8, 5)):                                   # krystalky – kostky s plochou nahoře
        ic.part(ic.rect(x0, y0, x0 + 1, y0 + 1), "salt", "flat", bias=0.15)
        ic.shade_px(x0 + 1, y0 + 1, -2)
    for (x, y) in ((2, 8), (5, 9), (9, 8), (7, 10), (4, 7)): ic.shade_px(x, y, -1)
    ic.px(6, 2, R["salt"][4]); ic.px(10, 4, R["salt"][4])
    return ic.finish()


def _crevices(ic, masks, ramp_dark):
    """Mezi překrývajícími se kulatými kusy tmavá spára – každý přední kus dostane tmavý okraj tam, kde leží na zadním."""
    for i, m in enumerate(masks):
        under = np.zeros_like(m)
        for j in range(i): under |= masks[j]
        for y, x in zip(*np.nonzero(m)):
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                X, Y = x + dx, y + dy
                if 0 <= X < ic.w and 0 <= Y < ic.h and under[Y, X] and not m[Y, X]:
                    ic.px(x, y, ramp_dark); break


def cumin():
    """Kmín: tři oválná semínka šikmo vedle sebe, po délce světlé žebro a tmavá rýha."""
    ic = Icon(12, 12)
    yy, xx = np.mgrid[0:12, 0:12].astype(np.float32) + 0.5
    for (cx, cy, ang) in ((3.6, 3.6, -0.6), (8.4, 4.6, -0.9), (5.0, 8.8, -0.45)):
        ca, sa = np.cos(ang), np.sin(ang)
        u = (xx - cx) * ca + (yy - cy) * sa; v = -(xx - cx) * sa + (yy - cy) * ca
        ic.part((u / 3.2) ** 2 + (v / 1.5) ** 2 <= 1.0, "cumin", "dome")
        for t in (-1.6, -0.6, 0.4, 1.4):
            ic.shade_px(int(cx + ca * t), int(cy + sa * t), -2)                  # rýha
            ic.shade_px(int(cx + ca * t - sa * 1.0), int(cy + sa * t + ca * -1.0), 1)   # žebro
    return ic.finish()


def honey():
    """Med: šestiboký kus plástve – voskové stěnky a tmavé buňky plné medu, z rohu kane zlatá kapka."""
    ic = Icon(12, 12)
    ic.part(ic.poly([(3.0, 0.8), (8.6, 0.8), (11.4, 5.4), (8.6, 10.0), (3.0, 10.0), (0.4, 5.4)]), "comb", "dome", bias=0.08)
    for (cx, cy) in ((4, 3), (7, 3), (2, 6), (5, 5), (8, 6), (4, 8), (7, 8)):    # buňky 2 × 2: med uvnitř, světlá stěnka
        ic.px(cx, cy, R["honey"][3]); ic.px(cx + 1, cy, R["honey"][2])
        ic.px(cx, cy + 1, R["honey"][2]); ic.px(cx + 1, cy + 1, R["honey"][1])
    ic.part(ic.line(9.6, 8.6, 9.8, 10.4, 1.4) | ic.ellipse(9.8, 10.6, 1.3, 1.2), "honey", "dome", bias=0.12)   # stékající kapka
    ic.px(9, 10, R["honey"][5])
    return ic.finish()


def cinnamon():
    """Skořice: dvě svinuté tyčinky křížem, na koncích vidět spirála kůry."""
    ic = Icon(12, 12)
    ic.part(ic.line(1.6, 9.6, 9.6, 2.0, 2.6), "cinnamon", "tube", axis=(1.6, 9.6, 9.6, 2.0))
    ic.part(ic.line(2.6, 3.2, 10.6, 9.8, 2.6), "cinnamon", "tube", axis=(2.6, 3.2, 10.6, 9.8), bias=0.06)
    for (x, y) in ((10, 9), (2, 3)):                                            # spirála na čele
        ic.px(x, y, R["cinnamon"][4]); ic.px(x - 1 if x > 5 else x + 1, y, R["cinnamon"][1])
    ic.px(9, 2, R["cinnamon"][4]); ic.px(1, 9, R["cinnamon"][1])
    for t in (0.35, 0.65): ic.shade_px(int(2.6 + 8 * t), int(3.2 + 6.6 * t), -2)   # švy svinutí
    return ic.finish()


def pepper():
    """Pepř: tři kulatá zrnka (4 × 4 px) se spárami, odlesk vlevo nahoře a vráska vpravo dole."""
    ic = Icon(12, 12)
    corns = ((5.5, 3.5), (2.5, 9.0), (8.5, 9.0))
    for (cx, cy) in corns:
        ic.part(ic.ellipse(cx, cy, 2.45, 2.45), "pepper", "dome", bias=0.12)
    for (cx, cy) in corns:
        ic.px(int(cx) - 1, int(cy) - 1, R["pepper"][4]); ic.shade_px(int(cx) + 1, int(cy) + 1, -1)
    return ic.finish()


def dill():
    """Kopr: stonek s rozvětvenými jemnými lístky jako peříčka."""
    ic = Icon(12, 12)
    ic.part(ic.line(3.0, 11.4, 6.6, 2.0, 1.0), "dill", "tube", axis=(3.0, 11.4, 6.6, 2.0))
    for (x0, y0, x1, y1) in ((4.6, 7.0, 1.2, 4.6), (5.4, 5.2, 9.8, 3.6), (4.0, 9.2, 8.6, 8.2), (6.2, 3.2, 3.2, 1.0), (5.0, 6.4, 9.4, 6.2)):
        ic.part(ic.line(x0, y0, x1, y1, 1.0), "dill", "tube", axis=(x0, y0, x1, y1), bias=0.08)
        for t in (0.4, 0.8):                                                    # jemné lístky kolmo
            x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            ic.px(int(x), int(y) - 1, R["dill"][4]); ic.px(int(x) + 1, int(y) + 1, R["dill"][2])
    return ic.finish()


def thyme():
    """Tymián: dřevnatá snítka s drobnými šedozelenými lístky v párech, nahoře fialový kvítek."""
    ic = Icon(12, 12)
    ic.part(ic.line(2.4, 11.2, 8.6, 2.4, 1.0), "stem_tan", "tube", axis=(2.4, 11.2, 8.6, 2.4))
    for t in (0.18, 0.36, 0.54, 0.72):
        x, y = 2.4 + 6.2 * t, 11.2 - 8.8 * t
        ic.part(ic.ellipse(x - 1.6, y - 0.4, 1.3, 0.9), "thyme", "dome")
        ic.part(ic.ellipse(x + 1.6, y + 0.4, 1.3, 0.9), "thyme", "dome", bias=-0.06)
    ic.part(ic.ellipse(8.8, 2.0, 1.4, 1.2), [(0x3A, 0x1E, 0x4A), (0x6E, 0x3E, 0x8A), (0xA8, 0x74, 0xC4), (0xDA, 0xB4, 0xEE)], "dome")
    return ic.finish()


def saffron():
    """Šafrán: malá hliněná miska, z ní přetékají rudooranžové nitky blizen."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 8.6, 5.0, 2.8) & ic.rect(0, 8, 11, 11), "terracotta", "dome")
    ic.part(ic.ellipse(6.0, 8.2, 4.6, 1.4), "clay", "flat", bias=-0.25)          # ústí misky
    for (x0, y0, x1, y1) in ((3.0, 8.0, 4.6, 3.4), (5.0, 8.0, 6.2, 2.4), (7.0, 8.0, 8.8, 3.0), (8.4, 8.2, 10.6, 6.0), (4.0, 8.0, 2.0, 5.4)):
        ic.part(ic.line(x0, y0, x1, y1, 1.0), "saffron", "tube", axis=(x0, y0, x1, y1))
        ic.px(int(x1), int(y1), R["saffron"][4])
    return ic.finish()


# ═════════ VZÁCNÁ KOŘENÍ 12 × 12 (druhé ve skupině povolání, padají od levelu 10 Vaření) ═════════
R["ember"] = [(0x3A, 0x06, 0x10), (0x82, 0x12, 0x14), (0xCC, 0x32, 0x16), (0xFF, 0x72, 0x22), (0xFF, 0xB8, 0x48), (0xFF, 0xF0, 0xA8)]
R["moon"] = [(0x26, 0x24, 0x4E), (0x4A, 0x4E, 0x88), (0x7E, 0x88, 0xC0), (0xB4, 0xC0, 0xE6), (0xE4, 0xEC, 0xFF), (0xFF, 0xFF, 0xFF)]
R["chili"] = [(0x3E, 0x06, 0x16), (0x86, 0x0E, 0x1C), (0xCE, 0x22, 0x22), (0xFF, 0x5A, 0x3A), (0xFF, 0xA8, 0x8A)]
R["glow"] = [(0x24, 0x3A, 0x0E), (0x4E, 0x7A, 0x10), (0x8E, 0xBE, 0x1E), (0xCC, 0xEC, 0x44), (0xF2, 0xFF, 0x9A), (0xFF, 0xFF, 0xE0)]
R["kelp"] = [(0x10, 0x26, 0x36), (0x16, 0x4A, 0x52), (0x22, 0x7A, 0x72), (0x48, 0xAE, 0x96), (0x9A, 0xE0, 0xC4)]
R["wisp"] = [(0x10, 0x30, 0x46), (0x1E, 0x60, 0x7A), (0x3A, 0x9C, 0xB0), (0x7C, 0xD8, 0xE0), (0xC8, 0xFA, 0xFA), (0xFF, 0xFF, 0xFF)]
R["amber"] = [(0x4A, 0x1C, 0x0A), (0x8A, 0x42, 0x0E), (0xC8, 0x7A, 0x1A), (0xEE, 0xB0, 0x40), (0xFF, 0xDE, 0x8A), (0xFF, 0xF6, 0xD8)]


def _spark(out, pts, ramp, k=None):
    """Jiskry mimo tvar (bez obrysu) – jen do průhledných pixelů."""
    for (x, y, i) in pts:
        if out[y, x, 3] == 0:
            out[y, x, :3] = R[ramp][i if k is None else k]; out[y, x, 3] = 255
    return out


def ember_salt():
    """Žhnoucí sůl: hromádka krystalků jako sůl, ale rudá a s žhnoucím jádrem mezi kostičkami, nad ní jiskry."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 9.0, 5.2, 2.6), "ember", "dome", bias=-0.1)
    ic.part(ic.ellipse(6.0, 7.2, 3.6, 2.8), "ember", "dome", bias=-0.02)
    for (x0, y0) in ((3, 5), (6, 4), (8, 6)):                                   # kostičky s plochou nahoře
        ic.part(ic.rect(x0, y0, x0 + 1, y0 + 1), "ember", "flat", bias=0.2)
        ic.shade_px(x0 + 1, y0 + 1, -2)
    for (x, y) in ((5, 7), (6, 8), (7, 7), (4, 9), (8, 9)): ic.px(x, y, R["ember"][4])   # žár mezi krystalky
    ic.px(6, 7, R["ember"][5])
    return _spark(ic.finish(), ((2, 2, 4), (10, 3, 3), (9, 1, 5), (5, 1, 3)), "ember")


def moon_cumin():
    """Měsíční kmín: dvě stříbrná semínka s rýhou, za nimi tenký srpek a hvězdička."""
    ic = Icon(12, 12)
    yy, xx = np.mgrid[0:12, 0:12].astype(np.float32) + 0.5
    crescent = (((xx - 4.0) / 3.4) ** 2 + ((yy - 4.0) / 3.4) ** 2 <= 1) & ~((((xx - 5.4) / 3.0) ** 2 + ((yy - 3.0) / 3.0) ** 2) <= 1)
    ic.part(crescent, "gold", "dome", bias=0.1)
    for (cx, cy, ang) in ((5.6, 8.4, -0.5), (8.6, 6.4, -1.0)):
        ca, sa = np.cos(ang), np.sin(ang)
        u = (xx - cx) * ca + (yy - cy) * sa; v = -(xx - cx) * sa + (yy - cy) * ca
        ic.part((u / 3.0) ** 2 + (v / 1.45) ** 2 <= 1.0, "moon", "dome", bias=0.08)
        for t in (-1.2, -0.2, 0.8):
            ic.shade_px(int(cx + ca * t), int(cy + sa * t), -2)
            ic.shade_px(int(cx + ca * t + sa), int(cy + sa * t - ca), 1)
    return _spark(ic.finish(), ((10, 1, 5), (9, 2, 3), (11, 2, 3), (10, 3, 3)), "moon")


def dragon_pepper():
    """Dračí pepř: hladký zahnutý rudý lusk zužující se do špičky, zelený kalich, na špičce plamínek."""
    ic = Icon(12, 12)
    yy, xx = np.mgrid[0:12, 0:12].astype(np.float32) + 0.5
    m = np.zeros((12, 12), bool)
    for t in np.linspace(0, 1, 40):
        x, y = 3.4 + 6.4 * t, 3.2 + 7.0 * t - 2.2 * t * (1 - t) * 2
        r = 2.1 * (1 - t) + 0.5 * t
        m |= (xx - x) ** 2 + (yy - y) ** 2 <= r * r
    ic.part(m, "chili", "tube", axis=(3.4, 3.2, 9.8, 10.2), bias=0.06)
    for (x, y) in ((3, 4), (4, 4), (5, 5), (6, 6)): ic.px(x, y, R["chili"][4])        # lesk po délce
    ic.part(ic.ellipse(3.2, 2.4, 1.9, 1.2), "green", "dome", bias=0.1)               # kalich
    ic.part(ic.line(3.0, 1.6, 1.8, 0.4, 1.0), "green", "tube", axis=(3.0, 1.6, 1.8, 0.4))
    return _spark(ic.finish(), ((11, 10, 3), (11, 9, 4), (10, 8, 5), (11, 11, 2)), "ember")


def glow_honey():
    """Světluščí med: skleněná lahvička se zátkou, uvnitř zelenožlutě svítící med, kolem světlušky."""
    ic = Icon(12, 12)
    body = ic.ellipse(6.0, 7.6, 3.8, 3.6)
    ic.part(body & ic.rect(0, 0, 11, 5), "cloth_b", "dome", bias=0.2)               # prázdné sklo nahoře
    ic.part(body & ic.rect(0, 6, 11, 11), "glow", "dome", bias=0.05)                # svítící med
    ic.part(ic.rect(5, 2, 6, 3), "silver", "htube")                                # hrdlo
    ic.part(ic.rect(4, 0, 7, 1), "wood", "htube")                                  # zátka
    ic.px(4, 6, R["silver"][5]); ic.px(4, 7, R["silver"][4])                       # odlesk skla
    ic.px(5, 8, R["glow"][5]); ic.px(6, 8, R["glow"][4]); ic.px(5, 9, R["glow"][4])
    return _spark(ic.finish(), ((1, 2, 5), (1, 3, 3), (10, 1, 5), (11, 2, 3), (11, 9, 4)), "glow")


def gold_cinnamon():
    """Zlatá skořice: jedna tlustá svinutá tyčinka ze zlaté kůry, čelo se spirálou a třpyt."""
    ic = Icon(12, 12)
    ic.part(ic.line(2.0, 9.6, 9.8, 2.2, 3.2), "gold", "tube", axis=(2.0, 9.6, 9.8, 2.2))
    ic.part(ic.ellipse(9.8, 2.4, 1.7, 1.7), "gold", "flat", bias=0.2)                 # čelo
    ic.px(10, 2, R["gold"][1]); ic.px(9, 3, R["gold"][2]); ic.px(10, 3, R["gold"][4])
    for t in (0.3, 0.55, 0.8): ic.shade_px(int(2.0 + 7.8 * t), int(9.6 - 7.4 * t) + 1, -2)   # švy svinutí
    return _spark(ic.finish(), ((2, 2, 5), (1, 3, 3), (3, 3, 3), (2, 4, 3), (11, 9, 4)), "gold")


def mist_kelp():
    """Mlžná řasa: tři štíhlé zvlněné tyrkysové lupeny z kamínku, kolem cáry mlhy a bublinka."""
    ic = Icon(12, 12)
    for (xb, xt, amp, ph, bias) in ((5.0, 1.8, 0.9, 0.0, -0.06), (6.0, 6.2, 1.0, 1.6, 0.12), (7.0, 10.0, 0.8, 3.0, 0.0)):
        m = np.zeros((12, 12), bool)
        top = 1 if xb == 6.0 else 2
        for y in range(top, 11):
            t = (10 - y) / (10 - top)
            cx = xb + (xt - xb) * t + amp * np.sin(y * 1.1 + ph) * t
            w = 0.55 + 0.45 * np.sin(t * np.pi)
            for x in range(12):
                if abs(x + 0.5 - cx) <= w: m[y, x] = True
        ic.part(m, "kelp", "tube", axis=(xb, 10.0, xt, float(top)), bias=bias)
    ic.part(ic.ellipse(6.0, 10.8, 2.4, 1.0), "iron", "dome")                       # kamínek
    return _spark(ic.finish(), ((0, 6, 2), (1, 6, 3), (11, 5, 2), (10, 5, 3), (9, 1, 3)), "white")


def wisp_leaf():
    """Bludičkový lístek: průsvitný tyrkysový list s břichem a špičkou, světlá žilka s postranními žilkami, nad ním světýlko."""
    ic = Icon(12, 12)
    ic.part(ic.poly([(1.6, 10.6), (1.4, 7.0), (3.0, 4.2), (6.0, 2.4), (9.6, 1.6), (9.0, 4.6), (7.0, 8.0), (4.4, 10.0)]), "wisp", "dome", bias=0.05)
    for t in np.linspace(0.05, 0.92, 10):
        ic.px(int(2.0 + 7.0 * t), int(10.0 - 7.8 * t), R["wisp"][4])                # hlavní žilka
    for (x, y) in ((3, 7), (5, 6), (6, 4), (4, 9), (6, 7)): ic.px(x, y, R["wisp"][3])  # postranní žilky
    ic.part(ic.line(1.8, 10.6, 0.6, 11.6, 1.0), "olive", "tube", axis=(1.8, 10.6, 0.6, 11.6))
    return _spark(ic.finish(), ((10, 4, 3), (11, 4, 2), (11, 5, 5), (10, 6, 3)), "wisp")


def incense():
    """Kadidlo: tři jantarové slzy pryskyřice, průsvitné s jasným odleskem, z jedné stoupá tenký dým."""
    ic = Icon(12, 12)
    for (cx, cy, rx, ry, b) in ((3.6, 8.6, 2.6, 2.3, -0.05), (8.2, 8.8, 2.4, 2.1, 0.0), (5.8, 6.2, 2.4, 2.2, 0.12)):
        ic.part(ic.ellipse(cx, cy, rx, ry), "amber", "dome", bias=b)
    for (x, y) in ((5, 5), (3, 8), (7, 8)): ic.px(x, y, R["amber"][5])
    for (x, y) in ((6, 7), (4, 9), (8, 9)): ic.px(x, y, R["amber"][4])
    return _spark(ic.finish(), ((6, 3, 1), (7, 2, 2), (6, 1, 1), (7, 0, 2)), "white")

def flour():
    """Mouka: plátěný pytlík zavázaný provázkem, nahoře rozhrnutý a v něm bílá kopička mouky, kus se sype vedle."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 8.0, 4.6, 3.8) | ic.rect(2, 5, 9, 8), "sack", "dome", bias=0.02)          # pytel
    ic.part(ic.ellipse(6.0, 4.4, 3.8, 1.6), "sack", "flat", bias=0.15)                                # rozhrnutý okraj
    ic.part(ic.ellipse(6.0, 4.0, 3.3, 2.6) & ic.rect(0, 0, 11, 4), "linen", "dome", bias=0.35)      # kopička mouky
    ic.px(5, 2, R["linen"][4]); ic.px(4, 3, R["linen"][4])
    for x in range(3, 9): ic.px(x, 6, R["leather"][1] if x % 2 else R["leather"][2])                 # provázek
    ic.px(9, 6, R["leather"][2]); ic.px(9, 7, R["leather"][1])
    for (x, y) in ((4, 9), (7, 10), (5, 8)): ic.shade_px(x, y, -1)                                     # záhyby plátna
    return _spark(ic.finish(), ((11, 10, 3), (10, 11, 4), (11, 11, 3)), "linen")


# ═════════ IKONA DOVEDNOSTI 16 × 16 ═════════
def skill_icon():
    """Vaření: měděný hrnec s uchy, v něm polévka a dřevěná naběračka, nad ním obláčky páry (bez obrysu)."""
    ic = Icon()
    ic.part(ic.ellipse(8.0, 10.4, 6.0, 5.0) & ic.rect(0, 8, 15, 15), "copper", "dome")
    ic.part(ic.rect(0, 9, 1, 11) | ic.rect(14, 9, 15, 11), "iron", "htube")                              # ucha
    ic.part(ic.ellipse(8.0, 8.2, 6.2, 1.9), "copper", "flat", bias=0.18)                                 # lem
    ic.part(ic.ellipse(8.0, 8.4, 4.8, 1.1), [(0x5A, 0x2A, 0x10), (0x9A, 0x56, 0x1C), (0xD8, 0x96, 0x40)], "flat", bias=-0.1)  # polévka
    ic.part(ic.line(10.4, 8.0, 13.4, 2.6, 1.3), "wood", "tube", axis=(10.4, 8.0, 13.4, 2.6))             # naběračka
    for x in range(4, 13, 2): ic.shade_px(x, 14, -1)                                                    # nýty dole
    out = ic.finish()
    for (x, y, k) in ((5, 5, 2), (4, 4, 3), (5, 3, 3), (4, 2, 2), (8, 5, 2), (7, 4, 3), (8, 3, 3), (8, 1, 2)):   # pára
        if out[y, x, 3] == 0:
            out[y, x, :3] = R["white"][k]; out[y, x, 3] = 255
    return out



# ── Kořenářství (docs/adr/0147) ──
R["horseradish"] = [(0x5A, 0x4A, 0x38), (0x96, 0x82, 0x66), (0xC8, 0xB6, 0x92), (0xEC, 0xE0, 0xC4), (0xFF, 0xFA, 0xEC)]
R["ginger"] = [(0x4A, 0x2E, 0x16), (0x86, 0x5A, 0x28), (0xC0, 0x8E, 0x44), (0xE6, 0xBE, 0x72), (0xFF, 0xE6, 0xAA)]
R["rootglow"] = [(0x12, 0x38, 0x48), (0x1E, 0x6E, 0x80), (0x36, 0xA8, 0xB8), (0x74, 0xE0, 0xE4), (0xC8, 0xFF, 0xFA), (0xFF, 0xFF, 0xFF)]


def horseradish():
    """Křen: dlouhý bělavý kořen šikmo přes ikonu, vršek s tmavými listy, kroužky a nastrouhaná hromádka."""
    ic = Icon(12, 12)
    ic.part(ic.line(2.6, 9.6, 8.4, 3.8, 2.6) | ic.ellipse(8.6, 3.6, 1.6, 1.6), "horseradish", "tube", axis=(2.6, 9.6, 8.4, 3.8))
    ic.part(ic.line(2.6, 9.6, 1.0, 11.2, 1.0), "horseradish", "tube", axis=(2.6, 9.6, 1.0, 11.2))
    for (x, y) in ((4, 7), (6, 5)): ic.shade_px(x, y, -1); ic.shade_px(x + 1, y + 1, -1)                      # kroužky
    ic.part(ic.line(9.0, 3.0, 10.6, 0.8, 1.0) | ic.line(8.4, 2.6, 8.0, 0.6, 1.0), "dill", "tube", axis=(8.6, 3.0, 10.0, 0.6))
    ic.part(ic.ellipse(8.6, 10.0, 2.4, 1.2), "horseradish", "dome", bias=0.15)                                    # nastrouhaný
    return ic.finish()


def glow_ginger():
    """Světlý zázvor: hrbolatý oddenek, v ulomeném konci bledě svítí dužina."""
    ic = Icon(12, 12)
    for (x, y, rx, ry) in ((4.0, 7.6, 2.8, 2.2), (7.4, 6.4, 2.4, 2.0), (9.0, 4.2, 1.6, 1.6), (2.4, 5.0, 1.4, 1.6)):
        ic.part(ic.ellipse(x, y, rx, ry), "ginger", "dome")
    ic.part(ic.ellipse(9.4, 8.4, 1.6, 1.4), "rootglow", "dome", bias=0.2)                                          # ulomený konec
    return _spark(ic.finish(), ((10, 10, 3), (11, 9, 4), (9, 10, 2)), "rootglow")

SPICES = {"SALT": salt, "CUMIN": cumin, "HONEY": honey, "CINNAMON": cinnamon, "PEPPER": pepper, "DILL": dill, "THYME": thyme, "SAFFRON": saffron,
          "EMBER_SALT": ember_salt, "MOON_CUMIN": moon_cumin, "DRAGON_PEPPER": dragon_pepper, "GLOW_HONEY": glow_honey,
          "GOLD_CINNAMON": gold_cinnamon, "MIST_KELP": mist_kelp, "WISP_LEAF": wisp_leaf, "INCENSE": incense,
          "HORSERADISH": horseradish, "GLOW_GINGER": glow_ginger}

if __name__ == "__main__":
    from PIL import Image
    v = list(SPICES.values()); rows = [[f() for f in v[:8]], [f() for f in v[8:]], [flour(), skill_icon()]]
    for i, r in enumerate(rows): sheet(r, f"/tmp/_crow{i}.png", scale=10, bg=(0x3A, 0x26, 0x1E))
    ims = [Image.open(f"/tmp/_crow{i}.png") for i in range(len(rows))]
    out = Image.new("RGBA", (max(i.width for i in ims), sum(i.height for i in ims)), (0x3A, 0x26, 0x1E, 255))
    y = 0
    for im in ims: out.paste(im, (0, y)); y += im.height
    out.save(os.path.join(HERE, "cook_preview.png"))
    print("ok")
