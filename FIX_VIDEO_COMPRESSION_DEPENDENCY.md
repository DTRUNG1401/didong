# Hướng Dẫn Sửa Lỗi Video Compression Dependency

## Vấn Đề

Gradle không thể tải thư viện Transcoder từ JitPack:
```
Could not find com.github.natario1:Transcoder:0.14.9
```

## Giải Pháp

### Cách 1: Sử dụng commit hash (Khuyến nghị)

Thay vì dùng tag version, sử dụng commit hash từ GitHub:

1. Truy cập: https://github.com/natario1/Transcoder/releases
2. Tìm release tag `v0.14.7` hoặc `v0.14.9`
3. Copy commit hash (7 ký tự đầu)
4. Sửa trong `app/build.gradle`:

```gradle
implementation 'com.github.natario1:Transcoder:COMMIT_HASH' // Thay COMMIT_HASH bằng commit hash thực tế
```

### Cách 2: Tạm thời comment Video Compression

Nếu cần build app ngay, có thể tạm thời comment phần video compression:

1. Trong `app/build.gradle`, comment dòng:
```gradle
// implementation 'com.github.natario1:Transcoder:0.14.7'
```

2. Trong `CreatePostFragment.java`, comment phần compress video:
```java
// if (isVideo) {
//     compressAndShowVideo();
// } else {
//     compressAndShowImage();
// }
```

Thay bằng:
```java
if (isVideo) {
    showVideoPreview(); // Tạm thời không compress
} else {
    compressAndShowImage();
}
```

3. Trong `VideoUtils.java`, tạm thời return null cho compressVideo():
```java
public static Future<Void> compressVideo(...) {
    Log.w(TAG, "Video compression temporarily disabled");
    if (listener != null) {
        listener.onCompressionFailed(new Exception("Video compression not available"));
    }
    return null;
}
```

### Cách 3: Sử dụng thư viện khác

Thay Transcoder bằng thư viện khác như Mp4Composer:

1. Sửa `app/build.gradle`:
```gradle
implementation 'com.github.MasayukiSuda:Mp4Composer-android:v0.5.1'
```

2. Sửa code trong `VideoUtils.java` để dùng API của Mp4Composer

### Cách 4: Implement bằng MediaCodec Native

Không cần thư viện bên ngoài, implement compression bằng MediaCodec API có sẵn trong Android.

## Kiểm Tra JitPack

Để kiểm tra xem repository có sẵn trên JitPack:

1. Truy cập: https://jitpack.io/#natario1/Transcoder
2. Xem các version/tag có sẵn
3. Chọn version và copy dependency string

## Sync Gradle

Sau khi sửa, sync lại project:
- Android Studio: File > Sync Project with Gradle Files
- Hoặc: `./gradlew --refresh-dependencies`

## Lưu Ý

- **Video compression là BẮT BUỘC** cho production để tiết kiệm chi phí Firebase Storage
- Nếu tạm thời bỏ qua, nhớ implement lại trước khi deploy
- Test kỹ video compression với nhiều video khác nhau

