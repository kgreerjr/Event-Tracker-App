//============================================================================
// Name        : FakeEventStore.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : In-memory EventStore for the JVM unit tests. It follows the
//               same id-and-owner rule as the SQL in DatabaseHelper, and the
//               instrumented DatabaseHelperTest checks the real SQL does too
//============================================================================

package com.example.greereventtracker.fakes;

import com.example.greereventtracker.data.Event;
import com.example.greereventtracker.data.EventStore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Acts like the events table, a map from event id to row
 */
public class FakeEventStore implements EventStore {

    // instance variables
    private final Map<Long, Event> events = new LinkedHashMap<>();
    private long nextId = 1;
    private int writeCount = 0; // lets a test prove a bad save never reached the table

    public int getWriteCount() {
        return writeCount;
    }

    // reads a row with no owner check, only the tests use this to look behind the repository
    public Event peek(long eventId) {
        return events.get(eventId);
    }

    @Override
    public long insertEvent(Event event) {
        writeCount++;
        long id = nextId++;
        events.put(id, new Event(id, event.getName(), event.getDate(), event.getTime(), event.getDetails(),
                event.getOwnerId(), false));
        return id;
    }

    @Override
    public List<Event> getEventsForOwner(long ownerId) {
        List<Event> mine = new ArrayList<>();
        for (Event event : events.values()) {
            if (event.getOwnerId() == ownerId) {
                mine.add(event);
            }
        }

        // same soonest first order as the SQL
        mine.sort(Comparator.comparing(Event::getDate).thenComparing(Event::getTime));
        return mine;
    }

    @Override
    public Event getEvent(long eventId, long ownerId) {
        Event event = events.get(eventId);
        return event != null && event.getOwnerId() == ownerId ? event : null;
    }

    @Override
    public List<Event> getUnremindedEventsOn(String storedDate, long ownerId) {
        List<Event> due = new ArrayList<>();
        for (Event event : getEventsForOwner(ownerId)) {
            if (event.getDate().equals(storedDate) && !event.isReminded()) {
                due.add(event);
            }
        }
        return due;
    }

    @Override
    public boolean updateEvent(Event event) {
        writeCount++;
        if (getEvent(event.getId(), event.getOwnerId()) == null) {
            return false;
        }
        events.put(event.getId(), new Event(event.getId(), event.getName(), event.getDate(), event.getTime(),
                event.getDetails(), event.getOwnerId(), false));
        return true;
    }

    @Override
    public boolean deleteEvent(long eventId, long ownerId) {
        writeCount++;
        if (getEvent(eventId, ownerId) == null) {
            return false;
        }
        events.remove(eventId);
        return true;
    }

    @Override
    public boolean markReminded(long eventId, long ownerId) {
        Event event = getEvent(eventId, ownerId);
        if (event == null) {
            return false;
        }
        events.put(eventId, new Event(eventId, event.getName(), event.getDate(), event.getTime(),
                event.getDetails(), ownerId, true));
        return true;
    }
}
