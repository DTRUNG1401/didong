package com.example.friendzy;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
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
import com.example.friendzy.utils.LocaleHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

public class MainActivity extends AppCompatActivity {
    
    private static final String TAG = "MainActivity";
    private AuthRepository authRepository;
    private UserRepository userRepository;
    private BottomNavigationView bottomNavigation;
    private Fragment currentFragment;
    private LinearLayout searchContainer;
    private View logoView;
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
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
        
        initViews();
        setupBottomNavigation();
        setupSearchBar();
        
        // Kiểm tra và tạo user document nếu chưa có (trong background)
        checkAndCreateUserProfileInBackground();
        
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
        // Search bar removed - replaced with Chat in bottom navigation
        // if (searchContainer != null) {
        //     searchContainer.setOnClickListener(v -> {
        //         // Navigate to Search fragment
        //         bottomNavigation.setSelectedItemId(R.id.nav_search);
        //     });
        // }
        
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
}
