# Hướng dẫn cập nhật màu sắc cho Dark Mode

## Nguyên tắc thay thế màu

### Background Colors
- `#FFFFFF` hoặc `@color/white` → `@color/card_background`
- `#FAFAFA` hoặc `@color/background_light` → `@color/background`
- Các background cố định khác → `@color/surface`

### Text Colors
- `#212121` hoặc màu text đen → `@color/text_primary`
- `#757575` hoặc màu text xám → `@color/text_secondary`
- `#9E9E9E` hoặc màu text xám nhạt → `@color/text_tertiary`
- `#BDBDBD` hoặc hint text → `@color/text_hint`

### Divider & Border
- `#E0E0E0` hoặc màu border/divider → `@color/divider`

### Card Background
- `android:background="@color/white"` trong CardView → `app:cardBackgroundColor="@color/card_background"`
- `android:background="#FFFFFF"` → `android:background="@color/surface"`

## Màu sắc đã định nghĩa

### Light Mode (values/colors.xml)
```xml
<color name="background">#FAFAFA</color>
<color name="background_light">#FFFFFF</color>
<color name="card_background">#FFFFFF</color>
<color name="surface">#FFFFFF</color>
<color name="text_primary">#212121</color>
<color name="text_secondary">#757575</color>
<color name="text_tertiary">#9E9E9E</color>
<color name="text_hint">#BDBDBD</color>
<color name="divider">#E0E0E0</color>
```

### Dark Mode (values-night/colors.xml)
```xml
<color name="background">#121212</color>
<color name="background_light">#1E1E1E</color>
<color name="card_background">#1E1E1E</color>
<color name="surface">#1E1E1E</color>
<color name="text_primary">#FFFFFF</color>
<color name="text_secondary">#B0B0B0</color>
<color name="text_tertiary">#808080</color>
<color name="text_hint">#757575</color>
<color name="divider">#2C2C2C</color>
```

## Các layout cần cập nhật

### Đã cập nhật ✅
1. item_post.xml
2. fragment_home.xml
3. activity_main.xml

### Cần cập nhật 📝
1. fragment_create_post.xml
2. fragment_notifications.xml
3. fragment_search.xml
4. activity_chat.xml
5. activity_conversations.xml
6. activity_comments.xml
7. activity_profile.xml
8. activity_edit_profile.xml
9. activity_settings.xml
10. item_comment.xml
11. item_conversation.xml
12. item_message.xml
13. item_notification.xml
14. item_user.xml
15. layout_header.xml

## Lưu ý đặc biệt

### MaterialCardView
Thay vì dùng `android:background`, sử dụng:
```xml
app:cardBackgroundColor="@color/card_background"
```

### Toolbar
Toolbar với primary color không cần thay đổi:
```xml
android:background="?attr/colorPrimary"
```

### Input Fields
TextInputLayout và EditText:
```xml
android:textColor="@color/text_primary"
android:textColorHint="@color/text_hint"
```

### Icons
Icons nên sử dụng tint động:
```xml
app:tint="@color/text_primary"
```
hoặc
```xml
android:tint="@color/text_secondary"
```

## Kiểm tra sau khi cập nhật

1. Build project
2. Chạy app ở Light Mode → Kiểm tra giao diện
3. Chuyển sang Dark Mode → Kiểm tra giao diện
4. Kiểm tra các màn hình:
   - Trang chủ (Home)
   - Tìm kiếm (Search)
   - Tạo bài viết (Create Post)
   - Thông báo (Notifications)
   - Profile
   - Chat
   - Comments
   - Settings
