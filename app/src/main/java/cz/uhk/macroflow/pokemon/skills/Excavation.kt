package cz.uhk.macroflow.pokemon.skills

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Aktivní vykopávka nálezu (Archeologie, docs/adr/0123) – stav a pravidla bez Androidu (pokryto testy).
 *
 * Sonda je mřížka [COLS] × [ROWS] políček po [CELL] art px. Nález (ikona 24 × 24 zvětšená ×[SCALE]) leží náhodně
 * v sondě; jeho políčka jsou ta, přes která vede dost jeho pixelů. Na každém políčku leží vrstvy hlíny.
 *  1. **Lopatka** sebere jednu vrstvu. Na políčku nálezu se poslední (jemná) vrstva lopatkou sebrat nesmí – nález
 *     praskne. Když lopatka odkryje políčko nálezu až na jemnou vrstvu, prosvítají v hlíně světlé tečky (varování).
 *  2. **Štětec** čistí jemnou vrstvu tahem prstu. Pásmo tempa (art px/s): rychleji = škrábance, pomaleji na nálezu =
 *     obrušování. Vítr občas zanese vyčištěná políčka nálezu pískem.
 *  3. **Vyzvednutí**: drž prst na nálezu, ten se zvedá; kymácí se a tahem do strany se vyvažuje. Mimo pásmo se poškodí.
 * Neporušenost 0–100 na konci určí kvalitu ([Quality.of]).
 */
