"""
Použití:  python tools/mapgen/gen_excavation.py
Výstup:   app/src/main/res/drawable-nodpi/excavation_bg.png (144 × 300)

Scéna aktivní vykopávky Archeologie (docs/adr/0123) – „Sonda za soumraku“:
- nahoře soumrak nad Písečnou hrobkou: nebe od fialové do rudo-oranžové, slunce v prachovém oparu, dvě vrstvy
  sloupových skal (vzdálená fialová, bližší rudá s nasvícenými hranami) a proti nebi obří žebra a lebka Prastarého;
- uprostřed sonda ve 3/4 pohledu: zadní stěna se stratigrafií (navátý písek, okr, rudý jíl, tmavá hlína) a v ní
  zarostlé kamínky, střepy a kůstka; horní hrana zpevněná prkny s kolíky, boční stěny, v pravém rohu žebřík;
  dno sondy (tvrdý šedohnědý jíl) – hlínu ve vrstvách jako kvádry kreslí hra (ExcavationView);
- kolem a dole pracoviště: duny s čeřinami, rohož s nářadím, pruhované měřítko, rozsvícená lampa se září, síto na
  trojnožce s kuželem písku, bedny se štítky, podnos s nálezy, vědro na provaze.
Světlo dopadá zleva shora (slunce vlevo), stíny padají doprava dolů.
"""
import math, os, sys
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
for d in ("ashplain", "orchard", "tomb"):
    sys.path.insert(0, os.path.join(HERE, d))
import pix  # noqa: E402
from pix import Spr, c, outline, blobs  # noqa: E402

ROOT = os.path.join(HERE, "..", "..")
W, H = 144, 300
PIT_X, PIT_Y, CELL, COLS, ROWS = 16, 104, 16, 7, 9
PX1, PY1 = PIT_X + COLS * CELL, PIT_Y + ROWS * CELL
WALL = 16                                    # výška zadní stěny sondy
HORIZON = 64
OUT = c(0x1E100A)

rng = np.random.default_rng(11)
img = np.zeros((H, W, 4), np.uint8); img[:, :, 3] = 255
yy, xx = np.mgrid[0:H, 0:W]


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def blend(y, x, col, a):
    if 0 <= y < H and 0 <= x < W:
        img[y, x, :3] = (img[y, x, :3] * (1 - a) + np.array(col[:3]) * a).astype(np.uint8)


BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16.0

# ── nebe: soumrak, dithrované pásy (pixel art, žádný hladký přechod) ──
SKY = [(0x2A, 0x18, 0x3A), (0x46, 0x22, 0x4A), (0x6E, 0x2C, 0x4E), (0x9E, 0x3C, 0x48), (0xC8, 0x5A, 0x3C), (0xE8, 0x86, 0x48), (0xF6, 0xB4, 0x6A)]
for y in range(HORIZON):
    t = (y / HORIZON) ** 0.85 * (len(SKY) - 1)
    k = int(t); f = t - k
    for x in range(W):
        idx = k + (1 if f > BAYER[y % 4, x % 4] and k + 1 < len(SKY) else 0)
        img[y, x, :3] = SKY[idx]
# slunce vlevo za skalami, záře a paprsky v oparu
SUN = (26, 50)
for y in range(HORIZON):
    for x in range(W):
        d = math.hypot(x - SUN[0], (y - SUN[1]) * 1.2)
        if d < 9: img[y, x, :3] = (0xFF, 0xEC, 0xB8) if d < 7 else (0xFF, 0xD2, 0x8A)
        elif d < 34:
            a = (1 - d / 34) ** 2 * 0.55
            if a > BAYER[y % 4, x % 4] * 0.6: blend(y, x, (0xFF, 0xC8, 0x80), a)
# protáhlé mraky prosvícené zespodu (shluky dithrovaných elips)
for (cx, cy, rx, ry) in ((96, 12, 26, 3.4), (124, 18, 18, 2.6), (40, 22, 22, 2.8), (70, 30, 30, 2.4), (8, 8, 16, 2.2)):
    for y in range(int(cy - ry - 1), int(cy + ry + 2)):
        for x in range(int(cx - rx - 2), int(cx + rx + 3)):
            d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
            if d <= 1 and 0 <= y < HORIZON and 0 <= x < W:
                under = y > cy + ry * 0.2
                a = 0.75 if d < 0.6 else 0.45
                if a > BAYER[y % 4, x % 4] * 0.9:
                    blend(y, x, (0xFF, 0xC0, 0x80) if under else (0x7A, 0x34, 0x5A), a)

