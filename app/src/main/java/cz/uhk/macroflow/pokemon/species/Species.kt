package cz.uhk.macroflow.pokemon.species

import cz.uhk.macroflow.pokemon.Ability
import cz.uhk.macroflow.pokemon.BattleFactory
import cz.uhk.macroflow.pokemon.BiomeType
import cz.uhk.macroflow.pokemon.BiomeType.*
import cz.uhk.macroflow.pokemon.Conditions
import cz.uhk.macroflow.pokemon.Makromon
import cz.uhk.macroflow.pokemon.MakromonType
import cz.uhk.macroflow.pokemon.Move
import cz.uhk.macroflow.pokemon.Rarity
import cz.uhk.macroflow.pokemon.Rarity.*
import cz.uhk.macroflow.pokemon.SpawnCondition
import cz.uhk.macroflow.pokemon.StatEffect
import cz.uhk.macroflow.pokemon.skills.DropFamily

/**
 * Registr všech Makromonů (docs/adr/0067): **jeden záznam = jeden druh**. Odsud se berou
 * Makrodex (AppDatabase), souboje (BattleFactory), spawny (SpawnManager), vývoj, materiály
 * z kořisti (Drops), šance chycení i velikost spritu v souboji.
 *
 * Nový Makromon = nový záznam níže + obrázek `res/drawable/makromon_<2 číslice>_<jméno malými>.png`
 * (např. `makromon_36_tynafi.png`). Nic dalšího není potřeba; volitelně růstová křivka
 * v MakromonGrowthManager a vlastní chování na mapě ve StandardWanderer (jinak výchozí).
 * Verzi databáze kvůli novému druhu zvedat netřeba – Makrodex se zapisuje při každém spuštění.
 */
data class Stats(val hp: Int, val atk: Int, val def: Int, val spd: Int, val level: Int = 1)

/** Vývoj na druh [to] od levelu [level]. */
data class Evolve(val to: String, val level: Int)

/** Kde a jak často se druh objevuje v divočině. Víc spawnů = víc řádků (např. jinde jiná rarita). */
data class Spawn(
    val rarity: Rarity,
    val biomes: List<BiomeType>,
    val conditions: List<SpawnCondition> = listOf(Conditions.ALWAYS)
)

data class Species(
    /** Číslo Makrodexu, např. "036". */
    val id: String,
    /** Vnitřní jméno v soubojích a v uložených datech (VELKÝMI), např. "TYNAFI". Neměnit – je v DB. */
    val name: String,
    /** Jméno v Makrodexu. */
    val displayName: String,
    /** Typ v Makrodexu (text), např. "OHEŇ / SÍLA". */
    val dexType: String,
    val desc: String,
    /** Nápověda, kde druh hledat. */
    val hint: String,
    val stats: Stats = Stats(1, 1, 1, 1),
    /** Typ pro účinnost útoků; null = typ prvního útoku. */
    val type: MakromonType? = null,
    /** Druhý typ (docs/adr/0176); null = jen jeden. */
    val type2: MakromonType? = null,
    /** Schopnost druhu (docs/adr/0176). */
    val ability: Ability? = null,
    /** Startovní útoky (level 1) z roadmapy [Learnsets]. Lambda, protože Move má měnitelné PP – každý souboj dostane nové. */
    val moves: () -> List<Move> = { Learnsets.start(id) },
    val evolves: Evolve? = null,
    val spawns: List<Spawn> = emptyList(),
    /** Materiál, který padá z kořisti (docs/adr/0040). */
    val family: DropFamily = DropFamily.NORMAL,
    /** Násobič šance chycení (nižší = těžší). */
    val catchRate: Float = 1f,
    /** Výška spritu soupeře v souboji (GB pixely). */
    val battleHeight: Float = 28f,
    /** Strážce: vlastní číslo, jméno a sprite, ale statistiky a útoky druhu [guardianOf]. */
    val guardianOf: String? = null,
    /** Výměnou se vyvine v tento druh (docs/adr/0077); null = výměna nic nemění. */
    val tradeEvolvesTo: String? = null
) {
    /** Název obrázku: makromon_36_tynafi. */
    val sprite: String get() = "makromon_${id.takeLast(2)}_${name.lowercase()}"

    /** Základní (level 1) Makromon tohoto druhu. */
    fun create(): Makromon = guardianOf?.let { SpeciesRegistry.create(it).copy(name = name) }
        ?: Makromon(name = name, level = stats.level, maxHp = stats.hp, attack = stats.atk,
            defense = stats.def, speed = stats.spd, moves = moves(), type = type, type2 = type2, ability = ability)

    /** Součet základních statistik – měřítko síly druhu (zkušenosti za výhru, docs/adr/0176). */
    val statTotal: Int get() = (guardianOf?.let { SpeciesRegistry.byId(it)?.stats } ?: stats).let { it.hp + it.atk + it.def + it.spd }
}

object SpeciesRegistry {

    /** Divočina = vše kromě města a vody. */
    val ALL_WILD: List<BiomeType> = BiomeType.values().filter { it != TOWN && it != WATER }

