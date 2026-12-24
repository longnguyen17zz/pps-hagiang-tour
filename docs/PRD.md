# PRD – Yêu cầu sản phẩm

**Trạng thái: DRAFT v0.1, chờ PO duyệt**

## 1. Tầm nhìn

Người đi Hà Giang tự lập được kế hoạch chuyến đi từ một nơi duy nhất, với thông tin có nguồn, có ngày kiểm tra và không gắn với việc bán tour.

**Khác biệt:** mỗi thông tin dễ thay đổi đều cho biết được kiểm tra khi nào và từ đâu. Khi chưa biết, website nói là chưa biết.

## 2. Người dùng

Đây là giả định, cần kiểm chứng ở bước UX test.

| Nhóm | Việc cần làm | Lo ngại |
|---|---|---|
| Khách quốc tế tự đi | Chọn lịch trình theo số ngày, biết đường và giấy tờ | An toàn, thông tin cũ, rào cản ngôn ngữ |
| Khách Việt tự đi | Chọn mùa, điểm đến, nơi liên hệ chỗ ở và thuê xe | Giá thực tế khác giá trên mạng |
| Biên tập viên (Phòng Data) | Nhập nội dung, biết mục nào sắp quá hạn | Mất bài, sửa đè nhau |
| Người duyệt | Kiểm tra nguồn và quyền ảnh rồi xuất bản | Lọt nội dung thiếu căn cứ |

## 3. Hành trình chính

1. **Lên kế hoạch:** vào từ Google → đọc lịch trình theo số ngày → xem bản đồ và điểm dừng → mở chi tiết địa điểm → xem dịch vụ tham khảo và tự liên hệ.
2. **Tra cứu khi đang đi:** mở trên điện thoại, mạng yếu → bản đồ không tải được → vẫn dùng được danh sách điểm dừng.
3. **Xuất bản:** nhập bài hoặc nhập CSV → gửi duyệt → kiểm tra nguồn, ngày, quyền ảnh → publish → trang công khai cập nhật.

## 4. Tính năng

| Phân hệ | Nội dung | Ưu tiên | Mã SRS |
|---|---|---|---|
| Khu vực | Trang tổng hợp cho từng khu vực, hỏi đáp | P0 | FR-REGION |
| Địa điểm | Danh sách, bộ lọc, chi tiết | P0 | FR-PLACE |
| Lịch trình | Theo ngày, điểm dừng, quãng đường | P0 | FR-ITIN |
| Bản đồ | Điểm, tuyến, danh sách dự phòng | P0 | FR-MAP |
| Dịch vụ tham khảo | Danh bạ có bản đồ, xe khách, khách tự liên hệ | P0 | FR-SVC |
| Cẩm nang | Bài viết theo chủ đề, bảng theo tháng | P0 | FR-GUIDE |
| Lộ trình tự lập | Thêm địa điểm, dịch vụ theo ngày, xuất bản in hoặc PDF | P0 (đề xuất) | FR-ACC-04, 05 |
| Nền web | Tìm kiếm, song ngữ, SEO, đo lường có đồng ý | P0 | FR-WEB |
| CMS | Soạn, duyệt, publish, nhật ký, media, nhập CSV | P0 | FR-CMS |
| Tài khoản khách | Lưu và chia sẻ lộ trình; quản trị hồ sơ và lộ trình khách | P1 | FR-ACC-01 đến 03, FR-CMS-12, 13 |

## 5. Không làm ở giai đoạn 1

Đặt chỗ, thanh toán, giữ chỗ, đặt cọc, tình trạng còn chỗ, đánh giá của người dùng, ứng dụng di động, CRM tour.

## 6. Hướng thiết kế

Chưa chốt. Ràng buộc đã có: ưu tiên điện thoại, đọc được ngoài trời nắng, không có nút hoặc lời mời gợi ý đặt chỗ. Màu, chữ và phong cách chờ PO ([BQ-07](ba/decisions.md)).

## 7. Đo thành công

KPI cần PO chốt, xem đề xuất trong [BRD](ba/BRD.md).
