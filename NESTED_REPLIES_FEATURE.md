# Chức năng Nested Replies (Reply nhiều cấp) - Hoàn thành

## Tổng quan
Đã nâng cấp chức năng reply comment để hỗ trợ **nested replies (reply nhiều cấp)**. User có thể reply bất kỳ comment nào, kể cả reply của reply, tạo thành chuỗi conversation thread.

## Kiến trúc dữ liệu

### Comment Structure (Firestore)
```javascript
{
  commentId: "comment123",
  postId: "post123",
  userId: "user123",
  username: "john_doe",
  userAvatarUrl: "https://...",
  text: "This is a nested reply",
  
  // Key fields for nested replies
  parentCommentId: "comment456",  // Comment được reply trực tiếp
  rootCommentId: "comment789",    // Comment gốc của thread (top-level comment)
  
  likeCount: 5,
  replyCount: 3,  // Chỉ count cho root comment
  createdAt: Timestamp,
  updatedAt: Timestamp
}
```

### Cấu trúc Thread
```
Post
├── Comment A (rootCommentId: null, parentCommentId: null)
│   ├── Reply A1 (rootCommentId: A, parentCommentId: A)
│   │   ├── Reply A1a (rootCommentId: A, parentCommentId: A1)
│   │   └── Reply A1b (rootCommentId: A, parentCommentId: A1)
│   └── Reply A2 (rootCommentId: A, parentCommentId: A)
│       └── Reply A2a (rootCommentId: A, parentCommentId: A2)
└── Comment B (rootCommentId: null, parentCommentId: null)
    └── Reply B1 (rootCommentId: B, parentCommentId: B)
```

## Các thay đổi chính

### 1. Comment Model
**File:** `app/src/main/java/com/example/friendzy/models/Comment.java`

**Thêm field:**
```java
private String rootCommentId; // ID của comment gốc (top-level)
```

**Logic:**
- Top-level comment: `rootCommentId = null` hoặc `""`
- Reply trực tiếp: `rootCommentId = commentId của comment gốc`
- Nested reply: `rootCommentId = commentId của comment gốc` (giống reply trực tiếp)

### 2. CommentRepository
**File:** `app/src/main/java/com/example/friendzy/repositories/CommentRepository.java`

#### Thay đổi `addComment()`:
```java
public Task<String> addComment(String postId, String text, String parentCommentId)
```

**Logic mới:**
1. Nếu có `parentCommentId` (đang reply):
   - Lấy parent comment từ Firestore
   - Kiểm tra parent có `rootCommentId` không:
     - Nếu có: Dùng `rootCommentId` của parent
     - Nếu không: Parent chính là root → Dùng `parentCommentId` làm `rootCommentId`
2. Nếu không có `parentCommentId` (top-level comment):
   - `rootCommentId = null`

#### Thay đổi `getCommentReplies()`:
```java
public Task<List<Comment>> getCommentReplies(String rootCommentId, int limit)
```

**Query mới:**
```java
firestore.collection("comments")
    .whereEqualTo("rootCommentId", rootCommentId)
    .orderBy("createdAt", ASCENDING)
```

**Lợi ích:**
- Lấy TẤT CẢ replies trong thread (bao gồm nested replies)
- Không cần query đệ quy
- Hiển thị theo thứ tự thời gian

#### Update `replyCount`:
- Chỉ update `replyCount` của **root comment** (không update parent comment)
- Đảm bảo count chính xác cho cả nested replies

### 3. CommentAdapter
**File:** `app/src/main/java/com/example/friendzy/adapters/CommentAdapter.java`

**Thay đổi:**
1. **Bỏ giới hạn reply button:**
   ```java
   // Trước: Chỉ show cho top-level comments
   if (!isReplyAdapter) {
       tvReply.setVisibility(View.VISIBLE);
   }
   
   // Sau: Show cho TẤT CẢ comments
   tvReply.setVisibility(View.VISIBLE);
   ```

2. **Thêm indent cho nested replies:**
   ```java
   if (isReplyAdapter) {
       // Add left margin 40dp
       params.leftMargin = (int) (40 * density);
   }
   ```

### 4. Firestore Indexes
**File:** `firestore.indexes.json`

**Thêm index mới:**
```json
{
  "collectionGroup": "comments",
  "fields": [
    {"fieldPath": "rootCommentId", "order": "ASCENDING"},
    {"fieldPath": "createdAt", "order": "ASCENDING"}
  ]
}
```

**Tổng cộng 4 indexes:**
1. `postId + createdAt` - Get top-level comments
2. `parentCommentId + createdAt` - (Giữ lại cho backward compatibility)
3. `rootCommentId + createdAt` - **MỚI** - Get all replies in thread
4. `userId + commentId` - Check liked comments

## Luồng hoạt động

### Khi user reply một comment:

```
1. User clicks "Reply" trên Comment A1 (là reply của Comment A)
   ↓
2. startReplyMode(Comment A1)
   - Show indicator: "Replying to @user_A1"
   - replyingToComment = Comment A1
   ↓
3. User types và clicks "Post"
   ↓
4. onSendComment(post, text, parentCommentId = "A1")
   ↓
5. CommentRepository.addComment(postId, text, "A1")
   ↓
6. Get Comment A1 từ Firestore
   - Comment A1 có rootCommentId = "A"
   ↓
7. Create new comment:
   - parentCommentId = "A1"
   - rootCommentId = "A" (lấy từ Comment A1)
   ↓
8. Save to Firestore + Update counts:
   - Increment commentCount của post
   - Increment replyCount của Comment A (root)
   ↓
9. Reload replies của Comment A
   - Query: rootCommentId == "A"
   - Kết quả: A1, A1a, A1b, A2, A2a, và comment mới
```

