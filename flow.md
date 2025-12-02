# Friendzy - Flow Xây Dựng Dự Án

## GIAI ĐOẠN 1: SETUP CƠ BẢN & KIẾN TRÚC

### Bước 1.1: Cấu hình Firebase

- [x] Tích hợp Google Services plugin
- [x] Thêm file `google-services.json`
- [x] Cấu hình Firebase Auth dependency
- [x] Khởi tạo Firebase trong Application class
- [x] Cấu hình Firebase Storage cho upload ảnh/video (dependency đã thêm)
- [x] Cấu hình Firestore Database (với offline persistence)
- [x] Cấu hình Firebase Cloud Messaging (FCM) cho push notifications (dependency đã thêm)

### Bước 1.2: Thiết kế kiến trúc dữ liệu

- [x] Thiết kế Firestore collections:
  - `users` - Thông tin người dùng
  - `posts` - Bài viết
  - `comments` - Bình luận
  - `likes` - Lượt thích
  - `follows` - Quan hệ follow
  - `stories` - Stories/Reels
  - `messages` - Tin nhắn
  - `notifications` - Thông báo
  - `hashtags` - Hashtag trending
- [x] Thiết kế Storage structure:
  - `posts/{postId}/images/`
  - `posts/{postId}/videos/`
  - `users/{userId}/avatar/`
  - `stories/{userId}/{storyId}/`
  - `messages/{chatId}/media/`

**Xem chi tiết trong file `DATABASE_ARCHITECTURE.md`**

### Bước 1.3: Setup Project Structure

- [x] Tạo package structure:
  - `auth` - Authentication
  - `models` - Data models
  - `ui` - Activities, Fragments
  - `adapters` - RecyclerView adapters
  - `utils` - Utilities (image compression, etc.)
  - `repositories` - Data repositories
  - `services` - Background services
- [x] Setup Material Design theme
- [x] Cấu hình Dark Mode support

---

## GIAI ĐOẠN 2: AUTHENTICATION & USER MANAGEMENT

### Bước 2.1: Đăng ký / Đăng nhập

- [x] Tạo UI cho màn hình Login
- [x] Tạo UI cho màn hình Register
- [x] Implement Email/Password authentication
- [x] Implement Google Sign-In (cần cấu hình Web Client ID trong Firebase Console)
- [ ] Implement Facebook Login (optional - để sau)
- [ ] Implement OTP SMS (optional - để sau)
- [x] Xử lý validation form
- [x] Xử lý error handling

### Bước 2.2: Profile Management

- [x] Tạo màn hình Profile cá nhân
- [x] Hiển thị thông tin: avatar, username, bio
- [x] Upload và cập nhật avatar
- [x] Chỉnh sửa profile (username, bio, thông tin cơ bản)
- [x] Hiển thị danh sách bài viết của user
- [x] Hiển thị số lượng followers/following
- [x] Xem profile người khác

### Bước 2.3: Follow/Unfollow System

- [x] Implement logic follow/unfollow
- [x] Tạo màn hình danh sách followers
- [x] Tạo màn hình danh sách following
- [x] Cập nhật số lượng follow realtime
- [x] Gợi ý bạn bè (Friend Suggestions):
  - Dựa trên bạn bè chung (đã implement)
  - Dựa trên tương tác (cơ bản)
  - Dựa trên danh bạ (để sau - cần permission)

---

## GIAI ĐOẠN 3: CORE FEATURES - POSTS & FEED

### Bước 3.1: Tạo Bài Viết (Post)

