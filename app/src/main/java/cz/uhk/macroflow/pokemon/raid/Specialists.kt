package cz.uhk.macroflow.pokemon.raid

import cz.uhk.macroflow.pokemon.BattleEngine
import cz.uhk.macroflow.pokemon.Makromon
import cz.uhk.macroflow.pokemon.MakromonType
import cz.uhk.macroflow.pokemon.species.SpeciesRegistry
import cz.uhk.macroflow.pokemon.trainer.TrainerMon
import cz.uhk.macroflow.pokemon.trainer.Trainers

/**
 * Vývojářský nástroj raidu (jen debug build): „Vyvolat trenéry“ – tři specialisté, každý s jedním Makromonem svého
 * typu, vybraní podle účinnosti proti bossovi týdne. Hodí se, když v partě zrovna nikdo jiný nehraje.
 */
object Specialists {
    private val NAMES = mapOf(
        MakromonType.FIRE to "Pyra", MakromonType.WATER to "Maren", MakromonType.GRASS to "Lia", MakromonType.ELECTRIC to "Volt",
        MakromonType.GHOST to "Mora", MakromonType.PSYCHIC to "Iris", MakromonType.DRAGON to "Drago", MakromonType.POISON to "Nox",
        MakromonType.FAIRY to "Fiala", MakromonType.GROUND to "Bryn", MakromonType.FLYING to "Aris", MakromonType.BUG to "Kix",
        MakromonType.NORMAL to "Norbert"
    )

    /** Nejsilnější (součet statistik) druh daného typu, strážci vynecháni. */
    private fun bestOf(t: MakromonType): String? = SpeciesRegistry.ALL
        .filter { it.guardianOf == null && it.create().speciesType == t }
        .maxByOrNull { it.stats.hp + it.stats.atk + it.stats.def + it.stats.spd }?.id

    /** Tři typy nejúčinnější proti bossovi (shoda = pořadí výčtu), každý s druhem; jméno trenéra → Makromon. */
    fun forBoss(boss: RaidBoss, level: Int): List<Pair<String, Makromon>> =
        MakromonType.entries
            .sortedByDescending { BattleEngine.getTypeEffectiveness(it, boss.type) }
            .mapNotNull { t -> bestOf(t)?.let { t to it } }
            .take(3)
            .map { (t, id) -> (NAMES[t] ?: "Trenér") to Trainers.toBattle(TrainerMon(id, level.coerceIn(5, 100))) }
}
