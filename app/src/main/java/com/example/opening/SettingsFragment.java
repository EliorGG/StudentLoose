package com.example.opening;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * SettingsFragment: Manages application configuration and user session.
 * This fragment allows users to toggle global notification settings,
 * view account info, and securely log out of the application.
 */
public class SettingsFragment extends Fragment {

    // UI components for display and interaction
    private TextView tvUserEmail;
    private TextView btnLogout;
    private TextView btnHelp;
    private TextView btnAbout;
    private Switch switchNotifications;

    // SharedPreferences for persistent local storage of settings
    private SharedPreferences sp;

    /**
     * Initializes the fragment UI and sets up listeners for settings management.
     * @param inflater The LayoutInflater used to inflate the fragment's XML.
     * @param container The parent view that the fragment's UI will be attached to.
     * @param savedInstanceState Bundle containing saved state data.
     * @return The root View of the fragment.
     */
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflating the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        // 1. View Binding: Linking XML IDs to Java objects
        tvUserEmail = view.findViewById(R.id.tvUserEmail);
        btnLogout = view.findViewById(R.id.btnLogout);
        btnHelp = view.findViewById(R.id.btnHelp);
        btnAbout = view.findViewById(R.id.btnAbout);
        switchNotifications = view.findViewById(R.id.switchNotifications);

        /* * Initializing SharedPreferences:
         * We use "MyPrefs" as the file name and MODE_PRIVATE so only this app can access it.
         * requireActivity() is used because SharedPreferences is an Activity-level context.
         */
        sp = requireActivity().getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);

        // 2. User Data: Retrieve the currently logged-in user from Firebase Auth
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null && currentUser.getEmail() != null) {
            tvUserEmail.setText(currentUser.getEmail());
        } else {
            tvUserEmail.setText("Not logged in");
        }

        /* * Global Notifications Toggle:
         * We set the switch state based on the saved preference in SharedPreferences.
         * Default value is 'true' if the key hasn't been created yet.
         */
        switchNotifications.setChecked(sp.getBoolean("notifications_enabled", true));

        /* * Listener for Switch Changes:
         * Whenever the user toggles the switch, we update the XML file in SharedPreferences.
         */
        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // Saving the new preference state
            sp.edit().putBoolean("notifications_enabled", isChecked).apply();
            Toast.makeText(requireContext(), "Notifications " + (isChecked ? "Enabled" : "Disabled"), Toast.LENGTH_SHORT).show();
        });

        // 3. Simple Button Listeners: Providing UI feedback/info
        btnHelp.setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Star a schedule in the Home tab to activate alerts!", Toast.LENGTH_LONG).show();
        });

        btnAbout.setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Creator: Elior Golan", Toast.LENGTH_SHORT).show();
        });

        /* * Logout Logic (Complex Task):
         * Handles both the cloud logout and the local session cleanup.
         */
        btnLogout.setOnClickListener(v -> {
            // Step 1: Tell Firebase to terminate the current session
            FirebaseAuth.getInstance().signOut();

            // Step 2: Clear local session flags in SharedPreferences
            SharedPreferences.Editor editor = sp.edit();
            editor.putBoolean("stay", false); // Disable automatic login for next launch
            editor.putString("username", ""); // Clear saved user identifier
            editor.apply(); // Asynchronous save to storage

            Toast.makeText(requireContext(), "Logged out successfully", Toast.LENGTH_SHORT).show();

            // Step 3: Redirect to login activity
            Intent intent = new Intent(requireActivity(), loginActivity.class);

            /* * INTENT FLAGS (Critical Syntax):
             * FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK
             * This tells Android to completely destroy the current task/stack and start a fresh one.
             * This prevents the user from clicking the 'Back' button to return to the dashboard
             * after they have logged out (Security measure).
             */
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        return view;
    }
}