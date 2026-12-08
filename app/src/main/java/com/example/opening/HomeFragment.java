package com.example.opening;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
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

import java.util.ArrayList;

/**
 * HomeFragment: The main dashboard of the application.
 * This fragment displays the user's schedules, handles real-time updates from Firebase,
 * provides search/filtering capabilities, and manages schedule activation/deletion.
 */
public class HomeFragment extends Fragment implements View.OnClickListener, ValueEventListener {

    // UI Components
    private ListView listView;
    private ScheduleAdapter adapter;

    // Lists for handling data: one for all user data, one for what's currently shown (filtered)
    private ArrayList<Schedule> fullScheduleList;
    private ArrayList<Schedule> displayScheduleList;

    private FloatingActionButton btnAdd;
    private EditText etSearch;

    // Firebase Reference for "Schedules" node
    private DatabaseReference databaseReference;
    private String currentUserId;

    /**
     * Initializes the fragment UI and sets up Firebase listeners.
     * @param inflater The LayoutInflater object that can be used to inflate views in the fragment.
     * @param container If non-null, this is the parent view that the fragment's UI should be attached to.
     * @param savedInstanceState If non-null, this fragment is being re-constructed from a previous saved state.
     * @return The View for the fragment's UI.
     */
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        // Security check: If no user is logged in, force redirect to Login Activity
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            startActivity(new Intent(requireActivity(), loginActivity.class));
            requireActivity().finish();
            return view;
        }
        currentUserId = currentUser.getUid();

        // Bind UI elements
        listView = view.findViewById(R.id.listViewSchedules);
        btnAdd = view.findViewById(R.id.fabAddSchedule);
        etSearch = view.findViewById(R.id.etSearch);

        btnAdd.setOnClickListener(this);

        fullScheduleList = new ArrayList<>();
        displayScheduleList = new ArrayList<>();

        // Connect to Firebase "Schedules" and attach 'this' as the ValueEventListener
        databaseReference = FirebaseDatabase.getInstance().getReference("Schedules");
        databaseReference.addValueEventListener(this);

        /*
         * Setup Adapter with custom Callback/Interface:
         * This allows the Adapter to tell the Fragment when a button INSIDE a list item is clicked.
         */
        adapter = new ScheduleAdapter(requireContext(), displayScheduleList, new ScheduleAdapter.OnScheduleActionListener() {
            @Override
            public void onDeleteClick(Schedule schedule) {
                showDeleteDialog(schedule);
            }

            @Override
            public void onActiveToggleClick(Schedule schedule) {
                toggleActiveSchedule(schedule);
            }
        });
        listView.setAdapter(adapter);

        // Standard item click: navigate to the editor for the specific schedule
        listView.setOnItemClickListener((parent, v, position, id) -> {
            Schedule clickedSchedule = displayScheduleList.get(position);
            Intent intent = new Intent(requireActivity(), EditScheduleActivity.class);
            intent.putExtra("SCHEDULE_ID", clickedSchedule.getScheduleId());
            startActivity(intent);
        });

        // Dynamic Search: triggers filtering as the user types
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterSchedules(s.toString());
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        return view;
    }

    /**
     * Filters the schedule list based on a search query.
     * @param searchText The string to search for in schedule titles.
     */
    private void filterSchedules(String searchText) {
        displayScheduleList.clear();

        if (searchText.isEmpty()) {
            // Show everything if search is empty
            displayScheduleList.addAll(fullScheduleList);
        } else {
            String lowerCaseFilter = searchText.toLowerCase();
            for (Schedule schedule : fullScheduleList) {
                // Case-insensitive matching
                if (schedule.getTitle().toLowerCase().contains(lowerCaseFilter)) {
                    displayScheduleList.add(schedule);
                }
            }
        }
        // notifyDataSetChanged() tells the ListView to redraw itself with new data
        adapter.notifyDataSetChanged();
    }

    /**
     * Toggles the "Active" status of a schedule in Firebase.
     * Ensures only ONE schedule can be active at a time for a user.
     * @param targetSchedule The schedule object to toggle.
     */
    private void toggleActiveSchedule(@NonNull Schedule targetSchedule) {
        if (targetSchedule.isCurrentActive()) {
            // Simply turn it off if it's currently on
            databaseReference.child(targetSchedule.getScheduleId()).child("currentActive").setValue(false);
            Toast.makeText(requireContext(), "Schedule is no longer active", Toast.LENGTH_SHORT).show();
        } else {
            // Check if there is another schedule already pinned/active
            boolean isAnotherScheduleActive = false;
            for (Schedule s : fullScheduleList) {
                if (s.isCurrentActive()) {
                    isAnotherScheduleActive = true;
                    break;
                }
            }

            // Logic rule: prevent pinning if one is already pinned. User must unpin first.
            if (isAnotherScheduleActive) {
                Toast.makeText(requireContext(), "You already have an active schedule! Unpin it first.", Toast.LENGTH_LONG).show();
                return;
            }

            // Update specific field in Firebase for the chosen schedule
            databaseReference.child(targetSchedule.getScheduleId()).child("currentActive").setValue(true);
            Toast.makeText(requireContext(), targetSchedule.getTitle() + " is now your Active Schedule!", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Displays a confirmation dialog before deleting a schedule.
     * @param schedule The schedule to be deleted.
     */
    private void showDeleteDialog(Schedule schedule) {
        String alertMessage = "Are you sure you want to delete '" + schedule.getTitle() + "'?";

        // Critical UX: Warning the user if they are deleting their ONLY active schedule
        if (schedule.isCurrentActive()) {
            alertMessage += "\n\nWARNING: This is your currently active schedule! Deleting it will remove all your active alarms.";
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Schedule")
                .setMessage(alertMessage)
                .setPositiveButton("Delete", (dialog, which) -> {
                    // Firebase removal: this will trigger onDataChange automatically
                    databaseReference.child(schedule.getScheduleId()).removeValue();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onClick(View view) {
        if (view.getId() == R.id.fabAddSchedule) {
            showAddScheduleDialog();
        }
    }

    /**
     * Displays a custom dialog for creating a new schedule.
     */
    private void showAddScheduleDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        // Inflate custom XML layout for the dialog
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_schedule, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();

        EditText etTitle = dialogView.findViewById(R.id.etScheduleTitle);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);
        Button btnCreate = dialogView.findViewById(R.id.btnCreate);

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnCreate.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            if (title.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter a title", Toast.LENGTH_SHORT).show();
                return;
            }

            // .push() generates a unique, time-based ID in Firebase
            String newScheduleId = databaseReference.push().getKey();
            if (newScheduleId != null) {
                // Initialize new schedule as NOT active by default
                Schedule newSchedule = new Schedule(newScheduleId, currentUserId, title, false, new java.util.HashMap<>());
                databaseReference.child(newScheduleId).setValue(newSchedule).addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        dialog.dismiss();
                        // Redirect user to the editor for the newly created schedule
                        Intent intent = new Intent(requireActivity(), EditScheduleActivity.class);
                        intent.putExtra("SCHEDULE_ID", newScheduleId);
                        startActivity(intent);
                    }
                });
            }
        });

        dialog.show();
    }

    /**
     * Triggered automatically whenever data in the "Schedules" node changes in Firebase.
     * @param snapshot A snapshot of the data at the specified database location.
     */
    @Override
    public void onDataChange(@NonNull DataSnapshot snapshot) {
        fullScheduleList.clear();
        Schedule activeSchedule = null; // Used to identify the pinned schedule

        for (DataSnapshot itemSnapshot : snapshot.getChildren()) {
            Schedule schedule = itemSnapshot.getValue(Schedule.class);

            // Security/Privacy: only show schedules belonging to the logged-in UID
            if (schedule != null && currentUserId.equals(schedule.getUserId())) {
                if (schedule.isCurrentActive()) {
                    activeSchedule = schedule; // Temporarily hold the active one
                } else {
                    fullScheduleList.add(schedule);
                }
            }
        }

        // Pinning Logic: If an active schedule exists, insert it at index 0 (the top)
        if (activeSchedule != null) {
            fullScheduleList.add(0, activeSchedule);
        }

        // Refresh the UI with the latest list and maintain any search filter
        filterSchedules(etSearch.getText().toString());

        /*
         * Background Synchronization:
         * Every time data changes, we tell AlarmHelper to refresh the device's alarms
         * based on the currently active schedule.
         */
        if (getContext() != null && activeSchedule != null) {
            AlarmHelper.scheduleAlarmsForActiveSchedule(getContext(), activeSchedule);
        }
    }

    @Override
    public void onCancelled(@NonNull DatabaseError error) {
        // Handles cases where database access is denied (e.g., security rules)
    }
}