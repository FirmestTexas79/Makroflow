package cz.uhk.macroflow.training.log

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.FragmentManager
import android.content.res.ColorStateList
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import cz.uhk.macroflow.R
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.WorkoutSetEntity
import cz.uhk.macroflow.training.atlas.ExerciseDetailSheet
import cz.uhk.macroflow.training.exercises.ExerciseLibrary
import cz.uhk.macroflow.training.exercises.Exercise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Trénink podle šablony (docs/adr/0024, 0134): PUSH/PULL/LEGS/FULL A/B. U každého cviku model síly
 * (1RM teď, trend), na jakou váhu je uživatel dnes připraven, předpověď na příště, minulý
 * trénink a dnešní série. Varianta A/B se střídá automaticky, jde přepnout ručně.
 */
class WorkoutSessionSheet : BottomSheetDialogFragment() {

    companion object {
        private const val ARG_KIND = "kind"
        private const val ARG_VARIANT = "variant"
        private const val ARG_IDS = "ids"
        private const val ARG_TITLE = "title"
        private const val ARG_EDIT_KEY = "editKey"
        /** Šablona zapsaná u sérií z vlastního výběru cviků („Jiný trénink“). */
        const val CUSTOM_TEMPLATE = "OTHER"
        private const val TAG = "WorkoutSessionSheet"
        /** Z notifikace pauzy „Upravit“: po otevření hned zápis série předvyplněný minulou sérií. */
        const val ARG_EDIT_LAST = "editLast"

        fun show(fm: FragmentManager, kind: WorkoutTemplates.Kind, variant: Char) {
            if (fm.findFragmentByTag(TAG) != null) return
            WorkoutSessionSheet().apply { arguments = bundleOf(ARG_KIND to kind.name, ARG_VARIANT to variant.toString()) }.show(fm, TAG)
        }

        /** Vlastní trénink z vybraných cviků (např. podle partií z „Jdu na trénink“), bez šablony A/B.
         *  [editKey] = pod jakým klíčem se ukládá upravený seznam cviků (tužka); null = needitovatelné. */
        fun showCustom(fm: FragmentManager, title: String, exerciseIds: List<String>, editKey: String? = null) {
            if (fm.findFragmentByTag(TAG) != null) return
            WorkoutSessionSheet().apply { arguments = bundleOf(ARG_TITLE to title, ARG_IDS to ArrayList(exerciseIds), ARG_EDIT_KEY to editKey) }.show(fm, TAG)
        }

        /** Otevřený trénink kdekoli v aktivitě (i ve vnořeném FragmentManageru Plánu). */
        fun findIn(fm: FragmentManager): WorkoutSessionSheet? =
            fm.findFragmentByTag(TAG) as? WorkoutSessionSheet ?: fm.fragments.firstNotNullOfOrNull { findIn(it.childFragmentManager) }

        /** Návrat z Makrosvěta (docs/adr/0181): rozdělaný trénink se otevře znovu, pokud mezitím zmizel. */
        fun reopen(fm: FragmentManager, args: Bundle) {
            if (findIn(fm) != null || fm.isStateSaved) return
            WorkoutSessionSheet().apply { arguments = Bundle(args) }.show(fm, TAG)
        }

        /** Notifikace pauzy (docs/adr/0186): otevře rozdělaný trénink, s [editLast] rovnou zápis další série. */
        fun openFromRest(fm: FragmentManager, args: Bundle?, editLast: Boolean) {
            if (fm.isStateSaved) return
            val open = findIn(fm)
            if (open != null) { if (editLast) open.editLastSet(); return }
            if (args == null) return
            WorkoutSessionSheet().apply { arguments = Bundle(args).apply { putBoolean(ARG_EDIT_LAST, editLast) } }.show(fm, TAG)
        }

        /** Klíč upraveného seznamu cviků pro „Jiný trénink“ podle kombinace partií. */
        fun customKey(muscles: Collection<String>) = CUSTOM_TEMPLATE + ":" + muscles.sorted().joinToString(",")
    }

    private lateinit var kind: WorkoutTemplates.Kind
    private var customIds: List<String>? = null
    private var editKey: String? = null
    /** Počet dnešních sérií při posledním vykreslení – přírůstek = nová série → bublina do Makrosvěta. */
    private var lastTodayCount: Int? = null
    private var variant = 'A'
    private var observeJob: Job? = null