- [x] Tạo màn hình Create Post
- [x] Chọn ảnh từ gallery hoặc chụp ảnh
- [x] Chọn video từ gallery
- [x] Resize/Compress ảnh trước upload
- [x] Compress video (bắt buộc) - Đã implement VideoUtils.compressVideo() với Transcoder library - **QUAN TRỌNG:** Video từ điện thoại thường ~200-500MB, sau compress chỉ còn ~10-20MB. Giảm 90-95% chi phí Firebase Storage và bandwidth!
- [x] Thêm caption/description
- [x] Thêm hashtag (#)
- [x] Tag bạn bè (mention) - Extract mention đã có, cần resolve username to userId
- [x] Upload lên Firebase Storage
- [x] Lưu metadata vào Firestore
- [x] Lưu draft bài viết (nếu user thoát app)

### Bước 3.2: Feed (Home)

- [x] Tạo màn hình Feed
- [x] Hiển thị bài viết của bạn bè - Đã filter theo following users
- [x] Implement pagination + lazy loading
- [x] Sắp xếp theo thời gian hoặc thuật toán - Sắp xếp theo createdAt DESC
- [x] Implement pull-to-refresh
- [x] Loading skeleton states - Đã tạo skeleton layout, có thể tích hợp sau
- [x] Cache feed để xem offline - Firestore offline persistence đã được enable
- [ ] Preload hình ảnh - Picasso đã có cache, có thể thêm explicit preload sau

### Bước 3.3: Tương Tác với Bài Viết

- [x] Like/Unlike bài viết - Đã implement trong HomeFragment với optimistic update và realtime sync. Đã sửa bug check liked posts khi reload (đặc biệt là posts của chính user).
- [x] Hiển thị số lượng likes - Đã hiển thị trong PostAdapter với format "X likes"
- [x] Comment bài viết:
  - [x] Tạo Comment model và CommentRepository - Đã có đầy đủ methods: getPostComments, getCommentReplies, addComment, deleteComment, likeComment, unlikeComment
  - [x] Tạo comment section trong post item - Comment section có thể expand/collapse ngay dưới bài viết, không cần mở Activity riêng
  - [x] Hiển thị danh sách comments - Đã hiển thị trong RecyclerView với CommentAdapter
  - [x] Post comment - Đã có input field và nút Post, tự động update comment count
  - [x] Reply comment - Đã implement đầy đủ với nested replies (nhiều cấp):
    - Reply mode với indicator hiển thị "Replying to @username"
    - Nút Cancel reply để hủy reply mode
    - Load và hiển thị replies khi click "View X replies"
    - Tự động update replyCount trong root comment (comment gốc)
    - Nested RecyclerView để hiển thị replies dưới comment gốc
    - **Hỗ trợ reply nhiều cấp**: Có thể reply bất kỳ comment nào (kể cả reply của reply)
    - Sử dụng rootCommentId để track comment gốc và group tất cả replies
    - Replies được indent để dễ phân biệt cấp độ
  - [x] Like/Unlike comment - Đã có trong CommentAdapter với optimistic update
  - [x] Firestore indexes - Đã tạo firestore.indexes.json với composite indexes cần thiết (postId+createdAt, parentCommentId+createdAt, userId+commentId)
- [x] Share bài viết - Đã implement với Android Share Intent, tự động update shareCount trong Firestore
- [x] Bookmark/Save posts - Đã implement savePost/unsavePost methods trong PostRepository. Đã tích hợp vào HomeFragment với optimistic update. Đã thêm isSaved vào Post model. Đã có SavedPostsFragment để xem saved posts.
- [x] Xem chi tiết bài viết - Đã tạo PostDetailActivity:
  - Click vào post image để xem chi tiết
  - Hiển thị post đầy đủ với tất cả comments
  - Comment input cố định ở bottom
  - Hỗ trợ reply và nested replies
  - Scroll để xem tất cả comments

### Bước 3.4: Edit & Delete Post

- [x] Chỉnh sửa description sau khi đăng - Đã implement với EditPostActivity, cho phép edit caption và thay đổi/xóa ảnh
- [x] Chỉnh sửa ảnh bài viết - Đã implement với khả năng:
  - Thay đổi ảnh (chọn ảnh mới từ gallery)
  - Xóa ảnh (chuyển thành text-only post)
  - Tự động compress ảnh mới trước khi upload
  - Tự động xóa ảnh cũ từ Storage khi thay đổi
- [x] Xóa bài viết - Đã implement với confirmation dialog, tự động xóa tất cả dữ liệu liên quan (images, videos, likes, comments, saved posts)
- [x] Xóa comment - Đã có trong CommentRepository.deleteComment(), có thể tích hợp UI sau nếu cần

---

## GIAI ĐOẠN 4: STORIES & REELS

### Bước 4.1: Stories Feature

- [ ] Tạo màn hình Stories
- [ ] Upload ảnh/video cho story
- [ ] Hiển thị stories ở đầu feed
- [ ] Story viewer (xem story)
- [ ] Auto-expire sau 24h
- [ ] Xem ai đã xem story

### Bước 4.2: Reels Feature

- [ ] Tạo màn hình Reels (vertical scroll)
- [ ] Upload video ngắn
- [ ] Play/pause video
- [ ] Tương tác (like, comment) trên Reels
- [ ] Share Reels

---

## GIAI ĐOẠN 5: SEARCH & DISCOVERY

### Bước 5.1: Tìm Kiếm

- [x] Tạo màn hình Search - SearchFragment với search bar và filter chips
- [x] Tìm kiếm người dùng (username, name) - Tìm kiếm theo username và displayName với startAt/endAt query
- [x] Tìm kiếm bài viết - Tìm kiếm trong caption của posts
- [x] Tìm kiếm hashtag - Tìm kiếm hashtags và hiển thị số lượng posts
- [x] Search suggestions - Hiển thị kết quả real-time khi gõ (500ms debounce)
- [x] Search history - Lưu và hiển thị lịch sử tìm kiếm, có thể xóa từng item hoặc clear all

**Chi tiết implementation:**
- **SearchRepository**: Các methods search users, posts, hashtags với Firestore queries
- **SearchResult Model**: Wrapper cho các loại kết quả (User, Post, Hashtag)
- **SearchHistory Model**: Lưu query, type, và timestamp
- **SearchResultAdapter**: Hiển thị kết quả với 3 loại ViewHolder (User, Post, Hashtag)
- **SearchHistoryAdapter**: Hiển thị lịch sử với icon theo type
- **Filter Chips**: All, Users, Posts, Hashtags để lọc kết quả
- **Real-time Search**: Debounce 500ms để tránh query quá nhiều
- **Navigation**: Click user → ProfileActivity, click post → PostDetailActivity, click hashtag → search posts với hashtag đó

### Bước 5.2: Explore/Trending

- [ ] Tạo màn hình Explore
- [ ] Hiển thị nội dung trending
- [ ] Hashtag trending
- [ ] Bài viết phổ biến
- [ ] Gợi ý nội dung dựa trên:
  - Tương tác
  - Hashtag
  - Bạn bè follow chung

---

## GIAI ĐOẠN 6: MESSAGING & CHAT

### Bước 6.1: Chat System

- [x] Tạo màn hình danh sách conversations - ConversationsActivity với real-time updates
- [x] Tạo màn hình chat 1-1 - ChatActivity với message bubbles
- [x] Gửi tin nhắn text - Đã implement với real-time sync
- [x] Gửi ảnh/video trong chat - Đã implement với upload to Firebase Storage
- [x] Real-time messaging với Firestore - Đã implement với ListenerRegistration
- [x] Typing indicator - Đã implement với real-time updates (3 seconds timeout)
- [x] Seen message (đã xem) - Đã có markMessageAsRead() và markConversationAsRead()
- [x] Trạng thái online/offline - Đã có updateOnlineStatus() method
- [x] Last seen - Đã có tracking trong User model và updateOnlineStatus()

### Bước 6.2: Push Notifications cho Chat

- [ ] Cấu hình FCM
- [ ] Gửi notification khi có tin nhắn mới
- [ ] Xử lý notification khi app đang chạy
- [ ] Xử lý notification khi app đóng

---

## GIAI ĐOẠN 7: NOTIFICATIONS

### Bước 7.1: Notification System

- [x] Tạo màn hình Notifications - NotificationsFragment với RecyclerView
- [x] Hiển thị các loại thông báo:
  - [x] Like bài viết - Tự động tạo khi like post
  - [x] Comment bài viết - Tự động tạo khi comment
  - [x] Reply comment - Tự động tạo khi reply
  - [x] Follow bạn - Tự động tạo khi follow
  - [x] Mention trong comment - Model đã có, có thể implement sau
  - [x] Tin nhắn mới - Infrastructure đã có
- [x] Real-time updates - Sử dụng Firestore listeners
- [x] Mark as read - Click vào notification tự động mark as read
- [x] Push notifications cho tất cả events - Infrastructure đã có (cần deploy Cloud Functions)
- [x] Đa ngôn ngữ - Hỗ trợ English và Tiếng Việt
- [x] Navigation - Click notification mở màn hình tương ứng (PostDetail, Profile, Chat)

**Xem chi tiết trong file `NOTIFICATION_SYSTEM_COMPLETE.md`**

---

## GIAI ĐOẠN 8: PRIVACY & SECURITY

### Bước 8.1: Quản Lý Quyền Riêng Tư

- [ ] Cài đặt privacy:
  - Ai xem được bài viết (Public/Private)
  - Ai follow được bạn
  - Ai xem được stories
- [ ] Block user
- [ ] Unblock user
- [ ] Report user
- [ ] Report bài viết

### Bước 8.2: Firestore Security Rules

- [ ] Viết Security Rules cho users:
  - User chỉ edit profile chính họ
  - User không thể chỉnh sửa dữ liệu người khác
- [ ] Security Rules cho posts:
  - Bài viết thuộc đúng userId
  - Chỉ owner mới edit/delete được
- [ ] Security Rules cho comments, likes
- [ ] Security Rules cho messages
- [ ] Test security rules

### Bước 8.3: Anti-Spam & Rate Limiting

- [ ] Rate limiting cho like/comment
- [ ] Chống spam bot:
  - Kiểm tra thời gian đăng ký
  - Giới hạn follow nhanh
  - Giới hạn số bài viết/ngày
- [ ] Multi-login detection
- [ ] Thông báo khi đăng nhập thiết bị khác

---

## GIAI ĐOẠN 9: ADMIN & MODERATION

### Bước 9.1: Admin Panel (Simple)

- [ ] Tạo màn hình Admin (chỉ admin mới vào được)
- [ ] Quản lý người dùng bị report
- [ ] Quản lý bài viết vi phạm
- [ ] Quản lý spam account
- [ ] Ban/Unban user
- [ ] Xóa bài viết vi phạm

---

## GIAI ĐOẠN 10: OPTIMIZATION & PERFORMANCE

### Bước 10.1: Image & Video Optimization

- [ ] Implement image compression:
  - Resize ảnh trước upload
  - Giảm chất lượng phù hợp
- [ ] Implement video compression:
  - Compress video bắt buộc
  - Giảm resolution nếu cần
- [ ] Lazy loading cho images
- [ ] Image caching
- [ ] Progressive image loading

### Bước 10.2: Performance Optimization

- [ ] Pagination cho tất cả danh sách
- [ ] Lazy loading cho RecyclerView
- [ ] Cache data offline (Firestore offline persistence)
- [ ] Optimize database queries
- [ ] Reduce unnecessary network calls
- [ ] Memory leak prevention

### Bước 10.3: UX Improvements

- [ ] Loading states (skeleton loaders)
- [ ] Error handling với user-friendly messages
- [ ] Empty states
- [ ] Smooth animations
- [ ] Pull-to-refresh
- [ ] Swipe gestures

---

## GIAI ĐOẠN 11: ANALYTICS & ADDITIONAL FEATURES

### Bước 11.1: User Analytics (Optional)

- [ ] Tạo màn hình Analytics cho user
- [ ] Thống kê lượt like
- [ ] Thống kê lượt comment
- [ ] Thống kê lượt follow
- [ ] Thống kê lượt view (cho stories/reels)

### Bước 11.2: Additional Features

- [ ] Verify badge (optional)
- [ ] Edit bài viết sau khi đăng
- [ ] Xem chi tiết người follow/following
- [ ] Advanced search filters

---

## GIAI ĐOẠN 12: TESTING & POLISH

### Bước 12.1: Testing

- [ ] Unit tests cho business logic
- [ ] Integration tests
- [ ] UI tests cho các màn hình chính
- [ ] Test trên nhiều thiết bị
- [ ] Test với network conditions khác nhau
- [ ] Test offline mode

### Bước 12.2: Final Polish

- [ ] Fix bugs
- [ ] Optimize performance
- [ ] Improve UI/UX
- [ ] Add animations
- [ ] Accessibility improvements
- [ ] Localization (nếu cần)

---

## GIAI ĐOẠN 13: DEPLOYMENT

### Bước 13.1: Pre-Launch

- [ ] Setup Firebase production environment
- [ ] Review và update Security Rules
- [ ] Setup monitoring (Firebase Analytics, Crashlytics)
- [ ] Prepare app store assets (screenshots, description)
- [ ] Beta testing

### Bước 13.2: Launch

- [ ] Build release APK/AAB
- [ ] Upload lên Google Play Store
- [ ] Monitor crashes và performance
- [ ] Collect user feedback

---

## LƯU Ý QUAN TRỌNG

1. **Security Rules**: Đây là phần CỰC KỲ quan trọng, không được bỏ qua. Nhiều app bị lộ dữ liệu vì quên phần này.

2. **Video Compression**: Bắt buộc phải compress video trước upload, nếu không Firebase Storage sẽ tốn rất nhiều chi phí.

3. **Pagination**: Luôn implement pagination cho mọi danh sách để app không bị lag.

4. **Offline Support**: Sử dụng Firestore offline persistence để user có thể xem một phần nội dung khi offline.

5. **Error Handling**: Luôn xử lý các trường hợp lỗi và hiển thị thông báo rõ ràng cho user.

6. **Testing**: Test kỹ trên nhiều thiết bị và điều kiện mạng khác nhau trước khi release.

---

## THỨ TỰ ƯU TIÊN

**Phase 1 (MVP - Minimum Viable Product):**

- Authentication
- Profile
- Create Post
- Feed
- Like/Comment
- Follow/Unfollow
- Basic Search

**Phase 2:**

- Stories
- Chat
- Notifications
- Explore/Trending

**Phase 3:**

- Reels
- Advanced features
- Admin panel
- Analytics

**Phase 4:**

- Polish & Optimization
- Security hardening
- Testing & Bug fixes
