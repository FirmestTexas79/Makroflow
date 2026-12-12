package cz.uhk.macroflow.pokemon

// 📋 1. Třída pro jeden záznam učení útoku
data class LearnableMove(
    val level: Int,
    val move: Move
)

// 📋 2. Třída pro růstovou křivku konkrétního Makromona
data class MakromonGrowthProfile(
    val makrodexId: String,
    /** Vyplňuje getProfile z registru druhů – v GROWTH_DATABASE se nezadává. */
    val evolutionLevel: Int = 0,
    val evolutionToId: String = "",
    val movesLearnedAt: List<LearnableMove> = emptyList()
)

// 🧠 3. Růstové křivky – roadmapa útoků je v species/Learnsets.kt (docs/adr/0176)
object MakromonGrowthManager {

    /** Růstová křivka druhu; vývoj (level, na koho) se bere z registru species/Species.kt (docs/adr/0067). */
    fun getProfile(makrodexId: String): MakromonGrowthProfile? {
        val species = cz.uhk.macroflow.pokemon.species.SpeciesRegistry.byId(makrodexId) ?: return null
        return MakromonGrowthProfile(
            makrodexId = makrodexId,
            evolutionLevel = species.evolves?.level ?: 0,
            evolutionToId = species.evolves?.to ?: "",
            movesLearnedAt = cz.uhk.macroflow.pokemon.species.Learnsets.of(makrodexId).mapNotNull { e ->
                Moves.find(e.move)?.let { LearnableMove(e.level, it) }
            }
        )
    }

    /** Útok, který se druh učí právě na [level] (při vývoji se nabídne); jinak null. */
    fun getNewMoveForLevel(makrodexId: String, level: Int): Move? =
        getProfile(makrodexId)?.movesLearnedAt?.firstOrNull { it.level == level }?.move
}
