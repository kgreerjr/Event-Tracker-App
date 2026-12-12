//============================================================================
// Name        : ReminderSender.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Builds and sends the reminder texts for today's events. New in
//               version 2.0, this used to live inside EventGridActivity. It
//               holds the application context so the grid ViewModel doesn't
//               need one, which keeps the ViewModel from leaking an Activity
//============================================================================

package com.example.greereventtracker.util;

import android.content.Context;

import com.example.greereventtracker.R;
import com.example.greereventtracker.data.Event;
import com.example.greereventtracker.data.EventRepository;

import java.util.List;

/**
 * Texts the user about any of today's events they haven't been reminded about yet
 */
public class ReminderSender {

    // instance variables
    private final Context appContext;

    public ReminderSender(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public boolean hasPermission() {
        return SmsHelper.hasSmsPermission(appContext);
    }

    /**
     * Sends today's reminders and returns how many failed
     * An event is only marked reminded when its text actually went out, version 1.0
     * marked it either way, so one failed send meant that reminder was lost for good
     */
    public int sendDueReminders(EventRepository events, String phone) {
        if (phone == null || phone.isEmpty() || !hasPermission()) {
            return 0;
        }

        int failures = 0;
        List<Event> due = events.getUnremindedEventsOn(EventFormat.today());

        for (Event event : due) {
            String message = appContext.getString(R.string.sms_reminder_body,
                    event.getName(), EventFormat.toDisplayTime(event.getTime()));

            if (SmsHelper.sendReminder(appContext, phone, message)) {
                events.markReminded(event.getId());
            } else {
                failures++;
            }
        }
        return failures;
    }
}
