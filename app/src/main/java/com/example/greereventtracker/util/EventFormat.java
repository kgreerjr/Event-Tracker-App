//============================================================================
// Name        : EventFormat.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Date and time formatting in one place. Version 2.0 moves it
//               into the util package, switches today() to java.time, and
//               stops toDisplayTime from crashing on a bad stored value
//============================================================================

package com.example.greereventtracker.util;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Small helper that keeps date and time formatting in one place
 * The database stores yyyy-MM-dd and HH:mm so the grid can sort correctly,
 * but the user should never see those, so everything gets converted here
 */
public final class EventFormat {

    // nobody needs to build one of these, every method is static
    private EventFormat() {
    }

    // build the yyyy-MM-dd string the database wants out of picker values
    public static String toStoredDate(int year, int month, int dayOfMonth) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
    }

    // build the HH:mm string the database wants out of picker values
    public static String toStoredTime(int hourOfDay, int minute) {
        return String.format(Locale.US, "%02d:%02d", hourOfDay, minute);
    }

    // turn yyyy-MM-dd back into the MM/DD/YYYY the user expects to read
    public static String toDisplayDate(String storedDate) {

        // anything that is not a full stored date just gets handed back as is
        if (storedDate == null || storedDate.length() != 10) {
            return storedDate;
        }

        String year = storedDate.substring(0, 4);
        String month = storedDate.substring(5, 7);
        String day = storedDate.substring(8, 10);
        return month + "/" + day + "/" + year;
    }

    // turn HH:mm back into a friendly 9:00 AM style time
    public static String toDisplayTime(String storedTime) {

        if (storedTime == null || storedTime.length() != 5) {
            return storedTime;
        }

        // updated - version 1.0 would crash here if the hour wasn't a number
        int hour;
        try {
            hour = Integer.parseInt(storedTime.substring(0, 2));
        } catch (NumberFormatException e) {
            return storedTime;
        }
        String minute = storedTime.substring(3, 5);

        // midnight and noon both read as 12 on a clock, everything past noon rolls back
        String suffix = hour < 12 ? "AM" : "PM";
        int displayHour = hour % 12;
        if (displayHour == 0) {
            displayHour = 12;
        }

        return displayHour + ":" + minute + " " + suffix;
    }

    // today's date in the stored format, used to decide which events need a reminder
    public static String today() {
        return LocalDate.now().toString(); // LocalDate's toString is already yyyy-MM-dd
    }
}
