package cz.uhk.macroflow.pokemon.skills

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.random.Random

/** Zkratka pro bonusy jídel (docs/adr/0145). */
private typealias CB = cz.uhk.macroflow.pokemon.cooking.Boost

/**
 * Dovednosti Makrosvěta (docs/adr/0034) po vzoru Legends of IdleOn – svět 1 má tři:
 * Chytání, Výrobu a Pěstování. Čistý Kotlin, pokryto testy.
 */
enum class Skill(val id: String, val label: String, val verb: String) {
    CATCHING("catching", "Chytání", "chytáním Makromonů"),
    CRAFTING("crafting", "Výroba", "výrobou u pracovního stolu"),
    HARVESTING("harvesting", "Pěstování", "sklizní bobulí ze záhonů"),
    /** docs/adr/0035 – těží se krumpáčem v horách, i když jsi pryč (AFK). */
    MINING("mining", "Těžba", "těžbou rud krumpáčem"),
    LOGGING("logging", "Kácení", "kácením stromů sekerou"),
    /** docs/adr/0049 – chytá se síťkou v Dolech, i když jsi pryč (AFK). */
    BUG_CATCHING("bugcatching", "Chytání hmyzu", "chytáním hmyzu síťkou v Dolech"),
    /** Region 2 (docs/adr/0119) – česákem ze stromů ve Ztichlém sadu, ovoce na stromech roste, i když jsi pryč (AFK). */
    ORCHARD("orchard", "Sadařství", "sklizní ovoce česákem ve Ztichlém sadu"),
    /** Region 2 (docs/adr/0120, 0122) – prutem v kaňonu, v rybníku v Ozvěně a z mola Mlžného jezera; každé místo má jiné šance na tři druhy ryb. */
    FISHING("fishing", "Rybaření", "rybařením prutem v kaňonu, v Ozvěně a u Mlžného jezera"),
    /** Region 2 (docs/adr/0123) – lopatkou v Písečné hrobce (AFK), nálezy se vykopávají štětcem (aktivně). */
    ARCHAEOLOGY("archaeology", "Archeologie", "vykopávkami v Písečné hrobce"),
    /** Region 2 (docs/adr/0144) – srpem v Bludné bažině (AFK): rašeliník, blatouch, svítivka a bludičkový květ. */
    HERBALISM("herbalism", "Bylinkářství", "sběrem bylin srpem v Bludné bažině"),
    /** Region 2 (docs/adr/0145) – v hostinci v Ozvěně: z koření se objevují recepty, stanice vaří i bez hráče. */
    COOKING("cooking", "Vaření", "objevováním receptů a vařením v hostinci v Ozvěně"),
    /** Hlubina (docs/adr/0147) – rýčem na Stanici 8, u Pozorovatelny B, na Kořenovém mostě a u Kmene (AFK). */
    ROOTCRAFT("rootcraft", "Kořenářství", "vykopáváním kořenů rýčem v Hlubině");

    /** Předmět v user_items, jehož množství = celkové nasbírané XP (synchronizuje se s Firebase). */
    val xpItemId: String get() = "skill_xp_$id"

    companion object {
        fun from(id: String?): Skill? = entries.firstOrNull { it.id == id }
    }
}

object SkillMath {

    const val MAX_LEVEL = 200

    /**
     * XP potřebné z levelu [level] na další (vzorec profesí z IdleOn):
     * ⌊15 + 4·L + (1,5·L)^2,2 + 5·L·1,45^max(0, (L−20)/7)⌋
     */
    fun xpToNext(level: Int): Long {
        val l = level.toDouble()
        return floor(15 + 4 * l + (l * 1.5).pow(2.2) + 5 * l * 1.45.pow(max(0.0, (l - 20) / 7))).toLong()
    }

    data class Progress(val level: Int, val xpInLevel: Long, val xpNeeded: Long) {
        val fraction: Float get() = if (xpNeeded <= 0) 1f else (xpInLevel.toFloat() / xpNeeded).coerceIn(0f, 1f)
    }

    /** Level začíná na 1; [totalXp] = vše nasbírané od začátku. */
    fun progress(totalXp: Long): Progress {
        var level = 1
        var rest = totalXp.coerceAtLeast(0)
        while (level < MAX_LEVEL) {
            val need = xpToNext(level)
            if (rest < need) return Progress(level, rest, need)
            rest -= need; level++
        }
        return Progress(MAX_LEVEL, 0, 0)
    }

    fun levelOf(totalXp: Long): Int = progress(totalXp).level

    /** Celkové XP potřebné k dosažení levelu (level 1 = 0). */
    fun totalForLevel(level: Int): Long = (1 until level.coerceIn(1, MAX_LEVEL)).sumOf { xpToNext(it) }

    /** Do tohoto levelu přibývá dovednostní bod (docs/adr/0059); nad ním už jen pasivní bonus. */
    const val POINT_CAP = 50

    /** Bod přibude za každý level od 2 do [POINT_CAP] – celkem 49. */
    fun isSkillPointLevel(level: Int): Boolean = level in 2..POINT_CAP

    fun skillPointsEarned(level: Int): Int = (level.coerceAtMost(POINT_CAP) - 1).coerceAtLeast(0)

    /** Další level, na kterém přibude bod (null = všechny body už jsou). */
    fun nextSkillPointLevel(level: Int): Int? = (level + 1).takeIf { it <= POINT_CAP }

    /** Strom II (docs/adr/0133): od levelu 51 přibývá za každý level mistrovský bod – do Lv 200 celkem 150. */
    const val MASTERY_FROM = POINT_CAP + 1

    fun masteryPointsEarned(level: Int): Int = (level.coerceAtMost(MAX_LEVEL) - POINT_CAP).coerceAtLeast(0)

    /** Body pro strom daného stupně (1 = dovednostní, 2 = mistrovské). */
    fun pointsEarned(level: Int, tier: Int): Int = if (tier >= 2) masteryPointsEarned(level) else skillPointsEarned(level)

    /** Všechny body obou stromů – co přibylo při levelu. */
    fun allPointsEarned(level: Int): Int = skillPointsEarned(level) + masteryPointsEarned(level)

    /** Další level, na kterém přibude bod do stromu [tier] (null = už žádný nepřibude). */
    fun nextPointLevel(level: Int, tier: Int): Int? =
        if (tier >= 2) maxOf(level + 1, MASTERY_FROM).takeIf { it <= MAX_LEVEL } else nextSkillPointLevel(level)

    /**
     * Zisk XP: ⌊Základ × (1 + ΣAᵢ) × ΠMⱼ × Koeficient času⌋.
     * [additive] = procentní bonusy jako desetinná čísla (0,15 = +15 %) – nejdřív se sečtou;
     * [multipliers] = samostatné násobitele (2 = ×2) – násobí celý výsledek.
     */
    fun gain(base: Double, additive: List<Double> = emptyList(), multipliers: List<Double> = emptyList(), time: Double = 1.0): Int =
        // +1e-9: 100 × 1,15 = 114,999… by se jinak zaokrouhlilo na 114
        floor(base * (1 + additive.sum()) * multipliers.fold(1.0) { a, m -> a * m } * time + 1e-9).toInt().coerceAtLeast(0)

    /** Celkový násobitel XP (pro zobrazení): (1 + ΣA) × ΠM. */
    fun xpMultiplier(additive: List<Double>, multipliers: List<Double> = emptyList()): Double =
        (1 + additive.sum()) * multipliers.fold(1.0) { a, m -> a * m }

    /** Pasivní bonus za level: +1 % za každý level nad první (level 2 = 1 %), nejvýš 50 %. */
    fun passiveBonus(level: Int): Double = (0.01 * (level - 1)).coerceIn(0.0, 0.5)

    /**
     * Snížení šance jako v IdleOn: bonus se nebere z celkové hodnoty, ale z původní šance –
     * šance − šance × bonus (8 % s bonusem 10 % = 7,2 %, ne −2 %).
     */
    fun reduced(baseChance: Double, bonus: Double): Double = (baseChance - baseChance * bonus.coerceIn(0.0, 1.0)).coerceAtLeast(0.0)

