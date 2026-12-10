//============================================================================
// Name        : EventGridActivity.java
// Author      : Kenneth Greer Jr
//============================================================================

package com.example.greereventtracker;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Home screen once a user is signed in
 * Reads every event out of the database into the grid, and handles the delete
 * and the jump to the add and edit form, and fires off any reminders due today
 */
public class EventGridActivity extends AppCompatActivity implements EventAdapter.OnEventActionListener {

    // instance variables
    private DatabaseHelper database;
    private String username; // who is signed in, decides which events load
    private final List<Event> events = new ArrayList<>();
    private EventAdapter adapter;
    private RecyclerView recyclerEvents;
    private TextView textEmptyGrid; // shows only when the user has no events yet

    // brings the user back from the add and edit form, refreshes the grid if something was saved
    private final ActivityResultLauncher<Intent> addEventLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    loadEvents();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_grid);

        database = new DatabaseHelper(this);

        // the username was handed over by whichever screen sent us here
        username = getIntent().getStringExtra(LoginActivity.EXTRA_USERNAME);

        recyclerEvents = findViewById(R.id.recyclerEvents);
        textEmptyGrid = findViewById(R.id.textEmptyGrid);

        // one row per event, stacked top to bottom
        adapter = new EventAdapter(events, this);
        recyclerEvents.setLayoutManager(new LinearLayoutManager(this));
        recyclerEvents.setAdapter(adapter);

        // add button opens the same form the edit path uses, just with no event attached
        MaterialButton buttonAddEvent = findViewById(R.id.buttonAddEvent);
        buttonAddEvent.setOnClickListener(view -> openEventForm(-1));

        // shortcut to the reminders screen so the user can turn texts on later
        MaterialButton buttonReminders = findViewById(R.id.buttonReminders);
        buttonReminders.setOnClickListener(view -> {
            Intent intent = new Intent(this, SmsPermissionActivity.class);
            intent.putExtra(LoginActivity.EXTRA_USERNAME, username);
            startActivity(intent);
        });
    }

    // reload every time the screen comes forward so the grid never shows stale data
    @Override
    protected void onResume() {
        super.onResume();
        loadEvents();
        sendRemindersForToday();
    }

    /**
     * READ, pulls this user's events out of the database and hands them to the adapter
     */
    private void loadEvents() {
        events.clear();
        events.addAll(database.getAllEvents(username));
        adapter.notifyDataSetChanged();

        // swap the grid for the empty message when there is nothing to show
        boolean empty = events.isEmpty();
        textEmptyGrid.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerEvents.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    /**
     * Opens the add and edit form
     * Pass -1 to add a brand new event, or a real row id to edit an existing one
     */
    private void openEventForm(long eventId) {
        Intent intent = new Intent(this, AddEventActivity.class);
        intent.putExtra(LoginActivity.EXTRA_USERNAME, username);
        intent.putExtra(AddEventActivity.EXTRA_EVENT_ID, eventId);
        addEventLauncher.launch(intent);
    }

    // UPDATE, a tap on a row opens that event in the form with its values already filled in
    @Override
    public void onEditEvent(Event event) {
        openEventForm(event.getId());
    }

    /**
     * DELETE, confirms first because there is no undo once the row is gone
     */
    @Override
    public void onDeleteEvent(Event event) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_message, event.getName()))
                .setPositiveButton(R.string.delete_confirm, (dialog, which) -> {

                    // remove the row then redraw the grid without it
                    if (database.deleteEvent(event.getId())) {
                        loadEvents();
                        Toast.makeText(this, R.string.toast_deleted, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.button_cancel, null)
                .show();
    }

    /**
     * Looks for events happening today and texts the user about them
     * If the user denied the SMS permission or never saved a number this does nothing
     * at all, which is the point, the grid still works exactly the same
     */
    private void sendRemindersForToday() {

        // bail out early when there is no permission, no reason to touch the database
        if (!SmsHelper.hasSmsPermission(this)) {
            return;
        }

        String phone = database.getPhoneNumber(username);
        if (phone.isEmpty()) {
            return;
        }

        String today = EventFormat.today();

        for (Event event : events) {

            // only today's events, and only the ones we have not already texted about
            if (event.getDate().equals(today) && event.getReminded() == 0) {

                String message = getString(R.string.sms_reminder_body,
                        event.getName(), EventFormat.toDisplayTime(event.getTime()));

                // mark it either way so a failed send does not retry on every screen load
                SmsHelper.sendReminder(this, phone, message);
                database.markReminded(event.getId());
            }
        }
    }
}
