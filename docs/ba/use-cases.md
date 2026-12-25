# Use case

**Trạng thái: đã được PO duyệt ngày 2026-12-24**

- Mỗi luồng thay thế (A1, A2...) là một ca kiểm thử riêng. Tên test ghi mã, ví dụ `UC04_A1`.
- Mã UC-01 đến UC-07 giữ từ bản đầu. SRS giữ quy tắc, file này giữ luồng; lệch nhau thì SRS đúng.
- Chỗ ghi *(đề xuất)* do Phòng Dev đề nghị, đã được PO đồng ý khi duyệt file này.

## 1. Tác nhân

| Tác nhân | Là ai | Đăng nhập |
|---|---|---|
| Người đọc | Khách vào web, chưa hoặc không cần tài khoản | Không |
| Khách có tài khoản (P1) | Người đọc đã đăng ký để lưu lộ trình | Web |
| EDITOR | Biên tập viên Phòng Data | CMS |
| PUBLISHER | Người duyệt nội dung | CMS |
| ADMIN | Quản lý tài khoản CMS, hồ sơ khách và lộ trình khách | CMS |
| Hệ thống | Tác vụ chạy tự động | |

Một người có thể giữ nhiều vai trò CMS. ADMIN không tự có quyền soạn hay duyệt.

## 2. Tổng quan

Hành trình chính của khách: **tìm kiếm → xem thông tin → chọn địa điểm, dịch vụ → lập lộ trình → đăng ký hoặc đăng nhập → lưu → xuất hoặc chia sẻ**.

```mermaid
flowchart LR
    R([Người đọc]) --> W
    R --> L
    K([Khách có tài khoản]) --> T
    L --> T
    E([EDITOR]) --> S
    P([PUBLISHER]) --> S
    P --> D
    A([ADMIN]) --> Q
    P --> Q
    subgraph W[Web công khai]
        W1[UC-01, 02, 10 đến 19, 30]
    end
    subgraph L[Lập và xuất lộ trình]
        L1[UC-54, 55]
    end
    subgraph T[Tài khoản khách, P1]
        T1[UC-07, 50 đến 53]
    end
    subgraph S[Soạn nội dung]
        S1[UC-03, 06, 22 đến 27, 29]
    end
    subgraph D[Duyệt và xuất bản]
        D1[UC-04, 05]
    end
    subgraph Q[Quản trị]
        Q1[UC-21, 28, 32, 33]
    end
    D --> H[UC-40: làm mới trang công khai]
    H --> W
```

Ba vai trò CMS đều bắt đầu từ UC-20 (đăng nhập).

| Mã | Use case | Tác nhân | Yêu cầu | Ưu tiên |
|---|---|---|---|---|
| UC-10 | Bắt đầu từ trang chủ | Người đọc | FR-WEB-05 | P0 |
| UC-30 | Tìm kiếm | Người đọc | FR-WEB-06 | P0 |
| UC-11 | Đọc trang khu vực | Người đọc | FR-REGION-01 | P0 |
| UC-01 | Tra cứu địa điểm | Người đọc | FR-PLACE-01, 02 | P0 |
| UC-02 | Xem lịch trình | Người đọc | FR-ITIN-01, 02 | P0 |
| UC-15 | Khám phá bản đồ | Người đọc | FR-MAP-01, 02 | P0 |
| UC-12 | Chọn dịch vụ và tự liên hệ | Người đọc | FR-SVC-01, 02 | P0 |
| UC-13 | Tra cứu xe khách | Người đọc | FR-SVC-03 | P0 |
| UC-14 | Đọc cẩm nang | Người đọc | FR-GUIDE-01, 02 | P0 |
| UC-16 | Đổi ngôn ngữ | Người đọc | FR-WEB-01 | P0 |
| UC-17 | Kiểm tra nguồn và ngày | Người đọc | FR-PLACE-02, FR-WEB-04 | P0 |
| UC-18 | Chọn cho phép đo lường | Người đọc | FR-WEB-03 | P0 |
| UC-19 | Vào từ Google hoặc liên kết cũ | Người đọc | FR-WEB-02 | P0 |
| UC-54 | Tự lập lộ trình | Người đọc | FR-ACC-04 | P0 |
| UC-55 | Xuất lộ trình | Người đọc | FR-ACC-05 | P0 |
| UC-20 | Đăng nhập, đăng xuất CMS | EDITOR, PUBLISHER, ADMIN | FR-CMS-07 | P0 |
| UC-21 | Quản lý tài khoản CMS | ADMIN | FR-CMS-08 | P0 |
| UC-22 | Tìm và lọc nội dung | EDITOR, PUBLISHER | FR-CMS-10 | P0 |
| UC-03 | Soạn và gửi duyệt | EDITOR, PUBLISHER | FR-CMS-01 | P0 |
| UC-23 | Soạn lịch trình theo ngày | EDITOR, PUBLISHER | FR-CMS-01, FR-ITIN-02 | P0 |
| UC-24 | Quản lý ảnh | EDITOR, PUBLISHER | FR-CMS-05 | P0 |
| UC-25 | Quản lý nguồn | EDITOR, PUBLISHER | FR-CMS-09 | P0 |
| UC-26 | Quản lý khu vực và làng | EDITOR, PUBLISHER | FR-CMS-09 | P0 |
| UC-06 | Nhập dữ liệu từ CSV | EDITOR, PUBLISHER | FR-CMS-06 | P0 |
| UC-29 | Xóa hoặc lưu trữ dữ liệu | EDITOR, PUBLISHER | FR-CMS-11 | P0 |
| UC-04 | Duyệt và publish | PUBLISHER | FR-CMS-02, 03, 05 | P0 |
| UC-05 | Unpublish hoặc khôi phục | PUBLISHER | FR-CMS-02, 03 | P0 |
| UC-27 | Xử lý nhắc hạn | EDITOR, PUBLISHER | FR-CMS-04 | P0 |
| UC-28 | Xem nhật ký | PUBLISHER, ADMIN | FR-CMS-03 | P0 |
| UC-40 | Làm mới trang công khai | Hệ thống | FR-CMS-02, FR-WEB-02 | P0 |
| UC-50 | Đăng ký tài khoản | Người đọc | FR-ACC-01 | P1 |
| UC-51 | Đăng nhập, quên mật khẩu | Khách có tài khoản | FR-ACC-01 | P1 |
| UC-07 | Lưu và chia sẻ lộ trình | Khách có tài khoản | FR-ACC-02, 03 | P1 |
| UC-52 | Mở lộ trình được chia sẻ | Người đọc | FR-ACC-03 | P1 |
| UC-53 | Xem, sửa hồ sơ và xóa tài khoản | Khách có tài khoản | FR-ACC-01 | P1 |
| UC-32 | Quản lý hồ sơ khách | ADMIN | FR-CMS-12 | P1 |
| UC-33 | Quản lý lộ trình khách | ADMIN | FR-CMS-13 | P1 |