    /**
     * Hod na dvojitý výsledek (multicraft / multiharvest). Šance nad 100 % (Strom II, docs/adr/0133)
     * dává jistý dvojitý kus a zbytek je šance na trojitý (150 % = vždy 2, v polovině případů 3).
     */
    fun rollDouble(chance: Double, rng: Random = Random.Default): Int {
        val c = chance.coerceIn(0.0, 2.0)
        val sure = floor(c).toInt()
        return 1 + sure + if (rng.nextDouble() < c - sure) 1 else 0
    }
}

/**
 * Strom dovedností po vzoru talentů z IdleOn (docs/adr/0059): za každý level dovednosti přibude
 * jeden bod (do levelu [SkillMath.POINT_CAP]). Většina uzlů má víc úrovní (např. 5×), každá úroveň
 * stojí [Node.cost] bodů a přidá svůj efekt znovu. Další stupeň (II, III) se otevře, až má předchozí
 * uzel potřebnou úroveň a dovednost potřebný level. Bodů je do levelu 50 méně, než strom unese –
 * hráč si vybírá, co vylepší. Přeučit (vrátit body) jde za mince.
 */
object SkillTree {

    sealed class Effect {
        /** Místo v aktivním týmu (výchozí je jedno, celkem až 6). */
        object TeamSlot : Effect()
        /** Aditivní bonus k XP dovednosti uzlu (0,05 = +5 %). */
        data class XpBonus(val add: Double) : Effect()
        /** Bonus k XP jiné dovednosti (synergie jako v IdleOn). */
        data class XpFor(val skill: Skill, val add: Double) : Effect()
        /** Bonus k XP všech ostatních dovedností. */
        data class XpOthers(val add: Double) : Effect()
        object MorePlots : Effect()
        object BasicEquipment : Effect()
        /** Kratší růst bobulí (0,05 = o 5 % rychleji). */
        data class FasterGrowth(val by: Double) : Effect()
        /** Efektivita nástroje dovednosti uzlu (0,1 = +10 %). */
        data class Efficiency(val add: Double) : Effect()
        /** Efektivita všech nástrojů (krumpáč, sekera, síťka). */
        data class EfficiencyAll(val add: Double) : Effect()
        /** Delší AFK – kolik hodin navíc se počítá, když jsi pryč. */
        data class AfkHours(val hours: Int) : Effect()
        /** Šance na dvojitý kus (těžba, kácení, hmyz, výroba, sklizeň). */
        data class MultiChance(val add: Double) : Effect()
        /** Kořist z Makromonů padá častěji (0,05 = +5 %). */
        data class DropRate(val add: Double) : Effect()
        /** Menší šance, že Makromon uteče z ballu (0,02 = −2 %). */
        data class CatchBonus(val add: Double) : Effect()
        /** Archeologie (docs/adr/0123): šance na nález při TIKu (0,04 = ×1,04). */
        data class FindChance(val add: Double) : Effect()
        /** Archeologie: štěstí na vzácné nálezy. */
        data class RarityLuck(val add: Double) : Effect()
        /** Vaření (docs/adr/0145): rychlejší vaření porcí (0,1 = o 10 % rychleji). */
        data class CookSpeed(val add: Double) : Effect()
        /** Vaření: rychlejší objevování receptů. */
        data class DiscoverSpeed(val add: Double) : Effect()
        /** Vaření: koření padá při sběru častěji (0,1 = ×1,1). */
        data class SpiceFind(val add: Double) : Effect()
        /** Vaření: štěstí na vzácnější recepty při objevování. */
        data class RecipeLuck(val add: Double) : Effect()
        /** Archeologie: širší pásmo tempa štětce. */
        data class BrushBand(val add: Double) : Effect()
        /** Archeologie: místo navíc pro čekající nález. */
        object FindSlot : Effect()
        /** Archeologie: pokus sondou navíc při prospektorování. */
        object ExtraProbe : Effect()
        /** Archeologie: při vykopávce je vidět obrys nálezu pod pískem. */
        object Outline : Effect()
        /** Víc efektů najednou (vrcholné uzly). */
        data class Many(val list: List<Effect>) : Effect()
    }

    /**
     * [maxRank] = kolikrát jde uzel vylepšit, [cost] = body za jednu úroveň,
     * [requires] + [needs] = předchozí uzel a jeho potřebná úroveň (výchozí: maximální),
     * [minLevel] = potřebný level dovednosti.
     */
    data class Node(
        val id: String,
        val skill: Skill,
        val title: String,
        val description: String,
        val cost: Int,
        val requires: String? = null,
        val effect: Effect,
        val maxRank: Int = 1,
        val minLevel: Int = 1,
        val needs: Int? = null,
        /** 1 = strom do Lv 50 (dovednostní body), 2 = Strom II od Lv 51 (mistrovské body, docs/adr/0133). */
        val tier: Int = 1
    ) {
        val itemId: String get() = "skill_node_$id"
        /** Struktura hry (tým, záhony, vybavení) – přeučení ji nevrací. */
        val keepOnReset: Boolean get() = effect is Effect.TeamSlot || effect is Effect.MorePlots || effect is Effect.BasicEquipment
        val totalCost: Int get() = cost * maxRank
    }

    /** Řada zkušeností I–III (5 %, 10 %, 25 % za úroveň, po 5 úrovních), společná všem dovednostem. */
    private fun xpLine(skill: Skill, id: String, names: Triple<String, String, String>, what: String): List<Node> = listOf(
        Node(id, skill, names.first, "XP za $what.", 1, effect = Effect.XpBonus(0.05), maxRank = 5),
        Node("${id}2", skill, names.second, "XP za $what.", 1, id, Effect.XpBonus(0.10), maxRank = 5, minLevel = 15),
        Node("${id}3", skill, names.third, "XP za $what.", 2, "${id}2", Effect.XpBonus(0.25), maxRank = 5, minLevel = 30)
    )

    /** Strom sběrné dovednosti (těžba, kácení, hmyz) – stejná kostra, jiná jména a synergie. */
    private fun gathering(
        skill: Skill, p: String, tool: String, what: String,
        xpNames: Triple<String, String, String>,
        eff: Pair<String, String>, multi: Pair<String, String>, afk: Pair<String, String>,
        synergy: Node, master: String
    ): List<Node> = listOf(
        Node("${p}_eff", skill, eff.first, "Efektivita $tool.", 1, effect = Effect.Efficiency(0.10), maxRank = 5),
        Node("${p}_eff2", skill, eff.second, "Efektivita $tool.", 2, "${p}_eff", Effect.Efficiency(0.20), maxRank = 5, minLevel = 20),
        Node("${p}_multi", skill, multi.first, "Šance na dvojitý kus.", 1, "${p}_eff", Effect.MultiChance(0.02), maxRank = 5, minLevel = 8, needs = 2),
        Node("${p}_multi2", skill, multi.second, "Šance na dvojitý kus.", 2, "${p}_multi", Effect.MultiChance(0.03), maxRank = 5, minLevel = 35),
        Node("${p}_afk", skill, afk.first, "Když jsi pryč, pracuje se déle.", 1, "${p}_eff", Effect.AfkHours(3), maxRank = 4, minLevel = 5, needs = 1),
        Node("${p}_afk2", skill, afk.second, "Když jsi pryč, pracuje se déle.", 2, "${p}_afk", Effect.AfkHours(4), maxRank = 3, minLevel = 25),
        Node("${p}_master", skill, master, "Vrchol stromu: efektivita +50 % a XP +25 %.", 5, "${p}_eff2",
            Effect.Many(listOf(Effect.Efficiency(0.50), Effect.XpBonus(0.25))), minLevel = 50, needs = 1)
    ) + xpLine(skill, "${p}_xp", xpNames, what) + synergy

