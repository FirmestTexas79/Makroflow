"""
Vaření (docs/adr/0145, fáze 3) – objemový pixel art 34 jídel 12 × 12 (iconkit): misky, talíře, pečivo, hostiny.
Náhled: python tools/skillart/dish_art.py → tools/skillart/dish_preview.png
"""
import os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from iconkit import Icon, R, sheet  # noqa: E402
import cook_art  # noqa: E402,F401  (rampy koření, _spark)
from cook_art import _spark  # noqa: E402

R["crust"] = [(0x42, 0x1E, 0x10), (0x82, 0x44, 0x1A), (0xBC, 0x74, 0x30), (0xE4, 0xA6, 0x56), (0xFF, 0xD6, 0x92)]
R["crumb"] = [(0x8A, 0x6A, 0x42), (0xC4, 0xA4, 0x6C), (0xEA, 0xD2, 0x9C), (0xFA, 0xEE, 0xC8)]
R["stew"] = [(0x3A, 0x0E, 0x0C), (0x72, 0x20, 0x12), (0xA8, 0x3C, 0x1A), (0xD4, 0x66, 0x2C), (0xF0, 0x98, 0x56)]
R["cream"] = [(0x6A, 0x54, 0x3C), (0xA8, 0x90, 0x64), (0xD8, 0xC6, 0x94), (0xF2, 0xE8, 0xC2), (0xFF, 0xFB, 0xEC)]
R["broth"] = [(0x4A, 0x2C, 0x0C), (0x8A, 0x5A, 0x16), (0xC4, 0x90, 0x2C), (0xE8, 0xC2, 0x5A), (0xFF, 0xE6, 0x9C)]
R["swamp"] = [(0x1E, 0x2A, 0x14), (0x36, 0x4A, 0x1E), (0x56, 0x6E, 0x2C), (0x7E, 0x94, 0x40), (0xAE, 0xBE, 0x6A)]
R["herbsoup"] = [(0x24, 0x3A, 0x18), (0x44, 0x66, 0x24), (0x72, 0x96, 0x36), (0xA4, 0xC2, 0x56), (0xD6, 0xE8, 0x92)]
R["meat"] = [(0x34, 0x12, 0x10), (0x66, 0x26, 0x16), (0x9C, 0x44, 0x22), (0xC8, 0x6E, 0x3A), (0xEA, 0xA2, 0x6A)]
R["sausage"] = [(0x3A, 0x0C, 0x14), (0x70, 0x1A, 0x1E), (0xA8, 0x34, 0x28), (0xD4, 0x5E, 0x3E), (0xF2, 0x98, 0x72)]
R["egg"] = [(0x7A, 0x4A, 0x10), (0xC4, 0x86, 0x1C), (0xF0, 0xC0, 0x38), (0xFF, 0xE4, 0x7A), (0xFF, 0xF8, 0xC8)]
R["trout"] = [(0x34, 0x36, 0x52), (0x66, 0x70, 0x8C), (0xA2, 0xA8, 0xBE), (0xD2, 0xD6, 0xE2), (0xF6, 0xF2, 0xF6)]
R["perch"] = [(0x26, 0x30, 0x14), (0x50, 0x60, 0x1E), (0x8A, 0x96, 0x2E), (0xBE, 0xC2, 0x4E), (0xEA, 0xE6, 0x8E)]
R["rice"] = [(0x8A, 0x5A, 0x10), (0xCC, 0x92, 0x1C), (0xF2, 0xC4, 0x3A), (0xFF, 0xE4, 0x80), (0xFF, 0xF6, 0xCC)]
R["plate"] = [(0x5E, 0x5C, 0x74), (0x9A, 0xA0, 0xB4), (0xCE, 0xD4, 0xDE), (0xEE, 0xF0, 0xF4), (0xFF, 0xFF, 0xFF)]
R["flan"] = [(0x5A, 0x3A, 0x08), (0x9A, 0x6A, 0x12), (0xD4, 0xA8, 0x2C), (0xF4, 0xD6, 0x5E), (0xFF, 0xF2, 0xA6)]
R["lemon"] = [(0x7A, 0x5A, 0x08), (0xC4, 0x9A, 0x10), (0xF0, 0xD2, 0x2E), (0xFF, 0xF0, 0x80)]
R["cyanbroth"] = [(0x10, 0x34, 0x44), (0x1E, 0x60, 0x70), (0x38, 0x98, 0xA4), (0x74, 0xCC, 0xD0), (0xBE, 0xF2, 0xF0)]
R["cherry"] = [(0x48, 0x06, 0x16), (0x92, 0x10, 0x22), (0xD6, 0x2A, 0x32), (0xFF, 0x7A, 0x70)]


# ── společné díly ──
def bowl(ic, soup, mat="terracotta", cy=7.6, rx=5.4, deep=3.6, soup_bias=0.05):
    """Miska ve 3/4 pohledu: baňaté tělo, světlý lem, hladina."""
    ic.part(ic.ellipse(6.0, cy + 0.4, rx, deep) & ic.rect(0, int(cy), 11, 11), mat, "dome")
    ic.part(ic.ellipse(6.0, cy, rx, 1.9), mat, "flat", bias=0.2)
    ic.part(ic.ellipse(6.0, cy, rx - 1.0, 1.25), soup, "flat", bias=soup_bias)


