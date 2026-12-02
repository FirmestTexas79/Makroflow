package cz.uhk.macroflow.pokemon.skills

import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Medaile ocenění 32 × 32 (docs/adr/0137) – čistý Kotlin bez závislostí, aby šla kreslit i v náhledu.
 *
 * Stuha ve dvou pruzích (barva kategorie) za kotoučem, kotouč s obrysem, zkoseným okrajem nasvíceným zleva shora,
 * rýhou a vypouklou plochou s ditherem; zlatá a platinová mají vroubkovaný okraj, platinová i třpyt. Symbol 12 × 12
 * je ražený: pod ním tmavý stín o pixel vpravo dolů, nad ním světlá hrana. Nezískaná medaile je „otisk“ v sametu
 * vitríny – jen vtlačený obrys a silueta symbolu.
 */
object AwardMedal {
    const val SIZE = 32
    const val GLYPH = 12

    private fun c(hex: Long) = hex.toInt()

    /** Odstíny kovu podle obtížnosti: nejtmavší → odlesk (6 tónů). */
    val TIER_RAMPS: List<IntArray> = listOf(
        intArrayOf(c(0xFF2A1206), c(0xFF5A2E12), c(0xFF8C4E22), c(0xFFB8733A), c(0xFFE0A066), c(0xFFFFD6A6)),   // bronz
        intArrayOf(c(0xFF1E232B), c(0xFF46505E), c(0xFF76828F), c(0xFFA9B4C2), c(0xFFD6DEE8), c(0xFFFFFFFF)),   // stříbro
        intArrayOf(c(0xFF3A2604), c(0xFF6A4A08), c(0xFFA87810), c(0xFFE0A91E), c(0xFFFFD45A), c(0xFFFFF4C0)),   // zlato
        intArrayOf(c(0xFF0C2230), c(0xFF1E4A5E), c(0xFF3C8AA0), c(0xFF6CC7D8), c(0xFFAEEBF4), c(0xFFF2FFFF))    // platina
    )

    /** Samet vitríny (tmavý, základ, světlejší) – i barva „otisku“ nezískané medaile. */
    val VELVET = intArrayOf(c(0xFF140A10), c(0xFF2C1420), c(0xFF46222F))

    // ── geometrie ──
    private const val CX = 15.5f
    private const val CY = 19.0f
    private const val R = 12.0f

    private val BAYER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
    private fun bayer(x: Int, y: Int) = (BAYER[(y and 3) * 4 + (x and 3)] + 0.5f) / 16f

