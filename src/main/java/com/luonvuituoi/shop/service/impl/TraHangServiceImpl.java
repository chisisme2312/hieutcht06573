package com.luonvuituoi.shop.service.impl;

import com.luonvuituoi.shop.constant.TrangThaiDonHang;
import com.luonvuituoi.shop.constant.TrangThaiTraHang;
import com.luonvuituoi.shop.entity.*;
import com.luonvuituoi.shop.repository.*;
import com.luonvuituoi.shop.service.FileStorageService;
import com.luonvuituoi.shop.service.TraHangService;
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
public class TraHangServiceImpl implements TraHangService {

    private final PhieuTraHangRepository phieuTraHangRepository;
    private final ChiTietTraHangRepository chiTietTraHangRepository;
    private final BangChungTraHangRepository bangChungTraHangRepository;
    private final LichSuTraHangRepository lichSuTraHangRepository;
    private final HoanTienRepository hoanTienRepository;
    private final PhieuNhapHangHoanRepository phieuNhapHangHoanRepository;
    private final HoaDonRepository hoaDonRepository;
    private final HoaDonChiTietRepository hoaDonChiTietRepository;
    private final SanPhamChiTietRepository sanPhamChiTietRepository;
    private final NhanVienRepository nhanVienRepository;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional(readOnly = true)
    public boolean hasRemainingReturnableItems(HoaDon hd) {
        if (hd == null || Boolean.TRUE.equals(hd.getHinhThucMuaHang())) {
            return false;
        }
        boolean eligibleStatus = TrangThaiDonHang.DANG_GIAO_HANG.equalsIgnoreCase(hd.getTrangThai())
                || (TrangThaiDonHang.DA_HOAN_THANH.equalsIgnoreCase(hd.getTrangThai()) && isWithin7Days(hd))
                || TrangThaiDonHang.YEU_CAU_TRA_HANG.equalsIgnoreCase(hd.getTrangThai());
        if (!eligibleStatus) {
            return false;
        }
        List<HoaDonChiTiet> items = hoaDonChiTietRepository.findByHoaDonId(hd.getId());
        for (HoaDonChiTiet ct : items) {
            int daTra = Optional.ofNullable(chiTietTraHangRepository.sumActiveReturnedQtyByHoaDonChiTietId(ct.getId())).orElse(0);
            int bought = ct.getSoLuong() != null ? ct.getSoLuong() : 0;
            if (bought - daTra > 0) {
                return true;
            }
        }
        return false;
    }

    private boolean isWithin7Days(HoaDon hd) {
        LocalDateTime ref = hd.getNgayHoanThanh() != null ? hd.getNgayHoanThanh() : hd.getNgayTao();
        return ref != null && !LocalDateTime.now().isAfter(ref.plusDays(7));
    }

