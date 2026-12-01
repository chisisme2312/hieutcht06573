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

        // Danh sách sản phẩm đầy đủ cho trang chủ
        var dsSp = sanPhamService.getActiveWithDetails();
        long t1 = System.currentTimeMillis();
        log.info("==> [PERF] getActiveWithDetails: {} ms (count: {})", (t1 - t0), dsSp != null ? dsSp.size() : 0);
        model.addAttribute("danhSachSanPham", dsSp);

        // 1. Sản phẩm Mới Về (New Arrivals)
        var spMoi = sanPhamService.getSanPhamMoiVe(8);
        long t2 = System.currentTimeMillis();
        log.info("==> [PERF] getSanPhamMoiVe: {} ms", (t2 - t1));
        model.addAttribute("sanPhamMoiVe", spMoi);

        // 2. Sản phẩm Nổi Bật (Featured / Khuyến Mãi)
        var spNoiBat = sanPhamService.getSanPhamNoiBat(8);
        long t3 = System.currentTimeMillis();
        log.info("==> [PERF] getSanPhamNoiBat: {} ms", (t3 - t2));
        model.addAttribute("sanPhamNoiBat", spNoiBat);

        // 3. Sản phẩm Bán Chạy (Best Sellers)
        var spBanChay = sanPhamService.getSanPhamBanChay(8);
        long t4 = System.currentTimeMillis();
        log.info("==> [PERF] getSanPhamBanChay: {} ms", (t4 - t3));
        model.addAttribute("sanPhamBanChay", spBanChay);

        // 4. Danh mục loại áo để hiển thị quick category cards
        var dsLoai = thuocTinhService.getAllLoaiSanPham();
        long t5 = System.currentTimeMillis();
        log.info("==> [PERF] getAllLoaiSanPham: {} ms", (t5 - t4));
        model.addAttribute("danhSachLoai", dsLoai);

        log.info("==> [PERF] TOTAL Controller time: {} ms", (t5 - t0));
        return "client/index";
    }
}
