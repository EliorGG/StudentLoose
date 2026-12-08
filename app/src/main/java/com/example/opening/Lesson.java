package com.example.opening;

import java.util.ArrayList;
import java.util.List;

/**
 * Lesson: A model class representing a single academic course or lesson.
 * This class is designed to be compatible with Firebase Realtime Database,
 * allowing for easy serialization and deserialization of course data.
 */
public class Lesson {

    // Unique identifier for the lesson within a schedule
    private String id;

    // Display properties
    private String courseName;
    private String lessonType; // e.g., "Lecture", "Lab", "Practice"
    private String colorHex;   // Hexadecimal color code for the UI theme

    /**
     * isConfirmed: A logical flag used to distinguish between:
     * false - A "Draft" lesson (shows multiple time options with dashed borders).
     * true  - A "Locked" lesson (shows a single fixed time with solid background).
     */
    private boolean isConfirmed;

    /**
     * notificationEnabled: A specific flag to toggle alarms for this particular lesson.
     */
    private boolean notificationEnabled;

    /**
     * scheduleOptions: A list of potential time slots for this lesson.
     * In a draft state, this contains all options.
     * Once confirmed, it usually contains only the selected slot.
     */
    private List<TimeSlot> scheduleOptions;

    /**
     * Default Constructor: Required by Firebase.
     * Firebase needs an empty constructor to create an instance of the class
     * before populating the fields with data from the database.
     */
    public Lesson() {
        // Default initialization to prevent NullPointerExceptions
        this.colorHex = "#E0E0E0";
        this.scheduleOptions = new ArrayList<>();
        this.isConfirmed = false;
        this.notificationEnabled = true; // Alerts are on by default
    }

    /**
     * Parameterized Constructor: Used for manual object creation within the app logic.
     * @param id Unique ID.
     * @param courseName Name of the course.
     * @param lessonType Type of the meeting.
     * @param colorHex Theme color.
     * @param isConfirmed Whether the lesson is finalized.
     * @param scheduleOptions List of time possibilities.
     */
    public Lesson(String id, String courseName, String lessonType, String colorHex, boolean isConfirmed, List<TimeSlot> scheduleOptions) {
        this.id = id;
        this.courseName = courseName;
        this.lessonType = lessonType;
        this.colorHex = colorHex;
        this.isConfirmed = isConfirmed;
        this.scheduleOptions = scheduleOptions;
        this.notificationEnabled = true;
    }

    /* Standard Getters and Setters:
     * These are essential for Firebase to access and modify private fields.
     */

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getLessonType() { return lessonType; }
    public void setLessonType(String lessonType) { this.lessonType = lessonType; }

    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }

    public boolean isConfirmed() { return isConfirmed; }
    public void setConfirmed(boolean confirmed) { this.isConfirmed = confirmed; }

    public boolean isNotificationEnabled() { return notificationEnabled; }
    public void setNotificationEnabled(boolean notificationEnabled) { this.notificationEnabled = notificationEnabled; }

    public List<TimeSlot> getScheduleOptions() { return scheduleOptions; }
    public void setScheduleOptions(List<TimeSlot> scheduleOptions) { this.scheduleOptions = scheduleOptions; }
}