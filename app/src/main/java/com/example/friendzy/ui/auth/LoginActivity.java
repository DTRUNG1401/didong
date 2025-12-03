package com.example.friendzy.ui.auth;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.example.friendzy.R;
import com.example.friendzy.auth.AuthRepository;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.UserRepository;
import com.example.friendzy.utils.FcmTokenManager;
import com.example.friendzy.utils.LocaleHelper;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {
    
    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLogin, btnGoogleSignIn;
    private View progressBar;
    private AuthRepository authRepository;
    private UserRepository userRepository;
    private GoogleSignInClient googleSignInClient;
    private Handler handler;
    private Runnable timeoutRunnable;
    private GoogleSignInAccount currentGoogleAccount; // Lưu Google account để lấy avatar
    private static final int RC_SIGN_IN = 9001;
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Apply saved theme before setContentView
        com.example.friendzy.utils.ThemeHelper.applySavedTheme(this);
        
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        
        // Check if user is already logged in
        authRepository = new AuthRepository();
        userRepository = new UserRepository();
        handler = new Handler(Looper.getMainLooper());
        if (authRepository.isUserLoggedIn()) {
            navigateToMain();
            return;
        }
        
        initViews();
        setupGoogleSignIn();
        setupClickListeners();
    }
    
    private void setupGoogleSignIn() {
        // Configure Google Sign-In with Web Client ID from Firebase
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken("553331203872-jhmm27flb81hgunpbj866265oibp5t4s.apps.googleusercontent.com")
                .requestEmail()
                .requestProfile() // Request profile để lấy avatar
                .build();
        
        googleSignInClient = GoogleSignIn.getClient(this, gso);
    }
    
    private void initViews() {
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        progressBar = findViewById(R.id.progressBar);
        
        findViewById(R.id.tvRegisterLink).setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }
    
    private void setupClickListeners() {
        btnLogin.setOnClickListener(v -> handleLogin());
        btnGoogleSignIn.setOnClickListener(v -> handleGoogleSignIn());
    }
    
    private void handleLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        
        if (!validateInput(email, password)) {
            return;
        }
        
        showLoading(true);
        
        authRepository.loginWithEmail(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Đăng nhập thành công → vào trang chủ ngay
                        showLoading(false);
                        Toast.makeText(this, getString(R.string.login_successful), Toast.LENGTH_SHORT).show();
                        navigateToMain();
                        
                        // Kiểm tra và tạo user document trong background (không block)
                        checkAndCreateUserProfileInBackground();
                    } else {
                        showLoading(false);
                        String errorMessage = getErrorMessage(task.getException());
                        showError(errorMessage);
                    }
                });
    }
    
    private void handleGoogleSignIn() {
        // Sign out khỏi Google trước để luôn hiển thị màn hình chọn tài khoản
        googleSignInClient.signOut().addOnCompleteListener(this, task -> {
            // Sau khi sign out, mở màn hình chọn tài khoản Google
            Intent signInIntent = googleSignInClient.getSignInIntent();
            startActivityForResult(signInIntent, RC_SIGN_IN);
        });
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                if (account != null && account.getIdToken() != null) {
                    currentGoogleAccount = account; // Lưu account để lấy avatar sau
                    
                    // Debug logging
                    android.util.Log.d("LoginActivity", "Google Sign-In successful");
                    android.util.Log.d("LoginActivity", "Email: " + account.getEmail());
                    android.util.Log.d("LoginActivity", "Display Name: " + account.getDisplayName());
                    android.util.Log.d("LoginActivity", "Photo URL: " + (account.getPhotoUrl() != null ? account.getPhotoUrl().toString() : "null"));
                    
                    firebaseAuthWithGoogle(account.getIdToken());
                }
            } catch (ApiException e) {
                android.util.Log.e("LoginActivity", "Google Sign-In failed: " + e.getStatusCode());
                showError(getString(R.string.error_google_sign_in_failed, e.getMessage()));
            }
        }
    }
    
    private void firebaseAuthWithGoogle(String idToken) {
        showLoading(true);
        authRepository.signInWithGoogle(idToken)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Đăng nhập thành công → vào trang chủ ngay
                        showLoading(false);
                        Toast.makeText(this, getString(R.string.login_successful), Toast.LENGTH_SHORT).show();
                        navigateToMain();
                        
                        // Kiểm tra và tạo user document trong background (không block)
                        checkAndCreateUserProfileInBackground();
                    } else {
                        showLoading(false);
                        showError(getString(R.string.error_google_auth_failed));
                    }
                });
    }
    
    /**
     * Kiểm tra user document có tồn tại trong Firestore không (trong background)
     * Nếu chưa có, tạo user document mới
     * Nếu fail hoặc timeout → sign out và quay lại login
     */
    private void checkAndCreateUserProfileInBackground() {
        if (authRepository.getCurrentUser() == null) {
            return;
        }
        
        String userId = authRepository.getCurrentUser().getUid();
        String email = authRepository.getCurrentUser().getEmail();
        String displayName = authRepository.getCurrentUser().getDisplayName();
        
        // Timeout 10 giây - nếu không phản hồi thì sign out và quay lại login
        timeoutRunnable = () -> {
            // Timeout - Firestore không phản hồi
            authRepository.signOut();
            runOnUiThread(() -> {
                showError(getString(R.string.error_connection_timeout));
            });
        };
        handler.postDelayed(timeoutRunnable, 10000); // 10 seconds timeout
        
        // Kiểm tra user document có tồn tại không
        userRepository.getUser(userId)
                .addOnCompleteListener(task -> {
                    // Cancel timeout
                    if (timeoutRunnable != null) {
                        handler.removeCallbacks(timeoutRunnable);
                    }
                    
                    if (task.isSuccessful() && task.getResult() != null) {
                        // User document đã tồn tại
                        User existingUser = task.getResult();
                        
                        android.util.Log.d("LoginActivity", "User exists. Current avatar: " + existingUser.getAvatarUrl());
                        android.util.Log.d("LoginActivity", "currentGoogleAccount: " + (currentGoogleAccount != null ? "not null" : "null"));
                        
                        // Nếu user chưa có avatar và đăng nhập bằng Google, cập nhật avatar
                        if ((existingUser.getAvatarUrl() == null || existingUser.getAvatarUrl().isEmpty()) 
                                && currentGoogleAccount != null) {
                            android.util.Log.d("LoginActivity", "Updating avatar for existing user");
                            updateUserAvatarInBackground(userId);
                        } else {
                            android.util.Log.d("LoginActivity", "Not updating avatar. Has avatar: " + 
                                (existingUser.getAvatarUrl() != null && !existingUser.getAvatarUrl().isEmpty()) + 
                                ", Has Google account: " + (currentGoogleAccount != null));
                            // Clear currentGoogleAccount nếu không dùng
                            currentGoogleAccount = null;
                        }
                    } else {
                        // User document chưa tồn tại, tạo mới
                        android.util.Log.d("LoginActivity", "User does not exist. Creating new profile");
                        createUserProfileInBackground(userId, email, displayName);
                    }
                })
                .addOnFailureListener(e -> {
                    // Cancel timeout
                    if (timeoutRunnable != null) {
                        handler.removeCallbacks(timeoutRunnable);
                    }
                    
                    // Firestore fail → sign out và quay lại login
                    authRepository.signOut();
                    runOnUiThread(() -> {
                        String errorMsg = e.getMessage();
                        if (errorMsg != null && (errorMsg.contains("PERMISSION_DENIED") || errorMsg.contains("API has not been used"))) {
                            showError(getString(R.string.error_firestore_not_enabled));
                        } else {
                            showError(getString(R.string.error_load_profile_failed_detail));
                        }
                    });
                });
    }
    
    /**
     * Cập nhật avatar cho user đã tồn tại (trong background)
     */
    private void updateUserAvatarInBackground(String userId) {
        // Lấy avatar từ currentGoogleAccount
        String avatarUrl = null;
        if (currentGoogleAccount != null && currentGoogleAccount.getPhotoUrl() != null) {
            avatarUrl = currentGoogleAccount.getPhotoUrl().toString();
            // Thêm size parameter để lấy ảnh chất lượng cao hơn
            if (avatarUrl.contains("s96-c")) {
                avatarUrl = avatarUrl.replace("s96-c", "s400-c");
            }
        }
        
        if (avatarUrl != null) {
            android.util.Log.d("LoginActivity", "Updating avatar URL: " + avatarUrl);
            String finalAvatarUrl = avatarUrl;
            
            // Cập nhật avatar trong Firestore
            userRepository.updateUserAvatar(userId, finalAvatarUrl)
                    .addOnCompleteListener(updateTask -> {
                        if (updateTask.isSuccessful()) {
                            android.util.Log.d("LoginActivity", "Avatar updated successfully");
                            currentGoogleAccount = null; // Clear sau khi dùng xong
                        } else {
                            android.util.Log.e("LoginActivity", "Failed to update avatar");
                        }
                    });
        } else {
            android.util.Log.d("LoginActivity", "No avatar URL to update");
            currentGoogleAccount = null;
        }
    }
    
    /**
     * Tạo user document mới trong Firestore (trong background)
     */
    private void createUserProfileInBackground(String userId, String email, String displayName) {
        // Tạo username từ email (lấy phần trước @)
        String username = email != null && email.contains("@") 
                ? email.substring(0, email.indexOf("@")) 
                : "user_" + userId.substring(0, 8);
        
        // Nếu displayName null, dùng username
        if (displayName == null || displayName.isEmpty()) {
            displayName = username;
        }
        
        User newUser = new User(userId, email != null ? email : "", username, displayName);
        
        // Ưu tiên lấy avatar từ currentGoogleAccount (đã lưu trước khi sign out)
        String avatarUrl = null;
        if (currentGoogleAccount != null && currentGoogleAccount.getPhotoUrl() != null) {
            avatarUrl = currentGoogleAccount.getPhotoUrl().toString();
        } 
        // Fallback: Lấy từ Firebase Auth
        else if (authRepository.getCurrentUser() != null && authRepository.getCurrentUser().getPhotoUrl() != null) {
            avatarUrl = authRepository.getCurrentUser().getPhotoUrl().toString();
        }
        
        // Nếu có avatar, thêm size parameter để lấy ảnh chất lượng cao hơn
        if (avatarUrl != null) {
            if (avatarUrl.contains("s96-c")) {
                avatarUrl = avatarUrl.replace("s96-c", "s400-c");
            }
            newUser.setAvatarUrl(avatarUrl);
            android.util.Log.d("LoginActivity", "Avatar URL set: " + avatarUrl);
        } else {
            android.util.Log.d("LoginActivity", "No avatar URL found");
        }
        
        // Debug: Check avatar before saving
        android.util.Log.d("LoginActivity", "Before createUser - avatarUrl in User object: " + newUser.getAvatarUrl());
        
        userRepository.createUser(newUser)
                .addOnCompleteListener(createTask -> {
                    if (createTask.isSuccessful()) {
                        // Profile created successfully - OK
                        android.util.Log.d("LoginActivity", "User profile created successfully");
                        currentGoogleAccount = null; // Clear sau khi dùng xong
                    } else {
                        // Profile creation failed → sign out và quay lại login
                        android.util.Log.e("LoginActivity", "Failed to create user profile");
                        authRepository.signOut();
                        runOnUiThread(() -> {
                            showError(getString(R.string.error_create_profile_failed));
                        });
                    }
                })
                .addOnFailureListener(e -> {
                    // Profile creation failed → sign out và quay lại login
                    android.util.Log.e("LoginActivity", "Error creating user profile: " + e.getMessage());
                    authRepository.signOut();
                    runOnUiThread(() -> {
                        showError("Failed to create profile. Please try again.");
                    });
                });
    }
    
    private boolean validateInput(String email, String password) {
        boolean isValid = true;
        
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
        } else if (message.contains("user-not-found") || message.contains("wrong-password")) {
            return getString(R.string.error_login_failed);
        }
        
        return getString(R.string.error_login_failed);
    }
    
    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
    
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!show);
        btnGoogleSignIn.setEnabled(!show);
    }
    
    private void navigateToMain() {
        // Refresh FCM token after login
        FcmTokenManager.refreshFcmToken();
        
        Intent intent = new Intent(LoginActivity.this, com.example.friendzy.MainActivity.class);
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

