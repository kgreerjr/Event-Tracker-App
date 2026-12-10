//============================================================================
// Name        : SmsPermissionActivity.java
// Author      : Kenneth Greer Jr
//============================================================================

package com.example.greereventtracker;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

/**
 * Screen that asks the user for permission to send text message reminders
 * Saying no is a real option here, the app just turns the reminders off and
 * everything else keeps working the way it always did
 */
public class SmsPermissionActivity extends AppCompatActivity {

    // instance variables
    private DatabaseHelper database;
    private String username;
    private TextView textSmsStatus; // line that tells the user where the permission stands
    private EditText editPhoneNumber; // where the reminders get sent
    private MaterialButton buttonEnableSms;

    // launcher that shows the system permission dialog and hands back the user's answer
    private final ActivityResultLauncher<String> smsPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {

                // update the screen based on what the user chose
                if (granted) {
                    showGranted();
                } else {
                    showDenied();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sms_permission);

        database = new DatabaseHelper(this);
        username = getIntent().getStringExtra(LoginActivity.EXTRA_USERNAME);

        // grab the views we need to read from and write to
        textSmsStatus = findViewById(R.id.textSmsStatus);
        editPhoneNumber = findViewById(R.id.editPhoneNumber);
        buttonEnableSms = findViewById(R.id.buttonEnableSms);
        MaterialButton buttonBackToEvents = findViewById(R.id.buttonBackToEvents);

        // remember this screen was shown so a returning user goes straight to their events
        database.markSmsPrompted(username);

        // show whatever number the user saved last time
        editPhoneNumber.setText(database.getPhoneNumber(username));

        // check whether we already have SEND_SMS before doing anything else
        if (SmsHelper.hasSmsPermission(this)) {
            showGranted();
        }

        // ask for the permission when the user taps the button
        buttonEnableSms.setOnClickListener(view -> {

            // never request a permission we already hold
            if (SmsHelper.hasSmsPermission(this)) {
                showGranted();
                return;
            }

            // no permission yet, so trigger the request from the user
            smsPermissionLauncher.launch(Manifest.permission.SEND_SMS);
        });

        // save the number then head to the grid, whichever way the permission went
        buttonBackToEvents.setOnClickListener(view -> {
            savePhoneNumber();
            openEventGrid();
        });
    }

    /**
     * Stores the number the user typed so reminders know where to go
     */
    private void savePhoneNumber() {
        String phone = editPhoneNumber.getText().toString().trim();
        database.savePhoneNumber(username, phone);

        // only worth telling them about if reminders are actually on
        if (SmsHelper.hasSmsPermission(this) && !phone.isEmpty()) {
            Toast.makeText(this, R.string.toast_phone_saved, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Moves on to the grid, which is where this screen always leads
     */
    private void openEventGrid() {
        Intent intent = new Intent(this, EventGridActivity.class);
        intent.putExtra(LoginActivity.EXTRA_USERNAME, username);
        startActivity(intent);
        finish();
    }

    // tell the user reminders are on and take the enable button out of play
    private void showGranted() {
        textSmsStatus.setText(R.string.sms_status_granted);
        buttonEnableSms.setEnabled(false);
        editPhoneNumber.setEnabled(true);
    }

    // tell the user reminders are off, the rest of the app keeps working either way
    private void showDenied() {
        textSmsStatus.setText(R.string.sms_status_denied);
        buttonEnableSms.setEnabled(true);

        // no permission means the number would never get used, so grey the field out
        editPhoneNumber.setEnabled(false);
    }
}
