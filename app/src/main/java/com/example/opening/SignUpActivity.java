package com.example.opening;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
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
 * SignUpActivity: Manages the creation of new user accounts.
 * This class facilitates interaction with Firebase Authentication to register users
 * and handles basic client-side validation of credentials.
 */
public class SignUpActivity extends AppCompatActivity implements View.OnClickListener {

    // Member variables for UI components
    TextInputEditText editEmail, editPassword;
    Button btnSignIn, btnSignUp;

    // The primary entry point for the Firebase Authentication SDK
    FirebaseAuth firebaseAuth = FirebaseAuth.getInstance();

    /**
     * Called when the activity is first created. Sets up the UI and initializes listeners.
     * @param savedInstanceState Bundle containing the activity's previously saved state.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Modern Android UI setup to enable transparent system bars
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sign_up);

        // Applying system bar insets to ensure the layout remains within viewable boundaries
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Binding UI elements from XML to Java objects
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        btnSignIn = findViewById(R.id.btnGoSignIn);
        btnSignUp = findViewById(R.id.btnSignUp);

        // Assigning the centralized click listener to the buttons
        btnSignIn.setOnClickListener(this);
        btnSignUp.setOnClickListener(this);
    }

    /**
     * Handles view clicks globally for the activity.
     * @param v The view that was clicked.
     */
    @Override
    public void onClick(View v) {
        // Option 1: User already has an account, navigate back to Login
        if (v == btnSignIn) {
            Intent intent = new Intent(SignUpActivity.this, loginActivity.class);
            startActivity(intent);
            finish(); // Finish current activity to clear it from the navigation stack
        }
        // Option 2: User triggers the registration process
        else if (v == btnSignUp) {
            String email, password;
            // Converting Editable text to String for processing
            email = String.valueOf(editEmail.getText());
            password = String.valueOf(editPassword.getText());

            // Simple validation: Ensure fields are not empty before contacting the server
            // TextUtils.isEmpty is safer than checking length because it handles nulls
            if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
                Toast.makeText(SignUpActivity.this, "please enter your email and password", Toast.LENGTH_SHORT).show();
                return; // Stop execution to save network resources
            }

            /*
             * Firebase Asynchronous User Creation:
             * Sends registration request to Firebase servers.
             * Since this is a network operation, it returns a 'Task' that completes in the future.
             */
            firebaseAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                        /**
                         * Callback executed when the registration task finishes.
                         * @param task The result of the Firebase operation.
                         */
                        @Override
                        public void onComplete(@NonNull Task<AuthResult> task) {
                            if (task.isSuccessful()) {
                                // Registration success: notify user and redirect to Login
                                Toast.makeText(SignUpActivity.this, "account created successfully", Toast.LENGTH_SHORT).show();
                                Intent intent = new Intent(SignUpActivity.this, loginActivity.class);
                                startActivity(intent);
                                finish();
                            }
                            else {
                                // Registration failure: extract error details for debugging and user feedback
                                Exception e = task.getException();
                                if (e != null) {
                                    // Log.e records errors in Logcat for the developer
                                    Log.e("FirebaseAuth", "SignUp failed", e);
                                    Toast.makeText(SignUpActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                } else {
                                    Log.e("FirebaseAuth", "SignUp failed: unknown error");
                                }
                            }
                        }
                    });
        }
    }
}