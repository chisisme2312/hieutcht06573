# TIẾN ĐỘ KIỂM THỬ & SỬA LỖI — LUÔN VUI TƯƠI SHOP

## GIAI ĐOẠN 1: KHẢO SÁT (HOÀN THÀNH)

### 1. Xác minh thư mục đang mở & điểm quay lại Git
- **Thư mục dự án:** `C:\Users\Dell\Desktop\luon-vui-tuoi-shop`
- **Xác minh bản đang chạy:** **ĐÚNG** là mã nguồn của bản đang chạy trên `http://localhost:8080` (có đầy đủ Giỏ hàng, Thanh toán, Voucher, Đăng nhập/Đăng ký, Quản trị Admin, Bán hàng tại quầy POS).
- **Git checkpoint:** Đã chạy `git status` và commit trạng thái trước kiểm toán (`Checkpoint before 6-phase audit`).

---

### 2. Kiến trúc & Danh sách thành phần hệ thống

#### a) Entities (`com.luonvuituoi.shop.entity` — 14 entities)
- `SanPham`, `SanPhamChiTiet`, `Anh`, `ChatLieu`, `CoAo`, `KichThuoc`, `LoaiSanPham`, `MauSac`, `NhaCungCap`
- `KhuyenMai` (`phanTramGiam`, `soTienGiam`), `GiamGia` (`maGiamGia`, `loaiGiamGia`, `giaTriGiam`, `giaTriToiThieu`, `toiDaGiamGia`, `soLuong`, `ngayBatDau`, `ngayKetThuc`)
- `KhachHang`, `DiaChi`, `NhanVien`, `VaiTro`, `HoaDon`, `HoaDonChiTiet`, `GioHangChiTiet`

#### b) Repositories (`com.luonvuituoi.shop.repository` — 16 repositories)
`AnhRepository`, `ChatLieuRepository`, `CoAoRepository`, `Dcrepository`, `GiamGiaRepository`, `GioHangChiTietRepository`, `HoaDonChiTietRepository`, `HoaDonRepository`, `KhachHangRepository`, `KhuyenMaiRepository`, `KichThuocRepository`, `LoaiSanPhamRepository`, `MauSacRepository`, `NhaCungCapRepository`, `NhanVienRepository`, `SanPhamChiTietRepository`, `SanPhamRepository`, `VaiTroRepository`.

#### c) Services (`com.luonvuituoi.shop.service` + `impl`)
- `AuthService` / `AuthServiceImpl`
- `SanPhamService` / `SanPhamServiceImpl`
- `SanPhamChiTietService` / `SanPhamChiTietServiceImpl`
- `ThuocTinhService` / `ThuocTinhServiceImpl`
- `GioHangService` / `GioHangServiceImpl`
- `HoaDonService` / `HoaDonServiceImpl`
- `BanHangService` (POS tại quầy)

#### d) Controllers & Routes (`com.luonvuituoi.shop.controller`)
- **Chung & Auth:**
  - `GlobalControllerAdvice`: gán `currentUser`, `cartCount` động cho mọi view.
  - `AuthController`: `GET/POST /login`, `GET/POST /dang-ky` (`/register`), `GET /logout`.
- **Client (`controller.client`):**
  - `HomeController`: `GET /`
  - `ShopController`: `GET /san-pham` (lọc/tìm kiếm/phân trang), `GET /san-pham/{id}` (chi tiết sản phẩm)
  - `GioHangController` (`/gio-hang`): `GET /`, `POST /them`, `POST /cap-nhat`, `GET/POST /xoa/{id}`, `POST /xoa-tat-ca`, `POST /voucher/ap-dung`, `POST /voucher/huy`, `GET /so-luong`
  - `CheckoutController`: `GET /dat-hang` (`/checkout`), `POST /api/tai-khoan/dia-chi/cap-nhat`, `POST /dat-hang/xac-nhan`, `GET /dat-hang/thanh-cong/{id}`, `GET /don-hang-cua-toi` (`/dhangcuatoi`)
  - `TaiKhoanClientController` (`/tai-khoan`): `GET /`, `POST /thong-tin/cap-nhat`, `POST /dia-chi/luu`, `POST /dia-chi/xoa/{id}`, `GET /doi-mat-khau`, `POST /doi-mat-khau`
  - `DonHangClientController`: `POST /dat-hang/succeed`, `GET /tra-cuu-don-hang`
