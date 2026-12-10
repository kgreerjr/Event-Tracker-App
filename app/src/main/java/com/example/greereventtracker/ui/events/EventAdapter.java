//============================================================================
// Name        : EventAdapter.java
// Author      : Kenneth Greer Jr
// Date        : 11/14/2026
// Version     : 2.0
// Description : Feeds the events into the grid. Version 2.0 switches to a
//               ListAdapter, which compares the old and new lists on its own
//               and only redraws rows that changed, instead of redrawing the
//               whole grid with notifyDataSetChanged after every save or delete
//============================================================================

package com.example.greereventtracker.ui.events;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.greereventtracker.R;
import com.example.greereventtracker.data.Event;
import com.example.greereventtracker.util.EventFormat;

/**
 * Each row shows the name, date, and time, tapping the row edits the event
 * and tapping the trash can deletes it
 */
public class EventAdapter extends ListAdapter<Event, EventAdapter.EventViewHolder> {

    /**
     * How a row hands a tap back to the activity that owns the grid
     */
    public interface OnEventActionListener {
        void onEditEvent(Event event);

        void onDeleteEvent(Event event);
    }

    // same id means same row, equals decides whether that row's text needs redrawing
    private static final DiffUtil.ItemCallback<Event> DIFF = new DiffUtil.ItemCallback<Event>() {
        @Override
        public boolean areItemsTheSame(@NonNull Event oldEvent, @NonNull Event newEvent) {
            return oldEvent.getId() == newEvent.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Event oldEvent, @NonNull Event newEvent) {
            return oldEvent.equals(newEvent);
        }
    };

    // instance variables
    private final OnEventActionListener listener;

    public EventAdapter(OnEventActionListener listener) {
        super(DIFF);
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
        Event event = getItem(position);

        holder.textEventName.setText(event.getName());

        // the stored yyyy-MM-dd and HH:mm get converted so the user reads a normal date and time
        holder.textEventDate.setText(EventFormat.toDisplayDate(event.getDate()));
        holder.textEventTime.setText(EventFormat.toDisplayTime(event.getTime()));

        // tapping anywhere on the row opens it for editing
        holder.itemView.setOnClickListener(view -> listener.onEditEvent(event));

        // the trash can is the only thing that deletes, and the activity confirms first
        holder.buttonDeleteRow.setOnClickListener(view -> listener.onDeleteEvent(event));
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
