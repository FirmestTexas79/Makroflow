package cz.uhk.macroflow.pokemon.daily

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Karta „Další dnešní odměny“ na stránce Denní v deníku (docs/adr/0205): kolik z denních limitů Makrosvěta
 * už padlo a co ještě jde dnes získat. Jen čte existující počítadla, limity nemění. Čistý Kotlin, pokryto testy.
 */
object DailyRewards {

    enum class Kind { RANKED, GHOSTS, SPARRING, RAID, GOALS }

    data class Input(
        val hasMakromon: Boolean,
        val rankedPaid: Int,
        val rankedMax: Int,
        val ghostsPaid: Int,
        val ghostsMax: Int,
        val sparringUsed: Int,
        val sparringMax: Int,
        val inParty: Boolean,
        val raidUsed: Int,
        val raidBase: Int,
        val raidTrainingBonus: Int,
        val trainedToday: Boolean,
        /** Denní cíle za XP v pořadí, jak se mají vypsat: popisek → splněno dnes. */
        val goals: List<Pair<String, Boolean>>
    )

    data class Row(
        val kind: Kind,
        val title: String,
        /** Vpravo: „3 / 5“, „–“ bez party. */
        val count: String,
        val note: String,
        /** Dnes už nic dalšího nedá (řádek zešedne). */
        val exhausted: Boolean,
        /** Ještě nejde hrát (bez Makromona) – klepnutí nic neotevře. */
        val locked: Boolean = false
    )

    fun rows(i: Input): List<Row> {
        val noMon = "Až budeš mít Makromona"
        val rankedLeft = (i.rankedMax - i.rankedPaid).coerceAtLeast(0)
        val ghostsLeft = (i.ghostsMax - i.ghostsPaid).coerceAtLeast(0)
        val sparLeft = (i.sparringMax - i.sparringUsed).coerceAtLeast(0)
        val raidMax = i.raidBase + if (i.trainedToday) i.raidTrainingBonus else 0
        val raidLeft = (raidMax - i.raidUsed).coerceAtLeast(0)
        val goalsDone = i.goals.count { it.second }
        val missing = i.goals.filter { !it.second }.map { it.first }

        return listOf(
            if (!i.hasMakromon) Row(Kind.RANKED, "Hodnocené souboje", "–", noMon, exhausted = false, locked = true)
            else Row(Kind.RANKED, "Hodnocené souboje", "${i.rankedPaid.coerceAtMost(i.rankedMax)} / ${i.rankedMax}",
                if (rankedLeft > 0) "Mince ještě za ${wins(rankedLeft)} v aréně"
                else "Mince dnes vyčerpané, body do žebříčku se počítají dál", exhausted = rankedLeft == 0),

            if (!i.hasMakromon) Row(Kind.GHOSTS, "Duchové v aréně", "–", noMon, exhausted = false, locked = true)
            else Row(Kind.GHOSTS, "Duchové v aréně", "${i.ghostsPaid.coerceAtMost(i.ghostsMax)} / ${i.ghostsMax}",
                if (ghostsLeft > 0) "Mince ještě za ${wins(ghostsLeft)} nad duchy hráčů"
                else "Mince za duchy dnes vyčerpané", exhausted = ghostsLeft == 0),

            if (!i.hasMakromon) Row(Kind.SPARRING, "Sparing s Gudwinem", "–", noMon, exhausted = false, locked = true)
            else Row(Kind.SPARRING, "Sparing s Gudwinem", "${i.sparringUsed.coerceAtMost(i.sparringMax)} / ${i.sparringMax}",
                if (sparLeft > 0) "Ve Městě, prohra nic nestojí – dnes ještě $sparLeft×"
                else "Dnes už jste si dali, Gudwin čeká zítra", exhausted = sparLeft == 0),

            if (!i.inParty) Row(Kind.RAID, "Nájezd party", "–",
                "Nájezd jde jen s partou – klepni a přidej se", exhausted = false)
            else Row(Kind.RAID, "Nájezd party", "${i.raidUsed.coerceAtMost(raidMax)} / $raidMax",
                when {
                    raidLeft == 0 && !i.trainedToday -> "Pokusy vyčerpané – trénink dnes přidá ještě ${i.raidTrainingBonus}"
                    raidLeft == 0 -> "Pokusy dnes vyčerpané"
                    !i.trainedToday -> "Zbývá ${attempts(raidLeft)}, trénink dnes přidá ${i.raidTrainingBonus}"
                    else -> "Zbývá ${attempts(raidLeft)} (i s bonusem za trénink)"
                }, exhausted = raidLeft == 0 && i.trainedToday),

            Row(Kind.GOALS, "XP za denní cíle", "$goalsDone / ${i.goals.size}",
                if (missing.isEmpty()) "Všechny cíle dnes splněné" else "Chybí: " + missing.joinToString(", "),
                exhausted = missing.isEmpty())
        )
    }

