package com.luonvuituoi.shop.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "yeu_cau_tra_hang_anh")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class YeuCauTraHangAnh {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_yeu_cau", nullable = false)
    private YeuCauTraHang yeuCau;

    @Column(name = "anh_url", nullable = false, length = 500)
    private String anhUrl;
}
