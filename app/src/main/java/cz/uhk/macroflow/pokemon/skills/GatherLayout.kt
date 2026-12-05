package cz.uhk.macroflow.pokemon.skills

/**
 * Kde na mapách stojí stromy ke kácení a rudné žíly (docs/adr/0035) – v pixelech obrázků
 * meadow.png a mountains.png (688 × 1536). Obdélníky kmenů a balvanů blokuje generátor
 * map chůze (MEADOW_FIX / MOUNTAIN_FIX); uzly v BiomeRegistry stojí těsně pod nimi.
 */
object GatherLayout {
    /** Střed spodní hrany dekorace (paty kmene / balvanu) a měřítko art pixelu. */
    data class Place(val baseX: Int, val baseY: Int, val artScale: Float)

    val PLACES: Map<GatherSpot, Place> = mapOf(
        GatherSpot.OAK to Place(127, 745, 3.6f),          // louka, nad pracovním stolem
        GatherSpot.COPPER to Place(227, 1075, 3.4f),      // hory, údolí
        // jeskyně: art pixely mapy (měřítko 1 = stejný pixel jako jeskyně)
        GatherSpot.SILVER to Place(100, 338, 1f),         // Starý důl – ve stěně nad štolou
        GatherSpot.GOLD to Place(118, 262, 1f),           // Mechová jeskyně – prostřední síň vpravo
        GatherSpot.BIRCH to Place(ForestSpots.BIRCH_X, ForestSpots.BIRCH_Y, 1f),
        GatherSpot.MAPLE to Place(ForestSpots.MAPLE_X, ForestSpots.MAPLE_Y, 1f),
        // Doly (docs/adr/0049): střed hejna mušek
        GatherSpot.SPARK_FLIES to Place(cz.uhk.macroflow.pokemon.cave.MinesMap.SPARK_X, cz.uhk.macroflow.pokemon.cave.MinesMap.SPARK_Y, 1f),
        GatherSpot.CRYSTAL_FLIES to Place(cz.uhk.macroflow.pokemon.cave.MinesMap.CRYSTAL_X, cz.uhk.macroflow.pokemon.cave.MinesMap.CRYSTAL_Y, 1f),
        GatherSpot.MAGMA_FLIES to Place(cz.uhk.macroflow.pokemon.cave.MinesMap.MAGMA_X, cz.uhk.macroflow.pokemon.cave.MinesMap.MAGMA_Y, 1f),
        // Ztichlý sad (docs/adr/0119): paty ovocných stromů – musí sedět s tools/mapgen/gen_orchard.py (GATHER_TREES)
        GatherSpot.APPLE_TREE to Place(26, 92, 1f),
        GatherSpot.PEAR_TREE to Place(52, 96, 1f),
        GatherSpot.ORANGE_TREE to Place(26, 136, 1f),
        GatherSpot.BANANA_TREE to Place(52, 140, 1f),
        // Rybaření (docs/adr/0120): místo ve vodě, kde plave splávek – kaňon (gen_canyon.py FISH_SPOTS),
        // rybník v Ozvěně (city/gen_city.py POND) a molo Mlžného jezera (gen_lake.py, ADR 0122)
        GatherSpot.SHALLOWS to Place(46, 230, 1f),
        GatherSpot.PARK_POND to Place(46, 556, 1f),
        GatherSpot.LAKE_PIER to Place(124, 262, 1f),
        // Písečná hrobka (docs/adr/0123): střed sondy nad místem, kde hráč stojí – musí sedět s tools/mapgen/gen_tomb.py
        GatherSpot.DIG_RIBS to Place(150, 200 - cz.uhk.macroflow.pokemon.cave.SandTomb.PIT_DY, 1f),
        GatherSpot.DIG_DUNE to Place(262, 156 - cz.uhk.macroflow.pokemon.cave.SandTomb.PIT_DY, 1f),
        GatherSpot.DIG_STELE to Place(64, 306 - cz.uhk.macroflow.pokemon.cave.SandTomb.PIT_DY, 1f),
        GatherSpot.DIG_STEPS to Place(236, 318 - cz.uhk.macroflow.pokemon.cave.SandTomb.PIT_DY, 1f),
        GatherSpot.DIG_OSSUARY to Place(72, 372 - cz.uhk.macroflow.pokemon.cave.SandTomb.PIT_DY, 1f),
        GatherSpot.DIG_RAVINE to Place(160, 452 - cz.uhk.macroflow.pokemon.cave.SandTomb.PIT_DY, 1f),
        GatherSpot.DIG_CHAMBER to Place(250, 582 - cz.uhk.macroflow.pokemon.cave.SandTomb.PIT_DY, 1f),
        GatherSpot.DIG_HEART to Place(156, 596 - cz.uhk.macroflow.pokemon.cave.SandTomb.PIT_DY, 1f),
        // Prales Prastarého (docs/adr/0153): sonda nad uzlem jako v hrobce – AncientJungle.DIG_NODES / gen_jungle.py
        GatherSpot.DIG_RIVERBANK to jungle("dig_9"),
        GatherSpot.DIG_OFFERING to jungle("dig_10"),
        GatherSpot.DIG_FLANK to jungle("dig_11"),
        // Bludná bažina (docs/adr/0144): pata trsu bylin – Swamp.PATCHES
        GatherSpot.PEAT_BOG to herb(cz.uhk.macroflow.pokemon.cave.Swamp.HERB_PEAT_NODE),
        GatherSpot.MARIGOLD_BANK to herb(cz.uhk.macroflow.pokemon.cave.Swamp.HERB_MARIGOLD_NODE),
        GatherSpot.GLOWCAP_RING to herb(cz.uhk.macroflow.pokemon.cave.Swamp.HERB_GLOW_NODE),
        GatherSpot.WISP_GLADE to herb(cz.uhk.macroflow.pokemon.cave.Swamp.HERB_WISP_NODE),
        // Rudná štola (docs/adr/0146): pata žíly – OreShaft.VEINS / gen_shaft.py
        GatherSpot.COBALT to shaft(cz.uhk.macroflow.pokemon.cave.OreShaft.COBALT_NODE),
        GatherSpot.OBSIDIAN to shaft(cz.uhk.macroflow.pokemon.cave.OreShaft.OBSIDIAN_NODE),
        GatherSpot.STAR to shaft(cz.uhk.macroflow.pokemon.cave.OreShaft.STAR_NODE),
        // Kácení a hmyz v regionu 2 (docs/adr/0146): pata stromu / střed hejna ve stávajících mapách
        GatherSpot.ASH_TREE to Place(cz.uhk.macroflow.pokemon.cave.AshPlain.ASH_TREE_X, cz.uhk.macroflow.pokemon.cave.AshPlain.ASH_TREE_Y, 1f),
        GatherSpot.CYPRESS to Place(cz.uhk.macroflow.pokemon.cave.Swamp.CYPRESS_X, cz.uhk.macroflow.pokemon.cave.Swamp.CYPRESS_Y, 1f),
        GatherSpot.DRAGON_TREE to Place(cz.uhk.macroflow.pokemon.cave.EchoCanyon.DRAGON_TREE_X, cz.uhk.macroflow.pokemon.cave.EchoCanyon.DRAGON_TREE_Y, 1f),
        GatherSpot.MOTHS to Place(cz.uhk.macroflow.pokemon.cave.AshPlain.MOTH_X, cz.uhk.macroflow.pokemon.cave.AshPlain.MOTH_Y, 1f),
        GatherSpot.DRAGONFLIES to Place(cz.uhk.macroflow.pokemon.cave.MistyLake.DRAGONFLY_X, cz.uhk.macroflow.pokemon.cave.MistyLake.DRAGONFLY_Y, 1f),
        GatherSpot.SCARABS to Place(cz.uhk.macroflow.pokemon.cave.SandTomb.SCARAB_X, cz.uhk.macroflow.pokemon.cave.SandTomb.SCARAB_Y, 1f),
        // Kořenářství v Hlubině (docs/adr/0147): pata záhonu kořenů – ROOT_PATCH v mapě lokace
        GatherSpot.HAIR_ROOTS to root(cz.uhk.macroflow.pokemon.cave.RootCamp.ROOT_PATCH),
        GatherSpot.TUBER_BED to root(cz.uhk.macroflow.pokemon.cave.RootWatch.ROOT_PATCH),
        GatherSpot.SLEEPER_ROOT to root(cz.uhk.macroflow.pokemon.cave.RootBridge.ROOT_PATCH),
        GatherSpot.HEART_SHOOT to root(cz.uhk.macroflow.pokemon.cave.RootTrunk.ROOT_PATCH, cz.uhk.macroflow.pokemon.cave.RootTrunk.ROOT_SCALE),
        // Hlubina (docs/adr/0149): pata žíly v Ražbě, pata stromu / střed hejna v lokacích Hlubiny
        GatherSpot.SILENT_VEIN to quarry(cz.uhk.macroflow.pokemon.cave.RootQuarry.SILENT_NODE),
        GatherSpot.LUMENITE_VEIN to quarry(cz.uhk.macroflow.pokemon.cave.RootQuarry.LUMENITE_NODE),
        GatherSpot.SAP_VEIN to quarry(cz.uhk.macroflow.pokemon.cave.RootQuarry.SAP_NODE),
        GatherSpot.PALE_BIRCH to root(cz.uhk.macroflow.pokemon.cave.RootSlopeCamp.BIRCH_BASE),
        GatherSpot.FOG_FIR to root(cz.uhk.macroflow.pokemon.cave.RootSignal.FIR_BASE),
        GatherSpot.CROWN_BRANCH to root(cz.uhk.macroflow.pokemon.cave.RootForest.BRANCH_BASE, cz.uhk.macroflow.pokemon.cave.RootForest.GATHER_SCALE),
        GatherSpot.CRICKETS to root(cz.uhk.macroflow.pokemon.cave.RootCamp.CRICKET_AT),
        GatherSpot.GLOWFLIES to root(cz.uhk.macroflow.pokemon.cave.RootForest.GLOWFLY_AT, cz.uhk.macroflow.pokemon.cave.RootForest.GATHER_SCALE),
        GatherSpot.BLIND_BEETLES to root(cz.uhk.macroflow.pokemon.cave.RootTemple.BEETLE_AT),
        // Rybaření v Hlubině (docs/adr/0151): střed kroužků na hladině
        GatherSpot.INK_POOL to root(cz.uhk.macroflow.pokemon.cave.RootForest.POOL_AT, cz.uhk.macroflow.pokemon.cave.RootForest.POOL_SCALE),
        GatherSpot.STATUE_SHALLOWS to root(cz.uhk.macroflow.pokemon.cave.RootThreshold.SHALLOWS_AT),
        GatherSpot.THRONE_LIGHT to root(cz.uhk.macroflow.pokemon.cave.RootThreshold.THRONE_AT),
        // Sadařství v Hlubině (docs/adr/0152): pata stromu
        GatherSpot.MIST_PLUM_TREE to root(cz.uhk.macroflow.pokemon.cave.RootSlopeCamp.PLUM_BASE),
        GatherSpot.ROOT_PEAR_TREE to root(cz.uhk.macroflow.pokemon.cave.RootBridge.PEAR_BASE),
        GatherSpot.LANTERN_TREE to root(cz.uhk.macroflow.pokemon.cave.RootForest.LANTERN_BASE, cz.uhk.macroflow.pokemon.cave.RootForest.GATHER_SCALE)
    )

