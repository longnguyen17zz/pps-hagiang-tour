# SRS – Đặc tả yêu cầu phần mềm

**Trạng thái: đã được PO duyệt ngày 2026-12-24**

| Phiên bản | Ngày | Nội dung |
|---|---|---|
| v0.1 | 2026-12-24 | Bản đầu |
| v0.2 | 2026-12-24 | Đổi mã yêu cầu theo phân hệ, thêm ma trận truy vết, FR-CMS-05 và FR-CMS-06 |
| v0.3 | 2026-12-24 | D-09 đến D-12: duyệt một bước theo quyền, duyệt theo lô, bảy khu vực, hạn kiểm tra để trống được |
| v0.4 | 2026-12-24 | D-13, D-14: trang khu vực, xe khách, bảng tháng, hỏi đáp, nguồn ảnh |
| v0.5 | 2026-12-24 | Theo bộ use case mới: thêm trang chủ, đăng nhập và tài khoản CMS, quản lý nguồn và khu vực, tìm kiếm trong CMS |
| v0.6 | 2026-12-24 | D-16: tìm kiếm, tự lập và xuất lộ trình, CRUD, quản lý hồ sơ và lộ trình khách |

## 1. Thuật ngữ

| Thuật ngữ | Nghĩa |
|---|---|
| Nội dung | Khu vực, địa điểm, lịch trình, dịch vụ hoặc bài cẩm nang |
| Ngày kiểm tra (`checked_at`) | Ngày thông tin được xác nhận ngoài thực tế hoặc từ nguồn chính thức |
| Dịch vụ tham khảo | Thông tin liên hệ của bên thứ ba; website không nhận đặt chỗ |
| Khu vực | Một trong bảy vùng du lịch dọc cung Loop ([D-11](ba/decisions.md)), không phải đơn vị hành chính |

## 2. Vai trò

Người đọc và khách có tài khoản (P1) thuộc web công khai. CMS có ba vai trò:

| Thao tác | EDITOR | PUBLISHER | ADMIN |
|---|---|---|---|
| Tạo, sửa nháp, gửi duyệt, nhập CSV | ✓ | ✓ | |
| Quản lý ảnh, nguồn, khu vực, làng | ✓ | ✓ | |
| Publish, unpublish, khôi phục phiên bản | | ✓ | |
| Quản lý tài khoản, vai trò | | | ✓ |
| Quản lý hồ sơ khách, lộ trình khách (P1) | | | ✓ |
| Xem nhật ký | | ✓ | ✓ |

Một người có thể giữ nhiều vai trò. PUBLISHER được duyệt cả bài do mình soạn; nhật ký luôn ghi người gửi và người duyệt ([D-10](ba/decisions.md)).

## 3. Vòng đời nội dung

`DRAFT` → `IN_REVIEW` → `PUBLISHED` → `ARCHIVED`

- Duyệt một bước. Từ chối thì bài về `DRAFT`, bắt buộc có lý do. Đề xuất đã được quyết định thì không quyết định lại được.
- Sửa bài đang publish tạo bản nháp mới; bản công khai giữ nguyên đến khi bản mới được duyệt.
- Unpublish có hiệu lực ngay, kể cả với cache.

## 4. Yêu cầu chức năng

### Khu vực, địa điểm, lịch trình, bản đồ

| Mã | Tiêu chí nghiệm thu |
|---|---|
| FR-REGION-01 Trang khu vực | Trả lời nhanh, đi đâu, ăn gì, chỗ ở tham khảo, đi lại, thời tiết, lưu ý, hỏi đáp. Phần chưa có dữ liệu thì ẩn |
| FR-PLACE-01 Danh sách | Lọc theo khu vực và loại, có phân trang. Không có kết quả thì báo rõ |
| FR-PLACE-02 Chi tiết | Mô tả, thời gian tham quan, mẹo, ảnh kèm ghi công, tọa độ, nguồn, ngày kiểm tra |
| FR-ITIN-01 Danh sách | Lọc theo số ngày |
| FR-ITIN-02 Chi tiết | Theo ngày: thứ tự điểm dừng, quãng đường và thời gian ước tính, bữa ăn, nơi nghỉ đêm, mức độ khó |
| FR-MAP-01 Bản đồ | Hiển thị điểm và tuyến, có ghi công nhà cung cấp |
| FR-MAP-02 Dự phòng | Bản đồ lỗi hoặc mạng yếu thì danh sách vẫn dùng được |

### Dịch vụ, cẩm nang

