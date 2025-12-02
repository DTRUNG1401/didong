const {onDocumentCreated} = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");

admin.initializeApp();

// Cloud Function to send notification when new message is created
exports.sendMessageNotification = onDocumentCreated(
    "messages/{messageId}",
    async (event) => {
      const snap = event.data;
      const message = snap.data();
      const receiverId = message.receiverId;
      const senderId = message.senderId;
      const senderName = message.senderName || "Someone";
      const messageText = message.text || "";
      const messageType = message.type || "TEXT";
      const conversationId = message.conversationId;

      // Don't send notification to self
      if (receiverId === senderId) {
        return null;
      }

      try {
      // Get receiver's FCM token
        const receiverDoc = await admin.firestore()
            .collection("users")
            .doc(receiverId)
            .get();

        if (!receiverDoc.exists) {
          console.log("Receiver not found:", receiverId);
          return null;
        }

        const fcmToken = receiverDoc.data().fcmToken;

        if (!fcmToken) {
          console.log("Receiver has no FCM token:", receiverId);
          return null;
        }

        // Format message body based on type
        let body = messageText;
        if (messageType === "IMAGE") {
          body = "📷 Photo";
        } else if (messageType === "VIDEO") {
          body = "🎥 Video";
        }

        // Create notification payload
        const payload = {
          token: fcmToken,
          notification: {
            title: `New message from ${senderName}`,
            body: body,
          },
          data: {
            type: "new_message",
            senderName: senderName,
            messageText: messageText,
            messageType: messageType,
            conversationId: conversationId,
            senderId: senderId,
          },
          android: {
            priority: "high",
            notification: {
              sound: "default",
              channelId: "friendzy_messages",
            },
          },
        };

        // Send notification
        const response = await admin.messaging().send(payload);
        console.log("Notification sent successfully:", response);

        return response;
      } catch (error) {
        console.error("Error sending notification:", error);
        return null;
      }
    },
);

// Optional: Cloud Function to send notification on follow
exports.sendNotificationOnFollow = onDocumentCreated(
    "followers/{followId}",
    async (event) => {
      const snap = event.data;
      const follow = snap.data();
      const followedUserId = follow.followedUserId;
      const followerUserId = follow.followerUserId;

      // Get follower info
      const followerDoc = await admin.firestore()
          .collection("users")
          .doc(followerUserId)
          .get();

      if (!followerDoc.exists) return null;

      const followerName = followerDoc.data().username || "Someone";

      // Get followed user's FCM token
      const followedUserDoc = await admin.firestore()
          .collection("users")
          .doc(followedUserId)
          .get();

      if (!followedUserDoc.exists) return null;

      const fcmToken = followedUserDoc.data().fcmToken;
      if (!fcmToken) return null;

      // Send notification
      const payload = {
        token: fcmToken,
        notification: {
          title: "New Follower",
          body: `${followerName} started following you`,
        },
        data: {
          type: "new_follower",
          followerUserId: followerUserId,
          followerName: followerName,
        },
      };

      try {
        const response = await admin.messaging().send(payload);
        console.log("Follow notification sent:", response);
        return response;
      } catch (error) {
        console.error("Error sending follow notification:", error);
        return null;
      }
    },
);
