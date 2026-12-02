# BÁO CÁO KIỂM THỬ & SỬA LỖI — LUÔN VUI TƯƠI SHOP

**Dự án:** Luôn Vui Tươi Shop (`Spring Boot 3.3.4`, `Java 17`, `Thymeleaf`, `Spring Data JPA`, `SQL Server 2022`)  
**Môi trường kiểm thử:**
- Unit / Integration Test (MockMvc): Profile `test`, database tách biệt `luon_vui_tuoi_shop_test` (**23/23 PASS**).
- End-to-End Test (Playwright Chromium): `http://localhost:8080` (**34/34 PASS**).

---

## 1. Bảng tổng hợp chức năng & Kết quả kiểm thử

| STT | Nhóm chức năng | Trạng thái mã nguồn | Kết quả kiểm thử | Ghi chú |
| :-: | :--- | :--- | :---: | :--- |
| 1 | Trang chủ (`/`) & Responsive (375/768/1440px) | Đã có (đã tối ưu DTO) | **PASS** | Tách 3 query + `ProductCardDto`, TTFB < 1s |
| 2 | Danh mục, Tìm kiếm & Bộ lọc (`/san-pham`, Dưới 200K) | Đã có (đã sửa lỗi SQL & mốc 200K) | **PASS** | Đã sửa `duoi-200k` (`<= 199.999đ`) |
| 3 | Chi tiết sản phẩm (`/san-pham/{id}`) | Đã có (đã sửa XSS `th:utext`) | **PASS** | Escape HTML bằng `th:text`, ảnh fallback `onerror` |
| 4 | Giỏ hàng (`/gio-hang`: thêm, sửa SL, reload, xóa POST) | Đã có | **PASS** | Xóa chuyển sang `POST` + CSRF |
| 5 | Voucher giảm giá (`GiamGia` & `CartDto`) | Đã có (đã chuẩn hóa backend) | **PASS** | Đủ ca biên 0đ, 199.999đ, 200k, 500k, freeship 399k, tự gỡ |
| 6 | Thanh toán Online (`/dat-hang`, `/checkout`) | Đã có (đã sửa voucher session & double-submit) | **PASS** | Trừ tồn kho, trừ lượt voucher, chống bấm 2 lần |
| 7 | Đăng ký, Đăng nhập, Đổi mật khẩu | Đã có (đã nâng cấp BCrypt) | **PASS** | Mã hóa BCrypt + nâng cấp mật khẩu cũ khi login |
| 8 | Quản trị Admin (`/admin/**`, CRUD SP, Biến thể, Thuộc tính, Excel) | Đã có (đã thêm phân quyền & CSRF) | **PASS** | Chặn khách/STAFF vào `/admin/nhan-vien`, validate giá/ảnh |
| 9 | Quên mật khẩu qua Email/OTP | **CHƯA CÓ** | — | Đề xuất làm thêm nếu cần |
| 10 | Chặn 1 khách dùng lại 1 mã voucher lần 2 | **CHƯA CÓ** | — | Hiện chỉ trừ tổng lượt `giam_gia.so_luong` |
| 11 | Upload file ảnh trực tiếp từ máy (`MultipartFile`) | **CHƯA CÓ** | — | Hiện chỉ hỗ trợ nhập URL ảnh (`http(s)://`, `/`) |

---

## 2. Danh sách lỗi đã phát hiện & sửa chữa

