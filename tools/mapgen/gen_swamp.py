"""
Použití:  python tools/mapgen/gen_swamp.py   (vyžaduje Pillow + numpy)
Výstup:   app/src/main/res/drawable-nodpi/swamp.png, app/src/main/assets/walk/swamp.txt,
          tools/mapgen/swamp_debug.png, tools/mapgen/swamp/parts.png

Bludná bažina (Akt II, docs/adr/0125) – vedlejší lokace za Mlžným jezerem. Merrinova loďka hráče přiveze k mol(čk)u
nahoře; odtud vede rozbahněná pěšina a dřevěný chodník přes protoku mezi tůněmi s lekníny, orobincem, mrtvými stromy
s vousy lišejníku a svítícími houbami. Nad velkou tůní vpravo tančí bludičky (setkání). Dole na pevném ostrůvku stojí
nakloněná kamenná věž Charmirry – alchymistky; dveře otevírají minihru Alchymie. Runový kámen vlevo dole.
Večerní šero, mlha při zemi, bludičky a dým z komína: app/.../cave/SwampFxView.kt.

NODES / EDGES jsou ZDROJ PRAVDY i pro Swamp.kt (MAP).
"""
import math, os, sys
import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import walkmask  # noqa: E402
for d in ("ashplain", "orchard", "tower", "lake", "swamp"):
    sys.path.insert(0, os.path.join(HERE, d))
import pix, tiles, objects  # noqa: E402
import water_parts as Wp  # noqa: E402
import swamp_parts as SP  # noqa: E402
from pix import c  # noqa: E402
from pixart import STN  # noqa: E402

ROOT = os.path.join(HERE, "..", "..")
AW, AH = 160, 320
T = 16
CELL = 2

NODES = {
    "vstup_z_lodky": (36, 34), "b1": (48, 78), "chodnik": (62, 114), "b2": (74, 150), "strom_cypris": (140, 204),
    "bludicky": (120, 132), "b3": (54, 210), "ostrice": (26, 206), "kamen": (26, 254),
    "b4": (68, 274), "vez_charmirry": (100, 310),
    # Bylinkářství (docs/adr/0144) – trsy kreslí aplikace (HerbPatchView), tady jen kde hráč stojí
    "byl_raseliniste": (52, 90), "byl_blatouchy": (92, 48), "byl_svitivky": (56, 254), "byl_bludicky": (58, 310),
}
EDGES = [
    ("vstup_z_lodky", "b1"), ("b1", "chodnik"), ("chodnik", "b2"), ("b2", "bludicky"), ("bludicky", "strom_cypris"), ("b2", "b3"), ("b3", "ostrice"),
    ("b3", "kamen"), ("b3", "b4"), ("b4", "vez_charmirry"),
    ("b1", "byl_raseliniste"), ("vstup_z_lodky", "byl_blatouchy"), ("b4", "byl_svitivky"), ("b4", "byl_bludicky"),
]
TOWER_CX, TOWER_BOTTOM = 104, 306          # spodní střed spritu věže (64 × 140)
CHARMIRRA = (136, 304)                     # pata spritu Charmirry (aplikace ji kreslí ostře z originálu)
BOARD = (56, 69)                           # dřevěný chodník přes protoku (x od–do)
CHANNEL = (100, 126)                       # protoka (y od–do)

