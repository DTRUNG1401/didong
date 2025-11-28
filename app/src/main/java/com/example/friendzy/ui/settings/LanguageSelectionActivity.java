package com.example.friendzy.ui.settings;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.example.friendzy.R;
import com.example.friendzy.auth.AuthRepository;
import com.example.friendzy.utils.LocaleHelper;
import com.google.android.material.appbar.MaterialToolbar;

public class LanguageSelectionActivity extends AppCompatActivity {
    
    private MaterialToolbar toolbar;
    private RadioGroup rgLanguage;
    private RadioButton rbEnglish;
    private RadioButton rbVietnamese;
    private TextView tvCurrentLanguage;
    private AuthRepository authRepository;
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_language_selection);
        
        authRepository = new AuthRepository();
        
        initViews();
        setupToolbar();
        setupLanguageSelection();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        rgLanguage = findViewById(R.id.rgLanguage);
        rbEnglish = findViewById(R.id.rbEnglish);
        rbVietnamese = findViewById(R.id.rbVietnamese);
        tvCurrentLanguage = findViewById(R.id.tvCurrentLanguage);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle(R.string.language_selection_title);
        }
    }
    
    private void setupLanguageSelection() {
        String currentLanguage = LocaleHelper.getSavedLanguage(this);
        
        // Set current language text
        String currentLanguageName = currentLanguage.equals("vi") 
                ? getString(R.string.language_vietnamese) 
                : getString(R.string.language_english);
        tvCurrentLanguage.setText(getString(R.string.language_current, currentLanguageName));
        
        // Set selected radio button
        if (currentLanguage.equals("vi")) {
            rbVietnamese.setChecked(true);
        } else {
            rbEnglish.setChecked(true);
        }
        
        // Handle language change
        rgLanguage.setOnCheckedChangeListener((group, checkedId) -> {
            String selectedLanguage;
            if (checkedId == R.id.rbVietnamese) {
                selectedLanguage = "vi";
            } else {
                selectedLanguage = "en";
            }
            
            // Only change if different from current
            if (!selectedLanguage.equals(currentLanguage)) {
                changeLanguage(selectedLanguage);
            }
        });
    }
    
    private void changeLanguage(String language) {
        // Save language preference
        LocaleHelper.saveLanguage(this, language);
        
        // Apply new locale
        Context context = LocaleHelper.setLocale(this, language);
        
        // Show message
        Toast.makeText(context, R.string.language_changed, Toast.LENGTH_SHORT).show();
        
        // Restart entire app to apply language changes
        restartApp();
    }
    
    private void restartApp() {
        // Determine which activity to launch based on login status
        Intent intent;
        if (authRepository.isUserLoggedIn()) {
            // If logged in, go to MainActivity
            intent = new Intent(this, com.example.friendzy.MainActivity.class);
        } else {
            // If not logged in, go to LoginActivity
            intent = new Intent(this, com.example.friendzy.ui.auth.LoginActivity.class);
        }
        
        // Clear all activities and start fresh
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull android.view.MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}

