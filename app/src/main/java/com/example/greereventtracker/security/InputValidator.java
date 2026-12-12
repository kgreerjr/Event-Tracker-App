//============================================================================
// Name        : InputValidator.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : One place that decides what counts as good input. Version 1.0
//               only checked for blanks, trimmed passwords, allowed a four
//               character password, and saved any phone number as typed. The
//               password rules follow NIST SP 800-63B-4, which requires at least
//               15 characters when the password is the only sign in factor, room
//               for at least 64, and no forced symbol or uppercase rules
//============================================================================

package com.example.greereventtracker.security;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;

/**
 * Checks every field the user can type into before it goes anywhere near the database
 * The repositories call these again on their side, so a screen can't skip them
 */
public final class InputValidator {

    // length limits, also set as maxLength on the matching EditText
    public static final int USERNAME_MIN = 3;
    public static final int USERNAME_MAX = 30;
    public static final int PASSWORD_MIN = 15; // NIST minimum for a password with no second factor
    public static final int PASSWORD_MAX = 64;
    public static final int EVENT_NAME_MAX = 50;
    public static final int EVENT_DETAILS_MAX = 500;

    // letters, numbers, and . _ - only, so a username can't carry anything odd into a log or a text
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9._-]+$");

    // optional + then 10 to 15 digits, the E.164 range phone networks use
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9]{10,15}$");

    // STRICT rejects dates like 2026-02-30 that the lenient default would roll into March
    private static final DateTimeFormatter STORED_DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter STORED_TIME =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

    // nobody needs to build one of these, every method is static
    private InputValidator() {
    }

    // validate username - 3 to 30 characters, letters, numbers, period, underscore, or hyphen
    public static ValidationResult validateUsername(String username) {
        if (username == null || username.isEmpty()) {
            return ValidationResult.USERNAME_EMPTY;
        }
        if (username.length() < USERNAME_MIN || username.length() > USERNAME_MAX) {
            return ValidationResult.USERNAME_LENGTH;
        }
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            return ValidationResult.USERNAME_CHARACTERS;
        }
        return ValidationResult.VALID;
    }

    /**
     * Validate a new password, 15 to 64 characters and not the same as the username
     * Spaces are allowed and nothing gets trimmed, so a passphrase works the way it was typed
     */
    public static ValidationResult validateNewPassword(String username, char[] password) {
        if (password == null || password.length == 0) {
            return ValidationResult.PASSWORD_EMPTY;
        }
        if (password.length < PASSWORD_MIN || password.length > PASSWORD_MAX) {
            return ValidationResult.PASSWORD_LENGTH;
        }
        if (username != null && matchesIgnoreCase(password, username)) {
            return ValidationResult.PASSWORD_MATCHES_USERNAME;
        }
        return ValidationResult.VALID;
    }

    /**
     * Validate an event before it's saved
     * Name is required and capped, details are optional and capped, and the date and
     * time have to be real values in the stored format, not just non-empty strings
     */
    public static ValidationResult validateEvent(String name, String storedDate, String storedTime,
                                                 String details) {
        if (name == null || name.trim().isEmpty()) {
            return ValidationResult.EVENT_NAME_EMPTY;
        }
        if (name.trim().length() > EVENT_NAME_MAX) {
            return ValidationResult.EVENT_NAME_LENGTH;
        }
        if (details != null && details.trim().length() > EVENT_DETAILS_MAX) {
            return ValidationResult.EVENT_DETAILS_LENGTH;
        }
        if (!isStoredDate(storedDate)) {
            return ValidationResult.EVENT_DATE_INVALID;
        }
        if (!isStoredTime(storedTime)) {
            return ValidationResult.EVENT_TIME_INVALID;
        }
        return ValidationResult.VALID;
    }

    // validate phone number, blank is fine because it just means no reminders
    public static ValidationResult validatePhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return ValidationResult.VALID;
        }
        return normalizePhone(phone) == null ? ValidationResult.PHONE_INVALID : ValidationResult.VALID;
    }

    /**
     * Strips the spaces, dashes, dots, and parentheses people type into a phone number
     * Returns the cleaned number, an empty string for a blank, or null if it still isn't valid
     */
    public static String normalizePhone(String phone) {
        if (phone == null) {
            return null;
        }

        String cleaned = phone.trim().replaceAll("[\\s().-]", "");
        if (cleaned.isEmpty()) {
            return "";
        }
        return PHONE_PATTERN.matcher(cleaned).matches() ? cleaned : null;
    }

    // true only for a real calendar date written as yyyy-MM-dd
    public static boolean isStoredDate(String storedDate) {
        if (storedDate == null) {
            return false;
        }
        try {
            LocalDate.parse(storedDate, STORED_DATE);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    // true only for a real 24 hour time written as HH:mm
    public static boolean isStoredTime(String storedTime) {
        if (storedTime == null) {
            return false;
        }
        try {
            LocalTime.parse(storedTime, STORED_TIME);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    // compares without building a String out of the password
    private static boolean matchesIgnoreCase(char[] password, String username) {
        if (password.length != username.length()) {
            return false;
        }
        for (int i = 0; i < password.length; i++) {
            if (Character.toLowerCase(password[i]) != Character.toLowerCase(username.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
