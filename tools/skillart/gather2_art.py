"""
Těžba, Kácení a Chytání hmyzu v regionu 2 – objemový pixel art (iconkit).
Těžba v Rudné štole (docs/adr/0146): rudy 12 × 12, žíly na mapu 24 × 20, Obsidiánový krumpáč 16 × 16.
Náhled: python tools/skillart/gather2_art.py → tools/skillart/gather2_preview.png
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from iconkit import Icon, R, sheet  # noqa: E402

# ── rampy ──
R["cobalt"] = [(0x10, 0x10, 0x3A), (0x1A, 0x22, 0x7A), (0x22, 0x40, 0xC0), (0x3C, 0x78, 0xF0), (0x8C, 0xC0, 0xFF), (0xE8, 0xF4, 0xFF)]
R["obsid"] = [(0x06, 0x05, 0x0C), (0x10, 0x0D, 0x1A), (0x1C, 0x17, 0x2C), (0x2E, 0x27, 0x46), (0x5C, 0x50, 0x8C), (0xCC, 0xC2, 0xF6)]
R["meteor"] = [(0x14, 0x10, 0x1A), (0x2A, 0x24, 0x30), (0x44, 0x3C, 0x48), (0x64, 0x5A, 0x62), (0x8E, 0x84, 0x86)]
R["star"] = [(0x1C, 0x3A, 0x6A), (0x2E, 0x7A, 0xB8), (0x5C, 0xC8, 0xEC), (0xB4, 0xF4, 0xFF), (0xFF, 0xFF, 0xFF)]
R["sandrock"] = [(0x3A, 0x18, 0x1A), (0x6A, 0x2E, 0x22), (0x9C, 0x4E, 0x30), (0xC4, 0x74, 0x46), (0xE2, 0xA2, 0x6C), (0xF6, 0xD2, 0xA0)]
R["greyrock"] = [(0x22, 0x1E, 0x2C), (0x40, 0x3A, 0x48), (0x62, 0x5A, 0x66), (0x86, 0x7E, 0x84), (0xAE, 0xA6, 0xA6)]


# ═════════ RUDY 12 × 12 ═════════
def cobalt():
    """Kobaltová ruda: šedý kámen, z něj trčí sytě modré krychlové krystaly."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 8.2, 5.4, 3.4), "greyrock", "dome")
    for (x0, y0, x1, y1, b) in ((2, 4, 5, 7, 0.0), (6, 2, 9, 6, 0.06), (7, 6, 10, 8, -0.04), (4, 6, 6, 8, 0.02)):
        ic.part(ic.rect(x0, y0, x1, y1), "cobalt", "dome", bias=b)
    for (x, y) in ((3, 4), (7, 2), (8, 6)): ic.px(x, y, R["cobalt"][5])
    for (x, y) in ((5, 5), (9, 4), (10, 7)): ic.shade_px(x, y, -1)
    return ic.finish()


def obsidian():
    """Obsidián: černý lasturovitě lomený střep, fialový lesk na hranách."""
    ic = Icon(12, 12)
    ic.part(ic.poly([(1.0, 9.0), (3.0, 3.0), (7.0, 0.6), (11.0, 4.0), (10.4, 9.6), (5.0, 11.0)]), "obsid", "dome", ambient=0.2)
    ic.part(ic.poly([(3.6, 4.0), (7.0, 1.6), (8.6, 4.6), (5.0, 6.4)]), "obsid", "flat", bias=0.1)        # lesklá ploška
    for (x, y) in ((4, 4), (5, 3), (6, 2)): ic.px(x, y, R["obsid"][5])
    for (x, y) in ((8, 7), (9, 6), (3, 8)): ic.px(x, y, R["obsid"][4])                                      # lasturové hrany
    return ic.finish()


