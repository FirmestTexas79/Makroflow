package cz.uhk.macroflow.pokemon.species

import cz.uhk.macroflow.pokemon.Ability
import cz.uhk.macroflow.pokemon.BattleEngine
import cz.uhk.macroflow.pokemon.BattleFactory
import cz.uhk.macroflow.pokemon.BattleXp
import cz.uhk.macroflow.pokemon.MakromonType
import cz.uhk.macroflow.pokemon.Moves
import cz.uhk.macroflow.pokemon.PokemonLevelCalc
import cz.uhk.macroflow.pokemon.Rarity
import cz.uhk.macroflow.pokemon.evolution.MoveLearning
import cz.uhk.macroflow.pokemon.evolution.MovesetMigration
import cz.uhk.macroflow.pokemon.wild.MovePool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Vyvážení Makromonů (docs/adr/0176): roadmapy útoků, typy, schopnosti, rychlost a zkušenosti. */
class BalanceTest {

    private val playable = SpeciesRegistry.PLAYABLE

    @Test fun `kazdy druh ma roadmapu se 2 az 3 startovnimi utoky a utokem sveho typu na prvnim miste`() {
        playable.forEach { sp ->
            val road = Learnsets.of(sp.id)
            assertTrue(sp.id, road.isNotEmpty())
            val start = road.filter { it.level <= 1 }.map { Moves.get(it.move) }
            assertTrue("${sp.id}: ${start.size} startovních", start.size in 2..3)
            assertTrue("${sp.id}: první zraňuje", start.first().power > 0)
            assertTrue("${sp.id}: první je vlastního typu", start.first().type == sp.type || start.first().type == sp.type2)
            assertEquals(sp.id, road.map { it.level }, road.map { it.level }.sorted())
            assertTrue(sp.id, road.all { it.level in 1..PokemonLevelCalc.MAX_LEVEL && Moves.find(it.move) != null })
            assertEquals(sp.id, road.size, road.map { it.move }.distinct().size)
            // kdo se už nevyvíjí, učí se až do vysokých levelů
            if (sp.evolves == null) assertTrue("${sp.id} končí moc brzy", road.last().level >= 50)
        }
    }

    @Test fun `kazdy druh ma typ a schopnost`() {
        playable.forEach { assertTrue(it.id, it.type != null && it.ability != null) }
        assertEquals(MakromonType.ICE, SpeciesRegistry.byId("018")!!.type)
        assertEquals(MakromonType.FIGHTING, SpeciesRegistry.byId("006")!!.type2)
        assertEquals("049", SpeciesRegistry.byId("030")!!.evolves!!.to)
    }

    /** Kolik ran průměrně potřebuje nejlepší útok druhu na průměrného soupeře stejného levelu (normální účinnost). */
    private fun hitsToKo(id: String, level: Int): Double {
        val me = BattleEngine.initializeStatsForLevel(BattleFactory.createById(id), level)
        val base = BattleEngine.initializeStatsForLevel(BattleFactory.createById("012"), level)
            // průměrný soupeř: základ 75 HP a 75 obrany
            .copy(type2 = null, ability = null, maxHp = 2 * 75 * level / 100 + level + 10, defense = 2 * 75 * level / 100 + 5)
        val best = MovePool.pool(id, level).filter { it.power > 0 }.maxOf { mv ->
            // soupeř typu, na který je útok normálně účinný
            val dummy = base.copy(type = MakromonType.entries.first { BattleEngine.getTypeEffectiveness(mv.type, it) == 1f })
            (1..20).map { BattleEngine.damage(me, dummy, mv, mv.power, me.attack, dummy.defense, Random(it)) }.average() * mv.accuracy / 100.0
        }
        val dummy = base
        return dummy.maxHp / best
    }

    @Test fun `zadny konecny druh neni bezzubý ani nesmrtelny`() {
        val finals = playable.filter { it.evolves == null }
        for (level in listOf(30, 50, 80)) finals.forEach { sp ->
            val h = hitsToKo(sp.id, level)
            assertTrue("${sp.displayName} lv $level potřebuje ${"%.1f".format(h)} ran", h in 1.2..6.0)
        }
    }

