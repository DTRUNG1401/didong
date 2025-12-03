package com.example.friendzy.adapters;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.squareup.picasso.Picasso;
import java.util.ArrayList;
import java.util.List;

public class MediaPreviewAdapter extends RecyclerView.Adapter<MediaPreviewAdapter.MediaViewHolder> {
    
    private List<MediaItem> mediaItems = new ArrayList<>();
    private OnMediaRemoveListener removeListener;
    
    public interface OnMediaRemoveListener {
        void onMediaRemove(int position);
    }
    
    public static class MediaItem {
        public Uri uri;
        public boolean isVideo;
        
        public MediaItem(Uri uri, boolean isVideo) {
            this.uri = uri;
            this.isVideo = isVideo;
        }
    }
    
    public MediaPreviewAdapter(OnMediaRemoveListener listener) {
        this.removeListener = listener;
    }
    
    public void setMediaItems(List<MediaItem> items) {
        this.mediaItems = items;
        notifyDataSetChanged();
    }
    
    public void addMediaItem(MediaItem item) {
        this.mediaItems.add(item);
        notifyItemInserted(mediaItems.size() - 1);
    }
    
    public void removeMediaItem(int position) {
        if (position >= 0 && position < mediaItems.size()) {
            mediaItems.remove(position);
            notifyItemRemoved(position);
        }
    }
    
    public List<MediaItem> getMediaItems() {
        return mediaItems;
    }
    
    @NonNull
    @Override
    public MediaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_media_preview, parent, false);
        return new MediaViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull MediaViewHolder holder, int position) {
        MediaItem item = mediaItems.get(position);
        
        // Load image
        Picasso.get()
                .load(item.uri)
                .fit()
                .centerCrop()
                .into(holder.mediaPreview);
        
        // Show video icon if it's a video
        holder.videoPlayIcon.setVisibility(item.isVideo ? View.VISIBLE : View.GONE);
        
        // Remove button
        holder.removeButton.setOnClickListener(v -> {
            if (removeListener != null) {
                removeListener.onMediaRemove(holder.getAdapterPosition());
            }
        });
    }
    
    @Override
    public int getItemCount() {
        return mediaItems.size();
    }
    
    static class MediaViewHolder extends RecyclerView.ViewHolder {
        ImageView mediaPreview;
        ImageView videoPlayIcon;
        FloatingActionButton removeButton;
        
        MediaViewHolder(@NonNull View itemView) {
            super(itemView);
            mediaPreview = itemView.findViewById(R.id.mediaPreview);
            videoPlayIcon = itemView.findViewById(R.id.videoPlayIcon);
            removeButton = itemView.findViewById(R.id.removeButton);
        }
    }
}
