"""
Těžba, Kácení a Chytání hmyzu v Hlubině (docs/adr/0149) – objemový pixel art (iconkit), stejný styl jako gather2_art.py.
Rudy, polena a hmyz 12 × 12, žíly na mapu 24 × 20 (Ražba Řádu), stromy na mapu 24 × 32 (Tábor na svahu, Signální útes, Les pod korunou).
Náhled: python tools/skillart/gather3_art.py → tools/skillart/gather3_preview.png
"""
import os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from iconkit import Icon, R, sheet  # noqa: E402
import numpy as np  # noqa: E402
from gather2_art import _boulder, _log, VW, VH, TW, TH  # noqa: E402

# ── rampy ──
R["silent"] = [(0x14, 0x18, 0x26), (0x26, 0x30, 0x44), (0x3E, 0x4C, 0x64), (0x5E, 0x70, 0x88), (0x8A, 0x9C, 0xB0), (0xC4, 0xD0, 0xDC)]
R["lumen"] = [(0x2A, 0x10, 0x4A), (0x4E, 0x22, 0x8A), (0x7A, 0x44, 0xC8), (0xA8, 0x7C, 0xF0), (0xD6, 0xC0, 0xFF), (0xF6, 0xF0, 0xFF)]
R["sap"] = [(0x3A, 0x06, 0x12), (0x7A, 0x0E, 0x1C), (0xB8, 0x22, 0x26), (0xEC, 0x52, 0x34), (0xFF, 0x9C, 0x5E), (0xFF, 0xE0, 0xB0)]
R["deeprock"] = [(0x12, 0x10, 0x18), (0x24, 0x20, 0x2A), (0x3A, 0x34, 0x3E), (0x56, 0x4E, 0x56), (0x7A, 0x70, 0x72)]
R["rootbark"] = [(0x2A, 0x12, 0x14), (0x4E, 0x24, 0x22), (0x7A, 0x3E, 0x32), (0xA6, 0x62, 0x4C), (0xD0, 0x92, 0x72)]
R["palebark"] = [(0x6A, 0x66, 0x6E), (0xA2, 0x9E, 0xA4), (0xCE, 0xCA, 0xCA), (0xEC, 0xEA, 0xE4), (0xFF, 0xFF, 0xFA)]
R["palewood"] = [(0x8C, 0x84, 0x7A), (0xBE, 0xB6, 0xA8), (0xDE, 0xD8, 0xCA), (0xF4, 0xF0, 0xE6), (0xFF, 0xFF, 0xFA)]
R["paleleaf"] = [(0x34, 0x3E, 0x44), (0x58, 0x66, 0x66), (0x86, 0x96, 0x8C), (0xB4, 0xC2, 0xAE), (0xDE, 0xE8, 0xD4)]
R["firbark"] = [(0x22, 0x18, 0x1E), (0x3E, 0x2C, 0x30), (0x60, 0x48, 0x46), (0x86, 0x6C, 0x62), (0xAE, 0x96, 0x84)]
R["firwood"] = [(0x6E, 0x48, 0x30), (0xA2, 0x74, 0x4A), (0xCC, 0xA2, 0x6C), (0xEA, 0xCC, 0x98), (0xFA, 0xEA, 0xC8)]
R["firleaf"] = [(0x0E, 0x1E, 0x26), (0x18, 0x34, 0x38), (0x26, 0x50, 0x4A), (0x3E, 0x72, 0x5E), (0x6C, 0x9E, 0x84), (0xA8, 0xCC, 0xB4)]
R["crownbark"] = [(0x16, 0x12, 0x1A), (0x2C, 0x24, 0x30), (0x48, 0x3E, 0x4A), (0x68, 0x5C, 0x66), (0x8C, 0x80, 0x86)]
R["crownwood"] = [(0x3A, 0x34, 0x5A), (0x62, 0x5E, 0x8E), (0x96, 0x96, 0xC0), (0xC8, 0xCC, 0xEA), (0xF0, 0xF4, 0xFF)]
R["mist"] = [(0x9C, 0xAC, 0xB4), (0xC4, 0xD2, 0xD6), (0xE6, 0xEE, 0xF0)]
R["concrete"] = [(0x28, 0x26, 0x26), (0x46, 0x44, 0x40), (0x68, 0x64, 0x5E), (0x8E, 0x8A, 0x80), (0xB6, 0xB0, 0xA2)]
R["glowbody"] = [(0x14, 0x1C, 0x16), (0x24, 0x34, 0x26), (0x3A, 0x50, 0x38), (0x5A, 0x72, 0x50)]
R["glowtail"] = [(0x4E, 0x8A, 0x2E), (0x8C, 0xD0, 0x4A), (0xC8, 0xFF, 0x8A), (0xF0, 0xFF, 0xD4)]
R["ivory"] = [(0x5A, 0x4E, 0x5C), (0x8E, 0x80, 0x84), (0xBE, 0xB0, 0xA4), (0xE0, 0xD6, 0xC4), (0xF8, 0xF2, 0xE4)]
GLOW_GREEN = (0xD8, 0xFF, 0x9A)
GLOW_VIOLET = (0xC8, 0xAC, 0xFF)


