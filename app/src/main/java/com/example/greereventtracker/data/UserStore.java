//============================================================================
// Name        : UserStore.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Interface for everything the app reads or writes in the users
//               table. DatabaseHelper is the real version, and the unit tests
//               swap in an in-memory version so AuthManager can be tested
//               without a phone or an emulator
//============================================================================

package com.example.greereventtracker.data;

/**
 * The only ways the rest of the app can touch the users table
 * Every method after findByUsername works off the user id, never the username
 */
public interface UserStore {

    // returns null when nobody has that username
    User findByUsername(String username);

    // returns the new row id, or -1 if the insert failed (for instance a duplicate username)
    long insertUser(String username, String passwordHash, String salt, int iterations,
                    String hashAlgorithm);

    // used to upgrade an old SHA-256 row to PBKDF2 after a successful sign in
    void updatePasswordHash(long userId, String passwordHash, String salt, int iterations,
                            String hashAlgorithm);

    // saves the failed attempt count and lock time after every sign in attempt
    void updateLoginState(long userId, int failedAttempts, long lockedUntil);

    String getPhoneNumber(long userId);

    void savePhoneNumber(long userId, String phone);

    boolean wasSmsPrompted(long userId);

    void markSmsPrompted(long userId);
}
