package com.example.friendzy.ui.home;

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
import com.example.friendzy.ui.profile.ProfileActivity;
import com.google.firebase.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment implements PostAdapter.OnPostInteractionListener {
    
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
    private static final int POSTS_PER_PAGE = 10;
    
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
        
        // Load more when scrolling to bottom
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
        if (isLoading || isLastPage || lastPostTime == null) return;
        
        isLoading = true;
        
        postRepository.getMoreFeedPosts(lastPostTime, POSTS_PER_PAGE)
                .addOnCompleteListener(task -> {
                    isLoading = false;
                    
                    if (task.isSuccessful() && task.getResult() != null) {
                        List<Post> newPosts = task.getResult();
                        if (!newPosts.isEmpty()) {
                            posts.addAll(newPosts);
                            postAdapter.addPosts(newPosts);
                            
                            // Update last post time
                            lastPostTime = newPosts.get(newPosts.size() - 1).getCreatedAt();
                            isLastPage = newPosts.size() < POSTS_PER_PAGE;
                        } else {
                            isLastPage = true;
                        }
                    }
                });
    }
    
    private void refreshPosts() {
        posts.clear();
        postAdapter.updatePosts(posts);
        isLastPage = false;
        lastPostTime = null;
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
        // TODO: Implement like/unlike
        Toast.makeText(getContext(), "Like feature coming soon", Toast.LENGTH_SHORT).show();
    }
    
    @Override
    public void onCommentClick(Post post) {
        // TODO: Implement comment
        Toast.makeText(getContext(), "Comment feature coming soon", Toast.LENGTH_SHORT).show();
    }
    
    @Override
    public void onShareClick(Post post) {
        // TODO: Implement share
        Toast.makeText(getContext(), "Share feature coming soon", Toast.LENGTH_SHORT).show();
    }
    
    @Override
    public void onSaveClick(Post post) {
        // TODO: Implement save
        Toast.makeText(getContext(), "Save feature coming soon", Toast.LENGTH_SHORT).show();
    }
    
    @Override
    public void onMoreClick(Post post) {
        // TODO: Implement more options
        Toast.makeText(getContext(), "More options coming soon", Toast.LENGTH_SHORT).show();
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
}
