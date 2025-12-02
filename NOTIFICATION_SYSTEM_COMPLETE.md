# Hệ Thống Notifications - Hoàn Thành

## Tổng Quan

Hệ thống notifications đã được implement đầy đủ theo yêu cầu phần 7.1 trong flow.md, bao gồm:

✅ **In-app notifications** - Hiển thị thông báo trong ứng dụng
✅ **Real-time updates** - Cập nhật thông báo theo thời gian thực
✅ **Đa ngôn ngữ** - Hỗ trợ tiếng Anh và tiếng Việt
✅ **Mark as read** - Đánh dấu đã đọc
✅ **Push notifications** - Đã có infrastructure (cần deploy Cloud Functions)

## Các Loại Thông Báo

### 1. LIKE - Thích bài viết
- **Khi nào**: User A thích bài viết của User B
- **Người nhận**: User B (chủ bài viết)
- **Hành động click**: Mở PostDetailActivity để xem bài viết
- **Hiển thị**: "[Name] liked your post" / "[Name] đã thích bài viết của bạn"

### 2. COMMENT - Bình luận bài viết
- **Khi nào**: User A bình luận vào bài viết của User B
- **Người nhận**: User B (chủ bài viết)
- **Hành động click**: Mở PostDetailActivity để xem bài viết và comment
- **Hiển thị**: "[Name] commented on your post" / "[Name] đã bình luận về bài viết của bạn"

### 3. REPLY - Trả lời bình luận
- **Khi nào**: User A trả lời bình luận của User B
- **Người nhận**: User B (chủ bình luận)
- **Hành động click**: Mở PostDetailActivity để xem bài viết và reply
- **Hiển thị**: "[Name] replied to your comment" / "[Name] đã trả lời bình luận của bạn"

### 4. FOLLOW - Theo dõi
- **Khi nào**: User A follow User B
- **Người nhận**: User B (người được follow)
- **Hành động click**: Mở ProfileActivity của User A
- **Hiển thị**: "[Name] started following you" / "[Name] đã bắt đầu theo dõi bạn"

### 5. MENTION - Nhắc đến (Dự phòng)
- **Khi nào**: User A mention @UserB trong comment
- **Người nhận**: User B (người được mention)
- **Hành động click**: Mở PostDetailActivity
- **Hiển thị**: "[Name] mentioned you in a comment" / "[Name] đã nhắc đến bạn trong bình luận"

### 6. MESSAGE - Tin nhắn mới
- **Khi nào**: User A gửi tin nhắn cho User B
- **Người nhận**: User B
- **Hành động click**: Mở ChatActivity
- **Hiển thị**: "New message from [Name]" / "Tin nhắn mới từ [Name]"

## Cấu Trúc Code

### 1. Model
**File**: `app/src/main/java/com/example/friendzy/models/Notification.java`

```java
public class Notification {
    private String notificationId;
    private String userId;              // Người nhận
    private String fromUserId;          // Người gửi
    private String fromUserName;
    private String fromUserAvatarUrl;
    private NotificationType type;      // LIKE, COMMENT, FOLLOW, etc.
    private String title;
    private String message;
    private String referenceId;         // postId, commentId, etc.
    private boolean isRead;
    private Timestamp createdAt;
}
```

### 2. Repository
**File**: `app/src/main/java/com/example/friendzy/repositories/NotificationRepository.java`

**Methods chính**:
- `createNotification()` - Tạo notification mới
- `getNotifications()` - Lấy danh sách notifications
- `listenToNotifications()` - Real-time listener
- `getUnreadCount()` - Đếm số notifications chưa đọc
- `markAsRead()` - Đánh dấu đã đọc
- `markAllAsRead()` - Đánh dấu tất cả đã đọc
- `deleteNotification()` - Xóa notification

### 3. UI Components

#### NotificationsFragment
**File**: `app/src/main/java/com/example/friendzy/ui/notifications/NotificationsFragment.java`

- Hiển thị danh sách notifications
- Real-time updates với Firestore listener
- Pull-to-refresh
- Empty state khi chưa có notifications
- Click vào notification để mở màn hình tương ứng

#### NotificationAdapter
**File**: `app/src/main/java/com/example/friendzy/adapters/NotificationAdapter.java`

- Hiển thị từng notification item
- Format thời gian (just now, 5m ago, 2h ago, etc.)
- Hiển thị avatar người gửi
- Unread indicator (chấm xanh)
- Background khác màu cho notifications chưa đọc

### 4. Tích Hợp Tạo Notifications

#### PostRepository
**File**: `app/src/main/java/com/example/friendzy/repositories/PostRepository.java`

```java
// Khi like post
public Task<Void> likePost(String postId) {
    // ... like logic
    .continueWithTask(task -> createLikeNotification(postId, userId));
}

private Task<Void> createLikeNotification(String postId, String likerUserId) {
    // Tạo notification cho chủ bài viết
    // Không tạo nếu user like bài viết của chính mình
}
```

