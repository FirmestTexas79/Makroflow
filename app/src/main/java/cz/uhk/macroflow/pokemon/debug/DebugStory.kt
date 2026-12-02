package cz.uhk.macroflow.pokemon.debug

import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.cave.CrystalColor
import cz.uhk.macroflow.pokemon.legend.LegendProgress
import cz.uhk.macroflow.pokemon.quests.QuestRegistry
import cz.uhk.macroflow.pokemon.story.DrakirraFinal
import cz.uhk.macroflow.pokemon.story.Finale
import cz.uhk.macroflow.pokemon.story.ForestNames
import cz.uhk.macroflow.pokemon.story.Lanterns
import cz.uhk.macroflow.pokemon.story.Masters
import cz.uhk.macroflow.pokemon.story.MemoryBook
import cz.uhk.macroflow.pokemon.story.NightShift
import cz.uhk.macroflow.pokemon.story.Ozvena
import cz.uhk.macroflow.pokemon.story.Signal
import cz.uhk.macroflow.pokemon.story.SlopeWater
import cz.uhk.macroflow.pokemon.story.TowerStory
import cz.uhk.macroflow.pokemon.story.Trpitel
import cz.uhk.macroflow.pokemon.story.Vendelin
import cz.uhk.macroflow.pokemon.story.Aftermath

/**
 * Vývojářské nástroje (jen debug build): úkoly a příběhové linky podle mapy, na které hráč stojí (docs/adr/0124).
 * Čistá data, pokryto testy. „Splnit fázi“ posune quest o jednu fázi (u příběhu bez questu nastaví další krok),
 * „Reset“ vrátí linku na začátek – quest z DB, příznaky příběhu, pomocné GamePrefs a předměty.
 */
object DebugStory {
    /** Krok příběhu bez questu: příznak v pořadí; [item] se zároveň dá do batohu (např. krystal). */
    data class Step(val key: String, val label: String, val item: String? = null)

    /** Zvláštní reset, který už má mapa vlastní (vrací i dekorace a předměty). */
    enum class Special { LEGEND, FOREST, GROVE, FENN }

    data class Line(
        val id: String,
        val title: String,
        val desc: String,
        val questId: String? = null,
        val steps: List<Step> = emptyList(),
        val resetFlags: Set<String> = emptySet(),
        /** Pomocné klíče v GamePrefs, které nejsou příznaky příběhu (den ulehnutí, viděné následky…). */
        val resetPrefs: Set<String> = emptySet(),
        val special: Special? = null
    ) {
        /** Index dalšího nesplněného kroku (bez questu), null = vše hotovo nebo linka nemá kroky. */
        fun nextStep(isSet: (String) -> Boolean): Step? = steps.firstOrNull { !isSet(it.key) }
        val canComplete: Boolean get() = questId != null || steps.isNotEmpty()
    }

    private fun quest(id: String, title: String, desc: String, flags: Set<String> = emptySet(), prefs: Set<String> = emptySet(),
                      special: Special? = null) =
        Line(id, title, desc, questId = id, resetFlags = flags, resetPrefs = prefs, special = special)

    val TOWN = quest(QuestRegistry.TOWN_INTRO_QUEST.id, "Gudwin · První kroky", "Úvodní úkol ve Městě.")
    val MEADOW = quest(QuestRegistry.MEADOW_QUEST.id, "Louka", "Úkoly keříku na Louce.")
    val MOUNTAINS = quest(QuestRegistry.MOUNTAINS_QUEST.id, "Král Mlsák", "Úkoly krále v Horách.")

    val LEGEND = Line("legend", "Krystaly a legenda", "Strážci, krystaly, svatyně na vrcholu a Drakirra nad Hvozdem.",
        steps = CrystalColor.entries.map { Step(LegendProgress.bossKey(it), "Strážce ${it.genitive.lowercase()} poražen") } +
            CrystalColor.entries.map { Step(LegendProgress.takenKey(it), "${it.label} v batohu", item = it.itemId) } +
            listOf(Step(LegendProgress.PLACED_KEY, "Krystaly vloženy do svatyně"), Step(LegendProgress.LEGEND_KEY, "Drakirra odletěla nad Hvozd")),
        special = Special.LEGEND)

    val FOREST = quest(QuestRegistry.FOREST_QUEST.id, "Srdce Hvozdu", "Mydrus, kletba Soulorda a Srdce Hvozdu.", special = Special.FOREST)
    val GROVE = quest(QuestRegistry.SECRET_GROVE_QUEST.id, "Zapomenutý háj", "Tajná linka za trním (i bdění u oltáře).", special = Special.GROVE)
    val MINES = quest(Vendelin.QUEST_ID, "Vendelín v Dolech", "Havíř Vendelín a kniha v Dolech.", flags = setOf(Vendelin.BOOK_SIGNED_KEY))
    val HUNFREY = quest(QuestRegistry.HUNFREY_QUEST.id, "Hunfrey u Brány", "Lišák s plánky na Nebeském průsmyku.")
    val FENN = quest(cz.uhk.macroflow.pokemon.story.Fenn.QUEST_ID, "Fenn · Ztichlý sad", "Noční quest se světlem mezi stromy.", special = Special.FENN)

