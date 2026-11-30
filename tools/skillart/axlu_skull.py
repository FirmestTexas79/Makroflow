"""Lebečka Axlu (docs/adr/0128): malinká lebka axolotla, kterou hráč najde pod obří lebkou Prastarého.
Ručně kreslená v měřítku mapy Písečné hrobky (1 px = 1 art px), světlo zleva shora, levá půlka se zrcadlí
(stín se po zrcadlení přepočítá, aby světlo zůstalo zleva). Kostní žábry mají růžový nádech – v nich zůstala
neporušená DNA. Výstup: res/drawable-nodpi/axlu_skull.png (+ náhled 16×)."""
import sys
from PIL import Image

OUT = sys.argv[1] if len(sys.argv) > 1 else "axlu_skull.png"
PAL = {
    "o": (58, 38, 40), "1": (255, 250, 236), "2": (246, 236, 212), "3": (226, 208, 176),
    "4": (196, 174, 140), "5": (150, 124, 96), "e": (40, 26, 30), "f": (96, 66, 62),
    "p": (255, 210, 220), "q": (240, 160, 178), "r": (190, 100, 124),
}
LEFT = [
    "p.p............",
    ".qrp.......oooo",
    "..qrp....oo1112",
    "...qr...o112222",
    "....qrro1222222",
    "pp.p..o12ffff22",
    "qqrqqqo2feeeef2",
    ".r.r.ro2feeeef3",
    "......o23ffff33",
    "......o333333e3",
    "....p.o45333333",
    "...qrro34555555",
    "..qr..o42121212",
    ".qr.p..o4444444",
    "qr......ooooooo",
    "r.p............",
]
HALF = 15
# pravá půlka je ve stínu: tóny o stupeň tmavší (světlo zleva)
DARKER = {"1": "2", "2": "3", "3": "4", "4": "5", "p": "q", "q": "r"}
rows = []
for r in LEFT:
    assert len(r) == HALF, r
    right = "".join(DARKER.get(ch, ch) for ch in reversed(r))
    rows.append(r + right)
# odlesk na temeni a v levé očnici
rows[2] = rows[2][:11] + "11" + rows[2][13:]
rows[6] = rows[6][:9] + "1" + rows[6][10:]            # jiskřička v očnici – „ještě se dívá“
W, H = len(rows[0]), len(rows)
img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
for y, r in enumerate(rows):
    for x, ch in enumerate(r):
        if ch != ".": img.putpixel((x, y), PAL[ch] + (255,))
img.save(OUT)
prev = Image.new("RGBA", (W, H), (226, 170, 110, 255)); prev.alpha_composite(img)
prev.resize((W * 16, H * 16), Image.NEAREST).save(OUT.replace(".png", "_preview.png"))
