# Sửa Lag Khi Scroll Video - Performance Fix

## Vấn Đề
App vẫn bị lag khi scroll qua video mặc dù đã tắt auto-play.

## Nguyên Nhân
1. **handleVideoPlayback()** vẫn chạy mỗi khi scroll
2. **prefetchVideo()** đang tạo ExoPlayer trong background
3. RecyclerView chưa được tối ưu đầy đủ

## Giải Pháp

### 1. Xóa/Comment Methods Không Cần Thiết

Trong `HomeFragment.java`, tìm và **XÓA HOẶC COMMENT** 2 methods sau:

```java
// XÓA METHOD NÀY (dòng ~635-695)
private void handleVideoPlayback(LinearLayoutManager layoutManager, int firstVisible, int visibleCount) {
    // ... toàn bộ code bên trong
}

// XÓA METHOD NÀY (dòng ~697-728)
private void prefetchVideo(android.content.Context context, Uri uri) {
    // ... toàn bộ code bên trong
}
```

### 2. Đã Tối Ưu RecyclerView

Code đã được update với các optimizations:

```java
// Performance optimizations
rvPosts.setHasFixedSize(true); // Items have fixed size
rvPosts.setItemViewCacheSize(20); // Cache more items
rvPosts.setDrawingCacheEnabled(true);
rvPosts.setDrawingCacheQuality(View.DRAWING_CACHE_QUALITY_HIGH);
```

### 3. Tối Ưu Picasso (Nếu Vẫn Lag)

Thêm vào Application class hoặc MainActivity.onCreate():

```java
// Tối ưu Picasso
Picasso picasso = new Picasso.Builder(context)
    .memoryCache(new LruCache(24000)) // 24MB cache
    .indicatorsEnabled(false) // Tắt debug indicators
    .loggingEnabled(false) // Tắt logging
    .build();
Picasso.setSingletonInstance(picasso);
```

## Kết Quả Mong Đợi

✅ **Scroll mượt mà** - Không còn lag khi lướt qua video
✅ **RAM thấp** - Không tạo ExoPlayer không cần thiết
✅ **CPU thấp** - Không check video visibility liên tục
✅ **Battery tốt** - Tiết kiệm pin hơn

## Checklist

- [ ] Xóa/comment method `handleVideoPlayback()`
- [ ] Xóa/comment method `prefetchVideo()`
- [ ] Verify RecyclerView optimizations đã có
- [ ] Test scroll performance
- [ ] Verify video vẫn play được khi click

## Test

1. **Scroll nhanh** qua nhiều posts có video → Phải mượt
2. **Click play button** → Video phải play bình thường
3. **Memory usage** → Phải thấp hơn trước
4. **CPU usage** → Phải thấp khi scroll

## Lưu Ý

- Video CHỈ play khi user click vào thumbnail hoặc play button
- Không có auto-play, không có prefetch
- Thumbnail được load bằng Picasso (nhẹ và có cache)
- RecyclerView được tối ưu với cache và drawing cache

## Nếu Vẫn Lag

1. **Giảm item cache**: `setItemViewCacheSize(10)` thay vì 20
2. **Tắt drawing cache**: Comment dòng `setDrawingCacheEnabled(true)`
3. **Resize thumbnail**: Thêm `.resize(800, 450)` vào Picasso load
4. **Check memory leak**: Dùng Android Profiler để check

## Code Mẫu Resize Thumbnail

Trong PostAdapter, thay đổi load thumbnail:

```java
Picasso.get()
    .load(post.getVideoThumbnailUrl())
    .resize(800, 450) // Resize để nhẹ hơn
    .centerCrop()
    .placeholder(R.drawable.ic_launcher_foreground)
    .error(R.drawable.ic_launcher_foreground)
    .into(ivPostImage);
```

Điều này sẽ giảm memory usage và tăng performance đáng kể!
