"""
Mapa „Zóna 2“ (Akt II) do deníku – stejný generátor jako zóna 1 (gen_zone.py), jen jiné rozvržení.
Použití:  python tools/mapgen/gen_zone2.py [--preview out.png]
Výstup:   app/src/main/assets/zone2/<BIOME>.png, bg.png, zone2.json
Kolem lokací není moře, ale popelavá pustina (stejný algoritmus pobřeží, jiné barvy).
Město Ozvěna leží pod plání (vstup severní branou), Mlžné jezero pod městem (schody od výtahu),
Bludná bažina vpravo od jezera (Merrinova loďka).
"""
import os, sys
import gen_zone as Z

Z.OUT = os.path.join(Z.ASSETS, "zone2")
Z.ZONE_JSON = "zone2.json"
Z.ZONE_TITLE = "zóna 2"
Z.W, Z.H = 900 + 2 * Z.MX, 1880 + 2 * Z.MY
Z.LOC = {
    "QUIET_ORCHARD": dict(img="quiet_orchard", outdoor=False, x=40, y=230, h=420),
    "ASH_PLAIN":     dict(img="ash_plain",     outdoor=False, x=330, y=40, h=720),
    "ECHO_CANYON":   dict(img="echo_canyon",   outdoor=False, x=640, y=200, h=520),
    "OZVENA":        dict(img="ozvena",        outdoor=False, x=300, y=800, h=520),
    "MISTY_LAKE":    dict(img="misty_lake",    outdoor=False, x=420, y=1380, h=380),
    "SAND_TOMB":     dict(img="sand_tomb",     outdoor=False, x=640, y=800, h=520),
    "SWAMP":         dict(img="swamp",         outdoor=False, x=690, y=1420, h=360),
}
Z.NODES = {
    ("ASH_PLAIN", "k_sadu"): (10, 192), ("ASH_PLAIN", "ke_kanonu"): (150, 192),
    ("QUIET_ORCHARD", "vstup_ze_plane"): (152, 80), ("ECHO_CANYON", "vstup_z_plane"): (6, 58),
    ("ASH_PLAIN", "brana_mesta"): (80, 432), ("OZVENA", "vstup_z_plane"): (192, 108),
    ("OZVENA", "k_jezeru"): (226, 602), ("MISTY_LAKE", "vstup_ze_schodu"): (80, 40),
    ("ECHO_CANYON", "ke_hrobce"): (104, 378), ("SAND_TOMB", "vstup_ze_sterbiny"): (160, 40),
    ("MISTY_LAKE", "lodka"): (105, 206), ("SWAMP", "vstup_z_lodky"): (36, 34),
}
Z.LINKS = [
    (("ASH_PLAIN", "k_sadu", "w"), ("QUIET_ORCHARD", "vstup_ze_plane", "e"), False),
    (("ASH_PLAIN", "ke_kanonu", "e"), ("ECHO_CANYON", "vstup_z_plane", "w"), False),
    (("ASH_PLAIN", "brana_mesta", "s"), ("OZVENA", "vstup_z_plane", "n"), False),
    (("OZVENA", "k_jezeru", "s"), ("MISTY_LAKE", "vstup_ze_schodu", "n"), False),
    (("ECHO_CANYON", "ke_hrobce", "s"), ("SAND_TOMB", "vstup_ze_sterbiny", "n"), False),
    (("MISTY_LAKE", "lodka", "e"), ("SWAMP", "vstup_z_lodky", "w"), False),
]
Z.LABEL = {"ASH_PLAIN": (470, 30), "QUIET_ORCHARD": (150, 214), "ECHO_CANYON": (760, 184), "OZVENA": (160, 1000), "MISTY_LAKE": (240, 1540), "SAND_TOMB": (770, 1350), "SWAMP": (780, 1810)}
Z.TITLE = (300, 1850)
Z.TEX = {}
Z.TEX_GAIN = {}
Z.NPC = {}
Z.HEADS = {}
Z.SECRET_BG = set()
Z.NAMES = {"ASH_PLAIN": "Popelavá pláň", "QUIET_ORCHARD": "Ztichlý sad", "ECHO_CANYON": "Ozvěnový kaňon", "OZVENA": "Ozvěna", "MISTY_LAKE": "Mlžné jezero", "SAND_TOMB": "Písečná hrobka", "SWAMP": "Bludná bažina"}
# popelavá pustina místo moře
Z.SEA = (58, 54, 60); Z.SEA_LIGHT = (84, 80, 88); Z.FOAM = (150, 146, 150)
Z.SAND = (168, 158, 138); Z.SAND_DARK = (128, 120, 102)

if __name__ == "__main__":
    a = sys.argv[1:]
    Z.main(a[a.index("--preview") + 1] if "--preview" in a else None)
