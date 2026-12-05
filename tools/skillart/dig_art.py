"""
Archeologie (region 2, docs/adr/0123) – kresba v objemovém stylu (iconkit): suroviny z hrobky 12 × 12,
lopatky, štětce a Archeologův set 16 × 16, nálezy 24 × 24 (dig_finds.py).
Náhled: python tools/skillart/dig_art.py → tools/skillart/dig_preview.png
"""
import os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from iconkit import Icon, R, sheet  # noqa: E402

# ── rampy hrobky ──
R["terracotta"] = [(0x3E, 0x16, 0x1C), (0x7A, 0x2E, 0x22), (0xB0, 0x52, 0x2E), (0xD8, 0x80, 0x48), (0xF4, 0xB4, 0x7A), (0xFF, 0xE0, 0xB8)]
R["bone"] = [(0x4A, 0x36, 0x34), (0x86, 0x6E, 0x5A), (0xBE, 0xA8, 0x86), (0xE2, 0xD4, 0xAE), (0xF8, 0xF0, 0xD6), (0xFF, 0xFF, 0xF4)]
R["fossil"] = [(0x34, 0x2A, 0x2A), (0x5E, 0x52, 0x4A), (0x8C, 0x80, 0x6C), (0xB4, 0xA8, 0x8C), (0xD6, 0xCC, 0xAE), (0xF0, 0xEA, 0xD2)]
R["slate"] = [(0x1C, 0x20, 0x24), (0x34, 0x3C, 0x3C), (0x52, 0x5E, 0x58), (0x74, 0x82, 0x74), (0x9C, 0xAA, 0x94)]
R["amber"] = [(0x5A, 0x1C, 0x10), (0xA0, 0x40, 0x10), (0xE0, 0x7A, 0x16), (0xFF, 0xB0, 0x30), (0xFF, 0xDC, 0x78), (0xFF, 0xF6, 0xD0)]
R["bronze"] = [(0x34, 0x1C, 0x16), (0x66, 0x3A, 0x1E), (0x9A, 0x62, 0x2C), (0xC8, 0x92, 0x44), (0xEC, 0xC4, 0x74), (0xFF, 0xEC, 0xB4)]
R["verdigris"] = [(0x16, 0x34, 0x34), (0x26, 0x5E, 0x52), (0x40, 0x8E, 0x74), (0x6E, 0xBC, 0x9A), (0xB0, 0xE4, 0xC6)]
R["sand"] = [(0x4A, 0x32, 0x26), (0x86, 0x62, 0x40), (0xBA, 0x92, 0x5E), (0xDC, 0xBC, 0x84), (0xF2, 0xDE, 0xAE), (0xFF, 0xF6, 0xDC)]
R["lapis"] = [(0x0E, 0x14, 0x40), (0x1A, 0x2C, 0x80), (0x2A, 0x50, 0xC0), (0x4E, 0x86, 0xEC), (0x9C, 0xC6, 0xFF), (0xE0, 0xF0, 0xFF)]
R["obsidian"] = [(0x0C, 0x08, 0x14), (0x1E, 0x16, 0x2C), (0x36, 0x2C, 0x4E), (0x5C, 0x52, 0x7E), (0xA0, 0x98, 0xC8), (0xF0, 0xEC, 0xFF)]
R["ruby"] = [(0x3A, 0x06, 0x16), (0x7E, 0x0E, 0x24), (0xC2, 0x1E, 0x30), (0xF2, 0x4C, 0x48), (0xFF, 0x98, 0x88), (0xFF, 0xE4, 0xDC)]
R["clay"] = [(0x3A, 0x26, 0x22), (0x6A, 0x4A, 0x38), (0x9C, 0x76, 0x52), (0xC8, 0xA4, 0x76), (0xE8, 0xD0, 0xA4), (0xFA, 0xF0, 0xD8)]
R["string"] = [(0x5A, 0x3E, 0x2E), (0x9E, 0x7E, 0x58), (0xD6, 0xBC, 0x8A), (0xF4, 0xE4, 0xBC)]
R["bristle"] = [(0x3E, 0x26, 0x1C), (0x7C, 0x52, 0x30), (0xB8, 0x86, 0x4C), (0xE2, 0xBC, 0x7C), (0xFA, 0xE6, 0xB8)]
R["red_cloth"] = [(0x42, 0x0E, 0x22), (0x88, 0x18, 0x2A), (0xC8, 0x30, 0x34), (0xF0, 0x64, 0x4C), (0xFF, 0xAA, 0x8A)]
R["starglass"] = [(0x0E, 0x2E, 0x34), (0x1A, 0x5E, 0x5A), (0x2E, 0x96, 0x7E), (0x62, 0xCC, 0xA4), (0xB2, 0xF0, 0xD0), (0xF0, 0xFF, 0xF4)]   # Prales (ADR 0153)
R["palm"] = [(0x14, 0x2A, 0x1E), (0x26, 0x4E, 0x2A), (0x3E, 0x7A, 0x34), (0x6E, 0xA6, 0x44), (0xAE, 0xD2, 0x6A)]

