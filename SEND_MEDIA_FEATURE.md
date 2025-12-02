# Send Image/Video in Chat Feature

## ✨ Tính năng

### Gửi Ảnh/Video trong Chat
- ✅ Chọn ảnh từ gallery
- ✅ Chọn video từ gallery
- ✅ Upload lên Firebase Storage
- ✅ Gửi tin nhắn với ảnh/video
- ✅ Hiển thị ảnh/video trong chat
- ✅ Click để xem full screen (TODO)
- ✅ Play video (TODO)
- ✅ Upload progress indicator

## 🔧 Implementation

### 1. MessageRepository

**Upload Image:**
```java
public Task<String> uploadImage(Uri imageUri, String conversationId)
```
- Upload ảnh lên Firebase Storage
- Path: `messages/{conversationId}/chat_image_{timestamp}.jpg`
- Return: Download URL

**Upload Video:**
```java
public Task<String> uploadVideo(Uri videoUri, String conversationId)
```
- Upload video lên Firebase Storage
- Path: `messages/{conversationId}/chat_video_{timestamp}.mp4`
- Return: Download URL

**Send Image Message:**
```java
public Task<String> sendImageMessage(String conversationId, String receiverId, String imageUrl)
```
- Tạo message với type = IMAGE
- Set imageUrl
- Update conversation lastMessage = "📷 Photo"

**Send Video Message:**
```java
public Task<String> sendVideoMessage(String conversationId, String receiverId, String videoUrl)
```
- Tạo message với type = VIDEO
- Set videoUrl
- Update conversation lastMessage = "🎥 Video"

### 2. MessageAdapter

**View Types:**
- `VIEW_TYPE_TEXT` = 1 - Text messages
- `VIEW_TYPE_IMAGE` = 2 - Image messages
- `VIEW_TYPE_VIDEO` = 3 - Video messages

**ViewHolders:**
- `TextMessageViewHolder` - Hiển thị text messages
- `MediaMessageViewHolder` - Hiển thị image/video messages

**Click Listeners:**
```java
public interface OnMessageClickListener {
    void onImageClick(String imageUrl);
    void onVideoClick(String videoUrl);
}
```

### 3. ChatActivity

**Pick Image:**
```java
private void pickImage() {
    Intent intent = new Intent(Intent.ACTION_PICK);
    intent.setType("image/*");
    startActivityForResult(intent, PICK_IMAGE_REQUEST);
}
```

**Pick Video:**
```java
private void pickVideo() {
    Intent intent = new Intent(Intent.ACTION_PICK);
    intent.setType("video/*");
    startActivityForResult(intent, PICK_VIDEO_REQUEST);
}
```

**Send Image:**
```java
private void sendImageMessage(Uri imageUri) {
    // 1. Show upload progress
    // 2. Upload image to Storage
    // 3. Send image message with URL
    // 4. Hide upload progress
}
```

**Send Video:**
```java
private void sendVideoMessage(Uri videoUri) {
    // 1. Show upload progress
    // 2. Upload video to Storage
    // 3. Send video message with URL
    // 4. Hide upload progress
}
```

## 📱 UI Components

### Layouts

**item_message_media.xml:**
- Media container (240x180dp)
- ImageView for image/video thumbnail
- Play button overlay for videos
- Time label

**activity_chat.xml:**
- Attach button (ic_attach)
- Upload progress layout
- Progress bar + text

### Drawables

**ic_attach.xml:**
- Paperclip icon
- Used for attach button

**ic_play_circle.xml:**
- Play button icon
- Overlay on video thumbnails

## 🎯 User Flow

### Send Image

```
1. User clicks attach button
   ↓
2. Dialog shows: "Choose Image" or "Choose Video"
   ↓
3. User selects "Choose Image"
   ↓
4. Gallery opens
   ↓
5. User picks an image
   ↓
6. Upload progress shows "Uploading image..."
   ↓
7. Image uploads to Firebase Storage
   ↓
8. Image message sent to Firestore
   ↓
9. Upload progress hides
   ↓
10. Image appears in chat (real-time)
```

### Send Video

```
1. User clicks attach button
   ↓
2. Dialog shows: "Choose Image" or "Choose Video"
   ↓
3. User selects "Choose Video"
   ↓
4. Gallery opens
   ↓
5. User picks a video
   ↓
6. Upload progress shows "Uploading video..."
   ↓
7. Video uploads to Firebase Storage
   ↓
8. Video message sent to Firestore
   ↓
9. Upload progress hides
   ↓
10. Video thumbnail appears in chat with play button
```

### View Image

```
1. User clicks on image message
   ↓
2. onImageClick() triggered
   ↓
3. TODO: Open image in full screen viewer
```

### Play Video

```
1. User clicks on video message
   ↓
2. onVideoClick() triggered
   ↓
3. TODO: Open video player
```

## 🔥 Firebase Storage Structure

```
messages/
  ├── userId1_userId2/
  │   ├── chat_image_1234567890.jpg
  │   ├── chat_image_1234567891.jpg
  │   ├── chat_video_1234567892.mp4
  │   └── ...
  ├── userId3_userId4/
  │   └── ...
  └── ...
```

## 📊 Firestore Structure

### Message Document (Image)
```json
{
  "messageId": "msg123",
  "conversationId": "userId1_userId2",
  "senderId": "userId1",
  "senderName": "John Doe",
  "senderAvatarUrl": "https://...",
  "receiverId": "userId2",
  "text": null,
  "imageUrl": "https://firebasestorage.../chat_image_123.jpg",
  "videoUrl": null,
  "type": "IMAGE",
  "createdAt": Timestamp,
  "isRead": false,
  "isDeleted": false
}
```

