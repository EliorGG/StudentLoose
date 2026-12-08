package com.example.opening;

import java.util.HashMap;

/**
 * Schedule: The primary data model representing an entire timetable.
 * This class serves as the root node in Firebase for all user-created schedules.
 * It contains metadata (title, status) and a collection of individual lessons.
 */
public class Schedule {

    // Unique identifier for the schedule object
    private String scheduleId;

    // The UID of the owner, used to filter data so users only see their own schedules
    private String userId;

    // The name given to the schedule (e.g., "Semester A", "Final Exams")
    private String title;

    /**
     * isCurrentActive: A crucial flag that determines if THIS schedule is the one
     * currently pinned to the home screen and triggering system alarms.
     */
    private boolean isCurrentActive;

    /**
     * lessons: A collection of Lesson objects.
     * LOGIC CHANGE: We use HashMap<String, Lesson> instead of List<Lesson>.
     * Why? Firebase stores data as JSON. Using a Map where the Key is the Lesson ID
     * allows for direct access and updates to a specific lesson without
     * iterating through an entire list, making the app much faster and more efficient.
     */
    private HashMap<String, Lesson> lessons;

    /**
     * lastUpdated: Stores the timestamp of the last modification.
     * Useful for sorting schedules by the most recently edited.
     */
    private long lastUpdated;

    /**
     * Default Constructor: Required by Firebase SDK for data deserialization.
     */
    public Schedule() {
        this.lessons = new HashMap<>();
        this.isCurrentActive = true; // Default to true for new schedules
        this.lastUpdated = System.currentTimeMillis();
    }

    /**
     * Parameterized Constructor: Used when creating a new schedule programmatically.
     * @param scheduleId Unique ID generated via Firebase .push().
     * @param userId The UID of the authenticated user.
     * @param title Display title.
     * @param isCurrentActive Pin status.
     * @param lessons Initial map of lessons (can be null).
     */
    public Schedule(String scheduleId, String userId, String title,
                    boolean isCurrentActive, HashMap<String, Lesson> lessons) {
        this.scheduleId = scheduleId;
        this.userId = userId;
        this.title = title;
        this.isCurrentActive = isCurrentActive;

        // Null-safety check: Ensures the 'lessons' field is never null to avoid crashes
        this.lessons = lessons != null ? lessons : new HashMap<>();
        this.lastUpdated = System.currentTimeMillis();
    }

    /* Standard Getters and Setters:
     * Firebase uses these methods to map database fields to Java variables.
     */

    public String getScheduleId() { return scheduleId; }
    public void setScheduleId(String scheduleId) { this.scheduleId = scheduleId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public boolean isCurrentActive() { return isCurrentActive; }
    public void setCurrentActive(boolean currentActive) { isCurrentActive = currentActive; }

    /**
     * Returns the map of lessons.
     * Note: In Firebase, this will appear as a nested JSON object.
     */
    public HashMap<String, Lesson> getLessons() { return lessons; }
    public void setLessons(HashMap<String, Lesson> lessons) { this.lessons = lessons; }

    public long getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(long lastUpdated) { this.lastUpdated = lastUpdated; }
}