def plate(ic, mat="plate", cy=9.0, rx=5.8, ry=2.6):
    """Talíř: plocha s tmavším vnitřkem a světlým okrajem."""
    ic.part(ic.ellipse(6.0, cy, rx, ry), mat, "flat", bias=0.15)
    ic.part(ic.ellipse(6.0, cy - 0.2, rx - 1.6, ry - 0.9), mat, "flat", bias=-0.15)


def steam(out, x=3, k=2):
    """Dva stoupající proužky páry (vlnka nahoru)."""
    return _spark(out, ((x, 4, k - 1), (x, 3, k), (x + 1, 2, k), (x + 1, 1, k + 1), (x + 4, 3, k - 1), (x + 4, 2, k), (x + 5, 1, k), (x + 5, 0, k + 1)), "white")


def specks(ic, pts, c):
    for (x, y) in pts: ic.px(x, y, c)


# ── 34 jídel ──
def bread():
    """Chléb: kulatý bochník s propečenou kůrkou, třemi naříznutími a moukou na vrchu."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 7.4, 5.4, 3.9), "crust", "dome", bias=0.02)
    for (x0, y0) in ((3, 6), (5, 5), (7, 5)):
        ic.px(x0, y0 + 1, R["crumb"][3]); ic.px(x0 + 1, y0, R["crumb"][2])
    specks(ic, ((4, 4), (8, 4), (6, 4)), R["crumb"][3])
    return ic.finish()


def honey_porridge():
    """Medová kaše: dřevěná miska krémové kaše, medová spirála a dřevěná lžíce."""
    ic = Icon(12, 12)
    ic.part(ic.line(8.0, 6.6, 11.0, 1.6, 1.3), "wood", "tube", axis=(8.0, 6.6, 11.0, 1.6))
    bowl(ic, "cream", "wood")
    specks(ic, ((4, 7), (5, 7), (6, 8), (7, 7), (5, 8)), R["honey"][3])
    ic.px(4, 7, R["honey"][4])
    return ic.finish()


def cumin_soup():
    """Kmínová polévka: hliněná miska světlé polévky s kmínem na hladině, nad ní pára."""
    ic = Icon(12, 12)
    bowl(ic, "cream", "terracotta", cy=8.0)
    specks(ic, ((4, 8), (6, 7), (7, 8), (8, 7)), R["cumin"][1])
    ic.px(5, 7, R["cream"][4])
    return steam(ic.finish(), 3)


def baked_apple():
    """Pečené jablko: lesklé rudé jablko na talířku, z vrchu trčí skořice, kolem karamel."""
    ic = Icon(12, 12)
    plate(ic, cy=9.6, rx=5.6, ry=2.2)
    ic.part(ic.ellipse(6.0, 7.0, 3.8, 3.4), "red", "dome", bias=0.05)
    ic.part(ic.line(6.6, 4.4, 8.4, 0.8, 1.2), "cinnamon", "tube", axis=(6.6, 4.4, 8.4, 0.8))
    specks(ic, ((3, 9), (9, 9), (8, 10)), R["honey"][2])
    ic.px(4, 5, R["red"][4]); ic.px(4, 6, R["red"][3])
    return ic.finish()


def dill_sauce():
    """Koprová omáčka: bílá miska světle zelené smetanové omáčky, navrchu snítka kopru."""
    ic = Icon(12, 12)
    bowl(ic, "herbsoup", "plate", cy=7.8, soup_bias=0.25)
    for (x0, y0, x1, y1) in ((4.0, 7.6, 7.4, 6.0), (5.6, 7.0, 8.4, 7.6)):
        ic.part(ic.line(x0, y0, x1, y1, 0.9), "dill", "tube", axis=(x0, y0, x1, y1), bias=0.1)
    return ic.finish()


def thyme_tea():
    """Tymiánový čaj: hliněný hrnek s uchem, jantarový čaj, snítka tymiánu a pára."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(9.4, 7.6, 1.9, 2.0) & ~ic.ellipse(9.4, 7.6, 0.9, 1.0), "terracotta", "dome", bias=-0.05)   # ucho
    ic.part(ic.rect(2, 5, 8, 10) | ic.ellipse(5.5, 10.0, 3.5, 1.2), "terracotta", "vtube")
    ic.part(ic.ellipse(5.5, 5.0, 3.5, 1.2), "broth", "flat", bias=0.05)
    ic.part(ic.line(4.0, 5.0, 2.0, 1.6, 0.9), "thyme", "tube", axis=(4.0, 5.0, 2.0, 1.6))
    return steam(ic.finish(), 5, 1)


def pretzel():
    """Slaný preclík: propečené sklopené smyčky s krystalky soli."""
    ic = Icon(12, 12)
    yy, xx = np.mgrid[0:12, 0:12].astype(np.float32) + 0.5
    m = np.zeros((12, 12), bool)
    for (cx, cy) in ((4.0, 5.4), (8.0, 5.4)):
        r = np.hypot(xx - cx, yy - cy); m |= (r <= 3.2) & (r >= 1.6)
    m |= ic.line(3.2, 10.4, 8.2, 6.6, 1.6) | ic.line(8.8, 10.4, 3.8, 6.6, 1.6)
    ic.part(m, "crust", "dome", bias=0.05)
    specks(ic, ((3, 3), (8, 3), (2, 6), (10, 5), (6, 8)), R["salt"][4])
    return ic.finish()


