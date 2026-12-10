package cz.uhk.macroflow.pokemon.skills

import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Archeologie v Písečné hrobce (region 2, povolání 3/3, docs/adr/0123). Čistý Kotlin, pokryto testy.
 *
 * Smyčka: na nalezišti se AFK kope lopatkou ([GatherSpot] se skill [Skill.ARCHAEOLOGY]); každý hotový kus je TIK,
 * který vynese suroviny (Střepy, kosti, jantar, mince) a hodí se na něm kostkou, jestli se neobjevil **nález**.
 * Nález čeká na vykopání (nad nalezištěm kost s fajfkou) a vykope se v aktivní části (lopatka → štětec → vyzvednutí).
 * Podle neporušenosti má kvalitu, jde do Sbírky a dává bonus – Archeologii, jiným povoláním i celé hře.
 */

/** Vzácnost nálezu: základní váha při hodu, barva rámečku, Střepy za duplikát a cena restaurování. */
enum class Rarity(val label: String, val weight: Int, val color: Long, val dupShards: Int, val restoreShards: Int) {
    COMMON("Běžný", 60, 0xFFB8B0A0, 10, 40),
    UNCOMMON("Neobvyklý", 25, 0xFF6FBF5A, 25, 80),
    RARE("Vzácný", 10, 0xFF4F9BE0, 60, 160),
    EPIC("Epický", 4, 0xFFB061E0, 150, 320),
    LEGENDARY("Legendární", 1, 0xFFF2B43A, 400, 640);
}

/** Kvalita vykopání – násobí bonus nálezu. Kód se ukládá (0 = nemáš). */
enum class Quality(val code: Int, val label: String, val mult: Double) {
    DAMAGED(1, "poškozený", 0.5), GOOD(2, "dobrý", 1.0), PERFECT(3, "dokonalý", 1.5);

    companion object {
        fun fromCode(c: Int) = entries.firstOrNull { it.code == c }
        /** Neporušenost 0–100 → kvalita. */
        fun of(integrity: Int): Quality = when {
            integrity >= 85 -> PERFECT
            integrity >= 50 -> GOOD
            else -> DAMAGED
        }
    }
}

enum class ArtCategory(val label: String) {
    FOSSIL("Zkameněliny"), BONE("Kosti"), COIN("Mince a pečeti"), TABLET("Destičky a svitky"), RELIC("Pohřební výbava"),
    COLOSSUS("Kostra Prastarého")
}

/** Bonus nálezu nebo sady (hodnota při kvalitě „dobrý“). */
sealed class ArtBonus {
    data class Xp(val skill: Skill, val add: Double) : ArtBonus()
    data class XpAll(val add: Double) : ArtBonus()
    data class Eff(val skill: Skill, val add: Double) : ArtBonus()
    /** Efektivita všech sběrných nástrojů. */
    data class EffAll(val add: Double) : ArtBonus()
    data class Multi(val skill: Skill, val add: Double) : ArtBonus()
    data class Afk(val skill: Skill, val hours: Int) : ArtBonus()
    /** Hodiny AFK navíc všem sběrným povoláním. */
    data class AfkAll(val hours: Int) : ArtBonus()
    data class Drop(val add: Double) : ArtBonus()
    data class Catch(val add: Double) : ArtBonus()
    /** Šance na nález při TIKu (relativně, 0,1 = ×1,1). */
    data class Find(val add: Double) : ArtBonus()
    /** Štěstí na vzácnost. */
    data class Luck(val add: Double) : ArtBonus()
    /** Širší pásmo tempa štětce. */
    data class Band(val add: Double) : ArtBonus()
    /** Místo navíc pro čekající nález (jen celé – kvalita ho nemění). */
    object Slot : ArtBonus()
    data class Many(val list: List<ArtBonus>) : ArtBonus()
}

/**
 * Naleziště = sběrné místo Archeologie. Pořadí podle [GatherSpot.code]; první je odkryté od začátku, další se
 * odkrývají prospektorováním (docs/adr/0123).
 */
object DigSites {
    val ALL: List<GatherSpot> get() = GatherSpot.entries.filter { it.skill == Skill.ARCHAEOLOGY }
    fun index(site: GatherSpot): Int = ALL.indexOf(site)
    fun next(site: GatherSpot): GatherSpot? = ALL.getOrNull(index(site) + 1)
    fun prev(site: GatherSpot): GatherSpot? = ALL.getOrNull(index(site) - 1)

    /**
     * Barva naleziště (tmavá, střední, světlá, odlesk) – paleta tekutin alchymistických lahviček podle pořadí
     * (1. naleziště = tier 1 …). Lahviček je 20, takže barvy vystačí i na naleziště v dalších lokacích.
     */
    fun colors(site: GatherSpot): IntArray = cz.uhk.macroflow.pokemon.alchemy.AlchemyArt.liquid(index(site).coerceAtLeast(0) + 1)
}

