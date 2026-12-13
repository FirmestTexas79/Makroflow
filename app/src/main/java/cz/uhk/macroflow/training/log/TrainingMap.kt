package cz.uhk.macroflow.training.log

import cz.uhk.macroflow.training.body.Muscle
import cz.uhk.macroflow.training.exercises.ExerciseLibrary

/**
 * Tréninková mapa (docs/adr/0185): ze štítků sérií za posledních [WINDOW_DAYS] dní, kolikrát u které partie
 * zazněla bolest, technika, lehké a do selhání. Je to první krok samovylepšující smyčky – dnes z ní plyne
 * varování v tréninku a brzda progrese, příště může upravovat objem a výběr cviků.
 */
object TrainingMap {
    const val WINDOW_DAYS = 28
    /** Od kolika bolestí u partie za okno trénink varuje. */
    const val PAIN_WARN = 2

    /** Partie → štítek → počet sérií se štítkem (bere hlavní partie cviku). */
    fun of(sets: List<LoggedSet>, today: Int): Map<Muscle, Map<SetTag, Int>> {
        val out = HashMap<Muscle, HashMap<SetTag, Int>>()
        sets.filter { it.tags.isNotEmpty() && it.day in (today - WINDOW_DAYS) until today + 1 }.forEach { s ->
            val primary = ExerciseLibrary.byId(s.exerciseId)?.primary ?: return@forEach
            primary.forEach { m -> s.tags.forEach { t -> out.getOrPut(m) { HashMap() }.merge(t, 1, Int::plus) } }
        }
        return out
    }

    /** Partie, kde se opakuje bolest – od nejčastější. */
    fun painful(map: Map<Muscle, Map<SetTag, Int>>): List<Pair<Muscle, Int>> =
        map.mapNotNull { (m, c) -> (c[SetTag.PAIN] ?: 0).takeIf { it >= PAIN_WARN }?.let { m to it } }.sortedByDescending { it.second }
}
