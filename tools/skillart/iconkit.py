"""
Sada na pixelové ikony 16 × 16 ve stylu „objemového“ pixel artu (předloha: sady RPG ikon vybavení):
  - každý materiál má rampu 5–6 odstínů s posunem barvy (stín do studené/fialové, světlo do teplé/žluté),
  - díly (masky) se stínují podle tvaru: kopule, válec podél osy, plocha – světlo zleva shora,
  - odlesk na nejsvětlejších místech, tmavé linky mezi díly (spodní/pravá hrana dílu o stupeň tmavší),
  - tmavý barevný obrys kolem siluety.
Použití: ic = Icon(); ic.part(mask, RAMP, "dome"); … ; ic.finish() → numpy RGBA.
"""
import math
import numpy as np
from PIL import Image, ImageDraw

OUT = (0x1A, 0x10, 0x1E)
L = np.array([-0.60, -0.72, 0.36]); L /= np.linalg.norm(L)

# ── rampy (tmavá → světlá), s posunem odstínu ──
R = {
    "straw":  [(0x5C, 0x30, 0x2E), (0x96, 0x56, 0x2C), (0xCC, 0x8C, 0x3A), (0xEE, 0xC0, 0x56), (0xFF, 0xE6, 0x96), (0xFF, 0xF8, 0xD8)],
    "red":    [(0x4E, 0x12, 0x30), (0x96, 0x1E, 0x34), (0xD4, 0x34, 0x3A), (0xF8, 0x68, 0x50), (0xFF, 0xB0, 0x8E)],
    "green":  [(0x16, 0x34, 0x3A), (0x22, 0x60, 0x3C), (0x3C, 0x96, 0x40), (0x78, 0xC4, 0x54), (0xBE, 0xE8, 0x80), (0xF0, 0xFF, 0xC8)],
    "linen":  [(0x4C, 0x36, 0x44), (0x86, 0x68, 0x5C), (0xC0, 0xA0, 0x7A), (0xE4, 0xCC, 0x9C), (0xFA, 0xEE, 0xCC)],
    "orange": [(0x6A, 0x22, 0x26), (0xC0, 0x50, 0x1C), (0xF0, 0x8C, 0x28), (0xFF, 0xC4, 0x5A), (0xFF, 0xEA, 0xA8)],
    "rubber": [(0x12, 0x30, 0x36), (0x1C, 0x5A, 0x40), (0x2E, 0x8C, 0x48), (0x5A, 0xBC, 0x5C), (0xA8, 0xE6, 0x88), (0xEE, 0xFF, 0xCC)],
    "yellow": [(0x7A, 0x3C, 0x18), (0xC8, 0x86, 0x1A), (0xF4, 0xC4, 0x2C), (0xFF, 0xEA, 0x7A), (0xFF, 0xFA, 0xD0)],
    "sole":   [(0x1C, 0x16, 0x24), (0x38, 0x2E, 0x3C), (0x58, 0x4C, 0x56)],
    "wood":   [(0x3A, 0x1C, 0x26), (0x6A, 0x36, 0x2A), (0x9C, 0x5E, 0x38), (0xCC, 0x8E, 0x52), (0xEC, 0xC0, 0x80)],
    "bamboo": [(0x4A, 0x3A, 0x1E), (0x86, 0x74, 0x30), (0xC0, 0xAA, 0x48), (0xE4, 0xD4, 0x7A), (0xFA, 0xF2, 0xBE)],
    "iron":   [(0x2C, 0x24, 0x30), (0x56, 0x4C, 0x54), (0x88, 0x7C, 0x7A), (0xB8, 0xAE, 0xA2), (0xE0, 0xDA, 0xCC)],
    "rust":   [(0x4A, 0x1C, 0x16), (0x88, 0x3A, 0x1E), (0xB8, 0x5E, 0x2A), (0xD8, 0x8A, 0x4A)],
    "copper": [(0x46, 0x1A, 0x26), (0x86, 0x36, 0x2A), (0xC4, 0x66, 0x38), (0xEC, 0x9C, 0x5C), (0xFF, 0xD0, 0x9C), (0xFF, 0xF2, 0xDC)],
    "silver": [(0x26, 0x28, 0x48), (0x52, 0x5C, 0x84), (0x8E, 0x9E, 0xBE), (0xC8, 0xD4, 0xE8), (0xF0, 0xF6, 0xFF), (0xFF, 0xFF, 0xFF)],
    "gold":   [(0x5A, 0x22, 0x1E), (0xA0, 0x5A, 0x16), (0xE0, 0x9C, 0x22), (0xFF, 0xD0, 0x44), (0xFF, 0xF0, 0x9C), (0xFF, 0xFF, 0xE8)],
    "sack":   [(0x4A, 0x30, 0x2A), (0x7E, 0x5A, 0x3C), (0xB0, 0x88, 0x56), (0xD8, 0xB8, 0x7E), (0xF0, 0xDC, 0xAA)],
    "cloth_b": [(0x1A, 0x22, 0x4A), (0x26, 0x44, 0x7E), (0x3A, 0x6E, 0xB0), (0x6E, 0xA4, 0xDA), (0xB4, 0xD8, 0xF4)],
    "khaki":  [(0x34, 0x2E, 0x2A), (0x5E, 0x5A, 0x3A), (0x8E, 0x8A, 0x52), (0xBC, 0xB4, 0x72), (0xE2, 0xDA, 0xA2)],
    "olive":  [(0x1C, 0x26, 0x24), (0x34, 0x46, 0x2C), (0x52, 0x6A, 0x34), (0x7C, 0x94, 0x46), (0xB0, 0xC2, 0x6E)],
    "leather": [(0x32, 0x16, 0x1E), (0x5E, 0x2E, 0x24), (0x8E, 0x4E, 0x2E), (0xBA, 0x76, 0x42), (0xDE, 0xA6, 0x6C)],
    "white":  [(0x5A, 0x5A, 0x78), (0x9C, 0xA4, 0xBC), (0xD6, 0xDC, 0xE8), (0xFF, 0xFF, 0xFF)],
    "blue":   [(0x14, 0x1E, 0x4A), (0x1E, 0x46, 0x8E), (0x2C, 0x7C, 0xD0), (0x5C, 0xB8, 0xF4), (0xB0, 0xE8, 0xFF)],
    "line":   [(0xD8, 0xE4, 0xF0)],
}


