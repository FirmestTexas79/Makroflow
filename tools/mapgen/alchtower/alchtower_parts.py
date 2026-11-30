"""
Díly Charmirřiny věže v Bludné bažině (region 2, docs/adr/0129). Pohled 3/4 shora jako Stará kovárna, světlo shora
zleva, objemy stínované po tónech s ditherem, obrys selout. Paleta navazuje na laboratoř Alchymie (gen_alchemy.py):
fialově šedý kámen, dub, měď, mosaz, sklo s tyrkysovou a růžovou září.
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "ashplain")); sys.path.insert(0, os.path.join(HERE, "..", "tower"))
from pix import Spr, c  # noqa: E402
from figures import sphere, cylinder, selout, _pick  # noqa: E402

STONE = [c(0x141020), c(0x1E182A), c(0x2A2238), c(0x382E48), c(0x483E5A), c(0x5C526E), c(0x746A86), c(0x8E86A0)]
FLOOR = [c(0x1A1622), c(0x26202E), c(0x332B3C), c(0x41384A), c(0x51475A), c(0x62586A), c(0x766C7E)]
WOOD = [c(0x1C100E), c(0x2E1C16), c(0x46291E), c(0x603A28), c(0x7E5034), c(0x9E6A44), c(0xBC8858)]
DWOOD = [c(0x120A0A), c(0x1E1210), c(0x2C1C16), c(0x3C281E), c(0x4E3628)]
IRON = [c(0x0C0A10), c(0x18161E), c(0x26242E), c(0x383644), c(0x4E4C5C), c(0x6C6A7C), c(0x9896A8), c(0xD0CEDC)]
COPPER = [c(0x3A160E), c(0x62281A), c(0x8C4026), c(0xB45E36), c(0xD8844E), c(0xF2B07A), c(0xFFE0B8)]
BRASS = [c(0x3A2410), c(0x6A4A1C), c(0xA07428), c(0xD0A040), c(0xF0D070), c(0xFFF2B0)]
TEAL = [c(0x0A2A2A), c(0x10484A), c(0x1A7470), c(0x2AA49A), c(0x56D8C4), c(0xA6FFEC), c(0xEAFFF8)]
PINK = [c(0x3A0E2A), c(0x6A1A48), c(0xA02A6E), c(0xD04A96), c(0xF27CBC), c(0xFFB6DC), c(0xFFE6F2)]
VIOLET = [c(0x1E0E34), c(0x3A1A5E), c(0x5E2C8E), c(0x8A48BE), c(0xB878E2), c(0xE2B6FA)]
GLASS = {"teal": TEAL[1:6], "pink": PINK[1:6], "amber": [c(0x3A2208), c(0x7A4A10), c(0xC08020), c(0xF8D070), c(0xFFF0C0)],
         "green": [c(0x0C2A14), c(0x1A5A28), c(0x38A048), c(0x7AD880), c(0xC8F8C8)], "violet": VIOLET[1:6],
         "blue": [c(0x0C1A3A), c(0x1A3A7A), c(0x3A6AC0), c(0x80B0F0), c(0xD0E6FF)]}
HERB = [c(0x1A2416), c(0x2C3E22), c(0x44602E), c(0x66843C), c(0x92A85A)]
FLOWER = [c(0x50183A), c(0x84305C), c(0xBA5A8A), c(0xE292B8)]
WAX = [c(0x786058), c(0xB09684), c(0xDCC8AA), c(0xF6EACE), c(0xFFFAEC)]
FLAME = [c(0xC04A10), c(0xF08A20), c(0xFFC850), c(0xFFF2C0)]
BONE = [c(0x5A4A3C), c(0x8C7A62), c(0xBEAA8A), c(0xE2D4B4), c(0xF8F0DC)]
APPLE = [c(0x3A0C0C), c(0x7A1A16), c(0xB4302A), c(0xE05A44), c(0xFFA08A)]
FISH = [c(0x1C2A36), c(0x34505E), c(0x5A7C88), c(0x8EB0B8), c(0xD0E4E8)]
CLOTH = [c(0x241A1E), c(0x3E2C30), c(0x5A4246), c(0x7A5C5C), c(0x9A7C74)]
SACK = [c(0x3A2C1E), c(0x5A4630), c(0x7E6646), c(0xA08862), c(0xC4AE84)]
BOOKS = [[c(0x3A0E1A), c(0x6A1A2E), c(0x9A2E44)], [c(0x0E2A2A), c(0x1A4A46), c(0x2E7068)], [c(0x2A1A3E), c(0x46306A), c(0x6A4C96)],
         [c(0x3A2A0E), c(0x6A4A1A), c(0x9A7030)], [c(0x1A2A14), c(0x2E4A22), c(0x4A6E34)]]
OUT = c(0x140C16)


def _h(x, y, s=0):
    return ((x * 73856093) ^ (y * 19349663) ^ (s * 83492791)) & 0xFFFF


def ell(x, y, cx, cy, rx, ry):
    return ((x + .5 - cx) / rx) ** 2 + ((y + .5 - cy) / ry) ** 2


# ════════════════════════════════════════════════════════════════════════════
#  KOTEL NA KRBU – srdce věže, odtud se otevírá Alchymie
# ════════════════════════════════════════════════════════════════════════════
def cauldron_hearth(W=46, H=42):
    """Nízký kruhový krb z kamenů, v něm růžovofialový čarovný oheň, nad ním litinový kotel na třech nohách
    s tyrkysovou hladinou (bubliny a páru kreslí aplikace), z kotle trčí měděná naběračka."""
    s = Spr(W, H)
    cx = W / 2
    # krb: prstenec kamenů (spodní elipsa), každý kámen koule
    ring = []
    for i in range(14):
        a = math.pi * 2 * i / 14
        ring.append((cx + math.cos(a) * 19, H - 8 + math.sin(a) * 6, a))
    back = [r for r in ring if math.sin(r[2]) < 0]; front = [r for r in ring if math.sin(r[2]) >= 0]
    for (x, y, a) in back:
        sphere(s, x, y, 4.2, 3.2, STONE[2:8], amb=0.3)
    # žhavé lože uvnitř krbu
    for y in range(H - 14, H - 3):
        for x in range(4, W - 4):
            if ell(x, y, cx, H - 8, 17, 5) <= 1:
                d = math.sqrt(ell(x, y, cx, H - 8, 17, 5))
                s.px(x, y, PINK[4] if d < 0.35 else PINK[3] if d < 0.6 else VIOLET[3] if d < 0.85 else VIOLET[2])
    # plameny (jazyky) pod kotlem
    for i, fx in enumerate((cx - 10, cx - 5, cx, cx + 5, cx + 10)):
        hgt = 6 + (i * 3) % 4
        for k in range(hgt):
            w = max(0, 2 - k // 3)
            for dx in range(-w, w + 1):
                col = PINK[6] if k < 2 and dx == 0 else PINK[5] if k < 3 else PINK[4] if k < 5 else VIOLET[4]
                s.px(fx + dx + (1 if k > 3 and i % 2 else 0), H - 9 - k, col)
    # nohy kotle
    for lx in (cx - 11, cx + 1, cx + 10):
        for y in range(H - 16, H - 7):
            s.px(lx, y, IRON[2]); s.px(lx + 1, y, IRON[1])
    # tělo kotle: zploštělá koule, kovový odlesk
    sphere(s, cx, 20, 17, 13, IRON[1:8], amb=0.12)
    # spodní odraz ohně na kotli
    for y in range(26, 34):
        for x in range(int(cx - 15), int(cx + 15)):
            if ell(x, y, cx, 20, 17, 13) <= 1 and y > 27:
                s.a[y, x, :3] = np.clip(s.a[y, x, :3] * 0.6 + np.array([150, 60, 130]) * 0.4, 0, 255)
    # okraj (silný litý lem) a hladina
    for y in range(4, 14):
        for x in range(0, W):
            e = ell(x, y, cx, 9, 18, 5)
            if e <= 1:
                inner = ell(x, y, cx, 9, 15.5, 3.6)
                if inner <= 1:
                    d = math.sqrt(inner)
                    v = 0.9 - d * 0.5 + (0.15 if (x + y * 3) % 7 == 0 else 0)
                    s.px(x, y, _pick(TEAL[1:7], max(0, min(1, v)), x, y))
                else:
                    top = y < 9
                    s.px(x, y, IRON[6] if top and x < cx else IRON[5] if top else IRON[3] if x < cx else IRON[2])
    # odlesky na hladině a jedna bublina
    for (x, y) in ((cx - 6, 8), (cx - 5, 8), (cx + 4, 10)):
        s.px(x, y, TEAL[6])
    for (x, y) in ((cx + 2, 7), (cx + 3, 6), (cx + 4, 7), (cx + 3, 8)):
        s.px(x, y, TEAL[5])
    # ucha kotle
    for side in (-1, 1):
        for k in range(4):
            s.px(cx + side * (18 + (1 if 0 < k < 3 else 0)), 12 + k, IRON[4] if side < 0 else IRON[2])
    # naběračka: měděná rukojeť opřená o okraj
    for k in range(13):
        x = cx + 6 + k * 0.55; y = 7 - k * 0.6
        s.px(x, y, COPPER[4] if k % 3 else COPPER[5]); s.px(x + 1, y, COPPER[2])
    # přední kameny krbu přes kotel
    for (x, y, a) in sorted(front, key=lambda r: r[1]):
        sphere(s, x, y, 4.2, 3.2, STONE[2:8], amb=0.3)
    return selout(s, 0.5, 0.85)


def hood(W=44, H=40):
    """Měděný komínový klobouk nad kotlem: široký zvon s lemem a nýty, zespodu tmavé hrdlo, patina; nahoře roura."""
    s = Spr(W, H)
    cx = W / 2
    PIPE = 14
    for y in range(H):
        if y < PIPE: hw = 3.5
        else: hw = 6 + (y - PIPE) ** 1.25 * 0.62
        hw = min(hw, W / 2 - 0.5)
        for x in range(int(cx - hw), int(cx + hw) + 1):
            nx = (x + .5 - cx) / max(1, hw)
            v = 0.6 - nx * 0.42 - (0.1 if y < PIPE else 0) + (0.1 if y > H - 4 else 0)
            col = _pick(COPPER[1:7], max(0, min(1, v)), x, y)
            if _h(x, y, 5) % 13 == 0 and y > PIPE + 3: col = c(0x4A8E7A) if _h(x, y, 6) % 2 else c(0x6AB09A)   # patina
            s.px(x, y, col)
        if y in (4, 9) or y == PIPE:
            for x in range(int(cx - hw), int(cx + hw) + 1): s.px(x, y, COPPER[5] if x < cx else COPPER[2])
    for x in range(1, W - 1):                                            # lem a tmavé hrdlo zespodu
        s.px(x, H - 3, COPPER[5] if x < cx else COPPER[3]); s.px(x, H - 2, COPPER[2])
    for x in range(5, W - 5): s.px(x, H - 1, c(0x1A0C10))
    for y in (PIPE + 8, PIPE + 16):                                      # nýty
        hw = min(6 + (y - PIPE) ** 1.25 * 0.62, W / 2 - 0.5)
        for x in (cx - hw + 2, cx - hw / 2, cx + hw / 2, cx + hw - 2): s.px(x, y, COPPER[6])
    return selout(s, 0.5, 0.85)


# ════════════════════════════════════════════════════════════════════════════
#  PODSTAVEC NA RELIKVII (Kámen mudrců, Věčný alembik, Ouroboros)
# ════════════════════════════════════════════════════════════════════════════
def pedestal():
    """Podstavec 12 × 18 z fialového kamene: deska s mosaznou obrubou a tyrkysově žhnoucím lůžkem, točený dřík, pata."""
    s = Spr(12, 18)
    for x in range(12):
        for y in range(4):
            col = STONE[6] if y == 0 else STONE[5] if x < 6 else STONE[4]
            if y == 3: col = BRASS[3] if x % 3 else BRASS[4]
            s.px(x, y, col)
    for x in range(4, 8): s.px(x, 1, TEAL[3])
    s.px(5, 1, TEAL[5]); s.px(6, 1, TEAL[4])
    for y in range(4, 14):
        for x in range(3, 9):
            col = STONE[5] if x < 5 else STONE[4] if x < 7 else STONE[3]
            if (y + (x // 2)) % 4 == 0: col = STONE[3] if x < 6 else STONE[2]     # točené rýhy
            s.px(x, y, col)
    for y in range(14, 18):
        for x in range(1 if y > 14 else 2, 11 if y > 14 else 10):
            col = STONE[5] if x < 6 else STONE[4]
            if y == 14: col = BRASS[3]
            if y == 17: col = STONE[2]
            s.px(x, y, col)
    return selout(s, 0.5, 0.85)


# ════════════════════════════════════════════════════════════════════════════
#  DESTILACE
# ════════════════════════════════════════════════════════════════════════════
def table(W, H, top_h=8):
    """Dubový stůl v pohledu 3/4: deska s letami (vidět plocha i hrana), čtyři nohy."""
    s = Spr(W, H)
    for y in range(H - top_h - 10, H):
        for x in (2, 3, W - 4, W - 3):
            if y > H - top_h - 6:
                s.px(x, y, WOOD[2] if x in (3, W - 3) else WOOD[3])
    t0 = H - top_h - 12
    for y in range(t0, t0 + top_h):
        for x in range(0, W):
            grain = (x * 3 + (y - t0) * 11 + _h(x // 7, y, 2) % 3) % 9 == 0
            s.px(x, y, WOOD[4] if grain else WOOD[5] if y == t0 else WOOD[4] if x < W * 0.6 else WOOD[3])
    for y in range(t0 + top_h, t0 + top_h + 3):                       # čelní hrana desky
        for x in range(0, W):
            s.px(x, y, WOOD[3] if y == t0 + top_h else WOOD[2])
    return s, t0


def still_table(W=42, H=40):
    """Stůl s destilací: měděný kotlík nad modrým plamínkem, labutí krk do chladiče a do baňky s růžovým destilátem,
    stojánek se třemi zkumavkami, rozlitá kapka a svíčka."""
    s, t0 = table(W, H, 9)
    # kahan
    for x in range(7, 13): s.px(x, t0 + 3, BRASS[3]); s.px(x, t0 + 4, BRASS[2])
    for (x, y, col) in ((9, t0 + 1, GLASS["blue"][3]), (10, t0 + 1, GLASS["blue"][4]), (10, t0, GLASS["blue"][3]), (9, t0 + 2, GLASS["blue"][2])):
        s.px(x, y, col)
    # měděný kotlík (alembik)
    sphere(s, 10, t0 - 5, 6, 5.5, COPPER[1:7], amb=0.2)
    for y in range(t0 - 14, t0 - 9):                                   # hlava
        for x in range(8, 13): s.px(x, y, COPPER[5] if x < 10 else COPPER[3])
    sphere(s, 10, t0 - 15, 3, 2.4, COPPER[2:7], amb=0.25)
    # labutí krk
    for k in range(22):
        x = 12 + k; y = t0 - 15 + (k * k) / 44
        s.px(x, y, COPPER[4]); s.px(x, y + 1, COPPER[2])
    # baňka s destilátem
    bx, by = 34, t0 - 4
    sphere(s, bx, by, 5, 4.5, GLASS["pink"], amb=0.35)
    for y in range(int(by - 10), int(by - 4)):
        s.px(bx - 1, y, c(0xD8E8F0)); s.px(bx, y, c(0x9AB0C0))
    s.px(bx - 2, by - 2, PINK[6]); s.px(bx - 3, by - 1, PINK[6])
    # stojánek se zkumavkami
    for x in range(18, 29): s.px(x, t0 - 2, WOOD[5]); s.px(x, t0 - 1, WOOD[3])
    for i, g in enumerate(("teal", "amber", "violet")):
        x = 20 + i * 3
        for y in range(t0 - 9, t0 + 1):
            s.px(x, y, GLASS[g][3] if y > t0 - 5 else c(0xC8DCE8) if y > t0 - 8 else c(0xE8F2F8))
            s.px(x + 1, y, GLASS[g][1] if y > t0 - 5 else c(0x8AA0B0))
    # kaluž na desce a svíčka
    for x in range(27, 31): s.px(x, t0 + 5, TEAL[3])
    s.px(28, t0 + 4, TEAL[4])
    for y in range(t0 - 4, t0 + 4):
        s.px(4, y, WAX[3]); s.px(5, y, WAX[2])
    s.px(4, t0 - 5, FLAME[2]); s.px(4, t0 - 6, FLAME[3]); s.px(5, t0 - 5, FLAME[1])
    return selout(s, 0.5, 0.85)


# ════════════════════════════════════════════════════════════════════════════
#  KNIHOVNA A PULT S GRIMOÁREM
# ════════════════════════════════════════════════════════════════════════════
def bookshelf(W=22, H=58):
    """Vysoký regál: čtyři police knih (různé výšky a barvy, některé nakloněné – věž se naklání),
    sklenice s okem a lebečka ptáka, nahoře srolované svitky."""
    s = Spr(W, H)
    for y in range(H):
        for x in range(W):
            side = x < 2 or x > W - 3
            col = WOOD[4] if x == 0 else WOOD[2] if x >= W - 2 else WOOD[1] if not side else WOOD[3]
            s.px(x, y, col)
    for y in range(0, 3):
        for x in range(W): s.px(x, y, WOOD[5] if y == 0 else WOOD[4])
    shelves = [3, 16, 29, 42, H - 4]
    for sy in shelves[1:]:
        for x in range(1, W - 1):
            s.px(x, sy, WOOD[5]); s.px(x, sy + 1, WOOD[3])
    rr = np.random.default_rng(9)
    for si in range(4):
        top, bot = shelves[si] + 2, shelves[si + 1] - 1
        x = 2
        while x < W - 3:
            if si == 1 and 8 <= x <= 12:                                  # sklenice s okem
                for yy in range(bot - 7, bot + 1):
                    for xx in range(8, 13):
                        s.px(xx, yy, GLASS["green"][2] if xx < 11 else GLASS["green"][1])
                s.px(10, bot - 4, BONE[4]); s.px(11, bot - 4, BONE[3]); s.px(10, bot - 3, c(0x2A1A30))
                s.px(9, bot - 8, BRASS[3]); s.px(10, bot - 8, BRASS[3]); s.px(11, bot - 8, BRASS[2])
                x = 14; continue
            if si == 3 and x > 11:                                       # ptačí lebka a svitky
                sphere(s, 15, bot - 3, 3, 2.5, BONE[1:5], amb=0.3)
                s.px(14, bot - 3, c(0x2A1E1C)); s.px(17, bot - 2, BONE[2]); s.px(18, bot - 2, BONE[1])
                break
            bw = int(rr.integers(2, 4)); bh = int(rr.integers(8, bot - top + 1))
            pal = BOOKS[int(rr.integers(0, len(BOOKS)))]
            lean = 1 if (si == 2 and x > 12) else 0                      # spadlé ke straně
            for k in range(bw):
                for yy in range(bot - bh + 1, bot + 1):
                    off = lean * ((bot - yy) // 4)
                    s.px(x + k + off, yy, pal[2] if k == 0 else pal[1] if k < bw - 1 else pal[0])
                if bh > 8: s.px(x + k + lean * ((bot - (bot - bh + 3)) // 4), bot - bh + 3, BRASS[3])
            x += bw
    for i in range(3):                                                   # svitky nahoře
        sphere(s, 5 + i * 5, -0.5, 2.5, 2, BONE[2:5], amb=0.3)
    return selout(s, 0.5, 0.85)


def lectern(W=18, H=30):
    """Pult z tmavého dřeva s otevřeným grimoárem: na stránce nakreslená Charmirřina spirála, záložka, svíčka."""
    s = Spr(W, H)
    cx = W // 2
    for y in range(12, H - 2):                                           # noha
        for x in range(cx - 2, cx + 2): s.px(x, y, WOOD[4] if x < cx else WOOD[2])
    for x in range(cx - 6, cx + 6):
        s.px(x, H - 2, WOOD[3]); s.px(x, H - 1, WOOD[1])
    for y in range(4, 13):                                               # šikmá deska
        for x in range(1, W - 1):
            s.px(x, y, WOOD[3] if y > 10 else WOOD[2])
    for y in range(2, 10):                                               # kniha – dvě stránky
        for x in range(2, W - 2):
            page = BONE[4] if x < cx else BONE[3]
            if x in (cx - 1, cx): page = BONE[2]
            s.px(x, y, page)
    for y in (4, 6, 8):                                                  # řádky textu vlevo
        for x in range(3, cx - 2, 1):
            if (x + y) % 3: s.px(x, y, c(0x6A5A5A))
    for k in range(18):                                                  # spirála vpravo
        a = k * 0.55; r = 0.25 * k
        s.px(cx + 3 + math.cos(a) * r, 6 + math.sin(a) * r * 0.7, PINK[3])
    for y in range(9, 14): s.px(cx + 1, y, PINK[3])                       # záložka
    for y in range(-1, 3): s.px(W - 3, y + 1, WAX[3])                     # svíčka na rohu
    s.px(W - 3, 0, FLAME[2])
    return selout(s, 0.5, 0.85)


# ════════════════════════════════════════════════════════════════════════════
#  SPÍŽ SUROVIN (sad, jezero, hrobka) A BYLINKY
# ════════════════════════════════════════════════════════════════════════════
def basket_apples(W=18, H=14):
    s = Spr(W, H)
    cylinder(s, 1, W - 2, 5, H - 1, SACK, amb=0.3)
    for y in range(5, H):
        for x in range(1, W - 1):
            if (x + y) % 3 == 0: s.px(x, y, SACK[1])                      # proplétání
    for (x, y) in ((4, 4), (8, 3), (12, 4), (6, 1), (10, 1), (14, 2)):
        sphere(s, x, y, 2.6, 2.4, APPLE, amb=0.3)
    s.px(8, 0, HERB[2]); s.px(10, -1 + 1, HERB[3])
    return selout(s, 0.5, 0.85)


def fish_barrel(W=16, H=22):
    """Soudek s rybami (z jezera): ocasy trčí nahoru, obruče, mokrá skvrna."""
    s = Spr(W, H)
    cylinder(s, 1, W - 2, 6, H - 1, DWOOD[1:] + [WOOD[4]], amb=0.3)
    for y in (9, 17):
        for x in range(1, W - 1): s.px(x, y, IRON[4] if x < W // 2 else IRON[2])
    for y in range(3, 8):
        for x in range(1, W - 1):
            if ell(x, y, W / 2, 6, W / 2 - 1, 2.5) <= 1: s.px(x, y, DWOOD[1])
    for i, (x, h) in enumerate(((4, 5), (8, 7), (11, 4))):               # ocasy ryb
        for k in range(h):
            s.px(x, 6 - k, FISH[3] if k < h - 1 else FISH[4]); s.px(x + 1, 6 - k, FISH[1])
        s.px(x - 1, 6 - h, FISH[2]); s.px(x + 2, 6 - h, FISH[2]); s.px(x - 1, 5 - h, FISH[3]); s.px(x + 2, 5 - h, FISH[1])
        s.px(x, 6 - h, (0, 0, 0, 0)); s.px(x + 1, 6 - h, (0, 0, 0, 0))
    return selout(s, 0.5, 0.85)


def bone_crate(W=18, H=16):
    """Bedna s kostmi z hrobky – žebra a stehenní kost přes okraj."""
    s = Spr(W, H)
    for y in range(4, H):
        for x in range(W):
            plank = (y - 4) // 4
            s.px(x, y, WOOD[3] if x < W * 0.5 else WOOD[2])
            if (y - 4) % 4 == 0: s.px(x, y, WOOD[1])
        s.px(0, y, WOOD[4]); s.px(W - 1, y, WOOD[1])
    for x in range(W): s.px(x, 4, WOOD[5]); s.px(x, 5, WOOD[1])
    for k in range(12):                                                  # stehenní kost
        s.px(3 + k, 3 - k // 4, BONE[3]); s.px(3 + k, 4 - k // 4, BONE[1])
    sphere(s, 3, 3, 1.6, 1.6, BONE[2:5]); sphere(s, 15, 0, 1.6, 1.6, BONE[2:5])
    for i in range(3):                                                   # žebra
        for k in range(5):
            s.px(6 + i * 3 + (1 if k in (1, 2) else 0), 1 + k, BONE[4] if k < 2 else BONE[3])
    return selout(s, 0.5, 0.85)


def sack(W=14, H=14, tie=HERB):
    s = Spr(W, H)
    sphere(s, W / 2, H - 6, W / 2 - 0.5, 6, SACK, amb=0.3)
    for y in range(1, 5):
        for x in range(int(W / 2 - 2), int(W / 2 + 2)): s.px(x, y, SACK[3] if x < W / 2 else SACK[2])
    for x in range(int(W / 2 - 2), int(W / 2 + 2)): s.px(x, 4, tie[2])
    return selout(s, 0.5, 0.85)


def herb_rack(W=32, H=34):
    """Sušák na bylinky: dva stojany s nožkami, dvě tyčky; z každé visí na provázku svazky bylin hlavou dolů
    (listy se rozevírají), sušené růžové květy a cop česneku."""
    s = Spr(W, H)
    for x in (2, W - 3):                                                 # stojany a nožky
        for y in range(1, H - 1):
            s.px(x, y, WOOD[5] if x == 2 else WOOD[3]); s.px(x + 1, y, WOOD[2])
        for k in range(-3, 5):
            s.px(x + k, H - 1, WOOD[3] if k < 1 else WOOD[2])
    rr = np.random.default_rng(4)
    for bar_y, kinds in ((2, (0, 2, 0, 3, 0)), (17, (2, 0, 3, 0, 2))):
        for x in range(1, W - 1): s.px(x, bar_y, WOOD[6]); s.px(x, bar_y + 1, WOOD[3])
        for i, kind in enumerate(kinds):
            x = 6 + i * 5
            s.px(x, bar_y + 2, CLOTH[3])
            if kind == 3:                                                # cop česneku
                for k in range(4):
                    sphere(s, x + (k % 2) * 0.6, bar_y + 4 + k * 2.4, 1.9, 1.5, BONE[1:5], amb=0.35)
                continue
            pal = FLOWER if kind == 2 else HERB
            L = int(rr.integers(9, 12))
            s.px(x, bar_y + 3, CLOTH[2])
            for k in range(L):
                w = min(2, k // 3)
                for dx in range(-w, w + 1):
                    if abs(dx) == w and w > 0 and rr.uniform() < 0.35: continue
                    tone = 3 if dx < 0 else 2 if dx == 0 else 1
                    if k == L - 1: tone = 1
                    s.px(x + dx, bar_y + 4 + k, pal[min(len(pal) - 1, tone)])
                if kind == 2 and k > 2 and k % 2 == 0:
                    s.px(x + (1 if k % 4 else -1) * w, bar_y + 4 + k, FLOWER[3])
                if kind == 0 and k > 2 and k % 3 == 1:                   # lístek odstávající do strany
                    s.px(x + (w + 1) * (1 if k % 2 else -1), bar_y + 4 + k, HERB[3])
    return selout(s, 0.5, 0.85)


# ════════════════════════════════════════════════════════════════════════════
#  TOČITÉ SCHODY NAHORU
# ════════════════════════════════════════════════════════════════════════════
def spiral_stairs(W=36, H=96):
    """Schodiště podél oblé zdi věže: dubové stupně (deska se světlou náběžnou hranou + tmavé čelo) stoupají dozadu
    a nahoru a stáčí se po zdi doprava (nahoře užší – zatáčí za válec), ze strany do místnosti bočnice se zábradlím
    a kuželkami, dole sloupek s mosaznou koulí. Nahoře mizí ve tmě otvoru do patra. Na třetím stupni svíce."""
    s = Spr(W, H)
    N = 14
    RISE = 6
    steps = []
    for i in range(N):
        bend = int(round((1 - math.cos(i * 0.17)) * 11))
        x0 = 6 + bend; x1 = W - 2
        yt = H - 8 - i * RISE
        steps.append((i, x0, x1, yt))
    for (i, x0, x1, yt) in reversed(steps):
        for x in range(x0, x1 + 1):
            fx = (x - x0) / max(1, x1 - x0)
            for y in range(yt, yt + 3):
                v = 0.66 - fx * 0.3 + (0.22 if y == yt + 2 else 0)        # náběžná hrana vpředu nejsvětlejší
                if (x * 5 + i * 3) % 9 == 0 and y < yt + 2: v -= 0.12    # léta
                s.px(x, y, _pick(WOOD[2:7], max(0, min(1, v)), x, y))
            s.px(x, yt + 3, WOOD[1])                                     # stín pod hranou
            for y in range(yt + 4, yt + RISE + 1):
                s.px(x, y, WOOD[3] if fx < 0.4 else WOOD[2])
        for y in range(yt, yt + RISE + 1): s.px(x1, y, DWOOD[2])        # styk se zdí
    for (i, x0, x1, yt) in steps:                                       # bočnice
        for y in range(yt, yt + RISE + 2):
            s.px(x0 - 1, y, WOOD[5]); s.px(x0 - 2, y, WOOD[4]); s.px(x0 - 3, y, WOOD[2])
    tops = []
    for (i, x0, x1, yt) in steps:                                       # kuželky
        if i % 2 or i == 0: continue
        bx = x0 - 2
        for d in range(1, 11):
            col = WOOD[5] if d % 5 not in (0, 1) else WOOD[3]
            s.px(bx, yt - d, col); s.px(bx + 1, yt - d, WOOD[3])
        tops.append((bx, yt - 11))
    x0, yt = steps[0][1], steps[0][3]                                   # sloupek dole
    for d in range(0, 15):
        for k in range(3): s.px(x0 - 4 + k, yt + 3 - d, WOOD[5] if k == 0 else WOOD[4] if k == 1 else WOOD[2])
    sphere(s, x0 - 2.5, yt - 13, 2.2, 2.2, BRASS[1:6], amb=0.3)
    tops = [(x0 - 3, yt - 11)] + tops
    for (ax, ay), (bx_, by_) in zip(tops, tops[1:]):
        n = max(abs(bx_ - ax), abs(by_ - ay)) + 1
        for k in range(n + 1):
            t = k / n
            x = ax + (bx_ - ax) * t; y = ay + (by_ - ay) * t
            s.px(x, y, WOOD[6]); s.px(x + 1, y, WOOD[4]); s.px(x, y + 1, WOOD[2])
    (i, x0, x1, yt) = steps[2]                                          # svíce
    cx_ = x0 + 12
    for d in range(4): s.px(cx_, yt + 1 - d, WAX[3]); s.px(cx_ + 1, yt + 1 - d, WAX[2])
    s.px(cx_ - 1, yt + 2, WAX[2]); s.px(cx_ + 2, yt + 2, WAX[1])
    s.px(cx_, yt - 3, FLAME[2]); s.px(cx_, yt - 4, FLAME[3]); s.px(cx_ + 1, yt - 3, FLAME[1])
    for y in range(H):                                                  # nahoře tma otvoru do patra
        k = max(0.0, 1 - y / (H * 0.45))
        if k > 0:
            for x in range(W):
                if s.a[y, x, 3]:
                    s.a[y, x, :3] = (s.a[y, x, :3] * (1 - 0.92 * k) + np.array([10, 6, 16]) * 0.92 * k).astype(np.uint8)
    return selout(s, 0.5, 0.85)


# ════════════════════════════════════════════════════════════════════════════
#  DROBNOSTI
# ════════════════════════════════════════════════════════════════════════════
def floor_candle(h=6):
    """Silná svíce na podlaze s rozteklým voskem (plamen kreslí i aplikace – blikání)."""
    s = Spr(7, h + 6)
    for y in range(3, h + 3):
        for x in range(2, 5): s.px(x, y, WAX[4] if x == 2 else WAX[3] if x == 3 else WAX[2])
    for x in range(0, 7): s.px(x, h + 4, WAX[2] if x in (0, 6) else WAX[3]); s.px(x, h + 5, WAX[1])
    s.px(1, h + 3, WAX[3]); s.px(5, h + 2, WAX[3]); s.px(5, h + 3, WAX[2])
    s.px(3, 2, IRON[1]); s.px(3, 1, FLAME[2]); s.px(3, 0, FLAME[3]); s.px(2, 1, FLAME[1])
    return selout(s, 0.55, 0.9)


def broom(W=10, H=34):
    """Koště opřené o zeď u dveří."""
    s = Spr(W, H)
    for k in range(H - 12):
        s.px(6 - k * 0.06, k, WOOD[4]); s.px(7 - k * 0.06, k, WOOD[2])
    for y in range(H - 13, H):
        w = 2 + (y - (H - 13)) // 3
        for dx in range(-w, w + 1):
            s.px(5 + dx, y, SACK[3] if (dx + y) % 2 else SACK[2])
    for dx in range(-2, 3): s.px(5 + dx, H - 13, CLOTH[3])
    return selout(s, 0.5, 0.85)


def mushrooms(W=12, H=8):
    """Svítící houbičky v rohu u dveří (vlhko z bažiny)."""
    s = Spr(W, H)
    for (x, y, r) in ((3, 4, 2.2), (7, 3, 2.8), (10, 5, 1.8)):
        for yy in range(int(y), H):
            s.px(x, yy, BONE[3])
        sphere(s, x, y, r, r * 0.7, TEAL[2:7], amb=0.4)
    return selout(s, 0.55, 0.9)


def rolled_flask(W=12, H=7):
    """Lahvička, která se skutálela ke straně (věž se naklání) – na boku, kousek rozlitého růžového."""
    s = Spr(W, H)
    sphere(s, 4, 3.5, 3.5, 3, GLASS["pink"], amb=0.35)
    for x in range(7, 11): s.px(x, 3, c(0xC8DCE8)); s.px(x, 4, c(0x8AA0B0))
    s.px(11, 3, WOOD[4]); s.px(11, 4, WOOD[3])
    s.px(2, 2, PINK[6])
    return selout(s, 0.5, 0.85)


def doormat(W=26, H=8):
    s = Spr(W, H)
    for y in range(H):
        for x in range(W):
            s.px(x, y, SACK[2] if (x // 2 + y) % 2 else SACK[3])
    for x in range(W): s.px(x, 0, SACK[4]); s.px(x, H - 1, SACK[1])
    for k in range(10):                                                  # vetkaná spirála
        a = k * 0.8; r = 0.32 * k
        s.px(W / 2 + math.cos(a) * r * 2, H / 2 + math.sin(a) * r * 0.8, PINK[2])
    return s
