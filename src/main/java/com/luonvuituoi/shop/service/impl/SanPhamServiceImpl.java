package com.luonvuituoi.shop.service.impl;

import com.luonvuituoi.shop.dto.ProductCardDto;
import com.luonvuituoi.shop.entity.*;
import com.luonvuituoi.shop.repository.*;
import com.luonvuituoi.shop.service.DanhGiaService;
import com.luonvuituoi.shop.service.SanPhamService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SanPhamServiceImpl implements SanPhamService {

    private final SanPhamRepository sanPhamRepository;
    private final SanPhamChiTietRepository sanPhamChiTietRepository;
    private final MauSacRepository mauSacRepository;
    private final KichThuocRepository kichThuocRepository;
    private final HoaDonChiTietRepository hoaDonChiTietRepository;
    private final DanhGiaService danhGiaService;

    @Override
    public List<SanPham> getAll() {
        return sanPhamRepository.findAll();
    }

    private static final String DEFAULT_PRODUCT_IMAGE = "https://images.unsplash.com/photo-1521572267360-ee0c2909d518?w=600";

    @Override
    @Transactional(readOnly = true)
    public List<SanPham> getActiveWithDetails() {
        List<SanPham> base = sanPhamRepository.findAllActiveBaseWithMeta();
        if (!base.isEmpty()) {
            sanPhamRepository.findAllActiveWithImages();
            sanPhamRepository.findAllActiveWithVariantsAndPromo();
        }
        return base;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductCardDto> getHomeProductCards() {
        List<SanPham> products = getActiveWithDetails();
        List<Integer> spIds = products.stream().map(SanPham::getId).toList();
        Map<Integer, double[]> ratingMap = danhGiaService.getAverageRatingMapForProducts(spIds);
        List<ProductCardDto> cards = new ArrayList<>(products.size());

        for (SanPham sp : products) {
            String anhDaiDien = DEFAULT_PRODUCT_IMAGE;
            if (sp.getDanhSachAnh() != null && !sp.getDanhSachAnh().isEmpty()) {
                anhDaiDien = sp.getDanhSachAnh().stream()
                        .filter(a -> a.getAnhUrl() != null && !a.getAnhUrl().isBlank())
                        .min(Comparator.comparing(Anh::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                        .map(Anh::getAnhUrl)
                        .orElse(DEFAULT_PRODUCT_IMAGE);
            }

            SanPhamChiTiet cheapestVariant = null;
            if (sp.getDanhSachChiTiet() != null && !sp.getDanhSachChiTiet().isEmpty()) {
                cheapestVariant = sp.getDanhSachChiTiet().stream()
                        .filter(ct -> ct.getGiaBan() != null && !Boolean.FALSE.equals(ct.getTrangThai()))
                        .min(Comparator.comparing(SanPhamChiTiet::getGiaBan)
                                .thenComparing(SanPhamChiTiet::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                        .orElseGet(() -> sp.getDanhSachChiTiet().stream()
                                .filter(ct -> ct.getGiaBan() != null)
                                .min(Comparator.comparing(SanPhamChiTiet::getGiaBan))
                                .orElse(null));
            }

            BigDecimal giaBan = cheapestVariant != null ? cheapestVariant.getGiaBan() : null;
            BigDecimal giaGoc = cheapestVariant != null ? cheapestVariant.getGiaBanBanDau() : null;
            Integer phanTramGiam = null;
            BigDecimal soTienGiam = null;
            if (cheapestVariant != null && cheapestVariant.getKhuyenMai() != null) {
                KhuyenMai km = cheapestVariant.getKhuyenMai();
                if (km.getPhanTramGiam() != null && km.getPhanTramGiam() > 0) {
                    phanTramGiam = km.getPhanTramGiam();
                } else if (km.getSoTienGiam() != null && km.getSoTienGiam().compareTo(BigDecimal.ZERO) > 0) {
                    soTienGiam = km.getSoTienGiam();
                }
            }

            double[] rating = ratingMap.get(sp.getId());
            Double avgStar = (rating != null && rating[1] > 0) ? rating[0] : null;
            Long reviewCount = (rating != null && rating[1] > 0) ? Math.round(rating[1]) : 0L;

            cards.add(ProductCardDto.builder()
                    .id(sp.getId())
                    .tenSanPham(sp.getTenSanPham())
                    .anhDaiDien(anhDaiDien)
                    .tenNhaCungCap(sp.getNhaCungCap() != null ? sp.getNhaCungCap().getTenNhaCungCap() : "LUÔN VUI TƯƠI")
                    .tenChatLieu(sp.getChatLieu() != null ? sp.getChatLieu().getTenChatLieu() : null)
                    .tenLoaiSanPham(sp.getLoaiSanPham() != null ? sp.getLoaiSanPham().getTenLoaiSanPham() : null)
                    .giaBanThapNhat(giaBan)
                    .giaGoc(giaGoc)
                    .phanTramGiam(phanTramGiam)
                    .soTienGiam(soTienGiam)
                    .coBienThe(cheapestVariant != null)
                    .diemDanhGiaTrungBinh(avgStar)
                    .soLuotDanhGia(reviewCount)
                    .build());
        }
        return cards;
    }

    @Override
    public Optional<SanPham> getById(Integer id) {
        return sanPhamRepository.findById(id);
    }

    @Override
    public Optional<SanPham> getByIdWithDetails(Integer id) {
        return sanPhamRepository.findActiveByIdWithDetails(id);
    }

    @Override
    public SanPham save(SanPham sanPham) {
        return sanPhamRepository.save(sanPham);
    }

    @Override
    public void delete(Integer id) {
        var spOpt = sanPhamRepository.findById(id);
        if (spOpt.isPresent()) {
            SanPham sp = spOpt.get();
            sp.setTrangThai(false);
            if (sp.getDanhSachChiTiet() != null) {
                for (SanPhamChiTiet ct : sp.getDanhSachChiTiet()) {
                    ct.setTrangThai(false);
                    sanPhamChiTietRepository.save(ct);
                }
            }
            sanPhamRepository.save(sp);
        }
    }

    @Override
    public List<SanPham> searchByName(String keyword) {
        return sanPhamRepository.findByTenSanPhamContainingIgnoreCase(keyword);
    }

    @Override
    public Page<SanPham> filterSanPham(String keyword, Integer loaiSanPhamId, Boolean trangThai, int page, int size) {
        String cleanKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        return sanPhamRepository.filterSanPham(cleanKeyword, loaiSanPhamId, trangThai, pageable);
    }

    @Override
    public Page<SanPham> filterClientSanPham(String keyword, Integer loaiSanPhamId, Integer mauSacId, Integer kichThuocId,
                                            BigDecimal minGia, BigDecimal maxGia, String sort, int page, int size) {
        String cleanKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;

        if ("gia-tang".equalsIgnoreCase(sort)) {
            Pageable pageable = PageRequest.of(page, size);
            return sanPhamRepository.filterClientSanPhamPriceAsc(cleanKeyword, loaiSanPhamId, mauSacId, kichThuocId, minGia, maxGia, pageable);
        } else if ("gia-giam".equalsIgnoreCase(sort)) {
            Pageable pageable = PageRequest.of(page, size);
            return sanPhamRepository.filterClientSanPhamPriceDesc(cleanKeyword, loaiSanPhamId, mauSacId, kichThuocId, minGia, maxGia, pageable);
        } else if ("ten-az".equalsIgnoreCase(sort)) {
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "tenSanPham"));
            return sanPhamRepository.filterClientSanPham(cleanKeyword, loaiSanPhamId, mauSacId, kichThuocId, minGia, maxGia, pageable);
        } else {
            // Mặc định hoặc "moi-nhat"
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
            return sanPhamRepository.filterClientSanPham(cleanKeyword, loaiSanPhamId, mauSacId, kichThuocId, minGia, maxGia, pageable);
        }
    }

    @Override
    public List<SanPham> getSanPhamMoiVe(int limit) {
        List<SanPham> list = sanPhamRepository.findTop12ByTrangThaiTrueOrderByIdDesc();
        if (list.size() > limit) {
            return list.subList(0, limit);
        }
        return list;
    }

    @Override
    public List<SanPham> getSanPhamNoiBat(int limit) {
        List<SanPham> featured = sanPhamRepository.findTopFeatured(PageRequest.of(0, limit));
        if (featured.size() < limit) {
            Set<Integer> existingIds = featured.stream().map(SanPham::getId).collect(Collectors.toSet());
            List<SanPham> allActive = sanPhamRepository.findTop12ByTrangThaiTrueOrderByIdDesc();
            for (SanPham sp : allActive) {
                if (!existingIds.contains(sp.getId())) {
                    featured.add(sp);
                    existingIds.add(sp.getId());
                    if (featured.size() >= limit) break;
                }
            }
        }
        return featured;
    }

    @Override
    public List<SanPham> getSanPhamBanChay(int limit) {
        try {
            List<Object[]> topIdsResult = hoaDonChiTietRepository.findTopSellingProductIds(PageRequest.of(0, limit));
            if (topIdsResult != null && !topIdsResult.isEmpty()) {
                List<Integer> ids = topIdsResult.stream()
                        .map(row -> (Integer) row[0])
                        .collect(Collectors.toList());
                List<SanPham> products = sanPhamRepository.findAllById(ids);
                Map<Integer, SanPham> productMap = products.stream()
                        .collect(Collectors.toMap(SanPham::getId, sp -> sp));
                List<SanPham> sorted = new ArrayList<>();
                for (Integer id : ids) {
                    SanPham sp = productMap.get(id);
                    if (sp != null && Boolean.TRUE.equals(sp.getTrangThai())) {
                        sorted.add(sp);
                    }
                }
                if (!sorted.isEmpty()) {
                    return sorted;
                }
            }
        } catch (Exception ignored) {
        }
        return getSanPhamMoiVe(limit);
    }

    @Override
    public List<SanPham> getSanPhamLienQuan(Integer loaiSanPhamId, Integer currentProductId, int limit) {
        if (loaiSanPhamId == null) {
            return Collections.emptyList();
        }
        List<SanPham> list = sanPhamRepository.findTop8ByLoaiSanPhamIdAndIdNotAndTrangThaiTrue(loaiSanPhamId, currentProductId);
        if (list.size() > limit) {
            return list.subList(0, limit);
        }
        return list;
    }

    @Override
    @Transactional
    public void dongBoTrangThaiBienThe(Integer sanPhamId, boolean trangThaiSanPham) {
        List<SanPhamChiTiet> variants = sanPhamChiTietRepository.findBySanPhamId(sanPhamId);
        if (variants != null && !variants.isEmpty()) {
            for (SanPhamChiTiet ct : variants) {
                if (!trangThaiSanPham) {
                    ct.setTrangThai(false);
                } else {
                    if (ct.getSoLuongTon() != null && ct.getSoLuongTon() > 0) {
                        ct.setTrangThai(true);
                    } else {
                        ct.setTrangThai(false);
                    }
                }
                sanPhamChiTietRepository.save(ct);
            }
        }
    }

    @Override
    @Transactional
    public SanPham saveWithVariants(SanPham sanPham, 
                                    List<Integer> listMauSacId, 
                                    List<Integer> listKichThuocId, 
                                    BigDecimal giaBan, 
                                    BigDecimal giaBanBanDau, 
                                    Integer soLuongTon) {
        if (sanPham.getId() == null && sanPham.getNgayTao() == null) {
            sanPham.setNgayTao(LocalDateTime.now());
        }
        if (sanPham.getTrangThai() == null) {
            sanPham.setTrangThai(true);
        }

        SanPham savedSanPham = sanPhamRepository.save(sanPham);

        if (listMauSacId != null && listKichThuocId != null && !listMauSacId.isEmpty() && !listKichThuocId.isEmpty()) {
            int counter = 1;
            for (Integer mauSacId : listMauSacId) {
                MauSac mauSac = mauSacRepository.findById(mauSacId).orElse(null);
                if (mauSac == null) continue;

                for (Integer kichThuocId : listKichThuocId) {
                    KichThuoc kichThuoc = kichThuocRepository.findById(kichThuocId).orElse(null);
                    if (kichThuoc == null) continue;

                    String sku = buildSafeVariantSku(
                            savedSanPham.getMaSanPham(),
                            kichThuoc.getTenKichThuoc(),
                            mauSac.getTenMauSac(),
                            counter++);

                    SanPhamChiTiet variant = SanPhamChiTiet.builder()
                            .sanPham(savedSanPham)
                            .mauSac(mauSac)
                            .kichThuoc(kichThuoc)
                            .maSanPhamChiTiet(sku)
                            .giaBan(giaBan != null ? giaBan : BigDecimal.ZERO)
                            .giaBanBanDau(giaBanBanDau != null ? giaBanBanDau : (giaBan != null ? giaBan : BigDecimal.ZERO))
                            .soLuongTon(soLuongTon != null ? soLuongTon : 0)
                            .trangThai(savedSanPham.getTrangThai() && (soLuongTon != null && soLuongTon > 0))
                            .build();

                    sanPhamChiTietRepository.save(variant);
                }
            }
        }

        return savedSanPham;
    }

    @Override
    @Transactional
    public SanPham saveWithCustomVariants(SanPham sanPham,
                                          List<Integer> listMauSacId,
                                          List<Integer> listKichThuocId,
                                          List<BigDecimal> listGiaBan,
                                          List<BigDecimal> listGiaBanBanDau,
                                          List<Integer> listSoLuongTon) {
        if (sanPham.getId() == null && sanPham.getNgayTao() == null) {
            sanPham.setNgayTao(LocalDateTime.now());
        }
        if (sanPham.getTrangThai() == null) {
            sanPham.setTrangThai(true);
        }

        SanPham savedSanPham = sanPhamRepository.save(sanPham);

        if (listMauSacId != null && !listMauSacId.isEmpty()) {
            int total = listMauSacId.size();
            for (int i = 0; i < total; i++) {
                Integer msId = listMauSacId.get(i);
                Integer ktId = (listKichThuocId != null && listKichThuocId.size() > i) ? listKichThuocId.get(i) : null;
                BigDecimal giaBan = (listGiaBan != null && listGiaBan.size() > i && listGiaBan.get(i) != null) ? listGiaBan.get(i) : BigDecimal.ZERO;
                BigDecimal giaGoc = (listGiaBanBanDau != null && listGiaBanBanDau.size() > i && listGiaBanBanDau.get(i) != null) ? listGiaBanBanDau.get(i) : giaBan;
                Integer soLuong = (listSoLuongTon != null && listSoLuongTon.size() > i && listSoLuongTon.get(i) != null) ? listSoLuongTon.get(i) : 0;

                MauSac ms = (msId != null) ? mauSacRepository.findById(msId).orElse(null) : null;
                KichThuoc kt = (ktId != null) ? kichThuocRepository.findById(ktId).orElse(null) : null;
                if (ms == null || kt == null) continue;

                String sku = buildSafeVariantSku(
                        savedSanPham.getMaSanPham(),
                        kt.getTenKichThuoc(),
                        ms.getTenMauSac(),
                        i + 1);

                boolean status = Boolean.TRUE.equals(savedSanPham.getTrangThai()) && (soLuong > 0);

                SanPhamChiTiet variant = SanPhamChiTiet.builder()
                        .sanPham(savedSanPham)
                        .mauSac(ms)
                        .kichThuoc(kt)
                        .maSanPhamChiTiet(sku)
                        .giaBan(giaBan)
                        .giaBanBanDau(giaGoc)
                        .soLuongTon(soLuong)
                        .trangThai(status)
                        .build();

                sanPhamChiTietRepository.save(variant);
            }
        }

        return savedSanPham;
    }

    /**
     * Tạo mã SKU biến thể an toàn <= 50 ký tự (giới hạn cột ma_san_pham_chi_tiet)
     * bằng cách chuẩn hóa bỏ dấu và giữ hậu tố -NNN duy nhất cho từng biến thể.
     */
    private String buildSafeVariantSku(String maSanPham, String tenKichThuoc, String tenMauSac, int index) {
        String p = sanitizeSkuPart(maSanPham);
        String k = sanitizeSkuPart(tenKichThuoc);
        String m = sanitizeSkuPart(tenMauSac);
        String suffix = String.format("-%03d", index);
        String body = p + "-" + k + "-" + m;
        int maxBodyLen = 50 - suffix.length();
        if (body.length() > maxBodyLen) {
            body = body.substring(0, maxBodyLen);
            if (body.endsWith("-")) {
                body = body.substring(0, body.length() - 1);
            }
        }
        return body + suffix;
    }

    private String sanitizeSkuPart(String raw) {
        if (raw == null) return "";
        String normalized = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
        return normalized.replaceAll("[^a-zA-Z0-9_-]", "");
    }
}
