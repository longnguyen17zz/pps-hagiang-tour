# Hướng dẫn kiểm thử

Lệnh chạy nằm trong [README](../README.md). Điều kiện merge và go-live nằm trong [production-checklist.md](production-checklist.md).

## 1. Nguyên tắc

1. Test theo yêu cầu (`FR-*`) và use case, không theo cảm tính.
2. Ưu tiên theo rủi ro: lộ bài nháp, phân quyền, quyền ảnh, thông tin sai hoặc cũ, rồi mới tới hiển thị.
3. Kiểm tra hành vi qua HTTP hoặc giao diện, không kiểm tra biến nội bộ.
4. Mỗi lỗi tìm thấy có một test tái hiện: fail trước khi sửa, pass sau khi sửa.
5. Không sửa test cho khớp với code sai. Tài liệu không nói rõ thì hỏi.
6. Mỗi test tự tạo dữ liệu, không phụ thuộc thứ tự, giờ máy hay mạng ngoài.

## 2. Tầng kiểm thử

Đặt test ở tầng thấp nhất đủ bắt được lỗi.

| Tầng | Kiểm tra | Công cụ |
|---|---|---|
| Unit | Quy tắc, validator, đọc CSV | JUnit 5, Vitest |
| Tích hợp | API → DB, phân quyền, migration, cache | Spring Boot Test, MockMvc, Testcontainers (PostGIS, Redis thật) |
| Component | Hiển thị, trạng thái tải, lỗi, rỗng | Vitest, Testing Library |
| E2E | Luồng chính trên mobile và desktop | Playwright, DB tạo mới mỗi lần chạy (thêm ở HG-09) |

## 3. Chọn ca kiểm thử

| Kỹ thuật | Ví dụ trong dự án |
|---|---|
| Phân lớp | Ảnh còn quyền, hết quyền, không rõ quyền |
| Giá trị biên | Ảnh hết hạn đúng hôm nay; trang cuối; tọa độ ở rìa khu vực |
| Bảng quyết định | Publish: có nguồn? có ngày kiểm tra? ảnh hợp lệ? người duyệt khác người soạn? |
| Chuyển trạng thái | Cả chuyển sai: `DRAFT` thẳng sang `PUBLISHED`, sửa bài `ARCHIVED` |
| Đoán lỗi | Tiếng Việt có dấu, emoji, chuỗi rỗng, bấm gửi hai lần, CSV có BOM |

## 4. Kiểm thử bảo mật

Chỉ thử trên máy local và trong test tự động, không dùng dữ liệu thật của người dùng.

- **Phân quyền:** mọi endpoint thử với không đăng nhập, sai vai trò và ID của người khác.
- **Lộ dữ liệu:** API công khai không trả bài nháp, người soạn, ghi chú nội bộ. Lỗi không có stack trace hay câu SQL.
- **Gán trường trái phép:** gửi thêm `status`, `reviewed_by`, `roles` trong body thì bị bỏ qua hoặc từ chối.
- **XSS:** `<script>`, `<img onerror>`, link `javascript:` trong Markdown, tên địa điểm và file CSV.
- **Upload:** sai loại file, ảnh quá lớn, tên file chứa `../`.
- **Phiên:** token khách không vào được CMS; đăng xuất thì phiên hết hiệu lực; đăng nhập sai nhiều lần bị giới hạn.

## 5. Sau publish và unpublish

Luôn kiểm tra trang công khai, danh sách, bản đồ và sitemap đã đổi theo. Đây là chỗ cache dễ để lại dữ liệu cũ.

## 6. Báo cáo lỗi

| Mức | Nghĩa |
|---|---|
| Nghiêm trọng | Lộ dữ liệu, vượt quyền, mất dữ liệu |
| Cao | Bài nháp ra công khai, thông tin sai về an toàn hoặc đường đi |
| Trung bình | Lỗi chức năng có cách vượt qua |
| Thấp | Hiển thị, câu chữ |

Mỗi báo cáo gồm: mã yêu cầu, các bước, kết quả mong đợi, kết quả thực tế, bằng chứng. Phần nào chưa kiểm tra thì ghi rõ.
