package cz.uhk.macroflow.pokemon.cutscene

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import cz.uhk.macroflow.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Cutscéna „Oživení“ (docs/adr/0128) u lebky Prastarého v Písečné hrobce. Všechno v měřítku mapy (1 px = 1 art px):
 *  1. Lahvička s Elixírem života se nakloní a růžové kapky stékají na obří lebku.
 *  2. Písek se chvěje, očnice se rozzáří… a zhasne. Prastarý spí dál.
 *  3. Zpod čelisti vyklouzne malinká lebečka axolotla, elixír se k ní slétne, nad ní se točí šroubovice DNA.
 *  4. Záblesk – na jejím místě sedí Axlu.
 */
class RevivalCutsceneView(context: Context) : CutsceneView(context) {

    private fun bmp(res: Int) = BitmapFactory.decodeResource(resources, res, BitmapFactory.Options().apply { inScaled = false })

    private val tomb = bmp(R.drawable.sand_tomb)
    private val skull = bmp(R.drawable.axlu_skull)
    private val axlu = bmp(R.drawable.makromon_31_axlu).let { Bitmap.createScaledBitmap(it, it.width / 10, it.height / 10, false) }
    private val axluFoot = footOf(axlu)
    private val flask = flaskBitmap()

    override val world: Bitmap = tomb
    override val totalMs = 19_500f

    override val shots = listOf(
        Shot(0f, 88f, 572f, 150f), Shot(2_600f, 86f, 574f, 120f), Shot(6_000f, 86f, 578f, 110f),
        Shot(8_600f, 86f, 578f, 116f), Shot(10_400f, 116f, 592f, 100f), Shot(13_200f, 140f, 598f, 76f),
        Shot(15_800f, 148f, 596f, 66f), Shot(16_200f, 140f, 584f, 112f), Shot(19_500f, 138f, 582f, 118f)
    )

    override val captions = listOf(
        Caption(500f, 2_600f, "Sedm kolíků, sedm částí. Kostra Prastarého je zase celá."),
        Caption(2_800f, 5_800f, "Elixír života stéká po lebce. Pomalu – ať se vsákne."),
        Caption(6_100f, 8_500f, "Písek se zachvěje. Očnice Prastarého se rozsvítí…"),
        Caption(8_700f, 10_300f, "…a zhasne. Prastarý spí dál."),
        Caption(10_600f, 13_100f, "Pod čelistí se něco pohne. Malinká lebečka – a v kostěných žábrách pořád teplá DNA."),
        Caption(13_300f, 15_600f, "Elixír si našel, koho má budit."),
        Caption(16_300f, 19_200f, "Axlu! První jméno, které Svět zapomněl. Bylo malé.")
    )

    private val pixel = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dst = RectF()
    private val m = Matrix()

    private fun footOf(b: Bitmap): Int {
        var f = b.height - 1
        while (f > 0 && (0 until b.width).none { (b.getPixel(it, f) ushr 24) != 0 }) f--
        return f
    }

