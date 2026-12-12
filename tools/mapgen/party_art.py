"""
Grafika týdenní výzvy party (docs/adr/0173). Pixel art ×1 do drawable-nodpi, v aplikaci zvětšené bez vyhlazení.
  party_icons.png   20 × 20 v řádku (pořadí ICONS): kategorie bodů + přesýpací hodiny, parta, já
  party_chests.png  44 × 44, řádky = dřevo / bronz / stříbro / zlato, sloupce = zavřená / otevřená
  party_vault.png   160 × 128 klenotnice (32 řádků zdi nahoře + 96) (pozadí obrazovky), pochodně se dokreslují v aplikaci
  party_torch.png   4 snímky 8 × 12 plamene pochodně
Styl i stínování z forge_icons (světlo vlevo nahoře, rampy, barevný obrys).

    python3 tools/mapgen/party_art.py
"""
import math
import os

import numpy as np
from PIL import Image

import forge_icons as fi
from forge_icons import (Icon, ramp, poly, ell, rect, union, flame_into, boot, moon, heart,
                         WOOD, IRON, GOLD, SILVER, BRASS, RED, WHITE, PAPER, NIGHT, FIRE, LEATHER)

TOP = 32              # zeď navíc nad klenotnicí (= PartyStage.TOP)
TORCH_X = (24, 136)   # = PartyStage.TORCH_X
OUT = os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "res", "drawable-nodpi")

WATER = ramp(0x0E1A3A, 0x1E3A70, 0x2E62A8, 0x4A92D8, 0x86C4F0, 0xE0F6FF)
MEAT = ramp(0x3A1410, 0x6E2618, 0xA4402A, 0xC8663A, 0xE69A5E, 0xFFD8A8)
BONE = ramp(0x5A4E44, 0x8E8274, 0xBAB0A0, 0xDCD4C4, 0xF2EEE4, 0xFFFFFF)
SUN = ramp(0x6A2A10, 0xB85A18, 0xF0961E, 0xFFC23A, 0xFFE47A, 0xFFFBD8)
HILL = ramp(0x10241A, 0x1E4028, 0x2E5E34, 0x4A8040, 0x74A858, 0xB0D488)
SKIN = ramp(0x3A2018, 0x6E4230, 0xA46A4A, 0xCC946A, 0xEABC8E, 0xFFE6C4)
CLOTH_A = ramp(0x1A1A3A, 0x2E3268, 0x45509A, 0x6474C4, 0x96A4E6, 0xDCE4FF)
CLOTH_B = ramp(0x2A1418, 0x5A2026, 0x8E3034, 0xBC4C44, 0xE07E66, 0xFFC8B0)
BRONZE = ramp(0x2A1408, 0x5A2E14, 0x8E4E22, 0xC07634, 0xE0A260, 0xFFDCA8)
DARKIRON = ramp(0x101014, 0x22222A, 0x3A3A44, 0x585A66, 0x80848E, 0xB8BCC4)
OAK = ramp(0x1E100C, 0x3E2214, 0x63391E, 0x8A5428, 0xB27A3E, 0xD8A866)
REDWOOD = ramp(0x1E0A0C, 0x421416, 0x6A2420, 0x94382A, 0xBC5A3A, 0xE08E5E)


# ── ikony 20 × 20 ───────────────────────────────────────────────────────────
def flame():
    i = Icon()
    outer = [(10, 19.5), (5, 18.5), (2.5, 15), (2.5, 11), (4.5, 7), (5.5, 9.5), (7.5, 4), (10, 0.5), (11, 5),
             (13.5, 3), (13.5, 7.5), (16, 6), (17.5, 10.5), (17.5, 15), (15, 18.5)]
    i.fill(i.mask(poly(outer)), FIRE, bias=0.05)
    inner = [(10, 19), (7, 18), (5.6, 15.2), (6.4, 12), (8.4, 9.6), (9.4, 12), (11.2, 8), (13.6, 11.4), (14.4, 15), (13, 18)]
    i.fill(i.mask(poly(inner)), ramp(0xFF9A2A, 0xFFC040, 0xFFE070, 0xFFF4B0, 0xFFFFF0), bias=0.25)
    return i.done()


