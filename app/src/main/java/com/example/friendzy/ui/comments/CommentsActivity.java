package com.example.friendzy.ui.comments;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.adapters.CommentAdapter;
import com.example.friendzy.models.Comment;
import com.example.friendzy.models.Post;
import com.example.friendzy.repositories.CommentRepository;
import com.example.friendzy.repositories.PostRepository;
import com.example.friendzy.ui.profile.ProfileActivity;
import com.example.friendzy.utils.LocaleHelper;
import com.google.android.gms.tasks.Task;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import java.util.ArrayList;
import java.util.List;

/**
 * Activity để hiển thị và quản lý comments của một post
 */
public class CommentsActivity extends AppCompatActivity implements CommentAdapter.CommentInteractionListener {
    private static final String TAG = "CommentsActivity";
    private static final String EXTRA_POST_ID = "post_id";
    private static final int COMMENTS_PER_PAGE = 20;
    
    private MaterialToolbar toolbar;
    private RecyclerView rvComments;
    private ProgressBar progressBar;
    private LinearLayout emptyStateLayout;
    private TextInputEditText etComment;
    private MaterialButton btnSend;
    private LinearLayout replyIndicatorLayout;
    private TextView tvReplyIndicator;
    private android.widget.ImageButton btnCancelReply;
    
    private CommentRepository commentRepository;
    private PostRepository postRepository;
    private CommentAdapter commentAdapter;
    private List<Comment> comments;
    
    private String postId;
    private Comment replyingToComment; // Comment đang reply (null nếu không phải reply)
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        Log.d(TAG, "onCreate started");
        
        try {
            Log.d(TAG, "Setting content view...");
            setContentView(R.layout.activity_comments);
            Log.d(TAG, "Content view set successfully");
            
            // Get post ID from intent
            postId = getIntent().getStringExtra(EXTRA_POST_ID);
            Log.d(TAG, "Post ID from intent: " + postId);
            
            if (postId == null || postId.isEmpty()) {
                Log.e(TAG, "Post ID not found in intent");
                Toast.makeText(this, "Post ID not found", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            
            Log.d(TAG, "Initializing repositories...");
            commentRepository = new CommentRepository();
            postRepository = new PostRepository();
            comments = new ArrayList<>();
            Log.d(TAG, "Repositories initialized");
            
            Log.d(TAG, "Initializing views...");
            initViews();
            Log.d(TAG, "Views initialized");
            
            // Check if views were initialized successfully
            if (toolbar == null || rvComments == null) {
                Log.e(TAG, "Failed to initialize views - toolbar: " + (toolbar != null) + ", rvComments: " + (rvComments != null));
                Toast.makeText(this, "Failed to initialize views", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            
            Log.d(TAG, "Setting up toolbar...");
            setupToolbar();
            Log.d(TAG, "Setting up RecyclerView...");
            setupRecyclerView();
            Log.d(TAG, "Setting up input...");
            setupInput();
            Log.d(TAG, "Loading comments...");
            loadComments();
            Log.d(TAG, "onCreate completed successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate", e);
            e.printStackTrace();
            Toast.makeText(this, "Error: " + (e.getMessage() != null ? e.getMessage() : "Unknown error"), Toast.LENGTH_LONG).show();
            finish();
        } catch (Error e) {
            Log.e(TAG, "Fatal error in onCreate", e);
            e.printStackTrace();
            Toast.makeText(this, "Fatal error: " + (e.getMessage() != null ? e.getMessage() : "Unknown error"), Toast.LENGTH_LONG).show();
            finish();
        }
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        rvComments = findViewById(R.id.rvComments);
        progressBar = findViewById(R.id.progressBar);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);
        etComment = findViewById(R.id.etComment);
        btnSend = findViewById(R.id.btnSend);
        replyIndicatorLayout = findViewById(R.id.replyIndicatorLayout);
        
        // Get views inside replyIndicatorLayout
        if (replyIndicatorLayout != null) {
            tvReplyIndicator = replyIndicatorLayout.findViewById(R.id.tvReplyIndicator);
            btnCancelReply = replyIndicatorLayout.findViewById(R.id.btnCancelReply);
        }
        
        Log.d(TAG, "Views initialized - toolbar: " + (toolbar != null) + 
                ", rvComments: " + (rvComments != null) +
                ", etComment: " + (etComment != null) +
                ", btnSend: " + (btnSend != null) +
                ", replyIndicatorLayout: " + (replyIndicatorLayout != null));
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
        commentAdapter = new CommentAdapter(comments, this);
        rvComments.setLayoutManager(new LinearLayoutManager(this));
        rvComments.setAdapter(commentAdapter);
    }
    
    private void setupInput() {
        // Enable/disable send button based on text input
        if (etComment != null && btnSend != null) {
            etComment.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (btnSend != null) {
                        btnSend.setEnabled(s != null && s.toString().trim().length() > 0);
                    }
                }
                
                @Override
                public void afterTextChanged(Editable s) {}
            });
            
            // Send button click
            btnSend.setOnClickListener(v -> sendComment());
        }
        
