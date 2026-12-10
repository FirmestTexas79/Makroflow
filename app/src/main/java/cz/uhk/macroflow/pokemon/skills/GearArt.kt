package cz.uhk.macroflow.pokemon.skills

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Pixel art vybavení, rud, polen a míst těžby (docs/adr/0035). ARGB, 0 = průhledné.
 * Náhled: tools/skillart/Preview.kt.
 */
object GearArt {
    private fun c(hex: Long) = hex.toInt()
    private val K = SkillArt.OUTLINE
    private val WOOD_L = c(0xFFC48A4A); private val WOOD = c(0xFF93602C); private val WOOD_D = c(0xFF6C4420)
    private val STEEL_L = c(0xFFE3E8EC); private val STEEL = c(0xFFA7B1BA); private val STEEL_D = c(0xFF6E7880)
    private val RUST = c(0xFF9C5A2E)
    private val STONE_L = c(0xFFB9B1A6); private val STONE = c(0xFF8C8378); private val STONE_D = c(0xFF5F574E)

    const val ICON = SkillArt.ICON
    const val ITEM = SkillArt.ITEM

    private fun px(w: Int, h: Int) = SkillArt.Px(w, h)

    /** Tlustá čára (násada). */
    private fun line(p: SkillArt.Px, x0: Int, y0: Int, x1: Int, y1: Int, col: Int, dark: Int) {
        val n = maxOf(abs(x1 - x0), abs(y1 - y0))
        for (i in 0..n) {
            val x = (x0 + (x1 - x0) * i / n.toFloat()).roundToInt(); val y = (y0 + (y1 - y0) * i / n.toFloat()).roundToInt()
            p[x, y] = col; p[x + 1, y] = dark
        }
    }

    // ── Nástroje 16 × 16 ────────────────────────────────────────────────────

    /** Kov nástroje: (světlo, základ, stín) a dřevo násady (světlo, stín). */
    class Metal(val l: Int, val m: Int, val d: Int, val woodL: Int, val woodD: Int)

    val COPPER = Metal(c(0xFFF2B07A), c(0xFFC8743C), c(0xFF7E4220), c(0xFFC48A4A), c(0xFF6C4420))
    val SILVER = Metal(c(0xFFF8FBFF), c(0xFFC4CCD8), c(0xFF78828E), c(0xFFE4DECE), c(0xFF8E8676))
    val GOLD = Metal(c(0xFFFFF2A8), c(0xFFE8B42E), c(0xFF9A6A10), c(0xFFC0643A), c(0xFF6E2E18))

    fun axe(rusty: Boolean = true, metal: Metal? = null): IntArray {
        val STEEL_L = metal?.l ?: this.STEEL_L; val STEEL = metal?.m ?: this.STEEL; val STEEL_D = metal?.d ?: this.STEEL_D
        val p = px(ICON, ICON)
        line(p, 2, 14, 10, 3, metal?.woodL ?: WOOD_L, metal?.woodD ?: WOOD_D)
        // hlava: rovná strana u násady, zaoblené ostří vpravo, malý týl vlevo
        val rows = mapOf(1 to 11..13, 2 to 11..14, 3 to 10..15, 4 to 10..15, 5 to 10..15, 6 to 11..14, 7 to 12..13)
        for ((y, xs) in rows) for (x in xs) p[x, y] = when {
            x == xs.last -> STEEL_L                     // ostří
            x <= 11 -> STEEL_D
            rusty && (x + y) % 4 == 0 -> RUST
            else -> STEEL
        }
        p[8, 4] = STEEL_D; p[8, 5] = STEEL_D; p[9, 4] = STEEL; p[9, 5] = STEEL   // týl
        p.outline(K)
        return p.data
    }

    fun pickaxe(rusty: Boolean = true, metal: Metal? = null): IntArray {
        val STEEL_L = metal?.l ?: this.STEEL_L; val STEEL = metal?.m ?: this.STEEL; val STEEL_D = metal?.d ?: this.STEEL_D
        val p = px(ICON, ICON)
        line(p, 3, 14, 10, 5, metal?.woodL ?: WOOD_L, metal?.woodD ?: WOOD_D)
        // zahnutá hlava kolmo na násadu
        val pts = listOf(2 to 5, 3 to 4, 4 to 3, 5 to 2, 6 to 2, 7 to 2, 8 to 2, 9 to 3, 10 to 3, 11 to 4, 12 to 5, 13 to 6, 14 to 8)
        pts.forEachIndexed { i, (x, y) ->
            p[x, y] = if (rusty && i % 4 == 2) RUST else STEEL
            p[x, y + 1] = STEEL_D
            if (i in 3..7) p[x, y - 1] = STEEL_L
        }
        p[1, 6] = STEEL_D; p[14, 9] = STEEL_D
        p.outline(K)
        return p.data
    }

