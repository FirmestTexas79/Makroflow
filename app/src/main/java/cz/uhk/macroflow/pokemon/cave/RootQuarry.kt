package cz.uhk.macroflow.pokemon.cave

/**
 * Zóna 3 (Hlubina): RAŽBA ŘÁDU (docs/adr/0149) – Těžba v Hlubině. Za zamčenými dveřmi Pozorovatelny B ([RootWatch], uzel
 * [DOOR_NODE]) začal Řád razit štolu do skály a zastavil ji, když na jejím konci prorazil kořen. U jeho paty roste Mízový
 * krystal, který tepe jednou za hodinu – to je ťukání slyšet přes dveře. Tři žíly: Tichá ruda, Lumenit, Mízový krystal.
 * Uzly, hrany a [VEINS] kopírují tools/mapgen/gen_quarry.py – ZDROJ PRAVDY je v obou místech.
 */
object RootQuarry {
    const val VISITED_KEY = "zona3_razba"
    const val ENTRY_NODE = "rz_vychod"
    /** Dveře v Pozorovatelně B, kterými se sem chodí. */
    const val DOOR_NODE = "pb_dvere"
    const val SILENT_NODE = "zila_ticha"
    const val LUMENITE_NODE = "zila_lumenit"
    const val SAP_NODE = "zila_miza"

    /** Pata žíly (střed spodní hrany obrázku Gather3Art.vein) v art px – stejné jako VEINS v gen_quarry.py. */
    val VEINS = mapOf(SILENT_NODE to (32 to 266), LUMENITE_NODE to (146 to 182), SAP_NODE to (100 to 112))

    val MAP = CaveMap(
        artW = 176, artH = 352,
        nodes = listOf(
            CaveNode(ENTRY_NODE, 88, 342), CaveNode("rz_prah", 88, 314), CaveNode("rz_tabule", 46, 318),
            CaveNode("rz_vozik", 88, 262), CaveNode(SILENT_NODE, 54, 270),
            CaveNode("rz_vyztuz", 88, 198), CaveNode(LUMENITE_NODE, 122, 186), CaveNode("rz_sut", 54, 196),
            CaveNode("rz_konec", 88, 140), CaveNode(SAP_NODE, 96, 126), CaveNode("rz_vrtak", 50, 132)
        ),
        edges = listOf(
            ENTRY_NODE to "rz_prah", "rz_prah" to "rz_tabule", "rz_prah" to "rz_vozik", "rz_vozik" to SILENT_NODE,
            "rz_vozik" to "rz_vyztuz", "rz_vyztuz" to LUMENITE_NODE, "rz_vyztuz" to "rz_sut", "rz_vyztuz" to "rz_konec",
            "rz_konec" to SAP_NODE, "rz_konec" to "rz_vrtak"
        ),
        exitNode = ENTRY_NODE,
        mountainNode = DOOR_NODE,
        crystalNode = null,
        crystal = null,
        encounterNodes = setOf("rz_sut", "rz_vrtak"),
        parentBiome = "ROOT_WATCH",
        isCave = true,
        tapAreas = VEINS.mapValues { (_, p) -> Triple(p.first, p.second - 9, 13) } + mapOf(
            ENTRY_NODE to Triple(88, 336, 14), "rz_tabule" to Triple(44, 290, 14), "rz_vozik" to Triple(88, 240, 14),
            "rz_vrtak" to Triple(42, 108, 14)
        )
    )

    val TEXTS = mapOf(
        "rz_tabule" to "📋 RAŽBA 2 – DENNÍ ZÁZNAM\nDEN 1: PRÁH ZALIT. DEN 6: VÝZTUŽ 1–3. DEN 11: NARAŽENA ŽÍLA, KTERÁ NEZVONÍ. DEN 14: LUMENIT – NEHLÁSIT NAHORU.\n" +
            "DEN 19: ČELBA SE HÝBE. DEN 20: RAŽBU ZASTAVIT. DVEŘE ZAPEČETIT.\nPod tím tužkou: „Ťuká to jednou za hodinu. Přesně. Už jsem to přestal počítat.“",
        "rz_vozik" to "🛒 Důlní vozík plný fialového kamene. Nikdo ho už neodvezl – na kolech je rez a na rudě prach z 20. dne.\n" +
            "Na boku křídou: L – NEHLÁSIT.",
        "rz_vrtak" to "🔩 Vrtací souprava, vrták zalomený ve skále. Kořen ho obrostl jako trn a pomalu ho vytahuje ven.\n" +
            "Na rukojeti visí rukavice. Prsty má pořád zaťaté."
    )

    val ACTION_NODES = setOf(ENTRY_NODE, SILENT_NODE, LUMENITE_NODE, SAP_NODE) + TEXTS.keys

    /** Nový popis dveří v Pozorovatelně B: pečeť praskla, dveře jdou otevřít. */
    const val DOOR_TEXT = "🚪 Ocelové dveře s pečetí vah. Pečeť praskla – kořen ji zevnitř prorazil a dveře jdou odtlačit. " +
        "Zevnitř je slyšet tiché, pravidelné ťukání. Jednou za hodinu. Jako tep.\nNa rámu cedulka: RAŽBA 2 – UZAVŘENO."
}
