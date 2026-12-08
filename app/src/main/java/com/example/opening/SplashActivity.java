package com.example.opening;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * SplashActivity: The entry point of the application.
 * This class handles the initial branding display and determines
 * the user's starting destination based on their login session status.
 */
public class SplashActivity extends AppCompatActivity {

    /**
     * Handler: A mechanism used to schedule messages and runnables
     * to be executed at some point in the future.
     */
    private Handler handler;

    /**
     * SharedPreferences: Used to access persistent local data.
     */
    SharedPreferences sp;

    /**
     * Initializes the activity, sets up modern UI layout, and schedules the redirection logic.
     * @param savedInstanceState If the activity is being re-initialized, this contains the data
     * it most recently supplied in onSaveInstanceState(Bundle).
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Enables Edge-to-Edge: This allows the app content to draw behind the status bar
        // and navigation bar for a more immersive and modern user experience.
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);

        // Listener used to handle WindowInsets (like status bar or navigation bar height).
        // It ensures that padding is applied so that content is not obscured by system UI elements.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize SharedPreferences using "MyPrefs" file.
        // MODE_PRIVATE ensures that this data is only accessible by this application.
        sp = getSharedPreferences("MyPrefs", MODE_PRIVATE);

        // A Handler is initialized to manage a delayed execution.
        handler = new Handler();

        // postDelayed is used to trigger a task after a specific timeframe (2 seconds).
        // This is done to prevent blocking the UI thread while waiting.
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                Intent intent;

                /*
                 * Branching Logic:
                 * We retrieve the "stay" boolean. If it's true, the user previously opted to stay logged in.
                 * The second parameter (false) is the default value returned if the key doesn't exist.
                 */
                if(sp.getBoolean("stay", false)){
                    // Context (SplashActivity.this) is the source, MainActivity.class is the target.
                    intent = new Intent(SplashActivity.this, MainActivity.class);
                }
                else{
                    // If no active session is found, route to the Login screen.
                    intent = new Intent(SplashActivity.this, loginActivity.class);
                }

                // Starts the transition between the two activities.
                startActivity(intent);

                // CRITICAL: finish() removes this activity from the 'Back Stack'.
                // This ensures that when the user presses 'Back' from the next screen,
                // they are not brought back to the Splash screen, which would be a UX flaw.
                finish();
            }
        }, 2000); // 2000 milliseconds = 2 seconds delay.
    }
}