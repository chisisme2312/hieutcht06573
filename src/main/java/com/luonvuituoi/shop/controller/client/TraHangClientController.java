package com.luonvuituoi.shop.controller.client;

import com.luonvuituoi.shop.constant.TrangThaiTraHang;
import com.luonvuituoi.shop.dto.AuthUser;
import com.luonvuituoi.shop.entity.HoaDon;
import com.luonvuituoi.shop.entity.PhieuTraHang;
import com.luonvuituoi.shop.service.TraHangService;
import com.luonvuituoi.shop.service.impl.AuthServiceImpl;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/tra-hang")
@RequiredArgsConstructor
public class TraHangClientController {

    private final TraHangService traHangService;

    @GetMapping({"/yeu-cau/{orderId}", "/tao/{orderId}"})
    public String formYeuCau(@PathVariable("orderId") Integer orderId,
                             HttpSession session,
                             Model model,
                             RedirectAttributes ra) {
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập để gửi yêu cầu trả hàng!");
            return "redirect:/login?redirect=/don-hang-cua-toi";
        }
        try {
            HoaDon hd = traHangService.getEligibleOrderForCustomer(orderId, currentUser.getId());
            List<TraHangService.ReturnableItemView> returnableItems = traHangService.getReturnableItems(orderId);
            List<Integer> productIds = returnableItems.stream()
                    .map(r -> r.hoaDonChiTiet().getSanPhamChiTiet().getSanPham().getId())
                    .toList();
            model.addAttribute("hoaDon", hd);
            model.addAttribute("returnableItems", returnableItems);
            model.addAttribute("exchangeVariantsMap", traHangService.getExchangeVariantsByProduct(productIds));
            return "client/tra-hang/tao-yeu-cau";
        } catch (Exception ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
            return "redirect:/don-hang-cua-toi";
        }
    }

    @PostMapping("/gui")
    public String guiYeuCau(@RequestParam("orderId") Integer orderId,
                            @RequestParam(value = "loaiYeuCau", defaultValue = "TRA_HANG_HOAN_TIEN") String loaiYeuCau,
                            @RequestParam("lyDoChinh") String lyDoChinh,
                            @RequestParam(value = "moTa", required = false) String moTa,
                            @RequestParam(value = "phuongThucHoanTien", defaultValue = "CHUYEN_KHOAN") String phuongThucHoanTien,
                            @RequestParam(value = "thongTinNhanTien", required = false) String thongTinNhanTien,
                            @RequestParam(value = "selectedItemIds", required = false) List<Integer> selectedItemIds,
                            @RequestParam(value = "mediaFiles", required = false) List<MultipartFile> mediaFiles,
                            HttpServletRequest request,
                            HttpSession session,
                            RedirectAttributes ra) {
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập để gửi yêu cầu trả hàng!");
            return "redirect:/login?redirect=/don-hang-cua-toi";
        }

        try {
            Map<Integer, Integer> itemQuantities = new LinkedHashMap<>();
            Map<Integer, Integer> exchangeVariantIds = new LinkedHashMap<>();
            if (selectedItemIds != null) {
                for (Integer hdctId : selectedItemIds) {
                    if (hdctId == null) continue;
                    String qtyRaw = request.getParameter("qty_" + hdctId);
                    int qty = 1;
                    try {
                        qty = qtyRaw != null ? Integer.parseInt(qtyRaw.trim()) : 1;
                    } catch (NumberFormatException ignored) {
                        qty = 0;
                    }
                    if (qty > 0) {
                        itemQuantities.put(hdctId, qty);
                        String exRaw = request.getParameter("exchangeSpct_" + hdctId);
                        if (exRaw != null && !exRaw.isBlank()) {
                            try {
                                exchangeVariantIds.put(hdctId, Integer.parseInt(exRaw.trim()));
                            } catch (NumberFormatException ignored) {}
                        }
                    }
                }
            }

            PhieuTraHang phieu = traHangService.createReturnRequest(
                    orderId,
                    currentUser.getId(),
                    itemQuantities,
                    exchangeVariantIds,
                    loaiYeuCau,
                    lyDoChinh,
                    moTa,
                    phuongThucHoanTien,
                    thongTinNhanTien,
                    mediaFiles
            );

            ra.addFlashAttribute("thongBaoThanhCong",
                    "Đã tạo phiếu trả hàng [" + phieu.getMaPhieu() + "] thành công! Vui lòng theo dõi tiến trình xử lý.");
            return "redirect:/tra-hang/chi-tiet/" + phieu.getId();
        } catch (SecurityException ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
            return "redirect:/don-hang-cua-toi";
        } catch (Exception ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
            return "redirect:/tra-hang/tao/" + orderId;
        }
    }

    @GetMapping("/cua-toi")
    public String danhSachCuaToi(@RequestParam(value = "trangThai", required = false) String trangThai,
                                 @RequestParam(value = "page", defaultValue = "0") int page,
                                 HttpSession session,
                                 Model model,
                                 RedirectAttributes ra) {
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập để theo dõi yêu cầu trả hàng!");
            return "redirect:/login?redirect=/tra-hang/cua-toi";
        }
        Page<PhieuTraHang> phieuPage = traHangService.getCustomerReturnRequests(currentUser.getId(), trangThai, page, 10);
        model.addAttribute("phieuPage", phieuPage);
        model.addAttribute("selectedTrangThai", trangThai);
        model.addAttribute("allStates", TrangThaiTraHang.ALL_STATES);
        return "client/tra-hang/danh-sach";
    }

    @GetMapping("/chi-tiet/{id}")
    public String chiTietCuaToi(@PathVariable("id") Integer id,
                                HttpSession session,
                                Model model,
                                RedirectAttributes ra) {
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập để xem chi tiết trả hàng!");
            return "redirect:/login?redirect=/tra-hang/chi-tiet/" + id;
        }
        try {
            PhieuTraHang phieu = traHangService.getDetailForCustomer(id, currentUser.getId());
            model.addAttribute("phieu", phieu);
            return "client/tra-hang/chi-tiet";
        } catch (Exception ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
            return "redirect:/tra-hang/cua-toi";
        }
    }

    @PostMapping("/chi-tiet/{id}/gui-hang")
    public String khachGuiHang(@PathVariable("id") Integer id,
                               @RequestParam("donViVanChuyen") String donViVanChuyen,
                               @RequestParam("maVanDon") String maVanDon,
                               @RequestParam(value = "ghiChu", required = false) String ghiChu,
                               HttpSession session,
                               RedirectAttributes ra) {
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            return "redirect:/login?redirect=/tra-hang/chi-tiet/" + id;
        }
        try {
            traHangService.khachGuiHang(id, currentUser.getId(), donViVanChuyen, maVanDon, ghiChu);
            ra.addFlashAttribute("thongBaoThanhCong", "Đã cập nhật thông tin gửi hàng hoàn thành công!");
        } catch (Exception ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
        }
        return "redirect:/tra-hang/chi-tiet/" + id;
    }
}
