//============================================================================
// Name        : AuthManager.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Sign in and create account logic, pulled out of LoginActivity
//               so it can be unit tested. Follows Pseudocode 1 from the Module
//               One plan - same message for a bad username or password, lock
//               the account for 5 minutes after 5 misses in a row, compare in
//               constant time, and quietly upgrade old SHA-256 rows to PBKDF2
//               the first time that user signs in successfully
//============================================================================

package com.example.greereventtracker.security;

import com.example.greereventtracker.data.User;
import com.example.greereventtracker.data.UserStore;

import java.util.Arrays;
import java.util.function.LongSupplier;

/**
 * Checks credentials against the users table and keeps the lockout counters up to date
 * This class never touches a screen, the LoginViewModel turns its results into messages
 */
public final class AuthManager {

    // lockout rules from the Module One plan
    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final long LOCKOUT_MILLIS = 5 * 60 * 1000L;

    // used to burn the same hashing time when the username doesn't exist, see signIn
    private static final byte[] DUMMY_SALT = new byte[16];

    // instance variables
    private final UserStore store;
    private final PasswordHasher hasher;
    private final LongSupplier clock; // System::currentTimeMillis in the app, a fake clock in the tests

    public AuthManager(UserStore store, PasswordHasher hasher, LongSupplier clock) {
        this.store = store;
        this.hasher = hasher;
        this.clock = clock;
    }

    /**
     * Signs a user in
     * The password array is wiped before this returns no matter how it turns out
     */
    public AuthResult signIn(String username, char[] password) {
        try {
            if (username == null || username.isEmpty()) {
                return AuthResult.invalid(ValidationResult.USERNAME_EMPTY);
            }
            if (password == null || password.length == 0) {
                return AuthResult.invalid(ValidationResult.PASSWORD_EMPTY);
            }

            User user = store.findByUsername(username);

            // unknown username - still run a full hash so the response takes the same time
            // as a real wrong password, otherwise the timing alone gives away which names exist
            if (user == null) {
                hasher.hash(password, DUMMY_SALT, hasher.getIterations());
                return AuthResult.failed();
            }

            long now = clock.getAsLong();

            // still locked - don't even check the password, that's the whole point of the lock
            if (user.getLockedUntil() > now) {
                return AuthResult.locked(minutesLeft(user.getLockedUntil() - now));
            }

            // a lock that has run out starts the user over with a clean count
            int failedAttempts = user.getLockedUntil() != 0 ? 0 : user.getFailedAttempts();

            if (passwordMatches(user, password)) {
                upgradeHashIfNeeded(user, password);
                store.updateLoginState(user.getId(), 0, 0);
                return AuthResult.success(user.getId(), user.getUsername());
            }

            // wrong password, count it and lock the account on the fifth one in a row
            failedAttempts++;
            long lockedUntil = failedAttempts >= MAX_FAILED_ATTEMPTS ? now + LOCKOUT_MILLIS : 0;
            store.updateLoginState(user.getId(), failedAttempts, lockedUntil);

            // the fifth miss still reads as a normal failure, the lock message shows on the next try
            return AuthResult.failed();

        } finally {
            wipe(password);
        }
    }

    /**
     * Creates a new account with a salted PBKDF2 hash
     * The password array is wiped before this returns no matter how it turns out
     */
    public AuthResult createAccount(String username, char[] password) {
        try {
            ValidationResult usernameCheck = InputValidator.validateUsername(username);
            if (usernameCheck != ValidationResult.VALID) {
                return AuthResult.invalid(usernameCheck);
            }

            ValidationResult passwordCheck = InputValidator.validateNewPassword(username, password);
            if (passwordCheck != ValidationResult.VALID) {
                return AuthResult.invalid(passwordCheck);
            }

            if (store.findByUsername(username) != null) {
                return AuthResult.usernameTaken();
            }

            byte[] salt = hasher.newSalt();
            byte[] hash = hasher.hash(password, salt, hasher.getIterations());
            long userId = store.insertUser(username, PasswordHasher.encode(hash),
                    PasswordHasher.encode(salt), hasher.getIterations(), PasswordHasher.ALGORITHM_PBKDF2);
            Arrays.fill(hash, (byte) 0);

            // -1 means the UNIQUE rule caught a name someone else grabbed a moment ago
            if (userId == -1) {
                return AuthResult.usernameTaken();
            }
            return AuthResult.success(userId, username);

        } finally {
            wipe(password);
        }
    }

    // picks the right check for how this row was hashed
    private boolean passwordMatches(User user, char[] password) {
        if (PasswordHasher.ALGORITHM_PBKDF2.equals(user.getHashAlgorithm())) {
            if (user.getSalt() == null || user.getPasswordHash() == null) {
                return false;
            }
            return hasher.verify(password, PasswordHasher.decode(user.getSalt()), user.getIterations(),
                    PasswordHasher.decode(user.getPasswordHash()));
        }
        if (PasswordHasher.ALGORITHM_LEGACY.equals(user.getHashAlgorithm())) {
            return hasher.verifyLegacy(password, user.getPasswordHash());
        }

        // an algorithm name we don't recognize never matches
        return false;
    }

    /**
     * Rehashes the password the user just proved they know
     * Covers old SHA-256 rows from version 1.0 and PBKDF2 rows made with a lower round count
     */
    private void upgradeHashIfNeeded(User user, char[] password) {
        boolean legacy = PasswordHasher.ALGORITHM_LEGACY.equals(user.getHashAlgorithm());
        boolean weakRounds = user.getIterations() < hasher.getIterations();
        if (!legacy && !weakRounds) {
            return;
        }

        byte[] salt = hasher.newSalt();
        byte[] hash = hasher.hash(password, salt, hasher.getIterations());
        store.updatePasswordHash(user.getId(), PasswordHasher.encode(hash), PasswordHasher.encode(salt),
                hasher.getIterations(), PasswordHasher.ALGORITHM_PBKDF2);
        Arrays.fill(hash, (byte) 0);
    }

    // rounds up so 4 minutes 10 seconds reads as 5 minutes, never 0
    private static long minutesLeft(long millisLeft) {
        return Math.max(1, (millisLeft + 59_999) / 60_000);
    }

    private static void wipe(char[] password) {
        if (password != null) {
            Arrays.fill(password, '\0');
        }
    }
}