    val NODES: List<Node> = listOf(
        // ── Chytání: tým, pevný hod, kořist ───────────────────────────────────
        Node("team_2", Skill.CATCHING, "Parťák navíc", "V týmu můžeš mít až DVA Makromony.", 1, effect = Effect.TeamSlot, minLevel = 2),
        Node("team_3", Skill.CATCHING, "Trojice", "V týmu můžeš mít až TŘI Makromony.", 2, "team_2", Effect.TeamSlot, minLevel = 5),
        Node("team_4", Skill.CATCHING, "Čtveřice", "V týmu můžeš mít až ČTYŘI Makromony.", 3, "team_3", Effect.TeamSlot, minLevel = 12),
        Node("team_5", Skill.CATCHING, "Pětice", "V týmu můžeš mít až PĚT Makromonů.", 4, "team_4", Effect.TeamSlot, minLevel = 20),
        Node("team_6", Skill.CATCHING, "Plný tým", "V týmu můžeš mít až ŠEST Makromonů.", 5, "team_5", Effect.TeamSlot, minLevel = 30),
        Node("catch_grip", Skill.CATCHING, "Pevný hod", "Makromon z ballu uteče méně často.", 1, effect = Effect.CatchBonus(0.02), maxRank = 5, minLevel = 3),
        Node("catch_grip2", Skill.CATCHING, "Mistrovský hod", "Makromon z ballu uteče méně často.", 2, "catch_grip", Effect.CatchBonus(0.03), maxRank = 5, minLevel = 25),
        Node("catch_loot", Skill.CATCHING, "Lovec kořisti", "Kořist z Makromonů padá častěji.", 1, "catch_grip", Effect.DropRate(0.05), maxRank = 5, minLevel = 8, needs = 2),
        Node("catch_loot2", Skill.CATCHING, "Sběratel trofejí", "Kořist z Makromonů padá častěji.", 2, "catch_loot", Effect.DropRate(0.10), maxRank = 5, minLevel = 28),
        Node("catch_master", Skill.CATCHING, "Legendární lovec", "Vrchol stromu: kořist +25 % a útěk z ballu −10 %.", 5, "catch_loot2",
            Effect.Many(listOf(Effect.DropRate(0.25), Effect.CatchBonus(0.10))), minLevel = 50, needs = 1)
    ) + xpLine(Skill.CATCHING, "catch_xp", Triple("Zkušený lovec I", "Zkušený lovec II", "Zkušený lovec III"), "chytání") + listOf(

        // ── Výroba: vybavení, dvojitá výroba, nástroje a učitel ───────────────
        Node("basic_gear", Skill.CRAFTING, "Základní vybavení", "Můžeš vyrábět dobrodruhův set u pracovního stolu na louce.", 1, effect = Effect.BasicEquipment),
        Node("craft_multi", Skill.CRAFTING, "Dvojitá výroba", "Šance, že vyrobíš kus navíc.", 1, "basic_gear", Effect.MultiChance(0.03), maxRank = 5, minLevel = 4),
        Node("craft_multi2", Skill.CRAFTING, "Mistrovská dílna", "Šance, že vyrobíš kus navíc.", 2, "craft_multi", Effect.MultiChance(0.05), maxRank = 5, minLevel = 25),
        Node("craft_tools", Skill.CRAFTING, "Nástrojář", "Efektivita krumpáče, sekery, síťky, česáku i prutu.", 1, "basic_gear", Effect.EfficiencyAll(0.04), maxRank = 5, minLevel = 10),
        Node("craft_teach", Skill.CRAFTING, "Učitel", "XP všech ostatních dovedností.", 1, "craft_tools", Effect.XpOthers(0.02), maxRank = 5, minLevel = 18),
        Node("craft_master", Skill.CRAFTING, "Velmistr dílny", "Vrchol stromu: dvojitá výroba +10 % a XP ostatních dovedností +10 %.", 5, "craft_multi2",
            Effect.Many(listOf(Effect.MultiChance(0.10), Effect.XpOthers(0.10))), minLevel = 50, needs = 1)
    ) + xpLine(Skill.CRAFTING, "craft_xp", Triple("Zručné ruce I", "Zručné ruce II", "Zručné ruce III"), "výrobu") + listOf(

        // ── Pěstování: záhony, hnojivo, úroda, bylinkář ───────────────────────
        Node("more_plots", Skill.HARVESTING, "Nové záhony", "Opravíš dva zničené záhony – budeš jich mít čtyři.", 1, effect = Effect.MorePlots),
        Node("fast_growth", Skill.HARVESTING, "Hnojivo", "Bobule rostou rychleji.", 1, "more_plots", Effect.FasterGrowth(0.05), maxRank = 5, minLevel = 3),
        Node("fast_growth2", Skill.HARVESTING, "Zázračné hnojivo", "Bobule rostou rychleji.", 2, "fast_growth", Effect.FasterGrowth(0.07), maxRank = 5, minLevel = 25),
        Node("harvest_multi", Skill.HARVESTING, "Bohatá úroda", "Šance na dvojitou sklizeň.", 1, "more_plots", Effect.MultiChance(0.03), maxRank = 5, minLevel = 6),
        Node("harvest_multi2", Skill.HARVESTING, "Požehnaná úroda", "Šance na dvojitou sklizeň.", 2, "harvest_multi", Effect.MultiChance(0.05), maxRank = 5, minLevel = 30),
        Node("harvest_herb", Skill.HARVESTING, "Bylinkář", "Bobule do ballů – XP za výrobu.", 1, "harvest_multi", Effect.XpFor(Skill.CRAFTING, 0.04), maxRank = 5, minLevel = 12, needs = 1),
        Node("harvest_master", Skill.HARVESTING, "Strážce zahrady", "Vrchol stromu: růst o 10 % rychleji a dvojitá sklizeň +10 %.", 5, "fast_growth2",
            Effect.Many(listOf(Effect.FasterGrowth(0.10), Effect.MultiChance(0.10))), minLevel = 50, needs = 1)
    ) + xpLine(Skill.HARVESTING, "harvest_xp", Triple("Zelená ruka I", "Zelená ruka II", "Zelená ruka III"), "sklizeň") +

