package cz.uhk.macroflow.pokemon.evolution

import cz.uhk.macroflow.pokemon.MakromonType
import cz.uhk.macroflow.pokemon.Move
import cz.uhk.macroflow.pokemon.status.EffectKind

/**
 * Učení útoku po evoluci (docs/adr/0064). Hráč se vždy rozhoduje sám: naučit, nebo ne,
 * a když už má čtyři útoky, který z nich zapomene. Nic se neděje samo. Čistý Kotlin, testy v MoveLearningTest.
 */
object MoveLearning {

    const val MAX_MOVES = 4

    enum class Situation {
        /** Útok už umí – není co řešit. */
        ALREADY_KNOWN,
        /** Má volné místo – po potvrzení se útok přidá. */
        FREE_SLOT,
        /** Má plno – musí vybrat, který útok zapomene. */
        MUST_REPLACE
    }

    fun situation(current: List<String>, new: String): Situation = when {
        current.any { it.equals(new, ignoreCase = true) } -> Situation.ALREADY_KNOWN
        current.size < MAX_MOVES -> Situation.FREE_SLOT
        else -> Situation.MUST_REPLACE
    }

    /** Přidá útok na volné místo (při plné sadě nic nezmění). */
    fun learn(current: List<String>, new: String): List<String> =
        if (situation(current, new) == Situation.FREE_SLOT) current + new else current

    /** Nahradí útok na [index] novým; pořadí ostatních zůstane. */
    fun replace(current: List<String>, index: Int, new: String): List<String> {
        require(index in current.indices) { "index $index mimo ${current.size} útoků" }
        if (situation(current, new) == Situation.ALREADY_KNOWN) return current
        return current.toMutableList().also { it[index] = new }
    }

    /** Výsledek povýšení: nová sada, co se rovnou naučil, co čeká (plná sada – vymění se v Kapse). */
    data class LevelUp(val moves: List<String>, val learned: List<String>, val waiting: List<String>)

    /**
     * Po povýšení (docs/adr/0176): útoky z roadmapy mezi starým a novým levelem se naučí do volných míst,
     * při plné sadě čekají – hráč si je vymění v Kapse (útoky a roadmapa).
     */
    fun onLevelUp(speciesId: String, oldLevel: Int, newLevel: Int, current: List<String>): LevelUp {
        val fresh = cz.uhk.macroflow.pokemon.wild.MovePool.newBetween(speciesId, oldLevel, newLevel)
            .filter { n -> current.none { it.equals(n, ignoreCase = true) } }
        val moves = current.toMutableList(); val learned = mutableListOf<String>(); val waiting = mutableListOf<String>()
        for (n in fresh) if (moves.size < MAX_MOVES) { moves += n; learned += n } else waiting += n
        return LevelUp(moves, learned, waiting)
    }

    /** Totéž přímo na chyceném Makromonovi (změní [m].moveListStr); vrací výsledek pro oznámení. */
    fun applyLevelUp(m: cz.uhk.macroflow.pokemon.CapturedMakromonEntity, oldLevel: Int): LevelUp {
        val current = cz.uhk.macroflow.pokemon.wild.MovePool.resolve(m.moveListStr,
            cz.uhk.macroflow.pokemon.BattleFactory.createById(m.makromonId).moves).map { it.name }
        val r = onLevelUp(m.makromonId, oldLevel, m.level, current)
        if (r.learned.isNotEmpty() || m.moveListStr.isBlank()) m.moveListStr = r.moves.joinToString(",")
        return r
    }

    /** Krátké oznámení pro hráče; null = nic nového. */
    fun notice(r: LevelUp): String? = when {
        r.learned.isEmpty() && r.waiting.isEmpty() -> null
        r.waiting.isEmpty() -> "Naučil se: " + r.learned.joinToString(", ") { cz.uhk.macroflow.pokemon.MoveNames.cz(it) }
        else -> (if (r.learned.isNotEmpty()) "Naučil se: " + r.learned.joinToString(", ") { cz.uhk.macroflow.pokemon.MoveNames.cz(it) } + " · " else "") +
            "Může se naučit: " + r.waiting.joinToString(", ") { cz.uhk.macroflow.pokemon.MoveNames.cz(it) } + " (Kapsa → Útoky)"
    }

    /** Typ útoku česky (štítek na kartě útoku). */
    fun typeLabel(t: MakromonType): String = when (t) {
        MakromonType.NORMAL -> "NORMÁLNÍ"; MakromonType.FIRE -> "OHEŇ"; MakromonType.WATER -> "VODA"
        MakromonType.GRASS -> "TRÁVA"; MakromonType.ELECTRIC -> "ELEKTRO"; MakromonType.BUG -> "HMYZ"
        MakromonType.FLYING -> "LÉTAVÝ"; MakromonType.GHOST -> "DUCH"; MakromonType.GROUND -> "ZEMĚ"
        MakromonType.PSYCHIC -> "PSYCHO"; MakromonType.DRAGON -> "DRAK"; MakromonType.POISON -> "JED"
        MakromonType.FAIRY -> "VÍLA"; MakromonType.ICE -> "LED"; MakromonType.FIGHTING -> "BOJOVÝ"
    }

    /** Co útok udělá navíc (prázdné = jen poškození). */
    fun effectText(m: Move): String {
        val e = m.fullEffect ?: return if (m.power == 0) "Bez poškození." else ""
        val chance = if (e.chance in 1..99) " (${e.chance} %)" else ""
        val stages = if (e.stages > 1) " o ${e.stages} stupně" else ""
        return when (e.kind) {
            EffectKind.SLEEP -> "Uspí soupeře$chance."
            EffectKind.PARALYZE -> "Ochromí soupeře$chance."
            EffectKind.POISON -> "Otráví soupeře$chance."
            EffectKind.BURN -> "Popálí soupeře$chance."
            EffectKind.CONFUSE -> "Zmate soupeře$chance."
            EffectKind.FLINCH -> "Soupeř se může zaleknout$chance."
            EffectKind.LOWER_ATK -> "Sníží soupeři útok$stages$chance."
            EffectKind.LOWER_DEF -> "Sníží soupeři obranu$stages$chance."
            EffectKind.RAISE_ATK -> "Zvýší si útok$stages."
            EffectKind.RAISE_DEF -> "Zvýší si obranu$stages."
            EffectKind.LOWER_SPD -> "Zpomalí soupeře$stages$chance."
            EffectKind.RAISE_SPD -> "Zrychlí se$stages$chance."
            EffectKind.HEAL -> "Doplní si polovinu HP."
        }
    }

    /** Celý popis útoku: efekt, přednost, vysátí HP. */
    fun fullText(m: Move): String = listOfNotNull(
        effectText(m).ifEmpty { null },
        "Útočí vždy první.".takeIf { m.priority > 0 },
        "Vrátí ${m.drain} % poškození do HP.".takeIf { m.drain > 0 }
    ).joinToString(" ")
}
