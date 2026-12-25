package com.luonvuituoi.shop.controller.admin;

import com.luonvuituoi.shop.constant.TrangThaiDonHang;
import com.luonvuituoi.shop.entity.HoaDon;
import com.luonvuituoi.shop.repository.HoaDonRepository;
import com.luonvuituoi.shop.service.OrderHistoryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

@Controller
@RequiredArgsConstructor
public class DonHangAdminController {

    private final HoaDonRepository hoaDonRepository;
    private final OrderHistoryService orderHistoryService;
    private final SpringTemplateEngine templateEngine;

    @GetMapping({"/admin/qldhdh", "/admin/don-hang"})
    public String qldh(
            @RequestParam(value = "trangThai", required = false) String trangThai,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "phuongThuc", required = false) String phuongThuc,
            @RequestParam(value = "tuNgay", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(value = "denNgay", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
            Model model) {
        List<HoaDon> allOrders = hoaDonRepository.findAll().stream()
                .sorted((a, b) -> {
                    if (a.getNgayTao() == null) return 1;
                    if (b.getNgayTao() == null) return -1;
                    return b.getNgayTao().compareTo(a.getNgayTao());
                }).toList();

        Map<String, Long> counts = computeCounts(allOrders);

        String kw = keyword != null ? keyword.trim().toLowerCase(Locale.ROOT) : "";
        LocalDate start = (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) ? denNgay : tuNgay;
        LocalDate end = (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) ? tuNgay : denNgay;

        List<HoaDon> filteredOrders = allOrders.stream()
                .filter(h -> trangThai == null || trangThai.isBlank() || trangThai.equalsIgnoreCase(h.getTrangThai()))
                .filter(h -> {
                    if (kw.isEmpty()) return true;
                    String ma = h.getMaHoaDon() != null ? h.getMaHoaDon().toLowerCase(Locale.ROOT) : "";
                    String ten = h.getKhachHang() != null && h.getKhachHang().getHoTen() != null
                            ? h.getKhachHang().getHoTen().toLowerCase(Locale.ROOT) : "";
                    String sdt = h.getKhachHang() != null && h.getKhachHang().getSoDienThoai() != null
                            ? h.getKhachHang().getSoDienThoai().toLowerCase(Locale.ROOT) : "";
                    return ma.contains(kw) || ten.contains(kw) || sdt.contains(kw);
                })
                .filter(h -> {
                    if ("CHUYEN_KHOAN".equalsIgnoreCase(phuongThuc)) return Boolean.TRUE.equals(h.getPhuongThucThanhToan());
                    if ("TIEN_MAT".equalsIgnoreCase(phuongThuc)) return !Boolean.TRUE.equals(h.getPhuongThucThanhToan());
                    return true;
                })
                .filter(h -> start == null || (h.getNgayTao() != null && !h.getNgayTao().toLocalDate().isBefore(start)))
                .filter(h -> end == null || (h.getNgayTao() != null && !h.getNgayTao().toLocalDate().isAfter(end)))
                .toList();

        model.addAttribute("hoaDon", filteredOrders);
        model.addAttribute("trangThaiHienTai", trangThai);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedPhuongThuc", phuongThuc);
        model.addAttribute("tuNgay", start);
        model.addAttribute("denNgay", end);
        model.addAttribute("tongTatCa", counts.get("tongTatCa"));
        model.addAttribute("soChoXacNhan", counts.get("soChoXacNhan"));
        model.addAttribute("soDaXacNhan", counts.get("soDaXacNhan"));
        model.addAttribute("soDangGiao", counts.get("soDangGiao"));
        model.addAttribute("soHoanThanh", counts.get("soHoanThanh"));
        model.addAttribute("soDaHuy", counts.get("soDaHuy"));
        model.addAttribute("soYeuCauTraHang", counts.get("soYeuCauTraHang"));
        model.addAttribute("soDaHoanTien", counts.get("soDaHoanTien"));

        return "admin/qldh";
    }

    /**
     * Cập nhật trạng thái đơn ONLINE (hỗ trợ cả AJAX JSON trả về fragment dòng + Fallback redirect giữ filter).
     * Quy tắc: Admin KHÔNG được chuyển đơn online từ "Đang giao hàng" hoặc chuyển sang "Đã hoàn thành".
     */
    @PostMapping("/admin/don-hang/cap-nhat-trang-thai")
    public Object capNhatTrangThai(@RequestParam("id") Integer id,
                                   @RequestParam("trangThaiMoi") String trangThaiMoi,
                                   @RequestParam(value = "expectedTrangThai", required = false) String expectedTrangThai,
                                   @RequestParam(value = "filterTrangThai", required = false) String filterTrangThai,
                                   @RequestParam(value = "filterKeyword", required = false) String filterKeyword,
                                   @RequestParam(value = "filterPhuongThuc", required = false) String filterPhuongThuc,
                                   @RequestParam(value = "filterTuNgay", required = false) String filterTuNgay,
                                   @RequestParam(value = "filterDenNgay", required = false) String filterDenNgay,
                                   HttpServletRequest request,
                                   HttpServletResponse response,
                                   RedirectAttributes ra) {
        boolean isAjax = "true".equalsIgnoreCase(request.getHeader("X-Ajax-Row"));

        var hdOpt = hoaDonRepository.findById(id);
        if (hdOpt.isEmpty()) {
            if (isAjax) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("ok", false, "message", "Không tìm thấy đơn hàng!"));
            }
            ra.addFlashAttribute("error", "Không tìm thấy đơn hàng!");
            return redirectPreservingFilters(filterTrangThai, filterKeyword, filterPhuongThuc, filterTuNgay, filterDenNgay);
        }