/**
 * Obchod archeoložky Sarie (docs/adr/0142): záložky, výkup surovin z hrobky za 🪙 po různých dávkách
 * a druhá měna – bedny a restaurování jdou zaplatit Střepy, nebo 🪙.
 */
object SariaTrade {
    enum class Tab(val label: String) { FINDS("Nálezy"), SELL("Výkup"), CRATES("Bedny"), RESTORE("Dílna") }

    /** Co Saria vykupuje a kolik 🪙 dá za kus (vzácnější surovina = víc). Střepy nevykupuje – jsou to její peníze. */
    val BUYBACK: List<Pair<Resource, Int>> = listOf(
        Resource.DIG_COIN to Archaeology.COIN_VALUE, Resource.DIG_BONE to 1, Resource.DIG_VERTEBRA to 4, Resource.DIG_AMBER to 8)

    fun price(r: Resource): Int = BUYBACK.firstOrNull { it.first == r }?.second ?: 0

    /** Kolik 🪙 stojí jeden Střep, když hráč platí mincemi. */
    const val COINS_PER_SHARD = 2

    fun coinPrice(shards: Int): Int = shards * COINS_PER_SHARD

    /** Dávky k prodeji: 1, 10, 50 (jen menší než zásoba) a „vše“ = celá zásoba. */
    fun lots(owned: Int): List<Int> = if (owned <= 0) emptyList() else (listOf(1, 10, 50).filter { it < owned } + owned).distinct()
}

