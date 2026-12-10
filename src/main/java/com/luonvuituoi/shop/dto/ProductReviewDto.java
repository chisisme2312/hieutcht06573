package com.luonvuituoi.shop.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductReviewDto {

    private Integer id;
    private Integer sanPhamId;
    private String tenSanPham;
    private String tenKhachHangAnDanh;
    private Integer soSao;
    private String noiDung;
    private String tenMauSac;
    private String tenKichThuoc;
    private Boolean trangThai;
    private LocalDateTime ngayTao;
    private List<String> anhUrls;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Summary {
        private double diemTrungBinh;
        private long tongLuot;
        private Map<Integer, Long> phanBoSao; // 5 -> 1
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderItemReviewView {
        private Integer hoaDonChiTietId;
        private Integer sanPhamId;
        private String tenSanPham;
        private String anhSanPham;
        private String tenMauSac;
        private String tenKichThuoc;
        private Integer soLuong;
        private BigDecimal donGia;
        private boolean daDanhGia;
        private Integer soSaoDaDanhGia;
        private String noiDungDaDanhGia;
    }
}
