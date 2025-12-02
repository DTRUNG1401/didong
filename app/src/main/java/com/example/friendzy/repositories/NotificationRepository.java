package com.example.friendzy.repositories;

import android.util.Log;
import com.example.friendzy.models.Notification;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * Repository cho Notifications
 */
public class NotificationRepository {
    private static final String TAG = "NotificationRepository";
    private static final String COLLECTION_NOTIFICATIONS = "notifications";
    
    private final FirebaseFirestore firestore;
    private final FirebaseAuth auth;
    
    public NotificationRepository() {
        this.firestore = FirebaseFirestore.getInstance();
        this.auth = FirebaseAuth.getInstance();
    }
    
    /**
     * Tạo notification mới
     */
    public Task<String> createNotification(Notification notification) {
        return firestore.collection(COLLECTION_NOTIFICATIONS)
                .add(notification.toMap())
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        String notificationId = task.getResult().getId();
                        task.getResult().update("notificationId", notificationId);
                        return notificationId;
                    }
                    throw task.getException();
                });
    }
    
    /**
     * Lấy danh sách notifications của user hiện tại
     */
    public Task<List<Notification>> getNotifications(int limit) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        return firestore.collection(COLLECTION_NOTIFICATIONS)
                .whereEqualTo("userId", currentUserId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .continueWith(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    
                    List<Notification> notifications = new ArrayList<>();
                    for (QueryDocumentSnapshot document : task.getResult()) {
                        Notification notification = Notification.fromDocument(document);
                        notifications.add(notification);
                    }
                    
                    return notifications;
                });
    }
    
    /**
     * Listen to notifications real-time
     */
    public ListenerRegistration listenToNotifications(OnNotificationsUpdateListener listener) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            if (listener != null) {
                listener.onError("User not logged in");
            }
            return null;
        }
        
        return firestore.collection(COLLECTION_NOTIFICATIONS)
                .whereEqualTo("userId", currentUserId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error listening to notifications", error);
                        if (listener != null) {
                            listener.onError(error.getMessage());
                        }
                        return;
                    }
                    
                    if (snapshots != null && listener != null) {
                        List<Notification> notifications = new ArrayList<>();
                        for (QueryDocumentSnapshot document : snapshots) {
                            Notification notification = Notification.fromDocument(document);
                            notifications.add(notification);
                        }
                        listener.onNotificationsUpdated(notifications);
                    }
                });
    }
    
    /**
     * Đếm số notifications chưa đọc
     */
    public Task<Integer> getUnreadCount() {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forResult(0);
        }
        
        return firestore.collection(COLLECTION_NOTIFICATIONS)
                .whereEqualTo("userId", currentUserId)
                .whereEqualTo("isRead", false)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        return task.getResult().size();
                    }
                    return 0;
                });
    }
    
    /**
     * Đánh dấu notification đã đọc
     */
    public Task<Void> markAsRead(String notificationId) {
        return firestore.collection(COLLECTION_NOTIFICATIONS)
                .document(notificationId)
                .update("isRead", true);
    }
    
    /**
     * Đánh dấu tất cả notifications đã đọc
     */
    public Task<Void> markAllAsRead() {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        return firestore.collection(COLLECTION_NOTIFICATIONS)
                .whereEqualTo("userId", currentUserId)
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
     * Xóa notification
     */
    public Task<Void> deleteNotification(String notificationId) {
        return firestore.collection(COLLECTION_NOTIFICATIONS)
                .document(notificationId)
                .delete();
    }
    
    // Listener interface
    public interface OnNotificationsUpdateListener {
        void onNotificationsUpdated(List<Notification> notifications);
        void onError(String error);
    }
}
