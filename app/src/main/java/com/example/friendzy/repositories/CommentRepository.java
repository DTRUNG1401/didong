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
     * Lấy danh sách comments của một post
     */
    public Task<List<Comment>> getPostComments(String postId, int limit) {
        return firestore.collection(COLLECTION_COMMENTS)
                .whereEqualTo("postId", postId)
                .whereEqualTo("parentCommentId", "") // Only top-level comments
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(limit)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        List<Comment> comments = new ArrayList<>();
                        List<String> commentIds = new ArrayList<>();
                        
                        if (snapshot != null) {
                            for (QueryDocumentSnapshot document : snapshot) {
                                Comment comment = Comment.fromDocument(document);
                                comments.add(comment);
                                commentIds.add(comment.getCommentId());
                            }
                            
                            // Check which comments are liked by current user
                            String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
                            if (!commentIds.isEmpty() && currentUserId != null) {
                                checkLikedComments(comments, commentIds, currentUserId);
                            }
                        }
                        
                        return comments;
                    } else {
                        Log.e(TAG, "Error getting post comments", task.getException());
                        throw task.getException();
                    }
                });
    }
    
    /**
     * Lấy danh sách replies của một comment
     */
    public Task<List<Comment>> getCommentReplies(String parentCommentId, int limit) {
        return firestore.collection(COLLECTION_COMMENTS)
                .whereEqualTo("parentCommentId", parentCommentId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(limit)
                .get()
                .continueWith(task -> {
                    if (task.isSuccessful()) {
                        QuerySnapshot snapshot = task.getResult();
                        List<Comment> replies = new ArrayList<>();
                        List<String> commentIds = new ArrayList<>();
                        
                        if (snapshot != null) {
                            for (QueryDocumentSnapshot document : snapshot) {
                                Comment comment = Comment.fromDocument(document);
                                replies.add(comment);
                                commentIds.add(comment.getCommentId());
                            }
                            
                            // Check which comments are liked by current user
                            String currentUserId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
                            if (!commentIds.isEmpty() && currentUserId != null) {
                                checkLikedComments(replies, commentIds, currentUserId);
                            }
                        }
                        
                        return replies;
                    } else {
                        Log.e(TAG, "Error getting comment replies", task.getException());
                        throw task.getException();
                    }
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
                    
                    // Create comment
                    Comment comment = new Comment();
                    comment.setPostId(postId);
                    comment.setUserId(userId);
                    comment.setUsername(user.getUsername());
                    comment.setUserAvatarUrl(user.getAvatarUrl());
                    comment.setText(text);
                    comment.setParentCommentId(parentCommentId != null ? parentCommentId : "");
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
                                return firestore.collection("posts")
                                        .document(postId)
                                        .update("commentCount", com.google.firebase.firestore.FieldValue.increment(1))
                                        .continueWith(updateTask -> {
                                            if (!updateTask.isSuccessful()) {
                                                Log.e(TAG, "Error updating comment count", updateTask.getException());
                                            }
                                            return commentId;
                                        });
                            });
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
}

