# Debug Theme Selection

## Vấn đề
Không thể chọn theme, luôn mặc định là "Theo hệ thống"

## Các thay đổi đã thực hiện

### 1. Sửa Layout
**Vấn đề**: RadioButton nằm trong MaterialCardView riêng biệt, khiến RadioGroup không thể quản lý chúng.

**Giải pháp**: Di chuyển tất cả RadioButton vào cùng một RadioGroup, bên trong một MaterialCardView duy nhất.

### 2. Sửa Event Handling
**Vấn đề**: RadioGroup.OnCheckedChangeListener có thể không hoạt động đúng.

**Giải pháp**: Sử dụng OnClickListener trực tiếp cho từng RadioButton.

### 3. Thêm Validation
Kiểm tra xem theme đã được chọn có khác với theme hiện tại không trước khi áp dụng.

## Cách test

1. **Mở app và vào Settings → Giao diện**
2. **Chọn "Sáng"**:
   - RadioButton "Sáng" phải được chọn
   - Giao diện phải chuyển sang light mode ngay lập tức
   - Toast message "Đã thay đổi giao diện thành công" xuất hiện
   
3. **Chọn "Tối"**:
   - RadioButton "Tối" phải được chọn
   - Giao diện phải chuyển sang dark mode ngay lập tức
   - Toast message xuất hiện
   
4. **Chọn "Theo hệ thống"**:
   - RadioButton "Theo hệ thống" phải được chọn
   - Giao diện phải theo cài đặt hệ thống
   - Toast message xuất hiện

5. **Đóng app và mở lại**:
   - Theme đã chọn phải được giữ nguyên
   - Vào Settings → Giao diện để kiểm tra RadioButton đúng đã được chọn

## Kiểm tra SharedPreferences

Để kiểm tra xem theme có được lưu đúng không:

1. Chọn một theme
2. Sử dụng Android Studio Device File Explorer
3. Mở `/data/data/com.example.friendzy/shared_prefs/app_prefs.xml`
4. Kiểm tra key `theme_mode`:
   - `0` = System Default
   - `1` = Light Mode
   - `2` = Dark Mode

## Code Changes

### ThemeSelectionActivity.java
- Thay đổi từ `RadioGroup.OnCheckedChangeListener` sang `OnClickListener` cho từng RadioButton
- Thêm validation để tránh apply theme không cần thiết
- Loại bỏ việc update `tvCurrentTheme` trong `applyThemeMode()` vì nó sẽ tự động update khi activity recreate

### activity_theme_selection.xml
- Di chuyển tất cả RadioButton vào cùng một RadioGroup
- Đặt RadioGroup trong một MaterialCardView duy nhất
- Thêm divider giữa các RadioButton để UI đẹp hơn
