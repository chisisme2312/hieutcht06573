# KẾ HOẠCH KIỂM THỬ (TEST PLAN) — LUÔN VUI TƯƠI SHOP

**Mục tiêu:** Kiểm thử toàn bộ chức năng trên database test riêng (`luon_vui_tuoi_shop_test` qua biến môi trường `SPRING_DATASOURCE_URL`), không sửa mã nguồn/template/cấu hình. Dữ liệu test tạo mới mang tiền tố `TEST_`.

---

## 1. Tổng quan kiến trúc hiện có (từ khảo sát code)

- **Controllers Client:** `HomeController` (`/`), `ShopController` (`/san-pham`, `/san-pham/{id}`), `GioHangController` (`/gio-hang/**`), `CheckoutController` (`/checkout`, `/dat-hang/**`, `/don-hang-cua-toi/**`), `DanhGiaClientController` (`/don-hang-cua-toi/da-nhan-hang/{id}`, `/danh-gia/**`), `TraHangClientController` (`/tra-hang/**`), `TaiKhoanClientController` (`/tai-khoan/**`), `InfoPageController` (`/gioi-thieu`, `/chinh-sach-*`, ...), `AuthController` (`/login`, `/dang-ky`, `/logout`).
- **Controllers Admin:** `AdminDashboardController` (`/admin`), `SanPhamAdminController` (`/admin/san-pham/**`), `ThuocTinhAdminController` (`/admin/thuoc-tinh/{mau-sac|kich-thuoc|chat-lieu|loai-san-pham|nha-cung-cap}/**`), `BanHangTaiQuayController` (`/admin/ban-hang/**`), `HoaDonAdminController` (`/admin/hoa-don/**`), `DonHangAdminController` (`/admin/qldhdh`, `/admin/don-hang/**`), `GiamGiaAdminController` (`/admin/giam-gia/**`), `DanhGiaAdminController` (`/admin/danh-gia/**`), `TraHangAdminController` (`/admin/tra-hang/**`), `KhachHangAdminController` (`/admin/khach-hang/**`), `NhanVienAdminController` (`/admin/nhan-vien/**`).
- **Templates:** `client/` (12 trang), `admin/` (dashboard, layout, qldh, ban-hang, giam-gia, hoa-don, khach-hang, nhan-vien, san-pham, thuoc-tinh, danh-gia, tra-hang).

---

## 2. Danh sách Test Case (Phạm vi A–G + Các nghi vấn + Luồng mở rộng)

### A. Trang khách `/`
| Mã | Chức năng | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|
| TC-A01 | Hiển thị sản phẩm đang kinh doanh | Mở `/`, đối chiếu DB `san_pham WHERE trang_thai = 1` | Chỉ hiện SP đang kinh doanh; tên, ảnh (gồm ảnh mặc định fallback), giá thấp nhất, giá gạch, nhãn giảm %, sao đánh giá, chất liệu, loại áo khớp DB. |
| TC-A02 | Link, menu, nút điều hướng & Footer | Bấm toàn bộ link menu (Trang chủ, Tất cả SP, Hàng mới về, Áo thun, Polo, Sơ mi, Dưới 200K), link footer, nút Đăng ký, nút Trang Admin | Điều hướng đúng route, HTTP 200 (hoặc redirect `/login` nếu chưa đăng nhập Admin), không 404/500. |
| TC-A03 | Responsive Desktop & Mobile | Kiểm tra ở `1440px` và `390px` | Không tràn ngang (`scrollWidth <= innerWidth`), thẻ sản phẩm, menu, giỏ hàng hiển thị gọn, không vỡ layout. |

### B. Admin `/admin`
| Mã | Chức năng | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|
| TC-B01 | Dashboard số liệu thật & lọc doanh thu | Đăng nhập Admin vào `/admin`, thử lọc `Hôm nay`, `7 ngày`, `Tháng này`, `Từ ngày -> Đến ngày`; đối chiếu `sqlcmd` | Số liệu khớp DB, doanh thu **không tính phí ship** (`tong_tien - phi_giao_hang`), bỏ qua đơn hủy/hoàn tiền. |
| TC-B02 | Toàn bộ mục Sidebar Admin | Bấm lần lượt từng mục trên sidebar (`/admin`, `/admin/san-pham`, `/admin/ban-hang`, `/admin/hoa-don`, `/admin/qldhdh`, `/admin/tra-hang`, `/admin/giam-gia`, `/admin/danh-gia`, `/admin/khach-hang`, `/admin/nhan-vien`) | Tất cả mục mở đúng trang HTTP 200, sidebar cố định không bị kéo dài quá nút Đăng xuất. |

