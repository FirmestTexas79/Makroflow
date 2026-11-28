"""
Nástroje a vybavení regionu 2 (Sadařství, Rybaření) – 16 × 16, iconkit (objemové stínování, rampy s posunem barvy).
"""
import math
import numpy as np
from iconkit import Icon, R

METAL = {"old": "iron", "copper": "copper", "silver": "silver", "gold": "gold"}
WOOD = {"old": "wood", "copper": "wood", "silver": "linen", "gold": "leather"}


# ════════════════════════════════ Sadařství ════════════════════════════════
def picker(tier):
    """Česák: násada šikmo zleva dole, kovová objímka, drátěný koš s prsty a jablkem uvnitř."""
    ic = Icon()
    met = METAL[tier]
    ic.part(ic.line(2.0, 14.6, 8.6, 8.0, 2.3), WOOD[tier], "tube", axis=(2.0, 14.6, 8.6, 8.0))
    for k in (4, 6):                                                            # kroužky omotávky na násadě
        ic.shade_px(k - 1, 16 - k, -1)
    ic.part(ic.ellipse(8.4, 8.2, 1.7, 1.5), met, "dome")                         # objímka
    cup = ic.ellipse(11.0, 6.2, 4.2, 3.4) & ~ic.rect(0, 0, 15, 4)
    ic.part(cup, met, "dome", bias=-0.02)
    ic.part(ic.ellipse(11.0, 4.6, 3.4, 1.1), [R[met][0], R[met][1]], "flat")     # vnitřek koše (tma)
    ic.part(ic.ellipse(11.0, 3.2, 2.1, 2.0), "red", "dome")                      # jablko v koši
    ic.px(11, 0, (0x5A, 0x34, 0x1E)); ic.px(12, 0, (0x4E, 0xA4, 0x3A)); ic.px(13, 1, (0x8A, 0xD0, 0x5A))
    for x in (7, 9, 13, 15):                                                    # prsty koše kolem jablka
        ic.px(x, 4, R[met][3]); ic.px(x, 3, R[met][4])
    for x in (9, 11, 13):                                                       # dráty přes koš
        for y in (6, 7, 8):
            ic.shade_px(x, y, -1)
    if tier == "old":
        for (x, y) in ((8, 6), (13, 6), (12, 8)): ic.px(x, y, R["rust"][2])
        ic.px(10, 8, R["rust"][1])
    if tier == "gold":
        ic.px(11, 8, (0x3C, 0xD8, 0xF0)); ic.px(11, 9, (0x1E, 0x8C, 0xB4))       # vsazený kámen
    return ic.finish()


def straw_hat():
    """Slaměný klobouk: široká krempa, kopule, červená stuha s mašlí, jabloňový kvítek, pletení slámy."""
    ic = Icon()
    brim = ic.ellipse(8.0, 10.6, 7.4, 3.3)
    ic.part(brim & ic.rect(0, 0, 15, 10), "straw", "dome", bias=-0.08)          # zadní půlka krempy
    crown = ic.ellipse(8.0, 7.4, 4.4, 4.6) & ic.rect(0, 0, 15, 10)
    ic.part(crown, "straw", "dome")
    ic.part(crown & ic.rect(0, 8, 15, 9), "red", "htube")                        # stuha
    ic.part(ic.ellipse(8.0, 11.6, 7.4, 2.6) & ic.rect(0, 10, 15, 15), "straw", "dome", bias=0.04)   # přední krempa
    for y in range(16):                                                         # pletení
        for x in range(16):
            if ic.a[y, x] and ic.pid[y, x] in (0, 1, 3) and (x * 2 + y) % 5 == 0: ic.shade_px(x, y, -1)
    for (x, y, c) in ((11, 8, R["red"][3]), (12, 7, R["red"][2]), (12, 9, R["red"][2]), (13, 8, R["red"][1]), (11, 9, R["red"][1])):
        ic.px(x, y, c)                                                          # mašle
    for (x, y) in ((4, 8), (5, 7), (5, 9), (6, 8)): ic.px(x, y, (0xFF, 0xF0, 0xF4))   # kvítek
    ic.px(4, 7, (0xF8, 0xB8, 0xCC)); ic.px(5, 8, (0xFF, 0xD0, 0x40))
    return ic.finish()


