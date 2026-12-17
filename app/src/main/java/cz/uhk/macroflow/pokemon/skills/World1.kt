package cz.uhk.macroflow.pokemon.skills

import cz.uhk.macroflow.pokemon.balls.Makroball
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Obsah světa 1 pro dovednosti (docs/adr/0034): bobule, semínka, fragment energie, výroba
 * Makroballů, záhony a kořist ze soubojů. Čistý Kotlin, pokryto testy.
 */

/** Bobule – ze stejné barvy se vyrábí příslušný Makroball. Čím silnější ball, tím vzácnější bobule. */
enum class Berry(
    val code: Int,
    val id: String,
    val label: String,
    val seedLabel: String,
    val ball: Makroball,
    /** Doba růstu na záhonu v sekundách. */
    val growSeconds: Long,
    val harvestXp: Int,
    val craftXp: Int,
    /**
     * Cena semínka v obchodě (makro penízky). Levnější než hotový ball z obchodu (4 / 16,7 / 60 za kus),
     * protože pěstování trvá a ball potřebuje i fragment energie – audit ekonomiky, docs/adr/0200
     * (dřív 10 / 20 / 50, olivové se tak nevyplatilo).
     */
    val seedPrice: Int
) {
    GREEN(1, "green", "Olivová bobule", "Olivové semínko", Makroball.MAKRO, 15 * 60L, 15, 10, 3),
    BLUE(2, "blue", "Modrá bobule", "Modré semínko", Makroball.PROTEIN, 60 * 60L, 40, 25, 12),
    BLACK(3, "black", "Černozlatá bobule", "Černozlaté semínko", Makroball.KREATIN, 4 * 60 * 60L, 100, 60, 40);

    val berryItemId: String get() = "berry_$id"
    val seedItemId: String get() = "seed_$id"

    companion object {
        fun fromCode(code: Int): Berry? = entries.firstOrNull { it.code == code }
        fun forBall(ball: Makroball): Berry = entries.first { it.ball == ball }
    }
}