# ═════════ RUDY 12 × 12 ═════════
def silent_ore():
    """Tichá ruda: šedomodrý kus s hladkými, matnými plochami (nezvoní) a tmavými vlnkami, které spolkly ozvěnu."""
    ic = Icon(12, 12)
    ic.part(ic.poly([(1.0, 8.6), (2.6, 3.6), (6.4, 1.4), (10.6, 3.4), (11.0, 8.4), (6.6, 10.8)]), "silent", "dome", ambient=0.22)
    ic.part(ic.poly([(3.2, 4.0), (6.4, 2.2), (9.4, 4.0), (6.0, 6.0)]), "silent", "flat", bias=0.12, spec=False)       # matná horní plocha
    for (x, y) in ((3, 7), (4, 8), (5, 8), (7, 8), (8, 7)): ic.shade_px(x, y, -2)                                    # vlnka (spolknutá ozvěna)
    for (x, y) in ((4, 6), (8, 5)): ic.shade_px(x, y, -1)
    ic.px(5, 3, R["silent"][4])
    return ic.finish()


def lumenite():
    """Lumenit: bledě fialový krystal se svítícím znakem Lumenců uvnitř."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 9.0, 5.0, 2.6), "deeprock", "dome")
    ic.part(ic.poly([(3.0, 9.0), (4.4, 2.0), (6.6, 0.6), (8.4, 2.6), (8.8, 9.2)]), "lumen", "dome", ambient=0.3)
    ic.part(ic.poly([(8.0, 9.4), (9.6, 5.0), (11.0, 6.4), (10.6, 9.6)]), "lumen", "dome", bias=-0.06)
    for (x, y) in ((6, 3), (6, 4), (5, 5), (7, 5), (6, 6)): ic.px(x, y, R["lumen"][5])                              # znak (obrácená koruna)
    ic.px(5, 2, R["lumen"][4]); ic.px(10, 6, R["lumen"][4])
    return ic.finish()


def sap_crystal():
    """Mízový krystal: rudý průsvitný hrot ztuhlé mízy, ve středu teplé jádro, na patě zbytek kořene."""
    ic = Icon(12, 12)
    ic.part(ic.line(1.4, 10.4, 6.0, 9.4, 2.2), "rootbark", "tube", axis=(1.4, 10.4, 6.0, 9.4))
    ic.part(ic.poly([(3.6, 9.6), (5.0, 3.0), (7.0, 0.6), (9.0, 3.4), (9.6, 9.8), (6.6, 10.8)]), "sap", "dome", ambient=0.3)
    for (x, y, k) in ((6, 5, 5), (6, 6, 4), (7, 6, 4), (6, 7, 4), (5, 6, 3)): ic.px(x, y, R["sap"][k])            # tepající jádro
    ic.px(6, 2, R["sap"][4])
    return ic.finish()


# ═════════ POLENA 12 × 12 ═════════
def log_palebirch():
    """Poleno bledé břízy: bílá kůra s tmavými čárkami, čelo skoro bez letokruhů."""
    return _log("palebark", "palewood", R["palewood"][1],
                [(3, 8, R["palebark"][0]), (5, 6, R["palebark"][0]), (4, 7, R["palebark"][1]), (6, 5, R["palebark"][1])])


def log_fogfir():
    """Poleno mlžné jedle: tmavá šupinatá kůra, kapka mlhy v suku a pryskyřice na čele."""
    return _log("firbark", "firwood", R["firwood"][0],
                [(4, 7, R["mist"][2]), (4, 8, R["mist"][1]), (9, 2, (0xF0, 0xC0, 0x50)), (2, 9, R["firbark"][3])])


def log_crown():
    """Větev koruny: lehká fialově šedá větev, řez se třpytí jako hvězdný prach."""
    ic = Icon(12, 12)
    ic.part(ic.line(1.8, 9.6, 8.4, 3.6, 3.4), "crownbark", "tube", axis=(1.8, 9.6, 8.4, 3.6))
    ic.part(ic.line(4.6, 7.2, 3.4, 3.2, 1.2), "crownbark", "tube", axis=(4.6, 7.2, 3.4, 3.2))                      # suchá větvička
    ic.part(ic.ellipse(8.8, 3.2, 2.5, 2.5), "crownwood", "flat", bias=0.05)
    for (x, y) in ((9, 3), (8, 2), (10, 4)): ic.px(x, y, R["crownwood"][4])                                          # hvězdný prach
    ic.px(8, 4, R["crownwood"][1])
    return ic.finish()


# ═════════ HMYZ 12 × 12 ═════════
def bug_cricket():
    """Betonový cvrček: šedé tělo barvy betonu, dlouhá tykadla a silné skákavé nohy."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.2, 7.0, 3.6, 2.0), "concrete", "dome")
    ic.part(ic.ellipse(3.0, 6.0, 1.7, 1.6), "concrete", "dome", bias=0.05)
    ic.part(ic.poly([(5.0, 5.4), (9.4, 5.2), (10.4, 7.0), (6.0, 6.6)]), "concrete", "flat", bias=0.1)               # křídla na hřbetě
    for (x, y) in ((8, 9), (9, 10), (10, 10)): ic.px(x, y, R["concrete"][1])                                          # zadní noha
    for (x, y) in ((7, 8), (8, 8)): ic.px(x, y, R["concrete"][2])
    for (x, y) in ((4, 9), (3, 10)): ic.px(x, y, R["concrete"][1])
    for (x, y) in ((2, 4), (1, 3), (1, 2), (0, 1)): ic.px(x, y, R["concrete"][3])                                   # tykadla
    ic.px(2, 6, (0x1A, 0x16, 0x14))
    return ic.finish()