/** Unikátní nálezy. Kód je trvalý (ukládá se), nikdy ho neměnit. */
enum class Artifact(
    val code: Int,
    val label: String,
    val category: ArtCategory,
    val rarity: Rarity,
    val site: GatherSpot,
    val bonus: ArtBonus,
    val description: String
) {
    // ── 1. U Žeber ──
    LEAF_PRINT(1, "Otisk listu", ArtCategory.FOSSIL, Rarity.COMMON, GatherSpot.DIG_RIBS, ArtBonus.Xp(Skill.ORCHARD, 0.03),
        "Kámen, do kterého se kdysi otiskl list. Strom, ze kterého spadl, už nikdo nepamatuje."),
    ARH_COPPER(2, "Měděná mince Arhu", ArtCategory.COIN, Rarity.UNCOMMON, GatherSpot.DIG_RIBS, ArtBonus.Drop(0.02),
        "Zelená měděná mince říše Arh. Na líci tvář, kterou někdo pečlivě vyškrábal."),
    AMMONITE(3, "Amonit", ArtCategory.FOSSIL, Rarity.RARE, GatherSpot.DIG_RIBS, ArtBonus.Eff(Skill.FISHING, 0.04),
        "Spirála mořského tvora. Tady bývalo moře – nebo si to aspoň písek pamatuje."),
    NAME_TABLET(4, "Destička se jménem", ArtCategory.TABLET, Rarity.EPIC, GatherSpot.DIG_RIBS, ArtBonus.Xp(Skill.ARCHAEOLOGY, 0.06),
        "Hliněná destička s jediným vyrytým jménem. Když ho čteš nahlas, písek kolem ztichne."),
    DEATH_MASK(5, "Zlatá posmrtná maska", ArtCategory.RELIC, Rarity.LEGENDARY, GatherSpot.DIG_RIBS, ArtBonus.XpAll(0.04),
        "Zlatá maska bez úst. Kdo ji nosil, neměl už co říct – nebo nesměl."),
    // ── 2. Závětří duny ──
    SHELL(6, "Zkamenělá mušle", ArtCategory.FOSSIL, Rarity.COMMON, GatherSpot.DIG_DUNE, ArtBonus.Xp(Skill.FISHING, 0.03),
        "Mušle z kamene. Když ji přiložíš k uchu, šumí v ní písek, ne moře."),
    ARH_SILVER(7, "Stříbrná mince Arhu", ArtCategory.COIN, Rarity.UNCOMMON, GatherSpot.DIG_DUNE, ArtBonus.Find(0.05),
        "Stříbrná mince s vahami na rubu. Stejnými, jaké drží socha v Ozvěně."),
    AMBER_FLY(8, "Jantar s muškou", ArtCategory.RELIC, Rarity.RARE, GatherSpot.DIG_DUNE, ArtBonus.Xp(Skill.BUG_CATCHING, 0.05),
        "Kapka pryskyřice s muškou uvnitř. Křídla má pořád roztažená, jako by chtěla odletět."),
    BONE_FLUTE(9, "Kostěná flétna", ArtCategory.RELIC, Rarity.EPIC, GatherSpot.DIG_DUNE, ArtBonus.Afk(Skill.ARCHAEOLOGY, 2),
        "Flétna z dutého kostního článku. Hraje jen jeden tón – ten, kterým vítr zpívá nad hrobkou."),
    COLOSSUS_SKULL(10, "Lebka Prastarého", ArtCategory.COLOSSUS, Rarity.LEGENDARY, GatherSpot.DIG_DUNE, ArtBonus.Find(0.10),
        "Obří lebka s prázdnými očnicemi velkými jako okna. Prastarý byl první, koho Svět zapomněl."),
    // ── 3. U povalené stély ──
    GLYPH_SHARD(11, "Úlomek stély s glyfem", ArtCategory.TABLET, Rarity.COMMON, GatherSpot.DIG_STELE, ArtBonus.Xp(Skill.CRAFTING, 0.03),
        "Kus stély s modrým glyfem. Glyf znamená „jméno“ – nebo „ztráta“. V jazyce Arhu je to jedno slovo."),
    CLAW_PRINT(12, "Otisk drápu", ArtCategory.FOSSIL, Rarity.UNCOMMON, GatherSpot.DIG_STELE, ArtBonus.Catch(0.02),
        "Otisk tříprstého drápu v kameni. Makromon, který ho zanechal, šel směrem k hrobce."),
    ARH_GOLD(13, "Zlatá mince Arhu", ArtCategory.COIN, Rarity.RARE, GatherSpot.DIG_STELE, ArtBonus.Drop(0.05),
        "Těžká zlatá mince. Na obou stranách je stejný nápis: „Pamatuj.“"),
    NAME_SCROLL(14, "Svitek zapomenutých jmen", ArtCategory.TABLET, Rarity.EPIC, GatherSpot.DIG_STELE, ArtBonus.Luck(0.15),
        "Dlouhý svitek, hustě popsaný jmény. Každé je přeškrtnuté jinou rukou."),
    COLOSSUS_JAW(15, "Čelist Prastarého", ArtCategory.COLOSSUS, Rarity.LEGENDARY, GatherSpot.DIG_STELE, ArtBonus.Luck(0.25),
        "Spodní čelist se zuby jako sloupy. Jeden zub chybí – někdo si ho vzal jako talisman."),
    // ── 4. Chrámové schody ──
    PAINTED_SHARD(16, "Malovaný střep", ArtCategory.RELIC, Rarity.COMMON, GatherSpot.DIG_STEPS, ArtBonus.Eff(Skill.ARCHAEOLOGY, 0.04),
        "Střep z misky s modrým vzorem vln. Malíř se třikrát spletl a pokaždé to opravil."),
    BLUE_GLYPH(17, "Modrý glyf", ArtCategory.RELIC, Rarity.UNCOMMON, GatherSpot.DIG_STEPS, ArtBonus.Xp(Skill.HARVESTING, 0.04),
        "Glyf z lapisu vylomený ze sloupu chrámu. Ve tmě slabě modře svítí."),
    TRILOBITE(18, "Trilobit", ArtCategory.FOSSIL, Rarity.RARE, GatherSpot.DIG_STEPS, ArtBonus.Eff(Skill.MINING, 0.05),
        "Článkovaný tvor stočený do klubíčka. Takhle se schovával – a takhle ho našel čas."),
    KUSTOD_SEAL(19, "Pečeť Kustodiátu", ArtCategory.COIN, Rarity.EPIC, GatherSpot.DIG_STEPS, ArtBonus.Band(0.10),
        "Bronzová pečeť s číslem 019. Kustodiát tu byl dávno před tebou – a něco tu zapečetil."),
    COLOSSUS_SPINE(20, "Páteř Prastarého", ArtCategory.COLOSSUS, Rarity.LEGENDARY, GatherSpot.DIG_STEPS, ArtBonus.AfkAll(2),
        "Řada obratlů dlouhá jako schodiště. Prastarý se po ní kdysi vztyčil nad celý svět."),
    // ── 5. Kostnice ──
    BONE_AMULET(21, "Kostěný amulet", ArtCategory.RELIC, Rarity.COMMON, GatherSpot.DIG_OSSUARY, ArtBonus.Xp(Skill.CATCHING, 0.03),
        "Amulet z kosti vyřezaný do tvaru oka. Zavřeného."),
    MAKRO_TOOTH(22, "Zub Makromona", ArtCategory.BONE, Rarity.UNCOMMON, GatherSpot.DIG_OSSUARY, ArtBonus.Multi(Skill.LOGGING, 0.03),
        "Zahnutý tesák neznámého Makromona. V Makrodexu takový druh není."),
    FISH_PRINT(23, "Otisk ryby", ArtCategory.FOSSIL, Rarity.RARE, GatherSpot.DIG_OSSUARY, ArtBonus.Multi(Skill.FISHING, 0.05),
        "Celá ryba v kameni, i s ploutvemi. Pod ní menší otisk – a pod ním ještě menší."),
    SMALL_SKULL(24, "Lebka malého Makromona", ArtCategory.BONE, Rarity.EPIC, GatherSpot.DIG_OSSUARY, ArtBonus.Catch(0.05),
        "Lebka s dvěma růžky. Pochovali ho pečlivě, s korálky kolem krku."),
    COLOSSUS_RIBS(25, "Žebra Prastarého", ArtCategory.COLOSSUS, Rarity.LEGENDARY, GatherSpot.DIG_OSSUARY, ArtBonus.Slot,
        "Obří zakřivená žebra. Pod nimi se dá stát jako v kostele."),
    // ── 6. Prašná rokle ──
    SANDGLASS(26, "Přesýpací hodiny", ArtCategory.RELIC, Rarity.COMMON, GatherSpot.DIG_RAVINE, ArtBonus.Xp(Skill.ARCHAEOLOGY, 0.04),
        "Přesýpací hodiny bez písku. Ať je otočíš, jak chceš, čas v nich stojí."),
    ARH_SEAL(27, "Arhská pečeť", ArtCategory.COIN, Rarity.UNCOMMON, GatherSpot.DIG_RAVINE, ArtBonus.Drop(0.04),
        "Pečetidlo s vahami a okem. Jím se v Arhu potvrzovalo, že něco bylo zapomenuto."),
    RAPTOR_EGG(28, "Zkamenělé vejce", ArtCategory.FOSSIL, Rarity.RARE, GatherSpot.DIG_RAVINE, ArtBonus.Xp(Skill.CATCHING, 0.06),
        "Vejce z kamene, studené a těžké. Když ho držíš dlouho, zdá se ti, že uvnitř něco klepe."),
    CROWN_SHARD(29, "Úlomek koruny", ArtCategory.RELIC, Rarity.EPIC, GatherSpot.DIG_RAVINE, ArtBonus.XpAll(0.05),
        "Zlatý hrot koruny posázený jantarem. Král, který ji nosil, nemá jméno v žádném seznamu."),
    COLOSSUS_PELVIS(30, "Pánev Prastarého", ArtCategory.COLOSSUS, Rarity.LEGENDARY, GatherSpot.DIG_RAVINE, ArtBonus.Multi(Skill.ARCHAEOLOGY, 0.10),
        "Pánevní kost velká jako brána. Prastarý na ní nesl celou svou váhu – a váhu všeho zapomenutého."),
    // ── 7. Zapečetěná komora ──
    ASH_URN(31, "Pohřební urna", ArtCategory.RELIC, Rarity.COMMON, GatherSpot.DIG_CHAMBER, ArtBonus.Xp(Skill.MINING, 0.04),
        "Urna s víčkem zalitým voskem. Uvnitř nic není – ani popel."),
    ORACLE_BONE(32, "Věštecká kost", ArtCategory.BONE, Rarity.UNCOMMON, GatherSpot.DIG_CHAMBER, ArtBonus.Luck(0.10),
        "Lopatka se spálenými prasklinami. Věštba z ní říká jen: „Najdou tě.“"),
    SEA_LILY(33, "Zkamenělá lilie", ArtCategory.FOSSIL, Rarity.RARE, GatherSpot.DIG_CHAMBER, ArtBonus.Xp(Skill.ORCHARD, 0.06),
        "Mořská lilie z kamene, stonek z drobných koleček. Nikdy nekvetla, a přesto je krásná."),
    KING_LIST(34, "Seznam králů", ArtCategory.TABLET, Rarity.EPIC, GatherSpot.DIG_CHAMBER, ArtBonus.Find(0.10),
        "Kamenná deska se jmény králů Arhu. U posledního je jen prázdné místo – a otisk dlaně."),
    COLOSSUS_CLAW(35, "Tlapa Prastarého", ArtCategory.COLOSSUS, Rarity.LEGENDARY, GatherSpot.DIG_CHAMBER, ArtBonus.Band(0.15),
        "Přední tlapa se třemi drápy. Je složená, jako by pořád něco držela."),
    // ── 8. Srdce hrobky ──
    GOLD_BEAD(36, "Zlatý korálek", ArtCategory.RELIC, Rarity.COMMON, GatherSpot.DIG_HEART, ArtBonus.Drop(0.03),
        "Drobný zlatý korálek z náhrdelníku, který se roztrhl před tisíci lety."),
    OBSIDIAN_BLADE(37, "Obsidiánová čepel", ArtCategory.RELIC, Rarity.UNCOMMON, GatherSpot.DIG_HEART, ArtBonus.Eff(Skill.LOGGING, 0.05),
        "Černá čepel ostrá jako první den. Odráží tvář, ale ne tu tvoji."),
    DRAGON_FOSSIL(38, "Otisk dračího křídla", ArtCategory.FOSSIL, Rarity.RARE, GatherSpot.DIG_HEART, ArtBonus.Catch(0.05),
        "Blána a kosti křídla v kameni. Drakirra by ho poznala."),
    WORLD_TABLET(39, "Destička Prvního jména", ArtCategory.TABLET, Rarity.EPIC, GatherSpot.DIG_HEART, ArtBonus.XpAll(0.06),
        "Nejstarší destička v hrobce. Je na ní jméno samotného Světa – a vedle něj tvoje."),
    HEART_STONE(40, "Srdeční kámen Prastarého", ArtCategory.COLOSSUS, Rarity.LEGENDARY, GatherSpot.DIG_HEART,
        ArtBonus.Many(listOf(ArtBonus.XpAll(0.05), ArtBonus.Find(0.05))),
        "Rudý kámen, který leží tam, kde Prastarý míval srdce. Pořád je teplý. Pořád slabě tluče."),
    // ── 9. Břeh řeky (Prales Prastarého, 2000 let zpátky – docs/adr/0153) ──
    PAINTED_PEBBLE(41, "Malovaný oblázek", ArtCategory.RELIC, Rarity.COMMON, GatherSpot.DIG_RIVERBANK, ArtBonus.Xp(Skill.FISHING, 0.05),
        "Oblázek s namalovaným okem. Děti Arhu je házely do řeky pro štěstí – dno Prašné rokle jich bude jednou plné."),
    FRESH_TABLET(42, "Čerstvá destička", ArtCategory.TABLET, Rarity.UNCOMMON, GatherSpot.DIG_RIVERBANK, ArtBonus.Xp(Skill.ARCHAEOLOGY, 0.06),
        "Destička je ještě měkká a vrypy po rydle se lesknou. Je na ní jméno – a přes něj otisk palce, který ho smazal."),
    NEW_COPPER(43, "Nová měděná mince Arhu", ArtCategory.COIN, Rarity.RARE, GatherSpot.DIG_RIVERBANK, ArtBonus.Drop(0.05),
        "Stejná mince, jakou jsi vykopal v hrobce – jen lesklá a tvář na ní je celá. Konečně víš, komu ji vyškrábali."),
    REED_TRAP(44, "Proutěná vrš", ArtCategory.RELIC, Rarity.EPIC, GatherSpot.DIG_RIVERBANK, ArtBonus.Multi(Skill.FISHING, 0.06),
        "Vrš upletená z rákosu, uvnitř se ještě mrská ryba. Pustil jsi ji zpátky. Asi."),
    ANCIENT_SCALE(45, "Šupina Prastarého", ArtCategory.RELIC, Rarity.LEGENDARY, GatherSpot.DIG_RIVERBANK,
        ArtBonus.Many(listOf(ArtBonus.Xp(Skill.ARCHAEOLOGY, 0.08), ArtBonus.Find(0.05))),
        "Šupina velká jako štít a ještě teplá. Spadla mu z boku, když se ve spánku převalil – řeka ji odnesla až sem."),
    // ── 10. Obětní jáma u chrámu ──
    INCENSE_CONE(46, "Kužel kadidla", ArtCategory.RELIC, Rarity.COMMON, GatherSpot.DIG_OFFERING, ArtBonus.Afk(Skill.ARCHAEOLOGY, 1),
        "Kužel z pryskyřice, napůl spálený. Voní přesně jako chrám, když do něj vejdeš – teď i za dva tisíce let."),
    OFFERING_BOWL(47, "Obětní miska", ArtCategory.RELIC, Rarity.UNCOMMON, GatherSpot.DIG_OFFERING, ArtBonus.Xp(Skill.COOKING, 0.05),
        "Miska s kaší, ještě teplá. Lžíce v ní stojí sama. Pro Prastarého je to drobek – ale někdo ji vařil celé ráno."),
    CHRONICLER_SEAL(48, "Pečeť kronikáře", ArtCategory.COIN, Rarity.RARE, GatherSpot.DIG_OFFERING, ArtBonus.Luck(0.12),
        "Váleček, který po převálení otiskne postavu s korunou a hvězdou v dlani. Tu samou, co je na stéle."),
    LAPIS_EYE(49, "Lapisové oko", ArtCategory.RELIC, Rarity.EPIC, GatherSpot.DIG_OFFERING, ArtBonus.Band(0.12),
        "Oko z lapisu, které chybí soše v chrámu. Někdo ho vylomil a zakopal sem, aby se nedívalo. Na koho?"),
    STAR_IN_HAND(50, "Hvězda z dlaně", ArtCategory.RELIC, Rarity.LEGENDARY, GatherSpot.DIG_OFFERING, ArtBonus.XpAll(0.06),
        "Hvězda z hvězdného skla velká jako pěst. Tu drží král na stéle – nebyla to metafora."),
    // ── 11. Pod bokem Prastarého ──
    SHED_CLAW(51, "Obroušený dráp", ArtCategory.BONE, Rarity.COMMON, GatherSpot.DIG_FLANK, ArtBonus.Eff(Skill.ARCHAEOLOGY, 0.05),
        "Kus drápu, který si Prastarý obrousil o kámen. Na kameni je pořád vidět, kde se drbal."),
    BIRD_EGG(52, "Vajíčko z hřbetu", ArtCategory.FOSSIL, Rarity.UNCOMMON, GatherSpot.DIG_FLANK, ArtBonus.Catch(0.04),
        "Modré vajíčko z hnízda v mechu na jeho hřbetě. Spadlo, ale nerozbilo se – mech je měkký a Prastarý dýchá pomalu."),
    LOST_TOOTH(53, "Ztracený zub", ArtCategory.BONE, Rarity.RARE, GatherSpot.DIG_FLANK, ArtBonus.Xp(Skill.CATCHING, 0.06),
        "Zub velký jako dýka – ten, který chybí v Čelisti v hrobce. Nikdo si ho nevzal jako talisman. Vypadl mu sám a tys ho našel první."),
    BREATH_GLASS(54, "Sklo z výdechu", ArtCategory.RELIC, Rarity.EPIC, GatherSpot.DIG_FLANK, ArtBonus.Afk(Skill.ARCHAEOLOGY, 3),
        "Kapka skla ve tvaru obláčku. Tak vypadá jeden jeho výdech, když dopadne do písku – a ten jeden výdech trval hodinu."),
    BREATH_CHRONICLE(55, "Kronika nádechů", ArtCategory.TABLET, Rarity.LEGENDARY, GatherSpot.DIG_FLANK,
        ArtBonus.Many(listOf(ArtBonus.XpAll(0.04), ArtBonus.Luck(0.10))),
        "Svitek, do kterého lidé Arhu zapisovali každý jeho nádech. Řádků jsou tisíce. Poslední je prázdný – a čeká.");

    companion object {
        fun fromCode(code: Int) = entries.firstOrNull { it.code == code }
        fun of(site: GatherSpot) = entries.filter { it.site == site }
        val COLOSSUS: List<Artifact> get() = entries.filter { it.category == ArtCategory.COLOSSUS }
    }
}