## 3. Web công khai

Quy tắc chung cho mọi use case trong phần này:

- Chỉ hiện nội dung `PUBLISHED`. Mở nội dung chưa publish hoặc đã gỡ đều ra trang 404 giống nhau.
- Giá, giờ mở cửa, giờ xe luôn kèm ngày kiểm tra và câu "thông tin tham khảo, có thể thay đổi".
- Trường chưa có dữ liệu thì ẩn, không hiện chữ đoán hay số 0.
- Không có nút, form hay lời mời đặt chỗ.

### UC-10: Bắt đầu từ trang chủ

**Tình huống:** người chưa biết gì về Hà Giang cần chỗ bắt đầu.

1. Mở `/`; hệ thống chuyển tới `/en` hoặc `/vi` theo ngôn ngữ trình duyệt.
2. Trang chủ hiện: 7 khu vực theo thứ tự đường đi, lịch trình theo số ngày, bài cẩm nang cần đọc trước khi đi (giấy phép, bằng lái, an toàn, [D-27](decisions.md)).
3. Người đọc chọn một khu vực (UC-11), lịch trình (UC-02) hoặc bài cẩm nang (UC-14).

- **A1** Một mục chưa có nội dung publish: ẩn cả mục đó.
- **A2** Trình duyệt dùng ngôn ngữ khác Anh và Việt: vào `/en`.
- **A3** Backend lỗi: hiện bản đã lưu gần nhất; không có thì báo lỗi ngắn và nút thử lại.

### UC-30: Tìm kiếm

**Tình huống:** người đọc gõ "Mã Pí Lèng", "homestay Đồng Văn" hoặc "giấy phép biên giới".

1. Nhập từ khóa ở ô tìm kiếm có trên mọi trang.
2. Hệ thống tìm trong tiêu đề, tóm tắt, tên dịch vụ, tên khu vực và làng.
3. Kết quả chia nhóm: khu vực, địa điểm, lịch trình, dịch vụ, cẩm nang; tên khớp xếp trước.
4. Lọc tiếp theo nhóm hoặc khu vực, rồi mở kết quả.

- **A1** Gõ không dấu ("ma pi leng"): vẫn ra kết quả có dấu.
- **A2** Không có kết quả: báo rõ, gợi ý bảy khu vực và các lịch trình.
- **A3** Từ khóa trống hoặc dưới 2 ký tự: không tìm, nhắc nhập thêm.
- **A4** Từ khóa quá dài, có HTML hoặc ký tự đặc biệt: coi như chữ thường.
- **A5** Tìm liên tục quá nhanh: giới hạn tần suất.

**Quy tắc:** trang kết quả đặt `noindex`. Không gửi từ khóa vào analytics vì có thể chứa thông tin cá nhân.

### UC-11: Đọc trang khu vực

**Tình huống:** người đọc hỏi "Đồng Văn có gì, nên ở mấy đêm".

1. Mở trang khu vực; đọc phần trả lời nhanh và ngày kiểm tra.
2. Xem lần lượt: nổi bật, đi đâu, đi lại và xăng xe, thời tiết, ăn gì, chỗ ở tham khảo, lưu ý, hỏi đáp.
3. Chọn một địa điểm (UC-01), mở danh bạ đã lọc sẵn khu vực (UC-12), hoặc xem lịch trình đi qua khu vực (UC-02).
4. Cuối trang có liên kết tới các khu vực khác.

- **A1** Khu vực chưa có bài giới thiệu được publish: trang trả 404, trang chủ và menu không có liên kết tới đó.
- **A2** Một phần chưa có dữ liệu: ẩn phần đó và mục tương ứng trong mục lục.

