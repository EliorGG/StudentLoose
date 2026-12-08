package com.example.opening;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Toolbar;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

/**
 * MainActivity: The primary shell of the application.
 * This class acts as a host for different Fragments and manages navigation
 * through a BottomNavigationView. It also displays a personalized greeting.
 */
public class MainActivity extends AppCompatActivity {

    /**
     * UI components and persistent data references.
     */
    TextView txt;
    SharedPreferences sp;

    /**
     * Fragment instances initialized to be swapped within the main container.
     */
    BottomNavigationView bottomNavigationView;
    HomeFragment homeFragment = new HomeFragment();
    NotificationFragment notificationFragment = new NotificationFragment();
    SettingsFragment settingsFragment = new SettingsFragment();
    ProfileFragment profileFragment = new ProfileFragment();

    /**
     * Initializes the activity, sets up the initial fragment, and handles navigation events.
     * @param savedInstanceState Bundle containing the saved state of the activity.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // UI rendering configuration for modern displays
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // WindowInsets logic to ensure content is padded away from system bars (Notch/Status bar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Retrieve local data to display the logged-in user's email/username
        sp = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        txt = findViewById(R.id.txtMain);

        // Extracting string from SP. The second parameter is the default value (null) if key is missing.
        txt.setText("hello " + sp.getString("username", null));

        // Binding the BottomNavigationView from XML
        bottomNavigationView = findViewById(R.id.btmNavi);

        /*
         * Fragment Transaction:
         * We use getSupportFragmentManager to manage the lifecycle of Fragments.
         * 'replace' swaps the current view inside R.id.container with the homeFragment.
         * 'commit' executes the transaction.
         */
        getSupportFragmentManager().beginTransaction().replace(R.id.container, homeFragment).commit();

        /*
         * Navigation Listener:
         * Triggered whenever a user clicks an item in the Bottom Navigation bar.
         */
        bottomNavigationView.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            /**
             * Handles fragment swapping based on the selected menu item.
             * @param item The selected menu item.
             * @return boolean true to indicate the item selection is handled.
             */
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();

                // Logical branching for navigation using fragment transactions
                if (itemId == R.id.home) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.container, homeFragment).commit();
                    return true;
                } else if (itemId == R.id.notification) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.container, notificationFragment).commit();
                    return true;
                } else if (itemId == R.id.settings) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.container, settingsFragment).commit();
                    return true;
                } else if (itemId == R.id.profile) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.container, profileFragment).commit();
                    return true;
                }
                return false; // Returns false if no matching ID was found
            }
        });
    }
}