    // ── Pauza po sérii (docs/adr/0071, společný stav 0186) ───────────────────
    /** Konec pauzy, u kterého už lišta „poskočila“ (vibraci hlídá [RestTimer.claimAlert]). */
    private var restBouncedFor = 0L
    /** Otevření zápisu série podle cviku – pro „Upravit“ z notifikace. */
    private val logOpeners = mutableMapOf<String, (Double?, Int?) -> Unit>()
    /** Cviky s rozbaleným „Vývojem“ – drží i po zápisu série, kdy se karty kreslí znovu (docs/adr/0204, 0207). */
    private val moreOpen = mutableSetOf<String>()
    /** Otevřený cvik (docs/adr/0207): null = vybere [SessionFocus], "" = uživatel vše sbalil. */
    private var openId: String? = null
    private var lastData: SessionData? = null
    private var pendingEditLast = false
    private val restTick = object : Runnable {
        override fun run() { renderRest(); view?.postDelayed(this, 500) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.sheet_workout_session, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        customIds = requireArguments().getStringArrayList(ARG_IDS)
        editKey = requireArguments().getString(ARG_EDIT_KEY)
        kind = WorkoutTemplates.Kind.valueOf(requireArguments().getString(ARG_KIND) ?: WorkoutTemplates.Kind.PUSH.name)
        variant = (savedInstanceState?.getString(ARG_VARIANT) ?: requireArguments().getString(ARG_VARIANT) ?: "A").first()
        // trénink je rozdělaný – „Upravit“ z notifikace pauzy ví, kam se vrátit
        cz.uhk.macroflow.training.rest.RestTimer.rememberSession(requireContext(), requireArguments())
        if (savedInstanceState == null && requireArguments().getBoolean(ARG_EDIT_LAST)) {
            pendingEditLast = true
            requireArguments().remove(ARG_EDIT_LAST)
        }

        view.findViewById<View>(R.id.btnCloseSession).setOnClickListener { dismiss() }
        view.findViewById<View>(R.id.btnFinishSession).setOnClickListener { finishWorkout() }
        view.findViewById<View>(R.id.btnEditTemplate).setOnClickListener {
            val ek = editKey
            if (ek != null) TemplateEditorSheet.show(childFragmentManager, ek, requireArguments().getString(ARG_TITLE), customIds)
            else TemplateEditorSheet.show(childFragmentManager, key())
        }
        val toggle = view.findViewById<MaterialButtonToggleGroup>(R.id.toggleVariant)
        if (customIds != null) {
            toggle.visibility = View.GONE
            if (editKey == null) view.findViewById<View>(R.id.btnEditTemplate).visibility = View.GONE
        }
        toggle.check(if (variant == 'A') R.id.btnVariantA else R.id.btnVariantB)
        toggle.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            variant = if (id == R.id.btnVariantA) 'A' else 'B'
            observe()
        }
        observe()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(ARG_VARIANT, variant.toString())
    }

    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.let { d ->
            d.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)?.let { sheet ->
                sheet.setBackgroundColor(Color.TRANSPARENT)
                sheet.layoutParams = sheet.layoutParams.apply { height = ViewGroup.LayoutParams.MATCH_PARENT }
            }
            d.behavior.skipCollapsed = true
            d.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            // tahem při scrollování se trénink zavíral – jen křížkem / zpět (docs/adr/0159)
            d.behavior.isDraggable = false
            // obrazovka během tréninku nezhasne (docs/adr/0184, Q2) – příznak zmizí sám se zavřením okna
            if (cz.uhk.macroflow.common.AppSettings.keepAwakeInWorkout(requireContext()))
                d.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private var finishArmed = false

