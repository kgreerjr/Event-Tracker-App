//============================================================================
// Name        : AuthManagerTest.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : JUnit tests for sign in, create account, the 5 tries / 5
//               minute lockout, and the SHA-256 to PBKDF2 upgrade. A fake clock
//               moves time forward so the lockout can be tested without waiting
//============================================================================

package com.example.greereventtracker.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import com.example.greereventtracker.data.User;
import com.example.greereventtracker.fakes.FakeUserStore;

import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.atomic.AtomicLong;

public class AuthManagerTest {

    private static final String USERNAME = "kenny";
    private static final String PASSWORD = "event-tracker-2026";

    // instance variables
    private FakeUserStore store;
    private PasswordHasher hasher;
    private AtomicLong now; // fake clock in millis
    private AuthManager auth;

    @Before
    public void setUp() {
        store = new FakeUserStore();
        hasher = new PasswordHasher(1_000);
        now = new AtomicLong(1_800_000_000_000L);
        auth = new AuthManager(store, hasher, now::get);
    }

    // every call gets a fresh array because AuthManager wipes the one it was given
    private static char[] pw(String password) {
        return password.toCharArray();
    }

    private void createDefaultUser() {
        assertEquals(AuthResult.Status.SUCCESS, auth.createAccount(USERNAME, pw(PASSWORD)).getStatus());
    }

    private void failTimes(int times) {
        for (int i = 0; i < times; i++) {
            auth.signIn(USERNAME, pw("wrong-password"));
        }
    }

    // ───────────────────────────────
    // CREATE ACCOUNT
    // ───────────────────────────────

    // test that a new account is stored as a salted PBKDF2 hash and never as the plain password
    @Test
    public void createAccountStoresSaltedHash() {
        createDefaultUser();
        User user = store.findByUsername(USERNAME);

        assertNotNull(user);
        assertEquals(PasswordHasher.ALGORITHM_PBKDF2, user.getHashAlgorithm());
        assertNotNull(user.getSalt());
        assertEquals(1_000, user.getIterations());
        assertNotEquals(PASSWORD, user.getPasswordHash());
        assertFalse(user.getPasswordHash().contains(PASSWORD));
    }

    // test that a username can't be claimed twice
    @Test
    public void createAccountRejectsDuplicateUsername() {
        createDefaultUser();
        assertEquals(AuthResult.Status.USERNAME_TAKEN,
                auth.createAccount(USERNAME, pw("another-password")).getStatus());
    }

    // test that a 14 character password is turned away, version 1.0 allowed 4
    @Test
    public void createAccountRejectsShortPassword() {
        AuthResult result = auth.createAccount(USERNAME, pw("fourteen-chars"));
        assertEquals(AuthResult.Status.INVALID_INPUT, result.getStatus());
        assertEquals(ValidationResult.PASSWORD_LENGTH, result.getValidation());
    }

    // test that the password can't just be the username
    @Test
    public void createAccountRejectsPasswordMatchingUsername() {
        AuthResult result = auth.createAccount("kenneth.greer.jr", pw("Kenneth.Greer.Jr"));
        assertEquals(ValidationResult.PASSWORD_MATCHES_USERNAME, result.getValidation());
    }

    // test that a username with characters outside the allow list is turned away
    @Test
    public void createAccountRejectsBadUsername() {
        AuthResult result = auth.createAccount("kenny'; DROP TABLE users;--", pw(PASSWORD));
        assertEquals(ValidationResult.USERNAME_CHARACTERS, result.getValidation());
        assertNull(store.findByUsername("kenny'; DROP TABLE users;--"));
    }

    // test that the password array is wiped once create account is done with it
    @Test
    public void createAccountWipesPasswordArray() {
        char[] password = pw(PASSWORD);
        auth.createAccount(USERNAME, password);
        for (char c : password) {
            assertEquals('\0', c);
        }
    }

    // ───────────────────────────────
    // SIGN IN
    // ───────────────────────────────

    // test that the right password signs the user in and hands back their id
    @Test
    public void signInWithRightPasswordSucceeds() {
        createDefaultUser();
        AuthResult result = auth.signIn(USERNAME, pw(PASSWORD));
        assertEquals(AuthResult.Status.SUCCESS, result.getStatus());
        assertEquals(store.findByUsername(USERNAME).getId(), result.getUserId());
    }

    // test that a wrong password fails and gets counted
    @Test
    public void signInWithWrongPasswordFailsAndCounts() {
        createDefaultUser();
        assertEquals(AuthResult.Status.FAILED, auth.signIn(USERNAME, pw("wrong-password")).getStatus());
        assertEquals(1, store.findByUsername(USERNAME).getFailedAttempts());
    }

    // test that an unknown username gets the exact same FAILED as a wrong password
    @Test
    public void unknownUsernameLooksLikeWrongPassword() {
        createDefaultUser();
        AuthResult unknown = auth.signIn("nobody", pw(PASSWORD));
        AuthResult wrong = auth.signIn(USERNAME, pw("wrong-password"));
        assertEquals(wrong.getStatus(), unknown.getStatus());
    }

    // test that blank fields are caught before anything is looked up
    @Test
    public void signInRejectsBlankFields() {
        assertEquals(AuthResult.Status.INVALID_INPUT, auth.signIn("", pw(PASSWORD)).getStatus());
        assertEquals(AuthResult.Status.INVALID_INPUT, auth.signIn(USERNAME, pw("")).getStatus());
    }

