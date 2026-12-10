package com.luonvuituoi.shop.controller.admin;

import com.luonvuituoi.shop.entity.HoaDon;
import com.luonvuituoi.shop.repository.GiamGiaRepository;
import com.luonvuituoi.shop.repository.HoaDonRepository;
import com.luonvuituoi.shop.repository.KhachHangRepository;
import com.luonvuituoi.shop.repository.NhanVienRepository;
import com.luonvuituoi.shop.repository.SanPhamChiTietRepository;
import com.luonvuituoi.shop.repository.HoaDonChiTietRepository;
import com.luonvuituoi.shop.entity.HoaDonChiTiet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class DonHangAdminController {

    private final HoaDonRepository hoaDonRepository;
    private final KhachHangRepository khachHangRepository;
    private final GiamGiaRepository giamGiaRepository;
    private final NhanVienRepository nhanVienRepository;
    private final HoaDonChiTietRepository hoaDonChiTietRepository;
    private final SanPhamChiTietRepository sanPhamChiTietRepository;

    @GetMapping({"/admin/qldhdh", "/admin/don-hang"})
    public String qldh(
            @RequestParam(value = "trangThai", required = false) String trangThai,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "phuongThuc", required = false) String phuongThuc,
            @RequestParam(value = "tuNgay", required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate tuNgay,
            @RequestParam(value = "denNgay", required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate denNgay,
            Model model) {
        List<HoaDon> allOrders = hoaDonRepository.findAll().stream()
                .sorted((a, b) -> {
                    if (a.getNgayTao() == null) return 1;
                    if (b.getNgayTao() == null) return -1;
                    return b.getNgayTao().compareTo(a.getNgayTao());
                }).toList();

        // Đếm số lượng theo trạng thái
        long tongTatCa = allOrders.size();
        long soChoXacNhan = allOrders.stream().filter(h -> "Chờ xác nhận".equalsIgnoreCase(h.getTrangThai())).count();
        long soDaXacNhan = allOrders.stream().filter(h -> "Đã xác nhận".equalsIgnoreCase(h.getTrangThai())).count();
        long soDangGiao = allOrders.stream().filter(h -> "Đang giao hàng".equalsIgnoreCase(h.getTrangThai())).count();
        long soHoanThanh = allOrders.stream().filter(h -> "Đã hoàn thành".equalsIgnoreCase(h.getTrangThai())).count();
        long soDaHuy = allOrders.stream().filter(h -> "Đã hủy".equalsIgnoreCase(h.getTrangThai())).count();
        long soYeuCauTraHang = allOrders.stream().filter(h -> com.luonvuituoi.shop.constant.TrangThaiDonHang.YEU_CAU_TRA_HANG.equalsIgnoreCase(h.getTrangThai())).count();
        long soDaHoanTien = allOrders.stream().filter(h -> com.luonvuituoi.shop.constant.TrangThaiDonHang.DA_HOAN_TIEN.equalsIgnoreCase(h.getTrangThai())).count();

        String kw = keyword != null ? keyword.trim().toLowerCase(java.util.Locale.ROOT) : "";
        java.time.LocalDate start = (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) ? denNgay : tuNgay;
        java.time.LocalDate end = (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) ? tuNgay : denNgay;

        // Lọc danh sách theo tab trạng thái + từ khóa + phương thức + khoảng ngày
        List<HoaDon> filteredOrders = allOrders.stream()
                .filter(h -> trangThai == null || trangThai.isBlank() || trangThai.equalsIgnoreCase(h.getTrangThai()))
                .filter(h -> {
                    if (kw.isEmpty()) return true;
                    String ma = h.getMaHoaDon() != null ? h.getMaHoaDon().toLowerCase(java.util.Locale.ROOT) : "";
                    String ten = h.getKhachHang() != null && h.getKhachHang().getHoTen() != null
                            ? h.getKhachHang().getHoTen().toLowerCase(java.util.Locale.ROOT) : "";
                    String sdt = h.getKhachHang() != null && h.getKhachHang().getSoDienThoai() != null
                            ? h.getKhachHang().getSoDienThoai().toLowerCase(java.util.Locale.ROOT) : "";
                    return ma.contains(kw) || ten.contains(kw) || sdt.contains(kw);
                })
                .filter(h -> {
                    if ("CHUYEN_KHOAN".equalsIgnoreCase(phuongThuc)) return Boolean.TRUE.equals(h.getPhuongThucThanhToan());
                    if ("TIEN_MAT".equalsIgnoreCase(phuongThuc)) return !Boolean.TRUE.equals(h.getPhuongThucThanhToan());
                    return true;
                })
                .filter(h -> start == null || (h.getNgayTao() != null && !h.getNgayTao().toLocalDate().isBefore(start)))
                .filter(h -> end == null || (h.getNgayTao() != null && !h.getNgayTao().toLocalDate().isAfter(end)))
                .toList();

        model.addAttribute("hoaDon", filteredOrders);
        model.addAttribute("trangThaiHienTai", trangThai);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedPhuongThuc", phuongThuc);
        model.addAttribute("tuNgay", start);
        model.addAttribute("denNgay", end);
        model.addAttribute("tongTatCa", tongTatCa);
        model.addAttribute("soChoXacNhan", soChoXacNhan);
        model.addAttribute("soDaXacNhan", soDaXacNhan);
        model.addAttribute("soDangGiao", soDangGiao);
        model.addAttribute("soHoanThanh", soHoanThanh);
        model.addAttribute("soDaHuy", soDaHuy);
        model.addAttribute("soYeuCauTraHang", soYeuCauTraHang);
        model.addAttribute("soDaHoanTien", soDaHoanTien);

        return "admin/qldh";
    }

    @PostMapping("/admin/don-hang/cap-nhat-trang-thai")
    @Transactional
    public String capNhatTrangThai(@RequestParam("id") Integer id, @RequestParam("trangThaiMoi") String trangThaiMoi, RedirectAttributes ra) {
        var hdOpt = hoaDonRepository.findById(id);
        if (hdOpt.isPresent()) {
            HoaDon hd = hdOpt.get();
            String trangThaiCu = hd.getTrangThai();

            if ("Đã hủy".equalsIgnoreCase(trangThaiCu)
                    || com.luonvuituoi.shop.constant.TrangThaiDonHang.YEU_CAU_TRA_HANG.equalsIgnoreCase(trangThaiCu)
                    || com.luonvuituoi.shop.constant.TrangThaiDonHang.DA_HOAN_TIEN.equalsIgnoreCase(trangThaiCu)) {
                ra.addFlashAttribute("error", "Đơn hàng [" + hd.getMaHoaDon() + "] đang ở trạng thái [" + trangThaiCu + "], không thể thao tác trực tiếp tại đây!");
                return "redirect:/admin/qldhdh";
            }

            if (com.luonvuituoi.shop.constant.TrangThaiDonHang.DA_HOAN_THANH.equalsIgnoreCase(trangThaiMoi)
                    && hd.getNgayHoanThanh() == null) {
                hd.setNgayHoanThanh(java.time.LocalDateTime.now());
            }

            // Nếu chuyển sang Đã hủy: Hoàn lại số lượng tồn kho tự động
            if ("Đã hủy".equalsIgnoreCase(trangThaiMoi)) {
                List<HoaDonChiTiet> items = hoaDonChiTietRepository.findByHoaDonId(hd.getId());
                for (HoaDonChiTiet item : items) {
                    if (item.getSanPhamChiTiet() != null) {
                        sanPhamChiTietRepository.hoanTonKhoAtomic(item.getSanPhamChiTiet().getId(), item.getSoLuong());
                        sanPhamChiTietRepository.capNhatConHang(item.getSanPhamChiTiet().getId());
                    }
                }
                if (hd.getLyDoHuy() == null || hd.getLyDoHuy().isBlank()) {
                    hd.setLyDoHuy("Quản trị viên hủy đơn");
                }
                hd.setNgayHuy(java.time.LocalDateTime.now());
                hd.setNguoiHuy("ADMIN");
                hd.setCanHoanTien(Boolean.TRUE.equals(hd.getPhuongThucThanhToan()));
            }

            hd.setTrangThai(trangThaiMoi);
            hoaDonRepository.save(hd);
            ra.addFlashAttribute("success", "Cập nhật trạng thái đơn hàng [" + hd.getMaHoaDon() + "] thành [" + trangThaiMoi + "] thành công!");
        }
        return "redirect:/admin/qldhdh";
    }

    @PostMapping("/admin/don-hang/huy/{id}")
    @Transactional
    public String huy(@PathVariable Integer id, RedirectAttributes ra) {
        var hdOpt = hoaDonRepository.findById(id);
        if (hdOpt.isPresent()) {
            HoaDon hd = hdOpt.get();
            if (!"Đã hủy".equalsIgnoreCase(hd.getTrangThai())) {
                List<HoaDonChiTiet> items = hoaDonChiTietRepository.findByHoaDonId(hd.getId());
                for (HoaDonChiTiet item : items) {
                    if (item.getSanPhamChiTiet() != null) {
                        sanPhamChiTietRepository.hoanTonKhoAtomic(item.getSanPhamChiTiet().getId(), item.getSoLuong());
                        sanPhamChiTietRepository.capNhatConHang(item.getSanPhamChiTiet().getId());
                    }
                }
                hd.setTrangThai("Đã hủy");
                hoaDonRepository.save(hd);
                ra.addFlashAttribute("success", "Đã hủy đơn hàng [" + hd.getMaHoaDon() + "] và tự động hoàn trả số lượng vào kho!");
            }
        }
        return "redirect:/admin/qldhdh";
    }

    @GetMapping("/admin/don-hang/chi-tiet/{id}")
    public String chiTiet(@PathVariable("id") Integer id) {
        // Chuyển hướng sang xem chi tiết hóa đơn chuẩn
        return "redirect:/admin/hoa-don/" + id;
    }
}