/** Suroviny v deníku (strana Suroviny) a v inventáři. */
enum class Resource(val itemId: String, val label: String, val description: String) {
    ENERGY("energy_fragment", "Fragment energie", "Padá z poražených i chycených Makromonů a v dlani je zvláštně teplý. S bobulí z něj u pracovního stolu vyrobíš Makroball."),
    BERRY_GREEN(Berry.GREEN.berryItemId, Berry.GREEN.label, "Z ní se vyrábí Makroball."),
    BERRY_BLUE(Berry.BLUE.berryItemId, Berry.BLUE.label, "Z ní se vyrábí Proteinball."),
    BERRY_BLACK(Berry.BLACK.berryItemId, Berry.BLACK.label, "Z ní se vyrábí Kreatinball."),
    SEED_GREEN(Berry.GREEN.seedItemId, Berry.GREEN.seedLabel, "Zasaď na záhon na louce – roste 15 minut."),
    SEED_BLUE(Berry.BLUE.seedItemId, Berry.BLUE.seedLabel, "Zasaď na záhon na louce – roste 1 hodinu."),
    SEED_BLACK(Berry.BLACK.seedItemId, Berry.BLACK.seedLabel, "Zasaď na záhon na louce – roste 4 hodiny."),
    // Těžba a kácení (docs/adr/0035)
    ORE_COPPER("ore_copper", "Měděná ruda", "Vytěžíš ji krumpáčem z měděné žíly v horách."),
    ORE_SILVER("ore_silver", "Stříbrná ruda", "Stříbrná žíla ve Starém dole chce lepší efektivitu krumpáče."),
    ORE_GOLD("ore_gold", "Zlatá ruda", "Nejvzácnější ruda – v Mechové jeskyni, jen pro zkušené horníky."),
    // Rudná štola v Ozvěnovém kaňonu (docs/adr/0146)
    ORE_COBALT("ore_cobalt", "Kobaltová ruda", "Sytě modré krystaly zarostlé do šedého kamene. Nakládka Rudné štoly jich má plnou stěnu."),
    ORE_OBSIDIAN("ore_obsidian", "Obsidián", "Láva, která ztuhla dřív, než stačila vychladnout. Láme se do hran ostřejších než nůž."),
    ORE_STAR("ore_star", "Hvězdná ruda", "Úlomek meteoritu z kráteru na konci štoly. Hvězdná zrna v něm svítí i v zavřené kapse."),
    // Ražba Řádu za dveřmi Pozorovatelny B (docs/adr/0149)
    ORE_SILENT("ore_silent", "Tichá ruda", "Šedomodrá ruda z Ražby Řádu. Když na ni klepneš, nevydá ani zvuk – jako by ozvěnu spolkla."),
    ORE_LUMENITE("ore_lumenite", "Lumenit", "Bledě fialový kámen, který svítí stejně jako znaky Lumenců. Řád ho tu razil potají a vozil nahoru."),
    ORE_SAPCRYSTAL("ore_sapcrystal", "Mízový krystal", "Rudý krystal ztuhlé mízy z kořene, který prorazil čelbu ražby. Jednou za hodinu v něm tepne světlo."),
    LOG_OAK("log_oak", "Dubové poleno", "Pokácíš ho sekerou z dubu na louce."),
    LOG_BIRCH("log_birch", "Březové poleno", "Bříza v Hvozdu chce ostřejší sekeru."),
    LOG_MAPLE("log_maple", "Javorové poleno", "Tvrdé dřevo javoru – jen pro zkušené dřevorubce."),
    // Kácení v regionu 2 (docs/adr/0146)
    LOG_ASH("log_ash", "Jasanové poleno", "Šedé dřevo popelavého jasanu z Popelavé pláně. V puklinách kůry pořád doutná žhavý uhlík."),
    LOG_CYPRESS("log_cypress", "Cypřišové poleno", "Nasáklé dřevo bahenního cypřiše z Bludné bažiny. Neshnije, i když leží rok ve vodě."),
    LOG_DRAGON("log_dragon", "Dračí dřevo", "Kůra je šedá jako skála, ale řez dračince je krvavě rudý – roní pryskyřici, která tuhne jako sklo."),
    // Kácení v Hlubině (docs/adr/0149)
    LOG_PALEBIRCH("log_palebirch", "Poleno bledé břízy", "Bílé dřevo skoro bez letokruhů. Bledá bříza u Tábora na svahu roste bez slunce a nikdo neví, z čeho."),
    LOG_FOGFIR("log_fogfir", "Poleno mlžné jedle", "Dřevo jedle ze Signálního útesu. Pryskyřice voní deštěm a v suku se drží kapka mlhy."),
    LOG_CROWN("log_crown", "Větev koruny", "Kus větve, která spadla z obrácené koruny až do lesa. Je lehká jako kost a řez se třpytí jako hvězdný prach."),
    // Hmyz z Dolů – chytá se síťkou (docs/adr/0049)
    BUG_SPARK("bug_spark", "Jiskřivka", "Drobná muška se žhnoucím zadečkem. Žije ze světla starých luceren v Dolech."),
    BUG_CRYSTAL("bug_crystal", "Krystalová muška", "Průsvitná křídla lámou světlo krystalů do duhy. Chce jemnější síťku."),
    BUG_MAGMA("bug_magma", "Magmová muška", "Tančí v žáru nad lávovým vodopádem. Pod černým krunýřem jí prosvítá oheň."),
    // Chytání hmyzu v regionu 2 (docs/adr/0146)
    BUG_MOTH("bug_moth", "Popelová můra", "Šedá můra z Popelavé pláně. Večer krouží kolem lampy a z křídel jí sype popel."),
    BUG_DRAGONFLY("bug_dragonfly", "Mlžná vážka", "Průsvitná vážka z Mlžného jezera. Létá tak rychle, že za ní zůstává proužek mlhy."),
    BUG_SCARAB("bug_scarab", "Hvězdný skarabeus", "Brouk z Písečné hrobky s krunýřem jako noční nebe. Staří králové ho prý nosili místo pečeti."),
    // Chytání hmyzu v Hlubině (docs/adr/0149)
    BUG_CRICKET("bug_cricket", "Betonový cvrček", "Šedý cvrček z prasklin Stanice 8. Cvrká přesně v rytmu rozpisu služeb, i když ho už nikdo nedodržuje."),
    BUG_GLOWFLY("bug_glowfly", "Mlžná světluška", "Světluška z Lesa pod korunou. Svítí bledě zeleně a v mlze za ní chvíli zůstává světlá stopa."),
    BUG_BLINDBEETLE("bug_blindbeetle", "Slepý brouk", "Bledý brouk bez očí z Chrámu Lumenců. Cestu najde po hlase – když na něj promluvíš, otočí se k tobě."),
    // Ovoce ze Ztichlého sadu – česá se česákem (docs/adr/0119)
    FRUIT_APPLE("fruit_apple", "Jablko", "Červené a křupavé, se žíhanou slupkou. Roste na staré jabloni u vchodu do sadu."),
    FRUIT_PEAR("fruit_pear", "Hruška", "Šťavnatá hruška s rezavými tečkami a červeným líčkem. Hrušeň chce lepší česák."),
    FRUIT_ORANGE("fruit_orange", "Pomeranč", "Voní ještě dřív, než ho utrhneš. Pomerančovník v sadu je vybíravý – jen pro zkušené sadaře."),
    // Ryby z řeky v Ozvěnovém kaňonu – chytají se prutem (docs/adr/0120)
    FISH_PERCH("fish_perch", "Kaňonový okoun", "Zlatozelený okoun s tmavými pruhy a rudými ploutvemi. V mělčině ho chytí každý."),
    FISH_TROUT("fish_trout", "Ozvěnový pstruh", "Stříbrný pstruh s růžovým pruhem a tečkami. Drží se v proudu peřejí."),
    FISH_GRAYLING("fish_grayling", "Duhový lipan", "Vzácný lipan s plachtou hřbetní ploutve, která se leskne všemi barvami. Nejvíc jich je v hluboké tůni."),
    // Rybaření v Hlubině (docs/adr/0151)
    FISH_INKFISH("fish_inkfish", "Inkoustovka", "Černá rybka z tůně v Lese pod korunou. Její odraz ve vodě se pohne vždycky o chvilku později než ona."),
    FISH_LUMENFIN("fish_lumenfin", "Lumenka", "Bledá ryba z mělčiny u soch na Prahu. Na ploutvích má svítící znaky – stejné, jaké Lumenci tesali do kamene."),
    FISH_CROWNEEL("fish_crowneel", "Úhoř koruny", "Dlouhý stříbrný úhoř ze světla pod trůnem. Do jezera prý slezl po kořenech až z obrácené koruny."),
    // Písečná hrobka – kope se lopatkou (docs/adr/0123); Střepy jsou měna Archeologie
    DIG_SHARD("dig_shard", "Střep", "Úlomek keramiky z Písečné hrobky. Archeoložka za Střepy prospektoruje nová naleziště a restauruje poškozené nálezy."),
    DIG_BONE("dig_bone", "Drobná kost", "Kůstka z písku hrobky. Nikdo neví, komu patřila – a právě proto se hodí do dílny i do alchymie."),
    DIG_VERTEBRA("dig_vertebra", "Prastarý obratel", "Těžký zkamenělý obratel. Hlouběji v hrobce jich je víc."),
    DIG_AMBER("dig_amber", "Jantar", "Kapka zlaté pryskyřice, která pamatuje dobu, kdy tu rostl les."),
    DIG_COIN("dig_coin", "Stará mince", "Ohlazená mince bez čitelného nápisu. Archeoložka ti ji vymění za 5 🪙."),
    // Prales Prastarého – hrobka před 2000 lety (docs/adr/0153): čerstvé věci, ze kterých v budoucnu zbydou jen Střepy
    DIG_CLAY("dig_claytablet", "Hliněná tabulka", "Nevypálená tabulka z říčního jílu, vrypy po rydle se ještě lesknou vlhkem. V hrobce z takových zbydou jen Střepy."),
    DIG_SEAL("dig_sealcyl", "Pečetní váleček", "Kamenný váleček s vyrytým obrázkem. Převálíš ho po hlíně a otiskne se celý příběh – pokaždé stejně."),
    DIG_STARGLASS("dig_starglass", "Hvězdné sklo", "Zelenkavé sklo, které vzniká jen tam, kde Prastarý ve spánku vydechne do písku. Ještě dlouho hřeje."),
    // Bylinkářství v Bludné bažině – sbírá se srpem (docs/adr/0144)
    HERB_PEATMOSS("herb_peatmoss", "Rašeliník", "Nasáklý mech z rašeliniště, na špičkách rudé hvězdičky. Charmirra jím vystýlá kotel."),
    HERB_MARIGOLD("herb_marigold", "Blatouch", "Žluté kalíšky z břehu tůně, lesklé jako lakované. Prý zahánějí jed."),
    HERB_GLOWCAP("herb_glowcap", "Svítivka", "Tyrkysová houba, která svítí i v kapse. V noci podle ní najdeš cestu z bažiny."),
    HERB_WISPBLOOM("herb_wispbloom", "Bludičkový květ", "Bledé zvonky, nad kterými se vznáší jiskra. Rostou jen tam, kde bludičky tančí."),
    // Kořenářství v Hlubině (docs/adr/0147)
    ROOT_HAIR("root_hair", "Vláskový kořen", "Svazek tenkých kořínků, které prorůstají betonem Stanice 8. Jsou teplé a v dlani se pomalu stáčejí."),
    ROOT_GLOWTUBER("root_glowtuber", "Světélkující hlíza", "Hlíza velká jako pěst, pod slupkou jí bledě modře prosvítá dužina. Hlídky Řádu si s ní svítily na cestu."),
    ROOT_SLEEPER("root_sleeper", "Kořen Spící", "Kus kořene z boku mostu – tmavý, hladký a těžký jako kámen. Když ho přiložíš k uchu, slyšíš pomalý dech."),
    ROOT_HEARTSHOOT("root_heartshoot", "Srdeční výhonek", "Mladý výhonek, který se prodral mříží lávky u kmene. Je rudý jako žilka a v dlani tiše tepe."),
    // Koření z Kořenářství (docs/adr/0147)
    SPICE_HORSERADISH("spice_horseradish", "Křen", "Bílý kořen, který roste mezi kořeny Spící. Když ho nastrouháš, slzí celá kuchyně."),
    SPICE_GLOW_GINGER("spice_glow_ginger", "Světlý zázvor", "Zázvor z nejhlubších kořenů, uvnitř bledě svítí. V hrnci hřeje a v temné kuchyni posvítí."),
    // Koření pro Vaření (docs/adr/0145) – padá občas při sběru v jiných povoláních
    SPICE_SALT("spice_salt", "Sůl", "Bílé krystalky vylomené spolu s rudou. Z jediné špetky se v hostinci upeče chléb."),
    SPICE_CUMIN("spice_cumin", "Kmín", "Srpkovitá semínka, která se zachytí mezi bobulemi na záhonu. Voní po chlebu a polévce."),
    SPICE_HONEY("spice_honey", "Med", "Hrudka plástve, kterou v síťce nechal hmyz z Dolů. Lepí, ale sladí všechno."),
    SPICE_CINNAMON("spice_cinnamon", "Skořice", "Svinutá kůra, která se loupe ze starých stromů v sadu. Hřeje už jen vůní."),
    SPICE_PEPPER("spice_pepper", "Pepř", "Černá kulatá zrnka z pepřovníku, který se pne po kmenech. Spadnou, když strom padá. Pálí na jazyku i v guláši."),
    SPICE_DILL("spice_dill", "Kopr", "Jemné zelené chmýří zachycené na vlasci. Bez něj by rybí polévka nebyla polévka."),
    SPICE_THYME("spice_thyme", "Tymián", "Drobné šedozelené lístky, které rostou mezi bylinami v bažině. Do čaje i na pečeni."),
    SPICE_SAFFRON("spice_saffron", "Šafrán", "Rudé nitky v hliněné nádobce z hrobky. Vzácnější než zlato – a stejně se třpytí v rýži."),
    SPICE_EMBER_SALT("spice_ember_salt", "Žhnoucí sůl", "Rudé krystalky z nejhlubší žíly. V dlani hřejí jako uhlík a v hrnci nikdy nevychladnou."),
    SPICE_MOON_CUMIN("spice_moon_cumin", "Měsíční kmín", "Stříbrná semínka, která na záhonu dozrávají jen za úplňku. Voní po nočním chlebu."),
    SPICE_GLOW_HONEY("spice_glow_honey", "Světluščí med", "Lahvička medu od světlušek z Dolů. Ve tmě svítí tak, že se u něj dá číst recept."),
    SPICE_GOLD_CINNAMON("spice_gold_cinnamon", "Zlatá skořice", "Kůra z nejstaršího stromu sadu, zlatá jako jeho plody. Stačí jedna tyčinka na celý závin."),
    SPICE_DRAGON_PEPPER("spice_dragon_pepper", "Dračí pepř", "Rudý lusk, na jehož špičce pořád tančí plamínek. Kdo ho kousne, chvíli dýchá ohněm."),
    SPICE_MIST_KELP("spice_mist_kelp", "Mlžná řasa", "Tyrkysové lupeny vytažené z Mlžného jezera. I v kapse z nich stoupá chladná mlha."),
    SPICE_WISP_LEAF("spice_wisp_leaf", "Bludičkový lístek", "Průsvitný list, na který si v bažině sedla bludička. Její světýlko u něj zůstalo."),
    SPICE_INCENSE("spice_incense", "Kadidlo", "Jantarové slzy pryskyřice z královské hrobky. Když se zahřejí, voní jako svátek dávných králů."),
    FLOUR("flour", "Mouka", "Pytlík jemné mouky od hostinského Mazánka. Žádné povolání ji nedá – bez ní ale žádná porce nebude."),
    FRUIT_BANANA("fruit_banana", "Banán", "Kdo ví, jak se banánovník do sadu dostal. Trsy visí vysoko – utrhne je jen mistr s nejlepším česákem."),
    // Sadařství v Hlubině (docs/adr/0152)
    FRUIT_MISTPLUM("fruit_mistplum", "Mlžná švestka", "Modrofialová švestka ojíněná mlhou ze stromu u kuchyně Tábora na svahu. Výpravy si ji sušily na cestu dolů."),
    FRUIT_ROOTPEAR("fruit_rootpear", "Kořenová hruška", "Hruška z výhonu, který roste přímo z kořene Spící nad propastí. Dužina je teplá, jako by v ní tepalo srdce."),
    FRUIT_LANTERN("fruit_lantern", "Lucernka", "Plod, který ve tmě svítí jako malá lucerna. Lucerny v Lese pod korunou nikdo nevěšel – jen dozrály."),

