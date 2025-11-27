package com.example.friendzy.utils;

import android.util.Log;
import com.example.friendzy.models.Post;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.PostRepository;
import com.example.friendzy.repositories.UserRepository;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Utility class để tạo và insert dữ liệu mẫu vào Firestore
 */
public class SampleDataGenerator {
    private static final String TAG = "SampleDataGenerator";
    private static final FirebaseFirestore firestore = FirebaseFirestore.getInstance();
    
    // Sample users data
    private static final String[][] SAMPLE_USERS = {
        {"user1", "alice@example.com", "alice", "Alice Nguyen", "Photographer 📸 | Travel lover ✈️", "https://i.pravatar.cc/400?img=1"},
        {"user2", "bob@example.com", "bob_wilson", "Bob Wilson", "Fitness enthusiast 💪 | Coffee addict ☕", "https://i.pravatar.cc/400?img=2"},
        {"user3", "charlie@example.com", "charlie_brown", "Charlie Brown", "Food blogger 🍕 | Dog lover 🐕", "https://i.pravatar.cc/400?img=3"},
        {"user4", "diana@example.com", "diana_prince", "Diana Prince", "Fashion designer 👗 | Art lover 🎨", "https://i.pravatar.cc/400?img=4"},
        {"user5", "emma@example.com", "emma_stone", "Emma Stone", "Yoga instructor 🧘 | Nature photographer 🌿", "https://i.pravatar.cc/400?img=5"},
        {"user6", "frank@example.com", "frank_sinatra", "Frank Sinatra", "Musician 🎵 | Night owl 🌙", "https://i.pravatar.cc/400?img=6"},
        {"user7", "grace@example.com", "grace_kelly", "Grace Kelly", "Actress 🎭 | Classic movies lover 🎬", "https://i.pravatar.cc/400?img=7"},
        {"user8", "henry@example.com", "henry_ford", "Henry Ford", "Car enthusiast 🚗 | Tech geek 💻", "https://i.pravatar.cc/400?img=8"}
    };
    
    // Sample captions for posts
    private static final String[] SAMPLE_CAPTIONS = {
        "Beautiful sunset today! 🌅 #sunset #photography",
        "Morning coffee ☕ Perfect start to the day!",
        "Just finished my workout! 💪 #fitness #motivation",
        "Weekend vibes 🎉 Who else loves Saturdays?",
        "New recipe experiment! 🍳 Hope it turns out well 😋",
        "Exploring new places 🌍 Travel is the only thing you buy that makes you richer",
        "Throwback to last summer ☀️ #tbt #summer",
        "Rainy day but cozy vibes ☔ Books and coffee, perfect combo 📚",
        "Dog park adventures! 🐕 My best friend ❤️",
        "Fashion inspiration 💃 Always be yourself, unless you can be a unicorn 🦄",
        "Yoga session complete 🧘 Peace and mindfulness ✨",
        "Concert night! 🎵 Music feeds the soul 🎸",
        "Cooking Sunday dinner 🍝 Italian vibes 🇮🇹",
        "Beach day! 🏖️ Sand, sun, and good times",
        "Art gallery visit 🎨 Inspiration everywhere",
        "Game night with friends 🎲 Best way to spend Friday!",
        "Mountain hike 🏔️ The best view comes after the hardest climb",
        "Brunch goals 🥐 Avocado toast forever 🥑",
        "Book club meeting 📖 Great discussions today!",
        "City lights at night 🌃 Urban exploration"
    };
    
