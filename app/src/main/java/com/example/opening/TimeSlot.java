package com.example.opening;

/**
 * TimeSlot: A model class representing a specific time window for a lesson.
 * This class stores the day, start/end times, and the physical or virtual location.
 * It is designed for easy serialization within Firebase Realtime Database.
 */
public class TimeSlot {

    /**
     * dayOfWeek: Represented as an integer.
     * Convention: 1 = Sunday, 2 = Monday, ..., 6 = Friday.
     */
    private int dayOfWeek;

    /**
     * Time fields are stored as Strings in "HH:mm" format (e.g., "10:30").
     * Strings are used to simplify Firebase storage and display logic.
     */
    private String startTime;
    private String endTime;

    private String location;

    /**
     * Default Constructor: Required by Firebase.
     * When retrieving data, Firebase creates an empty instance and then
     * populates the fields using the setter methods.
     */
    public TimeSlot() {}

    /**
     * Parameterized Constructor: Used for manual object creation.
     * @param dayOfWeek Integer representing the day.
     * @param startTime Starting time string (HH:mm).
     * @param endTime Ending time string (HH:mm).
     * @param location Classroom or link name.
     */
    public TimeSlot(int dayOfWeek, String startTime, String endTime, String location) {
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.location = location;
    }

    /* Standard Getters and Setters:
     * Necessary for Firebase to map JSON keys to private Java fields.
     */

    public int getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
}