    // test that the password array is wiped once sign in is done with it
    @Test
    public void signInWipesPasswordArray() {
        createDefaultUser();
        char[] password = pw(PASSWORD);
        auth.signIn(USERNAME, password);
        for (char c : password) {
            assertEquals('\0', c);
        }
    }

    // ───────────────────────────────
    // LOCKOUT
    // ───────────────────────────────

    // test that the fifth wrong password in a row locks the account
    @Test
    public void fiveFailuresLockTheAccount() {
        createDefaultUser();
        failTimes(4);
        assertEquals(0, store.findByUsername(USERNAME).getLockedUntil());

        failTimes(1);
        User user = store.findByUsername(USERNAME);
        assertEquals(5, user.getFailedAttempts());
        assertEquals(now.get() + AuthManager.LOCKOUT_MILLIS, user.getLockedUntil());
    }

    // test that even the right password is refused while the account is locked
    @Test
    public void lockedAccountRefusesRightPassword() {
        createDefaultUser();
        failTimes(5);

        AuthResult result = auth.signIn(USERNAME, pw(PASSWORD));
        assertEquals(AuthResult.Status.LOCKED, result.getStatus());
        assertEquals(5, result.getMinutesLeft());
    }

    // test that the minutes left rounds up so the message never says 0
    @Test
    public void minutesLeftRoundsUp() {
        createDefaultUser();
        failTimes(5);
        now.addAndGet(4 * 60_000 + 10_000); // 4 min 10 sec later, 50 sec left

        assertEquals(1, auth.signIn(USERNAME, pw(PASSWORD)).getMinutesLeft());
    }

    // test that the right password works again once the 5 minutes are up, with a clean count
    @Test
    public void lockExpiresAfterFiveMinutes() {
        createDefaultUser();
        failTimes(5);
        now.addAndGet(AuthManager.LOCKOUT_MILLIS);

        assertEquals(AuthResult.Status.SUCCESS, auth.signIn(USERNAME, pw(PASSWORD)).getStatus());
        User user = store.findByUsername(USERNAME);
        assertEquals(0, user.getFailedAttempts());
        assertEquals(0, user.getLockedUntil());
    }

    // test that one wrong password after a lock expires starts the count over at 1, not 6
    @Test
    public void expiredLockStartsCountOver() {
        createDefaultUser();
        failTimes(5);
        now.addAndGet(AuthManager.LOCKOUT_MILLIS + 1);

        failTimes(1);
        User user = store.findByUsername(USERNAME);
        assertEquals(1, user.getFailedAttempts());
        assertEquals(0, user.getLockedUntil());
    }

    // test that a good sign in resets the count, so misses only lock when they're in a row
    @Test
    public void successResetsTheCount() {
        createDefaultUser();
        failTimes(4);
        auth.signIn(USERNAME, pw(PASSWORD));
        failTimes(4);

        assertEquals(4, store.findByUsername(USERNAME).getFailedAttempts());
        assertEquals(0, store.findByUsername(USERNAME).getLockedUntil());
    }

    // ───────────────────────────────
    // MIGRATION UPGRADE
    // ───────────────────────────────

    // test that a version 1.0 SHA-256 user can still sign in and gets moved to PBKDF2 right after
    // (their old password is shorter than the new 15 character rule, sign in only checks new passwords)
    @Test
    public void legacyUserIsUpgradedOnSignIn() throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest("oldpass".getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : digest) {
            hex.append(String.format("%02x", b));
        }
        store.addRawUser("olduser", hex.toString(), null, 0, PasswordHasher.ALGORITHM_LEGACY);

        assertEquals(AuthResult.Status.SUCCESS, auth.signIn("olduser", pw("oldpass")).getStatus());

        User upgraded = store.findByUsername("olduser");
        assertEquals(PasswordHasher.ALGORITHM_PBKDF2, upgraded.getHashAlgorithm());
        assertNotNull(upgraded.getSalt());
        assertNotEquals(hex.toString(), upgraded.getPasswordHash());

        // and the new hash works on the next sign in
        assertEquals(AuthResult.Status.SUCCESS, auth.signIn("olduser", pw("oldpass")).getStatus());
    }

    // test that a PBKDF2 row made with fewer rounds gets rehashed at the current count
    @Test
    public void lowRoundHashIsUpgraded() {
        AuthManager weak = new AuthManager(store, new PasswordHasher(500), now::get);
        weak.createAccount(USERNAME, pw(PASSWORD));
        assertEquals(500, store.findByUsername(USERNAME).getIterations());

        auth.signIn(USERNAME, pw(PASSWORD));
        assertEquals(1_000, store.findByUsername(USERNAME).getIterations());
    }

    // test that a row with an algorithm name the app doesn't know never signs in
    @Test
    public void unknownAlgorithmNeverMatches() {
        store.addRawUser("odd", PASSWORD, null, 0, "PLAINTEXT");
        assertEquals(AuthResult.Status.FAILED, auth.signIn("odd", pw(PASSWORD)).getStatus());
    }

    // test that the legacy path doesn't accept a wrong password either
    @Test
    public void legacyUserWrongPasswordFails() {
        store.addRawUser("olduser", "00", null, 0, PasswordHasher.ALGORITHM_LEGACY);
        assertEquals(AuthResult.Status.FAILED, auth.signIn("olduser", pw("oldpass")).getStatus());
        assertEquals(1, store.findByUsername("olduser").getFailedAttempts());
    }
}