/** Sady nálezů – kdo má všechny kusy (v jakékoli kvalitě), dostane bonus sady. */
enum class ArtifactSet(val label: String, val members: List<Artifact>, val bonus: ArtBonus?, val description: String) {
    ARH_COINS("Poklad říše Arh", listOf(Artifact.ARH_COPPER, Artifact.ARH_SILVER, Artifact.ARH_GOLD, Artifact.ARH_SEAL),
        ArtBonus.Drop(0.10), "Všechny mince a pečeť Arhu."),
    FOSSILS("Kamenná paměť", listOf(Artifact.LEAF_PRINT, Artifact.SHELL, Artifact.AMMONITE, Artifact.CLAW_PRINT, Artifact.TRILOBITE,
        Artifact.FISH_PRINT, Artifact.RAPTOR_EGG, Artifact.SEA_LILY, Artifact.DRAGON_FOSSIL),
        ArtBonus.EffAll(0.10), "Všech devět zkamenělin."),
    NAMES("Zapomenutá jména", listOf(Artifact.NAME_TABLET, Artifact.GLYPH_SHARD, Artifact.NAME_SCROLL, Artifact.KING_LIST, Artifact.WORLD_TABLET),
        ArtBonus.Many(listOf(ArtBonus.Xp(Skill.ARCHAEOLOGY, 0.15), ArtBonus.Luck(0.10))), "Všechny destičky a svitky se jmény."),
    BURIAL("Pohřební výbava", listOf(Artifact.DEATH_MASK, Artifact.AMBER_FLY, Artifact.BONE_FLUTE, Artifact.PAINTED_SHARD, Artifact.BLUE_GLYPH,
        Artifact.BONE_AMULET, Artifact.SANDGLASS, Artifact.CROWN_SHARD, Artifact.ASH_URN, Artifact.GOLD_BEAD, Artifact.OBSIDIAN_BLADE),
        ArtBonus.AfkAll(2), "Celá výbava hrobky."),
    BONES("Kosti z kostnice", listOf(Artifact.MAKRO_TOOTH, Artifact.SMALL_SKULL, Artifact.ORACLE_BONE, Artifact.KUSTOD_SEAL),
        ArtBonus.Catch(0.05), "Kosti neznámých Makromonů a pečeť, která je hlídala."),
    COLOSSUS("Kostra Prastarého", Artifact.COLOSSUS, null, "Všech sedm částí Prastarého – dá se vzkřísit."),
    // Prales Prastarého (docs/adr/0153)
    THEN_AND_NOW("Tehdy a teď", listOf(Artifact.ARH_COPPER, Artifact.NEW_COPPER, Artifact.NAME_TABLET, Artifact.FRESH_TABLET),
        ArtBonus.Many(listOf(ArtBonus.Find(0.08), ArtBonus.Drop(0.05))), "Stejná mince a stejná destička – jednou z hrobky, jednou z doby, kdy byly nové."),
    LIVING_ONE("Živý Prastarý", listOf(Artifact.ANCIENT_SCALE, Artifact.STAR_IN_HAND, Artifact.BREATH_CHRONICLE, Artifact.LOST_TOOTH, Artifact.SHED_CLAW),
        ArtBonus.Many(listOf(ArtBonus.Xp(Skill.ARCHAEOLOGY, 0.15), ArtBonus.AfkAll(2))), "Všechno, co po sobě Prastarý nechal, když ještě dýchal.");

