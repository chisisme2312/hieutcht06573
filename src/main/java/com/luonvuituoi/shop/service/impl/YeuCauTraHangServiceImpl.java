package com.luonvuituoi.shop.service.impl;

import com.luonvuituoi.shop.constant.TrangThaiDonHang;
import com.luonvuituoi.shop.entity.HoaDon;
import com.luonvuituoi.shop.entity.HoaDonChiTiet;
import com.luonvuituoi.shop.entity.YeuCauTraHang;
import com.luonvuituoi.shop.entity.YeuCauTraHangAnh;
import com.luonvuituoi.shop.repository.*;
import com.luonvuituoi.shop.service.FileStorageService;
import com.luonvuituoi.shop.service.YeuCauTraHangService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class YeuCauTraHangServiceImpl implements YeuCauTraHangService {

    public static final Set<String> VALID_REASONS = Set.of("HANG_LOI", "SAI_HANG", "CHUA_NHAN_HANG", "KHAC");
    public static final Set<String> CLOSED_STATUSES = Set.of("DA_HOAN_TIEN", "DA_GUI_LAI", "DA_TU_CHOI");

    private final YeuCauTraHangRepository yeuCauTraHangRepository;
    private final YeuCauTraHangAnhRepository yeuCauTraHangAnhRepository;
    private final HoaDonRepository hoaDonRepository;
    private final HoaDonChiTietRepository hoaDonChiTietRepository;
    private final SanPhamChiTietRepository sanPhamChiTietRepository;
    private final FileStorageService fileStorageService;

    /**
     * Kiểm tra điều kiện: đơn ONLINE, đang "Đang giao hàng" HOẶC "Đã hoàn thành" trong 7 ngày,
     * và chưa từng có yêu cầu trả hàng trước đó.
     */
    @Override
    public boolean isEligibleForReturn(HoaDon hd, boolean alreadyRequested) {
        if (hd == null || alreadyRequested || Boolean.TRUE.equals(hd.getHinhThucMuaHang())) {
            return false;
        }
        if (TrangThaiDonHang.DANG_GIAO_HANG.equalsIgnoreCase(hd.getTrangThai())) {
            return true;
        }
        if (TrangThaiDonHang.DA_HOAN_THANH.equalsIgnoreCase(hd.getTrangThai())) {
            LocalDateTime ref = hd.getNgayHoanThanh() != null ? hd.getNgayHoanThanh() : hd.getNgayTao();
            if (ref == null) return false;
            return !LocalDateTime.now().isAfter(ref.plusDays(7));
        }
        return false;
    }

    @Override
    @Transactional(readOnly = true)
    public HoaDon getEligibleOrderForCustomer(Integer orderId, Integer khachHangId) {
        HoaDon hd = hoaDonRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng!"));
        if (hd.getKhachHang() == null || !hd.getKhachHang().getId().equals(khachHangId)) {
            throw new SecurityException("Bạn không có quyền thao tác trên đơn hàng của người khác!");
        }
        boolean already = yeuCauTraHangRepository.existsByHoaDonId(orderId);
        if (already) {
            throw new IllegalStateException("Đơn hàng này đã có yêu cầu trả hàng / hoàn tiền trước đó!");
        }
        if (!isEligibleForReturn(hd, false)) {
            throw new IllegalStateException("Đơn hàng không đủ điều kiện gửi yêu cầu trả hàng / hoàn tiền!");
        }
        return hd;
    }

    /**
     * Khách hàng gửi yêu cầu trả hàng / hoàn tiền trong 1 transaction.
     * Lưu ảnh bằng chứng vào uploads/tra-hang/ và cập nhật trạng thái đơn sang YEU_CAU_TRA_HANG.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public YeuCauTraHang submitReturnRequest(Integer orderId, Integer khachHangId, String lyDo, String moTa, List<MultipartFile> anhFiles) {
        HoaDon hd = getEligibleOrderForCustomer(orderId, khachHangId);

        String reason = lyDo != null ? lyDo.trim().toUpperCase(Locale.ROOT) : "";
        if (!VALID_REASONS.contains(reason)) {
            throw new IllegalArgumentException("Lý do trả hàng không hợp lệ!");
        }
        if ("CHUA_NHAN_HANG".equals(reason) && !TrangThaiDonHang.DANG_GIAO_HANG.equalsIgnoreCase(hd.getTrangThai())) {
            throw new IllegalArgumentException("Lý do 'Chưa nhận được hàng' chỉ áp dụng khi đơn đang giao hàng!");
        }

        String cleanDesc = moTa != null ? moTa.trim() : "";
        if (("HANG_LOI".equals(reason) || "SAI_HANG".equals(reason) || "KHAC".equals(reason)) && cleanDesc.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập mô tả chi tiết cho lý do đã chọn!");
        }
        if (cleanDesc.length() > 1000) {
            throw new IllegalArgumentException("Mô tả chi tiết không được vượt quá 1000 ký tự!");
        }

        List<MultipartFile> nonEmptyFiles = anhFiles == null ? List.of() : anhFiles.stream()
                .filter(f -> f != null && !f.isEmpty())
                .toList();
        if (("HANG_LOI".equals(reason) || "SAI_HANG".equals(reason)) && nonEmptyFiles.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng tải lên ít nhất 1 ảnh bằng chứng cho lý do hàng lỗi / giao sai!");
        }

        List<String> uploadedUrls = new ArrayList<>();
        try {
            uploadedUrls = fileStorageService.storeImages(nonEmptyFiles, "tra-hang", 5);

            String trangThaiTruoc = hd.getTrangThai();
            String maYc = "TH" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"))
                    + UUID.randomUUID().toString().substring(0, 3).toUpperCase(Locale.ROOT);

            YeuCauTraHang yc = YeuCauTraHang.builder()
                    .maYeuCau(maYc)
                    .hoaDon(hd)
                    .khachHang(hd.getKhachHang())
                    .lyDo(reason)
                    .moTa(cleanDesc.isEmpty() ? null : cleanDesc)
                    .trangThai("CHO_DUYET")
                    .trangThaiDonTruoc(trangThaiTruoc)
                    .daNhapKho(false)
                    .ngayTao(LocalDateTime.now())
                    .build();
            YeuCauTraHang saved = yeuCauTraHangRepository.save(yc);

            if (!uploadedUrls.isEmpty()) {
                List<YeuCauTraHangAnh> anhs = uploadedUrls.stream()
                        .map(u -> YeuCauTraHangAnh.builder().yeuCau(saved).anhUrl(u).build())
                        .toList();
                yeuCauTraHangAnhRepository.saveAll(anhs);
            }

            hd.setTrangThai(TrangThaiDonHang.YEU_CAU_TRA_HANG);
            hoaDonRepository.save(hd);
            return saved;
        } catch (RuntimeException ex) {
            fileStorageService.deleteAllLocalUploads(uploadedUrls);
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<YeuCauTraHang> filterForAdmin(String trangThai, String lyDo, String keyword, int page, int size) {
        return yeuCauTraHangRepository.filterForAdmin(
                trangThai, lyDo, keyword != null ? keyword.trim() : null,
                PageRequest.of(Math.max(0, page), Math.max(1, size))
        );
    }

    @Override
    @Transactional(readOnly = true)
    public YeuCauTraHang getDetailForAdmin(Integer id) {
        return yeuCauTraHangRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy yêu cầu trả hàng!"));
    }

    @Override
    public long countPendingRequests() {
        return yeuCauTraHangRepository.countByTrangThai("CHO_DUYET");
    }

    /**
     * Admin từ chối yêu cầu: bắt buộc ghi lý do, khôi phục trạng thái đơn về trạng thái trước đó.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public YeuCauTraHang rejectRequest(Integer id, String ghiChuAdmin) {
        YeuCauTraHang yc = getOpenRequest(id);
        if (!"CHO_DUYET".equals(yc.getTrangThai())) {
            throw new IllegalStateException("Chỉ có thể từ chối yêu cầu đang ở trạng thái Chờ duyệt!");
        }
        String note = ghiChuAdmin != null ? ghiChuAdmin.trim() : "";
        if (note.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập lý do từ chối!");
        }
        yc.setTrangThai("DA_TU_CHOI");
        yc.setGhiChuAdmin(note);
        yc.setNgayXuLy(LocalDateTime.now());

        HoaDon hd = yc.getHoaDon();
        hd.setTrangThai(yc.getTrangThaiDonTruoc());
        hoaDonRepository.save(hd);
        return yeuCauTraHangRepository.save(yc);
    }

    /**
     * Admin chấp nhận hướng 2: Hoàn tiền + khách trả hàng -> chờ khách gửi hàng về.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public YeuCauTraHang acceptReturnAndRefund(Integer id, String ghiChuAdmin) {
        YeuCauTraHang yc = getOpenRequest(id);
        if (!"CHO_DUYET".equals(yc.getTrangThai())) {
            throw new IllegalStateException("Chỉ có thể chấp nhận yêu cầu đang ở trạng thái Chờ duyệt!");
        }
        yc.setTrangThai("DA_CHAP_NHAN");
        yc.setHuongXuLy("HOAN_TIEN_VA_TRA_HANG");
        yc.setGhiChuAdmin(cleanNote(ghiChuAdmin, "Shop đã chấp nhận yêu cầu. Vui lòng gửi hàng hoàn về địa chỉ cửa hàng."));
        yc.setNgayXuLy(LocalDateTime.now());
        return yeuCauTraHangRepository.save(yc);
    }

    /**
     * Admin xác nhận đã nhận lại hàng hoàn: có thể tick nhập lại kho (chặn cộng 2 lần qua cờ daNhapKho).
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public YeuCauTraHang confirmGoodsReceived(Integer id, boolean nhapLaiKho, String ghiChuAdmin) {
        YeuCauTraHang yc = getOpenRequest(id);
        if (!"DA_CHAP_NHAN".equals(yc.getTrangThai()) || !"HOAN_TIEN_VA_TRA_HANG".equals(yc.getHuongXuLy())) {
            throw new IllegalStateException("Trạng thái yêu cầu không hợp lệ để xác nhận đã nhận lại hàng!");
        }

        if (nhapLaiKho && !Boolean.TRUE.equals(yc.getDaNhapKho())) {
            List<HoaDonChiTiet> items = hoaDonChiTietRepository.findByHoaDonId(yc.getHoaDon().getId());
            for (HoaDonChiTiet item : items) {
                if (item.getSanPhamChiTiet() != null && item.getSoLuong() != null && item.getSoLuong() > 0) {
                    Integer spctId = item.getSanPhamChiTiet().getId();
                    sanPhamChiTietRepository.hoanTonKhoAtomic(spctId, item.getSoLuong());
                    sanPhamChiTietRepository.capNhatConHang(spctId);
                }
            }
            yc.setDaNhapKho(true);
        }

        yc.setTrangThai("DA_NHAN_LAI_HANG");
        if (ghiChuAdmin != null && !ghiChuAdmin.trim().isEmpty()) {
            yc.setGhiChuAdmin(ghiChuAdmin.trim());
        }
        yc.setNgayXuLy(LocalDateTime.now());
        return yeuCauTraHangRepository.save(yc);
    }

    /**
     * Admin ghi nhận đã hoàn tiền (chỉ ghi nhận số tiền & trạng thái, không tích hợp cổng thanh toán).
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public YeuCauTraHang completeRefund(Integer id, BigDecimal soTienHoan, String ghiChuAdmin, boolean withoutReturn) {
        YeuCauTraHang yc = getOpenRequest(id);
        if (withoutReturn) {
            if (!"CHO_DUYET".equals(yc.getTrangThai())) {
                throw new IllegalStateException("Chỉ xử lý hoàn tiền không trả hàng từ trạng thái Chờ duyệt!");
            }
            yc.setHuongXuLy("HOAN_TIEN_KHONG_TRA_HANG");
        } else {
            if (!"DA_NHAN_LAI_HANG".equals(yc.getTrangThai())) {
                throw new IllegalStateException("Phải xác nhận đã nhận lại hàng trước khi hoàn tiền!");
            }
        }

        HoaDon hd = yc.getHoaDon();
        BigDecimal maxRefund = hd.getTongTien() != null ? hd.getTongTien() : BigDecimal.ZERO;
        BigDecimal refundAmt = soTienHoan != null ? soTienHoan : maxRefund;
        if (refundAmt.compareTo(BigDecimal.ZERO) < 0 || refundAmt.compareTo(maxRefund) > 0) {
            throw new IllegalArgumentException("Số tiền hoàn phải từ 0đ đến tối đa tổng tiền đơn hàng!");
        }

        yc.setSoTienHoan(refundAmt);
        yc.setTrangThai("DA_HOAN_TIEN");
        yc.setGhiChuAdmin(cleanNote(ghiChuAdmin, "Shop đã hoàn tiền cho đơn hàng."));
        yc.setNgayXuLy(LocalDateTime.now());

        hd.setTrangThai(TrangThaiDonHang.DA_HOAN_TIEN);
        hoaDonRepository.save(hd);
        return yeuCauTraHangRepository.save(yc);
    }

    /**
     * Admin chọn gửi lại hàng mới: chuyển yêu cầu sang DA_GUI_LAI và đơn hàng quay lại "Đang giao hàng".
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public YeuCauTraHang resendNewGoods(Integer id, String ghiChuAdmin) {
        YeuCauTraHang yc = getOpenRequest(id);
        if (!"CHO_DUYET".equals(yc.getTrangThai())) {
            throw new IllegalStateException("Chỉ có thể chọn gửi lại hàng mới khi yêu cầu đang Chờ duyệt!");
        }
        yc.setHuongXuLy("GUI_LAI_HANG");
        yc.setTrangThai("DA_GUI_LAI");
        yc.setGhiChuAdmin(cleanNote(ghiChuAdmin, "Shop đã gửi bù hàng mới. Đơn hàng đang được giao lại."));
        yc.setNgayXuLy(LocalDateTime.now());

        HoaDon hd = yc.getHoaDon();
        hd.setTrangThai(TrangThaiDonHang.DANG_GIAO_HANG);
        hoaDonRepository.save(hd);
        return yeuCauTraHangRepository.save(yc);
    }

    private YeuCauTraHang getOpenRequest(Integer id) {
        YeuCauTraHang yc = getDetailForAdmin(id);
        if (CLOSED_STATUSES.contains(yc.getTrangThai())) {
            throw new IllegalStateException("Yêu cầu này đã được đóng và xử lý xong!");
        }
        return yc;
    }

    private String cleanNote(String note, String fallback) {
        return (note != null && !note.trim().isEmpty()) ? note.trim() : fallback;
    }
}
