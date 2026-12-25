package com.luonvuituoi.shop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderHistoryDto {
    private Integer id;
    private String maHoaDon;
    private LocalDateTime ngayTao;
    private String trangThai;
    private String diaChiGiaoHang;
    private BigDecimal tienTruocGiam;
    private BigDecimal phiGiaoHang;
    private BigDecimal tienGiam;
    private BigDecimal tongTien;
    private Boolean phuongThucThanhToan;
    private Boolean daThanhToan;
    private String lyDoHuy;
    private LocalDateTime ngayHuy;
    private String nguoiHuy;
    private Boolean canHoanTien;
    private LocalDateTime ngayHoanThanh;
    private boolean coTheHuy;
    private boolean coTheThanhToanQr;
    private boolean coTheNhanHang;
    private boolean coTheDanhGia;
    private boolean coTheYeuCauTraHang;
    private Integer phieuTraHangId;
    private String maYeuCauTraHang;
    private String trangThaiTraHang;
    private String lyDoTraHang;
    private String huongXuLyTraHang;
    private String ghiChuAdminTraHang;
    private BigDecimal soTienHoanTraHang;
    private LocalDateTime ngayTaoTraHang;
    private LocalDateTime ngayXuLyTraHang;
    private List<OrderItemDto> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderItemDto {
        private Integer sanPhamId;
        private String tenSanPham;
        private String anhUrl;
        private String tenMauSac;
        private String tenKichThuoc;
        private Integer soLuong;
        private BigDecimal donGia;
        private BigDecimal thanhTien;
    }
}
