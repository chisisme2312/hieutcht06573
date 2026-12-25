package com.luonvuituoi.shop.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "chi_tiet_tra_hang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChiTietTraHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_phieu_tra_hang", nullable = false)
    private PhieuTraHang phieuTraHang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_hoa_don_chi_tiet", nullable = false)
    private HoaDonChiTiet hoaDonChiTiet;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_san_pham_chi_tiet", nullable = false)
    private SanPhamChiTiet sanPhamChiTiet;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_san_pham_chi_tiet_doi")
    private SanPhamChiTiet sanPhamChiTietDoi;

    @Column(name = "so_luong_tra", nullable = false)
    private Integer soLuongTra;

    @Column(name = "don_gia_hoan", nullable = false, precision = 18, scale = 0)
    private BigDecimal donGiaHoan;

    @Column(name = "thanh_tien_hoan", nullable = false, precision = 18, scale = 0)
    private BigDecimal thanhTienHoan;

    @Column(name = "tinh_trang_kiem_tra", nullable = false, length = 40)
    private String tinhTrangKiemTra; // CHUA_KIEM_TRA, DAT_DIEU_KIEN, LOI_HU_HONG

    @Column(name = "du_dieu_kien_hoan_tien", nullable = false)
    private Boolean duDieuKienHoanTien;

    @Column(name = "nhap_lai_kho", nullable = false)
    private Boolean nhapLaiKho;

    @Column(name = "ghi_chu_kiem_tra", length = 500)
    private String ghiChuKiemTra;
}
