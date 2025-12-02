package com.example.friendzy.adapters;

import android.content.Context;
import android.text.format.DateUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.models.Comment;
import com.google.firebase.Timestamp;
import com.squareup.picasso.Picasso;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter cho danh sách comments
 */
public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.CommentViewHolder> {
    private static final String TAG = "CommentAdapter";
    
    private List<Comment> comments;
    private CommentInteractionListener listener;
    private Context context;
    private boolean isReplyAdapter; // Flag to indicate if this is a reply adapter
    
    public CommentAdapter(List<Comment> comments, CommentInteractionListener listener) {
        this(comments, listener, false);
    }
    
    public CommentAdapter(List<Comment> comments, CommentInteractionListener listener, boolean isReplyAdapter) {
        this.comments = comments != null ? comments : new ArrayList<>();
        this.listener = listener;
        this.isReplyAdapter = isReplyAdapter;
    }
    
    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.item_comment, parent, false);
        return new CommentViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        Comment comment = comments.get(position);
        holder.bind(comment);
    }
    
    @Override
    public int getItemCount() {
        return comments.size();
    }
    
    public void updateComments(List<Comment> newComments) {
        this.comments = newComments != null ? newComments : new ArrayList<>();
        notifyDataSetChanged();
    }
    
    public void addComment(Comment comment) {
        if (comments == null) {
            comments = new ArrayList<>();
        }
        comments.add(comment);
        notifyItemInserted(comments.size() - 1);
    }
    
    public void updateComment(int position, Comment comment) {
        if (position >= 0 && position < comments.size()) {
            comments.set(position, comment);
            notifyItemChanged(position);
        }
    }
    
    class CommentViewHolder extends RecyclerView.ViewHolder {
        private com.google.android.material.imageview.ShapeableImageView ivAvatar;
        private TextView tvUsername;
        private TextView tvCommentText;
        private TextView tvTime;
        private TextView tvLikeCount;
        private TextView tvReply;
        private TextView tvViewReplies;
        private ImageButton btnLike;
        private RecyclerView rvReplies;
        private CommentAdapter repliesAdapter;
        
        public CommentViewHolder(@NonNull View itemView) {
            super(itemView);
            
            ivAvatar = itemView.findViewById(R.id.ivAvatar);
            tvUsername = itemView.findViewById(R.id.tvUsername);
            tvCommentText = itemView.findViewById(R.id.tvCommentText);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvLikeCount = itemView.findViewById(R.id.tvLikeCount);
            tvReply = itemView.findViewById(R.id.tvReply);
            tvViewReplies = itemView.findViewById(R.id.tvViewReplies);
            btnLike = itemView.findViewById(R.id.btnLike);
            rvReplies = itemView.findViewById(R.id.rvReplies);
            
            // Setup replies RecyclerView
            rvReplies.setLayoutManager(new LinearLayoutManager(itemView.getContext()));
            repliesAdapter = new CommentAdapter(new ArrayList<>(), listener, true); // true = isReplyAdapter
            rvReplies.setAdapter(repliesAdapter);
            rvReplies.setNestedScrollingEnabled(false);
        }
        
        public void bind(Comment comment) {
            if (comment == null) {
                return;
            }
            
            // Add very small indent for nested replies (8dp)
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) itemView.getLayoutParams();
            if (isReplyAdapter) {
                // Nested reply - add very small left margin (8dp)
                params.leftMargin = (int) (8 * itemView.getContext().getResources().getDisplayMetrics().density);
            } else {
                params.leftMargin = 0;
            }
            itemView.setLayoutParams(params);
            
            // Username - for nested replies, show "username trả lời parent_username"
            if (isReplyAdapter && comment.getParentUsername() != null && !comment.getParentUsername().isEmpty()) {
                // Format: "username trả lời parent_username"
                String usernameText = context.getString(R.string.reply_to, 
                    comment.getUsername(), comment.getParentUsername());
                tvUsername.setText(usernameText);
            } else {
                // Normal comment - just show username
                tvUsername.setText(comment.getUsername() != null ? comment.getUsername() : 
                    context.getString(R.string.unknown_user));
            }
            
            // Comment text - always show the actual comment content
            String commentText = comment.getText() != null ? comment.getText() : "";
            Log.d(TAG, "Comment text: '" + commentText + "' for comment by " + comment.getUsername());
            tvCommentText.setText(commentText);
            
            // Make sure text view is visible
            if (tvCommentText != null) {
                tvCommentText.setVisibility(View.VISIBLE);
            }
            
            // Time
            if (comment.getCreatedAt() != null) {
                String timeAgo = getTimeAgo(comment.getCreatedAt());
                tvTime.setText(timeAgo);
            } else {
                tvTime.setText("");
            }
            
            // Avatar
            if (comment.getUserAvatarUrl() != null && !comment.getUserAvatarUrl().isEmpty()) {
                Picasso.get()
                        .load(comment.getUserAvatarUrl())
                        .placeholder(R.drawable.ic_launcher_foreground)
                        .error(R.drawable.ic_launcher_foreground)
                        .into(ivAvatar);
            } else {
                ivAvatar.setImageResource(R.drawable.ic_launcher_foreground);
            }
            
            // Avatar click - navigate to profile
            ivAvatar.setOnClickListener(v -> {
                if (listener != null && comment.getUserId() != null) {
                    listener.onUserClick(comment.getUserId());
                }
            });
            
            // Username click - navigate to profile
            tvUsername.setOnClickListener(v -> {
                if (listener != null && comment.getUserId() != null) {
                    listener.onUserClick(comment.getUserId());
                }
            });
            
            // Like count
            bindLikeState(comment);
            
            // Like button with optimistic UI update that works for both comments and replies
            btnLike.setOnClickListener(v -> {
                if (listener == null || comment.getCommentId() == null) {
                    return;
                }
                
                boolean currentlyLiked = comment.isLiked();
                
                // Optimistic update on the local comment model
                comment.setLiked(!currentlyLiked);
                comment.setLikeCount(currentlyLiked 
                        ? Math.max(0, comment.getLikeCount() - 1) 
                        : comment.getLikeCount() + 1);
                
                // Refresh this item UI (works for both main list and replies list)
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    notifyItemChanged(pos);
                } else {
                    // Fallback: full refresh if position is invalid
                    notifyDataSetChanged();
                }
                
                // Notify listener so repository can perform Firestore like/unlike
                listener.onLikeClick(comment, currentlyLiked);
            });
            
            // Reply button - show for all comments (allow nested replies)
            tvReply.setVisibility(View.VISIBLE);
            tvReply.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onReplyClick(comment);
                }
            });
            
            // View replies - only show for top-level comments with replies
            if (!isReplyAdapter && comment.getReplyCount() > 0) {
                tvViewReplies.setVisibility(View.VISIBLE);
                String repliesText = comment.getReplyCount() == 1 
                    ? context.getString(R.string.view_one_reply)
                    : context.getString(R.string.view_replies, comment.getReplyCount());
                tvViewReplies.setText(repliesText);
                
                tvViewReplies.setOnClickListener(v -> {
                    if (rvReplies.getVisibility() == View.VISIBLE) {
                        // Collapse replies
                        rvReplies.setVisibility(View.GONE);
                        tvViewReplies.setText(repliesText);
                    } else {
                        // Expand and load replies
                        loadReplies(comment);
                    }
                });
            } else {
                tvViewReplies.setVisibility(View.GONE);
                rvReplies.setVisibility(View.GONE);
            }
        }
        
        private void loadReplies(Comment comment) {
            if (listener == null || comment.getCommentId() == null) {
                return;
            }
            
            // Show loading state
            tvViewReplies.setText(context.getString(R.string.loading_replies));
            
            // Load replies through listener
            listener.onLoadReplies(comment, new ReplyLoadCallback() {
                @Override
                public void onRepliesLoaded(List<Comment> replies) {
                    if (replies != null && !replies.isEmpty()) {
                        repliesAdapter.updateComments(replies);
                        rvReplies.setVisibility(View.VISIBLE);
                        tvViewReplies.setText(context.getString(R.string.hide_replies));
                    } else {
                        tvViewReplies.setText(context.getString(R.string.no_replies));
                    }
                }
                
                @Override
                public void onError(String error) {
                    tvViewReplies.setText(context.getString(R.string.failed_load_replies));
                }
            });
        }
        
        private void bindLikeState(Comment comment) {
            // Like count text
            if (comment.getLikeCount() > 0) {
                tvLikeCount.setVisibility(View.VISIBLE);
                String likeText = comment.getLikeCount() + " " + 
                    (comment.getLikeCount() == 1 ? 
                        context.getString(R.string.like) : 
                        context.getString(R.string.likes));
                tvLikeCount.setText(likeText);
            } else {
                tvLikeCount.setVisibility(View.GONE);
            }
            
            // Like button icon/color
            updateLikeButton(comment.isLiked());
        }
        
        private void updateLikeButton(boolean isLiked) {
            if (isLiked) {
                btnLike.setImageResource(R.drawable.ic_heart_filled);
                btnLike.setColorFilter(ContextCompat.getColor(itemView.getContext(), R.color.error));
            } else {
                btnLike.setImageResource(R.drawable.ic_heart_outline);
                btnLike.setColorFilter(ContextCompat.getColor(itemView.getContext(), R.color.text_secondary));
            }
        }
        
        private String getTimeAgo(Timestamp timestamp) {
            long now = System.currentTimeMillis();
            long time = timestamp.toDate().getTime();
            long diff = now - time;
            
            if (diff < DateUtils.MINUTE_IN_MILLIS) {
                return context.getString(R.string.now);
            } else if (diff < DateUtils.HOUR_IN_MILLIS) {
                long minutes = diff / DateUtils.MINUTE_IN_MILLIS;
                return minutes + "m";
            } else if (diff < DateUtils.DAY_IN_MILLIS) {
                long hours = diff / DateUtils.HOUR_IN_MILLIS;
                return hours + "h";
            } else if (diff < DateUtils.WEEK_IN_MILLIS) {
                long days = diff / DateUtils.DAY_IN_MILLIS;
                return days + "d";
            } else {
                long weeks = diff / DateUtils.WEEK_IN_MILLIS;
                return weeks + "w";
            }
        }
    }
    
    /**
     * Interface cho các interaction với comment
     */
    public interface CommentInteractionListener {
        void onLikeClick(Comment comment, boolean currentlyLiked);
        void onReplyClick(Comment comment);
        void onUserClick(String userId);
        void onLoadReplies(Comment comment, ReplyLoadCallback callback);
    }
    
    /**
     * Callback for loading replies
     */
    public interface ReplyLoadCallback {
        void onRepliesLoaded(List<Comment> replies);
        void onError(String error);
    }
}
