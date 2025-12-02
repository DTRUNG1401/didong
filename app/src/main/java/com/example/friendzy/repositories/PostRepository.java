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
import java.util.Collections;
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
     * Lấy danh sách posts - hiển thị tất cả posts nhưng ưu tiên posts từ followed users
     * Sắp xếp theo thời gian mới nhất, với posts từ followed users được ưu tiên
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
                    
                    // Tạo danh sách userIds của followed users (bao gồm current user)
                    List<String> followedUserIds = new ArrayList<>();
                    followedUserIds.add(currentUserId); // Luôn bao gồm chính mình
                    if (followingUsers != null && !followingUsers.isEmpty()) {
                        for (com.example.friendzy.models.User user : followingUsers) {
                            followedUserIds.add(user.getUserId());
                        }
                    }
                    
                    // Lấy posts từ tất cả users, nhưng ưu tiên posts từ followed users
                    return getAllFeedPostsWithPriority(limit, currentUserId, followedUserIds);
                });
    }
    
    /**
     * Lấy tất cả posts với ưu tiên posts từ followed users
     */
    private Task<List<Post>> getAllFeedPostsWithPriority(int limit, String currentUserId, List<String> followedUserIds) {
        // Lấy nhiều posts hơn để đảm bảo có đủ sau khi filter và sắp xếp
        int fetchLimit = limit * 3; // Lấy 3x để có đủ posts sau khi ưu tiên
        
        return firestore.collection(COLLECTION_POSTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(fetchLimit)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Log.e(TAG, "Error getting all feed posts", task.getException());
                        throw task.getException();
                    }
                    
                    QuerySnapshot snapshot = task.getResult();
                    List<Post> allPosts = new ArrayList<>();
                    List<String> postIds = new ArrayList<>();
                    
                    // Phân loại posts: followed users vs others
                    List<Post> followedPosts = new ArrayList<>();
                    List<Post> otherPosts = new ArrayList<>();
                    
                    for (QueryDocumentSnapshot document : snapshot) {
                        Post post = Post.fromDocument(document);
                        if (post.getUserId() != null) {
                            if (followedUserIds.contains(post.getUserId())) {
                                followedPosts.add(post);
                            } else {
                                otherPosts.add(post);
                            }
                            postIds.add(post.getPostId());
                        }
                    }
                    
                    Log.d(TAG, "Found " + followedPosts.size() + " posts from followed users and " + 
                            otherPosts.size() + " posts from other users");
                    
                    // Sắp xếp mỗi danh sách theo thời gian
                    Collections.sort(followedPosts, (p1, p2) -> {
                        if (p1.getCreatedAt() == null || p2.getCreatedAt() == null) return 0;
                        return p2.getCreatedAt().compareTo(p1.getCreatedAt());
                    });
                    
                    Collections.sort(otherPosts, (p1, p2) -> {
                        if (p1.getCreatedAt() == null || p2.getCreatedAt() == null) return 0;
                        return p2.getCreatedAt().compareTo(p1.getCreatedAt());
                    });
                    
                    // Merge: ưu tiên posts từ followed users, sau đó posts từ others
                    // Sử dụng merge algorithm để đảm bảo thứ tự thời gian nhưng ưu tiên followed
                    allPosts = mergePostsWithPriority(followedPosts, otherPosts, limit);
                    
                    // Update postIds
                    postIds.clear();
                    for (Post post : allPosts) {
                        postIds.add(post.getPostId());
                    }
                    
                    // Check which posts are liked by current user
                    if (!postIds.isEmpty() && currentUserId != null) {
                        return checkLikedPosts(allPosts, postIds, currentUserId);
                    }
                    
                    return Tasks.forResult(allPosts);
                });
    }
    
    /**
     * Merge posts với ưu tiên: posts từ followed users được ưu tiên khi thời gian gần nhau
     * Cách đơn giản: Merge theo thứ tự thời gian, nhưng thêm priority boost cho followed posts
     */
    private List<Post> mergePostsWithPriority(List<Post> followedPosts, List<Post> otherPosts, int limit) {
        // Merge tất cả posts lại
        List<Post> allPosts = new ArrayList<>();
        allPosts.addAll(followedPosts);
        allPosts.addAll(otherPosts);
        
        // Tạo một Set để check nhanh xem post có phải từ followed users không
        java.util.Set<String> followedPostIds = new java.util.HashSet<>();
        for (Post post : followedPosts) {
            if (post.getPostId() != null) {
                followedPostIds.add(post.getPostId());
            }
        }
        
        // Sắp xếp với priority: posts từ followed users có "boost" thời gian
        // Điều này làm cho posts từ followed users xuất hiện trước nếu thời gian gần nhau
        final long PRIORITY_BOOST_SECONDS = 3600; // 1 giờ boost cho followed posts
        
        Collections.sort(allPosts, (p1, p2) -> {
            Timestamp time1 = p1.getCreatedAt();
            Timestamp time2 = p2.getCreatedAt();
            
            if (time1 == null && time2 == null) return 0;
            if (time1 == null) return 1; // p1 không có thời gian, xếp sau
            if (time2 == null) return -1; // p2 không có thời gian, xếp sau
            
            // Kiểm tra xem post có phải từ followed users không
            boolean p1IsFollowed = p1.getPostId() != null && followedPostIds.contains(p1.getPostId());
            boolean p2IsFollowed = p2.getPostId() != null && followedPostIds.contains(p2.getPostId());
            
            // Tính toán "adjusted time" với priority boost
            long time1Seconds = time1.getSeconds();
            long time2Seconds = time2.getSeconds();
            
            // Thêm boost cho followed posts để chúng được ưu tiên khi thời gian gần nhau
            if (p1IsFollowed && !p2IsFollowed) {
                time1Seconds += PRIORITY_BOOST_SECONDS;
            } else if (!p1IsFollowed && p2IsFollowed) {
                time2Seconds += PRIORITY_BOOST_SECONDS;
            }
            
            // So sánh theo adjusted time (descending - mới nhất trước)
            return Long.compare(time2Seconds, time1Seconds);
        });
        
        // Giới hạn số lượng
        if (allPosts.size() > limit) {
            allPosts = allPosts.subList(0, limit);
        }
        
        return allPosts;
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
                    Collections.sort(allPosts, (p1, p2) -> {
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
     * Lấy thêm posts (pagination) - lấy tất cả posts nhưng ưu tiên posts từ followed users
     * @param lastPostTime Thời gian của post cuối cùng
     * @param limit Số lượng posts cần lấy
     * @param forceSuggested Tham số này không còn được sử dụng, giữ lại để tương thích
     */
    public Task<List<Post>> getMoreFeedPosts(Timestamp lastPostTime, int limit, boolean forceSuggested) {
        String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (currentUserId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        if (lastPostTime == null) {
            // Nếu không có lastPostTime, load từ đầu
            return getFeedPosts(limit);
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
                    
                    // Tạo danh sách userIds của followed users (bao gồm current user)
                    List<String> followedUserIds = new ArrayList<>();
                    followedUserIds.add(currentUserId);
                    if (followingUsers != null && !followingUsers.isEmpty()) {
                        for (com.example.friendzy.models.User user : followingUsers) {
                            followedUserIds.add(user.getUserId());
                        }
                    }
                    
                    // Lấy tất cả posts sau lastPostTime với ưu tiên posts từ followed users
                    return getMoreFeedPostsWithPriority(lastPostTime, limit, currentUserId, followedUserIds);
                });
    }
    
    /**
     * Lấy thêm posts với ưu tiên posts từ followed users
     */
    private Task<List<Post>> getMoreFeedPostsWithPriority(Timestamp lastPostTime, int limit, String currentUserId, List<String> followedUserIds) {
        // Lấy nhiều posts hơn để đảm bảo có đủ sau khi filter và sắp xếp
        int fetchLimit = limit * 3;
        
        return firestore.collection(COLLECTION_POSTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(lastPostTime)
                .limit(fetchLimit)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Log.e(TAG, "Error getting more feed posts", task.getException());
                        throw task.getException();
                    }
                    
                    QuerySnapshot snapshot = task.getResult();
                    List<Post> allPosts = new ArrayList<>();
                    List<String> postIds = new ArrayList<>();
                    
                    // Phân loại posts: followed users vs others
                    List<Post> followedPosts = new ArrayList<>();
                    List<Post> otherPosts = new ArrayList<>();
                    
                    for (QueryDocumentSnapshot document : snapshot) {
                        Post post = Post.fromDocument(document);
                        if (post.getUserId() != null) {
                            if (followedUserIds.contains(post.getUserId())) {
                                followedPosts.add(post);
                            } else {
                                otherPosts.add(post);
                            }
                            postIds.add(post.getPostId());
                        }
                    }
                    
                    Log.d(TAG, "Found " + followedPosts.size() + " more posts from followed users and " + 
                            otherPosts.size() + " more posts from other users");
                    
                    // Sắp xếp mỗi danh sách theo thời gian
                    Collections.sort(followedPosts, (p1, p2) -> {
                        if (p1.getCreatedAt() == null || p2.getCreatedAt() == null) return 0;
                        return p2.getCreatedAt().compareTo(p1.getCreatedAt());
                    });
                    
                    Collections.sort(otherPosts, (p1, p2) -> {
                        if (p1.getCreatedAt() == null || p2.getCreatedAt() == null) return 0;
                        return p2.getCreatedAt().compareTo(p1.getCreatedAt());
                    });
                    
                    // Merge với priority
                    List<Post> mergedPosts = mergePostsWithPriority(followedPosts, otherPosts, limit);
                    
                    // Update postIds
                    postIds.clear();
                    for (Post post : mergedPosts) {
                        postIds.add(post.getPostId());
                    }
                    
                    // Check which posts are liked by current user
                    if (!postIds.isEmpty() && currentUserId != null) {
                        return checkLikedPosts(mergedPosts, postIds, currentUserId);
                    }
                    
                    return Tasks.forResult(mergedPosts);
                });
    }
    
    /**
     * Lấy suggested posts từ users khác (không follow và không phải chính mình)
     */
    public Task<List<Post>> getSuggestedPosts(Timestamp lastPostTime, int limit, String currentUserId, List<String> excludeUserIds) {
        // Lấy tất cả posts, loại trừ posts từ excludeUserIds
        Query query = firestore.collection(COLLECTION_POSTS)
                .orderBy("createdAt", Query.Direction.DESCENDING);
        
        // Nếu có lastPostTime, dùng startAfter, nếu không thì lấy từ đầu
        if (lastPostTime != null) {
            query = query.startAfter(lastPostTime);
        }
        
        // Lấy nhiều hơn để filter (vì có thể nhiều posts từ excludeUserIds)
        // Tăng lên 5x để đảm bảo có đủ posts sau khi filter (có thể tất cả posts đều từ excludeUserIds)
        int fetchLimit = Math.max(limit * 5, 50); // Lấy ít nhất 50 posts để filter
        
        return query.limit(fetchLimit)
                .get()
                .continueWithTask(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        List<Post> suggestedPosts = new ArrayList<>();
                        List<String> postIds = new ArrayList<>();
                        
                        // Filter posts - chỉ lấy posts từ users không trong excludeUserIds
                        for (QueryDocumentSnapshot document : snapshot) {
                            Post post = Post.fromDocument(document);
                            if (post.getUserId() != null && !excludeUserIds.contains(post.getUserId())) {
                                suggestedPosts.add(post);
                                postIds.add(post.getPostId());
                            }
                        }
                        
                        Log.d(TAG, "Filtered suggested posts: " + suggestedPosts.size() + " out of " + 
                                (snapshot != null ? snapshot.size() : 0) + " total posts (excluded " + 
                                excludeUserIds.size() + " users)");
                        
                        // Giới hạn số lượng
                        if (suggestedPosts.size() > limit) {
                            suggestedPosts = suggestedPosts.subList(0, limit);
                            postIds.clear();
                            for (Post post : suggestedPosts) {
                                postIds.add(post.getPostId());
                            }
                        }
                        
                        // Check which posts are liked by current user
                        if (!postIds.isEmpty() && currentUserId != null) {
                            return checkLikedPosts(suggestedPosts, postIds, currentUserId);
                        }
                        
                        return Tasks.forResult(suggestedPosts);
                    } else {
                        Log.e(TAG, "Error getting suggested posts", task.getException());
                        throw task.getException();
                    }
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
                    Collections.sort(allPosts, (p1, p2) -> {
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
     * Kiểm tra posts nào đã được like và save bởi current user
     * Returns Task để có thể chờ kết quả trước khi return posts
     */
    private Task<List<Post>> checkLikedPosts(List<Post> posts, List<String> postIds, String currentUserId) {
        if (postIds == null || postIds.isEmpty() || currentUserId == null) {
            return Tasks.forResult(posts);
        }
        
        // Query likes for all posts at once
        // Firestore whereIn chỉ hỗ trợ tối đa 10 items, nên cần chia batch
        final int BATCH_SIZE = 10;
        List<Task<QuerySnapshot>> likeTasks = new ArrayList<>();
        
        for (int i = 0; i < postIds.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, postIds.size());
            List<String> batch = postIds.subList(i, end);
            
            Task<QuerySnapshot> batchTask = firestore.collection(COLLECTION_LIKES)
                    .whereEqualTo("userId", currentUserId)
                    .whereIn("postId", batch)
                    .get();
            
            likeTasks.add(batchTask);
        }
        
        // Nếu không có likeTasks, chỉ cần check saved state
        Task<Void> likesCombinedTask;
        if (likeTasks.isEmpty()) {
            likesCombinedTask = Tasks.forResult(null);
        } else {
            likesCombinedTask = Tasks.whenAllSuccess(likeTasks).continueWith(allTasks -> {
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
                
                return null;
            });
        }
        
        // Đồng thời lấy danh sách postId đã được save để set isSaved
        Task<List<String>> savedIdsTask = getSavedPostIds(currentUserId);
        
        return Tasks.whenAll(likesCombinedTask, savedIdsTask).continueWith(task -> {
            try {
                List<String> savedPostIds = savedIdsTask.getResult();
                if (savedPostIds != null) {
                    for (Post post : posts) {
                        if (savedPostIds.contains(post.getPostId())) {
                            post.setSaved(true);
                        }
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "Error checking saved posts for current user", e);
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
                })
                .continueWithTask(task -> {
                    if (task.isSuccessful()) {
                        // Create notification for post owner (if not liking own post)
                        return createLikeNotification(postId, userId);
                    }
                    throw task.getException();
                });
    }
    
    /**
     * Tạo notification khi có người like post
     */
    private Task<Void> createLikeNotification(String postId, String likerUserId) {
        // Get post to check owner
        return firestore.collection(COLLECTION_POSTS)
                .document(postId)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful() || task.getResult() == null || !task.getResult().exists()) {
                        return Tasks.forResult(null);
                    }
                    
                    DocumentSnapshot postDoc = task.getResult();
                    String postOwnerId = postDoc.getString("userId");
                    
                    // Don't create notification if user likes their own post
                    if (postOwnerId == null || postOwnerId.equals(likerUserId)) {
                        return Tasks.forResult(null);
                    }
                    
                    // Get liker's info
                    return firestore.collection("users")
                            .document(likerUserId)
                            .get()
                            .continueWithTask(userTask -> {
                                if (!userTask.isSuccessful() || userTask.getResult() == null) {
                                    return Tasks.forResult(null);
                                }
                                
                                DocumentSnapshot userDoc = userTask.getResult();
                                String likerName = userDoc.getString("displayName");
                                if (likerName == null || likerName.isEmpty()) {
                                    likerName = userDoc.getString("username");
                                }
                                String likerAvatar = userDoc.getString("avatarUrl");
                                
                                // Create notification
                                Map<String, Object> notificationData = new HashMap<>();
                                notificationData.put("userId", postOwnerId);
                                notificationData.put("fromUserId", likerUserId);
                                notificationData.put("fromUserName", likerName != null ? likerName : "");
                                notificationData.put("fromUserAvatarUrl", likerAvatar != null ? likerAvatar : "");
                                notificationData.put("type", "LIKE");
                                notificationData.put("title", "");
                                notificationData.put("message", "");
                                notificationData.put("referenceId", postId);
                                notificationData.put("isRead", false);
                                notificationData.put("createdAt", Timestamp.now());
                                
                                return firestore.collection("notifications")
                                        .add(notificationData)
                                        .continueWith(t -> null);
                            });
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
     * Upload ảnh lên Firebase Storage với compression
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
        
        // Compress image before upload
        return Tasks.call(() -> {
            android.content.Context context = com.google.firebase.FirebaseApp.getInstance().getApplicationContext();
            java.io.File compressedFile = com.example.friendzy.utils.ImageUtils.compressImage(context, imageUri);
            return android.net.Uri.fromFile(compressedFile);
        }).continueWithTask(compressTask -> {
            Uri uploadUri = imageUri; // Default to original
            if (compressTask.isSuccessful()) {
                uploadUri = compressTask.getResult();
            } else {
                Log.w(TAG, "Image compression failed, using original", compressTask.getException());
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
            
            UploadTask uploadTask = imageRef.putFile(uploadUri, metadata);
            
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
     * Upload video thumbnail lên Firebase Storage
     * @param postId ID của post
     * @param thumbnailUri URI của thumbnail (JPEG)
     * @param progressListener Listener để theo dõi tiến trình upload (tuỳ chọn)
     * @return Task trả về download URL của thumbnail
     */
    public Task<String> uploadPostVideoThumbnail(String postId, Uri thumbnailUri,
                                                 OnProgressListener<UploadTask.TaskSnapshot> progressListener) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        StorageReference thumbRef = storage.getReference()
                .child("posts")
                .child(postId)
                .child("videos")
                .child("thumbnail.jpg");
        
        com.google.firebase.storage.StorageMetadata metadata =
                new com.google.firebase.storage.StorageMetadata.Builder()
                        .setContentType("image/jpeg")
                        .setCustomMetadata("postId", postId)
                        .setCustomMetadata("userId", userId)
                        .build();
        
        UploadTask uploadTask = thumbRef.putFile(thumbnailUri, metadata);
        
        if (progressListener != null) {
            uploadTask.addOnProgressListener(progressListener);
        }
        
        return uploadTask.continueWithTask(task -> {
            if (!task.isSuccessful()) {
                Log.e(TAG, "Error uploading video thumbnail", task.getException());
                throw task.getException();
            }
            return thumbRef.getDownloadUrl();
        }).continueWith(task -> {
            if (!task.isSuccessful()) {
                Log.e(TAG, "Error getting thumbnail download URL", task.getException());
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
                                        // Tất cả posts trong danh sách này đều đã được save bởi user hiện tại
                                        post.setSaved(true);
                                        posts.add(post);
                                    }
                                }
                            }
                            
                            // Sort by original order from savedPosts query
                            Collections.sort(posts, (p1, p2) -> {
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
    
    /**
     * Get a single post by ID
     */
    public Task<Post> getPost(String postId) {
        return firestore.collection(COLLECTION_POSTS)
                .document(postId)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful() || task.getResult() == null || !task.getResult().exists()) {
                        Log.e(TAG, "Post not found or error getting post", task.getException());
                        return Tasks.forResult((Post) null);
                    }

                    DocumentSnapshot document = task.getResult();
                    Post post = Post.fromDocument(document);

                    // Check like/saved state for current user and return post only after both checks complete
                    String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
                    if (currentUserId == null) {
                        return Tasks.forResult(post);
                    }

                    Task<DocumentSnapshot> likeDocTask = firestore.collection(COLLECTION_LIKES)
                            .document(currentUserId + "_" + post.getPostId())
                            .get();

                    Task<DocumentSnapshot> savedDocTask = firestore.collection(COLLECTION_SAVED_POSTS)
                            .document(currentUserId + "_" + post.getPostId())
                            .get();

                    return Tasks.whenAllSuccess(likeDocTask, savedDocTask)
                            .continueWith(t -> {
                                try {
                                    if (likeDocTask.isSuccessful() && likeDocTask.getResult() != null
                                            && likeDocTask.getResult().exists()) {
                                        post.setLiked(true);
                                    }
                                } catch (Exception e) {
                                    Log.w(TAG, "Error checking liked state for post " + postId, e);
                                }

                                try {
                                    if (savedDocTask.isSuccessful() && savedDocTask.getResult() != null
                                            && savedDocTask.getResult().exists()) {
                                        post.setSaved(true);
                                    }
                                } catch (Exception e) {
                                    Log.w(TAG, "Error checking saved state for post " + postId, e);
                                }

                                return post;
                            });
                });
    }
    
    private void checkLikedPost(Post post, String userId) {
        firestore.collection(COLLECTION_LIKES)
                .document(userId + "_" + post.getPostId())
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        post.setLiked(true);
                    }
                });
    }
    
    private void checkSavedPost(Post post, String userId) {
        firestore.collection(COLLECTION_SAVED_POSTS)
                .document(userId + "_" + post.getPostId())
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        post.setSaved(true);
                    }
                });
    }
    
    /**
     * Update post caption
     */
    public Task<Void> updatePostCaption(String postId, String newCaption) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        Map<String, Object> updates = new HashMap<>();
        updates.put("caption", newCaption);
        updates.put("updatedAt", Timestamp.now());
        updates.put("isEdited", true);
        
        return firestore.collection(COLLECTION_POSTS)
                .document(postId)
                .update(updates);
    }
    
    /**
     * Delete post and all associated data (images, videos, likes, comments, saved posts)
     */
    public Task<Void> deletePost(String postId, String userId) {
        if (userId == null || postId == null) {
            return Tasks.forException(new Exception("Invalid parameters"));
        }
        
        // First, get the post to check ownership and get media URLs
        return firestore.collection(COLLECTION_POSTS)
                .document(postId)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful() || task.getResult() == null || !task.getResult().exists()) {
                        return Tasks.forException(new Exception("Post not found"));
                    }
                    
                    DocumentSnapshot document = task.getResult();
                    String postUserId = document.getString("userId");
                    
                    // Check ownership
                    if (!userId.equals(postUserId)) {
                        return Tasks.forException(new Exception("You don't have permission to delete this post"));
                    }
                    
                    Post post = Post.fromDocument(document);
                    
                    // Delete media files from Storage
                    List<Task<Void>> deleteTasks = new ArrayList<>();
                    
                    // Delete images
                    if (post.hasImages()) {
                        for (int i = 0; i < post.getImageUrls().size(); i++) {
                            StorageReference imageRef = storage.getReference()
                                    .child("posts")
                                    .child(postId)
                                    .child("images")
                                    .child("image_" + i + ".jpg");
                            deleteTasks.add(imageRef.delete().continueWith(t -> null)); // Continue even if fails
                        }
                    }
                    
                    // Delete video
                    if (post.hasVideo()) {
                        StorageReference videoRef = storage.getReference()
                                .child("posts")
                                .child(postId)
                                .child("videos")
                                .child("video.mp4");
                        deleteTasks.add(videoRef.delete().continueWith(t -> null)); // Continue even if fails
                    }
                    
                    // Delete likes
                    Task<Void> deleteLikesTask = firestore.collection(COLLECTION_LIKES)
                            .whereEqualTo("postId", postId)
                            .get()
                            .continueWithTask(likesTask -> {
                                if (likesTask.isSuccessful() && likesTask.getResult() != null) {
                                    List<Task<Void>> likeDeleteTasks = new ArrayList<>();
                                    for (QueryDocumentSnapshot likeDoc : likesTask.getResult()) {
                                        likeDeleteTasks.add(likeDoc.getReference().delete());
                                    }
                                    return Tasks.whenAll(likeDeleteTasks);
                                }
                                return Tasks.forResult(null);
                            });
                    deleteTasks.add(deleteLikesTask);
                    
                    // Delete saved posts
                    Task<Void> deleteSavedTask = firestore.collection(COLLECTION_SAVED_POSTS)
                            .whereEqualTo("postId", postId)
                            .get()
                            .continueWithTask(savedTask -> {
                                if (savedTask.isSuccessful() && savedTask.getResult() != null) {
                                    List<Task<Void>> savedDeleteTasks = new ArrayList<>();
                                    for (QueryDocumentSnapshot savedDoc : savedTask.getResult()) {
                                        savedDeleteTasks.add(savedDoc.getReference().delete());
                                    }
                                    return Tasks.whenAll(savedDeleteTasks);
                                }
                                return Tasks.forResult(null);
                            });
                    deleteTasks.add(deleteSavedTask);
                    
                    // Delete comments
                    Task<Void> deleteCommentsTask = firestore.collection("comments")
                            .whereEqualTo("postId", postId)
                            .get()
                            .continueWithTask(commentsTask -> {
                                if (commentsTask.isSuccessful() && commentsTask.getResult() != null) {
                                    List<Task<Void>> commentDeleteTasks = new ArrayList<>();
                                    for (QueryDocumentSnapshot commentDoc : commentsTask.getResult()) {
                                        commentDeleteTasks.add(commentDoc.getReference().delete());
                                    }
                                    return Tasks.whenAll(commentDeleteTasks);
                                }
                                return Tasks.forResult(null);
                            });
                    deleteTasks.add(deleteCommentsTask);
                    
                    // Wait for all deletions to complete
                    return Tasks.whenAll(deleteTasks)
                            .continueWithTask(allDeletesTask -> {
                                // Finally, delete the post document
                                return firestore.collection(COLLECTION_POSTS)
                                        .document(postId)
                                        .delete();
                            })
                            .continueWithTask(deletePostTask -> {
                                if (deletePostTask.isSuccessful()) {
                                    // Update user's post count
                                    return firestore.collection("users")
                                            .document(userId)
                                            .update("postCount", com.google.firebase.firestore.FieldValue.increment(-1));
                                }
                                throw deletePostTask.getException();
                            });
                });
    }
}
