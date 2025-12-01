package com.example.friendzy.ui.chat;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.example.friendzy.R;
import com.example.friendzy.adapters.ConversationAdapter;
import com.example.friendzy.models.Conversation;
import com.example.friendzy.repositories.MessageRepository;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.ArrayList;
import java.util.List;

public class ConversationsActivity extends AppCompatActivity implements ConversationAdapter.OnConversationClickListener {
    private static final String TAG = "ConversationsActivity";
    
    private MaterialToolbar toolbar;
    private RecyclerView rvConversations;
    private SwipeRefreshLayout swipeRefreshLayout;
    private ProgressBar progressBar;
    private View emptyStateLayout;
    private TextView tvEmptyMessage;
    
    private MessageRepository messageRepository;
    private ConversationAdapter conversationAdapter;
    private List<Conversation> conversations;
    private ListenerRegistration conversationsListener;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conversations);
        
        messageRepository = new MessageRepository();
        conversations = new ArrayList<>();
        
        initViews();
        setupToolbar();
        setupRecyclerView();
        setupSwipeRefresh();
        loadConversations();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        rvConversations = findViewById(R.id.rvConversations);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        progressBar = findViewById(R.id.progressBar);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle("Messages");
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
        
        // Handle menu item clicks
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_new_chat) {
                openNewChat();
                return true;
            }
            return false;
        });
    }
    
    private void openNewChat() {
        Intent intent = NewChatActivity.createIntent(this);
        startActivity(intent);
    }
    
    private void setupRecyclerView() {
        conversationAdapter = new ConversationAdapter(conversations, this);
        rvConversations.setLayoutManager(new LinearLayoutManager(this));
        rvConversations.setAdapter(conversationAdapter);
    }
    
    private void setupSwipeRefresh() {
        swipeRefreshLayout.setOnRefreshListener(this::loadConversations);
    }
    
    private void loadConversations() {
        showLoading();
        
        // Setup real-time listener
        conversationsListener = messageRepository.listenToConversations(
            new MessageRepository.OnConversationsUpdateListener() {
                @Override
                public void onConversationsUpdated(List<Conversation> updatedConversations) {
                    hideLoading();
                    conversations.clear();
                    conversations.addAll(updatedConversations);
                    conversationAdapter.updateConversations(conversations);
                    
                    if (conversations.isEmpty()) {
                        showEmptyState();
                        tvEmptyMessage.setText("No conversations yet\nStart chatting with friends!");
                    } else {
                        hideEmptyState();
                    }
                }
                
                @Override
                public void onError(String error) {
                    hideLoading();
                    Log.e(TAG, "Error loading conversations: " + error);
                    android.widget.Toast.makeText(ConversationsActivity.this, 
                        "Error: " + error, android.widget.Toast.LENGTH_LONG).show();
                    showEmptyState();
                    tvEmptyMessage.setText("Failed to load conversations\n" + error);
                }
            }
        );
        
        // Check if listener is null (user not logged in)
        if (conversationsListener == null) {
            hideLoading();
            showEmptyState();
            tvEmptyMessage.setText("Please log in to view conversations");
            android.widget.Toast.makeText(this, "User not logged in", android.widget.Toast.LENGTH_SHORT).show();
        }
    }
    
    private void showLoading() {
        if (conversations.isEmpty()) {
            progressBar.setVisibility(View.VISIBLE);
        }
        swipeRefreshLayout.setRefreshing(false);
    }
    
    private void hideLoading() {
        progressBar.setVisibility(View.GONE);
        swipeRefreshLayout.setRefreshing(false);
    }
    
    private void showEmptyState() {
        emptyStateLayout.setVisibility(View.VISIBLE);
        rvConversations.setVisibility(View.GONE);
    }
    
    private void hideEmptyState() {
        emptyStateLayout.setVisibility(View.GONE);
        rvConversations.setVisibility(View.VISIBLE);
    }
    
    @Override
    public void onConversationClick(Conversation conversation) {
        // Open chat activity
        if (conversation.getOtherUserId() != null) {
            Intent intent = ChatActivity.createIntent(
                this,
                conversation.getOtherUserId(),
                conversation.getOtherUserName()
            );
            startActivity(intent);
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Remove listener when activity is destroyed
        if (conversationsListener != null) {
            conversationsListener.remove();
        }
    }
    
    public static Intent createIntent(Context context) {
        return new Intent(context, ConversationsActivity.class);
    }
}
