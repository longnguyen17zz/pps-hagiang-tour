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

## 2. Còn mở

| Mã | Câu hỏi | Người trả lời | Chặn | Đề xuất |
|---|---|---|---|---|
| BQ-03 | ERD và mẫu CSV bàn giao đã khớp dữ liệu thực địa chưa? | Phòng Data | HG-04, HG-08 | |
| BQ-05 | Dùng nguồn tile bản đồ nào? | PO | HG-10 | OpenFreeMap khi phát triển, thử PMTiles cho production, xem [ADR-0002](../adr/0002-map.md) |
| BQ-06 | Sáu câu hỏi pháp lý trong [charter](charter.md) | Luật sư | HG-10, HG-14 | |
| BQ-07 | Tên, logo, màu và phong cách thiết kế? | PO | HG-03 | |
| BQ-08 | RPO 24 giờ và RTO 4 giờ có phù hợp không? | PO | HG-11 | |
| BQ-09 | KPI tháng 1, 2, 3? | PO | HG-12 | Danh sách chỉ số trong [BRD](BRD.md) |
| BQ-11 | Có thêm trang khu vực và các trường gợi ý cho người đi không? Gồm: trang cho từng khu vực (đi đâu, ăn gì, đi lại), thời gian tham quan và mẹo ở địa điểm, bữa ăn và nơi nghỉ đêm theo ngày ở lịch trình, bảng theo tháng, hỏi đáp | PO | HG-03, HG-04 | Có. Vẫn là thông tin, nhưng thêm việc cho Phòng Data |
| BQ-12 | Chợ tình Khâu Vai nằm ngoài khung PO khoanh trên bản đồ, có đưa vào không? | PO | HG-08 | Có, xếp vào khu vực Mèo Vạc |
