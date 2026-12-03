package cz.uhk.macroflow.pokemon.skills

import cz.uhk.macroflow.pokemon.balls.Makroball

/**
 * Ocenění Makrosvěta (docs/adr/0037): speciální úspěchy v deníku, každé má svůj obrázek.
 * Čistý Kotlin – definice, výpočet postupu i pixel art; pokryto testy.
 */
enum class AwardCategory(val label: String) {
    GENERAL("Všeobecné"), CATCHING("Chytání"), CRAFTING("Výroba"), HARVESTING("Pěstování"),
    MINING("Těžba"), LOGGING("Kácení"), BUG_CATCHING("Chytání hmyzu"),
    // Region 2 a 3 (docs/adr/0137)
    ORCHARD("Sadařství"), FISHING("Rybaření"), ARCHAEOLOGY("Archeologie"),
    /** docs/adr/0144 */
    HERBALISM("Bylinkářství"), JOURNEY("Výprava"),
    /** docs/adr/0145 */
    COOKING("Vaření"),
    /** docs/adr/0147 */
    ROOTCRAFT("Kořenářství")
}

/** Obtížnost = barva medaile. */
enum class AwardTier(val label: String) { BRONZE("Bronzové"), SILVER("Stříbrné"), GOLD("Zlaté"), PLATINUM("Platinové") }

/** Co hra ví o hráči – sbírá AwardStore, vyhodnocuje [Awards]. */
data class AwardFacts(
    val questTasks: Int = 0,
    val dailyClaimed: Int = 0,
    val skillLevels: Map<Skill, Int> = emptyMap(),
    val visitedForest: Boolean = false,
    val caught: Int = 0,
    val shinyCaught: Int = 0,
    val legendCaught: Int = 0,
    val speciesCaught: Int = 0,
    val speciesTotal: Int = 1,
    val teamSize: Int = 0,
    val crafted: Int = 0,
    val equipsFilled: Int = 0,
    val accessFilled: Int = 0,
    val harvested: Int = 0,
    val harvestedBlack: Int = 0,
    val plotsOpen: Int = 2,
    /** Celkem vytěžené / pokácené kusy podle suroviny (itemId). */
    val gathered: Map<String, Int> = emptyMap(),
    // ── region 2 a 3 (docs/adr/0137) ──
    /** Nastavené příznaky příběhu (GamePrefs). */
    val flags: Set<String> = emptySet(),
    /** Vykopané nálezy a jejich kvalita. */
    val finds: Map<Artifact, Quality> = emptyMap(),
    /** Axlu oživen u lebky Prastarého. */
    val revived: Boolean = false,
    /** Kolik vrcholů Stromu II (velmistr) má hráč odemčeno. */
    val grandMasters: Int = 0,
    /** Ranky objevených jídel v hostinci (docs/adr/0145). */
    val dishRanks: List<Int> = emptyList()
) {
    val totalLevel: Int get() = Skill.entries.sumOf { skillLevels[it] ?: 1 }
    fun level(s: Skill) = skillLevels[s] ?: 1
    fun got(r: Resource) = gathered[r.itemId] ?: 0
    fun count(keys: Collection<String>) = keys.count { it in flags }
    fun has(key: String) = if (key in flags) 1 else 0
    val maxLevel: Int get() = Skill.entries.maxOf { level(it) }
}

