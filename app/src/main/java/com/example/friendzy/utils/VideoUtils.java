package com.example.friendzy.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.daasuu.mp4compose.composer.Mp4Composer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Utilities cho xử lý video
 * Bao gồm: compress, upload
 * 
 * NOTE: Video compression is temporarily disabled due to dependency issue.
 * TODO: Re-enable when Transcoder library dependency is fixed.
 * See FIX_VIDEO_COMPRESSION_DEPENDENCY.md for details.
 */
public class VideoUtils {
    private static final String TAG = "VideoUtils";
    
    // Default compression settings - optimized for social media
    private static final int TARGET_WIDTH = 1080;  // 1080p width
    private static final int TARGET_HEIGHT = 1920; // 1080p height (portrait)
    private static final int TARGET_BITRATE = 3000000; // 3 Mbps (good quality, reasonable size)
    private static final int TARGET_FRAMERATE = 30; // 30 fps
    
    // Maximum file size before compression is needed (50MB)
    private static final long MAX_FILE_SIZE_BYTES = 50 * 1024 * 1024; // 50 MB
    
    /**
     * Compress video với thông số mặc định (1080p, 3 Mbps, 30fps)
     */
    public static void compressVideo(
            @NonNull Context context,
            @NonNull Uri inputUri,
            @NonNull File outputFile,
            @Nullable CompressionListener listener) {
        
        compressVideo(context, inputUri, outputFile, 
                TARGET_WIDTH, TARGET_HEIGHT, TARGET_BITRATE, TARGET_FRAMERATE, listener);
    }
    
