package cz.uhk.macroflow.pokemon.trade

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Minimální QR kód pro kód výměny (verze 1, oprava M, bajtový režim, maska 0) – do 14 bajtů textu.
 * Čte ho každá čtečka i [com.google.mlkit.vision.codescanner.GmsBarcodeScanning], kterou už aplikace má.
 * ponytail: jen verze 1; delší text by potřeboval vyšší verze a zarovnávací vzory.
 */
object QrCode {
    const val SIZE = 21
    private const val DATA = 16
    private const val EC = 10

    /** Matice [řádek][sloupec], true = tmavý modul. */
    fun encode(text: String): Array<BooleanArray> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        require(bytes.size <= 14) { "QR verze 1 unese nejvýš 14 bajtů" }
        val bits = ArrayList<Boolean>()
        fun put(v: Int, n: Int) = repeat(n) { bits += (v shr (n - 1 - it)) and 1 == 1 }
        put(4, 4); put(bytes.size, 8)
        bytes.forEach { put(it.toInt() and 0xFF, 8) }
        put(0, minOf(4, DATA * 8 - bits.size))
        while (bits.size % 8 != 0) bits += false
        val data = IntArray(DATA)
        var n = bits.size / 8
        for (i in 0 until n) data[i] = (0 until 8).fold(0) { a, j -> (a shl 1) or if (bits[i * 8 + j]) 1 else 0 }
        var pad = 0xEC
        while (n < DATA) { data[n++] = pad; pad = pad xor (0xEC xor 0x11) }
        val cw = data + rs(data, EC)

        val m = Array(SIZE) { BooleanArray(SIZE) }
        val fn = Array(SIZE) { BooleanArray(SIZE) }
        fun set(x: Int, y: Int, v: Boolean) { m[y][x] = v; fn[y][x] = true }
        for (i in 0 until SIZE) { set(6, i, i % 2 == 0); set(i, 6, i % 2 == 0) }
        for ((cx, cy) in listOf(3 to 3, SIZE - 4 to 3, 3 to SIZE - 4))
            for (dy in -4..4) for (dx in -4..4) {
                val x = cx + dx; val y = cy + dy
                if (x in 0 until SIZE && y in 0 until SIZE) set(x, y, maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)).let { it != 2 && it != 4 })
            }
        // formát: oprava M (00), maska 0
        var rem = 0
        repeat(10) { rem = (rem shl 1) xor ((rem shr 9) * 0x537) }
        val f = rem xor 0x5412
        fun bit(i: Int) = (f shr i) and 1 == 1
        for (i in 0..5) set(8, i, bit(i))
        set(8, 7, bit(6)); set(8, 8, bit(7)); set(7, 8, bit(8))
        for (i in 9..14) set(14 - i, 8, bit(i))
        for (i in 0..7) set(SIZE - 1 - i, 8, bit(i))
        for (i in 8..14) set(8, SIZE - 15 + i, bit(i))
        set(8, SIZE - 8, true)

        var i = 0
        var right = SIZE - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (v in 0 until SIZE) for (j in 0..1) {
                val x = right - j
                val y = if ((right + 1) and 2 == 0) SIZE - 1 - v else v
                if (!fn[y][x] && i < cw.size * 8) { m[y][x] = (cw[i shr 3] shr (7 - (i and 7))) and 1 == 1; i++ }
            }
            right -= 2
        }
        for (y in 0 until SIZE) for (x in 0 until SIZE) if (!fn[y][x] && (x + y) % 2 == 0) m[y][x] = !m[y][x]
        return m
    }

    /** Ostrý obrázek s tichou zónou 4 moduly; [module] = pixely na modul. */
    fun bitmap(text: String, module: Int, dark: Int = Color.BLACK, light: Int = Color.WHITE): Bitmap {
        val m = encode(text)
        val side = (SIZE + 8) * module
        val px = IntArray(side * side) { light }
        for (y in 0 until SIZE) for (x in 0 until SIZE) if (m[y][x])
            for (dy in 0 until module) for (dx in 0 until module) px[((y + 4) * module + dy) * side + (x + 4) * module + dx] = dark
        return Bitmap.createBitmap(px, side, side, Bitmap.Config.ARGB_8888)
    }

    private fun mul(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) { z = (z shl 1) xor ((z shr 7) * 0x11D); z = z xor (((y shr i) and 1) * x) }
        return z and 0xFF
    }

    private fun rs(data: IntArray, deg: Int): IntArray {
        val d = IntArray(deg).also { it[deg - 1] = 1 }
        var root = 1
        repeat(deg) {
            for (j in d.indices) { d[j] = mul(d[j], root); if (j + 1 < d.size) d[j] = d[j] xor d[j + 1] }
            root = mul(root, 2)
        }
        val r = IntArray(deg)
        for (b in data) {
            val f = b xor r[0]
            System.arraycopy(r, 1, r, 0, deg - 1); r[deg - 1] = 0
            for (k in 0 until deg) r[k] = r[k] xor mul(d[k], f)
        }
        return r
    }
}
