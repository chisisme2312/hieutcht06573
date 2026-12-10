package com.luonvuituoi.shop.repository;

import com.luonvuituoi.shop.entity.DanhGia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Set;

@Repository
public interface DanhGiaRepository extends JpaRepository<DanhGia, Integer> {

    boolean existsByHoaDonChiTietId(Integer hoaDonChiTietId);

    @Query("SELECT d.hoaDonChiTiet.id FROM DanhGia d WHERE d.hoaDonChiTiet.id IN :hdctIds")
    Set<Integer> findReviewedHoaDonChiTietIds(@Param("hdctIds") Collection<Integer> hdctIds);

    @Query("SELECT d.soSao, COUNT(d) FROM DanhGia d WHERE d.sanPham.id = :spId AND d.trangThai = true GROUP BY d.soSao")
    List<Object[]> countStarsBySanPham(@Param("spId") Integer sanPhamId);

    @Query("SELECT d.sanPham.id, AVG(CAST(d.soSao AS double)), COUNT(d) " +
           "FROM DanhGia d WHERE d.sanPham.id IN :spIds AND d.trangThai = true GROUP BY d.sanPham.id")
    List<Object[]> getAverageRatingBySanPhamIds(@Param("spIds") Collection<Integer> spIds);

    Page<DanhGia> findBySanPhamIdAndTrangThaiTrueOrderByNgayTaoDesc(Integer sanPhamId, Pageable pageable);

    @Query("SELECT d FROM DanhGia d " +
           "WHERE (:soSao IS NULL OR d.soSao = :soSao) " +
           "AND (:sanPhamId IS NULL OR d.sanPham.id = :sanPhamId) " +
           "ORDER BY d.ngayTao DESC")
    Page<DanhGia> filterForAdmin(@Param("soSao") Integer soSao,
                                 @Param("sanPhamId") Integer sanPhamId,
                                 Pageable pageable);
}
