package cz.uhk.macroflow.training.equipment

import cz.uhk.macroflow.data.WorkoutSetEntity

/**
 * Převod starých zápisů na celkovou váhu (docs/adr/0141). Do verze s DB 44 se u stroje na kotouče
 * s oběma stranami (Rig.MACHINE_BOTH) zapisovala váha na jednu stranu; teď celkem na obou stranách.
 *
 * Čistá funkce: vrací jen převedené řádky (vždy s totalWeight = true), takže druhé spuštění nic nezmění.
 * [rigOf] = náčiní cviku tak, jak ho uživatel měl zvolené (uložená volba, jinak výchozí).
 */
object MachineWeightUpgrade {

    fun convert(sets: List<WorkoutSetEntity>, rigOf: (String) -> Rig?): List<WorkoutSetEntity> {
        val rigs = HashMap<String, Rig?>()
        return sets.filter { !it.totalWeight }.map { s ->
            val rig = rigs.getOrPut(s.exerciseId) { rigOf(s.exerciseId) }
            if (rig == Rig.MACHINE_BOTH) s.copy(weightKg = s.weightKg * 2, totalWeight = true)
            else s.copy(totalWeight = true)
        }
    }
}
