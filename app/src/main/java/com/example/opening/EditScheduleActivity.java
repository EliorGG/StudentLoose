package com.example.opening;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.content.Intent;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * EditScheduleActivity: The core editor for a specific schedule.
 * It provides a Course Management view (list) and a Visual Timeline view (grid).
 * It features complex UI logic for drawing overlapping events and handling Firebase synchronization.
 */
public class EditScheduleActivity extends AppCompatActivity implements View.OnClickListener {

    // Database and identification
    private String scheduleId;
    private DatabaseReference databaseReference;

    // UI Components
    private TextView tvEditScheduleTitle;
    private FloatingActionButton fabAction;
    private LinearLayout layoutCourseList;
    private ScrollView layoutTimelineView;
    private RelativeLayout timelineContainer;
    private LinearLayout containerCourseItems;
    private EditText etSearchCourse;

    // Tab Management
    private TextView[] dayTabs;
    private int selectedDayInt = 0; // 0 = Management Tab, 1-6 = Sun-Fri

    // Timeline Drawing Constants
    private final int START_HOUR = 8;
    private final int END_HOUR = 20;
    private final int HOUR_HEIGHT_DP = 60; // Base height of one hour on the grid
    private int hourHeightPx; // Calculated pixel height based on device density

    private List<Lesson> currentLessons = new ArrayList<>();

    /**
     * Sets up the activity, calculates screen density coordinates, and initializes Firebase listeners.
     * @param savedInstanceState Saved state bundle.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_schedule);

        // Retrieve the ID passed from HomeFragment to know which schedule to edit
        scheduleId = getIntent().getStringExtra("SCHEDULE_ID");
        if (scheduleId == null) {
            Toast.makeText(this, "Error: Schedule ID missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        databaseReference = FirebaseDatabase.getInstance().getReference("Schedules").child(scheduleId);

        // Bind UI Views
        tvEditScheduleTitle = findViewById(R.id.tvEditScheduleTitle);
        fabAction = findViewById(R.id.fabAction);
        layoutCourseList = findViewById(R.id.layoutCourseList);
        layoutTimelineView = findViewById(R.id.layoutTimelineView);
        timelineContainer = findViewById(R.id.timelineContainer);
        containerCourseItems = findViewById(R.id.containerCourseItems);
        etSearchCourse = findViewById(R.id.etSearchCourse);

        // Convert DP to Pixels dynamically so the timeline looks consistent on all screen sizes
        hourHeightPx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, HOUR_HEIGHT_DP, getResources().getDisplayMetrics());

        // Initialize Day Tabs array for easy iteration and UI updates
        dayTabs = new TextView[]{
                findViewById(R.id.tabCourses),
                findViewById(R.id.tabSun),
                findViewById(R.id.tabMon),
                findViewById(R.id.tabTue),
                findViewById(R.id.tabWed),
                findViewById(R.id.tabThu),
                findViewById(R.id.tabFri)
        };

        for (TextView tab : dayTabs) {
            tab.setOnClickListener(this);
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Context-aware FAB: Adds a course in Management mode, returns to Management in Day mode
        fabAction.setOnClickListener(v -> {
            if (selectedDayInt == 0) {
                Intent intent = new Intent(EditScheduleActivity.this, AddCourseActivity.class);
                intent.putExtra("SCHEDULE_ID", scheduleId);
                startActivity(intent);
            } else {
                dayTabs[0].performClick(); // Programmatically switch back to the first tab
            }
        });

        // Search logic for the Management list
        etSearchCourse.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                drawCourseList(s.toString());
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        loadScheduleData();
        updateDayUI(dayTabs[0]); // Start at the Management tab
    }

    /**
     * Centralized click handler for the tab system.
     * @param view The clicked tab.
     */
    @Override
    public void onClick(View view) {
        int id = view.getId();
        // Update selectedDayInt based on which tab was clicked
        if (id == R.id.tabCourses) { selectedDayInt = 0; updateDayUI((TextView) view); }
        else if (id == R.id.tabSun) { selectedDayInt = 1; updateDayUI((TextView) view); }
        else if (id == R.id.tabMon) { selectedDayInt = 2; updateDayUI((TextView) view); }
        else if (id == R.id.tabTue) { selectedDayInt = 3; updateDayUI((TextView) view); }
        else if (id == R.id.tabWed) { selectedDayInt = 4; updateDayUI((TextView) view); }
        else if (id == R.id.tabThu) { selectedDayInt = 5; updateDayUI((TextView) view); }
        else if (id == R.id.tabFri) { selectedDayInt = 6; updateDayUI((TextView) view); }
    }

