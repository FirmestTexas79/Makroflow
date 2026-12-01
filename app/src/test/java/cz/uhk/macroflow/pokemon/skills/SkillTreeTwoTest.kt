package cz.uhk.macroflow.pokemon.skills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Strom II pro levely 51+ (docs/adr/0133). */
class SkillTreeTwoTest {

    private fun at(skill: Skill, level: Int) = SkillState(xp = mapOf(skill to SkillMath.totalForLevel(level)))

    @Test fun masteryPointsStartAt51() {
        assertEquals(0, SkillMath.masteryPointsEarned(50))
        assertEquals(1, SkillMath.masteryPointsEarned(51))
        assertEquals(50, SkillMath.masteryPointsEarned(100))
        assertEquals(150, SkillMath.masteryPointsEarned(SkillMath.MAX_LEVEL))
        assertEquals(49 + 50, SkillMath.allPointsEarned(100))
        assertEquals(51, SkillMath.nextPointLevel(10, 2))
        assertEquals(61, SkillMath.nextPointLevel(60, 2))
        assertNull(SkillMath.nextPointLevel(SkillMath.MAX_LEVEL, 2))
    }

    @Test fun everySkillHasSecondTreeRootedInFirstMaster() {
        Skill.entries.forEach { sk ->
            val t2 = SkillTree.of(sk, 2)
            assertTrue(sk.name, t2.size in 6..10)
            val ids = t2.map { it.id }.toSet()
            val roots = t2.filter { it.requires !in ids }
            assertEquals(sk.name, 1, roots.size)
            val req = SkillTree.node(roots[0].requires!!)!!
            assertEquals(sk.name, 1, req.tier)
            assertTrue("${sk.name} kořen navazuje na vrchol", req.effect is SkillTree.Effect.Many)
            assertEquals(sk.name, 1, t2.count { it.effect is SkillTree.Effect.Many })
            // první strom je pořád stejný (Strom II se do něj nemíchá)
            assertTrue(SkillTree.of(sk).all { it.tier == 1 })
            assertEquals(SkillTree.all(sk).size, SkillTree.of(sk).size + t2.size)
        }
    }

    /** Do Lv 100 je mistrovských bodů zhruba na polovinu stromu, do Lv 200 na celý – a všechno jde koupit. */
    @Test fun secondTreeCostsAndIsCompletable() {
        Skill.entries.forEach { sk ->
            val total = SkillTree.of(sk, 2).sumOf { it.totalCost }
            assertTrue("${sk.name}: $total", total in 80..110)
            assertTrue(total > SkillMath.masteryPointsEarned(100))
            assertTrue(total <= SkillMath.masteryPointsEarned(SkillMath.MAX_LEVEL))
            var s = at(sk, SkillMath.MAX_LEVEL)
            SkillTree.of(sk).forEach { n -> repeat(n.maxRank) { s = s.withNode(n.id) } }
            var progress = true
            while (progress) {
                progress = false
                SkillTree.of(sk, 2).forEach { n -> if (s.canUnlock(n)) { s = s.withNode(n.id); progress = true } }
            }
            assertTrue(sk.name, SkillTree.of(sk, 2).all { s.rank(it.id) == it.maxRank })
        }
    }

    @Test fun pointPoolsAreSeparate() {
        var s = at(Skill.MINING, 60)
        assertEquals(49, s.availablePoints(Skill.MINING, 1))
        assertEquals(10, s.availablePoints(Skill.MINING, 2))
        assertEquals(59, s.freePoints(Skill.MINING))
        val root = SkillTree.node("mine_ii_eff")!!
        // bez vrcholu prvního stromu je Strom II zamčený
        assertEquals(SkillState.NodeStatus.LOCKED, s.status(root))
        repeat(5) { s = s.withNode("mine_eff") }; repeat(5) { s = s.withNode("mine_eff2") }; s = s.withNode("mine_master")
        assertEquals(SkillState.NodeStatus.AVAILABLE, s.status(root))
        s = s.withNode(root.id)
        assertEquals(8, s.availablePoints(Skill.MINING, 2))
        assertEquals(49 - 5 - 10 - 5, s.availablePoints(Skill.MINING, 1))
        // na Lv 50 je kořen jen nízký level
        val low = at(Skill.MINING, 50).withNode("mine_master")
        assertEquals(SkillState.NodeStatus.LOW_LEVEL, low.status(root))
    }

    @Test fun effectsOfSecondTreeApply() {
        var s = at(Skill.LOGGING, 100)
        val before = s.efficiencyBonus(Skill.LOGGING)
        s = s.withNode("log_master").withNode("log_ii_eff")
        assertEquals(before + 0.50 + 0.15, s.efficiencyBonus(Skill.LOGGING), 1e-9)
        s = s.withNode("log_ii_xp")
        assertTrue(s.treeXp(Skill.LOGGING) >= 0.25 + 0.30 - 1e-9)
    }

    @Test fun multiOverHundredRollsTriple() {
        val rng = Random(4)
        assertEquals(2, SkillMath.rollDouble(1.0, rng))
        val rolls = (1..10_000).map { SkillMath.rollDouble(1.5, rng) }
        assertTrue(rolls.all { it == 2 || it == 3 })
        val triples = rolls.count { it == 3 }
        assertTrue("$triples", triples in 4500..5500)
        assertTrue((1..2000).all { SkillMath.rollDouble(5.0, rng) == 3 })   // strop: nejvýš trojitý
    }

    @Test fun growthCapRaised() {
        var s = at(Skill.HARVESTING, 200)
        SkillTree.all(Skill.HARVESTING).forEach { n -> repeat(n.maxRank) { s = s.withNode(n.id) } }
        assertEquals(0.85, s.growthSpeedup, 1e-9)
    }
}
