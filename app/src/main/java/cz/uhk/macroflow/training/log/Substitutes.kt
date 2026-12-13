package cz.uhk.macroflow.training.log

import android.content.Context
import cz.uhk.macroflow.training.exercises.Exercise
import cz.uhk.macroflow.training.exercises.ExerciseLibrary
import kotlin.math.abs

/**
 * Náhrada za obsazený stroj (docs/adr/0184): až tři cviky na stejnou hlavní partii. Výměna platí jen pro dnešek
 * a jen v tomhle tréninku – šablona zůstane, série se zapíšou k náhradě (historie původního cviku se nerozbije).
 */
object Substitutes {

    /** Nejpodobnější cviky: překryv hlavních partií, pak jiné vybavení (to původní je obsazené), vedlejší partie a úroveň. */
    fun forExercise(e: Exercise, n: Int = 3, exclude: Set<String> = emptySet(), all: List<Exercise> = ExerciseLibrary.ALL): List<Exercise> =
        all.asSequence()
            .filter { it.id != e.id && it.id !in exclude && it.primary.any { m -> m in e.primary } }
            .sortedByDescending { score(e, it) }
            .take(n)
            .toList()

    fun score(e: Exercise, c: Exercise): Double {
        val primary = c.primary.count { it in e.primary }.toDouble() / (e.primary + c.primary).size
        val secondary = c.secondary.count { it in e.secondary }.toDouble() / ((e.secondary + c.secondary).size.coerceAtLeast(1))
        return 3 * primary + 0.5 * secondary + (if (c.equipment != e.equipment) 0.6 else 0.0) - 0.3 * abs(c.level - e.level)
    }

    // ── Dnešní výměny (původní cvik → náhrada) podle tréninku ────────────────

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("WorkoutSubstitutes", Context.MODE_PRIVATE)
    private fun key(day: String, session: String) = "$day|$session"

    fun today(ctx: Context, day: String, session: String): Map<String, String> =
        decode(prefs(ctx).getString(key(day, session), null))

    fun set(ctx: Context, day: String, session: String, original: String, substitute: String?) {
        val m = today(ctx, day, session).toMutableMap()
        if (substitute == null) m.remove(original) else m[original] = substitute
        // staré dny pryč, ať se soubor nenafukuje
        val e = prefs(ctx).edit()
        prefs(ctx).all.keys.filter { !it.startsWith("$day|") }.forEach { e.remove(it) }
        e.putString(key(day, session), encode(m)).apply()
    }

    fun encode(m: Map<String, String>) = m.entries.joinToString(";") { "${it.key}>${it.value}" }
    fun decode(s: String?): Map<String, String> =
        s?.split(';')?.mapNotNull { p -> p.split('>').takeIf { it.size == 2 }?.let { it[0] to it[1] } }?.toMap() ?: emptyMap()

    /** Seznam cviků tréninku s dnešními výměnami (pořadí zůstane). */
    fun apply(ids: List<String>, subs: Map<String, String>) = ids.map { subs[it] ?: it }
}
