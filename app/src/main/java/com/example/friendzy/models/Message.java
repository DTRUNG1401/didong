package com.example.friendzy.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

/**
 * Model cho Message trong chat
 */
public class Message {
    private String messageId;
    private String conversationId;
    private String senderId;
    private String senderName;
    private String senderAvatarUrl;
    private String receiverId;
    private String text;
    private String imageUrl;
    private String videoUrl;
    private String videoThumbnailUrl;
    private MessageType type;
    private Timestamp createdAt;
    private boolean isRead;
    private boolean isDeleted;
    
    public enum MessageType {
        TEXT,
        IMAGE,
        VIDEO
    }
    
    public Message() {
        this.type = MessageType.TEXT;
        this.isRead = false;
        this.isDeleted = false;
    }
    
    public Message(String messageId, String conversationId, String senderId, String receiverId, String text) {
        this.messageId = messageId;
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.text = text;
        this.type = MessageType.TEXT;
        this.createdAt = Timestamp.now();
        this.isRead = false;
        this.isDeleted = false;
    }
    
    public static Message fromDocument(DocumentSnapshot document) {
        Message message = new Message();
        message.setMessageId(document.getId());
        message.setConversationId(document.getString("conversationId"));
        message.setSenderId(document.getString("senderId"));
        message.setSenderName(document.getString("senderName"));
        message.setSenderAvatarUrl(document.getString("senderAvatarUrl"));
        message.setReceiverId(document.getString("receiverId"));
        message.setText(document.getString("text"));
        message.setImageUrl(document.getString("imageUrl"));
        message.setVideoUrl(document.getString("videoUrl"));
        message.setVideoThumbnailUrl(document.getString("videoThumbnailUrl"));
        
        String typeStr = document.getString("type");
        if (typeStr != null) {
            try {
                message.setType(MessageType.valueOf(typeStr));
            } catch (IllegalArgumentException e) {
                message.setType(MessageType.TEXT);
            }
        }
        
        message.setCreatedAt(document.getTimestamp("createdAt"));
        message.setRead(document.getBoolean("isRead") != null ? document.getBoolean("isRead") : false);
        message.setDeleted(document.getBoolean("isDeleted") != null ? document.getBoolean("isDeleted") : false);
        
        return message;
    }
    
    public java.util.Map<String, Object> toMap() {
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        map.put("messageId", messageId);
        map.put("conversationId", conversationId);
        map.put("senderId", senderId);
        map.put("senderName", senderName != null ? senderName : "");
        map.put("senderAvatarUrl", senderAvatarUrl != null ? senderAvatarUrl : "");
        map.put("receiverId", receiverId);
        map.put("text", text != null ? text : "");
        map.put("imageUrl", imageUrl != null ? imageUrl : "");
        map.put("videoUrl", videoUrl != null ? videoUrl : "");
        map.put("videoThumbnailUrl", videoThumbnailUrl != null ? videoThumbnailUrl : "");
        map.put("type", type.name());
        map.put("createdAt", createdAt != null ? createdAt : Timestamp.now());
        map.put("isRead", isRead);
        map.put("isDeleted", isDeleted);
        return map;
    }
    
    // Getters and Setters
    public String getMessageId() {
        return messageId;
    }
    
    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }
    
    public String getConversationId() {
        return conversationId;
    }
    
    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }
    
    public String getSenderId() {
        return senderId;
    }
    
    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }
    
    public String getSenderName() {
        return senderName;
    }
    
    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }
    
    public String getSenderAvatarUrl() {
        return senderAvatarUrl;
    }
    
    public void setSenderAvatarUrl(String senderAvatarUrl) {
        this.senderAvatarUrl = senderAvatarUrl;
    }
    
    public String getReceiverId() {
        return receiverId;
    }
    
    public void setReceiverId(String receiverId) {
        this.receiverId = receiverId;
    }
    
    public String getText() {
        return text;
    }
    
    public void setText(String text) {
        this.text = text;
    }
    
    public String getImageUrl() {
        return imageUrl;
    }
    
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
    
    public String getVideoUrl() {
        return videoUrl;
    }
    
    public void setVideoUrl(String videoUrl) {
        this.videoUrl = videoUrl;
    }
    
    public String getVideoThumbnailUrl() {
        return videoThumbnailUrl;
    }
    
    public void setVideoThumbnailUrl(String videoThumbnailUrl) {
        this.videoThumbnailUrl = videoThumbnailUrl;
    }
    
    public MessageType getType() {
        return type;
    }
    
    public void setType(MessageType type) {
        this.type = type;
    }
    
    public Timestamp getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
    
    public boolean isRead() {
        return isRead;
    }
    
    public void setRead(boolean read) {
        isRead = read;
    }
    
    public boolean isDeleted() {
        return isDeleted;
    }
    
    public void setDeleted(boolean deleted) {
        isDeleted = deleted;
    }
}
