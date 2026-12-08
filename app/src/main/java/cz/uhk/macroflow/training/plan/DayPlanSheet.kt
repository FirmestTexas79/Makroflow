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
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import cz.uhk.macroflow.R
import cz.uhk.macroflow.common.MakroflowTimePicker
import cz.uhk.macroflow.training.body.BodyMapView
import cz.uhk.macroflow.training.body.TrainingMuscles
import java.time.LocalDate

/**
 * „Co budeš cvičit?“ pro jeden den (docs/adr/0143): velké dlaždice Push / Pull / Nohy / Celé tělo s postavou
 * a partiemi, přes celou šířku Volno, pod tím kdy – během dne, nebo v určitou hodinu. Volba se ukládá hned; [onChange] překreslí stránku.
 */
object DayPlanSheet {

    fun show(
        ctx: Context, fm: FragmentManager, dayIndex: Int, date: LocalDate,
        currentType: String, currentTime: String?,
        onType: (String) -> Unit, onTime: (String?) -> Unit
    ) {
        val dp = ctx.resources.displayMetrics.density
        fun c(id: Int) = ContextCompat.getColor(ctx, id)
        fun px(v: Number) = (v.toFloat() * dp).toInt()
        val black = Typeface.create("sans-serif-black", Typeface.NORMAL)
        val dark = c(R.color.brand_dark)
        val cream = c(R.color.brand_cream)
        val dialog = BottomSheetDialog(ctx)
        var type = PowerWeek.type(currentType).key
        var time = currentTime

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_sheet_cream)
            setPadding(px(20), px(12), px(20), px(28))
        }
        root.addView(View(ctx).apply {
            background = GradientDrawable().apply { cornerRadius = 100 * dp; setColor(c(R.color.brand_dark_alpha20)) }
        }, LinearLayout.LayoutParams(px(40), px(4)).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = px(14) })
        root.addView(TextView(ctx).apply {
            text = "${PowerWeek.DAY_LONG[dayIndex].uppercase()} · ${PowerWeek.short(date)}"
            textSize = 11f; letterSpacing = 0.12f; setTypeface(typeface, Typeface.BOLD); setTextColor(cream)
            background = GradientDrawable().apply { cornerRadius = 100 * dp; setColor(c(R.color.brand_primary)) }
            setPadding(px(16), px(6), px(16), px(6))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(TextView(ctx).apply { text = "Co budeš cvičit?"; typeface = black; textSize = 30f; setTextColor(dark) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(10) })
        root.addView(TextView(ctx).apply {
            text = "Postava ukazuje, které partie ten den dostanou práci. Šablonu A / B vybereš až při tréninku."
            textSize = 13f; alpha = 0.7f; setTextColor(dark)
        })

        val grid = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        root.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(14) })
        val timeBox = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        root.addView(timeBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(14) })

        lateinit var render: () -> Unit

        fun tile(t: PowerWeek.Type, wide: Boolean): View {
            val sel = t.key == type
            val fg = if (sel) cream else dark
            val box = LinearLayout(ctx).apply {
                orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
                gravity = if (wide) Gravity.CENTER_VERTICAL else Gravity.CENTER_HORIZONTAL
                setPadding(px(12), px(12), px(12), px(12))
                background = GradientDrawable().apply {
                    cornerRadius = 22 * dp
                    if (sel) setColor(dark) else { setColor((t.pastel.toInt() and 0x00FFFFFF) or 0x55000000); setStroke(px(1.5f), (t.color.toInt() and 0x00FFFFFF) or 0x40000000) }
                }
                isClickable = true
                contentDescription = t.label + if (sel) ", vybráno" else ""
                setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    if (type != t.key) { type = t.key; onType(type); render() }
                }
            }
            val body = BodyMapView(ctx).apply {
                showCaptions = false; isClickable = false
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                if (sel) { idleMuscleColor = Color.parseColor("#455A2D"); baseColor = Color.parseColor("#3A4A26") }
                setIntensities(TrainingMuscles.of(t.key), if (sel) c(R.color.brand_accent_warm) else t.color.toInt(), animate = sel)
                alpha = if (t.key == "rest" && !sel) 0.4f else 1f
            }
            val texts = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; gravity = if (wide) Gravity.START else Gravity.CENTER_HORIZONTAL }
            texts.addView(TextView(ctx).apply { text = t.label; typeface = black; textSize = 20f; setTextColor(fg); gravity = if (wide) Gravity.START else Gravity.CENTER })
            texts.addView(TextView(ctx).apply {
                text = PowerWeek.muscles(t.key); textSize = 11.5f; setTextColor(fg); alpha = 0.75f
                gravity = if (wide) Gravity.START else Gravity.CENTER; maxLines = 3
            })
            if (sel) texts.addView(TextView(ctx).apply {
                text = "✓ VYBRÁNO"; textSize = 9.5f; letterSpacing = 0.1f; setTypeface(typeface, Typeface.BOLD); setTextColor(c(R.color.brand_accent_warm))
                gravity = if (wide) Gravity.START else Gravity.CENTER
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(4) })
            if (wide) {
                box.addView(body, LinearLayout.LayoutParams(px(64), px(70)))
                box.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = px(12) })
            } else {
                box.addView(body, LinearLayout.LayoutParams(px(96), px(104)))
                box.addView(texts, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(6) })
            }
            return box
        }

        render = {
            grid.removeAllViews()
            PowerWeek.TYPES.dropLast(1).chunked(2).forEachIndexed { r, pair ->
                val line = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                pair.forEachIndexed { i, t ->
                    line.addView(tile(t, wide = false), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { if (i > 0) marginStart = px(10) })
                }
                grid.addView(line, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { if (r > 0) topMargin = px(10) })
            }
            grid.addView(tile(PowerWeek.TYPES.last(), wide = true),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(10) })

            // kdy (jen u silového dne): nejdřív velká volba „Během dne“ / „V určitý čas“, hodina až u druhé (docs/adr/0154)
            timeBox.removeAllViews()
            if (type != "rest") {
                timeBox.addView(TextView(ctx).apply { text = "Kdy?"; typeface = black; textSize = 18f; setTextColor(dark) })
                val choice = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                fun option(icon: String, title: String, sub: String, sel: Boolean, desc: String, onClick: () -> Unit): View =
                    LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                        setPadding(px(12), px(14), px(12), px(14))
                        background = GradientDrawable().apply {
                            cornerRadius = 22 * dp
                            if (sel) setColor(dark) else { setColor(Color.WHITE); setStroke(px(1.5f), c(R.color.brand_dark_alpha12)) }
                        }
                        isClickable = true; contentDescription = desc + if (sel) ", vybráno" else ""
                        setOnClickListener { it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onClick() }
                        addView(TextView(ctx).apply { text = icon; textSize = 26f; gravity = Gravity.CENTER })
                        addView(TextView(ctx).apply { text = title; typeface = black; textSize = 16f; gravity = Gravity.CENTER; setTextColor(if (sel) cream else dark) })
                        addView(TextView(ctx).apply { text = sub; textSize = 11.5f; gravity = Gravity.CENTER; alpha = 0.75f; setTextColor(if (sel) cream else dark) })
                    }
                fun pick() {
                    val h = time?.substringBefore(':')?.toIntOrNull() ?: 17
                    val m = time?.substringAfter(':')?.toIntOrNull() ?: 0
                    MakroflowTimePicker.show(fm, h, m, "Čas tréninku — ${PowerWeek.DAY_LONG[dayIndex]}") { hh, mm ->
                        time = String.format("%02d:%02d", hh, mm); onTime(time); render()
                    }
                }
                choice.addView(option("🌤", "Během dne", "Kdy se ti to hodí. Večer připomenu, pokud ještě nebudeš mít odcvičeno.",
                    time == null, "Někdy během dne") {
                    if (time != null) { time = null; onTime(null); render() }
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
                choice.addView(option("🕐", if (time != null) "V $time" else "V určitý čas",
                    if (time != null) "Půl hodiny předem přijde připomínka. Klepnutím změníš." else "Vybereš hodinu a půl hodiny předem přijde připomínka.",
                    time != null, if (time != null) "V určitý čas, $time" else "V určitý čas") { pick() },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { marginStart = px(10) })
                timeBox.addView(choice, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(8) })
            }
        }
        render()

        root.addView(TextView(ctx).apply {
            text = "Hotovo"; typeface = black; textSize = 17f; gravity = Gravity.CENTER; setTextColor(cream)
            background = GradientDrawable().apply { cornerRadius = 100 * dp; setColor(dark) }
            setPadding(0, px(14), 0, px(14))
            setOnClickListener { dialog.dismiss() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(16) })

        dialog.setContentView(NestedScrollView(ctx).apply { addView(root) })
        dialog.setOnShowListener {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.setBackgroundColor(Color.TRANSPARENT)
            dialog.behavior.skipCollapsed = true; dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
        dialog.show()
    }
}
