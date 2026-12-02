package cz.uhk.macroflow.training.log

import java.time.LocalDate

/**
 * Den, kdy se cvičila šablona [template] (PUSH_A …), a kolik sérií (docs/adr/0141). Plán, výběr tréninku
 * a rychlý zápis potřebují jen tohle – DAO to vrátí seskupené, bez načítání všech sérií.
 */
data class TemplateDay(val date: String, val template: String, val sets: Int) {
    val day: Int get() = LocalDate.parse(date).toEpochDay().toInt()

    companion object {
        fun of(sets: List<LoggedSet>): List<TemplateDay> =
            sets.filter { it.template != null }.groupBy { it.day to it.template!! }
                .map { (k, l) -> TemplateDay(LocalDate.ofEpochDay(k.first.toLong()).toString(), k.second, l.size) }
    }
}
