package cz.uhk.macroflow.profile

import cz.uhk.macroflow.data.UserProfileEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileSetupTest {
    @Test
    fun missingOrDefaultProfileNeedsSetup() {
        assertTrue(ProfileSetup.looksDefault(null))
        assertTrue(ProfileSetup.looksDefault(UserProfileEntity()))
        assertTrue(ProfileSetup.looksDefault(UserProfileEntity(dietType = "KETO", stepGoal = 9000)))
    }

    @Test
    fun anyBodyValueOrGoalCountsAsFilled() {
        assertFalse(ProfileSetup.looksDefault(UserProfileEntity(weight = 70.0)))
        assertFalse(ProfileSetup.looksDefault(UserProfileEntity(goal = "CUT")))
        assertFalse(ProfileSetup.looksDefault(UserProfileEntity(gender = "female")))
    }
}