**Quy tắc:** số chỗ ở và quán ăn đếm từ dữ liệu đã publish, không nhập tay, không tính nơi được báo đã đóng cửa ([D-28](decisions.md)).

### UC-01: Tra cứu địa điểm

1. Mở danh sách địa điểm.
2. Lọc theo khu vực và loại (điểm ngắm cảnh, làng, chợ, đèo, hang, di sản).
3. Hệ thống hiện kết quả có phân trang, bộ lọc nằm trên URL để gửi được cho người khác.
4. Mở chi tiết: mô tả, ảnh, thời gian tham quan, mẹo, giờ mở cửa và phí nếu có, vị trí trên bản đồ, nguồn, ngày kiểm tra.
5. Xem địa điểm và dịch vụ ở gần, trong 20 km ([D-29](decisions.md)).

- **A1** Không có kết quả: báo rõ và gợi ý bỏ bớt bộ lọc.
- **A2** Nội dung đã unpublish hoặc không tồn tại: trả 404, không nói nội dung từng tồn tại.
- **A3** Chưa có bản dịch: không hiện liên kết sang ngôn ngữ đó.
- **A4** Bộ lọc hoặc số trang trên URL không hợp lệ: bỏ qua giá trị sai, không báo lỗi hệ thống.

### UC-02: Xem lịch trình

1. Mở danh sách lịch trình, lọc theo số ngày.
2. Mở một lịch trình: tổng quãng đường, độ khó, các khu vực đi qua.
3. Xem từng ngày: giờ gợi ý, điểm dừng theo thứ tự, km và thời gian giữa các điểm, bữa ăn, nơi nghỉ đêm.
4. Bản đồ hiện tuyến và điểm dừng; chọn một điểm để mở chi tiết.
5. Từ nơi nghỉ đêm, mở danh bạ chỗ ở của khu vực đó (UC-12).

- **A1** Bản đồ không tải được: hiện danh sách điểm dừng theo thứ tự và thông báo ngắn.
- **A2** Lịch trình chưa có dữ liệu tuyến: chỉ hiện điểm dừng, không tự vẽ đường nối.
- **A3** Một điểm dừng bị unpublish: vẫn giữ thứ tự và tên, bỏ liên kết tới điểm đó ([D-26](decisions.md)).

### UC-15: Khám phá bản đồ

1. Mở trang bản đồ; hệ thống hiện các điểm trong khung nhìn.
2. Bật, tắt theo loại: địa điểm, chỗ ở, quán ăn, thuê xe.
3. Kéo hoặc phóng to thì điểm được tải theo khung nhìn mới. Các điểm sát nhau được gom cụm.
4. Chọn một điểm để xem tên, loại, ngày kiểm tra và liên kết chi tiết.

- **A1** Bản đồ không tải được hoặc trình duyệt không hỗ trợ: hiện danh sách theo khu vực.
- **A2** Người dùng bàn phím hoặc trình đọc màn hình: dùng danh sách tương đương cạnh bản đồ.
- **A3** Không có điểm nào trong khung nhìn: báo và có nút quay về toàn cảnh Hà Giang.

**Quy tắc:** luôn hiện ghi công nhà cung cấp bản đồ. Không hỏi vị trí của người đọc.

### UC-12: Chọn dịch vụ và tự liên hệ

**Tình huống:** khách cần chỗ ngủ, quán ăn hoặc nơi thuê xe máy.

1. Mở danh bạ, chọn loại: chỗ ở, ăn uống, thuê xe, công ty tour.
2. Lọc theo khu vực, làng, loại phụ (homestay, khách sạn...).
3. Danh sách và bản đồ hiện cùng nhau. Trên điện thoại chuyển qua lại bằng nút.
4. Chọn một mục: tên, địa chỉ, khoảng giá tham khảo, tình trạng hoạt động đã ghi nhận, ngày kiểm tra.
5. Thêm dịch vụ vào lộ trình của mình (UC-54) để nhớ nơi sẽ ở, ăn hoặc thuê xe.
6. Khách tự gọi điện hoặc mở website của họ. Giao dịch diễn ra ngoài website này.

- **A1** Không có kết quả: báo rõ và gợi ý bỏ bớt bộ lọc.
- **A2** Mục chưa có tọa độ: vẫn có trong danh sách, không có trên bản đồ.
- **A3** Tình trạng `UNKNOWN`: ghi "chưa xác nhận, nên gọi trước".
- **A4** Tình trạng `REPORTED_CLOSED`: xếp cuối danh sách, ghi rõ được báo là đã đóng cửa *(đề xuất)*.

**Quy tắc:** thêm vào lộ trình chỉ là ghi chú cá nhân, không gửi gì cho bên cung cấp và không giữ chỗ. Danh sách xếp theo tên, không có mục trả tiền để lên đầu *(đề xuất)*. Không hiện điểm đánh giá lấy từ nền tảng khác.

### UC-13: Tra cứu xe khách

1. Mở trang xe khách, chọn nơi đi và nơi đến.
2. Hệ thống hiện các nhà xe: loại xe, thời gian đi, khoảng giá, giờ chạy tham khảo.
3. Lọc theo buổi (sáng, chiều, tối) hoặc loại xe.
4. Khách tự gọi nhà xe để xác nhận và mua vé.

