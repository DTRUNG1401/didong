package com.example.friendzy.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import java.util.Locale;

public class LocaleHelper {
    private static final String PREFS_NAME = "app_prefs";
    private static final String KEY_LANGUAGE = "language";
    private static final String DEFAULT_LANGUAGE = "en";
    
    /**
     * Lấy ngôn ngữ đã lưu
     */
    public static String getSavedLanguage(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_LANGUAGE, DEFAULT_LANGUAGE);
    }
    
    /**
     * Lưu ngôn ngữ đã chọn
     */
    public static void saveLanguage(Context context, String language) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_LANGUAGE, language).apply();
    }
    
    /**
     * Áp dụng ngôn ngữ cho context
     */
    public static Context setLocale(Context context, String language) {
        Locale locale = new Locale(language);
        Locale.setDefault(locale);
        
        Configuration configuration = context.getResources().getConfiguration();
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocale(locale);
            return context.createConfigurationContext(configuration);
        } else {
            configuration.locale = locale;
            context.getResources().updateConfiguration(configuration, context.getResources().getDisplayMetrics());
            return context;
        }
    }
    
    /**
     * Áp dụng ngôn ngữ đã lưu cho context
     */
    public static Context onAttach(Context context) {
        String language = getSavedLanguage(context);
        return setLocale(context, language);
    }
    
    /**
     * Lấy tên hiển thị của ngôn ngữ
     */
    public static String getLanguageDisplayName(String languageCode) {
        Locale locale = new Locale(languageCode);
        return locale.getDisplayName(locale);
    }
}

