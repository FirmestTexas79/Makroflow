package cz.uhk.macroflow.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import cz.uhk.macroflow.training.log.LoggedSet
import kotlinx.coroutines.flow.Flow

/**
 * Zapsaná série z tréninkového deníku (docs/adr/0023, 0024). [exerciseId] = ExerciseLibrary id,
 * [weightKg] 0 = vlastní váha, u jednoruček váha jedné jednoručky, [slowEccentric] = pomalé
 * spouštění, [template] = šablona dne („PUSH_A“), null = zápis mimo šablonu (z atlasu),
 * [rir] = opakování v rezervě (výchozí 2, viz StrengthModel.DEFAULT_RIR),
 * [kind] = druh série (SetKind: WORK / WARMUP / BACKOFF, docs/adr/0105).
 * U strojů na kotouče s oběma stranami je [weightKg] celkem na obou stranách (docs/adr/0141);
 * [totalWeight] = false jen u starých zápisů, kde to byla váha na jednu stranu (převede MachineWeightUpgrade).
 */
@Entity(tableName = "workout_sets", indices = [Index(value = ["exerciseId", "date"]), Index(value = ["date"])])
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,          // yyyy-MM-dd
    val createdAt: Long,       // epoch ms – pořadí sérií v rámci dne
    val exerciseId: String,
    val weightKg: Double,
    val reps: Int,
    val slowEccentric: Boolean = false,
    val template: String? = null,
    val rir: Int = 2,
    @androidx.room.ColumnInfo(defaultValue = "WORK") val kind: String = "WORK",
    @androidx.room.ColumnInfo(defaultValue = "0") val totalWeight: Boolean = true,
    /** Štítky série (SetTag, čárkou: PAIN,FORM…) – docs/adr/0185. */
    @androidx.room.ColumnInfo(defaultValue = "") val tags: String = ""
) {
    val setKind get() = cz.uhk.macroflow.training.log.SetKind.entries.firstOrNull { it.name == kind } ?: cz.uhk.macroflow.training.log.SetKind.WORK

    fun toLogged(order: Int = 0) = LoggedSet(
        id = id, day = java.time.LocalDate.parse(date).toEpochDay().toInt(),
        exerciseId = exerciseId, weightKg = weightKg, reps = reps, order = order,
        slowEccentric = slowEccentric, template = template, rir = rir, kind = setKind,
        tags = cz.uhk.macroflow.training.log.SetTag.decode(tags)
    )
}

/** Cvik v šabloně tréninkového dne (PUSH_A …) na pozici [position]. */
@Entity(tableName = "workout_templates", primaryKeys = ["templateKey", "position"])
data class WorkoutTemplateEntity(
    val templateKey: String,
    val position: Int,
    val exerciseId: String
)

@Dao
abstract class WorkoutDao {
    @Insert
    abstract fun insert(set: WorkoutSetEntity): Long

    @Delete
    abstract fun delete(set: WorkoutSetEntity)

    /** Čas poslední série dne – konec tréninku, když „Hotovo“ přijde až dlouho po ní. */
    @Query("SELECT MAX(createdAt) FROM workout_sets WHERE date = :date")
    abstract fun lastSetAt(date: String): Long?

    @androidx.room.Update
    abstract fun update(sets: List<WorkoutSetEntity>)

    /** Staré zápisy před docs/adr/0141 (stroj na kotouče = váha na stranu). */
    @Query("SELECT * FROM workout_sets WHERE totalWeight = 0")
    abstract fun legacyWeightSync(): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets WHERE exerciseId = :exerciseId ORDER BY date ASC, createdAt ASC")
    abstract fun forExercise(exerciseId: String): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE date >= :from AND date <= :to ORDER BY date ASC, createdAt ASC")
    abstract fun between(from: String, to: String): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE date >= :from AND date <= :to")
    abstract fun betweenSync(from: String, to: String): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets ORDER BY date ASC, createdAt ASC")
    abstract fun all(): Flow<List<WorkoutSetEntity>>

    /**
     * Okno tréninku (docs/adr/0141): celá historie cviků [ids] (model síly), vše od [since] (dnešní série)
     * a zápisy šablon podle vzoru [templatePattern] („PUSH_%“ – kdy byl naposledy). Ne celý deník.
     */
    @Query("SELECT * FROM workout_sets WHERE exerciseId IN (:ids) OR date >= :since OR template LIKE :templatePattern ORDER BY date ASC, createdAt ASC")
    abstract fun forSession(ids: List<String>, since: String, templatePattern: String): Flow<List<WorkoutSetEntity>>

    /** Dny se šablonou a počet sérií – na střídání A/B stačí tohle místo celého deníku. */
    @Query("SELECT date, template, COUNT(*) AS sets FROM workout_sets WHERE template IS NOT NULL GROUP BY date, template")
    abstract fun templateDaysSync(): List<cz.uhk.macroflow.training.log.TemplateDay>

    @Query("SELECT MIN(date) FROM workout_sets")
    abstract fun firstDateSync(): String?

    @Query("SELECT * FROM workout_sets")
    abstract fun getAllSync(): List<WorkoutSetEntity>

    /** Poslední zapsaná série: pauza v Makrosvětu (docs/adr/0065), délka podle jejího cviku (0069). */
    @Query("SELECT * FROM workout_sets ORDER BY createdAt DESC LIMIT 1")
    abstract fun lastSet(): WorkoutSetEntity?

    @Query("DELETE FROM workout_sets")
    abstract fun deleteAllLocally()

    // ── Šablony ─────────────────────────────────────────────────────────────

    @Query("SELECT * FROM workout_templates WHERE templateKey = :key ORDER BY position ASC")
    abstract fun template(key: String): Flow<List<WorkoutTemplateEntity>>

    @Query("SELECT * FROM workout_templates WHERE templateKey = :key ORDER BY position ASC")
    abstract fun templateSync(key: String): List<WorkoutTemplateEntity>

    @Query("SELECT * FROM workout_templates")
    abstract fun allTemplatesSync(): List<WorkoutTemplateEntity>

    @Query("DELETE FROM workout_templates WHERE templateKey = :key")
    abstract fun deleteTemplate(key: String)

    @Insert
    abstract fun insertTemplateRows(rows: List<WorkoutTemplateEntity>)

    @Query("DELETE FROM workout_templates")
    abstract fun deleteAllTemplatesLocally()

    /** Uloží celé pořadí cviků šablony najednou. */
    @Transaction
    open fun replaceTemplate(key: String, exerciseIds: List<String>) {
        deleteTemplate(key)
        insertTemplateRows(exerciseIds.mapIndexed { i, id -> WorkoutTemplateEntity(key, i, id) })
    }
}
