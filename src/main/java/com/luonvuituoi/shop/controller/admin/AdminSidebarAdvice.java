package com.luonvuituoi.shop.controller.admin;

import com.luonvuituoi.shop.service.TraHangService;
import com.luonvuituoi.shop.service.YeuCauTraHangService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Tự động cung cấp số lượng yêu cầu trả hàng đang chờ xử lý cho badge sidebar Admin.
 */
@ControllerAdvice(basePackages = "com.luonvuituoi.shop.controller.admin")
@RequiredArgsConstructor
public class AdminSidebarAdvice {

    private final TraHangService traHangService;
    private final YeuCauTraHangService yeuCauTraHangService;

    @ModelAttribute("pendingReturnCount")
    public long pendingReturnCount() {
        try {
            return traHangService.countPendingForAdmin() + yeuCauTraHangService.countPendingRequests();
        } catch (Exception e) {
            return 0L;
        }
    }
}
