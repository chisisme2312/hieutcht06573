package com.luonvuituoi.shop.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "bang_chung_tra_hang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BangChungTraHang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_phieu_tra_hang", nullable = false)
    private PhieuTraHang phieuTraHang;

    @Column(name = "loai_file", nullable = false, length = 20)
    private String loaiFile; // IMAGE, VIDEO

    @Column(name = "duong_dan_url", nullable = false, length = 500)
    private String duongDanUrl;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;
}