- **Admin (`controller.admin`):**
  - `AdminDashboardController`: `GET /admin`
  - `SanPhamAdminController` (`/admin/san-pham`): `GET /`, `GET /them-moi`, `GET /chinh-sua/{id}`, `POST /luu`, `GET /xoa/{id}`, `GET /doi-trang-thai/{id}`, `GET /xuat-excel`, `GET /sua-font`, `GET /bien-the/{id}`, `POST /bien-the/luu`, `POST /bien-the/cap-nhat`, `GET /bien-the/xoa/{id}`, `POST /anh/them`, `GET /anh/xoa/{id}`
  - `ThuocTinhAdminController` (`/admin/thuoc-tinh`): CRUD `chat-lieu`, `co-ao`, `kich-thuoc`, `loai-san-pham`, `mau-sac`, `nha-cung-cap` (thao tác delete đang dùng `@GetMapping`)
  - `GiamGiaAdminController` (`/admin/giam-gia`): CRUD voucher
  - `BanHangTaiQuayController` (`/admin/ban-hang`): POS tạo hóa đơn, thêm/sửa/xóa SP, gán KH, voucher, thanh toán tiền mặt / QR
  - `DonHangAdminController`: `/admin/don-hang` (`/admin/qldhdh`), cập nhật trạng thái, hủy (`@GetMapping`), chi tiết
  - `HoaDonAdminController`: `/admin/hoa-don`
  - `KhachHangAdminController`: `/admin/khach-hang`
  - `NhanVienAdminController`: `/admin/nhan-vien`

#### e) Templates (`src/main/resources/templates` — 35 files)
- `auth/`: `login.html`, `register.html`
- `client/`: `index.html`, `san-pham.html`, `chi-tiet-san-pham.html`, `san-pham-chi-tiet.html`, `gio-hang.html`, `checkout.html`, `thanh-cong.html`, `dhangcuatoi.html`, `tai-khoan.html`
- `admin/`: `layout.html`, `dashboard.html`, `qldh.html`, `sdh.html`, `xmdh.html`, `ban-hang/{index,qr}.html`, `giam-gia/{index,form}.html`, `hoa-don/{index,chi-tiet}.html`, `khach-hang/{index,chi-tiet}.html`, `nhan-vien/{index,form}.html`, `san-pham/{index,form,bien-the}.html`, `thuoc-tinh/{chat-lieu,co-ao,kich-thuoc,loai-san-pham,mau-sac,nha-cung-cap}.html`

---

### 3. Xác minh các điểm nghi vấn trong GIAI ĐOẠN 1
1. **Controller phía Client:** Thực tế đã có đầy đủ controller cho trang chủ (`/`), danh mục & chi tiết (`/san-pham`, `/san-pham/{id}`), giỏ hàng (`/gio-hang`), thanh toán (`/dat-hang`, `/checkout`), tài khoản (`/tai-khoan`), đăng nhập/đăng ký (`/login`, `/dang-ky`). Nút "Thêm Vào Giỏ" đã có xử lý AJAX + Mua ngay; badge giỏ hàng lấy động qua `GlobalControllerAdvice` (`cartCount`).
2. **Logic `GiamGia` & `KhuyenMai`:**
   - `GiamGia` được áp dụng tại `CartDto` / `GioHangServiceImpl` / `CheckoutController` (online) và `BanHangService` (POS).
   - `KhuyenMai` gắn vào `SanPhamChiTiet.khuyenMai` (`phanTramGiam`, `soTienGiam`), nhưng trong `client/index.html` đang lấy phần tử đầu của `Set` bằng `.iterator().next()` và chỉ hiển thị `khuyenMai.phanTramGiam` (chưa xử lý nếu `phanTramGiam == null` hoặc dùng `soTienGiam`).
3. **Bảo mật:**
   - Không dùng Spring Security (`pom.xml` không có `spring-boot-starter-security`), thay bằng `AdminSecurityInterceptor` kiểm tra `HttpSession` cho `/admin/**`.
   - Mật khẩu trong DB và `AuthServiceImpl` hiện lưu/so sánh plain-text (chưa băm BCrypt).
   - Nhiều thao tác thay đổi dữ liệu (xóa, đổi trạng thái, hủy) vẫn dùng `@GetMapping` và chưa có CSRF token.
   - `application.properties` đang bật `spring.jpa.show-sql=true`, `spring.jpa.open-in-view=true`, và chứa mật khẩu DB plain-text.
   - `DatabaseFontFixer` đang là `CommandLineRunner` chạy mặc định mỗi lần khởi động; `FontFixTest` là `@SpringBootTest` chạm DB thật.