def ramp(name):
    return R[name]


class Icon:
    def __init__(self, w=16, h=16):
        self.w, self.h = w, h
        self.rgb = np.zeros((h, w, 3), np.uint8)
        self.a = np.zeros((h, w), bool)
        self.pid = -np.ones((h, w), int)          # id dílu na pixelu
        self.n = 0
        self.ramps = {}

    # ── masky ──
    def poly(self, pts):
        im = Image.new("L", (self.w, self.h), 0); ImageDraw.Draw(im).polygon(pts, fill=255)
        return np.asarray(im) > 0

    def ellipse(self, cx, cy, rx, ry):
        yy, xx = np.mgrid[0:self.h, 0:self.w].astype(np.float32) + 0.5
        return ((xx - cx) / rx) ** 2 + ((yy - cy) / ry) ** 2 <= 1.0

    def rect(self, x0, y0, x1, y1):
        m = np.zeros((self.h, self.w), bool); m[y0:y1 + 1, x0:x1 + 1] = True; return m

    def line(self, x0, y0, x1, y1, w=1.0):
        yy, xx = np.mgrid[0:self.h, 0:self.w].astype(np.float32) + 0.5
        dx, dy = x1 - x0, y1 - y0
        t = np.clip(((xx - x0) * dx + (yy - y0) * dy) / (dx * dx + dy * dy), 0, 1)
        d = np.hypot(xx - (x0 + t * dx), yy - (y0 + t * dy))
        return d <= w / 2 + 0.02

    # ── stínování ──
    def _dist(self, m):
        ys, xs = np.nonzero(~m)
        pts = np.stack([ys, xs], 1).astype(np.float32)
        d = np.zeros(m.shape, np.float32)
        for y, x in zip(*np.nonzero(m)):
            d[y, x] = np.sqrt(((pts - (y, x)) ** 2).sum(1)).min() if len(pts) else 3
        return d

    def part(self, mask, rmp, shape="dome", axis=None, ambient=0.28, spec=True, edge=True, bias=0.0):
        """Přidá díl. shape: dome (kopule), tube (válec podél osy axis=(x0,y0,x1,y1)), flat (plocha skloněná ke světlu),
        vtube/htube (svislý/vodorovný válec přes masku). bias posune celý díl světleji (+) / tmavěji (−)."""
        rm = ramp(rmp) if isinstance(rmp, str) else rmp
        m = mask.copy()
        if not m.any(): return m
        pid = self.n; self.n += 1; self.ramps[pid] = rm
        yy, xx = np.mgrid[0:self.h, 0:self.w].astype(np.float32) + 0.5
        if shape == "dome":
            d = self._dist(m); hgt = np.sqrt(np.clip(d / max(d.max(), 1), 0, 1)) * 3.2
            gy, gx = np.gradient(hgt)
            n = np.dstack([-gx, -gy, np.ones_like(hgt)])
        elif shape in ("tube", "vtube", "htube"):
            if shape == "vtube":
                cols = np.nonzero(m.any(0))[0]; x0, x1 = cols.min(), cols.max() + 1
                u = np.clip((xx - (x0 + x1) / 2) / max((x1 - x0) / 2, 0.5), -1, 1); nx, ny = u, np.zeros_like(u)
            elif shape == "htube":
                rows = np.nonzero(m.any(1))[0]; y0, y1 = rows.min(), rows.max() + 1
                u = np.clip((yy - (y0 + y1) / 2) / max((y1 - y0) / 2, 0.5), -1, 1); nx, ny = np.zeros_like(u), u
            else:
                ax0, ay0, ax1, ay1 = axis
                dx, dy = ax1 - ax0, ay1 - ay0; ln = math.hypot(dx, dy); px_, py_ = -dy / ln, dx / ln
                d = (xx - ax0) * px_ + (yy - ay0) * py_
                hw = max(np.abs(d[m]).max(), 0.6)
                u = np.clip(d / hw, -1, 1); nx, ny = u * px_, u * py_
            n = np.dstack([nx, ny, np.sqrt(np.clip(1 - nx * nx - ny * ny, 0.05, 1))])
        else:  # flat
            n = np.dstack([np.full_like(xx, -0.25), np.full_like(xx, -0.3), np.ones_like(xx)])
        n /= np.linalg.norm(n, axis=2, keepdims=True)
        lam = np.clip((n * L).sum(2), 0, 1)
        v = ambient + (1 - ambient) * lam + bias
        idx = np.clip(np.round(v * (len(rm) - 1) - 0.15), 0, len(rm) - 1).astype(int)
        if not spec: idx = np.minimum(idx, len(rm) - 2)
        for y, x in zip(*np.nonzero(m)):
            self.rgb[y, x] = rm[idx[y, x]]; self.a[y, x] = True; self.pid[y, x] = pid
        return m

    def px(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.rgb[y, x] = c; self.a[y, x] = True

    def shade_px(self, x, y, steps):
        """Posune pixel o `steps` stupňů v rampě jeho dílu (−1 tmavší, +1 světlejší) – detaily, švy, knoflíky."""
        if not (0 <= x < self.w and 0 <= y < self.h) or self.pid[y, x] < 0: return
        rm = self.ramps[self.pid[y, x]]
        cur = min(range(len(rm)), key=lambda i: sum((int(rm[i][k]) - int(self.rgb[y, x][k])) ** 2 for k in range(3)))
        self.rgb[y, x] = rm[int(np.clip(cur + steps, 0, len(rm) - 1))]

    def finish(self, seams=True):
        """Linky mezi díly (hrana dílu nad jiným dílem o stupeň tmavší) a tmavý obrys."""
        if seams:
            for y in range(self.h):
                for x in range(self.w):
                    p = self.pid[y, x]
                    if p < 0: continue
                    for (dx, dy) in ((1, 0), (0, 1)):
                        q = self.pid[y + dy, x + dx] if (x + dx < self.w and y + dy < self.h) else -1
                        if q >= 0 and q < p:      # díl p leží na q → spodní/pravá hrana p tmavší
                            self.shade_px(x, y, -1); break
        out = np.zeros((self.h, self.w, 4), np.uint8)
        out[self.a, :3] = self.rgb[self.a]; out[self.a, 3] = 255
        for y in range(self.h):
            for x in range(self.w):
                if self.a[y, x]: continue
                if any(0 <= x + dx < self.w and 0 <= y + dy < self.h and self.a[y + dy, x + dx]
                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    out[y, x, :3] = OUT; out[y, x, 3] = 255
        return out


def sheet(icons, path, scale=10, bg=(0x2A, 0x1A, 0x34), gap=2):
    W = sum(i.shape[1] for i in icons) + gap * (len(icons) + 1); H = max(i.shape[0] for i in icons) + 2 * gap
    s = Image.new("RGBA", (W, H), bg + (255,)); x = gap
    for i in icons:
        s.alpha_composite(Image.fromarray(i, "RGBA"), (x, gap)); x += i.shape[1] + gap
    s.resize((W * scale, H * scale), Image.NEAREST).save(path)
