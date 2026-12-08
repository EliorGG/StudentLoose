package com.example.opening;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * NotificationFragment: Displays the finalized visual timeline of the "Active" schedule.
 * This fragment fetches data from Firebase, filters for confirmed lessons,
 * and renders them on a time-grid. It also indicates which lessons have active notifications.
 */
public class NotificationFragment extends Fragment implements View.OnClickListener {

    // UI Components for the timeline and navigation tabs
    private TextView tvActiveScheduleTitle;
    private RelativeLayout timelineContainer;
    private TextView[] dayTabs;

    // State management: Default view is set to Sunday (Day 1)
    private int selectedDayInt = 1;

    // Constants for drawing the timeline grid
    private final int START_HOUR = 8;
    private final int END_HOUR = 20;
    private final int HOUR_HEIGHT_DP = 60;
    private int hourHeightPx;

    // Firebase references
    private String currentUserId;
    private DatabaseReference databaseReference;

    // Data models for the current active schedule
    private Schedule activeSchedule = null;
    private List<Lesson> activeLessons = new ArrayList<>();

    /**
     * Standard Fragment lifecycle method to initialize the view.
     */
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_notification, container, false);

        tvActiveScheduleTitle = view.findViewById(R.id.tvActiveScheduleTitle);
        timelineContainer = view.findViewById(R.id.timelineContainerNotif);

        // Grouping Day Tabs into an array for easier iterative management (Sun-Fri)
        dayTabs = new TextView[]{
                view.findViewById(R.id.tabSunNotif),
                view.findViewById(R.id.tabMonNotif),
                view.findViewById(R.id.tabTueNotif),
                view.findViewById(R.id.tabWedNotif),
                view.findViewById(R.id.tabThuNotif),
                view.findViewById(R.id.tabFriNotif)
        };

        for (TextView tab : dayTabs) {
            tab.setOnClickListener(this);
        }

        // Calculating pixel height for hours based on device screen density (DP to PX)
        hourHeightPx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, HOUR_HEIGHT_DP, getResources().getDisplayMetrics());

        // Initialize Firebase connection if a user is logged in
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            currentUserId = currentUser.getUid();
            databaseReference = FirebaseDatabase.getInstance().getReference("Schedules");
            loadActiveSchedule();
        }

        // Draw the static hour lines even before data arrives
        drawTimelineBackground();
        return view;
    }

    /**
     * Handles clicks on day tabs to switch the timeline view.
     * @param view The tab (TextView) that was clicked.
     */
    @Override
    public void onClick(View view) {
        int id = view.getId();
        // Logical branching to set the day index based on the clicked view
        if (id == R.id.tabSunNotif) { selectedDayInt = 1; updateDayUI((TextView) view); }
        else if (id == R.id.tabMonNotif) { selectedDayInt = 2; updateDayUI((TextView) view); }
        else if (id == R.id.tabTueNotif) { selectedDayInt = 3; updateDayUI((TextView) view); }
        else if (id == R.id.tabWedNotif) { selectedDayInt = 4; updateDayUI((TextView) view); }
        else if (id == R.id.tabThuNotif) { selectedDayInt = 5; updateDayUI((TextView) view); }
        else if (id == R.id.tabFriNotif) { selectedDayInt = 6; updateDayUI((TextView) view); }

        // Redraw the grid and lessons for the newly selected day
        drawTimelineBackground();
        if (activeSchedule != null) {
            drawConfirmedLessonsOnTimeline();
        }
    }

    /**
     * Updates the visual style of the tabs to highlight the selected day.
     * @param activeTab The TextView to be highlighted.
     */
    private void updateDayUI(TextView activeTab) {
        for (TextView tab : dayTabs) {
            tab.setTextColor(Color.parseColor("#757575")); // Dim unselected
            tab.setTypeface(null, Typeface.NORMAL);
        }
        activeTab.setTextColor(Color.parseColor("#3D5AFE")); // Highlight selected
        activeTab.setTypeface(null, Typeface.BOLD);
    }

    /**
     * Real-time Firebase Listener: Finds the specific schedule marked as 'isCurrentActive'.
     * Filters lessons to display only those the user has confirmed/locked.
     */
    private void loadActiveSchedule() {
        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                activeSchedule = null;
                activeLessons.clear();

                // 1. Iterate through all schedules to find the one active for THIS user
                for (DataSnapshot itemSnapshot : snapshot.getChildren()) {
                    Schedule schedule = itemSnapshot.getValue(Schedule.class);
                    if (schedule != null && currentUserId.equals(schedule.getUserId()) && schedule.isCurrentActive()) {
                        activeSchedule = schedule;
                        break;
                    }
                }

                // 2. Populate lesson list if an active schedule is found
                if (activeSchedule != null) {
                    tvActiveScheduleTitle.setText(activeSchedule.getTitle());

                    if (activeSchedule.getLessons() != null) {
                        for (Lesson lesson : activeSchedule.getLessons().values()) {
                            // Business Logic: Only confirmed lessons appear in this view
                            if (lesson.isConfirmed()) {
                                activeLessons.add(lesson);
                            }
                        }
                    }
                } else {
                    tvActiveScheduleTitle.setText("No Active Schedule");
                }

                // Refresh the visual timeline with the newly fetched data
                drawTimelineBackground();
                if (activeSchedule != null) {
                    drawConfirmedLessonsOnTimeline();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Failed to load active schedule", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    /**
     * Renders the grid background, including hour labels and horizontal dividers.
     */
    private void drawTimelineBackground() {
        if(timelineContainer == null || getContext() == null) return;
        timelineContainer.removeAllViews(); // Clear previous drawings

        for (int i = START_HOUR; i <= END_HOUR; i++) {
            int yPos = (i - START_HOUR) * hourHeightPx;

            // Create and position the time text (e.g., 09:00)
            TextView timeLabel = new TextView(getContext());
            timeLabel.setText(String.format("%02d:00", i));
            timeLabel.setTextColor(Color.parseColor("#9E9E9E"));
            timeLabel.setTextSize(12f);

            RelativeLayout.LayoutParams labelParams = new RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            labelParams.topMargin = yPos - 15; // Vertical offset to center text on the line
            labelParams.leftMargin = 16;
            timelineContainer.addView(timeLabel, labelParams);

            // Create and position the horizontal line divider
            View divider = new View(getContext());
            divider.setBackgroundColor(Color.parseColor("#E0E0E0"));

            RelativeLayout.LayoutParams dividerParams = new RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 2);
            dividerParams.topMargin = yPos;
            dividerParams.leftMargin = 150; // Horizontal offset to leave room for labels
            timelineContainer.addView(divider, dividerParams);
        }
    }

    /**
     * Logic for rendering lessons:
     * 1. Filters for the selected day.
     * 2. Sorts items to handle clustering.
     * 3. Calculates overlapping columns so lessons don't hide each other.
     */
    private void drawConfirmedLessonsOnTimeline() {
        if(getContext() == null) return;
        List<EventBlock> blocksForDay = new ArrayList<>();

        // Map Lessons into EventBlock objects (which hold pixel-math data)
        for (Lesson lesson : activeLessons) {
            if (lesson.getScheduleOptions() != null) {
                for (TimeSlot slot : lesson.getScheduleOptions()) {
                    if (slot.getDayOfWeek() == selectedDayInt) {
                        String[] startParts = slot.getStartTime().split(":");
                        String[] endParts = slot.getEndTime().split(":");

                        int startH = Integer.parseInt(startParts[0]);
                        int startM = Integer.parseInt(startParts[1]);
                        int endH = Integer.parseInt(endParts[0]);
                        int endM = Integer.parseInt(endParts[1]);

                        // Position Math: Convert time into relative total minutes from the grid start
                        int startTotalMinutes = ((startH - START_HOUR) * 60) + startM;
                        int endTotalMinutes = ((endH - START_HOUR) * 60) + endM;

                        blocksForDay.add(new EventBlock(
                                lesson.getId(), lesson.getCourseName(), lesson.getColorHex(),
                                startH, startM, endH, endM, startTotalMinutes, endTotalMinutes, false
                        ));
                    }
                }
            }
        }

        // Sort by start time to process clusters correctly
        Collections.sort(blocksForDay, (b1, b2) -> {
            if (b1.startMins != b2.startMins) return Integer.compare(b1.startMins, b2.startMins);
            return Integer.compare(b2.endMins, b1.endMins);
        });

        /*
         * Clustering Algorithm:
         * Identifies groups of lessons that overlap and assigns them to 'columns'.
         * This allows side-by-side rendering (e.g., if you have 2 classes at 10:00).
         */
        List<EventBlock> currentCluster = new ArrayList<>();
        int clusterEnd = 0;

        for (int i = 0; i <= blocksForDay.size(); i++) {
            // New cluster starts if this block is after the current cluster ends
            if (i == blocksForDay.size() || (i > 0 && blocksForDay.get(i).startMins >= clusterEnd)) {
                List<List<EventBlock>> columns = new ArrayList<>();
                for (EventBlock block : currentCluster) {
                    boolean placed = false;
                    for (int c = 0; c < columns.size(); c++) {
                        List<EventBlock> col = columns.get(c);
                        if (col.get(col.size() - 1).endMins <= block.startMins) {
                            col.add(block);
                            block.column = c;
                            placed = true;
                            break;
                        }
                    }
                    if (!placed) {
                        List<EventBlock> newCol = new ArrayList<>();
                        newCol.add(block);
                        columns.add(newCol);
                        block.column = columns.size() - 1;
                    }
                }

                // Apply calculations and draw the cluster
                for (EventBlock block : currentCluster) {
                    block.maxColumns = columns.size();
                    addCourseBlockUI(block);
                }

                currentCluster.clear();
                if (i == blocksForDay.size()) break;
            }

            EventBlock currentBlock = blocksForDay.get(i);
            currentCluster.add(currentBlock);
            clusterEnd = Math.max(clusterEnd, currentBlock.endMins);
        }
    }

    /**
     * Dynamically creates a TextView representing a lesson and adds it to the RelativeLayout.
     * Calculates size and position based on duration and column allocation.
     * @param block The calculated visual data for the lesson.
     */
    private void addCourseBlockUI(EventBlock block) {
        // Calculate dynamic height based on duration
        int durationMinutes = block.endMins - block.startMins;
        float pixelsPerMinute = (float) hourHeightPx / 60f;
        int topMarginPx = (int) (block.startMins * pixelsPerMinute);
        int blockHeightPx = (int) (durationMinutes * pixelsPerMinute);

        // Calculate dynamic width based on how many lessons share this time slot
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int baseLeftMargin = 160;
        int rightMargin = 32;
        int availableWidth = screenWidth - baseLeftMargin - rightMargin;

        int blockWidth = availableWidth / block.maxColumns;
        int currentLeftMargin = baseLeftMargin + (block.column * blockWidth);

        // Check if this lesson has an active notification alert
        boolean isNotifEnabled = false;
        for (Lesson l : activeLessons) {
            if (l.getId().equals(block.lessonId)) {
                isNotifEnabled = l.isNotificationEnabled();
                break;
            }
        }

        // UX: Show a bell icon if the lesson has notifications enabled
        String bellIcon = isNotifEnabled ? " \uD83D\uDD14" : "";

        TextView courseBlock = new TextView(getContext());
        courseBlock.setText(block.courseName + bellIcon + "\n" + String.format("%02d:%02d-%02d:%02d", block.startHour, block.startMinute, block.endHour, block.endMinute));
        courseBlock.setPadding(16, 16, 16, 16);
        courseBlock.setTextSize(12f);
        courseBlock.setTypeface(null, Typeface.BOLD);

        // Create a rounded background with the lesson's specific color
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(16f);
        int baseColor = Color.parseColor(block.colorHex);

        shape.setColor(baseColor);
        courseBlock.setTextColor(Color.parseColor("#212121"));
        courseBlock.setBackground(shape);

        // Define exact pixel layout parameters for positioning in RelativeLayout
        RelativeLayout.LayoutParams blockParams = new RelativeLayout.LayoutParams(
                blockWidth - 4, blockHeightPx);
        blockParams.topMargin = topMarginPx;
        blockParams.leftMargin = currentLeftMargin;

        timelineContainer.addView(courseBlock, blockParams);
    }
}