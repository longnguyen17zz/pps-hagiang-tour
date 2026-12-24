# Quyết định và câu hỏi mở

`D-xx` là quyết định đã chốt, `BQ-xx` là câu hỏi còn mở. Câu hỏi mở chặn phần việc liên quan. Khi chốt, chuyển thành `D-xx` mới và cập nhật tài liệu bị ảnh hưởng trong cùng PR.

## 1. Đã chốt (theo brief triển khai của PO)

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

## 2. Còn mở

| Mã | Câu hỏi | Người trả lời | Chặn | Đề xuất |
|---|---|---|---|---|
| BQ-01 | Giao diện CMS dựng bằng gì? | PO | HG-05 | Thymeleaf, xem [ADR-0001](../adr/0001-cms.md) |
| BQ-02 | Có cấm người duyệt tự duyệt bài của mình không? | PO | HG-04, HG-05 | Có. Phòng Data cần ít nhất hai tài khoản |
| BQ-03 | ERD và mẫu CSV bàn giao đã khớp dữ liệu thực địa chưa? | Phòng Data | HG-04, HG-08 | |
| BQ-04 | Danh sách khu vực du lịch gồm những gì sau sáp nhập tỉnh? | PO, Phòng Data | HG-04 | Điều hướng theo khu vực, lưu địa chỉ mới riêng |
| BQ-05 | Dùng nguồn tile bản đồ nào? | PO | HG-10 | Thử PMTiles trước, xem [ADR-0002](../adr/0002-map.md) |
| BQ-06 | Sáu câu hỏi pháp lý trong [charter](charter.md) | Luật sư | HG-10, HG-14 | |
| BQ-07 | Tên, logo, màu và phong cách thiết kế? | PO | HG-03 | |
| BQ-08 | RPO 24 giờ và RTO 4 giờ có phù hợp không? | PO | HG-11 | |
| BQ-09 | KPI tháng 1, 2, 3? | PO | HG-12 | Danh sách chỉ số trong [BRD](BRD.md) |
| BQ-10 | Hạn kiểm tra lại cho từng loại nội dung là bao lâu? | Phòng Data | HG-05 | |