    // Materiály z Makromonů (docs/adr/0040)
    LEAF_DRY("mat_leaf_dry", "Suchý list", "Šustivý list z listových Makromonů (Flori, Verdirra)."),
    LEAF_LIVING("mat_leaf_living", "Živý list", "Pořád zelený a teplý na dotek – vylepšený suchý list z Florinda a Florindry."),
    EMBER("mat_ember", "Chudý plamínek", "Poslední jiskřička ohnivého Makromona (Ignar, Flamirra)."),
    FIRE_STONE("mat_fire_stone", "Žhnoucí kámen", "Kámen, ze kterého tu a tam vyšlehne plamínek. Padá z Ignaroca."),
    MAGMA_ORB("mat_magma_orb", "Koule magmatu", "Celá koule rozžhaveného magmatu. Padá z Ignarotha."),
    WATER_PEARL("mat_water_pearl", "Vodní perla", "Hladká perla z vodních Makromonů."),
    SOUL_WISP("mat_soul_wisp", "Malá dušička", "Tichý chladný obláček z duchů."),
    DRAGON_SCALE("mat_dragon_scale", "Dračí šupina", "Tvrdá lesklá šupina dračích Makromonů."),
    PIXIE_DUST("mat_pixie_dust", "Pixie prach", "Třpytivý prach vílích Makromonů.");

