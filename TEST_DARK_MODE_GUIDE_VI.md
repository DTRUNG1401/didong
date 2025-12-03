# Hướng dẫn Test Dark Mode - Tiếng Việt

## Chuẩn bị
1. Build và cài đặt app
2. Đảm bảo app đang chạy

## Test 1: Chuyển sang Dark Mode

### Các bước:
1. Mở app (mặc định sẽ là Light Mode hoặc theo hệ thống)
2. Nhấn vào tab **Profile** (biểu tượng người dùng ở góc phải bottom navigation)
3. Nhấn vào biểu tượng **Settings** (bánh răng) ở góc trên bên phải
4. Chọn **"Giao diện"**
5. Chọn **"Tối"**

### Kết quả mong đợi:
- ✅ Giao diện chuyển sang màu tối ngay lập tức
- ✅ Background chuyển từ trắng/xám nhạt sang đen/xám đậm
- ✅ Text chuyển từ đen sang trắng
- ✅ Cards có background xám đậm (#1E1E1E)
- ✅ Toast message "Đã thay đổi giao diện thành công" xuất hiện

### Kiểm tra từng màn hình:

#### Trang chủ (Home)
- ✅ Background: Đen (#121212)
- ✅ Post cards: Xám đậm (#1E1E1E)
- ✅ Text: Trắng
- ✅ Icons: Trắng/Xám sáng
- ✅ Dividers: Xám đậm (#2C2C2C)

#### Header
- ✅ Background: Xám đậm (#1E1E1E)
- ✅ Logo "Friendzy": Trắng
- ✅ Search icon: Trắng

#### Bottom Navigation
- ✅ Background: Xám đậm (#1E1E1E)
- ✅ Icons: Trắng khi active, xám khi inactive

## Test 2: Kiểm tra các màn hình khác

### Tìm kiếm (Search)
1. Nhấn vào icon Search ở header hoặc tab Search
2. Kiểm tra:
   - ✅ Background: Đen
   - ✅ Search bar: Xám đậm
   - ✅ Text trong search: Trắng
   - ✅ Filter chips: Xám đậm
   - ✅ Results: Cards xám đậm

### Tạo bài viết (Create Post)
1. Nhấn vào tab **Create** (dấu +)
2. Kiểm tra:
   - ✅ Background: Đen
   - ✅ Cards: Xám đậm
   - ✅ Text: Trắng
   - ✅ Input fields: Xám đậm với text trắng
   - ✅ Buttons: Màu primary (hồng) giữ nguyên

### Thông báo (Notifications)
1. Nhấn vào tab **Notifications** (biểu tượng chuông)
2. Kiểm tra:
   - ✅ Background: Đen
   - ✅ Notification items: Xám đậm khi unread
   - ✅ Text: Trắng
   - ✅ Time: Xám sáng

### Profile
1. Nhấn vào tab **Profile**
2. Kiểm tra:
   - ✅ Background: Đen
   - ✅ Profile info card: Xám đậm
   - ✅ Text: Trắng
   - ✅ Stats: Trắng
   - ✅ Posts grid: Xám đậm

### Chat
1. Vào Profile → Nhấn vào một user → Message
2. Hoặc nhấn vào tab Chat
3. Kiểm tra:
   - ✅ Background: Đen
   - ✅ Message bubbles: Xám đậm
   - ✅ Text: Trắng
   - ✅ Input field: Xám đậm
   - ✅ Send button: Primary color

### Comments
1. Nhấn vào một post
2. Nhấn vào icon comment
3. Kiểm tra:
   - ✅ Background: Đen
   - ✅ Comment items: Xám đậm
   - ✅ Text: Trắng
   - ✅ Input field: Xám đậm

## Test 3: Chuyển về Light Mode

### Các bước:
1. Vào Settings → Giao diện
2. Chọn **"Sáng"**

### Kết quả mong đợi:
- ✅ Giao diện chuyển về màu sáng ngay lập tức
- ✅ Background: Trắng/Xám nhạt
- ✅ Text: Đen
- ✅ Cards: Trắng
- ✅ Toast message xuất hiện

## Test 4: Theo hệ thống (System Default)

### Các bước:
1. Vào Settings → Giao diện
2. Chọn **"Theo hệ thống"**
3. Thoát app
4. Vào Settings hệ thống → Display → Dark Mode
5. Bật Dark Mode
6. Mở lại app

### Kết quả mong đợi:
- ✅ App hiển thị Dark Mode

### Tiếp tục:
7. Tắt Dark Mode trong hệ thống
8. Mở lại app

### Kết quả mong đợi:
- ✅ App hiển thị Light Mode

## Test 5: Persistence (Lưu trạng thái)

### Các bước:
1. Chọn Dark Mode
2. Đóng app hoàn toàn (swipe away từ Recent Apps)
3. Mở lại app

### Kết quả mong đợi:
- ✅ App vẫn ở Dark Mode
- ✅ Không bị reset về Light Mode

## Test 6: Kiểm tra chi tiết màu sắc

### Dark Mode Colors:
| Element | Light Mode | Dark Mode |
|---------|-----------|-----------|
| Main Background | #FAFAFA (Xám nhạt) | #121212 (Đen) |
| Card Background | #FFFFFF (Trắng) | #1E1E1E (Xám đậm) |
| Surface | #FFFFFF (Trắng) | #1E1E1E (Xám đậm) |
| Text Primary | #212121 (Đen) | #FFFFFF (Trắng) |
| Text Secondary | #757575 (Xám) | #B0B0B0 (Xám sáng) |
| Text Tertiary | #9E9E9E (Xám nhạt) | #808080 (Xám) |
| Divider | #E0E0E0 (Xám nhạt) | #2C2C2C (Xám đậm) |
| Primary Color | #E91E63 (Hồng) | #E91E63 (Hồng - giữ nguyên) |

## Test 7: Kiểm tra các component đặc biệt

### Posts
1. Scroll qua các posts ở Home
2. Kiểm tra:
   - ✅ Avatar: Hiển thị đúng
   - ✅ Username: Trắng
   - ✅ Post image: Hiển thị đúng
   - ✅ Like/Comment/Share icons: Trắng
   - ✅ Caption: Trắng
   - ✅ Time: Xám sáng

### Input Fields
1. Thử nhập text ở Create Post
2. Thử nhập comment
3. Thử nhập message
4. Kiểm tra:
   - ✅ Background: Xám đậm
   - ✅ Text: Trắng khi nhập
   - ✅ Hint text: Xám
   - ✅ Cursor: Hiển thị rõ

### Buttons
1. Kiểm tra các buttons:
   - ✅ Primary buttons: Màu hồng (#E91E63)
   - ✅ Text buttons: Text trắng
   - ✅ Icon buttons: Icons trắng

### Dialogs & Modals
1. Thử mở các dialogs (logout, delete post, etc.)
2. Kiểm tra:
   - ✅ Background: Xám đậm
   - ✅ Text: Trắng
   - ✅ Buttons: Đúng màu

## Troubleshooting

### Nếu một số màn hình không đổi màu:

1. **Kiểm tra layout file**:
   - Đảm bảo sử dụng `@color/background` thay vì `#FFFFFF`
   - Đảm bảo sử dụng `@color/text_primary` thay vì màu cố định

2. **Clean & Rebuild**:
   ```
   Build → Clean Project
   Build → Rebuild Project
   ```

3. **Reinstall app**:
   - Uninstall app
   - Build và install lại

### Nếu màu sắc không đúng:

1. Kiểm tra file `values-night/colors.xml` đã được tạo
2. Kiểm tra file `values-night/themes.xml` đã được cập nhật
3. Sync Gradle files

### Nếu theme không được lưu:

1. Kiểm tra SharedPreferences:
   - Device File Explorer → `/data/data/com.example.friendzy/shared_prefs/`
   - Mở `app_prefs.xml`
   - Kiểm tra có key `theme_mode` không

2. Kiểm tra ThemeHelper:
   - Đảm bảo `saveThemeMode()` được gọi
   - Đảm bảo `applySavedTheme()` được gọi trong `onCreate()`

## Kết luận

Sau khi test tất cả các màn hình và tính năng:
- ✅ Dark mode hoạt động đúng trên tất cả màn hình
- ✅ Màu sắc nhất quán và dễ đọc
- ✅ Chuyển đổi mượt mà
- ✅ Lưu trạng thái đúng
- ✅ Hỗ trợ System Default

**Dark mode đã sẵn sàng sử dụng!** 🎉