---

### 4. Bảng tổng hợp chức năng hiện trạng

| Nhóm chức năng | Trạng thái | Ghi chú chi tiết |
| :--- | :--- | :--- |
| Trang chủ (`/`) | **Có nhưng lỗi tiềm ẩn** | `findAllActiveWithDetails` vẫn `LEFT JOIN FETCH` 2 collection gây tích Descartes; `index.html` dùng `.iterator().next()` trên `Set` không xác định thứ tự; chưa chuẩn hóa DTO/giá ở service. |
| Danh mục & Tìm kiếm (`/san-pham`) | **Đã có và chạy được** | Hỗ trợ lọc loại, màu, size, mức giá, từ khóa, sắp xếp, phân trang. |
| Chi tiết SP (`/san-pham/{id}`) | **Đã có và chạy được** | Chọn biến thể màu/size, thêm giỏ AJAX / mua ngay. Tồn tại 2 template trùng (`chi-tiet-san-pham.html`, `san-pham-chi-tiet.html`). |
| Giỏ hàng & Voucher (`/gio-hang`) | **Đã có và chạy được** | Đã chuẩn hóa tính tiền `BigDecimal` ở `CartDto` backend. Cần kiểm thử thêm các ca biên (0đ, 199.999đ, 200.000đ, 200.001đ, 398.999đ, 399.000đ, 2 voucher, khoảng trắng/hoa-thường). |
| Thanh toán (`/dat-hang`, `/checkout`) | **Đã có và chạy được** | Cần kiểm thử chống double-submit (bấm 2 lần), trừ tồn kho, kiểm tra thông tin. |
| Đăng nhập / Đăng ký / Tài khoản | **Có nhưng cần nâng cấp bảo mật** | Hoạt động qua Session; mật khẩu chưa băm BCrypt. |
| Admin Dashboard & CRUD SP/Biến thể/Thuộc tính/Voucher/Đơn hàng/POS | **Có nhưng thiếu bảo mật chuẩn** | Chặn `/admin/**` qua `AdminSecurityInterceptor`, nhưng các route xóa/đổi trạng thái dùng `@GetMapping` và thiếu CSRF. |
| DB Test riêng (`luon_vui_tuoi_shop_test`) & `application-test.properties` | **CHƯA CÓ** | Cần tạo ở đầu Giai đoạn 2/3 để mọi test JUnit/MockMvc/Playwright không chạm DB thật. |

---

## GIAI ĐOẠN 2: SỬA LỖI TRANG CHỦ LOAD CHẬM (HOÀN THÀNH)

### 1. Nguyên nhân gốc rễ đã phát hiện & xử lý
1. **Tích Descartes trong `SanPhamRepository.findAllActiveWithDetails()`**: Query cũ `LEFT JOIN FETCH` đồng thời `danhSachAnh` và `danhSachChiTiet` trên `Set`, kết hợp `DISTINCT` với `mo_ta (nvarchar(max))` và thiếu index FK khiến SQL Server bị `RESOURCE_SEMAPHORE` wait (~25s ban đầu).
   - **Sửa:** Tách thành 3 truy vấn riêng biệt (`findAllActiveBaseWithMeta`, `findAllActiveWithImages`, `findAllActiveWithVariantsAndPromo`) trong `SanPhamRepository.java` và gộp ở `SanPhamServiceImpl.getActiveWithDetails()`.
2. **Logic hiển thị ngẫu nhiên & N+1 lazy ở `client/index.html`**: Dùng `.iterator().next()` trên `Set` không xác định thứ tự và truy cập lazy `khuyenMai` (chỉ đọc `phanTramGiam`, có nguy cơ hiện `-%` khi dùng `soTienGiam`).
   - **Sửa:** Tạo `ProductCardDto.java` và `SanPhamService.getHomeProductCards()` chuẩn bị sẵn `anhDaiDien`, `giaBanThapNhat`, `giaGoc`, `phanTramGiam`, `soTienGiam` theo thứ tự xác định (biến thể active giá thấp nhất, ảnh đầu theo `id`), loại bỏ 4 truy vấn thừa trong `HomeController.java` (`sanPhamMoiVe`, `sanPhamNoiBat`, `sanPhamBanChay`, `danhSachLoai` không dùng trong `index.html`).
