package com.luonvuituoi.shop.controller.admin;

import com.luonvuituoi.shop.constant.TrangThaiTraHang;
import com.luonvuituoi.shop.dto.AuthUser;
import com.luonvuituoi.shop.entity.HoanTien;
import com.luonvuituoi.shop.entity.NhanVien;
import com.luonvuituoi.shop.entity.PhieuTraHang;
import com.luonvuituoi.shop.repository.NhanVienRepository;
import com.luonvuituoi.shop.repository.PhieuNhapHangHoanRepository;
import com.luonvuituoi.shop.service.TraHangService;
import com.luonvuituoi.shop.service.impl.AuthServiceImpl;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/tra-hang")
@RequiredArgsConstructor
public class TraHangAdminController {

    private final TraHangService traHangService;
    private final NhanVienRepository nhanVienRepository;
    private final PhieuNhapHangHoanRepository phieuNhapHangHoanRepository;

    private NhanVien resolveCurrentStaff(HttpSession session) {
        AuthUser authUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (authUser == null || !authUser.isNhanVien()) {
            throw new SecurityException("Phiên đăng nhập nhân viên không hợp lệ!");
        }
        return nhanVienRepository.findById(authUser.getId())
                .orElseThrow(() -> new SecurityException("Không tìm thấy thông tin nhân viên!"));
    }

    @GetMapping
    public String danhSach(@RequestParam(value = "trangThai", required = false) String trangThai,
                           @RequestParam(value = "lyDo", required = false) String lyDo,
                           @RequestParam(value = "keyword", required = false) String keyword,
                           @RequestParam(value = "page", defaultValue = "0") int page,
                           Model model) {
        page = Math.max(0, page);
        Page<PhieuTraHang> ycPage = traHangService.filterForAdmin(trangThai, lyDo, keyword, page, 12);
        model.addAttribute("ycPage", ycPage);
        model.addAttribute("selectedTrangThai", trangThai);
        model.addAttribute("selectedLyDo", lyDo);
        model.addAttribute("keyword", keyword);
        model.addAttribute("allStates", TrangThaiTraHang.ALL_STATES);
        return "admin/tra-hang/index";
    }

    @GetMapping("/{id}")
    public String chiTiet(@PathVariable("id") Integer id, HttpSession session, Model model, RedirectAttributes ra) {
        try {
            PhieuTraHang phieu = traHangService.getDetailForAdmin(id);
            AuthUser authUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
            boolean isAdmin = authUser != null && "ADMIN".equalsIgnoreCase(authUser.getVaiTro());
            List<Integer> productIds = phieu.getDanhSachChiTiet() == null ? List.of() : phieu.getDanhSachChiTiet().stream()
                    .map(ct -> ct.getSanPhamChiTiet().getSanPham().getId())
                    .toList();
            model.addAttribute("phieu", phieu);
            model.addAttribute("isAdmin", isAdmin);
            model.addAttribute("exchangeVariantsMap", traHangService.getExchangeVariantsByProduct(productIds));
            model.addAttribute("phieuNhapList", phieuNhapHangHoanRepository.findByPhieuTraHangIdOrderByNgayNhapDesc(id));
            return "admin/tra-hang/chi-tiet";
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
            return "redirect:/admin/tra-hang";
        }
    }

