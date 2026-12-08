package cz.uhk.macroflow.nutrition

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.snackbar.Snackbar
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.Premium
import cz.uhk.macroflow.common.SheetChrome
import cz.uhk.macroflow.dashboard.DailyStatus
import cz.uhk.macroflow.dashboard.MacroFlowEngine
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.ConsumedSnackEntity
import cz.uhk.macroflow.history.HistoryDay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * „Co jsem snědl“ (Snědeno › na hlavní stránce) – docs/adr/0161.
 * Nahoře tmavá karta dne (energie a makra s pruhy, stejně jako Historie), pak detail z etikety
 * a jídla po skupinách (snídaně, oběd …) v kartách. Položka se maže košem a jde vrátit („Zpět“).
 * Data se sledují živě, takže smazání i vrácení se hned promítne do součtů.
 */
class ConsumedFoodSheet : BottomSheetDialogFragment() {

    var onFoodDeleted: (() -> Unit)? = null

    private val db by lazy { AppDatabase.getDatabase(requireContext()) }
    private val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.sheet_consumed_food, container, false)

    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.let { d ->
            d.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.let { s ->
                s.layoutParams = s.layoutParams.apply { height = (resources.displayMetrics.heightPixels * 0.9f).toInt() }
            }
            SheetChrome.expand(d)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        SheetChrome.header(view, "Co jsem snědl", null, "DNES") { dismiss() }
        val box = view.findViewById<LinearLayout>(R.id.sheetFoodList)
        val app = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            db.consumedSnackDao().getConsumedByDate(today).collect { items ->
                val status = withContext(Dispatchers.IO) { MacroFlowEngine.calculateDailyStatusForDate(app, Date(), items) }
                if (isAdded) render(box, items, status)
            }
        }
    }

    private fun c(id: Int) = requireContext().getColor(id)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).roundToInt()

    private fun render(box: LinearLayout, items: List<ConsumedSnackEntity>, st: DailyStatus) {
        box.removeAllViews()
        box.addView(summaryCard(st))
        if (items.isEmpty()) {
            box.addView(TextView(requireContext()).apply {
                text = "Dnes zatím nic. Jídlo přidáš tlačítkem s miskou nahoře nebo ve Snackách."
                textSize = 13.5f; alpha = 0.65f; setTextColor(c(R.color.brand_dark)); gravity = Gravity.CENTER
                setPadding(dp(16), dp(32), dp(16), dp(16))
            })
            return
        }
        if (Premium.has(Premium.Feature.LABEL_DETAIL)) box.addView(labelDetailCard(LabelDetail.totals(items, st.target.calories.toFloat())))

        // jídla po skupinách, nejnovější nahoře
        val byTime = items.groupBy { it.time }
        MealRepeat.meals(items.map(MealRepeatRepository::toItem)).reversed().forEach { meal ->
            val used = mutableSetOf<Long>()
            val entries = meal.items.mapNotNull { it ->
                byTime[it.time]?.firstOrNull { e -> e.timestamp !in used && e.name == it.name }?.also { e -> used += e.timestamp }
            }.sortedByDescending { it.time }
            box.addView(mealCard(meal, entries))
        }
    }

    // ── Souhrn dne ──────────────────────────────────────────────────────────

    private fun summaryCard(st: DailyStatus): View {
        val ctx = requireContext()
        val t = st.target
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable().apply { cornerRadius = dp(24).toFloat(); setColor(c(R.color.brand_dark)) }
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        val top = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM }
        top.addView(TextView(ctx).apply {
            text = HistoryDay.fmt(st.eatenCal.roundToInt()); textSize = 34f; includeFontPadding = false
            setTextColor(c(R.color.brand_accent_warm)); typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
        })
        top.addView(TextView(ctx).apply {
            text = "z ${HistoryDay.fmt(t.calories.roundToInt())} kcal"; textSize = 13f; alpha = 0.75f
            setTextColor(c(R.color.brand_cream)); setPadding(dp(8), 0, 0, dp(4))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(TextView(ctx).apply {
            text = HistoryDay.kcalVerdict(st.eatenCal, t.calories, true); textSize = 12f
            setTextColor(c(R.color.brand_cream)); setTypeface(typeface, Typeface.BOLD); setPadding(0, 0, 0, dp(4))
        })
        card.addView(top)
        card.addView(bar(st.eatenCal, t.calories, "#E9B072", 10), LinearLayout.LayoutParams(-1, dp(10)).apply { topMargin = dp(8) })
        listOf(
            Triple("Bílkoviny", st.eatenP to t.protein, "#B5C47A"),
            Triple("Sacharidy", st.eatenS to t.carbs, "#E9B072"),
            Triple("Tuky", st.eatenT to t.fat, "#E8955A"),
            Triple("Vláknina", st.eatenFiber to t.fiber, "#D9D3B0")
        ).forEach { (label, v, color) ->
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(TextView(ctx).apply { text = label; textSize = 12.5f; setTextColor(Color.parseColor(color)) }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(TextView(ctx).apply {
                text = "${v.first.roundToInt()} / ${v.second.roundToInt()} g"; textSize = 12.5f
                setTextColor(c(R.color.brand_cream)); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            })
            card.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
            card.addView(bar(v.first, v.second, color, 6), LinearLayout.LayoutParams(-1, dp(6)).apply { topMargin = dp(4) })
        }
        return card
    }

    private fun bar(eaten: Double, target: Double, color: String, h: Int) = IntakeBarView(requireContext()).apply {
        this.color = Color.parseColor(color)
        set(0f, if (target > 0) (eaten / target).toFloat() else 0f)
    }

    // ── Jídlo a položky ─────────────────────────────────────────────────────

    private fun mealCard(meal: MealRepeat.Meal, entries: List<ConsumedSnackEntity>): View {
        val ctx = requireContext()
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        // hlavička jídla
        val head = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(20), dp(6), dp(8))
        }
        head.addView(TextView(ctx).apply {
            text = meal.label.uppercase(Locale("cs")); textSize = 10.5f; letterSpacing = 0.14f
            setTextColor(c(R.color.brand_accent_deep)); setTypeface(typeface, Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(TextView(ctx).apply {
            text = "${meal.kcal} kcal · ${meal.protein.roundToInt()} g B"; textSize = 11.5f
            setTextColor(c(R.color.brand_primary)); setTypeface(typeface, Typeface.BOLD)
        })
        wrap.addView(head)

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(22).toFloat(); setColor(c(R.color.profile_card)); setStroke(dp(1), c(R.color.brand_dark_alpha12))
            }
        }
        entries.forEachIndexed { i, e ->
            if (i > 0) card.addView(View(ctx).apply {
                setBackgroundColor(c(R.color.brand_dark_alpha10))
                layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { marginStart = dp(74) }
            })
            card.addView(itemRow(e))
        }
        wrap.addView(card)
        return wrap
    }

    private fun itemRow(e: ConsumedSnackEntity): View {
        val ctx = requireContext()
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(4), dp(10)); minimumHeight = dp(68)
        }
        row.addView(TextView(ctx).apply {
            text = e.time; gravity = Gravity.CENTER; textSize = 12.5f
            setTextColor(c(R.color.brand_dark)); typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            setBackgroundResource(R.drawable.bg_icon_tile)
            backgroundTintList = ColorStateList.valueOf(c(R.color.brand_primary_alpha20))
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        val info = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(8), 0) }
        info.addView(TextView(ctx).apply {
            text = e.name; textSize = 15f; maxLines = 2
            setTextColor(c(R.color.brand_dark)); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        info.addView(TextView(ctx).apply {
            text = listOfNotNull(
                e.grams?.let { "${it.roundToInt()} g" },
                "B ${e.p.roundToInt()} · S ${e.s.roundToInt()} · T ${e.t.roundToInt()}",
                e.salt?.takeIf { Premium.has(Premium.Feature.LABEL_DETAIL) }?.let { "sůl ${LabelDetail.grams(it)}" }
            ).joinToString(" · ")
            textSize = 12f; alpha = 0.65f; setTextColor(c(R.color.brand_dark))
        })
        row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(TextView(ctx).apply {
            text = "${e.calories}"; textSize = 16f; setTextColor(c(R.color.brand_dark))
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
        })
        row.addView(TextView(ctx).apply { text = " kcal"; textSize = 11f; alpha = 0.6f; setTextColor(c(R.color.brand_dark)) })
        row.addView(ImageButton(ctx).apply {
            setImageResource(R.drawable.ic_line_trash); contentDescription = "Smazat ${e.name}"
            background = null; setColorFilter(c(R.color.brand_accent_deep)); setPadding(dp(10), dp(10), dp(10), dp(10))
            setOnClickListener { delete(e, row) }
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        row.contentDescription = "${e.time} ${e.name}, ${e.calories} kcal"
        return row
    }

    /** Smazání s možností vrátit – záznam se vloží zpátky se stejným časem i id. */
    private fun delete(e: ConsumedSnackEntity, row: View) {
        row.performHapticFeedback(cz.uhk.macroflow.common.Haptics.CONFIRM)
        val app = requireContext().applicationContext
        val anchor = view ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            FoodLog.remove(app, e.timestamp)
            onFoodDeleted?.invoke()
            Snackbar.make(anchor, "${e.name} smazáno", Snackbar.LENGTH_LONG)
                .setBackgroundTint(app.getColor(R.color.brand_dark))
                .setTextColor(app.getColor(R.color.brand_cream))
                .setActionTextColor(app.getColor(R.color.brand_accent_warm))
                .setAction("ZPĚT") {
                    CoroutineScope(Dispatchers.IO).launch {
                        FoodLog.insert(app, e)
                        withContext(Dispatchers.Main) { onFoodDeleted?.invoke() }
                    }
                }
                .show()
        }
    }

    /** Detail z etikety (docs/adr/0155): sůl, cukry a nasycené tuky dne proti limitům WHO. */
    private fun labelDetailCard(totals: List<LabelDetail.Total>): View {
        val ctx = requireContext()
        val dark = c(R.color.brand_dark)
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                cornerRadius = dp(22).toFloat(); setColor(c(R.color.profile_card)); setStroke(dp(1), c(R.color.brand_dark_alpha12))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
        }
        card.addView(TextView(ctx).apply {
            text = "DETAIL Z ETIKETY"; textSize = 10.5f; letterSpacing = 0.14f
            setTypeface(typeface, Typeface.BOLD); setTextColor(c(R.color.brand_accent_deep))
        })
        totals.forEach { t ->
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(TextView(ctx).apply { text = t.kind.label; textSize = 13.5f; setTextColor(dark) }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(TextView(ctx).apply {
                text = (if (t.unknown) "neznámé" else LabelDetail.grams(t.grams)) + " / ${LabelDetail.grams(t.limit)}"; textSize = 13.5f
                setTextColor(if (t.over) Color.parseColor("#C0392B") else dark)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            })
            card.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
            card.addView(IntakeBarView(ctx).apply {
                color = if (t.over) Color.parseColor("#E07A5F") else Color.parseColor("#606C38")
                trackColor = c(R.color.brand_dark_alpha10)
                set(0f, t.ratio)
                contentDescription = "${t.kind.label}: ${LabelDetail.grams(t.grams)} z ${LabelDetail.grams(t.limit)}"
            }, LinearLayout.LayoutParams(-1, dp(6)).apply { topMargin = dp(4) })
        }
        val unknown = totals.maxOf { it.unknownItems }
        if (unknown > 0) card.addView(TextView(ctx).apply {
            text = "U $unknown ${if (unknown == 1) "položky" else "položek"} údaj chybí – součet může být vyšší."
            textSize = 11.5f; alpha = 0.6f; setTextColor(dark)
            setPadding(0, dp(8), 0, 0)
        })
        return card
    }
}