    /** Síťka: obruč z kovu, násada ze dřeva, oka ze sítě. Stará má potrhaná oka a rezavou obruč. */
    fun net(old: Boolean = true, metal: Metal? = null): IntArray {
        val p = px(ICON, ICON)
        line(p, 2, 14, 7, 9, metal?.woodL ?: WOOD_L, metal?.woodD ?: WOOD_D)
        val mesh = if (metal == GOLD) c(0xFFFFF6D8) else c(0xFFE8E0C8)
        for (y in 0 until ICON) for (x in 0 until ICON) {
            val d = hypot(x - 10.5f, y - 5.5f)
            if (d in 4.2f..5.2f) p[x, y] = when {
                metal != null -> if (y < 5) metal.l else if (x > 11) metal.d else metal.m
                old && (x + y) % 4 == 0 -> RUST
                else -> STEEL
            }
            else if (d < 4.2f && ((x + y) % 3 == 0 || (x - y + 30) % 3 == 0)) {
                if (old && x in 11..12 && y in 6..8) continue          // díra v sítí
                p[x, y] = mesh
            }
        }
        p.outline(K)
        return p.data
    }

    fun gearIcon(g: Gear): IntArray = when (g) {
        Gear.OLD_AXE -> axe()
        Gear.OLD_PICKAXE -> pickaxe()
        Gear.ADV_CAP -> fromRows(CAP)
        Gear.ADV_TUNIC -> fromRows(TUNIC)
        Gear.ADV_PANTS -> fromRows(PANTS)
        Gear.ADV_SLIPPERS -> fromRows(SLIPPERS)
        Gear.MAKRO_AXE, Gear.MAKRO_PICKAXE, Gear.MAKRO_NET, Gear.MAKRO_PICKER, Gear.MAKRO_ROD, Gear.MAKRO_TROWEL,
        Gear.MAKRO_BRUSH, Gear.MAKRO_SICKLE, Gear.MAKRO_SPADE -> MaterialArt.artifact(g)!!
        Gear.COPPER_AXE -> axe(false, COPPER); Gear.COPPER_PICKAXE -> pickaxe(false, COPPER)
        Gear.SILVER_AXE -> axe(false, SILVER); Gear.SILVER_PICKAXE -> pickaxe(false, SILVER)
        Gear.GOLD_AXE -> axe(false, GOLD); Gear.GOLD_PICKAXE -> pickaxe(false, GOLD)
        Gear.OLD_NET -> net()
        Gear.MINER_LAMP -> minerLamp()
        Gear.COPPER_NET -> net(false, COPPER); Gear.SILVER_NET -> net(false, SILVER); Gear.GOLD_NET -> net(false, GOLD)
        Gear.GRASS_RING, Gear.FIRE_RING, Gear.ADV_NECKLACE, Gear.FIRE_SOUL -> MaterialArt.accessory(g)!!
        Gear.SPARK_HELM, Gear.SPARK_CUIRASS, Gear.SPARK_GREAVES, Gear.SPARK_BOOTS,
        Gear.PRISM_HELM, Gear.PRISM_CUIRASS, Gear.PRISM_GREAVES, Gear.MAGMA_BOOTS -> fromRows(ARMOR.getValue(g), ARMOR_COLORS)
        Gear.OLD_PICKER, Gear.COPPER_PICKER, Gear.SILVER_PICKER, Gear.GOLD_PICKER,
        Gear.ORCHARD_HAT, Gear.ORCHARD_APRON, Gear.ORCHARD_PANTS, Gear.ORCHARD_BOOTS -> FruitArt.picker(g)!!
        Gear.OLD_ROD, Gear.COPPER_ROD, Gear.SILVER_ROD, Gear.GOLD_ROD,
        Gear.FISHER_HAT, Gear.FISHER_VEST, Gear.FISHER_WADERS, Gear.FISHER_BOOTS -> FishArt.gear(g)!!
        Gear.OLD_TROWEL, Gear.COPPER_TROWEL, Gear.SILVER_TROWEL, Gear.GOLD_TROWEL, Gear.OLD_BRUSH, Gear.COPPER_BRUSH, Gear.SILVER_BRUSH,
        Gear.GOLD_BRUSH, Gear.ARCH_HAT, Gear.ARCH_SHIRT, Gear.ARCH_PANTS, Gear.ARCH_BOOTS,
        Gear.TIME_HAT, Gear.TIME_CLOAK, Gear.TIME_PANTS, Gear.TIME_SANDALS -> DigArt.gear(g)!!
        Gear.OLD_SICKLE, Gear.COPPER_SICKLE, Gear.SILVER_SICKLE, Gear.GOLD_SICKLE,
        Gear.HERB_HAT, Gear.HERB_COAT, Gear.HERB_PANTS, Gear.HERB_BOOTS -> HerbArt.gear(g)!!
        Gear.OBSIDIAN_PICKAXE, Gear.OBSIDIAN_AXE, Gear.COBALT_NET,
        Gear.MINER_HAT, Gear.MINER_CHEST, Gear.MINER_LEGS, Gear.MINER_BOOTS, Gear.LUMBER_HAT, Gear.LUMBER_CHEST, Gear.LUMBER_LEGS,
        Gear.LUMBER_BOOTS, Gear.BUG_HAT, Gear.BUG_CHEST, Gear.BUG_LEGS, Gear.BUG_BOOTS -> Gather2Art.tool(g)!!
        Gear.OLD_SPADE, Gear.COPPER_SPADE, Gear.SILVER_SPADE, Gear.GOLD_SPADE,
        Gear.ROOT_HOOD, Gear.ROOT_APRON, Gear.ROOT_PANTS, Gear.ROOT_BOOTS,
        Gear.DEEP_PICKAXE, Gear.DEEP_AXE, Gear.DEEP_NET, Gear.DEEP_PICKER, Gear.DEEP_ROD, Gear.DEEP_TROWEL,
        Gear.DEEP_BRUSH, Gear.DEEP_SICKLE, Gear.DEEP_SPADE -> RootArt.gear(g)!!
        Gear.DMINER_HAT, Gear.DMINER_COAT, Gear.DMINER_PANTS, Gear.DMINER_BOOTS, Gear.FOGLOG_HAT, Gear.FOGLOG_COAT, Gear.FOGLOG_PANTS,
        Gear.FOGLOG_BOOTS, Gear.GLOWBUG_HAT, Gear.GLOWBUG_COAT, Gear.GLOWBUG_PANTS, Gear.GLOWBUG_BOOTS,
        Gear.DFISH_HAT, Gear.DFISH_COAT, Gear.DFISH_PANTS, Gear.DFISH_BOOTS,
        Gear.DORCH_HAT, Gear.DORCH_APRON, Gear.DORCH_PANTS, Gear.DORCH_BOOTS -> Gather3Art.gear(g)!!
    }

