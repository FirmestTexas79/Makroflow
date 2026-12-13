package cz.uhk.macroflow.widget

import cz.uhk.macroflow.pokemon.PokemonLevelCalc
import org.junit.Assert.assertEquals
import org.junit.Test

class PartnerWidgetModelTest {
    @Test fun herniCastVypnutaABezPartaka() {
        assertEquals(PartnerWidgetModel.Mode.GAME_OFF, PartnerWidgetModel.build(false, "IGNAROTH", 30, 0).mode)
        assertEquals(PartnerWidgetModel.Mode.NO_PARTNER, PartnerWidgetModel.build(true, null, 1, 0).mode)
    }

    @Test fun levelAPostup() {
        val start = PokemonLevelCalc.xpForLevel(10)
        val next = PokemonLevelCalc.xpForLevel(11)
        val s = PartnerWidgetModel.build(true, "IGNAROTH", 10, start + (next - start) / 2)
        assertEquals("Ignaroth", s.title)
        assertEquals("Lv 10", s.levelText)
        assertEquals(0.5f, s.progress, 0.01f)
        // chycený s levelem z divočiny a XP 0 – postup od začátku levelu, ne záporný
        assertEquals(0f, PartnerWidgetModel.build(true, "X", 10, 0).progress, 0.001f)
        assertEquals("nejvyšší level", PartnerWidgetModel.build(true, "X", PokemonLevelCalc.MAX_LEVEL, 0).sub)
    }
}
