package cz.uhk.macroflow.common

import android.animation.AnimatorInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.ScrollView
import android.widget.SeekBar
import androidx.core.widget.NestedScrollView
import androidx.recyclerview.widget.RecyclerView
import cz.uhk.macroflow.R

/**
 * Jednotná odezva na stisk (docs/adr/0199): klikací karty a tlačítka se při doteku mírně zmáčknou
 * a pružně vrátí. Přidává se automaticky ke všem obrazovkám hlavní aplikace (MainActivity sleduje
 * vytvoření pohledů fragmentů, i bottom sheetů). Nepoužívá OnTouchListener, takže nic nerozbije –
 * jde jen o StateListAnimator, který reaguje na stav „pressed“.
 */
object PressFeedback {

    /** Projde strom pohledů a přidá animaci stisku tam, kde dává smysl. Volat po rozvržení (sedí rozměry). */
    fun attach(root: View) {
        val screenW = root.resources.displayMetrics.widthPixels
        val screenH = root.resources.displayMetrics.heightPixels
        fun walk(v: View) {
            if (v.visibility != View.VISIBLE) return
            if (eligible(v, screenW, screenH)) {
                v.stateListAnimator = AnimatorInflater.loadStateListAnimator(v.context, R.animator.press_scale)
                v.setTag(R.id.tag_press_feedback, true)
            }
            if (v is ViewGroup && v !is RecyclerView && v !is AdapterView<*>) {
                for (i in 0 until v.childCount) walk(v.getChildAt(i))
            }
        }
        walk(root)
    }

    private fun eligible(v: View, screenW: Int, screenH: Int): Boolean {
        if (!v.isClickable || !v.hasOnClickListeners()) return false
        if (v.getTag(R.id.tag_press_feedback) == true) return false
        // MaterialCardView má vlastní animátor jen pro tažení – ten se nahradí
        if (v.stateListAnimator != null && v !is com.google.android.material.card.MaterialCardView) return false
        if (v is CompoundButton || v is EditText || v is SeekBar || v is ScrollView || v is NestedScrollView) return false
        if (v is com.google.android.material.slider.Slider) return false
        if (v.width == 0 || v.height == 0) return false
        // velké plochy (celá stránka, velké pozadí) se nemačkají – vypadalo by to jako cuknutí obrazovky
        if (v.width > screenW * 0.92f && v.height > screenH * 0.35f) return false
        return true
    }
}