def bug_glowfly():
    """Mlžná světluška: tmavé tělíčko, průsvitná křídla a velký bledě zelený svítící zadeček s mlžnou stopou."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(7.4, 7.6, 2.6, 2.4), "glowtail", "dome", ambient=0.5)
    ic.part(ic.ellipse(4.6, 5.2, 2.2, 1.8), "glowbody", "dome")
    ic.part(ic.ellipse(5.4, 3.0, 2.2, 1.4), "mist", "flat", bias=0.2, spec=False)                                    # křídla
    ic.part(ic.ellipse(7.6, 3.6, 1.8, 1.2), "mist", "flat", bias=0.1, spec=False)
    ic.px(3, 5, (0x10, 0x14, 0x10))
    ic.px(7, 7, GLOW_GREEN); ic.px(8, 8, R["glowtail"][3])
    for (x, y) in ((10, 10), (11, 11)): ic.px(x, y, R["glowtail"][1])                                                 # světelná stopa
    return ic.finish()


def bug_blindbeetle():
    """Slepý brouk: bledý slonovinový krunýř bez očí, na krovkách se slabě fialově rýsují znaky Lumenců."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 6.8, 4.0, 4.2), "ivory", "dome")
    ic.part(ic.ellipse(6.0, 2.4, 2.0, 1.3), "ivory", "dome", bias=-0.08)                                               # hlava bez očí
    for y in range(4, 11): ic.shade_px(6, y, -2)                                                                       # šev krovek
    for (x, y) in ((4, 6), (4, 7), (8, 6), (8, 7), (3, 8), (9, 8)): ic.px(x, y, GLOW_VIOLET)                          # znaky
    for (x, y) in ((1, 5), (11, 5), (1, 9), (11, 9), (2, 11), (10, 11)): ic.px(x, y, R["ivory"][1])                  # nohy
    for (x, y) in ((4, 0), (8, 0)): ic.px(x, y, R["ivory"][2])                                                         # tykadla
    return ic.finish()


# ═════════ RYBY 12 × 12 (Rybaření v Hlubině, docs/adr/0151) – tvar jako ryby regionu 2 ═════════
R["ink"] = [(0x08, 0x0A, 0x12), (0x14, 0x18, 0x26), (0x24, 0x2A, 0x3E), (0x3A, 0x44, 0x5E), (0x62, 0x6E, 0x8C)]
R["inkfin"] = [(0x0C, 0x0C, 0x16), (0x20, 0x1E, 0x32), (0x36, 0x34, 0x4E), (0x56, 0x54, 0x72)]
R["lumenbody"] = [(0x5A, 0x4E, 0x6A), (0x8C, 0x80, 0x9C), (0xBC, 0xB2, 0xC8), (0xDC, 0xD4, 0xE8), (0xF6, 0xF2, 0xFF)]
R["eel"] = [(0x22, 0x26, 0x34), (0x48, 0x50, 0x64), (0x7A, 0x84, 0x9A), (0xB2, 0xBC, 0xCE), (0xE6, 0xEC, 0xF6)]


