//============================================================================
// Name        : PasswordHasherTest.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : JUnit tests for the salted PBKDF2 hashing and the version 1.0
//               SHA-256 check that's only kept around for the migration
//============================================================================

package com.example.greereventtracker.security;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

public class PasswordHasherTest {

    // small round count keeps the suite fast, one test below covers the real default
    private final PasswordHasher hasher = new PasswordHasher(1_000);

    // builds the exact hex string version 1.0 saved for a password
    private static String legacyHex(String password) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(password.getBytes(StandardCharsets.UTF_8));
        StringBuilder builder = new StringBuilder();
        for (byte b : digest) {
            builder.append(String.format("%02x", b));
        }
        return builder.toString();
    }

    // test that the same password and salt always produce the same hash
    @Test
    public void sameInputsGiveSameHash() {
        byte[] salt = hasher.newSalt();
        byte[] first = hasher.hash("correct horse".toCharArray(), salt, 1_000);
        byte[] second = hasher.hash("correct horse".toCharArray(), salt, 1_000);
        assertArrayEquals(first, second);
    }

    // test that two accounts with the same password end up with different hashes because of the salt
    @Test
    public void samePasswordDifferentSaltGivesDifferentHash() {
        byte[] first = hasher.hash("password123".toCharArray(), hasher.newSalt(), 1_000);
        byte[] second = hasher.hash("password123".toCharArray(), hasher.newSalt(), 1_000);
        assertFalse(Arrays.equals(first, second));
    }

    // test that the salt is 16 bytes and a new one comes back every time
    @Test
    public void saltIsSixteenRandomBytes() {
        byte[] first = hasher.newSalt();
        byte[] second = hasher.newSalt();
        assertEquals(16, first.length);
        assertFalse(Arrays.equals(first, second));
    }

    // test that the hash is 256 bits and never contains the password
    @Test
    public void hashIs256BitsAndNotThePassword() {
        byte[] hash = hasher.hash("hunter2hunter2".toCharArray(), hasher.newSalt(), 1_000);
        assertEquals(32, hash.length);
        assertFalse(PasswordHasher.encode(hash).contains("hunter2"));
    }

    // test that verify accepts the right password and rejects a wrong one
    @Test
    public void verifyChecksThePassword() {
        byte[] salt = hasher.newSalt();
        byte[] stored = hasher.hash("right password".toCharArray(), salt, 1_000);
        assertTrue(hasher.verify("right password".toCharArray(), salt, 1_000, stored));
        assertFalse(hasher.verify("wrong password".toCharArray(), salt, 1_000, stored));
    }

    // test that verify fails when the round count doesn't match what made the hash
    @Test
    public void verifyFailsWithWrongRoundCount() {
        byte[] salt = hasher.newSalt();
        byte[] stored = hasher.hash("right password".toCharArray(), salt, 1_000);
        assertFalse(hasher.verify("right password".toCharArray(), salt, 1_001, stored));
    }

    // test that the app's default round count is the OWASP 600,000 and actually runs
    @Test
    public void defaultRoundCountIsOwaspMinimum() {
        PasswordHasher real = new PasswordHasher();
        assertEquals(600_000, real.getIterations());

        byte[] salt = real.newSalt();
        byte[] stored = real.hash("passphrase".toCharArray(), salt, real.getIterations());
        assertTrue(real.verify("passphrase".toCharArray(), salt, real.getIterations(), stored));
    }

    // test that a version 1.0 SHA-256 hash still matches so old users can sign in once to upgrade
    @Test
    public void legacyHashMatchesVersionOneRow() throws Exception {
        String stored = legacyHex("oldpass");
        assertTrue(hasher.verifyLegacy("oldpass".toCharArray(), stored));
        assertFalse(hasher.verifyLegacy("oldpass!".toCharArray(), stored));
    }

    // test that the legacy check trims the same way version 1.0 did before it hashed
    @Test
    public void legacyHashTrimsLikeVersionOne() throws Exception {
        String stored = legacyHex("oldpass");
        assertTrue(hasher.verifyLegacy("  oldpass ".toCharArray(), stored));
    }

    // test that a corrupted or missing legacy hash never matches anything
    @Test
    public void legacyHashRejectsBadRows() {
        assertFalse(hasher.verifyLegacy("anything".toCharArray(), null));
        assertFalse(hasher.verifyLegacy("anything".toCharArray(), "not hex at all!"));
        assertFalse(hasher.verifyLegacy("anything".toCharArray(), "abc"));
    }

    // test that Base64 encode and decode round trip the salt and hash for the TEXT columns
    @Test
    public void base64RoundTrips() {
        byte[] salt = hasher.newSalt();
        assertArrayEquals(salt, PasswordHasher.decode(PasswordHasher.encode(salt)));
    }

    // test that a zero or negative round count is refused
    @Test(expected = IllegalArgumentException.class)
    public void zeroRoundsRejected() {
        new PasswordHasher(0);
    }
}
