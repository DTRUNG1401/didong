package com.example.friendzy.ui.profile;

import android.content.Intent;
import android.os.Bundle;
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
import com.example.friendzy.ui.post.PostDetailActivity;
import java.util.ArrayList;
import java.util.List;

public class SavedPostsFragment extends Fragment implements PostAdapter.OnPostInteractionListener {
    
    private static final String ARG_USER_ID = "user_id";
    
    private RecyclerView rvPosts;
    private SwipeRefreshLayout swipeRefreshLayout;
    private ProgressBar progressBar;
    private View emptyStateLayout;
    private PostAdapter postAdapter;
    private PostRepository postRepository;
    private String userId;
    private List<Post> posts;
    private boolean isLoading = false;
    
    public static SavedPostsFragment newInstance(String userId) {
        SavedPostsFragment fragment = new SavedPostsFragment();
        Bundle args = new Bundle();
        args.putString(ARG_USER_ID, userId);
        fragment.setArguments(args);
        return fragment;
    }
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            userId = getArguments().getString(ARG_USER_ID);
        }
        postRepository = new PostRepository();
        posts = new ArrayList<>();
    }
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Sử dụng cùng layout với Home/AllPosts để hiển thị đầy đủ bài viết
        return inflater.inflate(R.layout.fragment_home, container, false);
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        rvPosts = view.findViewById(R.id.rvPosts);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
        progressBar = view.findViewById(R.id.progressBar);
        emptyStateLayout = view.findViewById(R.id.emptyStateLayout);
        
        setupRecyclerView();
        setupSwipeRefresh();
        
        // Load saved posts
        if (userId != null) {
            loadSavedPosts();
        }
    }
    
    private void loadSavedPosts() {
        if (isLoading || userId == null) return;
        
        isLoading = true;
        showLoading(true);
        hideEmptyState();
        
        postRepository.getSavedPosts(userId)
                .addOnCompleteListener(task -> {
                    isLoading = false;
                    showLoading(false);
                    if (swipeRefreshLayout != null) {
                        swipeRefreshLayout.setRefreshing(false);
                    }

                    if (task.isSuccessful() && task.getResult() != null) {
                        List<Post> savedPosts = task.getResult();
                        if (savedPosts.isEmpty()) {
                            showEmptyState();
                        } else {
                            hideEmptyState();
                            posts.clear();
                            posts.addAll(savedPosts);
                            if (postAdapter != null) {
                                postAdapter.updatePosts(posts);
                            }
                        }
                    } else {
                        showEmptyState();
                        if (rvPosts != null) {
                            rvPosts.setVisibility(View.GONE);
                        }
                    }
                });
    }
    
    private void setupRecyclerView() {
        postAdapter = new PostAdapter(posts, this);
        rvPosts.setLayoutManager(new LinearLayoutManager(getContext()));
        rvPosts.setAdapter(postAdapter);
    }

    private void setupSwipeRefresh() {
        if (swipeRefreshLayout == null) return;
        swipeRefreshLayout.setColorSchemeResources(R.color.primary);
        swipeRefreshLayout.setOnRefreshListener(this::refreshPosts);
    }

    private void refreshPosts() {
        posts.clear();
        if (postAdapter != null) {
            postAdapter.updatePosts(posts);
        }
        loadSavedPosts();
    }

    private void showLoading(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }

    private void showEmptyState() {
        if (emptyStateLayout != null) {
            emptyStateLayout.setVisibility(View.VISIBLE);
            TextView tvEmpty = emptyStateLayout.findViewById(R.id.tvEmptyState);
            if (tvEmpty != null) {
                tvEmpty.setText(R.string.no_saved_posts_yet);
            }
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

        // Optimistic update
        post.setLiked(!currentlyLiked);
        post.setLikeCount(currentlyLiked ? post.getLikeCount() - 1 : post.getLikeCount() + 1);
        if (postAdapter != null) {
            postAdapter.updatePost(position, post);
        }

        // Perform actual like/unlike
        postRepository.likePost(post.getPostId())
                .addOnFailureListener(e -> {
                    // Revert on failure
                    post.setLiked(currentlyLiked);
                    post.setLikeCount(currentlyLiked ? post.getLikeCount() + 1 : post.getLikeCount() - 1);
                    if (postAdapter != null) {
                        postAdapter.updatePost(position, post);
                    }
                    Toast.makeText(getContext(), "Failed to update like", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onCommentClick(Post post) {
        // Comment section is handled inline by adapter; keep for interface compatibility
    }

    @Override
    public void onShareClick(Post post) {
        if (getContext() == null) return;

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
            Toast.makeText(getContext(), "Error sharing post", Toast.LENGTH_SHORT).show();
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
        if (postAdapter != null) {
            postAdapter.updatePost(getPostPosition(post), post);
        }

        // Perform actual save/unsave
        if (currentlySaved) {
            // Unsave: remove from saved list
            postRepository.unsavePost(post.getPostId())
                    .addOnSuccessListener(aVoid -> {
                        int position = getPostPosition(post);
                        if (position >= 0) {
                            posts.remove(position);
                            postAdapter.notifyItemRemoved(position);
                        }
                    })
                    .addOnFailureListener(e -> {
                        // Revert
                        post.setSaved(true);
                        if (postAdapter != null) {
                            postAdapter.updatePost(getPostPosition(post), post);
                        }
                        Toast.makeText(getContext(), "Failed to unsave post", Toast.LENGTH_SHORT).show();
                    });
        } else {
            postRepository.savePost(post.getPostId())
                    .addOnFailureListener(e -> {
                        // Revert
                        post.setSaved(false);
                        if (postAdapter != null) {
                            postAdapter.updatePost(getPostPosition(post), post);
                        }
                        Toast.makeText(getContext(), "Failed to save post", Toast.LENGTH_SHORT).show();
                    });
        }
    }

    @Override
    public void onMoreClick(Post post) {
        // Report post (for other users' posts)
        Toast.makeText(getContext(), "Report functionality coming soon", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onEditClick(Post post, int position) {
        if (getContext() == null) return;
        
        // Show dialog to edit caption
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(getContext());
        builder.setTitle("Edit Post");
        
        // Create EditText for caption
        final android.widget.EditText input = new android.widget.EditText(getContext());
        input.setText(post.getCaption());
        input.setHint("Enter new caption");
        input.setPadding(50, 30, 50, 30);
        builder.setView(input);
        
        builder.setPositiveButton("Save", (dialog, which) -> {
            String newCaption = input.getText().toString().trim();
            updatePostCaption(post, newCaption, position);
        });
        
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        
        builder.show();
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

    private void updatePostCaption(Post post, String newCaption, int position) {
        if (post.getPostId() == null) return;
        
        postRepository.updatePostCaption(post.getPostId(), newCaption)
                .addOnSuccessListener(aVoid -> {
                    // Update local post object
                    post.setCaption(newCaption);
                    post.setEdited(true);
                    postAdapter.updatePost(position, post);
                    Toast.makeText(getContext(), "Post updated successfully", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    android.util.Log.e("SavedPostsFragment", "Error updating post", e);
                    Toast.makeText(getContext(), "Failed to update post: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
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
                    android.util.Log.e("SavedPostsFragment", "Error deleting post", e);
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Failed to delete post: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public void onUsernameClick(Post post) {
        // Đã ở trong profile, không cần điều hướng lại
    }

    @Override
    public void onAvatarClick(Post post) {
        // Đã ở trong profile, không cần điều hướng lại
    }

    @Override
    public void onPostClick(Post post) {
        if (post.getPostId() != null && getContext() != null) {
            Intent intent = PostDetailActivity.createIntent(getContext(), post.getPostId());
            startActivity(intent);
        }
    }

    @Override
    public void onLoadComments(Post post, PostAdapter.CommentLoadCallback callback) {
        if (post.getPostId() == null) {
            if (callback != null) {
                callback.onError("Post ID not found");
            }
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
                    if (callback != null) {
                        callback.onError("Failed to load comments");
                    }
                });
    }

    @Override
    public void onSendComment(Post post, String commentText, String parentCommentId, PostAdapter.CommentSendCallback callback) {
        // Không hỗ trợ gửi comment trực tiếp từ tab Đã lưu
        if (callback != null) {
            callback.onError("Not supported from saved posts");
        }
    }

    @Override
    public void onLoadReplies(com.example.friendzy.models.Comment comment, com.example.friendzy.adapters.CommentAdapter.ReplyLoadCallback callback) {
        if (comment.getCommentId() == null) {
            if (callback != null) {
                callback.onError("Comment ID not found");
            }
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
                    if (callback != null) {
                        callback.onError("Failed to load replies");
                    }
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
}