    fun footer(coins: Int, xp: Int): String =
        if (coins <= 0 && xp <= 0) "Dnes zatím nic získáno" else "Dnes získáno: ${coinsLabel(coins)} a $xp XP"

    /** „7 h 48 min“ do půlnoci (kdy se limity vrací). */
    fun resetIn(now: LocalDateTime): String {
        val left = Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay())
        return "${left.toHours()} h ${left.toMinutes() % 60} min"
    }

    fun coinsLabel(n: Int) = "$n " + when { n == 1 -> "mince"; n in 2..4 -> "mince"; else -> "mincí" }
    private fun wins(n: Int) = "$n " + when { n == 1 -> "výhru"; n in 2..4 -> "výhry"; else -> "výher" }
    private fun attempts(n: Int) = "$n " + when { n == 1 -> "pokus"; n in 2..4 -> "pokusy"; else -> "pokusů" }
}

/**
 * Součet mincí a XP získaných za den (docs/adr/0205). Uložené jako „2026-12-18|145|38“; při prvním zápisu
 * v novém dni se předchozí den odloží jako „minulý“ – z něj je zpráva při prvním otevření Makrosvěta.
 */
object DailyTally {

    data class Day(val date: String, val coins: Int, val xp: Int) {
        val empty get() = coins <= 0 && xp <= 0
    }

    fun parse(s: String?): Day? {
        val p = s?.split('|') ?: return null
        if (p.size != 3) return null
        return Day(p[0], p[1].toIntOrNull() ?: return null, p[2].toIntOrNull() ?: return null)
    }

    fun format(d: Day) = "${d.date}|${d.coins}|${d.xp}"

    /** Dnešní součet (jiné datum = dnes zatím nula). */
    fun today(stored: String?, today: LocalDate): Day =
        parse(stored)?.takeIf { it.date == today.toString() } ?: Day(today.toString(), 0, 0)

    /** Přičte [coins] a [xp]; vrací (nový dnešní záznam, minulý den). */
    fun add(stored: String?, prev: String?, today: LocalDate, coins: Int, xp: Int): Pair<String, String?> {
        val cur = parse(stored)
        return if (cur != null && cur.date == today.toString())
            format(cur.copy(coins = cur.coins + coins.coerceAtLeast(0), xp = cur.xp + xp.coerceAtLeast(0))) to prev
        else
            format(Day(today.toString(), coins.coerceAtLeast(0), xp.coerceAtLeast(0))) to
                (cur?.takeIf { !it.empty && it.date < today.toString() }?.let { format(it) } ?: prev)
    }

    /** Poslední den před dneškem, kdy něco padlo (pro zprávu), nebo null. */
    fun lastDay(stored: String?, prev: String?, today: LocalDate): Day? =
        parse(stored)?.takeIf { !it.empty && it.date < today.toString() }
            ?: parse(prev)?.takeIf { !it.empty && it.date < today.toString() }

    /** Zpráva při prvním otevření Makrosvěta v novém dni. */
    fun recap(d: Day, today: LocalDate): String {
        val date = LocalDate.parse(d.date)
        val whenLabel = if (date == today.minusDays(1)) "Včera" else "Minule (${date.dayOfMonth}. ${date.monthValue}.)"
        return "$whenLabel: ${DailyRewards.coinsLabel(d.coins)} a ${d.xp} XP. Denní limity jsou zase na začátku."
    }
}