# ── vzdálené skály (fialové), bližší sloupové skály (rudé, nasvícené hrany) ──
def ridge(base, amp, seed, freq):
    r = np.random.default_rng(seed)
    ph = r.uniform(0, 6, 4)
    return [base - amp * (0.5 + 0.25 * math.sin(x / freq + ph[0]) + 0.15 * math.sin(x / (freq * 0.37) + ph[1]) + 0.1 * math.sin(x / 3.1 + ph[2])) for x in range(W)]


far = ridge(HORIZON - 6, 18, 3, 13)
for x in range(W):
    for y in range(int(far[x]), HORIZON + 4):
        img[y, x, :3] = (0x6A, 0x34, 0x52) if y > far[x] + 1 else (0x8E, 0x48, 0x5E)
# bližší skály jako sloupy různé výšky
x = 0
cols = []
while x < W:
    w = int(rng.integers(5, 11)); top = HORIZON - int(rng.integers(2, 20))
    if 60 < x < 92: top = HORIZON - int(rng.integers(0, 5))           # průhled na žebra
    cols.append((x, w, top)); x += w
for (x0, w, top) in cols:
    for xx_ in range(x0, min(W, x0 + w)):
        t = (xx_ - x0) / max(1, w - 1)
        for y in range(top + int(2 * math.sin(xx_)), HORIZON + 10):
            k = 0 if t > 0.75 else 1 if t > 0.4 else 2
            img[y, xx_, :3] = [(0x4A, 0x20, 0x1E), (0x6E, 0x30, 0x26), (0x9A, 0x48, 0x30)][k]
            if y == top + int(2 * math.sin(xx_)): img[y, xx_, :3] = (0xD8, 0x7A, 0x48) if t < 0.5 else (0x9A, 0x48, 0x30)
        if xx_ == x0:
            for y in range(top, HORIZON + 10): img[y, xx_, :3] = (0x3A, 0x18, 0x18)
# obří žebra a lebka Prastarého proti nebi (silueta s okrajovým světlem zleva)
RIB = (0x3E, 0x24, 0x2A); RIM = (0xF4, 0xC0, 0x8A)
for k, cx in enumerate((70, 80, 90, 100)):
    for i in range(40):
        t = i / 39
        x = cx + 10 * math.sin(t * math.pi * 0.6) + 2 * k
        y = HORIZON - 2 - (26 - 3 * k) * math.sin(t * math.pi * 0.55)
        w = 2.2 - 1.4 * t
        for dx in np.arange(-w, w + 0.1, 0.5):
            xi, yi = int(x + dx), int(y)
            if 0 <= xi < W and 0 <= yi < H:
                img[yi, xi, :3] = RIM if dx < -w + 0.6 else RIB
for y in range(HORIZON - 14, HORIZON + 2):                               # lebka vpravo
    for x in range(108, 136):
        dx, dy = (x - 121) / 13, (y - (HORIZON - 4)) / 9
        if dx * dx + dy * dy <= 1:
            img[y, x, :3] = RIM if dx < -0.75 and dy < 0.3 else RIB
for (x, y) in ((116, HORIZON - 7), (117, HORIZON - 7), (116, HORIZON - 6)):
    img[y, x, :3] = (0x1E, 0x0E, 0x12)

# ── písek: duny s čeřinami, stínované podle sklonu ──
SAND = [(0x7A, 0x3E, 0x26), (0x9C, 0x58, 0x32), (0xB8, 0x70, 0x3E), (0xCE, 0x88, 0x4C), (0xE0, 0xA2, 0x62), (0xEE, 0xBE, 0x82), (0xF8, 0xD8, 0xA6)]
dune = lambda x, y: 4 * math.sin(x / 23 + y / 41) + 3 * math.sin(x / 11 - y / 17) + 2 * math.sin((x + y) / 7.0)
for y in range(HORIZON, H):
    depth = (y - HORIZON) / (H - HORIZON)
    for x in range(W):
        if img[y, x, 0] < 0xC0 and y < HORIZON + 10 and img[y, x, :3].tolist() != list(SAND[0]) and y < HORIZON + 6: pass
        g = dune(x, y + 1) - dune(x, y - 1) + 0.6 * (dune(x + 1, y) - dune(x - 1, y))
        k = 3 + (1 if g < -0.4 else -1 if g > 0.5 else 0)
        rip = math.sin(x * 0.5 + y * 1.25 + 1.6 * math.sin(x / 13))
        if rip > 0.82: k += 1
        elif rip < -0.86: k -= 1
        if (x * 7 + y * 13) % 41 == 0: k -= 1
        k = max(0, min(6, k - (1 if depth < 0.08 else 0)))
        img[y, x, :3] = SAND[k]
