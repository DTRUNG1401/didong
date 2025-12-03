package com.example.friendzy.utils;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

public class ThemeHelper {
    private static final String PREFS_NAME = "app_prefs";
    private static final String KEY_THEME = "theme_mode";
    
    // Theme modes
    public static final int MODE_SYSTEM = 0;
    public static final int MODE_LIGHT = 1;
    public static final int MODE_DARK = 2;
    
    /**
     * Lấy theme mode đã lưu
     */
    public static int getSavedThemeMode(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_THEME, MODE_SYSTEM);
    }
    
    /**
     * Lưu theme mode đã chọn
     */
    public static void saveThemeMode(Context context, int mode) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_THEME, mode).apply();
    }
    
    /**
     * Áp dụng theme mode
     */
    public static void applyTheme(int mode) {
        switch (mode) {
            case MODE_LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case MODE_DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case MODE_SYSTEM:
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }
    
    /**
     * Áp dụng theme đã lưu
     */
    public static void applySavedTheme(Context context) {
        int mode = getSavedThemeMode(context);
        applyTheme(mode);
    }
    
    /**
     * Lấy tên hiển thị của theme mode
     */
    public static String getThemeModeDisplayName(Context context, int mode) {
        switch (mode) {
            case MODE_LIGHT:
                return context.getString(com.example.friendzy.R.string.theme_light);
            case MODE_DARK:
                return context.getString(com.example.friendzy.R.string.theme_dark);
            case MODE_SYSTEM:
            default:
                return context.getString(com.example.friendzy.R.string.theme_system);
        }
    }
}
