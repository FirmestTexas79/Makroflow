package cz.uhk.macroflow.training.plan

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import cz.uhk.macroflow.R
import cz.uhk.macroflow.training.body.BodyMapView
import cz.uhk.macroflow.training.body.TrainingMuscles
import java.time.LocalDate

/**
 * Plánovač silového týdne na stránce Plán (docs/adr/0143): sedm řádků pod sebou – den a datum, typ tréninku
 * s partiemi, čas, odcvičeno, malá postava. Klepnutí na řádek otevře DayPlanSheet.
 */
object PowerWeekView {

    data class Day(val index: Int, val type: String, val time: String?, val doneSets: Int)

    fun render(host: LinearLayout, today: LocalDate, days: List<Day>, onDay: (Int) -> Unit) {
        val ctx = host.context
        val dp = ctx.resources.displayMetrics.density
        fun px(v: Number) = (v.toFloat() * dp).toInt()
        fun c(id: Int) = ContextCompat.getColor(ctx, id)
        val black = Typeface.create("sans-serif-black", Typeface.NORMAL)
        val dark = c(R.color.brand_dark)
        host.removeAllViews()

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(16), px(16), px(10))
            background = GradientDrawable().apply { cornerRadius = 26 * dp; setColor(Color.parseColor("#FAFAF5")); setStroke(px(1), c(R.color.brand_dark_alpha12)) }
        }
        // hlavička: název, rozsah týdne, souhrn a barevné počty
        val head = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(TextView(ctx).apply { text = "TVŮJ TÝDEN"; typeface = black; textSize = 14f; letterSpacing = 0.04f; setTextColor(dark) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(TextView(ctx).apply {
            text = PowerWeek.range(today); textSize = 11f; letterSpacing = 0.06f; setTypeface(typeface, Typeface.BOLD)
            setTextColor(c(R.color.brand_primary))
            background = GradientDrawable().apply { cornerRadius = 100 * dp; setColor(c(R.color.brand_primary_alpha10)) }
            setPadding(px(10), px(4), px(10), px(4))
        })
        card.addView(head)
        val types = days.map { it.type }
        card.addView(TextView(ctx).apply { text = PowerWeek.summary(types); textSize = 13f; setTextColor(dark); alpha = 0.7f },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(2) })
        val counts = PowerWeek.counts(types)
        if (counts.isNotEmpty()) {
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            counts.forEach { (t, n) ->
                row.addView(TextView(ctx).apply {
                    text = "$n× ${t.label}"; textSize = 11.5f; setTypeface(typeface, Typeface.BOLD); setTextColor(dark)
                    background = GradientDrawable().apply { cornerRadius = 100 * dp; setColor(t.pastel.toInt()) }
                    setPadding(px(10), px(4), px(10), px(4))
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = px(6) })
            }
            card.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(8) })
        }
        card.addView(View(ctx), LinearLayout.LayoutParams(1, px(8)))

        val dates = PowerWeek.dates(today)
        days.forEach { d -> card.addView(row(ctx, d, dates[d.index], dates[d.index] == today, today, black, onDay)) }
        card.addView(TextView(ctx).apply {
            text = "Klepni na den a vyber, co budeš cvičit."
            textSize = 11.5f; gravity = Gravity.CENTER; setTextColor(dark); alpha = 0.5f
            setPadding(0, px(6), 0, px(2))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        host.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    private fun row(ctx: Context, d: Day, date: LocalDate, isToday: Boolean, today: LocalDate, black: Typeface, onDay: (Int) -> Unit): View {
        val dp = ctx.resources.displayMetrics.density
        fun px(v: Number) = (v.toFloat() * dp).toInt()
        fun c(id: Int) = ContextCompat.getColor(ctx, id)
        val dark = c(R.color.brand_dark)
        val t = PowerWeek.type(d.type)
        val rest = t.key == "rest"
        val past = date.isBefore(today)

        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(10), px(if (rest) 6 else 10), px(12), px(if (rest) 6 else 10))
            background = GradientDrawable().apply {
                cornerRadius = 18 * dp
                when {
                    isToday -> { setColor(Color.WHITE); setStroke(px(2), dark) }
                    rest -> setColor(Color.TRANSPARENT)
                    else -> { setColor((t.pastel.toInt() and 0x00FFFFFF) or 0x38000000); setStroke(px(1), (t.color.toInt() and 0x00FFFFFF) or 0x30000000) }
                }
            }
            alpha = if (past && d.doneSets == 0 && !isToday) 0.62f else 1f
            isClickable = true; isFocusable = true
            contentDescription = "${PowerWeek.DAY_LONG[d.index]}: ${t.label}" + (d.time?.let { ", $it" } ?: if (t.key != "rest") ", během dne" else "")
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                it.animate().scaleX(0.97f).scaleY(0.97f).setDuration(60).withEndAction {
                    it.animate().scaleX(1f).scaleY(1f).setDuration(80).start(); onDay(d.index)
                }.start()
            }
        }
        // den a datum (dnešek tmavý štítek)
        val dateBox = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            if (isToday) background = GradientDrawable().apply { cornerRadius = 14 * dp; setColor(dark) }
        }
        val fg = if (isToday) c(R.color.brand_cream) else dark
        val full = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        dateBox.addView(TextView(ctx).apply { text = PowerWeek.DAY_SHORT[d.index]; textSize = 11f; letterSpacing = 0.1f; setTypeface(typeface, Typeface.BOLD); setTextColor(fg); alpha = 0.75f; gravity = Gravity.CENTER }, full)
        dateBox.addView(TextView(ctx).apply { text = "${date.dayOfMonth}."; typeface = black; textSize = 18f; setTextColor(fg); gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        row.addView(dateBox, LinearLayout.LayoutParams(px(48), px(if (rest && !isToday) 44 else 54)))
        // barevný proužek typu
        row.addView(View(ctx).apply {
            background = GradientDrawable().apply { cornerRadius = 4 * dp; setColor(if (rest) c(R.color.brand_dark_alpha12) else t.color.toInt()) }
        }, LinearLayout.LayoutParams(px(4), px(if (rest) 26 else 40)).apply { marginStart = px(10); marginEnd = px(12) })
        // typ, partie, štítky
        val info = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val titleRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        titleRow.addView(TextView(ctx).apply { text = t.label; typeface = black; textSize = 18f; setTextColor(if (rest) (dark and 0x00FFFFFF) or 0x99000000.toInt() else dark) })
        if (isToday) titleRow.addView(tag(ctx, "DNES", c(R.color.brand_accent_warm), dark))
        info.addView(titleRow)
        // volno bez opakované věty (sedmkrát „regenerace“ by jen zahltilo týden), silový den s partiemi
        if (!rest || isToday) info.addView(TextView(ctx).apply {
            text = if (rest) "Odpočinek – i to je součást plánu" else PowerWeek.musclesShort(t.key); textSize = 12f; setTextColor(dark); alpha = 0.7f; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
        })
        val tags = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        if (!rest && d.time != null) tags.addView(tag(ctx, "🕐 ${d.time}", c(R.color.brand_dark_alpha12), dark, start = false))
        // bez pevné hodiny = „někdy během dne“ (večer přijde připomínka, pokud ještě nic není odcvičeno)
        if (!rest && d.time == null && d.doneSets == 0) tags.addView(tag(ctx, "🌤 BĚHEM DNE", c(R.color.brand_dark_alpha12), dark, start = false))
        if (d.doneSets > 0) tags.addView(tag(ctx, "✓ ${d.doneSets} " + when (d.doneSets) { 1 -> "SÉRIE"; in 2..4 -> "SÉRIE"; else -> "SÉRIÍ" },
            c(R.color.brand_primary), c(R.color.brand_cream), start = tags.childCount > 0))
        if (tags.childCount > 0) info.addView(tags, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(5) })
        row.addView(info, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        // malá postava s rozsvícenými partiemi (u volna jen „+“ jako pozvánka k výběru)
        if (rest) row.addView(TextView(ctx).apply {
            text = "+"; textSize = 20f; gravity = Gravity.CENTER; setTextColor(dark); alpha = 0.45f
            background = GradientDrawable().apply { cornerRadius = 100 * dp; setStroke(px(1.5f), c(R.color.brand_dark_alpha20)) }
        }, LinearLayout.LayoutParams(px(34), px(34)).apply { marginEnd = px(10) })
        else row.addView(BodyMapView(ctx).apply {
            showCaptions = false
            isClickable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            setIntensities(TrainingMuscles.of(t.key), t.color.toInt(), animate = false)
            alpha = if (rest) 0.35f else 1f
        }, LinearLayout.LayoutParams(px(56), px(60)))
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(6) })
        }
    }

    private fun tag(ctx: Context, s: String, bg: Int, fg: Int, start: Boolean = true): TextView {
        val dp = ctx.resources.displayMetrics.density
        return TextView(ctx).apply {
            text = s; maxLines = 1; textSize = 10.5f; letterSpacing = 0.08f; setTypeface(typeface, Typeface.BOLD); setTextColor(fg)
            background = GradientDrawable().apply { cornerRadius = 100 * dp; setColor(bg) }
            setPadding((8 * dp).toInt(), (3 * dp).toInt(), (8 * dp).toInt(), (3 * dp).toInt())
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                if (start) marginStart = (8 * dp).toInt()
            }
        }
    }
}
