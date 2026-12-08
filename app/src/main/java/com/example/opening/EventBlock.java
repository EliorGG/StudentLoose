package com.example.opening;

/**
 * EventBlock: A UI-helper class (View Model) used to represent a lesson on the visual timeline.
 * Unlike the Lesson model, this class holds calculated positional data such as
 * total minutes and column offsets needed for drawing overlapping events.
 */
public class EventBlock {

    // Identification and Display data
    public String lessonId;
    public String courseName;
    public String colorHex;

    // Time representation in absolute minutes relative to the timeline start (e.g., 08:00)
    // These are used for calculating the Y-coordinate and height of the block
    public int startMins;
    public int endMins;

    // Time representation in standard format for text display inside the block
    public int startHour;
    public int startMinute;
    public int endHour;
    public int endMinute;

    /**
     * Flag to distinguish between a "confirmed" (locked) lesson
     * and a "potential" (draft/option) lesson.
     */
    public boolean isOption;

    /* * Layout Metadata:
     * These fields are used by the clustering algorithm to handle overlapping lessons.
     */

    /** * The specific visual column index (starting from 0) this block occupies
     * when multiple lessons overlap.
     */
    public int column;

    /**
     * The total number of parallel columns in the current cluster.
     * Used to calculate the width of the block (AvailableWidth / maxColumns).
     */
    public int maxColumns;

    /**
     * Constructor for creating a new EventBlock with all necessary rendering data.
     * * @param lessonId Unique ID of the original lesson.
     * @param courseName Name to display.
     * @param colorHex Color used for the background.
     * @param startHour Hour of start (for text).
     * @param startMinute Minute of start (for text).
     * @param endHour Hour of end (for text).
     * @param endMinute Minute of end (for text).
     * @param startMins Total minutes from timeline start (for positioning).
     * @param endMins Total minutes from timeline start (for positioning).
     * @param isOption True if the lesson is not yet confirmed.
     */
    public EventBlock(String lessonId, String courseName, String colorHex,
                      int startHour, int startMinute, int endHour, int endMinute,
                      int startMins, int endMins, boolean isOption) {
        this.lessonId = lessonId;
        this.courseName = courseName;
        this.colorHex = colorHex;
        this.startHour = startHour;
        this.startMinute = startMinute;
        this.endHour = endHour;
        this.endMinute = endMinute;
        this.startMins = startMins;
        this.endMins = endMins;
        this.isOption = isOption;
    }
}