package com.luonvuituoi.shop.controller.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.luonvuituoi.shop.dto.ProductCardDto;
import com.luonvuituoi.shop.dto.VariantDto;
import com.luonvuituoi.shop.entity.*;
import com.luonvuituoi.shop.service.DanhGiaService;
import com.luonvuituoi.shop.service.SanPhamService;
import com.luonvuituoi.shop.service.ThuocTinhService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/san-pham")
@RequiredArgsConstructor
@Slf4j
public class ShopController {

    private final SanPhamService sanPhamService;
    private final ThuocTinhService thuocTinhService;
    private final DanhGiaService danhGiaService;
    private final ObjectMapper objectMapper;

    // 1. Danh mục sản phẩm (Bộ lọc đa năng chọn nhiều + Khoảng giá nhập tay + Phân trang)
    @GetMapping
    public String danhSachSanPham(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "loai", required = false) List<Integer> loai,
            @RequestParam(value = "mau", required = false) List<Integer> mau,
            @RequestParam(value = "size", required = false) List<Integer> sizeIds,
            @RequestParam(value = "chatLieu", required = false) List<Integer> chatLieu,
            @RequestParam(value = "giaMin", required = false) String giaMinRaw,
            @RequestParam(value = "giaMax", required = false) String giaMaxRaw,
            // Tham số cũ giữ tương thích ngược cho link ở header/footer
            @RequestParam(value = "loaiSanPhamId", required = false) Integer loaiSanPhamId,
            @RequestParam(value = "mauSacId", required = false) Integer mauSacId,
            @RequestParam(value = "kichThuocId", required = false) Integer kichThuocId,
            @RequestParam(value = "mucGia", required = false) String mucGia,
            @RequestParam(value = "sort", defaultValue = "moi-nhat") String sort,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "pageSize", defaultValue = "12") int pageSize,
            HttpServletRequest request,
            Model model) {

        List<Integer> loaiIds = mergeIds(loai, loaiSanPhamId);
        List<Integer> mauIds = mergeIds(mau, mauSacId);
        List<Integer> kichThuocIds = mergeIds(sizeIds, kichThuocId);
        List<Integer> chatLieuIds = mergeIds(chatLieu, null);

        BigDecimal minGia = parseMoneyParam(giaMinRaw);
        BigDecimal maxGia = parseMoneyParam(giaMaxRaw);

        if (minGia == null && maxGia == null && mucGia != null && !mucGia.isBlank()) {
            switch (mucGia) {
                case "duoi-200k" -> { minGia = BigDecimal.ZERO; maxGia = BigDecimal.valueOf(199999); }
                case "200k-350k" -> { minGia = BigDecimal.valueOf(200000); maxGia = BigDecimal.valueOf(350000); }
                case "350k-500k" -> { minGia = BigDecimal.valueOf(350000); maxGia = BigDecimal.valueOf(500000); }
                case "tren-500k" -> { minGia = BigDecimal.valueOf(500000); maxGia = null; }
            }
        }

        String priceRangeError = null;
        if (minGia != null && minGia.compareTo(BigDecimal.ZERO) < 0) {
            minGia = null;
            priceRangeError = "Giá tối thiểu không được âm!";
        }
        if (maxGia != null && maxGia.compareTo(BigDecimal.ZERO) < 0) {
            maxGia = null;
            priceRangeError = "Giá tối đa không được âm!";
        }
        if (minGia != null && maxGia != null && minGia.compareTo(maxGia) > 0) {
            priceRangeError = "Giá 'Từ' không được lớn hơn giá 'Đến'!";
            minGia = null;
            maxGia = null;
        }

        int safePage = Math.max(0, page);
        Page<ProductCardDto> pageSanPham = sanPhamService.filterClientProductCards(
                keyword, loaiIds, mauIds, kichThuocIds, chatLieuIds, minGia, maxGia, sort, safePage, pageSize);

        var dsLoai = thuocTinhService.getAllLoaiSanPham();
        var dsMau = thuocTinhService.getAllMauSac();
        var dsSize = thuocTinhService.getAllKichThuoc();
        var dsChatLieu = thuocTinhService.getAllChatLieu();

        model.addAttribute("pageSanPham", pageSanPham);
        model.addAttribute("danhSachSanPham", pageSanPham.getContent());
        model.addAttribute("danhSachLoai", dsLoai);
        model.addAttribute("danhSachMauSac", dsMau);
        model.addAttribute("danhSachKichThuoc", dsSize);
        model.addAttribute("danhSachChatLieu", dsChatLieu);

        model.addAttribute("selectedKeyword", keyword != null ? keyword.trim() : null);
        model.addAttribute("selectedLoaiIds", loaiIds);
        model.addAttribute("selectedMauIds", mauIds);
        model.addAttribute("selectedSizeIds", kichThuocIds);
        model.addAttribute("selectedChatLieuIds", chatLieuIds);
        model.addAttribute("selectedGiaMin", minGia != null ? minGia.longValue() : null);
        model.addAttribute("selectedGiaMax", maxGia != null ? maxGia.longValue() : null);
        model.addAttribute("priceRangeError", priceRangeError);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("currentPage", safePage);
        model.addAttribute("totalPages", pageSanPham.getTotalPages());
        model.addAttribute("totalElements", pageSanPham.getTotalElements());

        // Map tên cho chip đang lọc
        model.addAttribute("loaiNameMap", dsLoai.stream().collect(Collectors.toMap(LoaiSanPham::getId, LoaiSanPham::getTenLoaiSanPham, (a, b) -> a)));
        model.addAttribute("mauNameMap", dsMau.stream().collect(Collectors.toMap(MauSac::getId, MauSac::getTenMauSac, (a, b) -> a)));
        model.addAttribute("sizeNameMap", dsSize.stream().collect(Collectors.toMap(KichThuoc::getId, KichThuoc::getTenKichThuoc, (a, b) -> a)));
        model.addAttribute("chatLieuNameMap", dsChatLieu.stream().collect(Collectors.toMap(ChatLieu::getId, ChatLieu::getTenChatLieu, (a, b) -> a)));

        int activeFilterCount = loaiIds.size() + mauIds.size() + kichThuocIds.size() + chatLieuIds.size()
                + (minGia != null || maxGia != null ? 1 : 0)
                + (keyword != null && !keyword.isBlank() ? 1 : 0);
        model.addAttribute("activeFilterCount", activeFilterCount);

        if ("fetch".equalsIgnoreCase(request.getHeader("X-Requested-With"))) {
            return "client/san-pham :: productResultsFragment";
        }
        return "client/san-pham";
    }

    private List<Integer> mergeIds(List<Integer> list, Integer singleId) {
        Set<Integer> set = new LinkedHashSet<>();
        if (list != null) {
            for (Integer id : list) {
                if (id != null && id > 0) set.add(id);
            }
        }
        if (singleId != null && singleId > 0) {
            set.add(singleId);
        }
        return new ArrayList<>(set);
    }

    private BigDecimal parseMoneyParam(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String digits = raw.replaceAll("[^0-9-]", "");
        if (digits.isEmpty() || "-".equals(digits)) return null;
        try {
            return new BigDecimal(digits);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // 2. Chi tiết sản phẩm (Album ảnh, chọn màu/size, tồn kho biến thể, đánh giá)
    @GetMapping("/{id}")
    public String chiTietSanPham(@PathVariable("id") Integer id,
                                 @RequestParam(value = "reviewPage", defaultValue = "0") int reviewPage,
                                 Model model,
                                 RedirectAttributes ra) {
        Optional<SanPham> sanPhamOpt = sanPhamService.getByIdWithDetails(id);

        if (sanPhamOpt.isEmpty()) {
            ra.addFlashAttribute("thongBaoLoi", "Không tìm thấy sản phẩm hoặc sản phẩm đã ngừng kinh doanh!");
            return "redirect:/san-pham";
        }

        SanPham sanPham = sanPhamOpt.get();

        // Lọc danh sách biến thể còn hoạt động
        List<SanPhamChiTiet> listChiTiet = sanPham.getDanhSachChiTiet() != null
                ? sanPham.getDanhSachChiTiet().stream()
                .filter(ct -> Boolean.TRUE.equals(ct.getTrangThai()))
                .sorted(Comparator.comparing(SanPhamChiTiet::getId))
                .collect(Collectors.toList())
                : Collections.emptyList();

        // Lấy danh sách màu sắc và kích thước duy nhất có trong sản phẩm này
        Map<Integer, MauSac> mauSacMap = new LinkedHashMap<>();
        Map<Integer, KichThuoc> kichThuocMap = new LinkedHashMap<>();

        List<VariantDto> variantDtos = new ArrayList<>();

        for (SanPhamChiTiet ct : listChiTiet) {
            if (ct.getMauSac() != null) {
                mauSacMap.putIfAbsent(ct.getMauSac().getId(), ct.getMauSac());
            }
            if (ct.getKichThuoc() != null) {
                kichThuocMap.putIfAbsent(ct.getKichThuoc().getId(), ct.getKichThuoc());
            }

            variantDtos.add(VariantDto.builder()
                    .id(ct.getId())
                    .maSanPhamChiTiet(ct.getMaSanPhamChiTiet())
                    .mauSacId(ct.getMauSac() != null ? ct.getMauSac().getId() : null)
                    .tenMauSac(ct.getMauSac() != null ? ct.getMauSac().getTenMauSac() : "")
                    .kichThuocId(ct.getKichThuoc() != null ? ct.getKichThuoc().getId() : null)
                    .tenKichThuoc(ct.getKichThuoc() != null ? ct.getKichThuoc().getTenKichThuoc() : "")
                    .giaBan(ct.getGiaBan())
                    .giaBanBanDau(ct.getGiaBanBanDau())
                    .soLuongTon(ct.getSoLuongTon() != null ? ct.getSoLuongTon() : 0)
                    .trangThai(ct.getTrangThai())
                    .build());
        }

        // Serialized sang JSON để Frontend JavaScript tra cứu biến thể tức thì
        String variantsJson = "[]";
        try {
            variantsJson = objectMapper.writeValueAsString(variantDtos);
        } catch (JsonProcessingException e) {
            log.error("Lỗi parse variants sang json", e);
        }

        // Tính toán tổng tồn kho
        int tongTonKho = listChiTiet.stream()
                .mapToInt(ct -> ct.getSoLuongTon() != null ? ct.getSoLuongTon() : 0)
                .sum();

        // Lấy sản phẩm liên quan (cùng loại sản phẩm)
        Integer loaiId = sanPham.getLoaiSanPham() != null ? sanPham.getLoaiSanPham().getId() : null;
        List<SanPham> sanPhamLienQuan = sanPhamService.getSanPhamLienQuan(loaiId, sanPham.getId(), 4);

        model.addAttribute("sp", sanPham);
        model.addAttribute("listAnh", sanPham.getDanhSachAnh());
        model.addAttribute("listMauSac", new ArrayList<>(mauSacMap.values()));
        model.addAttribute("listKichThuoc", new ArrayList<>(kichThuocMap.values()));
        model.addAttribute("listChiTiet", listChiTiet);
        model.addAttribute("variantsJson", variantsJson);
        model.addAttribute("tongTonKho", tongTonKho);
        model.addAttribute("sanPhamLienQuan", sanPhamLienQuan);
        model.addAttribute("reviewSummary", danhGiaService.getProductReviewSummary(sanPham.getId()));
        model.addAttribute("reviewPage", danhGiaService.getProductReviews(sanPham.getId(), reviewPage, 5));

        return "client/chi-tiet-san-pham";
    }
}
