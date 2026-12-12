"""
Postava hráče ze Sunnyside World (docs/adr/0051) – nahrazuje Reda.

Použití:  python tools/sprites/gen_hero.py [--hair "bowl hair"]
Vstup:    tools/sprites/sunnyside_human.aseprite (310 snímků 96×64, 34 animací)
Výstup:   app/src/main/assets/hero/<animace>_<směr>.png – vodorovný pás snímků FRAME_W × FRAME_H
          app/src/main/assets/hero/hero.json            – snímky, délky snímků (ms), rozměr, pata postavy

Směry: s, se, e, ne, n z Aseprite; sw, w, nw zrcadlením. Pohyb (idle, walk, run) má všech 8,
práce (axe = kácení, mining = těžba, casting = chytání hmyzu, doing, watering, dig) jen e/w.
Pozor na směry v souboru: boční chůze kouká doprava, práce doleva a tag „ne“ nahoru doleva.
Snímek se ořízne na 64 × 40 px kolem postavy (místo pro nástroje), pata je na řádku FOOT_Y.

Klobouky (docs/adr/0174): ke každému snímku se do hero.json uloží „head“ = [x, y] kotva klobouku (střed hlavy
a spodní řádek krempy) spočítaná z vrstvy vlasů, a pro animace s nástrojem vznikne tools_<animace>_<směr>.png
jen s vrstvou nástrojů – kreslí se přes klobouk (sekera nad hlavou, prut, síťka).
"""
import json, os, sys
from PIL import Image, ImageOps

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import ase_extract as A

ROOT = os.path.join(HERE, "..", "..")
OUT = os.path.join(ROOT, "app", "src", "main", "assets", "hero")
SRC = os.path.join(HERE, "sunnyside_human.aseprite")

CROP = (16, 0, 80, 40)          # x0, y0, x1, y1 v plátně 96 × 64 (postava má střed na x = 48)
FRAME_W, FRAME_H = CROP[2] - CROP[0], CROP[3] - CROP[1]
FOOT_Y = 38                      # poslední řádek chodidel (v ořezu)

# tag v Aseprite → (animace, směr); první „axe“ je pracovní šablona (jen hlavy), bere se druhý
MOVE = {"idle": "idle", "walk": "walk", "run": "run"}
# pozor: tag „ne“ v souboru ve skutečnosti kouká nahoru DOLEVA (je vidět levá tvář) → nw
DIRS = {"s": "s", "se": "se", "ne": "nw", "n": "n"}
# práce: (kolikátý tag toho jména, kam postava v souboru kouká, výřez snímků, výška snímku)
# Rybaření (reeling, caught) má vlasec a šplouchnutí pod nohama → vyšší snímek 64 px.
# „hammer“ = jen úder kladivem z tagu „hamering“ (snímky 15–21, náraz na 4. snímku) – docs/adr/0054.
ACTIONS = {
    "axe": (2, "w", None, FRAME_H), "mining": (1, "w", None, FRAME_H), "casting": (1, "w", None, FRAME_H),
    "doing": (1, "w", None, FRAME_H), "dig": (1, "w", None, FRAME_H),
    "watering": (1, "e", None, FRAME_H),
    "reeling": (1, "e", None, 64), "caught": (1, "e", None, 64),
    "hammer": (1, "e", (15, 21), FRAME_H),
}
TAG_FOR = {"hammer": "hamering"}
MIRROR = {"se": "sw", "e": "w", "nw": "ne", "w": "e"}
# jednorázové animace čelem k hráči (smrt, skok při teleportu, zásah) – jen směr „s“ (docs/adr/0052)
ONCE = {"death": 1, "jump": 1, "hurt": 1}


def layer_image(ase, fi, pred):
    """Jen vybrané vrstvy snímku (pred(index vrstvy) → bool), v plátně 96 × 64."""
    out = Image.new("RGBA", (ase["W"], ase["H"]))
    for c in sorted(ase["frames"][fi]["cels"], key=lambda c: c["layer"]):
        L = ase["layers"][c["layer"]]
        if L["type"] == 0 and pred(c["layer"]) and A.layer_visible(ase, c["layer"]):
            out.alpha_composite(A.cel_image(ase, c, fi), (c["x"], c["y"])) if c["x"] >= 0 and c["y"] >= 0 else out.paste(A.cel_image(ase, c, fi), (c["x"], c["y"]))
    return out