# přechod mezi skalami a pískem: opar
for y in range(HORIZON - 4, HORIZON + 14):
    a = 0.4 * (1 - abs(y - HORIZON - 3) / 12)
    for x in range(W):
        if a > BAYER[y % 4, x % 4] * 0.7: blend(y, x, (0xF0, 0xA8, 0x70), max(0, a))

# ── sonda ──
STRATA = [(0xE8, 0xB8, 0x78), (0xC8, 0x8A, 0x4A), (0xA4, 0x56, 0x3A), (0x6E, 0x3A, 0x2A), (0x4A, 0x30, 0x26)]
# zadní stěna: vrstvy v pruzích, v nich kamínky, střep a kůstka; nasvícená zleva, k pravé straně tmavne
for y in range(PIT_Y - WALL, PIT_Y):
    band = min(4, (y - (PIT_Y - WALL)) * 5 // WALL)
    for x in range(PIT_X, PX1):
        wav = int(1.2 * math.sin(x / 6 + band))
        b = max(0, min(4, (y - (PIT_Y - WALL) + wav) * 5 // WALL))
        col = np.array(STRATA[b], float)
        col *= 0.92 - 0.2 * (x - PIT_X) / (PX1 - PIT_X)
        if (x * 5 + y * 3) % 13 == 0: col *= 0.8
        img[y, x, :3] = col.astype(np.uint8)
    if band == 4:
        for x in range(PIT_X, PX1): img[y, x, :3] = (img[y, x, :3] * 0.7).astype(np.uint8)    # stín u dna
for (x, y, kind) in ((24, PIT_Y - 8, "stone"), (41, PIT_Y - 11, "shard"), (63, PIT_Y - 5, "bone"), (86, PIT_Y - 9, "stone"),
                     (101, PIT_Y - 4, "stone"), (114, PIT_Y - 12, "shard")):
    if kind == "stone":
        for (dx, dy, cc) in ((0, 0, (0x8A, 0x80, 0x76)), (1, 0, (0x6A, 0x62, 0x5A)), (0, 1, (0x5A, 0x52, 0x4C)), (1, 1, (0x4A, 0x44, 0x40)), (-1, 0, (0xA8, 0x9E, 0x90))):
            img[y + dy, x + dx, :3] = cc
    elif kind == "shard":
        for (dx, dy, cc) in ((0, 0, (0xD8, 0x80, 0x48)), (1, 0, (0xB0, 0x52, 0x2E)), (2, 1, (0x8A, 0x3A, 0x22)), (1, 1, (0x2A, 0x50, 0xC0))):
            img[y + dy, x + dx, :3] = cc
    else:
        for dx in range(5): img[y, x + dx, :3] = (0xF0, 0xE8, 0xD6) if dx % 4 else (0xD6, 0xCC, 0xBC)
        img[y + 1, x + 1, :3] = (0xB4, 0xA8, 0x9A); img[y + 1, x + 3, :3] = (0xB4, 0xA8, 0x9A)
# boční stěny (zkosené) – levá nasvícená, pravá ve stínu
for y in range(PIT_Y - WALL, PY1):
    t = (y - (PIT_Y - WALL)) / (PY1 - PIT_Y + WALL)
    for k in range(4):
        b = min(4, int(t * 5 + k * 0.3))
        img[y, PIT_X - 4 + k, :3] = (np.array(STRATA[b]) * (1.0 - 0.06 * (3 - k))).astype(np.uint8)
        img[y, PX1 + k, :3] = (np.array(STRATA[b]) * (0.55 - 0.05 * k)).astype(np.uint8)
# dno sondy: tvrdý jíl s jemnou texturou
FLOOR = [(0x3A, 0x28, 0x22), (0x4A, 0x34, 0x2A), (0x58, 0x40, 0x32), (0x66, 0x4C, 0x3C)]
for y in range(PIT_Y, PY1):
    for x in range(PIT_X, PX1):
        n = (x * 7 + y * 11) % 23
        k = 1 if n > 6 else 0 if n > 2 else 2
        if (x * 3 + y * 5) % 37 == 0: k = 3
        img[y, x, :3] = FLOOR[k]
# přední (jižní) hrana sondy: světlý okraj písku, přes který se díváme dovnitř
for x in range(PIT_X - 4, PX1 + 4):
    img[PY1, x, :3] = SAND[6]; img[PY1 + 1, x, :3] = SAND[5]; img[PY1 + 2, x, :3] = SAND[4]
# horní hrana: prkna zpevnění s hřebíky a kolíky
for x in range(PIT_X - 6, PX1 + 6):
    for y in range(PIT_Y - WALL - 4, PIT_Y - WALL):
        plank = (x - PIT_X + 6) // 18
        k = y - (PIT_Y - WALL - 4)
        col = [(0xB0, 0x84, 0x58), (0x8E, 0x66, 0x40), (0x74, 0x50, 0x32), (0x4A, 0x30, 0x1E)][k]
        if (x - PIT_X + 6) % 18 == 0: col = (0x3A, 0x24, 0x16)
        if (x * 3 + plank * 7) % 11 == 0 and k == 1: col = (0x7E, 0x58, 0x38)
        img[y, x, :3] = col
    if (x - PIT_X + 6) % 18 == 3: img[PIT_Y - WALL - 3, x, :3] = (0xC8, 0xC0, 0xB0)
# stín horní hrany a prken na dno
for y in range(PIT_Y, PIT_Y + 6):
    for x in range(PIT_X, PX1):
        img[y, x, :3] = (img[y, x, :3] * (0.55 + 0.075 * (y - PIT_Y))).astype(np.uint8)
for y in range(PIT_Y, PY1):                                                # stín levé stěny
    for x in range(PIT_X, PIT_X + 3):
        img[y, x, :3] = (img[y, x, :3] * (0.7 + 0.1 * (x - PIT_X))).astype(np.uint8)

placed = []


def put(spr, x, y, shadow=True):
    placed.append((spr, x, y, shadow))


def peg(label=None):
    s = Spr(8, 16)
    s.rect(3, 5, 4, 15, c(0x86603C)); s.vline(3, 5, 15, c(0xB08458)); s.vline(4, 5, 15, c(0x5A3E26))
    s.rect(1, 1, 6, 4, c(0xF4E8C8)); s.hline(1, 6, 1, c(0xFFFFF0)); s.hline(1, 6, 4, c(0xC8B89A))
    if label: s.px(3, 2, c(0x8A2420)); s.px(4, 3, c(0x8A2420))
    return outline(s, OUT)


def ladder():
    s = Spr(18, 44)
    for x0 in (2, 13):
        for y in range(44):
            xx_ = x0 + int((44 - y) * 0.05)
            s.px(xx_, y, c(0xB08458)); s.px(xx_ + 1, y, c(0x86603C)); s.px(xx_ + 2, y, c(0x5A3E26))
    for y in range(4, 42, 7):
        for x in range(4, 15):
            s.px(x, y, c(0xA07848)); s.px(x, y + 1, c(0x5A3E26))
    return outline(s, OUT)


def scale_bar():
    """Pruhované archeologické měřítko (černo-bílé dílky) – leží šikmo na rohoži."""
    s = Spr(40, 10)
    for i in range(36):
        x = 2 + i; y = 6 - i // 7
        white = (i // 6) % 2 == 0
        s.px(x, y, c(0xF4F0E6) if white else c(0x2A2420)); s.px(x, y + 1, c(0xD8D2C4) if white else c(0x1A1614)); s.px(x, y + 2, c(0x6A645C))
    return outline(s, OUT)


def mat():
    """Rohož na klečení – tkaná, rudo-okrová s geometrickým vzorem a třásněmi."""
    s = Spr(74, 28)
    for y in range(2, 26):
        for x in range(3, 71):
            band = (y - 2) // 4
            col = [c(0x9A2E24), c(0xC8743A), c(0x6E1E1C), c(0xE0A050), c(0x9A2E24), c(0x5A2A3A)][band % 6]
            if (x + y) % 6 == 0 and band % 2 == 1: col = c(0xF0D8A0)
            if (x // 4 + y // 4) % 5 == 0 and band % 3 == 2: col = c(0x2A4A6A)
            s.px(x, y, col)
    for y in range(2, 26, 2):
        s.px(1, y, c(0xE0C890)); s.px(2, y, c(0xC8A870)); s.px(71, y, c(0xC8A870)); s.px(72, y, c(0xE0C890))
    return outline(s, OUT)


def trowel():
    s = Spr(22, 10)
    for i in range(9): s.px(1 + i, 6 - i // 3, c(0x8A5A30)); s.px(1 + i, 7 - i // 3, c(0x5A3A1E))
    s.rect(9, 3, 11, 4, c(0x9A9088))
    for y in range(9):
        for x in range(11, 21):
            if abs((x - 15.5) / 5.2) + abs((y - 3.5) / 3.6) <= 1: s.px(x, y, c(0xC8C4BC) if y < 3 else c(0x8E8880) if y > 4 else c(0xAAA49C))
    s.px(14, 1, c(0xFFFFFF))
    return outline(s, OUT)


def brush_tool():
    s = Spr(20, 8)
    for i in range(11): s.px(1 + i, 4, c(0xC89A60)); s.px(1 + i, 5, c(0x8A6038))
    s.rect(12, 3, 13, 6, c(0xC8924A))
    for y in range(1, 8):
        for x in range(14, 19):
            if abs(y - 4) <= (x - 13): s.px(x, y, c(0xE2BC7C) if (x + y) % 2 else c(0xB8864C))
    return outline(s, OUT)


def notebook():
    s = Spr(28, 20)
    s.rect(1, 1, 26, 18, c(0x6E3A22)); s.rect(2, 2, 13, 17, c(0xEDE0C0)); s.rect(14, 2, 25, 17, c(0xF6ECD4))
    s.vline(13, 1, 18, c(0x4A2616))
    for y in range(5, 16, 3): s.hline(4, 11, y, c(0xA89878))
    s.ellipse(19, 7, 4, 2.6, c(0x8A7A60)); s.ellipse(19, 7, 3, 1.6, c(0xF6ECD4)); s.line(16, 12, 23, 14, c(0x8A7A60))
    s.px(17, 13, c(0xC0302A)); s.px(22, 13, c(0xC0302A))
    s.line(21, 18, 27, 12, c(0xE8C048)); s.px(27, 12, c(0x2A2A2A))
    return outline(s, OUT)


def lamp():
    s = Spr(14, 20)
    s.rect(3, 6, 10, 17, c(0x3A2A22)); s.rect(4, 7, 9, 16, c(0xFFE09A)); s.rect(5, 9, 8, 14, c(0xFFF6D0)); s.px(6, 11, c(0xFFFFFF))
    s.hline(2, 11, 5, c(0x6A4C30)); s.hline(2, 11, 18, c(0x6A4C30)); s.hline(3, 10, 19, c(0x4A3420))
    for k in range(8): s.px(3 + k, 1 + abs(k - 4) // 2, c(0x6A4C30))
    return outline(s, OUT)


def sieve_tripod():
    s = Spr(30, 34)
    for (x0, x1) in ((4, 12), (26, 18), (15, 15)):
        s.line(x0, 33, x1, 10, c(0x7A5434)); s.line(x0 + 1, 33, x1 + 1, 10, c(0x4A3220))
    for y in range(4, 13):
        for x in range(2, 28):
            d = ((x - 15) / 13) ** 2 + ((y - 8) / 4.5) ** 2
            if d <= 1: s.px(x, y, c(0x9A7048) if d > 0.7 else (c(0x5E4A3A) if (x + y) % 2 else c(0xB09070)))
    s.hline(3, 27, 8, c(0xC8A070))
    for y in range(26, 34):                                             # kužel prosátého písku
        hw = (y - 25) * 1.4
        for x in range(int(15 - hw), int(15 + hw) + 1):
            s.px(x, y, c(0xF0C890) if x < 15 else c(0xC89058))
    return outline(s, OUT)


def crate(mark=True):
    s = Spr(20, 18)
    s.rect(1, 4, 18, 17, c(0x9A7046)); s.rect(1, 1, 18, 4, c(0xC8A070)); s.hline(1, 18, 1, c(0xE0C090))
    for x in (1, 9, 18): s.vline(x, 4, 17, c(0x6A4A2C))
    s.hline(1, 18, 10, c(0x6A4A2C))
    if mark:
        s.rect(4, 6, 7, 8, c(0xF4E8C8)); s.px(5, 7, c(0x2A2A2A)); s.px(6, 7, c(0x2A2A2A))
        s.rect(11, 12, 15, 14, c(0xF4E8C8)); s.hline(12, 14, 13, c(0xC0302A))
    s.ellipse(6, 2, 2, 1, c(0xD8804A)); s.ellipse(13, 2, 2, 1, c(0xF0E6D0))
    return outline(s, OUT)


def tray():
    s = Spr(30, 14)
    s.rect(1, 2, 28, 12, c(0x7A5434)); s.rect(2, 3, 27, 11, c(0xC8A070))
    for x in (10, 19): s.vline(x, 3, 11, c(0x7A5434))
    s.ellipse(6, 7, 2.5, 2, c(0xF0E6D0)); s.px(5, 6, c(0xFFFFFF))
    s.rect(13, 5, 16, 8, c(0xB0522E)); s.px(14, 6, c(0x2A50C0))
    s.ellipse(23, 7, 2.2, 2.2, c(0xC8924A)); s.px(22, 6, c(0xFFE0A0))
    for x0 in (3, 12, 21): s.rect(x0, 10, x0 + 4, 11, c(0xF4E8C8))
    return outline(s, OUT)


def bucket_rope():
    s = Spr(20, 22)
    for y in range(8, 21):
        hw = 6 + (20 - y) * 0.18
        for x in range(int(10 - hw), int(10 + hw) + 1):
            t = (x - (10 - hw)) / (2 * hw)
            s.px(x, y, c(0x9A9086) if t < 0.3 else c(0x766E64) if t < 0.75 else c(0x4E4842))
    s.ellipse(10, 9, 7, 2.6, c(0x3A342E)); s.ellipse(10, 9, 6, 2, c(0xE0A262)); s.px(8, 8, c(0xF8D8A6))
    for k in range(14): s.px(3 + k, 6 - int(4 * math.sin(k / 13 * math.pi)), c(0x6A645A))
    for y in range(0, 4): s.px(10, y, c(0xC8A870))
    return outline(s, OUT)


# rozestavení: kolíky v rozích a uprostřed hran sondy (přes prkna), žebřík v pravém zadním rohu
for (x, y, lab) in ((PIT_X - 7, PIT_Y - WALL - 14, True), (PX1 - 1, PIT_Y - WALL - 14, True), ((PIT_X + PX1) // 2 - 4, PIT_Y - WALL - 14, False),
                    (PIT_X - 7, PY1 - 10, True), (PX1 - 1, PY1 - 10, True), ((PIT_X + PX1) // 2 - 4, PY1 - 10, False)):
    put(peg(lab), x, y)
put(ladder(), PX1 - 20, PIT_Y - WALL - 18, shadow=False)
put(bucket_rope(), 2, 70); put(crate(), 22, 66)
# dole pracoviště: rohož (na ní hra kreslí lopatku a štětec – klepnutím se vybírají), měřítko, zápisník, síto
put(sieve_tripod(), 112, 254); put(mat(), 4, 258); put(scale_bar(), 8, 286, False); put(notebook(), 80, 268)
# lampa na prknech vpravo nahoře, podnos s nálezy vlevo
put(lamp(), 120, 62); put(tray(), 44, 74)
for (spr, x, y, sh) in placed:
    if sh: pix.shadow(img, x + spr.w / 2 + 3, y + spr.h - 1, spr.w * 0.45, 2.6, col=(70, 30, 16), k=0.45)
    pix.paste(img, spr, x, y)
# záře lampy na prknech a do sondy
for y in range(50, 130):
    for x in range(90, 144):
        d = math.hypot(x - 127, (y - 74) * 1.2)
        if d < 30:
            a = (1 - d / 30) ** 2 * 0.4
            if a > BAYER[y % 4, x % 4] * 0.5: blend(y, x, (0xFF, 0xD8, 0x8A), a)
# vinětace (teplé tmavnutí k okrajům) – pixelově dithrovaná
for y in range(HORIZON, H):
    for x in range(W):
        e = max(0.0, max(abs(x - W / 2) / (W / 2), abs(y - (H + HORIZON) / 2) / ((H - HORIZON) / 2)) - 0.78) / 0.22
        if e > BAYER[y % 4, x % 4]: img[y, x, :3] = (img[y, x, :3] * 0.82).astype(np.uint8)

Image.fromarray(img[:, :, :3]).save(os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi", "excavation_bg.png"))
print("ok", W, H)