    /** Šichtovní kniha 12 × 12: okované tmavé desky s razítkem (docs/adr/0050). */
    fun ledger(): IntArray {
        val p = px(ITEM, ITEM)
        val cover = c(0xFF3A1E14); val coverL = c(0xFF5E3424); val paper = c(0xFFE8DCC0); val iron = c(0xFF8C8C94)
        for (y in 2..10) for (x in 1..10) p[x, y] = if (x == 1) coverL else cover
        for (x in 2..10) p[x, 10] = paper
        for (y in 3..9) p[10, y] = paper
        for ((x, y) in listOf(2 to 2, 9 to 2, 2 to 9, 9 to 9)) p[x, y] = iron
        p[5, 5] = c(0xFFB02020); p[6, 5] = c(0xFFB02020); p[5, 6] = c(0xFFB02020); p[6, 6] = c(0xFF801818)
        p.outline(K)
        return p.data
    }

    /** Havířský kahan: kovová klec s rukojetí, uvnitř tři žhnoucí jiskřivky (docs/adr/0050). */
    fun minerLamp(): IntArray {
        val p = px(ICON, ICON)
        val brass = c(0xFFC8943A); val brassD = c(0xFF7E5820); val brassL = c(0xFFF2D07A)
        val glass = c(0xFF3A2A1A); val glow = c(0xFFFFE27A); val glow2 = c(0xFFFFA83A)
        for (x in 6..9) p[x, 1] = brassD                          // ucho
        p[5, 2] = brassD; p[10, 2] = brassD
        for (x in 5..10) p[x, 3] = brassL                         // víčko
        for (x in 4..11) p[x, 4] = brass
        for (y in 5..11) for (x in 4..11) p[x, y] = if (x == 4 || x == 11 || x == 7 && y % 2 == 0) brassD else glass
        for ((x, y) in listOf(6 to 6, 9 to 8, 6 to 10)) { p[x, y] = glow; p[x + 1, y] = glow2 }
        p[8, 6] = c(0xFFFFFFFF)
        for (x in 4..11) p[x, 12] = brass
        for (x in 5..10) p[x, 13] = brassD
        p.outline(K)
        return p.data
    }

    // ── Dobrodruhův set 16 × 16 (docs/adr/0039) ─────────────────────────────

    private val SET_COLORS = mapOf(
        // čepice
        'G' to c(0xFF4E8A3A), 'L' to c(0xFF7CB85A), 'g' to c(0xFF2E5A24), 'R' to c(0xFFD84838), 'r' to c(0xFF8E2A20), 'B' to c(0xFF6B4423), 'D' to c(0xFF3E6B2E),
        // tunika
        'T' to c(0xFF8E6038), 'U' to c(0xFFB8864E), 't' to c(0xFF5E3E22), 'k' to c(0xFF3A2A18), 'Y' to c(0xFFE8C04A),
        // tepláky
        'P' to c(0xFF8A8F98), 'Q' to c(0xFFA8ADB6), 'S' to c(0xFFF0F0F0), 'b' to c(0xFF5A5E66), 'w' to c(0xFFE8E4DA),
        // pantofle
        'H' to c(0xFFC08A5A), 'h' to c(0xFFE0B080), 'F' to c(0xFFF4ECDC), 'f' to c(0xFFD8CCB8), 'O' to c(0xFF5A3A22), 'p' to c(0xFFE87A9A)
    )

