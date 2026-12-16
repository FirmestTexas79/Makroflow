package cz.uhk.macroflow.pokemon.cave

/**
 * Domov ve Městě – pokoj s trofejemi za osobní rekordy z tréninkového deníku (docs/adr/0195). Na nástěnné polici
 * stojí trofeje (kreslí je aplikace podle rekordů, [SLOTS]), truhla otevírá Kapsu, na koberci stojí parťák –
 * Makromon z lišty. Bez divokých setkání.
 * Uzly kopírují tools/mapgen/gen_home.py – ZDROJ PRAVDY je v obou místech.
 */
object Home {
    const val ENTRY_NODE = "dm_vstup"
    const val SHELF_NODE = "dm_police"
    const val CHEST_NODE = "dm_truhla"
    const val PARTNER_NODE = "dm_partak"
    /** Uzel dveří na mapě Města (dřív rovnou otevíral Kapsu). */
    const val DOOR_NODE = "domov"

    /** Pata parťáka na koberci (gen_home.py: PARTNER). */
    const val PARTNER_X = 104
    const val PARTNER_Y = 200

    /** Sloty trofejí na polici: střed x a pata y (gen_home.py: SLOTS) – horní deska zleva doprava, pak dolní. */
    val SLOTS = listOf(66 to 38, 88 to 38, 110 to 38, 66 to 66, 88 to 66, 110 to 66)
    const val TROPHY_W = 12
    const val TROPHY_H = 17

    val MAP = CaveMap(
        artW = 176, artH = 352,
        nodes = listOf(
            CaveNode(ENTRY_NODE, 88, 342), CaveNode("dm_stred", 88, 270), CaveNode("dm_koberec", 76, 196), CaveNode(SHELF_NODE, 88, 100),
            CaveNode("dm_okno", 26, 98), CaveNode(CHEST_NODE, 34, 152), CaveNode("dm_postel", 116, 160), CaveNode("dm_cinky", 46, 236),
            CaveNode("dm_stul", 124, 270), CaveNode(PARTNER_NODE, 98, 224), CaveNode("dm_lavice", 66, 296)
        ),
        edges = listOf(ENTRY_NODE to "dm_stred", "dm_stred" to "dm_koberec", "dm_koberec" to SHELF_NODE, SHELF_NODE to "dm_okno",
            "dm_okno" to CHEST_NODE, "dm_koberec" to CHEST_NODE, "dm_koberec" to "dm_postel", SHELF_NODE to "dm_postel",
            "dm_stred" to "dm_cinky", "dm_koberec" to "dm_cinky", "dm_stred" to "dm_stul", "dm_koberec" to PARTNER_NODE,
            "dm_stred" to PARTNER_NODE, "dm_stred" to "dm_lavice"),
        exitNode = ENTRY_NODE,
        mountainNode = DOOR_NODE,
        crystalNode = null,
        crystal = null,
        encounterNodes = emptySet(),
        parentBiome = "TOWN",
        isCave = false,
        tapAreas = mapOf(
            ENTRY_NODE to Triple(88, 344, 12), SHELF_NODE to Triple(88, 42, 34), "dm_okno" to Triple(24, 31, 15),
            CHEST_NODE to Triple(28, 126, 14), "dm_postel" to Triple(146, 114, 22), "dm_cinky" to Triple(24, 212, 15),
            "dm_stul" to Triple(148, 232, 16), PARTNER_NODE to Triple(PARTNER_X, PARTNER_Y - 14, 14), "dm_lavice" to Triple(40, 286, 18)
        )
    )

    /** Místa, která se jen prohlédnou (onInspectTap). */
    val TEXTS = mapOf(
        "dm_okno" to "🪟 Za oknem je vidět kus Města a za střechami zelené kopce Louky. Na parapetu leží tužka a ohryzek – " +
            "někdo tu rád plánuje.",
        "dm_postel" to "🛏️ Postel s prošívanou dekou. Záplaty má každou jinou. Spánek se počítá – sval roste, když odpočíváš.",
        "dm_cinky" to "🏋️ Stojan s jednoručkami. Ty nejmenší jsou ohlazené do lesku, ty největší mají na rukojeti ještě nálepku z obchodu.",
        "dm_stul" to "📓 Na stole leží otevřený tréninkový deník. Jedna řádka je podtržená červeně – tam padl poslední rekord.",
        "dm_lavice" to "🏋️ Lavice s osou na stojanech. Kotouče jsou utažené zámky, kdyby ses chtěl zítra vrátit."
    )

    const val NAME = "Domov"
    const val SHELF_TITLE = "Trofejní police"
    const val EMPTY_SHELF = "Police je zatím prázdná. Až v tréninkovém deníku překonáš svůj rekord – víc kil nebo víc " +
        "opakování na stejnou váhu – postaví se sem trofej s cvikem, sérií a datem."
    const val CHEST_OPEN = "🧰 Otevřít Kapsu"

    val ACTION_NODES = TEXTS.keys + setOf(ENTRY_NODE, SHELF_NODE, CHEST_NODE, PARTNER_NODE)

    /** Hláška parťáka podle počtu trofejí (klepnutí na něj v pokoji). */
    fun partnerLine(name: String, trophies: Int): String = when {
        trophies == 0 -> "$name kouká na prázdnou polici a pak na tebe. Je jasné, co tím myslí."
        trophies < 3 -> "$name hrdě stojí u police a ukazuje na trofej, jako by ji vyhrál sám."
        else -> "$name si trofeje přeskládává pořád dokola. Nejvíc se mu líbí ta, co se nejvíc blýská."
    }

    /** Oslava nového rekordu (parťák se raduje, dostane XP). */
    fun celebration(name: String, records: List<String>, xp: Int): String {
        val list = records.joinToString("\n") { "🏆 $it" }
        val head = if (records.size == 1) "Na polici přibyla trofej!" else "Na polici přibyly trofeje!"
        return "$head\n\n$list\n\n$name nadšeně poskakuje kolem police." + if (xp > 0) " Za tvou dřinu dostává $xp XP." else ""
    }
}
