package com.example.friendzy.repositories;

import android.net.Uri;
import android.util.Log;
import com.example.friendzy.models.Conversation;
import com.example.friendzy.models.Message;
import com.example.friendzy.models.Notification;
import com.example.friendzy.models.User;
import com.example.friendzy.utils.NotificationHelper;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository cho Messages và Conversations
 */
public class MessageRepository {
    private static final String TAG = "MessageRepository";
    private static final String COLLECTION_CONVERSATIONS = "conversations";
    private static final String COLLECTION_MESSAGES = "messages";
    private static final String COLLECTION_USERS = "users";
    
    private final FirebaseFirestore firestore;
    private final FirebaseAuth auth;
    private final FirebaseStorage storage;
    private final NotificationRepository notificationRepository;
    
    public MessageRepository() {
        this.firestore = FirebaseFirestore.getInstance();
        this.auth = FirebaseAuth.getInstance();
        this.storage = FirebaseStorage.getInstance();
        this.notificationRepository = new NotificationRepository();
    }
    
    /**
     * Get or create conversation between two users
     */
    public Task<Conversation> getOrCreateConversation(String otherUserId) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        String conversationId = Conversation.getConversationId(currentUserId, otherUserId);
        
        return firestore.collection(COLLECTION_CONVERSATIONS)
                .document(conversationId)
                .get()
                .continueWithTask(task -> {
                    if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                        // Conversation exists
                        Conversation conversation = Conversation.fromDocument(task.getResult());
                        return Tasks.forResult(conversation);
                    } else {
                        // Create new conversation
                        List<String> participants = new ArrayList<>();
                        participants.add(currentUserId);
                        participants.add(otherUserId);
                        
                        Conversation newConversation = new Conversation(conversationId, participants);
                        
                        return firestore.collection(COLLECTION_CONVERSATIONS)
                                .document(conversationId)
                                .set(newConversation.toMap())
                                .continueWith(setTask -> newConversation);
                    }
                });
    }
    
    /**
     * Get all conversations for current user
     */
    public Task<List<Conversation>> getConversations() {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        return firestore.collection(COLLECTION_CONVERSATIONS)
                .whereArrayContains("participantIds", currentUserId)
                .orderBy("lastMessageTime", Query.Direction.DESCENDING)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    
                    List<Conversation> conversations = new ArrayList<>();
                    List<Task<Conversation>> conversationTasks = new ArrayList<>();
                    
                    for (QueryDocumentSnapshot document : task.getResult()) {
                        Conversation conversation = Conversation.fromDocument(document);
                        
                        // Get other user info
                        String otherUserId = conversation.getOtherUserId(currentUserId);
                        if (otherUserId != null) {
                            Task<Conversation> conversationTask = getUserInfo(otherUserId)
                                    .continueWith(userTask -> {
                                        if (userTask.isSuccessful() && userTask.getResult() != null) {
                                            User otherUser = userTask.getResult();
                                            conversation.setOtherUserId(otherUserId);
                                            conversation.setOtherUserName(otherUser.getUsername());
                                            conversation.setOtherUserAvatarUrl(otherUser.getAvatarUrl());
                                            conversation.setOnline(otherUser.isOnline());
                                            conversation.setLastSeen(otherUser.getLastSeen());
                                        }
                                        return conversation;
                                    });
                            
                            conversationTasks.add(conversationTask);
                        }
                    }
                    
                    return Tasks.whenAllSuccess(conversationTasks);
                });
    }

    
    /**
     * Get user info
     */
    private Task<User> getUserInfo(String userId) {
        return firestore.collection(COLLECTION_USERS)
                .document(userId)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                        return User.fromDocument(task.getResult());
                    }
                    return null;
                });
    }
    
    /**
     * Get unread message count for a conversation
     */
    private Task<Integer> getUnreadCount(String conversationId, String currentUserId) {
        return firestore.collection(COLLECTION_MESSAGES)
                .whereEqualTo("conversationId", conversationId)
                .whereEqualTo("receiverId", currentUserId)
                .whereEqualTo("isRead", false)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        return task.getResult().size();
                    }
                    return 0;
                });
    }
    
    /**
     * Upload image to Firebase Storage with compression
     */
    public Task<String> uploadImage(Uri imageUri, String conversationId) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        // Compress image before upload
        return Tasks.call(() -> {
            android.content.Context context = com.google.firebase.FirebaseApp.getInstance().getApplicationContext();
            java.io.File compressedFile = com.example.friendzy.utils.ImageUtils.compressImage(context, imageUri);
            return android.net.Uri.fromFile(compressedFile);
        }).continueWithTask(compressTask -> {
            if (!compressTask.isSuccessful()) {
                Log.w(TAG, "Image compression failed, using original", compressTask.getException());
                // Fallback to original if compression fails
                return uploadImageFile(imageUri, conversationId);
            }
            return uploadImageFile(compressTask.getResult(), conversationId);
        });
    }
    
    /**
     * Upload image file to Storage
     */
    private Task<String> uploadImageFile(Uri imageUri, String conversationId) {
        String fileName = "chat_image_" + System.currentTimeMillis() + ".jpg";
        StorageReference imageRef = storage.getReference()
                .child("messages")
                .child(conversationId)
                .child(fileName);
        
        return imageRef.putFile(imageUri)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    return imageRef.getDownloadUrl();
                })
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        return task.getResult().toString();
                    }
                    throw task.getException();
                });
    }
    
    /**
     * Upload video to Firebase Storage
     */
    public Task<String> uploadVideo(Uri videoUri, String conversationId) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        String fileName = "chat_video_" + System.currentTimeMillis() + ".mp4";
        StorageReference videoRef = storage.getReference()
                .child("messages")
                .child(conversationId)
                .child(fileName);
        
        return videoRef.putFile(videoUri)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    return videoRef.getDownloadUrl();
                })
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        return task.getResult().toString();
                    }
                    throw task.getException();
                });
    }
    
    /**
     * Upload video thumbnail to Firebase Storage
     */
    public Task<String> uploadVideoThumbnail(Uri thumbnailUri, String conversationId) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        String fileName = "chat_video_thumb_" + System.currentTimeMillis() + ".jpg";
        StorageReference thumbRef = storage.getReference()
                .child("messages")
                .child(conversationId)
                .child("thumbnails")
                .child(fileName);
        
        return thumbRef.putFile(thumbnailUri)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    return thumbRef.getDownloadUrl();
                })
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        return task.getResult().toString();
                    }
                    throw task.getException();
                });
    }
    
    /**
     * Send image message
     */
    public Task<String> sendImageMessage(String conversationId, String receiverId, String imageUrl) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        return firestore.collection(COLLECTION_USERS)
                .document(currentUserId)
                .get()
                .continueWithTask(userTask -> {
                    String senderName = "";
                    String senderAvatarUrl = "";
                    
                    if (userTask.isSuccessful() && userTask.getResult() != null && userTask.getResult().exists()) {
                        User currentUser = User.fromDocument(userTask.getResult());
                        senderName = currentUser.getUsername();
                        senderAvatarUrl = currentUser.getAvatarUrl();
                    }
                    
                    Message message = new Message();
                    message.setConversationId(conversationId);
                    message.setSenderId(currentUserId);
                    message.setSenderName(senderName);
                    message.setSenderAvatarUrl(senderAvatarUrl);
                    message.setReceiverId(receiverId);
                    message.setImageUrl(imageUrl);
                    message.setType(Message.MessageType.IMAGE);
                    message.setCreatedAt(Timestamp.now());
                    
                    final String finalSenderName = senderName;
                    final String finalSenderAvatarUrl = senderAvatarUrl;
                    
                    return firestore.collection(COLLECTION_MESSAGES)
                            .add(message.toMap())
                            .continueWithTask(addTask -> {
                                if (!addTask.isSuccessful()) {
                                    throw addTask.getException();
                                }
                                
                                String messageId = addTask.getResult().getId();
                                addTask.getResult().update("messageId", messageId);
                                
                                Map<String, Object> conversationUpdate = new HashMap<>();
                                conversationUpdate.put("lastMessage", "📷 Photo");
                                conversationUpdate.put("lastMessageSenderId", currentUserId);
                                conversationUpdate.put("lastMessageTime", Timestamp.now());
                                
                                return firestore.collection(COLLECTION_CONVERSATIONS)
                                        .document(conversationId)
                                        .update(conversationUpdate)
                                        .continueWith(updateTask -> {
                                            // Create notification in Firestore
                                            createMessageNotification(receiverId, finalSenderName, 
                                                finalSenderAvatarUrl, "📷 Photo", conversationId);
                                            
                                            // Send push notification
                                            NotificationHelper.sendMessageNotification(
                                                receiverId,
                                                finalSenderName,
                                                "📷 Photo",
                                                "IMAGE",
                                                conversationId,
                                                currentUserId
                                            );
                                            return messageId;
                                        });
                            });
                });
    }
    
    /**
     * Send video message
     */
    public Task<String> sendVideoMessage(String conversationId, String receiverId, String videoUrl, String videoThumbnailUrl) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        return firestore.collection(COLLECTION_USERS)
                .document(currentUserId)
                .get()
                .continueWithTask(userTask -> {
                    String senderName = "";
                    String senderAvatarUrl = "";
                    
                    if (userTask.isSuccessful() && userTask.getResult() != null && userTask.getResult().exists()) {
                        User currentUser = User.fromDocument(userTask.getResult());
                        senderName = currentUser.getUsername();
                        senderAvatarUrl = currentUser.getAvatarUrl();
                    }
                    
                    final String finalSenderName = senderName;
                    final String finalSenderAvatarUrl = senderAvatarUrl;
                    
                    Message message = new Message();
                    message.setConversationId(conversationId);
                    message.setSenderId(currentUserId);
                    message.setSenderName(senderName);
                    message.setSenderAvatarUrl(senderAvatarUrl);
                    message.setReceiverId(receiverId);
                    message.setVideoUrl(videoUrl);
                    message.setVideoThumbnailUrl(videoThumbnailUrl != null ? videoThumbnailUrl : "");
                    message.setType(Message.MessageType.VIDEO);
                    message.setCreatedAt(Timestamp.now());
                    
                    return firestore.collection(COLLECTION_MESSAGES)
                            .add(message.toMap())
                            .continueWithTask(addTask -> {
                                if (!addTask.isSuccessful()) {
                                    throw addTask.getException();
                                }
                                
                                String messageId = addTask.getResult().getId();
                                addTask.getResult().update("messageId", messageId);
                                
                                Map<String, Object> conversationUpdate = new HashMap<>();
                                conversationUpdate.put("lastMessage", "🎥 Video");
                                conversationUpdate.put("lastMessageSenderId", currentUserId);
                                conversationUpdate.put("lastMessageTime", Timestamp.now());
                                
                                return firestore.collection(COLLECTION_CONVERSATIONS)
                                        .document(conversationId)
                                        .update(conversationUpdate)
                                        .continueWith(updateTask -> {
                                            // Create notification in Firestore
                                            createMessageNotification(receiverId, finalSenderName, 
                                                finalSenderAvatarUrl, "🎥 Video", conversationId);
                                            
                                            // Send push notification
                                            NotificationHelper.sendMessageNotification(
                                                receiverId,
                                                finalSenderName,
                                                "🎥 Video",
                                                "VIDEO",
                                                conversationId,
                                                currentUserId
                                            );
                                            return messageId;
                                        });
                            });
                });
    }
    
    /**
     * Send text message
     */
    public Task<String> sendMessage(String conversationId, String receiverId, String text) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        // Get current user info
        return firestore.collection(COLLECTION_USERS)
                .document(currentUserId)
                .get()
                .continueWithTask(userTask -> {
                    String senderName = "";
                    String senderAvatarUrl = "";
                    
                    if (userTask.isSuccessful() && userTask.getResult() != null && userTask.getResult().exists()) {
                        User currentUser = User.fromDocument(userTask.getResult());
                        senderName = currentUser.getUsername();
                        senderAvatarUrl = currentUser.getAvatarUrl();
                    }
                    
                    final String finalSenderName = senderName;
                    final String finalSenderAvatarUrl = senderAvatarUrl;
                    
                    // Create message
                    Message message = new Message();
                    message.setConversationId(conversationId);
                    message.setSenderId(currentUserId);
                    message.setSenderName(senderName);
                    message.setSenderAvatarUrl(senderAvatarUrl);
                    message.setReceiverId(receiverId);
                    message.setText(text);
                    message.setType(Message.MessageType.TEXT);
                    message.setCreatedAt(Timestamp.now());
                    
                    // Add message to Firestore
                    return firestore.collection(COLLECTION_MESSAGES)
                            .add(message.toMap())
                            .continueWithTask(addTask -> {
                                if (!addTask.isSuccessful()) {
                                    throw addTask.getException();
                                }
                                
                                String messageId = addTask.getResult().getId();
                                
                                // Update messageId in document
                                addTask.getResult().update("messageId", messageId);
                                
                                // Update conversation's last message
                                Map<String, Object> conversationUpdate = new HashMap<>();
                                conversationUpdate.put("lastMessage", text);
                                conversationUpdate.put("lastMessageSenderId", currentUserId);
                                conversationUpdate.put("lastMessageTime", Timestamp.now());
                                
                                return firestore.collection(COLLECTION_CONVERSATIONS)
                                        .document(conversationId)
                                        .update(conversationUpdate)
                                        .continueWith(updateTask -> {
                                            // Create notification in Firestore
                                            createMessageNotification(receiverId, finalSenderName, 
                                                finalSenderAvatarUrl, text, conversationId);
                                            
                                            // Send push notification
                                            NotificationHelper.sendMessageNotification(
                                                receiverId,
                                                finalSenderName,
                                                text,
                                                "TEXT",
                                                conversationId,
                                                currentUserId
                                            );
                                            return messageId;
                                        });
                            });
                });
    }
    
    /**
     * Get messages in a conversation
     */
    public Task<List<Message>> getMessages(String conversationId, int limit) {
        return firestore.collection(COLLECTION_MESSAGES)
                .whereEqualTo("conversationId", conversationId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .continueWith(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    
                    List<Message> messages = new ArrayList<>();
                    for (QueryDocumentSnapshot document : task.getResult()) {
                        Message message = Message.fromDocument(document);
                        messages.add(message);
                    }
                    
                    // Reverse to show oldest first
                    java.util.Collections.reverse(messages);
                    
                    return messages;
                });
    }
    
    /**
     * Listen to messages in real-time
     */
    public ListenerRegistration listenToMessages(String conversationId, OnMessagesUpdateListener listener) {
        return firestore.collection(COLLECTION_MESSAGES)
                .whereEqualTo("conversationId", conversationId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error listening to messages", error);
                        if (listener != null) {
                            listener.onError(error.getMessage());
                        }
                        return;
                    }
                    
                    if (snapshots != null && listener != null) {
                        List<Message> messages = new ArrayList<>();
                        for (QueryDocumentSnapshot document : snapshots) {
                            Message message = Message.fromDocument(document);
                            messages.add(message);
                        }
                        listener.onMessagesUpdated(messages);
                    }
                });
    }
    
    /**
     * Listen to conversations in real-time
     */
    public ListenerRegistration listenToConversations(OnConversationsUpdateListener listener) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            if (listener != null) {
                listener.onError("User not logged in");
            }
            return null;
        }
        
        // Try with orderBy first, if fails (no index), try without orderBy
        return firestore.collection(COLLECTION_CONVERSATIONS)
                .whereArrayContains("participantIds", currentUserId)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error listening to conversations", error);
                        if (listener != null) {
                            listener.onError(error.getMessage());
                        }
                        return;
                    }
                    
                    if (snapshots != null && listener != null) {
                        List<Conversation> conversations = new ArrayList<>();
                        List<Task<Conversation>> conversationTasks = new ArrayList<>();
                        
                        for (QueryDocumentSnapshot document : snapshots) {
                            Conversation conversation = Conversation.fromDocument(document);
                            
                            // Get other user info and unread count
                            String otherUserId = conversation.getOtherUserId(currentUserId);
                            if (otherUserId != null) {
                                final String finalOtherUserId = otherUserId;
                                Task<Conversation> conversationTask = Tasks.whenAllSuccess(
                                        getUserInfo(otherUserId),
                                        getUnreadCount(conversation.getConversationId(), currentUserId)
                                ).continueWith(task -> {
                                    if (task.isSuccessful()) {
                                        List<Object> results = task.getResult();
                                        if (results.size() >= 2) {
                                            User otherUser = (User) results.get(0);
                                            Integer unreadCount = (Integer) results.get(1);
                                            
                                            if (otherUser != null) {
                                                conversation.setOtherUserId(finalOtherUserId);
                                                conversation.setOtherUserName(otherUser.getUsername());
                                                conversation.setOtherUserAvatarUrl(otherUser.getAvatarUrl());
                                                conversation.setOnline(otherUser.isOnline());
                                                conversation.setLastSeen(otherUser.getLastSeen());
                                            }
                                            
                                            if (unreadCount != null) {
                                                conversation.setUnreadCount(unreadCount);
                                            }
                                        }
                                    }
                                    return conversation;
                                });
                                
                                conversationTasks.add(conversationTask);
                            }
                        }
                        
                        // If no conversations, return empty list immediately
                        if (conversationTasks.isEmpty()) {
                            listener.onConversationsUpdated(new ArrayList<>());
                            return;
                        }
                        
                        Tasks.whenAllSuccess(conversationTasks)
                                .addOnSuccessListener(results -> {
                                    List<Conversation> finalConversations = new ArrayList<>();
                                    for (Object result : results) {
                                        if (result instanceof Conversation) {
                                            finalConversations.add((Conversation) result);
                                        }
                                    }
                                    
                                    // Sort by lastMessageTime (manual sorting since we removed orderBy)
                                    java.util.Collections.sort(finalConversations, (c1, c2) -> {
                                        if (c1.getLastMessageTime() == null && c2.getLastMessageTime() == null) return 0;
                                        if (c1.getLastMessageTime() == null) return 1;
                                        if (c2.getLastMessageTime() == null) return -1;
                                        return c2.getLastMessageTime().compareTo(c1.getLastMessageTime());
                                    });
                                    
                                    listener.onConversationsUpdated(finalConversations);
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Error getting user info for conversations", e);
                                    listener.onError(e.getMessage());
                                });
                    }
                });
    }
    
    /**
     * Mark message as read
     */
    public Task<Void> markMessageAsRead(String messageId) {
        return firestore.collection(COLLECTION_MESSAGES)
                .document(messageId)
                .update("isRead", true);
    }
    
    /**
     * Mark all messages in conversation as read
     */
    public Task<Void> markConversationAsRead(String conversationId) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        return firestore.collection(COLLECTION_MESSAGES)
                .whereEqualTo("conversationId", conversationId)
                .whereEqualTo("receiverId", currentUserId)
                .whereEqualTo("isRead", false)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    
                    List<Task<Void>> updateTasks = new ArrayList<>();
                    for (QueryDocumentSnapshot document : task.getResult()) {
                        updateTasks.add(document.getReference().update("isRead", true));
                    }
                    
                    return Tasks.whenAll(updateTasks);
                });
    }
    
    /**
     * Delete message
     */
    public Task<Void> deleteMessage(String messageId) {
        return firestore.collection(COLLECTION_MESSAGES)
                .document(messageId)
                .update("isDeleted", true);
    }
    
    /**
     * Update typing indicator
     */
    public Task<Void> setTyping(String conversationId, boolean isTyping) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        Map<String, Object> update = new HashMap<>();
        if (isTyping) {
            update.put("typingUserId", currentUserId);
            update.put("typingTimestamp", Timestamp.now());
        } else {
            update.put("typingUserId", null);
            update.put("typingTimestamp", null);
        }
        
        return firestore.collection(COLLECTION_CONVERSATIONS)
                .document(conversationId)
                .update(update);
    }
    
    /**
     * Update user online status
     */
    public Task<Void> updateOnlineStatus(boolean isOnline) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        Map<String, Object> update = new HashMap<>();
        update.put("isOnline", isOnline);
        if (!isOnline) {
            update.put("lastSeen", Timestamp.now());
        }
        
        return firestore.collection(COLLECTION_USERS)
                .document(currentUserId)
                .update(update);
    }
    
    /**
     * Listen to conversation changes (for typing indicator)
     */
    public ListenerRegistration listenToConversation(String conversationId, OnConversationUpdateListener listener) {
        return firestore.collection(COLLECTION_CONVERSATIONS)
                .document(conversationId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error listening to conversation", error);
                        if (listener != null) {
                            listener.onError(error.getMessage());
                        }
                        return;
                    }
                    
                    if (snapshot != null && snapshot.exists() && listener != null) {
                        Conversation conversation = Conversation.fromDocument(snapshot);
                        listener.onConversationUpdated(conversation);
                    }
                });
    }
    
    /**
     * Helper: Tạo notification cho tin nhắn mới
     */
    private void createMessageNotification(String receiverId, String senderName, String senderAvatarUrl, 
                                          String messageText, String conversationId) {
        Notification notification = new Notification();
        notification.setUserId(receiverId);
        notification.setFromUserId(auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : "");
        notification.setFromUserName(senderName);
        notification.setFromUserAvatarUrl(senderAvatarUrl);
        notification.setType(Notification.NotificationType.MESSAGE);
        // Title will be formatted in the UI layer using string resources
        notification.setTitle(senderName);
        notification.setMessage(messageText);
        notification.setReferenceId(conversationId);
        
        notificationRepository.createNotification(notification)
                .addOnSuccessListener(notificationId -> 
                    Log.d(TAG, "Notification created: " + notificationId))
                .addOnFailureListener(e -> 
                    Log.e(TAG, "Error creating notification", e));
    }
    
    /**
     * Clear all messages in a conversation
     */
    public Task<Void> clearConversation(String conversationId) {
        return firestore.collection(COLLECTION_CONVERSATIONS)
                .document(conversationId)
                .collection(COLLECTION_MESSAGES)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    
                    List<Task<Void>> deleteTasks = new ArrayList<>();
                    for (QueryDocumentSnapshot document : task.getResult()) {
                        deleteTasks.add(document.getReference().delete());
                    }
                    
                    return Tasks.whenAll(deleteTasks);
                });
    }
    
    // Listener interfaces
    public interface OnMessagesUpdateListener {
        void onMessagesUpdated(List<Message> messages);
        void onError(String error);
    }
    
    public interface OnConversationsUpdateListener {
        void onConversationsUpdated(List<Conversation> conversations);
        void onError(String error);
    }
    
    public interface OnConversationUpdateListener {
        void onConversationUpdated(Conversation conversation);
        void onError(String error);
    }
}
