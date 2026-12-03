"""
Těžba / Kácení / Hmyz v regionu 2 – generuje app/.../skills/Gather2Art.kt z gather2_art.py.
Spustit: python tools/skillart/gen_gather2_art.py
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gather2_art as G
from gen_fruit_art import kotlin_grid

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "java", "cz", "uhk", "macroflow",
                   "pokemon", "skills", "Gather2Art.kt")

grids = []
for k, f in G.RESOURCES.items(): grids.append(kotlin_grid("RES_" + k, f()))
for k, f in {**G.VEINS, **G.TOOLS}.items(): grids.append(kotlin_grid(k, f()))
src = """package cz.uhk.macroflow.pokemon.skills

// VYGENEROVÁNO: tools/skillart/gen_gather2_art.py (kresba gather2_art.py) – needitovat ručně.

/** Pixel art Těžby v Rudné štole (docs/adr/0146): rudy 12 × 12, žíly na mapu 24 × 20, krumpáč 16 × 16. ARGB, obrys je v obrázku. */
object Gather2Art {
    private class Grid(val w: Int, val h: Int, val pal: LongArray, val rows: List<String>)

    private const val KEYS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"

    private fun decode(g: Grid): IntArray {
        val out = IntArray(g.w * g.h)
        g.rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> val i = KEYS.indexOf(ch); if (i >= 0) out[y * g.w + x] = g.pal[i].toInt() } }
        return out
    }

""" + "\n".join(grids) + """
    const val VEIN_W = 24
    const val VEIN_H = 20

    fun resource(r: Resource): IntArray? = when (r) {
        Resource.ORE_COBALT -> decode(RES_COBALT)
        Resource.ORE_OBSIDIAN -> decode(RES_OBSIDIAN)
        Resource.ORE_STAR -> decode(RES_STAR)
        else -> null
    }

    fun vein(spot: GatherSpot): IntArray? = when (spot) {
        GatherSpot.COBALT -> decode(VEIN_COBALT)
        GatherSpot.OBSIDIAN -> decode(VEIN_OBSIDIAN)
        GatherSpot.STAR -> decode(VEIN_STAR)
        else -> null
    }

    fun tool(g: Gear): IntArray? = when (g) {
        Gear.OBSIDIAN_PICKAXE -> decode(PICKAXE_OBSIDIAN)
        else -> null
    }
}
"""
with open(OUT, "w") as f: f.write(src)
print("ok", OUT)