- **A1** Không có tuyến: báo rõ, gợi ý tuyến khác tới Hà Giang.
- **A2** Tuyến chưa có giờ chạy: hiện nhà xe và số điện thoại, ghi "gọi để hỏi giờ".

**Quy tắc:** trang ghi rõ website không bán vé và không biết còn chỗ hay không.

### UC-14: Đọc cẩm nang

1. Mở danh sách cẩm nang, chọn chủ đề: mùa, giấy phép, bằng lái, an toàn, đi lại, lễ Tết, văn hóa.
2. Đọc bài: trả lời nhanh, nội dung, hỏi đáp, nguồn, ngày kiểm tra.
3. Bài về mùa có bảng 12 tháng: nhiệt độ, thời tiết, điểm nổi bật, mức độ đông.
4. Mở địa điểm hoặc lịch trình được nhắc trong bài.

- **A1** Liên kết trong bài trỏ tới nội dung đã gỡ: hiện chữ thường, không có liên kết.
- **A2** Bảng thiếu tháng: tháng đó để trống có ghi chú "chưa có dữ liệu".

**Quy tắc:** bài về giấy tờ và luật phải có ít nhất một nguồn loại `OFFICIAL` *(đề xuất)*.

### UC-16: Đổi ngôn ngữ

1. Bấm nút đổi ngôn ngữ trên trang đang xem.
2. Hệ thống mở đúng trang đó ở ngôn ngữ kia, giữ bộ lọc.

- **A1** Trang chưa có bản dịch: nút dẫn tới trang danh sách cùng loại, có ghi chú trước khi bấm.

### UC-17: Kiểm tra nguồn và ngày

1. Trên trang bất kỳ, xem ngày kiểm tra và danh sách nguồn.
2. Mở nguồn ngoài trong thẻ mới nếu có liên kết.
3. Mở trang "Nguồn ảnh" để xem tác giả và giấy phép của mọi ảnh đang hiển thị.

- **A1** Nguồn là khảo sát thực địa hoặc phỏng vấn: hiện loại nguồn và ngày, không hiện tên hay số điện thoại người được phỏng vấn.
- **A2** Ảnh không chụp đúng đối tượng của trang: có nhãn "ảnh minh họa".

### UC-18: Chọn cho phép đo lường

1. Lần đầu vào web, hiện bảng hỏi với hai nút ngang nhau: đồng ý, từ chối.
2. Hệ thống nhớ lựa chọn. Chỉ tải script đo lường sau khi đồng ý.
3. Người đọc đổi lựa chọn bất cứ lúc nào ở chân trang.

- **A1** Từ chối hoặc bỏ qua: không tải script, mọi tính năng vẫn dùng được.
- **A2** Rút lại đồng ý: ngừng đo ngay và xóa cookie đo lường.

### UC-19: Vào từ Google hoặc liên kết cũ

1. Công cụ tìm kiếm đọc sitemap, chỉ thấy trang đã publish.
2. Người đọc bấm kết quả và vào thẳng trang chi tiết.
3. Đường dẫn vị trí (breadcrumb) giúp lên khu vực hoặc danh sách.

- **A1** Đường dẫn đã đổi: chuyển hướng 301 sang đường dẫn mới ([D-19](decisions.md)).
- **A2** Trang đã gỡ: 404 kèm liên kết tới danh sách cùng loại.
- **A3** Trước go-live: mọi trang đều `noindex`.

### UC-54: Tự lập lộ trình

**Tình huống:** khách muốn ghép chuyến đi riêng, chưa cần tài khoản.

1. Chọn một cách bắt đầu: tạo trống theo số ngày, hoặc sao chép một lịch trình gợi ý (UC-02).
2. Từ trang địa điểm, dịch vụ hoặc ô tìm kiếm, thêm mục vào một ngày.
3. Trong từng ngày: đổi thứ tự, chuyển sang ngày khác, đặt giờ dự kiến, ghi chú, chọn nơi nghỉ đêm.
4. Xem danh sách và bản đồ các điểm theo thứ tự.
5. Xuất (UC-55), hoặc đăng nhập để lưu và chia sẻ (UC-07).

- **A1** Chưa đăng nhập: lộ trình nằm trong trình duyệt của khách, có ghi chú sẽ mất nếu xóa dữ liệu trình duyệt.
- **A2** Thêm mục đã có trong cùng ngày: báo, cho chọn vẫn thêm.
- **A3** Một mục bị unpublish: giữ tên, ghi "không còn thông tin", bỏ liên kết.
- **A4** Bớt số ngày khi ngày đó còn mục: hỏi xác nhận.
- **A5** Vượt giới hạn 15 ngày hoặc 20 mục mỗi ngày *(đề xuất)*: báo giới hạn.

**Quy tắc:** khoảng cách giữa hai điểm tự chọn là đường chim bay và phải ghi rõ như vậy; không ghi thời gian đi *(đề xuất)*. Sao chép lịch trình gợi ý không làm thay đổi bản gốc.

### UC-55: Xuất lộ trình

1. Từ lộ trình đang mở, chọn xuất.
2. Hệ thống mở bản gọn để in hoặc lưu PDF: từng ngày, điểm dừng, ghi chú, địa chỉ, số điện thoại dịch vụ, ngày kiểm tra.
3. Khách in hoặc lưu file để dùng khi không có mạng.

