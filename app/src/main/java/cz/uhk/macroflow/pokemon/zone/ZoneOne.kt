package cz.uhk.macroflow.pokemon.zone

/**
 * Mapa „Zóna 1“ v deníku a teleport mezi lokacemi (docs/adr/0052). Čistá pravidla, pokryto testy.
 *
 * Rozvržení (obdélníky, spoje východ → vchod, pozice NPC) generuje tools/mapgen/gen_zone.py
 * do assets/zone/zone1.json; tady jsou jen pravidla: co je vidět, kam se dá teleportovat.
 *
 * Tajné lokace (Zapomenutý háj) se na mapě ukážou jen tehdy, když v nich hráč právě stojí –
 * platí pro všechny tajné lokace i do budoucna.
 */
object ZoneOne {
    const val TITLE = "Zóna 1"

    /** Zóny na stránce Mapa: číslo → název (záložky). Zóna 2 = Akt II za Branou světů. */
    val ZONES = listOf(1 to TITLE, 2 to "Zóna 2", 3 to "Zóna 3")

    /** Lokace aktu II (Zóna 2) – mapa v assets/zone2 (tools/mapgen/gen_zone2.py). */
    val ZONE2 = setOf("ASH_PLAIN", "QUIET_ORCHARD", "ECHO_CANYON", "OZVENA", "MISTY_LAKE", "SAND_TOMB", "SWAMP")

    /** Lokace aktu III (Zóna 3, Hlubina, docs/adr/0106) – mapa v assets/zone3 (tools/mapgen/gen_zone3.py). */
    val ZONE3 = setOf("ROOT_CAMP", "ROOT_WATCH", "ROOT_SIGNAL", "ROOT_BRIDGE", "ROOT_SLOPECAMP", "ROOT_NAMELESS", "ROOT_TEMPLE", "ROOT_FOREST", "ROOT_THRESHOLD", "ROOT_TRUNK", "ROOT_HEART")

    /** Interiéry zóny 2 (na mapě nejsou, ale patří do ní). */
    val ZONE2_INTERIORS = setOf("ANCIENT_JUNGLE", "ARENA_HALL", "ALCH_TOWER", "TAVERN", "ORE_SHAFT", "TOWER_LOBBY", "TOWER_HIDEOUT", "TOWER_ABYSS", "TOWER_ARCHIVE", "TOWER_MEASURE", "TOWER_PLAIN", "TOWER_FOREST", "TOWER_ROCK", "TOWER_CAVE", "TOWER_WATER", "TOWER_DORM", "TOWER_ICE", "TOWER_FIRE", "TOWER_OFFICE", "TOWER_FAIRY", "TOWER_POISON")

    /** Interiéry zóny 3 (na mapě nejsou, ale patří do ní). */
    val ZONE3_INTERIORS = setOf("ROOT_QUARRY")

    fun zoneOf(biome: String): Int = when (biome) {
        in ZONE3, in ZONE3_INTERIORS -> 3
        in ZONE2, in ZONE2_INTERIORS -> 2
        else -> 1
    }

    /** Soubor s rozvržením a složka obrázků zóny. */
    fun assetDir(zone: Int) = when (zone) { 2 -> "zone2"; 3 -> "zone3"; else -> "zone" }
    fun jsonPath(zone: Int) = when (zone) { 2 -> "zone2/zone2.json"; 3 -> "zone3/zone3.json"; else -> "zone/zone1.json" }
    fun title(zone: Int) = ZONES.firstOrNull { it.first == zone }?.second ?: TITLE

    /** Příznak objevené lokace (synchronizuje se se StoryFlags). */
    const val SEEN_PREFIX = "zone_seen_"
    fun seenKey(biome: String) = SEEN_PREFIX + biome

    /** Lokace zóny v pořadí kreslení. */
    val LOCATIONS = listOf("TOWN", "MEADOW", "FOREST", "HIDDEN_GROVE", "MOUNTAINS", "CAVE_MAZE", "MINES", "CAVE_OPEN", "SKY_PASS",
        "ASH_PLAIN", "QUIET_ORCHARD", "ECHO_CANYON", "OZVENA", "MISTY_LAKE", "SAND_TOMB", "SWAMP",
        "ROOT_CAMP", "ROOT_WATCH", "ROOT_SIGNAL", "ROOT_BRIDGE", "ROOT_SLOPECAMP", "ROOT_NAMELESS", "ROOT_TEMPLE", "ROOT_FOREST", "ROOT_THRESHOLD", "ROOT_TRUNK", "ROOT_HEART")

    /** Tajné lokace – na mapě jen, když v nich hráč stojí. */
    val SECRET = setOf("HIDDEN_GROVE")

