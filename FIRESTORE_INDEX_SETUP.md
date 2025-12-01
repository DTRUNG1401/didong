# Hướng dẫn tạo Firestore Indexes

## Lỗi hiện tại
App cần composite indexes để query comments. Lỗi: `FAILED_PRECONDITION: The query requires an index`

## Cách 1: Tạo index nhanh qua link (KHUYẾN NGHỊ)

Click vào link này để tự động tạo index:
https://console.firebase.google.com/v1/r/project/friendzy-68a48/firestore/indexes?create_composite=Ck9wcm9qZWN0cy9mcmllbmR6eS02OGE0OC9kYXRhYmFzZXMvKGRlZmF1bHQpL2NvbGxlY3Rpb25Hcm91cHMvY29tbWVudHMvaW5kZXhlcy9fEAEaCgoGcG9zdElkEAEaDQoJY3JlYXRlZEF0EAEaDAoIX19uYW1lX18QAQ

Sau khi click:
1. Đăng nhập vào Firebase Console
2. Click "Create Index"
3. Đợi vài phút để index được tạo (status sẽ chuyển từ "Building" → "Enabled")
4. Chạy lại app

## Cách 2: Tạo thủ công qua Firebase Console

1. Vào https://console.firebase.google.com/
2. Chọn project "friendzy-68a48"
3. Vào Firestore Database → Indexes tab
4. Click "Create Index"
5. Nhập:
   - Collection ID: `comments`
   - Fields to index:
     - Field: `postId`, Order: Ascending
     - Field: `createdAt`, Order: Ascending
   - Query scope: Collection
6. Click "Create"
7. Đợi index được build (vài phút)

## Cách 3: Deploy qua Firebase CLI (Nếu đã cài Firebase CLI)

```bash
# Cài Firebase CLI (nếu chưa có)
npm install -g firebase-tools

# Login
firebase login

# Deploy indexes
firebase deploy --only firestore:indexes
```

File `firestore.indexes.json` đã được tạo sẵn với tất cả indexes cần thiết.

## Indexes cần thiết

File `firestore.indexes.json` bao gồm 3 indexes:

1. **Comments by Post**: Query comments của một post, sắp xếp theo thời gian
   - postId (Ascending)
   - createdAt (Ascending)

2. **Replies by Parent Comment**: Query replies của một comment
   - parentCommentId (Ascending)
   - createdAt (Ascending)

3. **Comment Likes by User**: Check xem user đã like comment nào
   - userId (Ascending)
   - commentId (Ascending)

## Kiểm tra Index đã được tạo

1. Vào Firebase Console → Firestore → Indexes
2. Kiểm tra status của indexes:
   - 🟡 Building: Đang tạo, đợi thêm
   - 🟢 Enabled: Đã sẵn sàng sử dụng
   - 🔴 Error: Có lỗi, cần tạo lại

## Sau khi tạo xong

Chạy lại app và test chức năng comment. Lỗi sẽ biến mất!
