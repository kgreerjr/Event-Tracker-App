//============================================================================
// Name        : InputValidatorTest.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : JUnit tests for every rule in InputValidator, including the
//               edges right at each length limit
//============================================================================

package com.example.greereventtracker.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class InputValidatorTest {

    // builds a string of one character repeated, for the length limit tests
    private static String repeat(char c, int count) {
        return new String(new char[count]).replace('\0', c);
    }

    // test that usernames inside the rules pass
    @Test
    public void goodUsernamesPass() {
        assertEquals(ValidationResult.VALID, InputValidator.validateUsername("kenny"));
        assertEquals(ValidationResult.VALID, InputValidator.validateUsername("k.greer_jr-9"));
        assertEquals(ValidationResult.VALID, InputValidator.validateUsername(repeat('a', 3)));
        assertEquals(ValidationResult.VALID, InputValidator.validateUsername(repeat('a', 30)));
    }

    // test that usernames that are blank, too short, or too long are caught
    @Test
    public void usernameLengthIsChecked() {
        assertEquals(ValidationResult.USERNAME_EMPTY, InputValidator.validateUsername(""));
        assertEquals(ValidationResult.USERNAME_EMPTY, InputValidator.validateUsername(null));
        assertEquals(ValidationResult.USERNAME_LENGTH, InputValidator.validateUsername("ab"));
        assertEquals(ValidationResult.USERNAME_LENGTH, InputValidator.validateUsername(repeat('a', 31)));
    }

    // test that spaces, quotes, and other symbols are kept out of usernames
    @Test
    public void usernameCharactersAreChecked() {
        assertEquals(ValidationResult.USERNAME_CHARACTERS, InputValidator.validateUsername("ken ny"));
        assertEquals(ValidationResult.USERNAME_CHARACTERS, InputValidator.validateUsername("ken'ny"));
        assertEquals(ValidationResult.USERNAME_CHARACTERS, InputValidator.validateUsername("<script>"));
    }

    // test that the password length limits sit exactly at 15 and 64
    @Test
    public void passwordLengthEdges() {
        assertEquals(ValidationResult.PASSWORD_LENGTH,
                InputValidator.validateNewPassword("kenny", repeat('x', 14).toCharArray()));
        assertEquals(ValidationResult.VALID,
                InputValidator.validateNewPassword("kenny", repeat('x', 15).toCharArray()));
        assertEquals(ValidationResult.VALID,
                InputValidator.validateNewPassword("kenny", repeat('x', 64).toCharArray()));
        assertEquals(ValidationResult.PASSWORD_LENGTH,
                InputValidator.validateNewPassword("kenny", repeat('x', 65).toCharArray()));
    }

    // test that a passphrase with spaces is allowed and not trimmed
    @Test
    public void passphraseWithSpacesIsAllowed() {
        assertEquals(ValidationResult.VALID,
                InputValidator.validateNewPassword("kenny", " my event tracker app ".toCharArray()));
    }

    // test that the password can't be the username in any capitalization
    @Test
    public void passwordCantBeUsername() {
        assertEquals(ValidationResult.PASSWORD_MATCHES_USERNAME,
                InputValidator.validateNewPassword("kenny.greer.2026", "Kenny.Greer.2026".toCharArray()));
    }

    // test that a complete event passes
    @Test
    public void goodEventPasses() {
        assertEquals(ValidationResult.VALID,
                InputValidator.validateEvent("Dentist", "2026-11-20", "09:30", ""));
    }

    // test that the event name is required and capped at 50
    @Test
    public void eventNameIsChecked() {
        assertEquals(ValidationResult.EVENT_NAME_EMPTY,
                InputValidator.validateEvent("   ", "2026-11-20", "09:30", ""));
        assertEquals(ValidationResult.VALID,
                InputValidator.validateEvent(repeat('n', 50), "2026-11-20", "09:30", ""));
        assertEquals(ValidationResult.EVENT_NAME_LENGTH,
                InputValidator.validateEvent(repeat('n', 51), "2026-11-20", "09:30", ""));
    }

    // test that details are optional but capped at 500
    @Test
    public void eventDetailsAreCapped() {
        assertEquals(ValidationResult.VALID,
                InputValidator.validateEvent("Dentist", "2026-11-20", "09:30", null));
        assertEquals(ValidationResult.EVENT_DETAILS_LENGTH,
                InputValidator.validateEvent("Dentist", "2026-11-20", "09:30", repeat('d', 501)));
    }

    // test that a date has to be a real calendar date, not just ten characters
    @Test
    public void eventDateMustBeReal() {
        assertTrue(InputValidator.isStoredDate("2028-02-29"));
        assertFalse(InputValidator.isStoredDate("2026-02-30"));
        assertFalse(InputValidator.isStoredDate("2026-13-01"));
        assertFalse(InputValidator.isStoredDate("11/20/2026"));
        assertFalse(InputValidator.isStoredDate(""));
        assertEquals(ValidationResult.EVENT_DATE_INVALID,
                InputValidator.validateEvent("Dentist", "", "09:30", ""));
    }

    // test that a time has to be a real 24 hour time
    @Test
    public void eventTimeMustBeReal() {
        assertTrue(InputValidator.isStoredTime("00:00"));
        assertTrue(InputValidator.isStoredTime("23:59"));
        assertFalse(InputValidator.isStoredTime("24:00"));
        assertFalse(InputValidator.isStoredTime("9:30"));
        assertEquals(ValidationResult.EVENT_TIME_INVALID,
                InputValidator.validateEvent("Dentist", "2026-11-20", "", ""));
    }

    // test that formatted phone numbers get cleaned down to digits
    @Test
    public void phoneNumbersAreCleaned() {
        assertEquals("5551234567", InputValidator.normalizePhone("(555) 123-4567"));
        assertEquals("5551234567", InputValidator.normalizePhone("555.123.4567"));
        assertEquals("+447911123456", InputValidator.normalizePhone("+44 7911 123456"));
        assertEquals("", InputValidator.normalizePhone("   "));
    }

    // test that numbers too short, too long, or with letters are refused
    @Test
    public void badPhoneNumbersAreRefused() {
        assertNull(InputValidator.normalizePhone("555-1234"));
        assertNull(InputValidator.normalizePhone("1234567890123456"));
        assertNull(InputValidator.normalizePhone("555-CALL-NOW"));
        assertEquals(ValidationResult.PHONE_INVALID, InputValidator.validatePhone("555-1234"));
        assertEquals(ValidationResult.VALID, InputValidator.validatePhone(""));
    }
}
