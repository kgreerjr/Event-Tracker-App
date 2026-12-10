//============================================================================
// Name        : AddEventActivity.java
// Author      : Kenneth Greer Jr
//============================================================================

package com.example.greereventtracker;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.util.Calendar;

/**
 * The form where an event gets entered
 * The same screen handles both jobs, it adds a new event when no event id comes in
 * and updates an existing one when the grid sends a real id over
 */
public class AddEventActivity extends AppCompatActivity {

    // key the grid uses to say which event to edit, -1 means this is a new one
    public static final String EXTRA_EVENT_ID = "com.example.greereventtracker.EVENT_ID";

    // instance variables
    private DatabaseHelper database;
    private String username;
    private long eventId = -1; // stays -1 the whole time when the user is adding
    private EditText editEventName;
    private EditText editEventDate;
    private EditText editEventTime;
    private EditText editEventDetails;

    // what actually goes in the database, the fields above only show the pretty version
    private String storedDate = "";
    private String storedTime = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_event);

        database = new DatabaseHelper(this);
        username = getIntent().getStringExtra(LoginActivity.EXTRA_USERNAME);
        eventId = getIntent().getLongExtra(EXTRA_EVENT_ID, -1);

        editEventName = findViewById(R.id.editEventName);
        editEventDate = findViewById(R.id.editEventDate);
        editEventTime = findViewById(R.id.editEventTime);
        editEventDetails = findViewById(R.id.editEventDetails);

        MaterialButton buttonSaveEvent = findViewById(R.id.buttonSaveEvent);
        MaterialButton buttonCancel = findViewById(R.id.buttonCancel);

        // the date and time fields are not typed into, they open a picker instead
        editEventDate.setOnClickListener(view -> showDatePicker());
        editEventTime.setOnClickListener(view -> showTimePicker());

        buttonSaveEvent.setOnClickListener(view -> saveEvent());
        buttonCancel.setOnClickListener(view -> finish());

        // editing an existing event means the form opens already filled in
        if (eventId != -1) {
            loadExistingEvent();
        }
    }

    /**
     * Fills the form with the event the user tapped and relabels the screen for editing
     */
    private void loadExistingEvent() {
        Event event = database.getEvent(eventId);

        // the row could be gone if it was deleted from another screen, back out cleanly
        if (event == null) {
            finish();
            return;
        }

        editEventName.setText(event.getName());
        editEventDetails.setText(event.getDetails());

        storedDate = event.getDate();
        storedTime = event.getTime();
        editEventDate.setText(EventFormat.toDisplayDate(storedDate));
        editEventTime.setText(EventFormat.toDisplayTime(storedTime));

        // change the wording so the user knows they are changing an event, not making one
        ((TextView) findViewById(R.id.textAddTitle)).setText(R.string.edit_title);
        ((TextView) findViewById(R.id.textAddSubtitle)).setText(R.string.edit_subtitle);
        ((MaterialButton) findViewById(R.id.buttonSaveEvent)).setText(R.string.button_update);
    }

    /**
     * Opens the calendar dialog and writes both versions of the date back to the form
     */
    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();

        new DatePickerDialog(this, (picker, year, month, dayOfMonth) -> {

            // one string for the database, one for the user to read
            storedDate = EventFormat.toStoredDate(year, month, dayOfMonth);
            editEventDate.setText(EventFormat.toDisplayDate(storedDate));

        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    /**
     * Opens the clock dialog and writes both versions of the time back to the form
     */
    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();

        new TimePickerDialog(this, (picker, hourOfDay, minute) -> {

            storedTime = EventFormat.toStoredTime(hourOfDay, minute);
            editEventTime.setText(EventFormat.toDisplayTime(storedTime));

        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show();
    }

    /**
     * CREATE or UPDATE, writes the form to the events table then closes the screen
     */
    private void saveEvent() {
        String name = editEventName.getText().toString().trim();
        String details = editEventDetails.getText().toString().trim();

        // an event with no name is useless in the grid
        if (name.isEmpty()) {
            Toast.makeText(this, R.string.error_no_name, Toast.LENGTH_SHORT).show();
            return;
        }

        // the date and the time are what the reminder runs off of, both are required
        if (storedDate.isEmpty() || storedTime.isEmpty()) {
            Toast.makeText(this, R.string.error_no_date_time, Toast.LENGTH_SHORT).show();
            return;
        }

        boolean saved;

        if (eventId == -1) {

            // brand new event, insert returns -1 if the write failed
            Event event = new Event(name, storedDate, storedTime, details, username);
            saved = database.insertEvent(event) != -1;

        } else {

            // existing event, overwrite the row the user opened
            Event event = new Event(eventId, name, storedDate, storedTime, details, username, 0);
            saved = database.updateEvent(event);
        }

        if (!saved) {
            Toast.makeText(this, R.string.error_save_failed, Toast.LENGTH_SHORT).show();
            return;
        }

        // tell the grid something changed so it reloads, then get out of the way
        Toast.makeText(this, eventId == -1 ? R.string.toast_saved : R.string.toast_updated,
                Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK);
        finish();
    }
}
