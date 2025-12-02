# Đa ngôn ngữ cho Notifications

## ✅ Đã hoàn thành

### Strings đã thêm cho cả English và Tiếng Việt:

#### English (`values/strings.xml`):
- `notifications_empty` - "No notifications yet"
- `notifications_failed_load` - "Failed to load notifications"
- `notification_new_follower` - "New Follower"
- `notification_started_following` - "%1$s started following you"
- `notification_liked_post` - "%1$s liked your post"
- `notification_commented_post` - "%1$s commented on your post"

#### Tiếng Việt (`values-vi/strings.xml`):
- `notifications_empty` - "Chưa có thông báo"
- `notifications_failed_load` - "Không thể tải thông báo"
- `notification_new_follower` - "Người theo dõi mới"
- `notification_started_following` - "%1$s đã bắt đầu theo dõi bạn"
- `notification_liked_post` - "%1$s đã thích bài viết của bạn"
- `notification_commented_post` - "%1$s đã bình luận về bài viết của bạn"

### Files đã cập nhật:

1. **`values/strings.xml`** - Thêm strings tiếng Anh
2. **`values-vi/strings.xml`** - Thêm strings tiếng Việt
3. **`NotificationsFragment.java`** - Sử dụng string resources thay vì hardcode
4. **`fragment_notifications.xml`** - Sử dụng string resource cho empty message
5. **`NotificationAdapter.java`** - Format notification title dựa trên type với string resources
6. **`MessageRepository.java`** - Loại bỏ hardcode "New message from", để UI layer format

## 🌍 Cách hoạt động

App sẽ tự động chọn ngôn ngữ dựa trên:
1. **Cài đặt trong app** (nếu user đã chọn ngôn ngữ trong Settings)
2. **Ngôn ngữ hệ thống** (nếu chưa chọn trong app)

### Khi user chọn Tiếng Việt:
- Tab Notifications: "Thông báo"
- Empty state: "Chưa có thông báo"
- Error: "Không thể tải thông báo"
- New follower: "Người theo dõi mới"

### Khi user chọn English:
- Tab Notifications: "Notifications"
- Empty state: "No notifications yet"
- Error: "Failed to load notifications"
- New follower: "New Follower"

## 📝 Strings có sẵn từ trước:

### Push Notifications (đã có):
- `notification_channel_messages_name`
- `notification_channel_messages_desc`
- `notification_new_message`
- `notification_new_image`
- `notification_new_video`

### Navigation (đã có):
- `nav_notifications` - "Notifications" / "Thông báo"

## 🔧 Sử dụng trong code

### Trong Fragment/Activity:
```java
// Hiển thị empty state
tvEmptyMessage.setText(R.string.notifications_empty);

// Hiển thị error
tvEmptyMessage.setText(R.string.notifications_failed_load);

// Format string với tên user
String message = getString(R.string.notification_started_following, userName);
```

### Trong Adapter:
```java
// Format notification title dựa trên type
if (notification.getType() == Notification.NotificationType.MESSAGE) {
    title = itemView.getContext().getString(
        R.string.notification_new_message, 
        notification.getFromUserName()
    );
}
```

### Trong XML:
```xml
<TextView
    android:text="@string/notifications_empty" />
```

## 🎯 Lợi ích

1. **Dễ bảo trì**: Tất cả text ở một nơi
2. **Đa ngôn ngữ**: Dễ dàng thêm ngôn ngữ mới
3. **Consistency**: Text nhất quán trong toàn app
4. **Professional**: Không còn hardcode text trong code

## 🚀 Thêm ngôn ngữ mới

Để thêm ngôn ngữ mới (ví dụ: Tiếng Nhật):

1. Tạo folder `values-ja/`
2. Copy `strings.xml` vào đó
3. Dịch tất cả strings sang tiếng Nhật
4. App sẽ tự động sử dụng khi device language là Japanese

## ✨ Best Practices

- ✅ Luôn dùng string resources thay vì hardcode
- ✅ Dùng `%1$s`, `%2$s` cho dynamic content
- ✅ Dùng `%1$d` cho numbers
- ✅ Test với cả 2 ngôn ngữ
- ❌ Không hardcode text trong Java/Kotlin code
- ❌ Không hardcode text trong XML layouts
