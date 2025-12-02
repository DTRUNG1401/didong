package com.example.friendzy.ui.chat;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.VideoView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.friendzy.R;
import com.squareup.picasso.Picasso;

public class MediaViewerActivity extends AppCompatActivity {
    private static final String EXTRA_MEDIA_URL = "media_url";
    private static final String EXTRA_MEDIA_TYPE = "media_type"; // "image" or "video"
    
    private ImageView ivMedia;
    private VideoView videoView;
    private ProgressBar progressBar;
    private View controlsLayout;
    private ImageView ivBack;
    
    private String mediaUrl;
    private String mediaType;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Make full screen
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        
        setContentView(R.layout.activity_media_viewer);
        
        // Get data from intent
        mediaUrl = getIntent().getStringExtra(EXTRA_MEDIA_URL);
        mediaType = getIntent().getStringExtra(EXTRA_MEDIA_TYPE);
        
        if (mediaUrl == null || mediaUrl.isEmpty()) {
            finish();
            return;
        }
        
        initViews();
        setupMedia();
    }
    
    private void initViews() {
        ivMedia = findViewById(R.id.ivMedia);
        videoView = findViewById(R.id.videoView);
        progressBar = findViewById(R.id.progressBar);
        controlsLayout = findViewById(R.id.controlsLayout);
        ivBack = findViewById(R.id.ivBack);
        
        ivBack.setOnClickListener(v -> finish());
        
        // Hide controls after 3 seconds
        hideControlsDelayed();
        
        // Show controls when user taps
        View rootView = findViewById(R.id.rootView);
        rootView.setOnClickListener(v -> toggleControls());
    }
    
    private void setupMedia() {
        if ("video".equals(mediaType)) {
            // Show video
            ivMedia.setVisibility(View.GONE);
            videoView.setVisibility(View.VISIBLE);
            
            progressBar.setVisibility(View.VISIBLE);
            
            try {
                Uri videoUri = Uri.parse(mediaUrl);
                
                // Set video URI
                videoView.setVideoURI(videoUri);
                
                // Request focus for better playback
                videoView.requestFocus();
                
                // Set up info listener to get video dimensions
                videoView.setOnInfoListener((mp, what, extra) -> {
                    if (what == android.media.MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                        // Video started rendering
                        progressBar.setVisibility(View.GONE);
                    }
                    return false;
                });
                
                videoView.setOnPreparedListener(mp -> {
                    progressBar.setVisibility(View.GONE);
                    
                    // Get video dimensions
                    int videoWidth = mp.getVideoWidth();
                    int videoHeight = mp.getVideoHeight();
                    
                    if (videoWidth > 0 && videoHeight > 0) {
                        // Get screen dimensions (accounting for status bar and navigation bar)
                        android.view.Display display = getWindowManager().getDefaultDisplay();
                        android.graphics.Point size = new android.graphics.Point();
                        display.getSize(size);
                        int screenWidth = size.x;
                        int screenHeight = size.y;
                        
                        // Calculate scaling to fit screen while maintaining aspect ratio
                        float videoAspectRatio = (float) videoWidth / videoHeight;
                        float screenAspectRatio = (float) screenWidth / screenHeight;
                        
                        android.view.ViewGroup.LayoutParams params = videoView.getLayoutParams();
                        if (params instanceof android.widget.FrameLayout.LayoutParams) {
                            android.widget.FrameLayout.LayoutParams frameParams = 
                                (android.widget.FrameLayout.LayoutParams) params;
                            
                            int calculatedWidth, calculatedHeight;
                            
                            if (videoAspectRatio > screenAspectRatio) {
                                // Video is wider - fit to width
                                calculatedWidth = screenWidth;
                                calculatedHeight = (int) (screenWidth / videoAspectRatio);
                            } else {
                                // Video is taller - fit to height
                                calculatedWidth = (int) (screenHeight * videoAspectRatio);
                                calculatedHeight = screenHeight;
                            }
                            
                            // Ensure video doesn't exceed screen bounds
                            if (calculatedWidth > screenWidth) {
                                calculatedWidth = screenWidth;
                                calculatedHeight = (int) (screenWidth / videoAspectRatio);
                            }
                            if (calculatedHeight > screenHeight) {
                                calculatedHeight = screenHeight;
                                calculatedWidth = (int) (screenHeight * videoAspectRatio);
                            }
                            
                            frameParams.width = calculatedWidth;
                            frameParams.height = calculatedHeight;
                            frameParams.gravity = android.view.Gravity.CENTER;
                            videoView.setLayoutParams(frameParams);
                        }
                    } else {
                        // Fallback: just center the video view
                        android.view.ViewGroup.LayoutParams params = videoView.getLayoutParams();
                        if (params instanceof android.widget.FrameLayout.LayoutParams) {
                            android.widget.FrameLayout.LayoutParams frameParams = 
                                (android.widget.FrameLayout.LayoutParams) params;
                            frameParams.gravity = android.view.Gravity.CENTER;
                            videoView.setLayoutParams(frameParams);
                        }
                    }
                    
                    videoView.start();
                });
                
                videoView.setOnErrorListener((mp, what, extra) -> {
                    progressBar.setVisibility(View.GONE);
                    android.util.Log.e("MediaViewer", "Video error: what=" + what + ", extra=" + extra);
                    android.widget.Toast.makeText(this, "Error playing video", android.widget.Toast.LENGTH_SHORT).show();
                    return true; // Return true to indicate we handled the error
                });
                
                videoView.setOnCompletionListener(mp -> {
                    // Don't auto-loop, just stop
                    // User can tap to replay
                });
                
                // Pause/Resume on tap
                videoView.setOnClickListener(v -> {
                    if (videoView.isPlaying()) {
                        videoView.pause();
                    } else {
                        if (videoView.getCurrentPosition() > 0) {
                            videoView.start();
                        } else {
                            // Restart from beginning
                            videoView.seekTo(0);
                            videoView.start();
                        }
                    }
                    toggleControls();
                });
                
            } catch (Exception e) {
                progressBar.setVisibility(View.GONE);
                android.util.Log.e("MediaViewer", "Error setting up video", e);
                android.widget.Toast.makeText(this, "Error loading video", android.widget.Toast.LENGTH_SHORT).show();
            }
            
        } else {
            // Show image
            videoView.setVisibility(View.GONE);
            ivMedia.setVisibility(View.VISIBLE);
            
            progressBar.setVisibility(View.VISIBLE);
            
            Picasso.get()
                    .load(mediaUrl)
                    .into(ivMedia, new com.squareup.picasso.Callback() {
                        @Override
                        public void onSuccess() {
                            progressBar.setVisibility(View.GONE);
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            progressBar.setVisibility(View.GONE);
                        }
                    });
        }
    }
    
    private void toggleControls() {
        if (controlsLayout.getVisibility() == View.VISIBLE) {
            controlsLayout.setVisibility(View.GONE);
        } else {
            controlsLayout.setVisibility(View.VISIBLE);
            hideControlsDelayed();
        }
    }
    
    private void hideControlsDelayed() {
        controlsLayout.postDelayed(() -> {
            if (controlsLayout != null) {
                controlsLayout.setVisibility(View.GONE);
            }
        }, 3000);
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        if (videoView != null && videoView.isPlaying()) {
            videoView.pause();
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        if (videoView != null && !videoView.isPlaying() && videoView.getCurrentPosition() > 0) {
            videoView.start();
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (videoView != null) {
            videoView.stopPlayback();
        }
    }
    
    public static Intent createIntent(Context context, String mediaUrl, String mediaType) {
        Intent intent = new Intent(context, MediaViewerActivity.class);
        intent.putExtra(EXTRA_MEDIA_URL, mediaUrl);
        intent.putExtra(EXTRA_MEDIA_TYPE, mediaType);
        return intent;
    }
}

