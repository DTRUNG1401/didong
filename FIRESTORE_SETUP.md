# Hướng Dẫn Bật Firestore API

## Lỗi Gặp Phải

Khi truy cập Profile, bạn có thể gặp lỗi:
```
PERMISSION_DENIED: Cloud Firestore API has not been used in project friendzy-68a48 before or it is disabled.
```

## Giải Pháp

### Bước 1: Bật Firestore API trong Firebase Console

1. Truy cập [Firebase Console](https://console.firebase.google.com/)
2. Chọn project **friendzy-68a48**
3. Vào **Firestore Database** trong menu bên trái
4. Nếu chưa tạo database, click **Create database**
5. Chọn mode:
   - **Start in test mode** (cho development)
   - Hoặc **Start in production mode** (cần cấu hình Security Rules)
6. Chọn location cho database (chọn gần nhất với bạn)
7. Click **Enable**

### Bước 2: Bật Firestore API trong Google Cloud Console

1. Truy cập [Google Cloud Console - APIs & Services](https://console.cloud.google.com/apis/library?project=friendzy-68a48)
2. Tìm kiếm "Cloud Firestore API"
3. Click vào **Cloud Firestore API**
4. Click **Enable**

Hoặc truy cập trực tiếp:
https://console.developers.google.com/apis/api/firestore.googleapis.com/overview?project=friendzy-68a48

### Bước 3: Đợi vài phút

Sau khi bật API, đợi 2-5 phút để thay đổi được áp dụng.

### Bước 4: Test lại

1. Đóng app hoàn toàn
2. Mở lại app
3. Đăng nhập
4. Truy cập Profile

## Lưu Ý

- Nếu vẫn gặp lỗi sau 5 phút, kiểm tra lại:
  - Đã bật đúng project chưa (friendzy-68a48)
  - Firestore Database đã được tạo chưa
  - API đã được enable chưa

## Security Rules (Quan Trọng)

Sau khi bật Firestore, cần cấu hình Security Rules trong Firebase Console:

1. Vào **Firestore Database** > **Rules**
2. Cập nhật rules:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Users collection
    match /users/{userId} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && request.auth.uid == userId;
    }
    
    // Posts collection
    match /posts/{postId} {
      allow read: if request.auth != null;
      allow create: if request.auth != null && request.resource.data.userId == request.auth.uid;
      allow update, delete: if request.auth != null && 
        (resource.data.userId == request.auth.uid || 
         get(/databases/$(database)/documents/users/$(request.auth.uid)).data.isAdmin == true);
    }
    
    // Follows collection
    match /follows/{followId} {
      allow read: if request.auth != null;
      allow create: if request.auth != null && request.resource.data.followerId == request.auth.uid;
      allow delete: if request.auth != null && resource.data.followerId == request.auth.uid;
    }
  }
}
```

3. Click **Publish**

## Test Mode vs Production Mode

- **Test Mode**: Cho phép đọc/ghi trong 30 ngày (chỉ dùng cho development)
- **Production Mode**: Cần Security Rules (khuyến nghị cho production)

Khuyến nghị: Dùng **Test Mode** cho development, sau đó chuyển sang **Production Mode** với Security Rules phù hợp.

