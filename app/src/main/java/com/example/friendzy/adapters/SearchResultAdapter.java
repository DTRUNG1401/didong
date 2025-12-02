package com.example.friendzy.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.squareup.picasso.Picasso;
import com.example.friendzy.R;
import com.example.friendzy.models.SearchResult;
import com.example.friendzy.models.User;
import com.example.friendzy.models.Post;
import com.example.friendzy.utils.CircleTransform;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter cho Search Results
 */
public class SearchResultAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_USER = 0;
    private static final int TYPE_POST = 1;
    private static final int TYPE_HASHTAG = 2;
    
    private List<SearchResult> results;
    private OnItemClickListener listener;
    
    public interface OnItemClickListener {
        void onUserClick(User user);
        void onPostClick(Post post);
        void onHashtagClick(String hashtag);
    }
    
    public SearchResultAdapter(OnItemClickListener listener) {
        this.results = new ArrayList<>();
        this.listener = listener;
    }
    
    @Override
    public int getItemViewType(int position) {
        SearchResult.Type type = results.get(position).getType();
        switch (type) {
            case USER: return TYPE_USER;
            case POST: return TYPE_POST;
            case HASHTAG: return TYPE_HASHTAG;
            default: return TYPE_USER;
        }
    }
    
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        
        switch (viewType) {
            case TYPE_USER:
                View userView = inflater.inflate(R.layout.item_user_search, parent, false);
                return new UserViewHolder(userView);
            case TYPE_POST:
                View postView = inflater.inflate(R.layout.item_search_post, parent, false);
                return new PostViewHolder(postView);
            case TYPE_HASHTAG:
                View hashtagView = inflater.inflate(R.layout.item_search_hashtag, parent, false);
                return new HashtagViewHolder(hashtagView);
            default:
                View defaultView = inflater.inflate(R.layout.item_user_search, parent, false);
                return new UserViewHolder(defaultView);
        }
    }
    
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        SearchResult result = results.get(position);
        
        if (holder instanceof UserViewHolder) {
            ((UserViewHolder) holder).bind(result.getUser());
        } else if (holder instanceof PostViewHolder) {
            ((PostViewHolder) holder).bind(result.getPost());
        } else if (holder instanceof HashtagViewHolder) {
            ((HashtagViewHolder) holder).bind(result.getHashtag(), result.getPostCount());
        }
    }
    
    @Override
    public int getItemCount() {
        return results.size();
    }
    
    public void setResults(List<SearchResult> results) {
        this.results = results;
        notifyDataSetChanged();
    }
    
    public void clearResults() {
        this.results.clear();
        notifyDataSetChanged();
    }
    
    // User ViewHolder
    class UserViewHolder extends RecyclerView.ViewHolder {
        ImageView avatarImageView;
        TextView usernameTextView;
        TextView displayNameTextView;
        
        UserViewHolder(View itemView) {
            super(itemView);
            avatarImageView = itemView.findViewById(R.id.ivAvatar);
            usernameTextView = itemView.findViewById(R.id.tvUsername);
            displayNameTextView = itemView.findViewById(R.id.tvDisplayName);
        }
        
        void bind(User user) {
            usernameTextView.setText("@" + user.getUsername());
            displayNameTextView.setText(user.getDisplayName());
            
            if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                Picasso.get()
                    .load(user.getAvatarUrl())
                    .placeholder(R.drawable.ic_profile)
                    .transform(new CircleTransform())
                    .into(avatarImageView);
            } else {
                avatarImageView.setImageResource(R.drawable.ic_profile);
            }
            
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onUserClick(user);
                }
            });
        }
    }
    
    // Post ViewHolder
    class PostViewHolder extends RecyclerView.ViewHolder {
        ImageView thumbnailImageView;
        TextView captionTextView;
        TextView usernameTextView;
        
        PostViewHolder(View itemView) {
            super(itemView);
            thumbnailImageView = itemView.findViewById(R.id.thumbnailImageView);
            captionTextView = itemView.findViewById(R.id.captionTextView);
            usernameTextView = itemView.findViewById(R.id.usernameTextView);
        }
        
        void bind(Post post) {
            usernameTextView.setText("@" + post.getUsername());
            captionTextView.setText(post.getCaption());
            
            String imageUrl = null;
            if (post.hasImages() && !post.getImageUrls().isEmpty()) {
                imageUrl = post.getImageUrls().get(0);
            } else if (post.hasVideo()) {
                imageUrl = post.getVideoThumbnailUrl();
            }
            
            if (imageUrl != null && !imageUrl.isEmpty()) {
                Picasso.get()
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_image_placeholder)
                    .fit()
                    .centerCrop()
                    .into(thumbnailImageView);
            } else {
                thumbnailImageView.setImageResource(R.drawable.ic_image_placeholder);
            }
            
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPostClick(post);
                }
            });
        }
    }
    
    // Hashtag ViewHolder
    class HashtagViewHolder extends RecyclerView.ViewHolder {
        TextView hashtagTextView;
        TextView postCountTextView;
        
        HashtagViewHolder(View itemView) {
            super(itemView);
            hashtagTextView = itemView.findViewById(R.id.hashtagTextView);
            postCountTextView = itemView.findViewById(R.id.postCountTextView);
        }
        
        void bind(String hashtag, int postCount) {
            hashtagTextView.setText("#" + hashtag);
            postCountTextView.setText(postCount + " posts");
            
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onHashtagClick(hashtag);
                }
            });
        }
    }
}
