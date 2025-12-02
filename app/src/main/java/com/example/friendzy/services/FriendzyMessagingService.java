package com.example.friendzy.services;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import com.example.friendzy.R;
import com.example.friendzy.ui.chat.ChatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/**
 * Firebase Cloud Messaging Service
 * Xử lý push notifications cho chat
 */
public class FriendzyMessagingService extends FirebaseMessagingService {
    private static final String TAG = "FriendzyMessagingService";
    private static final String CHANNEL_ID = "friendzy_messages";
    private static final int NOTIFICATION_ID = 1001;
    
    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }
    
    /**
     * Called when a new FCM token is generated
     */
    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "New FCM token: " + token);
        
        // Save token to Firestore
        saveFcmTokenToFirestore(token);
    }
    
    /**
     * Called when a message is received
     */
    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        
        Log.d(TAG, "Message received from: " + remoteMessage.getFrom());
        
        // Check if message contains data payload
        if (remoteMessage.getData().size() > 0) {
            Log.d(TAG, "Message data payload: " + remoteMessage.getData());
            handleDataMessage(remoteMessage.getData());
        }
        
        // Check if message contains notification payload
        if (remoteMessage.getNotification() != null) {
            Log.d(TAG, "Message notification body: " + remoteMessage.getNotification().getBody());
            showNotification(
                remoteMessage.getNotification().getTitle(),
                remoteMessage.getNotification().getBody(),
                remoteMessage.getData()
            );
        }
    }
    
    /**
     * Handle data message
     */
    private void handleDataMessage(Map<String, String> data) {
        String type = data.get("type");
        
        if ("new_message".equals(type)) {
            String senderName = data.get("senderName");
            String messageText = data.get("messageText");
            String messageType = data.get("messageType");
            String conversationId = data.get("conversationId");
            String senderId = data.get("senderId");
            
            // Format message text based on type
            String displayText = messageText;
            if ("IMAGE".equals(messageType)) {
                displayText = getString(R.string.notification_new_image);
            } else if ("VIDEO".equals(messageType)) {
                displayText = getString(R.string.notification_new_video);
            }
            
            String title = getString(R.string.notification_new_message, senderName);
            showNotification(title, displayText, data);
        }
    }
    
    /**
     * Show notification
     */
    private void showNotification(String title, String message, Map<String, String> data) {
        // Create intent to open chat when notification is clicked
        Intent intent = new Intent(this, ChatActivity.class);
        
        if (data != null) {
            String conversationId = data.get("conversationId");
            String senderId = data.get("senderId");
            String senderName = data.get("senderName");
            
            if (conversationId != null) {
                intent.putExtra("conversationId", conversationId);
            }
            if (senderId != null) {
                intent.putExtra("otherUserId", senderId);
            }
            if (senderName != null) {
                intent.putExtra("otherUserName", senderName);
            }
        }
        
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        
        PendingIntent pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        
        // Build notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);
        
        // Show notification
        NotificationManager notificationManager = 
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        
        if (notificationManager != null) {
            notificationManager.notify(NOTIFICATION_ID, builder.build());
        }
    }
    
    /**
     * Create notification channel for Android O and above
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = getString(R.string.notification_channel_messages_name);
            String description = getString(R.string.notification_channel_messages_desc);
            int importance = NotificationManager.IMPORTANCE_HIGH;
            
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);
            
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }
    
    /**
     * Save FCM token to Firestore
     */
    private void saveFcmTokenToFirestore(String token) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            Log.w(TAG, "User not logged in, cannot save FCM token");
            return;
        }
        
        String userId = auth.getCurrentUser().getUid();
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        
        firestore.collection("users")
                .document(userId)
                .update("fcmToken", token)
                .addOnSuccessListener(aVoid -> 
                    Log.d(TAG, "FCM token saved successfully"))
                .addOnFailureListener(e -> 
                    Log.e(TAG, "Error saving FCM token", e));
    }
}
