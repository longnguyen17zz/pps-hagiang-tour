# 03. SRS – Đặc tả yêu cầu phần mềm

**Trạng thái: DRAFT, chờ PO duyệt**

## Vòng đời nội dung

`DRAFT` → `IN_REVIEW` → `PUBLISHED` → `ARCHIVED`

- Người duyệt có thể trả bài từ `IN_REVIEW` về `DRAFT` kèm lý do.
- Sửa bài đang publish sẽ tạo bản nháp mới; bản công khai giữ nguyên đến khi bản mới được duyệt.
- Unpublish có hiệu lực ngay, kể cả với cache.
- Người duyệt không được duyệt bài do chính mình soạn.

## Quyền trong CMS

| Thao tác | EDITOR | PUBLISHER | ADMIN |
|---|---|---|---|
| Tạo, sửa nháp, gửi duyệt | ✓ | ✓ | |
| Publish, unpublish, khôi phục phiên bản | | ✓ | |
| Quản lý tài khoản, vai trò | | | ✓ |
| Xem nhật ký | | ✓ | ✓ |

ADMIN không tự publish được. Một người có thể giữ nhiều vai trò, nhưng vẫn không được tự duyệt bài của mình.

## Yêu cầu chức năng

| Mã | Tiêu chí nghiệm thu | Nguồn |
|---|---|---|
| FR-01 Địa điểm | Lọc theo khu vực và loại. Trang chi tiết có mô tả, ảnh kèm ghi công, tọa độ, nguồn, ngày kiểm tra | BR-01, 03 |
| FR-02 Lịch trình | Hiển thị theo ngày, thứ tự điểm dừng, khoảng cách và thời gian ước tính, mức độ khó | BR-02 |
| FR-03 Bản đồ | Hiển thị điểm và tuyến. Bản đồ lỗi hoặc mạng yếu thì còn danh sách dùng được. Có ghi công nhà cung cấp | BR-02 |
| FR-04 Dịch vụ | Hiển thị tên, loại, liên hệ, khoảng giá tham khảo, ngày kiểm tra. Không có thông tin chỗ trống. Không có form gửi yêu cầu | BR-07 |
| FR-05 Cẩm nang | Bài viết theo chủ đề, liên kết tới địa điểm và lịch trình | BR-01 |
| FR-06 Ngôn ngữ | URL riêng cho `/en` và `/vi`. Bản dịch chưa publish thì không hiện liên kết và không tạo trang trống | BR-04 |
| FR-07 Publish | Từ chối publish khi thiếu nguồn, ngày kiểm tra hoặc khi ảnh thiếu quyền hay hết hạn | BR-05, 06 |
| FR-08 Nhật ký | Ghi ai, lúc nào, làm gì, trạng thái trước và sau. Không sửa, không xóa được từ CMS | BR-05 |
| FR-09 Nhắc hạn | CMS liệt kê nội dung quá hạn kiểm tra và ảnh sắp hết quyền | BR-03, 06 |
| FR-10 SEO | Canonical, hreflang, sitemap chỉ có trang đã publish, dữ liệu có cấu trúc | BR-08 |
| FR-11 Analytics | Không tải script đo lường khi chưa có đồng ý. Người dùng rút lại đồng ý được | BR-09 |
| FR-12 Tài khoản khách (P1) | Đăng ký bằng email, lưu lộ trình, tạo và thu hồi liên kết chia sẻ chỉ đọc, xóa tài khoản | BR-10 |

## Yêu cầu phi chức năng

| Mã | Yêu cầu |
|---|---|
| NFR-01 Hiệu năng | Mobile, phân vị 75: LCP ≤ 2,5 giây, INP ≤ 200 ms, CLS ≤ 0,1 |
| NFR-02 Tiếp cận | WCAG 2.2 mức AA cho các màn hình chính |
| NFR-03 Bảo mật | Mặc định từ chối, giới hạn tần suất đăng nhập và API, lọc HTML ở nội dung CMS, lỗi không lộ chi tiết nội bộ |
| NFR-04 Sao lưu | Backup DB và media hàng ngày. Khôi phục thử thành công trước go-live. RPO 24 giờ, RTO 4 giờ (đề xuất, PO xác nhận) |
| NFR-05 Trình duyệt | iOS Safari, Android Chrome và trình duyệt desktop phổ biến, hai phiên bản gần nhất |
| NFR-06 Riêng tư | Không ghi email, IP đầy đủ hay token vào log và analytics |
