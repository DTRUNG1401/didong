# Hướng Dẫn Video Compression

## Video Compression là gì?

**Video Compression** là quá trình giảm kích thước file video bằng cách:
- Giảm resolution (độ phân giải): 4K → 1080p hoặc 720p
- Giảm bitrate (tốc độ bit): 10 Mbps → 2-5 Mbps
- Giảm framerate (khung hình/giây): 60fps → 30fps (nếu cần)
- Sử dụng codec hiệu quả hơn: H.264/H.265

**Mục tiêu:** Giữ chất lượng video vừa đủ để xem nhưng giảm đáng kể kích thước file.

---

## Tại sao Video Compression là BẮT BUỘC?

### 1. 💰 Chi phí Firebase Storage

#### Ví dụ thực tế:

**Video từ điện thoại (4K, 1 phút):**
- File gốc: ~200-500 MB
- Sau khi compress: ~10-20 MB
- **Giảm 90-95% dung lượng!**

#### Tính toán chi phí:

**Nếu KHÔNG compress (100 video):**
```
100 video × 300 MB = 30 GB

Chi phí Firebase Storage (tham khảo):
- Storage: 30 GB × $0.026/GB/tháng = $0.78/tháng
- Download: 30 GB × $0.12/GB (1000 lượt xem) = $3.6

TỔNG: ~$4.38/tháng chỉ cho 100 video
```

**Nếu CÓ compress (100 video, giảm 90%):**
```
100 video × 30 MB = 3 GB

Chi phí Firebase Storage:
- Storage: 3 GB × $0.026/GB/tháng = $0.078/tháng
- Download: 3 GB × $0.12/GB = $0.36

TỔNG: ~$0.44/tháng

→ TIẾT KIỆM: ~$4/tháng (90% chi phí!)
```

#### Khi app có nhiều user:

- 1,000 video không compress: ~$44/tháng
- 1,000 video có compress: ~$4.4/tháng
- **Tiết kiệm: ~$40/tháng (tương đương ~$480/năm!)**

### 2. 🚀 Tốc độ Upload/Download

- **Upload:** Video 500MB mất 5-10 phút (tùy mạng) → 20MB chỉ mất 20-30 giây
- **Download:** Người dùng tải nhanh hơn, tiết kiệm dữ liệu 4G/5G
- **Trải nghiệm:** Video load ngay, không bị lag

### 3. 📱 Tiết kiệm Dữ Liệu cho User

- User upload video 500MB tốn ~500MB dữ liệu 4G/5G
- Nếu compress còn 20MB → chỉ tốn 20MB dữ liệu
- **Tiết kiệm 96% dữ liệu!**

### 4. 💾 Dung Lượng Thiết Bị

- App cache video để xem lại
- Video compress chiếm ít dung lượng hơn
- User có thể xem nhiều video hơn trong cache

---

## So Sánh: Ảnh vs Video

| Loại Media | File Gốc | Sau Compress | Giảm |
|------------|----------|--------------|------|
| **Ảnh** | 5-10 MB | 500 KB - 1 MB | ~90% |
| **Video** | 200-500 MB | 10-20 MB | ~95% |

→ Video lớn hơn ảnh rất nhiều, nên compression càng quan trọng!

---

## Cách Implement Video Compression

### 1. Sử dụng MediaCodec (Native Android)

**Ưu điểm:**
- Hiệu năng cao
- Không cần thư viện bên ngoài
- Hỗ trợ tốt trên Android

**Nhược điểm:**
- Code phức tạp hơn
- Cần xử lý nhiều edge cases

### 2. Sử dụng FFmpeg (Thư viện bên ngoài)

**Ưu điểm:**
- Code đơn giản hơn
- Nhiều options compression
- Hỗ trợ nhiều format

**Nhược điểm:**
- APK size lớn hơn
- Cần thêm dependency

### 3. Sử dụng Thư viện Android (Recommend)

Các thư viện phổ biến:
- **VideoCompressor** (github.com/natario1/Transcoder)
- **Compressor** (github.com/zetbaitsu/Compressor)

---

## Thông Số Compression Đề Xuất

### Cho Video Post (Instagram/TikTok style):

```java
// Resolution: 1080p (1920x1080) hoặc 720p (1280x720)
int targetWidth = 1080;
int targetHeight = 1920; // Portrait

// Bitrate: 2-5 Mbps (tùy chất lượng)
int bitrate = 3000000; // 3 Mbps

// Framerate: 30fps
int framerate = 30;

// Codec: H.264
String codec = "h264";
```

### Cho Video Story/Reel (ngắn hơn):

```java
// Resolution: 720p
int targetWidth = 720;
int targetHeight = 1280;

// Bitrate: 2-3 Mbps
int bitrate = 2000000; // 2 Mbps

// Framerate: 30fps
int framerate = 30;
```

---

## Khi Nào Nên Compress?

✅ **NÊN compress khi:**
- Video > 10MB
- Resolution > 720p
- Bitrate > 5 Mbps
- Duration > 30 giây

❌ **KHÔNG CẦN compress khi:**
- Video < 5MB (đã nhỏ sẵn)
- Đã được compress từ app khác

---

## Lưu Ý Khi Implement

1. **Show Progress:** Compression mất thời gian, hiển thị progress bar
2. **Background Thread:** Compress trong background thread, không block UI
3. **Error Handling:** Xử lý lỗi khi compress thất bại
4. **Cancel Option:** Cho phép user cancel nếu mất quá nhiều thời gian
5. **Quality vs Size:** Cân nhắc giữa chất lượng và kích thước file

---

## Ví Dụ Code

```java
public class VideoUtils {
    
    public static File compressVideo(String inputPath, int targetWidth, int targetHeight, int bitrate) {
        // TODO: Implement video compression
        // Sử dụng MediaCodec hoặc thư viện compression
        
        File outputFile = new File(/* output path */);
        
        // Compress video với các thông số trên
        // ...
        
        return outputFile;
    }
}
```

---

## Checklist Implementation

- [ ] Chọn phương pháp compression (MediaCodec/FFmpeg/Library)
- [ ] Định nghĩa thông số compression (resolution, bitrate, framerate)
- [ ] Implement compress function trong `VideoUtils.java`
- [ ] Tích hợp vào `CreatePostFragment.java`
- [ ] Show progress bar khi compressing
- [ ] Handle errors và edge cases
- [ ] Test trên nhiều thiết bị và video khác nhau
- [ ] Đo kích thước file trước/sau compression

---

## Tài Liệu Tham Khảo

- [Android MediaCodec Documentation](https://developer.android.com/reference/android/media/MediaCodec)
- [Firebase Storage Pricing](https://firebase.google.com/pricing)
- [Video Compression Best Practices](https://developer.android.com/training/transcoding)

---

## Kết Luận

**Video Compression là BẮT BUỘC vì:**
1. 💰 Tiết kiệm 90-95% chi phí Firebase Storage
2. 🚀 Tăng tốc upload/download 10x
3. 📱 Tiết kiệm 95% dữ liệu 4G/5G cho user
4. 💾 Tiết kiệm dung lượng cache
5. ✨ Trải nghiệm tốt hơn cho user

**KHÔNG BAO GIỜ** upload video gốc từ điện thoại lên Firebase Storage mà không compress!

