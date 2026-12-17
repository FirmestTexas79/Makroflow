package cz.uhk.macroflow.nutrition

import android.content.Context
import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import cz.uhk.macroflow.R
import cz.uhk.macroflow.dashboard.MacroFlowEngine
import cz.uhk.macroflow.data.AppDatabase
import cz.uhk.macroflow.data.SnackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Dialog porce: množství, rychlé porce, makra vůči dnešku. Sdílí ho Snacky i rychlé přidání
 * odkudkoli ([QuickFoodSheet], docs/adr/0155) – dřív byl jen uvnitř SnackFragmentu.
 */
object PortionSheet {

    /**
     * [catalogFood] = položka z katalogu: ukáže zdroj a nabídne uložení do špajzky ([onSave]).
     * [onLog] dostane název a přepočtené hodnoty – zápis do deníku si řeší volající (kvůli „Zpět“).
     */
    fun show(
        ctx: Context,
        scope: CoroutineScope,
        snack: SnackEntity,
        catalogFood: FoodCatalog.Food? = null,
        onSave: ((SnackEntity) -> Unit)? = null,
        onLog: (String, SnackCatalog.Scaled) -> Unit
    ) {
        val db = AppDatabase.getDatabase(ctx)
        fun dp(v: Int) = (v * ctx.resources.displayMetrics.density).roundToInt()
        val dialog = BottomSheetDialog(ctx)
        val v = LayoutInflater.from(ctx).inflate(R.layout.sheet_snack_consume, null)
        dialog.setContentView(v)
        dialog.setOnShowListener {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.setBackgroundColor(Color.TRANSPARENT)
            dialog.behavior.skipCollapsed = true; dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

        val base = SnackCatalog.portionGrams(snack.weight)
        val unit = SnackCatalog.unit(snack.weight)
        val cat = SnackCatalog.categoryOf(snack)
        v.findViewById<TextView>(R.id.tvConsumeGroup).apply {
            text = "${cat.emoji}  ${cat.label.uppercase(Locale("cs"))}"
            backgroundTintList = android.content.res.ColorStateList.valueOf(cat.color.toInt())
        }
        v.findViewById<TextView>(R.id.tvConsumeName).text = snack.name
        // hvězdička (docs/adr/0162): u katalogu potravinu rovnou uloží do špajzky jako oblíbenou
        var current = snack
        v.findViewById<android.widget.ImageButton>(R.id.btnConsumeFavorite).apply {
            SnackRowBinder.setStar(this, current.isFavorite)
            setOnClickListener { star ->
                star.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                SnackRowBinder.setStar(this, !current.isFavorite)
                scope.launch {
                    val wasCatalog = current.id == 0
                    current = Favorites.toggle(ctx, current)
                    if (wasCatalog) {
                        v.findViewById<View>(R.id.btnConsumeSave).visibility = View.GONE
                        cz.uhk.macroflow.pokemon.skills.ui.GameToast.say(ctx, "${current.name} uloženo do špajzky jako oblíbené", skin = cz.uhk.macroflow.pokemon.skills.ui.GameToast.Skin.PAPER)
                    }
                }
            }
        }
        val portionName = catalogFood?.portionName?.takeIf { it.isNotBlank() && it != "porce" }?.let { " ($it)" }.orEmpty()
        v.findViewById<TextView>(R.id.tvConsumePortion).text =
            "Porce ${SnackRowBinder.grams(base)} $unit$portionName · ${SnackCatalog.scale(snack, base).kcal} kcal"
        v.findViewById<TextView>(R.id.tvConsumeUnit).text = unit

        val et = v.findViewById<EditText>(R.id.etConsumeWeight)
        val donut = v.findViewById<MacroDonutView>(R.id.donutConsume).apply {
            trackColor = Color.parseColor("#26FEFAE0"); centerTextColor = ContextCompat.getColor(ctx, R.color.brand_cream)
            ringWidthDp = 8f
        }
        val macroBox = v.findViewById<LinearLayout>(R.id.llConsumeMacros)
        val chips = v.findViewById<ChipGroup>(R.id.chipsPortion)
        val confirm = v.findViewById<TextView>(R.id.btnConsumeConfirm)

        // Řádky maker (název, gramy, pruh vůči dnešku, procenta)
        data class MacroRow(val label: TextView, val bar: IntakeBarView, val pct: TextView)
        val onDark = listOf(Color.parseColor("#B5C47A"), Color.parseColor("#E9B072"), Color.parseColor("#E8955A"), Color.parseColor("#D9D3B0"))
        val names = listOf("Bílkoviny", "Sacharidy", "Tuky", "Vláknina")
        val rows = names.mapIndexed { i, n ->
            val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(0, if (i == 0) 0 else dp(7), 0, 0) }
            val top = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            val label = TextView(ctx).apply { textSize = 12.5f; setTextColor(onDark[i]); layoutParams = LinearLayout.LayoutParams(0, -2, 1f); text = n }
            val pct = TextView(ctx).apply { textSize = 11f; setTextColor(Color.parseColor("#B3FEFAE0")) }
            top.addView(label); top.addView(pct)
            val bar = IntakeBarView(ctx).apply { color = onDark[i]; layoutParams = LinearLayout.LayoutParams(-1, dp(6)).apply { topMargin = dp(3) } }
            wrap.addView(top); wrap.addView(bar)
            macroBox.addView(wrap)
            MacroRow(label, bar, pct)
        }

        var target: cz.uhk.macroflow.dashboard.DailyStatus? = null
        fun grams() = et.text.toString().replace(',', '.').toFloatOrNull()?.takeIf { it > 0f }

        fun refresh() {
            val g = grams() ?: 0f
            val s = SnackCatalog.scale(snack, g)
            donut.setMacros(s.p, s.s, s.t)
            donut.centerText = s.kcal.toString(); donut.centerSub = "kcal"
            donut.invalidate()
            val values = listOf(s.p, s.s, s.t, s.fiber)
            val st = target
            val targets = st?.let { listOf(it.target.protein, it.target.carbs, it.target.fat, it.target.fiber) }
            val eaten = st?.let { listOf(it.eatenP, it.eatenS, it.eatenT, it.eatenFiber) }
            rows.forEachIndexed { i, r ->
                r.label.text = "${names[i]}  ${SnackRowBinder.grams(values[i])} g"
                val tgt = targets?.get(i) ?: 0.0
                if (tgt > 0 && eaten != null) {
                    val already = (eaten[i] / tgt).toFloat()
                    val add = (values[i] / tgt).toFloat()
                    r.bar.set(already, add)
                    r.pct.text = "+${(add * 100).roundToInt()} % → ${((already + add) * 100).roundToInt()} %"
                } else { r.bar.set(0f, 0f); r.pct.text = "" }
            }
            confirm.isEnabled = g > 0f
            confirm.alpha = if (g > 0f) 1f else 0.5f
        }

        // Rychlé porce
        fun chip(label: String, g: Float) = Chip(ctx).apply {
            text = label
            isCheckable = true
            chipBackgroundColor = ContextCompat.getColorStateList(ctx, R.color.profile_toggle_bg)
            setTextColor(ContextCompat.getColorStateList(ctx, R.color.profile_toggle_text))
            chipStrokeColor = ContextCompat.getColorStateList(ctx, R.color.brand_primary_alpha30)
            chipStrokeWidth = dp(1).toFloat()
            isCheckedIconVisible = false
            tag = g
            setOnClickListener { et.setText(SnackRowBinder.grams(g).replace(',', '.')) }
        }
        SnackCatalog.portionPresets(snack).forEach { p ->
            chips.addView(Chip(ctx).apply {
                text = "${p.label} · ${SnackRowBinder.grams(p.grams)}"
                isCheckable = true
                chipBackgroundColor = ContextCompat.getColorStateList(ctx, R.color.profile_toggle_bg)
                setTextColor(ContextCompat.getColorStateList(ctx, R.color.profile_toggle_text))
                chipStrokeColor = ContextCompat.getColorStateList(ctx, R.color.brand_primary_alpha30)
                chipStrokeWidth = dp(1).toFloat()
                isCheckedIconVisible = false
                tag = p.grams
                setOnClickListener { et.setText(SnackRowBinder.grams(p.grams).replace(',', '.')) }
            })
        }
        fun syncChips() {
            val g = grams()
            for (i in 0 until chips.childCount) {
                val c = chips.getChildAt(i) as Chip
                c.isChecked = g != null && abs((c.tag as Float) - g) < 0.01f
            }
        }

        et.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) { refresh(); syncChips() }
        })
        val step = if (base <= 40f) 5f else 10f
        fun bump(delta: Float) {
            val g = ((grams() ?: 0f) + delta).coerceAtLeast(step)
            et.setText(SnackRowBinder.grams(g).replace(',', '.'))
        }
        v.findViewById<View>(R.id.btnConsumeMinus).setOnClickListener { bump(-step) }
        v.findViewById<View>(R.id.btnConsumePlus).setOnClickListener { bump(step) }

        et.setText(SnackRowBinder.grams(base).replace(',', '.'))

        scope.launch {
            val app = ctx.applicationContext
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val (status, last) = withContext(Dispatchers.IO) {
                MacroFlowEngine.calculateDailyStatusForDate(app, Date(), db.consumedSnackDao().getConsumedByDateSync(today)) to
                    runCatching { db.consumedSnackDao().lastGrams(snack.name) }.getOrNull()
            }
            target = status
            // naposledy snědené množství (ADR 0170): předvyplní se a dostane vlastní volbu na začátku
            Amounts.lastPreset(last, base)?.let { g ->
                chips.addView(chip("naposledy · ${SnackRowBinder.grams(g)}", g), 0)
                if (abs((grams() ?: 0f) - base) < 0.6f) et.setText(SnackRowBinder.grams(g).replace(',', '.'))
            }
            refresh(); syncChips()
        }

        confirm.setOnClickListener {
            val g = grams() ?: return@setOnClickListener
            dialog.dismiss()
            onLog(snack.name, SnackCatalog.scale(snack, g))
        }
        if (catalogFood != null) {
            v.findViewById<TextView>(R.id.tvConsumeSource).apply {
                visibility = View.VISIBLE
                text = if (catalogFood.packaged) "Z katalogu · Open Food Facts (ODbL)" else "Z katalogu · USDA FoodData Central"
            }
            if (onSave != null) v.findViewById<View>(R.id.btnConsumeSave).apply {
                visibility = View.VISIBLE
                setOnClickListener { dialog.dismiss(); onSave(snack) }
            }
        }
        dialog.show()
    }
}
