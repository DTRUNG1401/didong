package com.example.friendzy.utils;

import android.util.Log;
import android.widget.ImageView;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

/**
 * Cache for user avatars to avoid repeated Firestore queries
 * Automatically fetches latest avatar from user profile
 */
public class AvatarCache {
    
    private static final String TAG = "AvatarCache";
    private static final Map<String, String> cache = new HashMap<>();
    private static final Map<String, Long> cacheTimestamps = new HashMap<>();
    private static final long CACHE_DURATION = 5 * 60 * 1000; // 5 minutes
    
    /**
     * Load avatar for a user, fetching from Firestore if needed
     * @param userId User ID
     * @param postAvatarUrl Avatar URL from post (may be outdated)
     * @param imageView ImageView to load into
     */
    public static void loadUserAvatar(String userId, String postAvatarUrl, ImageView imageView) {
        if (userId == null || userId.isEmpty()) {
            // No user ID, use post avatar
            ImageLoader.loadAvatar(postAvatarUrl, imageView);
            return;
        }
        
        // Check cache first
        String cachedUrl = cache.get(userId);
        Long cacheTime = cacheTimestamps.get(userId);
        
        if (cachedUrl != null && cacheTime != null && 
            (System.currentTimeMillis() - cacheTime) < CACHE_DURATION) {
            // Use cached avatar
            ImageLoader.loadAvatar(cachedUrl, imageView);
            return;
        }
        
        // Load from post first (for immediate display)
        ImageLoader.loadAvatar(postAvatarUrl, imageView);
        
        // Fetch latest avatar from Firestore in background
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String latestAvatarUrl = documentSnapshot.getString("avatarUrl");
                        
                        // Update cache
                        cache.put(userId, latestAvatarUrl != null ? latestAvatarUrl : "");
                        cacheTimestamps.put(userId, System.currentTimeMillis());
                        
                        // Update image if different from post avatar
                        if (latestAvatarUrl != null && !latestAvatarUrl.equals(postAvatarUrl)) {
                            ImageLoader.loadAvatar(latestAvatarUrl, imageView);
                            Log.d(TAG, "Updated avatar for user: " + userId);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to fetch avatar for user: " + userId, e);
                });
    }
    
    /**
     * Clear cache for a specific user
     */
    public static void clearUserCache(String userId) {
        cache.remove(userId);
        cacheTimestamps.remove(userId);
    }
    
    /**
     * Clear all cache
     */
    public static void clearAllCache() {
        cache.clear();
        cacheTimestamps.clear();
    }
}
