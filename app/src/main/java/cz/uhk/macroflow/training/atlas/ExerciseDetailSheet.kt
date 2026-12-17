package cz.uhk.macroflow.training.atlas

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.os.bundleOf
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import cz.uhk.macroflow.R
import cz.uhk.macroflow.training.body.BodyMapView
import cz.uhk.macroflow.training.exercises.Exercise
import cz.uhk.macroflow.training.exercises.ExerciseLibrary

/**
 * Detail cviku (docs/adr/0019): zapojené partie na postavě + latinsky, provedení krok za krokem,
 * tipy a časté chyby. Data z [ExerciseLibrary]. Nahoře tréninkový deník (docs/adr/0023).
 */
class ExerciseDetailSheet : BottomSheetDialogFragment() {

    companion object {
        private const val ARG_ID = "exercise"
        private const val TAG = "ExerciseDetailSheet"

        fun show(fm: FragmentManager, exerciseId: String) {
            if (fm.findFragmentByTag(TAG) != null) return
            ExerciseDetailSheet().apply { arguments = bundleOf(ARG_ID to exerciseId) }.show(fm, TAG)
        }
    }

    private val dp get() = resources.displayMetrics.density

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.sheet_exercise_detail, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val e = ExerciseLibrary.byId(requireArguments().getString(ARG_ID).orEmpty())
        if (e == null) { dismiss(); return }
        view.findViewById<View>(R.id.btnCloseExercise).setOnClickListener { dismiss() }

        view.findViewById<TextView>(R.id.tvExBadge).text = e.equipment.label.uppercase()
        view.findViewById<TextView>(R.id.tvExTitle).text = e.name
        view.findViewById<TextView>(R.id.tvExSubtitle).text = "${e.alias} · ${e.levelLabel} · pauza ${cz.uhk.macroflow.training.exercises.RestTimes.label(cz.uhk.macroflow.training.exercises.RestTimes.seconds(e.id))}"