    val NAMES = mapOf(
        "TOWN" to "Město", "MEADOW" to "Louka", "FOREST" to "Hvozd", "HIDDEN_GROVE" to "Zapomenutý háj",
        "MOUNTAINS" to "Hory", "CAVE_MAZE" to "Starý důl", "MINES" to "Doly", "CAVE_OPEN" to "Mechová jeskyně",
        "SKY_PASS" to "Nebeský průsmyk",
        "ASH_PLAIN" to "Popelavá pláň", "QUIET_ORCHARD" to "Ztichlý sad", "ECHO_CANYON" to "Ozvěnový kaňon",
        "OZVENA" to "Ozvěna", "MISTY_LAKE" to "Mlžné jezero", "SAND_TOMB" to "Písečná hrobka", "SWAMP" to "Bludná bažina",
        "ROOT_CAMP" to "Stanice 8", "ROOT_WATCH" to "Pozorovatelna B", "ROOT_SIGNAL" to "Signální útes",
        "ROOT_BRIDGE" to "Kořenový most", "ROOT_SLOPECAMP" to "Tábor na svahu", "ROOT_NAMELESS" to "Svah bezejmenných",
        "ROOT_TEMPLE" to "Chrám Lumenců", "ROOT_FOREST" to "Les pod korunou", "ROOT_THRESHOLD" to "Práh", "ROOT_TRUNK" to "Kmen", "ROOT_HEART" to "Střed kořenů"
    )

    /** Lokace, kam se chodí přes hory – teleport je hlídá stejný krokový zámek jako vstup do hor. */
    val BEHIND_MOUNTAINS = setOf("MOUNTAINS", "CAVE_MAZE", "MINES", "CAVE_OPEN", "SKY_PASS") + ZONE2 + ZONE3

    /** Uzel, kam teleport postaví hráče (u lokací z CaveMap jejich východ). */
    val ARRIVAL = mapOf(
        "TOWN" to "spawn", "MEADOW" to "rozcesti", "MOUNTAINS" to "rozcesti_hory",
        "FOREST" to "vstup_z_louky", "CAVE_MAZE" to "vychod_dolu", "CAVE_OPEN" to "vychod_jeskyne",
        "MINES" to "zpet_do_stoly", "SKY_PASS" to "vstup_ze_svatyne", "HIDDEN_GROVE" to "vstup_z_hvozdu",
        "ASH_PLAIN" to cz.uhk.macroflow.pokemon.cave.AshPlain.ENTRY_NODE,
        "QUIET_ORCHARD" to cz.uhk.macroflow.pokemon.cave.QuietOrchard.ENTRY_NODE,
        "ECHO_CANYON" to cz.uhk.macroflow.pokemon.cave.EchoCanyon.ENTRY_NODE,
        "OZVENA" to cz.uhk.macroflow.pokemon.cave.OzvenaCity.ENTRY_NODE,
        "MISTY_LAKE" to cz.uhk.macroflow.pokemon.cave.MistyLake.ENTRY_NODE,
        "SAND_TOMB" to cz.uhk.macroflow.pokemon.cave.SandTomb.ENTRY_NODE,
        "SWAMP" to cz.uhk.macroflow.pokemon.cave.Swamp.ENTRY_NODE,
        "ROOT_CAMP" to cz.uhk.macroflow.pokemon.cave.RootCamp.CAGE_NODE,
        "ROOT_WATCH" to cz.uhk.macroflow.pokemon.cave.RootWatch.ENTRY_NODE,
        "ROOT_SIGNAL" to cz.uhk.macroflow.pokemon.cave.RootSignal.ENTRY_NODE,
        "ROOT_BRIDGE" to cz.uhk.macroflow.pokemon.cave.RootBridge.ENTRY_NODE,
        "ROOT_SLOPECAMP" to cz.uhk.macroflow.pokemon.cave.RootSlopeCamp.ENTRY_NODE,
        "ROOT_NAMELESS" to cz.uhk.macroflow.pokemon.cave.RootNameless.ENTRY_NODE,
        "ROOT_TEMPLE" to cz.uhk.macroflow.pokemon.cave.RootTemple.ENTRY_NODE,
        "ROOT_FOREST" to cz.uhk.macroflow.pokemon.cave.RootForest.ENTRY_NODE,
        "ROOT_THRESHOLD" to cz.uhk.macroflow.pokemon.cave.RootThreshold.ENTRY_NODE,
        "ROOT_TRUNK" to cz.uhk.macroflow.pokemon.cave.RootTrunk.ENTRY_NODE,
        "ROOT_HEART" to cz.uhk.macroflow.pokemon.cave.RootHeart.ENTRY_NODE
    )

