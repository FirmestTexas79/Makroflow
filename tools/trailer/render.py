"""
Trailer Makroflow (docs/adr/0171): 1080 × 1920, 30 fps, ~61 s, na výšku (Reels / TikTok / Shorts).
Obraz = skutečné záběry z emulátoru (adb screenrecord / screencap) + titulky a přechody z kódu.
Zvuk (ElevenLabs: hlas ER, hudba) se míchá v mix.sh. Spuštění: python3 render.py <shots_dir> <clips_dir> <out.mp4>
"""
import json, math, os, subprocess, sys
import numpy as np
import cv2
from PIL import Image, ImageDraw, ImageFilter, ImageFont

W, H, FPS = 1080, 1920, 30
SHOTS, CLIPS, OUT = sys.argv[1], sys.argv[2], sys.argv[3]
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
INTER = "/usr/share/fonts/opentype/inter/Inter-Black.otf"
INTER_B = "/usr/share/fonts/opentype/inter/Inter-Bold.otf"
PIXEL = os.path.join(ROOT, "app/src/main/res/font/jersey_15.ttf")

CREAM = (254, 250, 224); DARK = (40, 54, 24); OLIVE = (96, 108, 56); WARM = (233, 176, 114); ORANGE = (221, 133, 70)
END = 59.5


def font(path, size): return ImageFont.truetype(path, int(size))


def ease(t): t = min(1.0, max(0.0, t)); return t * t * (3 - 2 * t)


def ease_out(t): t = min(1.0, max(0.0, t)); return 1 - (1 - t) ** 3


def back_out(t):
    t = min(1.0, max(0.0, t)); s = 1.70158
    return 1 + (s + 1) * (t - 1) ** 3 + s * (t - 1) ** 2


# ── zdroje ──────────────────────────────────────────────────────────────────

class Clip:
    """Sekvenční čtení předpřipraveného klipu 1080 × 1920; při skoku zpět se otevře znovu."""
    def __init__(self, name):
        self.path = os.path.join(CLIPS, name + ".mp4"); self.cap = None; self.idx = -1; self.last = None
        cap = cv2.VideoCapture(self.path); self.n = int(cap.get(cv2.CAP_PROP_FRAME_COUNT)); cap.release()

    def frame(self, sec):
        i = max(0, min(self.n - 1, int(sec * FPS)))
        if self.cap is None or i < self.idx:
            if self.cap: self.cap.release()
            self.cap = cv2.VideoCapture(self.path); self.idx = -1
        while self.idx < i:
            ok, f = self.cap.read()
            if not ok: break
            self.idx += 1; self.last = f
        return cv2.cvtColor(self.last, cv2.COLOR_BGR2RGB).astype(np.float32)


CLIP = {}
def clip(name, sec):
    if name not in CLIP: CLIP[name] = Clip(name)
    return CLIP[name].frame(sec)


def shot(name): return Image.open(os.path.join(SHOTS, name + ".png")).convert("RGB")


def phone(name, h=1380):
    """Snímek obrazovky v telefonu: tmavý rámeček, kulaté rohy, stín (RGBA)."""
    im = shot(name)
    sc = h / im.height; w = int(im.width * sc)
    im = im.resize((w, h), Image.LANCZOS)
    b = 16; r = 74
    out = Image.new("RGBA", (w + 2 * b + 80, h + 2 * b + 80), (0, 0, 0, 0))
    sh = Image.new("L", out.size, 0)
    ImageDraw.Draw(sh).rounded_rectangle((40, 56, 40 + w + 2 * b, 56 + h + 2 * b), r + b, fill=150)
    sh = sh.filter(ImageFilter.GaussianBlur(26))
    out.putalpha(sh)
    body = Image.new("RGBA", (w + 2 * b, h + 2 * b), (0, 0, 0, 0))
    ImageDraw.Draw(body).rounded_rectangle((0, 0, w + 2 * b - 1, h + 2 * b - 1), r + b, fill=(18, 20, 14, 255))
    ImageDraw.Draw(body).rounded_rectangle((2, 2, w + 2 * b - 3, h + 2 * b - 3), r + b - 2, outline=(70, 74, 60, 255), width=2)
    m = Image.new("L", (w, h), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, w - 1, h - 1), r, fill=255)
    body.paste(im, (b, b), m)
    out.alpha_composite(body, (40, 40))
    return out


