package com.luonvuituoi.shop.dto;

import com.luonvuituoi.shop.entity.GiamGia;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartDto {

    @Builder.Default
    private List<CartItemDto> items = new ArrayList<>();

    // Thông tin Voucher đang áp dụng
    private String maVoucher;
    private String tenVoucher;
    private Integer loaiGiamGia; // 1: Phần trăm, 2: Số tiền cố định
    private BigDecimal giaTriGiam;
    private BigDecimal giaTriToiThieu;
    private BigDecimal toiDaGiamGia;

    @Builder.Default
    private BigDecimal tienGiam = BigDecimal.ZERO;

    public int getTongSoLuong() {
        if (items == null) return 0;
        return items.stream().mapToInt(item -> item.getSoLuong() != null ? item.getSoLuong() : 0).sum();
    }

    public BigDecimal getTamTinh() {
        if (items == null) return BigDecimal.ZERO;
        return items.stream()
                .map(CartItemDto::getThanhTien)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // Miễn phí vận chuyển cho đơn hàng từ 399.000đ trở lên
    public BigDecimal getPhiVanChuyen() {
        BigDecimal tamTinh = getTamTinh();
        if (tamTinh.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        if (tamTinh.compareTo(BigDecimal.valueOf(399000)) >= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(30000);
    }

    public BigDecimal getTienGiam() {
        tinhLaiTien();
        return tienGiam != null ? tienGiam : BigDecimal.ZERO;
    }

    public BigDecimal getTongTien() {
        tinhLaiTien();
        BigDecimal tamTinh = getTamTinh();
        BigDecimal phiShip = getPhiVanChuyen();
        BigDecimal giam = (tienGiam != null) ? tienGiam : BigDecimal.ZERO;
        return tamTinh.add(phiShip).subtract(giam).max(BigDecimal.ZERO);
    }

    /**
     * Áp dụng voucher mới cho giỏ hàng
     */
    public void apDungVoucher(GiamGia gg) {
        if (gg == null) {
            xoaVoucher();
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        if (gg.getNgayBatDau() != null && now.isBefore(gg.getNgayBatDau())) {
            throw new IllegalArgumentException("Mã giảm giá [" + gg.getMaGiamGia() + "] chưa đến thời gian áp dụng!");
        }
        if (gg.getNgayKetThuc() != null && now.isAfter(gg.getNgayKetThuc())) {
            throw new IllegalArgumentException("Mã giảm giá [" + gg.getMaGiamGia() + "] đã hết hạn sử dụng!");
        }
        if (gg.getSoLuong() != null && gg.getSoLuong() <= 0) {
            throw new IllegalArgumentException("Mã giảm giá [" + gg.getMaGiamGia() + "] đã hết lượt sử dụng!");
        }

        BigDecimal tamTinh = getTamTinh();
        if (gg.getGiaTriToiThieu() != null && tamTinh.compareTo(gg.getGiaTriToiThieu()) < 0) {
            throw new IllegalArgumentException("Đơn hàng chưa đạt giá trị tối thiểu " + formatMoney(gg.getGiaTriToiThieu()) + " để áp dụng mã [" + gg.getMaGiamGia() + "]!");
        }

        this.maVoucher = gg.getMaGiamGia();
        this.tenVoucher = gg.getTenGiamGia();
        this.loaiGiamGia = gg.getLoaiGiamGia();
        this.giaTriGiam = gg.getGiaTriGiam();
        this.giaTriToiThieu = gg.getGiaTriToiThieu();
        this.toiDaGiamGia = gg.getToiDaGiamGia();

        tinhLaiTien();
    }

    /**
     * Hủy voucher hiện tại
     */
    public void xoaVoucher() {
        this.maVoucher = null;
        this.tenVoucher = null;
        this.loaiGiamGia = null;
        this.giaTriGiam = null;
        this.giaTriToiThieu = null;
        this.toiDaGiamGia = null;
        this.tienGiam = BigDecimal.ZERO;
    }

    /**
     * Chuẩn hóa luồng tính: chạy lại mỗi khi giỏ hàng hoặc voucher thay đổi:
     * subtotal = sum(giaBan * soLuong)
     * kiểm tra subtotal >= điều kiện đơn tối thiểu -> nếu không đủ thì TỰ ĐỘNG GỠ
     * tính discount
     * total = max(0, subtotal + phiShip - discount)
     */
    public void tinhLaiTien() {
        BigDecimal tamTinh = getTamTinh();

        if (maVoucher == null || maVoucher.isBlank()) {
            this.tienGiam = BigDecimal.ZERO;
            return;
        }

        // Tự động gỡ voucher nếu giỏ hàng thay đổi làm đơn rớt dưới mức tối thiểu
        if (giaTriToiThieu != null && tamTinh.compareTo(giaTriToiThieu) < 0) {
            xoaVoucher();
            return;
        }

        BigDecimal discount = BigDecimal.ZERO;
        if (loaiGiamGia != null && loaiGiamGia == 1) { // Giảm %
            if (giaTriGiam != null) {
                discount = tamTinh.multiply(giaTriGiam).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
            }
        } else { // Giảm tiền mặt cố định
            if (giaTriGiam != null) {
                discount = giaTriGiam;
            }
        }

        // Chặn giảm giá tối đa
        if (toiDaGiamGia != null && toiDaGiamGia.compareTo(BigDecimal.ZERO) > 0 && discount.compareTo(toiDaGiamGia) > 0) {
            discount = toiDaGiamGia;
        }

        // Tiền giảm không vượt quá tổng tiền hàng
        if (discount.compareTo(tamTinh) > 0) {
            discount = tamTinh;
        }

        this.tienGiam = discount.max(BigDecimal.ZERO);
    }

    private String formatMoney(BigDecimal amount) {
        if (amount == null) return "0đ";
        return String.format("%,dđ", amount.longValue()).replace(',', '.');
    }

    // Tính phần trăm để đạt mốc Freeship (399.000đ)
    public int getTienDoFreeship() {
        BigDecimal tamTinh = getTamTinh();
        BigDecimal mucFreeship = BigDecimal.valueOf(399000);
        if (tamTinh.compareTo(mucFreeship) >= 0) return 100;
        return tamTinh.multiply(BigDecimal.valueOf(100)).divide(mucFreeship, RoundingMode.HALF_UP).intValue();
    }

    public BigDecimal getTienConThieuFreeship() {
        BigDecimal tamTinh = getTamTinh();
        BigDecimal mucFreeship = BigDecimal.valueOf(399000);
        if (tamTinh.compareTo(mucFreeship) >= 0) return BigDecimal.ZERO;
        return mucFreeship.subtract(tamTinh);
    }
}
