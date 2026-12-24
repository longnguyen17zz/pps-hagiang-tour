# Checklist QA P0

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
