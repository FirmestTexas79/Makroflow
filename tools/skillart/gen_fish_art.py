"""
Rybaření (region 2, docs/adr/0120) – generuje app/.../skills/FishArt.kt: ryby 12 × 12, pruty a Rybářský set 16 × 16.
Kresba v region2_gear.py (iconkit – objemové stínování). Spustit: python tools/skillart/gen_fish_art.py
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import region2_gear as G
from gen_fruit_art import kotlin_grid

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "java", "cz", "uhk", "macroflow",
                   "pokemon", "skills", "FishArt.kt")

grids = []
for k, f in G.FISH.items(): grids.append(kotlin_grid("FISH_" + k, f()))
for k, f in {**G.FISH_TOOLS, **G.FISHER_SET}.items(): grids.append(kotlin_grid(k, f()))
src = """package cz.uhk.macroflow.pokemon.skills

// VYGENEROVÁNO: tools/skillart/gen_fish_art.py (kresba region2_gear.py) – needitovat ručně.

/** Pixel art Rybaření (docs/adr/0120): ryby 12 × 12, pruty a Rybářský set 16 × 16. ARGB, obrys je součástí obrázku. */
object FishArt {
    private class Grid(val w: Int, val h: Int, val pal: LongArray, val rows: List<String>)

    private const val KEYS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"

    private fun decode(g: Grid): IntArray {
        val out = IntArray(g.w * g.h)
        g.rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> val i = KEYS.indexOf(ch); if (i >= 0) out[y * g.w + x] = g.pal[i].toInt() } }
        return out
    }

""" + "\n".join(grids) + """
    fun fish(r: Resource): IntArray? = when (r) {
        Resource.FISH_PERCH -> decode(FISH_PERCH)
        Resource.FISH_TROUT -> decode(FISH_TROUT)
        Resource.FISH_GRAYLING -> decode(FISH_GRAYLING)
        else -> null
    }

    fun gear(g: Gear): IntArray? = when (g) {
        Gear.OLD_ROD -> decode(ROD_OLD)
        Gear.COPPER_ROD -> decode(ROD_COPPER)
        Gear.SILVER_ROD -> decode(ROD_SILVER)
        Gear.GOLD_ROD -> decode(ROD_GOLD)
        Gear.FISHER_HAT -> decode(FSET_HAT)
        Gear.FISHER_VEST -> decode(FSET_VEST)
        Gear.FISHER_WADERS -> decode(FSET_WADERS)
        Gear.FISHER_BOOTS -> decode(FSET_BOOTS)
        else -> null
    }

    fun oldRod(): IntArray = decode(ROD_OLD)
    fun skillIcon(): IntArray = decode(ROD_COPPER)
}
"""
open(OUT, "w", encoding="utf-8").write(src)
print("ok", OUT)
