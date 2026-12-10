package com.luonvuituoi.shop.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Bắt lỗi vượt dung lượng upload toàn cục và trả thông báo thân thiện qua flash "loi".
 */
@ControllerAdvice
public class GlobalUploadExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleMaxUploadSizeExceeded(MaxUploadSizeExceededException ex,
                                              HttpServletRequest request,
                                              RedirectAttributes ra) {
        ra.addFlashAttribute("loi", "Dung lượng ảnh tải lên vượt quá giới hạn cho phép (tối đa 5MB/ảnh và 40MB/lần)!");
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank() && referer.startsWith("http")) {
            try {
                java.net.URI uri = java.net.URI.create(referer);
                String path = uri.getPath();
                if (path != null && path.startsWith("/")) {
                    return "redirect:" + path + (uri.getQuery() != null ? "?" + uri.getQuery() : "");
                }
            } catch (Exception ignored) {
            }
        }
        String reqUri = request.getRequestURI();
        if (reqUri != null && reqUri.startsWith("/admin")) {
            return "redirect:/admin/san-pham";
        }
        return "redirect:/don-hang-cua-toi";
    }
}