    /**
     * Získaná medaile. [ribbon] = (tmavá, základ, světlá) barva stuhy kategorie, [tier] 0..3, [symbol] 12 × 12.
     */
    fun medal(symbol: IntArray, tier: Int, ribbon: IntArray): IntArray {
        val px = IntArray(SIZE * SIZE)
        fun set(x: Int, y: Int, col: Int) { if (x in 0 until SIZE && y in 0 until SIZE) px[y * SIZE + x] = col }
        val ramp = TIER_RAMPS[tier.coerceIn(0, 3)]
        val out = c(0xFF120A06)

        // stuha: dva šikmé pruhy, které se sbíhají za kotoučem, nahoře rovný lem
        for (y in 0..12) {
            for (side in 0..1) {
                val x0 = if (side == 0) 7 + y / 3 else 19 - y / 3
                for (dx in -1..5) {
                    val x = x0 + dx
                    val col = when (dx) {
                        -1, 5 -> out
                        0 -> ribbon[2]
                        4 -> ribbon[0]
                        2 -> if (side == 0) ribbon[2] else ribbon[1]      // středový proužek
                        else -> ribbon[1]
                    }
                    set(x, y, col)
                }
            }
        }
        for (x in 6..25) set(x, 0, out)

        // kotouč
        for (y in 0 until SIZE) for (x in 0 until SIZE) {
            val dx = x + 0.5f - CX; val dy = y + 0.5f - CY
            val d = hypot(dx, dy)
            if (d > R + 0.4f) continue
            // světlo zleva shora: -1 (stín) .. 1 (světlo)
            val l = if (d < 0.01f) 0f else -(dx + dy) / (d * 1.4142f)
            val col = when {
                d > R - 0.6f -> out
                d > R - 2.6f -> {                                  // zkosený okraj
                    val t = (l * 0.5f + 0.5f) + (bayer(x, y) - 0.5f) * 0.25f
                    when { t > 0.85f -> ramp[5]; t > 0.62f -> ramp[4]; t > 0.38f -> ramp[3]; t > 0.18f -> ramp[2]; else -> ramp[1] }
                }
                d > R - 3.4f -> if (l > 0.3f) ramp[2] else ramp[1]   // rýha
                else -> {                                          // vypouklá plocha
                    val t = 0.55f + l * (d / (R - 3.4f)) * 0.35f - d / (R - 3.4f) * 0.12f + (bayer(x, y) - 0.5f) * 0.22f
                    when { t > 0.78f -> ramp[4]; t > 0.52f -> ramp[3]; t > 0.32f -> ramp[2]; else -> ramp[1] }
                }
            }
            set(x, y, col)
        }
        // vroubkovaný okraj u zlaté a platinové
        if (tier >= 2) for (k in 0 until 24) {
            val a = k / 24.0 * Math.PI * 2
            val x = (CX + Math.cos(a) * (R - 1.6f)).toInt(); val y = (CY + Math.sin(a) * (R - 1.6f)).toInt()
            set(x, y, if (k % 2 == 0) ramp[5] else ramp[1])
        }
        // ražený symbol: tmavý stín o pixel vpravo dolů, pak symbol
        val ox = 10; val oy = 13
        for (y in 0 until GLYPH) for (x in 0 until GLYPH) if (symbol[y * GLYPH + x] != 0) {
            set(ox + x + 1, oy + y + 1, ramp[0])
        }
        for (y in 0 until GLYPH) for (x in 0 until GLYPH) { val s = symbol[y * GLYPH + x]; if (s != 0) set(ox + x, oy + y, s) }
        // odlesk vlevo nahoře
        set(8, 12, ramp[5]); set(9, 12, ramp[5]); set(8, 13, ramp[5]); set(7, 14, ramp[4])
        // platina: třpyt vpravo nahoře
        if (tier >= 3) {
            val w = c(0xFFFFFFFF); val b = c(0xFFAEEBF4)
            set(27, 10, w); set(26, 10, b); set(28, 10, b); set(27, 9, b); set(27, 11, b)
            set(4, 27, b)
        }
        return px
    }

