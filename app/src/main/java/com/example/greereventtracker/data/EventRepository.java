//============================================================================
// Name        : EventRepository.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : The only path from the screens to the events table, part of
//               the MVVM restructure. The owner always comes from the session,
//               never from the caller, and every save is validated here even
//               if the screen already checked it. Methods run synchronously so
//               they're easy to test, the ViewModels put them on a background
//               thread
//============================================================================

package com.example.greereventtracker.data;

import com.example.greereventtracker.security.InputValidator;
import com.example.greereventtracker.security.SessionManager;
import com.example.greereventtracker.security.ValidationResult;

import java.util.List;

/**
 * Event reads and writes for whoever is signed in right now
 * Nothing in here takes an owner as a parameter, so no screen can ask for someone else's events
 */
public final class EventRepository {

    // instance variables
    private final EventStore store;
    private final SessionManager session;

    public EventRepository(EventStore store, SessionManager session) {
        this.store = store;
        this.session = session;
    }

    // READ, every event the signed in user owns, soonest first
    public List<Event> getMyEvents() {
        return store.getEventsForOwner(session.requireUserId());
    }

    // READ, one event, null if it's gone or belongs to someone else
    public Event getMyEvent(long eventId) {
        return store.getEvent(eventId, session.requireUserId());
    }

    /**
     * CREATE or UPDATE, depending on whether the id is NEW_EVENT_ID
     * Returns false without touching the table if anything fails validation
     */
    public boolean saveEvent(long eventId, String name, String storedDate, String storedTime,
                             String details) {
        if (InputValidator.validateEvent(name, storedDate, storedTime, details) != ValidationResult.VALID) {
            return false;
        }

        long ownerId = session.requireUserId();
        String cleanDetails = details == null ? "" : details.trim();
        Event event = new Event(eventId, name.trim(), storedDate, storedTime, cleanDetails, ownerId, false);

        if (eventId == Event.NEW_EVENT_ID) {
            return store.insertEvent(event) != -1;
        }

        // update only matches when the id and the owner both line up
        return store.updateEvent(event);
    }

    // DELETE, only works on the signed in user's own event
    public boolean deleteMyEvent(long eventId) {
        return store.deleteEvent(eventId, session.requireUserId());
    }

    // the events on one date that still need a text reminder
    public List<Event> getUnremindedEventsOn(String storedDate) {
        return store.getUnremindedEventsOn(storedDate, session.requireUserId());
    }

    public boolean markReminded(long eventId) {
        return store.markReminded(eventId, session.requireUserId());
    }
}
