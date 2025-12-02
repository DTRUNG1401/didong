package com.example.friendzy.repositories;

import android.util.Log;
import com.example.friendzy.models.Comment;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository cho Comments
 * Quản lý các thao tác với Firestore cho comments
 */
public class CommentRepository {
    private static final String TAG = "CommentRepository";
    private static final String COLLECTION_COMMENTS = "comments";
    private static final String COLLECTION_COMMENT_LIKES = "commentLikes";
    
    private final FirebaseFirestore firestore;
    private final FirebaseAuth auth;
    
    public CommentRepository() {
        this.firestore = FirebaseFirestore.getInstance();
        this.auth = FirebaseAuth.getInstance();
    }
    
    /**
     * Lấy danh sách comments của một post (chỉ top-level comments, không bao gồm replies)
     */
    public Task<List<Comment>> getPostComments(String postId, int limit) {
        // Lấy tất cả comments của post, sau đó filter để chỉ lấy top-level comments
        // Vì Firestore không hỗ trợ OR query cho null và empty string
        return firestore.collection(COLLECTION_COMMENTS)
                .whereEqualTo("postId", postId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(limit * 2) // Lấy nhiều hơn để filter
                .get()
                .continueWithTask(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        List<Comment> allComments = new ArrayList<>();
                        List<Comment> topLevelComments = new ArrayList<>();
                        List<String> commentIds = new ArrayList<>();
                        
                        if (snapshot != null) {
                            for (QueryDocumentSnapshot document : snapshot) {
                                Comment comment = Comment.fromDocument(document);
                                allComments.add(comment);
                                
                                // Filter: chỉ lấy top-level comments (parentCommentId là null hoặc empty)
                                String parentId = comment.getParentCommentId();
                                if (parentId == null || parentId.isEmpty()) {
                                    topLevelComments.add(comment);
                                    commentIds.add(comment.getCommentId());
                                }
                                
                                // Đủ số lượng rồi thì dừng
                                if (topLevelComments.size() >= limit) {
                                    break;
                                }
                            }
                            
                            // Giới hạn số lượng
                            if (topLevelComments.size() > limit) {
                                topLevelComments = topLevelComments.subList(0, limit);
                                commentIds.clear();
                                for (Comment comment : topLevelComments) {
                                    commentIds.add(comment.getCommentId());
                                }
                            }
                            
                            // Check which comments are liked by current user
                            String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
                            if (!commentIds.isEmpty() && currentUserId != null) {
                                return checkLikedCommentsTask(topLevelComments, commentIds, currentUserId);
                            }
                        }
                        
                        return Tasks.forResult(topLevelComments);
                    } else {
                        Log.e(TAG, "Error getting post comments", task.getException());
                        throw task.getException();
                    }
                });
    }
    
    /**
     * Check liked comments and return Task with updated comments
     */
    private Task<List<Comment>> checkLikedCommentsTask(List<Comment> comments, List<String> commentIds, String currentUserId) {
        if (commentIds == null || commentIds.isEmpty() || currentUserId == null) {
            return Tasks.forResult(comments);
        }
        
        // Firestore whereIn chỉ hỗ trợ tối đa 10 items
        final int BATCH_SIZE = 10;
        List<Task<QuerySnapshot>> tasks = new ArrayList<>();
        
        for (int i = 0; i < commentIds.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, commentIds.size());
            List<String> batch = commentIds.subList(i, end);
            
            Task<QuerySnapshot> batchTask = firestore.collection(COLLECTION_COMMENT_LIKES)
                    .whereEqualTo("userId", currentUserId)
                    .whereIn("commentId", batch)
                    .get();
            
            tasks.add(batchTask);
        }
        
        if (tasks.isEmpty()) {
            return Tasks.forResult(comments);
        }
        
        return Tasks.whenAllSuccess(tasks).continueWith(allTasks -> {
            List<String> likedCommentIds = new ArrayList<>();
            
            // Even if checking likes fails, still return comments
            try {
                if (allTasks.isSuccessful() && allTasks.getResult() != null) {
                    for (Object obj : allTasks.getResult()) {
                        if (obj instanceof QuerySnapshot) {
                            QuerySnapshot snapshot = (QuerySnapshot) obj;
                            for (QueryDocumentSnapshot document : snapshot) {
                                String commentId = document.getString("commentId");
                                if (commentId != null) {
                                    likedCommentIds.add(commentId);
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "Error checking liked comments, continuing anyway", e);
            }
            
            // Mark comments as liked
            for (Comment comment : comments) {
                if (likedCommentIds.contains(comment.getCommentId())) {
                    comment.setLiked(true);
                }
            }
            
            return comments;
        });
    }
    
    /**
     * Lấy danh sách replies của một comment (bao gồm cả nested replies)
     * Query theo rootCommentId để lấy tất cả replies trong thread
     */
    public Task<List<Comment>> getCommentReplies(String rootCommentId, int limit) {
        return firestore.collection(COLLECTION_COMMENTS)
                .whereEqualTo("rootCommentId", rootCommentId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(limit)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Log.e(TAG, "Error getting comment replies", task.getException());
                        throw task.getException();
                    }
                    
                    QuerySnapshot snapshot = task.getResult();
                    List<Comment> replies = new ArrayList<>();
                    List<String> commentIds = new ArrayList<>();
                    
                    if (snapshot != null) {
                        for (QueryDocumentSnapshot document : snapshot) {
                            Comment comment = Comment.fromDocument(document);
                            replies.add(comment);
                            commentIds.add(comment.getCommentId());
                        }
                    }
                    
                    // Check which replies are liked by current user and only return after flag is set
                    String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
                    if (!commentIds.isEmpty() && currentUserId != null) {
                        return checkLikedCommentsTask(replies, commentIds, currentUserId);
                    }
                    
                    return Tasks.forResult(replies);
                });
    }
    
    /**
     * Thêm comment mới
     */
    public Task<String> addComment(String postId, String text, String parentCommentId) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        // Get user info from UserRepository
        UserRepository userRepository = new UserRepository();
        return userRepository.getUser(userId)
                .continueWithTask(userTask -> {
                    if (!userTask.isSuccessful() || userTask.getResult() == null) {
                        return Tasks.forException(new Exception("Failed to get user info"));
                    }
                    
                    com.example.friendzy.models.User user = userTask.getResult();
                    
                    // If this is a reply, get parent comment to determine rootCommentId and parentUsername
                    if (parentCommentId != null && !parentCommentId.isEmpty()) {
                        return firestore.collection(COLLECTION_COMMENTS)
                                .document(parentCommentId)
                                .get()
                                .continueWithTask(parentTask -> {
                                    String rootCommentId = null;
                                    String parentUsername = null;
                                    
                                    if (parentTask.isSuccessful() && parentTask.getResult() != null) {
                                        DocumentSnapshot parentDoc = parentTask.getResult();
                                        // If parent has rootCommentId, use it; otherwise parent is the root
                                        String parentRoot = parentDoc.getString("rootCommentId");
                                        rootCommentId = (parentRoot != null && !parentRoot.isEmpty()) 
                                            ? parentRoot 
                                            : parentCommentId;
                                        
                                        // Get parent username
                                        parentUsername = parentDoc.getString("username");
                                    }
                                    
                                    return createAndSaveComment(postId, userId, user, text, parentCommentId, parentUsername, rootCommentId);
                                });
                    } else {
                        // Top-level comment, no rootCommentId or parentUsername
                        return createAndSaveComment(postId, userId, user, text, null, null, null);
                    }
                });
    }
    
    /**
     * Helper method to create and save comment
     */
    private Task<String> createAndSaveComment(String postId, String userId, com.example.friendzy.models.User user, 
                                               String text, String parentCommentId, String parentUsername, String rootCommentId) {
        // Create comment
        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setUsername(user.getUsername());
        comment.setUserAvatarUrl(user.getAvatarUrl());
        comment.setText(text);
        comment.setParentCommentId(parentCommentId != null ? parentCommentId : "");
        comment.setParentUsername(parentUsername != null ? parentUsername : "");
        comment.setRootCommentId(rootCommentId != null ? rootCommentId : "");
        comment.setCreatedAt(Timestamp.now());
        comment.setUpdatedAt(Timestamp.now());
        
        // Add to Firestore
        DocumentReference docRef = firestore.collection(COLLECTION_COMMENTS).document();
        String commentId = docRef.getId();
        comment.setCommentId(commentId);
        
        Map<String, Object> commentData = comment.toMap();
        return docRef.set(commentData)
                            .continueWithTask(setTask -> {
                                if (!setTask.isSuccessful()) {
                                    throw setTask.getException();
                                }
                                
                                // Update comment count in post
                                Task<Void> postUpdateTask = firestore.collection("posts")
                                        .document(postId)
                                        .update("commentCount", com.google.firebase.firestore.FieldValue.increment(1));
                                
                                // If this is a reply, update replyCount in root comment (not parent)
                                if (rootCommentId != null && !rootCommentId.isEmpty()) {
                                    Task<Void> replyCountTask = firestore.collection(COLLECTION_COMMENTS)
                                            .document(rootCommentId)
                                            .update("replyCount", com.google.firebase.firestore.FieldValue.increment(1));
                                    
                                    return Tasks.whenAll(postUpdateTask, replyCountTask)
                                            .continueWithTask(allTasks -> {
                                                if (!allTasks.isSuccessful()) {
                                                    Log.e(TAG, "Error updating counts", allTasks.getException());
                                                }
                                                // Create notification for reply
                                                return createReplyNotification(postId, parentCommentId, userId, user);
                                            })
                                            .continueWith(t -> commentId);
                                } else {
                                    return postUpdateTask.continueWithTask(updateTask -> {
                                        if (!updateTask.isSuccessful()) {
                                            Log.e(TAG, "Error updating comment count", updateTask.getException());
                                        }
                                        // Create notification for comment
                                        return createCommentNotification(postId, userId, user);
                                    })
                                    .continueWith(t -> commentId);
                                }
                            });
    }
    
    /**
     * Xóa comment
     */
    public Task<Void> deleteComment(String commentId, String postId) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        return firestore.collection(COLLECTION_COMMENTS)
                .document(commentId)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    
                    DocumentSnapshot document = task.getResult();
                    if (document == null || !document.exists()) {
                        return Tasks.forException(new Exception("Comment not found"));
                    }
                    
                    String commentUserId = document.getString("userId");
                    if (commentUserId == null || !commentUserId.equals(userId)) {
                        return Tasks.forException(new Exception("Not authorized to delete this comment"));
                    }
                    
                    // Delete comment
                    return firestore.collection(COLLECTION_COMMENTS)
                            .document(commentId)
                            .delete()
                            .continueWithTask(deleteTask -> {
                                if (!deleteTask.isSuccessful()) {
                                    throw deleteTask.getException();
                                }
                                
                                // Update comment count in post
                                return firestore.collection("posts")
                                        .document(postId)
                                        .update("commentCount", com.google.firebase.firestore.FieldValue.increment(-1));
                            });
                });
    }
    
    /**
     * Like một comment
     */
    public Task<Void> likeComment(String commentId) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        Map<String, Object> likeData = new HashMap<>();
        likeData.put("userId", userId);
        likeData.put("commentId", commentId);
        likeData.put("createdAt", Timestamp.now());
        
        return firestore.collection(COLLECTION_COMMENT_LIKES)
                .document(userId + "_" + commentId)
                .set(likeData)
                .continueWithTask(task -> {
                    if (task.isSuccessful()) {
                        // Update like count in comment
                        return firestore.collection(COLLECTION_COMMENTS)
                                .document(commentId)
                                .update("likeCount", com.google.firebase.firestore.FieldValue.increment(1));
                    }
                    throw task.getException();
                });
    }
    
    /**
     * Unlike một comment
     */
    public Task<Void> unlikeComment(String commentId) {
        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) {
            return Tasks.forException(new Exception("User not logged in"));
        }
        
        return firestore.collection(COLLECTION_COMMENT_LIKES)
                .document(userId + "_" + commentId)
                .delete()
                .continueWithTask(task -> {
                    if (task.isSuccessful()) {
                        // Update like count in comment
                        return firestore.collection(COLLECTION_COMMENTS)
                                .document(commentId)
                                .update("likeCount", com.google.firebase.firestore.FieldValue.increment(-1));
                    }
                    throw task.getException();
                });
    }
    
    /**
     * Kiểm tra comments nào đã được like bởi current user
     */
    private void checkLikedComments(List<Comment> comments, List<String> commentIds, String currentUserId) {
        firestore.collection(COLLECTION_COMMENT_LIKES)
                .whereEqualTo("userId", currentUserId)
                .whereIn("commentId", commentIds)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        List<String> likedCommentIds = new ArrayList<>();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            String commentId = document.getString("commentId");
                            if (commentId != null) {
                                likedCommentIds.add(commentId);
                            }
                        }
                        
                        // Mark comments as liked
                        for (Comment comment : comments) {
                            if (likedCommentIds.contains(comment.getCommentId())) {
                                comment.setLiked(true);
                            }
                        }
                    }
                });
    }
    
    /**
     * Tạo notification khi có người comment vào post
     */
    private Task<Void> createCommentNotification(String postId, String commenterUserId, com.example.friendzy.models.User commenter) {
        // Get post to check owner
        return firestore.collection("posts")
                .document(postId)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful() || task.getResult() == null || !task.getResult().exists()) {
                        return Tasks.forResult(null);
                    }
                    
                    DocumentSnapshot postDoc = task.getResult();
                    String postOwnerId = postDoc.getString("userId");
                    
                    // Don't create notification if user comments on their own post
                    if (postOwnerId == null || postOwnerId.equals(commenterUserId)) {
                        return Tasks.forResult(null);
                    }
                    
                    // Create notification
                    Map<String, Object> notificationData = new HashMap<>();
                    notificationData.put("userId", postOwnerId);
                    notificationData.put("fromUserId", commenterUserId);
                    notificationData.put("fromUserName", commenter.getDisplayName() != null ? commenter.getDisplayName() : commenter.getUsername());
                    notificationData.put("fromUserAvatarUrl", commenter.getAvatarUrl() != null ? commenter.getAvatarUrl() : "");
                    notificationData.put("type", "COMMENT");
                    notificationData.put("title", "");
                    notificationData.put("message", "");
                    notificationData.put("referenceId", postId);
                    notificationData.put("isRead", false);
                    notificationData.put("createdAt", Timestamp.now());
                    
                    return firestore.collection("notifications")
                            .add(notificationData)
                            .continueWith(t -> null);
                });
    }
    
    /**
     * Tạo notification khi có người reply comment
     */
    private Task<Void> createReplyNotification(String postId, String parentCommentId, String replierUserId, com.example.friendzy.models.User replier) {
        // Get parent comment to check owner
        return firestore.collection(COLLECTION_COMMENTS)
                .document(parentCommentId)
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful() || task.getResult() == null || !task.getResult().exists()) {
                        return Tasks.forResult(null);
                    }
                    
                    DocumentSnapshot commentDoc = task.getResult();
                    String commentOwnerId = commentDoc.getString("userId");
                    
                    // Don't create notification if user replies to their own comment
                    if (commentOwnerId == null || commentOwnerId.equals(replierUserId)) {
                        return Tasks.forResult(null);
                    }
                    
                    // Create notification
                    Map<String, Object> notificationData = new HashMap<>();
                    notificationData.put("userId", commentOwnerId);
                    notificationData.put("fromUserId", replierUserId);
                    notificationData.put("fromUserName", replier.getDisplayName() != null ? replier.getDisplayName() : replier.getUsername());
                    notificationData.put("fromUserAvatarUrl", replier.getAvatarUrl() != null ? replier.getAvatarUrl() : "");
                    notificationData.put("type", "REPLY");
                    notificationData.put("title", "");
                    notificationData.put("message", "");
                    notificationData.put("referenceId", postId);
                    notificationData.put("isRead", false);
                    notificationData.put("createdAt", Timestamp.now());
                    
                    return firestore.collection("notifications")
                            .add(notificationData)
                            .continueWith(t -> null);
                });
    }
}

