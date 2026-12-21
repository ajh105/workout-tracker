package com.workouttracker.app

import com.workouttracker.app.domain.parseDuration
import com.workouttracker.app.ui.components.formatDurationDigits
import org.junit.Assert.assertEquals
import org.junit.Test

class DurationInputTest {
    @Test
    fun digitsGetAColonAutomatically() {
        assertEquals("", formatDurationDigits(""))
        assertEquals("0:03", formatDurationDigits("3"))
        assertEquals("0:30", formatDurationDigits("30"))
        assertEquals("3:00", formatDurationDigits("300"))
        assertEquals("30:00", formatDurationDigits("3000"))
        assertEquals("13:59", formatDurationDigits("1359"))
        assertEquals("1:02:03", formatDurationDigits("10203"))
        // Backspace on "30:00" (deletes last char) → "3:00"
        assertEquals("3:00", formatDurationDigits("30:0"))
        // Typing after an existing time keeps going
        assertEquals("28:30", formatDurationDigits("2:83" + "0"))
        assertEquals(28 * 60 + 30, parseDuration(formatDurationDigits("2830")))
    }
}
