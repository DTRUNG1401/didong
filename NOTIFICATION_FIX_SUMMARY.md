# Tóm tắt: Sửa Badge và Notification

## ✅ Đã hoàn thành

### 1. Badge Chat hiển thị đúng số tin nhắn chưa đọc
**File**: `MainActivity.java`

**Thay đổi**: 
- Trước: Đếm số conversation
- Sau: Đếm số tin nhắn có `isRead = false` và `receiverId = currentUserId`

```java
// Listen to messages collection thay vì conversations
.collection("messages")
.whereEqualTo("receiverId", currentUserId)
.whereEqualTo("isRead", false)
```

### 2. Chuẩn bị sẵn sàng cho Push Notification
- ✅ Service đã đăng ký trong AndroidManifest
- ✅ FCM token được lưu vào Firestore
- ✅ String resources đã có
- ✅ Notification channel đã được tạo

## ❌ Cần làm để notification hoạt động

### Deploy Firebase Cloud Function

Notification **KHÔNG THỂ** gửi từ Android app vì cần FCM Server Key.

**Giải pháp**: Deploy Cloud Function (xem file `CLOUD_FUNCTION_SETUP.md`)

**Tóm tắt các bước**:
```bash
# 1. Cài Firebase CLI
npm install -g firebase-tools
firebase login

# 2. Init functions
firebase init functions

# 3. Copy code từ CLOUD_FUNCTION_SETUP.md vào functions/index.js

# 4. Deploy
firebase deploy --only functions
```

## Test ngay bây giờ

### Test Badge (Đã hoạt động)
1. Gửi tin nhắn từ User A → User B
2. User B mở app
3. Badge hiển thị số tin nhắn chưa đọc

### Test Notification (Cần Cloud Function)
**Tạm thời**: Dùng Firebase Console
1. Lấy FCM token từ Logcat (tìm "FCM Token:")
2. Vào Firebase Console > Cloud Messaging
3. Send test message với token đó

**Lâu dài**: Deploy Cloud Function

## Kết luận

- ✅ Badge đã fix xong
- ⏳ Notification cần Cloud Function để hoạt động
- 📝 Đã có đầy đủ hướng dẫn trong `CLOUD_FUNCTION_SETUP.md`
