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
        
        // Lấy danh sách following users
        FollowRepository followRepository = new FollowRepository();
        return followRepository.getFollowing(currentUserId, 100) // Lấy tối đa 100 người đang follow
                .continueWithTask(followingTask -> {
                    if (!followingTask.isSuccessful()) {
                        Log.e(TAG, "Error getting following users", followingTask.getException());
                        // Fallback: get all posts if can't get following list
                        return getFeedPostsFallback(limit, currentUserId);
                    }
                    
                    List<com.example.friendzy.models.User> followingUsers = followingTask.getResult();
                    
                    // Nếu không follow ai, chỉ lấy posts của chính mình
                    if (followingUsers == null || followingUsers.isEmpty()) {
                        List<String> userIds = new ArrayList<>();
                        userIds.add(currentUserId);
                        return getPostsFromUsers(userIds, limit, currentUserId);
                    }
                    
                    // Thêm current user vào danh sách để hiển thị posts của chính mình
                    List<String> userIds = new ArrayList<>();
                    userIds.add(currentUserId);
                    for (com.example.friendzy.models.User user : followingUsers) {
                        userIds.add(user.getUserId());
                    }
                    
                    return getPostsFromUsers(userIds, limit, currentUserId);
                });
    }
    
    /**
     * Fallback method: lấy tất cả posts nếu không lấy được following list
     */
    private Task<List<Post>> getFeedPostsFallback(int limit, String currentUserId) {
        return firestore.collection(COLLECTION_POSTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .continueWithTask(task -> {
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
                            return checkLikedPosts(posts, postIds, currentUserId);
                        }
                        
                        return Tasks.forResult(posts);
                    } else {
                        Log.e(TAG, "Error getting feed posts fallback", task.getException());
                        throw task.getException();
                    }
                });
    }
    
    /**
     * Lấy posts từ danh sách users
     * Firestore whereIn chỉ hỗ trợ tối đa 10 items, nên cần chia batch
     */
    private Task<List<Post>> getPostsFromUsers(List<String> userIds, int limit, String currentUserId) {
        if (userIds == null || userIds.isEmpty()) {
            return Tasks.forResult(new ArrayList<>());
        }
        
        // Firestore whereIn chỉ hỗ trợ tối đa 10 items
        final int BATCH_SIZE = 10;
        List<Task<QuerySnapshot>> tasks = new ArrayList<>();
        
        // Chia userIds thành các batch
        for (int i = 0; i < userIds.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, userIds.size());
            List<String> batch = userIds.subList(i, end);
            
            Task<QuerySnapshot> batchTask = firestore.collection(COLLECTION_POSTS)
                    .whereIn("userId", batch)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(limit)
                    .get();
            
            tasks.add(batchTask);
        }
        
        // Đợi tất cả queries hoàn thành và merge kết quả
        return Tasks.whenAllSuccess(tasks)
                .continueWithTask(allTasks -> {
                    List<Post> allPosts = new ArrayList<>();
                    List<String> postIds = new ArrayList<>();
                    
                    if (allTasks.isSuccessful() && allTasks.getResult() != null) {
                        for (Object obj : allTasks.getResult()) {
                            if (obj instanceof QuerySnapshot) {
                                QuerySnapshot snapshot = (QuerySnapshot) obj;
                                for (QueryDocumentSnapshot document : snapshot) {
                                    Post post = Post.fromDocument(document);
                                    allPosts.add(post);
                                    postIds.add(post.getPostId());
                                }
                            }
                        }
                    }
                    
                    // Sắp xếp lại theo thời gian (vì queries từ nhiều batch)
                    allPosts.sort((p1, p2) -> {
                        if (p1.getCreatedAt() == null || p2.getCreatedAt() == null) {
                            return 0;
                        }
                        return p2.getCreatedAt().compareTo(p1.getCreatedAt());
                    });
                    
                    // Giới hạn số lượng posts
                    if (allPosts.size() > limit) {
                        allPosts = allPosts.subList(0, limit);
                        // Update postIds accordingly
                        postIds.clear();
                        for (Post post : allPosts) {
                            postIds.add(post.getPostId());
                        }
                    }
                    
                    // Check which posts are liked by current user
                    if (!postIds.isEmpty() && currentUserId != null) {
                        return checkLikedPosts(allPosts, postIds, currentUserId);
                    }
                    
                    return Tasks.forResult(allPosts);
                });
    }
    
    /**
     * Lấy thêm posts (pagination) - chỉ từ following users
     */
    public Task<List<Post>> getMoreFeedPosts(Timestamp lastPostTime, int limit) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        // Lấy danh sách following users
        FollowRepository followRepository = new FollowRepository();
        return followRepository.getFollowing(currentUserId, 100)
                .continueWithTask(followingTask -> {
                    if (!followingTask.isSuccessful()) {
                        Log.e(TAG, "Error getting following users for pagination", followingTask.getException());
                        // Fallback: get all posts
                        return getMoreFeedPostsFallback(lastPostTime, limit, currentUserId);
                    }
                    
                    List<com.example.friendzy.models.User> followingUsers = followingTask.getResult();
                    
                    // Nếu không follow ai, chỉ lấy posts của chính mình
                    if (followingUsers == null || followingUsers.isEmpty()) {
                        List<String> userIds = new ArrayList<>();
                        userIds.add(currentUserId);
                        return getMorePostsFromUsers(userIds, lastPostTime, limit, currentUserId);
                    }
                    
                    // Thêm current user vào danh sách
                    List<String> userIds = new ArrayList<>();
                    userIds.add(currentUserId);
                    for (com.example.friendzy.models.User user : followingUsers) {
                        userIds.add(user.getUserId());
                    }
                    
                    return getMorePostsFromUsers(userIds, lastPostTime, limit, currentUserId);
                });
    }
    
    /**
     * Fallback method cho pagination
     */
    private Task<List<Post>> getMoreFeedPostsFallback(Timestamp lastPostTime, int limit, String currentUserId) {
        return firestore.collection(COLLECTION_POSTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(lastPostTime)
                .limit(limit)
                .get()
                .continueWithTask(task -> {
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
                            return checkLikedPosts(posts, postIds, currentUserId);
                        }
                        
                        return Tasks.forResult(posts);
                    } else {
                        Log.e(TAG, "Error getting more feed posts fallback", task.getException());
                        throw task.getException();
                    }
                });
    }
    
    /**
     * Lấy thêm posts từ danh sách users (pagination)
     */
    private Task<List<Post>> getMorePostsFromUsers(List<String> userIds, Timestamp lastPostTime, int limit, String currentUserId) {
        if (userIds == null || userIds.isEmpty()) {
            return Tasks.forResult(new ArrayList<>());
        }
        
        final int BATCH_SIZE = 10;
        List<Task<QuerySnapshot>> tasks = new ArrayList<>();
        
        // Chia userIds thành các batch
        for (int i = 0; i < userIds.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, userIds.size());
            List<String> batch = userIds.subList(i, end);
            
            Task<QuerySnapshot> batchTask = firestore.collection(COLLECTION_POSTS)
                    .whereIn("userId", batch)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .startAfter(lastPostTime)
                    .limit(limit)
                    .get();
            
            tasks.add(batchTask);
        }
        
        return Tasks.whenAllSuccess(tasks)
                .continueWithTask(allTasks -> {
                    List<Post> allPosts = new ArrayList<>();
                    List<String> postIds = new ArrayList<>();
                    
                    if (allTasks.isSuccessful() && allTasks.getResult() != null) {
                        for (Object obj : allTasks.getResult()) {
                            if (obj instanceof QuerySnapshot) {
                                QuerySnapshot snapshot = (QuerySnapshot) obj;
                                for (QueryDocumentSnapshot document : snapshot) {
                                    Post post = Post.fromDocument(document);
                                    allPosts.add(post);
                                    postIds.add(post.getPostId());
                                }
                            }
                        }
                    }
                    
                    // Sắp xếp lại theo thời gian
                    allPosts.sort((p1, p2) -> {
                        if (p1.getCreatedAt() == null || p2.getCreatedAt() == null) {
                            return 0;
                        }
                        return p2.getCreatedAt().compareTo(p1.getCreatedAt());
                    });
                    
                    // Giới hạn số lượng
                    if (allPosts.size() > limit) {
                        allPosts = allPosts.subList(0, limit);
                        postIds.clear();
                        for (Post post : allPosts) {
                            postIds.add(post.getPostId());
                        }
                    }
                    
                    // Check which posts are liked by current user
                    if (!postIds.isEmpty() && currentUserId != null) {
                        return checkLikedPosts(allPosts, postIds, currentUserId);
                    }
                    
                    return Tasks.forResult(allPosts);
                });
    }
    
    /**
     * Lấy posts của một user cụ thể
     */
    public Task<List<Post>> getUserPosts(String userId, int limit) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        
        return firestore.collection(COLLECTION_POSTS)
                .whereEqualTo("userId", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .continueWithTask(task -> {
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
                            return checkLikedPosts(posts, postIds, currentUserId);
                        }
                        
                        return Tasks.forResult(posts);
                    } else {
                        Log.e(TAG, "Error getting user posts", task.getException());
                        throw task.getException();
                    }
                });
    }
    
    /**
     * Kiểm tra posts nào đã được like bởi current user
     * Returns Task để có thể chờ kết quả trước khi return posts
     */
    private Task<List<Post>> checkLikedPosts(List<Post> posts, List<String> postIds, String currentUserId) {
        if (postIds == null || postIds.isEmpty() || currentUserId == null) {
            return Tasks.forResult(posts);
        }
        
        // Query likes for all posts at once
        // Firestore whereIn chỉ hỗ trợ tối đa 10 items, nên cần chia batch
        final int BATCH_SIZE = 10;
        List<Task<QuerySnapshot>> tasks = new ArrayList<>();
        
        for (int i = 0; i < postIds.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, postIds.size());
            List<String> batch = postIds.subList(i, end);
            
            Task<QuerySnapshot> batchTask = firestore.collection(COLLECTION_LIKES)
                    .whereEqualTo("userId", currentUserId)
                    .whereIn("postId", batch)
                    .get();
            
            tasks.add(batchTask);
        }
        
        if (tasks.isEmpty()) {
            return Tasks.forResult(posts);
        }
        
        return Tasks.whenAllSuccess(tasks).continueWith(allTasks -> {
            List<String> likedPostIds = new ArrayList<>();
            
            if (allTasks.isSuccessful() && allTasks.getResult() != null) {
                for (Object obj : allTasks.getResult()) {
                    if (obj instanceof QuerySnapshot) {
                        QuerySnapshot snapshot = (QuerySnapshot) obj;
                        for (QueryDocumentSnapshot document : snapshot) {
                            String postId = document.getString("postId");
                            if (postId != null) {
                                likedPostIds.add(postId);
                            }
                        }
                    }
                }
            }
            
            // Mark posts as liked
            for (Post post : posts) {
                if (likedPostIds.contains(post.getPostId())) {
                    post.setLiked(true);
                }
            }
            
            return posts;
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
    
    /**
     * Save một post (bookmark)
     */
    public Task<Void> savePost(String postId) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        Map<String, Object> savedPostData = new HashMap<>();
        savedPostData.put("userId", userId);
        savedPostData.put("postId", postId);
        savedPostData.put("createdAt", com.google.firebase.Timestamp.now());
        
        String savedPostDocId = userId + "_" + postId;
        return firestore.collection(COLLECTION_SAVED_POSTS)
                .document(savedPostDocId)
                .set(savedPostData);
    }
    
    /**
     * Unsave một post (remove bookmark)
     */
    public Task<Void> unsavePost(String postId) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        String savedPostDocId = userId + "_" + postId;
        return firestore.collection(COLLECTION_SAVED_POSTS)
                .document(savedPostDocId)
                .delete();
    }
    
    /**
     * Kiểm tra xem post đã được save chưa
     */
    public Task<Boolean> isPostSaved(String postId) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forResult(false);
        }
        
        String savedPostDocId = userId + "_" + postId;
        return firestore.collection(COLLECTION_SAVED_POSTS)
                .document(savedPostDocId)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        return task.getResult().exists();
                    }
                    return false;
                });
    }
    
    /**
     * Lấy danh sách post IDs đã được save bởi current user
     */
    public Task<List<String>> getSavedPostIds(String userId) {
        return firestore.collection(COLLECTION_SAVED_POSTS)
                .whereEqualTo("userId", userId)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        List<String> postIds = new ArrayList<>();
                        if (snapshot != null) {
                            for (QueryDocumentSnapshot document : snapshot) {
                                String postId = document.getString("postId");
                                if (postId != null) {
                                    postIds.add(postId);
                                }
                            }
                        }
                        return postIds;
                    }
                    return new ArrayList<>();
                });
    }
}
