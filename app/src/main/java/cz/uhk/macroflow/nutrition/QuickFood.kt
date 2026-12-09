package cz.uhk.macroflow.nutrition

import cz.uhk.macroflow.data.SnackEntity
import cz.uhk.macroflow.energy.FoodEnergy

/**
 * Rychlé přidání jídla odkudkoli (docs/adr/0155, fáze 3) – logika bez Androidu.
 *
 * Bez dotazu: oblíbené (hvězdička, docs/adr/0162), pod nimi nejčastěji zapisované (bez oblíbených).
 * S dotazem: shody ve špajzce (oblíbené první), pod nimi katalog (bez toho, co už ve špajzce je).
 */
object QuickFood {

    const val FREQUENT = 8
    const val PANTRY_HITS = 12

    sealed interface Row {
        data class Header(val kind: Kind, val count: Int) : Row
        /** [food] != null = položka z katalogu (ještě neuložená). */
        data class Item(val snack: SnackEntity, val food: FoodCatalog.Food? = null) : Row
        object Footer : Row
    }

    enum class Kind(val emoji: String, val title: String) {
        FAVORITES("⭐", "Oblíbené"),
        FREQUENT("🔥", "Nejčastěji"),
        PANTRY("🧺", "Ve špajzce"),
        CATALOG("📖", "Z katalogu")
    }

    /**
     * [pantry] už seřazená podle oblíbenosti (DAO „smart“ dotaz), [usage] = kolikrát byla potravina zapsaná.
     * Duplicitní názvy ze špajzky se ukážou jednou.
     */
    fun rows(pantry: List<SnackEntity>, usage: Map<String, Int>, query: String, catalog: List<FoodCatalog.Food>): List<Row> {
        val unique = pantry.distinctBy { SnackCatalog.normalize(it.name) to it.weight }
        val out = mutableListOf<Row>()
        if (query.isBlank()) {
            val favs = unique.filter { it.isFavorite }
            if (favs.isNotEmpty()) {
                out += Row.Header(Kind.FAVORITES, favs.size)
                favs.forEach { out += Row.Item(it) }
            }
            val rest = unique.filter { !it.isFavorite }
            val used = rest.filter { (usage[it.name] ?: 0) > 0 }.sortedByDescending { usage[it.name] ?: 0 }
            val top = (used + if (favs.isEmpty()) rest.filter { it !in used } else emptyList()).take(FREQUENT)
            if (top.isNotEmpty()) {
                out += Row.Header(if (used.isNotEmpty()) Kind.FREQUENT else Kind.PANTRY, top.size)
                top.forEach { out += Row.Item(it) }
            }
            return out
        }
        val hits = unique.filter { SnackCatalog.matches(it, query) }.sortedByDescending { it.isFavorite }.take(PANTRY_HITS)
        if (hits.isNotEmpty()) {
            out += Row.Header(Kind.PANTRY, hits.size)
            hits.forEach { out += Row.Item(it) }
        }
        val fresh = FoodCatalog.withoutPantry(catalog, pantry.map { it.name })
        if (fresh.isNotEmpty()) {
            out += Row.Header(Kind.CATALOG, fresh.size)
            fresh.forEach { out += Row.Item(FoodCatalog.toSnack(it), it) }
            out += Row.Footer
        }
        return out
    }

    /** Naskenovaný produkt jako položka na 100 g (k zápisu nebo uložení do špajzky). */
    fun fromScan(p: ScannedProduct): SnackEntity = SnackEntity(
        name = p.name, weight = "100g",
        p = p.proteins100g, s = p.carbs100g, t = p.fat100g, fiber = p.fiber100g,
        isPre = false,
        energyKj = p.energyKj100g.takeIf { it > 0f } ?: FoodEnergy.kj(p.proteins100g, p.carbs100g, p.fat100g, p.fiber100g),
        sugar = p.sugars100g, satFat = p.satFat100g, salt = p.salt100g
    )
}
