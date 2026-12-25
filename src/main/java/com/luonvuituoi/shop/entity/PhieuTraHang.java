package com.luonvuituoi.shop.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "phieu_tra_hang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PhieuTraHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "ma_phieu", nullable = false, unique = true, length = 40)
    private String maPhieu;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_hoa_don", nullable = false)
    private HoaDon hoaDon;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_khach_hang", nullable = false)
    private KhachHang khachHang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_nhan_vien_duyet")
    private NhanVien nhanVienDuyet;

    @Column(name = "trang_thai", nullable = false, length = 40)
    private String trangThai;

    @Column(name = "ly_do_chinh", nullable = false, length = 50)
    private String lyDoChinh;

    @Column(name = "mo_ta", length = 1000)
    private String moTa;

    @Column(name = "hoan_tien_khong_tra_hang", nullable = false)
    private Boolean hoanTienKhongTraHang;

    @Builder.Default
    @Column(name = "loai_yeu_cau", nullable = false, length = 30)
    private String loaiYeuCau = "TRA_HANG_HOAN_TIEN"; // TRA_HANG_HOAN_TIEN | DOI_HANG

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_hoa_don_doi_moi")
    private HoaDon hoaDonDoiMoi;

    @Column(name = "phuong_thuc_hoan_tien", nullable = false, length = 40)
    private String phuongThucHoanTien;

    @Column(name = "thong_tin_nhan_tien", length = 300)
    private String thongTinNhanTien;

    @Column(name = "don_vi_van_chuyen", length = 120)
    private String donViVanChuyen;

    @Column(name = "ma_van_don", length = 80)
    private String maVanDon;

    @Column(name = "ly_do_tu_choi", length = 500)
    private String lyDoTuChoi;

    @Column(name = "tong_tien_hoan_du_kien", nullable = false, precision = 18, scale = 0)
    private BigDecimal tongTienHoanDuKien;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime ngayCapNhat;

    @OneToMany(mappedBy = "phieuTraHang", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ChiTietTraHang> danhSachChiTiet;

    @OneToMany(mappedBy = "phieuTraHang", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<BangChungTraHang> danhSachBangChung;

    @OneToMany(mappedBy = "phieuTraHang", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<LichSuTraHang> lichSuXuLy;

    @OneToOne(mappedBy = "phieuTraHang")
    private HoanTien hoanTien;
}