        // ── Těžba, kácení, hmyz ───────────────────────────────────────────────
        gathering(Skill.MINING, "mine", "krumpáče", "těžbu",
            Triple("Horník I", "Horník II", "Horník III"),
            "Pevný úchop" to "Diamantový hrot", "Bohatá žíla" to "Zlatá žíla", "Dlouhá směna" to "Noční směna",
            Node("mine_smith", Skill.MINING, "Kovářova ruda", "Ruda pro dílnu – XP za výrobu.", 1, "mine_xp", Effect.XpFor(Skill.CRAFTING, 0.05), maxRank = 3, minLevel = 12, needs = 3),
            "Mistr horník") +
        gathering(Skill.LOGGING, "log", "sekery", "kácení",
            Triple("Dřevorubec I", "Dřevorubec II", "Dřevorubec III"),
            "Nabroušené ostří" to "Ostří z ocele", "Dvojitý řez" to "Pila z hor", "Celodenní šichta" to "Přesčas",
            Node("log_compost", Skill.LOGGING, "Kompost z pilin", "Piliny na záhony – XP za sklizeň.", 1, "log_xp", Effect.XpFor(Skill.HARVESTING, 0.05), maxRank = 3, minLevel = 12, needs = 3),
            "Mistr dřevorubec") +
        // Chytání hmyzu síťkou v Dolech (docs/adr/0049)
        gathering(Skill.BUG_CATCHING, "net", "síťky", "chytání hmyzu",
            Triple("Entomolog I", "Entomolog II", "Entomolog III"),
            "Lehká ruka" to "Bleskový švih", "Plná síťka" to "Roj v síťce", "Noční lov" to "Lov do rána",
            Node("net_bait", Skill.BUG_CATCHING, "Návnada", "Hmyz láká Makromony – XP za chytání.", 1, "net_xp", Effect.XpFor(Skill.CATCHING, 0.05), maxRank = 3, minLevel = 12, needs = 3),
            "Mistr entomolog") +
        // Sadařství ve Ztichlém sadu (docs/adr/0119)
        gathering(Skill.ORCHARD, "orch", "česáku", "sadařství",
            Triple("Sadař I", "Sadař II", "Sadař III"),
            "Jistá ruka" to "Dlouhá tyč", "Plný koš" to "Obtěžkané větve", "Zralé do rána" to "Sad bez dozoru",
            Node("orch_juice", Skill.ORCHARD, "Ovocná šťáva", "Šťáva z padavek na záhony – XP za sklizeň.", 1, "orch_xp", Effect.XpFor(Skill.HARVESTING, 0.05), maxRank = 3, minLevel = 12, needs = 3),
            "Mistr sadař") +
        // Rybaření v Ozvěnovém kaňonu (docs/adr/0120)
        gathering(Skill.FISHING, "fishg", "prutu", "rybaření",
            Triple("Rybář I", "Rybář II", "Rybář III"),
            "Pevné zápěstí" to "Dlouhý hod", "Plný vezírek" to "Hejno pod hladinou", "Noční nástraha" to "Řeka nespí",
            Node("fishg_bait", Skill.FISHING, "Červi z kompostu", "Návnada ze záhonů – XP za sklizeň i rybaření.", 1, "fishg_xp", Effect.XpFor(Skill.HARVESTING, 0.05), maxRank = 3, minLevel = 12, needs = 3),
            "Mistr rybář") +
        // Bylinkářství v Bludné bažině (docs/adr/0144)
        gathering(Skill.HERBALISM, "herbal", "srpu", "bylinkářství",
            Triple("Bylinkář I", "Bylinkář II", "Bylinkář III"),
            "Ostrý srp" to "Srp z měsíčního kovu", "Plná brašna" to "Trs za trsem", "Mlha do rána" to "Bažina nespí",
            Node("herbal_brew", Skill.HERBALISM, "Byliny do kotle", "Sušené byliny pro dílnu – XP za výrobu.", 1, "herbal_xp", Effect.XpFor(Skill.CRAFTING, 0.05), maxRank = 3, minLevel = 12, needs = 3),
            "Mistr bylinkář") +
        // Kořenářství v Hlubině (docs/adr/0147)
        gathering(Skill.ROOTCRAFT, "rootc", "rýče", "kořenářství",
            Triple("Kořenář I", "Kořenář II", "Kořenář III"),
            "Nabroušený list" to "Rýč z kůry", "Plný pytel" to "Kořen za kořenem", "Kopat do rána" to "Hlubina nespí",
            Node("rootc_tea", Skill.ROOTCRAFT, "Odvar z kořínků", "Kořínky na záhony – XP za sklizeň.", 1, "rootc_xp", Effect.XpFor(Skill.HARVESTING, 0.05), maxRank = 3, minLevel = 12, needs = 3),
            "Mistr kořenář") +
        // Archeologie v Písečné hrobce (docs/adr/0123) – vlastní strom: lopatka, nálezy, štětec, prospektor
        listOf(
            Node("arch_eff", Skill.ARCHAEOLOGY, "Ostrá lopatka", "Efektivita lopatky.", 1, effect = Effect.Efficiency(0.10), maxRank = 5),
            Node("arch_eff2", Skill.ARCHAEOLOGY, "Obsidiánová hrana", "Efektivita lopatky.", 2, "arch_eff", Effect.Efficiency(0.20), maxRank = 5, minLevel = 20),
            Node("arch_multi", Skill.ARCHAEOLOGY, "Bohatá vrstva", "Šance na dvojitý kus.", 1, "arch_eff", Effect.MultiChance(0.02), maxRank = 5, minLevel = 8, needs = 2),
            Node("arch_afk", Skill.ARCHAEOLOGY, "Dlouhá výprava", "Když jsi pryč, kope se déle.", 1, "arch_eff", Effect.AfkHours(3), maxRank = 4, minLevel = 5, needs = 1),
            Node("arch_nose", Skill.ARCHAEOLOGY, "Čich na nález", "Větší šance, že TIK odhalí nález.", 1, effect = Effect.FindChance(0.06), maxRank = 5, minLevel = 3),
            Node("arch_luck", Skill.ARCHAEOLOGY, "Šťastná vrstva", "Častěji vzácné nálezy.", 2, "arch_nose", Effect.RarityLuck(0.10), maxRank = 3, minLevel = 15, needs = 3),
            Node("arch_probe", Skill.ARCHAEOLOGY, "Prospektor", "Pokus sondou navíc při hledání naleziště.", 1, "arch_nose", Effect.ExtraProbe, maxRank = 2, minLevel = 10, needs = 2),
            Node("arch_hand", Skill.ARCHAEOLOGY, "Jemná ruka", "Širší pásmo tempa štětce.", 1, effect = Effect.BrushBand(0.05), maxRank = 5, minLevel = 4),
            Node("arch_cart", Skill.ARCHAEOLOGY, "Trpělivost", "Na vykopání může čekat o nález víc.", 2, "arch_hand", Effect.FindSlot, maxRank = 2, minLevel = 18, needs = 3),
            Node("arch_sight", Skill.ARCHAEOLOGY, "Oko pod písek", "Při vykopávce tušíš obrys nálezu pod hlínou.", 2, "arch_hand", Effect.Outline, minLevel = 25, needs = 5),
            Node("arch_master", Skill.ARCHAEOLOGY, "Mistr archeolog", "Vrchol stromu: efektivita +50 %, XP +25 % a šance na nález +20 %.", 5, "arch_eff2",
                Effect.Many(listOf(Effect.Efficiency(0.50), Effect.XpBonus(0.25), Effect.FindChance(0.20))), minLevel = 50, needs = 1)
        ) + xpLine(Skill.ARCHAEOLOGY, "arch_xp", Triple("Archeolog I", "Archeolog II", "Archeolog III"), "archeologii") +
        // Vaření v hostinci (docs/adr/0145) – oheň (objevování), nos na koření, rychlé ruce (vaření), pomalý hrnec
        listOf(
            Node("cook_fire", Skill.COOKING, "Rozdmýchaný oheň", "Recepty se objevují rychleji.", 1, effect = Effect.DiscoverSpeed(0.06), maxRank = 5),
            Node("cook_fire2", Skill.COOKING, "Výheň v krbu", "Recepty se objevují rychleji.", 2, "cook_fire", Effect.DiscoverSpeed(0.08), maxRank = 5, minLevel = 20),
            Node("cook_nose", Skill.COOKING, "Nos na koření", "Při sběru v ostatních povoláních padá koření častěji.", 1, "cook_fire", Effect.SpiceFind(0.06), maxRank = 5, minLevel = 5, needs = 2),
            Node("cook_luck", Skill.COOKING, "Šťastná vařečka", "Při objevování častěji padne vzácnější recept.", 2, "cook_nose", Effect.RecipeLuck(0.10), maxRank = 3, minLevel = 15, needs = 3),
            Node("cook_speed", Skill.COOKING, "Rychlé ruce", "Porce se vaří rychleji.", 1, effect = Effect.CookSpeed(0.06), maxRank = 5, minLevel = 3),
            Node("cook_speed2", Skill.COOKING, "Pekařská pec", "Porce se vaří rychleji.", 2, "cook_speed", Effect.CookSpeed(0.08), maxRank = 5, minLevel = 25),
            Node("cook_afk", Skill.COOKING, "Pomalý hrnec", "Když jsi pryč, stanice vaří déle.", 1, "cook_speed", Effect.AfkHours(3), maxRank = 4, minLevel = 8, needs = 2),
            Node("cook_master", Skill.COOKING, "Mistr kuchař", "Vrchol stromu: objevování i vaření +25 % rychleji a XP +25 %.", 5, "cook_fire2",
                Effect.Many(listOf(Effect.DiscoverSpeed(0.25), Effect.CookSpeed(0.25), Effect.XpBonus(0.25))), minLevel = 50, needs = 1)
        ) + xpLine(Skill.COOKING, "cook_xp", Triple("Kuchtík", "Kuchař", "Šéfkuchař"), "vaření") +
        tierTwo()

    // ── Strom II (docs/adr/0133): od Lv 51 za mistrovské body, otevře ho vrchol prvního stromu ──