### C. Thuộc tính `/admin/thuoc-tinh/{mau-sac|kich-thuoc|chat-lieu|loai-san-pham|nha-cung-cap}`
| Mã | Chức năng | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|
| TC-C01 | Xem, thêm, sửa, hủy sửa (cả 5 trang) | Với cả 5 trang: thêm `TEST_...`, bấm Sửa, đổi tên/trạng thái, bấm Hủy sửa; kiểm tra `sqlcmd` | Lưu/cập nhật đúng vào DB; hủy sửa quay về danh sách sạch. |
| TC-C02 | Validate đầu vào thuộc tính | Thử tên trống, toàn dấu cách, trùng tên, quá dài (>255 ký tự), tiếng Việt có dấu, ký tự đặc biệt, `<script>alert(1)</script>` | Không lưu dữ liệu rỗng/trùng; `<script>` bị escape khi render (không popup XSS). |
| TC-C03 | Xóa thuộc tính đang được sản phẩm dùng | Bấm Xóa thuộc tính đang gắn với sản phẩm / biến thể | Bị chặn, hiển thị thông báo flash lỗi rõ ràng, không văng trang 500. |

### D. Danh sách sản phẩm `/admin/san-pham`
| Mã | Chức năng | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|
| TC-D01 | Tìm kiếm & Lọc kết hợp | Tìm theo tên, theo mã; lọc theo loại, trạng thái; kết hợp nhiều bộ lọc; bấm xóa lọc | Trả đúng tập sản phẩm khớp DB, xóa lọc khôi phục toàn bộ. |
| TC-D02 | Phân trang & Tham số biên | Chuyển trang (8 dòng/trang) khi đang lọc; thử `page=-1`, `page=999`, `size=0` | Giữ bộ lọc khi chuyển trang; tham số biên không gây lỗi 500. |
| TC-D03 | Bật/tắt kinh doanh nhanh | Đổi trạng thái 1 sản phẩm trên danh sách, kiểm tra `/` | Sản phẩm ẩn/hiện tương ứng trên trang khách `/`. |
| TC-D04 | Xuất Excel `/admin/san-pham/xuat-excel` | Tải file `.xlsx`, kiểm tra nội dung | File tải thành công, đúng tiêu đề, số dòng, số biến thể, tổng tồn, tiếng Việt UTF-8 không lỗi font. |
| TC-D05 | Endpoint `/admin/san-pham/sua-font` | Gọi `/admin/san-pham/sua-font` | Ghi nhận kết quả thực tế (chuyển hướng, flash, tác động DB nếu có). |

### E. Thêm / Sửa / Xóa sản phẩm
| Mã | Chức năng | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|
| TC-E01 | Thêm mới SP với nhiều màu x nhiều size + upload ảnh | Tạo `TEST_SP01` chọn 2 màu x 2 size, upload 3 ảnh -> kiểm tra DB, `/` và `bien-the` | Sinh đúng 4 biến thể, đúng mã, giá, tồn kho; 3 ảnh lưu bảng `anh` & hiện ở `/` + `bien-the`. |
| TC-E02 | Thêm mới không chọn màu/size, trùng mã, bỏ trống | Thử bỏ chọn màu/size; thử mã trùng `TEST_SP01`; bỏ trống mã/tên | Xử lý hợp lệ hoặc báo flash `loi` rõ ràng, không tạo dữ liệu rác/lỗi 500. |
| TC-E03 | Sửa sản phẩm & so sánh mọi cột DB | Sửa từng trường của `TEST_SP01`, đối chiếu tất cả cột `dbo.san_pham` trước/sau bằng `sqlcmd` | Chỉ các trường sửa thay đổi, không mất `co_ao` hay `ngay_tao`. |
| TC-E04 | Xóa sản phẩm | Xóa SP mới; thử xóa SP đã có trong giỏ hàng hoặc hóa đơn | Chuyển trạng thái Ngừng kinh doanh an toàn, bảo toàn lịch sử đơn hàng. |

### F. Biến thể và ảnh `/admin/san-pham/bien-the/{id}`
| Mã | Chức năng | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|
| TC-F01 | Thêm, sửa (popup), xóa biến thể & trùng màu+size | Thêm mới, bấm Sửa trên popup, thử tạo trùng màu+size, xóa biến thể | Lưu/cập nhật/xóa đúng DB; trùng màu+size bị chặn hợp lý. |
| TC-F02 | Biên giá & tồn kho | Nhập giá/tồn = `0`, `-10`, `999999999`, `199.5`, `"abc"` | Số âm hoặc chữ bị từ chối ở server; không lưu giá/tồn âm vào DB. |
| TC-F03 | Biến thể "Ngừng" & giá trang khách | Chuyển biến thể rẻ nhất sang Ngừng bán, kiểm tra `/` | Trang khách lấy giá biến thể đang bán thấp nhất, không lấy giá biến thể Ngừng. |
| TC-F04 | Upload ảnh, URL ảnh & xóa ảnh | Upload file hợp lệ, file sai định dạng; dán URL hợp lệ, URL `javascript:...`, URL quá dài; bấm xóa ảnh upload | File sai định dạng bị chặn; xóa ảnh upload xóa cả dòng DB lẫn file vật lý trong `uploads/san-pham/`. |

