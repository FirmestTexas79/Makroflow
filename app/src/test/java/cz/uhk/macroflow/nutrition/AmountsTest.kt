package cz.uhk.macroflow.nutrition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Výchozí množství podle balení a rychlé volby (docs/adr/0165). */
class AmountsTest {

    @Test fun baleniZTextu() {
        assertEquals(140f to false, Amounts.parseQuantity("140 g"))
        assertEquals(125f to false, Amounts.parseQuantity("4 x 125 g"))       // multipack = jeden kus
        assertEquals(500f to true, Amounts.parseQuantity("0,5 l"))
        assertEquals(330f to true, Amounts.parseQuantity("33 cl"))
        assertEquals(1000f to false, Amounts.parseQuantity("1kg"))
        assertNull(Amounts.parseQuantity("1 ks"))
        assertNull(Amounts.parseQuantity(null))
        assertNull(Amounts.parseQuantity("25 kg"))                            // pytel není balení na jedno jídlo
    }

    @Test fun vychoziMnozstvi() {
        assertEquals(140f, Amounts.default(140f, liquid = false, portionG = 100f))   // jogurt – celé balení
        assertEquals(100f, Amounts.default(1000f, liquid = true, portionG = 250f))   // mléko 1 l – 100 ml
        assertEquals(30f, Amounts.default(1000f, liquid = false, portionG = 30f))    // vločky 1 kg – porce
        assertEquals(100f, Amounts.default(500f, liquid = false, portionG = null))   // velké balení bez porce
        assertEquals(100f, Amounts.default(null, liquid = false, portionG = null))
    }

    @Test fun volbyPodleDruhu() {
        val yog = Amounts.presets(FoodCategory.DAIRY, "g", 140f)
        assertEquals(listOf("balení 140 g", "50 g", "100 g", "250 g", "500 g"), yog.map { it.label })
        assertEquals(listOf("50 ml", "100 ml", "250 ml", "500 ml"), Amounts.presets(FoodCategory.DAIRY, "ml", 1000f).filter { !it.label.startsWith("balení") }.map { it.label })
        assertEquals(listOf(5f, 10f, 20f, 30f), Amounts.presets(FoodCategory.FATS, "g", null).map { it.amount })
        assertEquals(listOf(20f, 30f, 50f, 100f), Amounts.presets(FoodCategory.NUTS, "g", 100f).map { it.amount })   // balení = volba → bez duplicity
    }

    @Test fun tekutinyVMl() {
        assertEquals("ml", Amounts.unitFor("Mléko polotučné"))
        assertEquals("ml", Amounts.unitFor("Kefírové mléko"))
        assertEquals("ml", Amounts.unitFor("Ovesný nápoj"))
        assertEquals("ml", Amounts.unitFor("Jogurt", "1 l"))
        assertEquals("g", Amounts.unitFor("Mléčná čokoláda"))
        assertEquals("g", Amounts.unitFor("Sušené mléko"))
        assertEquals("g", Amounts.unitFor("Skyr vanilla"))
    }

    @Test fun katalogBaleniJakoVychozi() {
        val f = FoodCatalog.Food(1, "Skyr", "Milko", null, true, 60f, 11f, 4f, 0.2f, null, null, null, null, null, 100f, "porce",
            packageG = 130f, liquid = false)
        assertEquals("130g", FoodCatalog.toSnack(f).weight)
        val milk = f.copy(name = "Mléko", packageG = 1000f, liquid = true)
        assertEquals("100ml", FoodCatalog.toSnack(milk).weight)
    }

    @Test fun lastAmountOfferedOnlyWhenDifferent() {
        org.junit.Assert.assertEquals(65f, Amounts.lastPreset(65f, 100f)!!, 0.001f)
        org.junit.Assert.assertNull(Amounts.lastPreset(100f, 100f))
        org.junit.Assert.assertNull(Amounts.lastPreset(null, 100f))
        org.junit.Assert.assertNull(Amounts.lastPreset(0f, 100f))
    }
}
