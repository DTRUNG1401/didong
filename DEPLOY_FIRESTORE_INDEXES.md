# Deploy Firestore Indexes

## Vấn đề
Real-time messaging không hoạt động vì thiếu Firestore composite indexes.

## Giải pháp

### Cách 1: Deploy qua Firebase CLI (Khuyến nghị)

1. **Cài đặt Firebase CLI** (nếu chưa có):
```bash
npm install -g firebase-tools
```

2. **Login vào Firebase**:
```bash
firebase login
```

3. **Khởi tạo Firebase trong project** (nếu chưa có):
```bash
firebase init firestore
```
- Chọn project của bạn
- Chọn `firestore.rules` cho rules file
- Chọn `firestore.indexes.json` cho indexes file

4. **Deploy indexes**:
```bash
firebase deploy --only firestore:indexes
```

5. **Đợi indexes được build** (có thể mất vài phút):
- Vào Firebase Console > Firestore Database > Indexes
- Kiểm tra status của indexes
- Đợi cho đến khi status = "Enabled"

### Cách 2: Tạo indexes thủ công qua Firebase Console

1. Mở Firebase Console: https://console.firebase.google.com
2. Chọn project của bạn
3. Vào **Firestore Database** > **Indexes** tab
4. Click **Create Index**

#### Index 1: Messages
- Collection ID: `messages`
- Fields to index:
  - `conversationId` - Ascending
  - `createdAt` - Ascending
- Query scope: Collection
- Click **Create**

#### Index 2: Conversations
- Collection ID: `conversations`
- Fields to index:
  - `participantIds` - Array-contains
  - `lastMessageTime` - Descending
- Query scope: Collection
- Click **Create**

5. Đợi indexes được build (status = "Enabled")

### Cách 3: Tự động tạo từ error link

Khi chạy app và gặp lỗi "index not found", Firestore sẽ log ra một link trong Logcat:

```
The query requires an index. You can create it here: https://console.firebase.google.com/...
```

1. Copy link đó
2. Mở trong browser
3. Click **Create Index**
4. Đợi index được build

## Kiểm tra

Sau khi deploy indexes:

1. Mở app
2. Vào Chat với một user
3. Gửi tin nhắn
4. Kiểm tra Logcat:
```
ChatActivity: Setting up real-time listener for conversationId: ...
ChatActivity: Messages updated: X messages
ChatActivity: Message sent successfully: ...
```

5. Tin nhắn sẽ hiển thị ngay lập tức (real-time)

## Troubleshooting

### Lỗi: "The query requires an index"
- Indexes chưa được deploy hoặc chưa build xong
- Deploy lại: `firebase deploy --only firestore:indexes`
- Hoặc tạo thủ công qua Console

### Lỗi: "Permission denied"
- Kiểm tra Firestore Security Rules
- Deploy rules: `firebase deploy --only firestore:rules`

### Messages không hiển thị real-time
- Kiểm tra indexes đã enabled chưa
- Kiểm tra Logcat có error không
- Restart app sau khi indexes enabled

## Indexes cần thiết

File `firestore.indexes.json` đã được cập nhật với các indexes sau:

1. **Comments indexes** (đã có):
   - postId + createdAt
   - parentCommentId + createdAt
   - rootCommentId + createdAt

2. **Comment Likes index** (đã có):
   - userId + commentId

3. **Messages index** (MỚI):
   - conversationId + createdAt
   - Cho phép query messages theo conversation và sắp xếp theo thời gian

4. **Conversations index** (MỚI):
   - participantIds (array-contains) + lastMessageTime
   - Cho phép query conversations của user và sắp xếp theo tin nhắn mới nhất

## Lưu ý

- Indexes có thể mất 5-10 phút để build
- Không thể test real-time messaging cho đến khi indexes enabled
- Nên deploy indexes trước khi release app