def apron():
    """Sadařova zástěra: úzký lacl s vyšitou hruškou na poutku kolem krku, pas s mašlí, rozšířená sukně s velkou kapsou."""
    ic = Icon()
    ic.part(ic.line(5.6, 3.2, 6.6, 0.6, 1.0) | ic.line(10.4, 3.2, 9.4, 0.6, 1.0) | ic.rect(6, 0, 9, 0), "white", "flat")   # poutko
    ic.part(ic.poly([(5.0, 2.8), (11.0, 2.8), (11.4, 7.6), (4.6, 7.6)]), "green", "dome")                                # lacl
    ic.part(ic.poly([(3.6, 8.6), (12.4, 8.6), (14.4, 14.6), (1.6, 14.6)]), "green", "dome", bias=-0.03)                  # sukně
    ic.part(ic.rect(3, 7, 12, 8), "white", "htube", bias=-0.1)                                                           # pas
    ic.part(ic.poly([(12.6, 7.4), (14.8, 8.6), (14.4, 10.6), (13.0, 9.0)]), "white", "dome", bias=-0.15)                 # mašle a tkanice
    ic.part(ic.rect(5, 10, 10, 13), "green", "dome", bias=0.1)                                                           # kapsa
    for x in range(5, 11): ic.shade_px(x, 10, +1)
    for y in (11, 13): ic.shade_px(5, y, -1); ic.shade_px(10, y, -1)
    ic.shade_px(8, 11, -2); ic.shade_px(8, 12, -2)                                                                       # šev dělené kapsy
    for (x, y, c) in ((8, 3, (0x5A, 0x34, 0x1E)), (8, 4, R["yellow"][3]), (7, 5, R["yellow"][2]), (8, 5, R["yellow"][4]), (9, 5, R["yellow"][2]),
                      (7, 6, R["yellow"][1]), (8, 6, R["yellow"][2]), (9, 6, R["yellow"][1]), (9, 4, R["green"][4])):
        ic.px(x, y, c)                                                                                                    # vyšitá hruška
    return ic.finish()


def linen_pants():
    """Plátěné kalhoty: provazový opasek s uzlem, dvě oddělené nohavice, pomerančové záplaty na kolenou, ohrnuté nohavice."""
    ic = Icon()
    ic.part(ic.poly([(3.0, 3.4), (8.4, 3.4), (8.0, 7.6), (7.4, 13.4), (3.4, 13.4), (2.8, 8.0)]), "linen", "dome")
    ic.part(ic.poly([(7.6, 3.4), (13.0, 3.4), (13.2, 8.0), (12.6, 13.4), (8.6, 13.4), (8.0, 7.6)]), "linen", "dome", bias=-0.05)
    for y in range(8, 15): ic.a[y, 8] = False; ic.pid[y, 8] = -1                  # mezera mezi nohavicemi
    ic.part(ic.rect(3, 12, 7, 13), "linen", "htube", bias=0.12)                   # ohrnutí
    ic.part(ic.rect(9, 12, 12, 13), "linen", "htube", bias=0.06)
    ic.part(ic.rect(4, 8, 6, 10), "orange", "dome")                              # záplaty
    ic.part(ic.rect(10, 8, 11, 10), "orange", "dome", bias=-0.05)
    for (x, y) in ((4, 8), (6, 10), (10, 8), (11, 10)): ic.shade_px(x, y, -1)    # stehy
    for y in range(5, 11): ic.shade_px(8, y, -1) if y < 8 else None              # šev v rozkroku
    ic.part(ic.rect(2, 2, 13, 3), "sack", "htube")                               # provaz
    for x in range(2, 14, 2): ic.shade_px(x, 2, -1)
    ic.part(ic.ellipse(8.0, 3.0, 1.5, 1.5), "sack", "dome", bias=0.1)             # uzel
    ic.px(7, 5, R["sack"][3]); ic.px(9, 6, R["sack"][1]); ic.px(7, 4, R["sack"][2]); ic.px(9, 5, R["sack"][2])   # konce provazu
    return ic.finish()


