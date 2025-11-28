# Hướng dẫn Deploy Firestore Indexes

## Cách 1: Tạo Index trực tiếp trong Firebase Console (Khuyến nghị - Nhanh nhất)

1. Mở link này trong trình duyệt:
   ```
   https://console.firebase.google.com/v1/r/project/friendzy-68a48/firestore/indexes?create_composite=Ckxwcm9qZWN0cy9mcmllbmR6eS02OGE0OC9kYXRhYmFzZXMvKGRlZmF1bHQpL2NvbGxlY3Rpb25Hcm91cHMvcG9zdHMvaW5kZXhlcy9fEAEaCgoGdXNlcklkEAEaDQoJY3JlYXRlZEF0EAIaDAoIX19uYW1lX18QAg
   ```

2. Click nút **"Create Index"** trong Firebase Console

3. Đợi index được tạo (có thể mất 2-5 phút)

4. Kiểm tra trạng thái trong Firebase Console: **Firestore Database > Indexes**
   - Khi trạng thái là **"Enabled"**, index đã sẵn sàng sử dụng

5. Mở lại app và thử lại

## Cách 2: Deploy bằng Firebase CLI

### Bước 1: Login vào Firebase

Mở **Command Prompt** (cmd.exe) hoặc **PowerShell với quyền Admin** và chạy:

```bash
firebase login
```

Nếu gặp lỗi execution policy trong PowerShell, mở **Command Prompt** (cmd.exe) thay vì PowerShell.

### Bước 2: Chọn project

```bash
firebase use friendzy-68a48
```

### Bước 3: Deploy indexes

```bash
firebase deploy --only firestore:indexes
```

Hoặc chạy file batch:
```bash
deploy-indexes.bat
```

## Indexes đã được cấu hình

File `firestore.indexes.json` đã chứa các indexes sau:

1. **follows collection**:
   - `followingId` (ASCENDING) + `createdAt` (DESCENDING)
   - `followerId` (ASCENDING) + `createdAt` (DESCENDING)

2. **posts collection**:
   - `userId` (ASCENDING) + `createdAt` (DESCENDING) ← **Index này cần thiết cho ProfileActivity**

3. **savedPosts collection**:
   - `userId` (ASCENDING) + `createdAt` (DESCENDING) ← **Index này cần thiết cho SavedPostsFragment**

## Lưu ý

- Indexes có thể mất vài phút để được tạo và deploy
- Bạn có thể kiểm tra trạng thái index trong Firebase Console: **Firestore Database > Indexes**
- Nếu thấy lỗi về index, click vào link trong error log để tạo index trực tiếp

## Nếu gặp lỗi PowerShell Execution Policy

Nếu gặp lỗi:
```
running scripts is disabled on this system
```

Giải pháp:

1. **Dùng Command Prompt (cmd.exe)** thay vì PowerShell

2. **Hoặc** chạy PowerShell với quyền Admin và chạy:
   ```powershell
   Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser
   ```

3. **Hoặc** chạy lệnh firebase bằng cách chỉ định đường dẫn đầy đủ:
   ```cmd
   npm list -g firebase-tools
   ```

