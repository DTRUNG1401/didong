package com.example.friendzy.repositories;

import android.util.Log;
import com.example.friendzy.models.Post;
import com.example.friendzy.models.SearchHistory;
import com.example.friendzy.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository cho Search operations
 */
public class SearchRepository {
    private static final String TAG = "SearchRepository";
    private final FirebaseFirestore db;
    private final FirebaseAuth auth;
    
    public SearchRepository() {
        this.db = FirebaseFirestore.getInstance();
        this.auth = FirebaseAuth.getInstance();
    }
    
    // Search users by username or display name
    public interface SearchUsersCallback {
        void onSuccess(List<User> users);
        void onError(Exception e);
    }
    
    public void searchUsers(String query, SearchUsersCallback callback) {
        String lowerQuery = query.toLowerCase();
        
        db.collection("users")
            .orderBy("username")
            .startAt(lowerQuery)
            .endAt(lowerQuery + "\uf8ff")
            .limit(20)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<User> users = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    users.add(User.fromDocument(doc));
                }
                
                // Also search by display name
                db.collection("users")
                    .orderBy("displayName")
                    .startAt(query)
                    .endAt(query + "\uf8ff")
                    .limit(20)
                    .get()
                    .addOnSuccessListener(displayNameSnapshot -> {
                        for (DocumentSnapshot doc : displayNameSnapshot.getDocuments()) {
                            User user = User.fromDocument(doc);
                            // Avoid duplicates
                            boolean exists = false;
                            for (User u : users) {
                                if (u.getUserId().equals(user.getUserId())) {
                                    exists = true;
                                    break;
                                }
                            }
                            if (!exists) {
                                users.add(user);
                            }
                        }
                        callback.onSuccess(users);
                    })
                    .addOnFailureListener(callback::onError);
            })
            .addOnFailureListener(callback::onError);
    }
    
    // Search posts by caption
    public interface SearchPostsCallback {
        void onSuccess(List<Post> posts);
        void onError(Exception e);
    }
    
    public void searchPosts(String query, SearchPostsCallback callback) {
        // Search in caption field
        db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Post> posts = new ArrayList<>();
                String lowerQuery = query.toLowerCase();
                
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    Post post = Post.fromDocument(doc);
                    String caption = post.getCaption();
                    if (caption != null && caption.toLowerCase().contains(lowerQuery)) {
                        posts.add(post);
                    }
                }
                callback.onSuccess(posts);
            })
            .addOnFailureListener(callback::onError);
    }
    
    // Search hashtags
    public interface SearchHashtagsCallback {
        void onSuccess(Map<String, Integer> hashtags); // hashtag -> post count
        void onError(Exception e);
    }
    
    public void searchHashtags(String query, SearchHashtagsCallback callback) {
        String lowerQuery = query.toLowerCase().replace("#", "");
        
        db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                Map<String, Integer> hashtagCounts = new HashMap<>();
                
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    Post post = Post.fromDocument(doc);
                    List<String> hashtags = post.getHashtags();
                    
                    if (hashtags != null) {
                        for (String hashtag : hashtags) {
                            String lowerHashtag = hashtag.toLowerCase();
                            if (lowerHashtag.contains(lowerQuery)) {
                                hashtagCounts.put(hashtag, 
                                    hashtagCounts.getOrDefault(hashtag, 0) + 1);
                            }
                        }
                    }
                }
                callback.onSuccess(hashtagCounts);
            })
            .addOnFailureListener(callback::onError);
    }
    
    // Get posts by hashtag
    public void getPostsByHashtag(String hashtag, SearchPostsCallback callback) {
        db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Post> posts = new ArrayList<>();
                String lowerHashtag = hashtag.toLowerCase();
                
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    Post post = Post.fromDocument(doc);
                    List<String> hashtags = post.getHashtags();
                    
                    if (hashtags != null) {
                        for (String tag : hashtags) {
                            if (tag.toLowerCase().equals(lowerHashtag)) {
                                posts.add(post);
                                break;
                            }
                        }
                    }
                }
                callback.onSuccess(posts);
            })
            .addOnFailureListener(callback::onError);
    }
    
    // Save search history
    public void saveSearchHistory(String query, String type) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) return;
        
        SearchHistory history = new SearchHistory(userId, query, type);
        
        db.collection("searchHistory")
            .add(history.toMap())
            .addOnSuccessListener(ref -> Log.d(TAG, "Search history saved"))
            .addOnFailureListener(e -> Log.e(TAG, "Error saving search history", e));
    }
    
    // Get search history
    public interface SearchHistoryCallback {
        void onSuccess(List<SearchHistory> history);
        void onError(Exception e);
    }
    
    public void getSearchHistory(SearchHistoryCallback callback) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            callback.onError(new Exception("User not logged in"));
            return;
        }
        
        db.collection("searchHistory")
            .whereEqualTo("userId", userId)
            .orderBy("searchedAt", Query.Direction.DESCENDING)
            .limit(20)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<SearchHistory> history = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    history.add(SearchHistory.fromDocument(doc));
                }
                callback.onSuccess(history);
            })
            .addOnFailureListener(callback::onError);
    }
    
    // Clear search history
    public interface ClearHistoryCallback {
        void onSuccess();
        void onError(Exception e);
    }
    
    public void clearSearchHistory(ClearHistoryCallback callback) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            callback.onError(new Exception("User not logged in"));
            return;
        }
        
        db.collection("searchHistory")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    doc.getReference().delete();
                }
                callback.onSuccess();
            })
            .addOnFailureListener(callback::onError);
    }
}