3. **Cấu hình log SQL & khởi động:**
   - Tắt `spring.jpa.show-sql=false` ở `application.properties` (tạo `application-dev.properties` riêng cho dev), thêm `hibernate.default_batch_fetch_size=30`.
   - `DatabaseFontFixer`: thêm cờ `app.font-fixer.enabled=false` (không tự sửa DB mỗi lần khởi động).
   - Tạo DB test riêng `luon_vui_tuoi_shop_test` và `src/test/resources/application-test.properties`; chuyển `FontFixTest` sang `@ActiveProfiles("test")`.

### 2. Số liệu đo trang chủ (`GET http://localhost:8080/`)
- **Trước khi tối ưu ban đầu:** ~25.964 ms
- **Trước tinh chỉnh DTO (sau index):** Run 1: `1132 ms`, Run 2–5: `152–176 ms`
- **Sau tinh chỉnh Giai đoạn 2:**
  - `getHomeProductCards()` (tầng Service): **250 ms** (cold), **24–68 ms** (warm)
  - Tổng HTTP response: Run 1 (khởi tạo Thymeleaf): `1354 ms`; **Run 2–5: 163 ms, 127 ms, 141 ms, 117 ms** (đạt mục tiêu ổn định < 1s).

### 3. File đã sửa/tạo trong Giai đoạn 2
- `src/main/java/com/luonvuituoi/shop/dto/ProductCardDto.java` (mới)
- `src/main/java/com/luonvuituoi/shop/repository/SanPhamRepository.java`
- `src/main/java/com/luonvuituoi/shop/service/SanPhamService.java`
- `src/main/java/com/luonvuituoi/shop/service/impl/SanPhamServiceImpl.java`
- `src/main/java/com/luonvuituoi/shop/controller/client/HomeController.java`
- `src/main/resources/templates/client/index.html`
- `src/main/resources/application.properties` & `src/main/resources/application-dev.properties` (mới)
- `src/test/resources/application-test.properties` (mới)
- `src/main/java/com/luonvuituoi/shop/util/DatabaseFontFixer.java`
- `src/test/java/com/luonvuituoi/shop/FontFixTest.java`

---

## GIAI ĐOẠN 3: KIỂM THỬ VÀ SỬA CHỨC NĂNG ĐÃ CÓ — ADMIN VÀ TRANG CHỦ (HOÀN THÀNH)

### 1. Lỗi phát hiện & đã sửa
1. **Bộ lọc "Dưới 200K" (`ShopController.java` dòng 55):**
   - **Lỗi:** `duoi-200k` gán `maxGia = BigDecimal.valueOf(200000)` kết hợp `ct.giaBan <= :maxGia`, làm hiển thị cả sản phẩm có giá đúng `200.000đ` (vi phạm yêu cầu "không chứa sản phẩm từ 200.000đ trở lên").
   - **Sửa:** Đổi thành `maxGia = BigDecimal.valueOf(199999)`.
2. **Thiếu validate dữ liệu đầu vào ở Admin (`SanPhamAdminController.java`):**
   - **Lỗi:** Không kiểm tra rỗng `maSanPham`/`tenSanPham`, không chặn `giaBan < 0` và `soLuongTon < 0` ở cả sản phẩm cha lẫn biến thể, và không kiểm tra định dạng URL ảnh (`themAnh` có thể lưu chuỗi rỗng hoặc `javascript:...`).
   - **Sửa:** Bổ sung validate trả về flash `loi` rõ ràng tại `luuSanPham`, `luuBienThe`, `capNhatBienThe`, và `themAnh`.
3. **Xóa thuộc tính đang được sử dụng trong transaction (`ThuocTinhServiceImpl.java`):**
   - **Lỗi:** `deleteMauSac`, `deleteKichThuoc`, `deleteChatLieu`, `deleteCoAo`, `deleteLoaiSanPham`, `deleteNhaCungCap` gọi `deleteById(id)` mà không `flush()`, khiến vi phạm khóa ngoại không bị bắt ngay trong `try/catch` của `ThuocTinhAdminController` khi chạy trong cùng transaction.
   - **Sửa:** Thêm `.flush()` sau `deleteById(id)` cho cả 6 hàm xóa thuộc tính để `DataIntegrityViolationException` được ném và bắt ngay, hiển thị thông báo thân thiện thay vì văng lỗi 500.

