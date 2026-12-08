package com.example.opening;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;

/**
 * loginActivity: Handles user authentication via Firebase.
 * This class allows users to sign in, navigate to sign up, and manage persistent login sessions.
 */
public class loginActivity extends AppCompatActivity implements View.OnClickListener {

    // UI Components for input and interaction
    TextInputEditText editEmail, editPassword;
    Button btnSignIn, btnSignUp;
    CheckBox cbRemember;

    // Firebase Authentication instance to communicate with the cloud
    FirebaseAuth firebaseAuth = FirebaseAuth.getInstance();

    // SharedPreferences for local data storage (session management)
    SharedPreferences sp;

    /**
     * Initializes the activity, binds UI components, and sets up listeners.
     * @param savedInstanceState If the activity is being re-initialized, this contains the data it most recently supplied.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        // Standard system bar insets handling for modern Android UI
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Mapping Java objects to XML layout IDs
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        btnSignIn = findViewById(R.id.btnSignIn);
        btnSignUp = findViewById(R.id.btnGoSignUp);
        cbRemember = findViewById(R.id.cbRemember);

        // Setting the OnClickListener to this class because it implements View.OnClickListener
        cbRemember.setOnClickListener(this);
        btnSignUp.setOnClickListener(this);
        btnSignIn.setOnClickListener(this);

        // Initializing SharedPreferences file named "MyPrefs"
        sp = getSharedPreferences("MyPrefs", MODE_PRIVATE);
    }

    /**
     * Dispatches click events to specific logic based on the View's ID.
     * @param v The view that was clicked.
     */
    @Override
    public void onClick(View v) {
        // Case: User toggles the "Remember Me" checkbox
        if (v == cbRemember) {
            SharedPreferences.Editor editor = sp.edit();
            // Store the boolean state of the checkbox under the key "stay"
            editor.putBoolean("stay", cbRemember.isChecked());
            editor.apply(); // apply() is asynchronous and preferred over commit()
        }
        // Case: User wants to go to the Registration screen
        else if (v == btnSignUp) {
            Intent intent = new Intent(loginActivity.this, SignUpActivity.class);
            startActivity(intent);
            finish(); // Closes Login so the user doesn't go back here via back button
        }
        // Case: User attempts to sign in
        else if (v == btnSignIn) {
            String email, password;
            email = String.valueOf(editEmail.getText());
            password = String.valueOf(editPassword.getText());

            // TextUtils.isEmpty checks both for null and length == 0
            if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
                Toast.makeText(loginActivity.this, "please enter your email and password", Toast.LENGTH_SHORT).show();
                return; // Stop execution if inputs are empty
            }

            /*
             * Firebase Asynchronous Sign-In:
             * This sends a request to the server. Since it takes time, we attach a Listener
             * to be notified when the operation finishes (success or failure).
             */
            firebaseAuth.signInWithEmailAndPassword(email, password).addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                @Override
                public void onComplete(@NonNull Task<AuthResult> task) {
                    if (task.isSuccessful()) {
                        Toast.makeText(loginActivity.this, "Logged in successfully", Toast.LENGTH_SHORT).show();

                        // Save the email locally to greet the user later in MainActivity
                        SharedPreferences.Editor editor = sp.edit();
                        editor.putString("username", email);
                        editor.apply();

                        // Navigate to the dashboard
                        Intent intent = new Intent(loginActivity.this, MainActivity.class);
                        startActivity(intent);
                        finish();
                    } else {
                        // Logic failure: incorrect credentials or network issues
                        Toast.makeText(loginActivity.this, "authentication failed", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }
    }
}