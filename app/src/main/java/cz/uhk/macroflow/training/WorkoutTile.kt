package cz.uhk.macroflow.training

/** Co ukáže dlaždice Trénink na Přehledu (docs/adr/0208, čistý Kotlin, pokryto testy). Hotovo = jen když je co dokázat. */
object WorkoutTile {

    data class State(val label: String, val title: String, val sub: String, val accent: Boolean = false)

    /**
     * [plan] = dnešní typ z týdne („Nohy“), null = volno. [startMin] = plánovaný začátek v minutách dne.
     * [sets] = dnešní pracovní série, [runningMin] = běžící rychlý zápis (minuty), [finished] = potvrzené Hotovo.
     */
    fun of(plan: String?, startMin: Int?, nowMin: Int, sets: Int, runningMin: Int?, finished: Boolean): State = when {
        finished -> State("HOTOVO", if (sets > 0) series(sets) else "Odcvičeno", "Dobrá práce")
        runningMin != null -> State("PRÁVĚ CVIČÍŠ", if (sets > 0) series(sets) else "$runningMin min", "Klepni a pokračuj", accent = true)
        sets > 0 -> State("DNES ZAPSÁNO", series(sets), "Klepni a pokračuj", accent = true)
        plan == null && startMin == null -> State("VOLNO", "Odpočinek", "Regenerace je taky trénink")
        startMin == null -> State("TRÉNINK", plan!!, "Klepni a začni")
        nowMin < startMin -> State("TRÉNINK", plan ?: hm(startMin), (if (plan != null) "v ${hm(startMin)} · " else "") + "za ${dur(startMin - nowMin)}", accent = true)
        else -> State("TRÉNINK", plan ?: hm(startMin), "od ${hm(startMin)} · zatím nezapsáno")
    }

    private fun series(n: Int) = "$n " + when (n) { 1 -> "série"; in 2..4 -> "série"; else -> "sérií" }
    private fun hm(m: Int) = "%02d:%02d".format(java.util.Locale.US, (m / 60) % 24, m % 60)
    private fun dur(m: Int) = if (m >= 60) "${m / 60} h ${m % 60} min" else "$m min"
}
