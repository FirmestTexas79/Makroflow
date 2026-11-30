package cz.uhk.macroflow.pokemon.cutscene

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import cz.uhk.macroflow.R
import cz.uhk.macroflow.pokemon.forge.ForgeArt
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Cutscéna „Výheň“ (docs/adr/0126) při prvním vstupu za Magmorem. Tři záběry:
 *  1. Hory: kovárna u cesty, z komína se kouří, v okně a ve dveřích žhne výheň.
 *  2. Stará kovárna: od dveří přes kovadlinu k peci, u kovadliny stojí Magmor, z ústí pece sem tam odletí jiskra.
 *  3. Výheň zblízka: čtyři šlápnutí na měch – oheň se rozhoří, jiskry a uhlíky vyletí, kamera se zachvěje;
 *     nad pecí se pak z taveniny vynoří tři relikvie (nejdřív jako stíny, pak se rozzáří).
 */
class ForgeIntroCutsceneView(context: Context) : CutsceneView(context) {

    private fun bmp(res: Int) = BitmapFactory.decodeResource(resources, res, BitmapFactory.Options().apply { inScaled = false })
    private fun scaled(res: Int, div: Int): Bitmap = bmp(res).let { Bitmap.createScaledBitmap(it, it.width / div, it.height / div, false) }

    /** Hory jsou v drawable 4× zvětšené (172 × 384 art px). */
    private val mountains = scaled(R.drawable.mountains, 4)
    private val smithy = bmp(R.drawable.smithy)
    /** Dílna s pecí: pozadí Výhně a pec na svém místě (stejné měřítko pixelů jako v minihře). */
    private val forge: Bitmap = bmp(R.drawable.forge_bg).copy(Bitmap.Config.ARGB_8888, true).also {
        Canvas(it).drawBitmap(ForgeArt.furnace(context), ForgeArt.BG_FURNACE_X.toFloat(), ForgeArt.BG_FURNACE_Y.toFloat(), null)
    }
    private val magmor = scaled(R.drawable.makromon_47_magmor, 10)
    private val magmorFoot = footOf(magmor)

    override val world: Bitmap = mountains
    override val totalMs = 25_600f

    override fun worldAt(t: Float): Bitmap = when {
        t < CUT1 -> mountains
        t < CUT2 -> smithy
        else -> forge
    }

    override val shots = listOf(
        Shot(0f, 112f, 286f, 150f), Shot(4_000f, 110f, 300f, 96f), Shot(CUT1 - 1f, 114f, 312f, 70f),
        Shot(CUT1, 88f, 300f, 160f), Shot(10_200f, 70f, 190f, 130f), Shot(CUT2 - 1f, 96f, 150f, 96f),
        Shot(CUT2, 200f, 330f, 280f), Shot(17_600f, FX, 380f, 190f), Shot(20_000f, FX, 330f, 220f), Shot(25_600f, FX, 320f, 240f)
    )

    override val captions = listOf(
        Caption(700f, 3_900f, "Vysoko v Horách stojí kovárna. Výheň v ní nikdy úplně nevyhasla."),
        Caption(4_100f, 6_800f, "Jen ji dlouho nikdo nerozdmýchal."),
        Caption(7_500f, 10_700f, "U kovadliny stojí kovář Magmor. Po šupinách mu běží žhavé žilky."),
        Caption(10_900f, 13_900f, "„Výheň pozná, jestli jsi chodil a spal,“ zabručí. „Unavená ruka kove křivě.“"),
        Caption(14_500f, 17_900f, "Šlápni na měch. Každý dech výhně dá uhlíky – a za uhlíky se kove."),
        Caption(18_100f, 21_400f, "Až ji rozpálíš do běla, přetavíš ji. Začneš znovu…"),
        Caption(21_600f, 25_200f, "…ale z taveniny se ukove něco, co už nikdy nevychladne.")
    )

    private val pixel = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dst = RectF()
    private val shadow = PorterDuffColorFilter(0xFF120804.toInt(), PorterDuff.Mode.SRC_ATOP)

    /** Šlápnutí na měch ve třetím záběru. */
    private val pumps = listOf(15_000f, 15_800f, 16_500f, 17_100f)

    override fun shake(t: Float): Pair<Float, Float> {
        val hit = pumps.lastOrNull { t >= it } ?: return 0f to 0f
        val age = (t - hit) / 240f
        if (age > 1f) return 0f to 0f
        val amp = 5f * (1f - age)
        return sin(t / 13f) * amp to cos(t / 17f) * amp * 0.6f
    }

    private fun footOf(b: Bitmap): Int {
        var f = b.height - 1
        while (f > 0 && (0 until b.width).none { (b.getPixel(it, f) ushr 24) != 0 }) f--
        return f
    }

