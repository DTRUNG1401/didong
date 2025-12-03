# Cập nhật Theme và Ngôn ngữ

## Tổng quan

Đã thực hiện các thay đổi sau để cải thiện trải nghiệm người dùng:

### 1. Thay đổi ngôn ngữ mặc định
- **Trước**: Ngôn ngữ mặc định là tiếng Anh (en)
- **Sau**: Ngôn ngữ mặc định là tiếng Việt (vi)
- **File thay đổi**: `app/src/main/java/com/example/friendzy/utils/LocaleHelper.java`

### 2. Thêm chức năng Dark/Light Mode

#### Các file mới được tạo:

1. **ThemeHelper.java** - Quản lý theme mode
   - Đường dẫn: `app/src/main/java/com/example/friendzy/utils/ThemeHelper.java`
   - Chức năng:
     - Lưu và lấy theme mode từ SharedPreferences
     - Áp dụng theme (System Default, Light Mode, Dark Mode)
     - Cung cấp tên hiển thị cho các theme mode

2. **ThemeSelectionActivity.java** - Màn hình chọn theme
   - Đường dẫn: `app/src/main/java/com/example/friendzy/ui/settings/ThemeSelectionActivity.java`
   - Chức năng:
     - Hiển thị 3 tùy chọn: Theo hệ thống, Sáng, Tối
     - Lưu và áp dụng theme ngay lập tức
     - Hiển thị theme hiện tại

3. **activity_theme_selection.xml** - Layout cho màn hình chọn theme
   - Đường dẫn: `app/src/main/res/layout/activity_theme_selection.xml`

#### Các file được cập nhật:

1. **strings.xml** (cả tiếng Anh và tiếng Việt)
   - Thêm các string resources cho theme:
     - `theme_selection_title`: Tiêu đề màn hình chọn theme
     - `theme_system`: Theo hệ thống
     - `theme_light`: Sáng / Light Mode
     - `theme_dark`: Tối / Dark Mode
     - `theme_current`: Hiện tại
     - `theme_changed`: Thông báo đã thay đổi theme
     - `settings_theme`: Giao diện
     - `settings_theme_desc`: Mô tả tùy chọn theme

2. **SettingsActivity.java**
   - Thêm tùy chọn "Giao diện" vào phần Account
   - Thêm method `openThemeSelection()` để mở màn hình chọn theme

3. **SettingsItem.java**
   - Thêm constant `ACTION_THEME = "theme"`

4. **MainActivity.java**
   - Áp dụng theme đã lưu khi khởi động app

5. **LoginActivity.java** và **RegisterActivity.java**
   - Áp dụng theme đã lưu khi khởi động

6. **FriendzyApplication.java**
   - Áp dụng theme đã lưu khi app khởi động (global)

7. **AndroidManifest.xml**
   - Đăng ký ThemeSelectionActivity

## Cách sử dụng

### Thay đổi ngôn ngữ:
1. Mở app
2. Vào Profile → Settings (biểu tượng bánh răng)
3. Chọn "Ngôn ngữ" / "Language"
4. Chọn ngôn ngữ mong muốn (English hoặc Tiếng Việt)

### Thay đổi theme:
1. Mở app
2. Vào Profile → Settings (biểu tượng bánh răng)
3. Chọn "Giao diện" / "Theme"
4. Chọn một trong ba tùy chọn:
   - **Theo hệ thống** / **System Default**: Theme sẽ tự động thay đổi theo cài đặt hệ thống
   - **Sáng** / **Light Mode**: Luôn sử dụng giao diện sáng
   - **Tối** / **Dark Mode**: Luôn sử dụng giao diện tối

## Kỹ thuật

### Theme Mode Values:
- `MODE_SYSTEM = 0`: Theo hệ thống (mặc định)
- `MODE_LIGHT = 1`: Light mode
- `MODE_DARK = 2`: Dark mode

### SharedPreferences:
- **Key**: `theme_mode`
- **Prefs Name**: `app_prefs`
- **Default**: `MODE_SYSTEM` (0)

### Theme Application:
Theme được áp dụng bằng cách sử dụng `AppCompatDelegate.setDefaultNightMode()`:
- `MODE_NIGHT_FOLLOW_SYSTEM`: Theo hệ thống
- `MODE_NIGHT_NO`: Light mode
- `MODE_NIGHT_YES`: Dark mode

## Lưu ý

1. **Theme được áp dụng ngay lập tức** - Không cần khởi động lại app
2. **Ngôn ngữ mặc định** - Khi cài đặt app lần đầu, ngôn ngữ mặc định sẽ là tiếng Việt
3. **Theme mặc định** - Khi cài đặt app lần đầu, theme sẽ theo cài đặt hệ thống
4. **Dark mode colors** - Các màu cho dark mode đã được định nghĩa trong `values-night/themes.xml`

## Testing

Để test các tính năng:

1. **Test ngôn ngữ mặc định**:
   - Xóa app và cài đặt lại
   - Mở app lần đầu → Giao diện sẽ hiển thị tiếng Việt

2. **Test theme switching**:
   - Vào Settings → Theme
   - Chọn Light Mode → Giao diện chuyển sang sáng
   - Chọn Dark Mode → Giao diện chuyển sang tối
   - Chọn System Default → Giao diện theo hệ thống

3. **Test theme persistence**:
   - Chọn một theme
   - Đóng app hoàn toàn
   - Mở lại app → Theme vẫn được giữ nguyên

4. **Test dark mode với system setting**:
   - Chọn "Theo hệ thống"
   - Thay đổi cài đặt dark mode trong hệ thống
   - App sẽ tự động thay đổi theo