def honey_cake():
    """Medovník: trojúhelníkový řez na talířku – medové pláty a krém v pruzích, navrchu poleva."""
    ic = Icon(12, 12)
    plate(ic, cy=9.8, rx=5.8, ry=2.0)
    m = ic.poly([(1.6, 9.0), (10.4, 9.0), (10.4, 3.0), (4.0, 3.0)])
    ic.part(m, "crust", "flat", bias=0.05)
    for y in (4, 6, 8):
        for x in range(2, 11):
            if m[y, x]: ic.px(x, y, R["cream"][3] if x > 3 else R["cream"][2])
    for x in range(4, 11): ic.px(x, 3, R["honey"][4])
    ic.px(10, 4, R["crust"][1]); ic.px(10, 6, R["crust"][1])
    return ic.finish()


def _fish(ic, ramp, cx=5.4, cy=7.6, rx=3.9, ry=1.8, tail=True, bias=0.05):
    ic.part(ic.ellipse(cx, cy, rx, ry), ramp, "dome", bias=bias)
    if tail: ic.part(ic.poly([(cx + rx - 0.6, cy), (cx + rx + 2.4, cy - 1.9), (cx + rx + 2.4, cy + 1.9)]), ramp, "dome", bias=-0.05)
    ic.px(int(cx - rx + 1.2), int(cy) - 1, (0x1A, 0x10, 0x1E))


def baked_trout():
    """Pečený pstruh: celá stříbrná ryba s růžovým pruhem na talíři, plátek citronu a kopr."""
    ic = Icon(12, 12)
    plate(ic, "terracotta", cy=8.6, rx=5.9, ry=2.9)
    _fish(ic, "trout", cx=5.0, cy=7.6)
    for x in range(3, 8): ic.px(x, 8, (0xE8, 0x8E, 0x98))
    ic.part(ic.ellipse(9.4, 9.6, 1.4, 1.0), "lemon", "dome")
    ic.part(ic.line(2.6, 10.6, 5.0, 10.0, 0.9), "dill", "tube", axis=(2.6, 10.6, 5.0, 10.0))
    return ic.finish()


def pepper_goulash():
    """Pepřený guláš: miska rudohnědého guláše s kousky masa a zrnky pepře, pára."""
    ic = Icon(12, 12)
    bowl(ic, "stew", "clay", cy=7.6)
    for (cx, cy) in ((4.6, 7.3), (7.4, 7.6)):
        ic.part(ic.ellipse(cx, cy, 1.1, 0.8), "meat", "dome", bias=0.1)
    specks(ic, ((6, 7), (3, 8), (8, 7)), R["pepper"][0])
    return steam(ic.finish(), 3)


def herb_omelette():
    """Bylinková omeleta: přeložená žlutá omeleta na talíři, posypaná zelenými bylinkami."""
    ic = Icon(12, 12)
    plate(ic, cy=8.8)
    ic.part(ic.ellipse(6.0, 8.2, 4.6, 2.6) & ic.rect(0, 5, 11, 8), "egg", "dome", bias=0.05)
    ic.part(ic.ellipse(6.0, 8.0, 4.6, 0.9), "egg", "flat", bias=-0.1)
    specks(ic, ((4, 6), (6, 6), (8, 7), (5, 7)), R["herbsoup"][2])
    ic.px(7, 6, R["herbsoup"][3])
    return ic.finish()


def fish_soup():
    """Rybí polévka: měděná miska zlatého vývaru, kus ryby, kolečko mrkve a kopr."""
    ic = Icon(12, 12)
    bowl(ic, "broth", "copper", cy=7.8)
    ic.part(ic.ellipse(4.8, 7.6, 1.5, 0.8), "trout", "dome", bias=0.2)
    ic.px(7, 7, R["orange"][3]); ic.px(8, 8, R["orange"][2])
    ic.px(6, 8, R["dill"][3]); ic.px(7, 8, R["dill"][2])
    return steam(ic.finish(), 3)


def pepper_perch():
    """Okoun na pepři: zlatozelený okoun s pruhy na talíři, obalený zrnky pepře."""
    ic = Icon(12, 12)
    plate(ic, cy=8.6, rx=5.9, ry=2.9)
    _fish(ic, "perch", cx=5.0, cy=7.8)
    for x in (4, 6): ic.px(x, 7, R["perch"][1]); ic.px(x, 8, R["perch"][1])
    specks(ic, ((3, 8), (5, 9), (7, 7), (9, 10), (2, 10)), R["pepper"][0])
    return ic.finish()


def saffron_rice():
    """Šafránová rýže: hliněná miska se zlatou kupkou rýže a rudými nitkami šafránu."""
    ic = Icon(12, 12)
    bowl(ic, "rice", "clay", cy=8.0)
    ic.part(ic.ellipse(6.0, 7.6, 3.8, 2.8) & ic.rect(0, 0, 11, 7), "rice", "dome", bias=0.08)
    specks(ic, ((4, 6), (7, 5), (8, 7), (5, 7)), R["saffron"][2])
    specks(ic, ((5, 5), (6, 6)), R["rice"][4])
    return ic.finish()


