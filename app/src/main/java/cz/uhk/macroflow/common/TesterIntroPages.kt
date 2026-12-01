package cz.uhk.macroflow.common

/**
 * Obsah úvodu pro testery (docs/adr/0136) – čistý Kotlin, hlídá TesterIntroTest.
 * Každá stránka má scénku s Makromony ([sprites] = názvy obrázků v res/drawable), barvy scénky a krátké body.
 */
object TesterIntroPages {

    /** Zvýšit, když se úvod podstatně změní – testerům se pak ukáže znovu. */
    const val VERSION = 1

    data class Page(
        val kicker: String,
        val title: String,
        val lead: String,
        val bullets: List<String>,
        val sprites: List<String>,
        /** Obloha nahoře, obloha dole, tráva (RGB). */
        val sky: Int, val skyLow: Int, val ground: Int
    )

    val PAGES: List<Page> = listOf(
        Page("BETA TEST", "Vítej v Makroflow",
            "Díky, že pomáháš! Makroflow je deník jídla a tréninku – a k tomu hra Makrosvět, kde tě Makromoni odmění za to, co uděláš v reálu.",
            listOf("Úvod má šest krátkých stránek, zabere minutu.", "Kdykoli ho najdeš v Nastavení → O aplikaci."),
            listOf("makromon_04_aqulin", "makromon_07_flori", "makromon_01_ignar"),
            0x9FD3E0, 0xE8F1D8, 0x6C8A3A),
        Page("1 · DEN", "Zapisuj svůj den",
            "Funkční část je základ – co zapíšeš, to pohání hru.",
            listOf("Ráno check-in: spánek, nálada, váha.", "Jídlo hledáním, čárovým kódem nebo ze šablon.", "Voda a kroky, klidně z hodinek.",
                "Jen se rozhlédnout? Nastavení → Ukázková data."),
            listOf("makromon_20_finlet", "makromon_08_florind"),
            0xF4D7A8, 0xFBF0D8, 0x7E9B45),
        Page("2 · TRÉNINK", "Trénuj podle plánu",
            "Plán týdne, Atlas cviků a zápis sérií drží trénink pohromadě.",
            listOf("Plán: Push, Pull, Nohy i Celé tělo.", "Atlas: přes 60 cviků s návodem a jedním klepnutím do tréninku.",
                "Zápis sérií hlídá pauzu a radí, kdy přidat."),
            listOf("makromon_02_ignaroc", "makromon_45_krystalos"),
            0xE9B98A, 0xF6E2C8, 0x8A6A3A),
        Page("3 · HRA", "Makrosvět",
            "Makromon dole na liště tě přenese do hry. Ideální na pár kliknutí v pauze mezi sériemi.",
            listOf("Energie se plní z jídla, vody, kroků a sérií.", "Chytej Makromony, rozvíjej dovednosti, vyráběj vybavení.",
                "Příběh vede přes tři regiony až do Hlubiny."),
            listOf("makromon_12_spirra", "makromon_19_drakirra", "makromon_40_lumivix"),
            0x2E3A6B, 0x6A5C9A, 0x34502A),
        Page("NA CO SE DÍVAT", "Co testovat",
            "Nehledej dokonalost, hledej, co drhne.",
            listOf("Pády a zamrznutí.", "Texty, které nedávají smysl nebo přetékají.", "Místa, kde nevíš, co dál.",
                "Co je moc těžké nebo moc snadné.", "Appku měj aspoň 14 dní – podmínka Google Play."),
            listOf("makromon_38_johnsova", "makromon_43_kendl"),
            0xB7D7A8, 0xE6F0D2, 0x5E7D34),
        Page("ZPĚTNÁ VAZBA", "Jak dát vědět",
            "Každá zpráva se čte. I „tohle mě štve“ je užitečné.",
            listOf("Nastavení → Napsat zpětnou vazbu: verze a telefon se vyplní samy.", "Přilož screenshot a napiš, co jsi dělal těsně předtím.",
                "Pády se hlásí samy (jde vypnout v Nastavení)."),
            listOf("makromon_30_gudwin", "makromon_07_flori"),
            0xF2C6A0, 0xFCEBD6, 0x6C8A3A)
    )

    fun shouldShow(seenVersion: Int): Boolean = seenVersion < VERSION
}
