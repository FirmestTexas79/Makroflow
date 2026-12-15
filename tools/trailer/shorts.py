"""
Krátká videa do sítí (Reel / Story 1080 × 1920, 10–14 s, docs/adr/0193).

Každé video = rozmazaná mapa hry v pozadí, nahoře štítek (pixelové písmo) a dvouřádkový nadpis, uprostřed
telefon se záznamem z emulátoru (nebo generovaným odhalením Makromonů), u telefonu postupně vyjíždějí
oranžové štítky s popisem, dole „HLEDÁM TESTERY / odkaz v profilu“. Hudba je ze hry (res/raw/music_*.ogg).

    python3 shorts.py <id> <záznam.mp4 | -> <out.mp4>
    id: food | forge | battle | dex   (záznamy: adb shell screenrecord --size 720x1606, viz README)
"""
import os, subprocess, sys, tempfile
import numpy as np
import cv2
from PIL import Image, ImageDraw, ImageFilter, ImageFont

W, H, FPS = 1080, 1920, 30
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
RES = os.path.join(ROOT, "app/src/main/res")
INTER = "/usr/share/fonts/opentype/inter/Inter-Black.otf"
INTER_B = "/usr/share/fonts/opentype/inter/Inter-Bold.otf"
PIXEL = os.path.join(RES, "font/jersey_15.ttf")
CREAM = (254, 250, 224); DARK = (40, 54, 24); WARM = (233, 176, 114); ORANGE = (188, 108, 37); INK = (46, 27, 14)

# (štítek, nadpis 1, nadpis 2, mapa pozadí, hudba, [(čas, popisek)], (od, do, rychlost) ze záznamu)
SPEC = {
    "food": ("ZÁPIS JÍDLA", "Kuře zapsané", "za pár vteřin", "town", "music_meadow",
             [(0.6, "Hledej i bez háčků"), (4.4, "Jedno klepnutí"), (7.6, "Makra se sečtou sama")], (2.0, 22.0, 1.6)),
    "forge": ("MAKROSVĚT", "Výheň kováře", "Magmora", "mountains", "music_mountains",
              [(0.8, "Šlapej do měchu"), (3.6, "Uhlíky na vylepšení"), (6.4, "Výheň časem hoří i sama")], (1.2, 11.6, 1.1)),
    "battle": ("SOUBOJ", "Nový souboj,", "celý česky", "meadow", "music_meadow",
               [(0.8, "Útok · Tým · Kapsa · Útěk"), (4.4, "190 útoků s českými jmény"), (8.0, "Utéct jde skoro vždy")], (8.0, 18.4, 1.0)),
    "dex": ("MAKRODEX", "Přes 50 Makromonů.", "Kolik jich chytíš?", "meadow", "music_town",
            [(0.6, "Ručně kreslení"), (6.0, "Každý roste s tebou")], None),
}

# Makromoni na odhalení v Makrodexu (číslo, jméno, soubor)
DEX = [("12", "Spirra", "makromon_12_spirra"), ("23", "Mydrus", "makromon_23_mydrus"),
       ("35", "Aquavulp", "makromon_35_aquavulp"), ("50", "Mechirra", "makromon_50_mechirra"),
       ("51", "Nutt", "makromon_51_nutt")]


def ease(t): t = min(1.0, max(0.0, t)); return t * t * (3 - 2 * t)


def back_out(t):
    t = min(1.0, max(0.0, t)); s = 1.70158
    return 1 + (s + 1) * (t - 1) ** 3 + s * (t - 1) ** 2


def res_png(name):
    for d in ("drawable", "drawable-nodpi"):
        p = os.path.join(RES, d, name + ".png")
        if os.path.exists(p): return p
    raise FileNotFoundError(name)


def background(map_name):
    bg = Image.open(res_png(map_name)).convert("RGB")
    bg = bg.resize((W + 200, int((W + 200) * bg.height / bg.width)), Image.NEAREST).filter(ImageFilter.GaussianBlur(22))
    a = np.asarray(bg).astype(np.float32) * 0.40 + np.array(DARK, np.float32) * 0.60
    return a