- **A1** Lộ trình trống: không cho xuất, nhắc thêm điểm.
- **A2** Bản đồ không tải được: vẫn xuất được danh sách.
- **A3** Có mục không còn thông tin: vẫn in tên, kèm ghi chú.

**Quy tắc:** bản xuất có câu "thông tin tham khảo, có thể thay đổi", ngày xuất, và không chứa email của khách.

## 4. CMS: đăng nhập và quản trị

### Bảng quyền trên dữ liệu (CRUD)

T: thêm, X: xem, S: sửa, D: xóa. ADMIN chỉ có quyền ở những dòng ghi ADMIN.

| Dữ liệu | EDITOR | PUBLISHER | ADMIN | Ghi chú về xóa |
|---|---|---|---|---|
| Địa điểm, lịch trình, dịch vụ, cẩm nang | T X S D | T X S D | | Xóa hẳn bản nháp chưa từng publish; còn lại thì lưu trữ (UC-29) |
| Tuyến xe, hỏi đáp, bảng tháng | T X S D | T X S D | | Đi theo nội dung chính, thay đổi phải qua duyệt |
| Bài giới thiệu khu vực | T X S | T X S | | Bảy khu vực cố định (D-11) |
| Làng, nguồn, ảnh | T X S D | T X S D | | Đang được dùng thì không xóa được |
| Publish, unpublish | | ✓ | | UC-04, UC-05 |
| Tài khoản CMS | | | T X S | Chỉ khóa, không xóa |
| Hồ sơ khách (P1) | | | X S D | Khách tự đăng ký, ADMIN không tạo hộ |
| Lộ trình khách (P1) | | | X D | Không sửa nội dung thay khách |
| Nhật ký | | X | X | Không ai sửa hoặc xóa được |

### UC-20: Đăng nhập, đăng xuất CMS

1. Mở trang CMS, nhập email và mật khẩu.
2. Hệ thống kiểm tra, tạo phiên mới và mở trang chính theo vai trò.
3. Đăng xuất thì phiên bị hủy ngay ở máy chủ.

- **A1** Sai email hoặc mật khẩu: cùng một câu báo lỗi, không cho biết email có tồn tại không.
- **A2** Sai quá nhiều lần: khóa 15 phút sau 5 lần sai ([D-18](decisions.md)), có nhật ký.
- **A3** Tài khoản bị khóa: từ chối bằng cùng câu báo lỗi như A1.
- **A4** Hết phiên khi đang soạn: yêu cầu đăng nhập lại, không mất nội dung đang nhập.
- **A5** Dùng token của tài khoản khách: từ chối.

### UC-21: Quản lý tài khoản CMS

1. ADMIN tạo tài khoản với email và vai trò.
2. Hệ thống tạo liên kết đặt mật khẩu dùng một lần; ADMIN tự gửi cho người dùng.
3. Người dùng đặt mật khẩu và đăng nhập (UC-20).
4. ADMIN đổi vai trò hoặc khóa tài khoản khi cần.

- **A1** Email đã tồn tại, kể cả khác chữ hoa thường: từ chối.
- **A2** Quên mật khẩu: ADMIN tạo liên kết mới, liên kết cũ hết hiệu lực.
- **A3** Liên kết đã dùng hoặc hết hạn: từ chối.
- **A4** Khóa tài khoản hoặc đổi vai trò: có hiệu lực ngay với phiên đang mở.
- **A5** ADMIN tự khóa mình, hoặc bỏ quyền ADMIN cuối cùng: từ chối.

**Quy tắc:** không xóa tài khoản, chỉ khóa, để nhật ký còn nguyên. Mọi thay đổi có nhật ký.

### UC-28: Xem nhật ký

1. Mở nhật ký, lọc theo người, loại thao tác, nội dung, khoảng ngày.
2. Mở một dòng để xem dữ liệu trước và sau.

- **A1** EDITOR mở nhật ký: 403.
- **A2** Tìm cách sửa hoặc xóa: không có chức năng, và database từ chối.

**Quy tắc:** nhật ký không chứa mật khẩu hay token.

### UC-32: Quản lý hồ sơ khách (P1)

**Tình huống:** khách nhờ hỗ trợ, yêu cầu xóa dữ liệu, hoặc có tài khoản lạm dụng.

1. Mở danh sách khách, tìm theo email hoặc tên hiển thị; lọc theo trạng thái, ngày đăng ký.
2. Mở hồ sơ: email, tên hiển thị, ngôn ngữ, ngày đăng ký, đã xác thực email chưa, số lộ trình.
3. Thực hiện khi cần: sửa tên hiển thị, gửi lại email xác thực hoặc email đặt lại mật khẩu, khóa hoặc mở khóa.
4. Xóa tài khoản theo yêu cầu của khách, kèm lý do.

- **A1** EDITOR hoặc PUBLISHER mở: 403.
- **A2** Khóa tài khoản: mọi phiên của khách hết hiệu lực, liên kết chia sẻ trả 404.
- **A3** Xóa: phải xác nhận, xóa cả lộ trình và liên kết chia sẻ, không khôi phục được.
- **A4** Khóa hoặc xóa mà thiếu lý do: từ chối.
- **A5** Khách yêu cầu bản sao dữ liệu của mình: ADMIN xuất hồ sơ và lộ trình của đúng khách đó.

