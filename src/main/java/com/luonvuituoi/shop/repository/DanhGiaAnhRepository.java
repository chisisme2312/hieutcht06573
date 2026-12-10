package com.luonvuituoi.shop.repository;

import com.luonvuituoi.shop.entity.DanhGiaAnh;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface DanhGiaAnhRepository extends JpaRepository<DanhGiaAnh, Integer> {
    List<DanhGiaAnh> findByDanhGiaIdInOrderByIdAsc(Collection<Integer> danhGiaIds);
}
