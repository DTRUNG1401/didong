# Hướng Dẫn Test Hệ Thống Notifications

## Chuẩn Bị

1. **Cần 2 tài khoản test**:
   - User A (tài khoản chính để nhận notifications)
   - User B (tài khoản phụ để tạo actions)

2. **Cần 2 thiết bị hoặc emulators**:
   - Thiết bị 1: Đăng nhập User A
   - Thiết bị 2: Đăng nhập User B

## Test Cases

### 1. Test LIKE Notification

**Bước thực hiện**:
1. User A đăng 1 bài viết (có ảnh hoặc text)
2. User B vào Home feed, tìm bài viết của User A
3. User B click nút Like (❤️)
4. User A mở tab Notifications (icon chuông)

**Kết quả mong đợi**:
- ✅ Notification xuất hiện: "User B liked your post" (EN) hoặc "User B đã thích bài viết của bạn" (VI)
- ✅ Có chấm xanh bên trái (unread indicator)
- ✅ Background màu xám nhạt (#F5F5F5)
- ✅ Hiển thị avatar của User B
- ✅ Hiển thị thời gian (just now, 1m ago, etc.)

**Test navigation**:
- Click vào notification → Mở PostDetailActivity với bài viết đó

**Test mark as read**:
- Sau khi click, notification không còn chấm xanh
- Background chuyển sang màu trắng

---

### 2. Test COMMENT Notification

**Bước thực hiện**:
1. User A đăng 1 bài viết
2. User B comment vào bài viết: "Nice post!"
3. User A mở tab Notifications

**Kết quả mong đợi**:
- ✅ Notification: "User B commented on your post" / "User B đã bình luận về bài viết của bạn"
- ✅ Có unread indicator
- ✅ Click → Mở PostDetailActivity, scroll đến comment section

---

### 3. Test REPLY Notification

**Bước thực hiện**:
1. User A đăng bài viết
2. User A comment: "What do you think?"
3. User B reply comment của User A: "I think it's great!"
4. User A mở tab Notifications

**Kết quả mong đợi**:
- ✅ Notification: "User B replied to your comment" / "User B đã trả lời bình luận của bạn"
- ✅ Click → Mở PostDetailActivity với comment và reply

---

### 4. Test FOLLOW Notification

**Bước thực hiện**:
1. User B vào profile của User A
2. User B click nút "Follow"
3. User A mở tab Notifications

**Kết quả mong đợi**:
- ✅ Notification: "User B started following you" / "User B đã bắt đầu theo dõi bạn"
- ✅ Click → Mở ProfileActivity của User B

---

### 5. Test Real-time Updates

**Bước thực hiện**:
1. User A mở tab Notifications và để màn hình đó
2. User B thực hiện action (like, comment, follow)
3. Quan sát màn hình User A

**Kết quả mong đợi**:
- ✅ Notification xuất hiện ngay lập tức (không cần pull-to-refresh)
- ✅ Không có delay quá 2-3 giây

---

### 6. Test Pull-to-Refresh

**Bước thực hiện**:
1. User A mở tab Notifications
2. Kéo xuống từ đầu danh sách (pull down)
3. Thả tay ra

**Kết quả mong đợi**:
- ✅ Loading indicator xuất hiện
- ✅ Danh sách notifications được refresh
- ✅ Loading indicator biến mất

---

### 7. Test Empty State

**Bước thực hiện**:
1. Tạo user mới (chưa có notifications)
2. Mở tab Notifications

**Kết quả mong đợi**:
- ✅ Hiển thị empty state: "No notifications yet" / "Chưa có thông báo"
- ✅ Không có crash hoặc lỗi

---

### 8. Test Đa Ngôn Ngữ

**Bước thực hiện**:
1. User A mở Settings → Language
2. Chọn "Tiếng Việt"
3. Restart app
4. User B tạo notification (like, comment, follow)
5. User A mở tab Notifications

**Kết quả mong đợi**:
- ✅ Tất cả text hiển thị bằng tiếng Việt
- ✅ Format đúng: "[Tên] đã thích bài viết của bạn"

**Test ngược lại**:
1. Đổi về English
2. Restart app
3. Kiểm tra notifications hiển thị bằng tiếng Anh

---

### 9. Test Multiple Notifications

**Bước thực hiện**:
1. User B thực hiện nhiều actions:
   - Like 3 bài viết của User A
   - Comment 2 bài viết
   - Follow User A
2. User A mở tab Notifications

**Kết quả mong đợi**:
- ✅ Tất cả 6 notifications hiển thị
- ✅ Sắp xếp theo thời gian (mới nhất trước)
- ✅ Scroll mượt mà

---

### 10. Test Không Tạo Notification Cho Chính Mình

**Bước thực hiện**:
1. User A like bài viết của chính mình
2. User A comment vào bài viết của chính mình
3. User A mở tab Notifications

**Kết quả mong đợi**:
- ✅ KHÔNG có notification nào được tạo
- ✅ Không có notification "You liked your post"

---

## Test Edge Cases

### 11. Test Offline Mode

**Bước thực hiện**:
1. User A mở tab Notifications (có internet)
2. Tắt internet/wifi
3. User B tạo notification
4. User A pull-to-refresh
5. Bật lại internet

**Kết quả mong đợi**:
- ✅ Khi offline: Hiển thị notifications đã cache
- ✅ Khi online lại: Notifications mới xuất hiện

---

### 12. Test Performance với Nhiều Notifications

**Bước thực hiện**:
1. Tạo 50+ notifications (có thể dùng script hoặc manual)
2. User A mở tab Notifications
3. Scroll lên xuống

**Kết quả mong đợi**:
- ✅ Load nhanh (< 2 giây)
- ✅ Scroll mượt mà, không lag
- ✅ Không có memory leak

---

### 13. Test Avatar Loading

**Bước thực hiện**:
1. User B chưa có avatar (default avatar)
2. User B like bài viết của User A
3. User A mở tab Notifications

**Kết quả mong đợi**:
- ✅ Hiển thị default avatar (ic_launcher_foreground)
- ✅ Không có crash

**Test với avatar**:
1. User B upload avatar
2. User B comment bài viết của User A
3. User A mở tab Notifications

**Kết quả mong đợi**:
- ✅ Hiển thị avatar của User B
- ✅ Avatar load nhanh với Picasso cache

---

## Checklist Tổng Hợp

### Functionality
- [ ] LIKE notification hoạt động
- [ ] COMMENT notification hoạt động
- [ ] REPLY notification hoạt động
- [ ] FOLLOW notification hoạt động
- [ ] Real-time updates hoạt động
- [ ] Mark as read hoạt động
- [ ] Navigation đến đúng màn hình
- [ ] Pull-to-refresh hoạt động
- [ ] Empty state hiển thị đúng

### UI/UX
- [ ] Unread indicator (chấm xanh) hiển thị
- [ ] Background color khác nhau (read/unread)
- [ ] Avatar hiển thị đúng
- [ ] Time format đúng (just now, 5m ago, etc.)
- [ ] Text hiển thị đầy đủ, không bị cắt
- [ ] Scroll mượt mà

### Đa Ngôn Ngữ
- [ ] Tiếng Anh hiển thị đúng
- [ ] Tiếng Việt hiển thị đúng
- [ ] Chuyển đổi ngôn ngữ hoạt động

### Edge Cases
- [ ] Không tạo notification cho chính mình
- [ ] Offline mode hoạt động
- [ ] Performance tốt với nhiều notifications
- [ ] Avatar loading (có/không có avatar)

---

## Lỗi Thường Gặp

### 1. Notifications không xuất hiện

**Nguyên nhân**:
- Firestore indexes chưa được deploy
- Firestore rules không cho phép read/write
- Listener chưa được register

**Giải pháp**:
```bash
# Deploy indexes
firebase deploy --only firestore:indexes

# Kiểm tra rules
firebase firestore:rules:get

# Kiểm tra code
- Listener có được register trong onCreateView()?
- Listener có được remove trong onDestroyView()?
```

### 2. Real-time không hoạt động

**Nguyên nhân**:
- Network không ổn định
- Listener bị remove sớm

**Giải pháp**:
- Kiểm tra network connection
- Đảm bảo listener được register đúng lifecycle

### 3. Crash khi click notification

**Nguyên nhân**:
- referenceId null hoặc empty
- Activity không tồn tại

**Giải pháp**:
- Kiểm tra null/empty trước khi navigate
- Đảm bảo Activity được declare trong AndroidManifest.xml

---

## Kết Luận

Sau khi test tất cả các cases trên, hệ thống notifications đã sẵn sàng để sử dụng trong production.

Nếu gặp lỗi, tham khảo file `NOTIFICATION_SYSTEM_COMPLETE.md` phần Troubleshooting.