**Quy tắc:** không ai xem được mật khẩu. Mỗi lần mở hồ sơ, sửa, khóa, xóa đều có nhật ký; nhật ký ghi mã khách, không ghi email. Không xuất hàng loạt danh sách khách *(đề xuất)*.

### UC-33: Quản lý lộ trình khách (P1)

1. Mở danh sách lộ trình khách, lọc theo khách, ngày tạo, đang chia sẻ hay không.
2. Mở một lộ trình để xem ngày, điểm dừng, dịch vụ đã chọn.
3. Thu hồi liên kết chia sẻ hoặc xóa lộ trình vi phạm, kèm lý do.
4. Xem thống kê gộp: địa điểm, dịch vụ được thêm nhiều nhất, số ngày phổ biến.

- **A1** EDITOR hoặc PUBLISHER mở: 403.
- **A2** Thiếu lý do khi thu hồi hoặc xóa: từ chối.
- **A3** Khách đã xóa tài khoản: lộ trình không còn trong danh sách.

**Quy tắc:** ADMIN không sửa nội dung lộ trình thay khách *(đề xuất)*. Ghi chú riêng của khách bị ẩn, bấm mới xem và có nhật ký *(đề xuất)*. Thống kê không chỉ ra từng người.

## 5. CMS: soạn nội dung

### UC-22: Tìm và lọc nội dung

1. Mở danh sách nội dung, thấy tiêu đề, loại, trạng thái, khu vực, ngày kiểm tra, người soạn.
2. Lọc theo loại, trạng thái, khu vực, "bài của tôi", "thiếu bản dịch"; tìm theo tiêu đề.
3. Mở một bài để sửa (UC-03) hoặc duyệt (UC-04).

- **A1** Tìm tiếng Việt không dấu: vẫn ra kết quả có dấu.

### UC-03: Soạn và gửi duyệt

**Tiền điều kiện:** đã đăng nhập với vai trò EDITOR hoặc PUBLISHER.

1. Chọn loại nội dung, tạo nháp.
2. Nhập phần chung: tiêu đề, đường dẫn, tóm tắt, nội dung Markdown, tiếng Việt và tiếng Anh.
3. Nhập phần riêng theo loại: vị trí trên bản đồ, khu vực, giá, mẹo, hỏi đáp...
4. Gắn nguồn (UC-25), ảnh (UC-24) và ngày kiểm tra.
5. Lưu nháp và xem trước đúng như trang công khai, cả hai ngôn ngữ.
6. Gửi duyệt. Hệ thống hiện danh sách mục còn thiếu trước khi gửi.

- **A1** Người khác đã lưu trước: báo xung đột, giữ nội dung đang nhập.
- **A2** Sửa bài đang publish: tạo bản nháp mới, bản công khai không đổi.
- **A3** Rút lại bài đang chờ duyệt: lượt duyệt thành `CANCELLED`, bài về `DRAFT`.
- **A4** Đường dẫn trùng bài khác cùng loại và ngôn ngữ: báo ngay khi lưu.
- **A5** Nội dung có HTML hoặc script: bị lọc bỏ, xem trước cho thấy kết quả sau lọc.
- **A6** Chỉ có một ngôn ngữ: gửi duyệt được, ngôn ngữ còn lại không hiện ra công khai.
- **A7** Sửa bài đang `IN_REVIEW`: phải rút lại trước (A3).
- **A8** Bản nháp trước của bài đang publish chưa duyệt xong: mở tiếp bản đó, không tạo bản thứ hai.

**Kết quả:** bài ở `IN_REVIEW`, có lượt duyệt `PENDING` và nhật ký. Với A2, bản sửa nằm ở `content_revision` cho đến khi được duyệt.

### UC-23: Soạn lịch trình theo ngày

1. Tạo lịch trình như UC-03, nhập số ngày và độ khó.
2. Với từng ngày: tiêu đề, bữa ăn, nơi nghỉ đêm, km, thời gian đi.
3. Thêm điểm dừng: chọn địa điểm có sẵn hoặc chỉ ghi chú (ăn trưa, nghỉ), giờ gợi ý, km từ điểm trước.
4. Kéo hoặc dùng nút lên, xuống để đổi thứ tự.
5. Tải tuyến đường (GeoJSON) nếu có *(đề xuất)*.

- **A1** Giảm số ngày khi ngày bị bỏ còn điểm dừng: hỏi xác nhận, nêu số điểm sẽ mất.
- **A2** Địa điểm chưa publish: gắn được, có cảnh báo; trang công khai không có liên kết tới điểm đó.
- **A3** Tổng km các ngày lệch tổng của lịch trình: cảnh báo, không chặn lưu.
- **A4** File tuyến sai định dạng: từ chối, giữ tuyến cũ.

### UC-24: Quản lý ảnh

1. Tải ảnh lên, hệ thống kiểm tra loại file và dung lượng.
2. Nhập tác giả, giấy phép, link gốc, ngày hết quyền nếu có.
3. Chọn ảnh có người hay không và tình trạng đồng ý; có đồng ý thì nhập mã hồ sơ.
4. Gắn ảnh vào nội dung, nhập alt text hai ngôn ngữ, đánh dấu nếu là ảnh minh họa.

