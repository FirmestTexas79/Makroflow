package cz.uhk.macroflow.pokemon.cooking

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

    private val SP_SALT = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFFFFF, 0xFFEEF4FA, 0xFF98A2BC, 0xFFCCD6E6, 0xFF5A5E7E),
        listOf(
            "............",
            "......0.....",
            ".....010....",
            "...000110.0.",
            "..0121230010",
            "..023242110.",
            "..022224230.",
            ".0423443350.",
            "014543335530",
            "034355553330",
            ".0333335330.",
            "..00043000.."))

    private val SP_CUMIN = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFEAD08C, 0xFF9A743E, 0xFF6A4A26, 0xFFC6A25E, 0xFF3A2616),
        listOf(
            ".....0......",
            "...0010.000.",
            ".00123001440",
            "011523014330",
            "04533004330.",
            "03300015530.",
            ".00.003330..",
            "...011120...",
            "..0115530...",
            ".0155330....",
            ".033300.....",
            "..000......."))

    private val SP_HONEY = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFF2C0, 0xFFFFDC7A, 0xFFE6B444, 0xFFB07820, 0xFFFFC030, 0xFFE08C14, 0xFFA4500C, 0xFFFFFAD8, 0xFFFFE684),
        listOf(
            "..01223340..",
            ".0122233330.",
            ".0222233340.",
            "012256356330",
            "022267367340",
            "222225633333",
            "025636745640",
            "036723446740",
            ".0225645680.",
            ".0336746750.",
            "..0344444850",
            "...000000960"))

    private val SP_CINNAMON = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFE49A5C, 0xFFC06A34, 0xFF622614, 0xFF944420, 0xFF34120E),
        listOf(
            "........000.",
            ".000...01230",
            "04440.012130",
            "04134012330.",
            ".034432330..",
            "..0535330...",
            "..01234440..",
            ".0143345440.",
            "014330034440",
            "13330..03314",
            "0330....0344",
            ".00......000"))

    private val SP_PEPPER = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFB09880, 0xFF524036, 0xFF7A6452, 0xFF322624, 0xFF161012),
        listOf(
            "....000.....",
            "...01120....",
            "..0113220...",
            "..0332440...",
            "..0224540...",
            "...02440....",
            ".000000000..",
            "01120.01120.",
            "113220113220",
            "432440232440",
            "02450.02450.",
            ".000...000.."))

    private val SP_DILL = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFC0EC7E, 0xFF449236, 0xFF7CC24A, 0xFF24622C),
        listOf(
            "..01000.....",
            "..0231300...",
            "...0242010..",
            ".0..0341030.",
            "01000232420.",
            ".021041010..",
            ".0224224440.",
            "..004102020.",
            "...0413240..",
            "..03402020..",
            "..040.0.0...",
            ".0340......."))

    private val SP_THYME = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFDAB4EE, 0xFF6E3E8A, 0xFFAA9256, 0xFF627A50, 0xFF222E2A, 0xFF7A663A, 0xFF90A66E, 0xFFC4D498, 0xFF3E523C, 0xFFD2BC7E),
        listOf(
            "........00..",
            ".......0120.",
            ".......0220.",
            "....000300..",
            "...0445670..",
            "..084064590.",
            "..05538790..",
            ".045a6550...",
            "084064490...",
            "09538900....",
            ".036990.....",
            ".06000......"))

    private val SP_SAFFRON = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFA850, 0xFFFF6226, 0xFF8C1014, 0xFFD02A1A, 0xFF9C7652, 0xFF4A060C, 0xFFFFE0B8, 0xFF6A4A38, 0xFFB0522E, 0xFFD88048, 0xFF7A2E22),
        listOf(
            "............",
            "......0.....",
            "....00100...",
            "...0120010..",
            ".0003200300.",
            "042204020010",
            ".03303040110",
            ".0535656160.",
            "078855556890",
            "09aa888899b0",
            ".0bbbbbbbb0.",
            "..00000000.."))

    private val SP_EMBER_SALT = Grid(12, 12, longArrayOf(0xFFFF7222, 0xFFFFF0A8, 0xFFFFB848, 0xFF1A101E, 0xFFCC3216, 0xFF821214, 0xFF3A0610),
        listOf(
            "............",
            ".....0...1..",
            "..2.........",
            ".....333..0.",
            "...331113...",
            "..31222443..",
            "..324204113.",
            ".3000212243.",
            "320545256453",
            "354506662553",
            ".3555555553.",
            "..33345333.."))

    private val SP_MOON_CUMIN = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFD044, 0xFFFFFFFF, 0xFFFFFFE8, 0xFFB4C0E6, 0xFFFFF09C, 0xFFE4ECFF, 0xFFE09C22, 0xFF26244E, 0xFF7E88C0, 0xFF4A4E88),
        listOf(
            "..0.........",
            ".010......2.",
            "030......4.4",
            "010.....000.",
            "0510...02640",
            "071700022890",
            ".0771702a90.",
            "..002269990.",
            "..024a8990..",
            "..0999900...",
            "...0000.....",
            "............"))

    private val SP_DRAGON_PEPPER = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFF3C9640, 0xFF22603C, 0xFFCE2222, 0xFF78C454, 0xFFBEE880, 0xFFFFA88A, 0xFFFFB848, 0xFFFF7222, 0xFFCC3216),
        listOf(
            "01100.......",
            ".02230......",
            "0451230.....",
            "03223330....",
            ".0366330....",
            "..0036330...",
            "....006330..",
            "......0330..",
            ".......0330.",
            "........0307",
            "........0308",
            ".........0.9"))

    private val SP_GLOW_HONEY = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFCC8E52, 0xFF6A362A, 0xFF3A1C26, 0xFFFFFFE0, 0xFFF0F6FF, 0xFFCCEC44, 0xFF262848, 0xFFB4D8F4, 0xFF3A6EB0, 0xFFF2FF9A, 0xFFFFFFFF, 0xFF8EBE1E),
        listOf(
            "...011110...",
            "...023320.4.",
            ".4..0550...6",
            ".6..0770....",
            "...088890...",
            "..08999990..",
            ".04abaaaa60.",
            ".0aa5aaacc0.",
            ".0c664accc0.",
            "..0ccaccc0.a",
            "...0cccc0...",
            "....0000...."))

    private val SP_GOLD_CINNAMON = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFFFE8, 0xFFFFF09C, 0xFFA05A16, 0xFFFFD044, 0xFFE09C22, 0xFF5A221E),
        listOf(
            "........000.",
            ".......01110",
            "..1...012130",
            ".4.4.0125320",
            "..4.0125630.",
            "...0125330..",
            "..0125630...",
            ".0125330....",
            "0145630.....",
            "245300.....2",
            "0530........",
            ".00........."))

    private val SP_MIST_KELP = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFF227A72, 0xFF164A52, 0xFF48AE96, 0xFFD6DCE8, 0xFFFFFFFF, 0xFFE0DACC, 0xFFB8AEA2, 0xFF887C7A, 0xFF564C54),
        listOf(
            "......0.....",
            "..0..010.0..",
            ".020030.010.",
            "0110030.010.",
            "011003100220",
            ".01100121204",
            "4501201310..",
            "..01231320..",
            "..0113110...",
            "...013120...",
            "...067780...",
            "...076890..."))

    private val SP_WISP_LEAF = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFC8FAFA, 0xFFFFFFFF, 0xFF3A9CB0, 0xFF7CD8E0, 0xFF526A34, 0xFF7C9446, 0xFF34462C),
        listOf(
            ".........0..",
            "......00010.",
            ".....021130.",
            "...00211330.",
            "..0221413303",
            ".021111330.2",
            ".0111433304.",
            "021413430...",
            "011133330...",
            "01134300....",
            "053330......",
            "67000......."))

    private val SP_INCENSE = Grid(12, 12, longArrayOf(0xFFD6DCE8, 0xFF9CA4BC, 0xFF1A101E, 0xFFFFF6D8, 0xFFEEB040, 0xFFFFDE8A, 0xFFC87A1A, 0xFF8A420E),
        listOf(
            ".......0....",
            "......1.....",
            ".......0....",
            "....222.....",
            "...23342....",
            "...233442...",
            ".224566622..",
            "23557747562.",
            "255377534672",
            "26675766572.",
            ".2777227772.",
            "..222..222.."))

    private val FLOUR = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFAEECC, 0xFFE4CC9C, 0xFFC0A07A, 0xFFD8B87E, 0xFF86685C, 0xFFF0DCAA, 0xFFB08856, 0xFF5E2E24, 0xFF8E4E2E, 0xFF7E5A3C, 0xFF4A302A),
        listOf(
            ".....00.....",
            "...001200...",
            "..01111120..",
            "..01122230..",
            ".0435555540.",
            ".0644444470.",
            ".0489898990.",
            "06444477a870",
            "07777aaaaaa0",
            ".0a7a7aaaa0.",
            "..0a77aba0.2",
            "...047aa0.12"))

    private val SKILL = Grid(16, 16, longArrayOf(0xFFD6DCE8, 0xFF1A101E, 0xFF9C5E38, 0xFFFFFFFF, 0xFFCC8E52, 0xFF6A362A, 0xFFFFF2DC, 0xFFECC080, 0xFF3A1C26, 0xFF9A561C, 0xFFFFD09C, 0xFF5A2A10, 0xFFB8AEA2, 0xFF887C7A, 0xFF86362A, 0xFF564C54, 0xFFEC9C5C, 0xFFC46638, 0xFF2C2430, 0xFF461A26),
        listOf(
            "................",
            "........0....1..",
            "....0.......121.",
            ".....3..3..1451.",
            "....3..3...151..",
            ".....111111451..",
            "..111666667811..",
            ".16669999926661.",
            "11abbbbbbb8bba11",
            "cdaaaaaaaaaaaecc",
            "dfaggggaaggheedd",
            "fihhgggghheeeeff",
            "111ghhheeeeee111",
            "..1heheeeeeee1..",
            "...11hjejej11...",
            ".....111111....."))

    fun spice(s: Spice): IntArray = decode(when (s) {
        Spice.SALT -> SP_SALT
        Spice.CUMIN -> SP_CUMIN
        Spice.HONEY -> SP_HONEY
        Spice.CINNAMON -> SP_CINNAMON
        Spice.PEPPER -> SP_PEPPER
        Spice.DILL -> SP_DILL
        Spice.THYME -> SP_THYME
        Spice.SAFFRON -> SP_SAFFRON
        Spice.EMBER_SALT -> SP_EMBER_SALT
        Spice.MOON_CUMIN -> SP_MOON_CUMIN
        Spice.DRAGON_PEPPER -> SP_DRAGON_PEPPER
        Spice.GLOW_HONEY -> SP_GLOW_HONEY
        Spice.GOLD_CINNAMON -> SP_GOLD_CINNAMON
        Spice.MIST_KELP -> SP_MIST_KELP
        Spice.WISP_LEAF -> SP_WISP_LEAF
        Spice.INCENSE -> SP_INCENSE
    })

    fun resource(r: Resource): IntArray? = if (r == Resource.FLOUR) decode(FLOUR) else Spice.from(r)?.let { spice(it) }

    fun skillIcon(): IntArray = decode(SKILL)
}
