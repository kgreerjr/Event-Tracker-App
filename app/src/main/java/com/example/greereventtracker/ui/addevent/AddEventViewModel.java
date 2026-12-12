//============================================================================
// Name        : AddEventViewModel.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : ViewModel for the add and edit form, new in version 2.0. Keeps
//               the picked date and time so a rotation doesn't wipe them,
//               validates before saving, and does the read and the save on the
//               database thread. The event is always loaded through the owner
//               check, so a forged event id just closes the form
//============================================================================

package com.example.greereventtracker.ui.addevent;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.greereventtracker.R;
import com.example.greereventtracker.data.Event;
import com.example.greereventtracker.data.EventRepository;
import com.example.greereventtracker.security.InputValidator;
import com.example.greereventtracker.security.ValidationResult;
import com.example.greereventtracker.ui.BackgroundViewModel;
import com.example.greereventtracker.ui.OneTimeEvent;
import com.example.greereventtracker.ui.UiMessage;
import com.example.greereventtracker.ui.ValidationMessages;

import java.util.concurrent.Executor;

/**
 * Holds the form's state for adding a new event or editing one the user owns
 */
public class AddEventViewModel extends BackgroundViewModel {

    // instance variables
    private final EventRepository eventRepository;
    private long eventId = Event.NEW_EVENT_ID; // stays NEW_EVENT_ID the whole time when the user is adding
    private boolean started = false;

    // what actually goes in the database, the form only shows the pretty version
    private final MutableLiveData<String> storedDate = new MutableLiveData<>("");
    private final MutableLiveData<String> storedTime = new MutableLiveData<>("");

    // one time so a rotation doesn't refill the form over what the user already changed
    private final MutableLiveData<OneTimeEvent<Event>> loadedEvent = new MutableLiveData<>();
    private final MutableLiveData<OneTimeEvent<UiMessage>> toast = new MutableLiveData<>();

    // carries the success toast once a save goes through
    private final MutableLiveData<OneTimeEvent<UiMessage>> finished = new MutableLiveData<>();

    // fires when the event to edit is gone or belongs to someone else
    private final MutableLiveData<OneTimeEvent<Boolean>> closeScreen = new MutableLiveData<>();

    public AddEventViewModel(EventRepository eventRepository, Executor databaseExecutor) {
        super(databaseExecutor);
        this.eventRepository = eventRepository;
    }

    // Accessors (Getters)
    public LiveData<String> getStoredDate() {
        return storedDate;
    }

    public LiveData<String> getStoredTime() {
        return storedTime;
    }

    public LiveData<OneTimeEvent<Event>> getLoadedEvent() {
        return loadedEvent;
    }

    public LiveData<OneTimeEvent<UiMessage>> getToast() {
        return toast;
    }

    public LiveData<OneTimeEvent<UiMessage>> getFinished() {
        return finished;
    }

    public LiveData<OneTimeEvent<Boolean>> getCloseScreen() {
        return closeScreen;
    }

    public boolean isEditing() {
        return eventId != Event.NEW_EVENT_ID;
    }

    /**
     * Called once from onCreate with the id the grid sent over
     * Editing loads the event through the owner check, if it's gone or not this user's the form closes
     */
    public void start(long requestedId) {
        if (started) {
            return;
        }
        started = true;
        eventId = requestedId;

        if (!isEditing()) {
            return;
        }

        runInBackground(() -> {
            Event event = eventRepository.getMyEvent(eventId);
            if (event == null) {
                closeScreen.postValue(new OneTimeEvent<>(true));
                return;
            }
            storedDate.postValue(event.getDate());
            storedTime.postValue(event.getTime());
            loadedEvent.postValue(new OneTimeEvent<>(event));
        });
    }

    // the pickers hand back values that are already in the stored format
    public void setStoredDate(String date) {
        storedDate.setValue(date);
    }

    public void setStoredTime(String time) {
        storedTime.setValue(time);
    }

    /**
     * CREATE or UPDATE
     * Checks the input here first for a quick message, and the repository checks it again before it saves
     */
    public void save(String name, String details) {
        String date = storedDate.getValue();
        String time = storedTime.getValue();

        ValidationResult check = InputValidator.validateEvent(name, date, time, details);
        if (check != ValidationResult.VALID) {
            toast.setValue(new OneTimeEvent<>(ValidationMessages.forResult(check)));
            return;
        }

        runInBackground(() -> {
            if (eventRepository.saveEvent(eventId, name, date, time, details)) {
                int saved = isEditing() ? R.string.toast_updated : R.string.toast_saved;
                finished.postValue(new OneTimeEvent<>(new UiMessage(saved)));
            } else {
                toast.postValue(new OneTimeEvent<>(new UiMessage(R.string.error_save_failed)));
            }
        });
    }

    @Override
    protected void onBackgroundError() {
        toast.postValue(new OneTimeEvent<>(new UiMessage(R.string.error_save_failed)));
    }
}
