package com.example.friendzy;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.example.friendzy.auth.AuthRepository;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.UserRepository;
import com.example.friendzy.ui.auth.LoginActivity;
import com.example.friendzy.ui.create.CreatePostFragment;
import com.example.friendzy.ui.home.HomeFragment;
import com.example.friendzy.ui.notifications.NotificationsFragment;
import com.example.friendzy.ui.SampleDataActivity;
import com.example.friendzy.ui.profile.ProfileActivity;
import com.example.friendzy.ui.search.SearchFragment;
import com.example.friendzy.utils.FcmTokenManager;
import com.example.friendzy.utils.LocaleHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

public class MainActivity extends AppCompatActivity {
    
    private static final String TAG = "MainActivity";
    private AuthRepository authRepository;
    private UserRepository userRepository;
    private BottomNavigationView bottomNavigation;
    private Fragment currentFragment;
    private ImageButton searchContainer;
    private View logoView;
    private com.example.friendzy.repositories.MessageRepository messageRepository;
    private com.google.firebase.firestore.ListenerRegistration unreadMessagesListener;
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Apply saved theme before setContentView
        com.example.friendzy.utils.ThemeHelper.applySavedTheme(this);
        
        super.onCreate(savedInstanceState);
        
        // Check authentication state
        authRepository = new AuthRepository();
        if (!authRepository.isUserLoggedIn()) {
            // Redirect to Login if not authenticated
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        setContentView(R.layout.activity_main);
        
        userRepository = new UserRepository();
        messageRepository = new com.example.friendzy.repositories.MessageRepository();
        
        initViews();
        setupBottomNavigation();
        setupSearchBar();
        setupUnreadMessagesBadge();
        
        // Kiểm tra và tạo user document nếu chưa có (trong background)
        checkAndCreateUserProfileInBackground();
        
        // Refresh FCM token
        FcmTokenManager.refreshFcmToken();
        
        // Fix empty avatar URLs in posts (run once)
        // Uncomment the line below to fix existing posts, then comment it again
        // com.example.friendzy.utils.PostAvatarFixer.fixEmptyAvatars();
        
        // Load default fragment (Home)
        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
        }
    }
    
    /**
     * Kiểm tra user document có tồn tại trong Firestore không (trong background)
     * Nếu chưa có, tạo user document mới
     */
    private void checkAndCreateUserProfileInBackground() {
        if (authRepository.getCurrentUser() == null) {
            return;
        }
        
        String userId = authRepository.getCurrentUser().getUid();
        String email = authRepository.getCurrentUser().getEmail();
        String displayName = authRepository.getCurrentUser().getDisplayName();
        
        // Kiểm tra user document có tồn tại không
        userRepository.getUser(userId)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        // User document đã tồn tại - OK
                        Log.d(TAG, "User document exists: " + userId);
                    } else {
                        // User document chưa tồn tại, tạo mới
                        Log.w(TAG, "User document does not exist, creating: " + userId);
                        createUserProfileInBackground(userId, email, displayName);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error checking user document: " + userId, e);
                    // Không sign out ở đây vì có thể là lỗi tạm thời
                    // User vẫn có thể sử dụng app, chỉ là profile chưa được tạo
                });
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
        userRepository.createUser(newUser)
                .addOnCompleteListener(createTask -> {
                    if (createTask.isSuccessful()) {
                        Log.d(TAG, "User document created successfully: " + userId);
                    } else {
                        Log.e(TAG, "Failed to create user document: " + userId, createTask.getException());
                        // Không sign out ở đây, để user vẫn có thể sử dụng app
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating user document: " + userId, e);
                });
    }
    
    private void initViews() {
        bottomNavigation = findViewById(R.id.bottomNavigation);
        searchContainer = findViewById(R.id.searchContainer);
        logoView = findViewById(R.id.tvLogo);
    }
    
    private void setupSearchBar() {
        // Click search bar to open Search fragment
        if (searchContainer != null) {
            searchContainer.setOnClickListener(v -> {
                // Load Search fragment
                loadFragment(new SearchFragment());
            });
        }
        
        // Long press logo to open Sample Data Generator (for development)
        if (logoView != null) {
            logoView.setOnLongClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, SampleDataActivity.class);
                startActivity(intent);
                return true;
            });
        }
    }
    
    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();
                
                if (itemId == R.id.nav_home) {
                    loadFragment(new HomeFragment());
                    return true;
                } else if (itemId == R.id.nav_chat) {
                    // Navigate to ConversationsActivity
                    Intent intent = new Intent(MainActivity.this, com.example.friendzy.ui.chat.ConversationsActivity.class);
                    startActivity(intent);
                    return false; // Keep previous selection
                } else if (itemId == R.id.nav_create) {
                    loadFragment(new CreatePostFragment());
                    return true;
                } else if (itemId == R.id.nav_notifications) {
                    loadFragment(new NotificationsFragment());
                    return true;
                } else if (itemId == R.id.nav_profile) {
                    // Navigate to ProfileActivity instead of fragment
                    Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
                    startActivity(intent);
                    // Keep the previous selection
                    return false;
                }
                
                return false;
            }
        });
    }
    
    public void loadFragment(Fragment fragment) {
        if (fragment != null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, fragment)
                    .commit();
            currentFragment = fragment;
        }
    }
    
    /**
     * Navigate to Home fragment and update bottom navigation selection
     */
    public void navigateToHome() {
        loadFragment(new HomeFragment());
        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(R.id.nav_home);
        }
    }
    
    /**
     * Setup badge for unread messages
     */
    private void setupUnreadMessagesBadge() {
        if (authRepository.getCurrentUser() == null) {
            return;
        }
        
        String currentUserId = authRepository.getCurrentUser().getUid();
        
        // Listen to messages to count unread messages for Chat badge
        unreadMessagesListener = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("messages")
                .whereEqualTo("receiverId", currentUserId)
                .whereEqualTo("isRead", false)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error listening to unread messages for badge", error);
                        return;
                    }
                    
                    if (snapshots != null) {
                        int unreadCount = snapshots.size();
                        updateChatBadge(unreadCount);
                    }
                });
        
        // Listen to notifications for Notifications badge
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("notifications")
                .whereEqualTo("userId", currentUserId)
                .whereEqualTo("isRead", false)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error listening to notifications for badge", error);
                        return;
                    }
                    
                    if (snapshots != null) {
                        int notificationCount = snapshots.size();
                        updateNotificationsBadge(notificationCount);
                    }
                });
    }
    
    /**
     * Update chat badge with unread count
     */
    private void updateChatBadge(int count) {
        if (bottomNavigation != null) {
            com.google.android.material.badge.BadgeDrawable badge = 
                    bottomNavigation.getOrCreateBadge(R.id.nav_chat);
            
            if (count > 0) {
                badge.setVisible(true);
                badge.setNumber(count);
                badge.setBackgroundColor(getResources().getColor(R.color.error, null));
            } else {
                badge.setVisible(false);
            }
        }
    }
    
    /**
     * Update notifications badge with unread count
     */
    private void updateNotificationsBadge(int count) {
        if (bottomNavigation != null) {
            com.google.android.material.badge.BadgeDrawable badge = 
                    bottomNavigation.getOrCreateBadge(R.id.nav_notifications);
            
            if (count > 0) {
                badge.setVisible(true);
                badge.setNumber(count);
                badge.setBackgroundColor(getResources().getColor(R.color.error, null));
            } else {
                badge.setVisible(false);
            }
        }
    }
    
    @Override
    public void onBackPressed() {
        // If on Home fragment, exit app
        if (currentFragment instanceof HomeFragment) {
            finish();
        } else {
            // Navigate back to Home
            bottomNavigation.setSelectedItemId(R.id.nav_home);
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up listener
        if (unreadMessagesListener != null) {
            unreadMessagesListener.remove();
        }
    }
}