    /**
     * Toggles between List View and Timeline View and updates the tab styling.
     * @param activeTab The TextView representing the currently selected tab.
     */
    private void updateDayUI(TextView activeTab) {
        // Reset all tabs to default gray style
        for (TextView tab : dayTabs) {
            tab.setTextColor(Color.parseColor("#757575"));
            tab.setTextSize(14f);
            tab.setTypeface(null, Typeface.NORMAL);
        }
        // Highlight active tab with Bold Blue
        activeTab.setTextColor(Color.parseColor("#3D5AFE"));
        activeTab.setTextSize(16f);
        activeTab.setTypeface(null, Typeface.BOLD);

        if (selectedDayInt == 0) {
            // Display Course Management View
            layoutCourseList.setVisibility(View.VISIBLE);
            layoutTimelineView.setVisibility(View.GONE);
            fabAction.setImageResource(android.R.drawable.ic_input_add); // '+' Icon
            drawCourseList(etSearchCourse.getText().toString());
        } else {
            // Display Visual Timeline View
            layoutCourseList.setVisibility(View.GONE);
            layoutTimelineView.setVisibility(View.VISIBLE);
            fabAction.setImageResource(android.R.drawable.ic_menu_revert); // 'Back' Icon
            drawTimelineBackground();
            drawAllLessonsOnTimeline();
        }
    }

    /**
     * Renders the management list, handling course deletion and notification toggles.
     * @param searchQuery Filter for course names.
     */
    private void drawCourseList(String searchQuery) {
        containerCourseItems.removeAllViews();
        String lowerQuery = searchQuery.toLowerCase();

        for (Lesson lesson : currentLessons) {
            if (lesson.getCourseName().toLowerCase().contains(lowerQuery)) {
                // Inflate a pre-designed XML item for each course
                View itemView = LayoutInflater.from(this).inflate(R.layout.item_course_manage, containerCourseItems, false);

                View colorIndicator = itemView.findViewById(R.id.viewColorIndicator);
                TextView tvName = itemView.findViewById(R.id.tvManageCourseName);
                TextView tvType = itemView.findViewById(R.id.tvManageCourseType);
                Switch switchNotification = itemView.findViewById(R.id.switchCourseNotification);
                ImageButton btnDelete = itemView.findViewById(R.id.btnDeleteCourse);

                tvName.setText(lesson.getCourseName());
                tvType.setText(lesson.getLessonType());
                colorIndicator.setBackgroundColor(Color.parseColor(lesson.getColorHex()));

                // Setup the notification switch state based on current data
                switchNotification.setOnCheckedChangeListener(null); // Prevent trigger during setup
                switchNotification.setChecked(lesson.isNotificationEnabled());
                switchNotification.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    // Update Firebase immediately when toggled
                    databaseReference.child("lessons").child(lesson.getId()).child("notificationEnabled").setValue(isChecked);
                });

                // Handle Course Deletion
                btnDelete.setOnClickListener(v -> {
                    new AlertDialog.Builder(this)
                            .setTitle("Delete Course")
                            .setMessage("Are you sure you want to completely remove " + lesson.getCourseName() + "?")
                            .setPositiveButton("Delete", (dialog, which) -> {
                                databaseReference.child("lessons").child(lesson.getId()).removeValue();
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                });
                containerCourseItems.addView(itemView);
            }
        }
    }