def fish_ink():
    """Inkoustovka: černomodrá rybka s tmavými ploutvemi, po břiše bledá čára – odraz, který se opozdil."""
    from region2_gear import _hand_fish
    def marks(x, y):
        if y == 8 and 3 <= x <= 7: return R["mist"][0] if x % 2 else R["mist"][1]
        return None
    return _hand_fish("ink", "inkfin", marks=marks).finish(seams=False)


def fish_lumen():
    """Lumenka: bledá perleťová ryba, fialové ploutve a na boku svítící znak Lumenců."""
    from region2_gear import _hand_fish
    glyph = {(5, 4): R["lumen"][5], (5, 6): R["lumen"][5], (6, 5): R["lumen"][4], (4, 5): R["lumen"][4]}
    return _hand_fish("lumenbody", "lumen", marks=lambda x, y: glyph.get((x, y))).finish(seams=False)


def fish_crowneel():
    """Úhoř koruny: dlouhé stříbrné tělo stočené do S a zužující se k ocasu, fialový hřbetní lem, světelná tečka na ocase."""
    ic = Icon(12, 12)
    pts = [(1.6, 3.0), (4.2, 3.0), (6.6, 4.0), (7.8, 6.0), (6.8, 7.8), (4.8, 8.8), (5.0, 10.2), (7.4, 10.6), (10.6, 9.6)]
    body = None
    for k in range(len(pts) - 1):
        w = 2.8 - 1.8 * k / (len(pts) - 2)
        seg = ic.line(*pts[k], *pts[k + 1], w)
        body = seg if body is None else body | seg
    ic.part(body, "eel", "dome", ambient=0.25)
    for x in range(12):                                                                                               # fialový hřbetní lem
        ys = [y for y in range(12) if ic.a[y, x]]
        if ys and 2 <= x <= 9: ic.px(x, ys[0], R["lumen"][3] if x % 2 else R["lumen"][2])
    ic.px(2, 3, (0xFF, 0xFF, 0xFF)); ic.px(1, 4, R["eel"][0])                                                         # oko, tlama
    ic.px(10, 9, R["lumen"][5])                                                                                       # světlo na ocase
    return ic.finish(seams=False)


# ═════════ SADAŘSTVÍ V HLUBINĚ (docs/adr/0152): ovoce 12 × 12, ovoce na stromě 6 × 7 ve 4 stadiích, stromy 32 × 40 ═════════
R["plum"] = [(0x1E, 0x14, 0x3A), (0x3A, 0x2A, 0x66), (0x5A, 0x48, 0x94), (0x84, 0x74, 0xBC), (0xB4, 0xAC, 0xDC)]
R["rootpear"] = [(0x3A, 0x10, 0x10), (0x72, 0x26, 0x1C), (0xA8, 0x46, 0x26), (0xD8, 0x7A, 0x3A), (0xF6, 0xB4, 0x6A)]
R["lantern"] = [(0x5A, 0x1E, 0x06), (0xA8, 0x46, 0x0A), (0xE8, 0x86, 0x1A), (0xFF, 0xC4, 0x4A), (0xFF, 0xF0, 0xB0)]
R["husk"] = [(0x3A, 0x22, 0x12), (0x6E, 0x44, 0x22), (0xA6, 0x70, 0x3A), (0xD4, 0xA4, 0x62)]
R["stem"] = [(0x2A, 0x1C, 0x14), (0x5A, 0x3E, 0x26), (0x86, 0x62, 0x3C)]
R["mistleaf"] = [(0x14, 0x1E, 0x26), (0x26, 0x38, 0x40), (0x3E, 0x56, 0x5A), (0x5E, 0x7A, 0x78), (0x8C, 0xA6, 0x9E), (0xBC, 0xCE, 0xC4)]
R["plumbark"] = [(0x16, 0x14, 0x1C), (0x2C, 0x28, 0x34), (0x46, 0x40, 0x4E), (0x66, 0x5E, 0x6C), (0x8C, 0x84, 0x90)]
R["amberleaf"] = [(0x2A, 0x18, 0x10), (0x4E, 0x30, 0x18), (0x7A, 0x52, 0x26), (0xA6, 0x7A, 0x3A), (0xCC, 0xA4, 0x5A), (0xEA, 0xCC, 0x88)]
R["darkleaf"] = [(0x08, 0x14, 0x16), (0x12, 0x26, 0x28), (0x1E, 0x3A, 0x3A), (0x30, 0x54, 0x50), (0x4E, 0x76, 0x6C)]
UNRIPE3 = [(0x1E, 0x3A, 0x1A), (0x36, 0x5E, 0x26), (0x56, 0x86, 0x36), (0x84, 0xB0, 0x52)]


