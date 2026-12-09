package cz.uhk.macroflow.nutrition

import android.util.Log
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.GameEventType
import cz.uhk.macroflow.data.GameEvents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Nutriční hodnoty produktu na 100 g (tak, jak je vrací OpenFoodFacts). */
data class ScannedProduct(
    val barcode: String,
    val name: String,
    val proteins100g: Float,
    val carbs100g: Float,
    val fat100g: Float,
    val fiber100g: Float,
    val energyKj100g: Float,
    // Detail z etikety (docs/adr/0155), null = produkt hodnotu neuvádí
    val sugars100g: Float? = null,
    val satFat100g: Float? = null,
    val salt100g: Float? = null,
    /** Velikost balení v g / ml a tekutina (docs/adr/0165), null = neznámé. */
    val packageG: Float? = null,
    val liquid: Boolean = false
)

/**
 * Jediné místo, kde se čárový kód převádí na produkt.
 * Dřív byla stejná logika zkopírovaná v SnackFragment i MealBuilderSheet.
 *
 * Zároveň je to **most do Makrosvěta**: každé úspěšné dohledání zapíše
 * [GameEventType.BARCODE_SCANNED], ze kterého quest „Moderní lovec“ počítá postup.
 */
object BarcodeProductLookup {

    private const val TAG = "BarcodeLookup"
    private const val TIMEOUT_MS = 8_000
    // OpenFoodFacts vyžaduje identifikaci klienta, jinak může požadavky omezovat.
    private const val USER_AGENT = "Macroflow-Android/1.0 (https://macroflow-web-six.vercel.app)"

    /**
     * Nejdřív OpenFoodFacts (nejčerstvější data), když neodpoví nebo produkt nezná, tak offline
     * katalog potravin v aplikaci (docs/adr/0155) – funguje i bez signálu v obchodě.
     */
    suspend fun lookup(db: AppDatabase, barcode: String, ctx: android.content.Context? = null): ScannedProduct? {
        val product = withContext(Dispatchers.IO) {
            try {
                parse(fetch(barcode), barcode)
            } catch (e: Exception) {
                Log.w(TAG, "Dohledání $barcode selhalo", e)
                null
            } ?: ctx?.let { c -> FoodCatalogDb.byBarcode(c, barcode)?.let { FoodCatalog.toScanned(it).copy(barcode = barcode) } }
        } ?: return null

        GameEvents.record(db, GameEventType.BARCODE_SCANNED, payload = barcode)
        return product
    }

    private fun fetch(barcode: String): String {
        val conn = URL("https://world.openfoodfacts.org/api/v2/product/$barcode.json")
            .openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /** Čistá funkce – testovaná bez sítě. Vrací null, pokud produkt neexistuje nebo nemá nutriční údaje. */
    fun parse(json: String, barcode: String): ScannedProduct? {
        val root = JSONObject(json)
        if (root.optInt("status") != 1) return null
        val product = root.optJSONObject("product") ?: return null
        val n = product.optJSONObject("nutriments") ?: return null

        val name = product.optString("product_name_cs")
            .ifBlank { product.optString("product_name") }
            .ifBlank { "Neznámý" }

        val qty = Amounts.parseQuantity(product.optString("quantity"))
        // kJ i kcal z Open Food Facts – bere se ta, která sedí k makrům (u některých výrobků je kJ pole špatně)
        val pF = n.optDouble("proteins_100g", 0.0).toFloat(); val cF = n.optDouble("carbohydrates_100g", 0.0).toFloat()
        val fF = n.optDouble("fat_100g", 0.0).toFloat(); val fiF = n.optDouble("fiber_100g", 0.0).toFloat()
        val kj = cz.uhk.macroflow.energy.FoodEnergy.bestLabelKj(listOf(
            n.optDouble("energy-kj_100g", 0.0).takeIf { it > 0.0 },
            n.optDouble("energy-kcal_100g", 0.0).takeIf { it > 0.0 }?.times(4.184),
            n.optDouble("energy_100g", 0.0).takeIf { it > 0.0 }), pF, cF, fF, fiF) ?: 0.0

        return ScannedProduct(
            barcode = barcode,
            name = name,
            proteins100g = n.optDouble("proteins_100g", 0.0).toFloat(),
            carbs100g = n.optDouble("carbohydrates_100g", 0.0).toFloat(),
            fat100g = n.optDouble("fat_100g", 0.0).toFloat(),
            fiber100g = n.optDouble("fiber_100g", 0.0).toFloat(),
            energyKj100g = kj.toFloat(),
            sugars100g = n.opt("sugars_100g")?.let { n.optDouble("sugars_100g") }?.takeIf { !it.isNaN() }?.toFloat(),
            satFat100g = n.opt("saturated-fat_100g")?.let { n.optDouble("saturated-fat_100g") }?.takeIf { !it.isNaN() }?.toFloat(),
            salt100g = LabelDetail.saltOf(
                n.opt("salt_100g")?.let { n.optDouble("salt_100g") }?.takeIf { !it.isNaN() },
                n.opt("sodium_100g")?.let { n.optDouble("sodium_100g") }?.takeIf { !it.isNaN() }),
            packageG = qty?.first, liquid = qty?.second ?: false
        )
    }
}
