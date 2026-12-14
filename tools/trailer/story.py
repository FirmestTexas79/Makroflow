"""
Storka k traileru (Instagram Story 1080 × 1920, 15 s, docs/adr/0189):
nahoře „NOVÝ TRAILER“ (pixelové písmo), nadpis „Jídlo a trénink hýbou hrou“, „Podívej se na profil“,
uprostřed telefon, ve kterém běží výřez traileru (Makrosvět, Makromoni, povolání), dole tlačítko
„HLEDÁM TESTERY“. Pozadí = rozmazaná Louka (shots/meadow.jpg) v barvě značky, pomalý pohyb.

    python3 story.py <trailer.mp4> <out.mp4> [start_s]
"""
import math, os, subprocess, sys
import numpy as np
import cv2
from PIL import Image, ImageDraw, ImageFilter, ImageFont

W, H, FPS, DUR = 1080, 1920, 30, 15.0
TRAILER, OUT = sys.argv[1], sys.argv[2]
T0 = float(sys.argv[3]) if len(sys.argv) > 3 else 24.35       # začátek výřezu traileru (scéna Makrosvět)
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
INTER = "/usr/share/fonts/opentype/inter/Inter-Black.otf"
INTER_B = "/usr/share/fonts/opentype/inter/Inter-Bold.otf"
PIXEL = os.path.join(ROOT, "app/src/main/res/font/jersey_15.ttf")
CREAM = (254, 250, 224); DARK = (40, 54, 24); WARM = (233, 176, 114); ORANGE = (188, 108, 37)


def ease(t): t = min(1.0, max(0.0, t)); return t * t * (3 - 2 * t)


def back_out(t):
    t = min(1.0, max(0.0, t)); s = 1.70158
    return 1 + (s + 1) * (t - 1) ** 3 + s * (t - 1) ** 2


# pozadí: rozmazaná Louka, ztmavená do olivové
bg = Image.open(os.path.join(HERE, "shots", "meadow.jpg")).convert("RGB")
bg = bg.resize((W + 240, int((W + 240) * bg.height / bg.width))).filter(ImageFilter.GaussianBlur(26))
BG = np.asarray(bg).astype(np.float32) * 0.42 + np.array(DARK, np.float32) * 0.58


def text_layer():
    """Statické texty (kreslí se jednou): štítek, nadpis, podnadpis."""
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    def center(txt, y, f, fill, shadow=True):
        x = (W - d.textlength(txt, font=f)) / 2
        if shadow:
            d.text((x + 4, y + 5), txt, font=f, fill=(0, 0, 0, 120))
        d.text((x, y), txt, font=f, fill=fill)
    center("NOVÝ TRAILER", 205, ImageFont.truetype(PIXEL, 74), WARM + (255,))
    big = ImageFont.truetype(INTER, 104)
    center("Jídlo a trénink", 300, big, CREAM + (255,))
    center("hýbou hrou", 408, big, CREAM + (255,))
    center("Podívej se na profil", 532, ImageFont.truetype(INTER_B, 46), (214, 210, 190, 235), shadow=False)
    return im


TEXT = text_layer()


def phone_frame(w, h):
    """Rámeček telefonu s kulatými rohy a stínem; vrací (RGBA obrázek, maska obrazovky, posun obrazovky)."""
    b, r = 14, 58
    out = Image.new("RGBA", (w + 2 * b + 80, h + 2 * b + 80), (0, 0, 0, 0))
    sh = Image.new("L", out.size, 0)
    ImageDraw.Draw(sh).rounded_rectangle((40, 58, 40 + w + 2 * b, 58 + h + 2 * b), r + b, fill=170)
    out.putalpha(sh.filter(ImageFilter.GaussianBlur(24)))
    body = Image.new("RGBA", (w + 2 * b, h + 2 * b), (0, 0, 0, 0))
    dd = ImageDraw.Draw(body)
    dd.rounded_rectangle((0, 0, w + 2 * b - 1, h + 2 * b - 1), r + b, fill=(18, 20, 14, 255))
    dd.rounded_rectangle((2, 2, w + 2 * b - 3, h + 2 * b - 3), r + b - 2, outline=(70, 74, 60, 255), width=2)
    out.alpha_composite(body, (40, 40))
    m = Image.new("L", (w, h), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, w - 1, h - 1), r, fill=255)
    return out, m, (40 + b, 40 + b)


