package cz.uhk.macroflow.pokemon

import android.graphics.PointF
import androidx.annotation.DrawableRes
import cz.uhk.macroflow.R
import cz.uhk.macroflow.pokemon.cave.CaveMap
import cz.uhk.macroflow.pokemon.cave.CaveMaps
import cz.uhk.macroflow.pokemon.quests.QuestRegistry

enum class BiomeType {
    TOWN, MEADOW, MOUNTAINS, LAKE, WATER,
    /** Jeskyně v Horách (docs/adr/0013) – mapy větší než obrazovka s pohyblivou kamerou. */
    CAVE_OPEN, CAVE_MAZE,
    /** Hvozd nad loukou (docs/adr/0015) – bludiště palouků, stejná kamera jako jeskyně. */
    FOREST,
    /** Nebeský průsmyk za svatyní (docs/adr/0044) – serpentina k Bráně světů. */
    SKY_PASS,
    /** Zapomenutý háj za trním ve Hvozdu (docs/adr/0046) – tajná linka příběhu. */
    HIDDEN_GROVE,
    /** Doly za Starým dolem (docs/adr/0049) – láva, koleje a chytání hmyzu. */
    MINES,
    /** Popelavá pláň za Branou světů (Akt II, docs/adr/0088). */
    ASH_PLAIN,
    /** Ztichlý sad vlevo od pláně, jen v noci (docs/adr/0089). */
    QUIET_ORCHARD,
    /** Ozvěnový kaňon vpravo od pláně (docs/adr/0090). */
    ECHO_CANYON,
    /** Město Ozvěna – střed aktu II (docs/adr/0092). */
    OZVENA,
    /** Mlžné jezero pod Ozvěnou – vedlejší lokace, 3. rybářské místo (docs/adr/0122). */
    MISTY_LAKE,
    /** Písečná hrobka za štěrbinou v kaňonu – Archeologie (docs/adr/0123). */
    SAND_TOMB,
    /** Prales Prastarého – hrobka před 2000 lety (docs/adr/0153). */
    ANCIENT_JUNGLE,
    /** Bludná bažina za Mlžným jezerem – věž Charmirry, minihra Alchymie (docs/adr/0125). */
    SWAMP,
    /** Vstupní hala Arény v Ozvěně (docs/adr/0092). */
    ARENA_HALL,
    /** Stará kovárna v Horách – minihra Výheň (docs/adr/0118). */
    SMITHY,
    /** Vestibul Věže Řádu Váhy v Ozvěně (docs/adr/0103). */
    TOWER_LOBBY,
    /** Archiv okruhů – 1. patro Věže (Spis 212). */
    TOWER_ARCHIVE,
    /** Měřírna – 2. patro Věže. */
    TOWER_MEASURE,
    /** Kalibrační louka – 3. patro Věže, normální Makromoni. */
    TOWER_PLAIN,
    /** Zarostlé patro – 4. patro Věže, listoví Makromoni. */
    TOWER_FOREST,
    /** Skalní patro – 5. patro Věže, zemní Makromoni. */
    TOWER_ROCK,
    /** Krystalová jeskyně – 6. patro Věže, psychičtí a električtí Makromoni. */
    TOWER_CAVE,
    /** Zatopené patro – 7. patro Věže, vodní Makromoni. */
    TOWER_WATER,
    /** Dormitoř – 8. patro Věže, duchové. */
    TOWER_DORM,
    TOWER_ICE,
    TOWER_FIRE,
    TOWER_OFFICE,
    TOWER_FAIRY,
    TOWER_POISON,
    /** Patro −1 – Hunfreyho skrýš (docs/adr/0104). */
    TOWER_HIDEOUT,
    /** Patro −2 – Sektor Hlubiny nad obrácenou korunou Lumiry (docs/adr/0104). */
    TOWER_ABYSS,
    /** Zóna 3 (Akt III – Hlubina): Tábor výprav na kořeni Spící (docs/adr/0106). */
    ROOT_CAMP,
    /** Zóna 3: Pozorovatelna B (pohlcení 2/8). */
    ROOT_WATCH,
    /** Ražba Řádu za dveřmi Pozorovatelny B – Těžba v Hlubině (docs/adr/0149). */
    ROOT_QUARRY,
    /** Zóna 3: Tábor na svahu (pohlcení 4/8). */
    ROOT_SLOPECAMP,
    /** Zóna 3: Signální útes – vedlejší lokace s výhledem na Spící (úkol Signalista). */
    ROOT_SIGNAL,
    ROOT_BRIDGE,
    ROOT_NAMELESS,
    ROOT_TEMPLE,
    ROOT_FOREST,
    ROOT_THRESHOLD,
    ROOT_TRUNK,
    /** Zóna 3: Střed kořenů – finální lokace, dohrání konce (docs/adr/0110). */
    ROOT_HEART,
    /** Zóna 2: přízemí Charmirřiny věže v Bludné bažině – meziprostor Alchymie (docs/adr/0129). */
    ALCH_TOWER,
    /** Zóna 2: hostinec U Plného kotle v Ozvěně – Vaření (docs/adr/0145). */
    TAVERN,
    /** Krypta vzpomínek pod Městem – Oltář vzpomínek, raid party (docs/adr/0175). */
    MEMORY_CRYPT,
    /** Rudná štola za jeskyňkou v Ozvěnovém kaňonu – Těžba v regionu 2 (docs/adr/0146). */
    ORE_SHAFT,
    /** Domov ve Městě – pokoj s trofejemi za osobní rekordy, truhla s Kapsou (docs/adr/0195). */
    HOME
}

