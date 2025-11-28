# Friendzy - Database Architecture

## Firestore Collections

### 1. `users` Collection
Lưu trữ thông tin người dùng.

**Document ID**: `userId` (Firebase Auth UID)

**Fields**:
```json
{
  "userId": "string",
  "email": "string",
  "username": "string",
  "displayName": "string",
  "bio": "string",
  "avatarUrl": "string",
  "followerCount": "number",
  "followingCount": "number",
  "postCount": "number",
  "isPrivate": "boolean",
  "isVerified": "boolean",
  "createdAt": "timestamp",
  "updatedAt": "timestamp",
  "lastSeen": "timestamp",
  "isOnline": "boolean"
}
```

**Indexes**:
- `username` (unique)
- `createdAt` (descending)
- `followerCount` (descending)

---

### 2. `posts` Collection
Lưu trữ bài viết của người dùng.

**Document ID**: Auto-generated

**Fields**:
```json
{
  "postId": "string",
  "userId": "string",
  "username": "string",
  "userAvatarUrl": "string",
  "caption": "string",
  "imageUrls": ["string"],
  "videoUrl": "string",
  "hashtags": ["string"],
  "mentions": ["string"], // userIds
  "likeCount": "number",
  "commentCount": "number",
  "shareCount": "number",
  "createdAt": "timestamp",
  "updatedAt": "timestamp",
  "isEdited": "boolean"
}
```

**Indexes**:
- `userId` + `createdAt` (descending)
- `createdAt` (descending)
- `likeCount` (descending)
- `hashtags` (array-contains)

**Subcollections**:
- `comments` - Bình luận của bài viết
- `likes` - Danh sách người đã like

---

### 3. `comments` Collection
Lưu trữ bình luận. Có thể là subcollection của `posts` hoặc collection riêng.

**Document ID**: Auto-generated

**Fields**:
```json
{
  "commentId": "string",
  "postId": "string",
  "userId": "string",
  "username": "string",
  "userAvatarUrl": "string",
  "text": "string",
  "parentCommentId": "string", // null nếu là comment gốc
  "likeCount": "number",
  "createdAt": "timestamp",
  "updatedAt": "timestamp"
}
```

**Indexes**:
- `postId` + `createdAt` (ascending)
- `parentCommentId` + `createdAt` (ascending)

---

### 4. `likes` Collection
Lưu trữ lượt thích. Có thể là subcollection của `posts` hoặc collection riêng.

**Document ID**: `userId` (người đã like)

**Fields**:
```json
{
  "userId": "string",
  "postId": "string",
  "createdAt": "timestamp"
}
```

**Indexes**:
- `postId` + `createdAt` (descending)
- `userId` + `createdAt` (descending)

---

### 5. `follows` Collection
Lưu trữ quan hệ follow giữa các user.

**Document ID**: `{followerId}_{followingId}`

**Fields**:
```json
{
  "followerId": "string",
  "followingId": "string",
  "createdAt": "timestamp"
}
```

**Indexes**:
- `followerId` + `createdAt` (descending)
- `followingId` + `createdAt` (descending)

---

### 6. `stories` Collection
Lưu trữ Stories/Reels.

**Document ID**: Auto-generated

**Fields**:
```json
{
  "storyId": "string",
  "userId": "string",
  "username": "string",
  "userAvatarUrl": "string",
  "imageUrl": "string",
  "videoUrl": "string",
  "type": "string", // "image" hoặc "video"
  "viewCount": "number",
  "viewers": ["string"], // userIds đã xem
  "createdAt": "timestamp",
  "expiresAt": "timestamp" // createdAt + 24h
}
```

**Indexes**:
- `userId` + `createdAt` (descending)
- `expiresAt` (ascending) - để cleanup stories hết hạn

---

### 7. `messages` Collection
Lưu trữ tin nhắn giữa các user.

**Document ID**: Auto-generated

**Fields**:
```json
{
  "messageId": "string",
  "chatId": "string", // {userId1}_{userId2} (sorted)
  "senderId": "string",
  "receiverId": "string",
  "text": "string",
  "imageUrl": "string",
  "videoUrl": "string",
  "type": "string", // "text", "image", "video"
  "isRead": "boolean",
  "readAt": "timestamp",
  "createdAt": "timestamp"
}
```

**Indexes**:
- `chatId` + `createdAt` (ascending)
- `senderId` + `createdAt` (descending)
- `receiverId` + `isRead` + `createdAt` (descending)

**Subcollections**:
- `chats` - Thông tin conversation

---

### 8. `chats` Collection
Lưu trữ thông tin conversation.

**Document ID**: `{userId1}_{userId2}` (sorted)

**Fields**:
```json
{
  "chatId": "string",
  "participants": ["string"], // userIds
  "lastMessage": "string",
  "lastMessageTime": "timestamp",
  "lastMessageSenderId": "string",
  "unreadCount": {
    "userId1": "number",
    "userId2": "number"
  },
  "createdAt": "timestamp",
  "updatedAt": "timestamp"
}
```

