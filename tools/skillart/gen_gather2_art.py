"""
Těžba / Kácení / Hmyz v regionu 2 – generuje app/.../skills/Gather2Art.kt z gather2_art.py.
Spustit: python tools/skillart/gen_gather2_art.py
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gather2_art as G
import gather2_sets as S
from gen_fruit_art import kotlin_grid

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "java", "cz", "uhk", "macroflow",
                   "pokemon", "skills", "Gather2Art.kt")

grids = []
for k, f in G.RESOURCES.items(): grids.append(kotlin_grid("RES_" + k, f()))
for k, f in {**G.VEINS, **G.TREES, **G.TOOLS, **S.SET_ICONS}.items(): grids.append(kotlin_grid(k, f()))
src = """package cz.uhk.macroflow.pokemon.skills

// VYGENEROVÁNO: tools/skillart/gen_gather2_art.py (kresba gather2_art.py) – needitovat ručně.

/** Pixel art Těžby, Kácení a hmyzu v regionu 2 (docs/adr/0146): rudy a polena 12 × 12, žíly 24 × 20 a stromy 24 × 32 na mapu, nástroje a sady oblečení 16 × 16. ARGB, obrys je v obrázku. */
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
    const val TREE_W = 24
    const val TREE_H = 32

    fun resource(r: Resource): IntArray? = when (r) {
        Resource.ORE_COBALT -> decode(RES_COBALT)
        Resource.ORE_OBSIDIAN -> decode(RES_OBSIDIAN)
        Resource.ORE_STAR -> decode(RES_STAR)
        Resource.LOG_ASH -> decode(RES_LOG_ASH)
        Resource.LOG_CYPRESS -> decode(RES_LOG_CYPRESS)
        Resource.LOG_DRAGON -> decode(RES_LOG_DRAGON)
        else -> null
    }

    fun vein(spot: GatherSpot): IntArray? = when (spot) {
        GatherSpot.COBALT -> decode(VEIN_COBALT)
        GatherSpot.OBSIDIAN -> decode(VEIN_OBSIDIAN)
        GatherSpot.STAR -> decode(VEIN_STAR)
        else -> null
    }

    fun tree(spot: GatherSpot): IntArray? = when (spot) {
        GatherSpot.ASH_TREE -> decode(TREE_ASH)
        GatherSpot.CYPRESS -> decode(TREE_CYPRESS)
        GatherSpot.DRAGON_TREE -> decode(TREE_DRAGON)
        else -> null
    }

    fun tool(g: Gear): IntArray? = when (g) {
        Gear.OBSIDIAN_PICKAXE -> decode(PICKAXE_OBSIDIAN)
        Gear.OBSIDIAN_AXE -> decode(AXE_OBSIDIAN)
        Gear.COBALT_NET -> decode(NET_COBALT)
        Gear.MINER_HAT -> decode(MSET_HAT); Gear.MINER_CHEST -> decode(MSET_CHEST)
        Gear.MINER_LEGS -> decode(MSET_LEGS); Gear.MINER_BOOTS -> decode(MSET_BOOTS)
        Gear.LUMBER_HAT -> decode(LSET_HAT); Gear.LUMBER_CHEST -> decode(LSET_CHEST)
        Gear.LUMBER_LEGS -> decode(LSET_LEGS); Gear.LUMBER_BOOTS -> decode(LSET_BOOTS)
        Gear.BUG_HAT -> decode(BSET_HAT); Gear.BUG_CHEST -> decode(BSET_CHEST)
        Gear.BUG_LEGS -> decode(BSET_LEGS); Gear.BUG_BOOTS -> decode(BSET_BOOTS)
        else -> null
    }
}
"""
with open(OUT, "w") as f: f.write(src)
print("ok", OUT)