    /** Dokončení tréninku: první klepnutí si vyžádá potvrzení, druhé ukončí pauzu a otevře výpis. */
    private fun finishWorkout() {
        val v = view ?: return
        val btn = v.findViewById<TextView>(R.id.btnFinishSession)
        if (!finishArmed) {
            finishArmed = true; btn.text = "Opravdu dokončit?"
            v.postDelayed({ finishArmed = false; view?.findViewById<TextView>(R.id.btnFinishSession)?.text = "Dokončit trénink" }, 3000)
            return
        }
        val ctx = requireContext().applicationContext
        val title = requireArguments().getString(ARG_TITLE) ?: WorkoutTemplates.label(key())
        val k = key()
        val fm = parentFragmentManager
        viewLifecycleOwner.lifecycleScope.launch {
            val q = cz.uhk.macroflow.training.QuickWorkout.today(ctx)
            val running = q?.running() == true
            val startedAt = q?.startedAt ?: 0L
            // bez rychlého zápisu se trénink do Makrosvěta zapíše tady (jednou za den, docs/adr/0140)
            val rewarded = runCatching {
                if (running) { cz.uhk.macroflow.training.QuickWorkout.finish(ctx, done = true); true }
                else {
                    cz.uhk.macroflow.training.QuickWorkout.markEnded(ctx)
                    cz.uhk.macroflow.training.QuickWorkout.recordTemplateWorkout(ctx, if (customIds != null) CUSTOM_TEMPLATE else kind.name)
                }
            }.getOrDefault(false)
            WorkoutSummarySheet.show(fm, title, k, startedAt, rewarded, fresh = true)
            dismiss()
        }
    }

    private fun key() = if (customIds != null) CUSTOM_TEMPLATE else WorkoutTemplates.key(kind, variant)

    /** Co okno potřebuje, spočítané mimo hlavní vlákno (docs/adr/0141). [byExercise] = historie cviků šablony. */
    private class SessionData(
        val entities: List<WorkoutSetEntity>, val ids: List<String>,
        val byExercise: Map<String, List<LoggedSet>>, val insights: Map<String, ExerciseInsight>, val lastOther: LoggedSet?,
        /** Dnešní náhrady za obsazené stroje: původní → náhrada (docs/adr/0184). */
        val subs: Map<String, String> = emptyMap()
    )

