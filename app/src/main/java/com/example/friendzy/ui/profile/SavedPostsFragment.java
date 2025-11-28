package com.example.friendzy.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.adapters.PostGridAdapter;
import com.example.friendzy.models.Post;
import com.example.friendzy.repositories.PostRepository;
import java.util.ArrayList;
import java.util.List;

public class SavedPostsFragment extends Fragment {
    
    private static final String ARG_USER_ID = "user_id";
    
    private RecyclerView rvPosts;
    private ProgressBar progressBar;
    private TextView tvEmptyState;
    private PostGridAdapter adapter;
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
        return inflater.inflate(R.layout.fragment_profile_posts, container, false);
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        rvPosts = view.findViewById(R.id.rvPosts);
        progressBar = view.findViewById(R.id.progressBar);
        tvEmptyState = view.findViewById(R.id.tvEmptyState);
        
        // Setup RecyclerView
        rvPosts.setLayoutManager(new GridLayoutManager(requireContext(), 3));
        adapter = new PostGridAdapter(posts, (post, position) -> {
            // TODO: Open post detail
        });
        rvPosts.setAdapter(adapter);
        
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
                    
                    if (task.isSuccessful() && task.getResult() != null) {
                        List<Post> savedPosts = task.getResult();
                        if (savedPosts.isEmpty()) {
                            showEmptyState();
                        } else {
                            hideEmptyState();
                            posts.clear();
                            posts.addAll(savedPosts);
                            adapter.updatePosts(posts);
                        }
                    } else {
                        showEmptyState();
                    }
                });
    }
    
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        rvPosts.setVisibility(show ? View.GONE : View.VISIBLE);
    }
    
    private void showEmptyState() {
        tvEmptyState.setText(R.string.no_saved_posts_yet);
        tvEmptyState.setVisibility(View.VISIBLE);
        rvPosts.setVisibility(View.GONE);
    }
    
    private void hideEmptyState() {
        tvEmptyState.setVisibility(View.GONE);
        rvPosts.setVisibility(View.VISIBLE);
    }
}

