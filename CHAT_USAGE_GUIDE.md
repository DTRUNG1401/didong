# Chat System - Hướng Dẫn Sử Dụng

## Cách Tạo Conversation Mới

### 1. Từ Profile của User Khác

**Bước 1:** Vào profile của bất kỳ user nào
- Từ Home feed, click vào username hoặc avatar
- Hoặc từ Search, tìm và click vào user

**Bước 2:** Click nút "Message"
- Nút "Message" xuất hiện bên cạnh nút "Follow/Unfollow"
- Chỉ hiển thị khi xem profile người khác (không hiển thị trên profile của mình)

**Bước 3:** Gửi tin nhắn đầu tiên
- ChatActivity sẽ mở
- Conversation tự động được tạo khi gửi message đầu tiên
- Không cần follow user để nhắn tin

### 2. Từ Conversations List

**Bước 1:** Mở Conversations
- Click vào icon "Chat" trong bottom navigation

**Bước 2:** Xem danh sách conversations
- Hiển thị tất cả conversations đã có
- Mỗi item hiển thị: avatar, username, last message, time
- Real-time updates

**Bước 3:** Click vào conversation để tiếp tục chat

## Tính Năng

### ✅ Đã Implement

1. **Message Button trong Profile**
   - Hiển thị khi xem profile người khác
   - Không cần follow để nhắn tin
   - Mở trực tiếp ChatActivity

2. **Conversations List**
   - Danh sách tất cả conversations
   - Real-time updates
   - Hiển thị last message và time
   - Pull to refresh

3. **Chat 1-1**
   - Gửi tin nhắn text
   - Message bubbles (sent/received)
   - Real-time messaging
   - Auto-scroll to bottom
   - Mark as read

4. **Auto-create Conversation**
   - Conversation tự động tạo khi gửi message đầu tiên
   - Không cần tạo conversation trước

### ❌ Chưa Implement

1. **New Conversation Button**
   - Nút "+" trong ConversationsActivity để tạo conversation mới
   - Search users để chat

2. **Group Chat**
   - Chat nhóm với nhiều người

3. **Media Messages**
   - Gửi ảnh/video trong chat

4. **Typing Indicator**
   - Hiển thị "typing..."

5. **Online Status**
   - Hiển thị online/offline
   - Last seen

## Flow Sử Dụng

### Scenario 1: Chat với user mới lần đầu

```
1. User A vào profile của User B
2. Click nút "Message"
3. ChatActivity mở (conversation chưa tồn tại)
4. User A gõ "Hello" và click Send
5. Conversation tự động được tạo trong Firestore
6. Message được gửi
7. User B mở Conversations list → thấy conversation mới
8. User B click vào → mở chat → thấy message "Hello"
9. User B reply → User A thấy ngay lập tức (real-time)
```

### Scenario 2: Tiếp tục chat đã có

```
1. User A mở Conversations (bottom nav > Chat)
2. Thấy danh sách conversations
3. Click vào conversation với User B
4. ChatActivity mở với history messages
5. Gửi message mới
6. User B thấy ngay lập tức
```

## UI Components

### ProfileActivity
```
┌─────────────────────────┐
│  Avatar                 │
│  Username               │
│  Bio                    │
│                         │
│ ┌─────────┐ ┌─────────┐│
│ │ Follow  │ │ Message ││  ← 2 buttons khi xem profile người khác
│ └─────────┘ └─────────┘│
│                         │
│  Posts | Saved          │
└─────────────────────────┘
```

### ConversationsActivity
```
┌─────────────────────────┐
│  ← Messages             │
├─────────────────────────┤
│ 👤 User 1               │
│    Last message...  2h  │
├─────────────────────────┤
│ 👤 User 2               │
│    Hello!          now  │
├─────────────────────────┤
│ 👤 User 3               │
│    Thanks!         1d   │
└─────────────────────────┘
```

### ChatActivity
```
┌─────────────────────────┐
│  ← Username             │
├─────────────────────────┤
│                         │
│  ┌──────────┐          │  ← Received
│  │ Hello!   │          │
│  └──────────┘          │
│                         │
│          ┌──────────┐  │  ← Sent
│          │ Hi there!│  │
│          └──────────┘  │
│                         │
├─────────────────────────┤
│ [Type a message...] [>] │
└─────────────────────────┘
```

## Permissions

### Firestore Security Rules

Đã được cấu hình trong `firestore.rules`:

```javascript
// Conversations
match /conversations/{conversationId} {
  // User can read conversations they are part of
  allow read: if request.auth.uid in resource.data.participantIds;
  
  // User can create conversation if they are one of the participants
  allow create: if request.auth.uid in request.resource.data.participantIds;
  
  // User can update conversation if they are part of it
  allow update: if request.auth.uid in resource.data.participantIds;
}

// Messages
match /messages/{messageId} {
  // Anyone authenticated can read messages
  allow read: if request.auth != null;
  
  // User can create message if they are the sender
  allow create: if request.auth.uid == request.resource.data.senderId;
  
  // User can update message (for marking as read)
  allow update: if request.auth.uid == resource.data.receiverId || 
                   request.auth.uid == resource.data.senderId;
}
```

## Testing

### Test với 2 accounts

1. **Account A (Device 1)**
   - Login với user1@test.com
   - Vào profile của User B
   - Click "Message"
   - Gửi "Hello from A"

2. **Account B (Device 2)**
   - Login với user2@test.com
   - Mở Conversations (bottom nav > Chat)
   - Thấy conversation với User A
   - Click vào
   - Thấy message "Hello from A"
   - Reply "Hi from B"

3. **Verify Real-time**
   - Account A thấy reply ngay lập tức
   - Không cần refresh

## Troubleshooting

### "Failed to load conversations"
- **Nguyên nhân**: Firestore Security Rules chưa được deploy
- **Giải pháp**: Deploy `firestore.rules` bằng Firebase CLI hoặc Firebase Console

### "Cannot open chat"
- **Nguyên nhân**: User data chưa load xong
- **Giải pháp**: Đợi profile load xong rồi click Message

### Empty conversations list
- **Nguyên nhân**: Chưa có conversation nào
- **Giải pháp**: Vào profile user khác và click Message để tạo conversation đầu tiên

### Message không gửi được
- **Nguyên nhân**: 
  - Network issue
  - Firestore rules chưa đúng
  - User chưa login
- **Giải pháp**: 
  - Check network
  - Verify Firestore rules
  - Re-login

## Best Practices

1. **Không cần follow để chat**
   - User có thể nhắn tin với bất kỳ ai
   - Giống Instagram/Facebook Messenger

2. **Conversation tự động tạo**
   - Không cần tạo conversation trước
   - Gửi message đầu tiên sẽ tự động tạo

3. **Real-time updates**
   - Sử dụng Firestore listeners
   - Không cần polling hoặc refresh

4. **Mark as read**
   - Messages tự động mark as read khi mở chat
   - Có thể thêm unread count sau

## Future Enhancements

1. **New Conversation Button**
   - Thêm FAB trong ConversationsActivity
   - Search users để start chat

2. **Unread Count**
   - Badge hiển thị số conversations chưa đọc
   - Badge trên Chat icon trong bottom nav

3. **Delete Conversation**
   - Long press để delete conversation
   - Confirmation dialog

4. **Block User**
   - Block user để không nhận messages
   - Unblock option

5. **Media Support**
   - Gửi ảnh/video
   - Image preview
   - Video player

6. **Notifications**
   - Push notification khi có message mới
   - In-app notification
