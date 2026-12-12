//============================================================================
// Name        : EventFormatTest.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : JUnit tests for the stored and display date and time formats
//============================================================================

package com.example.greereventtracker.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.greereventtracker.security.InputValidator;

import org.junit.Test;

public class EventFormatTest {

    // test that picker values become the stored format, including the zero based month
    @Test
    public void pickerValuesBecomeStoredFormat() {
        assertEquals("2026-01-05", EventFormat.toStoredDate(2026, 0, 5));
        assertEquals("07:05", EventFormat.toStoredTime(7, 5));
    }

    // test that the stored date reads as MM/DD/YYYY
    @Test
    public void storedDateDisplaysAsUsDate() {
        assertEquals("11/20/2026", EventFormat.toDisplayDate("2026-11-20"));
    }

    // test that midnight, noon, and afternoon times all display the way a clock reads
    @Test
    public void storedTimeDisplaysAsClockTime() {
        assertEquals("12:05 AM", EventFormat.toDisplayTime("00:05"));
        assertEquals("12:00 PM", EventFormat.toDisplayTime("12:00"));
        assertEquals("1:30 PM", EventFormat.toDisplayTime("13:30"));
        assertEquals("9:00 AM", EventFormat.toDisplayTime("09:00"));
    }

    // test that a bad stored time comes back as is instead of crashing, version 1.0 threw here
    @Test
    public void badStoredTimeDoesntCrash() {
        assertEquals("ab:cd", EventFormat.toDisplayTime("ab:cd"));
        assertEquals("", EventFormat.toDisplayDate(""));
    }

    // test that today comes back in the same format the reminders compare against
    @Test
    public void todayIsInStoredFormat() {
        assertTrue(InputValidator.isStoredDate(EventFormat.today()));
    }
}
