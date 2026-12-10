//============================================================================
// Name        : EventStore.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Interface for the events table. Every method takes the owner's
//               user id, which closes the hole in version 1.0 where get, update,
//               and delete only checked the event id and never who owned it
//============================================================================

package com.example.greereventtracker.data;

import java.util.List;

/**
 * The only ways the rest of the app can touch the events table
 * There is no method that works on an event without also matching its owner
 */
public interface EventStore {

    // CREATE, returns the new row id or -1 if the insert failed
    long insertEvent(Event event);

    // READ, every event for one owner, soonest first
    List<Event> getEventsForOwner(long ownerId);

    // READ, one event, null if it doesn't exist or belongs to someone else
    Event getEvent(long eventId, long ownerId);

    // READ, the events on one date that still need a text reminder
    List<Event> getUnremindedEventsOn(String storedDate, long ownerId);

    // UPDATE, only changes the row if the id and the owner both match
    boolean updateEvent(Event event);

    // DELETE, only removes the row if the id and the owner both match
    boolean deleteEvent(long eventId, long ownerId);

    // flags an event so the same reminder never goes out twice
    boolean markReminded(long eventId, long ownerId);
}
