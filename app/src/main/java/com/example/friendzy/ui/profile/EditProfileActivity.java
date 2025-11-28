package com.example.friendzy.ui.profile;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.example.friendzy.R;
import com.example.friendzy.auth.AuthRepository;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.UserRepository;
import com.example.friendzy.utils.ImageUtils;
import com.example.friendzy.utils.LocaleHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.squareup.picasso.Picasso;
import java.io.File;

public class EditProfileActivity extends AppCompatActivity {
    
    private static final int REQUEST_CODE_PICK_IMAGE = 100;
    
    private MaterialToolbar toolbar;
    private ShapeableImageView ivAvatar;
    private MaterialButton btnChangeAvatar;
    private TextInputLayout tilUsername;
    private TextInputLayout tilDisplayName;
    private TextInputLayout tilBio;
    private TextInputEditText etUsername;
    private TextInputEditText etDisplayName;
    private TextInputEditText etBio;
    private MaterialButton btnSave;
    private ProgressBar progressBar;
    
    private UserRepository userRepository;
    private AuthRepository authRepository;
    private User currentUser;
    private Uri selectedImageUri;
    private String currentUserId;
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);
        
        userRepository = new UserRepository();
        authRepository = new AuthRepository();
        
        if (authRepository.getCurrentUser() != null) {
            currentUserId = authRepository.getCurrentUser().getUid();
        } else {
            Toast.makeText(this, getString(R.string.user_not_logged_in), Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        initViews();
        setupToolbar();
        loadUserProfile();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        ivAvatar = findViewById(R.id.ivAvatar);
        btnChangeAvatar = findViewById(R.id.btnChangeAvatar);
        tilUsername = findViewById(R.id.tilUsername);
        tilDisplayName = findViewById(R.id.tilDisplayName);
        tilBio = findViewById(R.id.tilBio);
        etUsername = findViewById(R.id.etUsername);
        etDisplayName = findViewById(R.id.etDisplayName);
        etBio = findViewById(R.id.etBio);
        btnSave = findViewById(R.id.btnSave);
        progressBar = findViewById(R.id.progressBar);
        
        btnChangeAvatar.setOnClickListener(v -> pickImage());
        btnSave.setOnClickListener(v -> saveProfile());
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    private void loadUserProfile() {
        showLoading(true);
        
        userRepository.getCurrentUser()
                .addOnCompleteListener(task -> {
                    showLoading(false);
                    if (task.isSuccessful() && task.getResult() != null) {
                        currentUser = task.getResult();
                        displayUserProfile(currentUser);
                    } else {
                        Toast.makeText(this, getString(R.string.error_load_profile_failed), Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }
    
    private void displayUserProfile(User user) {
        etUsername.setText(user.getUsername());
        etDisplayName.setText(user.getDisplayName());
        etBio.setText(user.getBio());
        
        // Load avatar
        if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
            Picasso.get()
                    .load(user.getAvatarUrl())
                    .placeholder(R.drawable.ic_launcher_foreground)
                    .error(R.drawable.ic_launcher_foreground)
                    .into(ivAvatar);
        } else {
            ivAvatar.setImageResource(R.drawable.ic_launcher_foreground);
        }
    }
    
    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, REQUEST_CODE_PICK_IMAGE);
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_PICK_IMAGE && resultCode == RESULT_OK && data != null) {
            selectedImageUri = data.getData();
            if (selectedImageUri != null) {
                // Display selected image
                Picasso.get()
                        .load(selectedImageUri)
                        .placeholder(R.drawable.ic_launcher_foreground)
                        .error(R.drawable.ic_launcher_foreground)
                        .into(ivAvatar);
            }
        }
    }
    
    private void saveProfile() {
        String username = etUsername.getText().toString().trim();
        String displayName = etDisplayName.getText().toString().trim();
        String bio = etBio.getText().toString().trim();
        
        if (!validateInput(username, displayName)) {
            return;
        }
        
        showLoading(true);
        
        // First, upload avatar if changed
        if (selectedImageUri != null) {
            uploadAvatarAndSaveProfile(username, displayName, bio);
        } else {
            // Just update profile without avatar
            updateProfile(username, displayName, bio);
        }
    }
    
    private void uploadAvatarAndSaveProfile(String username, String displayName, String bio) {
        // For now, upload directly from URI
        // TODO: Add image compression before upload
        uploadAvatar(selectedImageUri, username, displayName, bio);
    }
    
    private void uploadAvatar(Uri imageUri, String username, String displayName, String bio) {
        userRepository.uploadAvatar(currentUserId, imageUri)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Avatar uploaded, now update profile
                        updateProfile(username, displayName, bio);
                    } else {
                        showLoading(false);
                        Exception exception = task.getException();
                        String errorMessage = "Failed to upload avatar";
                        if (exception != null && exception.getMessage() != null) {
                            String message = exception.getMessage();
                            if (message.contains("404") || message.contains("Not Found")) {
                                errorMessage = "Firebase Storage not configured. Please enable Storage in Firebase Console.";
                            } else if (message.contains("PERMISSION_DENIED")) {
                                errorMessage = "Storage permission denied. Please check Storage rules.";
                            } else if (message.contains("network")) {
                                errorMessage = "Network error. Please check your connection.";
                            } else {
                                errorMessage = "Upload failed: " + message;
                            }
                        }
                        Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    String errorMessage = "Failed to upload avatar";
                    if (e.getMessage() != null) {
                        String message = e.getMessage();
                        if (message.contains("404") || message.contains("Not Found")) {
                            errorMessage = "Firebase Storage not configured. Please enable Storage in Firebase Console.";
                        } else if (message.contains("PERMISSION_DENIED")) {
                            errorMessage = "Storage permission denied. Please check Storage rules.";
                        } else if (message.contains("network")) {
                            errorMessage = "Network error. Please check your connection.";
                        } else {
                            errorMessage = "Upload failed: " + message;
                        }
                    }
                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
                });
    }
    
    private void updateProfile(String username, String displayName, String bio) {
        // Check if username changed and if it's available
        if (!username.equals(currentUser.getUsername())) {
            checkUsernameAndUpdate(username, displayName, bio);
        } else {
            // Username unchanged, just update
            userRepository.updateProfile(currentUserId, username, displayName, bio)
                    .addOnCompleteListener(task -> {
                        showLoading(false);
                        if (task.isSuccessful()) {
                            Toast.makeText(this, getString(R.string.profile_updated_successfully), Toast.LENGTH_SHORT).show();
                            setResult(RESULT_OK);
                            finish();
                        } else {
                            Toast.makeText(this, getString(R.string.error_update_profile_failed), Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }
    
    private void checkUsernameAndUpdate(String username, String displayName, String bio) {
        userRepository.isUsernameAvailable(username, currentUserId)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult()) {
                        // Username is available, update profile
                        userRepository.updateProfile(currentUserId, username, displayName, bio)
                                .addOnCompleteListener(updateTask -> {
                                    showLoading(false);
                                    if (updateTask.isSuccessful()) {
                                        Toast.makeText(this, getString(R.string.profile_updated_successfully), Toast.LENGTH_SHORT).show();
                                        setResult(RESULT_OK);
                                        finish();
                                    } else {
                                        Toast.makeText(this, getString(R.string.error_update_profile_failed), Toast.LENGTH_SHORT).show();
                                    }
                                });
                    } else {
                        showLoading(false);
                        tilUsername.setError("Username already taken");
                        Toast.makeText(this, getString(R.string.error_username_taken), Toast.LENGTH_SHORT).show();
                    }
                });
    }
    
    private boolean validateInput(String username, String displayName) {
        boolean isValid = true;
        
        if (TextUtils.isEmpty(username)) {
            tilUsername.setError(getString(R.string.error_username_required));
            isValid = false;
        } else if (username.length() < 3) {
            tilUsername.setError("Username must be at least 3 characters");
            isValid = false;
        } else {
            tilUsername.setError(null);
        }
        
        if (TextUtils.isEmpty(displayName)) {
            tilDisplayName.setError("Display name is required");
            isValid = false;
        } else {
            tilDisplayName.setError(null);
        }
        
        return isValid;
    }
    
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!show);
        btnChangeAvatar.setEnabled(!show);
    }
}

