========================================================================
G3 CHAT - ỨNG DỤNG NHẮN TIN ANDROID (ĐỒ ÁN CUỐI KỲ LẬP TRÌNH DI ĐỘNG)
========================================================================

1. GIỚI THIỆU ĐỀ TÀI
--------------------
G3 Chat là ứng dụng nhắn tin thời gian thực trên nền tảng Android (Java),
<<<<<<< HEAD
sử dụng Firebase Authentication (đăng nhập/đăng ký bằng Email & Mật khẩu hoặc
Số điện thoại + OTP), Firebase Realtime Database (lưu trữ người dùng, bạn bè,
phòng chat, tin nhắn) và Supabase Storage (lưu trữ ảnh đại diện và tệp multimedia).
=======
sử dụng Firebase Authentication (đăng nhập bằng số điện thoại + OTP),
Firebase Realtime Database (lưu trữ người dùng, bạn bè, phòng chat, tin nhắn)
và Supabase Storage (lưu trữ ảnh đại diện và tệp multimedia).
>>>>>>> 39dbfa31ba9c1a0085bcb0936944cd7de35472de

2. CÁC TÍNH NĂNG ĐÃ HOÀN THIỆN
------------------------------
[Chức năng cơ bản]
<<<<<<< HEAD
- Đăng nhập / đăng ký bằng Email & Mật khẩu hoặc Số điện thoại + mã OTP
  (tự động nhận diện tài khoản cũ để vào thẳng màn hình chính).
- Quản lý tài khoản: xem/cập nhật tên hiển thị, đổi ảnh đại diện, đăng xuất,
  hiển thị SĐT hoặc Email tương ứng trên trang cá nhân của mình và người khác.
=======
- Đăng nhập / đăng ký bằng Số điện thoại + mã OTP (tự động nhận diện tài khoản
  cũ để vào thẳng màn hình chính).
- Quản lý tài khoản: xem/cập nhật tên hiển thị, đổi ảnh đại diện, đăng xuất,
  xem trang cá nhân của người dùng khác.
>>>>>>> 39dbfa31ba9c1a0085bcb0936944cd7de35472de
- Hệ thống Bạn bè & Lời mời kết bạn: gửi/hủy lời mời, chấp nhận/từ chối,
  chặn nhắn tin 1-1 khi chưa là bạn bè.
- Tìm kiếm người dùng: tìm bạn bè theo tên hoặc tìm người lạ theo số điện thoại.
- Chat trực tiếp (1-1) thời gian thực & danh sách cuộc trò chuyện gần đây.
- Chat nhóm: tạo nhóm từ danh sách bạn bè, xem thông tin & số lượng thành viên,
  mọi thành viên có thể thêm bạn bè của mình vào nhóm; trưởng nhóm có quyền
  chuyển trưởng nhóm, xóa thành viên, giải tán nhóm; thành viên có thể rời nhóm.

[Chức năng nâng cao & Tương tác]
- Đa ngôn ngữ Anh - Việt (chuyển đổi trực tiếp trong mục Tài khoản).
- Gửi tin nhắn Multimedia & File (Hình ảnh, Video, Audio, PDF, DOCX, XLSX, ZIP...)
  tối đa 100MB qua Supabase Storage.
- Hỗ trợ xoay màn hình & màn hình lớn/Tablet (sw600dp), giữ trạng thái dữ liệu.
- Trạng thái Online / Offline / Hoạt động lần cuối & Đang nhập (Typing...).
- Trạng thái tin nhắn: Đã gửi, Đã xem (1-1 và đếm số người đã xem trong nhóm).
- Tương tác tin nhắn: Thả cảm xúc (👍, ❤️, 😂), Trả lời (Reply), Chuyển tiếp
  (Forward), Chỉnh sửa tin nhắn, Xóa phía mình, Thu hồi cả hai bên, Ghim tin
  nhắn quan trọng, Tìm kiếm & lọc tin nhắn theo từ khóa/loại tệp.

[Kiểm thử]
- Unit Test bằng JUnit4 kiểm tra chuẩn hóa SĐT, tạo ID phòng chat, định dạng
  thời gian, các model dữ liệu và helper Supabase Storage.