- **A1** File không phải ảnh, kể cả khi đổi đuôi, hoặc quá dung lượng: từ chối, nêu giới hạn.
- **A2** Thiếu tác giả hoặc giấy phép: không lưu được.
- **A3** Ảnh có người mà chưa có đồng ý: lưu được với `MISSING`, bài dùng ảnh không publish được.
- **A4** Ảnh trùng ảnh đã có: báo và cho dùng lại ảnh cũ.
- **A5** Xóa ảnh đang được dùng: từ chối, liệt kê bài đang dùng.

**Quy tắc:** xóa tọa độ và thông tin máy ảnh khỏi file trước khi hiển thị công khai *(đề xuất)*.

### UC-25: Quản lý nguồn

1. Thêm nguồn: loại (thực địa, chính thức, phỏng vấn, web), tên, link, người thu thập, ngày thu thập, ghi chú quyền sử dụng.
2. Gắn một nguồn cho nhiều nội dung.
3. Mở nguồn để xem các nội dung đang dùng.

- **A1** Nguồn loại web thiếu link: từ chối.
- **A2** Xóa nguồn đang được dùng: từ chối, liệt kê bài đang dùng.
- **A3** Gỡ nguồn cuối cùng của bài đang publish: chỉ làm được trên bản nháp mới, và bản đó không publish được.

### UC-26: Quản lý khu vực và làng

1. Chọn một trong bảy khu vực, nhập vị trí và gắn bài giới thiệu (soạn theo UC-03).
2. Thêm làng hoặc khu trong khu vực: tên hai ngôn ngữ, vị trí, km trên cung Loop.

- **A1** Xóa làng đang có địa điểm hoặc dịch vụ: từ chối.
- **A2** Thêm hoặc xóa khu vực: không có chức năng, danh sách theo D-11.

### UC-29: Xóa hoặc lưu trữ dữ liệu

1. Chọn một mục và bấm xóa.
2. Hệ thống kiểm tra mục có đang được dùng hay từng publish không.
3. Bản nháp chưa từng publish: xác nhận rồi xóa hẳn. Nội dung từng publish: chuyển `ARCHIVED`, vẫn tìm và khôi phục được.

- **A1** Đang được nơi khác dùng (ví dụ địa điểm trong lịch trình): từ chối, liệt kê nơi đang dùng.
- **A2** Đang publish: phải unpublish trước (UC-05).
- **A3** Đang chờ duyệt: phải rút lại trước (UC-03 A3).
- **A4** Bản nháp do người khác soạn: EDITOR không xóa được, PUBLISHER xóa được *(đề xuất)*.

**Kết quả:** có nhật ký kèm dữ liệu trước khi xóa.

### UC-06: Nhập dữ liệu từ CSV

1. Tải file mẫu theo loại.
2. Chọn loại và tải file lên.
3. Hệ thống kiểm tra và cho xem trước: số dòng mới, dòng cập nhật, dòng lỗi.
4. Xác nhận; dữ liệu vào ở `DRAFT`, có nhật ký.

- **A1** File sai mã hóa hoặc thiếu cột: từ chối cả file.
- **A2** Một số dòng lỗi: nhập dòng đúng, trả danh sách dòng lỗi kèm lý do.
- **A3** Nhập lại cùng file: không tạo bản ghi trùng.
- **A4** Dòng khớp bài đang publish: tạo bản nháp mới, bản công khai không đổi.
- **A5** Tọa độ nằm ngoài vùng Hà Giang hoặc đảo kinh độ, vĩ độ: dòng đó bị từ chối.
- **A6** Quá giới hạn dung lượng hoặc số dòng: từ chối trước khi xử lý.
- **A7** Ô bắt đầu bằng `=`, `+`, `-`, `@`: lưu như chữ thường; khi xuất file lỗi thì vô hiệu hóa công thức.

## 6. CMS: duyệt và xuất bản

### UC-04: Duyệt và publish

**Tiền điều kiện:** bài có lượt duyệt `PENDING`; người duyệt có vai trò PUBLISHER, có thể là chính người soạn (D-10).

1. Mở hàng chờ duyệt, xếp theo thời gian gửi.
2. Mở bài, xem trước hai ngôn ngữ. Với bài đang publish, xem phần thay đổi so với bản công khai.
3. Xem bảng kiểm: nguồn, ngày kiểm tra, quyền ảnh, đồng ý, alt text.
4. Bấm publish. Hệ thống kiểm tra lại toàn bộ rồi đổi trạng thái.
5. Trang công khai cập nhật (UC-40).

- **A1** Thiếu nguồn hoặc ngày kiểm tra: từ chối, nêu rõ thiếu gì.
- **A2** Ảnh thiếu quyền, thiếu đồng ý hoặc hết hạn: từ chối, nêu ảnh nào.
- **A3** Bài đã được người khác quyết định: báo trạng thái hiện tại, không quyết định lại.
- **A4** Trả bài: chuyển về `DRAFT`, bắt buộc có lý do. Với bản sửa của bài đang publish, bản công khai giữ nguyên.
- **A5** EDITOR gọi publish: từ chối 403.
- **A6** Duyệt theo lô: từng bài được kiểm tra riêng, trả danh sách bài không đạt kèm lý do.
- **A7** Ngày kiểm tra ở tương lai: từ chối.
- **A8** Ảnh thiếu alt text ở ngôn ngữ sẽ hiển thị: từ chối, nêu ảnh nào.

