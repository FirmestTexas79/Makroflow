package cz.uhk.macroflow.pokemon.cave

/**
 * Rudná štola (docs/adr/0146) – Těžba v regionu 2. Vchází se jeskyňkou v pravé stěně Ozvěnového kaňonu
 * ([EchoCanyon.SHAFT_NODE]). Opuštěná štola v rudém pískovci o třech patrech: nakládka s Kobaltovou žílou,
 * obsidiánový sál (vychladlá láva) s Obsidiánovou žílou a kráter po meteoritu s Hvězdnou žílou.
 * Uzly a hrany kopíruje tools/mapgen/gen_shaft.py – ZDROJ PRAVDY je v obou místech.
 */
object OreShaft {
    const val VISITED_KEY = "ore_shaft_visited"
    const val ENTRY_NODE = "vychod_stoly"
    const val COBALT_NODE = "zila_kobalt"
    const val OBSIDIAN_NODE = "zila_obsidian"
    const val STAR_NODE = "zila_hvezdna"

    /** Pata žíly (střed spodní hrany obrázku Gather2Art.vein) v art px – stejné jako VEINS v gen_shaft.py. */
    val VEINS = mapOf(COBALT_NODE to (36 to 344), OBSIDIAN_NODE to (116 to 224), STAR_NODE to (75 to 84))

    val MAP = CaveMap(
        artW = 150, artH = 420,
        nodes = listOf(
            CaveNode(ENTRY_NODE, 75, 410), CaveNode("nakladka", 75, 356), CaveNode(COBALT_NODE, 38, 352), CaveNode("sut", 114, 346),
            CaveNode("obsidianovy_sal", 75, 240), CaveNode(OBSIDIAN_NODE, 114, 232),
            CaveNode("krater", 75, 128), CaveNode(STAR_NODE, 75, 92), CaveNode("hvezdny_prach", 116, 118)
        ),
        edges = listOf(
            ENTRY_NODE to "nakladka", "nakladka" to COBALT_NODE, "nakladka" to "sut", "nakladka" to "obsidianovy_sal",
            "obsidianovy_sal" to OBSIDIAN_NODE, "obsidianovy_sal" to "krater", "krater" to STAR_NODE, "krater" to "hvezdny_prach"
        ),
        exitNode = ENTRY_NODE,
        mountainNode = EchoCanyon.SHAFT_NODE,
        crystalNode = null,
        crystal = null,
        encounterNodes = setOf("sut", "hvezdny_prach"),
        parentBiome = "ECHO_CANYON",
        isCave = true,
        tapAreas = VEINS.mapValues { (_, p) -> Triple(p.first, p.second - 9, 13) } + mapOf(ENTRY_NODE to Triple(75, 410, 12))
    )

    val ACTION_NODES = setOf(ENTRY_NODE, COBALT_NODE, OBSIDIAN_NODE, STAR_NODE)
}