        bindMuscles(view, e)
        cz.uhk.macroflow.training.log.WorkoutLogSection(this, view, e).start()
        bindPlan(view, e)
        cz.uhk.macroflow.training.figure.ExerciseFigures.BY_ID[e.id]?.let { ill ->
            view.findViewById<View>(R.id.cardExFigure).visibility = View.VISIBLE
            view.findViewById<cz.uhk.macroflow.training.figure.ExerciseFigureView>(R.id.exFigure).set(ill, e.primary, e.secondary)
        }
        fillNumbered(view.findViewById(R.id.llExSteps), e.steps)
        fillBullets(view.findViewById(R.id.llExTips), e.tips, R.drawable.ic_check_circle, R.color.brand_primary)
        fillBullets(view.findViewById(R.id.llExMistakes), e.mistakes, R.drawable.ic_close, R.color.exercise_mistake)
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
        }
    }

    private fun bindMuscles(view: View, e: Exercise) {
        val ctx = requireContext()
        val cream = ContextCompat.getColor(ctx, R.color.brand_cream)
        val warm = ContextCompat.getColor(ctx, R.color.brand_accent_warm)
        val body = view.findViewById<BodyMapView>(R.id.exBody).apply {
            // Tmavá karta: tlumená postava, zapojené partie teplou barvou.
            baseColor = Color.parseColor("#3A4A26")
            idleMuscleColor = Color.parseColor("#4E5E37")
            captionColor = ColorUtils.setAlphaComponent(cream, 0x99)
            setIntensities(AtlasFormat.exerciseIntensities(e), warm, animate = false)
        }
        val legend = view.findViewById<LinearLayout>(R.id.llExLegend)
        listOf(
            "hlavní: " + e.primary.joinToString(", ") { it.label } to warm,
            "pomáhá" to ColorUtils.blendARGB(body.idleMuscleColor, warm, 0.35f + 0.65f * 0.5f)
        ).filter { it.first != "pomáhá" || e.secondary.isNotEmpty() }.forEach { (label, c) ->
            legend.addView(View(ctx).apply {
                background = GradientDrawable().apply { cornerRadius = 3 * dp; setColor(c) }
                layoutParams = LinearLayout.LayoutParams((12 * dp).toInt(), (12 * dp).toInt()).apply { marginStart = (10 * dp).toInt() }
            })
            legend.addView(TextView(ctx).apply {
                text = label; textSize = 11f; setTextColor(ColorUtils.setAlphaComponent(cream, 0xCC))
                setPadding((4 * dp).toInt(), 0, 0, 0)
            })
        }

        view.findViewById<TextView>(R.id.tvExPrimary).text = e.latinPrimary.joinToString("\n") { "• $it" }
        val secondary = view.findViewById<TextView>(R.id.tvExSecondary)
        if (e.latinSecondary.isEmpty()) {
            secondary.visibility = View.GONE
            view.findViewById<View>(R.id.tvExSecondaryLabel).visibility = View.GONE
        } else secondary.text = e.latinSecondary.joinToString("\n") { "• $it" }
    }

    // ── Atlas → trénink (docs/adr/0134): vlastní pauza cviku a přidání do šablon ──

    private fun bindPlan(view: View, e: Exercise) {
        val ll = view.findViewById<LinearLayout>(R.id.llExPlan) ?: return
        val ctx = requireContext()
        val app = ctx.applicationContext
        val dark = ContextCompat.getColor(ctx, R.color.brand_dark)
        val accent = ContextCompat.getColor(ctx, R.color.brand_primary)
        val RT = cz.uhk.macroflow.training.exercises.RestTimes
        val AS = cz.uhk.macroflow.common.AppSettings
        val subtitle = view.findViewById<TextView>(R.id.tvExSubtitle)
        ll.removeAllViews()

        // pauza: velké číslo, −/+ 15 s, návrat na doporučenou
        ll.addView(TextView(ctx).apply { text = "PAUZA MEZI SÉRIEMI"; textSize = 11f; letterSpacing = 0.12f; setTextColor(dark); alpha = 0.6f })
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val value = TextView(ctx).apply { textSize = 30f; setTypeface(android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.NORMAL)); setTextColor(dark) }
        val note = TextView(ctx).apply { textSize = 12f; setTextColor(dark); alpha = 0.7f }
        val texts = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; addView(value); addView(note) }
        row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        fun clock(s: Int) = "${s / 60}:${String.format(java.util.Locale.US, "%02d", s % 60)}"
        lateinit var render: () -> Unit
        fun stepBtn(label: String, desc: String, delta: Int) = com.google.android.material.button.MaterialButton(ctx, null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = label; contentDescription = desc; minWidth = 0; minimumWidth = 0
            setPadding((12 * dp).toInt(), 0, (12 * dp).toInt(), 0)
            setTextColor(dark); strokeColor = android.content.res.ColorStateList.valueOf(ColorUtils.setAlphaComponent(dark, 0x40))
            setOnClickListener {
                AS.setCustomRest(app, e.id, RT.step(AS.restSecondsFor(app, e.id), delta))
                performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                render()
            }
        }
        row.addView(stepBtn("−15 s", "Zkrátit pauzu o 15 sekund", -RT.STEP), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = (6 * dp).toInt() })
        row.addView(stepBtn("+15 s", "Prodloužit pauzu o 15 sekund", RT.STEP))
        ll.addView(row)
        val reset = TextView(ctx).apply {
            text = "↺ Vrátit doporučenou"; textSize = 13f; setTextColor(accent)
            setPadding(0, (6 * dp).toInt(), 0, (2 * dp).toInt())
            setOnClickListener { AS.setCustomRest(app, e.id, null); render() }
        }
        ll.addView(reset)
        render = {
            val custom = AS.customRest(app, e.id)
            val now = AS.restSecondsFor(app, e.id)
            val rec = RT.seconds(e.id)
            val global = AS.restSeconds(app)
            value.text = clock(now)
            note.text = when {
                custom != null -> "vlastní · doporučeno ${RT.label(rec)}"
                global > 0 -> "pevná z nastavení · doporučeno ${RT.label(rec)}"
                else -> "doporučená pro tenhle cvik"
            }
            reset.visibility = if (custom != null) View.VISIBLE else View.GONE
            subtitle.text = "${e.alias} · ${e.levelLabel} · pauza ${RT.label(now)}"
        }
        render()

        // šablony: čip pro každý den A/B, ✓ = cvik v ní je, ★ = kam se nejvíc hodí
        ll.addView(TextView(ctx).apply {
            text = "PŘIDAT DO TRÉNINKU"; textSize = 11f; letterSpacing = 0.12f; setTextColor(dark); alpha = 0.6f
            setPadding(0, (14 * dp).toInt(), 0, 0)
        })
        val WT = cz.uhk.macroflow.training.log.WorkoutTemplates
        val best = WT.bestKind(e.primary)
        ll.addView(TextView(ctx).apply {
            text = (best?.let { "Nejvíc se hodí do ${it.label}. " } ?: "") + "Klepnutím přidáš na konec šablony, znovu odebereš."
            textSize = 12f; setTextColor(dark); alpha = 0.7f
        })
        val group = com.google.android.material.chip.ChipGroup(ctx).apply { chipSpacingHorizontal = (6 * dp).toInt(); chipSpacingVertical = 0 }
        ll.addView(group)
        val repo = cz.uhk.macroflow.training.log.WorkoutRepository
        val scope = viewLifecycleOwner.lifecycleScope
        fun renderChips(templates: Map<String, List<String>>) {
            group.removeAllViews()
            WT.KEYS.forEach { key ->
                val has = e.id in templates[key].orEmpty()
                val star = WT.parse(key)?.first == best
                group.addView(com.google.android.material.chip.Chip(ctx).apply {
                    text = (if (has) "✓ " else "") + WT.label(key) + (if (star && !has) " ★" else "")
                    contentDescription = WT.label(key) + if (has) ", cvik je v šabloně" else ""
                    chipBackgroundColor = android.content.res.ColorStateList.valueOf(
                        if (has) dark else ContextCompat.getColor(ctx, R.color.brand_primary_alpha10))
                    setTextColor(if (has) ContextCompat.getColor(ctx, R.color.brand_cream) else dark)
                    chipStrokeWidth = if (star && !has) 1.5f * dp else 0f
                    chipStrokeColor = android.content.res.ColorStateList.valueOf(accent)
                    setOnClickListener {
                        scope.launch {
                            val ids = repo.templateIds(app, key)
                            val next = WT.toggle(ids, e.id)
                            repo.saveTemplate(app, key, next)
                            cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(ctx, if (e.id in next) "${e.name} → ${WT.label(key)}" else "${e.name} odebrán z ${WT.label(key)}", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.STEEL)
                            renderChips(templates + (key to next))
                        }
                    }
                })
            }
        }
        scope.launch { renderChips(WT.KEYS.associateWith { repo.templateIds(app, it) }) }
    }

    private fun fillNumbered(ll: LinearLayout, items: List<String>) {
        val ctx = requireContext()
        items.forEachIndexed { i, text ->
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, (10 * dp).toInt(), 0, 0)
            }
            row.addView(TextView(ctx).apply {
                this.text = (i + 1).toString()
                gravity = Gravity.CENTER
                textSize = 12f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(ContextCompat.getColor(ctx, R.color.brand_cream))
                setBackgroundResource(R.drawable.bg_step_number)
                layoutParams = LinearLayout.LayoutParams((24 * dp).toInt(), (24 * dp).toInt())
            })
            row.addView(bodyText(text))
            ll.addView(row)
        }
    }

    private fun fillBullets(ll: LinearLayout, items: List<String>, icon: Int, tint: Int) {
        val ctx = requireContext()
        items.forEach { text ->
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, (10 * dp).toInt(), 0, 0)
            }
            row.addView(ImageView(ctx).apply {
                setImageResource(icon)
                imageTintList = ContextCompat.getColorStateList(ctx, tint)
                layoutParams = LinearLayout.LayoutParams((20 * dp).toInt(), (20 * dp).toInt()).apply { topMargin = (1 * dp).toInt() }
            })
            row.addView(bodyText(text))
            ll.addView(row)
        }
    }

    private fun bodyText(s: String) = TextView(requireContext()).apply {
        text = s
        textSize = 14f
        setLineSpacing(2 * dp, 1f)
        setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_dark))
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = (12 * dp).toInt() }
    }
}