    /**
     * Compress video với thông số tùy chỉnh
     */
    public static void compressVideo(
            @NonNull Context context,
            @NonNull Uri inputUri,
            @NonNull File outputFile,
            int targetWidth,
            int targetHeight,
            int targetBitrate,
            int targetFramerate,
            @Nullable CompressionListener listener) {
        
        Log.d(TAG, "Starting video compression using Mp4Composer");
        
        // Notify start
        if (listener != null) {
            listener.onCompressionStarted();
        }
        
        // Copy inputUri to a temporary file if needed (to get a real file path)
        final File tempInputFile;
        try {
            tempInputFile = File.createTempFile("video_input_", ".mp4", context.getCacheDir());
            try (InputStream in = context.getContentResolver().openInputStream(inputUri);
                 OutputStream out = new FileOutputStream(tempInputFile)) {
                if (in != null) {
                    byte[] buffer = new byte[8 * 1024];
                    int len;
                    while ((len = in.read(buffer)) != -1) {
                        out.write(buffer, 0, len);
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error preparing input file for compression", e);
            if (listener != null) {
                listener.onCompressionFailed(e);
            }
            return;
        }
        
        String inputPath = tempInputFile.getAbsolutePath();
        String outputPath = outputFile.getAbsolutePath();
        
        Mp4Composer composer = new Mp4Composer(inputPath, outputPath)
                .size(targetWidth, targetHeight)
                .videoBitrate(targetBitrate)
                .listener(new Mp4Composer.Listener() {
                    @Override
                    public void onProgress(double progress) {
                        if (listener != null) {
                            listener.onCompressionProgress((float) progress);
                        }
                    }
                    
                    @Override
                    public void onCompleted() {
                        Log.d(TAG, "Video compression completed: " + outputPath);
                        // Delete temp input file
                        try {
                            if (tempInputFile != null && tempInputFile.exists()) {
                                //noinspection ResultOfMethodCallIgnored
                                tempInputFile.delete();
                            }
                        } catch (Exception ignore) {}
                        
                        if (listener != null) {
                            listener.onCompressionCompleted(outputFile);
                        }
                    }
                    
                    @Override
                    public void onCanceled() {
                        Log.w(TAG, "Video compression canceled");
                        if (listener != null) {
                            listener.onCompressionFailed(new Exception("Compression canceled"));
                        }
                    }
                    
                    @Override
                    public void onFailed(Exception exception) {
                        Log.e(TAG, "Video compression failed", exception);
                        // Delete output file if failed
                        if (outputFile.exists()) {
                            //noinspection ResultOfMethodCallIgnored
                            outputFile.delete();
                        }
                        if (listener != null) {
                            listener.onCompressionFailed(exception);
                        }
                    }
                });
        
        // Start compression (runs on background thread internally)
        composer.start();
    }
    
    /**
     * Get video information (width, height, duration, file size)
     */
    @Nullable
    public static VideoInfo getVideoInfo(@NonNull Context context, @NonNull Uri videoUri) {
        MediaMetadataRetriever retriever = null;
        try {
            retriever = new MediaMetadataRetriever();
            retriever.setDataSource(context, videoUri);
            
            String widthStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
            String heightStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
            String durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            String framerateStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE);
            
            int width = widthStr != null ? Integer.parseInt(widthStr) : 0;
            int height = heightStr != null ? Integer.parseInt(heightStr) : 0;
            long duration = durationStr != null ? Long.parseLong(durationStr) : 0;
            int framerate = framerateStr != null ? (int) Float.parseFloat(framerateStr) : 30;
            
            // Get file size
            long fileSizeBytes = 0;
            try {
                // Try to get file path first
                String path = videoUri.getPath();
                if (path != null) {
                    File file = new File(path);
                    if (file.exists()) {
                        fileSizeBytes = file.length();
                    }
                }
                
                // If file path method failed, try content resolver
                if (fileSizeBytes == 0) {
                    InputStream inputStream = context.getContentResolver().openInputStream(videoUri);
                    if (inputStream != null) {
                        fileSizeBytes = inputStream.available();
                        inputStream.close();
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting file size", e);
            }
            
            return new VideoInfo(width, height, duration, framerate, fileSizeBytes);
            
        } catch (Exception e) {
            Log.e(TAG, "Error getting video info", e);
            return null;
        } finally {
            if (retriever != null) {
                try {
                    retriever.release();
                } catch (Exception e) {
                    Log.e(TAG, "Error releasing MediaMetadataRetriever", e);
                }
            }
        }
    }
    
    /**
     * Generate thumbnail file (JPEG) from video Uri
     */
    @Nullable
    public static File generateVideoThumbnailFile(@NonNull Context context, @NonNull Uri videoUri) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, videoUri);
            Bitmap bitmap = retriever.getFrameAtTime();
            if (bitmap == null) {
                Log.w(TAG, "Failed to get frame for thumbnail");
                return null;
            }
            
            File thumbFile = File.createTempFile("video_thumb_", ".jpg", context.getCacheDir());
            FileOutputStream out = null;
            try {
                out = new FileOutputStream(thumbFile);
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out);
                out.flush();
                return thumbFile;
            } finally {
                if (out != null) {
                    try {
                        out.close();
                    } catch (Exception ignore) {}
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error generating video thumbnail file", e);
            return null;
        } finally {
            try {
                retriever.release();
            } catch (Exception e) {
                Log.e(TAG, "Error releasing MediaMetadataRetriever (thumbnail)", e);
            }
        }
    }
    
    /**
     * Check if video needs compression
     * @param videoInfo Video information
     * @return true if video should be compressed
     */
    public static boolean shouldCompress(@NonNull VideoInfo videoInfo) {
        // Compress if file size > 50MB or resolution > 1080p
        return videoInfo.fileSizeBytes > MAX_FILE_SIZE_BYTES 
                || videoInfo.width > TARGET_WIDTH 
                || videoInfo.height > TARGET_HEIGHT;
    }
    
    /**
     * Video information class
     */
    public static class VideoInfo {
        public final int width;
        public final int height;
        public final long duration; // milliseconds
        public final int framerate;
        public final long fileSizeBytes;
        
        public VideoInfo(int width, int height, long duration, int framerate, long fileSizeBytes) {
            this.width = width;
            this.height = height;
            this.duration = duration;
            this.framerate = framerate;
            this.fileSizeBytes = fileSizeBytes;
        }
    }
    
    /**
     * Listener for compression progress and completion
     */
    public interface CompressionListener {
        /**
         * Called when compression starts
         */
        void onCompressionStarted();
        
        /**
         * Called during compression with progress (0.0 to 1.0)
         */
        void onCompressionProgress(float progress);
        
        /**
         * Called when compression completes successfully
         * @param outputFile The compressed video file
         */
        void onCompressionCompleted(@NonNull File outputFile);
        
        /**
         * Called when compression fails
         * @param exception The exception that caused the failure
         */
        void onCompressionFailed(@NonNull Throwable exception);
    }
}
