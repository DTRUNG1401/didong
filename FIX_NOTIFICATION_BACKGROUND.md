# Fix Notification Background - Dark Mode

## Vấn đề
Các notification items vẫn hiển thị background màu trắng khi ở dark mode.

## Nguyên nhân
Trong `NotificationAdapter.java`, khi notification đã được đọc (isRead = true), code đang set background color cố định là `android.R.color.white`:

```java
// Code cũ (SAI)
itemView.setBackgroundColor(itemView.getContext().getResources()
        .getColor(android.R.color.white, null));
```

## Giải pháp
Thay đổi để sử dụng màu động `R.color.background` thay vì màu cố định:

```java
// Code mới (ĐÚNG)
itemView.setBackgroundColor(itemView.getContext().getResources()
        .getColor(R.color.background, null));
```

## Chi tiết thay đổi

### File: `NotificationAdapter.java`

**Trước:**
```java
if (!notification.isRead()) {
    unreadIndicator.setVisibility(View.VISIBLE);
    itemView.setBackgroundColor(itemView.getContext().getResources()
            .getColor(R.color.notification_unread_bg, null));
} else {
    unreadIndicator.setVisibility(View.GONE);
    itemView.setBackgroundColor(itemView.getContext().getResources()
            .getColor(android.R.color.white, null));  // ❌ Màu cố định
}
```

**Sau:**
```java
if (!notification.isRead()) {
    unreadIndicator.setVisibility(View.VISIBLE);
    itemView.setBackgroundColor(itemView.getContext().getResources()
            .getColor(R.color.notification_unread_bg, null));
} else {
    unreadIndicator.setVisibility(View.GONE);
    itemView.setBackgroundColor(itemView.getContext().getResources()
            .getColor(R.color.background, null));  // ✅ Màu động
}
```

## Kết quả

### Light Mode
- Unread notifications: #F5F5F5 (xám nhạt)
- Read notifications: #FAFAFA (background)

### Dark Mode
- Unread notifications: #1E1E1E (xám đậm)
- Read notifications: #121212 (background đen)

## Test

1. Build và chạy app
2. Chuyển sang Dark Mode
3. Vào tab **Thông báo**
4. Kiểm tra:
   - ✅ Notifications đã đọc có background đen (#121212)
   - ✅ Notifications chưa đọc có background xám đậm (#1E1E1E)
   - ✅ Text hiển thị màu trắng, dễ đọc
   - ✅ Avatar và icons hiển thị rõ ràng

## Lưu ý

### Tránh sử dụng màu cố định
❌ **KHÔNG NÊN:**
```java
itemView.setBackgroundColor(Color.WHITE);
itemView.setBackgroundColor(0xFFFFFFFF);
itemView.setBackgroundColor(getResources().getColor(android.R.color.white));
```

✅ **NÊN:**
```java
itemView.setBackgroundColor(getResources().getColor(R.color.background));
itemView.setBackgroundColor(getResources().getColor(R.color.surface));
itemView.setBackgroundColor(getResources().getColor(R.color.card_background));
```

### Các màu động có sẵn
- `R.color.background` - Background chính
- `R.color.surface` - Surface/Card background
- `R.color.card_background` - Card background
- `R.color.text_primary` - Text chính
- `R.color.text_secondary` - Text phụ
- `R.color.divider` - Divider/Border
- `R.color.notification_unread_bg` - Background notification chưa đọc

## Hoàn thành ✅

Notification background giờ đã hoạt động đúng với cả Light và Dark mode!
