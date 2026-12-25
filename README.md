# Hà Giang – website thông tin du lịch

Giai đoạn 1 là website **chỉ cung cấp thông tin**: không đặt chỗ, không thanh toán, không giữ chỗ, không nhận cọc.

## Cấu trúc

| Thư mục | Nội dung |
|---|---|
| `frontend/` | Web công khai: Next.js + TypeScript |
| `backend/` | API và CMS: Java 21 + Spring Boot, Flyway |
| `docs/` | Tài liệu dự án, ADR, checklist QA |
| `docker-compose.yml` | Môi trường dev: PostgreSQL/PostGIS, Redis, backend, frontend |

Kiến trúc: [docs/system-design.md](docs/system-design.md). Mục lục tài liệu: [docs/README.md](docs/README.md). Quy tắc làm việc cho người và AI agent: [AGENTS.md](AGENTS.md).

## Chạy local

Cần Docker. Muốn chạy từng service ngoài Docker thì cần thêm Node (xem `frontend/.nvmrc`) và JDK 21.

```bash
cp .env.example .env      # điền DB_PASSWORD, REDIS_PASSWORD và INTERNAL_API_SECRET
docker compose up -d --build
```

| Địa chỉ | |
|---|---|
| http://localhost:3000 | Web |
| http://localhost:8080/cms | CMS nội bộ |
| http://localhost:8080/actuator/health | Trạng thái backend |
| http://localhost:8080/swagger-ui.html | Tài liệu API (chỉ khi `API_DOCS_ENABLED=true`) |
| `localhost:5433` | PostgreSQL (đổi bằng `DB_HOST_PORT`) |

Tài khoản CMS đầu tiên: điền `CMS_BOOTSTRAP_ADMIN_EMAIL` và `CMS_BOOTSTRAP_ADMIN_PASSWORD` trong `.env` rồi chạy lại `docker compose up -d`. Đăng nhập được rồi thì xóa hai dòng đó. Các tài khoản sau tạo trong CMS.

Khi sửa code, chỉ cần chạy phần nền bằng Docker rồi chạy service tương ứng:

```bash
docker compose up -d db redis
cd frontend && npm ci && npm run dev
cd backend && DB_PASSWORD=... REDIS_PASSWORD=... CMS_COOKIE_SECURE=false ./mvnw spring-boot:run
```

`docker compose down` dừng môi trường và giữ dữ liệu. Thêm `-v` sẽ **xóa** DB dev.

## Kiểm tra trước khi mở PR

```bash
cd frontend && npm run lint && npm run typecheck && npm test && npm run build
cd backend && ./mvnw verify      # cần Docker: test chạy trên PostGIS và Redis thật qua Testcontainers
```

CI chạy đúng các lệnh này. Nhánh `main` được bảo vệ, chỉ merge qua PR có CI xanh.

## Migration

Flyway quản lý schema, file nằm ở `backend/src/main/resources/db/migration`. Không sửa migration đã merge, luôn thêm file mới. Flyway bản miễn phí không có lệnh undo, nên mỗi migration phải tương thích với phiên bản ứng dụng liền trước: thêm cột trước, xóa cột ở lần phát hành sau.
