package cz.uhk.macroflow.pokemon.cave

/**
 * Písečná hrobka (Akt II, docs/adr/0123): vedlejší lokace za štěrbinou ve skále Ozvěnového kaňonu – místo, na které
 * zapomněl i sám Svět. Velká mapa 320 × 640 s kamerou (hráč vidí 160 art px na šířku). Tábor archeoložky Sarii
 * (Makromon Mysnor) nahoře, osm nalezišť Archeologie po celé mapě, dole lebka Prastarého.
 * Uzly a hrany kopírují tools/mapgen/gen_tomb.py – ZDROJ PRAVDY je v obou místech.
 */
object SandTomb {
    const val VISITED_KEY = "sand_tomb_visited"
    const val ENTRY_NODE = "vstup_ze_sterbiny"
    const val SARIA_NODE = "saria"
    const val TABLE_NODE = "expozice"
    const val SKULL_NODE = "lebka"
    /** Chytání hmyzu v regionu 2 (docs/adr/0146): hvězdní skarabeové u sloupu a suchého stromu vpravo. */
    const val SCARAB_NODE = "hmyz_skarabeove"
    const val SCARAB_X = 270; const val SCARAB_Y = 322

    /** Portál do Pralesa Prastarého (docs/adr/0153): od Archeologie lv [AncientJungle.UNLOCK_LEVEL] se tu rozvíří písek. */
    const val PORTAL_NODE = "portal"
    const val PORTAL_X = 204
    const val PORTAL_Y = 588
    const val PORTAL_LOCKED_TEXT = "🏜️ Písek u lebky se tu občas sám od sebe pohne, jako by pod ním něco dýchalo. Saria tvrdí, že se jí to zdá.\n" +
        "(Archeologie lv ${AncientJungle.UNLOCK_LEVEL})"
    const val PORTAL_OPEN_TEXT = "⏳ Písek u lebky se točí do víru a z jeho středu je cítit vlhko a zelenou vůni pralesa. Saria jen šeptne: „Tohle jsem v žádné knize nečetla.“"

    /** Pata archeoložky Sarii (Mysnor, č. 33) v art px – stojí u stolu s nálezy. */
    const val SARIA_X = 126
    const val SARIA_Y = 134
    const val SARIA_SPECIES = 33

    /** Sonda (kolíky s provázkem) je o tolik art px nad uzlem, kde hráč stojí. */
    const val PIT_DY = 16

    val MAP = CaveMap(
        artW = 320, artH = 640,
        nodes = listOf(
            CaveNode(ENTRY_NODE, 160, 40), CaveNode("t1", 160, 96), CaveNode(SARIA_NODE, 138, 138), CaveNode(TABLE_NODE, 104, 128),
            CaveNode("t2", 176, 232), CaveNode("t3", 120, 350), CaveNode("t4", 170, 520), CaveNode("t5", 220, 372),
            CaveNode("dig_1", 150, 200), CaveNode("dig_2", 262, 156), CaveNode("dig_3", 64, 306), CaveNode("dig_4", 236, 318),
            CaveNode("dig_5", 72, 372), CaveNode("dig_6", 160, 452), CaveNode("dig_7", 250, 582), CaveNode("dig_8", 156, 596),
            CaveNode(SKULL_NODE, 104, 604), CaveNode(SCARAB_NODE, 258, 344), CaveNode(PORTAL_NODE, 204, 600)
        ),
        edges = listOf(
            ENTRY_NODE to "t1", "t1" to SARIA_NODE, "t1" to TABLE_NODE, "t1" to "dig_1", "t1" to "dig_2",
            "dig_1" to "t2", "t2" to "dig_3", "t2" to "dig_4", "t2" to "t3", "t3" to "dig_5", "t3" to "dig_6",
            "t3" to "t5", "dig_6" to "t4", "t4" to "dig_7", "t4" to "dig_8", "dig_8" to SKULL_NODE, "dig_4" to "t5", "t5" to SCARAB_NODE, "dig_8" to PORTAL_NODE
        ),
        exitNode = ENTRY_NODE,
        mountainNode = EchoCanyon.TOMB_NODE,
        crystalNode = null,
        crystal = null,
        encounterNodes = emptySet(),
        artPixelsAcross = 160,
        parentBiome = "ECHO_CANYON",
        isCave = false,
        tapAreas = mapOf(
            ENTRY_NODE to Triple(160, 20, 16),
            SARIA_NODE to Triple(126, 118, 12),
            TABLE_NODE to Triple(104, 112, 16),
            SKULL_NODE to Triple(86, 580, 26),
            SCARAB_NODE to Triple(SCARAB_X, SCARAB_Y + 4, 12),
            PORTAL_NODE to Triple(PORTAL_X, PORTAL_Y, 16)
        ) + (1..8).associate { i ->
            val n = "dig_$i"
            val p = DIG_POS.getValue(n)
            n to Triple(p.first, p.second - PIT_DY, 14)
        }
    )

    private val DIG_POS: Map<String, Pair<Int, Int>> get() = mapOf(
        "dig_1" to (150 to 200), "dig_2" to (262 to 156), "dig_3" to (64 to 306), "dig_4" to (236 to 318),
        "dig_5" to (72 to 372), "dig_6" to (160 to 452), "dig_7" to (250 to 582), "dig_8" to (156 to 596)
    )

    /** Uzly nalezišť – pořadí odpovídá [cz.uhk.macroflow.pokemon.skills.DigSites.ALL]. */
    val DIG_NODES: Set<String> = (1..8).map { "dig_$it" }.toSet()

    val ACTION_NODES = setOf(ENTRY_NODE, SARIA_NODE, TABLE_NODE, SKULL_NODE, SCARAB_NODE, PORTAL_NODE) + DIG_NODES

    const val SKULL_TEXT = "💀 Lebka Prastarého. Očnice je větší než ty celý a v písku pod ní je cítit slabé teplo, jako by tu pořád něco dýchalo.\n" +
        "Saria říká, že kdo složí jeho kostru, vrátí Světu první jméno, které zapomněl."

    /** Co Saria říká, když nemá nic konkrétního (střídá se po dnech). */
    private val SARIA_LINES = listOf(
        "🐿️ Archeoložka Saria: „Tady je všechno, na co Svět zapomněl. Já jsem si jen řekla, že si to aspoň zapíšu.“",
        "🐿️ Archeoložka Saria: „Kopej trpělivě. Písek ti dá Střepy hned, ale nálezy jen tomu, kdo vydrží.“",
        "🐿️ Archeoložka Saria: „Štětcem pomalu – ale ne moc pomalu. Kost se ošoupe, když ji hladíš na jednom místě.“",
        "🐿️ Archeoložka Saria: „Kustodiát tu kopal přede mnou. Najdeš jejich pečeti. Číslo 019 je všude.“",
        "🐿️ Archeoložka Saria: „Prastarý tu leží celý, jen rozházený. Lebka dole, žebra u vchodu… zbytek hledám už roky.“"
    )

    fun sariaLine(dayOfYear: Int): String = SARIA_LINES[Math.floorMod(dayOfYear, SARIA_LINES.size)]
}