    val berry: Berry? get() = when (this) {
        BERRY_GREEN, SEED_GREEN -> Berry.GREEN
        BERRY_BLUE, SEED_BLUE -> Berry.BLUE
        BERRY_BLACK, SEED_BLACK -> Berry.BLACK
        else -> null
    }
    val isSeed: Boolean get() = itemId.startsWith("seed_")
    /** Materiál z Makromonů. */
    val isMonsterMaterial: Boolean get() = itemId.startsWith("mat_")
    /** Hmyz chycený síťkou. */
    val isBug: Boolean get() = itemId.startsWith("bug_")
    /** Ovoce ze sadu. */
    val isFruit: Boolean get() = itemId.startsWith("fruit_")
    /** Ryba z řeky. */
    val isFish: Boolean get() = itemId.startsWith("fish_")
    /** Z Písečné hrobky (Archeologie). */
    val isDig: Boolean get() = itemId.startsWith("dig_")
    /** Bylina z Bludné bažiny (Bylinkářství). */
    val isHerb: Boolean get() = itemId.startsWith("herb_")
    /** Koření pro Vaření (docs/adr/0145). */
    val isSpice: Boolean get() = itemId.startsWith("spice_")

    companion object {
        fun from(itemId: String?): Resource? = entries.firstOrNull { it.itemId == itemId }
    }
}

