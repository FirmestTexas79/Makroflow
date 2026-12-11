package cz.uhk.macroflow.nutrition

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import com.google.android.material.bottomsheet.BottomSheetDialog
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.SheetChrome
import cz.uhk.macroflow.nutrition.MealRepeat.Group
import cz.uhk.macroflow.nutrition.MealRepeat.Item
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Zopakovat jídlo – úprava před zápisem (docs/adr/0156). Jídlo se rozepíše na suroviny
 * a jejich váhy (složená jídla na své suroviny), každou jde změnit nebo odebrat.
 * Položky bez známé váhy (zapsané před v46) se upravují v porcích.
 * [onLog] dostane upravené položky; zápis (a „Zpět“) řeší volající.
 */
class RepeatEditSheet(
    private val ctx: Context,
    private val title: String,
    items: List<Item>,
    /** Jen u uložené šablony: uloží upravené suroviny zpět do šablony (tlačítko „Uložit změny do šablony“). */
    private val onSaveTemplate: ((List<Item>) -> Unit)? = null,
    /** Jen u uložené šablony: tlačítko „Smazat šablonu“ (volající se ještě zeptá). */
    private val onDeleteTemplate: (() -> Unit)? = null,
    private val onLog: (List<Item>) -> Unit
) {
    private val groups = MealRepeat.groups(items).toMutableList()
    /** Jídlo, jak bylo uložené/zapsané – z něj se počítá „Kolik sníš“ (jídlo z lednice, docs/adr/0166). */
    private val base = groups.toList()
    private var fraction = 1f
    private lateinit var dialog: BottomSheetDialog
    private lateinit var box: LinearLayout
    private lateinit var root: View

    private fun c(id: Int) = ContextCompat.getColor(ctx, id)
    private fun dp(v: Int) = (v * ctx.resources.displayMetrics.density).roundToInt()

    fun show() {
        dialog = BottomSheetDialog(ctx)
        root = LayoutInflater.from(ctx).inflate(R.layout.sheet_repeat_edit, null)
        box = root.findViewById(R.id.llEditGroups)
        dialog.setContentView(root)
        // vysoký panel, aby se vešlo víc surovin; zavírá se křížkem (tah by zahodil úpravy)
        dialog.setOnShowListener {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.let { s ->
                s.layoutParams = s.layoutParams.apply { height = (ctx.resources.displayMetrics.heightPixels * 0.88f).toInt() }
            }
        }
        SheetChrome.expand(dialog, draggable = false)
        SheetChrome.header(root, title, "Uprav množství nebo něco odeber, pak přidej na dnešek.", "ZOPAKOVAT JÍDLO") { dialog.dismiss() }
        root.findViewById<View>(R.id.btnEditLog).setOnClickListener {
            val out = MealRepeat.items(groups)
            if (out.isEmpty()) return@setOnClickListener
            dialog.dismiss()
            onLog(out)
        }
        root.findViewById<View>(R.id.btnEditSaveTemplate).apply {
            visibility = if (onSaveTemplate != null) View.VISIBLE else View.GONE
            setOnClickListener {
                val out = MealRepeat.items(groups)
                if (out.isEmpty()) return@setOnClickListener
                dialog.dismiss()
                onSaveTemplate?.invoke(out)
            }
        }
        root.findViewById<View>(R.id.btnEditDeleteTemplate).apply {
            visibility = if (onDeleteTemplate != null) View.VISIBLE else View.GONE
            setOnClickListener { dialog.dismiss(); onDeleteTemplate?.invoke() }
        }
        render()
        dialog.show()
    }

    private fun render() {
        box.removeAllViews()
        if (groups.isNotEmpty() || fraction != 1f) box.addView(portionRow())
        groups.forEachIndexed { gi, g -> box.addView(groupCard(gi, g)) }
        if (groups.isEmpty()) box.addView(TextView(ctx).apply {
            text = "Všechno jsi odebral. Zavři panel křížkem, nebo začni znovu."
            textSize = 13f; alpha = 0.7f; setTextColor(c(R.color.brand_dark)); gravity = Gravity.CENTER
            setPadding(dp(16), dp(40), dp(16), dp(40))
        })
        renderTotals()
    }

    private fun renderTotals() {
        val items = MealRepeat.items(groups)
        val kcal = items.sumOf { it.calories }
        fun g(v: Double) = String.format(Locale("cs"), "%.0f g", v)
        root.findViewById<TextView>(R.id.tvEditKcal).text = kcal.toString()
        root.findViewById<TextView>(R.id.tvEditMacros).text =
            "B ${g(items.sumOf { it.p.toDouble() })} · S ${g(items.sumOf { it.s.toDouble() })} · T ${g(items.sumOf { it.t.toDouble() })}"
        root.findViewById<TextView>(R.id.btnEditLog).apply {
            text = if (items.isEmpty()) "Není co přidat" else "Přidat do deníku · $kcal kcal"
            isEnabled = items.isNotEmpty(); alpha = if (items.isEmpty()) 0.5f else 1f
        }
    }

    /** Kolik z celého jídla: celé, ½, ⅓, ¼ – všechny suroviny poměrem (uvařené dopředu, kus z lednice). */
    private fun portionRow(): View {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { bottomMargin = dp(10) }
        }
        row.addView(TextView(ctx).apply {
            text = "KOLIK SNÍŠ"; textSize = 11f; letterSpacing = 0.1f
            setTextColor(c(R.color.brand_accent_deep)); typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(10) })
        listOf(1f to "Celé", 0.5f to "½", 1f / 3 to "⅓", 0.25f to "¼").forEach { (f, label) ->
            val on = kotlin.math.abs(f - fraction) < 0.01f
            row.addView(TextView(ctx).apply {
                text = label; textSize = 14f; gravity = Gravity.CENTER
                typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
                setTextColor(c(if (on) R.color.brand_cream else R.color.brand_dark))
                background = GradientDrawable().apply { cornerRadius = dp(100).toFloat(); setColor(c(if (on) R.color.brand_dark else R.color.brand_dark_alpha05)) }
                contentDescription = "Sníst $label"
                setOnClickListener {
                    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    fraction = f
                    groups.clear(); groups += MealRepeat.scaleGroups(base, f)
                    render()
                }
            }, LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginStart = dp(6) })
        }
        return row
    }

    private fun groupCard(gi: Int, g: Group): View {
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(22).toFloat(); setColor(c(R.color.profile_card)); setStroke(dp(1), c(R.color.brand_dark_alpha12))
            }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { if (gi > 0) topMargin = dp(10) }
        }
        if (g.composite) {
            card.addView(TextView(ctx).apply {
                val n = g.parts.size
                val word = when { n == 1 -> "surovina"; n in 2..4 -> "suroviny"; else -> "surovin" }
                text = "${g.name}  ·  $n $word"
                textSize = 13f; setTextColor(c(R.color.brand_accent_deep))
                typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
                setPadding(dp(16), dp(12), dp(16), dp(2))
            })
        }
        g.parts.forEachIndexed { pi, _ ->
            if (pi > 0) card.addView(View(ctx).apply {
                setBackgroundColor(c(R.color.brand_dark_alpha10))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply { marginStart = dp(16) }
            })
            card.addView(partRow(gi, pi))
        }
        return card
    }

    private fun partRow(gi: Int, pi: Int): View {
        val g = groups[gi]
        val part = g.parts[pi]
        // stejné jako ve Složit jídlo (docs/adr/0165): řádek s množstvím a pod ním rychlé volby, tekutiny v ml
        val unit = Amounts.unitFor(part.name)
        val box = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(6), dp(6))
        }
        box.addView(row)
        val info = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        info.addView(TextView(ctx).apply {
            text = part.name; textSize = 14.5f; maxLines = 2; setTextColor(c(R.color.brand_dark))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        val macros = TextView(ctx).apply { textSize = 11.5f; setTextColor(c(R.color.brand_primary)) }
        fun f(v: Float) = if (v < 10f) String.format(Locale("cs"), "%.1f", v) else v.roundToInt().toString()
        fun macroText(p: MealRepeat.Part) = "${p.kcal.roundToInt()} kcal · B ${f(p.p)} · S ${f(p.s)} · T ${f(p.t)}"
        macros.text = macroText(part)
        info.addView(macros)
        row.addView(info, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        // množství: gramy po 10 g, nebo porce po ¼ (staré záznamy bez váhy)
        val inGrams = g.gramsKnown
        val step = if (inGrams) 10f else 25f
        val stepper = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply { cornerRadius = dp(100).toFloat(); setColor(c(R.color.brand_cream)) }
        }
        fun shown(v: Float) = if (inGrams) v.roundToInt().toString()
            else String.format(Locale("cs"), "%.2f", v / 100f).trimEnd('0').trimEnd(',')
        val et = EditText(ctx).apply {
            background = null; gravity = Gravity.CENTER; textSize = 15f; setTextColor(c(R.color.brand_dark))
            inputType = if (inGrams) InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setSelectAllOnFocus(true); minEms = 2
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            setText(shown(part.grams)); setPadding(0, 0, 0, 0)
        }
        val chips = mutableListOf<Pair<TextView, Float>>()
        fun paintChips() {
            val now = groups.getOrNull(gi)?.parts?.getOrNull(pi)?.grams ?: return
            chips.forEach { (tv, amount) ->
                val on = kotlin.math.abs(amount - now) < 0.5f
                tv.background = GradientDrawable().apply { cornerRadius = dp(100).toFloat(); setColor(c(if (on) R.color.brand_dark else R.color.brand_cream)) }
                tv.setTextColor(c(if (on) R.color.brand_cream else R.color.brand_dark))
            }
        }
        fun setAmount(v: Float, fromText: Boolean = false) {
            val cur = groups[gi].parts[pi]
            val nv = v.coerceAtLeast(if (inGrams) 1f else 5f)
            if (nv == cur.grams) return
            val updated = cur.scaledTo(nv)
            groups[gi] = groups[gi].copy(parts = groups[gi].parts.toMutableList().also { it[pi] = updated })
            macros.text = macroText(updated)
            if (!fromText) et.setText(shown(nv))
            renderTotals(); paintChips()
        }
        et.addTextChangedListener { t ->
            val raw = t.toString().replace(',', '.').toFloatOrNull() ?: return@addTextChangedListener
            setAmount(if (inGrams) raw else raw * 100f, fromText = true)
        }
        fun stepBtn(icon: Int, desc: String, delta: Float) = ImageButton(ctx).apply {
            setImageResource(icon); contentDescription = desc
            background = null; setColorFilter(c(R.color.brand_dark)); setPadding(dp(8), dp(8), dp(8), dp(8))
            setOnClickListener {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                val cur = groups[gi].parts[pi].grams
                setAmount(((cur + delta) / step).roundToInt() * step)
            }
        }
        stepper.addView(stepBtn(R.drawable.ic_line_minus, "Ubrat", -step), LinearLayout.LayoutParams(dp(34), dp(34)))
        stepper.addView(et, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        stepper.addView(TextView(ctx).apply {
            text = if (inGrams) unit else "porce"; textSize = 11f; alpha = 0.6f; setTextColor(c(R.color.brand_dark))
        })
        stepper.addView(stepBtn(R.drawable.ic_line_plus, "Přidat", step), LinearLayout.LayoutParams(dp(34), dp(34)))
        row.addView(stepper)

        row.addView(ImageButton(ctx).apply {
            setImageResource(R.drawable.ic_line_trash); contentDescription = "Odebrat ${part.name}"
            background = null; setColorFilter(c(R.color.brand_accent_deep)); setPadding(dp(10), dp(10), dp(10), dp(10))
            setOnClickListener {
                val g2 = groups[gi]
                val rest = g2.parts.toMutableList().also { it.removeAt(pi) }
                if (rest.isEmpty()) groups.removeAt(gi) else groups[gi] = g2.copy(parts = rest)
                render()
            }
        }, LinearLayout.LayoutParams(dp(42), dp(42)))

        // rychlé volby: minulé množství + podle druhu (50/100/250/500 g, tekutiny v ml …); u starých porcí ne
        if (inGrams) {
            val before = base.getOrNull(gi)?.parts?.getOrNull(pi)?.grams
            val strip = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(14), 0, dp(14), dp(10)) }
            Amounts.presets(FoodCategory.of(part.name, "100$unit"), unit, before, "minule").forEach { pr ->
                val tv = TextView(ctx).apply {
                    text = pr.label; textSize = 12.5f
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setPadding(dp(12), dp(6), dp(12), dp(6))
                    contentDescription = "Nastavit ${pr.label}"
                    setOnClickListener { performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); setAmount(pr.amount) }
                }
                chips += tv to pr.amount
                strip.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { marginEnd = dp(6) })
            }
            box.addView(android.widget.HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false; addView(strip) })
            paintChips()
        }
        return box
    }
}
