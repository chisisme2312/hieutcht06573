package com.luonvuituoi.shop.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "yeu_cau_tra_hang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class YeuCauTraHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "ma_yeu_cau", nullable = false, unique = true, length = 40)
    private String maYeuCau;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_hoa_don", nullable = false)
    private HoaDon hoaDon;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_khach_hang", nullable = false)
    private KhachHang khachHang;

    @Column(name = "ly_do", nullable = false, length = 50)
    private String lyDo; // HANG_LOI, SAI_HANG, CHUA_NHAN_HANG, KHAC

    @Column(name = "mo_ta", length = 1000)
    private String moTa;

    @Column(name = "trang_thai", nullable = false, length = 50)
    private String trangThai; // CHO_DUYET, DA_CHAP_NHAN, DA_NHAN_LAI_HANG, DA_HOAN_TIEN, DA_GUI_LAI, DA_TU_CHOI

    @Column(name = "trang_thai_don_truoc", nullable = false, length = 100)
    private String trangThaiDonTruoc;

    @Column(name = "huong_xu_ly", length = 60)
    private String huongXuLy; // HOAN_TIEN_VA_TRA_HANG, HOAN_TIEN_KHONG_TRA_HANG, GUI_LAI_HANG

    @Column(name = "so_tien_hoan", precision = 18, scale = 0)
    private BigDecimal soTienHoan;

    @Column(name = "da_nhap_kho", nullable = false)
    private Boolean daNhapKho;

    @Column(name = "ghi_chu_admin", length = 500)
    private String ghiChuAdmin;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_xu_ly")
    private LocalDateTime ngayXuLy;

    @OneToMany(mappedBy = "yeuCau", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<YeuCauTraHangAnh> danhSachAnh;
}