/** Výroba Makroballů: 1 fragment energie + 1 bobule příslušné barvy. */
object Crafting {
    fun recipe(ball: Makroball): Map<String, Int> =
        mapOf(Resource.ENERGY.itemId to 1, Berry.forBall(ball).berryItemId to 1)

    /** Kolikrát to jde vyrobit z toho, co máš. */
    fun maxCraftable(ball: Makroball, owned: Map<String, Int>): Int =
        recipe(ball).minOf { (id, n) -> (owned[id] ?: 0) / n }

    fun baseXp(ball: Makroball): Int = Berry.forBall(ball).craftXp

    /** Jedna výroba: 1 ball, s šancí [multicraft] dva. */
    fun roll(multicraft: Double, rng: Random = Random.Default): Int = SkillMath.rollDouble(multicraft, rng)
}

/** Rodina Makromona pro kořist (typ se v bitvě bere z prvního útoku, proto podle druhu). */
enum class DropFamily(val material: Resource?) {
    NORMAL(null), FIRE(Resource.EMBER), WATER(Resource.WATER_PEARL), GRASS(Resource.LEAF_DRY),
    GHOST(Resource.SOUL_WISP), DRAGON(Resource.DRAGON_SCALE), FAIRY(Resource.PIXIE_DUST)
}

