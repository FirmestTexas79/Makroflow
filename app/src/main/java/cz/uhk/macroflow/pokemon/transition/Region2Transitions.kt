package cz.uhk.macroflow.pokemon.transition

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

// Přechody do lokací regionu 2 (Akt II za Branou světů, docs/adr/0130). Každá lokace má vlastní scénu.

// ─────────────────────────────────────────────────────────────────────────────
// Ozvěna: zvon ve středu udeří, z něj se rozběhnou kamenné kruhy ozvěny, pak se ozvěna vrátí a rozplyne
// ─────────────────────────────────────────────────────────────────────────────

class EchoBellScene(w: Int, h: Int) : PhasedScene(w, h) {
    private val STONE = pal(0x5A3A2A, 0x7A5036, 0x9A6A44, 0xB88858, 0xD4A874, 0xEAC894)
    private val BRONZE = pal(0x3A2410, 0x6A4418, 0x9A6A24, 0xC8963A, 0xF0C860, 0xFFF0B0)
    private val RING = 9f

    override fun render(t: Long, out: IntArray) {
        val reach = (diag / 2 + RING) * pin(t)                     // kam už ozvěna doběhla
        val hole = (diag / 2 + RING * 2) * pout(t)                 // otvor od středu – ozvěna odchází ven
        val ph = t / 140f                                          // kruhy se po celou dobu rozbíhají ven
        for (y in 0 until h) for (x in 0 until w) {
            val r = d2c(x, y)
            if (r > reach || r < hole) { out[y * w + x] = 0; continue }
            val u = (r - ph * 3f) / RING
            val k = u - floor(u)                                   // pozice v prstenci
            val band = floor(u).toInt()
            val ang = atan2(y + 0.5f - h / 2f, x + 0.5f - w / 2f)
            // kamenný prstenec: světlá vnitřní hrana, tmavá vnější, mezi nimi spára
            var v = 0.3f + 0.4f * sin(k * 3.14159f) + (if (band % 2 == 0) 0.15f else -0.12f) + LT.hash(band, floor((ang + 3.14159f) * 2f).toInt()) * 0.1f
            if (k > 0.88f) v = 0.05f
            if (k < 0.12f) v += 0.25f
            // kvádry v prstenci (svislé spáry podle úhlu)
            val nseg = 3 + (abs(band) * 9) / 10
            val seg = (ang + 3.14159f) * nseg / 6.283f + band * 0.37f
            if (seg - floor(seg) < 0.04f + 0.6f / (r + 4f)) v = 0.08f
            // okraj čela ozvěny i otvoru svítí
            val edge = minOf(reach - r, if (hole > 0f) r - hole else 99f)
            out[y * w + x] = if (edge < 2.5f) BRONZE[5] else ramp(STONE, v, x, y)
        }
        if (t > 380 && t < outStart + 260) bell(t, out)
    }

