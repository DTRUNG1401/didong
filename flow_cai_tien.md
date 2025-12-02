## Flow cải tiến hiệu năng video (post + chat)

### 1. Mục tiêu

- **Giảm thời gian chờ khi xem video** trong bài post và trong tin nhắn chat.
- **Giảm dung lượng video upload** để tiết kiệm băng thông và Firebase Storage.
- **Cải thiện trải nghiệm người dùng** bằng thumbnail và player mượt hơn.

---

### 2. Hiện trạng (tóm tắt)

- **Upload Post**
  - `PostRepository.uploadPostVideo(...)` upload file gốc lên Firebase Storage vào `posts/{postId}/videos/video.mp4`.
  - `VideoUtils.compressVideo(...)` đang bị vô hiệu hóa, không nén trước khi upload.
- **Upload Chat**
  - `MessageRepository.uploadVideo(...)` upload trực tiếp file gốc `chat_video_*.mp4`.
- **Hiển thị Post**
  - `PostAdapter` dùng `VideoView` play trực tiếp `post.videoUrl`, auto-play/loop khi item visible.
  - Không dùng thumbnail thật, không cache, không preload.
- **Hiển thị Chat**
  - `MessageAdapter` hiển thị placeholder cho video (`ImageLoader.loadVideoThumbnail` chỉ set icon).
  - Click mở `MediaViewerActivity` dùng `VideoView` với URL Firebase, không cache.

---

### 3. Lộ trình cải tiến

#### Bước 1: Bật lại nén video trước khi upload

- **Mục tiêu**: giảm dung lượng file video để upload nhanh hơn, play nhanh hơn.
- Việc cần làm:
  - Thêm lại dependency thư viện nén (Transcoder hoặc thay thế) vào `app/build.gradle`.
  - Cập nhật `VideoUtils.compressVideo(...)` để thực sự nén video (thay cho log warning/return null).
  - **Post**: bật lại `compressAndShowVideo()` trong `CreatePostFragment` và upload file đã nén qua `PostRepository.uploadPostVideo(...)`.
  - **Chat**: trước khi gọi `MessageRepository.uploadVideo(...)`, chạy `VideoUtils.compressVideo(...)` và upload file nén.

#### Bước 2: Thêm thumbnail video

- **Mục tiêu**: video “hiển thị ngay” với thumbnail nhẹ, video thật chỉ tải khi người dùng bấm.
- Việc cần làm:
  - Khi upload video (post/chat), sử dụng `MediaMetadataRetriever` lấy frame làm thumbnail, lưu ra file JPEG.
  - Upload thumbnail lên Storage (ví dụ: `posts/{postId}/videos/thumbnail.jpg` hoặc `messages/{conversationId}/thumbnails/...`).
  - Thêm field `videoThumbnailUrl`:
    - Model + Firestore cho `Post`.
    - Model + Firestore cho `Message`.
  - Sửa `ImageLoader.loadVideoThumbnail(...)` để load thumbnail thật bằng Picasso.
  - UI:
    - Feed post: hiển thị thumbnail + nút play, chỉ khởi tạo player khi người dùng bấm.
    - Chat: dùng thumbnail trong `item_message_media` thay vì placeholder tĩnh.

#### Bước 3: Chuyển sang ExoPlayer + cache (thay cho VideoView)

- **Mục tiêu**: play mượt hơn, hỗ trợ cache video trên disk để lần xem lại gần như tức thì.
- Việc cần làm:
  - Thêm dependency ExoPlayer (media3) vào `app/build.gradle`.
  - Tạo `VideoPlayerManager` (hoặc tương tự) quản lý:
    - `SimpleCache` dùng chung cho toàn app.
    - Khởi tạo `ExoPlayer` + `MediaSource` từ URL với cache.
  - Thay `VideoView` bằng `PlayerView`:
    - Trong layout post (`item_post.xml`).
    - Trong `MediaViewerActivity`.
  - Cập nhật `PostAdapter` và `MediaViewerActivity`:
    - Gán player vào `PlayerView`, quản lý vòng đời (prepare/play/pause/release).
    - Tự động pause/release khi item bị recycle hoặc Activity/Fragment bị destroy.

#### Bước 4 (nâng cao): Preload/prefetch video trong feed

- **Mục tiêu**: khi người dùng scroll đến bài viết, video đã được buffer trước nên mở gần như tức thì.
- Việc cần làm:
  - Thêm `RecyclerView.OnScrollListener` ở màn hình feed (ví dụ `HomeFragment`).
  - Khi item video sắp xuất hiện (ví dụ các vị trí tiếp theo), yêu cầu `VideoPlayerManager` chuẩn bị media (prefetch) nhưng chưa autoplay.
  - Tinh chỉnh để tránh preload quá nhiều gây tốn băng thông/bộ nhớ.

---

### 4. Thứ tự triển khai (dự kiến)

1. **Bật lại nén video** (Bước 1) – ưu tiên cao, ít thay đổi UI.
2. **Thêm thumbnail video** (Bước 2) – cải thiện UX thấy ngay.
3. **ExoPlayer + cache** (Bước 3) – thay đổi player, cần test kỹ.
4. **Preload video trong feed** (Bước 4, tùy chọn) – tối ưu nâng cao.

---

### 5. Ghi chú & kiểm thử

- Sau mỗi bước:
  - Build & chạy app, test upload + xem video cho cả **post** và **chat**.
  - Kiểm tra dung lượng file trên Firebase Storage, thời gian start play, mức sử dụng data.
- Ghi lại vấn đề phát sinh (nếu có) và cập nhật lại file `flow_cai_tien.md` cho phù hợp.
