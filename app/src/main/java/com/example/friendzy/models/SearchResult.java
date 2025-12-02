package com.example.friendzy.models;

/**
 * Model cho Search Result - wrapper cho các loại kết quả tìm kiếm
 */
public class SearchResult {
    public enum Type {
        USER,
        POST,
        HASHTAG
    }
    
    private Type type;
    private User user;
    private Post post;
    private String hashtag;
    private int postCount; // For hashtag results
    
    // Constructor for User result
    public SearchResult(User user) {
        this.type = Type.USER;
        this.user = user;
    }
    
    // Constructor for Post result
    public SearchResult(Post post) {
        this.type = Type.POST;
        this.post = post;
    }
    
    // Constructor for Hashtag result
    public SearchResult(String hashtag, int postCount) {
        this.type = Type.HASHTAG;
        this.hashtag = hashtag;
        this.postCount = postCount;
    }
    
    public Type getType() {
        return type;
    }
    
    public User getUser() {
        return user;
    }
    
    public Post getPost() {
        return post;
    }
    
    public String getHashtag() {
        return hashtag;
    }
    
    public int getPostCount() {
        return postCount;
    }
}