def fruit_mistplum():
    """Mlžná švestka: oválná modrofialová švestka s bělavým ojíněním (mlha), stopka a lístek."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 7.0, 4.0, 4.4), "plum", "dome", ambient=0.22)
    for y in range(4, 11): ic.shade_px(6, y, -1)                                                                     # rýha
    for (x, y) in ((3, 5), (4, 4), (4, 6), (8, 9)): ic.px(x, y, R["plum"][4])                                       # ojínění
    ic.part(ic.line(6.0, 3.2, 7.0, 0.8, 1.0), "stem", "flat")
    ic.part(ic.ellipse(8.8, 1.8, 1.8, 1.0), "mistleaf", "dome", bias=0.1)
    return ic.finish()


def fruit_rootpear():
    """Kořenová hruška: rudohnědá hruška z kořene Spící, na boku teplý světlý flek (tep), stopka z kořínku."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 8.0, 4.2, 3.6) | ic.ellipse(6.0, 4.6, 2.4, 2.6), "rootpear", "dome", ambient=0.25)
    ic.px(4, 7, R["rootpear"][4]); ic.px(5, 7, R["rootpear"][4]); ic.px(4, 8, R["rootpear"][3])                     # teplý flek
    ic.part(ic.line(6.0, 2.2, 5.0, 0.4, 1.0), "rootbark", "flat")
    for (x, y) in ((7, 1), (8, 1)): ic.px(x, y, R["rootbark"][2])                                                   # kořínek
    return ic.finish()


def fruit_lantern():
    """Lucernka: svítící oranžové jádro v papírovém, napůl otevřeném lusku (jako mochyně), nahoře stopka."""
    ic = Icon(12, 12)
    ic.part(ic.poly([(6.0, 1.4), (10.4, 6.0), (9.4, 10.4), (6.0, 11.0), (2.6, 10.4), (1.6, 6.0)]), "husk", "dome", bias=-0.05)
    ic.part(ic.ellipse(6.0, 7.4, 2.6, 2.6), "lantern", "dome", ambient=0.6)
    for (x, y) in ((5, 6), (6, 6), (5, 7)): ic.px(x, y, R["lantern"][4])
    for x in (3, 9): ic.shade_px(x, 7, -1)                                                                          # žilky lusku
    ic.part(ic.line(6.0, 1.6, 6.6, 0.2, 1.0), "stem", "flat")
    return ic.finish()


TINY_KIND = {"mistplum": ("plum", (0xE8, 0xE4, 0xF4)), "rootpear": ("rootpear", (0xF4, 0xD8, 0xC0)), "lantern": ("lantern", (0xFF, 0xF0, 0xC8))}


def tiny(kind, stage):
    """Ovoce na stromě 6 × 7 (jako FruitArt.tiny): 0 květ, 1 malé zelené, 2 nalévá se, 3 zralé."""
    rmp, petal = TINY_KIND[kind]
    ic = Icon(6, 7)
    if stage == 0:
        for (x, y) in ((2, 1), (1, 2), (3, 2), (2, 3)): ic.px(x, y, petal)
        ic.px(2, 2, R[rmp][3])
        out = np.zeros((7, 6, 4), np.uint8); out[ic.a, :3] = ic.rgb[ic.a]; out[ic.a, 3] = 255
        return out
    ramp = UNRIPE3 if stage == 1 else ([UNRIPE3[1], UNRIPE3[2], R[rmp][2], R[rmp][3]] if stage == 2 else R[rmp][1:])
    grid = {1: [".s", "32", "21"], 2: [".s.", "332", "321", ".1."],
            3: (["..s..", ".333.", "33321", "32211", ".211."] if kind != "rootpear" else ["..s..", "..3..", ".332.", ".321.", "33321", "32211", ".211."])}[stage]
    if kind == "lantern" and stage == 3: grid = ["..s..", ".h3h.", "h332h", "h321h", ".hhh."]
    ox = (6 - len(grid[0])) // 2
    for y, row in enumerate(grid):
        for x, ch in enumerate(row):
            if ch == "s": ic.px(ox + x, y, R["stem"][1])
            elif ch == "h": ic.px(ox + x, y, R["husk"][2])
            elif ch.isdigit(): ic.px(ox + x, y, ramp[min(int(ch), len(ramp) - 1)])
    return ic.finish(seams=False)


