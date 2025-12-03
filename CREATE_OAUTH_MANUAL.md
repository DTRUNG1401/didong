# 🔧 Tạo OAuth Client Thủ Công trong Google Cloud Console

Nếu Firebase Console không tự động tạo OAuth client, bạn có thể tạo thủ công:

## Bước 1: Mở Google Cloud Console

1. Mở [Google Cloud Console](https://console.cloud.google.com/)
2. **QUAN TRỌNG**: Chọn project **friendzy-68a48** (phải đúng project Firebase)

## Bước 2: Bật APIs Cần Thiết

1. Vào **APIs & Services** > **Library**
2. Tìm và **ENABLE** các APIs sau:
   - **Identity Toolkit API** (quan trọng!)
   - **Firebase Installations API**

## Bước 3: Tạo OAuth Client ID

1. Vào **APIs & Services** > **Credentials**
2. Click **+ CREATE CREDENTIALS** > **OAuth client ID**
3. Nếu hỏi **Configure consent screen**:
   - Chọn **Internal** (nếu có)
   - Hoặc điền thông tin cơ bản
   - Click **Save and Continue**
4. **Application type**: Chọn **Android**
5. **Name**: `Friendzy Android Client`
6. **Package name**: `com.example.friendzy`
7. **SHA-1 certificate fingerprint**: 
   ```
   a8:1e:20:3c:ec:b9:d5:d3:3e:d7:41:e6:47:9f:ca:64:5b:83:3c:1d
   ```
8. Click **Create**

## Bước 4: Đợi và Kiểm Tra

1. Đợi **5-10 phút** để Google Cloud sync với Firebase
2. Vào Firebase Console > Project settings > Your apps
3. Tải lại `google-services.json`
4. Kiểm tra `oauth_client` có entry chưa

## Bước 5: Nếu Vẫn Không Được

Thử cách này:

1. **Xóa app** trong Firebase Console
2. **Tạo lại app** với SHA-1 ngay từ đầu
3. **Bật Email/Password** authentication
4. **Tạo OAuth client** trong Google Cloud Console (như trên)
5. Đợi 10 phút
6. Tải lại `google-services.json`

---

## Lưu Ý Quan Trọng

- **Identity Toolkit API** phải được bật
- OAuth client phải có **đúng package name** và **SHA-1**
- Phải đợi **5-10 phút** để sync
- Nếu vẫn không được, có thể là bug của Firebase/Google Cloud

---

## Kiểm Tra OAuth Client Đã Tạo

Sau khi tạo, vào **APIs & Services** > **Credentials**, bạn sẽ thấy:
- OAuth 2.0 Client ID với type **Android**
- Package name: `com.example.friendzy`
- SHA-1: `a8:1e:20:3c:ec:b9:...`

Nếu thấy entry này, nghĩa là đã tạo thành công. Chỉ cần đợi Firebase sync.














