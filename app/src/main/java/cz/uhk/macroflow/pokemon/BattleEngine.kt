package cz.uhk.macroflow.pokemon

import kotlin.math.floor
import kotlin.math.max
import kotlin.random.Random

enum class MakromonType {
    NORMAL, FIRE, WATER, GRASS, ELECTRIC, BUG, FLYING, GHOST, GROUND, PSYCHIC, DRAGON, POISON, FAIRY,
    /** Nové typy (docs/adr/0176): led a bojový. */
    ICE, FIGHTING
}

data class Move(
    val name: String,
    val type: MakromonType,
    val power: Int,
    val accuracy: Int,
    val maxPp: Int,
    var pp: Int = maxPp,
    val statEffect: StatEffect? = null,
    /** Stavový efekt (spánek, paralýza…) a jeho šance – viz pokemon/status. */
    val effect: cz.uhk.macroflow.pokemon.status.MoveEffect? = null,
    /** > 0 = útočí první bez ohledu na rychlost (QUICK ATTACK, AQUA JET…). */
    val priority: Int = 0,
    /** Kolik % způsobeného poškození si útočník vezme zpět do HP (GIGA DRAIN…). */
    val drain: Int = 0
) {
    /** Název, který vidí hráč (česky, docs/adr/0190); [name] zůstává klíčem v uložených datech. */
    val label: String get() = MoveNames.cz(name)

    /**
     * Efekt, se kterým souboj počítá: explicitní [effect], jinak starší [statEffect]
     * převedený na snížení útoku / obrany soupeře o 1 stupeň (100 %).
     */
    val fullEffect: cz.uhk.macroflow.pokemon.status.MoveEffect?
        get() = effect ?: when (statEffect) {
            StatEffect.LOWER_ENEMY_ATK -> cz.uhk.macroflow.pokemon.status.MoveEffect(cz.uhk.macroflow.pokemon.status.EffectKind.LOWER_ATK)
            StatEffect.LOWER_ENEMY_DEF -> cz.uhk.macroflow.pokemon.status.MoveEffect(cz.uhk.macroflow.pokemon.status.EffectKind.LOWER_DEF)
            null -> null
        }
}
enum class StatEffect { LOWER_ENEMY_ATK, LOWER_ENEMY_DEF }

data class Makromon(
    val name: String,
    val level: Int,
    val maxHp: Int,
    var currentHp: Int = maxHp,
    val attack: Int,
    val defense: Int,
    val speed: Int,
    val moves: List<Move>,
    var alive: Boolean = true,
    /** Typ druhu (docs/adr/0029); null = typ prvního útoku (dřívější chování). */
    val type: MakromonType? = null,
    /** Druhý typ druhu (docs/adr/0176); null = jen jeden typ. */
    val type2: MakromonType? = null,
    /** Schopnost druhu (docs/adr/0176). */
    val ability: Ability? = null
) {
    /** Typ pro výpočet účinnosti – s náhodnými útoky už nejde brát první útok. */
    val speciesType: MakromonType get() = type ?: moves.firstOrNull()?.type ?: MakromonType.NORMAL
}

enum class BattlePhase {
    INTRO, MAIN_MENU, FIGHT_MENU, ITEM_MENU,
    ANIMATING, TEXT_WAIT, BALL_THROW, BALL_WOBBLE,
    CAUGHT, ESCAPED, ENEMY_FAINTED, PLAYER_FAINTED
}

data class BattleState(
    var player: Makromon,
    var enemy: Makromon,
    var phase: BattlePhase = BattlePhase.INTRO,
    var ballCount: Int = 5,
    var textLine1: String = "",
    var textLine2: String = "",
    var enemyAtkMod: Float = 1.0f,
    var enemyDefMod: Float = 1.0f,
    var enemyVisible: Boolean = true,
    var caught: Boolean = false,
    // Shiny zatím zakomentováno – nemáme shiny sprity Makromonů
    // var isEnemyShiny: Boolean = false,
    // var isPlayerShiny: Boolean = false,
    var isEnemyShiny: Boolean = false,   // zachováno pro kompatibilitu, vždy false
    var isPlayerShiny: Boolean = false,  // zachováno pro kompatibilitu, vždy false
    var selectedBallId: String = "poke_ball",
    var introOffset: Float = 1.0f,
    var shinyAnimFrame: Int = 0,
    var wobbleCount: Int = 0,
    var wobbleDone: Int = 0,
    var captureSuccess: Boolean = false
)

