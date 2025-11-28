package com.example.friendzy.ui.profile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.squareup.picasso.Picasso;

public class ProfileActivity extends AppCompatActivity {
    
    private static final String TAG = "ProfileActivity";
    private static final String EXTRA_USER_ID = "user_id";
    private static final int REQUEST_CODE_EDIT_PROFILE = 100;
    private static final int AUTH_WAIT_TIMEOUT_MS = 3000; // 3 giây timeout
    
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
    private FirebaseAuth firebaseAuth;
    private FirebaseAuth.AuthStateListener authStateListener;
    private String currentUserId;
    private String viewingUserId; // User ID của profile đang xem
    private boolean isOwnProfile;
    private boolean hasInitialized = false;
    private Handler handler;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        
        userRepository = new UserRepository();
        authRepository = new AuthRepository();
        firebaseAuth = FirebaseAuth.getInstance();
        handler = new Handler(Looper.getMainLooper());
        
        initViews();
        setupToolbar();
        
        // Lấy user ID từ intent (nếu có) - nếu không có thì xem profile của chính mình
        viewingUserId = getIntent().getStringExtra(EXTRA_USER_ID);
        
        // Nếu đã có viewingUserId từ intent, load ngay
        if (viewingUserId != null) {
            initializeProfile();
        } else {
            // Nếu không có, cần đợi Firebase Auth sẵn sàng để lấy current user
            waitForAuthAndLoadProfile();
        }
    }
    
    /**
     * Đợi Firebase Auth sẵn sàng và load profile của user hiện tại
     */
    private void waitForAuthAndLoadProfile() {
        // Thử lấy user ngay lập tức
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser != null) {
            viewingUserId = currentUser.getUid();
            initializeProfile();
            return;
        }
        
        // Nếu chưa có, đợi auth state listener
        showLoading(true);
        
        // Timeout handler - nếu sau 3 giây vẫn chưa có user thì báo lỗi
        handler.postDelayed(() -> {
            if (!hasInitialized) {
                Log.w(TAG, "Auth timeout - no user found");
                showLoading(false);
                Toast.makeText(this, "Không thể tải thông tin tài khoản. Vui lòng đăng nhập lại.", Toast.LENGTH_LONG).show();
                finish();
            }
        }, AUTH_WAIT_TIMEOUT_MS);
        
        // Đăng ký AuthStateListener để đợi auth state sẵn sàng
        authStateListener = firebaseAuth -> {
            FirebaseUser user = firebaseAuth.getCurrentUser();
            if (user != null && !hasInitialized) {
                hasInitialized = true;
                viewingUserId = user.getUid();
                handler.removeCallbacksAndMessages(null); // Hủy timeout
                initializeProfile();
            } else if (user == null && !hasInitialized) {
                // User không đăng nhập
                Log.w(TAG, "No user logged in");
                handler.removeCallbacksAndMessages(null);
                showLoading(false);
                Toast.makeText(this, "Bạn chưa đăng nhập. Vui lòng đăng nhập lại.", Toast.LENGTH_LONG).show();
                finish();
            }
        };
        
        firebaseAuth.addAuthStateListener(authStateListener);
    }
    
    /**
     * Khởi tạo và load profile
     */
    private void initializeProfile() {
        if (hasInitialized || viewingUserId == null) {
            return; // Đã khởi tạo rồi hoặc chưa có user ID
        }
        
        hasInitialized = true;
        
        // Lấy current user ID
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser != null) {
            currentUserId = currentUser.getUid();
            isOwnProfile = currentUserId.equals(viewingUserId);
        }
        
        // Setup avatar click listener - chỉ cho phép edit nếu là profile của chính mình
        if (isOwnProfile) {
            ivAvatar.setOnClickListener(v -> openEditProfile());
        }
        
        // Load profile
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
                    if (task.isSuccessful() && task.getResult() != null) {
                        // User document tồn tại - hiển thị profile
                        User user = task.getResult();
                        showLoading(false);
                        displayUserProfile(user);
                        loadUserCounts();
                    } else {
                        // User document không tồn tại
                        if (isOwnProfile) {
                            // Nếu là profile của chính mình, tự động tạo user document
                            Log.w(TAG, "User document does not exist, creating: " + viewingUserId);
                            createUserProfileAndLoad();
                        } else {
                            // Nếu là profile của user khác, hiển thị lỗi
                            showLoading(false);
                            String errorMessage = "User profile not found";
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
                        }
                    }
                });
    }
    
    /**
     * Tạo user document mới và load profile
     */
    private void createUserProfileAndLoad() {
        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
        if (firebaseUser == null) {
            showLoading(false);
            Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        String email = firebaseUser.getEmail();
        String displayName = firebaseUser.getDisplayName();
        
        // Tạo username từ email (lấy phần trước @)
        String username = email != null && email.contains("@") 
                ? email.substring(0, email.indexOf("@")) 
                : "user_" + viewingUserId.substring(0, 8);
        
        // Nếu displayName null, dùng username
        if (displayName == null || displayName.isEmpty()) {
            displayName = username;
        }
        
        User newUser = new User(viewingUserId, email != null ? email : "", username, displayName);
        userRepository.createUser(newUser)
                .addOnCompleteListener(createTask -> {
                    if (createTask.isSuccessful()) {
                        Log.d(TAG, "User document created, reloading profile");
                        // Sau khi tạo xong, load lại profile
                        loadUserProfile();
                    } else {
                        showLoading(false);
                        Log.e(TAG, "Failed to create user document", createTask.getException());
                        Toast.makeText(this, "Failed to create profile. Please try again.", Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Log.e(TAG, "Error creating user document", e);
                    Toast.makeText(this, "Failed to create profile. Please try again.", Toast.LENGTH_LONG).show();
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
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Remove auth state listener để tránh memory leak
        if (authStateListener != null && firebaseAuth != null) {
            firebaseAuth.removeAuthStateListener(authStateListener);
        }
        // Remove all pending callbacks
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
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

