package cz.uhk.macroflow.pokemon.cutscene

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import cz.uhk.macroflow.R
import cz.uhk.macroflow.pokemon.alchemy.AlchemyArt
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Cutscéna „Alchymie“ (docs/adr/0126) při prvním setkání s Charmirrou. Tři záběry, stejné tempo jako „Výheň“:
 *  1. Mlžné jezero: od mola do mlhy, mlha se převaluje, za ní svítí světla.
 *  2. Bludná bažina: od mol(čk)u po chodníku k věži, nad tůněmi tančí bludičky, z komína stoupá růžovo-tyrkysový dým,
 *     okna dýchají, ve dveřích stojí Charmirra.
 *  3. Laboratoř: kotel bublá, lahvičky z něj létají na police, dvě stejné se slijí v záblesku do silnější;
 *     nakonec nad kotlem v paprscích vystoupá Elixír života.
 */
class AlchemyIntroCutsceneView(context: Context) : CutsceneView(context) {

    private fun bmp(res: Int) = BitmapFactory.decodeResource(resources, res, BitmapFactory.Options().apply { inScaled = false })
    private fun scaled(res: Int, div: Int): Bitmap = bmp(res).let { Bitmap.createScaledBitmap(it, it.width / div, it.height / div, false) }

    private val lake = bmp(R.drawable.misty_lake)
    private val swamp = bmp(R.drawable.swamp)
    private val lab = AlchemyArt.bg(context)
    private val charmirra = scaled(R.drawable.makromon_17_charmirra, 10)
    private val charmirraFoot = footOf(charmirra)

    override val world: Bitmap = lake
    override val totalMs = 26_000f

    override fun worldAt(t: Float): Bitmap = when {
        t < CUT1 -> lake
        t < CUT2 -> swamp
        else -> lab
    }

    private val cx0 = AlchemyArt.CORE_X.toFloat(); private val cy0 = AlchemyArt.CORE_Y.toFloat()

    override val shots = listOf(
        Shot(0f, 110f, 200f, 110f), Shot(CUT1 - 1f, 116f, 286f, 150f),
        Shot(CUT1, 40f, 46f, 120f), Shot(9_800f, 66f, 128f, 140f), Shot(12_600f, 104f, 230f, 130f), Shot(CUT2 - 1f, 114f, 282f, 96f),
        Shot(CUT2, cx0 + 90f, cy0 + 150f, 230f), Shot(18_200f, cx0 + 90f, cy0 + 130f, 200f), Shot(21_600f, cx0 + 90f, cy0 + 200f, 170f),
        Shot(26_000f, cx0 + 90f, cy0 + 190f, 190f)
    )

    override val captions = listOf(
        Caption(700f, 3_600f, "Merrin vesloval mlhou dlouho. Pak zvedl veslo a ukázal: „Tam.“"),
        Caption(3_800f, 6_800f, "Za mlhou svítila světla. Na hladině, nad hladinou – a jedno vysoko nad stromy."),
        Caption(7_600f, 10_600f, "Bludná bažina. Bludičky tu svítí na cestu – jen ne vždycky na tu správnou."),
        Caption(10_800f, 14_000f, "Ve věži, která se každý rok nakloní o kousek víc, vaří alchymistka Charmirra."),
        Caption(14_700f, 18_000f, "Kotel vaří sám. Ty jen sléváš – dvě stejné lahvičky dají jednu silnější."),
        Caption(18_200f, 21_400f, "Dvacet stupňů. Od obyčejné zkumavky až po Elixír mudrců."),
        Caption(21_600f, 25_600f, "A kdo slije dva Elixíry mudrců… probudí i to, na co zapomněl celý Svět.")
    )

    private val pixel = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dst = RectF()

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

    private fun px(c: Canvas, x: Float, y: Float, w: Float, h: Float, color: Int, a: Float, toX: (Float) -> Float, toY: (Float) -> Float) {
        fill.shader = null; fill.color = color; fill.alpha = (a * 255).toInt().coerceIn(0, 255)
        c.drawRect(toX(x), toY(y), toX(x + w), toY(y + h), fill)
    }

    private var bubbles = false

