package cz.uhk.macroflow.widget

import cz.uhk.macroflow.pokemon.PokemonLevelCalc
import java.util.Locale

/** Widget Parťák 2×2 (docs/adr/0187) jako čistá data. Jen se zapnutou Herní částí (docs/adr/0183). */
object PartnerWidgetModel {

    enum class Mode { PARTNER, NO_PARTNER, GAME_OFF }

    data class State(val mode: Mode, val title: String, val levelText: String, val progress: Float, val sub: String, val description: String)

    fun build(gameOn: Boolean, name: String?, level: Int, xp: Int): State {
        if (!gameOn) return State(Mode.GAME_OFF, "Makroflow", "", 0f, "Herní část je vypnutá",
            "Parťák: herní část je vypnutá v Nastavení")
        if (name == null) return State(Mode.NO_PARTNER, "Zatím sám", "", 0f, "Parťáka najdeš v Makrosvětě",
            "Zatím bez parťáka, najdeš ho v Makrosvětě")
        val pretty = name.lowercase(Locale("cs")).replaceFirstChar { it.titlecase(Locale("cs")) }
        val lv = level.coerceAtLeast(1)
        val base = maxOf(xp, PokemonLevelCalc.xpForLevel(lv))
        val max = lv >= PokemonLevelCalc.MAX_LEVEL
        val toNext = if (max) 0 else (PokemonLevelCalc.xpForLevel(lv + 1) - base).coerceAtLeast(0)
        val span = if (max) 1 else (PokemonLevelCalc.xpForLevel(lv + 1) - PokemonLevelCalc.xpForLevel(lv)).coerceAtLeast(1)
        val progress = if (max) 1f else (1f - toNext.toFloat() / span).coerceIn(0f, 1f)
        val sub = if (max) "nejvyšší level" else "do levelu ${lv + 1}: ${fmt(toNext)} XP"
        return State(Mode.PARTNER, pretty, "Lv $lv", progress, sub, "Parťák $pretty, level $lv, $sub")
    }

    private fun fmt(n: Int) = String.format(Locale("cs"), "%,d", n).replace(' ', ' ')
}
