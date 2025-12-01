package com.example.friendzy.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

/**
 * Model cho Conversation (cuộc trò chuyện)
 */
public class Conversation {
    private String conversationId;
    private List<String> participantIds; // List of user IDs in conversation
    private String lastMessage;
    private String lastMessageSenderId;
    private Timestamp lastMessageTime;
    private int unreadCount; // Số tin nhắn chưa đọc (local state)
    private Timestamp createdAt;
    
    // Thông tin của người chat (không lưu trong Firestore, chỉ dùng để hiển thị)
    private String otherUserName;
    private String otherUserAvatarUrl;
    private String otherUserId;
    private boolean isOnline;
    private Timestamp lastSeen;
    
    // Typing indicator (lưu trong Firestore)
    private String typingUserId;
    private Timestamp typingTimestamp;
    
    public Conversation() {
        this.participantIds = new ArrayList<>();
        this.unreadCount = 0;
    }
    
    public Conversation(String conversationId, List<String> participantIds) {
        this.conversationId = conversationId;
        this.participantIds = participantIds != null ? participantIds : new ArrayList<>();
        this.createdAt = Timestamp.now();
        this.unreadCount = 0;
    }
    
    public static Conversation fromDocument(DocumentSnapshot document) {
        Conversation conversation = new Conversation();
        conversation.setConversationId(document.getId());
        
        Object participantsObj = document.get("participantIds");
        if (participantsObj instanceof List) {
            List<String> participants = new ArrayList<>();
            for (Object item : (List<?>) participantsObj) {
                if (item instanceof String) {
                    participants.add((String) item);
                }
            }
            conversation.setParticipantIds(participants);
        }
        
        conversation.setLastMessage(document.getString("lastMessage"));
        conversation.setLastMessageSenderId(document.getString("lastMessageSenderId"));
        conversation.setLastMessageTime(document.getTimestamp("lastMessageTime"));
        conversation.setCreatedAt(document.getTimestamp("createdAt"));
        
        return conversation;
    }
    
    public java.util.Map<String, Object> toMap() {
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        map.put("conversationId", conversationId);
        map.put("participantIds", participantIds);
        map.put("lastMessage", lastMessage != null ? lastMessage : "");
        map.put("lastMessageSenderId", lastMessageSenderId != null ? lastMessageSenderId : "");
        map.put("lastMessageTime", lastMessageTime != null ? lastMessageTime : Timestamp.now());
        map.put("createdAt", createdAt != null ? createdAt : Timestamp.now());
        return map;
    }
    
    /**
     * Get conversation ID from two user IDs
     * Format: smaller_userId + "_" + larger_userId (để đảm bảo unique và consistent)
     */
    public static String getConversationId(String userId1, String userId2) {
        if (userId1.compareTo(userId2) < 0) {
            return userId1 + "_" + userId2;
        } else {
            return userId2 + "_" + userId1;
        }
    }
    
    /**
     * Get other user ID in conversation (not current user)
     */
    public String getOtherUserId(String currentUserId) {
        if (participantIds == null || participantIds.isEmpty()) {
            return null;
        }
        
        for (String userId : participantIds) {
            if (!userId.equals(currentUserId)) {
                return userId;
            }
        }
        
        return null;
    }
    
    // Getters and Setters
    public String getConversationId() {
        return conversationId;
    }
    
    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }
    
    public List<String> getParticipantIds() {
        return participantIds;
    }
    
    public void setParticipantIds(List<String> participantIds) {
        this.participantIds = participantIds;
    }
    
    public String getLastMessage() {
        return lastMessage;
    }
    
    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }
    
    public String getLastMessageSenderId() {
        return lastMessageSenderId;
    }
    
    public void setLastMessageSenderId(String lastMessageSenderId) {
        this.lastMessageSenderId = lastMessageSenderId;
    }
    
    public Timestamp getLastMessageTime() {
        return lastMessageTime;
    }
    
    public void setLastMessageTime(Timestamp lastMessageTime) {
        this.lastMessageTime = lastMessageTime;
    }
    
    public int getUnreadCount() {
        return unreadCount;
    }
    
    public void setUnreadCount(int unreadCount) {
        this.unreadCount = unreadCount;
    }
    
    public Timestamp getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
    
    public String getOtherUserName() {
        return otherUserName;
    }
    
    public void setOtherUserName(String otherUserName) {
        this.otherUserName = otherUserName;
    }
    
    public String getOtherUserAvatarUrl() {
        return otherUserAvatarUrl;
    }
    
    public void setOtherUserAvatarUrl(String otherUserAvatarUrl) {
        this.otherUserAvatarUrl = otherUserAvatarUrl;
    }
    
    public String getOtherUserId() {
        return otherUserId;
    }
    
    public void setOtherUserId(String otherUserId) {
        this.otherUserId = otherUserId;
    }
    
    public boolean isOnline() {
        return isOnline;
    }
    
    public void setOnline(boolean online) {
        isOnline = online;
    }
    
    public Timestamp getLastSeen() {
        return lastSeen;
    }
    
    public void setLastSeen(Timestamp lastSeen) {
        this.lastSeen = lastSeen;
    }
    
    public String getTypingUserId() {
        return typingUserId;
    }
    
    public void setTypingUserId(String typingUserId) {
        this.typingUserId = typingUserId;
    }
    
    public Timestamp getTypingTimestamp() {
        return typingTimestamp;
    }
    
    public void setTypingTimestamp(Timestamp typingTimestamp) {
        this.typingTimestamp = typingTimestamp;
    }
    
    /**
     * Check if other user is typing (within last 3 seconds)
     */
    public boolean isOtherUserTyping(String currentUserId) {
        if (typingUserId == null || typingUserId.equals(currentUserId)) {
            return false;
        }
        
        if (typingTimestamp == null) {
            return false;
        }
        
        // Check if typing timestamp is within last 3 seconds
        long now = System.currentTimeMillis();
        long typingTime = typingTimestamp.toDate().getTime();
        return (now - typingTime) < 3000; // 3 seconds
    }
}