    enum class Shown {
        /** Nekreslí se vůbec (tajná lokace, ve které hráč nestojí). */
        HIDDEN,
        /** Neobjevená – jen obrys v mlze a „???“. */
        FOG,
        /** Objevená. */
        KNOWN,
        /** Tady hráč právě stojí. */
        HERE
    }

    fun shown(biome: String, current: String, seen: Set<String>): Shown = when {
        biome == current -> Shown.HERE
        biome in SECRET -> Shown.HIDDEN
        biome in seen -> Shown.KNOWN
        else -> Shown.FOG
    }

    /** Spoj se kreslí, když jsou vidět oba konce (tajný spoj jen s tajnou lokací na mapě). */
    fun linkShown(a: String, b: String, current: String, seen: Set<String>): Boolean =
        shown(a, current, seen) != Shown.HIDDEN && shown(b, current, seen) != Shown.HIDDEN

    /** Proč se sem teleportovat nejde (null = jde). */
    sealed class Block {
        object Here : Block()
        object Unknown : Block()
        object Secret : Block()
        /** Chybí denní kroky pro cestu přes hory. */
        data class Steps(val missing: Int) : Block()
        /** Hvozd pustí dál až po splněných úkolech. */
        data class Forest(val done: Int, val need: Int) : Block()
        /** Na placený teleport nestačí energie (docs/adr/0065). */
        data class Energy(val need: Int, val have: Int) : Block()
    }

    // ── Teleport a energie (docs/adr/0065) ─────────────────────────────────

    /** Teleportů za den zdarma; další stojí jako cesta pěšky. */
    const val FREE_TELEPORTS = 10
    /** Cena jednoho přechodu mezi lokacemi (Stamina.Action.TRANSITION). */
    const val HOP_COST = 3

    /** Spoje lokací – stejné jako „links“ v assets/zone/zone1.json (hlídá test). */
    val LINKS = listOf(
        "TOWN" to "MEADOW", "MEADOW" to "FOREST", "MEADOW" to "MOUNTAINS", "MOUNTAINS" to "SKY_PASS",
        "MOUNTAINS" to "CAVE_OPEN", "MOUNTAINS" to "CAVE_MAZE", "CAVE_MAZE" to "MINES", "FOREST" to "HIDDEN_GROVE",
        // Zóna 2 (zone2.json má jen spoje uvnitř zóny; průchod Branou světů je přechod mezi zónami)
        "SKY_PASS" to "ASH_PLAIN", "ASH_PLAIN" to "QUIET_ORCHARD", "ASH_PLAIN" to "ECHO_CANYON", "ASH_PLAIN" to "OZVENA", "OZVENA" to "MISTY_LAKE", "MISTY_LAKE" to "SWAMP", "ECHO_CANYON" to "SAND_TOMB",
        // Zóna 3 (Hlubina): sjezd výtahem z Věže je přechod mezi zónami, spoje jen uvnitř zóny
        "ROOT_CAMP" to "ROOT_WATCH", "ROOT_WATCH" to "ROOT_SIGNAL", "ROOT_SIGNAL" to "ROOT_BRIDGE",
        "ROOT_WATCH" to "ROOT_SLOPECAMP", "ROOT_SLOPECAMP" to "ROOT_NAMELESS", "ROOT_NAMELESS" to "ROOT_TEMPLE", "ROOT_NAMELESS" to "ROOT_FOREST", "ROOT_FOREST" to "ROOT_THRESHOLD", "ROOT_THRESHOLD" to "ROOT_TRUNK", "ROOT_TRUNK" to "ROOT_HEART"
    )

