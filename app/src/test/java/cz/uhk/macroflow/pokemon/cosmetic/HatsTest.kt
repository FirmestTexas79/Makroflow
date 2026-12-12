package cz.uhk.macroflow.pokemon.cosmetic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Klobouky (docs/adr/0174, 0177, 0178, 0179). */
class HatsTest {

    @Test fun `kody a id jsou jedinecne a pohledy maji barvy a platnou kotvu`() {
        assertEquals(Hat.entries.size, Hat.entries.map { it.code }.toSet().size)
        assertEquals(Hat.entries.size, Hat.entries.map { it.id }.toSet().size)
        Hat.entries.forEach { h ->
            assertTrue(h.id, "front" in h.views)
            h.views.forEach { (name, v) ->
                assertTrue("${h.id} $name: stejná šířka řádků", v.rows.all { it.length == v.rows[0].length })
                assertTrue("${h.id} $name: kotva", v.ax in v.rows[0].indices && v.ay in v.rows.indices)
                val used = v.rows.joinToString("").toSet() - '.'
                assertTrue("${h.id} $name: chybí barva ${used - h.palette.keys}", h.palette.keys.containsAll(used))
                assertTrue("${h.id} $name: nevejde se nad hlavu", v.rows.size <= 17)
            }
        }
    }

    @Test fun `koruna je jedina s efektem a nepada z truhel`() {
        assertEquals(listOf(Hat.CROWN), Hat.entries.filter { it.royal })
        assertFalse(Hat.CROWN.inChests)
        assertFalse(Hat.CHEF.inChests)
    }

    @Test fun `kazdy klobouk ma prave jeden zdroj`() {
        val raid = cz.uhk.macroflow.pokemon.raid.RaidBoss.entries.mapNotNull { HatDrops.raidHat(it) }
        val gather = cz.uhk.macroflow.pokemon.skills.Skill.entries.mapNotNull { HatDrops.gatherHat(it) }
        val chest = Hat.entries.filter { it.inChests }
        assertEquals(listOf(Hat.TOPHAT, Hat.BERET), chest)
        assertEquals(setOf(Hat.SOMBRERO, Hat.COWBOY), raid.toSet())
        assertEquals(setOf(Hat.BUCKET, Hat.PIRATE), gather.toSet())
        val other = listOf(Hat.CHEF, Hat.STRAW, Hat.OFFICER, Hat.CROWN)          // Gudwin, quest, Aréna, promo
        val all = chest + raid + gather + other
        assertEquals(all.size, all.toSet().size)
        assertEquals(Hat.entries.toSet(), all.toSet())
        assertEquals("hat_straw", cz.uhk.macroflow.pokemon.quests.QuestRewards.forStage(HatDrops.STRAW_QUEST, 3)?.itemId)
    }

    @Test fun `sance pri sberu roste s casem a prumer je GATHER_HOURS`() {
        assertEquals(0.0, HatDrops.gatherChance(0), 1e-9)
        assertTrue(HatDrops.gatherChance(3600) in 0.005..0.008)
        assertEquals(1 - Math.exp(-1.0), HatDrops.gatherChance((HatDrops.GATHER_HOURS * 3600).toLong()), 1e-6)
        // dvakrát po hodině = jednou za dvě hodiny
        val one = HatDrops.gatherChance(3600)
        assertEquals(HatDrops.gatherChance(7200), 1 - (1 - one) * (1 - one), 1e-9)
    }
}
