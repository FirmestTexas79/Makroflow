package cz.uhk.macroflow.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LocalStateTest {
    @Test fun `hodnoty se vrati ve stejnem typu`() {
        val all = mapOf<String, Any>("b" to true, "i" to 7, "l" to 1798574652206L, "maleLong" to 3L, "f" to 0.25f,
            "s" to "Výheň \"1\"\n", "S" to setOf("a", "ž"), "prazdne" to emptySet<String>(), "tecka.v klici" to "")
        val back = LocalState.decode(JSONObject(LocalState.encode(all).toString()))
        assertEquals(all, back)
        all.forEach { (k, v) -> if (v !is Set<*>) assertEquals(k, v.javaClass, back.getValue(k).javaClass) }
    }

    @Test fun `poskozeny zaznam se preskoci`() {
        assertEquals(mapOf<String, Any>("a" to 1), LocalState.decode(JSONObject("""{"a":["i",1],"x":"nesmysl","y":["?",1]}""")))
    }

    @Test fun `klic hodinek a nastaveni telefonu se nezalohuji ani nemazou`() {
        assertFalse("WearablePrefs" in LocalState.PREFS)
        assertFalse("SettingsPrefs" in LocalState.PREFS)
    }
}
