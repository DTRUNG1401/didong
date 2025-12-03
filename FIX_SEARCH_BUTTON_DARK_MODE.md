# Fix Search Button Dark Mode

## Vấn đề
Nút tìm kiếm ở header vẫn có background màu trắng/xám nhạt khi ở dark mode.

## Nguyên nhân
Các drawable background đang sử dụng màu cố định thay vì màu động:

1. **bg_search_button.xml** - Màu cố định `#F5F5F5`
2. **bg_circle_white.xml** - Màu cố định `@android:color/white`
3. **bg_card_post.xml** - Màu cố định `@color/white`

## Giải pháp

### 1. Tạo thư mục drawable-night
Tạo thư mục `app/src/main/res/drawable-night/` để chứa drawable cho dark mode.

### 2. Tạo dark mode versions

#### bg_search_button.xml (Dark Mode)
```xml
<?xml version="1.0" encoding="utf-8"?>
<ripple xmlns:android="http://schemas.android.com/apk/res/android"
    android:color="#20FFFFFF">
    <item>
        <shape android:shape="oval">
            <solid android:color="#2C2C2C" />  <!-- Xám đậm -->
            <size
                android:width="40dp"
                android:height="40dp" />
        </shape>
    </item>
</ripple>
```

#### bg_circle_white.xml (Dark Mode)
```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="oval">
    <solid android:color="#2C2C2C" />  <!-- Xám đậm -->
    <stroke
        android:width="1dp"
        android:color="@color/divider" />
</shape>
```

#### bg_card_post.xml (Dark Mode)
```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <solid android:color="@color/card_background" />
    <corners android:radius="0dp" />
</shape>
```

### 3. Cập nhật Light Mode version
Cập nhật `bg_card_post.xml` để sử dụng màu động:
```xml
<solid android:color="@color/card_background" />
```
thay vì:
```xml
<solid android:color="@color/white" />
```

## Cấu trúc thư mục

```
app/src/main/res/
├── drawable/
│   ├── bg_search_button.xml        (Light Mode - #F5F5F5)
│   ├── bg_circle_white.xml         (Light Mode - white)
│   └── bg_card_post.xml            (Light Mode - card_background)
└── drawable-night/
    ├── bg_search_button.xml        (Dark Mode - #2C2C2C)
    ├── bg_circle_white.xml         (Dark Mode - #2C2C2C)
    └── bg_card_post.xml            (Dark Mode - card_background)
```

## Cách hoạt động

Android tự động chọn drawable phù hợp dựa trên theme:
- **Light Mode**: Sử dụng drawable từ `drawable/`
- **Dark Mode**: Sử dụng drawable từ `drawable-night/` (nếu có), nếu không thì fallback về `drawable/`

## Màu sắc

### Light Mode
- Search button: #F5F5F5 (Xám nhạt)
- Circle white: White
- Card background: White

### Dark Mode
- Search button: #2C2C2C (Xám đậm)
- Circle white: #2C2C2C (Xám đậm)
- Card background: #1E1E1E (từ @color/card_background)

## Test

1. Build và chạy app
2. Chuyển sang Dark Mode
3. Kiểm tra header:
   - ✅ Nút search có background xám đậm (#2C2C2C)
   - ✅ Icon search màu trắng, dễ nhìn
   - ✅ Ripple effect khi nhấn có màu trắng mờ

4. Chuyển về Light Mode:
   - ✅ Nút search có background xám nhạt (#F5F5F5)
   - ✅ Icon search màu đen, dễ nhìn
   - ✅ Ripple effect khi nhấn có màu đen mờ

## Files đã tạo/cập nhật

### Tạo mới:
1. `drawable-night/bg_search_button.xml`
2. `drawable-night/bg_circle_white.xml`
3. `drawable-night/bg_card_post.xml`

### Cập nhật:
1. `drawable/bg_card_post.xml` - Đổi từ `@color/white` sang `@color/card_background`

## Lưu ý

### Cách tạo drawable cho dark mode:
1. Tạo thư mục `drawable-night/`
2. Copy drawable cần thay đổi vào đó
3. Thay đổi màu sắc cho phù hợp với dark mode
4. Android sẽ tự động chọn version phù hợp

### Best practices:
- ✅ Sử dụng màu động (`@color/...`) khi có thể
- ✅ Tạo dark mode version cho drawable có màu cố định
- ✅ Sử dụng màu xám đậm (#2C2C2C, #1E1E1E) cho dark mode
- ✅ Đảm bảo contrast tốt giữa background và foreground

## Hoàn thành ✅

Nút search và các drawable khác giờ đã hoạt động đúng với cả Light và Dark mode!
