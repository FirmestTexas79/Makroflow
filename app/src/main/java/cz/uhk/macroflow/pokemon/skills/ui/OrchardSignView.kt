package cz.uhk.macroflow.pokemon.skills.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import cz.uhk.macroflow.pokemon.skills.FruitArt
import cz.uhk.macroflow.pokemon.skills.Resource

/**
 * Cedulka před ovocným stromem Sadařství (docs/adr/0119): dřevěná deska na kůlu s namalovaným ovocem, aby bylo
 * bez klepnutí vidět, co na stromě roste. 12 × 13 art px, kreslí se po celých art pixelech (k = velikost art px).
 */
class OrchardSignView(ctx: Context, private val k: Float, resource: Resource) : View(ctx) {
    private val fruit: Bitmap = Bitmap.createBitmap(FruitArt.tiny(resource, 3), FruitArt.TINY_W, FruitArt.TINY_H, Bitmap.Config.ARGB_8888)
    private val paint = Paint().apply { isAntiAlias = false; isFilterBitmap = false }

    val wantedWidth: Int get() = (12 * k).toInt()
    val wantedHeight: Int get() = (13 * k).toInt()

    private fun r(c: Canvas, x: Int, y: Int, w: Int, h: Int, color: Int) {
        paint.color = color; c.drawRect(x * k, y * k, (x + w) * k, (y + h) * k, paint)
    }

    override fun onDraw(c: Canvas) {
        val out = Color.rgb(0x1E, 0x14, 0x0C)
        // kůl
        r(c, 5, 7, 2, 6, out); r(c, 5, 7, 1, 5, Color.rgb(0x9C, 0x6A, 0x3C)); r(c, 6, 7, 1, 5, Color.rgb(0x6A, 0x44, 0x22))
        // deska s obrysem, světlou horní hranou a stínem dole
        r(c, 0, 0, 12, 9, out)
        r(c, 1, 1, 10, 7, Color.rgb(0xC8, 0x94, 0x58))
        r(c, 1, 1, 10, 1, Color.rgb(0xE8, 0xBE, 0x80))
        r(c, 1, 7, 10, 1, Color.rgb(0x8E, 0x5E, 0x30))
        r(c, 10, 2, 1, 5, Color.rgb(0xA4, 0x72, 0x40))
        r(c, 2, 4, 1, 1, Color.rgb(0x8E, 0x5E, 0x30)); r(c, 9, 3, 1, 1, Color.rgb(0x8E, 0x5E, 0x30))   // suky
        // namalované ovoce uprostřed
        val fx = (12 - FruitArt.TINY_W) / 2f; val fy = 1f
        c.drawBitmap(fruit, Rect(0, 0, fruit.width, fruit.height), RectF(fx * k, fy * k, (fx + FruitArt.TINY_W) * k, (fy + FruitArt.TINY_H) * k), paint)
    }
}