/** Příznaky, ze kterých se počítají ocenění Výpravy (const → bez inicializace map a Androidu). */
object AwardKeys {
    val REGION2 = listOf(
        cz.uhk.macroflow.pokemon.cave.AshPlain.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.QuietOrchard.VISITED_KEY,
        cz.uhk.macroflow.pokemon.cave.EchoCanyon.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.OzvenaCity.VISITED_KEY,
        cz.uhk.macroflow.pokemon.cave.MistyLake.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.SandTomb.VISITED_KEY,
        cz.uhk.macroflow.pokemon.cave.Swamp.VISITED_KEY)
    val HLUBINA = listOf(
        cz.uhk.macroflow.pokemon.cave.RootCamp.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.RootWatch.VISITED_KEY,
        cz.uhk.macroflow.pokemon.cave.RootSlopeCamp.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.RootSignal.VISITED_KEY,
        cz.uhk.macroflow.pokemon.cave.RootBridge.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.RootNameless.VISITED_KEY,
        cz.uhk.macroflow.pokemon.cave.RootTemple.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.RootForest.VISITED_KEY,
        cz.uhk.macroflow.pokemon.cave.RootThreshold.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.RootTrunk.VISITED_KEY,
        cz.uhk.macroflow.pokemon.cave.RootHeart.VISITED_KEY)
    val MASTERS = listOf("rhenna", "odran", "misk", "taddeo", "kalibrator").map { "master_beaten_$it" }
    val TOWER_SECRETS = listOf(
        cz.uhk.macroflow.pokemon.story.TowerStory.MEASURE_KEY, cz.uhk.macroflow.pokemon.story.TowerStory.ICE_KEY,
        cz.uhk.macroflow.pokemon.story.TowerStory.FAIRY_KEY, cz.uhk.macroflow.pokemon.story.TowerStory.OFFICE_KEY,
        cz.uhk.macroflow.pokemon.story.TowerStory.HIDEOUT_KEY, cz.uhk.macroflow.pokemon.story.TowerStory.ABYSS_KEY)
    const val OBJ019 = cz.uhk.macroflow.pokemon.story.TowerStory.OBJ019_KEY
    const val DRAKIRRA = cz.uhk.macroflow.pokemon.story.DrakirraFinal.DEFEATED_KEY
    val ENDINGS = listOf("konec_kopi_dohran", "konec_kveteni_dohran", "konec_prani_dohran", "konec_probuzeni_dohran")
}

/** Symbol v medaili. */
enum class AwardSymbol { BALL, SHINY, CROWN, DEX, TEAM, SCROLL, TROPHY, FOREST, STAR, SEED, BERRY_GREEN, BERRY_BLACK, PLOT, SHIRT, RING, ENERGY,
    ORE_COPPER, ORE_SILVER, ORE_GOLD, LOG_OAK, LOG_BIRCH, LOG_MAPLE, BALL_KREATIN,
    BUG_SPARK, BUG_CRYSTAL, BUG_MAGMA,
    // region 2 a 3 (docs/adr/0137)
    FRUIT_APPLE, FRUIT_PEAR, FRUIT_ORANGE, FISH_PERCH, FISH_TROUT, FISH_GRAYLING,
    GATE, MASK, CHAIN, ROOT, DRAGON, HEART, SKULL, BONE, BRUSH, MOON, TOWER,
    // Bylinkářství (docs/adr/0144)
    HERB_PEATMOSS, HERB_MARIGOLD, HERB_GLOWCAP, HERB_WISPBLOOM,
    // Vaření (docs/adr/0145)
    DISH_BREAD, DISH_FEAST, DISH_KING,
    // Kořenářství (docs/adr/0147)
    ROOT_HAIR, ROOT_GLOWTUBER, ROOT_HEARTSHOOT }

data class Award(
    val id: String,
    val category: AwardCategory,
    val tier: AwardTier,
    val title: String,
    val description: String,
    val target: Int,
    val symbol: AwardSymbol,
    val value: (AwardFacts) -> Int
) {
    /** user_items „award_<id>“ = den splnění (dny od 1970), 0 = zatím ne. */
    val itemId: String get() = "award_$id"
}

object Awards {
    private fun a(id: String, c: AwardCategory, t: AwardTier, title: String, desc: String, target: Int, s: AwardSymbol, v: (AwardFacts) -> Int) =
        Award(id, c, t, title, desc, target, s, v)

