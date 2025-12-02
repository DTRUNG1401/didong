# Debug Notification Navigation

## Vấn Đề Đã Sửa

### 1. Sửa Key Intent Extra
**Vấn đề**: NotificationsFragment truyền `"postId"` nhưng PostDetailActivity nhận `"post_id"`

**Đã sửa**:
```java
// Trước (SAI):
intent.putExtra("postId", postId);

// Sau (ĐÚNG):
intent.putExtra("post_id", postId);  // PostDetailActivity expects "post_id"
```

### 2. Thêm Logging và Error Handling
**Đã thêm**:
- Log để debug postId
- Toast thông báo khi postId null/empty
- Kiểm tra null/empty trước khi navigate

## Cách Test

### Test 1: Kiểm tra Notification được tạo đúng

1. **Tạo notification LIKE**:
   - User A đăng bài viết
   - User B like bài viết
   - User A mở tab Notifications

2. **Kiểm tra Logcat**:
   ```
   Tìm tag: NotificationsFragment
   Xem log: "Opening post detail for notification type: LIKE, postId: [postId]"
   ```

3. **Kiểm tra Firestore**:
   - Mở Firebase Console → Firestore
   - Collection: `notifications`
   - Tìm notification vừa tạo
   - Kiểm tra field `referenceId` có giá trị postId không

### Test 2: Kiểm tra Navigation

1. **Click vào notification**:
   - Mở tab Notifications
   - Click vào notification LIKE/COMMENT/REPLY

2. **Kết quả mong đợi**:
   - PostDetailActivity mở ra
   - Hiển thị đúng bài viết
   - Không có toast "Post not found"

3. **Nếu vẫn lỗi, kiểm tra Logcat**:
   ```
   Tag: NotificationsFragment
   - "Opening post detail for notification type: LIKE, postId: [postId]"
   
   Tag: PostDetailActivity
   - "Post ID: [postId]"
   - "Loading post..."
   ```

## Các Trường Hợp Lỗi

### Lỗi 1: "Post not found" ngay khi click notification

**Nguyên nhân**: `referenceId` null hoặc empty

**Cách kiểm tra**:
1. Mở Logcat, tìm:
   ```
   NotificationsFragment: PostId is null or empty for notification: [notificationId]
   ```

2. Kiểm tra Firestore:
   - Mở notification document
   - Xem field `referenceId`
   - Nếu empty → Vấn đề ở việc tạo notification

**Giải pháp**:
- Xóa notifications cũ trong Firestore
- Tạo notification mới (like/comment lại)
- Notification mới sẽ có `referenceId` đúng

### Lỗi 2: PostDetailActivity mở nhưng báo "Post not found"

**Nguyên nhân**: Post đã bị xóa hoặc postId không tồn tại

**Cách kiểm tra**:
1. Mở Logcat, tìm:
   ```
   PostDetailActivity: Post ID: [postId]
   PostDetailActivity: Post not found or error getting post
   ```

2. Kiểm tra Firestore:
   - Collection: `posts`
   - Tìm document với ID = postId
   - Nếu không tồn tại → Post đã bị xóa

**Giải pháp**:
- Nếu post đã xóa: Xóa notification đó (swipe to delete)
- Nếu post còn: Kiểm tra postId có đúng không

### Lỗi 3: App crash khi click notification

**Nguyên nhân**: PostDetailActivity không được declare trong AndroidManifest.xml

**Cách kiểm tra**:
```xml
<!-- AndroidManifest.xml -->
<activity
    android:name=".ui.post.PostDetailActivity"
    android:exported="false" />
```

**Giải pháp**:
- Thêm activity vào AndroidManifest.xml nếu chưa có

## Debug Steps Chi Tiết

### Bước 1: Kiểm tra Notification được tạo

1. **Tạo notification mới**:
   ```
   User B like bài viết của User A
   ```

