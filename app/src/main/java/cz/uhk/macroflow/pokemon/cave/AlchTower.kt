package cz.uhk.macroflow.pokemon.cave

/**
 * Přízemí Charmirřiny věže v Bludné bažině (docs/adr/0129) – meziprostor před minihrou Alchymie, obdoba Staré kovárny.
 * Kulatá místnost z fialového kamene: vlevo nahoře kotel na krbu pod měděným kloboukem (odtud Alchymie), vpravo pod
 * oknem s měsícem tři podstavce na relikvie z transmutace, uprostřed křídový kruh se spirálou a pěti svícemi, vlevo
 * destilace, sušák bylin a spíž surovin, vpravo knihovna s grimoárem a schody nahoru. Bez divokých setkání.
 * Uzly kopírují tools/mapgen/gen_alch_tower.py – ZDROJ PRAVDY je v obou místech.
 */
object AlchTower {
    const val ENTRY_NODE = "cv_vstup"
    const val CHARMIRRA_NODE = "cv_charmirra"
    const val CAULDRON_NODE = "cv_kotel"
    const val PEDESTAL_NODE = "cv_podstavce"

    /** Pata spritu Charmirry (art px) – kreslí ji aplikace ostře z originálu (placeMakromonNpc), dívá se ke kotli. */
    const val CHARMIRRA_X = 90
    const val CHARMIRRA_Y = 166

    /** Tři podstavce pod oknem (střed horní plochy) – aplikace na ně staví relikvie z transmutace Alchymie. */
    val PEDESTALS = listOf(120 to 106, 136 to 106, 152 to 106)
    /** Hladina kotle (střed, art px) – odtud vystoupají bubliny a pára a vyletí nová relikvie. */
    val CAULDRON = 44 to 107
    /** Plameny svící (art px) – blikání v AlchTowerFxView. */
    val CANDLES = listOf(151 to 310, 88 to 203, 122 to 221, 109 to 255, 67 to 253, 54 to 223, 64 to 68, 112 to 66, 162 to 69)
    /** Okno s měsícem (levý horní roh a rozměr skla). */
    val WINDOW = Triple(123, 14, 18)

    val MAP = CaveMap(
        artW = 176, artH = 352,
        nodes = listOf(
            CaveNode(ENTRY_NODE, 88, 342), CaveNode("cv_kruh", 88, 238), CaveNode(CHARMIRRA_NODE, 90, 182), CaveNode(CAULDRON_NODE, 56, 158),
            CaveNode(PEDESTAL_NODE, 136, 140), CaveNode("cv_destilace", 40, 236), CaveNode("cv_knihy", 138, 238),
            CaveNode("cv_spiz", 60, 300), CaveNode("cv_schody", 124, 318)
        ),
        edges = listOf(ENTRY_NODE to "cv_kruh", "cv_kruh" to CHARMIRRA_NODE, CHARMIRRA_NODE to CAULDRON_NODE, CHARMIRRA_NODE to PEDESTAL_NODE,
            "cv_kruh" to "cv_destilace", "cv_kruh" to "cv_knihy", "cv_kruh" to "cv_spiz", "cv_kruh" to "cv_schody",
            CAULDRON_NODE to "cv_destilace", "cv_knihy" to PEDESTAL_NODE, ENTRY_NODE to "cv_spiz", ENTRY_NODE to "cv_schody"),
        exitNode = ENTRY_NODE,
        mountainNode = Swamp.DOOR_NODE,
        crystalNode = null,
        crystal = null,
        encounterNodes = emptySet(),
        parentBiome = "SWAMP",
        isCave = false,
        tapAreas = mapOf(
            ENTRY_NODE to Triple(88, 346, 12), CHARMIRRA_NODE to Triple(90, 142, 16), CAULDRON_NODE to Triple(44, 116, 24),
            PEDESTAL_NODE to Triple(136, 112, 22), "cv_kruh" to Triple(88, 238, 20), "cv_destilace" to Triple(30, 200, 20),
            "cv_knihy" to Triple(152, 190, 22), "cv_spiz" to Triple(28, 290, 24), "cv_schody" to Triple(150, 290, 22)
        )
    )

    val TEXTS = mapOf(
        "cv_kruh" to "🌀 Křídový kruh se spirálou uprostřed. Křída slabě svítí, i když je čerstvě setřená – Charmirra ho prý " +
            "obkresluje každé ráno. Pět svící kolem nikdy nedohoří.",
        "cv_destilace" to "⚗️ Destilace: měděný kotlík nad modrým plamínkem, labutí krk a baňka, do které kape růžový destilát. " +
            "Kapka za minutu. Charmirra říká, že spěchat se tu nevyplácí.",
        "cv_knihy" to "📖 Regál knih a pult s grimoárem. Na otevřené stránce je spirála a pod ní poznámka: „Dvě stejné dají jednu lepší. " +
            "Platí pro lahvičky. Pro lidi ne vždycky.“ Pár knih se svezlo na stranu – věž se naklání.",
        "cv_spiz" to "🧺 Spíž surovin: košík jablek ze Ztichlého sadu, soudek ryb z Mlžného jezera a bedna kostí z Písečné hrobky. " +
            "Nad tím na sušáku byliny, květy a cop česneku.",
        "cv_schody" to "🪜 Schody se stáčí po zdi nahoru do tmy. Na třetím schodu hoří svíce, dál už ne. " +
            "„Nahoře spím. A nahoře taky věž vrže nejvíc,“ volá Charmirra. „Tam ne.“",
        PEDESTAL_NODE to "🏺 Tři kamenné podstavce s mosaznou obrubou a tyrkysově žhnoucím lůžkem. Charmirra říká, že na ně patří " +
            "relikvie z transmutace: Kámen mudrců, Věčný alembik a Ouroboros."
    )

    val ACTION_NODES = TEXTS.keys + setOf(ENTRY_NODE, CHARMIRRA_NODE, CAULDRON_NODE)
}
