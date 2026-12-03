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


RESOURCES = {"COBALT": cobalt, "OBSIDIAN": obsidian, "STAR": star_ore}
VEINS = {"VEIN_COBALT": vein_cobalt, "VEIN_OBSIDIAN": vein_obsidian, "VEIN_STAR": vein_star}
TOOLS = {"PICKAXE_OBSIDIAN": obsidian_pickaxe}

if __name__ == "__main__":
    ims = [f() for f in RESOURCES.values()] + [f() for f in TOOLS.values()] + [f() for f in VEINS.values()]
    sheet(ims, os.path.join(HERE, "gather2_preview.png"))
