# 🔧 Giải Pháp Cuối Cùng: Fix oauth_client Rỗng

Nếu đã làm tất cả các bước mà vẫn không được, thử các cách sau:

## Cách 1: Xóa và Tạo Lại App (Khuyến nghị)

### Bước 1: Xóa app hiện tại
1. Mở [Firebase Console](https://console.firebase.google.com/)
2. Vào **Project settings** > **Your apps**
3. Click vào app Android (`com.example.friendzy`)
4. Scroll xuống cuối
5. Click **Remove this app**
6. Xác nhận xóa

### Bước 2: Tạo lại app
1. Click **Add app** > **Android**
2. **Package name**: `com.example.friendzy`
3. **App nickname**: `Friendzy` (optional)
4. **Debug signing certificate SHA-1**: Paste SHA-1 của bạn
   - SHA-1: `a8:1e:20:3c:ec:b9:d5:d3:3e:d7:41:e6:47:9f:ca:64:5b:83:3c:1d`
5. Click **Register app**

### Bước 3: Download google-services.json
1. Click **Download google-services.json**
2. **Thay thế** file `app/google-services.json` hiện tại

### Bước 4: Bật Email/Password
1. Vào **Authentication** > **Sign-in method**
2. Click **Email/Password**
3. **BẬT** **Enabled**
4. Click **Save**

### Bước 5: Đợi và kiểm tra
1. Đợi **5-10 phút**
2. Tải lại `google-services.json`
3. Kiểm tra `oauth_client` có entry chưa

---

## Cách 2: Kiểm Tra SHA-1 Có Khớp Không

Có thể SHA-1 trong file không khớp với SHA-1 bạn đã thêm.

### Lấy SHA-1 từ thiết bị/emulator đang dùng:

```powershell
# Lấy SHA-1 từ debug keystore
keytool -list -v -keystore $env:USERPROFILE\.android\debug.keystore -alias androiddebugkey -storepass android -keypass android
```

### So sánh với SHA-1 trong Firebase Console:
- Firebase Console: `a8:1e:20:3c:ec:b9:d5:d3:3e:d7:41:e6:47:9f:ca:64:5b:83:3c:1d`
- SHA-1 từ keytool phải **KHỚP** hoàn toàn

### Nếu không khớp:
1. Xóa SHA-1 cũ trong Firebase Console
2. Thêm SHA-1 mới (từ keytool)
3. Tải lại google-services.json

---

## Cách 3: Sử Dụng Google Cloud Console (Nâng cao)

Nếu Firebase Console không tự động tạo OAuth client, có thể tạo thủ công:

### Bước 1: Mở Google Cloud Console
1. Vào [Google Cloud Console](https://console.cloud.google.com/)
2. Chọn project **friendzy-68a48**

### Bước 2: Tạo OAuth Client
1. Vào **APIs & Services** > **Credentials**
2. Click **+ CREATE CREDENTIALS** > **OAuth client ID**
3. **Application type**: **Android**
4. **Name**: `Friendzy Android`
5. **Package name**: `com.example.friendzy`
6. **SHA-1 certificate fingerprint**: Paste SHA-1 của bạn
7. Click **Create**

### Bước 3: Quay lại Firebase
1. Đợi 2-3 phút
2. Tải lại `google-services.json`
3. Kiểm tra `oauth_client`

---

## Cách 4: Kiểm Tra Bằng Script

Chạy script để kiểm tra file hiện tại:

```powershell
.\check_google_services.ps1
```

Script sẽ hiển thị:
- oauth_client có entry hay không
- Chi tiết các client nếu có
- Gợi ý giải pháp nếu rỗng

---

## Cách 5: Bỏ Qua OAuth Client (Workaround)

Nếu vẫn không được, có thể thử workaround này:

### Sửa FriendzyApplication.java:

```java
@Override
public void onCreate() {
    super.onCreate();
    
    // Khởi tạo Firebase
    FirebaseApp.initializeApp(this);
    
    // Force enable Firebase Auth
    try {
        FirebaseAuth.getInstance().setLanguageCode("en");
    } catch (Exception e) {
        // Ignore
    }
    
    // Cấu hình Firestore với offline persistence
    FirebaseFirestore firestore = FirebaseFirestore.getInstance();
    FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .build();
    firestore.setFirestoreSettings(settings);
}
```

---

## Debug Checklist

- [ ] Email/Password đã được **BẬT** trong Firebase Console
- [ ] SHA-1 trong Firebase Console **KHỚP** với SHA-1 từ keytool
- [ ] Đã đợi **ít nhất 5-10 phút** sau khi bật Email/Password
- [ ] File `google-services.json` đã được **thay thế** đúng cách
- [ ] Đã **clean và rebuild** project
- [ ] Đã **uninstall** app cũ
- [ ] Đã thử **xóa và tạo lại** app trong Firebase

---

## Nếu Vẫn Không Được

Có thể đây là bug của Firebase. Thử:

1. **Tạo ticket** với Firebase Support
2. Hoặc **bỏ qua** OAuth client và dùng Email/Password trực tiếp (có thể vẫn hoạt động)
3. Hoặc **dùng Firebase CLI** để cấu hình

---

## Kiểm Tra Nhanh

Chạy lệnh này để xem nội dung file:

```powershell
Get-Content app\google-services.json | ConvertFrom-Json | Select-Object -ExpandProperty client | Select-Object -ExpandProperty oauth_client
```

Nếu output là `[]` hoặc rỗng → vẫn chưa có OAuth client.














