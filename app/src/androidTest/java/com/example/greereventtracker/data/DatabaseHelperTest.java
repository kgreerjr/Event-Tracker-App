//============================================================================
// Name        : DatabaseHelperTest.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Instrumented tests that run on an emulator or phone against
//               real SQLite. They prove the owner check is in the SQL itself,
//               not just the fakes, and that a version 1 database comes through
//               the migration with every user and event still there
//============================================================================

package com.example.greereventtracker.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.greereventtracker.security.AuthManager;
import com.example.greereventtracker.security.AuthResult;
import com.example.greereventtracker.security.PasswordHasher;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RunWith(AndroidJUnit4.class)
public class DatabaseHelperTest {

    // instance variables
    private Context context;
    private DatabaseHelper database;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase(DatabaseHelper.DATABASE_NAME);
    }

    @After
    public void tearDown() {
        if (database != null) {
            database.close();
        }
        context.deleteDatabase(DatabaseHelper.DATABASE_NAME);
    }

    // test that the real SQL refuses to read, update, delete, or mark another user's event
    @Test
    public void ownerCheckIsInTheSql() {
        database = new DatabaseHelper(context);
        long alice = database.insertUser("alice", "h", "s", 1, PasswordHasher.ALGORITHM_PBKDF2);
        long bob = database.insertUser("bob", "h", "s", 1, PasswordHasher.ALGORITHM_PBKDF2);
        long bobsEvent = database.insertEvent(
                new Event(Event.NEW_EVENT_ID, "Bob's surgery", "2026-12-01", "08:00", "", bob, false));

        assertNull(database.getEvent(bobsEvent, alice));
        assertFalse(database.updateEvent(
                new Event(bobsEvent, "Hacked", "2026-12-01", "08:00", "", alice, false)));
        assertFalse(database.deleteEvent(bobsEvent, alice));
        assertFalse(database.markReminded(bobsEvent, alice));

        // Bob's event is untouched
        Event check = database.getEvent(bobsEvent, bob);
        assertNotNull(check);
        assertEquals("Bob's surgery", check.getName());
        assertFalse(check.isReminded());
    }

    // test that the UNIQUE rule stops a second account with the same username
    @Test
    public void duplicateUsernameInsertFails() {
        database = new DatabaseHelper(context);
        assertTrue(database.insertUser("kenny", "h", "s", 1, PasswordHasher.ALGORITHM_PBKDF2) > 0);
        assertEquals(-1, database.insertUser("kenny", "h", "s", 1, PasswordHasher.ALGORITHM_PBKDF2));
    }

    // test that an event can't be saved for a user id that doesn't exist, the foreign key blocks it
    @Test
    public void foreignKeyBlocksOrphanEvent() {
        database = new DatabaseHelper(context);
        long id = database.insertEvent(
                new Event(Event.NEW_EVENT_ID, "Orphan", "2026-12-01", "08:00", "", 999, false));
        assertEquals(-1, id);
    }

    /**
     * Test that a version 1 database upgrades without losing anything
     * Builds the exact version 1.0 tables by hand, then lets DatabaseHelper open the file
     */
    @Test
    public void versionOneDatabaseMigrates() throws Exception {
        String legacyHash = sha256Hex("oldpass");

        File file = context.getDatabasePath(DatabaseHelper.DATABASE_NAME);
        file.getParentFile().mkdirs();
        SQLiteDatabase v1 = SQLiteDatabase.openOrCreateDatabase(file, null);
        v1.execSQL("CREATE TABLE users (_id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT NOT NULL UNIQUE, "
                + "password TEXT NOT NULL, phone TEXT, sms_prompted INTEGER DEFAULT 0)");
        v1.execSQL("CREATE TABLE events (_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, "
                + "date TEXT NOT NULL, time TEXT NOT NULL, details TEXT, owner TEXT NOT NULL, "
                + "reminded INTEGER DEFAULT 0)");
        v1.execSQL("INSERT INTO users (username, password, phone, sms_prompted) VALUES ('kenny', '"
                + legacyHash + "', '5551234567', 1)");
        v1.execSQL("INSERT INTO events (name, date, time, details, owner, reminded) "
                + "VALUES ('Dentist', '2026-11-20', '09:30', 'floss', 'kenny', 1)");
        v1.setVersion(1);
        v1.close();

        database = new DatabaseHelper(context);

        // the user is still there, marked legacy, with their settings kept
        User user = database.findByUsername("kenny");
        assertNotNull(user);
        assertEquals(PasswordHasher.ALGORITHM_LEGACY, user.getHashAlgorithm());
        assertEquals(legacyHash, user.getPasswordHash());
        assertEquals("5551234567", database.getPhoneNumber(user.getId()));
        assertTrue(database.wasSmsPrompted(user.getId()));

        // the event moved from the username owner to the user id owner
        Event event = database.getEventsForOwner(user.getId()).get(0);
        assertEquals("Dentist", event.getName());
        assertTrue(event.isReminded());

        // and the old password still works once, then the row is PBKDF2
        AuthManager auth = new AuthManager(database, new PasswordHasher(1_000), System::currentTimeMillis);
        AuthResult result = auth.signIn("kenny", "oldpass".toCharArray());
        assertEquals(AuthResult.Status.SUCCESS, result.getStatus());
        assertEquals(PasswordHasher.ALGORITHM_PBKDF2, database.findByUsername("kenny").getHashAlgorithm());
    }

    // builds the exact hex string version 1.0 saved for a password
    private static String sha256Hex(String password) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(password.getBytes(StandardCharsets.UTF_8));
        StringBuilder builder = new StringBuilder();
        for (byte b : digest) {
            builder.append(String.format("%02x", b));
        }
        return builder.toString();
    }
}
