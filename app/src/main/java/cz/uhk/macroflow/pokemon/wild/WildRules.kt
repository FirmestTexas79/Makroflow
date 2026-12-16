package cz.uhk.macroflow.pokemon.wild

import cz.uhk.macroflow.pokemon.BattleFactory
import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.Makromon
import cz.uhk.macroflow.pokemon.Move
import kotlin.random.Random

/**
 * Pravidla divokých Makromonů (docs/adr/0029), bez Androidu – pokryto testy:
 * level podle lokality, náhodná sada útoků z poolu druhu a odměna za výhru.
 */
object WildLevels {

    /** Level → váha. Město a louka 2–3, občas 4; Hvozd 3–6; Hory 4–8; jeskyně 6–12. */
    fun weights(biome: BiomeType): Map<Int, Int> = when (biome) {
        BiomeType.TOWN, BiomeType.MEADOW, BiomeType.LAKE, BiomeType.WATER -> mapOf(2 to 45, 3 to 45, 4 to 10)
        BiomeType.FOREST, BiomeType.HIDDEN_GROVE -> (3..6).associateWith { 1 }
        BiomeType.MOUNTAINS, BiomeType.SKY_PASS, BiomeType.SMITHY -> (4..8).associateWith { 1 }
        BiomeType.CAVE_OPEN, BiomeType.CAVE_MAZE -> (6..12).associateWith { 1 }
        // Doly jsou hlouběji než jeskyně (docs/adr/0049)
        BiomeType.MINES -> (8..14).associateWith { 1 }
        BiomeType.ASH_PLAIN, BiomeType.QUIET_ORCHARD -> (12..18).associateWith { 1 }
        BiomeType.ECHO_CANYON, BiomeType.MISTY_LAKE, BiomeType.SAND_TOMB, BiomeType.ANCIENT_JUNGLE, BiomeType.SWAMP, BiomeType.ORE_SHAFT -> (14..20).associateWith { 1 }
        // Zóna 3 – Hlubina (docs/adr/0106); o 4 levely níž, ať skok z regionu 2 (max 20) není zeď (docs/adr/0135)
        BiomeType.ROOT_WATCH, BiomeType.ROOT_QUARRY -> (24..28).associateWith { 1 }
        BiomeType.ROOT_SLOPECAMP, BiomeType.ROOT_SIGNAL -> (26..30).associateWith { 1 }
        BiomeType.ROOT_BRIDGE, BiomeType.ROOT_NAMELESS -> (28..32).associateWith { 1 }
        BiomeType.ROOT_TEMPLE, BiomeType.ROOT_FOREST, BiomeType.ROOT_THRESHOLD, BiomeType.ROOT_TRUNK, BiomeType.ROOT_HEART -> (30..35).associateWith { 1 }
        BiomeType.TOWER_PLAIN, BiomeType.TOWER_FOREST, BiomeType.TOWER_ROCK, BiomeType.TOWER_CAVE, BiomeType.TOWER_WATER, BiomeType.TOWER_DORM, BiomeType.TOWER_ICE, BiomeType.TOWER_FIRE, BiomeType.TOWER_FAIRY, BiomeType.TOWER_POISON -> (14..20).associateWith { 1 }               // Věž: patra s divokými Makromony
        BiomeType.MEMORY_CRYPT, BiomeType.HOME, BiomeType.OZVENA, BiomeType.ARENA_HALL, BiomeType.ALCH_TOWER, BiomeType.TAVERN, BiomeType.TOWER_LOBBY, BiomeType.TOWER_ARCHIVE, BiomeType.TOWER_MEASURE, BiomeType.TOWER_OFFICE, BiomeType.TOWER_HIDEOUT, BiomeType.TOWER_ABYSS, BiomeType.ROOT_CAMP -> (12..18).associateWith { 1 }   // ve městě divocí nejsou
    }

    fun range(biome: BiomeType): IntRange = weights(biome).keys.let { it.min()..it.max() }

    /** Od tohoto levelu divocí Makromoni „dospívají“ (docs/adr/0135) – v regionu 1 se nic nemění. */
    const val MATURE_FROM = 15
    /** Kolik levelů nad levelem vývoje druh ještě vydrží nevyvinutý. */
    const val MATURE_MARGIN = 5

    /**
     * Druh divokého Makromona po „dospění“: když je level aspoň [MATURE_MARGIN] nad levelem vývoje, objeví se
     * už vyvinutý (Flori lv 35 v Hlubině je Florindra, ne jelínek). Jen vývoj levelem, ne výměnou.
     */
    fun mature(id: String, level: Int): String {
        if (level < MATURE_FROM) return id
        var cur = id
        repeat(4) {
            val evo = cz.uhk.macroflow.pokemon.species.SpeciesRegistry.byId(cur)?.evolves ?: return cur
            if (level < evo.level + MATURE_MARGIN || cz.uhk.macroflow.pokemon.species.SpeciesRegistry.byId(evo.to) == null) return cur
            cur = evo.to
        }
        return cur
    }

