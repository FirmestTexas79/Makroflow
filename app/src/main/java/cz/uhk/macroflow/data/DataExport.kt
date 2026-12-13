package cz.uhk.macroflow.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import cz.uhk.macroflow.training.exercises.ExerciseLibrary
import java.io.File
import java.io.OutputStream
import java.time.LocalDate
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Export vlastních dat do CSV v ZIPu (docs/adr/0172): jídlo, trénink, ranní check-iny, voda, kroky, míry.
 * Pro přenositelnost dat (GDPR čl. 20), vlastní analýzu v Excelu a podklady k diplomce.
 * CSV podle RFC 4180 (čárka, desetinná tečka, uvozovky), UTF-8 s BOM, aby Excel poznal diakritiku.
 */
object DataExport {

    /** Jedna tabulka: název souboru, hlavička a řádky (hodnoty už jako text). */
    data class Table(val file: String, val header: List<String>, val rows: List<List<String>>)

    fun cell(v: String): String =
        if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v

    fun num(v: Number?): String = when (v) {
        null -> ""
        is Float -> if (v.isNaN()) "" else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
        is Double -> if (v.isNaN()) "" else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
        else -> v.toString()
    }

    fun csv(t: Table): String = buildString {
        append('﻿')
        append(t.header.joinToString(",") { cell(it) }).append("\r\n")
        t.rows.forEach { r -> append(r.joinToString(",") { cell(it) }).append("\r\n") }
    }

    /** Tabulky z dat (čistá funkce – testovaná). */
    fun tables(
        food: List<ConsumedSnackEntity>, sets: List<WorkoutSetEntity>, checkIns: List<CheckInEntity>,
        water: List<WaterEntity>, steps: List<StepsEntity>, metrics: List<BodyMetricsEntity>
    ): List<Table> = listOf(
        Table("jidlo.csv", listOf("datum", "cas", "nazev", "gramy", "kcal", "bilkoviny_g", "sacharidy_g", "tuky_g", "vlaknina_g",
            "cukry_g", "nasycene_tuky_g", "sul_g", "kontext"),
            food.sortedWith(compareBy({ it.date }, { it.time }, { it.timestamp })).map {
                listOf(it.date, it.time, it.name, num(it.grams), it.calories.toString(), num(it.p), num(it.s), num(it.t), num(it.fiber),
                    num(it.sugar), num(it.satFat), num(it.salt), it.mealContext)
            }),
        Table("trenink.csv", listOf("datum", "cvik_id", "cvik", "vaha_kg", "opakovani", "rir", "druh_serie", "pomale_spousteni", "sablona", "stitky"),
            sets.sortedWith(compareBy({ it.date }, { it.createdAt })).map {
                listOf(it.date, it.exerciseId, ExerciseLibrary.byId(it.exerciseId)?.name ?: "", num(it.weightKg), it.reps.toString(),
                    it.rir.toString(), it.kind, if (it.slowEccentric) "1" else "0", it.template ?: "",
                    cz.uhk.macroflow.training.log.SetTag.decode(it.tags).joinToString(" ") { t -> t.label })
            }),
        Table("checkin.csv", listOf("datum", "vaha_kg", "energie", "spanek", "hlad", "nalada"),
            checkIns.sortedBy { it.date }.map {
                listOf(it.date, num(it.weight), it.energyLevel.toString(), it.sleepQuality.toString(), it.hungerLevel.toString(), it.mood)
            }),
        Table("voda.csv", listOf("datum", "cas_ms", "ml"),
            water.sortedBy { it.timestamp }.map { listOf(it.date, it.timestamp.toString(), it.amountMl.toString()) }),
        Table("kroky.csv", listOf("datum", "kroky"), steps.sortedBy { it.date }.map { listOf(it.date, it.count.toString()) }),
        Table("miry.csv", listOf("datum", "krk_cm", "hrudnik_cm", "biceps_cm", "predlokti_cm", "pas_cm", "bricho_cm", "stehno_cm", "lytko_cm"),
            metrics.sortedBy { it.date }.map {
                listOf(it.date, num(it.neck), num(it.chest), num(it.bicep), num(it.forearm), num(it.waist), num(it.abdomen), num(it.thigh), num(it.calf))
            })
    )

    fun writeZip(tables: List<Table>, out: OutputStream) {
        ZipOutputStream(out).use { z ->
            tables.forEach { t ->
                z.putNextEntry(ZipEntry(t.file)); z.write(csv(t).toByteArray(Charsets.UTF_8)); z.closeEntry()
            }
            z.putNextEntry(ZipEntry("README.txt"))
            z.write(README.toByteArray(Charsets.UTF_8)); z.closeEntry()
        }
    }

    private const val README = "Export dat z aplikace Makroflow.\r\n" +
        "Soubory jsou CSV (čárka, desetinná tečka, UTF-8). V Excelu: Data → Z textu/CSV.\r\n" +
        "jidlo.csv – zapsaná jídla; trenink.csv – série; checkin.csv – ranní hlášení; voda.csv; kroky.csv; miry.csv – obvody těla.\r\n" +
        "Herní data (Makromoni, předměty) export neobsahuje.\r\n"

    /** Blokující – volat z Dispatchers.IO. Vrací soubor v cache (sdílí se přes FileProvider). */
    fun build(ctx: Context): File {
        val db = AppDatabase.getDatabase(ctx)
        val t = tables(db.consumedSnackDao().getAllConsumedSync(), db.workoutDao().getAllSync(), db.checkInDao().getAllCheckInsSync(),
            db.waterDao().getAllWaterSync(), db.stepsDao().getAllStepsSync(), db.bodyMetricsDao().getAllSync())
        val dir = File(ctx.cacheDir, "export").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val file = File(dir, "makroflow-data-${LocalDate.now()}.zip")
        file.outputStream().use { writeZip(t, it) }
        return file
    }

    fun shareIntent(ctx: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Makroflow – export dat")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }.let { Intent.createChooser(it, "Uložit nebo poslat export") }
    }
}
