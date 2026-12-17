package cz.uhk.macroflow.pokemon.skills.ui

/** Rozbor textu oznámení pro [GameToast.say] – čistý Kotlin kvůli testům (docs/adr/0197). */
object ToastText {
    /** Emoji na začátku textu („✅ Uloženo“) → (ikona, zbytek). */
    fun splitIcon(text: String): Pair<String?, String> {
        if (text.isEmpty()) return null to text
        val cp = text.codePointAt(0)
        val type = Character.getType(cp)
        val symbol = type == Character.OTHER_SYMBOL.toInt() || type == Character.SURROGATE.toInt() || cp >= 0x1F000 ||
            cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF
        if (!symbol) return null to text
        val space = text.indexOf(' ')
        if (space <= 0 || space > 8) return null to text
        return text.substring(0, space) to text.substring(space + 1).trimStart()
    }

    /** Hotové akce jako celá slova („dokončení série“ není „dokončen“); \b s (?U) Android (ICU) neumí. */
    private val OK_WORDS = Regex("(?<!\\p{L})(uložen[aoyi]?|zapsán[aoyi]?|přidán[aoyi]?|upraven[aoyi]?|smazán[aoyi]?|dokončen[aoyi]?|" +
        "uplatněn[aoyi]?|zkopírován[aoyi]?|koupeno|přepsán[aoyi]?|odebrán[aoyi]?|uložil[aoyi]?)(?!\\p{L})")

    /** Druh podle textu: chyby a selhání, potvrzení uložení, jinak informace. */
    fun guess(text: String): GameToast.Kind {
        val t = text.lowercase()
        return when {
            "odemčen" in t -> GameToast.Kind.RECORD
            "❌" in text || listOf("nepoda", "selhal", "chyba", "nepovedl", "nenašel", "nebyl", "není čím", "nemáš", "musíš", "zadej", "vyber aspoň", "přidej aspoň", "pojmenuj", "chybí")
                .any { it in t } -> GameToast.Kind.ERROR
            "✅" in text || OK_WORDS.containsMatchIn(t) -> GameToast.Kind.OK
            else -> GameToast.Kind.INFO
        }
    }
}