object BiomeRegistry {
    val TOWN_GRAPH = listOf(
        MovementEngine.Waypoint("les",        PointF(0.455f, 0.150f), listOf("spawn")),
        MovementEngine.Waypoint("spawn",      PointF(0.480f, 0.275f), listOf("les", "krizovatka_hlavni")),
        MovementEngine.Waypoint("krizovatka_hlavni", PointF(0.480f, 0.340f), listOf("spawn", "rozbocka_zapad", "prah_pokedex")),
        MovementEngine.Waypoint("prah_pokedex", PointF(0.690f, 0.340f), listOf("krizovatka_hlavni", "pokedex")),
        MovementEngine.Waypoint("pokedex",      PointF(0.690f, 0.300f), listOf("prah_pokedex")),
        MovementEngine.Waypoint("rozbocka_zapad", PointF(0.370f, 0.340f), listOf("krizovatka_hlavni", "prah_domova", "roh_obchod")),
        MovementEngine.Waypoint("prah_domova",    PointF(0.200f, 0.340f), listOf("rozbocka_zapad", "domov")),
        MovementEngine.Waypoint("domov",          PointF(0.200f, 0.300f), listOf("prah_domova")),
        MovementEngine.Waypoint("roh_obchod",     PointF(0.370f, 0.505f), listOf("rozbocka_zapad", "prah_obchodu", "gudwin", "cesta_krypta")),



        MovementEngine.Waypoint("gudwin",         PointF(0.120f, 0.520f), listOf("roh_obchod", "starter_bush")),

        // Keřík se starterem na trávě pod Gudwinem (nahoře ho zakrývala ikona parťáka)
        MovementEngine.Waypoint("starter_bush", PointF(0.130f, 0.600f), listOf("gudwin")),

        MovementEngine.Waypoint("prah_obchodu",   PointF(0.700f, 0.505f), listOf("roh_obchod", "obchod")),
        // Krypta vzpomínek (docs/adr/0175): schody dolů v pásu trávy pod plotem (tools/mapgen/town/crypt_entrance.py)
        MovementEngine.Waypoint("cesta_krypta",   PointF(0.385f, 0.592f), listOf("roh_obchod", "krypta")),
        MovementEngine.Waypoint("krypta",         PointF(0.615f, 0.592f), listOf("cesta_krypta")),
        MovementEngine.Waypoint("obchod",         PointF(0.700f, 0.480f), listOf("prah_obchodu"))
    )

