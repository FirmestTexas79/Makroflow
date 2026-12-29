package cz.uhk.macroflow.training.log

/** Který cvik je v tréninku otevřený a který přijde po něm (docs/adr/0207, čistý Kotlin, pokryto testy). */
object SessionFocus {

    /** Rozdělaný cvik = ten s poslední sérií; na začátku tréninku první. */
    fun pick(ids: List<String>, lastLogged: String?): String? = lastLogged?.takeIf { it in ids } ?: ids.firstOrNull()

    /** Další ještě nezačatý cvik po [current], pak od začátku (přeskočený kvůli obsazenému stroji); null = vše začato. */
    fun next(ids: List<String>, started: Set<String>, current: String): String? {
        val i = ids.indexOf(current)
        return (ids.drop(i + 1) + ids.take(i.coerceAtLeast(0))).firstOrNull { it !in started }
    }
}