def miners_goulash():
    """Hornický guláš: železný kotlík s uchem, hustý guláš s kousky masa."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 5.6, 4.6, 4.4) & ~ic.ellipse(6.0, 5.6, 3.6, 3.4) & ic.rect(0, 0, 11, 5), "iron", "tube",
            axis=(1.4, 5.6, 10.6, 5.6))                                                                           # ucho
    bowl(ic, "stew", "iron", cy=7.2, rx=5.0, deep=3.8)
    for (cx, cy) in ((4.4, 7.0), (7.0, 6.8)):
        ic.part(ic.ellipse(cx, cy, 1.0, 0.7), "meat", "dome", bias=0.15)
    ic.px(8, 7, R["cumin"][3]); ic.px(5, 7, R["pepper"][0])
    return ic.finish()


def honey_pastry():
    """Medové pečivo: tři kulaté bochánky s lesklou medovou polevou."""
    ic = Icon(12, 12)
    for (cx, cy, b) in ((3.6, 8.2, -0.05), (8.4, 8.2, -0.05), (6.0, 5.4, 0.08)):
        ic.part(ic.ellipse(cx, cy, 3.0, 2.6), "crust", "dome", bias=b)
        ic.px(int(cx) - 1, int(cy) - 1, R["honey"][4]); ic.px(int(cx), int(cy) - 1, R["honey"][3])
    return ic.finish()


def fishers_pot():
    """Rybářský kotlík: černý kotlík na drátěném uchu, vývar, z něj trčí rybí ocas a kopr."""
    ic = Icon(12, 12)
    ic.part(ic.line(1.6, 6.4, 6.0, 0.8, 0.8) | ic.line(10.4, 6.4, 6.0, 0.8, 0.8), "iron", "tube", axis=(1.6, 6.4, 10.4, 6.4))
    bowl(ic, "broth", "iron", cy=7.4, rx=5.0, deep=3.8)
    ic.part(ic.poly([(7.0, 7.2), (9.4, 3.6), (8.0, 4.2), (7.4, 3.0)]), "trout", "dome", bias=0.1)
    ic.px(4, 7, R["dill"][3]); ic.px(5, 8, R["dill"][2])
    return ic.finish()


def herb_bread():
    """Bylinkový chléb: podlouhlý bochník s bylinkami zapečenými v kůrce a naříznutím."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 7.4, 5.6, 3.4), "crust", "dome")
    for t in range(3):
        ic.px(3 + t * 2, 6 - (t % 2), R["crumb"][3]); ic.px(4 + t * 2, 5 + (t % 2), R["crumb"][2])
    specks(ic, ((3, 8), (6, 8), (8, 7), (9, 9), (4, 9)), R["herbsoup"][2])
    return ic.finish()


def saffron_cake():
    """Šafránový koláč: kulatý zlatý korpus, vykrojený dílek ukazuje vláčné nitro, poleva s medem."""
    ic = Icon(12, 12)
    plate(ic, cy=9.6, rx=5.8, ry=2.0)
    ic.part(ic.rect(1, 5, 10, 8) | ic.ellipse(5.5, 8.4, 4.6, 1.4), "rice", "vtube")
    ic.part(ic.ellipse(5.5, 5.0, 4.6, 1.6), "honey", "flat", bias=0.15)
    ic.part(ic.poly([(5.5, 5.0), (10.6, 5.0), (10.6, 8.4)]) & ic.rect(6, 5, 11, 9), "crumb", "flat", bias=0.1)   # řez
    specks(ic, ((3, 5), (5, 4)), R["saffron"][2])
    return ic.finish()


def swamp_soup():
    """Bažinná polévka: dřevěná miska kalné zelené polévky, plátek houby a bublina."""
    ic = Icon(12, 12)
    bowl(ic, "swamp", "wood", cy=7.8)
    ic.part(ic.ellipse(4.6, 7.6, 1.4, 0.8), "cream", "dome", bias=0.1)
    ic.px(7, 7, R["swamp"][4]); ic.px(8, 8, R["swamp"][3])
    return _spark(ic.finish(), ((7, 5, 3), (6, 4, 2), (8, 3, 3)), "herbsoup")


def hero_feast():
    """Hostina hrdiny: prkénko s pečeným stehnem na kosti a krajícem chleba."""
    ic = Icon(12, 12)
    ic.part(ic.rect(0, 8, 11, 10), "wood", "htube")
    ic.part(ic.ellipse(2.6, 6.8, 2.4, 2.2), "crust", "dome", bias=-0.05)                     # chleba
    ic.part(ic.line(8.0, 5.0, 10.8, 2.0, 1.0), "bone", "tube", axis=(8.0, 5.0, 10.8, 2.0))   # kost
    ic.part(ic.ellipse(6.8, 6.4, 3.0, 2.2), "meat", "dome", bias=0.08)
    ic.px(10, 1, R["bone"][3]); ic.px(11, 2, R["bone"][2])
    ic.px(5, 5, R["meat"][4])
    return ic.finish()


def sweet_feast():
    """Sladká hostina: dvoupatrový dort s polevou a třešní nahoře."""
    ic = Icon(12, 12)
    plate(ic, cy=10.2, rx=5.8, ry=1.6)
    ic.part(ic.rect(1, 7, 10, 9) | ic.ellipse(5.5, 9.3, 4.6, 1.0), "crust", "vtube")
    ic.part(ic.ellipse(5.5, 7.0, 4.6, 1.2), "cream", "flat", bias=0.2)
    ic.part(ic.rect(3, 4, 8, 6) | ic.ellipse(5.5, 6.4, 2.8, 0.8), "crust", "vtube", bias=0.05)
    ic.part(ic.ellipse(5.5, 4.0, 2.8, 0.9), "cream", "flat", bias=0.2)
    ic.part(ic.ellipse(5.6, 2.4, 1.2, 1.1), "cherry", "dome")
    specks(ic, ((2, 8), (8, 8), (4, 5)), R["honey"][4])
    return ic.finish()


