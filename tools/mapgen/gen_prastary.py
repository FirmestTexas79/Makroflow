"""
Použití:  python tools/mapgen/gen_prastary.py [--frames N] [--preview-only]
Výstup:   app/src/main/res/drawable-nodpi/prastary_sheet.png (pás FRAMES snímků vedle sebe, 1 px = 1 px mapy),
          tools/mapgen/prastary_preview.png

PRASTARÝ – živý, spící (docs/adr/0153). Pralesní podoba Písečné hrobky před 2000 lety: tam, kde dnes leží jeho lebka,
spí obří rohatý plaz stočený do půlkruhu. Hlava odpočívá na zemi vpředu vlevo, čenich doprava (jako lebka v hrobce),
za ní se zvedá hřbet s řadou kostěných plátů porostlých mechem a kvítím, zadní noha složená pod bokem a ocas obtočený
dopředu až k přední tlapě. Stejně jako Trpitel (gen_trpitel.py) je to 3D model ze SDF (raymarching, měkké stíny,
okluze, šupiny jako 3D Voronoi), vykreslený do pixel artu s ditheringem a obrysy.

Kamera: ortogonálně zepředu shora (sklon 38°), jako perspektiva map. Světlo: teplé slunce zleva shora skrz koruny
(skvrny světla na zemi i na těle), studené zelené světlo pralesa zprava.

Animace (24 snímků): dva pomalé nádechy. Hrudník a hřbet se zvednou, pláty se pohnou s ním, při výdechu z nozder
vyfoukne obláček páry. V prvním dechu cukne špička ocasu, ve druhém se jedno oko pootevře – jantarová štěrbina se
na chvilku podívá na hráče a zase se zavře.
"""
import math, os, sys
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
W, H = 228, 146                                                           # sprite (px mapy)
FRAMES = 24
FRAME_MS = [300] * FRAMES
PEEK = {17: 0.35, 18: 0.8, 19: 1.0, 20: 0.75, 21: 0.3}                    # pootevření oka (0 zavřené … 1 štěrbina)
FLICK = {3: 0.5, 4: 1.0, 5: 0.6, 6: -0.4, 7: -0.2}                        # cuknutí ocasu
for f in PEEK: FRAME_MS[f] = 220
FRAME_MS[19] = 900                                                         # oko chvíli kouká

TH = math.radians(38)
D = np.array([0.0, -math.sin(TH), math.cos(TH)])                          # směr pohledu (x vpravo, y nahoru, z do scény)
U = np.array([0.0, math.cos(TH), math.sin(TH)])                           # „nahoru“ na obrazovce
RGT = np.array([1.0, 0, 0])
CX, CY = W / 2, H * 0.62                                                  # průmět bodu (78, 0, 0) …
ORG = np.array([77.0, 0.0, 0.0])
S = 0.96                                                                  # světových jednotek na px spritu
SUN = np.array([-0.55, 0.78, -0.30]); SUN /= np.linalg.norm(SUN)
FILL = np.array([0.7, 0.35, 0.2]); FILL /= np.linalg.norm(FILL)
WARM = np.array((255, 226, 168.0)) / 255
COOL = np.array((120, 190, 150.0)) / 255
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16.0


def nrm(v):
    v = np.asarray(v, float); return v / np.linalg.norm(v)


def rot_y(a):
    c, s = math.cos(a), math.sin(a); return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])


def rot_z(a):
    c, s = math.cos(a), math.sin(a); return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def sd_ell(p, c, r, R=None):
    q = p - c
    if R is not None: q = q @ R
    k0 = np.linalg.norm(q / r, axis=1); k1 = np.linalg.norm(q / (r * r), axis=1)
    return k0 * (k0 - 1.0) / np.maximum(k1, 1e-6)


def sd_cone(p, a, b, ra, rb):
    pa = p - a; ba = b - a
    h = np.clip((pa @ ba) / (ba @ ba), 0, 1)
    return np.linalg.norm(pa - np.outer(h, ba), axis=1) - (ra + (rb - ra) * h)


