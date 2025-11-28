package com.example.friendzy.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.models.Post;
import com.example.friendzy.ui.profile.ProfileActivity;
import com.squareup.picasso.Picasso;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {
    
    private List<Post> posts;
    private OnPostInteractionListener listener;
    
    public interface OnPostInteractionListener {
        void onLikeClick(Post post, int position);
        void onCommentClick(Post post);
        void onShareClick(Post post);
        void onSaveClick(Post post);
        void onMoreClick(Post post);
        void onUsernameClick(Post post);
        void onAvatarClick(Post post);
    }
    
    public PostAdapter(List<Post> posts, OnPostInteractionListener listener) {
        this.posts = posts;
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post, parent, false);
        return new PostViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        Post post = posts.get(position);
        holder.bind(post);
    }
    
    @Override
    public int getItemCount() {
        return posts != null ? posts.size() : 0;
    }
    
    public void updatePosts(List<Post> newPosts) {
        this.posts = newPosts;
        notifyDataSetChanged();
    }
    
    public void addPosts(List<Post> newPosts) {
        int startPosition = posts.size();
        posts.addAll(newPosts);
        notifyItemRangeInserted(startPosition, newPosts.size());
    }
    
    public void updatePost(int position, Post post) {
        if (position >= 0 && position < posts.size()) {
            posts.set(position, post);
            notifyItemChanged(position);
        }
    }
    
    class PostViewHolder extends RecyclerView.ViewHolder {
        private ImageView ivAvatar, ivPostImage;
        private TextView tvUsername, tvLikesCount, tvCaption, tvCaptionNoImage, tvViewComments, tvTimeAgo;
        private View captionLayoutNoImage, captionLayoutWithImage;
        private ImageButton btnLike, btnComment, btnShare, btnSave, btnMore;
        
        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.ivAvatar);
            ivPostImage = itemView.findViewById(R.id.ivPostImage);
            tvUsername = itemView.findViewById(R.id.tvUsername);
            tvLikesCount = itemView.findViewById(R.id.tvLikesCount);
            tvCaption = itemView.findViewById(R.id.tvCaption);
            tvCaptionNoImage = itemView.findViewById(R.id.tvCaptionNoImage);
            captionLayoutNoImage = itemView.findViewById(R.id.captionLayoutNoImage);
            captionLayoutWithImage = itemView.findViewById(R.id.captionLayoutWithImage);
            tvViewComments = itemView.findViewById(R.id.tvViewComments);
            tvTimeAgo = itemView.findViewById(R.id.tvTimeAgo);
            btnLike = itemView.findViewById(R.id.btnLike);
            btnComment = itemView.findViewById(R.id.btnComment);
            btnShare = itemView.findViewById(R.id.btnShare);
            btnSave = itemView.findViewById(R.id.btnSave);
            btnMore = itemView.findViewById(R.id.btnMore);
        }
        
        public void bind(Post post) {
            // Set username
            tvUsername.setText(post.getUsername());
            
            // Load avatar
            if (post.getUserAvatarUrl() != null && !post.getUserAvatarUrl().isEmpty()) {
                Picasso.get()
                        .load(post.getUserAvatarUrl())
                        .placeholder(R.drawable.ic_launcher_foreground)
                        .error(R.drawable.ic_launcher_foreground)
                        .into(ivAvatar);
            } else {
                ivAvatar.setImageResource(R.drawable.ic_launcher_foreground);
            }
            
            // Load post image with square aspect ratio (Instagram-style)
            boolean hasImage = post.hasImages() && post.getImageUrls().size() > 0;
            if (hasImage) {
                ivPostImage.setVisibility(View.VISIBLE);
                
                // Set square aspect ratio (1:1) for Instagram-style posts
                ivPostImage.post(() -> {
                    int width = ivPostImage.getWidth();
                    if (width > 0) {
                        ViewGroup.LayoutParams params = ivPostImage.getLayoutParams();
                        params.height = width; // Square aspect ratio
                        ivPostImage.setLayoutParams(params);
                    }
                });
                
                Picasso.get()
                        .load(post.getImageUrls().get(0))
                        .placeholder(R.drawable.ic_launcher_foreground)
                        .error(R.drawable.ic_launcher_foreground)
                        .into(ivPostImage);
            } else {
                ivPostImage.setVisibility(View.GONE);
            }
            
            // Set likes count
            long likes = post.getLikeCount();
            if (likes == 0) {
                tvLikesCount.setVisibility(View.GONE);
            } else {
                tvLikesCount.setVisibility(View.VISIBLE);
                tvLikesCount.setText(formatLikes(likes));
            }
            
            // Set caption - show in different position based on whether there's an image
            if (post.getCaption() != null && !post.getCaption().isEmpty()) {
                if (hasImage) {
                    // Has image: show caption below actions
                    captionLayoutNoImage.setVisibility(View.GONE);
                    captionLayoutWithImage.setVisibility(View.VISIBLE);
                    tvCaption.setText(post.getCaption());
                } else {
                    // No image: show caption above actions
                    captionLayoutNoImage.setVisibility(View.VISIBLE);
                    captionLayoutWithImage.setVisibility(View.GONE);
                    tvCaptionNoImage.setText(post.getCaption());
                }
            } else {
                // No caption
                captionLayoutNoImage.setVisibility(View.GONE);
                captionLayoutWithImage.setVisibility(View.GONE);
            }
            
            // Set comments count
            long comments = post.getCommentCount();
            if (comments == 0) {
                tvViewComments.setVisibility(View.GONE);
            } else {
                tvViewComments.setVisibility(View.VISIBLE);
                String commentsText;
                if (comments == 1) {
                    commentsText = itemView.getContext().getString(R.string.view_one_comment);
                } else {
                    commentsText = itemView.getContext().getString(R.string.view_all_comments, comments);
                }
                tvViewComments.setText(commentsText);
            }
            
            // Set time ago
            if (post.getCreatedAt() != null) {
                tvTimeAgo.setText(getTimeAgo(post.getCreatedAt().toDate()));
            }
            
            // Set like button state
            updateLikeButton(post.isLiked());
            
            // Set bookmark button state (default to false, will be updated when save feature is implemented)
            updateBookmarkButton(false);
            
            // Set click listeners
            btnLike.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onLikeClick(post, getAdapterPosition());
                }
            });
            
            btnComment.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onCommentClick(post);
                }
            });
            
            btnShare.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onShareClick(post);
                }
            });
            
            btnSave.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSaveClick(post);
                }
            });
            
            btnMore.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onMoreClick(post);
                }
            });
            
            tvUsername.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onUsernameClick(post);
                }
            });
            
            ivAvatar.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAvatarClick(post);
                }
            });
        }
        
        private void updateLikeButton(boolean isLiked) {
            // Use Instagram-style heart icons
            if (isLiked) {
                btnLike.setImageResource(R.drawable.ic_heart_filled);
                btnLike.clearColorFilter(); // Red color is already in the drawable
            } else {
                btnLike.setImageResource(R.drawable.ic_heart_outline);
                btnLike.setColorFilter(itemView.getContext().getColor(R.color.text_primary));
            }
        }
        
        private void updateBookmarkButton(boolean isSaved) {
            // Use Instagram-style bookmark icons
            if (isSaved) {
                btnSave.setImageResource(R.drawable.ic_bookmark_filled);
            } else {
                btnSave.setImageResource(R.drawable.ic_bookmark_outline);
            }
            btnSave.setColorFilter(itemView.getContext().getColor(R.color.text_primary));
        }
        
        private String formatLikes(long count) {
            if (count == 1) {
                return count + " " + itemView.getContext().getString(R.string.like);
            } else {
                return count + " " + itemView.getContext().getString(R.string.likes);
            }
        }
        
        private String getTimeAgo(Date date) {
            long now = System.currentTimeMillis();
            long diff = now - date.getTime();
            
            long seconds = diff / 1000;
            long minutes = seconds / 60;
            long hours = minutes / 60;
            long days = hours / 24;
            
            if (seconds < 60) {
                return itemView.getContext().getString(R.string.just_now);
            } else if (minutes < 60) {
                if (minutes == 1) {
                    return minutes + " " + itemView.getContext().getString(R.string.minute_ago);
                } else {
                    return minutes + " " + itemView.getContext().getString(R.string.minutes_ago);
                }
            } else if (hours < 24) {
                if (hours == 1) {
                    return hours + " " + itemView.getContext().getString(R.string.hour_ago);
                } else {
                    return hours + " " + itemView.getContext().getString(R.string.hours_ago);
                }
            } else {
                if (days == 1) {
                    return days + " " + itemView.getContext().getString(R.string.day_ago);
                } else {
                    return days + " " + itemView.getContext().getString(R.string.days_ago);
                }
            }
        }
    }
}

