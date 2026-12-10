//============================================================================
// Name        : UserRepositoryTest.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : JUnit tests for the reminder settings, mostly that the phone
//               number is cleaned up and checked before it's saved
//============================================================================

package com.example.greereventtracker.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.greereventtracker.fakes.FakeUserStore;
import com.example.greereventtracker.security.SessionManager;

import org.junit.Before;
import org.junit.Test;

public class UserRepositoryTest {

    // instance variables
    private FakeUserStore store;
    private UserRepository repository;

    @Before
    public void setUp() {
        store = new FakeUserStore();
        SessionManager session = new SessionManager();
        long id = store.addRawUser("kenny", "hash", "salt", 1, "PBKDF2_SHA256");
        session.start(id, "kenny");
        repository = new UserRepository(store, session);
    }

    // test that a formatted number is saved as plain digits
    @Test
    public void phoneIsSavedClean() {
        assertTrue(repository.savePhoneNumber("(555) 123-4567"));
        assertEquals("5551234567", repository.getPhoneNumber());
    }

    // test that a bad number is refused and the old one stays
    @Test
    public void badPhoneIsNotSaved() {
        repository.savePhoneNumber("5551234567");
        assertFalse(repository.savePhoneNumber("call me"));
        assertEquals("5551234567", repository.getPhoneNumber());
    }

    // test that a blank clears the number so reminders stop
    @Test
    public void blankClearsPhone() {
        repository.savePhoneNumber("5551234567");
        assertTrue(repository.savePhoneNumber(""));
        assertEquals("", repository.getPhoneNumber());
    }

    // test that the permission screen flag flips once and stays
    @Test
    public void smsPromptFlag() {
        assertFalse(repository.wasSmsPrompted());
        repository.markSmsPrompted();
        assertTrue(repository.wasSmsPrompted());
    }
}