    /** Malá lahvička s Elixírem života v měřítku mapy (9 × 12 px), ručně po pixelech. */
    private fun flaskBitmap(): Bitmap {
        val rows = listOf(
            "...ooo...", "..okkco..", "...ooo...", "...owo...", "...ogo...", "..owggo..",
            ".oLLlllo.", "oLwLllldo", "oLLlllddo", "olllllddo", ".olllddo.", "..ooooo.."
        )
        val pal = mapOf('o' to 0xFF3A2628.toInt(), 'k' to 0xFFC8966A.toInt(), 'c' to 0xFF9A6A44.toInt(),
            'w' to 0xFFFFFFFF.toInt(), 'g' to 0xFFD8EEF6.toInt(), 'L' to 0xFFFFC2D8.toInt(),
            'l' to 0xFFFF7EAE.toInt(), 'd' to 0xFFC84A80.toInt())
        val b = Bitmap.createBitmap(9, rows.size, Bitmap.Config.ARGB_8888)
        rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> pal[ch]?.let { b.setPixel(x, y, it) } } }
        return b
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

    private fun seg(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)

    override fun shake(t: Float): Pair<Float, Float> {
        if (t !in 6_400f..8_500f) return 0f to 0f
        val k = sin(seg(t, 6_400f, 8_500f) * Math.PI.toFloat()) * width / 90f
        return (sin(t / 23f) * k) to (cos(t / 31f) * k * 0.6f)
    }

    override fun drawActors(c: Canvas, t: Float, toX: (Float) -> Float, toY: (Float) -> Float, scale: Float) {
        pourAct(c, t, toX, toY, scale)
        awakeAct(c, t, toX, toY, scale)
        if (t >= 10_400f) tinyAct(c, t, toX, toY, scale)
    }

    /** 1. Lahvička se nakloní nad temenem lebky a kapky stékají dolů. */
    private fun pourAct(c: Canvas, t: Float, toX: (Float) -> Float, toY: (Float) -> Float, s: Float) {
        if (t !in 2_400f..6_400f) return
        val appear = minOf(seg(t, 2_400f, 2_900f), 1f - seg(t, 5_900f, 6_400f))
        val tilted = t > 3_400f
        val bob = sin(t / 260f) * 0.6f
        val fx = 78f; val fy = 536f + bob + (1f - seg(t, 2_400f, 3_000f)) * -6f
        pixel.alpha = (255 * appear).toInt()
        c.save()
        if (tilted) { m.setRotate(90f, toX(fx + 4.5f), toY(fy + 6f)); c.concat(m) }
        dst.set(toX(fx), toY(fy), toX(fx + 9f), toY(fy + 12f)); c.drawBitmap(flask, null, dst, pixel)
        c.restore(); pixel.alpha = 255
        light(c, toX(fx + 4.5f), toY(fy + 8f), s * 7f, 0xFFFF7EAE.toInt(), 0.35f * appear * (0.7f + 0.3f * sin(t / 180f)))
        // kapky: z hrdla (po naklonění vpravo) dolů na temeno (y ≈ 560)
        if (t in 3_500f..5_800f) for (i in 0 until 7) {
            val life = ((t - 3_500f) / 520f + i / 7f) % 1f
            val y = fy + 6f + life * (560f - fy - 6f)
            val a = 0.9f * (1f - life * 0.4f)
            px(c, fx + 11f + (i % 2) * 0.5f, y, 1f, 2f, 0xFFFF7EAE.toInt(), a, toX, toY)
            if (i % 3 == 0) px(c, fx + 11f, y, 1f, 1f, 0xFFFFD6E6.toInt(), a, toX, toY)
        }
        // vsakování: růžová skvrna na temeni
        val soak = seg(t, 3_800f, 5_800f)
        if (soak > 0f) light(c, toX(89f), toY(563f), s * (4f + 10f * soak), 0xFFFF7EAE.toInt(), 0.45f * soak * appear.coerceAtLeast(0.6f))
    }

    /** 2. Obří lebka se rozzáří – a zhasne. */
    private fun awakeAct(c: Canvas, t: Float, toX: (Float) -> Float, toY: (Float) -> Float, s: Float) {
        if (t !in 5_800f..9_400f) return
        val up = seg(t, 5_800f, 8_300f); val off = 1f - seg(t, 8_500f, 8_900f)
        val k = up * off
        if (k <= 0f) return
        val pulse = 0.75f + 0.25f * sin(t / 90f)
        light(c, toX(86f), toY(580f), s * (20f + 26f * up), 0xFFFF8CB8.toInt(), 0.55f * k * pulse)
        light(c, toX(72.5f), toY(578.5f), s * (4f + 5f * up), 0xFFFFE0EE.toInt(), 0.95f * k * pulse)     // očnice
        // písek odskakuje od lebky
        for (i in 0 until 14) {
            val h = (i * 2654435761L).toInt() ushr 1
            val ph = ((t / 700f) + i / 14f) % 1f
            val x = 52f + h % 68; val y = 598f - ph * (5f + h % 6)
            px(c, x, y, 1f, 1f, 0xFFF0C48A.toInt(), k * (1f - ph), toX, toY)
        }
        // poslední jiskra v očnici dohasne
        if (t > 8_500f) light(c, toX(72.5f), toY(578.5f), s * 2f, 0xFFFFE0EE.toInt(), 0.8f * (1f - seg(t, 8_500f, 9_400f)))
    }

    /** 3.–4. Lebečka vyklouzne zpod čelisti, ožije a je z ní Axlu. */
    private fun tinyAct(c: Canvas, t: Float, toX: (Float) -> Float, toY: (Float) -> Float, s: Float) {
        val jawX = 119f; val footY = 606f; val homeX = 150f
        val slide = seg(t, 11_000f, 12_600f).let { it * it * (3 - 2 * it) }
        val sx = homeX - (1f - slide) * 40f - skull.width / 2f
        val sy = footY - skull.height + if (t in 12_400f..12_800f) -abs(sin((t - 12_400f) / 400f * Math.PI.toFloat())) * 2f else 0f
        // písek se sype zpod čelisti
        if (t in 10_400f..12_900f) for (i in 0 until 10) {
            val ph = ((t - 10_400f) / 600f + i / 10f) % 1f
            px(c, jawX - 2f + (i % 4), 596f + ph * 9f, 1f, 1f, 0xFFE8B47A.toInt(), 0.9f * (1f - ph), toX, toY)
        }
        val flash = 1f - abs(t - 15_900f) / 320f
        if (t < 15_900f) {
            // lebečka: vylézá zpod čelisti (klip u hrany čelisti), světle růžová záře sílí
            val charge = seg(t, 13_200f, 15_800f)
            light(c, toX(homeX), toY(footY - 8f), s * (6f + 14f * charge), 0xFFFF8CB8.toInt(), 0.2f + 0.6f * charge)
            c.save(); c.clipRect(toX(jawX), toY(560f), toX(220f), toY(640f))
            dst.set(toX(sx), toY(sy), toX(sx + skull.width), toY(sy + skull.height)); c.drawBitmap(skull, null, dst, pixel)
            c.restore()
            if (charge > 0f) dna(c, t, homeX, footY - skull.height - 2f, charge, toX, toY)
            // poslední kapky elixíru se k ní slétají z temene obří lebky
            if (t in 13_200f..15_600f) for (i in 0 until 6) {
                val ph = ((t - 13_200f) / 900f + i / 6f) % 1f
                val x = 89f + (homeX - 89f) * ph; val y = 563f + (footY - 10f - 563f) * ph - sin(ph * Math.PI.toFloat()) * 10f
                px(c, x, y, 1f, 1f, 0xFFFF7EAE.toInt(), 0.9f, toX, toY)
            }
        } else {
            // Axlu: poskočí a rozhlíží se, kolem jiskřičky a srdíčka
            val hop = if (t in 16_000f..16_600f) abs(sin((t - 16_000f) / 600f * Math.PI.toFloat())) * 5f
                else if (t in 17_600f..18_000f) abs(sin((t - 17_600f) / 400f * Math.PI.toFloat())) * 2f else 0f
            val ax = homeX - axlu.width / 2f; val ay = footY - axluFoot - 1 - hop
            light(c, toX(homeX), toY(footY - 20f), s * 30f, 0xFFFFB8D0.toInt(), 0.35f * (1f - seg(t, 16_000f, 19_000f) * 0.6f))
            dst.set(toX(ax), toY(ay), toX(ax + axlu.width), toY(ay + axlu.height)); c.drawBitmap(axlu, null, dst, pixel)
            for (i in 0 until 8) {
                val ph = ((t - 16_000f) / 1400f + i / 8f) % 1f
                val ang = i * 0.785f + t / 1800f
                val r = 22f + ph * 12f
                val x = homeX + cos(ang) * r; val y = footY - 28f + sin(ang) * r * 0.7f - ph * 6f
                px(c, x, y, 1f, 1f, if (i % 2 == 0) 0xFFFFE0EE.toInt() else 0xFF8CF0E0.toInt(), 1f - ph, toX, toY)
            }
            heart(c, homeX + 18f, footY - 58f - seg(t, 17_000f, 19_000f) * 8f, seg(t, 16_800f, 17_300f) * (1f - seg(t, 18_600f, 19_300f)), toX, toY)
        }
        if (flash > 0f) { fill.shader = null; fill.color = Color.WHITE; fill.alpha = (flash * 255).toInt(); c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill) }
    }

    /** Šroubovice DNA nad lebečkou: dvě vlákna (růžové a tyrkysové), mezi nimi příčky. */
    private fun dna(c: Canvas, t: Float, x: Float, base: Float, k: Float, toX: (Float) -> Float, toY: (Float) -> Float) {
        val n = (4 + 10 * k).toInt()
        for (i in 0 until n) {
            val y = base - i * 2f - k * 3f
            val ph = t / 260f + i * 0.62f
            val a = sin(ph) * 5f; val front = cos(ph) > 0
            val alpha = k * (1f - i / (n + 2f))
            if (i % 2 == 0) { var r = -abs(a).toInt() + 1; while (r < abs(a).toInt()) { px(c, x + r, y, 1f, 1f, 0xFFFFE0EE.toInt(), alpha * 0.35f, toX, toY); r++ } }
            px(c, x + a, y, 1f, 1f, 0xFFFF7EAE.toInt(), alpha * if (front) 1f else 0.5f, toX, toY)
            px(c, x - a, y, 1f, 1f, 0xFF7EE6D8.toInt(), alpha * if (front) 0.5f else 1f, toX, toY)
        }
    }

    private fun heart(c: Canvas, x: Float, y: Float, a: Float, toX: (Float) -> Float, toY: (Float) -> Float) {
        if (a <= 0f) return
        val rows = listOf(".o.o.", "ooooo", "ooooo", ".ooo.", "..o..")
        rows.forEachIndexed { r, row -> row.forEachIndexed { col, ch -> if (ch == 'o') px(c, x + col, y + r, 1f, 1f, if (r == 1 && col == 1) 0xFFFFE0EE.toInt() else 0xFFFF6E9E.toInt(), a, toX, toY) } }
    }
}
