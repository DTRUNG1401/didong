package com.example.friendzy.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.models.Post;
import com.squareup.picasso.Picasso;
import java.util.ArrayList;
import java.util.List;

public class PostGridAdapter extends RecyclerView.Adapter<PostGridAdapter.PostGridViewHolder> {
    
    private List<Post> posts;
    private OnPostClickListener listener;
    
    public interface OnPostClickListener {
        void onPostClick(Post post, int position);
    }
    
    public PostGridAdapter(List<Post> posts, OnPostClickListener listener) {
        this.posts = posts != null ? posts : new ArrayList<>();
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public PostGridViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post_grid, parent, false);
        return new PostGridViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull PostGridViewHolder holder, int position) {
        Post post = posts.get(position);
        holder.bind(post);
    }
    
    @Override
    public int getItemCount() {
        return posts != null ? posts.size() : 0;
    }
    
    public void updatePosts(List<Post> newPosts) {
        this.posts = newPosts != null ? newPosts : new ArrayList<>();
        notifyDataSetChanged();
    }
    
    public void addPosts(List<Post> newPosts) {
        if (newPosts != null && !newPosts.isEmpty()) {
            int startPosition = posts.size();
            posts.addAll(newPosts);
            notifyItemRangeInserted(startPosition, newPosts.size());
        }
    }
    
    public void clear() {
        int size = posts.size();
        posts.clear();
        notifyItemRangeRemoved(0, size);
    }
    
    class PostGridViewHolder extends RecyclerView.ViewHolder {
        private ImageView ivPostImage;
        
        public PostGridViewHolder(@NonNull View itemView) {
            super(itemView);
            ivPostImage = itemView.findViewById(R.id.ivPostImage);
            
            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onPostClick(posts.get(position), position);
                }
            });
        }
        
        public void bind(Post post) {
            // Load first image or video thumbnail
            if (post.hasImages() && post.getImageUrls() != null && !post.getImageUrls().isEmpty()) {
                String imageUrl = post.getImageUrls().get(0);
                Picasso.get()
                        .load(imageUrl)
                        .placeholder(R.drawable.ic_launcher_foreground)
                        .error(R.drawable.ic_launcher_foreground)
                        .fit()
                        .centerCrop()
                        .into(ivPostImage);
            } else if (post.getVideoUrl() != null && !post.getVideoUrl().isEmpty()) {
                // TODO: Load video thumbnail when video support is added
                ivPostImage.setImageResource(R.drawable.ic_launcher_foreground);
            } else {
                ivPostImage.setImageResource(R.drawable.ic_launcher_foreground);
            }
        }
    }
}

