Friendzy là một mạng xã hội mini trên Android, nơi người dùng có thể đăng bài viết dạng text, ảnh và video ngắn, theo dõi bạn bè, tương tác bằng like, comment và share. Ứng dụng hỗ trợ Stories/Reels, nhắn tin trực tiếp, khám phá nội dung trending và quản lý quyền riêng tư cá nhân. Friendzy hướng tới trải nghiệm kết nối bạn bè nhanh, trực quan và sinh động, tương tự Instagram nhưng gọn nhẹ.
Thiết kế tương tự Instagram
| Chức năng | Mô tả |
| ----------------------------- | ------------------------------------------------------------ |
| 1.Đăng ký / Đăng nhập** | Email/Password, Google/Facebook, OTP SMS tùy chọn. |
| 2.Profile cá nhân** | Avatar, username, bio, thông tin cơ bản, bài viết đã đăng. |
| 3.Tạo bài viết (Post)** | Text, hình ảnh, video ngắn; thêm hashtag, tag bạn bè. |
| 4.Feed** | Hiển thị bài viết của bạn bè theo thời gian hoặc thuật toán. |
| 5.Follow / Unfollow** | Theo dõi bạn bè, xem bài viết họ đăng. |
| 6.Like / Comment / Share** | Tương tác với bài viết, bình luận, chia sẻ nội dung. |
| 7.Thông báo (Notifications)** | Like, comment, follow, mention. |
| 8.Tìm kiếm (Search)** | Tìm bạn bè, bài viết, hashtag. |
| 9.Stories / Reels** | Đăng ảnh/video ngắn tồn tại 24h, cuộn feed dạng story. |
| 10.Chat / Messaging** | Tin nhắn trực tiếp 1-1 hoặc nhóm. |
| 11.Quản lý quyền riêng tư** | Ai xem được bài viết, ai follow bạn, block/report người dùng. |
| 12.Gợi ý bạn bè (Friend Suggestions) | Thuật toán dựa trên tương tác và danh bạ. |
| 13.Bookmark / Save posts** | Lưu lại bài viết yêu thích. |
| 14.Trending / Explore** | Khám phá nội dung phổ biến, hashtag nổi bật. |
| 15.Analytics cho user (optional) | Thống kê lượt like, comment, follow. |
| 16.Push notification nâng cao** | Thông báo tương tác, sự kiện đặc biệt, tin nhắn mới. |

17. Upload/Compression ảnh – video
    Resize ảnh trước upload
    Compressed video (bắt buộc nếu không Firebase Storage nổ chi phí)
    Tối ưu chất lượng để feed tải nhanh

18. Loading states + caching
    Load skeleton
    Cache feed để xem offline
    Preload hình ảnh

19. Report nội dung / người dùng
    Để tránh spam hoặc nội dung xấu.

20. Admin panel (có thể rất đơn giản)

    Quản lý:
    Người dùng bị report
    Bài viết vi phạm
    Spam account

21. Edit bài viết sau khi đăng
    (Cơ bản IG cũng cho chỉnh description.)

22. Dark Mode / Theme
    Android dễ làm qua Material Theme.

23. Offline Mode cơ bản
    Firebase có hỗ trợ offline cho Firestore.

24. Xem chi tiết người follow / following
    Như:
    Gợi ý follow thêm
    Ai follow bạn gần đây

25. Trạng thái hoạt động (Online/Offline / Last seen)
26. Typing indicator
27. Seen message
28. Gửi ảnh/video trong chat
29. Push notification tin nhắn realtime
30. Thuật toán đề xuất bài viết
    Dựa trên tương tác
    Dựa trên hashtag
    Dựa trên bạn bè follow chung
31. Pagination + Lazy loading
    Để feed mượt, không lag.
32. Lưu draft bài viết
    Khi người dùng đang viết mà thoát app.

33. Xác minh người dùng (Verify badge mini) – optional
34. Multi-login detection
    Ví dụ đăng nhập thiết bị khác → gửi thông báo.
35. Rate limiting
    Ngăn spam like/comment.
36. Chống spam bot
    Ví dụ:
    Kiểm tra thời gian đăng ký
    Giới hạn follow nhanh
37. Firestore rules (security rules cực quan trọng)
    Đảm bảo:
    User không thể chỉnh sửa dữ liệu người khác
    User chỉ edit profile chính họ
    Bài viết thuộc đúng userId
    Mình thấy nhiều bạn quên mục này → lộ dữ liệu rất nguy hiểm.
