package com.luonvuituoi.shop.controller.client;

import com.luonvuituoi.shop.constant.TrangThaiDonHang;
import com.luonvuituoi.shop.dto.AuthUser;
import com.luonvuituoi.shop.dto.CartDto;
import com.luonvuituoi.shop.dto.CartItemDto;
import com.luonvuituoi.shop.entity.DiaChi;
import com.luonvuituoi.shop.entity.GiamGia;
import com.luonvuituoi.shop.entity.HoaDon;
import com.luonvuituoi.shop.entity.HoaDonChiTiet;
import com.luonvuituoi.shop.entity.KhachHang;
import com.luonvuituoi.shop.entity.SanPhamChiTiet;
import com.luonvuituoi.shop.repository.Dcrepository;
import com.luonvuituoi.shop.repository.GiamGiaRepository;
import com.luonvuituoi.shop.repository.HoaDonChiTietRepository;
import com.luonvuituoi.shop.repository.HoaDonRepository;
import com.luonvuituoi.shop.repository.KhachHangRepository;
import com.luonvuituoi.shop.repository.SanPhamChiTietRepository;
import com.luonvuituoi.shop.service.DiaChiService;
import com.luonvuituoi.shop.service.GioHangService;
import com.luonvuituoi.shop.service.OrderHistoryService;
import com.luonvuituoi.shop.service.impl.AuthServiceImpl;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
@Slf4j
public class CheckoutController {

    private final GioHangService gioHangService;
    private final DiaChiService diaChiService;
    private final OrderHistoryService orderHistoryService;
    private final KhachHangRepository khachHangRepository;
    private final GiamGiaRepository giamGiaRepository;
    private final HoaDonRepository hoaDonRepository;
    private final HoaDonChiTietRepository hoaDonChiTietRepository;
    private final SanPhamChiTietRepository sanPhamChiTietRepository;
    private final Dcrepository dcrepository;

    // 1. Giao diện Thanh toán phong cách Shopee (BẮT BUỘC ĐĂNG NHẬP MỚI ĐƯỢC MUA HÀNG)
    @GetMapping({"/dat-hang", "/checkout"})
    public String trangThanhToan(HttpSession session, Model model, RedirectAttributes ra) {
        // Kiểm tra bắt buộc đăng nhập
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập tài khoản để mua hàng và thanh toán!");
            return "redirect:/login?redirect=/checkout";
        }

        CartDto cart = gioHangService.getGioHang(session);
        if (cart == null || cart.getItems().isEmpty()) {
            ra.addFlashAttribute("thongBaoLoi", "Giỏ hàng của bạn đang trống! Vui lòng chọn sản phẩm trước khi thanh toán.");
            return "redirect:/gio-hang";
        }

        cart.tinhLaiTien();
        model.addAttribute("cart", cart);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("voucherList", giamGiaRepository.findByTrangThaiTrue());
        model.addAttribute("appliedVoucherCode", cart.getMaVoucher());

        // Lấy thông tin thật của khách hàng đã đăng nhập
        String hoTen = currentUser.getHoTen() != null ? currentUser.getHoTen() : "";
        String soDienThoai = currentUser.getSoDienThoai() != null ? currentUser.getSoDienThoai() : "";
        String email = currentUser.getEmail() != null ? currentUser.getEmail() : "";
        String diaChi = "";
        DiaChi currentDiaChi = null;

        KhachHang kh = khachHangRepository.findById(currentUser.getId()).orElse(null);
        if (kh != null) {
            if (kh.getHoTen() != null && !kh.getHoTen().isBlank()) hoTen = kh.getHoTen();
            if (kh.getSoDienThoai() != null && !kh.getSoDienThoai().isBlank()) soDienThoai = kh.getSoDienThoai();
            if (kh.getEmail() != null && !kh.getEmail().isBlank()) email = kh.getEmail();

            // Tìm địa chỉ mặc định trong bảng dia_chi
            currentDiaChi = dcrepository.findFirstByKhachHangIdAndMacDinhTrue(kh.getId())
                    .or(() -> dcrepository.findFirstByKhachHangIdOrderByIdDesc(kh.getId()))
                    .orElse(null);

            if (currentDiaChi != null) {
                diaChi = DiaChiService.formatFullAddress(currentDiaChi);
            }
        }

