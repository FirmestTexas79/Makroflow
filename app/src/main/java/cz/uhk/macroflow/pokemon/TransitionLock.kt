package cz.uhk.macroflow.pokemon

/**
 * Pojistka zámku doteků během přechodu na mapě (docs/adr/0181). Nejdelší obřad (Elderan, krystaly) trvá kolem
 * 5 s; co drží déle než [MAX_MS], je zaseknuté (konec animace se nezavolal) a uvolní se při dalším doteku.
 */
object TransitionLock {
    const val MAX_MS = 12_000L

    fun stale(since: Long, now: Long): Boolean = since != 0L && now - since > MAX_MS
}