object BattleEngine {

    fun initializeStatsForLevel(baseMakromon: Makromon, targetLevel: Int): Makromon {
        val newMaxHp = ((2 * baseMakromon.maxHp * targetLevel) / 100) + targetLevel + 10
        val newAttack  = ((2 * baseMakromon.attack * targetLevel) / 100) + 5
        val newDefense = ((2 * baseMakromon.defense * targetLevel) / 100) + 5
        val newSpeed   = ((2 * baseMakromon.speed * targetLevel) / 100) + 5
        return baseMakromon.copy(
            level = targetLevel,
            maxHp = newMaxHp,
            currentHp = newMaxHp,
            attack = newAttack,
            defense = newDefense,
            speed = newSpeed
        )
    }

    /**
     * Účinnost typů podle tabulky Pokémonů (jen typy, které Makromoni mají). 2 = super účinný,
     * 0.5 = málo účinný, 0 = bez účinku; co v tabulce není, je 1.
     */
    private val CHART: Map<MakromonType, Map<MakromonType, Float>> = run {
        val N = MakromonType.NORMAL; val F = MakromonType.FIRE; val W = MakromonType.WATER; val G = MakromonType.GRASS
        val E = MakromonType.ELECTRIC; val B = MakromonType.BUG; val FL = MakromonType.FLYING; val GH = MakromonType.GHOST
        val GR = MakromonType.GROUND; val PS = MakromonType.PSYCHIC; val D = MakromonType.DRAGON; val P = MakromonType.POISON
        val FA = MakromonType.FAIRY; val I = MakromonType.ICE; val FI = MakromonType.FIGHTING
        fun m(vararg p: Pair<MakromonType, Float>) = p.toMap()
        mapOf(
            N to m(GH to 0f),
            F to m(G to 2f, I to 2f, B to 2f, F to .5f, W to .5f, D to .5f),
            W to m(F to 2f, GR to 2f, W to .5f, G to .5f, D to .5f),
            E to m(W to 2f, FL to 2f, E to .5f, G to .5f, D to .5f, GR to 0f),
            G to m(W to 2f, GR to 2f, F to .5f, G to .5f, P to .5f, FL to .5f, B to .5f, D to .5f),
            I to m(G to 2f, GR to 2f, FL to 2f, D to 2f, F to .5f, W to .5f, I to .5f),
            FI to m(N to 2f, I to 2f, P to .5f, FL to .5f, PS to .5f, B to .5f, FA to .5f, GH to 0f),
            P to m(G to 2f, FA to 2f, P to .5f, GR to .5f, GH to .5f),
            GR to m(F to 2f, E to 2f, P to 2f, G to .5f, B to .5f, FL to 0f),
            FL to m(G to 2f, FI to 2f, B to 2f, E to .5f),
            PS to m(FI to 2f, P to 2f, PS to .5f),
            B to m(G to 2f, PS to 2f, F to .5f, FI to .5f, P to .5f, FL to .5f, GH to .5f, FA to .5f),
            GH to m(GH to 2f, PS to 2f, N to 0f),
            D to m(D to 2f, FA to 0f),
            FA to m(FI to 2f, D to 2f, F to .5f, P to .5f)
        )
    }

    fun getTypeEffectiveness(moveType: MakromonType, defenderType: MakromonType): Float =
        CHART[moveType]?.get(defenderType) ?: 1f

    /** Účinnost na Makromona: oba typy se násobí, levitace ruší zemní útoky (docs/adr/0176). */
    fun effectiveness(moveType: MakromonType, def: Makromon): Float {
        if (Abilities.immune(def, moveType)) return 0f
        return getTypeEffectiveness(moveType, def.speciesType) * (def.type2?.let { getTypeEffectiveness(moveType, it) } ?: 1f)
    }

