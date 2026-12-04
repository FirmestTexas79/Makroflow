"""
Těžba / Kácení / Hmyz v Hlubině – generuje app/.../skills/Gather3Art.kt z gather3_art.py (docs/adr/0149).
Spustit: python tools/skillart/gen_gather3_art.py
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gather3_art as G
import gather3_sets as S
from gen_fruit_art import kotlin_grid

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "java", "cz", "uhk", "macroflow",
                   "pokemon", "skills", "Gather3Art.kt")

grids = [kotlin_grid("RES_" + k, f()) for k, f in G.RESOURCES.items()]
grids += [kotlin_grid(k, f()) for k, f in {**G.VEINS, **G.TREES, **S.SET_ICONS}.items()]
RES = {"ORE_SILENT": "SILENT", "ORE_LUMENITE": "LUMENITE", "ORE_SAPCRYSTAL": "SAPCRYSTAL", "LOG_PALEBIRCH": "LOG_PALEBIRCH",
       "LOG_FOGFIR": "LOG_FOGFIR", "LOG_CROWN": "LOG_CROWN", "BUG_CRICKET": "BUG_CRICKET", "BUG_GLOWFLY": "BUG_GLOWFLY",
       "BUG_BLINDBEETLE": "BUG_BLINDBEETLE", "FISH_INKFISH": "FISH_INKFISH", "FISH_LUMENFIN": "FISH_LUMENFIN", "FISH_CROWNEEL": "FISH_CROWNEEL"}
SPOTS = {"SILENT_VEIN": "VEIN_SILENT", "LUMENITE_VEIN": "VEIN_LUMENITE", "SAP_VEIN": "VEIN_SAP"}
GEAR = {"DMINER_HAT": "DMSET_HAT", "DMINER_COAT": "DMSET_CHEST", "DMINER_PANTS": "DMSET_LEGS", "DMINER_BOOTS": "DMSET_BOOTS",
        "FOGLOG_HAT": "FLSET_HAT", "FOGLOG_COAT": "FLSET_CHEST", "FOGLOG_PANTS": "FLSET_LEGS", "FOGLOG_BOOTS": "FLSET_BOOTS",
        "GLOWBUG_HAT": "GBSET_HAT", "GLOWBUG_COAT": "GBSET_CHEST", "GLOWBUG_PANTS": "GBSET_LEGS", "GLOWBUG_BOOTS": "GBSET_BOOTS",
        "DFISH_HAT": "DFSET_HAT", "DFISH_COAT": "DFSET_CHEST", "DFISH_PANTS": "DFSET_LEGS", "DFISH_BOOTS": "DFSET_BOOTS"}
TREES = {"PALE_BIRCH": "TREE_PALEBIRCH", "FOG_FIR": "TREE_FOGFIR", "CROWN_BRANCH": "TREE_CROWNBRANCH"}
nl = "\n"
src = """package cz.uhk.macroflow.pokemon.skills

// VYGENEROVÁNO: tools/skillart/gen_gather3_art.py (kresba gather3_art.py) – needitovat ručně.

/** Pixel art Těžby, Kácení a hmyzu v Hlubině (docs/adr/0149): rudy, polena a hmyz 12 × 12, žíly 24 × 20 a stromy 24 × 32 na mapu, sady oblečení 16 × 16. ARGB, obrys je v obrázku. */
object Gather3Art {
    private class Grid(val w: Int, val h: Int, val pal: LongArray, val rows: List<String>)

    private const val KEYS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"

    private fun decode(g: Grid): IntArray {
        val out = IntArray(g.w * g.h)
        g.rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> val i = KEYS.indexOf(ch); if (i >= 0) out[y * g.w + x] = g.pal[i].toInt() } }
        return out
    }

""" + nl.join(grids) + """
    fun resource(r: Resource): IntArray? = when (r) {
""" + nl.join(f"        Resource.{k} -> decode(RES_{v})" for k, v in RES.items()) + """
        else -> null
    }

    /** Žíla v Ražbě Řádu (Gather2Art.VEIN_W × VEIN_H). */
    fun vein(spot: GatherSpot): IntArray? = when (spot) {
""" + nl.join(f"        GatherSpot.{k} -> decode({v})" for k, v in SPOTS.items()) + """
        else -> null
    }

    /** Strom v Hlubině (Gather2Art.TREE_W × TREE_H). */
    fun tree(spot: GatherSpot): IntArray? = when (spot) {
""" + nl.join(f"        GatherSpot.{k} -> decode({v})" for k, v in TREES.items()) + """
        else -> null
    }

    /** Sady Hlubiny 16 × 16 (docs/adr/0150, kresba gather3_sets.py). */
    fun gear(g: Gear): IntArray? = when (g) {
""" + nl.join(f"        Gear.{k} -> decode({v})" for k, v in GEAR.items()) + """
        else -> null
    }
}
"""
open(OUT, "w", encoding="utf-8").write(src)
print("zapsáno", OUT)
