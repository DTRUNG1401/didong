package com.example.friendzy;

import android.app.Application;
import android.content.Context;
import android.util.Log;
import com.example.friendzy.utils.LocaleHelper;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;

public class FriendzyApplication extends Application {
    
    private static final String TAG = "FriendzyApplication";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.onAttach(base));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        
        // Khởi tạo Firebase
        try {
            FirebaseApp.initializeApp(this);
            Log.d(TAG, "Firebase initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Firebase initialization failed", e);
        }
        
        // Force initialize Firebase Auth (workaround for oauth_client issue)
        try {
            FirebaseAuth auth = FirebaseAuth.getInstance();
            // Set language code to ensure auth is initialized
            auth.setLanguageCode("en");
            Log.d(TAG, "Firebase Auth initialized");
        } catch (Exception e) {
            Log.e(TAG, "Firebase Auth initialization failed", e);
        }
        
        // Cấu hình Firestore với offline persistence
        try {
            FirebaseFirestore firestore = FirebaseFirestore.getInstance();
            FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                    .setPersistenceEnabled(true) // Bật offline persistence
                    .build();
            firestore.setFirestoreSettings(settings);
            Log.d(TAG, "Firestore configured with offline persistence");
        } catch (Exception e) {
            Log.e(TAG, "Firestore configuration failed", e);
        }
    }
}

