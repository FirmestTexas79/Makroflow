package cz.uhk.macroflow.pokemon

import cz.uhk.macroflow.pokemon.status.EffectKind
import cz.uhk.macroflow.pokemon.status.MoveEffect

/**
 * Schopnost druhu (docs/adr/0176) – pasivní vlastnost, kterou má každý Makromon svého druhu.
 * Pravidla jsou v [Abilities], aby je sdílel souboj na mapě i raid.
 */
enum class Ability(val label: String, val desc: String) {
    BLAZE("Plamen", "Ohnivé útoky ×1,5, když mu zbývá nejvýš třetina HP."),
    TORRENT("Příliv", "Vodní útoky ×1,5, když mu zbývá nejvýš třetina HP."),
    OVERGROW("Zeleň", "Travní útoky ×1,5, když mu zbývá nejvýš třetina HP."),
    LEVITATE("Levitace", "Vznáší se – zemní útoky ho nezasáhnou."),
    STURDY("Pevnost", "Z plného zdraví ho jedna rána nesrazí, zůstane mu 1 HP."),
    TECHNICIAN("Technik", "Útoky o síle nejvýš 60 jsou o polovinu silnější."),
    ADAPTABILITY("Přizpůsobivost", "Útoky vlastního typu ×2 místo ×1,5."),
    MULTISCALE("Šupiny", "S plným zdravím dostává poloviční poškození."),
    THICK_FAT("Tuk", "Ohnivé a ledové útoky na něj mají poloviční sílu."),
    FILTER("Filtr", "Super účinné útoky na něj berou jen ×0,75."),
    SNIPER("Lovec", "Jeho super účinné útoky jsou ještě o čtvrtinu silnější."),
    INSOMNIA("Nespavost", "Nedá se uspat."),
    WATER_VEIL("Vodní závoj", "Nedá se popálit."),
    CLEAR_BODY("Čistá mysl", "Soupeř mu nedokáže snížit útok, obranu ani rychlost."),
    REGENERATION("Regenerace", "Na konci každého kola si doplní 1/16 HP."),
    STATIC("Statika", "Kdo ho zasáhne, může se ochromit (30 %)."),
    FLAME_BODY("Žhavé tělo", "Kdo ho zasáhne, může se popálit (30 %)."),
    POISON_POINT("Jedovatý trn", "Kdo ho zasáhne, může se otrávit (30 %)."),
    CUTE_CHARM("Roztomilost", "Kdo ho zasáhne, tomu může klesnout útok (30 %)."),
    FROST_BODY("Mrazivé tělo", "Kdo ho zasáhne, tomu může klesnout rychlost (30 %)."),
    SPEEDY("Rozběh", "Rychlost ×1,25."),
    DISCIPLINE("Disciplína", "Nedá se zmást a jeho útoky jsou o desetinu silnější. Trénuje, i když se mu nechce.")
}

object Abilities {

    const val CONTACT_CHANCE = 30

    private fun pinchType(a: Ability?): MakromonType? = when (a) {
        Ability.BLAZE -> MakromonType.FIRE
        Ability.TORRENT -> MakromonType.WATER
        Ability.OVERGROW -> MakromonType.GRASS
        else -> null
    }

    /** Bonus za útok vlastního typu (STAB). */
    fun stab(att: Makromon, mv: Move): Float =
        if (mv.type == att.speciesType || mv.type == att.type2) (if (att.ability == Ability.ADAPTABILITY) 2f else 1.5f) else 1f

    /** Násobič útočníka: plamen/příliv/zeleň v nouzi, technik, lovec. */
    fun attackMult(att: Makromon, mv: Move, power: Int, eff: Float): Float {
        var k = 1f
        val pinch = pinchType(att.ability)
        if (pinch != null && mv.type == pinch && att.currentHp * 3 <= att.maxHp) k *= 1.5f
        if (att.ability == Ability.TECHNICIAN && power <= 60) k *= 1.5f
        if (att.ability == Ability.SNIPER && eff > 1f) k *= 1.25f
        if (att.ability == Ability.DISCIPLINE) k *= 1.1f
        return k
    }

    /** Násobič obránce: tuk, filtr, šupiny. */
    fun defenseMult(def: Makromon, mv: Move, eff: Float): Float {
        var k = 1f
        if (def.ability == Ability.THICK_FAT && (mv.type == MakromonType.FIRE || mv.type == MakromonType.ICE)) k *= 0.5f
        if (def.ability == Ability.FILTER && eff > 1f) k *= 0.75f
        if (def.ability == Ability.MULTISCALE && def.currentHp >= def.maxHp) k *= 0.5f
        return k
    }

    /** Levitace: zemní útoky nic. */
    fun immune(def: Makromon, type: MakromonType): Boolean = def.ability == Ability.LEVITATE && type == MakromonType.GROUND

    /** Pevnost: z plného zdraví nechá 1 HP. */
    fun survive(def: Makromon, dmg: Int): Int =
        if (def.ability == Ability.STURDY && def.currentHp >= def.maxHp && dmg >= def.currentHp) def.currentHp - 1 else dmg

    /** Schopnost, která daný efekt odrazí (nespavost, vodní závoj, čistá mysl). */
    fun blocks(a: Ability?, kind: EffectKind): Boolean = when (a) {
        Ability.INSOMNIA -> kind == EffectKind.SLEEP
        Ability.DISCIPLINE -> kind == EffectKind.CONFUSE
        Ability.WATER_VEIL -> kind == EffectKind.BURN
        Ability.CLEAR_BODY -> kind == EffectKind.LOWER_ATK || kind == EffectKind.LOWER_DEF || kind == EffectKind.LOWER_SPD
        else -> false
    }

    /** Co se stane tomu, kdo Makromona se schopností [a] zasáhne zraňujícím útokem. */
    fun contact(a: Ability?): MoveEffect? = when (a) {
        Ability.STATIC -> MoveEffect(EffectKind.PARALYZE, CONTACT_CHANCE)
        Ability.FLAME_BODY -> MoveEffect(EffectKind.BURN, CONTACT_CHANCE)
        Ability.POISON_POINT -> MoveEffect(EffectKind.POISON, CONTACT_CHANCE)
        Ability.CUTE_CHARM -> MoveEffect(EffectKind.LOWER_ATK, CONTACT_CHANCE)
        Ability.FROST_BODY -> MoveEffect(EffectKind.LOWER_SPD, CONTACT_CHANCE)
        else -> null
    }

    /** HP, které si Makromon na konci kola doplní (regenerace). */
    fun regen(m: Makromon): Int =
        if (m.ability == Ability.REGENERATION && m.currentHp in 1 until m.maxHp) maxOf(1, m.maxHp / 16).coerceAtMost(m.maxHp - m.currentHp) else 0

    fun speedMult(a: Ability?): Float = if (a == Ability.SPEEDY) 1.25f else 1f
}