def text_layer(label, h1, h2):
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    def center(txt, y, f, fill, shadow=True):
        x = (W - d.textlength(txt, font=f)) / 2
        if shadow: d.text((x + 4, y + 5), txt, font=f, fill=(0, 0, 0, 120))
        d.text((x, y), txt, font=f, fill=fill)
    center(label, 92, ImageFont.truetype(PIXEL, 64), WARM + (255,))
    big = ImageFont.truetype(INTER, 88 if max(len(h1), len(h2)) <= 16 else 76)
    center(h1, 170, big, CREAM + (255,)); center(h2, 268, big, CREAM + (255,))
    # dole: tlačítko a podtitul
    f = ImageFont.truetype(PIXEL, 58); txt = "HLEDÁM TESTERY"
    tw = d.textlength(txt, font=f); bw, bh = tw + 90, 92; bx, by = (W - bw) / 2, 1730
    d.rectangle((bx - 6, by - 6, bx + bw + 6, by + bh + 12), fill=INK + (255,))
    d.rectangle((bx, by, bx + bw, by + bh), fill=WARM + (255,))
    d.rectangle((bx, by + bh - 10, bx + bw, by + bh), fill=ORANGE + (255,))
    d.text((bx + 45, by + 10), txt, font=f, fill=INK + (255,))
    center("odkaz v profilu", 1846, ImageFont.truetype(INTER_B, 38), (214, 210, 190, 230), shadow=False)
    return np.asarray(im).astype(np.float32)


def phone(screen_h):
    """Rámeček telefonu; vrací RGBA obrázek, masku obrazovky, posun obrazovky a velikost obrazovky."""
    sw, sh = int(screen_h * 720 / 1606), screen_h
    b, r = 14, 50
    out = Image.new("RGBA", (sw + 2 * b + 80, sh + 2 * b + 80), (0, 0, 0, 0))
    shadow = Image.new("L", out.size, 0)
    ImageDraw.Draw(shadow).rounded_rectangle((40, 58, 40 + sw + 2 * b, 58 + sh + 2 * b), r + b, fill=170)
    out.putalpha(shadow.filter(ImageFilter.GaussianBlur(24)))
    body = Image.new("RGBA", (sw + 2 * b, sh + 2 * b), (0, 0, 0, 0)); dd = ImageDraw.Draw(body)
    dd.rounded_rectangle((0, 0, sw + 2 * b - 1, sh + 2 * b - 1), r + b, fill=(18, 20, 14, 255))
    dd.rounded_rectangle((2, 2, sw + 2 * b - 3, sh + 2 * b - 3), r + b - 2, outline=(70, 74, 60, 255), width=2)
    out.alpha_composite(body, (40, 40))
    m = Image.new("L", (sw, sh), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, sw - 1, sh - 1), r, fill=255)
    return np.asarray(out).astype(np.float32), np.asarray(m).astype(np.float32)[:, :, None] / 255, (40 + b, 40 + b), (sw, sh)


SCREEN_H = 1260
FRAME, MASK, OFF, (SW, SH) = phone(SCREEN_H)
PX, PY = (W - FRAME.shape[1]) // 2, 352


def over(base, rgba, x, y):
    h, w = rgba.shape[:2]
    x0, y0 = max(0, x), max(0, y); x1, y1 = min(W, x + w), min(H, y + h)
    if x1 <= x0 or y1 <= y0: return
    src = rgba[y0 - y:y1 - y, x0 - x:x1 - x]
    a = src[:, :, 3:4] / 255.0
    base[y0:y1, x0:x1] = base[y0:y1, x0:x1] * (1 - a) + src[:, :, :3] * a


