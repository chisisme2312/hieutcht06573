package com.luonvuituoi.shop.controller.client;

import com.luonvuituoi.shop.service.SanPhamService;
import com.luonvuituoi.shop.service.ThuocTinhService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
@Slf4j
public class HomeController {

    private final SanPhamService sanPhamService;
    private final ThuocTinhService thuocTinhService;

    @GetMapping("/")
    public String trangChu(Model model) {
        long t0 = System.currentTimeMillis();

        // Danh sách sản phẩm DTO đã chuẩn hóa cho trang chủ (không tích Descartes, không N+1)
        var dsSp = sanPhamService.getHomeProductCards();
        long t1 = System.currentTimeMillis();
        log.info("==> [PERF] getHomeProductCards: {} ms (count: {})", (t1 - t0), dsSp != null ? dsSp.size() : 0);
        model.addAttribute("danhSachSanPham", dsSp);

        return "client/index";
    }
}
