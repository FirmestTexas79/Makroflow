"""
Bylinkářství v Bludné bažině (docs/adr/0144) – objemový pixel art (iconkit): byliny 12 × 12, srpy a Bylinkářův set
16 × 16 a trsy na mapu 24 × 20 ve třech stadiích růstu (posečeno → roste → zralé).
Náhled: python tools/skillart/herb_art.py → tools/skillart/herb_preview.png
"""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from iconkit import Icon, R, sheet  # noqa: E402
import dig_art  # noqa: E402,F401  (rampy: string, clay, amber, bronze, …)

# ── rampy bažiny ──
R["moss"] = [(0x14, 0x2A, 0x1E), (0x24, 0x4A, 0x26), (0x3E, 0x72, 0x2C), (0x6C, 0x9E, 0x38), (0xA8, 0xCC, 0x5A), (0xE0, 0xF4, 0x9C)]
R["moss_red"] = [(0x3A, 0x10, 0x1C), (0x72, 0x1E, 0x26), (0xB0, 0x3A, 0x32), (0xE0, 0x6C, 0x4A), (0xFF, 0xB0, 0x80)]
R["leaf"] = [(0x0E, 0x26, 0x1E), (0x18, 0x48, 0x2A), (0x2A, 0x70, 0x34), (0x52, 0x9E, 0x40), (0x9C, 0xD2, 0x66), (0xE4, 0xFF, 0xB0)]
R["marigold"] = [(0x6A, 0x30, 0x10), (0xC0, 0x70, 0x10), (0xF2, 0xB0, 0x1C), (0xFF, 0xDC, 0x4A), (0xFF, 0xF4, 0xA8), (0xFF, 0xFF, 0xE8)]
R["glow"] = [(0x0A, 0x2A, 0x34), (0x10, 0x56, 0x62), (0x1C, 0x8E, 0x92), (0x40, 0xC8, 0xC0), (0x96, 0xF4, 0xE4), (0xEC, 0xFF, 0xFA)]
R["stalk"] = [(0x3E, 0x34, 0x3A), (0x7A, 0x6C, 0x66), (0xB8, 0xAC, 0x9A), (0xE6, 0xDC, 0xC4), (0xFF, 0xF8, 0xE8)]
R["wisp"] = [(0x22, 0x1C, 0x52), (0x40, 0x3A, 0x9A), (0x6C, 0x74, 0xD8), (0xA4, 0xB8, 0xFA), (0xDA, 0xEA, 0xFF), (0xFF, 0xFF, 0xFF)]
R["nettle"] = [(0x1E, 0x2A, 0x22), (0x34, 0x4C, 0x30), (0x50, 0x6E, 0x3C), (0x78, 0x94, 0x52), (0xAC, 0xBE, 0x7C)]
R["peat"] = [(0x1E, 0x14, 0x12), (0x3A, 0x26, 0x1E), (0x5A, 0x3C, 0x2A), (0x7E, 0x58, 0x3A), (0xA6, 0x7C, 0x52)]

METAL = {"old": "rust", "copper": "copper", "silver": "silver", "gold": "gold"}
HANDLE = {"old": "wood", "copper": "wood", "silver": "linen", "gold": "leather"}


# ═════════ BYLINY 12 × 12 ═════════
def peatmoss(ic=None, ox=0.0, oy=0.0, s=1.0):
    """Rašeliník: hustý polštář mechu, na vrcholcích rudé hvězdičky lístků."""
    own = ic is None
    ic = ic or Icon(12, 12)
    ic.part(ic.ellipse(ox + 6.0 * s, oy + 8.0 * s, 5.4 * s, 3.6 * s), "moss", "dome")
    for (x, y) in ((3.2, 6.2), (6.0, 5.0), (8.8, 6.4), (4.6, 8.4), (7.6, 8.2)):
        ic.part(ic.ellipse(ox + x * s, oy + y * s, 1.4 * s, 1.1 * s), "moss", "dome", bias=0.08)
    for (x, y) in ((3, 5), (6, 4), (9, 5), (5, 7), (8, 7)):
        ic.px(int(ox + x * s), int(oy + y * s), R["moss_red"][3])
        ic.px(int(ox + x * s), int(oy + y * s) - 1, R["moss_red"][2])
    return ic.finish() if own else ic


