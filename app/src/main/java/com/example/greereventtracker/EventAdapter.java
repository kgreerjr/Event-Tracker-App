//============================================================================
// Name        : EventAdapter.java
// Author      : Kenneth Greer Jr
//============================================================================

package com.example.greereventtracker;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Feeds the list of events into the grid on the home screen
 * Each row shows the name, date, and time, tapping the row edits the event
 * and tapping the trash can deletes it
 */
public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {

    /**
     * How a row hands a tap back to the activity that owns the grid
     */
    public interface OnEventActionListener {
        void onEditEvent(Event event);

        void onDeleteEvent(Event event);
    }

    // instance variables
    private final List<Event> events;
    private final OnEventActionListener listener;

    public EventAdapter(List<Event> events, OnEventActionListener listener) {
        this.events = events;
        this.listener = listener;
    }

    // blow up one copy of item_event.xml for the recycler to reuse
    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(row);
    }

    // drop one event's values into the row that just scrolled into view
    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        Event event = events.get(position);

        holder.textEventName.setText(event.getName());

        // the stored yyyy-MM-dd and HH:mm get converted so the user reads a normal date and time
        holder.textEventDate.setText(EventFormat.toDisplayDate(event.getDate()));
        holder.textEventTime.setText(EventFormat.toDisplayTime(event.getTime()));

        // tapping anywhere on the row opens it for editing
        holder.itemView.setOnClickListener(view -> listener.onEditEvent(event));

        // the trash can is the only thing that deletes, and the activity confirms first
        holder.buttonDeleteRow.setOnClickListener(view -> listener.onDeleteEvent(event));
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    /**
     * Holds onto the views in a single row so they are not looked up over and over as it scrolls
     */
    static class EventViewHolder extends RecyclerView.ViewHolder {

        final TextView textEventName;
        final TextView textEventDate;
        final TextView textEventTime;
        final ImageButton buttonDeleteRow;

        EventViewHolder(@NonNull View itemView) {
            super(itemView);
            textEventName = itemView.findViewById(R.id.textEventName);
            textEventDate = itemView.findViewById(R.id.textEventDate);
            textEventTime = itemView.findViewById(R.id.textEventTime);
            buttonDeleteRow = itemView.findViewById(R.id.buttonDeleteRow);
        }
    }
}
