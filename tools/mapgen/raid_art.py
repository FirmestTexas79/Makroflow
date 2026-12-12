"""
Scény raidu party (docs/adr/0175), na výšku 128 × 176, pixel art ×1 do drawable-nodpi (v aplikaci celočíselně zvětšené).
Boss (sprite 64 px) stojí uprostřed s nohama na FEET_Y, tým stojí dole před ním (zezadu, siluety proti světlu).
  raid_volcano.png  srdce vulkánu – čedičová jeskyně, lávové vodopády, lávová řeka, plošina
  raid_peak.png     vrchol ledových hor – obloha, hřebeny, sněžná pláň, ledové krystaly
  raid_tavern.png   stará hospoda – roubená stěna, výčep, police s lahvemi, sudy, lampy, prkenná podlaha

    python3 tools/mapgen/raid_art.py
"""
import math
import os

import numpy as np
from PIL import Image

W, H = 128, 176
HORIZON = 96          # = RaidView.HORIZON
FEET_Y = 120          # = RaidView.FEET_Y (nohy bosse)
OUT = os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "res", "drawable-nodpi")


def lerp(a, b, t):
    return np.array(a, np.float32) * (1 - t) + np.array(b, np.float32) * t


def grad(img, y0, y1, c0, c1):
    for y in range(y0, y1):
        img[y, :] = lerp(c0, c1, (y - y0) / max(1, y1 - y0 - 1))


def glow(img, cx, cy, r, col, k=1.0, sy=1.0):
    yy, xx = np.mgrid[0:H, 0:W]
    d = np.sqrt((xx - cx) ** 2 + ((yy - cy) * sy) ** 2)
    g = np.clip(1 - d / r, 0, 1) ** 2 * k
    img += g[..., None] * np.array(col, np.float32)


def dither(img, rng, amt=6):
    img += rng.integers(-amt, amt + 1, size=(H, W, 1)).astype(np.float32)


def floor_lines(img, y0, col, spacing=12, rows=(0, 4, 10, 18, 28, 40, 54, 70)):
    """Perspektivní spáry podlahy: příčné řady a podélné čáry do úběžníku."""
    vx = W / 2
    for r in rows:
        y = y0 + r
        if y < H:
            img[y, :] = img[y, :] * 0.6 + np.array(col) * 0.4
    for k in range(-12, 13):
        for y in range(y0, H):
            t = (y - y0) / (H - y0)
            x = int(round(vx + k * spacing * (0.25 + t * 1.6)))
            if 0 <= x < W:
                img[y, x] = img[y, x] * 0.6 + np.array(col) * 0.4


# ── vulkán ──────────────────────────────────────────────────────────────────
def volcano():
    rng = np.random.default_rng(34)
    img = np.zeros((H, W, 3), np.float32)
    grad(img, 0, H, (20, 10, 14), (40, 18, 16))
    # zadní stěna jeskyně: čedičové sloupy
    x = 0
    while x < W:
        w = int(rng.integers(5, 9))
        top = int(rng.integers(0, 18))
        shade = rng.uniform(0.8, 1.2)
        for yy in range(top, HORIZON + 4):
            for xx in range(x, min(W, x + w)):
                c = np.array([46, 30, 34]) * shade
                if xx == x:
                    c = c * 0.55
                elif xx == x + 1:
                    c = c * 1.25
                if xx == x + w - 1:
                    c = c * 0.75
                img[yy, xx] = c
        # zlom sloupu (šestiboký čedič)
        cut = int(rng.integers(30, 80))
        for xx in range(x, min(W, x + w)):
            img[cut, xx] = (26, 16, 20); img[cut + 1, xx] = (70, 46, 48)
        x += w
    # krápníky z klenby
    for _ in range(14):
        sx, ln = int(rng.integers(0, W)), int(rng.integers(6, 20))
        for k in range(ln):
            hw = int((ln - k) / ln * 2.5)
            for dx in range(-hw, hw + 1):
                if 0 <= sx + dx < W:
                    img[k, sx + dx] = (34, 22, 26) if dx > 0 else (58, 38, 40)
    # klenba (tma nahoře)
    for yy in range(0, 30):
        img[yy, :] *= 0.35 + 0.65 * yy / 30
    # lávové vodopády
    for lx in (18, 104):
        for yy in range(8, HORIZON + 2):
            wob = int(round(math.sin(yy * 0.35 + lx) * 1.2))
            for dx in range(-3, 4):
                xx = lx + dx + wob
                if 0 <= xx < W:
                    k = 1 - abs(dx) / 4
                    img[yy, xx] = lerp((150, 30, 10), (255, 200, 80), k)
        glow(img, lx, HORIZON - 10, 34, (120, 40, 8), 1.0, 0.6)
    # lávové jezero za bossem (pruh u horizontu)
    for yy in range(HORIZON - 6, HORIZON + 6):
        for xx in range(W):
            n = math.sin(xx * 0.4 + yy * 1.3) + math.sin(xx * 0.13 - yy)
            img[yy, xx] = lerp((180, 40, 10), (255, 170, 60), (n + 2) / 4)
    glow(img, W / 2, HORIZON, 90, (90, 30, 6), 1.0, 1.8)
    # plošina (čedičová podlaha) před jezerem
    for yy in range(HORIZON + 6, H):
        t = (yy - HORIZON) / (H - HORIZON)
        img[yy, :] = lerp((70, 40, 38), (42, 26, 28), t)
    floor_lines(img, HORIZON + 6, (24, 12, 14), spacing=14)
    # žhavé praskliny
    for _ in range(26):
        x0, y0 = int(rng.integers(0, W)), int(rng.integers(HORIZON + 10, H))
        for k in range(int(rng.integers(3, 8))):
            xx, yy = x0 + k, y0 + int(round(math.sin(k + x0) * 1))
            if 0 <= xx < W and 0 <= yy < H:
                img[yy, xx] = (255, 120, 30) if k % 3 else (255, 190, 80)
    # okraj plošiny u lávy
    for xx in range(W):
        img[HORIZON + 6, xx] = (30, 14, 14)
        img[HORIZON + 7, xx] = (120, 70, 50)
    glow(img, W / 2, FEET_Y + 6, 40, (60, 22, 4), 0.8, 2.5)
    dither(img, rng, 4)
    return img


