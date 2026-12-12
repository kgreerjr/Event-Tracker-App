//============================================================================
// Name        : PasswordHasher.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Salted PBKDF2-HMAC-SHA256 password hashing. Replaces the
//               unsalted SHA-256 in version 1.0, which also handed back the
//               plain password if hashing failed. PBKDF2 was chosen over
//               bcrypt or Argon2 because it ships with Android and needs no
//               outside library, and the 600,000 round count follows the
//               OWASP Password Storage Cheat Sheet for PBKDF2-HMAC-SHA256
//============================================================================

package com.example.greereventtracker.security;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Turns a password into a salted hash and checks a typed password against a stored one
 * There is no fallback anywhere in here, if hashing can't run the sign in fails instead
 */
public final class PasswordHasher {

    // values saved in the hash_algorithm column so the app knows how each row was hashed
    public static final String ALGORITHM_PBKDF2 = "PBKDF2_SHA256";
    public static final String ALGORITHM_LEGACY = "SHA256_LEGACY";

    // OWASP's 2023 floor for PBKDF2-HMAC-SHA256, stored per user so it can be raised later
    public static final int DEFAULT_ITERATIONS = 600_000;

    private static final String JCA_NAME = "PBKDF2WithHmacSHA256";
    private static final int SALT_BYTES = 16; // 128-bit salt, one per user
    private static final int KEY_BITS = 256;

    // instance variables
    private final int iterations;
    private final SecureRandom random = new SecureRandom();

    public PasswordHasher() {
        this(DEFAULT_ITERATIONS);
    }

    // the unit tests pass a smaller count so the whole suite doesn't take a minute to run
    public PasswordHasher(int iterations) {
        if (iterations < 1) {
            throw new IllegalArgumentException("iterations must be positive");
        }
        this.iterations = iterations;
    }

    public int getIterations() {
        return iterations;
    }

    // fresh random salt, so two people with the same password still get different hashes
    public byte[] newSalt() {
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        return salt;
    }

    /**
     * Runs PBKDF2 over the password with the given salt and round count
     * Throws instead of returning anything when the algorithm is missing, version 1.0
     * returned the plain password here, which would have saved it straight to the table
     */
    public byte[] hash(char[] password, byte[] salt, int rounds) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, rounds, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(JCA_NAME).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 is not available on this device", e);
        } finally {

            // PBEKeySpec keeps its own copy of the password, wipe it as soon as we're done
            spec.clearPassword();
        }
    }

    /**
     * Checks a typed password against a stored PBKDF2 hash
     * MessageDigest.isEqual takes the same time no matter where the bytes differ,
     * so an attacker can't time the compare to guess the hash a byte at a time
     */
    public boolean verify(char[] password, byte[] salt, int rounds, byte[] expectedHash) {
        byte[] attempt = hash(password, salt, rounds);
        try {
            return MessageDigest.isEqual(attempt, expectedHash);
        } finally {
            Arrays.fill(attempt, (byte) 0);
        }
    }

    /**
     * Checks a password against a version 1.0 row, which is unsalted SHA-256 in hex
     * Version 1.0 trimmed the password before hashing it, so this trims too or old users
     * with a space at the end could never sign in again. Only used once per legacy user,
     * AuthManager upgrades the row to PBKDF2 right after it matches
     */
    public boolean verifyLegacy(char[] password, String storedHex) {
        if (storedHex == null) {
            return false;
        }

        byte[] passwordBytes = toUtf8(trim(password));
        try {
            byte[] attempt = MessageDigest.getInstance("SHA-256").digest(passwordBytes);
            return MessageDigest.isEqual(attempt, hexToBytes(storedHex));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available on this device", e);
        } finally {
            Arrays.fill(passwordBytes, (byte) 0);
        }
    }

    // Base64 helpers for storing the hash and salt as TEXT
    public static String encode(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    public static byte[] decode(String text) {
        return Base64.getDecoder().decode(text);
    }

    // same trim rule String.trim uses, done on the char array so no String copy of the password is made
    private static char[] trim(char[] password) {
        int start = 0;
        int end = password.length;
        while (start < end && password[start] <= ' ') {
            start++;
        }
        while (end > start && password[end - 1] <= ' ') {
            end--;
        }
        return Arrays.copyOfRange(password, start, end);
    }

    // turns the char array into UTF-8 bytes and wipes the trimmed copy and the encoder's buffer
    private static byte[] toUtf8(char[] chars) {
        ByteBuffer buffer = StandardCharsets.UTF_8.encode(CharBuffer.wrap(chars));
        byte[] bytes = Arrays.copyOfRange(buffer.array(), buffer.position(), buffer.limit());
        Arrays.fill(buffer.array(), (byte) 0);
        Arrays.fill(chars, '\0');
        return bytes;
    }

    // the version 1.0 hash was saved as lowercase hex, this turns it back into raw bytes
    private static byte[] hexToBytes(String hex) {
        if (hex.length() % 2 != 0) {
            return new byte[0];
        }

        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            int high = Character.digit(hex.charAt(i * 2), 16);
            int low = Character.digit(hex.charAt(i * 2 + 1), 16);

            // a corrupted row can never match, return something that fails the compare
            if (high < 0 || low < 0) {
                return new byte[0];
            }
            bytes[i] = (byte) ((high << 4) + low);
        }
        return bytes;
    }
}
