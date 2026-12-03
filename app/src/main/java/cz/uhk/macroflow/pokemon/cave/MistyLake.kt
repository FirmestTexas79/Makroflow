package cz.uhk.macroflow.pokemon.cave

/**
 * Mlžné jezero (Akt II, docs/adr/0122): vedlejší lokace pod Ozvěnou. Z promenády vedou branka v zábradlí a kamenné
 * schody dolů skalou; dole je břeh s chatrčí starého rybáře Merrina (Makromon), sušák sítí, vrby, a velké jezero,
 * které se dál ztrácí v mlze. Na konci dlouhého mola je 3. rybářské místo (docs/adr/0120), vlevo napůl potopená
 * loďka (později naleziště Archeologie), v leknínech a v rákosí žijí vodní a travní Makromoni.
 * Uzly a hrany kopírují tools/mapgen/gen_lake.py – ZDROJ PRAVDY je v obou místech.
 */
object MistyLake {
    const val VISITED_KEY = "misty_lake_visited"
    const val ENTRY_NODE = "vstup_ze_schodu"
    const val FISHER_NODE = "rybar"
    const val WRECK_NODE = "vrak"
    const val LILY_NODE = "lekniny"
    const val REEDS_NODE = "rakos"
    const val FISH_NODE = "ryby_molo"
    /** Merrinova loďka u mola – převeze do Bludné bažiny (docs/adr/0125). */
    const val BOAT_NODE = "lodka"
    /** Chytání hmyzu v regionu 2 (docs/adr/0146): vážky nad vodou u rákosí, hráč stojí na břehu. */
    const val DRAGONFLY_NODE = "hmyz_vazky"
    const val DRAGONFLY_X = 126; const val DRAGONFLY_Y = 168

    /** Pata rybáře Merrina (Aqulind, č. 5) v art px – stojí u chatrče. */
    const val FISHER_X = 64
    const val FISHER_Y = 112
    const val FISHER_SPECIES = 5

    val MAP = CaveMap(
        artW = 160, artH = 320,
        nodes = listOf(
            CaveNode(ENTRY_NODE, 80, 40), CaveNode("j1", 82, 80), CaveNode(FISHER_NODE, 76, 116), CaveNode("j2", 104, 136),
            CaveNode(LILY_NODE, 20, 146), CaveNode(WRECK_NODE, 50, 148), CaveNode(REEDS_NODE, 138, 140),
            CaveNode(FISH_NODE, 104, 244), CaveNode(BOAT_NODE, 105, 206), CaveNode(DRAGONFLY_NODE, 124, 148)
        ),
        edges = listOf(
            ENTRY_NODE to "j1", "j1" to FISHER_NODE, "j1" to "j2", FISHER_NODE to "j2", FISHER_NODE to WRECK_NODE,
            WRECK_NODE to LILY_NODE, "j2" to REEDS_NODE, "j2" to BOAT_NODE, BOAT_NODE to FISH_NODE, "j2" to DRAGONFLY_NODE
        ),
        exitNode = ENTRY_NODE,
        mountainNode = OzvenaCity.LAKE_NODE,
        crystalNode = null,
        crystal = null,
        encounterNodes = setOf(LILY_NODE, REEDS_NODE),
        parentBiome = "OZVENA",
        isCave = false,
        tapAreas = mapOf(
            ENTRY_NODE to Triple(80, 22, 14),
            FISHER_NODE to Triple(64, 100, 12),
            WRECK_NODE to Triple(50, 222, 18),
            LILY_NODE to Triple(30, 180, 18),
            REEDS_NODE to Triple(142, 170, 16),
            FISH_NODE to Triple(124, 262, 10),
            BOAT_NODE to Triple(128, 204, 12),
            DRAGONFLY_NODE to Triple(DRAGONFLY_X, DRAGONFLY_Y, 10)
        )
    )

    val ACTION_NODES = setOf(ENTRY_NODE, FISHER_NODE, WRECK_NODE, FISH_NODE, BOAT_NODE, DRAGONFLY_NODE)

    const val WRECK_TEXT = "🛶 Napůl potopená loďka. Jméno na boku někdo seškrábal nožem, zbylo jen první písmeno. " +
        "Pod hladinou je v ní něco zaklíněného – bez nářadí na to nedosáhneš."

    /** Repliky rybáře Merrina (Aqulind) – střídají se po dnech. */
    private val FISHER_LINES = listOf(
        "🎣 Rybář Merrin: „Mlha jde nahoru z jezera, ne z propasti. Lidi nahoře si myslí, že je to naopak. Nechávám je.“",
        "🎣 Rybář Merrin: „Molo je moje, ale ryby ne. Klidně si nahoď. Na konci bere nejlíp, tam je hloubka.“",
        "🎣 Rybář Merrin: „Ta loďka? Byla tu dřív než já. Jednou ráno vyplula sama do mlhy a večer se vrátila – potopená.“",
        "🎣 Rybář Merrin: „Ráno a večer je mlha tak hustá, že neuvidíš splávek. Ryby to vědí. Jsou pak drzejší.“",
        "🎣 Rybář Merrin: „Na ostrůvku je mohyla. Kdo ji postavil, nevím. Kameny ale každý rok přibývají.“"
    )

    fun fisherLine(dayOfYear: Int): String = FISHER_LINES[Math.floorMod(dayOfYear, FISHER_LINES.size)]

    /** Je teď hustá mlha (ráno 5–10, večer 17–22)? Ovlivňuje jen vzhled (LakeFxView). */
    fun thickMist(hour: Int): Boolean = hour in 5..9 || hour in 17..21

    fun emptyEncounterText(node: String): String? = when (node) {
        LILY_NODE -> "Pod leknínem se něco mihlo… a zmizelo v mlze. Zkus to znovu."
        REEDS_NODE -> "Rákosí zašumělo, ale nic z něj nevylezlo. Zkus to znovu."
        else -> null
    }
}
