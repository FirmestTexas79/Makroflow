package cz.uhk.macroflow.pokemon.party

import kotlin.random.Random

/**
 * Týdenní truhla (docs/adr/0173): garantované předměty s rozsahem podle ranku + jeden kaskádový hod.
 *
 * Kaskáda: hodí se k100 na legendární; když nepadne, hodí se znovu na epický, pak vzácný, neobvyklý
 * a nakonec běžný – ten je jistý, slot nikdy nezůstane prázdný. Rank zlepšuje šance, ne počet hodů.
 * Pojistka (pity) záměrně není: legendární kosmetika má zůstat opravdu vzácná.
 */
object Chest {

    enum class Tier(val label: String, val color: Int) {
        LEGENDARY("Legendární", 0xFFF2A93B.toInt()), EPIC("Epický", 0xFFB46CE0.toInt()),
        RARE("Vzácný", 0xFF4FA3E8.toInt()), UNCOMMON("Neobvyklý", 0xFF6EC25A.toInt()), COMMON("Běžný", 0xFFD8D2B0.toInt())
    }

    /** Šance v % pro hod na daný stupeň (podmíněně – až když vyšší stupeň nepadl). COMMON je vždy 100. */
    val CHANCES: Map<PartyRank, Map<Tier, Int>> = mapOf(
        PartyRank.BRONZE to mapOf(Tier.LEGENDARY to 1, Tier.EPIC to 4, Tier.RARE to 12, Tier.UNCOMMON to 25),
        PartyRank.SILVER to mapOf(Tier.LEGENDARY to 2, Tier.EPIC to 7, Tier.RARE to 18, Tier.UNCOMMON to 30),
        PartyRank.GOLD to mapOf(Tier.LEGENDARY to 4, Tier.EPIC to 10, Tier.RARE to 25, Tier.UNCOMMON to 35)
    )

    data class Line(val itemId: String, val amount: Int)
    /** [bonus] = klobouk bosse z raidové truhly (docs/adr/0179). */
    data class Loot(val guaranteed: List<Line>, val tier: Tier, val roll: Line, val bonus: Line? = null)

    private data class Range(val itemId: String, val min: Int, val max: Int)

    /** Garantovaný obsah podle ranku (Makrobally, léčení stavů, nakopávače). */
    private val GUARANTEED: Map<PartyRank, List<Range>> = mapOf(
        PartyRank.BRONZE to listOf(Range("poke_ball", 5, 8), Range("great_ball", 1, 2), Range("item_multivitamin", 1, 1)),
        PartyRank.SILVER to listOf(Range("poke_ball", 6, 10), Range("great_ball", 3, 5), Range("ultra_ball", 1, 1),
            Range("item_multivitamin", 1, 2), Range("item_rare_protein_bar", 1, 1)),
        PartyRank.GOLD to listOf(Range("great_ball", 5, 8), Range("ultra_ball", 2, 4), Range("item_multivitamin", 2, 2),
            Range("item_rare_preworkout", 1, 1), Range(COINS, 40, 80))
    )

    /** Předměty kaskádového slotu (mimo legendární – ten je kosmetika). */
    private val ROLL: Map<Tier, List<Range>> = mapOf(
        Tier.EPIC to listOf(Range("item_rare_white_monster", 1, 1), Range("item_rare_golden_apple", 1, 2)),
        Tier.RARE to listOf(Range("item_rare_preworkout", 1, 2), Range("ultra_ball", 3, 5)),
        Tier.UNCOMMON to listOf(Range("great_ball", 3, 6), Range("item_rare_protein_bar", 1, 2)),
        Tier.COMMON to listOf(Range("poke_ball", 4, 8), Range("item_multivitamin", 1, 1), Range(COINS, 20, 40))
    )

    /** Pseudo-předmět: makro mince (připíšou se do peněženky, ne do batohu). */
    const val COINS = "coins"
    /** Legendární kosmetika, kterou už hráč má, se rozloží na mince. */
    const val DUPLICATE_COINS = 300

    fun rollTier(rank: PartyRank, rng: Random): Tier {
        val ch = CHANCES[rank] ?: return Tier.COMMON
        for (t in listOf(Tier.LEGENDARY, Tier.EPIC, Tier.RARE, Tier.UNCOMMON)) {
            if (rng.nextInt(1, 101) <= (ch[t] ?: 0)) return t
        }
        return Tier.COMMON
    }

    /** Pravděpodobnost stupně při kaskádě (pro zobrazení šancí v UI a pro testy). */
    fun probability(rank: PartyRank, tier: Tier): Double {
        val ch = CHANCES[rank] ?: return if (tier == Tier.COMMON) 1.0 else 0.0
        var rest = 1.0
        for (t in listOf(Tier.LEGENDARY, Tier.EPIC, Tier.RARE, Tier.UNCOMMON)) {
            val p = (ch[t] ?: 0) / 100.0
            if (t == tier) return rest * p
            rest *= 1 - p
        }
        return rest
    }

    /**
     * Otevře truhlu. [unownedCosmetics] = legendární kosmetika, kterou hráč ještě nemá; když je prázdná,
     * legendární hod se rozloží na [DUPLICATE_COINS] mincí.
     */
    fun open(rank: PartyRank, unownedCosmetics: List<String>, rng: Random = Random.Default): Loot? {
        val g = GUARANTEED[rank] ?: return null
        val guaranteed = g.map { Line(it.itemId, rng.nextInt(it.min, it.max + 1)) }
        val tier = rollTier(rank, rng)
        val roll = if (tier == Tier.LEGENDARY) {
            unownedCosmetics.randomOrNull(rng)?.let { Line(it, 1) } ?: Line(COINS, DUPLICATE_COINS)
        } else ROLL.getValue(tier).random(rng).let { Line(it.itemId, rng.nextInt(it.min, it.max + 1)) }
        return Loot(guaranteed, tier, roll)
    }
}
