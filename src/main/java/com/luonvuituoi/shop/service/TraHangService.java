package com.luonvuituoi.shop.service;

import com.luonvuituoi.shop.entity.*;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface TraHangService {

    record ReturnableItemView(
            HoaDonChiTiet hoaDonChiTiet,
            int daTra,
            int conLai
    ) {
    }

    record InspectionItemInput(
            Integer chiTietTraHangId,
            String tinhTrangKiemTra,
            boolean duDieuKienHoanTien,
            boolean nhapLaiKho,
            String ghiChuKiemTra
    ) {
    }

    boolean hasRemainingReturnableItems(HoaDon hd);

    HoaDon getEligibleOrderForCustomer(Integer orderId, Integer khachHangId);

    List<ReturnableItemView> getReturnableItems(Integer orderId);

    Map<Integer, List<SanPhamChiTiet>> getExchangeVariantsByProduct(List<Integer> productIds);

    PhieuTraHang createReturnRequest(
            Integer orderId,
            Integer khachHangId,
            Map<Integer, Integer> itemQuantities,
            Map<Integer, Integer> exchangeVariantIds,
            String loaiYeuCau,
            String lyDoChinh,
            String moTa,
            String phuongThucHoanTien,
            String thongTinNhanTien,
            List<MultipartFile> mediaFiles
    );

    Page<PhieuTraHang> getCustomerReturnRequests(Integer khachHangId, String trangThai, int page, int size);

    PhieuTraHang getDetailForCustomer(Integer phieuId, Integer khachHangId);

    PhieuTraHang khachGuiHang(Integer phieuId, Integer khachHangId, String donViVanChuyen, String maVanDon, String ghiChu);

    Page<PhieuTraHang> filterForAdmin(String trangThai, String lyDo, String keyword, int page, int size);

    PhieuTraHang getDetailForAdmin(Integer phieuId);

    long countPendingForAdmin();

    PhieuTraHang tiepNhanYeuCau(Integer phieuId, NhanVien nhanVien, String ghiChu);

    PhieuTraHang duyetYeuCau(Integer phieuId, NhanVien nhanVien, boolean hoanTienKhongTraHang, String ghiChu);

    PhieuTraHang tuChoiYeuCau(Integer phieuId, NhanVien nhanVien, String lyDoTuChoi);

    PhieuTraHang capNhatChoGuiHang(Integer phieuId, NhanVien nhanVien, String ghiChu);

    PhieuTraHang capNhatDangVanChuyen(Integer phieuId, NhanVien nhanVien, String donViVanChuyen, String maVanDon, String ghiChu);

    PhieuTraHang xacNhanDaNhanHang(Integer phieuId, NhanVien nhanVien, String ghiChu);

    PhieuTraHang batDauKiemTra(Integer phieuId, NhanVien nhanVien, String ghiChu);

    PhieuTraHang hoanTatKiemTra(Integer phieuId, NhanVien nhanVien, List<InspectionItemInput> items, String ghiChu);

    PhieuTraHang xacNhanHoanTien(Integer phieuId, NhanVien nhanVien, String maGiaoDich, String ghiChu);

    PhieuTraHang capNhatBienTheDoi(Integer phieuId, NhanVien nhanVien, Map<Integer, Integer> exchangeVariantMap, String ghiChu);

    PhieuTraHang taoDonDoiHangMoi(Integer phieuId, NhanVien nhanVien, String ghiChu);

    Page<HoanTien> filterHoanTienForAdmin(String trangThai, String keyword, int page, int size);

    BigDecimal getSoTienDaHoanThanhCong();
}
