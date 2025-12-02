package com.example.friendzy;

import android.app.Application;
import com.example.friendzy.utils.PicassoConfig;

/**
 * Application class for global initialization
 */
public class FriendzyApplication extends Application {
    
    @Override
    public void onCreate() {
        super.onCreate();
        
        // Initialize Picasso with optimized configuration
        PicassoConfig.init(this);
    }
}