def chip(text):
    f = ImageFont.truetype(INTER, 50)
    d0 = ImageDraw.Draw(Image.new("RGB", (1, 1))); tw = int(d0.textlength(text, font=f))
    im = Image.new("RGBA", (tw + 64, 92), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle((0, 8, tw + 56, 88), fill=INK + (255,))
    d.rectangle((6, 0, tw + 62, 80), fill=WARM + (255,))
    d.rectangle((6, 70, tw + 62, 80), fill=ORANGE + (255,))
    d.text((34, 10), text, font=f, fill=INK + (255,))
    return np.asarray(im).astype(np.float32)


def read_clip(path, a, b, speed):
    """Snímky záznamu od a do b (s), zrychlené, zmenšené na obrazovku telefonu."""
    cap = cv2.VideoCapture(path); fps = cap.get(cv2.CAP_PROP_FPS) or 30
    n_out = int((b - a) / speed * FPS)
    want = [int((a + i / FPS * speed) * fps) for i in range(n_out)]
    # čte se postupně a drží jen zmenšené potřebné snímky (celý záznam by se do paměti nevešel)
    small, k, last = {}, 0, None
    need = set(want)
    while k <= want[-1]:
        ok, fr = cap.read()
        if not ok: break
        if k in need:
            last = cv2.resize(cv2.cvtColor(fr, cv2.COLOR_BGR2RGB), (SW, SH), interpolation=cv2.INTER_AREA)
            small[k] = last
        k += 1
    frames, prev = [], None
    for w in want:
        prev = small.get(w, prev if prev is not None else last)
        frames.append(prev)
    return frames


def dex_frames(dur):
    """Generované odhalení: silueta → záblesk → Makromon se jménem, 5× po sobě, na pozadí Louky."""
    bg = Image.open(res_png("meadow")).convert("RGB").resize((SW, int(SW * 1536 / 688)), Image.NEAREST)
    bg = bg.crop((0, (bg.height - SH) // 2, SW, (bg.height - SH) // 2 + SH)).filter(ImageFilter.GaussianBlur(3))
    base = np.asarray(bg).astype(np.float32) * 0.45 + np.array((14, 20, 10), np.float32) * 0.55
    sprites = []
    for num, name, fn in DEX:
        im = Image.open(res_png(fn)).convert("RGBA"); im = im.crop(im.getbbox())
        s = 360 / max(im.size); im = im.resize((int(im.width * s), int(im.height * s)), Image.LANCZOS)
        sprites.append((num, name, np.asarray(im).astype(np.float32)))
    fnum = ImageFont.truetype(PIXEL, 54); fname = ImageFont.truetype(PIXEL, 96)
    per = dur / len(sprites); out = []
    for i in range(int(dur * FPS)):
        t = i / FPS; k = min(len(sprites) - 1, int(t / per)); lt = t - k * per
        num, name, sp = sprites[k]
        fr = base.copy()
        reveal = ease((lt - 0.55) / 0.25)
        sil = sp.copy(); sil[:, :, :3] = sil[:, :, :3] * reveal + np.array((8, 10, 6), np.float32) * (1 - reveal)
        sc = 0.9 + 0.1 * back_out(lt / 0.4)
        h, w = sil.shape[:2]
        sil = cv2.resize(sil, (int(w * sc), int(h * sc)), interpolation=cv2.INTER_LINEAR)
        cx, cy = SW // 2 - sil.shape[1] // 2, int(SH * 0.40) - sil.shape[0] // 2 + int(6 * np.sin(t * 3))
        # záře za Makromonem
        glow = np.zeros((SH, SW, 1), np.float32)
        cv2.circle(glow, (SW // 2, int(SH * 0.40)), 230, 1.0, -1)
        glow = cv2.GaussianBlur(glow, (0, 0), 60)[:, :, None] * (0.25 + 0.5 * reveal)
        fr = fr * (1 - glow) + np.array(WARM, np.float32) * glow
        h2, w2 = sil.shape[:2]
        x0, y0 = max(0, cx), max(0, cy); x1, y1 = min(SW, cx + w2), min(SH, cy + h2)
        src = sil[y0 - cy:y1 - cy, x0 - cx:x1 - cx]; a = src[:, :, 3:4] / 255
        fr[y0:y1, x0:x1] = fr[y0:y1, x0:x1] * (1 - a) + src[:, :, :3] * a
        flash = max(0.0, 1 - abs(lt - 0.62) / 0.12)
        fr = fr * (1 - 0.55 * flash) + 255 * 0.55 * flash
        lab = Image.new("RGBA", (SW, 300), (0, 0, 0, 0)); d = ImageDraw.Draw(lab)
        title = name if reveal > 0.5 else "???"
        d.text(((SW - d.textlength(f"#{num}", font=fnum)) / 2, 20), f"#{num}", font=fnum, fill=WARM + (255,))
        d.text(((SW - d.textlength(title, font=fname)) / 2 + 4, 84), title, font=fname, fill=(0, 0, 0, 150))
        d.text(((SW - d.textlength(title, font=fname)) / 2, 78), title, font=fname, fill=CREAM + (255,))
        la = np.asarray(lab).astype(np.float32); ly = int(SH * 0.62)
        a = la[:, :, 3:4] / 255 * ease(lt / 0.3)
        fr[ly:ly + 300] = fr[ly:ly + 300] * (1 - a) + la[:, :, :3] * a
        out.append(fr)
    return out


def main():
    key, rec, out = sys.argv[1], sys.argv[2], sys.argv[3]
    label, h1, h2, mapn, music, chips, seg = SPEC[key]
    screens = dex_frames(12.0) if key == "dex" else read_clip(rec, *seg)
    n = len(screens); dur = n / FPS
    BG = background(mapn); TEXT = text_layer(label, h1, h2)
    CHIPS = [(t0, chip(c)) for t0, c in chips]
    tmp = tempfile.mkdtemp()
    vid = os.path.join(tmp, "v.mp4")
    p = subprocess.Popen(["ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS),
                          "-i", "-", "-c:v", "libx264", "-preset", "medium", "-crf", "20", "-pix_fmt", "yuv420p", vid], stdin=subprocess.PIPE)
    for i in range(n):
        t = i / FPS
        dx = int(100 + 60 * np.sin(t * 0.35)); dy = int((BG.shape[0] - H) / 2 + 40 * np.sin(t * 0.25))
        frame = BG[max(0, dy):max(0, dy) + H, dx:dx + W].copy()
        if frame.shape[0] < H: frame = np.pad(frame, ((0, H - frame.shape[0]), (0, 0), (0, 0)), mode="edge")
        # telefon s nástupem
        k = back_out(t / 0.6); y = PY + int((1 - k) * 220)
        over(frame, FRAME, PX, y)
        sx, sy = PX + OFF[0], y + OFF[1]
        rows = max(0, min(SH, H - sy))
        region = frame[sy:sy + rows, sx:sx + SW]
        frame[sy:sy + rows, sx:sx + SW] = region * (1 - MASK[:rows]) + screens[i][:rows].astype(np.float32) * MASK[:rows]
        frame = frame * (1 - TEXT[:, :, 3:4] / 255) + TEXT[:, :, :3] * (TEXT[:, :, 3:4] / 255)
        # štítky: vyjedou zleva, drží ~3 s, ustoupí dalšímu
        for j, (t0, c) in enumerate(CHIPS):
            t1 = CHIPS[j + 1][0] if j + 1 < len(CHIPS) else dur + 1
            if t0 <= t < t1:
                e = back_out((t - t0) / 0.45); fade = 1 - ease((t - (t1 - 0.25)) / 0.25)
                cx = int(60 - (1 - e) * (c.shape[1] + 80)); cy = 1500
                cc = c.copy(); cc[:, :, 3] *= fade
                over(frame, cc, cx, cy)
        # začátek a konec do tmy
        fade = min(1.0, t / 0.25, (dur - t) / 0.35)
        frame = frame * max(0.0, fade)
        p.stdin.write(np.clip(frame, 0, 255).astype(np.uint8).tobytes())
    p.stdin.close(); p.wait()
    music_path = os.path.join(RES, "raw", music + ".ogg")
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", vid, "-stream_loop", "-1", "-i", music_path,
                    "-filter_complex", f"[1:a]atrim=0:{dur:.2f},afade=t=in:d=0.4,afade=t=out:st={dur - 1.0:.2f}:d=1.0,volume=0.9[a]",
                    "-map", "0:v", "-map", "[a]", "-c:v", "copy", "-c:a", "aac", "-b:a", "128k", "-shortest",
                    "-movflags", "+faststart", out], check=True)
    print(out, f"{dur:.1f} s")


if __name__ == "__main__":
    main()
