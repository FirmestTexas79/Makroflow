package cz.uhk.macroflow.nutrition

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import java.io.File

/**
 * Čtení katalogu potravin z `assets/foods.db` (docs/adr/0155). Při prvním použití se soubor
 * zkopíruje do `noBackupFilesDir` (z assetu SQLite číst neumí) a otevře jen pro čtení.
 * Nová verze katalogu = nové [VERSION] → starý soubor se smaže a zkopíruje se nový.
 * Volat mimo hlavní vlákno.
 */
object FoodCatalogDb {

    private const val TAG = "FoodCatalogDb"
    private const val ASSET = "foods.db"
    const val VERSION = 5

    @Volatile private var db: SQLiteDatabase? = null

    @Synchronized
    private fun open(ctx: Context): SQLiteDatabase? {
        db?.let { if (it.isOpen) return it }
        return try {
            val dir = ctx.applicationContext.noBackupFilesDir
            val file = File(dir, "foods_v$VERSION.db")
            if (!file.exists() || file.length() == 0L) {
                dir.listFiles { f -> f.name.startsWith("foods_v") }?.forEach { it.delete() }
                val tmp = File(dir, "foods.tmp")
                ctx.assets.open(ASSET).use { input -> tmp.outputStream().use { input.copyTo(it) } }
                tmp.renameTo(file)
            }
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS)
                .also { db = it }
        } catch (e: Exception) {
            Log.w(TAG, "Katalog potravin nejde otevřít", e)
            null
        }
    }

    /** Hledání podle názvu/značky; prázdný seznam pro krátký dotaz nebo chybu. */
    fun search(ctx: Context, query: String, limit: Int = FoodCatalog.LIMIT): List<FoodCatalog.Food> {
        val tokens = FoodCatalog.tokens(query)
        if (tokens.isEmpty()) return emptyList()
        val d = open(ctx) ?: return emptyList()
        val (sql, args) = FoodCatalog.searchSql(tokens, limit)
        return try {
            d.rawQuery(sql, args).use { c -> buildList { while (c.moveToNext()) add(read(c)) } }
        } catch (e: Exception) {
            Log.w(TAG, "Hledání v katalogu selhalo", e)
            emptyList()
        }
    }

    /** Produkt podle čárového kódu (offline záloha, když OpenFoodFacts neodpoví). */
    fun byBarcode(ctx: Context, barcode: String): FoodCatalog.Food? {
        val code = barcode.filter { it.isDigit() }
        if (code.length < 8) return null
        val d = open(ctx) ?: return null
        return try {
            d.rawQuery("SELECT ${FoodCatalog.COLUMNS} FROM foods WHERE barcode = ? LIMIT 1", arrayOf(code))
                .use { c -> if (c.moveToFirst()) read(c) else null }
        } catch (e: Exception) {
            Log.w(TAG, "Kód $code v katalogu nejde dohledat", e)
            null
        }
    }

    private fun read(c: Cursor): FoodCatalog.Food {
        fun fl(i: Int) = if (c.isNull(i)) null else c.getFloat(i)
        fun st(i: Int) = if (c.isNull(i)) null else c.getString(i)
        return FoodCatalog.Food(
            id = c.getLong(0), name = c.getString(1), brand = st(2), barcode = st(3), packaged = c.getInt(4) == 1,
            kcal = c.getFloat(5), p = c.getFloat(6), c = c.getFloat(7), f = c.getFloat(8),
            fiber = fl(9), sugar = fl(10), satFat = fl(11), salt = fl(12),
            micros = st(13), portionG = fl(14), portionName = st(15),
            packageG = fl(16), liquid = !c.isNull(17) && c.getInt(17) == 1
        )
    }
}
