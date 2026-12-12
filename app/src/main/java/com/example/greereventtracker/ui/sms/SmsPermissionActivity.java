//============================================================================
// Name        : SmsPermissionActivity.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Screen that asks for permission to send text reminders. In
//               version 2.0 the database work moved to SmsViewModel, and the
//               phone number is validated before it's saved
//============================================================================

package com.example.greereventtracker.ui.sms;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.example.greereventtracker.R;
import com.example.greereventtracker.ui.SignedInActivity;
import com.example.greereventtracker.ui.UiMessage;
import com.example.greereventtracker.ui.events.EventGridActivity;
import com.example.greereventtracker.util.SmsHelper;

import com.google.android.material.button.MaterialButton;

/**
 * Saying no is a real option here, the app just turns the reminders off and
 * everything else keeps working the way it always did
 */
public class SmsPermissionActivity extends SignedInActivity {

    // instance variables
    private SmsViewModel viewModel;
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
        if (!ensureSignedIn()) {
            return;
        }
        setContentView(R.layout.activity_sms_permission);

        viewModel = getViewModel(SmsViewModel.class);

        // grab the views we need to read from and write to
        textSmsStatus = findViewById(R.id.textSmsStatus);
        editPhoneNumber = findViewById(R.id.editPhoneNumber);
        buttonEnableSms = findViewById(R.id.buttonEnableSms);
        MaterialButton buttonBackToEvents = findViewById(R.id.buttonBackToEvents);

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
        buttonBackToEvents.setOnClickListener(view -> viewModel.savePhoneNumber(
                editPhoneNumber.getText().toString(), SmsHelper.hasSmsPermission(this)));

        observeViewModel();
        viewModel.start();
    }

    private void observeViewModel() {

        // show whatever number the user saved last time
        viewModel.getSavedPhone().observe(this, event -> {
            String phone = event == null ? null : event.take();
            if (phone != null) {
                editPhoneNumber.setText(phone);
            }
        });

        viewModel.getToast().observe(this, event -> {
            UiMessage message = event == null ? null : event.take();
            if (message != null) {
                Toast.makeText(this, message.resolve(this), Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getSaved().observe(this, event -> {
            if (event != null && Boolean.TRUE.equals(event.take())) {
                openEventGrid();
            }
        });
    }

    /**
     * Moves on to the grid, which is where this screen always leads
     */
    private void openEventGrid() {

        // reuse the grid if it's already open underneath instead of stacking a second copy
        Intent intent = new Intent(this, EventGridActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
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