    private const val T2 = SkillMath.MASTERY_FROM
    private const val MULTI_NOTE = " Nad 100 % se mění v šanci na trojitý kus."

    /** Uzel Stromu II – jen zkratka, ať se nemusí všude psát tier = 2. */
    private fun n2(id: String, skill: Skill, title: String, desc: String, cost: Int, requires: String, effect: Effect,
                   maxRank: Int = 5, minLevel: Int = T2, needs: Int? = null) =
        Node(id, skill, title, desc, cost, requires, effect, maxRank, minLevel, needs, tier = 2)

    /**
     * Strom II sběrné dovednosti: kořen (efektivita) navazuje na vrchol prvního stromu. Pod ním zkušenosti IV–V
     * s Vypravěčem (XP ostatním), dvojitý kus, delší AFK a efektivita II s velmistrovským vrcholem na Lv 100.
     * [names] = efektivita, XP IV, dvojitý kus, AFK, vypravěč, XP V, efektivita II, vrchol.
     */
    private fun gathering2(skill: Skill, p: String, tool: String, what: String, names: List<String>): List<Node> {
        val r = "${p}_ii_eff"
        return listOf(
            n2(r, skill, names[0], "Efektivita $tool – první krok za hranici mistra.", 2, "${p}_master", Effect.Efficiency(0.15), needs = 1),
            n2("${p}_ii_xp", skill, names[1], "XP za $what.", 2, r, Effect.XpBonus(0.30), minLevel = 55, needs = 2),
            n2("${p}_ii_multi", skill, names[2], "Šance na dvojitý kus.$MULTI_NOTE", 3, r, Effect.MultiChance(0.04), minLevel = 60, needs = 3),
            n2("${p}_ii_afk", skill, names[3], "Když jsi pryč, pracuje se ještě déle.", 3, r, Effect.AfkHours(4), maxRank = 3, minLevel = 65, needs = 1),
            n2("${p}_ii_share", skill, names[4], "Co ses naučil, předáš dál – XP všech ostatních dovedností.", 2, "${p}_ii_xp", Effect.XpOthers(0.03), minLevel = 70, needs = 3),
            n2("${p}_ii_xp2", skill, names[5], "XP za $what.", 3, "${p}_ii_xp", Effect.XpBonus(0.50), minLevel = 85),
            n2("${p}_ii_eff2", skill, names[6], "Efektivita $tool.", 3, r, Effect.Efficiency(0.25), minLevel = 80),
            n2("${p}_ii_master", skill, names[7], "Velmistr: efektivita +100 %, XP +50 %, dvojitý kus +5 % a AFK +6 h.", 10, "${p}_ii_eff2",
                Effect.Many(listOf(Effect.Efficiency(1.0), Effect.XpBonus(0.50), Effect.MultiChance(0.05), Effect.AfkHours(6))), maxRank = 1, minLevel = 100, needs = 1)
        )
    }

