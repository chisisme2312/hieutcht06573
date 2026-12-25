package com.luonvuituoi.shop.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "hoan_tien")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HoanTien {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "ma_hoan_tien", nullable = false, unique = true, length = 40)
    private String maHoanTien;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_phieu_tra_hang", nullable = false, unique = true)
    private PhieuTraHang phieuTraHang;

    @Column(name = "so_tien", nullable = false, precision = 18, scale = 0)
    private BigDecimal soTien;

    @Column(name = "phuong_thuc", nullable = false, length = 40)
    private String phuongThuc;

    @Column(name = "thong_tin_tai_khoan", length = 300)
    private String thongTinTaiKhoan;

    @Column(name = "ma_giao_dich", length = 100)
    private String maGiaoDich;

    @Column(name = "trang_thai", nullable = false, length = 40)
    private String trangThai; // CHO_HOAN_TIEN, DA_HOAN_TIEN

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_nhan_vien")
    private NhanVien nhanVien;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_hoan_tien")
    private LocalDateTime ngayHoanTien;

    @Column(name = "ghi_chu", length = 500)
    private String ghiChu;
}
