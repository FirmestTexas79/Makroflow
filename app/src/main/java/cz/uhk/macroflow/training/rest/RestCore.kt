package cz.uhk.macroflow.training.rest

/**
 * Pauza mezi sériemi – jeden stav pro celou aplikaci (docs/adr/0186, čistý Kotlin, pokryto testy).
 * Dřív si ji po svém počítalo okno tréninku, zápis série i mapa Makrosvěta: +30 s v mapě okno nevidělo,
 * „přeskočit“ se zapomnělo, vibrovat mohlo dvakrát nebo vůbec. Teď všichni jen čtou [RestStatus].
 *
 * [setAt] = čas zápisu poslední série (začátek pauzy), [baseMs] = délka podle cviku, [extraMs] = přidané „+30 s“,
 * [alertedFor] = konec pauzy, pro který už se vibrovalo (vibruje se jednou, ať to „ohlásí“ kdokoli).
 */
data class RestState(
    val setAt: Long,
    val exerciseId: String,
    val baseMs: Long,
    val extraMs: Long = 0,
    val skipped: Boolean = false,
    val alertedFor: Long = 0,
    /** „80 kg × 8“ – minulá série do notifikace. */
    val setLabel: String = ""
) {
    val endAt: Long get() = setAt + baseMs + extraMs
    val totalMs: Long get() = baseMs + extraMs
}

sealed interface RestStatus {
    object None : RestStatus
    data class Running(val leftMs: Long, val totalMs: Long, val endAt: Long) : RestStatus
    data class Over(val agoMs: Long, val endAt: Long) : RestStatus
}

object RestCore {
    /** Série starší než tohle = žádný rozběhnutý trénink (docs/adr/0065). */
    const val ACTIVE_WINDOW_MS = 45L * 60 * 1000
    /** Jak dlouho po konci pauzy svítí „Pauza skončila“. */
    const val OVER_SHOWN_MS = 90_000L
    const val PLUS_MS = 30_000L

    /**
     * Nová série → nová pauza. Starší série (obnova smazané, úprava staré) pauzu nemění; úprava téže série
     * jen přepíše cvik a popisek. Pauza, která už v době zápisu doběhla, nevibruje.
     */
    fun start(prev: RestState?, setAt: Long, exerciseId: String, baseMs: Long, now: Long, label: String = ""): RestState? {
        if (now - setAt > ACTIVE_WINDOW_MS || setAt > now + 60_000) return prev
        if (prev != null && setAt < prev.setAt) return prev
        if (prev != null && setAt == prev.setAt) return prev.copy(exerciseId = exerciseId, setLabel = label.ifEmpty { prev.setLabel })
        val s = RestState(setAt, exerciseId, baseMs, setLabel = label)
        return if (now >= s.endAt) s.copy(alertedFor = s.endAt) else s
    }

    /** [endedAt] = kdy byl trénink ukončen (Hotovo / Zrušit) – pauza po něm nepokračuje. */
    fun status(s: RestState?, now: Long, endedAt: Long = 0, overShownMs: Long = OVER_SHOWN_MS): RestStatus {
        if (s == null || s.skipped || endedAt >= s.setAt || now < s.setAt || now - s.setAt > ACTIVE_WINDOW_MS) return RestStatus.None
        val left = s.endAt - now
        return when {
            left > 0 -> RestStatus.Running(left, s.totalMs, s.endAt)
            -left <= overShownMs -> RestStatus.Over(-left, s.endAt)
            else -> RestStatus.None
        }
    }

    /** +30 s: běžící pauzu prodlouží, doběhlou znovu rozběhne na 30 s od teď. */
    fun plus(s: RestState?, now: Long, ms: Long = PLUS_MS): RestState? = s?.let {
        val newEnd = maxOf(it.endAt, now) + ms
        it.copy(extraMs = newEnd - it.setAt - it.baseMs, skipped = false)
    }

    fun skip(s: RestState?): RestState? = s?.copy(skipped = true)

    /** Kdo první uvidí konec pauzy (okno, mapa, budík), ten vibruje – vrací true jen jednou na konec. */
    fun claimAlert(s: RestState?, now: Long, endedAt: Long = 0): Pair<Boolean, RestState?> {
        val st = status(s, now, endedAt)
        if (s == null || st !is RestStatus.Over || s.alertedFor == s.endAt) return false to s
        return true to s.copy(alertedFor = s.endAt)
    }

    /** Smazaná série: byla-li to ta, od které běží pauza, pauza se vrátí k nejnovější zbylé (nebo zmizí). */
    fun afterDelete(s: RestState?, deletedAt: Long, newestAt: Long?, newestExercise: String?, newestBaseMs: Long, now: Long,
                    newestLabel: String = ""): RestState? {
        if (s == null || deletedAt != s.setAt) return s
        if (newestAt == null || newestExercise == null) return null
        return start(null, newestAt, newestExercise, newestBaseMs, now, newestLabel)
    }
}