**Indexes**:
- `participants` (array-contains-any)
- `lastMessageTime` (descending)

---

### 9. `notifications` Collection
Lưu trữ thông báo cho user.

**Document ID**: Auto-generated

**Fields**:
```json
{
  "notificationId": "string",
  "userId": "string", // người nhận notification
  "type": "string", // "like", "comment", "follow", "mention", "message"
  "fromUserId": "string",
  "fromUsername": "string",
  "fromUserAvatarUrl": "string",
  "postId": "string", // optional
  "commentId": "string", // optional
  "messageId": "string", // optional
  "isRead": "boolean",
  "readAt": "timestamp",
  "createdAt": "timestamp"
}
```

**Indexes**:
- `userId` + `isRead` + `createdAt` (descending)
- `userId` + `createdAt` (descending)

---

### 10. `hashtags` Collection
Lưu trữ thông tin hashtag trending.

**Document ID**: Hashtag name (lowercase, không có #)

**Fields**:
```json
{
  "hashtag": "string",
  "postCount": "number",
  "trendingScore": "number", // tính toán dựa trên tương tác gần đây
  "lastUpdated": "timestamp"
}
```

**Indexes**:
- `trendingScore` (descending)
- `postCount` (descending)

---

## Firebase Storage Structure

### Posts
```
posts/
  {postId}/
    images/
      image_0.jpg
      image_1.jpg
      ...
    videos/
      video.mp4
```

### Users
```
users/
  {userId}/
    avatar/
      avatar.jpg
```

### Stories
```
stories/
  {userId}/
    {storyId}/
      image.jpg
      hoặc
      video.mp4
```

### Messages
```
messages/
  {chatId}/
    {messageId}/
      image.jpg
      hoặc
      video.mp4
```

---

## Security Rules (Firestore)

### Users
```javascript
match /users/{userId} {
  allow read: if request.auth != null;
  allow write: if request.auth != null && request.auth.uid == userId;
}
```

### Posts
```javascript
match /posts/{postId} {
  allow read: if request.auth != null;
  allow create: if request.auth != null && request.resource.data.userId == request.auth.uid;
  allow update, delete: if request.auth != null && 
    (resource.data.userId == request.auth.uid || 
     get(/databases/$(database)/documents/users/$(request.auth.uid)).data.isAdmin == true);
}
```

### Comments
```javascript
match /comments/{commentId} {
  allow read: if request.auth != null;
  allow create: if request.auth != null && request.resource.data.userId == request.auth.uid;
  allow update, delete: if request.auth != null && resource.data.userId == request.auth.uid;
}
```

### Likes
```javascript
match /likes/{likeId} {
  allow read: if request.auth != null;
  allow create: if request.auth != null && request.resource.data.userId == request.auth.uid;
  allow delete: if request.auth != null && resource.data.userId == request.auth.uid;
}
```

### Follows
```javascript
match /follows/{followId} {
  allow read: if request.auth != null;
  allow create: if request.auth != null && 
    request.resource.data.followerId == request.auth.uid;
  allow delete: if request.auth != null && 
    resource.data.followerId == request.auth.uid;
}
```

### Messages
```javascript
match /messages/{messageId} {
  allow read: if request.auth != null && 
    (resource.data.senderId == request.auth.uid || 
     resource.data.receiverId == request.auth.uid);
  allow create: if request.auth != null && 
    request.resource.data.senderId == request.auth.uid;
  allow update: if request.auth != null && 
    resource.data.receiverId == request.auth.uid;
}
```

---

## Security Rules (Storage)

### Posts
```javascript
match /posts/{postId}/{allPaths=**} {
  allow read: if request.auth != null;
  allow write: if request.auth != null && (
    // Check metadata first (faster) - userId is set in upload metadata
    request.resource.metadata.userId == request.auth.uid ||
    // Fallback to Firestore document check (for existing posts)
    firestore.get(/databases/(default)/documents/posts/$(postId)).data.userId == request.auth.uid
  );
}
```

### Users
```javascript
match /users/{userId}/{allPaths=**} {
  allow read: if request.auth != null;
  allow write: if request.auth != null && request.auth.uid == userId;
}
```

### Stories
```javascript
match /stories/{userId}/{allPaths=**} {
  allow read: if request.auth != null;
  allow write: if request.auth != null && request.auth.uid == userId;
}
```

### Messages
```javascript
match /messages/{chatId}/{allPaths=**} {
  allow read: if request.auth != null;
  allow write: if request.auth != null;
}
```

---

## Notes

1. **Offline Persistence**: Firestore đã được cấu hình với offline persistence trong `FriendzyApplication.java`

2. **Pagination**: Sử dụng `startAfter()` và `limit()` cho tất cả queries

3. **Real-time Updates**: Sử dụng `addSnapshotListener()` cho real-time updates

4. **Indexes**: Cần tạo composite indexes trong Firebase Console cho các queries phức tạp

5. **Cleanup**: Cần có scheduled function để cleanup stories hết hạn (> 24h)

6. **Rate Limiting**: Implement rate limiting ở application level để tránh spam