def smin(a, b, k):
    h = np.clip(0.5 + 0.5 * (b - a) / k, 0, 1); return b * (1 - h) + a * h - k * h * (1 - h)


def ssub(d, hole, k):
    h = np.clip(0.5 - 0.5 * (d + hole) / k, 0, 1); return d * (1 - h) + (-hole) * h + k * h * (1 - h)


def sd_blade(p, a, b, ra, rb, thin=2.6):
    """Plochá kostěná čepel: kužel zploštělý napříč páteří (osa z)."""
    q = p.copy(); q[:, 2] = a[2] + (q[:, 2] - a[2]) * thin
    return sd_cone(q, a, b, ra, rb) / thin ** 0.5


def bez(pts, n):
    """Body na kubické Bézierově křivce (pro ocas a krk)."""
    p0, p1, p2, p3 = (np.asarray(p, float) for p in pts)
    return [(1 - t) ** 3 * p0 + 3 * (1 - t) ** 2 * t * p1 + 3 * (1 - t) * t * t * p2 + t ** 3 * p3 for t in np.linspace(0, 1, n)]


# materiály: 0 kůže, 2 roh/pláty (kost), 3 drápy, 4 oko
F = nrm((1.0, 0.0, -0.32))                                                # hlava míří doprava a trochu k nám
UP = np.array([0.0, 1.0, 0.0])
SIDE = np.cross(F, UP)                                                      # od kamery (+z)
RH = np.stack([F, UP, SIDE], axis=1)                                       # lokální osy hlavy (čenich, nahoru, bok)
HC = np.array([136.0, 18.0, -16.0])                                        # střed lebky
HS = 1.22                                                                  # měřítko hlavy


def hp(a, b, c):
    """Bod v souřadnicích hlavy: a podél čenichu, b nahoru, c do boku (záporné = k nám)."""
    return HC + HS * (a * F + b * UP + c * SIDE)