    /**
     * Série i šablona jako Flow – po zápisu, smazání nebo úpravě šablony se vše přepočítá (docs/adr/0141):
     * načte se jen historie cviků v šabloně, dnešek a zápisy téže šablony (ne celý deník) a model síly
     * se počítá na pozadí, jednou na cvik.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observe() {
        observeJob?.cancel()
        val dao = AppDatabase.getDatabase(requireContext()).workoutDao()
        val custom = customIds
        val defaults = WorkoutTemplates.DEFAULTS[key()].orEmpty()
        val sameKind = if (custom != null) "-" else "${kind.name}_%"
        val app = requireContext().applicationContext
        val session = editKey ?: key()
        observeJob = viewLifecycleOwner.lifecycleScope.launch {
            dao.template(editKey ?: key())
                .map { rows -> rows.map { it.exerciseId }.let { saved -> custom?.let { saved.ifEmpty { it } } ?: saved.ifEmpty { defaults } } }
                .distinctUntilChanged()
                .flatMapLatest { planned ->
                    val today = LocalDate.now()
                    val subs = Substitutes.today(app, today.toString(), session)
                    val ids = Substitutes.apply(planned, subs)
                    dao.forSession(ids, today.toString(), sameKind).distinctUntilChanged().map { sets -> prepare(sets, ids, today, custom != null, subs) }
                }
                .flowOn(Dispatchers.Default)
                .collect {
                    render(it)
                    if (pendingEditLast) { pendingEditLast = false; editLastSet() }
                }
        }
    }

    private fun prepare(entities: List<WorkoutSetEntity>, ids: List<String>, today: LocalDate, custom: Boolean,
                        subs: Map<String, String> = emptyMap()): SessionData {
        val todayDay = today.toEpochDay().toInt()
        val logged = WorkoutRepository.toLogged(entities)
        val byExercise = logged.groupBy { it.exerciseId }
        val insights = ids.mapNotNull { ExerciseLibrary.byId(it) }
            .associate { e -> e.id to ExerciseInsight.of(e, byExercise[e.id].orEmpty(), todayDay) }
        val lastOther = if (custom) null
            else logged.filter { WorkoutTemplates.parse(it.template)?.first == kind && it.day < todayDay }.maxByOrNull { it.day }
        return SessionData(entities, ids, byExercise, insights, lastOther, subs)
    }

    private fun render(data: SessionData) {
        val v = view ?: return
        lastData = data
        val entities = data.entities
        val ids = data.ids
        val today = LocalDate.now()

        val todayCount = entities.count { it.date == today.toString() }
        if (lastTodayCount == null) {
            // pauza, která doběhla ještě před otevřením okna, už lištou neposkočí
            (cz.uhk.macroflow.training.rest.RestTimer.status(requireContext()) as? cz.uhk.macroflow.training.rest.RestStatus.Over)?.let { restBouncedFor = it.endAt }
        }
        v.removeCallbacks(restTick); restTick.run()
        v.findViewById<View>(R.id.btnFinishSession).visibility = if (todayCount > 0) View.VISIBLE else View.GONE
        lastTodayCount?.let { if (todayCount > it && cz.uhk.macroflow.common.AppSettings.gymBubble(requireContext())) MakrosvetBubble.show(v, todayCount) }
        // nová série (i zopakovaná z notifikace) = pokračuje se cvikem, kterému patří
        if (lastTodayCount != null && todayCount > (lastTodayCount ?: 0))
            entities.filter { it.date == today.toString() }.maxByOrNull { it.createdAt }?.exerciseId?.takeIf { it in ids }?.let { openId = it }
        lastTodayCount = todayCount

        v.findViewById<TextView>(R.id.tvSessionTitle).text = requireArguments().getString(ARG_TITLE) ?: WorkoutTemplates.label(key())
        val lastOther = data.lastOther
        val setsOf = entities.filter { it.date == today.toString() }.groupBy { it.exerciseId }
        val started = ids.count { it in setsOf }
        fun cz(n: Int, one: String, few: String, many: String) = "$n " + when (n) { 1 -> one; in 2..4 -> few; else -> many }
        v.findViewById<TextView>(R.id.tvSessionSub).text =
            if (todayCount > 0) "Cviky $started z ${ids.size} · ${cz(todayCount, "série", "série", "sérií")}"
            else cz(ids.size, "cvik", "cviky", "cviků") + lastOther?.let { " · naposledy ${date(it.day)}" }.orEmpty()
        v.findViewById<View>(R.id.sessionProgress).scaleX = if (ids.isEmpty()) 0f else started.toFloat() / ids.size
        // variantu má smysl měnit jen před první sérií
        if (customIds == null) v.findViewById<View>(R.id.toggleVariant).visibility = if (todayCount > 0) View.GONE else View.VISIBLE
        val open = openId?.takeIf { it.isEmpty() || it in ids } ?: SessionFocus.pick(ids, entities.filter { it.date == today.toString() }.maxByOrNull { it.createdAt }?.exerciseId)

        val box = v.findViewById<LinearLayout>(R.id.llSessionExercises)
        box.removeAllViews()
        val tr = cz.uhk.macroflow.loop.LoopData.training(requireContext())
        if (tr != null) box.addView(TextView(requireContext()).apply {
            val d = resources.displayMetrics.density
            text = "Forma ${tr.score}/100 – dnes klidně o sérii méně u cviku." +
                (if (tr.rir > 0) " Váhy už jsou o ${3 * tr.rir} % lehčí." else "")
            textSize = 13.5f; setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_dark))
            setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (10 * d).toInt())
            background = android.graphics.drawable.GradientDrawable().apply { cornerRadius = 16 * d; setColor(ContextCompat.getColor(requireContext(), R.color.brand_primary_alpha10)) }
            layoutParams = android.view.ViewGroup.MarginLayoutParams(-1, -2).apply { bottomMargin = (8 * d).toInt() }
        })
        // tréninková mapa: opakovaná bolest u partie za 4 týdny (docs/adr/0185)
        val pain = TrainingMap.painful(TrainingMap.of(data.byExercise.values.flatten(), today.toEpochDay().toInt()))
        if (pain.isNotEmpty()) box.addView(TextView(requireContext()).apply {
            val d = resources.displayMetrics.density
            text = "🤕 Bolest za 4 týdny: " + pain.joinToString(", ") { (m, n) -> "${m.label.lowercase()} ${n}×" } +
                ". Váhu tam nepřidávám. Když to bolí dál, dej Náhradu."
            textSize = 13.5f; setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_dark))
            setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (10 * d).toInt())
            background = android.graphics.drawable.GradientDrawable().apply { cornerRadius = 16 * d; setColor(0x22E5392F) }
            layoutParams = android.view.ViewGroup.MarginLayoutParams(-1, -2).apply { bottomMargin = (8 * d).toInt() }
        })
        ids.mapNotNull { ExerciseLibrary.byId(it) }.forEachIndexed { i, e ->
            val history = data.byExercise[e.id].orEmpty()
            val insight = data.insights[e.id] ?: return@forEachIndexed
            val readyW = insight.readyWeightKg?.let { loopAdjust(it, Progression.increment(e), tr) }
            val row = layoutInflater.inflate(R.layout.item_session_exercise, box, false)
            val todaySets = setsOf[e.id].orEmpty().sortedBy { it.createdAt }
            val isOpen = e.id == open
            val replaced = data.subs.entries.firstOrNull { it.value == e.id }?.key?.let { ExerciseLibrary.byId(it) }
            val range = Progression.repRange(e)
            val target = readyW?.let { "${LogSetSheet.kg(it)} kg × ${insight.readyReps}" }
                ?: if (Progression.increment(e) == 0.0) "${insight.readyReps} opakování" else "${range.min}–${range.max} ×"
            styleCard(row, isOpen, done = todaySets.isNotEmpty())
            row.findViewById<TextView>(R.id.tvSxIndex).text = if (todaySets.isNotEmpty() && !isOpen) "✓" else (i + 1).toString()
            row.findViewById<TextView>(R.id.tvSxName).text = if (replaced != null) "${e.name} ⇄" else e.name
            row.findViewById<TextView>(R.id.tvSxState).text = when {
                isOpen -> ""
                todaySets.isNotEmpty() -> cz(todaySets.size, "série", "série", "sérií")
                else -> target
            }
            row.findViewById<View>(R.id.bodySx).visibility = if (isOpen) View.VISIBLE else View.GONE
            row.findViewById<View>(R.id.rowExHeader).apply {
                contentDescription = e.name + if (isOpen) ", otevřeno" else ", klepnutím otevřeš"
                setOnClickListener { focus(if (isOpen) "" else e.id) }
            }
            row.findViewById<View>(R.id.btnSxHow).setOnClickListener { ExerciseDetailSheet.show(childFragmentManager, e.id) }
            row.findViewById<View>(R.id.btnSxSwap).setOnClickListener { pickSubstitute(replaced ?: e, current = e, inSession = ids.toSet()) }
            row.findViewById<TextView>(R.id.tvSxReady).text = target
            row.findViewById<TextView>(R.id.tvSxNext).text = insight.suggestion?.reason
                ?: "Najdi váhu na ${range.min}–${range.max} opakování. Příště poradím."

            // Vývoj: minule, odhad 1RM a graf – k zápisu série není potřeba, proto až na klepnutí
            row.findViewById<TextView>(R.id.tvSxLast).apply {
                val last = insight.last
                visibility = if (last != null) View.VISIBLE else View.GONE
                text = last?.let { s -> "Minule (${date(s.day)}): " + s.sets.joinToString(" · ") { label(it.weightKg, it.reps, it.slowEccentric, it.rir, it.kind) } } ?: ""
            }
            row.findViewById<TextView>(R.id.tvSxModel).text = (if (replaced != null) "Náhrada za ${replaced.name} (jen dnes). " else "") + (insight.estimate?.let { est ->
                val pm = ((est.upper - est.lower) / 2).roundToInt()
                val trend = est.weeklyChangePct.let { t -> (if (t >= 0) "+" else "−") + String.format(java.util.Locale.US, "%.1f", kotlin.math.abs(t)).replace('.', ',') }
                "Odhad maxima na jedno opakování (1RM): ${LogSetSheet.rm(est.e1rm)} kg ± $pm, $trend % týdně."
            } ?: "Odhad maxima ukážu po dalším tréninku.")
            if (isOpen) bindMore(row, e.id, history, today.toEpochDay().toInt(), insight.estimate != null)

            val chips = row.findViewById<ChipGroup>(R.id.chipsSxToday)
            todaySets.forEachIndexed { n, s ->
                chips.addView(Chip(requireContext()).apply {
                    text = "${n + 1}.  ${label(s.weightKg, s.reps, s.slowEccentric, s.rir, s.setKind)}" +
                        SetTag.decode(s.tags).joinToString("") { " " + it.emoji }
                    isCloseIconVisible = true
                    closeIconContentDescription = "Smazat sérii"
                    chipBackgroundColor = ContextCompat.getColorStateList(requireContext(), R.color.brand_primary_alpha10)
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_dark))
                    chipStrokeWidth = 0f
                    setOnCloseIconClickListener { deleteWithUndo(s, e.name) }
                })
            }
            val openLog: (Double?, Int?) -> Unit = { w, r ->
                LogSetSheet.show(requireContext(), viewLifecycleOwner.lifecycleScope, e, key(), history, todaySets,
                    prefillWeight = w ?: readyW ?: insight.suggestion?.weightKg, prefillReps = r ?: insight.readyReps,
                    rest = LogSetSheet.RestLink.shared(requireContext()))
            }
            logOpeners[e.id] = openLog
            row.findViewById<TextView>(R.id.btnSxLog).apply {
                text = if (todaySets.isEmpty()) "Zapsat sérii" else "Zapsat ${todaySets.size + 1}. sérii"
                setOnClickListener { openLog(null, null) }
            }
            if (isOpen && todaySets.isNotEmpty()) SessionFocus.next(ids, setsOf.keys, e.id)?.let { n -> ExerciseLibrary.byId(n) }?.let { n ->
                row.findViewById<TextView>(R.id.btnSxNextEx).apply {
                    visibility = View.VISIBLE
                    text = "Další: ${n.name}  ›"
                    setOnClickListener { focus(n.id) }
                }
            }
            box.addView(row)
        }
    }

    /** Otevře cvik (ostatní se sbalí) a posune na něj; "" = sbalit vše. */
    private fun focus(id: String) {
        openId = id
        lastData?.let { render(it) }
        val v = view ?: return
        v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
        if (id.isEmpty()) return
        val box = v.findViewById<LinearLayout>(R.id.llSessionExercises)
        box.post {
            val card = (0 until box.childCount).map { box.getChildAt(it) }
                .firstOrNull { it.findViewById<View>(R.id.bodySx)?.visibility == View.VISIBLE } ?: return@post
            view?.findViewById<androidx.core.widget.NestedScrollView>(R.id.scrollSession)
                ?.smoothScrollTo(0, (box.top + card.top - 8 * resources.displayMetrics.density).toInt())
        }
    }

