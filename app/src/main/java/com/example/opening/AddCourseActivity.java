package com.example.opening;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * AddCourseActivity: Handles the creation of a new course/lesson.
 * This activity allows users to input course details, select a theme color,
 * and dynamically add multiple time options (TimeSlots) for a single course.
 */
public class AddCourseActivity extends AppCompatActivity {

    // Reference to the specific schedule in Firebase where the course will be added
    private String scheduleId;
    private DatabaseReference databaseReference;

    private EditText etCourseTitle;
    private Spinner spinnerLessonType;
    private LinearLayout layoutOptionsContainer;

    // Default color hex code if the user doesn't pick one
    private String selectedColorHex = "#BBDEFB";

    /**
     * Initializes the activity, sets up spinners, and inflates the first time-option row.
     * @param savedInstanceState Bundle containing the saved state.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_course);

        // Retrieve the Schedule ID passed from the previous activity (EditScheduleActivity)
        scheduleId = getIntent().getStringExtra("SCHEDULE_ID");
        if (scheduleId == null) {
            Toast.makeText(this, "Schedule ID error", Toast.LENGTH_SHORT).show();
            finish(); // Close activity if no ID is found
            return;
        }

        // Point the database reference to: Schedules -> [scheduleId]
        databaseReference = FirebaseDatabase.getInstance().getReference("Schedules").child(scheduleId);

        // Bind UI components
        ImageButton btnBack = findViewById(R.id.btnBackFromAdd);
        etCourseTitle = findViewById(R.id.etCourseTitleFull);
        spinnerLessonType = findViewById(R.id.spinnerLessonType);
        layoutOptionsContainer = findViewById(R.id.layoutOptionsContainerFull);
        Button btnAddOption = findViewById(R.id.btnAddTimeOptionFull);
        Button btnSave = findViewById(R.id.btnSaveCourseFull);

        btnBack.setOnClickListener(v -> finish());

        /* * Spinner Setup:
         * ArrayAdapter connects the string array to the Spinner UI.
         */
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"Lecture", "Practice", "Lab", "High School Class"});
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLessonType.setAdapter(typeAdapter);

        // Setup the custom color picker logic
        setupColorSelection();

        // Add the first time-option row by default so the user doesn't see an empty list
        addTimeOptionRow();

        // Listener to allow adding more time-option rows dynamically
        btnAddOption.setOnClickListener(v -> addTimeOptionRow());

        // Save logic
        btnSave.setOnClickListener(v -> saveCourseToFirebase());
    }

    /**
     * Sets up click listeners for color views to provide visual feedback.
     * Uses the 'tag' property in XML to store the Hex color value.
     */
    private void setupColorSelection() {
        View[] colorViews = {
                findViewById(R.id.colorBlue),
                findViewById(R.id.colorGreen),
                findViewById(R.id.colorRed),
                findViewById(R.id.colorYellow),
                findViewById(R.id.colorPurple)
        };

        for (View colorView : colorViews) {
            colorView.setOnClickListener(v -> {
                // Visual feedback: Dim all colors and highlight the selected one
                for (View cv : colorViews) {
                    cv.setAlpha(0.4f);
                }
                v.setAlpha(1.0f); // Fully visible means selected

                // Get the hex code stored in the android:tag attribute of the view
                selectedColorHex = v.getTag().toString();
            });
            colorView.setAlpha(0.4f);
        }
        // Initialize with the first color (Blue) selected
        colorViews[0].setAlpha(1.0f);
    }

    /**
     * Dynamically inflates a new time-option row (XML layout) and adds it to the container.
     * This allows a single course to have multiple potential hours/locations.
     */
    private void addTimeOptionRow() {
        // LayoutInflater converts the XML file (item_time_option) into a Java View object
        View rowView = LayoutInflater.from(this).inflate(R.layout.item_time_option, layoutOptionsContainer, false);

        Spinner spinnerDay = rowView.findViewById(R.id.spinnerDay);
        TextView tvStart = rowView.findViewById(R.id.tvStartTime);
        TextView tvEnd = rowView.findViewById(R.id.tvEndTime);
        ImageButton btnRemove = rowView.findViewById(R.id.btnRemoveOption);

        // Setup the Day spinner within this specific row
        ArrayAdapter<String> dayAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"Sun", "Mon", "Tue", "Wed", "Thu", "Fri"});
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDay.setAdapter(dayAdapter);

        // Click listeners for time selection
        tvStart.setOnClickListener(v -> showTimePicker(tvStart));
        tvEnd.setOnClickListener(v -> showTimePicker(tvEnd));

        // Listener to remove this specific row from the UI
        btnRemove.setOnClickListener(v -> layoutOptionsContainer.removeView(rowView));

        // Add the fully prepared row to the main vertical layout
        layoutOptionsContainer.addView(rowView);
    }

    /**
     * Shows a standard Android TimePickerDialog.
     * @param targetTextView The TextView that will be updated with the selected time.
     */
    private void showTimePicker(TextView targetTextView) {
        TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                (view, hourOfDay, minute) -> {
                    // Formats time to 00:00 style
                    String formattedTime = String.format("%02d:%02d", hourOfDay, minute);
                    targetTextView.setText(formattedTime);
                }, 10, 0, true); // Initial time set to 10:00 AM
        timePickerDialog.show();
    }

    /**
     * Validates all input fields and rows, then saves the Course (Lesson) to Firebase.
     * This method contains complex validation logic for time ranges and durations.
     */
    private void saveCourseToFirebase() {
        String title = etCourseTitle.getText().toString().trim();
        String lessonType = spinnerLessonType.getSelectedItem().toString();

        // Basic validation
        if (title.isEmpty()) {
            Toast.makeText(this, "Please enter course name", Toast.LENGTH_SHORT).show();
            return;
        }

        // Ensure at least one time row exists
        int optionsCount = layoutOptionsContainer.getChildCount();
        if (optionsCount == 0) {
            Toast.makeText(this, "Add at least one time option", Toast.LENGTH_SHORT).show();
            return;
        }

        List<TimeSlot> hintsToSave = new ArrayList<>();

        /*
         * Complex Extraction Loop:
         * Iterates through the dynamically added rows in the LinearLayout
         * to extract data from each row's individual views.
         */
        for (int i = 0; i < optionsCount; i++) {
            // Get the root view of the current row
            View rowView = layoutOptionsContainer.getChildAt(i);

            Spinner spinnerDay = rowView.findViewById(R.id.spinnerDay);
            TextView tvStart = rowView.findViewById(R.id.tvStartTime);
            TextView tvEnd = rowView.findViewById(R.id.tvEndTime);
            EditText etLocation = rowView.findViewById(R.id.etLocation);

            // Convert spinner selection to integer day (1=Sun, 2=Mon...)
            int rowDayInt = spinnerDay.getSelectedItemPosition() + 1;
            String location = etLocation.getText().toString().trim();
            if(location.isEmpty()) location = "TBD";

            // Parse time strings into hours and minutes
            String[] startParts = tvStart.getText().toString().split(":");
            String[] endParts = tvEnd.getText().toString().split(":");

            int startH = Integer.parseInt(startParts[0]);
            int startM = Integer.parseInt(startParts[1]);
            int endH = Integer.parseInt(endParts[0]);
            int endM = Integer.parseInt(endParts[1]);

            // Business Logic Validation: Time range (06:00 to 23:00)
            if (startH < 6) {
                Toast.makeText(this, "Classes cannot start before 06:00 AM!", Toast.LENGTH_LONG).show();
                return;
            }
            if (endH > 24 || (endH == 24 && endM > 0)) {
                Toast.makeText(this, "Classes cannot end after 11:00 PM!", Toast.LENGTH_LONG).show();
                return;
            }

            // Calculation Logic: Duration validation
            int startTotalMinutes = (startH * 60) + startM;
            int endTotalMinutes = (endH * 60) + endM;
            int durationMinutes = endTotalMinutes - startTotalMinutes;

            if (durationMinutes < 30) {
                if (durationMinutes <= 0) {
                    Toast.makeText(this, "End time must be after start time!", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "A lesson must be at least 30 minutes long!", Toast.LENGTH_LONG).show();
                }
                return;
            }

            // Re-format for clean storage
            String startTimeStr = String.format("%02d:%02d", startH, startM);
            String endTimeStr = String.format("%02d:%02d", endH, endM);

            // Add valid time slot to the temporary list
            hintsToSave.add(new TimeSlot(rowDayInt, startTimeStr, endTimeStr, location));
        }

        /*
         * Firebase Storage:
         * .push().getKey() generates a unique ID for the new Lesson.
         * The new lesson is initialized with 'isConfirmed = false' because
         * these are currently just "options" for the user to choose from later.
         */
        String newLessonId = databaseReference.child("lessons").push().getKey();
        if (newLessonId != null) {
            Lesson newLesson = new Lesson(newLessonId, title, lessonType, selectedColorHex, false, hintsToSave);
            databaseReference.child("lessons").child(newLessonId).setValue(newLesson)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Course Options Saved!", Toast.LENGTH_SHORT).show();
                        finish(); // Close activity and return to EditScheduleActivity
                    });
        }
    }
}