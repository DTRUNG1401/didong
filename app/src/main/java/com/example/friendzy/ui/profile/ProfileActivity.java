package com.example.friendzy.ui.profile;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.example.friendzy.R;
import com.example.friendzy.auth.AuthRepository;
import com.example.friendzy.models.Post;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.FollowRepository;
import com.example.friendzy.repositories.PostRepository;
import com.example.friendzy.repositories.UserRepository;
import com.example.friendzy.ui.profile.ProfilePostsAdapter;
import com.example.friendzy.utils.LocaleHelper;
import com.google.android.gms.tasks.Task;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.squareup.picasso.Picasso;
import java.text.DecimalFormat;
import java.util.List;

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
    private TextView tvLikesCount;
    private TextView tvFollowersCount;
    private TextView tvFollowingCount;
    private ImageButton btnEditAvatar;
    private ImageButton btnEditUsername;
    private MaterialButton btnEditProfile;
    private MaterialButton btnMessage;
    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private ProgressBar progressBar;
    
    private UserRepository userRepository;
    private PostRepository postRepository;
    private FollowRepository followRepository;
    private AuthRepository authRepository;
    private FirebaseAuth firebaseAuth;
    private FirebaseAuth.AuthStateListener authStateListener;
    private String currentUserId;
    private String viewingUserId; // User ID của profile đang xem
    private User viewingUser; // User object của profile đang xem
    private boolean isOwnProfile;
    private boolean hasInitialized = false;
    private boolean isFollowing = false;
    private Handler handler;
    private ListenerRegistration followersListener;
    private ListenerRegistration followingListener;
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        
        userRepository = new UserRepository();
        postRepository = new PostRepository();
        followRepository = new FollowRepository();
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
                Toast.makeText(this, getString(R.string.error_load_account_failed), Toast.LENGTH_LONG).show();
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
                Toast.makeText(this, getString(R.string.error_not_logged_in), Toast.LENGTH_LONG).show();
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
        tvLikesCount = findViewById(R.id.tvLikesCount);
        tvFollowersCount = findViewById(R.id.tvFollowersCount);
        tvFollowingCount = findViewById(R.id.tvFollowingCount);
        btnEditAvatar = findViewById(R.id.btnEditAvatar);
        btnEditUsername = findViewById(R.id.btnEditUsername);
        btnEditProfile = findViewById(R.id.btnEditProfile);
        btnMessage = findViewById(R.id.btnMessage);
        tabLayout = findViewById(R.id.tabLayout);
        viewPager = findViewById(R.id.viewPager);
        progressBar = findViewById(R.id.progressBar);
        
        // Setup button click listeners
        btnEditProfile.setOnClickListener(v -> {
            if (isOwnProfile) {
                openEditProfile();
            } else {
                handleFollowUnfollow();
            }
        });
        
        if (btnMessage != null) {
            btnMessage.setOnClickListener(v -> openChat());
        }
        
        if (btnEditAvatar != null) {
            btnEditAvatar.setOnClickListener(v -> openEditProfile());
        }
        
        if (btnEditUsername != null) {
            btnEditUsername.setOnClickListener(v -> openEditProfile());
        }
        
        // Setup click listeners for followers/following counts
        View followersLayout = findViewById(R.id.followersCountLayout);
        if (followersLayout != null) {
            followersLayout.setOnClickListener(v -> {
                if (viewingUserId != null) {
                    openFollowersList();
                }
            });
        }
        
        View followingLayout = findViewById(R.id.followingCountLayout);
        if (followingLayout != null) {
            followingLayout.setOnClickListener(v -> {
                if (viewingUserId != null) {
                    openFollowingList();
                }
            });
        }
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        
        // Setup menu item click listener
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                openSettings();
                return true;
            }
            return false;
        });
    }
    
    /**
     * Update toolbar to show/hide Settings button based on isOwnProfile
     */
    private void updateToolbarMenu() {
        if (toolbar != null) {
            toolbar.getMenu().clear();
            if (isOwnProfile) {
                toolbar.inflateMenu(R.menu.menu_profile);
            }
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
            Toast.makeText(this, getString(R.string.error_user_id_not_found), Toast.LENGTH_SHORT).show();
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
            Toast.makeText(this, getString(R.string.error_user_not_found), Toast.LENGTH_SHORT).show();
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
                        Toast.makeText(this, getString(R.string.error_create_profile_failed), Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Log.e(TAG, "Error creating user document", e);
                    Toast.makeText(this, "Failed to create profile. Please try again.", Toast.LENGTH_LONG).show();
                });
    }
    
    private void displayUserProfile(User user) {
        // Save user data for later use
        this.viewingUser = user;
        
        // Set username (display name or username without @)
        String displayName = user.getDisplayName() != null && !user.getDisplayName().isEmpty() 
                ? user.getDisplayName() 
                : user.getUsername();
        tvUsername.setText(displayName);
        
        // Set handle (username with @)
        tvDisplayName.setText("@" + user.getUsername());
        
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
        
        // Show/hide edit buttons based on own profile
        if (isOwnProfile) {
            if (btnEditAvatar != null) {
                btnEditAvatar.setVisibility(View.VISIBLE);
            }
            if (btnEditUsername != null) {
                btnEditUsername.setVisibility(View.VISIBLE);
            }
            btnEditProfile.setText(getString(R.string.edit_profile));
            if (btnMessage != null) {
                btnMessage.setVisibility(View.GONE);
            }
        } else {
            if (btnEditAvatar != null) {
                btnEditAvatar.setVisibility(View.GONE);
            }
            if (btnEditUsername != null) {
                btnEditUsername.setVisibility(View.GONE);
            }
            // Show message button for other users
            if (btnMessage != null) {
                btnMessage.setVisibility(View.VISIBLE);
            }
            // Check if following and set button text accordingly
            checkFollowStatus();
        }
        
        // Update toolbar title
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(user.getUsername());
        }
        
        // Update toolbar menu (show Settings button if own profile)
        updateToolbarMenu();
        
        // Setup tabs after profile is loaded
        setupTabs();
    }
    
    /**
     * Setup TabLayout và ViewPager2 với các tabs
     */
    private void setupTabs() {
        if (viewingUserId == null || tabLayout == null || viewPager == null) {
            return;
        }
        
        // Create adapter
        ProfilePostsAdapter adapter = new ProfilePostsAdapter(this, viewingUserId, isOwnProfile);
        viewPager.setAdapter(adapter);
        
        // Connect TabLayout with ViewPager2
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            if (isOwnProfile) {
                // Own profile: 3 tabs
                switch (position) {
                    case 0:
                        tab.setText(R.string.tab_all_posts);
                        break;
                    case 1:
                        tab.setText(R.string.tab_photos);
                        break;
                    case 2:
                        tab.setText(R.string.tab_saved);
                        break;
                }
            } else {
                // Other profile: 2 tabs
                switch (position) {
                    case 0:
                        tab.setText(R.string.tab_all_posts);
                        break;
                    case 1:
                        tab.setText(R.string.tab_photos);
                        break;
                }
            }
        }).attach();
    }
    
    private void loadUserCounts() {
        // Load counts from user document (they should be updated)
        userRepository.getUser(viewingUserId)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        User user = task.getResult();
                        tvFollowersCount.setText(formatNumber(user.getFollowerCount()));
                        tvFollowingCount.setText(formatNumber(user.getFollowingCount()));
                    }
                });
        
        // Also update counts in background
        userRepository.updateUserCounts(viewingUserId);
        
        // Load and calculate total likes from posts
        loadTotalLikes();
        
        // Setup real-time listeners for follow counts
        setupRealtimeFollowCounts();
    }
    
    /**
     * Tính tổng số likes từ tất cả posts của user
     */
    private void loadTotalLikes() {
        if (viewingUserId == null) return;
        
        postRepository.getUserPosts(viewingUserId, 1000) // Get all posts (large limit)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        List<Post> posts = task.getResult();
                        long totalLikes = 0;
                        for (Post post : posts) {
                            totalLikes += post.getLikeCount();
                        }
                        tvLikesCount.setText(formatNumber(totalLikes));
                    } else {
                        tvLikesCount.setText("0");
                    }
                });
    }
    
    /**
     * Format số với dấu phẩy cho số lớn (ví dụ: 1.255, 1.538)
     */
    private String formatNumber(long number) {
        if (number >= 1000) {
            DecimalFormat df = new DecimalFormat("#,###");
            return df.format(number);
        }
        return String.valueOf(number);
    }
    
    /**
     * Setup real-time listeners để cập nhật follow counts tự động
     */
    private void setupRealtimeFollowCounts() {
        if (viewingUserId == null) return;
        
        // Remove existing listeners
        if (followersListener != null) {
            followersListener.remove();
        }
        if (followingListener != null) {
            followingListener.remove();
        }
        
        // Listen for followers count changes
        followersListener = followRepository.addFollowersCountListener(viewingUserId, (snapshot, e) -> {
            if (e != null) {
                Log.w(TAG, "Error listening to followers count", e);
                return;
            }
            
            if (snapshot != null) {
                int count = snapshot.size();
                tvFollowersCount.setText(formatNumber(count));
            }
        });
        
        // Listen for following count changes
        followingListener = followRepository.addFollowingCountListener(viewingUserId, (snapshot, e) -> {
            if (e != null) {
                Log.w(TAG, "Error listening to following count", e);
                return;
            }
            
            if (snapshot != null) {
                int count = snapshot.size();
                tvFollowingCount.setText(formatNumber(count));
            }
        });
    }
    
    /**
     * Kiểm tra xem current user có đang follow viewing user không
     */
    private void checkFollowStatus() {
        if (viewingUserId == null || currentUserId == null || isOwnProfile) {
            return;
        }
        
        followRepository.isFollowing(viewingUserId)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        isFollowing = task.getResult();
                        updateFollowButton();
                    } else {
                        Log.e(TAG, "Error checking follow status", task.getException());
                        // Default to not following
                        isFollowing = false;
                        updateFollowButton();
                    }
                });
    }
    
    /**
     * Cập nhật text của follow button
     */
    private void updateFollowButton() {
        if (isOwnProfile) {
            btnEditProfile.setText(getString(R.string.edit_profile));
        } else {
            btnEditProfile.setText(isFollowing 
                    ? getString(R.string.unfollow) 
                    : getString(R.string.follow));
        }
    }
    
    /**
     * Xử lý follow/unfollow action
     */
    private void handleFollowUnfollow() {
        if (viewingUserId == null || currentUserId == null || isOwnProfile) {
            return;
        }
        
        btnEditProfile.setEnabled(false);
        
        boolean wasFollowing = isFollowing;
        Task<Void> task = isFollowing 
                ? followRepository.unfollowUser(viewingUserId)
                : followRepository.followUser(viewingUserId);
        
        task.addOnSuccessListener(aVoid -> {
            // Thành công - cập nhật UI ngay lập tức
            isFollowing = !wasFollowing;
            updateFollowButton();
            btnEditProfile.setEnabled(true);
            
            String message = isFollowing 
                    ? getString(R.string.followed_user_success)
                    : getString(R.string.unfollowed_user_success);
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            
            Log.d(TAG, (isFollowing ? "Follow" : "Unfollow") + " successful for user: " + viewingUserId);
        }).addOnFailureListener(e -> {
            // Thất bại - giữ nguyên trạng thái
            btnEditProfile.setEnabled(true);
            Log.e(TAG, "Error " + (wasFollowing ? "unfollowing" : "following") + " user", e);
            Toast.makeText(this, getString(R.string.error_occurred_try_again), Toast.LENGTH_SHORT).show();
        });
    }
    
    /**
     * Mở màn hình danh sách followers
     */
    private void openFollowersList() {
        Intent intent = new Intent(this, FollowersListActivity.class);
        intent.putExtra(FollowersListActivity.EXTRA_USER_ID, viewingUserId);
        startActivity(intent);
    }
    
    /**
     * Mở màn hình danh sách following
     */
    private void openFollowingList() {
        Intent intent = new Intent(this, FollowingListActivity.class);
        intent.putExtra(FollowingListActivity.EXTRA_USER_ID, viewingUserId);
        startActivity(intent);
    }
    
    private void openEditProfile() {
        Intent intent = new Intent(this, EditProfileActivity.class);
        startActivityForResult(intent, REQUEST_CODE_EDIT_PROFILE);
    }
    
    private void openSettings() {
        Intent intent = new Intent(this, com.example.friendzy.ui.settings.SettingsActivity.class);
        startActivity(intent);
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
        // Remove follow count listeners
        if (followersListener != null) {
            followersListener.remove();
        }
        if (followingListener != null) {
            followingListener.remove();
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
            if (btnMessage != null) {
                btnMessage.setVisibility(View.GONE);
            }
            if (tabLayout != null) {
                tabLayout.setVisibility(View.GONE);
            }
            if (viewPager != null) {
                viewPager.setVisibility(View.GONE);
            }
        } else {
            ivAvatar.setVisibility(View.VISIBLE);
            tvUsername.setVisibility(View.VISIBLE);
            tvDisplayName.setVisibility(View.VISIBLE);
            tvBio.setVisibility(View.VISIBLE);
            btnEditProfile.setVisibility(View.VISIBLE);
            // btnMessage visibility will be set in displayUserProfile based on isOwnProfile
            if (tabLayout != null) {
                tabLayout.setVisibility(View.VISIBLE);
            }
            if (viewPager != null) {
                viewPager.setVisibility(View.VISIBLE);
            }
        }
    }
    
    /**
     * Open chat with this user
     */
    private void openChat() {
        if (viewingUser == null || viewingUserId == null) {
            Toast.makeText(this, "Cannot open chat", Toast.LENGTH_SHORT).show();
            return;
        }
        
        Intent intent = com.example.friendzy.ui.chat.ChatActivity.createIntent(
            this,
            viewingUserId,
            viewingUser.getUsername()
        );
        startActivity(intent);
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

