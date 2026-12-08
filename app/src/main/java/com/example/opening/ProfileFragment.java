package com.example.opening;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;

/**
 * ProfileFragment: Manages user profile information.
 * This fragment allows users to view and update their personal details,
 * synchronizing data with Firebase Realtime Database. It features an "Edit Mode"
 * that toggles field interactivity and visual styling.
 */
public class ProfileFragment extends Fragment {

    // UI Input fields
    private EditText etFullName, etUniversity, etMajor, etRole, etHighSchool, etAchievements;

    // Floating Action Button (FAB) that switches between "Edit" and "Save" icons
    private FloatingActionButton fabEditProfile;

    /**
     * State flag:
     * false = View Mode (Fields are locked and look like plain text).
     * true = Edit Mode (Fields are unlocked with visible borders).
     */
    private boolean isEditMode = false;

    // Firebase reference pointing to the specific user's profile node
    private DatabaseReference profileRef;

    /**
     * Initializes the fragment UI, sets up Firebase references, and defines button logic.
     */
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        // 1. View Binding: Mapping XML IDs to Java objects
        etFullName = view.findViewById(R.id.etFullName);
        etUniversity = view.findViewById(R.id.etUniversity);
        etMajor = view.findViewById(R.id.etMajor);
        etRole = view.findViewById(R.id.etRole);
        etHighSchool = view.findViewById(R.id.etHighSchool);
        etAchievements = view.findViewById(R.id.etAchievements);
        fabEditProfile = view.findViewById(R.id.fabEditProfile);

        // 2. Firebase Initialization: Security check and path definition
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            String uid = currentUser.getUid();
            /*
             * Hierarchical Path: Users -> [Unique ID] -> Profile
             * This ensures each user can only access their own private data.
             */
            profileRef = FirebaseDatabase.getInstance().getReference("Users").child(uid).child("Profile");
            loadProfileData();
        } else {
            Toast.makeText(requireContext(), "Error: User not logged in", Toast.LENGTH_SHORT).show();
        }

        // 3. Initial State: Fields are locked by default
        toggleFields(false);

        // 4. Handle Edit/Save button logic
        fabEditProfile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isEditMode) {
                    // Transition to Edit Mode
                    isEditMode = true;
                    toggleFields(true); // Unlock UI
                    fabEditProfile.setImageResource(android.R.drawable.ic_menu_save); // Switch to Save icon
                    Toast.makeText(requireContext(), "Edit mode enabled", Toast.LENGTH_SHORT).show();
                } else {
                    // Transition back to View Mode and save data
                    isEditMode = false;
                    toggleFields(false); // Lock UI
                    fabEditProfile.setImageResource(android.R.drawable.ic_menu_edit); // Switch back to Edit icon

                    // Persistent storage update
                    if (profileRef != null) {
                        saveProfileData();
                    }
                }
            }
        });

        return view;
    }

    /**
     * Fetches existing profile data from Firebase.
     * Uses ValueEventListener to keep the UI in sync if data changes elsewhere.
     */
    private void loadProfileData() {
        profileRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    /*
                     * Snapshot processing:
                     * Data is retrieved from Firebase keys and set to the EditText fields.
                     * Using getSnapshotString helper to ensure null-safety.
                     */
                    etFullName.setText(getSnapshotString(snapshot, "fullName"));
                    etUniversity.setText(getSnapshotString(snapshot, "university"));
                    etMajor.setText(getSnapshotString(snapshot, "major"));
                    etRole.setText(getSnapshotString(snapshot, "role"));
                    etHighSchool.setText(getSnapshotString(snapshot, "highSchool"));
                    etAchievements.setText(getSnapshotString(snapshot, "achievements"));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (getContext() != null) {
                    Toast.makeText(requireContext(), "Failed to load profile data", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    /**
     * Packs all user input into a HashMap and pushes it to Firebase as a single object.
     * Using a HashMap is efficient for updating multiple fields simultaneously.
     */
    private void saveProfileData() {
        HashMap<String, Object> profileData = new HashMap<>();
        // .trim() removes unnecessary white spaces at the start/end
        profileData.put("fullName", etFullName.getText().toString().trim());
        profileData.put("university", etUniversity.getText().toString().trim());
        profileData.put("major", etMajor.getText().toString().trim());
        profileData.put("role", etRole.getText().toString().trim());
        profileData.put("highSchool", etHighSchool.getText().toString().trim());
        profileData.put("achievements", etAchievements.getText().toString().trim());

        // setValue() overwrites the data at the current profileRef path
        profileRef.setValue(profileData)
                .addOnSuccessListener(aVoid -> Toast.makeText(requireContext(), "Profile saved!", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(requireContext(), "Failed to save profile", Toast.LENGTH_SHORT).show());
    }

    /**
     * Helper method to safely extract strings from Firebase snapshots.
     * Prevents NullPointerExceptions if a key is missing in the database.
     * @param snapshot The data snapshot from Firebase.
     * @param key The key of the field to retrieve.
     * @return The string value or an empty string if null.
     */
    private String getSnapshotString(DataSnapshot snapshot, String key) {
        String value = snapshot.child(key).getValue(String.class);
        return value != null ? value : "";
    }

    /**
     * Manages the visual and interactive state of the profile fields.
     * @param isEnabled If true, fields become interactive with borders.
     * If false, fields look like flat text labels.
     */
    private void toggleFields(boolean isEnabled) {
        // Interactivity toggle
        etFullName.setEnabled(isEnabled);
        etUniversity.setEnabled(isEnabled);
        etMajor.setEnabled(isEnabled);
        etRole.setEnabled(isEnabled);
        etHighSchool.setEnabled(isEnabled);
        etAchievements.setEnabled(isEnabled);

        if (isEnabled) {
            /*
             * Visual Logic (Edit Mode):
             * Fetch the default EditText background from the current app theme
             * to restore the standard underline/box.
             */
            TypedValue typedValue = new TypedValue();
            requireContext().getTheme().resolveAttribute(android.R.attr.editTextBackground, typedValue, true);
            int defaultBackground = typedValue.resourceId;

            etFullName.setBackgroundResource(defaultBackground);
            etUniversity.setBackgroundResource(defaultBackground);
            etMajor.setBackgroundResource(defaultBackground);
            etRole.setBackgroundResource(defaultBackground);
            etHighSchool.setBackgroundResource(defaultBackground);
            etAchievements.setBackgroundResource(defaultBackground);
        } else {
            /*
             * Visual Logic (View Mode):
             * Set background to transparent. This hides the EditText borders/lines,
             * making the profile look like a static info card.
             */
            etFullName.setBackgroundResource(android.R.color.transparent);
            etUniversity.setBackgroundResource(android.R.color.transparent);
            etMajor.setBackgroundResource(android.R.color.transparent);
            etRole.setBackgroundResource(android.R.color.transparent);
            etHighSchool.setBackgroundResource(android.R.color.transparent);
            etAchievements.setBackgroundResource(android.R.color.transparent);
        }
    }
}