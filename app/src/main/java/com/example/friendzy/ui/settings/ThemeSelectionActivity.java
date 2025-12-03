package com.example.friendzy.ui.settings;

import android.content.Context;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.example.friendzy.R;
import com.example.friendzy.utils.LocaleHelper;
import com.example.friendzy.utils.ThemeHelper;
import com.google.android.material.appbar.MaterialToolbar;

public class ThemeSelectionActivity extends AppCompatActivity {
    
    private MaterialToolbar toolbar;
    private TextView tvCurrentTheme;
    private RadioGroup rgThemes;
    private RadioButton rbSystem;
    private RadioButton rbLight;
    private RadioButton rbDark;
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_theme_selection);
        
        initViews();
        setupToolbar();
        loadCurrentTheme();
        setupThemeSelection();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        tvCurrentTheme = findViewById(R.id.tvCurrentTheme);
        rgThemes = findViewById(R.id.rgThemes);
        rbSystem = findViewById(R.id.rbSystem);
        rbLight = findViewById(R.id.rbLight);
        rbDark = findViewById(R.id.rbDark);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle(R.string.theme_selection_title);
        }
    }
    
    private void loadCurrentTheme() {
        int currentMode = ThemeHelper.getSavedThemeMode(this);
        String themeName = ThemeHelper.getThemeModeDisplayName(this, currentMode);
        tvCurrentTheme.setText(getString(R.string.theme_current, themeName));
        
        // Set selected radio button
        switch (currentMode) {
            case ThemeHelper.MODE_LIGHT:
                rbLight.setChecked(true);
                break;
            case ThemeHelper.MODE_DARK:
                rbDark.setChecked(true);
                break;
            case ThemeHelper.MODE_SYSTEM:
            default:
                rbSystem.setChecked(true);
                break;
        }
    }
    
    private void setupThemeSelection() {
        // Set click listeners for each radio button
        rbSystem.setOnClickListener(v -> applyThemeMode(ThemeHelper.MODE_SYSTEM));
        rbLight.setOnClickListener(v -> applyThemeMode(ThemeHelper.MODE_LIGHT));
        rbDark.setOnClickListener(v -> applyThemeMode(ThemeHelper.MODE_DARK));
    }
    
    private void applyThemeMode(int mode) {
        // Get current mode to check if changed
        int currentMode = ThemeHelper.getSavedThemeMode(this);
        
        if (currentMode == mode) {
            // Already selected, no need to change
            return;
        }
        
        // Save theme mode
        ThemeHelper.saveThemeMode(this, mode);
        
        // Apply theme immediately
        ThemeHelper.applyTheme(mode);
        
        // Show success message
        Toast.makeText(this, R.string.theme_changed, Toast.LENGTH_SHORT).show();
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