    private fun root(p: Pair<Int, Int>, scale: Float = 1f) = Place(p.first, p.second, scale)

    private fun quarry(node: String): Place = cz.uhk.macroflow.pokemon.cave.RootQuarry.VEINS.getValue(node).let { (x, y) -> Place(x, y, 1f) }

    private fun shaft(node: String): Place = cz.uhk.macroflow.pokemon.cave.OreShaft.VEINS.getValue(node).let { (x, y) -> Place(x, y, 1f) }

    private fun jungle(node: String): Place = cz.uhk.macroflow.pokemon.cave.AncientJungle.MAP.node(node)!!
        .let { Place(it.x, it.y - cz.uhk.macroflow.pokemon.cave.SandTomb.PIT_DY, 1f) }

    private fun herb(node: String): Place = cz.uhk.macroflow.pokemon.cave.Swamp.PATCHES.getValue(node).let { (x, y) -> Place(x, y, 1f) }

    /** Rozměr obrázku mapy lokace, ve kterém jsou souřadnice [PLACES]. */
    fun imageSize(biome: String): Pair<Int, Int> = when (biome) {
        "CAVE_MAZE" -> 150 to 480
        "CAVE_OPEN" -> 150 to 440
        "FOREST" -> ForestSpots.W to ForestSpots.H
        "MINES" -> cz.uhk.macroflow.pokemon.cave.MinesMap.W to cz.uhk.macroflow.pokemon.cave.MinesMap.H
        "ASH_PLAIN" -> cz.uhk.macroflow.pokemon.cave.AshPlain.MAP.artW to cz.uhk.macroflow.pokemon.cave.AshPlain.MAP.artH
        "QUIET_ORCHARD" -> cz.uhk.macroflow.pokemon.cave.QuietOrchard.MAP.artW to cz.uhk.macroflow.pokemon.cave.QuietOrchard.MAP.artH
        "ECHO_CANYON" -> cz.uhk.macroflow.pokemon.cave.EchoCanyon.MAP.artW to cz.uhk.macroflow.pokemon.cave.EchoCanyon.MAP.artH
        "OZVENA" -> cz.uhk.macroflow.pokemon.cave.OzvenaCity.MAP.artW to cz.uhk.macroflow.pokemon.cave.OzvenaCity.MAP.artH
        "MISTY_LAKE" -> cz.uhk.macroflow.pokemon.cave.MistyLake.MAP.artW to cz.uhk.macroflow.pokemon.cave.MistyLake.MAP.artH
        "SAND_TOMB" -> cz.uhk.macroflow.pokemon.cave.SandTomb.MAP.artW to cz.uhk.macroflow.pokemon.cave.SandTomb.MAP.artH
        "ANCIENT_JUNGLE" -> cz.uhk.macroflow.pokemon.cave.AncientJungle.MAP.artW to cz.uhk.macroflow.pokemon.cave.AncientJungle.MAP.artH
        "SWAMP" -> cz.uhk.macroflow.pokemon.cave.Swamp.MAP.artW to cz.uhk.macroflow.pokemon.cave.Swamp.MAP.artH
        "ORE_SHAFT" -> cz.uhk.macroflow.pokemon.cave.OreShaft.MAP.artW to cz.uhk.macroflow.pokemon.cave.OreShaft.MAP.artH
        "ROOT_CAMP" -> cz.uhk.macroflow.pokemon.cave.RootCamp.MAP.artW to cz.uhk.macroflow.pokemon.cave.RootCamp.MAP.artH
        "ROOT_WATCH" -> cz.uhk.macroflow.pokemon.cave.RootWatch.MAP.artW to cz.uhk.macroflow.pokemon.cave.RootWatch.MAP.artH
        "ROOT_BRIDGE" -> cz.uhk.macroflow.pokemon.cave.RootBridge.MAP.artW to cz.uhk.macroflow.pokemon.cave.RootBridge.MAP.artH
        "ROOT_TRUNK" -> cz.uhk.macroflow.pokemon.cave.RootTrunk.MAP.artW to cz.uhk.macroflow.pokemon.cave.RootTrunk.MAP.artH
        "ROOT_QUARRY" -> cz.uhk.macroflow.pokemon.cave.RootQuarry.MAP.artW to cz.uhk.macroflow.pokemon.cave.RootQuarry.MAP.artH
        "ROOT_SLOPECAMP" -> cz.uhk.macroflow.pokemon.cave.RootSlopeCamp.MAP.artW to cz.uhk.macroflow.pokemon.cave.RootSlopeCamp.MAP.artH
        "ROOT_SIGNAL" -> cz.uhk.macroflow.pokemon.cave.RootSignal.MAP.artW to cz.uhk.macroflow.pokemon.cave.RootSignal.MAP.artH
        "ROOT_FOREST" -> cz.uhk.macroflow.pokemon.cave.RootForest.MAP.artW to cz.uhk.macroflow.pokemon.cave.RootForest.MAP.artH
        "ROOT_TEMPLE" -> cz.uhk.macroflow.pokemon.cave.RootTemple.MAP.artW to cz.uhk.macroflow.pokemon.cave.RootTemple.MAP.artH
        "ROOT_THRESHOLD" -> cz.uhk.macroflow.pokemon.cave.RootThreshold.MAP.artW to cz.uhk.macroflow.pokemon.cave.RootThreshold.MAP.artH
        else -> 688 to 1536
    }
}

/** Místa kácení v Hvozdu – musí sedět s tools/mapgen/gen_forest.py (GATHER). */
object ForestSpots {
    const val W = 300
    const val H = 600
    const val BIRCH_X = 238
    const val BIRCH_Y = 470
    const val MAPLE_X = 232
    const val MAPLE_Y = 100
}
