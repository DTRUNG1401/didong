package com.example.friendzy.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.example.friendzy.R;
import com.example.friendzy.adapters.PostAdapter;
import com.example.friendzy.models.Post;
import com.example.friendzy.repositories.PostRepository;
import com.example.friendzy.utils.VideoPlayerManager;
import com.example.friendzy.ui.profile.ProfileActivity;
import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp;
import java.util.ArrayList;
import java.util.List;

import android.net.Uri;

import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.MediaSource;

public class HomeFragment extends Fragment implements PostAdapter.OnPostInteractionListener {
    private static final String TAG = "HomeFragment";
    
    private RecyclerView rvPosts;
    private SwipeRefreshLayout swipeRefreshLayout;
    private ProgressBar progressBar;
    private View emptyStateLayout;
    
    private PostRepository postRepository;
    private PostAdapter postAdapter;
    private List<Post> posts;
    private boolean isLoading = false;
    private boolean isLastPage = false;
    private Timestamp lastPostTime;
    private boolean hasSwitchedToSuggested = false; // Track if we've switched to suggested posts
    private static final int POSTS_PER_PAGE = 10;
    private boolean hasLoadedOnce = false; // Track if posts have been loaded at least once
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        
        postRepository = new PostRepository();
        posts = new ArrayList<>();
        
        initViews(view);
        setupRecyclerView();
        setupSwipeRefresh();
        loadPosts();
        
