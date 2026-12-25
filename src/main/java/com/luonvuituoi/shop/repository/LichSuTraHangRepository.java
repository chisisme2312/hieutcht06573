package com.luonvuituoi.shop.repository;

import com.luonvuituoi.shop.entity.LichSuTraHang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LichSuTraHangRepository extends JpaRepository<LichSuTraHang, Integer> {
    List<LichSuTraHang> findByPhieuTraHangIdOrderByNgayThucHienAscIdAsc(Integer phieuTraHangId);
}