def drumstick():
    i = Icon()
    i.fill(i.mask(union(rect(3.5, 13, 8, 15.5))), BONE)                                       # kost
    i.fill(i.mask(union(ell(0.5, 13.5, 4.5, 17.5), ell(2.5, 15.5, 6.5, 19.5))), BONE, bias=0.1)
    i.fill(i.mask(poly([(6, 12.5), (6.5, 8), (9.5, 3.5), (14, 1.5), (18, 3), (19.2, 7), (17.5, 11.5), (13, 14), (8.5, 15)])), MEAT)
    for (x, y) in ((11, 5), (14, 4), (12, 9), (16, 8)):
        i.px(x, y, 0xFFD8A8)                                                                   # kůrčička
    return i.done()


def dumbbell():
    i = Icon()
    i.fill(i.mask(rect(5, 8.6, 15, 11.4)), SILVER, bias=0.1)                                  # gryf
    for x0 in (1.5, 14.5):
        i.fill(i.mask(rect(x0, 3, x0 + 4, 17)), DARKIRON)                                     # kotouče
    for x0 in (0.2, 18.4):
        i.fill(i.mask(rect(x0, 6, x0 + 1.6, 14)), DARKIRON, bias=-0.1)
    return i.done()


def pulse_heart():
    i = Icon()
    m = i.mask(union(ell(1, 2, 10.6, 11.6), ell(9.4, 2, 19, 11.6), poly([(1.6, 8.6), (18.4, 8.6), (10, 18.8)])))
    i.fill(m, RED)
    line = [(2, 10), (3, 10), (4, 10), (5, 10), (6, 9), (7, 7), (8, 10), (9, 13), (10, 10), (11, 6), (12, 10), (13, 10), (14, 10), (15, 10), (16, 10), (17, 10)]
    for (x, y) in line:
        i.px(x, y + 1, 0x5A0E18)
    for (x, y) in line:
        i.px(x, y, 0xFFF4EC)
    return i.done()


def drop():
    i = Icon()
    m = i.mask(union(ell(3.5, 7, 16.5, 19.5), poly([(4.2, 11), (10, 0.5), (15.8, 11)])))
    i.fill(m, WATER, bias=0.05)
    for (x, y) in ((7, 10), (6, 11), (6, 12), (7, 9)):
        i.px(x, y, 0xE0F6FF)
    return i.done()


def sunrise():
    i = Icon()
    for k in range(7):                                                                          # paprsky
        a = math.pi * (k + 0.5) / 7
        for r in (8.5, 9.5):
            i.px(int(round(10 - math.cos(a) * r)), int(round(13 - math.sin(a) * r)), 0xFFC23A)
    i.fill(i.mask(ell(3.5, 6.5, 16.5, 19.5)) & i.mask(rect(0, 0, 20, 13.4)), SUN, bias=0.15)
    i.fill(i.mask(poly([(0, 14), (6, 12.5), (11, 13.5), (15, 12.6), (20, 13.5), (20, 19.5), (0, 19.5)])), HILL)
    return i.done()


def sleep():
    i = Icon()
    m = i.mask(ell(1, 5, 15, 19)) & ~i.mask(ell(6, 2.5, 19, 15))
    i.fill(m, NIGHT, bias=0.15)
    z = [(12, 1), (13, 1), (14, 1), (15, 1), (14, 2), (13, 3), (12, 4), (13, 4), (14, 4), (15, 4),
         (16, 7), (17, 7), (18, 7), (17, 8), (16, 9), (17, 9), (18, 9)]
    for (x, y) in z:
        i.px(x, y, 0xFFF4B8)
    return i.done()


