package cz.uhk.macroflow.data

import androidx.room.*
import cz.uhk.macroflow.data.ConsumedSnackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConsumedSnackDao {

    @Query("SELECT * FROM consumed_snacks WHERE date = :date ORDER BY time DESC")
    fun getConsumedByDate(date: String): Flow<List<ConsumedSnackEntity>>

    // PŘIDEJ TOTO: Pro jednorázové načtení v HistoryFragmentu
    @Query("SELECT * FROM consumed_snacks WHERE date = :date")
    fun getConsumedByDateSync(date: String): List<ConsumedSnackEntity>

    /** Složená jídla se surovinami (docs/adr/0164 „Moje jídla“), nejnovější první. */
    @Query("SELECT * FROM consumed_snacks WHERE parts IS NOT NULL AND parts != '' ORDER BY timestamp DESC")
    fun composedMeals(): Flow<List<ConsumedSnackEntity>>

    /** Jídla od data (yyyy-MM-dd, včetně) – snídaně v kapitole Ozvěna (docs/adr/0095). */
    @Query("SELECT * FROM consumed_snacks WHERE date >= :date")
    fun getConsumedSinceSync(date: String): List<ConsumedSnackEntity>

    // Pro AchievementEngine a export pro trenéra — vrátí vše synchronně na Dispatchers.IO
    @Query("SELECT * FROM consumed_snacks")
    fun getAllConsumedSync(): List<ConsumedSnackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertConsumed(snack: ConsumedSnackEntity)

    @Query("DELETE FROM consumed_snacks WHERE timestamp = :timestamp")
    fun deleteConsumedByTimestamp(timestamp: Long)

    @Query("DELETE FROM consumed_snacks") // Toto tam musí být!
    fun deleteAllConsumedLocally()

    @Query("DELETE FROM consumed_snacks WHERE mealContext = :tag")
    fun deleteDemoMeals(tag: String)
}