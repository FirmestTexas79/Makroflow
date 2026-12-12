package cz.uhk.macroflow.pokemon.legend

import cz.uhk.macroflow.pokemon.cave.CrystalColor

/**
 * Zvláštní souboje příběhu krystalů (čistý Kotlin, pokryto testy). Podklady v docs/adr/0014.
 *
 * * Strážci jeskyní (lvl 12) hlídají krystal – dokud nepadnou, krystal nejde vzít.
 * * Legenda na vrcholu Hor (lvl 80) se probudí po vložení obou krystalů. Nedá se porazit
 *   (HP neklesne pod 1), hráče porazí a uletí – tím se otevře brána dál.
 *
 * Ani jeden nejde chytit a z žádného se nedá utéct.
 */
enum class SpecialBattle(
    val id: String,
    /** Číslo v Makrodexu (sprite makromon_NN_jmeno). */
    val makromonId: String,
    val level: Int,
    val kind: Kind,
    /** Krystal, který strážce hlídá (u legendy null). */
    val crystal: CrystalColor?,
    /** Drawable spritu (strážce stojí na mapě před oltářem). */
    val spriteName: String,
    /** Příznak příběhu, který výhra nastaví (StoryFlags) – krystaly mají vlastní bossKey. */
    val winKey: String? = null,
    /** Vlastní jméno strážce (jinak jméno Makromona [makromonId]); sprite je makromon_NN_<jméno>. */
    val displayName: String? = null,
    /** Druh, jehož statistiky a útoky strážce používá (null = [makromonId]). */
    val statsFrom: String? = null,
    /** Spoutaný (Objekt 019): řetězy berou útok a rychlost. */
    val chained: Boolean = false
) {
    // vodní liška u podzemního jezírka (docs/adr/0063) – statistiky a útoky Serpfina, vlastní sprite
    BOSS_BLUE("boss_blue", "035", 12, Kind.BOSS, CrystalColor.BLUE, "makromon_35_aquavulp", displayName = "AQUAVULP", statsFrom = "021"),
    // ohnivý lev s korunou v hlubinách dolu (docs/adr/0056) – statistiky a útoky Ignarotha, vlastní sprite
    BOSS_RED("boss_red", "034", 12, Kind.BOSS, CrystalColor.RED, "makromon_34_ignileo", displayName = "IGNILEO", statsFrom = "003"),
    LEGEND_PEAK("legend_peak", "019", 80, Kind.LEGEND, null, "makromon_19_drakirra"),           // drak z vrcholu
    // pán Rudé hniloby v kořenech Starého dubu (docs/adr/0045)
    FOREST_ROT("forest_rot", "026", 13, Kind.BOSS, null, "makromon_26_soulord",
        winKey = cz.uhk.macroflow.pokemon.story.ForestHeart.ROT_DEFEATED_KEY),
    // Objekt 019 (docs/adr/0104): Řád předvede v Aréně spoutanou Drakirru; jde porazit, ne chytit
    OBJEKT_019("objekt_019", "019", 30, Kind.BOSS, null, "makromon_19_drakirra",
        winKey = cz.uhk.macroflow.pokemon.story.TowerStory.OBJ019_KEY, chained = true),
    // Práh v Lese pod korunou (docs/adr/0106): Drakirra bez řetězů zastoupí cestu ke kmeni – poslední souboj před Trpitelem
    DRAKIRRA_FINAL("drakirra_final", "019", 40, Kind.BOSS, null, "makromon_19_drakirra",
        winKey = cz.uhk.macroflow.pokemon.story.DrakirraFinal.DEFEATED_KEY),
    // Přátelský sparing s Gudwinem ve Městě (docs/adr/0177): level podle tvého Makromona, útoky všech typů, prohra nebolí
    GUDWIN_SPARRING("gudwin_sparring", "030", 5, Kind.SPARRING, null, "makromon_30_gudwin");

    /** SPARRING = přátelský souboj: level podle hráče, po prohře žádná smrt postavy. */
    enum class Kind { BOSS, LEGEND, SPARRING }

    val friendly: Boolean get() = kind == Kind.SPARRING

    /** Z jakého druhu se staví statistiky souboje. */
    val statsId: String get() = statsFrom ?: makromonId

    val canCatch: Boolean get() = false
    val canRun: Boolean get() = false

    /** Úvodní hláška místo „WILD X APPEARED!“ (max. 23 znaků na řádek). */
    fun appearLines(name: String): Pair<String, String> = when {
        this == FOREST_ROT -> "$name ROSE FROM" to "THE ROTTEN ROOTS!"
        chained -> "$name LIES" to "BOUND IN CHAINS!"
        this == DRAKIRRA_FINAL -> "$name BARS" to "THE WAY TO THE TREE!"
        friendly -> "$name WANTS A" to "FRIENDLY SPAR!"
        kind == Kind.BOSS -> "GUARDIAN $name" to "BLOCKS THE WAY!"
        else -> "LEGENDARY $name" to "HAS AWAKENED!"
    }

    /** Legendu nelze porazit: HP po zásahu neklesne pod 1. */
    fun clampEnemyHp(hp: Int): Int = if (kind == Kind.LEGEND) maxOf(1, hp) else hp

    /** Hlášky, když hráč zkusí hodit ball nebo utéct. */
    val noCatchLines: Pair<String, String>
        get() = when (kind) {
            Kind.LEGEND -> "IT DEFLECTED" to "THE BALL!"
            Kind.SPARRING -> "GUDWIN LAUGHED:" to "NOT TODAY, FRIEND!"
            else -> "THE GUARDIAN" to "SWATTED THE BALL!"
        }
    val noRunLines: Pair<String, String>
        get() = if (friendly) "GUDWIN: FINISH" to "THE SPAR FIRST!" else "THERE IS" to "NO ESCAPE!"

    /** Konec souboje s legendou (hráčův Makromon padl): legenda odletí. */
    fun fleeLines(name: String): List<Pair<String, String>> =
        listOf("$name LET OUT" to "A MIGHTY ROAR!", "$name FLEW AWAY" to "OVER THE FOREST!")

    companion object {
        /** Klíč v GamePrefs: souboj, který se má spustit místo divokého setkání. */
        const val PREF = "SPECIAL_BATTLE"

        fun from(id: String?): SpecialBattle? = entries.firstOrNull { it.id == id }

        fun guardianOf(crystal: CrystalColor): SpecialBattle = entries.first { it.crystal == crystal }
    }
}