def marigold():
    """Blatouch: lesklé kulaté listy a dva žluté kalíšky s oranžovým středem."""
    ic = Icon(12, 12)
    ic.part(ic.ellipse(3.4, 8.6, 3.0, 2.4), "leaf", "dome")
    ic.part(ic.ellipse(8.4, 9.0, 3.0, 2.2), "leaf", "dome", bias=-0.05)
    ic.part(ic.line(4.0, 7.0, 4.6, 4.6, 1.0) | ic.line(8.0, 7.6, 7.6, 3.4, 1.0), "leaf", "tube", axis=(4.0, 7.0, 7.6, 3.4))
    for (cx, cy, r) in ((4.4, 3.6, 2.4), (7.8, 2.6, 2.2)):
        ic.part(ic.ellipse(cx, cy, r, r * 0.9), "marigold", "dome")
        ic.px(int(cx), int(cy), R["marigold"][1]); ic.px(int(cx) + 1, int(cy), R["marigold"][0])
    ic.px(3, 2, R["marigold"][5]); ic.px(7, 1, R["marigold"][5])
    return ic.finish()


def glowcap():
    """Svítivka: dvě tyrkysové svítící houby, větší vpředu, tečky na klobouku a záře kolem."""
    ic = Icon(12, 12)
    ic.part(ic.rect(7, 6, 8, 10), "stalk", "vtube")
    ic.part(ic.ellipse(7.8, 5.4, 3.0, 2.0) & ic.rect(0, 2, 11, 6), "glow", "dome", bias=-0.05)
    ic.part(ic.rect(3, 6, 5, 11), "stalk", "vtube")
    ic.part(ic.ellipse(4.2, 5.6, 4.0, 3.0) & ic.rect(0, 1, 11, 6), "glow", "dome")
    for (x, y) in ((3, 3), (5, 4), (2, 5), (8, 4)): ic.px(x, y, R["glow"][5])
    ic.part(ic.ellipse(5.4, 10.8, 5.0, 1.0), "peat", "flat")
    return ic.finish()


def _bell(ic, cx, top, w=2):
    """Svěšený zvonek: úzký nahoře, široký dole, tmavé ústí a svítící tyčinka."""
    for dy in range(4):
        hw = [0.6, 1.2, w, w + 0.4][dy]
        ic.part(ic.rect(int(cx - hw), top + dy, int(cx + hw), top + dy), "wisp", "dome", bias=0.12 - 0.06 * dy)
    for x in range(int(cx - w - 0.4), int(cx + w + 0.4) + 1): ic.shade_px(x, top + 3, -2)
    ic.px(int(cx), top + 4, R["wisp"][5])


def wispbloom():
    """Bludičkový květ: obloukový stonek se dvěma svěšenými bledě modrými zvonky, nad nimi bludná jiskra."""
    ic = Icon(12, 12)
    ic.part(ic.line(5.0, 11.6, 5.4, 5.0, 1.0), "leaf", "tube", axis=(5.0, 11.6, 5.4, 5.0))
    ic.part(ic.line(5.4, 5.0, 8.6, 3.2, 1.0) | ic.line(5.2, 7.6, 2.6, 5.2, 1.0), "leaf", "tube", axis=(5.4, 5.0, 8.6, 3.2))
    ic.part(ic.ellipse(3.4, 10.6, 2.2, 0.9) | ic.ellipse(7.4, 10.2, 2.0, 0.9), "leaf", "dome")
    _bell(ic, 9.0, 3, 1)
    _bell(ic, 2.4, 5, 1)
    for (x, y, k) in ((9, 0, 4), (10, 1, 3), (8, 1, 3)): ic.px(x, y, R["wisp"][k])
    ic.px(9, 1, R["wisp"][5])
    return ic.finish()


