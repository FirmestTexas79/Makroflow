package cz.uhk.macroflow.pokemon.skills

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

    private val FISH_PERCH = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFF986A, 0xFFE85634, 0xFF4E5E22, 0xFF2A301E, 0xFF86922C, 0xFFF0E68A, 0xFFC4C048, 0xFFFFFFFF, 0xFFA8262A),
        listOf(
            "....0.0.....",
            "...01010..0.",
            "...02220.010",
            "..0334300110",
            ".0566454220.",
            "07807373520.",
            "03777353590.",
            ".0662966990.",
            "..0555500990",
            "...0990..090",
            "....00....0.",
            "............"))

    private val FISH_TROUT = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFC4D2E2, 0xFF869CBC, 0xFF4E5C84, 0xFF2A2C4E, 0xFFF0F6FF, 0xFFFFFFFF, 0xFFC8486A, 0xFFF08896),
        listOf(
            "......0.....",
            ".....010..0.",
            "...00220.010",
            "..0343400110",
            ".0255442220.",
            "01601114220.",
            "03787878730.",
            ".0552355330.",
            "..0222200330",
            "...0030..030",
            ".....0....0.",
            "............"))

    private val FISH_GRAYLING = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFF5CB8F4, 0xFFFF5A8A, 0xFFFFC848, 0xFF5AD0FF, 0xFF2C7CD0, 0xFF6AE87A, 0xFFC07AFF, 0xFFA8A8D4, 0xFF46347A, 0xFF7268AC, 0xFFDCDEF4, 0xFFFFFFFF, 0xFFF4E0FF, 0xFF1E468E),
        listOf(
            ".....00.....",
            "....0110....",
            "...021310.0.",
            "..0456575080",
            "..0999900880",
            ".0abbaaaaa0.",
            "08c0888aaa0.",
            "0988d8daa90.",
            ".0bb5ebb990.",
            "..0aaaa00990",
            "...0ee0..090",
            "....00....0."))

    private val ROD_OLD = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFFFAF2BE, 0xFF867430, 0xFFB8C8D8, 0xFFC0AA48, 0xFFE8F0F8, 0xFF4A3A1E, 0xFFFFB08E, 0xFFFFFFFF, 0xFFF0DCAA, 0xFFB08856, 0xFF961E34, 0xFF7E5A3C),
        listOf(
            ".............00.",
            "............0120",
            "...........01203",
            "..........014005",
            ".........0160.03",
            "........0140..05",
            ".......0140...03",
            "......0160....05",
            "......040.....03",
            "....0040......05",
            "...0160......078",
            "..019a0......0bb",
            ".014cac0......00",
            "01420c0.........",
            "1420.0..........",
            "020............."))

    private val ROD_COPPER = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFFECC080, 0xFF6A362A, 0xFFB8C8D8, 0xFF9C5E38, 0xFFE8F0F8, 0xFFFFD09C, 0xFFF0DCAA, 0xFFB08856, 0xFFFFB08E, 0xFFFFFFFF, 0xFFFFF2DC, 0xFFC46638, 0xFF961E34, 0xFFEC9C5C, 0xFF7E5A3C, 0xFF86362A),
        listOf(
            ".............00.",
            "............0120",
            "...........01203",
            "..........014005",
            ".........0140.03",
            "........01460.05",
            ".......01400..03",
            "......0140....05",
            "......0460....03",
            "....00400.....05",
            "...0780......09a",
            "..07b6c0.....0dd",
            ".0786ecc0.....00",
            "078fcggg0.......",
            "78f00g00e0......",
            "0f0..0..0......."))

    private val ROD_SILVER = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFFFAEECC, 0xFF86685C, 0xFFB8C8D8, 0xFFC0A07A, 0xFFE8F0F8, 0xFFF0F6FF, 0xFFF0DCAA, 0xFFB08856, 0xFFFFB08E, 0xFFFFFFFF, 0xFF8E9EBE, 0xFF961E34, 0xFFC8D4E8, 0xFF7E5A3C, 0xFF525C84),
        listOf(
            ".............00.",
            "............0120",
            "...........01203",
            "..........014005",
            ".........0140.03",
            "........01460.05",
            ".......01400..03",
            "......0140....05",
            "......0460....03",
            "....00400.....05",
            "...0780......09a",
            "..07a6b0.....0cc",
            ".0786dbb0.....00",
            "078ebfff0.......",
            "78e00f00d0......",
            "0e0..0..0......."))

    private val ROD_GOLD = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFFDEA66C, 0xFF5E2E24, 0xFFB8C8D8, 0xFF8E4E2E, 0xFFE8F0F8, 0xFFFFF09C, 0xFFF0DCAA, 0xFFB08856, 0xFFFFFFE8, 0xFFFFFFFF, 0xFFE09C22, 0xFFA05A16, 0xFFE03040, 0xFFFFD044, 0xFF7E5A3C),
        listOf(
            ".............00.",
            "............0120",
            "...........01203",
            "..........014005",
            ".........0140.03",
            "........01460.05",
            ".......01400..03",
            "......0140....05",
            "......0460....03",
            "....00400.....05",
            "...0780......09a",
            "..0796b0.....0cd",
            ".0786ebb0.....00",
            "078fbccc0.......",
            "78f00c00e0......",
            "0f0..0..0......."))

    private val FSET_HAT = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFFE2DAA2, 0xFFBCB472, 0xFF8E8A52, 0xFF3AC8FF, 0xFFFF5A3A, 0xFFFFFFFF, 0xFF7AE05A, 0xFF5E5A3A, 0xFFFFC040, 0xFF7C9446, 0xFFC8CCD8, 0xFF526A34, 0xFF1C2624, 0xFF342E2A),
        listOf(
            "................",
            "................",
            "......0000......",
            "....00122300....",
            "...0122223230...",
            "...02222333400..",
            "..0122523363370.",
            "..083933884820..",
            ".002a5aaabac700.",
            "0223adddddda8280",
            "0888888888e88880",
            "3222222222222223",
            "0328338338338880",
            ".088888888888880",
            "..0000008000000.",
            "........0......."))

    private val FSET_VEST = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFFBCB472, 0xFF6EA4DA, 0xFFE2DAA2, 0xFF342E2A, 0xFFB8AEA2, 0xFF5E5A3A, 0xFF3A6EB0, 0xFF8E8A52, 0xFFFF5A3A, 0xFFC8CCD8, 0xFF26447E),
        listOf(
            "......0..0......",
            "...00010010000..",
            ".00231425116270.",
            "0311184221189180",
            "01111647518a1860",
            "0111144771114660",
            "0111844751184660",
            "0186444771644660",
            "0888888851186660",
            ".011886611186660",
            ".011146651114660",
            ".011846611184660",
            "0216446651644660",
            "0218666618666660",
            "0b66666656666660",
            ".00000000000000."))

    private val FSET_WADERS = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFFB8AEA2, 0xFFB0C26E, 0xFF7C9446, 0xFF526A34, 0xFFE0DACC, 0xFF34462C, 0xFF1C2624, 0xFF382E3C, 0xFF1C1624),
        listOf(
            "...010....010...",
            "...010....010...",
            "...0100000010...",
            "...02333333340..",
            "...03522265460..",
            "...03333674660..",
            "..022367776660..",
            "..032346666660..",
            "..032366333340..",
            "..032466033460..",
            "..032446034660..",
            "..032446034660..",
            "..033466036660..",
            "..088888088880..",
            "..099999099990..",
            "...00000.0000..."))

    private val FSET_BOOTS = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFFBA7642, 0xFF5E2E24, 0xFFDEA66C, 0xFF8E4E2E, 0xFF564C54, 0xFFB8AEA2, 0xFF8E8A52, 0xFF342E2A),
        listOf(
            ".....0000000....",
            "....011111110...",
            "....022222220...",
            "....013442220...",
            "....055556550...",
            "....013442220...",
            "....013442220...",
            "....055556550...",
            "....013442220...",
            ".000013442220...",
            "0311111111140...",
            "0111111111420...",
            "01422222222220..",
            "07777777777770..",
            "08888888888880..",
            ".000000000000..."))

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
