package cz.uhk.macroflow.pokemon.cave

/**
 * Bludná bažina (Akt II, docs/adr/0125): vedlejší lokace za Mlžným jezerem, sem hráče převeze Merrinova loďka.
 * Rozbahněná pěšina a dřevěný chodník přes protoku, tůně s lekníny a okřehkem, orobinec, mrtvé stromy s vousy lišejníku,
 * svítící houby a nad velkou tůní bludičky (setkání). Dole na ostrůvku nakloněná věž alchymistky Charmirry (Makromon 017):
 * dveře vedou do přízemí věže (AlchTower, docs/adr/0129), kde Charmirra čeká u kotle; runový kámen vlevo dole. Večerní šero a mlha při zemi.
 * Názvy uzlů musí být v celé hře jedinečné (přepínač uzlů v mapě je společný – „vez“ patří Ozvěně).
 * Uzly a hrany kopírují tools/mapgen/gen_swamp.py – ZDROJ PRAVDY je v obou místech.
 */
object Swamp {
    const val VISITED_KEY = "swamp_visited"
    const val MET_KEY = "swamp_charmirra"
    val KEYS = setOf(VISITED_KEY, MET_KEY)

    const val ENTRY_NODE = "vstup_z_lodky"
    const val WISP_NODE = "bludicky"
    const val SEDGE_NODE = "ostrice"
    const val STONE_NODE = "kamen"
    const val DOOR_NODE = "vez_charmirry"

    // Bylinkářství (docs/adr/0144): kde hráč stojí u trsu; trs kreslí HerbPatchView na PATCHES (pata trsu, art px)
    const val HERB_PEAT_NODE = "byl_raseliniste"
    const val HERB_MARIGOLD_NODE = "byl_blatouchy"
    const val HERB_GLOW_NODE = "byl_svitivky"
    const val HERB_WISP_NODE = "byl_bludicky"
    /** Kácení v regionu 2 (docs/adr/0146): bahenní cypřiš vpravo od věže. */
    const val CYPRESS_NODE = "strom_cypris"
    const val CYPRESS_X = 146; const val CYPRESS_Y = 196
    val HERB_NODES = setOf(HERB_PEAT_NODE, HERB_MARIGOLD_NODE, HERB_GLOW_NODE, HERB_WISP_NODE)
    val PATCHES = mapOf(HERB_PEAT_NODE to (66 to 86), HERB_MARIGOLD_NODE to (106 to 60), HERB_GLOW_NODE to (72 to 250), HERB_WISP_NODE to (40 to 316))
    const val NAME = "Alchymistka Charmirra"

    /** Kde stojí Charmirra ve dveřích věže v úvodní cutscéně Alchymie (art px). */
    const val CHARMIRRA_X = 136
    const val CHARMIRRA_Y = 304
    /** Ústí komína věže a okna (art px) – dým a blikání ve SwampFxView. */
    val CHIMNEY = 120 to 178
    val WINDOWS = listOf(105 to 235, 104 to 262)

