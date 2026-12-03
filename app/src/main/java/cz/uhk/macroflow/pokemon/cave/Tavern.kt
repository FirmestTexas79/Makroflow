package cz.uhk.macroflow.pokemon.cave

/**
 * Hostinec U Plného kotle v Ozvěně – Vaření (docs/adr/0145). Osm stanic (kuchařské stoly s plotnou a prkénkem) ve dvou
 * řadách: 1–4 u zadní zdi pod měděnými digestořemi, 5–8 volně stojící. Hrnec (v klidu / vaření s naběračkou), krájející
 * nůž a plachtu přes zamčenou stanici kreslí aplikace podle stavu.
 * Hostinský Mazánek (Makromon Gudwin) stojí u výčepu, vpravo dlouhý stůl u zdi (fáze 3: objevená jídla na podtácích).
 * Uzly kopírují tools/mapgen/gen_tavern.py – ZDROJ PRAVDY je v obou místech.
 */
object Tavern {
    const val ENTRY_NODE = "ho_vstup"
    const val INNKEEPER_NODE = "ho_hostinsky"
    const val TABLE_NODE = "ho_stul"
    /** Uzel dveří na mapě Ozvěny. */
    const val DOOR_NODE = OzvenaCity.TAVERN_NODE
    const val NAME = "Hostinský Mazánek"
    const val MET_KEY = "hostinec_mazanek"
    /** První vstup do hostince – od té doby padá při sběru koření (příběhový příznak, synchronizuje se). */
    const val VISITED_KEY = "hostinec_visited"

    /** Pata hostinského (gen_tavern.py: INNKEEPER). */
    const val INNKEEPER_X = 76
    const val INNKEEPER_Y = 246

    /** Levý horní roh míst pro jídla na desce stolu (gen_tavern.py: long_table na 153, 334 → deska 139–166 × 223–327). */
    const val TABLE_X = 140
    const val TABLE_Y = 224

    /** Stanice 1–8: střed kamen a pata (gen_tavern.py: STATIONS). */
    val STATIONS = listOf(22 to 112, 56 to 112, 120 to 112, 154 to 112, 22 to 190, 56 to 190, 120 to 190, 154 to 190)
    fun stationNode(i: Int) = "ho_st${i + 1}"
    fun stationOf(node: String?): Int? {
        if (node == null || !node.startsWith("ho_st")) return null
        return node.removePrefix("ho_st").toIntOrNull()?.minus(1)?.takeIf { it in STATIONS.indices }
    }

    // geometrie kuchařského stolu a překryvů (tools/mapgen/tavern/kitchen_parts.py)
    const val STOVE_W = 30
    const val STOVE_H = 30
    /** Výřez hrnce s plotnou: x, y (od levého horního rohu stolu, y může být záporné), šířka, výška. */
    val STOVE_BOX = intArrayOf(12, -21, 18, 35)
    const val STOVE_FRAMES = 18
    /** Výřez prkénka s nožem. */
    val KNIFE_BOX = intArrayOf(0, -8, 15, 22)
    const val KNIFE_FRAMES = 6
    const val COVER_W = 32
    const val COVER_H = 32

    val MAP = CaveMap(
        artW = 176, artH = 352,
        nodes = listOf(
            CaveNode(ENTRY_NODE, 88, 342), CaveNode("ho_stred", 88, 212), CaveNode("ho_ulicka", 88, 136),
            CaveNode(INNKEEPER_NODE, 60, 266), CaveNode(TABLE_NODE, 118, 278)
        ) + STATIONS.mapIndexed { i, (x, y) -> CaveNode(stationNode(i), x, y + 12) },
        edges = listOf(ENTRY_NODE to "ho_stred", "ho_stred" to "ho_ulicka", "ho_stred" to INNKEEPER_NODE, "ho_stred" to TABLE_NODE) +
            (0 until 4).map { "ho_ulicka" to stationNode(it) } + (4 until 8).map { "ho_stred" to stationNode(it) },
        exitNode = ENTRY_NODE,
        mountainNode = DOOR_NODE,
        crystalNode = null,
        crystal = null,
        encounterNodes = emptySet(),
        parentBiome = "OZVENA",
        isCave = false,
        tapAreas = mapOf(
            ENTRY_NODE to Triple(88, 346, 12), INNKEEPER_NODE to Triple(76, 228, 20), TABLE_NODE to Triple(154, 278, 46)
        ) + STATIONS.mapIndexed { i, (x, y) -> stationNode(i) to Triple(x, y - 14, 15) },
        // stanice u bočních zdí by jinak zakrýval HUD – kamera smí vyjet kousek za zeď
        sideMargin = 24,
        edgeColor = 0xFF140B08.toInt()
    )

    val ACTION_NODES: Set<String> = setOf(ENTRY_NODE, INNKEEPER_NODE, TABLE_NODE) + STATIONS.indices.map { stationNode(it) }

    val TEXTS = mapOf(
        TABLE_NODE to "🍽️ Dlouhý stůl u zdi s lněným běhounem. Každé objevené jídlo tu stojí na podtácku, který si zaslouží."
    )

    /** Mazánkovo přivítání (poprvé) a krátké repliky (potom). */
    val GREETING = listOf(
        "🍲 $NAME si otře tlapy do zástěry: „Host do domu! U Plného kotle se vaří, i když tu zrovna nikdo není. " +
            "Kamna jsou tvoje – první ti půjčím hned, ostatní jsou zatím pod plachtou.“",
        "„Recepty se tu nekupují, ty se objevují. Hodíš do hrnce koření, co najdeš venku – sůl z hor, kmín ze záhonů, " +
            "med od hmyzu – a uvidíš, co z toho vyleze. Ze samotné soli bývá chleba. Vždycky.“",
        "„Čím víc druhů koření dáš dohromady, tím déle to trvá a tím víc ho spotřebuješ. Zato můžeš objevit něco vzácného. " +
            "A když z koření nic nejde, nic ti nevezmu – jen řeknu, že tudy cesta nevede.“"
    )
    val LINES = listOf(
        "🍲 $NAME: „Koření padá všude, kde se pracuje. Kdo pracuje, ten jí. Tak to u nás chodí.“",
        "🍲 $NAME: „Šafrán? Ten se najde jen v hrobce, a i tam málokdy. Šetři ho na něco pořádného.“",
        "🍲 $NAME: „Další kamna? Až budeš umět víc. Plachtu z nich sundám, až na to přijde čas.“"
    )
}
