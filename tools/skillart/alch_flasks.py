"""
Alchymie (region 2): 20 tierů lahviček 24 × 32 – slučováním dvou stejných vznikne vyšší.
Jako stužky v předloze: každý tier vypadá silněji – nejdřív obyčejná zkumavka se zátkou, pak kovové objímky,
pečeti, filigránové klece, drahokamy, křídla, koruny a nakonec Elixír mudrců se svatozáří.
Sklo: tmavé „průhledné“ nitro, světlá stěna, odlesk; tekutina je kopule s hladinou a bublinkami.
"""
import numpy as np
from iconkit import Icon, R

W, H = 24, 32

R.update({
    "glass":    [(0x3A, 0x46, 0x6A), (0x66, 0x7E, 0xA4), (0x9E, 0xBA, 0xD6), (0xD2, 0xE6, 0xF4), (0xF6, 0xFC, 0xFF)],
    "glass_in": [(0x1E, 0x22, 0x38), (0x2C, 0x34, 0x52), (0x40, 0x4C, 0x70), (0x58, 0x68, 0x8E)],
    "cork":     [(0x48, 0x28, 0x22), (0x7C, 0x4C, 0x30), (0xAE, 0x7C, 0x4A), (0xD6, 0xAA, 0x70), (0xF0, 0xD2, 0x9E)],
    "wax":      [(0x46, 0x08, 0x1C), (0x86, 0x14, 0x2A), (0xC2, 0x2E, 0x36), (0xEC, 0x66, 0x5A), (0xFF, 0xAC, 0x96)],
    "l_red":    [(0x4E, 0x0E, 0x2A), (0x92, 0x18, 0x30), (0xD2, 0x30, 0x38), (0xF6, 0x6A, 0x52), (0xFF, 0xB4, 0x90)],
    "l_blue":   [(0x12, 0x1C, 0x4C), (0x1C, 0x46, 0x90), (0x2A, 0x7E, 0xD2), (0x5E, 0xBA, 0xF6), (0xB4, 0xEA, 0xFF)],
    "l_pink":   [(0x50, 0x10, 0x3E), (0x98, 0x22, 0x6A), (0xD6, 0x4A, 0x9A), (0xF6, 0x8C, 0xC6), (0xFF, 0xD0, 0xEA)],
    "l_orange": [(0x62, 0x1E, 0x20), (0xBC, 0x4C, 0x1A), (0xF0, 0x8C, 0x26), (0xFF, 0xC6, 0x5A), (0xFF, 0xEC, 0xAA)],
    "l_merc":   [(0x2A, 0x2C, 0x46), (0x56, 0x60, 0x84), (0x92, 0xA0, 0xBE), (0xCC, 0xD6, 0xE8), (0xF6, 0xFA, 0xFF)],
    "l_purple": [(0x28, 0x10, 0x48), (0x50, 0x22, 0x84), (0x84, 0x3E, 0xC0), (0xB6, 0x72, 0xEA), (0xE6, 0xC2, 0xFF)],
    "l_ice":    [(0x1C, 0x3A, 0x6A), (0x38, 0x74, 0xAE), (0x6A, 0xB2, 0xE4), (0xAA, 0xE0, 0xFA), (0xEA, 0xFA, 0xFF)],
    "l_honey":  [(0x5C, 0x24, 0x12), (0xA6, 0x50, 0x14), (0xE0, 0x8E, 0x1E), (0xFF, 0xC8, 0x4A), (0xFF, 0xEE, 0xA2)],
    "l_green":  [(0x14, 0x34, 0x2A), (0x20, 0x62, 0x34), (0x3A, 0x9A, 0x3C), (0x7C, 0xCC, 0x52), (0xC6, 0xF0, 0x86)],
    "l_ruby":   [(0x34, 0x04, 0x18), (0x76, 0x0C, 0x24), (0xBE, 0x18, 0x30), (0xEE, 0x46, 0x4A), (0xFF, 0x9E, 0x8C)],
    "l_fairy":  [(0x5A, 0x24, 0x5E), (0xA4, 0x4C, 0x9A), (0xE0, 0x86, 0xC8), (0xFA, 0xBE, 0xE6), (0xFF, 0xEC, 0xFA)],
    "l_royal":  [(0x10, 0x10, 0x44), (0x1C, 0x24, 0x86), (0x2E, 0x46, 0xC6), (0x5E, 0x82, 0xF0), (0xAA, 0xC8, 0xFF)],
    "l_emer":   [(0x06, 0x2C, 0x2A), (0x0C, 0x5C, 0x40), (0x18, 0x98, 0x56), (0x4C, 0xD0, 0x7A), (0xAA, 0xF4, 0xB6)],
    "l_void":   [(0x0C, 0x06, 0x14), (0x20, 0x10, 0x2C), (0x3C, 0x1C, 0x4A), (0x64, 0x2E, 0x72), (0xA0, 0x5A, 0xAC)],
    "l_sun":    [(0x6A, 0x2A, 0x10), (0xC0, 0x66, 0x10), (0xF2, 0xA8, 0x1C), (0xFF, 0xDC, 0x46), (0xFF, 0xFA, 0xB8)],
    "l_rose":   [(0x5C, 0x1A, 0x46), (0xAA, 0x36, 0x7C), (0xE6, 0x66, 0xAE), (0xFF, 0xA6, 0xD6), (0xFF, 0xE2, 0xF4)],
    "l_cosmos": [(0x16, 0x10, 0x3A), (0x32, 0x22, 0x6E), (0x5C, 0x3E, 0xA8), (0x9A, 0x74, 0xDA), (0xD8, 0xC4, 0xFF)],
    "l_phoenix": [(0x5A, 0x10, 0x18), (0xB0, 0x2C, 0x1C), (0xEE, 0x66, 0x22), (0xFF, 0xAE, 0x3E), (0xFF, 0xEA, 0x8E)],
    "l_opal":   [(0x3A, 0x3E, 0x6E), (0x6E, 0x8E, 0xC2), (0xA6, 0xD2, 0xE6), (0xDE, 0xF6, 0xEE), (0xFF, 0xFF, 0xFF)],
    "l_elixir": [(0x5A, 0x3A, 0x1A), (0xB4, 0x7E, 0x2A), (0xF2, 0xC6, 0x52), (0xFF, 0xEE, 0xA4), (0xFF, 0xFF, 0xF2)],
    "bronze":   [(0x3A, 0x1E, 0x16), (0x70, 0x3E, 0x22), (0xA8, 0x6A, 0x34), (0xD4, 0x9C, 0x58), (0xF4, 0xD0, 0x92)],
    "feather":  [(0x6A, 0x62, 0x8A), (0xA6, 0xA6, 0xCC), (0xDA, 0xDE, 0xF4), (0xFF, 0xFF, 0xFF)],
    "fpink":    [(0x84, 0x3E, 0x74), (0xC8, 0x72, 0xAE), (0xEE, 0xAE, 0xD6), (0xFF, 0xE4, 0xF4)],
    "fire":     [(0x8A, 0x1A, 0x1A), (0xDA, 0x44, 0x1C), (0xFF, 0x8C, 0x2A), (0xFF, 0xD2, 0x50), (0xFF, 0xF8, 0xC0)],
    "leaf":     [(0x14, 0x36, 0x2E), (0x1E, 0x64, 0x34), (0x34, 0x98, 0x3A), (0x74, 0xC8, 0x4C), (0xBE, 0xEC, 0x7E)],
    "pearl":    [(0x7A, 0x6A, 0x8A), (0xBE, 0xB2, 0xCC), (0xEA, 0xE2, 0xF2), (0xFF, 0xFF, 0xFF)],
    "obsid":    [(0x0E, 0x0A, 0x16), (0x22, 0x1A, 0x30), (0x3A, 0x30, 0x4E), (0x5C, 0x52, 0x74), (0x8E, 0x86, 0xA8)],
    "sapph":    [(0x0C, 0x12, 0x4A), (0x14, 0x2C, 0x96), (0x2C, 0x5C, 0xE0), (0x7C, 0xAA, 0xFF), (0xD8, 0xEA, 0xFF)],
    "emer_g":   [(0x04, 0x2A, 0x22), (0x08, 0x5E, 0x3A), (0x1A, 0xA4, 0x58), (0x6A, 0xE8, 0x8E), (0xD0, 0xFF, 0xD8)],
    "amethyst": [(0x2A, 0x0C, 0x4A), (0x58, 0x1E, 0x8E), (0x96, 0x46, 0xD2), (0xCE, 0x92, 0xFF), (0xF2, 0xE0, 0xFF)],
})


