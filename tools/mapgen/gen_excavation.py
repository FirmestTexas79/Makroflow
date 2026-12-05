"""
Použití:  python tools/mapgen/gen_excavation.py
Výstup:   app/src/main/res/drawable-nodpi/excavation_bg*.png (144 × 300) – jedno prostředí na naleziště (THEMES, ADR 0142;
          tři pralesní – řeka, chrám, bok Prastarého – ADR 0153)

Scéna aktivní vykopávky Archeologie (docs/adr/0123, 0142) – společné pracoviště; nebe a dominanta podle naleziště (THEMES):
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

# ═════════ PROSTŘEDÍ PODLE NALEZIŠTĚ (docs/adr/0142) ═════════
# Každé naleziště má vlastní nebe / strop, dominantu na horizontu, barvu písku, vrstvy ve stěně sondy a světlo.
# Rozvržení (sonda, rohož, nářadí) je u všech stejné – hra do scény kreslí na pevná místa.

def sky_bands(pal, power=0.85, y0=0, y1=None):
    y1 = HORIZON if y1 is None else y1
    for y in range(y0, y1):
        t = ((y - y0) / max(1, y1 - y0)) ** power * (len(pal) - 1)
        k = int(t); f = t - k
        for x in range(W):
            idx = k + (1 if f > BAYER[y % 4, x % 4] and k + 1 < len(pal) else 0)
            img[y, x, :3] = pal[idx]


def sun(cx, cy, core, rim, glow, r=7, reach=34, k=0.55):
    for y in range(HORIZON):
        for x in range(W):
            d = math.hypot(x - cx, (y - cy) * 1.2)
            if d < r + 2: img[y, x, :3] = core if d < r else rim
            elif d < reach:
                a = (1 - d / reach) ** 2 * k
                if a > BAYER[y % 4, x % 4] * 0.6: blend(y, x, glow, a)


def clouds(spec, lit, dark, ymax=HORIZON):
    for (cx, cy, rx, ry) in spec:
        for y in range(int(cy - ry - 1), int(cy + ry + 2)):
            for x in range(int(cx - rx - 2), int(cx + rx + 3)):
                d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
                if d <= 1 and 0 <= y < ymax and 0 <= x < W:
                    a = 0.75 if d < 0.6 else 0.45
                    if a > BAYER[y % 4, x % 4] * 0.9: blend(y, x, lit if y > cy + ry * 0.2 else dark, a)


def far_ridge(base, amp, seed, freq, col, rim, depth=4):
    far = ridge(base, amp, seed, freq)
    for x in range(W):
        for y in range(int(far[x]), HORIZON + depth):
            img[y, x, :3] = col if y > far[x] + 1 else rim


def ridge(base, amp, seed, freq):
    r = np.random.default_rng(seed)
    ph = r.uniform(0, 6, 4)
    return [base - amp * (0.5 + 0.25 * math.sin(x / freq + ph[0]) + 0.15 * math.sin(x / (freq * 0.37) + ph[1]) + 0.1 * math.sin(x / 3.1 + ph[2])) for x in range(W)]


def shade_box(x0, y0, x1, y1, ramp, light_left=True):
    """Kvádr ve 3/4 pohledu: horní plocha nejsvětlejší, levá čelní střední, pravý okraj stín."""
    for y in range(y0, y1):
        for x in range(x0, x1):
            if not (0 <= x < W and 0 <= y < H): continue
            t = (x - x0) / max(1, x1 - x0 - 1)
            k = 2 if t < 0.55 else 1 if t < 0.85 else 0
            if y == y0: k = 4
            elif y == y0 + 1: k = 3
            img[y, x, :3] = ramp[k]
        if 0 <= x1 < W:
            for y in range(y0, y1): img[y, x1, :3] = ramp[0]


def stars(seed, n, ymax):
    r = np.random.default_rng(seed)
    for _ in range(n):
        x, y = int(r.integers(0, W)), int(r.integers(0, ymax))
        b = r.random()
        img[y, x, :3] = (0xFF, 0xF4, 0xD8) if b > 0.85 else (0xB8, 0xC4, 0xE8) if b > 0.4 else (0x7A, 0x86, 0xB0)
        if b > 0.93:
            for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if 0 <= x + dx < W and 0 <= y + dy < ymax: blend(y + dy, x + dx, (0xB8, 0xC4, 0xE8), 0.5)


# ── 1 · U Žeber: dopoledne v táboře pod obřím hrudníkem Prastarého ──
BONE = [(0x3A, 0x26, 0x2A), (0x7A, 0x62, 0x58), (0xB4, 0x9E, 0x86), (0xDC, 0xCC, 0xAE), (0xF4, 0xEA, 0xD0), (0xFF, 0xFA, 0xEC)]
TENT = [(0x5A, 0x1C, 0x1E), (0x9A, 0x30, 0x28), (0xD0, 0x5A, 0x3A), (0xF2, 0xE2, 0xC2), (0xC8, 0xB4, 0x92)]


def rib_arc(x0, y0, x1, y1, bend, w0, w1, steps=160):
    """Objemové žebro: kvadratický oblouk z [x0,y0] do [x1,y1], tloušťka w0→w1, světlo zleva shora (vzdálenostní pole)."""
    mx, my = (x0 + x1) / 2 + bend[0], (y0 + y1) / 2 + bend[1]
    t = np.linspace(0, 1, steps)
    px_ = (1 - t) ** 2 * x0 + 2 * (1 - t) * t * mx + t * t * x1
    py_ = (1 - t) ** 2 * y0 + 2 * (1 - t) * t * my + t * t * y1
    wr = w0 + (w1 - w0) * t
    ys, xs = np.mgrid[0:HORIZON + 24, 0:W].astype(np.float32) + 0.5
    dx = xs[..., None] - px_[None, None, :]; dy = ys[..., None] - py_[None, None, :]
    d = np.sqrt(dx * dx + dy * dy) / wr[None, None, :]
    k = d.argmin(axis=2)
    dn = np.take_along_axis(d, k[..., None], 2)[..., 0]
    ox = np.take_along_axis(dx, k[..., None], 2)[..., 0]; oy = np.take_along_axis(dy, k[..., None], 2)[..., 0]
    w = wr[k]
    for y, x in zip(*np.nonzero(dn <= 1.0)):
        if dn[y, x] > 1.0 - 0.9 / w[y, x]: img[y, x, :3] = BONE[0]; continue      # obrys
        n = (-ox[y, x] - oy[y, x]) / (w[y, x] * 1.2)
        kk = 5 if n > 0.62 else 4 if n > 0.2 else 3 if n > -0.25 else 2 if n > -0.6 else 1
        img[y, x, :3] = BONE[kk]


def sky_ribs():
    sky_bands([(0x3E, 0x88, 0xB8), (0x5C, 0xA2, 0xC4), (0x82, 0xBA, 0xC8), (0xAE, 0xCC, 0xC0), (0xD8, 0xD6, 0xAE), (0xF0, 0xD8, 0x9E), (0xFA, 0xE2, 0xB0)], 1.0)
    sun(112, 16, (0xFF, 0xFC, 0xE8), (0xFF, 0xEC, 0xB0), (0xFF, 0xF0, 0xC0), r=6, reach=32, k=0.5)
    clouds(((30, 14, 24, 2.2), (70, 26, 18, 1.8), (124, 34, 14, 1.4)), (0xFF, 0xFA, 0xEE), (0xC0, 0xD8, 0xE0))
    far_ridge(HORIZON - 4, 14, 71, 16, (0xB0, 0x64, 0x4A), (0xD4, 0x88, 0x5E))              # rudé stolové hory
    far_ridge(HORIZON + 2, 6, 72, 9, (0xC8, 0x80, 0x4E), (0xE6, 0xA8, 0x6C), depth=10)
    # tábor: stan se šňůrou praporků a vlajkou, kousek páteře v písku
    tx, ty = 40, HORIZON + 3
    for y in range(ty - 16, ty):
        hw = (y - (ty - 16)) * 1.1
        for x in range(int(tx - hw), int(tx + hw) + 1):
            if 0 <= x < W:
                stripe = ((x - tx) // 3) % 2
                img[y, x, :3] = TENT[3] if stripe else TENT[2]
                if x > tx: img[y, x, :3] = TENT[4] if stripe else TENT[1]          # stinná strana
        if 0 <= int(tx - hw) < W: img[y, int(tx - hw), :3] = TENT[0]
    for y in range(ty - 6, ty): img[y, tx, :3] = (0x2A, 0x16, 0x14)                    # vchod
    for y in range(ty - 26, ty - 15): img[y, tx, :3] = (0x5A, 0x3A, 0x22)
    for (dx, dy) in ((1, 0), (2, 0), (3, 0), (1, 1), (2, 1), (1, 2)): img[ty - 26 + dy, tx + dx, :3] = (0xE0, 0x40, 0x30)
    for i in range(30):                                                                   # šňůra s praporky
        x = tx + 2 + i; y = ty - 14 + int(4 * math.sin(i / 29 * math.pi))
        img[y, x, :3] = (0x5A, 0x3A, 0x22)
        if i % 5 == 2: img[y + 1, x, :3] = [(0xE0, 0x40, 0x30), (0xF4, 0xC4, 0x44), (0x2A, 0x6E, 0xC0)][(i // 5) % 3]
    for k in range(6):                                                                    # obratle páteře na horizontu
        cx = 70 + k * 7
        for y in range(HORIZON - 3, HORIZON + 3):
            for x in range(cx - 2, cx + 3):
                img[y, x, :3] = BONE[3] if x < cx and y < HORIZON else BONE[2] if y < HORIZON + 1 else BONE[1]
        img[HORIZON - 4, cx, :3] = BONE[4]; img[HORIZON - 5, cx, :3] = BONE[2]
    # obří žebra Prastarého: vyrůstají z písku po stranách a klenou se přes oblohu (popředí rámuje scénu)
    # (horní řádky nesmí obsahovat žebro – ExcavationView je na vysokém displeji opakuje nahoru jako nebe)
    rib_arc(-6, HORIZON + 14, 60, 9, (-30, -16), 5.0, 2.4)
    rib_arc(6, HORIZON + 16, 64, 19, (-24, -10), 4.2, 2.0)
    rib_arc(W + 6, HORIZON + 14, 84, 9, (30, -16), 5.0, 2.4)
    rib_arc(W - 6, HORIZON + 16, 80, 19, (24, -10), 4.2, 2.0)


# ── 2 · Závětří duny: poledne, bledé nebe, vrstvy obřích dun ──
def sky_dune():
    sky_bands([(0x4A, 0x8C, 0xD0), (0x66, 0xA4, 0xDA), (0x88, 0xBA, 0xE0), (0xAE, 0xCE, 0xE2), (0xD0, 0xDE, 0xDA), (0xEC, 0xE6, 0xCA), (0xF8, 0xEA, 0xC2)], 1.1)
    sun(108, 12, (0xFF, 0xFF, 0xF4), (0xFF, 0xF6, 0xD0), (0xFF, 0xFA, 0xE0), r=6, reach=30, k=0.5)
    clouds(((40, 10, 22, 2.2), (80, 20, 16, 1.8), (16, 26, 18, 1.6)), (0xFF, 0xFF, 0xF8), (0xD8, 0xE6, 0xF0))
    layers = [(HORIZON - 16, 10, 5, 17, [(0xC8, 0x9C, 0x74), (0xDA, 0xB2, 0x86), (0xEC, 0xCC, 0xA0)]),
              (HORIZON - 6, 12, 9, 23, [(0xC0, 0x84, 0x4E), (0xDC, 0xA2, 0x62), (0xF4, 0xC8, 0x86)]),
              (HORIZON + 4, 9, 13, 31, [(0xB0, 0x70, 0x3E), (0xD2, 0x94, 0x56), (0xF0, 0xBC, 0x78)])]
    for (base, amp, seed, freq, rmp) in layers:
        top = ridge(base, amp, seed, freq)
        for x in range(W):
            slope = top[min(W - 1, x + 1)] - top[max(0, x - 1)]
            for y in range(int(top[x]), HORIZON + 10):
                k = 2 if slope > 0.15 else 0 if slope < -0.15 else 1      # svah k slunci světlý, odvrácený ve stínu
                if y == int(top[x]): k = 2 if slope >= -0.15 else 1        # hřeben
                img[y, x, :3] = rmp[k]


# ── 3 · U povalené stély: svítání, obelisk a povalená stéla s glyfy ──
STONE = [(0x3A, 0x2A, 0x38), (0x6A, 0x52, 0x5A), (0x9A, 0x7E, 0x7A), (0xC4, 0xA8, 0x96), (0xEA, 0xD2, 0xB8)]


def sky_stele():
    sky_bands([(0x2E, 0x3E, 0x70), (0x4A, 0x58, 0x8E), (0x7A, 0x74, 0xA8), (0xB0, 0x8C, 0xAE), (0xE0, 0xA4, 0xA2), (0xF6, 0xC4, 0x9C), (0xFF, 0xE2, 0xB4)])
    sun(20, 60, (0xFF, 0xF2, 0xC8), (0xFF, 0xD8, 0x9C), (0xFF, 0xC8, 0xA0), r=8, reach=40, k=0.6)
    stars(5, 12, 14)
    clouds(((90, 16, 28, 2.6), (120, 30, 20, 2.0), (50, 34, 18, 1.8)), (0xFF, 0xC8, 0xB0), (0x8A, 0x6C, 0x9A))
    far_ridge(HORIZON - 4, 12, 21, 17, (0x6E, 0x5A, 0x86), (0x9A, 0x7E, 0xA4))
    far_ridge(HORIZON + 2, 7, 22, 9, (0x8E, 0x5E, 0x5A), (0xC8, 0x8C, 0x76), depth=10)
    # obelisk (vlevo od středu) – světlo zleva, hrot
    ox, ob = 46, HORIZON + 4
    for y in range(ob - 44, ob):
        hw = 4 - (y - (ob - 44)) * 0 if y > ob - 40 else max(0, (y - (ob - 44)))
        hw = min(4, hw)
        for x in range(ox - hw, ox + hw + 1):
            t = (x - (ox - hw)) / max(1, 2 * hw)
            img[y, x, :3] = STONE[4] if t < 0.2 else STONE[3] if t < 0.55 else STONE[2] if t < 0.85 else STONE[1]
    for y in range(ob - 36, ob - 6, 5):                                   # glyfy na obelisku
        img[y, ox - 1, :3] = STONE[1]; img[y + 1, ox, :3] = STONE[1]; img[y + 2, ox - 1, :3] = STONE[1]
    # povalená stéla: šikmá deska napříč, opřená o duny, s vyrytými řádky
    for i in range(70):
        t = i / 69
        x = 74 + i; ytop = int(HORIZON - 14 + t * 12)
        for y in range(ytop, ytop + 9):
            k = 4 if y == ytop else 3 if y < ytop + 3 else 2 if y < ytop + 7 else 1
            img[y, x, :3] = STONE[k]
            if y == ytop + 4 and (x % 5) in (1, 2): img[y, x, :3] = STONE[1]          # glyfy
            if y == ytop + 6 and (x % 7) in (3,): img[y, x, :3] = STONE[1]
        img[ytop + 9, x, :3] = STONE[0]
    for y in range(HORIZON - 16, HORIZON - 4):                             # odlomený konec
        img[y, 73, :3] = STONE[0]


# ── 4 · Chrámové schody: odpoledne, stupňovitý chrám a sloupy ──
SANDSTONE = [(0x5A, 0x34, 0x24), (0x9A, 0x62, 0x3A), (0xC8, 0x92, 0x56), (0xE6, 0xBA, 0x7A), (0xFA, 0xDE, 0xA6)]


def sky_steps():
    sky_bands([(0x3C, 0x6A, 0xB0), (0x5A, 0x86, 0xC0), (0x86, 0xA6, 0xCA), (0xB6, 0xBE, 0xC2), (0xE0, 0xCC, 0xA2), (0xF4, 0xD6, 0x98), (0xFA, 0xE4, 0xB0)])
    sun(26, 22, (0xFF, 0xFA, 0xDC), (0xFF, 0xE4, 0xA4), (0xFF, 0xE0, 0xA0), r=7, reach=36, k=0.5)
    clouds(((96, 12, 26, 2.4), (40, 32, 20, 1.8)), (0xFF, 0xF0, 0xD0), (0xA8, 0xB4, 0xC8))
    far_ridge(HORIZON - 2, 8, 31, 19, (0xB4, 0x9C, 0x92), (0xD0, 0xB8, 0xA6))
    # stupňovitý chrám vpravo: 5 stupňů, schodiště uprostřed
    base, cx = HORIZON + 6, 104
    for k in range(5):
        hw = 34 - k * 6; y0 = base - (k + 1) * 8
        shade_box(cx - hw, y0, cx + hw, y0 + 8, SANDSTONE)
    for y in range(base - 40, base):                                      # schodiště
        for x in range(cx - 6, cx + 6):
            img[y, x, :3] = SANDSTONE[3] if y % 3 == 0 else SANDSTONE[2] if y % 3 == 1 else SANDSTONE[1]
    shade_box(cx - 8, base - 50, cx + 8, base - 40, SANDSTONE)              # svatyně nahoře
    for x in range(cx - 3, cx + 3):
        for y in range(base - 47, base - 41): img[y, x, :3] = (0x2A, 0x16, 0x14)
    # sloupy vlevo (jeden zlomený), hlavice a stín
    for (x0, top) in ((30, HORIZON - 30), (48, HORIZON - 22), (12, HORIZON - 12)):
        for y in range(top, HORIZON + 8):
            for x in range(x0, x0 + 6):
                t = (x - x0) / 5
                img[y, x, :3] = SANDSTONE[4] if t < 0.2 else SANDSTONE[3] if t < 0.5 else SANDSTONE[2] if t < 0.8 else SANDSTONE[1]
                if (x - x0) in (2, 4) and y % 2 == 0 and y > top + 3: img[y, x, :3] = SANDSTONE[1]     # kanelury
        shade_box(x0 - 2, top - 3, x0 + 8, top, SANDSTONE)


# ── 5 · Kostnice: noc, měsíc, brána z klů a hromady lebek ──
NBONE = [(0x1A, 0x1A, 0x2E), (0x3A, 0x3C, 0x58), (0x6A, 0x6E, 0x8A), (0xA8, 0xAE, 0xC4), (0xDC, 0xE2, 0xEE)]


def sky_ossuary():
    sky_bands([(0x06, 0x08, 0x1C), (0x0C, 0x12, 0x2C), (0x14, 0x1C, 0x3C), (0x1E, 0x2A, 0x4E), (0x2A, 0x3A, 0x60), (0x3A, 0x4C, 0x70), (0x4C, 0x5E, 0x7E)], 0.9)
    stars(55, 70, HORIZON - 8)
    sun(34, 18, (0xF4, 0xF4, 0xE8), (0xC8, 0xD0, 0xE0), (0x9C, 0xAE, 0xD8), r=6, reach=28, k=0.45)
    for (x, y) in ((32, 16), (35, 19), (31, 20)): img[y, x, :3] = (0xB8, 0xC0, 0xD4)            # krátery
    clouds(((90, 24, 30, 1.8), (120, 12, 16, 1.4)), (0x5A, 0x6A, 0x92), (0x24, 0x2C, 0x4A))
    far_ridge(HORIZON - 6, 14, 41, 14, (0x14, 0x18, 0x30), (0x26, 0x2E, 0x4C))
    far_ridge(HORIZON + 2, 8, 42, 8, (0x1E, 0x1C, 0x2C), (0x3E, 0x40, 0x5A), depth=10)
    # brána ze dvou obřích klů: rostou z písku, stáčí se k sobě, hroty se nedotýkají
    for side in (-1, 1):
        for i in range(56):
            t = i / 55
            x = 92 + side * (26 - 21 * math.sin(t * math.pi * 0.5) + 4 * t * t); y = HORIZON + 4 - 40 * math.sin(t * math.pi * 0.62)
            w = 3.6 - 2.8 * t
            for dx in np.arange(-w, w + 0.1, 0.5):
                xi, yi = int(x + dx), int(y)
                if 0 <= xi < W and 0 <= yi < H:
                    img[yi, xi, :3] = NBONE[4] if dx < -w + 0.8 else NBONE[3] if dx < 0 else NBONE[2]
    # hromady lebek (oblé kupky s očními důlky)
    for (cx, cy, n) in ((20, HORIZON + 2, 5), (128, HORIZON + 4, 4), (60, HORIZON + 6, 3)):
        r = np.random.default_rng(cx)
        for _ in range(n * 3):
            sx, sy = cx + int(r.integers(-n * 2, n * 2 + 1)), cy - int(r.integers(0, n * 2))
            for y in range(sy - 2, sy + 3):
                for x in range(sx - 3, sx + 4):
                    if ((x - sx) / 3.2) ** 2 + ((y - sy) / 2.4) ** 2 <= 1 and 0 <= x < W:
                        img[y, x, :3] = NBONE[3] if (x < sx and y <= sy) else NBONE[2]
            if 0 <= sx - 1 < W and 0 <= sx + 1 < W:
                img[sy, sx - 1, :3] = NBONE[0]; img[sy, sx + 1, :3] = NBONE[0]


# ── 6 · Prašná rokle: písečná bouře, stěny rokle, slunce v prachu ──
CANYON = [(0x3E, 0x1E, 0x18), (0x6A, 0x34, 0x22), (0x96, 0x52, 0x30), (0xBE, 0x74, 0x42), (0xDA, 0x9A, 0x5E)]


def sky_ravine():
    sky_bands([(0x7A, 0x42, 0x28), (0x90, 0x52, 0x30), (0xA6, 0x64, 0x38), (0xBA, 0x76, 0x42), (0xCA, 0x88, 0x4E), (0xD6, 0x9A, 0x5C), (0xE0, 0xAA, 0x6C)], 0.7)
    sun(70, 20, (0xF4, 0xD8, 0xA0), (0xE0, 0xB4, 0x7A), (0xE8, 0xBC, 0x80), r=6, reach=26, k=0.35)
    # stěny rokle vlevo a vpravo až nahoru, vrstvené pruhy, převisy
    for x in range(W):
        lw = 30 + 6 * math.sin(x * 0)                                       # konstanta, tvar řeší profil níž
    for y in range(0, HORIZON + 10):
        lx = int(26 + 8 * math.sin(y / 9.0) + 5 * math.sin(y / 3.7))
        rx = int(W - 30 - 7 * math.sin(y / 8.0 + 1.3) - 4 * math.sin(y / 4.1))
        for x in range(0, lx):
            band = (y + int(2 * math.sin(x / 5))) // 6 % 4
            k = [3, 2, 3, 1][band] if x < lx - 2 else 4
            img[y, x, :3] = CANYON[k]
        for x in range(rx, W):
            band = (y + int(2 * math.sin(x / 5))) // 6 % 4
            k = [2, 1, 2, 0][band] if x > rx + 1 else 1
            img[y, x, :3] = CANYON[k]
    far_ridge(HORIZON - 2, 6, 61, 7, (0xA0, 0x62, 0x3E), (0xC0, 0x80, 0x52), depth=8)


def storm_streaks():
    """Vítr nese písek: šikmé dithrované proužky přes celou scénu (nad nářadím slaběji)."""
    r = np.random.default_rng(66)
    for _ in range(46):
        x0, y0, ln = int(r.integers(-20, W)), int(r.integers(0, H)), int(r.integers(10, 30))
        a = 0.28 if y0 < HORIZON + 20 else 0.16
        for i in range(ln):
            x, y = x0 + i, y0 + i // 3
            if 0 <= x < W and 0 <= y < H and a > BAYER[y % 4, x % 4] * 0.5: blend(y, x, (0xF0, 0xC8, 0x90), a)


# ── 7 · Zapečetěná komora: pod zemí, kvádrová stěna, pečeť na dveřích, pochodně ──
WALLS = [(0x1E, 0x14, 0x14), (0x3A, 0x28, 0x22), (0x5A, 0x40, 0x30), (0x7A, 0x5A, 0x40), (0x9A, 0x76, 0x52)]


def torch(x, y):
    for yy_ in range(y, y + 9): img[yy_, x, :3] = (0x4A, 0x2C, 0x18); img[yy_, x + 1, :3] = (0x2A, 0x18, 0x10)
    for (dx, dy, col) in ((0, -1, (0xFF, 0xB0, 0x30)), (1, -1, (0xFF, 0x90, 0x20)), (0, -2, (0xFF, 0xD8, 0x60)), (1, -2, (0xFF, 0xC0, 0x40)),
                          (0, -3, (0xFF, 0xF0, 0xA8)), (1, -4, (0xFF, 0xE0, 0x80)), (-1, -1, (0xE8, 0x60, 0x18)), (2, -1, (0xC8, 0x40, 0x10))):
        img[y + dy, x + dx, :3] = col


def glow(cx, cy, rad, col, k):
    for y in range(max(0, int(cy - rad)), min(H, int(cy + rad))):
        for x in range(max(0, int(cx - rad)), min(W, int(cx + rad))):
            d = math.hypot(x - cx, (y - cy) * 1.1)
            if d < rad:
                a = (1 - d / rad) ** 2 * k
                if a > BAYER[y % 4, x % 4] * 0.5: blend(y, x, col, a)


def sky_chamber():
    for y in range(0, HORIZON + 6):
        row = y // 7
        for x in range(W):
            off = 9 if row % 2 else 0
            bx = (x + off) % 18
            k = 2 if (bx == 0 or y % 7 == 0) else 3 if (bx < 9 and y % 7 < 3) else 2 + (1 if (x * 3 + y * 5) % 17 == 0 else 0)
            if bx == 0 or y % 7 == 0: k = 1
            img[y, x, :3] = WALLS[k]
    for y in range(0, 10):                                                  # strop do tmy (opakuje se nahoru)
        for x in range(W):
            if (10 - y) / 10 * 0.9 > BAYER[y % 4, x % 4]: img[y, x, :3] = WALLS[0]
    # zapečetěné dveře uprostřed: rám, deska, kulatá pečeť z lapisu a zlata
    dx0, dx1, dy0 = 52, 92, HORIZON - 40
    for y in range(dy0, HORIZON + 6):
        for x in range(dx0, dx1):
            fr = x < dx0 + 3 or x > dx1 - 4 or y < dy0 + 3
            img[y, x, :3] = WALLS[4] if fr and x < dx0 + 2 else WALLS[1] if fr else (0x6A, 0x52, 0x3C) if (x - dx0) % 10 else (0x4A, 0x36, 0x28)
    scx, scy = (dx0 + dx1) // 2, dy0 + 18
    for y in range(scy - 9, scy + 10):
        for x in range(scx - 9, scx + 10):
            d = math.hypot(x - scx, y - scy)
            if d <= 9: img[y, x, :3] = (0xA0, 0x5A, 0x16) if d > 7.5 else (0xF4, 0xC4, 0x44) if d > 6.5 else (0x1A, 0x2C, 0x80) if d > 3 else (0x4E, 0x86, 0xEC)
            if 6.6 < d < 7.6 and x < scx and y < scy: img[y, x, :3] = (0xFF, 0xF0, 0x9C)
    for k in range(-2, 3):                                                   # zlaté oko pečeti: kosočtverec s panenkou
        for j in range(-(2 - abs(k)), 3 - abs(k)): img[scy + k, scx + j, :3] = (0xF4, 0xC4, 0x44)
    img[scy, scx, :3] = (0x1A, 0x10, 0x1E); img[scy - 1, scx - 1, :3] = (0xFF, 0xF0, 0x9C)
    # praskliny a pavučina v rohu
    for (x, y) in ((20, 18), (21, 19), (21, 20), (22, 21), (120, 30), (121, 31), (121, 32), (122, 33), (123, 33)): img[y, x, :3] = WALLS[0]
    for i in range(10):
        img[i, i, :3] = (0x8A, 0x80, 0x78); img[i // 2, i, :3] = (0x6A, 0x62, 0x5A)
    torch(36, 22); torch(106, 22)


def lights_chamber():
    glow(37, 18, 30, (0xFF, 0xA8, 0x50), 0.55); glow(107, 18, 30, (0xFF, 0xA8, 0x50), 0.55)


# ── 8 · Srdce hrobky: jeskyně s obřím jantarovým srdcem, žíly jantaru ve skále ──
DEEP = [(0x12, 0x0A, 0x12), (0x26, 0x14, 0x1C), (0x3E, 0x22, 0x24), (0x5A, 0x34, 0x2A), (0x7A, 0x4A, 0x32)]
AMBER = [(0x5A, 0x1C, 0x10), (0xA0, 0x40, 0x10), (0xE0, 0x7A, 0x16), (0xFF, 0xB0, 0x30), (0xFF, 0xDC, 0x78), (0xFF, 0xF6, 0xD0)]


def sky_heart():
    r = np.random.default_rng(88)
    for y in range(0, HORIZON + 8):
        for x in range(W):
            n = math.sin(x / 7.0 + y / 11.0) + 0.6 * math.sin(x / 3.3 - y / 5.1)
            k = 1 + (1 if n > 0.6 else 0) + (1 if n > 1.2 else 0)
            img[y, x, :3] = DEEP[k]
    for y in range(0, 12):
        for x in range(W):
            if (12 - y) / 12 * 0.9 > BAYER[y % 4, x % 4]: img[y, x, :3] = DEEP[0]
    for x0 in range(4, W, 13):                                               # krápníky
        ln = int(r.integers(4, 12))
        for y in range(0, ln):
            hw = max(0, 2 - y * 2 // ln)
            for x in range(x0 - hw, x0 + hw + 1): img[y, x, :3] = DEEP[3] if x <= x0 else DEEP[2]
    # žíly jantaru
    for _ in range(9):
        x, y = float(r.integers(0, W)), float(r.integers(14, HORIZON))
        a = r.uniform(0, 6.28)
        for _ in range(int(r.integers(6, 16))):
            a += r.uniform(-0.6, 0.6); x += math.cos(a); y += math.sin(a) * 0.6
            if 0 <= int(x) < W and 0 <= int(y) < HORIZON: img[int(y), int(x), :3] = AMBER[3] if r.random() > 0.5 else AMBER[2]
    # obří jantarové srdce: krystaly kolem jádra, světlo zleva
    hx, hy = 72, HORIZON - 22
    for (ox, oy, w2, h2) in ((-16, 8, 5, 16), (14, 6, 5, 18), (-8, -6, 6, 22), (7, -10, 6, 26), (0, 0, 9, 30), (-22, 14, 4, 10), (21, 13, 4, 11)):
        cx, base = hx + ox, hy + oy + h2 // 2
        for i in range(h2):
            hw = int(w2 * (1 - i / h2) ** 0.7)
            y = base - i
            for x in range(cx - hw, cx + hw + 1):
                if 0 <= x < W and 0 <= y < H:
                    t = (x - (cx - hw)) / max(1, 2 * hw)
                    img[y, x, :3] = AMBER[5] if t < 0.15 else AMBER[4] if t < 0.4 else AMBER[3] if t < 0.7 else AMBER[2]
            if 0 <= cx + hw + 1 < W: img[y, cx + hw + 1, :3] = AMBER[1]
    for y in range(hy - 4, hy + 6):                                          # tepající jádro
        for x in range(hx - 4, hx + 5):
            if math.hypot(x - hx, (y - hy - 1) * 1.2) < 4.5: img[y, x, :3] = AMBER[5] if (x + y) % 2 else AMBER[4]


def lights_heart():
    glow(72, HORIZON - 22, 56, (0xFF, 0xB8, 0x50), 0.6)
    r = np.random.default_rng(89)
    for _ in range(26):                                                      # vznášející se jiskry
        x, y = int(r.integers(10, W - 10)), int(r.integers(14, HORIZON + 40))
        img[y, x, :3] = AMBER[4] if r.random() > 0.4 else AMBER[5]


# ── Prales Prastarého (docs/adr/0153): stejné pracoviště, ale nad sondou džungle před 2000 lety ──
LEAF = [(0x0E, 0x1E, 0x16), (0x18, 0x34, 0x20), (0x26, 0x4E, 0x2A), (0x3C, 0x6E, 0x34), (0x62, 0x96, 0x44), (0x9C, 0xC4, 0x62)]


def canopy(seed, y1=26, gaps=0.18):
    """Koruny nahoře: tmavé listí, skvrny světla, visící liány."""
    r = np.random.default_rng(seed)
    for y in range(0, y1 + 8):
        for x in range(W):
            n = math.sin(x / 5.3 + y / 3.1 + seed) + 0.7 * math.sin(x / 2.1 - y / 4.4) + 0.5 * math.sin((x + 2 * y) / 9.0)
            edge = y1 + 4 * math.sin(x / 7.0 + seed) + 3 * math.sin(x / 3.0)
            if y > edge: continue
            k = 1 + (1 if n > 0.2 else 0) + (1 if n > 1.0 else 0) + (1 if n > 1.6 and y < edge - 3 else 0)
            if n < -1.3 and r.random() < gaps: continue                                  # průzor na nebe
            img[y, x, :3] = LEAF[k]
    for x0 in range(5, W, 17):                                                          # liány
        ln = int(r.integers(10, 30))
        for y in range(0, ln):
            x = x0 + int(1.5 * math.sin(y / 4))
            if 0 <= x < W: img[y, x, :3] = LEAF[3] if y % 3 else LEAF[4]


def palm(x, base, h, lean=0.3):
    for i in range(h):
        px_ = int(x + lean * i)
        for dx in (0, 1):
            if 0 <= px_ + dx < W: img[base - i, px_ + dx, :3] = (0x5A, 0x40, 0x2A) if (i + dx) % 4 else (0x3A, 0x28, 0x1C)
    tx, ty = int(x + lean * h), base - h
    for a in (-2.6, -2.0, -1.2, -0.6, 0.0, 0.5):
        for t in range(14):
            fx, fy = tx + math.cos(a) * t, ty + math.sin(a) * t * 0.5 + t * t * 0.03
            if 0 <= int(fx) < W and 0 <= int(fy) < H: img[int(fy), int(fx), :3] = LEAF[3] if t % 3 else LEAF[4]


def sky_river():
    sky_bands([(0x9C, 0xD4, 0xC0), (0xB8, 0xE0, 0xC8), (0xD4, 0xEA, 0xC8), (0xE8, 0xEE, 0xC4)], 0.9)
    for x in range(W):                                                                  # protější břeh – zelená stěna
        top = int(36 + 4 * math.sin(x / 9.0) + 2 * math.sin(x / 3.7))
        for y in range(top, HORIZON - 8):
            img[y, x, :3] = LEAF[2] if (x + y) % 5 else LEAF[1]
        img[top, x, :3] = LEAF[4]
    for y in range(HORIZON - 8, HORIZON + 2):                                           # řeka
        for x in range(W):
            n = math.sin(x / 4.0 + y * 1.7) + 0.5 * math.sin(x / 1.7)
            img[y, x, :3] = (0x4A, 0x8A, 0x8E) if n > 1.1 else (0x2E, 0x6A, 0x74) if n > -0.4 else (0x22, 0x52, 0x60)
    for x0 in (6, 12, 118, 126, 133):                                                   # rákosí
        for i in range(10):
            if 0 <= x0 < W: img[HORIZON + 2 - i, x0 + (i // 5), :3] = LEAF[3] if i % 2 else LEAF[4]
    palm(20, HORIZON - 6, 30, 0.35); palm(116, HORIZON - 6, 26, -0.3)
    canopy(3, 18)


def sky_offering():
    sky_bands([(0x8A, 0xC4, 0xB0), (0xA8, 0xD4, 0xB4), (0xC4, 0xDE, 0xB0)], 0.9)
    for x in range(W):
        top = int(40 + 3 * math.sin(x / 6.0))
        for y in range(top, HORIZON): img[y, x, :3] = LEAF[2] if (x * 3 + y) % 7 else LEAF[3]
    cx = 72                                                                             # chrám: terasy s modrými glyfy
    for k in range(5):
        hw, y0, y1 = 46 - k * 8, HORIZON - 4 - k * 8, HORIZON + 2 - k * 8
        shade_box(cx - hw, y0, cx + hw, y1, SANDSTONE)
        for x in range(cx - hw + 3, cx + hw - 2, 5):
            if 0 <= y0 + 3 < H: img[y0 + 3, x, :3] = (0x2A, 0x50, 0xC0); img[y0 + 3, x + 1, :3] = (0x4E, 0x86, 0xEC)
    shade_box(cx - 8, HORIZON - 52, cx + 8, HORIZON - 36, SANDSTONE)                    # svatyně
    for y in range(HORIZON - 48, HORIZON - 38):
        for x in range(cx - 3, cx + 4): img[y, x, :3] = (0x1E, 0x10, 0x0E)
    for y in range(HORIZON - 36, HORIZON + 2):                                          # schodiště
        for x in range(cx - 5, cx + 6):
            img[y, x, :3] = SANDSTONE[4] if (y % 3 == 0) else SANDSTONE[3] if x < cx + 3 else SANDSTONE[2]
    r = np.random.default_rng(58)
    for _ in range(40):                                                                 # dým kadidla
        t = r.random(); x = int(cx + 10 * math.sin(t * 9) * t + 2); y = int(HORIZON - 50 - t * 30)
        if 0 <= y < H and 0 <= x < W: blend(y, x, (0xE8, 0xE4, 0xDC), 0.6 * (1 - t))
    palm(8, HORIZON + 4, 34, 0.25); palm(132, HORIZON + 4, 30, -0.25)
    canopy(5, 14, 0.3)


def sky_flank():
    sky_bands([(0x7A, 0xB0, 0x9C), (0x9C, 0xC8, 0xA8), (0xBC, 0xD8, 0xAC)], 0.9)
    SK = [(0x2A, 0x2E, 0x1C), (0x46, 0x4A, 0x26), (0x66, 0x66, 0x34), (0x88, 0x84, 0x46), (0xA8, 0xA2, 0x5E)]
    r = np.random.default_rng(59)
    seeds = r.uniform((0, 10), (W, HORIZON + 6), (90, 2))
    for x in range(W):                                                                  # obří bok Prastarého přes celý horizont
        top = int(22 + 9 * math.cos((x - 70) / 46.0) - 6 + 2 * math.sin(x / 5.0))
        for y in range(top, HORIZON + 4):
            d = np.hypot(seeds[:, 0] - x, (seeds[:, 1] - y) * 1.4)
            o = np.sort(d)[:2]
            k = 2 + (1 if (x - 30) / 120 + (HORIZON - y) / 90 < 0.4 else 0) - (1 if y > HORIZON - 6 else 0)
            if o[1] - o[0] < 1.1: k -= 1                                                   # spáry mezi šupinami
            if y - top < 3: k = 1 if y - top == 0 else 4                                   # hřbetní hrana
            img[y, x, :3] = SK[max(0, min(4, k))]
        for y in range(top, min(top + 3, HORIZON)):                                     # mech na hřbetě
            if (x * 7 + y) % 3: img[y, x, :3] = LEAF[3] if (x + y) % 4 else LEAF[4]
        if x % 9 == 4:                                                                  # pláty na hřbetě
            for i in range(7):
                for dx in range(-2 + i // 3, 3 - i // 3):
                    if 0 <= x + dx < W and 0 <= top - i < H: img[top - i, x + dx, :3] = (0xD6, 0xCC, 0xAE) if dx < 0 else (0x9A, 0x8E, 0x76)
    for _ in range(26):                                                                 # pára z jeho dechu
        x, y = int(r.integers(0, W)), int(r.integers(4, 30))
        blend(y, x, (0xF0, 0xF4, 0xEC), 0.5)
    canopy(7, 10, 0.4)


THEMES = {
    # id = GatherSpot (Gathering.kt), out = drawable, sky = nebe a dominanta, sand/strata/floor = palety, grade = barva světla na zemi
    "ribs": dict(sky="ribs", out="excavation_bg", haze=(0xF0, 0xA8, 0x70), grade=None, lamp=0.4),
    "dune": dict(sky="dune", out="excavation_bg_dune", haze=(0xFA, 0xE6, 0xC4), grade=(1.04, 1.02, 0.98), lamp=0.25,
                 sand=[(0x8E, 0x5A, 0x30), (0xB0, 0x76, 0x3E), (0xCC, 0x92, 0x4E), (0xE0, 0xAC, 0x62), (0xEE, 0xC6, 0x80), (0xF8, 0xDC, 0xA2), (0xFF, 0xEE, 0xC8)],
                 strata=[(0xF4, 0xCE, 0x8C), (0xD8, 0xA2, 0x5C), (0xB6, 0x7E, 0x48), (0x8A, 0x5A, 0x36), (0x62, 0x42, 0x2C)]),
    "stele": dict(sky="stele", out="excavation_bg_stele", haze=(0xF4, 0xBC, 0xA4), grade=(1.0, 0.92, 0.94), lamp=0.35,
                  sand=[(0x6E, 0x3A, 0x30), (0x92, 0x54, 0x40), (0xB0, 0x6E, 0x4E), (0xC8, 0x88, 0x5E), (0xDC, 0xA4, 0x74), (0xEC, 0xC0, 0x92), (0xF8, 0xDA, 0xB4)],
                  strata=[(0xE2, 0xB0, 0x88), (0xC0, 0x84, 0x5C), (0x9A, 0x5A, 0x48), (0x6A, 0x3C, 0x34), (0x44, 0x2C, 0x2C)]),
    "steps": dict(sky="steps", out="excavation_bg_steps", haze=(0xF6, 0xDA, 0xA8), grade=None, lamp=0.3,
                  sand=[(0x86, 0x52, 0x2C), (0xA8, 0x6C, 0x38), (0xC4, 0x88, 0x46), (0xD8, 0xA2, 0x58), (0xE8, 0xBC, 0x74), (0xF4, 0xD4, 0x96), (0xFC, 0xE8, 0xBC)],
                  strata=[(0xEC, 0xC6, 0x86), (0xCC, 0x96, 0x56), (0xAA, 0x6A, 0x3C), (0x7A, 0x46, 0x2C), (0x52, 0x34, 0x26)]),
    "ossuary": dict(sky="ossuary", out="excavation_bg_ossuary", haze=(0x4A, 0x5A, 0x86), grade=(0.52, 0.58, 0.82), lamp=0.75,
                    sand=[(0x7A, 0x5E, 0x5A), (0x96, 0x78, 0x6E), (0xB0, 0x92, 0x82), (0xC6, 0xAA, 0x96), (0xD8, 0xC2, 0xAC), (0xE6, 0xD6, 0xC2), (0xF2, 0xE8, 0xD8)],
                    strata=[(0xD8, 0xCC, 0xB4), (0xB0, 0x9C, 0x88), (0x8A, 0x6E, 0x62), (0x5E, 0x48, 0x44), (0x3E, 0x30, 0x30)],
                    floor=[(0x2E, 0x26, 0x28), (0x3C, 0x32, 0x32), (0x4A, 0x3E, 0x3C), (0x76, 0x6C, 0x62)]),
    "ravine": dict(sky="ravine", out="excavation_bg_ravine", haze=(0xE6, 0xB2, 0x78), grade=(0.94, 0.86, 0.76), lamp=0.45, storm=True,
                   sand=[(0x6E, 0x36, 0x22), (0x8E, 0x4C, 0x2C), (0xAA, 0x62, 0x36), (0xC0, 0x7A, 0x42), (0xD2, 0x94, 0x54), (0xE0, 0xAE, 0x6E), (0xEC, 0xC8, 0x90)],
                   strata=[(0xD6, 0x96, 0x5A), (0xB4, 0x6A, 0x3A), (0x8E, 0x46, 0x2C), (0x66, 0x30, 0x22), (0x42, 0x24, 0x1C)]),
    "chamber": dict(sky="chamber", out="excavation_bg_chamber", haze=(0x3A, 0x28, 0x22), grade=(0.6, 0.52, 0.46), lamp=0.8, lights="chamber",
                    sand=[(0x5A, 0x44, 0x34), (0x72, 0x58, 0x42), (0x8A, 0x6C, 0x50), (0xA0, 0x82, 0x60), (0xB4, 0x98, 0x74), (0xC6, 0xAE, 0x8A), (0xD6, 0xC4, 0xA2)],
                    strata=[(0xB4, 0x98, 0x74), (0x92, 0x76, 0x58), (0x72, 0x58, 0x44), (0x52, 0x3E, 0x32), (0x36, 0x28, 0x22)],
                    floor=[(0x2A, 0x22, 0x1E), (0x36, 0x2C, 0x26), (0x42, 0x36, 0x2E), (0x56, 0x48, 0x3C)]),
    "heart": dict(sky="heart", out="excavation_bg_heart", haze=(0x6A, 0x34, 0x22), grade=(0.62, 0.46, 0.4), lamp=0.6, lights="heart",
                  sand=[(0x4A, 0x2A, 0x24), (0x62, 0x38, 0x2C), (0x7A, 0x48, 0x34), (0x92, 0x5A, 0x3C), (0xA8, 0x6E, 0x46), (0xBC, 0x84, 0x54), (0xCE, 0x9C, 0x66)],
                  strata=[(0xC0, 0x7C, 0x40), (0x96, 0x56, 0x30), (0x6E, 0x3A, 0x26), (0x4A, 0x26, 0x1E), (0x2E, 0x18, 0x16)],
                  floor=[(0x24, 0x16, 0x14), (0x30, 0x1E, 0x1A), (0x3C, 0x26, 0x20), (0x8A, 0x40, 0x1A)]),
    # Prales Prastarého (docs/adr/0153): vlhká hlína s listím, zelené světlo pod korunami
    "river": dict(sky="river", out="excavation_bg_river", haze=(0xC8, 0xE4, 0xC4), grade=(0.92, 1.0, 0.92), lamp=0.3, litter=True,
                 sand=[(0x2E, 0x22, 0x18), (0x3E, 0x2E, 0x1E), (0x50, 0x3C, 0x26), (0x62, 0x4C, 0x2E), (0x74, 0x5E, 0x38), (0x88, 0x72, 0x46), (0x9C, 0x88, 0x56)],
                 strata=[(0x6E, 0x5A, 0x34), (0x8A, 0x62, 0x3A), (0xA4, 0x76, 0x4A), (0x6A, 0x46, 0x2E), (0x3E, 0x2C, 0x22)],
                 floor=[(0x26, 0x1E, 0x16), (0x32, 0x28, 0x1C), (0x3E, 0x32, 0x22), (0x4E, 0x40, 0x2A)]),
    "offering": dict(sky="offering", out="excavation_bg_offering", haze=(0xD8, 0xE2, 0xC0), grade=(0.94, 0.98, 0.9), lamp=0.35, litter=True,
                 sand=[(0x2E, 0x22, 0x18), (0x3E, 0x2E, 0x1E), (0x50, 0x3C, 0x26), (0x62, 0x4C, 0x2E), (0x74, 0x5E, 0x38), (0x88, 0x72, 0x46), (0x9C, 0x88, 0x56)],
                 strata=[(0x6E, 0x5A, 0x34), (0x8A, 0x62, 0x3A), (0xA4, 0x76, 0x4A), (0x6A, 0x46, 0x2E), (0x3E, 0x2C, 0x22)],
                 floor=[(0x26, 0x1E, 0x16), (0x32, 0x28, 0x1C), (0x3E, 0x32, 0x22), (0x4E, 0x40, 0x2A)]),
    "flank": dict(sky="flank", out="excavation_bg_flank", haze=(0xC4, 0xD8, 0xB4), grade=(0.86, 0.94, 0.84), lamp=0.45, litter=True,
                 sand=[(0x2E, 0x22, 0x18), (0x3E, 0x2E, 0x1E), (0x50, 0x3C, 0x26), (0x62, 0x4C, 0x2E), (0x74, 0x5E, 0x38), (0x88, 0x72, 0x46), (0x9C, 0x88, 0x56)],
                 strata=[(0x6E, 0x5A, 0x34), (0x8A, 0x62, 0x3A), (0xA4, 0x76, 0x4A), (0x6A, 0x46, 0x2E), (0x3E, 0x2C, 0x22)],
                 floor=[(0x26, 0x1E, 0x16), (0x32, 0x28, 0x1C), (0x3E, 0x32, 0x22), (0x4E, 0x40, 0x2A)]),
}
THEME_ID = os.environ.get("DIG_THEME", "")
if not THEME_ID:
    import subprocess
    for tid in THEMES:
        subprocess.run([sys.executable, os.path.abspath(__file__)], env={**os.environ, "DIG_THEME": tid}, check=True)
    sys.exit(0)
T = THEMES[THEME_ID]

{"ribs": lambda: sky_ribs(), "dune": sky_dune, "stele": sky_stele, "steps": sky_steps, "ossuary": sky_ossuary,
 "ravine": sky_ravine, "chamber": sky_chamber, "heart": sky_heart, "river": sky_river, "offering": sky_offering, "flank": sky_flank}[T["sky"]]()


# ── písek: duny s čeřinami, stínované podle sklonu ──
SAND = T.get("sand", [(0x7A, 0x3E, 0x26), (0x9C, 0x58, 0x32), (0xB8, 0x70, 0x3E), (0xCE, 0x88, 0x4C), (0xE0, 0xA2, 0x62), (0xEE, 0xBE, 0x82), (0xF8, 0xD8, 0xA6)])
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
# Prales: spadané listí na hlíně
if T.get("litter"):
    lr = np.random.default_rng(31)
    for _ in range(260):
        x, y = int(lr.integers(0, W)), int(lr.integers(HORIZON + 2, H))
        col = [LEAF[3], LEAF[4], (0xB0, 0x86, 0x3A), (0x8A, 0x5A, 0x2A)][int(lr.integers(0, 4))]
        img[y, x, :3] = col
        if x + 1 < W and lr.random() < 0.6: img[y, x + 1, :3] = col
# přechod mezi skalami a pískem: opar
for y in range(HORIZON - 4, HORIZON + 14):
    a = 0.4 * (1 - abs(y - HORIZON - 3) / 12)
    for x in range(W):
        if a > BAYER[y % 4, x % 4] * 0.7: blend(y, x, T["haze"], max(0, a))


# ── sonda ──
STRATA = T.get("strata", [(0xE8, 0xB8, 0x78), (0xC8, 0x8A, 0x4A), (0xA4, 0x56, 0x3A), (0x6E, 0x3A, 0x2A), (0x4A, 0x30, 0x26)])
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
FLOOR = T.get("floor", [(0x3A, 0x28, 0x22), (0x4A, 0x34, 0x2A), (0x58, 0x40, 0x32), (0x66, 0x4C, 0x3C)])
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
# světlo naleziště: noc a podzemí ztlumí zem (s dithrovaným přechodem), pak pochodně / jantar
if T["grade"]:
    g = np.array(T["grade"])
    for y in range(HORIZON - 2, H):
        f = min(1.0, (y - HORIZON + 2) / 10)
        for x in range(W):
            if f > BAYER[y % 4, x % 4] * 0.9: img[y, x, :3] = np.clip(img[y, x, :3] * g, 0, 255).astype(np.uint8)
if T.get("lights") == "chamber": lights_chamber()
if T.get("lights") == "heart": lights_heart()
# záře lampy na prknech a do sondy (v noci a pod zemí silnější a větší)
LR = 30 if T["lamp"] <= 0.45 else 42
for y in range(max(0, 74 - LR), min(H, 74 + LR + 20)):
    for x in range(max(0, 127 - LR), 144):
        d = math.hypot(x - 127, (y - 74) * 1.2)
        if d < LR:
            a = (1 - d / LR) ** 2 * T["lamp"]
            if a > BAYER[y % 4, x % 4] * 0.5: blend(y, x, (0xFF, 0xD8, 0x8A), a)
# vinětace (teplé tmavnutí k okrajům) – pixelově dithrovaná
for y in range(HORIZON, H):
    for x in range(W):
        e = max(0.0, max(abs(x - W / 2) / (W / 2), abs(y - (H + HORIZON) / 2) / ((H - HORIZON) / 2)) - 0.78) / 0.22
        if e > BAYER[y % 4, x % 4]: img[y, x, :3] = (img[y, x, :3] * 0.82).astype(np.uint8)

if T.get("storm"): storm_streaks()

Image.fromarray(img[:, :, :3]).save(os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi", T["out"] + ".png"))
print("ok", T["out"], W, H)
