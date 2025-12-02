# Hướng dẫn Setup Firebase Cloud Functions cho Push Notifications

## Vấn đề hiện tại

Hiện tại app đã có:
- ✅ Badge hiển thị số tin nhắn chưa đọc
- ✅ FriendzyMessagingService để nhận notification
- ✅ NotificationHelper để gửi notification
- ❌ **THIẾU**: Cloud Function để gửi notification từ server

## Tại sao cần Cloud Function?

Push notification cần **FCM Server Key** để gửi. Server Key không thể hardcode trong app vì lý do bảo mật. Do đó cần:
- Backend server (Cloud Function) để gửi notification
- Server này sẽ có quyền truy cập FCM Server Key

## Cách Setup

### Bước 1: Cài đặt Firebase CLI

```bash
npm install -g firebase-tools
firebase login
```

### Bước 2: Khởi tạo Cloud Functions

Trong thư mục project:

```bash
firebase init functions
```

Chọn:
- Language: JavaScript hoặc TypeScript
- Install dependencies: Yes

### Bước 3: Tạo Cloud Function

Tạo file `functions/index.js`:

```javascript
const functions = require('firebase-functions');
const admin = require('firebase-admin');

admin.initializeApp();

// Cloud Function để gửi notification khi có tin nhắn mới
exports.sendMessageNotification = functions.firestore
    .document('messages/{messageId}')
    .onCreate(async (snap, context) => {
        const message = snap.data();
        const receiverId = message.receiverId;
        const senderId = message.senderId;
        const senderName = message.senderName || 'Someone';
        const messageText = message.text || '';
        const messageType = message.type || 'TEXT';
        const conversationId = message.conversationId;
        
        // Không gửi notification cho chính mình
        if (receiverId === senderId) {
            return null;
        }
        
        try {
            // Lấy FCM token của người nhận
            const receiverDoc = await admin.firestore()
                .collection('users')
                .doc(receiverId)
                .get();
            
            if (!receiverDoc.exists) {
                console.log('Receiver not found:', receiverId);
                return null;
            }
            
            const fcmToken = receiverDoc.data().fcmToken;
            
            if (!fcmToken) {
                console.log('Receiver has no FCM token:', receiverId);
                return null;
            }
            
            // Format message body dựa trên type
            let body = messageText;
            if (messageType === 'IMAGE') {
                body = '📷 Photo';
            } else if (messageType === 'VIDEO') {
                body = '🎥 Video';
            }
            
            // Tạo notification payload
            const payload = {
                token: fcmToken,
                notification: {
                    title: `New message from ${senderName}`,
                    body: body
                },
                data: {
                    type: 'new_message',
                    senderName: senderName,
                    messageText: messageText,
                    messageType: messageType,
                    conversationId: conversationId,
                    senderId: senderId
                },
                android: {
                    priority: 'high',
                    notification: {
                        sound: 'default',
                        channelId: 'friendzy_messages'
                    }
                }
            };
            
            // Gửi notification
            const response = await admin.messaging().send(payload);
            console.log('Notification sent successfully:', response);
            
            return response;
        } catch (error) {
            console.error('Error sending notification:', error);
            return null;
        }
    });

// Optional: Cloud Function để gửi notification cho các loại khác
exports.sendNotificationOnFollow = functions.firestore
    .document('followers/{followId}')
    .onCreate(async (snap, context) => {
        const follow = snap.data();
        const followedUserId = follow.followedUserId;
        const followerUserId = follow.followerUserId;
        
        // Lấy thông tin follower
        const followerDoc = await admin.firestore()
            .collection('users')
            .doc(followerUserId)
            .get();
        
        if (!followerDoc.exists) return null;
        
        const followerName = followerDoc.data().username || 'Someone';
        
        // Lấy FCM token của người được follow
        const followedUserDoc = await admin.firestore()
            .collection('users')
            .doc(followedUserId)
            .get();
        
        if (!followedUserDoc.exists) return null;
        
        const fcmToken = followedUserDoc.data().fcmToken;
        if (!fcmToken) return null;
        
        // Gửi notification
        const payload = {
            token: fcmToken,
            notification: {
                title: 'New Follower',
                body: `${followerName} started following you`
            },
            data: {
                type: 'new_follower',
                followerUserId: followerUserId,
                followerName: followerName
            }
        };
        
        try {
            const response = await admin.messaging().send(payload);
            console.log('Follow notification sent:', response);
            return response;
        } catch (error) {
            console.error('Error sending follow notification:', error);
            return null;
        }
    });
```

### Bước 4: Deploy Cloud Functions

```bash
firebase deploy --only functions
```

### Bước 5: Kiểm tra

1. Gửi tin nhắn từ một user
2. Kiểm tra logs:
   ```bash
   firebase functions:log
   ```
3. User nhận sẽ thấy notification

## Giải pháp tạm thời (Testing)

Nếu chưa muốn setup Cloud Function, bạn có thể:

1. **Test local notification**: Khi app đang mở, notification vẫn được xử lý bởi `FriendzyMessagingService`
2. **Manual test**: Dùng Firebase Console > Cloud Messaging để gửi test notification

### Gửi test notification từ Firebase Console:

1. Vào Firebase Console > Cloud Messaging
2. Click "Send your first message"
3. Nhập:
   - Title: "Test Message"
   - Body: "Hello from Firebase"
4. Click "Send test message"
5. Nhập FCM token của device (lấy từ logs)

## Lưu ý

- Cloud Functions có free tier: 2 triệu invocations/tháng
- Sau khi deploy, notification sẽ tự động gửi khi có tin nhắn mới
- Không cần thay đổi code Android app
- Badge đã được sửa để hiển thị đúng số tin nhắn chưa đọc

## Troubleshooting

### Notification không hiển thị?

1. Kiểm tra FCM token đã được lưu trong Firestore chưa
2. Kiểm tra permission POST_NOTIFICATIONS đã được grant
3. Kiểm tra Cloud Function logs
4. Kiểm tra app có đang chạy foreground/background

### Badge không cập nhật?

- Badge chỉ cập nhật khi app đang mở
- Khi app đóng, badge sẽ cập nhật khi mở lại app