    private val G = AwardCategory.GENERAL
    private val C = AwardCategory.CATCHING
    private val CR = AwardCategory.CRAFTING
    private val H = AwardCategory.HARVESTING
    private val M = AwardCategory.MINING
    private val L = AwardCategory.LOGGING
    private val BG = AwardCategory.BUG_CATCHING
    private val O = AwardCategory.ORCHARD
    private val F = AwardCategory.FISHING
    private val A = AwardCategory.ARCHAEOLOGY
    private val HB = AwardCategory.HERBALISM
    private val J = AwardCategory.JOURNEY
    private val CK = AwardCategory.COOKING
    private val RC = AwardCategory.ROOTCRAFT
    private val B = AwardTier.BRONZE
    private val S = AwardTier.SILVER
    private val Gd = AwardTier.GOLD
    private val P = AwardTier.PLATINUM

    val ALL: List<Award> = listOf(
        // ── Všeobecné ──
        a("tasks_10", G, B, "Pomocník", "Splň 10 fází příběhových úkolů.", 10, AwardSymbol.SCROLL) { it.questTasks },
        a("tasks_25", G, S, "Hrdina Makrosvěta", "Splň 25 fází příběhových úkolů.", 25, AwardSymbol.SCROLL) { it.questTasks },
        a("daily_10", G, B, "Každý den kousek", "Vyzvedni odměnu za 10 denních úkolů.", 10, AwardSymbol.TROPHY) { it.dailyClaimed },
        a("daily_100", G, Gd, "Neúnavný", "Vyzvedni odměnu za 100 denních úkolů.", 100, AwardSymbol.TROPHY) { it.dailyClaimed },
        a("forest", G, B, "Do Hvozdu", "Najdi cestu do Hvozdu nad loukou.", 1, AwardSymbol.FOREST) { if (it.visitedForest) 1 else 0 },
        a("level_25", G, S, "Všeuměl", "Dosáhni celkového levelu 25 ve všech dovednostech.", 25, AwardSymbol.STAR) { it.totalLevel },
        a("level_100", G, P, "Mistr Makrosvěta", "Dosáhni celkového levelu 100.", 100, AwardSymbol.STAR) { it.totalLevel },
        a("mastery_51", G, Gd, "Za hranicí mistra", "Dosáhni levelu 51 v jakékoli dovednosti – otevře se Strom II.", 51, AwardSymbol.MOON) { it.maxLevel },
        a("grandmaster", G, P, "Velmistr", "Odemkni vrchol Stromu II v jakékoli dovednosti.", 1, AwardSymbol.CROWN) { it.grandMasters },

        // ── Chytání ──
        a("catch_1", C, B, "První úlovek", "Chyť svého prvního Makromona.", 1, AwardSymbol.BALL) { it.caught },
        a("catch_50", C, S, "Sběratel", "Chyť 50 Makromonů.", 50, AwardSymbol.BALL) { it.caught },
        a("catch_500", C, Gd, "Lovec legend", "Chyť 500 Makromonů.", 500, AwardSymbol.BALL_KREATIN) { it.caught },
        a("species_all", C, P, "Celý Makrodex", "Chyť každý druh Makromona.", -1, AwardSymbol.DEX) { it.speciesCaught },
        a("legend_1", C, Gd, "Legenda v ballu", "Chyť svého prvního legendárního Makromona.", 1, AwardSymbol.CROWN) { it.legendCaught },
        a("shiny_1", C, S, "Třpytka", "Chyť svého prvního shiny Makromona.", 1, AwardSymbol.SHINY) { it.shinyCaught },
        a("shiny_100", C, P, "Shiny lovec", "Chyť 100 shiny Makromonů.", 100, AwardSymbol.SHINY) { it.shinyCaught },
        a("team_6", C, Gd, "Plná parta", "Měj v týmu šest Makromonů.", 6, AwardSymbol.TEAM) { it.teamSize },

        // ── Výroba ──
        a("craft_10", CR, B, "Učeň", "Vyrob 10 Makroballů.", 10, AwardSymbol.BALL) { it.crafted },
        a("craft_100", CR, S, "Tovaryš", "Vyrob 100 Makroballů.", 100, AwardSymbol.ENERGY) { it.crafted },
        a("outfit", CR, Gd, "Oblečený do posledního švu", "Měj nasazený celý set oblečení (přilba, hrudní plát, kalhoty, boty).", 4, AwardSymbol.SHIRT) { it.equipsFilled },
        a("accessories", CR, Gd, "Třpytivý", "Měj plné všechny sloty doplňků (talisman, přívěsek, oba prsteny).", 4, AwardSymbol.RING) { it.accessFilled },

        // ── Pěstování ──
        a("harvest_10", H, B, "Zahrádkář", "Sklízej na záhonech – nasbírej 10 bobulí.", 10, AwardSymbol.BERRY_GREEN) { it.harvested },
        a("harvest_250", H, S, "Sadař", "Nasbírej na záhonech 250 bobulí.", 250, AwardSymbol.BERRY_GREEN) { it.harvested },
        a("harvest_black", H, Gd, "Černé zlato", "Sklidíš 10 černozlatých bobulí.", 10, AwardSymbol.BERRY_BLACK) { it.harvestedBlack },
        a("plots_4", H, S, "Opravář", "Odemkni ve stromu Pěstování oba zbývající záhony.", 4, AwardSymbol.PLOT) { it.plotsOpen },

        // ── Těžba ──
        a("copper_100", M, B, "Měďák", "Vytěž 100 kusů měděné rudy.", 100, AwardSymbol.ORE_COPPER) { it.got(Resource.ORE_COPPER) },
        a("silver_50", M, S, "Stříbrná žíla", "Vytěž 50 kusů stříbrné rudy.", 50, AwardSymbol.ORE_SILVER) { it.got(Resource.ORE_SILVER) },
        a("gold_25", M, Gd, "Zlatokop", "Vytěž 25 kusů zlaté rudy.", 25, AwardSymbol.ORE_GOLD) { it.got(Resource.ORE_GOLD) },
        a("mining_20", M, P, "Mistr horník", "Dosáhni levelu 20 v Těžbě.", 20, AwardSymbol.STAR) { it.level(Skill.MINING) },

        // ── Kácení ──
        a("oak_100", L, B, "Dubový", "Pokácej 100 dubových polen.", 100, AwardSymbol.LOG_OAK) { it.got(Resource.LOG_OAK) },
        a("birch_50", L, S, "Březí", "Pokácej 50 březových polen.", 50, AwardSymbol.LOG_BIRCH) { it.got(Resource.LOG_BIRCH) },
        a("maple_25", L, Gd, "Javorník", "Pokácej 25 javorových polen.", 25, AwardSymbol.LOG_MAPLE) { it.got(Resource.LOG_MAPLE) },
        a("logging_20", L, P, "Mistr dřevorubec", "Dosáhni levelu 20 v Kácení.", 20, AwardSymbol.STAR) { it.level(Skill.LOGGING) },

        // ── Chytání hmyzu (docs/adr/0049) ──
        a("spark_100", BG, B, "Světluška", "Chyť síťkou 100 jiskřivek.", 100, AwardSymbol.BUG_SPARK) { it.got(Resource.BUG_SPARK) },
        a("crystal_50", BG, S, "Duhová křídla", "Chyť síťkou 50 krystalových mušek.", 50, AwardSymbol.BUG_CRYSTAL) { it.got(Resource.BUG_CRYSTAL) },
        a("magma_25", BG, Gd, "Ohnivý tanec", "Chyť síťkou 25 magmových mušek.", 25, AwardSymbol.BUG_MAGMA) { it.got(Resource.BUG_MAGMA) },
        a("bugs_20", BG, P, "Mistr entomolog", "Dosáhni levelu 20 v Chytání hmyzu.", 20, AwardSymbol.STAR) { it.level(Skill.BUG_CATCHING) },

        // ── Sadařství (docs/adr/0119, 0137) ──
        a("apple_100", O, B, "Jablíčkář", "Očesej ve Ztichlém sadu 100 jablek.", 100, AwardSymbol.FRUIT_APPLE) { it.got(Resource.FRUIT_APPLE) },
        a("pear_50", O, S, "Hruškovník", "Očesej 50 hrušek.", 50, AwardSymbol.FRUIT_PEAR) { it.got(Resource.FRUIT_PEAR) },
        a("orange_25", O, Gd, "Pomerančový sad", "Očesej 25 pomerančů.", 25, AwardSymbol.FRUIT_ORANGE) { it.got(Resource.FRUIT_ORANGE) },
        a("orchard_20", O, P, "Mistr sadař", "Dosáhni levelu 20 v Sadařství.", 20, AwardSymbol.STAR) { it.level(Skill.ORCHARD) },

        // ── Rybaření (docs/adr/0120, 0137) ──
        a("perch_100", F, B, "Okounář", "Chyť na prut 100 okounů.", 100, AwardSymbol.FISH_PERCH) { it.got(Resource.FISH_PERCH) },
        a("trout_50", F, S, "Pstruží potok", "Chyť 50 pstruhů.", 50, AwardSymbol.FISH_TROUT) { it.got(Resource.FISH_TROUT) },
        a("grayling_25", F, Gd, "Lipan z Mlhy", "Chyť 25 lipanů.", 25, AwardSymbol.FISH_GRAYLING) { it.got(Resource.FISH_GRAYLING) },
        a("fishing_20", F, P, "Mistr rybář", "Dosáhni levelu 20 v Rybaření.", 20, AwardSymbol.STAR) { it.level(Skill.FISHING) },

        // ── Archeologie (docs/adr/0123, 0128, 0137) ──
        a("find_1", A, B, "První nález", "Vykopej štětcem svůj první nález.", 1, AwardSymbol.BRUSH) { it.finds.size },
        a("finds_15", A, S, "Kurátor", "Měj ve sbírce 15 různých nálezů.", 15, AwardSymbol.SCROLL) { it.finds.size },
        a("perfect_5", A, Gd, "Bez škrábance", "Vykopej 5 nálezů v dokonalém stavu.", 5, AwardSymbol.SHINY) { f -> f.finds.values.count { it == Quality.PERFECT } },
        a("revive", A, Gd, "Dech života", "Oživ u lebky Prastarého, co se dá oživit.", 1, AwardSymbol.SKULL) { if (it.revived) 1 else 0 },
        a("colossus", A, P, "Kostra Prastarého", "Vykopej všech sedm částí kostry Prastarého.", Artifact.COLOSSUS.size, AwardSymbol.BONE) { f -> Artifact.COLOSSUS.count { it in f.finds } },

        // ── Bylinkářství (docs/adr/0144) ──
        a("peatmoss_100", HB, B, "Rašelinář", "Nasbírej v bažině 100 rašeliníků.", 100, AwardSymbol.HERB_PEATMOSS) { it.got(Resource.HERB_PEATMOSS) },
        a("marigold_50", HB, S, "Zlatý břeh", "Nasbírej 50 blatouchů.", 50, AwardSymbol.HERB_MARIGOLD) { it.got(Resource.HERB_MARIGOLD) },
        a("glowcap_25", HB, Gd, "Svítí i v kapse", "Nasbírej 25 svítivek.", 25, AwardSymbol.HERB_GLOWCAP) { it.got(Resource.HERB_GLOWCAP) },
        a("herbalism_20", HB, P, "Mistr bylinkář", "Dosáhni levelu 20 v Bylinkářství.", 20, AwardSymbol.STAR) { it.level(Skill.HERBALISM) },

        // ── Kořenářství (docs/adr/0147) ──
        a("roothair_100", RC, B, "Kořínkář", "Vykopej na Stanici 8 100 vláskových kořenů.", 100, AwardSymbol.ROOT_HAIR) { it.got(Resource.ROOT_HAIR) },
        a("glowtuber_50", RC, S, "Lucerna z hlízy", "Vykopej 50 světélkujících hlíz.", 50, AwardSymbol.ROOT_GLOWTUBER) { it.got(Resource.ROOT_GLOWTUBER) },
        a("heartshoot_10", RC, Gd, "Tep pod mříží", "Vykopej u Kmene 10 srdečních výhonků.", 10, AwardSymbol.ROOT_HEARTSHOOT) { it.got(Resource.ROOT_HEARTSHOOT) },
        a("rootcraft_20", RC, P, "Mistr kořenář", "Dosáhni levelu 20 v Kořenářství.", 20, AwardSymbol.STAR) { it.level(Skill.ROOTCRAFT) },

        // ── Vaření (docs/adr/0145) ──
        a("recipe_1", CK, B, "Sůl a chleba", "Objev v hostinci svůj první recept.", 1, AwardSymbol.DISH_BREAD) { f -> f.dishRanks.count { it > 0 } },
        a("recipes_15", CK, S, "Kuchařka", "Objev 15 receptů.", 15, AwardSymbol.SCROLL) { f -> f.dishRanks.count { it > 0 } },
        a("dish_rank_10", CK, Gd, "Specialita podniku", "Vyvař jedno jídlo na rank 10.", 10, AwardSymbol.DISH_FEAST) { f -> f.dishRanks.maxOrNull() ?: 0 },
        a("cooking_20", CK, P, "Šéfkuchař", "Dosáhni levelu 20 ve Vaření.", 20, AwardSymbol.DISH_KING) { it.level(Skill.COOKING) },

        // ── Výprava: region 2 a Hlubina (docs/adr/0137) ──
        a("region2", J, B, "Za Branou světa", "Navštiv všech sedm míst druhého regionu.", AwardKeys.REGION2.size, AwardSymbol.GATE) { it.count(AwardKeys.REGION2) },
        a("masters", J, S, "Pět Mistrů", "Poraz všech pět Mistrů Arény.", AwardKeys.MASTERS.size, AwardSymbol.MASK) { it.count(AwardKeys.MASTERS) },
        a("tower_secrets", J, Gd, "Tajemství Věže", "Odhal všech šest tajemství Věže Řádu Váhy.", AwardKeys.TOWER_SECRETS.size, AwardSymbol.TOWER) { it.count(AwardKeys.TOWER_SECRETS) },
        a("objekt_019", J, Gd, "Řetězy padly", "Poraz v Aréně spoutaný Objekt 019.", 1, AwardSymbol.CHAIN) { it.has(AwardKeys.OBJ019) },
        a("hlubina", J, S, "Do Hlubiny", "Projdi všech jedenáct míst Hlubiny.", AwardKeys.HLUBINA.size, AwardSymbol.ROOT) { it.count(AwardKeys.HLUBINA) },
        a("drakirra", J, Gd, "Práh", "Poraz Drakirru na Prahu v Lese pod korunou.", 1, AwardSymbol.DRAGON) { it.has(AwardKeys.DRAKIRRA) },
        a("ending", J, P, "Střed kořenů", "Dohraj příběh – kterýkoli z konců.", 1, AwardSymbol.HEART) { f -> if (f.count(AwardKeys.ENDINGS) > 0) 1 else 0 }
    )

