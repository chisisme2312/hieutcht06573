package com.luonvuituoi.shop.repository;

import com.luonvuituoi.shop.entity.PhieuNhapHangHoan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PhieuNhapHangHoanRepository extends JpaRepository<PhieuNhapHangHoan, Integer> {
    List<PhieuNhapHangHoan> findByPhieuTraHangIdOrderByNgayNhapDesc(Integer phieuTraHangId);
}
