package cz.uhk.macroflow.pokemon.skills

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Vybavení a AFK těžba/kácení (docs/adr/0035). Čistý Kotlin, pokryto testy.
 */

/** Záložky vybavení v okně postavy – každá ukáže jeden sloupec čtyř slotů. */
enum class GearTab(val label: String) { EQUIPS("EQUIPS"), ACCESS("ACCESS"), TOOLS("TOOLS"), TOOLS2("TOOLS 2"), TOOLS3("TOOLS 3") }

enum class GearSlot(val id: String, val label: String, val tab: GearTab, val locked: Boolean = false) {
    HELMET("helmet", "Přilba", GearTab.EQUIPS),
    CHEST("chest", "Hrudní plát", GearTab.EQUIPS),
    LEGS("legs", "Kalhoty", GearTab.EQUIPS),
    BOOTS("boots", "Boty", GearTab.EQUIPS),
    TRINKET("trinket", "Talisman", GearTab.ACCESS),
    PENDANT("pendant", "Přívěsek", GearTab.ACCESS),
    RING_1("ring1", "Prsten", GearTab.ACCESS),
    RING_2("ring2", "Prsten", GearTab.ACCESS),
    AXE("axe", "Sekera", GearTab.TOOLS),
    PICKAXE("pickaxe", "Krumpáč", GearTab.TOOLS),
    NET("net", "Síťka", GearTab.TOOLS),
    // Nástroje regionu 2 (docs/adr/0119, 0144): česák na Sadařství (místo bývalé signální lucerny), prut, lopatka se štětcem
    // pro Rybaření a Archeologii, srp na Bylinkářství
    PICKER("picker", "Česák", GearTab.TOOLS),
    ROD("rod", "Prut", GearTab.TOOLS2),
    TROWEL("trowel", "Lopatka", GearTab.TOOLS2),
    BRUSH("brush", "Štětec", GearTab.TOOLS2),
    SICKLE("sickle", "Srp", GearTab.TOOLS2),
    // Hlubina (docs/adr/0147): rýč na Kořenářství
    SPADE("spade", "Rýč", GearTab.TOOLS3);

    /** user_items „equip_<slot>“ = kód nasazeného předmětu (0 = prázdno). */
    val itemId: String get() = "equip_$id"

    companion object {
        fun of(tab: GearTab) = entries.filter { it.tab == tab }
    }
}

/** Předměty vybavení. Kód je trvalý (ukládá se do slotu), nikdy ho neměnit. */
/**
 * Schopnost legendárního nástroje. Návrh „bonusové dávky“: za každý odpracovaný kus je [chance] šance,
 * že se k němu přidá ještě [extra] kusů navíc (kácení / těžba / sběr), případně se děje něco zvláštního.
 */
enum class Ability(val label: String, val text: String, val skill: Skill, val chance: Double = 0.0, val extra: Int = 0) {
    WOODCUTTER_WRATH("Dřevorubcův hněv", "každé 10. poleno se zpracuje ×5", Skill.LOGGING, 0.10, 4),
    VEIN_OF_MAKROMONS("Žíla Makromonů", "každá 12. ruda se zpracuje ×4", Skill.MINING, 1.0 / 12, 3),
    SWARM_VEIL("Rojový závoj", "15 % šance, že se hmyz chytí ×3", Skill.BUG_CATCHING, 0.15, 2),
    EVERLASTING_HARVEST("Věčná úroda", "15 % šance, že strom hned znovu dozraje (kus navíc)", Skill.ORCHARD, 0.15, 1),
    GOLDEN_CATCH("Zlatý úlovek", "10 % úlovků přinese navíc rybu nejvzácnějšího druhu z místa; ryba nikdy neuteče – úlovek nepropadá ani po stropu AFK", Skill.FISHING, 0.10, 1),
    TOMB_SCENT("Hrobkový čich", "15 % šance na nález navíc", Skill.ARCHAEOLOGY, 0.15, 1),
    STEADY_HAND("Neomylná ruka", "nález se při odkrývání nikdy nepoškodí", Skill.ARCHAEOLOGY),
    WISP_GATHER("Bludičkový sběr", "20 % šance na bylinu navíc", Skill.HERBALISM, 0.20, 1),
    ROOT_DEEP("Kořen do hloubky", "12 % šance, že se kořen zpracuje ×3", Skill.ROOTCRAFT, 0.12, 2);
}