    private fun tierTwo(): List<Node> = listOf(
        // ── Chytání II: pevnější hod, trofeje, vypravěč ──
        n2("catch_ii_grip", Skill.CATCHING, "Kamenná dlaň", "Makromon z ballu uteče ještě méně často.", 2, "catch_master", Effect.CatchBonus(0.02), needs = 1),
        n2("catch_ii_xp", Skill.CATCHING, "Zkušený lovec IV", "XP za chytání.", 2, "catch_ii_grip", Effect.XpBonus(0.30), minLevel = 55, needs = 2),
        n2("catch_ii_loot", Skill.CATCHING, "Oko na trofeje", "Kořist z Makromonů padá častěji.", 3, "catch_ii_grip", Effect.DropRate(0.10), minLevel = 60, needs = 3),
        n2("catch_ii_share", Skill.CATCHING, "Vypravěč z cest", "Historky z lovu – XP všech ostatních dovedností.", 2, "catch_ii_xp", Effect.XpOthers(0.03), minLevel = 70, needs = 3),
        n2("catch_ii_xp2", Skill.CATCHING, "Zkušený lovec V", "XP za chytání.", 3, "catch_ii_xp", Effect.XpBonus(0.50), minLevel = 85),
        n2("catch_ii_loot2", Skill.CATCHING, "Lovec legend", "Kořist z Makromonů padá mnohem častěji.", 3, "catch_ii_loot", Effect.DropRate(0.15), minLevel = 80),
        n2("catch_ii_master", Skill.CATCHING, "Pán Makrosvěta", "Velmistr: kořist +50 %, útěk z ballu −10 % a XP +50 %.", 10, "catch_ii_loot2",
            Effect.Many(listOf(Effect.DropRate(0.50), Effect.CatchBonus(0.10), Effect.XpBonus(0.50))), maxRank = 1, minLevel = 100, needs = 1),

        // ── Výroba II: trojitá výroba, nástroje, velký učitel ──
        n2("craft_ii_multi", Skill.CRAFTING, "Dvě kovadliny", "Šance, že vyrobíš kus navíc.$MULTI_NOTE", 2, "craft_master", Effect.MultiChance(0.04), needs = 1),
        n2("craft_ii_xp", Skill.CRAFTING, "Zručné ruce IV", "XP za výrobu.", 2, "craft_ii_multi", Effect.XpBonus(0.30), minLevel = 55, needs = 2),
        n2("craft_ii_tools", Skill.CRAFTING, "Mistr nástrojů", "Efektivita krumpáče, sekery, síťky, česáku, prutu i lopatky.", 3, "craft_ii_multi", Effect.EfficiencyAll(0.05), minLevel = 60, needs = 3),
        n2("craft_ii_teach", Skill.CRAFTING, "Velký učitel", "XP všech ostatních dovedností.", 3, "craft_ii_tools", Effect.XpOthers(0.03), minLevel = 70, needs = 3),
        n2("craft_ii_xp2", Skill.CRAFTING, "Zručné ruce V", "XP za výrobu.", 3, "craft_ii_xp", Effect.XpBonus(0.50), minLevel = 85),
        n2("craft_ii_multi2", Skill.CRAFTING, "Neúnavná dílna", "Šance, že vyrobíš kus navíc.$MULTI_NOTE", 3, "craft_ii_multi", Effect.MultiChance(0.06), minLevel = 80),
        n2("craft_ii_master", Skill.CRAFTING, "Tvůrce legend", "Velmistr: kus navíc +10 %, efektivita všech nástrojů +25 % a XP ostatních +10 %.", 10, "craft_ii_multi2",
            Effect.Many(listOf(Effect.MultiChance(0.10), Effect.EfficiencyAll(0.25), Effect.XpOthers(0.10))), maxRank = 1, minLevel = 100, needs = 1),

        // ── Pěstování II: rosa z Hlubiny, plné koše, bylinkářka ──
        n2("harv_ii_growth", Skill.HARVESTING, "Rosa z Hlubiny", "Bobule rostou ještě rychleji.", 2, "harvest_master", Effect.FasterGrowth(0.02), needs = 1),
        n2("harv_ii_xp", Skill.HARVESTING, "Zelená ruka IV", "XP za sklizeň.", 2, "harv_ii_growth", Effect.XpBonus(0.30), minLevel = 55, needs = 2),
        n2("harv_ii_multi", Skill.HARVESTING, "Plné koše", "Šance na dvojitou sklizeň.$MULTI_NOTE", 3, "harv_ii_growth", Effect.MultiChance(0.04), minLevel = 60, needs = 3),
        n2("harv_ii_herb", Skill.HARVESTING, "Bylinkářka z Ozvěny", "Byliny do ballů i lektvarů – XP za výrobu.", 2, "harv_ii_multi", Effect.XpFor(Skill.CRAFTING, 0.05), minLevel = 70, needs = 3),
        n2("harv_ii_xp2", Skill.HARVESTING, "Zelená ruka V", "XP za sklizeň.", 3, "harv_ii_xp", Effect.XpBonus(0.50), minLevel = 85),
        n2("harv_ii_multi2", Skill.HARVESTING, "Úroda pro celé město", "Šance na dvojitou sklizeň.$MULTI_NOTE", 3, "harv_ii_multi", Effect.MultiChance(0.05), minLevel = 80),
        n2("harv_ii_master", Skill.HARVESTING, "Matka zahrad", "Velmistr: růst o 5 % rychleji, dvojitá sklizeň +15 % a XP +50 %.", 10, "harv_ii_multi2",
            Effect.Many(listOf(Effect.FasterGrowth(0.05), Effect.MultiChance(0.15), Effect.XpBonus(0.50))), maxRank = 1, minLevel = 100, needs = 1)
    ) +
        gathering2(Skill.MINING, "mine", "krumpáče", "těžbu",
            listOf("Žíla v hlubině", "Horník IV", "Drahokamový nos", "Šichta bez konce", "Kamenná moudrost", "Horník V", "Hrot z hvězdné rudy", "Pán hlubin")) +
        gathering2(Skill.LOGGING, "log", "sekery", "kácení",
            listOf("Ostří s runou", "Dřevorubec IV", "Řez přes letokruhy", "Les nespí", "Moudrost kořenů", "Dřevorubec V", "Sekera prastarých", "Pán hvozdu")) +
        gathering2(Skill.BUG_CATCHING, "net", "síťky", "chytání hmyzu",
            listOf("Síťka z pavučiny", "Entomolog IV", "Roj na zavolání", "Noční roj", "Šepot křídel", "Entomolog V", "Mlžná síť", "Pán roje")) +
        gathering2(Skill.ORCHARD, "orch", "česáku", "sadařství",
            listOf("Česák z jabloně", "Sadař IV", "Větve se lámou", "Sad za úplňku", "Moudrost štěpů", "Sadař V", "Česák prastarých", "Pán sadů")) +
        gathering2(Skill.HERBALISM, "herbal", "srpu", "bylinkářství",
            listOf("Srp z bažinného železa", "Bylinkář IV", "Dva trsy naráz", "Sběr za úplňku", "Herbář pro všechny", "Bylinkář V", "Srp z bludičkového svitu", "Pán bažin")) +
        gathering2(Skill.ROOTCRAFT, "rootc", "rýče", "kořenářství",
            listOf("List z hvězdné rudy", "Kořenář IV", "Dva kořeny naráz", "Noční směna u kmene", "Herbář Hlubiny", "Kořenář V", "Rýč z Srdečního dřeva", "Pán kořenů")) +
        gathering2(Skill.FISHING, "fishg", "prutu", "rybaření",
            listOf("Rákosový prut", "Rybář IV", "Dvě na háčku", "Noční tůně", "Vyprávění u ohně", "Rybář V", "Vlasec z měsíčního svitu", "Pán vod")) +
        listOf(
            // ── Archeologie II: lopatka prastarých, sluch pro dutiny, prokletá vrstva ──
            n2("arch_ii_eff", Skill.ARCHAEOLOGY, "Lopatka prastarých", "Efektivita lopatky.", 2, "arch_master", Effect.Efficiency(0.15), needs = 1),
            n2("arch_ii_xp", Skill.ARCHAEOLOGY, "Archeolog IV", "XP za archeologii.", 2, "arch_ii_eff", Effect.XpBonus(0.30), minLevel = 55, needs = 2),
            n2("arch_ii_nose", Skill.ARCHAEOLOGY, "Sluch pro dutiny", "Větší šance, že TIK odhalí nález.", 2, "arch_ii_eff", Effect.FindChance(0.04), minLevel = 58, needs = 1),
            n2("arch_ii_luck", Skill.ARCHAEOLOGY, "Prokletá vrstva", "Ještě častěji vzácné nálezy.", 3, "arch_ii_nose", Effect.RarityLuck(0.05), minLevel = 65, needs = 3),
            n2("arch_ii_hand", Skill.ARCHAEOLOGY, "Pírkový štětec", "Širší pásmo tempa štětce.", 2, "arch_ii_nose", Effect.BrushBand(0.03), minLevel = 60, needs = 2),
            n2("arch_ii_afk", Skill.ARCHAEOLOGY, "Výprava za obzor", "Když jsi pryč, kope se ještě déle.", 3, "arch_ii_eff", Effect.AfkHours(4), maxRank = 3, minLevel = 65, needs = 3),
            n2("arch_ii_xp2", Skill.ARCHAEOLOGY, "Archeolog V", "XP za archeologii.", 3, "arch_ii_xp", Effect.XpBonus(0.50), minLevel = 85),
            n2("arch_ii_eff2", Skill.ARCHAEOLOGY, "Hrana z hvězdného skla", "Efektivita lopatky.", 3, "arch_ii_eff", Effect.Efficiency(0.25), minLevel = 80),
            n2("arch_ii_master", Skill.ARCHAEOLOGY, "Strážce hrobky", "Velmistr: efektivita +100 %, šance na nález +20 %, vzácnost +15 % a XP +50 %.", 10, "arch_ii_eff2",
                Effect.Many(listOf(Effect.Efficiency(1.0), Effect.FindChance(0.20), Effect.RarityLuck(0.15), Effect.XpBonus(0.50))), maxRank = 1, minLevel = 100, needs = 1),

            // ── Vaření II (docs/adr/0145): dračí oheň, kuchařská kniha, hostinský ──
            n2("cook_ii_fire", Skill.COOKING, "Dračí oheň", "Recepty se objevují ještě rychleji.", 2, "cook_master", Effect.DiscoverSpeed(0.08), needs = 1),
            n2("cook_ii_xp", Skill.COOKING, "Šéfkuchař IV", "XP za vaření.", 2, "cook_ii_fire", Effect.XpBonus(0.30), minLevel = 55, needs = 2),
            n2("cook_ii_luck", Skill.COOKING, "Kuchařská kniha", "Při objevování častěji padne vzácnější recept.", 3, "cook_ii_fire", Effect.RecipeLuck(0.08), minLevel = 60, needs = 3),
            n2("cook_ii_afk", Skill.COOKING, "Hrnec přes noc", "Když jsi pryč, stanice vaří ještě déle.", 3, "cook_ii_fire", Effect.AfkHours(4), maxRank = 3, minLevel = 65, needs = 1),
            n2("cook_ii_share", Skill.COOKING, "Hostinský", "Kdo dobře jí, dobře pracuje – XP všech ostatních dovedností.", 2, "cook_ii_xp", Effect.XpOthers(0.03), minLevel = 70, needs = 3),
            n2("cook_ii_xp2", Skill.COOKING, "Šéfkuchař V", "XP za vaření.", 3, "cook_ii_xp", Effect.XpBonus(0.50), minLevel = 85),
            n2("cook_ii_speed", Skill.COOKING, "Sedm pánví", "Porce se vaří rychleji.", 3, "cook_ii_fire", Effect.CookSpeed(0.12), minLevel = 80),
            n2("cook_ii_master", Skill.COOKING, "Královský kuchař", "Velmistr: objevování a vaření +50 % rychleji, vzácné recepty +15 % a XP +50 %.", 10, "cook_ii_speed",
                Effect.Many(listOf(Effect.DiscoverSpeed(0.50), Effect.CookSpeed(0.50), Effect.RecipeLuck(0.15), Effect.XpBonus(0.50))), maxRank = 1, minLevel = 100, needs = 1)
        )

    fun node(id: String): Node? = NODES.firstOrNull { it.id == id }
    /** Strom dovednosti daného stupně (výchozí: první strom do Lv 50). */
    fun of(skill: Skill, tier: Int = 1): List<Node> = NODES.filter { it.skill == skill && it.tier == tier }
    /** Oba stromy dovednosti (přeučení, načítání). */
    fun all(skill: Skill): List<Node> = NODES.filter { it.skill == skill }

    /** Mince za přeučení stromu jedné dovednosti (vrátí body, kromě týmu, záhonů a vybavení). */
    const val RESET_COINS = 200