def hourglass():
    i = Icon()
    glass = ramp(0x2A3A4A, 0x4A6478, 0x7A98A8, 0xB4CCD4, 0xDCEAEE, 0xFFFFFF)
    i.fill(i.mask(poly([(5, 3), (15, 3), (14, 6), (11, 10), (14, 14), (15, 17), (5, 17), (6, 14), (9, 10), (6, 6)])), glass, mode="const", bias=0.1, spec=False)
    i.fill(i.mask(poly([(6.5, 6), (13.5, 6), (10.8, 9.6), (9.2, 9.6)])), SUN, spec=False)       # písek nahoře
    i.fill(i.mask(poly([(10, 12.5), (13.6, 16.6), (6.4, 16.6)])), SUN, spec=False)             # hromádka dole
    i.px(10, 10, 0xFFC23A); i.px(10, 11, 0xFFC23A)
    i.fill(i.mask(rect(3, 0.5, 17, 3)), OAK, mode="flat")
    i.fill(i.mask(rect(3, 17, 17, 19.5)), OAK, mode="flat", bias=-0.1)
    i.fill(i.mask(rect(3.2, 3, 4.6, 17)), OAK, bias=-0.05)
    i.fill(i.mask(rect(15.4, 3, 16.8, 17)), OAK, bias=-0.15)
    return i.done()


def team():
    i = Icon()
    i.fill(i.mask(poly([(9, 19.5), (9.5, 14), (12.5, 11.5), (16.5, 11.5), (19.5, 14), (19.8, 19.5)])), CLOTH_B, bias=-0.05)
    i.fill(i.mask(ell(11, 4, 18, 11)), SKIN, bias=-0.05)
    i.fill(i.mask(poly([(0.2, 19.5), (0.6, 14), (3.5, 11), (8.5, 11), (11.5, 14), (12, 19.5)])), CLOTH_A)
    i.fill(i.mask(ell(2.5, 2.5, 9.5, 10)), SKIN)
    return i.done()


def star():
    i = Icon()
    pts = []
    for k in range(10):
        a = -math.pi / 2 + k * math.pi / 5
        r = 9.6 if k % 2 == 0 else 4.2
        pts.append((10 + math.cos(a) * r, 10.6 + math.sin(a) * r))
    i.fill(i.mask(poly(pts)), GOLD, bias=0.1)
    return i.done()


ICONS = [
    ("energy", flame), ("protein", drumstick), ("strength", dumbbell), ("cardio", pulse_heart),
    ("steps", boot), ("water", drop), ("ritual", sunrise), ("sleep", sleep),
    ("time", hourglass), ("team", team), ("me", star),
]


# ── truhla 44 × 40 ─────────────────────────────────────────────────────────
TIERS = [  # (dřevo, kování, zámek)
    (OAK, DARKIRON, DARKIRON),
    (OAK, BRONZE, BRONZE),
    (REDWOOD, SILVER, SILVER),
    (REDWOOD, GOLD, GOLD),
]


