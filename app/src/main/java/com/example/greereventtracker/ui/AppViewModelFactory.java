//============================================================================
// Name        : AppViewModelFactory.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Hands each ViewModel the repositories and background thread it
//               needs. Passing them in, instead of letting a ViewModel grab them
//               itself, keeps each ViewModel's dependencies out in the open
//============================================================================

package com.example.greereventtracker.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.greereventtracker.EventTrackerApp;
import com.example.greereventtracker.ui.addevent.AddEventViewModel;
import com.example.greereventtracker.ui.events.EventGridViewModel;
import com.example.greereventtracker.ui.login.LoginViewModel;
import com.example.greereventtracker.ui.sms.SmsViewModel;

/**
 * Builds every ViewModel in the app with its dependencies already filled in
 */
public class AppViewModelFactory implements ViewModelProvider.Factory {

    // instance variables
    private final EventTrackerApp app;

    public AppViewModelFactory(EventTrackerApp app) {
        this.app = app;
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked") // each branch builds exactly the class that was asked for
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass == LoginViewModel.class) {
            return (T) new LoginViewModel(app.getAuthManager(), app.getSession(),
                    app.getUserRepository(), app.getDatabaseExecutor());
        }
        if (modelClass == EventGridViewModel.class) {
            return (T) new EventGridViewModel(app.getEventRepository(), app.getUserRepository(),
                    app.getReminderSender(), app.getDatabaseExecutor());
        }
        if (modelClass == AddEventViewModel.class) {
            return (T) new AddEventViewModel(app.getEventRepository(), app.getDatabaseExecutor());
        }
        if (modelClass == SmsViewModel.class) {
            return (T) new SmsViewModel(app.getUserRepository(), app.getDatabaseExecutor());
        }
        throw new IllegalArgumentException("Unknown ViewModel " + modelClass.getName());
    }
}
