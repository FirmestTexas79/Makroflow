package cz.uhk.macroflow.training.log

import android.content.Context
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.data.WorkoutSetEntity
import cz.uhk.macroflow.training.equipment.MachineWeightUpgrade
import cz.uhk.macroflow.training.equipment.Rig
import cz.uhk.macroflow.training.exercises.ExerciseLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Zápis deníku a šablon lokálně i do cloudu (docs/adr/0023, 0024). */
object WorkoutRepository {

    private fun dao(ctx: Context) = AppDatabase.getDatabase(ctx).workoutDao()

    /** Cviky šablony: uložené uživatelem, jinak výchozí. */
    suspend fun templateIds(ctx: Context, key: String): List<String> = withContext(Dispatchers.IO) {
        dao(ctx).templateSync(key).map { it.exerciseId }.ifEmpty { WorkoutTemplates.DEFAULTS[key].orEmpty() }
    }

    suspend fun saveTemplate(ctx: Context, key: String, ids: List<String>) = withContext(Dispatchers.IO) {
        dao(ctx).replaceTemplate(key, ids)
        runCatching { FirebaseRepository.uploadWorkoutTemplate(key, ids) }
    }

    suspend fun log(ctx: Context, set: WorkoutSetEntity) = withContext(Dispatchers.IO) {
        dao(ctx).insert(set)
        // každý zápis série (i z notifikace pauzy) rozběhne společnou pauzu (docs/adr/0186)
        runCatching { cz.uhk.macroflow.training.rest.RestTimer.onSetLogged(ctx.applicationContext, set) }
        runCatching { FirebaseRepository.uploadWorkoutSet(set) }
    }

    suspend fun delete(ctx: Context, set: WorkoutSetEntity) = withContext(Dispatchers.IO) {
        dao(ctx).delete(set)
        runCatching { cz.uhk.macroflow.training.rest.RestTimer.onSetDeleted(ctx.applicationContext, set) }
        runCatching { FirebaseRepository.deleteWorkoutSet(set.createdAt) }
    }

    private val upgradeLock = Mutex()

    /**
     * Staré zápisy strojů na kotouče (váha na stranu) → celkem na obou stranách (docs/adr/0141).
     * Spouští se při startu a po obnově z cloudu; převedené řádky nahraje zpět, aby je ostatní
     * zařízení nepřevedla podruhé. Bez starých řádků je to jeden prázdný dotaz.
     */
    suspend fun upgradeMachineWeights(ctx: Context) = withContext(Dispatchers.IO) {
        upgradeLock.withLock {
            val legacy = dao(ctx).legacyWeightSync()
            if (legacy.isEmpty()) return@withLock
            val prefs = LogSetSheet.rigPrefs(ctx)
            val converted = MachineWeightUpgrade.convert(legacy) { id ->
                ExerciseLibrary.byId(id)?.let { Rig.resolve(it, prefs.getString("rig_$id", null)) }
            }
            dao(ctx).update(converted)
            converted.forEach { runCatching { FirebaseRepository.uploadWorkoutSet(it) } }
        }
    }

    /** Všechny série jako čistá data, s pořadím v rámci dne. */
    fun toLogged(sets: List<WorkoutSetEntity>): List<LoggedSet> =
        sets.groupBy { it.date }.flatMap { (_, day) -> day.sortedBy { it.createdAt }.mapIndexed { i, s -> s.toLogged(i) } }
}
