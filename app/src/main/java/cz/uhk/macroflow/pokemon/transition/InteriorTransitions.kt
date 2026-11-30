package cz.uhk.macroflow.pokemon.transition

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

// Přechody do zbylých lokací regionu 1 a do interiérů (kovárna, aréna, věž Charmirry, Věž Řádu Váhy) – docs/adr/0130.

// ─────────────────────────────────────────────────────────────────────────────
// Nebeský průsmyk: zdola se vyvalí oblaka ve stoupavém proudu, přes ně vlají šňůry modlitebních praporků;
// pak oblaka vystoupají nahoru a pryč
// ─────────────────────────────────────────────────────────────────────────────

class SkyFlagsScene(w: Int, h: Int) : PhasedScene(w, h) {
    private val CLOUD = pal(0x7A90B8, 0x98AECE, 0xB8CAE2, 0xD6E2F0, 0xEEF4FA, 0xFFFFFF)
    private val FLAGS = intArrayOf(c(0x3A6AD0), c(0xF4F4F0), c(0xD83A30), c(0x3AA050), c(0xF0C030))

    override fun render(t: Long, out: IntArray) {
        val front = h + 30f - (h + 70f) * pin(t)                   // horní hrana oblaků (stoupá)
        val back = h + 40f - (h + 90f) * pout(t)                    // spodní hrana při odchodu (stoupá za nimi)
        val rise = t / 1000f * 1.6f
        for (y in 0 until h) for (x in 0 until w) {
            val n = LT.fbm(x * 0.045f, y * 0.06f + rise)
            val wob = (n - 0.5f) * 46f
            if (y < front + wob || (t >= outStart && y > back + wob)) { out[y * w + x] = 0; continue }
            val edge = minOf(y - (front + wob), if (t >= outStart) back + wob - y else 99f)
            var v = 0.25f + n * 0.75f
            if (edge < 5f) v += 0.3f                                // prosvětlené okraje kup
            out[y * w + x] = ramp(CLOUD, v, x, y)
        }
        if (t in 350..outStart + 420) flags(t, out)
    }