METAL = {"old": "iron", "copper": "copper", "silver": "silver", "gold": "gold"}
HANDLE = {"old": "wood", "copper": "wood", "silver": "linen", "gold": "leather"}


# ── suroviny 12 × 12 ──
def shard():
    """Střep: zakřivený úlomek misky z pálené hlíny, nahoře modrý malovaný pruh, lom vlevo dole."""
    ic = Icon(12, 12)
    ic.part(ic.poly([(1.0, 4.0), (6.0, 1.2), (11.2, 2.6), (10.6, 8.0), (6.4, 11.2), (3.6, 9.0), (2.2, 10.4)]), "terracotta", "dome")
    for (x, y) in ((3, 4), (4, 4), (5, 3), (6, 3), (7, 3), (8, 3), (9, 4)): ic.px(x, y, R["lapis"][2])
    for (x, y) in ((4, 5), (6, 4), (8, 4)): ic.px(x, y, R["lapis"][3])
    ic.shade_px(3, 9, -2); ic.shade_px(4, 8, -1); ic.shade_px(6, 10, -1)            # lom
    return ic.finish()


def small_bone():
    """Drobná kost: dlouhá kost s kloubními hlavicemi šikmo přes ikonu."""
    ic = Icon(12, 12)
    ic.part(ic.line(3.0, 9.0, 9.0, 3.0, 2.0), "bone", "tube", axis=(3.0, 9.0, 9.0, 3.0))
    for (cx, cy) in ((2.0, 8.4), (3.6, 10.0), (8.4, 2.0), (10.0, 3.6)):
        ic.part(ic.ellipse(cx, cy, 1.6, 1.6), "bone", "dome")
    return ic.finish()


def vertebra():
    """Prastarý obratel: kulaté tělo, oblouk s otvorem a tři výběžky."""
    ic = Icon(12, 12)
    ic.part(ic.poly([(5.4, 0.8), (6.6, 0.8), (6.8, 4.6), (5.2, 4.6)]), "fossil", "vtube")          # trnový výběžek
    ic.part(ic.line(1.0, 4.6, 4.6, 6.0, 1.6) | ic.line(11.0, 4.6, 7.4, 6.0, 1.6), "fossil", "dome")  # příčné výběžky
    ic.part(ic.ellipse(6.0, 5.4, 3.2, 2.2), "fossil", "dome")                                         # oblouk
    ic.part(ic.ellipse(6.0, 8.6, 3.4, 2.8), "bone", "dome")                                           # tělo
    for (x, y) in ((5, 5), (6, 5)): ic.px(x, y, R["fossil"][0])                                       # otvor míchy
    ic.px(6, 6, R["fossil"][1])
    return ic.finish()


def amber():
    """Jantar: průsvitná kapka, uvnitř tmavší jádro a světlá odlesková čárka."""
    ic = Icon(12, 12)
    ic.part(ic.poly([(6.0, 0.6), (8.6, 3.4)]) | ic.ellipse(6.0, 7.4, 4.2, 3.8) | ic.poly([(6.0, 0.6), (9.4, 5.0), (2.6, 5.0)]), "amber", "dome")
    ic.shade_px(6, 7, -1); ic.shade_px(7, 8, -1); ic.shade_px(6, 8, -2)                          # bublinka/hloubka
    ic.px(4, 4, R["amber"][5]); ic.px(4, 5, R["amber"][4]); ic.px(3, 6, R["amber"][4])
    return ic.finish()


