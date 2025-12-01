package com.example.friendzy.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.HashMap;
import java.util.Map;

/**
 * Model cho Comment
 */
public class Comment {
    private String commentId;
    private String postId;
    private String userId;
    private String username;
    private String userAvatarUrl;
    private String text;
    private String parentCommentId; // ID của comment được reply trực tiếp
    private String parentUsername; // Username của comment được reply (để hiển thị "A trả lời B")
    private String rootCommentId; // ID của comment gốc (top-level), null nếu đây là comment gốc
    private long likeCount;
    private long replyCount; // Number of replies to this comment
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private boolean isLiked; // Local state - whether current user liked this comment
    
    // Default constructor for Firestore
    public Comment() {
        this.likeCount = 0;
        this.isLiked = false;
    }
    
    // Constructor for creating new comment
    public Comment(String commentId, String postId, String userId, String username, String userAvatarUrl, String text) {
        this.commentId = commentId;
        this.postId = postId;
        this.userId = userId;
        this.username = username;
        this.userAvatarUrl = userAvatarUrl;
        this.text = text;
        this.parentCommentId = null;
        this.likeCount = 0;
        this.isLiked = false;
        this.createdAt = Timestamp.now();
        this.updatedAt = Timestamp.now();
    }
    
    // Convert Firestore DocumentSnapshot to Comment object
    public static Comment fromDocument(DocumentSnapshot document) {
        Comment comment = new Comment();
        comment.setCommentId(document.getId());
        comment.setPostId(document.getString("postId"));
        comment.setUserId(document.getString("userId"));
        comment.setUsername(document.getString("username"));
        comment.setUserAvatarUrl(document.getString("userAvatarUrl"));
        comment.setText(document.getString("text"));
        comment.setParentCommentId(document.getString("parentCommentId"));
        comment.setParentUsername(document.getString("parentUsername"));
        comment.setRootCommentId(document.getString("rootCommentId"));
        comment.setLikeCount(document.getLong("likeCount") != null ? document.getLong("likeCount") : 0);
        comment.setReplyCount(document.getLong("replyCount") != null ? document.getLong("replyCount") : 0);
        comment.setCreatedAt(document.getTimestamp("createdAt"));
        comment.setUpdatedAt(document.getTimestamp("updatedAt"));
        
        return comment;
    }
    
    // Convert Comment object to Map for Firestore
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("commentId", commentId);
        map.put("postId", postId);
        map.put("userId", userId);
        map.put("username", username != null ? username : "");
        map.put("userAvatarUrl", userAvatarUrl != null ? userAvatarUrl : "");
        map.put("text", text != null ? text : "");
        map.put("parentCommentId", parentCommentId != null ? parentCommentId : "");
        map.put("parentUsername", parentUsername != null ? parentUsername : "");
        map.put("rootCommentId", rootCommentId != null ? rootCommentId : "");
        map.put("likeCount", likeCount);
        map.put("replyCount", replyCount);
        map.put("createdAt", createdAt != null ? createdAt : Timestamp.now());
        map.put("updatedAt", Timestamp.now());
        return map;
    }
    
    // Getters and Setters
    public String getCommentId() {
        return commentId;
    }
    
    public void setCommentId(String commentId) {
        this.commentId = commentId;
    }
    
    public String getPostId() {
        return postId;
    }
    
    public void setPostId(String postId) {
        this.postId = postId;
    }
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public String getUserAvatarUrl() {
        return userAvatarUrl;
    }
    
    public void setUserAvatarUrl(String userAvatarUrl) {
        this.userAvatarUrl = userAvatarUrl;
    }
    
    public String getText() {
        return text;
    }
    
    public void setText(String text) {
        this.text = text;
    }
    
    public String getParentCommentId() {
        return parentCommentId;
    }
    
    public void setParentCommentId(String parentCommentId) {
        this.parentCommentId = parentCommentId;
    }
    
    public String getRootCommentId() {
        return rootCommentId;
    }
    
    public void setRootCommentId(String rootCommentId) {
        this.rootCommentId = rootCommentId;
    }
    
    public String getParentUsername() {
        return parentUsername;
    }
    
    public void setParentUsername(String parentUsername) {
        this.parentUsername = parentUsername;
    }
    
    public long getLikeCount() {
        return likeCount;
    }
    
    public void setLikeCount(long likeCount) {
        this.likeCount = likeCount;
    }
    
    public long getReplyCount() {
        return replyCount;
    }
    
    public void setReplyCount(long replyCount) {
        this.replyCount = replyCount;
    }
    
    public Timestamp getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
    
    public Timestamp getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
    
    public boolean isLiked() {
        return isLiked;
    }
    
    public void setLiked(boolean liked) {
        this.isLiked = liked;
    }
    
    public boolean isReply() {
        return parentCommentId != null && !parentCommentId.isEmpty();
    }
}

