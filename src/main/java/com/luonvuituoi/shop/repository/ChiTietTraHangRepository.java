package com.luonvuituoi.shop.repository;

import com.luonvuituoi.shop.entity.ChiTietTraHang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChiTietTraHangRepository extends JpaRepository<ChiTietTraHang, Integer> {

    List<ChiTietTraHang> findByPhieuTraHangIdOrderByIdAsc(Integer phieuTraHangId);

    @Query("SELECT COALESCE(SUM(c.soLuongTra), 0) FROM ChiTietTraHang c " +
           "WHERE c.hoaDonChiTiet.id = :hdctId AND c.phieuTraHang.trangThai <> 'TU_CHOI'")
    Integer sumActiveReturnedQtyByHoaDonChiTietId(@Param("hdctId") Integer hdctId);
}
