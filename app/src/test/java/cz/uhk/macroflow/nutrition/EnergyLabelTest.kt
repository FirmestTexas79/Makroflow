package cz.uhk.macroflow.nutrition

import cz.uhk.macroflow.energy.FoodEnergy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nesmyslná energie z etikety se nahradí makry (docs/adr/0167). */
class EnergyLabelTest {

    @Test fun racioCorniesSeNepocitaJako20Kcal() {
        // skutečný zápis: 65 g, B 5,9 · S 48 · T 2,5 · vláknina 4, „etiketa“ 81,6 kJ
        assertFalse(FoodEnergy.labelPlausible(81.6f, 5.9f, 48f, 2.5f, 4f))
        val kcal = FoodEnergy.kcalPreferLabel(81.6f, 5.9f, 48f, 2.5f, 4f)
        assertTrue("kcal $kcal", kcal in 230.0..260.0)
    }

    @Test fun beznaEtiketaPlati() {
        assertTrue(FoodEnergy.labelPlausible(925f, 0f, 55f, 0f))            // Monster 500 ml
        assertEquals(925.0 / FoodEnergy.KJ_PER_KCAL, FoodEnergy.kcalPreferLabel(925f, 0f, 55f, 0f), 0.01)
        assertTrue(FoodEnergy.labelPlausible(900f, 0f, 4f, 0f))              // pivo – alkohol nad makry
        assertTrue(FoodEnergy.labelPlausible(10f, 0f, 0f, 0f))               // nápoj bez maker se nehodnotí
    }

    @Test fun zKjAKcalSeVezmeTaSpravna() {
        // OFF: kJ pole 125 (chyba), kcal 380 → 1590 kJ
        val best = FoodEnergy.bestLabelKj(listOf(125.0, 380 * 4.184), 9.1f, 73.9f, 3.9f, 6f)
        assertEquals(380 * 4.184, best!!, 0.01)
        assertNull(FoodEnergy.bestLabelKj(listOf(125.0, null), 9.1f, 73.9f, 3.9f, 6f))
    }
}
