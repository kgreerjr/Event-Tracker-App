//============================================================================
// Name        : LoginViewModel.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : ViewModel for the login screen, new in version 2.0. Runs sign
//               in and create account on the database thread, since a 600,000
//               round PBKDF2 hash would freeze the screen on the main thread,
//               and tells the screen what to show through LiveData
//============================================================================

package com.example.greereventtracker.ui.login;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.greereventtracker.R;
import com.example.greereventtracker.data.UserRepository;
import com.example.greereventtracker.security.AuthManager;
import com.example.greereventtracker.security.AuthResult;
import com.example.greereventtracker.security.SessionManager;
import com.example.greereventtracker.ui.BackgroundViewModel;
import com.example.greereventtracker.ui.OneTimeEvent;
import com.example.greereventtracker.ui.UiMessage;
import com.example.greereventtracker.ui.ValidationMessages;

import java.util.concurrent.Executor;

/**
 * Holds the login screen's state so it survives a rotation
 */
public class LoginViewModel extends BackgroundViewModel {

    // where the user goes after a good sign in
    public enum Destination {
        SMS_PERMISSION,
        EVENT_GRID
    }

    // instance variables
    private final AuthManager authManager;
    private final SessionManager session;
    private final UserRepository userRepository;

    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false); // true while hashing
    private final MutableLiveData<UiMessage> message = new MutableLiveData<>(); // red line under the buttons
    private final MutableLiveData<OneTimeEvent<Destination>> navigation = new MutableLiveData<>();

    public LoginViewModel(AuthManager authManager, SessionManager session,
                          UserRepository userRepository, Executor databaseExecutor) {
        super(databaseExecutor);
        this.authManager = authManager;
        this.session = session;
        this.userRepository = userRepository;
    }

    // Accessors (Getters), the screen only ever gets the read-only LiveData
    public LiveData<Boolean> isBusy() {
        return busy;
    }

    public LiveData<UiMessage> getMessage() {
        return message;
    }

    public LiveData<OneTimeEvent<Destination>> getNavigation() {
        return navigation;
    }

    // the login screen coming back into view means the user signed out
    public void signOut() {
        session.clear();
    }

    // sign in on the background thread, AuthManager wipes the password array when it's done
    public void signIn(String username, char[] password) {
        if (Boolean.TRUE.equals(busy.getValue())) {
            return;
        }
        busy.setValue(true);
        runInBackground(() -> handleResult(authManager.signIn(username, password)));
    }

    // create account on the background thread, same rules as signIn
    public void createAccount(String username, char[] password) {
        if (Boolean.TRUE.equals(busy.getValue())) {
            return;
        }
        busy.setValue(true);
        runInBackground(() -> handleResult(authManager.createAccount(username, password)));
    }

    /**
     * Turns what AuthManager said into a message or a screen change
     * Runs on the background thread, so everything goes out through postValue
     */
    private void handleResult(AuthResult result) {
        switch (result.getStatus()) {
            case SUCCESS:
                session.start(result.getUserId(), result.getUsername());

                // first sign in gets the permission ask, per the flow planned in CS 360 Project One
                Destination next = userRepository.wasSmsPrompted()
                        ? Destination.EVENT_GRID
                        : Destination.SMS_PERMISSION;
                message.postValue(null);
                navigation.postValue(new OneTimeEvent<>(next));
                break;
            case LOCKED:
                message.postValue(new UiMessage(R.string.error_account_locked, result.getMinutesLeft()));
                break;
            case INVALID_INPUT:
                message.postValue(ValidationMessages.forResult(result.getValidation()));
                break;
            case USERNAME_TAKEN:
                message.postValue(new UiMessage(R.string.error_username_taken));
                break;
            case FAILED:
            default:
                message.postValue(new UiMessage(R.string.error_bad_credentials));
                break;
        }
        busy.postValue(false);
    }

    /**
     * Fails closed - if hashing or the database throws, the user just isn't signed in
     * Version 1.0 fell back to the plain password instead
     */
    @Override
    protected void onBackgroundError() {
        session.clear();
        message.postValue(new UiMessage(R.string.error_sign_in_unavailable));
        busy.postValue(false);
    }
}
