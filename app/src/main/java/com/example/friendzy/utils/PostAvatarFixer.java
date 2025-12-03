package com.example.friendzy.utils;

import android.util.Log;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.HashMap;
import java.util.Map;

/**
 * Utility to fix posts with empty avatar URLs
 */
public class PostAvatarFixer {
    
    private static final String TAG = "PostAvatarFixer";
    
    /**
     * Fix all posts that have empty avatar URLs by fetching from user profile
     */
    public static void fixEmptyAvatars() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        
        Log.d(TAG, "Starting to fix empty avatar URLs in posts...");
        
        // Get all posts
        db.collection("posts")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    int totalPosts = querySnapshot.size();
                    int fixedCount = 0;
                    
                    for (QueryDocumentSnapshot postDoc : querySnapshot) {
                        String avatarUrl = postDoc.getString("userAvatarUrl");
                        String userId = postDoc.getString("userId");
                        
                        // Check if avatar URL is null or empty
                        if ((avatarUrl == null || avatarUrl.trim().isEmpty()) && userId != null) {
                            // Fetch user's avatar from users collection
                            db.collection("users")
                                    .document(userId)
                                    .get()
                                    .addOnSuccessListener(userDoc -> {
                                        if (userDoc.exists()) {
                                            String userAvatarUrl = userDoc.getString("avatarUrl");
                                            
                                            // Update post with user's avatar URL
                                            Map<String, Object> updates = new HashMap<>();
                                            updates.put("userAvatarUrl", userAvatarUrl != null ? userAvatarUrl : "");
                                            
                                            postDoc.getReference()
                                                    .update(updates)
                                                    .addOnSuccessListener(aVoid -> 
                                                        Log.d(TAG, "Updated avatar for post: " + postDoc.getId()))
                                                    .addOnFailureListener(e -> 
                                                        Log.e(TAG, "Failed to update post: " + postDoc.getId(), e));
                                        }
                                    })
                                    .addOnFailureListener(e -> 
                                        Log.e(TAG, "Failed to fetch user: " + userId, e));
                            
                            fixedCount++;
                        }
                    }
                    
                    Log.d(TAG, "Fixed " + fixedCount + " out of " + totalPosts + " posts");
                })
                .addOnFailureListener(e -> 
                    Log.e(TAG, "Failed to fetch posts", e));
    }
}
