//============================================================================
// Name        : LoginActivity.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Login screen, where the app opens. In version 2.0 this class
//               only reads the fields and shows results, the actual sign in
//               lives in AuthManager and runs off the main thread through
//               LoginViewModel. The password is read as a char array and the
//               field is cleared right away, and no username rides along in
//               the Intent anymore since the session holds who signed in
//============================================================================

package com.example.greereventtracker.ui.login;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.greereventtracker.EventTrackerApp;
import com.example.greereventtracker.R;
import com.example.greereventtracker.ui.AppViewModelFactory;
import com.example.greereventtracker.ui.events.EventGridActivity;
import com.example.greereventtracker.ui.sms.SmsPermissionActivity;

import com.google.android.material.button.MaterialButton;

/**
 * Login screen, handles a returning user signing in and a first time user creating an account
 */
public class LoginActivity extends AppCompatActivity {

    // instance variables
    private LoginViewModel viewModel;
    private EditText editUsername;
    private EditText editPassword;
    private TextView textLoginMessage; // red line under the buttons, holds any error
    private MaterialButton buttonSignIn;
    private MaterialButton buttonCreateAccount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        viewModel = new ViewModelProvider(this, new AppViewModelFactory(EventTrackerApp.from(this)))
                .get(LoginViewModel.class);

        // grab the views we read from and write to
        editUsername = findViewById(R.id.editUsername);
        editPassword = findViewById(R.id.editPassword);
        textLoginMessage = findViewById(R.id.textLoginMessage);
        buttonSignIn = findViewById(R.id.buttonSignIn);
        buttonCreateAccount = findViewById(R.id.buttonCreateAccount);

        buttonSignIn.setOnClickListener(view -> viewModel.signIn(readUsername(), readPasswordAndClear()));
        buttonCreateAccount.setOnClickListener(view ->
                viewModel.createAccount(readUsername(), readPasswordAndClear()));

        observeViewModel();
    }

    // coming back to this screen from the grid signs the user out
    @Override
    protected void onStart() {
        super.onStart();
        viewModel.signOut();
    }

    private void observeViewModel() {

        // grey the buttons out while the hash runs so nobody double taps a second attempt
        viewModel.isBusy().observe(this, busy -> {
            boolean enabled = !Boolean.TRUE.equals(busy);
            buttonSignIn.setEnabled(enabled);
            buttonCreateAccount.setEnabled(enabled);
        });

        // null clears whatever error was showing from the last attempt
        viewModel.getMessage().observe(this, message ->
                textLoginMessage.setText(message == null ? "" : message.resolve(this)));

        viewModel.getNavigation().observe(this, event -> {
            LoginViewModel.Destination destination = event == null ? null : event.take();
            if (destination != null) {
                openNextScreen(destination);
            }
        });
    }

    // usernames can be trimmed, passwords never are
    private String readUsername() {
        return editUsername.getText().toString().trim();
    }

    /**
     * Copies the password out as a char array and wipes the field
     * A char array can be zeroed once it's used, a String sits in memory until garbage collection
     */
    private char[] readPasswordAndClear() {
        Editable typed = editPassword.getText();
        char[] password = new char[typed.length()];
        typed.getChars(0, typed.length(), password, 0);
        typed.clear();
        return password;
    }

    // sends the user to the reminders screen the first time and to their events after that
    private void openNextScreen(LoginViewModel.Destination destination) {
        Class<?> screen = destination == LoginViewModel.Destination.EVENT_GRID
                ? EventGridActivity.class
                : SmsPermissionActivity.class;
        startActivity(new Intent(this, screen));
    }
}
