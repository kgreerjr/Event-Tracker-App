//============================================================================
// Name        : Event.java
// Author      : Kenneth Greer Jr
//============================================================================

package com.example.greereventtracker;

/**
 * One event the user is keeping track of
 * This is a plain holder class, it carries a row of the events table around the app
 */
public class Event {

    // instance variables
    private long id; // row id from the events table, -1 until the row is saved
    private String name;
    private String date; // stored as yyyy-MM-dd so the grid sorts in real date order
    private String time; // stored as HH:mm for the same reason
    private String details; // general information, the user can leave this blank
    private String owner; // username this event belongs to
    private int reminded; // 1 once the text reminder has gone out, keeps it from sending twice

    // used when the user is creating a brand new event
    public Event(String name, String date, String time, String details, String owner) {
        this(-1, name, date, time, details, owner, 0);
    }

    // used when an event is read back out of the database
    public Event(long id, String name, String date, String time, String details, String owner, int reminded) {
        this.id = id;
        this.name = name;
        this.date = date;
        this.time = time;
        this.details = details;
        this.owner = owner;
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

    public String getOwner() {
        return owner;
    }

    public int getReminded() {
        return reminded;
    }

    // Mutators (Setters)
    public void setId(long id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public void setReminded(int reminded) {
        this.reminded = reminded;
    }
}
