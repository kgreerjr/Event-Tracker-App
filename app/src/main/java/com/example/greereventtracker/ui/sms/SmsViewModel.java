//============================================================================
// Name        : SmsViewModel.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : ViewModel for the text reminder screen, new in version 2.0.
//               Loads and saves the reminder number on the database thread and
//               validates it first. Version 1.0 saved whatever was typed
//============================================================================

package com.example.greereventtracker.ui.sms;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.greereventtracker.R;
import com.example.greereventtracker.data.UserRepository;
import com.example.greereventtracker.security.InputValidator;
import com.example.greereventtracker.security.ValidationResult;
import com.example.greereventtracker.ui.BackgroundViewModel;
import com.example.greereventtracker.ui.OneTimeEvent;
import com.example.greereventtracker.ui.UiMessage;
import com.example.greereventtracker.ui.ValidationMessages;

import java.util.concurrent.Executor;

/**
 * Holds the reminder number for the signed in user
 */
public class SmsViewModel extends BackgroundViewModel {

    // instance variables
    private final UserRepository userRepository;
    private boolean started = false;

    // one time so a rotation doesn't put the saved number back over what the user is typing
    private final MutableLiveData<OneTimeEvent<String>> savedPhone = new MutableLiveData<>();
    private final MutableLiveData<OneTimeEvent<UiMessage>> toast = new MutableLiveData<>();

    // true means the save went through and the screen can move on to the grid
    private final MutableLiveData<OneTimeEvent<Boolean>> saved = new MutableLiveData<>();

    public SmsViewModel(UserRepository userRepository, Executor databaseExecutor) {
        super(databaseExecutor);
        this.userRepository = userRepository;
    }

    public LiveData<OneTimeEvent<String>> getSavedPhone() {
        return savedPhone;
    }

    public LiveData<OneTimeEvent<UiMessage>> getToast() {
        return toast;
    }

    public LiveData<OneTimeEvent<Boolean>> getSaved() {
        return saved;
    }

    /**
     * Remembers this screen was shown so a returning user goes straight to their events,
     * then loads whatever number the user saved last time
     */
    public void start() {
        if (started) {
            return;
        }
        started = true;

        runInBackground(() -> {
            userRepository.markSmsPrompted();
            savedPhone.postValue(new OneTimeEvent<>(userRepository.getPhoneNumber()));
        });
    }

    /**
     * Saves the number, a blank is fine and just means no reminders
     * A bad number stops here with a message and the user stays on the screen to fix it
     */
    public void savePhoneNumber(String phone, boolean remindersOn) {
        ValidationResult check = InputValidator.validatePhone(phone);
        if (check != ValidationResult.VALID) {
            toast.setValue(new OneTimeEvent<>(ValidationMessages.forResult(check)));
            return;
        }

        runInBackground(() -> {
            userRepository.savePhoneNumber(phone);

            // only worth telling them about if reminders are actually on
            if (remindersOn && !phone.trim().isEmpty()) {
                toast.postValue(new OneTimeEvent<>(new UiMessage(R.string.toast_phone_saved)));
            }
            saved.postValue(new OneTimeEvent<>(true));
        });
    }

    @Override
    protected void onBackgroundError() {
        toast.postValue(new OneTimeEvent<>(new UiMessage(R.string.error_save_failed)));
    }
}