    /**
     * Poškození útoku [mv] (síla [power], např. zdvojený HEX) s upravenými statistikami [atk] / [def]:
     * vzorec jako dřív × náhoda 0,85–1 × účinnost obou typů × STAB × schopnosti obou stran. Pevnost nechá 1 HP.
     */
    fun damage(att: Makromon, defender: Makromon, mv: Move, power: Int, atk: Int, def: Int, rnd: Random = Random.Default): Int {
        if (power == 0) return 0
        val eff = effectiveness(mv.type, defender)
        if (eff == 0f) return 0
        val base = ((2.0 * att.level / 5.0 + 2.0) * power * (atk.toDouble() / def.toDouble()) / 50.0 + 2.0)
        val rng = 0.85 + rnd.nextDouble() * 0.15
        val k = eff * Abilities.stab(att, mv) * Abilities.attackMult(att, mv, power, eff) * Abilities.defenseMult(defender, mv, eff)
        return Abilities.survive(defender, max(1, floor(base * rng * k).toInt()))
    }

    /** Efektivní rychlost: stupně rychlosti, paralýza, rozběh. */
    fun speedOf(m: Makromon, c: cz.uhk.macroflow.pokemon.status.Condition?): Float =
        m.speed * Abilities.speedMult(m.ability) * (c?.let { cz.uhk.macroflow.pokemon.status.StatusRules.speedMultiplier(it) } ?: 1f)

    /** Kdo táhne první: vyšší priorita útoku, pak rychlost, při shodě náhoda. */
    fun firstMover(aMove: Move?, aSpeed: Float, bMove: Move?, bSpeed: Float, rnd: Random = Random.Default): Boolean {
        val pa = aMove?.priority ?: 0; val pb = bMove?.priority ?: 0
        if (pa != pb) return pa > pb
        if (aSpeed != bSpeed) return aSpeed > bSpeed
        return rnd.nextBoolean()
    }

    fun calcDamage(level: Int, power: Int, atk: Int, def: Int, moveType: MakromonType, defenderType: MakromonType): Int {
        if (power == 0) return 0
        val base = ((2.0 * level / 5.0 + 2.0) * power * (atk.toDouble() / def.toDouble()) / 50.0 + 2.0)
        val rng = 0.85 + Random.nextDouble() * 0.15
        val typeMultiplier = getTypeEffectiveness(moveType, defenderType)
        if (typeMultiplier == 0f) return 0          // bez účinku
        return max(1, floor(base * rng * typeMultiplier).toInt())
    }

    fun calcCaptureResult(enemy: Makromon, multiplier: Float = 1.0f): Pair<Boolean, Int> {
        val hpFraction = enemy.currentHp.toDouble() / enemy.maxHp.toDouble()
        val catchRate = ((1.0 - hpFraction) * 220 + 20) * multiplier
        val catchInt = catchRate.toInt().coerceIn(0, 255)
        val success = Random.nextInt(256) < catchInt
        val wobbles = when {
            success        -> 3
            catchInt > 150 -> 2
            catchInt > 80  -> 1
            else           -> 0
        }
        return Pair(success, wobbles)
    }

    /**
     * Šance utéct z divokého setkání (docs/adr/0190). Dřív platil vzorec z Game Boye i s přetečením
     * `% 256`: při stejné rychlosti vycházelo ~24 % a rychlý soupeř skoro nešel setřást. Teď: rychlejší
     * nebo stejně rychlý Makromon uteče vždy, pomalejší má 60–90 % podle poměru rychlostí a každý
     * nepovedený pokus přidá 15 %. Bossové a trenéři se řeší zvlášť – z nich utéct nejde vůbec.
     */
    fun escapeChance(playerSpeed: Int, enemySpeed: Int, failedTries: Int = 0): Double {
        if (playerSpeed >= enemySpeed) return 1.0
        val ratio = playerSpeed.coerceAtLeast(0).toDouble() / enemySpeed.coerceAtLeast(1)
        return (0.6 + 0.3 * ratio + 0.15 * failedTries.coerceAtLeast(0)).coerceAtMost(1.0)
    }

    fun tryEscape(playerSpeed: Int, enemySpeed: Int, failedTries: Int = 0, roll: Double = Random.nextDouble()): Boolean =
        roll < escapeChance(playerSpeed, enemySpeed, failedTries)

