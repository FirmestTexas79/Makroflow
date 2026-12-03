package cz.uhk.macroflow.pokemon.skills.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import cz.uhk.macroflow.pokemon.skills.Gathering
import cz.uhk.macroflow.pokemon.skills.HerbArt
import cz.uhk.macroflow.pokemon.skills.Resource
import cz.uhk.macroflow.pokemon.skills.RootArt

/**
 * Trs bylin v Bludné bažině (Bylinkářství, docs/adr/0144) nebo záhon kořenů v Hlubině (Kořenářství, docs/adr/0147),
 * 24 × 20 art px, pata uprostřed dole. Bez sběru stojí zralý trs; když se tu sbírá, trs se s každým kusem poseče
 * (kořeny vykopou) a znovu doroste (prázdné → roste → zralé podle postupu rozpracovaného kusu).
 *
 * @param k velikost art pixelu ve světě mapy (px)
 */
class HerbPatchView(ctx: Context, private val k: Float, resource: Resource) : View(ctx) {
    var activity: Gathering.Activity? = null
        set(v) { field = v; invalidate() }
    var secPerUnit: Long = 0

    private val sprites: List<Bitmap> = (0..2).map { st ->
        Bitmap.createBitmap(RootArt.patch(resource, st) ?: HerbArt.patch(resource, st), HerbArt.PATCH_W, HerbArt.PATCH_H, Bitmap.Config.ARGB_8888)
    }
    private val paint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    private val src = Rect(0, 0, HerbArt.PATCH_W, HerbArt.PATCH_H)
    private val dst = RectF()

    val wantedWidth: Int get() = (HerbArt.PATCH_W * k).toInt()
    val wantedHeight: Int get() = (HerbArt.PATCH_H * k).toInt()

    /** Stadium podle postupu kusu 0–1 (čistá funkce kvůli testu). */
    companion object {
        fun stage(p: Float): Int = when {
            p < 0f -> 2
            p < 0.3f -> 0
            p < 0.72f -> 1
            else -> 2
        }
    }

    override fun onDraw(c: Canvas) {
        val a = activity
        val p = if (a != null && secPerUnit > 0) Gathering.partial(a, System.currentTimeMillis() / 1000, secPerUnit).first else -1f
        dst.set(0f, 0f, HerbArt.PATCH_W * k, HerbArt.PATCH_H * k)
        c.drawBitmap(sprites[stage(p)], src, dst, paint)
        if (p >= 0f) postInvalidateDelayed(1000)
    }
}
