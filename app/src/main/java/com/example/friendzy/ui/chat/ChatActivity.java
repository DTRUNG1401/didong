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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.friendzy.R;
import com.example.friendzy.adapters.MessageAdapter;
import com.example.friendzy.models.Conversation;
import com.example.friendzy.models.Message;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.MessageRepository;
import com.example.friendzy.repositories.UserRepository;
import com.example.friendzy.ui.profile.ProfileActivity;
import com.example.friendzy.utils.VideoUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.ArrayList;
import java.util.List;

public class ChatActivity extends AppCompatActivity {
    private static final String TAG = "ChatActivity";
    private static final String EXTRA_USER_ID = "user_id";
    private static final String EXTRA_USERNAME = "username";
    
    private static final int PICK_IMAGE_REQUEST = 1;
    private static final int PICK_VIDEO_REQUEST = 2;
    private static final int PERMISSION_REQUEST_CODE = 100;
    
    private DrawerLayout drawerLayout;
    private MaterialToolbar toolbar;
    private RecyclerView rvMessages;
    private EditText etMessage;
    private ImageButton btnSend, btnAttach, btnChatSettings;
    private ProgressBar progressBar;
    private View emptyStateLayout;
    private TextView tvTypingIndicator;
    private View uploadProgressLayout;
    private TextView tvUploadProgress;
    
    // Sidebar views
    private ImageView ivUserAvatar;
    private TextView tvUserName;
    private TextView tvUserStatus;
    private LinearLayout btnViewProfile;
    private LinearLayout btnSearchInChat;
    private LinearLayout btnMediaGallery;
    private LinearLayout btnMuteNotifications;
    private LinearLayout btnClearChat;
    private LinearLayout btnBlockUser;
    private SwitchMaterial switchMute;
    
    private MessageRepository messageRepository;
    private UserRepository userRepository;
    private MessageAdapter messageAdapter;
    private List<Message> messages;
    private ListenerRegistration messagesListener;
    private ListenerRegistration conversationListener;
    
    private android.os.Handler typingHandler;
    private Runnable typingRunnable;
    
    private String otherUserId;
    private String otherUsername;
    private String conversationId;
    private boolean isMuted = false;
    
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
        userRepository = new UserRepository();
        messages = new ArrayList<>();
        
