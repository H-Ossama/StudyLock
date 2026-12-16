package com.deutschlock.app

import com.deutschlock.app.usage.UsageDisplay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageDisplayTest {

    @Test
    fun `hero never shows a negative remaining time`() {
        assertEquals("59 min over the limit", UsageDisplay.heroPrimary(119, 60))
        assertEquals("Limit reached", UsageDisplay.heroPrimary(60, 60))
        assertEquals("41 min left", UsageDisplay.heroPrimary(19, 60))
        assertEquals("No limits yet", UsageDisplay.heroPrimary(0, 0))
    }

    @Test
    fun `percent is uncapped so over-limit shows`() {
        assertEquals(198, UsageDisplay.percentOfLimit(119, 60))
        assertEquals(100, UsageDisplay.percentOfLimit(60, 60))
        assertEquals(50, UsageDisplay.percentOfLimit(30, 60))
        assertEquals(0, UsageDisplay.percentOfLimit(0, 0))
    }

    @Test
    fun `over limit detection respects the boundary`() {
        assertTrue(UsageDisplay.isOver(61, 60))
        assertFalse(UsageDisplay.isOver(60, 60))
        assertFalse(UsageDisplay.isOver(0, 0))
    }

    @Test
    fun `app status explains the state and the next action`() {
        assertEquals(
            "Over by 59 min - pass a quiz for 15 min more",
            UsageDisplay.appStatus(119, 60, unlocked = false, unlockMinutesLeft = 0, unlockGrantMinutes = 15),
        )
        assertEquals(
            "Limit reached - pass a quiz for 15 min more",
            UsageDisplay.appStatus(60, 60, unlocked = false, unlockMinutesLeft = 0, unlockGrantMinutes = 15),
        )
        assertEquals(
            "30 min left today",
            UsageDisplay.appStatus(30, 60, unlocked = false, unlockMinutesLeft = 0, unlockGrantMinutes = 15),
        )
        assertEquals(
            "Unlocked - 12 min left, then it locks again",
            UsageDisplay.appStatus(119, 60, unlocked = true, unlockMinutesLeft = 12, unlockGrantMinutes = 15),
        )
    }
}
