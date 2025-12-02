# Trạng thái Deploy Cloud Functions

## ✅ Đã hoàn thành

### 1. Code đã được sửa
- Sửa lỗi ESLint (indentation, quotes)
- Cập nhật code để tương thích với firebase-functions v7
- Sử dụng `onDocumentCreated` thay vì `functions.firestore.document`

### 2. Deploy đang chạy
Command đã được thực thi:
```bash
firebase deploy --only functions
```

Các API đang được enable:
- ✅ cloudfunctions.googleapis.com
- ✅ cloudbuild.googleapis.com  
- ✅ artifactregistry.googleapis.com
- ⏳ firebaseextensions.googleapis.com

## Kiểm tra trạng thái deploy

### Option 1: Firebase Console
1. Vào https://console.firebase.google.com
2. Chọn project "friendzy-68a48"
3. Vào Functions tab
4. Xem danh sách functions đã deploy

### Option 2: Command line
```bash
firebase functions:list
```

### Option 3: Xem logs
```bash
firebase functions:log
```

## Test sau khi deploy xong

### 1. Kiểm tra functions đã deploy
Bạn sẽ thấy 2 functions:
- `sendMessageNotification` - Gửi notification khi có tin nhắn mới
- `sendNotificationOnFollow` - Gửi notification khi có người follow

### 2. Test notification
1. Gửi tin nhắn từ User A → User B
2. User B sẽ nhận notification (nếu app đang đóng hoặc background)
3. Kiểm tra logs:
   ```bash
   firebase functions:log --only sendMessageNotification
   ```

### 3. Kiểm tra badge
- Badge đã hoạt động ngay (không cần Cloud Function)
- Hiển thị số tin nhắn chưa đọc

## Troubleshooting

### Nếu deploy bị lỗi
```bash
# Xem logs chi tiết
firebase functions:log

# Deploy lại
firebase deploy --only functions
```

### Nếu notification không gửi
1. Kiểm tra FCM token trong Firestore:
   - Collection: `users`
   - Field: `fcmToken`
   
2. Kiểm tra Cloud Function logs:
   ```bash
   firebase functions:log --only sendMessageNotification
   ```

3. Kiểm tra permission POST_NOTIFICATIONS trong app

### Nếu cần xóa functions
```bash
firebase functions:delete sendMessageNotification
firebase functions:delete sendNotificationOnFollow
```

## Lưu ý

- Deploy lần đầu có thể mất 5-10 phút
- Các API cần được enable (đang tự động enable)
- Free tier: 2 triệu invocations/tháng
- Notification sẽ tự động gửi sau khi deploy xong

## Kết luận

✅ Badge đã hoạt động
⏳ Cloud Functions đang deploy
📱 Notification sẽ hoạt động sau khi deploy xong

Hãy đợi thêm vài phút và kiểm tra Firebase Console để xem functions đã deploy thành công chưa.
