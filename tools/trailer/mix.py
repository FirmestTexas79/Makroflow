"""
Zvuk traileru (docs/adr/0171): hlas ER + hudba z ElevenLabs, tma a efekty z res/raw. Časy sedí s render.py.
Míchá se v numpy (ffmpeg amix s mnoha větvemi z asplit končil předčasně), ffmpeg jen dekóduje a na konci
udělá limiter + loudnorm (-14 LUFS pro sociální sítě) a AAC.
python3 mix.py <audio_dir> <res_raw_dir> <out.m4a>
"""
import subprocess, sys
import numpy as np

A, R, OUT = sys.argv[1], sys.argv[2], sys.argv[3]
SR = 48000
END = 59.5


def load(path):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", path, "-ac", "2", "-ar", str(SR), "-f", "f32le", "-"],
                         capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.float32).reshape(-1, 2).copy()


def seg(x, a, b): return x[int(a * SR):int(b * SR)].copy()


def fade(x, fin=0.0, fout=0.0):
    n = len(x)
    if fin > 0: k = min(n, int(fin * SR)); x[:k] *= np.linspace(0, 1, k)[:, None]
    if fout > 0: k = min(n, int(fout * SR)); x[n - k:] *= np.linspace(1, 0, k)[:, None]
    return x


def lowpass(x, fc):
    """Jednoduchý 2× jednopólový lowpass (tlumené intro, „otevření“ hudby na dropu)."""
    a = np.exp(-2 * np.pi * fc / SR)
    for _ in range(2):
        y = np.empty_like(x); s = np.zeros(2, np.float32)
        for i in range(len(x)): s = (1 - a) * x[i] + a * s; y[i] = s
        x = y
    return x


def lowpass_fast(x, fc):
    from scipy.signal import butter, sosfilt
    sos = butter(4, fc, fs=SR, output="sos")
    return sosfilt(sos, x, axis=0).astype(np.float32)


TOT = int(END * SR)
vo_bus = np.zeros((TOT, 2), np.float32); mus = np.zeros((TOT, 2), np.float32); fx = np.zeros((TOT, 2), np.float32)


def put(bus, x, at, vol=1.0):
    i = int(at * SR); n = min(len(x), TOT - i)
    if n > 0: bus[i:i + n] += x[:n] * vol


vo = load(f"{A}/vo.mp3")
# (od, do) ve vo.mp3 → kdy ve videu
for a, b, at in ((0.0, 6.2, 0.75), (6.24, 7.95, 7.75), (7.96, 17.56, 10.15), (17.56, 21.80, 19.95), (21.82, 27.16, 24.5),
                 (27.16, 30.16, 30.35), (30.17, 40.45, 33.6), (40.46, 44.70, 46.0), (44.85, 48.10, 51.2)):
    put(vo_bus, fade(seg(vo, a, b), 0.01, 0.04), at, 2.4)

m = load(f"{A}/music.mp3")
try:
    intro = lowpass_fast(seg(m, 0, 9.6), 520)
except ImportError:
    intro = lowpass(seg(m, 0, 9.6), 520)
put(mus, fade(intro, 1.5, 0.05), 0.0, 0.55)
put(mus, fade(seg(m, 9.6, 44.6), 0.02, 0.08), 9.6, 0.6)
put(mus, fade(seg(m, 41.0, 58.0), 0.01, 1.5), 50.8, 0.65)

# ducking hudby pod hlasem: obálka hlasu, útok 30 ms, návrat 350 ms, −8 dB
env = np.abs(vo_bus).max(axis=1)
att, rel = np.exp(-1 / (0.03 * SR)), np.exp(-1 / (0.35 * SR))
e = np.zeros(TOT, np.float32); s = 0.0
step = 64
for i in range(0, TOT, step):
    v = env[i:i + step].max()
    s = (att if v > s else rel) ** step * s + (1 - (att if v > s else rel) ** step) * v
    e[i:i + step] = s
duck = 1 - np.clip(e / 0.03, 0, 1) * (1 - 10 ** (-8 / 20))
mus *= duck[:, None]

# tma (44,6–50,8 s): jeskynní hudba, dech, hrom na střihu, nádech Prastarého
put(fx, fade(seg(load(f"{R}/music_cave.ogg"), 0, 6.4), 0.4, 0.6), 44.6, 0.32)
put(fx, fade(seg(load(f"{R}/amb_breathing.ogg"), 0, 6.2), 0.2, 0.8), 44.6, 0.3)
put(fx, fade(seg(load(f"{R}/sfx_thunder.ogg"), 0, 3.0), 0.0, 1.0), 44.6, 0.6)
put(fx, load(f"{R}/sfx_ancient_breath.ogg"), 49.9, 0.45)
# efekty
put(fx, load(f"{R}/sfx_battle_start.ogg"), 30.25, 0.45)
put(fx, load(f"{R}/sfx_chime.ogg"), 41.25, 0.8)
stamp = load(f"{R}/sfx_stamp.ogg")
for t in (33.55, 34.8, 35.45, 36.15, 37.2, 38.95): put(fx, stamp, t, 0.3)
slide = load(f"{R}/sfx_paper_slide.ogg")
for t in (13.25, 16.5, 22.05): put(fx, slide, t, 0.25)

mix = vo_bus + mus + fx
mix[int((END - 1.2) * SR):] *= np.linspace(1, 0, TOT - int((END - 1.2) * SR))[:, None]
wav = OUT + ".f32"
mix.astype(np.float32).tofile(wav)
subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", wav,
                "-af", "alimiter=limit=0.9,loudnorm=I=-14:TP=-1.2:LRA=11", "-ar", str(SR), "-c:a", "aac", "-b:a", "192k", OUT], check=True)
import os; os.remove(wav)
print("ok", OUT)
