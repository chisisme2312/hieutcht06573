package com.luonvuituoi.shop.repository;

import com.luonvuituoi.shop.entity.HoaDon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface HoaDonRepository extends JpaRepository<HoaDon, Integer> {
    List<HoaDon> findByTrangThai(String trangThai);
    List<HoaDon> findByKhachHangId(Integer khachHangId);
    List<HoaDon> findByKhachHangIdOrderByNgayTaoDesc(Integer khachHangId);
    List<HoaDon> findByHinhThucMuaHangTrueOrderByNgayTaoDesc();
    List<HoaDon> findByHinhThucMuaHangFalseOrderByNgayTaoDesc();

    Page<HoaDon> findByKhachHangIdOrderByNgayTaoDesc(Integer khachHangId, Pageable pageable);
    Page<HoaDon> findByKhachHangIdAndTrangThaiOrderByNgayTaoDesc(Integer khachHangId, String trangThai, Pageable pageable);
    Page<HoaDon> findByKhachHangIdAndTrangThaiInOrderByNgayTaoDesc(Integer khachHangId, java.util.Collection<String> trangThais, Pageable pageable);

    @Query("SELECT h.trangThai, COUNT(h) FROM HoaDon h WHERE h.khachHang.id = :khId GROUP BY h.trangThai")
    List<Object[]> countByTrangThaiForKhachHang(@Param("khId") Integer khId);

    @Query("SELECT h FROM HoaDon h LEFT JOIN FETCH h.khachHang LEFT JOIN FETCH h.giamGia WHERE h.id = :id")
    java.util.Optional<HoaDon> findByIdWithCustomerAndVoucher(@Param("id") Integer id);

    List<HoaDon> findByHinhThucMuaHangFalseAndTrangThaiAndNgayTaoBefore(String trangThai, LocalDateTime cutoff);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE HoaDon h SET h.trangThai = :daHuy, h.lyDoHuy = :lyDo, h.ngayHuy = :ngayHuy, " +
           "h.nguoiHuy = :nguoiHuy, h.canHoanTien = :canHoanTien " +
           "WHERE h.id = :id AND h.khachHang.id = :khId AND h.trangThai = :choXacNhan")
    int cancelOrderIfPending(@Param("id") Integer id,
                             @Param("khId") Integer khId,
                             @Param("daHuy") String daHuy,
                             @Param("choXacNhan") String choXacNhan,
                             @Param("lyDo") String lyDo,
                             @Param("ngayHuy") LocalDateTime ngayHuy,
                             @Param("nguoiHuy") String nguoiHuy,
                             @Param("canHoanTien") Boolean canHoanTien);

    @Override
    @EntityGraph(attributePaths = {"khachHang", "nhanVien"})
    Page<HoaDon> findAll(Pageable pageable);
}
