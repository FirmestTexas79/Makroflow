package cz.uhk.macroflow.pokemon.skills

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

    private val RES_COBALT = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFE8F4FF, 0xFF8CC0FF, 0xFF2240C0, 0xFF3C78F0, 0xFF1A227A, 0xFF10103A, 0xFFAEA6A6, 0xFF867E84, 0xFF625A66, 0xFF403A48),
        listOf(
            "............",
            "......0000..",
            ".....011230.",
            "..000022430.",
            ".0112322350.",
            ".0223623330.",
            "072312511230",
            "085624624560",
            "089956666660",
            "099aaaaaaaa0",
            ".0aaaaaaaa0.",
            "..0009a000.."))

    private val RES_OBSIDIAN = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFF2E2746, 0xFFCCC2F6, 0xFF1C172C, 0xFF5C508C, 0xFF100D1A),
        listOf(
            "......010...",
            "....002130..",
            "...02421330.",
            "..0242441330",
            "..0124411331",
            ".02414133333",
            ".04411355455",
            ".04113554550",
            "021435555550",
            "035355555550",
            ".0055555000.",
            "...00500...."))

    private val RES_STAR = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFF8E8486, 0xFF645A62, 0xFF443C48, 0xFFB4F4FF, 0xFF2A2430, 0xFF5CC8EC, 0xFFFFFFFF, 0xFF14101A),
        listOf(
            "............",
            "....0000....",
            "..00122300..",
            ".0122223230.",
            "012224335530",
            "022332343550",
            "022263335550",
            "023676555550",
            "033365885880",
            ".0535555450.",
            "..05555550..",
            "...000000..."))

    private val VEIN_COBALT = Grid(24, 20, longArrayOf(0xFF1A101E, 0xFFAEA6A6, 0xFF867E84, 0xFFE8F4FF, 0xFF8CC0FF, 0xFF2240C0, 0xFF10103A, 0xFF403A48, 0xFF625A66, 0xFF1A227A, 0xFF3C78F0, 0xFF221E2C),
        listOf(
            "........................",
            "........................",
            "........................",
            "........................",
            "......000000............",
            "....00122345000000......",
            "...0112224462222350.....",
            "..0122222456722146800...",
            "..02234929667122962780..",
            ".01224a6887713492888b80.",
            ".0222966777724a68887b70.",
            ".0278777777729667777b70.",
            "0122bbb839bbb8777397b880",
            "0888888b96777bb8796b7770",
            ".02888888777777bbb77770.",
            ".0888888777777777777770.",
            "..08878877777777777770..",
            "...077877777777777770...",
            "....0077777777777700....",
            "......000000000000......"))

    private val VEIN_OBSIDIAN = Grid(24, 20, longArrayOf(0xFF1A101E, 0xFF5C508C, 0xFFCCC2F6, 0xFFF6D2A0, 0xFF2E2746, 0xFFE2A26C, 0xFFC47446, 0xFF1C172C, 0xFF06050C, 0xFF100D1A, 0xFF9C4E30, 0xFF6A2E22, 0xFF3A181A),
        listOf(
            "........................",
            "........................",
            ".............0..........",
            "............010.........",
            "......0000..020.........",
            "....0034560024700.......",
            "...0335156561485600.....",
            "..035524966624835a100...",
            "..05551486621479561b60..",
            ".055551479a117986249ba0.",
            ".055661798a179997148cb0.",
            ".05b6288882888882178cb0.",
            "0566b8baab8bbaba14999aa0",
            "0a66666bbaaaacc488888ab0",
            ".0666aaaaaaaaaacccabbb0.",
            ".0aaaaaaaaaaaaaaabbbbb0.",
            "..0aaaaaaaaaaaaabbbbb0..",
            "...0abaabbbbbbbbbbbb0...",
            "....00abbbbbbbbbbb00....",
            "......000000000000......"))

    private val VEIN_STAR = Grid(24, 20, longArrayOf(0xFF1A101E, 0xFF8E8486, 0xFF645A62, 0xFF2A2430, 0xFFFFFFFF, 0xFF5CC8EC, 0xFF443C48, 0xFF2E7AB8, 0xFFB4F4FF, 0xFF14101A),
        listOf(
            "........................",
            "........................",
            "........................",
            "........................",
            "......00000000..........",
            "....0012231245000.......",
            "...0112226237628600.....",
            "...02222226966848260....",
            "..0122222645612826630...",
            "..02222666783222245960..",
            ".0136666338482226733960.",
            ".0223645333296663333930.",
            ".0222373339662453339330.",
            ".0266639993339663339330.",
            ".0666666645333399993330.",
            "..06666637333333453330..",
            "...066663333333373330...",
            "....0663333333333330....",
            ".....03333333333330.....",
            "......000000000000......"))

    private val PICKAXE_OBSIDIAN = Grid(16, 16, longArrayOf(0xFF1A101E, 0xFF5C508C, 0xFFCCC2F6, 0xFF2E2746, 0xFFE8F4FF, 0xFF1A227A, 0xFF8CC0FF, 0xFF3C78F0, 0xFF10103A, 0xFF1C172C, 0xFF100D1A, 0xFFBA7642, 0xFF5E2E24, 0xFF2240C0, 0xFF8E4E2E, 0xFFDEA66C),
        listOf(
            "........0.......",
            "....000010000...",
            "...01122211110..",
            "..0333333453330.",
            ".06333004783360.",
            "067590.058809670",
            ".05a0..0bcc0a6d7",
            ".0d0..0bec0.0d00",
            "..0..0fec0...0..",
            "....0fb7d0......",
            "....0bcc0.......",
            "...0bec0........",
            "..0fe7d0........",
            ".0fbc00.........",
            ".0bc0...........",
            ".0ec0..........."))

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
