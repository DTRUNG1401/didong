package com.example.friendzy.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.friendzy.R;
import com.example.friendzy.auth.AuthRepository;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.UserRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class RegisterActivity extends AppCompatActivity {
    
    private TextInputLayout tilFullName, tilUsername, tilEmail, tilPassword, tilConfirmPassword;
    private TextInputEditText etFullName, etUsername, etEmail, etPassword, etConfirmPassword;
    private MaterialButton btnRegister;
    private View progressBar;
    private AuthRepository authRepository;
    private UserRepository userRepository;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        
        authRepository = new AuthRepository();
        userRepository = new UserRepository();
        
        initViews();
        setupClickListeners();
    }
    
    private void initViews() {
        tilFullName = findViewById(R.id.tilFullName);
        tilUsername = findViewById(R.id.tilUsername);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        
        etFullName = findViewById(R.id.etFullName);
        etUsername = findViewById(R.id.etUsername);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        
        btnRegister = findViewById(R.id.btnRegister);
        progressBar = findViewById(R.id.progressBar);
        
        findViewById(R.id.tvLoginLink).setOnClickListener(v -> {
            Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }
    
    private void setupClickListeners() {
        btnRegister.setOnClickListener(v -> handleRegister());
    }
    
    private void handleRegister() {
        String fullName = etFullName.getText().toString().trim();
        String username = etUsername.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();
        
        if (!validateInput(fullName, username, email, password, confirmPassword)) {
            return;
        }
        
        showLoading(true);
        
        authRepository.registerWithEmail(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Create user document in Firestore
                        String userId = task.getResult().getUser().getUid();
                        User newUser = new User(userId, email, username, fullName);
                        userRepository.createUser(newUser)
                                .addOnCompleteListener(createTask -> {
                                    showLoading(false);
                                    if (createTask.isSuccessful()) {
                                        Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show();
                                        navigateToMain();
                                    } else {
                                        Toast.makeText(this, "Registration successful but failed to create profile", Toast.LENGTH_SHORT).show();
                                        navigateToMain();
                                    }
                                });
                    } else {
                        showLoading(false);
                        String errorMessage = getErrorMessage(task.getException());
                        showError(errorMessage);
                    }
                });
    }
    
    private boolean validateInput(String fullName, String username, String email, 
                                 String password, String confirmPassword) {
        boolean isValid = true;
        
        // Validate full name
        if (TextUtils.isEmpty(fullName)) {
            tilFullName.setError(getString(R.string.error_full_name_required));
            isValid = false;
        } else {
            tilFullName.setError(null);
        }
        
        // Validate username
        if (TextUtils.isEmpty(username)) {
            tilUsername.setError(getString(R.string.error_username_required));
            isValid = false;
        } else {
            tilUsername.setError(null);
        }
        
        // Validate email
        if (TextUtils.isEmpty(email)) {
            tilEmail.setError(getString(R.string.error_email_required));
            isValid = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.error_email_invalid));
            isValid = false;
        } else {
            tilEmail.setError(null);
        }
        
        // Validate password
        if (TextUtils.isEmpty(password)) {
            tilPassword.setError(getString(R.string.error_password_required));
            isValid = false;
        } else if (password.length() < 6) {
            tilPassword.setError(getString(R.string.error_password_short));
            isValid = false;
        } else {
            tilPassword.setError(null);
        }
        
        // Validate confirm password
        if (TextUtils.isEmpty(confirmPassword)) {
            tilConfirmPassword.setError(getString(R.string.error_password_required));
            isValid = false;
        } else if (!password.equals(confirmPassword)) {
            tilConfirmPassword.setError(getString(R.string.error_password_mismatch));
            isValid = false;
        } else {
            tilConfirmPassword.setError(null);
        }
        
        return isValid;
    }
    
    private String getErrorMessage(Exception exception) {
        if (exception == null) {
            return getString(R.string.error_unknown);
        }
        
        String message = exception.getMessage();
        if (message == null) {
            return getString(R.string.error_unknown);
        }
        
        // Handle specific Firebase Auth errors
        if (message.contains("network")) {
            return getString(R.string.error_network);
        } else if (message.contains("invalid-email")) {
            return getString(R.string.error_email_invalid);
        } else if (message.contains("email-already-in-use")) {
            return "This email is already registered. Please login instead.";
        } else if (message.contains("weak-password")) {
            return "Password is too weak. Please use a stronger password.";
        }
        
        return getString(R.string.error_register_failed);
    }
    
    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
    
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!show);
    }
    
    private void navigateToMain() {
        Intent intent = new Intent(RegisterActivity.this, com.example.friendzy.MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}