def _crown(ic, ramp, blobs, seed=3):
    """Koruna z chomáčů listí + textura listů (náhodné o stupeň světlejší/tmavší pixely, deterministicky)."""
    mask = None
    for (cx, cy, rx, ry, b) in blobs:
        m = ic.ellipse(cx, cy, rx, ry)
        ic.part(m, ramp, "dome", bias=b)
        mask = m if mask is None else mask | m
    rng = np.random.default_rng(seed)
    for y in range(ic.h):
        for x in range(ic.w):
            if mask[y, x] and rng.random() < 0.16: ic.shade_px(x, y, 1 if rng.random() < 0.45 else -1)


def otree_mistplum():
    """Mlžný švestkovník: nízký pokroucený kmen, kulatá šedozelená koruna, po okraji chomáče mlhy."""
    ic = Icon(32, 40)
    ic.part(ic.poly([(14.0, 39.5), (18.4, 39.5), (17.6, 30.0), (19.4, 25.0), (16.6, 24.0), (15.0, 29.0), (12.6, 25.0), (11.0, 26.0)]), "plumbark", "vtube")
    ic.part(ic.ellipse(16.0, 39.4, 6.0, 1.2), "deeprock", "flat", bias=-0.1)
    _crown(ic, "mistleaf", ((16, 16, 13.0, 10.0, 0.0), (8, 20, 6.6, 5.4, -0.05), (24, 19, 6.8, 5.6, -0.07), (13, 8, 7.0, 5.4, 0.08), (21, 9, 6.0, 4.8, 0.05)))
    for (x, y) in ((3, 24), (4, 25), (28, 23), (29, 24), (6, 12), (26, 12), (2, 19)): ic.px(x, y, R["mist"][1])   # mlha
    for (x, y) in ((1, 20), (30, 20), (5, 26)): ic.px(x, y, R["mist"][0])
    return ic.finish()


def otree_rootpear():
    """Výhon Spící: strom, který roste přímo z kořene – kmen je kořen (rudohnědý, s žilkami), koruna jantarová jako v podzim."""
    ic = Icon(32, 40)
    ic.part(ic.line(4.0, 39.0, 15.0, 33.0, 4.0) | ic.line(28.0, 39.5, 18.0, 33.0, 3.2), "rootbark", "tube", axis=(4, 39, 28, 39))
    ic.part(ic.poly([(13.6, 36.0), (18.6, 36.0), (17.8, 24.0), (14.4, 24.0)]), "rootbark", "vtube")
    ic.part(ic.line(16.0, 27.0, 10.0, 21.0, 1.6) | ic.line(16.6, 26.0, 22.0, 20.0, 1.6), "rootbark", "tube", axis=(10, 21, 22, 20))
    _crown(ic, "amberleaf", ((16, 15, 12.6, 9.6, 0.0), (8, 18, 6.4, 5.2, -0.06), (24, 17, 6.6, 5.4, -0.08), (14, 7, 7.0, 5.2, 0.08), (21, 8, 5.6, 4.4, 0.05)))
    for (x, y) in ((15, 30), (16, 33), (8, 37), (23, 37)): ic.px(x, y, (0xE8, 0x5A, 0x3A))                          # rudé žilky
    return ic.finish()


def otree_lantern():
    """Lucernovník: štíhlý tmavý kmen, řídká tmavě tyrkysová koruna s převislými větvičkami – lucerny na ní dozrávají."""
    ic = Icon(32, 40)
    ic.part(ic.poly([(14.4, 39.5), (17.6, 39.5), (17.0, 22.0), (15.0, 22.0)]), "firbark", "vtube")
    ic.part(ic.line(16.0, 26.0, 7.0, 19.0, 1.4) | ic.line(16.0, 24.0, 25.0, 17.0, 1.4), "firbark", "tube", axis=(7, 19, 25, 17))
    ic.part(ic.ellipse(16.0, 39.4, 5.0, 1.0), "firleaf", "flat", bias=-0.1)
    _crown(ic, "darkleaf", ((16, 13, 12.0, 8.6, 0.02), (7, 17, 6.0, 4.6, -0.04), (25, 16, 6.0, 4.6, -0.06), (16, 6, 7.0, 4.4, 0.08)))
    for (x, y, n) in ((4, 20, 6), (9, 21, 5), (22, 20, 6), (27, 19, 5), (13, 21, 4), (19, 21, 4)):                    # převislé větvičky
        for k in range(n): ic.px(x, y + k, R["darkleaf"][2 if k < n - 1 else 3])
    return ic.finish()