    /**
     * Nezískaná medaile: otisk v sametu – tmavší kotouč s vtlačeným okrajem (stín nahoře, světlo dole) a silueta symbolu.
     * [progress] 0..1 se ukáže jako zlatá ručička po okraji (kolik už je hotovo).
     */
    fun imprint(symbol: IntArray, progress: Float = 0f): IntArray {
        val px = IntArray(SIZE * SIZE)
        fun set(x: Int, y: Int, col: Int) { if (x in 0 until SIZE && y in 0 until SIZE) px[y * SIZE + x] = col }
        val (vd, vb, vl) = Triple(VELVET[0], VELVET[1], VELVET[2])
        val deep = c(0xFF0A0408)
        val gold = c(0xFFD9A62A); val goldD = c(0xFF7A5410)
        for (y in 0 until SIZE) for (x in 0 until SIZE) {
            val dx = x + 0.5f - CX; val dy = y + 0.5f - CY
            val d = hypot(dx, dy)
            if (d > R + 0.4f) continue
            val l = if (d < 0.01f) 0f else -(dx + dy) / (d * 1.4142f)
            val col = when {
                d > R - 1.2f -> if (l > 0f) deep else vl          // vtlačená hrana: stín nahoře vlevo, světlo dole vpravo
                d > R - 2.4f -> vd
                else -> if (d > R - 4.2f && l > 0.35f) c(0xFF2A1420) else c(0xFF3A1C29)   // plocha otisku světlejší než samet, ať silueta vynikne
            }
            set(x, y, col)
        }
        // postup jako oblouk po okraji (od 12 hodin po směru)
        val p = progress.coerceIn(0f, 1f)
        if (p > 0f) for (y in 0 until SIZE) for (x in 0 until SIZE) {
            val dx = x + 0.5f - CX; val dy = y + 0.5f - CY
            val d = hypot(dx, dy)
            if (d <= R - 2.4f || d > R - 1.2f + 0.6f) continue
            var a = (atan2(dx, -dy) / (2 * Math.PI)).toFloat(); if (a < 0) a += 1f
            if (a <= p) set(x, y, if (d > R - 1.4f) goldD else gold)
        }
        val ox = 10; val oy = 13
        for (y in 0 until GLYPH) for (x in 0 until GLYPH) if (symbol[y * GLYPH + x] != 0) {
            set(ox + x, oy + y, deep)
            // vtlačený tvar: světlá hrana dole a vpravo
            if (y + 1 >= GLYPH || symbol[(y + 1) * GLYPH + x] == 0) set(ox + x, oy + y + 1, vl)
            if (x + 1 >= GLYPH || symbol[y * GLYPH + x + 1] == 0) set(ox + x + 1, oy + y, vb)
        }
        return px
    }

    /** Malý odznak obtížnosti 10 × 10 pro souhrn nahoře (kotouček s odleskem). */
    fun tierBadge(tier: Int): IntArray {
        val s = 10
        val px = IntArray(s * s)
        val ramp = TIER_RAMPS[tier.coerceIn(0, 3)]
        for (y in 0 until s) for (x in 0 until s) {
            val dx = x + 0.5f - 5f; val dy = y + 0.5f - 5f
            val d = hypot(dx, dy)
            if (d > 4.9f) continue
            val l = -(dx + dy) / (d.coerceAtLeast(0.01f) * 1.4142f)
            px[y * s + x] = when { d > 4.1f -> c(0xFF120A06); l > 0.5f -> ramp[4]; l > -0.2f -> ramp[3]; else -> ramp[2] }
        }
        px[2 * s + 3] = ramp[5]; px[3 * s + 2] = ramp[5]
        return px
    }

    // ── Symboly 12 × 12 ──

    private val GLYPH_COLORS = mapOf(
        'K' to c(0xFF1E140C), 'Y' to c(0xFFFFD54F), 'W' to c(0xFFFDFBF3), 'R' to c(0xFFD84838), 'B' to c(0xFF2E86DE),
        'G' to c(0xFF5F8A2A), 'L' to c(0xFF9CC45A), 'D' to c(0xFF6B4423), 'S' to c(0xFF8E8A86), 'T' to c(0xFF3FC2B4),
        'P' to c(0xFF8E5CD0), 'O' to c(0xFFE8873A), 'N' to c(0xFFE9DFC4)
    )

