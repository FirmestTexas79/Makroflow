package cz.uhk.macroflow.pokemon.daily

import android.content.Context
import java.time.LocalDate

/**
 * Úložiště denního součtu mincí a XP (docs/adr/0205), logika v [DailyTally]. Volá se všude, kde se mince
 * nebo XP vydělávají (souboje, úkoly, prodej, truhly, úspěchy, denní cíle, trofeje) – ne z ladicích tlačítek
 * a promo kódů. Bezpečné z libovolného vlákna.
 */
object DailyTallyStore {
    private const val PREFS = "DailyTally"
    private const val K_TODAY = "today"
    private const val K_PREV = "prev"
    private const val K_RECAP = "recap_shown"

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun coins(ctx: Context, n: Int) = add(ctx, n, 0)
    fun xp(ctx: Context, n: Int) = add(ctx, 0, n)

    @Synchronized
    fun add(ctx: Context, coins: Int, xp: Int) {
        if (coins <= 0 && xp <= 0) return
        runCatching {
            val p = prefs(ctx)
            val (cur, prev) = DailyTally.add(p.getString(K_TODAY, null), p.getString(K_PREV, null), LocalDate.now(), coins, xp)
            p.edit().putString(K_TODAY, cur).putString(K_PREV, prev).apply()
        }
    }

    fun today(ctx: Context): DailyTally.Day = DailyTally.today(prefs(ctx).getString(K_TODAY, null), LocalDate.now())

    /** Zpráva o minulém dni – jen jednou za den (při prvním otevření Makrosvěta), jinak null. */
    @Synchronized
    fun takeRecap(ctx: Context): String? {
        val p = prefs(ctx); val today = LocalDate.now()
        if (p.getString(K_RECAP, null) == today.toString()) return null
        p.edit().putString(K_RECAP, today.toString()).apply()
        val last = DailyTally.lastDay(p.getString(K_TODAY, null), p.getString(K_PREV, null), today) ?: return null
        return DailyTally.recap(last, today)
    }
}
