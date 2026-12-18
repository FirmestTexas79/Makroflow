package cz.uhk.macroflow.pokemon

import android.content.Context
import cz.uhk.macroflow.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

/**
 * PokemonXpEngine — pomocník pro udělení XP aktivnímu pokémonovi za splněné denní cíle.
 *
 * ⚠️ DŮLEŽITÉ: Základní denní XP (+20 za otevření aplikace každý den) řeší přímo
 * MainActivity.awardDailyXp(). Tato třída slouží pro DODATEČNÉ odměny z různých fragmentů
 * (makra, voda, kroky, jídla, check-in).
 *
 * Typické použití:
 *   val xp = PokemonXpEngine.tryAwardGoalXp(context, XpGoal.MACROS_HIT)
 *   if (xp > 0) (activity as? MainActivity)?.addXpToActivePokemonRealTime(xp)
 */
object PokemonXpEngine {

    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    /** Typy odměn, které lze udělit z různých míst v aplikaci */
    enum class XpGoal(val key: String, val xp: Int, val label: String) {
        MACROS_HIT    ("macros",   XpRewards.MACROS_HIT,      "splněná makra"),
        CHECK_IN      ("checkin",  XpRewards.CHECK_IN,        "ranní check-in"),
        WATER_GOAL    ("water",    XpRewards.WATER_GOAL,      "vodní cíl"),
        TRAINING_DONE ("training", XpRewards.TRAINING_LOGGED, "trénink"),
        FOOD_LOGGED   ("food",     XpRewards.LOGGED_FOOD,     "zalogovaná jídla"),
        STEPS_GOAL    ("steps",    XpRewards.STEPS_GOAL,      "denní kroky")
    }

    /** Byla dnes odměna za [goal] už udělena? (karta Další dnešní odměny, docs/adr/0205) */
    fun doneToday(context: Context, goal: XpGoal): Boolean {
        val today = sdf.format(Date())
        return context.getSharedPreferences("PokemonXpPrefs", Context.MODE_PRIVATE).getString("${goal.key}_$today", "") == today
    }

    /**
     * Udělí XP za splněný cíl — ale jen jednou za den (ochrana proti duplicitám).
     *
     * @return Množství XP k přidání. Vrátí 0 pokud:
     *  - pokémon není aktivní na liště
     *  - tato odměna už byla dnes udělena
     *
     * Po obdržení nenulové hodnoty zavolej:
     *   (activity as? MainActivity)?.addXpToActivePokemonRealTime(xp)
     */
    suspend fun tryAwardGoalXp(context: Context, goal: XpGoal): Int = withContext(Dispatchers.IO) {
        val today = sdf.format(Date())
        val prefs = context.getSharedPreferences("PokemonXpPrefs", Context.MODE_PRIVATE)
        val gamePrefs = context.getSharedPreferences("GamePrefs", Context.MODE_PRIVATE)

        // Pokud není aktivní pokémon, nevyplácíme nic
        val activeCapturedId = gamePrefs.getInt("currentOnBarCapturedId", -1)
        if (!gamePrefs.getBoolean("pokemonAcquired", false) || activeCapturedId == -1) {
            return@withContext 0
        }

        // Klíč je unikátní per-pokémon per-den, aby se různí pokémoni nepřebíjeli
        // Jednou za den pro celou aplikaci – dřív klíč obsahoval ID Makromona a výměnou šlo odměnu získat znovu
        val dayKey = "${goal.key}_$today"
        if (prefs.getString(dayKey, "") == today) {
            return@withContext 0  // Už bylo uděleno dnes
        }

        // Označíme jako uděleno
        prefs.edit().putString(dayKey, today).apply()
        return@withContext goal.xp
    }

    /**
     * Zkontroluje splněné cíle a udělí XP (používá se při refresh DashboardFragmentu).
     * Obsahuje vlastní podmínky splnění (počítá jídla, check-in atd. z DB).
     *
     * @return Celkové XP přidané v tomto volání (0 = nic nového)
     */
    suspend fun checkAndAwardDailyGoals(context: Context): Int = withContext(Dispatchers.IO) {
        val today = sdf.format(Date())
        val db = AppDatabase.getDatabase(context)
        val gamePrefs = context.getSharedPreferences("GamePrefs", Context.MODE_PRIVATE)

        val activeCapturedId = gamePrefs.getInt("currentOnBarCapturedId", -1)
        if (!gamePrefs.getBoolean("pokemonAcquired", false) || activeCapturedId == -1) {
            return@withContext 0
        }

        var totalAwarded = 0
        val xpPrefs = context.getSharedPreferences("PokemonXpPrefs", Context.MODE_PRIVATE)

        fun alreadyAwarded(goal: XpGoal): Boolean {
            val dayKey = "${goal.key}_$today"
            return xpPrefs.getString(dayKey, "") == today
        }

        fun markAwarded(goal: XpGoal) {
            val dayKey = "${goal.key}_$today"
            xpPrefs.edit().putString(dayKey, today).apply()
        }

        // 1. Check-in
        if (!alreadyAwarded(XpGoal.CHECK_IN)) {
            val checkIn = db.checkInDao().getCheckInByDateSync(today)
            if (checkIn != null) {
                totalAwarded += XpRewards.CHECK_IN
                markAwarded(XpGoal.CHECK_IN)
            }
        }

        // 2. Zalogovaná jídla (aspoň 3)
        if (!alreadyAwarded(XpGoal.FOOD_LOGGED)) {
            val foodCount = db.consumedSnackDao().getAllConsumedSync().count { it.date == today }
            if (foodCount >= 3) {
                totalAwarded += XpRewards.LOGGED_FOOD
                markAwarded(XpGoal.FOOD_LOGGED)
            }
        }

        return@withContext totalAwarded
    }
}