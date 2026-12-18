package cz.uhk.macroflow.dashboard

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.SheetChrome
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.energy.AdaptiveExpenditure
import cz.uhk.macroflow.energy.CalorieExplain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * „Jak jsem to spočítal“ (docs/adr/0202): panel s rozpadem dnešního cíle kalorií. Otevírá se klepnutím
 * na kalorie v přehledu dne. Čísla počítá [CalorieExplain], tady je jen vzhled:
 * pruh složek výdeje, řádky s vysvětlením, korekce podle tvých dat a výsledný cíl.
 */
class CalorieExplainSheet(private val fragment: Fragment) {

    private val ctx = fragment.requireContext()
    private fun c(id: Int) = ContextCompat.getColor(ctx, id)
    private fun dp(v: Float) = (v * ctx.resources.displayMetrics.density).roundToInt()

    /** Barvy složek výdeje – stejné v pruhu i u řádků. */
    private val partColors by lazy {
        listOf(c(R.color.brand_dark), c(R.color.brand_primary), c(R.color.brand_accent_warm),
            c(R.color.brand_accent_deep), 0xFFC9B98A.toInt())
    }

    fun show() {
        val dialog = BottomSheetDialog(ctx)
        val root = LayoutInflater.from(ctx).inflate(R.layout.sheet_calorie_explain, null)
        val box = root.findViewById<LinearLayout>(R.id.llExplain)
        dialog.setContentView(root)
        SheetChrome.expand(dialog)
        SheetChrome.header(root, "Jak jsem to spočítal", "Z čeho se skládá tvůj dnešní cíl kalorií", "DENNÍ CÍL") { dialog.dismiss() }
        dialog.show()
        // vysoký panel (SheetChrome.expand si bere OnShowListener, proto výška až po show)
        dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.let { s ->
            s.layoutParams = s.layoutParams.apply { height = (ctx.resources.displayMetrics.heightPixels * 0.9f).toInt() }
        }

        fragment.viewLifecycleOwner.lifecycleScope.launch {
            val rows = withContext(Dispatchers.IO) { load() }
            if (!fragment.isAdded) return@launch
            if (rows == null) {
                box.addView(text("Výpočet se nepodařilo načíst. Zkus to za chvíli znovu.", 14f, c(R.color.brand_primary)))
                return@launch
            }
            render(box, rows)
        }
    }

    private fun load(): List<CalorieExplain.Row>? = runCatching {
        val app = ctx.applicationContext
        val r = MacroCalculator.calculate(app)
        val b = r.basis ?: return null
        val e = r.expenditure ?: return null
        val today = LocalDate.now().toString()
        val a = AppDatabase.getDatabase(app).adaptiveTdeeDao().getLatestOnOrBeforeSync(today)
            ?.takeIf { ChronoUnit.DAYS.between(LocalDate.parse(it.date), LocalDate.now()) <= 14 }
        CalorieExplain.explain(CalorieExplain.Input(
            person = b.person, goal = b.goal, lifestyle = b.lifestyle, exercises = b.exercises, breakdown = e,
            stepsRecorded = b.stepsRecorded, isToday = b.isToday, finalTargetKcal = r.calories, trendWeight = b.trendWeight,
            adaptive = a?.let {
                CalorieExplain.Adaptive(it.status == AdaptiveExpenditure.Status.OK.name, it.factor, it.weighIns, it.loggedDays, it.weightChangeKgPerWeek)
            }
        ))
    }.getOrNull()

