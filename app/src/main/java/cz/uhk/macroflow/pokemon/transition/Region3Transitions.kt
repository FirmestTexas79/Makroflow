package cz.uhk.macroflow.pokemon.transition

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

// Přechody do Hlubiny (region 3, kořeny pod Stromem světa) – každá lokace vlastní scénu (docs/adr/0130).

// ─────────────────────────────────────────────────────────────────────────────
// Stanice 8: shora a zdola se zavřou pancéřová vrata s výstražnými pruhy, bliká rudý maják; pak se rozjedou
// ─────────────────────────────────────────────────────────────────────────────

class BlastDoorScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 700L, outStart = 1040L, end = 1760L) {
    private val STEEL = pal(0x16181C, 0x24282E, 0x343A42, 0x48505A, 0x606A76, 0x8290A0)
    private val HAZ = intArrayOf(c(0xE8B820), c(0x141414))

    private fun gap(t: Long): Float = (h / 2f + 4f) * (if (t < outStart) 1f - LT.easeIn(LT.progress(t, 0, inEnd)) else pout(t))

    override fun render(t: Long, out: IntArray) {
        val g = gap(t)
        val mid = h / 2f
        val shake = if (t in inEnd..inEnd + 140) (sin((t - inEnd) / 12f) * 2f * (1 - (t - inEnd) / 140f)).toInt() else 0
        for (y in 0 until h) for (x in 0 until w) {
            val yy = y + shake
            val top = yy < mid - g; val bot = yy >= mid + g
            if (!top && !bot) { out[y * w + x] = 0; continue }
            val d = if (top) (mid - g) - yy else yy - (mid + g)       // vzdálenost od náběžné hrany
            out[y * w + x] = when {
                d < 1f -> STEEL[5]
                d < 9f -> if ((((x + (if (top) yy else -yy)) / 6) and 1) == 0) HAZ[0] else HAZ[1]   // výstražné pruhy
                d < 11f -> STEEL[1]
                else -> {
                    val panel = ((d - 11f) % 34f)
                    var v = 0.45f + (LT.hash(x / 30, (d / 34f).toInt()) - 0.5f) * 0.15f
                    if (panel < 1.5f) v = 0.1f
                    if (panel in 1.5f..3f) v = 0.75f
                    if ((x % 30) == 0) v = 0.15f
                    if ((x % 30) in 3..4 && panel.toInt() % 8 == 4) v = 0.9f          // nýty
                    ramp(STEEL, v, x, y)
                }
            }
        }
        // rudý maják: otáčivý kužel světla přes vrata
        if (t > 120 && t < end - 200) {
            val a = t / 170f
            for (y in 0 until h) for (x in 0 until w) {
                val ang = atan2(y - mid, x - w / 2f)
                val dd = abs(((ang - a) % 6.283f + 9.425f) % 6.283f - 3.1416f)
                if (dd < 0.35f) blend(out, x, y, c(0xFF2A1A), 0.28f * (1 - dd / 0.35f))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Pozorovatelna B: od krajů se sevře tma s popílkem, tmou přejede kužel světlometu; pak se kužel rozevře
// ─────────────────────────────────────────────────────────────────────────────

class SearchlightScene(w: Int, h: Int) : PhasedScene(w, h) {
    private val DARK = pal(0x04060A, 0x080C14, 0x0E141E, 0x161E2A)

    override fun render(t: Long, out: IntArray) {
        val iris = (diag * 0.6f + 16f) * (1f - pin(t)) - 16f
        val ox = -8f; val oy = h * 1.05f                                  // reflektor vlevo dole
        val sweep = -1.25f + sin(t / 420f) * 0.35f
        val width = 0.09f + pout(t).let { it * it } * 1.95f
        for (y in 0 until h) for (x in 0 until w) {
            val r = d2c(x, y)
            val n = LT.fbm(x * 0.05f, y * 0.05f + t / 2000f)
            if (r < iris + (n - 0.5f) * 30f) { out[y * w + x] = 0; continue }
            val ang = atan2(y - oy, x - ox)
            val inBeam = abs(ang - sweep) < width
            if (pout(t) > 0f && abs(ang - sweep) < width - 0.06f) { out[y * w + x] = 0; continue }
            var col = ramp(DARK, n * 0.9f, x, y)
            if (inBeam || (t in inEnd - 150..outStart && abs(ang - sweep) < 0.09f)) {
                val dist = hypot(x - ox, y - oy) / diag
                col = LT.mix(col, c(0xE8F0FF), (0.55f - dist * 0.35f).coerceIn(0.1f, 0.55f))
                if (LT.hash(x + (t / 40).toInt(), y) > 0.97f) col = c(0xFFFFFF)       // prach ve světle
            }
            out[y * w + x] = col
        }
        for (i in 0 until 40) {                                            // popílek
            val x = ((LT.hash(i, 1) * w + t / 1000f * (10f + i % 7)) % w).toInt()
            val y = ((LT.hash(i, 2) * h + t / 1000f * (14f + i % 5)) % h).toInt()
            over(out, x, y, c(0x3A4250))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Signální útes: obrazovka se zapne jako stará obrazovka – světlá čára se rozevře do šumu se skenovacími řádky,
// uprostřed naskočí zelená vlna signálu; pak se šum roztrhá na pruhy a zmizí
// ─────────────────────────────────────────────────────────────────────────────

class StaticScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 640L, outStart = 1040L, end = 1720L) {
    override fun render(t: Long, out: IntArray) {
        val p = LT.progress(t, 0, inEnd)
        val half = if (p < 0.2f) 1.5f else (h / 2f + 2f) * LT.easeIn((p - 0.2f) / 0.8f).coerceAtLeast(0.01f) + 1.5f
        val lineW = (w / 2f + 2f) * LT.easeOut((p / 0.2f).coerceAtMost(1f))
        val frame = (t / 45).toInt()
        val roll = (t / 9 % h).toInt()
        val po = pout(t)
        for (y in 0 until h) {
            val bandHash = LT.hash(y / 4, frame / 2 + 77)
            val torn = t >= outStart && bandHash < po * 1.1f
            val shift = if (t >= outStart && bandHash < po * 1.4f) ((LT.hash(y / 4, frame) - 0.5f) * 20f).toInt() else 0
            for (x in 0 until w) {
                val dy = abs(y + 0.5f - h / 2f); val dx = abs(x + 0.5f - w / 2f)
                if (dy > half || dx > lineW || torn) { out[y * w + x] = 0; continue }
                if (half < 2f) { out[y * w + x] = c(0xE8FFF0); continue }      // zapínací čára
                var v = LT.hash(x + shift + frame * 131, y + frame * 71)
                if (y % 2 == 0) v *= 0.7f                                       // skenovací řádky
                if (abs(y - roll) < 6) v = v * 0.6f + 0.35f                     // valící se pruh
                val g = (v * 200).toInt().coerceIn(0, 255)
                out[y * w + x] = c((g * 0.82f).toInt() shl 16 or (g shl 8) or (g * 0.9f).toInt())
            }
        }
        if (t in inEnd - 60..outStart + 120) {                                  // signál
            val a = if (t < inEnd + 100) LT.progress(t, inEnd - 60, inEnd + 100) else 1f
            for (x in 0 until w) {
                val y = (h / 2f + sin(x * 0.18f - t / 60f) * 14f * a * (0.6f + 0.4f * sin(x * 0.03f + t / 400f))).toInt()
                for (k in -1..1) blend(out, x, y + k, c(0x3AFF8A), if (k == 0) 1f else 0.45f)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Kořenový most: z obou stran se proplétají tlusté kořeny, mezi nimi hlína; pak kořeny ucuknou zpět
// ─────────────────────────────────────────────────────────────────────────────

class RootWeaveScene(w: Int, h: Int) : PhasedScene(w, h) {
    private val BARK = pal(0x1A0E08, 0x2E1A10, 0x4A2C18, 0x6A4224, 0x8E5E34, 0xB07E4A)
    private val SOIL = pal(0x0C0806, 0x160F0A, 0x22180E)
    private val count = 14

    override fun render(t: Long, out: IntArray) {
        val k = if (t < outStart) LT.easeInOut(LT.progress(t, 0, inEnd)) else 1f - pout(t)
        val reach = (w * 0.75f) * k
        for (y in 0 until h) for (x in 0 until w) {
            val fromL = x.toFloat(); val fromR = (w - 1 - x).toFloat()
            val n = LT.fbm(x * 0.06f, y * 0.06f)
            val soil = minOf(fromL, fromR) < reach * 1.05f + (n - 0.5f) * 20f - 10f
            out[y * w + x] = if (soil) ramp(SOIL, n, x, y) else 0
        }
        for (i in 0 until count) {
            val left = i % 2 == 0
            val y0 = (i + 0.5f) / count * h + (LT.hash(i, 1) - 0.5f) * 14f
            val thick = 5f + LT.hash(i, 2) * 6f
            val len = reach * (0.95f + LT.hash(i, 3) * 0.35f)
            var s = 0f
            while (s < len) {
                val x = if (left) s else w - 1 - s
                val yc = y0 + sin(s * 0.06f + i * 1.7f) * 9f + sin(s * 0.17f + i) * 2f
                val th = thick * (1f - s / (len + 30f))
                for (j in (-th).toInt()..th.toInt()) {
                    val rel = j / th
                    var v = 0.6f - rel * 0.35f + (if (((s + j * 0.7f).toInt() % 7) == 0) -0.2f else 0f)   // kůra
                    if (abs(rel) > 0.85f) v = 0.05f
                    put(out, x.toInt(), (yc + j).toInt(), ramp(BARK, v, x.toInt(), (yc + j).toInt()))
                }
                if (s.toInt() % 37 == 18) for (q in 0..10) {                       // postranní kořínek
                    val bx = x + (if (left) q else -q) * 0.7f; val by = yc + th + q * 0.8f
                    put(out, bx.toInt(), by.toInt(), BARK[3]); put(out, bx.toInt(), by.toInt() + 1, BARK[1])
                }
                s += 1f
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Tábor na svahu: zatáhne se plachta stanu – dva cípy se svezou k sobě (šev, provázky), venku sněží popel;
// pak se cípy rozhrnou do stran
// ─────────────────────────────────────────────────────────────────────────────

class TentScene(w: Int, h: Int) : PhasedScene(w, h) {
    private val CANVAS = pal(0x3A3220, 0x564A30, 0x726242, 0x8E7C56, 0xAA9870, 0xC4B48C)

    override fun render(t: Long, out: IntArray) {
        val g = if (t < outStart) 1f - pin(t) else pout(t)            // šířka otvoru stanu 0..1
        for (y in 0 until h) {
            val half = (w / 2f + 12f) * (g * 1.6f - (1f - y.toFloat() / h) * 0.6f).coerceIn(0f, 1.2f)
            for (x in 0 until w) {
                val dx = x + 0.5f - w / 2f
                if (abs(dx) < half) { out[y * w + x] = 0; continue }
                val e = abs(dx) - half                                  // vzdálenost od lemu cípu
                val left = dx < 0
                var v = 0.5f + sin((e + y * 0.35f * (if (left) 1 else -1)) * 0.22f) * 0.18f      // záhyby
                if (e < 3f) v = 0.85f - e * 0.1f                          // lem
                if (e in 3f..4f) v = 0.12f
                if (((x + y) % 4 == 0)) v -= 0.06f                         // tkanina
                if (abs((x % 40) - 20) < 1 && e > 6) v = 0.25f              // šev
                if (e > 4 && e < 7 && y % 6 == 0) v = 0.95f                  // prošití lemu
                out[y * w + x] = ramp(CANVAS, v, x, y)
            }
            // provázek, kterým jsou cípy stažené (jen když je stan otevřený)
        }
        for (i in 0 until 50) {                                            // popel/sníh ve větru
            val x = ((LT.hash(i, 1) * w + t / 1000f * (24f + i % 9)) % w).toInt()
            val y = ((LT.hash(i, 2) * h + t / 1000f * (30f + i % 6)) % h).toInt()
            over(out, x, y, c(0xE8E4DC))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Svah bezejmenných: v tmavém dešti padají papírové jmenovky na provázcích a vrší se; pak všechno sklouzne dolů
// ─────────────────────────────────────────────────────────────────────────────

class NameTagScene(w: Int, h: Int) : PhasedScene(w, h) {
    private val SLATE = pal(0x0C0E14, 0x141822, 0x1C2230, 0x262E3E)
    private val PAPER = pal(0x8A7E66, 0xB8AA88, 0xDCD0B0, 0xF0E8D0)

    override fun render(t: Long, out: IntArray) {
        val fill = (h + 30f) * pin(t)                                  // vrstva tmy roste shora
        val slide = (h + 60f) * pout(t)                                // při otevření celá sjede dolů
        for (y in 0 until h) for (x in 0 until w) {
            val ys = y - slide
            val rag = (LT.hash(x / 4, 3) - 0.5f) * 20f
            if (ys < -10f + 0f || ys > fill + rag - 10f || ys < 0 && slide > 0f) { out[y * w + x] = 0; continue }
            var col = ramp(SLATE, LT.fbm(x * 0.05f, ys * 0.05f), x, y)
            if ((x * 3 + (ys + t / 8f).toInt()) % 23 == 0) col = SLATE[3]          // déšť
            out[y * w + x] = col
        }
        for (i in 0 until 34) {
            val x0 = LT.hash(i, 1) * (w - 10)
            val fallP = ((LT.progress(t, (LT.hash(i, 2) * 500).toLong(), (LT.hash(i, 2) * 500 + 420).toLong())))
            val restY = h * (0.08f + 0.9f * LT.hash(i, 3))
            val y = -12f + (restY + 12f) * LT.easeOut(fallP) + slide
            if (fallP <= 0f) continue
            val tilt = (LT.hash(i, 4) - 0.5f) * 0.5f + sin(t / 200f + i) * 0.05f * (1 - fallP)
            tag(out, x0, y, tilt, i)
        }
    }

    /** Jmenovka 9×6: papír s dírkou, provázek a čmáranice „jména“, které nejde přečíst. */
    private fun tag(out: IntArray, x0: Float, y0: Float, tilt: Float, i: Int) {
        for (v in 0 until 6) for (u in 0 until 10) {
            if (u == 0 && (v == 0 || v == 5)) continue                     // seříznuté rohy
            val x = (x0 + u).toInt(); val y = (y0 + v + u * tilt).toInt()
            val col = when {
                u == 1 && v in 2..3 -> SLATE[0]                             // dírka
                v in 2..3 && u in 3..8 && LT.hash(i * 7 + u, v) > 0.45f -> c(0x4A4038)
                v == 5 || u == 9 -> PAPER[1]
                v == 0 -> PAPER[3]
                else -> PAPER[2]
            }
            over(out, x, y, col)
        }
        for (k in 1..5) over(out, (x0 + 1 - k * 0.6f).toInt(), (y0 + 2 - k).toInt(), c(0xA0242A))   // rudý provázek
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Chrám Lumenců: od středu se skládá vitráž (modré, fialové a zlaté sklo v olovu), prosvítá; pak se rozbije
// ─────────────────────────────────────────────────────────────────────────────

class StainedGlassScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 760L, outStart = 1000L, end = 1780L) {
    private val GLASS = intArrayOf(c(0x1E3A8A), c(0x2A56C0), c(0x4A2A90), c(0x6A3AB8), c(0x1A7A9A), c(0xC8962A), c(0x2A9AC8))
    private val cs = 16

    private data class Cell(val cx: Float, val cy: Float, val id: Int, val d2: Float, val edge: Float)

    private fun cell(x: Int, y: Int): Cell {
        val gx = x / cs; val gy = y / cs
        var b1 = 1e9f; var b2 = 1e9f; var bx = 0f; var by = 0f; var id = 0
        for (dy in -1..1) for (dx in -1..1) {
            val ix = gx + dx; val iy = gy + dy
            val px = (ix + 0.15f + 0.7f * LT.hash(ix, iy * 3 + 1)) * cs; val py = (iy + 0.15f + 0.7f * LT.hash(ix, iy * 3 + 2)) * cs
            val d = hypot(x + 0.5f - px, y + 0.5f - py)
            if (d < b1) { b2 = b1; b1 = d; bx = px; by = py; id = ix * 31 + iy * 17 } else if (d < b2) b2 = d
        }
        return Cell(bx, by, id, b1, b2 - b1)
    }

    override fun render(t: Long, out: IntArray) {
        val grow = diag * 0.62f * pin(t)
        val br = pout(t)
        val pulse = 0.5f + 0.5f * sin(t / 140f)
        for (y in 0 until h) for (x in 0 until w) {
            val c0 = cell(x, y)
            val dc = hypot(c0.cx - w / 2f, c0.cy - h / 2f)
            val order = LT.hash(c0.id, 5)
            if (dc > grow || (t >= outStart && order < br * 1.08f)) { out[y * w + x] = 0; continue }
            if (c0.edge < 1.6f) { out[y * w + x] = c(0x14101A); continue }       // olovo
            val g = GLASS[(LT.hash(c0.id, 6) * GLASS.size).toInt().coerceAtMost(GLASS.size - 1)]
            var col = LT.mix(g, c(0x000000), (c0.d2 / cs * 0.35f).coerceAtMost(0.4f))
            if (c0.edge < 3f) col = LT.mix(col, c(0xFFFFFF), 0.18f)               // světlo na hraně skla
            if (held(t)) col = LT.mix(col, c(0xD8E8FF), 0.12f * pulse * (1 - dc / diag))
            if (t >= outStart && order < br * 1.08f + 0.05f) col = LT.mix(col, c(0xFFFFFF), 0.6f)   // tříštící se sklo bliká
            out[y * w + x] = col
        }
        if (t >= outStart) for (i in 0 until 50) {                               // střepy letí ven
            val a = LT.hash(i, 9) * 6.283f
            val r = br * diag * (0.4f + 0.6f * LT.hash(i, 10))
            val x = (w / 2f + cos(a) * r).toInt(); val y = (h / 2f + sin(a) * r + br * br * 40f).toInt()
            val g = GLASS[i % GLASS.size]
            if (br < 0.97f) { put(out, x, y, g); put(out, x + 1, y, g); put(out, x, y + 1, c(0xD8E8FF)) }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Les pod korunou: zdola se zvedne noc a s ní stovky papírových luceren; pak noc odpluje nahoru i s nimi
// ─────────────────────────────────────────────────────────────────────────────

class LanternRiseScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 760L, outStart = 1000L, end = 1800L) {
    private val NIGHT = pal(0x060814, 0x0A0E20, 0x10162E, 0x18203E)
    private val PAPER = pal(0x8A2A12, 0xC84A1A, 0xF07A2A, 0xFFB050, 0xFFE09A)

    override fun render(t: Long, out: IntArray) {
        val front = h + 20f - (h + 50f) * pin(t)
        val back = h + 30f - (h + 80f) * pout(t)
        for (y in 0 until h) for (x in 0 until w) {
            val n = LT.fbm(x * 0.04f, y * 0.04f + t / 3000f)
            val wob = (n - 0.5f) * 36f
            if (y < front + wob || (t >= outStart && y > back + wob)) { out[y * w + x] = 0; continue }
            out[y * w + x] = ramp(NIGHT, 0.2f + n * 0.6f + (y.toFloat() / h) * 0.2f, x, y)
        }
        for (i in 0 until 40) {
            val speed = 22f + LT.hash(i, 1) * 26f
            val x = LT.hash(i, 2) * (w - 6) + sin(t / 500f + i) * 4f
            val y = h + 10f - ((t / 1000f * speed + LT.hash(i, 3) * (h + 20f)) % (h + 30f))
            lantern(out, x, y, 1f + LT.hash(i, 4) * 0.6f, t, i)
        }
    }

    private fun lantern(out: IntArray, x0: Float, y0: Float, s: Float, t: Long, i: Int) {
        val lw = (4 * s).toInt() + 2; val lh = (6 * s).toInt() + 2
        val fl = 0.8f + 0.2f * sin(t / 70f + i)
        for (v in -3 until lh + 3) for (u in -3 until lw + 3) {
            val inside = u in 0 until lw && v in 0 until lh && !((u == 0 || u == lw - 1) && (v == 0 || v == lh - 1))
            val x = (x0 + u).toInt(); val y = (y0 + v).toInt()
            if (inside) {
                val core = abs(u - lw / 2f) < lw / 4f && v > lh / 3 && v < lh - 1
                val col = when { v == 0 -> PAPER[0]; v == lh - 1 -> PAPER[1]; core -> PAPER[4]; u == 0 -> PAPER[2]; else -> PAPER[3] }
                over(out, x, y, LT.mix(PAPER[1], col, fl))
            } else if ((u + v) % 2 == 0) blend(out, x, y, PAPER[3], 0.25f * fl)      // řídká záře
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Práh: ze všech stran se rozleje inkoustová tma, pak se uprostřed otevře svislá štěrbina světla a rozšíří se
// ─────────────────────────────────────────────────────────────────────────────

class ThresholdScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 760L, outStart = 1040L, end = 1800L) {
    private val INK = pal(0x020204, 0x06060C, 0x0C0A16, 0x141020)

    override fun render(t: Long, out: IntArray) {
        val slit = (w * 1.6f + 40f) * LT.easeIn(LT.progress(t, outStart, end - 40))
        for (y in 0 until h) for (x in 0 until w) {
            val n = LT.fbm(x * 0.07f, y * 0.07f + t / 2500f)
            val edgeD = minOf(minOf(x, w - 1 - x), minOf(y, h - 1 - y)).toFloat()
            if (edgeD > pin(t) * (minOf(w, h) * 0.5f + 40f) + (n - 0.5f) * 40f - 20f) { out[y * w + x] = 0; continue }
            val dx = abs(x + 0.5f - w / 2f)
            val lens = slit * (1f - ((y + 0.5f - h / 2f) / (h * 0.62f)).let { it * it })   // štěrbina tvaru oka
            if (t >= outStart && dx < lens - 1f) { out[y * w + x] = 0; continue }
            var col = ramp(INK, n, x, y)
            if (t >= outStart) {
                val glow = ((lens + 18f - dx) / 18f).coerceIn(0f, 1f)
                if (glow > 0f) col = LT.mix(col, c(0xFFF6E0), glow * (if (dx < lens + 2f) 1f else 0.8f))
            } else if (t > inEnd - 100) {
                val glow = ((3f - dx) / 3f).coerceIn(0f, 1f) * LT.progress(t, inEnd - 100, outStart)   // první prasklina světla
                if (glow > 0f && abs(y - h / 2f) < h * 0.3f) col = LT.mix(col, c(0xFFF6E0), glow)
            }
            out[y * w + x] = col
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Kmen: zdola se přes obrazovku přesune řez kmenem (letokruhy, kůra), pak se po paprscích rozštípne a odpadne
// ─────────────────────────────────────────────────────────────────────────────

class TreeRingScene(w: Int, h: Int) : PhasedScene(w, h) {
    private val WOOD = pal(0x4A2A14, 0x6A3E1E, 0x8A5628, 0xAC7238, 0xC8904C, 0xE0AE68)
    private val BARK = pal(0x1A100A, 0x2A1A10, 0x3E2818)

    override fun render(t: Long, out: IntArray) {
        val cx = w / 2f; val cy = h / 2f
        val R = diag * 0.56f
        val slideY = (1f - LT.easeOut(LT.progress(t, 0, inEnd))) * (h + R)     // řez vyjede zdola
        val split = pout(t)
        for (y in 0 until h) for (x in 0 until w) {
            val dx = x + 0.5f - cx; val dy = y + 0.5f - (cy + slideY)
            var r = hypot(dx, dy)
            val a = atan2(dy, dx)
            r += sin(a * 5f + r * 0.05f) * minOf(2.5f, r * 0.06f)        // nepravidelné letokruhy (u jádra skoro kruhové)
            if (r > R) { out[y * w + x] = 0; continue }
            if (t >= outStart) {                                        // klíny odpadají jeden po druhém
                val wedge = floor(((a + 3.1416f) / 6.2832f) * 9f).toInt()
                if (LT.hash(wedge, 3) * 0.75f < split * 1.05f - 0.05f) { out[y * w + x] = 0; continue }
                val wa = ((a + 3.1416f) / 6.2832f * 9f) % 1f
                if (wa < 0.03f || wa > 0.97f) { out[y * w + x] = c(0x140A06); continue }    // trhlina
            }
            out[y * w + x] = when {
                r > R - 5f -> ramp(BARK, (LT.hash(x, y) + (R - r) / 5f) * 0.6f, x, y)
                r > R - 7f -> WOOD[5]
                else -> {
                    val ring = (r / 5.5f) % 1f
                    var v = 0.45f + 0.3f * sin(ring * 6.283f) + (LT.fbm(x * 0.2f, y * 0.02f) - 0.5f) * 0.2f
                    if (ring < 0.12f) v = 0.12f
                    if (r < 3f) v = 0.1f                                 // jádro
                    if (abs(sin(a * 13f)) < 0.04f && r > 12f && LT.hash((a * 13f).toInt(), 7) > 0.6f) v = 0.18f   // dřeňové paprsky
                    ramp(WOOD, v, x, y)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Střed kořenů: od krajů prorostou rudozlaté žíly, mezi nimi tepe tmavá dužina; dva údery srdce,
// pak se od středu rozběhne světelná vlna a odkryje mapu
// ─────────────────────────────────────────────────────────────────────────────

class HeartbeatScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 760L, outStart = 1060L, end = 1800L) {
    private val FLESH = pal(0x1A0408, 0x2E0810, 0x480E1A, 0x661826, 0x8A2434)
    private val VEIN = pal(0x8A1A1A, 0xD83A2A, 0xF8803A, 0xFFD27A)

    private fun beat(t: Long): Float {
        val ph = ((t % 620) / 620f)
        return maxOf(0f, 1f - abs(ph - 0.1f) * 12f) + 0.6f * maxOf(0f, 1f - abs(ph - 0.3f) * 12f)
    }

    override fun render(t: Long, out: IntArray) {
        val grow = (minOf(w, h) * 0.5f + 36f) * pin(t)
        val wave = diag * 0.56f * pout(t)
        val b = beat(t)
        for (y in 0 until h) for (x in 0 until w) {
            val edgeD = minOf(minOf(x, w - 1 - x), minOf(y, h - 1 - y)).toFloat()
            val n = LT.fbm(x * 0.06f, y * 0.06f)
            if (edgeD > grow + (n - 0.5f) * 34f - 17f) { out[y * w + x] = 0; continue }
            val r = d2c(x, y)
            if (t >= outStart && r < wave - 3f) { out[y * w + x] = 0; continue }
            // žíly: tenké hřbety šumu (|fbm - 0.5| malé), směřují ke středu
            val vn = LT.fbm(x * 0.045f + 3f, y * 0.045f - 2f)
            val vein = abs(vn - 0.5f)
            var col = ramp(FLESH, 0.2f + n * 0.6f + b * 0.25f, x, y)
            if (vein < 0.02f) col = VEIN[(1 + b * 2).toInt().coerceAtMost(3)]
            else if (vein < 0.035f) col = LT.mix(col, VEIN[0], 0.6f)
            if (t >= outStart && r < wave + 4f) col = LT.mix(VEIN[3], c(0xFFFFFF), 0.4f)     // světelná vlna
            out[y * w + x] = col
        }
    }
}
