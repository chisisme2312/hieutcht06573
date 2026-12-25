package com.luonvuituoi.shop.repository;

import com.luonvuituoi.shop.entity.PhieuTraHang;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PhieuTraHangRepository extends JpaRepository<PhieuTraHang, Integer> {

    Optional<PhieuTraHang> findByMaPhieu(String maPhieu);

    List<PhieuTraHang> findByHoaDonIdOrderByNgayTaoDesc(Integer hoaDonId);

    List<PhieuTraHang> findByHoaDonIdInOrderByNgayTaoDesc(List<Integer> hoaDonIds);

    Page<PhieuTraHang> findByKhachHangIdOrderByNgayTaoDesc(Integer khachHangId, Pageable pageable);

    Page<PhieuTraHang> findByKhachHangIdAndTrangThaiOrderByNgayTaoDesc(Integer khachHangId, String trangThai, Pageable pageable);

    long countByTrangThaiIn(List<String> trangThais);

    @Query("SELECT p FROM PhieuTraHang p " +
           "WHERE (:trangThai IS NULL OR :trangThai = '' OR p.trangThai = :trangThai) " +
           "AND (:lyDo IS NULL OR :lyDo = '' OR p.lyDoChinh = :lyDo) " +
           "AND (:kw IS NULL OR :kw = '' " +
           "     OR LOWER(p.maPhieu) LIKE LOWER(CONCAT('%', :kw, '%')) " +
           "     OR LOWER(p.hoaDon.maHoaDon) LIKE LOWER(CONCAT('%', :kw, '%')) " +
           "     OR LOWER(p.khachHang.hoTen) LIKE LOWER(CONCAT('%', :kw, '%')) " +
           "     OR LOWER(p.khachHang.soDienThoai) LIKE LOWER(CONCAT('%', :kw, '%'))) " +
           "ORDER BY p.ngayTao DESC")
    Page<PhieuTraHang> filterForAdmin(@Param("trangThai") String trangThai,
                                      @Param("lyDo") String lyDo,
                                      @Param("kw") String kw,
                                      Pageable pageable);
}