# ═════════ SRPY 16 × 16 ═════════
def sickle(tier):
    """Srp: zahnutá čepel do půlměsíce vpravo nahoře, krček a rukojeť šikmo dolů vlevo (starý rezavý s vrubem)."""
    ic = Icon()
    met = METAL[tier]
    ic.part(ic.line(1.2, 15.0, 3.8, 10.8, 2.4), HANDLE[tier], "tube", axis=(1.2, 15.0, 3.8, 10.8))
    if tier == "old":
        for k in (1, 2): ic.part(ic.line(k + 0.2, 14.6 - 1.6 * k, k + 1.6, 15.4 - 1.6 * k, 1.0), "string", "flat")
    ic.part(ic.line(3.4, 11.2, 4.2, 9.6, 2.2), "iron" if tier == "old" else METAL[tier], "tube", axis=(3.4, 11.2, 4.2, 9.6))
    yy, xx = np.mgrid[0:16, 0:16].astype(np.float32) + 0.5
    outer = ((xx - 9.2) / 6.6) ** 2 + ((yy - 7.4) / 6.6) ** 2 <= 1.0
    inner = ((xx - 9.6) / 5.0) ** 2 + ((yy - 8.8) / 5.2) ** 2 <= 1.0
    blade = outer & ~inner & (yy < 10.6) & ~((xx > 12.0) & (yy > 8.6))
    ic.part(blade, met, "dome")
    for y in range(16):                                                     # ostří (vnitřní hrana) světlé
        for x in range(16):
            if blade[y, x] and inner[min(15, y + 1), x]: ic.shade_px(x, y, 2)
    if tier == "old":
        for (x, y) in ((10, 2), (13, 4)): ic.px(x, y, R["rust"][0])
    if tier == "gold":
        for (x, y) in ((8, 2), (12, 3)): ic.px(x, y, R["leaf"][4])          # vykládané lístky
    return ic.finish()


# ═════════ BYLINKÁŘŮV SET 16 × 16 ═════════
def herb_hat():
    """Bylinkářův klobouk: plstěný klobouk se širokou krempou, za páskou snítka blatouchu a rašeliníku."""
    ic = Icon()
    ic.part(ic.ellipse(8.0, 11.0, 7.6, 3.0), "nettle", "dome", bias=-0.04)
    ic.part(ic.ellipse(8.0, 7.4, 4.6, 4.8) & ic.rect(0, 2, 15, 10), "nettle", "dome")
    ic.part(ic.ellipse(8.0, 7.4, 4.6, 4.8) & ic.rect(0, 8, 15, 9), "leather", "htube")
    ic.part(ic.line(10.0, 8.0, 13.6, 2.6, 1.0), "leaf", "tube", axis=(10.0, 8.0, 13.6, 2.6))
    ic.part(ic.ellipse(13.4, 2.6, 1.6, 1.4), "marigold", "dome")
    ic.part(ic.ellipse(11.6, 4.6, 1.2, 1.0), "moss", "dome")
    ic.px(12, 4, R["moss_red"][3])
    return ic.finish()


def herb_coat():
    """Bylinkářský kabátec: mechově zelený, přes rameno brašna s kopřivami, kostěné knoflíky."""
    ic = Icon()
    ic.part(ic.poly([(1.4, 4.2), (5.6, 1.6), (10.4, 1.6), (14.6, 4.2), (13.6, 8.2), (12.0, 7.6), (12.4, 14.6), (3.6, 14.6),
                     (4.0, 7.6), (2.4, 8.2)]), "moss", "dome", bias=-0.12)
    ic.part(ic.line(4.4, 2.6, 11.6, 11.4, 1.2), "leather", "tube", axis=(4.4, 2.6, 11.6, 11.4))          # řemen
    ic.part(ic.rect(9, 10, 13, 13), "sack", "dome")                                                          # brašna
    for (x, y) in ((10, 9), (11, 8), (12, 9)): ic.px(x, y, R["nettle"][3])                                   # kopřivy z brašny
    for y in range(5, 14, 3): ic.px(7, y, R["bone"][4]) if "bone" in R else None
    ic.part(ic.poly([(5.6, 1.6), (10.4, 1.6), (8.0, 4.6)]), "linen", "dome")                                 # límec
    return ic.finish()


