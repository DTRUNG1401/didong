package com.example.friendzy.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Model cho Post
 */
public class Post {
    private String postId;
    private String userId;
    private String username;
    private String userAvatarUrl;
    private String caption;
    private List<String> imageUrls;
    private String videoUrl;
    private List<String> videoUrls; // Multiple videos support
    private String videoThumbnailUrl;
    private List<String> hashtags;
    private List<String> mentions; // userIds
    private long likeCount;
    private long commentCount;
    private long shareCount;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private boolean isEdited;
    private boolean isLiked; // Local state - whether current user liked this post
    private boolean isSaved; // Local state - whether current user saved this post
    
    // Default constructor for Firestore
    public Post() {
        this.imageUrls = new ArrayList<>();
        this.videoUrls = new ArrayList<>();
        this.hashtags = new ArrayList<>();
        this.mentions = new ArrayList<>();
        this.likeCount = 0;
        this.commentCount = 0;
        this.shareCount = 0;
        this.isEdited = false;
        this.isLiked = false;
        this.isSaved = false;
    }
    
    // Constructor for creating new post
    public Post(String postId, String userId, String username, String userAvatarUrl, String caption) {
        this.postId = postId;
        this.userId = userId;
        this.username = username;
        this.userAvatarUrl = userAvatarUrl;
        this.caption = caption;
        this.imageUrls = new ArrayList<>();
        this.hashtags = new ArrayList<>();
        this.mentions = new ArrayList<>();
        this.likeCount = 0;
        this.commentCount = 0;
        this.shareCount = 0;
        this.isEdited = false;
        this.isLiked = false;
        this.isSaved = false;
        this.createdAt = Timestamp.now();
        this.updatedAt = Timestamp.now();
    }
    
    // Convert Firestore DocumentSnapshot to Post object
    public static Post fromDocument(DocumentSnapshot document) {
        Post post = new Post();
        post.setPostId(document.getId());
        post.setUserId(document.getString("userId"));
        post.setUsername(document.getString("username"));
        post.setUserAvatarUrl(document.getString("userAvatarUrl"));
        post.setCaption(document.getString("caption"));
        
        // Handle imageUrls array
        Object imageUrlsObj = document.get("imageUrls");
        if (imageUrlsObj instanceof List) {
            List<String> imageUrls = new ArrayList<>();
            for (Object item : (List<?>) imageUrlsObj) {
                if (item instanceof String) {
                    imageUrls.add((String) item);
                }
            }
            post.setImageUrls(imageUrls);
        }
        
        post.setVideoUrl(document.getString("videoUrl"));
        post.setVideoThumbnailUrl(document.getString("videoThumbnailUrl"));
        
        // Handle videoUrls array
        Object videoUrlsObj = document.get("videoUrls");
        if (videoUrlsObj instanceof List) {
            List<String> videoUrls = new ArrayList<>();
            for (Object item : (List<?>) videoUrlsObj) {
                if (item instanceof String) {
                    videoUrls.add((String) item);
                }
            }
            post.setVideoUrls(videoUrls);
        }
        
        // Handle hashtags array
        Object hashtagsObj = document.get("hashtags");
        if (hashtagsObj instanceof List) {
            List<String> hashtags = new ArrayList<>();
            for (Object item : (List<?>) hashtagsObj) {
                if (item instanceof String) {
                    hashtags.add((String) item);
                }
            }
            post.setHashtags(hashtags);
        }
        
        // Handle mentions array
        Object mentionsObj = document.get("mentions");
        if (mentionsObj instanceof List) {
            List<String> mentions = new ArrayList<>();
            for (Object item : (List<?>) mentionsObj) {
                if (item instanceof String) {
                    mentions.add((String) item);
                }
            }
            post.setMentions(mentions);
        }
        
        post.setLikeCount(document.getLong("likeCount") != null ? document.getLong("likeCount") : 0);
        post.setCommentCount(document.getLong("commentCount") != null ? document.getLong("commentCount") : 0);
        post.setShareCount(document.getLong("shareCount") != null ? document.getLong("shareCount") : 0);
        post.setCreatedAt(document.getTimestamp("createdAt"));
        post.setUpdatedAt(document.getTimestamp("updatedAt"));
        post.setEdited(document.getBoolean("isEdited") != null ? document.getBoolean("isEdited") : false);
        
        return post;
    }
    
    // Convert Post object to Map for Firestore
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("postId", postId);
        map.put("userId", userId);
        map.put("username", username);
        map.put("userAvatarUrl", userAvatarUrl != null ? userAvatarUrl : "");
        map.put("caption", caption != null ? caption : "");
        map.put("imageUrls", imageUrls != null ? imageUrls : new ArrayList<>());
        map.put("videoUrl", videoUrl != null ? videoUrl : "");
        map.put("videoUrls", videoUrls != null ? videoUrls : new ArrayList<>());
        map.put("videoThumbnailUrl", videoThumbnailUrl != null ? videoThumbnailUrl : "");
        map.put("hashtags", hashtags != null ? hashtags : new ArrayList<>());
        map.put("mentions", mentions != null ? mentions : new ArrayList<>());
        map.put("likeCount", likeCount);
        map.put("commentCount", commentCount);
        map.put("shareCount", shareCount);
        map.put("createdAt", createdAt != null ? createdAt : Timestamp.now());
        map.put("updatedAt", Timestamp.now());
        map.put("isEdited", isEdited);
        return map;
    }
    
    // Getters and Setters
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
    
    public String getCaption() {
        return caption;
    }
    
    public void setCaption(String caption) {
        this.caption = caption;
    }
    
    public List<String> getImageUrls() {
        return imageUrls;
    }
    
    public void setImageUrls(List<String> imageUrls) {
        this.imageUrls = imageUrls != null ? imageUrls : new ArrayList<>();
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
    
    public List<String> getVideoUrls() {
        return videoUrls;
    }
    
    public void setVideoUrls(List<String> videoUrls) {
        this.videoUrls = videoUrls != null ? videoUrls : new ArrayList<>();
    }
    
    public List<String> getHashtags() {
        return hashtags;
    }
    
    public void setHashtags(List<String> hashtags) {
        this.hashtags = hashtags != null ? hashtags : new ArrayList<>();
    }
    
    public List<String> getMentions() {
        return mentions;
    }
    
    public void setMentions(List<String> mentions) {
        this.mentions = mentions != null ? mentions : new ArrayList<>();
    }
    
    public long getLikeCount() {
        return likeCount;
    }
    
    public void setLikeCount(long likeCount) {
        this.likeCount = likeCount;
    }
    
    public long getCommentCount() {
        return commentCount;
    }
    
    public void setCommentCount(long commentCount) {
        this.commentCount = commentCount;
    }
    
    public long getShareCount() {
        return shareCount;
    }
    
    public void setShareCount(long shareCount) {
        this.shareCount = shareCount;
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
    
    public boolean isEdited() {
        return isEdited;
    }
    
    public void setEdited(boolean edited) {
        isEdited = edited;
    }
    
    public boolean isLiked() {
        return isLiked;
    }
    
    public void setLiked(boolean liked) {
        isLiked = liked;
    }
    
    public boolean isSaved() {
        return isSaved;
    }
    
    public void setSaved(boolean saved) {
        this.isSaved = saved;
    }
    
    public boolean hasImages() {
        return imageUrls != null && !imageUrls.isEmpty();
    }
    
    public boolean hasVideo() {
        return videoUrl != null && !videoUrl.isEmpty();
    }
}
