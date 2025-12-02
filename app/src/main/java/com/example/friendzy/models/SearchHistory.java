package com.example.friendzy.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.HashMap;
import java.util.Map;

/**
 * Model cho Search History
 */
public class SearchHistory {
    private String id;
    private String userId;
    private String query;
    private String type; // "user", "post", "hashtag"
    private Timestamp searchedAt;
    
    public SearchHistory() {
    }
    
    public SearchHistory(String userId, String query, String type) {
        this.userId = userId;
        this.query = query;
        this.type = type;
        this.searchedAt = Timestamp.now();
    }
    
    public static SearchHistory fromDocument(DocumentSnapshot document) {
        SearchHistory history = new SearchHistory();
        history.setId(document.getId());
        history.setUserId(document.getString("userId"));
        history.setQuery(document.getString("query"));
        history.setType(document.getString("type"));
        history.setSearchedAt(document.getTimestamp("searchedAt"));
        return history;
    }
    
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("userId", userId);
        map.put("query", query);
        map.put("type", type);
        map.put("searchedAt", searchedAt != null ? searchedAt : Timestamp.now());
        return map;
    }
    
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public String getQuery() {
        return query;
    }
    
    public void setQuery(String query) {
        this.query = query;
    }
    
    public String getType() {
        return type;
    }
    
    public void setType(String type) {
        this.type = type;
    }
    
    public Timestamp getSearchedAt() {
        return searchedAt;
    }
    
    public void setSearchedAt(Timestamp searchedAt) {
        this.searchedAt = searchedAt;
    }
}