def build(fi):
    t = (fi % 12) / 12
    b = (1 - math.cos(2 * math.pi * t)) / 2                               # 0 výdech … 1 nádech
    fl = FLICK.get(fi, 0.0)
    pk = PEEK.get(fi, 0.0)
    core, head, tail, bone, claw, eye = [], [], [], [], [], []
    limbs = []
    ch = 1 + 0.07 * b                                                     # dech: hrudník a hřbet

    def E(lst, c, r, R=None):
        c = np.asarray(c, float); r = np.asarray(r, float)
        lst.append(lambda p, c=c, r=r, R=R: sd_ell(p, c, r, R))

    def C(lst, a, b_, ra, rb):
        a = np.asarray(a, float); b_ = np.asarray(b_, float)
        lst.append(lambda p, a=a, b_=b_: sd_cone(p, a, b_, ra, rb))

    def chain(lst, pts, r0, r1):
        for i in range(len(pts) - 1):
            k0 = i / (len(pts) - 1); k1 = (i + 1) / (len(pts) - 1)
            C(lst, pts[i], pts[i + 1], r0 + (r1 - r0) * k0, r0 + (r1 - r0) * k1)

    # ── trup: boky, střed, hrudník – leží na břiše, hlava vpravo ──
    E(core, (30, 21 * ch, 26), (25, 21 * ch, 22))                         # boky (kulaté)
    E(core, (62, 26 * ch, 20), (37, 26 * ch, 26 * ch))                    # střed trupu: klenutý hřbet, plné boky
    E(core, (92, 24 * ch, 12), (23, 24 * ch, 22))                         # hrudník
    E(core, (62, 9, 18), (44, 9 * ch, 27 * ch))                           # bříško přetéká do stran po zemi
    neck = bez([(100, 36 * ch, 8), (112, 36, 2), (118, 30, -6), hp(-12, 2, 0)], 6)
    chain(core, neck, 15.5, 9.5)                                          # krk: krátký, tlustý                                          # krk vchází do týlu
    # ── hlava (profil k nám, čenich doprava; brada leží na zemi) ──
    hr = lambda *r: np.array(r) * HS
    E(head, hp(0, 2, 0), hr(14, 11, 11), RH)                              # mozkovna
    E(head, hp(-9, 3, 0), hr(8, 9, 9.5), RH)                              # týl
    E(head, hp(19, -2, 0), hr(17, 8, 8.5), RH)                            # čenich
    E(head, hp(33, -1, 0), hr(6, 6.5, 7), RH)                             # nosní hrbol
    E(head, hp(13, -8.5, 0), hr(21, 4.2, 8.8), RH)                        # spodní čelist
    E(head, hp(6, 10.4, -6.2), hr(7, 2.6, 3.0), RH)                        # nadočnicový val (bližší)
    E(head, hp(5, 9.5, 6.5), hr(8, 3.4, 3.6), RH)                         # nadočnicový val (vzdálený)
    E(head, hp(-1, -2, -7.5), hr(9, 7.5, 5), RH)                          # baculatá tvář
    for k in range(4):                                                    # šupinatý límec za hlavou
        E(head, hp(-13 - k * 1.2, 7 - k * 2.6, -7 + k * 0.4), hr(2.4, 4.2, 3.2), RH)
    # ── přední noha (bližší): rameno → loket → předloktí na zemi → tlapa před bradou ──
    leg = []
    E(leg, (93, 18, -8), (12, 13, 9))                                     # plec
    C(leg, (94, 17, -10), (100, 7, -19), 9, 7.5)                           # paže dolů k lokti
    C(leg, (100, 6, -19), (117, 5, -32), 7.4, 6)                        # předloktí leží na zemi
    E(leg, (121, 3.2, -35), (7.5, 3.2, 6.2), np.stack([F, UP, SIDE], 1))  # tlapa
    for k in range(4):                                                    # čtyři prsty, na konci dráp
        root = np.array([121.0, 3.5, -35.0]) + SIDE * ((k - 1.5) * 3.0)
        base = root + F * 7.5 + SIDE * ((k - 1.5) * 0.8) + np.array([0, -0.8, 0])
        C(leg, root, base, 2.4, 1.9)
        C(claw, base, base + F * 3.6 + np.array([0, -1.4, 0]), 1.3, 0.3)
    limbs.append(leg)
    # ── zadní noha (bližší): stehno vybočené do boku, holeň dolů, chodidlo plochě dopředu ──
    leg = []
    E(leg, (36, 18, 0), (16, 13.5, 11), rot_y(0.35))                      # stehno
    C(leg, (40, 14, -5), (48, 11, -15), 8.5, 7)                            # ke koleni
    C(leg, (48, 11, -15), (46, 4, -21), 6.5, 5.2)                           # holeň dolů na zem
    E(leg, (53, 2.8, -24), (8.5, 2.8, 5.2), rot_y(0.3))                     # chodidlo
    for k in range(3):
        root = np.array([55.0, 2.8, -25.0 + (k - 1) * 2.6])
        base = root + np.array([6.0, -0.6, (k - 1) * 0.9 - 1.5])
        C(leg, root, base, 2.2, 1.8)
        C(claw, base, base + np.array([3.4, -1.2, -0.8]), 1.2, 0.3)
    limbs.append(leg)
    # ── ocas: z boků dozadu, kolem a dopředu až k zadní tlapě ──
    tl = bez([(10, 20, 30), (-14, 13, 28), (-16, 6, -12), (16, 4.5, -28)], 9)
    tip = tl[-1] + np.array([11, 1 + 4 * max(fl, 0), -1 + 6 * fl])       # špička ocasu (cuká)
    tl = tl + [tip]
    chain(tail, tl, 15, 1.4)                                              # tlustý kořen ocasu
    # ── kost: rohy dozadu nahoru (jako na lebce v hrobce), rožky, pláty na hřbetě ──
    for side_, r0 in ((-6.5, 5.0), (6.5, 4.3)):
        horn = bez([hp(-6, 8, side_), hp(-13, 21, side_ * 1.2), hp(-24, 32, side_ * 1.5), hp(-35, 35, side_ * 1.8)], 7)
        chain(bone, horn, r0, 0.6)
        if side_ > 0: horn_tip = horn[-2] * 0.35 + horn[-1] * 0.65
    C(bone, hp(5, 12, -6.5), hp(3, 17, -7.5), 2.0, 0.4)                    # rožek nad okem
    C(bone, hp(30, 5, 0), hp(32, 12, 0), 2.3, 0.35)                        # roh na čenichu
    for a_ in (9, 16, 23, 29):                                            # špičky zubů vyčnívají z tlamy (jako na lebce)
        cz = -8.6 * math.sqrt(max(0.0, 1 - ((a_ - 15) / 23) ** 2)) - 0.2
        C(bone, hp(a_, -4.4 - 0.04 * a_, cz), hp(a_ + 0.6, -7.4 - 0.04 * a_, cz - 0.3), 1.1, 0.25)
    spine = bez([(106, 41 * ch, 6), (80, 53 * ch, 14), (42, 51 * ch, 22), (6, 34, 30)], 12)
    plates = []
    for i, s_ in enumerate(spine):
        h = 6 + 10 * math.sin(math.pi * i / (len(spine) - 1))
        h *= 1.0 if i % 2 else 0.7                                        # střídavě velký a malý plát
        top = s_ + np.array([-3.0, h + 1.5 * b, 0.0])
        base = s_ - np.array([0, 2, 0])
        up_ = top - base
        E(bone, base + up_ * 0.32, (3.2 + h * 0.12, h * 0.36, 1.5), rot_z(-0.25))
        E(bone, base + up_ * 0.72, (1.6 + h * 0.05, h * 0.3, 1.0), rot_z(-0.25))
        plates.append(top)
    # oko: víčko je kůže; při pootevření se odečte štěrbina a vloží jantarová koule
    EYE = hp(8, 6.2, -9.6)
    if pk > 0:
        eye.append(lambda p, c=EYE: sd_ell(p, c, np.array([3.6, 2.4, 2.2]) * HS, RH))
    lidcut = (lambda p, c=EYE, pk=pk: sd_ell(p, c - SIDE * 1.0, np.array([3.9, 0.3 + 1.6 * pk, 2.4]) * HS, RH)) if pk > 0 else None
    nostrils = [hp(35, 3.2, -3.0), hp(35, 3.2, 3.0)]

    def sdf(p, mats=False):
        def grp(lst, k):
            d = None
            for f in lst:
                v = f(p); d = v if d is None else (smin(d, v, k) if k else np.minimum(d, v))
            return d if d is not None else np.full(len(p), 1e9)
        ds = smin(grp(core, 5.0), grp(head, 2.2), 2.6)                     # krk splývá s týlem, hlava má ostré tvary
        for lg in limbs:
            ds = smin(ds, grp(lg, 1.6), 1.6)                               # nohy: zřetelný kloub i vráska u těla
        ds = smin(ds, grp(tail, 2.0), 2.4)
        for n_ in nostrils:
            ds = ssub(ds, sd_ell(p, n_, np.array([1.5, 1.0, 1.3])), 0.6)
        ds = smin(ds, sd_ell(p, EYE, np.array([3.8, 2.8, 2.6]) * HS, RH), 1.0)  # víčko vystupuje z hlavy
        if lidcut is not None:
            ds = ssub(ds, lidcut(p), 0.3)
        db = grp(bone, 0.8); dc = grp(claw, 0); de = grp(eye, 0)
        d = np.minimum(np.minimum(ds, db), np.minimum(dc, de))
        d = np.maximum(d, -p[:, 1] - 0.5)                                 # leží na zemi (y = 0)
        if not mats: return d
        m = np.zeros(len(p), int)
        m[db <= d + 1e-3] = 2; m[dc <= d + 1e-3] = 3; m[ds <= d + 1e-3] = 0; m[de <= d + 1e-3] = 4
        return d, m
    return sdf, dict(b=b, pk=pk, eye=EYE, nostrils=nostrils, plates=plates, spine=spine, horn_tip=horn_tip)


