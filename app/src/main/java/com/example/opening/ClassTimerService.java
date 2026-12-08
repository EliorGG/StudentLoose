package com.example.opening;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.CountDownTimer;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.util.Calendar;

/**
 * ClassTimerService: A Foreground Service that manages a live countdown timer.
 * It provides a persistent notification that updates every second to show the
 * remaining time until a class ends.
 */
public class ClassTimerService extends Service {

    private static final String CHANNEL_ID = "class_timer_channel";
    private static final int NOTIFICATION_ID = 1001; // Unique ID for the foreground notification

    private CountDownTimer countDownTimer;
    private NotificationManager notificationManager;
    private NotificationCompat.Builder notificationBuilder;

    /**
     * Called when the service is first created.
     * Initializes the notification manager and prepares the communication channel.
     */
    @Override
    public void onCreate() {
        super.onCreate();
        notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        createNotificationChannel();
    }

    /**
     * Called every time a client starts the service using startService(Intent).
     * @param intent The Intent supplied to startService, containing class data or stop actions.
     * @param flags Additional data about this start request.
     * @param startId A unique integer representing this specific request to start.
     * @return START_STICKY to ensure the service is restarted if killed by the system.
     */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Logic: Check if the user clicked the "Stop" button in the notification
        if (intent != null && "STOP_TIMER".equals(intent.getAction())) {
            stopTimerAndService();
            return START_NOT_STICKY; // Do not restart if explicitly stopped
        }

        String courseName = "Class";
        int endHour = 0;
        int endMinute = 0;

        // Extracting data passed from NotificationReceiver
        if (intent != null) {
            courseName = intent.getStringExtra("COURSE_NAME");
            if (courseName == null) courseName = "Class";
            endHour = intent.getIntExtra("END_HOUR", 0);
            endMinute = intent.getIntExtra("END_MINUTE", 0);
        }

        // Calculate end time in milliseconds using Calendar
        Calendar endCalendar = Calendar.getInstance();
        endCalendar.set(Calendar.HOUR_OF_DAY, endHour);
        endCalendar.set(Calendar.MINUTE, endMinute);
        endCalendar.set(Calendar.SECOND, 0);

        long endTimeMillis = endCalendar.getTimeInMillis();
        long currentTimeMillis = System.currentTimeMillis();
        long timeRemainingMillis = endTimeMillis - currentTimeMillis;

        // Validation: If class already ended, don't start the service
        if (timeRemainingMillis <= 0) {
            stopSelf();
            return START_NOT_STICKY;
        }

        /* * Crucial: Foreground services MUST display a notification.
         * This tells the user (and the OS) that the app is performing a visible task.
         */
        startForegroundServiceWithNotification(courseName);
        startCountdown(timeRemainingMillis, courseName);

        return START_STICKY; // System will try to recreate service if memory pressure kills it
    }

    /**
     * Builds and displays the foreground notification with a "Stop" button.
     * @param courseName The name of the course to display in the notification.
     */
    private void startForegroundServiceWithNotification(String courseName) {
        // Create an intent to stop this service via the notification action button
        Intent stopIntent = new Intent(this, ClassTimerService.class);
        stopIntent.setAction("STOP_TIMER");

        // FLAG_IMMUTABLE is required for Android 12+ for system-triggered intents
        PendingIntent stopPendingIntent = PendingIntent.getService(
                this, 0, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        notificationBuilder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_agenda)
                .setContentTitle(courseName + " is running")
                .setContentText("Calculating time remaining...")
                .setOnlyAlertOnce(true) // Prevents sound/vibration on every second update
                .setOngoing(true) // User cannot swipe away the notification
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Timer", stopPendingIntent);

        // This call moves the service to the foreground state
        startForeground(NOTIFICATION_ID, notificationBuilder.build());
    }

    /**
     * Initializes and starts the tick-by-tick countdown logic.
     * @param timeRemainingMillis Total duration for the timer.
     * @param courseName The name of the course for UI display.
     */
    private void startCountdown(long timeRemainingMillis, String courseName) {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        // Tick every 1000ms (1 second)
        countDownTimer = new CountDownTimer(timeRemainingMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                // Formatting milliseconds into HH:mm:ss or mm:ss
                long hours = (millisUntilFinished / 1000) / 3600;
                long minutes = ((millisUntilFinished / 1000) % 3600) / 60;
                long seconds = (millisUntilFinished / 1000) % 60;

                String timeFormatted;
                if (hours > 0) {
                    timeFormatted = String.format("%02d:%02d:%02d", hours, minutes, seconds);
                } else {
                    timeFormatted = String.format("%02d:%02d", minutes, seconds);
                }

                // Update existing notification with the new time string
                notificationBuilder.setContentText("Time remaining: " + timeFormatted);
                notificationManager.notify(NOTIFICATION_ID, notificationBuilder.build());
            }

            @Override
            public void onFinish() {
                // UI cleanup once timer hits zero
                notificationBuilder.setContentText("Class is over!")
                        .setOngoing(false) // Allow user to swipe away now
                        .clearActions();
                notificationManager.notify(NOTIFICATION_ID, notificationBuilder.build());
                stopSelf(); // Kill the service as its job is done
            }
        };
        countDownTimer.start();
    }

    /**
     * Gracefully stops the countdown timer and removes the service from foreground.
     */
    private void stopTimerAndService() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        stopForeground(true); // Remove notification
        stopSelf(); // Stop service
    }

    /**
     * Required for Android 8.0 (Oreo) and above to display notifications.
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Live Class Timer",
                    NotificationManager.IMPORTANCE_LOW // Low priority avoids annoying sounds every second
            );
            channel.setDescription("Shows remaining time for active classes");
            notificationManager.createNotificationChannel(channel);
        }
    }

    /**
     * Services must implement this, but we don't use 'Binding' in this project.
     */
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    /**
     * Standard lifecycle cleanup to ensure the timer stops if the service is destroyed.
     */
    @Override
    public void onDestroy() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        super.onDestroy();
    }
}