    val MEADOW_GRAPH = listOf(
        MovementEngine.Waypoint("vstup_z_town", PointF(0.340f, 0.640f), listOf("rozcesti", "vyrobna")),
        MovementEngine.Waypoint("rozcesti",      PointF(0.500f, 0.425f), listOf("vstup_z_town", "krovi1", "krovi2", "voda", "meadow_npc", "hory", "cesta_sever", "zahrada")),
        // Dovednosti (docs/adr/0034): pracovní stůl vlevo dole na světlé trávě u cedule,
        // záhony vpravo pod mostem do hor – čtyři v rozích, mezi nimi cesta ve tvaru plus.
        // Záhony stojí na neprůchozí hlíně; bod je posunutý ke středu, postava zastaví u kraje.
        MovementEngine.Waypoint("vyrobna",       PointF(0.185f, 0.552f), listOf("vstup_z_town")),
        MovementEngine.Waypoint("zahrada",       PointF(0.635f, 0.544f), listOf("rozcesti")),
        MovementEngine.Waypoint("zahon_1",       PointF(0.586f, 0.525f), emptyList()),
        MovementEngine.Waypoint("zahon_2",       PointF(0.685f, 0.525f), emptyList()),
        MovementEngine.Waypoint("zahon_3",       PointF(0.586f, 0.563f), emptyList()),
        MovementEngine.Waypoint("zahon_4",       PointF(0.685f, 0.563f), emptyList()),
        // Kácení (docs/adr/0035): stojí se těsně pod kmenem (GatherLayout)
        MovementEngine.Waypoint("strom_dub",     PointF(0.185f, 0.495f), emptyList()),
        // Cesta nahoru do Hvozdu (zamčeno: 5 splněných fází úkolů)
        MovementEngine.Waypoint("cesta_sever",   PointF(0.500f, 0.280f), listOf("rozcesti", "les_sever")),
        MovementEngine.Waypoint("les_sever",     PointF(0.470f, 0.090f), listOf("cesta_sever")),

        MovementEngine.Waypoint("meadow_npc",         PointF(0.630f, 0.410f), listOf("rozcesti")),

        MovementEngine.Waypoint("krovi1",        PointF(0.380f, 0.425f), listOf("rozcesti")),
        MovementEngine.Waypoint("krovi2",        PointF(0.630f, 0.270f), listOf("rozcesti")),
        MovementEngine.Waypoint("voda",        PointF(0.255f, 0.320f), listOf("rozcesti")),

        // Můstek na pravém okraji louky = vstup do hor (zamčený denním krokovým cílem)
        MovementEngine.Waypoint("hory",          PointF(0.765f, 0.432f), listOf("rozcesti"))
    )

    // Mapa `mountains.png` je generovaná skriptem tools/mapgen/gen_mountains.py –
    // souřadnice níže jsou ZDROJ PRAVDY i pro skript (slovník N). Při změně upravit obojí.
    val MOUNTAINS_GRAPH = listOf(
        MovementEngine.Waypoint("vstup_z_meadow", PointF(0.500f, 0.960f), listOf("rozcesti_hory")),
        MovementEngine.Waypoint("rozcesti_hory",  PointF(0.500f, 0.820f), listOf("vstup_z_meadow", "camp", "kral_mlsak", "kovarna")),
        // Stará kovárna (docs/adr/0118): dveře domku vpravo od rozcestí
        MovementEngine.Waypoint("kovarna",        PointF(0.663f, 0.852f), listOf("rozcesti_hory")),
        MovementEngine.Waypoint("camp",           PointF(0.300f, 0.780f), listOf("rozcesti_hory")),
        // Hráč stojí na plošině před sochou krále
        MovementEngine.Waypoint("kral_mlsak",     PointF(0.500f, 0.625f), listOf("rozcesti_hory", "zapadni_stezka", "skaly2")),
        MovementEngine.Waypoint("skaly2",         PointF(0.735f, 0.655f), listOf("kral_mlsak")),
        MovementEngine.Waypoint("zapadni_stezka", PointF(0.300f, 0.505f), listOf("kral_mlsak", "mine", "horni_stezka")),
        MovementEngine.Waypoint("mine",           PointF(0.130f, 0.470f), listOf("zapadni_stezka")),
        MovementEngine.Waypoint("horni_stezka",   PointF(0.500f, 0.335f), listOf("zapadni_stezka", "skaly1", "cave", "peak")),
        MovementEngine.Waypoint("skaly1",         PointF(0.270f, 0.300f), listOf("horni_stezka")),
        MovementEngine.Waypoint("cave",           PointF(0.790f, 0.345f), listOf("horni_stezka")),
        MovementEngine.Waypoint("peak",           PointF(0.500f, 0.150f), listOf("horni_stezka")),
        // Těžba (docs/adr/0035): rudné žíly v údolí, stojí se pod balvanem (GatherLayout)
        MovementEngine.Waypoint("zila_med",       PointF(0.330f, 0.709f), emptyList())
    )