def fish_feast():
    """Rybí hostina: velký stříbrný podnos s celou rybou šikmo, citronem a koprem."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 8.0, 6.0, 3.4), "copper", "flat", bias=0.1)
    ic.part(ic.ellipse(6.0, 7.8, 4.6, 2.4), "copper", "flat", bias=-0.2)
    ic.part(ic.line(2.0, 9.0, 8.4, 6.2, 2.6), "trout", "tube", axis=(2.0, 9.0, 8.4, 6.2), bias=0.05)
    ic.part(ic.poly([(8.0, 6.4), (10.8, 4.2), (10.6, 7.6)]), "trout", "dome")
    ic.px(2, 8, (0x1A, 0x10, 0x1E))
    ic.part(ic.ellipse(3.0, 5.6, 1.2, 0.9), "lemon", "dome"); ic.part(ic.ellipse(9.2, 9.6, 1.2, 0.9), "lemon", "dome")
    ic.px(6, 9, R["dill"][3]); ic.px(7, 9, R["dill"][2])
    return ic.finish()


def ancient_dish():
    """Prastarý pokrm: bronzová obřadní mísa s víkem a úchytem, z pod víka stoupá zlatá pára."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 8.6, 5.0, 2.8) & ic.rect(0, 8, 11, 11), "bronze", "dome")
    ic.part(ic.ellipse(6.0, 7.0, 5.2, 3.0) & ic.rect(0, 0, 11, 7), "gold", "dome", bias=0.02)       # víko
    ic.part(ic.ellipse(6.0, 7.6, 5.4, 0.9), "bronze", "flat", bias=0.2)
    ic.part(ic.ellipse(6.0, 3.6, 1.2, 1.0), "gold", "dome", bias=0.15)                              # úchyt
    specks(ic, ((3, 6), (9, 6)), R["lapis"][2])
    return _spark(ic.finish(), ((1, 4, 4), (0, 3, 3), (11, 4, 4), (11, 3, 3), (6, 1, 5)), "gold")


def pepper_toast():
    """Pepřová topinka: opečený krajíc s máslem a černými zrnky pepře."""
    ic = Icon(12, 12)
    ic.part(ic.poly([(2.0, 3.0), (10.0, 2.2), (10.6, 10.4), (1.6, 10.6)]) | ic.ellipse(6.0, 3.0, 4.2, 1.8), "crust", "flat", bias=-0.05)
    ic.part(ic.poly([(3.0, 4.2), (9.0, 3.6), (9.4, 9.4), (2.8, 9.6)]), "crumb", "dome", bias=0.05)
    ic.part(ic.rect(5, 5, 7, 6), "egg", "dome", bias=0.3)                                         # plátek másla
    specks(ic, ((3, 8), (4, 6), (8, 8), (6, 9), (8, 4), (3, 4)), R["pepper"][0])
    return ic.finish()


def farm_sausage():
    """Selská klobása: dvě zahnuté klobásy na talíři s kmínem a hořčicí."""
    ic = Icon(12, 12)
    plate(ic, cy=8.8)
    for (y0, b) in ((6.4, 0.06), (8.6, -0.02)):
        m = np.zeros((12, 12), bool)
        for t in np.linspace(0, 1, 30):
            x = 2.0 + 8.0 * t; y = y0 - 1.6 * np.sin(t * np.pi)
            m |= ic.ellipse(x, y, 1.25, 1.25)
        ic.part(m, "sausage", "tube", axis=(2.0, y0, 10.0, y0), bias=b)
    specks(ic, ((4, 4), (7, 4), (5, 7)), R["cumin"][3])
    ic.px(10, 10, R["egg"][2]); ic.px(9, 10, R["egg"][3])
    return ic.finish()


def ember_roast():
    """Žhavá pečeně: plátek pečeně na talíři, v kůrce žhnou rudé praskliny, nad ní jiskry."""
    ic = Icon(12, 12)
    plate(ic, cy=9.2)
    ic.part(ic.ellipse(6.0, 7.2, 4.4, 2.8), "meat", "dome", bias=-0.04)
    for (x, y) in ((4, 6), (5, 7), (7, 6), (8, 7), (6, 8)): ic.px(x, y, R["ember"][3])
    ic.px(6, 6, R["ember"][5])
    return _spark(ic.finish(), ((3, 2, 4), (8, 1, 3), (10, 3, 4)), "ember")


