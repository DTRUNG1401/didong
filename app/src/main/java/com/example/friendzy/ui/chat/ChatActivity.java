package com.example.friendzy.ui.chat;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.adapters.MessageAdapter;
import com.example.friendzy.models.Conversation;
import com.example.friendzy.models.Message;
import com.example.friendzy.repositories.MessageRepository;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.ArrayList;
import java.util.List;

public class ChatActivity extends AppCompatActivity {
    private static final String TAG = "ChatActivity";
    private static final String EXTRA_USER_ID = "user_id";
    private static final String EXTRA_USERNAME = "username";
    
    private MaterialToolbar toolbar;
    private RecyclerView rvMessages;
    private EditText etMessage;
    private ImageButton btnSend;
    private ProgressBar progressBar;
    private View emptyStateLayout;
    
    private MessageRepository messageRepository;
    private MessageAdapter messageAdapter;
    private List<Message> messages;
    private ListenerRegistration messagesListener;
    
    private String otherUserId;
    private String otherUsername;
    private String conversationId;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        
        // Get data from intent
        otherUserId = getIntent().getStringExtra(EXTRA_USER_ID);
        otherUsername = getIntent().getStringExtra(EXTRA_USERNAME);
        
        if (otherUserId == null || otherUserId.isEmpty()) {
            Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        messageRepository = new MessageRepository();
        messages = new ArrayList<>();
        
        initViews();
        setupToolbar();
        setupRecyclerView();
        setupInput();
        initializeConversation();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        rvMessages = findViewById(R.id.rvMessages);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);
        progressBar = findViewById(R.id.progressBar);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle(otherUsername != null ? otherUsername : "Chat");
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }
    
    private void setupRecyclerView() {
        messageAdapter = new MessageAdapter(messages);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true); // Start from bottom
        rvMessages.setLayoutManager(layoutManager);
        rvMessages.setAdapter(messageAdapter);
    }
    
    private void setupInput() {
        etMessage.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnSend.setEnabled(s != null && s.toString().trim().length() > 0);
            }
            
            @Override
            public void afterTextChanged(Editable s) {}
        });
        
        btnSend.setOnClickListener(v -> sendMessage());
        btnSend.setEnabled(false);
    }
    
    private void initializeConversation() {
        progressBar.setVisibility(View.VISIBLE);
        
        messageRepository.getOrCreateConversation(otherUserId)
                .addOnSuccessListener(conversation -> {
                    conversationId = conversation.getConversationId();
                    loadMessages();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Log.e(TAG, "Error initializing conversation", e);
                    Toast.makeText(this, "Failed to load conversation", Toast.LENGTH_SHORT).show();
                    finish();
                });
    }
    
    private void loadMessages() {
        Log.d(TAG, "Setting up real-time listener for conversationId: " + conversationId);
        
        // Setup real-time listener for messages
        messagesListener = messageRepository.listenToMessages(
            conversationId,
            new MessageRepository.OnMessagesUpdateListener() {
                @Override
                public void onMessagesUpdated(List<Message> updatedMessages) {
                    Log.d(TAG, "Messages updated: " + updatedMessages.size() + " messages");
                    progressBar.setVisibility(View.GONE);
                    messages.clear();
                    messages.addAll(updatedMessages);
                    messageAdapter.updateMessages(messages);
                    
                    if (messages.isEmpty()) {
                        showEmptyState();
                    } else {
                        hideEmptyState();
                        // Scroll to bottom
                        rvMessages.scrollToPosition(messages.size() - 1);
                    }
                    
                    // Mark messages as read
                    markMessagesAsRead();
                }
                
                @Override
                public void onError(String error) {
                    progressBar.setVisibility(View.GONE);
                    Log.e(TAG, "Error loading messages: " + error);
                    Toast.makeText(ChatActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
                }
            }
        );
    }
    
    private void sendMessage() {
        String messageText = etMessage.getText().toString().trim();
        if (messageText.isEmpty()) {
            return;
        }
        
        Log.d(TAG, "Sending message: " + messageText);
        
        // Disable send button
        btnSend.setEnabled(false);
        
        messageRepository.sendMessage(conversationId, otherUserId, messageText)
                .addOnSuccessListener(messageId -> {
                    Log.d(TAG, "Message sent successfully: " + messageId);
                    // Clear input
                    etMessage.setText("");
                    btnSend.setEnabled(false);
                    
                    // Scroll to bottom (will be triggered by real-time listener)
                })
                .addOnFailureListener(e -> {
                    btnSend.setEnabled(true);
                    Log.e(TAG, "Error sending message", e);
                    Toast.makeText(this, "Failed to send message: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
    
    private void markMessagesAsRead() {
        if (conversationId != null) {
            messageRepository.markConversationAsRead(conversationId)
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error marking messages as read", e);
                    });
        }
    }
    
    private void showEmptyState() {
        emptyStateLayout.setVisibility(View.VISIBLE);
        rvMessages.setVisibility(View.GONE);
    }
    
    private void hideEmptyState() {
        emptyStateLayout.setVisibility(View.GONE);
        rvMessages.setVisibility(View.VISIBLE);
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Remove listener when activity is destroyed
        if (messagesListener != null) {
            messagesListener.remove();
        }
    }
    
    public static Intent createIntent(Context context, String userId, String username) {
        Intent intent = new Intent(context, ChatActivity.class);
        intent.putExtra(EXTRA_USER_ID, userId);
        intent.putExtra(EXTRA_USERNAME, username);
        return intent;
    }
}
