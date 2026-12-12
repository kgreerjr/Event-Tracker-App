//============================================================================
// Name        : EventRepositoryTest.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : JUnit tests for EventRepository. The main thing being proven is
//               that one user can't read, change, or delete another user's
//               event, which version 1.0 allowed with nothing but an event id
//============================================================================

package com.example.greereventtracker.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.greereventtracker.fakes.FakeEventStore;
import com.example.greereventtracker.security.SessionManager;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

public class EventRepositoryTest {

    private static final long ALICE = 1;
    private static final long BOB = 2;

    // instance variables
    private FakeEventStore store;
    private SessionManager session;
    private EventRepository repository;

    @Before
    public void setUp() {
        store = new FakeEventStore();
        session = new SessionManager();
        repository = new EventRepository(store, session);
    }

    // signs Bob in, saves one event for him, then signs Alice in and returns Bob's event id
    private long bobsEventId() {
        session.start(BOB, "bob");
        repository.saveEvent(Event.NEW_EVENT_ID, "Bob's surgery", "2026-12-01", "08:00", "private");
        long id = repository.getMyEvents().get(0).getId();
        session.start(ALICE, "alice");
        return id;
    }

    // test that a saved event belongs to whoever is signed in
    @Test
    public void saveUsesSessionOwner() {
        session.start(ALICE, "alice");
        assertTrue(repository.saveEvent(Event.NEW_EVENT_ID, "Dentist", "2026-11-20", "09:30", ""));
        assertEquals(ALICE, repository.getMyEvents().get(0).getOwnerId());
    }

    // test that the grid only ever gets the signed in user's events
    @Test
    public void listOnlyShowsOwnEvents() {
        bobsEventId();
        repository.saveEvent(Event.NEW_EVENT_ID, "Dentist", "2026-11-20", "09:30", "");

        List<Event> mine = repository.getMyEvents();
        assertEquals(1, mine.size());
        assertEquals("Dentist", mine.get(0).getName());
    }

    // test that Alice can't open Bob's event by its id
    @Test
    public void cantReadSomeoneElsesEvent() {
        long bobs = bobsEventId();
        assertNull(repository.getMyEvent(bobs));
    }

    // test that Alice can't overwrite Bob's event by its id
    @Test
    public void cantUpdateSomeoneElsesEvent() {
        long bobs = bobsEventId();
        assertFalse(repository.saveEvent(bobs, "Hacked", "2026-12-01", "08:00", ""));
        assertEquals("Bob's surgery", store.peek(bobs).getName());
    }

    // test that Alice can't delete Bob's event by its id
    @Test
    public void cantDeleteSomeoneElsesEvent() {
        long bobs = bobsEventId();
        assertFalse(repository.deleteMyEvent(bobs));
        assertNotNull(store.peek(bobs));
    }

    // test that Alice can't mark Bob's reminder as sent
    @Test
    public void cantMarkSomeoneElsesReminder() {
        long bobs = bobsEventId();
        assertFalse(repository.markReminded(bobs));
        assertFalse(store.peek(bobs).isReminded());
    }

    // test that the owner can still update and delete their own event
    @Test
    public void ownerCanUpdateAndDelete() {
        session.start(ALICE, "alice");
        repository.saveEvent(Event.NEW_EVENT_ID, "Dentist", "2026-11-20", "09:30", "");
        long id = repository.getMyEvents().get(0).getId();

        assertTrue(repository.saveEvent(id, "Dentist (moved)", "2026-11-21", "10:00", ""));
        assertEquals("Dentist (moved)", repository.getMyEvent(id).getName());
        assertTrue(repository.deleteMyEvent(id));
        assertTrue(repository.getMyEvents().isEmpty());
    }

    // test that moving an event clears the reminded flag so the new date gets its own text
    @Test
    public void updateResetsReminder() {
        session.start(ALICE, "alice");
        repository.saveEvent(Event.NEW_EVENT_ID, "Dentist", "2026-11-20", "09:30", "");
        long id = repository.getMyEvents().get(0).getId();
        repository.markReminded(id);
        assertTrue(repository.getMyEvent(id).isReminded());

        repository.saveEvent(id, "Dentist", "2026-11-22", "09:30", "");
        assertFalse(repository.getMyEvent(id).isReminded());
    }

    // test that bad input is stopped in the repository and never reaches the table
    @Test
    public void invalidEventNeverReachesStore() {
        session.start(ALICE, "alice");
        assertFalse(repository.saveEvent(Event.NEW_EVENT_ID, "", "2026-11-20", "09:30", ""));
        assertFalse(repository.saveEvent(Event.NEW_EVENT_ID, "Dentist", "2026-02-30", "09:30", ""));
        assertEquals(0, store.getWriteCount());
    }

    // test that the name and details get trimmed before saving
    @Test
    public void saveTrimsText() {
        session.start(ALICE, "alice");
        repository.saveEvent(Event.NEW_EVENT_ID, "  Dentist  ", "2026-11-20", "09:30", "  floss  ");
        Event saved = repository.getMyEvents().get(0);
        assertEquals("Dentist", saved.getName());
        assertEquals("floss", saved.getDetails());
    }

    // test that the grid comes back soonest first
    @Test
    public void eventsComeBackSoonestFirst() {
        session.start(ALICE, "alice");
        repository.saveEvent(Event.NEW_EVENT_ID, "Later", "2026-12-01", "08:00", "");
        repository.saveEvent(Event.NEW_EVENT_ID, "Sooner", "2026-11-20", "17:00", "");
        repository.saveEvent(Event.NEW_EVENT_ID, "Soonest", "2026-11-20", "09:00", "");

        List<Event> mine = repository.getMyEvents();
        assertEquals("Soonest", mine.get(0).getName());
        assertEquals("Sooner", mine.get(1).getName());
        assertEquals("Later", mine.get(2).getName());
    }

    // test that only today's unreminded events come back for reminders
    @Test
    public void onlyUnremindedEventsForTheDate() {
        session.start(ALICE, "alice");
        repository.saveEvent(Event.NEW_EVENT_ID, "Today one", "2026-11-14", "09:00", "");
        repository.saveEvent(Event.NEW_EVENT_ID, "Today two", "2026-11-14", "10:00", "");
        repository.saveEvent(Event.NEW_EVENT_ID, "Tomorrow", "2026-11-15", "09:00", "");
        repository.markReminded(repository.getMyEvents().get(0).getId());

        List<Event> due = repository.getUnremindedEventsOn("2026-11-14");
        assertEquals(1, due.size());
        assertEquals("Today two", due.get(0).getName());
    }

    // test that nothing runs when nobody is signed in
    @Test(expected = IllegalStateException.class)
    public void noSessionNoData() {
        repository.getMyEvents();
    }

    // test that signing out cuts off access right away
    @Test(expected = IllegalStateException.class)
    public void signOutEndsAccess() {
        session.start(ALICE, "alice");
        session.clear();
        repository.saveEvent(Event.NEW_EVENT_ID, "Dentist", "2026-11-20", "09:30", "");
    }
}
