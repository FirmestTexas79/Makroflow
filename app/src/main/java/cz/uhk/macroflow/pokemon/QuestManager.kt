package cz.uhk.macroflow.pokemon

import android.util.Log
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.GameEventType
import cz.uhk.macroflow.energy.Adherence
import cz.uhk.macroflow.pokemon.quests.QuestDefinition
import cz.uhk.macroflow.pokemon.quests.QuestProgression
import cz.uhk.macroflow.pokemon.quests.QuestRegistry
import cz.uhk.macroflow.pokemon.quests.QuestRewards
import cz.uhk.macroflow.pokemon.quests.QuestStage
import cz.uhk.macroflow.pokemon.quests.RequirementType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Řídí aktivní quest na mapě.
 *
 * Zdroje postupu:
 *  - **Herní akce** (návštěva uzlu, souboj, chycení) – volá mapa/souboj přímo přes on*().
 *  - **Data z funkční části** (jídla, kalorie, makra, kroky, skeny kódů) – quest je NEPOČÍTÁ sám,
 *    ale odvozuje z Room DB ([syncDerivedProgress]). Díky tomu se započte i to,
 *    co uživatel udělal, když mapa nebyla otevřená.
 *
 * Pravidla vyhodnocení jsou v [QuestProgression] (čistá logika, pokrytá testy).
 */
