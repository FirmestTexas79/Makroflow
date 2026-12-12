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
               val palette: Map<Char, Int>, val views: Map<String, Hat.View>,
               /** Může padnout z truhly party (docs/adr/0175); ostatní mají vlastní zdroj v [HatDrops] (docs/adr/0179). */
               val inChests: Boolean = false,
               /** Královský efekt – svatozář a jiskry kolem hlavy (docs/adr/0178). */
               val royal: Boolean = false) {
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
        ), inChests = true),
    COWBOY("hat_cowboy", 2, "Kovbojský klobouk", "Kožený klobouk se širokou krempou a stříbrnou sponou. Štamgasti Krčmy ho občas najdou v truhle po Vessanovi.",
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
    BUCKET("hat_bucket", 3, "Rybářský klobouk", "Khaki klobouček s mouchou za páskou. Ryby se třesou – a kdo vydrží u vody, jednou ho vytáhne na háčku.",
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
        ), inChests = false),

    // ── Klobouky z truhel party (docs/adr/0178) ──
    BERET("hat_beret", 5, "Baret", "Tmavě modrý baret s ocáskem. Umělec, filozof, nebo prostě někdo, kdo ví, co chce.",
        HAT2_PAL, mapOf(
            "front" to View(listOf(
                "........OO.......",
                "......OOcOOOO....",
                "...OOOcddcbbbOO..",
                ".OOccdcbbbbbbbaO.",
                "OcccbbbbbbbbbbaaO",
                "ObbbbbbbbbbbaaaaO",
                ".OaaaaaaaaaaaaaO.",
                "..OOOOOOOOOOOOO.."
            ), 8, 7)
        ), inChests = true),
    STRAW("hat_straw", 6, "Slaměný klobouk", "Lehký slamák s červenou stuhou a mašlí. Do horka, na pole i k vodě. Dostaneš ho za splnění úkolů na Louce.",
        HAT2_PAL, mapOf(
            "front" to View(listOf(
                "........OOOOO........",
                "......OOvuuutOO......",
                ".....OvuuuuuuttO.....",
                ".....OuuvuuuuttsO....",
                ".....OuuuuuutttsO....",
                ".....ORRRRRRRrrrO....",
                ".....OrrrrrrrrrrOqqO.",
                "..OOOOuuuuutttssORROO",
                ".OvuuuuuuuuttttttOrRO",
                "OvuuuvuuuuuuttttttsrO",
                "OuuuuuuuuutttttttssO.",
                ".OOtttttttsssssssOO..",
                "...OOOOOOOOOOOOOOO..."
            ), 10, 12)
        )),
    PIRATE("hat_pirate", 7, "Pirátský klobouk", "Černý trojrohý klobouk se zlatým lemem a lebkou. Zakopaný poklad hledej v písku – při archeologii.",
        HAT2_PAL, mapOf(
            "front" to View(listOf(
                "...O.....O.....O...",
                "..OYO...OYO...OYO..",
                "..OyOOOOOnOOOOOyO..",
                ".OYnnnnnwwwnnnnnYO.",
                ".OymnnnwwwwwnnmmyO.",
                "OYmmnnnwkwkwnmmmmYO",
                "OymmmmnnwwwnnmmmmyO",
                ".OYmmmxmwxwmxmmmYO.",
                "..OyyyyyyyyyyyyyO..",
                "...OOOOOOOOOOOOO..."
            ), 9, 9)
        )),
    SOMBRERO("hat_sombrero", 8, "Sombrero", "Obří slaměné sombrero s barevným pruhem. Stín pro tebe i pro parťáka. Prý ho nechává Ignileo v raidové truhle.",
        HAT2_PAL, mapOf(
            "front" to View(listOf(
                "........OOO........",
                ".......OhggO.......",
                "......OhgggfO......",
                "......OggggfO......",
                ".....OhgggffeO.....",
                ".....OGRAGRAGO.....",
                ".....ORAGRAGRO.....",
                "..OOOgggggffeOOO...",
                ".OhgggggggggfffeO..",
                "OhggggggggggffffeeO",
                "OGRAGRAGRAGRAGRAGRO",
                ".OOeeeeeeeeeeeeeOO.",
                "...OOOOOOOOOOOOO..."
            ), 9, 12)
        )),
    OFFICER("hat_officer", 9, "Služební čepice", "Tmavá čepice se štítkem a zlatou hvězdou. Pořádek musí být – i v Kapse. Patří každému, kdo v Aréně dojde do Platiny.",
        HAT2_PAL, mapOf(
            "front" to View(listOf(
                "....OOOOOOOOOOO....",
                "..OOPLLLLLLMMMMOO..",
                ".OPLLLLLLYMMMMMNNO.",
                "OLLLLLLLYYYMMMMMNNO",
                "OLLLLLLYYYYYMMMMNNO",
                ".OMMMMMMYMYMMMMNNO.",
                "..OyyyyyyyyyyyyyO..",
                "..OWWVVVVVVVVVVVO..",
                "...OOOOOOOOOOOOO..."
            ), 9, 8)
        )),
    // Královská koruna (docs/adr/0178): jediný klobouk s efektem – svatozář a jiskry. Jen za výhru nad autorem v MTG Commanderu (promo kód).
    CROWN("hat_crown", 10, "Královská koruna", "Jediná svého druhu. Dostane ji jen ten, kdo porazí autora hry v MTG Commanderu. Září, jiskří a všichni to vidí.",
        CROWN_PAL, mapOf(
            "front" to View(listOf(
                ".........OYO.........",
                "........OYLGO........",
                "......O..OYO..O......",
                ".....OPOOLYGOOPO.....",
                "..O..OYvvVYVVVYO..O..",
                ".OPO.OYvvLRDVVYO.OPO.",
                ".OYOOLYDvLYDVLYDOOYO.",
                ".OYOvLYDvLYDVLYDVOYO.",
                "OLYDvLYDvLYDVLYDVLYDO",
                "OLYDvLYDvLYDVLYDVLYDO",
                "OLLLLLLLLLLLLLLLLLLLO",
                "OYYYYbBYYrRRYYYeEYYYO",
                "OGPGGBBGPRRRPGGEEGPGO",
                "ODDDDDDDDDDDDDDDDDDDO",
                "OWWwWWWwWWwWWwWWWwWWO",
                ".OOOOOOOOOOOOOOOOOOO."
            ), 10, 15)
        ), inChests = false, royal = true);


    class View(val rows: List<String>, val ax: Int, val ay: Int)

    companion object {
        fun from(id: String?) = entries.firstOrNull { it.id == id }
        fun fromCode(code: Int) = entries.firstOrNull { it.code == code }
    }
}