    fun roll(biome: BiomeType, rnd: Random = Random.Default): Int {
        val w = weights(biome)
        var pick = rnd.nextInt(w.values.sum())
        for ((level, weight) in w.toSortedMap()) {
            if (pick < weight) return level
            pick -= weight
        }
        return w.keys.max()
    }
}

/** Všechny útoky podle jména (sada útoků chyceného Makromona se ukládá jako jména) – katalog Moves.kt. */
object MoveDex {
    val byName: Map<String, Move> by lazy { cz.uhk.macroflow.pokemon.Moves.all.associateBy { it.name } }

    fun get(name: String): Move? = cz.uhk.macroflow.pokemon.Moves.find(name)
}

object SpeciesIds {
    /** Všechny druhy, které se dají mít (z registru species/Species.kt). */
    val ALL: List<String> get() = cz.uhk.macroflow.pokemon.species.SpeciesRegistry.PLAYABLE.map { it.id }
}

/**
 * Pool útoků druhu a náhodná sada pro divokého Makromona (docs/adr/0176):
 *  - útoky z roadmapy druhu i jeho předchozích vývojových stupňů do aktuálního levelu ([cz.uhk.macroflow.pokemon.species.Learnsets]),
 *  - první startovní útok je podpisový – v sadě divokého je vždy, aby Makromon zůstal „svým“.
 */
object MovePool {

    const val MAX_MOVES = 4

    /** Druhy, ze kterých se [id] vyvinul (Ignaroc → Ignar). */
    fun ancestors(id: String): List<String> {
        val out = mutableListOf<String>()
        var cur = id
        repeat(5) {
            val parent = cz.uhk.macroflow.pokemon.species.SpeciesRegistry.ALL.firstOrNull { it.evolves?.to == cur }?.id ?: return out
            out += parent; cur = parent
        }
        return out
    }

    /** Roadmapa druhu včetně předchůdců: (level, útok), bez duplicit (platí nejnižší level). */
    fun roadmap(id: String): List<cz.uhk.macroflow.pokemon.species.Learnsets.Entry> =
        (listOf(id) + ancestors(id)).flatMap { cz.uhk.macroflow.pokemon.species.Learnsets.of(it) }
            .sortedBy { it.level }.distinctBy { it.move }

    /** Útoky, které druh na daném levelu může umět (v pořadí, jak se je učí). */
    fun pool(id: String, level: Int): List<Move> {
        val learned = roadmap(id).filter { it.level <= level }.mapNotNull { cz.uhk.macroflow.pokemon.Moves.find(it.move) }
        return learned.ifEmpty { BattleFactory.createById(id).moves }
    }

    /** Útoky, které se druh naučí přesně mezi levely (od, do] – při povýšení. */
    fun newBetween(id: String, from: Int, to: Int): List<String> =
        roadmap(id).filter { it.level in (from + 1)..to }.map { it.move }

    /**
     * Náhodná sada až 4 útoků: podpisový útok druhu + aspoň jeden útočný (se zraněním),
     * zbytek náhodně, novější (výše učené) útoky mají větší šanci.
     */
    fun wildMoveset(id: String, level: Int, rnd: Random = Random.Default): List<Move> {
        val pool = pool(id, level)
        if (pool.size <= MAX_MOVES) return pool
        val signature = BattleFactory.createById(id).moves.firstOrNull()?.let { s -> pool.firstOrNull { it.name == s.name } }
        val chosen = mutableListOf<Move>()
        signature?.let { chosen += it }
        // nejsilnější útok do levelu má divoký skoro vždy – ať je souboj férový
        pool.filter { it.power > 0 && it !in chosen }.maxByOrNull { it.power * it.accuracy }?.let { chosen += it }
        val rest = pool.filter { c -> chosen.none { it.name == c.name } }.toMutableList()
        while (chosen.size < MAX_MOVES && rest.isNotEmpty()) {
            // váha podle pořadí v poolu – učené (pozdější) útoky jsou na konci
            val weights = rest.indices.map { it + 2 }
            var pick = rnd.nextInt(weights.sum())
            var idx = 0
            while (pick >= weights[idx]) { pick -= weights[idx]; idx++ }
            chosen += rest.removeAt(idx)
        }
        return chosen
    }

    /** Útoky chyceného Makromona z uložených jmen; prázdné / neznámé → základní útoky druhu. */
    fun resolve(moveListStr: String, fallback: List<Move>): List<Move> {
        val names = moveListStr.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val moves = names.mapNotNull { MoveDex.get(it) }.distinctBy { it.name }.take(MAX_MOVES)
        return moves.ifEmpty { fallback }
    }

    fun namesOf(moves: List<Move>): String = moves.joinToString(",") { it.name }
}

/** Odměny za souboj. */
object BattleRewards {
    const val MIN_COINS = 1
    const val MAX_COINS = 5

    /** Makro penízky za poraženého divokého Makromona: 1–5. */
    fun coinsForWin(rnd: Random = Random.Default): Int = rnd.nextInt(MIN_COINS, MAX_COINS + 1)
}