        return view;
    }
    
    @Override
    public void onResume() {
        super.onResume();
        // Refresh feed when returning to this fragment (e.g., after unfollowing a user)
        // Only refresh if we've already loaded posts at least once
        if (hasLoadedOnce && !isLoading) {
            Log.d(TAG, "Fragment resumed - refreshing feed to update after follow/unfollow changes");
            // Refresh to update feed after follow/unfollow actions
            refreshPosts();
        }
    }
    
    @Override
    public void onPause() {
        super.onPause();
        // Pause any playing video when fragment is paused
        if (postAdapter != null) {
            postAdapter.pauseCurrentVideo();
        }
    }
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Stop all videos when view is destroyed
        if (postAdapter != null) {
            postAdapter.pauseCurrentVideo();
        }
    }
    
    private void initViews(View view) {
        rvPosts = view.findViewById(R.id.rvPosts);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
        progressBar = view.findViewById(R.id.progressBar);
        emptyStateLayout = view.findViewById(R.id.emptyStateLayout);
    }
    
    private void setupRecyclerView() {
        postAdapter = new PostAdapter(posts, this);
        rvPosts.setLayoutManager(new LinearLayoutManager(getContext()));
        rvPosts.setAdapter(postAdapter);
        
        // Load more when scrolling to bottom and handle video auto-play
        rvPosts.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                
                LinearLayoutManager layoutManager = (LinearLayoutManager) recyclerView.getLayoutManager();
                if (layoutManager != null) {
                    int visibleItemCount = layoutManager.getChildCount();
                    int totalItemCount = layoutManager.getItemCount();
                    int firstVisibleItemPosition = layoutManager.findFirstVisibleItemPosition();
                    
                    if (!isLoading && !isLastPage) {
                        if ((visibleItemCount + firstVisibleItemPosition) >= totalItemCount
                                && firstVisibleItemPosition >= 0) {
                            loadMorePosts();
                        }
                    }
                    
                    // Handle video auto-play: play the most visible video
                    handleVideoPlayback(layoutManager, firstVisibleItemPosition, visibleItemCount);
                }
            }
            
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                super.onScrollStateChanged(recyclerView, newState);
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    // When scrolling stops, check and play visible videos
                    LinearLayoutManager layoutManager = (LinearLayoutManager) recyclerView.getLayoutManager();
                    if (layoutManager != null) {
                        int firstVisibleItemPosition = layoutManager.findFirstVisibleItemPosition();
                        int visibleItemCount = layoutManager.getChildCount();
                        handleVideoPlayback(layoutManager, firstVisibleItemPosition, visibleItemCount);
                    }
                }
            }
        });
    }
    
    private void setupSwipeRefresh() {
        swipeRefreshLayout.setColorSchemeResources(R.color.primary);
        swipeRefreshLayout.setOnRefreshListener(() -> {
            refreshPosts();
        });
    }
    
    private void loadPosts() {
        if (isLoading) return;
        
        isLoading = true;
        showLoading(true);
        hideEmptyState();
        
        postRepository.getFeedPosts(POSTS_PER_PAGE)
                .addOnCompleteListener(task -> {
                    isLoading = false;
                    showLoading(false);
                    if (swipeRefreshLayout != null) {
                        swipeRefreshLayout.setRefreshing(false);
                    }
                    
                    if (task.isSuccessful() && task.getResult() != null) {
                        List<Post> newPosts = task.getResult();
                        hasLoadedOnce = true; // Mark that posts have been loaded
                        if (newPosts.isEmpty()) {
                            // No posts - show empty state
                            showEmptyState();
                            if (rvPosts != null) {
                                rvPosts.setVisibility(View.GONE);
                            }
                        } else {
                            // Has posts - hide empty state and show RecyclerView
                            hideEmptyState();
                            if (rvPosts != null) {
                                rvPosts.setVisibility(View.VISIBLE);
                            }
                            posts.clear();
                            posts.addAll(newPosts);
                            if (postAdapter != null) {
                                postAdapter.updatePosts(posts);
                            }
                            
                            // Save last post time for pagination
                            if (!newPosts.isEmpty()) {
                                lastPostTime = newPosts.get(newPosts.size() - 1).getCreatedAt();
                                isLastPage = newPosts.size() < POSTS_PER_PAGE;
                            }
                        }
                    } else {
                        // Error loading posts
                        Exception exception = task.getException();
                        String errorMsg = "Failed to load posts";
                        if (exception != null && exception.getMessage() != null) {
                            String msg = exception.getMessage();
                            if (msg.contains("PERMISSION_DENIED") || msg.contains("API has not been used")) {
                                errorMsg = "Firestore API is not enabled. Please enable it in Firebase Console.";
                            }
                        }
                        Toast.makeText(getContext(), errorMsg, Toast.LENGTH_LONG).show();
                        showEmptyState();
                        if (rvPosts != null) {
                            rvPosts.setVisibility(View.GONE);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    isLoading = false;
                    showLoading(false);
                    if (swipeRefreshLayout != null) {
                        swipeRefreshLayout.setRefreshing(false);
                    }
                    Toast.makeText(getContext(), "Failed to load posts: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    showEmptyState();
                    if (rvPosts != null) {
                        rvPosts.setVisibility(View.GONE);
                    }
                });
    }
    
    private void loadMorePosts() {
        if (isLoading || isLastPage) return;
        
        // Nếu chưa switched và không có lastPostTime, không thể load more
        if (!hasSwitchedToSuggested && lastPostTime == null) {
            Log.w(TAG, "Cannot load more: not switched and lastPostTime is null");
            return;
        }
        
        isLoading = true;
        
        Log.d(TAG, "loadMorePosts() called - hasSwitchedToSuggested: " + hasSwitchedToSuggested + 
                ", lastPostTime: " + (lastPostTime != null ? lastPostTime.toString() : "null"));
        
        postRepository.getMoreFeedPosts(lastPostTime, POSTS_PER_PAGE, hasSwitchedToSuggested)
                .addOnCompleteListener(task -> {
                    isLoading = false;
                    
                    if (!task.isSuccessful()) {
                        Exception e = task.getException();
                        Log.e(TAG, "Error loading more posts: " + (e != null ? e.getMessage() : "unknown"), e);
                        return;
                    }
                    
                    List<Post> newPosts = task.getResult();
                    if (newPosts == null) {
                        newPosts = new ArrayList<>();
                    }
                    
                    if (!newPosts.isEmpty()) {
                        Log.d(TAG, "✓ Loaded " + newPosts.size() + " more posts (hasSwitchedToSuggested: " + hasSwitchedToSuggested + ")");
                        
                        // Nếu nhận được posts và chưa switched, có thể đã chuyển sang suggested
                        // (Repository tự động switch khi không còn posts từ following)
                        // Để detect, ta kiểm tra xem các posts này có từ users không follow không
                        // Nhưng cách đơn giản hơn: nếu số posts < limit và chưa switched, mark as switched
                        if (!hasSwitchedToSuggested && newPosts.size() < POSTS_PER_PAGE) {
                            Log.d(TAG, "→ Switching to suggested posts mode (received " + newPosts.size() + " posts, less than limit)");
                            hasSwitchedToSuggested = true;
                        }
                        
                        posts.addAll(newPosts);
                        postAdapter.addPosts(newPosts);
                        
                        // Update last post time
                        lastPostTime = newPosts.get(newPosts.size() - 1).getCreatedAt();
                        
                        // Set isLastPage nếu số posts ít hơn limit
                        isLastPage = newPosts.size() < POSTS_PER_PAGE;
                        Log.d(TAG, "Updated: lastPostTime = " + (lastPostTime != null ? lastPostTime.toString() : "null") + 
                                ", isLastPage = " + isLastPage);
                    } else {
                        // Empty result
                        if (hasSwitchedToSuggested) {
                            Log.d(TAG, "✗ No more suggested posts - all posts loaded");
                            isLastPage = true;
                        } else {
                            // Chưa switched nhưng không có posts từ following
                            // Repository đã tự động thử load suggested, nhưng vẫn empty
                            // Có thể là: không có suggested posts, hoặc đã hết tất cả
                            Log.d(TAG, "✗ No posts from following. Switching to suggested mode and retrying...");
                            hasSwitchedToSuggested = true;
                            lastPostTime = null; // Reset để load suggested từ đầu
                            
                            // Retry với suggested mode ngay
                            isLoading = true;
                            postRepository.getMoreFeedPosts(null, POSTS_PER_PAGE, true)
                                    .addOnCompleteListener(retryTask -> {
                                        isLoading = false;
                                        
                                        if (!retryTask.isSuccessful()) {
                                            Exception e = retryTask.getException();
                                            Log.e(TAG, "Error loading suggested posts: " + (e != null ? e.getMessage() : "unknown"), e);
                                            isLastPage = true;
                                            return;
                                        }
                                        
                                        List<Post> retryPosts = retryTask.getResult();
                                        if (retryPosts == null) {
                                            retryPosts = new ArrayList<>();
                                        }
                                        
                                        if (!retryPosts.isEmpty()) {
                                            Log.d(TAG, "✓ Successfully loaded " + retryPosts.size() + " suggested posts");
                                            posts.addAll(retryPosts);
                                            postAdapter.addPosts(retryPosts);
                                            lastPostTime = retryPosts.get(retryPosts.size() - 1).getCreatedAt();
                                            isLastPage = retryPosts.size() < POSTS_PER_PAGE;
                                        } else {
                                            Log.d(TAG, "✗ No suggested posts available in database");
                                            isLastPage = true;
                                        }
                                    });
                        }
                    }
                });
    }
    
    private void refreshPosts() {
        posts.clear();
        postAdapter.updatePosts(posts);
        isLastPage = false;
        lastPostTime = null;
        hasSwitchedToSuggested = false; // Reset flag when refreshing
        loadPosts();
    }
    
    private void showLoading(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }
    
    private void showEmptyState() {
        if (emptyStateLayout != null) {
            emptyStateLayout.setVisibility(View.VISIBLE);
        }
        if (rvPosts != null) {
            rvPosts.setVisibility(View.GONE);
        }
    }
    
    private void hideEmptyState() {
        if (emptyStateLayout != null) {
            emptyStateLayout.setVisibility(View.GONE);
        }
        if (rvPosts != null) {
            rvPosts.setVisibility(View.VISIBLE);
        }
    }
    
    // PostAdapter.OnPostInteractionListener implementation
    @Override
    public void onLikeClick(Post post, int position) {
        if (post.getPostId() == null) {
            return;
        }
        
        boolean currentlyLiked = post.isLiked();
        
        // Optimistic update: update UI immediately
        post.setLiked(!currentlyLiked);
        post.setLikeCount(currentlyLiked ? post.getLikeCount() - 1 : post.getLikeCount() + 1);
        postAdapter.updatePost(position, post);
        
        // Perform actual like/unlike
        Task<Void> task = currentlyLiked 
                ? postRepository.unlikePost(post.getPostId())
                : postRepository.likePost(post.getPostId());
        
        task.addOnSuccessListener(aVoid -> {
            // Success - UI already updated
        }).addOnFailureListener(e -> {
            // Revert optimistic update on failure
            Log.e(TAG, "Error " + (currentlyLiked ? "unliking" : "liking") + " post", e);
            post.setLiked(currentlyLiked);
            post.setLikeCount(currentlyLiked ? post.getLikeCount() + 1 : post.getLikeCount() - 1);
            postAdapter.updatePost(position, post);
            Toast.makeText(getContext(), "Failed to " + (currentlyLiked ? "unlike" : "like") + " post", Toast.LENGTH_SHORT).show();
        });
    }
    
    @Override
    public void onCommentClick(Post post) {
        // This is now handled by the adapter's toggle functionality
        // Keep this method for compatibility but it won't be called
    }
    
    @Override
    public void onLoadComments(Post post, PostAdapter.CommentLoadCallback callback) {
        if (post.getPostId() == null) {
            callback.onError("Post ID not found");
            return;
        }
        
        com.example.friendzy.repositories.CommentRepository commentRepository = 
            new com.example.friendzy.repositories.CommentRepository();
        
        commentRepository.getPostComments(post.getPostId(), 10)
            .addOnSuccessListener(comments -> {
                if (callback != null) {
                    callback.onCommentsLoaded(comments);
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error loading comments", e);
                if (callback != null) {
                    callback.onError("Failed to load comments");
                }
            });
    }
    
    @Override
    public void onSendComment(Post post, String commentText, String parentCommentId, PostAdapter.CommentSendCallback callback) {
        if (post.getPostId() == null) {
            callback.onError("Post ID not found");
            Toast.makeText(getContext(), "Post ID not found", Toast.LENGTH_SHORT).show();
            return;
        }
        
        com.example.friendzy.repositories.CommentRepository commentRepository = 
            new com.example.friendzy.repositories.CommentRepository();
        
        commentRepository.addComment(post.getPostId(), commentText, parentCommentId)
            .addOnSuccessListener(commentId -> {
                String message = parentCommentId != null ? "Reply posted" : "Comment posted";
                Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
                
                // Update comment count in post
                post.setCommentCount(post.getCommentCount() + 1);
                int position = getPostPosition(post);
                if (position >= 0) {
                    postAdapter.updatePost(position, post);
                }
                
                if (callback != null) {
                    callback.onCommentSent();
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error sending comment", e);
                Toast.makeText(getContext(), "Failed to post comment", Toast.LENGTH_SHORT).show();
                if (callback != null) {
                    callback.onError("Failed to post comment");
                }
            });
    }
    
    @Override
    public void onLoadReplies(com.example.friendzy.models.Comment comment, com.example.friendzy.adapters.CommentAdapter.ReplyLoadCallback callback) {
        if (comment.getCommentId() == null) {
            callback.onError("Comment ID not found");
            return;
        }
        
        com.example.friendzy.repositories.CommentRepository commentRepository = 
            new com.example.friendzy.repositories.CommentRepository();
        
        commentRepository.getCommentReplies(comment.getCommentId(), 20)
            .addOnSuccessListener(replies -> {
                if (callback != null) {
                    callback.onRepliesLoaded(replies);
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error loading replies", e);
                if (callback != null) {
                    callback.onError("Failed to load replies");
                }
            });
    }
    
    @Override
    public void onShareClick(Post post) {
        // Share post using Android Share Intent
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        
        String shareText = "";
        if (post.getCaption() != null && !post.getCaption().isEmpty()) {
            shareText = post.getCaption();
        }
        if (post.hasImages() && post.getImageUrls() != null && !post.getImageUrls().isEmpty()) {
            shareText += "\n\n" + post.getImageUrls().get(0);
        }
        if (post.hasVideo() && post.getVideoUrl() != null && !post.getVideoUrl().isEmpty()) {
            shareText += "\n\n" + post.getVideoUrl();
        }
        
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Check out this post from " + post.getUsername());
        
        try {
            startActivity(Intent.createChooser(shareIntent, "Share post"));
        } catch (Exception e) {
            Log.e(TAG, "Error sharing post", e);
            Toast.makeText(getContext(), "Error sharing post", Toast.LENGTH_SHORT).show();
        }
        
        // Update share count (async, don't wait)
        if (post.getPostId() != null) {
            postRepository.getFirestore().collection("posts")
                    .document(post.getPostId())
                    .update("shareCount", com.google.firebase.firestore.FieldValue.increment(1))
                    .addOnFailureListener(e -> Log.e(TAG, "Error updating share count", e));
        }
    }
    
    @Override
    public void onSaveClick(Post post) {
        if (post.getPostId() == null) {
            return;
        }
        
        boolean currentlySaved = post.isSaved();
        
        // Optimistic update
        post.setSaved(!currentlySaved);
        postAdapter.updatePost(getPostPosition(post), post);
        
        // Perform actual save/unsave
        Task<Void> task = currentlySaved
                ? postRepository.unsavePost(post.getPostId())
                : postRepository.savePost(post.getPostId());
        
        task.addOnSuccessListener(aVoid -> {
            String message = currentlySaved ? "Post removed from saved" : "Post saved";
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e -> {
            // Revert optimistic update
            Log.e(TAG, "Error " + (currentlySaved ? "unsaving" : "saving") + " post", e);
            post.setSaved(currentlySaved);
            postAdapter.updatePost(getPostPosition(post), post);
            Toast.makeText(getContext(), "Failed to " + (currentlySaved ? "unsave" : "save") + " post", Toast.LENGTH_SHORT).show();
        });
    }
    
    private int getPostPosition(Post post) {
        for (int i = 0; i < posts.size(); i++) {
            if (posts.get(i).getPostId() != null && posts.get(i).getPostId().equals(post.getPostId())) {
                return i;
            }
        }
        return -1;
    }
    
    @Override
    public void onMoreClick(Post post) {
        // Report post (for other users' posts)
        Toast.makeText(getContext(), "Report functionality coming soon", Toast.LENGTH_SHORT).show();
    }
    
    @Override
    public void onEditClick(Post post, int position) {
        if (getContext() == null || post.getPostId() == null) return;
        
        // Open EditPostActivity
        Intent intent = com.example.friendzy.ui.post.EditPostActivity.createIntent(getContext(), post.getPostId());
        startActivityForResult(intent, 100); // Request code 100 for edit
    }
    
    @Override
    public void onDeleteClick(Post post, int position) {
        if (getContext() == null) return;
        
        // Show confirmation dialog
        new android.app.AlertDialog.Builder(getContext())
                .setTitle("Delete Post")
                .setMessage("Are you sure you want to delete this post? This action cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    deletePost(post, position);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
    
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == android.app.Activity.RESULT_OK) {
            // Post was edited, refresh the feed
            refreshPosts();
        }
    }
    
    private void deletePost(Post post, int position) {
        if (post.getPostId() == null || post.getUserId() == null) return;
        
        // Show progress
        if (getContext() != null) {
            Toast.makeText(getContext(), "Deleting post...", Toast.LENGTH_SHORT).show();
        }
        
        postRepository.deletePost(post.getPostId(), post.getUserId())
                .addOnSuccessListener(aVoid -> {
                    // Remove from list
                    posts.remove(position);
                    postAdapter.notifyItemRemoved(position);
                    
                    // Show empty state if no posts left
                    if (posts.isEmpty()) {
                        showEmptyState();
                    }
                    
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Post deleted successfully", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting post", e);
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Failed to delete post: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
    
    @Override
    public void onUsernameClick(Post post) {
        // Navigate to user profile
        if (post.getUserId() != null) {
            Intent intent = ProfileActivity.createIntent(getContext(), post.getUserId());
            startActivity(intent);
        }
    }
    
    @Override
    public void onAvatarClick(Post post) {
        // Navigate to user profile
        onUsernameClick(post);
    }
    
    private void handleVideoPlayback(LinearLayoutManager layoutManager, int firstVisible, int visibleCount) {
        if (postAdapter == null || rvPosts == null) return;
        
        // Find the most visible video
        PostAdapter.PostViewHolder mostVisibleVideoHolder = null;
        int maxVisibility = 0;
        
        for (int i = 0; i < visibleCount; i++) {
            int position = firstVisible + i;
            if (position >= 0 && position < posts.size()) {
                Post post = posts.get(position);
                if (post.hasVideo()) {
                    View view = layoutManager.findViewByPosition(position);
                    if (view != null) {
                        RecyclerView.ViewHolder holder = rvPosts.getChildViewHolder(view);
                        if (holder instanceof PostAdapter.PostViewHolder) {
                            PostAdapter.PostViewHolder videoHolder = (PostAdapter.PostViewHolder) holder;
                            
                            // Prepare video if not prepared yet
                            videoHolder.checkAndPlayVideo();
                            
                            // Check visibility percentage
                            int visibility = videoHolder.getVideoVisibilityPercentage();
                            if (visibility > maxVisibility && visibility >= 50) {
                                maxVisibility = visibility;
                                mostVisibleVideoHolder = videoHolder;
                            }
                        }
                    }
                }
            }
        }
        
        // Play only the most visible video
        if (mostVisibleVideoHolder != null) {
            postAdapter.playVideo(mostVisibleVideoHolder);
        } else {
            // No video is visible enough, pause current video
            postAdapter.pauseCurrentVideo();
        }
        
        // Prefetch video cho các bài sắp xuất hiện (ví dụ 1 bài phía dưới vùng nhìn thấy)
        int startPrefetch = firstVisible + visibleCount;
        if (startPrefetch < 0 || startPrefetch >= posts.size()) return;

        // Prefetch tối đa 2 bài có video phía dưới
        int endPrefetch = Math.min(posts.size(), startPrefetch + 2);
        for (int pos = startPrefetch; pos < endPrefetch; pos++) {
            Post post = posts.get(pos);
            if (post != null && post.hasVideo() && post.getVideoUrl() != null && !post.getVideoUrl().isEmpty()) {
                try {
                    Uri uri = Uri.parse(post.getVideoUrl());
                    prefetchVideo(rvPosts.getContext(), uri);
                } catch (Exception e) {
                    Log.e(TAG, "Error prefetching video for post at position " + pos, e);
                }
                // Prefetch 1 video là đủ, tránh tải quá nhiều
                break;
            }
        }
    }

    /**
     * Prefetch video bằng cách tạo ExoPlayer tạm thời, prepare với cache rồi release khi sẵn sàng.
     */
    private void prefetchVideo(android.content.Context context, Uri uri) {
        try {
            ExoPlayer prefetchPlayer = VideoPlayerManager.createPlayer(context.getApplicationContext());
            MediaSource mediaSource = VideoPlayerManager.buildMediaSource(context.getApplicationContext(), uri);
            prefetchPlayer.setMediaSource(mediaSource);
            prefetchPlayer.setPlayWhenReady(false);
            prefetchPlayer.addListener(new Player.Listener() {
                @Override
                public void onPlaybackStateChanged(int playbackState) {
                    if (playbackState == Player.STATE_READY
                            || playbackState == Player.STATE_ENDED) {
                        try {
                            prefetchPlayer.release();
                        } catch (Exception ignored) {}
                    }
                }

                @Override
                public void onPlayerError(@NonNull androidx.media3.common.PlaybackException error) {
                    try {
                        prefetchPlayer.release();
                    } catch (Exception ignored) {}
                }
            });
            prefetchPlayer.prepare();
        } catch (Exception e) {
            Log.e(TAG, "Error starting video prefetch", e);
        }
    }
    
    @Override
    public void onPostClick(Post post) {
        // Navigate to post detail
        if (post.getPostId() != null && getContext() != null) {
            Intent intent = com.example.friendzy.ui.post.PostDetailActivity.createIntent(getContext(), post.getPostId());
            startActivity(intent);
        }
    }
}
