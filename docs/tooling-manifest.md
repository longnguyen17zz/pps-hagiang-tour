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
| `skills/` | `/hg-new-ticket`, `/hg-add-migration`, `/hg-verify`; tự viết, chỉ có hướng dẫn, không kèm script |
| `agents/` | `code-reviewer` (đọc và chạy lệnh xem), `security-auditor` (chỉ đọc file) |
| `settings.json` | Quyền chạy lệnh dùng chung: cho phép kiểm tra, hỏi trước khi merge, chặn đọc `.env` và force push |
| `launch.json` | Cách chạy frontend và backend để xem trước |

Repo chưa có MCP, hook hay plugin nào.

### Nguồn tham khảo của `agents/`

Viết lại cho dự án, dựa trên ý tưởng từ [davila7/claude-code-templates](https://github.com/davila7/claude-code-templates) (AITMPL, giấy phép MIT). Không dùng công cụ cài đặt của họ.

| Agent gốc | Commit đã đọc | Kết quả review |
|---|---|---|
| `development-tools/code-reviewer` | `b68787aa418cc96ca5b05f46bf5e8bf11cc4c2e0` | Không có lệnh độc hại. Bỏ quyền Write, Edit; bỏ phần Python, Rust, Go; thêm Java, phạm vi dự án |
| `security/security-auditor` | `e42e8ba19c34d5957cf25aab0a358c117716005f` | Không có lệnh độc hại, chỉ quyền đọc. Bỏ các khung SOC 2, HIPAA, PCI DSS và số liệu mẫu viết sẵn dễ khiến báo cáo bịa số |
