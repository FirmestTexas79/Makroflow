"""
Vaření (docs/adr/0145) – generuje app/.../cooking/CookArt.kt z cook_art.py: koření 12 × 12 a ikonu dovednosti 16 × 16.
Spustit: python tools/skillart/gen_cook_art.py
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import cook_art as C
import dish_art as D
from gen_fruit_art import kotlin_grid

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "java", "cz", "uhk", "macroflow",
                   "pokemon", "cooking", "CookArt.kt")

grids = [kotlin_grid("SP_" + k, f()) for k, f in C.SPICES.items()] + [kotlin_grid("FLOUR", C.flour()), kotlin_grid("SKILL", C.skill_icon())] + \
    [kotlin_grid("DI_" + k, f()) for k, f in D.DISHES.items()] + \
    [kotlin_grid("DM_" + k, D.mini(f())) for k, f in D.DISHES.items()] + \
    [kotlin_grid(f"PL_{m}_{d}", D.plate_big(D.PLATE_MATS[m], d)) for m in range(6) for d in range(5)] + \
    [kotlin_grid(f"PM_{m}", D.plate_mini(D.PLATE_MATS[m])) for m in range(6)]
src = """package cz.uhk.macroflow.pokemon.cooking

import cz.uhk.macroflow.pokemon.skills.Resource

// VYGENEROVÁNO: tools/skillart/gen_cook_art.py (kresba cook_art.py) – needitovat ručně.

/** Pixel art Vaření (docs/adr/0145): koření, mouka a 34 jídel 12 × 12, ikona dovednosti 16 × 16. ARGB, obrys je v obrázku. */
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

    fun dish(d: Dish): IntArray = decode(when (d) {
""" + "".join(f"        Dish.{k} -> DI_{k}\n" for k in D.DISHES) + """    })

    private fun dishMiniGrid(d: Dish): Grid = when (d) {
""" + "".join(f"        Dish.{k} -> DM_{k}\n" for k in D.DISHES) + """    }

    private val PLATES = listOf(""" + ", ".join(f"PL_{m}_{d}" for m in range(6) for d in range(5)) + """)
    private val PLATE_MINIS = listOf(""" + ", ".join(f"PM_{m}" for m in range(6)) + """)

    /** Podtácek podle ranku: materiál (rank-1)/5 (hliněný → ametystový), zdobení (rank-1)%5. 20 × 12. */
    fun plate(rank: Int): IntArray = decode(PLATES[(rank.coerceIn(1, 30) - 1)])
    const val PLATE_W = 20
    const val PLATE_H = 12

    /** Jídlo na podtácku do panelu Stůl: 20 × 18 (talíř dole, jídlo 12 × 12 na něm). */
    const val SERVED_W = 20
    const val SERVED_H = 18
    fun served(d: Dish, rank: Int): IntArray {
        val out = IntArray(SERVED_W * SERVED_H)
        blit(out, SERVED_W, plate(rank), PLATE_W, PLATE_H, 0, 6)
        blit(out, SERVED_W, dish(d), 12, 12, 4, 0)
        return out
    }

    /** Neobjevené jídlo na hliněném podtácku jako tmavý stín (obrys zůstane, výplň tmavá). */
    fun shadowServed(d: Dish): IntArray {
        val sil = dish(d).map { c -> if (c ushr 24 == 0) 0 else if (c == OUTLINE) c else SHADOW }.toIntArray()
        return IntArray(SERVED_W * SERVED_H).also { blit(it, SERVED_W, plate(1), PLATE_W, PLATE_H, 0, 6); blit(it, SERVED_W, sil, 12, 12, 4, 0) }
    }
    private val OUTLINE = 0xFF1A101E.toInt()
    private val SHADOW = 0xFF3A2C34.toInt()

    /** Prázdný podtácek (neobjevené jídlo). */
    fun emptyPlate(): IntArray = IntArray(SERVED_W * SERVED_H).also { blit(it, SERVED_W, plate(1), PLATE_W, PLATE_H, 0, 6) }

    /** Malé jídlo na podtácku pro stůl na mapě: 8 × 10. */
    const val MINI_W = 8
    const val MINI_H = 10
    fun tableMini(d: Dish, rank: Int): IntArray {
        val out = IntArray(MINI_W * MINI_H)
        blit(out, MINI_W, decode(PLATE_MINIS[(rank.coerceIn(1, 30) - 1) / 5]), 7, 4, 0, 6)
        blit(out, MINI_W, decode(dishMiniGrid(d)), 8, 8, 0, 0)
        return out
    }

    private fun blit(dst: IntArray, dw: Int, src: IntArray, sw: Int, sh: Int, ox: Int, oy: Int) {
        for (y in 0 until sh) for (x in 0 until sw) {
            val c = src[y * sw + x]
            if (c ushr 24 != 0) { val X = ox + x; val Y = oy + y; if (X in 0 until dw && Y >= 0 && Y * dw + X < dst.size) dst[Y * dw + X] = c }
        }
    }

    fun resource(r: Resource): IntArray? = if (r == Resource.FLOUR) decode(FLOUR) else Spice.from(r)?.let { spice(it) }

    fun skillIcon(): IntArray = decode(SKILL)
}
"""
open(OUT, "w").write(src)
print("ok", OUT)
