package com.example.friendzy.utils;

import android.util.Log;
import android.widget.ImageView;
import com.example.friendzy.R;
import com.squareup.picasso.Callback;
import com.squareup.picasso.Picasso;

/**
 * Optimized image loader using Picasso
 */
public class ImageLoader {
    
    private static final String TAG = "ImageLoader";
    
    /**
     * Load avatar image with circular crop and optimization
     */
    public static void loadAvatar(String url, ImageView imageView) {
        // Check for null, empty, or whitespace-only strings
        if (url == null || url.trim().isEmpty()) {
            Log.d(TAG, "Avatar URL is null or empty, using placeholder");
            imageView.setImageResource(R.drawable.ic_profile);
            return;
        }
        
        Log.d(TAG, "Loading avatar from URL: " + url);
        Picasso.get()
                .load(url)
                .resize(200, 200) // Resize to small size for avatars
                .centerCrop()
                .placeholder(R.drawable.ic_profile)
                .error(R.drawable.ic_profile)
                .into(imageView, new Callback() {
                    @Override
                    public void onSuccess() {
                        Log.d(TAG, "Avatar loaded successfully");
                    }

                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Failed to load avatar: " + e.getMessage());
                    }
                });
    }
    
    /**
     * Load post image with optimization
     */
    public static void loadPostImage(String url, ImageView imageView) {
        if (url == null || url.isEmpty()) {
            imageView.setImageResource(R.drawable.ic_launcher_foreground);
            return;
        }
        
        Picasso.get()
                .load(url)
                .resize(1080, 1080) // Max size for posts
                .centerCrop()
                .placeholder(R.drawable.ic_launcher_foreground)
                .error(R.drawable.ic_launcher_foreground)
                .into(imageView);
    }
    
    /**
     * Load chat image with optimization
     */
    public static void loadChatImage(String url, ImageView imageView) {
        if (url == null || url.isEmpty()) {
            imageView.setImageResource(R.drawable.placeholder_image);
            return;
        }
        
        Picasso.get()
                .load(url)
                .resize(800, 800) // Smaller size for chat
                .centerInside()
                .placeholder(R.drawable.placeholder_image)
                .error(R.drawable.placeholder_image)
                .into(imageView);
    }
    
    /**
     * Load thumbnail for video
     */
    public static void loadVideoThumbnail(String url, ImageView imageView) {
        if (url == null || url.isEmpty()) {
            imageView.setImageResource(R.drawable.placeholder_video);
            return;
        }
        
        Picasso.get()
                .load(url)
                .resize(800, 800) // Reasonable size for thumbnails
                .centerCrop()
                .placeholder(R.drawable.placeholder_video)
                .error(R.drawable.placeholder_video)
                .into(imageView);
    }
    
    /**
     * Preload image into cache
     */
    public static void preload(String url) {
        if (url != null && !url.isEmpty()) {
            Picasso.get()
                    .load(url)
                    .fetch();
        }
    }
}