# ── ledový vrchol ───────────────────────────────────────────────────────────
def peak():
    rng = np.random.default_rng(35)
    img = np.zeros((H, W, 3), np.float32)
    grad(img, 0, HORIZON, (40, 70, 130), (170, 210, 240))
    # hvězdy / sníh v dálce
    for _ in range(30):
        x, y = int(rng.integers(0, W)), int(rng.integers(0, 40))
        img[y, x] = (230, 240, 255)
    # vrstvy hřebenů
    def ridge(base, amp, col_top, col_bot, seed, snow=True):
        r = np.random.default_rng(seed)
        ph = r.uniform(0, 6, 3)
        for xx in range(W):
            h = base - amp * (0.5 + 0.3 * math.sin(xx * 0.05 + ph[0]) + 0.2 * math.sin(xx * 0.13 + ph[1]) + 0.12 * math.sin(xx * 0.31 + ph[2]))
            h = int(h)
            for yy in range(max(0, h), HORIZON + 2):
                t = (yy - h) / max(1, HORIZON + 2 - h)
                c = lerp(col_top, col_bot, t)
                if snow and yy - h < 3 + (xx % 5 == 0):
                    c = lerp((250, 252, 255), c, (yy - h) / 4)
                img[yy, xx] = c
    ridge(70, 40, (140, 160, 200), (110, 130, 175), 1)
    ridge(84, 26, (110, 130, 170), (80, 98, 140), 2)
    ridge(94, 14, (90, 110, 150), (70, 86, 124), 3, snow=True)
    # sněžná pláň (vrchol)
    for yy in range(HORIZON, H):
        t = (yy - HORIZON) / (H - HORIZON)
        img[yy, :] = lerp((200, 220, 240), (150, 175, 210), t)
    # závěje (vlny)
    for yy in range(HORIZON + 2, H):
        for xx in range(W):
            n = math.sin(xx * 0.09 + yy * 0.33) * math.sin(xx * 0.05 - yy * 0.11)
            if n > 0.55:
                img[yy, xx] *= 1.08
            elif n < -0.6:
                img[yy, xx] *= 0.9
    # ledové krystaly po stranách
    for cx, cy, hgt in ((10, 128, 30), (22, 140, 18), (116, 126, 34), (104, 142, 20), (40, 112, 12), (90, 110, 14)):
        for k in range(hgt):
            half = max(0, int((hgt - k) / hgt * 4))
            y = cy - k
            for dx in range(-half, half + 1):
                x = cx + dx
                if 0 <= x < W and 0 <= y < H:
                    img[y, x] = lerp((120, 190, 240), (235, 250, 255), 0.5 + 0.5 * (dx <= 0))
            if 0 <= cx - half - 1 < W and 0 <= y < H:
                img[y, cx - half - 1] = (40, 70, 120)
            if 0 <= cx + half + 1 < W and 0 <= y < H:
                img[y, cx + half + 1] = (40, 70, 120)
    # stín pod bossem
    for yy in range(FEET_Y - 2, FEET_Y + 4):
        for xx in range(40, 88):
            d = ((xx - 64) / 24) ** 2 + ((yy - FEET_Y - 1) / 3) ** 2
            if d < 1:
                img[yy, xx] *= 0.8
    glow(img, W / 2, 40, 70, (20, 30, 40), 0.6)
    dither(img, rng, 3)
    return img