/** Kořist ze soubojů s divokými Makromony (docs/adr/0034, 0040). */
object Drops {
    data class Drop(val itemId: String, val amount: Int)

    /** Vylepšené materiály z evolucí. */
    val UPGRADE: Map<String, Resource> = mapOf(
        "IGNAROC" to Resource.FIRE_STONE, "IGNAROTH" to Resource.MAGMA_ORB,
        "FLORIND" to Resource.LEAF_LIVING, "FLORINDRA" to Resource.LEAF_LIVING
    )

    fun family(species: String): DropFamily =
        cz.uhk.macroflow.pokemon.species.SpeciesRegistry.byName(species.uppercase())?.family ?: DropFamily.NORMAL

    /** Šance na fragment energie: po výhře 35 % (+1 % za level, max 60 %), po chycení 25 %. Normální Makromoni +20 % (max 80 %). */
    fun fragmentChance(level: Int, caught: Boolean, family: DropFamily = DropFamily.WATER): Double {
        val base = if (caught) 0.25 else (0.35 + 0.01 * level).coerceAtMost(0.6)
        return if (family == DropFamily.NORMAL) (base + 0.2).coerceAtMost(0.8) else base
    }

    /** Šance na materiál rodiny: po výhře 40 % (+1 % za level, max 65 %), po chycení 25 %. */
    fun materialChance(level: Int, caught: Boolean): Double = if (caught) 0.25 else (0.4 + 0.01 * level).coerceAtMost(0.65)

