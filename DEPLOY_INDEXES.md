# Hướng dẫn Deploy Firestore Indexes

## Cách 1: Tạo Index trực tiếp trong Firebase Console (Khuyến nghị)

1. Mở link trong error log:

   ```
   https://console.firebase.google.com/v1/r/project/friendzy-68a48/firestore/indexes?create_composite=...
   ```

2. Click nút "Create Index" trong Firebase Console

3. Đợi index được tạo (có thể mất vài phút)

## Cách 2: Deploy bằng Firebase CLI

1. Cài đặt Firebase CLI (nếu chưa có):

   ```bash
   npm install -g firebase-tools
   ```

2. Login vào Firebase:

   ```bash
   firebase login
   ```

3. Deploy indexes:
   ```bash
   firebase deploy --only firestore:indexes
   ```

## Indexes cần thiết

File `firestore.indexes.json` đã được tạo với các index sau:

1. **follows collection**:

   - `followingId` (ASCENDING) + `createdAt` (DESCENDING) - cho getFollowers()
   - `followerId` (ASCENDING) + `createdAt` (DESCENDING) - cho getFollowing()

2. **posts collection**:

   - `userId` (ASCENDING) + `createdAt` (DESCENDING) - cho getUserPosts() trong ProfileActivity

3. **savedPosts collection**:
   - `userId` (ASCENDING) + `createdAt` (DESCENDING) - cho getSavedPosts() trong SavedPostsFragment

Sau khi index được tạo, các query sẽ hoạt động bình thường.

## Lưu ý

- Indexes có thể mất vài phút để được tạo và deploy
- Bạn có thể kiểm tra trạng thái index trong Firebase Console: **Firestore Database > Indexes**
- Nếu thấy lỗi về index, click vào link trong error log để tạo index trực tiếp
