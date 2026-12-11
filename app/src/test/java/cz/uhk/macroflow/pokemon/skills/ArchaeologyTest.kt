package cz.uhk.macroflow.pokemon.skills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Archeologie v Písečné hrobce (docs/adr/0123). */
class ArchaeologyTest {

    @Test fun elevenSitesFiveFindsEachOneOfEveryRarity() {
        // 8 v hrobce + 3 v Pralese Prastarého (docs/adr/0153)
        assertEquals(11, DigSites.ALL.size)
        assertEquals(55, Artifact.entries.size)
        assertEquals((1..55).toList(), Artifact.entries.map { it.code })
        assertEquals(List(8) { "SAND_TOMB" } + List(3) { "ANCIENT_JUNGLE" }, DigSites.ALL.map { it.biome })
        for (s in DigSites.ALL) {
            assertEquals(GearSlot.TROWEL, s.toolSlot)
            assertEquals(100, s.catchTable.sumOf { it.second })
            assertTrue(s.catchTable.all { it.first.isDig })
            assertEquals(Rarity.entries, Artifact.of(s).map { it.rarity })
        }
        // naleziště jsou čím dál náročnější
        assertEquals(DigSites.ALL.map { it.required }.sorted(), DigSites.ALL.map { it.required })
        // Prastarý: sedm legendárních kostí, každá z jiného naleziště (od druhého)
        assertEquals(7, Artifact.COLOSSUS.size)
        assertEquals(DigSites.ALL.drop(1).take(7), Artifact.COLOSSUS.map { it.site })
    }

    @Test fun findsRollPerTickOnlyIntoFreeSlots() {
        val s = GatherSpot.DIG_RIBS
        assertTrue(Archaeology.rollFinds(s, 1000, 0.0, 0.0, 0).isEmpty())
        assertEquals(1, Archaeology.rollFinds(s, 1000, 0.0, 0.0, 1, Random(1)).size)
        // s 5 % na TIK padne za 10 000 TIKů zhruba 500 nálezů
        val many = Archaeology.rollFinds(s, 10_000, 0.0, 0.0, 10_000, Random(2))
        assertTrue(many.size in 430..570)
        assertTrue(many.all { it.site == s })
        assertTrue(Archaeology.rollFinds(GatherSpot.COPPER, 1000, 0.0, 0.0, 3).isEmpty())
    }

    @Test fun luckShiftsRarity() {
        val base = Archaeology.rarityWeights(0.0)
        val lucky = Archaeology.rarityWeights(0.5)
        assertEquals(base[Rarity.COMMON], lucky[Rarity.COMMON])
        assertTrue(lucky.getValue(Rarity.LEGENDARY) / lucky.values.sum() > base.getValue(Rarity.LEGENDARY) / base.values.sum())
        val rng = Random(5)
        val legendary = (0 until 20_000).count { Archaeology.rollRarity(0.0, rng) == Rarity.LEGENDARY }
        assertTrue(legendary in 120..280)
    }

    @Test fun qualityAndDuplicates() {
        assertEquals(Quality.PERFECT, Quality.of(90)); assertEquals(Quality.GOOD, Quality.of(60)); assertEquals(Quality.DAMAGED, Quality.of(20))
        val a = Artifact.AMMONITE
        assertTrue(Archaeology.outcome(a, Quality.GOOD, null) is Archaeology.Outcome.New)
        assertTrue(Archaeology.outcome(a, Quality.PERFECT, Quality.GOOD) is Archaeology.Outcome.Upgraded)
        val dup = Archaeology.outcome(a, Quality.GOOD, Quality.GOOD)
        assertTrue(dup is Archaeology.Outcome.Duplicate && dup.shards == Rarity.RARE.dupShards)
    }

