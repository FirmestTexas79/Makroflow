package cz.uhk.macroflow.pokemon

import androidx.room.*

/**
 * XP systém pro Makromony na liště.
 *
 * XP zdroje (denně, každý jen 1× za den):
 *   +10 XP — splněné makro cíle (protein + sacharidy + tuky >= 90%)
 *   +8  XP — denní zápis / check-in
 *   +6  XP — splněný vodní cíl
 *   +5  XP — zalogováno alespoň 3 jídla
 *   +4  XP — zalogován trénink (PlanFragment)
 *   +2  XP — otevření aplikace (každý den)
 *   +6  XP — splněný denní krokový cíl
 *
 * Level thresholdy (kumulativní XP):
 *   Lv1  →    0 XP
 *   Lv2  →   50 XP
 *   Lv3  →  150 XP
 *   Lv4  →  300 XP
 *   Lv5  →  500 XP
 *   Lv6  →  800 XP
 *   Lv7  → 1200 XP
 *   Lv8  → 1800 XP
 *   Lv9  → 2500 XP
 *   Lv10 → 3500 XP
 */
@Entity(tableName = "pokemon_xp")  // název tabulky zachován pro zpětnou kompatibilitu DB
data class MakromonXpEntity(
    @PrimaryKey val makromonId: String,     // Např. "012" (Spirra)
    val totalXp: Int = 0,
    val lastDailyRewardDate: String = ""    // "yyyy-MM-dd" – zabraňuje více odměnám za den
)

@Dao
interface MakromonXpDao {

    @Query("SELECT * FROM pokemon_xp WHERE makromonId = :makromonId LIMIT 1")
    fun getXp(makromonId: String): MakromonXpEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun setXp(entity: MakromonXpEntity)

    @Transaction
    fun addXp(makromonId: String, amount: Int) {
        val current = getXp(makromonId) ?: MakromonXpEntity(makromonId)
        setXp(current.copy(totalXp = current.totalXp + amount))
    }

    @Query("DELETE FROM pokemon_xp WHERE makromonId = :makromonId")
    fun deleteXp(makromonId: String)
}

/** Pomocný objekt pro výpočty levelu z XP – název zachován kvůli referencím v jiných souborech */
object PokemonLevelCalc {

    /** Strop 80 (docs/adr/0176); dřív 50 (docs/adr/0135). Prvních 50 levelů má stejné prahy jako dřív. */
    const val MAX_LEVEL = 80

    /**
     * Kumulativní XP pro level 1, 2, 3 … Do levelu 10 původní křivka; do 30 přidává o 200 víc
     * než předchozí krok (docs/adr/0029), nad 30 už jen o 100 – endgame nemá být nekonečný grind (i nad 50, docs/adr/0176).
     */
    private val THRESHOLDS: List<Int> = run {
        val t = mutableListOf(0, 50, 150, 300, 500, 800, 1200, 1800, 2500, 3500)
        var step = 1000
        while (t.size < MAX_LEVEL) { step += if (t.size < 30) 200 else 100; t += t.last() + step }
        t
    }

    fun levelFromXp(xp: Int): Int {
        var level = 1
        for ((i, threshold) in THRESHOLDS.withIndex()) {
            if (xp >= threshold) level = i + 1
        }
        return level.coerceIn(1, THRESHOLDS.size)
    }

    /** XP na začátku levelu (chycený Makromon levelu 7 začíná s touto hodnotou). */
    fun xpForLevel(level: Int): Int = THRESHOLDS[(level.coerceIn(1, THRESHOLDS.size)) - 1]

    /**
     * Přičte XP a vrátí (nové XP, nový level). Level nikdy neklesne – starší chycení Makromoni
     * mají level z divočiny, ale XP 0; dřív je první odměna shodila na level 1–2.
     */
    fun gain(level: Int, xp: Int, amount: Int): Pair<Int, Int> {
        val base = maxOf(xp, xpForLevel(level))
        val newXp = base + amount
        return newXp to maxOf(level, levelFromXp(newXp))
    }

    fun xpForNextLevel(currentXp: Int): Int {
        val currentLevel = levelFromXp(currentXp)
        if (currentLevel >= THRESHOLDS.size) return 0
        return THRESHOLDS[currentLevel] - currentXp
    }

    fun progressToNextLevel(currentXp: Int): Float {
        val currentLevel = levelFromXp(currentXp)
        if (currentLevel >= THRESHOLDS.size) return 1f
        val levelStart = THRESHOLDS[currentLevel - 1]
        val levelEnd   = THRESHOLDS[currentLevel]
        return ((currentXp - levelStart).toFloat() / (levelEnd - levelStart).toFloat()).coerceIn(0f, 1f)
    }
}

/**
 * Zkušenosti za souboj (docs/adr/0176): silnější druh a vyšší level = víc XP. Výnos druhu = součet základních
 * statistik / 4, krát level soupeře / 5, krát poměr levelů (soupeř nad tebou dá víc, slabší míň), trenér ×1,5,
 * vzácnost ×1–3. Chycení dá polovinu.
 */
object BattleXp {
    fun yieldOf(speciesId: String): Int = (cz.uhk.macroflow.pokemon.species.SpeciesRegistry.byId(speciesId)?.statTotal ?: 240) / 4

    fun rarityMult(r: Rarity): Double = when (r) {
        Rarity.COMMON -> 1.0; Rarity.RARE -> 1.2; Rarity.EPIC -> 1.5; Rarity.LEGENDARY -> 2.0; Rarity.MYTHIC -> 3.0
    }

    /** Poměr levelů: stejný level = 1, soupeř o 10 výš na levelu 20 ≈ 1,4, o 10 níž ≈ 0,6. */
    fun gap(enemyLevel: Int, myLevel: Int): Double =
        Math.pow((2.0 * enemyLevel + 10) / (enemyLevel + myLevel + 10.0), 2.5)

    fun forWin(speciesId: String, enemyLevel: Int, myLevel: Int, trainer: Boolean = false, rarity: Rarity = Rarity.COMMON): Int =
        maxOf(1, Math.round(yieldOf(speciesId) * enemyLevel / 5.0 * gap(enemyLevel, myLevel) *
            (if (trainer) 1.5 else 1.0) * rarityMult(rarity)).toInt())

    fun forCatch(speciesId: String, enemyLevel: Int, myLevel: Int, rarity: Rarity): Int = maxOf(1, forWin(speciesId, enemyLevel, myLevel, rarity = rarity) / 2)
}

/** XP odměny za splněné cíle */
object XpRewards {
    const val DAILY_OPEN      = 2   // otevření aplikace každý den
    const val LOGGED_FOOD     = 5   // zalogováno alespoň 3 jídla
    const val WATER_GOAL      = 6   // splněný vodní cíl
    const val TRAINING_LOGGED = 4   // zalogován trénink
    const val CHECK_IN        = 8   // denní check-in rituál
    const val MACROS_HIT      = 10  // splněna všechna makra (>= 90 %)
    const val STEPS_GOAL      = 6   // splněný denní krokový cíl
}