# ── tvary ──────────────────────────────────────────────────────────────────────────────────────────────────────────
def erode(m):
    e = m.copy()
    e[1:, :] &= m[:-1, :]; e[:-1, :] &= m[1:, :]; e[:, 1:] &= m[:, :-1]; e[:, :-1] &= m[:, 1:]
    return e


def body_round(ic, cx, cy, rx, ry, neck_w, neck_top):
    """Baňka s kulatým dnem a hrdlem."""
    m = ic.ellipse(cx, cy, rx, ry)
    m |= ic.rect(int(cx - neck_w / 2), neck_top, int(cx + neck_w / 2) - 1, int(cy))
    return m


def body_cone(ic, cx, top, bottom, half_bot, neck_w):
    """Erlenmeyerova baňka (kužel)."""
    nb = top + 5
    pts = [(cx - neck_w / 2, top), (cx + neck_w / 2, top), (cx + neck_w / 2, nb), (cx + half_bot, bottom - 1.5),
           (cx + half_bot - 1.5, bottom), (cx - half_bot + 1.5, bottom), (cx - half_bot, bottom - 1.5), (cx - neck_w / 2, nb)]
    return ic.poly(pts)


def body_heart(ic, cx, cy, s, neck_w, neck_top, sy=None):
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32) + 0.5
    x = (xx - cx) / s; y = -(yy - cy) / (sy or s)
    m = (x * x + y * y - 1) ** 3 - x * x * y ** 3 <= 0
    m |= ic.rect(int(cx - neck_w / 2), neck_top, int(cx + neck_w / 2) - 1, int(cy - s * 0.6))
    return m


