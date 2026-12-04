package cz.uhk.macroflow.pokemon

/**
 * Pravidla přístupu do biomů. Záměrně bez závislosti na Androidu (unit testy).
 *
 * Hory: uživatel musí **ten den** ujít daný počet kroků. Kroky se nulují o půlnoci
 * (StepsEntity je po dnech), takže zámek se každý den zavírá znovu. Kdo už v horách je,
 * toho nevyhazujeme – kontroluje se jen při vstupu.
 */
object BiomeAccess {

    const val MOUNTAINS_DAILY_STEPS = 5000

    /**
     * Krokový zámek Hor (a lokací za nimi). Pro testery je vypnutý – do Hor se dá z Louky jít hned.
     * Zapnout zpátky = true (pravidla níž zůstávají a jsou pokrytá testy).
     */
    const val STEP_LOCK_ENABLED = false

    private val requiredDailySteps: Map<BiomeType, Int> = mapOf(
        BiomeType.MOUNTAINS to MOUNTAINS_DAILY_STEPS
    )

    fun requiredSteps(biome: BiomeType, locked: Boolean = STEP_LOCK_ENABLED): Int = if (locked) requiredDailySteps[biome] ?: 0 else 0

    fun canEnter(biome: BiomeType, stepsToday: Int, locked: Boolean = STEP_LOCK_ENABLED): Boolean = stepsToday >= requiredSteps(biome, locked)

    fun missingSteps(biome: BiomeType, stepsToday: Int, locked: Boolean = STEP_LOCK_ENABLED): Int =
        (requiredSteps(biome, locked) - stepsToday).coerceAtLeast(0)
}

/**
 * Biom pro questy: výhry v jeskyních se počítají do horských questů apod. Divoké Makromony
 * má každá lokace s vlastní sestavou svoje (SpawnManager.spawnBiome, docs/adr/0127);
 * tento rodič se použije jen u lokací bez sestavy (Nebeský průsmyk, Zapomenutý háj).
 */
val BiomeType.wildBiome: BiomeType
    get() = when (this) {
        BiomeType.CAVE_OPEN, BiomeType.CAVE_MAZE, BiomeType.MINES -> BiomeType.MOUNTAINS
        BiomeType.FOREST, BiomeType.HIDDEN_GROVE -> BiomeType.MEADOW
        BiomeType.SKY_PASS -> BiomeType.MOUNTAINS
        // jen pro questy – Makromony má každá z těchto lokací vlastní (SpawnManager.spawnBiome, docs/adr/0127)
        BiomeType.ASH_PLAIN, BiomeType.ECHO_CANYON, BiomeType.SAND_TOMB, BiomeType.ANCIENT_JUNGLE, BiomeType.SWAMP, BiomeType.ORE_SHAFT -> BiomeType.MOUNTAINS
        BiomeType.QUIET_ORCHARD -> BiomeType.MEADOW
        else -> this
    }