    private fun render(box: LinearLayout, rows: List<CalorieExplain.Row>) {
        val parts = rows.filter { it.kind == CalorieExplain.Kind.PART }

        // ── pruh složek výdeje ──
        box.addView(text("VÝDEJ PODLE ROVNIC", 10.5f, c(R.color.brand_accent_deep), bold = true).apply { letterSpacing = 0.14f },
            lp(top = 4f))
        val bar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            clipToOutline = true
            background = GradientDrawable().apply { cornerRadius = dp(8f).toFloat(); setColor(c(R.color.brand_dark_alpha05)) }
            outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
        }
        parts.forEachIndexed { i, p ->
            if (p.kcal > 0) bar.addView(View(ctx).apply { setBackgroundColor(partColors[i % partColors.size]) },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, p.kcal.toFloat()))
        }
        box.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(16f)).apply { topMargin = dp(8f) })

        // ── složky ──
        val card1 = card()
        parts.forEachIndexed { i, p -> card1.addView(row(p, partColors[i % partColors.size], signed = false)) }
        rows.firstOrNull { it.kind == CalorieExplain.Kind.SUBTOTAL }?.let { card1.addView(divider()); card1.addView(row(it, null, signed = false, strong = true)) }
        box.addView(card1, lp(top = 12f))

        // ── korekce a výdej ──
        val total = rows.indexOfFirst { it.kind == CalorieExplain.Kind.TOTAL }
        val card2 = card()
        rows.subList(rows.indexOfFirst { it.kind == CalorieExplain.Kind.SUBTOTAL } + 1, total).forEach { card2.addView(row(it, null, signed = true)) }
        card2.addView(divider())
        card2.addView(row(rows[total], null, signed = false, strong = true))
        box.addView(card2, lp(top = 10f))

        // ── cíl ──
        val card3 = card()
        rows.subList(total + 1, rows.size).filter { it.kind == CalorieExplain.Kind.ADJUST }.forEach { card3.addView(row(it, null, signed = true)) }
        box.addView(card3, lp(top = 10f))

        rows.lastOrNull { it.kind == CalorieExplain.Kind.TARGET }?.let { t ->
            val goal = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18f), dp(16f), dp(18f), dp(16f))
                background = GradientDrawable().apply { cornerRadius = dp(22f).toFloat(); setColor(c(R.color.brand_dark)) }
            }
            goal.addView(text("DENNÍ CÍL", 10.5f, c(R.color.brand_accent_warm), bold = true).apply { letterSpacing = 0.14f })
            goal.addView(text("${CalorieExplain.thousands(t.kcal)} kcal", 30f, c(R.color.brand_cream), black = true))
            goal.addView(text("Čísla jsou odhad. Čím častěji se vážíš a zapisuješ jídlo, tím přesněji výdej upravím podle tebe.",
                12.5f, c(R.color.brand_cream)).apply { alpha = 0.75f; setPadding(0, dp(4f), 0, 0) })
            box.addView(goal, lp(top = 12f))
        }
    }

    // ── stavební kousky ──

    private fun card() = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16f), dp(6f), dp(16f), dp(6f))
        background = GradientDrawable().apply { cornerRadius = dp(20f).toFloat(); setColor(c(R.color.brand_dark_alpha05)) }
    }

    private fun row(r: CalorieExplain.Row, dot: Int?, signed: Boolean, strong: Boolean = false): View {
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(10f), 0, dp(10f)) }
        val top = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        if (dot != null) top.addView(View(ctx).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(dot) }
        }, LinearLayout.LayoutParams(dp(10f), dp(10f)).apply { marginEnd = dp(8f) })
        top.addView(text(r.label, if (strong) 16f else 15f, c(R.color.brand_dark), black = strong, bold = !strong),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val v = if (signed) when { r.kcal > 0 -> "+${CalorieExplain.thousands(r.kcal)}"; r.kcal < 0 -> "−${CalorieExplain.thousands(abs(r.kcal))}"; else -> "0" }
            else CalorieExplain.thousands(r.kcal)
        top.addView(text("$v kcal", if (strong) 16f else 15f,
            if (signed && r.kcal < 0) c(R.color.brand_accent_deep) else c(R.color.brand_dark), black = true))
        col.addView(top)
        if (!strong || r.kind != CalorieExplain.Kind.SUBTOTAL) col.addView(text(r.note, 12.5f, c(R.color.brand_primary)).apply {
            alpha = 0.85f; setPadding(if (dot != null) dp(18f) else 0, dp(3f), 0, 0)
        })
        return col
    }

    private fun divider() = View(ctx).apply { setBackgroundColor(c(R.color.brand_dark_alpha10)) }.also {
        it.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1f))
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false, black: Boolean = false) = TextView(ctx).apply {
        text = s; textSize = size; setTextColor(color)
        typeface = when { black -> Typeface.create("sans-serif-black", Typeface.NORMAL); bold -> Typeface.create("sans-serif-medium", Typeface.BOLD); else -> Typeface.DEFAULT }
    }

    private fun lp(top: Float) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(top) }
}