### Message Document (Video)
```json
{
  "messageId": "msg124",
  "conversationId": "userId1_userId2",
  "senderId": "userId1",
  "senderName": "John Doe",
  "senderAvatarUrl": "https://...",
  "receiverId": "userId2",
  "text": null,
  "imageUrl": null,
  "videoUrl": "https://firebasestorage.../chat_video_123.mp4",
  "type": "VIDEO",
  "createdAt": Timestamp,
  "isRead": false,
  "isDeleted": false
}
```

## ⚙️ Configuration

### Image Size Limit
Không có limit trong code hiện tại. Có thể thêm:
```java
// Check file size before upload
long fileSizeInMB = fileSize / (1024 * 1024);
if (fileSizeInMB > 10) {
    Toast.makeText(this, "Image too large (max 10MB)", Toast.LENGTH_SHORT).show();
    return;
}
```

### Video Size Limit
Nên compress video trước khi upload:
```java
// TODO: Add video compression
// Use library like: https://github.com/natario1/Transcoder
```

### Media Dimensions
```xml
<!-- item_message_media.xml -->
<FrameLayout
    android:layout_width="240dp"
    android:layout_height="180dp">
```

## 🎨 UI Customization

### Media Container Size
```xml
<!-- Thay đổi kích thước media -->
<FrameLayout
    android:layout_width="280dp"    <!-- Width -->
    android:layout_height="210dp">  <!-- Height -->
```

### Play Button Size
```xml
<ImageView
    android:id="@+id/ivPlayButton"
    android:layout_width="64dp"     <!-- Larger -->
    android:layout_height="64dp" />
```

### Upload Progress Style
```xml
<TextView
    android:id="@+id/tvUploadProgress"
    android:textSize="16sp"         <!-- Larger text -->
    android:textColor="@color/primary" />  <!-- Different color -->
```

## 🐛 Troubleshooting

### Image không upload?

1. **Kiểm tra permissions:**
   ```xml
   <!-- AndroidManifest.xml -->
   <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
   ```

2. **Kiểm tra Firebase Storage rules:**
   ```javascript
   // storage.rules
   match /messages/{conversationId}/{fileName} {
     allow write: if request.auth != null;
     allow read: if request.auth != null;
   }
   ```

3. **Kiểm tra Logcat:**
   ```
   adb logcat | findstr "ChatActivity MessageRepository"
   ```

### Video không play?

1. **Video format không support:**
   - Android support: MP4, 3GP, WebM
   - Nên convert về MP4

2. **Video quá lớn:**
   - Nên compress trước khi upload
   - Limit: < 100MB

### Upload quá lâu?

1. **Compress image:**
   ```java
   // TODO: Add image compression
   // Use Compressor library
   ```

2. **Compress video:**
   ```java
   // TODO: Add video compression
   // Use Transcoder library
   ```

3. **Show progress percentage:**
   ```java
   uploadTask.addOnProgressListener(snapshot -> {
       double progress = (100.0 * snapshot.getBytesTransferred()) / snapshot.getTotalByteCount();
       tvUploadProgress.setText("Uploading: " + (int) progress + "%");
   });
   ```

## 🚀 Future Enhancements

### Có thể thêm:
- [ ] Image compression trước upload
- [ ] Video compression trước upload
- [ ] Upload progress percentage
- [ ] Cancel upload
- [ ] Image editor (crop, filter)
- [ ] Camera capture (take photo/video)
- [ ] Multiple images selection
- [ ] Image/video preview before send
- [ ] Full screen image viewer
- [ ] Video player with controls
- [ ] Download image/video
- [ ] Share image/video
- [ ] Delete media from Storage khi delete message
- [ ] Thumbnail generation for videos
- [ ] GIF support
- [ ] Sticker support

## 📝 Testing

### Test Send Image

**Device 1 (User A):**
1. Open chat with User B
2. Click attach button
3. Select "Choose Image"
4. Pick an image from gallery
5. ✅ Upload progress shows
6. ✅ Image uploads
7. ✅ Image message sent
8. ✅ Image appears in chat

**Device 2 (User B):**
1. ✅ Image message appears real-time
2. ✅ Image loads correctly
3. Click on image
4. ✅ onImageClick triggered

### Test Send Video

**Device 1 (User A):**
1. Open chat with User B
2. Click attach button
3. Select "Choose Video"
4. Pick a video from gallery
5. ✅ Upload progress shows
6. ✅ Video uploads
7. ✅ Video message sent
8. ✅ Video thumbnail appears with play button

**Device 2 (User B):**
1. ✅ Video message appears real-time
2. ✅ Play button visible
3. Click on video
4. ✅ onVideoClick triggered

## 📊 Performance

### Upload Speed
- Image (1-2MB): ~2-5 seconds
- Video (10-20MB): ~10-30 seconds
- Depends on network speed

### Storage Cost
- Firebase Storage: $0.026/GB/month
- Bandwidth: $0.12/GB
- Nên compress để giảm chi phí

### Best Practices
1. Compress images before upload
2. Compress videos before upload
3. Limit file size (images < 5MB, videos < 50MB)
4. Use CDN for faster loading
5. Cache images locally

## ✅ Checklist

- [x] Upload image to Storage
- [x] Upload video to Storage
- [x] Send image message
- [x] Send video message
- [x] Display image in chat
- [x] Display video in chat
- [x] Upload progress indicator
- [x] Click listeners
- [ ] Full screen image viewer (TODO)
- [ ] Video player (TODO)
- [ ] Image compression (TODO)
- [ ] Video compression (TODO)

---

**Status:** ✅ Core features implemented  
**Version:** 1.0.0  
**Date:** 2025-12-01