# ═════════ ŽÍLY NA MAPU 24 × 20 ═════════
def vein_silent():
    ic = Icon(VW, VH)
    _boulder(ic, "deeprock")
    for pts in (((4, 13), (7, 7), (11, 6), (12, 12)), ((12, 12), (14, 5), (19, 7), (20, 13)), ((8, 15), (10, 11), (15, 12), (15, 16))):
        ic.part(ic.poly(pts), "silent", "dome", ambient=0.24)
    for (x, y) in ((7, 10), (8, 11), (15, 9), (16, 10), (11, 14)): ic.shade_px(x, y, -2)                               # tiché vlnky
    for (x, y) in ((9, 7), (15, 6)): ic.px(x, y, R["silent"][4])
    return ic.finish()


def vein_lumenite():
    ic = Icon(VW, VH)
    _boulder(ic, "deeprock")
    for (pts, b) in ((((5, 14), (7, 6), (9, 3), (11, 7), (11, 14)), 0.04), (((11, 14), (13, 5), (15, 2), (17, 6), (17, 14)), 0.08),
                     (((16, 15), (18, 9), (20, 11), (20, 15)), -0.04)):
        ic.part(ic.poly(pts), "lumen", "dome", ambient=0.3, bias=b)
    for (x, y) in ((8, 7), (8, 8), (7, 9), (9, 9), (14, 6), (14, 7), (13, 8), (15, 8)): ic.px(x, y, R["lumen"][5])  # svítící znaky
    return ic.finish()


def vein_sap():
    """Mízová žíla: kořen prorostlý skálou, z rány v něm vyrůstají tmavě rudé hroty ztuhlé mízy s tepajícím jádrem."""
    ic = Icon(VW, VH)
    _boulder(ic, "deeprock", rx=10.2)
    ic.part(ic.line(0.6, 4.0, 9.0, 12.4, 4.0), "rootbark", "tube", axis=(0.6, 4.0, 9.0, 12.4))                       # kořen ze skály
    ic.part(ic.line(9.0, 12.4, 20.0, 15.6, 3.0), "rootbark", "tube", axis=(9.0, 12.4, 20.0, 15.6))
    for (pts, b) in ((((9.0, 13.0), (10.4, 5.0), (12.2, 0.8), (13.8, 5.4), (14.6, 13.6)), -0.08),
                     (((13.6, 14.0), (16.0, 6.4), (17.4, 8.0), (17.6, 14.6)), -0.14),
                     (((6.6, 12.0), (6.8, 7.4), (9.4, 11.0)), -0.12)):
        ic.part(ic.poly(pts), "sap", "dome", ambient=0.22, bias=b)
    for (x, y) in ((11, 4), (16, 8)): ic.shade_px(x, y, 1)
    for (x, y, k) in ((12, 7, 5), (12, 8, 4), (11, 8, 3), (12, 9, 3)): ic.px(x, y, R["sap"][k])                     # jádro
    for (x, y) in ((4, 6), (6, 9), (15, 15)): ic.shade_px(x, y, -1)
    return ic.finish()


# ═════════ STROMY NA MAPU 24 × 32 ═════════
def tree_palebirch():
    """Bledá bříza: štíhlý bílý kmen s tmavými čárkami, řídká bledá koruna bez barvy – roste bez slunce."""
    ic = Icon(TW, TH)
    ic.part(ic.poly([(10.6, 31.0), (13.6, 31.0), (13.0, 10.0), (11.2, 10.0)]), "palebark", "vtube")
    ic.part(ic.line(12.0, 18.0, 6.0, 11.0, 1.1) | ic.line(12.4, 15.0, 18.6, 9.0, 1.1), "palebark", "tube", axis=(6, 11, 18, 9))
    ic.part(ic.ellipse(12.0, 31.0, 3.6, 1.0), "deeprock", "flat", bias=-0.1)
    for (cx, cy, rx, ry, b) in ((12, 8, 7.4, 5.6, 0.0), (6, 11, 4.4, 3.6, -0.04), (18, 10, 4.6, 3.8, -0.06), (11, 3.6, 4.4, 3.2, 0.08)):
        ic.part(ic.ellipse(cx, cy, rx, ry), "paleleaf", "dome", bias=b)
    for (x, y) in ((11, 21), (12, 21), (12, 25), (13, 25), (11, 28), (12, 17), (13, 13)): ic.px(x, y, R["palebark"][0])  # čárky
    for (x, y, n) in ((5, 14, 4), (9, 13, 3), (16, 13, 5), (19, 12, 3)):                                              # převislé větvičky
        for k in range(n): ic.px(x, y + k, R["paleleaf"][1 if k < n - 1 else 2])
    return ic.finish()


