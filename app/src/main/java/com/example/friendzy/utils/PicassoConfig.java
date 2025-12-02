package com.example.friendzy.utils;

import android.content.Context;
import com.squareup.picasso.OkHttp3Downloader;
import com.squareup.picasso.Picasso;
import okhttp3.Cache;
import okhttp3.OkHttpClient;
import java.io.File;
import java.util.concurrent.TimeUnit;

/**
 * Picasso configuration for optimized image loading
 */
public class PicassoConfig {
    
    private static Picasso instance;
    
    /**
     * Initialize Picasso with optimized configuration
     */
    public static void init(Context context) {
        if (instance != null) {
            return; // Already initialized
        }
        
        // Create cache directory (50 MB)
        File cacheDir = new File(context.getCacheDir(), "picasso-cache");
        Cache cache = new Cache(cacheDir, 50 * 1024 * 1024); // 50 MB
        
        // Configure OkHttp with cache and timeouts
        OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .cache(cache)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build();
        
        // Build Picasso instance
        instance = new Picasso.Builder(context)
                .downloader(new OkHttp3Downloader(okHttpClient))
                .indicatorsEnabled(false) // Disable debug indicators
                .loggingEnabled(false) // Disable logging in production
                .build();
        
        // Set as singleton
        Picasso.setSingletonInstance(instance);
    }
    
    /**
     * Get configured Picasso instance
     */
    public static Picasso get() {
        if (instance == null) {
            throw new IllegalStateException("PicassoConfig not initialized. Call init() first.");
        }
        return instance;
    }
}
