package com.luonvuituoi.shop.repository;

import com.luonvuituoi.shop.entity.HoanTien;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface HoanTienRepository extends JpaRepository<HoanTien, Integer> {

    Optional<HoanTien> findByPhieuTraHangId(Integer phieuTraHangId);

    @Query("SELECT h FROM HoanTien h " +
           "WHERE (:trangThai IS NULL OR :trangThai = '' OR h.trangThai = :trangThai) " +
           "AND (:kw IS NULL OR :kw = '' " +
           "     OR LOWER(h.maHoanTien) LIKE LOWER(CONCAT('%', :kw, '%')) " +
           "     OR LOWER(h.phieuTraHang.maPhieu) LIKE LOWER(CONCAT('%', :kw, '%')) " +
           "     OR LOWER(h.phieuTraHang.hoaDon.maHoaDon) LIKE LOWER(CONCAT('%', :kw, '%')) " +
           "     OR LOWER(h.phieuTraHang.khachHang.hoTen) LIKE LOWER(CONCAT('%', :kw, '%'))) " +
           "ORDER BY h.ngayTao DESC")
    Page<HoanTien> filterForAdmin(@Param("trangThai") String trangThai,
                                  @Param("kw") String kw,
                                  Pageable pageable);
}