| Mã | Tiêu chí nghiệm thu |
|---|---|
| FR-SVC-01 Danh bạ | Tên, loại, liên hệ, khoảng giá tham khảo, ngày kiểm tra và câu lưu ý. Không có tình trạng còn chỗ, không có form gửi yêu cầu |
| FR-SVC-02 Danh sách và bản đồ | Chỗ ở và quán ăn hiện cạnh bản đồ, lọc theo khu vực, làng, loại. Không hiện điểm đánh giá lấy từ nền tảng khác |
| FR-SVC-03 Xe khách | Tuyến, nhà xe, loại xe, thời gian đi, khoảng giá, giờ chạy tham khảo, nguồn và ngày kiểm tra. Không bán vé |
| FR-GUIDE-01 Cẩm nang | Bài theo chủ đề, liên kết tới địa điểm và lịch trình. Có thể kèm hỏi đáp |
| FR-GUIDE-02 Bảng theo tháng | 12 tháng: thời tiết, điểm nổi bật, mức độ đông |

### Nền web

| Mã | Tiêu chí nghiệm thu |
|---|---|
| FR-WEB-01 Ngôn ngữ | URL riêng cho `/en` và `/vi`. Bản dịch chưa publish thì không hiện liên kết, không tạo trang trống |
| FR-WEB-02 SEO | Canonical, hreflang, dữ liệu có cấu trúc. Sitemap chỉ có trang đã publish. Đổi slug thì chuyển hướng 301 |
| FR-WEB-03 Đo lường | Không tải script khi chưa có đồng ý. Rút lại đồng ý được |
| FR-WEB-04 Nguồn ảnh | Liệt kê tác giả và giấy phép của mọi ảnh đang hiển thị |
| FR-WEB-05 Trang chủ | Bảy khu vực theo thứ tự đường đi, lịch trình theo số ngày, cẩm nang nên đọc trước. Mục chưa có nội dung thì ẩn |
| FR-WEB-06 Tìm kiếm | Tìm khu vực, địa điểm, lịch trình, dịch vụ, cẩm nang đã publish, kể cả gõ không dấu. Có giới hạn tần suất |

### CMS

| Mã | Tiêu chí nghiệm thu |
|---|---|
| FR-CMS-01 Soạn và gửi duyệt | Hai người sửa cùng lúc thì người lưu sau được báo, không ghi đè |
| FR-CMS-02 Publish | Từ chối khi thiếu nguồn, thiếu ngày kiểm tra, hoặc ảnh thiếu quyền hay hết hạn. Nêu rõ thiếu gì. Duyệt được từng bài hoặc theo lô; bài lỗi trong lô không chặn bài đúng |
| FR-CMS-03 Nhật ký | Ghi ai, lúc nào, làm gì, trước và sau. Không sửa, không xóa được từ CMS |
| FR-CMS-04 Nhắc hạn | Liệt kê ảnh sắp hết quyền, và nội dung quá hạn kiểm tra nếu có đặt hạn. Chỉ nhắc, không tự gỡ bài. Ảnh hết quyền thì tự ẩn riêng ảnh đó ([D-20](ba/decisions.md)) |
| FR-CMS-05 Media | Chỉ nhận ảnh đúng định dạng và trong giới hạn dung lượng. Bắt buộc tác giả, giấy phép, tình trạng đồng ý |
| FR-CMS-06 Nhập CSV | Dữ liệu vào ở trạng thái `DRAFT`. Dòng lỗi bị từ chối kèm số dòng và lý do, dòng đúng vẫn được nhập |
| FR-CMS-07 Đăng nhập | Phiên lưu ở máy chủ, đăng xuất hủy phiên ngay. Báo lỗi không cho biết email có tồn tại không. Mật khẩu từ 12 ký tự, sai 5 lần khóa 15 phút, phiên hết hạn sau 8 giờ không dùng ([D-18](ba/decisions.md)) |
| FR-CMS-08 Tài khoản CMS | ADMIN tạo, khóa, gán vai trò, cấp liên kết đặt mật khẩu dùng một lần. Thay đổi có hiệu lực ngay. Không bỏ được ADMIN cuối cùng |
| FR-CMS-09 Nguồn, khu vực, làng | Thêm, sửa, gắn vào nội dung. Không xóa được mục đang được dùng |
| FR-CMS-10 Danh sách nội dung | Lọc theo loại, trạng thái, khu vực, người soạn; tìm theo tiêu đề, kể cả không dấu |
| FR-CMS-11 Xóa, lưu trữ | Chỉ xóa hẳn bản nháp chưa từng publish; còn lại lưu trữ và khôi phục được. Không xóa mục đang được dùng |
| FR-CMS-12 Hồ sơ khách (P1) | ADMIN tìm, xem, sửa tên hiển thị, khóa, xóa theo yêu cầu kèm lý do. Mọi lần truy cập có nhật ký |
| FR-CMS-13 Lộ trình khách (P1) | ADMIN xem, thu hồi chia sẻ, xóa kèm lý do; xem thống kê gộp. Không sửa thay khách |