**Kết quả:** trạng thái đổi, có nhật ký ghi người gửi và người duyệt, cache liên quan được xóa.

### UC-05: Unpublish hoặc khôi phục phiên bản

1. Mở nội dung đang publish, xem những nơi đang dùng nó (ví dụ lịch trình có điểm dừng này).
2. Unpublish kèm lý do; trang trả 404 ngay, bài thành `ARCHIVED`.
3. Muốn đăng lại: mở danh sách phiên bản, chọn một bản để khôi phục.

- **A1** Khôi phục phiên bản cũ: tạo bản nháp từ phiên bản đó và đi qua duyệt.
- **A2** Xóa cache lỗi: nội dung vẫn bị gỡ, hệ thống thử lại và ghi cảnh báo.
- **A3** Thiếu lý do: từ chối.
- **A4** Đang có bản sửa chờ duyệt: lượt duyệt đó thành `CANCELLED`, bản sửa vẫn được giữ.

### UC-27: Xử lý nhắc hạn

1. Trang chính CMS hiện ảnh sắp hết quyền, ảnh đang công khai mà thiếu đồng ý, và nội dung quá hạn kiểm tra, nếu có đặt hạn.
2. EDITOR kiểm tra lại, sửa ngày kiểm tra hoặc thay ảnh trên bản nháp mới, rồi gửi duyệt.

- **A1** Quá hạn kiểm tra: chỉ nhắc, không tự gỡ bài (D-12).
- **A2** Ảnh đang hiển thị thì hết quyền: ảnh tự ẩn, bài vẫn hiện, CMS nhắc thay ảnh ([D-20](decisions.md)).

### UC-40: Làm mới trang công khai

**Khởi động:** sau khi publish, unpublish hoặc đổi đường dẫn đã lưu xong.

1. Xác định trang bị ảnh hưởng: chi tiết, danh sách, khu vực, lịch trình có dùng, bản đồ, sitemap, cả hai ngôn ngữ.
2. Xóa cache ở backend, rồi báo Next.js làm mới các trang đó.

- **A1** Next.js không trả lời: thử lại, ghi cảnh báo; cache tự hết hạn theo TTL.
- **A2** Giao dịch lưu bị hủy: không xóa cache.

## 7. Tài khoản khách (P1)

Không chặn go-live (D-05). Tìm kiếm, xem, lập và xuất lộ trình dùng được khi chưa đăng nhập; tài khoản chỉ cần để lưu và chia sẻ.

### UC-50: Đăng ký tài khoản

1. Nhập email, mật khẩu, đồng ý chính sách quyền riêng tư.
2. Hệ thống gửi email xác thực; mở liên kết để kích hoạt.

- **A1** Email đã có tài khoản: màn hình báo như bình thường, email gửi đi hướng dẫn đăng nhập.
- **A2** Liên kết hết hạn: gửi lại được, có giới hạn số lần.

### UC-51: Đăng nhập, quên mật khẩu

1. Nhập email và mật khẩu, vào trang lộ trình của tôi.
2. Quên mật khẩu: nhập email, nhận liên kết đặt lại dùng một lần.

- **A1** Sai thông tin hoặc sai nhiều lần: như UC-20 A1, A2.
- **A2** Đặt lại mật khẩu: mọi phiên cũ hết hiệu lực.
- **A3** Email không tồn tại khi quên mật khẩu: báo giống như có tồn tại.

### UC-07: Lưu và chia sẻ lộ trình

1. Từ lộ trình vừa lập (UC-54), bấm lưu và đặt tên.
2. Trong "Lộ trình của tôi": mở, sửa, đổi tên, nhân bản, xóa.
3. Tạo liên kết chia sẻ, chọn thời hạn; thu hồi bất cứ lúc nào.

- **A1** Mở lộ trình của người khác bằng cách đổi ID: trả 404.
- **A2** Liên kết đã thu hồi hoặc hết hạn: trả 404.
- **A3** Xóa tài khoản: xóa lộ trình và vô hiệu mọi liên kết.
- **A4** Chưa đăng nhập mà bấm lưu: mời đăng nhập hoặc đăng ký, xong thì quay lại và giữ nguyên lộ trình vừa lập.
- **A5** Điểm trong lộ trình bị unpublish: giữ tên, ghi "không còn thông tin", bỏ liên kết.
- **A6** Sửa cùng lộ trình trên hai thiết bị: bên lưu sau được báo, không ghi đè.

### UC-52: Mở lộ trình được chia sẻ

1. Mở liên kết, xem tên và các điểm dừng, không cần đăng nhập.

- **A1** Người xem không sửa được, không thấy email hay tên chủ tài khoản.
- **A2** Trang luôn `noindex`.

### UC-53: Xem, sửa hồ sơ và xóa tài khoản

1. Mở hồ sơ, sửa tên hiển thị, ngôn ngữ hoặc mật khẩu.
2. Muốn xóa tài khoản: nhập lại mật khẩu, xác nhận.
3. Hệ thống xóa tài khoản, lộ trình, liên kết chia sẻ và mọi phiên.

- **A1** Sai mật khẩu: không đổi mật khẩu, không xóa.
- **A2** Đổi mật khẩu: các phiên ở thiết bị khác hết hiệu lực.
