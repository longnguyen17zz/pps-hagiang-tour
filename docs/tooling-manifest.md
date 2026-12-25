# Công cụ đã dùng

Ghi lại mọi GitHub Action, MCP, hook, plugin agent trước khi đưa vào dự án. Thư viện ứng dụng nằm trong `package-lock.json` và `pom.xml`.

| Công cụ | Phiên bản | SHA | Vai trò | Quyền |
|---|---|---|---|---|
| actions/checkout | v7.0.1 | `3d3c42e5aac5ba805825da76410c181273ba90b1` | Lấy mã nguồn trong CI | `contents: read` |
| actions/setup-node | v7.2.0 | `8fccf151e3ba8038c300f83b40c8fd1e94f9c5ce` | Cài Node, cache npm | `contents: read` |
| actions/setup-java | v6.3.0 | `d1374f8ac74474200d16ef8ecee22c7ae7a51880` | Cài JDK, cache Maven | `contents: read` |

## Cấu hình Claude Code (`.claude/`)

| Phần | Nội dung |
|---|---|
| `rules/` | Quy tắc backend, frontend, test và phạm vi, nạp theo file đang sửa |
| `skills/` | `/hg-new-ticket`, `/hg-add-migration`, `/hg-verify`, `/hg-cross-review`; tự viết, chỉ có hướng dẫn, không kèm script |
| `agents/` | `code-reviewer` (đọc và chạy lệnh xem), `security-auditor` (chỉ đọc file), `qa-reviewer` (chỉ đọc file, tự viết). Ba agent chấm chéo mỗi ticket theo `/hg-cross-review`; không agent nào được sửa code hay merge |
| `settings.json` | Quyền chạy lệnh dùng chung: cho phép kiểm tra, hỏi trước khi merge, chặn đọc `.env` và force push |
| `launch.json` | Cách chạy frontend và backend để xem trước |

Repo chưa có MCP, hook hay plugin nào.

### Nguồn tham khảo của `agents/`

Viết lại cho dự án, dựa trên ý tưởng từ [davila7/claude-code-templates](https://github.com/davila7/claude-code-templates) (AITMPL, giấy phép MIT). Không dùng công cụ cài đặt của họ.

| Agent gốc | Commit đã đọc | Kết quả review |
|---|---|---|
| `development-tools/code-reviewer` | `b68787aa418cc96ca5b05f46bf5e8bf11cc4c2e0` | Không có lệnh độc hại. Bỏ quyền Write, Edit; bỏ phần Python, Rust, Go; thêm Java, phạm vi dự án |
| `security/security-auditor` | `e42e8ba19c34d5957cf25aab0a358c117716005f` | Không có lệnh độc hại, chỉ quyền đọc. Bỏ các khung SOC 2, HIPAA, PCI DSS và số liệu mẫu viết sẵn dễ khiến báo cáo bịa số |

### Dùng khi làm giao diện (HG-03, HG-09)

PO chỉ định [JCodesMore/ai-website-cloner-template](https://github.com/JCodesMore/ai-website-cloner-template) (MIT). Đã đọc hướng dẫn agent và `package.json` ở commit `d0aa509f43e6f73a06ec391f88f8ab4c2a8aa79c`: không thấy lệnh độc hại, không có script tự chạy khi cài. **Chưa cài.**

- Dùng phần khảo sát và so sánh: bố cục, kích thước, trạng thái, mobile và desktop.
- Không dùng phần tải chữ, ảnh, font, logo của trang nguồn. Nội dung lấy từ Phòng Data, nhận diện theo D-24.
- Không dùng khung ứng dụng của họ: cần Node 24 và Next.js bản cũ hơn. Giữ `frontend/` hiện tại.

PO muốn kết hợp thêm hai nguồn sau. Không cài gói nào của họ.

| Nguồn | Giấy phép | Cách dùng |
|---|---|---|
| [Fragma UI](https://fragmaui.io.vn/) ([mã nguồn](https://github.com/minh-kendo25/Fragma-UI)) | MIT | Chép từng file `.tsx` cần dùng, đọc trước khi chép, giữ dòng bản quyền và ghi commit vào đây. Không chạy lệnh cài từ file `.tgz` trên trang của họ. Không dùng ảnh mẫu |
| [Shatter Type](https://pro.reactbits.dev/docs/components/shatter-type), React Bits Pro | Trả phí, cấm đưa mã vào repo công khai | Chỉ tham khảo mô tả công khai. Dự án tự viết `frontend/src/components/shatter-*` (D-25), không đọc hay chép mã của họ |

Hiệu ứng phải tắt khi người dùng bật giảm chuyển động, và tiêu đề vẫn là chữ thật để đọc được bằng trình đọc màn hình và công cụ tìm kiếm.

Font: Archivo (tiêu đề) và Be Vietnam Pro (nội dung), giấy phép OFL. `next/font` tải lúc build rồi phục vụ từ tên miền của mình, trình duyệt của khách không gọi Google.
