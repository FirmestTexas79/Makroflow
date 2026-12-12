package cz.uhk.macroflow.pokemon.cave

/**
 * Krypta vzpomínek pod Městem – místo raidu party (docs/adr/0175). Schody od Města, loď mezi sloupy a dvěma sarkofágy,
 * Oltář vzpomínek s mísou bledého světla (tady se vstupuje do vzpomínky – raid), v zadní stěně tři výklenky se
 * vzpomínkami: plamen (Ignileo), lucerna (Vessan), ledový krystal (Aquavulp). Nad mísou se vznáší průsvitná
 * vzpomínka bosse tohoto týdne (kreslí aplikace). Bez divokých setkání.
 * Uzly kopírují tools/mapgen/gen_crypt.py – ZDROJ PRAVDY je v obou místech.
 */
object MemoryCrypt {
    const val ENTRY_NODE = "kr_vstup"
    const val ALTAR_NODE = "kr_oltar"
    /** Uzel vchodu na mapě Města. */
    const val DOOR_NODE = "krypta"
    const val NAME = "Oltář vzpomínek"
    /** Pata průsvitné vzpomínky bosse nad mísou oltáře. */
    const val MEMORY_X = 88
    const val MEMORY_Y = 150

    val MAP = CaveMap(
        artW = 176, artH = 352,
        nodes = listOf(
            CaveNode(ENTRY_NODE, 88, 340), CaveNode("kr_lod", 88, 292), CaveNode("kr_lod2", 88, 226), CaveNode(ALTAR_NODE, 88, 202),
            CaveNode("kr_bok_l", 40, 206), CaveNode("kr_bok_p", 136, 206),
            CaveNode("kr_v1", 36, 118), CaveNode("kr_v2", 88, 116), CaveNode("kr_v3", 140, 118),
            CaveNode("kr_rakev_l", 44, 312), CaveNode("kr_rakev_p", 132, 312)
        ),
        edges = listOf(ENTRY_NODE to "kr_lod", "kr_lod" to "kr_lod2", "kr_lod2" to ALTAR_NODE, "kr_lod2" to "kr_bok_l", "kr_lod2" to "kr_bok_p",
            "kr_bok_l" to "kr_v1", "kr_bok_p" to "kr_v3", "kr_v1" to "kr_v2", "kr_v2" to "kr_v3",
            "kr_lod" to "kr_rakev_l", "kr_lod" to "kr_rakev_p"),
        exitNode = ENTRY_NODE,
        mountainNode = DOOR_NODE,
        crystalNode = null,
        crystal = null,
        encounterNodes = emptySet(),
        parentBiome = "TOWN",
        isCave = false,
        tapAreas = mapOf(
            ENTRY_NODE to Triple(88, 340, 14), ALTAR_NODE to Triple(88, 166, 30),
            "kr_v1" to Triple(36, 76, 16), "kr_v2" to Triple(88, 76, 16), "kr_v3" to Triple(140, 76, 16),
            "kr_rakev_l" to Triple(44, 278, 16), "kr_rakev_p" to Triple(132, 278, 16)
        )
    )

    val TEXTS = mapOf(
        "kr_v1" to "🔥 Ve výklenku hoří plamen, který nic nespaluje. Když se přiblížíš, ucítíš síru a slyšíš hukot hluboko pod zemí – " +
            "srdce vulkánu, jak si ho pamatuje Ignileo.",
        "kr_v2" to "🏮 Stará lucerna z hospody. Sklo je začouzené a uvnitř se pořád svítí. Na držadle je vyrytý sud a jméno, " +
            "které někdo pečlivě vyškrábal. Vessan si to místo pamatuje i za ostatní.",
        "kr_v3" to "❄️ Ledový krystal, který netaje. V jeho nitru se pomalu točí sníh – vrchol hor, odkud Aquavulp vyhlížel " +
            "něco, co nikdy nepřišlo.",
        "kr_rakev_l" to "⚰️ Kamenná rakev. Na víku vytesaná postava se zkříženýma rukama, jméno na čele někdo vysekal dlátem. " +
            "Pod ním zůstalo jen číslo: 017.",
        "kr_rakev_p" to "⚰️ Druhá rakev, stejná jako první. Vysekané jméno, pod ním číslo 018. Víko je nadzvednuté o šířku prstu – " +
            "zevnitř."
    )

    const val ALTAR_INTRO = "Mísa na oltáři je plná bledého světla, které se točí jako voda ve víru. Když nad ni nakloníš hlavu, " +
        "neslyšíš nic – a pak najednou slyšíš všechno: hukot, kroky, smích z hospody, vítr na hřebeni.\n\n" +
        "Vzpomínky tu nejsou mrtvé. Jsou jen zamčené. A kdo do nich vstoupí s partou, může je rozbít."

    val ACTION_NODES = TEXTS.keys + setOf(ENTRY_NODE, ALTAR_NODE)
}
