package cz.uhk.macroflow.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

/**
 * Vstup do Makrosvěta (docs/adr/0183): podržení prostředního tlačítka, parťák jako brána, vykukující Makromon
 * a vypínač Herní část. Tady jsou jen pravidla a paměť; kreslí [PortalHoldView] a [MakromonPeekView].
 */
object MakrosvetGate {
    /** Jak dlouho se drží tlačítko, než se otevře portál (dřív 2 s bez odezvy). */
    const val HOLD_MS = 1200L
    /** Prvních pár podržení ukáže nápis „Podrž pro Makrosvět“. */
    const val HINT_HOLDS = 3
    /** Kolik vteřin klidu na Dashboardu, než Makromon vykoukne. */
    const val PEEK_IDLE_MS = 4_000L
    /** Kdo už v Makrosvětě byl, tomu vykoukne nejvýš jednou za tolik dní (připomínka). */
    const val REMIND_DAYS = 7L
    private const val DAY_MS = 86_400_000L

    /** Startéři vykukují, než má hráč vlastního Makromona – „někdo tam na tebe čeká“. */
    val PEEKERS = listOf("makromon_01_ignar", "makromon_04_aqulin", "makromon_07_flori")

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("MakrosvetGate", Context.MODE_PRIVATE)

    /** Herní část: vypnutá = čistý fitness tracker (bez parťáka, bublin, vykukování a vstupu přes tlačítko). */
    fun gameEnabled(ctx: Context) = prefs(ctx).getBoolean("game_enabled", true)
    fun setGameEnabled(ctx: Context, on: Boolean) {
        prefs(ctx).edit().putBoolean("game_enabled", on).commit()
        cz.uhk.macroflow.widget.PartnerWidget.refresh(ctx)   // widget Parťák se schová / ukáže (docs/adr/0187)
    }

    fun holds(ctx: Context) = prefs(ctx).getInt("holds", 0)
    fun countHold(ctx: Context) = prefs(ctx).edit().putInt("holds", holds(ctx) + 1).apply()

    fun markEntered(ctx: Context, now: Long = System.currentTimeMillis()) = prefs(ctx).edit().putLong("entered_at", now).apply()
    fun markPeeked(ctx: Context, now: Long = System.currentTimeMillis()) = prefs(ctx).edit().putLong("peek_day", now / DAY_MS).apply()

    fun shouldPeek(ctx: Context, now: Long = System.currentTimeMillis()) =
        shouldPeek(gameEnabled(ctx), prefs(ctx).getLong("entered_at", 0L), prefs(ctx).getLong("peek_day", -1L), now)

    /** Čistá pravidla: nováček (ještě nebyl v Makrosvětě) vždy; jinak jen po [REMIND_DAYS] dnech a nejvýš jednou za den. */
    fun shouldPeek(gameOn: Boolean, enteredAt: Long, lastPeekDay: Long, now: Long): Boolean {
        if (!gameOn) return false
        if (enteredAt == 0L) return true
        val today = now / DAY_MS
        return today - enteredAt / DAY_MS >= REMIND_DAYS && lastPeekDay != today
    }

    /** Sprite startéra (640 px) zmenšený na [sizePx]. */
    fun peekerSprite(ctx: Context, sizePx: Int): Bitmap? {
        val name = PEEKERS.random()
        val id = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)
        if (id == 0) return null
        val raw = BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inScaled = false }) ?: return null
        return Bitmap.createScaledBitmap(raw, sizePx, sizePx, true).also { if (it !== raw) raw.recycle() }
    }
}
