//============================================================================
// Name        : LoginActivity.java
// Author      : Kenneth Greer Jr
//============================================================================

package com.example.greereventtracker;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

/**
 * Login screen, this is where the app opens
 * Handles a returning user signing in and a first time user creating an account,
 * both against the users table in the database
 */
public class LoginActivity extends AppCompatActivity {

    // key the other screens read to find out who is signed in
    public static final String EXTRA_USERNAME = "com.example.greereventtracker.USERNAME";

    // instance variables
    private DatabaseHelper database;
    private EditText editUsername;
    private EditText editPassword;
    private TextView textLoginMessage; // red line under the buttons, holds any error

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // opening the helper here also creates the database file on a first run
        database = new DatabaseHelper(this);

        // grab the views we read from and write to
        editUsername = findViewById(R.id.editUsername);
        editPassword = findViewById(R.id.editPassword);
        textLoginMessage = findViewById(R.id.textLoginMessage);

        MaterialButton buttonSignIn = findViewById(R.id.buttonSignIn);
        MaterialButton buttonCreateAccount = findViewById(R.id.buttonCreateAccount);

        buttonSignIn.setOnClickListener(view -> signIn());
        buttonCreateAccount.setOnClickListener(view -> createAccount());
    }

    /**
     * Checks what the user typed against the users table and moves them along if it matches
     */
    private void signIn() {
        String username = editUsername.getText().toString().trim();
        String password = editPassword.getText().toString().trim();

        // both fields are required, no point querying on a blank
        if (!fieldsFilledIn(username, password)) {
            return;
        }

        // the username and password have to match a row in the table
        if (database.checkUser(username, password)) {
            openNextScreen(username);
        } else {
            textLoginMessage.setText(R.string.error_bad_credentials);
        }
    }

    /**
     * Saves a new login to the users table for someone who has never used the app before
     */
    private void createAccount() {
        String username = editUsername.getText().toString().trim();
        String password = editPassword.getText().toString().trim();

        if (!fieldsFilledIn(username, password)) {
            return;
        }

        // a short password is not worth protecting, make them use at least four characters
        if (password.length() < 4) {
            textLoginMessage.setText(R.string.error_short_password);
            return;
        }

        // addUser returns false when the username is already taken
        if (database.addUser(username, password)) {
            openNextScreen(username);
        } else {
            textLoginMessage.setText(R.string.error_username_taken);
        }
    }

    /**
     * Shared check for both buttons, makes sure neither field was left empty
     */
    private boolean fieldsFilledIn(String username, String password) {
        if (username.isEmpty() || password.isEmpty()) {
            textLoginMessage.setText(R.string.error_empty_fields);
            return false;
        }

        // clear out whatever error was showing from the last attempt
        textLoginMessage.setText("");
        return true;
    }

    /**
     * Sends the user to the reminders screen the first time and to their events after that
     * Either way the username rides along so the next screen knows whose data to load
     */
    private void openNextScreen(String username) {

        // first login gets the permission ask, per the flow planned in Project One
        Class<?> destination = database.wasSmsPrompted(username)
                ? EventGridActivity.class
                : SmsPermissionActivity.class;

        Intent intent = new Intent(this, destination);
        intent.putExtra(EXTRA_USERNAME, username);
        startActivity(intent);

        // wipe the password so it is not sitting on screen when the user backs out
        editPassword.setText("");
        textLoginMessage.setText("");
    }
}
