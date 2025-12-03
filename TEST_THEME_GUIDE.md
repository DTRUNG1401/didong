# Hướng dẫn Test Theme Selection

## Chuẩn bị
1. Build và cài đặt app lên thiết bị/emulator
2. Đảm bảo app đang chạy

## Test Case 1: Chọn Light Mode

### Các bước:
1. Mở app
2. Vào **Profile** (tab cuối cùng ở bottom navigation)
3. Nhấn vào biểu tượng **Settings** (bánh răng) ở góc trên bên phải
4. Chọn **"Giao diện"** / **"Theme"**
5. Nhấn vào **"Sáng"** / **"Light Mode"**

### Kết quả mong đợi:
- ✅ RadioButton "Sáng" được chọn (có dấu tích)
- ✅ Giao diện chuyển sang màu sáng ngay lập tức
- ✅ Toast message "Đã thay đổi giao diện thành công" xuất hiện
- ✅ Text "Hiện tại: Sáng" hiển thị ở đầu màn hình

## Test Case 2: Chọn Dark Mode

### Các bước:
1. Từ màn hình Theme Selection
2. Nhấn vào **"Tối"** / **"Dark Mode"**

### Kết quả mong đợi:
- ✅ RadioButton "Tối" được chọn
- ✅ Giao diện chuyển sang màu tối ngay lập tức
- ✅ Toast message xuất hiện
- ✅ Text "Hiện tại: Tối" hiển thị

## Test Case 3: Chọn System Default

### Các bước:
1. Từ màn hình Theme Selection
2. Nhấn vào **"Theo hệ thống"** / **"System Default"**

### Kết quả mong đợi:
- ✅ RadioButton "Theo hệ thống" được chọn
- ✅ Giao diện theo cài đặt dark mode của hệ thống
- ✅ Toast message xuất hiện
- ✅ Text "Hiện tại: Theo hệ thống" hiển thị

## Test Case 4: Theme Persistence

### Các bước:
1. Chọn **Dark Mode**
2. Nhấn **Back** để quay lại Settings
3. Nhấn **Back** để quay lại Profile
4. **Đóng app hoàn toàn** (swipe away từ Recent Apps)
5. **Mở lại app**

### Kết quả mong đợi:
- ✅ App vẫn hiển thị Dark Mode
- ✅ Vào Settings → Giao diện, RadioButton "Tối" vẫn được chọn

## Test Case 5: System Theme Following

### Các bước:
1. Chọn **"Theo hệ thống"**
2. Thoát app
3. Vào **Settings** của thiết bị
4. Bật **Dark Mode** trong hệ thống
5. Mở lại app

### Kết quả mong đợi:
- ✅ App hiển thị Dark Mode

### Tiếp tục:
6. Tắt **Dark Mode** trong hệ thống
7. Mở lại app

### Kết quả mong đợi:
- ✅ App hiển thị Light Mode

## Test Case 6: Click vào cùng một RadioButton

### Các bước:
1. Chọn **Light Mode**
2. Nhấn lại vào **Light Mode** một lần nữa

### Kết quả mong đợi:
- ✅ Không có gì xảy ra (không có Toast message)
- ✅ RadioButton vẫn được chọn

## Troubleshooting

### Nếu theme không thay đổi:

1. **Kiểm tra SharedPreferences**:
   - Mở Device File Explorer trong Android Studio
   - Navigate to: `/data/data/com.example.friendzy/shared_prefs/`
   - Mở file `app_prefs.xml`
   - Kiểm tra có key `theme_mode` không
   - Giá trị: 0 (System), 1 (Light), 2 (Dark)

2. **Kiểm tra Logcat**:
   - Filter: `ThemeHelper` hoặc `ThemeSelection`
   - Xem có error nào không

3. **Clear app data**:
   - Settings → Apps → Friendzy → Storage → Clear Data
   - Mở lại app và test lại

### Nếu RadioButton không được chọn:

1. **Kiểm tra layout**:
   - Đảm bảo tất cả RadioButton nằm trong cùng một RadioGroup
   - Không có ViewGroup nào khác giữa RadioGroup và RadioButton

2. **Rebuild project**:
   - Build → Clean Project
   - Build → Rebuild Project

## Expected Behavior Summary

| Action | Light Mode | Dark Mode | System Default |
|--------|-----------|-----------|----------------|
| Background | Trắng/Sáng | Đen/Tối | Theo hệ thống |
| Text | Đen | Trắng | Theo hệ thống |
| Cards | Trắng | Xám đậm | Theo hệ thống |
| Status Bar | Sáng | Tối | Theo hệ thống |

## Notes

- Theme được áp dụng **ngay lập tức** bằng `AppCompatDelegate.setDefaultNightMode()`
- Không cần restart app
- Theme được lưu trong SharedPreferences với key `theme_mode`
- Mỗi Activity sẽ tự động apply theme khi khởi động nhờ `ThemeHelper.applySavedTheme()` trong `onCreate()`