def moon_loaf():
    """Měsíční bochník: stříbřitý bochník s naříznutým srpkem a hvězdným třpytem."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 7.6, 5.2, 3.8), "moon", "dome", bias=0.05)
    for (x, y) in ((6, 4), (5, 5), (4, 6), (4, 7), (5, 8), (6, 9)): ic.px(x, y, R["moon"][1])     # srpek
    for (x, y) in ((7, 4), (6, 5), (5, 6), (5, 7), (6, 8)): ic.px(x, y, R["moon"][4])
    return _spark(ic.finish(), ((10, 1, 5), (9, 2, 3), (11, 2, 3), (2, 2, 4)), "moon")


def glow_pudding():
    """Světluščí pudink: svítící zelenozlatý pudink s karamelem na talířku, kolem světlušky."""
    ic = Icon(12, 12)
    plate(ic, cy=9.8, rx=5.4, ry=1.8)
    ic.part(ic.poly([(2.4, 9.4), (9.6, 9.4), (8.2, 4.4), (3.8, 4.4)]), "glow", "vtube", bias=0.05)
    ic.part(ic.ellipse(6.0, 4.4, 2.3, 0.9), "flan", "flat", bias=-0.1)
    for (x, y) in ((4, 7), (5, 8)): ic.px(x, y, R["glow"][5])
    return _spark(ic.finish(), ((1, 3, 5), (10, 2, 5), (11, 6, 4)), "glow")


def gold_strudel():
    """Zlatý závin: šikmý závin se zlatavou kůrkou, nařezaný, posypaný cukrem."""
    ic = Icon(12, 12)
    ic.part(ic.line(1.8, 9.0, 10.0, 4.0, 4.2), "gold", "tube", axis=(1.8, 9.0, 10.0, 4.0), bias=-0.05)
    for t in (0.3, 0.55, 0.8):
        x, y = 1.8 + 8.2 * t, 9.0 - 5.0 * t
        ic.shade_px(int(x), int(y) - 1, -2); ic.shade_px(int(x) + 1, int(y), -2)
    specks(ic, ((3, 6), (6, 5), (8, 3), (5, 7)), R["white"][3])
    return ic.finish()


def dragon_chili():
    """Dračí čili: miska ohnivě rudého čili, na okraji dračí lusk s plamínkem."""
    ic = Icon(12, 12)
    bowl(ic, "chili", "clay", cy=8.0)
    specks(ic, ((4, 8), (7, 8)), R["cumin"][3])
    ic.part(ic.line(7.4, 7.0, 10.2, 3.4, 1.6), "chili", "tube", axis=(7.4, 7.0, 10.2, 3.4), bias=0.1)
    ic.px(7, 7, R["green"][2])
    return _spark(ic.finish(), ((10, 2, 4), (11, 2, 3), (11, 1, 5), (3, 5, 3)), "ember")


def mist_rolls():
    """Mlžné závitky: tři rolky v tyrkysové řase, bílá rýže a oranžová ryba uprostřed, kolem mlha."""
    ic = Icon(12, 12)
    for (cx, cy) in ((3.4, 8.2), (8.6, 8.2), (6.0, 4.8)):
        ic.part(ic.ellipse(cx, cy, 2.6, 2.4), "kelp", "dome", bias=-0.05)
        ic.part(ic.ellipse(cx, cy - 0.3, 1.7, 1.4), "plate", "flat", bias=0.1)
        ic.px(int(cx), int(cy - 0.3), R["orange"][3])
    return _spark(ic.finish(), ((0, 4, 2), (1, 4, 3), (11, 5, 2), (10, 11, 2)), "white")


def wisp_broth():
    """Bludičkový vývar: miska průzračného tyrkysového vývaru, plovoucí svítící lístek, nad ním světýlko."""
    ic = Icon(12, 12)
    bowl(ic, "cyanbroth", "slate", cy=7.8, soup_bias=0.1)
    ic.part(ic.ellipse(6.4, 7.6, 1.8, 0.7), "wisp", "dome", bias=0.2)
    return _spark(ic.finish(), ((6, 3, 5), (6, 2, 3), (5, 3, 3), (7, 3, 3), (6, 4, 4)), "wisp")


def kings_feast():
    """Královská hostina: pečená husa na zlatém podnosu, zdobená, nad ní dým kadidla."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 9.0, 6.0, 2.6), "gold", "flat", bias=0.1)
    ic.part(ic.ellipse(6.0, 8.8, 4.6, 1.8), "gold", "flat", bias=-0.15)
    ic.part(ic.ellipse(6.0, 6.8, 4.0, 2.8), "crust", "dome", bias=0.05)
    ic.part(ic.line(9.0, 6.4, 10.8, 4.6, 0.9), "bone", "tube", axis=(9.0, 6.4, 10.8, 4.6))
    ic.part(ic.line(3.0, 6.4, 1.2, 4.6, 0.9), "bone", "tube", axis=(3.0, 6.4, 1.2, 4.6))
    specks(ic, ((2, 9), (10, 9)), R["cherry"][2])
    ic.px(5, 5, R["crust"][4])
    return _spark(ic.finish(), ((6, 3, 1), (7, 2, 2), (6, 1, 1), (7, 0, 2)), "white")



# ── z Hlubiny (docs/adr/0147) ──
def horseradish_sauce():
    """Křenová omáčka: hliněná miska bílé křenové omáčky, nahoře kopeček nastrouhaného křenu a lžička."""
    ic = Icon(12, 12)
    bowl(ic, "cream", "terracotta", cy=7.6, soup_bias=0.1)
    ic.part(ic.ellipse(5.4, 6.6, 1.8, 1.0), "horseradish", "dome", bias=0.2)
    ic.part(ic.line(8.0, 7.0, 10.8, 2.6, 1.0), "silver", "tube", axis=(8.0, 7.0, 10.8, 2.6))
    return ic.finish()


def smoked_horseradish():
    """Uzené s křenem: plátky uzeného na talíři, vedle hromádka nastrouhaného křenu a krystalky soli."""
    ic = Icon(12, 12)
    plate(ic, cy=8.6)
    for (x, y) in ((3.8, 7.4), (6.0, 6.6), (8.2, 7.6)):
        ic.part(ic.ellipse(x, y, 2.0, 1.4), "meat", "dome")
        ic.px(int(x), int(y), R["meat"][4])
    ic.part(ic.ellipse(6.6, 9.4, 2.0, 1.0), "horseradish", "dome", bias=0.2)
    specks(ic, ((3, 9), (9, 9)), R["salt"][3])
    return ic.finish()


