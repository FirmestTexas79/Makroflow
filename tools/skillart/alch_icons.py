"""
Ikony Alchymie (docs/adr/0125) ve stylu objemových RPG ikon (iconkit): rampy s posunem odstínu, světlo zleva shora,
tmavý obrys.
  ICONS (20 × 20): 0–8 vylepšení, 9–11 esence (obyčejná, stříbrná, zlatá), 12–20 pasivní bonusy – pořadí = Alchemy.Up / Coin / Passive.
  RELICS (32 × 32): Kámen mudrců, Věčný alembik, Ouroboros.
  elixir_of_life (24 × 32): Elixír života.
"""
import math
import numpy as np
from iconkit import Icon, R
import alch_flasks as F          # rampy tekutin a skla

R.update({
    "violet": [(0x2A, 0x10, 0x4A), (0x52, 0x22, 0x88), (0x86, 0x44, 0xC8), (0xBC, 0x82, 0xF2), (0xEE, 0xD0, 0xFF)],
    "teal":   [(0x0E, 0x34, 0x3A), (0x14, 0x60, 0x5E), (0x22, 0x9A, 0x8A), (0x5E, 0xD4, 0xB8), (0xC0, 0xF8, 0xE6)],
    "boot":   [(0x32, 0x16, 0x1E), (0x5E, 0x2E, 0x24), (0x8E, 0x4E, 0x2E), (0xBA, 0x76, 0x42), (0xDE, 0xA6, 0x6C)],
    "moon":   [(0x5A, 0x50, 0x2A), (0xA8, 0x96, 0x46), (0xE6, 0xD2, 0x6E), (0xFF, 0xF2, 0xB0), (0xFF, 0xFF, 0xEC)],
    "bone":   [(0x5A, 0x48, 0x3E), (0x9A, 0x84, 0x6C), (0xCE, 0xBA, 0x98), (0xEE, 0xE0, 0xC4), (0xFF, 0xFA, 0xEC)],
    "stone_g": [(0x2C, 0x28, 0x36), (0x4E, 0x48, 0x5C), (0x78, 0x72, 0x86), (0xA6, 0xA0, 0xB2), (0xD6, 0xD2, 0xDE)],
    "snake":  [(0x4A, 0x1C, 0x10), (0x8C, 0x48, 0x10), (0xD4, 0x8E, 0x1E), (0xFF, 0xCE, 0x46), (0xFF, 0xF2, 0xAA)],
    "life":   [(0x10, 0x3A, 0x20), (0x1E, 0x6E, 0x30), (0x3C, 0xAA, 0x44), (0x86, 0xE0, 0x5E), (0xD6, 0xFF, 0xA6)],
})
W = 20


def done(ic, sparkles=()):
    out = ic.finish()
    for (x, y, c) in sparkles:
        if 0 <= x < ic.w and 0 <= y < ic.h and out[y, x, 3] == 0:
            out[y, x, :3] = c; out[y, x, 3] = 255
    return out


def drop(rmp):
    ic = Icon(W, W)
    m = ic.ellipse(10, 12.5, 5.4, 5.4) | ic.poly([(10, 1.5), (14.6, 10.5), (5.4, 10.5)])
    ic.part(m, rmp, "dome", ambient=0.35)
    ic.px(7, 10, (255, 255, 255)); ic.px(7, 11, R[rmp][4]); ic.px(8, 8, R[rmp][4])
    return done(ic, [(16, 4, (255, 255, 240)), (3, 6, R[rmp][3])])


def hourglass():
    ic = Icon(W, W)
    ic.part(ic.poly([(5, 4), (15, 4), (10.6, 10), (15, 16), (5, 16), (9.4, 10)]), "glass_in", "dome", ambient=0.4)
    ic.part(ic.poly([(7.2, 6.5), (12.8, 6.5), (10.4, 9.6), (9.6, 9.6)]), "teal", "dome")
    ic.part(ic.poly([(6.5, 15), (13.5, 15), (11.5, 12.2), (8.5, 12.2)]), "teal", "dome")
    ic.px(10, 11, R["teal"][3])
    ic.part(ic.rect(3, 2, 16, 3), "gold", "htube"); ic.part(ic.rect(3, 16, 16, 17), "gold", "htube")
    ic.part(ic.rect(4, 4, 4, 15), "wood", "vtube"); ic.part(ic.rect(15, 4, 15, 15), "wood", "vtube")
    return done(ic, [(18, 1, (255, 240, 200))])


def shelf_icon():
    ic = Icon(W, W)
    ic.part(ic.rect(1, 13, 18, 15), "wood", "htube")
    ic.part(ic.poly([(3, 16), (6, 16), (3, 19)]), "gold", "flat")
    ic.part(ic.poly([(14, 16), (17, 16), (17, 19)]), "gold", "flat")
    for (x, rmp, h) in ((5, "l_red", 6), (10, "l_blue", 8), (14.5, "l_green", 5)):
        m = ic.ellipse(x, 12 - h / 3, 2.4, h / 2.6) | ic.rect(int(x - 0.5), int(12 - h), int(x), int(12 - h / 2))
        ic.part(m, rmp, "dome", ambient=0.4)
        ic.part(ic.rect(int(x - 0.5), int(11 - h), int(x), int(11 - h)), "cork", "flat")
    return done(ic)


