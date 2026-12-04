package cz.uhk.macroflow.pokemon.skills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nástroje světa 3 (docs/adr/0148): nad nejlepším nástrojem každé řady, recept vždy s kořeny z Hlubiny. */
class DeepToolsTest {
    private val deep = listOf(Gear.DEEP_PICKAXE, Gear.DEEP_AXE, Gear.DEEP_NET, Gear.DEEP_PICKER, Gear.DEEP_ROD, Gear.DEEP_TROWEL,
        Gear.DEEP_BRUSH, Gear.DEEP_SICKLE, Gear.DEEP_SPADE)
    private val roots = setOf(Resource.ROOT_HAIR, Resource.ROOT_GLOWTUBER, Resource.ROOT_SLEEPER, Resource.ROOT_HEARTSHOOT).map { it.itemId }

    @Test fun oneDeepToolPerSlotAboveTheRest() {
        assertEquals((92..100).toList(), deep.map { it.code })
        assertEquals(deep.size, deep.map { it.slot }.toSet().size)
        for (g in deep) {
            val others = Gear.fitting(g.slot) - g - Gear.MAKRO_AXE - Gear.MAKRO_PICKAXE      // Makro nástroje jsou zvláštní odměna
            assertTrue(g.name, others.all { it.power < g.power })
            assertTrue(g.name, g in GearCrafting.TOOLS)
            assertTrue(g.name, GearCrafting.recipe(g)!!.keys.any { it in roots })
            assertTrue(g.name, GearCrafting.xp(g) > 0)
            assertEquals(256, GearArt.gearIcon(g).size)
            if (g.slot != GearSlot.BRUSH) {
                val skill = g.xpBonus.keys.single()
                val best = others.maxByOrNull { it.power }!!
                assertTrue(g.name, g.xpBonus[skill]!! > (best.xpBonus[skill] ?: 0.0))
                assertTrue(g.name, g.afkHours[skill]!! > (best.afkHours[skill] ?: 0))
            }
        }
        assertEquals(380, Gear.DEEP_PICKAXE.power)
        assertTrue(Archaeology.brushBandBonus(Gear.DEEP_BRUSH.power) > Archaeology.brushBandBonus(Gear.GOLD_BRUSH.power))
    }
}
