# Project Charter

**Trạng thái: DRAFT, chờ PO duyệt**

## Mục tiêu

Xây website thông tin du lịch Hà Giang, song ngữ Anh và Việt, ưu tiên điện thoại. Người đọc tự lập được kế hoạch chuyến đi dựa trên thông tin có nguồn và có ngày kiểm tra.

## Phạm vi giai đoạn 1

| Có | Không |
|---|---|
| Địa điểm, lịch trình gợi ý, bản đồ, cẩm nang | Đặt chỗ, thanh toán, giữ chỗ, đặt cọc |
| Danh bạ dịch vụ để tham khảo, khách tự liên hệ | Tình trạng chỗ trống theo thời gian thực |
| CMS nội bộ: soạn, duyệt, xuất bản, nhật ký | Ứng dụng di động, CRM tour |
| P1: khách đăng nhập để lưu và chia sẻ lộ trình | Đánh giá, bình luận của người dùng |

## Vai trò

| Vai trò | Trách nhiệm |
|---|---|
| PO | Duyệt tài liệu, phạm vi, gate; domain, hosting, tài khoản map, pháp lý |
| Phòng Dev | Hệ thống: web, API, CMS, hạ tầng, QA |
| Phòng Data | Thu thập, kiểm chứng, viết nội dung và cung cấp quyền sử dụng ảnh |

## Mốc thời gian

Tuần 1 bắt đầu 04/01/2027. Go-live mục tiêu **14/03/2027** (cuối tuần 10). Tuần 11 và 12 là dự phòng, chậm nhất 28/03/2027.

## Điều kiện go-live

1. Mọi hạng mục P0 trong [checklist QA](../production-checklist.md) đạt và có bằng chứng.
2. Đã diễn tập khôi phục backup và rollback.
3. Có ý kiến pháp lý cho danh sách bên dưới.
4. PO xác nhận bằng văn bản.

## Câu hỏi cho luật sư

Đây là các điểm cần hỏi, không phải kết luận pháp lý.

1. Website thuộc loại nào theo quy định về trang thông tin điện tử? Có cần giấy phép hoặc thông báo không?
2. Danh bạ homestay, thuê xe, tour kèm số điện thoại có bị xem là sàn giao dịch hoặc kinh doanh lữ hành không? Câu miễn trừ cần viết thế nào?
3. Tính năng đăng nhập (email, lộ trình đã lưu) và analytics cần tuân thủ gì về bảo vệ dữ liệu cá nhân? Có nghĩa vụ nào khi dữ liệu lưu ở nước ngoài?
4. Bản đồ nền từ nhà cung cấp nước ngoài cần xử lý thế nào về đường biên giới, Hoàng Sa và Trường Sa?
5. Ảnh chụp người dân, nhất là trẻ em và cộng đồng dân tộc thiểu số, cần loại văn bản đồng ý nào?
6. Đăng thông tin liên hệ của hộ kinh doanh cá thể có cần họ đồng ý trước không?