    /**
     * Náhodný útok s PP. Čistě stavový útok nepoužije, když by nic neudělal
     * (cíl už hlavní stav má, nebo je už zmatený).
     */
    fun enemyChooseMove(
        enemy: Makromon,
        target: cz.uhk.macroflow.pokemon.status.Condition? = null,
        self: cz.uhk.macroflow.pokemon.status.Condition? = null
    ): Move {
        val available = enemy.moves.filter { it.pp > 0 }
        if (available.isEmpty()) return enemy.moves[0]
        val useful = available.filter { mv ->
            val e = mv.fullEffect
            val k = e?.kind
            val S = cz.uhk.macroflow.pokemon.status.StatStages
            if (mv.power > 0 || e == null || target == null) true
            else if (k == cz.uhk.macroflow.pokemon.status.EffectKind.CONFUSE) !target.confused
            else if (k == cz.uhk.macroflow.pokemon.status.EffectKind.FLINCH) true
            // Snížení/zvýšení statistik jen do limitu −6 / +6
            else if (k == cz.uhk.macroflow.pokemon.status.EffectKind.LOWER_ATK) target.atkStage > S.MIN
            else if (k == cz.uhk.macroflow.pokemon.status.EffectKind.LOWER_DEF) target.defStage > S.MIN
            else if (k == cz.uhk.macroflow.pokemon.status.EffectKind.RAISE_ATK) (self?.atkStage ?: 0) < S.MAX
            else if (k == cz.uhk.macroflow.pokemon.status.EffectKind.RAISE_DEF) (self?.defStage ?: 0) < S.MAX
            else if (k == cz.uhk.macroflow.pokemon.status.EffectKind.RAISE_SPD) (self?.spdStage ?: 0) < S.MAX
            else if (k == cz.uhk.macroflow.pokemon.status.EffectKind.LOWER_SPD) target.spdStage > S.MIN
            else if (k == cz.uhk.macroflow.pokemon.status.EffectKind.HEAL) enemy.currentHp * 2 < enemy.maxHp
            else target.major == null
        }
        return (useful.ifEmpty { available }).random()
    }
}

object BattleFactory {

    // ── SDÍLENÉ ÚTOKY ─────────────────────────────────────────────────
    // Hodnoty jsou v katalogu Moves.kt (docs/adr/0176); tady jen pojmenované zkratky.

    // NORMAL
    fun attackTackle()       = Moves.get("TACKLE")
    fun attackScratch()      = Moves.get("SCRATCH")
    fun attackSlash()        = Moves.get("SLASH")
    fun attackGrowl()        = Moves.get("GROWL")
    fun attackHarden()       = Moves.get("HARDEN")
    fun attackTailWhip()     = Moves.get("TAIL WHIP")
    fun attackLeer()         = Moves.get("LEER")
    fun attackQuickAttack()  = Moves.get("QUICK ATTACK")
    fun attackSlam()         = Moves.get("SLAM")
    fun attackBite()         = Moves.get("BITE")
    fun attackCrunch()       = Moves.get("CRUNCH")
    fun attackSmokescreen()  = Moves.get("SMOKESCREEN")
    fun attackHyperFang()    = Moves.get("HYPER FANG")
    fun attackFuryAttack()   = Moves.get("FURY ATTACK")

    // FIRE
    fun attackEmber()        = Moves.get("EMBER")
    fun attackFireFang()     = Moves.get("FIRE FANG")
    fun attackFlamethrower() = Moves.get("FLAMETHROWER")
    fun attackFireBlast()    = Moves.get("FIRE BLAST")
    fun attackHeatWave()     = Moves.get("HEAT WAVE")

    // WATER
    fun attackWaterGun()     = Moves.get("WATER GUN")
    fun attackWaterPulse()   = Moves.get("WATER PULSE")
    fun attackHydroPump()    = Moves.get("HYDRO PUMP")
    fun attackAquaTail()     = Moves.get("AQUA TAIL")
    fun attackBubbleBeam()   = Moves.get("BUBBLE BEAM")

    // GRASS
    fun attackVineWhip()     = Moves.get("VINE WHIP")
    fun attackRazorLeaf()    = Moves.get("RAZOR LEAF")
    fun attackSeedBomb()     = Moves.get("SEED BOMB")
    fun attackSolarBeam()    = Moves.get("SOLAR BEAM")
    fun attackLeafBlade()    = Moves.get("LEAF BLADE")
    fun attackSleepPowder()  = Moves.get("SLEEP POWDER")

