package com.luonvuituoi.shop.controller.admin;

import com.luonvuituoi.shop.entity.HoaDon;
import com.luonvuituoi.shop.repository.HoaDonRepository;
import com.luonvuituoi.shop.service.BanHangService;
import com.luonvuituoi.shop.service.DiaChiService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/admin/hoa-don")
@RequiredArgsConstructor
public class HoaDonAdminController {
    private final HoaDonRepository hoaDonRepository;
    private final BanHangService banHangService;

    @Value("${shop.name:LUÔN VUI TƯƠI SHOP}")
    private String shopName;

    @Value("${shop.address:Số 123 Xuân Thủy, Cầu Giấy, Hà Nội}")
    private String shopAddress;

    @Value("${shop.phone:0989.792.893}")
    private String shopPhone;

    @Value("${shop.slogan:Thời trang nam chuẩn form & phong cách tối giản}")
    private String shopSlogan;

    @GetMapping
    public String danhSach(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "hinhThuc", required = false) String hinhThuc,
            @RequestParam(value = "phuongThuc", required = false) String phuongThuc,
            @RequestParam(value = "trangThai", required = false) String trangThai,
            @RequestParam(value = "tuNgay", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(value = "denNgay", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
            Model model) {

        String kw = keyword != null ? keyword.trim().toLowerCase(Locale.ROOT) : "";
        LocalDate start = (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) ? denNgay : tuNgay;
        LocalDate end = (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) ? tuNgay : denNgay;

        List<HoaDon> filtered = hoaDonRepository.findAll().stream()
                .filter(hd -> {
                    if (!kw.isEmpty()) {
                        String ma = hd.getMaHoaDon() != null ? hd.getMaHoaDon().toLowerCase(Locale.ROOT) : "";
                        String tenKh = hd.getKhachHang() != null && hd.getKhachHang().getHoTen() != null
                                ? hd.getKhachHang().getHoTen().toLowerCase(Locale.ROOT) : "";
                        String sdtKh = hd.getKhachHang() != null && hd.getKhachHang().getSoDienThoai() != null
                                ? hd.getKhachHang().getSoDienThoai().toLowerCase(Locale.ROOT) : "";
                        if (!ma.contains(kw) && !tenKh.contains(kw) && !sdtKh.contains(kw)) {
                            return false;
                        }
                    }
                    if ("ONLINE".equalsIgnoreCase(hinhThuc) && Boolean.TRUE.equals(hd.getHinhThucMuaHang())) {
                        return false;
                    }
                    if ("POS".equalsIgnoreCase(hinhThuc) && !Boolean.TRUE.equals(hd.getHinhThucMuaHang())) {
                        return false;
                    }
                    if ("CHUYEN_KHOAN".equalsIgnoreCase(phuongThuc) && !Boolean.TRUE.equals(hd.getPhuongThucThanhToan())) {
                        return false;
                    }
                    if ("TIEN_MAT".equalsIgnoreCase(phuongThuc) && Boolean.TRUE.equals(hd.getPhuongThucThanhToan())) {
                        return false;
                    }
                    if (trangThai != null && !trangThai.isBlank() && !trangThai.equalsIgnoreCase(hd.getTrangThai())) {
                        return false;
                    }
                    if (start != null && (hd.getNgayTao() == null || hd.getNgayTao().toLocalDate().isBefore(start))) {
                        return false;
                    }
                    if (end != null && (hd.getNgayTao() == null || hd.getNgayTao().toLocalDate().isAfter(end))) {
                        return false;
                    }
                    return true;
                })
                .sorted((a, b) -> {
                    if (a.getNgayTao() == null) return 1;
                    if (b.getNgayTao() == null) return -1;
                    return b.getNgayTao().compareTo(a.getNgayTao());
                })
                .toList();

        model.addAttribute("hoaDonList", filtered);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedHinhThuc", hinhThuc);
        model.addAttribute("selectedPhuongThuc", phuongThuc);
        model.addAttribute("selectedTrangThai", trangThai);
        model.addAttribute("tuNgay", start);
        model.addAttribute("denNgay", end);
        return "admin/hoa-don/index";
    }

    @GetMapping("/{id}")
    public String chiTiet(@PathVariable Integer id, Model model) {
        HoaDon hd = hoaDonRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn."));
        populateReceiptModel(hd, model);
        return "admin/hoa-don/chi-tiet";
    }

    /**
     * Trang in biên lai siêu thị khổ 80mm (không chứa layout admin, tự gọi window.print).
     */
    @GetMapping("/{id}/in")
    public String inHoaDon(@PathVariable Integer id, Model model) {
        HoaDon hd = hoaDonRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn."));
        populateReceiptModel(hd, model);
        return "admin/hoa-don/in";
    }

    private void populateReceiptModel(HoaDon hd, Model model) {
        model.addAttribute("hoaDon", hd);
        model.addAttribute("chiTietHoaDon", banHangService.layChiTiet(hd.getId()));
        model.addAttribute("normalizedAddress", DiaChiService.normalizeAddressString(hd.getDiaChiGiaoHang()));
        model.addAttribute("shopName", shopName);
        model.addAttribute("shopAddress", shopAddress);
        model.addAttribute("shopPhone", shopPhone);
        model.addAttribute("shopSlogan", shopSlogan);
    }
}
