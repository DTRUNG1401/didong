# 🚀 Quick Fix - Real-time Chat

## ⚡ TL;DR

Chat không real-time vì thiếu Firestore indexes. Làm theo 3 bước:

### 1️⃣ Kiểm tra Firebase CLI

```bash
check-firebase.bat
```

Nếu chưa có Firebase CLI:
```bash
npm install -g firebase-tools
firebase login
```

### 2️⃣ Deploy Indexes

```bash
deploy-firestore.bat
```

Hoặc:
```bash
firebase deploy --only firestore:indexes
```

### 3️⃣ Đợi & Test

1. Vào Firebase Console > Firestore > Indexes
2. Đợi status = "Enabled" (5-10 phút)
3. Rebuild app
4. Test chat với 2 accounts

## ✅ Kết quả

- ✅ Tin nhắn hiển thị ngay lập tức
- ✅ Real-time updates (không cần refresh)
- ✅ Message bubbles đúng vị trí

## 📚 Chi tiết

Xem file `FIX_REALTIME_CHAT.md` để biết thêm chi tiết.

## ❓ Vẫn không work?

1. Kiểm tra indexes đã "Enabled" chưa
2. Rebuild app (Clean + Rebuild)
3. Xem Logcat: `adb logcat | findstr ChatActivity`
4. Đọc `DEPLOY_FIRESTORE_INDEXES.md`
