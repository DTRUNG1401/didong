# Hướng dẫn Troubleshooting Notifications

## Tóm tắt các thay đổi đã thực hiện

### 1. ✅ Badge Chat đã được sửa
- **Trước**: Đếm số conversation có tin nhắn cuối không phải từ user
- **Sau**: Đếm tổng số tin nhắn chưa đọc (isRead = false)
- **File**: `MainActivity.java` - method `setupUnreadMessagesBadge()`

### 2. ✅ Service đã được đăng ký
- `FriendzyMessagingService` đã được đăng ký trong `AndroidManifest.xml`
- Service sẽ nhận notification khi app đang chạy

### 3. ❌ Notification chưa được gửi từ server
- `NotificationHelper.sendMessageNotification()` chỉ log, không gửi thực sự
- **Cần**: Deploy Firebase Cloud Function để gửi notification

## Tại sao notification chưa hiển thị?

### Nguyên nhân chính:
Notification cần được gửi từ **server** (Cloud Function), không thể gửi trực tiếp từ Android app vì:
- Cần FCM Server Key (không thể hardcode trong app)
- Bảo mật: Client không nên có quyền gửi notification tùy ý

### Luồng hoạt động đúng:
```
User A gửi tin nhắn
    ↓
Lưu vào Firestore (messages collection)
    ↓
Cloud Function trigger (onCreate)
    ↓
Lấy FCM token của User B
    ↓
Gửi notification qua FCM
    ↓
User B nhận notification
```

## Cách test notification ngay bây giờ

### Option 1: Test với Firebase Console (Đơn giản nhất)

1. **Lấy FCM Token**:
   - Thêm log trong `FcmTokenManager.java`:
   ```java
   Log.d("FCM_TOKEN", "Token: " + token);
   ```
   - Chạy app và copy token từ Logcat

2. **Gửi test notification**:
   - Vào Firebase Console > Cloud Messaging
   - Click "Send your first message"
   - Nhập title và body
   - Click "Send test message"
   - Paste FCM token
   - Click "Test"

### Option 2: Test local notification (Khi app đang mở)

Thêm method test trong `MainActivity.java`:

```java
private void testLocalNotification() {
    // Simulate receiving a notification
    Intent intent = new Intent(this, ChatActivity.class);
    intent.putExtra("conversationId", "test_conversation");
    intent.putExtra("otherUserId", "test_user");
    intent.putExtra("otherUserName", "Test User");
    
    PendingIntent pendingIntent = PendingIntent.getActivity(
        this, 0, intent,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
    );
    
    NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "friendzy_messages")
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle("Test Notification")
        .setContentText("This is a test message")
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent);
    
    NotificationManager notificationManager = 
        (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
    
    if (notificationManager != null) {
        notificationManager.notify(9999, builder.build());
    }
}
```

Gọi method này trong `onCreate()` để test.

## Checklist để notification hoạt động

### Android App (✅ Đã xong)
- [x] Permission POST_NOTIFICATIONS trong AndroidManifest
- [x] FriendzyMessagingService đã được đăng ký
- [x] Notification channel đã được tạo
- [x] FCM token được lưu vào Firestore
- [x] Badge hiển thị đúng số tin nhắn chưa đọc

### Firebase Setup (❌ Cần làm)
- [ ] Deploy Cloud Function để gửi notification
- [ ] Test Cloud Function hoạt động
- [ ] Kiểm tra FCM token trong Firestore

## Các bước tiếp theo

### Bước 1: Kiểm tra FCM Token
```java
// Trong FcmTokenManager.java, thêm log
Log.d("FCM_TOKEN", "Current token: " + token);
```

Chạy app và kiểm tra Logcat xem token có được tạo không.

### Bước 2: Kiểm tra token trong Firestore
1. Vào Firebase Console > Firestore
2. Mở collection `users`
3. Tìm user của bạn
4. Kiểm tra field `fcmToken` có giá trị không

### Bước 3: Deploy Cloud Function
Làm theo hướng dẫn trong file `CLOUD_FUNCTION_SETUP.md`

### Bước 4: Test end-to-end
1. User A gửi tin nhắn cho User B
2. Kiểm tra Cloud Function logs
3. User B nhận notification

## Giải pháp tạm thời

Nếu chưa muốn setup Cloud Function ngay, bạn có thể:

1. **Badge vẫn hoạt động**: Số tin nhắn chưa đọc vẫn hiển thị đúng
2. **In-app notification**: Khi user mở app, họ sẽ thấy tin nhắn mới
3. **Manual check**: User có thể vào tab Chat để xem tin nhắn mới

## Lưu ý quan trọng

- **Badge chỉ cập nhật khi app đang mở**: Đây là hạn chế của Android, badge không thể cập nhật khi app đóng hoàn toàn
- **Notification cần Cloud Function**: Không có cách nào gửi notification từ client một cách an toàn
- **FCM có giới hạn**: Free tier cho phép gửi unlimited notifications, nhưng có rate limit

## Tài liệu tham khảo

- [Firebase Cloud Messaging](https://firebase.google.com/docs/cloud-messaging)
- [Firebase Cloud Functions](https://firebase.google.com/docs/functions)
- [Android Notifications](https://developer.android.com/develop/ui/views/notifications)