    @PostMapping("/{id}/tiep-nhan")
    public String tiepNhan(@PathVariable("id") Integer id,
                           @RequestParam(value = "ghiChu", required = false) String ghiChu,
                           HttpSession session,
                           RedirectAttributes ra) {
        try {
            traHangService.tiepNhanYeuCau(id, resolveCurrentStaff(session), ghiChu);
            ra.addFlashAttribute("thongBao", "Đã tiếp nhận phiếu trả hàng sang trạng thái Chờ duyệt.");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/duyet")
    public String duyet(@PathVariable("id") Integer id,
                        @RequestParam(value = "hoanTienKhongTraHang", defaultValue = "false") boolean hoanTienKhongTraHang,
                        @RequestParam(value = "ghiChu", required = false) String ghiChu,
                        HttpSession session,
                        RedirectAttributes ra) {
        try {
            traHangService.duyetYeuCau(id, resolveCurrentStaff(session), hoanTienKhongTraHang, ghiChu);
            ra.addFlashAttribute("thongBao", hoanTienKhongTraHang
                    ? "Đã phê duyệt hoàn tiền không cần trả hàng! Phiếu chuyển sang Chờ hoàn tiền."
                    : "Đã chấp nhận yêu cầu trả hàng!");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/tu-choi")
    public String tuChoi(@PathVariable("id") Integer id,
                         @RequestParam("lyDoTuChoi") String lyDoTuChoi,
                         HttpSession session,
                         RedirectAttributes ra) {
        try {
            traHangService.tuChoiYeuCau(id, resolveCurrentStaff(session), lyDoTuChoi);
            ra.addFlashAttribute("thongBao", "Đã từ chối yêu cầu trả hàng.");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/cho-gui-hang")
    public String choGuiHang(@PathVariable("id") Integer id,
                             @RequestParam(value = "ghiChu", required = false) String ghiChu,
                             HttpSession session,
                             RedirectAttributes ra) {
        try {
            traHangService.capNhatChoGuiHang(id, resolveCurrentStaff(session), ghiChu);
            ra.addFlashAttribute("thongBao", "Đã chuyển phiếu sang trạng thái Chờ gửi hàng.");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/dang-van-chuyen")
    public String dangVanChuyen(@PathVariable("id") Integer id,
                                @RequestParam("donViVanChuyen") String donViVanChuyen,
                                @RequestParam("maVanDon") String maVanDon,
                                @RequestParam(value = "ghiChu", required = false) String ghiChu,
                                HttpSession session,
                                RedirectAttributes ra) {
        try {
            traHangService.capNhatDangVanChuyen(id, resolveCurrentStaff(session), donViVanChuyen, maVanDon, ghiChu);
            ra.addFlashAttribute("thongBao", "Đã cập nhật trạng thái Đang vận chuyển hàng hoàn.");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/da-nhan-hang")
    public String daNhanHang(@PathVariable("id") Integer id,
                             @RequestParam(value = "ghiChu", required = false) String ghiChu,
                             HttpSession session,
                             RedirectAttributes ra) {
        try {
            traHangService.xacNhanDaNhanHang(id, resolveCurrentStaff(session), ghiChu);
            ra.addFlashAttribute("thongBao", "Kho đã xác nhận nhận được hàng hoàn.");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/bat-dau-kiem-tra")
    public String batDauKiemTra(@PathVariable("id") Integer id,
                                @RequestParam(value = "ghiChu", required = false) String ghiChu,
                                HttpSession session,
                                RedirectAttributes ra) {
        try {
            traHangService.batDauKiemTra(id, resolveCurrentStaff(session), ghiChu);
            ra.addFlashAttribute("thongBao", "Đã chuyển sang bước Đang kiểm tra hàng hoàn.");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/hoan-tat-kiem-tra")
    public String hoanTatKiemTra(@PathVariable("id") Integer id,
                                 @RequestParam("chiTietIds") List<Integer> chiTietIds,
                                 @RequestParam(value = "ghiChu", required = false) String ghiChu,
                                 HttpServletRequest request,
                                 HttpSession session,
                                 RedirectAttributes ra) {
        try {
            List<TraHangService.InspectionItemInput> inputs = new ArrayList<>();
            for (Integer ctId : chiTietIds) {
                String tinhTrang = request.getParameter("tinhTrang_" + ctId);
                boolean duDieuKien = "true".equalsIgnoreCase(request.getParameter("duDieuKien_" + ctId));
                boolean nhapKho = "true".equalsIgnoreCase(request.getParameter("nhapKho_" + ctId));
                String note = request.getParameter("ghiChuItem_" + ctId);
                inputs.add(new TraHangService.InspectionItemInput(ctId, tinhTrang, duDieuKien, nhapKho, note));
            }
            PhieuTraHang updated = traHangService.hoanTatKiemTra(id, resolveCurrentStaff(session), inputs, ghiChu);
            ra.addFlashAttribute("thongBao", "Hoàn tất kiểm tra hàng hoàn! Trạng thái mới: " + TrangThaiTraHang.label(updated.getTrangThai()));
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/hoan-tien")
    public String xacNhanHoanTien(@PathVariable("id") Integer id,
                                  @RequestParam(value = "maGiaoDich", required = false) String maGiaoDich,
                                  @RequestParam(value = "ghiChu", required = false) String ghiChu,
                                  @RequestParam(value = "redirectTo", required = false) String redirectTo,
                                  HttpSession session,
                                  RedirectAttributes ra) {
        try {
            traHangService.xacNhanHoanTien(id, resolveCurrentStaff(session), maGiaoDich, ghiChu);
            ra.addFlashAttribute("thongBao", "Đã xác nhận hoàn tiền thành công cho khách hàng!");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        if ("hoan-tien".equals(redirectTo)) {
            return "redirect:/admin/tra-hang/hoan-tien";
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/sua-bien-the-doi")
    public String suaBienTheDoi(@PathVariable("id") Integer id,
                                @RequestParam("chiTietIds") List<Integer> chiTietIds,
                                @RequestParam(value = "ghiChu", required = false) String ghiChu,
                                HttpServletRequest request,
                                HttpSession session,
                                RedirectAttributes ra) {
        try {
            Map<Integer, Integer> map = new LinkedHashMap<>();
            for (Integer ctId : chiTietIds) {
                String raw = request.getParameter("exchangeSpct_" + ctId);
                if (raw != null && !raw.isBlank()) {
                    map.put(ctId, Integer.parseInt(raw.trim()));
                }
            }
            traHangService.capNhatBienTheDoi(id, resolveCurrentStaff(session), map, ghiChu);
            ra.addFlashAttribute("thongBao", "Đã cập nhật size / màu đổi mới cho phiếu trả hàng!");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/tao-don-doi-moi")
    public String taoDonDoiMoi(@PathVariable("id") Integer id,
                               @RequestParam(value = "ghiChu", required = false) String ghiChu,
                               HttpSession session,
                               RedirectAttributes ra) {
        try {
            PhieuTraHang updated = traHangService.taoDonDoiHangMoi(id, resolveCurrentStaff(session), ghiChu);
            ra.addFlashAttribute("thongBao", "Đã tạo đơn hàng đổi mới hoàn toàn ["
                    + updated.getHoaDonDoiMoi().getMaHoaDon() + "] và trừ tồn kho biến thể mới!");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @GetMapping("/hoan-tien")
    public String quanLyHoanTien(@RequestParam(value = "trangThai", required = false) String trangThai,
                                 @RequestParam(value = "keyword", required = false) String keyword,
                                 @RequestParam(value = "page", defaultValue = "0") int page,
                                 Model model) {
        page = Math.max(0, page);
        Page<HoanTien> htPage = traHangService.filterHoanTienForAdmin(trangThai, keyword, page, 12);
        model.addAttribute("htPage", htPage);
        model.addAttribute("selectedTrangThai", trangThai);
        model.addAttribute("keyword", keyword);
        model.addAttribute("tongDaHoan", traHangService.getSoTienDaHoanThanhCong());
        return "admin/tra-hang/hoan-tien";
    }
}