    /** Efekt uzlu na dané úrovni jako text („+15 % XP“), pro kartu uzlu. */
    fun effectText(e: Effect, rank: Int, own: Skill): String {
        fun pct(v: Double) = "${Math.round(v * rank * 100)} %"
        return when (e) {
            is Effect.TeamSlot -> "+1 místo v týmu"
            is Effect.MorePlots -> "+2 záhony"
            is Effect.BasicEquipment -> "výroba dobrodruhova setu"
            is Effect.XpBonus -> "+${pct(e.add)} XP ${own.label}"
            is Effect.XpFor -> "+${pct(e.add)} XP ${e.skill.label}"
            is Effect.XpOthers -> "+${pct(e.add)} XP ostatních dovedností"
            is Effect.FasterGrowth -> "růst o ${pct(e.by)} rychleji"
            is Effect.Efficiency -> "+${pct(e.add)} efektivita"
            is Effect.EfficiencyAll -> "+${pct(e.add)} efektivita všech nástrojů"
            is Effect.AfkHours -> "+${e.hours * rank} h AFK"
            is Effect.MultiChance -> "+${pct(e.add)} dvojitý kus"
            is Effect.DropRate -> "+${pct(e.add)} kořist"
            is Effect.CatchBonus -> "−${pct(e.add)} útěk z ballu"
            is Effect.FindChance -> "+${pct(e.add)} šance na nález"
            is Effect.RarityLuck -> "+${pct(e.add)} štěstí na vzácnost"
            is Effect.BrushBand -> "+${pct(e.add)} tolerance štětce"
            is Effect.FindSlot -> "+$rank místo pro nález"
            is Effect.ExtraProbe -> "+$rank pokus sondou"
            is Effect.Outline -> "obrys nálezu pod pískem"
            is Effect.CookSpeed -> "vaření o ${pct(e.add)} rychleji"
            is Effect.DiscoverSpeed -> "objevování o ${pct(e.add)} rychleji"
            is Effect.SpiceFind -> "+${pct(e.add)} šance na koření"
            is Effect.RecipeLuck -> "+${pct(e.add)} štěstí na vzácné recepty"
            is Effect.Many -> e.list.joinToString(", ") { effectText(it, rank, own) }
        }
    }
}

