package cz.uhk.macroflow.pokemon

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import cz.uhk.macroflow.pokemon.cosmetic.Hats
import cz.uhk.macroflow.pokemon.walk.HeroAnims

/**
 * Snímky postavy hráče (docs/adr/0051) z assets/hero – pásy se načtou jednou a rozřežou,
 * každý snímek je BitmapDrawable bez vyhlazení (ostré pixely při zvětšení).
 *
 * Klobouk (docs/adr/0174): když je nasazený ([Hats.current]), přilepí se do snímku na kotvu hlavy z hero.json
 * a přes něj se ještě nakreslí vrstva nástrojů (sekera nad hlavou, prut). Při výměně klobouku se změní
 * [Hats.version] a snímky se poskládají znovu – nic se nepřegenerovává.
 */
class HeroSprite(private val context: Context) {
    val spec: HeroAnims.Spec = context.assets.open("hero/hero.json").bufferedReader().use { HeroAnims.parseSpec(it.readText()) }

    private val cache = HashMap<String, List<BitmapDrawable>>()
    private var hatVersion = Hats.version

    private fun strip(name: String): Bitmap? = runCatching {
        context.assets.open("hero/$name.png").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inScaled = false }) }
    }.getOrNull()

    /** Snímky pásu [key] („walk_se“); chybějící pás = idle dolů. */
    fun frames(key: String): List<BitmapDrawable> {
        if (hatVersion != Hats.version) { cache.clear(); hatVersion = Hats.version }
        return cache.getOrPut(key) {
            val name = if (spec.anims.containsKey(key)) key else "idle_s"
            val strip = strip(name) ?: return@getOrPut emptyList()
            val hat = Hats.current
            val tools = if (hat != null && name in spec.tools) strip("tools_$name") else null
            val heads = spec.heads[name].orEmpty()
            val (view, mirror) = Hats.viewFor(name.substringAfterLast('_'))
            val n = strip.width / spec.frameW
            (0 until n).map { i ->
                var frame = Bitmap.createBitmap(strip, i * spec.frameW, 0, spec.frameW, strip.height)
                val head = heads.getOrNull(i)
                if (hat != null && head != null) {
                    frame = frame.copy(Bitmap.Config.ARGB_8888, true)
                    val c = Canvas(frame)
                    val (bmp, anchor) = Hats.bitmap(hat, view, mirror)
                    c.drawBitmap(bmp, (head.first - anchor.first).toFloat(), (head.second - anchor.second).toFloat(), null)
                    tools?.let { c.drawBitmap(Bitmap.createBitmap(it, i * spec.frameW, 0, spec.frameW, it.height), 0f, 0f, null) }
                }
                val d = if (hat?.royal == true && head != null) {
                    // královská koruna: svatozář a jiskry (docs/adr/0178) – snímek se překresluje každý tick
                    val fw = spec.frameW; val fh = frame.height
                    object : BitmapDrawable(context.resources, frame) {
                        override fun draw(canvas: Canvas) {
                            super.draw(canvas)
                            cz.uhk.macroflow.pokemon.cosmetic.RoyalAura.draw(canvas, bounds, fw, fh, head, android.os.SystemClock.uptimeMillis())
                        }
                    }
                } else BitmapDrawable(context.resources, frame)
                d.apply { isFilterBitmap = false; setAntiAlias(false) }
            }
        }
    }

    fun durations(key: String): List<Int> = spec.anims[key] ?: spec.anims["idle_s"].orEmpty()

    /** Portrét do deníku: první snímek stání dolů (i s kloboukem), oříznutý na postavu. */
    fun portrait(): Bitmap? = frames("idle_s").firstOrNull()?.bitmap?.let(::crop)

    /** Portrét s libovolným kloboukem (nebo bez) – postavičky ostatních hráčů v raidu (docs/adr/0175). */
    fun portrait(hat: cz.uhk.macroflow.pokemon.cosmetic.Hat?): Bitmap? {
        val strip = strip("idle_s") ?: return null
        var frame = Bitmap.createBitmap(strip, 0, 0, spec.frameW, strip.height)
        val head = spec.heads["idle_s"]?.firstOrNull()
        if (hat != null && head != null) {
            frame = frame.copy(Bitmap.Config.ARGB_8888, true)
            val (view, mirror) = Hats.viewFor("s")
            val (bmp, anchor) = Hats.bitmap(hat, view, mirror)
            Canvas(frame).drawBitmap(bmp, (head.first - anchor.first).toFloat(), (head.second - anchor.second).toFloat(), null)
        }
        return crop(frame)
    }

    private fun crop(src: Bitmap): Bitmap? {
        val px = IntArray(src.width * src.height)
        src.getPixels(px, 0, src.width, 0, 0, src.width, src.height)
        var x0 = src.width; var y0 = src.height; var x1 = -1; var y1 = -1
        for (y in 0 until src.height) for (x in 0 until src.width) if ((px[y * src.width + x] ushr 24) != 0) {
            if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y
        }
        if (x1 < 0) return null
        return Bitmap.createBitmap(src, x0, y0, x1 - x0 + 1, y1 - y0 + 1)
    }
}
