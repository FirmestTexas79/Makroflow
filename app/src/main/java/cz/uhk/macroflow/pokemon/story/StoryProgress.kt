package cz.uhk.macroflow.pokemon.story

import cz.uhk.macroflow.pokemon.cave.SkyPass

/**
 * Čistá logika synchronizace příběhu (docs/adr/0044, bez Androidu – pokryto testy).
 * Příznak `klíč` v GamePrefs se zrcadlí jako předmět `story_<klíč>` = 1 v user_items (Firebase).
 */
object StoryProgress {
    const val PREFIX = "story_"

    fun itemId(key: String) = PREFIX + key

    /** Klíč příznaku z id předmětu (null, pokud to není příznak příběhu). */
    fun keyOf(itemId: String): String? =
        itemId.takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)?.takeIf { isStoryKey(it) }

    /** Výsledek sloučení: co doplnit do GamePrefs a co do synchronizovaných předmětů. */
    data class Merge(val toPrefs: Set<String>, val toItems: Set<String>)

    /**
     * [prefs] = příběhové klíče nastavené lokálně, [items] = klíče ze synchronizovaných předmětů.
     * Postup se jen sčítá – co je kdekoli, platí všude.
     */
    fun merge(prefs: Set<String>, items: Set<String>): Merge {
        val p = prefs.filter(::isStoryKey).toSet()
        val i = items.filter(::isStoryKey).toSet()
        return Merge(toPrefs = i - p, toItems = p - i)
    }

    /** Pevné klíče příběhu (kromě strážců a krystalů, které mají předponu). */
    val STORY_KEYS = setOf(
        "crystals_placed", "legend_faced",
        SkyPass.VISITED_KEY, SkyPass.GATE_SEEN_KEY, SkyPass.HEART_PLACED_KEY,
        ForestHeart.ROT_DEFEATED_KEY,
        // Doly (docs/adr/0049)
        cz.uhk.macroflow.pokemon.cave.MinesMap.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.MinesMap.NET_TAKEN_KEY,
        Vendelin.BOOK_SIGNED_KEY,
        // Akt II (docs/adr/0088)
        cz.uhk.macroflow.pokemon.cave.AshPlain.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.QuietOrchard.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.EchoCanyon.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.OzvenaCity.VISITED_KEY,
        cz.uhk.macroflow.pokemon.cave.MistyLake.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.SandTomb.VISITED_KEY,
        cz.uhk.macroflow.pokemon.cave.Swamp.VISITED_KEY, cz.uhk.macroflow.pokemon.cave.Swamp.MET_KEY,
        Ozvena.BOOK_KEY,
        // „viděno“ příznaky, ať se po obnově úvodní texty neopakují (docs/adr/0139)
        AbyssLift.RIDDEN_KEY, Aftermath.SEEN_KEY
    ) + SecretGrove.KEYS + Fenn.ALL_KEYS + MemoryBook.KEYS + Masters.KEYS + cz.uhk.macroflow.pokemon.cave.TowerLobby.VISITED_KEY + TowerStory.KEYS + cz.uhk.macroflow.pokemon.cave.RootCamp.VISITED_KEY + cz.uhk.macroflow.pokemon.cave.RootWatch.VISITED_KEY + cz.uhk.macroflow.pokemon.cave.RootSlopeCamp.VISITED_KEY + cz.uhk.macroflow.pokemon.cave.RootSignal.VISITED_KEY + Signal.KEYS + cz.uhk.macroflow.pokemon.cave.RootBridge.VISITED_KEY + NightShift.KEYS + SlopeWater.KEYS + cz.uhk.macroflow.pokemon.cave.Smithy.KEYS + cz.uhk.macroflow.pokemon.cave.Tavern.VISITED_KEY + cz.uhk.macroflow.pokemon.cave.RootNameless.VISITED_KEY + cz.uhk.macroflow.pokemon.cave.RootTemple.VISITED_KEY + cz.uhk.macroflow.pokemon.cave.RootForest.VISITED_KEY + DrakirraFinal.KEYS + cz.uhk.macroflow.pokemon.cave.RootThreshold.VISITED_KEY + cz.uhk.macroflow.pokemon.cave.RootTrunk.VISITED_KEY + Trpitel.KEYS + ForestNames.KEYS + Lanterns.KEYS + Collectibles.KEYS + Finale.KEYS + cz.uhk.macroflow.pokemon.cave.RootHeart.VISITED_KEY

    fun isStoryKey(key: String): Boolean =
        key.startsWith("boss_defeated_") || key.startsWith("crystal_") ||
            key.startsWith(cz.uhk.macroflow.pokemon.zone.ZoneOne.SEEN_PREFIX) ||   // objevené lokace (docs/adr/0052)
            key.startsWith(Dreams.PREFIX) ||                                     // zdálo se (docs/adr/0057)
            key.startsWith(Insight.PAGE_PREFIX) || key in STORY_KEYS
}