    companion object {
        fun complete(owned: Set<Artifact>) = entries.filter { owned.containsAll(it.members) }
    }
}

object Archaeology {

    /** Základní šance na nález při jednom TIKu. */
    const val BASE_FIND = 0.05
    /** Kolik nálezů může čekat na vykopání bez stromu a bonusů. */
    const val BASE_SLOTS = 3
    const val MAX_SLOTS = 9
    /** Bedny na nálezy u Sarie: každá další úroveň = +1 místo, cena ve Střepech. */
    val CRATE_COSTS = listOf(150, 400, 900)
    /** Po kolika vykopaných nálezech na nalezišti se najde stopa k dalšímu. */
    const val CLUE_AFTER = 3
    /** Výměna Staré mince za 🪙 u archeoložky. */
    const val COIN_VALUE = 5
    /** Pokusů sondou při prospektorování. */
    const val BASE_PROBES = 6

    /** Cena prospektorování naleziště ve Střepech (index naleziště). */
    fun prospectCost(siteIndex: Int): Int = listOf(0, 30, 60, 100, 160, 240, 350, 500, 700, 850, 1000).getOrElse(siteIndex) { 1200 }

    fun findChance(findBonus: Double): Double = (BASE_FIND * (1 + findBonus)).coerceAtMost(0.5)

