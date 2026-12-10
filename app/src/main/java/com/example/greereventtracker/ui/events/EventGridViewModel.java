//============================================================================
// Name        : EventGridViewModel.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : ViewModel for the event grid, new in version 2.0. Loading,
//               deleting, and sending today's reminders all used to run inside
//               EventGridActivity on the main thread. Now they run here on the
//               database thread and the grid just watches the results
//============================================================================

package com.example.greereventtracker.ui.events;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.greereventtracker.R;
import com.example.greereventtracker.data.Event;
import com.example.greereventtracker.data.EventRepository;
import com.example.greereventtracker.data.UserRepository;
import com.example.greereventtracker.ui.BackgroundViewModel;
import com.example.greereventtracker.ui.OneTimeEvent;
import com.example.greereventtracker.ui.UiMessage;
import com.example.greereventtracker.util.ReminderSender;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

/**
 * Holds the signed in user's events and handles delete and reminders
 */
public class EventGridViewModel extends BackgroundViewModel {

    // instance variables
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final ReminderSender reminderSender;

    private final MutableLiveData<List<Event>> events = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<OneTimeEvent<UiMessage>> toast = new MutableLiveData<>();
    private volatile boolean reminderFailureShown = false; // only tell the user once per visit

    public EventGridViewModel(EventRepository eventRepository, UserRepository userRepository,
                              ReminderSender reminderSender, Executor databaseExecutor) {
        super(databaseExecutor);
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.reminderSender = reminderSender;
    }

    public LiveData<List<Event>> getEvents() {
        return events;
    }

    public LiveData<OneTimeEvent<UiMessage>> getToast() {
        return toast;
    }

    /**
     * READ, reloads the grid and then sends any reminders due today
     * The grid calls this every time it comes forward so it never shows stale data
     */
    public void refresh() {
        runInBackground(() -> {
            events.postValue(eventRepository.getMyEvents());
            sendRemindersForToday();
        });
    }

    // DELETE, the Activity already asked the user to confirm before calling this
    public void delete(Event event) {
        runInBackground(() -> {
            if (eventRepository.deleteMyEvent(event.getId())) {
                events.postValue(eventRepository.getMyEvents());
                toast.postValue(new OneTimeEvent<>(new UiMessage(R.string.toast_deleted)));
            } else {
                toast.postValue(new OneTimeEvent<>(new UiMessage(R.string.error_delete_failed)));
            }
        });
    }

    /**
     * Texts the user about today's events, does nothing at all without permission or a number
     * Runs on the database thread, which it's already on when refresh calls it
     */
    private void sendRemindersForToday() {
        if (!reminderSender.hasPermission()) {
            return;
        }

        int failures = reminderSender.sendDueReminders(eventRepository, userRepository.getPhoneNumber());
        if (failures > 0 && !reminderFailureShown) {
            reminderFailureShown = true;
            toast.postValue(new OneTimeEvent<>(new UiMessage(R.string.error_reminder_failed, failures)));
        }
    }

    @Override
    protected void onBackgroundError() {
        toast.postValue(new OneTimeEvent<>(new UiMessage(R.string.error_load_failed)));
    }
}
