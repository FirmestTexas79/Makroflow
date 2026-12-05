"""Grafika pro README na GitHubu (docs/readme/): animovaný banner se spícím Prastarým, pixelové nadpisy
a karty lokací. Vše z herních assetů, zvětšené bez vyhlazení. Spuštění: python3 tools/readme/gen_readme_art.py"""
import os
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../..")
RES = os.path.join(ROOT, "app/src/main/res/drawable-nodpi")
OUT = os.path.join(ROOT, "docs/readme")

# 5×7 pixelový font (# = plný pixel); diakritika se kreslí nad písmeno
G = {
 "A": ['.###.', '#...#', '#...#', '#####', '#...#', '#...#', '#...#'],
 "B": ['####.', '#...#', '#...#', '####.', '#...#', '#...#', '####.'],
 "C": ['.###.', '#...#', '#....', '#....', '#....', '#...#', '.###.'],
 "D": ['####.', '#...#', '#...#', '#...#', '#...#', '#...#', '####.'],
 "E": ['#####', '#....', '#....', '####.', '#....', '#....', '#####'],
 "F": ['#####', '#....', '#....', '####.', '#....', '#....', '#....'],
 "G": ['.###.', '#...#', '#....', '#.###', '#...#', '#...#', '.####'],
 "H": ['#...#', '#...#', '#...#', '#####', '#...#', '#...#', '#...#'],
 "I": ['.###.', '..#..', '..#..', '..#..', '..#..', '..#..', '.###.'],
 "J": ['..###', '...#.', '...#.', '...#.', '...#.', '#..#.', '.##..'],
 "K": ['#...#', '#..#.', '#.#..', '##...', '#.#..', '#..#.', '#...#'],
 "L": ['#....', '#....', '#....', '#....', '#....', '#....', '#####'],
 "M": ['#...#', '##.##', '#.#.#', '#.#.#', '#...#', '#...#', '#...#'],
 "N": ['#...#', '##..#', '#.#.#', '#..##', '#...#', '#...#', '#...#'],
 "O": ['.###.', '#...#', '#...#', '#...#', '#...#', '#...#', '.###.'],
 "P": ['####.', '#...#', '#...#', '####.', '#....', '#....', '#....'],
 "R": ['####.', '#...#', '#...#', '####.', '#.#..', '#..#.', '#...#'],
 "S": ['.####', '#....', '#....', '.###.', '....#', '....#', '####.'],
 "T": ['#####', '..#..', '..#..', '..#..', '..#..', '..#..', '..#..'],
 "U": ['#...#', '#...#', '#...#', '#...#', '#...#', '#...#', '.###.'],
 "V": ['#...#', '#...#', '#...#', '#...#', '#...#', '.#.#.', '..#..'],
 "W": ['#...#', '#...#', '#...#', '#.#.#', '#.#.#', '#.#.#', '.#.#.'],
 "Y": ['#...#', '#...#', '.#.#.', '..#..', '..#..', '..#..', '..#..'],
 "Z": ['#####', '....#', '...#.', '..#..', '.#...', '#....', '#####'],
 " ": ['.....', '.....', '.....', '.....', '.....', '.....', '.....'],
 "·": ['.....', '.....', '.....', '..#..', '.....', '.....', '.....'],
}
ACC = {"Á": ("A", "acute"), "Č": ("C", "caron"), "Ď": ("D", "caron"), "É": ("E", "acute"), "Ě": ("E", "caron"), "Í": ("I", "acute"),
       "Ř": ("R", "caron"), "Š": ("S", "caron"), "Ť": ("T", "caron"), "Ú": ("U", "acute"), "Ů": ("U", "ring"), "Ý": ("Y", "acute"),
       "Ž": ("Z", "caron")}
MARK = {"acute": [(3, -2), (2, -1)], "caron": [(1, -2), (3, -2), (2, -1)], "ring": [(2, -3), (1, -2), (3, -2), (2, -1)]}


def glyph(ch):
    base, mark = ACC.get(ch, (ch, None))
    px = [(x, y) for y, row in enumerate(G[base]) for x, c in enumerate(row) if c == "#"]
    return px + (MARK[mark] if mark else [])