class Excavation(
    val artifact: Artifact,
    /** Neprůhledné pixely ikony nálezu 24 × 24 (true = pixel). */
    iconMask: BooleanArray,
    val spec: Archaeology.DigSpec,
    val brushPower: Int,
    val rng: Random = Random.Default,
    /** Legendární štětec (Neomylná ruka): nález se nikdy nepoškodí. */
    val safe: Boolean = false
) {
    companion object {
        const val COLS = 7
        const val ROWS = 9
        const val CELL = 16
        const val ICON = 24
        const val SCALE = 2
        const val CRACK_DAMAGE = 15f
        const val LIFT_SECONDS = 2.6f
    }

    enum class Phase { DIG, BRUSH, LIFT, DONE }
    enum class DigResult { NOTHING, LAYER, SPECKS, BOTTOM, CRACK, ON_FINE }

    /** Levý horní roh ikony v sondě (art px od rohu sondy). */
    val iconX: Int
    val iconY: Int
    /** Políčka nálezu. */
    val art = BooleanArray(COLS * ROWS)
    /** Zbylé vrstvy na políčku (0 = odkryto). */
    val layers = IntArray(COLS * ROWS)
    /** Kolik vrstev tam bylo na začátku (pro barvu hloubky). */
    val startLayers = IntArray(COLS * ROWS)
    /** Jemná vrstva (prach) 0–1 na políčku s poslední vrstvou. */
    val fine = FloatArray(COLS * ROWS) { 1f }
    /** Prasklá políčka nálezu. */
    val cracked = BooleanArray(COLS * ROWS)
    /** Kde štětec škrábl (art px v sondě) – kreslí se jako rýhy. */
    val scratches = mutableListOf<Pair<Float, Float>>()
    var integrity = 100f
        private set
    var phase = Phase.DIG
        private set

    // vyzvednutí
    var lift = 0f
        private set
    var tilt = 0f
        private set
    private var drift = 0f

    init {
        val span = ICON * SCALE
        iconX = CELL + rng.nextInt(max(1, COLS * CELL - 2 * CELL - span + 1))
        iconY = CELL + rng.nextInt(max(1, ROWS * CELL - 2 * CELL - span + 1))
        val count = IntArray(COLS * ROWS)
        for (y in 0 until ICON) for (x in 0 until ICON) if (iconMask[y * ICON + x]) {
            for (sy in 0 until SCALE) for (sx in 0 until SCALE) {
                val px = iconX + x * SCALE + sx; val py = iconY + y * SCALE + sy
                count[(py / CELL) * COLS + px / CELL]++
            }
        }
        for (i in art.indices) art[i] = count[i] >= 10
        if (art.none { it }) art[count.indices.maxBy { count[it] }] = true
        for (i in layers.indices) {
            layers[i] = if (art[i]) spec.layers else (spec.layers - 1 + rng.nextInt(2)).coerceAtLeast(1)
            startLayers[i] = layers[i]
        }
    }

    fun index(col: Int, row: Int) = row * COLS + col
    val artCells: List<Int> get() = art.indices.filter { art[it] }

    /** Políčko nálezu, kde už prosvítá (jen jemná vrstva) – varování pro lopatku. */
    fun specks(i: Int) = art[i] && layers[i] == 1

    /** Hrana nálezu je vidět ze sousedního vykopaného políčka (lesk na stěně). */
    fun glint(i: Int): Boolean {
        if (art[i] || layers[i] != 0) return false
        val c = i % COLS; val r = i / COLS
        return listOf(c - 1 to r, c + 1 to r, c to r - 1, c to r + 1).any { (x, y) ->
            x in 0 until COLS && y in 0 until ROWS && art[index(x, y)] && layers[index(x, y)] > 0
        }
    }

    /** Lopatka na políčko. */
    fun dig(i: Int): DigResult {
        if (phase != Phase.DIG && phase != Phase.BRUSH) return DigResult.NOTHING
        if (layers[i] == 0) return DigResult.NOTHING
        if (art[i] && layers[i] == 1) {                       // poslední vrstva nad nálezem – prasklina
            layers[i] = 0; fine[i] = 0f; cracked[i] = true
            damage(CRACK_DAMAGE)
            updatePhase()
            return DigResult.CRACK
        }
        layers[i]--
        if (layers[i] == 1) fine[i] = 1f
        updatePhase()
        return when {
            art[i] && layers[i] == 1 -> DigResult.SPECKS
            layers[i] == 0 -> DigResult.BOTTOM
            else -> DigResult.LAYER
        }
    }

    /**
     * Tah štětcem přes políčko: [dist] art px za [dt] s rychlostí [speed] art px/s. Vrací poškození v tomto kroku.
     * Čistí se jen jemná vrstva (políčko s jednou vrstvou).
     */
    fun brush(i: Int, dist: Float, speed: Float, dt: Float, atX: Float = 0f, atY: Float = 0f): Float {
        if (phase != Phase.BRUSH && phase != Phase.DIG) return 0f
        if (layers[i] != 1) return 0f
        val slow = speed < spec.bandLo
        val rate = Archaeology.brushRate(brushPower) * (if (slow) 0.45f else 1f)
        fine[i] -= rate * dist
        var dmg = 0f
        if (art[i]) {
            if (speed > spec.bandHi) {
                dmg = ((speed - spec.bandHi) / spec.bandHi).coerceIn(0f, 2f) * 14f * dt
                if (rng.nextFloat() < 0.35f) scratches += atX to atY
            } else if (slow) dmg = 2.2f * dt
        }
        if (fine[i] <= 0f) { fine[i] = 0f; layers[i] = 0 }
        damage(dmg)
        updatePhase()
        return dmg
    }

    /** Poryv větru: zanese až [n] vyčištěných políček nálezu jemným pískem. Vrací zasypaná políčka. */
    fun wind(n: Int = 2): List<Int> {
        if (phase != Phase.BRUSH) return emptyList()
        val clean = artCells.filter { layers[it] == 0 && !cracked[it] }.shuffled(rng).take(n)
        for (i in clean) { layers[i] = 1; fine[i] = 0.45f }
        return clean
    }

    /**
     * Vyzvednutí: [holding] = prst na nálezu, [push] = vyvažování (art px tahu do strany, + doprava).
     * Kymácení se vlastním tempem posouvá náklon; mimo pásmo ±1 se nález poškozuje.
     */
    fun liftStep(dt: Float, holding: Boolean, push: Float) {
        if (phase != Phase.LIFT) return
        if (!holding) { lift = max(0f, lift - dt * 0.4f); tilt *= 0.9f; return }
        drift += (rng.nextFloat() - 0.5f) * 3.2f * dt * spec.wobble
        drift = drift.coerceIn(-1.2f * spec.wobble, 1.2f * spec.wobble)
        tilt += drift * dt * 1.6f - push * 0.045f
        tilt = tilt.coerceIn(-1.6f, 1.6f)
        if (abs(tilt) > 1f) damage((abs(tilt) - 1f) * 18f * dt)
        lift = min(1f, lift + dt / LIFT_SECONDS)
        if (lift >= 1f) phase = Phase.DONE
    }

    private fun damage(v: Float) { if (safe) return; integrity = (integrity - v).coerceAtLeast(0f) }

    /** Všechna políčka nálezu jsou odkrytá i očištěná. */
    fun allClear(): Boolean = artCells.all { layers[it] == 0 }

    /** Kolik je nálezu odkryto (0–1) – pro ukazatel. */
    fun revealed(): Float = artCells.count { layers[it] == 0 }.toFloat() / artCells.size

    private fun updatePhase() {
        if (phase == Phase.DIG && artCells.all { layers[it] <= 1 }) phase = Phase.BRUSH
        if ((phase == Phase.BRUSH || phase == Phase.DIG) && allClear()) phase = Phase.LIFT
    }

    val quality: Quality get() = Quality.of(integrity.toInt())
}
