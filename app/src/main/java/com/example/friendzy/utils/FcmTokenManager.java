package com.example.friendzy.utils;

import android.util.Log;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

/**
 * Manager để xử lý FCM token
 */
public class FcmTokenManager {
    private static final String TAG = "FcmTokenManager";
    private static final FirebaseAuth auth = FirebaseAuth.getInstance();
    private static final FirebaseFirestore firestore = FirebaseFirestore.getInstance();
    
    /**
     * Lấy và lưu FCM token khi user đăng nhập
     */
    public static void refreshFcmToken() {
        if (auth.getCurrentUser() == null) {
            Log.w(TAG, "User not logged in, cannot refresh FCM token");
            return;
        }
        
        String userId = auth.getCurrentUser().getUid();
        
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.w(TAG, "Fetching FCM registration token failed", task.getException());
                        return;
                    }
                    
                    // Get new FCM registration token
                    String token = task.getResult();
                    Log.d(TAG, "FCM Token: " + token);
                    
                    // Save to Firestore
                    saveFcmToken(userId, token);
                });
    }
    
    /**
     * Lưu FCM token vào Firestore
     */
    public static void saveFcmToken(String userId, String token) {
        firestore.collection("users")
                .document(userId)
                .update("fcmToken", token)
                .addOnSuccessListener(aVoid -> 
                    Log.d(TAG, "FCM token saved successfully"))
                .addOnFailureListener(e -> 
                    Log.e(TAG, "Error saving FCM token", e));
    }
    
    /**
     * Xóa FCM token khi user đăng xuất
     */
    public static void clearFcmToken() {
        if (auth.getCurrentUser() == null) {
            return;
        }
        
        String userId = auth.getCurrentUser().getUid();
        
        firestore.collection("users")
                .document(userId)
                .update("fcmToken", null)
                .addOnSuccessListener(aVoid -> 
                    Log.d(TAG, "FCM token cleared successfully"))
                .addOnFailureListener(e -> 
                    Log.e(TAG, "Error clearing FCM token", e));
    }
}
