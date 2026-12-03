"""
Použití:  python tools/mapgen/gen_shaft.py   (vyžaduje Pillow + numpy)
Výstup:   app/src/main/res/drawable-nodpi/ore_shaft.png     (1 px = 1 art pixel)
          app/src/main/assets/walk/ore_shaft.txt              (mapa chůze, buňka 3 px)
          tools/mapgen/ore_shaft_debug.png, ore_shaft_walk.png

Rudná štola (docs/adr/0146) – Těžba v regionu 2. Vchází se jeskyňkou v pravé stěně Ozvěnového kaňonu.
Rudý pískovec kaňonu, opuštěná důlní štola o třech patrech:
  0  nakládka: koleje od ústí, vozík s kobaltem, výdřeva, lucerny – Kobaltová žíla v levé stěně
  1  obsidiánový sál: vychladlá láva ztuhlá do černého skla, z puklin ještě prosvítá žár – Obsidiánová žíla
  2  kráter: do hory kdysi spadl meteorit; stěny jsou poseté hvězdnými zrny – Hvězdná žíla uprostřed
Žíly kreslí aplikace (Gather2Art.vein) na GatherLayout.PLACES; tady jen blokují chůzi.

Uzly a hrany jsou ZDROJ PRAVDY i pro cave/OreShaft.kt – při změně upravit obojí.
"""
import math, os, sys
import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import gen_caves as G
from gen_caves import Cave, BAYER, WALL, WALL_FH, STEP_FH

ROOT = os.path.join(HERE, "..", "..")
WALK = os.path.join(ROOT, "app", "src", "main", "assets", "walk")
CELL = 3
AW, AH = 150, 420

NODES = {
    "vychod_stoly":     (75, 410),
    "nakladka":         (75, 356),
    "zila_kobalt":      (38, 352),
    "sut":              (114, 346),
    "obsidianovy_sal":  (75, 240),
    "zila_obsidian":    (114, 232),
    "krater":           (75, 128),
    "zila_hvezdna":     (75, 92),
    "hvezdny_prach":    (116, 118),
}
LVL = {"vychod_stoly": 0, "nakladka": 0, "zila_kobalt": 0, "sut": 0,
       "obsidianovy_sal": 1, "zila_obsidian": 1,
       "krater": 2, "zila_hvezdna": 2, "hvezdny_prach": 2}
EDGES = [("vychod_stoly", "nakladka"), ("nakladka", "zila_kobalt"), ("nakladka", "sut"), ("nakladka", "obsidianovy_sal"),
         ("obsidianovy_sal", "zila_obsidian"), ("obsidianovy_sal", "krater"), ("krater", "zila_hvezdna"), ("krater", "hvezdny_prach")]
# pata žíly (střed spodní hrany obrázku 24 × 20) – stejné jako GatherLayout.PLACES v aplikaci
VEINS = {"zila_kobalt": (36, 344), "zila_obsidian": (116, 224), "zila_hvezdna": (75, 84)}

# ── paleta: rudý pískovec kaňonu, uvnitř hory ──
G.WALL_TOP = [(40, 20, 18), (48, 24, 20), (56, 28, 22)]
G.ROCK = [(26, 12, 12), (44, 21, 18), (62, 30, 23), (84, 42, 30), (108, 56, 39)]
G.FACE = [(124, 66, 43), (104, 53, 37), (85, 43, 31), (64, 32, 24)]
G.FLOOR = {0: [(110, 76, 54), (118, 82, 58), (126, 88, 62)],
           1: [(76, 60, 58), (84, 66, 62), (92, 72, 66)],
           2: [(70, 62, 78), (78, 68, 86), (86, 74, 94)]}
G.OUT = (22, 10, 10); G.RIM = (176, 108, 72)
G.MOSS = [(96, 74, 52), (122, 96, 62), (150, 122, 76), (190, 162, 104)]          # prach a lišejník místo mechu
G.STONE = [(122, 96, 84), (148, 118, 100), (174, 144, 122), (90, 70, 62)]
OUT = G.OUT
WOOD = G.WOOD
RAIL = (150, 140, 136)
COBALT = [(26, 34, 122), (34, 64, 192), (60, 120, 240), (200, 230, 255)]
OBSID = [(10, 8, 18), (26, 22, 42), (58, 50, 92), (190, 180, 240)]
STARS = [(46, 122, 184), (92, 200, 236), (180, 244, 255), (255, 255, 255)]
EMBER = (230, 96, 40)
DUST = [(120, 92, 60), (176, 140, 90), (230, 200, 140)]          # trsy suchých rostlin = místa setkání (sut)
STARFERN = [(60, 90, 150), (110, 170, 230), (210, 240, 255)]      # svítící krystalky = místa setkání (kráter)