/** Kde padají klobouky mimo truhlu party (docs/adr/0179). Každý jen jednou – kdo ho má, nedostane ho znovu. */
object HatDrops {
    /** Raidová truhla po poraženém bossovi: jeho klobouk s touto šancí. Boss se vrací jednou za 4 týdny. */
    const val RAID_CHANCE = 0.25
    /** Průměrně tolik odpracovaných hodin rybaření / archeologie na jeden klobouk (šance roste s časem, ne s rychlostí). */
    const val GATHER_HOURS = 150.0

    fun raidHat(boss: cz.uhk.macroflow.pokemon.raid.RaidBoss): Hat? = when (boss) {
        cz.uhk.macroflow.pokemon.raid.RaidBoss.IGNILEO -> Hat.SOMBRERO
        cz.uhk.macroflow.pokemon.raid.RaidBoss.VESSAN -> Hat.COWBOY
        else -> null
    }

    fun gatherHat(skill: cz.uhk.macroflow.pokemon.skills.Skill): Hat? = when (skill) {
        cz.uhk.macroflow.pokemon.skills.Skill.FISHING -> Hat.BUCKET
        cz.uhk.macroflow.pokemon.skills.Skill.ARCHAEOLOGY -> Hat.PIRATE
        else -> null
    }

    /** Šance na klobouk za [workedSec] odpracovaných sekund (exponenciální – nezáleží, jestli se vybírá často, nebo naráz). */
    fun gatherChance(workedSec: Long): Double = 1 - kotlin.math.exp(-workedSec / 3600.0 / GATHER_HOURS)

    /** Služební čepice: první dosažení Platiny v hodnocené Aréně. */
    val OFFICER_TIER = cz.uhk.macroflow.pokemon.trainer.Ranked.Tier.PLATINUM
    const val STRAW_QUEST = "meadow_mastery"

    /** Doplní klobouky za to, co hráč splnil dřív, než existovaly (Platina, louka). Blokující – volat z IO. */
    fun catchUp(ctx: Context) {
        if (cz.uhk.macroflow.pokemon.trainer.Ranked.bestTier(ctx).ordinal >= OFFICER_TIER.ordinal) Hats.grant(ctx, Hat.OFFICER)
        val db = cz.uhk.macroflow.data.AppDatabase.getDatabase(ctx)
        if (db.questDao().getQuestById(STRAW_QUEST)?.isCompleted == true) Hats.grant(ctx, Hat.STRAW)
    }
}

