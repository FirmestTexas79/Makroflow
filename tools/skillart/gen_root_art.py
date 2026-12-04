"""
Kořenářství (docs/adr/0147) – generuje app/.../skills/RootArt.kt z root_art.py: kořeny 12 × 12, rýče, Kořenářův set a nástroje světa 3
16 × 16, záhony kořenů na mapu 24 × 20 (3 stadia). Spustit: python tools/skillart/gen_root_art.py
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import root_art as A
from gen_fruit_art import kotlin_grid

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "java", "cz", "uhk", "macroflow",
                   "pokemon", "skills", "RootArt.kt")

grids = [kotlin_grid("RES_" + k, f()) for k, f in A.RESOURCE_ICONS.items()]
grids += [kotlin_grid(k, f()) for k, f in {**A.TOOLS, **A.SET_ICONS, **A.PATCHES, **A.DEEP_TOOLS, "SKILL_ICON": A.skill_icon}.items()]
src = """package cz.uhk.macroflow.pokemon.skills

// VYGENEROVÁNO: tools/skillart/gen_root_art.py (kresba root_art.py) – needitovat ručně.

/** Pixel art Kořenářství (docs/adr/0147): kořeny 12 × 12, rýče a Kořenářův set 16 × 16, záhony na mapu 24 × 20. ARGB, obrys je v obrázku. */
object RootArt {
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
        Resource.ROOT_HAIR -> decode(RES_HAIR)
        Resource.ROOT_GLOWTUBER -> decode(RES_TUBER)
        Resource.ROOT_SLEEPER -> decode(RES_SLEEPER)
        Resource.ROOT_HEARTSHOOT -> decode(RES_SHOOT)
        else -> null
    }

    fun gear(g: Gear): IntArray? = when (g) {
        Gear.OLD_SPADE -> decode(SPADE_OLD)
        Gear.COPPER_SPADE -> decode(SPADE_COPPER)
        Gear.SILVER_SPADE -> decode(SPADE_SILVER)
        Gear.GOLD_SPADE -> decode(SPADE_GOLD)
        Gear.ROOT_HOOD -> decode(RSET_HOOD)
        Gear.ROOT_APRON -> decode(RSET_APRON)
        Gear.ROOT_PANTS -> decode(RSET_PANTS)
        Gear.ROOT_BOOTS -> decode(RSET_BOOTS)
        // nástroje světa 3 (docs/adr/0148)
        Gear.DEEP_PICKAXE -> decode(DEEP_PICKAXE); Gear.DEEP_AXE -> decode(DEEP_AXE); Gear.DEEP_NET -> decode(DEEP_NET)
        Gear.DEEP_PICKER -> decode(DEEP_PICKER); Gear.DEEP_ROD -> decode(DEEP_ROD); Gear.DEEP_TROWEL -> decode(DEEP_TROWEL)
        Gear.DEEP_BRUSH -> decode(DEEP_BRUSH); Gear.DEEP_SICKLE -> decode(DEEP_SICKLE); Gear.DEEP_SPADE -> decode(DEEP_SPADE)
        else -> null
    }

    /** Záhon kořenů podle hlavního kořene místa a stadia (0 vykopáno, 1 roste, 2 zralé); null = není kořen. */
    fun patch(r: Resource, stage: Int): IntArray? = when (r) {
        Resource.ROOT_HAIR -> listOf(PATCH_HAIR_0, PATCH_HAIR_1, PATCH_HAIR_2)
        Resource.ROOT_GLOWTUBER -> listOf(PATCH_TUBER_0, PATCH_TUBER_1, PATCH_TUBER_2)
        Resource.ROOT_SLEEPER -> listOf(PATCH_SLEEPER_0, PATCH_SLEEPER_1, PATCH_SLEEPER_2)
        Resource.ROOT_HEARTSHOOT -> listOf(PATCH_SHOOT_0, PATCH_SHOOT_1, PATCH_SHOOT_2)
        else -> null
    }?.let { decode(it[stage.coerceIn(0, 2)]) }

    /** Rýč a světélkující hlíza – strom dovedností, deník, mapa zóny. */
    fun skillIcon(): IntArray = decode(SKILL_ICON)
}
"""
open(OUT, "w").write(src)
print("ok", OUT)
