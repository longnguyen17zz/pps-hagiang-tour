# Use case

**Trạng thái: DRAFT, chờ PO duyệt.** Mỗi luồng thay thế (A1, A2...) là một test case riêng.

## UC-01: Tra cứu địa điểm hoặc dịch vụ
**Tác nhân:** Người đọc. **Yêu cầu:** FR-PLACE-01, 02, FR-SVC-01, FR-WEB-01

**Luồng chính:** mở danh sách → chọn khu vực, loại → mở chi tiết → xem thông tin kèm nguồn và ngày kiểm tra.
- **A1** Không có kết quả: báo rõ và gợi ý bỏ bớt bộ lọc.
- **A2** Nội dung đã unpublish hoặc không tồn tại: trả 404, không nói nội dung từng tồn tại.
- **A3** Chưa có bản dịch: không hiện liên kết sang ngôn ngữ đó.

**Kết quả:** không có bản nháp nào hiển thị.

## UC-02: Xem lịch trình trên bản đồ
**Tác nhân:** Người đọc. **Yêu cầu:** FR-ITIN-02, FR-MAP-01, 02

**Luồng chính:** mở lịch trình → xem từng ngày → bản đồ hiển thị tuyến và điểm dừng → chọn điểm để mở chi tiết.
- **A1** Bản đồ không tải được: hiện danh sách điểm dừng theo thứ tự và thông báo ngắn.
- **A2** Lịch trình chưa có dữ liệu tuyến: chỉ hiện điểm dừng, không tự vẽ đường nối.
- **A3** Một điểm dừng bị unpublish: vẫn giữ thứ tự, bỏ liên kết tới điểm đó.

## UC-03: Soạn và gửi duyệt
**Tác nhân:** EDITOR. **Yêu cầu:** FR-CMS-01

**Luồng chính:** tạo nháp → nhập nội dung, nguồn, ảnh → lưu → gửi duyệt.
- **A1** Người khác đã lưu trước: báo xung đột, giữ nội dung đang nhập.
- **A2** Sửa bài đang publish: tạo bản nháp mới, bản công khai không đổi.

**Kết quả:** bài ở `IN_REVIEW`, có nhật ký.

## UC-04: Duyệt và publish
**Tác nhân:** PUBLISHER. **Yêu cầu:** FR-CMS-02, 03, 05

**Luồng chính:** mở bài chờ duyệt → xem trước → publish → trang công khai cập nhật.
- **A1** Thiếu nguồn hoặc ngày kiểm tra: từ chối, nêu rõ thiếu gì.
- **A2** Ảnh thiếu quyền, thiếu đồng ý hoặc hết hạn: từ chối, nêu ảnh nào.
- **A3** Bài đã được người khác quyết định: báo trạng thái hiện tại, không quyết định lại.
- **A4** Trả bài: chuyển về `DRAFT`, bắt buộc có lý do.
- **A5** EDITOR gọi publish: từ chối 403.
- **A6** Duyệt theo lô: từng bài được kiểm tra riêng, trả danh sách bài không đạt kèm lý do.

**Kết quả:** trạng thái đổi, có nhật ký, cache liên quan được xóa.

## UC-05: Unpublish hoặc khôi phục phiên bản
**Tác nhân:** PUBLISHER. **Yêu cầu:** FR-CMS-02, 03, 04

**Luồng chính:** chọn nội dung đang publish → unpublish kèm lý do → trang trả 404 ngay.
- **A1** Khôi phục phiên bản cũ: tạo bản nháp từ phiên bản đó và đi qua duyệt.
- **A2** Xóa cache lỗi: nội dung vẫn bị gỡ, hệ thống thử lại và ghi cảnh báo.

## UC-06: Nhập dữ liệu từ CSV
**Tác nhân:** EDITOR. **Yêu cầu:** FR-CMS-06

**Luồng chính:** chọn loại và file → xem trước kết quả kiểm tra → xác nhận → dữ liệu vào ở `DRAFT`.
- **A1** File sai mã hóa hoặc thiếu cột: từ chối cả file.
- **A2** Một số dòng lỗi: nhập dòng đúng, trả danh sách dòng lỗi kèm lý do.
- **A3** Nhập lại cùng file: không tạo bản ghi trùng.

## UC-07: Lưu và chia sẻ lộ trình (P1)
**Tác nhân:** Khách có tài khoản. **Yêu cầu:** FR-ACC-01, 02, 03

**Luồng chính:** đăng nhập → lưu lộ trình → tạo liên kết chia sẻ → người khác mở xem.
- **A1** Mở lộ trình của người khác bằng cách đổi ID: trả 404.
- **A2** Liên kết đã thu hồi hoặc hết hạn: trả 404.
- **A3** Xóa tài khoản: xóa lộ trình và vô hiệu mọi liên kết.