# skvrny slunce skrz koruny (statické, ve světě)
rs = np.random.default_rng(31)
DAPPLE = rs.uniform((-20, -40), (190, 90), (26, 2))
DAPPLE = np.vstack([DAPPLE, [[148, -22], [126, -10]]])                    # skvrna slunce na hlavě
SCALE_SEEDS = rs.uniform((-35, -5, -60), (190, 70, 60), (9500, 3))
SKIN = np.array((118, 112, 70.0))                                         # olivově bronzová kůže
SKIN_DARK = np.array((74, 82, 58.0))
BELLY = np.array((196, 170, 112.0))
BONE = np.array((222, 208, 176.0))
CLAW = np.array((206, 192, 156.0))                                        # drápy: světlá kost
MOSS = np.array((84, 120, 52.0))
AMBER = np.array((255, 176, 40.0))


def dapple(xz):
    """Kolik slunce projde korunami v bodě (x, z): 0.35 … 1."""
    d = np.full(len(xz), 1e9)
    for (x, z) in DAPPLE:
        d = np.minimum(d, np.hypot(xz[:, 0] - x, (xz[:, 1] - z) * 1.3))
    return 0.5 + 0.5 * np.clip(1.4 - d / 9, 0, 1)


def voronoi(P, seeds):
    out = np.zeros(len(P)); idx = np.zeros(len(P), int)
    for i in range(0, len(P), 1500):
        dd = np.linalg.norm(P[i:i + 1500, None, :] - seeds[None, :, :], axis=2)
        part = np.partition(dd, 1, axis=1)
        out[i:i + 1500] = part[:, 1] - part[:, 0]; idx[i:i + 1500] = np.argmin(dd, axis=1)
    return out, idx


