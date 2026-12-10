//============================================================================
// Name        : AuthResult.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : What came back from a sign in or create account attempt. New
//               in version 2.0 so AuthManager can say why something failed
//               without knowing anything about the screen that shows it
//============================================================================

package com.example.greereventtracker.security;

/**
 * The outcome of one sign in or create account attempt
 */
public final class AuthResult {

    /**
     * FAILED covers both a wrong password and an unknown username on purpose,
     * so the message never tells someone which usernames exist
     */
    public enum Status {
        SUCCESS,
        FAILED,
        LOCKED,
        INVALID_INPUT,
        USERNAME_TAKEN
    }

    // instance variables
    private final Status status;
    private final long userId; // only set on SUCCESS
    private final String username; // only set on SUCCESS
    private final long minutesLeft; // only set on LOCKED
    private final ValidationResult validation; // only set on INVALID_INPUT

    private AuthResult(Status status, long userId, String username, long minutesLeft,
                       ValidationResult validation) {
        this.status = status;
        this.userId = userId;
        this.username = username;
        this.minutesLeft = minutesLeft;
        this.validation = validation;
    }

    // one factory per outcome so a result can't be built with the wrong fields filled in
    static AuthResult success(long userId, String username) {
        return new AuthResult(Status.SUCCESS, userId, username, 0, ValidationResult.VALID);
    }

    static AuthResult failed() {
        return new AuthResult(Status.FAILED, -1, null, 0, ValidationResult.VALID);
    }

    static AuthResult locked(long minutesLeft) {
        return new AuthResult(Status.LOCKED, -1, null, minutesLeft, ValidationResult.VALID);
    }

    static AuthResult invalid(ValidationResult validation) {
        return new AuthResult(Status.INVALID_INPUT, -1, null, 0, validation);
    }

    static AuthResult usernameTaken() {
        return new AuthResult(Status.USERNAME_TAKEN, -1, null, 0, ValidationResult.VALID);
    }

    // Accessors (Getters)
    public Status getStatus() {
        return status;
    }

    public long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public long getMinutesLeft() {
        return minutesLeft;
    }

    public ValidationResult getValidation() {
        return validation;
    }
}