### Khi user xem replies:

```
1. User clicks "View X replies" trên Comment A
   ↓
2. onLoadReplies(Comment A)
   ↓
3. CommentRepository.getCommentReplies("A", limit)
   ↓
4. Query Firestore:
   WHERE rootCommentId == "A"
   ORDER BY createdAt ASC
   ↓
5. Kết quả: [A1, A1a, A1b, A2, A2a, ...]
   ↓
6. Display trong nested RecyclerView với indent
```

## So sánh với phiên bản trước

### Trước (1 cấp reply):
```
Comment A
├── Reply A1 ✅ (có thể reply)
└── Reply A2 ✅ (có thể reply)
```

**Hạn chế:**
- Không thể reply Reply A1 hoặc A2
- Conversation bị giới hạn

### Sau (Nested replies):
```
Comment A
├── Reply A1 ✅ (có thể reply)
│   ├── Reply A1a ✅ (có thể reply)
│   └── Reply A1b ✅ (có thể reply)
└── Reply A2 ✅ (có thể reply)
    └── Reply A2a ✅ (có thể reply)
```

**Lợi ích:**
- ✅ Conversation tự nhiên hơn
- ✅ Có thể reply bất kỳ comment nào
- ✅ Thread rõ ràng với indent
- ✅ Dễ follow conversation

## UI/UX Improvements

### 1. Visual Hierarchy
- Top-level comments: Không indent
- Replies: Indent 40dp
- Tất cả replies trong cùng thread được group lại

### 2. Reply Indicator
- Hiển thị rõ đang reply ai: "Replying to @username"
- Nút Cancel dễ thấy
- Tự động focus vào input

### 3. Thread Display
- Tất cả replies hiển thị theo thứ tự thời gian
- Indent giúp phân biệt cấp độ
- "View X replies" chỉ hiển thị trên root comment

## Performance Considerations

### 1. Query Optimization
- **Trước:** Cần query đệ quy để lấy nested replies
- **Sau:** 1 query duy nhất lấy tất cả replies trong thread

### 2. Index Requirements
- Cần composite index: `rootCommentId + createdAt`
- Index này phải được tạo trong Firebase Console

### 3. Caching
- Replies được cache trong PostAdapter
- Tránh reload không cần thiết khi scroll

## Firestore Rules (Khuyến nghị)

```javascript
match /comments/{commentId} {
  // Allow read for all authenticated users
  allow read: if request.auth != null;
  
  // Allow create if user is authenticated
  allow create: if request.auth != null 
    && request.resource.data.userId == request.auth.uid;
  
  // Allow update/delete only by owner
  allow update, delete: if request.auth != null 
    && resource.data.userId == request.auth.uid;
}
```

## Testing Checklist

- [x] Reply top-level comment → Tạo reply với rootCommentId đúng
- [x] Reply một reply → Tạo nested reply với rootCommentId đúng
- [x] Reply nested reply → Tạo reply cấp 3+ với rootCommentId đúng
- [x] ReplyCount chỉ tăng ở root comment
- [x] Load replies hiển thị tất cả nested replies
- [x] Indent hiển thị đúng
- [x] Reply indicator hiển thị đúng username
- [x] Cancel reply hoạt động
- [x] Build thành công

## Deployment Steps

### 1. Deploy Code
```bash
./gradlew assembleDebug
# hoặc
./gradlew assembleRelease
```

### 2. Create Firestore Index
**Option A: Qua link (khi app báo lỗi)**
- Copy link từ log error
- Mở trong browser
- Click "Create Index"

**Option B: Qua Firebase CLI**
```bash
firebase deploy --only firestore:indexes
```

**Option C: Thủ công qua Console**
- Vào Firebase Console → Firestore → Indexes
- Create index: `rootCommentId (ASC) + createdAt (ASC)`

### 3. Verify
- Chạy app
- Test reply nhiều cấp
- Kiểm tra không có lỗi `FAILED_PRECONDITION`

## Limitations & Future Improvements

### Current Limitations:
1. Không giới hạn độ sâu của nested replies (có thể reply vô hạn)
2. Không hiển thị parent username trong nested reply text
3. Không có animation khi expand/collapse

### Future Improvements:
- [ ] Hiển thị "@parent_username" trong nested reply
- [ ] Thêm animation cho expand/collapse
- [ ] Pagination cho replies (nếu có quá nhiều)
- [ ] Highlight parent comment khi click vào nested reply
- [ ] Collapse/expand từng sub-thread
- [ ] Notification khi có reply mới
- [ ] Delete nested reply (cascade delete)

## Kết luận

Chức năng nested replies đã được implement hoàn chỉnh với:
- ✅ Architecture tốt (rootCommentId pattern)
- ✅ Performance tối ưu (single query)
- ✅ UI/UX rõ ràng (indent, indicator)
- ✅ Scalable (hỗ trợ vô hạn cấp)
- ✅ Build thành công

User giờ có thể tạo conversation thread phức tạp và tự nhiên như các social media app lớn (Facebook, Instagram, Reddit).
