package cz.uhk.macroflow.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "snacks")
data class SnackEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val weight: String,
    val p: Float,
    val s: Float,
    val t: Float,
    val isPre: Boolean,
    val energyKj: Float,
    val fiber: Float,
    // Detail z etikety (docs/adr/0155): gramy na porci, null = neznámé
    val sugar: Float? = null,
    val satFat: Float? = null,
    val salt: Float? = null,
    /** Mikroživiny na porci jako JSON {"ca_mg":120,…} – zatím jen ukládané (docs/adr/0155). */
    val micros: String? = null,
    /** Oblíbená – hvězdička (docs/adr/0162); oblíbené jsou všude první. */
    @androidx.room.ColumnInfo(defaultValue = "0") val isFavorite: Boolean = false
)