    /**
     * Draws the background grid for the timeline, including time labels and horizontal dividers.
     */
    private void drawTimelineBackground() {
        timelineContainer.removeAllViews();
        for (int i = START_HOUR; i <= END_HOUR; i++) {
            // Position Y calculation: (CurrentHour - StartHour) * HourHeight
            int yPos = (i - START_HOUR) * hourHeightPx;

            // Create Time Label (e.g., 08:00)
            TextView timeLabel = new TextView(this);
            timeLabel.setText(String.format("%02d:00", i));
            timeLabel.setTextColor(Color.parseColor("#9E9E9E"));
            timeLabel.setTextSize(12f);

            RelativeLayout.LayoutParams labelParams = new RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            labelParams.topMargin = yPos - 15; // Align label slightly above the line
            labelParams.leftMargin = 16;
            timelineContainer.addView(timeLabel, labelParams);

            // Create Divider Line
            View divider = new View(this);
            divider.setBackgroundColor(Color.parseColor("#E0E0E0"));

            RelativeLayout.LayoutParams dividerParams = new RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 2);
            dividerParams.topMargin = yPos;
            dividerParams.leftMargin = 150; // Leave space for time labels on the left
            timelineContainer.addView(divider, dividerParams);
        }
    }

    /**
     * Complex Timeline Algorithm:
     * 1. Filters lessons for the selected day.
     * 2. Sorts them by start time.
     * 3. Clusters overlapping lessons together.
     * 4. Allocates columns for side-by-side rendering.
     */
    private void drawAllLessonsOnTimeline() {
        List<EventBlock> blocksForDay = new ArrayList<>();

        // Step 1: Data extraction and unit conversion
        for (Lesson lesson : currentLessons) {
            if (lesson.getScheduleOptions() != null) {
                for (TimeSlot slot : lesson.getScheduleOptions()) {
                    if (slot.getDayOfWeek() == selectedDayInt) {
                        String[] startParts = slot.getStartTime().split(":");
                        String[] endParts = slot.getEndTime().split(":");

                        int startH = Integer.parseInt(startParts[0]);
                        int startM = Integer.parseInt(startParts[1]);
                        int endH = Integer.parseInt(endParts[0]);
                        int endM = Integer.parseInt(endParts[1]);

                        // Convert time to total minutes relative to START_HOUR for positioning math
                        int startTotalMinutes = ((startH - START_HOUR) * 60) + startM;
                        int endTotalMinutes = ((endH - START_HOUR) * 60) + endM;

                        blocksForDay.add(new EventBlock(
                                lesson.getId(), lesson.getCourseName(), lesson.getColorHex(),
                                startH, startM, endH, endM, startTotalMinutes, endTotalMinutes, !lesson.isConfirmed()
                        ));
                    }
                }
            }
        }

        // Step 2: Sorting (Crucial for the clustering algorithm)
        Collections.sort(blocksForDay, (b1, b2) -> {
            if (b1.startMins != b2.startMins) return Integer.compare(b1.startMins, b2.startMins);
            return Integer.compare(b2.endMins, b1.endMins); // Longer lessons first if start time is same
        });

        // Step 3 & 4: Clustering and Column Allocation
        List<EventBlock> currentCluster = new ArrayList<>();
        int clusterEnd = 0;

        for (int i = 0; i <= blocksForDay.size(); i++) {
            // Detect if current block starts after the cluster ends (meaning a new cluster begins)
            if (i == blocksForDay.size() || (i > 0 && blocksForDay.get(i).startMins >= clusterEnd)) {

                // Solve the "Column" problem: assign each block in the cluster to the first available column
                List<List<EventBlock>> columns = new ArrayList<>();
                for (EventBlock block : currentCluster) {
                    boolean placed = false;
                    for (int c = 0; c < columns.size(); c++) {
                        List<EventBlock> col = columns.get(c);
                        // Check if the last block in this column ends before the new block starts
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

                // Finalize drawing for the cluster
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
     * Renders a single lesson block on the RelativeLayout with precise pixel coordinates.
     * @param block The EventBlock containing calculated times and column metadata.
     */
    private void addCourseBlockUI(EventBlock block) {
        // Pixel Math: duration * (pxPerHour / 60)
        int durationMinutes = block.endMins - block.startMins;
        float pixelsPerMinute = (float) hourHeightPx / 60f;
        int topMarginPx = (int) (block.startMins * pixelsPerMinute);
        int blockHeightPx = (int) (durationMinutes * pixelsPerMinute);

        // Width Math: divide available horizontal space by number of columns in cluster
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int baseLeftMargin = 160; // Offset from time labels
        int rightMargin = 32;
        int availableWidth = screenWidth - baseLeftMargin - rightMargin;

        int blockWidth = availableWidth / block.maxColumns;
        int currentLeftMargin = baseLeftMargin + (block.column * blockWidth);

        TextView courseBlock = new TextView(this);
        courseBlock.setText(block.courseName + "\n" + String.format("%02d:%02d-%02d:%02d", block.startHour, block.startMinute, block.endHour, block.endMinute));
        courseBlock.setPadding(16, 16, 16, 16);
        courseBlock.setTextSize(12f);
        courseBlock.setTypeface(null, Typeface.BOLD);

        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(16f);
        int baseColor = Color.parseColor(block.colorHex);

        if (block.isOption) {
            // Style for "Draft" lessons: Semi-transparent with a dashed border
            shape.setColor(Color.argb(64, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor)));
            shape.setStroke(4, baseColor, 15, 15);
            courseBlock.setTextColor(baseColor);

            courseBlock.setOnClickListener(v -> {
                // Check if this option overlaps with a "Locked" lesson before allowing confirmation
                if(isCollidingWithConfirmed(block)) {
                    Toast.makeText(this, "Cannot lock! This overlaps with an existing locked course.", Toast.LENGTH_LONG).show();
                    return;
                }

                new AlertDialog.Builder(this)
                        .setTitle("Lock Schedule")
                        .setMessage("Confirm " + block.courseName + " for this time?")
                        .setPositiveButton("Confirm", (dialog, which) -> {
                            confirmCourseInFirebase(block);
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
        } else {
            // Style for "Confirmed" lessons: Solid color
            shape.setColor(baseColor);
            courseBlock.setTextColor(Color.parseColor("#212121"));
        }

        courseBlock.setBackground(shape);

        // Define exact pixel constraints for RelativeLayout positioning
        RelativeLayout.LayoutParams blockParams = new RelativeLayout.LayoutParams(
                blockWidth - 4, blockHeightPx);
        blockParams.topMargin = topMarginPx;
        blockParams.leftMargin = currentLeftMargin;

        timelineContainer.addView(courseBlock, blockParams);
    }

    /**
     * Logic for collision detection: ensures two locked courses don't occupy the same time.
     * @param checkingBlock The block the user is trying to lock.
     * @return true if an overlap is found.
     */
    private boolean isCollidingWithConfirmed(EventBlock checkingBlock) {
        for (Lesson lesson : currentLessons) {
            // Only check against other CONFIRMED lessons
            if (lesson.isConfirmed() && !lesson.getId().equals(checkingBlock.lessonId)) {
                for (TimeSlot slot : lesson.getScheduleOptions()) {
                    if (slot.getDayOfWeek() == selectedDayInt) {
                        String[] startParts = slot.getStartTime().split(":");
                        String[] endParts = slot.getEndTime().split(":");
                        int startMins = (Integer.parseInt(startParts[0]) - START_HOUR) * 60 + Integer.parseInt(startParts[1]);
                        int endMins = (Integer.parseInt(endParts[0]) - START_HOUR) * 60 + Integer.parseInt(endParts[1]);

                        // Standard overlap check: (StartA < EndB) AND (EndA > StartB)
                        if (checkingBlock.startMins < endMins && checkingBlock.endMins > startMins) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /**
     * Updates Firebase by removing all other time options and setting 'isConfirmed' to true.
     * @param block The selected block to be locked.
     */
    private void confirmCourseInFirebase(EventBlock block) {
        String startTimeStr = String.format("%02d:%02d", block.startHour, block.startMinute);
        String endTimeStr = String.format("%02d:%02d", block.endHour, block.endMinute);

        // Create a new single-slot list for the confirmed lesson
        TimeSlot confirmedSlot = new TimeSlot(selectedDayInt, startTimeStr, endTimeStr, "TBD");
        List<TimeSlot> singleConfirmedSlotList = new ArrayList<>();
        singleConfirmedSlotList.add(confirmedSlot);

        Lesson updatedLesson = new Lesson(block.lessonId, block.courseName, "Lecture", block.colorHex, true, singleConfirmedSlotList);

        // Overwrite the lesson node in Firebase
        databaseReference.child("lessons").child(block.lessonId).setValue(updatedLesson)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, block.courseName + " Confirmed!", Toast.LENGTH_SHORT).show());
    }

    /**
     * Fetches schedule data from Firebase and triggers a UI refresh.
     */
    private void loadScheduleData() {
        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String title = snapshot.child("title").getValue(String.class);
                if (title != null) tvEditScheduleTitle.setText(title);

                currentLessons.clear();
                DataSnapshot lessonsSnapshot = snapshot.child("lessons");

                // Parse Firebase JSON structure into Java Lesson objects
                for (DataSnapshot lessonSnap : lessonsSnapshot.getChildren()) {
                    Lesson lesson = lessonSnap.getValue(Lesson.class);
                    if (lesson != null) currentLessons.add(lesson);
                }

                // Automatic UI Refresh: choose between List or Timeline based on current tab
                if (selectedDayInt == 0) drawCourseList(etSearchCourse.getText().toString());
                else {
                    drawTimelineBackground();
                    drawAllLessonsOnTimeline();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}