    @Test fun `prvni tahne prednostni utok, pak rychlejsi`() {
        val quick = Moves.get("QUICK ATTACK"); val tackle = Moves.get("TACKLE")
        assertTrue(BattleEngine.firstMover(quick, 10f, tackle, 100f))
        assertFalse(BattleEngine.firstMover(tackle, 10f, tackle, 100f))
        assertTrue(BattleEngine.firstMover(tackle, 101f, tackle, 100f))
    }

    @Test fun `schopnosti a dva typy pusobi na poskozeni`() {
        val att = BattleEngine.initializeStatsForLevel(BattleFactory.createById("001"), 30)
        val ghostFloat = BattleEngine.initializeStatsForLevel(BattleFactory.createById("024"), 30)   // levitace
        assertEquals(0f, BattleEngine.effectiveness(MakromonType.GROUND, ghostFloat))
        // Gudwin (normální/bojový) – duch ho nezasáhne, psycho 2×
        val gud = BattleEngine.initializeStatsForLevel(BattleFactory.createById("030"), 30)
        assertEquals(0f, BattleEngine.effectiveness(MakromonType.GHOST, gud))
        assertEquals(2f, BattleEngine.effectiveness(MakromonType.PSYCHIC, gud))
        // tuk půlí oheň
        val ember = Moves.get("FLAMETHROWER")
        val plain = gud.copy(ability = null)
        val avg = { d: cz.uhk.macroflow.pokemon.Makromon -> (1..30).map { BattleEngine.damage(att, d, ember, ember.power, att.attack, d.defense, Random(it)) }.average() }
        assertTrue(avg(gud) < avg(plain) * 0.6)
        // pevnost: z plného HP přežije
        val rock = BattleEngine.initializeStatsForLevel(BattleFactory.createById("032"), 5).copy(type = MakromonType.NORMAL)
        val big = att.copy(attack = 9999)
        assertEquals(rock.maxHp - 1, BattleEngine.damage(big, rock, Moves.get("TACKLE"), 40, 9999, rock.defense))
        assertEquals(Ability.STURDY, rock.ability)
    }

    @Test fun `level az 80 a prvnich 50 beze zmeny`() {
        assertEquals(80, PokemonLevelCalc.MAX_LEVEL)
        assertEquals(186500, PokemonLevelCalc.xpForLevel(50))
        assertTrue((2..80).all { PokemonLevelCalc.xpForLevel(it) > PokemonLevelCalc.xpForLevel(it - 1) })
        assertEquals(80, PokemonLevelCalc.levelFromXp(Int.MAX_VALUE / 2))
    }

    @Test fun `silnejsi a vyssi soupeř da vic zkusenosti`() {
        assertTrue(BattleXp.forWin("003", 30, 30) > BattleXp.forWin("001", 30, 30))
        assertTrue(BattleXp.forWin("001", 30, 30) > BattleXp.forWin("001", 10, 30))
        assertTrue(BattleXp.forWin("001", 30, 20) > BattleXp.forWin("001", 30, 30))
        assertTrue(BattleXp.forWin("001", 20, 20, trainer = true) > BattleXp.forWin("001", 20, 20))
        assertTrue(BattleXp.forWin("001", 20, 20, rarity = Rarity.EPIC) > BattleXp.forWin("001", 20, 20))
        // začátek hry zůstává podobný jako dřív (~20 XP za Floriho lv 2)
        assertTrue(BattleXp.forWin("007", 2, 2) in 15..30)
    }

    @Test fun `povyseni nauci nove utoky do volnych mist`() {
        val r = MoveLearning.onLevelUp("001", 5, 13, listOf("EMBER", "SCRATCH"))
        assertEquals(listOf("EMBER", "SCRATCH", "SMOKESCREEN", "FLAME WHEEL"), r.moves)
        assertEquals(listOf("FIRE FANG"), r.waiting)
    }

    @Test fun `stara sada utoku se srovna s roadmapou`() {
        // Ignaroth lv 20 měl OUTRAGE z dřívějška – teď ho umí až na 64
        val m = MovesetMigration.migrate("003", 20, listOf("OUTRAGE", "EMBER"))
        assertFalse("OUTRAGE" in m)
        assertTrue("EMBER" in m)
        assertEquals(4, m.size)
        assertTrue(m.all { n -> MovePool.pool("003", 20).any { it.name == n } })
    }
}
