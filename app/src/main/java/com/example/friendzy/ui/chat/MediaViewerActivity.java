package com.example.friendzy.ui.chat;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.ProgressBar;
import androidx.appcompat.app.AppCompatActivity;
import com.example.friendzy.R;
import com.squareup.picasso.Picasso;
import com.example.friendzy.utils.VideoPlayerManager;

import androidx.annotation.NonNull;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.ui.PlayerView;

public class MediaViewerActivity extends AppCompatActivity {
    private static final String EXTRA_MEDIA_URL = "media_url";
    private static final String EXTRA_MEDIA_TYPE = "media_type"; // "image" or "video"
    
    private ImageView ivMedia;
    private PlayerView playerView;
    private ExoPlayer exoPlayer;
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
        playerView = findViewById(R.id.playerView);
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
            playerView.setVisibility(View.VISIBLE);
            
            progressBar.setVisibility(View.VISIBLE);
            
            try {
                Uri videoUri = Uri.parse(mediaUrl);
                
                if (exoPlayer != null) {
                    exoPlayer.release();
                }
                exoPlayer = VideoPlayerManager.createPlayer(this);
                playerView.setPlayer(exoPlayer);
                MediaSource mediaSource = VideoPlayerManager.buildMediaSource(this, videoUri);
                exoPlayer.setMediaSource(mediaSource);
                exoPlayer.prepare();
                exoPlayer.setRepeatMode(Player.REPEAT_MODE_OFF);

                exoPlayer.addListener(new Player.Listener() {
                    @Override
                    public void onPlaybackStateChanged(int playbackState) {
                        if (playbackState == Player.STATE_READY) {
                            progressBar.setVisibility(View.GONE);
                        }
                    }

                    @Override
                    public void onPlayerError(@NonNull androidx.media3.common.PlaybackException error) {
                        progressBar.setVisibility(View.GONE);
                        android.util.Log.e("MediaViewer", "Video error: " + error.getMessage());
                        android.widget.Toast.makeText(MediaViewerActivity.this, "Error playing video", android.widget.Toast.LENGTH_SHORT).show();
                    }
                });

                exoPlayer.play();
                
                playerView.setOnClickListener(v -> {
                    if (exoPlayer != null) {
                        if (exoPlayer.isPlaying()) {
                            exoPlayer.pause();
                        } else {
                            if (exoPlayer.getCurrentPosition() > 0) {
                                exoPlayer.play();
                            } else {
                                exoPlayer.seekTo(0);
                                exoPlayer.play();
                            }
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
            playerView.setVisibility(View.GONE);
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
        if (exoPlayer != null && exoPlayer.isPlaying()) {
            exoPlayer.pause();
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        if (exoPlayer != null && !exoPlayer.isPlaying() && exoPlayer.getCurrentPosition() > 0) {
            exoPlayer.play();
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (exoPlayer != null) {
            exoPlayer.release();
            exoPlayer = null;
        }
    }
    
    public static Intent createIntent(Context context, String mediaUrl, String mediaType) {
        Intent intent = new Intent(context, MediaViewerActivity.class);
        intent.putExtra(EXTRA_MEDIA_URL, mediaUrl);
        intent.putExtra(EXTRA_MEDIA_TYPE, mediaType);
        return intent;
    }
}