def text_img(s, fg, outline=(20, 14, 10), shadow=(0, 0, 0, 120), gap=1):
    """Text pixelovým fontem v 1:1, s obrysem a stínem (průhledné pozadí)."""
    w = len(s) * (5 + gap) + 3
    im = Image.new("RGBA", (w, 7 + 3 + 4), (0, 0, 0, 0))
    pts = []
    for i, ch in enumerate(s.upper()):
        pts += [(x + i * (5 + gap) + 1, y + 4) for x, y in glyph(ch)]
    for x, y in pts: im.putpixel((x + 1, y + 2), shadow)
    for x, y in pts:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if im.getpixel((x + dx, y + dy))[3] < 255: im.putpixel((x + dx, y + dy), (*outline, 255))
    for x, y in pts:
        t = (y - 4) / 6                                                     # svislý gradient: světlejší nahoře
        im.putpixel((x, y), tuple(int(c * (1.15 - 0.35 * t)) if c * 1.15 < 255 else 255 for c in fg) + (255,))
    return im


def up(im, k):
    return im.resize((im.width * k, im.height * k), Image.NEAREST)


def banner():
    bg = Image.open(os.path.join(RES, "ancient_jungle.png")).convert("RGBA")
    sh = Image.open(os.path.join(RES, "prastary_sheet.png")).convert("RGBA")
    fw = sh.width // 24
    x0, y0 = -10, 470                                                       # AncientJungle.CREATURE_X0/Y0
    top = 420
    ms = [300] * 24
    for f in range(17, 22): ms[f] = 220
    ms[19] = 900
    title = text_img("MAKROFLOW", (246, 214, 120))
    sub = text_img("TRÉNUJ · JEZ · OBJEVUJ", (214, 236, 200))
    frames = []
    for i in range(24):
        c = bg.crop((0, top, 320, top + 200)).copy()
        c.alpha_composite(sh.crop((i * fw, 0, (i + 1) * fw, sh.height)), (x0, y0 - top))
        shade = Image.new("RGBA", c.size, (0, 0, 0, 0))                   # ztmavení nahoře pod nadpisem
        d = ImageDraw.Draw(shade)
        for y in range(70):
            d.line([(0, y), (c.width, y)], fill=(6, 12, 8, int(170 * (1 - y / 70))))
        c.alpha_composite(shade)
        t2 = up(title, 2)
        c.alpha_composite(t2, ((c.width - t2.width) // 2, 6))
        c.alpha_composite(sub, ((c.width - sub.width) // 2, 6 + t2.height))
        frames.append(up(c.convert("RGB"), 3))
    pal = frames[0].quantize(colors=200, method=Image.Quantize.MEDIANCUT)
    q = [f.quantize(palette=pal, dither=Image.Dither.NONE) for f in frames]
    q[0].save(os.path.join(OUT, "banner.gif"), save_all=True, append_images=q[1:], duration=ms, loop=0, optimize=True)


def header(word, color=(246, 214, 120)):
    im = up(text_img(word, color), 4)
    im.save(os.path.join(OUT, "h_" + word.lower().replace(" ", "_").translate(str.maketrans("áčďéěířšťúůýž", "acdeeirstuuyz")) + ".png"))


CARDS = [("forest", (60, 120), "Les"), ("misty_lake", (40, 200), "Mlžné jezero"), ("sand_tomb", (10, 512), "Písečná hrobka"),
         ("ancient_jungle", (40, 60), "Prales Prastarého"), ("root_temple", (40, 200), "Hlubina"), ("tower_lobby", (60, 160), "Věž")]


def cards():
    for name, (x, y), _ in CARDS:
        src = Image.open(os.path.join(RES, name + ".png")).convert("RGB")
        x = min(x, src.width - 160); y = min(y, src.height - 96)
        c = src.crop((x, y, x + 160, y + 96))
        d = ImageDraw.Draw(c)
        d.rectangle([0, 0, 159, 95], outline=(20, 14, 10))
        d.rectangle([1, 1, 158, 94], outline=(246, 214, 120))
        up(c, 3).save(os.path.join(OUT, "card_" + name + ".png"))


def divider():
    w, h = 320, 6
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for x in range(w):
        a = int(255 * (1 - abs(x - w / 2) / (w / 2)))
        im.putpixel((x, 2), (246, 214, 120, a)); im.putpixel((x, 3), (140, 100, 50, a))
    d = ImageDraw.Draw(im)
    d.polygon([(w // 2, 0), (w // 2 + 3, 3), (w // 2, 6), (w // 2 - 3, 3)], fill=(246, 214, 120, 255), outline=(20, 14, 10, 255))
    up(im, 3).save(os.path.join(OUT, "divider.png"))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    banner()
    for w in ("O APLIKACI", "SVĚT", "POVOLÁNÍ", "TECHNOLOGIE", "OCHRANA ÚDAJŮ"): header(w)
    cards(); divider()
    print("readme ok", sorted(os.listdir(OUT)))
