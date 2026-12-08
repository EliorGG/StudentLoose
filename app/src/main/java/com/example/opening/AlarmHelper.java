package com.example.opening;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;

/**
 * AlarmHelper: A utility class responsible for scheduling system-level alarms.
 * It translates the app's schedule data into Android's AlarmManager tasks
 * to ensure notifications trigger at the correct time.
 */
public class AlarmHelper {

    /**
     * Iterates through all confirmed lessons in the active schedule and schedules
     * a broadcast for each lesson, 10 minutes before its start time.
     * * @param context The application context required to access system services.
     * @param activeSchedule The schedule object containing the lessons to be scheduled.
     */
    public static void scheduleAlarmsForActiveSchedule(Context context, Schedule activeSchedule) {

        // Access shared preferences to check if the user has disabled notifications globally
        SharedPreferences sp = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        boolean isGlobalNotificationsEnabled = sp.getBoolean("notifications_enabled", true);

        // If global notifications are off, we exit the method immediately to save resources
        if (!isGlobalNotificationsEnabled) {
            return;
        }

        // AlarmManager is the system service that handles time-based tasks outside the app's lifecycle
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        // Basic null check to prevent crashes if the schedule data is missing
        if (activeSchedule == null || activeSchedule.getLessons() == null) {
            return;
        }

        /*
         * Nested Processing Loop:
         * 1. Iterate through every lesson in the schedule Map.
         * 2. Filter for lessons that are 'confirmed' (locked by user) and have notifications enabled.
         */
        for (Lesson lesson : activeSchedule.getLessons().values()) {
            if (lesson.isConfirmed() && lesson.isNotificationEnabled() && lesson.getScheduleOptions() != null) {

                // A lesson can have multiple time slots (e.g., Sunday 10:00 and Tuesday 10:00)
                for (TimeSlot slot : lesson.getScheduleOptions()) {

                    // Parse the "HH:mm" string into integers for the Calendar object
                    String[] startParts = slot.getStartTime().split(":");
                    int startHour = Integer.parseInt(startParts[0]);
                    int startMinute = Integer.parseInt(startParts[1]);

                    // End time parts are needed to pass metadata to the notification receiver
                    String[] endParts = slot.getEndTime().split(":");
                    int endHour = Integer.parseInt(endParts[0]);
                    int endMinute = Integer.parseInt(endParts[1]);

                    int dayOfWeek = slot.getDayOfWeek();

                    /*
                     * Calendar Logic:
                     * We initialize a Calendar instance to represent the exact moment of the class.
                     */
                    Calendar calendar = Calendar.getInstance();
                    calendar.set(Calendar.DAY_OF_WEEK, dayOfWeek);
                    calendar.set(Calendar.HOUR_OF_DAY, startHour);
                    calendar.set(Calendar.MINUTE, startMinute);
                    calendar.set(Calendar.SECOND, 0);

                    // Offset: Subtract 10 minutes to notify the user BEFORE the class starts
                    calendar.add(Calendar.MINUTE, -10);

                    /*
                     * Past-Time Check:
                     * If the calculated time has already passed today (or this week),
                     * we add 7 days to schedule it for the same day next week.
                     */
                    if (calendar.getTimeInMillis() < System.currentTimeMillis()) {
                        calendar.add(Calendar.DAY_OF_YEAR, 7);
                    }

                    /*
                     * PendingIntent Logic:
                     * A PendingIntent is a "token" given to the Android System.
                     * It allows the OS to start our NotificationReceiver even if the app is killed.
                     */
                    Intent intent = new Intent(context, NotificationReceiver.class);
                    intent.putExtra("COURSE_NAME", lesson.getCourseName());
                    intent.putExtra("END_HOUR", endHour);
                    intent.putExtra("END_MINUTE", endMinute);

                    /*
                     * Unique Request Code:
                     * AlarmManager identifies alarms by their 'requestCode'.
                     * We use the hashCode of (LessonID + Day) to ensure each class-day combination
                     * has its own unique slot in the system, preventing alarms from overwriting each other.
                     */
                    int requestCode = (lesson.getId() + dayOfWeek).hashCode();

                    // FLAG_IMMUTABLE is required for Android 12+ for security reasons
                    PendingIntent pendingIntent = PendingIntent.getBroadcast(
                            context,
                            requestCode,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    );

                    /*
                     * Scheduling the Alarm:
                     * We use 'Exact' methods to ensure the notification isn't delayed by battery optimization.
                     */
                    if (alarmManager != null) {
                        try {
                            // Android 6.0 (Marshmallow) and above support "AllowWhileIdle" (Doze mode bypass)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                alarmManager.setExactAndAllowWhileIdle(
                                        AlarmManager.RTC_WAKEUP, // Wake up device if screen is off
                                        calendar.getTimeInMillis(),
                                        pendingIntent
                                );
                            } else {
                                alarmManager.setExact(
                                        AlarmManager.RTC_WAKEUP,
                                        calendar.getTimeInMillis(),
                                        pendingIntent
                                );
                            }
                        } catch (SecurityException e) {
                            /* * Fallback: If 'Exact' alarm permission is missing on newer Android versions,
                             * we use the standard 'set' method.
                             */
                            alarmManager.set(
                                    AlarmManager.RTC_WAKEUP,
                                    calendar.getTimeInMillis(),
                                    pendingIntent
                            );
                        }
                    }
                }
            }
        }
    }
}