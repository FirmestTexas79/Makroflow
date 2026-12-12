package cz.uhk.macroflow.pokemon.cosmetic

import android.content.Context
import android.graphics.Bitmap
import cz.uhk.macroflow.pokemon.skills.SkillStore

/**
 * Klobouky – kosmetika hlavy (docs/adr/0174). Čistě vzhled, žádné staty; vyměnit jdou kdykoli.
 *
 * Každý klobouk má pohledy „front“ (dolů i šikmo dolů), „side“ (bok, vlevo zrcadlením) a „back“ (nahoru);
 * chybějící pohled = front. Kotva (ax, ay) je střed hlavy a spodní řádek krempy – přilepí se na kotvu
 * snímku postavy z hero.json (tools/sprites/gen_hero.py), takže sedí ve všech animacích.
 * Vlastnictví = předmět v batohu (id klobouku, synchronizuje se), nasazený klobouk = předmět [Hats.SLOT_ITEM] s kódem.
 * Kód klobouku se nikdy nemění (je uložený u hráčů).
 */
enum class Hat(val id: String, val code: Int, val label: String, val description: String,
               val palette: Map<Char, Int>, val views: Map<String, Hat.View>) {
    TOPHAT("hat_tophat", 1, "Cylindr", "Vysoký černý cylindr se zlatou páskou. Gentleman i v dole.",
        PAL, mapOf(
            "front" to View(listOf(
                "....OOOOOOOOO....",
                "....OHLLMMMDO....",
                "....OLMMMMDdO....",
                "....OLMMMDDdO....",
                "....OLMMMDDdO....",
                "....OLMMDDDdO....",
                "....OWYYYBBbO....",
                "....OBBBBbbbO....",
                "..OOOOOOOOOOOOO..",
                ".OLLMMMMMMDDDDdO.",
                ".OOMDDDDDDDDddOO.",
                "...OOOOOOOOOOO..."
            ), 8, 11)
        )),
    COWBOY("hat_cowboy", 2, "Kovbojský klobouk", "Kožený klobouk se širokou krempou a stříbrnou sponou.",
        PAL, mapOf(
            "front" to View(listOf(
                ".......KKK.KKK.......",
                "......KTSNKNCcK......",
                "......KSNNNCCcK......",
                "......KSNNCCCcK......",
                "......KNNCCCccK......",
                "......KQQQxQQqK......",
                "KK....KCCCCCccK....KK",
                "KSK..KKKKKKKKKKK..KcK",
                "KSSKKTTSSSNNNCCCKKccK",
                ".KSSNNNNNNCCCCCCCccK.",
                "..KKNNCCCCCCCCCCccKK.",
                "....KKKKKKKKKKKKKK..."
            ), 10, 11),
            "side" to View(listOf(
                "........KKKKK........",
                ".......KTSNNCK.......",
                "......KTSNNCCcK......",
                "......KSNNCCCcK......",
                "......KSNNCCccK......",
                "......KQQQQQQqK......",
                "K.....KNCCCCccK.....K",
                "KSK.KKKKKKKKKKKKK..KK",
                ".KSKTTSSSNNNNCCCCKKcK",
                "..KSSNNNNNCCCCCCCccK.",
                "...KKKKKKKKKKKKKKKK.."
            ), 10, 10),
            "back" to View(listOf(
                ".......KKKKKKK.......",
                "......KTSNNCCcK......",
                "......KSNNCCCcK......",
                "......KSNNCCCcK......",
                "......KNNCCCccK......",
                "......KQQQQQQqK......",
                "KK....KCCCCCccK....KK",
                "KSK..KKKKKKKKKKK..KcK",
                "KSSKKTTSSSNNNCCCKKccK",
                ".KSSNNNNNNCCCCCCCccK.",
                "..KKNNCCCCCCCCCCccKK.",
                "....KKKKKKKKKKKKKK..."
            ), 10, 11)
        )),
    BUCKET("hat_bucket", 3, "Rybářský klobouk", "Khaki klobouček s mouchou za páskou. Ryby se třesou.",
        BUCKET_PAL, mapOf(
            "front" to View(listOf(
                ".....kkkkkkk.....",
                "....kPJJJJGGk....",
                "...kPJJJJJGGgk...",
                "...kJJJJJGGGgk...",
                "...kqqqqqRwqqk...",
                "..kJJJJJJJGGGgk..",
                ".kJJJJGGGGGGGggk.",
                "kJJGGGGGGGGGggggk",
                "kkkkkkkkkkkkkkkkk"
            ), 8, 8),
            "side" to View(listOf(
                ".....kkkkkkk.....",
                "....kPJJJJGGk....",
                "...kPJJJJJGGgk...",
                "...kJJJJJGGGgk...",
                "...kqqqqqqqqqkr..",
                "..kJJJJJJJGGGgkw.",
                ".kJJJJGGGGGGGggk.",
                "kJJGGGGGGGGGggggk",
                "kkkkkkkkkkkkkkkkk"
            ), 8, 8),
            "back" to View(listOf(
                ".....kkkkkkk.....",
                "....kPJJJJGGk....",
                "...kPJJJJJGGgk...",
                "...kJJJJJGGGgk...",
                "...kqqqqqqqqqk...",
                "..kJJJJJJJGGGgk..",
                ".kJJJJGGGGGGGggk.",
                "kJJGGGGGGGGGggggk",
                "kkkkkkkkkkkkkkkkk"
            ), 8, 8)
        )),

    // Kuchařská čapka (docs/adr/0177): padá z přátelského sparingu s Gudwinem
    CHEF("hat_chef", 4, "Kuchařská čapka", "Vysoká bílá čapka, kterou Gudwin nosil, když ještě vařil. Hodí se k plotně i na sparing.",
        CHEF_PAL, mapOf(
            "front" to View(listOf(
                ".....OOOOOOO.....",
                "..OOOWWWWWWLOOO..",
                ".OWWWWWWWWWWLLMO.",
                "OWWWWWWWWWWLLLMMO",
                "OWWWWWWWWWLLLMMDO",
                "OLWWWWWWWLLLMMMDO",
                ".OLLWLWLLLMLMMDO.",
                "..OLWLWLLMLMMDO..",
                "..OLWLWLLMLMMDO..",
                "..OLWLWLLMLMMDO..",
                "..ODDDDDDDDDDDO..",
                "..OWWWWWWLLLMMO..",
                "..OLLLLLLMMMMDO..",
                "..OOOOOOOOOOOOO.."
            ), 8, 13),
            "side" to View(listOf(
                ".....OOOOOO......",
                "...OOWWWWWLOOO...",
                "..OWWWWWWWWLLMO..",
                ".OWWWWWWWWLLLMMO.",
                ".OWWWWWWWLLLMMDO.",
                ".OLWWWWWLLLMMMDO.",
                "..OLLWLWLLMLMDO..",
                "..OLWLWLLMLMMDO..",
                "..OLWLWLLMLMMDO..",
                "..OLWLWLLMLMMDO..",
                "..ODDDDDDDDDDDO..",
                "..OWWWWWWLLLMMO..",
                "..OLLLLLLMMMMDO..",
                "..OOOOOOOOOOOOO.."
            ), 8, 13)
        ));

    class View(val rows: List<String>, val ax: Int, val ay: Int)

    companion object {
        fun from(id: String?) = entries.firstOrNull { it.id == id }
        fun fromCode(code: Int) = entries.firstOrNull { it.code == code }
    }
}