        HoaDon hd = hdOpt.get();
        String trangThaiCu = hd.getTrangThai();

        // Chống dữ liệu cũ (Concurrency / Stale data)
        if (expectedTrangThai != null && !expectedTrangThai.isBlank()
                && !expectedTrangThai.trim().equalsIgnoreCase(trangThaiCu)) {
            if (isAjax) {
                return buildAjaxResponse(HttpStatus.CONFLICT, false, "Đơn vừa được cập nhật", hd, request, response);
            }
            ra.addFlashAttribute("error", "Đơn vừa được cập nhật, vui lòng kiểm tra lại!");
            return redirectPreservingFilters(filterTrangThai, filterKeyword, filterPhuongThuc, filterTuNgay, filterDenNgay);
        }

        // Chặn thao tác sai quy tắc nghiệp vụ cho đơn ONLINE / POS
        if (Boolean.TRUE.equals(hd.getHinhThucMuaHang())) {
            String msg = "Đơn tại quầy (POS) không hỗ trợ đổi trạng thái tại màn hình này!";
            return ajaxOrRedirectError(isAjax, HttpStatus.BAD_REQUEST, msg, hd, request, response, ra,
                    filterTrangThai, filterKeyword, filterPhuongThuc, filterTuNgay, filterDenNgay);
        }

        if (TrangThaiDonHang.DA_HOAN_THANH.equalsIgnoreCase(trangThaiMoi)) {
            String msg = "Admin không được chuyển đơn online sang 'Đã hoàn thành'! Chỉ khách hàng mới xác nhận đã nhận hàng.";
            return ajaxOrRedirectError(isAjax, HttpStatus.BAD_REQUEST, msg, hd, request, response, ra,
                    filterTrangThai, filterKeyword, filterPhuongThuc, filterTuNgay, filterDenNgay);
        }

        if ("Đã hủy".equalsIgnoreCase(trangThaiMoi)) {
            try {
                HoaDon cancelled = orderHistoryService.huyDonKhongHoanKho(id, "Quản trị viên hủy đơn", "ADMIN");
                String msg = "Đã hủy đơn hàng [" + cancelled.getMaHoaDon() + "] thành công (không hoàn tồn kho)!";
                if (isAjax) {
                    return buildAjaxResponse(HttpStatus.OK, true, msg, cancelled, request, response);
                }
                ra.addFlashAttribute("success", msg);
                return redirectPreservingFilters(filterTrangThai, filterKeyword, filterPhuongThuc, filterTuNgay, filterDenNgay);
            } catch (IllegalStateException ex) {
                return ajaxOrRedirectError(isAjax, HttpStatus.BAD_REQUEST, ex.getMessage(), hd, request, response, ra,
                        filterTrangThai, filterKeyword, filterPhuongThuc, filterTuNgay, filterDenNgay);
            }
        }

        boolean validTransition =
                (TrangThaiDonHang.CHO_XAC_NHAN.equalsIgnoreCase(trangThaiCu) && TrangThaiDonHang.DA_XAC_NHAN.equalsIgnoreCase(trangThaiMoi))
             || (TrangThaiDonHang.DA_XAC_NHAN.equalsIgnoreCase(trangThaiCu) && TrangThaiDonHang.DANG_GIAO_HANG.equalsIgnoreCase(trangThaiMoi));

        if (!validTransition) {
            String msg = "Không thể chuyển đơn [" + hd.getMaHoaDon() + "] từ [" + trangThaiCu + "] sang [" + trangThaiMoi + "]!";
            return ajaxOrRedirectError(isAjax, HttpStatus.BAD_REQUEST, msg, hd, request, response, ra,
                    filterTrangThai, filterKeyword, filterPhuongThuc, filterTuNgay, filterDenNgay);
        }

