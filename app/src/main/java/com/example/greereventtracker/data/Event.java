//============================================================================
// Name        : Event.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Model for one row of the events table. Version 2.0 ties each
//               event to the owner's user id instead of the username, and the
//               fields are final so an event can't be changed after it's read
//============================================================================

package com.example.greereventtracker.data;

import java.util.Objects;

/**
 * One event the user is keeping track of
 * This is a plain holder class, it carries a row of the events table around the app
 */
public final class Event {

    // used for an event that hasn't been saved to the table yet
    public static final long NEW_EVENT_ID = -1;

    // instance variables
    private final long id; // row id from the events table, -1 until the row is saved
    private final String name;
    private final String date; // stored as yyyy-MM-dd so the grid sorts in real date order
    private final String time; // stored as HH:mm for the same reason
    private final String details; // general information, the user can leave this blank
    private final long ownerId; // user id this event belongs to, replaces the old username owner
    private final boolean reminded; // true once the text reminder has gone out

    public Event(long id, String name, String date, String time, String details,
                 long ownerId, boolean reminded) {
        this.id = id;
        this.name = name;
        this.date = date;
        this.time = time;
        this.details = details == null ? "" : details;
        this.ownerId = ownerId;
        this.reminded = reminded;
    }

    // Accessors (Getters)
    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public String getDetails() {
        return details;
    }

    public long getOwnerId() {
        return ownerId;
    }

    public boolean isReminded() {
        return reminded;
    }

    // the grid adapter uses equals to tell whether a row actually changed and needs redrawing
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Event)) {
            return false;
        }
        Event event = (Event) other;
        return id == event.id && ownerId == event.ownerId && reminded == event.reminded
                && Objects.equals(name, event.name) && Objects.equals(date, event.date)
                && Objects.equals(time, event.time) && Objects.equals(details, event.details);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, date, time, details, ownerId, reminded);
    }
}
