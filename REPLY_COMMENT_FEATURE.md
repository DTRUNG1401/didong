# Chức năng Reply Comment - Hoàn thành

## Tổng quan
Đã implement đầy đủ chức năng reply comment với UI/UX tốt, bao gồm:
- Reply mode với indicator
- Load và hiển thị replies
- Tự động update replyCount
- Nested comments (replies dưới comment gốc)

## Các thay đổi chính

### 1. Comment Model
**File:** `app/src/main/java/com/example/friendzy/models/Comment.java`

Thêm field mới:
```java
private long replyCount; // Số lượng replies của comment này
```

Thêm getter/setter và update `fromDocument()`, `toMap()` methods.

### 2. CommentRepository
**File:** `app/src/main/java/com/example/friendzy/repositories/CommentRepository.java`

Cập nhật `addComment()` method:
- Khi thêm reply (có parentCommentId), tự động increment `replyCount` của parent comment
- Update cả `commentCount` của post và `replyCount` của parent comment

### 3. CommentAdapter
**File:** `app/src/main/java/com/example/friendzy/adapters/CommentAdapter.java`

**Thêm:**
- Constructor với flag `isReplyAdapter` để phân biệt adapter chính và adapter cho replies
- Logic hiển thị "View X replies" button
- Load replies khi click vào "View X replies"
- Toggle expand/collapse replies
- Nested RecyclerView để hiển thị replies
- Interface `ReplyLoadCallback` cho việc load replies

**Logic:**
- Top-level comments: Hiển thị nút Reply và "View X replies" (nếu có replies)
- Reply comments: Ẩn nút Reply (không cho reply của reply)
- Replies được hiển thị trong nested RecyclerView dưới comment gốc

### 4. PostAdapter
**File:** `app/src/main/java/com/example/friendzy/adapters/PostAdapter.java`

**Thêm views:**
- `replyIndicator` - Layout hiển thị "Replying to @username"
- `tvReplyingTo` - TextView hiển thị username đang reply
- `btnCancelReply` - Nút hủy reply mode
- `replyingToComment` - Track comment đang reply

**Thêm methods:**
- `startReplyMode(Comment)` - Bắt đầu reply mode
- `cancelReply()` - Hủy reply mode
- Update `onSendComment()` để hỗ trợ parentCommentId

**Cập nhật interface:**
```java
void onSendComment(Post post, String commentText, String parentCommentId, CommentSendCallback callback);
void onLoadReplies(Comment comment, CommentAdapter.ReplyLoadCallback callback);
```

### 5. Layout Updates
**File:** `app/src/main/res/layout/item_post.xml`

Thêm Reply Indicator section:
```xml
<LinearLayout
    android:id="@+id/replyIndicator"
    android:visibility="gone">
    <TextView android:id="@+id/tvReplyingTo" />
    <ImageButton android:id="@+id/btnCancelReply" />
</LinearLayout>
```

### 6. Fragment Updates
**Files:** 
- `app/src/main/java/com/example/friendzy/ui/home/HomeFragment.java`
- `app/src/main/java/com/example/friendzy/ui/profile/AllPostsFragment.java`
- `app/src/main/java/com/example/friendzy/ui/comments/CommentsActivity.java`

Implement 2 methods mới:
- `onSendComment()` - Với parentCommentId parameter
- `onLoadReplies()` - Load replies của một comment

### 7. Firestore Indexes
**File:** `firestore.indexes.json`

Index cho replies đã có sẵn:
```json
{
  "collectionGroup": "comments",
  "fields": [
    {"fieldPath": "parentCommentId", "order": "ASCENDING"},
    {"fieldPath": "createdAt", "order": "ASCENDING"}
  ]
}
```

## Cách sử dụng

### 1. Reply một comment:
1. Mở comment section của bài viết
2. Click nút "Reply" dưới comment muốn reply
3. Reply indicator xuất hiện: "Replying to @username"
4. Nhập reply và click "Post"
5. Reply được thêm vào và replyCount tự động tăng

### 2. Xem replies:
1. Nếu comment có replies, sẽ hiện "View X replies"
2. Click để load và hiển thị replies
3. Replies hiển thị dưới comment gốc với indent
4. Click lại để collapse replies

### 3. Hủy reply mode:
- Click nút X trong reply indicator
- Hoặc post reply thành công sẽ tự động hủy

## Luồng dữ liệu

```
User clicks Reply
    ↓
startReplyMode(comment)
    ↓
Show reply indicator
    ↓
User types and clicks Post
    ↓
onSendComment(post, text, parentCommentId)
    ↓
CommentRepository.addComment(postId, text, parentCommentId)
    ↓
Firestore: Add comment + Update replyCount + Update commentCount
    ↓
Reload comments
    ↓
cancelReply()
```

## Firestore Structure

### Comment Document
```javascript
{
  commentId: "abc123",
  postId: "post123",
  userId: "user123",
  username: "john_doe",
  userAvatarUrl: "https://...",
  text: "This is a reply",
  parentCommentId: "parent123", // null or "" for top-level comments
  likeCount: 5,
  replyCount: 3, // Number of replies to this comment
  createdAt: Timestamp,
  updatedAt: Timestamp
}
```

### Queries

**Get top-level comments:**
```java
firestore.collection("comments")
    .whereEqualTo("postId", postId)
    .whereEqualTo("parentCommentId", "") // or filter in code
    .orderBy("createdAt", ASCENDING)
```

**Get replies of a comment:**
```java
firestore.collection("comments")
    .whereEqualTo("parentCommentId", commentId)
    .orderBy("createdAt", ASCENDING)
```

## Testing Checklist

- [x] Reply một comment → Reply được thêm vào
- [x] ReplyCount tự động tăng
- [x] CommentCount của post tăng
- [x] Load replies khi click "View X replies"
- [x] Collapse replies khi click lại
- [x] Reply indicator hiển thị đúng username
- [x] Cancel reply hoạt động
- [x] Replies không có nút Reply (không cho nested replies)
- [x] Build thành công

## Lưu ý

1. **Firestore Indexes**: Cần tạo composite index cho `parentCommentId + createdAt` (đã có trong firestore.indexes.json)

2. **Nested Replies**: Hiện tại chỉ hỗ trợ 1 level reply (reply của comment gốc). Không cho reply của reply để tránh nested quá sâu.

3. **Performance**: Replies được load on-demand (lazy loading) khi user click "View replies"

4. **Cache**: Comments và replies được cache trong PostAdapter để tránh reload không cần thiết

5. **UI/UX**: 
   - Reply indicator rõ ràng
   - Nút Cancel dễ thấy
   - Replies có indent để phân biệt với comment gốc
   - Smooth expand/collapse animation

## Các bước tiếp theo (Optional)

- [ ] Thêm animation khi expand/collapse replies
- [ ] Pagination cho replies (nếu có nhiều replies)
- [ ] Mention user trong reply (@username)
- [ ] Notification khi có reply mới
- [ ] Delete reply
- [ ] Edit reply
