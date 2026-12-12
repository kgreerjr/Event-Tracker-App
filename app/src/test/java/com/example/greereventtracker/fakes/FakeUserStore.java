//============================================================================
// Name        : FakeUserStore.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : In-memory UserStore for the JVM unit tests, so AuthManager and
//               UserRepository can be tested without SQLite or an emulator
//============================================================================

package com.example.greereventtracker.fakes;

import com.example.greereventtracker.data.User;
import com.example.greereventtracker.data.UserStore;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Acts like the users table, a map from user id to row
 */
public class FakeUserStore implements UserStore {

    // instance variables
    private final Map<Long, User> users = new LinkedHashMap<>();
    private final Map<Long, String> phones = new LinkedHashMap<>();
    private final Map<Long, Boolean> prompted = new LinkedHashMap<>();
    private long nextId = 1;

    // lets a test drop in a version 1.0 style row directly
    public long addRawUser(String username, String passwordHash, String salt, int iterations,
                           String hashAlgorithm) {
        return insertUser(username, passwordHash, salt, iterations, hashAlgorithm);
    }

    @Override
    public User findByUsername(String username) {
        for (User user : users.values()) {
            if (user.getUsername().equals(username)) {
                return user;
            }
        }
        return null;
    }

    // same UNIQUE username rule as the real table
    @Override
    public long insertUser(String username, String passwordHash, String salt, int iterations,
                           String hashAlgorithm) {
        if (findByUsername(username) != null) {
            return -1;
        }
        long id = nextId++;
        users.put(id, new User(id, username, passwordHash, salt, iterations, hashAlgorithm, 0, 0));
        return id;
    }

    @Override
    public void updatePasswordHash(long userId, String passwordHash, String salt, int iterations,
                                   String hashAlgorithm) {
        User old = users.get(userId);
        users.put(userId, new User(userId, old.getUsername(), passwordHash, salt, iterations, hashAlgorithm,
                old.getFailedAttempts(), old.getLockedUntil()));
    }

    @Override
    public void updateLoginState(long userId, int failedAttempts, long lockedUntil) {
        User old = users.get(userId);
        users.put(userId, new User(userId, old.getUsername(), old.getPasswordHash(), old.getSalt(),
                old.getIterations(), old.getHashAlgorithm(), failedAttempts, lockedUntil));
    }

    @Override
    public String getPhoneNumber(long userId) {
        return phones.getOrDefault(userId, "");
    }

    @Override
    public void savePhoneNumber(long userId, String phone) {
        phones.put(userId, phone);
    }

    @Override
    public boolean wasSmsPrompted(long userId) {
        return prompted.getOrDefault(userId, false);
    }

    @Override
    public void markSmsPrompted(long userId) {
        prompted.put(userId, true);
    }
}
