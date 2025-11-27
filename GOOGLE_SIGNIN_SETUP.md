# Hướng Dẫn Cấu Hình Google Sign-In

## Bước 1: Lấy Web Client ID từ Firebase Console

1. Đăng nhập vào [Firebase Console](https://console.firebase.google.com/)
2. Chọn project của bạn (friendzy-68a48)
3. Vào **Authentication** > **Sign-in method**
4. Bật **Google** sign-in method nếu chưa bật
5. Copy **Web client ID** (có dạng: `xxxxx.apps.googleusercontent.com`)

## Bước 2: Cập nhật Web Client ID trong code

Mở file `app/src/main/java/com/example/friendzy/ui/auth/LoginActivity.java`

Tìm dòng:
```java
.requestIdToken("YOUR_WEB_CLIENT_ID") // TODO: Replace with your Web Client ID from Firebase
```

Thay `"YOUR_WEB_CLIENT_ID"` bằng Web Client ID bạn đã copy ở Bước 1.

Ví dụ:
```java
.requestIdToken("123456789-abcdefghijklmnop.apps.googleusercontent.com")
```

## Bước 3: Lấy SHA-1 Fingerprint (Quan trọng!)

Firebase cần SHA-1 fingerprint để xác thực ứng dụng của bạn.

### Cách 1: Sử dụng Gradle (Khuyến nghị)

1. Mở terminal trong thư mục project
2. Chạy lệnh:
   ```bash
   ./gradlew signingReport
   ```
   (hoặc `gradlew signingReport` trên Windows)

3. Tìm SHA-1 fingerprint trong output (có dạng: `SHA1: XX:XX:XX:...`)

### Cách 2: Sử dụng keytool

```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
```

Trên Windows:
```bash
keytool -list -v -keystore %USERPROFILE%\.android\debug.keystore -alias androiddebugkey -storepass android -keypass android
```

## Bước 4: Thêm SHA-1 vào Firebase

1. Vào Firebase Console > Project Settings
2. Scroll xuống phần **Your apps**
3. Chọn Android app của bạn
4. Click **Add fingerprint**
5. Paste SHA-1 fingerprint vào
6. Click **Save**

## Bước 5: Tải lại google-services.json (nếu cần)

Sau khi thêm SHA-1, có thể cần tải lại file `google-services.json` từ Firebase Console và thay thế file hiện tại trong `app/` folder.

## Lưu Ý

- **Debug keystore**: SHA-1 cho debug build (development)
- **Release keystore**: Khi build release APK, bạn cần thêm SHA-1 của release keystore
- Google Sign-In sẽ không hoạt động nếu thiếu SHA-1 fingerprint

## Kiểm Tra

Sau khi hoàn thành các bước trên:
1. Build và chạy app
2. Click nút "Continue with Google"
3. Nếu thấy màn hình chọn Google account, nghĩa là đã cấu hình thành công!