2. **Kiểm tra Firestore Console**:
   ```
   Collection: notifications
   Document: [auto-generated-id]
   Fields:
   - userId: [User A's ID]
   - fromUserId: [User B's ID]
   - type: "LIKE"
   - referenceId: [Post ID] ← QUAN TRỌNG: Phải có giá trị
   - isRead: false
   - createdAt: [timestamp]
   ```

3. **Nếu referenceId empty**:
   - Vấn đề ở PostRepository.createLikeNotification()
   - Kiểm tra log:
     ```
     PostRepository: Creating like notification for post: [postId]
     ```

### Bước 2: Kiểm tra Click Handler

1. **Click vào notification**

2. **Xem Logcat**:
   ```
   NotificationsFragment: Opening post detail for notification type: LIKE, postId: [postId]
   ```

3. **Nếu không thấy log**:
   - Click handler không được gọi
   - Kiểm tra NotificationAdapter.OnNotificationClickListener

### Bước 3: Kiểm tra Intent Extra

1. **Xem Logcat trong PostDetailActivity**:
   ```
   PostDetailActivity: Post ID: [postId]
   ```

2. **Nếu postId null**:
   - Intent extra key không đúng
   - Đảm bảo dùng "post_id" (có underscore)

### Bước 4: Kiểm tra Post Loading

1. **Xem Logcat**:
   ```
   PostDetailActivity: Loading post...
   PostDetailActivity: Post loaded successfully
   ```

2. **Nếu "Post not found"**:
   - Post không tồn tại trong Firestore
   - Kiểm tra Firestore Console

## Test Script

### Script 1: Test LIKE Notification

```
1. User A đăng bài viết mới (có ảnh)
2. Copy postId từ Firestore Console
3. User B like bài viết
4. User A mở Notifications tab
5. Click vào notification "User B liked your post"
6. Kiểm tra: PostDetailActivity mở với đúng bài viết
```

### Script 2: Test COMMENT Notification

```
1. User A đăng bài viết
2. User B comment: "Nice!"
3. User A mở Notifications tab
4. Click vào notification "User B commented on your post"
5. Kiểm tra: PostDetailActivity mở, scroll đến comment section
```

### Script 3: Test REPLY Notification

```
1. User A đăng bài viết
2. User A comment: "What do you think?"
3. User B reply: "Great!"
4. User A mở Notifications tab
5. Click vào notification "User B replied to your comment"
6. Kiểm tra: PostDetailActivity mở với comment và reply
```

## Logcat Filters

### Filter 1: Notification Creation
```
Tag: PostRepository
Text: "Creating like notification"
```

### Filter 2: Notification Click
```
Tag: NotificationsFragment
Text: "Opening post detail"
```

### Filter 3: Post Loading
```
Tag: PostDetailActivity
Text: "Post ID" OR "Loading post" OR "Post loaded"
```

## Giải Pháp Nhanh

### Nếu vẫn lỗi sau khi sửa:

1. **Clean và Rebuild**:
   ```
   Build → Clean Project
   Build → Rebuild Project
   ```

2. **Xóa notifications cũ**:
   - Vào Firestore Console
   - Xóa tất cả documents trong collection `notifications`
   - Tạo notifications mới

3. **Restart app**:
   - Force stop app
   - Clear app data (Settings → Apps → Friendzy → Clear Data)
   - Đăng nhập lại
   - Test lại

4. **Kiểm tra AndroidManifest.xml**:
   ```xml
   <activity
       android:name=".ui.post.PostDetailActivity"
       android:exported="false"
       android:theme="@style/Theme.Friendzy" />
   ```

## Kết Luận

Sau khi sửa key intent extra từ `"postId"` → `"post_id"`, navigation sẽ hoạt động đúng.

Nếu vẫn gặp lỗi:
1. Kiểm tra Logcat với các filters trên
2. Kiểm tra Firestore Console (referenceId field)
3. Xóa notifications cũ và tạo mới
4. Clean & Rebuild project

Nếu vẫn không được, cung cấp:
- Logcat output (tag: NotificationsFragment, PostDetailActivity)
- Screenshot Firestore notification document
- Screenshot lỗi