def render(fi):
    sdf, info = build(fi)
    ys, xs = np.mgrid[0:H, 0:W]
    px = xs.ravel() + 0.5 - CX; py = ys.ravel() + 0.5 - CY
    ro = ORG + np.outer(px * S, RGT) - np.outer(py * S, U) - D * 140
    rd = np.tile(D, (W * H, 1))
    tt = np.zeros(W * H); hit = np.zeros(W * H, bool); alive = np.ones(W * H, bool)
    for _ in range(150):
        idx = np.nonzero(alive)[0]
        if len(idx) == 0: break
        p = ro[idx] + rd[idx] * tt[idx, None]
        d = sdf(p)
        h_ = d < 0.15
        hit[idx[h_]] = True; alive[idx[h_]] = False
        tt[idx] += np.maximum(d * 0.9, 0.15)
        alive[idx[(p[:, 1] < -2) | (tt[idx] > 400)]] = False
    hi = np.nonzero(hit)[0]
    P = ro[hi] + rd[hi] * tt[hi, None]
    _, mat = sdf(P, mats=True)
    e = 0.4
    ks = [np.array(v, float) for v in ((1, -1, -1), (-1, -1, 1), (-1, 1, -1), (1, 1, 1))]
    n = sum(k * sdf(P + k * e)[:, None] for k in ks)
    n /= np.linalg.norm(n, axis=1)[:, None]
    ao = np.ones(len(P)); w = 1.0
    for i in range(1, 7):
        hh = 1.6 * i
        ao -= np.maximum(0, hh - sdf(P + n * hh)) / hh * 0.22 * w; w *= 0.8
    ao = np.clip(ao, 0.2, 1)
    sh = np.ones(len(P)); ts = np.full(len(P), 1.2)
    for _ in range(36):
        d = sdf(P + n * 0.5 + np.outer(ts, SUN))
        sh = np.minimum(sh, np.clip(5 * d / ts, 0, 1)); ts += np.clip(d, 0.6, 6)
    sh = 0.4 + 0.6 * sh                                                   # prales: rozptýlené světlo, stíny nejsou černé
    sun = np.clip(n @ SUN, 0, 1) * sh * dapple(P[:, [0, 2]])
    fill = np.clip(n @ FILL, 0, 1)
    # albedo: kůže se šupinami (3D Voronoi), břicho světlé dole, mech na hřbetě, kost, drápy, oko
    sw, sid = voronoi(P, SCALE_SEEDS)
    tone = ((sid * 2654435761) % 100) / 100.0
    alb = np.where((tone > 0.6)[:, None], SKIN, SKIN_DARK * 0.5 + SKIN * 0.5)
    scute = (mat == 0) & (P[:, 1] < 17) & (n[:, 2] < -0.3) & (n[:, 1] < 0.45) & (P[:, 0] > 14) & (P[:, 0] < 108) & (np.linalg.norm(P - HC, axis=1) > 20)   # světlé bříško
    alb[scute] = BELLY * (0.92 + 0.08 * tone[scute, None])
    alb[scute & ((np.floor(P[:, 0] / 3.2) % 2) == 0)] *= 0.86             # příčné štítky
    throat = (mat == 0) & (((P - HC) @ RH)[:, 1] < -8) & (np.linalg.norm(P - HC, axis=1) < 48)
    alb[throat] = BELLY * 0.9
    groove = (mat == 0) & (sw < 0.55) & ~scute
    alb[groove] *= 0.72
    top = (mat == 0) & (n[:, 1] > 0.62) & (P[:, 1] > 26) & (np.linalg.norm(P - HC, axis=1) > 30)   # mech na hřbetě (ne na hlavě)
    mossy = top & (((sid * 40503) % 100) < 70)
    alb[mossy] = MOSS * (0.8 + 0.4 * tone[mossy, None])
    alb[mat == 2] = BONE
    pl = (mat == 2) & (P[:, 1] > 30) & (n[:, 1] > 0.3) & (np.linalg.norm(P - HC, axis=1) > 62) & (((sid * 7919) % 100) < 45)   # mech i na plátech
    alb[pl] = MOSS * 0.9
    alb[mat == 3] = CLAW
    light = 0.26 + WARM * sun[:, None] * 1.0 + COOL * fill[:, None] * 0.45
    col = alb * light * ao[:, None]
    rim = (1 - np.clip(-(n @ D), 0, 1)) ** 3                              # chladný obrys (prales za ním)
    col += np.array((90, 150, 110.0)) * (rim * 0.35 * ao)[:, None]
    hp = (np.round(P[:, 0] * 0.9).astype(int) * 73856093 ^ np.round(P[:, 2] * 0.9).astype(int) * 19349663) & 0xFFFF
    flowers = mossy & (hp % 41 == 0)                                      # kvítí v mechu (jednotlivé body)
    col[flowers] = np.where(((sid[flowers] * 31) % 2 == 0)[:, None], np.array((250, 236, 150.0)), np.array((240, 150, 190.0)))
    skin_m = mat == 0
    de_ = np.linalg.norm(((P - info["eye"]) @ RH) / (np.array([4.0, 2.9, 2.8]) * HS), axis=1)
    eL = (P - info["eye"]) @ RH / HS                                       # zavřené víčko: tmavá prohnutá linka, nad ní světlejší víčko
    crease = skin_m & (np.abs(eL[:, 1] - (0.06 * eL[:, 0] ** 2 - 0.7)) < 0.5) & (np.abs(eL[:, 0]) < 4.2) & (eL[:, 2] < 1.5) & (info["pk"] == 0)
    lid = skin_m & (eL[:, 1] > 0.06 * eL[:, 0] ** 2 - 0.2) & (eL[:, 1] < 2.6) & (np.abs(eL[:, 0]) < 3.8) & (eL[:, 2] < 1.5)
    col[lid] *= 1.18
    col[crease] *= 0.3
    L = (P - HC) @ RH / HS                                                 # souřadnice hlavy
    smile = -5.2 - 0.04 * L[:, 0] + 0.11 * np.maximum(0, 7 - L[:, 0]) ** 1.4   # koutek tlamy se zvedá: spokojený úsměv
    jaw = skin_m & (np.abs(L[:, 1] - smile) < 0.8) & (L[:, 0] > -6) & (L[:, 0] < 40) & (L[:, 2] < 0)
    col[(mat == 2) & (L[:, 1] < -3) & (np.linalg.norm(P - HC, axis=1) < 50)] = BONE * 0.92   # zuby: světlé, ne stíněné
    col[jaw] *= 0.35                                                      # čára mezi čelistmi
    for nz in info["nostrils"]:
        col[skin_m & (np.linalg.norm(P - nz, axis=1) < 1.9)] *= 0.3
    ey = mat == 4
    col[ey] = AMBER * (0.85 + 0.3 * np.clip(n[ey] @ -D, 0, 1))[:, None]
    pupil = ey & (np.abs(P[:, 0] - info["eye"][0]) < 0.75)                # svislá zornice
    col[pupil] = np.array((40, 16, 6.0))
    img = np.zeros((H * W, 3)); img[hi] = col
    depth = np.full(H * W, -1e9); depth[hi] = -tt[hi]
    img = img.reshape(H, W, 3); depth = depth.reshape(H, W); a = hit.reshape(H, W)
    q = 12.0
    thb = BAYER[np.arange(H)[:, None] % 4, np.arange(W)[None, :] % 4][:, :, None]
    img = np.floor(img / q + thb) * q
    out = np.zeros((H, W, 4), np.uint8)
    # stín na zemi (průsečík paprsku se zemí y = 0, stín od slunce)
    miss = np.nonzero(~hit)[0]
    tg = -ro[miss, 1] / rd[miss, 1]
    G = ro[miss] + rd[miss] * tg[:, None]
    shq = np.ones(len(miss)); ts = np.full(len(miss), 0.8)
    for _ in range(30):
        d = sdf(G + np.outer(ts, SUN))
        shq = np.minimum(shq, np.clip(4 * d / ts, 0, 1)); ts += np.clip(d, 0.8, 8)
    contact = np.clip(1 - sdf(G + np.array([0, 1.0, 0])) / 7, 0, 1)        # kontaktní stín pod tělem
    sa = np.zeros(H * W); sa[miss] = np.maximum((1 - shq) * 0.5, contact * 0.7)
    sa = sa.reshape(H, W)
    sm = (sa > 0.05) & ~a
    out[sm, :3] = (8, 16, 10)
    out[sm, 3] = np.clip(np.floor(sa[sm] * 4 + BAYER[np.nonzero(sm)[0] % 4, np.nonzero(sm)[1] % 4]) / 4 * 230, 0, 200).astype(np.uint8)
    out[a, :3] = np.clip(img[a], 0, 255); out[a, 3] = 255
    for y in range(1, H - 1):                                             # vnitřní obrysy na skocích hloubky
        for x in range(1, W - 1):
            if a[y, x]:
                for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                    if a[y + dy, x + dx] and depth[y + dy, x + dx] - depth[y, x] > 4:
                        out[y, x, :3] = (out[y, x, :3] * 0.45).astype(np.uint8); break
    edge = np.zeros_like(a)
    edge[1:, :] |= a[:-1, :]; edge[:-1, :] |= a[1:, :]; edge[:, 1:] |= a[:, :-1]; edge[:, :-1] |= a[:, 1:]
    edge &= ~a
    out[edge] = (14, 18, 12, 255)
    # oko: záře kolem štěrbiny
    if info["pk"] > 0:
        e2 = np.zeros(H * W, bool); e2[hi[ey]] = True; e2 = e2.reshape(H, W)
        for y0, x0 in zip(*np.nonzero(e2)):
            for dy in range(-2, 3):
                for dx in range(-2, 3):
                    y1, x1 = y0 + dy, x0 + dx
                    if 0 <= y1 < H and 0 <= x1 < W and a[y1, x1] and not e2[y1, x1]:
                        k_ = 0.25 / (1 + dx * dx + dy * dy) * info["pk"]
                        out[y1, x1, :3] = np.clip(out[y1, x1, :3] + AMBER * k_, 0, 255).astype(np.uint8)
    # pára z nozder při výdechu: obláček se odlepí od čenichu a odplouvá doprava nahoru
    t = (fi % 12) / 12
    if 0.55 <= t <= 0.95:
        ph = (t - 0.55) / 0.4
        for k, nz in enumerate(info["nostrils"]):
            sx, sy = proj(nz)
            for j in range(5):
                rr = 0.6 + ph * 2.6 + j * 0.3
                cx_ = sx + 1 + ph * 5 + j * 0.8; cy_ = sy - 2 - ph * 9 - j * 1.4 + k * 1.5
                al = (1 - ph) * (0.75 - j * 0.12)
                if al <= 0: continue
                for y in range(int(cy_ - rr - 1), int(cy_ + rr + 2)):
                    for x in range(int(cx_ - rr - 1), int(cx_ + rr + 2)):
                        if 0 <= y < H and 0 <= x < W and (x - cx_) ** 2 + (y - cy_) ** 2 <= rr * rr and not a[y, x]:
                            if BAYER[y % 4, x % 4] < al:
                                out[y, x] = (226, 238, 230, int(150 * al) + 40)
    # ptáček na špičce rohu (lore: „ptáci si sedají na jeho rohy“) – kouká, pokyvuje hlavou, při otevření oka se přikrčí
    tipx, tipy = proj(info["horn_tip"])
    pose = "duck" if info["pk"] > 0.5 else ("peck" if fi in (2, 3, 10) else ("look" if fi in (6, 7, 8, 13, 14) else "sit"))
    for (dx, dy), c in bird(pose):
        x, y = int(round(tipx)) + dx - 3, int(round(tipy)) + dy - 7
        if 0 <= x < W and 0 <= y < H: out[y, x] = (*c, 255)
    return out, info


