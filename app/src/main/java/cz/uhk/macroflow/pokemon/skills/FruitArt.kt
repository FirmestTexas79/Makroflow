package cz.uhk.macroflow.pokemon.skills

// VYGENEROVÁNO: tools/skillart/gen_fruit_art.py – needitovat ručně, upravit generátor a spustit znovu.

/**
 * Pixel art Sadařství (region 2): ovoce 12 × 12, ikona dovednosti a česáky 16 × 16, Sadařův set 16 × 16
 * a malé ovoce na stromy v sadu (6 × 7, čtyři stadia růstu). ARGB, 0 = průhledné; obrys jako u ostatních ikon.
 */
object FruitArt {
    private class Grid(val w: Int, val h: Int, val pal: LongArray, val rows: List<String>)

    private const val KEYS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"

    private fun decode(g: Grid, outline: Boolean = true): IntArray {
        val p = SkillArt.Px(g.w, g.h)
        g.rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> val i = KEYS.indexOf(ch); if (i >= 0) p[x, y] = g.pal[i].toInt() } }
        if (outline) p.outline(SkillArt.OUTLINE)
        return p.data
    }

    private val APPLE = Grid(12, 12, longArrayOf(0xFF4EA43A, 0xFF2E7A2A, 0xFF3E2612, 0xFF8AD05A, 0xFF6A4422, 0xFFFFD6C0, 0xFFF87E5C, 0xFF5A0E16, 0xFFC8262C, 0xFF961622, 0xFFE8483A, 0xFFDC3032, 0xFFAA2028),
        listOf(
            "............",
            ".........01.",
            ".......203..",
            "......4.1...",
            "...56789....",
            "..66aa897...",
            "..aab8c997..",
            "..a8b9c997..",
            "..98c9c97...",
            "...799977...",
            "....777.....",
            "............"))

    private val PEAR = Grid(12, 12, longArrayOf(0xFF2E7A2A, 0xFF3E2612, 0xFF8AD05A, 0xFF4EA43A, 0xFF6A4422, 0xFFECF28E, 0xFFA8C02C, 0xFF4A5810, 0xFF7A921A, 0xFF9A7A22, 0xFFFFFCDA, 0xFFD0DE52, 0xFFD86A30),
        listOf(
            "............",
            "....0..1....",
            "....234.....",
            "....567.....",
            "....687.....",
            "...888987...",
            "..5ab6689...",
            "..b566887...",
            "..8c68897...",
            "...cc9877...",
            "....777.....",
            "............"))

    private val ORANGE = Grid(12, 12, longArrayOf(0xFF4EA43A, 0xFF2E7A2A, 0xFF8AD05A, 0xFFFFC466, 0xFF6A4422, 0xFF1E5A1E, 0xFFFFECC4, 0xFF7A3006, 0xFFFA9C2C, 0xFFE67614, 0xFFBA520C, 0xFF601600, 0xFFCC5C00),
        listOf(
            "............",
            ".......001..",
            "......102...",
            "....345.....",
            "...637897...",
            "..33889ab...",
            "..8889caa7..",
            "..89c9aaa7..",
            "..99aaaa7...",
            "..77aaaa7...",
            "....777b....",
            "............"))

    private val BANANA = Grid(12, 12, longArrayOf(0xFF6A4422, 0xFF3E2612, 0xFFFFF08E, 0xFFF6DA48, 0xFFB88C16, 0xFFE2BA22, 0xFFFFFCDC, 0xFF8A601A, 0xFF7A5A0E),
        listOf(
            "............",
            "..........0.",
            ".........01.",
            "........231.",
            "........234.",
            ".......2254.",
            "......22354.",
            "....6223554.",
            "..66227544..",
            ".122355448..",
            ".1444888....",
            "............"))

    private val SKILL = Grid(16, 16, longArrayOf(0xFF4EA43A, 0xFF2E7A2A, 0xFF3E2612, 0xFF8AD05A, 0xFF6A4422, 0xFFFFD6C0, 0xFFF87E5C, 0xFFE8483A, 0xFF5A0E16, 0xFFC8262C, 0xFF961622, 0xFFFC5240, 0xFFDC3032, 0xFFAA2028),
        listOf(
            "................",
            "................",
            "..........01....",
            "........203.....",
            ".......4.1......",
            "....567879a.....",
            "...6677799a8....",
            "...67b79c9a8....",
            "..777b99caaa8...",
            "..777c99daaa8...",
            "..999caadaaa8...",
            "...99daadaa8....",
            "...8aaaaaaa8....",
            "....888a888.....",
            ".......8........",
            "................"))

    private val PICKER_OLD = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFF5A341E, 0xFF4EA43A, 0xFFFFB08E, 0xFFD4343A, 0xFF8AD05A, 0xFFF86850, 0xFF961E34, 0xFFE0DACC, 0xFFB8AEA2, 0xFF2C2430, 0xFF4E1230, 0xFF887C7A, 0xFFB85E2A, 0xFF564C54, 0xFFECC080, 0xFF883A1E, 0xFFCC8E52, 0xFF6A362A, 0xFF9C5E38),
        listOf(
            "..........0120..",
            ".........034050.",
            ".......0036470.0",
            "......0808477808",
            "......09a6bbba09",
            "......089aaaa9c0",
            "......09dc9c9de0",
            "......0acacaeae0",
            ".....0faaagada0.",
            "....0fhie0ee00..",
            "...0fjii0.00....",
            "..0fhii0........",
            ".0fjii0.........",
            "0fhii0..........",
            "0hii0...........",
            "0ii0............"))

    private val PICKER_COPPER = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFF5A341E, 0xFF4EA43A, 0xFFFFB08E, 0xFFD4343A, 0xFF8AD05A, 0xFFF86850, 0xFF961E34, 0xFFFFD09C, 0xFFEC9C5C, 0xFF461A26, 0xFF4E1230, 0xFFFFF2DC, 0xFFC46638, 0xFF86362A, 0xFFECC080, 0xFFCC8E52, 0xFF6A362A, 0xFF9C5E38),
        listOf(
            "..........0120..",
            ".........034050.",
            ".......0036470.0",
            "......0808477808",
            "......09a4bbba09",
            "......0c8aaaa8d0",
            "......088d9d9ee0",
            "......0ededeeae0",
            ".....0feaaeaea0.",
            "....0fghe0ee00..",
            "...0fihh0.00....",
            "..0fghh0........",
            ".0fihh0.........",
            "0fghh0..........",
            "0ghh0...........",
            "0hh0............"))

    private val PICKER_SILVER = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFF5A341E, 0xFF4EA43A, 0xFFFFB08E, 0xFFD4343A, 0xFF8AD05A, 0xFFF86850, 0xFF961E34, 0xFFF0F6FF, 0xFFC8D4E8, 0xFF262848, 0xFF4E1230, 0xFFFFFFFF, 0xFF8E9EBE, 0xFF525C84, 0xFFFAEECC, 0xFFE4CC9C, 0xFF86685C, 0xFFC0A07A),
        listOf(
            "..........0120..",
            ".........034050.",
            ".......0036470.0",
            "......0808477808",
            "......09a6bbba09",
            "......0c8aaaa8d0",
            "......088d9d9ee0",
            "......0ededeeae0",
            ".....0feaaeaea0.",
            "....0fghe0ee00..",
            "...0fihh0.00....",
            "..0fghh0........",
            ".0fihh0.........",
            "0fghh0..........",
            "0ghh0...........",
            "0hh0............"))

    private val PICKER_GOLD = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFF5A341E, 0xFF4EA43A, 0xFFFFB08E, 0xFFD4343A, 0xFF8AD05A, 0xFFF86850, 0xFF961E34, 0xFFFFF09C, 0xFFFFD044, 0xFF5A221E, 0xFF4E1230, 0xFFFFFFE8, 0xFFE09C22, 0xFFA05A16, 0xFFDEA66C, 0xFF3CD8F0, 0xFFBA7642, 0xFF5E2E24, 0xFF1E8CB4, 0xFF8E4E2E),
        listOf(
            "..........0120..",
            ".........034050.",
            ".......0036470.0",
            "......0808477808",
            "......09a6bbba09",
            "......0c8aaaa8d0",
            "......088d9d9ee0",
            "......0ededeeae0",
            ".....0feaaegea0.",
            "....0fhie0ej00..",
            "...0fkii0.00....",
            "..0fhii0........",
            ".0fkii0.........",
            "0fhii0..........",
            "0hii0...........",
            "0ii0............"))

    private val SET_HAT = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFFFFE696, 0xFFEEC056, 0xFFFFF8D8, 0xFFCC8C3A, 0xFF96562C, 0xFFF8B8CC, 0xFFFFF0F4, 0xFFD4343A, 0xFFFFD040, 0xFFF86850, 0xFF961E34, 0xFF4E1230, 0xFF5C302E),
        listOf(
            "................",
            "................",
            "......0000......",
            ".....011120.....",
            "....03114240....",
            "...0321122540...",
            "...0111424450...",
            "..006722455580..",
            ".011797aaaa81b0.",
            "0124b7bbbbbc8d40",
            "0311121111211140",
            "0122111211114450",
            "04545444454555d0",
            ".00455d5555d500.",
            "...0000000000...",
            "................"))

    private val SET_APRON = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFFD6DCE8, 0xFFF0FFC8, 0xFFBEE880, 0xFF3C9640, 0xFF5A341E, 0xFF78C454, 0xFF22603C, 0xFFFFEA7A, 0xFFF4C42C, 0xFFFFFAD0, 0xFFC8861A, 0xFF5A5A78, 0xFF9CA4BC, 0xFF16343A),
        listOf(
            ".....011110.....",
            ".....0100100....",
            "....023333340...",
            "....033353670...",
            "....033383770...",
            "...02369a9770...",
            "...0367b9b770...",
            "..0111111111c00.",
            "..0cccccccccc1d0",
            "..03333333367cc0",
            ".0333222226444c0",
            ".033662346e4470.",
            ".0364364e477770.",
            "03647e7777e77440",
            "0477777777777770",
            ".00000000000000."))

    private val SET_PANTS = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFFB08856, 0xFFD8B87E, 0xFFF0DCAA, 0xFF7E5A3C, 0xFF4A302A, 0xFFE4CC9C, 0xFF86685C, 0xFFC0A07A, 0xFFFAEECC, 0xFFFFC45A, 0xFFC0501C, 0xFF6A2226, 0xFFF08C28),
        listOf(
            "................",
            "..000000000000..",
            ".01212134212120.",
            ".04555545555550.",
            "..0666678666870.",
            "..0666828168770.",
            ".09666778487770.",
            ".06668778687770.",
            ".066aab706ac770.",
            ".068adc706ac770.",
            ".088ccc706cc770.",
            "..066777067770..",
            "..066666066660..",
            "..077777077770..",
            "...00000.0000...",
            "................"))

    private val SET_BOOTS = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFFFFEA7A, 0xFF7A3C18, 0xFFA8E688, 0xFFEEFFCC, 0xFF5ABC5C, 0xFF2E8C48, 0xFF1C5A40, 0xFFF4C42C, 0xFF382E3C, 0xFF1C1624),
        listOf(
            ".....0000000....",
            "....011111110...",
            "....022222220...",
            "....034556770...",
            "....034556770...",
            "....033556770...",
            "....033556870...",
            "....033556170...",
            "....033556770...",
            ".000033556770...",
            "0433333333360...",
            "0334333333670...",
            "03677777777660..",
            "09999999999990..",
            "0aaaaaaaaaaaa0..",
            ".000000000000..."))

    private val TINY_APPLE_0 = Grid(6, 7, longArrayOf(0xFFF4B8C8, 0xFFFFF4F6, 0xFFFFD84A),
        listOf(
            "......",
            ".01...",
            ".121..",
            "..1...",
            "......",
            "......",
            "......"))

    private val TINY_APPLE_1 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFFB8DA6A, 0xFF86B438, 0xFF5A8A24),
        listOf(
            "...0..",
            "..12..",
            "..23..",
            "......",
            "......",
            "......",
            "......"))

    private val TINY_APPLE_2 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFFF87E5C, 0xFFE8483A, 0xFFC8262C, 0xFF86B438),
        listOf(
            "..0...",
            ".123..",
            ".234..",
            "..4...",
            "......",
            "......",
            "......"))

    private val TINY_APPLE_3 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFF4EA43A, 0xFFF87E5C, 0xFFE8483A, 0xFFC8262C, 0xFF961622),
        listOf(
            "..01..",
            ".223..",
            "22345.",
            "33455.",
            ".455..",
            "......",
            "......"))

    private val TINY_PEAR_0 = Grid(6, 7, longArrayOf(0xFFF4B8C8, 0xFFFFF4F6, 0xFFFFD84A),
        listOf(
            "......",
            ".01...",
            ".121..",
            "..1...",
            "......",
            "......",
            "......"))

    private val TINY_PEAR_1 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFFB8DA6A, 0xFF86B438, 0xFF5A8A24),
        listOf(
            "..0...",
            "..1...",
            "..12..",
            "..23..",
            "......",
            "......",
            "......"))

    private val TINY_PEAR_2 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFFD0DE52, 0xFFECF28E, 0xFFA8C02C, 0xFF86B438),
        listOf(
            "..0...",
            "..1...",
            ".213..",
            ".134..",
            "..4...",
            "......",
            "......"))

    private val TINY_PEAR_3 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFFECF28E, 0xFFD0DE52, 0xFFA8C02C, 0xFF7A921A),
        listOf(
            "..0...",
            "..1...",
            ".112..",
            ".123..",
            "11234.",
            "22344.",
            ".344.."))

    private val TINY_ORANGE_0 = Grid(6, 7, longArrayOf(0xFFFFFFF0, 0xFFFFD84A),
        listOf(
            "......",
            ".00...",
            ".010..",
            "..0...",
            "......",
            "......",
            "......"))

    private val TINY_ORANGE_1 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFFB8DA6A, 0xFF86B438, 0xFF5A8A24),
        listOf(
            "...0..",
            "..12..",
            "..23..",
            "......",
            "......",
            "......",
            "......"))

    private val TINY_ORANGE_2 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFF4EA43A, 0xFFFFC466, 0xFFFA9C2C, 0xFFE67614, 0xFF86B438),
        listOf(
            "..01..",
            ".234..",
            ".345..",
            "..5...",
            "......",
            "......",
            "......"))

    private val TINY_ORANGE_3 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFF4EA43A, 0xFFFFC466, 0xFFFA9C2C, 0xFFE67614, 0xFFBA520C),
        listOf(
            "..01..",
            ".223..",
            "22344.",
            "32445.",
            ".445..",
            "......",
            "......"))

    private val TINY_BANANA_0 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFF8A2A5A, 0xFFB84A7A, 0xFF6A1E46),
        listOf(
            "..0...",
            "..1...",
            "..21..",
            "..3...",
            "......",
            "......",
            "......"))

    private val TINY_BANANA_1 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFF3E2612, 0xFFB8DA6A, 0xFF86B438, 0xFF5A8A24, 0xFF3A5E1A),
        listOf(
            "..01..",
            ".234..",
            ".234..",
            ".55.5.",
            "......",
            "......",
            "......"))

    private val TINY_BANANA_2 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFF3E2612, 0xFFF6DA48, 0xFFE2BA22, 0xFF86B438, 0xFF5A8A24),
        listOf(
            "..01..",
            ".234..",
            ".234..",
            ".234..",
            ".55.5.",
            "......",
            "......"))

    private val TINY_BANANA_3 = Grid(6, 7, longArrayOf(0xFF6A4422, 0xFF3E2612, 0xFFFFF08E, 0xFFF6DA48, 0xFFE2BA22, 0xFFB88C16),
        listOf(
            "..01..",
            ".234..",
            ".234..",
            ".234..",
            ".234..",
            ".55.5.",
            "......"))

    fun fruit(r: Resource): IntArray? = when (r) {
        Resource.FRUIT_APPLE -> decode(APPLE)
        Resource.FRUIT_PEAR -> decode(PEAR)
        Resource.FRUIT_ORANGE -> decode(ORANGE)
        Resource.FRUIT_BANANA -> decode(BANANA)
        else -> null
    }

    fun skillIcon(): IntArray = decode(SKILL)

    fun picker(g: Gear): IntArray? = when (g) {
        Gear.OLD_PICKER -> decode(PICKER_OLD, outline = false)
        Gear.COPPER_PICKER -> decode(PICKER_COPPER, outline = false)
        Gear.SILVER_PICKER -> decode(PICKER_SILVER, outline = false)
        Gear.GOLD_PICKER -> decode(PICKER_GOLD, outline = false)
        Gear.ORCHARD_HAT -> decode(SET_HAT, outline = false)
        Gear.ORCHARD_APRON -> decode(SET_APRON, outline = false)
        Gear.ORCHARD_PANTS -> decode(SET_PANTS, outline = false)
        Gear.ORCHARD_BOOTS -> decode(SET_BOOTS, outline = false)
        else -> null
    }

    fun oldPicker(): IntArray = decode(PICKER_OLD, outline = false)

    const val TINY_W = 6
    const val TINY_H = 7

    /** Ovoce na stromě: [stage] 0 květ, 1 malé zelené, 2 nalévá se, 3 zralé. */
    fun tiny(r: Resource, stage: Int): IntArray {
        Gather3Art.tiny(r, stage)?.let { return it }                                     // ovoce z Hlubiny (docs/adr/0152)
        val s = stage.coerceIn(0, 3)
        val g = when (r) {
            Resource.FRUIT_PEAR -> listOf(TINY_PEAR_0, TINY_PEAR_1, TINY_PEAR_2, TINY_PEAR_3)
            Resource.FRUIT_ORANGE -> listOf(TINY_ORANGE_0, TINY_ORANGE_1, TINY_ORANGE_2, TINY_ORANGE_3)
            Resource.FRUIT_BANANA -> listOf(TINY_BANANA_0, TINY_BANANA_1, TINY_BANANA_2, TINY_BANANA_3)
            else -> listOf(TINY_APPLE_0, TINY_APPLE_1, TINY_APPLE_2, TINY_APPLE_3)
        }[s]
        return decode(g, outline = s > 0)
    }
}