PH_H = 960
PH_W = int(PH_H * 1080 / 1920)
FRAME, SCREEN_MASK, SCREEN_OFF = phone_frame(PH_W, PH_H)
PH_X, PH_Y = (W - FRAME.width) // 2, 600


def cta(scale):
    f = ImageFont.truetype(INTER, 66)
    txt = "HLEDÁM TESTERY"
    tw = ImageDraw.Draw(Image.new("L", (1, 1))).textlength(txt, font=f)
    w, h = int(tw + 120), 118
    im = Image.new("RGBA", (w + 20, h + 26), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((10, 18, w + 10, h + 18), h // 2, fill=(110, 58, 18, 255))          # spodní hrana
    d.rounded_rectangle((10, 8, w + 10, h + 8), h // 2, fill=ORANGE + (255,))
    d.rounded_rectangle((22, 14, w - 2, 30), 8, fill=(214, 140, 70, 255))                    # odlesk nahoře
    d.text(((w + 20 - tw) / 2, 8 + (h - 76) / 2), txt, font=f, fill=CREAM)
    if scale != 1:
        im = im.resize((max(1, int(im.width * scale)), max(1, int(im.height * scale))), Image.LANCZOS)
    return im


cap = cv2.VideoCapture(TRAILER)
cap.set(cv2.CAP_PROP_POS_MSEC, T0 * 1000)
cmd = ["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-",
       "-ss", str(T0), "-t", str(DUR), "-i", TRAILER,
       "-map", "0:v", "-map", "1:a", "-af", f"afade=t=in:d=0.6,afade=t=out:st={DUR - 1.2}:d=1.2",
       "-c:v", "libx264", "-preset", "slow", "-crf", "20", "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "160k",
       "-movflags", "+faststart", OUT]
ff = subprocess.Popen(cmd, stdin=subprocess.PIPE)
last = None
for i in range(int(DUR * FPS)):
    t = i / FPS
    ok, fr = cap.read()
    if ok:
        last = cv2.cvtColor(fr, cv2.COLOR_BGR2RGB)
    oy = int(120 + 90 * math.sin(t * 0.3)); ox = int(120 + 60 * math.sin(t * 0.21))
    base = Image.fromarray(np.clip(BG[oy:oy + H, ox:ox + W], 0, 255).astype(np.uint8)).convert("RGBA")
    # texty přijedou shora
    k = ease(t / 0.6)
    tl = TEXT.copy(); tl.putalpha(tl.getchannel("A").point(lambda a: int(a * k)))
    base.alpha_composite(tl, (0, int(-30 * (1 - k))))
    # telefon s trailerem
    ph = FRAME.copy()
    if last is not None:
        scr = Image.fromarray(last).resize((PH_W, PH_H), Image.LANCZOS)
        ph.paste(scr, SCREEN_OFF, SCREEN_MASK)
    pk = back_out((t - 0.2) / 0.6)
    if pk < 1:
        ph = ph.resize((max(1, int(ph.width * (0.85 + 0.15 * pk))), max(1, int(ph.height * (0.85 + 0.15 * pk)))), Image.LANCZOS)
    base.alpha_composite(ph, ((W - ph.width) // 2, PH_Y + (FRAME.height - ph.height) // 2))
    # tlačítko: naskočí a pak jemně „dýchá“
    s = back_out((t - 0.5) / 0.5) * (1 + 0.035 * math.sin(max(0, t - 1.0) * 3.2))
    if s > 0.02:
        b = cta(s)
        base.alpha_composite(b, ((W - b.width) // 2, 1640 - b.height // 2))
    ff.stdin.write(base.convert("RGB").tobytes())
ff.stdin.close(); ff.wait()
print("ok", OUT)