    override fun drawActors(c: Canvas, t: Float, toX: (Float) -> Float, toY: (Float) -> Float, scale: Float) {
        when {
            t < CUT1 -> lakeAct(c, t, toX, toY, scale)
            t < CUT2 -> swampAct(c, t, toX, toY, scale)
            else -> labAct(c, t, toX, toY, scale)
        }
        for (cut in listOf(CUT1, CUT2)) {
            val dip = 1f - abs(t - cut) / 700f
            if (dip > 0f) { fill.shader = null; fill.color = Color.BLACK; fill.alpha = (dip * 255).toInt(); c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill) }
        }
    }

    /** Cáry mlhy z art pixelů (jako LakeFxView), houstnou ke konci záběru. */
    private fun lakeAct(c: Canvas, t: Float, toX: (Float) -> Float, toY: (Float) -> Float, s: Float) {
        val thick = (t / CUT1).coerceIn(0f, 1f)
        for (i in 0 until 26) {
            val h = (i * 2654435761L).toInt() ushr 1
            val y0 = 160 + (h / 7) % 150
            val len = 20 + h % 34
            val dir = if (h % 2 == 0) 1 else -1
            val cx = ((h % 220) + dir * t / 1000f * (2f + h % 4)).mod(220f) - 30
            val a = (0.18f + 0.35f * thick) * (0.65f + 0.35f * sin(t / 2500f + i))
            px(c, cx - len / 2f, y0.toFloat(), len.toFloat(), 2f, 0xFFDCE2E8.toInt(), a, toX, toY)
        }
        // světla za mlhou (vzdálená bludička a okno věže)
        val k = 0.5f + 0.5f * sin(t / 400f)
        light(c, toX(140f), toY(296f), s * 6f, 0xFF7EF0D8.toInt(), 0.4f + 0.4f * k)
        light(c, toX(150f), toY(262f), s * 4f, 0xFFC890FF.toInt(), 0.3f + 0.3f * (1 - k))
    }

    private fun wisp(c: Canvas, x: Float, y: Float, core: Int, a: Float, toX: (Float) -> Float, toY: (Float) -> Float, s: Float) {
        light(c, toX(x + 1), toY(y + 1), s * 6f, core, 0.6f * a)
        px(c, x, y, 2f, 2f, core, a, toX, toY)
        px(c, x, y, 1f, 1f, Color.WHITE, a, toX, toY)
    }

    private fun swampAct(c: Canvas, t: Float, toX: (Float) -> Float, toY: (Float) -> Float, s: Float) {
        val pools = listOf(Triple(126f, 86f, 30f), Triple(14f, 168f, 18f), Triple(150f, 226f, 14f), Triple(30f, 290f, 20f))
        var i = 0
        for ((cx, cy, r) in pools) for (k in 0 until (if (r > 25) 4 else 2)) {
            val ph = i * 1.7f; val tt = t / 1000f
            val x = cx + cos(tt * (0.5f + 0.1f * k) + ph) * r * 0.8f
            val y = cy + sin(tt * (0.7f + 0.08f * k) + ph) * r * 0.35f - 6
            val a = ((sin(tt * 0.9f + ph * 3) + 1) / 2 * 1.4f - 0.2f).coerceIn(0f, 1f)
            if (a > 0.05f) wisp(c, x, y, if (i % 3 == 2) 0xFFE070D0.toInt() else 0xFF4ED8B8.toInt(), a, toX, toY, s)
            i++
        }
        // dým z komína a dýchající okna
        val (chx, chy) = cz.uhk.macroflow.pokemon.cave.Swamp.CHIMNEY
        for (k in 0 until 6) {
            val p = (t / 4500f + k / 6f) % 1f
            val n = 1f + (p * 4).toInt()
            px(c, chx + sin(t / 1200f + k * 2f) * 3 + p * 10 - n / 2, chy - p * 46 - n / 2, n, n, if (k % 2 == 0) 0xFFE8A8E0.toInt() else 0xFF9EE8D8.toInt(), 0.45f * (1 - p), toX, toY)
        }
        cz.uhk.macroflow.pokemon.cave.Swamp.WINDOWS.forEachIndexed { j, (wx, wy) ->
            light(c, toX(wx.toFloat()), toY(wy.toFloat()), s * 12f, if (j == 0) 0xFFC890FF.toInt() else 0xFF7EF0D8.toInt(), 0.4f + 0.25f * sin(t / 700f + j * 2))
        }
        // Charmirra ve dveřích (objeví se, jak kamera dojede k věži)
        val appear = ((t - 11_000f) / 900f).coerceIn(0f, 1f)
        if (appear > 0f) {
            val fx = cz.uhk.macroflow.pokemon.cave.Swamp.CHARMIRRA_X.toFloat(); val fy = cz.uhk.macroflow.pokemon.cave.Swamp.CHARMIRRA_Y.toFloat()
            val w = 30f; val kk = w / charmirra.width; val breath = 1f + 0.025f * sin(t / 380f)
            val h = charmirra.height * kk * breath
            dst.set(toX(fx - w / 2), toY(fy - charmirraFoot * kk * breath), toX(fx + w / 2), toY(fy - charmirraFoot * kk * breath + h))
            light(c, dst.centerX(), dst.centerY(), s * 18f, 0xFFFFB4E0.toInt(), 0.35f * appear)
            pixel.alpha = (255 * appear).toInt(); c.drawBitmap(charmirra, null, dst, pixel); pixel.alpha = 255
        }
    }

    /** Lahvičky, které v laboratoři přiletí z kotle: čas, místo na polici, tier. Dvě dvojky se pak slijí. */
    private val flights = listOf(Triple(15_000f, 0, 1), Triple(15_700f, 1, 1), Triple(16_400f, 2, 2), Triple(17_100f, 6, 2),
        Triple(18_600f, 3, 5), Triple(19_100f, 7, 9), Triple(19_600f, 8, 13), Triple(20_100f, 12, 17))
    private val mergeAt = 17_900f

    private fun labAct(c: Canvas, t: Float, toX: (Float) -> Float, toY: (Float) -> Float, s: Float) {
        if (!bubbles && t > CUT2 + 400f) {
            bubbles = true
            cz.uhk.macroflow.pokemon.audio.GameAudio.sfx(context, cz.uhk.macroflow.pokemon.audio.GameAudio.Sfx.BUBBLES)
        }
        val kx = cx0 + AlchemyArt.CAUL_X; val ky = cy0 + AlchemyArt.CAUL_Y
        // svíčky
        AlchemyArt.CANDLES.forEachIndexed { i, (x, y) ->
            light(c, toX(x.toFloat()), toY(y.toFloat()), s * 14f, 0xFFFFB050.toInt(), 0.35f + 0.15f * sin(t / 110f + i * 2))
        }
        // oheň a hladina (zeleně, s vlnkami a bublinkami)
        val fires = AlchemyArt.fire(context)
        val fr = fires[(t / 120f).toInt() % fires.size]
        dst.set(toX(kx + 18), toY(ky + AlchemyArt.CH - 15), toX(kx + 18 + 36), toY(ky + AlchemyArt.CH + 1)); c.drawBitmap(fr, null, dst, pixel)
        light(c, toX(kx + 36), toY(ky + AlchemyArt.CH - 6), s * 34f, 0x88E05ADC.toInt(), 0.7f)
        val col = AlchemyArt.liquid(13)
        for (dy in -AlchemyArt.LIQ_RY..AlchemyArt.LIQ_RY) for (dx in -AlchemyArt.LIQ_RX..AlchemyArt.LIQ_RX) {
            val e = (dx * dx) / (AlchemyArt.LIQ_RX * AlchemyArt.LIQ_RX).toFloat() + (dy * dy) / (AlchemyArt.LIQ_RY * AlchemyArt.LIQ_RY).toFloat()
            if (e > 1f) continue
            val v = 1.4f - dy * 0.12f + (sin(dx * 0.45f + t / 330f + dy * 0.8f) + 0.8f * sin(dx * 0.17f - t / 470f)) * 0.35f - e * 0.6f
            px(c, kx + AlchemyArt.LIQ_CX + dx, ky + AlchemyArt.LIQ_CY + dy, 1f, 1f, col[v.toInt().coerceIn(0, 3)], 1f, toX, toY)
        }
        light(c, toX(kx + 36), toY(ky + 6), s * 60f, 0x5530D0A0, 0.8f)
        // pára
        for (k in 0 until 6) {
            val p = (t / 3500f + k / 6f) % 1f; val n = 1f + (p * 3).toInt()
            px(c, kx + 16 + k * 8 + sin(t / 900f + k) * 3, ky + 6 - p * 44, n, n, 0xFFC8E6E1.toInt(), 0.35f * (1 - p), toX, toY)
        }
        val k = AlchemyArt.cauldron(context)
        dst.set(toX(kx), toY(ky), toX(kx + k.width), toY(ky + k.height)); c.drawBitmap(k, null, dst, pixel)
        // lahvičky: letí obloukem z kotle na polici; dvojky na místech 2 a 6 se slijí do trojky na místě 2
        for ((start, slot, tier0) in flights) {
            if (t < start) continue
            val p = ((t - start) / 600f).coerceIn(0f, 1f)
            val merged = slot == 6 && t >= mergeAt - 600f
            if (merged) continue
            val tier = if (slot == 2 && t >= mergeAt) 3 else tier0
            val ex = cx0 + AlchemyArt.slotX(slot); val ey = cy0 + AlchemyArt.slotY(slot)
            val sx = kx + 24f; val sy = ky - 20f
            val q = 1 - p; val mx = (sx + ex) / 2; val my = minOf(sy, ey) - 40
            val x = q * q * sx + 2 * q * p * mx + p * p * ex; val y = q * q * sy + 2 * q * p * my + p * p * ey
            val b = AlchemyArt.flask(context, tier)
            var z = 1f
            if (slot == 2 && t in mergeAt..mergeAt + 420f) z = 1f + 0.35f * sin((t - mergeAt) / 420f * Math.PI.toFloat())
            dst.set(toX(x + 12 - 12 * z), toY(y + 32 - 32 * z), toX(x + 12 + 12 * z), toY(y + 32)); c.drawBitmap(b, null, dst, pixel)
            if (tier >= 10) light(c, toX(x + 12), toY(y + 18), s * 14f, AlchemyArt.liquid(tier)[2], 0.35f + 0.15f * sin(t / 300f))
        }
        // slévání: lahvička z místa 6 přeletí na místo 2, záblesk a jiskry
        if (t in mergeAt - 600f..mergeAt) {
            val p = ((t - (mergeAt - 600f)) / 600f)
            val ax = cx0 + AlchemyArt.slotX(6); val ay = cy0 + AlchemyArt.slotY(6)
            val bx = cx0 + AlchemyArt.slotX(2); val by = cy0 + AlchemyArt.slotY(2)
            val x = ax + (bx - ax) * p; val y = ay + (by - ay) * p - sin(p * Math.PI.toFloat()) * 16
            val b = AlchemyArt.flask(context, 2)
            dst.set(toX(x), toY(y), toX(x + 24), toY(y + 32)); c.drawBitmap(b, null, dst, pixel)
        }
        val flash = 1f - abs(t - mergeAt) / 380f
        if (flash > 0f) {
            val bx = cx0 + AlchemyArt.slotX(2) + 12; val by = cy0 + AlchemyArt.slotY(2) + 18
            light(c, toX(bx), toY(by), s * 30f, 0xFFFFE6A0.toInt(), flash)
            for (i in 0 until 12) {
                val a = i / 12f * 6.283f; val r = (1 - flash) * 16f
                px(c, bx + cos(a) * r, by + sin(a) * r, 1f, 1f, 0xFFFFD0EA.toInt(), flash, toX, toY)
            }
        }
        // Elixír života nad kotlem v paprscích (22,0 s →)
        val rise = ((t - 22_000f) / 1_800f).coerceIn(0f, 1f)
        if (rise > 0f) {
            val ex = kx + 36; val ey = ky - 18 - rise * 30 + sin(t / 500f) * 1.5f
            c.save(); c.rotate(t / 45f, toX(ex), toY(ey))
            fill.shader = null; fill.color = 0xFFFFE08A.toInt(); fill.alpha = (80 * rise).toInt()
            val path = Path()
            for (r in 0 until 12) {
                val a0 = Math.toRadians(r * 30.0 - 5); val a1 = Math.toRadians(r * 30.0 + 5)
                path.moveTo(toX(ex), toY(ey))
                path.lineTo(toX(ex) + cos(a0).toFloat() * s * 60f, toY(ey) + sin(a0).toFloat() * s * 60f)
                path.lineTo(toX(ex) + cos(a1).toFloat() * s * 60f, toY(ey) + sin(a1).toFloat() * s * 60f)
                path.close()
            }
            c.drawPath(path, fill); c.restore()
            light(c, toX(ex), toY(ey), s * 40f, 0xFFB6FF8A.toInt(), 0.75f * rise)
            val e = AlchemyArt.elixir(context)
            val z = 0.6f + 0.4f * rise
            dst.set(toX(ex - 12 * z), toY(ey - 16 * z), toX(ex + 12 * z), toY(ey + 16 * z))
            pixel.alpha = (255 * rise).toInt(); c.drawBitmap(e, null, dst, pixel); pixel.alpha = 255
        }
    }

    companion object {
        private const val CUT1 = 7_000f
        private const val CUT2 = 14_200f
    }
}
