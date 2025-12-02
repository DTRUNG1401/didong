# Push Notification Setup Guide

## Tổng quan

Push Notification cho Chat đã được tích hợp vào app với các thành phần sau:

### 1. Client-side (Android App)

✅ **Đã hoàn thành:**
- FCM Service (`FriendzyMessagingService.java`) - Nhận và xử lý notifications
- FCM Token Manager (`FcmTokenManager.java`) - Quản lý FCM token
- User Model - Thêm field `fcmToken` để lưu token
- Notification Helper (`NotificationHelper.java`) - Helper để gửi notifications
- Message Repository - Tích hợp gửi notification khi có tin nhắn mới
- AndroidManifest - Đăng ký FCM service và permissions
- Strings - Đa ngôn ngữ (English & Tiếng Việt)

### 2. Server-side (Firebase Cloud Functions)

⚠️ **Cần triển khai:**

Cloud Functions cần được deploy để gửi push notifications từ server.

## Cách hoạt động

1. **Khi user đăng nhập:**
   - App lấy FCM token từ Firebase
   - Lưu token vào Firestore (`users/{userId}/fcmToken`)

2. **Khi có tin nhắn mới:**
   - Sender gửi tin nhắn qua MessageRepository
   - MessageRepository gọi NotificationHelper
   - NotificationHelper lấy FCM token của receiver từ Firestore
   - Gọi Cloud Function để gửi notification

3. **Khi user nhận notification:**
   - FriendzyMessagingService nhận notification
   - Hiển thị notification với title và body
   - Khi click notification, mở ChatActivity với conversation tương ứng

4. **Khi user đăng xuất:**
   - Clear FCM token từ Firestore

## Triển khai Cloud Function

### Bước 1: Cài đặt Firebase CLI

```bash
npm install -g firebase-tools
firebase login
```

### Bước 2: Khởi tạo Cloud Functions

```bash
cd your-project-directory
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

/**
 * Cloud Function để gửi push notification cho tin nhắn mới
 * 
 * Được gọi từ Android app qua NotificationHelper
 */
exports.sendMessageNotification = functions.https.onCall(async (data, context) => {
  // Verify authentication
  if (!context.auth) {
    throw new functions.https.HttpsError(
      'unauthenticated',
      'User must be authenticated to send notifications'
    );
  }

  const { fcmToken, senderName, messageText, messageType, conversationId, senderId } = data;

  // Validate input
  if (!fcmToken || !senderName || !conversationId || !senderId) {
    throw new functions.https.HttpsError(
      'invalid-argument',
      'Missing required parameters'
    );
  }

  // Format message body based on type
  let body = messageText;
  if (messageType === 'IMAGE') {
    body = '📷 Photo';
  } else if (messageType === 'VIDEO') {
    body = '🎥 Video';
  }

  // Create notification message
  const message = {
    token: fcmToken,
    notification: {
      title: `New message from ${senderName}`,
      body: body
    },
    data: {
      type: 'new_message',
      senderName: senderName,
      messageText: messageText || '',
      messageType: messageType || 'TEXT',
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

  try {
    // Send notification
    const response = await admin.messaging().send(message);
    console.log('Successfully sent message:', response);
    return { success: true, messageId: response };
  } catch (error) {
    console.error('Error sending message:', error);
    throw new functions.https.HttpsError('internal', error.message);
  }
});

/**
 * Alternative: Trigger notification automatically when new message is created
 * (Không cần gọi từ client)
 */
exports.onNewMessage = functions.firestore
  .document('messages/{messageId}')
  .onCreate(async (snap, context) => {
    const message = snap.data();
    const { receiverId, senderId, senderName, text, type, conversationId } = message;

    // Don't send notification to sender
    if (receiverId === senderId) {
      return null;
    }

    try {
      // Get receiver's FCM token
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

      // Format message body
      let body = text;
      if (type === 'IMAGE') {
        body = '📷 Photo';
      } else if (type === 'VIDEO') {
        body = '🎥 Video';
      }

      // Send notification
      const notificationMessage = {
        token: fcmToken,
        notification: {
          title: `New message from ${senderName}`,
          body: body
        },
        data: {
          type: 'new_message',
          senderName: senderName || 'Someone',
          messageText: text || '',
          messageType: type || 'TEXT',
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

      const response = await admin.messaging().send(notificationMessage);
      console.log('Successfully sent notification:', response);
      return response;
    } catch (error) {
      console.error('Error sending notification:', error);
      return null;
    }
  });
```

