# Hướng Dẫn Insert Dữ Liệu Mẫu

## Cách Sử Dụng

### Cách 1: Sử dụng Activity (Khuyến nghị)

1. Mở ứng dụng và đăng nhập
2. Chạy lệnh sau từ Android Studio Terminal hoặc từ code:
   ```java
   Intent intent = new Intent(context, SampleDataActivity.class);
   startActivity(intent);
   ```
   
   Hoặc bạn có thể thêm một button tạm thời trong MainActivity:
   ```java
   // Trong MainActivity.onCreate(), thêm:
   findViewById(R.id.someView).setOnLongClickListener(v -> {
       Intent intent = new Intent(MainActivity.this, SampleDataActivity.class);
       startActivity(intent);
       return true;
   });
   ```

3. Trong SampleDataActivity, click vào button **"Tạo Dữ Liệu Mẫu"**
4. Đợi quá trình hoàn tất (có thể mất vài giây)
5. Dữ liệu sẽ được tạo trong Firestore

### Cách 2: Gọi trực tiếp từ code

Bạn có thể gọi trực tiếp từ bất kỳ Activity nào:

```java
import com.example.friendzy.utils.SampleDataGenerator;
import android.widget.Toast;

// Tạo dữ liệu
SampleDataGenerator.generateAllSampleData()
    .addOnSuccessListener(aVoid -> {
        Toast.makeText(context, "Dữ liệu mẫu đã được tạo thành công!", Toast.LENGTH_LONG).show();
    })
    .addOnFailureListener(e -> {
        Toast.makeText(context, "Lỗi: " + e.getMessage(), Toast.LENGTH_LONG).show();
    });
```

## Dữ Liệu Được Tạo

### Users (8 users)
- alice, bob_wilson, charlie_brown, diana_prince
- emma_stone, frank_sinatra, grace_kelly, henry_ford
- Mỗi user có: email, username, displayName, bio, avatarUrl

### Posts
- Mỗi user có 3-4 posts
- Tổng cộng khoảng 24-32 posts
- Mỗi post có: caption, imageUrl, hashtags, timestamps
- Images sử dụng Picsum Photos (placeholder service)

### Likes
- Mỗi post được like bởi 2-5 users ngẫu nhiên
- Không tính post owner

### Follows
- Mỗi user follow 2-4 users khác
- Follower/Following counts được tự động cập nhật

## Xóa Dữ Liệu Mẫu

Để xóa dữ liệu mẫu:

1. Mở SampleDataActivity
2. Click button **"Xóa Dữ Liệu Mẫu"**

Hoặc từ code:
```java
SampleDataGenerator.clearAllSampleData()
    .addOnSuccessListener(aVoid -> {
        Toast.makeText(context, "Đã xóa dữ liệu!", Toast.LENGTH_SHORT).show();
    });
```

## Lưu Ý

- Dữ liệu mẫu sẽ được tạo trong Firestore collections: `users`, `posts`, `likes`, `follows`
- User IDs được tạo cố định (user1, user2, ...) để dễ quản lý
- Images sử dụng placeholder services (Picsum, Pravatar) - không cần upload thật
- Quá trình tạo dữ liệu có thể mất 30-60 giây tùy vào kết nối internet
- Đảm bảo Firebase đã được cấu hình đúng và user đã đăng nhập

## Troubleshooting

### Lỗi "Permission denied"
- Đảm bảo Firestore Rules cho phép read/write
- Đảm bảo user đã đăng nhập

### Lỗi "Network error"
- Kiểm tra kết nối internet
- Kiểm tra Firebase connection

### Không thấy dữ liệu trong app
- Refresh app (pull to refresh)
- Kiểm tra Firestore Console để xác nhận dữ liệu đã được tạo














