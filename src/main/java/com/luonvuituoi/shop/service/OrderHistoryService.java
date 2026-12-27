package com.luonvuituoi.shop.service;

import com.luonvuituoi.shop.constant.TrangThaiDonHang;
import com.luonvuituoi.shop.dto.OrderHistoryDto;
import com.luonvuituoi.shop.entity.Anh;
import com.luonvuituoi.shop.entity.GiamGia;
import com.luonvuituoi.shop.entity.HoaDon;
import com.luonvuituoi.shop.entity.HoaDonChiTiet;
import com.luonvuituoi.shop.entity.PhieuTraHang;
import com.luonvuituoi.shop.entity.YeuCauTraHang;
import com.luonvuituoi.shop.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderHistoryService {

    private static final String DEFAULT_IMG = "https://images.unsplash.com/photo-1521572267360-ee0c2909d518?w=300";

    private final HoaDonRepository hoaDonRepository;
    private final HoaDonChiTietRepository hoaDonChiTietRepository;
    private final AnhRepository anhRepository;
    private final SanPhamChiTietRepository sanPhamChiTietRepository;
    private final GiamGiaRepository giamGiaRepository;
    private final DanhGiaRepository danhGiaRepository;
    private final YeuCauTraHangRepository yeuCauTraHangRepository;
    private final YeuCauTraHangService yeuCauTraHangService;
    private final PhieuTraHangRepository phieuTraHangRepository;
    private final TraHangService traHangService;

    public String mapTabKeyToDbStatus(String tabKey) {
        if (tabKey == null || tabKey.isBlank() || "tat-ca".equalsIgnoreCase(tabKey.trim())) {
            return null;
        }
        return switch (tabKey.trim().toLowerCase(Locale.ROOT)) {
            case "cho-xac-nhan" -> "Chờ xác nhận";
            case "dang-giao", "dang-giao-hang" -> "Đang giao hàng";
            case "da-hoan-thanh" -> "Đã hoàn thành";
            case "da-huy" -> "Đã hủy";
            default -> null;
        };
    }

    public Map<String, Long> getStatusCountsForCustomer(Integer khachHangId) {
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("tat-ca", 0L);
        counts.put("cho-xac-nhan", 0L);
        counts.put("dang-giao", 0L);
        counts.put("da-hoan-thanh", 0L);
        counts.put("da-huy", 0L);
        counts.put("tra-hang", 0L);

        long total = 0L;
        List<Object[]> rows = hoaDonRepository.countByTrangThaiForKhachHang(khachHangId);
        for (Object[] row : rows) {
            String status = row[0] != null ? row[0].toString() : "";
            long count = row[1] instanceof Number ? ((Number) row[1]).longValue() : 0L;
            total += count;
            if ("Chờ xác nhận".equalsIgnoreCase(status)) {
                counts.put("cho-xac-nhan", counts.get("cho-xac-nhan") + count);
            } else if ("Đang giao hàng".equalsIgnoreCase(status)) {
                counts.put("dang-giao", counts.get("dang-giao") + count);
            } else if ("Đã hoàn thành".equalsIgnoreCase(status)) {
                counts.put("da-hoan-thanh", counts.get("da-hoan-thanh") + count);
            } else if ("Đã hủy".equalsIgnoreCase(status)) {
                counts.put("da-huy", counts.get("da-huy") + count);
            } else if (TrangThaiDonHang.YEU_CAU_TRA_HANG.equalsIgnoreCase(status)
                    || TrangThaiDonHang.DA_HOAN_TIEN.equalsIgnoreCase(status)) {
                counts.put("tra-hang", counts.get("tra-hang") + count);
            }
        }
        counts.put("tat-ca", total);
        return counts;
    }

    /**
     * Tải lịch sử đơn hàng theo trang + tab trạng thái bằng batch query (không N+1, không tích Descartes).
     */
    @Transactional(readOnly = true)
    public Page<OrderHistoryDto> getCustomerOrderHistory(Integer khachHangId, String tabKey, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size));
        boolean isReturnTab = tabKey != null && "tra-hang".equalsIgnoreCase(tabKey.trim());
        String dbStatus = mapTabKeyToDbStatus(tabKey);

        Page<HoaDon> hdPage;
        if (isReturnTab) {
            hdPage = hoaDonRepository.findByKhachHangIdAndTrangThaiInOrderByNgayTaoDesc(
                    khachHangId,
                    List.of(TrangThaiDonHang.YEU_CAU_TRA_HANG, TrangThaiDonHang.DA_HOAN_TIEN),
                    pageable);
        } else if (dbStatus == null) {
            hdPage = hoaDonRepository.findByKhachHangIdOrderByNgayTaoDesc(khachHangId, pageable);
        } else {
            hdPage = hoaDonRepository.findByKhachHangIdAndTrangThaiOrderByNgayTaoDesc(khachHangId, dbStatus, pageable);
        }

        List<HoaDon> orders = hdPage.getContent();
        if (orders.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, hdPage.getTotalElements());
        }

        List<Integer> orderIds = orders.stream().map(HoaDon::getId).toList();
        List<HoaDonChiTiet> allItems = hoaDonChiTietRepository.findByHoaDonIdInWithDetails(orderIds);
        Map<Integer, YeuCauTraHang> returnByOrderId = new HashMap<>();
        for (YeuCauTraHang yc : yeuCauTraHangRepository.findByHoaDonIdInOrderByIdDesc(orderIds)) {
            if (yc.getHoaDon() != null) {
                returnByOrderId.putIfAbsent(yc.getHoaDon().getId(), yc);
            }
        }
        Map<Integer, PhieuTraHang> phieuByOrderId = new HashMap<>();
        for (PhieuTraHang p : phieuTraHangRepository.findByHoaDonIdInOrderByNgayTaoDesc(orderIds)) {
            if (p.getHoaDon() != null) {
                phieuByOrderId.putIfAbsent(p.getHoaDon().getId(), p);
            }
        }

        Set<Integer> productIds = allItems.stream()
                .map(ct -> ct.getSanPhamChiTiet() != null && ct.getSanPhamChiTiet().getSanPham() != null
                        ? ct.getSanPhamChiTiet().getSanPham().getId() : null)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Integer, String> firstImageByProductId = new HashMap<>();
        if (!productIds.isEmpty()) {
            List<Anh> images = anhRepository.findBySanPhamIdInOrderByIdAsc(new ArrayList<>(productIds));
            for (Anh a : images) {
                if (a.getSanPham() != null && a.getAnhUrl() != null && !a.getAnhUrl().isBlank()) {
                    firstImageByProductId.putIfAbsent(a.getSanPham().getId(), a.getAnhUrl());
                }
            }
        }

        List<Integer> hdctIds = allItems.stream().map(HoaDonChiTiet::getId).toList();
        Set<Integer> reviewedHdctIds = hdctIds.isEmpty()
                ? Set.of()
                : danhGiaRepository.findReviewedHoaDonChiTietIds(hdctIds);

        Map<Integer, Boolean> orderHasUnreviewedMap = new HashMap<>();
        Map<Integer, List<OrderHistoryDto.OrderItemDto>> itemsByOrderId = new HashMap<>();
        for (HoaDonChiTiet ct : allItems) {
            if (ct.getHoaDon() == null) continue;
            if (!reviewedHdctIds.contains(ct.getId())) {
                orderHasUnreviewedMap.put(ct.getHoaDon().getId(), true);
            }
            var spct = ct.getSanPhamChiTiet();
            var sp = spct != null ? spct.getSanPham() : null;
            Integer spId = sp != null ? sp.getId() : null;
            String img = spId != null ? firstImageByProductId.getOrDefault(spId, DEFAULT_IMG) : DEFAULT_IMG;

            OrderHistoryDto.OrderItemDto itemDto = OrderHistoryDto.OrderItemDto.builder()
                    .sanPhamId(spId)
                    .tenSanPham(sp != null ? sp.getTenSanPham() : "Sản phẩm")
                    .anhUrl(img)
                    .tenMauSac(spct != null && spct.getMauSac() != null ? spct.getMauSac().getTenMauSac() : "-")
                    .tenKichThuoc(spct != null && spct.getKichThuoc() != null ? spct.getKichThuoc().getTenKichThuoc() : "-")
                    .soLuong(ct.getSoLuong() != null ? ct.getSoLuong() : 0)
                    .donGia(ct.getDonGia() != null ? ct.getDonGia() : BigDecimal.ZERO)
                    .thanhTien(ct.getThanhTien())
                    .build();

            itemsByOrderId.computeIfAbsent(ct.getHoaDon().getId(), k -> new ArrayList<>()).add(itemDto);
        }

        List<OrderHistoryDto> dtoList = new ArrayList<>(orders.size());
        for (HoaDon hd : orders) {
            BigDecimal truocGiam = hd.getTienTruocGiam() != null ? hd.getTienTruocGiam() : BigDecimal.ZERO;
            BigDecimal ship = hd.getPhiGiaoHang() != null ? hd.getPhiGiaoHang() : BigDecimal.ZERO;
            BigDecimal tong = hd.getTongTien() != null ? hd.getTongTien() : BigDecimal.ZERO;
            BigDecimal giam = truocGiam.add(ship).subtract(tong).max(BigDecimal.ZERO);

            boolean isOnline = !Boolean.TRUE.equals(hd.getHinhThucMuaHang());
            boolean isWaitingPay = TrangThaiDonHang.CHO_THANH_TOAN.equalsIgnoreCase(hd.getTrangThai());
            boolean isPending = "Chờ xác nhận".equalsIgnoreCase(hd.getTrangThai()) || isWaitingPay;
            boolean isShipping = "Đang giao hàng".equalsIgnoreCase(hd.getTrangThai());
            boolean isCompleted = "Đã hoàn thành".equalsIgnoreCase(hd.getTrangThai());
            PhieuTraHang phieu = phieuByOrderId.get(hd.getId());
            YeuCauTraHang yc = returnByOrderId.get(hd.getId());
            boolean canReturn = traHangService.hasRemainingReturnableItems(hd);

            String maYc = phieu != null ? phieu.getMaPhieu() : (yc != null ? yc.getMaYeuCau() : null);
            String ttYc = phieu != null ? phieu.getTrangThai() : (yc != null ? yc.getTrangThai() : null);
            String ldYc = phieu != null ? phieu.getLyDoChinh() : (yc != null ? yc.getLyDo() : null);
            String huongYc = phieu != null ? (Boolean.TRUE.equals(phieu.getHoanTienKhongTraHang()) ? "HOAN_TIEN_KHONG_TRA_HANG" : "HOAN_TIEN_VA_TRA_HANG") : (yc != null ? yc.getHuongXuLy() : null);
            String ghiChuAdminYc = phieu != null ? phieu.getLyDoTuChoi() : (yc != null ? yc.getGhiChuAdmin() : null);
            BigDecimal soTienHoanYc = phieu != null ? phieu.getTongTienHoanDuKien() : (yc != null ? yc.getSoTienHoan() : null);
            LocalDateTime ngayTaoYc = phieu != null ? phieu.getNgayTao() : (yc != null ? yc.getNgayTao() : null);
            LocalDateTime ngayXuLyYc = phieu != null ? phieu.getNgayCapNhat() : (yc != null ? yc.getNgayXuLy() : null);

            dtoList.add(OrderHistoryDto.builder()
                    .id(hd.getId())
                    .maHoaDon(hd.getMaHoaDon())
                    .ngayTao(hd.getNgayTao())
                    .trangThai(hd.getTrangThai())
                    .diaChiGiaoHang(DiaChiService.normalizeAddressString(hd.getDiaChiGiaoHang()))
                    .tienTruocGiam(truocGiam)
                    .phiGiaoHang(ship)
                    .tienGiam(giam)
                    .tongTien(tong)
                    .phuongThucThanhToan(hd.getPhuongThucThanhToan())
                    .daThanhToan(hd.getDaThanhToan())
                    .lyDoHuy(hd.getLyDoHuy())
                    .ngayHuy(hd.getNgayHuy())
                    .nguoiHuy(hd.getNguoiHuy())
                    .canHoanTien(hd.getCanHoanTien())
                    .ngayHoanThanh(hd.getNgayHoanThanh())
                    .coTheHuy(isOnline && isPending)
                    .coTheThanhToanQr(isOnline && isWaitingPay)
                    .coTheNhanHang(isOnline && isShipping)
                    .coTheDanhGia(isOnline && isCompleted && Boolean.TRUE.equals(orderHasUnreviewedMap.get(hd.getId())))
                    .coTheYeuCauTraHang(canReturn)
                    .phieuTraHangId(phieu != null ? phieu.getId() : null)
                    .maYeuCauTraHang(maYc)
                    .trangThaiTraHang(ttYc)
                    .lyDoTraHang(ldYc)
                    .huongXuLyTraHang(huongYc)
                    .ghiChuAdminTraHang(ghiChuAdminYc)
                    .soTienHoanTraHang(soTienHoanYc)
                    .ngayTaoTraHang(ngayTaoYc)
                    .ngayXuLyTraHang(ngayXuLyYc)
                    .items(itemsByOrderId.getOrDefault(hd.getId(), List.of()))
                    .build());
        }

        return new PageImpl<>(dtoList, pageable, hdPage.getTotalElements());
    }

    /**
     * Khách hàng tự hủy đơn ở trạng thái "Chờ xác nhận" trong 1 transaction.
     * Cập nhật có điều kiện để chống đồng thời (bấm 2 lần hoặc admin vừa duyệt).
     */
    @Transactional
    public HoaDon cancelCustomerOrder(Integer orderId, Integer khachHangId, String nguoiHuyName, String lyDo) {
        if (lyDo == null || lyDo.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn hoặc nhập lý do hủy đơn!");
        }
        String cleanReason = lyDo.trim();
        if (cleanReason.length() > 300) {
            throw new IllegalArgumentException("Lý do hủy đơn không được vượt quá 300 ký tự!");
        }

        HoaDon hd = hoaDonRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng!"));

        if (hd.getKhachHang() == null || !hd.getKhachHang().getId().equals(khachHangId)) {
            throw new SecurityException("Bạn không có quyền hủy đơn hàng của người khác!");
        }

        String curStatus = hd.getTrangThai();
        if (!"Chờ xác nhận".equalsIgnoreCase(curStatus) && !TrangThaiDonHang.CHO_THANH_TOAN.equalsIgnoreCase(curStatus)) {
            throw new IllegalStateException("Chỉ có thể hủy đơn hàng đang ở trạng thái 'Chờ thanh toán' hoặc 'Chờ xác nhận'!");
        }

        boolean needsRefund = Boolean.TRUE.equals(hd.getPhuongThucThanhToan()) && Boolean.TRUE.equals(hd.getDaThanhToan()); // Chỉ hoàn tiền khi chuyển khoản và ĐÃ thanh toán
        int updated = hoaDonRepository.cancelOrderIfPending(
                orderId, khachHangId, "Đã hủy", curStatus, cleanReason, LocalDateTime.now(), nguoiHuyName, needsRefund
        );

        if (updated == 0) {
            throw new IllegalStateException("Đơn hàng đã thay đổi trạng thái hoặc đã được hủy trước đó!");
        }

        // QUY TẮC NGHIỆP VỤ: Hủy đơn KHÔNG cộng lại tồn kho (hàng của đơn đã hủy coi như bỏ).
        // Quy tắc này KHÔNG ảnh hưởng tùy chọn 'Nhập lại kho' ở luồng Trả hàng.

        // Hoàn lại lượt dùng voucher (nếu đơn có áp dụng voucher)
        if (hd.getGiamGia() != null) {
            GiamGia gg = giamGiaRepository.findById(hd.getGiamGia().getId()).orElse(null);
            if (gg != null && gg.getSoLuong() != null) {
                gg.setSoLuong(gg.getSoLuong() + 1);
                giamGiaRepository.save(gg);
            }
        }

        return hoaDonRepository.findById(orderId).orElse(hd);
    }

    /**
     * Hàm hủy đơn dùng chung cho Admin và hệ thống.
     * QUY TẮC NGHIỆP VỤ: Hủy đơn KHÔNG cộng lại tồn kho (hàng của đơn đã hủy coi như bỏ).
     * Quy tắc này KHÔNG ảnh hưởng tùy chọn 'Nhập lại kho' ở luồng Trả hàng.
     */
    @Transactional
    public HoaDon huyDonKhongHoanKho(Integer orderId, String lyDo, String nguoiHuy) {
        HoaDon hd = hoaDonRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng!"));

        if (Boolean.TRUE.equals(hd.getHinhThucMuaHang())) {
            throw new IllegalStateException("Đơn tại quầy (POS) không hỗ trợ hủy tại màn hình đơn hàng online!");
        }

        String tt = hd.getTrangThai();
        if (!"Chờ xác nhận".equalsIgnoreCase(tt) && !"Đã xác nhận".equalsIgnoreCase(tt)) {
            throw new IllegalStateException("Chỉ được hủy đơn online khi ở trạng thái 'Chờ xác nhận' hoặc 'Đã xác nhận'!");
        }

        String cleanReason = (lyDo != null && !lyDo.isBlank()) ? lyDo.trim() : "Quản trị viên hủy đơn";
        hd.setTrangThai("Đã hủy");
        hd.setLyDoHuy(cleanReason);
        hd.setNgayHuy(LocalDateTime.now());
        hd.setNguoiHuy(nguoiHuy != null && !nguoiHuy.isBlank() ? nguoiHuy : "ADMIN");
        hd.setCanHoanTien(Boolean.TRUE.equals(hd.getPhuongThucThanhToan()) && Boolean.TRUE.equals(hd.getDaThanhToan()));

        // Hoàn lại lượt dùng voucher nếu có (KHÔNG hoàn tồn kho)
        if (hd.getGiamGia() != null) {
            GiamGia gg = giamGiaRepository.findById(hd.getGiamGia().getId()).orElse(null);
            if (gg != null && gg.getSoLuong() != null) {
                gg.setSoLuong(gg.getSoLuong() + 1);
                giamGiaRepository.save(gg);
            }
        }

        return hoaDonRepository.save(hd);
    }

    /**
     * Tự động hủy 1 đơn online quá hạn 10 phút chưa xác nhận chuyển khoản.
     */
    @Transactional
    public boolean huyDonHetHanChuyenKhoan(Integer orderId) {
        HoaDon hd = hoaDonRepository.findById(orderId).orElse(null);
        if (hd == null || Boolean.TRUE.equals(hd.getHinhThucMuaHang())
                || !TrangThaiDonHang.CHO_THANH_TOAN.equalsIgnoreCase(hd.getTrangThai())) {
            return false;
        }
        hd.setTrangThai("Đã hủy");
        hd.setLyDoHuy("Quá thời gian 10 phút chưa xác nhận chuyển khoản");
        hd.setNgayHuy(LocalDateTime.now());
        hd.setNguoiHuy("SYSTEM");
        hd.setCanHoanTien(false);
        if (hd.getGiamGia() != null) {
            GiamGia gg = giamGiaRepository.findById(hd.getGiamGia().getId()).orElse(null);
            if (gg != null && gg.getSoLuong() != null) {
                gg.setSoLuong(gg.getSoLuong() + 1);
                giamGiaRepository.save(gg);
            }
        }
        hoaDonRepository.save(hd);
        return true;
    }

    /**
     * Job chạy nền mỗi 30 giây: tự động hủy các đơn online "Chờ thanh toán" quá 10 phút.
     */
    @Scheduled(fixedDelay = 30000)
    @Transactional
    public void tuDongHuyDonChoThanhToanQuaHan() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(10);
        List<HoaDon> expired = hoaDonRepository.findByHinhThucMuaHangFalseAndTrangThaiAndNgayTaoBefore(
                TrangThaiDonHang.CHO_THANH_TOAN, cutoff
        );
        for (HoaDon hd : expired) {
            huyDonHetHanChuyenKhoan(hd.getId());
        }
    }

    /**
     * Job chạy nền mỗi 1 giờ: tự động chuyển đơn online "Đang giao hàng" quá 7 ngày sang "Đã hoàn thành"
     * nếu khách hàng không bấm xác nhận nhận hàng.
     */
    @Scheduled(fixedDelay = 3600000)
    @Transactional
    public void tuDongHoanThanhDonDangGiaoQuaHan() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(7);
        List<HoaDon> overdue = hoaDonRepository.findByHinhThucMuaHangFalseAndTrangThaiAndNgayTaoBefore(
                TrangThaiDonHang.DANG_GIAO_HANG, cutoff
        );
        for (HoaDon hd : overdue) {
            hd.setTrangThai(TrangThaiDonHang.DA_HOAN_THANH);
            hd.setNgayHoanThanh(LocalDateTime.now());
            hd.setDaThanhToan(true);
            hoaDonRepository.save(hd);
        }
    }
}