def ginger_tea():
    """Zázvorový čaj z Hlubiny: tmavý hrnek, jantarový čaj se svítícím plátkem zázvoru, tymián a pára."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(9.4, 7.6, 1.9, 2.0) & ~ic.ellipse(9.4, 7.6, 0.9, 1.0), "slate", "dome", bias=-0.05)
    ic.part(ic.rect(2, 5, 8, 10) | ic.ellipse(5.5, 10.0, 3.5, 1.2), "slate", "vtube")
    ic.part(ic.ellipse(5.5, 5.0, 3.5, 1.2), "broth", "flat", bias=0.05)
    ic.part(ic.ellipse(5.0, 5.0, 1.4, 0.7), "rootglow", "dome", bias=0.3)
    ic.part(ic.line(7.2, 5.0, 9.0, 1.8, 0.9), "thyme", "tube", axis=(7.2, 5.0, 9.0, 1.8))
    return steam(ic.finish(), 3, 1)

DISHES = {
    "BREAD": bread, "HONEY_PORRIDGE": honey_porridge, "CUMIN_SOUP": cumin_soup, "BAKED_APPLE": baked_apple,
    "DILL_SAUCE": dill_sauce, "THYME_TEA": thyme_tea, "PRETZEL": pretzel, "HONEY_CAKE": honey_cake,
    "BAKED_TROUT": baked_trout, "PEPPER_GOULASH": pepper_goulash, "HERB_OMELETTE": herb_omelette, "FISH_SOUP": fish_soup,
    "PEPPER_PERCH": pepper_perch, "SAFFRON_RICE": saffron_rice, "MINERS_GOULASH": miners_goulash, "HONEY_PASTRY": honey_pastry,
    "FISHERS_POT": fishers_pot, "HERB_BREAD": herb_bread, "SAFFRON_CAKE": saffron_cake, "SWAMP_SOUP": swamp_soup,
    "HERO_FEAST": hero_feast, "SWEET_FEAST": sweet_feast, "FISH_FEAST": fish_feast, "ANCIENT_DISH": ancient_dish,
    "PEPPER_TOAST": pepper_toast, "FARM_SAUSAGE": farm_sausage, "EMBER_ROAST": ember_roast, "MOON_LOAF": moon_loaf,
    "GLOW_PUDDING": glow_pudding, "GOLD_STRUDEL": gold_strudel, "DRAGON_CHILI": dragon_chili, "MIST_ROLLS": mist_rolls,
    "WISP_BROTH": wisp_broth, "KINGS_FEAST": kings_feast,
    "HORSERADISH_SAUCE": horseradish_sauce, "SMOKED_HORSERADISH": smoked_horseradish, "GINGER_TEA": ginger_tea,
}

if __name__ == "__main__":
    from PIL import Image
    v = list(DISHES.values())
    rows = [[f() for f in v[i:i + 9]] for i in range(0, len(v), 9)]
    for i, r in enumerate(rows): sheet(r, f"/tmp/_drow{i}.png", scale=10, bg=(0x3A, 0x26, 0x1E))
    ims = [Image.open(f"/tmp/_drow{i}.png") for i in range(len(rows))]
    out = Image.new("RGBA", (max(i.width for i in ims), sum(i.height for i in ims)), (0x3A, 0x26, 0x1E, 255))
    y = 0
    for im in ims: out.paste(im, (0, y)); y += im.height
    out.save(os.path.join(HERE, "dish_preview.png"))
    print("ok")


# ═════════ PODTÁCKY: 6 materiálů × 5 stupňů zdobení (rank 1–30) ═════════
R["jade"] = [(0x0E, 0x34, 0x2A), (0x1A, 0x5E, 0x46), (0x2E, 0x8E, 0x66), (0x5A, 0xC0, 0x8C), (0x9E, 0xE8, 0xBC), (0xE0, 0xFF, 0xEA)]
R["amethyst"] = [(0x2A, 0x10, 0x46), (0x50, 0x24, 0x7A), (0x7E, 0x40, 0xAE), (0xAE, 0x70, 0xD8), (0xD8, 0xB0, 0xF4), (0xF6, 0xE8, 0xFF)]
PLATE_MATS = ["clay", "copper", "silver", "gold", "jade", "amethyst"]
# ozdoby: kontrastní pásek a kameny pro každý materiál
TRIM = {"clay": ("terracotta", "lapis"), "copper": ("bronze", "verdigris"), "silver": ("lapis", "white"),
        "gold": ("bronze", "ruby"), "jade": ("gold", "white"), "amethyst": ("gold", "lapis")}


def plate_big(mat, deco):
    """Podtácek 18 × 10 ve 3/4 pohledu, stínovaný ručně (světlo zleva shora): horní plocha okraje světlá vlevo nahoře,
    vpředu tloušťka hrany, prohlubeň s vnitřním stínem nahoře a odleskem dole. Zdobení 0–4: pásek, tečky, zlatá
    linka kolem středu, kameny."""
    rm = R[mat]
    out = np.zeros((10, 18, 4), np.uint8)
    yy, xx = np.mgrid[0:10, 0:18].astype(np.float32) + 0.5
    rr = np.hypot((xx - 9.0) / 8.7, (yy - 4.6) / 4.2)
    rw = np.hypot((xx - 9.0) / 5.6, (yy - 4.4) / 2.4)
    edge = np.hypot((xx - 9.0) / 8.7, (yy - 5.4) / 4.2) <= 1.0                 # tloušťka hrany (o 1 px níž)
    lit = (-(xx - 9.0) / 8.7 - (yy - 4.6) / 4.2)                                # >0 vlevo nahoře
    def put(m, c):
        out[m, :3] = c; out[m, 3] = 255
    put(edge, rm[1])
    top = rr <= 1.0
    put(top, rm[3]); put(top & (lit > 0.35), rm[4]); put(top & (lit < -0.45), rm[2])
    well = rw <= 1.0
    put(well, rm[2]); put(well & ((yy - 4.4) / 2.4 < -0.35), rm[1]); put(well & ((yy - 4.4) / 2.4 > 0.45) & (xx > 7), rm[3])
    band, gem = TRIM[mat]
    if deco >= 1:
        put(top & ~well & (rr > 0.80) & (rr <= 0.92), R[band][2])
    if deco >= 2:
        for a in np.linspace(0, 2 * np.pi, 12, endpoint=False):
            x, y = int(9.0 + 7.5 * np.cos(a)), int(4.6 + 3.55 * np.sin(a))
            if top[y, x] and not well[y, x]: put((xx.astype(int) == x) & (yy.astype(int) == y), R[band][-2])
    if deco >= 3:
        put(top & (rw > 1.0) & (rw <= 1.25), R["gold"][3] if mat != "gold" else R["gold"][5])
    if deco >= 4:
        for (x, y) in ((1, 4), (16, 4), (9, 8), (4, 7), (14, 7)):
            put((xx.astype(int) == x) & (yy.astype(int) == y), R[gem][-2])
        put((xx.astype(int) == 9) & (yy.astype(int) == 8), R[gem][-1])
    # tmavý obrys
    a = out[:, :, 3] > 0
    o = np.zeros_like(a)
    o[1:] |= a[:-1]; o[:-1] |= a[1:]; o[:, 1:] |= a[:, :-1]; o[:, :-1] |= a[:, 1:]
    o &= ~a
    pad = np.zeros((12, 20, 4), np.uint8); pad[1:11, 1:19] = out
    ob = np.zeros((12, 20), bool); ob[1:11, 1:19] = o
    aa = np.zeros((12, 20), bool); aa[1:11, 1:19] = a
    ring = np.zeros_like(aa)
    ring[1:] |= aa[:-1]; ring[:-1] |= aa[1:]; ring[:, 1:] |= aa[:, :-1]; ring[:, :-1] |= aa[:, 1:]
    ring &= ~aa
    pad[ring, :3] = (0x1A, 0x10, 0x1E); pad[ring, 3] = 255
    return pad


def plate_mini(mat):
    """Malý podtácek 7 × 4 pro stůl na mapě."""
    rm = R[mat]
    k = (0x1A, 0x10, 0x1E)
    rows = [".kAAAk.", "kABBBAk", "kCAAACk", ".kkkkk."]
    pal = {"k": k, "A": rm[3], "B": rm[2], "C": rm[1]}
    out = np.zeros((4, 7, 4), np.uint8)
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch != ".": out[y, x, :3] = pal[ch]; out[y, x, 3] = 255
    return out


def mini(a):
    """Jídlo pro stůl na mapě 8 × 8: každý blok 2 × 2 ikony → medián barev bez obrysu, pak nový tmavý obrys."""
    K = np.array([0x1A, 0x10, 0x1E])
    out = np.zeros((6, 6, 4), np.uint8)
    for y in range(6):
        for x in range(6):
            b = a[2 * y:2 * y + 2, 2 * x:2 * x + 2].reshape(-1, 4)
            op = b[b[:, 3] > 0]
            if len(op) < 2: continue
            inner = op[~np.all(op[:, :3] == K, axis=1)]
            src = inner if len(inner) else op
            out[y, x, :3] = np.median(src[:, :3], axis=0).astype(np.uint8); out[y, x, 3] = 255
    pad = np.zeros((8, 8, 4), np.uint8); pad[1:7, 1:7] = out
    aa = np.zeros((8, 8), bool); aa[1:7, 1:7] = out[:, :, 3] > 0
    ring = np.zeros_like(aa); ring[1:] |= aa[:-1]; ring[:-1] |= aa[1:]; ring[:, 1:] |= aa[:, :-1]; ring[:, :-1] |= aa[:, 1:]
    ring &= ~aa
    pad[ring, :3] = K; pad[ring, 3] = 255
    return pad


def plate_preview():
    from PIL import Image
    rows = [[plate_big(m, d) for d in range(5)] for m in PLATE_MATS]
    for i, r in enumerate(rows): sheet(r, f"/tmp/_prow{i}.png", scale=10, bg=(0x3A, 0x26, 0x1E))
    ims = [Image.open(f"/tmp/_prow{i}.png") for i in range(len(rows))]
    out = Image.new("RGBA", (max(i.width for i in ims), sum(i.height for i in ims)), (0x3A, 0x26, 0x1E, 255))
    y = 0
    for im in ims: out.paste(im, (0, y)); y += im.height
    out.save(os.path.join(HERE, "plate_preview.png"))