def star_ore():
    """Hvězdná ruda: kus tmavého meteoritu s natavenou kůrou, uvnitř svítí hvězdná zrna."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(6.0, 6.6, 5.2, 4.6), "meteor", "dome")
    for (x, y) in ((3, 5), (8, 4), (6, 8), (9, 8)):                                                          # důlky po tavení
        ic.shade_px(x, y, -1); ic.shade_px(x + 1, y, -1)
    for (x, y, big) in ((4, 7, True), (7, 5, False), (8, 9, False), (5, 4, False)):
        ic.px(x, y, R["star"][4] if big else R["star"][3])
        if big:
            ic.px(x - 1, y, R["star"][2]); ic.px(x + 1, y, R["star"][2]); ic.px(x, y - 1, R["star"][2]); ic.px(x, y + 1, R["star"][2])
    return ic.finish()


# ═════════ ŽÍLY NA MAPU 24 × 20 ═════════
VW, VH = 24, 20


def _boulder(ic, rmp, cx=12.0, cy=12.6, rx=10.6, ry=7.0):
    ic.part(ic.ellipse(cx, cy, rx, ry) & ic.rect(0, 0, VW - 1, VH - 2), rmp, "dome")
    ic.part(ic.ellipse(cx - 4.0, cy - 3.2, rx * 0.5, ry * 0.6), rmp, "dome", bias=0.06)
    ic.part(ic.ellipse(cx + 4.6, cy - 1.6, rx * 0.42, ry * 0.55), rmp, "dome", bias=-0.03)


def vein_cobalt():
    ic = Icon(VW, VH)
    _boulder(ic, "greyrock")
    for (x0, y0, w, h) in ((5, 8, 3, 3), (9, 5, 3, 4), (13, 9, 3, 3), (16, 6, 2, 3), (8, 12, 2, 2), (17, 12, 2, 2)):
        ic.part(ic.rect(x0, y0, x0 + w - 1, y0 + h - 1), "cobalt", "dome", bias=0.04)
        ic.px(x0, y0, R["cobalt"][5])
    return ic.finish()


def vein_obsidian():
    ic = Icon(VW, VH)
    _boulder(ic, "sandrock")
    for pts in (((5, 12), (7, 5), (10, 11)), ((10, 12), (13, 3), (16, 11)), ((15, 13), (18, 7), (20, 13))):    # černé skleněné hroty
        ic.part(ic.poly(pts), "obsid", "dome", ambient=0.22)
    for (x, y) in ((7, 6), (13, 4), (18, 8), (12, 7)): ic.px(x, y, R["obsid"][5])
    return ic.finish()


def vein_star():
    ic = Icon(VW, VH)
    _boulder(ic, "meteor", rx=10.0, ry=7.2)
    for (x, y) in ((6, 11), (10, 8), (14, 12), (17, 9), (9, 14), (12, 5), (16, 15)):
        ic.px(x, y, R["star"][4]); ic.px(x + 1, y, R["star"][2]); ic.px(x, y + 1, R["star"][1])
    for (x, y) in ((11, 10), (15, 7)):                                                                       # velká zrna s křížkem
        for dx, dy in ((0, 0), (-1, 0), (1, 0), (0, -1), (0, 1)):
            ic.px(x + dx, y + dy, R["star"][4] if (dx, dy) == (0, 0) else R["star"][3])
    return ic.finish()


# ═════════ OBSIDIÁNOVÝ KRUMPÁČ 16 × 16 ═════════
def obsidian_pickaxe():
    """Obsidiánový krumpáč: černá skleněná hlava s kobaltovým ostřím, tmavé topůrko s kobaltovými kroužky."""
    ic = Icon()
    ic.part(ic.line(3.0, 14.6, 10.0, 5.4, 2.2), "leather", "tube", axis=(3.0, 14.6, 10.0, 5.4))
    for (x, y) in ((5, 12), (7, 9)): ic.px(x, y, R["cobalt"][3]); ic.px(x + 1, y, R["cobalt"][2])
    head = ic.poly([(1.0, 5.6), (4.4, 2.4), (8.6, 1.2), (12.6, 2.6), (15.0, 6.4), (13.4, 7.0), (11.0, 4.6), (8.6, 3.8),
                    (5.6, 4.4), (2.6, 7.0)])
    ic.part(head, "obsid", "tube", axis=(1.0, 6.0, 15.0, 6.0), ambient=0.18, bias=-0.08)
    ic.part(ic.poly([(1.0, 5.6), (2.6, 4.0), (3.4, 5.4), (2.6, 7.0)]) | ic.poly([(15.0, 6.4), (13.6, 4.2), (13.0, 5.8), (13.4, 7.0)]),
            "cobalt", "dome", bias=0.08)                                                                   # kobaltová ostří
    for (x, y) in ((6, 2), (7, 2), (8, 2)): ic.px(x, y, R["obsid"][5])
    ic.part(ic.ellipse(9.6, 4.6, 1.5, 1.4), "cobalt", "dome")                                               # objímka
    return ic.finish()


# ═════════ KÁCENÍ: POLENA 12 × 12 ═════════
R["ashbark"] = [(0x26, 0x22, 0x26), (0x46, 0x40, 0x42), (0x6A, 0x64, 0x62), (0x92, 0x8C, 0x86), (0xBE, 0xB8, 0xAE)]
R["ashwood"] = [(0x6A, 0x50, 0x3A), (0xA0, 0x82, 0x5E), (0xCC, 0xB2, 0x86), (0xEC, 0xDA, 0xB2), (0xFA, 0xF0, 0xD8)]
R["cybark"] = [(0x2A, 0x16, 0x14), (0x52, 0x2C, 0x1E), (0x7C, 0x46, 0x2A), (0xA6, 0x66, 0x3C), (0xCC, 0x8E, 0x58)]
R["cywood"] = [(0x7A, 0x3E, 0x26), (0xB0, 0x62, 0x3A), (0xD8, 0x8E, 0x56), (0xF2, 0xBC, 0x82), (0xFF, 0xE2, 0xB8)]
R["drbark"] = [(0x34, 0x26, 0x2A), (0x5A, 0x46, 0x44), (0x84, 0x6C, 0x62), (0xAE, 0x96, 0x84), (0xD4, 0xC2, 0xAA)]
R["drwood"] = [(0x4A, 0x08, 0x14), (0x84, 0x12, 0x1E), (0xBE, 0x24, 0x28), (0xE8, 0x50, 0x3C), (0xFF, 0x96, 0x78)]
R["ashleaf"] = [(0x26, 0x30, 0x2C), (0x40, 0x50, 0x40), (0x62, 0x74, 0x56), (0x8C, 0x9C, 0x74), (0xBC, 0xC8, 0x9C)]
R["cyleaf"] = [(0x0C, 0x22, 0x1C), (0x16, 0x3C, 0x28), (0x26, 0x5C, 0x34), (0x44, 0x82, 0x40), (0x7C, 0xB0, 0x5A)]
R["drleaf"] = [(0x10, 0x2A, 0x22), (0x1A, 0x48, 0x30), (0x2C, 0x6C, 0x3C), (0x4E, 0x96, 0x4A), (0x8A, 0xC4, 0x66)]
R["hangmoss"] = [(0x3A, 0x44, 0x34), (0x5C, 0x6A, 0x4C), (0x86, 0x94, 0x6A), (0xB0, 0xBA, 0x8C)]


def _log(bark, wood, ring_dark, marks=None):
    """Poleno šikmo zleva dole doprava nahoru, čelo s letokruhy vpravo nahoře."""
    ic = Icon(12, 12)
    ic.part(ic.line(2.6, 8.8, 7.6, 4.4, 4.6), bark, "tube", axis=(2.6, 8.8, 7.6, 4.4))
    face = ic.ellipse(8.2, 3.8, 3.1, 3.1)
    ic.part(face, wood, "flat", bias=0.05)
    for (x, y) in ((8, 3), (8, 4)): ic.px(x, y, ring_dark)
    for (x, y) in ((7, 2), (9, 2), (6, 4), (10, 4), (7, 6), (9, 6)): ic.shade_px(x, y, -1)
    for (x, y, c) in (marks or ()): ic.px(x, y, c)
    return ic.finish()


def log_ash():
    return _log("ashbark", "ashwood", R["ashwood"][0], [(3, 8, R["ashbark"][4]), (5, 6, R["ashbark"][4]), (4, 9, (0xE0, 0x60, 0x24))])


def log_cypress():
    return _log("cybark", "cywood", R["cywood"][0], [(3, 7, R["hangmoss"][2]), (2, 8, R["hangmoss"][1]), (5, 5, R["hangmoss"][2])])


def log_dragon():
    """Dračí dřevo: šedá kůra, ale řez je krvavě rudý – dračinec roní rudou pryskyřici."""
    return _log("drbark", "drwood", R["drwood"][0], [(6, 7, R["drwood"][3]), (6, 8, R["drwood"][2]), (3, 10, R["drwood"][2])])


# ═════════ STROMY NA MAPU 24 × 32 ═════════
TW, TH = 24, 32


def tree_ash():
    """Popelavý jasan: šedý kmen, řídká šedozelená koruna zaprášená popelem, v kůře doutnající puklina."""
    ic = Icon(TW, TH)
    ic.part(ic.poly([(10.0, 31.0), (14.0, 31.0), (13.4, 16.0), (10.6, 16.0)]), "ashbark", "vtube")
    ic.part(ic.line(12.0, 20.0, 6.0, 14.0, 1.2) | ic.line(12.4, 19.0, 18.0, 13.0, 1.2), "ashbark", "tube", axis=(6, 14, 18, 13))
    ic.part(ic.ellipse(12.0, 31.0, 4.0, 1.2), "ashbark", "flat", bias=-0.15)
    for (cx, cy, rx, ry, b) in ((12, 10, 9.6, 6.6, 0.0), (6, 13, 5, 4, -0.04), (18, 12, 5, 4.2, -0.06), (11, 5, 6, 4, 0.08), (16, 7, 4, 3, 0.04)):
        ic.part(ic.ellipse(cx, cy, rx, ry), "ashleaf", "dome", bias=b)
    for (x, y) in ((6, 9), (14, 4), (19, 10), (9, 14), (15, 12)): ic.px(x, y, R["ashbark"][4])            # popel na listech
    for y in (22, 23, 24): ic.px(12, y, (0xE8, 0x6A, 0x26))                                               # doutnající puklina
    ic.px(12, 25, (0x8A, 0x2C, 0x18))
    return ic.finish()


def tree_cypress():
    """Bahenní cypřiš: rozšířená pata s kolénky z bahna, úzká tmavá koruna, z větví visí lišejník."""
    ic = Icon(TW, TH)
    ic.part(ic.poly([(7.0, 31.0), (17.0, 31.0), (14.0, 24.0), (13.2, 12.0), (10.8, 12.0), (10.0, 24.0)]), "cybark", "vtube")
    for (x, h) in ((4, 3), (20, 2), (5, 2)):                                                               # kolénka
        ic.part(ic.rect(x, 31 - h, x + 1, 31), "cybark", "vtube", bias=-0.05)
    for (cx, cy, rx, ry, b) in ((12, 14, 7, 5.6, -0.04), (12, 9, 6, 5, 0.02), (12, 4.6, 4, 4, 0.08)):
        ic.part(ic.ellipse(cx, cy, rx, ry), "cyleaf", "dome", bias=b)
    for (x, y0, n) in ((7, 15, 5), (9, 17, 4), (16, 16, 6), (14, 18, 3), (18, 13, 4)):                     # visící lišejník
        for k in range(n): ic.px(x, y0 + k, R["hangmoss"][2 if k < n - 1 else 3])
    return ic.finish()


def tree_dragon():
    """Dračinec: rozvětvený šedý kmen a hustá deštníková koruna, z naříznuté kůry stéká rudá pryskyřice."""
    ic = Icon(TW, TH)
    ic.part(ic.poly([(10.4, 31.0), (13.6, 31.0), (13.0, 19.0), (11.0, 19.0)]), "drbark", "vtube")
    for (x1, y1) in ((4.0, 11.0), (8.0, 10.0), (16.0, 10.0), (20.0, 11.0), (12.0, 9.0)):
        ic.part(ic.line(12.0, 19.6, x1, y1, 1.3), "drbark", "tube", axis=(12.0, 19.6, x1, y1))
    canopy = ic.ellipse(12.0, 8.0, 11.4, 5.4) & ic.rect(0, 0, TW - 1, 10)
    ic.part(canopy, "drleaf", "dome")
    ic.part(ic.ellipse(12.0, 10.0, 11.0, 1.6), "drleaf", "flat", bias=-0.25)                               # spodek deštníku ve stínu
    for x in range(2, 22, 3): ic.px(x, 3 + (x % 2), R["drleaf"][4])                                        # špičky listů
    for (x, y) in ((11, 22), (11, 23), (11, 24), (12, 25)): ic.px(x, y, R["drwood"][2])                    # rudá pryskyřice
    ic.px(11, 21, R["drwood"][3])
    return ic.finish()


RESOURCES = {"COBALT": cobalt, "OBSIDIAN": obsidian, "STAR": star_ore, "LOG_ASH": log_ash, "LOG_CYPRESS": log_cypress, "LOG_DRAGON": log_dragon}
TREES = {"TREE_ASH": tree_ash, "TREE_CYPRESS": tree_cypress, "TREE_DRAGON": tree_dragon}
VEINS = {"VEIN_COBALT": vein_cobalt, "VEIN_OBSIDIAN": vein_obsidian, "VEIN_STAR": vein_star}
def obsidian_axe():
    """Obsidiánová sekera: černé skleněné ostří s kobaltovou hranou na topůrku z dračího dřeva."""
    ic = Icon()
    ic.part(ic.line(2.4, 14.6, 10.4, 3.4, 2.2), "drbark", "tube", axis=(2.4, 14.6, 10.4, 3.4))
    for (x, y) in ((4, 12), (6, 9)): ic.px(x, y, R["drwood"][3]); ic.px(x + 1, y, R["drwood"][2])
    blade = ic.poly([(9.4, 1.6), (12.6, 0.6), (15.2, 3.0), (15.4, 6.6), (13.0, 8.4), (10.0, 6.6)])
    ic.part(blade, "obsid", "dome", ambient=0.18, bias=-0.06)
    ic.part(ic.poly([(14.0, 1.6), (15.4, 3.2), (15.6, 6.4), (14.4, 7.4), (14.6, 4.0)]), "cobalt", "dome", bias=0.1)
    ic.part(ic.ellipse(9.6, 4.6, 1.5, 1.6), "cobalt", "dome")
    ic.px(11, 2, R["obsid"][5]); ic.px(12, 2, R["obsid"][4])
    return ic.finish()


def cobalt_net():
    """Kobaltová síťka: kobaltová obruč, jemná síť z vážčích vláken, násada z cypřiše."""
    ic = Icon()
    ic.part(ic.line(2.0, 14.6, 7.0, 9.4, 2.0), "cybark", "tube", axis=(2.0, 14.6, 7.0, 9.4))
    ring = ic.ellipse(10.4, 5.6, 5.2, 5.0) & ~ic.ellipse(10.4, 5.6, 3.9, 3.7)
    inner = ic.ellipse(10.4, 5.6, 3.9, 3.7)
    for y in range(16):
        for x in range(16):
            if inner[y, x] and ((x + y) % 4 == 0 or (x - y + 32) % 4 == 0): ic.px(x, y, (0xC0, 0xDC, 0xEE))
    ic.part(ring, "cobalt", "tube", axis=(5.2, 5.6, 15.6, 5.6))
    ic.part(ic.ellipse(6.8, 9.2, 1.3, 1.3), "cobalt", "dome")
    ic.px(8, 2, R["cobalt"][5])
    return ic.finish()


TOOLS = {"PICKAXE_OBSIDIAN": obsidian_pickaxe, "AXE_OBSIDIAN": obsidian_axe, "NET_COBALT": cobalt_net}

if __name__ == "__main__":
    ims = [f() for f in RESOURCES.values()] + [f() for f in TOOLS.values()] + [f() for f in VEINS.values()] + [f() for f in TREES.values()]
    sheet(ims, os.path.join(HERE, "gather2_preview.png"))
