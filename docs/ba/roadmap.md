# Backlog

Mã `HG-xx` là mã tạm. Cần file WBS gốc để đối chiếu với mã T.

| Mã | Gate | Việc | Phụ thuộc |
|---|---|---|---|
| HG-01 | G0 | Repo, CI, môi trường dev | |
| HG-02 | G1/G3 | Duyệt PRD, SRS, system-design và `ba/`; chốt các câu hỏi `BQ` chặn HG-03 đến HG-05 | PO, Phòng Data |
| HG-03 | G2 | Wireframe 5 màn hình: Home, Map, Itinerary, Place, Guide, và trang khu vực (D-13) | HG-02 |
| HG-04 | G4 | Migration `V2`: nội dung, nguồn, media, tài khoản CMS, nhật ký | HG-02 |
| HG-05a | G4/G5 | CMS: đăng nhập, phân quyền, tài khoản, xem nhật ký | HG-04 |
| HG-05b | G4/G5 | CMS: soạn nội dung, nguồn, khu vực, làng, xóa và lưu trữ | HG-05a |
| HG-05c | G4/G5 | CMS: duyệt, publish, unpublish, khôi phục phiên bản | HG-05b |
| HG-06 | G4/G5 | Media: tải lên, quyền sử dụng, đồng ý, hết hạn | HG-04 |
| HG-07 | G4/G5 | API công khai, cache và xóa cache khi publish, unpublish (UC-40), ẩn ảnh hết quyền hoặc thiếu đồng ý (D-20), xóa cache cả khi sửa quyền ảnh | HG-04 |
| HG-08 | G4/G5 | Nhập CSV từ Phòng Data | HG-04 |
| HG-09 | G4/G5 | Trang web EN/VI, E2E Playwright trên DB tạo mới mỗi lần chạy | HG-03, HG-07 |
| HG-10 | G4/G5 | Bản đồ (T26) | ADR-0002, tài khoản map nếu cần |
| HG-11 | G4 | Staging, TLS, backup, giám sát | Hosting |
| HG-12 | G6/G7 | SEO, Core Web Vitals, analytics có đồng ý | Domain, GSC, GA4 |
| HG-13 | G7/G8 | QA, bảo mật, UAT, diễn tập khôi phục và rollback | HG-05 đến HG-12 |
| HG-14 | G9 | Go-live | Xác nhận của PO, pháp lý (T60) |
| HG-15 | G10 | P1: tài khoản khách, lưu và chia sẻ lộ trình, quản trị hồ sơ và lộ trình khách | HG-05, HG-16 |
| HG-16 | G4/G5 | Tự lập và xuất lộ trình trong trình duyệt | HG-09 |