PHONES = {}
def ph(name):
    if name not in PHONES: PHONES[name] = phone(name)
    return PHONES[name]


def paste(base, rgba, cx, cy, scale=1.0, alpha=1.0):
    """RGBA obrázek do float RGB plátna se středem (cx, cy)."""
    if alpha <= 0.003: return
    im = rgba
    if abs(scale - 1) > 1e-3:
        im = im.resize((max(1, int(im.width * scale)), max(1, int(im.height * scale))), Image.BILINEAR)
    a = np.asarray(im).astype(np.float32)
    x0, y0 = int(round(cx - a.shape[1] / 2)), int(round(cy - a.shape[0] / 2))
    xa, ya = max(0, x0), max(0, y0); xb, yb = min(W, x0 + a.shape[1]), min(H, y0 + a.shape[0])
    if xb <= xa or yb <= ya: return
    s = a[ya - y0:yb - y0, xa - x0:xb - x0]
    k = s[:, :, 3:4] / 255.0 * alpha
    base[ya:yb, xa:xb] = base[ya:yb, xa:xb] * (1 - k) + s[:, :, :3] * k


# ── text ────────────────────────────────────────────────────────────────────

TXT = {}
def text_img(s, size, color=CREAM, path=INTER, stroke=0, stroke_color=(0, 0, 0), spacing=0, shadow=True):
    key = (s, size, color, path, stroke, spacing, shadow)
    if key in TXT: return TXT[key]
    f = font(path, size)
    if spacing:
        widths = [f.getbbox(ch)[2] for ch in s]; tw = sum(widths) + spacing * (len(s) - 1)
    else:
        tw = int(f.getlength(s))
    asc, desc = f.getmetrics(); th = asc + desc
    pad = 40
    im = Image.new("RGBA", (tw + 2 * pad, th + 2 * pad), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    def draw(dd, off, col, sw=0):
        x = pad + off[0]
        if spacing:
            for ch, w_ in zip(s, widths):
                dd.text((x, pad + off[1]), ch, font=f, fill=col, stroke_width=sw, stroke_fill=stroke_color); x += w_ + spacing
        else:
            dd.text((x, pad + off[1]), s, font=f, fill=col, stroke_width=sw, stroke_fill=stroke_color)
    if shadow:
        sh = Image.new("RGBA", im.size, (0, 0, 0, 0)); draw(ImageDraw.Draw(sh), (0, int(size * 0.06)), (0, 0, 0, 170), stroke)
        sh = sh.filter(ImageFilter.GaussianBlur(max(2, size // 14))); im.alpha_composite(sh)
    draw(d, (0, 0), color + (255,), stroke)
    TXT[key] = im
    return im


def caption(base, s, cy, t, size=84, color=CREAM, path=INTER, cx=W / 2, dur=None, spacing=0, stroke=0):
    """Titulek s nástupem (posun zdola + průhlednost) a odchodem po [dur] s."""
    if t < 0: return
    k = ease_out(t / 0.35); out = 1.0
    if dur is not None and t > dur: out = 1 - ease((t - dur) / 0.25)
    if out <= 0: return
    im = text_img(s, size, color, path, spacing=spacing, stroke=stroke)
    paste(base, im, cx, cy + (1 - k) * 40, alpha=k * out)


def pill(s, size=44, fg=DARK, bg=WARM):
    key = ("pill", s, size, fg, bg)
    if key in TXT: return TXT[key]
    f = font(INTER, size); tw = int(f.getlength(s)); asc, desc = f.getmetrics()
    px, py = int(size * 0.75), int(size * 0.42)
    im = Image.new("RGBA", (tw + 2 * px, asc + desc + 2 * py), (0, 0, 0, 0))
    ImageDraw.Draw(im).rounded_rectangle((0, 0, im.width - 1, im.height - 1), im.height // 2, fill=bg + (255,))
    ImageDraw.Draw(im).text((px, py - size * 0.04), s, font=f, fill=fg + (255,))
    TXT[key] = im
    return im


# ── pixel art: ikony a logo ────────────────────────────────────────────────

ART = {'h': (0x5A, 0x56, 0x64), 'H': (0xD2, 0xCC, 0xBC), 'j': (0x9A, 0x94, 0x86), 'g': (0x8A, 0x5A, 0x10), 'G': (0xE0, 0xA9, 0x1E),
       'Y': (0xFF, 0xE2, 0x7A), 'T': (0x2F, 0xA8, 0x98), 'N': (0x1C, 0x6E, 0x68), 't': (0x9F, 0xFF, 0xE8), 'c': (0x5F, 0xE8, 0xFF),
       'r': (0xD8, 0x48, 0x38), 'w': (0xFF, 0xFF, 0xFF)}
OUTLINE = (0x1E, 0x14, 0x0C)


def kt_rows(name):
    src = open(os.path.join(ROOT, "app/src/main/java/cz/uhk/macroflow/pokemon/skills/MaterialArt.kt"), encoding="utf-8").read()
    i = src.index(f"private val {name} = listOf(")
    j = src.index(")", i + 20)
    return [r.strip().strip(",").strip('"') for r in src[i:j].split("\n")[1:] if '"' in r]


def sprite(rows, scale):
    h, w = len(rows), len(rows[0])
    px = [[ART.get(ch) for ch in r] for r in rows]
    out = [[None] * w for _ in range(h)]
    for y in range(h):
        for x in range(w):
            out[y][x] = px[y][x]
            if px[y][x] is None and any(0 <= x + dx < w and 0 <= y + dy < h and px[y + dy][x + dx] is not None
                                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out[y][x] = OUTLINE
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y in range(h):
        for x in range(w):
            if out[y][x]: im.putpixel((x, y), out[y][x] + (255,))
    return im.resize((w * scale, h * scale), Image.NEAREST)


LEGEND = [kt_rows(n) for n in ("AXE", "PICKAXE", "NET", "PICKER", "ROD", "TROWEL", "BRUSH", "SICKLE", "SPADE")]
LEG_IMG = [sprite(r, 12) for r in LEGEND]


ICONS = {  # ruční 12 × 12 ikony pro úvod (jídlo, činka, bota)
    "food": ["....gg......", "....gG......", "..rrrgrrr...", ".rRRRRRRRr..", "rRRwRRRRRRr.", "rRwRRRRRRRr.", "rRRRRRRRRRr.",
             "rRRRRRRRRRr.", ".rRRRRRRRr..", ".rRRRRRRRr..", "..rr..rrr...", "............"],
    "bar": ["............", "............", ".hh......hh.", ".HH......HH.", "hHHh....hHHh", "hHHhjjjjhHHh", "hHHhjjjjhHHh",
            "hHHh....hHHh", ".HH......HH.", ".hh......hh.", "............", "............"],
    "shoe": ["............", "............", "...gGg......", "...gGg......", "...gGGg.....", "...gGGGgg...", "..gGGGGGGgg.",
             "..gGGGGGGGGg", "..ggggggggg.", "..hhhhhhhhh.", "............", "............"],
}
ICOL = {'r': (0x8A, 0x1E, 0x1E), 'R': (0xD8, 0x48, 0x38), 'w': (0xFF, 0xE0, 0xD0), 'g': (0x3A, 0x6A, 0x22), 'G': (0x7A, 0xB0, 0x48),
        'h': (0x3C, 0x3C, 0x44), 'H': (0x9A, 0x9C, 0xA8), 'j': (0xC8, 0xC8, 0xD0)}


def icon(name, scale=20):
    rows = ICONS[name]; h, w = len(rows), len(rows[0])
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch in ICOL: im.putpixel((x, y), ICOL[ch] + (255,))
    # obrys
    a = np.array(im); al = a[:, :, 3] > 0; o = np.zeros_like(al)
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)): o |= np.roll(np.roll(al, dy, 0), dx, 1)
    a[(o & ~al)] = OUTLINE + (255,)
    return Image.fromarray(a).resize((w * scale, h * scale), Image.NEAREST)


ICON_IMG = {k: icon(k) for k in ICONS}


def logo(size, color=CREAM):
    """Logo Makroflow (ic_logo_white.xml): šestiúhelník a vlna."""
    s = 8; S = size * s; k = S / 100
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon([(50 * k, 5 * k), (10 * k, 27.5 * k), (10 * k, 72.5 * k), (50 * k, 95 * k), (90 * k, 72.5 * k), (90 * k, 27.5 * k)], fill=color + (255,))
    d.polygon([(50 * k, 15 * k), (81.3 * k, 32.5 * k), (81.3 * k, 67.5 * k), (50 * k, 85 * k), (18.7 * k, 67.5 * k), (18.7 * k, 32.5 * k)], fill=(0, 0, 0, 0))

    def bez(p0, p1, p2, p3, n=40):
        return [((1 - t) ** 3 * p0[0] + 3 * (1 - t) ** 2 * t * p1[0] + 3 * (1 - t) * t * t * p2[0] + t ** 3 * p3[0],
                 (1 - t) ** 3 * p0[1] + 3 * (1 - t) ** 2 * t * p1[1] + 3 * (1 - t) * t * t * p2[1] + t ** 3 * p3[1]) for t in np.linspace(0, 1, n)]
    pts = bez((18.7, 50), (29.1, 32), (42.5, 32), (42.5, 45))[:1]
    pts = bez((18.7, 50), (18.7, 50), (29.1, 32), (42.5, 45)) + bez((42.5, 45), (55.9, 58), (70.9, 68), (81.3, 50))
    pts += [(81.3, 56)] + bez((81.3, 56), (70.9, 74), (55.9, 64), (42.5, 51)) + bez((42.5, 51), (29.1, 38), (18.7, 56), (18.7, 56))
    d.polygon([(x * k, y * k) for x, y in pts], fill=color + (255,))
    return im.resize((size, size), Image.LANCZOS)


LOGO = logo(300); LOGO_S = logo(150)


# ── efekty ──────────────────────────────────────────────────────────────────

def pixelate(img, block):
    if block <= 1: return img
    small = cv2.resize(img, (max(1, W // block), max(1, H // block)), interpolation=cv2.INTER_AREA)
    return cv2.resize(small, (W, H), interpolation=cv2.INTER_NEAREST)


def darken(img, k, color=(0, 0, 0)): return img * (1 - k) + np.array(color, np.float32) * k


def vignette():
    yy, xx = np.mgrid[0:H, 0:W]
    d = np.sqrt(((xx - W / 2) / (W * 0.75)) ** 2 + ((yy - H / 2) / (H * 0.7)) ** 2)
    return np.clip(1 - (d - 0.55) * 0.9, 0.35, 1)[:, :, None].astype(np.float32)
VIG = vignette()


def grad_bottom(img, h0=0.55, k=0.75):
    """Tmavý přechod dolů (čitelnost titulků)."""
    y = np.linspace(0, 1, H)[:, None, None]
    g = np.clip((y - h0) / (1 - h0), 0, 1) * k
    return img * (1 - g)


def grad_top(img, h1=0.35, k=0.7):
    y = np.linspace(0, 1, H)[:, None, None]
    g = np.clip((h1 - y) / h1, 0, 1) * k
    return img * (1 - g)


BG_BLUR = None
def ui_bg(t):
    """Pozadí pro obrazovky aplikace: rozmazaný herní svět v barvě značky, pomalý pohyb."""
    global BG_BLUR
    if BG_BLUR is None:
        im = Image.open(os.path.join(SHOTS, "meadow.jpg")).convert("RGB").resize((W + 200, int((W + 200) * 2856 / 1280)))
        im = im.filter(ImageFilter.GaussianBlur(28))
        a = np.asarray(im).astype(np.float32)
        BG_BLUR = a * 0.35 + np.array(DARK, np.float32) * 0.65
    oy = int(200 + 120 * math.sin(t * 0.25)); ox = int(100 + 60 * math.sin(t * 0.17))
    return BG_BLUR[oy:oy + H, ox:ox + W].copy()


# ── scény ───────────────────────────────────────────────────────────────────
# Časy hlasu (vo.mp3) posunuté v mixu; titulky sedí na slova (viz mix.sh a ADR 0171).

def s_hook(t):
    img = np.zeros((H, W, 3), np.float32)
    # slova s ikonami v rytmu hlasu (jídlo 1,84 · série 3,0 · krok 3,9 s)
    for i, (key, word, t0) in enumerate((("food", "JÍDLO", 1.75), ("bar", "SÉRIE", 2.95), ("shoe", "KROK", 4.3))):
        if t < t0: continue
        k = back_out((t - t0) / 0.4)
        fade = 1 - ease((t - 5.6) / 0.5)
        cy = 560 + i * 400
        paste(img, ICON_IMG[key], W / 2 - 230, cy, scale=0.6 + 0.4 * k, alpha=min(1, k) * fade)
        paste(img, text_img(word, 150, CREAM, PIXEL), W / 2 + 110, cy, alpha=min(1, (t - t0) / 0.2) * fade)
    # „…posunuly tvůj příběh?“ – zjasnění do pralesa
    if t > 5.2:
        k = ease((t - 5.2) / 1.6)
        f = clip("rec1", 2.0 + (t - 5.2) * 0.8) * VIG
        img = img * (1 - k * 0.85) + darken(f, 0.45) * k * 0.85
        caption(img, "…posunuly tvůj příběh?", 1500, t - 5.4, size=70, color=WARM, dur=1.7)
    return img


def s_logo(t):
    img = ui_bg(t + 7.6) * 0.6
    k = back_out(t / 0.5)
    glow = max(0, 1 - t / 0.6)
    img += glow * 60
    paste(img, LOGO, W / 2, 820, scale=0.5 + 0.5 * k, alpha=min(1, t / 0.25))
    caption(img, "MAKROFLOW", 1120, t - 0.25, size=118, spacing=14)
    caption(img, "fitness appka, která je hrou", 1250, t - 0.7, size=48, color=WARM, path=INTER_B)
    return img


def phone_scene(t, names, caps, dur, extra=None):
    """Obrazovky aplikace v telefonu: každá [dur] s, přejezd zprava, titulek nahoře."""
    img = ui_bg(t)
    n = len(names)
    i = min(n - 1, int(t // dur)); lt = t - i * dur
    for j in range(max(0, i - 1), min(n, i + 1)):
        st = j * dur
        enter = ease_out((t - st) / 0.55) if j > 0 else ease_out(t / 0.5)
        leave = ease((t - (st + dur)) / 0.5) if j < n - 1 else 0
        x = W / 2 + (1 - enter) * 900 - leave * 900
        float_y = 8 * math.sin((t - st) * 1.6)
        paste(img, ph(names[j]), x, 1235 + float_y, scale=0.98 + 0.02 * enter, alpha=1 - leave * 0.6)
    top, sub = caps[i]
    caption(img, top, 300, lt - 0.15, size=80, dur=dur - 0.45 if i < n - 1 else None)
    if sub: caption(img, sub, 395, lt - 0.35, size=44, color=WARM, path=INTER_B, dur=dur - 0.45 if i < n - 1 else None)
    if extra: extra(img, t)
    return img


def s_food(t):
    return phone_scene(t, ["snack1", "portion3", "dash1"],
                       [("Pár klepnutí", "oblíbené · nejčastější · moje jídla"),
                        ("16 000+ potravin", "čárový kód · fotka etikety"),
                        ("Makra v reálném čase", "bílkoviny · sacharidy · tuky · energie")], 3.25)


def s_train(t):
    return phone_scene(t, ["tr2", "tr3"],
                       [("Každá série se počítá", "progresivní přetížení"),
                        ("Víš, kdy přidat váhu", "odhad 1RM · rekordy · RIR")], 2.3)


def game(img_name, sec, t, label=None, sub=None, label_t=0.0, top=False):
    img = clip(img_name, sec)
    img = img * VIG
    if label:
        img = grad_top(img) if top else grad_bottom(img)
        cy = 250 if top else 1560
        caption(img, label, cy, t - label_t, size=96, path=PIXEL, color=CREAM)
        if sub: caption(img, sub, cy + 110, t - label_t - 0.2, size=46, color=WARM, path=INTER_B)
    return img


def s_world(t):
    # telefon se „otevře“ do Makrosvěta: z obrazovky aplikace zoom do herního záběru
    if t < 0.7:
        a = ui_bg(t + 20)
        paste(a, ph("tr2"), W / 2, 1235, scale=1 + ease(t / 0.7) * 1.6, alpha=1 - ease(t / 0.7))
        b = game("m_TOWN", 0.5 + t, t)
        k = ease((t - 0.25) / 0.45)
        return a * (1 - k) + pixelate(b, int(24 * (1 - k)) + 1) * k
    if t < 3.0:
        return game("m_TOWN", 0.5 + t, t, "MAKROSVĚT", "svět za tvými makry", label_t=0.9)
    lt = t - 3.0
    img = game("rec2", 0.6 + lt, lt, "Tvůj den hýbe hrou", "kroky · jídlo · trénink odemykají cestu", label_t=0.1)
    if lt < 0.35: img = pixelate(img, int(18 * (1 - lt / 0.35)) + 1)
    return img


def s_mons(t):
    img = clip("rec4", 0.2 + t * 1.15) * VIG
    img = grad_top(img, 0.3, 0.6)
    for i, (w_, t0) in enumerate((("CHYTEJ", 0.1), ("VYLEPŠUJ", 1.3), ("BOJUJ", 2.25))):
        caption(img, w_, 330, t - t0, size=110, path=PIXEL, color=CREAM if i < 2 else WARM, dur=1.1 if i < 2 else None)
    if t < 0.3: img = pixelate(img, int(18 * (1 - t / 0.3)) + 1)
    return img


PROF = [  # (od, klip, start v klipu, nadpis, podtitul)
    (0.0, "m_MINES", 0.6, "TĚŽBA", "rudy z dolů"),
    (1.25, "m_FOREST", 0.6, "KÁCENÍ", "dřevo z hvozdu"),
    (1.9, "m_MISTY_LAKE", 0.4, "RYBAŘENÍ", "ryby z jezer"),
    (2.6, "rec5", 3.5, "ARCHEOLOGIE", "kopej a čisti nálezy"),
    (3.65, "m_SWAMP", 0.5, "AFK", "postava pracuje, i když nejsi v appce"),
    (5.4, "m_FORGE", 0.5, "VÝROBA", "z úlovků lepší výbava · kovárna"),
]


def s_prof(t):
    if t >= 7.65: return s_legend(t - 7.65)
    i = max(j for j, p in enumerate(PROF) if p[0] <= t)
    st, name, off, lab, sub = PROF[i]
    lt = t - st
    speed = 1.6 if name == "rec5" else 1.0
    img = game(name, off + lt * speed, lt)
    img = grad_bottom(img, 0.5, 0.8)
    paste(img, pill(lab, 54), W / 2, 1520, scale=0.9 + 0.1 * back_out(lt / 0.3), alpha=min(1, lt / 0.12))
    caption(img, sub, 1640, lt - 0.1, size=50, path=INTER_B)
    if name == "m_SWAMP":   # hodiny AFK
        k = ease((lt - 0.2) / 1.2)
        caption(img, f"+{int(1 + k * 15)} h", 900, lt - 0.2, size=170, path=PIXEL, color=WARM)
    if False:  # (dřív nástroje přes Hrobku)
        img = darken(img, 0.45 * ease(lt / 0.3))
        for j, im in enumerate(LEG_IMG[:3]):
            paste(img, im, W / 2 + (j - 1) * 300, 900, scale=1.15 * back_out((lt - 0.2 - j * 0.15) / 0.35),
                  alpha=min(1, max(0, (lt - 0.2 - j * 0.15) / 0.2)))
    if lt < 0.12: img = pixelate(img, 14)
    return img


def s_legend(t):
    """„…a s trochou štěstí najdeš legendu“: 9 legendárních nástrojů, záblesk, zlatý titulek."""
    img = np.zeros((H, W, 3), np.float32) + np.array((14, 18, 12), np.float32)
    # paprsky
    yy, xx = np.mgrid[0:H:4, 0:W:4]
    ang = np.arctan2(yy - 860 / 1, xx - W / 2) + t * 0.35
    rays = (np.sin(ang * 12) * 0.5 + 0.5) ** 6 * 70 * ease(t / 0.5)
    rays = cv2.resize(rays.astype(np.float32), (W, H))[:, :, None]
    img += rays * np.array((1.0, 0.8, 0.35), np.float32)
    for j, im in enumerate(LEG_IMG):
        a = j / 9 * 2 * math.pi - math.pi / 2 + t * 0.25
        r = 370
        k = back_out((t - j * 0.08) / 0.45)
        paste(img, im, W / 2 + math.cos(a) * r, 860 + math.sin(a) * r, scale=max(0.05, 1.1 * k), alpha=min(1, max(0, (t - j * 0.08) / 0.2)))
    flash = max(0, 1 - abs(t - 0.05) / 0.25) * 180
    img += flash
    caption(img, "LEGENDÁRNÍ", 1420, t - 0.4, size=128, path=PIXEL, color=(255, 214, 102))
    caption(img, "9 artefaktů · každý s vlastní schopností", 1540, t - 0.6, size=46, path=INTER_B)
    return img


def s_dark(t):
    if t < 2.2:
        img = clip("m_TOWER_ABYSS", 0.3 + t * 0.6)
    elif t < 4.0:
        img = clip("m_ROOT_NAMELESS", 0.3 + (t - 2.2) * 0.6)
    else:
        img = clip("m_HIDDEN_GROVE", 1.0 + (t - 4.0) * 0.6)
    g = img.mean(axis=2, keepdims=True)
    img = (img * 0.35 + g * 0.65) * np.array((0.8, 0.85, 0.95), np.float32) * VIG * 0.8
    # záblesk / šum
    rng = np.random.default_rng(int(t * FPS))
    if rng.random() < 0.08:
        img = np.roll(img, int(rng.integers(-30, 30)), axis=1) * 1.25
    noise = rng.normal(0, 10, (H // 4, W // 4, 1)).astype(np.float32)
    img += cv2.resize(noise, (W, H))[:, :, None]
    if t < 0.18: img = img * 0 + 255 * (1 - t / 0.18)
    return img


def s_end(t):
    img = ui_bg(t + 50) * 0.55
    k = back_out(t / 0.6)
    paste(img, LOGO, W / 2, 720, scale=0.5 + 0.5 * k, alpha=min(1, t / 0.2))
    caption(img, "MAKROFLOW", 1010, t - 0.2, size=118, spacing=14)
    for i, (w_, t0) in enumerate((("Tvoje tělo.", 1.4), ("Tvůj svět.", 2.45))):
        caption(img, w_, 1170 + i * 100, t - t0, size=72, color=WARM if i else CREAM)
    caption(img, "@makroflow", 1560, t - 3.0, size=50, path=INTER_B)
    caption(img, "macroflow-web-six.vercel.app", 1630, t - 3.2, size=40, color=(200, 196, 170), path=INTER_B)
    if t < 0.25: img += (1 - t / 0.25) * 200
    return img


SCENES = [  # (začátek, konec, funkce)
    (0.0, 7.5, s_hook), (7.5, 10.0, s_logo), (10.0, 19.75, s_food), (19.75, 24.35, s_train),
    (24.35, 30.25, s_world), (30.25, 33.55, s_mons), (33.55, 44.6, s_prof), (44.6, 50.8, s_dark), (50.8, END, s_end),
]


def frame(t):
    for a, b, f in SCENES:
        if a <= t < b:
            img = f(t - a)
            # krátký pixelový přechod na hranách scén (kromě tmy)
            if f not in (s_dark, s_hook):
                e = min(t - a, b - t)
                if e < 0.12: img = pixelate(img, int(10 * (1 - e / 0.12)) + 1)
            break
    else:
        img = np.zeros((H, W, 3), np.float32)
    if t > END - 1.2: img = img * max(0, (END - t) / 1.2)
    return np.clip(img, 0, 255).astype(np.uint8)


if __name__ == "__main__":
    only = float(sys.argv[4]) if len(sys.argv) > 4 else None
    if only is not None:   # náhled jednoho snímku
        Image.fromarray(frame(only)).save(OUT); sys.exit()
    n = int(END * FPS)
    p = subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS),
                          "-i", "-", "-c:v", "libx264", "-preset", "veryfast", "-crf", "16", "-pix_fmt", "yuv420p", OUT], stdin=subprocess.PIPE)
    for i in range(n):
        p.stdin.write(frame(i / FPS).tobytes())
        if i % 150 == 0: print(f"{i / FPS:.1f} s", flush=True)
    p.stdin.close(); p.wait()