3. CÔNG NGHỆ SỬ DỤNG
--------------------
- Ngôn ngữ: Java 11, XML (ViewBinding, Material Components, Navigation Component)
- Min SDK: 26 | Target SDK: 37
- Backend & Database: Firebase Authentication, Firebase Realtime Database
- Lưu trữ tệp (Storage): Supabase Storage REST API
- Kiểm thử: JUnit 4

4. CẤU TRÚC THƯ MỤC CHÍNH
-------------------------
app/src/main/java/vn/edu/course/chat/
  ├── activities/     (MainActivity, AuthActivity, ChatActivity, SearchUserActivity,
  │                    CreateGroupActivity, GroupInfoActivity, FriendsActivity,
  │                    UserProfileActivity)
  ├── adapters/       (ChatAdapter, RecentChatAdapter, SearchUserAdapter,
  │                    GroupMemberAdapter)
  ├── fragments/      (SplashFragment, LoginFragment, OTPFragment, UserDetail,
  │                    ChatFragment, ProfileFragment)
  ├── models/         (Users, ChatRoomModel, MessageModel)
  ├── viewmodels/     (AuthViewModel)
  ├── Utils.java
  ├── ImageLoader.java
  └── SupabaseStorageHelper.java

app/src/test/java/vn/edu/course/chat/
  ├── ChatAppUnitTest.java
  └── ExampleUnitTest.java

5. PHÂN CÔNG THÀNH VIÊN (5 THÀNH VIÊN - 20% / NGƯỜI)
----------------------------------------------------
<<<<<<< HEAD
- Thành viên 1 (20%): Xác thực Email/Mật khẩu & SĐT/OTP, Splash, kiểm tra tài khoản cũ, Utils & Users.
=======
- Thành viên 1 (20%): Xác thực SĐT/OTP, Splash, kiểm tra tài khoản cũ, Utils & Users.
>>>>>>> 39dbfa31ba9c1a0085bcb0936944cd7de35472de
- Thành viên 2 (20%): MainActivity, danh sách chat gần đây, tìm kiếm & hệ thống kết bạn.
- Thành viên 3 (20%): Chat 1-1 real-time, Online/Typing/Seen, tương tác & lọc tin nhắn.
- Thành viên 4 (20%): Tạo & quản lý nhóm chat, quản lý Profile, xem Profile, đa ngôn ngữ.
- Thành viên 5 (20%): Supabase Storage (Avatar & Multimedia), ImageLoader, xoay màn hình/Tablet, Unit Test.

6. HƯỚNG DẪN CÀI ĐẶT & CHẠY DỰ ÁN
---------------------------------
1. Clone repository về máy và mở bằng Android Studio.
2. Đảm bảo file `app/google-services.json` đã cấu hình đúng project Firebase
<<<<<<< HEAD
   (bật Email/Password Auth, Phone Auth, Realtime Database và thêm SHA-1/SHA-256).
   Lưu ý: Với gói Firebase Spark (miễn phí), sử dụng Email/Mật khẩu hoặc thêm
   số vào mục "Phone numbers for testing" để test OTP (SMS thật yêu cầu gói Blaze).
=======
   (bật Phone Auth và Realtime Database).
>>>>>>> 39dbfa31ba9c1a0085bcb0936944cd7de35472de
3. Trên Supabase Dashboard, tạo public bucket `chat-media` và bật Storage
   Policies cho phép `SELECT` và `INSERT` với role `anon`.
4. Chạy Unit Test:
   ./gradlew testDebugUnitTest
5. Build APK debug:
   ./gradlew assembleDebug

7. KHAI BÁO SỬ DỤNG CÔNG CỤ AI (THEO QUY ĐỊNH LIÊM CHÍNH HỌC THUẬT)
--------------------------------------------------------------------
Nhóm có sử dụng công cụ AI để hỗ trợ học tập, gợi ý kiến trúc, hoàn thiện
một số tính năng nâng cao (tương tác tin nhắn, quản lý nhóm, kết bạn, tích hợp
Supabase Storage, đa ngôn ngữ, tối ưu xoay màn hình/Tablet) và viết Unit Test.
Tất cả thành viên đều đã đọc hiểu và chịu trách nhiệm giải thích phần mã nguồn
được phân công khi vấn đáp.
========================================================================