    private val CAP = listOf(
        "................",
        "...........RR...",
        "..........RRr...",
        ".........RRr....",
        ".....GGGGRr.....",
        "....GGLLGGGG....",
        "...GGLLGGGGGg...",
        "...GLLGGGGGGg...",
        "..GGGGGGGGGGGg..",
        "..BBBBBBBBBBBB..",
        "..DDDDDDDDDDDDDD",
        "...gggggggggggg.")

    private val TUNIC = listOf(
        "................",
        "....TT....TT....",
        "...TUTT..TTUT...",
        "..TUTTTTTTTTUT..",
        ".TUTTTUTTTTTTTT.",
        ".TTT.TUTTTTT.TTT",
        ".TTT.TUTTTTT.TTt",
        ".ttt.TTTTTTT.ttt",
        ".....kkkYYkkk...",
        ".....TUTTTTT....",
        "....TUTTTTTTT...",
        "....TTTtTTtTT...",
        "...TTTTTTTTTTT..",
        "...tttttttttttt.")

    private val PANTS = listOf(
        "................",
        "....bbbbbbbb....",
        "....bwbbbbwb....",
        "...SQPPPPPPPS...",
        "...SQPPPPPPPS...",
        "...SQPP..PPPS...",
        "...SQPP..PPPS...",
        "...SQPP..PPPS...",
        "...SQPP..PPPS...",
        "...SQPP..PPPS...",
        "...SQPP..PPPS...",
        "...bbbb..bbbb...",
        "...bbbb..bbbb...")

    private val SLIPPERS = listOf(
        "................",
        "..........pp....",
        ".........fFFf...",
        "........FFfFFF..",
        ".......HHHHHHHH.",
        "......HHhHHHHHH.",
        "..FfF.HhHHHHHHHH",
        ".FhhhhhHHHHHHHHH",
        ".HhhhhhHHHHHHHHH",
        ".HHHHHHHHHHHHHHH",
        ".OOOOOOOOOOOOOO.")

    // ── Jiskřivý a Duhový set 16 × 16 (docs/adr/0053) ───────────────────────
    // stříbro W S d x, kůže l L, jiskra o y, krystal c C p v, zlato H G g z, magma k K m M

    private val ARMOR_COLORS = mapOf(
        'W' to c(0xFFE8EEF4),
        'S' to c(0xFFB4BCC8),
        'd' to c(0xFF76808F),
        'x' to c(0xFF3E4656),
        'l' to c(0xFF6B4A2E),
        'L' to c(0xFF8E6640),
        'o' to c(0xFFFFA630),
        'y' to c(0xFFFFEC8A),
        'c' to c(0xFF8CF0F4),
        'C' to c(0xFF38A8D0),
        'p' to c(0xFFF0A0F4),
        'v' to c(0xFF9A5AE0),
        'H' to c(0xFFFFEE9A),
        'G' to c(0xFFE8B838),
        'g' to c(0xFFB07A1C),
        'z' to c(0xFF6A4410),
        'k' to c(0xFF2A1C1E),
        'K' to c(0xFF4A3034),
        'm' to c(0xFFFF6A20),
        'M' to c(0xFFFFC848)
    )