    @Override
    @Transactional(readOnly = true)
    public HoaDon getEligibleOrderForCustomer(Integer orderId, Integer khachHangId) {
        HoaDon hd = hoaDonRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng!"));
        if (hd.getKhachHang() == null || !hd.getKhachHang().getId().equals(khachHangId)) {
            throw new SecurityException("Bạn không có quyền thao tác trên đơn hàng của người khác!");
        }
        if (Boolean.TRUE.equals(hd.getHinhThucMuaHang())) {
            throw new IllegalStateException("Chỉ hỗ trợ trả hàng cho đơn mua Online!");
        }
        if (!hasRemainingReturnableItems(hd)) {
            throw new IllegalStateException("Đơn hàng không đủ điều kiện hoặc toàn bộ sản phẩm đã được yêu cầu trả hàng!");
        }
        return hd;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReturnableItemView> getReturnableItems(Integer orderId) {
        List<HoaDonChiTiet> items = hoaDonChiTietRepository.findByHoaDonIdInWithDetails(List.of(orderId));
        List<ReturnableItemView> result = new ArrayList<>();
        for (HoaDonChiTiet ct : items) {
            int bought = ct.getSoLuong() != null ? ct.getSoLuong() : 0;
            int daTra = Optional.ofNullable(chiTietTraHangRepository.sumActiveReturnedQtyByHoaDonChiTietId(ct.getId())).orElse(0);
            int conLai = Math.max(0, bought - daTra);
            result.add(new ReturnableItemView(ct, daTra, conLai));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, List<SanPhamChiTiet>> getExchangeVariantsByProduct(List<Integer> productIds) {
        Map<Integer, List<SanPhamChiTiet>> map = new HashMap<>();
        if (productIds == null || productIds.isEmpty()) return map;
        for (Integer spId : new LinkedHashSet<>(productIds)) {
            if (spId == null) continue;
            List<SanPhamChiTiet> activeVariants = sanPhamChiTietRepository.findBySanPhamId(spId).stream()
                    .filter(v -> Boolean.TRUE.equals(v.getTrangThai()) && v.getSoLuongTon() != null && v.getSoLuongTon() > 0)
                    .toList();
            map.put(spId, activeVariants);
        }
        return map;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang createReturnRequest(
            Integer orderId,
            Integer khachHangId,
            Map<Integer, Integer> itemQuantities,
            Map<Integer, Integer> exchangeVariantIds,
            String loaiYeuCau,
            String lyDoChinh,
            String moTa,
            String phuongThucHoanTien,
            String thongTinNhanTien,
            List<MultipartFile> mediaFiles) {

        HoaDon hd = getEligibleOrderForCustomer(orderId, khachHangId);

        String reqType = "DOI_HANG".equalsIgnoreCase(loaiYeuCau) ? "DOI_HANG" : "TRA_HANG_HOAN_TIEN";

        String reason = lyDoChinh != null ? lyDoChinh.trim().toUpperCase(Locale.ROOT) : "";
        if (!TrangThaiTraHang.VALID_REASONS.contains(reason)) {
            throw new IllegalArgumentException("Lý do trả/đổi hàng không hợp lệ!");
        }

        String cleanDesc = moTa != null ? moTa.trim() : "";
        if (cleanDesc.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập mô tả chi tiết tình trạng sản phẩm!");
        }
        if (cleanDesc.length() > 1000) {
            throw new IllegalArgumentException("Mô tả chi tiết không được vượt quá 1000 ký tự!");
        }

        String refundMethod = "DOI_HANG".equals(reqType)
                ? "DOI_HANG"
                : (phuongThucHoanTien != null ? phuongThucHoanTien.trim().toUpperCase(Locale.ROOT) : "");
        if (!TrangThaiTraHang.VALID_REFUND_METHODS.contains(refundMethod)) {
            throw new IllegalArgumentException("Phương thức hoàn tiền không hợp lệ!");
        }
        String cleanRefundInfo = thongTinNhanTien != null ? thongTinNhanTien.trim() : "";
        if (("CHUYEN_KHOAN".equals(refundMethod) || "VI_DIEN_TU".equals(refundMethod)) && cleanRefundInfo.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập thông tin tài khoản / ví nhận tiền hoàn!");
        }
        if (cleanRefundInfo.length() > 300) {
            throw new IllegalArgumentException("Thông tin nhận tiền không được vượt quá 300 ký tự!");
        }

        if (itemQuantities == null || itemQuantities.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 sản phẩm muốn trả!");
        }

        List<HoaDonChiTiet> orderItems = hoaDonChiTietRepository.findByHoaDonIdInWithDetails(List.of(orderId));
        Map<Integer, HoaDonChiTiet> orderItemMap = new HashMap<>();
        for (HoaDonChiTiet ct : orderItems) {
            orderItemMap.put(ct.getId(), ct);
        }

        List<ChiTietTraHang> selectedItems = new ArrayList<>();
        BigDecimal totalRefundExpected = BigDecimal.ZERO;

        // Tiền hàng thực trả = Tổng thanh toán - Phí giao hàng (không hoàn tiền ship và không hoàn phần được giảm bởi voucher)
        BigDecimal phiShip = hd.getPhiGiaoHang() != null ? hd.getPhiGiaoHang() : BigDecimal.ZERO;
        BigDecimal tongThanhToan = hd.getTongTien() != null ? hd.getTongTien() : BigDecimal.ZERO;
        BigDecimal tienHangThucTra = tongThanhToan.subtract(phiShip).max(BigDecimal.ZERO);
        BigDecimal tienTruocGiam = hd.getTienTruocGiam() != null ? hd.getTienTruocGiam() : BigDecimal.ZERO;
        boolean hasDiscountProration = tienTruocGiam.compareTo(BigDecimal.ZERO) > 0
                && tienHangThucTra.compareTo(tienTruocGiam) < 0;

        for (Map.Entry<Integer, Integer> entry : itemQuantities.entrySet()) {
            Integer hdctId = entry.getKey();
            Integer qty = entry.getValue();
            if (qty == null || qty <= 0) continue;

            HoaDonChiTiet hdct = orderItemMap.get(hdctId);
            if (hdct == null) {
                throw new IllegalArgumentException("Sản phẩm được chọn không thuộc đơn hàng này!");
            }
            int bought = hdct.getSoLuong() != null ? hdct.getSoLuong() : 0;
            int daTra = Optional.ofNullable(chiTietTraHangRepository.sumActiveReturnedQtyByHoaDonChiTietId(hdctId)).orElse(0);
            int conLai = bought - daTra;
            if (conLai <= 0) {
                throw new IllegalStateException("Sản phẩm [" + hdct.getSanPhamChiTiet().getSanPham().getTenSanPham()
                        + "] đã được yêu cầu trả hàng trước đó, không thể trả trùng lặp!");
            }
            if (qty > conLai) {
                throw new IllegalArgumentException("Số lượng trả vượt quá số lượng còn có thể trả (" + conLai + ")!");
            }

            BigDecimal donGiaGoc = hdct.getDonGia() != null ? hdct.getDonGia() : BigDecimal.ZERO;
            BigDecimal thanhTienGoc = donGiaGoc.multiply(BigDecimal.valueOf(qty));
            BigDecimal thanhTien = thanhTienGoc;
            if (hasDiscountProration) {
                thanhTien = thanhTienGoc.multiply(tienHangThucTra)
                        .divide(tienTruocGiam, 0, java.math.RoundingMode.HALF_UP);
                BigDecimal remainingCap = tienHangThucTra.subtract(totalRefundExpected).max(BigDecimal.ZERO);
                if (thanhTien.compareTo(remainingCap) > 0) {
                    thanhTien = remainingCap;
                }
            }
            BigDecimal donGia = qty > 0
                    ? thanhTien.divide(BigDecimal.valueOf(qty), 0, java.math.RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            totalRefundExpected = totalRefundExpected.add(thanhTien);

            SanPhamChiTiet targetVariant = null;
            if ("DOI_HANG".equals(reqType) && exchangeVariantIds != null && exchangeVariantIds.get(hdctId) != null) {
                Integer exId = exchangeVariantIds.get(hdctId);
                targetVariant = sanPhamChiTietRepository.findById(exId).orElse(null);
            }
            if (targetVariant == null && "DOI_HANG".equals(reqType)) {
                targetVariant = hdct.getSanPhamChiTiet();
            }

            selectedItems.add(ChiTietTraHang.builder()
                    .hoaDonChiTiet(hdct)
                    .sanPhamChiTiet(hdct.getSanPhamChiTiet())
                    .sanPhamChiTietDoi(targetVariant)
                    .soLuongTra(qty)
                    .donGiaHoan(donGia)
                    .thanhTienHoan(thanhTien)
                    .tinhTrangKiemTra("CHUA_KIEM_TRA")
                    .duDieuKienHoanTien(false)
                    .nhapLaiKho(false)
                    .build());
        }

        if (selectedItems.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 sản phẩm với số lượng lớn hơn 0!");
        }

        List<MultipartFile> nonEmptyMedia = mediaFiles == null ? List.of() : mediaFiles.stream()
                .filter(f -> f != null && !f.isEmpty())
                .toList();
        if (nonEmptyMedia.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng tải lên ít nhất 1 hình ảnh hoặc video làm bằng chứng!");
        }

        List<FileStorageService.MediaUploadResult> uploaded = new ArrayList<>();
        try {
            uploaded = fileStorageService.storeMediaFiles(nonEmptyMedia, "tra-hang", 6);
            LocalDateTime now = LocalDateTime.now();
            String maPhieu = "PTH" + now.format(DateTimeFormatter.ofPattern("yyMMddHHmmss"))
                    + UUID.randomUUID().toString().substring(0, 3).toUpperCase(Locale.ROOT);

            PhieuTraHang phieu = PhieuTraHang.builder()
                    .maPhieu(maPhieu)
                    .hoaDon(hd)
                    .khachHang(hd.getKhachHang())
                    .trangThai(TrangThaiTraHang.CHO_XAC_NHAN)
                    .loaiYeuCau(reqType)
                    .lyDoChinh(reason)
                    .moTa(cleanDesc)
                    .hoanTienKhongTraHang(false)
                    .phuongThucHoanTien(refundMethod)
                    .thongTinNhanTien(cleanRefundInfo.isEmpty() ? null : cleanRefundInfo)
                    .tongTienHoanDuKien(totalRefundExpected)
                    .ngayTao(now)
                    .ngayCapNhat(now)
                    .build();
            phieu = phieuTraHangRepository.save(phieu);

            for (ChiTietTraHang ct : selectedItems) {
                ct.setPhieuTraHang(phieu);
                chiTietTraHangRepository.save(ct);
            }

            for (FileStorageService.MediaUploadResult m : uploaded) {
                bangChungTraHangRepository.save(BangChungTraHang.builder()
                        .phieuTraHang(phieu)
                        .loaiFile(m.loaiFile())
                        .duongDanUrl(m.url())
                        .ngayTao(now)
                        .build());
            }

            lichSuTraHangRepository.save(LichSuTraHang.builder()
                    .phieuTraHang(phieu)
                    .trangThaiTu(null)
                    .trangThaiDen(TrangThaiTraHang.CHO_XAC_NHAN)
                    .hanhDong("Khách hàng gửi yêu cầu trả hàng / hoàn tiền")
                    .ghiChu("Lý do: " + TrangThaiTraHang.reasonLabel(reason) + " | " + cleanDesc)
                    .nguoiThucHien(hd.getKhachHang().getHoTen() + " (Khách hàng)")
                    .khachHang(hd.getKhachHang())
                    .ngayThucHien(now)
                    .build());

            hd.setTrangThai(TrangThaiDonHang.YEU_CAU_TRA_HANG);
            hoaDonRepository.save(hd);

            return phieu;
        } catch (RuntimeException ex) {
            fileStorageService.deleteAllLocalUploads(uploaded.stream().map(FileStorageService.MediaUploadResult::url).toList());
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PhieuTraHang> getCustomerReturnRequests(Integer khachHangId, String trangThai, int page, int size) {
        page = Math.max(0, page);
        size = Math.min(50, Math.max(1, size));
        PageRequest pageable = PageRequest.of(page, size);
        if (trangThai != null && !trangThai.isBlank()) {
            return phieuTraHangRepository.findByKhachHangIdAndTrangThaiOrderByNgayTaoDesc(khachHangId, trangThai.trim(), pageable);
        }
        return phieuTraHangRepository.findByKhachHangIdOrderByNgayTaoDesc(khachHangId, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public PhieuTraHang getDetailForCustomer(Integer phieuId, Integer khachHangId) {
        PhieuTraHang phieu = phieuTraHangRepository.findById(phieuId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu trả hàng!"));
        if (phieu.getKhachHang() == null || !phieu.getKhachHang().getId().equals(khachHangId)) {
            throw new SecurityException("Bạn không có quyền xem phiếu trả hàng của người khác!");
        }
        initializeDetailCollections(phieu);
        return phieu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang khachGuiHang(Integer phieuId, Integer khachHangId, String donViVanChuyen, String maVanDon, String ghiChu) {
        PhieuTraHang phieu = phieuTraHangRepository.findById(phieuId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu trả hàng!"));
        if (phieu.getKhachHang() == null || !phieu.getKhachHang().getId().equals(khachHangId)) {
            throw new SecurityException("Bạn không có quyền thao tác trên phiếu trả hàng của người khác!");
        }
        requireTransition(phieu, TrangThaiTraHang.DANG_VAN_CHUYEN, false);

        String dvvc = donViVanChuyen != null ? donViVanChuyen.trim() : "";
        String mvd = maVanDon != null ? maVanDon.trim() : "";
        if (dvvc.isEmpty() || mvd.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập đơn vị vận chuyển và mã vận đơn!");
        }

        String from = phieu.getTrangThai();
        LocalDateTime now = LocalDateTime.now();
        phieu.setDonViVanChuyen(dvvc);
        phieu.setMaVanDon(mvd);
        phieu.setTrangThai(TrangThaiTraHang.DANG_VAN_CHUYEN);
        phieu.setNgayCapNhat(now);
        phieuTraHangRepository.save(phieu);

        logCustomerHistory(phieu, from, TrangThaiTraHang.DANG_VAN_CHUYEN,
                "Khách hàng đã gửi hàng hoàn cho đơn vị vận chuyển",
                "ĐVVC: " + dvvc + " | Mã vận đơn: " + mvd + (ghiChu != null && !ghiChu.isBlank() ? " | " + ghiChu.trim() : ""));
        return phieu;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PhieuTraHang> filterForAdmin(String trangThai, String lyDo, String keyword, int page, int size) {
        page = Math.max(0, page);
        size = Math.min(100, Math.max(1, size));
        return phieuTraHangRepository.filterForAdmin(
                trangThai != null && !trangThai.isBlank() ? trangThai.trim() : null,
                lyDo != null && !lyDo.isBlank() ? lyDo.trim() : null,
                keyword != null && !keyword.isBlank() ? keyword.trim() : null,
                PageRequest.of(page, size)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PhieuTraHang getDetailForAdmin(Integer phieuId) {
        PhieuTraHang phieu = phieuTraHangRepository.findById(phieuId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu trả hàng!"));
        initializeDetailCollections(phieu);
        return phieu;
    }

    @Override
    @Transactional(readOnly = true)
    public long countPendingForAdmin() {
        return phieuTraHangRepository.countByTrangThaiIn(List.of(
                TrangThaiTraHang.CHO_XAC_NHAN,
                TrangThaiTraHang.CHO_DUYET,
                TrangThaiTraHang.DA_NHAN_HANG,
                TrangThaiTraHang.DANG_KIEM_TRA,
                TrangThaiTraHang.CHO_HOAN_TIEN
        ));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang tiepNhanYeuCau(Integer phieuId, NhanVien nhanVien, String ghiChu) {
        PhieuTraHang phieu = getOrThrow(phieuId);
        requireTransition(phieu, TrangThaiTraHang.CHO_DUYET, false);

        String from = phieu.getTrangThai();
        LocalDateTime now = LocalDateTime.now();
        phieu.setTrangThai(TrangThaiTraHang.CHO_DUYET);
        phieu.setNgayCapNhat(now);
        phieuTraHangRepository.save(phieu);

        logStaffHistory(phieu, nhanVien, from, TrangThaiTraHang.CHO_DUYET,
                "Nhân viên tiếp nhận yêu cầu để kiểm tra xét duyệt", ghiChu);
        return phieu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang duyetYeuCau(Integer phieuId, NhanVien nhanVien, boolean hoanTienKhongTraHang, String ghiChu) {
        PhieuTraHang phieu = getOrThrow(phieuId);
        NhanVien managedNv = resolveManagedStaff(nhanVien);

        if (hoanTienKhongTraHang) {
            String role = managedNv != null && managedNv.getVaiTro() != null ? managedNv.getVaiTro().getTenVaiTro() : "";
            if (!"ADMIN".equalsIgnoreCase(role)) {
                throw new SecurityException("Chỉ Quản trị viên (ADMIN) mới có quyền phê duyệt hoàn tiền không cần trả hàng!");
            }
            requireTransition(phieu, TrangThaiTraHang.CHO_HOAN_TIEN, true);

            String from = phieu.getTrangThai();
            LocalDateTime now = LocalDateTime.now();
            phieu.setNhanVienDuyet(nhanVien);
            phieu.setHoanTienKhongTraHang(true);
            phieu.setTrangThai(TrangThaiTraHang.CHO_HOAN_TIEN);
            phieu.setNgayCapNhat(now);
            phieuTraHangRepository.save(phieu);

            List<ChiTietTraHang> items = chiTietTraHangRepository.findByPhieuTraHangIdOrderByIdAsc(phieuId);
            for (ChiTietTraHang ct : items) {
                ct.setDuDieuKienHoanTien(true);
                ct.setNhapLaiKho(false);
                ct.setTinhTrangKiemTra("HOAN_KHONG_TRA_HANG");
                chiTietTraHangRepository.save(ct);
            }

            createHoanTienIfAbsent(phieu, phieu.getTongTienHoanDuKien(), nhanVien, now,
                    "Phê duyệt hoàn tiền không cần trả hàng");

            logStaffHistory(phieu, nhanVien, from, TrangThaiTraHang.CHO_HOAN_TIEN,
                    "Quản trị viên phê duyệt hoàn tiền không cần trả hàng", ghiChu);
            return phieu;
        }

        requireTransition(phieu, TrangThaiTraHang.DA_CHAP_NHAN, false);
        String from = phieu.getTrangThai();
        LocalDateTime now = LocalDateTime.now();
        phieu.setNhanVienDuyet(nhanVien);
        phieu.setHoanTienKhongTraHang(false);
        phieu.setTrangThai(TrangThaiTraHang.DA_CHAP_NHAN);
        phieu.setNgayCapNhat(now);
        phieuTraHangRepository.save(phieu);

        logStaffHistory(phieu, nhanVien, from, TrangThaiTraHang.DA_CHAP_NHAN,
                "Nhân viên chấp nhận yêu cầu trả hàng", ghiChu);
        return phieu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang tuChoiYeuCau(Integer phieuId, NhanVien nhanVien, String lyDoTuChoi) {
        PhieuTraHang phieu = getOrThrow(phieuId);
        requireTransition(phieu, TrangThaiTraHang.TU_CHOI, false);

        String reason = lyDoTuChoi != null ? lyDoTuChoi.trim() : "";
        if (reason.isEmpty()) {
            throw new IllegalArgumentException("Bắt buộc nhập lý do cụ thể khi từ chối yêu cầu!");
        }
        if (reason.length() > 500) {
            throw new IllegalArgumentException("Lý do từ chối không được vượt quá 500 ký tự!");
        }

        String from = phieu.getTrangThai();
        LocalDateTime now = LocalDateTime.now();
        phieu.setNhanVienDuyet(nhanVien);
        phieu.setLyDoTuChoi(reason);
        phieu.setTrangThai(TrangThaiTraHang.TU_CHOI);
        phieu.setNgayCapNhat(now);
        phieuTraHangRepository.save(phieu);

        // Khôi phục trạng thái đơn hàng nếu không còn phiếu trả hàng nào đang xử lý
        HoaDon hd = phieu.getHoaDon();
        List<PhieuTraHang> sibling = phieuTraHangRepository.findByHoaDonIdOrderByNgayTaoDesc(hd.getId());
        boolean hasOtherActive = sibling.stream()
                .anyMatch(p -> !p.getId().equals(phieuId)
                        && !TrangThaiTraHang.TU_CHOI.equals(p.getTrangThai())
                        && !TrangThaiTraHang.DA_HOAN_TIEN.equals(p.getTrangThai()));
        if (!hasOtherActive && TrangThaiDonHang.YEU_CAU_TRA_HANG.equalsIgnoreCase(hd.getTrangThai())) {
            hd.setTrangThai(hd.getNgayHoanThanh() != null ? TrangThaiDonHang.DA_HOAN_THANH : TrangThaiDonHang.DANG_GIAO_HANG);
            hoaDonRepository.save(hd);
        }

        logStaffHistory(phieu, nhanVien, from, TrangThaiTraHang.TU_CHOI,
                "Từ chối yêu cầu trả hàng", reason);
        return phieu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang capNhatChoGuiHang(Integer phieuId, NhanVien nhanVien, String ghiChu) {
        PhieuTraHang phieu = getOrThrow(phieuId);
        requireTransition(phieu, TrangThaiTraHang.CHO_GUI_HANG, false);

        String from = phieu.getTrangThai();
        LocalDateTime now = LocalDateTime.now();
        phieu.setTrangThai(TrangThaiTraHang.CHO_GUI_HANG);
        phieu.setNgayCapNhat(now);
        phieuTraHangRepository.save(phieu);

        logStaffHistory(phieu, nhanVien, from, TrangThaiTraHang.CHO_GUI_HANG,
                "Chuyển sang Chờ khách đóng gói & gửi hàng hoàn", ghiChu);
        return phieu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang capNhatDangVanChuyen(Integer phieuId, NhanVien nhanVien, String donViVanChuyen, String maVanDon, String ghiChu) {
        PhieuTraHang phieu = getOrThrow(phieuId);
        requireTransition(phieu, TrangThaiTraHang.DANG_VAN_CHUYEN, false);

        String dvvc = donViVanChuyen != null ? donViVanChuyen.trim() : "";
        String mvd = maVanDon != null ? maVanDon.trim() : "";
        if (dvvc.isEmpty() || mvd.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập đơn vị vận chuyển và mã vận đơn!");
        }

        String from = phieu.getTrangThai();
        LocalDateTime now = LocalDateTime.now();
        phieu.setDonViVanChuyen(dvvc);
        phieu.setMaVanDon(mvd);
        phieu.setTrangThai(TrangThaiTraHang.DANG_VAN_CHUYEN);
        phieu.setNgayCapNhat(now);
        phieuTraHangRepository.save(phieu);

        logStaffHistory(phieu, nhanVien, from, TrangThaiTraHang.DANG_VAN_CHUYEN,
                "Cập nhật vận chuyển hàng hoàn (" + dvvc + " - " + mvd + ")", ghiChu);
        return phieu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang xacNhanDaNhanHang(Integer phieuId, NhanVien nhanVien, String ghiChu) {
        PhieuTraHang phieu = getOrThrow(phieuId);
        requireTransition(phieu, TrangThaiTraHang.DA_NHAN_HANG, false);

        String from = phieu.getTrangThai();
        LocalDateTime now = LocalDateTime.now();
        phieu.setTrangThai(TrangThaiTraHang.DA_NHAN_HANG);
        phieu.setNgayCapNhat(now);
        phieuTraHangRepository.save(phieu);

        logStaffHistory(phieu, nhanVien, from, TrangThaiTraHang.DA_NHAN_HANG,
                "Nhân viên kho xác nhận đã nhận được hàng hoàn", ghiChu);
        return phieu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang batDauKiemTra(Integer phieuId, NhanVien nhanVien, String ghiChu) {
        PhieuTraHang phieu = getOrThrow(phieuId);
        requireTransition(phieu, TrangThaiTraHang.DANG_KIEM_TRA, false);

        String from = phieu.getTrangThai();
        LocalDateTime now = LocalDateTime.now();
        phieu.setTrangThai(TrangThaiTraHang.DANG_KIEM_TRA);
        phieu.setNgayCapNhat(now);
        phieuTraHangRepository.save(phieu);

        logStaffHistory(phieu, nhanVien, from, TrangThaiTraHang.DANG_KIEM_TRA,
                "Bắt đầu kiểm tra tình trạng sản phẩm hoàn trả", ghiChu);
        return phieu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang hoanTatKiemTra(Integer phieuId, NhanVien nhanVien, List<InspectionItemInput> items, String ghiChu) {
        PhieuTraHang phieu = getOrThrow(phieuId);
        if (!TrangThaiTraHang.DANG_KIEM_TRA.equals(phieu.getTrangThai())) {
            throw new IllegalStateException("Chỉ được hoàn tất kiểm tra khi phiếu đang ở trạng thái 'Đang kiểm tra'!");
        }

        List<ChiTietTraHang> dbItems = chiTietTraHangRepository.findByPhieuTraHangIdOrderByIdAsc(phieuId);
        Map<Integer, InspectionItemInput> inputMap = new HashMap<>();
        if (items != null) {
            for (InspectionItemInput in : items) {
                inputMap.put(in.chiTietTraHangId(), in);
            }
        }

        int totalRestocked = 0;
        int totalDamaged = 0;
        boolean hasEligibleItem = false;
        BigDecimal totalRefund = BigDecimal.ZERO;

        for (ChiTietTraHang ct : dbItems) {
            InspectionItemInput in = inputMap.get(ct.getId());
            if (in == null) {
                throw new IllegalArgumentException("Thiếu kết quả kiểm tra cho sản phẩm #" + ct.getId());
            }
            String tinhTrang = "LOI_HU_HONG".equalsIgnoreCase(in.tinhTrangKiemTra()) ? "LOI_HU_HONG" : "DAT_DIEU_KIEN";
            // Quy tắc: Sản phẩm lỗi hoặc hư hỏng KHÔNG tự động cộng vào kho hàng có thể bán
            boolean allowRestock = "DAT_DIEU_KIEN".equals(tinhTrang) && in.nhapLaiKho();

            ct.setTinhTrangKiemTra(tinhTrang);
            ct.setDuDieuKienHoanTien(in.duDieuKienHoanTien());
            ct.setNhapLaiKho(allowRestock);
            ct.setGhiChuKiemTra(in.ghiChuKiemTra() != null ? in.ghiChuKiemTra().trim() : null);
            chiTietTraHangRepository.save(ct);

            if (allowRestock) {
                sanPhamChiTietRepository.hoanTonKhoAtomic(ct.getSanPhamChiTiet().getId(), ct.getSoLuongTra());
                sanPhamChiTietRepository.capNhatConHang(ct.getSanPhamChiTiet().getId());
                totalRestocked += ct.getSoLuongTra();
            } else if ("LOI_HU_HONG".equals(tinhTrang)) {
                totalDamaged += ct.getSoLuongTra();
            }

            if (in.duDieuKienHoanTien()) {
                hasEligibleItem = true;
                totalRefund = totalRefund.add(ct.getThanhTienHoan());
            }
        }

        LocalDateTime now = LocalDateTime.now();
        String maPhieuNhap = "PNHH" + now.format(DateTimeFormatter.ofPattern("yyMMddHHmmss"))
                + UUID.randomUUID().toString().substring(0, 3).toUpperCase(Locale.ROOT);
        phieuNhapHangHoanRepository.save(PhieuNhapHangHoan.builder()
                .maPhieuNhap(maPhieuNhap)
                .phieuTraHang(phieu)
                .nhanVien(nhanVien)
                .tongSoLuongNhapKho(totalRestocked)
                .tongSoLuongHong(totalDamaged)
                .ghiChu(ghiChu != null && !ghiChu.isBlank() ? ghiChu.trim() : null)
                .ngayNhap(now)
                .build());

        String from = phieu.getTrangThai();
        phieu.setTongTienHoanDuKien(totalRefund);
        phieu.setNgayCapNhat(now);

        if (hasEligibleItem) {
            phieu.setTrangThai(TrangThaiTraHang.CHO_HOAN_TIEN);
            phieuTraHangRepository.save(phieu);

            createHoanTienIfAbsent(phieu, totalRefund, nhanVien, now, "Kiểm tra đạt điều kiện hoàn tiền");
            logStaffHistory(phieu, nhanVien, from, TrangThaiTraHang.CHO_HOAN_TIEN,
                    "Kiểm tra hoàn tất: Nhập lại kho bán " + totalRestocked + " SP, hàng lỗi/hỏng " + totalDamaged + " SP (không cộng kho bán)",
                    ghiChu);
        } else {
            String lyDo = (ghiChu != null && !ghiChu.isBlank()) ? ghiChu.trim() : "Sản phẩm kiểm tra không đạt điều kiện hoàn tiền";
            phieu.setTrangThai(TrangThaiTraHang.TU_CHOI);
            phieu.setLyDoTuChoi(lyDo);
            phieuTraHangRepository.save(phieu);
            logStaffHistory(phieu, nhanVien, from, TrangThaiTraHang.TU_CHOI,
                    "Kiểm tra hoàn tất: Không đủ điều kiện hoàn tiền", lyDo);
        }

        return phieu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang xacNhanHoanTien(Integer phieuId, NhanVien nhanVien, String maGiaoDich, String ghiChu) {
        PhieuTraHang phieu = getOrThrow(phieuId);
        requireTransition(phieu, TrangThaiTraHang.DA_HOAN_TIEN, Boolean.TRUE.equals(phieu.getHoanTienKhongTraHang()));

        String from = phieu.getTrangThai();
        LocalDateTime now = LocalDateTime.now();
        phieu.setTrangThai(TrangThaiTraHang.DA_HOAN_TIEN);
        phieu.setNgayCapNhat(now);
        phieuTraHangRepository.save(phieu);

        HoanTien ht = hoanTienRepository.findByPhieuTraHangId(phieuId)
                .orElseGet(() -> createHoanTienIfAbsent(phieu, phieu.getTongTienHoanDuKien(), nhanVien, now, ghiChu));
        ht.setTrangThai(TrangThaiTraHang.DA_HOAN_TIEN);
        ht.setMaGiaoDich(maGiaoDich != null && !maGiaoDich.isBlank() ? maGiaoDich.trim() : "GD-" + phieu.getMaPhieu());
        ht.setNhanVien(nhanVien);
        ht.setNgayHoanTien(now);
        if (ghiChu != null && !ghiChu.isBlank()) {
            ht.setGhiChu(ghiChu.trim());
        }
        hoanTienRepository.save(ht);

        HoaDon hd = phieu.getHoaDon();
        hd.setTrangThai(TrangThaiDonHang.DA_HOAN_TIEN);
        hoaDonRepository.save(hd);

        logStaffHistory(phieu, nhanVien, from, TrangThaiTraHang.DA_HOAN_TIEN,
                "Xác nhận đã hoàn tiền " + phieu.getTongTienHoanDuKien() + "đ (" + ht.getMaGiaoDich() + ")",
                ghiChu);
        return phieu;
    }

    /**
     * Cho phép Admin/Nhân viên chỉnh sửa lại biến thể (Màu / Size) khách muốn đổi trước khi tạo đơn hàng mới.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang capNhatBienTheDoi(Integer phieuId, NhanVien nhanVien, Map<Integer, Integer> exchangeVariantMap, String ghiChu) {
        PhieuTraHang phieu = getOrThrow(phieuId);
        if (phieu.getHoaDonDoiMoi() != null || TrangThaiTraHang.DA_TAO_DON_DOI.equals(phieu.getTrangThai())
                || TrangThaiTraHang.DA_HOAN_TIEN.equals(phieu.getTrangThai()) || TrangThaiTraHang.TU_CHOI.equals(phieu.getTrangThai())) {
            throw new IllegalStateException("Phiếu đã kết thúc hoặc đã tạo đơn đổi mới, không thể chỉnh sửa size/màu!");
        }

        List<ChiTietTraHang> items = chiTietTraHangRepository.findByPhieuTraHangIdOrderByIdAsc(phieuId);
        List<String> changes = new ArrayList<>();
        for (ChiTietTraHang ct : items) {
            Integer newSpctId = exchangeVariantMap != null ? exchangeVariantMap.get(ct.getId()) : null;
            if (newSpctId != null) {
                SanPhamChiTiet newVar = sanPhamChiTietRepository.findById(newSpctId)
                        .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy biến thể đổi #" + newSpctId));
                if (!Boolean.TRUE.equals(newVar.getTrangThai()) || newVar.getSoLuongTon() == null || newVar.getSoLuongTon() < ct.getSoLuongTra()) {
                    throw new IllegalStateException("Biến thể [" + newVar.getSanPham().getTenSanPham()
                            + " - " + newVar.getMauSac().getTenMauSac() + "/" + newVar.getKichThuoc().getTenKichThuoc()
                            + "] không đủ tồn kho (" + (newVar.getSoLuongTon() != null ? newVar.getSoLuongTon() : 0) + ")!");
                }
                ct.setSanPhamChiTietDoi(newVar);
                chiTietTraHangRepository.save(ct);
                changes.add(newVar.getSanPham().getTenSanPham() + " -> " + newVar.getMauSac().getTenMauSac() + "/" + newVar.getKichThuoc().getTenKichThuoc());
            }
        }
        phieu.setLoaiYeuCau("DOI_HANG");
        phieu.setNgayCapNhat(LocalDateTime.now());
        phieuTraHangRepository.save(phieu);

        logStaffHistory(phieu, nhanVien, phieu.getTrangThai(), phieu.getTrangThai(),
                "Cập nhật size/màu đổi cho khách: " + String.join("; ", changes), ghiChu);
        return phieu;
    }

    /**
     * Tạo MỘT ĐƠN HÀNG MỚI HOÀN TOÀN (mã DOI...) cho hàng đổi/hoàn lại,
     * trừ tồn kho biến thể mới, KHÔNG sửa đè lên đơn hàng cũ.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhieuTraHang taoDonDoiHangMoi(Integer phieuId, NhanVien nhanVien, String ghiChu) {
        PhieuTraHang phieu = getOrThrow(phieuId);
        if (phieu.getHoaDonDoiMoi() != null) {
            throw new IllegalStateException("Phiếu này đã tạo đơn đổi hàng mới [" + phieu.getHoaDonDoiMoi().getMaHoaDon() + "] rồi!");
        }
        requireTransition(phieu, TrangThaiTraHang.DA_TAO_DON_DOI, false);

        List<ChiTietTraHang> items = chiTietTraHangRepository.findByPhieuTraHangIdOrderByIdAsc(phieuId);
        if (items.isEmpty()) {
            throw new IllegalStateException("Phiếu không có sản phẩm nào để tạo đơn đổi!");
        }

        HoaDon oldOrder = phieu.getHoaDon();
        LocalDateTime now = LocalDateTime.now();
        String newMaHd = "DOI" + now.format(DateTimeFormatter.ofPattern("yyMMddHHmmss"))
                + UUID.randomUUID().toString().substring(0, 3).toUpperCase(Locale.ROOT);

        BigDecimal newSubtotal = BigDecimal.ZERO;
        BigDecimal oldSubtotal = BigDecimal.ZERO;
        List<Integer> targetVarIds = new ArrayList<>();
        List<BigDecimal> targetPrices = new ArrayList<>();
        List<Integer> targetQtys = new ArrayList<>();

        for (ChiTietTraHang ct : items) {
            SanPhamChiTiet targetVar = ct.getSanPhamChiTietDoi() != null ? ct.getSanPhamChiTietDoi() : ct.getSanPhamChiTiet();
            Integer targetId = targetVar.getId();
            String spName = targetVar.getSanPham().getTenSanPham();
            String mauName = targetVar.getMauSac() != null ? targetVar.getMauSac().getTenMauSac() : "";
            String sizeName = targetVar.getKichThuoc() != null ? targetVar.getKichThuoc().getTenKichThuoc() : "";
            BigDecimal newPrice = targetVar.getGiaBan() != null ? targetVar.getGiaBan() : BigDecimal.ZERO;
            Integer qty = ct.getSoLuongTra();

            int updated = sanPhamChiTietRepository.truTonKhoAtomic(targetId, qty);
            if (updated == 0) {
                throw new IllegalStateException("Sản phẩm [" + spName + " - " + mauName + "/" + sizeName
                        + "] đã hết hoặc không đủ tồn kho!");
            }
            sanPhamChiTietRepository.capNhatHetHang(targetId);

            targetVarIds.add(targetId);
            targetPrices.add(newPrice);
            targetQtys.add(qty);
            newSubtotal = newSubtotal.add(newPrice.multiply(BigDecimal.valueOf(qty)));
            oldSubtotal = oldSubtotal.add(ct.getThanhTienHoan() != null ? ct.getThanhTienHoan() : BigDecimal.ZERO);
        }

        // Re-fetch sau khi truTonKhoAtomic (tranh detached proxy do clearAutomatically=true)
        phieu = getOrThrow(phieuId);
        oldOrder = phieu.getHoaDon();

        BigDecimal chenhLech = newSubtotal.subtract(oldSubtotal).max(BigDecimal.ZERO);
        HoaDon newOrder = HoaDon.builder()
                .maHoaDon(newMaHd)
                .khachHang(oldOrder.getKhachHang())
                .nhanVien(resolveManagedStaff(nhanVien))
                .tienTruocGiam(newSubtotal)
                .phiGiaoHang(BigDecimal.ZERO)
                .tongTien(chenhLech)
                .phuongThucThanhToan(oldOrder.getPhuongThucThanhToan())
                .daThanhToan(chenhLech.compareTo(BigDecimal.ZERO) == 0)
                .hinhThucMuaHang(false)
                .diaChiGiaoHang(oldOrder.getDiaChiGiaoHang())
                .ghiChu("Đơn đổi hàng mới từ phiếu #" + phieu.getMaPhieu() + " (Đơn gốc #" + oldOrder.getMaHoaDon() + ")"
                        + (ghiChu != null && !ghiChu.isBlank() ? " | " + ghiChu.trim() : ""))
                .trangThai(TrangThaiDonHang.DA_XAC_NHAN)
                .ngayTao(now)
                .build();
        newOrder = hoaDonRepository.save(newOrder);

        for (int i = 0; i < targetVarIds.size(); i++) {
            Integer varId = targetVarIds.get(i);
            SanPhamChiTiet targetRef = sanPhamChiTietRepository.findById(varId)
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy biến thể #" + varId));
            HoaDonChiTiet newCt = HoaDonChiTiet.builder()
                    .hoaDon(newOrder)
                    .sanPhamChiTiet(targetRef)
                    .maHoaDonChiTiet(newMaHd + "-" + varId)
                    .soLuong(targetQtys.get(i))
                    .donGia(targetPrices.get(i))
                    .build();
            hoaDonChiTietRepository.save(newCt);
        }

        String from = phieu.getTrangThai();
        phieu.setLoaiYeuCau("DOI_HANG");
        phieu.setHoaDonDoiMoi(newOrder);
        phieu.setTrangThai(TrangThaiTraHang.DA_TAO_DON_DOI);
        phieu.setNgayCapNhat(now);
        phieuTraHangRepository.save(phieu);

        logStaffHistory(phieu, nhanVien, from, TrangThaiTraHang.DA_TAO_DON_DOI,
                "Tạo đơn đổi hàng mới #" + newOrder.getMaHoaDon() + " (chênh lệch cần thu thêm: " + chenhLech + "đ)",
                ghiChu);
        return phieu;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<HoanTien> filterHoanTienForAdmin(String trangThai, String keyword, int page, int size) {
        page = Math.max(0, page);
        size = Math.min(100, Math.max(1, size));
        return hoanTienRepository.filterForAdmin(
                trangThai != null && !trangThai.isBlank() ? trangThai.trim() : null,
                keyword != null && !keyword.isBlank() ? keyword.trim() : null,
                PageRequest.of(page, size)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getSoTienDaHoanThanhCong() {
        return hoanTienRepository.findAll().stream()
                .filter(h -> TrangThaiTraHang.DA_HOAN_TIEN.equals(h.getTrangThai()) && h.getSoTien() != null)
                .map(HoanTien::getSoTien)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private PhieuTraHang getOrThrow(Integer phieuId) {
        return phieuTraHangRepository.findById(phieuId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu trả hàng!"));
    }

    private void requireTransition(PhieuTraHang phieu, String targetStatus, boolean hoanTienKhongTraHang) {
        if (!TrangThaiTraHang.canTransition(phieu.getTrangThai(), targetStatus, hoanTienKhongTraHang)) {
            throw new IllegalStateException("Không thể chuyển trạng thái từ ["
                    + TrangThaiTraHang.label(phieu.getTrangThai()) + "] sang ["
                    + TrangThaiTraHang.label(targetStatus) + "]!");
        }
    }

    private HoanTien createHoanTienIfAbsent(PhieuTraHang phieu, BigDecimal amount, NhanVien nv, LocalDateTime now, String note) {
        return hoanTienRepository.findByPhieuTraHangId(phieu.getId())
                .orElseGet(() -> hoanTienRepository.save(HoanTien.builder()
                        .maHoanTien("HT" + now.format(DateTimeFormatter.ofPattern("yyMMddHHmmss"))
                                + UUID.randomUUID().toString().substring(0, 3).toUpperCase(Locale.ROOT))
                        .phieuTraHang(phieu)
                        .soTien(amount != null ? amount : BigDecimal.ZERO)
                        .phuongThuc(phieu.getPhuongThucHoanTien())
                        .thongTinTaiKhoan(phieu.getThongTinNhanTien())
                        .trangThai(TrangThaiTraHang.CHO_HOAN_TIEN)
                        .nhanVien(nv)
                        .ngayTao(now)
                        .ghiChu(note)
                        .build()));
    }

    private NhanVien resolveManagedStaff(NhanVien detached) {
        if (detached == null || detached.getId() == null) return null;
        return nhanVienRepository.findById(detached.getId()).orElse(detached);
    }

    private void logStaffHistory(PhieuTraHang phieu, NhanVien nv, String from, String to, String action, String note) {
        NhanVien managed = resolveManagedStaff(nv);
        String actor = managed != null ? managed.getHoVaTen() + (managed.getVaiTro() != null ? " (" + managed.getVaiTro().getTenVaiTro() + ")" : "") : "Nhân viên";
        lichSuTraHangRepository.save(LichSuTraHang.builder()
                .phieuTraHang(phieu)
                .trangThaiTu(from)
                .trangThaiDen(to)
                .hanhDong(action)
                .ghiChu(note != null && !note.isBlank() ? note.trim() : null)
                .nguoiThucHien(actor)
                .nhanVien(managed)
                .ngayThucHien(LocalDateTime.now())
                .build());
    }

    private void logCustomerHistory(PhieuTraHang phieu, String from, String to, String action, String note) {
        String actor = phieu.getKhachHang() != null ? phieu.getKhachHang().getHoTen() + " (Khách hàng)" : "Khách hàng";
        lichSuTraHangRepository.save(LichSuTraHang.builder()
                .phieuTraHang(phieu)
                .trangThaiTu(from)
                .trangThaiDen(to)
                .hanhDong(action)
                .ghiChu(note != null && !note.isBlank() ? note.trim() : null)
                .nguoiThucHien(actor)
                .khachHang(phieu.getKhachHang())
                .ngayThucHien(LocalDateTime.now())
                .build());
    }

    private void initializeDetailCollections(PhieuTraHang phieu) {
        if (phieu.getHoaDon() != null) {
            phieu.getHoaDon().getMaHoaDon();
        }
        if (phieu.getHoaDonDoiMoi() != null) {
            phieu.getHoaDonDoiMoi().getMaHoaDon();
        }
        if (phieu.getKhachHang() != null) {
            phieu.getKhachHang().getHoTen();
        }
        if (phieu.getDanhSachChiTiet() != null) {
            for (ChiTietTraHang ct : phieu.getDanhSachChiTiet()) {
                if (ct.getSanPhamChiTiet() != null) {
                    ct.getSanPhamChiTiet().getMaSanPhamChiTiet();
                    if (ct.getSanPhamChiTiet().getSanPham() != null) {
                        ct.getSanPhamChiTiet().getSanPham().getTenSanPham();
                    }
                    if (ct.getSanPhamChiTiet().getMauSac() != null) {
                        ct.getSanPhamChiTiet().getMauSac().getTenMauSac();
                    }
                    if (ct.getSanPhamChiTiet().getKichThuoc() != null) {
                        ct.getSanPhamChiTiet().getKichThuoc().getTenKichThuoc();
                    }
                }
                if (ct.getSanPhamChiTietDoi() != null) {
                    ct.getSanPhamChiTietDoi().getMaSanPhamChiTiet();
                    if (ct.getSanPhamChiTietDoi().getMauSac() != null) {
                        ct.getSanPhamChiTietDoi().getMauSac().getTenMauSac();
                    }
                    if (ct.getSanPhamChiTietDoi().getKichThuoc() != null) {
                        ct.getSanPhamChiTietDoi().getKichThuoc().getTenKichThuoc();
                    }
                }
            }
        }
        if (phieu.getDanhSachBangChung() != null) {
            phieu.getDanhSachBangChung().size();
        }
        if (phieu.getLichSuXuLy() != null) {
            phieu.getLichSuXuLy().size();
        }
    }
}