    private fun light(c: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) {
        if (a <= 0f || r <= 0f) return
        glow.shader = RadialGradient(x, y, r, intArrayOf(color, color and 0x00FFFFFF), null, Shader.TileMode.CLAMP)
        glow.alpha = (a * 255).toInt().coerceIn(0, 255)
        c.drawCircle(x, y, r, glow)
    }

    /** Hranatý art pixel (velikost [n] art px) – kouř, jiskry, uhlíky. */
    private fun px(c: Canvas, x: Float, y: Float, n: Float, color: Int, a: Float, toX: (Float) -> Float, toY: (Float) -> Float) {
        fill.shader = null; fill.color = color; fill.alpha = (a * 255).toInt().coerceIn(0, 255)
        c.drawRect(toX(x), toY(y), toX(x + n), toY(y + n), fill)
    }

    private var whoosh = false

    override fun drawActors(c: Canvas, t: Float, toX: (Float) -> Float, toY: (Float) -> Float, scale: Float) {
        when {
            t < CUT1 -> mountainAct(c, t, toX, toY, scale)
            t < CUT2 -> smithyAct(c, t, toX, toY, scale)
            else -> forgeAct(c, t, toX, toY, scale)
        }
        for (cut in listOf(CUT1, CUT2)) {
            val dip = 1f - abs(t - cut) / 700f
            if (dip > 0f) { fill.shader = null; fill.color = Color.BLACK; fill.alpha = (dip * 255).toInt(); c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill) }
        }
    }

    private fun mountainAct(c: Canvas, t: Float, toX: (Float) -> Float, toY: (Float) -> Float, s: Float) {
        // kouř z komína: hranaté obláčky, stoupají, rostou a slábnou
        for (i in 0 until 7) {
            val p = ((t / 4200f) + i / 7f) % 1f
            val x = 105f + sin(t / 900f + i) * 2f + p * 6f
            val y = 284f - p * 36f
            val n = 1f + (p * 4).toInt()
            px(c, x - n / 2, y - n / 2, n, 0xFFB8B0A8.toInt(), 0.55f * (1 - p), toX, toY)
        }
        // žár v okně a pootevřených dveřích dýchá
        val k = 0.6f + 0.3f * sin(t / 260f) + 0.1f * sin(t / 71f)
        light(c, toX(102.5f), toY(313f), s * 7f, 0xFFFFB04A.toInt(), k * 0.7f)
        light(c, toX(116f), toY(318f), s * 9f, 0xFFFF8A2A.toInt(), k * 0.8f)
    }

    private fun smithyAct(c: Canvas, t: Float, toX: (Float) -> Float, toY: (Float) -> Float, s: Float) {
        val (mx, my) = cz.uhk.macroflow.pokemon.cave.Smithy.FURNACE_MOUTH
        val k = 0.6f + 0.25f * sin(t / 240f) + 0.15f * sin(t / 57f)
        light(c, toX(mx.toFloat()), toY(my.toFloat()), s * 40f, 0x55FF8A2A, k)
        light(c, toX(mx.toFloat()), toY(my.toFloat()), s * 10f, 0xFFFFC060.toInt(), k * 0.8f)
        // jiskry z ústí
        for (i in 0 until 6) {
            val p = ((t / 1300f) + i / 6f) % 1f
            val x = mx + sin(i * 2.3f + t / 700f) * 6f + (i - 3) * p * 4
            val y = my - p * 26f
            px(c, x, y, 1f, if (i % 2 == 0) 0xFFFFD254.toInt() else 0xFFFF8A2A.toInt(), 1f - p, toX, toY)
        }
        // Magmor u kovadliny (pata jako na mapě), lehce dýchá; po šupinách mu přebíhá žár
        val (fx, fy) = cz.uhk.macroflow.pokemon.cave.Smithy.MAGMOR_X.toFloat() to cz.uhk.macroflow.pokemon.cave.Smithy.MAGMOR_Y.toFloat()
        val w = 32f; val kk = w / magmor.width; val breath = 1f + 0.02f * sin(t / 400f)
        val h = magmor.height * kk * breath
        dst.set(toX(fx - w / 2), toY(fy - magmorFoot * kk * breath), toX(fx + w / 2), toY(fy - magmorFoot * kk * breath + h))
        c.save(); c.scale(-1f, 1f, dst.centerX(), 0f)
        pixel.alpha = 255; c.drawBitmap(magmor, null, dst, pixel)
        c.restore()
        light(c, toX(fx), toY(fy - 14f), s * 16f, 0x40FF7A30, 0.6f + 0.4f * sin(t / 330f))
    }

    private fun forgeAct(c: Canvas, t: Float, toX: (Float) -> Float, toY: (Float) -> Float, s: Float) {
        if (!whoosh && t >= pumps.first()) {
            whoosh = true
            cz.uhk.macroflow.pokemon.audio.GameAudio.sfx(context, cz.uhk.macroflow.pokemon.audio.GameAudio.Sfx.FIRE_WHOOSH)
        }
        val mx = ForgeArt.BG_FURNACE_X + 64f; val my = ForgeArt.BG_FURNACE_Y + 98f
        // žár: s každým šlápnutím víc
        val heat = (pumps.count { t >= it } / 4f).coerceAtMost(1f) * 0.7f + 0.3f +
            (pumps.lastOrNull { t >= it }?.let { (1f - (t - it) / 500f).coerceIn(0f, 1f) * 0.4f } ?: 0f)
        light(c, toX(mx), toY(my), s * (60f + 50f * heat), 0x66FF8A30, heat)
        // oheň v ústí (4 snímky, rychleji se žárem)
        val fires = ForgeArt.fire(context)
        val fr = fires[((t / (130f - 70f * heat)).toInt()) % fires.size]
        val fx = ForgeArt.BG_FURNACE_X + 44f; val fy = ForgeArt.BG_FURNACE_Y + 82f
        val grow = 0.7f + 0.5f * heat
        dst.set(toX(fx + 20 - 20 * grow), toY(fy + 30 - 30 * grow), toX(fx + 20 + 20 * grow), toY(fy + 30))
        pixel.alpha = 255; c.drawBitmap(fr, null, dst, pixel)
        // jiskry a uhlíky po každém šlápnutí
        for ((k, hit) in pumps.withIndex()) {
            val age = (t - hit) / 1400f
            if (age !in 0f..1f) continue
            for (i in 0 until 14) {
                val a = i / 14f * 3.1f + k
                val x = mx + cos(a) * age * (20f + i % 4 * 8)
                val y = my - sin(a) * age * 34f - age * 12f + age * age * 26f
                px(c, x, y, if (i % 5 == 0) 2f else 1f, if (i % 2 == 0) 0xFFFFD254.toInt() else 0xFFFF7A2A.toInt(), 1f - age, toX, toY)
            }
            // „+uhlíky“ – malý žhavý uhlík vystoupá a zmizí
            px(c, mx - 4f + k * 3, my - 30f - age * 30f, 3f, 0xFF3A2018.toInt(), 1f - age, toX, toY)
            px(c, mx - 3f + k * 3, my - 29f - age * 30f, 1f, 0xFFFFA040.toInt(), 1f - age, toX, toY)
        }
        // relikvie: tři nad pecí, nejdřív stíny, pak se rozzáří (18,6–25 s)
        val appear = ((t - 18_600f) / 1_400f).coerceIn(0f, 1f)
        if (appear <= 0f) return
        val lit = ((t - 21_800f) / 1_600f).coerceIn(0f, 1f)
        val glowCols = intArrayOf(0xFFFF8A2A.toInt(), 0xFF5FE8F0.toInt(), 0xFFFFD25A.toInt())
        for (i in 0 until 3) {
            val rx = mx + (i - 1) * 46f
            val ry = ForgeArt.BG_FURNACE_Y - 20f - (if (i == 1) 12f else 0f) + sin(t / 600f + i) * 2f
            val rise = (1f - appear) * 20f
            if (lit > 0f) {
                // paprsky za relikvií
                c.save(); c.rotate(t / 40f + i * 40, toX(rx), toY(ry + rise))
                fill.shader = null; fill.color = glowCols[i]; fill.alpha = (70 * lit).toInt()
                val path = Path()
                for (r in 0 until 8) {
                    val a0 = Math.toRadians(r * 45.0 - 6); val a1 = Math.toRadians(r * 45.0 + 6)
                    path.moveTo(toX(rx), toY(ry + rise))
                    path.lineTo(toX(rx) + cos(a0).toFloat() * s * 34f, toY(ry + rise) + sin(a0).toFloat() * s * 34f)
                    path.lineTo(toX(rx) + cos(a1).toFloat() * s * 34f, toY(ry + rise) + sin(a1).toFloat() * s * 34f)
                    path.close()
                }
                c.drawPath(path, fill); c.restore()
                light(c, toX(rx), toY(ry + rise), s * 26f, glowCols[i], 0.7f * lit)
            }
            val b = ForgeArt.relic(context, i)
            val half = ForgeArt.RELIC / 2f
            dst.set(toX(rx - half), toY(ry + rise - half), toX(rx + half), toY(ry + rise + half))
            pixel.colorFilter = if (lit < 1f) shadow else null
            pixel.alpha = (255 * appear).toInt()
            c.drawBitmap(b, null, dst, pixel)
            if (lit in 0.01f..0.99f) { pixel.colorFilter = null; pixel.alpha = (255 * lit * appear).toInt(); c.drawBitmap(b, null, dst, pixel) }
            pixel.colorFilter = null; pixel.alpha = 255
        }
    }

    companion object {
        private const val CUT1 = 7_000f
        private const val CUT2 = 14_200f
        private const val FX = ForgeArt.BG_FURNACE_X + 64f
    }
}