    val ALL: List<Species> = with(BattleFactory) { listOf(

        // 01 - Ignar (ohnivá ještěrka)
        Species("001", "IGNAR", "Ignar", "OHEŇ / STARTER",
            desc = "Ohnivá ještěrka plná energie. Nastartuj svůj metabolismus jako Ignar rozdmýchává svůj ocas!",
            hint = "Ignar tě čeká od samého začátku. Divocí se vyhřívají u ohnišť na Popelavé pláni.",
            stats = Stats(hp = 46, atk = 60, def = 44, spd = 66),
            type = MakromonType.FIRE,
            ability = Ability.BLAZE,
            evolves = Evolve("002", 8),
            spawns = listOf(
                Spawn(COMMON, listOf(TOWN)),
                Spawn(COMMON, listOf(ASH_PLAIN))
            ),
            family = DropFamily.FIRE
        ),

        // 02 - Ignaroc (střední evoluce)
        Species("002", "IGNAROC", "Ignaroc", "OHEŇ / PROGRES",
            desc = "Střední evoluce Ignara. Oheň uvnitř roste spolu s tvojí silou.",
            hint = "Ignar se vyvine na levelu 8. Divoký se vyhřívá na skalách v Horách a do Starého dolu ho táhne žár rudého krystalu.",
            stats = Stats(hp = 58, atk = 72, def = 52, spd = 88),
            type = MakromonType.FIRE,
            ability = Ability.BLAZE,
            evolves = Evolve("003", 20),
            spawns = listOf(Spawn(RARE, listOf(MOUNTAINS, CAVE_MAZE))),
            family = DropFamily.FIRE
        ),

        // 03 - Ignaroth (finální dračí forma)
        Species("003", "IGNAROTH", "Ignaroth", "OHEŇ / DRAK",
            desc = "Finální forma. Dračí oheň a síla. Ultimátní spalovač kalorií.",
            hint = "Ignaroc se vyvine na levelu 20. Divokého potkáš v Horách po 7 check-inech.",
            stats = Stats(hp = 76, atk = 94, def = 70, spd = 108),
            type = MakromonType.FIRE, type2 = MakromonType.DRAGON,
            ability = Ability.BLAZE,
            spawns = listOf(Spawn(EPIC, listOf(MOUNTAINS), listOf(Conditions.MinCheckInCount(7)))),
            family = DropFamily.FIRE,
            battleHeight = 40f
        ),

        // 04 - Aqulin (malý vydří s ploutví)
        Species("004", "AQULIN", "Aqulin", "VODA / STARTER",
            desc = "Malý vydří s ploutví. Hydratace je základ každého výkonu!",
            hint = "Aqulin tě čeká od samého začátku. Divocí loví v leknínech a rákosí Mlžného jezera.",
            stats = Stats(hp = 48, atk = 50, def = 62, spd = 52),
            type = MakromonType.WATER,
            ability = Ability.TORRENT,
            evolves = Evolve("005", 8),
            spawns = listOf(
                Spawn(COMMON, listOf(TOWN)),
                Spawn(COMMON, listOf(MISTY_LAKE))
            ),
            family = DropFamily.WATER
        ),

        // 05 - Aqulind (střední evoluce)
        Species("005", "AQULIND", "Aqulind", "VODA / REGENERACE",
            desc = "Střední evoluce Aqulina. Voda léčí a regeneruje.",
            hint = "Aqulin se vyvine na levelu 8. Divoký se koupe v jezírkách na Louce, ve Hvozdu a v sadu.",
            stats = Stats(hp = 66, atk = 64, def = 80, spd = 66),
            type = MakromonType.WATER,
            ability = Ability.TORRENT,
            evolves = Evolve("006", 20),
            spawns = listOf(Spawn(RARE, listOf(WATER))),
            family = DropFamily.WATER
        ),

        // 06 - Aqulinox (bojovná vodní forma)
        Species("006", "AQULINOX", "Aqulinox", "VODA / SÍLA",
            desc = "Finální forma. Hydro pumpa na maximum. Svaly nabyté vodou a silou.",
            hint = "Aqulind se vyvine na levelu 20. Z jezírek ho vytáhneš po 7 check-inech.",
            stats = Stats(hp = 90, atk = 96, def = 100, spd = 72),
            type = MakromonType.WATER, type2 = MakromonType.FIGHTING,
            ability = Ability.TORRENT,
            spawns = listOf(Spawn(EPIC, listOf(WATER), listOf(Conditions.MinCheckInCount(7)))),
            family = DropFamily.WATER,
            battleHeight = 38f
        ),

        // 07 - Flori (jelínek s listovou korunou)
        Species("007", "FLORI", "Flori", "PŘÍRODA / STARTER",
            desc = "Jelínek s listovou korunou. Zelenina a vláknina jsou tvoji přátelé!",
            hint = "Flori tě čeká od samého začátku. Divocí se pasou v trávě Hvozdu.",
            stats = Stats(hp = 48, atk = 50, def = 52, spd = 54),
            type = MakromonType.GRASS,
            ability = Ability.OVERGROW,
            evolves = Evolve("008", 8),
            spawns = listOf(
                Spawn(COMMON, listOf(TOWN)),
                Spawn(COMMON, listOf(FOREST))
            ),
            family = DropFamily.GRASS
        ),

        // 08 - Florind (střední evoluce)
        Species("008", "FLORIND", "Florind", "PŘÍRODA / RŮST",
            desc = "Střední evoluce Floriho. Rostlinná energie pro každodenní výkon.",
            hint = "Flori se vyvine na levelu 8. Divoký okusuje keře na Louce.",
            stats = Stats(hp = 64, atk = 66, def = 66, spd = 68),
            type = MakromonType.GRASS,
            ability = Ability.OVERGROW,
            evolves = Evolve("009", 20),
            spawns = listOf(Spawn(RARE, listOf(MEADOW))),
            family = DropFamily.GRASS
        ),

        // 09 - Florindra (finální stromová forma)
        Species("009", "FLORINDRA", "Florindra", "PŘÍRODA / MOUDROST",
            desc = "Finální forma. Stromový duch harmonie. Dlouhodobé zdraví těla i mysli.",
            hint = "Florind se vyvine na levelu 20. Ve Hvozdu ji potkáš po 7 check-inech.",
            stats = Stats(hp = 92, atk = 82, def = 92, spd = 76),
            type = MakromonType.GRASS, type2 = MakromonType.PSYCHIC,
            ability = Ability.OVERGROW,
            spawns = listOf(Spawn(EPIC, listOf(FOREST), listOf(Conditions.MinCheckInCount(7)))),
            family = DropFamily.GRASS,
            battleHeight = 36f
        ),

        // 10 - Umbex (temná kulička – smutná ale dobrá)
        Species("010", "UMBEX", "Umbex", "DUCH / TEMNÝ",
            desc = "Shluk špatných vzpomínek a smutku. Vznikne jen z lásky a ztráty. Uvnitř dobrý.",
            hint = "Umbex se toulá v noci po Hvozdu. V Mechové jeskyni je tma pořád – tam i ve dne.",
            stats = Stats(hp = 100, atk = 90, def = 84, spd = 56),
            type = MakromonType.GHOST,
            ability = Ability.LEVITATE,
            spawns = listOf(
                Spawn(EPIC, listOf(FOREST), listOf(Conditions.NIGHT_ONLY)),
                Spawn(EPIC, listOf(CAVE_OPEN))
            ),
            family = DropFamily.GHOST,
            catchRate = 0.7f
        ),

        // 11 - Lumex (světlá kulička – zářivá ale zlá)
        Species("011", "LUMEX", "Lumex", "DUCH / SVĚTLO",
            desc = "Protějšek Umbexe. Zářivý zvenku, ale uvnitř skrývá temné záměry.",
            hint = "Lumex je velmi vzácný. V noci svítí mezi stromy Ztichlého sadu.",
            stats = Stats(hp = 84, atk = 98, def = 68, spd = 100),
            type = MakromonType.GHOST, type2 = MakromonType.FAIRY,
            ability = Ability.SNIPER,
            spawns = listOf(Spawn(LEGENDARY, listOf(QUIET_ORCHARD), listOf(Conditions.NIGHT_ONLY))),
            family = DropFamily.GHOST,
            catchRate = 0.7f
        ),

        // 12 - Spirra (béžová veverka – základ)
        Species("012", "SPIRRA", "Spirra", "NORMÁLNÍ / ZÁKLAD",
            desc = "Béžová veverka se spirálovým ocasem. Základní forma plná potenciálu.",
            hint = "Spirra je nejčastější Makromon. Hledej ji v keřích na Louce!",
            stats = Stats(hp = 48, atk = 50, def = 46, spd = 56),
            type = MakromonType.NORMAL,
            ability = Ability.TECHNICIAN,
            spawns = listOf(Spawn(COMMON, listOf(MEADOW)))
        ),

        // 13 - Flamirra (ohnivá veverka)
        Species("013", "FLAMIRRA", "Flamirra", "OHEŇ / EVOLUCE",
            desc = "Ohnivá evoluce Spirry. Zlatooranžová spirála spaluje tuky jako šílená. Má ráda, když se pořádně zapotíš – Spirra se v ni promění, když spolu spálíte hodně kalorií pohybem.",
            hint = "Vyvine se ze Spirry, která s tebou pořádně zapotí. Divoké se drží u ohnišť Popelavé pláně.",
            stats = Stats(hp = 70, atk = 116, def = 62, spd = 96),
            type = MakromonType.FIRE,
            ability = Ability.FLAME_BODY,
            spawns = listOf(Spawn(RARE, listOf(ASH_PLAIN))),
            family = DropFamily.FIRE
        ),

        // 14 - Aquirra (vodní veverka)
        Species("014", "AQUIRRA", "Aquirra", "VODA / EVOLUCE",
            desc = "Vodní evoluce Spirry. Teal modrá spirála pro dokonalou hydrataci. Má ráda, když se pořádně napiješ – Spirra se v ni promění, když spolu vypijete spoustu vody.",
            hint = "Vyvine se ze Spirry, se kterou se pořádně napiješ. Divoké plavou v rákosí Mlžného jezera.",
            stats = Stats(hp = 112, atk = 74, def = 88, spd = 66),
            type = MakromonType.WATER,
            ability = Ability.WATER_VEIL,
            spawns = listOf(Spawn(RARE, listOf(MISTY_LAKE))),
            family = DropFamily.WATER
        ),

        // 15 - Verdirra (grass veverka)
        Species("015", "VERDIRRA", "Verdirra", "PŘÍRODA / EVOLUCE",
            desc = "Travní evoluce Spirry. Zelená spirála pro sílu ze země. Má ráda, když má vláknina svou míru – Spirra se v ni promění po pár dnech v řadě se správnou dávkou vlákniny.",
            hint = "Vyvine se ze Spirry, se kterou jíš zeleninu den co den. Divoké žijí v houštinách Hvozdu.",
            stats = Stats(hp = 84, atk = 88, def = 102, spd = 66),
            type = MakromonType.GRASS,
            ability = Ability.REGENERATION,
            spawns = listOf(Spawn(RARE, listOf(FOREST))),
            family = DropFamily.GRASS
        ),

        // 16 - Shadirra (dark/ghost veverka)
        Species("016", "SHADIRRA", "Shadirra", "DUCH / EVOLUCE",
            desc = "Temná evoluce Spirry. Fialová spirála skrývající tajemství noci. Má ráda, když si večer zdravě zamlsáš – Spirra se v ni promění po řadě nočních svačinek.",
            hint = "Vyvine se ze Spirry, se kterou si večer zdravě zamlsáš. Divoké v noci bloudí Bludnou bažinou.",
            stats = Stats(hp = 68, atk = 98, def = 64, spd = 110),
            type = MakromonType.GHOST,
            ability = Ability.SNIPER,
            spawns = listOf(Spawn(RARE, listOf(SWAMP), listOf(Conditions.NIGHT_ONLY))),
            family = DropFamily.GHOST
        ),

        // 17 - Charmirra (fairy veverka)
        Species("017", "CHARMIRRA", "Charmirra", "VÍLA / EVOLUCE",
            desc = "Fairy evoluce Spirry. Růžová pastelová spirála plná šarmu. Má ráda dlouhé procházky – Spirra se v ni promění, když spolu nachodíte spoustu kroků.",
            hint = "Vyvine se ze Spirry, se kterou nachodíš spoustu kilometrů. Divoké se procházejí po Louce.",
            stats = Stats(hp = 88, atk = 84, def = 96, spd = 74),
            type = MakromonType.FAIRY,
            ability = Ability.CUTE_CHARM,
            spawns = listOf(Spawn(RARE, listOf(MEADOW))),
            family = DropFamily.FAIRY
        ),

        // 18 - Glacirra (ledová veverka)
        Species("018", "GLACIRRA", "Glacirra", "LED / EVOLUCE",
            desc = "Ledová evoluce Spirry. Chladná a precizní jako tvůj tréninkový plán. Má ráda, když poctivě dřeš v posilovně – Spirra se v ni promění po spoustě zapsaných sérií.",
            hint = "Vyvine se ze Spirry, se kterou poctivě dřeš v posilovně. Divoké hledej ve studených Horách.",
            stats = Stats(hp = 76, atk = 94, def = 96, spd = 74),
            type = MakromonType.ICE,
            ability = Ability.FROST_BODY,
            spawns = listOf(Spawn(EPIC, listOf(MOUNTAINS))),
            family = DropFamily.WATER
        ),

        // 19 - Drakirra (dragon veverka – skrytá evoluce)
        Species("019", "DRAKIRRA", "Drakirra", "DRAK / SKRYTÁ EVOLUCE",
            desc = "Tajemná dračí evoluce Spirry. Zlatá a teal spirála plná prastaré síly.",
            hint = "Tajná evoluce Spirry. Ani Spirra neví, jak se jí stát – zatím ji jde jen ulovit.",
            stats = Stats(hp = 86, atk = 104, def = 82, spd = 92),
            type = MakromonType.DRAGON,
            ability = Ability.MULTISCALE,
            spawns = listOf(Spawn(LEGENDARY, ALL_WILD, listOf(Conditions.MinCheckInCount(30)))),
            family = DropFamily.DRAGON,
            catchRate = 0.55f,
            battleHeight = 34f
        ),

        // 20 - Finlet (malá akvarijní rybka)
        Species("020", "FINLET", "Finlet", "VODA / SLABÝ",
            desc = "Malá průhledná rybka. Každý začátek je malý, ale i Finlet může být mocný.",
            hint = "Finlet je velmi běžný. Chytíš ho v jezírkách na Louce, ve Hvozdu i v sadu.",
            stats = Stats(hp = 30, atk = 20, def = 30, spd = 70),
            type = MakromonType.WATER,
            ability = Ability.SPEEDY,
            evolves = Evolve("021", 15),
            spawns = listOf(Spawn(COMMON, listOf(WATER))),
            family = DropFamily.WATER
        ),

        // 21 - Serpfin (obří rybohadí monstrum)
        Species("021", "SERPFIN", "Serpfin", "VODA / SÍLA",
            desc = "Obří rybohadí monstrum. Důkaz že konzistence přináší brutální transformaci.",
            hint = "Finlet se vyvine na levelu 15. Po 3 check-inech ho vzácně vytáhneš i z jezírek.",
            stats = Stats(hp = 96, atk = 104, def = 78, spd = 72),
            type = MakromonType.WATER, type2 = MakromonType.DRAGON,
            ability = Ability.MULTISCALE,
            spawns = listOf(Spawn(RARE, listOf(WATER), listOf(Conditions.MinCheckInCount(3)))),
            family = DropFamily.WATER,
            catchRate = 0.65f,
            battleHeight = 42f
        ),

        // 22 - Mycit (malá koloniální myška s krystalky)
        Species("022", "MYCIT", "Mycit", "NORMÁLNÍ / KOLONIE",
            desc = "Malá myška s krystalky. Žijí v koloniích a staví primitivní domečky.",
            hint = "Mycit je velmi běžný na Louce. Jedna kolonie žije i v Bludné bažině – výpary jí nevadí.",
            stats = Stats(hp = 46, atk = 48, def = 42, spd = 62),
            type = MakromonType.NORMAL,
            ability = Ability.TECHNICIAN,
            evolves = Evolve("023", 14),
            spawns = listOf(Spawn(COMMON, listOf(MEADOW, SWAMP)))
        ),

        // 23 - Mydrus (druidský vůdce, pozřený jedem)
        Species("023", "MYDRUS", "Mydrus", "JED / DRUID",
            desc = "Druidský vůdce kolonie. Pozřen jedem, ale imunní. Chrání své bratry.",
            hint = "Mydrus se vyvine z Mycita na levelu 7. Divoký druid vládne Bludné bažině – po 5 check-inech.",
            stats = Stats(hp = 88, atk = 80, def = 88, spd = 60),
            type = MakromonType.POISON, type2 = MakromonType.GRASS,
            ability = Ability.POISON_POINT,
            spawns = listOf(Spawn(EPIC, listOf(SWAMP), listOf(Conditions.MinCheckInCount(5)))),
            catchRate = 0.65f,
            battleHeight = 32f
        ),

        // 24 - Soulu
        Species("024", "SOULU", "Soulu", "DUCH / ZÁRODEK",
            desc = "Malá roztomilá duše. Ještě se učí ovládat svůj průhledný obleček.",
            hint = "Soulu se toulá v noci po Louce. Ve Starém dole je tma pořád – tam i ve dne.",
            stats = Stats(hp = 44, atk = 56, def = 38, spd = 64),
            type = MakromonType.GHOST,
            ability = Ability.LEVITATE,
            evolves = Evolve("025", 10),
            spawns = listOf(
                Spawn(RARE, listOf(MEADOW), listOf(Conditions.NIGHT_ONLY)),
                Spawn(RARE, listOf(CAVE_MAZE))
            ),
            family = DropFamily.GHOST
        ),

        // 25 - Soulex
        Species("025", "SOULEX", "Soulex", "DUCH / STŘEDNÍ",
            desc = "Obleček začíná sedět, ale stále uniká kontrole. Roste v síle.",
            hint = "Soulu se vyvine na levelu 10. V noci ho potkáš ve Ztichlém sadu.",
            stats = Stats(hp = 60, atk = 74, def = 52, spd = 86),
            type = MakromonType.GHOST,
            ability = Ability.LEVITATE,
            evolves = Evolve("026", 22),
            spawns = listOf(Spawn(RARE, listOf(QUIET_ORCHARD), listOf(Conditions.NIGHT_ONLY))),
            family = DropFamily.GHOST
        ),

        // 26 - Soulord
        Species("026", "SOULORD", "Soulord", "DUCH / MISTR",
            desc = "Finální forma. Duše v dokonalém obleku. Ovládá prostor i čas.",
            hint = "Soulex se vyvine na levelu 22. Divoký se v noci zjevuje v Bludné bažině – po 20 check-inech.",
            stats = Stats(hp = 80, atk = 102, def = 68, spd = 106),
            type = MakromonType.GHOST, type2 = MakromonType.PSYCHIC,
            ability = Ability.LEVITATE,
            spawns = listOf(Spawn(LEGENDARY, listOf(SWAMP), listOf(Conditions.MinCheckInCount(20), Conditions.NIGHT_ONLY))),
            family = DropFamily.GHOST,
            catchRate = 0.6f,
            battleHeight = 38f
        ),

        // 27 - Phantil
        Species("027", "PHANTIL", "Phantil", "VODA / DUCH",
            desc = "Malá průsvitná duch-ryba. Lehká jako pára nad hladinou.",
            hint = "Phantil se v noci toulá u jezírek. V jezírku Mechové jeskyně plave i ve dne.",
            stats = Stats(hp = 62, atk = 46, def = 48, spd = 50),
            type = MakromonType.WATER, type2 = MakromonType.GHOST,
            ability = Ability.THICK_FAT,
            evolves = Evolve("028", 12),
            spawns = listOf(
                Spawn(RARE, listOf(WATER), listOf(Conditions.NIGHT_ONLY)),
                Spawn(RARE, listOf(CAVE_OPEN))
            ),
            family = DropFamily.GHOST
        ),

        // 28 - Phantius
        Species("028", "PHANTIUS", "Phantius", "VODA / DUCH",
            desc = "Větší a temnější. Duchový opar kolem jeho těla houstne.",
            hint = "Phantil se vyvine na levelu 12. V noci se vznáší nad Mlžným jezerem.",
            stats = Stats(hp = 84, atk = 62, def = 66, spd = 62),
            type = MakromonType.WATER, type2 = MakromonType.GHOST,
            ability = Ability.THICK_FAT,
            evolves = Evolve("029", 26),
            spawns = listOf(Spawn(EPIC, listOf(MISTY_LAKE), listOf(Conditions.NIGHT_ONLY))),
            family = DropFamily.GHOST
        ),

        // 29 - Phantiax
        Species("029", "PHANTIAX", "Phantiax", "VODA / DUCH",
            desc = "Obří duch-mořský drak. Vznáší se nad hladinou a ovládá přílivy.",
            hint = "Phantius se vyvine na levelu 26. Prý vládne přílivům Mlžného jezera – po 20 check-inech.",
            stats = Stats(hp = 112, atk = 84, def = 90, spd = 64),
            type = MakromonType.WATER, type2 = MakromonType.GHOST,
            ability = Ability.THICK_FAT,
            spawns = listOf(Spawn(LEGENDARY, listOf(MISTY_LAKE), listOf(Conditions.MinCheckInCount(20)))),
            family = DropFamily.GHOST,
            catchRate = 0.6f,
            battleHeight = 36f
        ),

        // 30 - Gudwin (tlustý medvěd s váčkem – moudrý rádce, ale i bojovník)
        Species("030", "GUDWIN", "Gudwin", "NORMÁLNÍ / MOUDROST",
            desc = "Tlustý medvěd s váčkem přes rameno. Moudrý rádce a zkušený bojovník.",
            hint = "Gudwin vychází ven až po 7 poctivých check-inech. Ranní rituál je klíčem.",
            stats = Stats(hp = 118, atk = 96, def = 82, spd = 44),
            type = MakromonType.NORMAL, type2 = MakromonType.FIGHTING,
            ability = Ability.THICK_FAT,
            evolves = Evolve("049", 36),
            spawns = listOf(
                Spawn(EPIC, listOf(MEADOW), listOf(Conditions.MinCheckInCount(7)))
            ),
            catchRate = 0.75f,
            battleHeight = 42f
        ),

        // 31 - Axlu (růžový axolotl – tvář aplikace)
        Species("031", "AXLU", "Axlu", "VODA / VÍLA",
            desc = "Růžový axolotl, tvář Makroflow. Vzácný, roztomilý a neuvěřitelně odolný.",
            hint = "Axlu v divočině nepotkáš. Říká se, že jeden pořád spí pod obří lebkou v Písečné hrobce.",
            stats = Stats(hp = 110, atk = 76, def = 84, spd = 70),
            type = MakromonType.WATER, type2 = MakromonType.FAIRY,
            ability = Ability.REGENERATION,
            spawns = listOf(Spawn(MYTHIC, emptyList())),
            catchRate = 0.3f,
            battleHeight = 30f
        ),

        // 32 - Mysnic (horská myška s kamenným štítem na zádech, docs/adr/0061)
        Species("032", "MYSNIC", "Mysnic", "ZEMĚ / OBRANA",
            desc = "Horská myška, která na zádech nosí plochý kámen jako štít. Když se lekne, schová se pod něj. Vytrvalost nad rychlost.",
            hint = "Mysnic pobíhá po kamenitých stezkách v Horách a zalézá i do Starého dolu.",
            stats = Stats(hp = 50, atk = 46, def = 72, spd = 40),
            type = MakromonType.GROUND,
            ability = Ability.STURDY,
            evolves = Evolve("033", 18),
            spawns = listOf(Spawn(COMMON, listOf(MOUNTAINS, CAVE_MAZE)))
        ),

        // 33 - Mysnor (vývoj Mysnica: kamenný štít mu srostl s hřbetem, docs/adr/0063)
        Species("033", "MYSNOR", "Mysnor", "ZEMĚ / PEVNOST",
            desc = "Kamenný štít mu srostl s hřbetem. Nehne se z místa, ani když do něj narazí lavina. Trpělivost je taky síla.",
            hint = "Mysnor se vyvine z Mysnica na levelu 10. Vzácně ho potkáš i v Horách.",
            stats = Stats(hp = 82, atk = 86, def = 118, spd = 48),
            type = MakromonType.GROUND,
            ability = Ability.STURDY,
            spawns = listOf(Spawn(RARE, listOf(MOUNTAINS)))
        ),

        // strážce krystalu (docs/adr/0056, 0063): statistiky a útoky bere od #003
        Species("034", "IGNILEO", "Ignileo", "OHEŇ / STRÁŽCE",
            desc = "Ohnivý lev s korunou z plamenů. Strážce rudého krystalu v hlubinách Starého dolu. Nevzdává se a chytit nejde.",
            hint = "Hlídá rudý krystal v hlubinách Starého dolu. Do Makrodexu se zapíše, až ho porazíš.",
            guardianOf = "003",
            family = DropFamily.FIRE,
            battleHeight = 42f
        ),

        // strážce krystalu (docs/adr/0056, 0063): statistiky a útoky bere od #021
        Species("035", "AQUAVULP", "Aquavulp", "VODA / STRÁŽCE",
            desc = "Liška z vodního víru. Hlídá modrý krystal u podzemního jezírka a voda kolem ní nikdy nepřestane kroužit. Chytit nejde.",
            hint = "Hlídá modrý krystal u podzemního jezírka v Mechové jeskyni. Do Makrodexu se zapíše, až ji porazíš.",
            guardianOf = "021",
            family = DropFamily.WATER,
            battleHeight = 36f
        ),

        Species("036", "TYNAFI", "Tynafi", "OHEŇ / KRASAVICE",
            desc = "Malý ohnivý tvor plný energie, který bydlí někde v Příbrami i privilegovaný rodiny zrzků.",
            hint = "Tynafi se vyhřívá na rozpálených římsách Ozvěnového kaňonu.",
            stats = Stats(hp = 58, atk = 62, def = 50, spd = 60),
            type = MakromonType.FIRE,
            ability = Ability.CUTE_CHARM,
            evolves = Evolve("037", 22),
            spawns = listOf(Spawn(COMMON, listOf(ECHO_CANYON, ORE_SHAFT)))
        ),

        Species("037", "TYNAFIOR", "Tynafior", "OHEŇ / SÍLA",
            desc = "Vyvinutá forma Tynafiho chrlící žár.",
            hint = "Vyvine se z Tynafiho na levelu 8. Vzácně chrlí žár v Ozvěnovém kaňonu.",
            stats = Stats(hp = 86, atk = 104, def = 78, spd = 72),
            type = MakromonType.FIRE, type2 = MakromonType.FIGHTING,
            ability = Ability.BLAZE,
            spawns = listOf(Spawn(EPIC, listOf(ECHO_CANYON)))
        ),

        Species("038", "JOHNSOVA", "Johnsova", "BLESK / HORY",
            desc = "Horská blesková sovička. Jakmile uslyšíš houknutí, můžeš očekávat, že tě brzy trefí blesk.",
            hint = "Hledej v Horách.",
            stats = Stats(hp = 50, atk = 54, def = 44, spd = 68),
            type = MakromonType.ELECTRIC, type2 = MakromonType.FLYING,
            ability = Ability.INSOMNIA,
            evolves = Evolve("039", 24),
            spawns = listOf(Spawn(COMMON, listOf(MOUNTAINS)))
        ),

        // 39 - Grifben (vývoj Johnsovy: sovička dorostla v gryfa)
        Species("039", "GRIFBEN", "Grifben", "BLESK / LÉTAJÍCÍ",
            desc = "Z malé sovičky vyrostl horský gryf s vějířem bleskových per. Než udeří, peří se mu naježí a vzduch zapraská.",
            hint = "Grifben se vyvine z Johnsovy na levelu 10. Hnízdí na římsách Ozvěnového kaňonu.",
            stats = Stats(hp = 82, atk = 92, def = 68, spd = 102),
            type = MakromonType.ELECTRIC, type2 = MakromonType.FLYING,
            ability = Ability.STATIC,
            spawns = listOf(Spawn(RARE, listOf(ECHO_CANYON, ORE_SHAFT))),
            catchRate = 0.6f,
            battleHeight = 40f
        ),

        Species("040", "LUMIVIX", "Lumivix", "VÍLA / KRYSTAL",
            desc = "Liščátko s křídly z růžového krystalu a kamínkem na hrudi. Kde proběhne, zůstanou ve vzduchu jiskřičky. Prý má i temnou podobu.",
            hint = "Jiskří mezi krystaly Mechové jeskyně a mezi stromy Ztichlého sadu.",
            stats = Stats(hp = 76, atk = 86, def = 66, spd = 102),
            type = MakromonType.FAIRY,
            ability = Ability.SPEEDY,
            spawns = listOf(Spawn(COMMON, listOf(CAVE_OPEN, QUIET_ORCHARD))),
            family = DropFamily.FAIRY
        ),

        // 41 - Psychirra (psychická veverka – evoluce Spirry, docs/adr/0083)
        Species("041", "PSYCHIRRA", "Psychirra", "PSYCHO / EVOLUCE",
            desc = "Psychická evoluce Spirry. Ocas se jí stočil do hvězdné spirály a třetí oko na čele vidí, jak ses vyspal. Má ráda klidná rána – Spirra se v ni promění, když spolu každé ráno uděláte check-in.",
            hint = "Vyvine se ze Spirry, se kterou každé ráno uděláš check-in. Divoké meditují v tichu Ztichlého sadu.",
            stats = Stats(hp = 70, atk = 104, def = 66, spd = 100),
            type = MakromonType.PSYCHIC,
            ability = Ability.ADAPTABILITY,
            spawns = listOf(Spawn(RARE, listOf(QUIET_ORCHARD))),
            family = DropFamily.FAIRY
        ),

        // 42 - Hunfrey (světaznalý lišák s batohem a sběratelskou kartou)
        Species("042", "HUNFREY", "Hunfrey", "NORMÁLNÍ / STRATÉG",
            desc = "Zcestovalý lišák, který má v batohu svitky plné složitých architektur a v ruce svírá vzácnou magickou kartu. Každý svůj krok i tah pečlivě plánuje.",
            hint = "Nejčastěji se objevuje ve městě, kde zrovna rýsuje plány na další dalekou cestu.",
            stats = Stats(hp = 80, atk = 90, def = 72, spd = 94),
            type = MakromonType.NORMAL, type2 = MakromonType.PSYCHIC,
            ability = Ability.SNIPER,
            spawns = listOf(Spawn(RARE, listOf(TOWN))),
            family = DropFamily.NORMAL,
            catchRate = 0.7f,
            battleHeight = 36f
        ),

        // 43 - Kendl (duchařská svíčka s modrým plamenem)
        Species("043", "KENDL", "Kendl", "DUCH / OHEŇ",
            desc = "Záhadná oživlá svíčka s jedním okem. Její modrý plamen nepálí, ale živí se spálenými nočními kaloriemi. Čím víc do toho večer šlápneš, tím jasněji září.",
            hint = "Kendl se zjevuje jen v šeru – v noci u stromů Ztichlého sadu, v Bludné bažině mezi bludičkami kdykoli.",
            stats = Stats(hp = 70, atk = 86, def = 96, spd = 50),
            type = MakromonType.GHOST, type2 = MakromonType.FIRE,
            ability = Ability.FLAME_BODY,
            spawns = listOf(
                Spawn(RARE, listOf(QUIET_ORCHARD), listOf(Conditions.NIGHT_ONLY)),
                Spawn(RARE, listOf(SWAMP))
            ),
            family = DropFamily.GHOST,
            catchRate = 0.7f,
            battleHeight = 26f // Je to svíčka, takže bude spíš menší
        ),

        // 44 - Gemak (malý luskoun s krystaly)
        Species("044", "GEMAK", "Gemak", "ZEMĚ / KÁMEN",
            desc = "Malý tvor s krunýřem, na kterém mu rostou ostré krystaly. Aby jeho krystaly rostly, potřebuje pevnou a těžkou zátěž. Rád sleduje, jak zvedáš železo.",
            hint = "Gemak se drží v Dolech, kde krystaly rostou ve skále – obzvlášť když poctivě plníš silové tréninky.",
            stats = Stats(hp = 52, atk = 50, def = 74, spd = 34),
            type = MakromonType.GROUND,
            ability = Ability.STURDY,
            evolves = Evolve("045", 22),
            spawns = listOf(Spawn(COMMON, listOf(MINES, ORE_SHAFT))),
            family = DropFamily.NORMAL,
            catchRate = 0.8f
        ),

        // 45 - Krystalos (vyvinutý luskoun s velkými krystaly)
        Species("045", "KRYSTALOS", "Krystalos", "ZEMĚ / SÍLA",
            desc = "Evoluce Gemaka. Krystaly mu prorostly celým krunýřem a dodávají mu obrovskou odolnost. Je ztělesněním hrubé síly a nezlomné vůle.",
            hint = "Gemak se vyvine na levelu 22. V Dolech ho potkáš po 10 check-inech.",
            stats = Stats(hp = 86, atk = 98, def = 118, spd = 38),
            type = MakromonType.GROUND,
            ability = Ability.FILTER,
            spawns = listOf(Spawn(RARE, listOf(MINES, ORE_SHAFT), listOf(Conditions.MinCheckInCount(10)))),
            family = DropFamily.NORMAL,
            catchRate = 0.6f,
            battleHeight = 38f
        ),

        // 47 - Magmor (vulkanický ještěr s dýmající sopkou na zádech)
        Species("047", "MAGMOR", "Magmor", "OHEŇ / ZEMĚ",
            desc = "Zrozen z chladnoucí lávy a sopečného popela. Kouřící vulkán na jeho zádech je přímým ukazatelem jeho vnitřní teploty. Čím víc kalorií a energie spálíš, tím víc se rozpálí.",
            hint = "Magmor dýmá v popelu Popelavé pláně a vzácně i v rozžhavené hlubině Dolů.",
            stats = Stats(hp = 86, atk = 98, def = 96, spd = 48),
            type = MakromonType.FIRE, type2 = MakromonType.GROUND,
            ability = Ability.FLAME_BODY,
            spawns = listOf(
                Spawn(RARE, listOf(ASH_PLAIN)),
                Spawn(EPIC, listOf(MINES))
            ),
            family = DropFamily.FIRE,
            catchRate = 0.65f,
            battleHeight = 32f // Kratší nožičky a podsadité tělo
        ),
        // 48 - Firmik (šedý kocour s rudou čelenkou – autor hry jako Makromon, docs/adr/0177)
        Species("048", "FIRMIK", "Firmik", "PSYCHO / DISCIPLÍNA",
            desc = "Šedý kocour s rudou čelenkou a zrzavou hřívou. Trénuje každý den, i když se mu nechce – disciplína je jeho superschopnost. Svět Makromonů prý zná líp než kdokoli jiný.",
            hint = "Firmika v divočině nepotkáš. Ukáže se jen tomu, koho si sám vybere.",
            stats = Stats(hp = 82, atk = 100, def = 78, spd = 96),
            type = MakromonType.PSYCHIC, type2 = MakromonType.FIGHTING,
            ability = Ability.DISCIPLINE,
            spawns = listOf(Spawn(MYTHIC, emptyList())),
            catchRate = 0.3f,
            battleHeight = 36f
        ),
        // 49 - Vessan (Gudwin ve stáří: šedá hříva, třetí oko – vede starou hospodu, docs/adr/0176)
        Species("049", "VESSAN", "Vessan", "PSYCHO / PAMĚŤ",
            desc = "Gudwin, který přežil všechny své žáky. Šedá hříva, rudé oko na čele a klid, se kterým tě porazí dřív, než se nadechneš.",
            hint = "Gudwin se vyvine na levelu 36. Divokého prý potkali jen v Chrámu Hlubiny – a jeho vzpomínku u Oltáře vzpomínek.",
            stats = Stats(hp = 120, atk = 92, def = 90, spd = 48),
            type = MakromonType.NORMAL, type2 = MakromonType.PSYCHIC,
            ability = Ability.CLEAR_BODY,
            spawns = listOf(Spawn(LEGENDARY, listOf(ROOT_TEMPLE))),
            catchRate = 0.5f,
            battleHeight = 44f
        ),
        // 50 - Mechirra (mechanická veverka – vývoj Spirry ze skenování jídel, docs/adr/0177)
        Species("050", "MECHIRRA", "Mechirra", "BLESK / EVOLUCE",
            desc = "Spirra, která snědla příliš mnoho čárových kódů. Kovové pláty, spirála z jiskřících drátů a v hlavě databáze všech potravin.",
            hint = "Spirra se v ni vyvine, když s ní naskenuješ 25 čárových kódů jídel. Divoká občas jiskří v Dolech.",
            stats = Stats(hp = 72, atk = 98, def = 74, spd = 96),
            type = MakromonType.ELECTRIC,
            ability = Ability.FILTER,
            spawns = listOf(Spawn(RARE, listOf(MINES))),
            battleHeight = 30f
        ),
        // 51 - Nutt (paličatý žalud s listem, docs/adr/0177)
        Species("051", "NUTT", "Nutt", "PŘÍRODA / ŽALUD",
            desc = "Tvrdohlavý žalud s listem na čepičce. Skořápka vydrží skoro všechno – a on to ví. Nikdy neustoupí ani o krok.",
            hint = "Nutt se schovává v listí Hvozdu a v Pradávné džungli.",
            stats = Stats(hp = 74, atk = 78, def = 100, spd = 48),
            type = MakromonType.GRASS,
            ability = Ability.STURDY,
            spawns = listOf(Spawn(RARE, listOf(FOREST, ANCIENT_JUNGLE))),
            family = DropFamily.GRASS,
            battleHeight = 28f
        )

    ) }

    private val byId: Map<String, Species> = ALL.associateBy { it.id }
    private val byName: Map<String, Species> = ALL.associateBy { it.name }

    fun byId(id: String): Species? = byId[id]
    fun byName(name: String): Species? = byName[name]

    /** Druhy, které se dají mít (bez strážců). */
    val PLAYABLE: List<Species> get() = ALL.filter { it.guardianOf == null }

    /** Neznámé číslo → Spirra (bezpečný fallback jako dřív). */
    fun create(id: String): Makromon = (byId[id] ?: byId.getValue("012")).create()
}
