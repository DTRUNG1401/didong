package com.example.friendzy.repositories;

import android.net.Uri;
import android.util.Log;
import com.example.friendzy.models.Post;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.OnProgressListener;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository cho Posts
 * Quản lý các thao tác với Firestore cho posts
 */
public class PostRepository {
    private static final String TAG = "PostRepository";
    private static final String COLLECTION_POSTS = "posts";
    private static final String COLLECTION_LIKES = "likes";
    private static final String COLLECTION_SAVED_POSTS = "savedPosts";
    
    private final FirebaseFirestore firestore;
    private final FirebaseAuth auth;
    private final FirebaseStorage storage;
    
    public PostRepository() {
        this.firestore = FirebaseFirestore.getInstance();
        this.auth = FirebaseAuth.getInstance();
        this.storage = FirebaseStorage.getInstance();
    }
    
    /**
     * Get Firestore instance (for updating posts)
     */
    public FirebaseFirestore getFirestore() {
        return firestore;
    }
    
    /**
     * Lấy danh sách posts từ những người user đang follow
     * Sắp xếp theo thời gian mới nhất
     */
    public Task<List<Post>> getFeedPosts(int limit) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        // TODO: Filter by following users
        // For now, get all posts sorted by createdAt
        return firestore.collection(COLLECTION_POSTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        List<Post> posts = new ArrayList<>();
                        List<String> postIds = new ArrayList<>();
                        
                        for (QueryDocumentSnapshot document : snapshot) {
                            Post post = Post.fromDocument(document);
                            posts.add(post);
                            postIds.add(post.getPostId());
                        }
                        
                        // Check which posts are liked by current user
                        if (!postIds.isEmpty() && currentUserId != null) {
                            checkLikedPosts(posts, postIds, currentUserId);
                        }
                        
                        return posts;
                    } else {
                        Log.e(TAG, "Error getting feed posts", task.getException());
                        throw task.getException();
                    }
                });
    }
    
    /**
     * Lấy thêm posts (pagination)
     */
    public Task<List<Post>> getMoreFeedPosts(Timestamp lastPostTime, int limit) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        return firestore.collection(COLLECTION_POSTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(lastPostTime)
                .limit(limit)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        List<Post> posts = new ArrayList<>();
                        List<String> postIds = new ArrayList<>();
                        
                        for (QueryDocumentSnapshot document : snapshot) {
                            Post post = Post.fromDocument(document);
                            posts.add(post);
                            postIds.add(post.getPostId());
                        }
                        
                        // Check which posts are liked by current user
                        if (!postIds.isEmpty() && currentUserId != null) {
                            checkLikedPosts(posts, postIds, currentUserId);
                        }
                        
                        return posts;
                    } else {
                        Log.e(TAG, "Error getting more feed posts", task.getException());
                        throw task.getException();
                    }
                });
    }
    
    /**
     * Lấy posts của một user cụ thể
     */
    public Task<List<Post>> getUserPosts(String userId, int limit) {
        return firestore.collection(COLLECTION_POSTS)
                .whereEqualTo("userId", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        List<Post> posts = new ArrayList<>();
                        for (QueryDocumentSnapshot document : snapshot) {
                            posts.add(Post.fromDocument(document));
                        }
                        return posts;
                    } else {
                        Log.e(TAG, "Error getting user posts", task.getException());
                        throw task.getException();
                    }
                });
    }
    
    /**
     * Kiểm tra posts nào đã được like bởi current user
     */
    private void checkLikedPosts(List<Post> posts, List<String> postIds, String currentUserId) {
        // Query likes for all posts at once
        firestore.collection(COLLECTION_LIKES)
                .whereEqualTo("userId", currentUserId)
                .whereIn("postId", postIds)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        List<String> likedPostIds = new ArrayList<>();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            String postId = document.getString("postId");
                            if (postId != null) {
                                likedPostIds.add(postId);
                            }
                        }
                        
                        // Mark posts as liked
                        for (Post post : posts) {
                            if (likedPostIds.contains(post.getPostId())) {
                                post.setLiked(true);
                            }
                        }
                    }
                });
    }
    
    /**
     * Like một post
     */
    public Task<Void> likePost(String postId) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        Map<String, Object> likeData = new HashMap<>();
        likeData.put("userId", userId);
        likeData.put("postId", postId);
        likeData.put("createdAt", com.google.firebase.Timestamp.now());
        
        return firestore.collection(COLLECTION_LIKES)
                .document(userId + "_" + postId)
                .set(likeData)
                .continueWithTask(task -> {
                    if (task.isSuccessful()) {
                        // Update like count in post
                        return firestore.collection(COLLECTION_POSTS)
                                .document(postId)
                                .update("likeCount", com.google.firebase.firestore.FieldValue.increment(1));
                    }
                    throw task.getException();
                });
    }
    
    /**
     * Unlike một post
     */
    public Task<Void> unlikePost(String postId) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        return firestore.collection(COLLECTION_LIKES)
                .document(userId + "_" + postId)
                .delete()
                .continueWithTask(task -> {
                    if (task.isSuccessful()) {
                        // Update like count in post
                        return firestore.collection(COLLECTION_POSTS)
                                .document(postId)
                                .update("likeCount", com.google.firebase.firestore.FieldValue.increment(-1));
                    }
                    throw task.getException();
                });
    }
    
    /**
     * Tạo post mới
     */
    public Task<String> createPost(Post post) {
        return firestore.collection(COLLECTION_POSTS)
                .add(post.toMap())
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        String postId = task.getResult().getId();
                        // Update postId in the document
                        task.getResult().update("postId", postId);
                        // Update user's post count
                        firestore.collection("users")
                                .document(post.getUserId())
                                .update("postCount", com.google.firebase.firestore.FieldValue.increment(1));
                        return postId;
                    }
                    throw task.getException();
                });
    }
    
    /**
     * Upload ảnh lên Firebase Storage
     * @param postId ID của post
     * @param imageUri URI của ảnh
     * @param imageIndex Index của ảnh (0, 1, 2...)
     * @param progressListener Listener để theo dõi tiến trình upload
     * @return Task trả về download URL của ảnh
     */
    public Task<String> uploadPostImage(String postId, Uri imageUri, int imageIndex, 
                                         OnProgressListener<UploadTask.TaskSnapshot> progressListener) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        StorageReference imageRef = storage.getReference()
                .child("posts")
                .child(postId)
                .child("images")
                .child("image_" + imageIndex + ".jpg");
        
        com.google.firebase.storage.StorageMetadata metadata = 
                new com.google.firebase.storage.StorageMetadata.Builder()
                        .setContentType("image/jpeg")
                        .setCustomMetadata("postId", postId)
                        .setCustomMetadata("userId", userId)
                        .setCustomMetadata("imageIndex", String.valueOf(imageIndex))
                        .build();
        
        UploadTask uploadTask = imageRef.putFile(imageUri, metadata);
        
        if (progressListener != null) {
            uploadTask.addOnProgressListener(progressListener);
        }
        
        return uploadTask.continueWithTask(task -> {
            if (!task.isSuccessful()) {
                Log.e(TAG, "Error uploading image", task.getException());
                throw task.getException();
            }
            return imageRef.getDownloadUrl();
        }).continueWith(task -> {
            if (!task.isSuccessful()) {
                Log.e(TAG, "Error getting download URL", task.getException());
                throw task.getException();
            }
            return task.getResult().toString();
        });
    }
    
    /**
     * Upload video lên Firebase Storage
     * @param postId ID của post
     * @param videoUri URI của video
     * @param progressListener Listener để theo dõi tiến trình upload
     * @return Task trả về download URL của video
     */
    public Task<String> uploadPostVideo(String postId, Uri videoUri, 
                                        OnProgressListener<UploadTask.TaskSnapshot> progressListener) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        StorageReference videoRef = storage.getReference()
                .child("posts")
                .child(postId)
                .child("videos")
                .child("video.mp4");
        
        com.google.firebase.storage.StorageMetadata metadata = 
                new com.google.firebase.storage.StorageMetadata.Builder()
                        .setContentType("video/mp4")
                        .setCustomMetadata("postId", postId)
                        .setCustomMetadata("userId", userId)
                        .build();
        
        UploadTask uploadTask = videoRef.putFile(videoUri, metadata);
        
        if (progressListener != null) {
            uploadTask.addOnProgressListener(progressListener);
        }
        
        return uploadTask.continueWithTask(task -> {
            if (!task.isSuccessful()) {
                Log.e(TAG, "Error uploading video", task.getException());
                throw task.getException();
            }
            return videoRef.getDownloadUrl();
        }).continueWith(task -> {
            if (!task.isSuccessful()) {
                Log.e(TAG, "Error getting download URL", task.getException());
                throw task.getException();
            }
            return task.getResult().toString();
        });
    }
    
    /**
     * Lấy danh sách bài viết đã lưu của user
     */
    public Task<List<Post>> getSavedPosts(String userId) {
        return firestore.collection(COLLECTION_SAVED_POSTS)
                .whereEqualTo("userId", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Log.e(TAG, "Error getting saved posts", task.getException());
                        return Tasks.forException(task.getException());
                    }
                    
                    QuerySnapshot snapshot = task.getResult();
                    if (snapshot == null || snapshot.isEmpty()) {
                        return Tasks.forResult(new ArrayList<Post>());
                    }
                    
                    // Get all post IDs
                    List<String> postIds = new ArrayList<>();
                    for (QueryDocumentSnapshot document : snapshot) {
                        String postId = document.getString("postId");
                        if (postId != null) {
                            postIds.add(postId);
                        }
                    }
                    
                    if (postIds.isEmpty()) {
                        return Tasks.forResult(new ArrayList<Post>());
                    }
                    
                    // Get all posts in batches using whereIn (Firestore limit is 10 for 'in' queries)
                    // PostId is a field, not document ID
                    List<Task<QuerySnapshot>> batchTasks = new ArrayList<>();
                    for (int i = 0; i < postIds.size(); i += 10) {
                        int end = Math.min(i + 10, postIds.size());
                        List<String> batch = postIds.subList(i, end);
                        batchTasks.add(firestore.collection(COLLECTION_POSTS)
                                .whereIn("postId", batch)
                                .get());
                    }
                    
                    // Create a map to preserve order from savedPosts query
                    Map<String, Integer> orderMap = new HashMap<>();
                    for (int i = 0; i < postIds.size(); i++) {
                        orderMap.put(postIds.get(i), i);
                    }
                    
                    return Tasks.whenAllSuccess(batchTasks).continueWith(combinedTask -> {
                        if (!combinedTask.isSuccessful()) {
                            Log.e(TAG, "Error getting saved posts details", combinedTask.getException());
                            return new ArrayList<Post>();
                        }
                        
                        List<Post> posts = new ArrayList<>();
                        List<?> results = combinedTask.getResult();
                        if (results != null) {
                            for (Object result : results) {
                                if (result instanceof QuerySnapshot) {
                                    QuerySnapshot querySnapshot = (QuerySnapshot) result;
                                    for (QueryDocumentSnapshot document : querySnapshot) {
                                        Post post = Post.fromDocument(document);
                                        posts.add(post);
                                    }
                                }
                            }
                            
                            // Sort by original order from savedPosts query
                            posts.sort((p1, p2) -> {
                                Integer order1 = orderMap.get(p1.getPostId());
                                Integer order2 = orderMap.get(p2.getPostId());
                                if (order1 == null || order2 == null) {
                                    return 0;
                                }
                                return order1.compareTo(order2);
                            });
                        }
                        
                        return posts;
                    });
                });
    }
}
