package cz.uhk.macroflow.energy

/** Logické kontroly hodnot na 100 g (ADR 0169): zachytí překlepy dřív, než se zapíšou do katalogu / deníku. */
object MacroSanity {
    /** Vrací popis prvního nesmyslu, nebo null. Hodnoty NaN = nevyplněno (nekontroluje se). */
    fun problem(carbs: Float, fat: Float, sugar: Float, satFat: Float, salt: Float): String? = when {
        !sugar.isNaN() && !carbs.isNaN() && sugar > carbs + 0.5f -> "Cukry nemůžou být víc než sacharidy"
        !satFat.isNaN() && !fat.isNaN() && satFat > fat + 0.5f -> "Nasycené tuky nemůžou být víc než tuky"
        !salt.isNaN() && salt > 100f -> "Sůl nemůže být přes 100 g na 100 g"
        else -> null
    }
}