    /** Váhy vzácností se štěstím: čím vzácnější, tím víc ho štěstí zvedne. */
    fun rarityWeights(luck: Double): Map<Rarity, Double> =
        Rarity.entries.associateWith { it.weight * (1 + luck * it.ordinal) }

    fun rollRarity(luck: Double, rng: Random): Rarity {
        val w = rarityWeights(luck)
        var r = rng.nextDouble() * w.values.sum()
        for ((k, v) in w) { if (r < v) return k; r -= v }
        return Rarity.COMMON
    }

    /** Nález z katalogu naleziště dané vzácnosti (když tam taková není, o stupeň běžnější). */
    fun pick(site: GatherSpot, rarity: Rarity): Artifact? {
        val cat = Artifact.of(site)
        for (r in rarity.ordinal downTo 0) cat.firstOrNull { it.rarity.ordinal == r }?.let { return it }
        return cat.firstOrNull()
    }

    /**
     * Hody na nálezy za [ticks] TIKů. Nové nálezy se přidají jen do volných míst ([freeSlots]);
     * když je plno, další TIKy dál vynášejí suroviny, ale nálezy nepadají.
     */
    fun rollFinds(site: GatherSpot, ticks: Int, findBonus: Double, luck: Double, freeSlots: Int, rng: Random = Random.Default): List<Artifact> {
        if (site.skill != Skill.ARCHAEOLOGY || freeSlots <= 0) return emptyList()
        val p = findChance(findBonus)
        val out = mutableListOf<Artifact>()
        repeat(ticks) {
            if (out.size >= freeSlots) return out
            if (rng.nextDouble() < p) pick(site, rollRarity(luck, rng))?.let { out += it }
        }
        return out
    }

