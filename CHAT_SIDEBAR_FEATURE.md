# Tính năng Sidebar Chat - Hướng dẫn

## Tổng quan
Đã thêm sidebar bên phải vào trang chat với các chức năng quản lý cuộc trò chuyện.

## Các thay đổi

### 1. Layout (activity_chat.xml)
- Thêm `DrawerLayout` làm root layout
- Thêm nút cài đặt (Settings) trên toolbar
- Thêm `NavigationView` bên phải với các chức năng:
  - Header hiển thị avatar, tên và trạng thái người dùng
  - Xem hồ sơ (View Profile)
  - Tìm kiếm trong chat (Search in Chat) - Coming soon
  - Thư viện media (Media Gallery) - Coming soon
  - Tắt/Bật thông báo (Mute Notifications)
  - Xóa cuộc trò chuyện (Clear Chat)
  - Chặn người dùng (Block User)

### 2. ChatActivity.java
- Thêm `DrawerLayout` để quản lý sidebar
- Thêm các view cho sidebar
- Thêm `UserRepository` để load thông tin người dùng
- Thêm phương thức `setupSidebar()` để xử lý các sự kiện
- Thêm phương thức `loadOtherUserProfile()` để load thông tin người dùng
- Thêm phương thức `clearChat()` để xóa tin nhắn
- Thêm phương thức `blockUser()` để chặn người dùng
- Override `onBackPressed()` để đóng sidebar khi nhấn nút back

### 3. MessageRepository.java
- Thêm phương thức `clearConversation()` để xóa tất cả tin nhắn trong cuộc trò chuyện

### 4. Resources
- Thêm các icon mới:
  - `ic_settings.xml` - Icon cài đặt
  - `ic_gallery.xml` - Icon thư viện
  - `ic_notifications_off.xml` - Icon tắt thông báo
  - `ic_block.xml` - Icon chặn
  
- Thêm strings mới (cả tiếng Anh và tiếng Việt):
  - `chat_settings` - Cài đặt Chat
  - `view_profile` - Xem hồ sơ
  - `search_in_chat` - Tìm kiếm trong Chat
  - `media_gallery` - Thư viện Media
  - `mute_notifications` - Tắt thông báo
  - `clear_chat` - Xóa cuộc trò chuyện
  - `block_user` - Chặn người dùng
  - `online` - Trực tuyến
  - `offline` - Ngoại tuyến
  - `clear_chat_confirmation` - Xác nhận xóa chat
  - `block_user_confirmation` - Xác nhận chặn người dùng
  - `chat_cleared` - Đã xóa chat
  - `user_blocked` - Đã chặn người dùng
  - `feature_coming_soon` - Tính năng sắp ra mắt

### 5. Dependencies
- Thêm Glide library vào `build.gradle` để load avatar

## Cách sử dụng

### Mở Sidebar
1. Vào trang chat với bất kỳ người dùng nào
2. Nhấn vào icon cài đặt (⚙️) ở góc trên bên phải
3. Sidebar sẽ trượt ra từ bên phải

### Các chức năng

#### Xem hồ sơ
- Nhấn vào "Xem hồ sơ" để mở trang profile của người dùng

#### Tắt/Bật thông báo
- Bật/tắt switch để tắt/bật thông báo cho cuộc trò chuyện này
- Trạng thái sẽ được lưu (TODO: cần implement lưu vào SharedPreferences hoặc Firestore)

#### Xóa cuộc trò chuyện
- Nhấn vào "Xóa cuộc trò chuyện"
- Xác nhận trong dialog
- Tất cả tin nhắn sẽ bị xóa

#### Chặn người dùng
- Nhấn vào "Chặn người dùng"
- Xác nhận trong dialog
- Người dùng sẽ bị chặn và trang chat sẽ đóng

### Đóng Sidebar
- Nhấn vào nút back
- Hoặc nhấn vào bất kỳ đâu bên ngoài sidebar
- Hoặc nhấn lại vào icon cài đặt

## Tính năng sắp ra mắt
- Tìm kiếm tin nhắn trong cuộc trò chuyện
- Xem thư viện media (ảnh, video) đã gửi
- Hiển thị trạng thái online/offline thực tế
- Lưu trạng thái mute notifications
- Chức năng block user hoàn chỉnh

## Ghi chú kỹ thuật
- Sử dụng `DrawerLayout` với `GravityCompat.END` để sidebar mở từ bên phải
- Sử dụng Glide để load avatar với placeholder
- Sử dụng Material Design components cho UI nhất quán
- Xử lý back button để đóng sidebar trước khi thoát activity