        // Cancel reply button
        if (btnCancelReply != null) {
            btnCancelReply.setOnClickListener(v -> cancelReply());
        }
    }
    
    private void loadComments() {
        showLoading(true);
        hideEmptyState();
        
        commentRepository.getPostComments(postId, COMMENTS_PER_PAGE)
                .addOnCompleteListener(task -> {
                    showLoading(false);
                    
                    if (task.isSuccessful() && task.getResult() != null) {
                        List<Comment> loadedComments = task.getResult();
                        comments.clear();
                        comments.addAll(loadedComments);
                        commentAdapter.updateComments(comments);
                        
                        if (comments.isEmpty()) {
                            showEmptyState();
                        } else {
                            hideEmptyState();
                        }
                    } else {
                        Log.e(TAG, "Error loading comments", task.getException());
                        Toast.makeText(this, "Failed to load comments", Toast.LENGTH_SHORT).show();
                        showEmptyState();
                    }
                });
    }
    
    private void sendComment() {
        String text = etComment.getText() != null ? etComment.getText().toString().trim() : "";
        if (text.isEmpty()) {
            return;
        }
        
        String parentCommentId = replyingToComment != null ? replyingToComment.getCommentId() : null;
        
        // Disable send button while sending
        btnSend.setEnabled(false);
        
        commentRepository.addComment(postId, text, parentCommentId)
                .addOnCompleteListener(task -> {
                    btnSend.setEnabled(true);
                    
                    if (task.isSuccessful()) {
                        // Clear input
                        etComment.setText("");
                        
                        // Cancel reply mode if active
                        cancelReply();
                        
                        // Reload comments
                        loadComments();
                        
                        Toast.makeText(this, "Comment added", Toast.LENGTH_SHORT).show();
                    } else {
                        Log.e(TAG, "Error adding comment", task.getException());
                        Toast.makeText(this, "Failed to add comment", Toast.LENGTH_SHORT).show();
                    }
                });
    }
    
    private void cancelReply() {
        replyingToComment = null;
        if (replyIndicatorLayout != null) {
            replyIndicatorLayout.setVisibility(View.GONE);
        }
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
        if (rvComments != null) {
            rvComments.setVisibility(View.GONE);
        }
    }
    
    private void hideEmptyState() {
        if (emptyStateLayout != null) {
            emptyStateLayout.setVisibility(View.GONE);
        }
        if (rvComments != null) {
            rvComments.setVisibility(View.VISIBLE);
        }
    }
    
    // CommentAdapter.CommentInteractionListener implementation
    @Override
    public void onLikeClick(Comment comment, int position) {
        if (comment.getCommentId() == null) {
            return;
        }
        
        boolean currentlyLiked = comment.isLiked();
        
        // Optimistic update
        comment.setLiked(!currentlyLiked);
        comment.setLikeCount(currentlyLiked ? comment.getLikeCount() - 1 : comment.getLikeCount() + 1);
        commentAdapter.updateComment(position, comment);
        
        // Perform actual like/unlike
        Task<Void> task = currentlyLiked
                ? commentRepository.unlikeComment(comment.getCommentId())
                : commentRepository.likeComment(comment.getCommentId());
        
        task.addOnSuccessListener(aVoid -> {
            // Success - UI already updated
        }).addOnFailureListener(e -> {
            // Revert optimistic update
            Log.e(TAG, "Error " + (currentlyLiked ? "unliking" : "liking") + " comment", e);
            comment.setLiked(currentlyLiked);
            comment.setLikeCount(currentlyLiked ? comment.getLikeCount() + 1 : comment.getLikeCount() - 1);
            commentAdapter.updateComment(position, comment);
            Toast.makeText(this, "Failed to " + (currentlyLiked ? "unlike" : "like") + " comment", Toast.LENGTH_SHORT).show();
        });
    }
    
    @Override
    public void onReplyClick(Comment comment) {
        if (comment == null || comment.getCommentId() == null) {
            return;
        }
        
        replyingToComment = comment;
        replyIndicatorLayout.setVisibility(View.VISIBLE);
        
        String replyText = "Replying to @" + (comment.getUsername() != null ? comment.getUsername() : "user");
        if (tvReplyIndicator != null) {
            tvReplyIndicator.setText(replyText);
        }
        
        // Focus on input
        etComment.requestFocus();
        
        // Scroll to bottom to show input
        rvComments.post(() -> {
            if (rvComments.getAdapter() != null && rvComments.getAdapter().getItemCount() > 0) {
                rvComments.smoothScrollToPosition(rvComments.getAdapter().getItemCount() - 1);
            }
        });
    }
    
    @Override
    public void onUserClick(String userId) {
        if (userId == null || userId.isEmpty()) {
            return;
        }
        
        Intent intent = ProfileActivity.createIntent(this, userId);
        startActivity(intent);
    }
    
    @Override
    public void onLoadReplies(Comment comment, CommentAdapter.ReplyLoadCallback callback) {
        if (comment.getCommentId() == null) {
            callback.onError("Comment ID not found");
            return;
        }
        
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
    
    /**
     * Create intent to open CommentsActivity
     */
    public static Intent createIntent(Context context, String postId) {
        Intent intent = new Intent(context, CommentsActivity.class);
        intent.putExtra(EXTRA_POST_ID, postId);
        return intent;
    }
}
