package com.luonvuituoi.shop.service.impl;

import com.luonvuituoi.shop.constant.TrangThaiDonHang;
import com.luonvuituoi.shop.dto.ProductReviewDto;
import com.luonvuituoi.shop.entity.*;
import com.luonvuituoi.shop.repository.*;
import com.luonvuituoi.shop.service.DanhGiaService;
import com.luonvuituoi.shop.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DanhGiaServiceImpl implements DanhGiaService {

    private static final String DEFAULT_IMG = "https://images.unsplash.com/photo-1521572267360-ee0c2909d518?w=300";

    private final HoaDonRepository hoaDonRepository;
    private final HoaDonChiTietRepository hoaDonChiTietRepository;
    private final DanhGiaRepository danhGiaRepository;
    private final DanhGiaAnhRepository danhGiaAnhRepository;
    private final AnhRepository anhRepository;
    private final FileStorageService fileStorageService;

    /**
     * Khách hàng xác nhận "Đã nhận được hàng": kiểm tra quyền sở hữu, đơn ONLINE,
     * đang ở trạng thái "Đang giao hàng" -> chuyển sang "Đã hoàn thành" và ghi ngay_hoan_thanh.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public HoaDon confirmReceivedOrder(Integer orderId, Integer khachHangId) {
        HoaDon hd = hoaDonRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng!"));
        if (hd.getKhachHang() == null || !hd.getKhachHang().getId().equals(khachHangId)) {
            throw new SecurityException("Bạn không có quyền thao tác trên đơn hàng của người khác!");
        }
        if (Boolean.TRUE.equals(hd.getHinhThucMuaHang())) {
            throw new IllegalStateException("Chỉ áp dụng cho đơn hàng đặt Online!");
        }
        if (!TrangThaiDonHang.DANG_GIAO_HANG.equalsIgnoreCase(hd.getTrangThai())) {
            throw new IllegalStateException("Chỉ có thể xác nhận nhận hàng khi đơn đang ở trạng thái 'Đang giao hàng'!");
        }

        hd.setTrangThai(TrangThaiDonHang.DA_HOAN_THANH);
        if (hd.getNgayHoanThanh() == null) {
            hd.setNgayHoanThanh(LocalDateTime.now());
        }
        return hoaDonRepository.save(hd);
    }

    /**
     * Nạp danh sách sản phẩm thuộc đơn hàng đã hoàn thành để khách đánh giá từng dòng.
     */
    @Override
    @Transactional(readOnly = true)
    public List<ProductReviewDto.OrderItemReviewView> getOrderItemsForReview(Integer orderId, Integer khachHangId) {
        HoaDon hd = hoaDonRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng!"));
        if (hd.getKhachHang() == null || !hd.getKhachHang().getId().equals(khachHangId)) {
            throw new SecurityException("Bạn không có quyền xem đơn hàng của người khác!");
        }
        if (!TrangThaiDonHang.DA_HOAN_THANH.equalsIgnoreCase(hd.getTrangThai())) {
            throw new IllegalStateException("Chỉ có thể đánh giá sản phẩm sau khi đơn hàng đã hoàn thành!");
        }

        List<HoaDonChiTiet> items = hoaDonChiTietRepository.findByHoaDonIdInWithDetails(List.of(orderId));
        if (items.isEmpty()) return List.of();

        List<Integer> hdctIds = items.stream().map(HoaDonChiTiet::getId).toList();
        Set<Integer> reviewedIds = danhGiaRepository.findReviewedHoaDonChiTietIds(hdctIds);

        Set<Integer> spIds = items.stream()
                .map(i -> i.getSanPhamChiTiet() != null && i.getSanPhamChiTiet().getSanPham() != null
                        ? i.getSanPhamChiTiet().getSanPham().getId() : null)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Integer, String> firstImgMap = new HashMap<>();
        if (!spIds.isEmpty()) {
            for (Anh a : anhRepository.findBySanPhamIdInOrderByIdAsc(new ArrayList<>(spIds))) {
                if (a.getSanPham() != null && a.getAnhUrl() != null && !a.getAnhUrl().isBlank()) {
                    firstImgMap.putIfAbsent(a.getSanPham().getId(), a.getAnhUrl());
                }
            }
        }

        List<ProductReviewDto.OrderItemReviewView> result = new ArrayList<>();
        for (HoaDonChiTiet ct : items) {
            SanPhamChiTiet spct = ct.getSanPhamChiTiet();
            SanPham sp = spct != null ? spct.getSanPham() : null;
            Integer spId = sp != null ? sp.getId() : null;
            result.add(ProductReviewDto.OrderItemReviewView.builder()
                    .hoaDonChiTietId(ct.getId())
                    .sanPhamId(spId)
                    .tenSanPham(sp != null ? sp.getTenSanPham() : "Sản phẩm")
                    .anhSanPham(spId != null ? firstImgMap.getOrDefault(spId, DEFAULT_IMG) : DEFAULT_IMG)
                    .tenMauSac(spct != null && spct.getMauSac() != null ? spct.getMauSac().getTenMauSac() : "-")
                    .tenKichThuoc(spct != null && spct.getKichThuoc() != null ? spct.getKichThuoc().getTenKichThuoc() : "-")
                    .soLuong(ct.getSoLuong())
                    .donGia(ct.getDonGia())
                    .daDanhGia(reviewedIds.contains(ct.getId()))
                    .build());
        }
        return result;
    }

    /**
     * Lưu đánh giá cho 1 dòng hoa_don_chi_tiet: bắt buộc 1..5 sao, nội dung <= 1000 ký tự,
     * tối đa 3 ảnh lưu vào uploads/danh-gia/, mỗi dòng chỉ đánh giá 1 lần.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitItemReview(Integer hoaDonChiTietId, Integer khachHangId, Integer soSao, String noiDung, List<MultipartFile> anhFiles) {
        if (soSao == null || soSao < 1 || soSao > 5) {
            throw new IllegalArgumentException("Vui lòng chọn số sao từ 1 đến 5!");
        }
        String cleanContent = noiDung != null ? noiDung.trim() : "";
        if (cleanContent.length() > 1000) {
            throw new IllegalArgumentException("Nội dung đánh giá không được vượt quá 1000 ký tự!");
        }

        HoaDonChiTiet hdct = hoaDonChiTietRepository.findById(hoaDonChiTietId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy chi tiết sản phẩm trong đơn hàng!"));
        HoaDon hd = hdct.getHoaDon();
        if (hd == null || hd.getKhachHang() == null || !hd.getKhachHang().getId().equals(khachHangId)) {
            throw new SecurityException("Bạn không có quyền đánh giá đơn hàng của người khác!");
        }
        if (!TrangThaiDonHang.DA_HOAN_THANH.equalsIgnoreCase(hd.getTrangThai())) {
            throw new IllegalStateException("Chỉ được đánh giá khi đơn hàng đã ở trạng thái 'Đã hoàn thành'!");
        }
        if (danhGiaRepository.existsByHoaDonChiTietId(hoaDonChiTietId)) {
            throw new IllegalStateException("Sản phẩm này trong đơn đã được bạn đánh giá trước đó!");
        }

        List<String> uploadedUrls = new ArrayList<>();
        try {
            uploadedUrls = fileStorageService.storeImages(anhFiles, "danh-gia", 3);

            DanhGia dg = DanhGia.builder()
                    .hoaDonChiTiet(hdct)
                    .sanPham(hdct.getSanPhamChiTiet().getSanPham())
                    .khachHang(hd.getKhachHang())
                    .soSao(soSao)
                    .noiDung(cleanContent.isEmpty() ? null : cleanContent)
                    .trangThai(true)
                    .ngayTao(LocalDateTime.now())
                    .build();
            DanhGia saved = danhGiaRepository.save(dg);

            if (!uploadedUrls.isEmpty()) {
                List<DanhGiaAnh> anhs = uploadedUrls.stream()
                        .map(u -> DanhGiaAnh.builder().danhGia(saved).anhUrl(u).build())
                        .toList();
                danhGiaAnhRepository.saveAll(anhs);
            }
        } catch (RuntimeException ex) {
            fileStorageService.deleteAllLocalUploads(uploadedUrls);
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ProductReviewDto.Summary getProductReviewSummary(Integer sanPhamId) {
        Map<Integer, Long> dist = new LinkedHashMap<>();
        for (int s = 5; s >= 1; s--) dist.put(s, 0L);

        long total = 0L;
        long starSum = 0L;
        for (Object[] row : danhGiaRepository.countStarsBySanPham(sanPhamId)) {
            int star = ((Number) row[0]).intValue();
            long cnt = ((Number) row[1]).longValue();
            if (star >= 1 && star <= 5) {
                dist.put(star, cnt);
                total += cnt;
                starSum += star * cnt;
            }
        }
        double avg = total > 0 ? Math.round((starSum * 10.0) / total) / 10.0 : 0.0;
        return ProductReviewDto.Summary.builder()
                .diemTrungBinh(avg)
                .tongLuot(total)
                .phanBoSao(dist)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductReviewDto> getProductReviews(Integer sanPhamId, int page, int size) {
        Page<DanhGia> rawPage = danhGiaRepository.findBySanPhamIdAndTrangThaiTrueOrderByNgayTaoDesc(
                sanPhamId, PageRequest.of(Math.max(0, page), Math.max(1, size))
        );
        List<DanhGia> list = rawPage.getContent();
        if (list.isEmpty()) {
            return new PageImpl<>(List.of(), rawPage.getPageable(), rawPage.getTotalElements());
        }

        List<Integer> dgIds = list.stream().map(DanhGia::getId).toList();
        Map<Integer, List<String>> imgMap = new HashMap<>();
        for (DanhGiaAnh img : danhGiaAnhRepository.findByDanhGiaIdInOrderByIdAsc(dgIds)) {
            imgMap.computeIfAbsent(img.getDanhGia().getId(), k -> new ArrayList<>()).add(img.getAnhUrl());
        }

        List<ProductReviewDto> dtos = new ArrayList<>();
        for (DanhGia dg : list) {
            HoaDonChiTiet ct = dg.getHoaDonChiTiet();
            SanPhamChiTiet spct = ct != null ? ct.getSanPhamChiTiet() : null;
            String tenKh = dg.getKhachHang() != null ? dg.getKhachHang().getHoTen() : "Khách hàng";
            dtos.add(ProductReviewDto.builder()
                    .id(dg.getId())
                    .sanPhamId(sanPhamId)
                    .tenKhachHangAnDanh(maskCustomerName(tenKh))
                    .soSao(dg.getSoSao())
                    .noiDung(dg.getNoiDung())
                    .tenMauSac(spct != null && spct.getMauSac() != null ? spct.getMauSac().getTenMauSac() : null)
                    .tenKichThuoc(spct != null && spct.getKichThuoc() != null ? spct.getKichThuoc().getTenKichThuoc() : null)
                    .trangThai(dg.getTrangThai())
                    .ngayTao(dg.getNgayTao())
                    .anhUrls(imgMap.getOrDefault(dg.getId(), List.of()))
                    .build());
        }
        return new PageImpl<>(dtos, rawPage.getPageable(), rawPage.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, double[]> getAverageRatingMapForProducts(List<Integer> sanPhamIds) {
        if (sanPhamIds == null || sanPhamIds.isEmpty()) return Map.of();
        Map<Integer, double[]> result = new HashMap<>();
        for (Object[] row : danhGiaRepository.getAverageRatingBySanPhamIds(sanPhamIds)) {
            Integer spId = (Integer) row[0];
            double avg = row[1] != null ? Math.round(((Number) row[1]).doubleValue() * 10.0) / 10.0 : 0.0;
            double cnt = row[2] != null ? ((Number) row[2]).doubleValue() : 0.0;
            result.put(spId, new double[]{avg, cnt});
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DanhGia> filterReviewsForAdmin(Integer soSao, Integer sanPhamId, int page, int size) {
        return danhGiaRepository.filterForAdmin(soSao, sanPhamId, PageRequest.of(Math.max(0, page), Math.max(1, size)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DanhGia toggleVisibility(Integer danhGiaId) {
        DanhGia dg = danhGiaRepository.findById(danhGiaId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đánh giá!"));
        dg.setTrangThai(!Boolean.TRUE.equals(dg.getTrangThai()));
        return danhGiaRepository.save(dg);
    }

    /**
     * Che bớt tên khách hàng hiển thị công khai (ví dụ: "Nguyễn Văn An" -> "Nguyễn ***").
     */
    public static String maskCustomerName(String fullName) {
        if (fullName == null || fullName.isBlank()) return "Khách hàng";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            String w = parts[0];
            return w.length() <= 1 ? w + "***" : w.charAt(0) + "***";
        }
        String last = parts[parts.length - 1];
        String prefix = parts[0] + " ";
        return prefix + last.charAt(0) + "***";
    }
}