| Mã lỗi | Mức độ | Bước tái hiện | Thực tế vs Mong đợi | Nguyên nhân gốc rễ | File & Dòng đã sửa |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **BUG-01** | **Nghiêm trọng** | Mở trang chủ `GET /` lần đầu hoặc sau khi DB idle. | Thực tế: mất ~25.9s. Mong đợi: < 1s. | `findAllActiveWithDetails()` `LEFT JOIN FETCH` đồng thời 2 `Set` (`danhSachAnh` + `danhSachChiTiet`) + `DISTINCT` trên `nvarchar(max)` + thiếu index FK làm SQL Server chờ `RESOURCE_SEMAPHORE`. Ngoài ra `index.html` dùng `.iterator().next()` trên `Set` không xác định thứ tự. | `SanPhamRepository.java` (L22–38), `SanPhamServiceImpl.java` (L35–102), `ProductCardDto.java` (mới), `HomeController.java` (L23–30), `client/index.html` (L535–580), `db_luon_vui_tuoi.sql` |
| **BUG-02** | **Nghiêm trọng** | Thêm SP >= 200k vào giỏ rồi chọn voucher tại `/gio-hang`; hoặc giảm SL xuống < 200k. | Thực tế: báo chưa đủ 200k hoặc tổng tiền nhảy về `0đ`. Mong đợi: tính đúng & tự gỡ khi < 200k. | Thẻ `<script>` trong `gio-hang.html` thiếu `th:inline="javascript"` làm biến client luôn bằng `0`; logic tính tiền nằm phân tán ở JS client. | `CartDto.java` (L24–180), `GioHangServiceImpl.java`, `GioHangController.java` (L172–208), `gio-hang.html`, `BanHangService.java` (L150–165) |
| **BUG-03** | **Nghiêm trọng** | Áp dụng voucher tại `/gio-hang` rồi bấm Đặt hàng ở `/checkout` không gửi lại param `maVoucher`. | Thực tế: đơn hàng không được giảm giá & không trừ lượt voucher. Mong đợi: dùng voucher đã lưu trong session `CartDto`. | `CheckoutController.xacNhanDatHang` chỉ đọc param `maVoucher`, bỏ qua `cart.getMaVoucher()`. | `CheckoutController.java` (L252–289) |
| **BUG-04** | **Nghiêm trọng** | Lưu `<script>alert(1)</script>` vào mô tả sản phẩm `sp.moTa` và mở `/san-pham/{id}`. | Thực tế: script có thể thực thi (XSS). Mong đợi: HTML bị escape an toàn. | Template dùng `th:utext` thay vì `th:text` cho `sp.moTa`. | `chi-tiet-san-pham.html` (L818), `san-pham-chi-tiet.html` (L818) |
| **BUG-05** | **Nghiêm trọng** | Truy cập link GET `/admin/san-pham/xoa/{id}` hoặc gửi POST không có CSRF token; lưu mật khẩu plain-text trong DB. | Thực tế: xóa được bằng GET, không có CSRF, mật khẩu lưu rõ. Mong đợi: POST + CSRF + BCrypt + phân quyền `ADMIN` cho `/admin/nhan-vien`. | Chưa tích hợp Spring Security (`PasswordEncoder`, CSRF) và các nút xóa dùng `@GetMapping`. | `pom.xml`, `SecurityConfig.java` (mới), `AuthServiceImpl.java`, `AuthController.java`, `TaiKhoanClientController.java`, `NhanVienAdminController.java`, `AdminSecurityInterceptor.java`, `SanPhamAdminController.java`, `DonHangAdminController.java`, `ThuocTinhAdminController.java`, `GioHangController.java`, và các template liên quan |
| **BUG-06** | **Cao** | Truy cập `GET /san-pham` (trang danh mục mặc định). | Thực tế: HTTP 500 (`SQLServerException: A column has been specified more than once in the order by list`). | `SanPhamRepository.filterClientSanPham` hardcode `ORDER BY sp.id DESC` trùng với `Sort.by(DESC, "id")` trong `Pageable`. | `SanPhamRepository.java` (L85–88) |
| **BUG-07** | **Cao** | Bấm menu `Dưới 200K` (`/san-pham?mucGia=duoi-200k`). | Thực tế: hiển thị cả sản phẩm giá đúng `200.000đ`. Mong đợi: chỉ < `200.000đ`. | `ShopController` gán `maxGia = 200000` với điều kiện `<= :maxGia`. | `ShopController.java` (L53–56) |
| **BUG-08** | **Cao** | Xóa màu sắc/thuộc tính đang được sản phẩm sử dụng trong transaction. | Thực tế: không flush ngay nên `try/catch` ở controller không bắt được FK error. Mong đợi: bắt `DataIntegrityViolationException` và báo flash `loi`. | `ThuocTinhServiceImpl.delete*` không gọi `.flush()` sau `deleteById(id)`. | `ThuocTinhServiceImpl.java` (L46–192) |
| **BUG-09** | **Trung bình** | Tạo/cập nhật sản phẩm hoặc biến thể với giá âm (`-50000`), mã rỗng, hoặc URL ảnh `javascript:alert(1)`. | Thực tế: thiếu kiểm tra ở controller. Mong đợi: báo lỗi rõ ràng. | Thiếu validate đầu vào ở `SanPhamAdminController`. | `SanPhamAdminController.java` (L286–327, 440–450, 495–505, 600–615) |
| **BUG-10** | **Trung bình** | Bấm nút Đặt hàng 2 lần liên tiếp nhanh. | Thực tế: có nguy cơ tạo 2 request xử lý song song. Mong đợi: chỉ tạo 1 đơn. | Chưa khóa theo session mutex & khóa nút submit. | `CheckoutController.java` (L196–331), `checkout.html` (L213) |
| **BUG-11** | **Thấp** | Mở trang chủ khi có ảnh Unsplash hỏng (`photo-1625910513413-7e2300b8e8f7`) hoặc màn hình 375px. | Thực tế: ảnh báo `net::ERR_FAILED`, tràn ngang nhẹ ở 375px. | Thiếu `onerror` fallback và `overflow-x: hidden`. | `db_luon_vui_tuoi.sql` (L456, 462), `index.html` (L26–33), và toàn bộ thẻ `<img>` sản phẩm |
| **BUG-12** | **Thấp** | Nhập form đăng ký `/dang-ky` với mật khẩu khớp nhưng trình duyệt vẫn chặn submit. | Thực tế: `confirmPassword` giữ customValidity cũ. | Chỉ bắt `pw.onchange` và `cpw.onkeyup` thay vì `input`/`change` trên cả 2 ô. | `register.html` (L157–173) |

