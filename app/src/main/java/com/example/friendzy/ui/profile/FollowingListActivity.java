package com.example.friendzy.ui.profile;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.example.friendzy.R;
import com.example.friendzy.adapters.UserAdapter;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.FollowRepository;
import com.example.friendzy.utils.LocaleHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity hiển thị danh sách following của một user
 */
public class FollowingListActivity extends AppCompatActivity implements UserAdapter.OnUserInteractionListener {
    
    public static final String EXTRA_USER_ID = "user_id";
    private static final String TAG = "FollowingListActivity";
    private static final int USERS_PER_PAGE = 20;
    
    private MaterialToolbar toolbar;
    private RecyclerView rvUsers;
    private SwipeRefreshLayout swipeRefreshLayout;
    private ProgressBar progressBar;
    private TextView tvEmptyState;
    
    private FollowRepository followRepository;
    private UserAdapter userAdapter;
    private List<User> users;
    private String userId;
    private String currentUserId;
    private boolean isLoading = false;
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_users_list);
        
        userId = getIntent().getStringExtra(EXTRA_USER_ID);
        if (userId == null) {
            Toast.makeText(this, getString(R.string.error_user_id_not_found), Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        currentUserId = firebaseUser != null ? firebaseUser.getUid() : null;
        
        followRepository = new FollowRepository();
        users = new ArrayList<>();
        
        initViews();
        setupToolbar();
        setupRecyclerView();
        setupSwipeRefresh();
        loadFollowing();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        rvUsers = findViewById(R.id.rvUsers);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        progressBar = findViewById(R.id.progressBar);
        tvEmptyState = findViewById(R.id.tvEmptyState);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle(getString(R.string.following));
        }
    }
    
    private void setupRecyclerView() {
        userAdapter = new UserAdapter(users, this, currentUserId != null && !currentUserId.equals(userId), currentUserId);
        rvUsers.setLayoutManager(new LinearLayoutManager(this));
        rvUsers.setAdapter(userAdapter);
    }
    
    private void setupSwipeRefresh() {
        swipeRefreshLayout.setColorSchemeResources(R.color.primary);
        swipeRefreshLayout.setOnRefreshListener(() -> {
            refreshFollowing();
        });
    }
    
    private void loadFollowing() {
        if (isLoading) return;
        
        isLoading = true;
        showLoading(true);
        showEmptyState(false);
        
        followRepository.getFollowing(userId, USERS_PER_PAGE)
                .addOnCompleteListener(task -> {
                    isLoading = false;
                    showLoading(false);
                    swipeRefreshLayout.setRefreshing(false);
                    
                    if (task.isSuccessful()) {
                        List<User> newUsers = task.getResult();
                        if (newUsers != null && !newUsers.isEmpty()) {
                            users.clear();
                            users.addAll(newUsers);
                            userAdapter.updateUsers(users);
                            showEmptyState(false);
                        } else {
                            showEmptyState(true);
                        }
                    } else {
                        Log.e(TAG, "Error loading following", task.getException());
                        Toast.makeText(this, getString(R.string.error_load_following_failed), Toast.LENGTH_SHORT).show();
                        showEmptyState(true);
                    }
                });
    }
    
    private void refreshFollowing() {
        loadFollowing();
    }
    
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }
    
    private void showEmptyState(boolean show) {
        tvEmptyState.setVisibility(show ? View.VISIBLE : View.GONE);
        rvUsers.setVisibility(show ? View.GONE : View.VISIBLE);
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    @Override
    public void onUserClick(User user) {
        Intent intent = ProfileActivity.createIntent(this, user.getUserId());
        startActivity(intent);
    }
    
    @Override
    public void onFollowClick(User user, int position) {
        followRepository.followUser(user.getUserId())
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, getString(R.string.followed_user, user.getUsername()), Toast.LENGTH_SHORT).show();
                        // Update button state in adapter
                        userAdapter.notifyItemChanged(position);
                    } else {
                        Log.e(TAG, "Error following user", task.getException());
                        Toast.makeText(this, getString(R.string.error_follow_failed), Toast.LENGTH_SHORT).show();
                    }
                });
    }
    
    @Override
    public void onUnfollowClick(User user, int position) {
        followRepository.unfollowUser(user.getUserId())
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, getString(R.string.unfollowed_user, user.getUsername()), Toast.LENGTH_SHORT).show();
                        // Update button state in adapter
                        userAdapter.notifyItemChanged(position);
                    } else {
                        Log.e(TAG, "Error unfollowing user", task.getException());
                        Toast.makeText(this, getString(R.string.error_unfollow_failed), Toast.LENGTH_SHORT).show();
                    }
                });
    }
}

