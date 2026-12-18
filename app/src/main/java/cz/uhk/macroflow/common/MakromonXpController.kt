package cz.uhk.macroflow.common

import android.util.Log
import androidx.lifecycle.LifecycleCoroutineScope
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.pokemon.EvolutionDialog
import cz.uhk.macroflow.pokemon.MakromonGrowthManager
import cz.uhk.macroflow.pokemon.Move
import cz.uhk.macroflow.pokemon.PokemonLevelCalc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * MakromonXpController — řídí veškerou XP logiku aktivního Makromona.
 *
 * Zodpovědnosti:
 *   - Denní XP odměna (20 XP při prvním spuštění aplikace v daném dni, viz DailyXpGate)
 *   - Real-time přidání XP (po check-inu, tréninku, splnění cíle)
 *   - Detekce level-upu a zobrazení EvolutionDialogu pokud je splněna podmínka
 *   - Upload změn na Firebase
 *
 * Obě metody jsou volány z MainActivity:
 *   - awardDailyXp() → voláme v onResume()
 *   - addXpRealTime(amount) → voláme z fragmentů přes (activity as MainActivity)
 */
class MakromonXpController(
    private val activity: MainActivity,
    private val lifecycleScope: LifecycleCoroutineScope
) {

    /**
     * Udělí 20 XP aktivnímu Makromonovi při prvním spuštění aplikace v daném dni.
     * Den se hlídá jednou pro celou aplikaci (DailyXpGate), ne pro každého Makromona zvlášť,
     * a „spotřebuje“ se hned při kontrole – návrat ze světa Makromonů ani dvojí onResume nic nepřidá.
     * Pokud Makromon dosáhne úrovně evoluce, automaticky zobrazí EvolutionDialog.
     */
    fun awardDailyXp() {
        val prefs = activity.getSharedPreferences("GamePrefs", android.content.Context.MODE_PRIVATE)
        val activeCapturedId = prefs.getInt("currentOnBarCapturedId", -1)
        val today = java.time.LocalDate.now()

        synchronized(DailyXpGate) {
            val last = DailyXpGate.effectiveLastDate(
                storedDate = prefs.getString(DailyXpGate.KEY, null),
                legacyDayOfYear = prefs.getInt("lastXpDay_$activeCapturedId", -1),
                todayDayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR),
                today = today.toString()
            )
            if (!DailyXpGate.shouldAward(last, today.toString())) {
                if (prefs.getString(DailyXpGate.KEY, null) == null) prefs.edit().putString(DailyXpGate.KEY, today.toString()).apply()
                return
            }
            // Odměna patří prvnímu spuštění dne – zapsat hned (synchronně), ještě před zápisem do DB
            prefs.edit().putString(DailyXpGate.KEY, today.toString()).commit()
        }
        if (activeCapturedId == -1) return

        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(activity)
            val makromon = db.capturedMakromonDao().getMakromonById(activeCapturedId) ?: return@launch

            val oldLevel = makromon.level
            val (gainedXp, newLevel) = PokemonLevelCalc.gain(makromon.level, makromon.xp, DailyXpGate.REWARD_XP)
            cz.uhk.macroflow.pokemon.daily.DailyTallyStore.xp(activity, DailyXpGate.REWARD_XP)
            makromon.xp = gainedXp
            makromon.level = newLevel
            val learned = if (newLevel > oldLevel) cz.uhk.macroflow.pokemon.evolution.MoveLearning.applyLevelUp(makromon, oldLevel) else null

            db.capturedMakromonDao().updateMakromon(makromon)

            if (FirebaseRepository.isLoggedIn) {
                FirebaseRepository.uploadCapturedMakromon(makromon)
            }

            withContext(Dispatchers.Main) {
                // stejná karta jako XP po souboji: jméno, postup levelu, level a nový útok (docs/adr/0197)
                cz.uhk.macroflow.pokemon.skills.ui.GameToast.show(activity, cz.uhk.macroflow.pokemon.skills.ui.GameToast.Kind.XP, "+${DailyXpGate.REWARD_XP} XP", "${makromon.name} – za dnešní první spuštění",
                    PokemonLevelCalc.progressToNextLevel(makromon.xp))
                if (newLevel > oldLevel) cz.uhk.macroflow.pokemon.skills.ui.GameToast.show(activity, cz.uhk.macroflow.pokemon.skills.ui.GameToast.Kind.LEVEL, "LEVEL $newLevel!",
                    learned?.let { cz.uhk.macroflow.pokemon.evolution.MoveLearning.notice(it) } ?: "${makromon.name} zesílil")

                // Zkontrolujeme evolveLevel z Makrodexu
                val entry = withContext(Dispatchers.IO) {
                    db.makrodexEntryDao().getEntry(makromon.makromonId)
                }
                if (entry != null && entry.evolveLevel > 0
                    && newLevel >= entry.evolveLevel && newLevel > oldLevel) {

                    val growthProfile = MakromonGrowthManager.getProfile(makromon.makromonId)
                    val targetEvolveId = growthProfile?.evolutionToId ?: entry.evolveToId
                    val nextMove = MakromonGrowthManager.getNewMoveForLevel(targetEvolveId, entry.evolveLevel)
                        ?: MakromonGrowthManager.getNewMoveForLevel(targetEvolveId, 1)

                    showEvolutionDialog(makromon.id, makromon.makromonId, targetEvolveId, nextMove)
                }
            }
        }
    }

    /**
     * Okamžitě přidá zadané množství XP aktivnímu Makromonovi.
     * Volá se z fragmentů po splnění cíle (check-in, trénink, splnění maker).
     *
     * @param xpAmount Počet XP k přidání (závisí na typu akce, viz MakromonXpEngine)
     */
    fun addXpRealTime(xpAmount: Int, reason: String? = null) {
        val prefs = activity.getSharedPreferences("GamePrefs", android.content.Context.MODE_PRIVATE)
        val activeCapturedId = prefs.getInt("currentOnBarCapturedId", -1)
        if (activeCapturedId == -1) return

        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(activity)
            val makromon = db.capturedMakromonDao().getMakromonById(activeCapturedId) ?: return@launch

            val oldLevel = makromon.level
            val (gainedXp, newLevel) = PokemonLevelCalc.gain(makromon.level, makromon.xp, xpAmount)
            cz.uhk.macroflow.pokemon.daily.DailyTallyStore.xp(activity, xpAmount)
            makromon.xp = gainedXp
            makromon.level = newLevel
            val learned = if (newLevel > oldLevel) cz.uhk.macroflow.pokemon.evolution.MoveLearning.applyLevelUp(makromon, oldLevel) else null

            db.capturedMakromonDao().updateMakromon(makromon)

            if (FirebaseRepository.isLoggedIn) {
                try {
                    FirebaseRepository.uploadCapturedMakromon(makromon)
                } catch (e: Exception) {
                    Log.e("XP_CONTROLLER", "Chyba uploadu: ${e.message}")
                }
            }

            withContext(Dispatchers.Main) {
                cz.uhk.macroflow.pokemon.skills.ui.GameToast.show(activity, cz.uhk.macroflow.pokemon.skills.ui.GameToast.Kind.XP, "+$xpAmount XP", reason?.let { "${makromon.name} – $it" } ?: makromon.name, PokemonLevelCalc.progressToNextLevel(makromon.xp))
                if (newLevel > oldLevel) cz.uhk.macroflow.pokemon.skills.ui.GameToast.show(activity, cz.uhk.macroflow.pokemon.skills.ui.GameToast.Kind.LEVEL, "LEVEL $newLevel!",
                    learned?.let { cz.uhk.macroflow.pokemon.evolution.MoveLearning.notice(it) } ?: "${makromon.name} zesílil")

                // Zkontrolujeme evolveLevel přes MakromonGrowthManager
                val entry = withContext(Dispatchers.IO) {
                    db.makrodexEntryDao().getEntry(makromon.makromonId)
                }
                if (entry != null && entry.evolveLevel > 0
                    && newLevel >= entry.evolveLevel && newLevel > oldLevel) {

                    val growthProfile  = MakromonGrowthManager.getProfile(makromon.makromonId)
                    val targetEvolveId = growthProfile?.evolutionToId ?: ""

                    val nextMove = MakromonGrowthManager.getNewMoveForLevel(targetEvolveId, entry.evolveLevel)
                        ?: MakromonGrowthManager.getNewMoveForLevel(targetEvolveId, 1)

                    showEvolutionDialog(makromon.id, makromon.makromonId, targetEvolveId, nextMove)
                }
            }
        }
    }

    /**
     * Zobrazí EvolutionDialog a po jeho zavření refreshne Makromona na liště.
     */
    private fun showEvolutionDialog(
        capturedId: Int,
        oldId: String,
        newId: String,
        newMove: Move?
    ) {
        EvolutionDialog(
            context           = activity,
            capturedMakromonId = capturedId,
            oldId             = oldId,
            newId             = newId,
            newMoveToLearn    = newMove
        ) {
            activity.updateMakromonVisibility()
        }.show()
    }
}