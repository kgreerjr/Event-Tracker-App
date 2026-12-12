//============================================================================
// Name        : AddEventActivity.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : The form where an event gets entered or changed. Version 2.0
//               moves the database read, the validation, and the save into
//               AddEventViewModel. The only thing this screen gets from the
//               grid is an event id, and the ViewModel loads it through the
//               owner check, so the id alone can't open someone else's event
//============================================================================

package com.example.greereventtracker.ui.addevent;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.example.greereventtracker.R;
import com.example.greereventtracker.data.Event;
import com.example.greereventtracker.ui.SignedInActivity;
import com.example.greereventtracker.ui.UiMessage;
import com.example.greereventtracker.util.EventFormat;

import com.google.android.material.button.MaterialButton;

import java.util.Calendar;

/**
 * The same screen handles both jobs, it adds a new event when no event id comes in
 * and updates an existing one when the grid sends a real id over
 */
public class AddEventActivity extends SignedInActivity {

    // key the grid uses to say which event to edit, NEW_EVENT_ID means this is a new one
    public static final String EXTRA_EVENT_ID = "com.example.greereventtracker.EVENT_ID";

    // instance variables
    private AddEventViewModel viewModel;
    private EditText editEventName;
    private EditText editEventDate;
    private EditText editEventTime;
    private EditText editEventDetails;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!ensureSignedIn()) {
            return;
        }
        setContentView(R.layout.activity_add_event);

        viewModel = getViewModel(AddEventViewModel.class);

        editEventName = findViewById(R.id.editEventName);
        editEventDate = findViewById(R.id.editEventDate);
        editEventTime = findViewById(R.id.editEventTime);
        editEventDetails = findViewById(R.id.editEventDetails);

        MaterialButton buttonSaveEvent = findViewById(R.id.buttonSaveEvent);
        MaterialButton buttonCancel = findViewById(R.id.buttonCancel);

        // the date and time fields are not typed into, they open a picker instead
        editEventDate.setOnClickListener(view -> showDatePicker());
        editEventTime.setOnClickListener(view -> showTimePicker());

        buttonSaveEvent.setOnClickListener(view -> viewModel.save(
                editEventName.getText().toString(), editEventDetails.getText().toString()));
        buttonCancel.setOnClickListener(view -> finish());

        observeViewModel();
        viewModel.start(getIntent().getLongExtra(EXTRA_EVENT_ID, Event.NEW_EVENT_ID));

        // change the wording so the user knows they are changing an event, not making one
        if (viewModel.isEditing()) {
            ((TextView) findViewById(R.id.textAddTitle)).setText(R.string.edit_title);
            ((TextView) findViewById(R.id.textAddSubtitle)).setText(R.string.edit_subtitle);
            buttonSaveEvent.setText(R.string.button_update);
        }
    }

    private void observeViewModel() {

        // the stored values come from the ViewModel, the fields only show the readable version
        viewModel.getStoredDate().observe(this, date -> editEventDate.setText(EventFormat.toDisplayDate(date)));
        viewModel.getStoredTime().observe(this, time -> editEventTime.setText(EventFormat.toDisplayTime(time)));

        // fill in the name and details one time when an existing event finishes loading
        viewModel.getLoadedEvent().observe(this, loaded -> {
            Event event = loaded == null ? null : loaded.take();
            if (event != null) {
                editEventName.setText(event.getName());
                editEventDetails.setText(event.getDetails());
            }
        });

        viewModel.getToast().observe(this, event -> {
            UiMessage message = event == null ? null : event.take();
            if (message != null) {
                Toast.makeText(this, message.resolve(this), Toast.LENGTH_SHORT).show();
            }
        });

        // saved - tell the grid something changed so it reloads, then get out of the way
        viewModel.getFinished().observe(this, event -> {
            UiMessage message = event == null ? null : event.take();
            if (message != null) {
                Toast.makeText(this, message.resolve(this), Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }
        });

        // the event is gone or isn't this user's, back out cleanly
        viewModel.getCloseScreen().observe(this, event -> {
            if (event != null && Boolean.TRUE.equals(event.take())) {
                finish();
            }
        });
    }

    /**
     * Opens the calendar dialog and hands the picked date to the ViewModel
     */
    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();

        new DatePickerDialog(this, (picker, year, month, dayOfMonth) ->
                viewModel.setStoredDate(EventFormat.toStoredDate(year, month, dayOfMonth)),
                calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    /**
     * Opens the clock dialog and hands the picked time to the ViewModel
     */
    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();

        new TimePickerDialog(this, (picker, hourOfDay, minute) ->
                viewModel.setStoredTime(EventFormat.toStoredTime(hourOfDay, minute)),
                calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show();
    }
}
