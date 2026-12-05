package cz.uhk.macroflow.pokemon.cave

/**
 * PRALES PRASTARÉHO (docs/adr/0153) – Písečná hrobka před 2000 lety. Od Archeologie lv [UNLOCK_LEVEL] se u lebky
 * Prastarého v hrobce rozvíří písek (portál, [SandTomb.PORTAL_NODE]) a hráč projde na totéž místo v minulosti:
 * prales, vodopád místo štěrbiny, chýše s obětinami, obří kapok, celý chrám, stojící stéla, řeka místo Prašné rokle,
 * otevřené dveře do skály – a vlevo dole živý, spící Prastarý (animace prastary_sheet.png z tools/mapgen/gen_prastary.py).
 * Lidé tu jsou, ale hráč je nikdy neuvidí – jen stopy po nich. Bez setkání.
 * Uzly a hrany kopírují tools/mapgen/gen_jungle.py – ZDROJ PRAVDY je v obou místech.
 */
object AncientJungle {
    const val VISITED_KEY = "ancient_jungle_visited"
    const val UNLOCK_LEVEL = 60
    const val ENTRY_NODE = "pr_portal"
    const val CREATURE_NODE = "prastary"

    /** Spící Prastarý: levý horní roh spritu v art px, počet snímků a jejich délky (gen_prastary.py). */
    const val CREATURE_X0 = -10
    const val CREATURE_Y0 = 470
    const val CREATURE_FRAMES = 24
    val CREATURE_FRAME_MS = IntArray(CREATURE_FRAMES) { 300 }.also { ms ->
        for (f in 17..21) ms[f] = 220
        ms[19] = 900
    }
    /** Střed kruhu menhirů s pískem (portál zpátky), art px. */
    const val PORTAL_X = 246
    const val PORTAL_Y = 594

    val MAP = CaveMap(
        artW = 320, artH = 640,
        nodes = listOf(
            CaveNode(ENTRY_NODE, 246, 610), CaveNode("pr_c1", 232, 556), CaveNode(CREATURE_NODE, 120, 618), CaveNode("dig_11", 226, 496),
            CaveNode("pr_dvere", 284, 532), CaveNode("pr_most", 164, 414), CaveNode("dig_9", 104, 462), CaveNode("pr_c2", 152, 352),
            CaveNode("pr_stela", 78, 330), CaveNode("dig_10", 212, 360), CaveNode("pr_chram", 250, 344), CaveNode("pr_strom", 226, 226),
            CaveNode("pr_c3", 170, 176), CaveNode("pr_ohen", 128, 150), CaveNode("pr_chyse", 84, 136), CaveNode("pr_vodopad", 160, 100)
        ),
        edges = listOf(
            ENTRY_NODE to "pr_c1", "pr_c1" to CREATURE_NODE, "pr_c1" to "dig_11", "pr_c1" to "pr_dvere", "pr_c1" to "pr_most",
            "pr_most" to "dig_9", "pr_most" to "pr_c2", "pr_c2" to "pr_stela", "pr_c2" to "dig_10", "dig_10" to "pr_chram",
            "pr_c2" to "pr_c3", "pr_c3" to "pr_strom", "pr_c3" to "pr_ohen", "pr_ohen" to "pr_chyse", "pr_c3" to "pr_vodopad"
        ),
        exitNode = ENTRY_NODE,
        mountainNode = SandTomb.PORTAL_NODE,
        crystalNode = null,
        crystal = null,
        encounterNodes = emptySet(),
        artPixelsAcross = 160,
        parentBiome = "SAND_TOMB",
        isCave = false,
        tapAreas = mapOf(
            ENTRY_NODE to Triple(PORTAL_X, PORTAL_Y, 24),
            CREATURE_NODE to Triple(118, 548, 56),
            "pr_dvere" to Triple(292, 500, 20), "pr_stela" to Triple(60, 300, 14), "pr_chram" to Triple(248, 280, 40),
            "pr_strom" to Triple(236, 170, 30), "pr_ohen" to Triple(118, 150, 14), "pr_chyse" to Triple(70, 112, 20),
            "pr_vodopad" to Triple(160, 50, 24), "pr_most" to Triple(165, 414, 14),
            // naleziště: klepnutí na sondu nad uzlem (jako v hrobce, SandTomb.PIT_DY)
            "dig_9" to Triple(104, 446, 14), "dig_10" to Triple(212, 344, 14), "dig_11" to Triple(226, 480, 14)
        )
    )

    val TEXTS = mapOf(
        "pr_vodopad" to "💧 Vodopád padá ze skály tam, kde jednou bude jen úzká štěrbina. Voda si tu cestu vyhloubí sama – stačí jí dva tisíce let.",
        "pr_chyse" to "🛖 Chýše z tyček a palmového listí. Uvnitř rozestlané lůžko a miska s kaší, ze které ještě stoupá pára. Nikdo tu není.\nNebo tě jen nevidí.",
        "pr_ohen" to "🔥 Ohniště ještě doutná. Na rohoži leží čerstvé obětiny – ovoce, květy, kadidlo – a všechny jsou otočené k Prastarému.",
        "pr_strom" to "🌳 Obří kapok, kořeny jako zdi. Do kůry někdo vyřezal stovky čárek. Počítal dny? Nebo nádechy?",
        "pr_chram" to "🛕 Chrám je celý, modré glyfy na terasách ještě voní barvou a ze svatyně nahoře je cítit kadidlo.\nZa dva tisíce let z něj zbydou schody a dva sloupy v písku.",
        "pr_stela" to "🗿 Stéla stojí rovně a dá se přečíst: postava s korunou drží v dlani hvězdu a lidé pod ní mají otevřená ústa. Úžas? Hlad?\nGlyfy končí v půlce věty.",
        "pr_most" to "🌉 Kamenný most přes řeku. V budoucnu tu bude jen Prašná rokle a na jejím dně oblázky – teď víš, odkud jsou.",
        "pr_dvere" to "🚪 Dveře do skály jsou otevřené. Uvnitř tma a chladný průvan, který voní mokrým kamenem.\nV budoucnu je najdeš zapečetěné. Zvenku."
    )

    /** Co hráč vidí u spícího Prastarého (střídá se náhodně). */
    val CREATURE_LINES = listOf(
        "🐉 Prastarý spí. Jeden jeho nádech trvá tak dlouho, že bys mezitím zapomněl, co jsi chtěl říct. Mech na hřbetě je starší než chrám.",
        "🐉 Z nozder mu stoupá teplá pára. Ptáci si sedají na jeho rohy jako na větve – nevědí, že sedí na někom.",
        "🐉 Jednou budeš stát na tomhle místě nad jeho lebkou. Teď z jeho kůže sálá teplo a je slyšet srdce. Pomalé. Jako by počítalo.",
        "🐉 Na chvilku pootevřel oko. Jantarová štěrbina se zastavila přesně na tobě – a zase se zavřela. Asi se mu jen zdáš."
    )

    /** Naleziště Archeologie v Pralese (docs/adr/0153) – GatherSpot.DIG_RIVERBANK, DIG_OFFERING, DIG_FLANK. */
    val DIG_NODES = setOf("dig_9", "dig_10", "dig_11")

    val ACTION_NODES = TEXTS.keys + CREATURE_NODE + ENTRY_NODE + DIG_NODES
}
