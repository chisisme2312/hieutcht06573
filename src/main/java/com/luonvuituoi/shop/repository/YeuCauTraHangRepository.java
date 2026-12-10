package com.luonvuituoi.shop.repository;

import com.luonvuituoi.shop.entity.YeuCauTraHang;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface YeuCauTraHangRepository extends JpaRepository<YeuCauTraHang, Integer> {

    boolean existsByHoaDonId(Integer hoaDonId);

    List<YeuCauTraHang> findByHoaDonIdInOrderByIdDesc(Collection<Integer> hoaDonIds);

    long countByTrangThai(String trangThai);

    @EntityGraph(attributePaths = {"hoaDon", "khachHang"})
    @Query("SELECT y FROM YeuCauTraHang y " +
           "WHERE (:trangThai IS NULL OR :trangThai = '' OR y.trangThai = :trangThai) " +
           "AND (:lyDo IS NULL OR :lyDo = '' OR y.lyDo = :lyDo) " +
           "AND (:keyword IS NULL OR :keyword = '' " +
           "     OR LOWER(y.maYeuCau) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(y.hoaDon.maHoaDon) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(y.khachHang.hoTen) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "ORDER BY y.ngayTao DESC")
    Page<YeuCauTraHang> filterForAdmin(@Param("trangThai") String trangThai,
                                       @Param("lyDo") String lyDo,
                                       @Param("keyword") String keyword,
                                       Pageable pageable);
}