def wellies():
    """Sadařovy holínky: gumová holínka z boku, žlutý lem, světlý odlesk po délce, vroubkovaná podrážka."""
    ic = Icon()
    ic.part(ic.poly([(5.0, 1.6), (11.2, 1.6), (11.4, 10.4), (5.0, 10.4)]), "rubber", "vtube")
    ic.part(ic.poly([(1.6, 10.0), (11.4, 10.0), (12.6, 13.4), (1.6, 13.4)]) | ic.ellipse(3.0, 11.8, 1.8, 1.7), "rubber", "dome")
    ic.part(ic.rect(1, 13, 12, 14), "sole", "htube")
    for x in range(2, 13, 2): ic.px(x, 14, R["sole"][0])                         # vroubky
    ic.part(ic.rect(5, 1, 11, 2), "yellow", "htube")                             # lem
    for y in range(3, 10): ic.px(6, y, R["rubber"][4])                           # odlesk
    ic.px(6, 3, R["rubber"][5]); ic.px(6, 4, R["rubber"][5])
    ic.px(3, 11, R["rubber"][5]); ic.px(4, 11, R["rubber"][4])
    ic.px(10, 6, R["yellow"][2]); ic.px(10, 7, R["yellow"][3])                   # žlutý štítek
    return ic.finish()


ORCHARD_TOOLS = {f"PICKER_{t.upper()}": (lambda t=t: picker(t)) for t in ("old", "copper", "silver", "gold")}
ORCHARD_SET = {"SET_HAT": straw_hat, "SET_APRON": apron, "SET_PANTS": linen_pants, "SET_BOOTS": wellies}


# ════════════════════════════════ Rybaření ════════════════════════════════
R["perch"] = [(0x2A, 0x30, 0x1E), (0x4E, 0x5E, 0x22), (0x86, 0x92, 0x2C), (0xC4, 0xC0, 0x48), (0xF0, 0xE6, 0x8A), (0xFF, 0xFA, 0xD6)]
R["trout"] = [(0x2A, 0x2C, 0x4E), (0x4E, 0x5C, 0x84), (0x86, 0x9C, 0xBC), (0xC4, 0xD2, 0xE2), (0xF0, 0xF6, 0xFF), (0xFF, 0xFF, 0xFF)]
R["grayling"] = [(0x26, 0x18, 0x46), (0x46, 0x34, 0x7A), (0x72, 0x68, 0xAC), (0xA8, 0xA8, 0xD4), (0xDC, 0xDE, 0xF4), (0xFF, 0xFF, 0xFF)]
R["fin_red"] = [(0x5A, 0x12, 0x26), (0xA8, 0x26, 0x2A), (0xE8, 0x56, 0x34), (0xFF, 0x98, 0x6A)]
R["pink"] = [(0x7A, 0x22, 0x48), (0xC8, 0x48, 0x6A), (0xF0, 0x88, 0x96), (0xFF, 0xC8, 0xCC)]


