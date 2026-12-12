//============================================================================
// Name        : UserRepository.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Reminder settings for the signed in user, the phone number and
//               whether they've seen the permission screen. Sign in itself
//               lives in AuthManager. Version 1.0 saved any phone number as
//               typed, now it's validated and cleaned up first
//============================================================================

package com.example.greereventtracker.data;

import com.example.greereventtracker.security.InputValidator;
import com.example.greereventtracker.security.SessionManager;

/**
 * Profile settings for whoever is signed in, always looked up by the session's user id
 */
public final class UserRepository {

    // instance variables
    private final UserStore store;
    private final SessionManager session;

    public UserRepository(UserStore store, SessionManager session) {
        this.store = store;
        this.session = session;
    }

    public String getPhoneNumber() {
        return store.getPhoneNumber(session.requireUserId());
    }

    /**
     * Cleans up and saves the reminder number
     * Returns false without saving if the number isn't a real phone number
     */
    public boolean savePhoneNumber(String phone) {
        String cleaned = InputValidator.normalizePhone(phone);
        if (cleaned == null) {
            return false;
        }
        store.savePhoneNumber(session.requireUserId(), cleaned);
        return true;
    }

    public boolean wasSmsPrompted() {
        return store.wasSmsPrompted(session.requireUserId());
    }

    public void markSmsPrompted() {
        store.markSmsPrompted(session.requireUserId());
    }
}
