package com.example.opening;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;

import java.util.List;

/**
 * ScheduleAdapter: A custom adapter that bridges the gap between the Schedule data
 * and the ListView UI. It handles layout inflation and binds data to specific views
 * within each list item.
 */
public class ScheduleAdapter extends ArrayAdapter<Schedule> {

    private Context context;
    private List<Schedule> scheduleList;
    private OnScheduleActionListener actionListener;

    /**
     * OnScheduleActionListener: An interface used to delegate click events from
     * the adapter back to the Fragment/Activity.
     * This decouples the UI logic from the data binding logic.
     */
    public interface OnScheduleActionListener {
        void onDeleteClick(Schedule schedule);
        void onActiveToggleClick(Schedule schedule);
    }

    /**
     * Constructor for the ScheduleAdapter.
     * @param context The application context.
     * @param objects The list of Schedule objects to display.
     * @param listener The callback listener for button actions.
     */
    public ScheduleAdapter(@NonNull Context context, @NonNull List<Schedule> objects, OnScheduleActionListener listener) {
        // Passing 0 as the layout resource because we manually inflate it in getView()
        super(context, 0, objects);
        this.context = context;
        this.scheduleList = objects;
        this.actionListener = listener;
    }

    /**
     * getView: Responsible for creating and returning the view for a specific row in the list.
     * @param position The position of the item within the adapter's data set.
     * @param convertView The old view to reuse, if possible (View Recycling).
     * @param parent The parent view that this view will eventually be attached to.
     * @return A View corresponding to the data at the specified position.
     */
    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {

        /* * View Recycling Logic:
         * If convertView is null, we must 'inflate' (create) a new view from XML.
         * If it's not null, we reuse it to save memory and CPU cycles.
         */
        View view = convertView;
        if (view == null) {
            view = LayoutInflater.from(context).inflate(R.layout.item_schedule, parent, false);
        }

        // Retrieve the data object for the current position
        Schedule currentSchedule = getItem(position);

        // Binding Java objects to the UI elements defined in item_schedule.xml
        CardView rootCard = (CardView) view;
        TextView tvScheduleTitle = view.findViewById(R.id.tvScheduleTitle);
        TextView tvLessonCount = view.findViewById(R.id.tvLessonCount);
        ImageButton btnDelete = view.findViewById(R.id.btnDeleteSchedule);
        ImageButton btnToggleActive = view.findViewById(R.id.btnToggleActive);

        if (currentSchedule != null) {
            // Setting the schedule title text
            tvScheduleTitle.setText(currentSchedule.getTitle());

            // Calculating count: handling null maps to prevent crashes
            int lessonCount = currentSchedule.getLessons() != null ? currentSchedule.getLessons().size() : 0;
            tvLessonCount.setText(lessonCount + " Courses");

            /* * Visual Feedback Logic (The "Active" State):
             * We change the UI based on whether the schedule is 'Pinned' (CurrentActive).
             */
            if (currentSchedule.isCurrentActive()) {
                // Style for the Pinned/Active schedule
                btnToggleActive.setImageResource(android.R.drawable.btn_star_big_on);
                btnToggleActive.setColorFilter(Color.parseColor("#FFC107")); // Material Yellow
                rootCard.setCardBackgroundColor(Color.parseColor("#F1F8E9")); // Light Green highlight
            } else {
                // Style for inactive schedules
                btnToggleActive.setImageResource(android.R.drawable.btn_star_big_off);
                btnToggleActive.setColorFilter(Color.parseColor("#BDBDBD")); // Neutral Gray
                rootCard.setCardBackgroundColor(Color.WHITE);
            }

            /* * Event Delegation:
             * Instead of handling database logic here, the adapter calls the listener.
             * The HomeFragment (which implements the listener) will handle the actual Firebase work.
             */
            btnDelete.setOnClickListener(v -> {
                if (actionListener != null) actionListener.onDeleteClick(currentSchedule);
            });

            btnToggleActive.setOnClickListener(v -> {
                if (actionListener != null) actionListener.onActiveToggleClick(currentSchedule);
            });
        }

        return view;
    }
}