def tree_fogfir():
    """Mlžná jedle: úzký tmavý kužel nad propastí, větve v patrech, na špičkách visí chomáče mlhy."""
    ic = Icon(TW, TH)
    ic.part(ic.poly([(10.8, 31.0), (13.2, 31.0), (12.8, 6.0), (11.2, 6.0)]), "firbark", "vtube")
    for (y0, half, b) in ((26.0, 9.6, -0.06), (20.4, 8.0, -0.02), (15.0, 6.4, 0.02), (10.0, 4.8, 0.06), (5.4, 3.0, 0.1)):
        ic.part(ic.poly([(12.0 - half, y0), (12.0, y0 - 7.6), (12.0 + half, y0), (12.0, y0 - 1.2)]), "firleaf", "dome", bias=b)
    ic.part(ic.poly([(10.0, 1.6), (12.0, -0.6), (14.0, 1.6), (12.0, 3.0)]), "firleaf", "dome", bias=0.12)
    for (x, y) in ((3, 26), (4, 27), (20, 25), (21, 26), (5, 20), (18, 20), (7, 15), (17, 15)):                       # mlha na špičkách
        ic.px(x, y, R["mist"][1])
    for (x, y) in ((2, 27), (22, 26), (19, 21)): ic.px(x, y, R["mist"][0])
    return ic.finish()


def tree_crownbranch():
    """Větev koruny: obrovská spadlá větev zapíchnutá šikmo do mechu, suché výhonky nahoře, na řezu hvězdný prach."""
    ic = Icon(TW, TH)
    ic.part(ic.ellipse(11.0, 30.6, 8.0, 1.6), "firleaf", "flat", bias=-0.1)                                           # mech u paty
    ic.part(ic.line(8.0, 30.0, 15.0, 7.0, 5.2), "crownbark", "tube", axis=(8.0, 30.0, 15.0, 7.0))
    ic.part(ic.line(12.0, 18.0, 4.0, 9.0, 2.0), "crownbark", "tube", axis=(12.0, 18.0, 4.0, 9.0))
    ic.part(ic.line(14.0, 12.0, 21.0, 5.0, 1.6), "crownbark", "tube", axis=(14.0, 12.0, 21.0, 5.0))
    ic.part(ic.line(4.6, 10.0, 2.0, 4.0, 1.0) | ic.line(20.0, 6.0, 22.0, 1.0, 1.0), "crownbark", "tube", axis=(2, 4, 22, 1))
    ic.part(ic.ellipse(15.2, 6.4, 2.8, 2.0), "crownwood", "flat", bias=0.05)                                         # řez nahoře
    for (x, y) in ((15, 6), (14, 5), (16, 7), (3, 4), (22, 1)): ic.px(x, y, R["crownwood"][4])                        # hvězdný prach
    for (x, y) in ((11, 22), (12, 21), (10, 25)): ic.shade_px(x, y, -1)                                               # praskliny kůry
    return ic.finish()


RESOURCES = {"SILENT": silent_ore, "LUMENITE": lumenite, "SAPCRYSTAL": sap_crystal, "LOG_PALEBIRCH": log_palebirch,
             "LOG_FOGFIR": log_fogfir, "LOG_CROWN": log_crown, "BUG_CRICKET": bug_cricket, "BUG_GLOWFLY": bug_glowfly,
             "BUG_BLINDBEETLE": bug_blindbeetle, "FISH_INKFISH": fish_ink, "FISH_LUMENFIN": fish_lumen, "FISH_CROWNEEL": fish_crowneel,
             "FRUIT_MISTPLUM": fruit_mistplum, "FRUIT_ROOTPEAR": fruit_rootpear, "FRUIT_LANTERN": fruit_lantern}
VEINS = {"VEIN_SILENT": vein_silent, "VEIN_LUMENITE": vein_lumenite, "VEIN_SAP": vein_sap}
ORCHARD_TREES = {"OTREE_MISTPLUM": otree_mistplum, "OTREE_ROOTPEAR": otree_rootpear, "OTREE_LANTERN": otree_lantern}
TINY = {f"TINY_{k.upper()}_{st}": (lambda k=k, st=st: tiny(k, st)) for k in TINY_KIND for st in range(4)}
TREES = {"TREE_PALEBIRCH": tree_palebirch, "TREE_FOGFIR": tree_fogfir, "TREE_CROWNBRANCH": tree_crownbranch}

if __name__ == "__main__":
    ims = [f() for f in RESOURCES.values()] + [f() for f in VEINS.values()] + [f() for f in TREES.values()] + \
        [f() for f in ORCHARD_TREES.values()] + [f() for f in TINY.values()]
    sheet(ims, os.path.join(HERE, "gather3_preview.png"))
