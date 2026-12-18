package cz.uhk.macroflow.energy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rozpad cíle kalorií „Jak jsem to spočítal“ (docs/adr/0202). */
class CalorieExplainTest {

    private val samuel = Person(weightKg = 82.0, heightCm = 182.0, ageYears = 23, sex = Sex.MALE)

    private fun input(goal: Goal, factor: Double = 1.0, adaptive: CalorieExplain.Adaptive? = null,
                      exercises: List<Exercise> = listOf(Exercise.Strength(StrengthKind.PUSH, 60.0)),
                      loopPct: Double = 0.0, person: Person = samuel): CalorieExplain.Input {
        val t = MacroPlanner.plan(person, goal, Diet.BALANCED, Lifestyle.SEDENTARY, 8000, exercises, factor)
        return CalorieExplain.Input(person, goal, Lifestyle.SEDENTARY, exercises, t.expenditure, stepsRecorded = 3200,
            isToday = true, finalTargetKcal = t.kcal * (1 + loopPct), adaptive = adaptive)
    }

    private fun List<CalorieExplain.Row>.kcal(label: String) = first { it.label == label }.kcal

    @Test fun `soucty v tabulce vzdy sedi`() {
        listOf(Goal.CUT, Goal.MAINTAIN, Goal.BULK).forEach { g ->
            listOf(0.9, 1.0, 1.07).forEach { k ->
                val a = CalorieExplain.Adaptive(ok = k != 1.0, factor = k, weighIns = 20, loggedDays = 24, weightChangeKgPerWeek = -0.4)
                listOf(0.0, 0.05).forEach { loop ->
                    val rows = CalorieExplain.explain(input(g, k, a, loopPct = loop))
                    val parts = rows.filter { it.kind == CalorieExplain.Kind.PART }.sumOf { it.kcal }
                    assertEquals(parts, rows.kcal("Výdej podle rovnic"))
                    assertEquals(rows.kcal("Výdej podle rovnic") + rows.kcal("Korekce podle tvých dat"), rows.kcal("Tvůj výdej"))
                    val after = rows.dropWhile { it.label != "Tvůj výdej" }.drop(1)
                    assertEquals(rows.kcal("Tvůj výdej") + after.filter { it.kind == CalorieExplain.Kind.ADJUST }.sumOf { it.kcal },
                        rows.kcal("Denní cíl"))
                }
            }
        }
    }

    @Test fun `cil odpovida planovaci a udrzovani je bez rozdilu`() {
        val i = input(Goal.MAINTAIN)
        val rows = CalorieExplain.explain(i)
        assertEquals(0, rows.kcal("Udržování"))
        assertEquals(rows.kcal("Tvůj výdej"), rows.kcal("Denní cíl"))
        val cut = CalorieExplain.explain(input(Goal.CUT))
        assertTrue(cut.kcal("Hubnutí") < -300)
        assertTrue(cut.first { it.label == "Hubnutí" }.note.contains("0,5 % váhy týdně"))
    }

    @Test fun `udrzovani je nula pro jakoukoli postavu (zaokrouhleni)`() {
        var w = 55.0
        while (w < 110.0) {
            listOf(160.0, 171.5, 175.0, 188.3).forEach { h ->
                val p = Person(weightKg = w, heightCm = h, ageYears = 22, sex = Sex.MALE)
                val rows = CalorieExplain.explain(input(Goal.MAINTAIN, person = p))
                assertEquals("váha $w, výška $h", 0, rows.kcal("Udržování"))
                val k = CalorieExplain.Adaptive(ok = true, factor = 1.043, weighIns = 20, loggedDays = 24, weightChangeKgPerWeek = 0.1)
                assertEquals("korekce, váha $w", 0, CalorieExplain.explain(input(Goal.MAINTAIN, 1.043, k, person = p)).kcal("Udržování"))
            }
            w += 0.37
        }
    }

    @Test fun `zaokrouhleni slozek dava zaokrouhleny soucet`() {
        assertEquals(2, CalorieExplain.roundToSum(listOf(0.6, 0.6, 0.6)).sum())
        assertEquals(listOf(1740, 261, 99, 0, 232), CalorieExplain.roundToSum(listOf(1739.4, 260.9, 99.4, 0.0, 232.2)))
    }

    @Test fun `korekce jen kdyz je dost dat`() {
        val few = CalorieExplain.Adaptive(ok = false, factor = 1.0, weighIns = 3, loggedDays = 6, weightChangeKgPerWeek = null)
        val rows = CalorieExplain.explain(input(Goal.CUT, adaptive = few))
        assertEquals(0, rows.kcal("Korekce podle tvých dat"))
        assertTrue(rows.first { it.label == "Korekce podle tvých dat" }.note.contains("máš 3"))
        val more = CalorieExplain.Adaptive(ok = true, factor = 0.94, weighIns = 21, loggedDays = 25, weightChangeKgPerWeek = -0.31)
        val r2 = CalorieExplain.explain(input(Goal.CUT, 0.94, more))
        assertTrue(r2.kcal("Korekce podle tvých dat") < -100)
        val note = r2.first { it.label == "Korekce podle tvých dat" }.note
        assertTrue(note, note.contains("o 6 % míň") && note.contains("−0,31 kg"))
    }

    @Test fun `uprava podle formy ma vlastni radek`() {
        val rows = CalorieExplain.explain(input(Goal.CUT, loopPct = 0.05))
        assertTrue(rows.any { it.label == "Úprava podle formy" && it.kcal > 50 })
        assertTrue(CalorieExplain.explain(input(Goal.CUT)).none { it.label == "Úprava podle formy" })
    }

    @Test fun `popisky treninku a kroku`() {
        assertEquals("Dnes bez tréninku", CalorieExplain.exerciseNote(emptyList()))
        assertEquals("Posilování (tlaky) 60 min, Běh 8 km/h 30 min – jen výdej nad klid",
            CalorieExplain.exerciseNote(listOf(Exercise.Strength(StrengthKind.PUSH, 60.0), Exercise.Run(8.0, 30.0))))
        assertEquals("Odhad na celý den 8\u00A0000 kroků (zatím nachozeno 3\u00A0200)", CalorieExplain.stepsNote(8000, 3200, true))
        assertEquals("6\u00A0000 kroků – den bez záznamu, použit odhad", CalorieExplain.stepsNote(6000, null, false))
    }

    @Test fun `deficit omezeny podlahou`() {
        // malý lehký člověk: deficit by šel pod bazál
        val small = Person(weightKg = 48.0, heightCm = 158.0, ageYears = 30, sex = Sex.FEMALE)
        val rows = CalorieExplain.explain(input(Goal.CUT, exercises = emptyList(), person = small))
        val note = rows.first { it.label == "Hubnutí" }.note
        assertTrue(note, note.contains("Tempo"))
    }
}
