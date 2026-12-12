//============================================================================
// Name        : SignedInActivity.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Base class for every screen behind the login. If there's no
//               session, for instance after Android killed the app or someone
//               tried to launch a screen directly, it sends the user back to
//               sign in instead of loading data for nobody
//============================================================================

package com.example.greereventtracker.ui;

import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.greereventtracker.EventTrackerApp;
import com.example.greereventtracker.ui.login.LoginActivity;

/**
 * Shared session check and ViewModel lookup for the signed in screens
 */
public abstract class SignedInActivity extends AppCompatActivity {

    /**
     * Returns true when someone is signed in
     * Returns false and heads back to the login screen when nobody is, so onCreate should stop there
     */
    protected boolean ensureSignedIn() {
        if (EventTrackerApp.from(this).getSession().isSignedIn()) {
            return true;
        }

        // clear the back stack so the user can't back into a screen with no session
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
        return false;
    }

    // every screen gets its ViewModel through the same factory
    protected <T extends ViewModel> T getViewModel(Class<T> modelClass) {
        return new ViewModelProvider(this, new AppViewModelFactory(EventTrackerApp.from(this)))
                .get(modelClass);
    }
}
