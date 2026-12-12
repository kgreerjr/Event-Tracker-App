//============================================================================
// Name        : EventTrackerApp.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Builds the app's shared objects once at startup - one database,
//               one session, the repositories, and one background thread for
//               all database work. Version 1.0 made a new DatabaseHelper in
//               every Activity and ran every query on the main thread. I built
//               this by hand instead of adding Hilt because the app only has a
//               handful of classes to wire together
//============================================================================

package com.example.greereventtracker;

import android.app.Application;
import android.content.Context;

import com.example.greereventtracker.data.DatabaseHelper;
import com.example.greereventtracker.data.EventRepository;
import com.example.greereventtracker.data.UserRepository;
import com.example.greereventtracker.security.AuthManager;
import com.example.greereventtracker.security.PasswordHasher;
import com.example.greereventtracker.security.SessionManager;
import com.example.greereventtracker.util.ReminderSender;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Application class, the one place every shared dependency gets created
 */
public class EventTrackerApp extends Application {

    // instance variables
    private SessionManager session;
    private AuthManager authManager;
    private EventRepository eventRepository;
    private UserRepository userRepository;
    private ReminderSender reminderSender;

    // a single thread means database writes always happen one at a time, in the order they were asked for
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    @Override
    public void onCreate() {
        super.onCreate();

        DatabaseHelper database = new DatabaseHelper(this);
        session = new SessionManager();
        authManager = new AuthManager(database, new PasswordHasher(), System::currentTimeMillis);
        eventRepository = new EventRepository(database, session);
        userRepository = new UserRepository(database, session);
        reminderSender = new ReminderSender(this);
    }

    // lets any screen reach the shared objects from its own context
    public static EventTrackerApp from(Context context) {
        return (EventTrackerApp) context.getApplicationContext();
    }

    // Accessors (Getters)
    public SessionManager getSession() {
        return session;
    }

    public AuthManager getAuthManager() {
        return authManager;
    }

    public EventRepository getEventRepository() {
        return eventRepository;
    }

    public UserRepository getUserRepository() {
        return userRepository;
    }

    public ReminderSender getReminderSender() {
        return reminderSender;
    }

    public ExecutorService getDatabaseExecutor() {
        return databaseExecutor;
    }
}
