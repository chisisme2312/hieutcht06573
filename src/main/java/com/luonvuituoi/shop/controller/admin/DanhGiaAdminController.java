package com.luonvuituoi.shop.controller.admin;

import com.luonvuituoi.shop.entity.DanhGia;
import com.luonvuituoi.shop.service.DanhGiaService;
import com.luonvuituoi.shop.service.SanPhamService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/danh-gia")
@RequiredArgsConstructor
public class DanhGiaAdminController {

    private final DanhGiaService danhGiaService;
    private final SanPhamService sanPhamService;

    @GetMapping
    public String danhSach(@RequestParam(value = "soSao", required = false) Integer soSao,
                           @RequestParam(value = "sanPhamId", required = false) Integer sanPhamId,
                           @RequestParam(value = "page", defaultValue = "0") int page,
                           Model model) {
        page = Math.max(0, page);
        Page<DanhGia> reviewPage = danhGiaService.filterReviewsForAdmin(soSao, sanPhamId, page, 12);
        model.addAttribute("reviewPage", reviewPage);
        model.addAttribute("listSanPham", sanPhamService.getAll());
        model.addAttribute("selectedSoSao", soSao);
        model.addAttribute("selectedSanPhamId", sanPhamId);
        return "admin/danh-gia/index";
    }

    @PostMapping("/doi-trang-thai/{id}")
    public String doiTrangThai(@PathVariable("id") Integer id, RedirectAttributes ra) {
        try {
            DanhGia dg = danhGiaService.toggleVisibility(id);
            ra.addFlashAttribute("thongBao",
                    Boolean.TRUE.equals(dg.getTrangThai()) ? "Đã hiện đánh giá trên trang sản phẩm!" : "Đã ẩn đánh giá!");
        } catch (Exception ex) {
            ra.addFlashAttribute("loi", ex.getMessage());
        }
        return "redirect:/admin/danh-gia";
    }
}