### G. Kiểm tra chung & Bảo mật
| Mã | Chức năng | Bước thực hiện | Kết quả mong đợi |
|---|---|---|---|
| TC-G01 | ID không tồn tại | Truy cập `/edit/999999`, `/chinh-sua/999999`, `/bien-the/999999`, `/delete/999999` | Báo lỗi thân thiện / redirect, không văng Whitelabel 500. |
| TC-G02 | Phân quyền & Xác thực Admin | Chưa đăng nhập hoặc đăng nhập `CUSTOMER` truy cập `/admin/**` | Chuyển hướng về `/login` hoặc `/?error=access_denied`. |
| TC-G03 | GET vào endpoint xóa / đổi trạng thái & CSRF | Gõ thẳng URL `GET` vào các route `/delete/{id}`, `/xoa/{id}`, `/doi-trang-thai/{id}`; gửi `POST` thiếu CSRF | `GET` trả `405 Method Not Allowed`, `POST` thiếu CSRF trả `403`. |
| TC-G04 | Console trình duyệt, stack trace, 404/500 | Theo dõi Console + Network xuyên suốt các bước test | Không có JS error, không có HTTP 500 hay Whitelabel Error Page. |

### H. Kiểm chứng 7 Nghi vấn từ mã nguồn
| Mã | Nghi vấn cần kiểm chứng | Cách tái hiện |
|---|---|---|
| NV-01 | Popup sửa biến thể điền giá `199.000`, `step=1000` chặn lưu | Mở popup sửa biến thể, **không đổi gì**, bấm Lưu. |
| NV-02 | Form sửa sản phẩm không có trường cổ áo làm đổi cổ áo về cái đầu tiên | Sửa sản phẩm đang dùng cổ áo thứ 2, lưu lại, kiểm tra `id_co_ao` trong DB. |
| NV-03 | Sửa thuộc tính làm `ngay_tao` thành `NULL` | Sửa 1 thuộc tính đã có `ngay_tao`, kiểm tra cột `ngay_tao` trong DB sau khi lưu. |
| NV-04 | Có `co-ao.html` nhưng thiếu controller `/admin/thuoc-tinh/co-ao` | Truy cập `GET /admin/thuoc-tinh/co-ao` xem còn 404 hay đã có. |
| NV-05 | Trang khách lấy phần tử đầu của `Set` làm giá/ảnh không ổn định | Tải lại `/` nhiều lần với sản phẩm có nhiều ảnh & nhiều biến thể khác giá. |
| NV-06 | Giá và tồn kho âm có thể lưu do thiếu validate server | Gửi trực tiếp request `POST` với `giaBan=-1000` và `soLuongTon=-5`. |
| NV-07 | Sửa tên `AT01` rồi khởi động lại app bị ghi đè | Sửa tên `AT01` trong DB test, restart app, kiểm tra lại tên `AT01`. |

### I. Chức năng mở rộng đã có trong codebase (bổ sung kiểm thử)
| Mã | Chức năng | Bước thực hiện |
|---|---|---|
| TC-I01 | Chi tiết SP `/san-pham/{id}`, Giỏ hàng `/gio-hang`, Voucher & Freeship 399k | Chọn biến thể -> thêm giỏ -> tăng/giảm SL, áp voucher, kiểm tra tổng tiền. |
| TC-I02 | Checkout địa chỉ 3 cấp & đặt hàng `/checkout` | Đổi địa chỉ Tỉnh/Quận/Phường qua AJAX -> đặt hàng -> kiểm tra DB `hoa_don`. |
| TC-I03 | Đơn hàng của tôi `/don-hang-cua-toi`, Đánh giá & Trả hàng `/tra-hang/**` | Lọc các tab, tự hủy đơn, xác nhận đã nhận hàng -> đánh giá -> gửi & xử lý trả hàng. |
| TC-I04 | Hóa đơn `/admin/hoa-don` & POS `/admin/ban-hang` | Lọc hóa đơn; tạo hóa đơn POS, thêm SP, đổi SL tự lưu, thanh toán. |
