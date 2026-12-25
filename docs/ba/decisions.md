# Quyết định và câu hỏi mở

`D-xx` là quyết định đã chốt, `BQ-xx` là câu hỏi còn mở. Câu hỏi mở chặn phần việc liên quan. Khi chốt, chuyển thành `D-xx` mới và cập nhật tài liệu bị ảnh hưởng trong cùng PR.

## 1. Đã chốt

D-01 đến D-08 theo brief triển khai. Từ D-09 theo trao đổi với PO ngày 2026-12-24.

| Mã | Quyết định |
|---|---|
| D-01 | Giai đoạn 1 chỉ là web thông tin: không đặt chỗ, thanh toán, giữ chỗ, đặt cọc, tình trạng còn chỗ |
| D-02 | Next.js, Java Spring Boot, PostgreSQL + PostGIS, Redis, MapLibre. Đổi công nghệ phải hỏi PO |
| D-03 | CMS tự xây trên Spring Boot, không dùng Directus hoặc Strapi |
| D-04 | Song ngữ Anh và Việt |
| D-05 | Tài khoản khách là P1, không chặn go-live, tách khỏi tài khoản CMS |
| D-06 | Dữ liệu thật do Phòng Data cung cấp; không tự tạo dữ liệu, ảnh, đánh giá |
| D-07 | Go-live mục tiêu 14/03/2027, chậm nhất 28/03/2027 |
| D-08 | Deploy staging và production là hai bước, PO xác nhận riêng từng bước |
| D-09 | Giao diện CMS dùng Thymeleaf trong Spring Boot (từ BQ-01) |
| D-10 | Duyệt một bước theo quyền, cùng cách với `pps-education`: gửi duyệt, rồi duyệt hoặc từ chối kèm lý do; từ chối thì về nháp; duyệt được theo lô. Người có quyền duyệt được duyệt cả bài mình soạn, nhật ký ghi rõ người gửi và người duyệt (từ BQ-02) |
| D-11 | Phạm vi khu vực chỉ gồm Hà Giang, dọc cung Loop: TP Hà Giang, Quản Bạ, Yên Minh, Lũng Cú, Đồng Văn, Mèo Vạc, Du Già (từ BQ-04) |
| D-12 | Tạm thời chưa đặt hạn kiểm tra lại. `check_due_at` để trống được, quá hạn chỉ nhắc, không tự gỡ bài (từ BQ-10) |
| D-13 | Có trang riêng cho từng khu vực, thời gian tham quan và mẹo ở địa điểm, bữa ăn và nơi nghỉ đêm theo ngày, bảng theo tháng, hỏi đáp (từ BQ-11) |
| D-14 | Đưa chợ tình Khâu Vai vào, xếp ở khu vực Mèo Vạc (từ BQ-12) |
| D-15 | Duyệt [ERD](data-dictionary-erd.md), gồm danh bạ có tọa độ và tuyến xe khách tham khảo (từ BQ-03) |
| D-16 | Use case bắt buộc phía khách: tìm kiếm, xem thông tin, chọn dịch vụ, lập lộ trình, đăng ký và đăng nhập, lưu, xuất và chia sẻ lộ trình. Phía quản trị: CRUD dữ liệu, quản lý hồ sơ khách và lộ trình khách. "Chọn dịch vụ" là thêm vào lộ trình, không phải đặt chỗ (từ BQ-15) |
| D-17 | Có khi go-live: tìm kiếm, chọn dịch vụ, lập và xuất lộ trình, không cần tài khoản. Ngay sau go-live: đăng ký, lưu, chia sẻ, quản lý khách. Giữ D-05 và D-07 (từ BQ-18) |
| D-18 | Đăng nhập CMS: mật khẩu từ 12 ký tự; sai 5 lần thì khóa 15 phút; phiên hết hạn sau 8 giờ không dùng; liên kết đặt mật khẩu có hạn 24 giờ (từ BQ-16) |
| D-19 | Có bảng chuyển hướng để đường dẫn cũ sang đường dẫn mới khi đổi slug (từ BQ-13) |
| D-20 | Ảnh đang hiển thị mà hết quyền thì tự ẩn riêng ảnh đó, bài vẫn hiện, CMS nhắc thay ảnh (từ BQ-14) |
| D-21 | Người đọc báo thông tin sai qua địa chỉ email ở cuối trang, không làm form (từ BQ-17) |
| D-22 | Hồ sơ khách gồm email, tên hiển thị, ngôn ngữ, trạng thái. Không thu số điện thoại, giấy tờ (từ BQ-19) |
| D-23 | Ảnh lấy đủ dùng, không giữ mức 15 MB. Trần kỹ thuật để bảo vệ máy chủ: JPEG và PNG, 50 MB và 65 triệu điểm ảnh; nhắc trước khi hết quyền 30 ngày. Đổi được trong `application.yml` (từ BQ-20) |
| D-24 | Tên website là **Hà Giang Atlas**. Logo đơn giản: hình tỉnh Hà Giang (địa giới trước 07/2025) một màu ngọc, một cung đường trắng dẫn tới ghim vàng ở phía bắc; đường viền rút gọn từ Natural Earth (phạm vi công cộng), chỉ để nhận diện, không dùng làm bản đồ (PO đổi ngày 2026-12-25). Màu: xanh núi `#0F4C4A`, xanh Nho Quế `#2A8A80`, vàng cung đường `#F7C52B`, nền sương `#F0F6F4`. Trang có nền tối dùng `#0A2F2E`, chữ `#F4FAF8` và `#CFE5DF`, sắc ngọc nhạt `#5FB3A3`, `#3AA396`, `#1F7A71`. Tên miền và nhãn hiệu chưa tra cứu, phải kiểm tra trước go-live (từ BQ-07) |
| D-25 | Hiệu ứng chữ kính vỡ ở tiêu đề do dự án tự viết, không dùng mã của React Bits Pro |
| D-26 | Địa điểm trong lịch trình bị gỡ thì vẫn hiện tên dạng chữ thường, bỏ liên kết. Tên lấy từ bản công khai cuối cùng, không lấy từ bản nháp |
| D-27 | "Cẩm nang nên đọc trước" ở trang chủ là các bài chủ đề giấy phép, bằng lái, an toàn |
| D-28 | Số chỗ ở, quán ăn của khu vực không tính nơi được báo đã đóng cửa |
| D-29 | "Ở gần" là tối đa 6 nơi gần nhất trong 20 km theo đường chim bay, không gồm dịch vụ được báo đã đóng cửa |
| D-30 | Sửa nguồn, tên và vị trí làng, vị trí khu vực, quyền ảnh thì đổi ngay trên trang công khai, không qua duyệt; nhật ký ghi lại |
| D-31 | Duyệt [sitemap và quy tắc URL](ia-sitemap.md). Dịch vụ chỉ có trang danh sách, không có trang riêng |

## 2. Còn mở

| Mã | Câu hỏi | Người trả lời | Chặn | Đề xuất |
|---|---|---|---|---|
| BQ-03 | Mẫu CSV có khớp dữ liệu thực địa không? Danh sách giá trị cho độ khó của lịch trình và loại xe khách? | Phòng Data | HG-08 | |
| BQ-05 | Dùng nguồn tile bản đồ nào? | PO | HG-10 | OpenFreeMap khi phát triển, thử PMTiles cho production, xem [ADR-0002](../adr/0002-map.md) |
| BQ-06 | Sáu câu hỏi pháp lý trong [charter](charter.md) | Luật sư | HG-10, HG-14 | |
| BQ-08 | RPO 24 giờ và RTO 4 giờ có phù hợp không? | PO | HG-11 | |
| BQ-09 | KPI tháng 1, 2, 3? | PO | HG-12 | Danh sách chỉ số trong [BRD](BRD.md) |
