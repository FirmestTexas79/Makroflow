package cz.uhk.macroflow.widget

import java.util.Locale

/** Widget Voda 1×1 (docs/adr/0187) jako čistá data: kolik je ve sklenici a co se napíše. */
object WaterWidgetModel {

    data class State(val fraction: Float, val reached: Boolean, val amountText: String, val goalText: String, val description: String)

    fun build(drankMl: Int, goalMl: Int, glassMl: Int): State {
        val goal = goalMl.coerceAtLeast(1)
        val f = (drankMl.toFloat() / goal).coerceIn(0f, 1f)
        return State(
            fraction = f,
            reached = drankMl >= goal,
            amountText = liters(drankMl),
            goalText = "z ${liters(goal)}",
            description = "Voda ${liters(drankMl)} z ${liters(goal)}. Klepnutím přidáš $glassMl ml."
        )
    }

    /** 0,25 l · 1,5 l · 2 l – v sklenici se čtou litry líp než čtyřmístné ml. */
    fun liters(ml: Int): String {
        val l = ml / 1000.0
        val s = when {
            ml % 1000 == 0 -> (ml / 1000).toString()
            ml % 100 == 0 -> String.format(Locale.US, "%.1f", l)
            else -> String.format(Locale.US, "%.2f", l)
        }
        return s.replace('.', ',') + " l"
    }
}
