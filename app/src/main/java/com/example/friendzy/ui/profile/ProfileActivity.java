package com.example.friendzy.ui.profile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.auth.AuthRepository;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.UserRepository;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.squareup.picasso.Picasso;

public class ProfileActivity extends AppCompatActivity {
    
    private static final String EXTRA_USER_ID = "user_id";
    private static final int REQUEST_CODE_EDIT_PROFILE = 100;
    
    private MaterialToolbar toolbar;
    private ShapeableImageView ivAvatar;
    private TextView tvUsername;
    private TextView tvDisplayName;
    private TextView tvBio;
    private TextView tvPostsCount;
    private TextView tvFollowersCount;
    private TextView tvFollowingCount;
    private MaterialButton btnEditProfile;
    private RecyclerView rvPosts;
    private TextView tvEmptyState;
    private ProgressBar progressBar;
    
    private UserRepository userRepository;
    private AuthRepository authRepository;
    private String currentUserId;
    private String viewingUserId; // User ID của profile đang xem
    private boolean isOwnProfile;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        
        userRepository = new UserRepository();
        authRepository = new AuthRepository();
        
        // Lấy user ID từ intent (nếu có) - nếu không có thì xem profile của chính mình
        viewingUserId = getIntent().getStringExtra(EXTRA_USER_ID);
        if (viewingUserId == null) {
            // Xem profile của chính mình
            if (authRepository.getCurrentUser() != null) {
                viewingUserId = authRepository.getCurrentUser().getUid();
            }
        }
        
        if (authRepository.getCurrentUser() != null) {
            currentUserId = authRepository.getCurrentUser().getUid();
            isOwnProfile = currentUserId.equals(viewingUserId);
        }
        
        initViews();
        setupToolbar();
        loadUserProfile();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        ivAvatar = findViewById(R.id.ivAvatar);
        tvUsername = findViewById(R.id.tvUsername);
        tvDisplayName = findViewById(R.id.tvDisplayName);
        tvBio = findViewById(R.id.tvBio);
        tvPostsCount = findViewById(R.id.tvPostsCount);
        tvFollowersCount = findViewById(R.id.tvFollowersCount);
        tvFollowingCount = findViewById(R.id.tvFollowingCount);
        btnEditProfile = findViewById(R.id.btnEditProfile);
        rvPosts = findViewById(R.id.rvPosts);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        progressBar = findViewById(R.id.progressBar);
        
        // Setup RecyclerView
        rvPosts.setLayoutManager(new GridLayoutManager(this, 3));
        rvPosts.setHasFixedSize(true);
        // TODO: Set adapter when PostAdapter is implemented
        // For now, hide RecyclerView until posts are implemented
        rvPosts.setVisibility(View.GONE);
        
        // Setup button click listener
        btnEditProfile.setOnClickListener(v -> {
            if (isOwnProfile) {
                openEditProfile();
            } else {
                // TODO: Implement follow/unfollow
                Toast.makeText(this, "Follow feature coming soon", Toast.LENGTH_SHORT).show();
            }
        });
        
        // Avatar click listener - chỉ cho phép edit nếu là profile của chính mình
        if (isOwnProfile) {
            ivAvatar.setOnClickListener(v -> openEditProfile());
        }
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
        if (viewingUserId == null) {
            Toast.makeText(this, "User ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        showLoading(true);
        
        userRepository.getUser(viewingUserId)
                .addOnCompleteListener(task -> {
                    showLoading(false);
                    if (task.isSuccessful() && task.getResult() != null) {
                        User user = task.getResult();
                        displayUserProfile(user);
                        loadUserCounts();
                    } else {
                        String errorMessage = "Failed to load profile";
                        if (task.getException() != null) {
                            Exception exception = task.getException();
                            String message = exception.getMessage();
                            if (message != null) {
                                if (message.contains("PERMISSION_DENIED") || message.contains("API has not been used")) {
                                    errorMessage = "Firestore API is not enabled. Please enable it in Firebase Console.";
                                } else if (message.contains("network")) {
                                    errorMessage = "Network error. Please check your connection.";
                                } else {
                                    errorMessage = "Error: " + message;
                                }
                            }
                        }
                        Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
                        // Don't finish, let user see the error and go back manually
                    }
                });
    }
    
    private void displayUserProfile(User user) {
        // Set username
        tvUsername.setText("@" + user.getUsername());
        
        // Set display name
        tvDisplayName.setText(user.getDisplayName());
        
        // Set bio
        if (user.getBio() != null && !user.getBio().isEmpty()) {
            tvBio.setText(user.getBio());
            tvBio.setVisibility(View.VISIBLE);
        } else {
            tvBio.setVisibility(View.GONE);
        }
        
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
        
        // Update button text
        if (isOwnProfile) {
            btnEditProfile.setText(getString(R.string.edit_profile));
        } else {
            // TODO: Check if following and set button text accordingly
            btnEditProfile.setText(getString(R.string.follow));
        }
        
        // Update toolbar title
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(user.getUsername());
        }
    }
    
    private void loadUserCounts() {
        // Load counts from user document (they should be updated)
        userRepository.getUser(viewingUserId)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        User user = task.getResult();
                        tvPostsCount.setText(String.valueOf(user.getPostCount()));
                        tvFollowersCount.setText(String.valueOf(user.getFollowerCount()));
                        tvFollowingCount.setText(String.valueOf(user.getFollowingCount()));
                    }
                });
        
        // Also update counts in background
        userRepository.updateUserCounts(viewingUserId);
    }
    
    private void openEditProfile() {
        Intent intent = new Intent(this, EditProfileActivity.class);
        startActivityForResult(intent, REQUEST_CODE_EDIT_PROFILE);
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_EDIT_PROFILE && resultCode == RESULT_OK) {
            // Reload profile after editing
            loadUserProfile();
        }
    }
    
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            ivAvatar.setVisibility(View.GONE);
            tvUsername.setVisibility(View.GONE);
            tvDisplayName.setVisibility(View.GONE);
            tvBio.setVisibility(View.GONE);
            btnEditProfile.setVisibility(View.GONE);
        } else {
            ivAvatar.setVisibility(View.VISIBLE);
            tvUsername.setVisibility(View.VISIBLE);
            tvDisplayName.setVisibility(View.VISIBLE);
            tvBio.setVisibility(View.VISIBLE);
            btnEditProfile.setVisibility(View.VISIBLE);
        }
    }
    
    /**
     * Static method để mở ProfileActivity với user ID cụ thể
     */
    public static Intent createIntent(android.content.Context context, String userId) {
        Intent intent = new Intent(context, ProfileActivity.class);
        intent.putExtra(EXTRA_USER_ID, userId);
        return intent;
    }
}

