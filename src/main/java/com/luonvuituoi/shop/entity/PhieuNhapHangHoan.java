package com.luonvuituoi.shop.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "phieu_nhap_hang_hoan")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PhieuNhapHangHoan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "ma_phieu_nhap", nullable = false, unique = true, length = 40)
    private String maPhieuNhap;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_phieu_tra_hang", nullable = false)
    private PhieuTraHang phieuTraHang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_nhan_vien")
    private NhanVien nhanVien;

    @Column(name = "tong_so_luong_nhap_kho", nullable = false)
    private Integer tongSoLuongNhapKho;

    @Column(name = "tong_so_luong_hong", nullable = false)
    private Integer tongSoLuongHong;

    @Column(name = "ghi_chu", length = 500)
    private String ghiChu;

    @Column(name = "ngay_nhap", nullable = false)
    private LocalDateTime ngayNhap;
}
