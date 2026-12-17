package cz.uhk.macroflow.pokemon.skills

import cz.uhk.macroflow.pokemon.balls.Makroball
import java.util.Locale

/**
 * Odkud se berou suroviny a Makrobally – pro dřevěnou ceduli v deníku (docs/adr/0035).
 * Počítá se z těch samých konstant jako hra (Drops, Berry, GatherSpot), takže čísla sedí.
 */
object ItemInfo {

    /** 1 penízek, 2–4 penízky, jinak penízků. */
    private fun coinWord(n: Int) = when (n) { 1 -> "penízek"; in 2..4 -> "penízky"; else -> "penízků" }

    /** Jeden zdroj: kde / z čeho a s jakou šancí nebo za kolik. */
    data class Source(val where: String, val rate: String)

    private fun pct(p: Double): String {
        val v = p * 100
        return if (v == Math.floor(v)) "${v.toInt()} %" else String.format(Locale("cs"), "%.2f", v).trimEnd('0').trimEnd(',') + " %"
    }

    private const val WILD = "Louka, Hory, jeskyně a Hvozd"

    fun sources(itemId: String): List<Source> {
        Resource.from(itemId)?.let { r ->
            return when {
                r == Resource.ENERGY -> listOf(
                    Source("Poražený divoký Makromon ($WILD)",
                        "${pct(Drops.fragmentChance(0, false))} + 1 % za level (max ${pct(Drops.fragmentChance(99, false))}); od Lv 8 občas 2 ks"),
                    Source("Chycený Makromon", pct(Drops.fragmentChance(0, true))),
                    Source("Normální Makromoni (Spirra, Mycit, Axlu, Gudwin…)", "o 20 % vyšší šance (max ${pct(Drops.fragmentChance(99, false, DropFamily.NORMAL))})")
                )
                r.isMonsterMaterial -> {
                    val names = Drops.speciesFor(r).map { it.lowercase().replaceFirstChar { c -> c.uppercase() } }
                    if (Drops.UPGRADE.containsValue(r)) listOf(
                        Source("Evoluce: ${Drops.UPGRADE.filterValues { it == r }.keys.joinToString { it.lowercase().replaceFirstChar { c -> c.uppercase() } }}",
                            "po výhře ${pct(Drops.upgradeChance(false))}, po chycení ${pct(Drops.upgradeChance(true))}")
                    ) else listOf(
                        Source(names.joinToString(), "po výhře ${pct(Drops.materialChance(0, false))} + 1 % za level (max ${pct(Drops.materialChance(99, false))}), po chycení ${pct(Drops.materialChance(0, true))}; od Lv 10 občas 2 ks")
                    )
                }
                r.isSeed -> {
                    val b = r.berry!!
                    val tier = when (b) { Berry.BLACK -> 0.05; Berry.BLUE -> 0.20; Berry.GREEN -> 0.75 }
                    listOf(
                        Source("Listoví Makromoni (Flori, Verdirra…) – po výhře i chycení", pct(Drops.SEED_CHANCE * tier)),
                        Source("Obchod ve městě (záložka Semínka)", "${b.seedPrice} makro ${coinWord(b.seedPrice)}")
                    )
                }
                r.berry != null -> {
                    val b = r.berry!!
                    listOf(
                        Source("Záhony na louce vpravo pod mostem – zasaď ${b.seedLabel.lowercase(Locale("cs"))}",
                            "roste ${growText(b.growSeconds)}, 1 ks (šance na 2 podle Pěstování)"),
                        Source("Použití", "pracovní stůl → ${b.ball.label}")
                    )
                }
                r == Resource.FLOUR -> listOf(
                    Source("Hostinský Mazánek v Ozvěně", "${cz.uhk.macroflow.pokemon.cooking.Cooking.FLOUR_PRICE} makro ${coinWord(cz.uhk.macroflow.pokemon.cooking.Cooking.FLOUR_PRICE)} za kus"),
                    Source("Použití", "1 ks na každou porci jídla na stanici, víc na zvýšení ranku")
                )
                r.isSpice -> {
                    val sp = cz.uhk.macroflow.pokemon.cooking.Spice.from(r)!!
                    val rate = if (sp.timed) "≈ ${String.format(Locale("cs"), "%.2f", sp.perHour).trimEnd('0').trimEnd(',')} ks za hodinu sběru"
                        else pct(sp.chance)
                    listOf(
                        Source(when (sp.source) {
                            Skill.ARCHAEOLOGY -> "Archeologie – za každý vykopaný nález"
                            Skill.HARVESTING -> "Pěstování – za každou sklizenou bobuli"
                            else -> "${sp.source.label} – při sběru"
                        }, rate + (if (sp.rare) " · až od levelu ${cz.uhk.macroflow.pokemon.cooking.Cooking.RARE_LEVEL} Vaření" else "") +
                            " · až po první návštěvě hostince v Ozvěně (víc se stromem Vaření)"),
                        Source("Použití", "Hostinec v Ozvěně → stanice → Objevování receptů nebo vylepšení stanice")
                    )
                }
                else -> GatherSpot.entries.filter { s -> s.catchTable.any { it.first == r } }.map { s ->
                    val chance = s.catchTable.first { it.first == r }.second
                    Source("${s.placeLabel} – ${s.label} (${s.toolSlot.label.lowercase()})",
                        "efektivita ${s.required}+, 1 ks za ${growText(s.baseSeconds)} (rychleji s vyšší efektivitou)" +
                            if (chance < 100) ", šance $chance %" else "")
                }
            }
        }
        Makroball.from(itemId)?.let { ball ->
            val berry = Berry.forBall(ball)
            return listOf(
                Source("Pracovní stůl na louce", "1 fragment energie + 1× ${berry.label}"),
                Source("Obchod ve městě", "${ball.price} makro penízků za ${ball.packSize} ks")
            )
        }
        Gear.from(itemId)?.let { g ->
            if (g.legendary) return listOf(Source("Poražený Gudwin – legendární artefakt, padá jen jednou", pct(Drops.ARTIFACT_CHANCE)))
            if (g == Gear.OLD_NET) return listOf(Source("Doly – visí na rezavém háku nad převráceným vozíkem u vstupu", "jednou"))
            if (g == Gear.OLD_ROD) return listOf(Source("U prvního rybářského místa, kam dojdeš (most v kaňonu, lavička u rybníka v Ozvěně nebo rybář Merrin u Mlžného jezera)", "jednou"))
            if (g == Gear.OLD_PICKER) return listOf(Source("Ztichlý sad – visí na žebříku u jabloní, vezmeš si ho u prvního ovocného stromu", "jednou"))
            if (g == Gear.OLD_TROWEL || g == Gear.OLD_BRUSH) return listOf(Source("Písečná hrobka – dá ti ji archeoložka Saria v táboře", "jednou"))
            if (g == Gear.OLD_SPADE) return listOf(Source("Stanice 8 – opírá se o pytle s pískem u ohňové hlídky, vezmeš si ho u kořínků v betonu", "jednou"))
            if (g == Gear.OLD_SICKLE) return listOf(Source("Bludná bažina – leží v trávě u prvního trsu bylin, kam dojdeš", "jednou"))
            if (g == Gear.MINER_LAMP) return listOf(Source("Doly – havíř Vendelín za podpis šichtovní knihy", "jednou"))
            val recipe = GearCrafting.recipe(g) ?: return listOf(Source("Startovní vybavení", "dostaneš na začátku"))
            val parts = recipe.entries.joinToString(" + ") { (id, n) -> "$n× ${Resource.from(id)?.label ?: id}" }
            val group = GearSet.of(g)?.label ?: when (g) {
                in GearCrafting.ACCESSORIES -> "Doplňky"
                in GearCrafting.TOOLS -> "Nástroje"
                else -> "Vybavení"
            }
            return listOf(Source("Pracovní stůl na louce – $group (uzel „Základní vybavení“ ve stromu Výroby)", parts))
        }
        return emptyList()
    }

    private fun growText(sec: Long): String = when {
        sec >= 3600 && sec % 3600 == 0L -> "${sec / 3600} h"
        sec >= 3600 -> "${sec / 3600} h ${(sec % 3600) / 60} min"
        else -> "${sec / 60} min"
    }
}