    private val GLYPHS: Map<String, List<String>> = mapOf(
        "STAR" to listOf(
            ".....KK.....", ".....YK.....", "....KYYK....", "KKKKYYYYKKKK", "KYYYYYYYYYYK", ".KYYYYYYYYK.",
            "..KYYYYYYK..", "..KYYYYYYK..", ".KYYYKKYYYK.", ".KYYK..KYYK.", "KYKK....KKYK", "KK........KK"),
        "SHINY" to listOf(
            "......K.....", ".....KWK....", "..K..KWK..K.", ".KWK.KWK.KWK", "..KKKWWWKKK.", "KKWWWWWWWWKK",
            "..KKKWWWKKK.", ".....KWK....", ".....KWK..K.", "..K..KWK.KWK", ".KWK..K...K.", "............"),
        "CROWN" to listOf(
            "............", "K....K....K.", "KK..KYK..KK.", "KYK.KYK.KYK.", "KYYKYYYKYYK.", "KYYYYYYYYYK.",
            "KYRYYBYYRYK.", "KYYYYYYYYYK.", "KKKKKKKKKKK.", "KYYYYYYYYYK.", "KKKKKKKKKKK.", "............"),
        "DEX" to listOf(
            "............", ".KKKKKKKKKK.", ".KRRRRRRRRK.", ".KRRRRRRRRK.", ".KRRKKKKRRK.", ".KKKKWWKKKK.",
            ".KKKKWWKKKK.", ".KWWKKKKWWK.", ".KWWWWWWWWK.", ".KWWWWWWWWK.", ".KKKKKKKKKK.", "............"),
        "TEAM" to listOf(
            "............", "..KK....KK..", ".KWWK..KWWK.", ".KWWK..KWWK.", "..KK.KK.KK..", ".KGGKWWKGGK.",
            "KGGGKWWKGGGK", "KGGKGGGGKGGK", "KGGKGGGGKGGK", ".KKKGGGGKKK.", "....KKKK....", "............"),
        "SCROLL" to listOf(
            "............", "..KKKKKKKK..", ".KWWWWWWWWK.", ".KWKKKKKKWK.", "..KWWWWWWK..", "..KWKKKKWK..",
            "..KWWWWWWK..", "..KWKKKKWK..", "..KWWWWWWK..", ".KWWWWWWWWK.", "..KKKKKKKK..", "............"),
        "TROPHY" to listOf(
            "............", ".KKKKKKKKKK.", "KYKYYYYYYKYK", "KYKYYYYYYKYK", ".KKYYYYYYKK.", "..KYYYYYYK..",
            "...KYYYYK...", "....KYYK....", ".....KK.....", "...KKYYKK...", "..KYYYYYYK..", "..KKKKKKKK.."),
        "FOREST" to listOf(
            ".....KK.....", "....KGGK....", "...KGGGGK...", "..KGGLGGGK..", "..KKGGGGKK..", ".KGGGGLGGGK.",
            "KGGLGGGGGGGK", "KKKKGGGGKKKK", "...KGGGGK...", "KKKKKWWKKKKK", ".....WW.....", ".....KK....."),
        "PLOT" to listOf(
            "............", ".....GG.....", "....GLLG....", ".....GG.....", ".KKKKKKKKKK.", "KWWWWWWWWWWK",
            "KDDDDDDDDDDK", "KWWWWWWWWWWK", "KDDDDDDDDDDK", "KWWWWWWWWWWK", ".KKKKKKKKKK.", "............"),
        "SHIRT" to listOf(
            "............", "..KKK..KKK..", ".KBBBKKBBBK.", "KBBBBBBBBBBK", "KBBKBBBBKBBK", "KKK.KBBK.KKK",
            "....KBBK....", "...KBBBBK...", "...KBBBBK...", "...KBBBBK...", "...KKKKKK...", "............"),
        "RING" to listOf(
            "....KKKK....", "...KRRRRK...", "....KRRK....", "...KKKKKK...", "..KYYYYYYK..", ".KYK....KYK.",
            ".KYK....KYK.", ".KYK....KYK.", ".KYK....KYK.", "..KYYYYYYK..", "...KKKKKK...", "............"),
        // ── Region 2 a 3 (docs/adr/0137) ──
        "GATE" to listOf(
            "....KKKK....", "..KKSSSSKK..", ".KSSKKKKSSK.", ".KSKTTTTKSK.", "KSKTTWWTTKSK", "KSKTWWWWTKSK",
            "KSKTTWWTTKSK", "KSKTTTTTTKSK", "KSKTTTTTTKSK", "KSKKKKKKKKSK", "KSSSSSSSSSSK", "KKKKKKKKKKKK"),
        "MASK" to listOf(
            "............", "..KKKKKKKK..", ".KWWWWWWWWK.", "KWWWWWWWWWWK", "KWKKWWWWKKWK", "KWKKWWWWKKWK",
            "KWWWWWWWWWWK", "KWWWWKKWWWWK", ".KWWWWWWWWK.", ".KWWKKKKWWK.", "..KWWWWWWK..", "...KKKKKK..."),
        "CHAIN" to listOf(
            "....KKKK....", "...KSWWSK...", "...KS..SK...", "...KS..SK...", "....KSSK....", ".....KK.....",
            ".....KWK....", ".....KK.....", "....K..K.Y..", "...KS..Y.Y..", "...KSWK..Y..", "....KK......"),
        "ROOT" to listOf(
            "...KKKKKK...", "..KGGLLGGK..", ".KGLLGGGGGK.", ".KGGGGGGLGK.", "..KKGGGGKK..", "....KOOK....",
            "....KODK....", "...KOODDK...", "..KOKODKDK..", ".KOK.KK.KDK.", ".KK..KK..KK.", "............"),
        "DRAGON" to listOf(
            "..K......K..", ".KYK....KYK.", ".KYTKKKKTYK.", "..KTTTTTTK..", ".KTTTTTTTTK.", ".KTWKTTWKTK.",
            ".KTTTTTTTTK.", "..KTTTTTTK..", "..KTYTTYTK..", "...KTTTTK...", "....KYYK....", ".....KK....."),
        "HEART" to listOf(
            "............", "..KKK..KKK..", ".KRRRKKRRRK.", "KRWRRRRRRRRK", "KRWRRRRRRRRK", "KRRRRRRRRRRK",
            ".KRRRRRRRRK.", "..KRRRRRRK..", "...KRRRRK...", "....KRRK....", ".....KK.....", "............"),
        "SKULL" to listOf(
            "............", "...KKKKKK...", "..KNNNNNNK..", ".KNNNNNNNNK.", ".KNKKNNKKNK.", ".KNKKNNKKNK.",
            ".KNNNKKNNNK.", "..KNNNNNNK..", "...KNKNKNK..", "...KKKKKKK..", "............", "............"),
        "BONE" to listOf(
            "............", "............", ".KK......KK.", "KNNK....KNNK", "KNNNKKKKNNNK", ".KNNNNNNNNK.",
            "KNNNKKKKNNNK", "KNNK....KNNK", ".KK......KK.", "............", "............", "............"),
        "BRUSH" to listOf(
            "........KKK.", ".......KDDK.", "......KDDK..", ".....KDDK...", "....KDDK....", "...KSSK.....",
            "..KYYYK.....", ".KYYYK......", "KYYYK.......", "KYYK........", ".KK.........", "............"),
        "MOON" to listOf(
            "....KKKK....", "..KKYYYK....", ".KYYYKK...Y.", ".KYYK....YWY", "KYYK......Y.", "KYYK........",
            "KYYK........", "KYYYK.......", ".KYYYKK..KK.", ".KKYYYYKKYK.", "...KKYYYYK..", ".....KKKK..."),
        "TOWER" to listOf(
            ".....KK.....", "....KPPK....", "...KPPPPK...", "...KKKKKK...", "...KSSSSK...", "...KSKKSK...",
            "...KSKYSK...", "...KSSSSK...", "..KSSKKSSK..", "..KSSKYSSK..", ".KSSSKKSSSK.", "KKKKKKKKKKKK")
    )

    fun glyph(name: String): IntArray? = GLYPHS[name]?.let { rows ->
        IntArray(GLYPH * GLYPH) { i -> val ch = rows.getOrNull(i / GLYPH)?.getOrNull(i % GLYPH) ?: '.'; GLYPH_COLORS[ch] ?: 0 }
    }

    val GLYPH_NAMES: Set<String> get() = GLYPHS.keys
}