    /** Šance na vylepšený materiál z evoluce: po výhře 35 %, po chycení 20 %. */
    fun upgradeChance(caught: Boolean): Double = if (caught) 0.2 else 0.35

    /** Semínko padá jen z listových Makromonů. */
    const val SEED_CHANCE = 0.25

    /** Makromonova sekera / krumpáč z poraženého Gudwina – každý zvlášť. */
    const val ARTIFACT_CHANCE = 0.05
    /** Kuchařská čapka z poraženého Gudwina (docs/adr/0177). */
    const val CHEF_HAT_CHANCE = 0.12

    /** Vzácnost semínka: černozlaté 5 %, modré 20 %, jinak olivové. */
    fun seedTier(r: Double): Berry = when {
        r < 0.05 -> Berry.BLACK
        r < 0.25 -> Berry.BLUE
        else -> Berry.GREEN
    }

    /** [dropRate] = násobitel šancí z vybavení (náhrdelník 1,1). */
    fun roll(species: String, level: Int, caught: Boolean, rng: Random = Random.Default, dropRate: Double = 1.0): List<Drop> {
        val fam = family(species)
        val out = mutableListOf<Drop>()
        fun hit(p: Double) = rng.nextDouble() < (p * dropRate).coerceAtMost(1.0)
        if (hit(fragmentChance(level, caught, fam))) {
            val two = level >= 8 && rng.nextDouble() < 0.2
            out += Drop(Resource.ENERGY.itemId, if (two) 2 else 1)
        }
        fam.material?.let { m ->
            if (hit(materialChance(level, caught))) out += Drop(m.itemId, if (level >= 10 && rng.nextDouble() < 0.25) 2 else 1)
        }
        UPGRADE[species.uppercase()]?.let { u -> if (hit(upgradeChance(caught))) out += Drop(u.itemId, 1) }
        if (fam == DropFamily.GRASS && hit(SEED_CHANCE)) out += Drop(seedTier(rng.nextDouble()).seedItemId, 1)
        if (species.uppercase() == "GUDWIN" && !caught) {
            for (g in Gear.entries.filter { it.legendary }) if (hit(ARTIFACT_CHANCE)) out += Drop(g.id, 1)
            if (hit(CHEF_HAT_CHANCE)) out += Drop(cz.uhk.macroflow.pokemon.cosmetic.Hat.CHEF.id, 1)
        }
        return out
    }

    /** Kteří Makromoni dávají daný materiál (pro ceduli v deníku). */
    fun speciesFor(r: Resource): List<String> =
        cz.uhk.macroflow.pokemon.species.SpeciesRegistry.ALL.filter { it.family.material == r }.map { it.name } +
            UPGRADE.filter { it.value == r }.keys
}

/** Chytání: XP a šance na útěk po vyskočení z ballu. */
object CatchRules {
    /** Základní XP za chyceného Makromona – vyšší level = víc XP. */
    fun baseXp(level: Int): Double = 10.0 + 3.0 * level

    /** Shiny je samostatný násobitel ×2. */
    fun multipliers(shiny: Boolean): List<Double> = if (shiny) listOf(2.0) else emptyList()

    /** Šance, že Makromon po vyskočení z ballu uteče – pasivní bonus Chytání ji snižuje. */
    fun fleeChance(base: Double, catchingPassive: Double): Double = SkillMath.reduced(base, catchingPassive)
}

/**
 * Záhony na louce. Stav záhonu se ukládá jako user_items „garden_<i>“:
 * množství = (sekundy od [EPOCH]) × 4 + kód bobule; 0 = prázdný.
 */
object Garden {
    const val PLOTS = 4
    /** 2026-01-01 00:00 UTC – krátká epocha, aby se čas vešel do Int i s kódem. */
    const val EPOCH = 1_767_225_600L

