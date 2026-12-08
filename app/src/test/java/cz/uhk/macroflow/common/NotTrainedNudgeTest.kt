package cz.uhk.macroflow.common

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Večerní „Ještě jsi necvičil“ jen v silový den „během dne“ bez odcvičené série (docs/adr/0154). */
class NotTrainedNudgeTest {
    @Test fun treninkBehemDneBezSerie() = assertTrue(ReminderSchedule.notTrainedNudge("push", null, false, 0))
    @Test fun volnoNic() { assertFalse(ReminderSchedule.notTrainedNudge("rest", null, false, 0)); assertFalse(ReminderSchedule.notTrainedNudge(null, null, false, 0)) }
    @Test fun pevnyCasMaVlastniPripominky() = assertFalse(ReminderSchedule.notTrainedNudge("legs", "17:30", false, 0))
    @Test fun uzOdcviceno() = assertFalse(ReminderSchedule.notTrainedNudge("pull", null, false, 3))
    @Test fun rychlyTreninkDnes() = assertFalse(ReminderSchedule.notTrainedNudge("full", null, true, 0))
    @Test fun vecerniCas() {
        val m = Reminder.NOT_TRAINED.defaultMinutes!!
        assertTrue(m in 17 * 60..21 * 60)
    }
}