    @Test fun findBonusesReachTheWholeGame() {
        val none = SkillState()
        val st = SkillState(finds = mapOf(Artifact.AMMONITE to Quality.GOOD, Artifact.DEATH_MASK to Quality.PERFECT, Artifact.ARH_COPPER to Quality.DAMAGED))
        // amonit +4 % efektivita rybaření, maska +4 % × 1,5 XP všeho, měděná mince +2 % × 0,5 kořist
        assertEquals(0.04, st.efficiencyBonus(Skill.FISHING) - none.efficiencyBonus(Skill.FISHING), 1e-9)
        assertEquals(0.06, st.artXp(Skill.MINING), 1e-9)
        assertEquals(0.01, st.dropRate - none.dropRate, 1e-9)
        assertTrue(st.xpMultiplier(Skill.CATCHING) > none.xpMultiplier(Skill.CATCHING))
        // sada: všechny mince Arhu → +10 % kořist navíc
        val coins = ArtifactSet.ARH_COINS.members.associateWith { Quality.GOOD }
        assertEquals(0.02 + 0.05 + 0.04 + 0.10, SkillState(finds = coins).dropRate - 1.0, 1e-9)
        // Žebra Prastarého dají místo pro čekající nález
        assertEquals(3, none.findSlots)
        assertEquals(4, SkillState(finds = mapOf(Artifact.COLOSSUS_RIBS to Quality.DAMAGED)).findSlots)
        // bedny u Sarie: +1 každá, vše dohromady nejvýš MAX_SLOTS
        assertEquals(6, SkillState(crates = 3).findSlots)
        assertEquals(Archaeology.MAX_SLOTS, SkillState(ranks = mapOf("arch_cart" to 2), crates = 3, finds = mapOf(Artifact.COLOSSUS_RIBS to Quality.DAMAGED)).findSlots)
        assertTrue(Archaeology.colossusComplete(Artifact.COLOSSUS.toSet()))
        assertFalse(Archaeology.colossusComplete(setOf(Artifact.COLOSSUS_SKULL)))
    }

    @Test fun treeAndGear() {
        assertNotNull(SkillTree.node("arch_master"))
        for (id in listOf("arch_nose", "arch_luck", "arch_hand", "arch_cart", "arch_probe", "arch_sight")) assertNotNull(id, SkillTree.node(id))
        val st = SkillState(ranks = mapOf("arch_nose" to 5, "arch_cart" to 2, "arch_probe" to 2, "arch_sight" to 1))
        assertEquals(0.30, st.findBonus, 1e-9)
        assertEquals(5, st.findSlots)
        assertEquals(Archaeology.BASE_PROBES + 2, st.probes)
        assertTrue(st.outline)
        val trowels = listOf(Gear.OLD_TROWEL, Gear.COPPER_TROWEL, Gear.SILVER_TROWEL, Gear.GOLD_TROWEL)
        assertEquals(trowels + Gear.DEEP_TROWEL + Gear.MAKRO_TROWEL, Gear.fitting(GearSlot.TROWEL))
        for (i in 1 until trowels.size) assertTrue(trowels[i].power > trowels[i - 1].power)
        for (g in GearCrafting.ARCH_SET + trowels + Gear.fitting(GearSlot.BRUSH)) assertEquals(256, GearArt.gearIcon(g).size)
        assertTrue(GearSet.ARCHAEOLOGIST.bonusText.contains("archeologii"))
        for (a in Artifact.entries) assertEquals(24 * 24, DigArt.find(a).size)
        for (r in Resource.entries.filter { it.isDig }) assertEquals(144, SkillArt.resourceIcon(r).size)
    }

    @Test fun digGetsHarderWithRarityAndEasierWithBrush() {
        val c = Archaeology.spec(Rarity.COMMON); val l = Archaeology.spec(Rarity.LEGENDARY)
        assertTrue(l.bandHi - l.bandLo < c.bandHi - c.bandLo)
        assertTrue(l.layers > c.layers && l.artW * l.artH > c.artW * c.artH)
        val gold = Archaeology.spec(Rarity.LEGENDARY, brushPower = 150)
        assertTrue(gold.bandHi - gold.bandLo > l.bandHi - l.bandLo)
        assertTrue(Archaeology.brushRate(150) > Archaeology.brushRate(10))
        for (r in Rarity.entries) { val s = Archaeology.spec(r); assertTrue(s.artW < s.cols && s.artH < s.rows) }
    }
}