def _rot_fish(rmp, fin, hmax=3.0, dorsal=1.8, dorsal_span=(-2.2, 2.6), spiny=False, marks=None, fin_body=None, S=1):
    """Ryba úhlopříčně (ocas vlevo dole, hlava vpravo nahoře) v souřadnicích u (podél těla k hlavě) a v (napříč, − = hřbet
    vlevo nahoře ke světlu). Převzorkování 3 × 3 → čistá silueta. Barvy v pásech podle v: tmavý hřbet, světelná linka,
    bok, světlé bříško, stín při spodní hraně. marks(u, v, h) → index rampy nebo None (pruhy, skvrny)."""
    ic = Icon(12 * S, 12 * S)
    rm, fm = R[rmp], R[fin]
    U0, U1 = -5.0, 5.8
    def h_of(u):
        t = (u - U0) / (U1 - U0)
        if not 0 <= t <= 1: return -1
        return hmax * 1.78 * (t ** 0.55) * ((1 - t) ** 0.40)
    def classify(x, y):
        x, y = x / S, y / S
        dx, dy = x - 5.9, y - 6.1
        u = (dx - dy) / 1.4142; v = (dx + dy) / 1.4142
        h = h_of(u)
        if h > 0 and abs(v) <= h: return ("body", u, v, h)
        if -7.8 < u < -4.4 and abs(v) <= 0.95 * (-u - 4.2) and not (u < -6.5 and abs(v) < 0.9): return ("tail", u, v, 0)
        if dorsal_span[0] < u < dorsal_span[1]:
            hb = h_of(u)
            top = dorsal * (1 - (dorsal_span[1] - u) / (dorsal_span[1] - dorsal_span[0]) * 0.5)
            if spiny: top *= 0.75 + 0.25 * abs(math.sin(u * 2.6))
            if hb > 0 and -hb - top <= v < -hb: return ("dorsal", u, v, hb)
        if -1.2 < u < 0.9:
            hb = h_of(u)
            if hb > 0 and hb < v <= hb + 1.3 - (u + 1.2) * 0.5: return ("ventral", u, v, hb)
        return None
    for y in range(12 * S):
        for x in range(12 * S):
            hits = [classify(x + (i + 0.5) / 3, y + (j + 0.5) / 3) for i in range(3) for j in range(3)]
            got = [h for h in hits if h]
            if len(got) < 5: continue
            kind = max(set(g[0] for g in got), key=lambda k: sum(1 for g in got if g[0] == k))
            _, u, v, h = classify(x + 0.5, y + 0.5) or got[0]
            if kind == "body":
                q = (v + h) / (2 * h)                                       # 0 hřbet … 1 břicho
                k = 1 if q < 0.2 else 3 if q < 0.4 else 2 if q < 0.6 else 4 if q < 0.86 else 2
                if u < -3.2: k = max(0, k - 1)
                if u > 4.2 and q < 0.5: k = min(len(rm) - 1, k + 1)
                if marks:
                    mk = marks(u, v, h, q)
                    if mk is not None: k = mk
                c = rm[k] if isinstance(k, int) else k
            elif kind == "tail":
                c = (fin_body or fm)[2 if v < 0 else 1] if abs(v) > 0.6 else (fin_body or fm)[1]
            elif kind == "dorsal":
                c = fm[3] if v < -h - 0.9 else fm[2]
            else:
                c = fm[1]
            ic.px(x, y, c); ic.pid[y, x] = 0
    return ic


