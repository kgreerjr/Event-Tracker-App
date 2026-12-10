//============================================================================
// Name        : DatabaseHelper.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Owns the SQLite database. Version 2.0 adds the salt, hash
//               algorithm, and lockout columns to users, links events to the
//               owner's user id with a foreign key, checks the owner on every
//               event query, and replaces the drop-everything onUpgrade with a
//               real migration so nobody loses their events on an update.
//               This class is only ever called from a background thread
//============================================================================

package com.example.greereventtracker.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * The real UserStore and EventStore, backed by one SQLite file
 * Repositories are the only classes that hold a reference to this, the screens never do
 */
public class DatabaseHelper extends SQLiteOpenHelper implements UserStore, EventStore {

    // database file, version 2 is the CS 499 enhancement
    public static final String DATABASE_NAME = "eventtracker.db";
    public static final int DATABASE_VERSION = 2;

    // users table, one row per person who has created an account
    static final String TABLE_USERS = "users";
    static final String USER_ID = "_id";
    static final String USER_NAME = "username";
    static final String USER_PASSWORD_HASH = "password_hash"; // was "password" in version 1
    static final String USER_SALT = "salt";
    static final String USER_ITERATIONS = "iterations";
    static final String USER_HASH_ALGORITHM = "hash_algorithm";
    static final String USER_FAILED_ATTEMPTS = "failed_attempts";
    static final String USER_LOCKED_UNTIL = "locked_until";
    static final String USER_PHONE = "phone"; // where text reminders get sent
    static final String USER_SMS_PROMPTED = "sms_prompted"; // 1 after we have asked once

    // events table, one row per event a user has saved
    static final String TABLE_EVENTS = "events";
    static final String EVENT_ID = "_id";
    static final String EVENT_NAME = "name";
    static final String EVENT_DATE = "date";
    static final String EVENT_TIME = "time";
    static final String EVENT_DETAILS = "details";
    static final String EVENT_OWNER_ID = "owner_id"; // was the username text column "owner" in version 1
    static final String EVENT_REMINDED = "reminded";

    // every event query filters on these two together, so the check can't be forgotten
    private static final String WHERE_ID_AND_OWNER = EVENT_ID + " = ? AND " + EVENT_OWNER_ID + " = ?";

    // sort order for the grid, soonest event on top
    private static final String SOONEST_FIRST = EVENT_DATE + " ASC, " + EVENT_TIME + " ASC";