    data class Plot(val berry: Berry?, val plantedAt: Long) {
        val isEmpty: Boolean get() = berry == null
    }

    fun itemId(index: Int) = "garden_$index"

    fun encode(berry: Berry, plantedEpochSec: Long): Int = ((plantedEpochSec - EPOCH).coerceAtLeast(0) * 4 + berry.code).toInt()

    fun decode(q: Int): Plot {
        if (q <= 0) return Plot(null, 0)
        val berry = Berry.fromCode(q and 3) ?: return Plot(null, 0)
        return Plot(berry, EPOCH + (q ushr 2))
    }

    /** Doba růstu se zrychlením ze stromu (0,15 = o 15 % rychleji). */
    fun growSeconds(berry: Berry, speedup: Double): Long =
        (berry.growSeconds * (1 - speedup.coerceIn(0.0, 0.9))).roundToLong()

    fun remaining(plot: Plot, nowEpochSec: Long, speedup: Double): Long {
        val b = plot.berry ?: return 0
        return (plot.plantedAt + growSeconds(b, speedup) - nowEpochSec).coerceAtLeast(0)
    }

    fun isReady(plot: Plot, nowEpochSec: Long, speedup: Double) = !plot.isEmpty && remaining(plot, nowEpochSec, speedup) == 0L

    fun fraction(plot: Plot, nowEpochSec: Long, speedup: Double): Float {
        val b = plot.berry ?: return 0f
        val total = growSeconds(b, speedup).coerceAtLeast(1)
        return ((nowEpochSec - plot.plantedAt).toFloat() / total).coerceIn(0f, 1f)
    }

    // ── Zalévání (docs/adr/0054) ──
    /** Zalít jde jednou za čtvrtinu doby růstu (od zasazení nebo od posledního zalití). */
    const val WATER_EVERY = 0.25
    /** Jedno zalití posune růst o 15 % celé doby – kdo zalévá pokaždé, sklízí zhruba o třetinu dřív. */
    const val WATER_BOOST = 0.15

    /** user_items „garden_water_<i>“ = čas posledního zalití (s od [EPOCH]). */
    fun waterItemId(index: Int) = "garden_water_$index"

    fun encodeTime(epochSec: Long): Int = (epochSec - EPOCH).coerceAtLeast(0).toInt()
    fun decodeTime(q: Int): Long = if (q <= 0) 0L else EPOCH + q

    fun waterInterval(berry: Berry, speedup: Double): Long = (growSeconds(berry, speedup) * WATER_EVERY).roundToLong().coerceAtLeast(60)
    fun waterBoost(berry: Berry, speedup: Double): Long = (growSeconds(berry, speedup) * WATER_BOOST).roundToLong()

    /** Za kolik sekund půjde záhon zalít (0 = teď, null = není co zalévat). */
    fun waterIn(plot: Plot, lastWater: Long, nowEpochSec: Long, speedup: Double): Long? {
        val b = plot.berry ?: return null
        if (isReady(plot, nowEpochSec, speedup)) return null
        val since = nowEpochSec - maxOf(lastWater, plot.plantedAt)
        return (waterInterval(b, speedup) - since).coerceAtLeast(0)
    }

    fun canWater(plot: Plot, lastWater: Long, nowEpochSec: Long, speedup: Double) = waterIn(plot, lastWater, nowEpochSec, speedup) == 0L

    /** Zalitý záhon: růst se posune dopředu (zasazení „o kus dřív“). */
    fun watered(plot: Plot, speedup: Double): Plot {
        val b = plot.berry ?: return plot
        return Plot(b, plot.plantedAt - waterBoost(b, speedup))
    }

    /** Záhony 0 a 1 jsou otevřené od začátku, 2 a 3 až po uzlu „Nové záhony“. */
    fun isOpen(index: Int, plotsOpen: Int) = index < plotsOpen

    /** „4:59“, „1:02:03“. */
    fun clock(sec: Long): String {
        val h = sec / 3600; val m = (sec % 3600) / 60; val s = sec % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }
}