    /** Stav cviku je poznat z barvy: bílá s tmavým rámem = na řadě, olivová = zapsáno, krémová = čeká. Jen barvy značky. */
    private fun styleCard(row: View, open: Boolean, done: Boolean) {
        val card = row.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardSx)
        val ctx = requireContext()
        // čistá bílá = colorSurface, tu Material v panelu zašedí podle výšky; o odstín vedle zůstane bílá
        card.setCardBackgroundColor(if (open) 0xFFFFFFFE.toInt() else ContextCompat.getColor(ctx, when { done -> R.color.brand_primary_alpha20; else -> R.color.profile_card }))
        card.strokeWidth = ((if (open) 2 else 1) * resources.displayMetrics.density).toInt()
        card.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(ctx, if (open) R.color.brand_dark else R.color.brand_dark_alpha12)))
    }

    /** „Vývoj“ (docs/adr/0204, 0207): minule, odhad 1RM a graf za 12 týdnů pod jedním klepnutím. */
    private fun bindMore(row: View, exerciseId: String, history: List<LoggedSet>, today: Int, hasEstimate: Boolean) {
        val ctx = requireContext()
        val d = resources.displayMetrics.density
        val btn = row.findViewById<TextView>(R.id.btnSxMore)
        val panel = row.findViewById<LinearLayout>(R.id.boxSxMore)
        var filled = false
        fun fill() {
            if (filled || !hasEstimate) return
            filled = true
            fun note(t: String) = panel.addView(TextView(ctx).apply {
                text = t; textSize = 12.5f; setTextColor(ContextCompat.getColor(ctx, R.color.brand_dark)); alpha = 0.75f
                setPadding(0, (4 * d).toInt(), 0, 0)
            })
            val data = StrengthChart.build(history, today)
            if (data == null) { note("Graf ukážu od ${StrengthChart.MIN_SESSIONS} tréninků za posledních ${StrengthChart.WEEKS} týdnů."); return }
            panel.addView(StrengthChartView(ctx).apply { this.data = data })
            note(data.summary + ".\nBod = nejlepší série tréninku, čára = odhad 1RM, světlé pásmo = nejistota odhadu.")
        }
        fun show(open: Boolean) {
            if (open) fill()
            panel.visibility = if (open) View.VISIBLE else View.GONE
            btn.text = if (open) "Vývoj ▴" else "Vývoj ▾"
        }
        show(exerciseId in moreOpen)
        btn.setOnClickListener {
            if (!moreOpen.remove(exerciseId)) moreOpen += exerciseId
            show(exerciseId in moreOpen)
        }
    }

    /**
     * Stroj obsazený (docs/adr/0184): až tři cviky na stejnou partii; u náhrady i „Zpět na původní“.
     * Platí jen dnes v tomhle tréninku, šablona se nemění.
     */
    private fun pickSubstitute(original: Exercise, current: Exercise, inSession: Set<String>) {
        val ctx = requireContext()
        val options = Substitutes.forExercise(original, exclude = inSession - current.id)
        val labels = mutableListOf<String>()
        val targets = mutableListOf<String?>()
        if (current.id != original.id) { labels += "↩ Zpět na ${original.name}"; targets += null }
        options.filter { it.id != current.id }.forEach { o ->
            labels += "${o.name} · ${o.equipment.label}"; targets += o.id
        }
        if (targets.isEmpty()) { cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(ctx, "Na tuhle partii jinou náhradu nemám", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.STEEL); return }
        com.google.android.material.dialog.MaterialAlertDialogBuilder(ctx)
            .setTitle("Náhrada za ${original.name}")
            .setItems(labels.toTypedArray()) { _, i ->
                Substitutes.set(ctx, LocalDate.now().toString(), editKey ?: key(), original.id, targets[i])
                openId = targets[i] ?: original.id
                observe()
            }
            .setNegativeButton("Zrušit", null)
            .show()
    }

    /** Křížek u série je v posilovně snadné trefit omylem – smaže hned, ale dá se vrátit (jako „Co jsem snědl“). */
    private fun deleteWithUndo(s: WorkoutSetEntity, exerciseName: String) {
        val v = view ?: return
        val app = requireContext().applicationContext
        v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
        viewLifecycleOwner.lifecycleScope.launch {
            WorkoutRepository.delete(app, s)
            val bar = view ?: return@launch
            cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(bar.context, "🗑️ Série smazána\n$exerciseName", cz.uhk.macroflow.pokemon.skills.ui.GameToast.Kind.OK,
                "ZPĚT" to { kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch { WorkoutRepository.log(app, s) } }, skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.STEEL)
        }
    }

    /** „Upravit“ z notifikace pauzy: zápis série cviku minulé série, předvyplněný její váhou a opakováními. */
    fun editLastSet() {
        val ctx = context ?: return
        val last = cz.uhk.macroflow.training.rest.RestTimer.state(ctx)
        viewLifecycleOwner.lifecycleScope.launch {
            val set = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                cz.uhk.macroflow.data.AppDatabase.getDatabase(ctx).workoutDao().lastSet()
            }?.takeIf { last == null || it.createdAt == last.setAt || it.exerciseId == last.exerciseId }
            val open = set?.let { logOpeners[it.exerciseId] }
            if (set != null && open != null) open(set.weightKg.takeIf { it > 0.0 }, set.reps)
        }
    }

    /** Odpočet pauzy dole v okně; po jejím konci zavibruje (jen jednou, ať to ohlásí kdokoli) a nabídne další sérii. */
    private fun renderRest() {
        val v = view ?: return
        val bar = v.findViewById<View>(R.id.restBar)
        val ctx = requireContext()
        val timer = cz.uhk.macroflow.training.rest.RestTimer
        val st = timer.status(ctx)
        val rs = timer.state(ctx)
        if (rs == null || st == cz.uhk.macroflow.training.rest.RestStatus.None) { bar.visibility = View.GONE; return }
        val left = when (st) {
            is cz.uhk.macroflow.training.rest.RestStatus.Running -> st.leftMs
            is cz.uhk.macroflow.training.rest.RestStatus.Over -> -st.agoMs
            else -> 0L
        }
        bar.visibility = View.VISIBLE
        val name = ExerciseLibrary.byId(rs.exerciseId)?.name ?: "série"
        val label = v.findViewById<TextView>(R.id.tvRestLabel)
        val time = v.findViewById<TextView>(R.id.tvRestTime)
        val more = v.findViewById<TextView>(R.id.btnRestMore)
        val progress = v.findViewById<View>(R.id.restProgress)
        more.setOnClickListener { timer.plus30(ctx); it.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK); renderRest() }
        v.findViewById<View>(R.id.btnRestSkip).setOnClickListener { timer.skip(ctx); renderRest() }
        if (left > 0) {
            val sec = (left + 999) / 1000
            label.text = "PAUZA · ${name.uppercase()}"
            time.text = "${sec / 60}:${String.format(java.util.Locale.US, "%02d", sec % 60)}"
            bar.backgroundTintList = ContextCompat.getColorStateList(ctx, R.color.brand_dark)
            label.setTextColor(ContextCompat.getColor(ctx, R.color.brand_accent_warm))
            time.setTextColor(ContextCompat.getColor(ctx, R.color.brand_cream))
            progress.scaleX = (1f - left.toFloat() / rs.totalMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
            bar.contentDescription = "Pauza, zbývá $sec sekund"
            bar.setOnClickListener(null)
            return
        }
        label.text = "PAUZA SKONČILA"
        time.text = "Další série ▸"
        bar.backgroundTintList = ContextCompat.getColorStateList(ctx, R.color.brand_accent_warm)
        label.setTextColor(ContextCompat.getColor(ctx, R.color.brand_dark))
        time.setTextColor(ContextCompat.getColor(ctx, R.color.brand_dark))
        progress.scaleX = 1f
        bar.contentDescription = "Pauza skončila"
        bar.setOnClickListener { timer.skip(ctx); renderRest() }
        if (timer.claimAlert(ctx)) vibrate()
        if (restBouncedFor != rs.endAt) {
            restBouncedFor = rs.endAt
            bar.scaleX = 0.92f; bar.scaleY = 0.92f
            bar.animate().scaleX(1f).scaleY(1f).setInterpolator(android.view.animation.OvershootInterpolator(3f)).setDuration(380).start()
        }
    }

    private fun vibrate() = cz.uhk.macroflow.training.rest.RestNotifier.vibrate(requireContext())

    override fun onDestroyView() {
        view?.removeCallbacks(restTick)
        super.onDestroyView()
    }

    /** Slabší forma: každé extra opakování v rezervě ≈ 3 % váhy. Zaokrouhleno dolů na krok kotouče. */
    private fun loopAdjust(w: Double, inc: Double, tr: cz.uhk.macroflow.loop.LoopData.Training?): Double {
        if (tr == null || tr.rir == 0 || inc <= 0.0) return w
        return (Math.floor(w * (1 - 0.03 * tr.rir) / inc) * inc).coerceAtLeast(inc)
    }

    private fun label(w: Double, r: Int, slow: Boolean, rir: Int = StrengthModel.DEFAULT_RIR, kind: SetKind = SetKind.WORK) =
        (if (w <= 0.0) "$r ×" else "${LogSetSheet.kg(w)} kg × $r") + listOfNotNull(kind.short.takeIf { it.isNotEmpty() }, if (slow) "pomalu" else null, if (rir != StrengthModel.DEFAULT_RIR) "rezerva $rir" else null)
            .takeIf { it.isNotEmpty() }?.joinToString(", ", " (", ")").orEmpty()

    private fun date(day: Int) = LocalDate.ofEpochDay(day.toLong()).let { "${it.dayOfMonth}. ${it.monthValue}." }
}
