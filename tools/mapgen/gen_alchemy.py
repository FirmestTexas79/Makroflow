"""
Grafika minihry Alchymie (region 2, docs/adr/0125). Pixel art ×1 do drawable-nodpi, v aplikaci se zvětšuje celočíselně
a bez vyhlazení – pozadí, kotel, lahvičky i relikvie mají STEJNÉ měřítko pixelů.

Vize: „Laboratoř ve věži nad bažinou, v noci.“ Zakřivená zeď z fialově šedých kvádrů (válec věže – kvádry se ke krajům
zužují a tmavnou), mezi nimi pět dubových polic s mosaznými konzolami, na koncích polic svíčky s rozteklým voskem.
Vlevo gotické okno: měsíc, mlha nad bažinou, siluety vrb. Vpravo destilační kolona s měděnými trubkami. Ze stropního
trámu visí svazky bylin, česnek a sušené květy. Dole kamenná podlaha s křídovým alchymistickým kruhem, ohniště
s kotlem a tři kamenné podstavce na relikvie. Světlo: teplé svíčky, studený měsíc, zelenotyrkysová záře kotle.

  alch_bg.png        280 × 368   pozadí; „jádro“ scény 180 × 288 leží na (CORE_X, CORE_Y)
  alch_cauldron.png  72 × 50     litinový kotel (hladinu, bubliny a páru kreslí aplikace)
  alch_fire.png      4 × (36 × 16)  růžovofialový čarovný oheň pod kotlem
  alch_flasks.png    20 × (24 × 32) lahvičky tierů 1–20 (tools/skillart/alch_flasks.py)
  alch_lock.png      24 × 32     zamčené místo na polici (pavučina a prach)
  alch_icons.png     21 × (20 × 20)  ikony vylepšení, esencí a pasivních bonusů (tools/skillart/alch_icons.py)
  alch_relics.png    3 × (32 × 32)   relikvie z transmutace: Kámen mudrců, Věčný alembik, Ouroboros
  alch_elixir.png    24 × 32     Elixír života
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "skillart"))
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "..", "app", "src", "main", "res", "drawable-nodpi")

# ── rozměry (zrcadlí AlchemyArt v aplikaci) ──
SW, SH = 180, 288                     # jádro scény
BW, BH = 280, 368                     # celé pozadí
CORE_X, CORE_Y = 50, 40               # kde v pozadí leží jádro
COLS, ROWS = 5, 5
SLOT_X0, SLOT_W = 15, 30              # sloupce polic (jádro)
SHELF_Y0, ROW_H = 34, 38              # řádky polic (jádro)
PLANK_T = 5
CAUL_X, CAUL_Y = 54, 228              # levý horní roh kotle (jádro)
CW, CH = 72, 50
PEDESTALS = [(28, 262), (142, 262), (166, 262)]   # střed horní plochy podstavce (jádro); relikvie 32 × 32 nad ním
FLOOR_Y = 270                         # začátek podlahy (jádro)


def plank_top(r):
    """Horní hrana prkna řádku r (jádro) – na ní stojí lahvičky."""
    return SHELF_Y0 + ROW_H * (r + 1) - PLANK_T


def rgba(h, w):
    return np.zeros((h, w, 4), np.float32)


def mix(a, b, t):
    return np.asarray(a, np.float32) * (1 - t) + np.asarray(b, np.float32) * t


def put(img, x, y, c, a=255):
    x, y = int(x), int(y)
    if 0 <= y < img.shape[0] and 0 <= x < img.shape[1]:
        img[y, x, :3] = c; img[y, x, 3] = a


def blend(img, x, y, c, k):
    x, y = int(x), int(y)
    if 0 <= y < img.shape[0] and 0 <= x < img.shape[1]:
        img[y, x, :3] = mix(img[y, x, :3], c, k)


def outline(img, col=(20, 12, 22)):
    a = img[:, :, 3] > 0
    n = np.zeros_like(a)
    n[1:] |= a[:-1]; n[:-1] |= a[1:]; n[:, 1:] |= a[:, :-1]; n[:, :-1] |= a[:, 1:]
    edge = n & ~a
    img[edge, :3] = col; img[edge, 3] = 255
    return img


BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16.0


def ramp_at(ramp, v, x, y, dither=True):
    """Barva z rampy s ditheringem (v 0..1); bez ditheru se zaokrouhlí (hladké kovy)."""
    v = float(np.clip(v, 0, 1)) * (len(ramp) - 1)
    i = int(v); f = v - i
    if i >= len(ramp) - 1: return np.array(ramp[-1], np.float32)
    th = BAYER[y % 4, x % 4] if dither else 0.5
    return np.array(ramp[i + 1] if f > th else ramp[i], np.float32)


STONE = [(20, 16, 30), (30, 24, 42), (42, 34, 56), (56, 47, 70), (72, 62, 86), (92, 82, 104), (116, 106, 126)]
MORTAR = (22, 18, 28)
WOOD = [(34, 20, 22), (52, 30, 28), (76, 46, 36), (104, 66, 46), (134, 92, 60), (164, 122, 80)]
BRASS = [(58, 34, 22), (104, 66, 28), (158, 110, 40), (210, 160, 66), (246, 214, 120)]
COPPER = [(60, 26, 26), (110, 50, 34), (168, 84, 50), (214, 130, 80), (246, 184, 130)]
IRON = [(12, 10, 16), (24, 22, 32), (38, 36, 50), (56, 54, 70), (80, 80, 98), (112, 114, 134), (160, 164, 184)]
WAX = [(120, 96, 92), (176, 150, 130), (220, 200, 170), (246, 234, 206), (255, 250, 236)]
HERB = [(28, 40, 28), (44, 66, 38), (68, 96, 48), (102, 128, 62), (146, 164, 88)]
FLOWER = [(80, 30, 60), (132, 52, 92), (186, 90, 132), (226, 140, 176)]
SKY = [(10, 12, 30), (16, 22, 48), (24, 36, 70), (36, 56, 96), (58, 86, 124), (96, 128, 156)]

CANDLE_POS = []          # (x, y) plamenů v pozadí – pro záři a pro aplikaci (blikání)


def light(img, cx, cy, radius, col, k, falloff=1.6):
    """Přidá záři (aditivně, s útlumem) – světlo svíček, měsíce, kotle."""
    h, w = img.shape[:2]
    y0, y1 = max(0, int(cy - radius)), min(h, int(cy + radius) + 1)
    x0, x1 = max(0, int(cx - radius)), min(w, int(cx + radius) + 1)
    yy, xx = np.mgrid[y0:y1, x0:x1]
    d = np.hypot(xx - cx, yy - cy) / radius
    f = np.clip(1 - d, 0, 1) ** falloff * k
    img[y0:y1, x0:x1, :3] = np.clip(img[y0:y1, x0:x1, :3] + f[..., None] * np.array(col, np.float32), 0, 255)


def tint(img, cx, cy, radius, col, k):
    """Zbarví okolí (míchání, ne přidání) – teplý/studený nádech."""
    h, w = img.shape[:2]
    y0, y1 = max(0, int(cy - radius)), min(h, int(cy + radius) + 1)
    x0, x1 = max(0, int(cx - radius)), min(w, int(cx + radius) + 1)
    yy, xx = np.mgrid[y0:y1, x0:x1]
    d = np.hypot(xx - cx, yy - cy) / radius
    f = (np.clip(1 - d, 0, 1) ** 1.4 * k)[..., None]
    img[y0:y1, x0:x1, :3] = img[y0:y1, x0:x1, :3] * (1 - f) + np.array(col, np.float32) * f


# ════════════════════════════════════════════════════════════════════════════
#  ZEĎ VĚŽE
# ════════════════════════════════════════════════════════════════════════════
def tower_wall(img, rr, wall_end):
    """Válcová zeď: kvádry rozložené po úhlu, ke krajům užší a tmavší. Spáry, odštípnutí, mech a výkvěty."""
    cx = BW / 2; R = BW * 0.62
    y = 6
    row = 0
    while y < wall_end:
        h = int(rr.integers(11, 15))
        h = min(h, wall_end - y)
        th = -math.asin(min(1, cx / R)) - rr.uniform(0, 0.12)
        while True:
            dth = rr.uniform(0.11, 0.2)
            x0 = cx + R * math.sin(th); x1 = cx + R * math.sin(min(th + dth, math.pi / 2))
            if x0 > BW: break
            mid = th + dth / 2
            facing = math.cos(mid)                                       # 1 = čelem k nám, ke krajům méně
            tone = rr.uniform(-0.08, 0.06)
            hue = rr.choice([0, 0, 0, 1, 2])                              # tu a tam nazelenalý nebo hnědavý kvádr
            for yy in range(y + 1, y + h):
                for xx in range(int(math.ceil(x0)) + 1, int(math.ceil(x1))):
                    if not (0 <= xx < BW and 0 <= yy < BH): continue
                    ex = (xx - x0) / max(1, x1 - x0); ey = (yy - y) / h
                    v = 0.30 + 0.30 * facing + tone
                    v += 0.10 if yy == y + 1 else 0                         # světlá horní hrana
                    v -= 0.12 if yy >= y + h - 1 else 0                     # tmavá spodní
                    v += 0.05 if ex < 0.12 else (-0.07 if ex > 0.9 else 0)
                    v -= 0.06 * ey
                    v += rr.normal(0, 0.025)
                    c = ramp_at(STONE, v, xx, yy)
                    if hue == 1: c = c * np.array([0.92, 1.04, 0.94])
                    elif hue == 2: c = c * np.array([1.06, 0.98, 0.88])
                    img[yy, xx, :3] = c; img[yy, xx, 3] = 255
            # spáry
            for yy in range(y, y + h):
                xs = int(math.ceil(x0))
                if 0 <= xs < BW and 0 <= yy < BH: img[yy, xs, :3] = MORTAR; img[yy, xs, 3] = 255
            for xx in range(int(math.ceil(x0)), int(math.ceil(x1)) + 1):
                if 0 <= xx < BW and 0 <= y < BH: img[y, xx, :3] = MORTAR; img[y, xx, 3] = 255
            # odštípnutý roh / prasklina
            if rr.uniform() < 0.25 and x1 - x0 > 8:
                cx0 = int(x0) + 2; cy0 = y + 1
                for i in range(3):
                    for j in range(3 - i): blend(img, cx0 + i, cy0 + j, STONE[0], 0.6)
            if rr.uniform() < 0.18 and x1 - x0 > 10:
                px_, py_ = int(x0 + (x1 - x0) * rr.uniform(0.3, 0.7)), y + 2
                for k in range(int(rr.integers(3, h - 1))):
                    blend(img, px_, py_, STONE[0], 0.7); blend(img, px_ + 1, py_, STONE[5], 0.25)
                    py_ += 1; px_ += int(rr.integers(-1, 2))
            th += dth
        y += h; row += 1
    # svislé mokré šmouhy a výkvěty soli
    for _ in range(14):
        x0 = int(rr.integers(0, BW)); wd = int(rr.integers(3, 9)); ln = int(rr.integers(40, 140)); y0 = int(rr.integers(0, 60))
        for yy in range(y0, min(y0 + ln, wall_end)):
            f = 0.80 + 0.2 * (yy - y0) / ln
            for xx in range(x0, min(BW, x0 + wd)):
                img[yy, xx, :3] *= f
    # mech v dolních spárách
    for _ in range(90):
        x = int(rr.integers(0, BW)); yy = int(rr.integers(wall_end - 70, wall_end))
        if 0 <= yy < BH and (img[yy, x, :3] == MORTAR).all():
            put(img, x, yy, HERB[int(rr.integers(1, 4))])
            if rr.uniform() < 0.5: put(img, x + 1, yy, HERB[2])


# ════════════════════════════════════════════════════════════════════════════
#  OKNO DO BAŽINY (vlevo)
# ════════════════════════════════════════════════════════════════════════════
def window(img, rr, x0, y0, w, h):
    """Gotické okno: kamenné ostění, sloupek, noční nebe, měsíc, mlha a vrby nad bažinou."""
    cx = x0 + w / 2
    def inside(x, y, inset=0):
        if x < x0 + inset or x >= x0 + w - inset or y >= y0 + h - inset: return False
        top = y0 + w / 2
        if y >= top: return True
        # lomený oblouk ze dvou kruhů
        r = w * 0.85 - inset
        c1 = (x0 + w - inset - r, top); c2 = (x0 + inset + r, top)
        return math.hypot(x - c1[0], y - c1[1]) <= r and math.hypot(x - c2[0], y - c2[1]) <= r and y >= y0 + inset
    moon = (x0 + w * 0.68, y0 + h * 0.24)
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            if inside(x, y, 3):
                t = (y - y0) / h
                c = ramp_at(SKY, 0.25 + 0.55 * t, x, y)
                d = math.hypot(x - moon[0], y - moon[1])
                if d < 4.2: c = np.array((232, 236, 214)) if d < 3.4 else np.array((176, 190, 186))
                elif d < 12: c = mix(c, (120, 150, 170), (1 - d / 12) ** 2 * 0.6)
                img[y, x, :3] = c; img[y, x, 3] = 255
            elif inside(x, y, 0):
                # ostění: světlejší vnitřní hrana (měsíc), tmavší vnější
                inner = inside(x, y, 2)
                img[y, x, :3] = STONE[4] if inner else STONE[2]; img[y, x, 3] = 255
    # měsíční krátery
    for (dx, dy) in ((-1, -1), (1, 1), (0, 2)): put(img, moon[0] + dx, moon[1] + dy, (200, 204, 186))
    # hvězdy
    for _ in range(14):
        x = int(rr.integers(x0 + 4, x0 + w - 4)); y = int(rr.integers(y0 + 6, y0 + int(h * 0.55)))
        if inside(x, y, 4): put(img, x, y, (190, 206, 230) if rr.uniform() < 0.7 else (250, 240, 200))
    # vrby a mlha nad bažinou (dole v okně)
    hor = y0 + int(h * 0.66)
    for x in range(x0, x0 + w):
        hh = hor - int(3 + 4 * abs(math.sin(x * 0.35)) + 2 * math.sin(x * 1.3))
        for y in range(hh, y0 + h):
            if inside(x, y, 3): img[y, x, :3] = mix((14, 22, 30), (26, 40, 46), (y - hh) / 30)
    for (tx, ht) in ((x0 + 8, 22), (x0 + w - 9, 16)):
        for y in range(hor - ht, hor + 2):
            for dx in range(-1, 1):
                if inside(tx + dx, y, 3): put(img, tx + dx, y, (10, 14, 20))
        for k in range(7):                                            # převislé větve vrby
            sx = tx + int((k - 3) * 2.2)
            for y in range(hor - ht + 1, hor - ht + 6 + k % 3 * 3):
                if inside(sx, y, 3): put(img, sx, y, (12, 18, 24))
    for y in range(hor - 3, y0 + h):                                    # pás mlhy
        for x in range(x0, x0 + w):
            if inside(x, y, 3):
                k = 0.45 * math.exp(-((y - (hor + 4)) / 5.0) ** 2) * (0.7 + 0.3 * math.sin(x * 0.5 + y))
                img[y, x, :3] = mix(img[y, x, :3], (130, 150, 160), k)
    # odraz měsíce na vodě
    for y in range(hor + 6, y0 + h - 3, 2):
        for dx in range(-1, 2):
            if inside(int(moon[0]) + dx, y, 3) and rr.uniform() < 0.7: blend(img, int(moon[0]) + dx, y, (200, 214, 200), 0.5)
    # sloupek a příčle (olověné vitráže)
    for y in range(y0 + int(w * 0.5), y0 + h - 3):
        put(img, cx, y, STONE[3]); put(img, cx - 1, y, STONE[1])
    for yy in (y0 + int(h * 0.45), y0 + int(h * 0.72)):
        for x in range(x0 + 3, x0 + w - 3):
            if inside(x, yy, 3): put(img, x, yy, (30, 30, 42))
    # parapet
    for x in range(x0 - 3, x0 + w + 3):
        for y in range(y0 + h, y0 + h + 4):
            img[y, x, :3] = STONE[5 - min(3, y - (y0 + h))]; img[y, x, 3] = 255
    # měsíční světlo dovnitř (studený nádech pod oknem a na parapetu)
    tint(img, cx + 8, y0 + h + 20, 48, (90, 120, 160), 0.22)


# ════════════════════════════════════════════════════════════════════════════
#  POLICE, SVÍČKY, BYLINY
# ════════════════════════════════════════════════════════════════════════════
def shelves(img, rr):
    for r in range(ROWS):
        pt = CORE_Y + plank_top(r)
        xL, xR = CORE_X + 6, CORE_X + SW - 6
        # stín pod prknem na zdi
        for y in range(pt + PLANK_T, pt + PLANK_T + 4):
            for x in range(xL + 2, xR + 2):
                img[y, x, :3] *= 0.55 + 0.1 * (y - pt - PLANK_T)
        for y in range(pt, pt + PLANK_T):
            for x in range(xL, xR):
                ey = y - pt
                v = [0.86, 0.68, 0.52, 0.40, 0.18][ey]
                grain = 0.05 * math.sin(x * 0.9 + r * 3 + math.sin(x * 0.13) * 4)
                img[y, x, :3] = ramp_at(WOOD, v + grain + rr.normal(0, 0.02), x, y); img[y, x, 3] = 255
        for y in range(pt, pt + PLANK_T):                               # čela prkna
            put(img, xL, y, WOOD[1]); put(img, xR - 1, y, WOOD[0])
        # suky
        for _ in range(3):
            kx = int(rr.integers(xL + 6, xR - 6))
            put(img, kx, pt + 2, WOOD[1]); put(img, kx + 1, pt + 2, WOOD[2])
        # mosazné konzoly pod prknem (trojúhelník s výztuhou)
        for bx in (xL + 4, xR - 9):
            for k in range(6):
                for j in range(6 - k):
                    c = BRASS[3] if j == 0 else (BRASS[2] if k == 0 else BRASS[1])
                    put(img, bx + j + (0 if bx < CORE_X + SW / 2 else k), pt + PLANK_T + k, c)
            put(img, bx + 2, pt + PLANK_T + 1, BRASS[4])
        # drobnosti na koncích polic: brk v kalamáři, houbička, svitek, krystal
        trinket = r % 4
        tx = xR - 8 if r % 2 == 0 else xL + 3
        if trinket == 0:                                                # kalamář s brkem
            for y in range(pt - 4, pt):
                for x in range(tx, tx + 4): put(img, x, y, (30, 30, 44) if x < tx + 3 else (20, 20, 30))
            put(img, tx + 1, pt - 4, (60, 60, 80))
            for k in range(8): put(img, tx + 2 + k // 3, pt - 5 - k, (236, 230, 220) if k > 1 else (120, 110, 100))
        elif trinket == 1:                                              # houbička
            for x in range(tx, tx + 5): put(img, x, pt - 4, FLOWER[2] if x != tx + 4 else FLOWER[1])
            for x in range(tx + 1, tx + 4): put(img, x, pt - 5, FLOWER[3])
            put(img, tx + 2, pt - 3, WAX[3]); put(img, tx + 2, pt - 2, WAX[2]); put(img, tx + 2, pt - 1, WAX[2])
            put(img, tx + 1, pt - 4, (255, 240, 240))
        elif trinket == 2:                                              # srolovaný svitek
            for x in range(tx, tx + 6):
                put(img, x, pt - 3, WAX[2]); put(img, x, pt - 2, WAX[1]); put(img, x, pt - 1, WAX[0])
            put(img, tx + 2, pt - 2, (150, 40, 40)); put(img, tx + 3, pt - 2, (150, 40, 40))
        else:                                                           # malý krystal
            for (x, y, c) in ((tx + 2, pt - 6, (200, 240, 255)), (tx + 1, pt - 5, (120, 200, 230)), (tx + 2, pt - 5, (170, 230, 250)),
                              (tx + 3, pt - 5, (80, 150, 200)), (tx + 1, pt - 4, (90, 170, 210)), (tx + 2, pt - 4, (140, 210, 240)),
                              (tx + 3, pt - 4, (60, 120, 180)), (tx + 1, pt - 3, (70, 140, 190)), (tx + 2, pt - 3, (100, 180, 220)), (tx + 3, pt - 3, (50, 100, 160))):
                put(img, x, y, c)
            light(img, tx + 2, pt - 4, 8, (20, 50, 70), 0.6)
        # stopy po lahvičkách: kroužky prachu na prknech (kde budou stát)
        for c in range(COLS):
            sx = CORE_X + SLOT_X0 + c * SLOT_W + 3
            for x in range(sx + 4, sx + 20):
                blend(img, x, pt, (190, 170, 140), 0.18)


def candle(img, x, base_y, height, rr, drip=True):
    """Svíčka na mosazném podstavci s rozteklým voskem; plamen kreslí aplikace (blikání), tady jen knot a záře."""
    for y in range(base_y - 2, base_y):                                 # mosazná miska
        for dx in range(-3, 4):
            put(img, x + dx, y, BRASS[3 if y == base_y - 2 else 1])
    put(img, x - 3, base_y - 2, BRASS[4])
    for y in range(base_y - 2 - height, base_y - 2):
        for dx in range(-1, 2):
            v = 0.55 + 0.35 * (dx == -1) - 0.25 * (dx == 1)
            put(img, x + dx, y, ramp_at(WAX, v, x + dx, y))
    if drip:
        for (dx, ln) in ((-2, 3), (2, 2)):
            for k in range(ln): put(img, x + dx, base_y - 2 - height + 2 + k, WAX[2])
    put(img, x, base_y - 3 - height, (40, 30, 26))                      # knot
    CANDLE_POS.append((x, base_y - 5 - height))
    light(img, x, base_y - 5 - height, 34, (120, 72, 26), 0.95, 1.8)
    tint(img, x, base_y - 5 - height, 30, (150, 96, 50), 0.16)
    light(img, x, base_y - 5 - height, 8, (130, 96, 40), 0.9)


def herb_bundle(img, x, y, length, ramp, rr, flowers=False):
    """Svazek bylin zavěšený za provázek: stonky dolů, listy po stranách, nahoře uzel."""
    for k in range(4): put(img, x, y + k, (150, 120, 80))               # provázek
    top = y + 4
    for s in range(-3, 4):
        ln = length - abs(s) * 2 + int(rr.integers(-1, 2))
        for k in range(ln):
            xx = x + s * 0.6 * (k / max(1, ln)) * 3
            v = 0.3 + 0.4 * (1 - k / ln) + (0.15 if s < 0 else -0.05)
            put(img, xx, top + k, ramp_at(ramp, v, int(xx), top + k))
            if k % 3 == 1:
                put(img, xx - 1, top + k, ramp[min(len(ramp) - 1, 3)]); put(img, xx + 1, top + k + 1, ramp[1])
        if flowers and rr.uniform() < 0.8:
            fx = x + s * 1.6; fy = top + ln
            put(img, fx, fy, FLOWER[3]); put(img, fx + 1, fy, FLOWER[2]); put(img, fx, fy + 1, FLOWER[1])
    for dx in range(-2, 3): put(img, x + dx, top, (170, 140, 90))       # uzel


def garlic(img, x, y, n, rr):
    for k in range(3): put(img, x, y + k, (150, 120, 80))
    for i in range(n):
        cx = x + (i % 2) * 3 - 1; cy = y + 4 + i * 4
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                if dx * dx + dy * dy <= 5:
                    v = 0.75 - 0.15 * dx - 0.1 * dy
                    put(img, cx + dx, cy + dy, mix((150, 130, 140), (240, 230, 220), np.clip(v, 0, 1)))
        put(img, cx, cy - 2, (120, 100, 90))


def ceiling(img, rr):
    # dubový trám přes celou šíři, pod ním stín
    for y in range(0, 10):
        for x in range(BW):
            v = 0.55 - 0.05 * y + 0.06 * math.sin(x * 0.4 + math.sin(x * 0.07) * 3)
            if y == 9: v = 0.12
            img[y, x, :3] = ramp_at(WOOD, v, x, y); img[y, x, 3] = 255
    for y in range(10, 16):
        for x in range(BW): img[y, x, :3] *= 0.55 + 0.075 * (y - 10)
    for x in range(8, BW, 46):                                          # železné hřeby a háky
        put(img, x, 4, IRON[4]); put(img, x + 1, 4, IRON[2])
    # zavěšené byliny, česnek, sušené květy (nad jádrem i po stranách)
    spots = [(14, 20, HERB, False), (36, 26, HERB, True), (62, 18, FLOWER, False), (238, 24, HERB, True), (258, 18, HERB, False),
             (222, 14, FLOWER, False)]
    for (x, ln, rp, fl) in spots: herb_bundle(img, x, 10, ln, rp, rr, fl)
    garlic(img, 84, 10, 4, rr); garlic(img, 200, 10, 3, rr)
    # řetízky s kalíškem kadidla nad jádrem (malá věc, aby horní pás žil, i když ho kryje bublina)
    for x in (110, 170):
        for y in range(10, 22, 2): put(img, x, y, BRASS[2])
        for dx in range(-3, 4): put(img, x + dx, 22, BRASS[3 if abs(dx) < 2 else 1])
        for dx in range(-2, 3): put(img, x + dx, 23, BRASS[1])


# ════════════════════════════════════════════════════════════════════════════
#  PODLAHA, KRUH, OHNIŠTĚ, PODSTAVCE
# ════════════════════════════════════════════════════════════════════════════
def floor(img, rr):
    fy = CORE_Y + FLOOR_Y
    # patní lišta
    for y in range(fy - 3, fy):
        for x in range(BW): img[y, x, :3] = STONE[1 if y == fy - 1 else 3]; img[y, x, 3] = 255
    # dlaždice v perspektivě: řady se ke spodu zvyšují, spáry se sbíhají ke středu
    y = fy; hrow = 6; row = 0
    vpx = BW / 2
    while y < BH:
        h = min(hrow, BH - y)
        for yy in range(y, y + h):
            spread = 1 + (yy - fy) / 40.0
            for x in range(BW):
                u = (x - vpx) / (18 * spread) + (0.5 if row % 2 else 0)
                edge = abs(u - round(u)) * 18 * spread < 0.6
                v = 0.40 - 0.04 * row + rr.normal(0, 0.03) + (0.06 if yy == y else 0)
                c = MORTAR if (yy == y or edge) else ramp_at(STONE, v, x, yy)
                img[yy, x, :3] = c; img[yy, x, 3] = 255
        y += h; hrow += 2; row += 1
    # křídový alchymistický kruh (elipsa v perspektivě) se znaky – slabě svítí tyrkysově
    cx, cy = CORE_X + CAUL_X + CW / 2, fy + 34
    for rx, ry, k in ((70, 20, 0.55), (60, 16, 0.4)):
        for a in np.linspace(0, 2 * math.pi, 900):
            x = cx + rx * math.cos(a); yy = cy + ry * math.sin(a)
            if yy > fy + 2: blend(img, x, yy, (150, 220, 210), k)
    for i in range(12):                                                 # runy mezi kružnicemi
        a = i / 12 * 2 * math.pi
        x = cx + 65 * math.cos(a); yy = cy + 18 * math.sin(a)
        if yy > fy + 3:
            for (dx, dy) in ((0, 0), (1, 0), (0, -1), (-1, 1)) if i % 2 else ((0, 0), (0, -1), (1, -1), (1, 1)):
                blend(img, x + dx, yy + dy, (170, 236, 220), 0.6)
    for a in (0.0, 2.094, 4.189):                                       # trojúhelník uvnitř
        b = a + 2.094
        for t in np.linspace(0, 1, 120):
            x = cx + 56 * ((1 - t) * math.cos(a) + t * math.cos(b)); yy = cy + 15 * ((1 - t) * math.sin(a) + t * math.sin(b))
            if yy > fy + 2: blend(img, x, yy, (140, 210, 200), 0.35)
    # ohniště: kamenný kruh a polena pod kotlem
    ox, oy = CORE_X + CAUL_X + CW / 2, CORE_Y + CAUL_Y + CH + 2
    for i in range(11):
        a = math.pi * (0.05 + 0.9 * i / 10)
        sx = ox + 26 * math.cos(a); sy = oy + 4 + 5 * math.sin(a) * -1 + 3
        for dy in range(-2, 2):
            for dx in range(-3, 3):
                if dx * dx / 9 + dy * dy / 4 <= 1:
                    v = 0.55 - 0.08 * dy - 0.05 * dx
                    put(img, sx + dx, sy + dy, ramp_at(STONE, v, int(sx + dx), int(sy + dy)))
    for (x0, x1, yy) in ((ox - 16, ox + 12, oy + 3), (ox - 10, ox + 18, oy + 5)):
        for x in range(int(x0), int(x1)):
            for dy in range(0, 3):
                put(img, x, yy + dy, WOOD[[3, 2, 0][dy]])
        put(img, x0, yy + 1, (190, 140, 90)); put(img, x1 - 1, yy + 1, (120, 80, 50))
    # popel a žhavé uhlíky
    for _ in range(24):
        x = ox + rr.normal(0, 8); yy = oy + 7 + abs(rr.normal(0, 1.2))
        put(img, x, yy, (90, 80, 86) if rr.uniform() < 0.6 else (220, 120, 200))


def pedestal(img, cx, top):
    """Kamenný sloupek se zlatou hlavicí: patka, kanelovaný dřík (válec – světlo zleva), hlavice se zlatou deskou
    a mělkým lůžkem. Na něm se vznáší relikvie."""
    def cyl(x, x0, x1):                                                 # 0..1 světlo na válci
        u = (x + 0.5 - (x0 + x1) / 2) / ((x1 - x0) / 2)
        return float(np.clip(0.62 - 0.5 * u - 0.25 * u * u, 0, 1))
    # hlavice: zlatá deska (3) + kamenná hlavice (2)
    for y in range(top, top + 3):
        for x in range(cx - 11, cx + 11):
            v = cyl(x, cx - 11, cx + 11) * [1.1, 0.85, 0.55][y - top] + 0.1
            put(img, x, y, ramp_at(BRASS, v, x, y, dither=False))
    for x in range(cx - 7, cx + 7): put(img, x, top, BRASS[2] if abs(x - cx) < 6 else BRASS[3])    # lůžko
    put(img, cx - 9, top, BRASS[4]); put(img, cx - 8, top, BRASS[4])
    for y in range(top + 3, top + 5):
        for x in range(cx - 9, cx + 9):
            put(img, x, y, ramp_at(STONE, cyl(x, cx - 9, cx + 9) * 0.9 + 0.1 - 0.15 * (y - top - 3), x, y, dither=False))
    # dřík s kanelurami
    for y in range(top + 5, top + 15):
        for x in range(cx - 6, cx + 6):
            v = cyl(x, cx - 6, cx + 6) * 0.95 + 0.05
            if (x - cx) % 3 == 0: v -= 0.18
            put(img, x, y, ramp_at(STONE, v, x, y, dither=False))
    # patka
    for y in range(top + 15, top + 19):
        w = 8 + (y - top - 15)
        for x in range(cx - w, cx + w):
            put(img, x, y, ramp_at(STONE, cyl(x, cx - w, cx + w) * 0.85 + 0.12 - 0.08 * (y - top - 15), x, y, dither=False))
    for x in range(cx - 11, cx + 11): put(img, x, top + 15, STONE[5] if x < cx else STONE[4])
    # tmavý obrys siluety (jen vnější hrany) a stín na podlaze
    for y in range(top, top + 19):
        row = [x for x in range(cx - 13, cx + 13) if img[y, x, 3] > 0 and not (img[y, x, :3] < 0).any()]
    for x in range(cx - 13, cx + 15):
        blend(img, x, top + 19, (8, 6, 12), 0.65); blend(img, x + 2, top + 20, (8, 6, 12), 0.35)


# ════════════════════════════════════════════════════════════════════════════
#  STRANY: KNIHY POD OKNEM, DESTILACE VPRAVO
# ════════════════════════════════════════════════════════════════════════════
def books(img, x0, base, rr):
    cols = [(110, 40, 46), (40, 70, 90), (90, 80, 40), (60, 40, 90), (40, 80, 54), (120, 70, 40)]
    x = x0
    for i in range(7):
        w = int(rr.integers(3, 6)); h = int(rr.integers(14, 22))
        tilt = 1 if i == 4 else 0
        c = np.array(cols[i % len(cols)], np.float32)
        for y in range(base - h, base):
            for dx in range(w):
                xx = x + dx + (tilt * (base - y) // 6)
                v = 1.15 if dx == 0 else (0.7 if dx == w - 1 else 1.0)
                put(img, xx, y, np.clip(c * v, 0, 255))
            if (y - (base - h)) in (3, h - 4):
                for dx in range(w): put(img, x + dx + (tilt * (base - y) // 6), y, BRASS[3])
        x += w + (1 if tilt else 0)
    # ležící kniha nahoře a lebka
    for y in range(base - 26, base - 22):
        for xx in range(x0 + 1, x0 + 18): put(img, xx, y, (120, 40, 40) if y > base - 25 else (200, 180, 150))
    sx, sy = x0 + 10, base - 31
    for dy in range(-4, 4):
        for dx in range(-4, 5):
            if dx * dx / 16 + dy * dy / 14 <= 1:
                put(img, sx + dx, sy + dy, mix((150, 140, 130), (236, 228, 210), np.clip(0.7 - dx * 0.1 - dy * 0.08, 0, 1)))
    for (dx, dy) in ((-2, 0), (1, 0)): put(img, sx + dx, sy + dy, (30, 20, 26)); put(img, sx + dx + 1, sy + dy, (30, 20, 26))
    for dx in range(-2, 3, 2): put(img, sx + dx, sy + 3, (60, 50, 50))


def still(img, x0, base, rr):
    """Destilační kolona: měděný kotlík na kamínkách, kolona, trubka do baňky s modrou kapalinou."""
    cx = x0 + 14
    for dy in range(-9, 9):                                             # měděná báň
        for dx in range(-10, 11):
            if dx * dx / 100 + dy * dy / 81 <= 1 and base - 16 + dy < base - 6:
                v = 0.7 - 0.06 * dx - 0.05 * dy
                put(img, cx + dx, base - 16 + dy, ramp_at(COPPER, v, cx + dx, base - 16 + dy))
    for y in range(base - 6, base):                                     # podstavec s ohníčkem
        for dx in range(-8, 9):
            put(img, cx + dx, y, IRON[2 if abs(dx) < 7 else 1])
    for dx in (-3, 0, 3): put(img, cx + dx, base - 4, (240, 150, 220)); put(img, cx + dx, base - 5, (255, 220, 250))
    for y in range(base - 60, base - 24):                               # kolona
        for dx in range(-2, 3):
            put(img, cx + dx, y, ramp_at(COPPER, 0.75 - 0.15 * dx, cx + dx, y))
        if y % 9 == 0:
            for dx in range(-3, 4): put(img, cx + dx, y, BRASS[3])
    # trubka (had) šikmo doleva dolů do baňky
    for t in np.linspace(0, 1, 60):
        x = cx - 2 - t * 22; y = base - 58 + t * 30 + 6 * math.sin(t * math.pi)
        put(img, x, y, COPPER[3]); put(img, x, y + 1, COPPER[1])
    bx, by = cx - 26, base - 12
    for dy in range(-7, 8):
        for dx in range(-7, 8):
            if dx * dx + dy * dy <= 49:
                if dy > -1: put(img, bx + dx, by + dy, ramp_at([(20, 40, 80), (40, 90, 160), (90, 170, 230), (180, 230, 255)], 0.6 - 0.07 * dx - 0.05 * dy, bx + dx, by + dy))
                else: put(img, bx + dx, by + dy, (54, 62, 86) if dx * dx + dy * dy > 30 else (40, 44, 64))
    for y in range(by - 14, by - 6):
        put(img, bx, y, (120, 140, 170)); put(img, bx - 1, y, (70, 80, 110))
    put(img, bx - 3, by - 2, (230, 250, 255)); put(img, bx - 3, by - 1, (190, 230, 250))
    light(img, bx, by, 18, (20, 60, 110), 0.6)


def cobweb(img, x0, y0, size, flip=False):
    for k in range(6):
        a = k / 5 * (math.pi / 2)
        for t in range(size):
            x = x0 + (-1 if flip else 1) * t * math.cos(a); y = y0 + t * math.sin(a)
            blend(img, x, y, (190, 190, 200), 0.35)
    for r in range(4, size, 4):
        for a in np.linspace(0, math.pi / 2, 30):
            x = x0 + (-1 if flip else 1) * r * math.cos(a); y = y0 + r * math.sin(a) + 1.2 * math.sin(a * 6)
            blend(img, x, y, (190, 190, 200), 0.28)


def background():
    rr = np.random.default_rng(2125)
    img = rgba(BH, BW)
    fy = CORE_Y + FLOOR_Y
    tower_wall(img, rr, fy - 3)
    # okno vlevo (viditelné, když je displej širší než jádro) a výklenek vpravo
    window(img, rr, 10, 70, 30, 120)
    ceiling(img, rr)
    shelves(img, rr)
    # svíčky na koncích polic (mimo místa na lahvičky)
    for r in (0, 2, 4):
        candle(img, CORE_X + 2, CORE_Y + plank_top(r) + 1, 6 + r % 3, rr)
    for r in (1, 3):
        candle(img, CORE_X + SW - 3, CORE_Y + plank_top(r) + 1, 5 + r, rr)
    # vlevo dole: knihy a lebka pod oknem, vpravo destilace a pavučina
    books(img, 8, fy - 1, rr)
    still(img, BW - 44, fy - 1, rr)
    cobweb(img, 0, 16, 22); cobweb(img, BW - 1, 16, 22, flip=True)
    floor(img, rr)
    for (cx, top) in PEDESTALS: pedestal(img, CORE_X + cx, CORE_Y + top)
    # světlo: kotel (zelenotyrkysová záře zespodu), svíčky už jsou, měsíc vlevo; vinětace do rohů
    kx, ky = CORE_X + CAUL_X + CW / 2, CORE_Y + CAUL_Y + 6
    light(img, kx, ky, 120, (20, 70, 64), 0.9, 1.3)
    tint(img, kx, ky + 30, 90, (30, 90, 80), 0.18)
    light(img, kx, ky + 40, 46, (90, 30, 90), 0.5)                     # růžový nádech od ohně pod kotlem
    yy, xx = np.mgrid[0:BH, 0:BW]
    d = np.hypot((xx - BW / 2) / (BW * 0.62), (yy - BH * 0.55) / (BH * 0.62))
    vig = np.clip(1.15 - 0.55 * d ** 2.2, 0.35, 1.0)
    img[:, :, :3] *= vig[..., None]
    img[:, :, 3] = 255
    return img


# ════════════════════════════════════════════════════════════════════════════
#  KOTEL A OHEŇ
# ════════════════════════════════════════════════════════════════════════════
def cauldron():
    """Litinový kotel 72 × 50: koule s tlustým okrajem, dvě ucha, nýtovaný pás, tři nožky. Hladina je průhledná
    (kreslí ji aplikace barvou varu) – v obrázku je jen vnitřní stín okraje."""
    img = rgba(CH, CW)
    cx = CW / 2
    rim_y, rim_rx, rim_ry = 11, 31, 7
    body_cy, body_rx, body_ry = 27, 33, 19
    for y in range(CH):
        for x in range(CW):
            dx = (x + 0.5 - cx) / body_rx; dy = (y + 0.5 - body_cy) / body_ry
            if dx * dx + dy * dy <= 1 and y > rim_y:
                nz = math.sqrt(max(0, 1 - dx * dx - dy * dy))
                lam = max(0, -0.55 * dx - 0.45 * dy + 0.7 * nz)
                v = 0.10 + 0.72 * lam ** 1.5
                spec = max(0, -0.62 * dx - 0.5 * dy + 0.6 * nz) ** 14                # lesklá skvrna vlevo nahoře
                v += 0.5 * spec
                c = ramp_at(IRON, v, x, y, dither=False)
                if dy > 0.25: c = mix(c, (130, 46, 140), min(0.6, 0.9 * (dy - 0.25) ** 1.1))    # růžový odlesk ohně zespodu
                if dy < -0.55: c = mix(c, (50, 150, 130), 0.5 * (-0.55 - dy) * 2.2)    # zelený odlesk varu pod okrajem
                if abs(dx) > 0.86: c = mix(c, (60, 110, 120), 0.35 * (abs(dx) - 0.86) * 6)  # studený okrajový obrys
                img[y, x, :3] = c; img[y, x, 3] = 255
    # nýtovaný pás
    band = body_cy - 2
    for x in range(CW):
        dx = (x + 0.5 - cx) / body_rx
        if abs(dx) < 0.98:
            yb = band + int(3 * (1 - dx * dx) ** 0.5) - 2
            for k in range(3):
                put(img, x, yb + k, IRON[[3, 2, 1][k]] if abs(dx) < 0.9 else IRON[1])
            if x % 7 == 3 and abs(dx) < 0.85:
                put(img, x, yb + 1, IRON[5]); put(img, x + 1, yb + 1, IRON[3])
    # vyrytý znak (pentagram – tečky) na čele
    for i in range(5):
        a = -math.pi / 2 + i * 2 * math.pi / 5
        put(img, cx + 6 * math.cos(a), body_cy + 8 + 5 * math.sin(a), (70, 150, 140))
    # okraj (torus): světlý horní oblouk, tmavý spodní
    for y in range(CH):
        for x in range(CW):
            dx = (x + 0.5 - cx) / (rim_rx + 4); dy = (y + 0.5 - rim_y) / (rim_ry + 4)
            din = ((x + 0.5 - cx) / (rim_rx - 1)) ** 2 + ((y + 0.5 - rim_y) / (rim_ry - 1)) ** 2
            if dx * dx + dy * dy <= 1 and din > 1:
                ang = math.atan2(y + 0.5 - rim_y, x + 0.5 - cx)
                top = -math.sin(ang)
                ring = 1 - (dx * dx + dy * dy)                                    # 0 vnější hrana .. 1 vnitřní
                v = 0.30 + 0.32 * top - 0.22 * math.cos(ang) + 0.25 * math.sin(ring * math.pi)
                c = ramp_at(IRON, v, x, y, dither=False)
                if top < -0.2 and ring > 0.4: c = mix(c, (60, 170, 150), 0.45)      # vnitřní hrana chytá světlo varu
                img[y, x, :3] = c; img[y, x, 3] = 255
            elif din <= 1:
                img[y, x, 3] = 0                                         # hladina: průhledná (kreslí aplikace)
    # vnitřní stín zadní stěny (horní půlka vnitřku): tmavý pás těsně pod okrajem
    for y in range(CH):
        for x in range(CW):
            din = ((x + 0.5 - cx) / (rim_rx - 1)) ** 2 + ((y + 0.5 - rim_y) / (rim_ry - 1)) ** 2
            if din <= 1 and y < rim_y - 1 and din > 0.55:
                img[y, x, :3] = IRON[0]; img[y, x, 3] = 255
    # ucha
    for side in (-1, 1):
        hx = cx + side * (body_rx + 1); hy = body_cy - 6
        for a in np.linspace(0, 2 * math.pi, 80):
            x = hx + 4 * math.cos(a) * side * 0.8; y = hy + 5 * math.sin(a)
            put(img, x, y, IRON[4] if math.sin(a) < 0 else IRON[2])
        put(img, hx, hy - 5, IRON[5])
    # nožky
    for lx in (cx - 20, cx, cx + 20):
        for y in range(body_cy + body_ry - 3, CH):
            for dx in range(-2, 3):
                put(img, lx + dx, y, IRON[3 if dx < 0 else 1])
        for dx in range(-3, 4): put(img, lx + dx, CH - 1, IRON[2])
    # odlesky: okraj vlevo nahoře, světlá skvrna na boku, zelený odraz varu na spodní straně okraje
    for x in range(int(cx - 18), int(cx - 6)): put(img, x, rim_y - rim_ry - 2, IRON[5])
    for (x, y) in ((cx - 22, body_cy - 6), (cx - 21, body_cy - 7), (cx - 23, body_cy - 4), (cx - 20, body_cy - 7)):
        put(img, x, y, IRON[5])
    put(img, cx - 22, body_cy - 7, (190, 196, 210))
    for x in range(int(cx - 26), int(cx + 26)):
        u = (x - cx) / 30
        put(img, x, rim_y + rim_ry + 1, mix(IRON[3], (70, 170, 150), 0.5 * (1 - u * u)))
    return outline(img, (8, 6, 12))


def fire_frames():
    """Čarovný oheň: růžové a fialové jazyky s bílým jádrem (4 snímky 36 × 16)."""
    out = []
    pal = [(70, 20, 90), (140, 40, 150), (220, 90, 200), (255, 170, 236), (255, 240, 252)]
    for f in range(4):
        img = rgba(16, 36)
        rr = np.random.default_rng(300 + f)
        for x in range(36):
            hgt = 6 + 7 * abs(math.sin(x * 0.42 + f * 1.4)) * (1 - abs(x - 18) / 22) + rr.uniform(0, 2)
            for y in range(16):
                d = (15 - y) / max(1, hgt)
                if d < 1:
                    v = 1 - d
                    v = v * (1 - abs(x - 18) / 26)
                    img[y, x, :3] = ramp_at(pal, v + 0.15, x, y); img[y, x, 3] = 255
        out.append(img)
    return out


def lock_overlay():
    """Zamčené místo na polici (24 × 32): pavučina napnutá z horního rohu, prach na prkně a malý zámeček na řetízku."""
    img = rgba(32, 24)
    ox, oy = 23, 1
    for k in range(6):                                                   # paprsky z rohu
        a = math.pi / 2 + k / 5 * (math.pi / 2 - 0.15)
        for t in np.linspace(0, 26, 70):
            put(img, ox + t * math.cos(a), oy + t * math.sin(a), (196, 192, 210), 120)
    for r in (6, 11, 16, 21):                                            # prověšené kruhy
        pts = [(ox + r * math.cos(math.pi / 2 + k / 5 * (math.pi / 2 - 0.15)), oy + r * math.sin(math.pi / 2 + k / 5 * (math.pi / 2 - 0.15))) for k in range(6)]
        for (a, b) in zip(pts, pts[1:]):
            for t in np.linspace(0, 1, 16):
                sag = 1.2 * math.sin(t * math.pi)
                put(img, a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t + sag, (196, 192, 210), 100)
    for x in range(1, 23):                                               # prach na prkně
        put(img, x, 31, (150, 140, 136), 140 if x % 3 else 190)
        if x % 4 == 1: put(img, x, 30, (150, 140, 136), 110)
    # zámeček na řetízku
    for y in range(8, 16): put(img, 9, y, (120, 110, 100), 200)
    for y in range(16, 22):
        for x in range(6, 13):
            v = 0.8 - 0.1 * (x - 6) - 0.06 * (y - 16)
            put(img, x, y, ramp_at(BRASS, v, x, y, dither=False))
    for (x, y) in ((7, 15), (8, 14), (9, 14), (10, 14), (11, 15)): put(img, x, y, BRASS[2])
    put(img, 9, 18, BRASS[0]); put(img, 9, 19, BRASS[0])
    return img


def save(img, name):
    a = np.clip(img, 0, 255).astype(np.uint8)
    Image.fromarray(a, "RGBA").save(os.path.join(OUT, name))
    return a


def main():
    bg = save(background(), "alch_bg.png")
    save(cauldron(), "alch_cauldron.png")
    fr = fire_frames()
    strip = rgba(16, 36 * 4)
    for i, f in enumerate(fr): strip[:, i * 36:(i + 1) * 36] = f
    save(strip, "alch_fire.png")
    import alch_flasks as A
    fl = np.zeros((32, 24 * 20, 4), np.uint8)
    for i, t in enumerate(A.TIERS): fl[:, i * 24:(i + 1) * 24] = t()
    Image.fromarray(fl, "RGBA").save(os.path.join(OUT, "alch_flasks.png"))
    save(lock_overlay(), "alch_lock.png")
    import alch_icons as I
    ic = np.zeros((20, 20 * len(I.ICONS), 4), np.uint8)
    for i, f in enumerate(I.ICONS): ic[:, i * 20:(i + 1) * 20] = f()
    Image.fromarray(ic, "RGBA").save(os.path.join(OUT, "alch_icons.png"))
    rl = np.zeros((32, 32 * len(I.RELICS), 4), np.uint8)
    for i, f in enumerate(I.RELICS): rl[:, i * 32:(i + 1) * 32] = f()
    Image.fromarray(rl, "RGBA").save(os.path.join(OUT, "alch_relics.png"))
    Image.fromarray(I.elixir_of_life(), "RGBA").save(os.path.join(OUT, "alch_elixir.png"))
    print("candles", CANDLE_POS)


if __name__ == "__main__":
    main()