    /** Tři šňůry praporků šikmo přes obrazovku, praporky se třepetají ve větru. */
    private fun flags(t: Long, out: IntArray) {
        val appear = minOf(1f, (t - 350) / 300f, if (t > outStart) 1f - (t - outStart) / 420f else 1f)
        val lift = (1f - appear) * h * 0.5f
        for (line in 0 until 3) {
            val y0 = h * (0.25f + line * 0.25f) + lift; val slope = if (line % 2 == 0) 0.22f else -0.18f
            for (x in 0 until w) {
                val sag = sin(x / w.toFloat() * 3.14159f) * 10f
                val ry = (y0 + (x - w / 2f) * slope + sag).toInt()
                over(out, x, ry, c(0x5A4A3A))
                val k = Math.floorDiv(x, 7)
                if (Math.floorMod(x, 7) < 5) {
                    val col = FLAGS[Math.floorMod(k + line, FLAGS.size)]
                    val flutter = sin(t / 70f + k * 1.3f + x * 0.4f) * 1.5f
                    for (j in 1..7) {
                        val c2 = if (Math.floorMod(x, 7) == 0 || j == 7) LT.mix(col, c(0x000000), 0.3f) else col
                        over(out, x + (flutter * j / 7f).toInt(), ry + j, c2)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Zapomenutý háj: od krajů obrazovky se popínají úponky a mech se spórami, pak se uprostřed
// otevře kruh lemovaný listím a zlatými světélky
// ─────────────────────────────────────────────────────────────────────────────

class GroveIrisScene(w: Int, h: Int) : PhasedScene(w, h) {
    private val MOSS = pal(0x08201C, 0x0E2E26, 0x164032, 0x20543E, 0x2E6E4A, 0x48905A)
    private val GOLD = c(0xF4E08A)

    override fun render(t: Long, out: IntArray) {
        val grow = (minOf(w, h) * 0.58f + 34f) * pin(t)                   // jak daleko od kraje sahá porost
        val iris = (diag * 0.55f + 10f) * pout(t) - 10f
        for (y in 0 until h) for (x in 0 until w) {
            val edgeD = minOf(minOf(x, w - 1 - x), minOf(y, h - 1 - y)).toFloat() * 1.15f
            val n = LT.fbm(x * 0.08f, y * 0.08f)
            val r = d2c(x, y)
            val ang = atan2(y - h / 2f, x - w / 2f)
            val leafy = sin(ang * 14f) * 3f + (n - 0.5f) * 10f      // listový lem otvoru
            if (edgeD > grow + (n - 0.5f) * 30f - 15f || (t >= outStart && r < iris + leafy)) { out[y * w + x] = 0; continue }
            val nearIris = t >= outStart && r < iris + leafy + 4f
            var v = 0.15f + n * 0.8f
            if (nearIris) v = 0.95f
            out[y * w + x] = ramp(MOSS, v, x, y)
        }
        vines(t, out)
        spores(t, out, iris)
    }

    /** Úponky: zvlněné čáry rostoucí od krajů ke středu s lístky. */
    private fun vines(t: Long, out: IntArray) {
        val k = pin(t)
        for (i in 0 until 10) {
            val fromLeft = i % 2 == 0
            val y0 = h * (0.08f + 0.9f * LT.hash(i, 90))
            val len = (w * 0.75f * k).toInt()
            for (s in 0 until len) {
                val x = if (fromLeft) s else w - 1 - s
                val y = (y0 + sin(s * 0.12f + i) * 6f + sin(s * 0.04f) * 10f).toInt()
                over(out, x, y, MOSS[5]); over(out, x, y + 1, MOSS[2])
                if (s % 9 == 4) { over(out, x, y - 1, MOSS[5]); over(out, x + 1, y - 2, c(0x6AB06A)); over(out, x - 1, y - 2, c(0x6AB06A)) }
                if (s % 23 == 11 && LT.hash(i, s) > 0.4f) { over(out, x, y - 3, c(0xF4F0FF)); over(out, x - 1, y - 3, c(0xD8D0F0)); over(out, x + 1, y - 3, c(0xD8D0F0)) }
            }
        }
    }

    private fun spores(t: Long, out: IntArray, iris: Float) {
        for (i in 0 until 36) {
            val a = LT.hash(i, 91) * 6.283f + t / 1500f
            val rr = if (iris > 0f) iris + 4f + LT.hash(i, 92) * 10f else LT.hash(i, 93) * diag * 0.5f
            val x = (w / 2f + cos(a) * rr + sin(t / 300f + i) * 2f).toInt(); val y = (h / 2f + sin(a) * rr - t / 200f % 4).toInt()
            val tw = (sin(t / 130f + i * 1.9f) + 1f) / 2f
            blend(out, x, y, GOLD, 0.4f + 0.6f * tw)
            if (tw > 0.75f) { blend(out, x + 1, y, GOLD, 0.4f); blend(out, x - 1, y, GOLD, 0.4f); blend(out, x, y + 1, GOLD, 0.4f); blend(out, x, y - 1, GOLD, 0.4f) }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Stará kovárna: shora se rozlije roztavený kov, po něm skáčou jiskry; pak kov chladne do tmavé
// krusty a ta se rozpadá
// ─────────────────────────────────────────────────────────────────────────────

class MoltenScene(w: Int, h: Int) : PhasedScene(w, h) {
    private val MELT = pal(0x5A0E06, 0x9A220A, 0xD8460E, 0xF87A1A, 0xFFB43A, 0xFFE07A, 0xFFF8D0)
    private val CRUST = pal(0x120C0E, 0x221A1C, 0x342A2A, 0x4A3E3A)

    override fun render(t: Long, out: IntArray) {
        val reach = (diag * 1.05f) * pin(t)
        val cool = pout(t)
        val flow = t / 1000f
        for (y in 0 until h) for (x in 0 until w) {
            val n = LT.fbm(x * 0.06f + flow * 0.3f, y * 0.05f - flow * 0.8f)
            val r = hypot(x + 0.5f - w / 2f, y + 12f)               // z horního středu
            if (r > reach + (n - 0.5f) * 40f) { out[y * w + x] = 0; continue }
            val cn = LT.fbm(x * 0.1f + 5f, y * 0.1f)
            if (t >= outStart) {
                if (cn < cool * 1.25f - 0.12f) { out[y * w + x] = 0; continue }      // krusta se drolí
                if (cn < cool * 2.1f) {
                    val glowCrack = abs(cn - (cool * 1.25f - 0.12f)) < 0.03f || abs(cn - cool * 2.1f) < 0.02f
                    out[y * w + x] = if (glowCrack) MELT[3] else ramp(CRUST, 0.2f + n * 0.7f, x, y)
                    continue
                }
            }
            val front = reach - r
            var v = 0.12f + n * 0.72f
            if (front < 4f) v = 0.95f                                // žhavé čelo proudu
            if (abs(n - 0.42f) < 0.025f) v = 0.15f                  // tmavší žíly strusky
            out[y * w + x] = ramp(MELT, v, x, y)
        }
        sparks(t, out)
    }

    private fun sparks(t: Long, out: IntArray) {
        for (i in 0 until 40) {
            val life = ((t / 1000f) * (1.2f + LT.hash(i, 1)) + LT.hash(i, 2)) % 1f
            val x0 = LT.hash(i, 3) * w; val y0 = h * (0.3f + 0.7f * LT.hash(i, 4))
            val vx = (LT.hash(i, 5) - 0.5f) * 60f
            val x = x0 + vx * life; val y = y0 - 70f * life + 80f * life * life
            val c2 = if (life < 0.5f) c(0xFFF8D0) else c(0xF87A1A)
            over(out, x.toInt(), y.toInt(), c2)
            if (life < 0.3f) over(out, (x - vx * 0.02f).toInt(), (y + 1).toInt(), c(0xFFB43A))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Aréna: ze stropní tyče se postupně rozvinou praporce (karmínové a modré se zlatým lemem, znakem
// a třásněmi), pak se zase srolují vzhůru
// ─────────────────────────────────────────────────────────────────────────────

class BannerScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 760L, outStart = 1000L, end = 1760L) {
    private val RED = pal(0x4A0A12, 0x780E1C, 0xA8182A, 0xD02A3A)
    private val BLUE = pal(0x0A1430, 0x14244E, 0x1E3874, 0x2E5096)
    private val GOLD = pal(0x6A4A10, 0xB0841E, 0xE8BC3A, 0xFFE68A)
    private val n = 5

    /** Spodní hrana i-tého praporce (px), s třásněmi pod ní. */
    private fun bottom(t: Long, i: Int): Float {
        val stagger = i * 0.09f
        val pi = LT.easeInOut(((LT.progress(t, 0, inEnd) - stagger) / (1f - 0.36f)).coerceIn(0f, 1f))
        val po = if (t < outStart) 0f else LT.easeInOut(((LT.progress(t, outStart, end - 40) - (n - 1 - i) * 0.09f) / (1f - 0.36f)).coerceIn(0f, 1f))
        return (h + 10f) * pi * (1 - po)
    }

    override fun render(t: Long, out: IntArray) {
        val bw = w.toFloat() / n
        val sway = if (held(t)) 0f else sin(t / 160f) * 1.2f
        for (y in 0 until h) for (x in 0 until w) {
            val i = (x / bw).toInt().coerceIn(0, n - 1)
            val b = bottom(t, i)
            if (b <= 0.5f) { out[y * w + x] = 0; continue }
            val u = x - i * bw                                       // pozice v praporci
            val fringe = if (((u + y) .toInt() and 3) < 2) 4f else 0f
            if (y > b + fringe) { out[y * w + x] = 0; continue }
            val pal = if (i % 2 == 0) RED else BLUE
            out[y * w + x] = when {
                y > b -> GOLD[if (fringe > 0f) 2 else 1]                  // třásně
                u < 1.2f || u > bw - 1.2f -> GOLD[1]
                u < 3f || u > bw - 3f -> GOLD[2]                     // zlatý lem
                y > b - 4 && b < h -> pal[0]                          // srolovaná část (válec) při navíjení
                else -> {
                    val fold = sin((u + sway) / bw * 6.283f * 1.5f)  // záhyby látky
                    ramp(pal, 0.5f + fold * 0.35f, x, y)
                }
            }
        }
        // znaky na praporcích: zlatá hvězda (červené) a zkřížené meče (modré)
        for (i in 0 until n) {
            val cx = ((i + 0.5f) * bw).toInt(); val cy = (h * 0.38f).toInt()
            if (bottom(t, i) < cy + 10) continue
            if (i % 2 == 0) for (dy in -6..6) for (dx in -6..6) {
                val r = hypot(dx.toFloat(), dy.toFloat()); val a = atan2(dy.toFloat(), dx.toFloat())
                if (r < 2.5f + 3.5f * ((cos(a * 5f - 1.57f) + 1f) / 2f).let { it * it }) over(out, cx + dx, cy + dy, GOLD[if (dx + dy < 0) 3 else 2])
            } else for (k in -6..6) {
                over(out, cx + k, cy + k, GOLD[3]); over(out, cx + k, cy - k, GOLD[2])
                if (abs(k) == 4) for (j in -2..2) { over(out, cx + k + j, cy + k - j, GOLD[1]); over(out, cx + k + j, cy - k + j, GOLD[1]) }
            }
        }
        // stropní tyč
        if (t in 1 until end - 40) for (x in 0 until w) for (y in 0..2) over(out, x, y, c(if (y == 0) 0x8A5A2A else 0x4A2A14))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Věž Charmirry: zdola se vyvalí růžovo-tyrkysový lektvarový dým s jiskrami, pak se rozvine
// po spirále (Charmirřin znak) od středu
// ─────────────────────────────────────────────────────────────────────────────

class PotionSmokeScene(w: Int, h: Int) : PhasedScene(w, h, inEnd = 760L, outStart = 1000L, end = 1800L) {
    private val PINK = pal(0x3A0E2A, 0x6A1A48, 0xA02A6E, 0xD04A96, 0xF27CBC, 0xFFB6DC)
    private val TEAL = pal(0x0A2A2A, 0x10484A, 0x1A7470, 0x2AA49A, 0x56D8C4, 0xA6FFEC)

    override fun render(t: Long, out: IntArray) {
        val front = h + 30f - (h + 70f) * pin(t)
        val rise = t / 1000f * 1.1f
        val p = pout(t) * 1.2f - 0.08f
        for (y in 0 until h) for (x in 0 until w) {
            val n = LT.fbm(x * 0.05f + sin(y * 0.03f + rise) * 0.8f, y * 0.05f + rise)
            if (y < front + (n - 0.5f) * 50f) { out[y * w + x] = 0; continue }
            if (t >= outStart) {
                val r = d2c(x, y); val a = atan2(y - h / 2f, x - w / 2f)
                val s = ((a / 6.283f + r / 34f + t / 3000f) % 1f + 1f) % 1f
                if (s < p + (n - 0.5f) * 0.15f) { out[y * w + x] = 0; continue }
            }
            val mixK = LT.fbm(x * 0.03f + 9f, y * 0.04f - rise * 0.5f)
            val v = 0.12f + n * 0.88f
            val k = ((mixK - 0.38f) / 0.24f).coerceIn(0f, 1f)
            val kk = if (k + LT.bayer(x, y) * 0.3f > 0.5f) 1f else 0f      // ditherovaný přechod barev dýmu
            out[y * w + x] = if (k in 0.01f..0.99f) LT.mix(ramp(PINK, v, x, y), ramp(TEAL, v, x, y), kk * 0.6f + k * 0.4f) else ramp(if (k >= 0.99f) TEAL else PINK, v, x, y)
            if (n > 0.78f) out[y * w + x] = LT.mix(out[y * w + x], c(0xFFF0FA), 0.5f)    // světlé chomáče
        }
        for (i in 0 until 30) {                                        // jiskry
            val x = (LT.hash(i, 1) * w + sin(t / 200f + i) * 4f).toInt()
            val y = (((LT.hash(i, 2) * h - t / 1000f * (20f + i)) % h + h) % h).toInt()
            val tw = (sin(t / 90f + i * 2.1f) + 1) / 2
            if (tw > 0.5f) { blend(out, x, y, c(0xFFFFFF), tw); if (tw > 0.85f) for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) blend(out, x + dx, y + dy, c(0xFFE6F2), 0.6f) }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Věž Řádu Váhy: z obou stran se střídavě zasunou mosazná měřítka s ryskami a čísly, uprostřed
// se zhoupnou váhy; pak měřítka vyjedou na opačnou stranu
// ─────────────────────────────────────────────────────────────────────────────

class RulerScene(w: Int, h: Int) : PhasedScene(w, h) {
    private val BRASS = pal(0x5A3A12, 0x8A6020, 0xB88A34, 0xDCB054, 0xF4D888)
    private val NAVY = pal(0x0A0E1A, 0x141C30, 0x223052)
    private val ROW = 16
    private val DIGITS = intArrayOf(0x7B6F, 0x2C97, 0x73E7, 0x73CF, 0x5BC9, 0x79CF, 0x79EF, 0x7249, 0x7BEF, 0x7BCF)

    override fun render(t: Long, out: IntArray) {
        val rows = h / ROW + 1
        for (y in 0 until h) {
            val r = y / ROW; val inR = y % ROW
            val fromLeft = r % 2 == 0
            val st = r.toFloat() / rows * 0.35f
            val pi = LT.easeInOut(((LT.progress(t, 0, inEnd) - st) / 0.65f).coerceIn(0f, 1f))
            val po = if (t < outStart) 0f else LT.easeInOut(((LT.progress(t, outStart, end - 40) - st) / 0.65f).coerceIn(0f, 1f))
            val len = w * pi; val gone = w * po
            for (x in 0 until w) {
                val u = if (fromLeft) x.toFloat() else (w - 1 - x).toFloat()           // vzdálenost od kraje, odkud jede
                val visible = u < len && u >= gone
                if (!visible) { out[y * w + x] = 0; continue }
                // páska jede: rysky se posouvají s ní
                val tick = ((u - len + 400).toInt() % 400 + 400) % 400
                out[y * w + x] = when {
                    inR >= 13 -> NAVY[if (inR == 13) 0 else 1]                      // mezera mezi měřítky
                    inR == 0 -> BRASS[4]
                    inR == 12 -> BRASS[0]
                    tick % 20 == 0 && inR < 8 -> NAVY[0]                            // dlouhá ryska
                    tick % 10 == 0 && inR < 5 -> NAVY[1]
                    tick % 2 == 0 && inR < 3 -> BRASS[1]
                    else -> ramp(BRASS, 0.75f - inR / 16f, x, y)
                }
                // čísla u dlouhých rysek
                val dx = tick % 20 - 2
                if (inR in 7..11 && dx in 0..2) {
                    val d = (tick / 20) % 10
                    if ((DIGITS[d] shr ((4 - (inR - 7)) * 3 + (2 - dx))) and 1 == 1) out[y * w + x] = NAVY[0]
                }
            }
        }
        if (t in inEnd - 80..outStart + 200) scale(t, out)
    }

    /** Váhy uprostřed: sloupek, kymácející se rameno a dvě misky. */
    private fun scale(t: Long, out: IntArray) {
        val cx = w / 2; val cy = h / 2
        val tilt = sin(t / 160f) * 0.18f
        for (y in -16..20) for (dx in -2..3) over(out, cx + dx, cy + y, NAVY[0])      // tmavý podklad pro čitelnost
        for (k in -25..25) for (d in -1..2) over(out, cx + k, (cy - 14 + k * tilt).toInt() + d, NAVY[0])
        for (y in -14..18) { over(out, cx, cy + y, BRASS[4]); over(out, cx + 1, cy + y, BRASS[2]) }
        for (dx in -6..7) { over(out, cx + dx, cy + 18, BRASS[3]); over(out, cx + dx, cy + 19, BRASS[1]) }
        for (k in -22..22) {
            val y = (cy - 14 + k * tilt).toInt()
            over(out, cx + k, y, BRASS[4]); over(out, cx + k, y + 1, BRASS[1])
        }
        for (side in listOf(-1, 1)) {
            val ex = cx + side * 22; val ey = (cy - 14 + side * 22 * tilt).toInt()
            for (k in 0..9) { over(out, ex - k / 2, ey + k, BRASS[2]); over(out, ex + k / 2, ey + k, BRASS[2]) }
            for (dx in -6..6) { over(out, ex + dx, ey + 10, BRASS[3]); if (abs(dx) < 5) over(out, ex + dx, ey + 11, BRASS[1]) }
        }
        for ((dx, dy) in listOf(0 to -16, -1 to -16, 1 to -16, 0 to -17)) over(out, cx + dx, cy + dy, BRASS[4])
    }
}

/** Úhel v rozsahu 0..1 (pomocník). */
internal fun turns(a: Float) = ((a / 6.2831855f) % 1f + 1f) % 1f
internal fun floorI(v: Float) = floor(v).toInt()
