package com.example.friendzy.ui.chat;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.adapters.UserSearchAdapter;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.UserRepository;
import com.google.android.material.appbar.MaterialToolbar;
import java.util.ArrayList;
import java.util.List;

public class NewChatActivity extends AppCompatActivity implements UserSearchAdapter.OnUserClickListener {
    private static final String TAG = "NewChatActivity";
    
    private MaterialToolbar toolbar;
    private EditText etSearch;
    private RecyclerView rvUsers;
    private ProgressBar progressBar;
    private View emptyStateLayout;
    private TextView tvEmptyMessage;
    
    private UserRepository userRepository;
    private UserSearchAdapter userAdapter;
    private List<User> users;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_chat);
        
        userRepository = new UserRepository();
        users = new ArrayList<>();
        
        initViews();
        setupToolbar();
        setupRecyclerView();
        setupSearch();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        etSearch = findViewById(R.id.etSearch);
        rvUsers = findViewById(R.id.rvUsers);
        progressBar = findViewById(R.id.progressBar);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle("New Chat");
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }
    
    private void setupRecyclerView() {
        userAdapter = new UserSearchAdapter(users, this);
        rvUsers.setLayoutManager(new LinearLayoutManager(this));
        rvUsers.setAdapter(userAdapter);
    }
    
    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim();
                if (query.length() >= 2) {
                    searchUsers(query);
                } else {
                    users.clear();
                    userAdapter.notifyDataSetChanged();
                    showEmptyState("Type at least 2 characters to search");
                }
            }
            
            @Override
            public void afterTextChanged(Editable s) {}
        });
        
        // Focus on search field
        etSearch.requestFocus();
    }
    
    private void searchUsers(String query) {
        showLoading();
        
        userRepository.searchUsers(query)
            .addOnSuccessListener(searchResults -> {
                hideLoading();
                users.clear();
                users.addAll(searchResults);
                userAdapter.notifyDataSetChanged();
                
                if (users.isEmpty()) {
                    showEmptyState("No users found");
                } else {
                    hideEmptyState();
                }
            })
            .addOnFailureListener(e -> {
                hideLoading();
                Log.e(TAG, "Error searching users", e);
                showEmptyState("Failed to search users");
            });
    }
    
    private void showLoading() {
        progressBar.setVisibility(View.VISIBLE);
        rvUsers.setVisibility(View.GONE);
        emptyStateLayout.setVisibility(View.GONE);
    }
    
    private void hideLoading() {
        progressBar.setVisibility(View.GONE);
    }
    
    private void showEmptyState(String message) {
        emptyStateLayout.setVisibility(View.VISIBLE);
        rvUsers.setVisibility(View.GONE);
        tvEmptyMessage.setText(message);
    }
    
    private void hideEmptyState() {
        emptyStateLayout.setVisibility(View.GONE);
        rvUsers.setVisibility(View.VISIBLE);
    }
    
    @Override
    public void onUserClick(User user) {
        // Open chat with selected user
        Intent intent = ChatActivity.createIntent(this, user.getUserId(), user.getUsername());
        startActivity(intent);
        finish(); // Close search activity
    }
    
    public static Intent createIntent(Context context) {
        return new Intent(context, NewChatActivity.class);
    }
}
