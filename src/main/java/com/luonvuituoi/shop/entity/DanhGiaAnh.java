package com.luonvuituoi.shop.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "danh_gia_anh")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DanhGiaAnh {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_danh_gia", nullable = false)
    private DanhGia danhGia;

    @Column(name = "anh_url", nullable = false, length = 500)
    private String anhUrl;
}