enum class Gear(
    val id: String,
    val code: Int,
    val slot: GearSlot,
    val label: String,
    val description: String,
    /** Síla nástroje = základ efektivity těžby / kácení. */
    val power: Int,
    /** Bonus k XP dovedností (0,1 = +10 %), sčítá se s bonusy ze stromu. */
    val xpBonus: Map<Skill, Double> = emptyMap(),
    /** Plochý bonus k efektivitě těžby / kácení (jen s nástrojem v ruce). */
    val efficiencyBonus: Map<Skill, Int> = emptyMap(),
    /** Bonus k šanci na dvojitý kus (multiore / multilog), 0,1 = +10 %. */
    val multiBonus: Map<Skill, Double> = emptyMap(),
    /** Legendární artefakt – v UI zlatý nápis. */
    val legendary: Boolean = false,
    /** O kolik častěji padá kořist z Makromonů (0,1 = ×1,1). */
    val dropRate: Double = 0.0,
    /** Snížení šance na útěk z ballu (0,2 = −20 %, počítá se jako pasivní bonus Chytání). */
    val catchBonus: Double = 0.0,
    /** Hodiny AFK navíc (zlaté nástroje). */
    val afkHours: Map<Skill, Int> = emptyMap(),
    /** Zvláštní schopnost legendárního nástroje (jen s ním v ruce). */
    val ability: Ability? = null
) {
    OLD_AXE("tool_axe_old", 1, GearSlot.AXE, "Stará sekera", "Otupená, ale pořád seká. Síla 10.", 10),
    OLD_PICKAXE("tool_pickaxe_old", 2, GearSlot.PICKAXE, "Starý krumpáč", "Rezavý, ale kámen rozbije. Síla 10.", 10),

    // ── Dobrodruhův set (docs/adr/0039) ──
    ADV_CAP("gear_adv_cap", 3, GearSlot.HELMET, "Dobrodruhova čepice",
        "Zelená čepice s pérem. +10 % XP za chytání.", 0, xpBonus = mapOf(Skill.CATCHING to 0.10)),
    ADV_TUNIC("gear_adv_tunic", 4, GearSlot.CHEST, "Dobrodruhova tunika",
        "Pevná tunika s opaskem. +10 % XP za výrobu.", 0, xpBonus = mapOf(Skill.CRAFTING to 0.10)),
    ADV_PANTS("gear_adv_pants", 5, GearSlot.LEGS, "Dobrodruhovy tepláky",
        "Pohodlné tepláky s pruhem. +10 % XP za pěstování.", 0, xpBonus = mapOf(Skill.HARVESTING to 0.10)),
    ADV_SLIPPERS("gear_adv_slippers", 6, GearSlot.BOOTS, "Dobrodruhovy pantofle",
        "Huňaté pantofle – kdo by řekl, že se v nich tak dobře těží. +50 k efektivitě těžby a kácení, +15 % XP za těžbu a kácení.", 0,
        xpBonus = mapOf(Skill.MINING to 0.15, Skill.LOGGING to 0.15),
        efficiencyBonus = mapOf(Skill.MINING to 50, Skill.LOGGING to 50)),

    // ── Artefakty z Gudwina (docs/adr/0040) ──
    MAKRO_AXE("tool_axe_makro", 7, GearSlot.AXE, "Makromonova sekera",
        "Artefakt z dob, kdy svět patřil jen Makromonům. Síla 1200, +150 % XP za kácení, +400 efektivita, +30 % dvojité poleno, AFK +16 h. Dřevorubcův hněv: každé 10. poleno ×5.", 1200,
        xpBonus = mapOf(Skill.LOGGING to 1.5), efficiencyBonus = mapOf(Skill.LOGGING to 400), multiBonus = mapOf(Skill.LOGGING to 0.30), afkHours = mapOf(Skill.LOGGING to 16),
        legendary = true, ability = Ability.WOODCUTTER_WRATH),
    MAKRO_PICKAXE("tool_pickaxe_makro", 8, GearSlot.PICKAXE, "Makromonův krumpáč",
        "Artefakt z dob, kdy svět patřil jen Makromonům. Síla 1200, +150 % XP za těžbu, +400 efektivita, +30 % dvojitá ruda, AFK +16 h. Žíla Makromonů: každá 12. ruda ×4.", 1200,
        xpBonus = mapOf(Skill.MINING to 1.5), efficiencyBonus = mapOf(Skill.MINING to 400), multiBonus = mapOf(Skill.MINING to 0.30), afkHours = mapOf(Skill.MINING to 16),
        legendary = true, ability = Ability.VEIN_OF_MAKROMONS),
    MAKRO_NET("tool_net_makro", 125, GearSlot.NET, "Makromonova síťka",
        "Artefakt z dob, kdy svět patřil jen Makromonům. Síla 1200, +150 % XP za chytání hmyzu, +400 efektivita, +30 % dvojitý úlovek, AFK +16 h. Rojový závoj: 15 % hmyzu ×3.", 1200,
        xpBonus = mapOf(Skill.BUG_CATCHING to 1.5), efficiencyBonus = mapOf(Skill.BUG_CATCHING to 400), multiBonus = mapOf(Skill.BUG_CATCHING to 0.30), afkHours = mapOf(Skill.BUG_CATCHING to 16),
        legendary = true, ability = Ability.SWARM_VEIL),
    MAKRO_PICKER("tool_picker_makro", 126, GearSlot.PICKER, "Makromonův česák",
        "Artefakt z dob, kdy svět patřil jen Makromonům. Síla 1200, +150 % XP za sad, +400 efektivita, +30 % dvojitý plod, AFK +16 h. Věčná úroda: 15 % šance, že strom hned znovu dozraje.", 1200,
        xpBonus = mapOf(Skill.ORCHARD to 1.5), efficiencyBonus = mapOf(Skill.ORCHARD to 400), multiBonus = mapOf(Skill.ORCHARD to 0.30), afkHours = mapOf(Skill.ORCHARD to 16),
        legendary = true, ability = Ability.EVERLASTING_HARVEST),
    MAKRO_ROD("tool_rod_makro", 127, GearSlot.ROD, "Makromonův prut",
        "Artefakt z dob, kdy svět patřil jen Makromonům. Síla 1200, +150 % XP za rybaření, +400 efektivita, +30 % dvojitý úlovek, AFK +16 h. Zlatý úlovek: 10 % ryb ×3. Ryba nikdy neuteče – úlovek nepropadá.", 1200,
        xpBonus = mapOf(Skill.FISHING to 1.5), efficiencyBonus = mapOf(Skill.FISHING to 400), multiBonus = mapOf(Skill.FISHING to 0.30), afkHours = mapOf(Skill.FISHING to 16),
        legendary = true, ability = Ability.GOLDEN_CATCH),
    MAKRO_TROWEL("tool_trowel_makro", 128, GearSlot.TROWEL, "Makromonova lopatka",
        "Artefakt z dob, kdy svět patřil jen Makromonům. Síla 1200, +150 % XP za archeologii, +400 efektivita, +30 % dvojitý nález, AFK +16 h. Hrobkový čich: 15 % šance na nález navíc.", 1200,
        xpBonus = mapOf(Skill.ARCHAEOLOGY to 1.5), efficiencyBonus = mapOf(Skill.ARCHAEOLOGY to 400), multiBonus = mapOf(Skill.ARCHAEOLOGY to 0.30), afkHours = mapOf(Skill.ARCHAEOLOGY to 16),
        legendary = true, ability = Ability.TOMB_SCENT),
    MAKRO_BRUSH("tool_brush_makro", 129, GearSlot.BRUSH, "Makromonův štětec",
        "Artefakt z dob, kdy svět patřil jen Makromonům. Jemnost 1200: pásmo tempa +100 %. Neomylná ruka: nález se při odkrývání nikdy nepoškodí.", 1200,
        legendary = true, ability = Ability.STEADY_HAND),
    MAKRO_SICKLE("tool_sickle_makro", 130, GearSlot.SICKLE, "Makromonův srp",
        "Artefakt z dob, kdy svět patřil jen Makromonům. Síla 1200, +150 % XP za bylinkářství, +400 efektivita, +30 % dvojitá bylina, AFK +16 h. Bludičkový sběr: 20 % šance na bylinu navíc.", 1200,
        xpBonus = mapOf(Skill.HERBALISM to 1.5), efficiencyBonus = mapOf(Skill.HERBALISM to 400), multiBonus = mapOf(Skill.HERBALISM to 0.30), afkHours = mapOf(Skill.HERBALISM to 16),
        legendary = true, ability = Ability.WISP_GATHER),
    MAKRO_SPADE("tool_spade_makro", 131, GearSlot.SPADE, "Makromonův rýč",
        "Artefakt z dob, kdy svět patřil jen Makromonům. Síla 1200, +150 % XP za kořenářství, +400 efektivita, +30 % dvojitý kořen, AFK +16 h. Kořen do hloubky: 12 % kořenů ×3.", 1200,
        xpBonus = mapOf(Skill.ROOTCRAFT to 1.5), efficiencyBonus = mapOf(Skill.ROOTCRAFT to 400), multiBonus = mapOf(Skill.ROOTCRAFT to 0.30), afkHours = mapOf(Skill.ROOTCRAFT to 16),
        legendary = true, ability = Ability.ROOT_DEEP),

    // ── Doplňky (docs/adr/0041) ──
    GRASS_RING("acc_ring_grass", 9, GearSlot.RING_1, "Travní prsten",
        "Prsten z živé révy se smaragdovým lístkem. +15 % XP za chytání.", 0, xpBonus = mapOf(Skill.CATCHING to 0.15)),
    FIRE_RING("acc_ring_fire", 10, GearSlot.RING_1, "Ohnivý prsten",
        "Zlatý prsten s jiskrou uvnitř kamene. +5 % XP za výrobu, pěstování, těžbu a kácení.", 0,
        xpBonus = mapOf(Skill.CRAFTING to 0.05, Skill.HARVESTING to 0.05, Skill.MINING to 0.05, Skill.LOGGING to 0.05)),
    ADV_NECKLACE("acc_necklace_adv", 11, GearSlot.PENDANT, "Dobrodruhův náhrdelník",
        "Perla, dušička a pixie prach na jednom řetízku. Kořist z Makromonů padá o 10 % častěji.", 0, dropRate = 0.10),
    FIRE_SOUL("acc_trinket_fire_soul", 12, GearSlot.TRINKET, "Duše ohně",
        "Uvnitř pořád žhne kousek magmatu. O 20 % menší šance, že Makromon uteče z ballu.", 0, catchBonus = 0.20),

    // ── Kovové nástroje (docs/adr/0043): každý stupeň silnější a s lepším pasivním bonusem ──
    COPPER_AXE("tool_axe_copper", 13, GearSlot.AXE, "Měděná sekera",
        "Poctivá měď na dubovém topůrku. Síla 25, +5 % XP za kácení.", 25, xpBonus = mapOf(Skill.LOGGING to 0.05)),
    COPPER_PICKAXE("tool_pickaxe_copper", 14, GearSlot.PICKAXE, "Měděný krumpáč",
        "Poctivá měď na dubovém topůrku. Síla 25, +5 % XP za těžbu.", 25, xpBonus = mapOf(Skill.MINING to 0.05)),
    SILVER_AXE("tool_axe_silver", 15, GearSlot.AXE, "Stříbrná sekera",
        "Lesklé ostří na březovém topůrku. Síla 60, +10 % XP za kácení, +5 % šance na dvojité poleno.", 60,
        xpBonus = mapOf(Skill.LOGGING to 0.10), multiBonus = mapOf(Skill.LOGGING to 0.05)),
    SILVER_PICKAXE("tool_pickaxe_silver", 16, GearSlot.PICKAXE, "Stříbrný krumpáč",
        "Lesklý hrot na březovém topůrku. Síla 60, +10 % XP za těžbu, +5 % šance na dvojitou rudu.", 60,
        xpBonus = mapOf(Skill.MINING to 0.10), multiBonus = mapOf(Skill.MINING to 0.05)),
    GOLD_AXE("tool_axe_gold", 17, GearSlot.AXE, "Zlatá sekera",
        "Zlaté ostří na javorovém topůrku. Síla 150, +20 % XP a +8 % dvojitá polena, kácí o 4 h déle bez tebe.", 150,
        xpBonus = mapOf(Skill.LOGGING to 0.20), multiBonus = mapOf(Skill.LOGGING to 0.08), afkHours = mapOf(Skill.LOGGING to 4)),
    GOLD_PICKAXE("tool_pickaxe_gold", 18, GearSlot.PICKAXE, "Zlatý krumpáč",
        "Zlatý hrot na javorovém topůrku. Síla 150, +20 % XP a +8 % dvojitá ruda, těží o 4 h déle bez tebe.", 150,
        xpBonus = mapOf(Skill.MINING to 0.20), multiBonus = mapOf(Skill.MINING to 0.08), afkHours = mapOf(Skill.MINING to 4)),

    // ── Síťky na hmyz v Dolech (docs/adr/0049): stará + tři kovové stupně jako sekery a krumpáče ──
    OLD_NET("tool_net_old", 19, GearSlot.NET, "Stará síťka",
        "Visela na rezavém háku u vstupu do Dolů. Pár ok je potrhaných, ale mušku chytí. Síla 10.", 10),
    COPPER_NET("tool_net_copper", 20, GearSlot.NET, "Měděná síťka",
        "Měděná obruč na dubové násadě. Síla 25, +5 % XP za chytání hmyzu.", 25, xpBonus = mapOf(Skill.BUG_CATCHING to 0.05)),
    SILVER_NET("tool_net_silver", 21, GearSlot.NET, "Stříbrná síťka",
        "Jemná stříbrná obruč na březové násadě. Síla 60, +10 % XP za chytání hmyzu, +5 % šance na dvojitý úlovek.", 60,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.10), multiBonus = mapOf(Skill.BUG_CATCHING to 0.05)),
    GOLD_NET("tool_net_gold", 22, GearSlot.NET, "Zlatá síťka",
        "Zlatá obruč na javorové násadě, oka tenká jako vlas. Síla 150, +20 % XP a +8 % dvojitý úlovek, chytá o 4 h déle bez tebe.", 150,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.20), multiBonus = mapOf(Skill.BUG_CATCHING to 0.08), afkHours = mapOf(Skill.BUG_CATCHING to 4)),

    // ── Odměna od havíře Vendelína (docs/adr/0050) ──
    MINER_LAMP("acc_trinket_miner_lamp", 23, GearSlot.TRINKET, "Havířský kahan",
        "Vendelínův kahan, ve kterém místo oleje svítí jiskřivky. +10 % XP za těžbu, kácení a chytání hmyzu a každá z nich běží o 2 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.MINING to 0.10, Skill.LOGGING to 0.10, Skill.BUG_CATCHING to 0.10),
        afkHours = mapOf(Skill.MINING to 2, Skill.LOGGING to 2, Skill.BUG_CATCHING to 2)),

    // ── Jiskřivý set (docs/adr/0053): stříbro, jiskřivky a kořist z Makromonů; boty i s krystalovými muškami ──
    // Kusy mají dvojnásobné bonusy proti prvnímu návrhu, boty trojnásobné – nejlepší nástroj z výroby
    // tak s nimi dosáhne na efektivitu potřebnou pro vzácnější místa.
    SPARK_HELM("gear_spark_helm", 24, GearSlot.HELMET, "Jiskřivá přilba",
        "Stříbrná přilba s hledím, za kterým svítí dvě jiskřivky. +30 % XP za těžbu, +80 k efektivitě těžby.", 0,
        xpBonus = mapOf(Skill.MINING to 0.30), efficiencyBonus = mapOf(Skill.MINING to 80)),
    SPARK_CUIRASS("gear_spark_cuirass", 25, GearSlot.CHEST, "Jiskřivý kyrys",
        "Stříbrný kyrys s lucernou na prsou – hejno jiskřivek se k ní samo slétá. +30 % XP za chytání hmyzu, +10 % šance na dvojitý úlovek.", 0,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.30), multiBonus = mapOf(Skill.BUG_CATCHING to 0.10)),
    SPARK_GREAVES("gear_spark_greaves", 26, GearSlot.LEGS, "Jiskřivé nohavice",
        "Stříbrné nohavice s jiskrou na kolenou. +30 % XP za kácení, +80 k efektivitě kácení.", 0,
        xpBonus = mapOf(Skill.LOGGING to 0.30), efficiencyBonus = mapOf(Skill.LOGGING to 80)),
    SPARK_BOOTS("gear_spark_boots", 27, GearSlot.BOOTS, "Jiskřivé boty",
        "Stříbrné boty s krystalem v holeni. +240 k efektivitě těžby, kácení i chytání hmyzu a +30 % XP za všechny tři.", 0,
        xpBonus = mapOf(Skill.MINING to 0.30, Skill.LOGGING to 0.30, Skill.BUG_CATCHING to 0.30),
        efficiencyBonus = mapOf(Skill.MINING to 240, Skill.LOGGING to 240, Skill.BUG_CATCHING to 240)),

    // ── Duhový set (docs/adr/0053): zlato a krystalové mušky; boty z magmových mušek ──
    PRISM_HELM("gear_prism_helm", 28, GearSlot.HELMET, "Duhová přilba",
        "Zlatá přilba s duhovým krystalem v čele. +50 % XP za těžbu, +12 % dvojitá ruda, těží o 4 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.MINING to 0.50), multiBonus = mapOf(Skill.MINING to 0.12), afkHours = mapOf(Skill.MINING to 4)),
    PRISM_CUIRASS("gear_prism_cuirass", 29, GearSlot.CHEST, "Duhový kyrys",
        "Zlatý kyrys se zasazeným krystalem, který láme světlo jako křídla krystalových mušek. +50 % XP za chytání hmyzu, +16 % dvojitý úlovek, chytá o 4 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.50), multiBonus = mapOf(Skill.BUG_CATCHING to 0.16), afkHours = mapOf(Skill.BUG_CATCHING to 4)),
    PRISM_GREAVES("gear_prism_greaves", 30, GearSlot.LEGS, "Duhové nohavice",
        "Zlaté nohavice s krystaly na kolenou. +50 % XP za kácení, +12 % dvojitá polena, kácí o 4 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.LOGGING to 0.50), multiBonus = mapOf(Skill.LOGGING to 0.12), afkHours = mapOf(Skill.LOGGING to 4)),
    MAGMA_BOOTS("gear_magma_boots", 31, GearSlot.BOOTS, "Magmové boty",
        "Černý krunýř magmových mušek se zlatým lemem, pod ním pořád prosvítá oheň. +450 k efektivitě těžby, kácení i chytání hmyzu, +45 % XP za všechny tři a kořist z Makromonů padá o 30 % častěji.", 0,
        xpBonus = mapOf(Skill.MINING to 0.45, Skill.LOGGING to 0.45, Skill.BUG_CATCHING to 0.45),
        efficiencyBonus = mapOf(Skill.MINING to 450, Skill.LOGGING to 450, Skill.BUG_CATCHING to 450), dropRate = 0.30),

    // kód 32 patřil Signální lucerně (zrušená, docs/adr/0115) – nepoužívat znovu

    // ── Česáky na ovoce ve Ztichlém sadu (docs/adr/0119): starý + tři kovové stupně jako ostatní nástroje ──
    OLD_PICKER("tool_picker_old", 33, GearSlot.PICKER, "Starý česák",
        "Visel na žebříku u jabloní. Drátěný koš je pokroucený a pytlík prodřený, ale jablko utrhne. Síla 10.", 10),
    COPPER_PICKER("tool_picker_copper", 34, GearSlot.PICKER, "Měděný česák",
        "Měděné prsty a lněný pytlík na dubové tyči. Síla 25, +5 % XP za sadařství.", 25, xpBonus = mapOf(Skill.ORCHARD to 0.05)),
    SILVER_PICKER("tool_picker_silver", 35, GearSlot.PICKER, "Stříbrný česák",
        "Jemné stříbrné prsty, které ovoce ani neodřou. Síla 60, +10 % XP za sadařství, +5 % šance na dvojitý kus.", 60,
        xpBonus = mapOf(Skill.ORCHARD to 0.10), multiBonus = mapOf(Skill.ORCHARD to 0.05)),
    GOLD_PICKER("tool_picker_gold", 36, GearSlot.PICKER, "Zlatý česák",
        "Zlatý koš na javorové tyči s hedvábným pytlíkem. Síla 150, +20 % XP a +8 % dvojitý kus, sklízí o 4 h déle bez tebe.", 150,
        xpBonus = mapOf(Skill.ORCHARD to 0.20), multiBonus = mapOf(Skill.ORCHARD to 0.08), afkHours = mapOf(Skill.ORCHARD to 4)),

    // ── Sadařův set (docs/adr/0119): ovoce ze sadu a suroviny z regionu 1 ──
    ORCHARD_HAT("gear_orchard_hat", 37, GearSlot.HELMET, "Slaměný klobouk",
        "Široká krempa proti slunci, červená stuha a jabloňový květ. +25 % XP za sadařství, +60 k efektivitě česáku.", 0,
        xpBonus = mapOf(Skill.ORCHARD to 0.25), efficiencyBonus = mapOf(Skill.ORCHARD to 60)),
    ORCHARD_APRON("gear_orchard_apron", 38, GearSlot.CHEST, "Sadařova zástěra",
        "Zelená zástěra s velkou kapsou a vyšitou hruškou. +25 % XP za sadařství, +8 % šance na dvojitý kus.", 0,
        xpBonus = mapOf(Skill.ORCHARD to 0.25), multiBonus = mapOf(Skill.ORCHARD to 0.08)),
    ORCHARD_PANTS("gear_orchard_pants", 39, GearSlot.LEGS, "Plátěné kalhoty",
        "Lněné kalhoty s pomerančovými záplatami na kolenou. +25 % XP za sadařství, sklízí o 3 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.ORCHARD to 0.25), afkHours = mapOf(Skill.ORCHARD to 3)),
    ORCHARD_BOOTS("gear_orchard_boots", 40, GearSlot.BOOTS, "Sadařovy holínky",
        "Zelené holínky se žlutým lemem – v mokré trávě pod stromy k nezaplacení. +200 k efektivitě česáku a +30 % XP za sadařství.", 0,
        xpBonus = mapOf(Skill.ORCHARD to 0.30), efficiencyBonus = mapOf(Skill.ORCHARD to 200)),

    // ── Pruty (docs/adr/0120): starý bambusový + tři kovové stupně ──
    OLD_ROD("tool_rod_old", 41, GearSlot.ROD, "Starý bambusový prut",
        "Visí na zábradlí visutého mostu. Bambus je popraskaný a vlasec zauzlovaný, ale okouna z mělčiny vytáhne. Síla 10.", 10),
    COPPER_ROD("tool_rod_copper", 42, GearSlot.ROD, "Měděný prut",
        "Dubový prut s měděným navijákem a očky. Síla 25, +5 % XP za rybaření.", 25, xpBonus = mapOf(Skill.FISHING to 0.05)),
    SILVER_ROD("tool_rod_silver", 43, GearSlot.ROD, "Stříbrný prut",
        "Pružný březový prut se stříbrným navijákem – vlasec se v proudu peřejí nezamotá. Síla 60, +10 % XP, +5 % šance na dvojitý úlovek.", 60,
        xpBonus = mapOf(Skill.FISHING to 0.10), multiBonus = mapOf(Skill.FISHING to 0.05)),
    GOLD_ROD("tool_rod_gold", 44, GearSlot.ROD, "Zlatý prut",
        "Javorový prut se zlatým navijákem a rubínovým splávkem. Síla 150, +20 % XP a +8 % dvojitý úlovek, rybaří o 4 h déle bez tebe.", 150,
        xpBonus = mapOf(Skill.FISHING to 0.20), multiBonus = mapOf(Skill.FISHING to 0.08), afkHours = mapOf(Skill.FISHING to 4)),

    // ── Rybářský set (docs/adr/0120): ryby z řeky, ovoce ze sadu a suroviny z regionu 1 ──
    FISHER_HAT("gear_fisher_hat", 45, GearSlot.HELMET, "Rybářský klobouk",
        "Plandavý klobouk s muškami zapíchnutými za páskou. +25 % XP za rybaření, +60 k efektivitě prutu.", 0,
        xpBonus = mapOf(Skill.FISHING to 0.25), efficiencyBonus = mapOf(Skill.FISHING to 60)),
    FISHER_VEST("gear_fisher_vest", 46, GearSlot.CHEST, "Rybářská vesta",
        "Vesta s dvanácti kapsami na háčky, olůvka a splávky. +25 % XP za rybaření, +8 % šance na dvojitý úlovek.", 0,
        xpBonus = mapOf(Skill.FISHING to 0.25), multiBonus = mapOf(Skill.FISHING to 0.08)),
    FISHER_WADERS("gear_fisher_waders", 47, GearSlot.LEGS, "Brodicí kalhoty",
        "Gumové kalhoty až na prsa se šlemi – stojíš v řece a nezmokneš. +25 % XP za rybaření, rybaří o 3 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.FISHING to 0.25), afkHours = mapOf(Skill.FISHING to 3)),
    FISHER_BOOTS("gear_fisher_boots", 48, GearSlot.BOOTS, "Brodicí boty",
        "Těžké kožené boty s plstěnou podrážkou, na kluzkých kamenech v peřejích nesklouznou. +200 k efektivitě prutu a +30 % XP za rybaření.", 0,
        xpBonus = mapOf(Skill.FISHING to 0.30), efficiencyBonus = mapOf(Skill.FISHING to 200)),

    // ── Lopatky (docs/adr/0123): AFK kopání na nalezištích – stará od archeoložky + tři kovové stupně ──
    OLD_TROWEL("tool_trowel_old", 49, GearSlot.TROWEL, "Stará lopatka",
        "Archeoložčina první lopatka, s rukojetí omotanou provázkem. Síla 10.", 10),
    COPPER_TROWEL("tool_trowel_copper", 50, GearSlot.TROWEL, "Měděná lopatka",
        "Měděný list na dubové rukojeti. Síla 25, +5 % XP za archeologii.", 25, xpBonus = mapOf(Skill.ARCHAEOLOGY to 0.05)),
    SILVER_TROWEL("tool_trowel_silver", 51, GearSlot.TROWEL, "Stříbrná lopatka",
        "Tenký stříbrný list, který prořízne i ztvrdlý písek. Síla 60, +10 % XP, +5 % šance na dvojitý kus.", 60,
        xpBonus = mapOf(Skill.ARCHAEOLOGY to 0.10), multiBonus = mapOf(Skill.ARCHAEOLOGY to 0.05)),
    GOLD_TROWEL("tool_trowel_gold", 52, GearSlot.TROWEL, "Zlatá lopatka",
        "Zlatý list s vyrytými glyfy Arhu. Síla 150, +20 % XP a +8 % dvojitý kus, kope o 4 h déle bez tebe.", 150,
        xpBonus = mapOf(Skill.ARCHAEOLOGY to 0.20), multiBonus = mapOf(Skill.ARCHAEOLOGY to 0.08), afkHours = mapOf(Skill.ARCHAEOLOGY to 4)),
    // ── Štětce (docs/adr/0123): aktivní vykopávka – širší pásmo tempa a rychlejší čištění ──
    OLD_BRUSH("tool_brush_old", 53, GearSlot.BRUSH, "Starý štětec",
        "Štětec s polovinou štětin. Na první nález stačí. Jemnost 10.", 10),
    COPPER_BRUSH("tool_brush_copper", 54, GearSlot.BRUSH, "Měděný štětec",
        "Měděná objímka a štětiny z kořínků. Jemnost 25: pásmo tempa +10 %, čistí rychleji.", 25),
    SILVER_BRUSH("tool_brush_silver", 55, GearSlot.BRUSH, "Stříbrný štětec",
        "Stříbrná objímka a měkké štětiny z dušiček. Jemnost 60: pásmo tempa +22 %, čistí rychleji.", 60),
    GOLD_BRUSH("tool_brush_gold", 56, GearSlot.BRUSH, "Zlatý štětec",
        "Zlatá objímka a štětiny, které se třpytí pixie prachem. Jemnost 150: pásmo tempa +40 %, čistí nejrychleji.", 150),

    // ── Archeologův set (docs/adr/0123): nálezy z hrobky, ryby, ovoce a suroviny z regionu 1 ──
    ARCH_HAT("gear_arch_hat", 57, GearSlot.HELMET, "Archeologův klobouk",
        "Široký plátěný klobouk se šňůrkou pod bradou. Ve slunci hrobky nezbytný. +25 % XP za archeologii, +60 k efektivitě lopatky.", 0,
        xpBonus = mapOf(Skill.ARCHAEOLOGY to 0.25), efficiencyBonus = mapOf(Skill.ARCHAEOLOGY to 60)),
    ARCH_SHIRT("gear_arch_shirt", 58, GearSlot.CHEST, "Archeologova košile",
        "Pískově hnědá košile s kapsami na štětce a šátkem proti prachu. +25 % XP za archeologii, +8 % šance na dvojitý kus.", 0,
        xpBonus = mapOf(Skill.ARCHAEOLOGY to 0.25), multiBonus = mapOf(Skill.ARCHAEOLOGY to 0.08)),
    ARCH_PANTS("gear_arch_pants", 59, GearSlot.LEGS, "Archeologovy kalhoty",
        "Odolné kalhoty s vyztuženými koleny – na klečení v sondě. +25 % XP za archeologii, kope o 3 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.ARCHAEOLOGY to 0.25), afkHours = mapOf(Skill.ARCHAEOLOGY to 3)),
    ARCH_BOOTS("gear_arch_boots", 60, GearSlot.BOOTS, "Archeologovy boty",
        "Vysoké šněrovací boty, do kterých se nedostane ani zrnko písku. +200 k efektivitě lopatky a +30 % XP za archeologii.", 0,
        xpBonus = mapOf(Skill.ARCHAEOLOGY to 0.30), efficiencyBonus = mapOf(Skill.ARCHAEOLOGY to 200)),

    // ── Srpy (docs/adr/0144): starý leží v rašeliništi + tři kovové stupně ──
    OLD_SICKLE("tool_sickle_old", 61, GearSlot.SICKLE, "Starý srp",
        "Rezavý srp s rukojetí omotanou provázkem. Někdo ho nechal ležet v rašeliništi – mech pořeže pořád. Síla 10.", 10),
    COPPER_SICKLE("tool_sickle_copper", 62, GearSlot.SICKLE, "Měděný srp",
        "Měděná čepel na dubové rukojeti. Síla 25, +5 % XP za bylinkářství.", 25, xpBonus = mapOf(Skill.HERBALISM to 0.05)),
    SILVER_SICKLE("tool_sickle_silver", 63, GearSlot.SICKLE, "Stříbrný srp",
        "Tenká stříbrná čepel, která blatouch usekne a list nepomačká. Síla 60, +10 % XP, +5 % šance na dvojitý trs.", 60,
        xpBonus = mapOf(Skill.HERBALISM to 0.10), multiBonus = mapOf(Skill.HERBALISM to 0.05)),
    GOLD_SICKLE("tool_sickle_gold", 64, GearSlot.SICKLE, "Zlatý srp",
        "Zlatá čepel s vykládanými lístky, v mlze slabě svítí. Síla 150, +20 % XP a +8 % dvojitý trs, sbírá o 4 h déle bez tebe.", 150,
        xpBonus = mapOf(Skill.HERBALISM to 0.20), multiBonus = mapOf(Skill.HERBALISM to 0.08), afkHours = mapOf(Skill.HERBALISM to 4)),

    // ── Bylinkářův set (docs/adr/0144): byliny z bažiny, ryby a ovoce z regionu 2, suroviny z regionu 1 ──
    HERB_HAT("gear_herb_hat", 65, GearSlot.HELMET, "Bylinkářův klobouk",
        "Plstěný klobouk se širokou krempou, za páskou snítka blatouchu. +25 % XP za bylinkářství, +60 k efektivitě srpu.", 0,
        xpBonus = mapOf(Skill.HERBALISM to 0.25), efficiencyBonus = mapOf(Skill.HERBALISM to 60)),
    HERB_COAT("gear_herb_coat", 66, GearSlot.CHEST, "Bylinkářský kabátec",
        "Mechově zelený kabátec s brašnou přes rameno, z brašny trčí kopřivy. +25 % XP za bylinkářství, +8 % šance na dvojitý trs.", 0,
        xpBonus = mapOf(Skill.HERBALISM to 0.25), multiBonus = mapOf(Skill.HERBALISM to 0.08)),
    HERB_PANTS("gear_herb_pants", 67, GearSlot.LEGS, "Kalhoty z kopřivového plátna",
        "Šedozelené kalhoty s koleny od rašeliny a provázkem místo opasku. +25 % XP za bylinkářství, sbírá o 3 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.HERBALISM to 0.25), afkHours = mapOf(Skill.HERBALISM to 3)),
    // ── Rudná štola (docs/adr/0146): krumpáč z obsidiánu a kobaltu ──
    OBSIDIAN_PICKAXE("tool_pickaxe_obsidian", 69, GearSlot.PICKAXE, "Obsidiánový krumpáč",
        "Černá skleněná hlava s kobaltovým ostřím na tmavém topůrku. Síla 280, +30 % XP a +10 % dvojitá ruda, těží o 6 h déle bez tebe.", 280,
        xpBonus = mapOf(Skill.MINING to 0.30), multiBonus = mapOf(Skill.MINING to 0.10), afkHours = mapOf(Skill.MINING to 6)),
    OBSIDIAN_AXE("tool_axe_obsidian", 70, GearSlot.AXE, "Obsidiánová sekera",
        "Černé skleněné ostří s kobaltovou hranou na topůrku z dračího dřeva. Síla 280, +30 % XP a +10 % dvojitá polena, kácí o 6 h déle bez tebe.", 280,
        xpBonus = mapOf(Skill.LOGGING to 0.30), multiBonus = mapOf(Skill.LOGGING to 0.10), afkHours = mapOf(Skill.LOGGING to 6)),
    COBALT_NET("tool_net_cobalt", 71, GearSlot.NET, "Kobaltová síťka",
        "Kobaltová obruč na cypřišové násadě, síť z vážčích vláken. Síla 280, +30 % XP a +10 % dvojitý úlovek, chytá o 6 h déle bez tebe.", 280,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.30), multiBonus = mapOf(Skill.BUG_CATCHING to 0.10), afkHours = mapOf(Skill.BUG_CATCHING to 6)),
    // ── Sady regionu 2 (docs/adr/0146): Horník, Dřevorubec, Lovec hmyzu ──
    MINER_HAT("gear_miner_hat", 72, GearSlot.HELMET, "Hornická přilba",
        "Tvrzená kůže s mosaznou obručí, vpředu karbidová lampa, která nezhasne ani v průvanu štoly. +25 % XP za těžbu, +60 k efektivitě krumpáče.", 0,
        xpBonus = mapOf(Skill.MINING to 0.25), efficiencyBonus = mapOf(Skill.MINING to 60)),
    MINER_CHEST("gear_miner_chest", 73, GearSlot.CHEST, "Hornická kazajka",
        "Kožená vesta s kšandami přes tmavou košili, v kapse vždycky kousek kobaltu pro štěstí. +25 % XP za těžbu, +8 % šance na dvojitou rudu.", 0,
        xpBonus = mapOf(Skill.MINING to 0.25), multiBonus = mapOf(Skill.MINING to 0.08)),
    MINER_LEGS("gear_miner_legs", 74, GearSlot.LEGS, "Kalhoty s chrániči",
        "Hrubé modré plátno, kožené chrániče kolen s nýty – klečet u žíly celý den. +25 % XP za těžbu, těží o 3 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.MINING to 0.25), afkHours = mapOf(Skill.MINING to 3)),
    MINER_BOOTS("gear_miner_boots", 75, GearSlot.BOOTS, "Okované boty",
        "Ocelová špička, podrážka s hřeby a mosazné háčky na šněrování. +200 k efektivitě krumpáče a +30 % XP za těžbu.", 0,
        xpBonus = mapOf(Skill.MINING to 0.30), efficiencyBonus = mapOf(Skill.MINING to 200)),
    LUMBER_HAT("gear_lumber_hat", 76, GearSlot.HELMET, "Vlněná čepice",
        "Kostkovaná čepice s bambulí, pletená z ovčí vlny. +25 % XP za kácení, +60 k efektivitě sekery.", 0,
        xpBonus = mapOf(Skill.LOGGING to 0.25), efficiencyBonus = mapOf(Skill.LOGGING to 60)),
    LUMBER_CHEST("gear_lumber_chest", 77, GearSlot.CHEST, "Flanelová košile",
        "Červená kostka, kožené kšandy a knoflíky z jasanu. +25 % XP za kácení, +8 % šance na dvojité poleno.", 0,
        xpBonus = mapOf(Skill.LOGGING to 0.25), multiBonus = mapOf(Skill.LOGGING to 0.08)),
    LUMBER_LEGS("gear_lumber_legs", 78, GearSlot.LEGS, "Záplatované plátěnky",
        "Olivové plátno s koženými záplatami na kolenou, ohrnuté nad botami. +25 % XP za kácení, kácí o 3 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.LOGGING to 0.25), afkHours = mapOf(Skill.LOGGING to 3)),
    LUMBER_BOOTS("gear_lumber_boots", 79, GearSlot.BOOTS, "Dřevorubecké boty",
        "Vysoké šněrovací boty s rudými tkaničkami a vlněnými podkolenkami. +200 k efektivitě sekery a +30 % XP za kácení.", 0,
        xpBonus = mapOf(Skill.LOGGING to 0.30), efficiencyBonus = mapOf(Skill.LOGGING to 200)),
    BUG_HAT("gear_bug_hat", 80, GearSlot.HELMET, "Helma se síťkou",
        "Tropická helma s tyrkysovou páskou a závojem proti komárům, na pásce špendlík s vážkou. +25 % XP za chytání hmyzu, +60 k efektivitě síťky.", 0,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.25), efficiencyBonus = mapOf(Skill.BUG_CATCHING to 60)),
    BUG_CHEST("gear_bug_chest", 81, GearSlot.CHEST, "Vesta s lahvičkami",
        "Khaki vesta s kapsami na lahvičky – v jedné spí můra, v druhé vážka. +25 % XP za chytání hmyzu, +8 % šance na dvojitý úlovek.", 0,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.25), multiBonus = mapOf(Skill.BUG_CATCHING to 0.08)),
    BUG_LEGS("gear_bug_legs", 82, GearSlot.LEGS, "Turistické pumpky",
        "Khaki pumpky do kolen a tyrkysové podkolenky – mezi rákosím nic nezachytí. +25 % XP za chytání hmyzu, chytá o 3 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.25), afkHours = mapOf(Skill.BUG_CATCHING to 3)),
    BUG_BOOTS("gear_bug_boots", 83, GearSlot.BOOTS, "Boty s návleky",
        "Měkké kotníkové boty s tyrkysovými návleky, našlapují tak tiše, že se ani skarabeus nepoplaší. +200 k efektivitě síťky a +30 % XP za chytání hmyzu.", 0,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.30), efficiencyBonus = mapOf(Skill.BUG_CATCHING to 200)),
    HERB_BOOTS("gear_herb_boots", 68, GearSlot.BOOTS, "Rašelinné boty",
        "Vysoké gumáky tmavé jako rašelina, s mechem na lemu – v bažině nezapadneš. +200 k efektivitě srpu a +30 % XP za bylinkářství.", 0,
        xpBonus = mapOf(Skill.HERBALISM to 0.30), efficiencyBonus = mapOf(Skill.HERBALISM to 200)),

    // ── Rýče (docs/adr/0147): starý stojí u ohňové hlídky na Stanici 8 + tři kovové stupně ──
    OLD_SPADE("tool_spade_old", 84, GearSlot.SPADE, "Starý rýč",
        "Rýč Řádu s ulomenou násadou a vyraženým S-8 na listu. Beton nerozbije, kořínky ano. Síla 10.", 10),
    COPPER_SPADE("tool_spade_copper", 85, GearSlot.SPADE, "Měděný rýč",
        "Měděný list na dubové násadě s příčkou na nohu. Síla 25, +5 % XP za kořenářství.", 25, xpBonus = mapOf(Skill.ROOTCRAFT to 0.05)),
    SILVER_SPADE("tool_spade_silver", 86, GearSlot.SPADE, "Stříbrný rýč",
        "Úzký stříbrný list, který se mezi kořeny vsune jako nůž a hlízu nenaťukne. Síla 60, +10 % XP, +5 % šance na dvojitý kořen.", 60,
        xpBonus = mapOf(Skill.ROOTCRAFT to 0.10), multiBonus = mapOf(Skill.ROOTCRAFT to 0.05)),
    GOLD_SPADE("tool_spade_gold", 87, GearSlot.SPADE, "Zlatý rýč",
        "Zlatý list s vyrytými kořeny, ve tmě Hlubiny se leskne jako svíčka. Síla 150, +20 % XP a +8 % dvojitý kořen, kope o 4 h déle bez tebe.", 150,
        xpBonus = mapOf(Skill.ROOTCRAFT to 0.20), multiBonus = mapOf(Skill.ROOTCRAFT to 0.08), afkHours = mapOf(Skill.ROOTCRAFT to 4)),

    // ── Kořenářův set (docs/adr/0147): kořeny z Hlubiny + suroviny z regionu 2 a 1 ──
    ROOT_HOOD("gear_root_hood", 88, GearSlot.HELMET, "Kořenářská kápě",
        "Kápě z tmavé plsti, nad čelem v drátěné klícce světélkující hlíza – svítí tam, kam se kope. +25 % XP za kořenářství, +60 k efektivitě rýče.", 0,
        xpBonus = mapOf(Skill.ROOTCRAFT to 0.25), efficiencyBonus = mapOf(Skill.ROOTCRAFT to 60)),
    ROOT_APRON("gear_root_apron", 89, GearSlot.CHEST, "Voskovaná zástěra",
        "Hnědá voskovaná zástěra přes šedou košili, v náprsní kapse svazek vláskových kořínků. +25 % XP za kořenářství, +8 % šance na dvojitý kořen.", 0,
        xpBonus = mapOf(Skill.ROOTCRAFT to 0.25), multiBonus = mapOf(Skill.ROOTCRAFT to 0.08)),
    ROOT_PANTS("gear_root_pants", 90, GearSlot.LEGS, "Kalhoty s kůrovými chrániči",
        "Tmavé pracovní kalhoty, na kolenou pláty z kůry – kleká se v nich na betonu i na kořeni. +25 % XP za kořenářství, kope o 3 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.ROOTCRAFT to 0.25), afkHours = mapOf(Skill.ROOTCRAFT to 3)),
    ROOT_BOOTS("gear_root_boots", 91, GearSlot.BOOTS, "Ovinuté boty",
        "Pevné boty s kovanou špičkou, holeně ovinuté lýkem z kořenů, aby se dovnitř nedostala hlína. +200 k efektivitě rýče a +30 % XP za kořenářství.", 0,
        xpBonus = mapOf(Skill.ROOTCRAFT to 0.30), efficiencyBonus = mapOf(Skill.ROOTCRAFT to 200)),

    // ── Nástroje světa 3 (docs/adr/0148): Kořen Spící, vláskové kořínky a Srdeční výhonek ──
    DEEP_PICKAXE("tool_pickaxe_deep", 92, GearSlot.PICKAXE, "Hlubinný krumpáč",
        "Hlava z Kořene Spící ztvrdlého jako kámen, prorostlá svítícími žilkami, násada z bledého kořene s rudým pruhem výhonku. Síla 380, +40 % XP, +12 % dvojitá ruda, těží o 8 h déle bez tebe.", 380,
        xpBonus = mapOf(Skill.MINING to 0.40), multiBonus = mapOf(Skill.MINING to 0.12), afkHours = mapOf(Skill.MINING to 8)),
    DEEP_AXE("tool_axe_deep", 93, GearSlot.AXE, "Hlubinná sekera",
        "Břit z Kořene Spící, ostrý jako sklo a těžký jako kámen, v týlu tepe Srdeční výhonek. Síla 380, +40 % XP, +12 % dvojité poleno, kácí o 8 h déle bez tebe.", 380,
        xpBonus = mapOf(Skill.LOGGING to 0.40), multiBonus = mapOf(Skill.LOGGING to 0.12), afkHours = mapOf(Skill.LOGGING to 8)),
    DEEP_NET("tool_net_deep", 94, GearSlot.NET, "Hlubinná síťka",
        "Obruč z Kořene Spící, síť spletená z vláskových kořínků – hmyz se do ní sám slétá za slabým světlem. Síla 380, +40 % XP, +12 % dvojitý úlovek, chytá o 8 h déle bez tebe.", 380,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.40), multiBonus = mapOf(Skill.BUG_CATCHING to 0.12), afkHours = mapOf(Skill.BUG_CATCHING to 8)),
    DEEP_PICKER("tool_picker_deep", 95, GearSlot.PICKER, "Hlubinný česák",
        "Koš z kůry Spící na násadě z bledého kořene, uvnitř svítí hlíza, aby bylo vidět i na nejvyšší větev. Síla 280, +30 % XP, +10 % dvojitý kus, sbírá o 6 h déle bez tebe.", 280,
        xpBonus = mapOf(Skill.ORCHARD to 0.30), multiBonus = mapOf(Skill.ORCHARD to 0.10), afkHours = mapOf(Skill.ORCHARD to 6)),
    DEEP_ROD("tool_rod_deep", 96, GearSlot.ROD, "Hlubinný prut",
        "Prut z ohebného vláskového kořene, vlasec z kořínku a splávek ze světélkující hlízy. Síla 280, +30 % XP, +10 % dvojitý úlovek, chytá o 6 h déle bez tebe.", 280,
        xpBonus = mapOf(Skill.FISHING to 0.30), multiBonus = mapOf(Skill.FISHING to 0.10), afkHours = mapOf(Skill.FISHING to 6)),
    DEEP_TROWEL("tool_trowel_deep", 97, GearSlot.TROWEL, "Hlubinná lopatka",
        "List z Kořene Spící, který se do písku zařízne bez zvuku, rukojeť z bledého kořene. Síla 280, +30 % XP, +10 % dvojitý nález, kope o 6 h déle bez tebe.", 280,
        xpBonus = mapOf(Skill.ARCHAEOLOGY to 0.30), multiBonus = mapOf(Skill.ARCHAEOLOGY to 0.10), afkHours = mapOf(Skill.ARCHAEOLOGY to 6)),
    DEEP_BRUSH("tool_brush_deep", 98, GearSlot.BRUSH, "Hlubinný štětec",
        "Štětiny z nejjemnějších vláskových kořínků v objímce z kůry Spící – z nálezu smete i prach z prachu. Jemnost 280: pásmo tempa +55 %, čistí nejrychleji.", 280),
    DEEP_SICKLE("tool_sickle_deep", 99, GearSlot.SICKLE, "Hlubinný srp",
        "Čepel z Kořene Spící zahnutá jako měsíc, na ostří tenká rudá žilka výhonku. Síla 280, +30 % XP, +10 % dvojitá bylina, sbírá o 6 h déle bez tebe.", 280,
        xpBonus = mapOf(Skill.HERBALISM to 0.30), multiBonus = mapOf(Skill.HERBALISM to 0.10), afkHours = mapOf(Skill.HERBALISM to 6)),
    DEEP_SPADE("tool_spade_deep", 100, GearSlot.SPADE, "Hlubinný rýč",
        "List z Kořene Spící a násada z kořene, kterou proráží rudý Srdeční výhonek – v ruce tiše tepe. Síla 280, +30 % XP, +10 % dvojitý kořen, kope o 6 h déle bez tebe.", 280,
        xpBonus = mapOf(Skill.ROOTCRAFT to 0.30), multiBonus = mapOf(Skill.ROOTCRAFT to 0.10), afkHours = mapOf(Skill.ROOTCRAFT to 6)),

    // ── Sady Hlubiny (docs/adr/0150): Razič, Mlžný dřevař, Světluškář – suroviny z Ražby, stromů a hejn Hlubiny ──
    DMINER_HAT("gear_dminer_hat", 101, GearSlot.HELMET, "Razičská přilba",
        "Ocelová přilba Řádu s vyraženým RAŽBA 2, místo lampy na čele výbrus z lumenitu – svítí sám, bez petroleje. +35 % XP za těžbu, +100 k efektivitě krumpáče.", 0,
        xpBonus = mapOf(Skill.MINING to 0.35), efficiencyBonus = mapOf(Skill.MINING to 100)),
    DMINER_COAT("gear_dminer_coat", 102, GearSlot.CHEST, "Razičský kabátec",
        "Těžký šedomodrý kabátec podšitý tichou rudou – když o něco zavadíš, nezazvoní. +35 % XP za těžbu, +12 % šance na dvojitou rudu.", 0,
        xpBonus = mapOf(Skill.MINING to 0.35), multiBonus = mapOf(Skill.MINING to 0.12)),
    DMINER_PANTS("gear_dminer_pants", 103, GearSlot.LEGS, "Kalhoty s lumenitovými chrániči",
        "Plátěné kalhoty Řádu, na kolenou destičky z lumenitu, které ve tmě slabě fialově svítí. +35 % XP za těžbu, těží o 5 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.MINING to 0.35), afkHours = mapOf(Skill.MINING to 5)),
    DMINER_BOOTS("gear_dminer_boots", 104, GearSlot.BOOTS, "Boty s mízovou podrážkou",
        "Okované boty, v podpatku zalitý úlomek mízového krystalu, který tepe do kroku. +300 k efektivitě krumpáče a +40 % XP za těžbu.", 0,
        xpBonus = mapOf(Skill.MINING to 0.40), efficiencyBonus = mapOf(Skill.MINING to 300)),
    FOGLOG_HAT("gear_foglog_hat", 105, GearSlot.HELMET, "Kapuce z bledé plsti",
        "Bílá plstěná kapuce z lýka bledé břízy, za páskou jehlice mlžné jedle. +35 % XP za kácení, +100 k efektivitě sekery.", 0,
        xpBonus = mapOf(Skill.LOGGING to 0.35), efficiencyBonus = mapOf(Skill.LOGGING to 100)),
    FOGLOG_COAT("gear_foglog_coat", 106, GearSlot.CHEST, "Kabát z břízové kůry",
        "Kabát pošitý šupinami bílé kůry – v mlze Signálního útesu splyneš s kmenem. +35 % XP za kácení, +12 % šance na dvojité poleno.", 0,
        xpBonus = mapOf(Skill.LOGGING to 0.35), multiBonus = mapOf(Skill.LOGGING to 0.12)),
    FOGLOG_PANTS("gear_foglog_pants", 107, GearSlot.LEGS, "Kalhoty z jedlové plsti",
        "Tmavě zelené kalhoty napuštěné pryskyřicí mlžné jedle – voní deštěm a nepropustí ani kapku. +35 % XP za kácení, kácí o 5 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.LOGGING to 0.35), afkHours = mapOf(Skill.LOGGING to 5)),
    FOGLOG_BOOTS("gear_foglog_boots", 108, GearSlot.BOOTS, "Boty z větve koruny",
        "Podrážky vyřezané z větve koruny – lehké jako kost, v řezu se třpytí hvězdný prach. +300 k efektivitě sekery a +40 % XP za kácení.", 0,
        xpBonus = mapOf(Skill.LOGGING to 0.40), efficiencyBonus = mapOf(Skill.LOGGING to 300)),
    GLOWBUG_HAT("gear_glowbug_hat", 109, GearSlot.HELMET, "Kukla s lucernou",
        "Šedá kukla, nad čelem skleněná lucerna, ve které spí mlžné světlušky – rozsvítí se, když se nadechneš. +35 % XP za chytání hmyzu, +100 k efektivitě síťky.", 0,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.35), efficiencyBonus = mapOf(Skill.BUG_CATCHING to 100)),
    GLOWBUG_COAT("gear_glowbug_coat", 110, GearSlot.CHEST, "Plášť s cvrččí kapsou",
        "Betonově šedý plášť s koženým popruhem, na hrudi lahvička se světluškou a v kapse cvrká cvrček. +35 % XP za chytání hmyzu, +12 % šance na dvojitý úlovek.", 0,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.35), multiBonus = mapOf(Skill.BUG_CATCHING to 0.12)),
    GLOWBUG_PANTS("gear_glowbug_pants", 111, GearSlot.LEGS, "Kalhoty se světelnou stopou",
        "Tmavé kalhoty s nášivkami z mlžných světlušek – za každým krokem chvíli zůstane bledá stopa. +35 % XP za chytání hmyzu, chytá o 5 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.35), afkHours = mapOf(Skill.BUG_CATCHING to 5)),
    GLOWBUG_BOOTS("gear_glowbug_boots", 112, GearSlot.BOOTS, "Tiché boty",
        "Měkké boty podšité krovkami slepých brouků – brouci po hlase poznají, že jsi jeden z nich. +300 k efektivitě síťky a +40 % XP za chytání hmyzu.", 0,
        xpBonus = mapOf(Skill.BUG_CATCHING to 0.40), efficiencyBonus = mapOf(Skill.BUG_CATCHING to 300)),

    // ── Set tichého rybáře (docs/adr/0151): ryby z tůně a jezera na Prahu ──
    DFISH_HAT("gear_dfish_hat", 113, GearSlot.HELMET, "Klobouk se světlými mušemi",
        "Tmavý klobouk se širokou krempou, za fialovou páskou mušky ze šupin lumenek – ve tmě svítí a ryby k nim stoupají. +35 % XP za rybaření, +100 k efektivitě prutu.", 0,
        xpBonus = mapOf(Skill.FISHING to 0.35), efficiencyBonus = mapOf(Skill.FISHING to 100)),
    DFISH_COAT("gear_dfish_coat", 114, GearSlot.CHEST, "Šupinová vesta",
        "Vesta pošitá černými šupinami inkoustovek přes fialovou košili – na hladině se v ní neodrazíš. +35 % XP za rybaření, +12 % šance na dvojitý úlovek.", 0,
        xpBonus = mapOf(Skill.FISHING to 0.35), multiBonus = mapOf(Skill.FISHING to 0.12)),
    DFISH_PANTS("gear_dfish_pants", 115, GearSlot.LEGS, "Brodicí kalhoty z úhoří kůže",
        "Stříbřité brodicí kalhoty z kůže úhoře koruny – v mělčině u soch nepromokneš ani do pasu. +35 % XP za rybaření, rybaří o 5 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.FISHING to 0.35), afkHours = mapOf(Skill.FISHING to 5)),
    DFISH_BOOTS("gear_dfish_boots", 116, GearSlot.BOOTS, "Boty s kořenovou podrážkou",
        "Podrážka spletená z vláskových kořínků – na kluzkých kamenech Prahu drží jako přisátá a nevydá ani zvuk. +300 k efektivitě prutu a +40 % XP za rybaření.", 0,
        xpBonus = mapOf(Skill.FISHING to 0.40), efficiencyBonus = mapOf(Skill.FISHING to 300)),

    // ── Set nočního sadaře (docs/adr/0152): ovoce z Hlubiny ──
    DORCH_HAT("gear_dorch_hat", 117, GearSlot.HELMET, "Slaměný klobouk",
        "Široký klobouk ze sušené trávy z Tábora na svahu – na krempě se drží chomáčky mlhy a chladí. +35 % XP za sadařství, +100 k efektivitě česáku.", 0,
        xpBonus = mapOf(Skill.ORCHARD to 0.35), efficiencyBonus = mapOf(Skill.ORCHARD to 100)),
    DORCH_APRON("gear_dorch_apron", 118, GearSlot.CHEST, "Zástěra s kapsou na švestky",
        "Jantarová zástěra barvy listí Výhonu přes tmavou košili, dole velká kapsa – švestky se v ní nepomačkají. +35 % XP za sadařství, +12 % šance na dvojitý kus.", 0,
        xpBonus = mapOf(Skill.ORCHARD to 0.35), multiBonus = mapOf(Skill.ORCHARD to 0.12)),
    DORCH_PANTS("gear_dorch_pants", 119, GearSlot.LEGS, "Kalhoty s kořenovými záplatami",
        "Tmavé kalhoty, na kolenou záplaty z kůry kořene, po kterém se leze k Výhonu nad propastí. +35 % XP za sadařství, sbírá o 5 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.ORCHARD to 0.35), afkHours = mapOf(Skill.ORCHARD to 5)),
    DORCH_BOOTS("gear_dorch_boots", 120, GearSlot.BOOTS, "Boty se svítícími tkaničkami",
        "Boty šněrované vlákny z lusků lucernek – ve tmě Lesa pod korunou vidíš, kam šlapeš. +300 k efektivitě česáku a +40 % XP za sadařství.", 0,
        xpBonus = mapOf(Skill.ORCHARD to 0.40), efficiencyBonus = mapOf(Skill.ORCHARD to 300)),

    // ── Set poutníka časem (docs/adr/0153): suroviny z Pralese Prastarého ──
    TIME_HAT("gear_time_hat", 121, GearSlot.HELMET, "Klobouk z palmového listí",
        "Klobouk spletený z listů palmy u chýše – v Pralese stín, v hrobce o dva tisíce let později už jen vzpomínka na stín. +35 % XP za archeologii, +100 k efektivitě lopatky.", 0,
        xpBonus = mapOf(Skill.ARCHAEOLOGY to 0.35), efficiencyBonus = mapOf(Skill.ARCHAEOLOGY to 100)),
    TIME_CLOAK("gear_time_cloak", 122, GearSlot.CHEST, "Plášť s pečetěmi",
        "Lněný plášť barvy říčního jílu, na lemu otisky pečetních válečků – kdo ho vidí, ví, že jsi byl v Arhu, když ještě stál. +35 % XP za archeologii, +12 % šance na dvojitý kus.", 0,
        xpBonus = mapOf(Skill.ARCHAEOLOGY to 0.35), multiBonus = mapOf(Skill.ARCHAEOLOGY to 0.12)),
    TIME_PANTS("gear_time_pants", 123, GearSlot.LEGS, "Kalhoty od říční hlíny",
        "Kalhoty s koleny ztvrdlými od jílu z břehu řeky. Klečí se v nich celý den a nic nebolí. +35 % XP za archeologii, kope o 5 h déle bez tebe.", 0,
        xpBonus = mapOf(Skill.ARCHAEOLOGY to 0.35), afkHours = mapOf(Skill.ARCHAEOLOGY to 5)),
    TIME_SANDALS("gear_time_sandals", 124, GearSlot.BOOTS, "Sandály s hvězdným sklem",
        "Sandály z Arhu, na přezkách kapky hvězdného skla – svítí, když se blížíš k něčemu, co čeká v hlíně. +300 k efektivitě lopatky a +40 % XP za archeologii.", 0,
        xpBonus = mapOf(Skill.ARCHAEOLOGY to 0.40), efficiencyBonus = mapOf(Skill.ARCHAEOLOGY to 300));

    /** Dá se vyrobit u pracovního stolu. */
    val craftable: Boolean get() = GearCrafting.recipe(this) != null

    companion object {
        fun from(id: String?) = entries.firstOrNull { it.id == id }
        fun fromCode(code: Int) = entries.firstOrNull { it.code == code }
        /** Co se dá nasadit do slotu (prsteny do obou prstenových). */
        /** Co jde nasadit do [slot]; legendární artefakty (ADR 0168) až na konci seznamu. */
        fun fitting(slot: GearSlot) = entries.filter { it.slot == slot || (it.slot == GearSlot.RING_1 && slot == GearSlot.RING_2) }
            .sortedBy { it.legendary }
    }
}

/** Místa těžby a kácení na mapě. */
enum class GatherSpot(
    val code: Int,
    val node: String,
    val skill: Skill,
    val label: String,
    val resource: Resource,
    /** Potřebná efektivita – pod ní to nejde vůbec. */
    val required: Int,
    /** Sekundy na kus při efektivitě přesně [required]. */
    val baseSeconds: Long,
    val xp: Int,
    val biome: String
) {
    COPPER(1, "zila_med", Skill.MINING, "Měděná žíla", Resource.ORE_COPPER, 10, 180, 10, "MOUNTAINS"),
    SILVER(2, "zila_stribro", Skill.MINING, "Stříbrná žíla", Resource.ORE_SILVER, 30, 360, 25, "CAVE_MAZE"),
    GOLD(3, "zila_zlato", Skill.MINING, "Zlatá žíla", Resource.ORE_GOLD, 70, 720, 60, "CAVE_OPEN"),
    OAK(4, "strom_dub", Skill.LOGGING, "Dub", Resource.LOG_OAK, 10, 180, 10, "MEADOW"),
    BIRCH(5, "strom_briza", Skill.LOGGING, "Bříza", Resource.LOG_BIRCH, 30, 360, 25, "FOREST"),
    MAPLE(6, "strom_javor", Skill.LOGGING, "Javor", Resource.LOG_MAPLE, 70, 720, 60, "FOREST"),
    // Chytání hmyzu síťkou v Dolech (docs/adr/0049) – mušky poletující ve vzduchu
    SPARK_FLIES(7, "hmyz_jiskrivky", Skill.BUG_CATCHING, "Jiskřivky u lucerny", Resource.BUG_SPARK, 10, 180, 10, "MINES"),
    CRYSTAL_FLIES(8, "hmyz_krystal", Skill.BUG_CATCHING, "Krystalové mušky", Resource.BUG_CRYSTAL, 30, 360, 25, "MINES"),
    MAGMA_FLIES(9, "hmyz_magma", Skill.BUG_CATCHING, "Magmové mušky", Resource.BUG_MAGMA, 70, 720, 60, "MINES"),
    // Sadařství ve Ztichlém sadu (docs/adr/0119) – na stromech je vidět, jak ovoce roste
    APPLE_TREE(10, "sad_jablon", Skill.ORCHARD, "Jabloň", Resource.FRUIT_APPLE, 10, 180, 10, "QUIET_ORCHARD"),
    PEAR_TREE(11, "sad_hrusen", Skill.ORCHARD, "Hrušeň", Resource.FRUIT_PEAR, 30, 360, 25, "QUIET_ORCHARD"),
    ORANGE_TREE(12, "sad_pomerancovnik", Skill.ORCHARD, "Pomerančovník", Resource.FRUIT_ORANGE, 70, 720, 60, "QUIET_ORCHARD"),
    BANANA_TREE(13, "sad_bananovnik", Skill.ORCHARD, "Banánovník", Resource.FRUIT_BANANA, 120, 1080, 110, "QUIET_ORCHARD"),
    // Rybaření v řece Ozvěnového kaňonu (docs/adr/0120) – [resource] je nejčastější ryba, úlovky podle [catchTable]
    SHALLOWS(14, "ryby_melcina", Skill.FISHING, "Mělčina", Resource.FISH_PERCH, 10, 240, 12, "ECHO_CANYON"),
    // každé rybářské místo je v jiné lokaci: kaňon → Ozvěna → Mlžné jezero (docs/adr/0120, 0122)
    PARK_POND(15, "ryby_rybnik", Skill.FISHING, "Rybník v parku", Resource.FISH_PERCH, 40, 480, 30, "OZVENA"),
    LAKE_PIER(16, "ryby_molo", Skill.FISHING, "Molo", Resource.FISH_GRAYLING, 90, 840, 70, "MISTY_LAKE"),
    // Archeologie v Písečné hrobce (docs/adr/0123) – naleziště; každý kus = TIK, na kterém se hází na nález
    DIG_RIBS(17, "dig_1", Skill.ARCHAEOLOGY, "U Žeber", Resource.DIG_SHARD, 10, 240, 12, "SAND_TOMB"),
    DIG_DUNE(18, "dig_2", Skill.ARCHAEOLOGY, "Závětří duny", Resource.DIG_SHARD, 20, 300, 18, "SAND_TOMB"),
    DIG_STELE(19, "dig_3", Skill.ARCHAEOLOGY, "U povalené stély", Resource.DIG_SHARD, 35, 360, 26, "SAND_TOMB"),
    DIG_STEPS(20, "dig_4", Skill.ARCHAEOLOGY, "Chrámové schody", Resource.DIG_SHARD, 50, 420, 36, "SAND_TOMB"),
    DIG_OSSUARY(21, "dig_5", Skill.ARCHAEOLOGY, "Kostnice", Resource.DIG_BONE, 70, 480, 48, "SAND_TOMB"),
    DIG_RAVINE(22, "dig_6", Skill.ARCHAEOLOGY, "Prašná rokle", Resource.DIG_SHARD, 90, 560, 62, "SAND_TOMB"),
    DIG_CHAMBER(23, "dig_7", Skill.ARCHAEOLOGY, "Zapečetěná komora", Resource.DIG_SHARD, 120, 660, 80, "SAND_TOMB"),
    DIG_HEART(24, "dig_8", Skill.ARCHAEOLOGY, "Srdce hrobky", Resource.DIG_AMBER, 160, 780, 105, "SAND_TOMB"),
    // Bylinkářství v Bludné bažině (docs/adr/0144) – trsy bylin, hlouběji v bažině vzácnější; úlovky podle [catchTable]
    PEAT_BOG(25, "byl_raseliniste", Skill.HERBALISM, "Rašeliniště", Resource.HERB_PEATMOSS, 10, 240, 12, "SWAMP"),
    MARIGOLD_BANK(26, "byl_blatouchy", Skill.HERBALISM, "Blatouchy u tůně", Resource.HERB_MARIGOLD, 35, 420, 30, "SWAMP"),
    GLOWCAP_RING(27, "byl_svitivky", Skill.HERBALISM, "Svítivky u věže", Resource.HERB_GLOWCAP, 70, 660, 55, "SWAMP"),
    WISP_GLADE(28, "byl_bludicky", Skill.HERBALISM, "Bludičkový palouk", Resource.HERB_WISPBLOOM, 120, 960, 95, "SWAMP"),
    // Rudná štola za jeskyňkou v Ozvěnovém kaňonu (docs/adr/0146): navazuje na zlato z regionu 1
    COBALT(29, "zila_kobalt", Skill.MINING, "Kobaltová žíla", Resource.ORE_COBALT, 110, 900, 85, "ORE_SHAFT"),
    OBSIDIAN(30, "zila_obsidian", Skill.MINING, "Obsidiánová žíla", Resource.ORE_OBSIDIAN, 170, 1080, 120, "ORE_SHAFT"),
    STAR(31, "zila_hvezdna", Skill.MINING, "Hvězdná žíla", Resource.ORE_STAR, 250, 1260, 160, "ORE_SHAFT"),
    // Kácení a hmyz v regionu 2 (docs/adr/0146): ve stávajících lokacích, navazují na javor a magmové mušky
    ASH_TREE(32, "strom_jasan", Skill.LOGGING, "Popelavý jasan", Resource.LOG_ASH, 110, 900, 85, "ASH_PLAIN"),
    CYPRESS(33, "strom_cypris", Skill.LOGGING, "Bahenní cypřiš", Resource.LOG_CYPRESS, 170, 1080, 120, "SWAMP"),
    DRAGON_TREE(34, "strom_dracinec", Skill.LOGGING, "Dračinec", Resource.LOG_DRAGON, 250, 1260, 160, "ECHO_CANYON"),
    MOTHS(35, "hmyz_mury", Skill.BUG_CATCHING, "Můry u lampy", Resource.BUG_MOTH, 110, 900, 85, "ASH_PLAIN"),
    DRAGONFLIES(36, "hmyz_vazky", Skill.BUG_CATCHING, "Vážky nad jezerem", Resource.BUG_DRAGONFLY, 170, 1080, 120, "MISTY_LAKE"),
    SCARABS(37, "hmyz_skarabeove", Skill.BUG_CATCHING, "Hvězdní skarabeové", Resource.BUG_SCARAB, 250, 1260, 160, "SAND_TOMB"),
    // Kořenářství v Hlubině (docs/adr/0147): čím hlouběji ke kmeni, tím vzácnější kořen; úlovky podle [catchTable]
    HAIR_ROOTS(38, "kor_vlasky", Skill.ROOTCRAFT, "Kořínky v betonu", Resource.ROOT_HAIR, 10, 270, 14, "ROOT_CAMP"),
    TUBER_BED(39, "kor_hlizy", Skill.ROOTCRAFT, "Hlízy u zábradlí", Resource.ROOT_GLOWTUBER, 40, 480, 34, "ROOT_WATCH"),
    SLEEPER_ROOT(40, "kor_spici", Skill.ROOTCRAFT, "Bok Kořenového mostu", Resource.ROOT_SLEEPER, 80, 720, 62, "ROOT_BRIDGE"),
    HEART_SHOOT(41, "kor_vyhonek", Skill.ROOTCRAFT, "Výhonek v lávce", Resource.ROOT_HEARTSHOOT, 140, 1020, 110, "ROOT_TRUNK"),
    // Těžba, Kácení a hmyz v Hlubině (docs/adr/0149): navazují na region 2, plný výkon až s Hlubinnými nástroji
    SILENT_VEIN(42, "zila_ticha", Skill.MINING, "Tichá žíla", Resource.ORE_SILENT, 300, 1440, 200, "ROOT_QUARRY"),
    LUMENITE_VEIN(43, "zila_lumenit", Skill.MINING, "Lumenitová žíla", Resource.ORE_LUMENITE, 380, 1620, 240, "ROOT_QUARRY"),
    SAP_VEIN(44, "zila_miza", Skill.MINING, "Mízová žíla", Resource.ORE_SAPCRYSTAL, 460, 1800, 285, "ROOT_QUARRY"),
    PALE_BIRCH(45, "strom_bleda_briza", Skill.LOGGING, "Bledá bříza", Resource.LOG_PALEBIRCH, 300, 1440, 200, "ROOT_SLOPECAMP"),
    FOG_FIR(46, "strom_mlzna_jedle", Skill.LOGGING, "Mlžná jedle", Resource.LOG_FOGFIR, 380, 1620, 240, "ROOT_SIGNAL"),
    CROWN_BRANCH(47, "strom_vetev_koruny", Skill.LOGGING, "Větev koruny", Resource.LOG_CROWN, 460, 1800, 285, "ROOT_FOREST"),
    CRICKETS(48, "hmyz_cvrcci", Skill.BUG_CATCHING, "Betonoví cvrčci", Resource.BUG_CRICKET, 300, 1440, 200, "ROOT_CAMP"),
    GLOWFLIES(49, "hmyz_svetlusky", Skill.BUG_CATCHING, "Mlžné světlušky", Resource.BUG_GLOWFLY, 380, 1620, 240, "ROOT_FOREST"),
    BLIND_BEETLES(50, "hmyz_slepi_brouci", Skill.BUG_CATCHING, "Slepí brouci", Resource.BUG_BLINDBEETLE, 460, 1800, 285, "ROOT_TEMPLE"),
    // Rybaření v Hlubině (docs/adr/0151): tůň v Lese pod korunou a jezero na Prahu
    INK_POOL(51, "ryby_tun", Skill.FISHING, "Inkoustová tůň", Resource.FISH_INKFISH, 300, 1440, 200, "ROOT_FOREST"),
    STATUE_SHALLOWS(52, "ryby_u_soch", Skill.FISHING, "Mělčina u soch", Resource.FISH_LUMENFIN, 380, 1620, 240, "ROOT_THRESHOLD"),
    THRONE_LIGHT(53, "ryby_pod_trunem", Skill.FISHING, "Světlo pod trůnem", Resource.FISH_CROWNEEL, 460, 1800, 285, "ROOT_THRESHOLD"),
    // Sadařství v Hlubině (docs/adr/0152): stromy kreslí aplikace (Gather3Art.orchardTree), ovoce na nich OrchardFruitView
    MIST_PLUM_TREE(54, "sad_svestka", Skill.ORCHARD, "Mlžný švestkovník", Resource.FRUIT_MISTPLUM, 300, 1440, 200, "ROOT_SLOPECAMP"),
    ROOT_PEAR_TREE(55, "sad_vyhon", Skill.ORCHARD, "Výhon Spící", Resource.FRUIT_ROOTPEAR, 380, 1620, 240, "ROOT_BRIDGE"),
    LANTERN_TREE(56, "sad_lucernovnik", Skill.ORCHARD, "Lucernovník", Resource.FRUIT_LANTERN, 460, 1800, 285, "ROOT_FOREST"),
    // Prales Prastarého (docs/adr/0153): naleziště za portálem v hrobce, navazují na Srdce hrobky
    DIG_RIVERBANK(57, "dig_9", Skill.ARCHAEOLOGY, "Břeh řeky", Resource.DIG_CLAY, 300, 960, 140, "ANCIENT_JUNGLE"),
    DIG_OFFERING(58, "dig_10", Skill.ARCHAEOLOGY, "Obětní jáma u chrámu", Resource.DIG_SEAL, 380, 1080, 170, "ANCIENT_JUNGLE"),
    DIG_FLANK(59, "dig_11", Skill.ARCHAEOLOGY, "Pod bokem Prastarého", Resource.DIG_STARGLASS, 460, 1200, 205, "ANCIENT_JUNGLE");

    /**
     * Co se tu dá ulovit a s jakou šancí v procentech (součet 100). Rybářská místa mají tři ryby (docs/adr/0120),
     * ostatní jen [resource].
     */
    val catchTable: List<Pair<Resource, Int>> get() = when (this) {
        SHALLOWS -> listOf(Resource.FISH_PERCH to 80, Resource.FISH_TROUT to 15, Resource.FISH_GRAYLING to 5)
        PARK_POND -> listOf(Resource.FISH_PERCH to 55, Resource.FISH_TROUT to 35, Resource.FISH_GRAYLING to 10)
        LAKE_PIER -> listOf(Resource.FISH_PERCH to 30, Resource.FISH_TROUT to 30, Resource.FISH_GRAYLING to 40)
        STATUE_SHALLOWS -> listOf(Resource.FISH_LUMENFIN to 80, Resource.FISH_INKFISH to 20)
        THRONE_LIGHT -> listOf(Resource.FISH_CROWNEEL to 75, Resource.FISH_LUMENFIN to 25)
        // naleziště (docs/adr/0123): hlouběji v hrobce víc kostí, obratlů a jantaru
        DIG_RIBS -> listOf(Resource.DIG_SHARD to 75, Resource.DIG_BONE to 20, Resource.DIG_COIN to 5)
        DIG_DUNE -> listOf(Resource.DIG_SHARD to 68, Resource.DIG_BONE to 24, Resource.DIG_AMBER to 3, Resource.DIG_COIN to 5)
        DIG_STELE -> listOf(Resource.DIG_SHARD to 62, Resource.DIG_BONE to 24, Resource.DIG_VERTEBRA to 4, Resource.DIG_AMBER to 3, Resource.DIG_COIN to 7)
        DIG_STEPS -> listOf(Resource.DIG_SHARD to 58, Resource.DIG_BONE to 25, Resource.DIG_VERTEBRA to 6, Resource.DIG_AMBER to 4, Resource.DIG_COIN to 7)
        DIG_OSSUARY -> listOf(Resource.DIG_SHARD to 40, Resource.DIG_BONE to 40, Resource.DIG_VERTEBRA to 12, Resource.DIG_AMBER to 3, Resource.DIG_COIN to 5)
        DIG_RAVINE -> listOf(Resource.DIG_SHARD to 50, Resource.DIG_BONE to 28, Resource.DIG_VERTEBRA to 10, Resource.DIG_AMBER to 6, Resource.DIG_COIN to 6)
        DIG_CHAMBER -> listOf(Resource.DIG_SHARD to 46, Resource.DIG_BONE to 26, Resource.DIG_VERTEBRA to 12, Resource.DIG_AMBER to 8, Resource.DIG_COIN to 8)
        DIG_HEART -> listOf(Resource.DIG_SHARD to 40, Resource.DIG_BONE to 26, Resource.DIG_VERTEBRA to 14, Resource.DIG_AMBER to 12, Resource.DIG_COIN to 8)
        // Prales (docs/adr/0153): čerstvá hlína tabulek, pečetě z obětí a sklo z jeho dechu
        DIG_RIVERBANK -> listOf(Resource.DIG_CLAY to 60, Resource.DIG_SHARD to 20, Resource.DIG_BONE to 12, Resource.DIG_AMBER to 5, Resource.DIG_COIN to 3)
        DIG_OFFERING -> listOf(Resource.DIG_SEAL to 50, Resource.DIG_CLAY to 20, Resource.DIG_COIN to 12, Resource.DIG_AMBER to 10, Resource.DIG_SHARD to 8)
        DIG_FLANK -> listOf(Resource.DIG_STARGLASS to 45, Resource.DIG_SEAL to 15, Resource.DIG_VERTEBRA to 15, Resource.DIG_AMBER to 15, Resource.DIG_CLAY to 10)
        // trsy v bažině (docs/adr/0144): každé místo má i trochu sousedních bylin
        PEAT_BOG -> listOf(Resource.HERB_PEATMOSS to 85, Resource.HERB_MARIGOLD to 15)
        MARIGOLD_BANK -> listOf(Resource.HERB_PEATMOSS to 30, Resource.HERB_MARIGOLD to 60, Resource.HERB_GLOWCAP to 10)
        GLOWCAP_RING -> listOf(Resource.HERB_MARIGOLD to 25, Resource.HERB_GLOWCAP to 60, Resource.HERB_WISPBLOOM to 15)
        WISP_GLADE -> listOf(Resource.HERB_PEATMOSS to 10, Resource.HERB_GLOWCAP to 40, Resource.HERB_WISPBLOOM to 50)
        // kořeny v Hlubině (docs/adr/0147): Srdeční výhonek jen u kmene a výjimečně na mostě
        HAIR_ROOTS -> listOf(Resource.ROOT_HAIR to 85, Resource.ROOT_GLOWTUBER to 15)
        TUBER_BED -> listOf(Resource.ROOT_HAIR to 30, Resource.ROOT_GLOWTUBER to 60, Resource.ROOT_SLEEPER to 10)
        SLEEPER_ROOT -> listOf(Resource.ROOT_GLOWTUBER to 30, Resource.ROOT_SLEEPER to 62, Resource.ROOT_HEARTSHOOT to 8)
        HEART_SHOOT -> listOf(Resource.ROOT_HAIR to 10, Resource.ROOT_SLEEPER to 40, Resource.ROOT_HEARTSHOOT to 50)
        else -> listOf(resource to 100)
    }

    /** Nástroj, bez kterého to nejde. */
    val toolSlot: GearSlot get() = when (skill) {
        Skill.MINING -> GearSlot.PICKAXE
        Skill.BUG_CATCHING -> GearSlot.NET
        Skill.ORCHARD -> GearSlot.PICKER
        Skill.FISHING -> GearSlot.ROD
        Skill.ARCHAEOLOGY -> GearSlot.TROWEL
        Skill.HERBALISM -> GearSlot.SICKLE
        Skill.ROOTCRAFT -> GearSlot.SPADE
        else -> GearSlot.AXE
    }
    val verb: String get() = when (skill) { Skill.MINING -> "Těžit"; Skill.BUG_CATCHING -> "Chytat"; Skill.ORCHARD -> "Česat"; Skill.FISHING -> "Rybařit"; Skill.ARCHAEOLOGY -> "Kopat"; Skill.HERBALISM -> "Sbírat"; Skill.ROOTCRAFT -> "Kopat"; else -> "Kácet" }
    /** „Právě tu …“ */
    val doing: String get() = when (skill) { Skill.MINING -> "těžíš"; Skill.BUG_CATCHING -> "chytáš"; Skill.ORCHARD -> "češeš"; Skill.FISHING -> "rybaříš"; Skill.ARCHAEOLOGY -> "kopeš"; Skill.HERBALISM -> "sbíráš byliny"; Skill.ROOTCRAFT -> "vykopáváš kořeny"; else -> "kácíš" }
    val emoji: String get() = when (skill) { Skill.MINING -> "⛏️"; Skill.BUG_CATCHING -> "🪰"; Skill.ORCHARD -> "🍎"; Skill.FISHING -> "🎣"; Skill.ARCHAEOLOGY -> "🦴"; Skill.HERBALISM -> "🌿"; Skill.ROOTCRAFT -> "🌱"; else -> "🪓" }

    /** Kde to na mapě je (pro cedule a deník). */
    val placeLabel: String get() = when (this) {
        DIG_RIVERBANK -> "Prales Prastarého – břeh řeky vlevo od mostu"
        DIG_OFFERING -> "Prales Prastarého – obětní jáma pod chrámovými schody"
        DIG_FLANK -> "Prales Prastarého – v mechu u boku spícího Prastarého"
        ASH_TREE -> "Popelavá pláň – trávník u lampy pod duny"
        MOTHS -> "Popelavá pláň – levá lampa u cesty ke Ztichlému sadu"
        CYPRESS -> "Bludná bažina – vpravo od věže Charmirry"
        DRAGON_TREE -> "Ozvěnový kaňon – skalní římsa vpravo dole"
        DRAGONFLIES -> "Mlžné jezero – břeh u rákosí"
        SCARABS -> "Písečná hrobka – u sloupu vpravo"
        HAIR_ROOTS -> "Stanice 8 – zvednutý beton vlevo od přistávacího kruhu"
        TUBER_BED -> "Pozorovatelna B – terasa u kořene vpravo"
        SLEEPER_ROOT -> "Kořenový most – pravý bok kořene nad kotvou"
        HEART_SHOOT -> "Kmen – mříž lávky vpravo od rány"
        SILENT_VEIN -> "Ražba Řádu – výklenek u důlního vozíku"
        LUMENITE_VEIN -> "Ražba Řádu – svítící výklenek za výztuží"
        SAP_VEIN -> "Ražba Řádu – čelba, kudy prorazil kořen"
        PALE_BIRCH -> "Tábor na svahu – vlevo pod registrací"
        FOG_FIR -> "Signální útes – nad propastí pod lanovkou"
        CROWN_BRANCH -> "Les pod korunou – u cesty k Tichu"
        CRICKETS -> "Stanice 8 – praskliny v betonu vpravo od kruhu"
        GLOWFLIES -> "Les pod korunou – cesta k Lucernám"
        BLIND_BEETLES -> "Chrám Lumenců – u pravého sloupu za lodí"
        INK_POOL -> "Les pod korunou – černá tůň vlevo od cesty"
        STATUE_SHALLOWS -> "Práh – mělčina vlevo od hráze"
        THRONE_LIGHT -> "Práh – tmavá voda u světla pod trůnem, vpravo od ostrova"
        MIST_PLUM_TREE -> "Tábor na svahu – za lávkou přes kořen, pod kuchyní"
        ROOT_PEAR_TREE -> "Kořenový most – na okraji kořene nad cedulí PĚNA"
        LANTERN_TREE -> "Les pod korunou – u Luceren"
        else -> biomeLabel
    }
    private val biomeLabel: String get() = when (biome) {
        "MOUNTAINS" -> "Hory"
        "MEADOW" -> "Louka"
        "CAVE_MAZE" -> "Starý důl (levá jeskyně v horách)"
        "CAVE_OPEN" -> "Mechová jeskyně (pravá jeskyně v horách)"
        "FOREST" -> "Hvozd nad loukou"
        "MINES" -> "Doly (za Starým dolem v horách)"
        "QUIET_ORCHARD" -> "Ztichlý sad (vlevo od Popelavé pláně)"
        "ECHO_CANYON" -> "Ozvěnový kaňon – mělčina pod visutým mostem"
        "OZVENA" -> "Ozvěna – rybník v parku vlevo dole, lávka od uličky"
        "MISTY_LAKE" -> "Mlžné jezero – konec mola (schody od výtahu v Ozvěně)"
        "SAND_TOMB" -> "Písečná hrobka (štěrbinou ve skále u kostí v Ozvěnovém kaňonu)"
        "ANCIENT_JUNGLE" -> "Prales Prastarého (vírem písku nad lebkou v Písečné hrobce, od Archeologie lv 60)"
        "SWAMP" -> "Bludná bažina (Merrinovou loďkou z Mlžného jezera)"
        "ORE_SHAFT" -> "Rudná štola (jeskyňkou v pravé stěně Ozvěnového kaňonu)"
        "ROOT_QUARRY" -> "Ražba Řádu (dveřmi Pozorovatelny B)"
        else -> biome
    }

    companion object {
        fun fromNode(node: String) = entries.firstOrNull { it.node == node }
        fun fromCode(code: Int) = entries.firstOrNull { it.code == code }
        /** Místa Těžby, Kácení a hmyzu z regionu 2 (docs/adr/0146) – klepnutí otevře tabuli. */
        val REGION2_NODES: Set<String> by lazy { entries.filter { it.code in 29..37 }.map { it.node }.toSet() }
        /** Kořenářství v Hlubině (docs/adr/0147) – klepnutí na záhon kořenů otevře tabuli. */
        val ROOT_NODES: Set<String> by lazy { entries.filter { it.skill == Skill.ROOTCRAFT }.map { it.node }.toSet() }
        /** Těžba, Kácení, hmyz (docs/adr/0149), Rybaření (0151) a Sadařství (0152) v Hlubině. */
        val REGION3_NODES: Set<String> by lazy { entries.filter { it.code in 42..56 }.map { it.node }.toSet() }
    }
}

object Gathering {

    /** Stejná epocha jako záhony – čas se vejde do Int. */
    const val EPOCH = Garden.EPOCH

    /** Efektivita = (síla nástroje + 2 za každý level nad první) × (1 + bonus ze stromu). */
    fun efficiency(toolPower: Int, level: Int, treeBonus: Double, gearFlat: Int = 0): Int =
        if (toolPower <= 0) 0 else floor((toolPower + 2 * (level - 1)) * (1 + treeBonus)).toInt() + gearFlat

    /**
     * Sekundy na jeden kus: základ × potřebná / tvoje efektivita, nejvýš 10× rychleji.
     * Pod potřebnou efektivitou null (nejde).
     */
    fun secondsPerUnit(spot: GatherSpot, eff: Int): Long? {
        if (eff < spot.required) return null
        return max(spot.baseSeconds / 10, (spot.baseSeconds.toDouble() * spot.required / eff).roundToLong())
    }

    /** Probíhající činnost: kde a od kdy se ještě nevybralo (sekundy od epochy Unixu). */
    data class Activity(val spot: GatherSpot, val since: Long)

    /** user_items „gather_spot“ = kód místa, „gather_since“ = sekundy od [EPOCH]. */
    const val SPOT_ITEM = "gather_spot"
    const val SINCE_ITEM = "gather_since"

    fun decode(spotCode: Int, sinceQ: Int): Activity? {
        val spot = GatherSpot.fromCode(spotCode) ?: return null
        return Activity(spot, EPOCH + sinceQ)
    }
    fun encodeSince(epochSec: Long): Int = (epochSec - EPOCH).coerceAtLeast(0).toInt()

    data class Claim(
        val units: Int,
        /** Kusů celkem včetně dvojitých (multiore / multilog). */
        val amount: Int,
        /** Nový začátek počítání – zbytek rozpracovaného kusu se nezahodí. */
        val newSince: Long,
        /** Kolik sekund se započítalo (po omezení AFK). */
        val countedSeconds: Long,
        /** Uplynulo víc než strop AFK. */
        val capped: Boolean
    )

    /**
     * Vybere hotové kusy od [Activity.since] do [now]. AFK se počítá nejvýš [capHours];
     * co je nad strop, propadne. Každý kus má šanci [multi] na dvojnásobek.
     */
    fun claim(a: Activity, now: Long, secPerUnit: Long, multi: Double, capHours: Int, rng: Random = Random.Default): Claim {
        val elapsed = (now - a.since).coerceAtLeast(0)
        val cap = capHours * 3600L
        val capped = elapsed > cap
        val counted = minOf(elapsed, cap)
        val units = (counted / secPerUnit.coerceAtLeast(1)).toInt()
        val amount = (0 until units).sumOf { SkillMath.rollDouble(multi, rng) }
        // Zbytek rozpracovaného kusu zůstane; po stropu se počítá od teď
        val newSince = if (capped) now - (counted % secPerUnit) else a.since + units * secPerUnit
        return Claim(units, amount, newSince, counted, capped)
    }

    /** Kusy navíc ze schopnosti legendárního nástroje za [units] odpracovaných kusů (0 bez schopnosti). */
    fun abilityExtra(ab: Ability?, units: Int, rng: Random = Random.Default): Int =
        if (ab == null || ab.extra <= 0 || ab.chance <= 0.0) 0
        else (0 until units).count { rng.nextDouble() < ab.chance } * ab.extra

    /** Nejvzácnější druh z tabulky úlovků (nejnižší šance) – pro Zlatý úlovek. */
    fun rarest(table: List<Pair<Resource, Int>>): Resource? = table.minByOrNull { it.second }?.first

    /** Rozdělí [amount] kusů podle tabulky úlovků (šance v %) – rybářská místa (docs/adr/0120). */
    fun split(table: List<Pair<Resource, Int>>, amount: Int, rng: Random = Random.Default): Map<Resource, Int> {
        if (table.size == 1) return if (amount > 0) mapOf(table[0].first to amount) else emptyMap()
        val total = table.sumOf { it.second }.coerceAtLeast(1)
        val out = LinkedHashMap<Resource, Int>()
        repeat(amount) {
            var r = rng.nextInt(total)
            val pick = table.first { (_, w) -> (r < w).also { r -= w } }.first
            out[pick] = (out[pick] ?: 0) + 1
        }
        return out
    }

    /** „3× Kaňonový okoun, 1× Ozvěnový pstruh“. */
    fun gotText(got: Map<Resource, Int>): String = got.entries.joinToString(", ") { (r, n) -> "${n}× ${r.label}" }

    /** Postup rozpracovaného kusu 0–1 a sekundy do dalšího. */
    fun partial(a: Activity, now: Long, secPerUnit: Long): Pair<Float, Long> {
        val into = ((now - a.since).coerceAtLeast(0)) % secPerUnit.coerceAtLeast(1)
        return (into.toFloat() / secPerUnit) to (secPerUnit - into)
    }

    /** user_items: celkem odpracované sekundy v dovednosti (docs/adr/0050). */
    fun workedId(skill: Skill) = "stat_worked_${skill.id}"

    /** Sekundy probíhající činnosti, které se ještě nevybraly (nejvýš strop AFK). */
    fun pendingSeconds(a: Activity, now: Long, capHours: Int): Long =
        minOf((now - a.since).coerceAtLeast(0), capHours * 3600L)

    /** Hotové, ještě nevybrané kusy (bez hodu na dvojnásobek, jen pro zobrazení). */
    fun pending(a: Activity, now: Long, secPerUnit: Long, capHours: Int): Int =
        (minOf((now - a.since).coerceAtLeast(0), capHours * 3600L) / secPerUnit.coerceAtLeast(1)).toInt()

    /** „38 min“, „2 h 5 min“. */
    fun awayText(sec: Long): String {
        val h = sec / 3600; val m = (sec % 3600) / 60
        return when {
            h > 0 && m > 0 -> "$h h $m min"
            h > 0 -> "$h h"
            m > 0 -> "$m min"
            else -> "${sec.coerceAtLeast(0)} s"
        }
    }
}

/**
 * Sady brnění (docs/adr/0053). Kdo má nasazené všechny čtyři kusy sady, dostane navíc bonus sady.
 * Dobrodruhův set bonus sady nemá.
 */
enum class GearSet(
    val label: String,
    val pieces: List<Gear>,
    val xp: Map<Skill, Double> = emptyMap(),
    val multi: Map<Skill, Double> = emptyMap(),
    val afkHours: Map<Skill, Int> = emptyMap()
) {
    ADVENTURER("Dobrodruhův set", listOf(Gear.ADV_CAP, Gear.ADV_TUNIC, Gear.ADV_PANTS, Gear.ADV_SLIPPERS)),
    SPARK("Jiskřivý set", listOf(Gear.SPARK_HELM, Gear.SPARK_CUIRASS, Gear.SPARK_GREAVES, Gear.SPARK_BOOTS),
        afkHours = mapOf(Skill.MINING to 1, Skill.LOGGING to 1, Skill.BUG_CATCHING to 1)),
    PRISM("Duhový set", listOf(Gear.PRISM_HELM, Gear.PRISM_CUIRASS, Gear.PRISM_GREAVES, Gear.MAGMA_BOOTS),
        xp = mapOf(Skill.MINING to 0.10, Skill.LOGGING to 0.10, Skill.BUG_CATCHING to 0.10),
        multi = mapOf(Skill.MINING to 0.05, Skill.LOGGING to 0.05, Skill.BUG_CATCHING to 0.05)),
    ORCHARD("Sadařův set", listOf(Gear.ORCHARD_HAT, Gear.ORCHARD_APRON, Gear.ORCHARD_PANTS, Gear.ORCHARD_BOOTS),
        xp = mapOf(Skill.ORCHARD to 0.10), multi = mapOf(Skill.ORCHARD to 0.05), afkHours = mapOf(Skill.ORCHARD to 2)),
    FISHER("Rybářský set", listOf(Gear.FISHER_HAT, Gear.FISHER_VEST, Gear.FISHER_WADERS, Gear.FISHER_BOOTS),
        xp = mapOf(Skill.FISHING to 0.10), multi = mapOf(Skill.FISHING to 0.05), afkHours = mapOf(Skill.FISHING to 2)),
    ARCHAEOLOGIST("Archeologův set", listOf(Gear.ARCH_HAT, Gear.ARCH_SHIRT, Gear.ARCH_PANTS, Gear.ARCH_BOOTS),
        xp = mapOf(Skill.ARCHAEOLOGY to 0.10), multi = mapOf(Skill.ARCHAEOLOGY to 0.05), afkHours = mapOf(Skill.ARCHAEOLOGY to 2)),
    HERBALIST("Bylinkářův set", listOf(Gear.HERB_HAT, Gear.HERB_COAT, Gear.HERB_PANTS, Gear.HERB_BOOTS),
        xp = mapOf(Skill.HERBALISM to 0.10), multi = mapOf(Skill.HERBALISM to 0.05), afkHours = mapOf(Skill.HERBALISM to 2)),
    MINER("Horníkův set", listOf(Gear.MINER_HAT, Gear.MINER_CHEST, Gear.MINER_LEGS, Gear.MINER_BOOTS),
        xp = mapOf(Skill.MINING to 0.10), multi = mapOf(Skill.MINING to 0.05), afkHours = mapOf(Skill.MINING to 2)),
    LUMBERJACK("Dřevorubcův set", listOf(Gear.LUMBER_HAT, Gear.LUMBER_CHEST, Gear.LUMBER_LEGS, Gear.LUMBER_BOOTS),
        xp = mapOf(Skill.LOGGING to 0.10), multi = mapOf(Skill.LOGGING to 0.05), afkHours = mapOf(Skill.LOGGING to 2)),
    BUG_HUNTER("Set lovce hmyzu", listOf(Gear.BUG_HAT, Gear.BUG_CHEST, Gear.BUG_LEGS, Gear.BUG_BOOTS),
        xp = mapOf(Skill.BUG_CATCHING to 0.10), multi = mapOf(Skill.BUG_CATCHING to 0.05), afkHours = mapOf(Skill.BUG_CATCHING to 2)),
    ROOTCRAFTER("Kořenářův set", listOf(Gear.ROOT_HOOD, Gear.ROOT_APRON, Gear.ROOT_PANTS, Gear.ROOT_BOOTS),
        xp = mapOf(Skill.ROOTCRAFT to 0.10), multi = mapOf(Skill.ROOTCRAFT to 0.05), afkHours = mapOf(Skill.ROOTCRAFT to 2)),
    // Sady Hlubiny (docs/adr/0150): silnější než sady regionu 2
    DEEP_MINER("Razičův set", listOf(Gear.DMINER_HAT, Gear.DMINER_COAT, Gear.DMINER_PANTS, Gear.DMINER_BOOTS),
        xp = mapOf(Skill.MINING to 0.15), multi = mapOf(Skill.MINING to 0.08), afkHours = mapOf(Skill.MINING to 3)),
    FOG_LOGGER("Set mlžného dřevaře", listOf(Gear.FOGLOG_HAT, Gear.FOGLOG_COAT, Gear.FOGLOG_PANTS, Gear.FOGLOG_BOOTS),
        xp = mapOf(Skill.LOGGING to 0.15), multi = mapOf(Skill.LOGGING to 0.08), afkHours = mapOf(Skill.LOGGING to 3)),
    GLOWBUG("Set světluškáře", listOf(Gear.GLOWBUG_HAT, Gear.GLOWBUG_COAT, Gear.GLOWBUG_PANTS, Gear.GLOWBUG_BOOTS),
        xp = mapOf(Skill.BUG_CATCHING to 0.15), multi = mapOf(Skill.BUG_CATCHING to 0.08), afkHours = mapOf(Skill.BUG_CATCHING to 3)),
    DEEP_FISHER("Set tichého rybáře", listOf(Gear.DFISH_HAT, Gear.DFISH_COAT, Gear.DFISH_PANTS, Gear.DFISH_BOOTS),
        xp = mapOf(Skill.FISHING to 0.15), multi = mapOf(Skill.FISHING to 0.08), afkHours = mapOf(Skill.FISHING to 3)),
    DEEP_ORCHARD("Set nočního sadaře", listOf(Gear.DORCH_HAT, Gear.DORCH_APRON, Gear.DORCH_PANTS, Gear.DORCH_BOOTS),
        xp = mapOf(Skill.ORCHARD to 0.15), multi = mapOf(Skill.ORCHARD to 0.08), afkHours = mapOf(Skill.ORCHARD to 3)),
    // Prales Prastarého (docs/adr/0153): archeologický set o stupeň silnější než Archeologův
    TIME_WANDERER("Set poutníka časem", listOf(Gear.TIME_HAT, Gear.TIME_CLOAK, Gear.TIME_PANTS, Gear.TIME_SANDALS),
        xp = mapOf(Skill.ARCHAEOLOGY to 0.15), multi = mapOf(Skill.ARCHAEOLOGY to 0.08), afkHours = mapOf(Skill.ARCHAEOLOGY to 3));

    val hasBonus: Boolean get() = xp.isNotEmpty() || multi.isNotEmpty() || afkHours.isNotEmpty()

    /** Bonus sady jednou větou (do dílny). */
    val bonusText: String get() = buildList {
        xp.values.firstOrNull()?.let { add("+${Math.round(it * 100)} % XP za " + when {
            Skill.ORCHARD in xp -> "sadařství"
            Skill.FISHING in xp -> "rybaření"
            Skill.ARCHAEOLOGY in xp -> "archeologii"
            Skill.HERBALISM in xp -> "bylinkářství"
            Skill.ROOTCRAFT in xp -> "kořenářství"
            xp.size == 1 && Skill.MINING in xp -> "těžbu"
            xp.size == 1 && Skill.LOGGING in xp -> "kácení"
            xp.size == 1 && Skill.BUG_CATCHING in xp -> "chytání hmyzu"
            else -> "těžbu, kácení i chytání hmyzu"
        }) }
        multi.values.firstOrNull()?.let { add("+${Math.round(it * 100)} % dvojitý kus") }
        afkHours.values.firstOrNull()?.let { add("všechno běží o $it h déle bez tebe") }
    }.joinToString(", ")

    companion object {
        fun of(g: Gear): GearSet? = entries.firstOrNull { g in it.pieces }
        /** Sady, které má hráč nasazené celé. */
        fun complete(gear: Set<Gear>): List<GearSet> = entries.filter { gear.containsAll(it.pieces) }
    }
}

/** Recepty na vybavení u pracovního stolu (docs/adr/0039). */
object GearCrafting {
    val SET = GearSet.ADVENTURER.pieces
    val SPARK_SET = GearSet.SPARK.pieces
    val PRISM_SET = GearSet.PRISM.pieces
    val ORCHARD_SET = GearSet.ORCHARD.pieces
    val FISHER_SET = GearSet.FISHER.pieces
    val ARCH_SET = GearSet.ARCHAEOLOGIST.pieces
    val HERB_SET = GearSet.HERBALIST.pieces
    val MINER_SET = GearSet.MINER.pieces
    val LUMBER_SET = GearSet.LUMBERJACK.pieces
    val BUG_SET = GearSet.BUG_HUNTER.pieces
    val ROOT_SET = GearSet.ROOTCRAFTER.pieces
    val DEEP_MINER_SET = GearSet.DEEP_MINER.pieces
    val FOG_LOGGER_SET = GearSet.FOG_LOGGER.pieces
    val GLOWBUG_SET = GearSet.GLOWBUG.pieces
    val DEEP_FISHER_SET = GearSet.DEEP_FISHER.pieces
    val DEEP_ORCHARD_SET = GearSet.DEEP_ORCHARD.pieces
    val TIME_SET = GearSet.TIME_WANDERER.pieces
    val ACCESSORIES = listOf(Gear.GRASS_RING, Gear.FIRE_RING, Gear.ADV_NECKLACE, Gear.FIRE_SOUL)
    val TOOLS = listOf(Gear.COPPER_AXE, Gear.COPPER_PICKAXE, Gear.COPPER_NET, Gear.SILVER_AXE, Gear.SILVER_PICKAXE, Gear.SILVER_NET,
        Gear.GOLD_AXE, Gear.GOLD_PICKAXE, Gear.GOLD_NET, Gear.COPPER_PICKER, Gear.SILVER_PICKER, Gear.GOLD_PICKER,
        Gear.COPPER_ROD, Gear.SILVER_ROD, Gear.GOLD_ROD,
        Gear.COPPER_TROWEL, Gear.SILVER_TROWEL, Gear.GOLD_TROWEL, Gear.COPPER_BRUSH, Gear.SILVER_BRUSH, Gear.GOLD_BRUSH,
        Gear.COPPER_SICKLE, Gear.SILVER_SICKLE, Gear.GOLD_SICKLE, Gear.OBSIDIAN_PICKAXE, Gear.OBSIDIAN_AXE, Gear.COBALT_NET,
        Gear.COPPER_SPADE, Gear.SILVER_SPADE, Gear.GOLD_SPADE,
        Gear.DEEP_PICKAXE, Gear.DEEP_AXE, Gear.DEEP_NET, Gear.DEEP_PICKER, Gear.DEEP_ROD, Gear.DEEP_TROWEL, Gear.DEEP_BRUSH,
        Gear.DEEP_SICKLE, Gear.DEEP_SPADE)

    fun recipe(g: Gear): Map<String, Int>? = when (g) {
        Gear.ADV_CAP -> linkedMapOf(Resource.ENERGY.itemId to 5, Resource.BERRY_BLUE.itemId to 3)
        Gear.ADV_TUNIC -> linkedMapOf(Resource.LOG_OAK.itemId to 15, Resource.BERRY_GREEN.itemId to 10)
        Gear.ADV_PANTS -> linkedMapOf(Resource.ORE_COPPER.itemId to 15, Resource.BERRY_BLACK.itemId to 1)
        Gear.ADV_SLIPPERS -> linkedMapOf(Resource.ORE_SILVER.itemId to 5, Resource.LOG_BIRCH.itemId to 5)
        Gear.GRASS_RING -> linkedMapOf(Resource.LEAF_DRY.itemId to 3, Resource.LEAF_LIVING.itemId to 1, Resource.ENERGY.itemId to 5)
        Gear.FIRE_RING -> linkedMapOf(Resource.EMBER.itemId to 3, Resource.FIRE_STONE.itemId to 1, Resource.ENERGY.itemId to 5)
        Gear.ADV_NECKLACE -> linkedMapOf(Resource.WATER_PEARL.itemId to 3, Resource.SOUL_WISP.itemId to 3, Resource.PIXIE_DUST.itemId to 3)
        Gear.FIRE_SOUL -> linkedMapOf(Resource.BERRY_BLACK.itemId to 3, Resource.MAGMA_ORB.itemId to 2, Resource.ENERGY.itemId to 20)
        // Nástroje: ruda na hlavu, dřevo na topůrko, bobule na olej / svačinu pro kováře.
        // Sekera chce víc dřeva, krumpáč víc rudy; každý stupeň stojí na dřevu a rudě předchozího.
        Gear.COPPER_AXE -> linkedMapOf(Resource.ORE_COPPER.itemId to 12, Resource.LOG_OAK.itemId to 20, Resource.BERRY_GREEN.itemId to 5)
        Gear.COPPER_PICKAXE -> linkedMapOf(Resource.ORE_COPPER.itemId to 20, Resource.LOG_OAK.itemId to 12, Resource.BERRY_GREEN.itemId to 5)
        Gear.SILVER_AXE -> linkedMapOf(Resource.ORE_SILVER.itemId to 15, Resource.LOG_BIRCH.itemId to 25, Resource.ORE_COPPER.itemId to 10, Resource.BERRY_BLUE.itemId to 5)
        Gear.SILVER_PICKAXE -> linkedMapOf(Resource.ORE_SILVER.itemId to 25, Resource.LOG_BIRCH.itemId to 15, Resource.LOG_OAK.itemId to 10, Resource.BERRY_BLUE.itemId to 5)
        Gear.GOLD_AXE -> linkedMapOf(Resource.ORE_GOLD.itemId to 20, Resource.LOG_MAPLE.itemId to 30, Resource.ORE_SILVER.itemId to 10, Resource.BERRY_BLACK.itemId to 3)
        Gear.GOLD_PICKAXE -> linkedMapOf(Resource.ORE_GOLD.itemId to 30, Resource.LOG_MAPLE.itemId to 20, Resource.LOG_BIRCH.itemId to 10, Resource.BERRY_BLACK.itemId to 3)
        // Obsidiánový krumpáč (docs/adr/0146): hlava z obsidiánu, ostří z kobaltu, javorové topůrko a zlato na kování
        Gear.OBSIDIAN_PICKAXE -> linkedMapOf(Resource.ORE_OBSIDIAN.itemId to 25, Resource.ORE_COBALT.itemId to 40, Resource.LOG_MAPLE.itemId to 25,
            Resource.ORE_GOLD.itemId to 20, Resource.BERRY_BLACK.itemId to 4)
        Gear.OBSIDIAN_AXE -> linkedMapOf(Resource.ORE_OBSIDIAN.itemId to 20, Resource.ORE_COBALT.itemId to 25, Resource.LOG_ASH.itemId to 40,
            Resource.LOG_CYPRESS.itemId to 25, Resource.BERRY_BLACK.itemId to 4)
        Gear.COBALT_NET -> linkedMapOf(Resource.ORE_COBALT.itemId to 30, Resource.LOG_CYPRESS.itemId to 25, Resource.BUG_MOTH.itemId to 30,
            Resource.BUG_DRAGONFLY.itemId to 20, Resource.BERRY_BLACK.itemId to 4)
        // Síťky (docs/adr/0049): kovová obruč, dřevěná násada a hmyz na návnadu – vždy ten,
        // který jde chytit síťkou o stupeň horší (měděnou uděláš z jiskřivek ze staré síťky)
        Gear.COPPER_NET -> linkedMapOf(Resource.ORE_COPPER.itemId to 12, Resource.LOG_OAK.itemId to 15, Resource.BUG_SPARK.itemId to 8, Resource.BERRY_GREEN.itemId to 5)
        Gear.SILVER_NET -> linkedMapOf(Resource.ORE_SILVER.itemId to 18, Resource.LOG_BIRCH.itemId to 18, Resource.BUG_CRYSTAL.itemId to 10, Resource.BERRY_BLUE.itemId to 5)
        Gear.GOLD_NET -> linkedMapOf(Resource.ORE_GOLD.itemId to 22, Resource.LOG_MAPLE.itemId to 22, Resource.BUG_MAGMA.itemId to 10, Resource.BERRY_BLACK.itemId to 3)
        // Česáky (docs/adr/0119): kovový koš, dřevěná tyč a ovoce, které jde utrhnout česákem o stupeň horším
        Gear.COPPER_PICKER -> linkedMapOf(Resource.ORE_COPPER.itemId to 12, Resource.LOG_OAK.itemId to 15, Resource.FRUIT_APPLE.itemId to 10, Resource.BERRY_GREEN.itemId to 5)
        Gear.SILVER_PICKER -> linkedMapOf(Resource.ORE_SILVER.itemId to 18, Resource.LOG_BIRCH.itemId to 18, Resource.FRUIT_PEAR.itemId to 12, Resource.BERRY_BLUE.itemId to 5)
        Gear.GOLD_PICKER -> linkedMapOf(Resource.ORE_GOLD.itemId to 22, Resource.LOG_MAPLE.itemId to 22, Resource.FRUIT_ORANGE.itemId to 14, Resource.BERRY_BLACK.itemId to 3)
        // Pruty (docs/adr/0120): kovový naviják, dřevo, ryby z místa o stupeň snazšího, ovoce a bobule na návnadu
        Gear.COPPER_ROD -> linkedMapOf(Resource.ORE_COPPER.itemId to 12, Resource.LOG_OAK.itemId to 15, Resource.FISH_PERCH.itemId to 12, Resource.FRUIT_APPLE.itemId to 6, Resource.BERRY_GREEN.itemId to 4)
        Gear.SILVER_ROD -> linkedMapOf(Resource.ORE_SILVER.itemId to 18, Resource.LOG_BIRCH.itemId to 18, Resource.FISH_TROUT.itemId to 10, Resource.FRUIT_PEAR.itemId to 8, Resource.BERRY_BLUE.itemId to 4)
        Gear.GOLD_ROD -> linkedMapOf(Resource.ORE_GOLD.itemId to 22, Resource.LOG_MAPLE.itemId to 22, Resource.FISH_GRAYLING.itemId to 8, Resource.FRUIT_ORANGE.itemId to 8, Resource.BERRY_BLACK.itemId to 2)
        // Lopatky (docs/adr/0123): kovový list, dřevěná rukojeť, suroviny z naleziště o stupeň snazšího, bobule
        Gear.COPPER_TROWEL -> linkedMapOf(Resource.ORE_COPPER.itemId to 14, Resource.LOG_OAK.itemId to 10, Resource.DIG_SHARD.itemId to 40, Resource.BERRY_GREEN.itemId to 4)
        Gear.SILVER_TROWEL -> linkedMapOf(Resource.ORE_SILVER.itemId to 20, Resource.LOG_BIRCH.itemId to 14, Resource.DIG_BONE.itemId to 30, Resource.FISH_TROUT.itemId to 6, Resource.BERRY_BLUE.itemId to 4)
        Gear.GOLD_TROWEL -> linkedMapOf(Resource.ORE_GOLD.itemId to 24, Resource.LOG_MAPLE.itemId to 18, Resource.DIG_VERTEBRA.itemId to 14, Resource.FRUIT_ORANGE.itemId to 8, Resource.BERRY_BLACK.itemId to 2)
        // Štětce: objímka z kovu, násada, štětiny z materiálů Makromonů a suroviny z hrobky
        Gear.COPPER_BRUSH -> linkedMapOf(Resource.ORE_COPPER.itemId to 8, Resource.LOG_OAK.itemId to 8, Resource.LEAF_DRY.itemId to 4, Resource.DIG_SHARD.itemId to 30, Resource.BERRY_GREEN.itemId to 4)
        Gear.SILVER_BRUSH -> linkedMapOf(Resource.ORE_SILVER.itemId to 12, Resource.LOG_BIRCH.itemId to 10, Resource.SOUL_WISP.itemId to 4, Resource.DIG_BONE.itemId to 24, Resource.BERRY_BLUE.itemId to 4)
        Gear.GOLD_BRUSH -> linkedMapOf(Resource.ORE_GOLD.itemId to 14, Resource.LOG_MAPLE.itemId to 12, Resource.PIXIE_DUST.itemId to 4, Resource.DIG_AMBER.itemId to 10, Resource.BERRY_BLACK.itemId to 2)
        // Srpy (docs/adr/0144): kovová čepel, dřevěná rukojeť a byliny, které jde useknout srpem o stupeň horším
        Gear.COPPER_SICKLE -> linkedMapOf(Resource.ORE_COPPER.itemId to 12, Resource.LOG_OAK.itemId to 12, Resource.HERB_PEATMOSS.itemId to 15, Resource.BERRY_GREEN.itemId to 4)
        Gear.SILVER_SICKLE -> linkedMapOf(Resource.ORE_SILVER.itemId to 18, Resource.LOG_BIRCH.itemId to 16, Resource.HERB_MARIGOLD.itemId to 14, Resource.FISH_TROUT.itemId to 6, Resource.BERRY_BLUE.itemId to 4)
        Gear.GOLD_SICKLE -> linkedMapOf(Resource.ORE_GOLD.itemId to 22, Resource.LOG_MAPLE.itemId to 20, Resource.HERB_GLOWCAP.itemId to 14, Resource.DIG_AMBER.itemId to 6, Resource.BERRY_BLACK.itemId to 2)
        // Rýče (docs/adr/0147): kovový list, dřevěná násada a kořeny, které jde vykopat rýčem o stupeň horším
        Gear.COPPER_SPADE -> linkedMapOf(Resource.ORE_COPPER.itemId to 12, Resource.LOG_OAK.itemId to 14, Resource.ROOT_HAIR.itemId to 15, Resource.BERRY_GREEN.itemId to 4)
        Gear.SILVER_SPADE -> linkedMapOf(Resource.ORE_SILVER.itemId to 18, Resource.LOG_BIRCH.itemId to 16, Resource.ROOT_GLOWTUBER.itemId to 14, Resource.HERB_GLOWCAP.itemId to 6, Resource.BERRY_BLUE.itemId to 4)
        Gear.GOLD_SPADE -> linkedMapOf(Resource.ORE_GOLD.itemId to 22, Resource.LOG_MAPLE.itemId to 20, Resource.ROOT_SLEEPER.itemId to 14, Resource.ORE_COBALT.itemId to 10, Resource.BERRY_BLACK.itemId to 2)
        // Nástroje světa 3 (docs/adr/0148): kořeny z Hlubiny + to nejlepší z regionu 2 + černé bobule
        Gear.DEEP_PICKAXE -> linkedMapOf(Resource.ROOT_SLEEPER.itemId to 30, Resource.ROOT_HEARTSHOOT.itemId to 15, Resource.ORE_STAR.itemId to 30, Resource.ORE_OBSIDIAN.itemId to 30, Resource.BERRY_BLACK.itemId to 4)
        Gear.DEEP_AXE -> linkedMapOf(Resource.ROOT_SLEEPER.itemId to 30, Resource.ROOT_HEARTSHOOT.itemId to 15, Resource.LOG_DRAGON.itemId to 30, Resource.ORE_STAR.itemId to 20, Resource.BERRY_BLACK.itemId to 4)
        Gear.DEEP_NET -> linkedMapOf(Resource.ROOT_HAIR.itemId to 80, Resource.ROOT_SLEEPER.itemId to 20, Resource.ROOT_HEARTSHOOT.itemId to 10, Resource.BUG_SCARAB.itemId to 30, Resource.BERRY_BLACK.itemId to 4)
        Gear.DEEP_PICKER -> linkedMapOf(Resource.ROOT_SLEEPER.itemId to 20, Resource.ROOT_GLOWTUBER.itemId to 30, Resource.FRUIT_ORANGE.itemId to 30, Resource.LOG_ASH.itemId to 20, Resource.BERRY_BLACK.itemId to 3)
        Gear.DEEP_ROD -> linkedMapOf(Resource.ROOT_HAIR.itemId to 60, Resource.ROOT_GLOWTUBER.itemId to 20, Resource.FISH_GRAYLING.itemId to 30, Resource.LOG_CYPRESS.itemId to 25, Resource.BERRY_BLACK.itemId to 3)
        Gear.DEEP_TROWEL -> linkedMapOf(Resource.ROOT_SLEEPER.itemId to 25, Resource.ROOT_HAIR.itemId to 30, Resource.DIG_AMBER.itemId to 15, Resource.ORE_OBSIDIAN.itemId to 20, Resource.BERRY_BLACK.itemId to 3)
        Gear.DEEP_BRUSH -> linkedMapOf(Resource.ROOT_HAIR.itemId to 70, Resource.ROOT_SLEEPER.itemId to 10, Resource.DIG_BONE.itemId to 20, Resource.LOG_ASH.itemId to 15, Resource.BERRY_BLACK.itemId to 3)
        Gear.DEEP_SICKLE -> linkedMapOf(Resource.ROOT_SLEEPER.itemId to 20, Resource.ROOT_HEARTSHOOT.itemId to 8, Resource.HERB_WISPBLOOM.itemId to 20, Resource.ORE_COBALT.itemId to 20, Resource.BERRY_BLACK.itemId to 3)
        Gear.DEEP_SPADE -> linkedMapOf(Resource.ROOT_SLEEPER.itemId to 25, Resource.ROOT_HEARTSHOOT.itemId to 12, Resource.ORE_STAR.itemId to 20, Resource.LOG_DRAGON.itemId to 15, Resource.BERRY_BLACK.itemId to 3)
        // Sady Hlubiny (docs/adr/0150): suroviny z nových míst daného povolání + ostatní Hlubina + kořeny + region 2
        Gear.DMINER_HAT -> linkedMapOf(Resource.ORE_SILENT.itemId to 60, Resource.BUG_CRICKET.itemId to 15, Resource.ROOT_GLOWTUBER.itemId to 10)
        Gear.DMINER_COAT -> linkedMapOf(Resource.ORE_SILENT.itemId to 40, Resource.ORE_LUMENITE.itemId to 30, Resource.LOG_PALEBIRCH.itemId to 20, Resource.ROOT_HAIR.itemId to 40)
        Gear.DMINER_PANTS -> linkedMapOf(Resource.ORE_LUMENITE.itemId to 40, Resource.LOG_FOGFIR.itemId to 20, Resource.ROOT_SLEEPER.itemId to 20)
        Gear.DMINER_BOOTS -> linkedMapOf(Resource.ORE_SAPCRYSTAL.itemId to 25, Resource.ORE_STAR.itemId to 30, Resource.BUG_GLOWFLY.itemId to 15, Resource.ROOT_HEARTSHOOT.itemId to 8)
        Gear.FOGLOG_HAT -> linkedMapOf(Resource.LOG_PALEBIRCH.itemId to 60, Resource.ORE_SILENT.itemId to 15, Resource.ROOT_GLOWTUBER.itemId to 10)
        Gear.FOGLOG_COAT -> linkedMapOf(Resource.LOG_PALEBIRCH.itemId to 40, Resource.LOG_FOGFIR.itemId to 30, Resource.BUG_CRICKET.itemId to 20, Resource.ROOT_HAIR.itemId to 40)
        Gear.FOGLOG_PANTS -> linkedMapOf(Resource.LOG_FOGFIR.itemId to 40, Resource.ORE_LUMENITE.itemId to 20, Resource.ROOT_SLEEPER.itemId to 20)
        Gear.FOGLOG_BOOTS -> linkedMapOf(Resource.LOG_CROWN.itemId to 25, Resource.LOG_DRAGON.itemId to 30, Resource.BUG_GLOWFLY.itemId to 15, Resource.ROOT_HEARTSHOOT.itemId to 8)
        Gear.GLOWBUG_HAT -> linkedMapOf(Resource.BUG_CRICKET.itemId to 60, Resource.LOG_PALEBIRCH.itemId to 15, Resource.ROOT_GLOWTUBER.itemId to 10)
        Gear.GLOWBUG_COAT -> linkedMapOf(Resource.BUG_CRICKET.itemId to 40, Resource.BUG_GLOWFLY.itemId to 30, Resource.ORE_SILENT.itemId to 20, Resource.ROOT_HAIR.itemId to 40)
        Gear.GLOWBUG_PANTS -> linkedMapOf(Resource.BUG_GLOWFLY.itemId to 40, Resource.LOG_FOGFIR.itemId to 20, Resource.ROOT_SLEEPER.itemId to 20)
        Gear.GLOWBUG_BOOTS -> linkedMapOf(Resource.BUG_BLINDBEETLE.itemId to 25, Resource.BUG_SCARAB.itemId to 30, Resource.ORE_LUMENITE.itemId to 15, Resource.ROOT_HEARTSHOOT.itemId to 8)
        // Set tichého rybáře (docs/adr/0151): ryby z Hlubiny + ostatní Hlubina + kořeny + lipan
        Gear.DFISH_HAT -> linkedMapOf(Resource.FISH_INKFISH.itemId to 60, Resource.LOG_PALEBIRCH.itemId to 15, Resource.ROOT_GLOWTUBER.itemId to 10)
        Gear.DFISH_COAT -> linkedMapOf(Resource.FISH_INKFISH.itemId to 40, Resource.FISH_LUMENFIN.itemId to 30, Resource.BUG_CRICKET.itemId to 20, Resource.ROOT_HAIR.itemId to 40)
        Gear.DFISH_PANTS -> linkedMapOf(Resource.FISH_LUMENFIN.itemId to 40, Resource.ORE_SILENT.itemId to 20, Resource.ROOT_SLEEPER.itemId to 20)
        Gear.DFISH_BOOTS -> linkedMapOf(Resource.FISH_CROWNEEL.itemId to 25, Resource.FISH_GRAYLING.itemId to 30, Resource.BUG_GLOWFLY.itemId to 15, Resource.ROOT_HEARTSHOOT.itemId to 8)
        // Set nočního sadaře (docs/adr/0152): ovoce z Hlubiny + ostatní Hlubina + kořeny + banány
        Gear.DORCH_HAT -> linkedMapOf(Resource.FRUIT_MISTPLUM.itemId to 60, Resource.LOG_PALEBIRCH.itemId to 15, Resource.ROOT_GLOWTUBER.itemId to 10)
        Gear.DORCH_APRON -> linkedMapOf(Resource.FRUIT_MISTPLUM.itemId to 40, Resource.FRUIT_ROOTPEAR.itemId to 30, Resource.FISH_INKFISH.itemId to 20, Resource.ROOT_HAIR.itemId to 40)
        Gear.DORCH_PANTS -> linkedMapOf(Resource.FRUIT_ROOTPEAR.itemId to 40, Resource.ORE_SILENT.itemId to 20, Resource.ROOT_SLEEPER.itemId to 20)
        Gear.DORCH_BOOTS -> linkedMapOf(Resource.FRUIT_LANTERN.itemId to 25, Resource.FRUIT_BANANA.itemId to 30, Resource.BUG_GLOWFLY.itemId to 15, Resource.ROOT_HEARTSHOOT.itemId to 8)
        // Set poutníka časem (docs/adr/0153): suroviny z Pralese + hrobka + Hlubina
        Gear.TIME_HAT -> linkedMapOf(Resource.DIG_CLAY.itemId to 60, Resource.DIG_AMBER.itemId to 15, Resource.ROOT_GLOWTUBER.itemId to 10)
        Gear.TIME_CLOAK -> linkedMapOf(Resource.DIG_CLAY.itemId to 40, Resource.DIG_SEAL.itemId to 30, Resource.DIG_BONE.itemId to 40, Resource.ROOT_HAIR.itemId to 40)
        Gear.TIME_PANTS -> linkedMapOf(Resource.DIG_SEAL.itemId to 40, Resource.DIG_VERTEBRA.itemId to 20, Resource.ROOT_SLEEPER.itemId to 20)
        Gear.TIME_SANDALS -> linkedMapOf(Resource.DIG_STARGLASS.itemId to 25, Resource.DIG_AMBER.itemId to 30, Resource.ORE_LUMENITE.itemId to 15, Resource.ROOT_HEARTSHOOT.itemId to 8)
        // Kořenářův set: kořeny z Hlubiny + suroviny z regionu 2 + region 1
        Gear.ROOT_HOOD -> linkedMapOf(Resource.ROOT_HAIR.itemId to 60, Resource.HERB_GLOWCAP.itemId to 15, Resource.LEAF_DRY.itemId to 8)
        Gear.ROOT_APRON -> linkedMapOf(Resource.ROOT_HAIR.itemId to 40, Resource.ROOT_GLOWTUBER.itemId to 30, Resource.LOG_CYPRESS.itemId to 20, Resource.FISH_TROUT.itemId to 20)
        Gear.ROOT_PANTS -> linkedMapOf(Resource.ROOT_SLEEPER.itemId to 30, Resource.LOG_ASH.itemId to 20, Resource.ORE_SILVER.itemId to 30)
        Gear.ROOT_BOOTS -> linkedMapOf(Resource.ROOT_HEARTSHOOT.itemId to 20, Resource.ORE_OBSIDIAN.itemId to 20, Resource.ORE_GOLD.itemId to 30, Resource.FRUIT_BANANA.itemId to 12)
        // Bylinkářův set: byliny z bažiny + ryby, ovoce a nálezy z regionu 2 + region 1
        Gear.HERB_HAT -> linkedMapOf(Resource.HERB_PEATMOSS.itemId to 60, Resource.FRUIT_APPLE.itemId to 20, Resource.LEAF_DRY.itemId to 8)
        Gear.HERB_COAT -> linkedMapOf(Resource.HERB_MARIGOLD.itemId to 40, Resource.HERB_PEATMOSS.itemId to 40, Resource.FISH_PERCH.itemId to 20, Resource.BUG_SPARK.itemId to 20)
        Gear.HERB_PANTS -> linkedMapOf(Resource.HERB_GLOWCAP.itemId to 30, Resource.FISH_TROUT.itemId to 20, Resource.ORE_SILVER.itemId to 30)
        Gear.HERB_BOOTS -> linkedMapOf(Resource.HERB_WISPBLOOM.itemId to 20, Resource.DIG_VERTEBRA.itemId to 12, Resource.ORE_GOLD.itemId to 30, Resource.FRUIT_BANANA.itemId to 12)
        // Sady regionu 2 (docs/adr/0146): suroviny z nových míst daného povolání + ostatní region 2 + region 1
        Gear.MINER_HAT -> linkedMapOf(Resource.ORE_COBALT.itemId to 60, Resource.BUG_MOTH.itemId to 15, Resource.LEAF_DRY.itemId to 8)
        Gear.MINER_CHEST -> linkedMapOf(Resource.ORE_COBALT.itemId to 40, Resource.ORE_OBSIDIAN.itemId to 30, Resource.LOG_ASH.itemId to 20, Resource.FISH_PERCH.itemId to 20)
        Gear.MINER_LEGS -> linkedMapOf(Resource.ORE_OBSIDIAN.itemId to 40, Resource.LOG_CYPRESS.itemId to 20, Resource.FISH_TROUT.itemId to 20)
        Gear.MINER_BOOTS -> linkedMapOf(Resource.ORE_STAR.itemId to 25, Resource.ORE_GOLD.itemId to 30, Resource.BUG_DRAGONFLY.itemId to 15, Resource.FRUIT_BANANA.itemId to 12)
        Gear.LUMBER_HAT -> linkedMapOf(Resource.LOG_ASH.itemId to 60, Resource.FRUIT_APPLE.itemId to 20, Resource.LEAF_DRY.itemId to 8)
        Gear.LUMBER_CHEST -> linkedMapOf(Resource.LOG_ASH.itemId to 40, Resource.LOG_CYPRESS.itemId to 30, Resource.BUG_MOTH.itemId to 20, Resource.FRUIT_PEAR.itemId to 20)
        Gear.LUMBER_LEGS -> linkedMapOf(Resource.LOG_CYPRESS.itemId to 40, Resource.ORE_COBALT.itemId to 20, Resource.FISH_TROUT.itemId to 20)
        Gear.LUMBER_BOOTS -> linkedMapOf(Resource.LOG_DRAGON.itemId to 25, Resource.ORE_GOLD.itemId to 30, Resource.HERB_MARIGOLD.itemId to 20, Resource.FRUIT_BANANA.itemId to 12)
        Gear.BUG_HAT -> linkedMapOf(Resource.BUG_MOTH.itemId to 60, Resource.HERB_PEATMOSS.itemId to 20, Resource.LEAF_DRY.itemId to 8)
        Gear.BUG_CHEST -> linkedMapOf(Resource.BUG_MOTH.itemId to 40, Resource.BUG_DRAGONFLY.itemId to 30, Resource.LOG_ASH.itemId to 20, Resource.FISH_PERCH.itemId to 20)
        Gear.BUG_LEGS -> linkedMapOf(Resource.BUG_DRAGONFLY.itemId to 40, Resource.ORE_COBALT.itemId to 20, Resource.FRUIT_PEAR.itemId to 20)
        Gear.BUG_BOOTS -> linkedMapOf(Resource.BUG_SCARAB.itemId to 25, Resource.ORE_GOLD.itemId to 30, Resource.DIG_AMBER.itemId to 10, Resource.FRUIT_BANANA.itemId to 12)
        // Archeologův set: suroviny z hrobky + ryby a ovoce z regionu 2 + region 1
        Gear.ARCH_HAT -> linkedMapOf(Resource.DIG_SHARD.itemId to 120, Resource.FRUIT_APPLE.itemId to 20, Resource.LEAF_DRY.itemId to 8)
        Gear.ARCH_SHIRT -> linkedMapOf(Resource.DIG_BONE.itemId to 60, Resource.FISH_PERCH.itemId to 30, Resource.FRUIT_PEAR.itemId to 20, Resource.BUG_SPARK.itemId to 20)
        Gear.ARCH_PANTS -> linkedMapOf(Resource.DIG_VERTEBRA.itemId to 30, Resource.FISH_TROUT.itemId to 25, Resource.ORE_SILVER.itemId to 30)
        Gear.ARCH_BOOTS -> linkedMapOf(Resource.DIG_AMBER.itemId to 20, Resource.FISH_GRAYLING.itemId to 15, Resource.ORE_GOLD.itemId to 30, Resource.FRUIT_BANANA.itemId to 12)
        // Rybářský set: ryby + ovoce + suroviny z regionu 1
        Gear.FISHER_HAT -> linkedMapOf(Resource.FISH_PERCH.itemId to 40, Resource.LEAF_DRY.itemId to 8, Resource.FRUIT_APPLE.itemId to 20)
        Gear.FISHER_VEST -> linkedMapOf(Resource.FISH_PERCH.itemId to 30, Resource.FISH_TROUT.itemId to 20, Resource.BUG_SPARK.itemId to 20, Resource.FRUIT_PEAR.itemId to 20)
        Gear.FISHER_WADERS -> linkedMapOf(Resource.FISH_TROUT.itemId to 35, Resource.ORE_SILVER.itemId to 30, Resource.FRUIT_ORANGE.itemId to 20)
        Gear.FISHER_BOOTS -> linkedMapOf(Resource.FISH_GRAYLING.itemId to 25, Resource.ORE_GOLD.itemId to 30, Resource.BUG_CRYSTAL.itemId to 24, Resource.FRUIT_BANANA.itemId to 15)
        // Sadařův set: každý kus z jednoho druhu ovoce + suroviny z regionu 1
        Gear.ORCHARD_HAT -> linkedMapOf(Resource.FRUIT_APPLE.itemId to 40, Resource.LOG_OAK.itemId to 30, Resource.LEAF_DRY.itemId to 8)
        Gear.ORCHARD_APRON -> linkedMapOf(Resource.FRUIT_PEAR.itemId to 40, Resource.LOG_BIRCH.itemId to 30, Resource.BUG_SPARK.itemId to 20)
        Gear.ORCHARD_PANTS -> linkedMapOf(Resource.FRUIT_ORANGE.itemId to 40, Resource.ORE_SILVER.itemId to 30, Resource.LEAF_LIVING.itemId to 6)
        Gear.ORCHARD_BOOTS -> linkedMapOf(Resource.FRUIT_BANANA.itemId to 40, Resource.ORE_GOLD.itemId to 30, Resource.BUG_CRYSTAL.itemId to 24, Resource.WATER_PEARL.itemId to 8)
        // Jiskřivý set (docs/adr/0053): stříbro + jiskřivky + kořist z Makromonů, boty i krystalové mušky.
        // Ceny ×2 proti prvnímu návrhu, u bot ×3 – jen kořist z Makromonů (vzácné dropy) zůstává na ×2.
        Gear.SPARK_HELM -> linkedMapOf(Resource.ORE_SILVER.itemId to 40, Resource.BUG_SPARK.itemId to 24, Resource.EMBER.itemId to 8)
        Gear.SPARK_CUIRASS -> linkedMapOf(Resource.ORE_SILVER.itemId to 60, Resource.BUG_SPARK.itemId to 32, Resource.SOUL_WISP.itemId to 10)
        Gear.SPARK_GREAVES -> linkedMapOf(Resource.ORE_SILVER.itemId to 50, Resource.BUG_SPARK.itemId to 24, Resource.WATER_PEARL.itemId to 10, Resource.LOG_BIRCH.itemId to 20)
        Gear.SPARK_BOOTS -> linkedMapOf(Resource.ORE_SILVER.itemId to 60, Resource.BUG_SPARK.itemId to 30, Resource.BUG_CRYSTAL.itemId to 24, Resource.LEAF_DRY.itemId to 12)
        // Duhový set: zlato + krystalové mušky, boty z magmových mušek, koulí magmatu a dračích šupin
        Gear.PRISM_HELM -> linkedMapOf(Resource.ORE_GOLD.itemId to 50, Resource.BUG_CRYSTAL.itemId to 28, Resource.PIXIE_DUST.itemId to 8)
        Gear.PRISM_CUIRASS -> linkedMapOf(Resource.ORE_GOLD.itemId to 70, Resource.BUG_CRYSTAL.itemId to 36, Resource.SOUL_WISP.itemId to 12)
        Gear.PRISM_GREAVES -> linkedMapOf(Resource.ORE_GOLD.itemId to 60, Resource.BUG_CRYSTAL.itemId to 28, Resource.WATER_PEARL.itemId to 12, Resource.LOG_MAPLE.itemId to 30)
        Gear.MAGMA_BOOTS -> linkedMapOf(Resource.ORE_GOLD.itemId to 60, Resource.BUG_MAGMA.itemId to 36, Resource.MAGMA_ORB.itemId to 4, Resource.DRAGON_SCALE.itemId to 4)
        else -> null
    }

    /** XP Výroby za kus – těžší recept, víc XP. */
    fun xp(g: Gear): Int = when (g) {
        Gear.ADV_CAP -> 60; Gear.ADV_TUNIC -> 90; Gear.ADV_PANTS -> 110; Gear.ADV_SLIPPERS -> 150
        Gear.GRASS_RING -> 120; Gear.FIRE_RING -> 150; Gear.ADV_NECKLACE -> 180; Gear.FIRE_SOUL -> 250
        Gear.COPPER_AXE, Gear.COPPER_PICKAXE, Gear.COPPER_NET -> 80
        Gear.SILVER_AXE, Gear.SILVER_PICKAXE, Gear.SILVER_NET -> 180
        Gear.GOLD_AXE, Gear.GOLD_PICKAXE, Gear.GOLD_NET -> 360
        Gear.OBSIDIAN_PICKAXE, Gear.OBSIDIAN_AXE, Gear.COBALT_NET -> 600
        Gear.SPARK_HELM, Gear.SPARK_GREAVES -> 220; Gear.SPARK_CUIRASS -> 260; Gear.SPARK_BOOTS -> 300
        Gear.PRISM_HELM, Gear.PRISM_GREAVES -> 420; Gear.PRISM_CUIRASS -> 480; Gear.MAGMA_BOOTS -> 560
        Gear.COPPER_PICKER -> 80; Gear.SILVER_PICKER -> 180; Gear.GOLD_PICKER -> 360
        Gear.ORCHARD_HAT -> 260; Gear.ORCHARD_APRON -> 300; Gear.ORCHARD_PANTS -> 380; Gear.ORCHARD_BOOTS -> 480
        Gear.COPPER_ROD -> 80; Gear.SILVER_ROD -> 180; Gear.GOLD_ROD -> 360
        Gear.FISHER_HAT -> 260; Gear.FISHER_VEST -> 300; Gear.FISHER_WADERS -> 380; Gear.FISHER_BOOTS -> 480
        Gear.COPPER_TROWEL, Gear.COPPER_BRUSH -> 80; Gear.SILVER_TROWEL, Gear.SILVER_BRUSH -> 180; Gear.GOLD_TROWEL, Gear.GOLD_BRUSH -> 360
        Gear.ARCH_HAT -> 280; Gear.ARCH_SHIRT -> 320; Gear.ARCH_PANTS -> 400; Gear.ARCH_BOOTS -> 500
        Gear.COPPER_SICKLE -> 80; Gear.SILVER_SICKLE -> 180; Gear.GOLD_SICKLE -> 360
        Gear.HERB_HAT -> 280; Gear.HERB_COAT -> 320; Gear.HERB_PANTS -> 400; Gear.HERB_BOOTS -> 500
        Gear.MINER_HAT, Gear.LUMBER_HAT, Gear.BUG_HAT -> 380; Gear.MINER_CHEST, Gear.LUMBER_CHEST, Gear.BUG_CHEST -> 440
        Gear.MINER_LEGS, Gear.LUMBER_LEGS, Gear.BUG_LEGS -> 520; Gear.MINER_BOOTS, Gear.LUMBER_BOOTS, Gear.BUG_BOOTS -> 640
        Gear.COPPER_SPADE -> 80; Gear.SILVER_SPADE -> 180; Gear.GOLD_SPADE -> 360
        Gear.DEEP_PICKAXE, Gear.DEEP_AXE, Gear.DEEP_NET -> 900
        Gear.DEEP_PICKER, Gear.DEEP_ROD, Gear.DEEP_TROWEL, Gear.DEEP_BRUSH, Gear.DEEP_SICKLE, Gear.DEEP_SPADE -> 700
        Gear.ROOT_HOOD -> 400; Gear.ROOT_APRON -> 460; Gear.ROOT_PANTS -> 540; Gear.ROOT_BOOTS -> 660
        Gear.DMINER_HAT, Gear.FOGLOG_HAT, Gear.GLOWBUG_HAT -> 520; Gear.DMINER_COAT, Gear.FOGLOG_COAT, Gear.GLOWBUG_COAT -> 600
        Gear.DMINER_PANTS, Gear.FOGLOG_PANTS, Gear.GLOWBUG_PANTS -> 700; Gear.DMINER_BOOTS, Gear.FOGLOG_BOOTS, Gear.GLOWBUG_BOOTS -> 860
        Gear.DFISH_HAT -> 520; Gear.DFISH_COAT -> 600; Gear.DFISH_PANTS -> 700; Gear.DFISH_BOOTS -> 860
        Gear.DORCH_HAT -> 520; Gear.DORCH_APRON -> 600; Gear.DORCH_PANTS -> 700; Gear.DORCH_BOOTS -> 860
        Gear.TIME_HAT -> 520; Gear.TIME_CLOAK -> 600; Gear.TIME_PANTS -> 700; Gear.TIME_SANDALS -> 860
        else -> 0
    }

    fun canCraft(g: Gear, owned: Map<String, Int>): Boolean =
        recipe(g)?.all { (id, n) -> (owned[id] ?: 0) >= n } ?: false
}
