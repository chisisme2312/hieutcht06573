package com.luonvuituoi.shop.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "lich_su_tra_hang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LichSuTraHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_phieu_tra_hang", nullable = false)
    private PhieuTraHang phieuTraHang;

    @Column(name = "trang_thai_tu", length = 40)
    private String trangThaiTu;

    @Column(name = "trang_thai_den", nullable = false, length = 40)
    private String trangThaiDen;

    @Column(name = "hanh_dong", nullable = false, length = 150)
    private String hanhDong;

    @Column(name = "ghi_chu", length = 1000)
    private String ghiChu;

    @Column(name = "nguoi_thuc_hien", nullable = false, length = 150)
    private String nguoiThucHien;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_nhan_vien")
    private NhanVien nhanVien;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_khach_hang")
    private KhachHang khachHang;

    @Column(name = "ngay_thuc_hien", nullable = false)
    private LocalDateTime ngayThucHien;
}