private val PAL: Map<Char, Int> by lazy { mapOf('O' to 0xFF171424.toInt(), 'd' to 0xFF1E1F30.toInt(), 'D' to 0xFF2C2F48.toInt(), 'M' to 0xFF3E4364.toInt(), 'L' to 0xFF5C648E.toInt(), 'H' to 0xFF8C96C4.toInt(), 'b' to 0xFF803A1E.toInt(), 'B' to 0xFFD67828.toInt(), 'Y' to 0xFFFAC454.toInt(), 'W' to 0xFFFFEEAA.toInt(), 'K' to 0xFF2A180E.toInt(), 'c' to 0xFF5C361C.toInt(), 'C' to 0xFF804E28.toInt(), 'N' to 0xFFA46A38.toInt(), 'S' to 0xFFC68C50.toInt(), 'T' to 0xFFE2B270.toInt(), 'q' to 0xFF321E14.toInt(), 'Q' to 0xFF4E2E1C.toInt(), 'x' to 0xFFB0B8C4.toInt(), 'X' to 0xFFECF0F6.toInt(), 'k' to 0xFF221E14.toInt(), 'g' to 0xFF585232.toInt(), 'G' to 0xFF767046.toInt(), 'j' to 0xFF96905C.toInt(), 'J' to 0xFFBAB278.toInt(), 'P' to 0xFFDAD29A.toInt(), 'r' to 0xFFC82E34.toInt(), 'R' to 0xFFFF786E.toInt(), 'w' to 0xFFFAFAF0.toInt(), 'e' to 0xFF367896.toInt(), 'E' to 0xFF78C4DC.toInt()) }
private val BUCKET_PAL: Map<Char, Int> by lazy { PAL + mapOf('q' to 0xFF3A3422.toInt()) }
private val CHEF_PAL: Map<Char, Int> by lazy { mapOf('O' to 0xFF2A2C3C.toInt(), 'W' to 0xFFFCFCF6.toInt(), 'L' to 0xFFDCDDE8.toInt(),
    'M' to 0xFFB4B6C8.toInt(), 'D' to 0xFF8A8CA2.toInt()) }

