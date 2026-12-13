package cz.uhk.macroflow.training.log

/**
 * Štítek k sérii jedním klepnutím (docs/adr/0185). Z nich se na pozadí skládá tréninková mapa ([TrainingMap])
 * a progrese na ně reaguje: bolest a technika váhu nepřidají, do selhání = 0 opakování v rezervě.
 */
enum class SetTag(val label: String, val emoji: String) {
    PAIN("bolest", "🤕"),
    FORM("technika", "🎯"),
    EASY("lehké", "🪶"),
    FAILURE("do selhání", "🔥");

    companion object {
        fun decode(s: String?): Set<SetTag> =
            s?.split(',')?.mapNotNull { n -> entries.firstOrNull { it.name == n.trim() } }?.toSet() ?: emptySet()

        fun encode(tags: Set<SetTag>) = tags.sortedBy { it.ordinal }.joinToString(",") { it.name }
    }
}