private val PAL: Map<Char, Int> by lazy { mapOf('O' to 0xFF171424.toInt(), 'd' to 0xFF1E1F30.toInt(), 'D' to 0xFF2C2F48.toInt(), 'M' to 0xFF3E4364.toInt(), 'L' to 0xFF5C648E.toInt(), 'H' to 0xFF8C96C4.toInt(), 'b' to 0xFF803A1E.toInt(), 'B' to 0xFFD67828.toInt(), 'Y' to 0xFFFAC454.toInt(), 'W' to 0xFFFFEEAA.toInt(), 'K' to 0xFF2A180E.toInt(), 'c' to 0xFF5C361C.toInt(), 'C' to 0xFF804E28.toInt(), 'N' to 0xFFA46A38.toInt(), 'S' to 0xFFC68C50.toInt(), 'T' to 0xFFE2B270.toInt(), 'q' to 0xFF321E14.toInt(), 'Q' to 0xFF4E2E1C.toInt(), 'x' to 0xFFB0B8C4.toInt(), 'X' to 0xFFECF0F6.toInt(), 'k' to 0xFF221E14.toInt(), 'g' to 0xFF585232.toInt(), 'G' to 0xFF767046.toInt(), 'j' to 0xFF96905C.toInt(), 'J' to 0xFFBAB278.toInt(), 'P' to 0xFFDAD29A.toInt(), 'r' to 0xFFC82E34.toInt(), 'R' to 0xFFFF786E.toInt(), 'w' to 0xFFFAFAF0.toInt(), 'e' to 0xFF367896.toInt(), 'E' to 0xFF78C4DC.toInt()) }
private val BUCKET_PAL: Map<Char, Int> by lazy { PAL + mapOf('q' to 0xFF3A3422.toInt()) }
private val HAT2_PAL: Map<Char, Int> by lazy { mapOf('O' to 0xFF1A1420.toInt(), 'a' to 0xFF2E3046.toInt(), 'b' to 0xFF464A6C.toInt(), 'c' to 0xFF62688E.toInt(), 'd' to 0xFF8A90B4.toInt(), 's' to 0xFF8A5A1E.toInt(), 't' to 0xFFC8902E.toInt(), 'u' to 0xFFEABF5A.toInt(), 'v' to 0xFFFFE49A.toInt(), 'r' to 0xFFB01E2A.toInt(), 'R' to 0xFFE8343C.toInt(), 'q' to 0xFFFF8A80.toInt(), 'k' to 0xFF1C1A22.toInt(), 'm' to 0xFF2E2C36.toInt(), 'n' to 0xFF48465A.toInt(), 'y' to 0xFFC8962A.toInt(), 'Y' to 0xFFF2C84A.toInt(), 'w' to 0xFFF4F0E6.toInt(), 'x' to 0xFFB8B4AA.toInt(), 'e' to 0xFF8A5E2C.toInt(), 'f' to 0xFFC48E4E.toInt(), 'g' to 0xFFE6B878.toInt(), 'h' to 0xFFF8DCA8.toInt(), 'G' to 0xFF3A9A4A.toInt(), 'A' to 0xFFF29A2A.toInt(), 'N' to 0xFF161C34.toInt(), 'M' to 0xFF243050.toInt(), 'L' to 0xFF384770.toInt(), 'P' to 0xFF5A6CA0.toInt(), 'V' to 0xFF121218.toInt(), 'W' to 0xFF3E3E4E.toInt()) }
private val CROWN_PAL: Map<Char, Int> by lazy { mapOf('O' to 0xFF2A1606.toInt(), 'D' to 0xFF9A5A0C.toInt(), 'G' to 0xFFD8961E.toInt(), 'Y' to 0xFFF8CC44.toInt(), 'L' to 0xFFFFF2A8.toInt(), 'R' to 0xFFC0102C.toInt(), 'r' to 0xFFFF6A7E.toInt(), 'B' to 0xFF1E4ED0.toInt(), 'b' to 0xFF8EC4FF.toInt(), 'E' to 0xFF14945A.toInt(), 'e' to 0xFF80F0B0.toInt(), 'V' to 0xFF6A0C2A.toInt(), 'v' to 0xFFA82446.toInt(), 'P' to 0xFFFFFFFF.toInt(), 'p' to 0xFFC8C8DC.toInt(), 'W' to 0xFFF6F4EE.toInt(), 'w' to 0xFF26222A.toInt(), 'X' to 0xFFD8D4CC.toInt()) }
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