# ── hospoda ─────────────────────────────────────────────────────────────────
def tavern():
    rng = np.random.default_rng(49)
    img = np.zeros((H, W, 3), np.float32)
    wall_bot = HORIZON + 2
    # roubená zadní stěna: vodorovné trámy
    for yy in range(0, wall_bot):
        log = yy // 9
        t = (yy % 9) / 8
        base = np.array([96, 60, 34]) * (0.85 + 0.15 * ((log * 37) % 5) / 4)
        c = base * (1.18 - 0.4 * abs(t - 0.35))
        if yy % 9 == 8:
            c = np.array([40, 24, 14])
        img[yy, :] = c
    for xx in range(0, W):                                                  # svislé sloupy
        if xx % 42 in (0, 1, 2, 3):
            img[:wall_bot, xx] = np.array([70, 42, 24]) * (1.25 if xx % 42 == 0 else 1.0)
    # okno s nocí a měsícem
    for yy in range(14, 40):
        for xx in range(50, 78):
            edge = yy in (14, 39) or xx in (50, 77) or xx == 63 or yy == 26
            img[yy, xx] = (60, 36, 20) if edge else lerp((20, 26, 60), (40, 50, 90), (yy - 14) / 26)
    for (mx, my) in ((70, 19), (71, 19), (70, 20), (71, 20), (72, 20), (71, 21)):
        img[my, mx] = (240, 230, 180)
    # police s lahvemi
    for sy in (44, 58):
        for xx in range(4, 44):
            img[sy, xx] = (60, 36, 20); img[sy + 1, xx] = (130, 86, 50)
        for xx in range(84, 124):
            img[sy, xx] = (60, 36, 20); img[sy + 1, xx] = (130, 86, 50)
        for bx in list(range(6, 42, 5)) + list(range(86, 122, 5)):
            col = [(60, 120, 60), (120, 40, 40), (60, 80, 140), (150, 110, 40)][(bx // 5 + sy) % 4]
            for yy in range(sy - 7, sy):
                w = 1 if yy < sy - 5 else 2
                for dx in range(-w + 1, w + 1):
                    img[yy, bx + dx] = np.array(col) * (1.3 if dx < 0 else 1.0)
    # výčep (pult) za bossem
    for yy in range(74, wall_bot + 4):
        for xx in range(0, W):
            t = (yy - 74) / 24
            c = lerp((120, 74, 40), (70, 42, 22), t)
            if yy in (74, 75):
                c = np.array([160, 108, 62]) if yy == 74 else np.array([90, 56, 30])
            if xx % 16 == 0 and yy > 76:
                c = c * 0.7
            img[yy, xx] = c
    # sudy u stěn
    for cx in (10, 118):
        for yy in range(100, 126):
            for xx in range(cx - 9, cx + 10):
                d = abs(xx - cx) / 9
                if d <= 1:
                    k = math.cos(d * math.pi / 2)
                    c = lerp((60, 34, 18), (150, 96, 52), k * (1.1 if xx < cx else 0.9))
                    if yy in (103, 112, 121):
                        c = np.array([70, 70, 80]) * (0.6 + 0.6 * k)
                    img[yy, xx] = c
    # prkenná podlaha
    for yy in range(wall_bot + 4, H):
        t = (yy - wall_bot) / (H - wall_bot)
        img[yy, :] = lerp((110, 72, 42), (70, 44, 26), t)
    floor_lines(img, wall_bot + 4, (40, 24, 14), spacing=10, rows=())
    # visící lampy a jejich světlo
    for lx in (24, 104):
        for yy in range(0, 20):
            img[yy, lx] = (40, 30, 20)
        for yy in range(20, 27):
            for dx in range(-3, 4):
                img[yy, lx + dx] = (255, 210, 120) if abs(dx) < 2 and yy > 21 else (90, 60, 30)
        glow(img, lx, 26, 46, (110, 70, 20), 1.0)
    glow(img, W / 2, FEET_Y, 60, (60, 36, 10), 0.6, 1.5)
    dither(img, rng, 4)
    return img


def save(img, name):
    out = (np.clip(img, 0, 255).astype(np.uint8) // 4 * 4)
    Image.fromarray(out).save(os.path.join(OUT, name), optimize=True)


if __name__ == "__main__":
    save(volcano(), "raid_volcano.png")
    save(peak(), "raid_peak.png")
    save(tavern(), "raid_tavern.png")
    print("ok")