### 2. Kết quả kiểm thử Giai đoạn 3 (`Phase3AdminAndCatalogIntegrationTest` trên `luon_vui_tuoi_shop_test`)
- **6/6 test PASS**:
  - Trang chủ render `ProductCardDto` HTTP 200 (`testHomePageRendersSuccessfully`).
  - Lọc `duoi-200k` hiển thị SP `199.000đ` và loại bỏ SP `200.000đ` (`testFilterUnder200kExcludes200k`).
  - Validate Admin sản phẩm (mã rỗng, giá âm) (`testAdminProductValidation`).
  - Validate biến thể (giá âm) & URL ảnh (`javascript:alert(1)`) (`testAdminVariantAndImageValidation`).
  - Xóa màu sắc đang được sản phẩm sử dụng trả về redirect + flash `loi` không văng 500 (`testDeleteAttributeInUseShowsFriendlyError`).
  - Xuất Excel `/admin/san-pham/xuat-excel` trả về HTTP 200 đúng Content-Type `.xlsx` (`testExportExcel`).

---

## GIAI ĐOẠN 4: BẢO MẬT CƠ BẢN (HOÀN THÀNH)

### 1. Các cải tiến bảo mật đã thực hiện
1. **Spring Security (`pom.xml`, `SecurityConfig.java`):**
   - Tích hợp `spring-boot-starter-security` và `BCryptPasswordEncoder`.
   - Bật bảo vệ **CSRF** (`CookieCsrfTokenRepository.withHttpOnlyFalse()` + `CsrfTokenRequestAttributeHandler`) cho toàn bộ request `POST`; giữ nguyên luồng đăng nhập `HttpSession` của `AuthController`.
2. **Mã hóa mật khẩu BCrypt (`AuthServiceImpl.java`, `AuthController.java`, `TaiKhoanClientController.java`, `NhanVienAdminController.java`):**
   - Đăng ký tài khoản mới, đổi mật khẩu, tạo/cập nhật nhân viên đều băm mật khẩu bằng `BCryptPasswordEncoder`.
   - Khi đăng nhập, hỗ trợ kiểm tra BCrypt và **tự động nâng cấp (lazy migration)** mật khẩu plain-text cũ trong DB sang BCrypt hash ngay sau khi xác thực thành công.
3. **Phân quyền theo vai trò (`AdminSecurityInterceptor.java`):**
   - Chặn truy cập `/admin/**` khi chưa đăng nhập (`/login?error=login_required`) và chặn khách hàng (`/?error=access_denied`).
   - Chặn nhân viên không phải `ADMIN` truy cập `/admin/nhan-vien/**` (`/admin?error=access_denied`).
4. **Chuyển thao tác thay đổi dữ liệu từ `GET` sang `POST`:**
   - Đã chuyển các endpoint xóa/hủy/đổi trạng thái tại `SanPhamAdminController`, `DonHangAdminController`, `ThuocTinhAdminController`, `GioHangController` từ `@GetMapping` sang `@PostMapping`, đồng bộ thành `<form th:action="..." method="post">` và bổ sung header `X-XSRF-TOKEN` cho các lệnh `fetch()` ở `chi-tiet-san-pham.html`, `san-pham-chi-tiet.html`, `gio-hang.html`, `checkout.html`.
5. **Chống XSS (`chi-tiet-san-pham.html`, `san-pham-chi-tiet.html`):**
   - Phát hiện `th:utext` tại phần mô tả sản phẩm (`sp.moTa`) có nguy cơ XSS nếu dữ liệu chứa `<script>`. Đã đổi sang `th:text` để escape HTML an toàn.
6. **Tách thông tin nhạy cảm (`application.properties`):**
   - Chuyển `spring.datasource.url`, `username`, `password` sang biến môi trường (`${DB_NAME:luon_vui_tuoi_shop}`, `${DB_USERNAME:sa}`, `${DB_PASSWORD:123456}`).

### 2. Kết quả kiểm thử Giai đoạn 4 (`Phase4SecurityIntegrationTest` trên `luon_vui_tuoi_shop_test`)
- **4/4 test PASS**:
  - Tự động nâng cấp mật khẩu plain-text cũ sang BCrypt khi đăng nhập (`testLoginUpgradesPlainTextPasswordToBcrypt`).
  - Chặn chưa đăng nhập, chặn `CUSTOMER` vào `/admin`, chặn `STAFF` vào `/admin/nhan-vien` (`testRoleBasedAccessControl`).
  - `POST` thiếu CSRF token bị từ chối `403`, có CSRF token thành công; `GET` vào endpoint xóa trả về `405 Method Not Allowed` (`testCsrfProtectionAndPostOnlyDelete`).
  - `<script>alert(...)</script>` trong tên và mô tả sản phẩm được escape khi render (`testXssEscapingInProductDetail`).

