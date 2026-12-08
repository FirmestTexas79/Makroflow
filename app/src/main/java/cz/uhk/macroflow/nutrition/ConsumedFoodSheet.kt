package cz.uhk.macroflow.nutrition

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.card.MaterialCardView
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.R
import cz.uhk.macroflow.data.ConsumedSnackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class ConsumedFoodSheet : BottomSheetDialogFragment() {

    var onFoodDeleted: (() -> Unit)? = null

    private val db by lazy { AppDatabase.getDatabase(requireContext()) }
    private val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.sheet_consumed_food, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (dialog as? com.google.android.material.bottomsheet.BottomSheetDialog)?.let { cz.uhk.macroflow.common.SheetChrome.expand(it) }
        cz.uhk.macroflow.common.SheetChrome.header(view, "Co jsem snědl", null, "DNES") { dismiss() }

        loadAndDisplay(view)
    }

    private fun loadAndDisplay(view: View) {
        val container = view.findViewById<LinearLayout>(R.id.sheetFoodList)
        val tvTotalKcal = view.findViewById<TextView>(R.id.tvSheetTotalKcal)
        // Opraveno na tvSheetEmpty podle tvého XML
        val tvEmpty = view.findViewById<TextView>(R.id.tvSheetEmpty)

        lifecycleScope.launch {
            val (items, targetKcal) = withContext(Dispatchers.IO) {
                db.consumedSnackDao().getConsumedByDate(today).first() to
                    runCatching { cz.uhk.macroflow.dashboard.MacroCalculator.calculateForDate(requireContext().applicationContext, Date()).calories.toFloat() }.getOrDefault(2000f)
            }

            container.removeAllViews()

            if (items.isEmpty()) {
                tvEmpty.visibility = View.VISIBLE
                tvTotalKcal.text = "0 kcal"
                return@launch
            }

            tvEmpty.visibility = View.GONE

            // Výpočet celkových kalorií (Makra v hlavičce tvé XML teď nemá, tak je nepřiřazujeme)
            val totalKcal = items.sumOf { it.calories }
            tvTotalKcal.text = "$totalKcal kcal"
            fun g(v: Double) = v.toInt()
            cz.uhk.macroflow.common.SheetChrome.header(view, "Co jsem snědl",
                "${cz.uhk.macroflow.history.HistoryDay.fmt(totalKcal)} z ${cz.uhk.macroflow.history.HistoryDay.fmt(targetKcal.toInt())} kcal · B ${g(items.sumOf { it.p.toDouble() })} g · S ${g(items.sumOf { it.s.toDouble() })} g · T ${g(items.sumOf { it.t.toDouble() })} g",
                "DNES") { dismiss() }

            if (cz.uhk.macroflow.common.Premium.has(cz.uhk.macroflow.common.Premium.Feature.LABEL_DETAIL))
                container.addView(labelDetailCard(LabelDetail.totals(items, targetKcal)))

            // po jídlech (snídaně, oběd …), nejnovější nahoře – stejné dělení jako Historie
            val byTs = items.groupBy { it.time }
            MealRepeat.meals(items.map(MealRepeatRepository::toItem)).reversed().forEach { meal ->
                container.addView(TextView(requireContext()).apply {
                    text = "${meal.label.uppercase(java.util.Locale("cs"))}  ·  ${meal.time.ifEmpty { "–" }}  ·  ${meal.kcal} kcal"
                    textSize = 10.5f; letterSpacing = 0.12f
                    setTextColor(requireContext().getColor(R.color.brand_accent_deep))
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    val d = resources.displayMetrics.density
                    setPadding((24 * d).toInt(), (14 * d).toInt(), (24 * d).toInt(), (2 * d).toInt())
                })
                val used = mutableSetOf<Long>()
                meal.items.sortedByDescending { it.time }.forEach { item ->
                    val e = byTs[item.time]?.firstOrNull { it.timestamp !in used && it.name == item.name } ?: return@forEach
                    used += e.timestamp
                    container.addView(buildFoodRow(e, container, view))
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildFoodRow(
        consumed: ConsumedSnackEntity,
        container: LinearLayout,
        rootView: View
    ): View {
        val view = layoutInflater.inflate(R.layout.item_consumed_food, container, false)
        val card = view.findViewById<MaterialCardView>(R.id.cardConsumed)

        view.findViewById<TextView>(R.id.tvItemName).text = consumed.name
        view.findViewById<TextView>(R.id.tvItemTime).text = consumed.time
        view.findViewById<TextView>(R.id.tvItemKcal).text = "${consumed.calories} kcal"
        view.findViewById<TextView>(R.id.tvItemSub).text =
            "B: ${consumed.p.toInt()}g  •  S: ${consumed.s.toInt()}g  •  T: ${consumed.t.toInt()}g" +
                (consumed.salt?.takeIf { cz.uhk.macroflow.common.Premium.has(cz.uhk.macroflow.common.Premium.Feature.LABEL_DETAIL) }
                    ?.let { "  •  sůl ${LabelDetail.grams(it)}" } ?: "")

        var startX = 0f
        val deleteThreshold = -350f
        val baseColor = requireContext().getColor(R.color.brand_cream)
        val deleteColorHint = Color.parseColor("#FFF0F0")

        card.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaX = event.rawX - startX
                    if (deltaX < 0) {
                        v.translationX = deltaX.coerceAtLeast(-500f)
                        val progress = (Math.abs(deltaX) / Math.abs(deleteThreshold)).coerceIn(0f, 1f)
                        card.setCardBackgroundColor(blendColors(baseColor, deleteColorHint, progress))

                        if (progress > 0.8f) {
                            card.strokeColor = Color.parseColor("#EF5350")
                        } else {
                            card.setStrokeColor(android.content.res.ColorStateList.valueOf(requireContext().getColor(R.color.brand_dark_alpha10)))
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (v.translationX < deleteThreshold) {
                        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        animateDelete(card, consumed, container, rootView)
                    } else {
                        v.animate().translationX(0f).setDuration(250).start()
                        card.setCardBackgroundColor(baseColor)
                        card.setStrokeColor(android.content.res.ColorStateList.valueOf(requireContext().getColor(R.color.brand_dark_alpha10)))
                    }
                    true
                }
                else -> false
            }
        }
        return view
    }

    /** Detail z etikety (docs/adr/0155): sůl, cukry a nasycené tuky dne proti limitům WHO. */
    private fun labelDetailCard(totals: List<LabelDetail.Total>): View {
        val ctx = requireContext()
        val d = resources.displayMetrics.density
        fun px(v: Float) = (v * d).toInt()
        val dark = ctx.getColor(R.color.brand_dark)
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16f), px(12f), px(16f), px(12f))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 18 * d; setColor(Color.WHITE); setStroke(px(1f), ctx.getColor(R.color.brand_dark_alpha10))
            }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = px(12f)
            }
        }
        card.addView(TextView(ctx).apply {
            text = "DETAIL Z ETIKETY"; textSize = 10.5f; letterSpacing = 0.12f; setTypeface(typeface, android.graphics.Typeface.BOLD); setTextColor(dark); alpha = 0.7f
        })
        totals.forEach { t ->
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(TextView(ctx).apply {
                text = t.kind.label; textSize = 14f; setTextColor(dark); setTypeface(typeface, android.graphics.Typeface.BOLD)
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(TextView(ctx).apply {
                text = (if (t.unknown) "neznámé" else LabelDetail.grams(t.grams)) + " / ${LabelDetail.grams(t.limit)}"; textSize = 14f
                setTextColor(if (t.over) Color.parseColor("#C0392B") else dark)
            })
            card.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = px(8f) })
            card.addView(IntakeBarView(ctx).apply {
                color = Color.parseColor("#606C38"); trackColor = ctx.getColor(R.color.brand_dark_alpha10)
                set(0f, t.ratio)
                contentDescription = "${t.kind.label}: ${LabelDetail.grams(t.grams)} z ${LabelDetail.grams(t.limit)}"
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(6f)).apply { topMargin = px(4f) })
        }
        val unknown = totals.maxOf { it.unknownItems }
        if (unknown > 0) card.addView(TextView(ctx).apply {
            text = "U $unknown ${if (unknown == 1) "položky" else "položek"} údaj chybí – součet může být vyšší."
            textSize = 11.5f; alpha = 0.6f; setTextColor(dark)
            setPadding(0, px(8f), 0, 0)
        })
        return card
    }

    private fun animateDelete(card: View, consumed: ConsumedSnackEntity, container: LinearLayout, rootView: View) {
        card.animate()
            .translationX(-card.width.toFloat())
            .alpha(0f)
            .setDuration(300)
            .withEndAction {
                lifecycleScope.launch(Dispatchers.IO) {
                    db.consumedSnackDao().deleteConsumedByTimestamp(consumed.timestamp)
                    if (cz.uhk.macroflow.data.FirebaseRepository.isLoggedIn) {
                        try {
                            cz.uhk.macroflow.data.FirebaseRepository.deleteConsumedSnack(consumed.timestamp)
                        } catch (e: Exception) { }
                    }
                    withContext(Dispatchers.Main) {
                        container.removeView(card)
                        onFoodDeleted?.invoke()
                        loadAndDisplay(rootView)
                    }
                }
            }.start()
    }

    private fun blendColors(c1: Int, c2: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val a = (Color.alpha(c1) * inv + Color.alpha(c2) * ratio).toInt()
        val r = (Color.red(c1)   * inv + Color.red(c2)   * ratio).toInt()
        val g = (Color.green(c1) * inv + Color.green(c2) * ratio).toInt()
        val b = (Color.blue(c1)  * inv + Color.blue(c2)  * ratio).toInt()
        return Color.argb(a, r, g, b)
    }
}