        model.addAttribute("defaultHoTen", hoTen);
        model.addAttribute("defaultSoDienThoai", soDienThoai);
        model.addAttribute("defaultEmail", email);
        model.addAttribute("defaultDiaChi", diaChi);
        model.addAttribute("diaChiEntity", currentDiaChi);
        model.addAttribute("defaultDuong", currentDiaChi != null && currentDiaChi.getDuong() != null ? currentDiaChi.getDuong() : "");
        model.addAttribute("defaultXaPhuong", currentDiaChi != null && currentDiaChi.getXaPhuong() != null ? currentDiaChi.getXaPhuong() : "");
        model.addAttribute("defaultQuanHuyen", currentDiaChi != null && currentDiaChi.getQuanHuyen() != null ? currentDiaChi.getQuanHuyen() : "");
        model.addAttribute("defaultTinhThanhPho", currentDiaChi != null && currentDiaChi.getTinhThanhPho() != null ? currentDiaChi.getTinhThanhPho() : "");

        return "client/checkout";
    }

    // API Cập nhật nhanh địa chỉ nhận hàng phong cách Shopee qua AJAX
    @PostMapping("/api/tai-khoan/dia-chi/cap-nhat")
    @ResponseBody
    public ResponseEntity<?> capNhatDiaChiNhanHang(
            @RequestParam(value = "diaChiId", required = false) Integer diaChiId,
            @RequestParam("hoTen") String hoTen,
            @RequestParam("soDienThoai") String soDienThoai,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam(value = "duong", required = false) String duong,
            @RequestParam(value = "diaChi", required = false) String diaChi,
            @RequestParam(value = "xaPhuong", required = false) String xaPhuong,
            @RequestParam(value = "quanHuyen", required = false) String quanHuyen,
            @RequestParam(value = "tinhThanhPho", required = false) String tinhThanhPho,
            HttpSession session) {

        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Vui lòng đăng nhập tài khoản để thực hiện!"));
        }

        String hoTenTrim = hoTen != null ? hoTen.trim() : "";
        String sdtClean = soDienThoai != null ? soDienThoai.trim().replaceAll("[\\s.\\-]", "") : "";
        String emailTrim = email != null ? email.trim() : "";
        String duongRaw = (duong != null && !duong.isBlank()) ? duong : diaChi;
        String duongTrim = duongRaw != null ? duongRaw.trim() : "";
        String tinhTrim = tinhThanhPho != null ? tinhThanhPho.trim() : "";
        String quanTrim = quanHuyen != null ? quanHuyen.trim() : "";
        String phuongTrim = xaPhuong != null ? xaPhuong.trim() : "";

        Map<String, String> fieldErrors = new HashMap<>();
        if (hoTenTrim.isEmpty()) {
            fieldErrors.put("hoTen", "Vui lòng nhập họ và tên người nhận!");
        } else if (hoTenTrim.length() > 100) {
            fieldErrors.put("hoTen", "Họ và tên không được vượt quá 100 ký tự!");
        }

        if (sdtClean.isEmpty()) {
            fieldErrors.put("soDienThoai", "Vui lòng nhập số điện thoại!");
        } else if (!sdtClean.matches("^(0|\\+84)[35789]\\d{8}$")) {
            fieldErrors.put("soDienThoai", "Số điện thoại Việt Nam không hợp lệ (10 số, bắt đầu 0 hoặc +84)!");
        }

        if (!emailTrim.isEmpty()) {
            if (emailTrim.length() > 150 || !emailTrim.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                fieldErrors.put("email", "Địa chỉ email không đúng định dạng!");
            }
        }

        if (tinhTrim.isEmpty()) {
            fieldErrors.put("tinhThanhPho", "Vui lòng chọn Tỉnh/Thành phố!");
        }
        if (quanTrim.isEmpty()) {
            fieldErrors.put("quanHuyen", "Vui lòng chọn Quận/Huyện!");
        }
        if (phuongTrim.isEmpty()) {
            fieldErrors.put("xaPhuong", "Vui lòng chọn Phường/Xã!");
        }

        if (duongTrim.isEmpty()) {
            fieldErrors.put("duong", "Vui lòng nhập số nhà, tên đường!");
        } else if (duongTrim.length() > 200) {
            fieldErrors.put("duong", "Địa chỉ chi tiết không được vượt quá 200 ký tự!");
        }

        if (!tinhTrim.isEmpty() && !quanTrim.isEmpty() && !phuongTrim.isEmpty()) {
            fieldErrors.putAll(diaChiService.validateAdministrativeHierarchy(tinhTrim, quanTrim, phuongTrim));
        }

        if (!fieldErrors.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", fieldErrors.values().iterator().next(),
                    "errors", fieldErrors
            ));
        }

        KhachHang kh = khachHangRepository.findById(currentUser.getId()).orElse(null);
        if (kh == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Không tìm thấy khách hàng!"));
        }

        DiaChi dc = null;
        if (diaChiId != null) {
            dc = dcrepository.findById(diaChiId).orElse(null);
            if (dc == null || dc.getKhachHang() == null || !dc.getKhachHang().getId().equals(kh.getId())) {
                return ResponseEntity.status(403).body(Map.of(
                        "success", false,
                        "message", "Bạn không có quyền chỉnh sửa địa chỉ này!"
                ));
            }
        } else {
            dc = dcrepository.findFirstByKhachHangIdAndMacDinhTrue(kh.getId())
                    .or(() -> dcrepository.findFirstByKhachHangIdOrderByIdDesc(kh.getId()))
                    .orElse(null);
        }

        if (dc == null) {
            dc = new DiaChi();
            dc.setKhachHang(kh);
            dc.setMacDinh(true);
        }

        kh.setHoTen(hoTenTrim);
        kh.setSoDienThoai(sdtClean);
        if (!emailTrim.isEmpty()) kh.setEmail(emailTrim);
        khachHangRepository.save(kh);

        // Cập nhật lại session AuthUser
        currentUser.setHoTen(hoTenTrim);
        currentUser.setSoDienThoai(sdtClean);
        if (!emailTrim.isEmpty()) currentUser.setEmail(emailTrim);
        session.setAttribute(AuthServiceImpl.SESSION_USER_KEY, currentUser);

        dc.setDuong(duongTrim);
        dc.setXaPhuong(phuongTrim);
        dc.setQuanHuyen(quanTrim);
        dc.setTinhThanhPho(tinhTrim);
        dc.setMacDinh(true);
        dcrepository.save(dc);

        String formattedAddress = DiaChiService.formatFullAddress(dc);
        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("diaChiId", dc.getId());
        resp.put("hoTen", hoTenTrim);
        resp.put("soDienThoai", sdtClean);
        resp.put("email", emailTrim);
        resp.put("duong", dc.getDuong());
        resp.put("xaPhuong", dc.getXaPhuong());
        resp.put("quanHuyen", dc.getQuanHuyen());
        resp.put("tinhThanhPho", dc.getTinhThanhPho());
        resp.put("diaChi", formattedAddress);
        resp.put("message", "Đã cập nhật địa chỉ nhận hàng thành công!");
        return ResponseEntity.ok(resp);
    }

    // 2. Xử lý Đặt hàng Online (Trừ tồn kho nguyên tử, Chống bán trùng khi đông khách, Lưu hóa đơn & Chi tiết)
    @PostMapping("/dat-hang/xac-nhan")
    @Transactional
    public String xacNhanDatHang(
            @RequestParam("hoTen") String hoTen,
            @RequestParam("soDienThoai") String soDienThoai,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam("diaChi") String diaChi,
            @RequestParam(value = "ghiChu", required = false) String ghiChu,
            @RequestParam(value = "phuongThucThanhToan", defaultValue = "COD") String phuongThucThanhToan,
            @RequestParam(value = "maVoucher", required = false) String maVoucher,
            HttpSession session,
            RedirectAttributes ra) {

        // Bắt buộc đăng nhập
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập tài khoản để đặt hàng!");
            return "redirect:/login?redirect=/checkout";
        }

        synchronized (org.springframework.web.util.WebUtils.getSessionMutex(session)) {
            CartDto cart = gioHangService.getGioHang(session);
            if (cart == null || cart.getItems().isEmpty()) {
                ra.addFlashAttribute("thongBaoLoi", "Giỏ hàng trống! Không thể hoàn tất đặt hàng.");
                return "redirect:/gio-hang";
            }

            if (hoTen == null || hoTen.trim().isEmpty() || soDienThoai == null || soDienThoai.trim().isEmpty() || diaChi == null || diaChi.trim().isEmpty() || diaChi.contains("Chưa thiết lập")) {
                ra.addFlashAttribute("thongBaoLoi", "Bạn chưa có địa chỉ nhận hàng hợp lệ! Vui lòng bấm 'Thay Đổi' để nhập địa chỉ giao hàng.");
                return "redirect:/checkout";
            }

        boolean isBanking = "BANKING".equalsIgnoreCase(phuongThucThanhToan);

        // BƯỚC 1: Kiểm tra tồn kho; với COD thì trừ kho ngay, với Chuyển khoản sẽ trừ khi khách bấm "Tôi đã chuyển khoản"
        for (CartItemDto item : cart.getItems()) {
            if (isBanking) {
                var currentOpt = sanPhamChiTietRepository.findById(item.getSanPhamChiTietId());
                int tonHienTai = currentOpt.map(SanPhamChiTiet::getSoLuongTon).orElse(0);
                if (currentOpt.isEmpty() || !Boolean.TRUE.equals(currentOpt.get().getTrangThai()) || tonHienTai < item.getSoLuong()) {
                    String tenSp = item.getTenSanPham() + " (" + item.getTenMauSac() + " - " + item.getTenKichThuoc() + ")";
                    ra.addFlashAttribute("thongBaoLoi", "Sản phẩm [" + tenSp + "] không đủ số lượng tồn kho (chỉ còn " + tonHienTai + " cái). Vui lòng cập nhật lại giỏ hàng!");
                    return "redirect:/gio-hang";
                }
            } else {
                int updated = sanPhamChiTietRepository.truTonKhoAtomic(item.getSanPhamChiTietId(), item.getSoLuong());
                if (updated <= 0) {
                    // Hết hàng hoặc không đủ số lượng tồn
                    var currentOpt = sanPhamChiTietRepository.findById(item.getSanPhamChiTietId());
                    int tonHienTai = currentOpt.map(SanPhamChiTiet::getSoLuongTon).orElse(0);
                    String tenSp = item.getTenSanPham() + " (" + item.getTenMauSac() + " - " + item.getTenKichThuoc() + ")";
                    ra.addFlashAttribute("thongBaoLoi", "Sản phẩm [" + tenSp + "] không đủ số lượng tồn kho (chỉ còn " + tonHienTai + " cái). Vui lòng cập nhật lại giỏ hàng!");
                    return "redirect:/gio-hang";
                }
                // Tự động chuyển ngừng hoạt động nếu tồn kho về 0
                sanPhamChiTietRepository.capNhatHetHang(item.getSanPhamChiTietId());
            }
        }

        // BƯỚC 2: Khách hàng đã đăng nhập
        KhachHang khachHang = khachHangRepository.findById(currentUser.getId()).orElse(null);
        if (khachHang == null) {
            ra.addFlashAttribute("errorMsg", "Không tìm thấy thông tin tài khoản khách hàng!");
            return "redirect:/login";
        }

        khachHang.setHoTen(hoTen.trim());
        khachHang.setSoDienThoai(soDienThoai.trim());
        if (email != null && !email.isBlank()) khachHang.setEmail(email.trim());
        khachHangRepository.save(khachHang);

        // Lưu / Cập nhật địa chỉ nhận hàng vào sổ địa chỉ nếu chưa có
        final KhachHang khRef = khachHang;
        dcrepository.findFirstByKhachHangId(khRef.getId()).orElseGet(() -> {
            DiaChi newDc = new DiaChi();
            newDc.setKhachHang(khRef);
            newDc.setDuong(diaChi.trim());
            newDc.setMacDinh(true);
            return dcrepository.save(newDc);
        });

        // BƯỚC 3: Tính toán Voucher giảm giá
        BigDecimal tamTinh = cart.getTamTinh();
        BigDecimal phiShip = cart.getPhiVanChuyen();
        BigDecimal tienGiam = BigDecimal.ZERO;
        GiamGia voucher = null;

        String effectiveVoucherCode = (maVoucher != null && !maVoucher.isBlank()) ? maVoucher.trim() : cart.getMaVoucher();
        if (effectiveVoucherCode != null && !effectiveVoucherCode.isBlank()) {
            var ggOpt = giamGiaRepository.findByMaGiamGiaAndTrangThaiTrue(effectiveVoucherCode.trim());
            if (ggOpt.isEmpty()) {
                ra.addFlashAttribute("thongBaoLoi", "Mã giảm giá [" + effectiveVoucherCode.trim() + "] không tồn tại hoặc đã ngừng áp dụng!");
                return "redirect:/checkout";
            }
            GiamGia gg = ggOpt.get();
            LocalDateTime now = LocalDateTime.now();
            if (gg.getNgayBatDau() != null && now.isBefore(gg.getNgayBatDau())) {
                ra.addFlashAttribute("thongBaoLoi", "Mã giảm giá [" + effectiveVoucherCode.trim() + "] chưa đến ngày bắt đầu áp dụng!");
                return "redirect:/checkout";
            }
            if (gg.getNgayKetThuc() != null && now.isAfter(gg.getNgayKetThuc())) {
                ra.addFlashAttribute("thongBaoLoi", "Mã giảm giá [" + effectiveVoucherCode.trim() + "] đã hết hạn sử dụng!");
                return "redirect:/checkout";
            }
            if (gg.getSoLuong() == null || gg.getSoLuong() <= 0) {
                ra.addFlashAttribute("thongBaoLoi", "Mã giảm giá [" + effectiveVoucherCode.trim() + "] đã hết lượt sử dụng!");
                return "redirect:/checkout";
            }
            if (gg.getGiaTriToiThieu() != null && tamTinh.compareTo(gg.getGiaTriToiThieu()) < 0) {
                ra.addFlashAttribute("thongBaoLoi", "Đơn hàng tối thiểu để áp dụng mã [" + effectiveVoucherCode.trim() + "] là " + String.format("%,dđ", gg.getGiaTriToiThieu().longValue()).replace(',', '.') + "!");
                return "redirect:/checkout";
            }

            if (gg.getLoaiGiamGia() != null && gg.getLoaiGiamGia() == 1) {
                tienGiam = tamTinh.multiply(gg.getGiaTriGiam()).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
            } else {
                tienGiam = gg.getGiaTriGiam();
            }
            if (gg.getToiDaGiamGia() != null && gg.getToiDaGiamGia().compareTo(BigDecimal.ZERO) > 0 && tienGiam.compareTo(gg.getToiDaGiamGia()) > 0) {
                tienGiam = gg.getToiDaGiamGia();
            }
            if (tienGiam.compareTo(tamTinh) > 0) {
                tienGiam = tamTinh;
            }
            voucher = gg;
            // Trừ 1 lượt voucher
            gg.setSoLuong(gg.getSoLuong() - 1);
            giamGiaRepository.save(gg);
        }

        BigDecimal tongThanhToan = tamTinh.add(phiShip).subtract(tienGiam).max(BigDecimal.ZERO);

        // BƯỚC 4: Tạo và lưu Hóa đơn
        String maHd = "ONL" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss")) + UUID.randomUUID().toString().substring(0, 3).toUpperCase(Locale.ROOT);
        HoaDon hd = new HoaDon();
        hd.setMaHoaDon(maHd);
        hd.setKhachHang(khachHang);
        hd.setGiamGia(voucher);
        hd.setTienTruocGiam(tamTinh);
        hd.setPhiGiaoHang(phiShip);
        hd.setTongTien(tongThanhToan);
        hd.setPhuongThucThanhToan(isBanking); // true = Chuyển khoản, false = COD
        hd.setDaThanhToan(false);
        hd.setHinhThucMuaHang(false); // false = Mua Online
        String snapshotDiaChi = DiaChiService.normalizeAddressString(diaChi);
        hd.setDiaChiGiaoHang("[Người nhận: " + hoTen.trim() + " - SĐT: " + soDienThoai.trim() + "] " + snapshotDiaChi);
        hd.setGhiChu(ghiChu != null && !ghiChu.isBlank() ? ghiChu.trim() : null);
        hd.setTrangThai(isBanking ? TrangThaiDonHang.CHO_THANH_TOAN : TrangThaiDonHang.CHO_XAC_NHAN);
        hd.setNgayTao(LocalDateTime.now());
        HoaDon savedHd = hoaDonRepository.save(hd);

        // BƯỚC 5: Lưu danh sách Hóa Đơn Chi Tiết
        for (CartItemDto item : cart.getItems()) {
            SanPhamChiTiet spct = sanPhamChiTietRepository.findById(item.getSanPhamChiTietId()).orElse(null);
            if (spct != null) {
                HoaDonChiTiet ct = new HoaDonChiTiet();
                ct.setHoaDon(savedHd);
                ct.setSanPhamChiTiet(spct);
                ct.setMaHoaDonChiTiet(savedHd.getMaHoaDon() + "-" + spct.getId());
                ct.setDonGia(item.getGiaBan());
                ct.setSoLuong(item.getSoLuong());
                hoaDonChiTietRepository.save(ct);
            }
        }

        // BƯỚC 6: Xóa sạch giỏ hàng trong session
        gioHangService.xoaTatCa(session);

        if (isBanking) {
            return "redirect:/dat-hang/cho-chuyen-khoan/" + savedHd.getId();
        }
        ra.addFlashAttribute("thongBaoThanhCong", "Chúc mừng! Đơn hàng " + savedHd.getMaHoaDon() + " đã được đặt thành công!");
        return "redirect:/dat-hang/thanh-cong/" + savedHd.getId();
        }
    }

    // 2.1 Màn hình chờ chuyển khoản (10 phút đếm ngược)
    @GetMapping("/dat-hang/cho-chuyen-khoan/{id}")
    public String choChuyenKhoan(@PathVariable("id") Integer id,
                                 HttpSession session,
                                 Model model,
                                 RedirectAttributes ra) {
        var hdOpt = hoaDonRepository.findById(id);
        if (hdOpt.isEmpty()) {
            ra.addFlashAttribute("thongBaoLoi", "Không tìm thấy đơn hàng!");
            return "redirect:/";
        }
        HoaDon hd = hdOpt.get();
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (hd.getKhachHang() != null && (currentUser == null || !hd.getKhachHang().getId().equals(currentUser.getId()))) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập đúng tài khoản để thanh toán đơn hàng!");
            return "redirect:/login?redirect=/dat-hang/cho-chuyen-khoan/" + id;
        }

        if (TrangThaiDonHang.DA_HUY.equalsIgnoreCase(hd.getTrangThai())) {
            ra.addFlashAttribute("thongBaoLoi", "Đơn hàng [" + hd.getMaHoaDon() + "] đã bị hủy do quá 10 phút chưa xác nhận chuyển khoản!");
            return "redirect:/don-hang-cua-toi?trangThai=da-huy";
        }
        if (!TrangThaiDonHang.CHO_THANH_TOAN.equalsIgnoreCase(hd.getTrangThai())) {
            return "redirect:/dat-hang/thanh-cong/" + id;
        }

        LocalDateTime deadline = (hd.getNgayTao() != null ? hd.getNgayTao() : LocalDateTime.now()).plusMinutes(10);
        long remainingSeconds = java.time.Duration.between(LocalDateTime.now(), deadline).getSeconds();
        if (remainingSeconds <= 0) {
            orderHistoryService.huyDonHetHanChuyenKhoan(id);
            ra.addFlashAttribute("thongBaoLoi", "Đơn hàng [" + hd.getMaHoaDon() + "] đã hết 10 phút chờ chuyển khoản và tự động hủy!");
            return "redirect:/don-hang-cua-toi?trangThai=da-huy";
        }

        model.addAttribute("hoaDon", hd);
        model.addAttribute("chiTietList", hoaDonChiTietRepository.findByHoaDonId(id));
        model.addAttribute("remainingSeconds", remainingSeconds);
        return "client/cho-chuyen-khoan";
    }

    // 2.2 Khách hàng bấm xác nhận đã chuyển khoản -> chuyển sang Đặt hàng thành công
    @PostMapping("/dat-hang/xac-nhan-chuyen-khoan/{id}")
    @Transactional
    public String xacNhanChuyenKhoan(@PathVariable("id") Integer id,
                                     HttpSession session,
                                     RedirectAttributes ra) {
        var hdOpt = hoaDonRepository.findById(id);
        if (hdOpt.isEmpty()) {
            ra.addFlashAttribute("thongBaoLoi", "Không tìm thấy đơn hàng!");
            return "redirect:/";
        }
        HoaDon hd = hdOpt.get();
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (hd.getKhachHang() != null && (currentUser == null || !hd.getKhachHang().getId().equals(currentUser.getId()))) {
            ra.addFlashAttribute("thongBaoLoi", "Bạn không có quyền xác nhận đơn hàng này!");
            return "redirect:/don-hang-cua-toi";
        }

        if (TrangThaiDonHang.DA_HUY.equalsIgnoreCase(hd.getTrangThai())) {
            ra.addFlashAttribute("thongBaoLoi", "Đơn hàng đã bị hủy do quá hạn thanh toán!");
            return "redirect:/don-hang-cua-toi?trangThai=da-huy";
        }
        if (!TrangThaiDonHang.CHO_THANH_TOAN.equalsIgnoreCase(hd.getTrangThai())) {
            return "redirect:/dat-hang/thanh-cong/" + id;
        }

        LocalDateTime deadline = (hd.getNgayTao() != null ? hd.getNgayTao() : LocalDateTime.now()).plusMinutes(10);
        if (LocalDateTime.now().isAfter(deadline)) {
            orderHistoryService.huyDonHetHanChuyenKhoan(id);
            ra.addFlashAttribute("thongBaoLoi", "Đã quá thời gian 10 phút chờ chuyển khoản, đơn hàng đã tự động hủy!");
            return "redirect:/don-hang-cua-toi?trangThai=da-huy";
        }

        // Trừ tồn kho nguyên tử tại thời điểm khách xác nhận đã chuyển khoản
        List<HoaDonChiTiet> chiTietList = hoaDonChiTietRepository.findByHoaDonId(id);
        for (HoaDonChiTiet ct : chiTietList) {
            if (ct.getSanPhamChiTiet() == null) continue;
            int updated = sanPhamChiTietRepository.truTonKhoAtomic(ct.getSanPhamChiTiet().getId(), ct.getSoLuong());
            if (updated <= 0) {
                org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                int tonHienTai = sanPhamChiTietRepository.findById(ct.getSanPhamChiTiet().getId())
                        .map(SanPhamChiTiet::getSoLuongTon).orElse(0);
                String tenSp = ct.getSanPhamChiTiet().getSanPham() != null
                        ? ct.getSanPhamChiTiet().getSanPham().getTenSanPham() : "Sản phẩm";
                ra.addFlashAttribute("thongBaoLoi", "Sản phẩm [" + tenSp + "] hiện không đủ tồn kho (chỉ còn " + tonHienTai + " cái)!");
                return "redirect:/dat-hang/cho-chuyen-khoan/" + id;
            }
            sanPhamChiTietRepository.capNhatHetHang(ct.getSanPhamChiTiet().getId());
        }

        hd.setDaThanhToan(true);
        hd.setTrangThai(TrangThaiDonHang.CHO_XAC_NHAN);
        hoaDonRepository.save(hd);

        ra.addFlashAttribute("thongBaoThanhCong", "Xác nhận chuyển khoản thành công! Đơn hàng " + hd.getMaHoaDon() + " đang chờ shop xác nhận.");
        return "redirect:/dat-hang/thanh-cong/" + id;
    }

    // 2.3 Tự động hủy khi hết 10 phút đếm ngược trên trình duyệt
    @PostMapping("/dat-hang/tu-huy-het-han/{id}")
    @ResponseBody
    public org.springframework.http.ResponseEntity<Map<String, Object>> tuHuyHetHan(@PathVariable("id") Integer id, HttpSession session) {
        var hdOpt = hoaDonRepository.findById(id);
        if (hdOpt.isPresent()) {
            HoaDon hd = hdOpt.get();
            AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
            if (hd.getKhachHang() == null || (currentUser != null && hd.getKhachHang().getId().equals(currentUser.getId()))) {
                orderHistoryService.huyDonHetHanChuyenKhoan(id);
            }
        }
        return org.springframework.http.ResponseEntity.ok(Map.of(
                "ok", true,
                "redirectUrl", "/don-hang-cua-toi?trangThai=da-huy"
        ));
    }

    // 3. Trang thông báo Đặt Hàng Thành Công chi tiết
    @GetMapping("/dat-hang/thanh-cong/{id}")
    public String datHangThanhCong(@PathVariable("id") Integer id, Model model, RedirectAttributes ra) {
        var hdOpt = hoaDonRepository.findById(id);
        if (hdOpt.isEmpty()) {
            ra.addFlashAttribute("thongBaoLoi", "Không tìm thấy hóa đơn đơn hàng!");
            return "redirect:/";
        }

        HoaDon hd = hdOpt.get();
        if (TrangThaiDonHang.CHO_THANH_TOAN.equalsIgnoreCase(hd.getTrangThai())) {
            return "redirect:/dat-hang/cho-chuyen-khoan/" + id;
        }
        List<HoaDonChiTiet> chiTietList = hoaDonChiTietRepository.findByHoaDonId(id);
        model.addAttribute("hoaDon", hd);
        model.addAttribute("chiTietList", chiTietList);
        return "client/thanh-cong";
    }

    // 4. Lịch sử đơn hàng của tôi (lọc theo tab trạng thái + phân trang + đếm từng tab)
    @GetMapping({"/don-hang-cua-toi", "/dhangcuatoi"})
    public String donHangCuaToi(
            @RequestParam(value = "trangThai", defaultValue = "tat-ca") String trangThai,
            @RequestParam(value = "page", defaultValue = "0") int page,
            HttpSession session,
            Model model,
            RedirectAttributes ra) {
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập để xem lịch sử đơn hàng của bạn!");
            return "redirect:/login?redirect=/don-hang-cua-toi";
        }

        var orderPage = orderHistoryService.getCustomerOrderHistory(currentUser.getId(), trangThai, page, 5);
        var tabCounts = orderHistoryService.getStatusCountsForCustomer(currentUser.getId());

        model.addAttribute("orderPage", orderPage);
        model.addAttribute("danhSachDonHang", orderPage.getContent());
        model.addAttribute("activeTab", trangThai != null ? trangThai.trim().toLowerCase(Locale.ROOT) : "tat-ca");
        model.addAttribute("tabCounts", tabCounts);
        model.addAttribute("currentUser", currentUser);
        return "client/dhangcuatoi";
    }

    // 5. Khách hàng tự hủy đơn hàng ở trạng thái "Chờ xác nhận"
    @PostMapping("/don-hang-cua-toi/huy/{id}")
    public String huyDonHangCuaToi(
            @PathVariable("id") Integer id,
            @RequestParam(value = "lyDoChon", required = false) String lyDoChon,
            @RequestParam(value = "lyDoKhac", required = false) String lyDoKhac,
            HttpSession session,
            RedirectAttributes ra) {
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập để thực hiện!");
            return "redirect:/login?redirect=/don-hang-cua-toi";
        }

        String lyDo = "Khác".equalsIgnoreCase(lyDoChon != null ? lyDoChon.trim() : "")
                ? lyDoKhac
                : (lyDoChon != null && !lyDoChon.isBlank() ? lyDoChon : lyDoKhac);

        try {
            HoaDon cancelled = orderHistoryService.cancelCustomerOrder(id, currentUser.getId(), currentUser.getHoTen(), lyDo);
            String msg = "Đã hủy đơn hàng [" + cancelled.getMaHoaDon() + "] thành công! Tồn kho đã được hoàn lại.";
            if (Boolean.TRUE.equals(cancelled.getCanHoanTien())) {
                msg += " Đơn thanh toán chuyển khoản đã được đánh dấu chờ hoàn tiền.";
            }
            ra.addFlashAttribute("thongBaoThanhCong", msg);
            return "redirect:/don-hang-cua-toi?trangThai=da-huy";
        } catch (SecurityException ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
            return "redirect:/don-hang-cua-toi";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
            return "redirect:/don-hang-cua-toi";
        }
    }
}
