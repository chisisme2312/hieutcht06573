package com.luonvuituoi.shop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductCardDto {
    private Integer id;
    private String tenSanPham;
    private String anhDaiDien;
    private String tenNhaCungCap;
    private String tenChatLieu;
    private String tenLoaiSanPham;
    private BigDecimal giaBanThapNhat;
    private BigDecimal giaGoc;
    private Integer phanTramGiam;
    private BigDecimal soTienGiam;
    private boolean coBienThe;
    private Double diemDanhGiaTrungBinh;
    private Long soLuotDanhGia;
}
