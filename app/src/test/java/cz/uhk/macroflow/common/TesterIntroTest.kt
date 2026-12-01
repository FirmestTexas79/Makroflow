package cz.uhk.macroflow.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Úvod pro testery (docs/adr/0136). */
class TesterIntroTest {

    private fun drawable(name: String): Boolean {
        val rel = "src/main/res/drawable/$name.png"
        return listOf(File(rel), File("app/$rel")).any { it.exists() }
    }

    @Test fun pagesAreShortAndComplete() {
        val pages = TesterIntroPages.PAGES
        assertEquals(6, pages.size)
        pages.forEach { p ->
            assertTrue(p.title, p.title.length <= 24)
            assertTrue(p.title, p.lead.length in 20..200)
            assertTrue(p.title, p.bullets.size in 2..5)
            assertTrue(p.title, p.bullets.all { it.length <= 80 })
            assertTrue(p.title, p.sprites.size in 1..3)
            p.sprites.forEach { assertTrue("${p.title}: $it", drawable(it)) }
        }
        assertEquals(pages.size, pages.map { it.title }.toSet().size)
    }

    @Test fun showsOncePerVersion() {
        assertTrue(TesterIntroPages.shouldShow(0))
        assertFalse(TesterIntroPages.shouldShow(TesterIntroPages.VERSION))
    }
}
