package cz.uhk.macroflow.pokemon.skills

import android.content.Context
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.FirebaseRepository
import cz.uhk.macroflow.pokemon.UserItemEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Úložiště dovedností, surovin, záhonů a týmu (docs/adr/0034). Vše kromě týmu leží v tabulce
 * user_items (stejně jako Makrobally), takže se to samo zálohuje do Firebase:
 * `skill_xp_<dovednost>` = celkové XP, `skill_node_<uzel>` = úroveň uzlu (docs/adr/0059), suroviny pod svým ID,
 * `garden_<i>` = zakódovaný záhon. Volat mimo hlavní vlákno.
 */
object SkillStore {

    /** ID předmětů, které nejsou vidět v inventáři (interní stav). */
    fun isInternal(itemId: String) = listOf("skill_", "garden_", "equip_", "gather_", "starter_", "stat_", "award_", "story_", "quest_afk_", "forge_", "arch_", "alch_", "cook_", "hat_").any { itemId.startsWith(it) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun dao(ctx: Context) = AppDatabase.getDatabase(ctx).userItemDao()

    private fun upload(ctx: Context, itemId: String) {
        if (!FirebaseRepository.isLoggedIn) return
        val item = dao(ctx).getItem(itemId) ?: UserItemEntity(itemId, 0)
        scope.launch { runCatching { FirebaseRepository.uploadUserItem(item) } }
    }

    fun count(ctx: Context, itemId: String): Int = dao(ctx).getItemCount(itemId) ?: 0

    fun counts(ctx: Context): Map<String, Int> = dao(ctx).getAllItems().associate { it.itemId to it.quantity }

    fun add(ctx: Context, itemId: String, amount: Int) {
        if (amount == 0) return
        dao(ctx).addItem(itemId, amount)
        upload(ctx, itemId)
    }

    fun consume(ctx: Context, itemId: String, amount: Int): Boolean {
        val ok = dao(ctx).consumeItem(itemId, amount)
        if (ok) upload(ctx, itemId)
        return ok
    }

    fun set(ctx: Context, itemId: String, value: Int) {
        dao(ctx).insertOrUpdateItem(UserItemEntity(itemId, value))
        upload(ctx, itemId)
    }

    // ── Dovednosti ──

    fun state(ctx: Context): SkillState {
        val all = counts(ctx)
        return SkillState(
            xp = Skill.entries.associateWith { (all[it.xpItemId] ?: 0).toLong() },
            ranks = SkillTree.NODES.mapNotNull { n -> (all[n.itemId] ?: 0).takeIf { it > 0 }?.let { n.id to it } }.toMap(),
            gear = GearSlot.entries.mapNotNull { Gear.fromCode(all[it.itemId] ?: 0) }.toSet(),
            finds = ArchStore.finds(all),
            crates = (all[ArchStore.CRATES] ?: 0).coerceIn(0, Archaeology.CRATE_COSTS.size),
            cook = cz.uhk.macroflow.pokemon.cooking.Cooking.bonuses(
                cz.uhk.macroflow.pokemon.cooking.Dish.entries.associateWith { all[cz.uhk.macroflow.pokemon.cooking.CookStore.rankId(it)] ?: 0 })
        )
    }

    data class XpResult(val skill: Skill, val gained: Int, val oldLevel: Int, val newLevel: Int, val state: SkillState) {
        val leveledUp: Boolean get() = newLevel > oldLevel
        /** Kolik dovednostních bodů přibylo (od Lv 51 mistrovské body do Stromu II, docs/adr/0133). */
        val newPoints: Int get() = SkillMath.allPointsEarned(newLevel) - SkillMath.allPointsEarned(oldLevel)
        /** Přibyl bod do Stromu II (ne do prvního stromu). */
        val masteryPoint: Boolean get() = SkillMath.masteryPointsEarned(newLevel) > SkillMath.masteryPointsEarned(oldLevel)
    }

    fun addXp(ctx: Context, skill: Skill, amount: Int): XpResult {
        val before = state(ctx)
        val old = before.level(skill)
        val total = (before.totalXp(skill) + amount.coerceAtLeast(0)).coerceAtMost(Int.MAX_VALUE.toLong())
        set(ctx, skill.xpItemId, total.toInt())
        val after = before.copy(xp = before.xp + (skill to total))
        return XpResult(skill, amount, old, after.level(skill), after)
    }

    /** Přidá uzlu stromu jednu úroveň, pokud na ni jsou body (docs/adr/0059). */
    fun unlock(ctx: Context, nodeId: String): Boolean {
        val node = SkillTree.node(nodeId) ?: return false
        val st = state(ctx)
        if (!st.canUnlock(node)) return false
        set(ctx, node.itemId, st.rank(node.id) + 1)
        return true
    }

    sealed class ResetResult {
        object Done : ResetResult()
        object NothingToReset : ResetResult()
        data class NoCoins(val have: Int) : ResetResult()
    }

    /**
     * Přeučení stromu jedné dovednosti za [SkillTree.RESET_COINS] mincí: vrátí body ze všech uzlů
     * kromě týmu, záhonů a vybavení (to by rozbilo tým nebo zasazené záhony).
     */
    fun reset(ctx: Context, skill: Skill): ResetResult {
        val st = state(ctx)
        val nodes = SkillTree.all(skill).filter { !it.keepOnReset && st.rank(it.id) > 0 }
        if (nodes.isEmpty()) return ResetResult.NothingToReset
        val coins = AppDatabase.getDatabase(ctx).coinDao()
        if (!coins.spendCoins(SkillTree.RESET_COINS)) return ResetResult.NoCoins(coins.getBalance()?.balance ?: 0)
        if (FirebaseRepository.isLoggedIn) coins.getBalance()?.let { b -> scope.launch { runCatching { FirebaseRepository.uploadCoins(b) } } }
        nodes.forEach { set(ctx, it.itemId, 0) }
        return ResetResult.Done
    }

    // ── Záhony ──

    fun plots(ctx: Context): List<Garden.Plot> = (0 until Garden.PLOTS).map { Garden.decode(count(ctx, Garden.itemId(it))) }

    fun plant(ctx: Context, index: Int, berry: Berry, nowEpochSec: Long): Boolean {
        if (!consume(ctx, berry.seedItemId, 1)) return false
        set(ctx, Garden.itemId(index), Garden.encode(berry, nowEpochSec))
        set(ctx, Garden.waterItemId(index), Garden.encodeTime(nowEpochSec))
        return true
    }

    /** Časy posledního zalití záhonů (s, 0 = nikdy). */
    fun waterTimes(ctx: Context): List<Long> = (0 until Garden.PLOTS).map { Garden.decodeTime(count(ctx, Garden.waterItemId(it))) }

    /** Zalití záhonu (docs/adr/0054): vrátí, o kolik sekund se růst zrychlil, nebo null, když zalít nejde. */
    fun water(ctx: Context, index: Int, nowEpochSec: Long): Long? {
        val st = state(ctx)
        val plot = Garden.decode(count(ctx, Garden.itemId(index)))
        val berry = plot.berry ?: return null
        val last = Garden.decodeTime(count(ctx, Garden.waterItemId(index)))
        if (!Garden.canWater(plot, last, nowEpochSec, st.growthSpeedup)) return null
        val w = Garden.watered(plot, st.growthSpeedup)
        set(ctx, Garden.itemId(index), Garden.encode(berry, w.plantedAt))
        set(ctx, Garden.waterItemId(index), Garden.encodeTime(nowEpochSec))
        return plot.plantedAt - w.plantedAt
    }

    /** Sklizeň: vrátí počet bobulí (1–2) a výsledek XP, nebo null, když ještě neroste nic hotového. */
    fun harvest(ctx: Context, index: Int, nowEpochSec: Long): Pair<Int, XpResult>? {
        val st = state(ctx)
        val plot = Garden.decode(count(ctx, Garden.itemId(index)))
        val berry = plot.berry ?: return null
        if (!Garden.isReady(plot, nowEpochSec, st.growthSpeedup)) return null
        set(ctx, Garden.itemId(index), 0)
        val n = SkillMath.rollDouble(st.multiChance(Skill.HARVESTING))
        add(ctx, berry.berryItemId, n)
        add(ctx, AwardStore.HARVESTED, n)
        if (berry == Berry.BLACK) add(ctx, AwardStore.HARVESTED_BLACK, n)
        val xp = addXp(ctx, Skill.HARVESTING, st.gain(Skill.HARVESTING, berry.harvestXp.toDouble()))
        lastHarvestSpice = rollSpice(ctx, Skill.HARVESTING, n, st)
        return n to xp
    }

    /** Koření, které padlo při poslední sklizni (docs/adr/0145) – čte ho toast po sklizni. */
    @Volatile var lastHarvestSpice: Map<cz.uhk.macroflow.pokemon.cooking.Spice, Int> = emptyMap()
        private set

    /** Hráč už hostinec zná: vešel do něj, mluvil s Mazánkem nebo má objevený recept (i z doby před příznakem návštěvy). */
    private fun tavernKnown(ctx: Context): Boolean {
        val T = cz.uhk.macroflow.pokemon.cave.Tavern
        val SF = cz.uhk.macroflow.pokemon.story.StoryFlags
        return SF.isSet(ctx, T.VISITED_KEY) || SF.isSet(ctx, T.MET_KEY) ||
            cz.uhk.macroflow.pokemon.cooking.Dish.entries.any { count(ctx, cz.uhk.macroflow.pokemon.cooking.CookStore.rankId(it)) > 0 }
    }

    /** Hod na koření za [pieces] kusů z dovednosti [skill] (její skupina; vzácné až od levelu Vaření); padlé rovnou přičte. */
    fun rollSpice(ctx: Context, skill: Skill, pieces: Int, st: SkillState = state(ctx), secPerPiece: Long = 0): Map<cz.uhk.macroflow.pokemon.cooking.Spice, Int> {
        if (pieces <= 0) return emptyMap()
        // dokud hráč neobjeví hostinec v Ozvěně, koření nepadá (ať ho nezahltí od začátku)
        if (!tavernKnown(ctx)) return emptyMap()
        val rareOk = st.level(Skill.COOKING) >= cz.uhk.macroflow.pokemon.cooking.Cooking.RARE_LEVEL
        val out = mutableMapOf<cz.uhk.macroflow.pokemon.cooking.Spice, Int>()
        for (sp in cz.uhk.macroflow.pokemon.cooking.Spice.forSkill(skill)) {
            if (sp.rare && !rareOk) continue
            val n = cz.uhk.macroflow.pokemon.cooking.Cooking.rollSpices(sp, pieces, st.spiceFind, secPerPiece = secPerPiece)
            if (n <= 0) continue
            add(ctx, sp.itemId, n)
            add(ctx, AwardStore.gatheredId(sp.itemId), n)
            out[sp] = n
        }
        return out
    }

    // ── Výroba ──

    /** Vyrobí [times]× daný ball. Vrací (vyrobeno kusů, XP) nebo null, když chybí suroviny. */
    fun craft(ctx: Context, ball: cz.uhk.macroflow.pokemon.balls.Makroball, times: Int): Pair<Int, XpResult>? {
        val owned = counts(ctx)
        val n = minOf(times, Crafting.maxCraftable(ball, owned))
        if (n <= 0) return null
        val st = state(ctx)
        Crafting.recipe(ball).forEach { (id, per) -> consume(ctx, id, per * n) }
        val made = (1..n).sumOf { Crafting.roll(st.multiChance(Skill.CRAFTING)) }
        add(ctx, ball.id, made)
        add(ctx, AwardStore.CRAFTED, made)
        val xp = addXp(ctx, Skill.CRAFTING, st.gain(Skill.CRAFTING, Crafting.baseXp(ball).toDouble() * n))
        return made to xp
    }

    /**
     * Vyrobí kus vybavení (docs/adr/0039): jen s uzlem „Základní vybavení“, jen když ho ještě
     * nemáš a stačí suroviny. Do prázdného slotu se rovnou nasadí. Null = nejde.
     */
    fun craftGear(ctx: Context, g: Gear): XpResult? {
        val recipe = GearCrafting.recipe(g) ?: return null
        val st = state(ctx)
        if (!st.basicEquipment || count(ctx, g.id) > 0) return null
        val owned = counts(ctx)
        if (!GearCrafting.canCraft(g, owned)) return null
        recipe.forEach { (id, n) -> consume(ctx, id, n) }
        add(ctx, g.id, 1)
        // do prázdného slotu rovnou nasadit (prsten do prvního volného); silnější nástroj vymění slabší
        val slot = when {
            g.slot == GearSlot.RING_1 -> listOf(GearSlot.RING_1, GearSlot.RING_2).firstOrNull { equipped(ctx, it) == null }
            g.power > 0 -> g.slot.takeIf { (equipped(ctx, it)?.power ?: 0) < g.power }
            else -> g.slot.takeIf { equipped(ctx, it) == null }
        }
        slot?.let { set(ctx, it.itemId, g.code) }
        return addXp(ctx, Skill.CRAFTING, st.gain(Skill.CRAFTING, GearCrafting.xp(g).toDouble()))
    }

    // ── Vybavení (docs/adr/0035) ──

    fun equipped(ctx: Context, slot: GearSlot): Gear? = Gear.fromCode(count(ctx, slot.itemId))

    fun equippedAll(ctx: Context): Map<GearSlot, Gear> {
        val all = counts(ctx)
        return GearSlot.entries.mapNotNull { sl -> Gear.fromCode(all[sl.itemId] ?: 0)?.let { sl to it } }.toMap()
    }

    /** Nasadí předmět (musí ho mít), null = sundat. */
    fun equip(ctx: Context, slot: GearSlot, gear: Gear?): Boolean {
        if (gear != null && count(ctx, gear.id) <= 0) return false
        set(ctx, slot.itemId, gear?.code ?: 0)
        return true
    }

    /**
     * Připíše předmět, jen když ho hráč ještě nemá (odměny za questy, docs/adr/0043).
     * Vybavení se nasadí do prázdného slotu. True = přibyl.
     */
    fun grantItemOnce(ctx: Context, itemId: String): Boolean {
        if (count(ctx, itemId) > 0) return false
        add(ctx, itemId, 1)
        Gear.from(itemId)?.let { g -> if (equipped(ctx, g.slot) == null) set(ctx, g.slot.itemId, g.code) }
        return true
    }

    /** Startovní sekera a krumpáč (dřív automaticky, teď odměna za quest) – dají se jen jednou a hned nasadí. */
    fun ensureStarterTools(ctx: Context): Boolean {
        if (count(ctx, "starter_tools") > 0) return false
        add(ctx, Gear.OLD_AXE.id, 1); add(ctx, Gear.OLD_PICKAXE.id, 1)
        if (equipped(ctx, GearSlot.AXE) == null) set(ctx, GearSlot.AXE.itemId, Gear.OLD_AXE.code)
        if (equipped(ctx, GearSlot.PICKAXE) == null) set(ctx, GearSlot.PICKAXE.itemId, Gear.OLD_PICKAXE.code)
        set(ctx, "starter_tools", 1)
        return true
    }

    // ── Těžba a kácení (AFK) ──

    /** Efektivita pro místo: nasazený nástroj + level + strom. 0 = chybí nástroj. */
    fun efficiency(ctx: Context, spot: GatherSpot, st: SkillState = state(ctx)): Int =
        Gathering.efficiency(equipped(ctx, spot.toolSlot)?.power ?: 0, st.level(spot.skill), st.efficiencyBonus(spot.skill), st.gearEfficiency(spot.skill))

    fun activity(ctx: Context): Gathering.Activity? =
        Gathering.decode(count(ctx, Gathering.SPOT_ITEM), count(ctx, Gathering.SINCE_ITEM))

    fun startActivity(ctx: Context, spot: GatherSpot, nowSec: Long) {
        set(ctx, Gathering.SPOT_ITEM, spot.code)
        set(ctx, Gathering.SINCE_ITEM, Gathering.encodeSince(nowSec))
    }

    fun stopActivity(ctx: Context) { set(ctx, Gathering.SPOT_ITEM, 0) }

    /**
     * Debug (vývojářské nástroje, docs/adr/0124): posune všechny AFK hodiny o [sec] zpět – probíhající činnost, záhony
     * i zalití – jako by hráč tolik času nebyl ve hře. Nic se nepřičte přímo: kusy, XP i nálezy pak vybere běžný výběr
     * se svými hody a stropem AFK. Volat mimo hlavní vlákno. Vrací, zda běžela činnost.
     */
    fun debugSkip(ctx: Context, sec: Long): Boolean {
        val running = activity(ctx)?.also { set(ctx, Gathering.SINCE_ITEM, Gathering.encodeSince(it.since - sec)) } != null
        plots(ctx).forEachIndexed { i, p -> p.berry?.let { set(ctx, Garden.itemId(i), Garden.encode(it, p.plantedAt - sec)) } }
        waterTimes(ctx).forEachIndexed { i, t -> if (t > 0) set(ctx, Garden.waterItemId(i), Garden.encodeTime(t - sec)) }
        return running
    }

    data class GatherResult(val spot: GatherSpot, val claim: Gathering.Claim, val xp: XpResult?,
                            /** Co přesně padlo (u rybaření víc druhů ryb). */
                            val got: Map<Resource, Int> = emptyMap(),
                            /** Nové nálezy čekající na vykopání (Archeologie, docs/adr/0123). */
                            val finds: List<Artifact> = emptyList(),
                            /** Koření pro Vaření, které při tom padlo (docs/adr/0145). */
                            val spices: Map<cz.uhk.macroflow.pokemon.cooking.Spice, Int> = emptyMap(),
                            /** Klobouk, který při tom padl (rybářský / pirátský, docs/adr/0179). */
                            val hat: cz.uhk.macroflow.pokemon.cosmetic.Hat? = null) {
        val gotText: String get() = Gathering.gotText(got.ifEmpty { mapOf(spot.resource to claim.amount) }) +
            spices.entries.joinToString("") { (s, n) -> ", ${n}× ${s.label}" } + (hat?.let { " a 🎩 ${it.label}!" } ?: "")
    }

    /**
     * Vybere hotové kusy probíhající činnosti (suroviny + XP) a posune začátek počítání.
     * Null = žádná činnost; bez nástroje nebo pod potřebnou efektivitou se nic nepřičte.
     */
    fun claimActivity(ctx: Context, nowSec: Long): GatherResult? {
        val a = activity(ctx) ?: return null
        val st = state(ctx)
        val sec = Gathering.secondsPerUnit(a.spot, efficiency(ctx, a.spot, st))
            ?: return GatherResult(a.spot, Gathering.Claim(0, 0, nowSec, 0, false), null).also {
                set(ctx, Gathering.SINCE_ITEM, Gathering.encodeSince(nowSec))
            }
        val c = Gathering.claim(a, nowSec, sec, st.multiChance(a.spot.skill), st.afkCapHours(a.spot.skill))
        set(ctx, Gathering.SINCE_ITEM, Gathering.encodeSince(c.newSince))
        // odpracovaný čas (docs/adr/0050) – jen spotřebované kusy, zbytek se započte příště
        if (c.units > 0) add(ctx, Gathering.workedId(a.spot.skill), (c.units * sec).toInt())
        if (c.units == 0) return GatherResult(a.spot, c, null)
        // schopnost legendárního nástroje: kusy navíc (v Archeologii nálezy navíc, viz níže)
        val abs = st.abilities(a.spot.skill)
        val bonus = abs.sumOf { Gathering.abilityExtra(it, c.units) }
        val golden = Ability.GOLDEN_CATCH in abs
        val got = Gathering.split(a.spot.catchTable, c.amount + if (a.spot.skill == Skill.ARCHAEOLOGY || golden) 0 else bonus).let { m ->
            // Zlatý úlovek: bonus je vždy nejvzácnější ryba místa (nejnižší šance v tabulce)
            val rare = if (golden && bonus > 0) Gathering.rarest(a.spot.catchTable) else null
            if (rare == null) m else m + (rare to ((m[rare] ?: 0) + bonus))
        }
        for ((r, n) in got) {
            add(ctx, r.itemId, n)
            add(ctx, AwardStore.gatheredId(r.itemId), n)
        }
        val xp = addXp(ctx, a.spot.skill, st.gain(a.spot.skill, a.spot.xp.toDouble() * c.units))
        // Archeologie: na každém TIKu hod na nález, jen do volných míst (docs/adr/0123)
        val finds = if (a.spot.skill == Skill.ARCHAEOLOGY)
            Archaeology.rollFinds(a.spot, c.units + bonus, st.findBonus, st.rarityLuck, st.findSlots - ArchStore.pending(ctx).size).also { ArchStore.addPending(ctx, it) }
        else emptyList()
        // koření pro Vaření (docs/adr/0145): za kus suroviny, v Archeologii za nález
        val spices = if (a.spot.skill == Skill.ARCHAEOLOGY) rollSpice(ctx, a.spot.skill, finds.size, st)
            else rollSpice(ctx, a.spot.skill, c.units, st, secPerPiece = sec)           // podle odpracovaného času
        val hat = cz.uhk.macroflow.pokemon.cosmetic.HatDrops.gatherHat(a.spot.skill)
            ?.takeIf { count(ctx, it.id) <= 0 && kotlin.random.Random.nextDouble() < cz.uhk.macroflow.pokemon.cosmetic.HatDrops.gatherChance(c.units * sec) }
            ?.also { cz.uhk.macroflow.pokemon.cosmetic.Hats.grant(ctx, it) }
        return GatherResult(a.spot, c, xp, got, finds, spices, hat)
    }

    /**
     * Kolik sekund hráč celkem odpracoval v dovednosti (docs/adr/0050): vybrané kusy + to, co
     * právě běží a ještě se nevybralo (nejvýš do stropu AFK). Bez nástroje / efektivity se nepočítá.
     */
    fun workedSeconds(ctx: Context, skill: Skill, nowSec: Long, st: SkillState = state(ctx)): Long {
        val done = count(ctx, Gathering.workedId(skill)).toLong()
        val a = activity(ctx)?.takeIf { it.spot.skill == skill } ?: return done
        if (Gathering.secondsPerUnit(a.spot, efficiency(ctx, a.spot, st)) == null) return done
        return done + Gathering.pendingSeconds(a, nowSec, st.afkCapHours(skill))
    }

    /**
     * Minuty odpracované od začátku fáze questu [stageStartedMs] (zkouška havíře Vendelína). Při
     * prvním dotazu v nové fázi si uloží výchozí stav, potom počítá rozdíl.
     */
    fun workedMinutesSince(ctx: Context, skillIds: List<String>, stageStartedMs: Long, nowSec: Long): Map<String, Int> {
        val st = state(ctx)
        val stamp = (stageStartedMs / 60_000L).toInt()               // minuty od 1970 – vejde se do Int
        val fresh = count(ctx, QUEST_AFK_AT) != stamp
        if (fresh) set(ctx, QUEST_AFK_AT, stamp)
        return skillIds.mapNotNull { id -> Skill.from(id) }.associate { s ->
            val now = workedSeconds(ctx, s, nowSec, st)
            val baseKey = "quest_afk_base_${s.id}"
            if (fresh) set(ctx, baseKey, now.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
            s.id to ((now - count(ctx, baseKey)) / 60).coerceAtLeast(0).toInt()
        }
    }

    private const val QUEST_AFK_AT = "quest_afk_at"

    // ── Tým ──

    private const val TEAM_KEY = "teamCapturedIds"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("GamePrefs", Context.MODE_PRIVATE)

    fun activeId(ctx: Context): Int? {
        val p = prefs(ctx)
        if (!p.getBoolean("pokemonAcquired", true)) return null
        return p.getInt("currentOnBarCapturedId", -1).takeIf { it > 0 }
    }

    /** Tým srovnaný s aktivním parťákem, počtem míst a existujícími Makromony. */
    fun team(ctx: Context): List<Int> {
        val existing = AppDatabase.getDatabase(ctx).capturedMakromonDao().getAllCaught().map { it.id }.toSet()
        val raw = Team.parse(prefs(ctx).getString(TEAM_KEY, null))
        val t = Team.normalize(raw, activeId(ctx), state(ctx).teamSlots, existing)
        if (t != raw) saveTeam(ctx, t)
        return t
    }

    fun saveTeam(ctx: Context, team: List<Int>) {
        prefs(ctx).edit().putString(TEAM_KEY, Team.format(team)).apply()
    }
}
