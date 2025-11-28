# Hướng Dẫn Bật Firebase Storage

## Lỗi Gặp Phải

Khi upload avatar, bạn có thể gặp lỗi:

```
StorageException: Object does not exist at location.
Code: -13010 HttpResult: 404
The server has terminated the upload session
```

## Nguyên Nhân

Lỗi 404 thường xảy ra khi:

1. **Firebase Storage chưa được bật** trong Firebase Console
2. **Storage bucket chưa được tạo**
3. **Storage API chưa được enable** trong Google Cloud Console
4. **Storage Rules chưa được cấu hình** đúng

## Giải Pháp

### Bước 1: Bật Firebase Storage trong Firebase Console

1. Truy cập [Firebase Console](https://console.firebase.google.com/)
2. Chọn project **friendzy-68a48**
3. Vào **Storage** trong menu bên trái
4. Nếu chưa tạo Storage, click **Get started**
5. Chọn mode:
   - **Start in test mode** (cho development - cho phép read/write trong 30 ngày)
   - Hoặc **Start in production mode** (cần cấu hình Security Rules)
6. Chọn location cho Storage bucket (chọn gần nhất với bạn)
7. Click **Done**

### Bước 2: Bật Storage API trong Google Cloud Console

1. Truy cập [Google Cloud Console - APIs & Services](https://console.cloud.google.com/apis/library?project=friendzy-68a48)
2. Tìm kiếm "Cloud Storage API" hoặc "Firebase Storage API"
3. Click vào **Cloud Storage API** hoặc **Firebase Storage API**
4. Click **Enable**

Hoặc truy cập trực tiếp:

- Cloud Storage API: https://console.cloud.google.com/apis/library/storage-component.googleapis.com?project=friendzy-68a48
- Firebase Storage API: https://console.cloud.google.com/apis/library/firebasestorage.googleapis.com?project=friendzy-68a48

### Bước 3: Cấu hình Storage Rules

1. Vào **Storage** > **Rules** trong Firebase Console
2. Cập nhật rules cho development (test mode):

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    // Cho phép user đọc/ghi file của chính họ
    match /users/{userId}/{allPaths=**} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && request.auth.uid == userId;
    }

    // Cho phép user đọc/ghi posts của chính họ
    match /posts/{postId}/{allPaths=**} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && (
        // Check metadata first (faster) - userId is set in upload metadata
        request.resource.metadata.userId == request.auth.uid ||
        // Fallback to Firestore document check (for existing posts)
        firestore.get(/databases/(default)/documents/posts/$(postId)).data.userId == request.auth.uid
      );
    }

    // Cho phép user đọc/ghi stories của chính họ
    match /stories/{userId}/{allPaths=**} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && request.auth.uid == userId;
    }

    // Cho phép user đọc/ghi messages của chính họ
    match /messages/{chatId}/{allPaths=**} {
      allow read: if request.auth != null &&
        (request.auth.uid in resource.metadata.participants);
      allow write: if request.auth != null &&
        (request.auth.uid in request.resource.metadata.participants);
    }
  }
}
```

**Lưu ý cho Production:**

- Thay đổi rules phù hợp với yêu cầu bảo mật
- Không dùng test mode trong production

### Bước 4: Kiểm tra Storage Bucket

1. Vào **Storage** trong Firebase Console
2. Kiểm tra bucket name: `friendzy-68a48.firebasestorage.app`
3. Đảm bảo bucket đã được tạo và có thể truy cập

### Bước 5: Đợi vài phút

Sau khi bật Storage và API, đợi 2-5 phút để thay đổi được áp dụng.

### Bước 6: Test lại

1. Đóng app hoàn toàn
2. Mở lại app
3. Vào Profile > Edit Profile
4. Chọn avatar và upload

## Kiểm Tra Cấu Hình

### Kiểm tra google-services.json

Đảm bảo file `app/google-services.json` có:

```json
{
  "project_info": {
    "storage_bucket": "friendzy-68a48.firebasestorage.app"
  }
}
```

### Kiểm tra trong Code

Storage bucket sẽ được tự động lấy từ `google-services.json`. Code không cần cấu hình thêm.

## Troubleshooting

### Vẫn gặp lỗi 404 sau khi bật Storage

1. **Kiểm tra Storage bucket name:**

   - Vào Firebase Console > Storage
   - Xem bucket name có đúng không
   - So sánh với `google-services.json`

2. **Kiểm tra Storage Rules:**

   - Đảm bảo rules cho phép user hiện tại upload
   - Test với rules đơn giản:

   ```javascript
   rules_version = '2';
   service firebase.storage {
     match /b/{bucket}/o {
       match /{allPaths=**} {
         allow read, write: if request.auth != null;
       }
     }
   }
   ```

3. **Kiểm tra API đã enable:**

   - Vào Google Cloud Console > APIs & Services > Enabled APIs
   - Tìm "Cloud Storage API" hoặc "Firebase Storage API"
   - Đảm bảo đã được enable

4. **Kiểm tra network:**

   - Đảm bảo thiết bị có kết nối internet
   - Thử trên network khác

5. **Clear app data và thử lại:**
   - Settings > Apps > Friendzy > Clear Data
   - Hoặc uninstall và reinstall app

### Lỗi PERMISSION_DENIED

Nếu gặp lỗi PERMISSION_DENIED:

1. Kiểm tra Storage Rules
2. Đảm bảo user đã đăng nhập
3. Kiểm tra userId trong code có đúng không

## Lưu Ý

- **Test mode** chỉ hoạt động trong 30 ngày, sau đó cần cấu hình rules
- **Production** cần cấu hình rules chặt chẽ hơn
- **Storage bucket location** không thể thay đổi sau khi tạo
- **Storage có giới hạn** về dung lượng và bandwidth (xem trong Firebase Console)

## Tham Khảo

- [Firebase Storage Documentation](https://firebase.google.com/docs/storage)
- [Storage Security Rules](https://firebase.google.com/docs/storage/security)
- [Storage Pricing](https://firebase.google.com/pricing)
