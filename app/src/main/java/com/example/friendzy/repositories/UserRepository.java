package com.example.friendzy.repositories;

import android.net.Uri;
import android.util.Log;
import com.example.friendzy.models.User;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository cho Users
 * Quản lý các thao tác với Firestore cho users
 */
public class UserRepository {
    private static final String TAG = "UserRepository";
    private static final String COLLECTION_USERS = "users";
    private static final String COLLECTION_FOLLOWS = "follows";
    
    private final FirebaseFirestore firestore;
    private final FirebaseStorage storage;
    private final FirebaseAuth auth;
    
    public UserRepository() {
        this.firestore = FirebaseFirestore.getInstance();
        this.storage = FirebaseStorage.getInstance();
        this.auth = FirebaseAuth.getInstance();
    }
    
    /**
     * Lấy thông tin user từ Firestore
     */
    public Task<User> getUser(String userId) {
        return firestore.collection(COLLECTION_USERS)
                .document(userId)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        DocumentSnapshot document = task.getResult();
                        if (document.exists()) {
                            return User.fromDocument(document);
                        } else {
                            Log.w(TAG, "User document does not exist: " + userId);
                        }
                    } else {
                        Exception exception = task.getException();
                        if (exception != null) {
                            Log.e(TAG, "Error getting user: " + userId, exception);
                        }
                    }
                    return null;
                });
    }
    
    /**
     * Lấy thông tin user hiện tại
     */
    public Task<User> getCurrentUser() {
        FirebaseUser firebaseUser = auth.getCurrentUser();
        if (firebaseUser == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        return getUser(firebaseUser.getUid());
    }
    
    /**
     * Tạo user mới trong Firestore
     */
    public Task<Void> createUser(User user) {
        // Tạo map trực tiếp một lần duy nhất
        Map<String, Object> userData = user.toMap();
        String avatarUrl = (String) userData.get("avatarUrl");
        Log.d(TAG, "Creating user with avatarUrl: " + avatarUrl);
        
        // Dùng set với Map thay vì User object để tránh Firestore serialize lại
        return firestore.collection(COLLECTION_USERS)
                .document(user.getUserId())
                .set(userData, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User created successfully with avatarUrl: " + avatarUrl);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating user: " + user.getUserId(), e);
                    if (e.getMessage() != null) {
                        Log.e(TAG, "Error message: " + e.getMessage());
                    }
                });
    }
    
    /**
     * Cập nhật thông tin user
     */
    public Task<Void> updateUser(String userId, Map<String, Object> updates) {
        updates.put("updatedAt", com.google.firebase.Timestamp.now());
        return firestore.collection(COLLECTION_USERS)
                .document(userId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User updated successfully: " + userId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating user", e);
                });
    }
    
    /**
     * Cập nhật profile (username, displayName, bio)
     */
    public Task<Void> updateProfile(String userId, String username, String displayName, String bio) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("username", username);
        updates.put("displayName", displayName);
        updates.put("bio", bio != null ? bio : "");
        return updateUser(userId, updates);
    }
    
    /**
     * Cập nhật avatar URL (dùng cho Google Sign-In avatar)
     */
    public Task<Void> updateUserAvatar(String userId, String avatarUrl) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("avatarUrl", avatarUrl);
        return updateUser(userId, updates);
    }
    
    /**
     * Upload avatar lên Firebase Storage
     */
    public Task<String> uploadAvatar(String userId, Uri imageUri) {
        if (userId == null || imageUri == null) {
            return Tasks.forException(new IllegalArgumentException("UserId and imageUri cannot be null"));
        }
        
        StorageReference avatarRef = storage.getReference()
                .child("users")
                .child(userId)
                .child("avatar")
                .child("avatar.jpg");
        
        // Thêm metadata cho file upload
        com.google.firebase.storage.StorageMetadata metadata = new com.google.firebase.storage.StorageMetadata.Builder()
                .setContentType("image/jpeg")
                .setCustomMetadata("userId", userId)
                .build();
        
        Log.d(TAG, "Starting avatar upload for user: " + userId);
        Log.d(TAG, "Storage path: " + avatarRef.getPath());
        
        return avatarRef.putFile(imageUri, metadata)
                .addOnProgressListener(snapshot -> {
                    double progress = (100.0 * snapshot.getBytesTransferred()) / snapshot.getTotalByteCount();
                    Log.d(TAG, "Upload progress: " + progress + "%");
                })
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Exception exception = task.getException();
                        if (exception != null) {
                            Log.e(TAG, "Upload failed: " + exception.getMessage(), exception);
                            // Kiểm tra loại lỗi cụ thể
                            if (exception.getMessage() != null) {
                                if (exception.getMessage().contains("404") || exception.getMessage().contains("Not Found")) {
                                    Log.e(TAG, "Storage bucket may not exist or Storage API not enabled. Please check Firebase Console.");
                                } else if (exception.getMessage().contains("PERMISSION_DENIED")) {
                                    Log.e(TAG, "Storage permission denied. Please check Storage rules in Firebase Console.");
                                }
                            }
                        }
                        throw task.getException();
                    }
                    Log.d(TAG, "Upload successful, getting download URL");
                    return avatarRef.getDownloadUrl();
                })
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        String downloadUrl = task.getResult().toString();
                        Log.d(TAG, "Download URL: " + downloadUrl);
                        // Cập nhật avatarUrl trong Firestore
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("avatarUrl", downloadUrl);
                        updateUser(userId, updates);
                        return downloadUrl;
                    } else {
                        Exception exception = task.getException();
                        if (exception != null) {
                            Log.e(TAG, "Failed to get download URL: " + exception.getMessage(), exception);
                        }
                        throw task.getException();
                    }
                });
    }
    
    /**
     * Kiểm tra username đã tồn tại chưa (trừ user hiện tại nếu đang edit)
     */
    public Task<Boolean> isUsernameAvailable(String username) {
        return isUsernameAvailable(username, null);
    }
    
    /**
     * Kiểm tra username đã tồn tại chưa (trừ userId cụ thể)
     */
    public Task<Boolean> isUsernameAvailable(String username, String excludeUserId) {
        return firestore.collection(COLLECTION_USERS)
                .whereEqualTo("username", username)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        if (snapshot == null || snapshot.isEmpty()) {
                            return true;
                        }
                        // Nếu có excludeUserId, kiểm tra xem có phải là user đó không
                        if (excludeUserId != null && snapshot.size() == 1) {
                            DocumentSnapshot doc = snapshot.getDocuments().get(0);
                            return excludeUserId.equals(doc.getId());
                        }
                        return false;
                    }
                    return false;
                });
    }
    
    /**
     * Lấy số lượng followers
     */
    public Task<Long> getFollowerCount(String userId) {
        return firestore.collection(COLLECTION_FOLLOWS)
                .whereEqualTo("followingId", userId)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        return snapshot != null ? (long) snapshot.size() : 0L;
                    }
                    return 0L;
                });
    }
    
    /**
     * Lấy số lượng following
     */
    public Task<Long> getFollowingCount(String userId) {
        return firestore.collection(COLLECTION_FOLLOWS)
                .whereEqualTo("followerId", userId)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        return snapshot != null ? (long) snapshot.size() : 0L;
                    }
                    return 0L;
                });
    }
    
    /**
     * Lấy số lượng posts của user
     */
    public Task<Long> getPostCount(String userId) {
        return firestore.collection("posts")
                .whereEqualTo("userId", userId)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        return snapshot != null ? (long) snapshot.size() : 0L;
                    }
                    return 0L;
                });
    }
    
    /**
     * Cập nhật số lượng followers/following/posts trong user document
     */
    public Task<Void> updateUserCounts(String userId) {
        Task<Long> followerTask = getFollowerCount(userId);
        Task<Long> followingTask = getFollowingCount(userId);
        Task<Long> postTask = getPostCount(userId);
        
        return Tasks.whenAll(followerTask, followingTask, postTask)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("followerCount", followerTask.getResult());
                    updates.put("followingCount", followingTask.getResult());
                    updates.put("postCount", postTask.getResult());
                    
                    return updateUser(userId, updates);
                });
    }
    
    /**
     * Search users by username or display name
     * @param query Search query (minimum 2 characters)
     * @return Task with list of matching users
     */
    public Task<List<User>> searchUsers(String query) {
        if (query == null || query.trim().length() < 2) {
            return Tasks.forResult(new ArrayList<>());
        }
        
        String searchQuery = query.trim().toLowerCase();
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        
        // Search by username (case-insensitive)
        // Note: Firestore doesn't support case-insensitive search natively
        // We'll fetch users and filter in memory
        return firestore.collection(COLLECTION_USERS)
                .orderBy("username")
                .limit(50) // Limit to avoid fetching too many users
                .get()
                .continueWith(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    
                    List<User> results = new ArrayList<>();
                    QuerySnapshot snapshot = task.getResult();
                    
                    if (snapshot != null) {
                        for (QueryDocumentSnapshot document : snapshot) {
                            User user = User.fromDocument(document);
                            
                            // Skip current user
                            if (currentUserId != null && user.getUserId().equals(currentUserId)) {
                                continue;
                            }
                            
                            // Check if username or displayName contains query (case-insensitive)
                            String username = user.getUsername() != null ? user.getUsername().toLowerCase() : "";
                            String displayName = user.getDisplayName() != null ? user.getDisplayName().toLowerCase() : "";
                            
                            if (username.contains(searchQuery) || displayName.contains(searchQuery)) {
                                results.add(user);
                            }
                            
                            // Limit results to 20
                            if (results.size() >= 20) {
                                break;
                            }
                        }
                    }
                    
                    return results;
                });
    }
}
