# Chat System Testing Guide

## Vấn đề hiện tại
Màn hình Conversations hiển thị "Failed to load conversations" hoặc empty state.

## Nguyên nhân có thể

### 1. Chưa có conversations
- Đây là lần đầu mở Chat, chưa có conversation nào
- **Giải pháp**: Cần tạo conversation bằng cách chat với user khác

### 2. User chưa đăng nhập
- FirebaseAuth.getCurrentUser() trả về null
- **Giải pháp**: Đảm bảo đã đăng nhập

### 3. Firestore permissions
- Security rules chưa được cấu hình
- **Giải pháp**: Cấu hình Firestore Security Rules

## Cách test Chat System

### Bước 1: Đảm bảo đã đăng nhập
```
- Mở app
- Đăng nhập với tài khoản
- Kiểm tra FirebaseAuth.getCurrentUser() != null
```

### Bước 2: Tạo conversation đầu tiên

#### Option A: Từ Profile
1. Vào Profile của user khác
2. Thêm nút "Message" (cần implement)
3. Click "Message" để mở ChatActivity
4. Gửi tin nhắn đầu tiên

#### Option B: Tạo trực tiếp từ code
```java
// Trong ProfileActivity hoặc bất kỳ đâu
String otherUserId = "user_id_here";
String otherUsername = "username_here";
Intent intent = ChatActivity.createIntent(this, otherUserId, otherUsername);
startActivity(intent);
```

#### Option C: Tạo test data
Sử dụng Firebase Console để tạo test conversation:
```javascript
// Collection: conversations
{
  conversationId: "userId1_userId2",
  participantIds: ["userId1", "userId2"],
  lastMessage: "Hello!",
  lastMessageSenderId: "userId1",
  lastMessageTime: Timestamp.now(),
  createdAt: Timestamp.now()
}

// Collection: messages
{
  conversationId: "userId1_userId2",
  senderId: "userId1",
  senderName: "User 1",
  senderAvatarUrl: "",
  receiverId: "userId2",
  text: "Hello!",
  type: "TEXT",
  createdAt: Timestamp.now(),
  isRead: false,
  isDeleted: false
}
```

### Bước 3: Cấu hình Firestore Security Rules

Mở Firebase Console > Firestore Database > Rules:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    
    // Conversations
    match /conversations/{conversationId} {
      allow read: if request.auth != null && 
                  request.auth.uid in resource.data.participantIds;
      allow create: if request.auth != null && 
                    request.auth.uid in request.resource.data.participantIds;
      allow update: if request.auth != null && 
                    request.auth.uid in resource.data.participantIds;
    }
    
    // Messages
    match /messages/{messageId} {
      allow read: if request.auth != null;
      allow create: if request.auth != null && 
                    request.auth.uid == request.resource.data.senderId;
      allow update: if request.auth != null && 
                    (request.auth.uid == resource.data.receiverId || 
                     request.auth.uid == resource.data.senderId);
    }
    
    // Users (cần cho getUserInfo)
    match /users/{userId} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

### Bước 4: Test flow hoàn chỉnh

1. **Login với 2 accounts khác nhau** (trên 2 devices hoặc emulators)
   - Account A: user1@test.com
   - Account B: user2@test.com

2. **Từ Account A**: Mở chat với Account B
   ```java
   // Cần implement nút Message trong ProfileActivity
   Intent intent = ChatActivity.createIntent(this, "userId_B", "User B");
   startActivity(intent);
   ```

3. **Gửi tin nhắn từ Account A**
   - Type: "Hello from A"
   - Click Send
   - Message sẽ xuất hiện trong chat

4. **Kiểm tra Account B**
   - Mở Conversations (bottom nav > Chat)
   - Sẽ thấy conversation với Account A
   - Click vào conversation
   - Sẽ thấy message "Hello from A"

5. **Reply từ Account B**
   - Type: "Hi from B"
   - Click Send

6. **Kiểm tra real-time updates**
   - Account A sẽ thấy message mới ngay lập tức (không cần refresh)
   - Conversations list cũng update real-time

## Debugging

### Check Logcat
```
adb logcat | grep -E "MessageRepository|ConversationsActivity|ChatActivity"
```

### Common errors

#### "Failed to load conversations"
- Check: User đã login chưa?
- Check: Firestore rules đã đúng chưa?
- Check: Network connection

#### "User not logged in"
- FirebaseAuth.getCurrentUser() == null
- Cần login lại

#### "Permission denied"
- Firestore Security Rules chưa đúng
- Cập nhật rules theo hướng dẫn trên

#### Empty conversations list
- Chưa có conversation nào
- Tạo conversation mới bằng cách chat với user khác

## Thêm nút Message vào ProfileActivity

Để dễ test, thêm nút Message trong ProfileActivity:

```java
// In ProfileActivity.java
private MaterialButton btnMessage;

// In initViews()
btnMessage = findViewById(R.id.btnMessage);

// In displayUserProfile()
if (isOwnProfile) {
    btnMessage.setVisibility(View.GONE);
} else {
    btnMessage.setVisibility(View.VISIBLE);
    btnMessage.setOnClickListener(v -> {
        Intent intent = com.example.friendzy.ui.chat.ChatActivity.createIntent(
            this, 
            userId, 
            user.getUsername()
        );
        startActivity(intent);
    });
}
```

```xml
<!-- In activity_profile.xml -->
<com.google.android.material.button.MaterialButton
    android:id="@+id/btnMessage"
    android:layout_width="0dp"
    android:layout_height="wrap_content"
    android:layout_weight="1"
    android:text="Message"
    android:visibility="gone" />
```

## Expected behavior

### ConversationsActivity
- Hiển thị danh sách conversations
- Mỗi item hiển thị: avatar, username, last message, time
- Real-time updates khi có message mới
- Empty state khi chưa có conversations

### ChatActivity
- Hiển thị messages trong conversation
- Message bubbles: sent (blue, right), received (gray, left)
- Input field ở bottom
- Send button enabled khi có text
- Real-time updates khi có message mới
- Auto-scroll to bottom
- Mark messages as read

## Next steps

1. Implement nút Message trong ProfileActivity
2. Test với 2 accounts
3. Verify real-time updates
4. Test mark as read
5. Test với nhiều conversations