/**
 * Přátelský sparing s Gudwinem (docs/adr/0177). Gudwin si pamatuje každého hráče, který tu kdy byl, a s ním i útoky
 * všech jejich Makromonů – v souboji proto střídá útoky všech typů. Třikrát denně; prohra nic nestojí.
 */
object Sparring {
    const val PER_DAY = 3
    private const val DAY = "SPARRING_DAY"
    private const val COUNT = "SPARRING_COUNT"

    /** Jeden útok každého typu (a pár Gudwinových vlastních). */
    val MOVES = listOf("BODY SLAM", "FLAMETHROWER", "SURF", "ENERGY BALL", "THUNDERBOLT", "ICE BEAM", "BRICK BREAK",
        "SLUDGE BOMB", "EARTH POWER", "AIR SLASH", "PSYCHIC", "SHADOW BALL", "DRAGON PULSE", "DAZZL.GLEAM",
        "STRING SHOT", "LULLABY", "SLACK OFF")

    fun moves(): List<cz.uhk.macroflow.pokemon.Move> = MOVES.map { cz.uhk.macroflow.pokemon.Moves.get(it) }

    /** Level Gudwina: stejný jako tvůj Makromon (aspoň 5). */
    fun level(playerLevel: Int): Int = playerLevel.coerceIn(5, cz.uhk.macroflow.pokemon.PokemonLevelCalc.MAX_LEVEL)

    fun leftToday(prefs: android.content.SharedPreferences, today: String): Int =
        if (prefs.getString(DAY, null) != today) PER_DAY else (PER_DAY - prefs.getInt(COUNT, 0)).coerceAtLeast(0)

    fun use(prefs: android.content.SharedPreferences, today: String) {
        val n = if (prefs.getString(DAY, null) != today) 0 else prefs.getInt(COUNT, 0)
        prefs.edit().putString(DAY, today).putInt(COUNT, n + 1).apply()
    }
}
