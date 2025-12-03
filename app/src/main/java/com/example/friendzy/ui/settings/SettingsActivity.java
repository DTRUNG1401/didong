package com.example.friendzy.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.auth.AuthRepository;
import com.example.friendzy.ui.auth.LoginActivity;
import com.example.friendzy.ui.settings.LanguageSelectionActivity;
import com.example.friendzy.utils.FcmTokenManager;
import com.example.friendzy.utils.LocaleHelper;
import com.google.android.material.appbar.MaterialToolbar;
import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends AppCompatActivity {
    
    private static final String TAG = "SettingsActivity";
    private MaterialToolbar toolbar;
    private RecyclerView rvSettings;
    private SettingsAdapter settingsAdapter;
    private AuthRepository authRepository;
    
    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        
        authRepository = new AuthRepository();
        
        initViews();
        setupToolbar();
        setupRecyclerView();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        rvSettings = findViewById(R.id.rvSettings);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle(R.string.settings);
        }
    }
    
    private void setupRecyclerView() {
        List<SettingsItem> settingsItems = createSettingsItems();
        settingsAdapter = new SettingsAdapter(settingsItems, this::onSettingsItemClick);
        rvSettings.setLayoutManager(new LinearLayoutManager(this));
        rvSettings.setAdapter(settingsAdapter);
    }
    
    private List<SettingsItem> createSettingsItems() {
        List<SettingsItem> items = new ArrayList<>();
        
        // Account Section
        items.add(new SettingsItem(SettingsItem.TYPE_HEADER, getString(R.string.settings_account), null, null));
        items.add(new SettingsItem(SettingsItem.TYPE_ITEM, getString(R.string.settings_edit_profile), getString(R.string.settings_edit_profile_desc), SettingsItem.ACTION_EDIT_PROFILE));
        items.add(new SettingsItem(SettingsItem.TYPE_ITEM, getString(R.string.settings_change_password), getString(R.string.settings_change_password_desc), SettingsItem.ACTION_CHANGE_PASSWORD));
        items.add(new SettingsItem(SettingsItem.TYPE_ITEM, getString(R.string.settings_language), getString(R.string.settings_language_desc), SettingsItem.ACTION_LANGUAGE));
        items.add(new SettingsItem(SettingsItem.TYPE_ITEM, getString(R.string.settings_theme), getString(R.string.settings_theme_desc), SettingsItem.ACTION_THEME));
        
        // Privacy Section
        items.add(new SettingsItem(SettingsItem.TYPE_HEADER, getString(R.string.settings_privacy), null, null));
        items.add(new SettingsItem(SettingsItem.TYPE_ITEM, getString(R.string.settings_privacy_settings), getString(R.string.settings_privacy_settings_desc), SettingsItem.ACTION_PRIVACY));
        items.add(new SettingsItem(SettingsItem.TYPE_ITEM, getString(R.string.settings_blocked_users), getString(R.string.settings_blocked_users_desc), SettingsItem.ACTION_BLOCKED_USERS));
        
        // Notifications Section
        items.add(new SettingsItem(SettingsItem.TYPE_HEADER, getString(R.string.settings_notifications), null, null));
        items.add(new SettingsItem(SettingsItem.TYPE_ITEM, getString(R.string.settings_push_notifications), getString(R.string.settings_push_notifications_desc), SettingsItem.ACTION_PUSH_NOTIFICATIONS));
        items.add(new SettingsItem(SettingsItem.TYPE_ITEM, getString(R.string.settings_email_notifications), getString(R.string.settings_email_notifications_desc), SettingsItem.ACTION_EMAIL_NOTIFICATIONS));
        
        // About Section
        items.add(new SettingsItem(SettingsItem.TYPE_HEADER, getString(R.string.settings_about), null, null));
        items.add(new SettingsItem(SettingsItem.TYPE_ITEM, getString(R.string.settings_help), getString(R.string.settings_help_desc), SettingsItem.ACTION_HELP));
        items.add(new SettingsItem(SettingsItem.TYPE_ITEM, getString(R.string.settings_about_app), getString(R.string.settings_about_app_desc), SettingsItem.ACTION_ABOUT));
        
        // Logout
        items.add(new SettingsItem(SettingsItem.TYPE_LOGOUT, getString(R.string.settings_logout), null, SettingsItem.ACTION_LOGOUT));
        
        return items;
    }
    
    private void onSettingsItemClick(SettingsItem item) {
        switch (item.getAction()) {
            case SettingsItem.ACTION_EDIT_PROFILE:
                // Navigate to Edit Profile
                finish(); // Close Settings first
                // Edit Profile will be opened from ProfileActivity
                break;
                
            case SettingsItem.ACTION_CHANGE_PASSWORD:
                showChangePasswordDialog();
                break;
                
            case SettingsItem.ACTION_LANGUAGE:
                openLanguageSelection();
                break;
                
            case SettingsItem.ACTION_THEME:
                openThemeSelection();
                break;
                
            case SettingsItem.ACTION_PRIVACY:
                Toast.makeText(this, getString(R.string.settings_privacy_settings), Toast.LENGTH_SHORT).show();
                // TODO: Implement privacy settings
                break;
                
            case SettingsItem.ACTION_BLOCKED_USERS:
                Toast.makeText(this, getString(R.string.settings_blocked_users), Toast.LENGTH_SHORT).show();
                // TODO: Implement blocked users list
                break;
                
            case SettingsItem.ACTION_PUSH_NOTIFICATIONS:
                Toast.makeText(this, getString(R.string.settings_push_notifications), Toast.LENGTH_SHORT).show();
                // TODO: Implement push notifications settings
                break;
                
            case SettingsItem.ACTION_EMAIL_NOTIFICATIONS:
                Toast.makeText(this, getString(R.string.settings_email_notifications), Toast.LENGTH_SHORT).show();
                // TODO: Implement email notifications settings
                break;
                
            case SettingsItem.ACTION_HELP:
                Toast.makeText(this, getString(R.string.settings_help), Toast.LENGTH_SHORT).show();
                // TODO: Implement help/support
                break;
                
            case SettingsItem.ACTION_ABOUT:
                showAboutDialog();
                break;
                
            case SettingsItem.ACTION_LOGOUT:
                showLogoutDialog();
                break;
        }
    }
    
    private void showChangePasswordDialog() {
        // TODO: Implement change password dialog
        Toast.makeText(this, getString(R.string.change_password_coming_soon), Toast.LENGTH_SHORT).show();
    }
    
    private void openLanguageSelection() {
        Intent intent = new Intent(this, LanguageSelectionActivity.class);
        startActivity(intent);
    }
    
    private void openThemeSelection() {
        Intent intent = new Intent(this, ThemeSelectionActivity.class);
        startActivity(intent);
    }
    
    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_about_app)
                .setMessage(getString(R.string.about_app_message))
                .setPositiveButton(R.string.ok, null)
                .show();
    }
    
    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_logout)
                .setMessage(R.string.settings_logout_confirmation)
                .setPositiveButton(R.string.logout, (dialog, which) -> logout())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
    
    private void logout() {
        // Clear FCM token before logout
        FcmTokenManager.clearFcmToken();
        
        // Sign out is synchronous, no need for callback
        authRepository.signOut();
        
        // Navigate to Login
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}

