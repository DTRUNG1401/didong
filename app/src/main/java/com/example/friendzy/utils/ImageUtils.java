package com.example.friendzy.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Utility class for image compression and optimization
 */
public class ImageUtils {
    private static final String TAG = "ImageUtils";
    
    // Max dimensions for images
    private static final int MAX_IMAGE_WIDTH = 1080;
    private static final int MAX_IMAGE_HEIGHT = 1080;
    
    // Compression quality (0-100)
    private static final int JPEG_QUALITY = 80;
    
    /**
     * Compress image before upload
     * @param context Context
     * @param imageUri Original image URI
     * @return Compressed image file
     */
    public static File compressImage(Context context, Uri imageUri) throws IOException {
        // Load bitmap from URI
        Bitmap originalBitmap = MediaStore.Images.Media.getBitmap(
                context.getContentResolver(), imageUri);
        
        if (originalBitmap == null) {
            throw new IOException("Failed to load image");
        }
        
        // Calculate new dimensions
        int width = originalBitmap.getWidth();
        int height = originalBitmap.getHeight();
        
        float scale = Math.min(
                (float) MAX_IMAGE_WIDTH / width,
                (float) MAX_IMAGE_HEIGHT / height
        );
        
        // Only scale down if image is larger than max dimensions
        if (scale < 1.0f) {
            int newWidth = Math.round(width * scale);
            int newHeight = Math.round(height * scale);
            
            Bitmap scaledBitmap = Bitmap.createScaledBitmap(
                    originalBitmap, newWidth, newHeight, true);
            
            // Recycle original bitmap
            if (scaledBitmap != originalBitmap) {
                originalBitmap.recycle();
            }
            originalBitmap = scaledBitmap;
        }
        
        // Compress to JPEG
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        originalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos);
        byte[] imageBytes = baos.toByteArray();
        
        // Save to temp file
        File tempFile = File.createTempFile("compressed_", ".jpg", context.getCacheDir());
        FileOutputStream fos = new FileOutputStream(tempFile);
        fos.write(imageBytes);
        fos.close();
        baos.close();
        
        // Recycle bitmap
        originalBitmap.recycle();
        
        Log.d(TAG, "Image compressed: " + (imageBytes.length / 1024) + " KB");
        
        return tempFile;
    }
    
    /**
     * Get compressed image URI
     */
    public static Uri getCompressedImageUri(Context context, Uri originalUri) {
        try {
            File compressedFile = compressImage(context, originalUri);
            return Uri.fromFile(compressedFile);
        } catch (IOException e) {
            Log.e(TAG, "Error compressing image", e);
            return originalUri; // Fallback to original
        }
    }
    
    /**
     * Resize and compress image from file path
     * @param imagePath Path to image file
     * @return Compressed image file
     */
    public static File resizeAndCompressImage(String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) {
            return null;
        }
        
        try {
            File imageFile = new File(imagePath);
            if (!imageFile.exists()) {
                Log.e(TAG, "Image file does not exist: " + imagePath);
                return null;
            }
            
            // Load bitmap from file
            Bitmap originalBitmap = android.graphics.BitmapFactory.decodeFile(imagePath);
            if (originalBitmap == null) {
                Log.e(TAG, "Failed to decode image: " + imagePath);
                return null;
            }
            
            // Calculate new dimensions
            int width = originalBitmap.getWidth();
            int height = originalBitmap.getHeight();
            
            float scale = Math.min(
                    (float) MAX_IMAGE_WIDTH / width,
                    (float) MAX_IMAGE_HEIGHT / height
            );
            
            // Only scale down if image is larger than max dimensions
            if (scale < 1.0f) {
                int newWidth = Math.round(width * scale);
                int newHeight = Math.round(height * scale);
                
                Bitmap scaledBitmap = Bitmap.createScaledBitmap(
                        originalBitmap, newWidth, newHeight, true);
                
                // Recycle original bitmap
                if (scaledBitmap != originalBitmap) {
                    originalBitmap.recycle();
                }
                originalBitmap = scaledBitmap;
            }
            
            // Compress to JPEG
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            originalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos);
            byte[] imageBytes = baos.toByteArray();
            
            // Save to temp file in the same directory as original
            File originalFile = new File(imagePath);
            File parentDir = originalFile.getParentFile();
            if (parentDir == null || !parentDir.exists()) {
                // Fallback to external storage Pictures directory
                parentDir = android.os.Environment.getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_PICTURES);
            }
            
            File tempFile = File.createTempFile("compressed_", ".jpg", parentDir);
            FileOutputStream fos = new FileOutputStream(tempFile);
            fos.write(imageBytes);
            fos.close();
            baos.close();
            
            // Recycle bitmap
            originalBitmap.recycle();
            
            Log.d(TAG, "Image resized and compressed: " + (imageBytes.length / 1024) + " KB");
            
            return tempFile;
        } catch (Exception e) {
            Log.e(TAG, "Error resizing and compressing image", e);
            return null;
        }
    }
}
