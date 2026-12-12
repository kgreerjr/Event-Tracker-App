//============================================================================
// Name        : SessionManager.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Holds who is signed in. Version 1.0 passed the username from
//               screen to screen as an Intent extra and trusted whatever came
//               in. Now the only way to get a user id is a successful sign in,
//               and the repositories read the owner from here instead of from
//               anything a screen hands them
//============================================================================

package com.example.greereventtracker.security;

/**
 * The signed in user, kept in memory only
 * If Android kills the app the session is gone and the user signs in again, on purpose
 */
public final class SessionManager {

    private static final long NO_USER = -1;

    // instance variables, volatile because the ViewModels read these from background threads
    private volatile long userId = NO_USER;
    private volatile String username;

    // called by AuthManager's caller only after the password checked out
    public synchronized void start(long userId, String username) {
        this.userId = userId;
        this.username = username;
    }

    // sign out, the login screen calls this every time it comes back into view
    public synchronized void clear() {
        userId = NO_USER;
        username = null;
    }

    public boolean isSignedIn() {
        return userId != NO_USER;
    }

    /**
     * Returns the signed in user's id or throws
     * Throwing is on purpose, a query that runs with no owner should stop, not guess
     */
    public long requireUserId() {
        long current = userId;
        if (current == NO_USER) {
            throw new IllegalStateException("No user is signed in");
        }
        return current;
    }

    public String getUsername() {
        return username;
    }
}
