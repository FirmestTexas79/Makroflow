package cz.uhk.macroflow.training.plan

import cz.uhk.macroflow.training.body.TrainingMuscles
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Silový týden na stránce Plán (docs/adr/0143) – čistá data pro plánovač a list „Co budeš cvičit?“.
 * Klíče typů a dnů jsou stejné jako v TrainingPrefs („type_Monday“ = push / pull / legs / full / rest).
 */
object PowerWeek {

    data class Type(val key: String, val label: String, val color: Long, val pastel: Long)

    val TYPES: List<Type> = listOf(
        Type("push", "Push", 0xFF606C38, 0xFFA9C98B),
        Type("pull", "Pull", 0xFFDDA15E, 0xFFF5BC8A),
        Type("legs", "Nohy", 0xFFBC6C25, 0xFFF0A59B),
        Type("full", "Celé tělo", 0xFF5C4033, 0xFFD9C2A7),
        Type("rest", "Volno", 0xFFB8B49A, 0xFFECE9D8)
    )

    fun type(key: String?): Type = TYPES.firstOrNull { it.key == key?.lowercase() } ?: TYPES.last()

    /** Anglické klíče dnů v TrainingPrefs, pondělí první. */
    val DAY_KEYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    val DAY_SHORT = listOf("PO", "ÚT", "ST", "ČT", "PÁ", "SO", "NE")
    val DAY_LONG = listOf("Pondělí", "Úterý", "Středa", "Čtvrtek", "Pátek", "Sobota", "Neděle")

    fun monday(today: LocalDate): LocalDate = today.with(DayOfWeek.MONDAY)

    fun dates(today: LocalDate): List<LocalDate> = (0L..6L).map { monday(today).plusDays(it) }

    /** „30. 11. – 6. 12.“ */
    fun range(today: LocalDate): String = dates(today).let { "${short(it.first())} – ${short(it.last())}" }

    fun short(d: LocalDate) = "${d.dayOfMonth}. ${d.monthValue}."

    /** Hlavní partie typu („prsa · přední ramena · triceps“), volno má vlastní větu. */
    fun muscles(key: String?): String {
        val m = TrainingMuscles.of(key).filterValues { it >= TrainingMuscles.PRIMARY }.keys
        return if (m.isEmpty()) "Regenerace – sval roste v klidu" else m.joinToString(" · ") { it.label.lowercase() }
    }

    /** Partie na jeden řádek týdne: jen celá slova, zbytek ukáže postava vedle (docs/adr/0207). */
    fun musclesShort(key: String?, max: Int = 32): String {
        val parts = muscles(key).split(" · ")
        return (parts.size downTo 1).map { parts.take(it).joinToString(" · ") }.firstOrNull { it.length <= max } ?: parts.first()
    }

    /** Souhrn týdne: „3 tréninky · 4 dny volna“. */
    fun summary(types: List<String?>): String {
        val n = types.count { type(it).key != "rest" }
        val rest = types.size - n
        fun cz(k: Int, one: String, few: String, many: String) = "$k " + when (k) { 1 -> one; in 2..4 -> few; else -> many }
        return when {
            n == 0 -> "Zatím nic naplánováno"
            rest == 0 -> cz(n, "trénink", "tréninky", "tréninků") + " · bez volna"
            else -> cz(n, "trénink", "tréninky", "tréninků") + " · " + cz(rest, "den volna", "dny volna", "dní volna")
        }
    }

    /** Kolikrát je v týdnu který silový typ (bez volna), v pořadí TYPES. */
    fun counts(types: List<String?>): List<Pair<Type, Int>> =
        TYPES.dropLast(1).map { t -> t to types.count { type(it).key == t.key } }.filter { it.second > 0 }
}
