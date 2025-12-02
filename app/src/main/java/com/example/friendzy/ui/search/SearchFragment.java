package com.example.friendzy.ui.search;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.adapters.SearchHistoryAdapter;
import com.example.friendzy.adapters.SearchResultAdapter;
import com.example.friendzy.models.Post;
import com.example.friendzy.models.SearchHistory;
import com.example.friendzy.models.SearchResult;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.SearchRepository;
import com.example.friendzy.ui.post.PostDetailActivity;
import com.example.friendzy.ui.profile.ProfileActivity;
import com.example.friendzy.ui.search.HashtagPostsActivity;
import com.google.android.material.chip.Chip;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SearchFragment extends Fragment {
    private EditText searchEditText;
    private ImageView clearButton;
    private RecyclerView resultsRecyclerView;
    private RecyclerView historyRecyclerView;
    private LinearLayout historyLayout;
    private LinearLayout emptyLayout;
    private ProgressBar progressBar;
    
    private Chip chipAll, chipUsers, chipPosts, chipHashtags;
    
    private SearchResultAdapter resultAdapter;
    private SearchHistoryAdapter historyAdapter;
    private SearchRepository searchRepository;
    
    private Handler searchHandler;
    private Runnable searchRunnable;
    private static final long SEARCH_DELAY = 500; // 500ms delay
    
    private String currentFilter = "all";
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_search, container, false);
        
        initViews(view);
        setupRecyclerViews();
        setupSearchBar();
        setupFilters();
        loadSearchHistory();
        
        return view;
    }
    
    private void initViews(View view) {
        searchEditText = view.findViewById(R.id.searchEditText);
        clearButton = view.findViewById(R.id.clearButton);
        resultsRecyclerView = view.findViewById(R.id.resultsRecyclerView);
        historyRecyclerView = view.findViewById(R.id.historyRecyclerView);
        historyLayout = view.findViewById(R.id.historyLayout);
        emptyLayout = view.findViewById(R.id.emptyLayout);
        progressBar = view.findViewById(R.id.progressBar);
        
        chipAll = view.findViewById(R.id.chipAll);
        chipUsers = view.findViewById(R.id.chipUsers);
        chipPosts = view.findViewById(R.id.chipPosts);
        chipHashtags = view.findViewById(R.id.chipHashtags);
        
        searchRepository = new SearchRepository();
        searchHandler = new Handler(Looper.getMainLooper());
        
        view.findViewById(R.id.clearHistoryButton).setOnClickListener(v -> clearSearchHistory());
    }
    
    private void setupRecyclerViews() {
        // Results RecyclerView
        resultAdapter = new SearchResultAdapter(new SearchResultAdapter.OnItemClickListener() {
            @Override
            public void onUserClick(User user) {
                Intent intent = new Intent(getContext(), ProfileActivity.class);
                intent.putExtra("user_id", user.getUserId());
                startActivity(intent);
            }
            
            @Override
            public void onPostClick(Post post) {
                Intent intent = new Intent(getContext(), PostDetailActivity.class);
                intent.putExtra("post_id", post.getPostId());
                startActivity(intent);
            }
            
            @Override
            public void onHashtagClick(String hashtag) {
                Intent intent = new Intent(getContext(), HashtagPostsActivity.class);
                intent.putExtra("hashtag", hashtag);
                startActivity(intent);
            }
        });
        
        resultsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        resultsRecyclerView.setAdapter(resultAdapter);
        
        // History RecyclerView
        historyAdapter = new SearchHistoryAdapter(new SearchHistoryAdapter.OnItemClickListener() {
            @Override
            public void onHistoryClick(SearchHistory history) {
                searchEditText.setText(history.getQuery());
                performSearch(history.getQuery());
            }
            
            @Override
            public void onDeleteClick(SearchHistory history) {
                // Delete single history item
                historyAdapter.clearHistory();
                loadSearchHistory();
            }
        });
        
        historyRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        historyRecyclerView.setAdapter(historyAdapter);
    }
    
    private void setupSearchBar() {
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearButton.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                
                // Cancel previous search
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }
                
                // Schedule new search
                if (s.length() > 0) {
                    searchRunnable = () -> performSearch(s.toString());
                    searchHandler.postDelayed(searchRunnable, SEARCH_DELAY);
                } else {
                    showHistory();
                }
            }
            
            @Override
            public void afterTextChanged(Editable s) {}
        });
        
        clearButton.setOnClickListener(v -> {
            searchEditText.setText("");
            showHistory();
        });
    }
    
    private void setupFilters() {
        chipAll.setOnClickListener(v -> {
            currentFilter = "all";
            String query = searchEditText.getText().toString();
            if (!query.isEmpty()) {
                performSearch(query);
            }
        });
        
        chipUsers.setOnClickListener(v -> {
            currentFilter = "users";
            String query = searchEditText.getText().toString();
            if (!query.isEmpty()) {
                performSearch(query);
            }
        });
        
        chipPosts.setOnClickListener(v -> {
            currentFilter = "posts";
            String query = searchEditText.getText().toString();
            if (!query.isEmpty()) {
                performSearch(query);
            }
        });
        
        chipHashtags.setOnClickListener(v -> {
            currentFilter = "hashtags";
            String query = searchEditText.getText().toString();
            if (!query.isEmpty()) {
                performSearch(query);
            }
        });
    }
    
    private void performSearch(String query) {
        showLoading();
        
        List<SearchResult> allResults = new ArrayList<>();
        
        if (currentFilter.equals("all") || currentFilter.equals("users")) {
            searchRepository.searchUsers(query, new SearchRepository.SearchUsersCallback() {
                @Override
                public void onSuccess(List<User> users) {
                    for (User user : users) {
                        allResults.add(new SearchResult(user));
                    }
                    checkSearchComplete(query, allResults);
                }
                
                @Override
                public void onError(Exception e) {
                    showError("Error searching users");
                }
            });
        }
        
        if (currentFilter.equals("all") || currentFilter.equals("posts")) {
            searchRepository.searchPosts(query, new SearchRepository.SearchPostsCallback() {
                @Override
                public void onSuccess(List<Post> posts) {
                    for (Post post : posts) {
                        allResults.add(new SearchResult(post));
                    }
                    checkSearchComplete(query, allResults);
                }
                
                @Override
                public void onError(Exception e) {
                    showError("Error searching posts");
                }
            });
        }
        
        if (currentFilter.equals("all") || currentFilter.equals("hashtags")) {
            searchRepository.searchHashtags(query, new SearchRepository.SearchHashtagsCallback() {
                @Override
                public void onSuccess(Map<String, Integer> hashtags) {
                    for (Map.Entry<String, Integer> entry : hashtags.entrySet()) {
                        allResults.add(new SearchResult(entry.getKey(), entry.getValue()));
                    }
                    checkSearchComplete(query, allResults);
                }
                
                @Override
                public void onError(Exception e) {
                    showError("Error searching hashtags");
                }
            });
        }
        
        // Save to history
        String type = query.startsWith("#") ? "hashtag" : 
                     query.startsWith("@") ? "user" : "post";
        searchRepository.saveSearchHistory(query, type);
    }
    
    private void checkSearchComplete(String query, List<SearchResult> results) {
        // Simple check - show results after a delay
        searchHandler.postDelayed(() -> {
            hideLoading();
            if (results.isEmpty()) {
                showEmpty();
            } else {
                showResults(results);
            }
        }, 300);
    }
    
    private void loadSearchHistory() {
        searchRepository.getSearchHistory(new SearchRepository.SearchHistoryCallback() {
            @Override
            public void onSuccess(List<SearchHistory> history) {
                historyAdapter.setHistory(history);
            }
            
            @Override
            public void onError(Exception e) {
                // Ignore error
            }
        });
    }
    
    private void clearSearchHistory() {
        searchRepository.clearSearchHistory(new SearchRepository.ClearHistoryCallback() {
            @Override
            public void onSuccess() {
                historyAdapter.clearHistory();
                Toast.makeText(getContext(), "Search history cleared", Toast.LENGTH_SHORT).show();
            }
            
            @Override
            public void onError(Exception e) {
                showError("Error clearing history");
            }
        });
    }
    
    private void showHistory() {
        historyLayout.setVisibility(View.VISIBLE);
        resultsRecyclerView.setVisibility(View.GONE);
        emptyLayout.setVisibility(View.GONE);
    }
    
    private void showResults(List<SearchResult> results) {
        historyLayout.setVisibility(View.GONE);
        resultsRecyclerView.setVisibility(View.VISIBLE);
        emptyLayout.setVisibility(View.GONE);
        resultAdapter.setResults(results);
    }
    
    private void showEmpty() {
        historyLayout.setVisibility(View.GONE);
        resultsRecyclerView.setVisibility(View.GONE);
        emptyLayout.setVisibility(View.VISIBLE);
    }
    
    private void showLoading() {
        progressBar.setVisibility(View.VISIBLE);
    }
    
    private void hideLoading() {
        progressBar.setVisibility(View.GONE);
    }
    
    private void showError(String message) {
        hideLoading();
        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
    }
}