def chest(tier, opened):
    fi.N = 44
    wood, band, lock = TIERS[tier]
    i = Icon()
    # tělo
    i.fill(i.mask(rect(5, 20, 39, 37)), wood, mode="flat")
    for y in (25, 31):                                                                          # spáry prken
        for x in range(6, 39):
            i.px(x, y, wood[1])
    for x0 in (10, 31):                                                                         # svislé pásy
        i.fill(i.mask(rect(x0, 20, x0 + 3, 37)), band, mode="flat", spec=False)
    i.fill(i.mask(rect(4, 35, 40, 38.5)), band, mode="flat", bias=-0.1, spec=False)              # spodní lišta
    for (x, y) in ((11, 23), (32, 23), (11, 33), (32, 33)):                                    # nýty
        i.px(x, y, band[-1]); i.px(x + 1, y + 1, band[1])
    if not opened:
        # víko: zaoblený hřbet
        lid = i.mask(union(ell(4, 4, 40, 24), rect(4, 13, 40, 21)))
        i.fill(lid, wood, mode="round", bias=0.05)
        for y in (9, 15):
            for x in range(6, 39):
                if lid[y, x] and lid[y - 1, x]:
                    i.px(x, y, wood[1])
        for x0 in (10, 31):
            i.fill(i.mask(union(rect(x0, 5, x0 + 3, 21))) & lid, band, mode="round", spec=False)
        i.fill(i.mask(rect(3.5, 19, 40.5, 22)), band, mode="flat", spec=False)                 # lem víka
        # zámek
        i.fill(i.mask(union(rect(18, 16, 26, 28), ell(18, 24, 26, 31))), lock, bias=0.1)
        i.fill(i.mask(union(ell(20.5, 19, 23.5, 22), poly([(21.2, 21), (22.8, 21), (23.4, 25.5), (20.6, 25.5)]))), ramp(0x060406, 0x120C10, 0x1E1418), mode="const", spec=False)
        if tier == 3:
            i.fill(i.mask(ell(19.5, 25.5, 24.5, 30.5)), ramp(0x2A0614, 0x6A0E2A, 0xB01E44, 0xE84A6A, 0xFF9AAA, 0xFFFFFF), bias=0.15)
    else:
        # zadní stěna vnitřku a hromada mincí
        i.fill(i.mask(rect(6, 12, 38, 21)), ramp(0x0A0608, 0x1A1012, 0x2A1A18), mode="const", spec=False)
        coins = ((10, 19), (14, 17.5), (18, 18.5), (22, 16), (26, 17.5), (30, 18), (34, 19), (16, 14.5), (21, 13),
                 (25, 13.5), (29, 15), (12, 16), (19, 10.8), (23.5, 10.2))
        for k, (cx, cy) in enumerate(coins):
            i.fill(i.mask(ell(cx - 2.8, cy - 1.9, cx + 2.8, cy + 1.9)), GOLD, bias=0.06 + (k % 3) * 0.07)
        i.fill(i.mask(rect(4, 19.5, 40, 22)), band, mode="flat", spec=False)
        # odklopené víko dozadu – vidíme jeho vnitřní stranu, nahoře užší (perspektiva)
        i.fill(i.mask(poly([(8, 2.5), (36, 2.5), (39.5, 10), (4.5, 10)])), wood, mode="flat", bias=-0.25)
        for x in range(8, 37):
            i.px(x, 6, wood[0])
        i.fill(i.mask(poly([(4.5, 9.6), (39.5, 9.6), (40, 12.5), (4, 12.5)])), band, mode="flat", spec=False)
        for x0, x1 in ((11, 14), (30, 33)):
            i.fill(i.mask(poly([(x0 - 0.6, 2.5), (x1 - 0.6, 2.5), (x1 + 0.4, 10), (x0 + 0.4, 10)])), band, mode="flat", bias=-0.15, spec=False)
        i.fill(i.mask(rect(19, 20, 25, 24.5)), lock, bias=0.0)
        if tier == 3:
            i.fill(i.mask(ell(20, 20.2, 24, 24.2)), ramp(0x2A0614, 0x6A0E2A, 0xB01E44, 0xE84A6A, 0xFF9AAA, 0xFFFFFF), bias=0.15)
    out = i.done()
    fi.N = 20
    return out


