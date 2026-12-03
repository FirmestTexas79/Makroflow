package cz.uhk.macroflow.pokemon.cooking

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

    private val SP_HORSERADISH = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFC0EC7E, 0xFF7CC24A, 0xFF449236, 0xFF24622C, 0xFFFFFAEC, 0xFF143A22, 0xFFECE0C4, 0xFFC8B692, 0xFF968266, 0xFF5A4A38),
        listOf(
            "......012030",
            ".......02340",
            "......05460.",
            "......07890.",
            ".....078990.",
            "....079990..",
            "...0789a0...",
            "..079990....",
            ".0789a00000.",
            "078990555580",
            "089900888880",
            ".000..00000."))

    private val SP_GLOW_GINGER = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFE6BE72, 0xFFFFE6AA, 0xFFC08E44, 0xFF865A28, 0xFF4A2E16, 0xFFFFFFFF, 0xFF74E0E4, 0xFFC8FFFA, 0xFF36A8B8),
        listOf(
            "............",
            "............",
            "..0.....00..",
            ".010...0230.",
            "023400033340",
            "04453211550.",
            ".0511114440.",
            "021345546670",
            "044444406890",
            ".00440007908",
            "...00...007.",
            "............"))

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

    private val DI_BREAD = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFD692, 0xFFE4A656, 0xFFFAEEC8, 0xFFBC7430, 0xFFEAD29C, 0xFF82441A),
        listOf(
            "............",
            "............",
            "............",
            "..00000000..",
            ".0123232340.",
            "012222525440",
            "022253234660",
            "022344446660",
            "024446666660",
            "046466666660",
            ".0066666600.",
            "...000000..."))

    private val DI_HONEY_PORRIDGE = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFECC080, 0xFF6A362A, 0xFF9C5E38, 0xFFCC8E52, 0xFFF2E8C2, 0xFFD8C694, 0xFFFFE684, 0xFFFFC030, 0xFFA89064),
        listOf(
            "..........00",
            ".........012",
            ".........030",
            "........0420",
            ".......0120.",
            "..00000040..",
            ".0115556110.",
            "016578585610",
            "044669966440",
            "023223222220",
            ".0222222220.",
            "..00032000.."))

    private val DI_CUMIN_SOUP = Grid(12, 12, longArrayOf(0xFFFFFFFF, 0xFFD6DCE8, 0xFF9CA4BC, 0xFF1A101E, 0xFFFFE0B8, 0xFFF2E8C2, 0xFFFFFBEC, 0xFF6A4A26, 0xFFD8C694, 0xFFF4B47A, 0xFF6A543C, 0xFFB0522E, 0xFFD88048, 0xFF7A2E22),
        listOf(
            "........0...",
            "....0...1...",
            "....1..1....",
            "...1...2....",
            "...2........",
            "...333333...",
            ".3344444433.",
            "345556757843",
            "3988a88a8893",
            "3bc999999bd3",
            ".3bbc9cddd3.",
            "..3cccbdd3.."))

    private val DI_BAKED_APPLE = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFF944420, 0xFFE49A5C, 0xFF622614, 0xFF34120E, 0xFFFFB08E, 0xFFF86850, 0xFFD4343A, 0xFF961E34, 0xFF4E1230, 0xFFFFFFFF, 0xFF9AA0B4, 0xFF5E5C74, 0xFFE08C14),
        listOf(
            ".......010..",
            "......0230..",
            "......010...",
            "...000240...",
            "..05663670..",
            "..06566780..",
            ".0566678770.",
            ".0876788890.",
            "0aa678889aa0",
            "aab799999caa",
            "0aaabbbbdaa0",
            ".00aaaaaa00."))

    private val DI_DILL_SAUCE = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFFFFF, 0xFF7CC24A, 0xFF24622C, 0xFFD6E892, 0xFF143A22, 0xFF449236, 0xFFA4C256, 0xFFEEF0F4, 0xFFCED4DE, 0xFF9AA0B4),
        listOf(
            "............",
            "............",
            "............",
            "............",
            "............",
            "..00000000..",
            ".0111231110.",
            "014434536710",
            "087777777780",
            "09998888aaa0",
            ".0aa99aaaa0.",
            "..0099aa00.."))

    private val DI_THYME_TEA = Grid(12, 12, longArrayOf(0xFFD6DCE8, 0xFF1A101E, 0xFF9CA4BC, 0xFF627A50, 0xFF5A5A78, 0xFFE8C25A, 0xFF3E523C, 0xFFC4902C, 0xFFF4B47A, 0xFFD88048, 0xFFB0522E, 0xFF7A2E22, 0xFF3E161C),
        listOf(
            "..........0.",
            "..1...0...2.",
            ".131..2..2..",
            "..13111114..",
            ".156555551..",
            ".1777777711.",
            ".18899abcaa1",
            ".18899abb1a1",
            ".18899abb1b1",
            ".18899abca1.",
            ".18899abb1..",
            "..1111111..."))

    private val DI_PRETZEL = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFD692, 0xFFBC7430, 0xFFE4A656, 0xFFFFFFFF, 0xFF82441A),
        listOf(
            "............",
            "...00..00...",
            ".0012001200.",
            "013453354320",
            "035003500250",
            "020003500040",
            "024313333350",
            ".0233332550.",
            "..03254550..",
            "..03555550..",
            ".0350000250.",
            "..00....00.."))

    private val DI_HONEY_CAKE = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFE684, 0xFFF2E8C2, 0xFF82441A, 0xFFE4A656, 0xFFD8C694, 0xFFFFFFFF, 0xFFBC7430, 0xFF9AA0B4),
        listOf(
            "............",
            "............",
            "....0000000.",
            "...011111110",
            "...022222230",
            "..0444444440",
            "..0522222230",
            ".04444444440",
            "005522222220",
            "677777777776",
            "066688886660",
            ".0066666600."))

    private val DI_BAKED_TROUT = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFF6F2F6, 0xFFD2D6E2, 0xFF66708C, 0xFFF4B47A, 0xFFA2A8BE, 0xFF343652, 0xFFD88048, 0xFFB0522E, 0xFFC49A10, 0xFFF0D22E, 0xFF7A5A08, 0xFF449236, 0xFF24622C, 0xFF143A22),
        listOf(
            "............",
            "............",
            "............",
            "............",
            "...........0",
            "..0000000001",
            ".00222234412",
            "052255535352",
            "446333337733",
            "447778889ab5",
            "00cde4444900",
            "..00000000.."))

    private val DI_PEPPER_GOULASH = Grid(12, 12, longArrayOf(0xFFFFFFFF, 0xFFD6DCE8, 0xFF9CA4BC, 0xFF1A101E, 0xFFFAF0D8, 0xFFD4662C, 0xFFA83C1A, 0xFF9C4422, 0xFF341210, 0xFF161012, 0xFFE8D0A4, 0xFF3A0E0C, 0xFF9C7652, 0xFF6A4A38, 0xFFC8A476),
        listOf(
            "........0...",
            "....0...1...",
            "....1..1....",
            "...1...2....",
            "...2........",
            "..33333333..",
            ".3445556443.",
            "346578889643",
            "3aab66666aa3",
            "3ccccccdddd3",
            ".3dddcdddd3.",
            "..333ed333.."))

    private val DI_HERB_OMELETTE = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFF8C8, 0xFF729636, 0xFFFFE47A, 0xFFA4C256, 0xFFF0C038, 0xFFFFFFFF, 0xFF7A4A10, 0xFF9AA0B4),
        listOf(
            "............",
            "............",
            "............",
            "............",
            "............",
            "...000000...",
            ".0012324500.",
            "063332332560",
            "655555555576",
            "668888888866",
            "006666666600",
            "..00000000.."))

    private val DI_FISH_SOUP = Grid(12, 12, longArrayOf(0xFFFFFFFF, 0xFFD6DCE8, 0xFF9CA4BC, 0xFF1A101E, 0xFFFFF2DC, 0xFFE8C25A, 0xFFD2D6E2, 0xFFA2A8BE, 0xFF66708C, 0xFFFFC45A, 0xFFC4902C, 0xFFFFD09C, 0xFF8A5A16, 0xFF4A2C0C, 0xFFC46638, 0xFF86362A, 0xFFEC9C5C),
        listOf(
            "........0...",
            "....0...1...",
            "....1..1....",
            "...1...2....",
            "...2........",
            "..33333333..",
            ".3444444443.",
            "345678595a43",
            "3baaaacdcab3",
            "3eeebbbbfff3",
            ".3ffeeffff3.",
            "..33ggff33.."))

    private val DI_PEPPER_PERCH = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFEAE68E, 0xFFBEC24E, 0xFF50601E, 0xFFFFFFFF, 0xFF161012, 0xFF8A962E, 0xFF263014, 0xFFCED4DE, 0xFF9AA0B4),
        listOf(
            "............",
            "............",
            "............",
            "............",
            "...........0",
            "..0000000001",
            ".00222234412",
            "012232356362",
            "437733777873",
            "449977999946",
            "005444444500",
            "..00000000.."))

    private val DI_SAFFRON_RICE = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFF6CC, 0xFFD02A1A, 0xFFF2C43A, 0xFFFFE480, 0xFFCC921C, 0xFFFAF0D8, 0xFF8A5A10, 0xFFE8D0A4, 0xFF9C7652, 0xFFC8A476, 0xFF6A4A38),
        listOf(
            "............",
            "............",
            "............",
            "............",
            "...000000...",
            "..01111230..",
            ".0042315500.",
            "063777777760",
            "083333333380",
            "09a8888889b0",
            ".099a8abbb0.",
            "..0aaa9bb0.."))

    private val DI_MINERS_GOULASH = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFB8AEA2, 0xFF887C7A, 0xFFE0DACC, 0xFFD4662C, 0xFFC86E3A, 0xFF662616, 0xFFA83C1A, 0xFF3A0E0C, 0xFF564C54),
        listOf(
            "....0000....",
            "...011110...",
            "..01100110..",
            ".0100..0010.",
            ".0100000010.",
            "020033330020",
            "033454567330",
            "017768774710",
            "091111111190",
            ".0929999990.",
            "..09999990..",
            "...000000..."))

    private val DI_HONEY_PASTRY = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFD692, 0xFFBC7430, 0xFFE4A656, 0xFFFFE684, 0xFFFFC030, 0xFF82441A, 0xFF421E10),
        listOf(
            "............",
            "............",
            "....0000....",
            "...011120...",
            "..01345220..",
            ".0033326600.",
            "013626667320",
            "034577775260",
            "032262222660",
            "062666666660",
            ".0666006660.",
            "..000..000.."))

    private val DI_FISHERS_POT = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFB8AEA2, 0xFFD2D6E2, 0xFFA2A8BE, 0xFF887C7A, 0xFF343652, 0xFFE0DACC, 0xFFE8C25A, 0xFF66708C, 0xFFC4902C, 0xFF7CC24A, 0xFF564C54, 0xFF4A2C0C),
        listOf(
            ".....00.....",
            "....0110....",
            "...0100100..",
            "..010.02130.",
            "..010.0230..",
            ".0400002540.",
            "046777789140",
            "0199a7759910",
            "0b119c9911b0",
            ".014b4bbbb0.",
            ".0bbbbbbbb0.",
            "..0004b000.."))

    private val DI_HERB_BREAD = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFD692, 0xFFE4A656, 0xFFBC7430, 0xFFEAD29C, 0xFFFAEEC8, 0xFF82441A, 0xFF729636),
        listOf(
            "............",
            "............",
            "............",
            "...000000...",
            ".0012222300.",
            "012245224230",
            "022522453360",
            "323333367666",
            "063766766660",
            ".0667666670.",
            "..00666600..",
            "....0000...."))

    private val DI_SAFFRON_CAKE = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFE684, 0xFFD02A1A, 0xFFFFC030, 0xFF5A2208, 0xFFC4A46C, 0xFFEAD29C, 0xFFFFE480, 0xFFF2C43A, 0xFFCC921C, 0xFF8A5A10, 0xFFFFFFFF, 0xFF9AA0B4),
        listOf(
            "............",
            "............",
            "....000.....",
            ".000111000..",
            "01111211110.",
            "033411566660",
            "077733356660",
            "077788895560",
            "08878889aa50",
            "bbc8999accbb",
            "0bbbbbbbbbb0",
            ".000bbbb000."))

    private val DI_SWAMP_SOUP = Grid(12, 12, longArrayOf(0xFFA4C256, 0xFF729636, 0xFF1A101E, 0xFFECC080, 0xFF7E9440, 0xFFD8C694, 0xFFA89064, 0xFF6A543C, 0xFFAEBE6A, 0xFF566E2C, 0xFFCC8E52, 0xFF9C5E38, 0xFF6A362A),
        listOf(
            "............",
            "............",
            "............",
            "........0...",
            "......1.....",
            "..22222222..",
            ".2333333332.",
            "234567484932",
            "2a99999999a2",
            "2bbbaaaaccc2",
            ".2ccbbcccc2.",
            "..22bbcc22.."))

    private val DI_HERO_FEAST = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFE2D4AE, 0xFFBEA886, 0xFFEAA26A, 0xFF662616, 0xFFFFD692, 0xFFE4A656, 0xFFC86E3A, 0xFF9C4422, 0xFF82441A, 0xFF421E10, 0xFFBC7430, 0xFF341210, 0xFFCC8E52, 0xFF9C5E38, 0xFF6A362A),
        listOf(
            "..........0.",
            ".........010",
            ".........022",
            ".....0000200",
            ".000033420..",
            "05663378780.",
            "66697788440.",
            "ab994c84c000",
            "daaaddccdddd",
            "eeeeeeeeeeee",
            "ffffffffffff",
            "000000000000"))

    private val DI_SWEET_FEAST = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFD62A32, 0xFF921022, 0xFF480616, 0xFFFFFBEC, 0xFFF2E8C2, 0xFF82441A, 0xFFE4A656, 0xFFFFE684, 0xFFBC7430, 0xFF421E10, 0xFFFFFFFF, 0xFF9AA0B4),
        listOf(
            ".....0......",
            "....010.....",
            "...02330....",
            "..0444440...",
            "..05555560..",
            ".007899660..",
            "0449966aa40.",
            "055555555560",
            "078799968660",
            "0999666aaaa0",
            "bbbccccccbbb",
            "000bbbbbb000"))

    private val DI_FISH_FEAST = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFD2D6E2, 0xFFC49A10, 0xFF7A5A08, 0xFFFFD09C, 0xFFEC9C5C, 0xFFF6F2F6, 0xFF66708C, 0xFFA2A8BE, 0xFF343652, 0xFFC46638, 0xFF86362A, 0xFF461A26),
        listOf(
            "............",
            "............",
            "............",
            "..........0.",
            "..0000000010",
            ".02345561670",
            "045566188970",
            "456618999594",
            "410899555a44",
            "0899aabc2340",
            ".0444444440.",
            "..00000000.."))

    private val DI_ANCIENT_DISH = Grid(12, 12, longArrayOf(0xFFFFFFE8, 0xFF1A101E, 0xFFFFD044, 0xFFFFF09C, 0xFFA05A16, 0xFFE09C22, 0xFF2A50C0, 0xFFECC474, 0xFFFFECB4, 0xFF9A622C, 0xFFC89244, 0xFF663A1E),
        listOf(
            "............",
            "......0.....",
            ".....11.....",
            "2..110211..2",
            ".11034432113",
            "103333322351",
            "132644445641",
            "177777777771",
            "187777777791",
            "19aaaaaa99b1",
            ".1bbbbbbbb1.",
            "..11111111.."))

    private val DI_PEPPER_TOAST = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFE4A656, 0xFFC4A46C, 0xFF161012, 0xFFFAEEC8, 0xFF8A6A42, 0xFFEAD29C, 0xFFFFF8C8, 0xFFF0C038, 0xFFC4861C),
        listOf(
            "....0000....",
            "..001111000.",
            ".01111111110",
            ".01111111210",
            ".01344443510",
            ".01667786510",
            ".01639992510",
            "014462222510",
            "016322223510",
            "015555555510",
            "011111111110",
            ".0000000000."))

    private val DI_FARM_SAUSAGE = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFD45E3E, 0xFFC6A25E, 0xFFA83428, 0xFFFFFFFF, 0xFF701A1E, 0xFFCED4DE, 0xFF3A0C14, 0xFF9AA0B4, 0xFFFFE47A, 0xFFF0C038),
        listOf(
            "............",
            "............",
            "............",
            "...000000...",
            ".0012112100.",
            "011111111110",
            "033111113330",
            "011111311110",
            "433556655354",
            "457888888774",
            "0044444449a0",
            "..000000000."))

    private val DI_EMBER_ROAST = Grid(12, 12, longArrayOf(0xFFFF7222, 0xFFFFB848, 0xFF1A101E, 0xFFEAA26A, 0xFF9C4422, 0xFFC86E3A, 0xFFFFF0A8, 0xFF662616, 0xFFFFFFFF, 0xFF341210, 0xFF9AA0B4),
        listOf(
            "............",
            "........0...",
            "...1........",
            ".....22...1.",
            "...223422...",
            "..23554542..",
            ".2350560472.",
            "225540470722",
            "889477077988",
            "88a999999a88",
            "2888aaaa8882",
            ".2288888822."))

    private val DI_MOON_LOAF = Grid(12, 12, longArrayOf(0xFFFFFFFF, 0xFFE4ECFF, 0xFFB4C0E6, 0xFF1A101E, 0xFF4A4E88, 0xFF7E88C0),
        listOf(
            "............",
            "..........0.",
            "..1......2.2",
            "...333333...",
            "..30114123..",
            ".3011411223.",
            "301141122253",
            "311241255553",
            "312554155553",
            "355555455553",
            ".3355555533.",
            "...333333..."))

    private val DI_GLOW_PUDDING = Grid(12, 12, longArrayOf(0xFFFFFFE0, 0xFF1A101E, 0xFFF2FF9A, 0xFFD4A82C, 0xFF8EBE1E, 0xFFCCEC44, 0xFFFFFFFF, 0xFF4E7A10),
        listOf(
            "............",
            "............",
            "..........0.",
            ".0.111111...",
            "..12333341..",
            "..12255441..",
            "..12255441.2",
            ".1220554441.",
            ".1222054441.",
            "165554477761",
            "166666666661",
            ".1116666111."))

    private val DI_GOLD_STRUDEL = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFFFFFE8, 0xFFFFF09C, 0xFFFFFFFF, 0xFFFFD044, 0xFFE09C22, 0xFFA05A16, 0xFF5A221E),
        listOf(
            "............",
            "........000.",
            ".......01220",
            ".....0023445",
            "...001226566",
            "..0122356760",
            "00236457660.",
            "1224536600..",
            "24556660....",
            "4566600.....",
            "66600.......",
            "000........."))

    private val DI_DRAGON_CHILI = Grid(12, 12, longArrayOf(0xFFFFF0A8, 0xFF1A101E, 0xFFFF7222, 0xFFFFA88A, 0xFF860E1C, 0xFFCE2222, 0xFFFF5A3A, 0xFFFAF0D8, 0xFF3E0616, 0xFFE8D0A4, 0xFF9C7652, 0xFFC8A476, 0xFF6A4A38),
        listOf(
            "............",
            "...........0",
            ".........112",
            "........1341",
            ".......1351.",
            "...11111641.",
            ".1177776811.",
            "176666686571",
            "195565565591",
            "1ab999999ac1",
            ".1aab9bccc1.",
            "..1bbbacc1.."))

    private val DI_MIST_ROLLS = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFF9AE0C4, 0xFF227A72, 0xFFEEF0F4, 0xFFCED4DE, 0xFF164A52, 0xFFD6DCE8, 0xFFFFFFFF, 0xFF48AE96, 0xFFFFC45A, 0xFF102636),
        listOf(
            "............",
            ".....00.....",
            "....0120....",
            "...013450...",
            "6708439450..",
            "..00844500.6",
            ".018aaaa820.",
            "013945139450",
            "084445844450",
            "055555555550",
            ".0050000500.",
            "...0....0.6."))

    private val DI_WISP_BROTH = Grid(12, 12, longArrayOf(0xFF7CD8E0, 0xFFFFFFFF, 0xFFC8FAFA, 0xFF1A101E, 0xFF9CAA94, 0xFF74CCD0, 0xFF1E607A, 0xFF3898A4, 0xFF748274, 0xFF525E58, 0xFF343C3C),
        listOf(
            "............",
            "............",
            "......0.....",
            ".....010....",
            "......2.....",
            "..33333333..",
            ".3444444443.",
            "345552065743",
            "387777777783",
            "39998888aaa3",
            ".3aa99aaaa3.",
            "..3399aa33.."))

    private val DI_KINGS_FEAST = Grid(12, 12, longArrayOf(0xFFD6DCE8, 0xFF9CA4BC, 0xFF1A101E, 0xFFE2D4AE, 0xFFFFD692, 0xFFE4A656, 0xFFBC7430, 0xFFF8F0D6, 0xFFBEA886, 0xFF866E5A, 0xFF4A3634, 0xFFFFF09C, 0xFF82441A, 0xFF421E10, 0xFFE09C22, 0xFFFFD044, 0xFF5A221E, 0xFFD62A32),
        listOf(
            ".......0....",
            "......1.....",
            ".......0....",
            ".2..2222..2.",
            "232245562272",
            "288454565792",
            ".29555666a2.",
            "2bc66ccccdb2",
            "befddccddfeb",
            "bbgefddfeehb",
            "2bbbeeeebbb2",
            ".222bbbb222."))

    private val DI_HORSERADISH_SAUCE = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFF0F6FF, 0xFF525C84, 0xFFC8D4E8, 0xFF262848, 0xFFFFE0B8, 0xFFECE0C4, 0xFFFFFAEC, 0xFF968266, 0xFFF2E8C2, 0xFFD8C694, 0xFFF4B47A, 0xFFB0522E, 0xFF7A2E22, 0xFFD88048),
        listOf(
            "............",
            "..........0.",
            ".........010",
            ".........020",
            "........030.",
            "..000000140.",
            ".0556789250.",
            "05a998999a50",
            "0bbaaaaaabb0",
            "0ccccccdddd0",
            ".0dddcdddd0.",
            "..000ed000.."))

    private val DI_SMOKED_HORSERADISH = Grid(12, 12, longArrayOf(0xFF1A101E, 0xFFEAA26A, 0xFF9C4422, 0xFFC86E3A, 0xFFFFFFFF, 0xFF341210, 0xFF9AA0B4, 0xFFCED4DE, 0xFFECE0C4, 0xFF662616, 0xFF968266, 0xFFC8B692, 0xFFEEF4FA),
        listOf(
            "............",
            "............",
            "............",
            "............",
            ".....00.....",
            "..0001200...",
            ".0131211200.",
            "045155321540",
            "446557899544",
            "044768abac40",
            ".0444444440.",
            "..00000000.."))

    private val DI_GINGER_TEA = Grid(12, 12, longArrayOf(0xFFD6DCE8, 0xFF1A101E, 0xFF9CA4BC, 0xFF627A50, 0xFF222E2A, 0xFFE8C25A, 0xFFFFFFFF, 0xFF74E0E4, 0xFF3E523C, 0xFFC4902C, 0xFF36A8B8, 0xFF748274, 0xFF525E58, 0xFF343C3C, 0xFF1C2024),
        listOf(
            "........0...",
            "....0...1...",
            "....2..131..",
            "..11111141..",
            ".155675851..",
            ".199aa99911.",
            ".1bbccddecd1",
            ".1bbccddd1c1",
            ".1bbccddd1d1",
            ".1bbccddec1.",
            ".1bbccddd1..",
            "..1111111..."))

    private val DM_BREAD = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFFFD692, 0xFFE4A656, 0xFFE7BC79, 0xFFD3A366, 0xFFBC7430, 0xFFD08D43, 0xFF82441A),
        listOf(
            "........",
            "..0000..",
            ".000000.",
            "01223450",
            "02246770",
            "06577770",
            ".077770.",
            "..0000.."))

    private val DM_HONEY_PORRIDGE = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFAB7B55, 0xFFCC8E52, 0xFF834A31, 0xFFECC080, 0xFFECC38A, 0xFFF8E7A3, 0xFFF2D7AB, 0xFF9B623E, 0xFFB47645, 0xFFA2774E, 0xFF896347, 0xFF6A362A),
        listOf(
            "......0.",
            ".....010",
            "..000230",
            ".000020.",
            "04567540",
            "089ab880",
            ".0cccc0.",
            "..0000.."))

    private val DM_CUMIN_SOUP = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFEAEDF3, 0xFFB9C0D2, 0xFF9CA4BC, 0xFFFFE0B8, 0xFFF2E8C2, 0xFFFFE4BD, 0xFFF8E0B8, 0xFFD8C694, 0xFFD28354, 0xFFD8BD87, 0xFFE6B47A, 0xFFB7714E, 0xFFB0522E, 0xFFD88048, 0xFF954028, 0xFF7A2E22),
        listOf(
            ".....0..",
            "....010.",
            "..0020..",
            ".030000.",
            "04567840",
            "09abbac0",
            ".0defg0.",
            "..0000.."))

    private val DM_BAKED_APPLE = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFE49A5C, 0xFF7B351A, 0xFF944420, 0xFFFB8C6F, 0xFFF86850, 0xFFE64E45, 0xFFB52937, 0xFF961E34, 0xFFFFFFFF, 0xFFE68482, 0xFF721832, 0xFF563752, 0xFFCCCFD9),
        listOf(
            "....00..",
            "...0120.",
            "..00300.",
            ".045670.",
            "00658700",
            "09abbc90",
            "099dd990",
            ".000000."))

    private val DM_DILL_SAUCE = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFFFFFFF, 0xFFEAF3C8, 0xFFA9D56E, 0xFF24622C, 0xFFD1E0AA, 0xFFDEE2E9, 0xFFB9CB9A, 0xFFC9D9A5, 0xFF9FB185, 0xFFC4C8D4, 0xFF9AA0B4, 0xFFCED4DE),
        listOf(
            "........",
            "........",
            "..0000..",
            ".000000.",
            "01234510",
            "067889a0",
            ".0bcbb0.",
            "..0000.."))

    private val DM_THYME_TEA = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFB9C0D2, 0xFF627A50, 0xFF9CA4BC, 0xFF7B7F9A, 0xFFC49034, 0xFFD6A943, 0xFFF4B47A, 0xFFD88048, 0xFF954028, 0xFF7A2E22, 0xFFB0522E),
        listOf(
            "......0.",
            "..000010",
            ".020340.",
            "0056660.",
            "00789ab0",
            "00789aa0",
            ".0789a0.",
            "..0000.."))

    private val DM_PRETZEL = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFFFD692, 0xFFBC7430, 0xFFE4A656, 0xFFD08D43, 0xFF82441A, 0xFFC0A18C, 0xFFB37538, 0xFF9F5C25),
        listOf(
            "........",
            ".000000.",
            "01123320",
            "04535260",
            "02333750",
            ".035550.",
            ".070080.",
            "..0000.."))

    private val DM_HONEY_CAKE = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFFFE684, 0xFFE4A656, 0xFFEBC78C, 0xFFB37538, 0xFFDDB997, 0xFFCA9D62, 0xFFD7AE79, 0xFFF2E8C2, 0xFFFFFFFF, 0xFFCCCFD9),
        listOf(
            "........",
            "...0000.",
            "..011110",
            ".0233340",
            ".0233340",
            "05677780",
            "099aa990",
            ".000000."))

    private val DM_BAKED_TROUT = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFF6F2F6, 0xFFA2A8BE, 0xFFD2D6E2, 0xFFBABFD0, 0xFF848CA5, 0xFFCBAE83, 0xFFF4B47A, 0xFF9F784D, 0xFF8B706A, 0xFF8B615D, 0xFFD88D3B, 0xFF70708C, 0xFF347A31, 0xFF84774E, 0xFFDCA745),
        listOf(
            "........",
            "........",
            "..00000.",
            ".0000010",
            "02345630",
            "0789abc0",
            "00de7f00",
            ".000000."))

    private val DM_PEPPER_GOULASH = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFEAEDF3, 0xFFB9C0D2, 0xFF9CA4BC, 0xFFFAF0D8, 0xFFE7AB82, 0xFFB85527, 0xFF6E2715, 0xFFD19679, 0xFFC2A37B, 0xFF9C7652, 0xFFA25936, 0xFFA24329, 0xFF894A38, 0xFFA98D6E, 0xFF6A4A38),
        listOf(
            ".....0..",
            "....010.",
            "..0020..",
            ".030000.",
            "04567840",
            "09abcde0",
            ".0faff0.",
            "..0000.."))

    private val DM_HERB_OMELETTE = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFFFFFFF, 0xFFFFE47A, 0xFFB8BD58, 0xFFD1D368, 0xFFF0C038, 0xFFC5B076),
        listOf(
            "........",
            "........",
            "...00...",
            ".000000.",
            "01234510",
            "01666610",
            "00111100",
            ".000000."))

    private val DM_FISH_SOUP = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFEAEDF3, 0xFFB9C0D2, 0xFF9CA4BC, 0xFFFFF2DC, 0xFFF3E4DC, 0xFFD0CDCD, 0xFFFFDB9B, 0xFFF3DA9B, 0xFFE19B6A, 0xFFC47B32, 0xFFE1B064, 0xFFC49559, 0xFF88482A, 0xFFC28363, 0xFF86362A, 0xFFD8814A),
        listOf(
            ".....0..",
            "....010.",
            "..0020..",
            ".030000.",
            "04567840",
            "09abcde0",
            ".0fgff0.",
            "..0000.."))

    private val DM_PEPPER_PERCH = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFEAE68E, 0xFFBEC24E, 0xFF50601E, 0xFFC4CA96, 0xFFFFFFFF, 0xFF606864, 0xFF3B4819, 0xFF9AA0B4, 0xFF6D7B26, 0xFF8A8788),
        listOf(
            "........",
            "........",
            "..00000.",
            ".0000010",
            "01223420",
            "05676890",
            "00a55a00",
            ".000000."))

    private val DM_SAFFRON_RICE = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFFFF6CC, 0xFFE79073, 0xFFF2C43A, 0xFFFAF0D8, 0xFFAD5A15, 0xFFAB7616, 0xFF8A5A10, 0xFFC2A37B, 0xFFEDC458, 0xFFEDCA6F, 0xFFEDC446, 0xFFA98D6E, 0xFF9C7652, 0xFFC8A476, 0xFF836045, 0xFF6A4A38),
        listOf(
            "........",
            "........",
            "..0000..",
            ".011230.",
            "04356740",
            "089aabc0",
            ".0defg0.",
            "..0000.."))

    private val DM_MINERS_GOULASH = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFB8AEA2, 0xFF887C7A, 0xFFE0DACC, 0xFFCCC4B7, 0xFFBE5123, 0xFF974621, 0xFFA83C1A, 0xFF564C54, 0xFFA0958E, 0xFF877D7B),
        listOf(
            "...00...",
            "..0110..",
            ".011110.",
            "02133120",
            "04567540",
            "089aaa80",
            ".088880.",
            "..0000.."))

    private val DM_HONEY_PASTRY = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFFFD692, 0xFFDDA561, 0xFFF1BE74, 0xFFE4A656, 0xFFBC7430, 0xFF9F5C25, 0xFFF1B343, 0xFF623115, 0xFFD08D30, 0xFFB37538, 0xFF82441A),
        listOf(
            "........",
            "...00...",
            "..0120..",
            ".034560.",
            "03788960",
            "0a5b6bb0",
            ".0bbbb0.",
            "..0000.."))

    private val DM_FISHERS_POT = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFB8AEA2, 0xFFC5C2C2, 0xFFADABB0, 0xFFA0958E, 0xFFD2D6E2, 0xFF887C7A, 0xFFD2A943, 0xFFE8C25A, 0xFFA7995A, 0xFFC4902C, 0xFF564C54, 0xFF6F6440, 0xFF8D6E40, 0xFF877D7B),
        listOf(
            "...00...",
            "..0110..",
            ".011230.",
            ".040560.",
            "04789a40",
            "0b1cdeb0",
            ".0bbbb0.",
            "..0000.."))

    private val DM_HERB_BREAD = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFFFD692, 0xFFE4A656, 0xFFE7BC79, 0xFFBC7430, 0xFFD08D43, 0xFFD3A366, 0xFF9F7430, 0xFF82441A, 0xFF825C25),
        listOf(
            "........",
            "...00...",
            ".000000.",
            "01232240",
            "02556780",
            "08988880",
            ".008800.",
            "..0000.."))

    private val DM_SAFFRON_CAKE = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFFFE684, 0xFFFFD35A, 0xFFF4DC84, 0xFFF4DC90, 0xFFEAD29C, 0xFFFFE480, 0xFFF8C235, 0xFFDFB235, 0xFFD7BB84, 0xFFFFFFFF, 0xFFF2C45D, 0xFFDFAB2B, 0xFFCC921C, 0xFF927D62),
        listOf(
            "........",
            "..0000..",
            ".001100.",
            "02213450",
            "06678950",
            "0abcdea0",
            "0aaaaaa0",
            ".000000."))

    private val DM_SWAMP_SOUP = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFF729636, 0xFFECC080, 0xFFE2C080, 0xFFCAA872, 0xFFCDBF75, 0xFFB5AA60, 0xFFB47645, 0xFF796632, 0xFF917E3F, 0xFF60522B, 0xFF9B623E, 0xFF6A362A, 0xFF9C5E38),
        listOf(
            "........",
            "........",
            "..0000..",
            ".000100.",
            "02345620",
            "07899ab0",
            ".0cdcc0.",
            "..0000.."))

    private val DM_HERO_FEAST = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFE2D4AE, 0xFFBEA886, 0xFFFFD692, 0xFFE4A656, 0xFFEAA26A, 0xFFB2592E, 0xFFBE6E3A, 0xFFD08D43, 0xFF82441A, 0xFF974A28, 0xFF9C4422, 0xFF662616, 0xFF9C5E38, 0xFF6F3E24, 0xFFB47645, 0xFF683824, 0xFF6A362A),
        listOf(
            "......0.",
            "....0010",
            ".0000220",
            "0345670.",
            "089abc00",
            "0defgff0",
            "0hhhhhh0",
            ".000000."))

    private val DM_SWEET_FEAST = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFD62A32, 0xFFFFFBEC, 0xFFC88587, 0xFFEBC78C, 0xFFF2E7A3, 0xFFD7AE79, 0xFF82441A, 0xFFF8F1D7, 0xFFF2E8C2, 0xFFBA966E, 0xFFD08D43, 0xFF9F5C25, 0xFF623115, 0xFFFFFFFF, 0xFFCCCFD9),
        listOf(
            "...0....",
            "..010...",
            ".02320..",
            ".045670.",
            "0896a970",
            "0bbc7dd0",
            "0eeffee0",
            ".000000."))

    private val DM_FISH_FEAST = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFF9F7A0C, 0xFFF5B67C, 0xFFF1C7A9, 0xFFE4E4EC, 0xFF9CA3B7, 0xFFFFD09C, 0xFF6B6F88, 0xFF6B6957, 0xFF66708C, 0xFFD2D0BE, 0xFF343652, 0xFF7C4E45, 0xFFB96943, 0xFFC48024),
        listOf(
            "........",
            "........",
            "..00000.",
            ".0123450",
            "06347890",
            "0abcde60",
            ".066660.",
            "..0000.."))

    private val DM_ANCIENT_DISH = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFFFFFE8, 0xFFFFD044, 0xFFFFF09C, 0xFFFFE070, 0xFFEFC65F, 0xFFF5DA88, 0xFFECC474, 0xFFC68F45, 0xFFE6B074, 0xFFCCA770, 0xFFDAAB5C, 0xFFC39350, 0xFF804E25, 0xFF663A1E),
        listOf(
            "........",
            "...00...",
            ".001200.",
            "01334250",
            "06788980",
            "0abbbcd0",
            ".0eeee0.",
            "..0000.."))

    private val DM_PEPPER_TOAST = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFE4A656, 0xFFFAEEC8, 0xFF8A6A42, 0xFFF2E0B2, 0xFFC49544, 0xFFA78757),
        listOf(
            "..0000..",
            ".001100.",
            "00111110",
            "00122310",
            "01455610",
            "01366310",
            "01111110",
            ".000000."))

    private val DM_FARM_SAUSAGE = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFD45E3E, 0xFFBE4933, 0xFFD39993, 0xFF852723, 0xFF9AA0B4, 0xFFB78C8E, 0xFFFFFFFF, 0xFFFFF1BC, 0xFFF0C038),
        listOf(
            "........",
            "...00...",
            ".000000.",
            "01111110",
            "02111220",
            "03455460",
            "00777890",
            ".000000."))

    private val DM_EMBER_ROAST = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFEAA26A, 0xFFC86E3A, 0xFF9C4422, 0xFFE37022, 0xFFCD5B22, 0xFF81351C, 0xFFFFFFFF, 0xFF672B19, 0xFF4D1C13, 0xFFCCCFD9),
        listOf(
            "........",
            "........",
            "..0000..",
            ".012330.",
            "00245600",
            "07899970",
            "077aa770",
            ".000000."))

    private val DM_MOON_LOAF = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFE4ECFF, 0xFFB4C0E6, 0xFFFFFFFF, 0xFFF1F5FF, 0xFF979DC3, 0xFF99A4D3, 0xFF7E88C0, 0xFFB1BADF),
        listOf(
            "........",
            "..0000..",
            ".010020.",
            ".031120.",
            "04152670",
            "08777770",
            ".077770.",
            "..0000.."))

    private val DM_GLOW_PUDDING = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFF2FF9A, 0xFFD4CA38, 0xFFD0B32C, 0xFF8EBE1E, 0xFFDFF56F, 0xFFADD531, 0xFFFFFFFF, 0xFF6E9C17),
        listOf(
            "........",
            "...00...",
            "..0000..",
            ".012340.",
            ".0156410",
            "07554870",
            "07777770",
            ".000000."))

    private val DM_GOLD_STRUDEL = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFFFF09C, 0xFFFFF7C2, 0xFFFFD044, 0xFFFFFFE8, 0xFFA05A1A, 0xFFA05A16, 0xFFEFB633, 0xFFC07B1C),
        listOf(
            ".....0..",
            "....000.",
            "..001230",
            ".0411560",
            "0217560.",
            "038660..",
            "06600...",
            ".00....."))

    private val DM_DRAGON_CHILI = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFFFA88A, 0xFFC2401F, 0xFFE63E2E, 0xFFFAF0D8, 0xFFFF5A3A, 0xFFFCA589, 0xFFFC5A3A, 0xFFCE2222, 0xFFC2A37B, 0xFFCE634C, 0xFFE8956F, 0xFFCE4C3A, 0xFFA98D6E, 0xFF9C7652, 0xFFC8A476, 0xFF836045, 0xFF6A4A38),
        listOf(
            "........",
            ".....00.",
            "...00120",
            ".0000300",
            "04567840",
            "09abbcd0",
            ".0efgh0.",
            "..0000.."))

    private val DM_MIST_ROLLS = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFF9AE0C4, 0xFF227A72, 0xFFEAEDF3, 0xFF48AE96, 0xFFCED4DE, 0xFFCECC9C, 0xFF164A52, 0xFFC4D2AD, 0xFF133844, 0xFF55837D, 0xFF8BB984, 0xFF2F7C74, 0xFF728F98, 0xFFD6DCE8),
        listOf(
            "........",
            "...00...",
            ".00120..",
            "0345670.",
            "0189ab70",
            "0cd7cd70",
            ".07007e0",
            "..00000."))

    private val DM_WISP_BROTH = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFF7CD8E0, 0xFFC8FAFA, 0xFF9CAA94, 0xFF88BBB2, 0xFF9CBBB2, 0xFF8CAA94, 0xFF88AA9C, 0xFF637066, 0xFF457B7E, 0xFF568D8C, 0xFF366A70, 0xFF545F58, 0xFF343C3C, 0xFF525E58),
        listOf(
            "........",
            "....0...",
            "..0010..",
            ".000200.",
            "03456730",
            "089aabc0",
            ".0dedd0.",
            "..0000.."))

    private val DM_KINGS_FEAST = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFB9C0D2, 0xFFD6DCE8, 0xFFD0BE9A, 0xFFDEBF8C, 0xFFF1BE74, 0xFFD08D43, 0xFFEECB96, 0xFFBFAF98, 0xFFFFF09C, 0xFFA17143, 0xFF9F5C25, 0xFF663D25, 0xFF9D5F20, 0xFF623115, 0xFFE09C22, 0xFFEFC667, 0xFFEFC65F),
        listOf(
            "....0...",
            "...010..",
            ".000200.",
            "03456780",
            "09a6bc90",
            "09deefg0",
            "099hh990",
            ".000000."))

    private val DM_HORSERADISH_SAUCE = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFA1A9C1, 0xFFC8D4E8, 0xFFFFE0B8, 0xFFF8E0B8, 0xFFEFE4C3, 0xFFF2E8C2, 0xFFE5D3A6, 0xFFD28354, 0xFFC48354, 0xFFC48C61, 0xFFA9714E, 0xFFB7714E, 0xFF7A2E22, 0xFFB0522E),
        listOf(
            "........",
            ".....00.",
            "..000010",
            ".0000200",
            "03456730",
            "089aabc0",
            ".0dedd0.",
            "..0000.."))

    private val DM_SMOKED_HORSERADISH = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFEAA26A, 0xFF9C4422, 0xFFFFFFFF, 0xFFD98852, 0xFF682B19, 0xFFB4BAC9, 0xFFB4BABC, 0xFFAF9C7C, 0xFF7E543E),
        listOf(
            "........",
            "........",
            "..000...",
            ".001200.",
            "03454230",
            "03678930",
            ".033330.",
            "..0000.."))

    private val DM_GINGER_TEA = Grid(8, 8, longArrayOf(0xFF1A101E, 0xFFD6DCE8, 0xFF9CA4BC, 0xFF42543D, 0xFFD6A943, 0xFF55C4CE, 0xFFC49034, 0xFF748274, 0xFF525E58, 0xFF343C3C, 0xFF434D4A),
        listOf(
            ".....0..",
            "..00010.",
            ".002030.",
            "0045640.",
            "007899a0",
            "00789990",
            ".078990.",
            "..0000.."))

    private val PL_0_0 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFE8D0A4, 0xFFC8A476, 0xFF6A4A38, 0xFF9C7652),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0011111111122200..",
            ".011111333333222220.",
            ".011133333333332440.",
            "01114444444444444440",
            "03111444222222244430",
            ".012222422222444440.",
            ".033222244444444330.",
            "..0033344444433300..",
            "....000033330000....",
            "........0000........"))

    private val PL_0_1 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFE8D0A4, 0xFFB0522E, 0xFFC8A476, 0xFF6A4A38, 0xFF9C7652),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012211111122300..",
            ".012211444444332230.",
            ".021144444444443520.",
            "01215555555555555250",
            "04211555333333355240",
            ".012333533333555250.",
            ".044323355555525440.",
            "..0044455555544400..",
            "....000044440000....",
            "........0000........"))

    private val PL_0_2 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFE8D0A4, 0xFFB0522E, 0xFFF4B47A, 0xFFC8A476, 0xFF6A4A38, 0xFF9C7652),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012311311132400..",
            ".013211555555442340.",
            ".021155555555554620.",
            "01316666666666666360",
            "05211666444444466250",
            ".013444644444666360.",
            ".055423466666326550.",
            "..0055566636655500..",
            "....000055550000....",
            "........0000........"))

    private val PL_0_3 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFE8D0A4, 0xFFB0522E, 0xFFF4B47A, 0xFFFFD044, 0xFFC8A476, 0xFF6A4A38, 0xFF9C7652),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012314444132500..",
            ".013244666666442350.",
            ".024466666666664420.",
            "01347777777777774370",
            "06244777555555544260",
            ".013544755555447370.",
            ".066523577777327660.",
            "..0066677737766600..",
            "....000066660000....",
            "........0000........"))

    private val PL_0_4 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFE8D0A4, 0xFFB0522E, 0xFFF4B47A, 0xFFFFD044, 0xFFC8A476, 0xFF6A4A38, 0xFF9CC6FF, 0xFF9C7652, 0xFFE0F0FF),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012314444132500..",
            ".013244666666442350.",
            ".024466666666664420.",
            "01748888888888884780",
            "06244888555555544260",
            ".013544855555448380.",
            ".066573588888327660.",
            "..0066688898866600..",
            "....000066660000....",
            "........0000........"))

    private val PL_1_0 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFFFD09C, 0xFFEC9C5C, 0xFF86362A, 0xFFC46638),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0011111111122200..",
            ".011111333333222220.",
            ".011133333333332440.",
            "01114444444444444440",
            "03111444222222244430",
            ".012222422222444440.",
            ".033222244444444330.",
            "..0033344444433300..",
            "....000033330000....",
            "........0000........"))

    private val PL_1_1 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFFFD09C, 0xFF9A622C, 0xFFEC9C5C, 0xFF86362A, 0xFFC46638),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012211111122300..",
            ".012211444444332230.",
            ".021144444444443520.",
            "01215555555555555250",
            "04211555333333355240",
            ".012333533333555250.",
            ".044323355555525440.",
            "..0044455555544400..",
            "....000044440000....",
            "........0000........"))

    private val PL_1_2 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFFFD09C, 0xFF9A622C, 0xFFECC474, 0xFFEC9C5C, 0xFF86362A, 0xFFC46638),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012311311132400..",
            ".013211555555442340.",
            ".021155555555554620.",
            "01316666666666666360",
            "05211666444444466250",
            ".013444644444666360.",
            ".055423466666326550.",
            "..0055566636655500..",
            "....000055550000....",
            "........0000........"))

    private val PL_1_3 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFFFD09C, 0xFF9A622C, 0xFFECC474, 0xFFFFD044, 0xFFEC9C5C, 0xFF86362A, 0xFFC46638),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012314444132500..",
            ".013244666666442350.",
            ".024466666666664420.",
            "01347777777777774370",
            "06244777555555544260",
            ".013544755555447370.",
            ".066523577777327660.",
            "..0066677737766600..",
            "....000066660000....",
            "........0000........"))

    private val PL_1_4 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFFFD09C, 0xFF9A622C, 0xFFECC474, 0xFFFFD044, 0xFFEC9C5C, 0xFF86362A, 0xFF6EBC9A, 0xFFC46638, 0xFFB0E4C6),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012314444132500..",
            ".013244666666442350.",
            ".024466666666664420.",
            "01748888888888884780",
            "06244888555555544260",
            ".013544855555448380.",
            ".066573588888327660.",
            "..0066688898866600..",
            "....000066660000....",
            "........0000........"))

    private val PL_2_0 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFF0F6FF, 0xFFC8D4E8, 0xFF525C84, 0xFF8E9EBE),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0011111111122200..",
            ".011111333333222220.",
            ".011133333333332440.",
            "01114444444444444440",
            "03111444222222244430",
            ".012222422222444440.",
            ".033222244444444330.",
            "..0033344444433300..",
            "....000033330000....",
            "........0000........"))

    private val PL_2_1 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFF0F6FF, 0xFF2A50C0, 0xFFC8D4E8, 0xFF525C84, 0xFF8E9EBE),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012211111122300..",
            ".012211444444332230.",
            ".021144444444443520.",
            "01215555555555555250",
            "04211555333333355240",
            ".012333533333555250.",
            ".044323355555525440.",
            "..0044455555544400..",
            "....000044440000....",
            "........0000........"))

    private val PL_2_2 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFF0F6FF, 0xFF2A50C0, 0xFF9CC6FF, 0xFFC8D4E8, 0xFF525C84, 0xFF8E9EBE),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012311311132400..",
            ".013211555555442340.",
            ".021155555555554620.",
            "01316666666666666360",
            "05211666444444466250",
            ".013444644444666360.",
            ".055423466666326550.",
            "..0055566636655500..",
            "....000055550000....",
            "........0000........"))

    private val PL_2_3 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFF0F6FF, 0xFF2A50C0, 0xFF9CC6FF, 0xFFFFD044, 0xFFC8D4E8, 0xFF525C84, 0xFF8E9EBE),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012314444132500..",
            ".013244666666442350.",
            ".024466666666664420.",
            "01347777777777774370",
            "06244777555555544260",
            ".013544755555447370.",
            ".066523577777327660.",
            "..0066677737766600..",
            "....000066660000....",
            "........0000........"))

    private val PL_2_4 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFF0F6FF, 0xFF2A50C0, 0xFF9CC6FF, 0xFFFFD044, 0xFFC8D4E8, 0xFF525C84, 0xFFD6DCE8, 0xFF8E9EBE, 0xFFFFFFFF),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012314444132500..",
            ".013244666666442350.",
            ".024466666666664420.",
            "01748888888888884780",
            "06244888555555544260",
            ".013544855555448380.",
            ".066573588888327660.",
            "..0066688898866600..",
            "....000066660000....",
            "........0000........"))

    private val PL_3_0 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFFFF09C, 0xFFFFD044, 0xFFA05A16, 0xFFE09C22),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0011111111122200..",
            ".011111333333222220.",
            ".011133333333332440.",
            "01114444444444444440",
            "03111444222222244430",
            ".012222422222444440.",
            ".033222244444444330.",
            "..0033344444433300..",
            "....000033330000....",
            "........0000........"))

    private val PL_3_1 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFFFF09C, 0xFF9A622C, 0xFFFFD044, 0xFFA05A16, 0xFFE09C22),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012211111122300..",
            ".012211444444332230.",
            ".021144444444443520.",
            "01215555555555555250",
            "04211555333333355240",
            ".012333533333555250.",
            ".044323355555525440.",
            "..0044455555544400..",
            "....000044440000....",
            "........0000........"))

    private val PL_3_2 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFFFF09C, 0xFF9A622C, 0xFFECC474, 0xFFFFD044, 0xFFA05A16, 0xFFE09C22),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012311311132400..",
            ".013211555555442340.",
            ".021155555555554620.",
            "01316666666666666360",
            "05211666444444466250",
            ".013444644444666360.",
            ".055423466666326550.",
            "..0055566636655500..",
            "....000055550000....",
            "........0000........"))

    private val PL_3_3 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFFFF09C, 0xFF9A622C, 0xFFECC474, 0xFFFFFFE8, 0xFFFFD044, 0xFFA05A16, 0xFFE09C22),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012314444132500..",
            ".013244666666442350.",
            ".024466666666664420.",
            "01347777777777774370",
            "06244777555555544260",
            ".013544755555447370.",
            ".066523577777327660.",
            "..0066677737766600..",
            "....000066660000....",
            "........0000........"))

    private val PL_3_4 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFFFF09C, 0xFF9A622C, 0xFFECC474, 0xFFFFFFE8, 0xFFFFD044, 0xFFA05A16, 0xFFFF9888, 0xFFE09C22, 0xFFFFE4DC),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012314444132500..",
            ".013244666666442350.",
            ".024466666666664420.",
            "01748888888888884780",
            "06244888555555544260",
            ".013544855555448380.",
            ".066573588888327660.",
            "..0066688898866600..",
            "....000066660000....",
            "........0000........"))

    private val PL_4_0 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFF9EE8BC, 0xFF5AC08C, 0xFF1A5E46, 0xFF2E8E66),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0011111111122200..",
            ".011111333333222220.",
            ".011133333333332440.",
            "01114444444444444440",
            "03111444222222244430",
            ".012222422222444440.",
            ".033222244444444330.",
            "..0033344444433300..",
            "....000033330000....",
            "........0000........"))

    private val PL_4_1 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFF9EE8BC, 0xFFE09C22, 0xFF5AC08C, 0xFF1A5E46, 0xFF2E8E66),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012211111122300..",
            ".012211444444332230.",
            ".021144444444443520.",
            "01215555555555555250",
            "04211555333333355240",
            ".012333533333555250.",
            ".044323355555525440.",
            "..0044455555544400..",
            "....000044440000....",
            "........0000........"))

    private val PL_4_2 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFF9EE8BC, 0xFFE09C22, 0xFFFFF09C, 0xFF5AC08C, 0xFF1A5E46, 0xFF2E8E66),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012311311132400..",
            ".013211555555442340.",
            ".021155555555554620.",
            "01316666666666666360",
            "05211666444444466250",
            ".013444644444666360.",
            ".055423466666326550.",
            "..0055566636655500..",
            "....000055550000....",
            "........0000........"))

    private val PL_4_3 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFF9EE8BC, 0xFFE09C22, 0xFFFFF09C, 0xFFFFD044, 0xFF5AC08C, 0xFF1A5E46, 0xFF2E8E66),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012314444132500..",
            ".013244666666442350.",
            ".024466666666664420.",
            "01347777777777774370",
            "06244777555555544260",
            ".013544755555447370.",
            ".066523577777327660.",
            "..0066677737766600..",
            "....000066660000....",
            "........0000........"))

    private val PL_4_4 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFF9EE8BC, 0xFFE09C22, 0xFFFFF09C, 0xFFFFD044, 0xFF5AC08C, 0xFF1A5E46, 0xFFD6DCE8, 0xFF2E8E66, 0xFFFFFFFF),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012314444132500..",
            ".013244666666442350.",
            ".024466666666664420.",
            "01748888888888884780",
            "06244888555555544260",
            ".013544855555448380.",
            ".066573588888327660.",
            "..0066688898866600..",
            "....000066660000....",
            "........0000........"))

    private val PL_5_0 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFD8B0F4, 0xFFAE70D8, 0xFF50247A, 0xFF7E40AE),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0011111111122200..",
            ".011111333333222220.",
            ".011133333333332440.",
            "01114444444444444440",
            "03111444222222244430",
            ".012222422222444440.",
            ".033222244444444330.",
            "..0033344444433300..",
            "....000033330000....",
            "........0000........"))

    private val PL_5_1 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFD8B0F4, 0xFFE09C22, 0xFFAE70D8, 0xFF50247A, 0xFF7E40AE),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012211111122300..",
            ".012211444444332230.",
            ".021144444444443520.",
            "01215555555555555250",
            "04211555333333355240",
            ".012333533333555250.",
            ".044323355555525440.",
            "..0044455555544400..",
            "....000044440000....",
            "........0000........"))

    private val PL_5_2 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFD8B0F4, 0xFFE09C22, 0xFFFFF09C, 0xFFAE70D8, 0xFF50247A, 0xFF7E40AE),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012311311132400..",
            ".013211555555442340.",
            ".021155555555554620.",
            "01316666666666666360",
            "05211666444444466250",
            ".013444644444666360.",
            ".055423466666326550.",
            "..0055566636655500..",
            "....000055550000....",
            "........0000........"))

    private val PL_5_3 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFD8B0F4, 0xFFE09C22, 0xFFFFF09C, 0xFFFFD044, 0xFFAE70D8, 0xFF50247A, 0xFF7E40AE),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012314444132500..",
            ".013244666666442350.",
            ".024466666666664420.",
            "01347777777777774370",
            "06244777555555544260",
            ".013544755555447370.",
            ".066523577777327660.",
            "..0066677737766600..",
            "....000066660000....",
            "........0000........"))

    private val PL_5_4 = Grid(20, 12, longArrayOf(0xFF1A101E, 0xFFD8B0F4, 0xFFE09C22, 0xFFFFF09C, 0xFFFFD044, 0xFFAE70D8, 0xFF50247A, 0xFF9CC6FF, 0xFF7E40AE, 0xFFE0F0FF),
        listOf(
            "........0000........",
            "....000011110000....",
            "..0012314444132500..",
            ".013244666666442350.",
            ".024466666666664420.",
            "01748888888888884780",
            "06244888555555544260",
            ".013544855555448380.",
            ".066573588888327660.",
            "..0066688898866600..",
            "....000066660000....",
            "........0000........"))

    private val PM_0 = Grid(7, 4, longArrayOf(0xFF1A101E, 0xFFC8A476, 0xFF9C7652, 0xFF6A4A38),
        listOf(
            ".01110.",
            "0122210",
            "0311130",
            ".00000."))

    private val PM_1 = Grid(7, 4, longArrayOf(0xFF1A101E, 0xFFEC9C5C, 0xFFC46638, 0xFF86362A),
        listOf(
            ".01110.",
            "0122210",
            "0311130",
            ".00000."))

    private val PM_2 = Grid(7, 4, longArrayOf(0xFF1A101E, 0xFFC8D4E8, 0xFF8E9EBE, 0xFF525C84),
        listOf(
            ".01110.",
            "0122210",
            "0311130",
            ".00000."))

    private val PM_3 = Grid(7, 4, longArrayOf(0xFF1A101E, 0xFFFFD044, 0xFFE09C22, 0xFFA05A16),
        listOf(
            ".01110.",
            "0122210",
            "0311130",
            ".00000."))

    private val PM_4 = Grid(7, 4, longArrayOf(0xFF1A101E, 0xFF5AC08C, 0xFF2E8E66, 0xFF1A5E46),
        listOf(
            ".01110.",
            "0122210",
            "0311130",
            ".00000."))

    private val PM_5 = Grid(7, 4, longArrayOf(0xFF1A101E, 0xFFAE70D8, 0xFF7E40AE, 0xFF50247A),
        listOf(
            ".01110.",
            "0122210",
            "0311130",
            ".00000."))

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
        Spice.HORSERADISH -> SP_HORSERADISH
        Spice.GLOW_GINGER -> SP_GLOW_GINGER
    })

    fun dish(d: Dish): IntArray = decode(when (d) {
        Dish.BREAD -> DI_BREAD
        Dish.HONEY_PORRIDGE -> DI_HONEY_PORRIDGE
        Dish.CUMIN_SOUP -> DI_CUMIN_SOUP
        Dish.BAKED_APPLE -> DI_BAKED_APPLE
        Dish.DILL_SAUCE -> DI_DILL_SAUCE
        Dish.THYME_TEA -> DI_THYME_TEA
        Dish.PRETZEL -> DI_PRETZEL
        Dish.HONEY_CAKE -> DI_HONEY_CAKE
        Dish.BAKED_TROUT -> DI_BAKED_TROUT
        Dish.PEPPER_GOULASH -> DI_PEPPER_GOULASH
        Dish.HERB_OMELETTE -> DI_HERB_OMELETTE
        Dish.FISH_SOUP -> DI_FISH_SOUP
        Dish.PEPPER_PERCH -> DI_PEPPER_PERCH
        Dish.SAFFRON_RICE -> DI_SAFFRON_RICE
        Dish.MINERS_GOULASH -> DI_MINERS_GOULASH
        Dish.HONEY_PASTRY -> DI_HONEY_PASTRY
        Dish.FISHERS_POT -> DI_FISHERS_POT
        Dish.HERB_BREAD -> DI_HERB_BREAD
        Dish.SAFFRON_CAKE -> DI_SAFFRON_CAKE
        Dish.SWAMP_SOUP -> DI_SWAMP_SOUP
        Dish.HERO_FEAST -> DI_HERO_FEAST
        Dish.SWEET_FEAST -> DI_SWEET_FEAST
        Dish.FISH_FEAST -> DI_FISH_FEAST
        Dish.ANCIENT_DISH -> DI_ANCIENT_DISH
        Dish.PEPPER_TOAST -> DI_PEPPER_TOAST
        Dish.FARM_SAUSAGE -> DI_FARM_SAUSAGE
        Dish.EMBER_ROAST -> DI_EMBER_ROAST
        Dish.MOON_LOAF -> DI_MOON_LOAF
        Dish.GLOW_PUDDING -> DI_GLOW_PUDDING
        Dish.GOLD_STRUDEL -> DI_GOLD_STRUDEL
        Dish.DRAGON_CHILI -> DI_DRAGON_CHILI
        Dish.MIST_ROLLS -> DI_MIST_ROLLS
        Dish.WISP_BROTH -> DI_WISP_BROTH
        Dish.KINGS_FEAST -> DI_KINGS_FEAST
        Dish.HORSERADISH_SAUCE -> DI_HORSERADISH_SAUCE
        Dish.SMOKED_HORSERADISH -> DI_SMOKED_HORSERADISH
        Dish.GINGER_TEA -> DI_GINGER_TEA
    })

    private fun dishMiniGrid(d: Dish): Grid = when (d) {
        Dish.BREAD -> DM_BREAD
        Dish.HONEY_PORRIDGE -> DM_HONEY_PORRIDGE
        Dish.CUMIN_SOUP -> DM_CUMIN_SOUP
        Dish.BAKED_APPLE -> DM_BAKED_APPLE
        Dish.DILL_SAUCE -> DM_DILL_SAUCE
        Dish.THYME_TEA -> DM_THYME_TEA
        Dish.PRETZEL -> DM_PRETZEL
        Dish.HONEY_CAKE -> DM_HONEY_CAKE
        Dish.BAKED_TROUT -> DM_BAKED_TROUT
        Dish.PEPPER_GOULASH -> DM_PEPPER_GOULASH
        Dish.HERB_OMELETTE -> DM_HERB_OMELETTE
        Dish.FISH_SOUP -> DM_FISH_SOUP
        Dish.PEPPER_PERCH -> DM_PEPPER_PERCH
        Dish.SAFFRON_RICE -> DM_SAFFRON_RICE
        Dish.MINERS_GOULASH -> DM_MINERS_GOULASH
        Dish.HONEY_PASTRY -> DM_HONEY_PASTRY
        Dish.FISHERS_POT -> DM_FISHERS_POT
        Dish.HERB_BREAD -> DM_HERB_BREAD
        Dish.SAFFRON_CAKE -> DM_SAFFRON_CAKE
        Dish.SWAMP_SOUP -> DM_SWAMP_SOUP
        Dish.HERO_FEAST -> DM_HERO_FEAST
        Dish.SWEET_FEAST -> DM_SWEET_FEAST
        Dish.FISH_FEAST -> DM_FISH_FEAST
        Dish.ANCIENT_DISH -> DM_ANCIENT_DISH
        Dish.PEPPER_TOAST -> DM_PEPPER_TOAST
        Dish.FARM_SAUSAGE -> DM_FARM_SAUSAGE
        Dish.EMBER_ROAST -> DM_EMBER_ROAST
        Dish.MOON_LOAF -> DM_MOON_LOAF
        Dish.GLOW_PUDDING -> DM_GLOW_PUDDING
        Dish.GOLD_STRUDEL -> DM_GOLD_STRUDEL
        Dish.DRAGON_CHILI -> DM_DRAGON_CHILI
        Dish.MIST_ROLLS -> DM_MIST_ROLLS
        Dish.WISP_BROTH -> DM_WISP_BROTH
        Dish.KINGS_FEAST -> DM_KINGS_FEAST
        Dish.HORSERADISH_SAUCE -> DM_HORSERADISH_SAUCE
        Dish.SMOKED_HORSERADISH -> DM_SMOKED_HORSERADISH
        Dish.GINGER_TEA -> DM_GINGER_TEA
    }

    private val PLATES = listOf(PL_0_0, PL_0_1, PL_0_2, PL_0_3, PL_0_4, PL_1_0, PL_1_1, PL_1_2, PL_1_3, PL_1_4, PL_2_0, PL_2_1, PL_2_2, PL_2_3, PL_2_4, PL_3_0, PL_3_1, PL_3_2, PL_3_3, PL_3_4, PL_4_0, PL_4_1, PL_4_2, PL_4_3, PL_4_4, PL_5_0, PL_5_1, PL_5_2, PL_5_3, PL_5_4)
    private val PLATE_MINIS = listOf(PM_0, PM_1, PM_2, PM_3, PM_4, PM_5)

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
