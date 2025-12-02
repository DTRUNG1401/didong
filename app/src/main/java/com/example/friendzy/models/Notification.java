package com.example.friendzy.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.HashMap;
import java.util.Map;

/**
 * Model cho Notification
 */
public class Notification {
    private String notificationId;
    private String userId; // User nhận notification
    private String fromUserId; // User gửi notification
    private String fromUserName;
    private String fromUserAvatarUrl;
    private NotificationType type;
    private String title;
    private String message;
    private String referenceId; // postId, commentId, conversationId, etc.
    private boolean isRead;
    private Timestamp createdAt;
    
    public enum NotificationType {
        LIKE,           // Someone liked your post
        COMMENT,        // Someone commented on your post
        FOLLOW,         // Someone followed you
        MENTION,        // Someone mentioned you
        MESSAGE,        // New message
        REPLY           // Someone replied to your comment
    }
    
    public Notification() {
        this.isRead = false;
        this.createdAt = Timestamp.now();
    }
    
    public Notification(String userId, String fromUserId, NotificationType type, String title, String message) {
        this.userId = userId;
        this.fromUserId = fromUserId;
        this.type = type;
        this.title = title;
        this.message = message;
        this.isRead = false;
        this.createdAt = Timestamp.now();
    }
    
    public static Notification fromDocument(DocumentSnapshot document) {
        Notification notification = new Notification();
        notification.setNotificationId(document.getId());
        notification.setUserId(document.getString("userId"));
        notification.setFromUserId(document.getString("fromUserId"));
        notification.setFromUserName(document.getString("fromUserName"));
        notification.setFromUserAvatarUrl(document.getString("fromUserAvatarUrl"));
        
        String typeStr = document.getString("type");
        if (typeStr != null) {
            try {
                notification.setType(NotificationType.valueOf(typeStr));
            } catch (IllegalArgumentException e) {
                notification.setType(NotificationType.MESSAGE);
            }
        }
        
        notification.setTitle(document.getString("title"));
        notification.setMessage(document.getString("message"));
        notification.setReferenceId(document.getString("referenceId"));
        notification.setRead(document.getBoolean("isRead") != null ? document.getBoolean("isRead") : false);
        notification.setCreatedAt(document.getTimestamp("createdAt"));
        
        return notification;
    }
    
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("notificationId", notificationId);
        map.put("userId", userId);
        map.put("fromUserId", fromUserId);
        map.put("fromUserName", fromUserName != null ? fromUserName : "");
        map.put("fromUserAvatarUrl", fromUserAvatarUrl != null ? fromUserAvatarUrl : "");
        map.put("type", type != null ? type.name() : NotificationType.MESSAGE.name());
        map.put("title", title != null ? title : "");
        map.put("message", message != null ? message : "");
        map.put("referenceId", referenceId != null ? referenceId : "");
        map.put("isRead", isRead);
        map.put("createdAt", createdAt != null ? createdAt : Timestamp.now());
        return map;
    }
    
    // Getters and Setters
    public String getNotificationId() {
        return notificationId;
    }
    
    public void setNotificationId(String notificationId) {
        this.notificationId = notificationId;
    }
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public String getFromUserId() {
        return fromUserId;
    }
    
    public void setFromUserId(String fromUserId) {
        this.fromUserId = fromUserId;
    }
    
    public String getFromUserName() {
        return fromUserName;
    }
    
    public void setFromUserName(String fromUserName) {
        this.fromUserName = fromUserName;
    }
    
    public String getFromUserAvatarUrl() {
        return fromUserAvatarUrl;
    }
    
    public void setFromUserAvatarUrl(String fromUserAvatarUrl) {
        this.fromUserAvatarUrl = fromUserAvatarUrl;
    }
    
    public NotificationType getType() {
        return type;
    }
    
    public void setType(NotificationType type) {
        this.type = type;
    }
    
    public String getTitle() {
        return title;
    }
    
    public void setTitle(String title) {
        this.title = title;
    }
    
    public String getMessage() {
        return message;
    }
    
    public void setMessage(String message) {
        this.message = message;
    }
    
    public String getReferenceId() {
        return referenceId;
    }
    
    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }
    
    public boolean isRead() {
        return isRead;
    }
    
    public void setRead(boolean read) {
        isRead = read;
    }
    
    public Timestamp getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
