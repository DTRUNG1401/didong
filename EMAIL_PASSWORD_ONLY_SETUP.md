# ✅ Setup Email/Password Authentication (Không Cần OAuth Client)

Bạn đúng rồi! **Email/Password authentication KHÔNG cần OAuth client**. OAuth client chỉ cần cho:
- Google Sign-In
- Facebook Login
- Apple Sign-In
- etc.

## Vấn Đề Thực Sự

Lỗi `CONFIGURATION_NOT_FOUND` khi dùng Email/Password thường do:

### 1. Email/Password Chưa Được Bật

**Đây là nguyên nhân phổ biến nhất!**

#### Cách kiểm tra và bật:

1. Mở [Firebase Console](https://console.firebase.google.com/)
2. Chọn project **friendzy-68a48**
3. Vào **Authentication** > **Sign-in method**
4. Tìm **Email/Password**
5. **BẮT BUỘC**: Phải bật **Enabled**
6. Click **Save**

### 2. SHA-1 Chưa Được Thêm (Cho reCAPTCHA)

Firebase Auth dùng reCAPTCHA để bảo vệ, và reCAPTCHA cần SHA-1 để xác thực app.

Bạn đã thêm SHA-1 rồi, nên phần này OK.

### 3. File google-services.json Chưa Đúng

Đảm bảo file `app/google-services.json`:
- Có đúng package name: `com.example.friendzy`
- Có đúng project_id: `friendzy-68a48`
- Đã được sync vào project

## Checklist Để Email/Password Hoạt Động

- [ ] **Email/Password đã được BẬT** trong Firebase Console (QUAN TRỌNG NHẤT!)
- [ ] SHA-1 đã được thêm vào Firebase Console
- [ ] File `google-services.json` đã được tải và thay thế đúng
- [ ] Đã clean và rebuild project
- [ ] Đã uninstall app cũ
- [ ] Đã chạy lại app

## Nếu Vẫn Lỗi CONFIGURATION_NOT_FOUND

Sau khi đã bật Email/Password, nếu vẫn lỗi:

1. **Đợi 2-3 phút** sau khi bật Email/Password
2. **Clean và rebuild** project
3. **Uninstall** app cũ
4. **Chạy lại** app

## Lưu Ý

- **OAuth client rỗng là BÌNH THƯỜNG** nếu chỉ dùng Email/Password
- **Không cần** tạo OAuth client trong Google Cloud Console
- **Chỉ cần** bật Email/Password trong Firebase Console

## Kiểm Tra Nhanh

Mở Firebase Console > Authentication > Sign-in method:
- ✅ **Email/Password** phải có status **Enabled**
- ❌ Nếu là **Disabled** → Click vào và bật lên!

---

**Tóm lại**: Chỉ cần **BẬT Email/Password** trong Firebase Console là đủ! OAuth client không cần thiết.














