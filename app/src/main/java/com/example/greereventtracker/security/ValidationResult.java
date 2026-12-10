//============================================================================
// Name        : ValidationResult.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Every answer InputValidator can give. The validator returns
//               one of these instead of a message so it stays plain Java and
//               can be unit tested, and the screens turn it into the text
//============================================================================

package com.example.greereventtracker.security;

/**
 * What was wrong with an input, or VALID when nothing was
 */
public enum ValidationResult {
    VALID,
    USERNAME_EMPTY,
    USERNAME_LENGTH,
    USERNAME_CHARACTERS,
    PASSWORD_EMPTY,
    PASSWORD_LENGTH,
    PASSWORD_MATCHES_USERNAME,
    EVENT_NAME_EMPTY,
    EVENT_NAME_LENGTH,
    EVENT_DETAILS_LENGTH,
    EVENT_DATE_INVALID,
    EVENT_TIME_INVALID,
    PHONE_INVALID
}
