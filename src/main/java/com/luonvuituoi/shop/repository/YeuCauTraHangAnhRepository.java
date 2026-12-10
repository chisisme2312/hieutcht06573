package com.luonvuituoi.shop.repository;

import com.luonvuituoi.shop.entity.YeuCauTraHangAnh;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface YeuCauTraHangAnhRepository extends JpaRepository<YeuCauTraHangAnh, Integer> {
    List<YeuCauTraHangAnh> findByYeuCauIdOrderByIdAsc(Integer yeuCauId);
}