    /** Cíl – u „chyť každý druh“ podle počtu druhů ve hře. */
    fun target(a: Award, f: AwardFacts): Int = if (a.target < 0) f.speciesTotal.coerceAtLeast(1) else a.target

    fun value(a: Award, f: AwardFacts): Int = a.value(f).coerceAtLeast(0)

    fun isDone(a: Award, f: AwardFacts): Boolean = value(a, f) >= target(a, f)

    fun fraction(a: Award, f: AwardFacts): Float = (value(a, f).toFloat() / target(a, f)).coerceIn(0f, 1f)

    fun byCategory(c: AwardCategory) = ALL.filter { it.category == c }

    fun find(id: String) = ALL.firstOrNull { it.id == id }
}

/**
 * Pixel art ocenění (docs/adr/0137): medaile 32 × 32 se stuhou v barvě kategorie ([AwardMedal]), nezískaná jako otisk
 * v sametu s obloukem postupu. Symbol 12 × 12: hotové ikony surovin, ballů a ovoce, jinak glyfy z [AwardMedal].
 */
object AwardArt {
    const val SIZE = AwardMedal.SIZE

    private fun c(hex: Long) = hex.toInt()

    /** Stuha kategorie: (tmavá, základ, světlá). */
    fun ribbon(cat: AwardCategory): IntArray = when (cat) {
        AwardCategory.GENERAL -> intArrayOf(c(0xFF6E1A1A), c(0xFFB8302C), c(0xFFE86A50))
        AwardCategory.CATCHING -> intArrayOf(c(0xFF14325E), c(0xFF2E66B0), c(0xFF6AA6E8))
        AwardCategory.CRAFTING -> intArrayOf(c(0xFF4A2E12), c(0xFF8C5A2A), c(0xFFC48A4A))
        AwardCategory.HARVESTING -> intArrayOf(c(0xFF2A4A14), c(0xFF4E8A2A), c(0xFF8CC85A))
        AwardCategory.MINING -> intArrayOf(c(0xFF2E3238), c(0xFF5A626C), c(0xFF9AA4AE))
        AwardCategory.LOGGING -> intArrayOf(c(0xFF3A2A10), c(0xFF6E5420), c(0xFFA8883E))
        AwardCategory.BUG_CATCHING -> intArrayOf(c(0xFF1E4A3A), c(0xFF2E8A6A), c(0xFF6ACCA6))
        AwardCategory.ORCHARD -> intArrayOf(c(0xFF6A3A0A), c(0xFFD07A1E), c(0xFFF4B45A))
        AwardCategory.FISHING -> intArrayOf(c(0xFF0E3A4A), c(0xFF1E7A92), c(0xFF5AC2D8))
        AwardCategory.ARCHAEOLOGY -> intArrayOf(c(0xFF5A4012), c(0xFFB08A3A), c(0xFFE6C87A))
        AwardCategory.HERBALISM -> intArrayOf(c(0xFF1E3A22), c(0xFF3E7A3A), c(0xFF8CC86A))
        AwardCategory.JOURNEY -> intArrayOf(c(0xFF3A1E5A), c(0xFF7A44A8), c(0xFFB07CE0))
        AwardCategory.COOKING -> intArrayOf(c(0xFF5A1E12), c(0xFFA8461E), c(0xFFE8945A))
        AwardCategory.ROOTCRAFT -> intArrayOf(c(0xFF26302A), c(0xFF4A6A58), c(0xFF8AC8B0))
    }

