package cz.uhk.macroflow.pokemon.raid

import cz.uhk.macroflow.pokemon.BattleEngine
import cz.uhk.macroflow.pokemon.BattleFactory
import cz.uhk.macroflow.pokemon.Makromon
import cz.uhk.macroflow.pokemon.MakromonType
import cz.uhk.macroflow.pokemon.Move
import cz.uhk.macroflow.pokemon.status.EffectKind
import cz.uhk.macroflow.pokemon.status.MoveEffect
import java.time.LocalDate
import java.time.temporal.IsoFields

/** Boss raidu party (docs/adr/0175). [aoe] je silný útok na celý tým po „nádechu“. */
enum class RaidBoss(
    val id: String,
    val label: String,
    val sprite: String,
    /** Druh, z něhož se berou statistiky těla. */
    val statsFrom: String,
    val type: MakromonType,
    /** Scéna lokace (drawable-nodpi). */
    val scene: String,
    /** Barva světla bosse – okraj siluet týmu, záře. */
    val light: Int,
    val place: String,
    val chargeLine: String,
    private val single: () -> List<Move>,
    private val aoeMove: () -> Move
) {
    IGNILEO("ignileo", "Ignileo", "makromon_34_ignileo", "003", MakromonType.FIRE, "raid_volcano", 0xFFFF8A2A.toInt(),
        "Srdce vulkánu", "nabírá žár z magmatu…",
        { listOf(BattleFactory.attackFireFang(), BattleFactory.attackFlamethrower(), BattleFactory.attackBite()) },
        { Move("ERUPTION", MakromonType.FIRE, 95, 100, 99, effect = MoveEffect(EffectKind.BURN, 20)) }),
    AQUAVULP("aquavulp", "Aquavulp", "makromon_35_aquavulp", "021", MakromonType.WATER, "raid_peak", 0xFF9AD8FF.toInt(),
        "Vrchol ledových hor", "nasává mrazivý vítr…",
        { listOf(BattleFactory.attackAquaTail(), BattleFactory.attackWaterPulse(), BattleFactory.attackBite()) },
        { Move("BLIZZARD", MakromonType.WATER, 95, 100, 99, effect = MoveEffect(EffectKind.LOWER_ATK, 30)) }),
    VESSAN("vessan", "Vessan", "makromon_49_vessan", "049", MakromonType.NORMAL, "raid_tavern", 0xFFFFC870.toInt(),
        "Stará hospoda", "zvedá nad hlavu sud…",
        { listOf(BattleFactory.attackSlam(), BattleFactory.attackCrunch(), BattleFactory.attackHyperFang()) },
        { Move("BARREL CRASH", MakromonType.NORMAL, 100, 100, 99, effect = MoveEffect(EffectKind.LOWER_DEF, 30)) }),
    /** Tajný boss: vzpomínka na Trpitele v Kmeni – jen pro ty, kdo zvolili konec (docs/adr/0175). Celá animovaná postava. */
    TRPITEL("trpitel", "Trpitel", "", "019", MakromonType.GHOST, "root_trunk", 0xFF7AE8FF.toInt(),
        "Kmen", "zatíná všech šest rukou do ratiště kopí…",
        { listOf(BattleFactory.attackShadowBall(), BattleFactory.attackPsychic(), BattleFactory.attackCrunch()) },
        { Move("SEALING SPEAR", MakromonType.GHOST, 110, 100, 99, effect = MoveEffect(EffectKind.LOWER_DEF, 40)) });

    /** Tajný boss – vidí ho jen hráč, který zvolil konec. */
    val secret get() = this == TRPITEL

    fun moves() = single()
    fun aoe() = aoeMove()
}

/** Pravidla raidu – čistá logika, pokrytá testy. Vyvážení v konstantách. */
object Raid {
    const val UNITS_PER_BODY = 1000
    const val UNITS_PER_MEMBER = 3000
    const val MIN_MEMBERS = 2
    const val ROUNDS = 8
    const val DAILY_ATTEMPTS = 2
    const val TRAINING_BONUS = 1
    /** Tělo bosse = HP druhu × (BODY_BASE + BODY_PER_FIGHTER × bojovníci). */
    const val BODY_BASE = 4
    const val BODY_PER_FIGHTER = 3
    const val LEVEL_OVER = 3

    /** Boss týdne podle ISO čísla týdne: Ignileo, Aquavulp, Vessan a každý čtvrtý týden tajná vzpomínka na Trpitele. */
    fun bossFor(day: LocalDate): RaidBoss = RaidBoss.entries[day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) % RaidBoss.entries.size]

    /** Zámek Trpitele (zvolený konec). Vypnutý, dokud hrají jen testeři – zapnout před vydáním. */
    const val SECRET_LOCK_ENABLED = false

    /** Do vzpomínky na Trpitele smí jen ten, kdo u něj zvolil konec; ostatní vidí jen, že se v temnotě něco hýbe. */
    fun canEnter(boss: RaidBoss, endingChosen: Boolean, locked: Boolean = SECRET_LOCK_ENABLED) = !locked || !boss.secret || endingChosen

    const val DARKNESS = "V temnotě se něco hýbe…"

    fun maxHp(members: Int) = UNITS_PER_MEMBER * maxOf(MIN_MEMBERS, members)

    /** Fáze 0–3 podle zbývajícího HP party (75 / 50 / 25 %). */
    fun phase(remaining: Int, max: Int): Int {
        if (max <= 0) return 0
        val f = remaining.toDouble() / max
        return when { f > 0.75 -> 0; f > 0.50 -> 1; f > 0.25 -> 2; else -> 3 }
    }

    fun attemptsToday(trained: Boolean) = DAILY_ATTEMPTS + if (trained) TRAINING_BONUS else 0

    /** Tělo bosse pro hráče s vedoucím Makromonem na [leadLevel] a [fighters] bojovníky (ty + duchové). */
    fun body(boss: RaidBoss, leadLevel: Int, fighters: Int): Makromon {
        val level = (leadLevel + LEVEL_OVER).coerceIn(8, 100)
        val base = BattleEngine.initializeStatsForLevel(BattleFactory.createById(boss.statsFrom), level)
        val hp = base.maxHp * (BODY_BASE + BODY_PER_FIGHTER * fighters.coerceIn(1, 6))
        // boss má jen svůj typ a žádnou schopnost druhu – raid je navržený na jeden typ (docs/adr/0176)
        return base.copy(name = boss.label.uppercase(), maxHp = hp, currentHp = hp, moves = boss.moves(), type = boss.type, type2 = null, ability = null)
    }

    /** Zranění těla převedené na jednotky HP party (celé tělo = 1000). */
    fun units(damage: Int, bodyHp: Int): Int =
        if (bodyHp <= 0) 0 else (damage.toLong() * UNITS_PER_BODY / bodyHp).toInt().coerceIn(0, UNITS_PER_BODY)

    /** HP druhu (jednotka pro popálení / otravu bosse): tělo / násobek. */
    fun dotUnit(bodyHp: Int, fighters: Int) = bodyHp / (BODY_BASE + BODY_PER_FIGHTER * fighters.coerceIn(1, 6)) / 16
}
