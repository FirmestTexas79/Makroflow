package cz.uhk.macroflow.training.log

import android.content.Context
import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.lifecycle.LifecycleCoroutineScope
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import android.content.res.ColorStateList
import cz.uhk.macroflow.training.equipment.EquipmentView
import cz.uhk.macroflow.training.equipment.Rig
import cz.uhk.macroflow.training.equipment.RigMath
import cz.uhk.macroflow.R
import cz.uhk.macroflow.data.WorkoutSetEntity
import cz.uhk.macroflow.training.exercises.Equipment
import cz.uhk.macroflow.training.exercises.Exercise
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

/**
 * Panel „Zapsat sérii“ (docs/adr/0023, 0024) – z atlasu i z tréninku podle šablony.
 * Předvyplnění: poslední dnešní pracovní série → [prefillWeight]/[prefillReps] (progresivní přetížení) → spodní hranice.
 * Druh série (docs/adr/0105): rozehřívací a dojížděcí předvyplní procento pracovní váhy ([ProgressiveOverload.Params]).
 * RIR (opakování v rezervě) se převezme z poslední dnešní série, jinak výchozí [StrengthModel.DEFAULT_RIR].
 */
object LogSetSheet {

    /**
     * Pauza z okna tréninku (docs/adr/0163): [left] = zbývá ms (≤ 0 = skončila, null = žádná),
     * [total] = celková délka pauzy, [onMore] = +30 s. Vibraci na konci obstará okno tréninku pod panelem.
     */
    class RestLink(val left: () -> Long?, val total: () -> Long, val onMore: () -> Unit) {
        companion object {
            /** Společná pauza celé aplikace (docs/adr/0186) – +30 s tady platí i v okně, mapě a notifikaci. */
            fun shared(ctx: Context): RestLink {
                val app = ctx.applicationContext
                val timer = cz.uhk.macroflow.training.rest.RestTimer
                return RestLink(
                    left = {
                        when (val st = timer.status(app)) {
                            is cz.uhk.macroflow.training.rest.RestStatus.Running -> st.leftMs
                            is cz.uhk.macroflow.training.rest.RestStatus.Over -> -st.agoMs
                            else -> null
                        }
                    },
                    total = { timer.state(app)?.totalMs ?: 1L },
                    onMore = { timer.plus30(app) })
            }
        }
    }

