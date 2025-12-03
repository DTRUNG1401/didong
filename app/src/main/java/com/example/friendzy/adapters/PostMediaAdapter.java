package com.example.friendzy.adapters;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.squareup.picasso.Picasso;
import java.util.ArrayList;
import java.util.List;

public class PostMediaAdapter extends RecyclerView.Adapter<PostMediaAdapter.MediaViewHolder> {
    
    private List<String> mediaUrls = new ArrayList<>();
    private List<String> videoUrls = new ArrayList<>();
    
    public void setImageUrls(List<String> urls) {
        this.mediaUrls = new ArrayList<>(urls);
        notifyDataSetChanged();
    }
    
    public void setVideoUrls(List<String> urls) {
        this.videoUrls = new ArrayList<>(urls);
        notifyDataSetChanged();
    }
    
    public void setAllMedia(List<String> images, List<String> videos) {
        this.mediaUrls = new ArrayList<>();
        if (images != null) {
            this.mediaUrls.addAll(images);
        }
        if (videos != null) {
            this.mediaUrls.addAll(videos);
            this.videoUrls = new ArrayList<>(videos);
        }
        notifyDataSetChanged();
    }
    
    @NonNull
    @Override
    public MediaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post_media, parent, false);
        return new MediaViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull MediaViewHolder holder, int position) {
        String url = mediaUrls.get(position);
        boolean isVideo = videoUrls.contains(url);
        
        if (isVideo) {
            // Show video with player
            holder.ivMedia.setVisibility(View.GONE);
            holder.playerView.setVisibility(View.VISIBLE);
            holder.ivPlayButton.setVisibility(View.VISIBLE);
            
            // Setup ExoPlayer
            holder.setupVideoPlayer(url);
            
            // Click play button to start video
            holder.ivPlayButton.setOnClickListener(v -> {
                holder.ivPlayButton.setVisibility(View.GONE);
                if (holder.exoPlayer != null) {
                    holder.exoPlayer.play();
                }
            });
        } else {
            // Show image
            holder.ivMedia.setVisibility(View.VISIBLE);
            holder.playerView.setVisibility(View.GONE);
            holder.ivPlayButton.setVisibility(View.GONE);
            
            // Release video player if exists
            holder.releasePlayer();
            
            Picasso.get()
                    .load(url)
                    .fit()
                    .centerInside()
                    .into(holder.ivMedia);
        }
    }
    
    @Override
    public void onViewRecycled(@NonNull MediaViewHolder holder) {
        super.onViewRecycled(holder);
        holder.releasePlayer();
    }
    
    @Override
    public int getItemCount() {
        return mediaUrls.size();
    }
    
    static class MediaViewHolder extends RecyclerView.ViewHolder {
        ImageView ivMedia;
        ImageView ivPlayButton;
        PlayerView playerView;
        ExoPlayer exoPlayer;
        
        MediaViewHolder(@NonNull View itemView) {
            super(itemView);
            ivMedia = itemView.findViewById(R.id.ivMedia);
            ivPlayButton = itemView.findViewById(R.id.ivPlayButton);
            playerView = itemView.findViewById(R.id.playerView);
        }
        
        void setupVideoPlayer(String videoUrl) {
            releasePlayer();
            
            // Create ExoPlayer
            exoPlayer = new ExoPlayer.Builder(itemView.getContext()).build();
            playerView.setPlayer(exoPlayer);
            
            // Prepare media
            MediaItem mediaItem = MediaItem.fromUri(Uri.parse(videoUrl));
            exoPlayer.setMediaItem(mediaItem);
            exoPlayer.prepare();
            
            // Listen for player state changes
            exoPlayer.addListener(new Player.Listener() {
                @Override
                public void onPlaybackStateChanged(int playbackState) {
                    if (playbackState == Player.STATE_READY) {
                        ivPlayButton.setVisibility(View.GONE);
                    } else if (playbackState == Player.STATE_ENDED) {
                        ivPlayButton.setVisibility(View.VISIBLE);
                        exoPlayer.seekTo(0);
                    }
                }
                
                @Override
                public void onIsPlayingChanged(boolean isPlaying) {
                    ivPlayButton.setVisibility(isPlaying ? View.GONE : View.VISIBLE);
                }
            });
        }
        
        void releasePlayer() {
            if (exoPlayer != null) {
                exoPlayer.release();
                exoPlayer = null;
            }
        }
    }
}
