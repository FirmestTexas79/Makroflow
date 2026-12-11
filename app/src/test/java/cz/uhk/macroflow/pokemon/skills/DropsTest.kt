package cz.uhk.macroflow.pokemon.skills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DropsTest {

    private fun many(species: String, caught: Boolean = false, n: Int = 4000) =
        (1..n).flatMap { Drops.roll(species, 12, caught, Random(it)) }

    @Test fun familiesDropTheirMaterial() {
        val cases = mapOf("IGNAR" to Resource.EMBER, "FLORI" to Resource.LEAF_DRY, "AQULIN" to Resource.WATER_PEARL,
            "SOULU" to Resource.SOUL_WISP, "DRAKIRRA" to Resource.DRAGON_SCALE, "CHARMIRRA" to Resource.PIXIE_DUST)
        for ((sp, mat) in cases) {
            val d = many(sp, n = 300)
            assertTrue("$sp → $mat", d.any { it.itemId == mat.itemId })
            // cizí materiály ne
            val others = Resource.entries.filter { it.isMonsterMaterial && it != mat && it !in Drops.UPGRADE.values }
            assertTrue(sp, d.none { dd -> others.any { it.itemId == dd.itemId } })
        }
        assertEquals(DropFamily.NORMAL, Drops.family("SPIRRA"))
    }

    @Test fun evolutionsDropUpgrades() {
        assertTrue(many("IGNAROC", n = 300).any { it.itemId == Resource.FIRE_STONE.itemId })
        assertTrue(many("IGNAROTH", n = 300).any { it.itemId == Resource.MAGMA_ORB.itemId })
        assertTrue(many("FLORIND", n = 300).any { it.itemId == Resource.LEAF_LIVING.itemId })
        assertTrue(many("IGNAR", n = 300).none { it.itemId == Resource.MAGMA_ORB.itemId })
    }

    @Test fun normalsDropMoreEnergy() {
        assertEquals(0.67, Drops.fragmentChance(12, false, DropFamily.NORMAL), 1e-9)
        assertEquals(0.47, Drops.fragmentChance(12, false, DropFamily.FIRE), 1e-9)
        assertEquals(0.8, Drops.fragmentChance(99, false, DropFamily.NORMAL), 1e-9)
    }

    @Test fun gudwinArtifactsAreRareAndOnlyOnWin() {
        val d = many("GUDWIN", n = 20000)
        val axes = d.count { it.itemId == Gear.MAKRO_AXE.id }
        assertTrue("sekera ~5 % (bylo $axes z 20000)", axes in 700..1300)
        assertTrue(d.any { it.itemId == Gear.MAKRO_PICKAXE.id })
        assertTrue(Gear.entries.filter { it.legendary }.all { g -> d.any { it.itemId == g.id } })
        assertTrue(many("GUDWIN", caught = true, n = 3000).none { Gear.from(it.itemId) != null })
    }

    @Test fun artifactsAreLegendaryTools() {
        val legends = Gear.entries.filter { it.legendary }
        assertEquals(9, legends.size)
        assertEquals(9, legends.map { it.slot }.toSet().size)
        for (g in legends) {
            assertEquals(1200, g.power)
            assertTrue(g.ability != null)
            assertTrue(g.legendary)
            assertEquals(256, GearArt.gearIcon(g).size)
            assertTrue(ItemInfo.sources(g.id).isNotEmpty())
        }
        val st = SkillState(gear = setOf(Gear.MAKRO_AXE))
        assertEquals(250, st.gain(Skill.LOGGING, 100.0))
        assertEquals(0.30, st.gearMulti(Skill.LOGGING), 1e-9)
        assertEquals(setOf(Ability.WOODCUTTER_WRATH), st.abilities(Skill.LOGGING))
        assertEquals(setOf(Ability.TOMB_SCENT, Ability.STEADY_HAND),
            SkillState(gear = setOf(Gear.MAKRO_BRUSH, Gear.MAKRO_TROWEL)).abilities(Skill.ARCHAEOLOGY))
        assertTrue(SkillState(gear = setOf(Gear.MAKRO_ROD)).afkCapHours(Skill.FISHING) >= 24 * 14)
        assertEquals(0, Gathering.abilityExtra(Ability.WOODCUTTER_WRATH, 100, kotlin.random.Random(1)) % 4)
        assertEquals(0, Gathering.abilityExtra(null, 100))
        assertEquals(0.0, st.gearMulti(Skill.MINING), 1e-9)
    }

    @Test fun goldenCatchTargetsRarestFish() {
        assertEquals(Resource.FISH_GRAYLING, Gathering.rarest(GatherSpot.SHALLOWS.catchTable))
        assertEquals(Resource.FISH_LUMENFIN, Gathering.rarest(GatherSpot.THRONE_LIGHT.catchTable))
    }

    @Test fun materialsHaveArtAndInfo() {
        for (r in Resource.entries.filter { it.isMonsterMaterial }) {
            assertEquals(144, SkillArt.resourceIcon(r).size)
            assertTrue(r.name, ItemInfo.sources(r.itemId).isNotEmpty())
        }
    }
}