BIRD_COL = {"K": (34, 24, 20), "H": (206, 96, 46), "E": (12, 10, 10), "Y": (246, 206, 84), "B": (132, 96, 62), "W": (98, 70, 46), "L": (236, 204, 150)}
BIRD = {
    "sit":  [".KKK....", "KHEHK...", "YHHHK...", ".KLBWK..", ".KLBWWK.", "..KKKKWK", "...K.K.."],
    "look": ["..KKK...", ".KHEHK..", ".KHHHY..", ".KLBWK..", ".KLBWWK.", "..KKKKWK", "...K.K.."],
    "peck": ["........", ".KKK....", "KHEHK...", "YHHHBK..", ".KLBWWK.", "..KKKKWK", "...K.K.."],
    "duck": ["........", "........", ".KKKK...", "KHEHBK..", "YKLBWWK.", "..KKKKWK", "...K.K.."],
}


def bird(pose):
    return [((x, y), BIRD_COL[ch]) for y, row in enumerate(BIRD[pose]) for x, ch in enumerate(row) if ch != "."]


def proj(wp):
    """Bod ze světa do px spritu."""
    v = np.asarray(wp, float) - ORG
    return (CX + (v @ RGT) / S, CY - (v @ U) / S)


def _frame(i):
    return render(i)[0]


if __name__ == "__main__":
    n = FRAMES
    if "--frames" in sys.argv: n = int(sys.argv[sys.argv.index("--frames") + 1])
    from multiprocessing import Pool
    with Pool(min(n, os.cpu_count() or 2)) as pool:
        frames = pool.map(_frame, range(n))
    if n == FRAMES and "--preview-only" not in sys.argv:
        Image.fromarray(np.concatenate(frames, axis=1), "RGBA").save(os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi", "prastary_sheet.png"))
    sel = [0, 6, 19] if n == FRAMES else list(range(n))
    prev = Image.new("RGBA", (W * 4 * len(sel), H * 4), (34, 52, 30, 255))
    for k, f in enumerate(sel):
        prev.alpha_composite(Image.fromarray(frames[f], "RGBA").resize((W * 4, H * 4), Image.NEAREST), (k * W * 4, 0))
    prev.save(os.path.join(HERE, "prastary_preview.png"))
    print("prastary", n, "snímků", W, "x", H, "délka smyčky", sum(FRAME_MS[:n]), "ms")