#### CommentRepository
**File**: `app/src/main/java/com/example/friendzy/repositories/CommentRepository.java`

```java
// Khi comment
private Task<String> createAndSaveComment(...) {
    // ... comment logic
    .continueWithTask(task -> createCommentNotification(postId, userId, user));
}

// Khi reply
private Task<String> createAndSaveComment(...) {
    // ... reply logic
    .continueWithTask(task -> createReplyNotification(postId, parentCommentId, userId, user));
}
```

#### FollowRepository
**File**: `app/src/main/java/com/example/friendzy/repositories/FollowRepository.java`

```java
// Khi follow
public Task<Void> followUser(String followingId) {
    // ... follow logic
    .continueWithTask(task -> createFollowNotification(followingId, followerId));
}
```

## Đa Ngôn Ngữ

### Tiếng Anh (values/strings.xml)
```xml
<string name="notification_started_following">%1$s started following you</string>
<string name="notification_liked_post">%1$s liked your post</string>
<string name="notification_commented_post">%1$s commented on your post</string>
<string name="notification_replied_comment">%1$s replied to your comment</string>
<string name="notification_mentioned_you">%1$s mentioned you in a comment</string>
<string name="notification_new_message">New message from %1$s</string>
```

### Tiếng Việt (values-vi/strings.xml)
```xml
<string name="notification_started_following">%1$s đã bắt đầu theo dõi bạn</string>
<string name="notification_liked_post">%1$s đã thích bài viết của bạn</string>
<string name="notification_commented_post">%1$s đã bình luận về bài viết của bạn</string>
<string name="notification_replied_comment">%1$s đã trả lời bình luận của bạn</string>
<string name="notification_mentioned_you">%1$s đã nhắc đến bạn trong bình luận</string>
<string name="notification_new_message">Tin nhắn mới từ %1$s</string>
```

## Firestore Structure

### Collection: `notifications`

```javascript
{
  notificationId: "auto-generated-id",
  userId: "receiver-user-id",           // Người nhận
  fromUserId: "sender-user-id",         // Người gửi
  fromUserName: "John Doe",
  fromUserAvatarUrl: "https://...",
  type: "LIKE",                         // LIKE, COMMENT, FOLLOW, REPLY, MENTION, MESSAGE
  title: "",                            // Optional
  message: "",                          // Optional
  referenceId: "post-id-or-comment-id", // postId, commentId, conversationId
  isRead: false,
  createdAt: Timestamp
}
```

### Indexes Cần Thiết

Trong `firestore.indexes.json`:

```json
{
  "indexes": [
    {
      "collectionGroup": "notifications",
      "queryScope": "COLLECTION",
      "fields": [
        { "fieldPath": "userId", "order": "ASCENDING" },
        { "fieldPath": "createdAt", "order": "DESCENDING" }
      ]
    },
    {
      "collectionGroup": "notifications",
      "queryScope": "COLLECTION",
      "fields": [
        { "fieldPath": "userId", "order": "ASCENDING" },
        { "fieldPath": "isRead", "order": "ASCENDING" }
      ]
    }
  ]
}
```

## Push Notifications (FCM)

### Infrastructure Đã Có

1. **FriendzyMessagingService** - Xử lý FCM messages
2. **NotificationHelper** - Helper để gửi notifications
3. **FcmTokenManager** - Quản lý FCM tokens

### Cần Deploy Cloud Functions

Để gửi push notifications, cần deploy Cloud Functions:

**File**: `functions/index.js`

```javascript
exports.sendNotificationOnLike = functions.firestore
  .document('notifications/{notificationId}')
  .onCreate(async (snap, context) => {
    const notification = snap.data();
    
    // Get receiver's FCM token
    const userDoc = await admin.firestore()
      .collection('users')
      .doc(notification.userId)
      .get();
    
    const fcmToken = userDoc.data().fcmToken;
    if (!fcmToken) return;
    
    // Format message based on type
    let title = '';
    let body = '';
    
    switch(notification.type) {
      case 'LIKE':
        title = 'New Like';
        body = `${notification.fromUserName} liked your post`;
        break;
      case 'COMMENT':
        title = 'New Comment';
        body = `${notification.fromUserName} commented on your post`;
        break;
      case 'FOLLOW':
        title = 'New Follower';
        body = `${notification.fromUserName} started following you`;
        break;
      // ... other types
    }
    
    // Send notification
    const message = {
      token: fcmToken,
      notification: { title, body },
      data: {
        type: notification.type,
        referenceId: notification.referenceId,
        fromUserId: notification.fromUserId
      }
    };
    
    return admin.messaging().send(message);
  });
```