    // ── Bonusy ──

    private fun flat(b: ArtBonus): List<ArtBonus> = if (b is ArtBonus.Many) b.list.flatMap { flat(it) } else listOf(b)

    /** Všechny aktivní bonusy s násobitelem kvality (sady mají násobitel 1). */
    fun active(finds: Map<Artifact, Quality>): List<Pair<ArtBonus, Double>> =
        finds.flatMap { (a, q) -> flat(a.bonus).map { it to q.mult } } +
            ArtifactSet.complete(finds.keys).flatMap { s -> s.bonus?.let { flat(it).map { b -> b to 1.0 } }.orEmpty() }

    /** Součet hodnot daného druhu bonusu. */
    inline fun <reified B : ArtBonus> sum(finds: Map<Artifact, Quality>, value: (B) -> Double): Double =
        active(finds).sumOf { (b, m) -> if (b is B) value(b) * m else 0.0 }

    fun slots(finds: Map<Artifact, Quality>, treeSlots: Int): Int =
        (BASE_SLOTS + treeSlots + active(finds).count { it.first is ArtBonus.Slot }).coerceAtMost(MAX_SLOTS)

    /** Bonus jednou větou („+3 % XP Sadařství“), [mult] = kvalita. */
    fun bonusText(b: ArtBonus, mult: Double = 1.0): String {
        fun pct(v: Double) = "${(v * mult * 100).roundToInt()} %"
        return when (b) {
            is ArtBonus.Xp -> "+${pct(b.add)} XP ${b.skill.label}"
            is ArtBonus.XpAll -> "+${pct(b.add)} XP všech dovedností"
            is ArtBonus.Eff -> "+${pct(b.add)} efektivita ${b.skill.label}"
            is ArtBonus.EffAll -> "+${pct(b.add)} efektivita všech nástrojů"
            is ArtBonus.Multi -> "+${pct(b.add)} dvojitý kus ${b.skill.label}"
            is ArtBonus.Afk -> "+${max(1, (b.hours * mult).toInt())} h AFK ${b.skill.label}"
            is ArtBonus.AfkAll -> "+${max(1, (b.hours * mult).toInt())} h AFK všech sběrných povolání"
            is ArtBonus.Drop -> "+${pct(b.add)} kořist z Makromonů"
            is ArtBonus.Catch -> "−${pct(b.add)} útěk z ballu"
            is ArtBonus.Find -> "+${pct(b.add)} šance na nález"
            is ArtBonus.Luck -> "+${pct(b.add)} štěstí na vzácné nálezy"
            is ArtBonus.Band -> "+${pct(b.add)} tolerance štětce"
            is ArtBonus.Slot -> "+1 místo pro čekající nález"
            is ArtBonus.Many -> b.list.joinToString(", ") { bonusText(it, mult) }
        }
    }

