package com.example.friendzy.adapters;

import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.media3.common.util.UnstableApi;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.models.Comment;
import com.example.friendzy.models.Post;
import com.example.friendzy.utils.VideoPlayerManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.squareup.picasso.Picasso;
import com.example.friendzy.utils.ImageLoader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.ui.PlayerView;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {
    
    private static final String TAG = "PostAdapter";
    
    private List<Post> posts;
    private OnPostInteractionListener listener;
    private Map<String, Boolean> expandedComments = new HashMap<>(); // Track which posts have expanded comments
    private Map<String, List<Comment>> commentsCache = new HashMap<>(); // Cache comments
    
    // Video playback management - only one video plays at a time
    private PostViewHolder currentlyPlayingHolder = null;
    
    public interface OnPostInteractionListener {
        void onLikeClick(Post post, int position);
        void onCommentClick(Post post);
        void onShareClick(Post post);
        void onSaveClick(Post post);
        void onMoreClick(Post post);
        void onEditClick(Post post, int position);
        void onDeleteClick(Post post, int position);
        void onUsernameClick(Post post);
        void onAvatarClick(Post post);
        void onPostClick(Post post); // Click on post to view details
        void onLoadComments(Post post, CommentLoadCallback callback);
        void onSendComment(Post post, String commentText, String parentCommentId, CommentSendCallback callback);
        void onLoadReplies(Comment comment, CommentAdapter.ReplyLoadCallback callback);
    }
    
    public interface CommentLoadCallback {
        void onCommentsLoaded(List<Comment> comments);
        void onError(String error);
    }
    
    public interface CommentSendCallback {
        void onCommentSent();
        void onError(String error);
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
        holder.bind(post, this, listener, expandedComments, commentsCache);
    }
    
    @Override
    public void onViewRecycled(@NonNull PostViewHolder holder) {
        super.onViewRecycled(holder);
        // Stop video when view is recycled
        if (currentlyPlayingHolder == holder) {
            currentlyPlayingHolder = null;
        }
        holder.stopVideo();
    }
    
    /**
     * Stop currently playing video and play a new one
     */
    public void playVideo(PostViewHolder holder) {
        if (currentlyPlayingHolder == holder) {
            // Already playing this video
            return;
        }
        
        // Stop currently playing video
        if (currentlyPlayingHolder != null) {
            currentlyPlayingHolder.pauseVideo();
        }
        
        // Play new video
        currentlyPlayingHolder = holder;
        holder.playVideo();
    }
    
    /**
     * Pause currently playing video
     */
    public void pauseCurrentVideo() {
        if (currentlyPlayingHolder != null) {
            currentlyPlayingHolder.pauseVideo();
            currentlyPlayingHolder = null;
        }
    }
    
    /**
     * Get currently playing holder
     */
    public PostViewHolder getCurrentlyPlayingHolder() {
        return currentlyPlayingHolder;
    }
    
    public void onVideoVisibilityChanged(int position) {
        if (position >= 0 && position < posts.size()) {
            Post post = posts.get(position);
            if (post.hasVideo()) {
                // Find the view holder for this position
                // This will be called from scroll listener
            }
        }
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
    
    public static class PostViewHolder extends RecyclerView.ViewHolder {
        private ImageView ivAvatar, ivPostImage, ivPlayButton;
        private PlayerView playerView;
        private ExoPlayer exoPlayer;
        private androidx.viewpager2.widget.ViewPager2 mediaViewPager;
        private TextView tvUsername, tvLikesCount, tvCaption, tvCaptionNoImage, tvViewComments, tvTimeAgo, tvMediaIndicator;
        private View captionLayoutNoImage, captionLayoutWithImage, mediaContainer;
        private ImageButton btnLike, btnComment, btnShare, btnSave, btnMore;
        private Post currentPost;
        private boolean isVideoPlaying = false;
        private PostMediaAdapter mediaAdapter;
        
        // Comment section views
        private View commentSection;
        private RecyclerView rvComments;
        private TextView tvNoComments;
        private ProgressBar pbComments;
        private TextInputEditText etComment;
        private MaterialButton btnSendComment;
        private View replyIndicator;
        private TextView tvReplyingTo;
        private ImageButton btnCancelReply;
        private Comment replyingToComment; // Track which comment we're replying to
        
        // References to adapter data
        private PostAdapter adapter;
        private OnPostInteractionListener listener;
        private Map<String, Boolean> expandedComments;
        private Map<String, List<Comment>> commentsCache;
        
        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.ivAvatar);
            ivPostImage = itemView.findViewById(R.id.ivPostImage);
            playerView = itemView.findViewById(R.id.playerView);
            ivPlayButton = itemView.findViewById(R.id.ivPlayButton);
            mediaContainer = itemView.findViewById(R.id.mediaContainer);
            mediaViewPager = itemView.findViewById(R.id.mediaViewPager);
            tvMediaIndicator = itemView.findViewById(R.id.tvMediaIndicator);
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
            
            // Setup media adapter
            mediaAdapter = new PostMediaAdapter();
            if (mediaViewPager != null) {
                mediaViewPager.setAdapter(mediaAdapter);
            }
            
            // Comment section
            commentSection = itemView.findViewById(R.id.commentSection);
            rvComments = itemView.findViewById(R.id.rvComments);
            tvNoComments = itemView.findViewById(R.id.tvNoComments);
            pbComments = itemView.findViewById(R.id.pbComments);
            etComment = itemView.findViewById(R.id.etComment);
            btnSendComment = itemView.findViewById(R.id.btnSendComment);
            replyIndicator = itemView.findViewById(R.id.replyIndicator);
            tvReplyingTo = itemView.findViewById(R.id.tvReplyingTo);
            btnCancelReply = itemView.findViewById(R.id.btnCancelReply);
        }
        
        public void bind(Post post, PostAdapter adapter, OnPostInteractionListener listener, Map<String, Boolean> expandedComments, Map<String, List<Comment>> commentsCache) {
            // Store references
            this.adapter = adapter;
            this.listener = listener;
            this.expandedComments = expandedComments;
            this.commentsCache = commentsCache;
            
            // Set username
            tvUsername.setText(post.getUsername());
            
            // Load avatar with optimization - fetch latest from user profile
            Log.d(TAG, "Post by " + post.getUsername() + ", avatar URL: " + post.getUserAvatarUrl());
            com.example.friendzy.utils.AvatarCache.loadUserAvatar(
                post.getUserId(), 
                post.getUserAvatarUrl(), 
                ivAvatar
            );
            
            // Load post media (image or video) - fit to content
            boolean hasImage = post.hasImages() && post.getImageUrls().size() > 0;
            boolean hasVideo = post.hasVideo() && post.getVideoUrl() != null && !post.getVideoUrl().isEmpty();
            List<String> videoUrls = post.getVideoUrls();
            boolean hasMultipleVideos = videoUrls != null && videoUrls.size() > 1;
            
            // Check if post has multiple media items
            int mediaCount = 0;
            if (hasImage) mediaCount += post.getImageUrls().size();
            if (hasVideo) mediaCount += (hasMultipleVideos ? videoUrls.size() : 1);
            final int totalMedia = mediaCount;
            
            if (totalMedia > 1) {
                // Multiple media - use ViewPager
                mediaContainer.setVisibility(View.VISIBLE);
                ivPostImage.setVisibility(View.GONE);
                ivPlayButton.setVisibility(View.GONE);
                if (playerView != null) {
                    playerView.setVisibility(View.GONE);
                }
                if (mediaViewPager != null) {
                    mediaViewPager.setVisibility(View.VISIBLE);
                    mediaAdapter.setAllMedia(
                        hasImage ? post.getImageUrls() : null,
                        hasMultipleVideos ? videoUrls : (hasVideo ? java.util.Arrays.asList(post.getVideoUrl()) : null)
                    );
                    
                    // Show indicator
                    if (tvMediaIndicator != null) {
                        tvMediaIndicator.setVisibility(View.VISIBLE);
                        tvMediaIndicator.setText("1/" + totalMedia);
                        
                        // Update indicator on page change
                        mediaViewPager.registerOnPageChangeCallback(new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
                            @Override
                            public void onPageSelected(int position) {
                                tvMediaIndicator.setText((position + 1) + "/" + totalMedia);
                            }
                        });
                    }
                }
            } else if (hasImage) {
                // Single image - use ImageView
                mediaContainer.setVisibility(View.VISIBLE);
                ivPostImage.setVisibility(View.VISIBLE);
                ivPlayButton.setVisibility(View.GONE);
                if (playerView != null) {
                    playerView.setVisibility(View.GONE);
                }
                if (mediaViewPager != null) {
                    mediaViewPager.setVisibility(View.GONE);
                }
                if (tvMediaIndicator != null) {
                    tvMediaIndicator.setVisibility(View.GONE);
                }
                
                // Reset to wrap_content to fit image naturally
                ViewGroup.LayoutParams params = ivPostImage.getLayoutParams();
                params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                ivPostImage.setLayoutParams(params);
                
                ImageLoader.loadPostImage(post.getImageUrls().get(0), ivPostImage);
                
                // Click on image to view post details
                ivPostImage.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onPostClick(post);
                    }
                });
            } else if (hasVideo) {
                // Single video - use existing video logic
                mediaContainer.setVisibility(View.VISIBLE);
                if (mediaViewPager != null) {
                    mediaViewPager.setVisibility(View.GONE);
                }
                if (tvMediaIndicator != null) {
                    tvMediaIndicator.setVisibility(View.GONE);
                }
                currentPost = post;
                
                // Show thumbnail instead of video player initially
                ivPostImage.setVisibility(View.VISIBLE);
                ivPlayButton.setVisibility(View.VISIBLE);
                if (playerView != null) {
                    playerView.setVisibility(View.GONE);
                }
                
                // Load video thumbnail (first frame or custom thumbnail)
                if (post.getVideoThumbnailUrl() != null && !post.getVideoThumbnailUrl().isEmpty()) {
                    // Use custom thumbnail if available
                    Picasso.get()
                            .load(post.getVideoThumbnailUrl())
                            .placeholder(R.drawable.ic_launcher_foreground)
                            .error(R.drawable.ic_launcher_foreground)
                            .into(ivPostImage);
                } else {
                    // Use placeholder for video (black background with play icon overlay)
                    ivPostImage.setImageResource(R.drawable.ic_launcher_foreground);
                }
                
                // Click play button to start video
                ivPlayButton.setOnClickListener(v -> {
                    ivPostImage.setVisibility(View.GONE);
                    ivPlayButton.setVisibility(View.GONE);
                    if (playerView != null) {
                        playerView.setVisibility(View.VISIBLE);
                        // Notify adapter that this video is now playing
                        adapter.playVideo(this);
                        setupPlayerAndPlay(post);
                    }
                });
                
                // Click thumbnail to start video
                ivPostImage.setOnClickListener(v -> {
                    ivPostImage.setVisibility(View.GONE);
                    ivPlayButton.setVisibility(View.GONE);
                    if (playerView != null) {
                        playerView.setVisibility(View.VISIBLE);
                        // Notify adapter that this video is now playing
                        adapter.playVideo(this);
                        setupPlayerAndPlay(post);
                    }
                });
            } else {
                // No media - hide container completely
                mediaContainer.setVisibility(View.GONE);
                ivPostImage.setVisibility(View.GONE);
                ivPlayButton.setVisibility(View.GONE);
                if (playerView != null) {
                    playerView.setVisibility(View.GONE);
                }
            }
            
            // Set likes count
            long likes = post.getLikeCount();
            if (likes == 0) {
                tvLikesCount.setVisibility(View.GONE);
            } else {
                tvLikesCount.setVisibility(View.VISIBLE);
                tvLikesCount.setText(formatLikes(likes));
            }
            
            // Set caption - show in different position based on whether there's media
            if (post.getCaption() != null && !post.getCaption().isEmpty()) {
                if (hasImage || hasVideo) {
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
            
            // Set bookmark button state
            updateBookmarkButton(post.isSaved());
            
            // Set click listeners
            btnLike.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onLikeClick(post, getAdapterPosition());
                }
            });
            
            btnComment.setOnClickListener(v -> {
                toggleCommentSection(post);
            });
            
            tvViewComments.setOnClickListener(v -> {
                toggleCommentSection(post);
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
                    showPostOptionsMenu(v, post);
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
            
            // Setup comment section
            setupCommentSection(post);
        }
        
        private void setupCommentSection(Post post) {
            // Check if comment section should be expanded
            boolean isExpanded = expandedComments.containsKey(post.getPostId()) && 
                                expandedComments.get(post.getPostId());
            commentSection.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
            
            if (isExpanded) {
                loadCommentsForPost(post);
            }
            
            // Clear previous listeners to avoid duplicates
            etComment.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    btnSendComment.setEnabled(s != null && s.toString().trim().length() > 0);
                }
                
                @Override
                public void afterTextChanged(Editable s) {}
            });
            
            // Remove previous click listener and set new one
            btnSendComment.setOnClickListener(null);
            btnSendComment.setOnClickListener(v -> {
                String commentText = etComment.getText() != null ? etComment.getText().toString().trim() : "";
                if (commentText.isEmpty() || listener == null) {
                    return;
                }
                
                btnSendComment.setEnabled(false);
                String parentCommentId = replyingToComment != null ? replyingToComment.getCommentId() : null;
                
                listener.onSendComment(post, commentText, parentCommentId, new CommentSendCallback() {
                    @Override
                    public void onCommentSent() {
                        etComment.setText("");
                        btnSendComment.setEnabled(false);
                        cancelReply();
                        // Clear cache and reload comments
                        commentsCache.remove(post.getPostId());
                        loadCommentsForPost(post);
                        
                        // Update comment count
                        post.setCommentCount(post.getCommentCount() + 1);
                        adapter.notifyItemChanged(getAdapterPosition());
                    }
                    
                    @Override
                    public void onError(String error) {
                        btnSendComment.setEnabled(true);
                    }
                });
            });
            
            // Cancel reply button
            if (btnCancelReply != null) {
                btnCancelReply.setOnClickListener(v -> cancelReply());
            }
        }
        
        private void cancelReply() {
            replyingToComment = null;
            if (replyIndicator != null) {
                replyIndicator.setVisibility(View.GONE);
            }
        }
        
        private void startReplyMode(Comment comment) {
            replyingToComment = comment;
            if (replyIndicator != null && tvReplyingTo != null) {
                replyIndicator.setVisibility(View.VISIBLE);
                tvReplyingTo.setText("Replying to @" + (comment.getUsername() != null ? comment.getUsername() : "user"));
            }
            if (etComment != null) {
                etComment.requestFocus();
            }
        }
        
        private void toggleCommentSection(Post post) {
            boolean isExpanded = expandedComments.containsKey(post.getPostId()) && 
                                expandedComments.get(post.getPostId());
            
            expandedComments.put(post.getPostId(), !isExpanded);
            
            if (!isExpanded) {
                // Expanding - show and load comments
                commentSection.setVisibility(View.VISIBLE);
                loadCommentsForPost(post);
            } else {
                // Collapsing - hide
                commentSection.setVisibility(View.GONE);
            }
        }
        
        private void loadCommentsForPost(Post post) {
            if (listener == null) return;
            
            // Check cache first
            if (commentsCache.containsKey(post.getPostId())) {
                List<Comment> cachedComments = commentsCache.get(post.getPostId());
                displayComments(cachedComments);
                return;
            }
            
            // Show loading
            pbComments.setVisibility(View.VISIBLE);
            rvComments.setVisibility(View.GONE);
            tvNoComments.setVisibility(View.GONE);
            
            listener.onLoadComments(post, new CommentLoadCallback() {
                @Override
                public void onCommentsLoaded(List<Comment> comments) {
                    pbComments.setVisibility(View.GONE);
                    commentsCache.put(post.getPostId(), comments);
                    displayComments(comments);
                }
                
                @Override
                public void onError(String error) {
                    pbComments.setVisibility(View.GONE);
                    tvNoComments.setVisibility(View.VISIBLE);
                    tvNoComments.setText("Failed to load comments");
                }
            });
        }
        
        private void displayComments(List<Comment> comments) {
            if (comments == null || comments.isEmpty()) {
                rvComments.setVisibility(View.GONE);
                tvNoComments.setVisibility(View.VISIBLE);
            } else {
                rvComments.setVisibility(View.VISIBLE);
                tvNoComments.setVisibility(View.GONE);
                
                // Setup adapter with interaction listener
                CommentAdapter commentAdapter = new CommentAdapter(comments, new CommentAdapter.CommentInteractionListener() {
                    @Override
                    public void onLikeClick(Comment comment, boolean currentlyLiked) {
                        // TODO: If needed, delegate comment like handling from feed level
                    }
                    
                    @Override
                    public void onReplyClick(Comment comment) {
                        startReplyMode(comment);
                    }
                    
                    @Override
                    public void onUserClick(String userId) {
                        // Handle user click - delegate to main listener if needed
                    }
                    
                    @Override
                    public void onLoadReplies(Comment comment, CommentAdapter.ReplyLoadCallback callback) {
                        if (listener != null) {
                            listener.onLoadReplies(comment, callback);
                        }
                    }
                });
                rvComments.setLayoutManager(new LinearLayoutManager(itemView.getContext()));
                rvComments.setAdapter(commentAdapter);
            }
        }

        @OptIn(markerClass = UnstableApi.class)
        private void setupPlayerAndPlay(Post post) {
            if (playerView == null || post.getVideoUrl() == null || post.getVideoUrl().isEmpty()) {
                return;
            }
            
            // Release any previous player
            stopVideo();
            
            // Setup video
            try {
                android.net.Uri videoUri = android.net.Uri.parse(post.getVideoUrl());
                if (exoPlayer == null) {
                    exoPlayer = VideoPlayerManager.createPlayer(itemView.getContext());
                    exoPlayer.setRepeatMode(Player.REPEAT_MODE_ONE);
                    playerView.setPlayer(exoPlayer);
                    
                    // Enable playback controls
                    playerView.setUseController(true);
                    playerView.setControllerShowTimeoutMs(3000); // Hide controls after 3 seconds
                    playerView.setControllerHideOnTouch(false); // Don't hide on touch
                }

                MediaSource mediaSource = VideoPlayerManager.buildMediaSource(itemView.getContext(), videoUri);
                exoPlayer.setMediaSource(mediaSource);
                exoPlayer.prepare();
                
                // Set video height based on 16:9 aspect ratio
                playerView.post(() -> {
                    int width = playerView.getWidth();
                    if (width > 0) {
                        ViewGroup.LayoutParams params = playerView.getLayoutParams();
                        // 16:9 aspect ratio for video
                        params.height = (int) (width * 9.0 / 16.0);
                        playerView.setLayoutParams(params);
                    }
                });
                
                exoPlayer.addListener(new Player.Listener() {
                    @Override
                    public void onPlaybackStateChanged(int playbackState) {
                        if (playbackState == Player.STATE_READY) {
                            // Adjust height based on actual video dimensions
                            androidx.media3.common.VideoSize videoSize = exoPlayer.getVideoSize();
                            if (videoSize.width > 0 && videoSize.height > 0) {
                                int width = playerView.getWidth();
                                if (width > 0) {
                                    ViewGroup.LayoutParams params = playerView.getLayoutParams();
                                    // Calculate height based on video aspect ratio
                                    params.height = (int) (width * videoSize.height / (float) videoSize.width);
                                    // Limit max height
                                    if (params.height > 800) {
                                        params.height = 800;
                                    }
                                    playerView.setLayoutParams(params);
                                }
                            }
                            
                            // Start playing immediately when user clicks
                            playVideo();
                        }
                    }

                    @Override
                    public void onPlayerError(@NonNull androidx.media3.common.PlaybackException error) {
                        android.util.Log.e("PostAdapter", "Video error: " + error.getMessage());
                    }
                });
                
            } catch (Exception e) {
                android.util.Log.e("PostAdapter", "Error setting up video", e);
            }
        }
        
        private boolean isVideoVisible() {
            if (playerView == null) return false;
            
            android.graphics.Rect rect = new android.graphics.Rect();
            boolean isVisible = playerView.getGlobalVisibleRect(rect);
            if (isVisible) {
                // Check if at least 50% of video is visible
                int visibleHeight = rect.bottom - rect.top;
                int totalHeight = playerView.getHeight();
                return totalHeight > 0 && (visibleHeight * 100 / totalHeight) >= 50;
            }
            return false;
        }
        
        public void playVideo() {
            if (exoPlayer != null && currentPost != null && currentPost.hasVideo()) {
                try {
                    if (!exoPlayer.isPlaying()) {
                        exoPlayer.play();
                        isVideoPlaying = true;
                        if (ivPlayButton != null) {
                            ivPlayButton.setVisibility(View.GONE);
                        }
                    }
                } catch (Exception e) {
                    android.util.Log.e("PostAdapter", "Error playing video", e);
                }
            }
        }
        
        public void pauseVideo() {
            if (exoPlayer != null && exoPlayer.isPlaying()) {
                try {
                    exoPlayer.pause();
                    isVideoPlaying = false;
                    if (ivPlayButton != null) {
                        ivPlayButton.setVisibility(View.VISIBLE);
                    }
                } catch (Exception e) {
                    android.util.Log.e("PostAdapter", "Error pausing video", e);
                }
            }
        }
        
        public void stopVideo() {
            if (exoPlayer != null) {
                try {
                    exoPlayer.stop();
                    exoPlayer.release();
                } catch (Exception e) {
                    android.util.Log.e("PostAdapter", "Error releasing player", e);
                }
                exoPlayer = null;
            }
            isVideoPlaying = false;
            if (ivPlayButton != null) {
                ivPlayButton.setVisibility(View.VISIBLE);
            }
        }
        
        public void checkAndPlayVideo() {
            // No auto-play anymore - video only plays when user clicks
            // This method is kept for compatibility but does nothing
            if (currentPost != null && currentPost.hasVideo()) {
                if (!isVideoVisible()) {
                    // Video not visible, pause it if playing
                    if (adapter.getCurrentlyPlayingHolder() == this) {
                        pauseVideo();
                    }
                }
            }
        }
        
        /**
         * Check if this video is visible enough to be considered for playback
         */
        public boolean isVideoVisibleEnough() {
            if (playerView == null || currentPost == null || !currentPost.hasVideo()) {
                return false;
            }
            return isVideoVisible();
        }
        
        /**
         * Get the visibility percentage of this video
         */
        public int getVideoVisibilityPercentage() {
            if (playerView == null) return 0;
            
            android.graphics.Rect rect = new android.graphics.Rect();
            boolean isVisible = playerView.getGlobalVisibleRect(rect);
            if (isVisible) {
                int visibleHeight = rect.bottom - rect.top;
                int totalHeight = playerView.getHeight();
                if (totalHeight > 0) {
                    return (visibleHeight * 100 / totalHeight);
                }
            }
            return 0;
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
        
        private void showPostOptionsMenu(View anchor, Post post) {
            android.widget.PopupMenu popupMenu = new android.widget.PopupMenu(itemView.getContext(), anchor);
            
            // Check if this is the current user's post
            String currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null ?
                    com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid() : null;
            boolean isOwnPost = currentUserId != null && currentUserId.equals(post.getUserId());
            
            if (isOwnPost) {
                // Show Edit and Delete options for own posts
                popupMenu.getMenu().add(0, 1, 0, "Edit");
                popupMenu.getMenu().add(0, 2, 1, "Delete");
            } else {
                // Show Report option for other users' posts
                popupMenu.getMenu().add(0, 3, 0, "Report");
            }
            
            popupMenu.setOnMenuItemClickListener(item -> {
                int itemId = item.getItemId();
                if (itemId == 1) {
                    // Edit
                    if (listener != null) {
                        listener.onEditClick(post, getAdapterPosition());
                    }
                    return true;
                } else if (itemId == 2) {
                    // Delete
                    if (listener != null) {
                        listener.onDeleteClick(post, getAdapterPosition());
                    }
                    return true;
                } else if (itemId == 3) {
                    // Report
                    if (listener != null) {
                        listener.onMoreClick(post);
                    }
                    return true;
                }
                return false;
            });
            
            popupMenu.show();
        }
    }
}