/** Stav dovedností hráče (XP a odemčené uzly) + všechno, co se z něj počítá. */
data class SkillState(
    val xp: Map<Skill, Long> = emptyMap(),
    /** Úroveň uzlů stromu (id → 1..maxRank); chybějící = 0 (docs/adr/0059). */
    val ranks: Map<String, Int> = emptyMap(),
    /** Nasazené vybavení – jeho bonusy se přičítají (docs/adr/0039). */
    val gear: Set<Gear> = emptySet(),
    /** Vykopané nálezy z Archeologie a jejich kvalita – jejich bonusy se přičítají (docs/adr/0123). */
    val finds: Map<Artifact, Quality> = emptyMap(),
    /** Koupené bedny na nálezy u Sarie (0–3), každá +1 místo pro čekající nález. */
    val crates: Int = 0,
    /** Bonusy z uvařených jídel podle ranku (docs/adr/0145). */
    val cook: cz.uhk.macroflow.pokemon.cooking.Cooking.Bonuses = cz.uhk.macroflow.pokemon.cooking.Cooking.Bonuses()
) {
    fun totalXp(skill: Skill): Long = xp[skill] ?: 0L
    fun level(skill: Skill): Int = SkillMath.levelOf(totalXp(skill))
    fun progress(skill: Skill): SkillMath.Progress = SkillMath.progress(totalXp(skill))

    fun rank(id: String): Int = (ranks[id] ?: 0).coerceAtLeast(0)
    /** Uzly s aspoň jednou úrovní. */
    val unlocked: Set<String> get() = ranks.filterValues { it > 0 }.keys

    fun spentPoints(skill: Skill, tier: Int = 1): Int = SkillTree.of(skill, tier).sumOf { it.cost * rank(it.id).coerceAtMost(it.maxRank) }
    /** Volné body stromu [tier] (nikdy záporné – u starých uložených her mohly být uzly levnější). */
    fun availablePoints(skill: Skill, tier: Int = 1): Int =
        (SkillMath.pointsEarned(level(skill), tier) - spentPoints(skill, tier)).coerceAtLeast(0)
    /** Volné body obou stromů – pro štítky na záložkách. */
    fun freePoints(skill: Skill): Int = availablePoints(skill, 1) + availablePoints(skill, 2)

    /**
     * MAXED = všechny úrovně; AVAILABLE = jde přidat úroveň; NO_POINTS = chybí body;
     * LOW_LEVEL = dovednost má nízký level; LOCKED = předchozí uzel nemá potřebnou úroveň.
     */
    enum class NodeStatus { MAXED, AVAILABLE, NO_POINTS, LOW_LEVEL, LOCKED }

    /** Potřebná úroveň předchozího uzlu (výchozí: jeho maximum). */
    fun needed(node: SkillTree.Node): Int = node.needs ?: node.requires?.let { SkillTree.node(it)?.maxRank } ?: 0

    fun status(node: SkillTree.Node): NodeStatus = when {
        rank(node.id) >= node.maxRank -> NodeStatus.MAXED
        node.requires != null && rank(node.requires) < needed(node) -> NodeStatus.LOCKED
        level(node.skill) < node.minLevel -> NodeStatus.LOW_LEVEL
        availablePoints(node.skill, node.tier) < node.cost -> NodeStatus.NO_POINTS
        else -> NodeStatus.AVAILABLE
    }

    fun canUnlock(node: SkillTree.Node) = status(node) == NodeStatus.AVAILABLE

    /** Všechny efekty s úrovní (vrcholné uzly rozbalené). */
    private val active: List<Triple<SkillTree.Node, SkillTree.Effect, Int>> by lazy {
        fun flat(e: SkillTree.Effect): List<SkillTree.Effect> = if (e is SkillTree.Effect.Many) e.list.flatMap { flat(it) } else listOf(e)
        SkillTree.NODES.mapNotNull { n -> rank(n.id).coerceAtMost(n.maxRank).takeIf { it > 0 }?.let { r -> n to r } }
            .flatMap { (n, r) -> flat(n.effect).map { Triple(n, it, r) } }
    }

    private inline fun <reified E : SkillTree.Effect> sum(filter: (SkillTree.Node, E) -> Boolean = { _, _ -> true }, value: (E) -> Double): Double =
        active.sumOf { (n, e, r) -> if (e is E && filter(n, e)) value(e) * r else 0.0 }

    /** Počet míst v týmu: 1 + odemčená místa, nejvýš 6. */
    val teamSlots: Int get() = (1 + active.count { it.second is SkillTree.Effect.TeamSlot }).coerceAtMost(6)

    val plotsOpen: Int get() = if (active.any { it.second is SkillTree.Effect.MorePlots }) 4 else 2

    val basicEquipment: Boolean get() = active.any { it.second is SkillTree.Effect.BasicEquipment }

    /** Zrychlení růstu bobulí ze stromu, nejvýš 85 % (75 % z prvního stromu + Strom II). */
    val growthSpeedup: Double get() = sum<SkillTree.Effect.FasterGrowth> { it.by }.coerceAtMost(0.85)

    /** XP bonusy dané dovednosti ze stromu: vlastní uzly + synergie odjinud + Učitel (ostatní dovednosti). */
    fun treeXp(skill: Skill): Double =
        sum<SkillTree.Effect.XpBonus>({ n, _ -> n.skill == skill }) { it.add } +
            sum<SkillTree.Effect.XpFor>({ _, e -> e.skill == skill }) { it.add } +
            sum<SkillTree.Effect.XpOthers>({ n, _ -> n.skill != skill }) { it.add }

    /** Aditivní XP bonusy dané dovednosti (ze stromu a z nasazeného vybavení). */
    fun xpAdditive(skill: Skill): List<Double> =
        listOf(treeXp(skill)).filter { it > 0 } +
            gear.mapNotNull { it.xpBonus[skill] } +
            GearSet.complete(gear).mapNotNull { it.xp[skill] } +          // bonus celé sady (docs/adr/0053)
            listOf(artXp(skill)).filter { it > 0 } +                       // nálezy z Archeologie (docs/adr/0123)
            listOf(cook.of(CB.XP, skill) + cook.of(CB.XP_ALL)).filter { it > 0 }   // jídla z hostince (docs/adr/0145)

    // ── Nálezy z Archeologie (docs/adr/0123) ──
    fun artXp(skill: Skill): Double =
        Archaeology.sum<ArtBonus.Xp>(finds) { if (it.skill == skill) it.add else 0.0 } + Archaeology.sum<ArtBonus.XpAll>(finds) { it.add }
    private fun artEff(skill: Skill): Double =
        Archaeology.sum<ArtBonus.Eff>(finds) { if (it.skill == skill) it.add else 0.0 } +
            (if (skill in GATHERING) Archaeology.sum<ArtBonus.EffAll>(finds) { it.add } else 0.0)
    private fun artMulti(skill: Skill): Double = Archaeology.sum<ArtBonus.Multi>(finds) { if (it.skill == skill) it.add else 0.0 }
    private fun artAfk(skill: Skill): Int =
        (Archaeology.sum<ArtBonus.Afk>(finds) { if (it.skill == skill) it.hours.toDouble() else 0.0 } +
            (if (skill in GATHERING) Archaeology.sum<ArtBonus.AfkAll>(finds) { it.hours.toDouble() } else 0.0)).toInt()

    /** Šance na nález při TIKu: strom + nálezy. */
    val findBonus: Double get() = sum<SkillTree.Effect.FindChance> { it.add } + Archaeology.sum<ArtBonus.Find>(finds) { it.add }
    /** Štěstí na vzácnost: strom + nálezy. */
    val rarityLuck: Double get() = sum<SkillTree.Effect.RarityLuck> { it.add } + Archaeology.sum<ArtBonus.Luck>(finds) { it.add }
    /** Rozšíření pásma štětce: strom + nálezy. */
    val brushBand: Double get() = sum<SkillTree.Effect.BrushBand> { it.add } + Archaeology.sum<ArtBonus.Band>(finds) { it.add }
    /** Kolik nálezů může čekat na vykopání. */
    val findSlots: Int get() = Archaeology.slots(finds, sum<SkillTree.Effect.FindSlot> { 1.0 }.toInt() + crates)
    /** Pokusy sondou při prospektorování. */
    val probes: Int get() = Archaeology.BASE_PROBES + sum<SkillTree.Effect.ExtraProbe> { 1.0 }.toInt()
    /** Obrys nálezu pod hlínou při vykopávce. */
    val outline: Boolean get() = active.any { it.second is SkillTree.Effect.Outline }

    // ── Vaření (docs/adr/0145) ──
    /** Zrychlení vaření porcí ze stromu. */
    val cookSpeed: Double get() = sum<SkillTree.Effect.CookSpeed> { it.add } + cook.of(CB.COOK_SPEED)
    /** Zrychlení objevování receptů ze stromu. */
    val discoverSpeed: Double get() = sum<SkillTree.Effect.DiscoverSpeed> { it.add } + cook.of(CB.DISCOVER_SPEED)
    /** O kolik častěji padá koření při sběru. */
    val spiceFind: Double get() = sum<SkillTree.Effect.SpiceFind> { it.add } + cook.of(CB.SPICE_FIND)
    /** Štěstí na vzácnější recepty. */
    val recipeLuck: Double get() = sum<SkillTree.Effect.RecipeLuck> { it.add } + cook.of(CB.RECIPE_LUCK)

    /** Násobitel šance na kořist z Makromonů: vybavení + strom Chytání. */
    val dropRate: Double get() = 1.0 + gear.sumOf { it.dropRate } + sum<SkillTree.Effect.DropRate> { it.add } + Archaeology.sum<ArtBonus.Drop>(finds) { it.add } +
        cook.of(CB.DROPS)

    /** Snížení šance na útěk z ballu: pasivní bonus Chytání + vybavení + strom, nejvýš 90 %. */
    val catchReduction: Double get() =
        (passive(Skill.CATCHING) + gear.sumOf { it.catchBonus } + sum<SkillTree.Effect.CatchBonus> { it.add } +
            Archaeology.sum<ArtBonus.Catch>(finds) { it.add }).coerceAtMost(0.9)

    /** Bonus vybavení k šanci na dvojitý kus (Makromonova sekera / krumpáč). */
    fun gearMulti(skill: Skill): Double = gear.sumOf { it.multiBonus[skill] ?: 0.0 } +
        GearSet.complete(gear).sumOf { it.multi[skill] ?: 0.0 } + artMulti(skill)

    /** Plochý bonus k efektivitě z vybavení (pantofle +50). */
    fun gearEfficiency(skill: Skill): Int = gear.sumOf { it.efficiencyBonus[skill] ?: 0 }

    /** Bonus efektivity nástroje ze stromu (0,2 = +20 %): vlastní uzly + Nástrojář z Výroby. */
    fun efficiencyBonus(skill: Skill): Double =
        sum<SkillTree.Effect.Efficiency>({ n, _ -> n.skill == skill }) { it.add } +
            (if (skill in GATHERING) sum<SkillTree.Effect.EfficiencyAll> { it.add } + cook.of(CB.EFF_ALL) else 0.0) + artEff(skill) + cook.of(CB.EFF, skill)

    /** Kolik hodin AFK se nejvýš započítá (základ 12 h + strom). */
    fun afkCapHours(skill: Skill): Int = maxOf(baseAfkCap(skill), if (Ability.GOLDEN_CATCH in abilities(skill)) 24 * 14 else 0)

    /** Schopnosti nasazených legendárních nástrojů pro dovednost (Archeologie může mít lopatku i štětec zároveň). */
    fun abilities(skill: Skill): Set<Ability> = gear.mapNotNull { g -> g.ability?.takeIf { it.skill == skill } }.toSet()

    private fun baseAfkCap(skill: Skill): Int = 12 + sum<SkillTree.Effect.AfkHours>({ n, _ -> n.skill == skill }) { it.hours.toDouble() }.toInt() +
        gear.sumOf { it.afkHours[skill] ?: 0 } + GearSet.complete(gear).sumOf { it.afkHours[skill] ?: 0 } + artAfk(skill) +
        cook.hours(CB.AFK, skill) + (if (skill in GATHERING) cook.hours(CB.AFK_ALL) else 0)

    /** Šance na dvojitý kus ze stromu (Plná síťka, Dvojitá výroba, Bohatá úroda…). */
    fun treeMulti(skill: Skill): Double = sum<SkillTree.Effect.MultiChance>({ n, _ -> n.skill == skill }) { it.add }

    /** Celková šance na dvojitý kus (těžba, kácení, hmyz, výroba, sklizeň): pasivní bonus + vybavení + strom. */
    fun multiChance(skill: Skill): Double = passive(skill) + gearMulti(skill) + treeMulti(skill) + cook.of(CB.MULTI, skill)

    fun xpMultiplier(skill: Skill): Double = SkillMath.xpMultiplier(xpAdditive(skill))

    /** Zisk XP pro dovednost podle vzorce se všemi bonusy. */
    fun gain(skill: Skill, base: Double, multipliers: List<Double> = emptyList()): Int =
        SkillMath.gain(base, xpAdditive(skill), multipliers)

    /** Pasivní bonus dovednosti za level (šance na útěk ↓ / multicraft / multiharvest). */
    fun passive(skill: Skill): Double = SkillMath.passiveBonus(level(skill))

    fun withXp(skill: Skill, add: Int): SkillState = copy(xp = xp + (skill to totalXp(skill) + add.coerceAtLeast(0)))
    /** O jednu úroveň výš (bez kontroly bodů – tu dělá [canUnlock]). */
    fun withNode(id: String): SkillState = copy(ranks = ranks + (id to rank(id) + 1))

    private companion object {
        val GATHERING = setOf(Skill.MINING, Skill.LOGGING, Skill.BUG_CATCHING, Skill.ORCHARD, Skill.FISHING, Skill.ARCHAEOLOGY, Skill.HERBALISM, Skill.ROOTCRAFT)
    }
}