---

## GIAI ĐOẠN 5: VOUCHER / GIỎ HÀNG / THANH TOÁN (HOÀN THÀNH)

### 1. Lỗi phát hiện & đã sửa
1. **`CheckoutController.xacNhanDatHang` bỏ qua `cart.getMaVoucher()` nếu param `maVoucher` rỗng:**
   - **Lỗi:** Khi khách đã áp dụng voucher tại `/gio-hang` (lưu trong `CartDto` của session) và tiến hành đặt hàng mà không truyền lại `maVoucher` trong form POST, `CheckoutController` không đọc `cart.getMaVoucher()`, khiến đơn hàng không được giảm giá và không trừ lượt voucher.
   - **Sửa:** Dùng `effectiveVoucherCode = (maVoucher != null && !maVoucher.isBlank()) ? maVoucher.trim() : cart.getMaVoucher()`.
2. **Chống đặt hàng trùng khi bấm nút 2 lần (Double-submit):**
   - **Sửa:** Đồng bộ hóa khối đặt hàng trong `CheckoutController.xacNhanDatHang` theo `WebUtils.getSessionMutex(session)` (request thứ 2 thấy giỏ đã trống sẽ chuyển về `/gio-hang`, không tạo đơn thứ 2), kết hợp khóa nút `.btn-order` ở `checkout.html` khi submit.

### 2. Kết quả kiểm thử Giai đoạn 5 (`Phase5VoucherAndCheckoutTest` trên `luon_vui_tuoi_shop_test` + `VoucherCalculationTest`)
- **5/5 Integration Test + 7/7 Unit Test PASS**:
  - Ca biên đơn hàng: `0đ`, `199.999đ` (từ chối), `200.000đ`, `200.001đ`, `500.000đ` (áp dụng đúng).
  - Biên Freeship `399.000đ`: `398.999đ` (ship `30.000đ`) vs `399.000đ` (ship `0đ`).
  - Áp 2 voucher cùng lúc: voucher mới thay thế voucher cũ, không cộng dồn.
  - Mã có khoảng trắng & sai hoa-thường (`"  vuituoi10  "`): chuẩn hóa và áp dụng thành công.
  - Đặt hàng thành công trừ tồn kho (`10 -> 8`), trừ lượt voucher (`1 -> 0`), bấm lần 2 không tạo đơn trùng, dùng lại voucher hết lượt bị chặn.

---

## GIAI ĐOẠN 6: RÀ SOÁT CHỨC NĂNG CHƯA CÓ & TỔNG KẾT (HOÀN THÀNH)

- Tất cả chức năng cốt lõi phía khách hàng (Trang chủ, Danh mục & Lọc, Chi tiết SP, Giỏ hàng, Voucher, Thanh toán, Đăng nhập/Đăng ký, Tài khoản, Đơn hàng của tôi) **ĐỀU ĐÃ CÓ** trong mã nguồn và đã vượt qua **34/34 Playwright E2E** + **23/23 JUnit/MockMvc** trên DB test riêng (`luon_vui_tuoi_shop_test`).
- Các hạng mục nâng cấp thêm chưa triển khai (chờ duyệt nếu cần):
  1. **Quên mật khẩu qua Email/OTP:** Hiện chưa có luồng reset password tự động.
  2. **Giới hạn 1 khách hàng chỉ dùng mỗi voucher 1 lần:** Cần bảng trung gian `khach_hang_giam_gia` (hiện chỉ trừ lượt dùng chung `giam_gia.so_luong`).
  3. **Upload file ảnh trực tiếp (MultipartFile) thay vì dán URL:** Hiện chỉ hỗ trợ nhập URL ảnh.
  4. **Gộp 2 template trùng lặp:** `chi-tiet-san-pham.html` và `san-pham-chi-tiet.html`.
- Đã xuất báo cáo chi tiết tại `BAO_CAO.md`.

---

## PHẦN A: ĐỊA CHỈ NHẬN HÀNG NGAY TẠI TRANG THANH TOÁN (HOÀN THÀNH)