def _half(ic2):
    """Zmenšení 2× po blocích 2 × 2: převládající barva (při shodě tmavší), blok s aspoň dvěma pixely je plný."""
    ic = Icon(ic2.w // 2, ic2.h // 2)
    for y in range(ic.h):
        for x in range(ic.w):
            cs = [tuple(ic2.rgb[2 * y + j, 2 * x + i]) for j in range(2) for i in range(2) if ic2.a[2 * y + j, 2 * x + i]]
            if len(cs) < 2: continue
            best = max(set(cs), key=lambda c: (cs.count(c), -sum(c)))
            ic.px(x, y, best); ic.pid[y, x] = 0
    return ic


def _eye(ic, x, y):
    ic.px(x, y, (0xFF, 0xFF, 0xFF)); ic.px(x + 1, y, (0x1A, 0x10, 0x1E))


# Ruční ryba 12 × 12 hlavou vlevo (obrys se přidá kolem): tělo po řádcích, vidlicový ocas, ploutve, oko, tlama.
BODY_ROWS = {3: (3, 6), 4: (2, 7), 5: (1, 8), 6: (1, 8), 7: (2, 7), 8: (3, 6)}
TAIL = [(10, 2), (9, 3), (10, 3), (8, 4), (9, 4), (9, 5), (9, 6), (8, 7), (9, 7), (9, 8), (10, 8), (10, 9)]


def _hand_fish(body, fin, tailr=None, dorsal=((4, 2), (5, 2), (6, 2), (4, 1), (6, 1)), ventral=((4, 9), (5, 9)),
               marks=None, pectoral=True):
    ic = Icon(12, 12)
    rb, rf, rt = R[body], R[fin], R[tailr or fin]
    for (x, y) in dorsal:
        ic.px(x, y, rf[3] if y <= 1 else rf[2]); ic.pid[y, x] = 1
    for (x, y) in ventral:
        ic.px(x, y, rf[1]); ic.pid[y, x] = 1
    for (x, y) in TAIL:
        k = 3 if y <= 3 else 2 if y <= 5 else 1
        if (x, y) in ((10, 2), (10, 9)): k += 0 if y < 5 else 0
        ic.px(x, y, rt[min(k, len(rt) - 1)]); ic.pid[y, x] = 1
    band = {3: 1, 4: 2, 5: 3, 6: 3, 7: 4, 8: 2}
    for y, (x0, x1) in BODY_ROWS.items():
        for x in range(x0, x1 + 1):
            k = band[y]
            if y == 4 and x in (3, 4): k = 4                                 # odlesk vlevo nahoře
            if y == 5 and x == 2: k = 4
            if y == 6 and x >= 6: k = 2                                      # k ocasu tmavší
            if x >= 7 and y in (4, 5): k = 2
            c = rb[k]
            if marks:
                mk = marks(x, y)
                if mk is not None: c = mk
            ic.px(x, y, c); ic.pid[y, x] = 0
    if pectoral:
        ic.px(4, 7, rf[2]); ic.px(5, 7, rf[1])                               # prsní ploutev
    ic.px(2, 5, (0xFF, 0xFF, 0xFF)); ic.px(3, 5, (0x1A, 0x10, 0x1E))          # oko
    ic.px(1, 6, rb[1])                                                       # tlama
    return ic


def perch():
    """Kaňonový okoun: zlatozelené tělo s tmavými svislými pruhy, rudé ostnité ploutve a ocas."""
    def marks(x, y):
        if x in (5, 7) and 3 <= y <= 6: return R["perch"][0] if y <= 4 else R["perch"][1]
        return None
    return _hand_fish("perch", "fin_red", marks=marks).finish(seams=False)


def trout():
    """Ozvěnový pstruh: stříbrný, s růžovým pruhem po boku a tmavými tečkami na hřbetě."""
    def marks(x, y):
        if y == 6 and 2 <= x <= 8: return R["pink"][2] if x % 2 else R["pink"][1]
        if (x, y) in ((4, 3), (6, 4), (5, 4), (7, 5), (6, 3)): return R["trout"][0]
        return None
    return _hand_fish("trout", "trout", dorsal=((5, 2), (6, 2), (6, 1)), ventral=((5, 9),), marks=marks).finish(seams=False)


def grayling():
    """Duhový lipan: fialovostříbrné tělo, velká plachta hřbetní ploutve s duhovými skvrnami, perleť na boku."""
    sail = [(3, 2), (4, 2), (5, 2), (6, 2), (7, 2), (4, 1), (5, 1), (6, 1), (7, 1), (5, 0), (6, 0), (8, 2)]
    def marks(x, y):
        if (x, y) in ((4, 6), (6, 6), (5, 7)): return (0xF4, 0xE0, 0xFF)
        return None
    ic = _hand_fish("grayling", "blue", tailr="grayling", dorsal=sail, marks=marks)
    rainbow = {(4, 1): (0xFF, 0x5A, 0x8A), (6, 1): (0xFF, 0xC8, 0x48), (5, 2): (0x6A, 0xE8, 0x7A), (7, 2): (0xC0, 0x7A, 0xFF),
               (3, 2): (0x5A, 0xD0, 0xFF)}
    for (x, y), c in rainbow.items(): ic.px(x, y, c)
    # plachta je vysoká – obrys potřebuje řádek nad ní: posunout celou rybu o 1 dolů
    sh = Icon(12, 12)
    sh.rgb[1:] = ic.rgb[:-1]; sh.a[1:] = ic.a[:-1]; sh.pid[1:] = ic.pid[:-1]
    return sh.finish(seams=False)


ROD_WOOD = {"old": "bamboo", "copper": "wood", "silver": "linen", "gold": "leather"}


def rod(tier):
    """Prut: rukojeť dole vlevo, naviják, tenký prut s očky šikmo nahoru, vlasec se splávkem."""
    ic = Icon()
    met = METAL[tier]
    ic.part(ic.line(4.6, 11.4, 14.2, 1.6, 1.3), ROD_WOOD[tier], "tube", axis=(4.6, 11.4, 14.2, 1.6))     # prut
    ic.part(ic.line(1.4, 14.6, 5.0, 11.0, 2.4), "cork" if False else ("bamboo" if tier == "old" else "sack"), "tube", axis=(1.4, 14.6, 5.0, 11.0))  # rukojeť
    if tier == "old":
        for k in range(5, 14, 3): ic.shade_px(k, 15 - k, -2)                    # bambusová kolínka
        ic.part(ic.ellipse(5.4, 12.4, 1.3, 1.3), "sack", "dome")                 # namotaný vlasec místo navijáku
    else:
        ic.part(ic.ellipse(5.8, 12.6, 2.0, 2.0), met, "dome")                    # naviják
        ic.px(7, 13, R[met][1]); ic.px(8, 14, R[met][3])                        # klika
        for (x, y) in ((8, 8), (11, 5)): ic.px(x, y, R[met][4])                  # očka
    # vlasec ze špičky dolů a splávek
    for y in range(2, 10): ic.px(15, y, (0xE8, 0xF0, 0xF8) if y % 2 else (0xB8, 0xC8, 0xD8))
    bob = "red" if tier != "gold" else "gold"
    ic.part(ic.ellipse(15.0, 11.0, 1.0, 1.6), bob, "dome")
    ic.px(15, 10, (0xFF, 0xFF, 0xFF))
    if tier == "gold": ic.px(15, 11, (0xE0, 0x30, 0x40))                         # rubínový splávek
    return ic.finish()


def fisher_hat():
    """Rybářský klobouk: plandavá krempa, khaki kopule s páskou, za ní zapíchnuté barevné mušky."""
    ic = Icon()
    ic.part(ic.ellipse(8.0, 10.6, 7.2, 3.0) & ic.rect(0, 0, 15, 10), "khaki", "dome", bias=-0.1)
    ic.part(ic.ellipse(8.0, 7.2, 4.6, 4.4) & ic.rect(0, 2, 15, 10), "khaki", "dome")
    ic.part(ic.ellipse(8.0, 7.2, 4.6, 4.4) & ic.rect(0, 8, 15, 9), "olive", "htube")
    ic.part(ic.poly([(0.8, 11.0), (15.2, 11.0), (14.0, 13.8), (8.0, 14.6), (2.0, 13.8)]), "khaki", "dome", bias=0.02)
    for x in (3, 6, 9, 12): ic.shade_px(x, 12, -1)                               # prošití krempy
    # mušky: barevná pírka s háčkem
    for (x, y, cs) in ((5, 8, ((0xFF, 0x5A, 0x3A), (0xFF, 0xC0, 0x40))), (10, 7, ((0x3A, 0xC8, 0xFF), (0xFF, 0xFF, 0xFF))), (12, 8, ((0x7A, 0xE0, 0x5A), (0xFF, 0xE0, 0x5A)))):
        ic.px(x, y, cs[0]); ic.px(x, y - 1, cs[1]); ic.px(x + 1, y - 2, cs[0]); ic.px(x - 1, y + 1, (0xC8, 0xCC, 0xD8))
    return ic.finish()


def fisher_vest():
    """Rybářská vesta: khaki vesta přes modrou košili, zip, čtyři kapsy s klopami, háček na kapse."""
    ic = Icon()
    ic.part(ic.poly([(3.0, 2.0), (13.0, 2.0), (14.2, 14.4), (1.8, 14.4)]), "cloth_b", "dome", bias=-0.05)   # košile
    ic.part(ic.poly([(1.8, 3.0), (6.6, 1.4), (7.4, 14.4), (2.0, 14.4)]), "khaki", "dome")                 # levý díl
    ic.part(ic.poly([(9.4, 1.4), (14.2, 3.0), (14.0, 14.4), (8.6, 14.4)]), "khaki", "dome", bias=-0.04)    # pravý díl
    for (x0, y0) in ((3, 5), (3, 10), (10, 5), (10, 10)):                                                   # kapsy
        ic.part(ic.rect(x0, y0, x0 + 2, y0 + 2), "khaki", "dome", bias=0.06)
        for x in range(x0, x0 + 3): ic.shade_px(x, y0, -1)
    for y in range(2, 15, 2): ic.px(8, y, R["iron"][3])                         # zip / knoflíky košile
    ic.px(11, 4, (0xC8, 0xCC, 0xD8)); ic.px(12, 3, (0xFF, 0x5A, 0x3A))          # muška na klopě
    return ic.finish()


def waders():
    """Brodicí kalhoty: olivová guma až na prsa, šle přes ramena, náprsní kapsa, boty v jednom kuse."""
    ic = Icon()
    ic.part(ic.line(4.6, 0.8, 5.2, 4.0, 1.0) | ic.line(11.4, 0.8, 10.8, 4.0, 1.0), "iron", "flat")          # šle
    ic.part(ic.poly([(4.0, 3.6), (12.0, 3.6), (12.6, 8.0), (8.4, 8.4), (8.0, 14.2), (3.6, 14.2), (3.4, 8.0)]), "olive", "dome")
    ic.part(ic.poly([(8.0, 8.4), (12.6, 8.0), (12.8, 14.2), (8.6, 14.2)]), "olive", "dome", bias=-0.06)
    for y in range(9, 15): ic.a[y, 8] = False; ic.pid[y, 8] = -1
    ic.part(ic.rect(6, 4, 9, 6), "olive", "dome", bias=0.08)                    # náprsní kapsa
    ic.part(ic.rect(3, 13, 7, 14), "sole", "htube"); ic.part(ic.rect(9, 13, 12, 14), "sole", "htube")
    ic.px(5, 4, R["iron"][4]); ic.px(10, 4, R["iron"][4])                       # přezky
    for y in range(6, 12): ic.px(4, y, R["olive"][4]) if ic.a[y, 4] else None  # odlesk gumy
    return ic.finish()


def wading_boots():
    """Brodicí boty: vysoká kožená bota, přezky, plstěná podrážka, provázek s olůvkem."""
    ic = Icon()
    ic.part(ic.poly([(5.0, 1.6), (11.0, 1.6), (11.2, 10.4), (5.0, 10.4)]), "leather", "vtube")
    ic.part(ic.poly([(1.6, 10.0), (11.4, 10.0), (12.6, 13.2), (1.6, 13.2)]) | ic.ellipse(3.0, 11.6, 1.8, 1.7), "leather", "dome")
    ic.part(ic.rect(1, 13, 12, 14), "khaki", "htube", bias=-0.2)                # plsť
    ic.part(ic.rect(5, 1, 11, 2), "leather", "htube", bias=0.15)                # ohrnutý lem
    for y in (4, 7): ic.part(ic.rect(5, y, 11, y), "iron", "htube")             # přezky
    for y in (4, 7): ic.px(9, y, R["silver"][4])
    for y in range(3, 10): ic.px(6, y, R["leather"][4]) if y not in (4, 7) else None
    return ic.finish()


FISH = {"PERCH": perch, "TROUT": trout, "GRAYLING": grayling}
FISH_TOOLS = {f"ROD_{t.upper()}": (lambda t=t: rod(t)) for t in ("old", "copper", "silver", "gold")}
FISHER_SET = {"FSET_HAT": fisher_hat, "FSET_VEST": fisher_vest, "FSET_WADERS": waders, "FSET_BOOTS": wading_boots}
