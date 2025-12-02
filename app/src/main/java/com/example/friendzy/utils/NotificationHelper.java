package com.example.friendzy.utils;

import android.util.Log;
import com.google.firebase.firestore.FirebaseFirestore;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Helper class để gửi push notifications
 * Sử dụng Firebase Cloud Functions hoặc FCM HTTP API
 */
public class NotificationHelper {
    private static final String TAG = "NotificationHelper";
    private static final FirebaseFirestore firestore = FirebaseFirestore.getInstance();
    
    /**
     * Gửi notification khi có tin nhắn mới
     * Note: Trong production, nên sử dụng Firebase Cloud Functions để gửi notification
     * thay vì gửi trực tiếp từ client (vì cần Server Key)
     */
    public static void sendMessageNotification(
            String receiverId,
            String senderName,
            String messageText,
            String messageType,
            String conversationId,
            String senderId
    ) {
        // Get receiver's FCM token from Firestore
        firestore.collection("users")
                .document(receiverId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String fcmToken = documentSnapshot.getString("fcmToken");
                        
                        if (fcmToken != null && !fcmToken.isEmpty()) {
                            // Send notification via Cloud Function
                            sendNotificationViaCloudFunction(
                                fcmToken,
                                senderName,
                                messageText,
                                messageType,
                                conversationId,
                                senderId
                            );
                        } else {
                            Log.w(TAG, "Receiver has no FCM token");
                        }
                    }
                })
                .addOnFailureListener(e -> 
                    Log.e(TAG, "Error getting receiver FCM token", e));
    }
    
    /**
     * Gửi notification qua Cloud Function
     * Note: Cần deploy Cloud Function trước
     * 
     * Cloud Function example (Node.js):
     * 
     * exports.sendMessageNotification = functions.https.onCall(async (data, context) => {
     *   const { fcmToken, senderName, messageText, messageType, conversationId, senderId } = data;
     *   
     *   const message = {
     *     token: fcmToken,
     *     notification: {
     *       title: `New message from ${senderName}`,
     *       body: messageType === 'IMAGE' ? '📷 Photo' : messageType === 'VIDEO' ? '🎥 Video' : messageText
     *     },
     *     data: {
     *       type: 'new_message',
     *       senderName,
     *       messageText,
     *       messageType,
     *       conversationId,
     *       senderId
     *     }
     *   };
     *   
     *   return admin.messaging().send(message);
     * });
     */
    private static void sendNotificationViaCloudFunction(
            String fcmToken,
            String senderName,
            String messageText,
            String messageType,
            String conversationId,
            String senderId
    ) {
        // TODO: Implement Cloud Function call
        // For now, just log
        Log.d(TAG, "Would send notification to token: " + fcmToken);
        Log.d(TAG, "Sender: " + senderName + ", Message: " + messageText);
        
        // Example: Call Cloud Function using OkHttp
        // String cloudFunctionUrl = "https://YOUR_REGION-YOUR_PROJECT.cloudfunctions.net/sendMessageNotification";
        // ... implement HTTP call
    }
    
    /**
     * Alternative: Gửi notification trực tiếp qua FCM HTTP API
     * Note: Cần FCM Server Key (không nên hardcode trong app)
     * Nên sử dụng Cloud Functions thay vì method này
     */
    @Deprecated
    private static void sendNotificationDirectly(
            String fcmToken,
            String title,
            String body,
            JSONObject data
    ) {
        // This method is deprecated and should not be used in production
        // Use Cloud Functions instead
        Log.w(TAG, "Direct FCM sending is deprecated. Use Cloud Functions instead.");
    }
}