    /** Zvon uprostřed: kyvadlo kolem horního úchytu, po zakrytí se rozhoupe; kolem něj oblouky zvuku. */
    private fun bell(t: Long, out: IntArray) {
        val fade = if (t < 520) (t - 380) / 140f else if (t > outStart) 1f - (t - outStart) / 260f else 1f
        if (fade <= 0f) return
        val cx = w / 2f; val top = h / 2f - 26f; val S = 1.6f
        val swing = sin(t / 95f) * 0.22f * (if (t > inEnd) 1f else 0.4f)
        for (yy in 0..42) for (xx in -23..23) {
            val ly = yy / S; val lx = xx / S
            // tvar zvonu: úzký nahoře, rozšířený dole s lemem
            val half = when {
                ly < 3 -> 2.5f
                ly < 20 -> 5f + (ly - 3) * 0.3f + (ly / 20f).let { it * it * it } * 3f
                ly < 23 -> 13f
                else -> 0f
            }
            if (half == 0f || abs(lx) > half) continue
            val rx = cx + xx * cos(swing) - yy * sin(swing); val ry = top + xx * sin(swing) + yy * cos(swing)
            val shade = 0.85f - (lx + half) / (2 * half) * 0.6f + (if (ly in 20f..21f) 0.2f else 0f)
            val col = if (abs(lx) > half - 0.7f) BRONZE[0] else if (ly in 9f..10f || ly in 17f..17.7f) BRONZE[2] else ramp(BRONZE, shade, rx.toInt(), ry.toInt())
            put(out, rx.toInt(), ry.toInt(), LT.mix(out.getOrElse(ry.toInt() * w + rx.toInt()) { col }, col, fade))
        }
        // srdce zvonu
        val hx = cx - sin(swing) * 38f; val hy = top + cos(swing) * 38f
        for (k in -2..2) for (j in -2..2) if (k * k + j * j <= 5) put(out, (hx + k).toInt(), (hy + j).toInt(), if (k < 0 && j < 0) BRONZE[3] else BRONZE[1])
        // zvukové oblouky do stran
        if (t > inEnd - 120) for (s in 0 until 3) {
            val rr = 18f + ((t / 6 + s * 16) % 48)
            val a = (1f - (rr - 18f) / 48f) * fade
            for (k in -10..10) {
                val ang = k * 0.07f
                for (side in listOf(-1f, 1f)) blend(out, (cx + side * (rr + 12) * cos(ang)).toInt(), (top + 24 + (rr + 12) * sin(ang)).toInt(), BRONZE[5], a)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Popelavá pláň: zleva se přižene popelová vichřice s řeřavými jiskrami, pak popel sedne k zemi
// ─────────────────────────────────────────────────────────────────────────────

class AshStormScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 760L, outStart = 1020L, end = 1800L) {
    private val ASH = pal(0x1A1618, 0x2A2426, 0x3C3436, 0x544A4A, 0x6E6260, 0x8C7E7A, 0xAA9C96)
    private val EMBER = pal(0x7A1A0E, 0xC03A12, 0xF06A1A, 0xFFA83A, 0xFFE08A)

    override fun render(t: Long, out: IntArray) {
        val front = -40f + (w + 120f) * pin(t)                     // čelo vichřice (zleva doprava)
        val settle = pout(t)                                       // popel klesá: odkryje se shora
        val wind = t / 1000f * 2.2f
        for (y in 0 until h) for (x in 0 until w) {
            val n = LT.fbm(x * 0.028f - wind, y * 0.11f + wind * 0.15f)
            val edge = front - x + (n - 0.5f) * 50f
            val fall = y.toFloat() / h - (settle * 1.5f - 0.35f) + (n - 0.5f) * 0.4f
            if (edge < 0f || fall < 0f) { out[y * w + x] = 0; continue }
            val dens = minOf(edge / 30f, fall * 4f, 1f)
            var v = 0.15f + n * 0.75f
            if (dens < 0.35f) v += 0.25f                            // řídký okraj mračna je světlejší
            out[y * w + x] = ramp(ASH, v, x, y)
            // žhavé praskliny v hustém popelu
            val crack = LT.fbm(x * 0.12f + 7f, y * 0.12f - wind * 0.3f)
            if (dens > 0.8f && abs(crack - 0.5f) < 0.007f && n < 0.45f) out[y * w + x] = EMBER[if (held(t)) 2 else 1]
        }
        embers(t, out, front)
    }

    private fun embers(t: Long, out: IntArray, front: Float) {
        for (i in 0 until 70) {
            val speed = 70f + LT.hash(i, 1) * 90f
            val x = ((LT.hash(i, 2) * (w + 40) + t / 1000f * speed) % (w + 40)) - 20
            if (x > front + 10 && t < outStart) continue
            val y = LT.hash(i, 3) * h + sin(t / 160f + i) * 3f - t / 1000f * (6f + i % 5)
            val yi = ((y % h) + h) % h
            val life = sin(t / 90f + i * 1.7f)
            val c = EMBER[(2 + life * 2).toInt().coerceIn(0, 4)]
            over(out, x.toInt(), yi.toInt(), c)
            if (life > 0.5f) { over(out, x.toInt() - 1, yi.toInt(), EMBER[1]); over(out, x.toInt() - 2, yi.toInt(), EMBER[0]) }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Ztichlý sad: z koruny se sype vánice jabloňových květů, ze shora visí kvetoucí větev, pak květy odvane dolů
// ─────────────────────────────────────────────────────────────────────────────

class BlossomScene(w: Int, h: Int) : PhasedScene(w, h) {
    private val PETAL = pal(0xB86A8A, 0xD890AC, 0xEAB4C8, 0xF6D6E2, 0xFFF2F6, 0xFFFFFF)
    private val SKY = c(0x3A2A40)
    private val BARK = pal(0x2A1A14, 0x46301E, 0x684830)
    private val LEAF = pal(0x2E5A26, 0x4A8236)

    override fun render(t: Long, out: IntArray) {
        // vánice: vrstva padá shora, hrana je roztřepená z jednotlivých lístků
        val fill = -0.15f + 1.3f * pin(t)
        val gone = pout(t)
        val drop = t / 1000f * 26f
        for (y in 0 until h) for (x in 0 until w) {
            val ny = y.toFloat() / h
            val rag = (LT.hash(x / 3, (y + drop.toInt()) / 3) - 0.5f) * 0.12f
            val covered = ny < fill + rag && ny > gone * 1.3f - 0.15f + rag
            out[y * w + x] = if (!covered) 0 else petal(x, y + drop, LT.bayer(x, y))
        }
        branch(t, out)
        loose(t, out, fill, gone)
    }

    /** Hustá vrstva drobných pěticípých květů (buňky 5×5, každý s vlastním natočením a odstínem). */
    private fun petal(x: Int, yf: Float, b: Float): Int {
        val cs = 9f
        val col0 = floor(x / cs).toInt(); val row0 = floor(yf / cs).toInt()
        var best = -1f; var color = LT.mix(SKY, PETAL[0], 0.5f + b * 0.3f)
        for (dr in -1..1) for (dc in -1..1) {
            val col = col0 + dc; val row = row0 + dr
            val z = LT.hash(col, row * 5 + 11)
            if (z <= best) continue
            val cx = (col + 0.3f + LT.hash(col, row * 5 + 12) * 0.4f) * cs
            val cy = (row + 0.3f + LT.hash(col, row * 5 + 13) * 0.4f) * cs
            val dx = x + 0.5f - cx; val dy = yf - cy
            val r = hypot(dx, dy)
            val a = atan2(dy, dx) + LT.hash(col, row * 5 + 14) * 6.28f
            val lobe = 3.1f + 1.3f * cos(a * 5f)                   // pět okvětních lístků
            if (r > lobe + 0.4f) continue
            best = z
            color = when {
                r < 1.2f -> if (LT.hash(col, row) > 0.5f) c(0xF4D860) else c(0xC8902A)     // tyčinky
                r > lobe - 0.7f -> PETAL[(0 + (z * 2).toInt()).coerceAtMost(2)]
                dy < 0 -> PETAL[(4 + (z * 1.8f + b).toInt()).coerceAtMost(5)]
                else -> PETAL[(2 + (z * 2f + b).toInt()).coerceAtMost(4)]
            }
        }
        return color
    }

    /** Kvetoucí větev, která se po zakrytí spustí shora a zase vytáhne. */
    private fun branch(t: Long, out: IntArray) {
        val k = when { t < inEnd - 200 -> 0f; t < inEnd + 100 -> LT.easeOut(LT.progress(t, inEnd - 200, inEnd + 100)); t < outStart -> 1f
            else -> 1f - LT.easeInOut(LT.progress(t, outStart, outStart + 300)) }
        if (k <= 0f) return
        val dy = -40f + 40f * k
        for (i in 0 until w + 10) {
            val x = i - 5
            val y = (h * 0.16f + sin(i * 0.06f) * 8f + i * 0.22f + dy * 2f).toInt()
            val thick = (6 - i / 25).coerceAtLeast(2)
            for (j in 0 until thick) put(out, x, y + j, BARK[if (j == 0) 2 else if (j == thick - 1) 0 else 1])
            if (i % 11 == 5) for (s in 0..9) {                                   // větvička s listy a květy
                val sx = x + s / 2; val sy = y + thick + s
                put(out, sx, sy, BARK[1]); put(out, sx + 1, sy, BARK[0])
                if (s == 9) for (dy2 in -3..3) for (dx2 in -3..3) {
                    val rr = dx2 * dx2 + dy2 * dy2
                    if (rr <= 9) put(out, sx + dx2, sy + dy2 + 2, if (rr <= 1) c(0xF4D860) else if (dy2 < 0) PETAL[5] else PETAL[3])
                }
                if (s == 4) { put(out, sx + 1, sy, LEAF[1]); put(out, sx + 2, sy, LEAF[1]); put(out, sx + 2, sy + 1, LEAF[0]); put(out, sx + 3, sy + 1, LEAF[0]) }
            }
        }
    }

    /** Volné lístky poletují kolem hran vánice. */
    private fun loose(t: Long, out: IntArray, fill: Float, gone: Float) {
        for (i in 0 until 46) {
            val base = if (i % 2 == 0) fill else gone * 1.3f - 0.15f
            if (base < -0.1f || base > 1.1f) continue
            val x = ((LT.hash(i, 20) * w + sin(t / 210f + i) * 8f + t / 1000f * 14f) % w).toInt()
            val y = ((base + (LT.hash(i, 21) - 0.5f) * 0.12f) * h + sin(t / 130f + i * 2f) * 3f).toInt()
            val flip = (t / 110 + i) % 2 == 0L
            put(out, x, y, PETAL[4]); put(out, x + (if (flip) 1 else -1), y, PETAL[2])
            if (!flip) put(out, x, y + 1, PETAL[3])
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Ozvěnový kaňon: z obou stran se přisunou vrstvené pískovcové stěny (zubatý okraj), padá štěrk,
// nad švem přelétne stín gryfa; pak se stěny rozestoupí
// ─────────────────────────────────────────────────────────────────────────────

class CanyonScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 720L, outStart = 1000L, end = 1740L) {
    private val ROCK = pal(0x3A1610, 0x5E2416, 0x86361E, 0xA84E28, 0xC86E36, 0xE09448, 0xF0B868)

    /** Kolik px od kraje stěna sahá (bez zubatého okraje). */
    private fun reach(t: Long): Float = if (t < outStart) (w / 2f + 14f) * LT.easeInOut(LT.progress(t, 0, inEnd)) - 12f * (1 - LT.progress(t, 0, inEnd))
        else (w / 2f + 14f) * (1f - pout(t)) - 12f * pout(t)

    /** Zubatý okraj stěny: vrstvy vystupují různě daleko (lom podle vrstev). */
    private fun jag(y: Int, side: Int): Float {
        val layer = y / 10
        return (LT.hash(layer, side) - 0.5f) * 16f + (LT.hash(y / 3, side + 9) - 0.5f) * 4f
    }

    override fun render(t: Long, out: IntArray) {
        val r = reach(t)
        val shake = if (t in inEnd..inEnd + 150) (sin((t - inEnd) / 14f) * 1.5f * (1 - (t - inEnd) / 150f)).toInt() else 0
        for (y in 0 until h) for (x in 0 until w) {
            val yy = y + shake
            val left = x < r + jag(yy, 1); val right = x >= w - r - jag(yy, 2)
            if (!left && !right) { out[y * w + x] = 0; continue }
            val u = if (left) (r + jag(yy, 1)) - x else x - (w - r - jag(yy, 2))      // vzdálenost od líce stěny
            out[y * w + x] = rock(x, yy, u, if (left) 1 else 2)
        }
        if (r > 4f && t < end - 60) gravel(t, r, out)
        if (held(t) || t in inEnd - 100..outStart + 200) griffin(t, out)
    }

    private fun rock(x: Int, y: Int, u: Float, side: Int): Int {
        val ly = y / 10f + sin(x * 0.04f + side) * 0.5f              // vrstvy se mírně vlní
        val layer = floor(ly).toInt(); val fin = ly - layer
        val blot = LT.fbm(x * 0.09f + side * 13f, y * 0.11f)
        var v = 0.2f + LT.hash(layer, 30 + side) * 0.5f + (blot - 0.5f) * 0.55f + (LT.hash(x, y) - 0.5f) * 0.08f
        if (fin < 0.1f && blot > 0.38f) v -= 0.3f                    // spára mezi vrstvami (jen místy)
        if (fin in 0.1f..0.2f) v += 0.12f
        if (u < 2f) v += 0.3f                                      // osvětlená hrana líce
        else if (u < 5f) v -= 0.1f
        if (LT.hash(x / 2, layer * 3 + side) > 0.96f && fin > 0.25f) v -= 0.25f    // svislá puklina
        return ramp(ROCK, v, x, y)
    }

    private fun gravel(t: Long, r: Float, out: IntArray) {
        for (i in 0 until 24) {
            val side = i % 2
            val x0 = if (side == 0) r - 2f else w - r + 2f
            val ph = ((t / 1000f) * (1.6f + LT.hash(i, 40)) + LT.hash(i, 41)) % 1f
            val x = x0 + (if (side == 0) 1 else -1) * ph * 6f
            val y = ph * ph * h * 1.2f + LT.hash(i, 42) * h * 0.4f
            put(out, x.toInt(), y.toInt(), ROCK[5]); put(out, x.toInt(), y.toInt() + 1, ROCK[2])
        }
    }

    /** Stín gryfa: velká silueta s roztaženými křídly přeletí šikmo přes zavřený kaňon. */
    private fun griffin(t: Long, out: IntArray) {
        val p = LT.progress(t, inEnd - 100, outStart + 200)
        val cx = -20f + (w + 40f) * p; val cy = h * 0.65f - p * h * 0.3f
        val flap = sin(t / 70f) * 3f
        for (dx in -16..16) {
            val wing = abs(dx)
            val yTop = -(wing * 0.25f) + (if (wing > 5) flap * (wing - 5) / 11f else 0f)
            val thick = if (wing < 4) 4f else (6f - wing * 0.3f).coerceAtLeast(1f)
            for (dy in 0 until thick.toInt() + 1) blend(out, (cx + dx).toInt(), (cy + yTop + dy).toInt(), c(0x1A0806), 0.6f)
        }
        for (dy in 0..7) for (dx in -1..1) blend(out, (cx + dx).toInt(), (cy + 3 + dy).toInt(), c(0x1A0806), 0.6f)     // ocas
        for (dx in -2..2) blend(out, (cx + dx).toInt(), (cy + 11).toInt(), c(0x1A0806), 0.6f)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Mlžné jezero: hladina stoupá zdola (vlny s pěnou, leknín na hladině, bubliny, odlesky), nad ní mlha;
// pak voda opadne a mlha se rozplyne
// ─────────────────────────────────────────────────────────────────────────────

class LakeRiseScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 760L, outStart = 1020L, end = 1800L) {
    private val WATER = pal(0x0A1A2E, 0x10283E, 0x16384E, 0x1E4C62, 0x2A6478, 0x40828E, 0x6AA8AC)
    private val FOAM = pal(0xA8D0D4, 0xDCF0F0, 0xFFFFFF)
    private val MIST = c(0xC8D4DC)

    /** Hladina (řádek) ve sloupci x – nad ní je mlha, pod ní voda. */
    private fun surface(t: Long, x: Int): Float {
        val level = if (t < outStart) LT.easeInOut(LT.progress(t, 0, inEnd)) else 1f - pout(t)
        return h + 10f - (h + 28f) * level + sin(x * 0.18f + t / 160f) * 2.2f + sin(x * 0.07f - t / 260f) * 2.5f
    }

    override fun render(t: Long, out: IntArray) {
        val mistK = if (t < outStart) pin(t) else 1f - LT.easeInOut(LT.progress(t, outStart, outStart + 420))
        for (y in 0 until h) for (x in 0 until w) {
            val s = surface(t, x)
            val b = LT.bayer(x, y)
            if (y >= s) {
                val depth = ((y - s) / (h * 0.7f)).coerceIn(0f, 1f)
                var v = 0.75f - depth * 0.7f
                // pohyblivé světelné sítě (kaustiky) těsně pod hladinou
                val ca = sin(x * 0.35f + t / 120f + sin(y * 0.2f)) * sin(y * 0.3f - t / 150f + x * 0.1f)
                if (ca > 0.75f && depth < 0.45f) v += 0.25f
                out[y * w + x] = if (y - s < 1.2f) FOAM[if ((x + t / 60) % 5 == 0L) 2 else 1] else ramp(WATER, v, x, y)
            } else {
                // mlha nad hladinou: hustá u vody, nahoře řídne
                val above = (s - y) / (h * 0.35f)
                val n = LT.fbm(x * 0.05f + t / 900f, y * 0.08f)
                val a = (mistK * (1.15f - above + (n - 0.5f) * 0.6f)).coerceIn(0f, 1f)
                out[y * w + x] = if (a > 0.92f) LT.mix(MIST, WATER[6], 0.15f) else if (a + b * 0.15f > 0.35f) LT.alpha(MIST, a * 0.85f) else 0
            }
        }
        if (mistK >= 0.999f && t in inEnd..outStart) for (i in out.indices) if ((out[i] ushr 24) != 0xFF) out[i] = LT.mix(MIST, WATER[6], 0.15f)
        bubbles(t, out); fish(t, out); lily(t, out)
    }

    /** Pod hladinou proplouvají siluety ryb. */
    private fun fish(t: Long, out: IntArray) {
        for (i in 0 until 4) {
            val dir = if (i % 2 == 0) 1 else -1
            val sp = 22f + LT.hash(i, 80) * 18f
            val x = if (dir > 0) ((LT.hash(i, 81) * w + t / 1000f * sp) % (w + 20)) - 10 else w + 10 - ((LT.hash(i, 81) * w + t / 1000f * sp) % (w + 20))
            val y = h * (0.35f + 0.5f * LT.hash(i, 82)) + sin(t / 300f + i) * 2f
            val len = 7 + (LT.hash(i, 83) * 5).toInt()
            for (k in 0 until len) {
                val th = (sin(k / (len - 1f) * 3.14f) * 2.2f).toInt()
                for (j in -th..th) blend(out, (x - dir * k).toInt(), (y + j).toInt(), c(0x08141E), 0.55f)
            }
            val tail = (sin(t / 80f + i) * 1.5f).toInt()
            for (j in -2..2) blend(out, (x - dir * (len + 1)).toInt(), (y + j + tail).toInt(), c(0x08141E), 0.55f)
        }
    }

    private fun bubbles(t: Long, out: IntArray) {
        for (i in 0 until 22) {
            val x = (LT.hash(i, 70) * w + sin(t / 200f + i) * 2f).toInt()
            val y = (h - ((t / 1000f * (30f + LT.hash(i, 71) * 30f) + LT.hash(i, 72) * h) % h)).toInt()
            if (y > surface(t, x) + 3) { over(out, x, y, WATER[6]); over(out, x + 1, y - 1, FOAM[1]) }
        }
    }

    /** Leknín s růžovým květem houpe na hladině. */
    private fun lily(t: Long, out: IntArray) {
        val lx = w * 0.32f + sin(t / 400f) * 3f
        val sy = surface(t, lx.toInt())
        if (sy < 4 || sy > h - 2) return
        for (dx in -6..6) for (dy in -2..1) if ((dx / 6f).let { it * it } + (dy / 2.2f).let { it * it } <= 1f && !(dx in 1..3 && dy < 0))
            put(out, (lx + dx).toInt(), (sy + dy).toInt(), if (dy < 0) c(0x5A9A40) else c(0x3A6A2A))
        for ((ox, oy, col) in listOf(Triple(-1, -2, 0xF2A0C0), Triple(0, -3, 0xFFD0E0), Triple(1, -2, 0xF2A0C0), Triple(0, -2, 0xF4D860)))
            put(out, (lx + ox).toInt(), (sy + oy).toInt(), c(col))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Písečná hrobka: shora se sypou proudy písku a zdola roste duna, pak se písek propadne středem jako v přesýpacích hodinách
// ─────────────────────────────────────────────────────────────────────────────

class SandFallScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 780L, outStart = 1020L, end = 1800L) {
    private val SAND = pal(0x6A4220, 0x8A5A2C, 0xA87238, 0xC48C48, 0xDCA65C, 0xEEC27A, 0xF8DCA0)
    private val streams = 7

    /** Povrch duny (řádek) – při zasypávání stoupá, při otevírání se propadne do trychtýře uprostřed. */
    private fun dune(t: Long, x: Int): Float {
        val u = (x + 0.5f) / w
        val ripple = sin(x * 0.4f) * 1.2f + sin(x * 0.11f + 1f) * 3f
        if (t < outStart) {
            val level = LT.easeInOut(LT.progress(t, 0, inEnd))
            return h + 8f - (h + 30f) * level + ripple
        }
        val p = pout(t)
        val funnel = abs(u - 0.5f) * 2f                             // 0 uprostřed, 1 u krajů
        return -22f + ripple + (h + 60f) * (p * 1.8f - funnel * funnel * 0.8f).coerceIn(0f, 1.3f)
    }

    override fun render(t: Long, out: IntArray) {
        for (y in 0 until h) for (x in 0 until w) {
            val s = dune(t, x)
            out[y * w + x] = if (y >= s) sand(x, y, y - s) else 0
        }
        if (t < outStart) pour(t, out) else drain(t, out)
    }

    private fun sand(x: Int, y: Int, d: Float): Int {
        var v = 0.55f + (LT.hash(x, y) - 0.5f) * 0.25f
        if (d < 1.5f) v += 0.35f                                   // osvětlený hřbet duny
        else if (d < 4f) v -= 0.1f
        v += sin(y * 0.5f + sin(x * 0.07f) * 2.5f) * 0.1f            // zvlněné vrstvy
        if (LT.hash(x * 3, y * 7) > 0.985f) v = 0.1f                // tmavá zrnka
        return ramp(SAND, v, x, y)
    }

    /** Proudy písku ze stropu: svislé pásy s jiskřením zrn. */
    private fun pour(t: Long, out: IntArray) {
        val k = pin(t)
        for (i in 0 until streams) {
            val cx = ((i + 0.5f) / streams * w + (LT.hash(i, 3) - 0.5f) * 10f).toInt()
            val width = 3 + (LT.hash(i, 4) * 3).toInt()
            val len = (h * (0.6f + LT.hash(i, 8) * 1.2f) * k).toInt()
            for (y in 0 until len) {
                val wob = (sin(y * 0.15f + t / 90f + i) * 1.2f).toInt()
                for (dx in 0 until width) {
                    val x = cx + dx + wob
                    if (y >= dune(t, x)) break
                    put(out, x, y, if ((y + t / 15 + dx * 5) % 7 == 0L) SAND[6] else SAND[if (dx == 0) 5 else if (dx == width - 1) 2 else 4])
                }
                if (LT.hash(i * 31 + y, (t / 50).toInt()) > 0.9f) put(out, cx - 1 + wob + (if (y % 2 == 0) -1 else width + 1), y, SAND[5])   // odletující zrnka
            }
            // gejzír zrnek v místě dopadu
            val impact = dune(t, cx + width / 2).toInt()
            if (len > impact) for (s in 0 until 6) {
                val ph = ((t / 300f + s / 6f + LT.hash(i, s)) % 1f)
                put(out, cx + width / 2 + ((s - 3) * ph * 3).toInt(), impact - (sin(ph * 3.14f) * 4).toInt(), SAND[6])
            }
        }
    }

    /** Při propadání se písek ze stran sype do trychtýře. */
    private fun drain(t: Long, out: IntArray) {
        for (i in 0 until 60) {
            val side = if (i % 2 == 0) -1 else 1
            val ph = ((t - outStart) / 600f + LT.hash(i, 5)) % 1f
            val x = w / 2f + side * (w * 0.5f) * (1 - ph) * LT.hash(i, 6)
            val y = dune(t, x.toInt()) - 1 + ph * 4
            over(out, x.toInt(), y.toInt(), SAND[6])
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Bludná bažina: zdola se zvedne kalná voda s okřehkem a bublinami, nad ní tančí bludičky;
// pak bubliny praskají a do bahna se otevírají okna, až zmizí
// ─────────────────────────────────────────────────────────────────────────────

class BogScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 760L, outStart = 1000L, end = 1800L) {
    private val MUD = pal(0x0E1A12, 0x16261A, 0x1E3422, 0x28442A, 0x345634, 0x466C40)
    private val WEED = pal(0x5A8A2A, 0x7AAE38, 0xA0D050)
    private val WISP = intArrayOf(c(0x9EF0DC), c(0xF2A8DC))

    private fun surface(t: Long, x: Int) = h + 8f - (h + 26f) * pin(t) + sin(x * 0.22f + t / 220f) * 1.6f

    override fun render(t: Long, out: IntArray) {
        val pop = pout(t)
        for (y in 0 until h) for (x in 0 until w) {
            val s = surface(t, x)
            if (y < s || popped(x, y, pop)) { out[y * w + x] = 0; continue }
            val n = LT.fbm(x * 0.07f + t / 1500f, y * 0.07f)
            var v = 0.2f + n * 0.6f - ((y - s) / h) * 0.25f
            if (y - s < 1.5f) v += 0.3f
            out[y * w + x] = ramp(MUD, v, x, y)
            if (pop > 0f && popped(x, y, pop + 0.006f)) { out[y * w + x] = if ((x + y) % 2 == 0) MUD[5] else c(0x8AB070); continue }   // pěna na okraji prasklé bubliny
            // okřehek: drobné zelené plošky na hladině a ve vrstvě pod ní
            if (y - s < 6 && LT.hash(x / 2, y) > 0.86f) out[y * w + x] = WEED[(LT.hash(x, y + 3) * 3).toInt().coerceAtMost(2)]
        }
        reeds(t, out)
        bubbles(t, out, pop)
        wisps(t, out)
    }

    /** Orobince a ostřice: tmavé siluety zdola, houpou se. */
    private fun reeds(t: Long, out: IntArray) {
        for (i in 0 until 9) {
            val bx = (LT.hash(i, 50) * w).toInt()
            val hgt = (h * (0.18f + LT.hash(i, 51) * 0.22f)).toInt()
            for (k in 0 until hgt) {
                val sway = (sin(t / 400f + i) * k / hgt.toFloat() * 4f).toInt()
                over(out, bx + sway, h - 1 - k, c(0x0A140C))
                if (k > hgt - 9 && LT.hash(i, 52) > 0.4f) { over(out, bx + sway - 1, h - 1 - k, c(0x3A2416)); over(out, bx + sway + 1, h - 1 - k, c(0x2A180E)) }   // palice orobince
            }
        }
    }

    /** Otevírání: kruhové díry (praskající bubliny) rostou z náhodných středů, až pohltí všechno. */
    private fun popped(x: Int, y: Int, p: Float): Boolean {
        if (p <= 0f) return false
        val cs = 22
        val gx = x / cs; val gy = y / cs
        for (dy in -1..1) for (dx in -1..1) {
            val cx = (gx + dx + LT.hash(gx + dx, gy + dy)) * cs; val cy = (gy + dy + LT.hash(gy + dy, gx + dx + 5)) * cs
            val start = LT.hash(gx + dx, gy + dy + 9) * 0.6f
            val r = ((p - start) / (1f - start)).coerceIn(0f, 1f).let { it * it } * cs * 1.6f
            if (r > 0f && hypot(x - cx, y - cy) < r + LT.bayer(x, y) * 1.5f) return true
        }
        return false
    }

    private fun bubbles(t: Long, out: IntArray, pop: Float) {
        for (i in 0 until 16) {
            val life = ((t / 1000f) * (0.8f + LT.hash(i, 1) * 0.6f) + LT.hash(i, 2)) % 1f
            val cx = (LT.hash(i, 3) * w).toInt(); val cy = (h * (0.15f + LT.hash(i, 4) * 0.8f)).toInt()
            val r = (life * (2f + LT.hash(i, 5) * 3f)).toInt()
            if (life > 0.9f) { over(out, cx - r, cy, MUD[5]); over(out, cx + r, cy, MUD[5]); continue }   // prasknutí
            for (dy in -r..r) for (dx in -r..r) {
                val d = hypot(dx.toFloat(), dy.toFloat())
                if (d > r + 0.3f) continue
                over(out, cx + dx, cy + dy, if (d > r - 1) MUD[5] else if (dx < 0 && dy < 0) MUD[4] else MUD[2])
            }
            if (r > 1) over(out, cx - r / 2, cy - r / 2, c(0xDCF0D8))
        }
    }

    /** Bludičky s řídkou svatozáří z pixelů. */
    private fun wisps(t: Long, out: IntArray) {
        for (i in 0 until 5) {
            val x = (w * (0.15f + 0.7f * LT.hash(i, 30)) + sin(t / 300f + i * 2f) * 10f).toInt()
            val y = (h * (0.2f + 0.6f * LT.hash(i, 31)) + cos(t / 260f + i) * 8f).toInt()
            val a = (sin(t / 180f + i * 1.3f) + 1f) / 2f
            val col = WISP[i % 2]
            for (dy in -4..4) for (dx in -4..4) {
                val d = hypot(dx.toFloat(), dy.toFloat())
                if (d < 4.5f && (dx + dy) % 2 == 0) blend(out, x + dx, y + dy, col, 0.35f * a * (1 - d / 4.5f))
            }
            for ((dx, dy) in listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1)) blend(out, x + dx, y + dy, col, 0.9f * a)
            blend(out, x, y, c(0xFFFFFF), 0.5f + 0.5f * a)
            blend(out, x + (sin(t / 90f + i) * 2).toInt(), y + 4, col, 0.25f * a)       // odraz v kalné vodě
        }
    }
}

/** Odmocnina z hodnoty ≥ 0 (pomocník pro vzdálenosti). */
internal fun sqrtp(v: Float) = sqrt(v.coerceAtLeast(0f))

/**
 * Prales Prastarého (docs/adr/0153): cesta o 2000 let zpátky. Písek se roztočí do víru od středu obrazovky, který
 * zakryje všechno; uprostřed víru písek zezelená a promění se v listí – vír se otevře od středu do pralesa.
 */
class TimeVortexScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 900L, outStart = 1150L, end = 2100L) {
    private val SAND = pal(0x5A3A1C, 0x8A5A2C, 0xB07A3C, 0xCC9850, 0xE4B86C, 0xF6D896)
    private val LEAF = pal(0x0A1A10, 0x14301A, 0x205024, 0x30702E, 0x4A9040, 0x7AB45A)

    override fun render(t: Long, out: IntArray) {
        val cx = w / 2f; val cy = h / 2f
        val maxR = diag / 2f
        val cover = pin(t) * 1.25f                                  // poloměr zakrytí (0 … >1)
        val open = pout(t) * 1.3f                                   // poloměr díry od středu
        val green = LT.progress(t, inEnd - 200, outStart + 300)     // písek → listí
        val spin = t * 0.006f
        for (y in 0 until h) for (x in 0 until w) {
            val dx = x + 0.5f - cx; val dy = y + 0.5f - cy
            val r = hypot(dx, dy) / maxR
            if (r > cover || r < open) { out[y * w + x] = 0; continue }
            val a = atan2(dy, dx)
            val swirl = sin(a * 3f + r * 16f - spin * (1.6f - r)) * 0.5f + 0.5f
            var v = 0.25f + swirl * 0.6f + (LT.hash(x, y) - 0.5f) * 0.2f
            if (r > cover - 0.04f) v += 0.3f                           // světlý okraj víru
            val leafy = (green * 1.6f - r).coerceIn(0f, 1f)
            out[y * w + x] = if (LT.hash(x / 2, y / 2 + (t / 60).toInt()) < leafy) ramp(LEAF, v, x, y) else ramp(SAND, v, x, y)
        }
    }
}
