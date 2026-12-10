//============================================================================
// Name        : EventGridActivity.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Home screen once a user is signed in. Version 2.0 moves the
//               loading, deleting, and reminder logic into EventGridViewModel,
//               so this class only draws the grid and passes taps along. The
//               add and edit form gets an event id only, never a username
//============================================================================

package com.example.greereventtracker.ui.events;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.greereventtracker.R;
import com.example.greereventtracker.data.Event;
import com.example.greereventtracker.ui.SignedInActivity;
import com.example.greereventtracker.ui.UiMessage;
import com.example.greereventtracker.ui.addevent.AddEventActivity;
import com.example.greereventtracker.ui.sms.SmsPermissionActivity;

import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * Shows the signed in user's events and opens the add, edit, and reminder screens
 */
public class EventGridActivity extends SignedInActivity implements EventAdapter.OnEventActionListener {

    // instance variables
    private EventGridViewModel viewModel;
    private EventAdapter adapter;
    private RecyclerView recyclerEvents;
    private TextView textEmptyGrid; // shows only when the user has no events yet

    // brings the user back from the add and edit form, refreshes the grid if something was saved
    private final ActivityResultLauncher<Intent> addEventLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    viewModel.refresh();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!ensureSignedIn()) {
            return;
        }
        setContentView(R.layout.activity_event_grid);

        viewModel = getViewModel(EventGridViewModel.class);

        recyclerEvents = findViewById(R.id.recyclerEvents);
        textEmptyGrid = findViewById(R.id.textEmptyGrid);

        // one row per event, stacked top to bottom
        adapter = new EventAdapter(this);
        recyclerEvents.setLayoutManager(new LinearLayoutManager(this));
        recyclerEvents.setAdapter(adapter);

        // add button opens the same form the edit path uses, just with no event attached
        MaterialButton buttonAddEvent = findViewById(R.id.buttonAddEvent);
        buttonAddEvent.setOnClickListener(view -> openEventForm(Event.NEW_EVENT_ID));

        // shortcut to the reminders screen so the user can turn texts on later
        MaterialButton buttonReminders = findViewById(R.id.buttonReminders);
        buttonReminders.setOnClickListener(view ->
                startActivity(new Intent(this, SmsPermissionActivity.class)));

        viewModel.getEvents().observe(this, this::showEvents);
        viewModel.getToast().observe(this, event -> {
            UiMessage message = event == null ? null : event.take();
            if (message != null) {
                Toast.makeText(this, message.resolve(this), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // reload every time the screen comes forward so the grid never shows stale data
    @Override
    protected void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.refresh();
        }
    }

    // hand the new list to the adapter and swap in the empty message when there's nothing to show
    private void showEvents(List<Event> events) {
        adapter.submitList(events);
        boolean empty = events == null || events.isEmpty();
        textEmptyGrid.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerEvents.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    /**
     * Opens the add and edit form
     * Pass NEW_EVENT_ID to add a brand new event, or a real row id to edit an existing one
     */
    private void openEventForm(long eventId) {
        Intent intent = new Intent(this, AddEventActivity.class);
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
                .setPositiveButton(R.string.delete_confirm, (dialog, which) -> viewModel.delete(event))
                .setNegativeButton(R.string.button_cancel, null)
                .show();
    }
}