rng = np.random.default_rng(125)
img = np.zeros((AH, AW, 4), np.uint8); img[:, :, 3] = 255
block = np.zeros((AH, AW), bool)
# tmavá, mokrá, mechová tráva
SG = [c(0x1E2E26), c(0x283C30), c(0x324A38), c(0x405A44), c(0x5E7458)]
for r in range(AH // T):
    for q in range(AW // T):
        img[r * T:(r + 1) * T, q * T:(q + 1) * T] = tiles.ground(int(rng.choice([0, 0, 1, 2])), SG).a

# ── voda: jezerní protoka nahoře, tůně a protoka přes chodník ──
yy, xx = np.mgrid[0:AH, 0:AW]
def blob(cx, cy, rx, ry, wob=0.12, seed=0):
    a = np.arctan2(yy - cy, xx - cx)
    k = 1 + wob * np.sin(a * 3 + seed) + wob * 0.6 * np.sin(a * 5 + seed * 2)
    return ((xx - cx) / (rx * k)) ** 2 + ((yy - cy) / (ry * k)) ** 2 <= 1
wmask = np.zeros((AH, AW), bool)
wmask |= yy < 20 + 4 * np.sin(xx / 11)                                       # jezero nahoře (odkud připlouvá loďka)
wmask |= blob(126, 88, 40, 30, seed=1)                                       # tůň s bludičkami
wmask |= blob(10, 168, 28, 34, seed=2)
wmask |= blob(28, 292, 32, 22, seed=3)
wmask |= blob(150, 228, 22, 30, seed=4)
chan = (yy >= CHANNEL[0]) & (yy <= CHANNEL[1]) & (xx < 104) & (xx > 0)
chan &= np.abs(yy - (CHANNEL[0] + CHANNEL[1]) / 2 - 3 * np.sin(xx / 9)) < 9
wmask |= chan
# ostrůvek věže a pěšina nesmí být voda
island = blob(102, 290, 44, 34, 0.08, seed=5)
wmask &= ~island
board = (xx >= BOARD[0]) & (xx <= BOARD[1]) & (yy >= CHANNEL[0] - 4) & (yy <= CHANNEL[1] + 4)
SWATER = [c(0x0C1A18), c(0x1C3832), c(0x264A40), c(0x325C4E), c(0x447060), c(0x7E9E88)]   # čajová bažinná voda
# klidná čajová voda: tmavne od břehu, vodorovné odlesky, okřehek v chomáčích u břehů
from scipy.ndimage import distance_transform_edt
dist = distance_transform_edt(wmask)
for y in range(AH):
    for x in range(AW):
        if not wmask[y, x]:
            continue
        d = dist[y, x]
        v = 3 if d < 2 else 2 if d < 6 else 1
        col = SWATER[v]
        if d >= 3 and (y % 5 == 0) and math.sin(x / 5 + y * 1.7) > 0.72:
            col = SWATER[4]                                                      # odlesk vlnky
        img[y, x] = col
duck = np.zeros((AH, AW), bool)
for _ in range(70):
    cx, cy = int(rng.integers(0, AW)), int(rng.integers(0, AH))
    if not wmask[cy, cx] or dist[cy, cx] > 7:
        continue
    duck |= blob(cx, cy, rng.uniform(2, 5), rng.uniform(1.5, 3), 0.3, seed=int(rng.integers(0, 9)))
for y, x in zip(*np.nonzero(duck & wmask)):
    if (x * 7 + y * 3) % 3:
        img[y, x] = c(0x4E7A36) if (x + y) % 2 else c(0x6A9644)
    elif (x + y) % 5 == 0:
        img[y, x] = c(0x8CB25A)
wmask &= ~board
block |= wmask
# bahnitý okraj tůní
MUD = [c(0x2A221A), c(0x3A3024), c(0x4E4230)]
edge = np.zeros_like(wmask)
edge[1:] |= wmask[:-1]; edge[:-1] |= wmask[1:]; edge[:, 1:] |= wmask[:, :-1]; edge[:, :-1] |= wmask[:, 1:]
edge &= ~wmask
for y, x in zip(*np.nonzero(edge)):
    img[y, x] = MUD[(x + y) % 3]
    if y + 1 < AH and not wmask[y + 1, x] and (x * 5 + y) % 3: img[y + 1, x] = MUD[1]

# ── pěšina (rozbahněná) ──
PATH = [[(36, 26), (40, 50), (48, 78), (60, 96), (62, 104)], [(62, 128), (68, 140), (74, 150), (60, 180), (54, 210)],
        [(74, 150), (100, 142), (118, 134)], [(54, 210), (30, 206)], [(54, 210), (36, 236), (26, 252)],
        [(54, 210), (62, 244), (68, 274), (86, 296), (100, 310), (130, 308)]]
pm = np.zeros((AH, AW), bool)
for pts in PATH:
    for i in range(len(pts) - 1):
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]
        for k in range(24):
            t = k / 24
            px_, py_ = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            pm |= (xx - px_) ** 2 + ((yy - py_) * 1.15) ** 2 <= 4.2 ** 2
pm &= ~wmask
PM = [c(0x3E3426), c(0x4E4230), c(0x5E503A), c(0x726248)]
for y in range(AH):
    for x in range(AW):
        if not pm[y, x] or board[y, x]:
            continue
        e = not (pm[max(0, y - 1), x] and pm[min(AH - 1, y + 1), x] and pm[y, max(0, x - 1)] and pm[y, min(AW - 1, x + 1)])
        col = PM[0] if e else PM[2] if (x * 3 + y * 5) % 7 else PM[1]
        if not e and (x * 11 + y * 7) % 19 == 0: col = PM[3]
        if not e and (x * 5 + y * 3) % 31 == 0: col = SWATER[3]                       # kaluž
        img[y, x] = col

# ── dřevěný chodník na kůlech přes protoku ──
BW_ = [c(0x2A1C14), c(0x3E2A1C), c(0x56402A), c(0x6E5638), c(0x86704A)]
for y in range(CHANNEL[0] - 4, CHANNEL[1] + 5):
    for x in range(BOARD[0], BOARD[1] + 1):
        k = y % 4
        col = BW_[1] if k == 3 else BW_[3] if k == 0 else BW_[2]
        if x in (BOARD[0], BOARD[1]): col = BW_[0]
        if (x * 31 + y * 17) % 37 == 0: col = BW_[4]
        if (x + y * 3) % 23 == 0 and k: col = BW_[1]                                 # díra po suku
        img[y, x] = col
for y in range(CHANNEL[0] - 2, CHANNEL[1] + 4, 9):                                 # kůly a provaz zábradlí
    for x in (BOARD[0] - 1, BOARD[1] + 1):
        for k in range(5): img[y + k, x] = BW_[3] if k == 0 else BW_[1]
for y in range(CHANNEL[0], CHANNEL[1] + 2):
    if y % 2: img[y, BOARD[0] - 1] = c(0xA08A60); img[y, BOARD[1] + 1] = c(0xA08A60)
for x in range(BOARD[0], BOARD[1] + 1):                                            # stín chodníku na vodě
    if wmask[CHANNEL[1] + 5, x]: img[CHANNEL[1] + 5, x, :3] = (img[CHANNEL[1] + 5, x, :3] * 0.55).astype(np.uint8)

# ── mol(čk)o nahoře, kde přistává loďka ──
for y in range(10, 30):
    for x in range(28, 46):
        if y < 22 or 32 <= x <= 41:
            k = x % 4
            img[y, x] = BW_[1] if k == 3 else BW_[3] if k == 0 else BW_[2]
for (x, y) in ((27, 12), (46, 12), (27, 20), (46, 20)):
    for k in range(4): img[y + k, x] = BW_[0]
wmask_dock = (yy >= 10) & (yy < 30) & (xx >= 28) & (xx < 46)
block &= ~wmask_dock
block[:10, :] = True

# ── objekty ──
placed = []


def place(spr, cx, by, foot="auto", shade=True, z=None):
    placed.append((spr, cx, by, shade, by if z is None else z))
    if foot == "auto":
        walkmask.silhouette(block, spr.a[:, :, 3], int(cx - spr.w // 2), int(by - spr.h), 2)
    elif foot:
        fw, fh = foot
        block[by - fh:by, int(cx - fw / 2):int(cx + fw / 2)] = True


tower = SP.alchemy_tower()
place(tower, TOWER_CX, TOWER_BOTTOM, foot=None)
# věž je vysoká: za ní se nechodí – blokuje se celá silueta až po schůdky před dveřmi
walkmask.silhouette(block, tower.a[:, :, 3], TOWER_CX - 32, TOWER_BOTTOM - 140, 1)
block[TOWER_BOTTOM - 4:TOWER_BOTTOM + 1, TOWER_CX - 12:TOWER_CX + 6] = False
place(SP.dead_tree(1), 14, 74)
place(SP.dead_tree(2, 30, 48), 150, 168)
place(SP.dead_tree(3, 30, 48), 104, 214)
place(SP.dead_tree(4), 140, 290)
place(SP.rune_stone(), 24, 246, foot=(10, 4))
place(SP.signpost(), 54, 54, foot=(4, 3))
for i, (x, y) in enumerate(((100, 72), (152, 116), (88, 104), (36, 150), (42, 186), (6, 206), (138, 202), (56, 300), (8, 270), (156, 252))):
    place(SP.cattails(i), x, y, foot=None)
for (x, y) in ((70, 238), (126, 276), (20, 100), (84, 188), (116, 248)):
    place(SP.glow_mushrooms(), x, y, foot=None, shade=False)
for i, (x, y, r) in enumerate(((112, 82, 5), (138, 96, 6), (146, 74, 4), (12, 160, 5), (22, 180, 4), (24, 292, 5),
                               (42, 286, 4), (148, 222, 5), (80, 112, 4))):
    place(Wp.lily_pad(i, r), x, y, foot=None, shade=False, z=0)
for (x, y, big) in ((80, 58, True), (126, 156, False), (30, 230, False)):
    place(objects.rock(big), x, y, (8 if big else 6, 3))
for (x, y) in ((86, 166), (12, 236), (148, 140)):
    place(objects.bush(x * 5 + y), x, y, (8, 3))
for (spr, cx, by, shade, z) in sorted(placed, key=lambda p: p[4]):
    if shade:
        pix.shadow(img, cx, by - 1, spr.w * 0.36, 3, col=(8, 12, 10), k=0.45)
    pix.paste(img, spr, int(cx - spr.w // 2), int(by - spr.h))

# loďka u molu (Merrinova) – kreslí se jako na jezeře
boat = Wp.rowboat()
pix.paste(img, boat, 48, 6)
for k in range(6): img[14 + k // 3, 46 + k] = c(0xC4A060)

# ── světlo: záře oken věže a hub, šero, mlha při zemi ──
def glow(cx, cy, r, col, k):
    for y in range(max(0, int(cy - r)), min(AH, int(cy + r) + 1)):
        for x in range(max(0, int(cx - r)), min(AW, int(cx + r) + 1)):
            d = math.hypot(x - cx, y - cy) / r
            if d < 1:
                f = (1 - d) ** 2 * k
                img[y, x, :3] = np.clip(img[y, x, :3] + np.array(col) * f, 0, 255).astype(np.uint8)
tx0 = TOWER_CX - 32
glow(tx0 + 33, TOWER_BOTTOM - 140 + 69, 18, (90, 40, 120), 0.8)                     # fialové okno
glow(tx0 + 32, TOWER_BOTTOM - 140 + 96, 16, (20, 90, 80), 0.8)                      # tyrkysové okno
glow(tx0 + 44, TOWER_BOTTOM - 140 + 124, 14, (120, 80, 140), 0.7)                   # lucerna u dveří
glow(TOWER_CX - 4, TOWER_BOTTOM + 4, 22, (60, 40, 70), 0.6)
for (x, y) in ((70, 238), (126, 276), (20, 100), (84, 188), (116, 248)):
    glow(x, y - 4, 12, (20, 90, 80), 0.6)
# šero: celé o kus tmavší a do modrofialova, víc ke krajům
for y in range(AH):
    for x in range(AW):
        d = math.hypot((x - AW / 2) / (AW * 0.7), (y - AH * 0.6) / (AH * 0.75))
        k = 0.78 - 0.18 * d
        img[y, x, :3] = (img[y, x, :3] * k + np.array([10, 8, 22]) * (1 - k)).clip(0, 255).astype(np.uint8)
# mlha při zemi: pásy nad vodou
for y in range(AH):
    for x in range(AW):
        band = 0.14 * math.exp(-((y - 98) / 10) ** 2) + 0.11 * math.exp(-((y - 186) / 9) ** 2) + 0.13 * math.exp(-((y - 292) / 8) ** 2)
        k = band * (0.35 + 0.65 * max(0, math.sin(x / 13 + y / 9) * math.sin(x / 7 - y / 13 + 1)))
        if wmask[y, x]: k *= 1.4
        if k > 0.01:
            img[y, x, :3] = (img[y, x, :3] * (1 - k) + np.array([150, 170, 160]) * k).astype(np.uint8)

# ── výstupy ──
pix.sheet(SP.parts(), scale=4).save(os.path.join(HERE, "swamp", "parts.png"))
Image.fromarray(img[:, :, :3]).save(os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi", "swamp.png"))
walk = ~block
gw, gh = AW // CELL, AH // CELL
rows = ["".join("." if walk[gy * CELL:(gy + 1) * CELL, gx * CELL:(gx + 1) * CELL].mean() >= 0.5 else "#" for gx in range(gw)) for gy in range(gh)]
for n, (x, y) in NODES.items():
    r = list(rows[y // CELL]); r[x // CELL] = "."; rows[y // CELL] = "".join(r)
with open(os.path.join(ROOT, "app", "src", "main", "assets", "walk", "swamp.txt"), "w") as f:
    f.write(f"# mapa chůze swamp: obrázek {AW}x{AH}, buňka {CELL} px (tools/mapgen/gen_swamp.py)\n")
    f.write(f"{AW} {AH} {CELL}\n")
    f.write("\n".join(rows) + "\n")
dbg = Image.fromarray(img[:, :, :3]).resize((AW * 3, AH * 3), Image.NEAREST).convert("RGBA")
ov = Image.new("RGBA", dbg.size, (0, 0, 0, 0)); d = ImageDraw.Draw(ov)
for gy, row in enumerate(rows):
    for gx, ch in enumerate(row):
        if ch == "#":
            d.rectangle([gx * 6, gy * 6, gx * 6 + 5, gy * 6 + 5], fill=(255, 0, 0, 45))
for (a, b) in EDGES:
    d.line([NODES[a][0] * 3, NODES[a][1] * 3, NODES[b][0] * 3, NODES[b][1] * 3], fill=(255, 255, 0, 200), width=2)
for n, (x, y) in NODES.items():
    d.ellipse([x * 3 - 5, y * 3 - 5, x * 3 + 5, y * 3 + 5], fill=(0, 120, 255, 230))
Image.alpha_composite(dbg, ov).save(os.path.join(HERE, "swamp_debug.png"))
print("ok")