object Hats {
    /** Nasazený klobouk (kód; 0 = bez klobouku) – ukládá se jako předmět, takže se zálohuje s ostatními. */
    const val SLOT_ITEM = "equip_hat"

    /** Pohled podle směru postavy (n/ne/nw zezadu, e/w z boku, jinak zepředu) a zda se zrcadlí. */
    fun viewFor(dir: String): Pair<String, Boolean> = when (dir) {
        "n", "ne", "nw" -> "back" to (dir == "nw")
        "e" -> "side" to false
        "w" -> "side" to true
        else -> "front" to (dir == "sw")
    }

    /** Klobouk, kterým se právě kreslí postava (načte [load]); [version] se mění při každé změně. */
    @Volatile var current: Hat? = null; private set
    @Volatile var version = 0; private set

    /** Blokující (Room) – volat z Dispatchers.IO. */
    fun load(ctx: Context): Hat? {
        val h = Hat.fromCode(SkillStore.count(ctx, SLOT_ITEM))?.takeIf { SkillStore.count(ctx, it.id) > 0 }
        if (h != current) { current = h; version++ }
        return h
    }

    fun owned(ctx: Context): List<Hat> = Hat.entries.filter { SkillStore.count(ctx, it.id) > 0 }

    /** Nasadí klobouk (musí ho mít), null = sundat. Blokující. */
    fun equip(ctx: Context, hat: Hat?): Boolean {
        if (hat != null && SkillStore.count(ctx, hat.id) <= 0) return false
        SkillStore.set(ctx, SLOT_ITEM, hat?.code ?: 0)
        if (hat != current) { current = hat; version++ }
        return true
    }

    /** Získání klobouku (truhla, odměna). True = nový, false = už ho měl. Blokující. */
    fun grant(ctx: Context, hat: Hat): Boolean {
        if (SkillStore.count(ctx, hat.id) > 0) return false
        SkillStore.add(ctx, hat.id, 1)
        return true
    }

    private val cache = HashMap<String, Bitmap>()

    /** Bitmapa pohledu (1 px = 1 px postavy), případně zrcadlená, a kotva v ní. */
    fun bitmap(hat: Hat, view: String, mirror: Boolean): Pair<Bitmap, Pair<Int, Int>> {
        val v = hat.views[view] ?: hat.views.getValue("front")
        val w = v.rows[0].length; val h = v.rows.size
        val bmp = cache.getOrPut("${hat.id}_${view}_$mirror") {
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                v.rows.forEachIndexed { y, r -> r.forEachIndexed { x, c ->
                    hat.palette[c]?.let { setPixel(if (mirror) w - 1 - x else x, y, it) }
                } }
            }
        }
        return bmp to ((if (mirror) w - 1 - v.ax else v.ax) to v.ay)
    }
}
