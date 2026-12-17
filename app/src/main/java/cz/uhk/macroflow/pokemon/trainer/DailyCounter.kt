package cz.uhk.macroflow.pokemon.trainer

import java.time.LocalDate

/**
 * Denní počítadlo uložené jako jeden řetězec „2026-12-17|3“ (docs/adr/0200): kolik odměn už dnes padlo.
 * Čisté funkce bez Androidu, kvůli testům. Jiné datum než dnes = dnes zatím nula.
 */
object DailyCounter {

    fun count(stored: String?, today: LocalDate): Int {
        val parts = stored?.split('|') ?: return 0
        if (parts.size != 2 || parts[0] != today.toString()) return 0
        return parts[1].toIntOrNull()?.coerceAtLeast(0) ?: 0
    }

    fun next(stored: String?, today: LocalDate): String = "$today|${count(stored, today) + 1}"
}