    /** Počet přechodů po nejkratší cestě (BFS); null = nespojeno. */
    fun hops(from: String, to: String): Int? {
        if (from == to) return 0
        val next = LINKS.flatMap { (a, b) -> listOf(a to b, b to a) }.groupBy({ it.first }, { it.second })
        val dist = mutableMapOf(from to 0)
        val queue = ArrayDeque(listOf(from))
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (n in next[cur].orEmpty()) if (n !in dist) {
                dist[n] = dist.getValue(cur) + 1
                if (n == to) return dist[n]
                queue.addLast(n)
            }
        }
        return null
    }

    /** Cena teleportu: prvních [FREE_TELEPORTS] za den zdarma, pak [HOP_COST] za každý přechod cesty. */
    fun teleportCost(from: String, to: String, usedToday: Int): Int =
        if (usedToday < FREE_TELEPORTS) 0 else (hops(from, to) ?: 1) * HOP_COST

    /**
     * [missingMountainSteps] = kolik kroků dnes chybí do zámku hor (0 = otevřeno),
     * [forestDone] / [forestNeed] = splněné úkoly pro vstup do Hvozdu.
     */
    fun teleportBlock(
        target: String, current: String, seen: Set<String>,
        missingMountainSteps: Int, forestDone: Int, forestNeed: Int,
        usedToday: Int = 0, energy: Int = Int.MAX_VALUE
    ): Block? = when {
        target == current -> Block.Here
        target in SECRET -> Block.Secret
        target !in seen -> Block.Unknown
        target in BEHIND_MOUNTAINS && missingMountainSteps > 0 -> Block.Steps(missingMountainSteps)
        target == "FOREST" && forestDone < forestNeed -> Block.Forest(forestDone, forestNeed)
        teleportCost(current, target, usedToday) > energy -> Block.Energy(teleportCost(current, target, usedToday), energy)
        else -> null
    }

    /**
     * Objevené lokace u starších uložených her (před touto mapou se návštěvy nezapisovaly):
     * odvozeno z příběhových příznaků a z lokací, jejichž quest už běží ([questBiomes]).
     */
    fun inferSeen(flags: Set<String>, questBiomes: Set<String>): Set<String> {
        val s = HashSet<String>()
        s += "TOWN"
        flags.filter { it.startsWith(SEEN_PREFIX) }.forEach { s += it.removePrefix(SEEN_PREFIX) }
        s += questBiomes.filter { it in LOCATIONS }
        fun any(vararg k: String) = k.any { it in flags }
        if (any("boss_defeated_BLUE", "crystal_BLUE")) s += "CAVE_OPEN"
        if (any("boss_defeated_RED", "crystal_RED", "mines_visited")) s += "CAVE_MAZE"
        if (any("mines_visited")) s += "MINES"
        if (any("sky_pass_visited")) s += "SKY_PASS"
        if (any("forest_rot_defeated", "grove_found")) s += "FOREST"
        if (any("grove_found")) s += "HIDDEN_GROVE"
        if (any("ash_plain_visited", "quiet_orchard_visited", "echo_canyon_visited")) s += "ASH_PLAIN"
        if (any("quiet_orchard_visited")) s += "QUIET_ORCHARD"
        if (any("echo_canyon_visited", "sand_tomb_visited")) s += "ECHO_CANYON"
        if (any("sand_tomb_visited")) { s += "SAND_TOMB"; s += "ASH_PLAIN" }
        if (any("ozvena_visited", "misty_lake_visited")) { s += "OZVENA"; s += "ASH_PLAIN" }
        if (any("misty_lake_visited", "swamp_visited")) s += "MISTY_LAKE"
        if (any("swamp_visited")) { s += "SWAMP"; s += "OZVENA"; s += "ASH_PLAIN" }
        if ("ASH_PLAIN" in s) s += "SKY_PASS"
        // zóna 3: příznaky návštěvy lokací Hlubiny
        mapOf(cz.uhk.macroflow.pokemon.cave.RootCamp.VISITED_KEY to "ROOT_CAMP", cz.uhk.macroflow.pokemon.cave.RootWatch.VISITED_KEY to "ROOT_WATCH",
            cz.uhk.macroflow.pokemon.cave.RootSignal.VISITED_KEY to "ROOT_SIGNAL", cz.uhk.macroflow.pokemon.cave.RootBridge.VISITED_KEY to "ROOT_BRIDGE",
            cz.uhk.macroflow.pokemon.cave.RootSlopeCamp.VISITED_KEY to "ROOT_SLOPECAMP", cz.uhk.macroflow.pokemon.cave.RootNameless.VISITED_KEY to "ROOT_NAMELESS",
            cz.uhk.macroflow.pokemon.cave.RootTemple.VISITED_KEY to "ROOT_TEMPLE",
            cz.uhk.macroflow.pokemon.cave.RootForest.VISITED_KEY to "ROOT_FOREST",
            cz.uhk.macroflow.pokemon.cave.RootThreshold.VISITED_KEY to "ROOT_THRESHOLD",
            cz.uhk.macroflow.pokemon.cave.RootTrunk.VISITED_KEY to "ROOT_TRUNK",
            cz.uhk.macroflow.pokemon.cave.RootHeart.VISITED_KEY to "ROOT_HEART")
            .forEach { (k, b) -> if (k in flags) s += b }
        // kdo byl za horami, prošel horami i loukou; kdo byl v Hvozdu, prošel loukou
        if (s.any { it in BEHIND_MOUNTAINS }) s += "MOUNTAINS"
        if ("MOUNTAINS" in s || "FOREST" in s) s += "MEADOW"
        return s
    }
}