def herb_pants():
    """Kalhoty z kopřivového plátna: šedozelené, kolena zablácená rašelinou, provázek místo opasku."""
    ic = Icon()
    ic.part(ic.poly([(3.0, 2.6), (13.0, 2.6), (13.6, 14.6), (9.2, 14.6), (8.0, 7.0), (6.8, 14.6), (2.4, 14.6)]), "nettle", "dome", bias=0.02)
    ic.part(ic.rect(3, 1, 12, 2), "string", "htube")
    ic.px(7, 2, R["string"][3]); ic.px(8, 3, R["string"][2])
    for (x, y) in ((3, 10), (4, 11), (4, 10), (11, 10), (12, 11), (11, 11)): ic.px(x, y, R["peat"][2])         # bláto na kolenou
    for (x, y) in ((3, 13), (12, 13), (5, 14)): ic.px(x, y, R["peat"][1])
    return ic.finish()


def herb_boots():
    """Rašelinné boty: vysoké gumáky tmavé jako rašelina, ohrnutý lem s mechem, bláto u podrážky."""
    ic = Icon()
    ic.part(ic.poly([(4.6, 2.4), (10.6, 2.4), (10.8, 10.4), (4.6, 10.4)]), "peat", "vtube", bias=0.06)
    ic.part(ic.poly([(1.6, 10.0), (11.0, 10.0), (12.4, 13.0), (1.6, 13.0)]) | ic.ellipse(3.0, 11.6, 1.8, 1.7), "peat", "dome", bias=0.06)
    ic.part(ic.rect(1, 13, 12, 14), "sole", "htube")
    ic.part(ic.rect(4, 1, 10, 3), "moss", "htube")
    for (x, y) in ((5, 1), (8, 1)): ic.px(x, y, R["moss_red"][3])
    for (x, y) in ((2, 12), (4, 13), (10, 12)): ic.px(x, y, R["peat"][0])
    return ic.finish()


# ═════════ TRSY NA MAPU 24 × 20 (stadium 0 posečeno, 1 roste, 2 zralé) ═════════
PW, PH = 24, 20


def _ground(ic):
    ic.part(ic.ellipse(12.0, 17.0, 10.6, 2.6), "peat", "flat", bias=0.02)
    for (x, y) in ((4, 17), (9, 18), (15, 17), (19, 18)): ic.shade_px(x, y, -1)


def patch_moss(st):
    ic = Icon(PW, PH); _ground(ic)
    k = [0.45, 0.75, 1.0][st]
    for (x, y, r) in ((7.0, 15.0, 4.2), (16.0, 15.4, 4.4), (11.6, 13.4, 4.8)):
        ic.part(ic.ellipse(x, y - 2 * k, r * (0.6 + 0.4 * k), (2.2 + 1.6 * k)), "moss", "dome")
    if st >= 1:
        for (x, y) in ((6, 12), (9, 10), (12, 9), (15, 10), (18, 12), (11, 12), (14, 13)):
            if st == 2 or (x + y) % 2: ic.px(x, y - (1 if st == 2 else 0), R["moss_red"][3 if st == 2 else 2])
    if st == 0:
        for x in range(5, 20, 2): ic.px(x, 15, R["moss"][1])                                                 # posečené strniště
    return ic.finish()


def patch_marigold(st):
    ic = Icon(PW, PH); _ground(ic)
    for (x, y, r) in ((6.0, 15.4, 3.4), (12.0, 15.8, 3.8), (18.0, 15.2, 3.2)):
        ic.part(ic.ellipse(x, y, r, 2.0 + 0.4 * st), "leaf", "dome")
    if st >= 1:
        for (x0, top) in ((7, 8 if st == 2 else 11), (12, 6 if st == 2 else 10), (17, 9 if st == 2 else 12)):
            ic.part(ic.line(x0, 15.0, x0 + 0.4, top + 1.0, 1.0), "leaf", "tube", axis=(x0, 15.0, x0 + 0.4, top + 1.0))
            if st == 2:
                ic.part(ic.ellipse(x0 + 0.4, top, 2.2, 1.9), "marigold", "dome")
                ic.px(int(x0 + 0.4), top, R["marigold"][1])
            else:
                ic.part(ic.ellipse(x0 + 0.4, top, 1.1, 1.3), "leaf", "dome", bias=0.1)                        # poupě
    return ic.finish()