---

## 3. Thời gian phản hồi trang chủ (`GET http://localhost:8080/`) trước và sau khi sửa

| Thời điểm đo | Kết quả đo | Ghi chú |
| :--- | :--- | :--- |
| **Trước khi sửa (ban đầu)** | **~25.964 ms** | Treo SQL Server `RESOURCE_SEMAPHORE` + tích Descartes |
| **Sau khi thêm index SQL (chưa tách query/DTO)** | Run 1: `1132 ms`; Run 2–5: `152–176 ms` | Vẫn còn tích Descartes & 4 query thừa ở `HomeController` |
| **Sau khi hoàn tất Giai đoạn 2 (5 lần liên tiếp)** | Run 1 (cold Thymeleaf): `1354 ms` (service: `250 ms`)<br>Run 2: **163 ms** (service: `68 ms`)<br>Run 3: **127 ms** (service: `44 ms`)<br>Run 4: **141 ms** (service: `24 ms`)<br>Run 5: **117 ms** (service: `37 ms`) | **Ổn định < 200 ms** cho mọi request sau khởi động |

---

## 4. Việc còn tồn đọng & Đề xuất cải thiện

1. **Gộp 2 template chi tiết sản phẩm:** Hiện có cả `chi-tiet-san-pham.html` và `san-pham-chi-tiet.html` trùng lặp nội dung; nên giữ 1 file duy nhất.
2. **Định dạng tiền tệ đồng nhất:** Thống nhất dùng dấu chấm `.` (chuẩn Việt Nam) giữa Thymeleaf và JavaScript (hiện Thymeleaf dùng `COMMA` còn JS dùng `vi-VN`).
3. **Chặn 1 tài khoản dùng lại 1 voucher nhiều lần:** Thêm bảng `khach_hang_giam_gia` để lưu lịch sử sử dụng voucher theo từng khách hàng.
4. **Tính năng Quên mật khẩu & Upload ảnh:** Bổ sung gửi OTP/Email reset mật khẩu và upload ảnh `MultipartFile` nếu cần.

---

## 5. 5 vấn đề nghiêm trọng nhất đã phát hiện

1. **Lỗi treo query trang chủ ~26 giây (`RESOURCE_SEMAPHORE`)** do `LEFT JOIN FETCH` đồng thời 2 `Set` (tích Descartes) + thiếu index khóa ngoại trên SQL Server.
2. **Lỗi bảo mật toàn diện trước Giai đoạn 4:** mật khẩu lưu plain-text, chưa có CSRF, các thao tác xóa/hủy/đổi trạng thái dùng `GET`, và không phân quyền tách biệt `ADMIN` với `STAFF` tại `/admin/nhan-vien`.
3. **Lỗ hổng XSS (`th:utext`)** trong hiển thị mô tả sản phẩm `sp.moTa` ở trang chi tiết sản phẩm.
4. **Lỗi tính tiền Voucher về `0đ` & bỏ qua `cart.getMaVoucher()` khi checkout** do JS đọc biến Thymeleaf chưa inline và `CheckoutController` chỉ tin param form.
5. **Lỗi HTTP 500 tại `/san-pham` (`ORDER BY` trùng cột)** và **bộ lọc "Dưới 200K" trả về cả sản phẩm `200.000đ`**.