### 1. Khảo sát & Nguyên nhân lỗi
- Entity `DiaChi` đã có sẵn 4 cột riêng: `duong`, `xa_phuong`, `quan_huyen`, `tinh_thanh_pho` (lưu tên đơn vị hành chính) và `mac_dinh`. Giữ nguyên cấu trúc DB này, không cần migration.
- Nguyên nhân lỗi thừa dấu phẩy (`"tôi đẹp trai,, Dịch Vọng..."`): hộp thoại cũ chỉ có 1 ô `modalInputDiaChi` nạp sẵn `defaultDiaChi` (đã ghép đủ Tỉnh/Quận/Phường) nhưng khi lưu chỉ ghi đè `dc.setDuong(...)` mà giữ nguyên `xaPhuong`/`quanHuyen`/`tinhThanhPho` cũ, đồng thời không cắt dấu phẩy thừa.

### 2. Giải pháp đã triển khai
- **Dữ liệu hành chính cục bộ (`src/main/resources/static/data/vn/`):** Đóng gói 63 tỉnh/thành (`provinces.json`), 696 quận/huyện (`districts/{code}.json`), 10.040 phường/xã (`wards/{code}.json`) để lazy-load theo từng cấp qua `fetch`, không gọi API bên ngoài.
- **Hàm ghép chuỗi dùng chung (`DiaChiService.formatFullAddress` & `normalizeAddressString`):** Cắt khoảng trắng và dấu phẩy thừa, bỏ phần rỗng, nối bằng `", "`. `DiaChi.getDiaChiDayDu()` và `CheckoutController` đều dùng chung hàm này.
- **Validate 2 phía & Bảo mật (`CheckoutController.capNhatDiaChiNhanHang`, `checkout.html`):**
  - Client & Server kiểm tra: `hoTen` bắt buộc (<= 100 ký tự), `soDienThoai` đúng chuẩn VN (`0` hoặc `+84`, 10 số), `email` đúng định dạng nếu có, `tinhThanhPho`/`quanHuyen`/`xaPhuong` bắt buộc và phải hợp lệ theo phân cấp trong JSON cục bộ, `duong` không toàn khoảng trắng (<= 200 ký tự).
  - Kiểm tra quyền sở hữu `diaChiId` (trả `403` nếu sửa địa chỉ người khác), bật CSRF, render bằng `textContent` chống XSS, cập nhật AJAX không reload trang (giữ nguyên giỏ hàng, voucher, tổng tiền).
  - **Phí vận chuyển:** Hiện `CartDto.getPhiVanChuyen()` chỉ phụ thuộc `tamTinh >= 399.000đ`, chưa có logic tính theo khu vực.
  - **Snapshot đơn hàng:** `HoaDon.diaChiGiaoHang` lưu snapshot tên, SĐT, địa chỉ đã chuẩn hóa tại thời điểm đặt hàng.

### 3. Kết quả kiểm thử Phần A (`PartACheckoutAddressIntegrationTest` trên `luon_vui_tuoi_shop_test`)
- **6/6 Integration Test PASS**:
  - Hàm ghép chuỗi bỏ phần rỗng & dấu phẩy thừa (`testSharedAddressFormatter`).
  - Validate từ chối rỗng, SĐT sai, email sai, khoảng trắng, quận không thuộc tỉnh (`testServerValidationRejectsInvalidInputs`).
  - Từ chối `403` khi sửa `diaChiId` của khách khác (`testOwnershipCheckBlocksEditingOtherUserAddress`).
  - Cập nhật hợp lệ lưu vào địa chỉ mặc định (`testValidAddressUpdateSavesToDefault`).
  - Đổi địa chỉ mặc định sau khi đặt hàng không làm thay đổi đơn cũ (`testOrderSnapshotPreservedWhenDefaultAddressChanges`).
  - Địa chỉ chứa `<script>` bị escape an toàn (`testAddressWithScriptTagIsEscaped`).

---

## PHẦN B: LỊCH SỬ ĐƠN HÀNG VÀ HỦY ĐƠN

### B1. Khảo sát
- **Controller & Template:** `CheckoutController.donHangCuaToi` (`GET /don-hang-cua-toi`, `/dhangcuatoi`) -> `templates/client/dhangcuatoi.html`.
- **Entities & Repositories:** `HoaDon`, `HoaDonChiTiet`, `HoaDonRepository`, `HoaDonChiTietRepository`.
- **Trạng thái đơn (`HoaDon.trangThai`):** Lưu dạng `String`: `"Chờ xác nhận"`, `"Đã xác nhận"`, `"Đang giao hàng"`, `"Đã hoàn thành"`, `"Đã hủy"`.
- **Vấn đề phát hiện:**
  1. `donHangCuaToi` khi chưa đăng nhập lại trả về 10 đơn online mới nhất (lộ đơn của khách khác) thay vì chuyển hướng `/login`.
  2. Các tab trong `dhangcuatoi.html` chỉ là `<button>` tĩnh, không lọc theo trạng thái; cuối trang còn sót HTML tĩnh `#DH202688`; ảnh sản phẩm bị hardcode.
  3. Duyệt `donHang.danhSachChiTiet` trong Thymeleaf gây N+1 queries.
  4. Chưa có chức năng khách tự hủy đơn và bảng `hoa_don` chưa có cột `ly_do_huy`, `ngay_huy`, `nguoi_huy`, `can_hoan_tien`.


