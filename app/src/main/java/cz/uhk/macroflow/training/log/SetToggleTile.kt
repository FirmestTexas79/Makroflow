package cz.uhk.macroflow.training.log

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import cz.uhk.macroflow.R

/**
 * Dlaždice „jak šla série“ v zápisu série (docs/adr/0188): jedna řada stejně širokých tlačítek s linkovou ikonou.
 * Herní „kostka“ jako v Makrosvětu – spodní hrana o tón tmavší, při zapnutí se dlaždice „zamáčkne“.
 */
object SetToggleTile {

    fun icon(t: SetTag) = when (t) {
        SetTag.PAIN -> R.drawable.ic_line_bandage
        SetTag.FORM -> R.drawable.ic_line_target
        SetTag.EASY -> R.drawable.ic_line_feather
        SetTag.FAILURE -> R.drawable.ic_line_flame
    }

    /** Krátce, ať se pět dlaždic vejde do jedné řady. */
    fun shortLabel(t: SetTag) = if (t == SetTag.FAILURE) "selhání" else t.label

    private val FACE_OFF = Color.parseColor("#F0EED2")   // brand_primary 10 % na krémové
    private val LIP_OFF = Color.parseColor("#DCDBBE")
    private val FACE_ON = Color.parseColor("#283618")     // brand_dark
    private val LIP_ON = Color.parseColor("#141C0B")

    fun create(ctx: Context, iconRes: Int, label: String, description: String, initial: Boolean, onChange: (Boolean) -> Unit): View {
        val dp = ctx.resources.displayMetrics.density
        val dark = ctx.getColor(R.color.brand_dark)
        val cream = ctx.getColor(R.color.brand_cream)
        val iv = ImageView(ctx).apply {
            setImageResource(iconRes)
            layoutParams = LinearLayout.LayoutParams((20 * dp).toInt(), (20 * dp).toInt())
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val tv = TextView(ctx).apply {
            text = label
            textSize = 11.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            maxLines = 1
            gravity = Gravity.CENTER
            setPadding(0, (3 * dp).toInt(), 0, 0)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, (58 * dp).toInt(), 1f).apply {
                marginStart = (3 * dp).toInt(); marginEnd = (3 * dp).toInt()
            }
            isClickable = true; isFocusable = true
            addView(iv); addView(tv)
        }
        fun paint(on: Boolean) {
            box.isSelected = on
            box.background = bg(on, dp)
            val c = if (on) cream else dark
            iv.imageTintList = ColorStateList.valueOf(c)
            tv.setTextColor(c)
            // zapnutá je „zamáčknutá“ – obsah o kousek níž, hrana tenčí
            box.setPadding(0, ((if (on) 3 else 0) * dp).toInt(), 0, ((if (on) 1 else 4) * dp).toInt())
            box.contentDescription = "$description, ${if (on) "zapnuto" else "vypnuto"}"
        }
        paint(initial)
        box.setOnClickListener {
            val on = !box.isSelected
            paint(on)
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            it.animate().scaleX(0.94f).scaleY(0.94f).setDuration(70).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(110).start()
            }.start()
            onChange(on)
        }
        return box
    }

    private fun bg(on: Boolean, dp: Float): LayerDrawable {
        val r = 14 * dp
        val lip = GradientDrawable().apply { cornerRadius = r; setColor(if (on) LIP_ON else LIP_OFF) }
        val face = GradientDrawable().apply { cornerRadius = r; setColor(if (on) FACE_ON else FACE_OFF) }
        return LayerDrawable(arrayOf(lip, face)).apply {
            // hrana dole: vypnutá 3 dp (kostka „stojí“), zapnutá 1 dp (je zamáčknutá)
            setLayerInset(1, 0, if (on) (2 * dp).toInt() else 0, 0, ((if (on) 1 else 3) * dp).toInt())
        }
    }
}
