package com.luonvuituoi.shop.repository;

import com.luonvuituoi.shop.entity.BangChungTraHang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BangChungTraHangRepository extends JpaRepository<BangChungTraHang, Integer> {
    List<BangChungTraHang> findByPhieuTraHangIdOrderByIdAsc(Integer phieuTraHangId);
}