    /** Symbol 12 × 12. */
    fun symbol(s: AwardSymbol): IntArray = when (s) {
        AwardSymbol.BALL -> Makroball.MAKRO.pixels
        AwardSymbol.BALL_KREATIN -> Makroball.KREATIN.pixels
        AwardSymbol.ENERGY -> SkillArt.energyFragment()
        AwardSymbol.SEED -> SkillArt.seed(Berry.GREEN)
        AwardSymbol.BERRY_GREEN -> SkillArt.berry(Berry.GREEN)
        AwardSymbol.BERRY_BLACK -> SkillArt.berry(Berry.BLACK)
        AwardSymbol.ORE_COPPER -> GearArt.ore(Resource.ORE_COPPER)
        AwardSymbol.ORE_SILVER -> GearArt.ore(Resource.ORE_SILVER)
        AwardSymbol.ORE_GOLD -> GearArt.ore(Resource.ORE_GOLD)
        AwardSymbol.LOG_OAK -> GearArt.log(Resource.LOG_OAK)
        AwardSymbol.LOG_BIRCH -> GearArt.log(Resource.LOG_BIRCH)
        AwardSymbol.LOG_MAPLE -> GearArt.log(Resource.LOG_MAPLE)
        AwardSymbol.BUG_SPARK -> GearArt.bug(Resource.BUG_SPARK)
        AwardSymbol.BUG_CRYSTAL -> GearArt.bug(Resource.BUG_CRYSTAL)
        AwardSymbol.BUG_MAGMA -> GearArt.bug(Resource.BUG_MAGMA)
        AwardSymbol.FRUIT_APPLE -> FruitArt.fruit(Resource.FRUIT_APPLE)!!
        AwardSymbol.FRUIT_PEAR -> FruitArt.fruit(Resource.FRUIT_PEAR)!!
        AwardSymbol.FRUIT_ORANGE -> FruitArt.fruit(Resource.FRUIT_ORANGE)!!
        AwardSymbol.FISH_PERCH -> FishArt.fish(Resource.FISH_PERCH)!!
        AwardSymbol.FISH_TROUT -> FishArt.fish(Resource.FISH_TROUT)!!
        AwardSymbol.FISH_GRAYLING -> FishArt.fish(Resource.FISH_GRAYLING)!!
        AwardSymbol.HERB_PEATMOSS -> HerbArt.resource(Resource.HERB_PEATMOSS)!!
        AwardSymbol.DISH_BREAD -> cz.uhk.macroflow.pokemon.cooking.CookArt.dish(cz.uhk.macroflow.pokemon.cooking.Dish.BREAD)
        AwardSymbol.DISH_FEAST -> cz.uhk.macroflow.pokemon.cooking.CookArt.dish(cz.uhk.macroflow.pokemon.cooking.Dish.HERO_FEAST)
        AwardSymbol.DISH_KING -> cz.uhk.macroflow.pokemon.cooking.CookArt.dish(cz.uhk.macroflow.pokemon.cooking.Dish.KINGS_FEAST)
        AwardSymbol.HERB_MARIGOLD -> HerbArt.resource(Resource.HERB_MARIGOLD)!!
        AwardSymbol.HERB_GLOWCAP -> HerbArt.resource(Resource.HERB_GLOWCAP)!!
        AwardSymbol.HERB_WISPBLOOM -> HerbArt.resource(Resource.HERB_WISPBLOOM)!!
        AwardSymbol.ROOT_HAIR -> RootArt.resource(Resource.ROOT_HAIR)!!
        AwardSymbol.ROOT_GLOWTUBER -> RootArt.resource(Resource.ROOT_GLOWTUBER)!!
        AwardSymbol.ROOT_HEARTSHOOT -> RootArt.resource(Resource.ROOT_HEARTSHOOT)!!
        else -> AwardMedal.glyph(s.name) ?: IntArray(AwardMedal.GLYPH * AwardMedal.GLYPH)
    }

    /** Medaile 32 × 32: získaná se stuhou a kovem obtížnosti, nezískaná jako otisk s obloukem postupu [progress]. */
    fun medal(a: Award, unlocked: Boolean, progress: Float = 0f): IntArray =
        if (unlocked) AwardMedal.medal(symbol(a.symbol), a.tier.ordinal, ribbon(a.category))
        else AwardMedal.imprint(symbol(a.symbol), progress)

    /** Odznak obtížnosti 10 × 10 do souhrnu. */
    fun tierBadge(t: AwardTier): IntArray = AwardMedal.tierBadge(t.ordinal)
    const val BADGE = 10
}
