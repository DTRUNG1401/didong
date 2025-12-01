# Chat System Implementation Guide

## Overview
Hệ thống chat 1-1 real-time sử dụng Firebase Firestore với các tính năng cơ bản.

## Architecture

### Models

#### Message.java
```
- messageId: String
- conversationId: String
- senderId: String
- senderName: String
- senderAvatarUrl: String
- receiverId: String
- text: String
- imageUrl: String (chưa implement)
- videoUrl: String (chưa implement)
- type: MessageType (TEXT, IMAGE, VIDEO)
- createdAt: Timestamp
- isRead: boolean
- isDeleted: boolean
```

#### Conversation.java
```
- conversationId: String (format: userId1_userId2)
- participantIds: List<String>
- lastMessage: String
- lastMessageSenderId: String
- lastMessageTime: Timestamp
- unreadCount: int (local state)
- otherUserName: String (local state)
- otherUserAvatarUrl: String (local state)
- isOnline: boolean (local state)
- lastSeen: Timestamp (local state)
```

### Repository

#### MessageRepository.java
Các methods chính:
- `getOrCreateConversation(otherUserId)` - Tạo hoặc lấy conversation
- `getConversations()` - Lấy danh sách conversations
- `sendMessage(conversationId, receiverId, text)` - Gửi tin nhắn
- `getMessages(conversationId, limit)` - Lấy messages
- `listenToMessages(conversationId, listener)` - Real-time listener
- `listenToConversations(listener)` - Real-time listener
- `markMessageAsRead(messageId)` - Đánh dấu đã đọc
- `markConversationAsRead(conversationId)` - Đánh dấu tất cả đã đọc
- `deleteMessage(messageId)` - Xóa message

### UI Components

#### ConversationsActivity
- Hiển thị danh sách conversations
- Real-time updates
- Pull to refresh
- Empty state
- Click vào conversation để mở chat

#### ChatActivity
- Hiển thị messages trong conversation
- Real-time updates
- Gửi tin nhắn text
- Auto-scroll to bottom
- Mark messages as read
- Empty state

#### Adapters
- **ConversationAdapter**: Hiển thị conversation items với avatar, username, last message, time, unread badge
- **MessageAdapter**: Hiển thị message bubbles với styling khác nhau cho sent/received

## Firestore Structure

### Collections

#### conversations
```
{
  conversationId: "userId1_userId2",
  participantIds: ["userId1", "userId2"],
  lastMessage: "Hello!",
  lastMessageSenderId: "userId1",
  lastMessageTime: Timestamp,
  createdAt: Timestamp
}
```

#### messages
```
{
  messageId: "auto-generated",
  conversationId: "userId1_userId2",
  senderId: "userId1",
  senderName: "John Doe",
  senderAvatarUrl: "https://...",
  receiverId: "userId2",
  text: "Hello!",
  type: "TEXT",
  createdAt: Timestamp,
  isRead: false,
  isDeleted: false
}
```

### Indexes Required
Tạo composite indexes trong Firebase Console:
1. `messages`: conversationId (Ascending) + createdAt (Ascending)
2. `conversations`: participantIds (Array) + lastMessageTime (Descending)

## Usage

### Mở Conversations List
```java
Intent intent = ConversationsActivity.createIntent(context);
startActivity(intent);
```

### Mở Chat với User
```java
Intent intent = ChatActivity.createIntent(context, userId, username);
startActivity(intent);
```

### Gửi Message
```java
messageRepository.sendMessage(conversationId, receiverId, messageText)
    .addOnSuccessListener(messageId -> {
        // Message sent successfully
    })
    .addOnFailureListener(e -> {
        // Handle error
    });
```

### Listen to Messages (Real-time)
```java
ListenerRegistration listener = messageRepository.listenToMessages(
    conversationId,
    new MessageRepository.OnMessagesUpdateListener() {
        @Override
        public void onMessagesUpdated(List<Message> messages) {
            // Update UI with new messages
        }
        
        @Override
        public void onError(String error) {
            // Handle error
        }
    }
);

// Don't forget to remove listener
listener.remove();
```

## Features Implemented

✅ Real-time messaging với Firestore
✅ Conversation list với last message
✅ Chat 1-1 với message bubbles
✅ Mark messages as read
✅ Auto-scroll to bottom
✅ Empty states
✅ Loading states
✅ Pull to refresh

## Features Not Implemented (Future)

❌ Gửi ảnh/video trong chat
❌ Typing indicator
❌ Online/offline status tracking
❌ Last seen tracking
❌ Push notifications
❌ Group chat
❌ Message reactions
❌ Message forwarding
❌ Voice messages
❌ Video calls

## Integration Points

### Từ Profile
Thêm nút "Message" trong ProfileActivity để mở chat với user:
```java
btnMessage.setOnClickListener(v -> {
    Intent intent = ChatActivity.createIntent(this, userId, username);
    startActivity(intent);
});
```

### Từ MainActivity
Thêm tab hoặc icon để mở ConversationsActivity:
```java
// In MainActivity navigation
case R.id.nav_messages:
    Intent intent = ConversationsActivity.createIntent(this);
    startActivity(intent);
    break;
```

## Security Considerations

### Firestore Security Rules (cần implement)
```javascript
// conversations
match /conversations/{conversationId} {
  allow read: if request.auth != null && 
              request.auth.uid in resource.data.participantIds;
  allow create: if request.auth != null && 
                request.auth.uid in request.resource.data.participantIds;
  allow update: if request.auth != null && 
                request.auth.uid in resource.data.participantIds;
}

// messages
match /messages/{messageId} {
  allow read: if request.auth != null && 
              (request.auth.uid == resource.data.senderId || 
               request.auth.uid == resource.data.receiverId);
  allow create: if request.auth != null && 
                request.auth.uid == request.resource.data.senderId;
  allow update: if request.auth != null && 
                request.auth.uid == resource.data.receiverId && 
                request.resource.data.diff(resource.data).affectedKeys()
                  .hasOnly(['isRead']);
}
```

## Performance Tips

1. **Pagination**: Implement pagination cho messages khi conversation có nhiều messages
2. **Caching**: Firestore offline persistence đã được enable
3. **Indexes**: Đảm bảo tạo đủ composite indexes
4. **Listeners**: Luôn remove listeners khi không cần (onDestroy)
5. **Image Loading**: Sử dụng Picasso với placeholder và error handling

## Troubleshooting

### Messages không hiển thị
- Kiểm tra Firestore indexes đã được tạo chưa
- Kiểm tra conversationId format đúng chưa
- Kiểm tra listener đã được setup chưa

### Real-time không hoạt động
- Kiểm tra listener có bị remove sớm không
- Kiểm tra network connection
- Kiểm tra Firestore rules

### Performance issues
- Implement pagination
- Giảm số lượng messages load mỗi lần
- Optimize image loading
