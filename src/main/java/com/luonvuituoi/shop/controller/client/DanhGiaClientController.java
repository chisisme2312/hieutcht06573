package com.luonvuituoi.shop.controller.client;

import com.luonvuituoi.shop.dto.AuthUser;
import com.luonvuituoi.shop.dto.ProductReviewDto;
import com.luonvuituoi.shop.service.DanhGiaService;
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
@RequiredArgsConstructor
public class DanhGiaClientController {

    private final DanhGiaService danhGiaService;

    /**
     * Khách hàng xác nhận "Đã nhận được hàng" -> chuyển sang Đã hoàn thành và mở trang đánh giá.
     */
    @PostMapping("/don-hang-cua-toi/da-nhan-hang/{id}")
    public String xacNhanDaNhanHang(@PathVariable("id") Integer orderId,
                                    HttpSession session,
                                    RedirectAttributes ra) {
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập để xác nhận nhận hàng!");
            return "redirect:/login?redirect=/don-hang-cua-toi";
        }
        try {
            danhGiaService.confirmReceivedOrder(orderId, currentUser.getId());
            ra.addFlashAttribute("thongBaoThanhCong", "Cảm ơn bạn! Đơn hàng đã hoàn thành. Hãy đánh giá sản phẩm bạn vừa nhận nhé.");
            return "redirect:/danh-gia/don/" + orderId;
        } catch (SecurityException ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
            return "redirect:/don-hang-cua-toi";
        } catch (Exception ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
            return "redirect:/don-hang-cua-toi";
        }
    }

    /**
     * Màn hình liệt kê từng sản phẩm trong đơn đã hoàn thành để khách đánh giá riêng từng dòng.
     */
    @GetMapping("/danh-gia/don/{id}")
    public String trangDanhGiaDon(@PathVariable("id") Integer orderId,
                                  HttpSession session,
                                  Model model,
                                  RedirectAttributes ra) {
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập để đánh giá sản phẩm!");
            return "redirect:/login?redirect=/danh-gia/don/" + orderId;
        }
        try {
            List<ProductReviewDto.OrderItemReviewView> items = danhGiaService.getOrderItemsForReview(orderId, currentUser.getId());
            boolean allReviewed = !items.isEmpty() && items.stream().allMatch(ProductReviewDto.OrderItemReviewView::isDaDanhGia);
            model.addAttribute("orderId", orderId);
            model.addAttribute("items", items);
            model.addAttribute("allReviewed", allReviewed);
            return "client/danh-gia-don";
        } catch (Exception ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
            return "redirect:/don-hang-cua-toi";
        }
    }

    /**
     * Gửi đánh giá cho 1 dòng sản phẩm trong đơn (1-5 sao, tối đa 1000 ký tự, tối đa 3 ảnh).
     */
    @PostMapping("/danh-gia/luu")
    public String luuDanhGia(@RequestParam("orderId") Integer orderId,
                             @RequestParam("hoaDonChiTietId") Integer hoaDonChiTietId,
                             @RequestParam("soSao") Integer soSao,
                             @RequestParam(value = "noiDung", required = false) String noiDung,
                             @RequestParam(value = "anhFiles", required = false) List<MultipartFile> anhFiles,
                             HttpSession session,
                             RedirectAttributes ra) {
        AuthUser currentUser = (AuthUser) session.getAttribute(AuthServiceImpl.SESSION_USER_KEY);
        if (currentUser == null) {
            ra.addFlashAttribute("errorMsg", "Vui lòng đăng nhập để gửi đánh giá!");
            return "redirect:/login?redirect=/danh-gia/don/" + orderId;
        }
        try {
            danhGiaService.submitItemReview(hoaDonChiTietId, currentUser.getId(), soSao, noiDung, anhFiles);
            ra.addFlashAttribute("thongBaoThanhCong", "Đã gửi đánh giá sản phẩm thành công!");
        } catch (Exception ex) {
            ra.addFlashAttribute("thongBaoLoi", ex.getMessage());
        }
        return "redirect:/danh-gia/don/" + orderId;
    }
}
