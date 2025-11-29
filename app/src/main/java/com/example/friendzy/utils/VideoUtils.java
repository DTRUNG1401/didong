package com.example.friendzy.utils;

import android.content.Context;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.otaliastudios.transcoder.Transcoder;
import com.otaliastudios.transcoder.TranscoderListener;
import com.otaliastudios.transcoder.common.TrackType;
import com.otaliastudios.transcoder.strategy.DefaultVideoStrategy;
import com.otaliastudios.transcoder.strategy.TrackStrategy;
import com.otaliastudios.transcoder.strategy.size.FractionResizer;
import com.otaliastudios.transcoder.strategy.size.PassThroughResizer;
import com.otaliastudios.transcoder.strategy.size.Resizer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.Future;

/**
 * Utilities cho xử lý video
 * Bao gồm: compress, upload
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
     * @param context Application context
     * @param inputUri Uri của video gốc
     * @param outputFile File output đã được compress
     * @param listener Listener để nhận callback khi compress xong
     * @return Future để có thể cancel nếu cần
     */
    @Nullable
    public static Future<Void> compressVideo(
            @NonNull Context context,
            @NonNull Uri inputUri,
            @NonNull File outputFile,
            @Nullable CompressionListener listener) {
        
        return compressVideo(context, inputUri, outputFile, 
                TARGET_WIDTH, TARGET_HEIGHT, TARGET_BITRATE, TARGET_FRAMERATE, listener);
    }
    
    /**
     * Compress video với thông số tùy chỉnh
     * @param context Application context
     * @param inputUri Uri của video gốc
     * @param outputFile File output đã được compress
     * @param targetWidth Độ rộng mục tiêu
     * @param targetHeight Độ cao mục tiêu
     * @param targetBitrate Bitrate mục tiêu (bps)
     * @param targetFramerate Framerate mục tiêu (fps)
     * @param listener Listener để nhận callback khi compress xong
     * @return Future để có thể cancel nếu cần
     */
    @Nullable
    public static Future<Void> compressVideo(
            @NonNull Context context,
            @NonNull Uri inputUri,
            @NonNull File outputFile,
            int targetWidth,
            int targetHeight,
            int targetBitrate,
            int targetFramerate,
            @Nullable CompressionListener listener) {
        
        try {
            // Get video info to determine if compression is needed
            VideoInfo videoInfo = getVideoInfo(context, inputUri);
            if (videoInfo == null) {
                Log.e(TAG, "Failed to get video info");
                if (listener != null) {
                    listener.onCompressionFailed(new Exception("Failed to get video info"));
                }
                return null;
            }
            
            Log.d(TAG, String.format("Original video: %dx%d, %d fps, %.2f MB",
                    videoInfo.width, videoInfo.height, videoInfo.framerate, 
                    videoInfo.fileSizeBytes / (1024.0 * 1024.0)));
            
            // Determine target resolution based on original video orientation
            int finalTargetWidth = targetWidth;
            int finalTargetHeight = targetHeight;
            
            // If video is landscape, swap dimensions
            if (videoInfo.width > videoInfo.height) {
                finalTargetWidth = targetHeight;
                finalTargetHeight = targetWidth;
            }
            
            // Calculate scale factor to maintain aspect ratio
            float scaleWidth = (float) finalTargetWidth / videoInfo.width;
            float scaleHeight = (float) finalTargetHeight / videoInfo.height;
            float scale = Math.min(scaleWidth, scaleHeight);
            
            // If scale >= 1, video is already smaller than target, use pass-through
            Resizer resizer = scale >= 1.0f 
                    ? new PassThroughResizer() 
                    : new FractionResizer(scale);
            
            // Create output directory if needed
            File outputDir = outputFile.getParentFile();
            if (outputDir != null && !outputDir.exists()) {
                outputDir.mkdirs();
            }
            
            // Create video strategy
            TrackStrategy videoStrategy = new DefaultVideoStrategy.Builder()
                    .keyFrameInterval(3f) // Key frame every 3 seconds
                    .frameRate(targetFramerate)
                    .bitRate(targetBitrate)
                    .resizer(resizer)
                    .build();
            
            Log.d(TAG, "Starting video compression...");
            if (listener != null) {
                listener.onCompressionStarted();
            }
            
            // Start transcoding
            Future<Void> future = Transcoder.into(outputFile.getAbsolutePath())
                    .addDataSource(context, inputUri)
                    .setVideoTrackStrategy(videoStrategy)
                    .setListener(new TranscoderListener() {
                        @Override
                        public void onTranscodeProgress(double progress) {
                            Log.d(TAG, "Compression progress: " + (int) (progress * 100) + "%");
                            if (listener != null) {
                                listener.onCompressionProgress((float) progress);
                            }
                        }
                        
                        @Override
                        public void onTranscodeCompleted(int successCode) {
                            long compressedSize = outputFile.length();
                            double compressionRatio = (1.0 - (double) compressedSize / videoInfo.fileSizeBytes) * 100;
                            
                            Log.d(TAG, String.format("Compression completed! " +
                                    "Original: %.2f MB, Compressed: %.2f MB, Ratio: %.1f%%",
                                    videoInfo.fileSizeBytes / (1024.0 * 1024.0),
                                    compressedSize / (1024.0 * 1024.0),
                                    compressionRatio));
                            
                            if (listener != null) {
                                listener.onCompressionCompleted(outputFile);
                            }
                        }
                        
                        @Override
                        public void onTranscodeCanceled() {
                            Log.d(TAG, "Compression canceled");
                            if (listener != null) {
                                listener.onCompressionFailed(new Exception("Compression canceled"));
                            }
                        }
                        
                        @Override
                        public void onTranscodeFailed(@NonNull Throwable exception) {
                            Log.e(TAG, "Compression failed", exception);
                            if (listener != null) {
                                listener.onCompressionFailed(exception);
                            }
                        }
                    })
                    .transcode();
            
            return future;
            
        } catch (Exception e) {
            Log.e(TAG, "Error starting video compression", e);
            if (listener != null) {
                listener.onCompressionFailed(e);
            }
            return null;
        }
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
            } catch (IOException e) {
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
