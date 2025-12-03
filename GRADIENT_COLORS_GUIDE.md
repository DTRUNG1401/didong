# 🎨 Hướng Dẫn Sử Dụng Gradient Colors

## Tổng Quan
Ứng dụng đã được cập nhật với hệ thống màu gradient hiện đại và đẹp mắt hơn.

## 🌈 Bảng Màu Gradient

### 1. Primary Gradient (Hồng)
- **Màu**: Hồng nhạt → Hồng đậm
- **Sử dụng**: Buttons chính, messages đã gửi, FAB
- **Files**:
  - `gradient_primary.xml` - Gradient cơ bản
  - `gradient_primary_rounded.xml` - Gradient với góc bo tròn
  - `gradient_button_rounded.xml` - Button với ripple effect
  - `gradient_fab.xml` - Floating Action Button

### 2. Purple-Pink Gradient
- **Màu**: Tím → Hồng
- **Sử dụng**: Profile headers, special sections
- **File**: `gradient_purple_pink.xml`

### 3. Accent Gradient (Cam-Hồng)
- **Màu**: Hồng → Cam
- **Sử dụng**: Accent elements, highlights
- **File**: `gradient_accent.xml`

### 4. Status Gradients

#### Success (Xanh lá)
- **File**: `gradient_success.xml`
- **Sử dụng**: Thông báo thành công, online indicator

#### Warning (Cam)
- **File**: `gradient_warning.xml`
- **Sử dụng**: Cảnh báo

#### Error (Đỏ)
- **File**: `gradient_error.xml`
- **Sử dụng**: Lỗi, unread badges

## 📱 Gradient Đã Áp Dụng

### Messages
- ✅ `bg_message_sent.xml` - Tin nhắn đã gửi có gradient hồng
- ✅ `bg_send_button.xml` - Nút gửi có gradient

### Cards
- ✅ `bg_card_post.xml` - Card với shadow đẹp hơn
- ✅ `gradient_card_subtle.xml` - Card với gradient nhẹ

### Buttons & Icons
- ✅ `gradient_button_oval.xml` - Button tròn
- ✅ `gradient_like_button.xml` - Nút like với gradient
- ✅ `gradient_online_indicator.xml` - Chỉ báo online
- ✅ `gradient_unread_badge.xml` - Badge chưa đọc

### Headers
- ✅ `gradient_header.xml` - Header chung
- ✅ `gradient_chat_header.xml` - Header chat
- ✅ `gradient_profile_header.xml` - Header profile

## 🎨 Cách Sử Dụng

### Trong XML Layout
```xml
<!-- Button với gradient -->
<Button
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:background="@drawable/gradient_button_rounded"
    android:text="Click Me" />

<!-- Card với gradient nhẹ -->
<CardView
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:background="@drawable/gradient_card_subtle" />

<!-- FAB với gradient -->
<com.google.android.material.floatingactionbutton.FloatingActionButton
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:background="@drawable/gradient_fab" />
```

### Trong Code (Java)
```java
// Áp dụng gradient cho view
view.setBackground(ContextCompat.getDrawable(context, R.drawable.gradient_primary));

// Áp dụng gradient cho button
button.setBackground(ContextCompat.getDrawable(context, R.drawable.gradient_button_rounded));
```

## 🌙 Dark Mode Support
Tất cả gradient đều có phiên bản dark mode tương ứng trong thư mục `drawable-night/`

## 💡 Tips

1. **Góc Gradient**:
   - `45°` - Chéo nhẹ
   - `90°` - Dọc (top to bottom)
   - `135°` - Chéo mạnh
   - `180°` - Ngang (left to right)

2. **Khi Nào Dùng Gradient**:
   - ✅ Buttons chính
   - ✅ Headers
   - ✅ Cards quan trọng
   - ✅ Status indicators
   - ❌ Text backgrounds
   - ❌ Quá nhiều elements (tránh lộn xộn)

3. **Performance**:
   - Gradient được render bởi GPU, performance tốt
   - Tránh dùng quá nhiều gradient phức tạp trên cùng 1 màn hình

## 🎯 Màu Sắc Chính

### Light Mode
- Background: `#F5F7FA` (Xanh nhạt)
- Card: `#FFFFFF` (Trắng)
- Primary Gradient: `#FF6B9D → #C2185B`

### Dark Mode
- Background: `#0F0F0F` (Đen)
- Card: `#1A1A1A` (Xám đen)
- Gradient giữ nguyên màu sắc

## 📝 Cập Nhật Thêm

Để thêm gradient mới:

1. Tạo file trong `res/drawable/`
2. Định nghĩa màu trong `colors.xml`
3. Thêm phiên bản dark mode trong `drawable-night/` (nếu cần)
4. Cập nhật guide này

## 🚀 Kết Quả

- ✨ Giao diện hiện đại hơn
- 🎨 Màu sắc hài hòa
- 🌈 Gradient mượt mà
- 🌙 Dark mode đẹp
- 📱 Performance tốt
