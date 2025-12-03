package com.example.friendzy.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.HashMap;
import java.util.Map;

/**
 * Model cho User
 */
public class User {
    private String userId;
    private String email;
    private String username;
    private String displayName;
    private String bio;
    private String avatarUrl;
    private long followerCount;
    private long followingCount;
    private long postCount;
    private boolean isPrivate;
    private boolean isVerified;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private Timestamp lastSeen;
    private boolean isOnline;
    private String fcmToken;
    
    // Default constructor for Firestore
    public User() {
    }
    
    // Constructor for creating new user
    public User(String userId, String email, String username, String displayName) {
        this.userId = userId;
        this.email = email;
        this.username = username;
        this.displayName = displayName;
        this.bio = "";
        this.avatarUrl = "";
        this.followerCount = 0;
        this.followingCount = 0;
        this.postCount = 0;
        this.isPrivate = false;
        this.isVerified = false;
        this.isOnline = false;
        this.createdAt = Timestamp.now();
        this.updatedAt = Timestamp.now();
    }
    
    // Convert Firestore DocumentSnapshot to User object
    public static User fromDocument(DocumentSnapshot document) {
        User user = new User();
        user.setUserId(document.getId());
        user.setEmail(document.getString("email"));
        user.setUsername(document.getString("username"));
        user.setDisplayName(document.getString("displayName"));
        user.setBio(document.getString("bio"));
        user.setAvatarUrl(document.getString("avatarUrl"));
        user.setFollowerCount(document.getLong("followerCount") != null ? document.getLong("followerCount") : 0);
        user.setFollowingCount(document.getLong("followingCount") != null ? document.getLong("followingCount") : 0);
        user.setPostCount(document.getLong("postCount") != null ? document.getLong("postCount") : 0);
        user.setPrivate(document.getBoolean("isPrivate") != null ? document.getBoolean("isPrivate") : false);
        user.setVerified(document.getBoolean("isVerified") != null ? document.getBoolean("isVerified") : false);
        user.setCreatedAt(document.getTimestamp("createdAt"));
        user.setUpdatedAt(document.getTimestamp("updatedAt"));
        user.setLastSeen(document.getTimestamp("lastSeen"));
        user.setOnline(document.getBoolean("isOnline") != null ? document.getBoolean("isOnline") : false);
        user.setFcmToken(document.getString("fcmToken"));
        return user;
    }
    
    // Convert User object to Map for Firestore
    public Map<String, Object> toMap() {
        android.util.Log.d("LoginActivity", "===== User.toMap() called - START =====");
        android.util.Log.d("LoginActivity", "===== Stack trace: " + android.util.Log.getStackTraceString(new Throwable()) + " =====");
        Map<String, Object> map = new HashMap<>();
        map.put("userId", userId);
        map.put("email", email);
        map.put("username", username);
        map.put("displayName", displayName);
        map.put("bio", bio != null ? bio : "");
        
        // Debug logging for avatarUrl
        android.util.Log.d("LoginActivity", "===== User.toMap() - avatarUrl field: " + avatarUrl + " =====");
        String avatarValue = avatarUrl != null ? avatarUrl : "";
        android.util.Log.d("LoginActivity", "===== User.toMap() - putting into map: " + avatarValue + " =====");
        map.put("avatarUrl", avatarValue);
        map.put("followerCount", followerCount);
        map.put("followingCount", followingCount);
        map.put("postCount", postCount);
        map.put("isPrivate", isPrivate);
        map.put("isVerified", isVerified);
        map.put("createdAt", createdAt != null ? createdAt : Timestamp.now());
        map.put("updatedAt", Timestamp.now());
        if (lastSeen != null) {
            map.put("lastSeen", lastSeen);
        }
        map.put("isOnline", isOnline);
        if (fcmToken != null) {
            map.put("fcmToken", fcmToken);
        }
        return map;
    }
    
    // Getters and Setters
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }
    
    public String getBio() {
        return bio;
    }
    
    public void setBio(String bio) {
        this.bio = bio;
    }
    
    public String getAvatarUrl() {
        return avatarUrl;
    }
    
    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }
    
    public long getFollowerCount() {
        return followerCount;
    }
    
    public void setFollowerCount(long followerCount) {
        this.followerCount = followerCount;
    }
    
    public long getFollowingCount() {
        return followingCount;
    }
    
    public void setFollowingCount(long followingCount) {
        this.followingCount = followingCount;
    }
    
    public long getPostCount() {
        return postCount;
    }
    
    public void setPostCount(long postCount) {
        this.postCount = postCount;
    }
    
    public boolean isPrivate() {
        return isPrivate;
    }
    
    public void setPrivate(boolean aPrivate) {
        isPrivate = aPrivate;
    }
    
    public boolean isVerified() {
        return isVerified;
    }
    
    public void setVerified(boolean verified) {
        isVerified = verified;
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
    
    public Timestamp getLastSeen() {
        return lastSeen;
    }
    
    public void setLastSeen(Timestamp lastSeen) {
        this.lastSeen = lastSeen;
    }
    
    public boolean isOnline() {
        return isOnline;
    }
    
    public void setOnline(boolean online) {
        isOnline = online;
    }
    
    public String getFcmToken() {
        return fcmToken;
    }
    
    public void setFcmToken(String fcmToken) {
        this.fcmToken = fcmToken;
    }
}