    /** Kapitola V vede přes Ozvěnu, Arénu i celou Věž – reset ji vrátí celou. */
    val OZVENA = quest(Ozvena.QUEST_ID, "Kapitola V · Ozvěna a Věž",
        "Brann, Pamětní kniha, Pět Mistrů, Kalibrace a patra Věže. Reset vrátí celou kapitolu.",
        flags = setOf(Ozvena.BOOK_KEY) + MemoryBook.KEYS + Masters.KEYS + TowerStory.KEYS + cz.uhk.macroflow.pokemon.story.AbyssLift.RIDDEN_KEY)

    val MASTERS = Line("masters", "Pět Mistrů Arény", "Mistři jdou po sobě; splnění = poražený další Mistr.",
        steps = Masters.ALL.map { Step(Masters.flag(it.key), "${it.name} poražen(a)") },
        resetFlags = Masters.KEYS)

    val SIGNAL = quest(Signal.QUEST_ID, "Signál · Kesh", "Signální útes a lampa.", flags = Signal.KEYS)
    val LANTERNS = quest(Lanterns.QUEST_ID, "Cesta zpátky · lucerny", "Sedm luceren výprav napříč Hlubinou.", flags = Lanterns.KEYS)
    val NIGHT_SHIFT = quest(NightShift.QUEST_ID, "Noční směna · Orrin", "Pásky, cívky a ventil na Kořenovém mostě.", flags = NightShift.KEYS)
    val SLOPE_WATER = quest(SlopeWater.QUEST_ID, "Kořeny, které pijí", "Lať u svahu a jména z V7.", flags = SlopeWater.KEYS)
    val FOREST_NAMES = quest(ForestNames.QUEST_ID, "Jména v mlze", "Jmenovky v lese pod korunou a Gudwin.", flags = ForestNames.KEYS)

    val DRAKIRRA = Line("drakirra", "Drakirra na Prahu", "Poslední souboj s Drakirrou; otevře větev ke Kmeni.",
        steps = listOf(Step(DrakirraFinal.DEFEATED_KEY, "Drakirra poražena"), Step(DrakirraFinal.AFTER_SEEN_KEY, "Dohráno po souboji")),
        resetFlags = DrakirraFinal.KEYS)

    /** Bůh ve Stromu: splnění ho probudí i bez vyváženého dne, reset vrátí volbu konce i dohrané konce. */
    val TRPITEL = Line("trpitel", "Trpitel · bůh ve Stromu",
        "Probuzení a volba konce. Reset smaže zvolený i dohraný konec, Trpitel zase spí.",
        steps = listOf(Step(Trpitel.MET_KEY, "Trpitel probuzen")),
        resetFlags = Trpitel.KEYS + Finale.KEYS + Aftermath.SEEN_KEY, resetPrefs = setOf(Finale.LAY_DAY_KEY))

    val FINALE = Line("finale", "Střed kořenů · konce", "Poslední světlo a mechové lůžko. Reset smaže dohraný konec (volba u Trpitele zůstane).",
        steps = listOf(Step(Finale.ARRIVED_KEY, "Příchod do Středu")),
        resetFlags = Finale.KEYS + Aftermath.SEEN_KEY, resetPrefs = setOf(Finale.LAY_DAY_KEY))

    private val TOWER = BiomeType.entries.filter { it.name.startsWith("TOWER_") }.toSet()

    /** Linky pro mapu, na které hráč stojí (nejdřív ty, které na ní opravdu začínají). */
    fun linesFor(biome: BiomeType): List<Line> {
        val out = mutableListOf<Line>()
        when (biome) {
            BiomeType.TOWN -> out += TOWN
            BiomeType.MEADOW -> out += MEADOW
            BiomeType.MOUNTAINS, BiomeType.CAVE_OPEN, BiomeType.CAVE_MAZE -> { out += MOUNTAINS; out += LEGEND }
            BiomeType.FOREST -> { out += FOREST; out += LEGEND }
            BiomeType.HIDDEN_GROVE -> out += GROVE
            BiomeType.MINES -> out += MINES
            BiomeType.SKY_PASS -> { out += HUNFREY; out += LEGEND }
            BiomeType.QUIET_ORCHARD -> out += FENN
            BiomeType.OZVENA -> out += OZVENA
            BiomeType.ARENA_HALL -> { out += MASTERS; out += OZVENA }
            in TOWER -> out += OZVENA
            BiomeType.ROOT_SIGNAL -> out += SIGNAL
            BiomeType.ROOT_BRIDGE -> out += NIGHT_SHIFT
            BiomeType.ROOT_SLOPECAMP -> out += SLOPE_WATER
            BiomeType.ROOT_FOREST -> out += FOREST_NAMES
            BiomeType.ROOT_THRESHOLD -> out += DRAKIRRA
            BiomeType.ROOT_TRUNK -> out += TRPITEL
            BiomeType.ROOT_HEART -> { out += FINALE; out += TRPITEL }
            else -> {}
        }
        if (Lanterns.ALL.any { it.biome == biome.name } || biome == BiomeType.ROOT_SIGNAL) out += LANTERNS
        return out.distinctBy { it.id }
    }

    /** Všechny linky (pro testy a přehled). */
    val ALL: List<Line> get() = BiomeType.entries.flatMap { linesFor(it) }.distinctBy { it.id }
}
