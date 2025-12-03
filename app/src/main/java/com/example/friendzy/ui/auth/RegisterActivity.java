package com.example.friendzy.ui.auth;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.friendzy.R;
import com.example.friendzy.auth.AuthRepository;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.UserRepository;
import com.example.friendzy.utils.LocaleHelper;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class RegisterActivity extends AppCompatActivity {
    
    private TextInputLayout tilFullName, tilUsername, tilEmail, tilPassword, tilConfirmPassword;
    private TextInputEditText etFullName, etUsername, etEmail, etPassword, etConfirmPassword;
    private MaterialButton btnRegister;
    private View progressBar;
    private TextView tvLoginLink;
    private AuthRepository authRepository;
    private UserRepository userRepository;
    private Handler handler;
    private Runnable timeoutRunnable;
    private boolean isNavigating = false;
    private boolean isLoading = false;
    private Task<AuthResult> currentRegisterTask;
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Apply saved theme before setContentView
        com.example.friendzy.utils.ThemeHelper.applySavedTheme(this);
        
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        
        authRepository = new AuthRepository();
        userRepository = new UserRepository();
        handler = new Handler(Looper.getMainLooper());
        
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
        tvLoginLink = findViewById(R.id.tvLoginLink);
        
        tvLoginLink.setOnClickListener(v -> {
            // Nếu đang loading, cancel task và chuyển sang login
            if (isLoading) {
                cancelRegistration();
            }
            navigateToLogin();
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
        isNavigating = false;
        isLoading = true;
        
        // Timeout fallback - đảm bảo không bị stuck quá 10 giây
        timeoutRunnable = () -> {
            if (!isNavigating && isLoading) {
                showLoading(false);
                isLoading = false;
                // Nếu đã đăng ký thành công nhưng chưa navigate, vẫn cho vào app
                if (authRepository.isUserLoggedIn()) {
                    Toast.makeText(this, getString(R.string.registration_creating_profile), Toast.LENGTH_SHORT).show();
                    navigateToMain();
                }
            }
        };
        handler.postDelayed(timeoutRunnable, 10000); // 10 seconds timeout
        
        currentRegisterTask = authRepository.registerWithEmail(email, password);
        currentRegisterTask
                .addOnCompleteListener(task -> {
                    if (!isLoading) {
                        // User đã cancel, không xử lý kết quả
                        return;
                    }
                    
                    if (task.isSuccessful()) {
                        // Create user document in Firestore
                        AuthResult result = task.getResult();
                        String userId = result.getUser().getUid();
                        User newUser = new User(userId, email, username, fullName);
                        userRepository.createUser(newUser)
                                .addOnCompleteListener(createTask -> {
                                    if (!isNavigating && isLoading) {
                                        showLoading(false);
                                        isLoading = false;
                                        isNavigating = true;
                                        if (createTask.isSuccessful()) {
                                            Toast.makeText(this, getString(R.string.registration_successful), Toast.LENGTH_SHORT).show();
                                            navigateToMain();
                                        } else {
                                            // Auth successful but Firestore failed - still allow login
                                            Exception exception = createTask.getException();
                                            if (exception != null) {
                                                String errorMsg = exception.getMessage();
                                                if (errorMsg != null && (errorMsg.contains("PERMISSION_DENIED") || errorMsg.contains("API has not been used"))) {
                                                    Toast.makeText(this, getString(R.string.registration_firestore_warning), Toast.LENGTH_LONG).show();
                                                } else {
                                                    Toast.makeText(this, getString(R.string.registration_profile_failed), Toast.LENGTH_LONG).show();
                                                }
                                            } else {
                                                Toast.makeText(this, getString(R.string.registration_profile_failed), Toast.LENGTH_LONG).show();
                                            }
                                            navigateToMain();
                                        }
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    // Ensure loading is hidden even if onComplete doesn't fire
                                    if (!isNavigating && isLoading) {
                                        showLoading(false);
                                        isLoading = false;
                                        isNavigating = true;
                                        Toast.makeText(this, "Registration successful but failed to create profile. You can still login.", Toast.LENGTH_LONG).show();
                                        navigateToMain();
                                    }
                                });
                    } else {
                        if (isLoading) {
                            showLoading(false);
                            isLoading = false;
                            String errorMessage = getErrorMessage(task.getException());
                            showError(errorMessage);
                        }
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
            return getString(R.string.error_email_already_registered);
        } else if (message.contains("weak-password")) {
            return getString(R.string.error_weak_password);
        }
        
        return getString(R.string.error_register_failed);
    }
    
    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
    
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!show);
        // Disable login link khi đang loading
        if (tvLoginLink != null) {
            tvLoginLink.setEnabled(!show);
            tvLoginLink.setAlpha(show ? 0.5f : 1.0f);
        }
    }
    
    private void cancelRegistration() {
        isLoading = false;
        showLoading(false);
        
        // Cancel timeout
        if (timeoutRunnable != null) {
            handler.removeCallbacks(timeoutRunnable);
        }
        
        // Note: Firebase Tasks không thể cancel trực tiếp, nhưng chúng ta đã check isLoading flag
        // Nếu user đã đăng ký thành công, sẽ tự động login khi vào LoginActivity
    }
    
    private void navigateToLogin() {
        Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
        startActivity(intent);
        finish();
    }
    
    private void navigateToMain() {
        Intent intent = new Intent(RegisterActivity.this, com.example.friendzy.MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up timeout khi activity bị destroy
        if (timeoutRunnable != null) {
            handler.removeCallbacks(timeoutRunnable);
        }
    }
}