# ── klenotnice 160 × 96 ────────────────────────────────────────────────────
def vault():
    W, H = 160, 96
    rng = np.random.default_rng(73)
    img = np.zeros((H, W, 3), np.float32)
    stone = [np.array(c, np.float32) for c in ((22, 20, 30), (34, 31, 44), (46, 42, 58), (60, 55, 72), (78, 72, 90))]
    floor_y = 70
    # zeď z kvádrů
    bh = 8
    for row in range(floor_y // bh + 1):
        y0 = row * bh
        off = 0 if row % 2 == 0 else 8
        x = -off
        while x < W:
            bw = 16
            shade = 2 + (rng.random() < 0.3) - (rng.random() < 0.25)
            for yy in range(y0, min(y0 + bh, floor_y)):
                for xx in range(max(0, x), min(W, x + bw)):
                    c = stone[shade]
                    if yy == y0 or xx == x:
                        c = stone[0]                                             # spára
                    elif yy == y0 + 1 or xx == x + 1:
                        c = stone[min(4, shade + 1)]                             # světlá hrana
                    elif yy == y0 + bh - 1 or xx == x + bw - 1:
                        c = stone[max(1, shade - 1)]
                    img[yy, xx] = c
            if rng.random() < 0.35:                                              # praskliny / skvrny
                cx, cy = x + rng.integers(3, 13), y0 + rng.integers(2, 6)
                if 0 <= cx < W and cy < floor_y:
                    img[cy, cx] = stone[0]
            x += bw
    # výklenek s obloukem uprostřed
    cx, top, bot, hw = 80, 14, floor_y, 30
    for yy in range(top, bot):
        for xx in range(cx - hw, cx + hw):
            dy = yy - (top + hw)
            inside = dy >= 0 or (xx - cx) ** 2 + dy ** 2 <= hw * hw
            if inside:
                d = (abs(xx - cx) / hw)
                k = 0.45 + 0.25 * (1 - d) + 0.15 * (yy - top) / (bot - top)
                img[yy, xx] = img[yy, xx] * 0.35 + np.array([38, 30, 42]) * k
    # obloukové kvádry
    for a in np.linspace(math.pi, 2 * math.pi, 120):
        for r in range(hw, hw + 5):
            xx = int(round(cx + math.cos(a) * r)); yy = int(round(top + hw + math.sin(a) * r))
            if 0 <= xx < W and 0 <= yy < H:
                seg = int((a - math.pi) / math.pi * 11)
                base = stone[3] if seg % 2 == 0 else stone[2]
                img[yy, xx] = stone[0] if r == hw + 4 or r == hw else base
    # prapory po stranách výklenku
    for bx, col in ((34, (120, 36, 40)), (118, (120, 36, 40))):
        c = np.array(col, np.float32)
        for yy in range(10, 46):
            for xx in range(bx, bx + 10):
                tip = yy > 40 and abs(xx - (bx + 4.5)) < (yy - 40)
                if tip:
                    continue
                k = 1.15 if xx == bx + 1 else (0.7 if xx >= bx + 8 else 1.0)
                img[yy, xx] = c * k
            img[yy, bx] = c * 0.45; img[yy, bx + 9] = c * 0.45
        for xx in range(bx - 1, bx + 11):
            img[9, xx] = (150, 110, 50); img[10, xx] = (110, 80, 36)
        for yy in range(18, 28):                                                 # zlatý znak
            for xx in range(bx + 3, bx + 7):
                if (yy - 18) % 4 != 3:
                    img[yy, xx] = (220, 170, 60) if xx < bx + 5 else (170, 120, 40)
    # podlaha z dlaždic
    for yy in range(floor_y, H):
        t = (yy - floor_y) / (H - floor_y)
        for xx in range(W):
            tw = 20
            lx = (xx - W / 2) / (1 + t * 0.6)
            edge = (int(lx + 10) % tw == 0) or ((yy - floor_y) in (0, 6, 14))
            base = np.array([70, 58, 52], np.float32) * (0.7 + t * 0.35)
            img[yy, xx] = base * (0.6 if edge else 1.0)
    for xx in range(W):
        img[floor_y, xx] = (24, 18, 22); img[floor_y + 1, xx] = (98, 84, 74)
    # kamenný podstavec pod truhlou: horní plocha (světlá), čelo s kvádry, stín na podlaze
    for yy in range(80, 84):
        for xx in range(52, 110):
            img[yy, xx] *= 0.55
    for yy in range(64, 81):
        for xx in range(54, 106):
            if yy < 68:                                                          # horní plocha
                c = np.array([118, 110, 124]) if yy > 64 else np.array([150, 142, 154])
            else:
                c = np.array([84, 76, 92]) * (1.0 - (yy - 68) * 0.015)
                if (yy - 68) % 6 == 5 or (xx - 54 + (8 if (yy - 68) // 6 % 2 else 0)) % 16 == 0:
                    c = np.array([40, 34, 46])
            if xx >= 101:
                c = c * 0.72
            if xx == 54:
                c = c * 1.15
            img[yy, xx] = c
        img[yy, 53] = (20, 16, 22); img[yy, 106] = (20, 16, 22)
    for xx in range(53, 107):
        img[63, xx] = (20, 16, 22); img[81, xx] = (20, 16, 22); img[68, xx] = (56, 50, 62)
    # svícny pochodní (plamen dokreslí aplikace na TORCH_POS)
    for tx in TORCH_X:
        for yy in range(40, 52):
            for xx in range(tx - 2, tx + 2):
                img[yy, xx] = (60, 46, 36) if xx < tx else (40, 30, 24)
        for xx in range(tx - 4, tx + 4):
            img[39, xx] = (110, 84, 50); img[40, xx] = (72, 54, 34)
    # teplé světlo pochodní a chladné z výklenku
    yy, xx = np.mgrid[0:H, 0:W]
    for tx in TORCH_X:
        d = np.sqrt((xx - tx) ** 2 + ((yy - 34) * 1.2) ** 2)
        g = np.clip(1 - d / 42, 0, 1) ** 2
        img += g[..., None] * np.array([70, 38, 10])
    img *= (0.75 + 0.25 * (1 - np.abs(xx - W / 2) / (W / 2)))[..., None]
    out = np.clip(img, 0, 255).astype(np.uint8)
    # posterizace na čisté pixely
    # nahoře 32 řádků zdi navíc (místo pro nadpis nad truhlou), k hornímu okraji tmavne
    top = np.zeros((TOP, W, 3), np.float32)
    trng = np.random.default_rng(5)
    for row in range(TOP // bh):
        y0 = row * bh
        off = 0 if row % 2 == 0 else 8
        x = -off
        while x < W:
            shade = 2 + (trng.random() < 0.3) - (trng.random() < 0.25)
            for yy in range(y0, y0 + bh):
                for xx in range(max(0, x), min(W, x + 16)):
                    c = stone[shade]
                    if yy == y0 or xx == x:
                        c = stone[0]
                    elif yy == y0 + 1 or xx == x + 1:
                        c = stone[min(4, shade + 1)]
                    elif yy == y0 + bh - 1 or xx == x + 15:
                        c = stone[max(1, shade - 1)]
                    top[yy, xx] = c
            x += 16
    top *= (0.55 + 0.45 * np.arange(TOP) / TOP)[:, None, None]
    top *= (0.75 + 0.25 * (1 - np.abs(np.arange(W) - W / 2) / (W / 2)))[None, :, None]
    out = np.concatenate([np.clip(top, 0, 255).astype(np.uint8), out], axis=0)
    return (out // 4 * 4)


def torch():
    frames = []
    shapes = [
        ["...yy...", "..yYy...", "..yYYy..", ".yYWYy..", ".yYWWYy.", ".rYWWYr.", ".rYWYYr.", "..rYYr..", "..rrr...", "...r....", "........", "........"],
        ["....y...", "...yy...", "..yYYy..", "..yYWy..", ".yYWWYy.", ".rYWWYr.", ".rYWWYr.", "..rYYr..", "...rr...", "....r...", "........", "........"],
        ["...y....", "...yy...", "..yYy...", ".yYWYy..", ".yYWWYy.", ".rYWWYr.", "rYYWWYr.", ".rYYYr..", "..rrr...", "...r....", "........", "........"],
        ["....yy..", "...yYy..", "..yYYy..", "..yYWYy.", ".yYWWYy.", ".rYWWYr.", ".rYWYYr.", "..rYYr..", "..rrr...", "........", "........", "........"],
    ]
    pal = {"y": (255, 150, 40, 255), "Y": (255, 210, 84, 255), "W": (255, 248, 200, 255), "r": (200, 60, 24, 255)}
    for s in shapes:
        f = np.zeros((12, 8, 4), np.uint8)
        for y, row in enumerate(s):
            for x, ch in enumerate(row):
                if ch in pal:
                    f[y + 2 if y < 10 else y, x] = pal[ch]
        frames.append(f)
    return np.concatenate(frames, axis=1)


def save(arr, name):
    Image.fromarray(np.asarray(arr).astype(np.uint8)).save(os.path.join(OUT, name), optimize=True)


if __name__ == "__main__":
    save(np.concatenate([f() for _, f in ICONS], axis=1), "party_icons.png")
    rows = [np.concatenate([chest(t, False), chest(t, True)], axis=1) for t in range(4)]
    save(np.concatenate(rows, axis=0), "party_chests.png")
    save(vault(), "party_vault.png")
    save(torch(), "party_torch.png")
    print("ok")
