# Quy tắc cho AI agent và người phát triển

## Ranh giới cứng của giai đoạn 1

- Không có booking, thanh toán, giữ chỗ, đặt cọc hay tình trạng chỗ trống thật ở API, DB, UI. Có test chặn: `NoBookingScopeTests` và `no-booking-scope.test.ts`. Không nới các test này nếu PO chưa đồng ý.
- Giá, giờ mở cửa, tình trạng dịch vụ luôn đi kèm ngày kiểm tra (`checked_at`) và câu lưu ý "thông tin tham khảo, có thể thay đổi".
- Không bịa dữ liệu, ảnh, đánh giá. Chưa có dữ liệu thật thì để `UNKNOWN` hoặc `DRAFT` và không publish.
- Dữ liệu mẫu chỉ dùng để test và phải gắn nhãn test-only. Dữ liệu thật do Phòng Data bàn giao.
- Tài khoản khách và tài khoản CMS là hai hệ thống riêng.
- Không xây tính năng của giai đoạn 2 và 3.

## Quy tắc chi tiết

Đọc file tương ứng trong `.claude/rules/` trước khi sửa backend, frontend hoặc test. Claude Code tự nạp các file này; công cụ khác cần tự mở.

## Cách làm việc

- Mỗi task: ticket, tiêu chí nghiệm thu, code, test, tự review, PR. Phạm vi thay đổi giữa chừng thì dừng và hỏi PO.
- Không ghi "Pass" hay "Done" khi chưa chạy test. Kết quả QA phải có bằng chứng.
- Deploy staging và production là hai bước, mỗi bước cần PO xác nhận riêng. Backup DB và media trước khi deploy.
- Pin phiên bản chính xác. GitHub Actions pin theo SHA. Công cụ, MCP, hook mới phải được duyệt và ghi vào `docs/tooling-manifest.md`.
- Không commit secret. **Repo đang public**: không đưa ngân sách, hợp đồng, thông tin cá nhân hay dữ liệu chưa được phép công bố lên đây.
- Mỗi lần publish hoặc unpublish phải xóa đúng cache liên quan.

Tài liệu ở `docs/` có trạng thái ở đầu file. Bản `DRAFT` chưa được dùng làm cơ sở để code.