def old_coin():
    """Stará mince: ohlazený bronz, okraj, nečitelný reliéf a zelená měděnka."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 6.0, 5.0, 5.0), "bronze", "dome")
    ic.part(ic.ellipse(6.0, 6.0, 3.4, 3.4), "bronze", "flat", bias=-0.08)
    for (x, y) in ((5, 4), (6, 4), (7, 5), (6, 6), (5, 7), (6, 7), (7, 7)): ic.shade_px(x, y, 1)   # reliéf
    for (x, y) in ((8, 9), (9, 8), (2, 6)): ic.px(x, y, R["verdigris"][3])
    return ic.finish()


# ── nástroje 16 × 16 ──
def trowel(tier):
    """Lopatka: listový kovový list šikmo nahoru vpravo, krček, objímka a rukojeť dole vlevo."""
    ic = Icon()
    met = "rust" if tier == "old" else METAL[tier]
    ic.part(ic.line(1.4, 14.6, 6.0, 10.0, 2.6), HANDLE[tier], "tube", axis=(1.4, 14.6, 6.0, 10.0))          # rukojeť
    if tier == "old":
        for k in (2, 4): ic.part(ic.line(k + 0.2, 14.0 - k, k + 1.4, 15.2 - k, 1.0), "string", "flat")       # provázek
    ic.part(ic.line(5.6, 10.4, 7.2, 8.8, 2.2), "iron" if tier == "old" else METAL[tier], "tube", axis=(5.6, 10.4, 7.2, 8.8))  # objímka
    blade = ic.poly([(6.8, 9.4), (7.4, 5.8), (10.0, 2.6), (15.2, 0.6), (13.6, 5.8), (10.6, 8.8), (7.4, 9.8)])
    ic.part(blade, met, "dome")
    ic.part(ic.line(8.0, 8.4, 13.8, 2.0, 0.9), met, "flat", bias=0.12)                                     # hřbet listu
    if tier == "gold":
        for (x, y) in ((10, 5), (12, 3)): ic.px(x, y, R["lapis"][3])                                       # glyfy Arhu
    if tier == "old":
        for (x, y) in ((11, 5), (9, 6)): ic.px(x, y, R["rust"][0])
    return ic.finish()


def brush(tier):
    """Štětec: rukojeť šikmo, kovová objímka, vějíř štětin vpravo nahoře (starý má půlku štětin)."""
    ic = Icon()
    met = METAL[tier]
    ic.part(ic.line(1.6, 14.4, 7.6, 8.4, 2.0), HANDLE[tier], "tube", axis=(1.6, 14.4, 7.6, 8.4))
    ic.part(ic.ellipse(2.0, 14.0, 1.4, 1.4), HANDLE[tier], "dome")                                         # hlavička
    ic.part(ic.line(7.0, 9.0, 9.4, 6.6, 3.0), met, "tube", axis=(7.0, 9.0, 9.4, 6.6))                       # objímka
    br = "bristle" if tier in ("old", "copper") else "linen" if tier == "silver" else "yellow"
    fan = ic.poly([(8.2, 5.6), (9.0, 3.2), (11.4, 0.4), (15.4, 0.4), (15.4, 4.6), (12.6, 7.0), (10.4, 7.8)])
    if tier == "old":
        fan = fan & ~ic.poly([(12.0, 0.0), (16.0, 0.0), (16.0, 2.6), (13.0, 3.0)])
    ic.part(fan, br, "dome")
    for k in range(5): ic.shade_px(10 + k, 5 - k, -1); ic.shade_px(12 + k, 6 - k, -1) if k < 4 else None      # dělení štětin
    if tier == "gold":
        for (x, y) in ((13, 2), (11, 5), (14, 3)): ic.px(x, y, (0xFF, 0xFF, 0xFF))                          # pixie třpyt
    return ic.finish()


# ── Archeologův set 16 × 16 ──
def arch_hat():
    """Archeologův klobouk: široká pískově hnědá krempa, kopule s tmavou páskou, šňůrka pod bradou."""
    ic = Icon()
    ic.part(ic.ellipse(8.0, 10.4, 7.6, 3.2), "sand", "dome", bias=-0.05)
    ic.part(ic.ellipse(8.0, 6.8, 4.8, 4.6) & ic.rect(0, 1, 15, 9), "sand", "dome")
    ic.part(ic.ellipse(8.0, 6.8, 4.8, 4.6) & ic.rect(0, 8, 15, 9), "leather", "htube")
    ic.shade_px(8, 3, -1); ic.shade_px(8, 4, -1)                                                            # prolis kopule
    for (x, y) in ((3, 12), (4, 13), (6, 14), (8, 14), (10, 14), (12, 13)): ic.px(x, y, R["string"][1])      # šňůrka
    ic.px(11, 8, R["bone"][4])                                                                              # kostěný knoflík
    return ic.finish()


def arch_shirt():
    """Archeologova košile: khaki se dvěma náprsními kapsami a rudým šátkem kolem krku."""
    ic = Icon()
    ic.part(ic.poly([(1.2, 4.0), (5.4, 1.6), (10.6, 1.6), (14.8, 4.0), (13.8, 8.0), (12.0, 7.4), (12.2, 14.6), (3.8, 14.6),
                     (4.0, 7.4), (2.2, 8.0)]), "sand", "dome")
    for (x0, y0) in ((5, 7), (9, 7)):
        ic.part(ic.rect(x0, y0, x0 + 2, y0 + 2), "sand", "dome", bias=0.08)
        for x in range(x0, x0 + 3): ic.shade_px(x, y0, -1)
    ic.part(ic.poly([(5.0, 1.6), (11.0, 1.6), (10.4, 3.6), (8.0, 5.2), (5.6, 3.6)]), "red_cloth", "dome")    # šátek
    ic.part(ic.poly([(8.0, 4.4), (9.4, 5.4), (8.6, 7.0), (7.4, 6.2)]), "red_cloth", "dome", bias=-0.05)    # uzel
    for y in range(8, 15, 2): ic.px(8, y, R["bone"][3])                                                    # knoflíky
    return ic.finish()


def arch_pants():
    """Archeologovy kalhoty: pískové s vyztuženými koleny a koženým opaskem."""
    ic = Icon()
    ic.part(ic.poly([(3.0, 2.6), (13.0, 2.6), (13.6, 14.6), (9.2, 14.6), (8.0, 7.0), (6.8, 14.6), (2.4, 14.6)]), "sand", "dome", bias=-0.04)
    ic.part(ic.rect(3, 1, 12, 2), "leather", "htube")
    ic.px(8, 1, R["bronze"][4]); ic.px(8, 2, R["bronze"][2])                                              # přezka
    ic.part(ic.rect(3, 9, 5, 11), "khaki", "dome"); ic.part(ic.rect(10, 9, 12, 11), "khaki", "dome", bias=-0.06)   # záplaty na kolenou
    for (x, y) in ((3, 9), (5, 11), (10, 9), (12, 11)): ic.shade_px(x, y, -1)
    return ic.finish()


def arch_boots():
    """Archeologovy boty: vysoké šněrovací kožené boty, světlé šněrování, silná podrážka."""
    ic = Icon()
    ic.part(ic.poly([(4.6, 1.4), (10.6, 1.4), (10.8, 10.4), (4.6, 10.4)]), "leather", "vtube")
    ic.part(ic.poly([(1.6, 10.0), (11.0, 10.0), (12.4, 13.0), (1.6, 13.0)]) | ic.ellipse(3.0, 11.6, 1.8, 1.7), "leather", "dome")
    ic.part(ic.rect(1, 13, 12, 14), "sole", "htube")
    for y in range(2, 10, 2):                                                                               # šněrování
        ic.px(7, y, R["string"][3]); ic.px(8, y + 1, R["string"][3]); ic.px(9, y, R["string"][2])
    ic.part(ic.rect(4, 1, 10, 1), "leather", "htube", bias=0.2)
    return ic.finish()


# ── Prales Prastarého (docs/adr/0153): suroviny 12 × 12 a Set poutníka časem 16 × 16 ──
def clay_tablet():
    """Hliněná tabulka: nevypálená destička z říčního jílu, šikmo, s čerstvými vrypy a vlhkým leskem."""
    ic = Icon(12, 12)
    ic.part(ic.poly([(2.4, 3.2), (9.8, 1.6), (11.0, 8.0), (3.4, 10.2)]) & ~ic.poly([(1.6, 3.2), (9.8, 1.0), (10.2, 1.6), (2.4, 3.8)]), "clay", "flat", bias=-0.42)
    top = ic.poly([(1.6, 2.4), (9.4, 0.8), (10.4, 7.2), (2.6, 9.4)])
    ic.part(top, "clay", "dome", ambient=0.48, bias=0.06)
    for (x, y) in ((3, 4), (5, 3), (7, 3), (4, 6), (6, 5), (8, 5), (5, 8), (7, 7)): ic.shade_px(x, y, -2); ic.shade_px(x + 1, y, -1)
    ic.px(8, 2, R["clay"][5])                                                                       # vlhký lesk
    return ic.finish()


def seal_cylinder():
    """Pečetní váleček: kamenný válec šikmo, vyrytý pás s postavičkou, provrtaný na šňůrku."""
    ic = Icon(12, 12)
    ic.part(ic.line(2.6, 9.2, 8.8, 3.0, 4.6), "slate", "tube", axis=(2.6, 9.2, 8.8, 3.0))
    ic.part(ic.ellipse(9.0, 2.8, 2.2, 2.2), "slate", "dome", bias=0.12)                            # čelo válce
    ic.px(9, 3, R["slate"][0]); ic.px(9, 2, R["slate"][1])                                          # otvor na šňůrku
    for (x, y) in ((3, 8), (4, 7), (5, 6), (6, 5), (7, 4)): ic.shade_px(x, y, -2)                   # vyrytý pás
    for (x, y) in ((4, 9), (6, 7), (8, 5)): ic.px(x, y, R["lapis"][3])                              # zbytky barvy
    ic.part(ic.line(9.6, 2.0, 11.4, 0.4, 0.9), "string", "tube", axis=(9.6, 2.0, 11.4, 0.4))
    return ic.finish()


def star_glass():
    """Hvězdné sklo: zelenkavá kapka skla s duhovým leskem a jiskrou uvnitř."""
    ic = Icon(12, 12)
    ic.part(ic.poly([(1.6, 7.0), (3.6, 2.6), (7.4, 1.2), (10.6, 3.8), (10.4, 8.4), (6.4, 10.8), (2.8, 10.0)]), "starglass", "dome", ambient=0.36)
    for (x, y) in ((4, 3), (5, 3), (3, 4)): ic.px(x, y, R["starglass"][5])
    for (x, y, c) in ((6, 6, 5), (6, 5, 4), (5, 6, 4), (7, 6, 4), (6, 7, 4)): ic.px(x, y, R["starglass"][c])   # jiskra
    ic.px(8, 8, R["amber"][4])
    return ic.finish()


def time_hat():
    """Klobouk z palmového listí: široká krempa z listů s žilkami, kužel nahoře, pásek z rudé látky."""
    ic = Icon()
    brim = ic.ellipse(8.0, 10.6, 7.8, 3.4)
    ic.part(brim, "palm", "dome", bias=-0.04)
    for k in range(-3, 4):
        x = 8 + k * 2.2
        for y, xx in zip(*np.nonzero(ic.line(8.0, 10.4, x, 13.6 if abs(k) < 3 else 12.2, 0.6) & brim)): ic.shade_px(xx, y, -1)
    ic.part(ic.poly([(8.0, 3.4), (12.8, 9.2), (3.2, 9.2)]) | ic.ellipse(8.0, 8.4, 4.8, 1.6), "palm", "dome", bias=0.05)
    for y in range(5, 9, 2): ic.shade_px(8 - (y - 3) // 2, y, -1); ic.shade_px(8 + (y - 3) // 2, y, -1)
    ic.part(ic.rect(4, 8, 11, 9), "red_cloth", "htube")
    ic.px(10, 8, R["starglass"][4])
    return ic.finish()


def time_cloak():
    """Plášť s pečetěmi: lněný plášť, lem barvy jílu s otisky válečků, spona z hvězdného skla."""
    ic = Icon()
    ic.part(ic.poly([(4.4, 1.4), (11.6, 1.4), (14.8, 14.6), (1.2, 14.6)]), "linen", "dome")
    ic.part(ic.poly([(1.6, 12.6), (14.4, 12.6), (14.8, 14.6), (1.2, 14.6)]), "clay", "htube")
    for x in range(2, 15, 3): ic.px(x, 13, R["clay"][1]); ic.px(x + 1, 13, R["lapis"][2])          # otisky pečetí
    ic.part(ic.poly([(5.0, 1.4), (11.0, 1.4), (8.0, 5.2)]), "clay", "dome", bias=-0.05)             # límec
    ic.part(ic.ellipse(8.0, 5.0, 1.6, 1.6), "starglass", "dome", bias=0.1)                          # spona
    for y in range(7, 12, 2): ic.shade_px(8, y, -1)
    return ic.finish()


def time_pants():
    """Kalhoty od říční hlíny: lněné, kolena ztvrdlá od jílu, pás ze spleteného rákosu."""
    ic = Icon()
    ic.part(ic.poly([(3.0, 2.6), (13.0, 2.6), (13.6, 14.6), (9.2, 14.6), (8.0, 7.0), (6.8, 14.6), (2.4, 14.6)]), "linen", "dome", bias=-0.04)
    ic.part(ic.rect(3, 1, 12, 2), "straw", "htube")
    for x in range(3, 13, 2): ic.shade_px(x, 1, -1)
    ic.part(ic.ellipse(4.2, 10.2, 1.8, 1.6) | ic.ellipse(11.6, 10.6, 1.8, 1.7), "clay", "dome", bias=-0.08)
    ic.px(3, 12, R["clay"][2]); ic.px(12, 13, R["clay"][2]); ic.px(5, 13, R["clay"][3])
    return ic.finish()


def time_sandals():
    """Sandály s hvězdným sklem (z boku): silná kožená podešev se zvednutou špičkou, tři řemínky přes nárt,
    řemínek kolem kotníku a přezka z kapky hvězdného skla."""
    ic = Icon()
    ic.part(ic.poly([(1.2, 11.4), (12.6, 11.4), (14.8, 10.2), (15.0, 12.2), (13.4, 13.8), (1.2, 13.8)]), "leather", "dome", bias=-0.1)   # podešev
    ic.part(ic.rect(1, 13, 13, 14), "sole", "htube")
    for (x0, x1, y) in ((9.6, 13.4, 10.6), (7.0, 11.2, 9.2), (5.0, 9.0, 7.8)):                    # řemínky přes nárt
        ic.part(ic.line(x0, y + 1.6, x1, y, 1.4), "leather", "tube", axis=(x0, y + 1.6, x1, y), bias=0.12)
    ic.part(ic.line(3.2, 11.2, 4.4, 3.0, 1.6), "leather", "tube", axis=(3.2, 11.2, 4.4, 3.0), bias=0.05)   # pata
    ic.part(ic.line(2.8, 4.6, 8.4, 4.0, 1.4) | ic.line(2.8, 6.4, 8.0, 6.2, 1.2), "leather", "tube", axis=(2.8, 4.6, 8.4, 4.0), bias=0.12)  # kotník
    ic.part(ic.ellipse(8.6, 5.0, 1.5, 1.5), "starglass", "dome", bias=0.15)                       # přezka
    return ic.finish()


RESOURCES = {"SHARD": shard, "BONE": small_bone, "VERTEBRA": vertebra, "AMBER": amber, "COIN": old_coin,
             "CLAY": clay_tablet, "SEAL": seal_cylinder, "STARGLASS": star_glass}
TOOLS = {**{f"TROWEL_{t.upper()}": (lambda t=t: trowel(t)) for t in ("old", "copper", "silver", "gold")},
         **{f"BRUSH_{t.upper()}": (lambda t=t: brush(t)) for t in ("old", "copper", "silver", "gold")}}
ARCH_SET = {"ASET_HAT": arch_hat, "ASET_SHIRT": arch_shirt, "ASET_PANTS": arch_pants, "ASET_BOOTS": arch_boots,
            "TSET_HAT": time_hat, "TSET_CLOAK": time_cloak, "TSET_PANTS": time_pants, "TSET_SANDALS": time_sandals}

if __name__ == "__main__":
    import numpy as np
    def pad16(i):
        out = np.zeros((16, 16, 4), np.uint8); out[2:14, 2:14] = i; return out
    icons = [pad16(f()) for f in RESOURCES.values()] + [f() for f in TOOLS.values()] + [f() for f in ARCH_SET.values()]
    sheet(icons, os.path.join(HERE, "dig_preview.png"), scale=8)
    print("ok")