def head_anchor(ase, fi, hair_layers):
    """Kotva klobouku v ořezu: x = střed vlasů, y = první řádek široký aspoň 7 px (pod chocholkou) + 4."""
    hair = layer_image(ase, fi, lambda li: li in hair_layers).crop(CROP)
    bb = hair.getbbox()
    if not bb:
        return None
    al = hair.split()[3].load()
    top = next((y for y in range(bb[1], bb[3]) if sum(1 for x in range(hair.width) if al[x, y]) >= 7), bb[1])
    return [(bb[0] + bb[2] - 1) // 2, top + 4]


def main(hair=None):
    ase = A.parse(SRC)
    ase["hair"] = hair.lower() if hair else None
    names = [l["name"].strip().lower() for l in ase["layers"]]
    hair_layers = {i for i, n in enumerate(names) if n.endswith(" hair") and A.layer_visible(ase, i)}
    tools_from = names.index("tools")
    frames = {}
    def render(i, h=FRAME_H):
        if (i, h) not in frames: frames[(i, h)] = A.render_frame(ase, i).crop((CROP[0], CROP[1], CROP[2], CROP[1] + h))
        return frames[(i, h)]

    seen = {}
    wanted = []                                         # (animace, směr, [snímky], [ms])
    for t in ase["tags"]:
        name = t["name"].strip().lower()
        seen[name] = seen.get(name, 0) + 1
        idx = list(range(t["start"], t["end"] + 1))
        durs = [ase["frames"][i]["duration"] for i in idx]
        if "-" in name:
            base, d = name.split("-", 1)
            if base in MOVE and d in DIRS: wanted.append((MOVE[base], DIRS[d], idx, durs, FRAME_H))
        elif name in MOVE:
            wanted.append((MOVE[name], "e", idx, durs, FRAME_H))     # boční pohled = doprava
        elif name in ONCE and seen[name] == ONCE[name]:
            wanted.append((name, "s", idx, durs, FRAME_H))           # nakreslené zepředu, bez zrcadlení
        else:
            for act, (nth, base, sub, h) in ACTIONS.items():
                if TAG_FOR.get(act, act) == name and seen[name] == nth:
                    ii, dd = (idx, durs) if sub is None else (idx[sub[0]:sub[1] + 1], durs[sub[0]:sub[1] + 1])
                    wanted.append((act, base, ii, dd, h))

    os.makedirs(OUT, exist_ok=True)
    index = dict(frameW=FRAME_W, frameH=FRAME_H, footY=FOOT_Y, anims={})
    for anim, d, idx, durs, fh in wanted:
        imgs = [render(i, fh) for i in idx]
        heads = [head_anchor(ase, i, hair_layers) for i in idx]
        tools = [layer_image(ase, i, lambda li: li >= tools_from).crop((CROP[0], CROP[1], CROP[2], CROP[1] + fh)) for i in idx]
        # vrstva nástrojů se ukládá jen tam, kde zasahuje nad krempu (jinak klobouk nikdy nepřekryje)
        has_tools = any(t.getbbox() and h and t.getbbox()[1] <= h[1] for t, h in zip(tools, heads))
        for dd, flip in ((d, False), (MIRROR.get(d), True)):
            if dd is None: continue
            key = f"{anim}_{dd}"
            for name, ims in ((key, imgs),) + (((f"tools_{key}", tools),) if has_tools else ()):
                strip = Image.new("RGBA", (FRAME_W * len(ims), fh))
                for k, im in enumerate(ims):
                    strip.paste(ImageOps.mirror(im) if flip else im, (k * FRAME_W, 0))
                strip.save(os.path.join(OUT, name + ".png"), optimize=True)
            head = [None if h is None else ([FRAME_W - 1 - h[0], h[1]] if flip else h) for h in heads]
            index["anims"][key] = dict(frames=len(imgs), durations=durs, head=head, **({"tools": True} if has_tools else {}),
                                       **({"h": fh} if fh != FRAME_H else {}))
    json.dump(index, open(os.path.join(OUT, "hero.json"), "w"), indent=1)
    print(f"{len(index['anims'])} pásů do {OUT}")
    for k in sorted(index["anims"]): print(" ", k, index["anims"][k]["frames"])


if __name__ == "__main__":
    args = sys.argv[1:]
    main(args[args.index("--hair") + 1] if "--hair" in args else None)