    // ── Vykopávka (aktivní část) ──

    /**
     * Parametry vykopávky podle vzácnosti: mřížka sondy, kolik políček nález zabírá, kolik vrstev hlíny leží nad ním,
     * pásmo tempa štětce (art px za sekundu), jak často fouká vítr a jak se nález kymácí při vyzvednutí.
     */
    data class DigSpec(
        val cols: Int, val rows: Int,
        val artW: Int, val artH: Int,
        val layers: Int,
        val bandLo: Float, val bandHi: Float,
        val windEverySec: Float,
        val wobble: Float
    )

    fun spec(r: Rarity, bandBonus: Double = 0.0, brushPower: Int = 10): DigSpec {
        val (w, h) = when (r) { Rarity.COMMON -> 2 to 2; Rarity.UNCOMMON -> 3 to 2; Rarity.RARE -> 3 to 3; Rarity.EPIC -> 4 to 3; Rarity.LEGENDARY -> 4 to 4 }
        val layers = when (r) { Rarity.COMMON, Rarity.UNCOMMON -> 2; Rarity.RARE, Rarity.EPIC -> 3; Rarity.LEGENDARY -> 4 }
        // pásmo: střed ~70 px/s, šířka se zužuje se vzácností, rozšiřuje štětcem a bonusy
        val width = (60f - 8f * r.ordinal) * (1f + bandBonus.toFloat() + brushBandBonus(brushPower))
        val mid = 70f
        return DigSpec(7, 9, w, h, layers, (mid - width / 2).coerceAtLeast(8f), mid + width / 2,
            windEverySec = 9f - r.ordinal, wobble = 0.6f + 0.25f * r.ordinal)
    }

    /** Štětec rozšiřuje pásmo: stará 0 %, měděný +10 %, stříbrný +22 %, zlatý +40 %. */
    fun brushBandBonus(power: Int): Float = when {
        power >= 1200 -> 1.0f; power >= 280 -> 0.55f; power >= 150 -> 0.40f; power >= 60 -> 0.22f; power >= 25 -> 0.10f; else -> 0f
    }

    /** Rychlost čištění štětcem (podíl prachu za art px tahu) – lepší štětec čistí rychleji. */
    fun brushRate(power: Int): Float = 0.012f * (1f + brushBandBonus(power) * 1.5f)

    /** Kolik Střepů dá duplikát, který nevylepší kvalitu. */
    fun duplicateShards(a: Artifact): Int = a.rarity.dupShards

    /** Výsledek vykopání: nový nález, lepší kvalita (nahradí starou), nebo duplikát rozložený na Střepy. */
    sealed class Outcome {
        data class New(val a: Artifact, val q: Quality) : Outcome()
        data class Upgraded(val a: Artifact, val from: Quality, val to: Quality) : Outcome()
        data class Duplicate(val a: Artifact, val q: Quality, val shards: Int) : Outcome()
    }

    fun outcome(a: Artifact, q: Quality, owned: Quality?): Outcome = when {
        owned == null -> Outcome.New(a, q)
        q.code > owned.code -> Outcome.Upgraded(a, owned, q)
        else -> Outcome.Duplicate(a, q, duplicateShards(a))
    }

    /** Postup katalogu naleziště: kolik různých nálezů z něj máš. */
    fun catalog(site: GatherSpot, owned: Set<Artifact>): Pair<Int, Int> =
        Artifact.of(site).count { it in owned } to Artifact.of(site).size

    /** Je kostra Prastarého celá? */
    fun colossusComplete(owned: Set<Artifact>): Boolean = owned.containsAll(Artifact.COLOSSUS)
}