        hd.setTrangThai(trangThaiMoi);
        HoaDon saved = hoaDonRepository.save(hd);
        String okMsg = "Cập nhật trạng thái đơn [" + saved.getMaHoaDon() + "] thành [" + trangThaiMoi + "] thành công!";

        if (isAjax) {
            return buildAjaxResponse(HttpStatus.OK, true, okMsg, saved, request, response);
        }
        ra.addFlashAttribute("success", okMsg);
        return redirectPreservingFilters(filterTrangThai, filterKeyword, filterPhuongThuc, filterTuNgay, filterDenNgay);
    }

    /**
     * Hủy đơn từ Admin — gọi chung hàm huyDonKhongHoanKho (KHÔNG cộng lại tồn kho).
     */
    @PostMapping("/admin/don-hang/huy/{id}")
    public Object huy(@PathVariable Integer id,
                      @RequestParam(value = "lyDoHuy", required = false) String lyDoHuy,
                      @RequestParam(value = "expectedTrangThai", required = false) String expectedTrangThai,
                      @RequestParam(value = "filterTrangThai", required = false) String filterTrangThai,
                      @RequestParam(value = "filterKeyword", required = false) String filterKeyword,
                      @RequestParam(value = "filterPhuongThuc", required = false) String filterPhuongThuc,
                      @RequestParam(value = "filterTuNgay", required = false) String filterTuNgay,
                      @RequestParam(value = "filterDenNgay", required = false) String filterDenNgay,
                      HttpServletRequest request,
                      HttpServletResponse response,
                      RedirectAttributes ra) {
        boolean isAjax = "true".equalsIgnoreCase(request.getHeader("X-Ajax-Row"));
        var hdOpt = hoaDonRepository.findById(id);
        if (hdOpt.isEmpty()) {
            if (isAjax) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("ok", false, "message", "Không tìm thấy đơn hàng!"));
            }
            ra.addFlashAttribute("error", "Không tìm thấy đơn hàng!");
            return redirectPreservingFilters(filterTrangThai, filterKeyword, filterPhuongThuc, filterTuNgay, filterDenNgay);
        }

        HoaDon hd = hdOpt.get();
        if (expectedTrangThai != null && !expectedTrangThai.isBlank()
                && !expectedTrangThai.trim().equalsIgnoreCase(hd.getTrangThai())) {
            if (isAjax) {
                return buildAjaxResponse(HttpStatus.CONFLICT, false, "Đơn vừa được cập nhật", hd, request, response);
            }
            ra.addFlashAttribute("error", "Đơn vừa được cập nhật, vui lòng kiểm tra lại!");
            return redirectPreservingFilters(filterTrangThai, filterKeyword, filterPhuongThuc, filterTuNgay, filterDenNgay);
        }

        try {
            HoaDon cancelled = orderHistoryService.huyDonKhongHoanKho(id, lyDoHuy, "ADMIN");
            String msg = "Đã hủy đơn hàng [" + cancelled.getMaHoaDon() + "] thành công (không hoàn tồn kho)!";
            if (isAjax) {
                return buildAjaxResponse(HttpStatus.OK, true, msg, cancelled, request, response);
            }
            ra.addFlashAttribute("success", msg);
        } catch (IllegalStateException ex) {
            return ajaxOrRedirectError(isAjax, HttpStatus.BAD_REQUEST, ex.getMessage(), hd, request, response, ra,
                    filterTrangThai, filterKeyword, filterPhuongThuc, filterTuNgay, filterDenNgay);
        }
        return redirectPreservingFilters(filterTrangThai, filterKeyword, filterPhuongThuc, filterTuNgay, filterDenNgay);
    }

    @PostMapping("/admin/don-hang/xac-nhan-thanh-toan")
    public Object xacNhanThanhToan(@RequestParam("id") Integer id,
                                   @RequestParam(value = "redirectUrl", required = false) String redirectUrl,
                                   HttpServletRequest request,
                                   HttpServletResponse response,
                                   RedirectAttributes ra) {
        boolean isAjax = "true".equalsIgnoreCase(request.getHeader("X-Ajax-Row"));
        var hdOpt = hoaDonRepository.findById(id);
        if (hdOpt.isPresent()) {
            HoaDon hd = hdOpt.get();
            if ("Đã hủy".equalsIgnoreCase(hd.getTrangThai())) {
                String msg = "Đơn hàng [" + hd.getMaHoaDon() + "] đã hủy, không thể xác nhận đã thanh toán!";
                if (isAjax) {
                    return buildAjaxResponse(HttpStatus.BAD_REQUEST, false, msg, hd, request, response);
                }
                ra.addFlashAttribute("error", msg);
            } else {
                hd.setDaThanhToan(true);
                HoaDon saved = hoaDonRepository.save(hd);
                String msg = "Đã xác nhận đơn [" + saved.getMaHoaDon() + "] đã nhận tiền chuyển khoản!";
                if (isAjax) {
                    return buildAjaxResponse(HttpStatus.OK, true, msg, saved, request, response);
                }
                ra.addFlashAttribute("success", msg);
            }
        }
        if (redirectUrl != null && redirectUrl.startsWith("/admin/")) {
            return "redirect:" + redirectUrl;
        }
        return "redirect:/admin/qldhdh";
    }

    @GetMapping("/admin/don-hang/chi-tiet/{id}")
    public String chiTiet(@PathVariable("id") Integer id) {
        return "redirect:/admin/hoa-don/" + id;
    }

    private Object ajaxOrRedirectError(boolean isAjax, HttpStatus status, String msg, HoaDon hd,
                                       HttpServletRequest request, HttpServletResponse response, RedirectAttributes ra,
                                       String trangThai, String keyword, String phuongThuc, String tuNgay, String denNgay) {
        if (isAjax) {
            return buildAjaxResponse(status, false, msg, hd, request, response);
        }
        ra.addFlashAttribute("error", msg);
        return redirectPreservingFilters(trangThai, keyword, phuongThuc, tuNgay, denNgay);
    }

    private ResponseEntity<Map<String, Object>> buildAjaxResponse(HttpStatus status, boolean ok, String message,
                                                                  HoaDon hd, HttpServletRequest request, HttpServletResponse response) {
        HoaDon hydrated = (hd != null && hd.getId() != null)
                ? hoaDonRepository.findByIdWithCustomerAndVoucher(hd.getId()).orElse(hd)
                : hd;
        String rowHtml = renderOrderRowHtml(hydrated, request, response);
        Map<String, Long> counts = computeCounts(hoaDonRepository.findAll());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", ok);
        body.put("message", message);
        body.put("rowHtml", rowHtml);
        body.put("counts", counts);
        return ResponseEntity.status(status).body(body);
    }

    private String renderOrderRowHtml(HoaDon hd, HttpServletRequest request, HttpServletResponse response) {
        var webApp = JakartaServletWebApplication.buildApplication(request.getServletContext());
        var exchange = webApp.buildExchange(request, response);
        WebContext ctx = new WebContext(exchange, request.getLocale());
        ctx.setVariable("hd", hd);
        return templateEngine.process("admin/qldh", Set.of("orderRow"), ctx);
    }

    private Map<String, Long> computeCounts(List<HoaDon> allOrders) {
        Map<String, Long> map = new LinkedHashMap<>();
        map.put("tongTatCa", (long) allOrders.size());
        map.put("soChoXacNhan", allOrders.stream().filter(h -> "Chờ xác nhận".equalsIgnoreCase(h.getTrangThai())).count());
        map.put("soDaXacNhan", allOrders.stream().filter(h -> "Đã xác nhận".equalsIgnoreCase(h.getTrangThai())).count());
        map.put("soDangGiao", allOrders.stream().filter(h -> "Đang giao hàng".equalsIgnoreCase(h.getTrangThai())).count());
        map.put("soHoanThanh", allOrders.stream().filter(h -> "Đã hoàn thành".equalsIgnoreCase(h.getTrangThai())).count());
        map.put("soDaHuy", allOrders.stream().filter(h -> "Đã hủy".equalsIgnoreCase(h.getTrangThai())).count());
        map.put("soYeuCauTraHang", allOrders.stream().filter(h -> TrangThaiDonHang.YEU_CAU_TRA_HANG.equalsIgnoreCase(h.getTrangThai())).count());
        map.put("soDaHoanTien", allOrders.stream().filter(h -> TrangThaiDonHang.DA_HOAN_TIEN.equalsIgnoreCase(h.getTrangThai())).count());
        return map;
    }

    private String redirectPreservingFilters(String trangThai, String keyword, String phuongThuc, String tuNgay, String denNgay) {
        List<String> params = new ArrayList<>();
        appendParam(params, "trangThai", trangThai);
        appendParam(params, "keyword", keyword);
        appendParam(params, "phuongThuc", phuongThuc);
        appendParam(params, "tuNgay", tuNgay);
        appendParam(params, "denNgay", denNgay);
        if (params.isEmpty()) {
            return "redirect:/admin/qldhdh";
        }
        return "redirect:/admin/qldhdh?" + String.join("&", params);
    }

    private void appendParam(List<String> params, String key, String val) {
        if (val != null && !val.isBlank()) {
            params.add(key + "=" + URLEncoder.encode(val.trim(), StandardCharsets.UTF_8));
        }
    }
}