    // GHOST
    fun attackShadowBall()   = Moves.get("SHADOW BALL")
    fun attackShadowPunch()  = Moves.get("SHADOW PUNCH")
    fun attackLick()         = Moves.get("LICK")
    fun attackNightShade()   = Moves.get("NIGHT SHADE")
    fun attackHex()          = Moves.get("HEX")

    // FAIRY
    fun attackDazzlingGleam() = Moves.get("DAZZL.GLEAM")
    fun attackMoonblast()     = Moves.get("MOONBLAST")
    // CHARM sníží útok o 2 stupně („sharply“)
    fun attackCharm()         = Moves.get("CHARM")
    fun attackPlayRough()     = Moves.get("PLAY ROUGH")
    fun attackBabyDollEyes()  = Moves.get("BABY-DOLL")

    // DRAGON
    fun attackDragonClaw()   = Moves.get("DRAGON CLAW")
    fun attackDragonBreath() = Moves.get("DRAGONBREATH")
    fun attackDragonPulse()  = Moves.get("DRAGON PULSE")
    fun attackOutrage()      = Moves.get("OUTRAGE")

    // GROUND
    fun attackSandAttack()   = Moves.get("SAND ATTACK")
    fun attackMudSlap()      = Moves.get("MUD-SLAP")
    fun attackDig()          = Moves.get("DIG")
    fun attackEarthquake()   = Moves.get("EARTHQUAKE")

    // PSYCHIC
    fun attackPsychic()      = Moves.get("PSYCHIC")
    fun attackHypnosis()     = Moves.get("HYPNOSIS")

    // ELECTRIC
    fun attackThunderShock() = Moves.get("THUNDER SHOCK")
    fun attackThunderbolt()  = Moves.get("THUNDERBOLT")

    // POISON
    fun attackPoisonSting()  = Moves.get("POISON STING")
    fun attackSludgeBomb()   = Moves.get("SLUDGE BOMB")

    // STAVOVÉ ÚTOKY (bez zranění, jen efekt)
    fun attackToxic()        = Moves.get("TOXIC")
    fun attackConfuseRay()   = Moves.get("CONFUSE RAY")
    fun attackWillOWisp()    = Moves.get("WILL-O-WISP")

    // BUG
    fun attackStringShot()   = Moves.get("STRING SHOT")

    // FLYING
    fun attackGust()         = Moves.get("GUST")
    fun attackWingAttack()   = Moves.get("WING ATTACK")

    // ── DRUHY ─────────────────────────────────────────────────────────
    // Statistiky, útoky a všechno ostatní o druzích je v registru species/Species.kt (docs/adr/0067).

    /** Základní (level 1) Makromon podle čísla v Makrodexu; neznámé číslo → Spirra. */
    fun createById(id: String): Makromon = cz.uhk.macroflow.pokemon.species.SpeciesRegistry.create(id)

    /** Násobič šance chycení – těžší Makromoni mají nižší hodnotu. */
    fun catchMultiplier(makromon: Makromon): Float =
        cz.uhk.macroflow.pokemon.species.SpeciesRegistry.byName(makromon.name)?.catchRate ?: 1f

    /** Číslo Makrodexu strážců (makrodexId u nich vrací druh, z něhož berou statistiky). */
    val GUARDIAN_DEX: Map<String, String> by lazy {
        cz.uhk.macroflow.pokemon.species.SpeciesRegistry.ALL.filter { it.guardianOf != null }.associate { it.name to it.id }
    }

    /** Číslo Makrodexu druhu (u strážců druh, z něhož berou statistiky); neznámé jméno → "000". */
    fun makrodexId(makromon: Makromon): String =
        cz.uhk.macroflow.pokemon.species.SpeciesRegistry.byName(makromon.name)?.let { it.guardianOf ?: it.id } ?: "000"

    /** Název obrázku, např. "makromon_18_drakirra"; neznámý druh → ic_home. Chybějící soubor řeší volající. */
    fun drawableName(makromon: Makromon): String =
        cz.uhk.macroflow.pokemon.species.SpeciesRegistry.byName(makromon.name)?.sprite ?: "ic_home"

}