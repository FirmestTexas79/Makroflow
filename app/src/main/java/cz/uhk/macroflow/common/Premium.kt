package cz.uhk.macroflow.common

/**
 * Jediná brána placených funkcí (docs/adr/0155). Zatím je všechno odemčené – až přijde předplatné, stačí změnit
 * [has]. Data se počítají a ukládají vždy, zamyká se jen zobrazení, takže po zaplacení je vidět i historie.
 */
object Premium {
    enum class Feature(val title: String, val pitch: String) {
        /** Sůl, cukry a nasycené tuky z etikety s denními limity (WHO). */
        LABEL_DETAIL("Detail z etikety", "Sůl, cukry a nasycené tuky s denními limity a varováním."),
        /** Vitamíny a minerály u základních surovin (pozdější fáze). */
        MICROS("Mikroživiny", "Vitamíny a minerály – uvidíš, co ti v jídelníčku chybí.")
    }

    /** Zatím zdarma pro všechny (Samuel 8. 12. 2026). */
    @Suppress("UNUSED_PARAMETER")
    fun has(feature: Feature): Boolean = true
}
