package com.example.opening;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.core.app.NotificationCompat;

/**
 * NotificationReceiver: A BroadcastReceiver that catches alarms scheduled by AlarmHelper.
 * Its primary role is to build and display a system notification when a class is about to start
 * and provide an action button to start the live countdown timer.
 */
public class NotificationReceiver extends BroadcastReceiver {

    // Unique ID for the notification channel (required for API 26+)
    private static final String CHANNEL_ID = "schedule_alerts_channel";

    /**
     * Triggered when the broadcast intent is received.
     * @param context The Context in which the receiver is running.
     * @param intent The Intent being received, containing course metadata.
     */
    @Override
    public void onReceive(Context context, Intent intent) {

        /* * Global Toggle Check:
         * We verify if the user has disabled all notifications in the Settings screen.
         */
        SharedPreferences sp = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        boolean isGlobalNotificationsEnabled = sp.getBoolean("notifications_enabled", true);

        // If notifications are disabled globally, we abort the process immediately
        if (!isGlobalNotificationsEnabled) {
            return;
        }

        // Extract metadata passed from AlarmHelper
        String courseName = intent.getStringExtra("COURSE_NAME");
        if (courseName == null) courseName = "Your class";

        int endHour = intent.getIntExtra("END_HOUR", 0);
        int endMinute = intent.getIntExtra("END_MINUTE", 0);

        // Access the system's NotificationManager to post the alert
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        /* * Notification Channel Setup:
         * Starting from Android 8.0 (Oreo), every notification must belong to a channel.
         */
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Class Alerts",
                    NotificationManager.IMPORTANCE_HIGH // High importance makes the notification pop up
            );
            channel.setDescription("Notifications for upcoming classes");
            notificationManager.createNotificationChannel(channel);
        }

        /* * Primary Intent:
         * This defines what happens when the user clicks the notification body (opens MainActivity).
         */
        Intent mainIntent = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Use current time as an ID to ensure multiple notifications can exist simultaneously
        int notificationId = (int) System.currentTimeMillis();

        /* * Action Button Intent:
         * This defines what happens when the user clicks the "Start Live Timer" button.
         * It prepares data to be sent to ClassTimerService.
         */
        Intent timerIntent = new Intent(context, ClassTimerService.class);
        timerIntent.putExtra("COURSE_NAME", courseName);
        timerIntent.putExtra("END_HOUR", endHour);
        timerIntent.putExtra("END_MINUTE", endMinute);

        PendingIntent timerPendingIntent;
        // Handling the way Services are started across different Android versions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Android Oreo+ requires ForegroundService call for background starts
            timerPendingIntent = PendingIntent.getForegroundService(
                    context,
                    notificationId + 1,
                    timerIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        } else {
            timerPendingIntent = PendingIntent.getService(
                    context,
                    notificationId + 1,
                    timerIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        }

        /* * Notification Building:
         * Configures the visual look, sound, and behavior of the notification.
         */
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("Class starting soon!")
                .setContentText(courseName + " is starting in 10 minutes.")
                .setPriority(NotificationCompat.PRIORITY_HIGH) // Priority for pre-Oreo devices
                .setAutoCancel(true) // Notification disappears when clicked
                .setVibrate(new long[]{0, 500, 500, 500}) // Pattern: [delay, vibrate, sleep, vibrate]
                .setContentIntent(pendingIntent) // Setting the click behavior
                .addAction(android.R.drawable.ic_media_play, "Start Live Timer", timerPendingIntent); // Action button

        // Dispatch the notification to the user's status bar
        notificationManager.notify(notificationId, builder.build());
    }
}