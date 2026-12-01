package com.luonvuituoi.shop;

import com.luonvuituoi.shop.service.SanPhamService;
import com.luonvuituoi.shop.service.ThuocTinhService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class PerfTest {

    @Autowired
    private SanPhamService sanPhamService;

    @Autowired
    private ThuocTinhService thuocTinhService;

    @Test
    void testHomepageQueries() {
        long t0 = System.currentTimeMillis();
        var dsSp = sanPhamService.getActiveWithDetails();
        long t1 = System.currentTimeMillis();
        System.out.println("===> [PERF TEST] getActiveWithDetails: " + (t1 - t0) + " ms, count: " + (dsSp != null ? dsSp.size() : 0));

        var spMoi = sanPhamService.getSanPhamMoiVe(8);
        long t2 = System.currentTimeMillis();
        System.out.println("===> [PERF TEST] getSanPhamMoiVe: " + (t2 - t1) + " ms");

        var spNoiBat = sanPhamService.getSanPhamNoiBat(8);
        long t3 = System.currentTimeMillis();
        System.out.println("===> [PERF TEST] getSanPhamNoiBat: " + (t3 - t2) + " ms");

        var spBanChay = sanPhamService.getSanPhamBanChay(8);
        long t4 = System.currentTimeMillis();
        System.out.println("===> [PERF TEST] getSanPhamBanChay: " + (t4 - t3) + " ms");

        var dsLoai = thuocTinhService.getAllLoaiSanPham();
        long t5 = System.currentTimeMillis();
        System.out.println("===> [PERF TEST] getAllLoaiSanPham: " + (t5 - t4) + " ms");
    }
}
