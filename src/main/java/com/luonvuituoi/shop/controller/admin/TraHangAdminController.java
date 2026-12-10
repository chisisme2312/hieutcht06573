package com.luonvuituoi.shop.controller.admin;

import com.luonvuituoi.shop.entity.HoaDonChiTiet;
import com.luonvuituoi.shop.entity.YeuCauTraHang;
import com.luonvuituoi.shop.repository.HoaDonChiTietRepository;
import com.luonvuituoi.shop.repository.YeuCauTraHangAnhRepository;
import com.luonvuituoi.shop.service.YeuCauTraHangService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/admin/tra-hang")
@RequiredArgsConstructor
public class TraHangAdminController {

    private final YeuCauTraHangService yeuCauTraHangService;
    private final YeuCauTraHangAnhRepository yeuCauTraHangAnhRepository;
    private final HoaDonChiTietRepository hoaDonChiTietRepository;

    @GetMapping
    public String danhSach(@RequestParam(value = "trangThai", required = false) String trangThai,
                           @RequestParam(value = "lyDo", required = false) String lyDo,
                           @RequestParam(value = "keyword", required = false) String keyword,
                           @RequestParam(value = "page", defaultValue = "0") int page,
                           Model model) {
        page = Math.max(0, page);
        Page<YeuCauTraHang> ycPage = yeuCauTraHangService.filterForAdmin(trangThai, lyDo, keyword, page, 12);
        model.addAttribute("ycPage", ycPage);
        model.addAttribute("selectedTrangThai", trangThai);
        model.addAttribute("selectedLyDo", lyDo);
        model.addAttribute("keyword", keyword);
        return "admin/tra-hang/index";
    }

    @GetMapping("/{id}")
    public String chiTiet(@PathVariable("id") Integer id, Model model, RedirectAttributes ra) {
        try {
            YeuCauTraHang yc = yeuCauTraHangService.getDetailForAdmin(id);
            List<HoaDonChiTiet> items = hoaDonChiTietRepository.findByHoaDonIdInWithDetails(List.of(yc.getHoaDon().getId()));
            model.addAttribute("yc", yc);
            model.addAttribute("anhList", yeuCauTraHangAnhRepository.findByYeuCauIdOrderByIdAsc(id));
            model.addAttribute("orderItems", items);
            return "admin/tra-hang/chi-tiet";
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
            return "redirect:/admin/tra-hang";
        }
    }

    @PostMapping("/{id}/tu-choi")
    public String tuChoi(@PathVariable("id") Integer id,
                         @RequestParam("ghiChuAdmin") String ghiChuAdmin,
                         RedirectAttributes ra) {
        try {
            yeuCauTraHangService.rejectRequest(id, ghiChuAdmin);
            ra.addFlashAttribute("thongBao", "Đã từ chối yêu cầu trả hàng và khôi phục trạng thái đơn hàng!");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/chap-nhan-tra-hang")
    public String chapNhanTraHang(@PathVariable("id") Integer id,
                                  @RequestParam(value = "ghiChuAdmin", required = false) String ghiChuAdmin,
                                  RedirectAttributes ra) {
        try {
            yeuCauTraHangService.acceptReturnAndRefund(id, ghiChuAdmin);
            ra.addFlashAttribute("thongBao", "Đã chấp nhận yêu cầu — chờ khách gửi hàng hoàn về!");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/da-nhan-hang")
    public String daNhanLaiHang(@PathVariable("id") Integer id,
                                @RequestParam(value = "nhapLaiKho", defaultValue = "false") boolean nhapLaiKho,
                                @RequestParam(value = "ghiChuAdmin", required = false) String ghiChuAdmin,
                                RedirectAttributes ra) {
        try {
            yeuCauTraHangService.confirmGoodsReceived(id, nhapLaiKho, ghiChuAdmin);
            ra.addFlashAttribute("thongBao", nhapLaiKho
                    ? "Đã xác nhận nhận lại hàng và cộng tồn kho thành công!"
                    : "Đã xác nhận nhận lại hàng!");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/hoan-tien")
    public String hoanTien(@PathVariable("id") Integer id,
                           @RequestParam(value = "soTienHoan", required = false) BigDecimal soTienHoan,
                           @RequestParam(value = "ghiChuAdmin", required = false) String ghiChuAdmin,
                           @RequestParam(value = "withoutReturn", defaultValue = "false") boolean withoutReturn,
                           RedirectAttributes ra) {
        try {
            yeuCauTraHangService.completeRefund(id, soTienHoan, ghiChuAdmin, withoutReturn);
            ra.addFlashAttribute("thongBao", "Đã ghi nhận hoàn tiền thành công!");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }

    @PostMapping("/{id}/gui-lai-hang")
    public String guiLaiHangMoi(@PathVariable("id") Integer id,
                                @RequestParam(value = "ghiChuAdmin", required = false) String ghiChuAdmin,
                                RedirectAttributes ra) {
        try {
            yeuCauTraHangService.resendNewGoods(id, ghiChuAdmin);
            ra.addFlashAttribute("thongBao", "Đã xác nhận gửi lại hàng mới, đơn hàng chuyển sang Đang giao hàng!");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/tra-hang/" + id;
    }
}