    fun show(
        ctx: Context,
        scope: LifecycleCoroutineScope,
        exercise: Exercise,
        template: String?,
        history: List<LoggedSet>,
        todaySets: List<WorkoutSetEntity>,
        prefillWeight: Double? = null,
        prefillReps: Int? = null,
        rest: RestLink? = null
    ) {
        val dialog = BottomSheetDialog(ctx)
        val v = View.inflate(ctx, R.layout.sheet_log_set, null)
        // formulář se posouvá uvnitř (jen když se nevejde), tlačítko Uložit je pevně dole (docs/adr/0188)
        dialog.setContentView(v)
        dialog.setOnShowListener {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.setBackgroundColor(Color.TRANSPARENT)
            dialog.behavior.skipCollapsed = true; dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            dialog.behavior.isDraggable = false   // posouvání formuláře ho nezavře (docs/adr/0159)
        }
        v.findViewById<View>(R.id.btnLogSetClose).setOnClickListener { dialog.dismiss() }

        // ── Pauza: během ní se předvyplní další série, pak stačí uložit (docs/adr/0163) ──
        val restPill = v.findViewById<View>(R.id.logRestPill)
        val restLabel = v.findViewById<TextView>(R.id.tvLogRestLabel)
        val restTime = v.findViewById<TextView>(R.id.tvLogRestTime)
        val restProgress = v.findViewById<View>(R.id.logRestProgress)
        val restMore = v.findViewById<TextView>(R.id.btnLogRestMore)
        val saveBtn = v.findViewById<TextView>(R.id.btnLogSetSave)
        val saveText = saveBtn.text.toString()
        var restAlive = rest != null
        fun mmss(ms: Long) = ((ms + 999) / 1000).let { s -> "${s / 60}:${String.format(Locale.US, "%02d", s % 60)}" }
        fun renderRest() {
            val link = rest
            val left = link?.left?.invoke()
            if (link == null || left == null) { restPill.visibility = View.GONE; saveBtn.text = saveText; return }
            restPill.visibility = View.VISIBLE
            if (left > 0) {
                restLabel.text = "PAUZA · PŘEDVYPLŇ A ULOŽ"
                restTime.text = mmss(left)
                restPill.backgroundTintList = ColorStateList.valueOf(ctx.getColor(R.color.brand_dark))
                restLabel.setTextColor(ctx.getColor(R.color.brand_accent_warm))
                restTime.setTextColor(ctx.getColor(R.color.brand_cream))
                restProgress.scaleX = (1f - left.toFloat() / link.total().coerceAtLeast(1L)).coerceIn(0f, 1f)
                restMore.visibility = View.VISIBLE
                restPill.contentDescription = "Pauza, zbývá ${mmss(left)}"
                saveBtn.text = "$saveText · ${mmss(left)}"
            } else {
                restLabel.text = "PAUZA SKONČILA"
                restTime.text = "Jdi na to"
                restPill.backgroundTintList = ColorStateList.valueOf(ctx.getColor(R.color.brand_accent_warm))
                restLabel.setTextColor(ctx.getColor(R.color.brand_dark))
                restTime.setTextColor(ctx.getColor(R.color.brand_dark))
                restProgress.scaleX = 1f
                restMore.visibility = View.GONE
                restPill.contentDescription = "Pauza skončila"
                saveBtn.text = saveText
            }
        }
        val restTick = object : Runnable {
            override fun run() { if (!restAlive) return; renderRest(); v.postDelayed(this, 500) }
        }
        restMore.setOnClickListener {
            rest?.onMore?.invoke()
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            renderRest()
        }
        dialog.setOnDismissListener { restAlive = false; v.removeCallbacks(restTick) }

        val range = Progression.repRange(exercise)
        val inc = Progression.increment(exercise)
        val bodyweight = inc == 0.0
        val lastToday = todaySets.maxByOrNull { it.createdAt }
        val lastWork = todaySets.filter { it.setKind == SetKind.WORK }.maxByOrNull { it.createdAt }
        val workW = lastWork?.weightKg ?: prefillWeight ?: 0.0
        val workR = lastWork?.reps ?: prefillReps ?: range.min
        val startW = workW
        val startR = workR

        v.findViewById<TextView>(R.id.tvLogSetTitle).text = exercise.name
        val tvSub = v.findViewById<TextView>(R.id.tvLogSetSub)

        // ── Náčiní (docs/adr/0028) ──
        val prefs = ctx.getSharedPreferences(RIG_PREFS, Context.MODE_PRIVATE)
        var rig: Rig? = Rig.resolve(exercise, prefs.getString("rig_${exercise.id}", null))
        val eqView = v.findViewById<EquipmentView>(R.id.equipmentView)
        val tvEq = v.findViewById<TextView>(R.id.tvEquipmentSummary)
        val chipsEq = v.findViewById<ChipGroup>(R.id.chipsEquipment)
        val boxEq = v.findViewById<View>(R.id.boxEquipment)
        boxEq.visibility = if (prefs.getBoolean(RIG_OPEN_KEY, false)) View.VISIBLE else View.GONE
        fun subText() = when {
            bodyweight -> "Váha = přidaná zátěž (vesta, kotouč); 0 = jen vlastní váha"
            rig != null -> rig!!.hint
            exercise.equipment == Equipment.DUMBBELL -> "Váha jedné jednoručky"
            exercise.equipment == Equipment.BARBELL -> "Celková váha včetně osy"
            else -> "Váha na stroji / kladce"
        } + " · ${todaySets.size + 1}. série" + (template?.let { " · ${WorkoutTemplates.label(it)}" } ?: "")
        tvSub.text = subText()
        val options = Rig.options(exercise)
        v.findViewById<View>(R.id.cardEquipment).visibility = if (rig == null) View.GONE else View.VISIBLE
        val dark = ctx.getColor(R.color.brand_dark); val cream = ctx.getColor(R.color.brand_cream)
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        if (options.size > 1) options.forEach { o ->
            chipsEq.addView(Chip(ctx).apply {
                id = View.generateViewId(); tag = o
                text = o.label; isCheckable = true; isCheckedIconVisible = false; isChecked = o == rig
                chipBackgroundColor = ColorStateList(states, intArrayOf(dark, ctx.getColor(R.color.brand_primary_alpha10)))
                setTextColor(ColorStateList(states, intArrayOf(cream, dark)))
                chipStrokeWidth = 0f
                textSize = 13f
            })
        } else chipsEq.visibility = View.GONE

        val etW = v.findViewById<EditText>(R.id.etWeight)
        val etR = v.findViewById<EditText>(R.id.etReps)
        val swSlow = v.findViewById<MaterialSwitch>(R.id.swLogSlow)
        swSlow.isChecked = lastToday?.slowEccentric ?: false
        val tvRir = v.findViewById<TextView>(R.id.tvRir)
        var rir = (lastToday?.rir ?: StrengthModel.DEFAULT_RIR).coerceIn(0, StrengthModel.MAX_RIR)
        val tvE = v.findViewById<TextView>(R.id.tvLogSetE1rm)
        val swLbs = v.findViewById<MaterialSwitch>(R.id.swLogLbs)
        swLbs.isChecked = prefs.getBoolean(LBS_KEY, false)
        val tvUnit = v.findViewById<TextView>(R.id.tvWeightUnit)
        /** Číslo v poli (kg, nebo lb při automatickém převodu). */
        fun typed() = etW.text.toString().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        /** Váha v kg – to se ukládá a počítá. */
        // Přesná váha v kg, když číslo v poli vzniklo převodem (ne psaním) – přepnutí tam a zpět nesmí váhu posunout
        var exactKg: Double? = null
        var settingText = false
        fun w() = if (swLbs.isChecked) exactKg ?: Lbs.toKg(typed()) else typed()
        fun shown(kg: Double) = if (swLbs.isChecked) Lbs.fromKg(kg) else kg
        fun r() = etR.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: 0
        /** Druh série (pracovní / rozehřívací / dojížděcí) – mění předvyplnění i to, jestli jde o rekord. */
        var kind = SetKind.WORK
        /** Dosavadní nejvyšší zvednutá váha cviku – rekord je jen nová vyšší váha (docs/adr/0197). */
        val prevBest = Progression.bestRecord(history.filter { it.exerciseId == exercise.id })?.second

        fun refreshEquipment() {
            val r = rig ?: return
            eqView.set(r, w())
            tvEq.text = RigMath.summary(r, w()) + if (boxEq.visibility == View.VISIBLE) "  ▴" else "  ▾"
        }
        // obrázek a volba náčiní jen na klepnutí (docs/adr/0207); kdo ho chce mít otevřený, zůstane mu
        tvEq.setOnClickListener {
            val open = boxEq.visibility != View.VISIBLE
            boxEq.visibility = if (open) View.VISIBLE else View.GONE
            prefs.edit().putBoolean(RIG_OPEN_KEY, open).apply()
            refreshEquipment()
        }
        chipsEq.setOnCheckedStateChangeListener { group, ids ->
            val chosen = ids.firstOrNull()?.let { group.findViewById<View>(it)?.tag as? Rig } ?: return@setOnCheckedStateChangeListener
            rig = chosen
            prefs.edit().putString("rig_${exercise.id}", chosen.name).apply()
            tvSub.text = subText()
            refreshEquipment()
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }

        fun refresh() {
            refreshEquipment()
            val probe = LoggedSet(day = 0, exerciseId = exercise.id, weightKg = w(), reps = r(), slowEccentric = swSlow.isChecked, rir = rir)
            val e1 = StrengthModel.setEstimate(probe)
            tvE.text = when {
                r() <= 0 -> "Zadej počet opakování"
                w() <= 0.0 && !bodyweight -> "Zadej váhu – obrázek ukáže, co naložit"
                w() <= 0.0 -> "${r()} opakování s vlastní vahou"
                e1 == null -> "Přes ${StrengthModel.MAX_REPS} opakování – do odhadu 1RM se nepočítá"
                kind != SetKind.WARMUP && Progression.isRecord(w(), prevBest) -> "Nejvyšší váha, co jsi zvedl – rekord 🏆 · odhad 1RM ${rm(e1)} kg"
                else -> ""   // odhad 1RM patří do Vývoje cviku, ne do zápisu (docs/adr/0207)
            }.let { if (swLbs.isChecked && typed() > 0.0) listOf("${plain(typed())} lb = ${kg(w())} kg", it).filter { t -> t.isNotEmpty() }.joinToString(" · ") else it }
            tvE.visibility = if (tvE.text.isEmpty()) View.GONE else View.VISIBLE
            tvUnit.text = if (swLbs.isChecked) "lb ⇄" else "kg ⇄"
            tvUnit.contentDescription = if (swLbs.isChecked) "Píšeš v librách, uloží se v kilogramech. Klepnutím přepneš na kilogramy"
                else "Kilogramy. Klepnutím přepneš na libry, uloží se v kilogramech"
            // bez váhy jde uložit jen cvik s vlastní vahou – „0 kg“ u osy/stroje je skoro vždy nedopsané pole
            v.findViewById<View>(R.id.btnLogSetSave).apply {
                isEnabled = r() > 0 && (bodyweight || w() > 0.0)
                alpha = if (isEnabled) 1f else 0.4f   // tmavé tlačítko jinak vypadá aktivně i bez váhy
            }
            tvRir.text = if (rir >= StrengthModel.MAX_RIR) "${StrengthModel.MAX_RIR}+" else rir.toString()
            v.findViewById<View>(R.id.btnRirMinus).alpha = if (rir > 0) 1f else 0.35f
            v.findViewById<View>(R.id.btnRirPlus).alpha = if (rir < StrengthModel.MAX_RIR) 1f else 0.35f
        }
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) { if (!settingText) exactKg = null; refresh() }
        }
        /** Nastaví pole programově; [exact] = přesná váha v kg, kterou číslo v librách zastupuje. */
        fun setWeight(text: String, exact: Double? = null) { settingText = true; etW.setText(text); settingText = false; exactKg = exact; refresh() }
        etW.setText(plain(shown(startW))); etR.setText(startR.toString())
        if (swLbs.isChecked) exactKg = startW
        etW.addTextChangedListener(watcher); etR.addTextChangedListener(watcher)
        swSlow.setOnCheckedChangeListener { _, _ -> refresh() }
        fun wStep() = if (swLbs.isChecked) Lbs.STEP else if (inc > 0.0) inc else 2.5
        v.findViewById<View>(R.id.btnWeightMinus).setOnClickListener { etW.setText(plain(if (swLbs.isChecked || inc <= 0.0) (typed() - wStep()).coerceAtLeast(0.0) else Progression.stepDown(exercise, typed(), inc))) }
        v.findViewById<View>(R.id.btnWeightPlus).setOnClickListener { etW.setText(plain(if (swLbs.isChecked || inc <= 0.0) typed() + wStep() else Progression.stepUp(exercise, typed(), inc))) }
        // přepnutí přepočítá číslo v poli, váha zůstane stejná
        swLbs.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean(LBS_KEY, on).apply()
            val kgNow = if (on) typed() else (exactKg ?: Lbs.toKg(typed()))
            if (on) setWeight(plain(Lbs.fromKg(kgNow)), exact = kgNow) else setWeight(plain(kgNow))
        }
        // jednotka u váhy přepíná kg ⇄ lb (docs/adr/0188); poprvé řekne, co se děje
        tvUnit.setOnClickListener {
            swLbs.toggle()
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(ctx, if (swLbs.isChecked) "Píšeš v librách – uloží se v kg" else "Zpátky v kilogramech", cz.uhk.macroflow.pokemon.skills.ui.GameToast.Kind.INFO, skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.STEEL)
        }
        v.findViewById<View>(R.id.btnRepsMinus).setOnClickListener { etR.setText((r() - 1).coerceAtLeast(1).toString()) }
        v.findViewById<View>(R.id.btnRepsPlus).setOnClickListener { etR.setText((r() + 1).toString()) }
        v.findViewById<View>(R.id.btnRirMinus).setOnClickListener { rir = (rir - 1).coerceAtLeast(0); refresh() }
        v.findViewById<View>(R.id.btnRirPlus).setOnClickListener { rir = (rir + 1).coerceAtMost(StrengthModel.MAX_RIR); refresh() }

        // ── Druh série: rozehřívací a dojížděcí jedou s menším procentem pracovní váhy ──
        // štítky (docs/adr/0185): víc najednou; „do selhání“ zároveň nastaví 0 opakování v rezervě
        // jedna řada dlaždic (docs/adr/0188): pomalé spouštění + štítky, linkové ikony místo emoji
        val tags = mutableSetOf<SetTag>()
        val toggles = v.findViewById<android.widget.LinearLayout>(R.id.rowSetToggles)
        toggles.addView(SetToggleTile.create(ctx, R.drawable.ic_line_hourglass, "pomalu",
            "Pomalé spouštění, negativní fáze asi 3 sekundy a déle", swSlow.isChecked) { on -> swSlow.isChecked = on })
        // „lehké“ a „do selhání“ říká už rezerva (3+ / 0) – dvakrát se na totéž neptáme (docs/adr/0207)
        listOf(SetTag.PAIN, SetTag.FORM).forEach { t ->
            toggles.addView(SetToggleTile.create(ctx, SetToggleTile.icon(t), SetToggleTile.shortLabel(t), "Štítek ${t.label}", false) { on ->
                if (on) tags += t else tags -= t
            })
        }
        val more = v.findViewById<TextView>(R.id.btnLogMore)
        fun showTags(open: Boolean) {
            toggles.visibility = if (open) View.VISIBLE else View.GONE
            more.text = "Bolest, technika, pomalu " + if (open) "▴" else "▾"
        }
        showTags(swSlow.isChecked)   // převzaté „pomalu“ z minulé série musí být vidět
        more.setOnClickListener { showTags(toggles.visibility != View.VISIBLE) }

        val chipsKind = v.findViewById<ChipGroup>(R.id.chipsSetKind)
        val po = ProgressiveOverload.paramsFor(exercise)
        SetKind.entries.forEach { k ->
            chipsKind.addView(Chip(ctx).apply {
                id = View.generateViewId(); tag = k
                text = when (k) {
                    SetKind.WORK -> k.label
                    SetKind.WARMUP -> "Rozehřátí"
                    SetKind.BACKOFF -> "Dojezd"
                }
                isCheckable = true; isCheckedIconVisible = false; isChecked = k == SetKind.WORK
                chipBackgroundColor = ColorStateList(states, intArrayOf(dark, ctx.getColor(R.color.brand_primary_alpha10)))
                setTextColor(ColorStateList(states, intArrayOf(cream, dark)))
                chipStrokeWidth = 0f
                textSize = 13f
            })
        }
        chipsKind.setOnCheckedStateChangeListener { group, ids ->
            val k = ids.firstOrNull()?.let { group.findViewById<View>(it)?.tag as? SetKind } ?: return@setOnCheckedStateChangeListener
            kind = k
            val step = if (inc > 0.0) inc else 0.0
            val (kw, kr) = when (k) {
                SetKind.WORK -> workW to workR
                SetKind.WARMUP -> ProgressiveOverload.warmupLoad(workW, step) to po.warmupReps
                SetKind.BACKOFF -> ProgressiveOverload.backoffLoad(workW, step) to po.backoffReps
            }
            if (!bodyweight) setWeight(plain(shown(kw)), exact = if (swLbs.isChecked) kw else null)
            etR.setText(kr.toString())
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        refresh()

        v.findViewById<View>(R.id.btnLogSetSave).setOnClickListener {
            val weight = w(); val reps = r()
            if (reps <= 0 || (!bodyweight && weight <= 0.0)) return@setOnClickListener
            val entity = WorkoutSetEntity(
                date = LocalDate.now().toString(), createdAt = System.currentTimeMillis(),
                exerciseId = exercise.id, weightKg = weight, reps = reps,
                slowEccentric = swSlow.isChecked, template = template, rir = rir, kind = kind.name,
                tags = SetTag.encode(if (rir == 0 && kind != SetKind.WARMUP) tags + SetTag.FAILURE else tags)
            )
            // rekord = nová nejvyšší váha, ne lepší odhad 1RM (docs/adr/0197)
            val isPr = kind != SetKind.WARMUP && Progression.isRecord(Progression.recordWeight(entity.toLogged()), prevBest)
            val act = ctx
            dialog.dismiss()
            v.rootView.performHapticFeedback(cz.uhk.macroflow.common.Haptics.CONFIRM)
            scope.launch {
                WorkoutRepository.log(ctx.applicationContext, entity)
                // oslava a trofej v Domově v Makrosvětě (docs/adr/0195, 0197)
                if (isPr && prevBest != null) {
                    val T = cz.uhk.macroflow.pokemon.home.Trophies
                    val part = T.bodyPart(exercise.primary)
                    val res = act.resources.getIdentifier(part.drawable(cz.uhk.macroflow.pokemon.home.Trophies.Tier.GOLD), "drawable", act.packageName)
                        .takeIf { it != 0 } ?: R.drawable.home_trophy_gold
                    cz.uhk.macroflow.pokemon.skills.ui.RecordPopup.show(act, exercise.name, "${kg(T.displayKg(weight))} kg × $reps",
                        "+${kg(T.displayKg(weight - prevBest))} kg proti minulému rekordu (${kg(T.displayKg(prevBest))} kg)", res,
                        "Trofej na tebe čeká doma v Makrosvětě.")
                }
            }
        }
        dialog.show()
        if (rest != null) v.post(restTick)
    }

    private const val RIG_PREFS = "EquipmentPrefs"
    /** Zvolené náčiní cviků („rig_<id>“) – čte i převod starých zápisů (docs/adr/0141). */
    fun rigPrefs(ctx: Context) = ctx.getSharedPreferences(RIG_PREFS, Context.MODE_PRIVATE)
    private const val LBS_KEY = "auto_lbs"
    private const val RIG_OPEN_KEY = "rig_picture_open"

    /** Kilogramy pro výpisy: nejvýš dvě desetinná místa, nuly na konci pryč (80 · 82,5 · 20,41). */
    fun kg(v: Double) = plain(v).replace('.', ',')

    /** Odhad 1RM na půl kila – „106,67 kg“ předstíralo přesnost, kterou odhad nemá. */
    fun rm(v: Double) = kg(Math.round(v * 2) / 2.0)
    private fun plain(v: Double) = String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
}
