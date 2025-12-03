package com.example.friendzy.ui.post;

import android.content.Context;
import android.content.Intent;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.adapters.CommentAdapter;
import com.example.friendzy.models.Comment;
import com.example.friendzy.models.Post;
import com.example.friendzy.repositories.CommentRepository;
import com.example.friendzy.repositories.PostRepository;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import java.util.ArrayList;
import java.util.List;

public class PostDetailActivity extends AppCompatActivity implements CommentAdapter.CommentInteractionListener {
    private static final String TAG = "PostDetailActivity";
    private static final String EXTRA_POST_ID = "post_id";
    private static final int COMMENTS_LIMIT = 100;
    
    private MaterialToolbar toolbar;
    private RecyclerView rvComments;
    private ProgressBar pbComments;
    private TextView tvNoComments;
    private TextInputEditText etComment;
    private MaterialButton btnSendComment;
    private View replyIndicator;
    private TextView tvReplyingTo;
    private ImageButton btnCancelReply;
    
    private CommentRepository commentRepository;
    private PostRepository postRepository;
    private CommentAdapter commentAdapter;
    private List<Comment> comments;
    
    private String postId;
    private Post currentPost;
    private Comment replyingToComment;
    private ExoPlayer exoPlayer;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_detail);
        
        // Get post ID from intent
        postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId == null || postId.isEmpty()) {
            Toast.makeText(this, R.string.post_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        commentRepository = new CommentRepository();
        postRepository = new PostRepository();
        comments = new ArrayList<>();
        
        initViews();
        setupToolbar();
        setupRecyclerView();
        setupInput();
        
        loadPost();
        loadComments();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        // Use dedicated IDs from activity_post_detail to avoid conflicts with included item_post layout
        rvComments = findViewById(R.id.rvDetailComments);
        pbComments = findViewById(R.id.pbDetailComments);
        tvNoComments = findViewById(R.id.tvDetailNoComments);
        etComment = findViewById(R.id.etDetailComment);
        btnSendComment = findViewById(R.id.btnDetailSendComment);
        replyIndicator = findViewById(R.id.replyIndicatorDetail);
        tvReplyingTo = findViewById(R.id.tvReplyingToDetail);
        btnCancelReply = findViewById(R.id.btnCancelReplyDetail);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }
    
    private void setupRecyclerView() {
        Log.d(TAG, "setupRecyclerView: rvComments = " + (rvComments != null ? "not null" : "NULL"));
        if (rvComments == null) {
            Log.e(TAG, "rvComments is NULL! Cannot setup RecyclerView");
            return;
        }
        
        commentAdapter = new CommentAdapter(comments, this);
        rvComments.setLayoutManager(new LinearLayoutManager(this));
        rvComments.setAdapter(commentAdapter);
        Log.d(TAG, "RecyclerView setup complete with adapter: " + commentAdapter);
    }
    
    private void setupInput() {
        // Enable/disable send button based on text input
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
        
        // Send button click
        btnSendComment.setOnClickListener(v -> sendComment());
        
        // Cancel reply button
        btnCancelReply.setOnClickListener(v -> cancelReply());
    }
    
    private void loadPost() {
        postRepository.getPost(postId)
                .addOnSuccessListener(post -> {
                    if (post != null) {
                        currentPost = post;
                        displayPost(post);
                    } else {
                        Toast.makeText(this, R.string.post_not_found, Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading post", e);
                    Toast.makeText(this, R.string.failed_load_post, Toast.LENGTH_SHORT).show();
                    finish();
                });
    }
    
    private androidx.media3.ui.PlayerView detailVideoView;
    
    private void displayPost(Post post) {
        // Get views from included layout
        View postContent = findViewById(R.id.postContent);
        if (postContent == null) return;
        
        // Find views
        ImageView ivAvatar = postContent.findViewById(R.id.ivAvatar);
        ImageView ivPostImage = postContent.findViewById(R.id.ivPostImage);
        detailVideoView = postContent.findViewById(R.id.playerView);
        ImageView ivPlayButton = postContent.findViewById(R.id.ivPlayButton);
        androidx.viewpager2.widget.ViewPager2 mediaViewPager = postContent.findViewById(R.id.mediaViewPager);
        TextView tvMediaIndicator = postContent.findViewById(R.id.tvMediaIndicator);
        TextView tvUsername = postContent.findViewById(R.id.tvUsername);
        TextView tvLikesCount = postContent.findViewById(R.id.tvLikesCount);
        TextView tvCaption = postContent.findViewById(R.id.tvCaption);
        TextView tvCaptionNoImage = postContent.findViewById(R.id.tvCaptionNoImage);
        View captionLayoutNoImage = postContent.findViewById(R.id.captionLayoutNoImage);
        View captionLayoutWithImage = postContent.findViewById(R.id.captionLayoutWithImage);
        TextView tvTimeAgo = postContent.findViewById(R.id.tvTimeAgo);
        ImageButton btnLike = postContent.findViewById(R.id.btnLike);
        ImageButton btnSave = postContent.findViewById(R.id.btnSave);
        ImageButton btnShare = postContent.findViewById(R.id.btnShare);
        
        // Hide inline comment section from feed card in detail view
        View commentSection = postContent.findViewById(R.id.commentSection);
        if (commentSection != null) commentSection.setVisibility(View.GONE);
        
        // Set username
        if (tvUsername != null) {
            tvUsername.setText(post.getUsername());
        }
        
        // Load avatar
        if (ivAvatar != null && post.getUserAvatarUrl() != null && !post.getUserAvatarUrl().isEmpty()) {
            com.squareup.picasso.Picasso.get()
                    .load(post.getUserAvatarUrl())
                    .placeholder(R.drawable.ic_launcher_foreground)
                    .error(R.drawable.ic_launcher_foreground)
                    .into(ivAvatar);
        }
        
        // Load post media (image or video)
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
            if (ivPostImage != null) ivPostImage.setVisibility(View.GONE);
            if (detailVideoView != null) detailVideoView.setVisibility(View.GONE);
            if (ivPlayButton != null) ivPlayButton.setVisibility(View.GONE);
            
            if (mediaViewPager != null) {
                mediaViewPager.setVisibility(View.VISIBLE);
                
                // Setup adapter
                com.example.friendzy.adapters.PostMediaAdapter mediaAdapter = 
                    new com.example.friendzy.adapters.PostMediaAdapter();
                mediaAdapter.setAllMedia(
                    hasImage ? post.getImageUrls() : null,
                    hasMultipleVideos ? videoUrls : (hasVideo ? java.util.Arrays.asList(post.getVideoUrl()) : null)
                );
                mediaViewPager.setAdapter(mediaAdapter);
                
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
            // Single image
            if (mediaViewPager != null) mediaViewPager.setVisibility(View.GONE);
            if (tvMediaIndicator != null) tvMediaIndicator.setVisibility(View.GONE);
            if (detailVideoView != null) detailVideoView.setVisibility(View.GONE);
            if (ivPlayButton != null) ivPlayButton.setVisibility(View.GONE);
            
            if (ivPostImage != null) {
                ivPostImage.setVisibility(View.VISIBLE);
                com.squareup.picasso.Picasso.get()
                        .load(post.getImageUrls().get(0))
                        .placeholder(R.drawable.ic_launcher_foreground)
                        .error(R.drawable.ic_launcher_foreground)
                        .into(ivPostImage);
            }
        } else if (hasVideo && detailVideoView != null) {
            // Single video
            if (mediaViewPager != null) mediaViewPager.setVisibility(View.GONE);
            if (tvMediaIndicator != null) tvMediaIndicator.setVisibility(View.GONE);
            if (ivPostImage != null) ivPostImage.setVisibility(View.GONE);
            
            detailVideoView.setVisibility(View.VISIBLE);
            if (ivPlayButton != null) ivPlayButton.setVisibility(View.GONE);
            
            // Setup ExoPlayer
            try {
                // Release existing player if any
                if (exoPlayer != null) {
                    exoPlayer.release();
                }
                
                // Create new player
                exoPlayer = new ExoPlayer.Builder(this).build();
                detailVideoView.setPlayer(exoPlayer);
                
                // Enable playback controls
                detailVideoView.setUseController(true);
                detailVideoView.setControllerShowTimeoutMs(3000); // Hide controls after 3 seconds
                detailVideoView.setControllerHideOnTouch(false); // Don't hide on touch
                
                // Prepare media
                MediaItem mediaItem = MediaItem.fromUri(post.getVideoUrl());
                exoPlayer.setMediaItem(mediaItem);
                exoPlayer.prepare();
                
                // Auto-play and loop
                exoPlayer.setPlayWhenReady(true);
                exoPlayer.setRepeatMode(ExoPlayer.REPEAT_MODE_ONE);
                
            } catch (Exception e) {
                Log.e(TAG, "Error setting up video", e);
            }
        } else {
            // No media
            if (mediaViewPager != null) mediaViewPager.setVisibility(View.GONE);
            if (tvMediaIndicator != null) tvMediaIndicator.setVisibility(View.GONE);
            if (ivPostImage != null) ivPostImage.setVisibility(View.GONE);
            if (detailVideoView != null) detailVideoView.setVisibility(View.GONE);
            if (ivPlayButton != null) ivPlayButton.setVisibility(View.GONE);
        }
        
        // Set likes count
        if (tvLikesCount != null) {
            updateLikesCountText(tvLikesCount, post.getLikeCount());
        }
        
        // Set caption
        if (post.getCaption() != null && !post.getCaption().isEmpty()) {
            if (hasImage || hasVideo) {
                if (captionLayoutNoImage != null) captionLayoutNoImage.setVisibility(View.GONE);
                if (captionLayoutWithImage != null) captionLayoutWithImage.setVisibility(View.VISIBLE);
                if (tvCaption != null) tvCaption.setText(post.getCaption());
            } else {
                if (captionLayoutNoImage != null) captionLayoutNoImage.setVisibility(View.VISIBLE);
                if (captionLayoutWithImage != null) captionLayoutWithImage.setVisibility(View.GONE);
                if (tvCaptionNoImage != null) tvCaptionNoImage.setText(post.getCaption());
            }
        } else {
            if (captionLayoutNoImage != null) captionLayoutNoImage.setVisibility(View.GONE);
            if (captionLayoutWithImage != null) captionLayoutWithImage.setVisibility(View.GONE);
        }
        
        // Set time ago
        if (tvTimeAgo != null && post.getCreatedAt() != null) {
            tvTimeAgo.setText(getTimeAgo(post.getCreatedAt().toDate()));
        }

        // Setup like/save/share actions for detail view
        if (btnLike != null) {
            updateLikeButton(btnLike, post.isLiked());
            btnLike.setOnClickListener(v -> handleLikeClick(btnLike, tvLikesCount));
        }

        if (btnSave != null) {
            updateBookmarkButton(btnSave, post.isSaved());
            btnSave.setOnClickListener(v -> handleSaveClick(btnSave));
        }

        if (btnShare != null) {
            btnShare.setOnClickListener(v -> handleShareClick());
        }
        
        // Setup more button for edit/delete
        ImageButton btnMore = postContent.findViewById(R.id.btnMore);
        if (btnMore != null) {
            btnMore.setOnClickListener(v -> showPostOptionsMenu(v, post));
        }
    }
    
    private String getTimeAgo(java.util.Date date) {
        long now = System.currentTimeMillis();
        long diff = now - date.getTime();
        
        long seconds = diff / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;
        
        if (seconds < 60) {
            return getString(R.string.just_now);
        } else if (minutes < 60) {
            return minutes + " " + (minutes == 1 ? getString(R.string.minute_ago) : getString(R.string.minutes_ago));
        } else if (hours < 24) {
            return hours + " " + (hours == 1 ? getString(R.string.hour_ago) : getString(R.string.hours_ago));
        } else {
            return days + " " + (days == 1 ? getString(R.string.day_ago) : getString(R.string.days_ago));
        }
    }

    private void updateLikesCountText(TextView tvLikesCount, long likes) {
        if (tvLikesCount == null) return;
        if (likes <= 0) {
            tvLikesCount.setVisibility(View.GONE);
        } else {
            tvLikesCount.setVisibility(View.VISIBLE);
            String likeText = likes + " " + (likes == 1 ? getString(R.string.like) : getString(R.string.likes));
            tvLikesCount.setText(likeText);
        }
    }

    private void updateLikeButton(ImageButton btnLike, boolean isLiked) {
        if (btnLike == null) return;
        if (isLiked) {
            btnLike.setImageResource(R.drawable.ic_heart_filled);
            btnLike.clearColorFilter();
        } else {
            btnLike.setImageResource(R.drawable.ic_heart_outline);
            btnLike.setColorFilter(ContextCompat.getColor(this, R.color.text_primary));
        }
    }

    private void updateBookmarkButton(ImageButton btnSave, boolean isSaved) {
        if (btnSave == null) return;
        if (isSaved) {
            btnSave.setImageResource(R.drawable.ic_bookmark_filled);
        } else {
            btnSave.setImageResource(R.drawable.ic_bookmark_outline);
        }
        btnSave.setColorFilter(ContextCompat.getColor(this, R.color.text_primary));
    }

    private void handleLikeClick(ImageButton btnLike, TextView tvLikesCount) {
        if (currentPost == null || currentPost.getPostId() == null) return;

        boolean currentlyLiked = currentPost.isLiked();

        // Optimistic update
        currentPost.setLiked(!currentlyLiked);
        long newLikeCount = currentlyLiked
                ? currentPost.getLikeCount() - 1
                : currentPost.getLikeCount() + 1;
        currentPost.setLikeCount(Math.max(0, newLikeCount));

        updateLikeButton(btnLike, currentPost.isLiked());
        updateLikesCountText(tvLikesCount, currentPost.getLikeCount());

        // Perform actual like/unlike
        (currentlyLiked ? postRepository.unlikePost(currentPost.getPostId())
                        : postRepository.likePost(currentPost.getPostId()))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error liking/unliking post", e);
                    // Revert on failure
                    currentPost.setLiked(currentlyLiked);
                    long revertedCount = currentlyLiked
                            ? currentPost.getLikeCount() + 1
                            : currentPost.getLikeCount() - 1;
                    currentPost.setLikeCount(Math.max(0, revertedCount));
                    updateLikeButton(btnLike, currentPost.isLiked());
                    updateLikesCountText(tvLikesCount, currentPost.getLikeCount());
                    Toast.makeText(this, R.string.failed_update_like, Toast.LENGTH_SHORT).show();
                });
    }

    private void handleSaveClick(ImageButton btnSave) {
        if (currentPost == null || currentPost.getPostId() == null) return;

        boolean currentlySaved = currentPost.isSaved();

        // Optimistic update
        currentPost.setSaved(!currentlySaved);
        updateBookmarkButton(btnSave, currentPost.isSaved());

        (currentlySaved ? postRepository.unsavePost(currentPost.getPostId())
                        : postRepository.savePost(currentPost.getPostId()))
                .addOnSuccessListener(aVoid -> {
                    int messageId = currentlySaved ? R.string.post_removed_from_saved : R.string.post_saved;
                    Toast.makeText(this, messageId, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving/unsaving post", e);
                    // Revert
                    currentPost.setSaved(currentlySaved);
                    updateBookmarkButton(btnSave, currentPost.isSaved());
                    Toast.makeText(this, R.string.failed_update_saved_state, Toast.LENGTH_SHORT).show();
                });
    }

    private void handleShareClick() {
        if (currentPost == null) return;

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");

        StringBuilder shareText = new StringBuilder();
        if (currentPost.getCaption() != null && !currentPost.getCaption().isEmpty()) {
            shareText.append(currentPost.getCaption());
        }
        if (currentPost.hasImages() && currentPost.getImageUrls() != null && !currentPost.getImageUrls().isEmpty()) {
            if (shareText.length() > 0) shareText.append("\n\n");
            shareText.append(currentPost.getImageUrls().get(0));
        }
        if (currentPost.hasVideo() && currentPost.getVideoUrl() != null && !currentPost.getVideoUrl().isEmpty()) {
            if (shareText.length() > 0) shareText.append("\n\n");
            shareText.append(currentPost.getVideoUrl());
        }

        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText.toString());
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.check_out_post, currentPost.getUsername()));

        try {
            startActivity(Intent.createChooser(shareIntent, getString(R.string.share_post_title)));
        } catch (Exception e) {
            Log.e(TAG, "Error sharing post", e);
            Toast.makeText(this, R.string.error_sharing_post, Toast.LENGTH_SHORT).show();
        }

        // Update share count async
        if (currentPost.getPostId() != null) {
            postRepository.getFirestore().collection("posts")
                    .document(currentPost.getPostId())
                    .update("shareCount", com.google.firebase.firestore.FieldValue.increment(1))
                    .addOnFailureListener(e -> Log.e(TAG, "Error updating share count", e));
        }
    }
    
    private void loadComments() {
        showLoading(true);
        hideEmptyState();
        
        Log.d(TAG, "Loading comments for post: " + postId);
        
        commentRepository.getPostComments(postId, COMMENTS_LIMIT)
                .addOnSuccessListener(loadedComments -> {
                    showLoading(false);
                    Log.d(TAG, "Loaded " + (loadedComments != null ? loadedComments.size() : 0) + " comments");
                    
                    comments.clear();
                    if (loadedComments != null) {
                        comments.addAll(loadedComments);
                    }
                    
                    Log.d(TAG, "Updating adapter with " + comments.size() + " comments");
                    Log.d(TAG, "Adapter: " + (commentAdapter != null ? "not null" : "NULL"));
                    Log.d(TAG, "RecyclerView: " + (rvComments != null ? "not null, visibility=" + rvComments.getVisibility() : "NULL"));
                    
                    if (commentAdapter != null) {
                        commentAdapter.updateComments(comments);
                        Log.d(TAG, "Adapter updated, item count: " + commentAdapter.getItemCount());
                    }
                    
                    if (comments.isEmpty()) {
                        Log.d(TAG, "No comments, showing empty state");
                        showEmptyState();
                    } else {
                        Log.d(TAG, "Showing " + comments.size() + " comments");
                        hideEmptyState();
                        
                        // Force RecyclerView to refresh
                        if (rvComments != null) {
                            rvComments.post(() -> {
                                if (commentAdapter != null) {
                                    commentAdapter.notifyDataSetChanged();
                                    Log.d(TAG, "Forced adapter refresh");
                                }
                            });
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Log.e(TAG, "Error loading comments", e);
                    Toast.makeText(this, getString(R.string.failed_load_comments, e.getMessage()), Toast.LENGTH_SHORT).show();
                    showEmptyState();
                });
    }
    
    private void sendComment() {
        String text = etComment.getText() != null ? etComment.getText().toString().trim() : "";
        if (text.isEmpty()) {
            return;
        }
        
        String parentCommentId = replyingToComment != null ? replyingToComment.getCommentId() : null;
        
        // Disable send button while sending
        btnSendComment.setEnabled(false);
        
        commentRepository.addComment(postId, text, parentCommentId)
                .addOnSuccessListener(commentId -> {
                    btnSendComment.setEnabled(true);
                    etComment.setText("");
                    cancelReply();
                    
                    // Reload comments
                    loadComments();
                    
                    int messageId = parentCommentId != null ? R.string.reply_posted : R.string.comment_posted;
                    Toast.makeText(this, messageId, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    btnSendComment.setEnabled(true);
                    Log.e(TAG, "Error adding comment", e);
                    Toast.makeText(this, R.string.failed_post_comment, Toast.LENGTH_SHORT).show();
                });
    }
    
    private void cancelReply() {
        replyingToComment = null;
        replyIndicator.setVisibility(View.GONE);
    }
    
    private void showLoading(boolean show) {
        pbComments.setVisibility(show ? View.VISIBLE : View.GONE);
    }
    
    private void showEmptyState() {
        tvNoComments.setVisibility(View.VISIBLE);
        rvComments.setVisibility(View.GONE);
    }
    
    private void hideEmptyState() {
        tvNoComments.setVisibility(View.GONE);
        rvComments.setVisibility(View.VISIBLE);
    }
    
    // CommentAdapter.CommentInteractionListener implementation
    @Override
    public void onLikeClick(Comment comment, boolean currentlyLiked) {
        if (comment.getCommentId() == null) {
            return;
        }
        
        // Adapter đã cập nhật UI (optimistic). Ở đây chỉ gọi Firestore và xử lý lỗi nếu có.
        (currentlyLiked ? commentRepository.unlikeComment(comment.getCommentId()) 
                        : commentRepository.likeComment(comment.getCommentId()))
                .addOnFailureListener(e -> {
                    // Revert on failure
                    Log.e(TAG, "Error liking/unliking comment", e);
                    comment.setLiked(currentlyLiked);
                    comment.setLikeCount(currentlyLiked 
                            ? comment.getLikeCount() + 1 
                            : Math.max(0, comment.getLikeCount() - 1));
                    if (commentAdapter != null) {
                        commentAdapter.notifyDataSetChanged();
                    }
                    Toast.makeText(this, R.string.failed_update_like, Toast.LENGTH_SHORT).show();
                });
    }
    
    @Override
    public void onReplyClick(Comment comment) {
        if (comment == null || comment.getCommentId() == null) {
            return;
        }
        
        replyingToComment = comment;
        replyIndicator.setVisibility(View.VISIBLE);
        
        String username = comment.getUsername() != null ? comment.getUsername() : "user";
        tvReplyingTo.setText(getString(R.string.replying_to, username));
        
        // Focus on input
        etComment.requestFocus();
    }
    
    @Override
    public void onUserClick(String userId) {
        // TODO: Navigate to user profile
        Toast.makeText(this, getString(R.string.navigate_to_profile, userId), Toast.LENGTH_SHORT).show();
    }
    
    @Override
    public void onLoadReplies(Comment comment, CommentAdapter.ReplyLoadCallback callback) {
        if (comment.getCommentId() == null) {
            callback.onError(getString(R.string.comment_id_not_found));
            return;
        }
        
        commentRepository.getCommentReplies(comment.getCommentId(), 50)
                .addOnSuccessListener(replies -> {
                    if (callback != null) {
                        callback.onRepliesLoaded(replies);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading replies", e);
                    if (callback != null) {
                        callback.onError(getString(R.string.failed_load_replies_detail));
                    }
                });
    }
    
    private void showPostOptionsMenu(View anchor, Post post) {
        android.widget.PopupMenu popupMenu = new android.widget.PopupMenu(this, anchor);
        
        // Check if this is the current user's post
        String currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null ?
                com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid() : null;
        boolean isOwnPost = currentUserId != null && currentUserId.equals(post.getUserId());
        
        if (isOwnPost) {
            // Show Edit and Delete options for own posts
            popupMenu.getMenu().add(0, 1, 0, getString(R.string.edit));
            popupMenu.getMenu().add(0, 2, 1, getString(R.string.delete));
        } else {
            // Show Report option for other users' posts
            popupMenu.getMenu().add(0, 3, 0, getString(R.string.report));
        }
        
        popupMenu.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();
            if (itemId == 1) {
                // Edit
                showEditDialog(post);
                return true;
            } else if (itemId == 2) {
                // Delete
                showDeleteConfirmation(post);
                return true;
            } else if (itemId == 3) {
                // Report
                Toast.makeText(this, R.string.report_coming_soon, Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });
        
        popupMenu.show();
    }
    
    private void showEditDialog(Post post) {
        if (post.getPostId() == null) return;
        
        // Open EditPostActivity
        Intent intent = EditPostActivity.createIntent(this, post.getPostId());
        startActivityForResult(intent, 100); // Request code 100 for edit
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @androidx.annotation.Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK) {
            // Post was edited, reload the post
            loadPost();
        }
    }
    
    private void showDeleteConfirmation(Post post) {
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.delete_post_title)
                .setMessage(R.string.delete_post_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    deletePost(post);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
    

    
    private void deletePost(Post post) {
        if (post.getPostId() == null || post.getUserId() == null) return;
        
        Toast.makeText(this, R.string.deleting_post, Toast.LENGTH_SHORT).show();
        
        postRepository.deletePost(post.getPostId(), post.getUserId())
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, R.string.post_deleted_successfully, Toast.LENGTH_SHORT).show();
                    // Close activity after successful deletion
                    finish();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting post", e);
                    Toast.makeText(this, getString(R.string.failed_delete_post, e.getMessage()), Toast.LENGTH_SHORT).show();
                });
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        // Pause video when activity is paused
        if (exoPlayer != null) {
            exoPlayer.setPlayWhenReady(false);
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Resume video if it was playing
        if (exoPlayer != null) {
            exoPlayer.setPlayWhenReady(true);
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Release ExoPlayer when activity is destroyed
        if (exoPlayer != null) {
            exoPlayer.release();
            exoPlayer = null;
        }
    }
    
    /**
     * Create intent to open PostDetailActivity
     */
    public static Intent createIntent(Context context, String postId) {
        Intent intent = new Intent(context, PostDetailActivity.class);
        intent.putExtra(EXTRA_POST_ID, postId);
        return intent;
    }
}
