"""
Bylinkářství (docs/adr/0144) – generuje app/.../skills/HerbArt.kt z herb_art.py: byliny 12 × 12, srpy a Bylinkářův set
16 × 16, trsy na mapu 24 × 20 (3 stadia). Spustit: python tools/skillart/gen_herb_art.py
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import herb_art as H
from gen_fruit_art import kotlin_grid

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "java", "cz", "uhk", "macroflow",
                   "pokemon", "skills", "HerbArt.kt")

grids = []
for k, f in H.RESOURCES.items(): grids.append(kotlin_grid("RES_" + k, f()))
for k, f in {**H.TOOLS, **H.HERB_SET, **H.PATCHES}.items(): grids.append(kotlin_grid(k, f()))
src = """package cz.uhk.macroflow.pokemon.skills

// VYGENEROVÁNO: tools/skillart/gen_herb_art.py (kresba herb_art.py) – needitovat ručně.

/** Pixel art Bylinkářství (docs/adr/0144): byliny 12 × 12, srpy a Bylinkářův set 16 × 16, trsy na mapu 24 × 20. ARGB, obrys je v obrázku. */
object HerbArt {
    private class Grid(val w: Int, val h: Int, val pal: LongArray, val rows: List<String>)

    private const val KEYS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"

    private fun decode(g: Grid): IntArray {
        val out = IntArray(g.w * g.h)
        g.rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> val i = KEYS.indexOf(ch); if (i >= 0) out[y * g.w + x] = g.pal[i].toInt() } }
        return out
    }

""" + "\n".join(grids) + """
    const val PATCH_W = 24
    const val PATCH_H = 20

    fun resource(r: Resource): IntArray? = when (r) {
        Resource.HERB_PEATMOSS -> decode(RES_PEATMOSS)
        Resource.HERB_MARIGOLD -> decode(RES_MARIGOLD)
        Resource.HERB_GLOWCAP -> decode(RES_GLOWCAP)
        Resource.HERB_WISPBLOOM -> decode(RES_WISPBLOOM)
        else -> null
    }

    fun gear(g: Gear): IntArray? = when (g) {
        Gear.OLD_SICKLE -> decode(SICKLE_OLD)
        Gear.COPPER_SICKLE -> decode(SICKLE_COPPER)
        Gear.SILVER_SICKLE -> decode(SICKLE_SILVER)
        Gear.GOLD_SICKLE -> decode(SICKLE_GOLD)
        Gear.HERB_HAT -> decode(HSET_HAT)
        Gear.HERB_COAT -> decode(HSET_COAT)
        Gear.HERB_PANTS -> decode(HSET_PANTS)
        Gear.HERB_BOOTS -> decode(HSET_BOOTS)
        else -> null
    }

    /** Trs na mapě podle hlavní byliny místa a stadia (0 posečeno, 1 roste, 2 zralé). */
    fun patch(r: Resource, stage: Int): IntArray = decode(when (r) {
        Resource.HERB_MARIGOLD -> listOf(PATCH_MARIGOLD_0, PATCH_MARIGOLD_1, PATCH_MARIGOLD_2)
        Resource.HERB_GLOWCAP -> listOf(PATCH_GLOWCAP_0, PATCH_GLOWCAP_1, PATCH_GLOWCAP_2)
        Resource.HERB_WISPBLOOM -> listOf(PATCH_WISPBLOOM_0, PATCH_WISPBLOOM_1, PATCH_WISPBLOOM_2)
        else -> listOf(PATCH_PEATMOSS_0, PATCH_PEATMOSS_1, PATCH_PEATMOSS_2)
    }[stage.coerceIn(0, 2)])

    fun oldSickle(): IntArray = decode(SICKLE_OLD)
    fun skillIcon(): IntArray = decode(SICKLE_COPPER)
}
"""
open(OUT, "w").write(src)
print("ok", OUT)