def main():
    c = Cave("ore_shaft", AW, AH, NODES, EDGES, LVL, seed=146)

    # ── tvar ──
    c.blob(0, 75, 354, 66, 40, rough=0.12, k=1)              # nakládka
    c.rect(0, 60, 380, 91, AH)                               # štola ven do kaňonu
    c.rect(0, 62, 270, 89, 330)                              # rampa k obsidiánovému sálu (dolní půlka)
    c.blob(1, 75, 238, 64, 42, rough=0.16, k=2)              # obsidiánový sál
    c.blob(1, 120, 228, 22, 20, rough=0.22, k=3)             # výklenek s obsidiánem
    c.rect(1, 62, 150, 89, 206)                              # rampa ke kráteru
    c.blob(2, 75, 110, 62, 48, rough=0.10, k=4)              # kráter
    c.carve_nodes()

    c.faces()
    c.paint_base()
    c.rock_mass()
    c.outline()
    c.moss(0.18)
    floor = c.is_floor()

    def face_top(x, y):
        yy = y
        while yy > 0 and c.face[yy, x] < 0 and c.H[yy, x] < WALL: yy -= 1
        while yy > 0 and c.face[yy - 1, x] >= 0: yy -= 1
        return yy if c.face[yy, x] >= 0 else None

    # ── schody mezi patry ──
    stairs_walk = []
    for lo, hi in (("nakladka", "obsidianovy_sal"), ("obsidianovy_sal", "krater")):
        x, y = c.crossing(lo, hi, LVL[lo], LVL[hi])
        yy = y
        while yy + 1 < AH and c.face[yy + 1, x] < 0 and c.H[yy + 1, x] == LVL[hi]: yy += 1
        c.stairs(x, yy - 2, yy + STEP_FH + 2, w=9)
        stairs_walk.append((x - 6, yy - 4, x + 7, yy + STEP_FH + 5))

    # ── koleje od ústí přes nakládku až pod kráter ──
    for y in range(140, AH):
        for rx in (71, 79):
            if floor[y, rx] or c.face[y, rx] >= 0: c.px(rx, y, RAIL)
        if y % 3 == 0:
            for x in range(70, 81):
                if x not in (71, 79) and (floor[y, x] or c.face[y, x] >= 0): c.px(x, y, WOOD[1])

    # ── výdřeva a lucerny ──
    for (x, y) in ((40, 330), (110, 326), (44, 214), (100, 212)):
        t = face_top(x, y)
        if t is not None and c.faceH[t, x] >= WALL_FH: c.support(x, t)
    for (x, y) in ((60, 330), (92, 330), (58, 214), (94, 214), (48, 96), (102, 96)):
        t = face_top(x, y)
        if t is not None: c.lantern(x, t + 3)

    # vozík plný kobaltu na koleji a bedny u stěny
    def cart(cx, cy):
        c.blocks.append((cx - 8, cy - 12, cx + 9, cy + 1))
        for y in range(cy - 11, cy - 3):
            for x in range(cx - 7, cx + 8):
                e = x in (cx - 7, cx + 7) or y in (cy - 11, cy - 4)
                if e: col = OUT
                elif y > cy - 9: col = (96, 88, 92) if x < cx + 3 else (70, 64, 70)
                else: col = COBALT[2] if (x + y) % 3 == 0 else (COBALT[1] if (x - y) % 4 else COBALT[3])
                c.px(x, y, col)
        for x in (cx - 4, cx + 4):
            c.px(x, cy - 3, OUT); c.px(x, cy - 2, (60, 56, 60))
    cart(98, 384)
    for (bx, by) in ((24, 372), (30, 377), (126, 380)):
        c.blocks.append((bx - 3, by - 5, bx + 4, by + 1))
        for y in range(by - 5, by + 1):
            for x in range(bx - 3, bx + 4):
                e = x in (bx - 3, bx + 3) or y in (by - 5, by)
                c.px(x, y, OUT if e else ((92, 52, 30) if y == by - 3 or x == bx else ((214, 160, 96) if y == by - 4 else (168, 112, 62))))

    # ── kobalt: modré krystaly ve stěnách kolem žíly ──
    for (x, y) in ((18, 334), (26, 326), (54, 326), (14, 352)):
        c.crystal_cluster(x, y, COBALT, 3)
        c.lights.append((x, y - 3, 14, 0.3, COBALT[2]))

    # ── obsidiánový sál: černé skleněné hroty u stěn, žhnoucí praskliny v podlaze ──
    def shard(x, y, h, lean):
        for k in range(h):
            w = max(0, (h - k) // 3)
            xx = x + (lean * k) // 3
            for dx in range(-w, w + 1):
                c.px(xx + dx, y - k, OBSID[2] if dx < 0 else (OBSID[1] if dx == 0 else OBSID[0]))
        c.px(x + (lean * (h - 1)) // 3, y - h, OBSID[3])
        for dx in (-2, -1, 0, 1, 2): c.px(x + dx, y + 1, OUT)
        c.blocks.append((x - 2, y - h, x + 3, y + 2))
    for (x, y, h, l) in ((22, 236, 8, 1), (28, 250, 5, 0), (40, 212, 6, -1), (128, 250, 6, -1), (98, 262, 5, 1), (56, 262, 4, 0)):
        if floor[y, x]: shard(x, y, h, l)
    r = np.random.default_rng(9)
    for (x0, y0, n) in ((36, 246, 14), (88, 254, 12), (60, 224, 10), (104, 218, 9)):
        x, y = x0, y0
        for i in range(n):
            if floor[y, x]:
                c.px(x, y, OUT)
                if i % 2 == 0: c.px(x + 1, y, EMBER)
                c.lights.append((x, y, 6, 0.08, EMBER))
            x += 1; y += int(r.integers(-1, 2))
    # ztuhlé lávové jazyky na podlaze sálu: lesklé černé plotny s fialovým odleskem na horní hraně
    for (lx, ly, rx, ry) in ((46, 228, 14, 5), (100, 250, 12, 4), (70, 262, 10, 3), (34, 256, 7, 3)):
        for y in range(ly - ry - 1, ly + ry + 2):
            for x in range(lx - rx - 1, lx + rx + 2):
                if not floor[y, x]: continue
                d = math.hypot((x - lx) / rx, (y - ly) / ry) + 0.12 * math.sin(x * 0.9 + y)
                if d < 0.86: c.px(x, y, OBSID[1] if (x - lx) + (y - ly) * 2 > -rx * 0.4 else OBSID[2])
                elif d < 1.0: c.px(x, y, OUT)
        for k in range(-rx // 2, rx // 3): c.px(lx + k, ly - ry + 1, OBSID[3] if k % 3 else OBSID[2])

    # ── kráter: popraskaná prohlubeň, hvězdná zrna ve stěnách, chladná záře ──
    cx, cy = 75, 122
    for y in range(cy - 20, cy + 22):
        for x in range(cx - 40, cx + 41):
            if not floor[y, x]: continue
            d = math.hypot((x - cx) / 38, (y - cy) / 18)
            if 0.78 < d < 0.92: c.img[y, x] = np.array(c.img[y, x]) * 0.62                      # val kráteru
            elif d <= 0.78 and (x * 7 + y * 13) % 29 == 0: c.px(x, y, STARS[1])                    # hvězdný prach
    for y in range(20, 175):
        for x in range(AW):
            if c.H[y, x] == WALL and (x * 31 + y * 17) % 53 == 0 and math.hypot(x - cx, (y - cy) * 1.4) < 90:
                c.px(x, y, STARS[2] if (x + y) % 3 else STARS[3])
    for (x, y) in ((30, 104), (122, 96), (40, 142)):
        c.crystal_cluster(x, y, STARS, 2)
        c.lights.append((x, y - 3, 14, 0.3, STARS[2]))
    c.lights.append((cx, VEINS["zila_hvezdna"][1] - 8, 30, 0.55, STARS[2]))
    for (x, y, rr) in ((30, 130, 3), (118, 146, 3), (36, 386, 2)):
        c.boulder(x, y, rr)
    for (x, y, h) in ((128, 342, 5), (20, 280, 4), (130, 210, 5), (22, 120, 4)):
        if floor[y, x]: c.stalagmite(x, y, h)

    # ── místa setkání ──
    fern = G.FERN
    G.FERN = DUST; c.encounter_patch(*NODES["sut"])
    G.FERN = STARFERN; c.encounter_patch(*NODES["hvezdny_prach"])
    G.FERN = fern

    # žíly kreslí aplikace – jen se přes ně nechodí
    for (vx, vy) in VEINS.values():
        c.blocks.append((vx - 10, vy - 9, vx + 11, vy))
        c.lights.append((vx, vy - 8, 18, 0.25, (255, 220, 170)))

    c.lights.append((75, AH + 6, 40, 0.75, G.WARM))           # denní světlo z kaňonu
    c.lighting(ambient=0.5)
    c.warm_exit(60, 91, 384)

    # ── výstupy ──
    c.save()
    walk = c.is_floor() & ~c.water
    for (x0, y0, x1, y1) in c.blocks:
        walk[max(0, y0):max(0, y1), max(0, x0):max(0, x1)] = False
    for (x0, y0, x1, y1) in stairs_walk:
        walk[y0:y1, x0:x1] = True
    gw, gh = math.ceil(AW / CELL), math.ceil(AH / CELL)
    rows = []
    for gy in range(gh):
        row = ""
        for gx in range(gw):
            cell = walk[gy * CELL:(gy + 1) * CELL, gx * CELL:(gx + 1) * CELL]
            row += "." if cell.mean() >= 0.5 else "#"
        rows.append(row)
    for n, (x, y) in NODES.items():
        rr = list(rows[y // CELL]); rr[x // CELL] = "."; rows[y // CELL] = "".join(rr)
    os.makedirs(WALK, exist_ok=True)
    with open(os.path.join(WALK, "ore_shaft.txt"), "w") as f:
        f.write(f"# mapa chůze ore_shaft: obrázek {AW}x{AH}, buňka {CELL} px (tools/mapgen/gen_shaft.py)\n")
        f.write(f"{AW} {AH} {CELL}\n")
        f.write("\n".join(rows) + "\n")
    print("ok", AW, AH)


if __name__ == "__main__":
    main()
