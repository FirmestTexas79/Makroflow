package cz.uhk.macroflow.widget

import cz.uhk.macroflow.training.rest.RestCore
import cz.uhk.macroflow.training.rest.RestState

/**
 * Widget Trénink 2×1 (docs/adr/0187) jako čistá data. Tři stavy podle společné pauzy (0186):
 * běží pauza (odpočet, +30 s, Zopakovat) · trénink rozdělaný, pauza doběhla (Další série) · nic (dnešní trénink).
 */
object TrainingWidgetModel {

    enum class Mode { RESTING, NEXT_SET, IDLE }

    data class Ui(
        val mode: Mode,
        val label: String,
        val title: String,
        val sub: String,
        /** Konec pauzy (epoch ms) pro odpočet; jen v [Mode.RESTING]. */
        val endAt: Long = 0,
        /** Kdy se má widget sám překreslit (konec pauzy, konec okna tréninku), 0 = není třeba. */
        val nextRefreshAt: Long = 0,
        val description: String
    )

    /**
     * [rest] = uložená pauza, [endedAt] = konec tréninku (Hotovo/Zrušit), [exerciseName] = název cviku minulé série,
     * [planLabel] = „Push A“ nebo null (dnes volno), [doneToday] = dnešní série.
     */
    fun build(rest: RestState?, now: Long, endedAt: Long, exerciseName: String?, planLabel: String?, doneToday: Int): Ui {
        val active = rest != null && !rest.skipped && endedAt < rest.setAt && now >= rest.setAt && now - rest.setAt <= RestCore.ACTIVE_WINDOW_MS
        val name = exerciseName ?: "Série"
        if (active && rest != null) {
            val windowEnd = rest.setAt + RestCore.ACTIVE_WINDOW_MS
            val last = rest.setLabel.takeIf { it.isNotEmpty() }?.let { "minule $it" }
            if (now < rest.endAt) return Ui(Mode.RESTING, "PAUZA · ${name.uppercase()}", "", last ?: "pak další série",
                endAt = rest.endAt, nextRefreshAt = rest.endAt,
                description = "Pauza po sérii $name, klepni pro trénink")
            return Ui(Mode.NEXT_SET, "KONEC PAUZY", "Další série", listOfNotNull(name, last).joinToString(" · "),
                nextRefreshAt = windowEnd, description = "Konec pauzy, další série. $name")
        }
        val title = planLabel ?: "Dnes volno"
        val sub = when {
            doneToday > 0 -> "dnes $doneToday ${cz(doneToday)} · klepni a pokračuj"
            planLabel != null -> "klepni a začni"
            else -> "klepni a vyber trénink"
        }
        return Ui(Mode.IDLE, "TRÉNINK", title, sub, description = "Trénink: $title, $sub")
    }

    private fun cz(n: Int) = when (n) { 1 -> "série"; in 2..4 -> "série"; else -> "sérií" }
}