        initViews();
        setupToolbar();
        setupRecyclerView();
        setupInput();
        setupSidebar();
        setupBackPressHandler();
        initializeConversation();
        loadOtherUserProfile();
    }
    
    private void initViews() {
        drawerLayout = findViewById(R.id.drawerLayout);
        toolbar = findViewById(R.id.toolbar);
        rvMessages = findViewById(R.id.rvMessages);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);
        btnAttach = findViewById(R.id.btnAttach);
        btnChatSettings = findViewById(R.id.btnChatSettings);
        progressBar = findViewById(R.id.progressBar);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);
        tvTypingIndicator = findViewById(R.id.tvTypingIndicator);
        uploadProgressLayout = findViewById(R.id.uploadProgressLayout);
        tvUploadProgress = findViewById(R.id.tvUploadProgress);
        
        // Sidebar views
        ivUserAvatar = findViewById(R.id.ivUserAvatar);
        tvUserName = findViewById(R.id.tvUserName);
        tvUserStatus = findViewById(R.id.tvUserStatus);
        btnViewProfile = findViewById(R.id.btnViewProfile);
        btnSearchInChat = findViewById(R.id.btnSearchInChat);
        btnMediaGallery = findViewById(R.id.btnMediaGallery);
        btnMuteNotifications = findViewById(R.id.btnMuteNotifications);
        btnClearChat = findViewById(R.id.btnClearChat);
        btnBlockUser = findViewById(R.id.btnBlockUser);
        switchMute = findViewById(R.id.switchMute);
        
        typingHandler = new android.os.Handler();
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle(otherUsername != null ? otherUsername : "Chat");
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
        
        btnChatSettings.setOnClickListener(v -> {
            if (drawerLayout.isDrawerOpen(GravityCompat.END)) {
                drawerLayout.closeDrawer(GravityCompat.END);
            } else {
                drawerLayout.openDrawer(GravityCompat.END);
            }
        });
    }
    
    private void setupRecyclerView() {
        messageAdapter = new MessageAdapter(messages);
        messageAdapter.setOnMessageClickListener(new MessageAdapter.OnMessageClickListener() {
            @Override
            public void onImageClick(String imageUrl) {
                // Open image in full screen
                Intent intent = MediaViewerActivity.createIntent(ChatActivity.this, imageUrl, "image");
                startActivity(intent);
            }
            
            @Override
            public void onVideoClick(String videoUrl) {
                // Open video in full screen
                Intent intent = MediaViewerActivity.createIntent(ChatActivity.this, videoUrl, "video");
                startActivity(intent);
            }
        });
        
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
                btnSend.setEnabled(s != null && !s.toString().trim().isEmpty());
                
                // Update typing indicator
                if (conversationId != null) {
                    boolean isTyping = s != null && s.length() > 0;
                    updateTypingIndicator(isTyping);
                }
            }
            
            @Override
            public void afterTextChanged(Editable s) {}
        });
        
        btnSend.setOnClickListener(v -> sendMessage());
        btnSend.setEnabled(false);
        
        btnAttach.setOnClickListener(v -> showMediaOptions());
    }
    
    private void setupSidebar() {
        // View Profile
        btnViewProfile.setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.END);
            Intent intent = ProfileActivity.createIntent(this, otherUserId);
            startActivity(intent);
        });
        
        // Search in Chat
        btnSearchInChat.setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.END);
            Toast.makeText(this, R.string.feature_coming_soon, Toast.LENGTH_SHORT).show();
        });
        
        // Media Gallery
        btnMediaGallery.setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.END);
            Toast.makeText(this, R.string.feature_coming_soon, Toast.LENGTH_SHORT).show();
        });
        
        // Mute Notifications
        switchMute.setChecked(isMuted);
        switchMute.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isMuted = isChecked;
            String message = isChecked ? "Notifications muted" : "Notifications enabled";
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            // TODO: Save mute preference to SharedPreferences or Firestore
        });
        
        btnMuteNotifications.setOnClickListener(v -> switchMute.setChecked(!switchMute.isChecked()));
        
        // Clear Chat
        btnClearChat.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.clear_chat)
                    .setMessage(R.string.clear_chat_confirmation)
                    .setPositiveButton(R.string.ok, (dialog, which) -> {
                        clearChat();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });
        
        // Block User
        btnBlockUser.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.block_user)
                    .setMessage(R.string.block_user_confirmation)
                    .setPositiveButton(R.string.ok, (dialog, which) -> {
                        blockUser();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });
    }
    
    private void loadOtherUserProfile() {
        userRepository.getUser(otherUserId)
                .addOnSuccessListener(user -> {
                    if (user != null) {
                        updateSidebarUserInfo(user);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading user profile", e);
                });
    }
    
    private void updateSidebarUserInfo(User user) {
        tvUserName.setText(user.getDisplayName());
        
        // Load avatar
        if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
            Glide.with(this)
                    .load(user.getAvatarUrl())
                    .placeholder(R.drawable.ic_profile_placeholder)
                    .error(R.drawable.ic_profile_placeholder)
                    .into(ivUserAvatar);
        }
        
        // TODO: Update online status based on user's last seen
        tvUserStatus.setText(R.string.offline);
    }
    
    private void clearChat() {
        if (conversationId == null) return;
        
        messageRepository.clearConversation(conversationId)
                .addOnSuccessListener(aVoid -> {
                    drawerLayout.closeDrawer(GravityCompat.END);
                    Toast.makeText(this, R.string.chat_cleared, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error clearing chat", e);
                    Toast.makeText(this, "Failed to clear chat", Toast.LENGTH_SHORT).show();
                });
    }
    
    private void blockUser() {
        // TODO: Implement block user functionality
        drawerLayout.closeDrawer(GravityCompat.END);
        Toast.makeText(this, R.string.user_blocked, Toast.LENGTH_SHORT).show();
        finish();
    }
    
    private void showMediaOptions() {
        String[] options = {"Choose Image", "Choose Video"};
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Send Media")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        pickImage();
                    } else {
                        pickVideo();
                    }
                })
                .show();
    }
    
    private void pickImage() {
        if (checkPermissions()) {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            startActivityForResult(intent, PICK_IMAGE_REQUEST);
        } else {
            requestPermissions();
        }
    }
    
    private void pickVideo() {
        if (checkPermissions()) {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("video/*");
            startActivityForResult(intent, PICK_VIDEO_REQUEST);
        } else {
            requestPermissions();
        }
    }
    
    private boolean checkPermissions() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            // Android 13+
            return androidx.core.content.ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.READ_MEDIA_IMAGES) == android.content.pm.PackageManager.PERMISSION_GRANTED;
        } else {
            // Android 12 and below
            return androidx.core.content.ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.READ_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED;
        }
    }
    
    private void requestPermissions() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            // Android 13+
            androidx.core.app.ActivityCompat.requestPermissions(this,
                    new String[]{
                            android.Manifest.permission.READ_MEDIA_IMAGES,
                            android.Manifest.permission.READ_MEDIA_VIDEO
                    },
                    PERMISSION_REQUEST_CODE);
        } else {
            // Android 12 and below
            androidx.core.app.ActivityCompat.requestPermissions(this,
                    new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE},
                    PERMISSION_REQUEST_CODE);
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @androidx.annotation.NonNull String[] permissions,
                                           @androidx.annotation.NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Permission granted", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Permission denied. Cannot access media files.", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (resultCode == RESULT_OK && data != null && data.getData() != null) {
            android.net.Uri fileUri = data.getData();
            
            if (requestCode == PICK_IMAGE_REQUEST) {
                sendImageMessage(fileUri);
            } else if (requestCode == PICK_VIDEO_REQUEST) {
                sendVideoMessage(fileUri);
            }
        }
    }
    
    private void sendImageMessage(android.net.Uri imageUri) {
        showUploadProgress("Uploading image...");
        
        messageRepository.uploadImage(imageUri, conversationId)
                .addOnSuccessListener(imageUrl -> {
                    messageRepository.sendImageMessage(conversationId, otherUserId, imageUrl)
                            .addOnSuccessListener(messageId -> {
                                hideUploadProgress();
                                Log.d(TAG, "Image message sent: " + messageId);
                            })
                            .addOnFailureListener(e -> {
                                hideUploadProgress();
                                Log.e(TAG, "Error sending image message", e);
                                Toast.makeText(this, "Failed to send image", Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    hideUploadProgress();
                    Log.e(TAG, "Error uploading image", e);
                    Toast.makeText(this, "Failed to upload image", Toast.LENGTH_SHORT).show();
                });
    }
    
    private void sendVideoMessage(android.net.Uri videoUri) {
        if (videoUri == null) {
            return;
        }
        
        showUploadProgress("Compressing video...");
        
        // Chuẩn bị file output cho video đã nén
        java.io.File outputDir = getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES);
        if (outputDir == null) {
            outputDir = getFilesDir();
        }
        java.io.File compressedDir = new java.io.File(outputDir, "chat_compressed_videos");
        if (!compressedDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            compressedDir.mkdirs();
        }
        String outputFileName = "chat_compressed_" + System.currentTimeMillis() + ".mp4";
        java.io.File compressedFile = new java.io.File(compressedDir, outputFileName);
        
        VideoUtils.VideoInfo videoInfo = VideoUtils.getVideoInfo(this, videoUri);
        
        VideoUtils.compressVideo(
                this,
                videoUri,
                compressedFile,
                new VideoUtils.CompressionListener() {
                    @Override
                    public void onCompressionStarted() {
                        Log.d(TAG, "Chat video compression started");
                    }
                    
                    @Override
                    public void onCompressionProgress(float progress) {
                        runOnUiThread(() -> tvUploadProgress.setText(
                                String.format("Compressing video... %.0f%%", progress * 100)));
                    }
                    
                    @Override
                    public void onCompressionCompleted(java.io.File outputFile) {
                        runOnUiThread(() -> {
                            Log.d(TAG, "Chat video compression completed, uploading...");
                            tvUploadProgress.setText("Uploading video...");
                            
                            android.net.Uri uploadUri = android.net.Uri.fromFile(outputFile);
                            
                            // Generate thumbnail file from compressed video
                            java.io.File thumbnailFile = VideoUtils.generateVideoThumbnailFile(ChatActivity.this, uploadUri);
                            
                            messageRepository.uploadVideo(uploadUri, conversationId)
                                    .addOnSuccessListener(videoUrl -> {
                                        if (thumbnailFile != null && thumbnailFile.exists()) {
                                            android.net.Uri thumbUri = android.net.Uri.fromFile(thumbnailFile);
                                            messageRepository.uploadVideoThumbnail(thumbUri, conversationId)
                                                    .addOnSuccessListener(thumbnailUrl -> {
                                                        sendVideoMessageWithUrls(videoUrl, thumbnailUrl);
                                                    })
                                                    .addOnFailureListener(e -> {
                                                        Log.e(TAG, "Error uploading video thumbnail", e);
                                                        // Fallback: send without thumbnail
                                                        sendVideoMessageWithUrls(videoUrl, null);
                                                    });
                                        } else {
                                            // No thumbnail, send message with only videoUrl
                                            sendVideoMessageWithUrls(videoUrl, null);
                                        }
                                    })
                                    .addOnFailureListener(e -> {
                                        hideUploadProgress();
                                        Log.e(TAG, "Error uploading compressed video", e);
                                        Toast.makeText(ChatActivity.this, "Failed to upload video", Toast.LENGTH_SHORT).show();
                                    });
                        });
                    }
                    
                    @Override
                    public void onCompressionFailed(Throwable exception) {
                        runOnUiThread(() -> {
                            Log.e(TAG, "Chat video compression failed, uploading original", exception);
                            tvUploadProgress.setText("Uploading original video...");
                            
                            // Generate thumbnail from original video (best-effort)
                            java.io.File thumbnailFile = VideoUtils.generateVideoThumbnailFile(ChatActivity.this, videoUri);
                            
                            messageRepository.uploadVideo(videoUri, conversationId)
                                    .addOnSuccessListener(videoUrl -> {
                                        if (thumbnailFile != null && thumbnailFile.exists()) {
                                            android.net.Uri thumbUri = android.net.Uri.fromFile(thumbnailFile);
                                            messageRepository.uploadVideoThumbnail(thumbUri, conversationId)
                                                    .addOnSuccessListener(thumbnailUrl -> {
                                                        sendVideoMessageWithUrls(videoUrl, thumbnailUrl);
                                                    })
                                                    .addOnFailureListener(e -> {
                                                        Log.e(TAG, "Error uploading thumbnail (no compression path)", e);
                                                        sendVideoMessageWithUrls(videoUrl, null);
                                                    });
                                        } else {
                                            sendVideoMessageWithUrls(videoUrl, null);
                                        }
                                    })
                                    .addOnFailureListener(e -> {
                                        hideUploadProgress();
                                        Log.e(TAG, "Error uploading original video", e);
                                        Toast.makeText(ChatActivity.this, "Failed to upload video", Toast.LENGTH_SHORT).show();
                                    });
                        });
                    }
                });
    }
    
    private void sendVideoMessageWithUrls(String videoUrl, @androidx.annotation.Nullable String thumbnailUrl) {
        messageRepository.sendVideoMessage(conversationId, otherUserId, videoUrl, thumbnailUrl)
                .addOnSuccessListener(messageId -> {
                    hideUploadProgress();
                    Log.d(TAG, "Video message sent: " + messageId);
                })
                .addOnFailureListener(e -> {
                    hideUploadProgress();
                    Log.e(TAG, "Error sending video message", e);
                    Toast.makeText(this, "Failed to send video", Toast.LENGTH_SHORT).show();
                });
    }
    
    private void showUploadProgress(String message) {
        if (uploadProgressLayout != null) {
            uploadProgressLayout.setVisibility(View.VISIBLE);
            tvUploadProgress.setText(message);
        }
    }
    
    private void hideUploadProgress() {
        if (uploadProgressLayout != null) {
            uploadProgressLayout.setVisibility(View.GONE);
        }
    }
    
    private void updateTypingIndicator(boolean isTyping) {
        // Remove previous callback
        if (typingRunnable != null) {
            typingHandler.removeCallbacks(typingRunnable);
        }
        
        // Update typing status
        messageRepository.setTyping(conversationId, isTyping)
                .addOnFailureListener(e -> Log.e(TAG, "Error updating typing status", e));
        
        // Auto-clear typing after 3 seconds
        if (isTyping) {
            typingRunnable = () -> messageRepository.setTyping(conversationId, false);
            typingHandler.postDelayed(typingRunnable, 3000);
        }
    }
    
    private void initializeConversation() {
        progressBar.setVisibility(View.VISIBLE);
        
        messageRepository.getOrCreateConversation(otherUserId)
                .addOnSuccessListener(conversation -> {
                    conversationId = conversation.getConversationId();
                    loadMessages();
                    listenToConversation();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Log.e(TAG, "Error initializing conversation", e);
                    Toast.makeText(this, "Failed to load conversation", Toast.LENGTH_SHORT).show();
                    finish();
                });
    }
    
    private void listenToConversation() {
        conversationListener = messageRepository.listenToConversation(
            conversationId,
            new MessageRepository.OnConversationUpdateListener() {
                @Override
                public void onConversationUpdated(Conversation conversation) {
                    // Update typing indicator
                    String currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null ?
                            com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid() : null;
                    
                    if (conversation.isOtherUserTyping(currentUserId)) {
                        showTypingIndicator();
                    } else {
                        hideTypingIndicator();
                    }
                }
                
                @Override
                public void onError(String error) {
                    Log.e(TAG, "Error listening to conversation: " + error);
                }
            }
        );
    }
    
    private void showTypingIndicator() {
        if (tvTypingIndicator != null) {
            tvTypingIndicator.setVisibility(View.VISIBLE);
            tvTypingIndicator.setText(otherUsername + " is typing...");
        }
    }
    
    private void hideTypingIndicator() {
        if (tvTypingIndicator != null) {
            tvTypingIndicator.setVisibility(View.GONE);
        }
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
    
    private void setupBackPressHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.END)) {
                    drawerLayout.closeDrawer(GravityCompat.END);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Remove listeners when activity is destroyed
        if (messagesListener != null) {
            messagesListener.remove();
        }
        if (conversationListener != null) {
            conversationListener.remove();
        }
        
        // Clear typing indicator
        if (conversationId != null) {
            messageRepository.setTyping(conversationId, false);
        }
        
        // Remove typing handler callbacks
        if (typingHandler != null && typingRunnable != null) {
            typingHandler.removeCallbacks(typingRunnable);
        }
    }
    
    public static Intent createIntent(Context context, String userId, String username) {
        Intent intent = new Intent(context, ChatActivity.class);
        intent.putExtra(EXTRA_USER_ID, userId);
        intent.putExtra(EXTRA_USERNAME, username);
        return intent;
    }
}
