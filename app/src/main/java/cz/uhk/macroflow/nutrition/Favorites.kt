package cz.uhk.macroflow.nutrition

import android.content.Context
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.data.SnackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Oblíbené potraviny – hvězdička (docs/adr/0162). Jedno místo pro přepnutí, ať se chová stejně
 * ve Snackách, v rychlém přidání, ve Složit jídlo i v dialogu porce. Položka z katalogu (id 0)
 * se hvězdičkou rovnou uloží do špajzky jako oblíbená.
 */
object Favorites {

    /** Přepne hvězdičku; vrací potravinu s novým stavem (u katalogu už uloženou, s id). */
    suspend fun toggle(ctx: Context, snack: SnackEntity): SnackEntity = withContext(Dispatchers.IO) {
        val dao = AppDatabase.getDatabase(ctx).snackDao()
        val updated = if (snack.id == 0) {
            val fav = snack.copy(isFavorite = true)
            fav.copy(id = dao.insertSnackGetId(fav).toInt())
        } else {
            dao.setFavorite(snack.id, !snack.isFavorite)
            snack.copy(isFavorite = !snack.isFavorite)
        }
        runCatching { FirebaseRepository.uploadCustomSnack(updated) }
        updated
    }
}
