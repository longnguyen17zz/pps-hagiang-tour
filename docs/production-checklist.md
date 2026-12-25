# Checklist trước khi merge và go-live

## 1. Duyệt code (mỗi PR)

Câu hỏi chung: nếu dữ liệu lớn gấp 1.000 lần hoặc dịch vụ ngoài chậm gấp 1.000 lần thì cái gì phình ra vô hạn?

**P0, không đạt thì không merge**

- [ ] Đã chạy chấm chéo `/hg-cross-review`; mỗi phát hiện đã sửa hoặc ghi lý do để lại.
- [ ] Không có secret trong code, log hoặc response. SQL dùng tham số.
- [ ] Kiểm tra quyền trên đúng bản ghi, không chỉ kiểm tra đã đăng nhập.
- [ ] API công khai lọc `PUBLISHED` ngay trong câu truy vấn.
- [ ] Mọi lời gọi ra ngoài có timeout. Danh sách có phân trang và giới hạn kích thước trang. Upload có giới hạn dung lượng.
- [ ] Transaction ngắn, không bao quanh lời gọi HTTP hoặc tải file.
- [ ] Hai người sửa cùng lúc không ghi đè nhau.
- [ ] Không nuốt exception. Cache có TTL và được xóa sau khi commit.
- [ ] Migration chạy được với phiên bản ứng dụng liền trước.

**P1, sửa trước khi deploy**

- [ ] Log có mã request, không có thông tin cá nhân. Có metric cho lỗi và độ trễ.
- [ ] Tắt êm (graceful shutdown), health check đúng, heap khớp giới hạn container (ảnh 64 triệu điểm dùng tới 1,4 GB, nên cấp backend 2 GB).
- [ ] Rollback đã được nghĩ tới và ghi trong PR.

**P2, có thể ghi nợ kỹ thuật**

- [ ] Không có N+1. Cột lọc có index, đã xem `EXPLAIN`.
- [ ] Không thừa trừu tượng, không thêm thư viện vô cớ, không có code chết.

## 2. Go-live (P0)

Chỉ đánh dấu đạt khi có bằng chứng (link CI, log hoặc ảnh chụp).

| # | Hạng mục | Trạng thái | Bằng chứng |
|---|---|---|---|
| 1 | Responsive trên iOS Safari, Android Chrome, desktop | Chưa test | |
| 2 | Dùng được bằng bàn phím; ảnh có alt text | Chưa test | |
| 3 | Chỉ hiển thị nội dung đã publish, có nguồn, quyền và ngày kiểm tra | Chưa test | |
| 4 | Bản đồ lỗi thì còn danh sách; có ghi công nhà cung cấp | Chưa test | |
| 5 | Không có CTA, form, API đặt chỗ hoặc thanh toán | Chưa test | Có test tự động, cần rà tay trước go-live |
| 6 | CMS: nháp không công khai; chỉ PUBLISHER publish; có nhật ký; unpublish và khôi phục được | Chưa test | |
| 7 | API từ chối thiếu trường, sai vai trò, sai ID và không lộ dữ liệu nội bộ | Chưa test | |
| 8 | Canonical, hreflang đúng; sitemap chỉ có trang đã publish | Chưa test | |
| 9 | Đã bỏ `noindex` toàn site khi go-live | Chưa test | |
| 10 | Analytics có đồng ý, từ chối được, không có PII | Chưa test | |
| 11 | Sai vai trò, XSS, rate limit; secret không lộ qua log hoặc response | Chưa test | |
| 12 | Khôi phục backup thật ít nhất một lần | Chưa test | |
| 13 | Diễn tập rollback trên staging | Chưa test | |
| 14 | Đã tra cứu tên miền và nhãn hiệu cho "Hà Giang Atlas" (D-24) | Chưa làm | |
| 15 | LCP trên mobile đạt NFR-PERF-01, đo khi hiệu ứng tiêu đề đang bật | Chưa đo | |
| 16 | Nginx gửi đúng `Host`, `X-Forwarded-Proto` và nối IP người đọc vào cuối `X-Forwarded-For`; chặn `/api/internal/` từ ngoài. Thiếu IP thì mọi người đọc dùng chung một hạn mức API | Chưa làm (HG-11) | |
| 17 | `INTERNAL_API_SECRET` đặt giống nhau ở backend và web; publish thử một bài thấy trang công khai đổi ngay | Chưa làm (HG-11) | |