class QuestManager(
    private val db: AppDatabase,
    private val dialogManager: QuestDialogManager,
    private val scope: CoroutineScope,
    /** Dnešní OSOBNÍ cíle (volá se na IO vlákně); null = fáze HIT_TARGET se nevyhodnocují. */
    private val targetsProvider: (() -> Adherence.Targets)? = null,
    /** Kde si pamatujeme, které úvodní dialogy už hráč slyšel. */
    private val introPrefs: android.content.SharedPreferences? = null,
    /** Dnešní voda: (vypito ml, osobní cíl ml); volá se na IO vlákně (docs/adr/0045). */
    private val waterProvider: (() -> Pair<Int, Int>)? = null,
    /** Je nastavený příznak příběhu? (StoryFlags) */
    private val storyFlagProvider: ((String) -> Boolean)? = null,
    /** Kolik hráč vlastní daných předmětů (IO vlákno). */
    private val itemCounter: ((List<String>) -> Map<String, Int>)? = null,
    /** Odebere předměty, jen když má hráč všechny (IO vlákno); true = odevzdáno. */
    private val itemConsumer: ((List<Pair<String, Int>>) -> Boolean)? = null,
    /** Vzácné zaváhání postavy při dalším oslovení (docs/adr/0047); null = nic. */
    private val crackProvider: ((String) -> String?)? = null,
    /**
     * Odpracované minuty od začátku fáze v každé dovednosti (docs/adr/0050): (dovednosti, začátek fáze ms)
     * → Skill.id na minuty. Volá se na IO vlákně.
     */
    private val afkMinutesProvider: ((List<String>, Long) -> Map<String, Int>)? = null,
    /** Připomínka podle stavu hry místo pevné (questId, index fáze) → text; null = běžná připomínka (docs/adr/0085). */
    private val hintProvider: ((String, Int) -> String?)? = null
) {
    private var activeQuest: QuestDefinition? = null
    private var currentProgress: QuestProgressEntity? = null

    var onProgressChanged: ((QuestProgressEntity) -> Unit)? = null

    /**
     * Odměna za splněnou fázi (docs/adr/0043): připíše předmět a vrátí true, když ho hráč
     * ještě neměl. Hláška NPC se pak přehraje před úvodem další fáze.
     */
    var onStageReward: ((QuestRewards.Reward) -> Boolean)? = null
    private var pendingRewardLine: String? = null
    private val progressMutex = Mutex()

    fun getCurrentProgress(): QuestProgressEntity? = currentProgress
    fun getActiveQuestId(): String? = activeQuest?.id

    fun loadQuest(questId: String) {
        scope.launch(Dispatchers.Main) {
            progressMutex.withLock {
                if (activeQuest?.id == questId && currentProgress != null) return@withLock

                val quest = QuestRegistry.byId(questId)
                if (quest == null) {
                    Log.w(TAG, "Neznámý quest '$questId'")
                    return@withLock
                }
                activeQuest = quest

                val stored = withContext(Dispatchers.IO) { db.questDao().getQuestById(questId) }
                    ?.let { old ->
                        // pokračování příběhu: hotový quest s novými fázemi se znovu otevře (docs/adr/0096)
                        QuestProgression.reopenIfExtended(old, quest, System.currentTimeMillis())
                            .also { if (it !== old) withContext(Dispatchers.IO) { db.questDao().saveQuestProgress(it) } }
                    }
                currentProgress = stored ?: QuestProgressEntity(
                    questId = questId,
                    metadata = "0",
                    stageStartedAt = System.currentTimeMillis()
                ).also { fresh -> withContext(Dispatchers.IO) { db.questDao().saveQuestProgress(fresh) } }

                // Dohnat vše, co se stalo mimo mapu (jídla, kroky, skeny) – bez dialogu.
                syncDerivedProgressLocked(silent = true)
                currentProgress?.let { onProgressChanged?.invoke(it) }
            }
        }
    }

    /**
     * Sleduje data funkční části a průběžně přepočítává odvozené fáze.
     * Suspenduje, dokud není zrušena – volat uvnitř `repeatOnLifecycle(STARTED)`,
     * takže na pozadí nic neběží a po návratu na mapu se vše přepočítá.
     *
     * @param onStepsToday každá změna dnešních kroků (pro UI – progress bar, zámek hor)
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun observeGameData(onStepsToday: (Int) -> Unit) = coroutineScope {
        val today = todayFlow()

        launch {
            today.flatMapLatest { date -> db.stepsDao().getStepsForDateFlow(date) }
                .map { it?.count ?: 0 }
                .distinctUntilChanged()
                .collect { steps ->
                    withContext(Dispatchers.Main) { onStepsToday(steps) }
                    syncDerivedProgress()
                }
        }
        launch {
            // Celý seznam (ne jen počet) – změna gramáže/smazání mění součty maker
            today.flatMapLatest { date -> db.consumedSnackDao().getConsumedByDate(date) }
                .distinctUntilChanged()
                .collect { syncDerivedProgress() }
        }
        launch {
            today.flatMapLatest { date -> db.waterDao().observeTotalMlForDate(date) }
                .distinctUntilChanged()
                .collect { syncDerivedProgress() }
        }
        launch {
            db.gameEventDao().observeCount(GameEventType.BARCODE_SCANNED.name)
                .distinctUntilChanged()
                .collect { syncDerivedProgress() }
        }
    }

    // --- HERNÍ AKCE (volané z mapy / souboje) ---

    /**
     * @param enemyType typ poraženého Makromona (MakromonType.name)
     * @param biome biom, ve kterém souboj proběhl (BiomeType.name), pokud je znám
     */
    fun onBattleWon(enemyType: String, biome: String? = null, location: String? = null) = mutate { progress, stage ->
        val counts = when (stage.requirementType) {
            RequirementType.BATTLE_TYPE -> stage.targetId.equals(enemyType, ignoreCase = true)
            // biome = biom divokých Makromonů (jeskyně → hory), location = skutečná lokace (Hvozd)
            RequirementType.BATTLE_BIOME -> listOfNotNull(biome, location).any { stage.targetId.equals(it, ignoreCase = true) }
            else -> false
        }
        if (counts) {
            val next = QuestProgression.currentValue(stage, progress.metadata) + 1
            Log.d(TAG, "Souboj započten: $next / ${stage.targetValue}")
            next.toString()
        } else null
    }

    fun onNodeVisited(nodeId: String) = mutate { progress, stage ->
        if (stage.requirementType != RequirementType.VISIT_NODE) return@mutate null
        val targets = stage.targetId?.split(",")?.map { it.trim() } ?: emptyList()
        if (nodeId !in targets) return@mutate null
        val visited = QuestProgression.visitedNodes(progress.metadata)
        if (nodeId in visited) null else (visited + nodeId).joinToString(",")
    }

    fun onMakromonCaught(sourceId: String) = mutate { progress, stage ->
        if (stage.requirementType == RequirementType.CAPTURE_SPECIFIC && stage.targetId == sourceId) {
            (QuestProgression.currentValue(stage, progress.metadata) + 1).toString()
        } else null
    }

    // --- ODVOZENÝ POSTUP (data z funkční části) ---

    /** Debug: splní aktuální fázi aktivního questu (i s odměnou a úvodem další fáze). */
    fun debugCompleteStage() = mutate { _, stage -> QuestProgression.satisfyingMetadata(stage) }

    /**
     * Debug (vývojářské nástroje): načte [questId] a splní jeho aktuální fázi. [prepare] dostane fázi ještě před
     * splněním (nastaví příznaky, dá předmět – aby ji přepočet hned nevrátil). [onDone] dostane název splněné fáze,
     * nebo null, když byl quest už hotový.
     */
    fun debugComplete(questId: String, prepare: suspend (QuestStage) -> Unit, onDone: (String?) -> Unit) {
        loadQuest(questId)
        scope.launch(Dispatchers.Main) {
            var done: String? = null
            progressMutex.withLock {
                val progress = currentProgress ?: return@withLock
                if (activeQuest?.id != questId || progress.isCompleted) return@withLock
                val stage = getActiveStage() ?: return@withLock
                prepare(stage)
                commit(progress, QuestProgression.satisfyingMetadata(stage), silent = false)
                done = stage.title
            }
            onDone(done)
        }
    }

    /** Zapomene načtený quest (po debug resetu v DB se příště načte znovu od začátku). */
    fun forget(questId: String) {
        if (activeQuest?.id == questId) { activeQuest = null; currentProgress = null }
        introPrefs?.edit()?.remove("intro_seen_$questId")?.apply()
    }

    /** Přepočítá odvozenou fázi hned (např. po souboji s bossem, který nastavil příznak příběhu). */
    fun recheck() = syncDerivedProgress()

    private fun syncDerivedProgress() {
        scope.launch(Dispatchers.Main) {
            progressMutex.withLock { syncDerivedProgressLocked(silent = false) }
        }
    }

    /** Musí být voláno pod [progressMutex]. */
    private suspend fun syncDerivedProgressLocked(silent: Boolean) {
        val progress = currentProgress ?: return
        val stage = getActiveStage() ?: return
        if (progress.isCompleted) return

        val derived: Int = withContext(Dispatchers.IO) {
            when (stage.requirementType) {
                RequirementType.LOG_MEAL ->
                    db.consumedSnackDao().getConsumedByDateSync(today()).size
                RequirementType.WALK_STEPS ->
                    db.stepsDao().getStepsForDateSync(today())?.count ?: 0
                RequirementType.WATER_DAYS -> waterProvider?.invoke()?.let { (_, target) ->
                    val since = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(progress.stageStartedAt))
                    QuestProgression.daysAtLeast(db.waterDao().getWaterSinceSync(since).map { it.date to it.amountMl }, since, target)
                }
                RequirementType.MEAL_STREAK -> {
                    val start = java.time.Instant.ofEpochMilli(progress.stageStartedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                    val logged = db.consumedSnackDao().getConsumedSinceSync(start.toString())
                        .mapNotNull { runCatching { java.time.LocalDate.parse(it.date) }.getOrNull() }.toSet()
                    cz.uhk.macroflow.pokemon.story.Calibration.streak(logged, start, java.time.LocalDate.now()).days
                }
                RequirementType.SLEEP_NIGHTS -> {
                    val since = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(progress.stageStartedAt))
                    val minSec = (stage.targetId?.toIntOrNull() ?: 3) * 3600
                    db.wearableDao().getDaysSync(since, today()).count { (it.sleepSec ?: 0) >= minSec }
                }
                RequirementType.TRAINING_DAYS -> {
                    val start = java.time.Instant.ofEpochMilli(progress.stageStartedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                    cz.uhk.macroflow.pokemon.story.MastersStore.trainingDays(db, start, java.time.LocalDate.now())
                }
                RequirementType.BREAKFAST_DAYS -> {
                    val since = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(progress.stageStartedAt))
                    cz.uhk.macroflow.pokemon.story.Ozvena.breakfastDays(
                        db.consumedSnackDao().getConsumedSinceSync(since).map { it.date to it.time }, since)
                }
                RequirementType.SCAN_BARCODE ->
                    db.gameEventDao().countSince(GameEventType.BARCODE_SCANNED.name, progress.stageStartedAt)
                RequirementType.HIT_WATER -> waterProvider?.invoke()?.let { (drank, target) ->
                    QuestProgression.waterPercent(drank, target)
                }
                RequirementType.STORY_FLAG -> storyFlagProvider?.let { if (it(stage.targetId.orEmpty())) 1 else 0 }
                RequirementType.FLAGS_COUNT -> storyFlagProvider?.let { has ->
                    stage.targetId.orEmpty().split(",").map { it.trim() }.count { it.isNotEmpty() && has(it) }
                }
                RequirementType.HAVE_ITEM -> itemCounter?.invoke(listOf(stage.targetId.orEmpty()))
                    ?.let { if ((it[stage.targetId.orEmpty()] ?: 0) > 0) 1 else 0 }
                RequirementType.AFK_MINUTES -> afkMinutesProvider?.invoke(QuestProgression.afkSkills(stage), progress.stageStartedAt)
                    ?.let { QuestProgression.afkProgress(it, stage) }
                RequirementType.HIT_TARGET -> {
                    val targets = targetsProvider?.invoke() ?: return@withContext null
                    val meals = db.consumedSnackDao().getConsumedByDateSync(today())
                    QuestProgression.targetPercent(
                        stage,
                        Adherence.Eaten(
                            kcal = meals.sumOf { it.calories.toDouble() },
                            protein = meals.sumOf { it.p.toDouble() },
                            carbs = meals.sumOf { it.s.toDouble() },
                            fat = meals.sumOf { it.t.toDouble() }
                        ),
                        targets
                    )
                }
                else -> null
            }
        } ?: return

        if (derived.toString() != progress.metadata || QuestProgression.isStageSatisfied(stage, derived.toString())) {
            commit(progress, derived.toString(), silent)
        }
    }

    // --- INTERNÍ ---

    /** Pod zámkem spočítá nová metadata (null = beze změny) a uloží je. */
    private fun mutate(block: (QuestProgressEntity, QuestStage) -> String?) {
        scope.launch(Dispatchers.Main) {
            progressMutex.withLock {
                val progress = currentProgress ?: return@withLock
                val stage = getActiveStage() ?: return@withLock
                if (progress.isCompleted) return@withLock
                val newMetadata = block(progress, stage) ?: return@withLock
                commit(progress, newMetadata, silent = false)
            }
        }
    }

    private suspend fun commit(progress: QuestProgressEntity, newMetadata: String, silent: Boolean) {
        val quest = activeQuest ?: return
        val result = QuestProgression.apply(progress, quest, newMetadata, System.currentTimeMillis())

        currentProgress = result.progress
        withContext(Dispatchers.IO) { db.questDao().saveQuestProgress(result.progress) }
        onProgressChanged?.invoke(result.progress)

        if (result.stageCompleted) {
            QuestRewards.forStage(quest.id, progress.currentStageIndex)?.let { r ->
                val granted = withContext(Dispatchers.IO) { onStageReward?.invoke(r) == true }
                if (granted) pendingRewardLine = "${r.line}\n\n🎁 Dostal jsi: ${r.label}!"
            }
        }

        // Po splnění fáze NPC sám představí další úkol (nebo se rozloučí)
        if (result.stageCompleted && !silent) checkNpcInteraction(playerInitiated = false)
        // odvozená fáze (AFK, předmět) se hned přepočítá – začne se počítat od teď
        if (result.stageCompleted) syncDerivedProgress()
    }

    /**
     * Rozhovor s NPC:
     *  - úvod fáze se přehraje jen poprvé (nebo když ho NPC sám ohlásí po splnění předchozí),
     *  - při dalším oslovení NPC řekne jen krátkou připomínku s aktuálním postupem,
     *  - po dokončení questu se rozloučí.
     */
    fun checkNpcInteraction(playerInitiated: Boolean = true) {
        val quest = activeQuest ?: return
        val progress = currentProgress ?: return
        val lastStage = quest.stages.last()

        if (progress.isCompleted) {
            val reward = pendingRewardLine
            if (!playerInitiated && reward != null) {
                // Odměna za poslední fázi (Srdce Hvozdu) – předá ji mluvčí poslední fáze
                pendingRewardLine = null
                showLine(quest, lastStage, "Splněno!", reward, quest.stages.size)
                return
            }
            val speaker = if (quest.farewellSpeakerResId != 0)
                lastStage.copy(speakerResId = quest.farewellSpeakerResId, speakerName = quest.farewellSpeakerName) else lastStage
            val crack = if (playerInitiated) crackProvider?.invoke(quest.id) else null
            showLine(quest, speaker, if (playerInitiated) "Hotovo" else "Splněno!",
                if (crack != null) crack + "\n\n" + quest.farewell else quest.farewell, quest.stages.size)
            return
        }

        val stage = quest.stages.getOrNull(progress.currentStageIndex) ?: return
        if (playerInitiated && stage.requirementType == RequirementType.DELIVER_ITEMS &&
            introSeenIndex(quest.id) >= progress.currentStageIndex) {
            tryDeliver(quest, stage)
            return
        }
        val introSeen = introSeenIndex(quest.id) >= progress.currentStageIndex
        var text = if (!playerInitiated || !introSeen) stage.text
            else (crackProvider?.invoke(quest.id)?.let { it + "\n\n" } ?: "") + (hintProvider?.invoke(quest.id, progress.currentStageIndex) ?: QuestProgression.reminder(stage, progress.metadata))
        // odměna za předchozí fázi zazní jako první
        pendingRewardLine?.let { text = it + "\n\n" + stage.text; pendingRewardLine = null }
        markIntroSeen(quest.id, progress.currentStageIndex)
        showLine(quest, stage, stage.title, text, progress.currentStageIndex)
    }

    /** Odevzdání předmětů NPC: má-li hráč vše, odebere se a fáze se splní; jinak připomínka s počty. */
    private fun tryDeliver(quest: QuestDefinition, stage: QuestStage) {
        val items = QuestProgression.deliveryItems(stage)
        scope.launch(Dispatchers.Main) {
            val owned = withContext(Dispatchers.IO) { itemCounter?.invoke(items.map { it.first }) ?: emptyMap() }
            if (QuestProgression.missingItems(stage, owned).isNotEmpty()) {
                showLine(quest, stage, stage.title,
                    "Ještě nemáš všechno. Přines mi: ${QuestProgression.deliveryText(stage, owned)}.",
                    currentProgress?.currentStageIndex ?: 0)
                return@launch
            }
            val taken = withContext(Dispatchers.IO) { itemConsumer?.invoke(items) == true }
            if (!taken) return@launch
            progressMutex.withLock {
                val progress = currentProgress ?: return@withLock
                if (progress.isCompleted || getActiveStage() != stage) return@withLock
                commit(progress, "1", silent = false)
            }
        }
    }

    private fun showLine(quest: QuestDefinition, speaker: QuestStage, title: String, text: String, stepIndex: Int) {
        dialogManager.showQuestDialog(
            speakerResource = speaker.speakerResId,
            speakerName = speaker.speakerName,
            stageName = title,
            text = text,
            totalSteps = quest.stages.size,
            currentStepIndex = stepIndex
        )
    }

    /** Slyšel hráč už úvod fáze [index]? (třeba síťka se dá vzít až po seznámení s havířem) */
    fun hasSeenIntro(questId: String, index: Int): Boolean = introSeenIndex(questId) >= index

    private fun introSeenIndex(questId: String): Int = introPrefs?.getInt("intro_seen_$questId", -1) ?: -1

    private fun markIntroSeen(questId: String, index: Int) {
        if (index > introSeenIndex(questId)) introPrefs?.edit()?.putInt("intro_seen_$questId", index)?.apply()
    }

    fun getActiveStage(): QuestStage? {
        val index = currentProgress?.currentStageIndex ?: return null
        return activeQuest?.stages?.getOrNull(index)
    }

    fun isIntroQuestFinished(): Boolean = currentProgress?.isCompleted ?: false

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    /** Aktuální den; změní se o půlnoci, takže flow jídel/kroků se přepne na nový den. */
    private fun todayFlow(): Flow<String> = flow {
        while (true) {
            emit(today())
            delay(60_000)
        }
    }.distinctUntilChanged()

    companion object {
        private const val TAG = "QuestFlow"
    }
}
