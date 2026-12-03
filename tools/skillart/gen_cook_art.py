"""
Vaření (docs/adr/0145) – generuje app/.../cooking/CookArt.kt z cook_art.py: koření 12 × 12 a ikonu dovednosti 16 × 16.
Spustit: python tools/skillart/gen_cook_art.py
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import cook_art as C
from gen_fruit_art import kotlin_grid

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "java", "cz", "uhk", "macroflow",
                   "pokemon", "cooking", "CookArt.kt")

grids = [kotlin_grid("SP_" + k, f()) for k, f in C.SPICES.items()] + [kotlin_grid("FLOUR", C.flour()), kotlin_grid("SKILL", C.skill_icon())]
src = """package cz.uhk.macroflow.pokemon.cooking

import cz.uhk.macroflow.pokemon.skills.Resource

// VYGENEROVÁNO: tools/skillart/gen_cook_art.py (kresba cook_art.py) – needitovat ručně.

/** Pixel art Vaření (docs/adr/0145): koření a mouka 12 × 12, ikona dovednosti 16 × 16. ARGB, obrys je v obrázku. */
object CookArt {
    private class Grid(val w: Int, val h: Int, val pal: LongArray, val rows: List<String>)

    private const val KEYS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"

    private fun decode(g: Grid): IntArray {
        val out = IntArray(g.w * g.h)
        g.rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> val i = KEYS.indexOf(ch); if (i >= 0) out[y * g.w + x] = g.pal[i].toInt() } }
        return out
    }

""" + "\n".join(grids) + """
    fun spice(s: Spice): IntArray = decode(when (s) {
""" + "".join(f"        Spice.{k} -> SP_{k}\n" for k in C.SPICES) + """    })

    fun resource(r: Resource): IntArray? = if (r == Resource.FLOUR) decode(FLOUR) else Spice.from(r)?.let { spice(it) }

    fun skillIcon(): IntArray = decode(SKILL)
}
"""
open(OUT, "w").write(src)
print("ok", OUT)