### B2 & B3. Giải pháp đã triển khai
- **SQL Migration (`database/migration_part_b_huy_don.sql`):** Bổ sung 4 cột vào `dbo.hoa_don` (`ly_do_huy NVARCHAR(300)`, `ngay_huy DATETIME2`, `nguoi_huy NVARCHAR(100)`, `can_hoan_tien BIT`) + index `IX_hoa_don_khach_hang_ngay_tao`. *(Chưa chạy lên DB thật `luon_vui_tuoi_shop` theo quy tắc an toàn).*
- **Entity & Repository (`HoaDon.java`, `HoaDonRepository.java`, `HoaDonChiTietRepository.java`, `AnhRepository.java`):**
  - Thêm `lyDoHuy`, `ngayHuy`, `nguoiHuy`, `canHoanTien`.
  - Thêm `countByTrangThaiForKhachHang` (1 query `GROUP BY` đếm cho tất cả các tab).
  - Thêm `findByHoaDonIdInWithDetails` và `findBySanPhamIdInOrderByIdAsc` (batch query theo lô trang, loại bỏ N+1 và tích Descartes).
  - Thêm `cancelOrderIfPending` (UPDATE có điều kiện với tham số `:daHuy`, `:choXacNhan` để chống lỗi Unicode SQL Server và chống hủy trùng đồng thời).
- **Service & DTO (`OrderHistoryDto.java`, `OrderHistoryService.java`):**
  - Lọc theo tab (`tat-ca`, `cho-xac-nhan`, `dang-giao`, `da-hoan-thanh`, `da-huy`), phân trang server-side.
  - `cancelCustomerOrder`: validate lý do (không rỗng, tối đa 300 ký tự), kiểm tra quyền sở hữu và trạng thái `"Chờ xác nhận"`, hoàn tồn kho (`hoanTonKhoAtomic` + `capNhatConHang`), hoàn 1 lượt voucher nếu có, đánh dấu `canHoanTien = true` nếu thanh toán chuyển khoản.
- **Controller & UI (`CheckoutController.java`, `dhangcuatoi.html`, `DonHangAdminController.java`, `admin/qldh.html`):**
  - `/don-hang-cua-toi` bắt buộc đăng nhập (chuyển hướng `/login?redirect=/don-hang-cua-toi`).
  - `dhangcuatoi.html` dùng tab server-side kèm badge số lượng, modal `#modalHuyDon` chọn lý do + "Khác", POST + CSRF, escape XSS bằng `th:text`, xóa sạch HTML tĩnh `#DH202688`.
  - `DonHangAdminController` chặn duyệt/giao đơn đã `"Đã hủy"`, và `admin/qldh.html` hiển thị lý do hủy + nhãn "Cần hoàn tiền".

### B4. Kết quả kiểm thử
- **Integration & Unit Test (`mvn test` trên `luon_vui_tuoi_shop_test`):** **34/34 PASS** (0 failures, 0 errors, 0 skipped):
  - `PartACheckoutAddressIntegrationTest`: 6/6 PASS
  - `PartBOrderHistoryAndCancelTest`: 6/6 PASS (bao gồm kiểm tra `Statistics.getPrepareStatementCount() <= 6` không N+1)
  - `Phase3AdminAndCatalogIntegrationTest`: 6/6 PASS
  - `Phase4SecurityIntegrationTest`: 4/4 PASS
  - `Phase5VoucherAndCheckoutTest`: 5/5 PASS
  - `VoucherCalculationTest`: 7/7 PASS
- **Playwright E2E (`e2e/tests/part_a_b.spec.js` trên server test `localhost:18080` + `luon_vui_tuoi_shop_test`):** **1/1 PASS** (8.7s) — kiểm tra trọn vẹn đổi địa chỉ liên kết 3 cấp không reload trang, đặt hàng, lọc tab và hủy đơn.