    /**
     * Tạo tất cả dữ liệu mẫu (users, posts, likes, follows)
     */
    public static Task<Void> generateAllSampleData() {
        Log.d(TAG, "Starting to generate sample data...");
        
        return createSampleUsers()
                .continueWithTask(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Sample users created successfully");
                        return createSamplePosts();
                    }
                    Log.e(TAG, "Failed to create sample users", task.getException());
                    return Tasks.forException(task.getException());
                })
                .continueWithTask(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Sample posts created successfully");
                        return createSampleLikes();
                    }
                    Log.e(TAG, "Failed to create sample posts", task.getException());
                    return Tasks.forException(task.getException());
                })
                .continueWithTask(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Sample likes created successfully");
                        return createSampleFollows();
                    }
                    Log.e(TAG, "Failed to create sample likes", task.getException());
                    return Tasks.forException(task.getException());
                })
                .continueWithTask(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "All sample data generated successfully!");
                        return Tasks.forResult(null);
                    }
                    Log.e(TAG, "Failed to create sample follows", task.getException());
                    return Tasks.forException(task.getException());
                });
    }
    
    /**
     * Tạo sample users
     */
    private static Task<Void> createSampleUsers() {
        List<Task<Void>> tasks = new ArrayList<>();
        UserRepository userRepository = new UserRepository();
        
        for (String[] userData : SAMPLE_USERS) {
            String userId = userData[0];
            String email = userData[1];
            String username = userData[2];
            String displayName = userData[3];
            String bio = userData[4];
            String avatarUrl = userData[5];
            
            User user = new User(userId, email, username, displayName);
            user.setBio(bio);
            user.setAvatarUrl(avatarUrl);
            user.setCreatedAt(Timestamp.now());
            user.setUpdatedAt(Timestamp.now());
            
            tasks.add(userRepository.createUser(user));
        }
        
        return Tasks.whenAll(tasks);
    }
    
    /**
     * Tạo sample posts
     */
    private static Task<Void> createSamplePosts() {
        List<Task<String>> tasks = new ArrayList<>();
        PostRepository postRepository = new PostRepository();
        
        // Tạo 3-4 posts cho mỗi user
        for (int i = 0; i < SAMPLE_USERS.length; i++) {
            String[] userData = SAMPLE_USERS[i];
            String userId = userData[0];
            String username = userData[2];
            String avatarUrl = userData[5];
            
            int postsPerUser = 3 + (i % 2); // 3 hoặc 4 posts mỗi user
            
            for (int j = 0; j < postsPerUser; j++) {
                int captionIndex = (i * 4 + j) % SAMPLE_CAPTIONS.length;
                String caption = SAMPLE_CAPTIONS[captionIndex];
                
                // Extract hashtags from caption
                List<String> hashtags = extractHashtags(caption);
                
                Post post = new Post();
                post.setUserId(userId);
                post.setUsername(username);
                post.setUserAvatarUrl(avatarUrl);
                post.setCaption(caption);
                
                // Random image URL (using Picsum for variety)
                int imageId = (i * 10 + j) % 100; // Variety of images
                List<String> imageUrls = new ArrayList<>();
                imageUrls.add("https://picsum.photos/seed/" + imageId + "/800/800");
                post.setImageUrls(imageUrls);
                
                post.setHashtags(hashtags);
                post.setLikeCount(0);
                post.setCommentCount(0);
                post.setShareCount(0);
                
                // Vary creation time to make feed more realistic
                long hoursAgo = (i * 4 + j) * 2; // 2 hours between each post
                Timestamp createdAt = new Timestamp(
                    new java.util.Date(System.currentTimeMillis() - (hoursAgo * 60 * 60 * 1000))
                );
                post.setCreatedAt(createdAt);
                post.setUpdatedAt(createdAt);
                post.setEdited(false);
                
                tasks.add(postRepository.createPost(post));
            }
        }
        
        return Tasks.whenAll(tasks).continueWith(task -> null);
    }
    
    /**
     * Tạo sample likes (một số users like một số posts)
     */
    private static Task<Void> createSampleLikes() {
        // Get all posts first
        return firestore.collection("posts")
                .get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        return Tasks.forException(task.getException());
                    }
                    
                    List<Task<Void>> likeTasks = new ArrayList<>();
                    
                    // For each post, randomly like it by some users
                    for (var doc : task.getResult().getDocuments()) {
                        String postId = doc.getId();
                        String postUserId = doc.getString("userId");
                        
                        // Randomly select 2-5 users to like this post (excluding post owner)
                        int numLikes = 2 + (int)(Math.random() * 4);
                        int likesAdded = 0;
                        
                        for (int i = 0; i < SAMPLE_USERS.length && likesAdded < numLikes; i++) {
                            String userId = SAMPLE_USERS[i][0];
                            
                            // Skip post owner
                            if (userId.equals(postUserId)) {
                                continue;
                            }
                            
                            // Randomly decide if this user likes the post (70% chance)
                            if (Math.random() < 0.7) {
                                Map<String, Object> likeData = new HashMap<>();
                                likeData.put("userId", userId);
                                likeData.put("postId", postId);
                                likeData.put("createdAt", Timestamp.now());
                                
                                likeTasks.add(
                                    firestore.collection("likes")
                                            .document(userId + "_" + postId)
                                            .set(likeData)
                                            .continueWithTask(likeTask -> {
                                                if (likeTask.isSuccessful()) {
                                                    // Update like count
                                                    return firestore.collection("posts")
                                                            .document(postId)
                                                            .update("likeCount", 
                                                                com.google.firebase.firestore.FieldValue.increment(1));
                                                }
                                                return Tasks.forException(likeTask.getException());
                                            })
                                );
                                likesAdded++;
                            }
                        }
                    }
                    
                    return Tasks.whenAll(likeTasks);
                });
    }
    
    /**
     * Tạo sample follows (một số users follow nhau)
     */
    private static Task<Void> createSampleFollows() {
        List<Task<Void>> tasks = new ArrayList<>();
        
        // Create some follow relationships
        // Each user follows 2-4 other users
        for (int i = 0; i < SAMPLE_USERS.length; i++) {
            String followerId = SAMPLE_USERS[i][0];
            int numFollowing = 2 + (int)(Math.random() * 3);
            int followingAdded = 0;
            
            for (int j = 0; j < SAMPLE_USERS.length && followingAdded < numFollowing; j++) {
                if (i == j) continue; // Can't follow yourself
                
                String followingId = SAMPLE_USERS[j][0];
                
                // Randomly decide if follower follows following (60% chance)
                if (Math.random() < 0.6) {
                    Map<String, Object> followData = new HashMap<>();
                    followData.put("followerId", followerId);
                    followData.put("followingId", followingId);
                    followData.put("createdAt", Timestamp.now());
                    
                    String followDocId = followerId + "_" + followingId;
                    tasks.add(firestore.collection("follows")
                            .document(followDocId)
                            .set(followData));
                    followingAdded++;
                }
            }
        }
        
        return Tasks.whenAll(tasks).continueWithTask(task -> {
            if (task.isSuccessful()) {
                // Update follower/following counts for all users
                return updateUserCounts();
            }
            return Tasks.forException(task.getException());
        });
    }
    
    /**
     * Update follower/following/post counts for all users
     */
    private static Task<Void> updateUserCounts() {
        List<Task<Void>> tasks = new ArrayList<>();
        UserRepository userRepository = new UserRepository();
        
        for (String[] userData : SAMPLE_USERS) {
            String userId = userData[0];
            tasks.add(userRepository.updateUserCounts(userId));
        }
        
        return Tasks.whenAll(tasks);
    }
    
    /**
     * Extract hashtags from caption text
     */
    private static List<String> extractHashtags(String caption) {
        List<String> hashtags = new ArrayList<>();
        if (caption == null || caption.isEmpty()) {
            return hashtags;
        }
        
        String[] words = caption.split("\\s+");
        for (String word : words) {
            if (word.startsWith("#") && word.length() > 1) {
                hashtags.add(word.substring(1)); // Remove # symbol
            }
        }
        return hashtags;
    }
    
    /**
     * Xóa tất cả dữ liệu mẫu (useful for testing)
     */
    public static Task<Void> clearAllSampleData() {
        Log.d(TAG, "Clearing all sample data...");
        
        List<Task<Void>> tasks = new ArrayList<>();
        
        // Delete all sample users
        for (String[] userData : SAMPLE_USERS) {
            String userId = userData[0];
            tasks.add(firestore.collection("users").document(userId).delete());
        }
        
        // Delete all posts, likes, follows will cascade or be handled separately
        return Tasks.whenAll(tasks)
                .continueWithTask(task -> {
                    // Also delete posts (or keep them if you want)
                    return firestore.collection("posts")
                            .get()
                            .continueWithTask(deleteTask -> {
                                if (!deleteTask.isSuccessful()) {
                                    return Tasks.forException(deleteTask.getException());
                                }
                                
                                List<Task<Void>> deleteTasks = new ArrayList<>();
                                for (var doc : deleteTask.getResult().getDocuments()) {
                                    deleteTasks.add(doc.getReference().delete());
                                }
                                return Tasks.whenAll(deleteTasks);
                            });
                });
    }
}