def patch_glowcap(st):
    ic = Icon(PW, PH); _ground(ic)
    caps = [((6, 3), (12, 4), (17, 3)), ((6, 6), (12, 8), (17, 5)), ((6, 8), (12, 11), (17, 7))][st]
    for (x, h) in caps:
        w = 1 + (1 if h > 6 else 0)
        ic.part(ic.rect(x - w // 2, 16 - h + 2, x + w // 2 + (1 if w > 1 else 0), 16), "stalk", "vtube")
        r = 1.6 + h * 0.28
        ic.part(ic.ellipse(x + 0.5, 16 - h + 1.6, r + 0.8, r * 0.7) & ic.rect(0, 0, PW - 1, 16 - h + 2), "glow", "dome")
        if st > 0: ic.px(x - 1, 16 - h + 1, R["glow"][5]); ic.px(x + 1, 16 - h, R["glow"][4])
    return ic.finish()


def patch_wisp(st):
    ic = Icon(PW, PH); _ground(ic)
    for (x, y) in ((6.0, 16.0), (17.0, 16.2)): ic.part(ic.ellipse(x, y, 3.0, 1.2), "leaf", "dome")
    for (x, top, lean) in ((6, 8, 3), (12, 5, -3), (18, 9, -3)):
        t = [14, 11, top][st]
        ic.part(ic.line(x, 16.4, x, t, 1.0), "leaf", "tube", axis=(x, 16.4, x, t))
        if st == 2:
            ic.part(ic.line(x, t, x + lean * 0.8, t - 1.4, 1.0), "leaf", "tube", axis=(x, t, x + lean, t - 1.4))
            _bell(ic, x + lean, t - 1, 2)
        elif st == 1:
            ic.part(ic.ellipse(x, t, 1.2, 1.4), "wisp", "dome", bias=-0.1)
    if st == 2:
        for (x, y, k) in ((3, 2, 4), (21, 1, 5), (15, 0, 3)): ic.px(x, y, R["wisp"][k])
    return ic.finish()


RESOURCES = {"PEATMOSS": peatmoss, "MARIGOLD": marigold, "GLOWCAP": glowcap, "WISPBLOOM": wispbloom}
TOOLS = {f"SICKLE_{t.upper()}": (lambda t=t: sickle(t)) for t in ("old", "copper", "silver", "gold")}
HERB_SET = {"HSET_HAT": herb_hat, "HSET_COAT": herb_coat, "HSET_PANTS": herb_pants, "HSET_BOOTS": herb_boots}
PATCHES = {f"PATCH_{n}_{st}": (lambda f=f, st=st: f(st)) for n, f in
           (("PEATMOSS", patch_moss), ("MARIGOLD", patch_marigold), ("GLOWCAP", patch_glowcap), ("WISPBLOOM", patch_wisp)) for st in range(3)}

if __name__ == "__main__":
    from PIL import Image
    rows = [[f() for f in RESOURCES.values()], [f() for f in TOOLS.values()], [f() for f in HERB_SET.values()],
            [f() for f in list(PATCHES.values())[:6]], [f() for f in list(PATCHES.values())[6:]]]
    for i, r in enumerate(rows): sheet(r, f"/tmp/_hrow{i}.png", scale=8, bg=(0x24, 0x34, 0x2A))
    ims = [Image.open(f"/tmp/_hrow{i}.png") for i in range(len(rows))]
    out = Image.new("RGBA", (max(i.width for i in ims), sum(i.height for i in ims)), (0x24, 0x34, 0x2A, 255))
    y = 0
    for im in ims: out.paste(im, (0, y)); y += im.height
    out.save(os.path.join(HERE, "herb_preview.png"))
    print("ok")
