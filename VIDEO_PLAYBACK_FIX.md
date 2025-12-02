# Sửa Logic Phát Video - Chỉ Phát 1 Video Tại Một Thời Điểm

## Vấn Đề
- Tất cả video trong khung hình đều phát cùng lúc
- Gây lãng phí tài nguyên và trải nghiệm người dùng kém

## Giải Pháp Đã Áp Dụng

### 1. PostAdapter - Quản Lý Video Đang Phát
**File**: `app/src/main/java/com/example/friendzy/adapters/PostAdapter.java`

**Thay đổi**:
- Thêm biến `currentlyPlayingHolder` để theo dõi video đang phát
- Thêm method `playVideo(PostViewHolder)` - dừng video cũ và phát video mới
- Thêm method `pauseCurrentVideo()` - dừng video đang phát
- Thêm method `getCurrentlyPlayingHolder()` - lấy holder đang phát

**Logic**:
```java
// Chỉ 1 video được phát tại một thời điểm
private PostViewHolder currentlyPlayingHolder = null;

public void playVideo(PostViewHolder holder) {
    // Dừng video đang phát
    if (currentlyPlayingHolder != null) {
        currentlyPlayingHolder.pauseVideo();
    }
    // Phát video mới
    currentlyPlayingHolder = holder;
    holder.playVideo();
}
```

### 2. PostViewHolder - Click để Chuyển Video
**Thay đổi**:
- Sửa `playerView.setOnClickListener()` để hỗ trợ chuyển video
- Thêm method `getVideoVisibilityPercentage()` để tính % hiển thị
- Sửa `checkAndPlayVideo()` để chỉ prepare video, không tự động phát

**Logic Click**:
```java
playerView.setOnClickListener(v -> {
    if (adapter.getCurrentlyPlayingHolder() == this) {
        // Video này đang phát -> toggle pause/play
        if (exoPlayer.isPlaying()) {
            pauseVideo();
        } else {
            playVideo();
        }
    } else {
        // Chuyển sang video này
        adapter.playVideo(this);
    }
});
```

### 3. HomeFragment - Phát Video Hiển Thị Nhiều Nhất
**File**: `app/src/main/java/com/example/friendzy/ui/home/HomeFragment.java`

**Thay đổi**:
- Sửa `handleVideoPlayback()` để tìm video hiển thị nhiều nhất (>= 50%)
- Chỉ phát video có visibility cao nhất
- Thêm `onPause()` và `onDestroyView()` để dừng video khi rời fragment

**Logic**:
```java
private void handleVideoPlayback(...) {
    // Tìm video hiển thị nhiều nhất
    PostViewHolder mostVisibleVideoHolder = null;
    int maxVisibility = 0;
    
    for (video in visibleVideos) {
        int visibility = video.getVideoVisibilityPercentage();
        if (visibility > maxVisibility && visibility >= 50%) {
            maxVisibility = visibility;
            mostVisibleVideoHolder = video;
        }
    }
    
    // Chỉ phát video hiển thị nhiều nhất
    if (mostVisibleVideoHolder != null) {
        postAdapter.playVideo(mostVisibleVideoHolder);
    } else {
        postAdapter.pauseCurrentVideo();
    }
}
```

## Kết Quả

### ✅ Chức Năng Mới
1. **Tự động phát video đầu tiên** khi scroll vào vùng nhìn thấy (>= 50%)
2. **Chỉ 1 video phát tại một thời điểm** - các video khác tự động dừng
3. **Click vào video khác** để chuyển phát
4. **Click vào video đang phát** để pause/resume
5. **Tự động dừng video** khi scroll ra khỏi vùng nhìn thấy
6. **Dừng video** khi rời fragment (onPause/onDestroyView)

### 🎯 Tối Ưu Hiệu Suất
- Giảm tải CPU/GPU (chỉ decode 1 video)
- Giảm băng thông mạng (không tải nhiều video cùng lúc)
- Tiết kiệm pin
- Trải nghiệm người dùng tốt hơn (giống Instagram/TikTok)

## Cách Sử Dụng

### Người Dùng
1. Scroll feed - video đầu tiên tự động phát
2. Scroll tiếp - video mới tự động phát, video cũ tự động dừng
3. Click vào video khác phía dưới - chuyển phát video đó
4. Click vào video đang phát - pause/resume

### Developer
Không cần thay đổi gì thêm. Logic tự động hoạt động trong:
- `HomeFragment` (feed chính)
- Bất kỳ fragment nào sử dụng `PostAdapter`

## Testing
1. ✅ Scroll feed với nhiều video - chỉ 1 video phát
2. ✅ Click vào video khác - video cũ dừng, video mới phát
3. ✅ Click vào video đang phát - pause/resume
4. ✅ Scroll ra khỏi màn hình - video tự động dừng
5. ✅ Chuyển tab/fragment - video tự động dừng
6. ✅ Quay lại fragment - video không tự động phát (đợi scroll)