### Bước 4: Deploy Cloud Functions

```bash
firebase deploy --only functions
```

### Bước 5: Cập nhật NotificationHelper (Android)

Sau khi deploy Cloud Function, cập nhật `NotificationHelper.java`:

```java
private static void sendNotificationViaCloudFunction(
        String fcmToken,
        String senderName,
        String messageText,
        String messageType,
        String conversationId,
        String senderId
) {
    // Get Firebase Functions instance
    FirebaseFunctions functions = FirebaseFunctions.getInstance();
    
    // Create data map
    Map<String, Object> data = new HashMap<>();
    data.put("fcmToken", fcmToken);
    data.put("senderName", senderName);
    data.put("messageText", messageText);
    data.put("messageType", messageType);
    data.put("conversationId", conversationId);
    data.put("senderId", senderId);
    
    // Call Cloud Function
    functions
        .getHttpsCallable("sendMessageNotification")
        .call(data)
        .addOnSuccessListener(result -> {
            Log.d(TAG, "Notification sent successfully");
        })
        .addOnFailureListener(e -> {
            Log.e(TAG, "Error sending notification", e);
        });
}
```

Và thêm dependency vào `app/build.gradle`:

```gradle
implementation 'com.google.firebase:firebase-functions'
```

## Phương án thay thế: Firestore Trigger

Nếu muốn tự động gửi notification mà không cần gọi từ client, sử dụng `onNewMessage` trigger trong Cloud Function (đã có trong code trên).

**Ưu điểm:**
- Không cần gọi từ client
- Tự động trigger khi có message mới
- Đơn giản hơn

**Nhược điểm:**
- Có độ trễ nhỏ (vài giây)
- Tốn thêm Firestore reads

## Testing

### 1. Test FCM Token

Kiểm tra FCM token đã được lưu vào Firestore:

```
Firestore Console > users > {userId} > fcmToken
```

### 2. Test Notification

- Đăng nhập 2 tài khoản trên 2 thiết bị
- Gửi tin nhắn từ thiết bị A
- Kiểm tra notification trên thiết bị B

### 3. Test với Firebase Console

Có thể test notification trực tiếp từ Firebase Console:

1. Firebase Console > Cloud Messaging
2. Send test message
3. Nhập FCM token của thiết bị
4. Gửi

## Lưu ý quan trọng

1. **Android 13+ Permission:**
   - App cần request permission `POST_NOTIFICATIONS`
   - Đã thêm vào AndroidManifest
   - Cần implement runtime permission request nếu cần

2. **Notification Channel:**
   - Đã tạo channel "friendzy_messages"
   - Channel được tạo trong `FriendzyMessagingService.onCreate()`

3. **Background vs Foreground:**
   - Khi app đang chạy: `onMessageReceived()` được gọi
   - Khi app đóng: System tray hiển thị notification

4. **Security:**
   - Cloud Function verify authentication
   - Không hardcode Server Key trong app
   - Sử dụng Cloud Functions để gửi notification

## Troubleshooting

### Không nhận được notification

1. Kiểm tra FCM token đã được lưu vào Firestore
2. Kiểm tra Cloud Function đã được deploy
3. Kiểm tra logs trong Firebase Console > Functions
4. Kiểm tra permission `POST_NOTIFICATIONS` đã được grant
5. Kiểm tra notification channel đã được tạo

### Notification không hiển thị

1. Kiểm tra notification settings của app trong device settings
2. Kiểm tra Do Not Disturb mode
3. Kiểm tra battery optimization settings

### Cloud Function error

1. Kiểm tra logs: `firebase functions:log`
2. Kiểm tra authentication
3. Kiểm tra input parameters

## Tài liệu tham khảo

- [Firebase Cloud Messaging](https://firebase.google.com/docs/cloud-messaging)
- [Firebase Cloud Functions](https://firebase.google.com/docs/functions)
- [Android Notifications](https://developer.android.com/develop/ui/views/notifications)
