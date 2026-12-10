package com.luonvuituoi.shop.controller.client;

import com.luonvuituoi.shop.constant.TrangThaiDonHang;
import com.luonvuituoi.shop.dto.AuthUser;
import com.luonvuituoi.shop.entity.HoaDon;
import com.luonvuituoi.shop.service.YeuCauTraHangService;
import com.luonvuituoi.shop.service.impl.AuthServiceImpl;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/tra-hang")
@RequiredArgsConstructor
public class TraHangClientController {

    private final YeuCauTraHangService yeuCauTraHangService;

    @GetMapping("/yeu-cau/{orderId}")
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
            HoaDon hd = yeuCauTraHangService.getEligibleOrderForCustomer(orderId, currentUser.getId());
            model.addAttribute("hoaDon", hd);
            model.addAttribute("isShipping", TrangThaiDonHang.DANG_GIAO_HANG.equalsIgnoreCase(hd.getTrangThai()));
            return "client/yeu-cau-tra-hang";
        } catch (Exception ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
            return "redirect:/don-hang-cua-toi";
        }
    }

    @PostMapping("/gui")
    public String guiYeuCau(@RequestParam("orderId") Integer orderId,
                            @RequestParam("lyDo") String lyDo,
                            @RequestParam(value = "moTa", required = false) String moTa,
                            @RequestParam(value = "anhFiles", required = false) List<MultipartFile> anhFiles,
                            HttpSession session,
                            RedirectAttributes ra) {
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập để gửi yêu cầu trả hàng!");
            return "redirect:/login?redirect=/don-hang-cua-toi";
        }
        try {
            var yc = yeuCauTraHangService.submitReturnRequest(orderId, currentUser.getId(), lyDo, moTa, anhFiles);
            ra.addFlashAttribute("thongBaoThanhCong",
                    "Đã gửi yêu cầu trả hàng / hoàn tiền [" + yc.getMaYeuCau() + "] thành công! Shop sẽ xử lý sớm nhất.");
            return "redirect:/don-hang-cua-toi?trangThai=tra-hang";
        } catch (SecurityException ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
            return "redirect:/don-hang-cua-toi";
        } catch (Exception ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
            return "redirect:/tra-hang/yeu-cau/" + orderId;
        }
    }
}