    private val ARMOR: Map<Gear, List<String>> = mapOf(
        Gear.SPARK_HELM to listOf(
            ".......oy.......",
            "......oyyo......",
            ".......oo.......",
            ".....WWSSSd.....",
            "....WSSSSSSd....",
            "...WSSSSSSSSd...",
            "...SSSSSSSSSd...",
            "..WSxxxxxxxxSd..",
            "..SSxoxxxxoxSd..",
            "..SSxxxxxxxxSd..",
            "..SSSSSdSSSSSd..",
            "..dSSSSdSSSSdd..",
            "...ddSSdSSSdd...",
            ".....dddddd....."),
        Gear.SPARK_CUIRASS to listOf(
            "................",
            "..WSSd....WSSd..",
            ".WSSSSd..WSSSSd.",
            ".SSSSSSSSSSSSSd.",
            ".SSSWWSSSSSSSSd.",
            ".SSdWSSoooSSdSd.",
            ".SSdSSoyyyoSdSd.",
            ".ddd.SSoooSS.dd.",
            ".....SSSdSSS....",
            ".....SdSSSdS....",
            ".....lLLoLLl....",
            ".....SSSSSSd....",
            "......dSSSd....."),
        Gear.SPARK_GREAVES to listOf(
            "................",
            "....lLLLLLLl....",
            "....lLLoyLLl....",
            "...WSSSSSSSSd...",
            "...WSSSddSSSd...",
            "...WSSd..WSSd...",
            "...SSSd..SSSd...",
            "...SoSd..SoSd...",
            "...SyS...SyS....",
            "...SSSd..SSSd...",
            "...SSSd..SSSd...",
            "...dSSd..dSSd...",
            "...xxxx..xxxx..."),
        Gear.SPARK_BOOTS to listOf(
            "................",
            ".....WSSd.......",
            ".....SSSd.......",
            ".....ScSd.......",
            ".....CcCd.......",
            ".....SCSd.......",
            ".....SSSd.......",
            ".....SSSSSSd....",
            "....WSSSSSSSSd..",
            "....SSSSSScSSSd.",
            "....SSSSSSSSSSd.",
            "....xxxxxxxxxxx."),
        Gear.PRISM_HELM to listOf(
            ".......pc.......",
            "......pccv......",
            ".......Cv.......",
            ".....HHGGGg.....",
            "....HGGGGGGg....",
            "...HGGGGGGGGg...",
            "...GGGGGGGGGg...",
            "..HGzzzzzzzzGg..",
            "..GGzczzzzczGg..",
            "..GGzzzzzzzzGg..",
            "..GGGGGgGGGGGg..",
            "..gGGGGgGGGGgg..",
            "...ggGGgGGGgg...",
            ".....gggggg....."),
        Gear.PRISM_CUIRASS to listOf(
            "................",
            "..HGGg....HGGg..",
            ".HGGGGg..HGGGGg.",
            ".GGGGGGGGGGGGGg.",
            ".GGGHHGGpcGGGGg.",
            ".GGgHGGpccvGgGg.",
            ".GGgGGGCccvGgGg.",
            ".ggg.GGGCvGG.gg.",
            ".....GGGgGGG....",
            ".....GgGGGgG....",
            ".....zzzczzz....",
            ".....GGGGGGg....",
            "......gGGGg....."),
        Gear.PRISM_GREAVES to listOf(
            "................",
            "....zzzzzzzz....",
            "....zzzpczzz....",
            "...HGGGGGGGGg...",
            "...HGGGggGGGg...",
            "...HGGg..HGGg...",
            "...GGGg..GGGg...",
            "...GcGg..GcGg...",
            "...GpG...GpG....",
            "...GGGg..GGGg...",
            "...GGGg..GGGg...",
            "...gGGg..gGGg...",
            "...zzzz..zzzz..."),
        Gear.MAGMA_BOOTS to listOf(
            "................",
            ".....HGGg.......",
            ".....kmKk.......",
            ".....kMmk.......",
            ".....KkmK.......",
            ".....kmMk.......",
            ".....kkmk.......",
            ".....kKkmkKk....",
            "....kkmMkkkmKk..",
            "....KmkkmmkMmkk.",
            "....kkkmKkkkkmk.",
            "....gGGGGGGGGGg.")
    )