def body_diamond(ic, cx, top, mid, bottom, half, neck_w):
    pts = [(cx - neck_w / 2, top), (cx + neck_w / 2, top), (cx + neck_w / 2, top + 3), (cx + half, mid),
           (cx + 1, bottom), (cx - 1, bottom), (cx - half, mid), (cx - neck_w / 2, top + 3)]
    return ic.poly(pts)


def body_tear(ic, cx, cy, r, top, neck_w):
    m = ic.ellipse(cx, cy, r, r)
    m |= ic.poly([(cx - neck_w / 2, top), (cx + neck_w / 2, top), (cx + r * 0.95, cy - 1), (cx - r * 0.95, cy - 1)])
    return m


# ── sklo a tekutina ────────────────────────────────────────────────────────────────────────────────────────────────
def glass(ic, m, liquid, level, bubbles=(), shine=True):
    """Prázdné nitro, tekutina pod hladinou [level], skleněná stěna a odlesk."""
    ic.part(m, "glass_in", "dome", ambient=0.35)
    inner = erode(m)
    yy = np.mgrid[0:H, 0:W][0]
    liq = inner & (yy >= level)
    ic.part(liq, liquid, "dome", ambient=0.30)
    rows = np.nonzero(liq.any(1))[0]
    if len(rows):                                   # hladina: světlejší řádek s jiskrou
        y0 = rows.min()
        for x in np.nonzero(liq[y0])[0]: ic.shade_px(x, y0, +1)
    for (x, y) in bubbles:
        if liq[y, x]: ic.shade_px(x, y, +2)
    ring = m & ~inner
    ic.part(ring, "glass", "dome", ambient=0.45)
    if shine:                                       # odlesk: svislá čárka vlevo nahoře a tečka
        cols = np.nonzero(inner.any(0))[0]; rws = np.nonzero(inner.any(1))[0]
        x = cols.min() + 1; y0 = rws.min() + (rws.max() - rws.min()) // 4
        for y in range(y0, y0 + max(2, (rws.max() - rws.min()) // 3)):
            if inner[y, x]: ic.px(x, y, R["glass"][4])
        if inner[y0 - 1, x + 1] if y0 >= 1 else False: ic.px(x + 1, y0 - 1, R["glass"][3])
    return liq


def cork(ic, cx, w, top, h, rmp="cork"):
    x0 = int(cx - w / 2)
    m = ic.rect(x0, top, x0 + w - 1, top + h - 1)
    ic.part(m, rmp, "vtube", ambient=0.35)


def collar(ic, cx, w, y, h=2, rmp="gold"):
    x0 = int(cx - w / 2)
    ic.part(ic.rect(x0, y, x0 + w - 1, y + h - 1), rmp, "htube", ambient=0.35)


def gem(ic, cx, cy, rx, ry, rmp):
    m = ic.ellipse(cx, cy, rx, ry); ic.part(m, rmp, "dome", ambient=0.3)
    ic.px(int(cx - rx / 2), int(cy - ry / 2), (0xFF, 0xFF, 0xFF))


def star4(ic, cx, cy, r, rmp, inner=0.35):
    pts = []
    import math
    for k in range(8):
        a = -math.pi / 2 + k * math.pi / 4
        rr = r if k % 2 == 0 else r * inner
        pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
    ic.part(ic.poly(pts), rmp, "dome", ambient=0.4)


def wing(ic, cx, cy, side, size, rmp):
    """Křídlo ze tří per (side −1 vlevo, +1 vpravo)."""
    for k, (dx, dy, ln) in enumerate(((0.0, 0.0, 1.0), (0.2, 0.32, 0.82), (0.35, 0.62, 0.62))):
        x0 = cx + side * dx * size; y0 = cy + dy * size
        x1 = x0 + side * ln * size; y1 = y0 - ln * size * 0.55
        pts = [(x0, y0 - 1), (x1, y1), (x1 - side * 1.2, y1 + 2.2), (x0, y0 + 1.8)]
        ic.part(ic.poly(pts), rmp, "flat", ambient=0.55 - 0.12 * k)


def bow(ic, cx, cy, rmp, s=1.0):
    ic.part(ic.poly([(cx, cy), (cx - 5 * s, cy - 3 * s), (cx - 5 * s, cy + 3 * s)]), rmp, "flat", ambient=0.5)
    ic.part(ic.poly([(cx, cy), (cx + 5 * s, cy - 3 * s), (cx + 5 * s, cy + 3 * s)]), rmp, "flat", ambient=0.35)
    ic.part(ic.poly([(cx - 1, cy), (cx - 3 * s, cy + 6 * s), (cx - 1.5 * s, cy + 6.5 * s), (cx, cy + 1)]), rmp, "flat", ambient=0.3)
    ic.part(ic.poly([(cx + 1, cy), (cx + 3 * s, cy + 6 * s), (cx + 1.5 * s, cy + 6.5 * s), (cx, cy + 1)]), rmp, "flat", ambient=0.25)
    ic.part(ic.ellipse(cx, cy, 1.6, 1.6), rmp, "dome", ambient=0.5)


def leaf(ic, x0, y0, x1, y1, w=2.6):
    ic.part(ic.line(x0, y0, x1, y1, w), "leaf", "tube", axis=(x0, y0, x1, y1), ambient=0.4)


def crown(ic, cx, top, w, rmp="gold", gemr="l_ruby"):
    x0 = cx - w / 2; x1 = cx + w / 2
    pts = [(x0, top + 5), (x0, top + 1), (x0 + w * 0.25, top + 3), (cx, top), (x1 - w * 0.25, top + 3), (x1, top + 1), (x1, top + 5)]
    ic.part(ic.poly(pts), rmp, "flat", ambient=0.45)
    ic.part(ic.rect(int(x0), top + 4, int(x1) - 1, top + 5), rmp, "htube", ambient=0.4)
    ic.px(int(cx), top + 3, R[gemr][3]); ic.px(int(cx) - 1, top + 3, R[gemr][2])


def cage(ic, m, rmp="gold", cols=(), rows=()):
    """Filigránová klec přes baňku: svislé a vodorovné pruty jen na baňce."""
    for x in cols:
        mm = m & ic.rect(x, 0, x, H - 1)
        if mm.any(): ic.part(mm, rmp, "flat", ambient=0.5)
    for y in rows:
        mm = m & ic.rect(0, y, W - 1, y)
        if mm.any(): ic.part(mm, rmp, "flat", ambient=0.55)


def finish(ic, sparkles=(), aura=None):
    """Obrys + jiskry kolem lahvičky (jen do průhledných míst) + záře vyšších tierů."""
    out = ic.finish()
    if aura is not None:
        col, rad = aura
        a = out[:, :, 3] > 0
        from scipy.ndimage import binary_dilation
        near = binary_dilation(a, iterations=1)
        ring = binary_dilation(a, iterations=rad + 1) & ~near
        yy, xx = np.mgrid[0:H, 0:W]
        sel = ring & ((xx + yy) % 2 == 0)
        out[sel, :3] = col; out[sel, 3] = 255
    for (x, y, c, big) in sparkles:
        pts = [(x, y)] + ([(x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)] if big else [])
        for k, (px, py) in enumerate(pts):
            if 0 <= px < W and 0 <= py < H and out[py, px, 3] == 0:
                out[py, px, :3] = c if k == 0 else tuple(int(v * 0.75) for v in c); out[py, px, 3] = 255
    return out


WHITE = (0xFF, 0xFF, 0xF2)
GOLDS = (0xFF, 0xE0, 0x6A)


# ── 20 tierů ───────────────────────────────────────────────────────────────────────────────────────────────────────
def t1():   # zkumavka se zátkou
    ic = Icon(W, H)
    m = ic.rect(9, 12, 14, 27) | ic.ellipse(11.97, 27.5, 3.0, 2.6)
    glass(ic, m, "l_red", 19, bubbles=[(11, 24), (12, 21)])
    cork(ic, 12, 4, 9, 4)
    return finish(ic)


def t2():   # malá kulatá lahvička, provázek
    ic = Icon(W, H)
    m = body_round(ic, 12, 23, 5.2, 5.0, 4, 13)
    glass(ic, m, "l_blue", 21, bubbles=[(10, 25), (13, 23)])
    cork(ic, 12, 4, 10, 4)
    collar(ic, 12, 6, 14, 1, "linen")
    return finish(ic)


def t3():   # baňka s kulatým dnem, štítek
    ic = Icon(W, H)
    m = body_round(ic, 12, 22, 6.6, 6.4, 4, 11)
    glass(ic, m, "l_pink", 19, bubbles=[(9, 24), (14, 21), (12, 26)])
    ic.part(ic.rect(9, 21, 14, 24), "linen", "flat", ambient=0.6)
    for x in (10, 11, 13): ic.shade_px(x, 22, -2)
    cork(ic, 12, 5, 8, 4)
    return finish(ic)


def t4():   # Erlenmeyer s měděným hrdlem
    ic = Icon(W, H)
    m = body_cone(ic, 12, 9, 28, 8, 5)
    glass(ic, m, "l_orange", 19, bubbles=[(9, 25), (14, 22), (12, 26)])
    collar(ic, 12, 7, 9, 2, "copper")
    cork(ic, 12, 5, 6, 3)
    return finish(ic)


def t5():   # rtuť: stříbrná čepička a řetízek
    ic = Icon(W, H)
    m = body_round(ic, 12, 21, 7.0, 7.2, 5, 9)
    glass(ic, m, "l_merc", 17, bubbles=[(9, 22), (14, 19)])
    collar(ic, 12, 7, 9, 2, "silver")
    ic.part(ic.ellipse(12, 7.5, 3.4, 2.4), "silver", "dome")
    ic.part(ic.ellipse(12, 4.8, 1.3, 1.3), "silver", "dome")
    import math
    for k in range(13):                                    # řetízek: oblouk přes baňku, články střídavě světlé
        t = k / 12; x = 6.5 + 11 * t; y = 13 + 7 * math.sin(math.pi * t)
        ic.px(int(round(x)), int(round(y)), R["silver"][4 if k % 2 else 2])
    gem(ic, 12, 20.5, 1.3, 1.5, "l_blue")
    return finish(ic)


def t6():   # fialový lektvar s bronzovým límcem, voskovou pečetí a střapcem
    ic = Icon(W, H)
    m = body_round(ic, 12, 21, 7.6, 7.6, 5, 8)
    glass(ic, m, "l_purple", 16, bubbles=[(9, 23), (14, 19), (11, 26), (15, 24)])
    collar(ic, 12, 8, 9, 2, "bronze")
    cork(ic, 12, 5, 5, 4, "bronze")
    ic.part(ic.ellipse(12, 5.0, 3.2, 1.6), "wax", "dome")
    ic.part(ic.line(15, 10, 18, 14, 1.2), "l_orange", "flat", ambient=0.6)
    ic.part(ic.poly([(17, 14), (19.5, 14), (20.5, 19), (16, 19)]), "l_orange", "vtube", ambient=0.4)
    for x in (17, 19): ic.shade_px(x, 18, -1)
    ic.part(ic.rect(17, 14, 19, 14), "gold", "htube")
    return finish(ic, sparkles=[(3, 8, WHITE, False)])


def t7():   # ledový: krystalky mrazu, stříbrná hvězdná zátka
    ic = Icon(W, H)
    m = body_tear(ic, 12, 21, 7.6, 8, 5)
    glass(ic, m, "l_ice", 15, bubbles=[(9, 22), (14, 18), (12, 26)])
    for (x0, y0, x1, y1) in ((5, 26, 8, 22), (19, 25, 16, 21), (7, 17, 9, 19)):
        ic.part(ic.line(x0, y0, x1, y1, 1.2), "white", "flat", ambient=1.0)
    collar(ic, 12, 7, 8, 2, "silver")
    star4(ic, 12, 4.5, 3.6, "silver")
    return finish(ic, sparkles=[(3, 12, (0xD8, 0xF4, 0xFF), False), (21, 9, (0xD8, 0xF4, 0xFF), True)])


def t8():   # medové srdce s mašlí
    ic = Icon(W, H)
    m = body_round(ic, 12, 21, 7.8, 7.6, 4, 9)
    glass(ic, m, "l_honey", 16, bubbles=[(8, 19), (16, 21), (9, 26)])
    hm = body_heart(ic, 12, 22.2, 3.3, 0, 40, sy=3.6)                # růžové srdíčko na skle
    ic.part(hm, "l_rose", "dome", ambient=0.4)
    ic.px(10, 21, (0xFF, 0xF0, 0xF8))
    cork(ic, 12, 4, 4, 4, "gold")
    ic.part(ic.ellipse(12, 3.6, 2.4, 1.2), "gold", "dome")
    bow(ic, 12, 8.6, "l_rose", 0.6)
    return finish(ic, sparkles=[(3, 6, GOLDS, False), (21, 26, GOLDS, False)])


def t9():   # zelená s listovým límcem a květem jako zátkou
    ic = Icon(W, H)
    m = body_round(ic, 12, 21, 7.8, 7.8, 5, 8)
    glass(ic, m, "l_green", 15, bubbles=[(9, 22), (15, 18), (12, 26), (16, 24)])
    leaf(ic, 11, 10, 4, 7); leaf(ic, 13, 10, 20, 7); leaf(ic, 11, 11, 5, 14, 2.2); leaf(ic, 13, 11, 19, 14, 2.2)
    for k in range(5):
        import math
        a = k * 2 * math.pi / 5 - math.pi / 2
        ic.part(ic.ellipse(12 + 2.4 * math.cos(a), 5 + 2.4 * math.sin(a), 1.7, 1.7), "l_pink", "dome", ambient=0.45)
    ic.part(ic.ellipse(12, 5, 1.4, 1.4), "yellow", "dome")
    leaf(ic, 5, 28, 8, 24, 2.0)
    return finish(ic, sparkles=[(2, 20, (0xC6, 0xF0, 0x86), False), (22, 4, WHITE, True)])


def t10():  # rubínová ve zlaté filigránové kleci, drahokam v zátce
    ic = Icon(W, H)
    m = body_round(ic, 12, 21, 8.2, 8.2, 5, 8)
    glass(ic, m, "l_ruby", 15, bubbles=[(9, 22), (14, 18), (12, 26), (16, 23)])
    cage(ic, m, "gold", cols=(8, 12, 16), rows=(16, 24))
    collar(ic, 12, 9, 8, 2, "gold")
    ic.part(ic.rect(10, 5, 13, 7), "gold", "vtube")
    gem(ic, 12, 3.6, 2.2, 2.2, "l_ruby")
    return finish(ic, sparkles=[(2, 10, GOLDS, True), (21, 27, GOLDS, False)])


def t11():  # vílí: perleťová zátka a malá křídla
    ic = Icon(W, H)
    m = body_tear(ic, 12, 21, 7.2, 8, 5)
    glass(ic, m, "l_fairy", 14, bubbles=[(9, 22), (14, 18), (12, 26), (15, 24)])
    wing(ic, 6, 18, -1, 6, "fpink"); wing(ic, 18, 18, +1, 6, "fpink")
    collar(ic, 12, 7, 8, 2, "pearl")
    ic.part(ic.ellipse(12, 5.0, 2.6, 2.6), "pearl", "dome")
    ic.px(11, 4, WHITE)
    return finish(ic, sparkles=[(2, 6, (0xFF, 0xD0, 0xF0), True), (22, 28, (0xFF, 0xD0, 0xF0), False), (20, 5, WHITE, False)])


def t12():  # královská: korunka jako zátka, zlatý pás se safírem
    ic = Icon(W, H)
    m = body_round(ic, 12, 21, 8.6, 8.4, 5, 9)
    glass(ic, m, "l_royal", 14, bubbles=[(8, 22), (15, 17), (12, 26), (16, 24)])
    cage(ic, m, "gold", rows=(19, 20))
    gem(ic, 12, 19.5, 1.8, 1.8, "sapph")
    collar(ic, 12, 9, 9, 2, "gold")
    crown(ic, 12, 2, 11)
    ic.part(ic.rect(10, 7, 13, 8), "gold", "htube")
    return finish(ic, sparkles=[(2, 4, GOLDS, True), (21, 13, WHITE, False), (3, 28, GOLDS, False)])


def t13():  # smaragdová hvězda: hvězdný drahokam na skle, zlaté hrdlo
    ic = Icon(W, H)
    m = body_diamond(ic, 12, 8, 19, 30, 10, 5)
    glass(ic, m, "l_emer", 14, bubbles=[(8, 19), (15, 22), (12, 26)])
    star4(ic, 12, 20, 5.4, "l_red", 0.32)
    ic.px(11, 18, WHITE)
    collar(ic, 12, 9, 8, 2, "gold")
    star4(ic, 12, 4.2, 3.8, "gold")
    leaf(ic, 8, 9, 2, 6, 2.4); leaf(ic, 16, 9, 22, 6, 2.4)
    return finish(ic, sparkles=[(2, 14, (0xAA, 0xF4, 0xB6), True), (21, 26, GOLDS, False), (20, 2, WHITE, False)])


def t14():  # obsidiánová s rudým okem a stříbrnými stuhami
    ic = Icon(W, H)
    m = body_round(ic, 12, 21, 8.6, 8.6, 5, 9)
    glass(ic, m, "l_void", 13, bubbles=[(9, 24), (15, 18)])
    ic.part(ic.ellipse(12, 21, 3.6, 2.4), "pearl", "dome", ambient=0.6)
    gem(ic, 12, 21, 1.6, 1.8, "l_ruby")
    cage(ic, m, "silver", cols=(6, 18), rows=(14, 28))
    for s in (-1, 1):                                       # stříbrné trny na ramenou
        ic.part(ic.poly([(12 + s * 6, 14), (12 + s * 10.5, 9), (12 + s * 8, 15.5)]), "silver", "flat", ambient=0.5)
    collar(ic, 12, 9, 9, 2, "silver")
    ic.part(ic.poly([(12, 1), (15, 5), (12, 8), (9, 5)]), "obsid", "flat", ambient=0.5)
    ic.px(11, 4, R["amethyst"][3])
    return finish(ic, sparkles=[(2, 7, (0xC0, 0x80, 0xFF), True), (21, 20, (0xFF, 0x60, 0x60), False)], aura=((0x3A, 0x1A, 0x52), 1))


def t15():  # sluneční: zlatá ozdobná baňka se safírem a paprsky
    ic = Icon(W, H)
    m = body_round(ic, 12, 21, 8.8, 8.6, 5, 9)
    glass(ic, m, "l_sun", 13, bubbles=[(8, 22), (15, 17), (12, 27), (16, 24)])
    cage(ic, m, "gold", cols=(7, 17), rows=(15, 27))
    ic.part(ic.ellipse(12, 21, 3.4, 3.4), "gold", "dome")
    gem(ic, 12, 21, 1.9, 1.9, "sapph")
    collar(ic, 12, 9, 9, 2, "gold")
    import math
    star4(ic, 12, 4.6, 4.6, "gold", 0.3)
    ic.part(ic.ellipse(12, 4.6, 2.4, 2.4), "gold", "dome", ambient=0.5)
    gem(ic, 12, 4.6, 1.5, 1.5, "l_ruby")
    leaf(ic, 5, 29, 2, 25, 2.2); leaf(ic, 19, 29, 22, 25, 2.2)
    return finish(ic, sparkles=[(1, 12, GOLDS, True), (22, 16, GOLDS, True)], aura=((0x6A, 0x46, 0x10), 1))


def t16():  # růžový krystal s perlami a velkými křídly
    ic = Icon(W, H)
    m = body_diamond(ic, 12, 8, 19, 30, 8, 5)
    glass(ic, m, "l_rose", 13, bubbles=[(10, 19), (14, 22), (12, 26)])
    wing(ic, 6, 17, -1, 7, "fpink"); wing(ic, 18, 17, +1, 7, "fpink")
    for (x, y) in ((8, 13), (16, 13), (6, 19), (18, 19), (9, 25), (15, 25)):
        if m[y, x]: ic.part(ic.ellipse(x + 0.5, y + 0.5, 1.0, 1.0), "pearl", "dome")
    collar(ic, 12, 7, 8, 2, "pearl")
    ic.part(ic.ellipse(12, 4.4, 2.8, 3.2), "l_rose", "dome", ambient=0.45)
    ic.px(11, 3, WHITE)
    return finish(ic, sparkles=[(2, 4, (0xFF, 0xD6, 0xEE), True), (22, 29, WHITE, False), (20, 3, WHITE, False)], aura=((0x6A, 0x2A, 0x5A), 1))


def t17():  # kosmická: galaxie v lahvi, stříbrný srpek měsíce
    ic = Icon(W, H)
    m = body_round(ic, 12, 21, 9.0, 8.8, 5, 9)
    liq = glass(ic, m, "l_cosmos", 13)
    import random
    rnd = random.Random(17)
    for _ in range(9):
        ys, xs = np.nonzero(liq); i = rnd.randrange(len(xs))
        ic.px(xs[i], ys[i], (0xFF, 0xF6, 0xD8) if rnd.random() < 0.6 else (0xA8, 0xE0, 0xFF))
    ic.part(ic.line(6, 24, 18, 18, 1.3), "l_rose", "flat", ambient=0.5)
    collar(ic, 12, 9, 9, 2, "silver")
    moon = ic.ellipse(12, 4.6, 3.8, 3.8) & ~ic.ellipse(14, 3.6, 3.2, 3.2)
    ic.part(moon, "silver", "dome", ambient=0.5)
    ic.part(ic.rect(11, 7, 12, 8), "silver", "vtube")
    return finish(ic, sparkles=[(2, 9, (0xD8, 0xC4, 0xFF), True), (21, 11, WHITE, False), (2, 27, (0xA8, 0xE0, 0xFF), False), (21, 29, (0xD8, 0xC4, 0xFF), True)],
                  aura=((0x2A, 0x20, 0x5C), 1))


def t18():  # fénix: plamenná křídla a ohnivé pírko
    ic = Icon(W, H)
    m = body_tear(ic, 12, 21, 8.2, 8, 5)
    glass(ic, m, "l_phoenix", 13, bubbles=[(9, 22), (15, 18), (12, 27), (16, 24), (8, 26)])
    wing(ic, 5, 19, -1, 7, "fire"); wing(ic, 19, 19, +1, 7, "fire")
    collar(ic, 12, 9, 8, 2, "gold")
    ic.part(ic.poly([(12, 0), (15, 4), (13.5, 7.5), (10.5, 7.5), (9, 4)]), "fire", "dome", ambient=0.5)
    ic.part(ic.poly([(12, 3), (13.5, 5.5), (12, 7.5), (10.5, 5.5)]), "yellow", "dome", ambient=0.7)
    return finish(ic, sparkles=[(2, 6, (0xFF, 0xB0, 0x40), True), (22, 8, (0xFF, 0xE0, 0x80), False), (1, 29, (0xFF, 0x80, 0x30), False)],
                  aura=((0x6A, 0x20, 0x12), 1))


def t19():  # opálová na zlatém podstavci, tři drahokamy
    ic = Icon(W, H)
    m = body_round(ic, 12, 19, 8.6, 8.2, 5, 7)
    glass(ic, m, "l_opal", 12, bubbles=[(9, 20), (15, 16), (12, 24)])
    for y, rmp in ((16, "l_pink"), (20, "l_ice"), (23, "l_green")):
        row = erode(erode(m)) & ic.rect(0, y, W - 1, y)
        if row.any(): ic.part(row, rmp, "flat", ambient=0.8)
    cage(ic, m, "gold", cols=(12,), rows=(19,))
    for (x, rmp) in ((7.5, "l_ruby"), (12, "sapph"), (16.5, "emer_g")):
        gem(ic, x, 19.5, 1.5, 1.6, rmp)
    ic.part(ic.poly([(6, 31), (18, 31), (15, 27), (9, 27)]), "gold", "flat", ambient=0.45)
    ic.part(ic.rect(9, 26, 14, 27), "gold", "htube")
    collar(ic, 12, 9, 7, 2, "gold")
    crown(ic, 12, 1, 9, "gold", "amethyst")
    return finish(ic, sparkles=[(2, 5, WHITE, True), (21, 5, (0xA8, 0xE0, 0xFF), True), (2, 22, (0xFF, 0xD0, 0xF0), False), (21, 24, GOLDS, False)],
                  aura=((0x4A, 0x4A, 0x7A), 1))


def t20():  # Elixír mudrců: zlatobílý relikviář, křídla, koruna, svatozář
    ic = Icon(W, H)
    import math
    m = body_round(ic, 12, 21, 8.0, 8.0, 5, 10)
    liq = glass(ic, m, "l_elixir", 13, bubbles=[(9, 22), (14, 18), (12, 26), (16, 24), (8, 18)])
    for k, rmp in enumerate(("l_red", "l_orange", "l_green", "l_blue", "l_purple")):   # duha v hladině
        x = 8 + k * 2
        for y in range(14, 16):
            if liq[y, x]: ic.px(x, y, R[rmp][3])
    wing(ic, 5, 18, -1, 7, "feather"); wing(ic, 19, 18, +1, 7, "feather")
    cage(ic, m, "gold", cols=(8, 16), rows=(17, 25))
    ic.part(ic.ellipse(12, 21, 3.2, 3.6), "gold", "dome")
    gem(ic, 12, 21, 2.0, 2.4, "sapph")
    collar(ic, 12, 9, 10, 2, "gold")
    ic.part(ic.rect(10, 7, 13, 9), "gold", "vtube")
    star4(ic, 12, 4.4, 4.6, "yellow", 0.3)
    gem(ic, 12, 4.4, 1.6, 1.6, "l_ruby")
    ic.part(ic.poly([(7, 31), (17, 31), (14, 28), (10, 28)]), "gold", "flat", ambient=0.5)
    return finish(ic, sparkles=[(1, 3, WHITE, True), (22, 2, GOLDS, True), (1, 28, GOLDS, True), (22, 28, WHITE, True), (12, 0, WHITE, False)],
                  aura=((0x7A, 0x5A, 0x1A), 1))


TIERS = [t1, t2, t3, t4, t5, t6, t7, t8, t9, t10, t11, t12, t13, t14, t15, t16, t17, t18, t19, t20]
NAMES = ["Zkumavka", "Modrá kapka", "Růžová baňka", "Oranžový var", "Rtuťová lahvička", "Fialová pečeť", "Mrazivý slzák",
         "Medové srdce", "Bylinná esence", "Rubínová klec", "Vílí slza", "Královská modř", "Smaragdová hvězda", "Obsidiánové oko",
         "Sluneční relikvie", "Růžový krystal", "Kosmický prach", "Fénixův oheň", "Opálový trůn", "Elixír mudrců"]