    /** Vše, co mapa potřebuje o biomu vědět, na jednom místě. */
    data class BiomeDefinition(
        val type: BiomeType,
        @DrawableRes val backgroundRes: Int,
        val graph: List<MovementEngine.Waypoint>,
        /** Quest, který se v biomu načte; null = ponechat aktuálně aktivní quest. */
        val questId: String?,
        /** Zobrazit ukazatel denních kroků (cíl = zámek dalšího biomu). */
        val stepGoalFor: BiomeType? = null,
        /** Jeskyně: mapa větší než obrazovka, kamera jede za postavou. null = mapa přes celou obrazovku. */
        val cave: CaveMap? = null,
        /** Noční podoba mapy (stejné rozložení, jiné světlo); null = stejná ve dne i v noci. */
        @DrawableRes val nightRes: Int? = null
    )

    val DEFINITIONS: Map<BiomeType, BiomeDefinition> by lazy {
        listOf(
            BiomeDefinition(BiomeType.TOWN, R.drawable.town, TOWN_GRAPH, QuestRegistry.TOWN_INTRO_QUEST.id),
            BiomeDefinition(BiomeType.MEADOW, R.drawable.meadow, MEADOW_GRAPH, QuestRegistry.MEADOW_QUEST.id,
                stepGoalFor = BiomeType.MOUNTAINS),
            BiomeDefinition(BiomeType.MOUNTAINS, R.drawable.mountains, MOUNTAINS_GRAPH, QuestRegistry.MOUNTAINS_QUEST.id),
            BiomeDefinition(BiomeType.CAVE_OPEN, R.drawable.cave_open, graphOf(CaveMaps.OPEN), questId = null,
                cave = CaveMaps.OPEN),
            BiomeDefinition(BiomeType.CAVE_MAZE, R.drawable.cave_maze, graphOf(CaveMaps.MAZE), questId = null,
                cave = CaveMaps.MAZE),
            BiomeDefinition(BiomeType.FOREST, R.drawable.forest, graphOf(cz.uhk.macroflow.pokemon.cave.ForestMap.MAP),
                questId = QuestRegistry.FOREST_QUEST.id,
                cave = cz.uhk.macroflow.pokemon.cave.ForestMap.MAP),
            BiomeDefinition(BiomeType.SKY_PASS, R.drawable.sky_pass, graphOf(cz.uhk.macroflow.pokemon.cave.SkyPass.MAP), questId = null,
                cave = cz.uhk.macroflow.pokemon.cave.SkyPass.MAP),
            BiomeDefinition(BiomeType.HIDDEN_GROVE, R.drawable.hidden_grove, graphOf(cz.uhk.macroflow.pokemon.cave.GroveMap.MAP),
                questId = QuestRegistry.SECRET_GROVE_QUEST.id, cave = cz.uhk.macroflow.pokemon.cave.GroveMap.MAP),
            BiomeDefinition(BiomeType.MINES, R.drawable.mines, graphOf(cz.uhk.macroflow.pokemon.cave.MinesMap.MAP),
                questId = cz.uhk.macroflow.pokemon.story.Vendelin.QUEST_ID,
                cave = cz.uhk.macroflow.pokemon.cave.MinesMap.MAP),
            BiomeDefinition(BiomeType.ASH_PLAIN, R.drawable.ash_plain, graphOf(cz.uhk.macroflow.pokemon.cave.AshPlain.MAP), questId = null,
                cave = cz.uhk.macroflow.pokemon.cave.AshPlain.MAP),
            BiomeDefinition(BiomeType.QUIET_ORCHARD, R.drawable.quiet_orchard, graphOf(cz.uhk.macroflow.pokemon.cave.QuietOrchard.MAP), questId = null,
                cave = cz.uhk.macroflow.pokemon.cave.QuietOrchard.MAP, nightRes = R.drawable.quiet_orchard_night),
            BiomeDefinition(BiomeType.ECHO_CANYON, R.drawable.echo_canyon, graphOf(cz.uhk.macroflow.pokemon.cave.EchoCanyon.MAP), questId = null,
                cave = cz.uhk.macroflow.pokemon.cave.EchoCanyon.MAP),
            BiomeDefinition(BiomeType.MISTY_LAKE, R.drawable.misty_lake, graphOf(cz.uhk.macroflow.pokemon.cave.MistyLake.MAP), questId = null,
                cave = cz.uhk.macroflow.pokemon.cave.MistyLake.MAP),
            BiomeDefinition(BiomeType.SAND_TOMB, R.drawable.sand_tomb, graphOf(cz.uhk.macroflow.pokemon.cave.SandTomb.MAP), questId = null,
                cave = cz.uhk.macroflow.pokemon.cave.SandTomb.MAP),
            BiomeDefinition(BiomeType.ANCIENT_JUNGLE, R.drawable.ancient_jungle, graphOf(cz.uhk.macroflow.pokemon.cave.AncientJungle.MAP), questId = null,
                cave = cz.uhk.macroflow.pokemon.cave.AncientJungle.MAP),
            BiomeDefinition(BiomeType.SWAMP, R.drawable.swamp, graphOf(cz.uhk.macroflow.pokemon.cave.Swamp.MAP), questId = null,
                cave = cz.uhk.macroflow.pokemon.cave.Swamp.MAP),
            BiomeDefinition(BiomeType.OZVENA, R.drawable.ozvena, graphOf(cz.uhk.macroflow.pokemon.cave.OzvenaCity.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.OzvenaCity.MAP),
            BiomeDefinition(BiomeType.SMITHY, R.drawable.smithy, graphOf(cz.uhk.macroflow.pokemon.cave.Smithy.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.Smithy.MAP),
            BiomeDefinition(BiomeType.ARENA_HALL, R.drawable.arena_hall, graphOf(cz.uhk.macroflow.pokemon.cave.ArenaHall.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.ArenaHall.MAP),
            BiomeDefinition(BiomeType.TOWER_LOBBY, R.drawable.tower_lobby, graphOf(cz.uhk.macroflow.pokemon.cave.TowerLobby.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerLobby.MAP),
        BiomeDefinition(BiomeType.TOWER_ARCHIVE, R.drawable.tower_archive, graphOf(cz.uhk.macroflow.pokemon.cave.TowerArchive.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerArchive.MAP),
        BiomeDefinition(BiomeType.TOWER_MEASURE, R.drawable.tower_measure, graphOf(cz.uhk.macroflow.pokemon.cave.TowerMeasure.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerMeasure.MAP),
        BiomeDefinition(BiomeType.TOWER_PLAIN, R.drawable.tower_plain, graphOf(cz.uhk.macroflow.pokemon.cave.TowerPlain.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerPlain.MAP),
        BiomeDefinition(BiomeType.TOWER_FOREST, R.drawable.tower_forest, graphOf(cz.uhk.macroflow.pokemon.cave.TowerForest.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerForest.MAP),
        BiomeDefinition(BiomeType.TOWER_ROCK, R.drawable.tower_rock, graphOf(cz.uhk.macroflow.pokemon.cave.TowerRock.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerRock.MAP),
        BiomeDefinition(BiomeType.TOWER_CAVE, R.drawable.tower_cave, graphOf(cz.uhk.macroflow.pokemon.cave.TowerCave.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerCave.MAP),
        BiomeDefinition(BiomeType.TOWER_WATER, R.drawable.tower_water, graphOf(cz.uhk.macroflow.pokemon.cave.TowerWater.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerWater.MAP),
        BiomeDefinition(BiomeType.TOWER_DORM, R.drawable.tower_dorm, graphOf(cz.uhk.macroflow.pokemon.cave.TowerDorm.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerDorm.MAP),
        BiomeDefinition(BiomeType.TOWER_ICE, R.drawable.tower_ice, graphOf(cz.uhk.macroflow.pokemon.cave.TowerIce.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerIce.MAP),
        BiomeDefinition(BiomeType.TOWER_FIRE, R.drawable.tower_fire, graphOf(cz.uhk.macroflow.pokemon.cave.TowerFire.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerFire.MAP),
        BiomeDefinition(BiomeType.TOWER_OFFICE, R.drawable.tower_office, graphOf(cz.uhk.macroflow.pokemon.cave.TowerOffice.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerOffice.MAP),
        BiomeDefinition(BiomeType.TOWER_FAIRY, R.drawable.tower_fairy, graphOf(cz.uhk.macroflow.pokemon.cave.TowerFairy.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerFairy.MAP),
        BiomeDefinition(BiomeType.TOWER_HIDEOUT, R.drawable.tower_hideout, graphOf(cz.uhk.macroflow.pokemon.cave.TowerHideout.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerHideout.MAP),
        BiomeDefinition(BiomeType.TOWER_ABYSS, R.drawable.tower_abyss, graphOf(cz.uhk.macroflow.pokemon.cave.TowerAbyss.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerAbyss.MAP),
        BiomeDefinition(BiomeType.TOWER_POISON, R.drawable.tower_poison, graphOf(cz.uhk.macroflow.pokemon.cave.TowerPoison.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.TowerPoison.MAP),
        BiomeDefinition(BiomeType.ROOT_CAMP, R.drawable.root_camp, graphOf(cz.uhk.macroflow.pokemon.cave.RootCamp.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.RootCamp.MAP),
        BiomeDefinition(BiomeType.ROOT_WATCH, R.drawable.root_watch, graphOf(cz.uhk.macroflow.pokemon.cave.RootWatch.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.RootWatch.MAP),
        BiomeDefinition(BiomeType.ROOT_QUARRY, R.drawable.root_quarry, graphOf(cz.uhk.macroflow.pokemon.cave.RootQuarry.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.RootQuarry.MAP),
        BiomeDefinition(BiomeType.ROOT_SLOPECAMP, R.drawable.root_slopecamp, graphOf(cz.uhk.macroflow.pokemon.cave.RootSlopeCamp.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.RootSlopeCamp.MAP),
        BiomeDefinition(BiomeType.ROOT_SIGNAL, R.drawable.root_signal, graphOf(cz.uhk.macroflow.pokemon.cave.RootSignal.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.RootSignal.MAP),
        BiomeDefinition(BiomeType.ROOT_BRIDGE, R.drawable.root_bridge, graphOf(cz.uhk.macroflow.pokemon.cave.RootBridge.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.RootBridge.MAP),
        BiomeDefinition(BiomeType.ROOT_NAMELESS, R.drawable.root_nameless, graphOf(cz.uhk.macroflow.pokemon.cave.RootNameless.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.RootNameless.MAP),
        BiomeDefinition(BiomeType.ROOT_TEMPLE, R.drawable.root_temple, graphOf(cz.uhk.macroflow.pokemon.cave.RootTemple.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.RootTemple.MAP),
        BiomeDefinition(BiomeType.ROOT_FOREST, R.drawable.root_forest, graphOf(cz.uhk.macroflow.pokemon.cave.RootForest.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.RootForest.MAP),
        BiomeDefinition(BiomeType.ROOT_THRESHOLD, R.drawable.root_threshold, graphOf(cz.uhk.macroflow.pokemon.cave.RootThreshold.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.RootThreshold.MAP),
        BiomeDefinition(BiomeType.ROOT_TRUNK, R.drawable.root_trunk, graphOf(cz.uhk.macroflow.pokemon.cave.RootTrunk.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.RootTrunk.MAP),
        BiomeDefinition(BiomeType.ROOT_HEART, R.drawable.root_heart, graphOf(cz.uhk.macroflow.pokemon.cave.RootHeart.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.RootHeart.MAP),
        BiomeDefinition(BiomeType.ALCH_TOWER, R.drawable.alch_tower, graphOf(cz.uhk.macroflow.pokemon.cave.AlchTower.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.AlchTower.MAP),
        BiomeDefinition(BiomeType.TAVERN, R.drawable.tavern, graphOf(cz.uhk.macroflow.pokemon.cave.Tavern.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.Tavern.MAP),
        BiomeDefinition(BiomeType.HOME, R.drawable.home_room, graphOf(cz.uhk.macroflow.pokemon.cave.Home.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.Home.MAP),
        BiomeDefinition(BiomeType.MEMORY_CRYPT, R.drawable.memory_crypt, graphOf(cz.uhk.macroflow.pokemon.cave.MemoryCrypt.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.MemoryCrypt.MAP),
        BiomeDefinition(BiomeType.ORE_SHAFT, R.drawable.ore_shaft, graphOf(cz.uhk.macroflow.pokemon.cave.OreShaft.MAP), questId = null, cave = cz.uhk.macroflow.pokemon.cave.OreShaft.MAP)
        ).associateBy { it.type }
    }

    /** Navigační graf jeskyně z art souřadnic (sousedé obousměrně podle hran). */
    fun graphOf(cave: CaveMap): List<MovementEngine.Waypoint> = cave.nodes.map { n ->
        MovementEngine.Waypoint(n.id, PointF(n.x.toFloat() / cave.artW, n.y.toFloat() / cave.artH), cave.neighbors(n.id))
    }

    /** Jeskyně, do které vede uzel v Horách („cave“, „mine“), nebo null. */
    fun caveBehind(mountainNode: String): BiomeType? =
        DEFINITIONS.values.firstOrNull { it.cave?.isCave == true && it.cave.mountainNode == mountainNode }?.type

    fun definition(type: BiomeType): BiomeDefinition? = DEFINITIONS[type]

    fun nodePos(graph: List<MovementEngine.Waypoint>, id: String): PointF? = graph.find { it.id == id }?.pos
}