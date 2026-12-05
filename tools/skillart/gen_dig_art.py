"""
Archeologie (region 2, docs/adr/0123) – generuje app/.../skills/DigArt.kt: suroviny z hrobky 12 × 12, lopatky, štětce
Archeologův set a Set poutníka časem 16 × 16 (dig_art.py) a 55 nálezů 24 × 24 (dig_finds.py). Spustit: python tools/skillart/gen_dig_art.py
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import dig_art as D
import dig_finds as F
from gen_fruit_art import kotlin_grid

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "java", "cz", "uhk", "macroflow",
                   "pokemon", "skills", "DigArt.kt")

grids = []
for k, f in D.RESOURCES.items(): grids.append(kotlin_grid("RES_" + k, f()))
for k, f in {**D.TOOLS, **D.ARCH_SET}.items(): grids.append(kotlin_grid(k, f()))
for k, f in F.FINDS.items():
    img = f()
    n = len({tuple(img[y, x, :3]) for y in range(img.shape[0]) for x in range(img.shape[1]) if img[y, x, 3]})
    assert n <= 62, (k, n)
    grids.append(kotlin_grid("FIND_" + k, img))
grids.append(kotlin_grid("FIND_MYSTERY", F.mystery()))
finds = "\n".join(f"        Artifact.{k} -> FIND_{k}" for k in F.FINDS)
src = """package cz.uhk.macroflow.pokemon.skills

// VYGENEROVÁNO: tools/skillart/gen_dig_art.py (kresba dig_art.py a dig_finds.py) – needitovat ručně.

/** Pixel art Archeologie (docs/adr/0123): suroviny 12 × 12, nástroje a set 16 × 16, nálezy 24 × 24. ARGB, obrys je v obrázku. */
object DigArt {
    private class Grid(val w: Int, val h: Int, val pal: LongArray, val rows: List<String>)

    private const val KEYS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"

    private fun decode(g: Grid): IntArray {
        val out = IntArray(g.w * g.h)
        g.rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> val i = KEYS.indexOf(ch); if (i >= 0) out[y * g.w + x] = g.pal[i].toInt() } }
        return out
    }

""" + "\n".join(grids) + """
    const val FIND_SIZE = 24

    fun resource(r: Resource): IntArray? = when (r) {
        Resource.DIG_SHARD -> decode(RES_SHARD)
        Resource.DIG_BONE -> decode(RES_BONE)
        Resource.DIG_VERTEBRA -> decode(RES_VERTEBRA)
        Resource.DIG_AMBER -> decode(RES_AMBER)
        Resource.DIG_COIN -> decode(RES_COIN)
        Resource.DIG_CLAY -> decode(RES_CLAY)
        Resource.DIG_SEAL -> decode(RES_SEAL)
        Resource.DIG_STARGLASS -> decode(RES_STARGLASS)
        else -> null
    }

    fun gear(g: Gear): IntArray? = when (g) {
        Gear.OLD_TROWEL -> decode(TROWEL_OLD)
        Gear.COPPER_TROWEL -> decode(TROWEL_COPPER)
        Gear.SILVER_TROWEL -> decode(TROWEL_SILVER)
        Gear.GOLD_TROWEL -> decode(TROWEL_GOLD)
        Gear.OLD_BRUSH -> decode(BRUSH_OLD)
        Gear.COPPER_BRUSH -> decode(BRUSH_COPPER)
        Gear.SILVER_BRUSH -> decode(BRUSH_SILVER)
        Gear.GOLD_BRUSH -> decode(BRUSH_GOLD)
        Gear.ARCH_HAT -> decode(ASET_HAT)
        Gear.ARCH_SHIRT -> decode(ASET_SHIRT)
        Gear.ARCH_PANTS -> decode(ASET_PANTS)
        Gear.ARCH_BOOTS -> decode(ASET_BOOTS)
        Gear.TIME_HAT -> decode(TSET_HAT)
        Gear.TIME_CLOAK -> decode(TSET_CLOAK)
        Gear.TIME_PANTS -> decode(TSET_PANTS)
        Gear.TIME_SANDALS -> decode(TSET_SANDALS)
        else -> null
    }

    private val cache = HashMap<Artifact, IntArray>()

    /** Ikona nálezu 24 × 24. */
    fun find(a: Artifact): IntArray = cache.getOrPut(a) { decode(when (a) {
""" + finds + """
    }) }

    /** Nevykopaný nález se zlatým otazníkem – vzácnost se ukáže až po vykopání (docs/adr/0142). */
    fun mystery(): IntArray = decode(FIND_MYSTERY)
    fun oldTrowel(): IntArray = decode(TROWEL_OLD)
    fun oldBrush(): IntArray = decode(BRUSH_OLD)
    fun skillIcon(): IntArray = decode(TROWEL_COPPER)
}
"""
open(OUT, "w", encoding="utf-8").write(src)
print("ok", OUT)
