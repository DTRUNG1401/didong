package com.example.friendzy;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.example.friendzy.auth.AuthRepository;
import com.example.friendzy.ui.auth.LoginActivity;
import com.example.friendzy.ui.create.CreatePostFragment;
import com.example.friendzy.ui.home.HomeFragment;
import com.example.friendzy.ui.notifications.NotificationsFragment;
import com.example.friendzy.ui.SampleDataActivity;
import com.example.friendzy.ui.profile.ProfileActivity;
import com.example.friendzy.ui.search.SearchFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

public class MainActivity extends AppCompatActivity {
    
    private AuthRepository authRepository;
    private BottomNavigationView bottomNavigation;
    private Fragment currentFragment;
    private LinearLayout searchContainer;
    private View logoView;
    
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
        
        initViews();
        setupBottomNavigation();
        setupSearchBar();
        
        // Load default fragment (Home)
        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
        }
    }
    
    private void initViews() {
        bottomNavigation = findViewById(R.id.bottomNavigation);
        searchContainer = findViewById(R.id.searchContainer);
        logoView = findViewById(R.id.tvLogo);
    }
    
    private void setupSearchBar() {
        if (searchContainer != null) {
            searchContainer.setOnClickListener(v -> {
                // Navigate to Search fragment
                bottomNavigation.setSelectedItemId(R.id.nav_search);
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
                } else if (itemId == R.id.nav_search) {
                    loadFragment(new SearchFragment());
                    return true;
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
    
    private void loadFragment(Fragment fragment) {
        if (fragment != null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, fragment)
                    .commit();
            currentFragment = fragment;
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