def crystal():
    ic = Icon(W, W)
    # tři krystaly, každý ze dvou plošek (světlá vlevo, tmavá vpravo) a se špičkou
    for (cx, top, w, base) in ((6, 8, 2.6, 18), (14.5, 5, 2.6, 18), (10, 2, 3.2, 18)):
        ic.part(ic.poly([(cx - w, base), (cx - w, top + 3), (cx, top), (cx, base)]), "amethyst", "flat", ambient=0.75)
        ic.part(ic.poly([(cx, base), (cx, top), (cx + w, top + 3), (cx + w, base)]), "violet", "flat", ambient=0.3)
        ic.px(int(cx - w + 1), top + 4, (255, 240, 255))
    ic.part(ic.rect(2, 17, 17, 18), "stone_g", "htube")
    return done(ic, [(2, 3, (240, 220, 255)), (18, 9, (200, 160, 255))])


def book():
    ic = Icon(W, W)
    ic.part(ic.poly([(1, 6), (10, 8), (10, 17), (1, 15)]), "linen", "flat", ambient=0.55)
    ic.part(ic.poly([(19, 6), (10, 8), (10, 17), (19, 15)]), "linen", "flat", ambient=0.35)
    ic.part(ic.poly([(0, 15), (10, 17.5), (20, 15), (20, 16.5), (10, 19), (0, 16.5)]), "red", "flat")
    for y in (9, 11, 13):
        for x in range(3, 8): ic.shade_px(x, y + (x - 3) // 3, -2)
    for (x, y) in ((14, 9), (13, 10), (15, 10), (14, 11), (14, 12), (12, 12), (16, 12)): ic.px(x, y, R["violet"][2])
    ic.part(ic.ellipse(14, 4, 2.2, 2.2), "violet", "dome", ambient=0.6)
    return done(ic, [(14, 0, (240, 220, 255)), (11, 3, (220, 190, 255)), (17, 2, (220, 190, 255))])


def twin_flasks():
    ic = Icon(W, W)
    for (cx, rmp) in ((5.5, "l_pink"), (14.5, "l_blue")):
        m = ic.ellipse(cx, 13, 4.4, 4.4) | ic.rect(int(cx - 1), 5, int(cx + 1), 10)
        ic.part(m, "glass_in", "dome", ambient=0.4)
        ic.part(ic.ellipse(cx, 14, 3.4, 3.0), rmp, "dome", ambient=0.4)
        ic.part(ic.rect(int(cx - 1), 3, int(cx + 1), 4), "cork", "vtube")
    ic.part(ic.line(7, 6, 13, 6, 1.2), "copper", "flat", ambient=0.7)
    ic.part(ic.line(10, 6, 10, 2, 1.2), "copper", "flat", ambient=0.7)
    return done(ic, [(10, 0, (255, 240, 255))])


def mortar():
    ic = Icon(W, W)
    ic.part(ic.line(13, 2, 9, 11, 2.6), "wood", "tube", axis=(13, 2, 9, 11))
    m = ic.ellipse(10, 12, 7.5, 6) & ic.rect(0, 11, 19, 19)
    ic.part(m | ic.rect(4, 17, 15, 18), "stone_g", "dome", ambient=0.35)
    ic.part(ic.ellipse(10, 11, 7, 1.6), "l_green", "flat", ambient=0.6)
    return done(ic, [(4, 6, (200, 255, 200)), (16, 7, (200, 255, 200))])


def brazier():
    ic = Icon(W, W)
    ic.part(ic.poly([(10, 1), (14, 7), (13, 11), (7, 11), (6, 7)]), "fire", "dome", ambient=0.5)
    ic.part(ic.poly([(10, 4), (12, 8), (10, 11), (8, 8)]), "l_ice", "dome", ambient=0.7)
    ic.part(ic.poly([(3, 11), (17, 11), (14, 15), (6, 15)]), "gold", "flat", ambient=0.4)
    ic.part(ic.rect(9, 15, 10, 17), "gold", "vtube")
    ic.part(ic.rect(6, 18, 13, 18), "gold", "htube")
    return done(ic, [(4, 3, (255, 200, 240)), (16, 5, (255, 220, 250))])


def boot():
    ic = Icon(W, W)
    ic.part(ic.poly([(6, 2), (12, 2), (12, 12), (17, 13), (18, 17), (4, 17), (5, 10)]), "boot", "dome", ambient=0.35)
    ic.part(ic.rect(4, 17, 18, 18), "sole", "htube")
    ic.part(ic.rect(6, 2, 12, 3), "boot", "htube", ambient=0.6)
    for y in (6, 9): ic.px(9, y, R["gold"][3]); ic.px(10, y, R["gold"][2])
    return done(ic)


def moon():
    ic = Icon(W, W)
    m = ic.ellipse(9, 10, 7.5, 7.5) & ~ic.ellipse(13, 7.5, 6.4, 6.4)
    ic.part(m, "moon", "dome", ambient=0.4)
    for (x, y) in ((15, 13), (17, 4)):
        ic.part(ic.poly([(x, y - 2), (x + 0.8, y - 0.6), (x + 2, y), (x + 0.8, y + 0.6), (x, y + 2), (x - 0.8, y + 0.6), (x - 2, y), (x - 0.8, y - 0.6)]), "moon", "flat", ambient=0.8)
    return done(ic)


def teacup():
    ic = Icon(W, W)
    ic.part(ic.ellipse(9, 12, 6.5, 5) & ic.rect(0, 11, 19, 19), "white", "dome", ambient=0.4)
    ic.part(ic.ellipse(9, 11, 6, 1.5), "l_green", "flat", ambient=0.5)
    m = ic.ellipse(16, 13, 2.6, 2.6) & ~ic.ellipse(16, 13, 1.2, 1.2)
    ic.part(m, "white", "dome")
    ic.part(ic.ellipse(9, 18, 7.5, 1.2), "white", "flat", ambient=0.3)
    ic.part(ic.poly([(7, 9), (11, 3), (13, 5), (9, 10)]), "leaf", "flat", ambient=0.5)
    for (x, y) in ((5, 6), (5, 4), (6, 2)): ic.px(x, y, (220, 220, 230))
    return done(ic)


def vial(rmp, label=None, scale_pat=False):
    ic = Icon(W, W)
    m = ic.rect(6, 6, 13, 17) | ic.ellipse(9.5, 17, 3.6, 1.6)
    ic.part(m, "glass_in", "dome", ambient=0.35)
    ic.part(ic.rect(7, 8, 12, 17), rmp, "vtube", ambient=0.35)
    ic.part(ic.rect(8, 3, 11, 5), "cork", "vtube")
    ic.part(ic.rect(7, 5, 12, 5), "gold", "htube")
    if label == "cross":
        ic.part(ic.rect(7, 10, 12, 14), "linen", "flat", ambient=0.7)
        for k in range(-1, 2): ic.px(9 + k, 12, (200, 40, 40)); ic.px(9, 12 + k, (200, 40, 40))
        ic.px(10, 12, (200, 40, 40))
    if scale_pat:
        for y in range(9, 17, 2):
            for x in range(7 + (y // 2) % 2, 12, 2): ic.shade_px(x, y, +1)
    for y in range(8, 15): ic.px(7, y, R["glass"][3])
    return done(ic)


def strength():
    ic = Icon(W, W)
    m = ic.ellipse(10, 12.5, 6.2, 6.2) | ic.rect(8, 3, 11, 7)
    ic.part(m, "glass_in", "dome", ambient=0.4)
    ic.part(ic.ellipse(10, 13.5, 5.2, 5.0), "l_ruby", "dome", ambient=0.35)
    ic.part(ic.poly([(11, 8), (7.5, 13.5), (10, 13.5), (8.5, 18), (13, 11.5), (10.4, 11.5), (12, 8)]), "yellow", "flat", ambient=0.85)
    ic.part(ic.rect(8, 1, 11, 2), "gold", "htube")
    return done(ic, [(3, 4, (255, 200, 160)), (17, 5, (255, 230, 160))])


def shield_potion():
    ic = Icon(W, W)
    m = ic.poly([(2, 3), (10, 1), (18, 3), (17, 11), (10, 19), (3, 11)])
    ic.part(m, "silver", "dome", ambient=0.35)
    ic.part(ic.poly([(4, 4.5), (10, 3), (16, 4.5), (15.2, 10.5), (10, 16.5), (4.8, 10.5)]), "l_royal", "dome", ambient=0.3)
    ic.part(ic.ellipse(10, 11, 3.2, 3.2) | ic.rect(9, 5, 10, 8), "l_pink", "dome", ambient=0.5)
    ic.px(9, 10, (255, 240, 250))
    return done(ic)


def talisman():
    ic = Icon(W, W)
    for t in np.linspace(0, 1, 30):
        x = 3 + 14 * t; y = 2 + 7 * math.sin(t * math.pi)
        ic.px(int(round(x)), int(round(y)), R["linen"][2])
    ic.part(ic.ellipse(10, 11.5, 2.2, 2.2), "bone", "dome")
    m = ic.rect(9, 12, 10, 17) | ic.ellipse(8.5, 17.5, 1.6, 1.6) | ic.ellipse(11, 17.5, 1.6, 1.6)
    ic.part(m, "bone", "dome", ambient=0.4)
    ic.part(ic.ellipse(10, 9.5, 1.4, 1.2), "teal", "dome", ambient=0.6)
    for (x, y) in ((6, 12), (14, 12)): ic.part(ic.ellipse(x, y, 1.3, 1.3), "bone", "dome")
    return done(ic)


def amber_eye():
    ic = Icon(W, W)
    ic.part(ic.ellipse(10, 10.5, 7.5, 8.5), "l_honey", "dome", ambient=0.35)
    eye = ic.ellipse(10, 10.5, 4.6, 2.4)
    ic.part(eye, "white", "dome", ambient=0.5)
    ic.part(ic.ellipse(10, 10.5, 1.8, 2.2), "amethyst", "dome", ambient=0.4)
    ic.px(10, 10, (20, 10, 30)); ic.px(9, 9, (255, 255, 255))
    return done(ic, [(2, 2, (255, 230, 150)), (18, 3, (255, 230, 150))])


def clover():
    ic = Icon(W, W)
    for (cx, cy) in ((7, 6.5), (13, 6.5), (7, 12), (13, 12)):
        ic.part(ic.ellipse(cx, cy, 3.4, 3.2), "leaf", "dome", ambient=0.4)
    ic.part(ic.line(10, 10, 13, 18, 1.4), "leaf", "flat", ambient=0.3)
    ic.part(ic.ellipse(10, 9.3, 1.3, 1.3), "yellow", "dome")
    return done(ic, [(2, 2, (255, 240, 160)), (18, 16, (255, 240, 160)), (17, 1, (255, 255, 230))])


def master():
    ic = Icon(W, W)
    m = ic.ellipse(8, 13, 5.5, 5.5) | ic.rect(7, 5, 9, 9)
    ic.part(m, "glass_in", "dome", ambient=0.4)
    ic.part(ic.ellipse(8, 14, 4.6, 4.2), "l_elixir", "dome", ambient=0.4)
    ic.part(ic.line(9, 6, 17, 12, 1.4), "gold", "flat", ambient=0.7)
    ic.part(ic.ellipse(17.2, 13.5, 1.6, 1.8), "gold", "dome")
    ic.part(ic.poly([(4, 4), (4, 1), (6, 2.5), (8, 0), (10, 2.5), (12, 1), (12, 4)]), "gold", "flat", ambient=0.6)
    return done(ic, [(1, 8, (255, 240, 180)), (15, 2, (255, 255, 230))])


ICONS = [hourglass, shelf_icon, crystal, book, twin_flasks, mortar, brazier, boot, moon,
         lambda: drop("violet"), lambda: drop("silver"), lambda: drop("gold"),
         teacup, lambda: vial("l_ice", scale_pat=True), lambda: vial("l_green", "cross"), strength, shield_potion, talisman,
         amber_eye, clover, master]



# ── kruhy pasivních bonusů (ikony 21–50, pořadí = Alchemy.Passive od FURY) ──────────────────────────────────────
def _inner(m):
    return F.erode(m)


def glass20(ic, m, liquid, level, bubbles=()):
    """Sklo 20 × 20: nitro, tekutina pod hladinou, skleněná stěna a odlesk (jako alch_flasks.glass)."""
    ic.part(m, "glass_in", "dome", ambient=0.35)
    inner = _inner(m)
    yy = np.mgrid[0:ic.h, 0:ic.w][0]
    liq = inner & (yy >= level)
    ic.part(liq, liquid, "dome", ambient=0.30)
    rows = np.nonzero(liq.any(1))[0]
    if len(rows):
        for x in np.nonzero(liq[rows.min()])[0]: ic.shade_px(x, rows.min(), +1)
    for (x, y) in bubbles:
        if liq[y, x]: ic.shade_px(x, y, +2)
    ic.part(m & ~inner, "glass", "dome", ambient=0.45)
    cols = np.nonzero(inner.any(0))[0]; rws = np.nonzero(inner.any(1))[0]
    x = cols.min() + 1; y0 = rws.min() + (rws.max() - rws.min()) // 4
    for y in range(y0, y0 + max(2, (rws.max() - rws.min()) // 3)):
        if inner[y, x]: ic.px(x, y, R["glass"][-1])
    return liq


def b_round(ic):
    return ic.ellipse(10, 13.2, 5.8, 5.6) | ic.rect(8, 4, 11, 9)


def b_cone(ic):
    return ic.poly([(8, 3), (12, 3), (12, 7), (17, 16.5), (15.5, 18.5), (4.5, 18.5), (3, 16.5), (8, 7)])


def b_tall(ic):
    return ic.rect(6, 5, 13, 17) | ic.ellipse(9.5, 17.2, 3.6, 1.6)


def b_heart(ic):
    yy, xx = np.mgrid[0:ic.h, 0:ic.w].astype(np.float32) + 0.5
    x = (xx - 10) / 5.8; y = -(yy - 12.6) / 5.6
    return ((x * x + y * y - 1) ** 3 - x * x * y ** 3 <= 0) | ic.rect(8, 4, 11, 8)


def b_tear(ic):
    return ic.ellipse(10, 13.4, 5.8, 5.6) | ic.poly([(8, 4), (12, 4), (15.5, 12), (4.5, 12)])


BODIES = {"round": (b_round, 10), "cone": (b_cone, 10), "tall": (b_tall, 9), "heart": (b_heart, 10), "tear": (b_tear, 10)}


def stamp(ic, pat, x0, y0, rmp):
    """Malý znak na skle: # = střední odstín, + = světlo, - = stín (rampa rmp)."""
    rm = R[rmp]
    for dy, row in enumerate(pat):
        for dx, c in enumerate(row):
            if c == "#": ic.px(x0 + dx, y0 + dy, rm[len(rm) * 3 // 5])
            elif c == "+": ic.px(x0 + dx, y0 + dy, rm[-1])
            elif c == "-": ic.px(x0 + dx, y0 + dy, rm[1])


def potion(body, liquid, emblem=None, erm="white", at=None, cork_r="cork", collar_r="gold", level=None, sparkles=()):
    ic = Icon(W, W)
    fn, lv = BODIES[body]
    m = fn(ic)
    glass20(ic, m, liquid, level or lv, bubbles=[(8, 15), (12, 13), (10, 17)])
    top = 3 if body in ("cone",) else 4
    if body == "tall": top = 5
    ic.part(ic.rect(8, top - 3 if body != "cone" else 0, 11, top - 1 if body != "cone" else 2), cork_r, "vtube", ambient=0.35)
    ic.part(ic.rect(7, top, 12, top), collar_r, "htube")
    if emblem:
        ex, ey = at or (10 - len(emblem[0]) // 2, 12 if body != "tall" else 10)
        stamp(ic, emblem, ex, ey, erm)
    return ic, m


E = {
    "sword": ["....+", "...#.", "-.#..", ".#...", "#.-.."],
    "eye": [".+++.", "+#-#+", ".+++."],
    "star": ["..+..", ".+#+.", "+###-", ".-#-.", "..-.."],
    "cross": [".+.", "+##", ".#-"],
    "wave": [".+..+.", "#.##.#"],
    "leaf": ["..+#", ".##-", "##-.", "-..."],
    "ghost": [".++.", "+#-#", "####", "#.#."],
    "flame": ["..+..", ".+#..", ".##+.", "+###-", ".-#-."],
    "coin": [".##.", "#++#", "#+-#", ".--."],
    "aim": ["..#..", ".#.#.", "#.+.#", ".#.#.", "..#.."],
    "spiral": ["####", "#..#", "#.##", "#..."],
    "shield": ["+###+", "#+++#", "-#+#-", ".-#-."],
    "ankh": [".#.", "#.#", ".#.", "###", ".#.", ".-."],
    "drop": ["..+..", ".+#..", "+###-", ".-#-."],
    "snake": [".##.", "#...", ".##.", "...#", ".##."],
    "wing": ["+...", "##..", "###.", ".-##"],
    "claw": ["#.#.#", "#.#.#", "-#-#-"],
    "bolt": ["..+#", ".##.", "+##.", ".#..", "#..."],
    "moon": [".##", "#..", "#..", ".##"],
    "plus": [".+.", "+#+", ".#."],
    "drip": ["#.#.#", "#.#..", "..#.."],
    "gem": [".+#.", "+##-", ".#-."],
}


def a_fury():
    ic, m = potion("round", "l_red", E["sword"], "silver")
    return done(ic, [(2, 3, (255, 160, 140)), (17, 2, (255, 230, 200))])


def a_wisdom():
    ic, m = potion("round", "l_royal", E["eye"], "white", at=(8, 13), cork_r="bronze")
    return done(ic, [(3, 3, (200, 210, 255))])


def a_vital():
    ic, m = potion("heart", "l_rose", E["plus"], "white", at=(9, 11))
    return done(ic, [(2, 4, (255, 200, 220)), (17, 3, (255, 240, 240))])


def a_sticky():
    ic, m = potion("cone", "l_green", None, level=11)
    for (x, y0, n) in ((6, 18, 2), (10, 18, 3), (14, 18, 1)):        # kapky slizu stékají po baňce
        for k in range(n): ic.px(x, y0 + k, R["l_green"][2 if k else 3])
    stamp(ic, E["drip"], 8, 12, "l_green")
    return done(ic)


def a_mercury():
    ic, m = potion("tall", "l_merc", E["wing"], "white", at=(8, 10), cork_r="silver", collar_r="silver")
    F.wing(ic, 4, 10, -1, 3.2, "feather"); F.wing(ic, 15, 10, +1, 3.2, "feather")
    return done(ic)


def a_vigil():
    ic, m = potion("round", "l_sun", E["star"], "white", at=(8, 12))
    return done(ic, [(2, 2, (255, 250, 200)), (17, 4, (255, 240, 160)), (18, 17, (255, 250, 200))])


def a_snake_oil():
    ic, m = potion("tall", "l_honey", E["snake"], "l_green", at=(8, 10), cork_r="wax")
    return done(ic)


def a_clarity():
    ic, m = potion("cone", "l_blue", E["gem"], "white", at=(8, 13), collar_r="silver")
    return done(ic, [(2, 6, (210, 240, 255)), (17, 4, (255, 255, 255))])


def a_venom():
    ic = Icon(W, W)                                                                     # dýka s jedovou kapkou
    ic.part(ic.poly([(3, 17), (4.5, 18.5), (8, 15), (6.5, 13.5)]), "leather", "flat", ambient=0.4)
    ic.part(ic.poly([(5, 12.5), (6, 11.5), (10, 15.5), (9, 16.5)]), "gold", "htube")
    ic.part(ic.poly([(7, 13), (16.5, 2.5), (18, 2), (17.5, 3.5), (8.5, 14.5)]), "silver", "tube", axis=(7.5, 14, 17.5, 2.5))
    ic.part(ic.line(10, 10, 16, 3.5, 1.0), "l_green", "flat", ambient=0.6)           # jed na ostří
    ic.part(ic.ellipse(14.5, 14, 2.4, 2.6) | ic.poly([(14.5, 9.5), (16.6, 13), (12.4, 13)]), "l_green", "dome", ambient=0.4)
    ic.px(13, 13, (240, 255, 220))
    return done(ic, [(3, 4, (200, 255, 170)), (18, 17, (200, 255, 170))])


def a_mist():
    ic, m = potion("round", "l_ice", E["wave"], "white", at=(7, 13))
    for (x, y) in ((3, 6), (4, 5), (5, 6), (15, 4), (16, 3), (17, 4)): ic.px(x, y, R["white"][-2])
    return done(ic)


def a_bark():
    ic, m = potion("tall", "l_emer", E["leaf"], "leaf", at=(8, 10), cork_r="wood", collar_r="bronze")
    F.leaf(ic, 12, 4, 16, 1.5, 2.0)
    return done(ic)


def a_abundance():
    ic, m = potion("cone", "l_sun", E["coin"], "gold", at=(8, 13))
    return done(ic, [(2, 4, (255, 240, 150)), (17, 6, (255, 240, 150)), (16, 1, (255, 255, 220)), (3, 16, (255, 230, 120))])


def a_blood():
    ic, m = potion("heart", "l_ruby", E["drop"], "white", at=(8, 11), cork_r="wax")
    return done(ic, [(2, 3, (255, 120, 120))])


def a_first_sip():
    ic = Icon(W, W)                                                                     # zlatý pohár
    ic.part(ic.ellipse(10, 6.5, 6.5, 2.6) | ic.poly([(3.5, 6.5), (16.5, 6.5), (13, 12), (7, 12)]), "gold", "dome", ambient=0.35)
    ic.part(ic.ellipse(10, 6, 5.2, 1.5), "l_purple", "dome", ambient=0.5)
    ic.part(ic.rect(9, 12, 11, 15), "gold", "vtube")
    ic.part(ic.ellipse(10, 17, 4.8, 1.6), "gold", "dome", ambient=0.4)
    F.gem(ic, 10, 9.5, 1.3, 1.3, "l_ruby")
    return done(ic, [(2, 2, (255, 240, 170)), (17, 2, (220, 180, 255)), (18, 11, (255, 240, 170))])


def a_precision():
    ic, m = potion("round", "l_purple", E["aim"], "white", at=(8, 11))
    return done(ic)


def a_ether():
    ic, m = potion("tall", "l_void", E["ghost"], "white", at=(8, 10), cork_r="obsid", collar_r="silver")
    return done(ic, [(3, 5, (190, 170, 255)), (16, 2, (220, 210, 255))])


def a_mind():
    ic, m = potion("round", "l_pink", E["spiral"], "white", at=(8, 12), collar_r="silver")
    return done(ic, [(2, 5, (255, 190, 240))])


def a_dragon_blood():
    ic, m = potion("cone", "l_red", E["claw"], "gold", at=(8, 13), cork_r="obsid", collar_r="bronze")
    for (x, y) in ((6, 16), (8, 17), (12, 17), (14, 16)): ic.shade_px(x, y, -1)
    return done(ic)


def a_fairy_dust():
    ic, m = potion("tear", "l_fairy", None, cork_r="pearl", collar_r="pearl")
    F.wing(ic, 4, 12, -1, 3.0, "fpink"); F.wing(ic, 16, 12, +1, 3.0, "fpink")
    for (x, y) in ((9, 13), (11, 15), (8, 16), (12, 12)): ic.px(x, y, (255, 250, 255))
    return done(ic, [(2, 3, (255, 210, 240)), (17, 2, (255, 255, 255)), (18, 18, (255, 210, 240))])


def a_ember():
    ic, m = potion("tall", "l_orange", E["flame"], "l_sun", at=(8, 10), cork_r="copper", collar_r="copper")
    return done(ic, [(3, 4, (255, 200, 120)), (16, 2, (255, 160, 90))])


def a_mirror():
    ic = Icon(W, W)                                                                     # ruční zrcátko
    ic.part(ic.line(10, 14, 13.5, 19, 2.4), "gold", "tube", axis=(10, 14, 13.5, 19))
    ic.part(ic.ellipse(9, 8.5, 6.6, 7), "gold", "dome", ambient=0.4)
    ic.part(ic.ellipse(9, 8.5, 5, 5.4), "l_opal", "dome", ambient=0.45)
    for (x, y) in ((6, 5), (7, 6), (6, 7)): ic.px(x, y, (255, 255, 255))
    return done(ic, [(17, 3, (220, 240, 255)), (2, 16, (255, 240, 190))])


def a_resilience():
    ic, m = potion("cone", "l_cosmos", E["shield"], "silver", at=(8, 12), collar_r="silver")
    return done(ic)


def a_regen():
    ic, m = potion("round", "life", E["plus"], "white", at=(9, 12))
    F.leaf(ic, 8, 2, 4, 0.5, 2.0)
    return done(ic, [(16, 4, (210, 255, 170)), (2, 14, (210, 255, 170))])


def a_midas():
    ic, m = potion("round", "l_honey", E["coin"], "gold", at=(8, 12), cork_r="gold")
    ic.part(ic.ellipse(16, 16.5, 2.4, 2.4), "gold", "dome"); ic.px(15, 15, (255, 255, 230))
    return done(ic, [(2, 3, (255, 240, 150)), (17, 3, (255, 240, 150))])


def a_phoenix():
    ic, m = potion("tall", "l_phoenix", E["flame"], "l_sun", at=(8, 10), cork_r="gold")
    F.wing(ic, 4, 11, -1, 3.4, "fire"); F.wing(ic, 15, 11, +1, 3.4, "fire")
    return done(ic, [(2, 2, (255, 200, 110)), (17, 1, (255, 240, 170))])


def a_titans():
    ic, m = potion("round", "l_ruby", E["bolt"], "l_sun", at=(8, 11), cork_r="iron", collar_r="iron")
    stamp(ic, E["sword"], 13, 2, "silver"); stamp(ic, [l[::-1] for l in E["sword"]], 2, 2, "silver")
    return done(ic)


def a_gold_drop():
    ic = Icon(W, W)
    m = ic.ellipse(10, 13.5, 5.2, 5.2) | ic.poly([(10, 4), (14.4, 11.5), (5.6, 11.5)])
    ic.part(m, "gold", "dome", ambient=0.35)
    ic.px(8, 11, (255, 255, 255)); ic.px(8, 12, R["gold"][-2])
    F.crown(ic, 10, 0, 7)
    return done(ic, [(2, 6, (255, 240, 170)), (17, 8, (255, 255, 220)), (3, 18, (255, 230, 140))])


def a_panacea():
    ic, m = potion("heart", "l_elixir", E["cross"], "white", at=(9, 11), cork_r="pearl")
    for k in range(-1, 2): ic.px(10 + k, 12, (200, 40, 40)); ic.px(10, 12 + k, (200, 40, 40))
    return done(ic, [(2, 3, (255, 255, 220)), (17, 2, (255, 255, 220))])


def a_immortal():
    ic, m = potion("tall", "life", E["ankh"], "gold", at=(8, 9), cork_r="gold", collar_r="gold")
    return done(ic, [(3, 3, (255, 240, 170)), (16, 2, (210, 255, 170)), (17, 17, (255, 240, 170))])


def a_grandmaster():
    ic, m = potion("round", "l_opal", E["star"], "gold", at=(8, 12), collar_r="gold")
    F.crown(ic, 10, 0, 8)
    return done(ic, [(2, 5, (255, 240, 170)), (17, 6, (255, 255, 220)), (2, 17, (220, 240, 255))])


ICONS += [a_fury, a_wisdom, a_vital, a_sticky, a_mercury, a_vigil, a_snake_oil, a_clarity, a_venom, a_mist, a_bark,
          a_abundance, a_blood, a_first_sip, a_precision, a_ether, a_mind, a_dragon_blood, a_fairy_dust, a_ember,
          a_mirror, a_resilience, a_regen, a_midas, a_phoenix, a_titans, a_gold_drop, a_panacea, a_immortal, a_grandmaster]

# ── relikvie 32 × 32 ──
def philosopher_stone():
    ic = Icon(32, 32)
    # zlatá kotva: tři drápy a podstava
    ic.part(ic.poly([(8, 27), (24, 27), (21, 31), (11, 31)]), "gold", "flat", ambient=0.4)
    for (x0, x1) in ((9, 6), (23, 26)):
        ic.part(ic.line(x0, 26, x1, 14, 2.2), "gold", "tube", axis=(x0, 26, x1, 14))
    # broušený rubín (osmistěn): plošky různě osvětlené
    top, mid, bot = 4, 15, 27
    facets = [([(16, top), (8, mid), (16, mid + 1)], 0.95), ([(16, top), (24, mid), (16, mid + 1)], 0.6),
              ([(8, mid), (16, bot), (16, mid + 1)], 0.45), ([(24, mid), (16, bot), (16, mid + 1)], 0.25),
              ([(16, top), (12, mid - 3), (16, mid - 5)], 1.15)]
    for (pts, amb) in facets: ic.part(ic.poly(pts), "l_ruby", "flat", ambient=amb, spec=True)
    ic.part(ic.line(22, 12, 25, 16, 2.0), "gold", "tube", axis=(22, 12, 25, 16))
    ic.part(ic.line(10, 12, 7, 16, 2.0), "gold", "tube", axis=(10, 12, 7, 16))
    ic.px(13, 9, (255, 255, 255)); ic.px(14, 8, (255, 220, 210))
    return done(ic, [(3, 5, (255, 140, 120)), (28, 8, (255, 200, 160)), (4, 22, (255, 120, 110)), (28, 24, (255, 220, 180))])


def alembic():
    ic = Icon(32, 32)
    body = ic.ellipse(13, 21, 9.5, 8.5) | ic.rect(10, 7, 15, 14)
    ic.part(body, "glass_in", "dome", ambient=0.38)
    liq = ic.ellipse(13, 22.5, 8.2, 6.6)
    ic.part(liq, "teal", "dome", ambient=0.35)
    for (x, y) in ((9, 22), (12, 25), (15, 20), (17, 24)): ic.shade_px(x, y, +2)
    # spirála ve kapalině
    for t in np.linspace(0, 1, 30):
        a = t * 4 * math.pi; r = 1 + 4 * t
        ic.px(int(13 + r * math.cos(a)), int(22.5 + 0.6 * r * math.sin(a)), R["teal"][4])
    ic.part(ic.ellipse(12.5, 6.5, 4.5, 3.2), "copper", "dome", ambient=0.4)            # hlava alembiku
    ic.part(ic.poly([(16, 6), (29, 15), (28, 17), (15, 8.5)]), "copper", "flat", ambient=0.55)   # zobák
    ic.part(ic.rect(9, 13, 16, 14), "gold", "htube")
    ic.part(ic.ellipse(29, 18.5, 1.3, 1.6), "teal", "dome", ambient=0.6)               # kapka na zobáku
    for y in range(12, 22): ic.px(6 if y > 16 else 10, y, R["glass"][4]) if y % 3 else None
    ic.part(ic.poly([(5, 30), (21, 30), (19, 28), (7, 28)]), "copper", "flat", ambient=0.4)
    return done(ic, [(3, 4, (190, 255, 236)), (25, 4, (255, 220, 180)), (29, 27, (190, 255, 236))])


def ouroboros():
    ic = Icon(32, 32)
    cx, cy = 16, 16
    ring = ic.ellipse(cx, cy, 13, 13) & ~ic.ellipse(cx, cy, 8.2, 8.2)
    ic.part(ring, "snake", "dome", ambient=0.4)
    # šupiny
    for a in np.linspace(0, 2 * math.pi, 36, endpoint=False):
        x = cx + 10.6 * math.cos(a); y = cy + 10.6 * math.sin(a)
        ic.shade_px(int(x), int(y), -1)
    # hlava vpravo nahoře, kouše ocas
    ic.part(ic.ellipse(25, 9, 4.6, 3.6), "snake", "dome", ambient=0.45)
    ic.part(ic.poly([(27, 11), (31, 13), (27, 13)]), "snake", "flat", ambient=0.3)   # čelist
    ic.part(ic.ellipse(25.5, 8, 1.3, 1.1), "emer_g", "dome", ambient=0.6)
    ic.px(25, 7, (255, 255, 255))
    ic.part(ic.poly([(20, 12), (23, 9), (24, 12)]), "snake", "flat", ambient=0.2)    # ocas v tlamě
    return done(ic, [(3, 3, (255, 240, 170)), (29, 27, (255, 240, 170)), (2, 26, (200, 255, 210))])


RELICS = [philosopher_stone, alembic, ouroboros]


def elixir_of_life():
    """Elixír života 24 × 32: baňka ve tvaru kapky se zeleně zlatou tekutinou, uvnitř klíček, kolem zlatá réva."""
    ic = Icon(24, 32)
    m = F.body_tear(ic, 12, 21, 8.4, 8, 5)
    liq = F.glass(ic, m, "life", 13, bubbles=[(9, 22), (15, 18), (12, 26), (16, 24)])
    # klíček uvnitř
    for y in range(20, 27): ic.px(12, y, R["life"][0])
    ic.part(ic.ellipse(10, 19.5, 2.0, 1.2), "life", "flat", ambient=0.9)
    ic.part(ic.ellipse(14, 18.5, 2.0, 1.2), "life", "flat", ambient=0.9)
    # zlatá réva kolem
    for t in np.linspace(0, 1, 60):
        y = 10 + 19 * t; x = 12 + 8.6 * math.sin(t * 3 * math.pi) * (0.55 + 0.45 * math.sin(t * math.pi))
        if m[int(y), int(x)] if 0 <= int(x) < 24 and 0 <= int(y) < 32 else False:
            ic.px(int(x), int(y), R["gold"][3 if t % 0.2 < 0.1 else 2])
    F.collar(ic, 12, 9, 8, 2, "gold")
    F.leaf(ic, 11, 7, 6, 3, 2.4); F.leaf(ic, 13, 7, 18, 3, 2.4)
    ic.part(ic.ellipse(12, 5, 2.2, 2.2), "l_rose", "dome", ambient=0.55)
    ic.px(11, 4, (255, 255, 255))
    return F.finish(ic, sparkles=[(2, 6, (210, 255, 170), True), (21, 14, (255, 240, 170), True), (2, 27, (210, 255, 170), False), (21, 29, (255, 255, 220), False)],
                    aura=((0x20, 0x5A, 0x2A), 1))