### Deploy Commands

```bash
# Deploy Cloud Functions
firebase deploy --only functions

# Hoặc deploy specific function
firebase deploy --only functions:sendNotificationOnLike
```

## Testing

### 1. Test In-App Notifications

1. **Test LIKE notification**:
   - User A đăng nhập
   - User B đăng nhập (thiết bị khác hoặc emulator khác)
   - User B like bài viết của User A
   - User A mở tab Notifications → Thấy notification "User B liked your post"

2. **Test COMMENT notification**:
   - User B comment vào bài viết của User A
   - User A mở tab Notifications → Thấy notification "User B commented on your post"

3. **Test REPLY notification**:
   - User A comment vào bài viết
   - User B reply comment của User A
   - User A mở tab Notifications → Thấy notification "User B replied to your comment"

4. **Test FOLLOW notification**:
   - User B follow User A
   - User A mở tab Notifications → Thấy notification "User B started following you"

### 2. Test Real-time Updates

1. Mở tab Notifications
2. Từ thiết bị khác, thực hiện action (like, comment, follow)
3. Notification xuất hiện ngay lập tức không cần refresh

### 3. Test Mark as Read

1. Click vào notification chưa đọc (có chấm xanh)
2. Notification chuyển sang trạng thái đã đọc (không có chấm xanh)
3. Background color thay đổi từ #F5F5F5 sang white

### 4. Test Navigation

1. Click notification LIKE/COMMENT/REPLY → Mở PostDetailActivity
2. Click notification FOLLOW → Mở ProfileActivity
3. Click notification MESSAGE → Mở ChatActivity

### 5. Test Đa Ngôn Ngữ

1. Đổi ngôn ngữ sang tiếng Việt (Settings → Language)
2. Tạo notifications mới
3. Kiểm tra text hiển thị bằng tiếng Việt

## Tính Năng Bổ Sung (Optional)

### 1. Notification Badge

Hiển thị số lượng notifications chưa đọc trên tab icon:

```java
// In MainActivity
private void updateNotificationBadge() {
    notificationRepository.getUnreadCount()
        .addOnSuccessListener(count -> {
            if (count > 0) {
                bottomNavigationView.getOrCreateBadge(R.id.navigation_notifications)
                    .setNumber(count);
            } else {
                bottomNavigationView.removeBadge(R.id.navigation_notifications);
            }
        });
}
```

### 2. Group Notifications

Gộp nhiều notifications cùng loại:

```
"John and 5 others liked your post"
"Jane and 3 others commented on your post"
```

### 3. Notification Settings

Cho phép user bật/tắt từng loại notification:

```java
// In SettingsActivity
- Enable/disable like notifications
- Enable/disable comment notifications
- Enable/disable follow notifications
```

### 4. Delete Notification

Swipe to delete notification:

```java
// In NotificationsFragment
ItemTouchHelper itemTouchHelper = new ItemTouchHelper(
    new SwipeToDeleteCallback(adapter)
);
itemTouchHelper.attachToRecyclerView(recyclerView);
```

## Troubleshooting

### Notifications không hiển thị

1. **Kiểm tra Firestore indexes**:
   ```bash
   firebase deploy --only firestore:indexes
   ```

2. **Kiểm tra permissions**:
   - User phải đăng nhập
   - Firestore rules cho phép read/write collection `notifications`

3. **Kiểm tra listener**:
   - Listener có được register đúng không
   - Listener có bị remove khi fragment destroy không

### Real-time không hoạt động

1. **Kiểm tra network**:
   - Firestore offline persistence có enable không
   - Network connection có ổn định không

2. **Kiểm tra listener lifecycle**:
   - Listener được register trong `onCreateView()`
   - Listener được remove trong `onDestroyView()`

### Push notifications không gửi

1. **Kiểm tra FCM token**:
   - Token có được lưu vào Firestore không
   - Token có hợp lệ không

2. **Kiểm tra Cloud Functions**:
   - Functions đã được deploy chưa
   - Functions có lỗi không (xem logs)

3. **Kiểm tra notification channel** (Android O+):
   - Channel đã được tạo chưa
   - Channel có bị user tắt không

## Kết Luận

Hệ thống notifications đã được implement đầy đủ với:

✅ 6 loại notifications (LIKE, COMMENT, REPLY, FOLLOW, MENTION, MESSAGE)
✅ Real-time updates với Firestore listeners
✅ Đa ngôn ngữ (English/Vietnamese)
✅ Mark as read functionality
✅ Navigation đến màn hình tương ứng
✅ UI/UX tốt với unread indicator và time formatting
✅ Infrastructure cho push notifications (cần deploy Cloud Functions)

Hệ thống đã sẵn sàng để sử dụng và có thể mở rộng thêm các tính năng như notification badge, group notifications, và notification settings.