### Lộ trình và tài khoản khách

FR-ACC-01 đến 03 là P1. FR-ACC-04 và 05 dùng được khi chưa đăng nhập, có khi go-live ([D-17](ba/decisions.md)).

| Mã | Tiêu chí nghiệm thu |
|---|---|
| FR-ACC-01 Tài khoản | Đăng ký bằng email có xác thực, đăng nhập, quên mật khẩu, sửa hồ sơ, xóa tài khoản |
| FR-ACC-02 Lưu lộ trình | Chỉ chủ tài khoản xem và sửa được |
| FR-ACC-03 Chia sẻ | Tạo và thu hồi liên kết chỉ đọc. Trang chia sẻ không lộ email, không được lập chỉ mục |
| FR-ACC-04 Tự lập lộ trình | Tạo trống hoặc sao chép lịch trình gợi ý; thêm địa điểm, dịch vụ vào từng ngày; đổi thứ tự, ghi chú. Chưa đăng nhập thì lưu trong trình duyệt |
| FR-ACC-05 Xuất lộ trình | Bản gọn để in hoặc lưu PDF, có ngày kiểm tra và câu lưu ý |

## 5. Yêu cầu phi chức năng

| Mã | Yêu cầu |
|---|---|
| NFR-PERF-01 | Mobile, phân vị 75: LCP ≤ 2,5 giây, INP ≤ 200 ms, CLS ≤ 0,1 |
| NFR-A11Y-01 | WCAG 2.2 mức AA cho các màn hình chính |
| NFR-SEC-01 | Mặc định từ chối; giới hạn tần suất đăng nhập và API; lọc HTML ở nội dung CMS; lỗi không lộ chi tiết nội bộ |
| NFR-SEC-02 | Không ghi email, IP đầy đủ hay token vào log và analytics |
| NFR-OPS-01 | Backup DB và media hàng ngày, khôi phục thử thành công trước go-live. Đề xuất RPO 24 giờ, RTO 4 giờ ([BQ-08](ba/decisions.md)) |
| NFR-COMP-01 | iOS Safari, Android Chrome và trình duyệt desktop phổ biến, hai phiên bản gần nhất |

## 6. Ma trận truy vết

| Yêu cầu nghiệp vụ | SRS | Use case | Ticket |
|---|---|---|---|
| BR-01 | FR-WEB-05, 06, FR-REGION-01, FR-PLACE-01, 02, FR-GUIDE-01, 02 | UC-01, UC-10, UC-11, UC-14, UC-30 | HG-07, HG-09 |
| BR-02 | FR-ITIN-01, 02, FR-MAP-01, 02 | UC-02, UC-15, UC-23 | HG-05, HG-07, HG-09, HG-10 |
| BR-03 | FR-PLACE-02, FR-SVC-01, FR-CMS-04, 09 | UC-17, UC-25, UC-27 | HG-05, HG-09 |
| BR-04 | FR-WEB-01 | UC-16 | HG-09 |
| BR-05 | FR-CMS-01, 02, 03, 06, 07, 08, 09, 10, 11 | UC-03, UC-04, UC-05, UC-06, UC-20, UC-21, UC-22, UC-26, UC-28, UC-29, UC-40 | HG-05, HG-07, HG-08 |
| BR-06 | FR-CMS-02, 04, 05, FR-WEB-04 | UC-04, UC-17, UC-24, UC-27 | HG-06, HG-09 |
| BR-07 | FR-SVC-01, 02, 03 | UC-12, UC-13 | HG-07, HG-09 |
| BR-08 | FR-WEB-02 | UC-19, UC-40 | HG-12 |
| BR-09 | FR-WEB-03, NFR-SEC-02 | UC-18 | HG-12 |
| BR-10 | FR-ACC-01, 02, 03 | UC-07, UC-50, UC-51, UC-52, UC-53 | HG-15 |
| BR-11 | FR-ACC-04, 05 | UC-54, UC-55 | HG-16 |
| BR-12 | FR-CMS-12, 13 | UC-32, UC-33 | HG-15 |
