package cz.uhk.macroflow.settings

/**
 * Denní cíl vody pro připomínku a report (ml) – z modelu, se spodní rozumnou hranicí.
 * (Starý duplikát nastavení a připomínek odsud zmizel – živé jsou v common/AppSettings a common/Reminders.)
 */
object WaterGoal {
    const val FALLBACK_ML = 2500
    fun ml(targetLiters: Double?): Int =
        targetLiters?.takeIf { it > 0.5 }?.let { (it * 1000).toInt() } ?: FALLBACK_ML
}
