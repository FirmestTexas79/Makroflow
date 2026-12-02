package cz.uhk.macroflow.pokemon.skills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Obchod Sarie (docs/adr/0142). */
class SariaTradeTest {

    @Test fun lotsOfferSmallStepsAndAll() {
        assertEquals(emptyList<Int>(), SariaTrade.lots(0))
        assertEquals(listOf(1), SariaTrade.lots(1))
        assertEquals(listOf(1, 7), SariaTrade.lots(7))
        assertEquals(listOf(1, 10), SariaTrade.lots(10))
        assertEquals(listOf(1, 10, 50, 230), SariaTrade.lots(230))
    }

    @Test fun rarerResourcePaysMoreAndShardsAreNotBought() {
        val p = SariaTrade.BUYBACK.toMap()
        assertEquals(Archaeology.COIN_VALUE, p[Resource.DIG_COIN])
        assertTrue(p.getValue(Resource.DIG_BONE) < p.getValue(Resource.DIG_VERTEBRA))
        assertTrue(p.getValue(Resource.DIG_VERTEBRA) < p.getValue(Resource.DIG_AMBER))
        assertEquals(0, SariaTrade.price(Resource.DIG_SHARD))
    }

    @Test fun coinPaymentMirrorsShardPrice() {
        assertEquals(300, SariaTrade.coinPrice(Archaeology.CRATE_COSTS.first()))
        assertEquals(SariaTrade.Tab.entries.size, SariaTrade.Tab.entries.map { it.label }.toSet().size)
    }
}
