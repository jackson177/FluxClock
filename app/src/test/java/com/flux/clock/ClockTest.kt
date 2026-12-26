package com.flux.clock

import com.flux.clock.data.*
import com.flux.clock.ui.*
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class ClockTest {
    private val friday = ZonedDateTime.parse("2026-12-25T07:00:00+03:00[Asia/Baghdad]")
    private val wake = Alarm(1, 7, 0, "Wake", Days.WEEKDAYS, true)

    @Test fun weekdaysSkipWeekendAndPastTime() {
        assertEquals(friday.plusDays(3), wake.nextTrigger(friday))
        assertEquals(friday, wake.nextTrigger(friday.minusSeconds(1)))
    }

    @Test fun skipNextWeekday() {
        assertEquals(friday.plusDays(3), wake.copy(skip = friday.toLocalDate().toEpochDay())
            .nextTrigger(friday.minusHours(1)))
    }

    @Test fun oneOffRollsOver() {
        assertEquals(friday.plusDays(1), wake.copy(days = 0).nextTrigger(friday))
    }

    @Test fun countdownAndPause() {
        val timer = Countdown(1, "Tea", 60000, 80000)
        assertEquals("00:01", hms(timer.remaining(79999)))
        assertEquals("00:00", hms(timer.remaining(80000)))
        assertEquals(0L, timer.remaining(90000))
        assertEquals(500L, timer.copy(end = 0, left = 500).remaining(100000))
    }

    @Test fun tabsFillOnlyUnderPill() {
        assertFalse(coversTab(.53f, 1, 96f))
        assertTrue(coversTab(.8f, 1, 96f))
        assertTrue(coversTab(3f, 3, 96f))
        assertFalse(coversTab(2.5f, 2, 72f))
    }
}
