package cz.uhk.macroflow.pokemon.skills.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Oznámení v celé aplikaci (docs/adr/0197): ikona z emoji na začátku a druh podle textu. */
class ToastTextTest {
    @Test fun emojiNaZacatkuJdeDoDlazdice() {
        assertEquals("✅" to "Kód uplatněn!", ToastText.splitIcon("✅ Kód uplatněn!"))
        assertEquals("🎁" to "Přidáno 5× Makroball!", ToastText.splitIcon("🎁 Přidáno 5× Makroball!"))
        assertEquals("⚗️" to "Kotel mezitím vařil", ToastText.splitIcon("⚗️ Kotel mezitím vařil"))
        assertNull(ToastText.splitIcon("Uloženo!").first)
        assertNull(ToastText.splitIcon("+15 makro penízků").first)
        assertEquals("Kód zkopírován", ToastText.splitIcon("Kód zkopírován").second)
    }

    @Test fun druhPodleTextu() {
        assertEquals(GameToast.Kind.ERROR, ToastText.guess("Produkt 123 se nepodařilo dohledat"))
        assertEquals(GameToast.Kind.ERROR, ToastText.guess("Pojmenuj jídlo"))
        assertEquals(GameToast.Kind.OK, ToastText.guess("Šablona „Snídaně“ uložena"))
        assertEquals(GameToast.Kind.OK, ToastText.guess("Kód zkopírován"))
        assertEquals(GameToast.Kind.RECORD, ToastText.guess("🏆 Úspěch odemčen: První trénink"))
        assertEquals(GameToast.Kind.INFO, ToastText.guess("Změníš po dokončení série"))
    }
}