    val MAP = CaveMap(
        artW = 160, artH = 320,
        nodes = listOf(
            CaveNode(ENTRY_NODE, 36, 34), CaveNode("b1", 48, 78), CaveNode("chodnik", 62, 114), CaveNode("b2", 74, 150),
            CaveNode(WISP_NODE, 120, 132), CaveNode("b3", 54, 210), CaveNode(SEDGE_NODE, 26, 206), CaveNode(STONE_NODE, 26, 254),
            CaveNode("b4", 68, 274), CaveNode(DOOR_NODE, 100, 310),
            CaveNode(HERB_PEAT_NODE, 52, 90), CaveNode(HERB_MARIGOLD_NODE, 92, 48), CaveNode(HERB_GLOW_NODE, 56, 254),
            CaveNode(HERB_WISP_NODE, 58, 310), CaveNode(CYPRESS_NODE, 140, 204)
        ),
        edges = listOf(
            ENTRY_NODE to "b1", "b1" to "chodnik", "chodnik" to "b2", "b2" to WISP_NODE, "b2" to "b3", "b3" to SEDGE_NODE,
            "b3" to STONE_NODE, "b3" to "b4", "b4" to DOOR_NODE, WISP_NODE to CYPRESS_NODE,
            "b1" to HERB_PEAT_NODE, ENTRY_NODE to HERB_MARIGOLD_NODE, "b4" to HERB_GLOW_NODE, "b4" to HERB_WISP_NODE
        ),
        exitNode = ENTRY_NODE,
        mountainNode = MistyLake.BOAT_NODE,
        crystalNode = null,
        crystal = null,
        encounterNodes = setOf(WISP_NODE, SEDGE_NODE),
        parentBiome = "MISTY_LAKE",
        isCave = false,
        tapAreas = mapOf(
            ENTRY_NODE to Triple(52, 16, 14),
            WISP_NODE to Triple(126, 92, 22),
            SEDGE_NODE to Triple(14, 184, 16),
            STONE_NODE to Triple(24, 234, 10),
            DOOR_NODE to Triple(100, 292, 10),
            HERB_PEAT_NODE to Triple(66, 78, 11), HERB_MARIGOLD_NODE to Triple(106, 52, 11),
            HERB_GLOW_NODE to Triple(72, 242, 11), HERB_WISP_NODE to Triple(40, 308, 11),
            CYPRESS_NODE to Triple(CYPRESS_X, CYPRESS_Y - 14, 12)
        )
    )

    val ACTION_NODES = setOf(ENTRY_NODE, STONE_NODE, DOOR_NODE, CYPRESS_NODE) + HERB_NODES

    const val STONE_TEXT = "🪨 Runový kámen. Spirála do něj vyrytá slabě svítí, i když na ni nic nesvítí. " +
        "Když k ní přiložíš dlaň, je teplá – jako by v kameni něco pomalu vřelo."

    const val INTRO = "Ve dveřích věže stojí Charmirra. Pastelová spirála na jejím ocase se pomalu otáčí a v tlapkách drží " +
        "lahvičku, ve které se převaluje světlo.\n\n" +
        "„Ty jsi připlul s Merrinem? Tak to musíš mít trpělivost. Ta se v alchymii hodí víc než šikovné tlapky,“ usměje se.\n\n" +
        "„Kotel vaří sám – ty jen sléváš. Dvě stejné lahvičky dají jednu silnější. Dvacet stupňů, od obyčejné zkumavky " +
        "až po Elixír mudrců. Na polici je málo místa, tak se nauč, co spolu slít a kdy.“\n\n" +
        "„Ovoce ze sadu, ryby z jezera a kosti z hrobky si přines. Uvařím ti z nich věci, které tě ochrání i venku. " +
        "A kdyby se ti někdy podařilo slít dva Elixíry mudrců…“ Zarazí se. „…tak by vznikl Elixír života. Ten probudí i to, " +
        "na co zapomněl celý Svět.“"
    const val GREETING = "„Kotel bublá, police čeká,“ kývne Charmirra ke dveřím. „A nezapomeň slévat – plná police je smutná police.“"
    const val OPEN = "⚗️ Do laboratoře"

    private val LINES = listOf(
        "⚗️ Charmirra: „Bludičky nad tůní nejsou duše. Jsou to světla, která někdo zapomněl zhasnout. Neber si je domů.“",
        "⚗️ Charmirra: „Věž se naklání, protože bažina pod ní dýchá. Každý rok o kousek. Ještě tak sto let.“",
        "⚗️ Charmirra: „Merrin mi vozí ryby a já mu dávám lektvar proti mlze. Nefunguje, ale chutná mu.“",
        "⚗️ Charmirra: „Kdo chodí hodně pěšky, tomu kotel vaří líp. Nevím proč. Kotel to taky neví.“"
    )

    fun line(dayOfYear: Int): String = LINES[Math.floorMod(dayOfYear, LINES.size)]

    fun emptyEncounterText(node: String): String? = when (node) {
        WISP_NODE -> "Bludička ti zablikala před nosem a uhnula nad vodu. Zkus to znovu."
        SEDGE_NODE -> "V ostřici to zašustilo a ztichlo. Zkus to znovu."
        else -> null
    }
}
