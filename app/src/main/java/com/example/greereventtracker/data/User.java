//============================================================================
// Name        : User.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Model for one row of the users table. New in version 2.0. It
//               carries the salted hash and the lockout counters so the sign in
//               logic can live in AuthManager instead of the login screen
//============================================================================

package com.example.greereventtracker.data;

/**
 * One account in the users table
 * The password itself is never held here, only the hash and the salt that made it
 */
public final class User {

    // instance variables
    private final long id;
    private final String username;
    private final String passwordHash; // Base64 PBKDF2 hash, or the old SHA-256 hex for legacy rows
    private final String salt; // Base64 salt, null for legacy rows that were never salted
    private final int iterations; // PBKDF2 rounds used, stored per user so the count can go up later
    private final String hashAlgorithm; // PBKDF2_SHA256 or SHA256_LEGACY
    private final int failedAttempts; // wrong passwords in a row
    private final long lockedUntil; // epoch millis, 0 means the account isn't locked

    public User(long id, String username, String passwordHash, String salt, int iterations,
                String hashAlgorithm, int failedAttempts, long lockedUntil) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.iterations = iterations;
        this.hashAlgorithm = hashAlgorithm;
        this.failedAttempts = failedAttempts;
        this.lockedUntil = lockedUntil;
    }

    // Accessors (Getters)
    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public int getIterations() {
        return iterations;
    }

    public String getHashAlgorithm() {
        return hashAlgorithm;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public long getLockedUntil() {
        return lockedUntil;
    }
}