    public DatabaseHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    // SQLite leaves foreign keys off unless you ask, turn them on every time the file opens
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    /**
     * Builds the version 2 tables on a fresh install
     */
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + " ("
                + USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + USER_NAME + " TEXT NOT NULL UNIQUE, "
                + USER_PASSWORD_HASH + " TEXT NOT NULL, "
                + USER_SALT + " TEXT, "
                + USER_ITERATIONS + " INTEGER NOT NULL DEFAULT 0, "
                + USER_HASH_ALGORITHM + " TEXT NOT NULL, "
                + USER_FAILED_ATTEMPTS + " INTEGER NOT NULL DEFAULT 0, "
                + USER_LOCKED_UNTIL + " INTEGER NOT NULL DEFAULT 0, "
                + USER_PHONE + " TEXT, "
                + USER_SMS_PROMPTED + " INTEGER NOT NULL DEFAULT 0)");

        createEventsTable(db, TABLE_EVENTS);
        createEventsIndex(db);
    }

    /**
     * Walks the database forward one version at a time
     * Version 1.0 dropped every table here, which would have wiped every user's events on an update
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        // android already wraps onUpgrade in a transaction, so a failed step rolls the whole thing back
        if (oldVersion < 2) {
            migrateToVersion2(db);
        }
    }

    /**
     * Version 1 to 2
     * Keeps every user and event, marks the old unsalted hashes as legacy so they get
     * upgraded to PBKDF2 on that user's next good sign in, and moves events from the
     * username owner column to a user id foreign key
     */
    private void migrateToVersion2(SQLiteDatabase db) {

        // users - rename the password column and add the new security columns
        db.execSQL("ALTER TABLE " + TABLE_USERS + " RENAME COLUMN password TO " + USER_PASSWORD_HASH);
        db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + USER_SALT + " TEXT");
        db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + USER_ITERATIONS
                + " INTEGER NOT NULL DEFAULT 0");
        db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + USER_HASH_ALGORITHM
                + " TEXT NOT NULL DEFAULT 'SHA256_LEGACY'");
        db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + USER_FAILED_ATTEMPTS
                + " INTEGER NOT NULL DEFAULT 0");
        db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + USER_LOCKED_UNTIL
                + " INTEGER NOT NULL DEFAULT 0");

        // events - SQLite can't add a foreign key to an existing table, so build a new one and copy across
        createEventsTable(db, "events_v2");

        // the join swaps each username for that user's id, events with no matching user are orphans and get left behind
        db.execSQL("INSERT INTO events_v2 (" + EVENT_ID + ", " + EVENT_NAME + ", " + EVENT_DATE + ", "
                + EVENT_TIME + ", " + EVENT_DETAILS + ", " + EVENT_OWNER_ID + ", " + EVENT_REMINDED + ") "
                + "SELECT e._id, e.name, e.date, e.time, e.details, u._id, e.reminded "
                + "FROM events e INNER JOIN users u ON u.username = e.owner");

        db.execSQL("DROP TABLE " + TABLE_EVENTS);
        db.execSQL("ALTER TABLE events_v2 RENAME TO " + TABLE_EVENTS);
        createEventsIndex(db);
    }

    // shared by onCreate and the migration so the two can never drift apart
    private void createEventsTable(SQLiteDatabase db, String tableName) {
        db.execSQL("CREATE TABLE " + tableName + " ("
                + EVENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + EVENT_NAME + " TEXT NOT NULL, "
                + EVENT_DATE + " TEXT NOT NULL, "
                + EVENT_TIME + " TEXT NOT NULL, "
                + EVENT_DETAILS + " TEXT, "
                + EVENT_OWNER_ID + " INTEGER NOT NULL REFERENCES " + TABLE_USERS + "(" + USER_ID + ") "
                + "ON DELETE CASCADE, "
                + EVENT_REMINDED + " INTEGER NOT NULL DEFAULT 0)");
    }

    // every grid load filters by owner and sorts by date and time, this index covers all three
    private void createEventsIndex(SQLiteDatabase db) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_events_owner_date ON " + TABLE_EVENTS
                + " (" + EVENT_OWNER_ID + ", " + EVENT_DATE + ", " + EVENT_TIME + ")");
    }

    // ───────────────────────────────
    // USER TABLE
    // ───────────────────────────────

    @Override
    public User findByUsername(String username) {
        try (Cursor cursor = getReadableDatabase().query(TABLE_USERS, null,
                USER_NAME + " = ?", new String[]{username}, null, null, null)) {

            if (!cursor.moveToFirst()) {
                return null;
            }

            return new User(
                    cursor.getLong(cursor.getColumnIndexOrThrow(USER_ID)),
                    cursor.getString(cursor.getColumnIndexOrThrow(USER_NAME)),
                    cursor.getString(cursor.getColumnIndexOrThrow(USER_PASSWORD_HASH)),
                    cursor.getString(cursor.getColumnIndexOrThrow(USER_SALT)),
                    cursor.getInt(cursor.getColumnIndexOrThrow(USER_ITERATIONS)),
                    cursor.getString(cursor.getColumnIndexOrThrow(USER_HASH_ALGORITHM)),
                    cursor.getInt(cursor.getColumnIndexOrThrow(USER_FAILED_ATTEMPTS)),
                    cursor.getLong(cursor.getColumnIndexOrThrow(USER_LOCKED_UNTIL)));
        }
    }

    @Override
    public long insertUser(String username, String passwordHash, String salt, int iterations,
                           String hashAlgorithm) {
        ContentValues values = new ContentValues();
        values.put(USER_NAME, username);
        values.put(USER_PASSWORD_HASH, passwordHash);
        values.put(USER_SALT, salt);
        values.put(USER_ITERATIONS, iterations);
        values.put(USER_HASH_ALGORITHM, hashAlgorithm);

        // insert returns -1 instead of throwing when the UNIQUE username rule blocks it
        return getWritableDatabase().insert(TABLE_USERS, null, values);
    }

    @Override
    public void updatePasswordHash(long userId, String passwordHash, String salt, int iterations,
                                   String hashAlgorithm) {
        ContentValues values = new ContentValues();
        values.put(USER_PASSWORD_HASH, passwordHash);
        values.put(USER_SALT, salt);
        values.put(USER_ITERATIONS, iterations);
        values.put(USER_HASH_ALGORITHM, hashAlgorithm);
        updateUser(userId, values);
    }

    @Override
    public void updateLoginState(long userId, int failedAttempts, long lockedUntil) {
        ContentValues values = new ContentValues();
        values.put(USER_FAILED_ATTEMPTS, failedAttempts);
        values.put(USER_LOCKED_UNTIL, lockedUntil);
        updateUser(userId, values);
    }

    // pulls back the phone number this user wants reminders sent to, empty if they never set one
    @Override
    public String getPhoneNumber(long userId) {
        try (Cursor cursor = getReadableDatabase().query(TABLE_USERS, new String[]{USER_PHONE},
                USER_ID + " = ?", new String[]{String.valueOf(userId)}, null, null, null)) {

            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getString(0);
            }
            return "";
        }
    }

    @Override
    public void savePhoneNumber(long userId, String phone) {
        ContentValues values = new ContentValues();
        values.put(USER_PHONE, phone);
        updateUser(userId, values);
    }

    // tells us whether this user has already seen the permission screen once
    @Override
    public boolean wasSmsPrompted(long userId) {
        try (Cursor cursor = getReadableDatabase().query(TABLE_USERS, new String[]{USER_SMS_PROMPTED},
                USER_ID + " = ?", new String[]{String.valueOf(userId)}, null, null, null)) {

            return cursor.moveToFirst() && cursor.getInt(0) == 1;
        }
    }

    @Override
    public void markSmsPrompted(long userId) {
        ContentValues values = new ContentValues();
        values.put(USER_SMS_PROMPTED, 1);
        updateUser(userId, values);
    }

    // every users table update goes through the row id
    private void updateUser(long userId, ContentValues values) {
        getWritableDatabase().update(TABLE_USERS, values, USER_ID + " = ?",
                new String[]{String.valueOf(userId)});
    }

    // ───────────────────────────────
    // EVENT TABLE
    // ───────────────────────────────

    @Override
    public long insertEvent(Event event) {
        ContentValues values = eventValues(event);
        values.put(EVENT_OWNER_ID, event.getOwnerId());
        values.put(EVENT_REMINDED, 0);
        return getWritableDatabase().insert(TABLE_EVENTS, null, values);
    }

    @Override
    public List<Event> getEventsForOwner(long ownerId) {
        return queryEvents(EVENT_OWNER_ID + " = ?", new String[]{String.valueOf(ownerId)});
    }

    @Override
    public Event getEvent(long eventId, long ownerId) {
        List<Event> found = queryEvents(WHERE_ID_AND_OWNER,
                new String[]{String.valueOf(eventId), String.valueOf(ownerId)});
        return found.isEmpty() ? null : found.get(0);
    }

    @Override
    public List<Event> getUnremindedEventsOn(String storedDate, long ownerId) {
        return queryEvents(EVENT_OWNER_ID + " = ? AND " + EVENT_DATE + " = ? AND " + EVENT_REMINDED + " = 0",
                new String[]{String.valueOf(ownerId), storedDate});
    }

    /**
     * UPDATE, the reminded flag resets to 0 because a moved event deserves a fresh reminder
     * The owner check means a forged event id from another account changes nothing
     */
    @Override
    public boolean updateEvent(Event event) {
        ContentValues values = eventValues(event);
        values.put(EVENT_REMINDED, 0);

        int rowsChanged = getWritableDatabase().update(TABLE_EVENTS, values, WHERE_ID_AND_OWNER,
                new String[]{String.valueOf(event.getId()), String.valueOf(event.getOwnerId())});
        return rowsChanged > 0;
    }

    @Override
    public boolean deleteEvent(long eventId, long ownerId) {
        int rowsDeleted = getWritableDatabase().delete(TABLE_EVENTS, WHERE_ID_AND_OWNER,
                new String[]{String.valueOf(eventId), String.valueOf(ownerId)});
        return rowsDeleted > 0;
    }

    @Override
    public boolean markReminded(long eventId, long ownerId) {
        ContentValues values = new ContentValues();
        values.put(EVENT_REMINDED, 1);
        int rowsChanged = getWritableDatabase().update(TABLE_EVENTS, values, WHERE_ID_AND_OWNER,
                new String[]{String.valueOf(eventId), String.valueOf(ownerId)});
        return rowsChanged > 0;
    }

    // the four columns the user can actually edit, shared by insert and update
    private ContentValues eventValues(Event event) {
        ContentValues values = new ContentValues();
        values.put(EVENT_NAME, event.getName());
        values.put(EVENT_DATE, event.getDate());
        values.put(EVENT_TIME, event.getTime());
        values.put(EVENT_DETAILS, event.getDetails());
        return values;
    }

    /**
     * Runs one events query and turns every row into an Event
     * Version 1.0 had this cursor mapping copied into two methods, now there is one copy
     */
    private List<Event> queryEvents(String selection, String[] args) {
        List<Event> events = new ArrayList<>();

        // try-with-resources closes the cursor even if a column lookup throws
        try (Cursor cursor = getReadableDatabase().query(TABLE_EVENTS, null, selection, args,
                null, null, SOONEST_FIRST)) {

            int idColumn = cursor.getColumnIndexOrThrow(EVENT_ID);
            int nameColumn = cursor.getColumnIndexOrThrow(EVENT_NAME);
            int dateColumn = cursor.getColumnIndexOrThrow(EVENT_DATE);
            int timeColumn = cursor.getColumnIndexOrThrow(EVENT_TIME);
            int detailsColumn = cursor.getColumnIndexOrThrow(EVENT_DETAILS);
            int ownerColumn = cursor.getColumnIndexOrThrow(EVENT_OWNER_ID);
            int remindedColumn = cursor.getColumnIndexOrThrow(EVENT_REMINDED);

            while (cursor.moveToNext()) {
                events.add(new Event(
                        cursor.getLong(idColumn),
                        cursor.getString(nameColumn),
                        cursor.getString(dateColumn),
                        cursor.getString(timeColumn),
                        cursor.getString(detailsColumn),
                        cursor.getLong(ownerColumn),
                        cursor.getInt(remindedColumn) == 1));
            }
        }
        return events;
    }
}