    private fun fromRows(rows: List<String>, colors: Map<Char, Int> = SET_COLORS): IntArray {
        val p = px(ICON, ICON)
        val off = (ICON - rows.size) / 2 + 1
        rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> colors[ch]?.let { p[x, y + off] = it } } }
        p.outline(K)
        return p.data
    }

    fun skillIcon(s: Skill): IntArray? = when (s) {
        Skill.MINING -> pickaxe(rusty = false)
        Skill.LOGGING -> axe(rusty = false)
        Skill.BUG_CATCHING -> net(old = false)
        Skill.ORCHARD -> FruitArt.skillIcon()
        Skill.FISHING -> FishArt.skillIcon()
        Skill.ARCHAEOLOGY -> DigArt.skillIcon()
        Skill.HERBALISM -> HerbArt.skillIcon()
        Skill.ROOTCRAFT -> RootArt.skillIcon()
        Skill.COOKING -> cz.uhk.macroflow.pokemon.cooking.CookArt.skillIcon()
        else -> null
    }

    // ── Prázdné sloty: světlé siluety jako v IdleOn ─────────────────────────

    private val GHOSTS = mapOf(
        GearSlot.HELMET to listOf(
            "................", "................", ".....######.....", "...##########...", "..############..", "..############..",
            ".##############.", ".######..######.", ".####......####.", ".###........###.", ".###........###.", ".##..........##."),
        GearSlot.CHEST to listOf(
            "................", "...###....###...", "..#####..#####..", ".##############.", ".##############.", ".###.######.###.",
            ".###.######.###.", "..#..######..#..", ".....######.....", ".....######.....", "....########....", "....########....", ".....######....."),
        GearSlot.LEGS to listOf(
            "................", "....########....", "....########....", "....###..###....", "....###..###....", "....###..###....",
            "....###..###....", "...####..####...", "...###....###...", "...###....###...", "...###....###...", "...###....###..."),
        GearSlot.BOOTS to listOf(
            "................", "................", "....#####.......", "....#####.......", "....#####.......", "....#####.......",
            "....#####.......", "....######......", "....#########...", "...###########..", "...###########..", "...###########.."),
        GearSlot.TRINKET to listOf(
            "................", ".......##.......", ".......##.......", "......####......", "..############..", "...##########...",
            "....########....", "....###..###....", "...###....###...", "...##......##..."),
        GearSlot.PENDANT to listOf(
            "................", "..#..........#..", "...#........#...", "....#......#....", ".....#....#.....", "......#..#......",
            ".......##.......", "......####......", ".....######.....", ".....######.....", "......####......", ".......##......."),
        GearSlot.RING_1 to listOf(
            "................", "................", "......###.......", ".....#####......", "......###.......", "....#######.....",
            "...##.....##....", "..##.......##...", "..#.........#...", "..#.........#...", "..##.......##...", "...##.....##....", "....#######.....")
    )

    /** Silueta prázdného slotu (poloprůhledná světlá). */
    fun ghost(slot: GearSlot): IntArray {
        val tint = c(0x5CFFF3DC)
        return when (slot) {
            GearSlot.AXE -> silhouette(axe(), tint)
            GearSlot.PICKAXE -> silhouette(pickaxe(), tint)
            GearSlot.NET -> silhouette(net(), tint)
            GearSlot.PICKER -> silhouette(FruitArt.oldPicker(), tint)
            GearSlot.ROD -> silhouette(FishArt.oldRod(), tint)
            GearSlot.TROWEL -> silhouette(DigArt.oldTrowel(), tint)
            GearSlot.BRUSH -> silhouette(DigArt.oldBrush(), tint)
            GearSlot.SICKLE -> silhouette(HerbArt.oldSickle(), tint)
            GearSlot.SPADE -> silhouette(RootArt.gear(Gear.OLD_SPADE)!!, tint)
            else -> {
                val rows = GHOSTS[if (slot == GearSlot.RING_2) GearSlot.RING_1 else slot].orEmpty()
                val p = px(ICON, ICON)
                val off = (ICON - rows.size) / 2
                rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> if (ch == '#') p[x, y + off] = tint } }
                p.data
            }
        }
    }

    private fun silhouette(src: IntArray, tint: Int) = IntArray(src.size) { if (src[it] != 0) tint else 0 }

    // ── Rudy a polena 12 × 12 ──────────────────────────────────────────────

    fun oreColors(r: Resource): Triple<Int, Int, Int> = when (r) {
        Resource.ORE_SILVER -> Triple(c(0xFFFFFFFF), c(0xFFD2D8E0), c(0xFF8E98A4))
        Resource.ORE_GOLD -> Triple(c(0xFFFFF3B0), c(0xFFFFC928), c(0xFFB8860B))
        else -> Triple(c(0xFFF2B07A), c(0xFFD9824B), c(0xFF9A4F24))   // měď
    }

    /** Kus horniny s lesklými zrny rudy. */
    fun ore(r: Resource): IntArray {
        val p = px(ITEM, ITEM)
        for (y in 0 until ITEM) for (x in 0 until ITEM) {
            val d = hypot((x - 5.5f) / 5.2f, (y - 6.5f) / 4.4f)
            if (d <= 1f) p[x, y] = if (y < 5 && x < 7) STONE_L else if (d > 0.7f && (x > 6 || y > 8)) STONE_D else STONE
        }
        val (l, b, dk) = oreColors(r)
        for ((x, y) in listOf(3 to 5, 7 to 4, 5 to 8, 8 to 7, 2 to 8)) { p[x, y] = b; p[x + 1, y] = dk; p[x, y - 1] = l }
        p.outline(K)
        return p.data
    }

    fun logColors(r: Resource): Triple<Int, Int, Int> = when (r) {
        Resource.LOG_BIRCH -> Triple(c(0xFFF1EFE6), c(0xFF2B2B2B), c(0xFFEAD7A8))    // kůra, pruhy, řez
        Resource.LOG_MAPLE -> Triple(c(0xFF8A3E22), c(0xFF5E2614), c(0xFFE0A86A))
        else -> Triple(c(0xFF6B4423), c(0xFF4A2D16), c(0xFFD9B77E))                 // dub
    }

    /** Poleno ležící šikmo s letokruhy na čele. */
    fun log(r: Resource): IntArray {
        val p = px(ITEM, ITEM)
        val (bark, stripe, cut) = logColors(r)
        for (i in 0..7) for (w in -2..2) {
            val x = 1 + i + (w + 2) / 3; val y = 9 - i + w
            p[x, y] = if (r == Resource.LOG_BIRCH && (i + w) % 3 == 0) stripe else if (w == -2) stripe else bark
        }
        // čelo polena (elipsa) vpravo nahoře
        for (y in 0 until ITEM) for (x in 0 until ITEM) {
            val d = hypot((x - 8.8f) / 2.6f, (y - 3.2f) / 2.6f)
            if (d <= 1f) p[x, y] = if (d > 0.8f) stripe else if (d in 0.35f..0.55f) WOOD_D else cut
        }
        p.outline(K)
        return p.data
    }

    /** Muška ve sklenici na hmyz (docs/adr/0049): 12 × 12. */
    fun bug(r: Resource): IntArray {
        val p = px(ITEM, ITEM)
        val glass = c(0x66CFE8F0); val rim = c(0xFFB8C8D0); val cork = c(0xFFB08050)
        for (y in 3 until ITEM - 1) for (x in 2 until ITEM - 2) p[x, y] = if (x == 2 || x == ITEM - 3 || y == ITEM - 2) rim else glass
        for (x in 3 until ITEM - 3) { p[x, 1] = cork; p[x, 2] = cork }
        p[4, 5] = c(0xFFFFFFFF)                                    // odlesk
        val (body, light, wing) = when (r) {
            Resource.BUG_CRYSTAL -> Triple(c(0xFF4A2A7A), c(0xFFB8F4FF), c(0xFF9AF0FF))
            Resource.BUG_MAGMA -> Triple(c(0xFF141010), c(0xFFFF5A1E), c(0xFF8A8078))
            Resource.BUG_MOTH -> Triple(c(0xFF5A524C), c(0xFFC8BCAC), c(0xFFE6DED2))
            Resource.BUG_DRAGONFLY -> Triple(c(0xFF1E6E8A), c(0xFF8CF0FF), c(0xFFDCF6FF))
            Resource.BUG_SCARAB -> Triple(c(0xFF1A2050), c(0xFF8CE8FF), c(0xFF3C4AA0))
            else -> Triple(c(0xFF3A2414), c(0xFFFFD050), c(0xFFF4ECDC))
        }
        p[5, 5] = wing; p[7, 5] = wing; p[4, 6] = wing; p[8, 6] = wing
        p[6, 5] = body; p[6, 6] = body; p[6, 7] = light; p[6, 8] = light
        if (r == Resource.BUG_SPARK || r == Resource.BUG_MAGMA || r == Resource.BUG_SCARAB) { p[5, 8] = light; p[7, 8] = light }
        if (r == Resource.BUG_DRAGONFLY) { p[6, 9] = body; p[3, 6] = wing; p[9, 6] = wing }
        if (r == Resource.BUG_MOTH) { p[4, 7] = wing; p[8, 7] = wing; p[5, 6] = light; p[7, 6] = light }
        p.outline(K)
        return p.data
    }

    fun resourceIcon(r: Resource): IntArray? = when (r) {
        Resource.BUG_SPARK, Resource.BUG_CRYSTAL, Resource.BUG_MAGMA -> bug(r)
        Resource.ORE_COPPER, Resource.ORE_SILVER, Resource.ORE_GOLD -> ore(r)
        Resource.ORE_COBALT, Resource.ORE_OBSIDIAN, Resource.ORE_STAR,
        Resource.LOG_ASH, Resource.LOG_CYPRESS, Resource.LOG_DRAGON -> Gather2Art.resource(r)
        Resource.BUG_MOTH, Resource.BUG_DRAGONFLY, Resource.BUG_SCARAB -> bug(r)
        Resource.LOG_OAK, Resource.LOG_BIRCH, Resource.LOG_MAPLE -> log(r)
        Resource.FRUIT_APPLE, Resource.FRUIT_PEAR, Resource.FRUIT_ORANGE, Resource.FRUIT_BANANA -> FruitArt.fruit(r)
        Resource.FISH_PERCH, Resource.FISH_TROUT, Resource.FISH_GRAYLING -> FishArt.fish(r)
        Resource.DIG_SHARD, Resource.DIG_BONE, Resource.DIG_VERTEBRA, Resource.DIG_AMBER, Resource.DIG_COIN,
        Resource.DIG_CLAY, Resource.DIG_SEAL, Resource.DIG_STARGLASS -> DigArt.resource(r)
        Resource.HERB_PEATMOSS, Resource.HERB_MARIGOLD, Resource.HERB_GLOWCAP, Resource.HERB_WISPBLOOM -> HerbArt.resource(r)
        Resource.ROOT_HAIR, Resource.ROOT_GLOWTUBER, Resource.ROOT_SLEEPER, Resource.ROOT_HEARTSHOOT -> RootArt.resource(r)
        Resource.ORE_SILENT, Resource.ORE_LUMENITE, Resource.ORE_SAPCRYSTAL, Resource.LOG_PALEBIRCH, Resource.LOG_FOGFIR, Resource.LOG_CROWN,
        Resource.BUG_CRICKET, Resource.BUG_GLOWFLY, Resource.BUG_BLINDBEETLE,
        Resource.FISH_INKFISH, Resource.FISH_LUMENFIN, Resource.FISH_CROWNEEL,
        Resource.FRUIT_MISTPLUM, Resource.FRUIT_ROOTPEAR, Resource.FRUIT_LANTERN -> Gather3Art.resource(r)
        else -> cz.uhk.macroflow.pokemon.cooking.CookArt.resource(r) ?: MaterialArt.icon(r)
    }

    // ── Místa na mapě ─────────────────────────────────────────────────────────

    const val ROCK_W = 20
    const val ROCK_H = 16
    const val TREE_W = 20
    const val TREE_H = 28

    /** Balvan s rudnou žílou. */
    fun rock(spot: GatherSpot): IntArray {
        val p = px(ROCK_W, ROCK_H)
        for (y in 0 until ROCK_H) for (x in 0 until ROCK_W) {
            val d = hypot((x - 9.5f) / 9.2f, (y - 9f) / 7f)
            if (d <= 1f && y < ROCK_H - 1) p[x, y] = when {
                y < 6 && x < 10 -> STONE_L
                d > 0.75f && (x > 11 || y > 11) -> STONE_D
                else -> STONE
            }
        }
        // prasklina a žíla
        for ((x, y) in listOf(6 to 5, 7 to 6, 8 to 6, 9 to 7, 10 to 8, 11 to 8)) p[x, y] = STONE_D
        val (l, b, dk) = oreColors(spot.resource)
        for ((x, y) in listOf(4 to 8, 8 to 10, 12 to 6, 14 to 10, 6 to 12, 11 to 12, 15 to 7, 9 to 4)) {
            p[x, y] = b; p[x + 1, y] = dk; p[x, y - 1] = l
        }
        p.outline(K)
        return p.data
    }

    private fun foliage(spot: GatherSpot): Triple<Int, Int, Int> = when (spot) {
        GatherSpot.BIRCH -> Triple(c(0xFFC7E27A), c(0xFF8DBA46), c(0xFF5E8A2A))
        GatherSpot.MAPLE -> Triple(c(0xFFFFB45A), c(0xFFE0662A), c(0xFFA83E1A))
        else -> Triple(c(0xFF7FB04A), c(0xFF4E7F2A), c(0xFF2F5518))                // dub
    }

    /** Strom ke kácení: kmen (bříza bílá s pruhy) a koruna v barvě druhu. */
    fun tree(spot: GatherSpot): IntArray {
        val p = px(TREE_W, TREE_H)
        val (bark, stripe, _) = logColors(spot.resource)
        for (y in 17 until TREE_H - 1) for (x in 8..11) p[x, y] = if (x == 8) stripe else if (spot == GatherSpot.BIRCH && (x + y) % 4 == 0) stripe else bark
        p[7, TREE_H - 2] = bark; p[12, TREE_H - 2] = bark; p[6, TREE_H - 2] = stripe
        val (l, b, d) = foliage(spot)
        fun blob(cx: Float, cy: Float, rx: Float, ry: Float) {
            for (y in 0 until TREE_H) for (x in 0 until TREE_W) {
                val dd = hypot((x - cx) / rx, (y - cy) / ry)
                if (dd <= 1f) p[x, y] = if (y - cy < -ry * 0.3f && x - cx < rx * 0.2f) l else if (dd > 0.72f && y > cy) d else b
            }
        }
        blob(9.5f, 12f, 9.2f, 6f); blob(6f, 8f, 5.5f, 5f); blob(13f, 8f, 5.5f, 5f); blob(9.5f, 5f, 6f, 4.6f)
        p.outline(K)
        return p.data
    }

    /** Obrázek místa na mapě; mušky (Chytání) žádný nemají – poletují živě (MinesFxView). */
    fun spot(spot: GatherSpot): Triple<IntArray, Int, Int>? = when (spot.skill) {
        Skill.MINING -> (Gather3Art.vein(spot) ?: Gather2Art.vein(spot))?.let { Triple(it, Gather2Art.VEIN_W, Gather2Art.VEIN_H) } ?: Triple(rock(spot), ROCK_W, ROCK_H)
        // ovocné stromy jsou v mapě (Hlubina: Gather3Art.orchardTree), ovoce na nich překryv
        Skill.ORCHARD -> Gather3Art.orchardTree(spot)?.let { Triple(it, Gather3Art.OTREE_W, Gather3Art.OTREE_H) }
        Skill.BUG_CATCHING, Skill.FISHING, Skill.ARCHAEOLOGY, Skill.HERBALISM, Skill.ROOTCRAFT -> null                  // hmyz kreslí FX
        else -> (Gather3Art.tree(spot) ?: Gather2Art.tree(spot))?.let { Triple(it, Gather2Art.TREE_W, Gather2Art.TREE_H) } ?: Triple(tree(spot), TREE_W, TREE_H)
    }
}
