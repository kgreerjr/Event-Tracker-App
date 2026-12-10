//============================================================================
// Name        : DatabaseHelper.java
// Author      : Kenneth Greer Jr
//============================================================================

package com.example.greereventtracker;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

/**
 * Owns the SQLite database for the whole app
 * One table holds the logins and one holds the events, and every create, read,
 * update, and delete the app needs runs through a method in this class
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    // database file, bumping the version number would trigger onUpgrade
    private static final String DATABASE_NAME = "eventtracker.db";
    private static final int DATABASE_VERSION = 1;

    // users table, one row per person who has created an account
    private static final String TABLE_USERS = "users";
    private static final String USER_ID = "_id";
    private static final String USER_NAME = "username";
    private static final String USER_PASSWORD = "password";
    private static final String USER_PHONE = "phone"; // where text reminders get sent
    private static final String USER_SMS_PROMPTED = "sms_prompted"; // 1 after we have asked once

    // events table, one row per event a user has saved
    private static final String TABLE_EVENTS = "events";
    private static final String EVENT_ID = "_id";
    private static final String EVENT_NAME = "name";
    private static final String EVENT_DATE = "date";
    private static final String EVENT_TIME = "time";
    private static final String EVENT_DETAILS = "details";
    private static final String EVENT_OWNER = "owner";
    private static final String EVENT_REMINDED = "reminded";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /**
     * Builds the two tables the first time the app runs on a device
     * After this the database file sticks around, so nothing is lost when the app closes
     */
    @Override
    public void onCreate(SQLiteDatabase db) {

        // usernames are unique so two people cannot claim the same login
        db.execSQL("CREATE TABLE " + TABLE_USERS + " ("
                + USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + USER_NAME + " TEXT NOT NULL UNIQUE, "
                + USER_PASSWORD + " TEXT NOT NULL, "
                + USER_PHONE + " TEXT, "
                + USER_SMS_PROMPTED + " INTEGER DEFAULT 0)");

        // owner ties each event back to the username that created it
        db.execSQL("CREATE TABLE " + TABLE_EVENTS + " ("
                + EVENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + EVENT_NAME + " TEXT NOT NULL, "
                + EVENT_DATE + " TEXT NOT NULL, "
                + EVENT_TIME + " TEXT NOT NULL, "
                + EVENT_DETAILS + " TEXT, "
                + EVENT_OWNER + " TEXT NOT NULL, "
                + EVENT_REMINDED + " INTEGER DEFAULT 0)");
    }

    // drop and rebuild on a version bump, there is no released data to migrate yet
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    // ───────────────────────────────
    // USER TABLE
    // ───────────────────────────────

    /**
     * Checks whether a username is already taken before we try to create it
     */
    public boolean userExists(String username) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(TABLE_USERS, new String[]{USER_ID},
                USER_NAME + " = ?", new String[]{username}, null, null, null);

        boolean found = cursor.moveToFirst();
        cursor.close();
        return found;
    }

    /**
     * Saves a brand new login to the users table
     * Returns false if the username was already taken so the screen can say so
     */
    public boolean addUser(String username, String password) {

        // never let a duplicate username through
        if (userExists(username)) {
            return false;
        }

        ContentValues values = new ContentValues();
        values.put(USER_NAME, username);
        values.put(USER_PASSWORD, hashPassword(password));
        values.put(USER_SMS_PROMPTED, 0);

        long rowId = getWritableDatabase().insert(TABLE_USERS, null, values);
        return rowId != -1;
    }

    /**
     * Compares the username and password the user typed against the users table
     * The stored password is a hash, so the typed one gets hashed before the compare
     */
    public boolean checkUser(String username, String password) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(TABLE_USERS, new String[]{USER_ID},
                USER_NAME + " = ? AND " + USER_PASSWORD + " = ?",
                new String[]{username, hashPassword(password)}, null, null, null);

        boolean match = cursor.moveToFirst();
        cursor.close();
        return match;
    }

    // pulls back the phone number this user wants reminders sent to, empty if they never set one
    public String getPhoneNumber(String username) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(TABLE_USERS, new String[]{USER_PHONE},
                USER_NAME + " = ?", new String[]{username}, null, null, null);

        String phone = "";
        if (cursor.moveToFirst() && cursor.getString(0) != null) {
            phone = cursor.getString(0);
        }
        cursor.close();
        return phone;
    }

    // saves the number the user typed on the reminders screen
    public void savePhoneNumber(String username, String phone) {
        ContentValues values = new ContentValues();
        values.put(USER_PHONE, phone);
        getWritableDatabase().update(TABLE_USERS, values, USER_NAME + " = ?", new String[]{username});
    }

    // tells us whether this user has already seen the permission screen once
    public boolean wasSmsPrompted(String username) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(TABLE_USERS, new String[]{USER_SMS_PROMPTED},
                USER_NAME + " = ?", new String[]{username}, null, null, null);

        boolean prompted = cursor.moveToFirst() && cursor.getInt(0) == 1;
        cursor.close();
        return prompted;
    }

    // flip the flag so a returning user goes straight to their events
    public void markSmsPrompted(String username) {
        ContentValues values = new ContentValues();
        values.put(USER_SMS_PROMPTED, 1);
        getWritableDatabase().update(TABLE_USERS, values, USER_NAME + " = ?", new String[]{username});
    }

    // ───────────────────────────────
    // EVENT TABLE
    // ───────────────────────────────

    /**
     * CREATE, adds one event to the events table
     * Returns the new row id, or -1 if the insert failed
     */
    public long insertEvent(Event event) {
        ContentValues values = new ContentValues();
        values.put(EVENT_NAME, event.getName());
        values.put(EVENT_DATE, event.getDate());
        values.put(EVENT_TIME, event.getTime());
        values.put(EVENT_DETAILS, event.getDetails());
        values.put(EVENT_OWNER, event.getOwner());
        values.put(EVENT_REMINDED, 0);

        return getWritableDatabase().insert(TABLE_EVENTS, null, values);
    }

    /**
     * READ, returns every event belonging to one user
     * Sorted by date then time so the soonest event always sits at the top of the grid
     */
    public List<Event> getAllEvents(String owner) {
        List<Event> events = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(TABLE_EVENTS, null, EVENT_OWNER + " = ?",
                new String[]{owner}, null, null, EVENT_DATE + " ASC, " + EVENT_TIME + " ASC");

        // walk the cursor and turn each row into an Event object
        while (cursor.moveToNext()) {
            events.add(new Event(
                    cursor.getLong(cursor.getColumnIndexOrThrow(EVENT_ID)),
                    cursor.getString(cursor.getColumnIndexOrThrow(EVENT_NAME)),
                    cursor.getString(cursor.getColumnIndexOrThrow(EVENT_DATE)),
                    cursor.getString(cursor.getColumnIndexOrThrow(EVENT_TIME)),
                    cursor.getString(cursor.getColumnIndexOrThrow(EVENT_DETAILS)),
                    cursor.getString(cursor.getColumnIndexOrThrow(EVENT_OWNER)),
                    cursor.getInt(cursor.getColumnIndexOrThrow(EVENT_REMINDED))));
        }

        cursor.close();
        return events;
    }

    /**
     * READ, pulls back a single event by its row id
     * The add screen uses this to fill the form in when the user is editing
     */
    public Event getEvent(long eventId) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(TABLE_EVENTS, null, EVENT_ID + " = ?",
                new String[]{String.valueOf(eventId)}, null, null, null);

        Event event = null;
        if (cursor.moveToFirst()) {
            event = new Event(
                    cursor.getLong(cursor.getColumnIndexOrThrow(EVENT_ID)),
                    cursor.getString(cursor.getColumnIndexOrThrow(EVENT_NAME)),
                    cursor.getString(cursor.getColumnIndexOrThrow(EVENT_DATE)),
                    cursor.getString(cursor.getColumnIndexOrThrow(EVENT_TIME)),
                    cursor.getString(cursor.getColumnIndexOrThrow(EVENT_DETAILS)),
                    cursor.getString(cursor.getColumnIndexOrThrow(EVENT_OWNER)),
                    cursor.getInt(cursor.getColumnIndexOrThrow(EVENT_REMINDED)));
        }

        cursor.close();
        return event;
    }

    /**
     * UPDATE, writes the user's changes back over an existing event
     * The reminded flag resets to 0 because a moved event deserves a fresh reminder
     */
    public boolean updateEvent(Event event) {
        ContentValues values = new ContentValues();
        values.put(EVENT_NAME, event.getName());
        values.put(EVENT_DATE, event.getDate());
        values.put(EVENT_TIME, event.getTime());
        values.put(EVENT_DETAILS, event.getDetails());
        values.put(EVENT_REMINDED, 0);

        int rowsChanged = getWritableDatabase().update(TABLE_EVENTS, values,
                EVENT_ID + " = ?", new String[]{String.valueOf(event.getId())});

        return rowsChanged > 0;
    }

    /**
     * DELETE, removes one event from the table for good
     */
    public boolean deleteEvent(long eventId) {
        int rowsDeleted = getWritableDatabase().delete(TABLE_EVENTS,
                EVENT_ID + " = ?", new String[]{String.valueOf(eventId)});

        return rowsDeleted > 0;
    }

    // marks an event so the same reminder never goes out twice
    public void markReminded(long eventId) {
        ContentValues values = new ContentValues();
        values.put(EVENT_REMINDED, 1);
        getWritableDatabase().update(TABLE_EVENTS, values,
                EVENT_ID + " = ?", new String[]{String.valueOf(eventId)});
    }

    // ───────────────────────────────
    // PASSWORD HASHING
    // ───────────────────────────────

    /**
     * Runs the password through SHA-256 before it ever touches the table
     * Storing the plain password would mean anyone who opened the database file could read it
     */
    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(password.getBytes(StandardCharsets.UTF_8));

            // turn the raw bytes into a hex string so it stores cleanly as TEXT
            StringBuilder builder = new StringBuilder();
            for (byte b : hashed) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();

        } catch (NoSuchAlgorithmException e) {

            // SHA-256 ships with Android so this should never happen, but the compiler wants it handled
            return password;
        }
    }
}
