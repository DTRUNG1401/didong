package com.example.friendzy.repositories;

import android.util.Log;
import com.example.friendzy.models.User;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository cho Follow/Unfollow functionality
 */
public class FollowRepository {
    private static final String TAG = "FollowRepository";
    private static final String COLLECTION_FOLLOWS = "follows";
    private static final String COLLECTION_USERS = "users";
    
    private final FirebaseFirestore firestore;
    private final FirebaseAuth auth;
    
    public FollowRepository() {
        this.firestore = FirebaseFirestore.getInstance();
        this.auth = FirebaseAuth.getInstance();
    }
    
    /**
     * Follow một user
     */
    public Task<Void> followUser(String followingId) {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        String followerId = currentUser.getUid();
        
        // Không thể follow chính mình
        if (followerId.equals(followingId)) {
            return Tasks.forException(new IllegalArgumentException("Cannot follow yourself"));
        }
        
        String followDocId = followerId + "_" + followingId;
        
        Map<String, Object> followData = new HashMap<>();
        followData.put("followerId", followerId);
        followData.put("followingId", followingId);
        followData.put("createdAt", com.google.firebase.Timestamp.now());
        
        return firestore.collection(COLLECTION_FOLLOWS)
                .document(followDocId)
                .set(followData)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    Log.d(TAG, "Follow successful: " + followerId + " -> " + followingId);
                    // Cập nhật counts cho cả hai user
                    return updateFollowCounts(followerId, followingId);
                })
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    // Create notification for followed user
                    return createFollowNotification(followingId, followerId);
                });
    }
    
    /**
     * Unfollow một user
     */
    public Task<Void> unfollowUser(String followingId) {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        String followerId = currentUser.getUid();
        String followDocId = followerId + "_" + followingId;
        
        return firestore.collection(COLLECTION_FOLLOWS)
                .document(followDocId)
                .delete()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    Log.d(TAG, "Unfollow successful: " + followerId + " -> " + followingId);
                    // Cập nhật counts cho cả hai user
                    return updateFollowCounts(followerId, followingId);
                });
    }
    
    /**
     * Kiểm tra xem current user có đang follow user khác không
     */
    public Task<Boolean> isFollowing(String followingId) {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            return Tasks.forResult(false);
        }
        
        String followerId = currentUser.getUid();
        String followDocId = followerId + "_" + followingId;
        
        return firestore.collection(COLLECTION_FOLLOWS)
                .document(followDocId)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        return task.getResult().exists();
                    }
                    return false;
                });
    }
    
    /**
     * Lấy danh sách followers của một user
     */
    public Task<List<User>> getFollowers(String userId, int limit) {
        return firestore.collection(COLLECTION_FOLLOWS)
                .whereEqualTo("followingId", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    
                    QuerySnapshot snapshot = task.getResult();
                    if (snapshot == null || snapshot.isEmpty()) {
                        return Tasks.forResult(new ArrayList<>());
                    }
                    
                    List<Task<DocumentSnapshot>> userTasks = new ArrayList<>();
                    for (DocumentSnapshot followDoc : snapshot.getDocuments()) {
                        String followerId = followDoc.getString("followerId");
                        if (followerId != null) {
                            userTasks.add(firestore.collection(COLLECTION_USERS)
                                    .document(followerId)
                                    .get());
                        }
                    }
                    
                    return Tasks.whenAllSuccess(userTasks)
                            .continueWith(userTask -> {
                                List<User> followers = new ArrayList<>();
                                if (userTask.isSuccessful() && userTask.getResult() != null) {
                                    for (Object obj : userTask.getResult()) {
                                        if (obj instanceof DocumentSnapshot) {
                                            DocumentSnapshot userDoc = (DocumentSnapshot) obj;
                                            if (userDoc.exists()) {
                                                followers.add(User.fromDocument(userDoc));
                                            }
                                        }
                                    }
                                }
                                return followers;
                            });
                });
    }
    
    /**
     * Lấy danh sách following của một user
     */
    public Task<List<User>> getFollowing(String userId, int limit) {
        return firestore.collection(COLLECTION_FOLLOWS)
                .whereEqualTo("followerId", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    
                    QuerySnapshot snapshot = task.getResult();
                    if (snapshot == null || snapshot.isEmpty()) {
                        return Tasks.forResult(new ArrayList<>());
                    }
                    
                    List<Task<DocumentSnapshot>> userTasks = new ArrayList<>();
                    for (DocumentSnapshot followDoc : snapshot.getDocuments()) {
                        String followingId = followDoc.getString("followingId");
                        if (followingId != null) {
                            userTasks.add(firestore.collection(COLLECTION_USERS)
                                    .document(followingId)
                                    .get());
                        }
                    }
                    
                    return Tasks.whenAllSuccess(userTasks)
                            .continueWith(userTask -> {
                                List<User> following = new ArrayList<>();
                                if (userTask.isSuccessful() && userTask.getResult() != null) {
                                    for (Object obj : userTask.getResult()) {
                                        if (obj instanceof DocumentSnapshot) {
                                            DocumentSnapshot userDoc = (DocumentSnapshot) obj;
                                            if (userDoc.exists()) {
                                                following.add(User.fromDocument(userDoc));
                                            }
                                        }
                                    }
                                }
                                return following;
                            });
                });
    }
    
    /**
     * Lấy danh sách gợi ý bạn bè (Friend Suggestions)
     * Dựa trên: bạn bè của bạn bè, người dùng mới, người dùng có nhiều followers
     */
    public Task<List<User>> getFriendSuggestions(int limit) {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            return Tasks.forResult(new ArrayList<>());
        }
        
        String currentUserId = currentUser.getUid();
        
        // Lấy danh sách những người user đang follow
        return getFollowing(currentUserId, 50) // Lấy tối đa 50 người đang follow
                .continueWithTask(followingTask -> {
                    if (!followingTask.isSuccessful()) {
                        return Tasks.forResult(new ArrayList<>());
                    }
                    
                    List<User> following = followingTask.getResult();
                    List<String> followingIds = new ArrayList<>();
                    followingIds.add(currentUserId); // Thêm chính mình vào để loại trừ
                    for (User user : following) {
                        followingIds.add(user.getUserId());
                    }
                    
                    // Lấy danh sách bạn bè của bạn bè
                    List<Task<QuerySnapshot>> friendOfFriendsTasks = new ArrayList<>();
                    for (User friend : following) {
                        friendOfFriendsTasks.add(firestore.collection(COLLECTION_FOLLOWS)
                                .whereEqualTo("followerId", friend.getUserId())
                                .limit(10)
                                .get());
                    }
                    
                    if (friendOfFriendsTasks.isEmpty()) {
                        // Nếu không có bạn bè, lấy người dùng mới
                        return firestore.collection(COLLECTION_USERS)
                                .orderBy("createdAt", Query.Direction.DESCENDING)
                                .limit(limit)
                                .get()
                                .continueWith(task -> {
                                    List<User> suggestions = new ArrayList<>();
                                    if (task.isSuccessful() && task.getResult() != null) {
                                        for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                                            if (!followingIds.contains(doc.getId())) {
                                                suggestions.add(User.fromDocument(doc));
                                            }
                                        }
                                    }
                                    return suggestions;
                                });
                    }
                    
                    return Tasks.whenAllSuccess(friendOfFriendsTasks)
                            .continueWithTask(allTasks -> {
                                List<String> suggestedIds = new ArrayList<>();
                                
                                // Đếm số lần xuất hiện của mỗi user
                                Map<String, Integer> userCounts = new HashMap<>();
                                
                                if (allTasks.isSuccessful() && allTasks.getResult() != null) {
                                    for (Object obj : allTasks.getResult()) {
                                        if (obj instanceof QuerySnapshot) {
                                            QuerySnapshot snapshot = (QuerySnapshot) obj;
                                            for (DocumentSnapshot doc : snapshot.getDocuments()) {
                                                String suggestedId = doc.getString("followingId");
                                                if (suggestedId != null && !followingIds.contains(suggestedId)) {
                                                    userCounts.put(suggestedId, userCounts.getOrDefault(suggestedId, 0) + 1);
                                                }
                                            }
                                        }
                                    }
                                }
                                
                                // Sắp xếp theo số lần xuất hiện và lấy top users
                                List<Map.Entry<String, Integer>> sorted = new ArrayList<>(userCounts.entrySet());
                                sorted.sort((a, b) -> b.getValue().compareTo(a.getValue()));
                                
                                for (int i = 0; i < Math.min(limit, sorted.size()); i++) {
                                    suggestedIds.add(sorted.get(i).getKey());
                                }
                                
                                // Nếu không đủ, lấy thêm người dùng mới
                                if (suggestedIds.size() < limit) {
                                    return firestore.collection(COLLECTION_USERS)
                                            .orderBy("createdAt", Query.Direction.DESCENDING)
                                            .limit(limit - suggestedIds.size())
                                            .get()
                                            .continueWithTask(newUsersTask -> {
                                                if (newUsersTask.isSuccessful() && newUsersTask.getResult() != null) {
                                                    for (DocumentSnapshot doc : newUsersTask.getResult().getDocuments()) {
                                                        String userId = doc.getId();
                                                        if (!followingIds.contains(userId) && !suggestedIds.contains(userId)) {
                                                            suggestedIds.add(userId);
                                                        }
                                                    }
                                                }
                                                
                                                // Lấy thông tin user cho các suggestedIds
                                                if (suggestedIds.isEmpty()) {
                                                    return Tasks.forResult(new ArrayList<>());
                                                }
                                                
                                                List<Task<DocumentSnapshot>> userTasks = new ArrayList<>();
                                                for (String userId : suggestedIds) {
                                                    userTasks.add(firestore.collection(COLLECTION_USERS)
                                                            .document(userId)
                                                            .get());
                                                }
                                                
                                                return Tasks.whenAllSuccess(userTasks)
                                                        .continueWith(userTask -> {
                                                            List<User> suggestions = new ArrayList<>();
                                                            if (userTask.isSuccessful() && userTask.getResult() != null) {
                                                                for (Object obj : userTask.getResult()) {
                                                                    if (obj instanceof DocumentSnapshot) {
                                                                        DocumentSnapshot doc = (DocumentSnapshot) obj;
                                                                        if (doc.exists()) {
                                                                            suggestions.add(User.fromDocument(doc));
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            return suggestions;
                                                        });
                                            });
                                } else {
                                    // Đã đủ suggestions, lấy thông tin user
                                    if (suggestedIds.isEmpty()) {
                                        return Tasks.forResult(new ArrayList<>());
                                    }
                                    
                                    List<Task<DocumentSnapshot>> userTasks = new ArrayList<>();
                                    for (String userId : suggestedIds) {
                                        userTasks.add(firestore.collection(COLLECTION_USERS)
                                                .document(userId)
                                                .get());
                                    }
                                    
                                    return Tasks.whenAllSuccess(userTasks)
                                            .continueWith(userTask -> {
                                                List<User> suggestions = new ArrayList<>();
                                                if (userTask.isSuccessful() && userTask.getResult() != null) {
                                                    for (Object obj : userTask.getResult()) {
                                                        if (obj instanceof DocumentSnapshot) {
                                                            DocumentSnapshot doc = (DocumentSnapshot) obj;
                                                            if (doc.exists()) {
                                                                suggestions.add(User.fromDocument(doc));
                                                            }
                                                        }
                                                    }
                                                }
                                                return suggestions;
                                            });
                                }
                            });
                });
    }
    
    /**
     * Cập nhật followerCount và followingCount cho cả hai user
     */
    private Task<Void> updateFollowCounts(String followerId, String followingId) {
        UserRepository userRepository = new UserRepository();
        
        Task<Void> updateFollowerTask = userRepository.updateUserCounts(followerId);
        Task<Void> updateFollowingTask = userRepository.updateUserCounts(followingId);
        
        return Tasks.whenAll(updateFollowerTask, updateFollowingTask);
    }
    
    /**
     * Lấy số lượng followers (realtime listener)
     */
    public com.google.firebase.firestore.ListenerRegistration addFollowersCountListener(
            String userId, 
            com.google.firebase.firestore.EventListener<QuerySnapshot> listener) {
        return firestore.collection(COLLECTION_FOLLOWS)
                .whereEqualTo("followingId", userId)
                .addSnapshotListener(listener);
    }
    
    /**
     * Lấy số lượng following (realtime listener)
     */
    public com.google.firebase.firestore.ListenerRegistration addFollowingCountListener(
            String userId, 
            com.google.firebase.firestore.EventListener<QuerySnapshot> listener) {
        return firestore.collection(COLLECTION_FOLLOWS)
                .whereEqualTo("followerId", userId)
                .addSnapshotListener(listener);
    }
    
    /**
     * Tạo notification khi có người follow
     */
    private Task<Void> createFollowNotification(String followedUserId, String followerUserId) {
        // Get follower's info
        return firestore.collection("users")
                .document(followerUserId)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful() || task.getResult() == null || !task.getResult().exists()) {
                        return Tasks.forResult(null);
                    }
                    
                    com.google.firebase.firestore.DocumentSnapshot userDoc = task.getResult();
                    String followerName = userDoc.getString("displayName");
                    if (followerName == null || followerName.isEmpty()) {
                        followerName = userDoc.getString("username");
                    }
                    String followerAvatar = userDoc.getString("avatarUrl");
                    
                    // Create notification
                    Map<String, Object> notificationData = new HashMap<>();
                    notificationData.put("userId", followedUserId);
                    notificationData.put("fromUserId", followerUserId);
                    notificationData.put("fromUserName", followerName != null ? followerName : "");
                    notificationData.put("fromUserAvatarUrl", followerAvatar != null ? followerAvatar : "");
                    notificationData.put("type", "FOLLOW");
                    notificationData.put("title", "");
                    notificationData.put("message", "");
                    notificationData.put("referenceId", "");
                    notificationData.put("isRead", false);
                    notificationData.put("createdAt", com.google.firebase.Timestamp.now());
                    
                    return firestore.collection("notifications")
                            .add(notificationData)
                            .continueWith(t -> null);
                });
    }
}

